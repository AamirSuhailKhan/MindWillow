package com.stillfocus.core

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.LocalDateTime

class RecoveryEnforcementTest {
    private val own = "com.stillfocus.app"
    private val game = "com.JindoBlu.FourPlayers"
    private val approved = listOf(YouTubeStudyItem(1, YouTubeRuleKind.CHANNEL, "@khanacademy", "Khan Academy"))
    private val ctx = PolicyContext(YOUTUBE_PKG, own, emptySet(), 100000L, 10000L,
        LocalDateTime.of(2026, 12, 2, 12, 0), 1,
        activeMode = ModeCatalog.defaultModes().first { it.id == "youtube_study" },
        approvedYouTubeItems = approved)

    @Test fun foregroundApplicationWinsOverStaleOwnActivityAndRoot() {
        val controller = OverlayLifecycleController()
        controller.onOverlayAttached(OverlayRestrictionKey(game, BlockAction.BLOCK_FULL, "timed_app_block", null, false, true, "en"), null)
        val stale = OverlayObservation(true, true, own, true, own, game, ObservedWindowType.APPLICATION)
        repeat(100) { assertEquals(OverlayResolution.EvaluateApp(game), controller.resolveObservation(stale)) }
        assertEquals(OverlayResolution.EvaluateApp("allowed.app"), controller.resolveObservation(stale.copy(topApplicationPkg = "allowed.app")))
        assertEquals(OverlayResolution.HideOwnActivity, controller.resolveObservation(stale.copy(topApplicationPkg = own)))
        assertEquals(OverlayResolution.HideSystemWindow, controller.resolveObservation(stale.copy(systemShadeExpanded = true)))
        assertEquals(OverlayResolution.TeardownAll, controller.resolveObservation(stale.copy(hasActiveWork = false)))
    }

    @Test fun eventOnlyForegroundHintCannotDismissAnAttachedRestriction() {
        val controller = OverlayLifecycleController()
        controller.onOverlayAttached(OverlayRestrictionKey(game, BlockAction.BLOCK_FULL, "timed_app_block", null, false, true, "en"), null)
        val hint = OverlayObservation(true, true, own, false, own, "allowed.app",
            ObservedWindowType.OWN_ACCESSIBILITY_OVERLAY, topApplicationConfirmed = false)
        assertEquals(OverlayResolution.HoldTransient(game), controller.resolveObservation(hint))
        assertEquals(OverlayResolution.EvaluateApp("allowed.app"), controller.resolveObservation(hint.copy(topApplicationConfirmed = true)))
    }

    @Test fun staleEmergencyPassCannotOpenYouTubeStudyFeed() {
        val blocked = ctx.copy(emergencyBypassUntilElapsed = 999999L, detectedViewIds = setOf("home_tab"))
        repeat(100) {
            val decision = ModePolicyEngine.evaluate(blocked)
            assertEquals(BlockAction.BLOCK_YOUTUBE_NON_STUDY, decision.action)
            assertTrue(decision.enforceWithoutEmergency)
            assertEquals(BlockAction.ALLOW, ModePolicyEngine.evaluate(blocked.copy(pkg = "allowed.app")).action)
        }
        assertEquals(BlockAction.BLOCK_SHORTS, ModePolicyEngine.evaluate(blocked.copy(detectedViewIds = setOf("reel_recycler"))).action)
    }

    @Test fun missingOrUnrelatedMetadataDoesNotAuthorizePlayback() {
        val loading = ctx.copy(detectedViewIds = setOf("watch_panel"))
        assertEquals(BlockAction.BLOCK_YOUTUBE_NON_STUDY, ModePolicyEngine.evaluate(loading).action)
        assertEquals(BlockAction.BLOCK_YOUTUBE_NON_STUDY, ModePolicyEngine.evaluate(loading.copy(detectedYouTubeText = "Khan Academy recommendation", detectedYouTubeTitleText = "Khan Academy parody")).action)
        assertEquals(BlockAction.ALLOW, ModePolicyEngine.evaluate(loading.copy(detectedYouTubeChannelText = "Khan Academy", detectedYouTubeTitleText = "Calculus")).action)
        assertEquals(BlockAction.BLOCK_YOUTUBE_NON_STUDY, ModePolicyEngine.evaluate(loading.copy(detectedViewIds = setOf("yt_comments_sheet_open"), blockYouTubeComments = false)).action)
        assertEquals(BlockAction.BLOCK_YOUTUBE_NON_STUDY, ModePolicyEngine.evaluate(loading.copy(detectedViewIds = setOf("yt_nav_home_selected", "player_view"), detectedYouTubeChannelText = "Khan Academy")).action)
    }

    @Test fun timedRuleSurvivesRepeatedForegroundTransitions() {
        val timed = TimedAppBlock(setOf(game), FocusClock(100000L, 10000L, 15 * MINUTE_MS, 1))
        val c = ctx.copy(activeMode = null, timedAppBlock = timed, pkg = game)
        repeat(100) { i ->
            val next = c.copy(nowElapsedMs = 10000L + i * 1000L)
            assertEquals(BlockAction.BLOCK_FULL, ModePolicyEngine.evaluate(next).action)
            assertEquals(BlockAction.ALLOW, ModePolicyEngine.evaluate(next.copy(pkg = "allowed.app")).action)
            assertEquals(BlockAction.BLOCK_FULL, ModePolicyEngine.evaluate(next).action)
        }
        assertEquals(BlockAction.ALLOW, ModePolicyEngine.evaluate(c.copy(nowElapsedMs = 10000L + 15 * MINUTE_MS)).action)
    }
}
