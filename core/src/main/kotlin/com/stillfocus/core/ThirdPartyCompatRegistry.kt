package com.stillfocus.core

enum class CompatStatus {
    VERIFIED,
    LIMITED_COMPATIBILITY,
    UNVERIFIED_VERSION,
    UNSUPPORTED
}

data class ThirdPartyAppCompat(
    val pkg: String,
    val appName: String,
    val verifiedBaselineNote: String,
    val supportedRestrictions: List<String>,
    val detectionStrategy: String,
    val knownLimitations: String,
    val fallbackPolicy: String,
    val status: CompatStatus,
    val lastReviewedDate: String
)

/**
 * Version-aware registry documenting honest detection boundaries and fallbacks
 * for supported third-party video, social, and browser applications.
 */
object ThirdPartyCompatRegistry {
    val supportedTargets: List<ThirdPartyAppCompat> = listOf(
        ThirdPartyAppCompat(
            pkg = YOUTUBE_PKG,
            appName = "YouTube",
            verifiedBaselineNote = "Tested on YouTube 21.47.483 (Android 16)",
            supportedRestrictions = listOf("Full app", "Shorts", "Home feed", "Study allowlist", "Comments drawer"),
            detectionStrategy = "View IDs + bounded watch/channel header metadata",
            knownLimitations = "Does not alter YouTube recommendation feeds internally; relies on uploader/UI text for Study matches",
            fallbackPolicy = "Full app block via Digital Shield",
            status = CompatStatus.VERIFIED,
            lastReviewedDate = "2026-11-30"
        ),
        ThirdPartyAppCompat(
            pkg = "com.android.chrome",
            appName = "Google Chrome",
            verifiedBaselineNote = "Tested on Chrome 158.0.8127.42 (Android 16)",
            supportedRestrictions = listOf("Full app", "Safe Browsing categories", "Domain blocklist/allowlist"),
            detectionStrategy = "Multi-window url_bar host extraction + scroll-hidden host TTL",
            knownLimitations = "Scroll-hidden omnibox uses bounded cache until toolbar returns",
            fallbackPolicy = "Fail-closed unknown site block or Browser Study allowlist",
            status = CompatStatus.VERIFIED,
            lastReviewedDate = "2026-11-30"
        ),
        ThirdPartyAppCompat(
            pkg = "com.brave.browser",
            appName = "Brave Browser",
            verifiedBaselineNote = "Tested on Brave 1.100.59 (Android 16)",
            supportedRestrictions = listOf("Full app", "Safe Browsing categories", "Domain blocklist/allowlist"),
            detectionStrategy = "Multi-window url_bar host extraction",
            knownLimitations = "Same bounded toolbar visibility limits as Chromium browsers",
            fallbackPolicy = "Fail-closed unknown site block",
            status = CompatStatus.VERIFIED,
            lastReviewedDate = "2026-11-30"
        ),
        ThirdPartyAppCompat(
            pkg = "com.instagram.android",
            appName = "Instagram",
            verifiedBaselineNote = "View-ID Reels detection heuristic",
            supportedRestrictions = listOf("Full app", "Reels feed"),
            detectionStrategy = "Known Reels viewer container IDs (`clips_*`, `reels_*`)",
            knownLimitations = "App layout updates can change Reels resource IDs",
            fallbackPolicy = "1-tap full Instagram block in Shield -> Shorts & Web",
            status = CompatStatus.LIMITED_COMPATIBILITY,
            lastReviewedDate = "2026-12-01"
        ),
        ThirdPartyAppCompat(
            pkg = "com.facebook.katana",
            appName = "Facebook",
            verifiedBaselineNote = "View-ID Reels detection heuristic",
            supportedRestrictions = listOf("Full app", "Reels feed"),
            detectionStrategy = "Known Facebook Reels resource IDs",
            knownLimitations = "App layout updates can change feed resource IDs",
            fallbackPolicy = "1-tap full Facebook block in Shield -> Shorts & Web",
            status = CompatStatus.LIMITED_COMPATIBILITY,
            lastReviewedDate = "2026-12-01"
        ),
        ThirdPartyAppCompat(
            pkg = "com.snapchat.android",
            appName = "Snapchat",
            verifiedBaselineNote = "Full-app block only",
            supportedRestrictions = listOf("Full app", "Daily limit", "Opening limit"),
            detectionStrategy = "Package-level foreground detection",
            knownLimitations = "Spotlight sub-feed inspection is not selectively supported without verified view-ID fixtures",
            fallbackPolicy = "Full Snapchat app block via Social Media Detox or Digital Shield",
            status = CompatStatus.UNSUPPORTED,
            lastReviewedDate = "2026-12-01"
        )
    )

    fun lookup(pkg: String): ThirdPartyAppCompat? =
        supportedTargets.firstOrNull { it.pkg == pkg }
}
