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

enum class YouTubeIdentityConfidence {
    VERIFIED_HANDLE_OR_CHANNEL_ID,
    STRUCTURED_VIDEO_WITH_TITLE_HINT,
    UNVERIFIED_ID_ONLY,
    UNVERIFIED_DISPLAY_NAME
}

data class YouTubeStudyItem(
    val id: Long = 0L,
    val kind: YouTubeRuleKind,
    val value: String,
    val label: String
)

fun isSpecificVideoTitleHint(label: String, targetId: String = ""): Boolean {
    val clean = label.trim()
    if (clean.isEmpty()) return false
    if (targetId.isNotBlank() && (
            clean.equals("Video $targetId", ignoreCase = true) ||
                clean.equals("Playlist $targetId", ignoreCase = true) ||
                clean.equals(targetId, ignoreCase = true)
            )
    ) {
        return false
    }
    val alnum = clean.filter { it.isLetterOrDigit() }
    val words = clean.split(Regex("\\s+")).filter { it.length >= 2 }
    return words.size >= 2 && alnum.length >= 6 || alnum.length >= 8
}

fun classifyYouTubeItemIdentity(item: YouTubeStudyItem): YouTubeIdentityConfidence = when (item.kind) {
    YouTubeRuleKind.CHANNEL -> {
        val v = item.value.trim().lowercase()
        if (v.startsWith("@") || v.startsWith("channel/") || v.startsWith("c/") || v.startsWith("user/")) {
            YouTubeIdentityConfidence.VERIFIED_HANDLE_OR_CHANNEL_ID
        } else {
            YouTubeIdentityConfidence.UNVERIFIED_DISPLAY_NAME
        }
    }
    YouTubeRuleKind.VIDEO,
    YouTubeRuleKind.PLAYLIST -> {
        if (isSpecificVideoTitleHint(item.label, item.value)) {
            YouTubeIdentityConfidence.STRUCTURED_VIDEO_WITH_TITLE_HINT
        } else {
            YouTubeIdentityConfidence.UNVERIFIED_ID_ONLY
        }
    }
}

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

    if (trimmed.matches(Regex("@[\\p{L}\\p{N}_.-]{1,100}/?"))) {
        val handle = trimmed.lowercase().trimEnd('/')
        return YouTubeStudyItem(0L, YouTubeRuleKind.CHANNEL, handle, customLabel.ifBlank { trimmed })
    }

    if (trimmed.startsWith("@")) return null

    val uri = runCatching {
        val normalized = when {
            "://" in trimmed -> trimmed
            trimmed.startsWith("youtube.com/", ignoreCase = true) ||
                trimmed.startsWith("www.youtube.com/", ignoreCase = true) ||
                trimmed.startsWith("m.youtube.com/", ignoreCase = true) ||
                trimmed.startsWith("music.youtube.com/", ignoreCase = true) ||
                trimmed.startsWith("youtu.be/", ignoreCase = true) -> "https://$trimmed"
            else -> "https://youtube.com/${trimmed.trimStart('/')}"
        }
        URI(normalized)
    }.getOrNull()

    if (uri != null &&
        (uri.scheme.equals("https", ignoreCase = true) || uri.scheme.equals("http", ignoreCase = true)) &&
        uri.userInfo == null
    ) {
        val host = uri.host?.lowercase().orEmpty()
        val path = uri.path.orEmpty().trim('/')
        val query = uri.rawQuery.orEmpty()
        val queryMap = query.split('&').mapNotNull { part ->
            val idx = part.indexOf('=')
            if (idx > 0) part.substring(0, idx) to part.substring(idx + 1) else null
        }.toMap()

        if (host == "youtu.be" && path.isNotBlank()) {
            val videoId = path.substringBefore('/')
            if (!videoId.matches(Regex("[A-Za-z0-9_-]{11}"))) return null
            return YouTubeStudyItem(0L, YouTubeRuleKind.VIDEO, videoId, customLabel.ifBlank { "Video $videoId" })
        }

        if ((host == "youtube.com" || host.endsWith(".youtube.com"))) {
            val listId = queryMap["list"]
            if (path == "playlist" && !listId.isNullOrBlank() && listId.matches(Regex("[A-Za-z0-9_-]{2,120}"))) {
                return YouTubeStudyItem(0L, YouTubeRuleKind.PLAYLIST, listId, customLabel.ifBlank { "Playlist $listId" })
            }
            val videoId = queryMap["v"]
            if (path == "watch" && !videoId.isNullOrBlank() && videoId.matches(Regex("[A-Za-z0-9_-]{11}"))) {
                return YouTubeStudyItem(0L, YouTubeRuleKind.VIDEO, videoId, customLabel.ifBlank { "Video $videoId" })
            }
            if (path.startsWith("live/")) {
                val liveId = path.removePrefix("live/").substringBefore('/')
                if (!liveId.matches(Regex("[A-Za-z0-9_-]{11}"))) return null
                return YouTubeStudyItem(0L, YouTubeRuleKind.VIDEO, liveId, customLabel.ifBlank { "Video $liveId" })
            }
            if (path.startsWith("@")) {
                val handle = "@" + path.removePrefix("@").substringBefore('/').lowercase()
                if (!handle.matches(Regex("@[\\p{L}\\p{N}_.-]{1,100}"))) return null
                return YouTubeStudyItem(0L, YouTubeRuleKind.CHANNEL, handle, customLabel.ifBlank { handle })
            }
            if (path.startsWith("channel/") || path.startsWith("c/") || path.startsWith("user/")) {
                val parts = path.split('/')
                val identifier = parts.getOrNull(1)?.takeIf { it.matches(Regex("[A-Za-z0-9_.-]{2,120}")) } ?: return null
                val target = "${parts[0]}/$identifier"
                return YouTubeStudyItem(0L, YouTubeRuleKind.CHANNEL, target, customLabel.ifBlank { target })
            }
        }
    }

    if (trimmed.startsWith("@") || trimmed.contains("://") || trimmed.contains('/') || trimmed.contains('?') || trimmed.contains('#')) return null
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
        "rich_grid_recycler",
        "yt_nav_home_selected",
        "yt_nav_subscriptions_selected",
        "yt_nav_explore_selected"
    )

    val FAST_ANCHOR_IDS = listOf(
        "pivot_bar",
        "home_tab",
        "explore_tab",
        "subscriptions_tab",
        "feed_filter_bar",
        "rich_grid_recycler",
        "watch_panel",
        "watch_list",
        "next_gen_watch_layout",
        "reel_recycler",
        "reel_watch_fragment_root",
        "shorts_player_view_pager",
        "search_edit_text",
        "search_results_list",
        "collapsing_header_container",
        "channel_header",
        "playlist_header",
        "tabs_bar_view",
        "comments_section",
        "engagement_panel_comments"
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
        "comments_panel",
        "yt_comments_sheet_open"
    )

    private val CHANNEL_PLAYLIST_IDS = setOf(
        "channel_header",
        "playlist_header",
        "playlist_list",
        "collapsing_header_container",
        "browse_fragment_layout_coordinator_layout",
        "tabs_bar_view",
        "tabs_bar_text_tab_view"
    )

    private val CHANNEL_HANDLE_ALIASES = mapOf(
        "iit" to setOf("nptelhrd", "nptel")
    )

    private val MINI_PLAYER_IDS = setOf(
        "floaty_bar_controls_view",
        "modern_miniplayer_close"
    )

    fun classifyYouTubeScreen(ids: Set<String>): YouTubeScreenState {
        val simpleIds = ids.map { it.substringAfterLast('/') }.toSet()
        val fullWatchOpen = simpleIds.any { it in WATCH_CONTAINER_IDS }
        val isMiniPlayerOnly = !fullWatchOpen && simpleIds.any { it in MINI_PLAYER_IDS }
        val explicitFeedSelected = simpleIds.any {
            it == "yt_nav_home_selected" ||
                it == "yt_nav_subscriptions_selected" ||
                it == "yt_nav_explore_selected"
        }
        val hasChannelHeader = simpleIds.any { it in CHANNEL_PLAYLIST_IDS } && !explicitFeedSelected
        return when {
            shortVideo(YOUTUBE_PKG, ids) -> YouTubeScreenState.SHORTS
            simpleIds.any { it in COMMENTS_VIEW_IDS } -> YouTubeScreenState.COMMENTS
            explicitFeedSelected -> YouTubeScreenState.HOME_FEED
            // Preserve approved Channel/Playlist browsing when YouTube shows bottom pivot_bar + miniplayer.
            !fullWatchOpen && hasChannelHeader -> YouTubeScreenState.CHANNEL_OR_PLAYLIST
            // An inline autoplay preview on the Home/Search feed must never masquerade as full Watch playback.
            !fullWatchOpen && simpleIds.any { it in HOME_FEED_TAB_IDS } -> YouTubeScreenState.HOME_FEED
            !fullWatchOpen && simpleIds.any { it in SEARCH_VIEW_IDS } -> YouTubeScreenState.SEARCH
            !isMiniPlayerOnly && simpleIds.any { it in PLAYER_VIEW_IDS } -> YouTubeScreenState.WATCH_VIDEO
            simpleIds.any { it in CHANNEL_PLAYLIST_IDS } -> YouTubeScreenState.CHANNEL_OR_PLAYLIST
            simpleIds.any { it in SEARCH_VIEW_IDS } -> YouTubeScreenState.SEARCH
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
    ): String? = evaluateYouTubeScreenStructured(
        ids = ids,
        rawScreenText = screenText,
        channelMetaText = screenText,
        titleMetaText = screenText,
        approvedItems = approvedItems,
        blockHomeAndRecs = blockHomeAndRecs,
        blockComments = blockComments
    )

    fun evaluateYouTubeScreenStructured(
        ids: Set<String>,
        rawScreenText: String,
        channelMetaText: String,
        titleMetaText: String,
        approvedItems: List<YouTubeStudyItem>,
        blockHomeAndRecs: Boolean,
        blockComments: Boolean
    ): String? {
        val simpleIds = ids.map { it.substringAfterLast('/') }.toSet()
        val state = classifyYouTubeScreen(ids)
        val hasSplitMeta = channelMetaText.isNotBlank() || titleMetaText.isNotBlank()
        val normChannel = channelMetaText.lowercase()
        val normTitle = titleMetaText.lowercase()
        val normCombined = rawScreenText.lowercase()

        if (state == YouTubeScreenState.SHORTS) return "shorts_blocked"
        if (state == YouTubeScreenState.COMMENTS && blockComments) {
            return "youtube_comments_blocked"
        }

        if (approvedItems.isEmpty()) {
            return "youtube_no_approved_items"
        }

        if (state == YouTubeScreenState.WATCH_VIDEO || state == YouTubeScreenState.CHANNEL_OR_PLAYLIST || state == YouTubeScreenState.COMMENTS) {
            if (normCombined.isNotBlank() || hasSplitMeta) {
                val matchesApproved = approvedItems.any { item ->
                    val rawVal = item.value.lowercase()
                    when (item.kind) {
                        YouTubeRuleKind.CHANNEL -> {
                            val cleanHandle = rawVal.removePrefix("@")
                                .removePrefix("channel/")
                                .removePrefix("c/")
                                .removePrefix("user/")
                            val aliasHandles = CHANNEL_HANDLE_ALIASES[cleanHandle].orEmpty()
                            // Handle/ID can match anywhere in structured header; display names & labels ONLY against channel fields
                            val handleHit = (rawVal.startsWith("@") || rawVal.startsWith("channel/")) &&
                                tokenMatches(rawVal, normChannel)
                            val channelOwnerHit = tokenMatches(cleanHandle, normChannel) ||
                                aliasHandles.any { tokenMatches(it, normChannel) } ||
                                (item.label.trim().length >= 3 && tokenMatches(item.label, normChannel))
                            handleHit || channelOwnerHit
                        }
                        YouTubeRuleKind.VIDEO,
                        YouTubeRuleKind.PLAYLIST -> {
                            // Never approve a creator's entire channel when only a single video/playlist was saved.
                            val correctSurface = if (item.kind == YouTubeRuleKind.VIDEO) {
                                state == YouTubeScreenState.WATCH_VIDEO || state == YouTubeScreenState.COMMENTS
                            } else state == YouTubeScreenState.CHANNEL_OR_PLAYLIST && simpleIds.any { it == "playlist_header" || it == "playlist_list" }
                            val explicitIdHit = correctSurface && tokenMatches(rawVal, normTitle)
                            val titleHintHit = correctSurface && isSpecificVideoTitleHint(item.label, item.value) &&
                                tokenMatches(item.label, normTitle)
                            explicitIdHit || titleHintHit
                        }
                    }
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
        return "youtube_unapproved_video"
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
        lower.contains("firefox") ||
        lower.contains("fenix") ||
        lower.contains("mozilla.focus") ||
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
    "mozac_browser_toolbar_edit_url_view",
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

private val GENERIC_BROWSER_WINDOW_TITLES = setOf(
    "chrome",
    "google chrome",
    "brave",
    "firefox",
    "microsoft edge",
    "edge",
    "opera",
    "samsung internet",
    "vivaldi"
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
        hasNtpId && (titleBenign || cleanTitle in GENERIC_BROWSER_WINDOW_TITLES) -> true
        else -> false
    }
}

private fun hasUnsafeTitleKeyword(
    pageTitle: String,
    enabledCategories: Set<DomainCategory>,
    kidsRestricted: Boolean
): Boolean {
    if (pageTitle.isBlank()) return false
    if (DomainCategory.ADULT_UNSAFE !in enabledCategories && !kidsRestricted) return false
    val lowerTitle = pageTitle.lowercase()
    return UNSAFE_TITLE_KEYWORDS.any { it in lowerTitle }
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

    if (hasUnsafeTitleKeyword(pageTitle, enabledCategories, kidsRestricted)) {
        return BlockAction.BLOCK_BROWSER_UNSAFE
    }

    return null
}

enum class BrowserSurfaceState {
    MAIN_URL_VISIBLE,
    OWNED_POPUP_OVER_MAIN,
    ADDRESS_ENTRY,
    NEW_TAB,
    TAB_SWITCHER,
    REDIRECT_OR_NAV_CHANGE,
    HIDDEN_TOOLBAR_CACHED,
    UNVERIFIED_CONTENT,
    EXTERNAL_APP
}

data class BrowserWindowSnapshot(
    val pkg: String,
    val isFocused: Boolean = false,
    val viewIds: Set<String> = emptySet(),
    val visibleHost: String? = null,
    val urlBarFocused: Boolean = false,
    val rawUrlText: String = "",
    val pageTitle: String = ""
)

enum class ShortVideoUrlKind {
    NONE,
    YOUTUBE_SHORTS,
    META_REELS
}

fun classifyShortVideoBrowserUrl(rawUrl: String): ShortVideoUrlKind {
    val clean = rawUrl.trim()
    if (clean.isBlank()) return ShortVideoUrlKind.NONE
    val host = extractBrowserHost(clean) ?: return ShortVideoUrlKind.NONE
    val lower = clean.lowercase()
    val hostPos = lower.indexOf(host)
    val afterHost = if (hostPos >= 0) lower.substring(hostPos + host.length) else lower
    val path = afterHost.substringBefore('#').substringBefore('?')
    if (host == "youtube.com" || host == "m.youtube.com" || host == "www.youtube.com" || host == "youtu.be") {
        if (path == "/shorts" || path.startsWith("/shorts/")) return ShortVideoUrlKind.YOUTUBE_SHORTS
    }
    if (host == "instagram.com" || host == "www.instagram.com" || host == "m.instagram.com" ||
        host == "facebook.com" || host == "www.facebook.com" || host == "m.facebook.com"
    ) {
        if (path == "/reel" || path.startsWith("/reel/") || path == "/reels" || path.startsWith("/reels/")) {
            return ShortVideoUrlKind.META_REELS
        }
    }
    return ShortVideoUrlKind.NONE
}

data class BrowserObservationResult(
    val resolvedHost: String?,
    val surfaceState: BrowserSurfaceState,
    val effectiveTitle: String,
    val mergedViewIds: Set<String>,
    val addressEntryPending: Boolean = false,
    val shortVideoUrlKind: ShortVideoUrlKind = ShortVideoUrlKind.NONE
)

data class BrowserAccessEvaluation(
    val action: BlockAction?,
    val reasonCode: String
)

private val BROWSER_POPUP_HINT_IDS = setOf(
    "education_title",
    "education_body",
    "education_illustration",
    "positive_button",
    "negative_button",
    "button_bar",
    "alertTitle",
    "snackbar_text"
)

private val BROWSER_TAB_SWITCHER_VIEW_IDS = setOf(
    "tab_grid",
    "tab_list_recycler_view",
    "tab_switcher_toolbar",
    "tab_switcher_view_holder",
    "incognito_toggle_tabs"
)

/**
 * Bounded, navigation-aware tracker that distinguishes main browser windows, browser-owned popups
 * (such as Chrome toolbar education dialogs), active omnibox editing, New Tab pages, redirects,
 * tab switcher grids, scroll-hidden toolbars, and genuinely unverified pages without trusting any
 * previously seen domain indefinitely.
 */
class BrowserSessionTracker(
    private val hiddenToolbarCacheTtlMs: Long = DEFAULT_HIDDEN_TOOLBAR_TTL_MS,
    private val addressEntryGraceMs: Long = DEFAULT_ADDRESS_ENTRY_GRACE_MS
) {
    private var lastBrowserPkg: String = ""
    private var cachedHost: String? = null
    private var cachedAtElapsedMs: Long = 0L
    private var cachedShortUrlKind: ShortVideoUrlKind = ShortVideoUrlKind.NONE
    private var lastTitle: String = ""
    private var addressEntryStartedAtMs: Long = 0L

    fun onNonBrowserPackage() {
        lastBrowserPkg = ""
        cachedHost = null
        cachedAtElapsedMs = 0L
        cachedShortUrlKind = ShortVideoUrlKind.NONE
        lastTitle = ""
        addressEntryStartedAtMs = 0L
    }

    fun evaluate(
        pkg: String,
        samePkgWindows: List<BrowserWindowSnapshot>,
        nowElapsedMs: Long
    ): BrowserObservationResult {
        if (!isSupportedBrowser(pkg) && !isLikelyBrowserPackage(pkg)) {
            onNonBrowserPackage()
            return BrowserObservationResult(
                resolvedHost = null,
                surfaceState = BrowserSurfaceState.EXTERNAL_APP,
                effectiveTitle = "",
                mergedViewIds = emptySet()
            )
        }
        if (lastBrowserPkg.isNotEmpty() && lastBrowserPkg != pkg) {
            onNonBrowserPackage()
        }
        lastBrowserPkg = pkg

        val mergedIds = LinkedHashSet<String>()
        for (win in samePkgWindows) {
            mergedIds.addAll(win.viewIds)
        }
        val simpleIds = mergedIds.map { it.substringAfterLast('/') }.toSet()

        val urlWindow = samePkgWindows.firstOrNull { it.visibleHost != null }
            ?: samePkgWindows.firstOrNull { it.urlBarFocused }
        val focusedWin = samePkgWindows.firstOrNull { it.isFocused } ?: samePkgWindows.firstOrNull()
        val hasOwnedPopup = samePkgWindows.size > 1 && focusedWin != null &&
            focusedWin.visibleHost == null &&
            (focusedWin.viewIds.any { it.substringAfterLast('/') in BROWSER_POPUP_HINT_IDS } || urlWindow != null)

        val effectiveTitle = samePkgWindows
            .firstOrNull { it.visibleHost != null && it.pageTitle.isNotBlank() }?.pageTitle
            ?: samePkgWindows.firstOrNull {
                it.viewIds.any { vid -> vid.substringAfterLast('/') in BROWSER_NTP_VIEW_IDS } && it.pageTitle.isNotBlank()
            }?.pageTitle
            ?: samePkgWindows.firstOrNull {
                val winSimple = it.viewIds.map { vid -> vid.substringAfterLast('/') }
                winSimple.none { sid -> sid in BROWSER_POPUP_HINT_IDS } && it.pageTitle.isNotBlank()
            }?.pageTitle
            ?: samePkgWindows.firstOrNull { it.pageTitle.isNotBlank() }?.pageTitle.orEmpty()

        val urlBarFocused = samePkgWindows.any { it.urlBarFocused }
        val inTabSwitcher = simpleIds.any { it in BROWSER_TAB_SWITCHER_VIEW_IDS }
        val isNewTab = isBenignBrowserStartScreen(effectiveTitle, mergedIds)

        if (inTabSwitcher) {
            cachedHost = null
            cachedAtElapsedMs = 0L
            cachedShortUrlKind = ShortVideoUrlKind.NONE
            addressEntryStartedAtMs = 0L
            if (effectiveTitle.isNotBlank()) lastTitle = effectiveTitle
            return BrowserObservationResult(
                resolvedHost = null,
                surfaceState = BrowserSurfaceState.TAB_SWITCHER,
                effectiveTitle = effectiveTitle,
                mergedViewIds = mergedIds
            )
        }

        if (urlBarFocused) {
            cachedHost = null
            cachedAtElapsedMs = 0L
            cachedShortUrlKind = ShortVideoUrlKind.NONE
            if (addressEntryStartedAtMs == 0L) {
                addressEntryStartedAtMs = nowElapsedMs
            }
            val typedHost = urlWindow?.visibleHost
            val withinGrace = (nowElapsedMs - addressEntryStartedAtMs) <= addressEntryGraceMs
            if (typedHost != null) {
                if (effectiveTitle.isNotBlank()) lastTitle = effectiveTitle
                return BrowserObservationResult(
                    resolvedHost = typedHost,
                    surfaceState = BrowserSurfaceState.ADDRESS_ENTRY,
                    effectiveTitle = effectiveTitle,
                    mergedViewIds = mergedIds,
                    addressEntryPending = false
                )
            }
            return BrowserObservationResult(
                resolvedHost = null,
                surfaceState = if (withinGrace) BrowserSurfaceState.ADDRESS_ENTRY else BrowserSurfaceState.UNVERIFIED_CONTENT,
                effectiveTitle = effectiveTitle,
                mergedViewIds = mergedIds,
                addressEntryPending = withinGrace
            )
        }

        addressEntryStartedAtMs = 0L

        val directHost = urlWindow?.visibleHost
        if (directHost != null) {
            val shortKind = classifyShortVideoBrowserUrl(urlWindow?.rawUrlText.orEmpty())
            cachedHost = directHost
            cachedAtElapsedMs = nowElapsedMs
            cachedShortUrlKind = shortKind
            if (effectiveTitle.isNotBlank()) lastTitle = effectiveTitle
            return BrowserObservationResult(
                resolvedHost = directHost,
                surfaceState = if (hasOwnedPopup) {
                    BrowserSurfaceState.OWNED_POPUP_OVER_MAIN
                } else {
                    BrowserSurfaceState.MAIN_URL_VISIBLE
                },
                effectiveTitle = effectiveTitle,
                mergedViewIds = mergedIds,
                shortVideoUrlKind = shortKind
            )
        }

        if (isNewTab) {
            cachedHost = null
            cachedAtElapsedMs = 0L
            cachedShortUrlKind = ShortVideoUrlKind.NONE
            if (effectiveTitle.isNotBlank()) lastTitle = effectiveTitle
            return BrowserObservationResult(
                resolvedHost = null,
                surfaceState = BrowserSurfaceState.NEW_TAB,
                effectiveTitle = effectiveTitle,
                mergedViewIds = mergedIds
            )
        }

        val titleChanged = effectiveTitle.isNotBlank() &&
            lastTitle.isNotBlank() &&
            !effectiveTitle.equals(lastTitle, ignoreCase = true)
        if (titleChanged) {
            cachedHost = null
            cachedAtElapsedMs = 0L
            cachedShortUrlKind = ShortVideoUrlKind.NONE
            lastTitle = effectiveTitle
            return BrowserObservationResult(
                resolvedHost = null,
                surfaceState = BrowserSurfaceState.REDIRECT_OR_NAV_CHANGE,
                effectiveTitle = effectiveTitle,
                mergedViewIds = mergedIds
            )
        }

        val withinScrollTtl = cachedHost != null &&
            nowElapsedMs >= cachedAtElapsedMs &&
            (nowElapsedMs - cachedAtElapsedMs) <= hiddenToolbarCacheTtlMs
        if (withinScrollTtl) {
            return BrowserObservationResult(
                resolvedHost = cachedHost,
                surfaceState = BrowserSurfaceState.HIDDEN_TOOLBAR_CACHED,
                effectiveTitle = effectiveTitle,
                mergedViewIds = mergedIds,
                shortVideoUrlKind = cachedShortUrlKind
            )
        }

        cachedHost = null
        cachedAtElapsedMs = 0L
        cachedShortUrlKind = ShortVideoUrlKind.NONE
        return BrowserObservationResult(
            resolvedHost = null,
            surfaceState = BrowserSurfaceState.UNVERIFIED_CONTENT,
            effectiveTitle = effectiveTitle,
            mergedViewIds = mergedIds
        )
    }

    companion object {
        const val DEFAULT_HIDDEN_TOOLBAR_TTL_MS = 10_000L
        const val DEFAULT_ADDRESS_ENTRY_GRACE_MS = 15_000L
    }
}

fun evaluateBrowserObservation(
    pkg: String,
    observation: BrowserObservationResult?,
    fallbackHost: String?,
    pageTitle: String = "",
    allowlistMode: Boolean,
    customDomains: Set<String>,
    enabledCategories: Set<DomainCategory>,
    kidsRestricted: Boolean,
    detectedViewIds: Set<String> = emptySet()
): BrowserAccessEvaluation {
    val host = observation?.resolvedHost ?: fallbackHost
    val title = observation?.effectiveTitle?.ifBlank { pageTitle } ?: pageTitle
    val viewIds = observation?.mergedViewIds?.ifEmpty { detectedViewIds } ?: detectedViewIds

    if (hasUnsafeTitleKeyword(title, enabledCategories, kidsRestricted)) {
        val unsafeReason = if (kidsRestricted) "kids_safe_browsing" else "safe_browsing_blocked"
        return BrowserAccessEvaluation(BlockAction.BLOCK_BROWSER_UNSAFE, unsafeReason)
    }

    if (allowlistMode && host == null && observation?.addressEntryPending == true) {
        return BrowserAccessEvaluation(null, "address_entry")
    }

    val action = evaluateBrowserAccess(
        pkg = pkg,
        host = host,
        pageTitle = title,
        allowlistMode = allowlistMode,
        customDomains = customDomains,
        enabledCategories = enabledCategories,
        kidsRestricted = kidsRestricted,
        detectedViewIds = viewIds
    ) ?: return BrowserAccessEvaluation(null, "allowed")

    val reasonCode = when (action) {
        BlockAction.BLOCK_BROWSER_UNSAFE -> if (kidsRestricted) "kids_safe_browsing" else "safe_browsing_blocked"
        BlockAction.BLOCK_BROWSER_UNSUPPORTED -> "unsupported_browser"
        BlockAction.BLOCK_BROWSER_DOMAIN -> {
            if (allowlistMode && host.isNullOrBlank()) "website_unverified" else "website_blocked"
        }
        else -> "website_blocked"
    }
    return BrowserAccessEvaluation(action, reasonCode)
}
