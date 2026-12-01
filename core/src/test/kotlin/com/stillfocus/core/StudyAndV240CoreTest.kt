package com.stillfocus.core

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.LocalDateTime

class StudyAndV240CoreTest {
    @Test
    fun curatedCatalogUsesOnlyValidUrlsAndReflectsActiveCategoriesOnly() {
        assertTrue(StudyCatalog.curatedChannels.size >= 5)
        StudyCatalog.curatedChannels.forEach { ch ->
            val parsed = parseYouTubeTarget(ch.handleUrl, ch.title)
            assertEquals(ch.ruleKind, parsed?.kind, "Channel ${ch.id} should parse cleanly")
            assertEquals(ch.parsedTarget.lowercase(), parsed?.value?.lowercase())
        }
        val catsWithoutCustom = StudyCatalog.availableCategories(emptyList(), setOf("General"))
        assertFalse(StudyCategory.CUSTOM in catsWithoutCustom)
        val catsWithCustom = StudyCatalog.availableCategories(emptyList(), setOf("General", "Thermodynamics"))
        assertTrue(StudyCategory.CUSTOM in catsWithCustom)
        assertTrue(StudyCatalog.filterCurated(StudyCategory.JEE, "khan").isEmpty())
        assertTrue(StudyCatalog.filterCurated(StudyCategory.JEE, "nptel").isNotEmpty())
    }

    @Test
    fun keylessYouTubeApiProviderStaysOfflineWithoutPaidCredentials() {
        assertFalse(OfflineKeylessYouTubeProvider.isLiveApiConfigured)
        val res = OfflineKeylessYouTubeProvider.searchLiveCatalogue(
            YouTubeCatalogSearchQuery("electrostatics", StudyCategory.PHYSICS)
        )
        assertEquals(YouTubeCatalogResult.OfflineKeylessUnavailable, res)
    }

    @Test
    fun deterministicRecommendationsAndTemplatesRemainBounded() {
        val night = ModeRecommendationEngine.recommend(LocalDateTime.of(2026, 11, 30, 23, 15), false, 2, 1)
        assertEquals("sleep", night.modeId)
        val exam = ModeRecommendationEngine.recommend(LocalDateTime.of(2026, 11, 30, 14, 0), true, 1, 0)
        assertEquals("exam", exam.modeId)
        val ytStudy = ModeRecommendationEngine.recommend(LocalDateTime.of(2026, 11, 30, 15, 0), false, 2, 2)
        assertEquals("youtube_study", ytStudy.modeId)
        assertTrue(StudyCatalog.defaultTemplates.all { it.durationMin in 1..720 })
        assertTrue(StudyCatalog.kidsActivities.all { it.suggestedMinutes in 1..60 })
    }
}
