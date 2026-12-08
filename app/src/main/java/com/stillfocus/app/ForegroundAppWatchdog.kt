package com.stillfocus.app

import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.os.Build
import android.os.SystemClock
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal data class ForegroundUsageSample(
    val pkg: String,
    val timestampMs: Long
)

/**
 * Low-overhead foreground app watchdog polling UsageEvents off the main thread while active
 * restrictions are running, catching OEM-dropped or coalesced Accessibility window transitions.
 */
class ForegroundAppWatchdog(
    private val context: Context,
    private val scope: CoroutineScope,
    private val intervalMs: Long = 120L,
    private val onForegroundApp: (String) -> Unit
) {
    private var job: Job? = null
    private var lastPackage: String? = null
    private var lastEmitElapsed = 0L

    val isRunning: Boolean
        get() = job?.isActive == true

    fun startIfPermitted(): Boolean {
        if (isRunning) return true
        if (!UsageTracker.hasUsageAccess(context)) return false
        start()
        return true
    }

    fun start() {
        if (isRunning) return
        job = scope.launch {
            while (isActive) {
                val pkg = withContext(Dispatchers.IO) { detectForegroundPackage() }
                if (!pkg.isNullOrBlank() && pkg != context.packageName) {
                    val now = SystemClock.elapsedRealtime()
                    if (pkg != lastPackage || now - lastEmitElapsed >= intervalMs) {
                        lastPackage = pkg
                        lastEmitElapsed = now
                        onForegroundApp(pkg)
                    }
                }
                delay(intervalMs)
            }
        }
    }

    fun stop() {
        job?.cancel()
        job = null
        lastPackage = null
        lastEmitElapsed = 0L
    }

    @Suppress("DEPRECATION")
    private fun detectForegroundPackage(): String? {
        val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager ?: return null
        val now = System.currentTimeMillis()
        val events = runCatching { usm.queryEvents(now - LOOKBACK_WINDOW_MS, now) }.getOrNull() ?: return null
        val event = UsageEvents.Event()
        val samples = ArrayList<ForegroundUsageSample>(16)

        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            val isForeground = event.eventType == UsageEvents.Event.MOVE_TO_FOREGROUND ||
                (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q &&
                    event.eventType == UsageEvents.Event.ACTIVITY_RESUMED)
            val pkg = event.packageName
            if (isForeground && !pkg.isNullOrBlank()) {
                samples.add(ForegroundUsageSample(pkg = pkg, timestampMs = event.timeStamp))
            }
        }
        return selectMostRecentForegroundPackage(samples)
    }

    companion object {
        private const val LOOKBACK_WINDOW_MS = 4_000L

        internal fun selectMostRecentForegroundPackage(samples: List<ForegroundUsageSample>): String? {
            var candidate: String? = null
            var candidateTime = Long.MIN_VALUE
            for (sample in samples) {
                if (sample.pkg.isNotBlank() && sample.timestampMs >= candidateTime) {
                    candidate = sample.pkg
                    candidateTime = sample.timestampMs
                }
            }
            return candidate
        }
    }
}
