package com.stillfocus.core

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.LocalDate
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
        val jeeTask = ModeRecommendationEngine.recommend(
            LocalDateTime.of(2026, 11, 30, 15, 0),
            false,
            1,
            0,
            StudyPreferences(examTracks = setOf(StudyCategory.JEE))
        )
        assertEquals("deep_focus", jeeTask.modeId)
        val prefSorted = StudyCatalog.filterCurated(null, "", "en", setOf(StudyCategory.CLASS_6_10, StudyCategory.UPSC))
        assertTrue(prefSorted.first().categories.any { it == StudyCategory.CLASS_6_10 || it == StudyCategory.UPSC })
        assertTrue(StudyCatalog.defaultTemplates.all { it.durationMin in 1..720 })
        assertTrue(StudyCatalog.kidsActivities.all { it.suggestedMinutes in 1..60 })
    }

    @Test
    fun monotonicStrictProofPausedClockAndOverlayStabilizersHold() {
        // Wall-clock manipulation cannot bypass elapsed-anchored StrictExitProof
        val proof = StrictExitProof(
            sessionId = 7L,
            issuedAtWallMs = 100_000L,
            unlockAtWallMs = 110_000L,
            issuedAtElapsedMs = 10_000L,
            unlockAtElapsedMs = 20_000L
        )
        assertFalse(proof.isValidFor(activeSessionId = 7L, nowWallMs = 999_999L, nowElapsedMs = 15_000L))
        assertTrue(proof.isValidFor(activeSessionId = 7L, nowWallMs = 115_000L, nowElapsedMs = 20_000L))

        // ActiveModeClock preserves pause duration across reboot when bootCount changes
        val paused = ActiveModeClock(
            startWall = 1_000L,
            startElapsed = 5_000L,
            durationMs = 25 * MINUTE_MS,
            bootCount = 1
        ).pause(nowElapsed = 5_000L + 5 * MINUTE_MS, nowWall = 1_000L + 5 * MINUTE_MS, currentBoot = 1)
        assertEquals(5 * MINUTE_MS, paused.elapsed(nowWall = 99_999_999L, nowElapsed = 500L, currentBoot = 2))
        val resumed = paused.resume(nowElapsed = 1_000L, nowWall = 2_000_000L, currentBoot = 2)
        assertEquals(20 * MINUTE_MS, resumed.remaining(nowWall = 2_000_000L, nowElapsed = 1_000L, currentBoot = 2))

        // Overlay home-exit hold and obscured content preservation avoid transient flashes
        val controller = OverlayLifecycleController()
        val shortsKey = OverlayRestrictionKey(YOUTUBE_PKG, BlockAction.BLOCK_SHORTS, "shorts_blocked", "Shorts-Free", false, false, "en")
        controller.onOverlayAttached(shortsKey, null)
        assertTrue(controller.shouldHoldObscuredContentBlock(BlockAction.ALLOW, YOUTUBE_PKG, ownOverlayActive = true))
        controller.markHomeTransition(YOUTUBE_PKG, nowElapsedMs = 1_000L)
        assertTrue(controller.shouldHoldDuringHomeTransition("com.android.launcher", nowElapsedMs = 1_200L))
        assertFalse(controller.shouldHoldDuringHomeTransition("com.android.launcher", nowElapsedMs = 1_500L))

        // User-enabled legacy Shorts toggle genuinely enforces without needing hidden Pro gating
        val shortsDecision = ModePolicyEngine.evaluate(
            PolicyContext(
                pkg = YOUTUBE_PKG,
                ownPkg = "com.stillfocus.app",
                protectedPackages = emptySet(),
                nowWallMs = 1_000L,
                nowElapsedMs = 1_000L,
                nowLocal = LocalDateTime.of(2026, 11, 30, 14, 0),
                currentBoot = 1,
                legacyShortsEnabled = true,
                detectedViewIds = setOf("com.google.android.youtube:id/reel_watch_player")
            )
        )
        assertEquals(BlockAction.BLOCK_SHORTS, shortsDecision.action)

        // ThirdPartyCompatRegistry stays transparent about Snapchat Spotlight vs verified Chrome/YouTube
        assertEquals(CompatStatus.VERIFIED, ThirdPartyCompatRegistry.lookup(YOUTUBE_PKG)?.status)
        assertEquals(CompatStatus.UNSUPPORTED, ThirdPartyCompatRegistry.lookup("com.snapchat.android")?.status)

        // ModeConfig.allowEmergency = false enforces without emergency bypass
        val noEmergencyMode = ModeCatalog.defaultModes().first { it.id == "exam" }.copy(allowEmergency = false)
        val noEmergDecision = ModePolicyEngine.evaluate(
            PolicyContext(
                pkg = "com.instagram.android",
                ownPkg = "com.stillfocus.app",
                protectedPackages = emptySet(),
                nowWallMs = 1_000L,
                nowElapsedMs = 1_000L,
                nowLocal = LocalDateTime.of(2026, 11, 30, 14, 0),
                currentBoot = 1,
                activeMode = noEmergencyMode
            )
        )
        assertTrue(noEmergDecision.enforceWithoutEmergency)

        // Timetable generator honors chapter effort weighting cleanly
        val table = generateStudyTimetable(
            subjects = listOf(
                TimetableInputSubject("Physics", unfinishedTasks = 0, unfinishedChapters = 1, nearestExamDate = null, unfinishedChapterMinutes = 180),
                TimetableInputSubject("English", unfinishedTasks = 0, unfinishedChapters = 1, nearestExamDate = null, unfinishedChapterMinutes = 30)
            ),
            dailyGoalMinutes = 120,
            today = LocalDate.of(2026, 12, 1)
        )
        assertTrue(table.first().subject == "Physics")
    }
}
