package com.stillfocus.app.ui

import android.content.Context
import com.stillfocus.app.FocusScheduler
import com.stillfocus.app.Session
import com.stillfocus.app.StoreSnapshot
import com.stillfocus.app.UsageTracker
import com.stillfocus.app.hasBlocking
import com.stillfocus.core.MINUTE_MS
import com.stillfocus.core.isStandaloneSessionId
import java.time.Instant
import java.time.ZoneId

data class PremiumHomeUiState(
    val todayMinutes: Int,
    val activeSession: Boolean,
    val shieldReady: Boolean,
    val gardenCount: Int,
    val blockedAppsCount: Int
)

data class PremiumShieldUiState(
    val accessibilityReady: Boolean,
    val usageAccessReady: Boolean,
    val notificationReady: Boolean,
    val exactAlarmReady: Boolean,
    val blockedAppsCount: Int,
    val youtubeStudyActive: Boolean,
    val strictActive: Boolean
)

fun StoreSnapshot.toPremiumHomeUiState(
    context: Context,
    nowWallMs: Long = System.currentTimeMillis()
): PremiumHomeUiState {
    return PremiumHomeUiState(
        todayMinutes = computeTodayFocusMinutes(history, nowWallMs),
        activeSession = isSessionActive(),
        shieldReady = hasBlocking(context),
        gardenCount = computeGardenCount(history),
        blockedAppsCount = resolveBlockedAppsCount(this)
    )
}

internal fun computeTodayFocusMinutes(
    history: List<Session>,
    nowWallMs: Long,
    zone: ZoneId = ZoneId.systemDefault()
): Int {
    val today = Instant.ofEpochMilli(nowWallMs).atZone(zone).toLocalDate()
    val todayFocusMs = history
        .filter { it.kind == "focus" && it.finished != null }
        .filter { Instant.ofEpochMilli(it.start).atZone(zone).toLocalDate() == today }
        .sumOf { it.actual }
    return (todayFocusMs / MINUTE_MS).toInt()
}

internal fun computeGardenCount(history: List<Session>): Int =
    history.count { it.kind == "focus" && it.finished != null }

internal fun resolveBlockedAppsCount(snap: StoreSnapshot): Int {
    val activeModeObj = snap.activeMode
        ?.takeUnless { isStandaloneSessionId(it.modeId) }
        ?.let { am -> snap.modes.firstOrNull { it.id == am.modeId } }
    return activeModeObj?.apps?.size
        ?: snap.timedAppBlock?.packages?.size
        ?: snap.focusBlockSelection.size.takeIf { it > 0 }
        ?: snap.rules.count { it.blocked }
}

fun StoreSnapshot.toPremiumShieldUiState(context: Context): PremiumShieldUiState {
    val activeModeObj = activeMode
        ?.takeUnless { isStandaloneSessionId(it.modeId) }
        ?.let { am -> modes.firstOrNull { it.id == am.modeId } }
    val ytMode = modes.firstOrNull { it.id == "youtube_study" }

    return PremiumShieldUiState(
        accessibilityReady = hasBlocking(context),
        usageAccessReady = UsageTracker.hasUsageAccess(context),
        notificationReady = FocusScheduler.hasNotificationPermission(context),
        exactAlarmReady = FocusScheduler.isExactAlarmPermitted(context),
        blockedAppsCount = resolveBlockedAppsCount(this),
        youtubeStudyActive = activeModeObj?.youtubeStudyOnly == true || ytMode?.enabled == true || ytBlockHome || ytBlockComments,
        strictActive = isStrictActive()
    )
}

internal fun computeProgressFraction(totalMs: Long, remainingMs: Long, isStopwatch: Boolean): Float {
    if (isStopwatch) return 1f
    val total = totalMs.coerceAtLeast(1L)
    return ((total - remainingMs).toFloat() / total.toFloat()).coerceIn(0f, 1f)
}

fun StoreSnapshot.activeProgressFraction(
    context: Context,
    nowWallMs: Long = System.currentTimeMillis(),
    nowElapsedMs: Long = android.os.SystemClock.elapsedRealtime()
): Float {
    val am = activeMode
    if (am != null) {
        return computeProgressFraction(
            totalMs = am.clock.durationMs,
            remainingMs = effectiveRemainingMs(context, nowWallMs, nowElapsedMs),
            isStopwatch = am.clock.stopwatchMode
        )
    }
    val legacy = active ?: return 0f
    return computeProgressFraction(
        totalMs = legacy.duration,
        remainingMs = legacy.remaining(context),
        isStopwatch = false
    )
}

