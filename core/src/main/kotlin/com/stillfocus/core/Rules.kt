package com.stillfocus.core

import java.net.URI
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime

const val MINUTE_MS = 60_000L

data class FocusClock(
    val startWall: Long,
    val startElapsed: Long,
    val durationMs: Long,
    val bootCount: Int
) {
    fun elapsed(nowWall: Long, nowElapsed: Long, currentBoot: Int): Long {
        val raw = if (bootCount >= 0 && bootCount == currentBoot && nowElapsed >= startElapsed) {
            nowElapsed - startElapsed
        } else {
            (nowWall - startWall).coerceAtLeast(0L)
        }
        return raw.coerceIn(0L, durationMs)
    }

    fun remaining(nowWall: Long, nowElapsed: Long, currentBoot: Int): Long =
        (durationMs - elapsed(nowWall, nowElapsed, currentBoot)).coerceIn(0L, durationMs)
}

data class Schedule(val startMinute: Int, val endMinute: Int, val days: Set<DayOfWeek>) {
    fun active(at: LocalDateTime): Boolean {
        val minute = at.hour * 60 + at.minute
        if (startMinute == endMinute) return false
        return if (startMinute < endMinute) {
            at.dayOfWeek in days && minute in startMinute until endMinute
        } else {
            (minute >= startMinute && at.dayOfWeek in days) ||
                (minute < endMinute && at.minusDays(1).dayOfWeek in days)
        }
    }
}

private val CORE_PROTECTED_PACKAGES = setOf(
    "android",
    "com.android.systemui",
    "com.android.settings"
)

fun safePackage(pkg: String, own: String, protected: Set<String>): Boolean =
    pkg.isNotBlank() && pkg != own && pkg !in protected && pkg !in CORE_PROTECTED_PACKAGES

fun blockReason(
    pkg: String,
    own: String,
    protected: Set<String>,
    selected: Set<String>,
    active: Boolean,
    limitReached: Boolean,
    allowlistMode: Boolean = false
): String? {
    if (!safePackage(pkg, own, protected)) return null
    if (limitReached) return "Daily limit reached"
    if (!active) return null
    val shouldBlock = if (allowlistMode) pkg !in selected else pkg in selected
    return if (shouldBlock) "Focus boundary active" else null
}

fun shouldTriggerMindfulPause(
    pkg: String,
    own: String,
    protected: Set<String>,
    pausePackages: Set<String>,
    enforcementActive: Boolean,
    limitReached: Boolean,
    nowElapsedMs: Long,
    pausePassUntilMs: Long
): Boolean {
    if (!safePackage(pkg, own, protected)) return false
    if (enforcementActive || limitReached) return false
    if (pkg !in pausePackages) return false
    return nowElapsedMs >= pausePassUntilMs
}

fun hostMatches(host: String, rule: String): Boolean {
    val h = host.trim().trimEnd('.').lowercase()
    val r = rule.trim().trimEnd('.').lowercase()
    return r.isNotBlank() && h.isNotBlank() && (h == r || h.endsWith(".$r"))
}

private val DOMAIN_CANDIDATE_REGEX = Regex("^[a-z0-9.-]+\\.[a-z]{2,}(:[0-9]{1,5})?(/.*)?$")
private val DOMAIN_RULE_REGEX = Regex("^[a-z0-9]([a-z0-9-]*[a-z0-9])?(\\.[a-z0-9]([a-z0-9-]*[a-z0-9])?)+$")

fun normalizeDomainRule(raw: String): String? {
    val cleaned = raw.trim().lowercase()
        .removePrefix("https://")
        .removePrefix("http://")
        .substringBefore('/')
        .substringBefore('?')
        .substringBefore('#')
        .substringBefore(':')
        .trimEnd('.')
        .removePrefix("www.")
    return cleaned.takeIf { DOMAIN_RULE_REGEX.matches(it) }
}

/**
 * Safely extracts a web host from a browser address bar without falsely matching search queries
 * or internal browser pages (about:, chrome:, etc.).
 */
fun extractBrowserHost(rawText: String): String? {
    val trimmed = rawText.trim()
    if (trimmed.isEmpty()) return null
    val lower = trimmed.lowercase()
    if (lower.startsWith("about:") || lower.startsWith("chrome://") ||
        lower.startsWith("edge://") || lower.startsWith("moz-extension://") ||
        lower.startsWith("file://") || lower.startsWith("data:") ||
        lower.startsWith("javascript:")
    ) {
        return null
    }
    val withScheme = when {
        "://" in trimmed -> {
            val schemeEnd = trimmed.indexOf("://")
            val authorityStart = schemeEnd + 3
            val pathStart = trimmed.indexOfAny(charArrayOf('/', '?', '#'), startIndex = authorityStart)
            val authority = if (pathStart == -1) trimmed.substring(authorityStart) else trimmed.substring(authorityStart, pathStart)
            if (trimmed.substring(0, schemeEnd).any { it.isWhitespace() } || authority.any { it.isWhitespace() }) {
                return null
            }
            if (pathStart == -1) {
                trimmed
            } else {
                val tail = trimmed.substring(pathStart).replace(" ", "%20")
                if (tail.any { it.isWhitespace() }) return null
                trimmed.substring(0, pathStart) + tail
            }
        }
        trimmed.any { it.isWhitespace() } -> return null
        DOMAIN_CANDIDATE_REGEX.matches(lower) -> "https://$trimmed"
        else -> return null
    }
    val parsed = runCatching { URI(withScheme) }.getOrNull() ?: return null
    val scheme = parsed.scheme?.lowercase() ?: return null
    if (scheme != "http" && scheme != "https") return null
    return parsed.host?.trimEnd('.')?.lowercase()?.takeIf { it.isNotBlank() }
}

private val YOUTUBE_SHORT_IDS = setOf(
    "reel_watch_player",
    "reel_player_page_container",
    "reel_watch_fragment_root",
    "shorts_player",
    "shorts_player_view_pager",
    "reel_recycler",
    "shorts_video_container"
)

private val INSTAGRAM_REEL_IDS = setOf(
    "clips_viewer_view_pager",
    "clips_viewer_root",
    "clips_video_container",
    "clips_swipe_refresh_container",
    "clips_viewer_media_info",
    "clips_right_action_bar"
)

private val FACEBOOK_REEL_IDS = setOf(
    "reels_viewer",
    "reels_viewer_container",
    "fb_shorts_viewer",
    "reels_feed_container"
)

fun shortVideo(pkg: String, ids: Set<String>): Boolean = when (pkg) {
    "com.google.android.youtube" -> ids.any { it.substringAfterLast('/') in YOUTUBE_SHORT_IDS }
    "com.instagram.android" -> ids.any { it.substringAfterLast('/') in INSTAGRAM_REEL_IDS }
    "com.facebook.katana" -> ids.any { it.substringAfterLast('/') in FACEBOOK_REEL_IDS }
    else -> false
}

/**
 * Counts consecutive focus days. If today has no qualifying focus yet, preserves yesterday's
 * active streak until midnight so users are not penalized at the start of a new day.
 */
fun calculateStreak(activeDays: Set<LocalDate>, today: LocalDate): Int {
    if (activeDays.isEmpty()) return 0
    val anchor = if (today in activeDays) today else today.minusDays(1)
    if (anchor !in activeDays) return 0
    return generateSequence(anchor) { it.minusDays(1) }.takeWhile { it in activeDays }.count()
}

data class GardenSummary(
    val totalMinutes: Long,
    val leaves: Int,
    val level: Int,
    val stageKey: String,
    val nextStageMinutes: Long,
    val progressToNextLeaf: Float
)

fun gardenSummary(totalFocusMs: Long): GardenSummary {
    val totalMinutes = (totalFocusMs / MINUTE_MS).coerceAtLeast(0L)
    val leaves = (totalMinutes / 25L).toInt()
    val progressToNextLeaf = ((totalMinutes % 25L) / 25f).coerceIn(0f, 1f)
    val (level, stageKey, nextThreshold) = when {
        leaves < 2 -> Triple(1, "seed", 50L)
        leaves < 6 -> Triple(2, "sprout", 150L)
        leaves < 15 -> Triple(3, "sapling", 375L)
        leaves < 35 -> Triple(4, "tree", 875L)
        else -> Triple(5, "grove", ((leaves / 10 + 1) * 250L))
    }
    return GardenSummary(
        totalMinutes = totalMinutes,
        leaves = leaves,
        level = level,
        stageKey = stageKey,
        nextStageMinutes = nextThreshold,
        progressToNextLeaf = progressToNextLeaf
    )
}

data class RawUsageEvent(
    val pkg: String,
    val timestamp: Long,
    val isForeground: Boolean,
    val isBackground: Boolean
)

data class UsageAggregate(
    val ms: Long,
    val launches: Int
)

private const val MAX_ORPHAN_USAGE_TAIL_MS = 4L * 3_600_000L

fun aggregateUsageDetails(
    events: List<RawUsageEvent>,
    windowStart: Long,
    windowEnd: Long
): Map<String, UsageAggregate> {
    if (windowEnd <= windowStart || events.isEmpty()) return emptyMap()
    val totals = LinkedHashMap<String, Long>()
    val launches = HashMap<String, Int>()
    val activeSince = HashMap<String, Long>()
    val lastForegroundAt = HashMap<String, Long>()
    for (event in events.sortedBy { it.timestamp }) {
        val pkg = event.pkg
        if (pkg.isBlank()) continue
        val ts = event.timestamp.coerceIn(windowStart, windowEnd)
        if (event.isForeground) {
            // Close any other app left unclosed due to dropped background events on fast task switch
            val orphanedOther = activeSince.keys.filter { it != pkg }
            for (other in orphanedOther) {
                val otherStart = activeSince.remove(other) ?: continue
                val cappedEnd = minOf(ts, otherStart + MAX_ORPHAN_USAGE_TAIL_MS)
                if (cappedEnd > otherStart) {
                    totals[other] = (totals[other] ?: 0L) + (cappedEnd - otherStart)
                }
            }
            val alreadyActive = activeSince.containsKey(pkg)
            val prevFg = lastForegroundAt[pkg]
            val duplicateBurst = alreadyActive && prevFg != null && (event.timestamp - prevFg) in 0L..1500L
            if (event.timestamp in windowStart..windowEnd && !duplicateBurst) {
                launches[pkg] = (launches[pkg] ?: 0) + 1
            }
            lastForegroundAt[pkg] = event.timestamp
            if (!alreadyActive) {
                activeSince[pkg] = ts
            }
        } else if (event.isBackground) {
            val started = activeSince.remove(pkg)
            if (started != null && ts > started) {
                totals[pkg] = (totals[pkg] ?: 0L) + (ts - started)
            }
        }
    }
    for ((pkg, started) in activeSince) {
        val cappedEnd = minOf(windowEnd, started + MAX_ORPHAN_USAGE_TAIL_MS)
        if (cappedEnd > started) {
            totals[pkg] = (totals[pkg] ?: 0L) + (cappedEnd - started)
        }
    }
    val allPkgs = totals.keys + launches.keys
    return allPkgs.associateWith { pkg ->
        UsageAggregate(ms = totals[pkg] ?: 0L, launches = launches[pkg] ?: 0)
    }
}

/**
 * Aggregates foreground duration per package inside [windowStart, windowEnd] from discrete
 * activity lifecycle events, clamping sessions that span the window boundaries.
 */
fun aggregateUsageEvents(
    events: List<RawUsageEvent>,
    windowStart: Long,
    windowEnd: Long
): Map<String, Long> =
    aggregateUsageDetails(events, windowStart, windowEnd)
        .filterValues { it.ms > 0L }
        .mapValues { it.value.ms }
