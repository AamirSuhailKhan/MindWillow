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
import android.util.LruCache
import androidx.core.graphics.createBitmap
import androidx.core.graphics.scale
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
    fun hasUsageAccess(context: Context): Boolean {
        val ops = context.getSystemService(AppOpsManager::class.java) ?: return false
        @Suppress("DEPRECATION")
        val mode = ops.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName)
        return mode == AppOpsManager.MODE_ALLOWED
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

    fun queryWindowUsage(context: Context, startMs: Long, endMs: Long): List<AppUsageInfo> {
        if (!hasUsageAccess(context) || endMs <= startMs) return emptyList()
        val manager = context.getSystemService(UsageStatsManager::class.java) ?: return emptyList()
        return runCatching {
            val lookbackStart = (startMs - 12L * 3600_000L).coerceAtLeast(0L)
            val usageEvents = manager.queryEvents(lookbackStart, endMs)
            val rawEvents = ArrayList<RawUsageEvent>(256)
            val event = UsageEvents.Event()
            while (usageEvents.hasNextEvent()) {
                usageEvents.getNextEvent(event)
                val pkg = event.packageName ?: continue
                val type = event.eventType
                @Suppress("DEPRECATION")
                val isFg = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    type == UsageEvents.Event.ACTIVITY_RESUMED || type == UsageEvents.Event.MOVE_TO_FOREGROUND
                } else {
                    type == UsageEvents.Event.MOVE_TO_FOREGROUND
                }
                @Suppress("DEPRECATION")
                val isBg = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    type == UsageEvents.Event.ACTIVITY_PAUSED ||
                        type == UsageEvents.Event.ACTIVITY_STOPPED ||
                        type == UsageEvents.Event.MOVE_TO_BACKGROUND
                } else {
                    type == UsageEvents.Event.MOVE_TO_BACKGROUND
                }
                if (isFg || isBg) {
                    rawEvents.add(
                        RawUsageEvent(
                            pkg = pkg,
                            timestamp = event.timeStamp,
                            isForeground = isFg,
                            isBackground = isBg
                        )
                    )
                }
            }
            val map = aggregateUsageDetails(rawEvents, startMs, endMs)
            map.entries
                .filter { it.value.ms > 0L || it.value.launches > 0 }
                .map { AppUsageInfo(it.key, it.value.ms, it.value.launches) }
                .sortedByDescending { it.ms }
        }.getOrDefault(emptyList())
    }
}
