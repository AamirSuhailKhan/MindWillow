package com.stillfocus.core

enum class ShieldOverallStatus {
    ACTIVE_READY,
    SERVICE_INTERRUPTED,
    OFF_RESTRICTED_SETTINGS_LIKELY,
    OFF_NEEDS_SETUP
}

data class ShieldHealthSnapshot(
    val accessibilitySettingEnabled: Boolean,
    val serviceBound: Boolean,
    val serviceInterrupted: Boolean,
    val usageStatsGranted: Boolean,
    val notificationsGranted: Boolean,
    val exactAlarmsGranted: Boolean,
    val batteryOptimizationIgnored: Boolean,
    val likelySideloadRestricted: Boolean,
    val temporarilyPaused: Boolean = false
) {
    val canEnforceBlocking: Boolean
        get() = accessibilitySettingEnabled && serviceBound && !serviceInterrupted && !temporarilyPaused

    val overallStatus: ShieldOverallStatus
        get() = when {
            canEnforceBlocking -> ShieldOverallStatus.ACTIVE_READY
            accessibilitySettingEnabled && (!serviceBound || serviceInterrupted) -> ShieldOverallStatus.SERVICE_INTERRUPTED
            !accessibilitySettingEnabled && likelySideloadRestricted -> ShieldOverallStatus.OFF_RESTRICTED_SETTINGS_LIKELY
            else -> ShieldOverallStatus.OFF_NEEDS_SETUP
        }
}
