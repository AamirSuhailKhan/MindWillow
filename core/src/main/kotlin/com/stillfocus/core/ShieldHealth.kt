package com.stillfocus.core

import java.time.DayOfWeek
import java.time.LocalDateTime

enum class ShieldOverallStatus {
    ACTIVE_READY,
    SERVICE_INTERRUPTED,
    OFF_RESTRICTED_SETTINGS_LIKELY,
    OFF_NEEDS_SETUP
}

enum class ShieldProtectionStage {
    TURNED_OFF,
    INTERRUPTED,
    PAUSED,
    ACTIVE_ENFORCING,
    READY_ARMED
}

data class NextScheduledRestriction(
    val sourceType: ScheduleSourceType,
    val label: String,
    val modeTemplateKey: String?,
    val daysAhead: Int,
    val startMin: Int,
    val dayOfWeek: DayOfWeek
) {
    enum class ScheduleSourceType {
        SHIELD_PLAN,
        MODE_SCHEDULE,
        KIDS_SCHOOL,
        KIDS_BEDTIME
    }
}

data class ShieldStatusSummary(
    val stage: ShieldProtectionStage,
    val accessibilityPermissionGranted: Boolean,
    val serviceBound: Boolean,
    val configuredBlockedApps: Int,
    val configuredLimitsCount: Int,
    val configuredPauseCount: Int,
    val configuredShortsEnabled: Boolean,
    val configuredAllowlistMode: Boolean,
    val enforcingSessionOrMode: Boolean,
    val enforcingKids: Boolean,
    val enforcingSchedule: Boolean,
    val enforcingAlwaysOnMonitors: Boolean,
    val activeModeId: String?,
    val activeLabel: String?,
    val activeRestrictedAppsCount: Int,
    val limitedByUsageAccess: Boolean,
    val nextScheduled: NextScheduledRestriction?
)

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

/**
 * Separates OS Accessibility permission, live bound service state, configured future rules,
 * currently active session/schedule enforcement, upcoming schedules, and limited capabilities
 * (such as daily time limits unavailable without Usage Access).
 */
object ShieldStatusEvaluator {
    fun evaluate(
        health: ShieldHealthSnapshot,
        nowLocal: LocalDateTime,
        configuredBlockedApps: Int,
        configuredLimitsCount: Int,
        configuredPauseCount: Int,
        configuredShortsEnabled: Boolean,
        configuredAllowlistMode: Boolean,
        hasAnyModeDailyLimits: Boolean = false,
        activeSessionOrModeLabel: String? = null,
        activeModeConfig: ModeConfig? = null,
        activeScheduledModes: List<ModeConfig> = emptyList(),
        shieldSchedules: List<Schedule> = emptyList(),
        scheduledModeCandidates: List<ModeConfig> = emptyList(),
        kidsPolicy: KidsPolicyConfig = KidsPolicyConfig(),
        timedBlockedApps: Int = 0
    ): ShieldStatusSummary {
        val activeSession = activeModeConfig != null || !activeSessionOrModeLabel.isNullOrBlank()
        val kidsActiveNow = kidsPolicy.kidsModeActive ||
            kidsPolicy.schoolSchedule?.active(nowLocal) == true ||
            kidsPolicy.bedtimeSchedule?.active(nowLocal) == true
        val shieldSchedActiveNow = shieldSchedules.any { it.active(nowLocal) }
        val modeSchedActiveNow = activeScheduledModes.any { !it.futureScoped && it.enabled }
        val enforcingSchedule = shieldSchedActiveNow || modeSchedActiveNow

        val alwaysOnLimitsEffective = (configuredLimitsCount > 0 || hasAnyModeDailyLimits) && health.usageStatsGranted
        val alwaysOnMonitors = configuredShortsEnabled || configuredPauseCount > 0 || alwaysOnLimitsEffective
        val enforcingNow = kidsActiveNow || timedBlockedApps > 0 || activeSession || enforcingSchedule || alwaysOnMonitors

        val stage = when {
            !health.accessibilitySettingEnabled -> ShieldProtectionStage.TURNED_OFF
            !health.serviceBound || health.serviceInterrupted -> ShieldProtectionStage.INTERRUPTED
            health.temporarilyPaused && activeModeConfig?.strictMode != true && !kidsActiveNow && timedBlockedApps == 0 -> ShieldProtectionStage.PAUSED
            enforcingNow -> ShieldProtectionStage.ACTIVE_ENFORCING
            else -> ShieldProtectionStage.READY_ARMED
        }

        val limitedByUsageAccess = !health.usageStatsGranted && (configuredLimitsCount > 0 || hasAnyModeDailyLimits)

        val enforcedAppsNow = buildSet {
            if (activeSession || shieldSchedActiveNow) {
                activeModeConfig?.apps?.let { addAll(it) }
            }
            if (enforcingSchedule) {
                activeScheduledModes.forEach { addAll(it.apps) }
            }
        }
        val activeCount = when {
            kidsActiveNow -> kidsPolicy.approvedApps.size
            activeModeConfig != null -> maxOf(enforcedAppsNow.size, configuredBlockedApps)
            activeSession || shieldSchedActiveNow -> maxOf(configuredBlockedApps, enforcedAppsNow.size)
            enforcingSchedule -> enforcedAppsNow.size
            else -> 0
        }.let { maxOf(it, timedBlockedApps) }

        val activeLabel = when {
            kidsPolicy.bedtimeSchedule?.active(nowLocal) == true -> "Kids Bedtime"
            kidsPolicy.schoolSchedule?.active(nowLocal) == true -> "School Schedule"
            kidsPolicy.kidsModeActive -> "Kids Mode"
            !activeSessionOrModeLabel.isNullOrBlank() -> activeSessionOrModeLabel
            activeModeConfig != null -> activeModeConfig.name
            modeSchedActiveNow -> activeScheduledModes.firstOrNull { !it.futureScoped && it.enabled }?.name
            else -> null
        }

        val nextScheduled = findNextScheduledRestriction(
            nowLocal = nowLocal,
            shieldSchedules = shieldSchedules,
            scheduledModes = scheduledModeCandidates,
            kidsPolicy = kidsPolicy
        )

        return ShieldStatusSummary(
            stage = stage,
            accessibilityPermissionGranted = health.accessibilitySettingEnabled,
            serviceBound = health.serviceBound && !health.serviceInterrupted,
            configuredBlockedApps = configuredBlockedApps,
            configuredLimitsCount = configuredLimitsCount,
            configuredPauseCount = configuredPauseCount,
            configuredShortsEnabled = configuredShortsEnabled,
            configuredAllowlistMode = configuredAllowlistMode,
            enforcingSessionOrMode = activeSession,
            enforcingKids = kidsActiveNow,
            enforcingSchedule = enforcingSchedule,
            enforcingAlwaysOnMonitors = alwaysOnMonitors,
            activeModeId = activeModeConfig?.id,
            activeLabel = activeLabel,
            activeRestrictedAppsCount = activeCount,
            limitedByUsageAccess = limitedByUsageAccess,
            nextScheduled = nextScheduled
        )
    }

    fun findNextScheduledRestriction(
        nowLocal: LocalDateTime,
        shieldSchedules: List<Schedule>,
        scheduledModes: List<ModeConfig>,
        kidsPolicy: KidsPolicyConfig
    ): NextScheduledRestriction? {
        val currentMin = nowLocal.hour * 60 + nowLocal.minute
        var best: NextScheduledRestriction? = null
        var bestOffsetMinutes = Int.MAX_VALUE

        fun consider(
            schedule: Schedule,
            sourceType: NextScheduledRestriction.ScheduleSourceType,
            label: String,
            modeTemplateKey: String?
        ) {
            if (schedule.startMinute == schedule.endMinute || schedule.days.isEmpty()) return
            for (daysAhead in 0..7) {
                val dow = nowLocal.toLocalDate().plusDays(daysAhead.toLong()).dayOfWeek
                if (dow !in schedule.days) continue
                if (daysAhead == 0 && schedule.startMinute <= currentMin) continue
                val offset = daysAhead * 1440 + (schedule.startMinute - currentMin)
                if (offset in 1 until bestOffsetMinutes) {
                    bestOffsetMinutes = offset
                    best = NextScheduledRestriction(
                        sourceType = sourceType,
                        label = label,
                        modeTemplateKey = modeTemplateKey,
                        daysAhead = daysAhead,
                        startMin = schedule.startMinute,
                        dayOfWeek = dow
                    )
                }
                break
            }
        }

        shieldSchedules.forEach { sched ->
            consider(
                schedule = sched,
                sourceType = NextScheduledRestriction.ScheduleSourceType.SHIELD_PLAN,
                label = "Focus schedule",
                modeTemplateKey = null
            )
        }
        scheduledModes.filter { !it.futureScoped && it.enabled && it.scheduleEnabled }.forEach { mode ->
            consider(
                schedule = Schedule(mode.scheduleStartMin, mode.scheduleEndMin, mode.scheduleDays),
                sourceType = NextScheduledRestriction.ScheduleSourceType.MODE_SCHEDULE,
                label = mode.name,
                modeTemplateKey = mode.templateKey
            )
        }
        kidsPolicy.schoolSchedule?.let { sched ->
            consider(
                schedule = sched,
                sourceType = NextScheduledRestriction.ScheduleSourceType.KIDS_SCHOOL,
                label = "School Schedule",
                modeTemplateKey = null
            )
        }
        kidsPolicy.bedtimeSchedule?.let { sched ->
            consider(
                schedule = sched,
                sourceType = NextScheduledRestriction.ScheduleSourceType.KIDS_BEDTIME,
                label = "Kids Bedtime",
                modeTemplateKey = null
            )
        }
        return best
    }
}
