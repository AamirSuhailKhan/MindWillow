package com.stillfocus.core

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.LocalDateTime

class Milestone5CoreTest {
    private val safeSet = setOf("com.android.systemui")

    @Test
    fun youtubeStudyFailsClosedWhenEmptyAndAvoidsSubstringBypass() {
        assertEquals(
            "youtube_no_approved_items",
            YouTubeAccessibilityRegistry.evaluateYouTubeScreen(
                ids = setOf("com.google.android.youtube:id/player_view"),
                screenText = "Random Video",
                approvedItems = emptyList(),
                blockHomeAndRecs = true,
                blockComments = true
            )
        )
        assertEquals(
            "youtube_no_approved_items",
            YouTubeAccessibilityRegistry.evaluateYouTubeScreen(
                ids = setOf("com.google.android.youtube:id/home_tab"),
                screenText = "",
                approvedItems = emptyList(),
                blockHomeAndRecs = true,
                blockComments = true
            )
        )

        val approvedMathAndIit = listOf(
            YouTubeStudyItem(1L, YouTubeRuleKind.CHANNEL, "math", "Math"),
            YouTubeStudyItem(2L, YouTubeRuleKind.CHANNEL, "@iit", "IIT")
        )
        // Word boundary prevents "aftermath" from matching "math"
        assertEquals(
            "youtube_unapproved_video",
            YouTubeAccessibilityRegistry.evaluateYouTubeScreen(
                ids = setOf("com.google.android.youtube:id/player_view"),
                screenText = "Aftermath Gaming Highlights",
                approvedItems = approvedMathAndIit,
                blockHomeAndRecs = true,
                blockComments = true
            )
        )
        // Exact @iit handle (3 chars) now matches legitimately
        assertNull(
            YouTubeAccessibilityRegistry.evaluateYouTubeScreen(
                ids = setOf("com.google.android.youtube:id/player_view"),
                screenText = "Linear Algebra Lecture · @iit",
                approvedItems = approvedMathAndIit,
                blockHomeAndRecs = true,
                blockComments = true
            )
        )
        // Search feed blocked when blockHomeAndRecs = true
        assertEquals(
            "youtube_home_blocked",
            YouTubeAccessibilityRegistry.evaluateYouTubeScreen(
                ids = setOf("com.google.android.youtube:id/search_results_list"),
                screenText = "",
                approvedItems = approvedMathAndIit,
                blockHomeAndRecs = true,
                blockComments = true
            )
        )
    }

    @Test
    fun browserAllowlistFailsClosedWhenHostMissingUnlessBenignStartPage() {
        val browserStudyMode = ModeCatalog.defaultModes().first { it.id == "browser_study" }
        val baseCtx = PolicyContext(
            pkg = "com.android.chrome",
            ownPkg = "com.stillfocus.app",
            protectedPackages = safeSet,
            nowWallMs = 1_000_000L,
            nowElapsedMs = 50_000L,
            nowLocal = LocalDateTime.of(2026, 11, 29, 10, 0),
            currentBoot = 1,
            activeMode = browserStudyMode,
            activeClock = ActiveModeClock(1_000_000L, 50_000L, 60 * MINUTE_MS, 1)
        )

        // Unknown / hidden omnibox under allowlist fails closed
        assertEquals(
            BlockAction.BLOCK_BROWSER_DOMAIN,
            ModePolicyEngine.evaluate(
                baseCtx.copy(detectedBrowserHost = null, detectedBrowserTitle = "Instagram Reels")
            ).action
        )
        assertEquals(
            BlockAction.BLOCK_BROWSER_DOMAIN,
            ModePolicyEngine.evaluate(
                baseCtx.copy(detectedBrowserHost = null, detectedBrowserTitle = "")
            ).action
        )

        // Benign Chrome NTP lets user type an approved study URL
        assertEquals(
            BlockAction.ALLOW,
            ModePolicyEngine.evaluate(
                baseCtx.copy(
                    detectedBrowserHost = null,
                    detectedBrowserTitle = "New tab",
                    detectedViewIds = setOf("com.android.chrome:id/new_tab_page_layout", "com.android.chrome:id/search_box_text")
                )
            ).action
        )

        // Approved study host passes; unapproved domain fails closed
        assertEquals(
            BlockAction.ALLOW,
            ModePolicyEngine.evaluate(baseCtx.copy(detectedBrowserHost = "khanacademy.org")).action
        )
        assertEquals(
            BlockAction.BLOCK_BROWSER_DOMAIN,
            ModePolicyEngine.evaluate(baseCtx.copy(detectedBrowserHost = "instagram.com")).action
        )
    }

    @Test
    fun expandedPresetsAndAppClassifierCoverRegionalAndGlobalApps() {
        assertTrue("com.dts.freefiremax" in ModeCatalog.DEFAULT_GAMING_PACKAGES)
        assertTrue("com.ludo.king" in ModeCatalog.DEFAULT_GAMING_PACKAGES)
        assertTrue("in.startv.hotstar" in ModeCatalog.DEFAULT_VIDEO_PACKAGES)
        assertTrue("org.telegram.messenger" in ModeCatalog.DEFAULT_SOCIAL_PACKAGES)

        val reading = ModeCatalog.defaultModes().first { it.id == "reading" }
        assertTrue("org.readera" in reading.apps)
        val weekend = ModeCatalog.defaultModes().first { it.id == "weekend" }
        assertTrue("com.google.android.gm" in weekend.apps)

        assertEquals(AppPickCategory.GAMES, ModeCatalog.classifyAppCategory("com.dts.freefiremax"))
        assertEquals(AppPickCategory.VIDEO, ModeCatalog.classifyAppCategory("in.startv.hotstar"))
        assertEquals(AppPickCategory.SOCIAL, ModeCatalog.classifyAppCategory("com.whatsapp"))
        assertEquals(AppPickCategory.STUDY_READ, ModeCatalog.classifyAppCategory("org.readera"))
        assertEquals(AppPickCategory.PRODUCTIVITY, ModeCatalog.classifyAppCategory("us.zoom.videomeetings"))

        assertTrue(shortVideo("com.instagram.android", setOf("com.instagram.android:id/clips_viewer_media_info")))
        assertFalse(shortVideo("com.instagram.android", setOf("com.instagram.android:id/feed_tab")))
    }
}
