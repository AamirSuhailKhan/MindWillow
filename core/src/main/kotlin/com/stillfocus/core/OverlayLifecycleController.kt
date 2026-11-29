package com.stillfocus.core

enum class ObservedWindowType {
    APPLICATION,
    OWN_ACCESSIBILITY_OVERLAY,
    SYSTEM_SHADE_OR_LOCKSCREEN,
    INPUT_METHOD,
    UNKNOWN
}

data class OverlayObservation(
    val screenInteractive: Boolean,
    val hasActiveWork: Boolean,
    val ownPkg: String,
    val ownActivityResumed: Boolean,
    val activeWindowPkg: String?,
    val topApplicationPkg: String?,
    val focusedWindowType: ObservedWindowType,
    val systemShadeExpanded: Boolean = false,
    val nowElapsedMs: Long = 0L
)

data class OverlayRestrictionKey(
    val pkg: String,
    val action: BlockAction,
    val reasonCode: String,
    val modeName: String?,
    val strict: Boolean,
    val enforceWithoutEmergency: Boolean,
    val langTag: String
)

sealed interface OverlayResolution {
    data object TeardownAll : OverlayResolution
    data object HideOwnActivity : OverlayResolution
    data object HideSystemWindow : OverlayResolution
    data class EvaluateApp(val targetPkg: String) : OverlayResolution
    data class HoldTransient(val targetPkg: String) : OverlayResolution
    data object IgnoreUnknown : OverlayResolution
}

sealed interface OverlayActionDirective {
    data object Remove : OverlayActionDirective
    data class KeepOrUpdateRemaining(val remainingText: String?) : OverlayActionDirective
    data class UpdateContentInPlace(
        val key: OverlayRestrictionKey,
        val remainingText: String?
    ) : OverlayActionDirective
    data class ShowNew(
        val key: OverlayRestrictionKey,
        val remainingText: String?
    ) : OverlayActionDirective
}

/**
 * Pure state machine governing blocking overlay and floating timer lifecycle.
 * Prevents FocusUp's own TYPE_ACCESSIBILITY_OVERLAY from causing self-destruction loops,
 * stabilizes Mindful Pause deadlines across unrelated window events, and respects system/own UI.
 */
class OverlayLifecycleController {
    var attachedKey: OverlayRestrictionKey? = null
        private set
    var lastRemainingLabel: String? = null
        private set
    var transientUnknownTicks: Int = 0
        private set

    private var mindfulPausePkg: String = ""
    private var mindfulPauseDeadlineElapsedMs: Long = 0L

    fun onOverlayAttached(key: OverlayRestrictionKey, remainingLabel: String?) {
        attachedKey = key
        lastRemainingLabel = remainingLabel
        transientUnknownTicks = 0
    }

    fun onOverlayDetached() {
        attachedKey = null
        lastRemainingLabel = null
        transientUnknownTicks = 0
    }

    fun clearMindfulCountdown() {
        mindfulPausePkg = ""
        mindfulPauseDeadlineElapsedMs = 0L
    }

    fun getOrInitMindfulDeadline(pkg: String, nowElapsedMs: Long, durationMs: Long = 5_000L): Long {
        if (mindfulPausePkg == pkg && mindfulPauseDeadlineElapsedMs > 0L) {
            return mindfulPauseDeadlineElapsedMs
        }
        mindfulPausePkg = pkg
        mindfulPauseDeadlineElapsedMs = nowElapsedMs + durationMs
        return mindfulPauseDeadlineElapsedMs
    }

    fun resolveObservation(obs: OverlayObservation): OverlayResolution {
        if (!obs.screenInteractive || !obs.hasActiveWork) {
            transientUnknownTicks = 0
            return OverlayResolution.TeardownAll
        }
        if (obs.ownActivityResumed) {
            transientUnknownTicks = 0
            return OverlayResolution.HideOwnActivity
        }
        if (obs.systemShadeExpanded || obs.focusedWindowType == ObservedWindowType.SYSTEM_SHADE_OR_LOCKSCREEN) {
            transientUnknownTicks = 0
            return OverlayResolution.HideSystemWindow
        }

        val currentAttached = attachedKey
        val activePkg = obs.activeWindowPkg?.trim().orEmpty()
        val topApp = obs.topApplicationPkg?.trim().orEmpty()

        // Keyboard (IME) focused inside a host app: keep evaluating the underlying application
        if (obs.focusedWindowType == ObservedWindowType.INPUT_METHOD && topApp.isNotBlank()) {
            transientUnknownTicks = 0
            return if (topApp == obs.ownPkg) OverlayResolution.HideOwnActivity else OverlayResolution.EvaluateApp(topApp)
        }

        // Our own TYPE_ACCESSIBILITY_OVERLAY currently owns rootInActiveWindow: evaluate the underlying app
        val isOwnOverlayActive = obs.focusedWindowType == ObservedWindowType.OWN_ACCESSIBILITY_OVERLAY ||
            (currentAttached != null && activePkg == obs.ownPkg && !obs.ownActivityResumed)
        if (isOwnOverlayActive) {
            if (topApp == obs.ownPkg) {
                transientUnknownTicks = 0
                return OverlayResolution.HideOwnActivity
            }
            if (topApp.isNotBlank()) {
                transientUnknownTicks = 0
                return OverlayResolution.EvaluateApp(topApp)
            }
            // Underlying TYPE_APPLICATION root temporarily null during animation/rotation while overlay is up
            if (currentAttached != null && transientUnknownTicks < MAX_TRANSIENT_UNKNOWN_TICKS) {
                transientUnknownTicks++
                return OverlayResolution.HoldTransient(currentAttached.pkg)
            }
            transientUnknownTicks = 0
            return OverlayResolution.TeardownAll
        }

        if (activePkg == obs.ownPkg) {
            transientUnknownTicks = 0
            return OverlayResolution.HideOwnActivity
        }

        val candidatePkg = when {
            activePkg.isNotBlank() -> activePkg
            topApp.isNotBlank() -> topApp
            else -> ""
        }
        if (candidatePkg.isBlank()) {
            return if (currentAttached != null && transientUnknownTicks < MAX_TRANSIENT_UNKNOWN_TICKS) {
                transientUnknownTicks++
                OverlayResolution.HoldTransient(currentAttached.pkg)
            } else {
                transientUnknownTicks = 0
                OverlayResolution.IgnoreUnknown
            }
        }

        transientUnknownTicks = 0
        return OverlayResolution.EvaluateApp(candidatePkg)
    }

    fun nextOverlayDirective(
        newKey: OverlayRestrictionKey?,
        remainingText: String?
    ): OverlayActionDirective {
        if (newKey == null || newKey.action == BlockAction.ALLOW) {
            return OverlayActionDirective.Remove
        }
        val current = attachedKey ?: return OverlayActionDirective.ShowNew(newKey, remainingText)
        if (current == newKey) {
            return OverlayActionDirective.KeepOrUpdateRemaining(remainingText)
        }
        // Preserve existing overlay host view when updating decision overlay type cleanly in-place
        val canUpdateDecisionInPlace =
            current.pkg == newKey.pkg &&
                current.langTag == newKey.langTag &&
                current.action != BlockAction.MINDFUL_PAUSE &&
                current.action != BlockAction.KIDS_YOUTUBE_REDIRECT &&
                newKey.action != BlockAction.MINDFUL_PAUSE &&
                newKey.action != BlockAction.KIDS_YOUTUBE_REDIRECT
        return if (canUpdateDecisionInPlace) {
            OverlayActionDirective.UpdateContentInPlace(newKey, remainingText)
        } else {
            OverlayActionDirective.ShowNew(newKey, remainingText)
        }
    }

    companion object {
        const val MAX_TRANSIENT_UNKNOWN_TICKS = 2
    }
}
