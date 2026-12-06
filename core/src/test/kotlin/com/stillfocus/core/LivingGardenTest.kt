package com.stillfocus.core

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.LocalDateTime

class LivingGardenTest {
    private fun ctx(pkg: String = "com.JindoBlu.FourPlayers", elapsed: Long = 1000L) = PolicyContext(
        pkg = pkg,
        ownPkg = "com.stillfocus.app",
        protectedPackages = setOf("com.android.phone", "com.android.dialer"),
        nowWallMs = 100_000L,
        nowElapsedMs = elapsed,
        nowLocal = LocalDateTime.of(2026, 12, 2, 12, 0),
        currentBoot = 1
    )

    @Test
    fun timedBlockEnforcesAcrossRepeatedLaunchesAndNeverBypassedByEmergencyPass() {
        val block = TimedAppBlock(
            packages = setOf("com.JindoBlu.FourPlayers"),
            clock = FocusClock(100_000L, 1_000L, 15 * MINUTE_MS, 1)
        )
        // 30 repeated launches with stale emergency pass active -> strictly blocked without emergency escape
        repeat(30) { idx ->
            val d = ModePolicyEngine.evaluate(
                ctx(elapsed = 1_000L + idx * 5_000L).copy(
                    timedAppBlock = block,
                    emergencyBypassUntilElapsed = 500_000L
                )
            )
            assertEquals(BlockAction.BLOCK_FULL, d.action)
            assertEquals("timed_app_block", d.reasonCode)
            assertTrue(d.enforceWithoutEmergency)
        }
        // Allowed apps remain unblocked
        assertEquals(
            BlockAction.ALLOW,
            ModePolicyEngine.evaluate(ctx(pkg = "org.khanacademy.android").copy(timedAppBlock = block)).action
        )
        // Protected system packages cannot be locked out even if passed into TimedAppBlock
        assertEquals(
            BlockAction.ALLOW,
            ModePolicyEngine.evaluate(
                ctx(pkg = "com.android.dialer").copy(timedAppBlock = TimedAppBlock(setOf("com.android.dialer"), null))
            ).action
        )
        // Expires cleanly after 15 minutes
        assertEquals(
            BlockAction.ALLOW,
            ModePolicyEngine.evaluate(ctx(elapsed = 1_000L + 15 * MINUTE_MS).copy(timedAppBlock = block)).action
        )
        // Until manually turned off stays active across boot/time
        assertTrue(TimedAppBlock(setOf("com.JindoBlu.FourPlayers"), null).isActive(999_999L, 999_999L, 9))
    }

    @Test
    fun youtubeInlineHomePreviewNeverSpoofsWatchPlayback() {
        val approved = listOf(YouTubeStudyItem(1L, YouTubeRuleKind.CHANNEL, "@khanacademy", "Khan Academy"))
        val reason = YouTubeAccessibilityRegistry.evaluateYouTubeScreenStructured(
            ids = setOf(
                "com.google.android.youtube:id/rich_grid_recycler",
                "com.google.android.youtube:id/player_view",
                "com.google.android.youtube:id/video_title"
            ),
            rawScreenText = "Khan Academy mentioned in home teaser alongside entertainment",
            channelMetaText = "",
            titleMetaText = "",
            approvedItems = approved,
            blockHomeAndRecs = true,
            blockComments = true
        )
        assertEquals("youtube_home_blocked", reason)

        val lithoNavBlocked = YouTubeAccessibilityRegistry.evaluateYouTubeScreenStructured(
            ids = setOf("yt_nav_home_selected", "player_view"),
            rawScreenText = "Khan Academy",
            channelMetaText = "Khan Academy",
            titleMetaText = "Physics",
            approvedItems = approved,
            blockHomeAndRecs = true,
            blockComments = true
        )
        assertEquals("youtube_home_blocked", lithoNavBlocked)
    }

    @Test
    fun strictAndTimedBlocksAffectShieldStatusAndRespectModeOrder() {
        val pausedHealth = ShieldHealthSnapshot(
            accessibilitySettingEnabled = true,
            serviceBound = true,
            serviceInterrupted = false,
            usageStatsGranted = true,
            notificationsGranted = true,
            exactAlarmsGranted = true,
            batteryOptimizationIgnored = true,
            likelySideloadRestricted = false,
            temporarilyPaused = true
        )
        val status = ShieldStatusEvaluator.evaluate(
            health = pausedHealth,
            nowLocal = LocalDateTime.of(2026, 12, 2, 12, 0),
            configuredBlockedApps = 0,
            configuredLimitsCount = 0,
            configuredPauseCount = 0,
            configuredShortsEnabled = false,
            configuredAllowlistMode = false,
            timedBlockedApps = 1
        )
        assertEquals(ShieldProtectionStage.ACTIVE_ENFORCING, status.stage)
        assertEquals(1, status.activeRestrictedAppsCount)

        assertTrue(ModeCatalog.defaultOrderFor("study") < ModeCatalog.defaultOrderFor("work"))
        assertTrue(ModeCatalog.defaultOrderFor("work") < ModeCatalog.defaultOrderFor("group_study"))
    }

    @Test
    fun livingPlantGrowthAndDiagnosticsStayBoundAndSanitized() {
        val dur = 25 * MINUTE_MS
        assertEquals(0f, LivingPlantGrowth.fraction(active = false, isBreak = false, stopwatch = false, displayMs = dur, durationMs = dur))
        assertEquals(0.4f, LivingPlantGrowth.fraction(active = true, isBreak = false, stopwatch = false, displayMs = dur * 3 / 5, durationMs = dur), 0.001f)
        assertEquals(1.0f, LivingPlantGrowth.fraction(active = true, isBreak = false, stopwatch = false, displayMs = 0L, durationMs = dur), 0.001f)
        assertEquals(0f, LivingPlantGrowth.fraction(active = true, isBreak = true, stopwatch = false, displayMs = 0L, durationMs = dur))
        assertEquals(0.5f, LivingPlantGrowth.fraction(active = true, isBreak = false, stopwatch = true, displayMs = 30 * MINUTE_MS, durationMs = dur), 0.001f)
        assertEquals(0, LivingPlantGrowth.stageIndex(-0.5f))
        assertEquals(0, LivingPlantGrowth.stageIndex(0f))
        assertEquals(1, LivingPlantGrowth.stageIndex(0.10f))
        assertEquals(2, LivingPlantGrowth.stageIndex(0.30f))
        assertEquals(3, LivingPlantGrowth.stageIndex(0.50f))
        assertEquals(4, LivingPlantGrowth.stageIndex(0.75f))
        assertEquals(5, LivingPlantGrowth.stageIndex(1f))
        assertEquals(5, LivingPlantGrowth.stageIndex(1.5f))

        // Countdown, Stopwatch (60m milestone), Break exclusion, and unfinished guards
        assertTrue(LivingPlantGrowth.isEligibleCompletedSession("focus", 25 * MINUTE_MS, 25 * MINUTE_MS, 9999L))
        assertFalse(LivingPlantGrowth.isEligibleCompletedSession("focus", 10 * MINUTE_MS, 25 * MINUTE_MS, 9999L))
        assertFalse(LivingPlantGrowth.isEligibleCompletedSession("break", 5 * MINUTE_MS, 5 * MINUTE_MS, 9999L))
        assertFalse(LivingPlantGrowth.isEligibleCompletedSession("focus", 25 * MINUTE_MS, 25 * MINUTE_MS, null))
        assertTrue(LivingPlantGrowth.isEligibleCompletedSession("focus", 60 * MINUTE_MS, 720 * MINUTE_MS, 9999L))
        assertFalse(LivingPlantGrowth.isEligibleCompletedSession("focus", 45 * MINUTE_MS, 720 * MINUTE_MS, 9999L))

        val tagged = LivingPlantGrowth.attachPlantTag("Revise Optics", PlantSpecies.CHERRY_BLOSSOM)
        assertEquals(PlantSpecies.CHERRY_BLOSSOM, LivingPlantGrowth.speciesForSession(1L, "Physics", tagged))
        assertEquals("Revise Optics", LivingPlantGrowth.stripPlantTag(tagged))

        BlockingDiagnosticLog.clear()
        fun rec(i: Int, overlay: String = "ShowNew") = BlockingDiagnosticRecord(
            timestampElapsedMs = 1234L + i,
            foregroundPkg = "com.JindoBlu.FourPlayers",
            ruleId = "timed_app_block",
            ruleSource = "TimedAppBlock",
            ruleExpiresAtWallMs = 999999L,
            policyGeneration = i.toLong(),
            serviceBound = true,
            bypassActive = false,
            decisionAction = BlockAction.BLOCK_FULL,
            overlayState = overlay,
            reasonCode = "timed_app_block"
        )
        BlockingDiagnosticLog.record(rec(1))
        // Identical consecutive state must be deduplicated
        BlockingDiagnosticLog.record(rec(1))
        assertEquals(1, BlockingDiagnosticLog.snapshot().size)
        // Recording >50 distinct generations retains latest 50 FIFO
        for (i in 2..60) BlockingDiagnosticLog.record(rec(i))
        val snapLog = BlockingDiagnosticLog.snapshot()
        assertEquals(50, snapLog.size)
        assertEquals(11L, snapLog.first().policyGeneration)
        assertEquals(60L, snapLog.last().policyGeneration)
    }
}
