package com.stillfocus.app

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityServiceInfo
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.PixelFormat
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import android.view.View
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import androidx.core.content.ContextCompat
import com.stillfocus.core.MINUTE_MS
import com.stillfocus.core.blockReason
import com.stillfocus.core.extractBrowserHost
import com.stillfocus.core.hostMatches
import com.stillfocus.core.safePackage
import com.stillfocus.core.shortVideo
import com.stillfocus.core.shouldTriggerMindfulPause
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicBoolean

class FocusAccessibility : AccessibilityService() {
    private val store by lazy { Store.get(this) }
    private val handler = Handler(Looper.getMainLooper())
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var stateCollector: Job? = null
    private var overlayHandles: OverlayHandles? = null
    private var blockedPkg = ""
    private var blockedReason = ""
    private var blockedRemainingLabel: String? = null
    private var blockedLang = ""
    private var showingPause = false

    private val bypassUntilByPkg = HashMap<String, Long>()
    private val pausePassUntilByPkg = HashMap<String, Long>()
    private var safePackages: Set<String> = emptySet()

    @Volatile
    private var lastUsageRefreshMs = 0L

    @Volatile
    private var cachedUsageMs: Map<String, Long> = emptyMap()
    private val usageRefreshing = AtomicBoolean(false)

    private var lastContentScanMs = 0L
    private var screenInteractive = true

    private val pulse = object : Runnable {
        override fun run() {
            runCatching { evaluate() }.onFailure { removeOverlay() }
            scheduleNextTick()
        }
    }

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_SCREEN_OFF -> {
                    screenInteractive = false
                    handler.removeCallbacks(pulse)
                    removeOverlay()
                }
                Intent.ACTION_SCREEN_ON, Intent.ACTION_USER_PRESENT -> {
                    screenInteractive = true
                    runCatching { evaluate() }.onFailure { removeOverlay() }
                    scheduleNextTick()
                }
            }
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        safePackages = protectedPackages(this)
        screenInteractive = getSystemService(PowerManager::class.java)?.isInteractive ?: true
        serviceInfo = serviceInfo.apply {
            flags = flags or AccessibilityServiceInfo.FLAG_REPORT_VIEW_IDS
        }
        ContextCompat.registerReceiver(
            this,
            screenReceiver,
            IntentFilter().apply {
                addAction(Intent.ACTION_SCREEN_OFF)
                addAction(Intent.ACTION_SCREEN_ON)
                addAction(Intent.ACTION_USER_PRESENT)
            },
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
        stateCollector?.cancel()
        stateCollector = serviceScope.launch {
            store.snapshot.collect {
                runCatching { evaluate() }.onFailure { removeOverlay() }
                scheduleNextTick()
            }
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null || !screenInteractive) return
        val eventPkg = event.packageName?.toString().orEmpty()
        if (eventPkg == packageName) return

        val snap = store.snapshot.value
        val activeSession = snap.active?.takeIf { it.remaining(this) > 0L }
        val scheduled = Store.isScheduleActive(snap.plans)
        val hasLimitsOrPause = snap.rules.any { it.limit > 0 || it.pause }
        if (activeSession == null && !scheduled && !hasLimitsOrPause) {
            removeOverlay()
            return
        }

        val isWindowChange = event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED
        if (!isWindowChange) {
            val now = SystemClock.elapsedRealtime()
            val isPremiumFocus = activeSession?.premium == true && activeSession.kind == "focus"
            if (!isPremiumFocus || now - lastContentScanMs < CONTENT_SCAN_DEBOUNCE_MS) {
                return
            }
            if (eventPkg !in SELECTIVE_PACKAGES) {
                return
            }
        }

        runCatching { evaluate() }.onFailure { removeOverlay() }
    }

    private fun scheduleNextTick() {
        handler.removeCallbacks(pulse)
        if (!screenInteractive) return
        val snap = store.snapshot.value
        val activeSession = snap.active?.takeIf { it.remaining(this) > 0L }
        val scheduled = Store.isScheduleActive(snap.plans)
        val hasLimitsOrPause = snap.rules.any { it.limit > 0 || it.pause }
        val delayMs = when {
            activeSession != null || scheduled -> ACTIVE_TICK_MS
            hasLimitsOrPause -> LIMIT_TICK_MS
            else -> return
        }
        handler.postDelayed(pulse, delayMs)
    }

    private fun refreshUsageCacheAsync(nowElapsed: Long) {
        if (!usageRefreshing.compareAndSet(false, true)) return
        serviceScope.launch {
            try {
                val map = withContext(Dispatchers.IO) {
                    UsageTracker.queryTodayUsage(this@FocusAccessibility).associate { it.pkg to it.ms }
                }
                cachedUsageMs = map
                lastUsageRefreshMs = nowElapsed
            } finally {
                usageRefreshing.set(false)
            }
        }
    }

    private fun evaluate() {
        if (!screenInteractive) {
            removeOverlay()
            return
        }
        val snap = store.snapshot.value
        val rawSession = snap.active
        val session = if (rawSession != null && rawSession.remaining(this) == 0L) {
            store.refreshSnapshotAsync()
            null
        } else {
            rawSession
        }

        val scheduled = Store.isScheduleActive(snap.plans)
        val isFocus = session?.kind == "focus"
        val enforcementActive = isFocus || scheduled
        val rules = snap.rules
        val hasLimitRules = rules.any { it.limit > 0 }
        val pausePackages = rules.filter { it.pause }.map { it.pkg }.toSet()
        val allowlistMode = store.prefs.getBoolean("allowlist_mode", false)
        val premium = session?.premium == true && isFocus

        if (!enforcementActive && !hasLimitRules && pausePackages.isEmpty()) {
            removeOverlay()
            return
        }

        val root = rootInActiveWindow ?: return
        val pkg = root.packageName?.toString().orEmpty()
        if (pkg.isBlank()) return

        if (pkg == packageName || !safePackage(pkg, packageName, safePackages)) {
            removeOverlay()
            return
        }

        val nowElapsed = SystemClock.elapsedRealtime()
        val bypassUntil = bypassUntilByPkg[pkg] ?: 0L
        if (nowElapsed < bypassUntil) {
            removeOverlay()
            return
        } else if (bypassUntil > 0L) {
            bypassUntilByPkg.remove(pkg)
        }

        if (hasLimitRules && (lastUsageRefreshMs == 0L || nowElapsed - lastUsageRefreshMs > USAGE_CACHE_MS)) {
            refreshUsageCacheAsync(nowElapsed)
        }

        val rule = rules.firstOrNull { it.pkg == pkg }
        val limitReached = rule != null && rule.limit > 0 && (cachedUsageMs[pkg] ?: 0L) >= rule.limit * MINUTE_MS
        val coreReason = blockReason(
            pkg = pkg,
            own = packageName,
            protected = safePackages,
            selected = rules.filter { it.blocked }.map { it.pkg }.toSet(),
            active = enforcementActive,
            limitReached = limitReached,
            allowlistMode = allowlistMode
        )

        val uiCtx = LocaleHelper.wrapContext(this)
        var localizedReason: String? = when (coreReason) {
            "Daily limit reached" -> uiCtx.getString(R.string.reason_daily_limit)
            "Focus boundary active" -> if (isFocus) uiCtx.getString(R.string.reason_focus) else uiCtx.getString(R.string.reason_schedule)
            else -> null
        }

        if (localizedReason == null && premium && pkg in SELECTIVE_PACKAGES) {
            lastContentScanMs = nowElapsed
            if (store.prefs.getBoolean("shorts", false) && pkg in SHORT_VIDEO_PACKAGES) {
                val ids = HashSet<String>()
                scanNodes(root, maxNodes = 180) { node ->
                    node.viewIdResourceName?.let { ids.add(it) }
                    false
                }
                if (shortVideo(pkg, ids)) {
                    localizedReason = uiCtx.getString(R.string.reason_shorts)
                }
            }
            if (localizedReason == null && pkg in BROWSER_PACKAGES) {
                val domains = store.prefs.getString("domains", "")
                    .orEmpty()
                    .split(',')
                    .map { it.trim() }
                    .filter { it.isNotBlank() }
                if (domains.isNotEmpty()) {
                    var matched = false
                    scanNodes(root, maxNodes = 140) { node ->
                        val resId = node.viewIdResourceName?.substringAfterLast('/')
                        if (resId in BROWSER_URL_VIEW_IDS) {
                            val value = node.text?.toString().orEmpty()
                            val host = extractBrowserHost(value)
                            if (host != null && domains.any { hostMatches(host, it) }) {
                                matched = true
                                return@scanNodes true
                            }
                        }
                        false
                    }
                    if (matched) {
                        localizedReason = uiCtx.getString(R.string.reason_website)
                    }
                }
            }
        }

        if (localizedReason != null) {
            val remainingMins = session?.let { ((it.remaining(this) + 59_999L) / MINUTE_MS).toInt() }
            val remainingLabel = remainingMins?.let { uiCtx.getString(R.string.overlay_remaining_fmt, it) }
            showOverlay(uiCtx, pkg, localizedReason, remainingLabel)
            return
        }

        val pauseUntil = pausePassUntilByPkg[pkg] ?: 0L
        if (
            shouldTriggerMindfulPause(
                pkg = pkg,
                own = packageName,
                protected = safePackages,
                pausePackages = pausePackages,
                enforcementActive = enforcementActive,
                limitReached = limitReached,
                nowElapsedMs = nowElapsed,
                pausePassUntilMs = pauseUntil
            )
        ) {
            showMindfulPauseOverlay(uiCtx, pkg)
        } else {
            removeOverlay()
        }
    }

    private fun scanNodes(
        root: AccessibilityNodeInfo,
        maxNodes: Int,
        visit: (AccessibilityNodeInfo) -> Boolean
    ) {
        val queue = ArrayDeque<AccessibilityNodeInfo>()
        queue.add(root)
        var count = 0
        while (queue.isNotEmpty() && count++ < maxNodes) {
            val node = queue.removeFirst()
            if (visit(node)) return
            val childCount = minOf(node.childCount, 35)
            for (i in 0 until childCount) {
                node.getChild(i)?.let { queue.add(it) }
            }
        }
    }

    private fun showOverlay(uiCtx: Context, pkg: String, reason: String, remainingLabel: String?) {
        val currentLang = store.prefs.getString("lang", LocaleHelper.LANG_SYSTEM).orEmpty()
        val existing = overlayHandles
        if (existing != null && !showingPause && blockedPkg == pkg && blockedReason == reason && blockedLang == currentLang) {
            if (blockedRemainingLabel != remainingLabel) {
                blockedRemainingLabel = remainingLabel
                existing.remainingView.text = remainingLabel.orEmpty()
                existing.remainingView.visibility = if (remainingLabel.isNullOrBlank()) View.GONE else View.VISIBLE
            }
            return
        }
        removeOverlay()
        blockedPkg = pkg
        blockedReason = reason
        blockedRemainingLabel = remainingLabel
        blockedLang = currentLang
        showingPause = false

        val appLabel = runCatching {
            val info = packageManager.getApplicationInfo(pkg, 0)
            packageManager.getApplicationLabel(info).toString()
        }.getOrDefault("")

        val handles = BlockingOverlay.build(
            context = uiCtx,
            appName = appLabel,
            reasonText = reason,
            remainingText = remainingLabel,
            onReturnHome = {
                bypassUntilByPkg[pkg] = SystemClock.elapsedRealtime() + HOME_BYPASS_MS
                removeOverlay()
                performGlobalAction(GLOBAL_ACTION_HOME)
            },
            onEmergency = {
                bypassUntilByPkg[pkg] = SystemClock.elapsedRealtime() + EMERGENCY_BYPASS_MS
                removeOverlay()
            },
            onOpenSettings = {
                removeOverlay()
                startActivity(
                    Intent(this@FocusAccessibility, MainActivity::class.java).addFlags(
                        Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
                    )
                )
            }
        )
        attachOverlay(handles)
    }

    private fun showMindfulPauseOverlay(uiCtx: Context, pkg: String) {
        val currentLang = store.prefs.getString("lang", LocaleHelper.LANG_SYSTEM).orEmpty()
        if (overlayHandles != null && showingPause && blockedPkg == pkg && blockedLang == currentLang) {
            return
        }
        removeOverlay()
        blockedPkg = pkg
        blockedReason = "mindful_pause"
        blockedRemainingLabel = null
        blockedLang = currentLang
        showingPause = true

        val appLabel = runCatching {
            val info = packageManager.getApplicationInfo(pkg, 0)
            packageManager.getApplicationLabel(info).toString()
        }.getOrDefault("")

        val handles = BlockingOverlay.buildMindfulPause(
            context = uiCtx,
            appName = appLabel,
            onReturnHome = {
                bypassUntilByPkg[pkg] = SystemClock.elapsedRealtime() + HOME_BYPASS_MS
                removeOverlay()
                performGlobalAction(GLOBAL_ACTION_HOME)
            },
            onContinue = {
                pausePassUntilByPkg[pkg] = SystemClock.elapsedRealtime() + PAUSE_PASS_MS
                removeOverlay()
            }
        )
        attachOverlay(handles)
    }

    private fun attachOverlay(handles: OverlayHandles) {
        val wm = getSystemService(WindowManager::class.java) ?: run {
            handles.haloAnimator.cancel()
            handles.cleanup()
            return
        }
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_ALT_FOCUSABLE_IM,
            PixelFormat.TRANSLUCENT
        )
        runCatching { wm.addView(handles.root, params) }
            .onSuccess { overlayHandles = handles }
            .onFailure {
                handles.haloAnimator.cancel()
                handles.cleanup()
                blockedPkg = ""
                blockedReason = ""
                blockedRemainingLabel = null
                blockedLang = ""
                showingPause = false
            }
    }

    private fun removeOverlay() {
        overlayHandles?.let { handles ->
            handles.haloAnimator.cancel()
            handles.cleanup()
            runCatching { getSystemService(WindowManager::class.java)?.removeViewImmediate(handles.root) }
        }
        overlayHandles = null
        blockedPkg = ""
        blockedReason = ""
        blockedRemainingLabel = null
        blockedLang = ""
        showingPause = false
    }

    override fun onInterrupt() {
        removeOverlay()
    }

    override fun onUnbind(intent: Intent?): Boolean {
        removeOverlay()
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        runCatching { unregisterReceiver(screenReceiver) }
        stateCollector?.cancel()
        serviceScope.cancel()
        handler.removeCallbacksAndMessages(null)
        removeOverlay()
        super.onDestroy()
    }

    companion object {
        private const val ACTIVE_TICK_MS = 1200L
        private const val LIMIT_TICK_MS = 3500L
        private const val USAGE_CACHE_MS = 10_000L
        private const val CONTENT_SCAN_DEBOUNCE_MS = 350L
        private const val HOME_BYPASS_MS = 1500L
        private const val EMERGENCY_BYPASS_MS = 60_000L
        private const val PAUSE_PASS_MS = 5 * 60_000L

        private val SHORT_VIDEO_PACKAGES = setOf(
            "com.instagram.android",
            "com.google.android.youtube",
            "com.facebook.katana"
        )

        private val BROWSER_PACKAGES = setOf(
            "com.android.chrome",
            "com.chrome.beta",
            "com.chrome.dev",
            "org.mozilla.firefox",
            "com.microsoft.emmx",
            "com.brave.browser",
            "com.opera.browser",
            "com.sec.android.app.sbrowser",
            "com.vivaldi.browser"
        )

        private val SELECTIVE_PACKAGES = SHORT_VIDEO_PACKAGES + BROWSER_PACKAGES

        private val BROWSER_URL_VIEW_IDS = setOf(
            "url_bar",
            "mozac_browser_toolbar_url_view",
            "url_field",
            "location_bar_edit_text",
            "url_bar_text"
        )
    }
}
