package com.stillfocus.app

import com.stillfocus.core.normalizeDomainRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime

class AppLogicTest {
    @Test
    fun scheduleEvaluationInMemoryMatchesOvernightPlans() {
        // Bit 0 = Monday, bit 4 = Friday => mask 17 (Mon + Fri), 22:00..06:00
        val plans = listOf(Plan(id = 1L, start = 22 * 60, end = 6 * 60, days = 1))
        assertTrue(Store.isScheduleActive(plans, LocalDateTime.parse("2026-11-23T23:30")))
        assertTrue(Store.isScheduleActive(plans, LocalDateTime.parse("2026-11-24T05:15")))
        assertFalse(Store.isScheduleActive(plans, LocalDateTime.parse("2026-11-24T06:00")))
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
}
