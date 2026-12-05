package com.stillfocus.core

import java.time.LocalDateTime

/**
 * Pure policy filter deciding whether an incoming Android status-bar notification may be
 * dismissed locally during active focus/restriction windows.
 *
 * Strictly evaluates package identity, category tag, and ongoing flag — never inspects message
 * bodies, titles, sender names, or private notification extras.
 */
object NotificationFilterPolicy {
    private val essentialCategories = setOf(
        "call",
        "alarm",
        "sys",
        "err",
        "transport",
        "progress"
    )

    private val essentialPackages = setOf(
        "android",
        "com.android.systemui",
        "com.android.phone",
        "com.android.dialer",
        "com.google.android.dialer",
        "com.android.server.telecom",
        "com.android.deskclock",
        "com.google.android.deskclock",
        "com.android.emergency",
        "com.android.settings"
    )

    fun shouldDismiss(
        pkg: String,
        ownPkg: String,
        category: String?,
        isOngoing: Boolean,
        protectedPackages: Set<String>,
        listenerEnabled: Boolean,
        userOptedIn: Boolean,
        restrictedPackagesNow: Set<String>,
        excludedEssentialApps: Set<String> = emptySet()
    ): Boolean {
        if (!listenerEnabled || !userOptedIn) return false
        if (isOngoing) return false
        if (pkg.isBlank() || pkg == ownPkg || pkg in protectedPackages || pkg in essentialPackages) return false
        if (pkg in excludedEssentialApps) return false
        val normCat = category?.trim()?.lowercase().orEmpty()
        if (normCat in essentialCategories) return false
        return pkg in restrictedPackagesNow
    }

    fun resolveRestrictedPackages(
        blockedRulePackages: Set<String>,
        timedAppBlock: TimedAppBlock?,
        activeModeId: String?,
        activeModeClock: ActiveModeClock?,
        modes: List<ModeConfig>,
        nowWall: Long,
        nowElapsed: Long,
        bootCount: Int,
        nowLocal: LocalDateTime
    ): Set<String> {
        val restricted = HashSet<String>(blockedRulePackages)
        timedAppBlock?.takeIf { it.isActive(nowWall, nowElapsed, bootCount) }?.packages?.let {
            restricted.addAll(it)
        }
        if (!activeModeId.isNullOrBlank() &&
            activeModeClock != null &&
            !activeModeClock.paused &&
            activeModeClock.remaining(nowWall, nowElapsed, bootCount) > 0L
        ) {
            val mode = modes.firstOrNull { it.id == activeModeId }
            if (mode != null && !mode.allowlistMode) {
                restricted.addAll(mode.apps)
            }
        }
        modes
            .filter { !it.futureScoped && it.enabled && it.scheduleEnabled && it.isScheduledActive(nowLocal) && !it.allowlistMode }
            .forEach { restricted.addAll(it.apps) }
        return restricted
    }
}
