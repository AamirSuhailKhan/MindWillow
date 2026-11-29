package com.stillfocus.core

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.LocalDate

class Milestone7CoreTest {
    @Test
    fun builtInModeCountExcludesFutureScopedModesAndCoversCategories() {
        val allModes = ModeCatalog.defaultModes()
        val builtInEnabledCount = allModes.count { !it.futureScoped && !it.id.startsWith("custom_") }
        val futureCount = allModes.count { it.futureScoped }

        assertEquals(24, builtInEnabledCount)
        assertEquals(1, futureCount)
        assertTrue(ModeCatalog.defaultModes().none { it.futureScoped && it.enabled })
    }

    @Test
    fun timetableBlocksExposeStructuredLocalizedReasonTypes() {
        val today = LocalDate.of(2026, 11, 29)
        val plan = generateStudyTimetable(
            subjects = listOf(
                TimetableInputSubject("Physics", unfinishedTasks = 0, unfinishedChapters = 2, nearestExamDate = today.plusDays(3)),
                TimetableInputSubject("Chemistry", unfinishedTasks = 1, unfinishedChapters = 3, nearestExamDate = today.plusDays(45)),
                TimetableInputSubject("Biology", unfinishedTasks = 4, unfinishedChapters = 0, nearestExamDate = null),
                TimetableInputSubject("General", unfinishedTasks = 0, unfinishedChapters = 0, nearestExamDate = null)
            ),
            dailyGoalMinutes = 120,
            today = today
        )
        assertEquals(4, plan.size)
        val physics = plan.first { it.subject == "Physics" }
        val chem = plan.first { it.subject == "Chemistry" }
        val bio = plan.first { it.subject == "Biology" }
        val general = plan.first { it.subject == "General" }

        assertEquals(TimetableReasonType.URGENT_EXAM, physics.reasonType)
        assertEquals(TimetableReasonType.PENDING_CHAPTERS, chem.reasonType)
        assertEquals(3, chem.reasonCount)
        assertEquals(TimetableReasonType.PENDING_TASKS, bio.reasonType)
        assertEquals(4, bio.reasonCount)
        assertEquals(TimetableReasonType.DAILY_REVISION, general.reasonType)
        assertEquals(120, plan.sumOf { it.allocatedMinutes })
    }

    @Test
    fun adultToChildContextTransitionAlwaysForcesAdIsolationReset() {
        assertFalse(AdSafetyPolicy.isChildSafeIsolated(UserAgeContext.ADULT_18_PLUS, kidsModeActive = false))
        assertTrue(AdSafetyPolicy.isChildSafeIsolated(UserAgeContext.UNDER_18, kidsModeActive = false))
        assertTrue(AdSafetyPolicy.isChildSafeIsolated(UserAgeContext.UNKNOWN, kidsModeActive = false))
        assertTrue(AdSafetyPolicy.isChildSafeIsolated(UserAgeContext.ADULT_18_PLUS, kidsModeActive = true))
        assertTrue(AdSafetyPolicy.shouldResetAdsSession(wasAdultEligible = true, nowAdultEligible = false))
        assertFalse(AdSafetyPolicy.shouldResetAdsSession(wasAdultEligible = false, nowAdultEligible = true))
    }
}
