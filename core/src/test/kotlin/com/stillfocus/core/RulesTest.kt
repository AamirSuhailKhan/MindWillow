package com.stillfocus.core

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RulesTest {
    @Test
    fun monotonicTimerAndRebootFallback() {
        val clock = FocusClock(startWall = 100_000L, startElapsed = 1_000L, durationMs = 60_000L, bootCount = 4)
        assertEquals(30_000L, clock.remaining(nowWall = 1L, nowElapsed = 31_000L, currentBoot = 4))
        assertEquals(0L, clock.remaining(nowWall = 100_001L, nowElapsed = 61_001L, currentBoot = 4))
        assertEquals(30_000L, clock.remaining(nowWall = 130_000L, nowElapsed = 500L, currentBoot = 5))
        assertEquals(60_000L, clock.remaining(nowWall = 1L, nowElapsed = 500L, currentBoot = 5))
        assertEquals(0L, clock.elapsed(nowWall = 1L, nowElapsed = 500L, currentBoot = 5))
        assertEquals(60_000L, clock.elapsed(nowWall = 500_000L, nowElapsed = 500L, currentBoot = 5))
    }

    @Test
    fun scheduleDaytimeAndOvernightBoundaries() {
        val overnight = Schedule(22 * 60, 6 * 60, setOf(DayOfWeek.MONDAY))
        assertTrue(overnight.active(LocalDateTime.parse("2026-11-23T23:00")))
        assertTrue(overnight.active(LocalDateTime.parse("2026-11-24T05:59")))
        assertFalse(overnight.active(LocalDateTime.parse("2026-11-24T06:00")))
        assertFalse(overnight.active(LocalDateTime.parse("2026-11-25T01:00")))

        val equalBounds = Schedule(9 * 60, 9 * 60, setOf(DayOfWeek.MONDAY))
        assertFalse(equalBounds.active(LocalDateTime.parse("2026-11-23T09:00")))
    }

    @Test
    fun domainMatchingAndBrowserHostExtraction() {
        assertTrue(hostMatches("m.example.com", "example.com"))
        assertTrue(hostMatches("EXAMPLE.COM.", "example.com"))
        assertFalse(hostMatches("notexample.com", "example.com"))

        assertEquals("m.youtube.com", extractBrowserHost("https://m.youtube.com/shorts/abc"))
        assertEquals("youtube.com", extractBrowserHost("youtube.com/watch?v=123"))
        assertEquals("reddit.com", extractBrowserHost("reddit.com:443/r/study"))
        assertNull(extractBrowserHost("Search or type web address"))
        assertNull(extractBrowserHost("youtube.com study music"))
        assertNull(extractBrowserHost("chrome://settings"))
        assertNull(extractBrowserHost("about:blank"))

        assertEquals("youtube.com", normalizeDomainRule(" https://WWW.YouTube.com/shorts "))
        assertNull(normalizeDomainRule("not a domain"))
    }

    @Test
    fun packageSafetyBlocklistAllowlistAndMindfulPause() {
        assertNull(blockReason("dialer", "app", setOf("dialer"), setOf("dialer"), active = true, limitReached = true))
        assertFalse(safePackage("com.android.settings", "app", emptySet()))
        assertFalse(safePackage("com.android.systemui", "app", emptySet()))
        assertFalse(safePackage("app", "app", emptySet()))
        assertNotNull(blockReason("game", "app", emptySet(), setOf("game"), active = true, limitReached = false))
        assertNull(blockReason("notes", "app", emptySet(), setOf("game"), active = true, limitReached = false))
        assertEquals(
            "Daily limit reached",
            blockReason("game", "app", emptySet(), setOf("game"), active = false, limitReached = true)
        )

        // Study Allowlist mode: blocks non-allowlisted apps, permits selected study apps
        assertNull(blockReason("notes", "app", emptySet(), setOf("notes"), active = true, limitReached = false, allowlistMode = true))
        assertNotNull(blockReason("game", "app", emptySet(), setOf("notes"), active = true, limitReached = false, allowlistMode = true))

        // Mindful Pause eligibility outside active session & cooldown
        assertTrue(
            shouldTriggerMindfulPause(
                pkg = "social",
                own = "app",
                protected = emptySet(),
                pausePackages = setOf("social"),
                enforcementActive = false,
                limitReached = false,
                nowElapsedMs = 5000L,
                pausePassUntilMs = 0L
            )
        )
        assertFalse(
            shouldTriggerMindfulPause(
                pkg = "social",
                own = "app",
                protected = emptySet(),
                pausePackages = setOf("social"),
                enforcementActive = false,
                limitReached = false,
                nowElapsedMs = 5000L,
                pausePassUntilMs = 60_000L
            )
        )
    }

    @Test
    fun shortVideoDetectionAvoidsNormalPlayers() {
        assertTrue(shortVideo("com.google.android.youtube", setOf("com.google.android.youtube:id/reel_watch_player")))
        assertTrue(shortVideo("com.instagram.android", setOf("com.instagram.android:id/clips_viewer_view_pager")))
        assertTrue(shortVideo("com.facebook.katana", setOf("com.facebook.katana:id/reels_viewer")))
        assertFalse(shortVideo("com.google.android.youtube", setOf("com.google.android.youtube:id/player_view")))
        assertFalse(shortVideo("com.example.other", setOf("reel_watch_player")))
    }

    @Test
    fun streakAndGardenCalculations() {
        val today = LocalDate.of(2026, 11, 28)
        assertEquals(0, calculateStreak(emptySet(), today))
        assertEquals(2, calculateStreak(setOf(today, today.minusDays(1), today.minusDays(3)), today))
        // Yesterday's active streak remains intact before today's session finishes
        assertEquals(2, calculateStreak(setOf(today.minusDays(1), today.minusDays(2)), today))
        assertEquals(0, calculateStreak(setOf(today.minusDays(2)), today))

        val g = gardenSummary(75L * MINUTE_MS)
        assertEquals(3, g.leaves)
        assertEquals("sprout", g.stageKey)
        assertEquals(0f, g.progressToNextLeaf)
    }

    @Test
    fun usageEventsAggregationCapturesDurationAndLaunches() {
        val events = listOf(
            RawUsageEvent("com.game", 1000L, isForeground = true, isBackground = false),
            RawUsageEvent("com.game", 6000L, isForeground = false, isBackground = true),
            RawUsageEvent("com.study", 7000L, isForeground = true, isBackground = false),
            RawUsageEvent("com.study", 8000L, isForeground = false, isBackground = true),
            RawUsageEvent("com.study", 9000L, isForeground = true, isBackground = false)
        )
        val details = aggregateUsageDetails(events, windowStart = 2000L, windowEnd = 10_000L)
        assertEquals(4000L, details["com.game"]?.ms)
        assertEquals(0, details["com.game"]?.launches) // opened prior to windowStart
        assertEquals(2000L, details["com.study"]?.ms)
        assertEquals(2, details["com.study"]?.launches)

        // Missing background event on fast app switch + duplicate foreground burst dedupe
        val fastSwitch = listOf(
            RawUsageEvent("com.a", 1_000L, isForeground = true, isBackground = false),
            RawUsageEvent("com.a", 1_500L, isForeground = true, isBackground = false), // duplicate within 1500ms
            RawUsageEvent("com.b", 5_000L, isForeground = true, isBackground = false), // closes com.a at 5_000ms
            RawUsageEvent("com.b", 9_000L, isForeground = false, isBackground = true)
        )
        val fastDetails = aggregateUsageDetails(fastSwitch, windowStart = 0L, windowEnd = 10_000L)
        assertEquals(4_000L, fastDetails["com.a"]?.ms)
        assertEquals(1, fastDetails["com.a"]?.launches)
        assertEquals(4_000L, fastDetails["com.b"]?.ms)
        assertEquals(1, fastDetails["com.b"]?.launches)
    }
}
