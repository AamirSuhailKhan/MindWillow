package com.stillfocus.core

data class CompletionOutcome(
    val shouldNotify: Boolean,
    val shouldAutoStartBreak: Boolean,
    val shouldShowInAppBreakDialog: Boolean,
    val nextHandledSessionId: Long
)

/**
 * Deterministic, idempotent state transition for naturally expired focus sessions.
 * Ensures foreground UI ticks, background alarms, and Accessibility ticks can never
 * double-post notifications or start duplicate Pomodoro break cycles.
 */
object PomodoroCompletionPolicy {
    fun evaluate(
        sessionId: Long,
        wasFocusWorkSession: Boolean,
        pomodoroEnabled: Boolean,
        lastHandledSessionId: Long
    ): CompletionOutcome {
        if (sessionId <= 0L || sessionId <= lastHandledSessionId) {
            return CompletionOutcome(
                shouldNotify = false,
                shouldAutoStartBreak = false,
                shouldShowInAppBreakDialog = false,
                nextHandledSessionId = maxOf(lastHandledSessionId, sessionId)
            )
        }
        if (!wasFocusWorkSession) {
            return CompletionOutcome(
                shouldNotify = false,
                shouldAutoStartBreak = false,
                shouldShowInAppBreakDialog = false,
                nextHandledSessionId = sessionId
            )
        }
        return CompletionOutcome(
            shouldNotify = true,
            shouldAutoStartBreak = pomodoroEnabled,
            shouldShowInAppBreakDialog = !pomodoroEnabled,
            nextHandledSessionId = sessionId
        )
    }
}

data class ClampedPoint(val x: Int, val y: Int)

/**
 * Keeps the draggable floating focus timer pill safely inside visible screen bounds
 * across drag gestures, font/density scaling, and portrait/landscape rotation.
 */
object FloatingPillBoundsPolicy {
    fun clamp(
        x: Int,
        y: Int,
        screenWidthPx: Int,
        screenHeightPx: Int,
        pillWidthPx: Int,
        pillHeightPx: Int,
        marginPx: Int,
        topSafePx: Int,
        bottomSafePx: Int
    ): ClampedPoint {
        val safeW = pillWidthPx.coerceAtLeast(1)
        val safeH = pillHeightPx.coerceAtLeast(1)
        val maxX = (screenWidthPx - safeW - marginPx).coerceAtLeast(marginPx)
        val maxY = (screenHeightPx - safeH - bottomSafePx).coerceAtLeast(topSafePx)
        return ClampedPoint(
            x = x.coerceIn(marginPx, maxX),
            y = y.coerceIn(topSafePx, maxY)
        )
    }
}
