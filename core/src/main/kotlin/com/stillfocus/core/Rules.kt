package com.stillfocus.core

import java.time.DayOfWeek
import java.time.LocalDateTime

const val MINUTE_MS = 60_000L
data class FocusClock(val startWall: Long, val startElapsed: Long, val durationMs: Long, val bootCount: Int) {
    fun remaining(nowWall: Long, nowElapsed: Long, currentBoot: Int): Long {
        val elapsed = if (bootCount >= 0 && bootCount == currentBoot && nowElapsed >= startElapsed) nowElapsed - startElapsed
                      else (nowWall - startWall).coerceAtLeast(0)
        return (durationMs - elapsed).coerceIn(0, durationMs)
    }
}
data class Schedule(val startMinute: Int, val endMinute: Int, val days: Set<DayOfWeek>) {
    fun active(at: LocalDateTime): Boolean {
        val minute = at.hour * 60 + at.minute
        if (startMinute == endMinute) return false
        return if (startMinute < endMinute) at.dayOfWeek in days && minute in startMinute until endMinute
        else (minute >= startMinute && at.dayOfWeek in days) || (minute < endMinute && at.minusDays(1).dayOfWeek in days)
    }
}
fun safePackage(pkg: String, own: String, protected: Set<String>): Boolean =
    pkg.isNotBlank() && pkg != own && pkg !in protected && pkg != "android" && pkg != "com.android.systemui" && pkg != "com.android.settings"
fun blockReason(pkg: String, own: String, protected: Set<String>, selected: Set<String>, active: Boolean, limitReached: Boolean): String? {
    if (!safePackage(pkg, own, protected) || pkg !in selected) return null
    return when { limitReached -> "Daily limit reached"; active -> "Focus boundary active"; else -> null }
}
fun hostMatches(host: String, rule: String): Boolean {
    val h = host.trimEnd('.').lowercase(); val r = rule.trim().trimEnd('.').lowercase()
    return r.isNotBlank() && (h == r || h.endsWith(".$r"))
}
fun shortVideo(pkg: String, ids: Set<String>): Boolean = when(pkg) {
    "com.google.android.youtube" -> ids.any { it.substringAfterLast('/') in setOf("reel_watch_player", "reel_player_page_container", "shorts_player") }
    "com.instagram.android" -> ids.any { it.substringAfterLast('/') in setOf("clips_viewer_view_pager", "clips_viewer_root", "clips_video_container") }
    "com.facebook.katana" -> ids.any { it.substringAfterLast('/') in setOf("reels_viewer", "reels_viewer_container") }
    else -> false
}
