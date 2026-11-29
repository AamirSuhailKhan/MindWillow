package com.stillfocus.core

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class Milestone4CoreTest {

    @Test
    fun pomodoro_completion_is_idempotent_across_alarm_and_ui_races() {
        val first = PomodoroCompletionPolicy.evaluate(
            sessionId = 42L,
            wasFocusWorkSession = true,
            pomodoroEnabled = true,
            lastHandledSessionId = 41L
        )
        assertTrue(first.shouldNotify)
        assertTrue(first.shouldAutoStartBreak)
        assertFalse(first.shouldShowInAppBreakDialog)
        assertEquals(42L, first.nextHandledSessionId)

        // Second wakeup for the same sessionId must do nothing
        val duplicate = PomodoroCompletionPolicy.evaluate(
            sessionId = 42L,
            wasFocusWorkSession = true,
            pomodoroEnabled = true,
            lastHandledSessionId = first.nextHandledSessionId
        )
        assertFalse(duplicate.shouldNotify)
        assertFalse(duplicate.shouldAutoStartBreak)
        assertFalse(duplicate.shouldShowInAppBreakDialog)
    }

    @Test
    fun manual_focus_without_pomodoro_prompts_dialog_while_break_completion_does_not_chain() {
        val manual = PomodoroCompletionPolicy.evaluate(
            sessionId = 7L,
            wasFocusWorkSession = true,
            pomodoroEnabled = false,
            lastHandledSessionId = 0L
        )
        assertTrue(manual.shouldNotify)
        assertFalse(manual.shouldAutoStartBreak)
        assertTrue(manual.shouldShowInAppBreakDialog)

        val breakEnd = PomodoroCompletionPolicy.evaluate(
            sessionId = 8L,
            wasFocusWorkSession = false,
            pomodoroEnabled = true,
            lastHandledSessionId = manual.nextHandledSessionId
        )
        assertFalse(breakEnd.shouldNotify)
        assertFalse(breakEnd.shouldAutoStartBreak)
        assertFalse(breakEnd.shouldShowInAppBreakDialog)
        assertEquals(8L, breakEnd.nextHandledSessionId)
    }

    @Test
    fun floating_pill_bounds_clamp_safely_in_portrait_and_landscape() {
        val p1 = FloatingPillBoundsPolicy.clamp(
            x = -200,
            y = 5000,
            screenWidthPx = 720,
            screenHeightPx = 1600,
            pillWidthPx = 220,
            pillHeightPx = 80,
            marginPx = 24,
            topSafePx = 64,
            bottomSafePx = 96
        )
        assertEquals(24, p1.x)
        assertEquals(1600 - 80 - 96, p1.y)

        val landscape = FloatingPillBoundsPolicy.clamp(
            x = 1800,
            y = 10,
            screenWidthPx = 1600,
            screenHeightPx = 720,
            pillWidthPx = 240,
            pillHeightPx = 80,
            marginPx = 24,
            topSafePx = 64,
            bottomSafePx = 96
        )
        assertEquals(1600 - 240 - 24, landscape.x)
        assertEquals(64, landscape.y)
    }
}
