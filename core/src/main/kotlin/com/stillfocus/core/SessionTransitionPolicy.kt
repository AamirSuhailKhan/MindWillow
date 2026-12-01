package com.stillfocus.core

const val STANDALONE_FOCUS_ID = "__focus_timer__"
const val STANDALONE_STOPWATCH_ID = "__stopwatch__"
const val STANDALONE_BREAK_ID = "__break__"

fun isStandaloneSessionId(modeId: String?): Boolean =
    modeId == STANDALONE_FOCUS_ID || modeId == STANDALONE_STOPWATCH_ID || modeId == STANDALONE_BREAK_ID

data class AllowlistValidationReport(
    val isAllowlist: Boolean,
    val configuredApps: Set<String>,
    val installedApprovedApps: Set<String>,
    val unavailableApprovedApps: Set<String>,
    val safeToActivate: Boolean
)

fun ModeConfig.validateAllowlist(installedPackages: Set<String>?): AllowlistValidationReport {
    if (!allowlistMode) {
        return AllowlistValidationReport(
            isAllowlist = false,
            configuredApps = apps,
            installedApprovedApps = apps,
            unavailableApprovedApps = emptySet(),
            safeToActivate = true
        )
    }
    if (apps.isEmpty()) {
        return AllowlistValidationReport(
            isAllowlist = true,
            configuredApps = emptySet(),
            installedApprovedApps = emptySet(),
            unavailableApprovedApps = emptySet(),
            safeToActivate = false
        )
    }
    if (installedPackages == null) {
        return AllowlistValidationReport(
            isAllowlist = true,
            configuredApps = apps,
            installedApprovedApps = apps,
            unavailableApprovedApps = emptySet(),
            safeToActivate = true
        )
    }
    val installed = apps.intersect(installedPackages)
    val unavailable = apps - installed
    return AllowlistValidationReport(
        isAllowlist = true,
        configuredApps = apps,
        installedApprovedApps = installed,
        unavailableApprovedApps = unavailable,
        safeToActivate = installed.isNotEmpty()
    )
}

data class StrictExitProof(
    val sessionId: Long,
    val issuedAtWallMs: Long,
    val unlockAtWallMs: Long,
    val issuedAtElapsedMs: Long? = null,
    val unlockAtElapsedMs: Long? = null,
    val expectedAction: TransitionAction? = null,
    val bootCount: Int = -1,
    val nonce: String = ""
) {
    fun isValidFor(
        activeSessionId: Long,
        nowWallMs: Long,
        nowElapsedMs: Long? = null,
        requestedAction: TransitionAction? = null,
        nowBootCount: Int = -1,
        consumedNonces: Set<String> = emptySet()
    ): Boolean {
        if (sessionId != activeSessionId) return false
        if (expectedAction != null && requestedAction != null && expectedAction != requestedAction) return false
        if (nonce.isNotBlank() && nonce in consumedNonces) return false
        if (bootCount >= 0 && nowBootCount >= 0 && bootCount != nowBootCount) return false
        if (issuedAtElapsedMs != null && unlockAtElapsedMs != null && nowElapsedMs != null) {
            if (unlockAtElapsedMs < issuedAtElapsedMs + SessionExitPolicy.STRICT_EXIT_DELAY_MS) return false
            return nowElapsedMs >= unlockAtElapsedMs && nowElapsedMs - unlockAtElapsedMs <= PROOF_VALIDITY_WINDOW_MS
        }
        if (unlockAtWallMs < issuedAtWallMs + SessionExitPolicy.STRICT_EXIT_DELAY_MS) return false
        return nowWallMs >= unlockAtWallMs && nowWallMs - unlockAtWallMs <= PROOF_VALIDITY_WINDOW_MS
    }

    companion object {
        const val PROOF_VALIDITY_WINDOW_MS = 5 * MINUTE_MS
    }
}

enum class TransitionAction {
    START_STANDALONE,
    START_MODE,
    SWITCH_MODE,
    FINISH_EARLY,
    PAUSE_RESUME,
    NATURAL_COMPLETE,
    SCHEDULE_RECONCILE
}

data class ActiveSessionDescriptor(
    val sessionId: Long,
    val modeId: String?,
    val strict: Boolean,
    val kidsLocked: Boolean,
    val allowPauseResume: Boolean = true
)

data class TransitionRequest(
    val action: TransitionAction,
    val targetMode: ModeConfig? = null,
    val activeSession: ActiveSessionDescriptor? = null,
    val caregiverAuthenticated: Boolean = false,
    val replaceActiveConfirmed: Boolean = false,
    val strictExitProof: StrictExitProof? = null,
    val installedUserPackages: Set<String>? = null,
    val nowWallMs: Long = 0L,
    val nowElapsedMs: Long? = null,
    val nowBootCount: Int = -1,
    val consumedProofNonces: Set<String> = emptySet()
)

sealed interface TransitionResult {
    data object Allowed : TransitionResult
    data class RequiresStrictDelay(val sessionId: Long, val remainingSeconds: Long) : TransitionResult
    data object RequiresCaregiverPin : TransitionResult
    data object RequiresReplaceConfirmation : TransitionResult
    data class InvalidAllowlist(val report: AllowlistValidationReport) : TransitionResult
    data object FutureScopedDenied : TransitionResult
    data object ModeNotFound : TransitionResult
    data object PauseNotAllowed : TransitionResult
}

object SessionTransitionPolicy {
    fun evaluate(req: TransitionRequest): TransitionResult {
        val active = req.activeSession
        val kidsLocked = active?.kidsLocked == true

        when (req.action) {
            TransitionAction.NATURAL_COMPLETE,
            TransitionAction.SCHEDULE_RECONCILE -> {
                if (req.targetMode?.futureScoped == true) return TransitionResult.FutureScopedDenied
                val target = req.targetMode
                if (target != null && target.allowlistMode) {
                    val report = target.validateAllowlist(req.installedUserPackages)
                    if (!report.safeToActivate) return TransitionResult.InvalidAllowlist(report)
                }
                return TransitionResult.Allowed
            }
            TransitionAction.PAUSE_RESUME -> {
                if (active == null) return TransitionResult.Allowed
                if (kidsLocked && !req.caregiverAuthenticated) return TransitionResult.RequiresCaregiverPin
                if (!active.allowPauseResume) return TransitionResult.PauseNotAllowed
                return TransitionResult.Allowed
            }
            TransitionAction.FINISH_EARLY -> {
                if (active == null) return TransitionResult.Allowed
                if (kidsLocked && !req.caregiverAuthenticated) return TransitionResult.RequiresCaregiverPin
                if (active.strict) {
                    val proof = req.strictExitProof
                    if (proof == null || !proof.isValidFor(
                            activeSessionId = active.sessionId,
                            nowWallMs = req.nowWallMs,
                            nowElapsedMs = req.nowElapsedMs,
                            requestedAction = req.action,
                            nowBootCount = req.nowBootCount,
                            consumedNonces = req.consumedProofNonces
                        )
                    ) {
                        val remSecs = computeRemainingProofSecs(proof, active.sessionId, req)
                        return TransitionResult.RequiresStrictDelay(active.sessionId, remSecs)
                    }
                }
                return TransitionResult.Allowed
            }
            TransitionAction.START_STANDALONE,
            TransitionAction.START_MODE,
            TransitionAction.SWITCH_MODE -> {
                if (req.action != TransitionAction.START_STANDALONE) {
                    val target = req.targetMode ?: return TransitionResult.ModeNotFound
                    if (target.futureScoped || !target.enabled) return TransitionResult.FutureScopedDenied
                    if (target.allowlistMode) {
                        val report = target.validateAllowlist(req.installedUserPackages)
                        if (!report.safeToActivate) return TransitionResult.InvalidAllowlist(report)
                    }
                }
                if (active != null) {
                    if (kidsLocked && !req.caregiverAuthenticated) return TransitionResult.RequiresCaregiverPin
                    if (active.strict) {
                        val proof = req.strictExitProof
                        if (proof == null || !proof.isValidFor(
                                activeSessionId = active.sessionId,
                                nowWallMs = req.nowWallMs,
                                nowElapsedMs = req.nowElapsedMs,
                                requestedAction = req.action,
                                nowBootCount = req.nowBootCount,
                                consumedNonces = req.consumedProofNonces
                            )
                        ) {
                            val remSecs = computeRemainingProofSecs(proof, active.sessionId, req)
                            return TransitionResult.RequiresStrictDelay(active.sessionId, remSecs)
                        }
                    } else if (!req.replaceActiveConfirmed) {
                        return TransitionResult.RequiresReplaceConfirmation
                    }
                }
                return TransitionResult.Allowed
            }
        }
    }

    private fun computeRemainingProofSecs(
        proof: StrictExitProof?,
        activeSessionId: Long,
        req: TransitionRequest
    ): Long {
        if (proof == null || proof.sessionId != activeSessionId) {
            return SessionExitPolicy.STRICT_EXIT_DELAY_MS / 1000L
        }
        if (proof.expectedAction != null && proof.expectedAction != req.action) {
            return SessionExitPolicy.STRICT_EXIT_DELAY_MS / 1000L
        }
        if (proof.nonce.isNotBlank() && proof.nonce in req.consumedProofNonces) {
            return SessionExitPolicy.STRICT_EXIT_DELAY_MS / 1000L
        }
        if (proof.bootCount >= 0 && req.nowBootCount >= 0 && proof.bootCount != req.nowBootCount) {
            return SessionExitPolicy.STRICT_EXIT_DELAY_MS / 1000L
        }
        val rem = if (proof.unlockAtElapsedMs != null && req.nowElapsedMs != null) {
            ((proof.unlockAtElapsedMs - req.nowElapsedMs).coerceAtLeast(0L) + 999L) / 1000L
        } else {
            ((proof.unlockAtWallMs - req.nowWallMs).coerceAtLeast(0L) + 999L) / 1000L
        }
        return rem.coerceIn(1L, SessionExitPolicy.STRICT_EXIT_DELAY_MS / 1000L)
    }
}
