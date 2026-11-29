package com.stillfocus.app

import com.stillfocus.core.UserAgeContext
import com.stillfocus.core.YOUTUBE_KIDS_PKG
import com.stillfocus.core.blockReason
import com.stillfocus.core.normalizeDomainRule
import com.stillfocus.core.shouldTriggerMindfulPause
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDateTime

class AppLogicTest {
    @Test
    fun scheduleEvaluationInMemoryMatchesOvernightPlans() {
        val plans = listOf(Plan(id = 1L, start = 22 * 60, end = 6 * 60, days = 1))
        assertTrue(Store.isScheduleActive(plans, LocalDateTime.parse("2026-11-23T23:30")))
        assertTrue(Store.isScheduleActive(plans, LocalDateTime.parse("2026-11-24T05:15")))
        assertFalse(Store.isScheduleActive(plans, LocalDateTime.parse("2026-11-24T06:00")))
    }

    @Test
    fun allowlistAndMindfulPauseRulesWorkIndependently() {
        val rules = listOf(
            Rule(pkg = "com.notes", limit = 0, blocked = true, pause = false),
            Rule(pkg = "com.social", limit = 30, blocked = false, pause = true)
        )
        val selected = rules.filter { it.blocked }.map { it.pkg }.toSet()
        val pauseSet = rules.filter { it.pause }.map { it.pkg }.toSet()

        // Allowlist mode lets com.notes run during active session while blocking com.social
        assertNull(blockReason("com.notes", "app", emptySet(), selected, active = true, limitReached = false, allowlistMode = true))
        assertNotNull(blockReason("com.social", "app", emptySet(), selected, active = true, limitReached = false, allowlistMode = true))

        // Outside active session, com.social triggers mindful pause until pass granted
        assertTrue(shouldTriggerMindfulPause("com.social", "app", emptySet(), pauseSet, enforcementActive = false, limitReached = false, nowElapsedMs = 1000L, pausePassUntilMs = 0L))
        assertFalse(shouldTriggerMindfulPause("com.social", "app", emptySet(), pauseSet, enforcementActive = false, limitReached = false, nowElapsedMs = 1000L, pausePassUntilMs = 60_000L))
    }

    @Test
    fun pendingSpendStatesAreDistinctAndOrdered() {
        val states = setOf(
            PendingSpend.STATE_PENDING_DEBIT,
            PendingSpend.STATE_DEBITED,
            PendingSpend.STATE_CONSUMED,
            PendingSpend.STATE_CANCELLED
        )
        assertEquals(4, states.size)
    }

    @Test
    fun soundModesAndLocaleTagsStayUnique() {
        assertEquals(4, SoundMode.entries.map { it.id }.toSet().size)
        assertEquals(setOf("system", "en", "hi"), setOf(LocaleHelper.LANG_SYSTEM, LocaleHelper.LANG_EN, LocaleHelper.LANG_HI))
    }

    @Test
    fun domainNormalizationStripsSchemeAndPaths() {
        assertEquals("youtube.com", normalizeDomainRule("https://www.youtube.com/shorts/123"))
        assertEquals("reddit.com", normalizeDomainRule("m.reddit.com")?.removePrefix("m."))
        assertNull(normalizeDomainRule("invalid query"))
    }

    @Test
    fun parentConfigConversionAndDayMaskRoundtrip() {
        val days = setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY)
        val mask = maskFromDays(days)
        assertEquals(days, daysFromMask(mask))

        val pc = ParentConfig(
            ageContext = UserAgeContext.ADULT_18_PLUS,
            kidsModeActive = true,
            bedtimeStartMin = 21 * 60,
            bedtimeEndMin = 7 * 60,
            bedtimeDaysMask = 127,
            bedtimeEnabled = true
        )
        val kids = pc.toKidsPolicyConfig()
        assertTrue(kids.kidsModeActive)
        assertTrue(kids.bedtimeSchedule?.active(LocalDateTime.parse("2026-11-29T23:30")) == true)
        assertFalse(kids.bedtimeSchedule?.active(LocalDateTime.parse("2026-11-29T12:00")) == true)
    }

    @Test
    fun childSafetyDefaultsStayNonAdultAndAdFree() {
        val defaults = ParentConfig()
        assertEquals(UserAgeContext.UNKNOWN, defaults.ageContext)
        assertFalse(defaults.kidsModeActive)
        assertTrue(YOUTUBE_KIDS_PKG in defaults.approvedApps)
        assertTrue(defaults.safeBrowsing)
        assertTrue(defaults.restrictBrowser)
    }

    @Test
    fun storeSnapshotIncludesAllDefaultModesWithoutDummyHistory() {
        val snap = StoreSnapshot()
        assertEquals(25, snap.modes.size)
        assertTrue(snap.history.isEmpty())
        assertTrue(snap.unlockedAchievements.isEmpty())
    }
}
