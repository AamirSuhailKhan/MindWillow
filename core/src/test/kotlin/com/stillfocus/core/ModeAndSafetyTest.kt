package com.stillfocus.core

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime

class ModeAndSafetyTest {
    private val safeSet = setOf("com.android.dialer", "com.google.android.inputmethod.latin", "com.sec.android.app.launcher")

    @Test
    fun catalogHasAll24LocalModesPlusFutureGroupStudy() {
        val all = ModeCatalog.defaultModes()
        assertEquals(25, all.size)
        assertEquals(25, all.map { it.id }.toSet().size)
        val groupStudy = all.first { it.id == "group_study" }
        assertTrue(groupStudy.futureScoped)
        assertFalse(groupStudy.enabled)
        assertEquals(24, all.count { !it.futureScoped })
    }

    @Test
    fun kidsModeOverridesAdultFocusAndRedirectsYouTubeToYouTubeKids() {
        val adultStudy = ModeCatalog.defaultModes().first { it.id == "study" }
        val baseCtx = PolicyContext(
            pkg = YOUTUBE_PKG,
            ownPkg = "com.stillfocus.app",
            protectedPackages = safeSet,
            nowWallMs = 1_000_000L,
            nowElapsedMs = 50_000L,
            nowLocal = LocalDateTime.of(2026, 11, 29, 15, 0),
            currentBoot = 1,
            activeMode = adultStudy,
            activeClock = ActiveModeClock(1_000_000L, 40_000L, 25 * MINUTE_MS, 1),
            emergencyBypassUntilElapsed = 999_999L, // Adult emergency bypass must not override Kids Mode!
            kidsPolicy = KidsPolicyConfig(
                kidsModeActive = true,
                approvedApps = setOf(YOUTUBE_KIDS_PKG, "org.khanacademy.android"),
                allowYouTubeKids = true
            )
        )
        val ytDecision = ModePolicyEngine.evaluate(baseCtx)
        assertEquals(BlockAction.KIDS_YOUTUBE_REDIRECT, ytDecision.action)
        assertTrue(ytDecision.enforceWithoutEmergency)

        val ytKidsDecision = ModePolicyEngine.evaluate(baseCtx.copy(pkg = YOUTUBE_KIDS_PKG))
        assertEquals(BlockAction.ALLOW, ytKidsDecision.action)

        val dialerDecision = ModePolicyEngine.evaluate(baseCtx.copy(pkg = "com.android.dialer"))
        assertEquals(BlockAction.ALLOW, dialerDecision.action)

        val igDecision = ModePolicyEngine.evaluate(baseCtx.copy(pkg = "com.instagram.android"))
        assertEquals(BlockAction.BLOCK_FULL, igDecision.action)

        // All 24 local modes must never produce an accidentally empty allowlist that blocks productivity apps
        val localModes = ModeCatalog.defaultModes().filter { !it.futureScoped }
        assertEquals(24, localModes.size)
        localModes.forEach { m ->
            assertFalse(m.hasInvalidEmptyAllowlist(), "Mode ${m.id} must not have invalid empty allowlist")
        }

        // Digital Minimalist allows unrelated utility apps, triggers Mindful Pause on Social, blocks Games
        val minimalist = localModes.first { it.id == "digital_minimalist" }
        val minCtx = PolicyContext(
            pkg = "com.notes.app",
            ownPkg = "com.stillfocus.app",
            protectedPackages = safeSet,
            nowWallMs = 2_000_000L,
            nowElapsedMs = 80_000L,
            nowLocal = LocalDateTime.of(2026, 11, 29, 14, 0),
            currentBoot = 1,
            activeMode = minimalist,
            activeClock = ActiveModeClock(2_000_000L, 70_000L, 180 * MINUTE_MS, 1)
        )
        assertEquals(BlockAction.ALLOW, ModePolicyEngine.evaluate(minCtx).action)
        assertEquals(BlockAction.MINDFUL_PAUSE, ModePolicyEngine.evaluate(minCtx.copy(pkg = "com.instagram.android")).action)
        assertEquals(BlockAction.BLOCK_FULL, ModePolicyEngine.evaluate(minCtx.copy(pkg = "com.pubg.imobile")).action)

        // Broken custom empty allowlist safely fails open instead of locking out every non-system app
        val brokenCustom = minimalist.copy(id = "custom_broken", allowlistMode = true, apps = emptySet())
        assertTrue(brokenCustom.hasInvalidEmptyAllowlist())
        assertEquals(BlockAction.ALLOW, ModePolicyEngine.evaluate(minCtx.copy(activeMode = brokenCustom)).action)

        // Durations 25m, 180m, 360m, 480m, 720m track accurately
        listOf(25, 180, 360, 480, 720).forEach { mins ->
            val clock = ActiveModeClock(10_000L, 5_000L, mins * MINUTE_MS, 1)
            assertEquals(mins * MINUTE_MS, clock.remaining(10_000L, 5_000L, 1))
            assertEquals((mins - 10) * MINUTE_MS, clock.remaining(10_000L + 10 * MINUTE_MS, 5_000L + 10 * MINUTE_MS, 1))
        }

        // Capability tiers & Strict exit policy
        assertEquals(
            EntitlementTier.CHILD_SAFE_ISOLATED,
            evaluateCapabilities(UserAgeContext.UNDER_18, kidsModeActive = false, subscriptionUntilMs = 999_999L, rewardCredits = 60, activePremiumSession = false, nowWallMs = 1_000L).tier
        )
        val subAdult = evaluateCapabilities(UserAgeContext.ADULT_18_PLUS, kidsModeActive = false, subscriptionUntilMs = 999_999L, rewardCredits = 0, activePremiumSession = false, nowWallMs = 1_000L)
        assertEquals(EntitlementTier.SUBSCRIPTION_ACTIVE, subAdult.tier)
        assertTrue(subAdult.legacySelectiveFiltersAllowed)

        assertFalse(SessionExitPolicy.evaluateTermination(strictMode = true, kidsLocked = false, parentAuthenticated = true, unlockAtWallMs = 20_000L, nowWallMs = 12_000L).allowedNow)
        assertTrue(SessionExitPolicy.evaluateTermination(strictMode = true, kidsLocked = false, parentAuthenticated = true, unlockAtWallMs = 20_000L, nowWallMs = 20_000L).allowedNow)

        // YouTube Study allows matched video watch even when watch_next_recycler_view is present, blocks comments & unrelated feeds
        val approved = listOf(YouTubeStudyItem(1L, YouTubeRuleKind.CHANNEL, "@khanacademy", "Khan Academy"))
        assertNull(
            YouTubeAccessibilityRegistry.evaluateYouTubeScreen(
                ids = setOf("com.google.android.youtube:id/player_view", "com.google.android.youtube:id/watch_next_recycler_view"),
                screenText = "Calculus Lecture · Khan Academy",
                approvedItems = approved,
                blockHomeAndRecs = true,
                blockComments = true
            )
        )
        assertEquals(
            "youtube_comments_blocked",
            YouTubeAccessibilityRegistry.evaluateYouTubeScreen(
                ids = setOf("com.google.android.youtube:id/player_view", "com.google.android.youtube:id/comment_composer"),
                screenText = "Khan Academy",
                approvedItems = approved,
                blockHomeAndRecs = true,
                blockComments = true
            )
        )
        assertEquals(
            "youtube_unapproved_video",
            YouTubeAccessibilityRegistry.evaluateYouTubeScreen(
                ids = setOf("com.google.android.youtube:id/player_view", "com.google.android.youtube:id/watch_next_recycler_view"),
                screenText = "Gaming Prank Compilation",
                approvedItems = approved,
                blockHomeAndRecs = true,
                blockComments = true
            )
        )
        // Real Android YouTube watch layout includes static engagement_panel_wrapper & comments_entry_point_header even when closed
        assertNull(
            YouTubeAccessibilityRegistry.evaluateYouTubeScreen(
                ids = setOf(
                    "com.google.android.youtube:id/watch_player",
                    "com.google.android.youtube:id/watch_panel",
                    "com.google.android.youtube:id/watch_list",
                    "com.google.android.youtube:id/engagement_panel_wrapper",
                    "com.google.android.youtube:id/comments_entry_point_header"
                ),
                screenText = "Khan Academy 9.52M subscribers Correlation and causality",
                approvedItems = approved,
                blockHomeAndRecs = true,
                blockComments = true
            )
        )
        // Real Android YouTube channel layout uses collapsing_header_container + tabs_bar_view alongside bottom pivot_bar & miniplayer
        assertNull(
            YouTubeAccessibilityRegistry.evaluateYouTubeScreen(
                ids = setOf(
                    "com.google.android.youtube:id/collapsing_header_container",
                    "com.google.android.youtube:id/tabs_bar_view",
                    "com.google.android.youtube:id/pivot_bar",
                    "com.google.android.youtube:id/watch_player",
                    "com.google.android.youtube:id/floaty_bar_controls_view"
                ),
                screenText = "Khan Academy Verified",
                approvedItems = approved,
                blockHomeAndRecs = true,
                blockComments = true
            )
        )
        assertTrue(isLikelyBrowserPackage("com.transsion.phoenix"))

        val parentExceptionDecision = ModePolicyEngine.evaluate(
            baseCtx.copy(
                pkg = "com.instagram.android",
                kidsExceptionUntilElapsedByPkg = mapOf("com.instagram.android" to 90_000L)
            )
        )
        assertEquals(BlockAction.ALLOW, parentExceptionDecision.action)
    }

    @Test
    fun conflictResolutionEnforcesStrictestScheduleAndLaunchLimits() {
        val modeA = ModeCatalog.defaultModes().first { it.id == "social_detox" }.copy(
            appLimitsMin = mapOf("com.instagram.android" to 40),
            appLaunchLimits = mapOf("com.instagram.android" to 5)
        )
        val modeB = ModeCatalog.defaultModes().first { it.id == "screen_reduction" }.copy(
            appLimitsMin = mapOf("com.instagram.android" to 20),
            appLaunchLimits = mapOf("com.instagram.android" to 3)
        )
        val underLimitCtx = PolicyContext(
            pkg = "com.instagram.android",
            ownPkg = "com.stillfocus.app",
            protectedPackages = safeSet,
            nowWallMs = 1_000_000L,
            nowElapsedMs = 50_000L,
            nowLocal = LocalDateTime.of(2026, 11, 29, 16, 0),
            currentBoot = 1,
            activeScheduleModes = listOf(modeA, modeB),
            todayUsageMsByPkg = mapOf("com.instagram.android" to 10 * MINUTE_MS),
            todayLaunchesByPkg = mapOf("com.instagram.android" to 2)
        )
        // Strict social_detox already lists Instagram in apps -> blocks full
        assertEquals(BlockAction.BLOCK_FULL, ModePolicyEngine.evaluate(underLimitCtx).action)

        // When only launch limit applies (apps cleared), >3 launches triggers limit_reached
        val launchOnlyCtx = underLimitCtx.copy(
            activeScheduleModes = listOf(
                modeA.copy(apps = emptySet()),
                modeB.copy(apps = emptySet())
            ),
            todayLaunchesByPkg = mapOf("com.instagram.android" to 4)
        )
        val decision = ModePolicyEngine.evaluate(launchOnlyCtx)
        assertEquals(BlockAction.BLOCK_FULL, decision.action)
        assertEquals("launch_limit_reached", decision.reasonCode)
    }

    @Test
    fun pauseResumeAndRebootClockTrackAccurateElapsed() {
        val start = ActiveModeClock(
            startWall = 1_000L,
            startElapsed = 500L,
            durationMs = 20 * MINUTE_MS,
            bootCount = 2
        )
        val paused = start.pause(500L + 5 * MINUTE_MS)
        assertEquals(5 * MINUTE_MS, paused.elapsed(999_999L, 500L + 15 * MINUTE_MS, 2))
        val resumed = paused.resume(500L + 15 * MINUTE_MS)
        assertEquals(6 * MINUTE_MS, resumed.elapsed(999_999L, 500L + 16 * MINUTE_MS, 2))
        assertEquals(14 * MINUTE_MS, resumed.remaining(999_999L, 500L + 16 * MINUTE_MS, 2))

        // Reboot changes bootCount from 2 -> 3, falling back cleanly to wall clock
        assertEquals(8 * MINUTE_MS, resumed.elapsed(1_000L + 18 * MINUTE_MS, 1_000L, 3))
    }

    @Test
    fun youtubeStudyParsingAndBrowserSafeBrowsingWorkAccurately() {
        val channel = parseYouTubeTarget("https://www.youtube.com/@khanacademy")
        assertEquals(YouTubeRuleKind.CHANNEL, channel?.kind)
        assertEquals("@khanacademy", channel?.value)

        val video = parseYouTubeTarget("https://youtu.be/dQw4w9WgXcQ?t=12")
        assertEquals(YouTubeRuleKind.VIDEO, video?.kind)
        assertEquals("dQw4w9WgXcQ", video?.value)

        val playlist = parseYouTubeTarget("https://www.youtube.com/playlist?list=PL123456")
        assertEquals(YouTubeRuleKind.PLAYLIST, playlist?.kind)
        assertEquals("PL123456", playlist?.value)

        // Browser allowlist vs category & unsupported warning
        assertNull(
            evaluateBrowserAccess(
                pkg = "com.android.chrome",
                host = "en.wikipedia.org",
                allowlistMode = true,
                customDomains = setOf("wikipedia.org"),
                enabledCategories = setOf(DomainCategory.ADULT_UNSAFE),
                kidsRestricted = false
            )
        )
        assertEquals(
            BlockAction.BLOCK_BROWSER_DOMAIN,
            evaluateBrowserAccess(
                pkg = "com.android.chrome",
                host = "reddit.com",
                allowlistMode = true,
                customDomains = setOf("wikipedia.org"),
                enabledCategories = emptySet(),
                kidsRestricted = false
            )
        )
        assertEquals(
            BlockAction.BLOCK_BROWSER_UNSAFE,
            evaluateBrowserAccess(
                pkg = "com.android.chrome",
                host = "xvideos.com",
                allowlistMode = false,
                customDomains = emptySet(),
                enabledCategories = setOf(DomainCategory.ADULT_UNSAFE),
                kidsRestricted = false
            )
        )
        assertEquals(
            BlockAction.BLOCK_BROWSER_UNSUPPORTED,
            evaluateBrowserAccess(
                pkg = "com.duckduckgo.mobile.android",
                host = null,
                allowlistMode = true,
                customDomains = setOf("wikipedia.org"),
                enabledCategories = emptySet(),
                kidsRestricted = false
            )
        )
    }

    @Test
    fun studyTimetablePrioritizesUrgentExamsAndPendingChapters() {
        val today = LocalDate.of(2026, 11, 29)
        val plan = generateStudyTimetable(
            subjects = listOf(
                TimetableInputSubject("Physics", unfinishedTasks = 3, unfinishedChapters = 2, nearestExamDate = today.plusDays(4)),
                TimetableInputSubject("History", unfinishedTasks = 0, unfinishedChapters = 0, nearestExamDate = today.plusDays(40))
            ),
            dailyGoalMinutes = 120,
            today = today
        )
        assertEquals(2, plan.size)
        assertEquals("Physics", plan[0].subject)
        assertTrue(plan[0].allocatedMinutes > plan[1].allocatedMinutes)
        assertEquals(120, plan.sumOf { it.allocatedMinutes })
        assertNotNull(plan[0].reason)
    }
}
