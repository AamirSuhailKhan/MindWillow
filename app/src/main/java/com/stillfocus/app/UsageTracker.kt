package com.stillfocus.app

import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import android.os.Process
import android.provider.Settings
import android.util.LruCache
import androidx.core.graphics.createBitmap
import androidx.core.graphics.scale
import androidx.core.net.toUri
import com.stillfocus.core.AppPickCategory
import com.stillfocus.core.ModeCatalog
import com.stillfocus.core.RawUsageEvent
import com.stillfocus.core.aggregateUsageDetails
import com.stillfocus.core.safePackage
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class InstalledAppInfo(
    val pkg: String,
    val label: String,
    val appCategory: AppPickCategory = AppPickCategory.OTHER
)

data class AppUsageInfo(
    val pkg: String,
    val ms: Long,
    val launches: Int = 0
)

/**
 * Bounded, density-aware LRU cache for app launcher icons so heavy multi-hundred-app scrolling
 * cannot retain unbounded uncompressed bitmaps on heap.
 */
object AppIconCache {
    private const val MAX_CACHE_KB = 6 * 1024 // 6 MB cap across cached scaled icons

    private val cache = object : LruCache<String, Bitmap>(MAX_CACHE_KB) {
        override fun sizeOf(key: String, value: Bitmap): Int =
            (value.allocationByteCount / 1024).coerceAtLeast(1)
    }

    fun getCachedBitmap(context: Context, pkg: String, sizePx: Int = 0): Bitmap? {
        val targetPx = if (sizePx > 0) sizePx.coerceIn(1, 256) else {
            (44f * context.resources.displayMetrics.density).toInt().coerceIn(64, 144)
        }
        val key = "$pkg:$targetPx:${context.resources.displayMetrics.densityDpi}"
        return cache.get(key)
    }

    suspend fun loadBitmap(context: Context, pkg: String, sizePx: Int = 0): Bitmap? {
        getCachedBitmap(context, pkg, sizePx)?.let { return it }
        return withContext(Dispatchers.IO) {
            getBitmap(context, pkg, sizePx)
        }
    }

    fun getBitmap(context: Context, pkg: String, sizePx: Int = 0): Bitmap? {
        val targetPx = if (sizePx > 0) sizePx.coerceIn(1, 256) else {
            (44f * context.resources.displayMetrics.density).toInt().coerceIn(64, 144)
        }
        val key = "$pkg:$targetPx:${context.resources.displayMetrics.densityDpi}"
        cache.get(key)?.let { return it }
        val drawable: Drawable = runCatching {
            context.packageManager.getApplicationIcon(pkg)
        }.getOrNull() ?: return null
        val bmp = drawableToBitmap(drawable, targetPx)
        cache.put(key, bmp)
        return bmp
    }

    fun trim(targetFractionPercent: Int = 50) {
        if (targetFractionPercent <= 0) {
            cache.evictAll()
        } else {
            val targetKb = (cache.maxSize() * targetFractionPercent.coerceIn(1, 100)) / 100
            cache.trimToSize(targetKb)
        }
    }

    fun clear() {
        cache.evictAll()
    }

    internal fun scaleDimensions(width: Int, height: Int, maxSizePx: Int): Pair<Int, Int> {
        val safeMax = maxSizePx.coerceAtLeast(16)
        val w = width.takeIf { it > 0 } ?: safeMax
        val h = height.takeIf { it > 0 } ?: safeMax
        if (w <= safeMax && h <= safeMax) return w to h
        val ratio = minOf(safeMax.toFloat() / w, safeMax.toFloat() / h)
        return (w * ratio).toInt().coerceAtLeast(1) to (h * ratio).toInt().coerceAtLeast(1)
    }

    private fun drawableToBitmap(drawable: Drawable, sizePx: Int): Bitmap {
        if (drawable is BitmapDrawable && drawable.bitmap != null) {
            val src = drawable.bitmap
            val (scaledW, scaledH) = scaleDimensions(src.width, src.height, sizePx)
            return if (src.width == scaledW && src.height == scaledH) src
            else src.scale(scaledW, scaledH)
        }
        val (scaledW, scaledH) = scaleDimensions(drawable.intrinsicWidth, drawable.intrinsicHeight, sizePx)
        val bitmap = createBitmap(scaledW, scaledH)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, scaledW, scaledH)
        drawable.draw(canvas)
        return bitmap
    }
}

object UsageTracker {
    @Suppress("DEPRECATION")
    fun hasUsageAccess(context: Context): Boolean {
        val ops = context.getSystemService(AppOpsManager::class.java) ?: return false
        val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ops.unsafeCheckOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName)
        } else {
            ops.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName)
        }
        return mode == AppOpsManager.MODE_ALLOWED
    }

    /** Opens Usage Access settings scoped to this package when supported, with list fallback. */
    fun openUsageAccessSettings(context: Context) {
        val scoped = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).apply {
            data = "package:${context.packageName}".toUri()
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val listFallback = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(scoped) }
            .onFailure { runCatching { context.startActivity(listFallback) } }
    }

    fun loadInstalledApps(context: Context, protected: Set<String>): List<InstalledAppInfo> {
        val pm = context.packageManager
        val launcherIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val resolved = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(launcherIntent, PackageManager.ResolveInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(launcherIntent, 0)
        }
        return resolved
            .map {
                val pkg = it.activityInfo.packageName
                val androidCat = it.activityInfo.applicationInfo.category
                InstalledAppInfo(
                    pkg = pkg,
                    label = it.loadLabel(pm).toString().trim(),
                    appCategory = ModeCatalog.classifyAppCategory(pkg, androidCat)
                )
            }
            .distinctBy { it.pkg }
            .filter { safePackage(it.pkg, context.packageName, protected) }
            .sortedBy { it.label.lowercase() }
    }

    fun queryTodayUsage(context: Context, nowMs: Long = System.currentTimeMillis()): List<AppUsageInfo> {
        val zone = ZoneId.systemDefault()
        val startMs = LocalDate.now(zone).atStartOfDay(zone).toInstant().toEpochMilli()
        return queryWindowUsage(context, startMs, nowMs)
    }

    internal enum class SystemUsageEventKind {
        FOREGROUND,
        PAUSE,
        SCREEN_OFF
    }

    internal data class SystemUsageEvent(
        val pkg: String,
        val className: String?,
        val timestamp: Long,
        val kind: SystemUsageEventKind
    )

    internal fun buildRawUsageEvents(events: List<SystemUsageEvent>): List<RawUsageEvent> {
        if (events.isEmpty()) return emptyList()
        val sorted = events.sortedBy { it.timestamp }
        val result = ArrayList<RawUsageEvent>(sorted.size)
        val openForeground = HashSet<String>()
        var i = 0
        while (i < sorted.size) {
            val ev = sorted[i]
            when (ev.kind) {
                SystemUsageEventKind.SCREEN_OFF -> {
                    for (activePkg in openForeground) {
                        result.add(RawUsageEvent(activePkg, ev.timestamp, isForeground = false, isBackground = true))
                    }
                    openForeground.clear()
                    i++
                }
                SystemUsageEventKind.FOREGROUND -> {
                    if (ev.pkg.isNotBlank()) {
                        openForeground.add(ev.pkg)
                        result.add(RawUsageEvent(ev.pkg, ev.timestamp, isForeground = true, isBackground = false))
                    }
                    i++
                }
                SystemUsageEventKind.PAUSE -> {
                    if (ev.pkg.isBlank()) {
                        i++
                        continue
                    }
                    // Internal navigation inside the same package (ActivityA paused -> ActivityB resumed <= 2s
                    // with no intervening package or screen-off) must NOT close foreground or inflate launches.
                    val next = sorted.getOrNull(i + 1)
                    val isInternalSwitch = next != null &&
                        next.kind == SystemUsageEventKind.FOREGROUND &&
                        next.pkg == ev.pkg &&
                        !ev.className.isNullOrBlank() &&
                        !next.className.isNullOrBlank() &&
                        ev.className != next.className &&
                        (next.timestamp - ev.timestamp) in 0L..2_000L
                    if (isInternalSwitch && ev.pkg in openForeground) {
                        i += 2
                    } else {
                        openForeground.remove(ev.pkg)
                        result.add(RawUsageEvent(ev.pkg, ev.timestamp, isForeground = false, isBackground = true))
                        i++
                    }
                }
            }
        }
        return result
    }

    fun queryWindowUsage(context: Context, startMs: Long, endMs: Long): List<AppUsageInfo> {
        if (!hasUsageAccess(context) || endMs <= startMs) return emptyList()
        val manager = context.getSystemService(UsageStatsManager::class.java) ?: return emptyList()
        return runCatching {
            val lookbackStart = (startMs - 12L * 3600_000L).coerceAtLeast(0L)
            val usageEvents = manager.queryEvents(lookbackStart, endMs)
            val systemEvents = ArrayList<SystemUsageEvent>(256)
            val event = UsageEvents.Event()
            while (usageEvents.hasNextEvent()) {
                usageEvents.getNextEvent(event)
                val pkg = event.packageName.orEmpty()
                val type = event.eventType
                @Suppress("DEPRECATION")
                val kind = when {
                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.P &&
                        type == UsageEvents.Event.SCREEN_NON_INTERACTIVE -> SystemUsageEventKind.SCREEN_OFF
                    (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && type == UsageEvents.Event.ACTIVITY_RESUMED) ||
                        type == UsageEvents.Event.MOVE_TO_FOREGROUND -> SystemUsageEventKind.FOREGROUND
                    (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && type == UsageEvents.Event.ACTIVITY_PAUSED) ||
                        type == UsageEvents.Event.MOVE_TO_BACKGROUND -> SystemUsageEventKind.PAUSE
                    else -> null
                }
                if (kind != null && (kind == SystemUsageEventKind.SCREEN_OFF || pkg.isNotBlank())) {
                    systemEvents.add(
                        SystemUsageEvent(
                            pkg = pkg,
                            className = event.className,
                            timestamp = event.timeStamp,
                            kind = kind
                        )
                    )
                }
            }
            val rawEvents = buildRawUsageEvents(systemEvents)
            val map = aggregateUsageDetails(rawEvents, startMs, endMs)
            map.entries
                .filter { it.value.ms > 0L || it.value.launches > 0 }
                .map { AppUsageInfo(it.key, it.value.ms, it.value.launches) }
                .sortedByDescending { it.ms }
        }.getOrDefault(emptyList())
    }
}
