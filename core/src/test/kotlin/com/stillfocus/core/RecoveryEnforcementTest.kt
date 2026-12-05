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

    @Test fun nonStrictAdultEmergencyBypassAllowsNonStrictBlocksWithoutWeakeningStrictOrLimits() {
        val study = ModeCatalog.defaultModes().first { it.id == "study" }.copy(
            strictMode = false,
            allowEmergency = true,
            appLimitsMin = mapOf(game to 10),
            appLaunchLimits = mapOf(game to 2)
        )
        val nonStrictCtx = ctx.copy(
            pkg = game,
            activeMode = study,
            todayUsageMsByPkg = mapOf(game to 20 * MINUTE_MS),
            todayLaunchesByPkg = mapOf(game to 5),
            emergencyBypassUntilElapsed = 500_000L
        )
        val bypassed = ModePolicyEngine.evaluate(nonStrictCtx)
        assertEquals(BlockAction.ALLOW, bypassed.action)
        assertEquals("emergency_bypass", bypassed.reasonCode)

        val noEmergencyMode = study.copy(allowEmergency = false)
        assertEquals(
            BlockAction.BLOCK_FULL,
            ModePolicyEngine.evaluate(nonStrictCtx.copy(activeMode = noEmergencyMode)).action
        )

        val strictStudy = study.copy(strictMode = true)
        assertEquals(
            BlockAction.BLOCK_FULL,
            ModePolicyEngine.evaluate(nonStrictCtx.copy(activeMode = strictStudy)).action
        )
    }

    @Test fun concurrentBrowserModesEnforceBlocklistAndIntersectAllowlistsAndMindfulAllowlistPause() {
        val template = ModeCatalog.defaultModes().first { it.id == "study" }
        val allowA = template.copy(
            id = "allow_a",
            name = "Allow A",
            apps = setOf("com.android.chrome", "com.notes.app"),
            allowlistMode = true,
            browserAllowlistMode = true,
            domains = setOf("khanacademy.org", "wikipedia.org"),
            mindfulPauseApps = setOf("com.notes.app")
        )
        val allowB = template.copy(
            id = "allow_b",
            name = "Allow B",
            allowlistMode = false,
            apps = emptySet(),
            browserAllowlistMode = true,
            domains = setOf("khanacademy.org", "reddit.com"),
            blockUnsafeDomains = true
        )
        val blockMode = template.copy(
            id = "block_reddit",
            name = "Block Reddit",
            allowlistMode = false,
            apps = emptySet(),
            browserAllowlistMode = false,
            domains = setOf("reddit.com")
        )
        val base = ctx.copy(
            pkg = "com.android.chrome",
            activeMode = allowA,
            activeScheduleModes = listOf(allowB, blockMode),
            detectedBrowserHost = "khanacademy.org"
        )
        assertEquals(BlockAction.ALLOW, ModePolicyEngine.evaluate(base).action)
        // Allowed in A but disallowed in B -> blocked by allowlist intersection
        assertEquals(BlockAction.BLOCK_BROWSER_DOMAIN, ModePolicyEngine.evaluate(base.copy(detectedBrowserHost = "wikipedia.org")).action)
        // Allowed in B & B's allowlist didn't hide blocklist mode -> blocked
        assertEquals(BlockAction.BLOCK_BROWSER_DOMAIN, ModePolicyEngine.evaluate(base.copy(detectedBrowserHost = "reddit.com")).action)
        // Allowed app in allowlist mode still honors mindfulPauseApps
        assertEquals(BlockAction.MINDFUL_PAUSE, ModePolicyEngine.evaluate(base.copy(pkg = "com.notes.app")).action)
    }

    @Test fun youtubeParserAndBrowserHeuristicsHandleEdgeFormatsSafely() {
        assertEquals(YouTubeRuleKind.VIDEO, parseYouTubeTarget("youtube.com/live/dQw4w9WgXcQ")?.kind)
        assertEquals("dQw4w9WgXcQ", parseYouTubeTarget("http://youtu.be/dQw4w9WgXcQ?t=5")?.value)
        assertEquals("@khanacademy", parseYouTubeTarget("youtube.com/@KhanAcademy")?.value)
        assertEquals("org.mozilla.fenix".let { isLikelyBrowserPackage(it) }, true)
        assertEquals("org.mozilla.firefox_beta".let { isLikelyBrowserPackage(it) }, true)
        assertEquals("org.mozilla.focus".let { isLikelyBrowserPackage(it) }, true)
        assertTrue("mozac_browser_toolbar_edit_url_view" in BROWSER_URL_VIEW_IDS)
        assertTrue(isBenignBrowserStartScreen("Chrome", setOf("com.android.chrome:id/new_tab_page_layout")))
        assertEquals(false, isBenignBrowserStartScreen("Chrome", emptySet()))
        assertEquals("google.com", extractBrowserHost("https://google.com/search?q=hello world"))
        assertEquals(null, extractBrowserHost("youtube.com study music"))
        val unsafeWhileTyping = evaluateBrowserObservation(
            pkg = "com.android.chrome",
            observation = BrowserObservationResult(
                resolvedHost = null,
                surfaceState = BrowserSurfaceState.ADDRESS_ENTRY,
                effectiveTitle = "nsfw search results",
                mergedViewIds = setOf("com.android.chrome:id/url_bar"),
                addressEntryPending = true
            ),
            fallbackHost = null,
            allowlistMode = true,
            customDomains = setOf("khanacademy.org"),
            enabledCategories = setOf(DomainCategory.ADULT_UNSAFE),
            kidsRestricted = false
        )
        assertEquals(BlockAction.BLOCK_BROWSER_UNSAFE, unsafeWhileTyping.action)
    }
}
