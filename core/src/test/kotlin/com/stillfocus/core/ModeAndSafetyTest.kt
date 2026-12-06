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
                allowYouTubeKids = true,
                youtubeKidsGuidedDone = true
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

    @Test
    fun browserSessionTrackerDistinguishesChromePopupAddressEntryTabSwitchAndExpiry() {
        val tracker = BrowserSessionTracker(hiddenToolbarCacheTtlMs = 10_000L, addressEntryGraceMs = 15_000L)
        val allowDomains = setOf("khanacademy.org", "wikipedia.org")
        val chrome = "com.android.chrome"
        val brave = "com.brave.browser"

        // 1. Main Chrome window on approved Khan Academy passes cleanly
        val mainObs = tracker.evaluate(
            pkg = chrome,
            samePkgWindows = listOf(
                BrowserWindowSnapshot(
                    pkg = chrome,
                    isFocused = true,
                    viewIds = setOf("com.android.chrome:id/url_bar"),
                    visibleHost = "khanacademy.org",
                    pageTitle = "Khan Academy"
                )
            ),
            nowElapsedMs = 1_000L
        )
        assertEquals(BrowserSurfaceState.MAIN_URL_VISIBLE, mainObs.surfaceState)
        assertNull(
            evaluateBrowserObservation(
                pkg = chrome,
                observation = mainObs,
                fallbackHost = mainObs.resolvedHost,
                allowlistMode = true,
                customDomains = allowDomains,
                enabledCategories = emptySet(),
                kidsRestricted = false
            ).action
        )

        // 2. Chrome bottom-toolbar education PopupWindow on top + main Chrome window below -> Khan allowed, example blocked!
        val popupAllowedObs = tracker.evaluate(
            pkg = chrome,
            samePkgWindows = listOf(
                BrowserWindowSnapshot(
                    pkg = chrome,
                    isFocused = true,
                    viewIds = setOf(
                        "com.android.chrome:id/education_title",
                        "com.android.chrome:id/positive_button",
                        "com.android.chrome:id/negative_button"
                    ),
                    visibleHost = null,
                    pageTitle = "A new look for easy access to your essentials"
                ),
                BrowserWindowSnapshot(
                    pkg = chrome,
                    isFocused = false,
                    viewIds = setOf("com.android.chrome:id/url_bar"),
                    visibleHost = "khanacademy.org",
                    pageTitle = "Algebra | Khan Academy"
                )
            ),
            nowElapsedMs = 2_000L
        )
        assertEquals(BrowserSurfaceState.OWNED_POPUP_OVER_MAIN, popupAllowedObs.surfaceState)
        assertEquals("khanacademy.org", popupAllowedObs.resolvedHost)
        assertNull(
            evaluateBrowserObservation(
                pkg = chrome,
                observation = popupAllowedObs,
                fallbackHost = popupAllowedObs.resolvedHost,
                allowlistMode = true,
                customDomains = allowDomains,
                enabledCategories = emptySet(),
                kidsRestricted = false
            ).action
        )

        val popupBlockedObs = tracker.evaluate(
            pkg = chrome,
            samePkgWindows = listOf(
                BrowserWindowSnapshot(
                    pkg = chrome,
                    isFocused = true,
                    viewIds = setOf("com.android.chrome:id/education_title"),
                    visibleHost = null,
                    pageTitle = "A new look for easy access to your essentials"
                ),
                BrowserWindowSnapshot(
                    pkg = chrome,
                    isFocused = false,
                    viewIds = setOf("com.android.chrome:id/url_bar"),
                    visibleHost = "example.org",
                    pageTitle = "Example Domain"
                )
            ),
            nowElapsedMs = 2_500L
        )
        val blockedEval = evaluateBrowserObservation(
            pkg = chrome,
            observation = popupBlockedObs,
            fallbackHost = popupBlockedObs.resolvedHost,
            allowlistMode = true,
            customDomains = allowDomains,
            enabledCategories = emptySet(),
            kidsRestricted = false
        )
        assertEquals(BlockAction.BLOCK_BROWSER_DOMAIN, blockedEval.action)
        assertEquals("website_blocked", blockedEval.reasonCode)

        // 3. New Tab under tooltip popup stays benign so user can type URL
        val ntpPopupObs = tracker.evaluate(
            pkg = chrome,
            samePkgWindows = listOf(
                BrowserWindowSnapshot(
                    pkg = chrome,
                    isFocused = true,
                    viewIds = setOf("com.android.chrome:id/education_title")
                ),
                BrowserWindowSnapshot(
                    pkg = chrome,
                    isFocused = false,
                    viewIds = setOf("com.android.chrome:id/new_tab_page_layout", "com.android.chrome:id/search_box_text"),
                    pageTitle = "New tab"
                )
            ),
            nowElapsedMs = 3_000L
        )
        assertEquals(BrowserSurfaceState.NEW_TAB, ntpPopupObs.surfaceState)
        assertNull(
            evaluateBrowserObservation(
                pkg = chrome,
                observation = ntpPopupObs,
                fallbackHost = null,
                allowlistMode = true,
                customDomains = allowDomains,
                enabledCategories = emptySet(),
                kidsRestricted = false
            ).action
        )

        // 4. Address entry permits partial typing briefly then blocks if left unverified or switched to disallowed domain
        val typingObs = tracker.evaluate(
            pkg = chrome,
            samePkgWindows = listOf(
                BrowserWindowSnapshot(
                    pkg = chrome,
                    isFocused = true,
                    viewIds = setOf("com.android.chrome:id/url_bar"),
                    visibleHost = null,
                    urlBarFocused = true,
                    rawUrlText = "wikip"
                )
            ),
            nowElapsedMs = 4_000L
        )
        assertEquals(BrowserSurfaceState.ADDRESS_ENTRY, typingObs.surfaceState)
        assertTrue(typingObs.addressEntryPending)
        assertNull(
            evaluateBrowserObservation(
                pkg = chrome,
                observation = typingObs,
                fallbackHost = null,
                allowlistMode = true,
                customDomains = allowDomains,
                enabledCategories = emptySet(),
                kidsRestricted = false
            ).action
        )

        // 5. Scroll hides toolbar on approved Brave host: bounded TTL works inside window, never indefinite!
        val braveObs = tracker.evaluate(
            pkg = brave,
            samePkgWindows = listOf(
                BrowserWindowSnapshot(
                    pkg = brave,
                    isFocused = true,
                    viewIds = setOf("com.brave.browser:id/url_bar"),
                    visibleHost = "wikipedia.org",
                    pageTitle = "Photosynthesis - Wikipedia"
                )
            ),
            nowElapsedMs = 10_000L
        )
        assertEquals("wikipedia.org", braveObs.resolvedHost)

        val scrolledWithinTtl = tracker.evaluate(
            pkg = brave,
            samePkgWindows = listOf(
                BrowserWindowSnapshot(
                    pkg = brave,
                    isFocused = true,
                    pageTitle = "Photosynthesis - Wikipedia"
                )
            ),
            nowElapsedMs = 16_000L
        )
        assertEquals(BrowserSurfaceState.HIDDEN_TOOLBAR_CACHED, scrolledWithinTtl.surfaceState)
        assertEquals("wikipedia.org", scrolledWithinTtl.resolvedHost)

        val scrolledExpired = tracker.evaluate(
            pkg = brave,
            samePkgWindows = listOf(
                BrowserWindowSnapshot(
                    pkg = brave,
                    isFocused = true,
                    pageTitle = "Photosynthesis - Wikipedia"
                )
            ),
            nowElapsedMs = 25_000L
        )
        assertEquals(BrowserSurfaceState.UNVERIFIED_CONTENT, scrolledExpired.surfaceState)
        val unverifiedEval = evaluateBrowserObservation(
            pkg = brave,
            observation = scrolledExpired,
            fallbackHost = null,
            allowlistMode = true,
            customDomains = allowDomains,
            enabledCategories = emptySet(),
            kidsRestricted = false
        )
        assertEquals(BlockAction.BLOCK_BROWSER_DOMAIN, unverifiedEval.action)
        assertEquals("website_unverified", unverifiedEval.reasonCode)

        // 6. Redirect (title changes when host missing) & Tab Switch & External App immediately purge cached approved host
        tracker.evaluate(
            pkg = chrome,
            samePkgWindows = listOf(
                BrowserWindowSnapshot(pkg = chrome, isFocused = true, visibleHost = "khanacademy.org", pageTitle = "Khan Academy")
            ),
            nowElapsedMs = 30_000L
        )
        val redirectObs = tracker.evaluate(
            pkg = chrome,
            samePkgWindows = listOf(
                BrowserWindowSnapshot(pkg = chrome, isFocused = true, visibleHost = null, pageTitle = "Instagram Reels")
            ),
            nowElapsedMs = 31_000L
        )
        assertEquals(BrowserSurfaceState.REDIRECT_OR_NAV_CHANGE, redirectObs.surfaceState)
        assertNull(redirectObs.resolvedHost)

        tracker.evaluate(
            pkg = chrome,
            samePkgWindows = listOf(
                BrowserWindowSnapshot(pkg = chrome, isFocused = true, visibleHost = "khanacademy.org", pageTitle = "Khan Academy")
            ),
            nowElapsedMs = 32_000L
        )
        val tabSwitchObs = tracker.evaluate(
            pkg = chrome,
            samePkgWindows = listOf(
                BrowserWindowSnapshot(pkg = chrome, isFocused = true, viewIds = setOf("com.android.chrome:id/tab_grid"))
            ),
            nowElapsedMs = 33_000L
        )
        assertEquals(BrowserSurfaceState.TAB_SWITCHER, tabSwitchObs.surfaceState)
        assertNull(tabSwitchObs.resolvedHost)

        val externalObs = tracker.evaluate(
            pkg = "com.instagram.android",
            samePkgWindows = emptyList(),
            nowElapsedMs = 34_000L
        )
        assertEquals(BrowserSurfaceState.EXTERNAL_APP, externalObs.surfaceState)
        val backWithoutHost = tracker.evaluate(
            pkg = chrome,
            samePkgWindows = listOf(BrowserWindowSnapshot(pkg = chrome, isFocused = true, pageTitle = "")),
            nowElapsedMs = 34_500L
        )
        assertEquals(BrowserSurfaceState.UNVERIFIED_CONTENT, backWithoutHost.surfaceState)
        assertNull(backWithoutHost.resolvedHost)
    }

    @Test
    fun all24BuiltinModesEnforceIndividualPoliciesCorrectly() {
        val all = ModeCatalog.defaultModes()
        val active = all.filter { !it.futureScoped }
        assertEquals(24, active.size)
        val groupStudy = all.first { it.id == "group_study" }
        assertTrue(groupStudy.futureScoped)
        assertFalse(groupStudy.enabled)

        val nowWall = 100_000L
        val nowElapsed = 100_000L
        val installed = ModeCatalog.DEFAULT_READING_STUDY_PACKAGES + setOf(
            YOUTUBE_KIDS_PKG,
            "com.instagram.android",
            "com.google.android.youtube",
            "com.JindoBlu.FourPlayers",
            "com.microsoft.teams",
            "com.whatsapp",
            "com.android.chrome"
        )
        fun evalFor(mode: ModeConfig, pkg: String, viewIds: Set<String> = emptySet(), host: String? = null, usageMs: Map<String, Long> = emptyMap(), launches: Map<String, Int> = emptyMap()): PolicyDecision =
            ModePolicyEngine.evaluate(
                PolicyContext(
                    pkg = pkg,
                    ownPkg = "com.stillfocus.app",
                    protectedPackages = setOf("android", "com.android.settings", "com.android.dialer"),
                    nowWallMs = nowWall,
                    nowElapsedMs = nowElapsed,
                    nowLocal = LocalDateTime.of(2026, 12, 6, 10, 0),
                    currentBoot = 1,
                    activeMode = mode,
                    activeClock = ActiveModeClock(nowWall, nowElapsed, mode.durationMin * MINUTE_MS, 1),
                    installedUserPackages = installed,
                    detectedViewIds = viewIds,
                    detectedBrowserHost = host,
                    todayUsageMsByPkg = usageMs,
                    todayLaunchesByPkg = launches,
                    approvedYouTubeItems = listOf(YouTubeStudyItem(1L, YouTubeRuleKind.CHANNEL, "@khanacademy", "Khan"))
                )
            )

        active.forEach { mode ->
            val desc = ActiveSessionDescriptor(
                sessionId = 1L,
                modeId = mode.id,
                strict = mode.strictMode,
                kidsLocked = mode.requiresKidsPinToExit,
                allowPauseResume = mode.allowPauseResume
            )
            val pauseCheck = SessionTransitionPolicy.evaluate(TransitionRequest(TransitionAction.PAUSE_RESUME, activeSession = desc))
            assertEquals(mode.allowPauseResume, pauseCheck == TransitionResult.Allowed, "pause contract for ${mode.id}")
            when (mode.id) {
                "kids" -> {
                    assertEquals(BlockAction.BLOCK_FULL, evalFor(mode, "com.instagram.android").action)
                    assertEquals(BlockAction.ALLOW, evalFor(mode, YOUTUBE_KIDS_PKG).action)
                }
                "youtube_study" -> {
                    assertEquals(BlockAction.BLOCK_YOUTUBE_NON_STUDY, evalFor(mode, YOUTUBE_PKG, viewIds = setOf("com.google.android.youtube:id/pivot_bar")).action)
                }
                "reels_free" -> {
                    assertEquals(BlockAction.ALLOW, evalFor(mode, "com.instagram.android").action)
                    assertEquals(BlockAction.BLOCK_REELS, evalFor(mode, "com.instagram.android", viewIds = setOf("com.instagram.android:id/clips_video_container")).action)
                }
                "shorts_free" -> {
                    assertEquals(BlockAction.ALLOW, evalFor(mode, YOUTUBE_PKG).action)
                    assertEquals(BlockAction.BLOCK_SHORTS, evalFor(mode, YOUTUBE_PKG, viewIds = setOf("com.google.android.youtube:id/reel_watch_fragment_root")).action)
                }
                "browser_study" -> {
                    assertEquals(BlockAction.ALLOW, evalFor(mode, "com.android.chrome", host = "khanacademy.org").action)
                    assertEquals(BlockAction.BLOCK_BROWSER_DOMAIN, evalFor(mode, "com.android.chrome", host = "reddit.com").action)
                }
                "safe_browsing" -> {
                    assertEquals(BlockAction.BLOCK_BROWSER_UNSAFE, evalFor(mode, "com.android.chrome", host = "pornhub.com").action)
                    assertEquals(BlockAction.ALLOW, evalFor(mode, "com.android.chrome", host = "wikipedia.org").action)
                }
                "reading" -> {
                    assertEquals(BlockAction.ALLOW, evalFor(mode, "com.amazon.kindle").action)
                    assertEquals(BlockAction.BLOCK_FULL, evalFor(mode, "com.instagram.android").action)
                }
                "mindful" -> {
                    assertEquals(BlockAction.MINDFUL_PAUSE, evalFor(mode, "com.instagram.android").action)
                    assertEquals(BlockAction.ALLOW, evalFor(mode, "com.whatsapp").action)
                }
                "screen_reduction" -> {
                    assertEquals(BlockAction.ALLOW, evalFor(mode, "com.instagram.android", usageMs = mapOf("com.instagram.android" to 5 * MINUTE_MS)).action)
                    assertEquals(BlockAction.BLOCK_FULL, evalFor(mode, "com.instagram.android", usageMs = mapOf("com.instagram.android" to 31 * MINUTE_MS)).action)
                }
                "social_detox" -> {
                    assertEquals(BlockAction.BLOCK_FULL, evalFor(mode, "com.instagram.android").action)
                }
                "weekend" -> {
                    assertEquals(BlockAction.BLOCK_FULL, evalFor(mode, "com.microsoft.teams").action)
                }
                "gaming_detox" -> {
                    assertEquals(BlockAction.BLOCK_FULL, evalFor(mode, "com.JindoBlu.FourPlayers").action)
                }
                "custom" -> {
                    val customWithApp = mode.copy(apps = setOf("com.instagram.android"))
                    assertEquals(BlockAction.BLOCK_FULL, evalFor(customWithApp, "com.instagram.android").action)
                    assertEquals(BlockAction.ALLOW, evalFor(customWithApp, "com.whatsapp").action)
                }
                else -> {
                    // study, deep_focus, pomodoro, exam, sleep, work, morning_routine, family_time, digital_minimalist, meeting, meditation
                    val targetBlocked = mode.apps.firstOrNull { it != "com.whatsapp" } ?: mode.apps.first()
                    assertEquals(BlockAction.BLOCK_FULL, evalFor(mode, targetBlocked).action, "Expected ${mode.id} to block $targetBlocked")
                    if (mode.id == "digital_minimalist") {
                        assertEquals(BlockAction.MINDFUL_PAUSE, evalFor(mode, "org.telegram.messenger").action)
                    }
                    if (mode.strictMode) {
                        assertTrue(evalFor(mode, targetBlocked).enforceWithoutEmergency)
                    }
                }
            }
        }
    }
}
