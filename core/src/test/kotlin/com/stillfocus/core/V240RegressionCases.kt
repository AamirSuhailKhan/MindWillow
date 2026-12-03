package com.stillfocus.core

import java.time.LocalDateTime

/** Pure regression cases, also executable via scripts/v240-core-smoke.sh without Gradle. */
object V240RegressionCases {
    fun runAll(): Int {
        var count = 0
        fun verify(name: String, body: () -> Unit) {
            body()
            count++
            println("PASS: $name")
        }
        val controller = OverlayLifecycleController()
        val key = OverlayRestrictionKey("blocked.app", BlockAction.BLOCK_FULL, "blocked", "Study", false, false, "en")
        val observation = OverlayObservation(true, true, "own.app", false, "own.app", null, ObservedWindowType.OWN_ACCESSIBILITY_OVERLAY)
        verify("overlay remains attached across 100 missing-root observations") {
            controller.onOverlayAttached(key, "5 min")
            repeat(100) { check(controller.resolveObservation(observation) == OverlayResolution.HoldTransient("blocked.app")) }
        }
        verify("confirmed new app is evaluated") {
            check(controller.resolveObservation(observation.copy(topApplicationPkg = "allowed.app")) == OverlayResolution.EvaluateApp("allowed.app"))
        }
        verify("actual own activity and system shade remain accessible") {
            check(controller.resolveObservation(observation.copy(ownActivityResumed = true, topApplicationPkg = "own.app", focusedWindowType = ObservedWindowType.APPLICATION)) == OverlayResolution.HideOwnActivity)
            check(controller.resolveObservation(observation.copy(systemShadeExpanded = true)) == OverlayResolution.HideSystemWindow)
        }
        verify("inactive protection can teardown") {
            check(controller.resolveObservation(observation.copy(hasActiveWork = false)) == OverlayResolution.TeardownAll)
        }
        verify("same restriction updates remaining text without new window directive") {
            check(controller.nextOverlayDirective(key, "4 min") is OverlayActionDirective.KeepOrUpdateRemaining)
        }
        val base = PolicyContext(pkg = YOUTUBE_KIDS_PKG, ownPkg = "own.app", protectedPackages = setOf("com.android.dialer"),
            nowWallMs = 100000L, nowElapsedMs = 10000L, nowLocal = LocalDateTime.of(2026,11,30,12,0), currentBoot = 1,
            kidsPolicy = KidsPolicyConfig(kidsModeActive = true, allowYouTubeKids = true))
        verify("YouTube Kids requires caregiver setup acknowledgment") {
            check(ModePolicyEngine.evaluate(base).reasonCode == "kids_youtube_setup_required")
        }
        val configured = base.copy(kidsPolicy = base.kidsPolicy.copy(youtubeKidsGuidedDone = true))
        verify("configured official YouTube Kids allowed") { check(ModePolicyEngine.evaluate(configured).action == BlockAction.ALLOW) }
        verify("disabled YouTube Kids cannot escape via default approved list") {
            check(ModePolicyEngine.evaluate(configured.copy(kidsPolicy = configured.kidsPolicy.copy(allowYouTubeKids = false))).action == BlockAction.BLOCK_FULL)
        }
        verify("YouTube Kids respects daily cap") {
            val limited = configured.copy(kidsPolicy = configured.kidsPolicy.copy(appLimitsMin = mapOf(YOUTUBE_KIDS_PKG to 10)), todayUsageMsByPkg = mapOf(YOUTUBE_KIDS_PKG to 10L * MINUTE_MS))
            check(ModePolicyEngine.evaluate(limited).reasonCode == "kids_app_limit")
        }
        verify("regular YouTube cannot use adult or temporary exception") {
            val regular = configured.copy(pkg = YOUTUBE_PKG, emergencyBypassUntilElapsed = 900000L, kidsExceptionUntilElapsedByPkg = mapOf(YOUTUBE_PKG to 900000L))
            check(ModePolicyEngine.evaluate(regular).action == BlockAction.KIDS_YOUTUBE_REDIRECT)
        }
        verify("unapproved browser cannot be opened merely by relaxing global browser restriction") {
            check(ModePolicyEngine.evaluate(configured.copy(pkg = "com.android.chrome", kidsPolicy = configured.kidsPolicy.copy(restrictBrowser = false))).action == BlockAction.BLOCK_FULL)
        }
        verify("caregiver temporary access remains available for ordinary apps") {
            val ordinary = configured.copy(pkg = "approved.game", kidsExceptionUntilElapsedByPkg = mapOf("approved.game" to 900000L),
                kidsPolicy = configured.kidsPolicy.copy(appLimitsMin = mapOf("approved.game" to 5)), todayUsageMsByPkg = mapOf("approved.game" to 5L * MINUTE_MS))
            check(ModePolicyEngine.evaluate(ordinary).reasonCode == "kids_parent_exception")
        }
        verify("emergency dialer is accessible") { check(ModePolicyEngine.evaluate(configured.copy(pkg = "com.android.dialer")).action == BlockAction.ALLOW) }
        verify("unknown YouTube surfaces fail closed, even with empty metadata") {
            check(YouTubeAccessibilityRegistry.evaluateYouTubeScreen(emptySet(), "", emptyList(), true, true) == "youtube_no_approved_items")
            val approved = listOf(YouTubeStudyItem(1, YouTubeRuleKind.CHANNEL, "@khanacademy", "Khan Academy"))
            check(YouTubeAccessibilityRegistry.evaluateYouTubeScreen(emptySet(), "", approved, true, true) == "youtube_unapproved_video")
            check(YouTubeAccessibilityRegistry.evaluateYouTubeScreen(setOf("player_view"), "Khan Academy", approved, true, true) == null)
        }
        verify("strict study enforces home filter even if preference off") {
            val study = ModeCatalog.defaultModes().first { it.id == "youtube_study" }.copy(strictMode = true)
            val ctx = base.copy(pkg = YOUTUBE_PKG, kidsPolicy = KidsPolicyConfig(), activeMode = study,
                approvedYouTubeItems = listOf(YouTubeStudyItem(1, YouTubeRuleKind.CHANNEL, "@khanacademy", "Khan Academy")),
                detectedViewIds = setOf("home_tab"), blockYouTubeHomeRecommendations = false)
            check(ModePolicyEngine.evaluate(ctx).reasonCode == "youtube_home_blocked")
        }
        verify("YouTube link importer rejects lookalike and malicious URLs") {
            listOf("https://youtube.com.evil.test/watch?v=dQw4w9WgXcQ", "https://evil-youtu.be/dQw4w9WgXcQ", "https://evil.test/@khanacademy", "@bad/path", "https://youtu.be/invalid", "https://www.youtube.com/watch?v=bad").forEach { check(parseYouTubeTarget(it) == null) { it } }
        }
        verify("valid links preserve case-sensitive IDs") {
            check(parseYouTubeTarget("https://youtu.be/dQw4w9WgXcQ?t=12")?.value == "dQw4w9WgXcQ")
            check(parseYouTubeTarget("https://www.youtube.com/channel/UCAbCdEfG/videos")?.value == "channel/UCAbCdEfG")
            check(parseYouTubeTarget("https://www.youtube.com/@KhanAcademy")?.value == "@khanacademy")
            check(parseYouTubeTarget("https://www.youtube.com/playlist?list=PL123456")?.value == "PL123456")
        }
        return count
    }
}
