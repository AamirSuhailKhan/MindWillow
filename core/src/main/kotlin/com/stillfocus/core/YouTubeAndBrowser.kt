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

enum class YouTubeScreenState {
    HOME_FEED,
    SEARCH,
    SHORTS,
    WATCH_VIDEO,
    CHANNEL_OR_PLAYLIST,
    COMMENTS,
    UNKNOWN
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

    private val SEARCH_VIEW_IDS = setOf(
        "search_edit_text",
        "search_type_to_search",
        "search_results_list"
    )

    private val PLAYER_VIEW_IDS = setOf(
        "watch_player",
        "watch_panel",
        "watch_list",
        "player_view",
        "next_gen_watch_layout",
        "watch_next_recycler_view",
        "related_videos",
        "video_title",
        "owner_text"
    )

    val STRUCTURED_META_IDS = setOf(
        "video_title",
        "title",
        "owner_text",
        "channel_name",
        "channel_header",
        "channel_title",
        "playlist_title",
        "playlist_header",
        "toolbar_title",
        "collapsing_toolbar"
    )

    val WATCH_CONTAINER_IDS = setOf(
        "watch_panel",
        "watch_list",
        "next_gen_watch_layout"
    )

    val WATCH_STOP_CONTAINER_IDS = setOf(
        "related_chip_cloud_container",
        "related_chip_cloud",
        "watch_next_recycler_view",
        "related_videos"
    )

    val CHANNEL_HEADER_CONTAINER_IDS = setOf(
        "collapsing_header_container",
        "channel_header",
        "playlist_header",
        "toolbar"
    )

    // Watch pages always attach placeholder containers like engagement_panel_wrapper and comments_entry_point_header;
    // block only when an active comment composer/sheet is open.
    private val COMMENTS_VIEW_IDS = setOf(
        "comment_composer",
        "comments_section",
        "engagement_panel_comments",
        "comments_panel"
    )

    private val CHANNEL_PLAYLIST_IDS = setOf(
        "channel_header",
        "playlist_header",
        "playlist_list",
        "collapsing_header_container",
        "browse_fragment_layout_coordinator_layout",
        "tabs_bar_view"
    )

    private val MINI_PLAYER_IDS = setOf(
        "floaty_bar_controls_view",
        "modern_miniplayer_close"
    )

    fun classifyYouTubeScreen(ids: Set<String>): YouTubeScreenState {
        val simpleIds = ids.map { it.substringAfterLast('/') }.toSet()
        val fullWatchOpen = simpleIds.any { it in WATCH_CONTAINER_IDS }
        val isMiniPlayerOnly = !fullWatchOpen && simpleIds.any { it in MINI_PLAYER_IDS }
        return when {
            shortVideo(YOUTUBE_PKG, ids) -> YouTubeScreenState.SHORTS
            simpleIds.any { it in COMMENTS_VIEW_IDS } -> YouTubeScreenState.COMMENTS
            simpleIds.any { it in SEARCH_VIEW_IDS } -> YouTubeScreenState.SEARCH
            !isMiniPlayerOnly && simpleIds.any { it in PLAYER_VIEW_IDS } -> YouTubeScreenState.WATCH_VIDEO
            simpleIds.any { it in CHANNEL_PLAYLIST_IDS } -> YouTubeScreenState.CHANNEL_OR_PLAYLIST
            simpleIds.any { it in HOME_FEED_TAB_IDS } -> YouTubeScreenState.HOME_FEED
            else -> YouTubeScreenState.UNKNOWN
        }
    }

    private fun tokenMatches(needle: String, haystack: String): Boolean {
        val clean = needle.trim().lowercase()
        if (clean.length < 3) return false
        val pattern = Regex("(?<![\\p{L}\\p{N}_])" + Regex.escape(clean) + "(?![\\p{L}\\p{N}_])")
        if (pattern.containsMatchIn(haystack)) return true
        val condensedNeedle = clean.filter { it.isLetterOrDigit() }
        if (condensedNeedle.length >= 6) {
            val condensedHaystack = haystack.filter { it.isLetterOrDigit() }
            if (condensedHaystack.contains(condensedNeedle)) return true
        }
        return false
    }

    fun evaluateYouTubeScreen(
        ids: Set<String>,
        screenText: String,
        approvedItems: List<YouTubeStudyItem>,
        blockHomeAndRecs: Boolean,
        blockComments: Boolean
    ): String? {
        val simpleIds = ids.map { it.substringAfterLast('/') }.toSet()
        val state = classifyYouTubeScreen(ids)
        val normalizedScreen = screenText.lowercase()

        if (state == YouTubeScreenState.COMMENTS && blockComments) {
            return "youtube_comments_blocked"
        }

        if (approvedItems.isEmpty() && state != YouTubeScreenState.UNKNOWN) {
            return "youtube_no_approved_items"
        }

        if (state == YouTubeScreenState.WATCH_VIDEO || state == YouTubeScreenState.CHANNEL_OR_PLAYLIST) {
            if (normalizedScreen.isNotBlank()) {
                val matchesApproved = approvedItems.any { item ->
                    val rawVal = item.value.lowercase()
                    val cleanHandle = rawVal.removePrefix("@").removePrefix("channel/").removePrefix("c/").removePrefix("user/")
                    tokenMatches(rawVal, normalizedScreen) ||
                        tokenMatches(cleanHandle, normalizedScreen) ||
                        tokenMatches(item.label, normalizedScreen)
                }
                if (matchesApproved) {
                    return null
                }
            }
            return "youtube_unapproved_video"
        }

        if (blockHomeAndRecs &&
            (state == YouTubeScreenState.HOME_FEED ||
                state == YouTubeScreenState.SEARCH ||
                simpleIds.any { it in HOME_FEED_TAB_IDS })
        ) {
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
        lower.contains("torproject") ||
        lower.contains("transsion.phoenix") ||
        lower.contains("phoenix") ||
        lower.contains("mark.via") ||
        lower.contains("cromite") ||
        lower.contains("ume.") ||
        lower.contains("globalbrowser")
}

val BROWSER_URL_VIEW_IDS = setOf(
    "url_bar",
    "mozac_browser_toolbar_url_view",
    "url_field",
    "location_bar_edit_text",
    "url_bar_text",
    "url_bar_title",
    "addressbarEdit",
    "search_src_text"
)

val BROWSER_NTP_VIEW_IDS = setOf(
    "search_box_text",
    "mv_tiles_layout",
    "new_tab_page_layout",
    "ntp_content"
)

private val BENIGN_START_TITLES = setOf(
    "new tab",
    "home",
    "start page"
)

fun isBenignBrowserStartScreen(
    pageTitle: String,
    detectedViewIds: Set<String>
): Boolean {
    val cleanTitle = pageTitle.trim().lowercase()
    val hasNtpId = detectedViewIds.any { it.substringAfterLast('/') in BROWSER_NTP_VIEW_IDS }
    val titleBenign = cleanTitle.isEmpty() ||
        cleanTitle in BENIGN_START_TITLES ||
        cleanTitle.startsWith("search or type")
    return when {
        cleanTitle in BENIGN_START_TITLES || cleanTitle.startsWith("search or type") -> true
        hasNtpId && titleBenign -> true
        else -> false
    }
}

fun supportedBrowserNames(): List<String> = SUPPORTED_BROWSERS.values.distinct()

/**
 * Pure domain/host evaluator for Browser Study Allowlist, Blocklist, and Safe Browsing.
 * Performs no HTTPS MITM inspection and stores no browsing history.
 * Fails closed under allowlistMode when no host is detected unless a confirmed start screen is active.
 */
fun evaluateBrowserAccess(
    pkg: String,
    host: String?,
    pageTitle: String = "",
    allowlistMode: Boolean,
    customDomains: Set<String>,
    enabledCategories: Set<DomainCategory>,
    kidsRestricted: Boolean,
    detectedViewIds: Set<String> = emptySet()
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
    } else if (allowlistMode && !isBenignBrowserStartScreen(pageTitle, detectedViewIds)) {
        return BlockAction.BLOCK_BROWSER_DOMAIN
    }

    if ((DomainCategory.ADULT_UNSAFE in enabledCategories || kidsRestricted) && pageTitle.isNotBlank()) {
        val lowerTitle = pageTitle.lowercase()
        if (UNSAFE_TITLE_KEYWORDS.any { it in lowerTitle }) {
            return BlockAction.BLOCK_BROWSER_UNSAFE
        }
    }

    return null
}
