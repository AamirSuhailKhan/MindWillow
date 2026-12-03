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
    val nowElapsedMs: Long = 0L,
    // A recent event is a hint, not confirmation that an existing blocked window was left.
    val topApplicationConfirmed: Boolean = true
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
    private var homeTransitionPkg: String = ""
    private var homeTransitionUntilElapsedMs: Long = 0L
    private var activeEpisodePkg: String = ""
    private var activeEpisodeReason: String = ""
    private var episodeTemporarilySuspendedBySystem: Boolean = false

    fun onOverlayAttached(key: OverlayRestrictionKey, remainingLabel: String?) {
        attachedKey = key
        lastRemainingLabel = remainingLabel
        transientUnknownTicks = 0
        episodeTemporarilySuspendedBySystem = false
    }

    /**
     * Episode-based block analytics rule:
     * - Returns true only when entering a genuinely new restriction episode (e.g. launching a blocked app,
     *   re-launching after returning Home or switching apps, or hitting a new restriction reason such as Shorts -> Comments).
     * - Returns false when an overlay stays up or re-attaches after a brief system shade, volume popup,
     *   screen-off/on, or rotation over the same uninterrupted app without navigating away.
     */
    fun shouldRecordRestrictionEpisode(key: OverlayRestrictionKey): Boolean {
        val sameEpisode = activeEpisodePkg == key.pkg && activeEpisodeReason == key.reasonCode
        activeEpisodePkg = key.pkg
        activeEpisodeReason = key.reasonCode
        episodeTemporarilySuspendedBySystem = false
        return !sameEpisode
    }

    fun onSuspendedBySystemWindow() {
        if (activeEpisodePkg.isNotBlank()) {
            episodeTemporarilySuspendedBySystem = true
        }
    }

    fun onAppLeftOrSessionEnded() {
        activeEpisodePkg = ""
        activeEpisodeReason = ""
        episodeTemporarilySuspendedBySystem = false
    }

    fun onOverlayDetached() {
        attachedKey = null
        lastRemainingLabel = null
        transientUnknownTicks = 0
    }

    fun markHomeTransition(pkg: String, nowElapsedMs: Long, holdMs: Long = 380L) {
        if (pkg.isBlank()) return
        homeTransitionPkg = pkg
        homeTransitionUntilElapsedMs = nowElapsedMs + holdMs
    }

    fun clearHomeTransition() {
        homeTransitionPkg = ""
        homeTransitionUntilElapsedMs = 0L
    }

    fun shouldHoldDuringHomeTransition(candidatePkg: String, nowElapsedMs: Long): Boolean {
        val current = attachedKey ?: return false
        if (homeTransitionPkg.isBlank() || current.pkg != homeTransitionPkg) return false
        if (nowElapsedMs >= homeTransitionUntilElapsedMs) {
            clearHomeTransition()
            return false
        }
        return candidatePkg != homeTransitionPkg
    }

    fun shouldHoldObscuredContentBlock(
        decisionAction: BlockAction,
        evaluatedPkg: String,
        ownOverlayActive: Boolean
    ): Boolean {
        if (!ownOverlayActive || decisionAction != BlockAction.ALLOW) return false
        val current = attachedKey ?: return false
        if (current.pkg != evaluatedPkg) return false
        return current.action == BlockAction.BLOCK_SHORTS ||
            current.action == BlockAction.BLOCK_REELS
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
        if (obs.ownActivityResumed && obs.topApplicationConfirmed && obs.topApplicationPkg == obs.ownPkg) {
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
            if (currentAttached != null && !obs.topApplicationConfirmed && topApp != currentAttached.pkg) {
                return OverlayResolution.HoldTransient(currentAttached.pkg)
            }
            return if (topApp == obs.ownPkg && obs.topApplicationConfirmed) OverlayResolution.HideOwnActivity else OverlayResolution.EvaluateApp(topApp)
        }

        // Our own TYPE_ACCESSIBILITY_OVERLAY currently owns rootInActiveWindow: evaluate the underlying app
        val isOwnOverlayActive = obs.focusedWindowType == ObservedWindowType.OWN_ACCESSIBILITY_OVERLAY ||
            (currentAttached != null && activePkg == obs.ownPkg && !obs.ownActivityResumed)
        if (isOwnOverlayActive) {
            if (topApp == obs.ownPkg) {
                if (currentAttached != null && !obs.topApplicationConfirmed) return OverlayResolution.HoldTransient(currentAttached.pkg)
                transientUnknownTicks = 0
                return if (obs.topApplicationConfirmed) OverlayResolution.HideOwnActivity else OverlayResolution.IgnoreUnknown
            }
            if (topApp.isNotBlank()) {
                if (currentAttached != null && !obs.topApplicationConfirmed && topApp != currentAttached.pkg) {
                    return OverlayResolution.HoldTransient(currentAttached.pkg)
                }
                transientUnknownTicks = 0
                return OverlayResolution.EvaluateApp(topApp)
            }
            // Underlying TYPE_APPLICATION root temporarily null during animation/rotation while overlay is up
            if (currentAttached != null) {
                transientUnknownTicks = (transientUnknownTicks + 1).coerceAtMost(MAX_TRANSIENT_UNKNOWN_TICKS)
                return OverlayResolution.HoldTransient(currentAttached.pkg)
            }
            return OverlayResolution.IgnoreUnknown
        }

        if (activePkg == obs.ownPkg && topApp.isBlank()) {
            if (currentAttached != null) return OverlayResolution.HoldTransient(currentAttached.pkg)
            transientUnknownTicks = 0
            return OverlayResolution.HideOwnActivity
        }

        if (currentAttached != null && !obs.topApplicationConfirmed && topApp != currentAttached.pkg) {
            return OverlayResolution.HoldTransient(currentAttached.pkg)
        }
        val candidatePkg = when {
            topApp.isNotBlank() -> topApp
            activePkg.isNotBlank() && obs.focusedWindowType == ObservedWindowType.APPLICATION -> activePkg
            else -> ""
        }
        if (candidatePkg.isBlank()) {
            return if (currentAttached != null) {
                transientUnknownTicks = (transientUnknownTicks + 1).coerceAtMost(MAX_TRANSIENT_UNKNOWN_TICKS)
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

data class ScreenBounds(
    val left: Int,
    val top: Int,
    val right: Int,
    val bottom: Int
) {
    val width: Int get() = (right - left).coerceAtLeast(0)
    val height: Int get() = (bottom - top).coerceAtLeast(0)
    val isValid: Boolean get() = width > 0 && height > 0
}

data class MultiPaneSlotInput(
    val slotKey: String,
    val pkg: String,
    val restricted: Boolean,
    val isFocused: Boolean,
    val bounds: ScreenBounds
)

data class MultiPaneSlotTarget(
    val slotKey: String,
    val pkg: String,
    val useFullscreen: Boolean,
    val bounds: ScreenBounds?
)

object MultiPaneOverlayPlanner {
    fun plan(
        visibleExternalPanes: List<MultiPaneSlotInput>,
        totalVisibleAppPanes: Int,
        screenWidthPx: Int,
        screenHeightPx: Int
    ): List<MultiPaneSlotTarget> {
        val restricted = visibleExternalPanes.filter { it.restricted }
        if (restricted.isEmpty()) return emptyList()
        val multiPaneActive = totalVisibleAppPanes > 1
        val screenArea = (screenWidthPx.toLong().coerceAtLeast(1L) * screenHeightPx.toLong().coerceAtLeast(1L))
        return restricted.map { pane ->
            val area = pane.bounds.width.toLong() * pane.bounds.height.toLong()
            val spansScreen = pane.bounds.isValid && area >= (screenArea * 90L) / 100L
            val useFull = !multiPaneActive || spansScreen || !pane.bounds.isValid
            MultiPaneSlotTarget(
                slotKey = if (useFull) "fullscreen" else pane.slotKey,
                pkg = pane.pkg,
                useFullscreen = useFull,
                bounds = if (useFull) null else pane.bounds
            )
        }
    }
}
