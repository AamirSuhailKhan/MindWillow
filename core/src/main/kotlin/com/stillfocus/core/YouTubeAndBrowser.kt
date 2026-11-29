package com.stillfocus.core

import java.net.URI

const val YOUTUBE_PKG = "com.google.android.youtube"
const val YOUTUBE_KIDS_PKG = "com.google.android.apps.youtube.kids"
const val FAMILY_LINK_PKG = "com.google.android.apps.kids.familylink"

enum class YouTubeRuleKind {
    CHANNEL,
    VIDEO,
    PLAYLIST
}

data class YouTubeStudyItem(
    val id: Long = 0L,
    val kind: YouTubeRuleKind,
    val value: String,
    val label: String
)

data class CuratedStudyShortcut(
    val title: String,
    val channelOrTopic: String,
    val officialUrl: String
)

val CURATED_STUDY_SHORTCUTS = listOf(
    CuratedStudyShortcut(
        title = "Khan Academy Lectures",
        channelOrTopic = "Mathematics & Science",
        officialUrl = "https://www.youtube.com/@khanacademy"
    ),
    CuratedStudyShortcut(
        title = "NPTEL Engineering & CS",
        channelOrTopic = "IIT / IISc Open Courses",
        officialUrl = "https://www.youtube.com/@iit"
    ),
    CuratedStudyShortcut(
        title = "NCERT Official Channel",
        channelOrTopic = "School Curriculum India",
        officialUrl = "https://www.youtube.com/@NCERTOFFICIAL"
    ),
    CuratedStudyShortcut(
        title = "3Blue1Brown Visual Math",
        channelOrTopic = "Calculus & Linear Algebra",
        officialUrl = "https://www.youtube.com/@3blue1brown"
    )
)

/**
 * Normalizes a YouTube video, playlist, or channel input cleanly for local Study Mode checks
 * without querying any private scraping APIs or modifying the official YouTube app.
 */
fun parseYouTubeTarget(raw: String, customLabel: String = ""): YouTubeStudyItem? {
    val trimmed = raw.trim()
    if (trimmed.isEmpty()) return null

    if (trimmed.startsWith("@") && trimmed.length >= 2 && !trimmed.contains(' ')) {
        val handle = trimmed.lowercase().trimEnd('/')
        return YouTubeStudyItem(0L, YouTubeRuleKind.CHANNEL, handle, customLabel.ifBlank { trimmed })
    }

    val uri = runCatching {
        val normalized = if ("://" in trimmed) trimmed else "https://youtube.com/${trimmed.trimStart('/')}"
        URI(normalized)
    }.getOrNull()

    if (uri != null) {
        val host = uri.host?.lowercase().orEmpty()
        val path = uri.path.orEmpty().trim('/')
        val query = uri.rawQuery.orEmpty()
        val queryMap = query.split('&').mapNotNull { part ->
            val idx = part.indexOf('=')
            if (idx > 0) part.substring(0, idx) to part.substring(idx + 1) else null
        }.toMap()

        if (host.contains("youtu.be") && path.isNotBlank()) {
            val videoId = path.substringBefore('/')
            return YouTubeStudyItem(0L, YouTubeRuleKind.VIDEO, videoId, customLabel.ifBlank { "Video $videoId" })
        }

        if (host.contains("youtube.com")) {
            val listId = queryMap["list"]
            if (path.startsWith("playlist") && !listId.isNullOrBlank()) {
                return YouTubeStudyItem(0L, YouTubeRuleKind.PLAYLIST, listId, customLabel.ifBlank { "Playlist $listId" })
            }
            val videoId = queryMap["v"]
            if (!videoId.isNullOrBlank()) {
                return YouTubeStudyItem(0L, YouTubeRuleKind.VIDEO, videoId, customLabel.ifBlank { "Video $videoId" })
            }
            if (path.startsWith("@")) {
                val handle = "@" + path.removePrefix("@").substringBefore('/').lowercase()
                return YouTubeStudyItem(0L, YouTubeRuleKind.CHANNEL, handle, customLabel.ifBlank { handle })
            }
            if (path.startsWith("channel/") || path.startsWith("c/") || path.startsWith("user/")) {
                return YouTubeStudyItem(0L, YouTubeRuleKind.CHANNEL, path.lowercase(), customLabel.ifBlank { path })
            }
        }
    }

    val safeName = trimmed.lowercase().replace(Regex("\\s+"), " ")
    if (safeName.length < 2) return null
    return YouTubeStudyItem(0L, YouTubeRuleKind.CHANNEL, safeName, customLabel.ifBlank { trimmed })
}

fun isYouTubeWebHost(host: String?): Boolean {
    val h = host?.trim()?.lowercase()?.trimEnd('.') ?: return false
    return h == "youtube.com" || h.endsWith(".youtube.com") || h == "youtu.be"
}

/**
 * Version-aware local accessibility inspection rules for YouTube Study Mode.
 * Marked experimental because third-party app view IDs can vary across YouTube updates.
 */
object YouTubeAccessibilityRegistry {
    const val EXPERIMENTAL = true

    private val HOME_FEED_TAB_IDS = setOf(
        "pivot_bar",
        "home_tab",
        "explore_tab",
        "subscriptions_tab",
        "feed_filter_bar",
        "rich_grid_recycler"
    )

    private val COMMENTS_VIEW_IDS = setOf(
        "comments_entry_point_header",
        "engagement_panel_wrapper",
        "comment_composer",
        "comments_section"
    )

    private val RECOMMENDATION_IDS = setOf(
        "watch_next_recycler_view",
        "related_videos"
    )

    fun evaluateYouTubeScreen(
        ids: Set<String>,
        screenText: String,
        approvedItems: List<YouTubeStudyItem>,
        blockHomeAndRecs: Boolean,
        blockComments: Boolean
    ): String? {
        val simpleIds = ids.map { it.substringAfterLast('/') }.toSet()
        val normalizedScreen = screenText.lowercase()

        if (blockComments && simpleIds.any { it in COMMENTS_VIEW_IDS }) {
            return "youtube_comments_blocked"
        }

        if (approvedItems.isNotEmpty() && normalizedScreen.isNotBlank()) {
            val matchesApproved = approvedItems.any { item ->
                val target = item.value.removePrefix("@").lowercase()
                val label = item.label.lowercase()
                (target.length >= 3 && target in normalizedScreen) ||
                    (label.length >= 3 && label in normalizedScreen)
            }
            if (matchesApproved && simpleIds.none { it in RECOMMENDATION_IDS }) {
                return null
            }
        }

        if (blockHomeAndRecs && simpleIds.any { it in HOME_FEED_TAB_IDS }) {
            return "youtube_home_blocked"
        }
        return null
    }
}

enum class DomainCategory(val label: String) {
    ADULT_UNSAFE("Adult & Unsafe Sites"),
    SOCIAL("Social Media"),
    VIDEO_ENTERTAINMENT("Streaming & Video"),
    GAMING("Online Gaming"),
    SHOPPING("Shopping & Deals")
}

private val CATEGORY_DOMAINS: Map<DomainCategory, Set<String>> = mapOf(
    DomainCategory.ADULT_UNSAFE to setOf(
        "pornhub.com", "xvideos.com", "xnxx.com", "xhamster.com", "redtube.com",
        "onlyfans.com", "chaturbate.com", "bet365.com", "dream11.com", "1xbet.com"
    ),
    DomainCategory.SOCIAL to setOf(
        "instagram.com", "facebook.com", "x.com", "twitter.com", "tiktok.com",
        "reddit.com", "snapchat.com", "threads.net"
    ),
    DomainCategory.VIDEO_ENTERTAINMENT to setOf(
        "youtube.com", "youtu.be", "netflix.com", "primevideo.com",
        "hotstar.com", "twitch.tv"
    ),
    DomainCategory.GAMING to setOf(
        "poki.com", "crazygames.com", "roblox.com", "steampowered.com", "chess.com"
    ),
    DomainCategory.SHOPPING to setOf(
        "amazon.in", "amazon.com", "flipkart.com", "myntra.com", "meesho.com", "ajio.com"
    )
)

private val UNSAFE_TITLE_KEYWORDS = setOf("nsfw", "porn", "xxx", "18+ adult")

private val SUPPORTED_BROWSERS = mapOf(
    "com.android.chrome" to "Google Chrome",
    "com.chrome.beta" to "Chrome Beta",
    "com.chrome.dev" to "Chrome Dev",
    "org.mozilla.firefox" to "Firefox",
    "com.microsoft.emmx" to "Microsoft Edge",
    "com.brave.browser" to "Brave",
    "com.opera.browser" to "Opera",
    "com.sec.android.app.sbrowser" to "Samsung Internet",
    "com.vivaldi.browser" to "Vivaldi"
)

fun isSupportedBrowser(pkg: String): Boolean = pkg in SUPPORTED_BROWSERS

fun isLikelyBrowserPackage(pkg: String): Boolean {
    if (pkg in SUPPORTED_BROWSERS) return true
    val lower = pkg.lowercase()
    return lower.contains("browser") ||
        lower.contains("duckduckgo") ||
        lower.contains("opera") ||
        lower.contains("ucmobile") ||
        lower.contains("kiwibrowser") ||
        lower.contains("torproject")
}

fun supportedBrowserNames(): List<String> = SUPPORTED_BROWSERS.values.distinct()

/**
 * Pure domain/host evaluator for Browser Study Allowlist, Blocklist, and Safe Browsing.
 * Performs no HTTPS MITM inspection and stores no browsing history.
 */
fun evaluateBrowserAccess(
    pkg: String,
    host: String?,
    pageTitle: String = "",
    allowlistMode: Boolean,
    customDomains: Set<String>,
    enabledCategories: Set<DomainCategory>,
    kidsRestricted: Boolean
): BlockAction? {
    if (!isSupportedBrowser(pkg) && isLikelyBrowserPackage(pkg)) {
        return BlockAction.BLOCK_BROWSER_UNSUPPORTED
    }

    val normalizedHost = host?.trim()?.lowercase()?.trimEnd('.')
    if (normalizedHost != null) {
        val unsafeCategoryHit = (enabledCategories.filter { it == DomainCategory.ADULT_UNSAFE } +
            if (kidsRestricted) listOf(DomainCategory.ADULT_UNSAFE) else emptyList())
            .flatMap { CATEGORY_DOMAINS[it].orEmpty() }
            .any { hostMatches(normalizedHost, it) }
        if (unsafeCategoryHit) {
            return BlockAction.BLOCK_BROWSER_UNSAFE
        }

        if (allowlistMode) {
            val allowed = customDomains.mapNotNull { normalizeDomainRule(it) }
                .any { hostMatches(normalizedHost, it) }
            if (!allowed) return BlockAction.BLOCK_BROWSER_DOMAIN
        } else {
            val categoryBlocked = enabledCategories
                .filter { it != DomainCategory.ADULT_UNSAFE }
                .flatMap { CATEGORY_DOMAINS[it].orEmpty() }
                .any { hostMatches(normalizedHost, it) }
            val customBlocked = customDomains.mapNotNull { normalizeDomainRule(it) }
                .any { hostMatches(normalizedHost, it) }
            if (categoryBlocked || customBlocked) {
                return BlockAction.BLOCK_BROWSER_DOMAIN
            }
        }
    }

    if ((DomainCategory.ADULT_UNSAFE in enabledCategories || kidsRestricted) && pageTitle.isNotBlank()) {
        val lowerTitle = pageTitle.lowercase()
        if (UNSAFE_TITLE_KEYWORDS.any { it in lowerTitle }) {
            return BlockAction.BLOCK_BROWSER_UNSAFE
        }
    }

    return null
}
