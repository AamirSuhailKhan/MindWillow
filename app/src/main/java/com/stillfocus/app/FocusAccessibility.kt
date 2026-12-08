package com.stillfocus.app

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityServiceInfo
import android.app.KeyguardManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.drawable.Drawable
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import android.provider.Settings
import android.util.LruCache
import android.view.Gravity
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.view.accessibility.AccessibilityWindowInfo
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import androidx.core.graphics.toColorInt
import androidx.core.view.ViewCompat
import com.stillfocus.core.ActiveModeClock
import com.stillfocus.core.AppearanceMode
import com.stillfocus.core.BlockAction
import com.stillfocus.core.BlockingDiagnosticLog
import com.stillfocus.core.BlockingDiagnosticRecord
import com.stillfocus.core.BROWSER_NTP_VIEW_IDS
import com.stillfocus.core.BROWSER_URL_VIEW_IDS
import com.stillfocus.core.BrowserObservationResult
import com.stillfocus.core.BrowserSessionTracker
import com.stillfocus.core.BrowserWindowSnapshot
import com.stillfocus.core.FloatingPillBoundsPolicy
import com.stillfocus.core.MINUTE_MS
import com.stillfocus.core.ModeConfig
import com.stillfocus.core.ModePolicyEngine
import com.stillfocus.core.MultiPaneOverlayPlanner
import com.stillfocus.core.MultiPaneSlotInput
import com.stillfocus.core.ObservedWindowType
import com.stillfocus.core.OverlayActionDirective
import com.stillfocus.core.OverlayLifecycleController
import com.stillfocus.core.OverlayObservation
import com.stillfocus.core.WindowEvidencePolicy
import com.stillfocus.core.OverlayResolution
import com.stillfocus.core.OverlayRestrictionKey
import com.stillfocus.core.PolicyContext
import com.stillfocus.core.PolicyDecision
import com.stillfocus.core.ScreenBounds
import com.stillfocus.core.TimedAppBlock
import com.stillfocus.core.UserAgeContext
import com.stillfocus.core.YOUTUBE_KIDS_PKG
import com.stillfocus.core.YOUTUBE_PKG
import com.stillfocus.core.YouTubeAccessibilityRegistry
import com.stillfocus.core.YouTubeScreenState
import com.stillfocus.core.extractBrowserHost
import com.stillfocus.core.isBenignBrowserStartScreen
import com.stillfocus.core.isLikelyBrowserPackage
import com.stillfocus.core.isStandaloneSessionId
import com.stillfocus.core.isSupportedBrowser
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDateTime
import java.util.concurrent.atomic.AtomicBoolean

class FocusAccessibility : AccessibilityService() {
    private val store by lazy { Store.get(this) }
    private val handler = Handler(Looper.getMainLooper())
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val overlayController = OverlayLifecycleController()
    @Volatile
    private var serviceBootCountCached: Int = -1
    private val serviceBootCount: Int
        get() = serviceBootCountCached.takeIf { it >= 0 } ?: bootCount(this).also { serviceBootCountCached = it }

    private var stateCollector: Job? = null
    private var lastPolicySessionId: Long? = null
    private var appsCollector: Job? = null
    private var overlayHandles: OverlayHandles? = null
    private var overlayWindowHost: android.widget.FrameLayout? = null
    private var floatingPill: FloatingPillHandles? = null
    private var floatingPillParams: WindowManager.LayoutParams? = null
    private var floatingPillDragging = false

    private data class VisibleAppPane(
        val pkg: String,
        val window: AccessibilityWindowInfo,
        val root: AccessibilityNodeInfo?,
        val focusedOrActive: Boolean,
        val bounds: Rect
    )

    private data class SecondaryPaneSlot(
        val pkg: String,
        val key: OverlayRestrictionKey,
        val remainingText: String?,
        val bounds: Rect,
        val host: android.widget.FrameLayout,
        val handles: OverlayHandles
    )

    private val secondaryPaneSlots = LinkedHashMap<String, SecondaryPaneSlot>()
    private val secondaryRecordedEpisodes = HashSet<String>()

    private val bypassUntilByPkg = HashMap<String, Long>()
    private val pausePassUntilByPkg = HashMap<String, Long>()

    @Volatile
    private var safePackages: Set<String> = emptySet()

    private val appLabelCache = LruCache<String, String>(64)
    private val appIconCache = LruCache<String, Drawable>(48)

    @Volatile
    private var lastWarmedPackages: Set<String> = emptySet()

    @Volatile
    private var cachedInstalledUserPkgs: Set<String>? = null

    @Volatile
    private var lastUsageRefreshMs = 0L

    @Volatile
    private var cachedUsageMs: Map<String, Long> = emptyMap()

    @Volatile
    private var cachedLaunches: Map<String, Int> = emptyMap()
    private val usageRefreshing = AtomicBoolean(false)

    private var lastContentScanMs = 0L
    private var lastEvaluatedForegroundPkg: String? = null
    private var ytAllowStreak = 0
    private var lastNewAppSignalMs = -10_000L
    private var lastDndRequest: Pair<Boolean, Boolean>? = null
    private val browserTracker = BrowserSessionTracker(hiddenToolbarCacheTtlMs = BROWSER_HOST_CACHE_MS)
    private var screenInteractive = true
    private var lastHomeRequestElapsed = -10_000L
    private var lastOverlayPaneBounds: Rect? = null
    private var foregroundWatchdog: ForegroundAppWatchdog? = null
    @Volatile
    private var lastForcedBlockPkg: String? = null
    @Volatile
    private var lastForcedBlockAtMs: Long = 0L
    @Volatile
    private var stickyBlockedPkg: String? = null
    @Volatile
    private var stickyBlockedUntilMs: Long = 0L
    @Volatile
    private var lastUsagePermissionCheckMs: Long = 0L
    @Volatile
    private var lastYouTubeFastScanAtMs: Long = 0L
    @Volatile
    private var youtubeFastScanRunning: Boolean = false
    private val ytFastScanRunnables = ArrayList<Runnable>(5)
    @Volatile
    private var windowEvaluationQueued = false
    @Volatile
    private var lastWindowStatePkg: String? = null
    @Volatile
    private var lastWindowStateElapsedMs: Long = 0L
    private var lastWindowStateId: Int = -1

    private val windowEvalCoalescer = Runnable {
        windowEvaluationQueued = false
        runCatching { evaluate() }.onFailure {
            android.util.Log.w("FocusShield", "Coalesced evaluation failed; retrying (${it.javaClass.simpleName})")
        }
    }

    private val pulse = object : Runnable {
        override fun run() {
            runCatching { evaluate() }.onFailure { android.util.Log.w("FocusShield", "Evaluation failed; retrying (${it.javaClass.simpleName})") }
            scheduleNextTick()
        }
    }

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_SCREEN_OFF -> {
                    screenInteractive = false
                    lastWindowStatePkg = null
                    stickyBlockedPkg = null
                    stickyBlockedUntilMs = 0L
                    ytAllowStreak = 0
                    windowEvaluationQueued = false
                    cancelYouTubeFastScans()
                    foregroundWatchdog?.stop()
                    handler.removeCallbacks(windowEvalCoalescer)
                    handler.removeCallbacks(pulse)
                    teardownAllOverlays()
                }
                Intent.ACTION_SCREEN_ON, Intent.ACTION_USER_PRESENT -> {
                    screenInteractive = true
                    syncForegroundWatchdogState(store.snapshot.value, SystemClock.elapsedRealtime(), forceCheckPerm = true)
                    runCatching { evaluate() }.onFailure { android.util.Log.w("FocusShield", "Evaluation failed; retrying (${it.javaClass.simpleName})") }
                    scheduleNextTick()
                }
            }
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        AppRuntimeState.isAccessibilityBound = true
        AppRuntimeState.isAccessibilityInterrupted = false
        serviceScope.launch(Dispatchers.IO) {
            safePackages = protectedPackages(this@FocusAccessibility)
            serviceBootCountCached = bootCount(this@FocusAccessibility)
            store.prefs.all
        }
        screenInteractive = getSystemService(PowerManager::class.java)?.isInteractive ?: true
        serviceInfo = serviceInfo?.apply {
            flags = flags or
                AccessibilityServiceInfo.FLAG_REPORT_VIEW_IDS or
                AccessibilityServiceInfo.FLAG_RETRIEVE_INTERACTIVE_WINDOWS or
                AccessibilityServiceInfo.FLAG_INCLUDE_NOT_IMPORTANT_VIEWS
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
        appsCollector?.cancel()
        appsCollector = serviceScope.launch {
            store.installedApps.collect { list ->
                if (list.isNotEmpty()) {
                    cachedInstalledUserPkgs = list.map { it.pkg }.toSet()
                }
            }
        }
        stateCollector?.cancel()
        stateCollector = serviceScope.launch {
            store.snapshot.collect { snap ->
                if (lastPolicySessionId != snap.resolvedSessionId()) {
                    bypassUntilByPkg.clear()
                    pausePassUntilByPkg.clear()
                    browserTracker.onNonBrowserPackage()
                    lastPolicySessionId = snap.resolvedSessionId()
                }
                syncDnd(snap)
                prewarmBlockedAppCachesAsync(snap)
                syncForegroundWatchdogState(snap, SystemClock.elapsedRealtime(), forceCheckPerm = true)
                runCatching { evaluate() }.onFailure { android.util.Log.w("FocusShield", "Evaluation failed; retrying (${it.javaClass.simpleName})") }
                scheduleNextTick()
            }
        }
        foregroundWatchdog?.stop()
        foregroundWatchdog = ForegroundAppWatchdog(
            context = this,
            scope = serviceScope,
            intervalMs = WATCHDOG_INTERVAL_MS
        ) { pkg ->
            handler.post {
                runCatching {
                    evaluateForegroundPackageFromWatchdog(pkg)
                }.onFailure {
                    android.util.Log.w("FocusShield", "Watchdog evaluation failed (${it.javaClass.simpleName})")
                }
            }
        }
        syncForegroundWatchdogState(store.snapshot.value, SystemClock.elapsedRealtime(), forceCheckPerm = true)
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        clampFloatingPillToScreen()
        runCatching { evaluate() }
    }

    private fun syncDnd(snap: StoreSnapshot) {
        val mode = snap.activeMode?.let { am -> snap.modes.firstOrNull { it.id == am.modeId } }
        val isPaused = snap.activeMode?.clock?.paused == true
        val shouldDnd = mode?.dndSuggested == true && !isPaused
        val request = snap.autoDndEnabled to shouldDnd
        if (request == lastDndRequest) return
        val previouslyEnabled = lastDndRequest?.first == true
        lastDndRequest = request
        if (snap.autoDndEnabled || previouslyEnabled) {
            DndHelper.applyFocusDnd(this, store, enable = snap.autoDndEnabled && shouldDnd)
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null || !screenInteractive || !AppRuntimeState.isAccessibilityBound) return
        AppRuntimeState.isAccessibilityInterrupted = false
        val eventPkg = event.packageName?.toString().orEmpty()
        // When FocusUp's own foreground Activity comes up, allow evaluation so overlays hide immediately,
        // while content events generated inside our attached overlay window never trigger false teardowns.
        if (eventPkg == packageName && overlayHandles != null &&
            event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED &&
            event.eventType != AccessibilityEvent.TYPE_WINDOWS_CHANGED) {
            return
        }

        val snap = store.snapshot.value
        if (!hasActiveWork(snap)) {
            stickyBlockedPkg = null
            stickyBlockedUntilMs = 0L
            foregroundWatchdog?.stop()
            teardownAllOverlays()
            return
        }

        if (snap.isStrictActive()) {
            val uninstallSurface = runCatching {
                StrictUninstallGuard.isUninstallOrAppInfoSurfaceForUs(
                    event = event,
                    root = rootInActiveWindow,
                    ownPackageName = packageName,
                    publicAppName = "MindWillow"
                )
            }.getOrDefault(false)
            if (uninstallSurface) {
                runCatching { evaluate() }
                performGlobalAction(GLOBAL_ACTION_HOME)
                handler.postDelayed({ runCatching { evaluate() } }, 80L)
                handler.postDelayed({ runCatching { evaluate() } }, 180L)
                return
            }
        }

        val nowElapsed = SystemClock.elapsedRealtime()
        syncForegroundWatchdogState(snap, nowElapsed)

        val stickyPkg = stickyBlockedPkg
        if (stickyPkg != null && nowElapsed < stickyBlockedUntilMs) {
            if (eventPkg == stickyPkg) {
                evaluateForegroundPackageFromWatchdog(stickyPkg)
                return
            }
        } else if (stickyPkg != null) {
            stickyBlockedPkg = null
            stickyBlockedUntilMs = 0L
        }

        if ((eventPkg == YOUTUBE_PKG || eventPkg == YOUTUBE_KIDS_PKG) && needsContentScanForPkg(eventPkg, snap)) {
            triggerYouTubeFastScan()
        }

        val isWindowState = event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED
        val isWindowsList = event.eventType == AccessibilityEvent.TYPE_WINDOWS_CHANGED
        if (isWindowState && eventPkg.isNotBlank() && eventPkg != "com.android.systemui") {
            if (eventPkg == packageName && AppRuntimeState.isMainActivityForeground) {
                lastWindowStatePkg = null
            } else if (eventPkg != packageName) {
                lastWindowStatePkg = eventPkg
                lastWindowStateElapsedMs = nowElapsed
                lastWindowStateId = event.windowId
                if (isHardBlockedApp(eventPkg, snap)) {
                    evaluateForegroundPackageFromWatchdog(eventPkg)
                    return
                }
            }
        }
        if (!isWindowState && !isWindowsList) {
            val needsContentScan = needsContentScanForPkg(eventPkg, snap)
            val elapsedSinceScan = nowElapsed - lastContentScanMs
            // A new application's first content event can be the only usable transition signal on OEM builds.
            // Re-observe windows, never authorize a package using the event hint alone.
            val newAppSignal = eventPkg.isNotBlank() && eventPkg != packageName &&
                eventPkg != "com.android.systemui" && eventPkg != lastEvaluatedForegroundPkg &&
                nowElapsed - lastNewAppSignalMs >= 120L
            if (newAppSignal) lastNewAppSignalMs = nowElapsed
            if (!needsContentScan && !newAppSignal) return
            if (newAppSignal && isHardBlockedApp(eventPkg, snap)) {
                evaluateForegroundPackageFromWatchdog(eventPkg)
                return
            }
            if (!newAppSignal && elapsedSinceScan < CONTENT_SCAN_DEBOUNCE_MS) {
                queueNearImmediateEvaluation()
                return
            }
        }
        if (isWindowsList) {
            // Non-starving coalescing: do not reschedule away an already pending window evaluation during animations.
            queueNearImmediateEvaluation()
            return
        }
        handler.removeCallbacks(windowEvalCoalescer)
        windowEvaluationQueued = false

        runCatching { evaluate() }.onFailure { android.util.Log.w("FocusShield", "Evaluation failed; retrying (${it.javaClass.simpleName})") }
    }

    private fun queueImmediateEvaluation() {
        if (windowEvaluationQueued) return
        windowEvaluationQueued = true
        handler.removeCallbacks(windowEvalCoalescer)
        handler.post(windowEvalCoalescer)
    }

    private fun queueNearImmediateEvaluation() {
        if (windowEvaluationQueued) return
        windowEvaluationQueued = true
        handler.removeCallbacks(windowEvalCoalescer)
        handler.postDelayed(windowEvalCoalescer, WINDOW_LIST_COALESCE_MS)
    }

    private fun syncForegroundWatchdogState(
        snap: StoreSnapshot,
        nowElapsed: Long,
        forceCheckPerm: Boolean = false
    ) {
        val wd = foregroundWatchdog ?: return
        if (!screenInteractive || !AppRuntimeState.isAccessibilityBound || !hasActiveWork(snap)) {
            wd.stop()
            return
        }
        if (wd.isRunning) return
        if (!forceCheckPerm && nowElapsed - lastUsagePermissionCheckMs < USAGE_PERM_RECHECK_MS) return
        lastUsagePermissionCheckMs = nowElapsed
        if (!wd.startIfPermitted() && forceCheckPerm) {
            android.util.Log.w("FocusShield", "Usage access missing; watchdog disabled")
        }
    }

    private fun cancelYouTubeFastScans() {
        ytFastScanRunnables.forEach { handler.removeCallbacks(it) }
        ytFastScanRunnables.clear()
        youtubeFastScanRunning = false
    }

    private fun triggerYouTubeFastScan() {
        val now = SystemClock.elapsedRealtime()
        if (youtubeFastScanRunning && now - lastYouTubeFastScanAtMs < YT_FAST_SCAN_COOLDOWN_MS) return
        cancelYouTubeFastScans()
        youtubeFastScanRunning = true
        lastYouTubeFastScanAtMs = now
        val delays = longArrayOf(0L, 80L, 180L, 350L, 650L)
        delays.forEachIndexed { idx, delayMs ->
            val runnable = Runnable {
                try {
                    if (screenInteractive && AppRuntimeState.isAccessibilityBound) {
                        runCatching { evaluate() }.onFailure {
                            android.util.Log.w("FocusShield", "YouTube fast scan failed (${it.javaClass.simpleName})")
                        }
                    }
                } finally {
                    if (idx == delays.lastIndex) {
                        youtubeFastScanRunning = false
                    }
                }
            }
            ytFastScanRunnables.add(runnable)
            handler.postDelayed(runnable, delayMs)
        }
    }

    private fun isHardBlockedDecision(decision: PolicyDecision): Boolean =
        decision.action == BlockAction.BLOCK_FULL

    private fun preliminaryDecisionForPackage(
        pkg: String,
        snap: StoreSnapshot,
        nowWall: Long = System.currentTimeMillis(),
        nowElapsed: Long = SystemClock.elapsedRealtime(),
        nowLocal: LocalDateTime = LocalDateTime.now(),
        boot: Int = serviceBootCount
    ): PolicyDecision {
        val rawSession = snap.active
        val legacySession = if (rawSession != null && rawSession.remainingAt(nowWall, nowElapsed, boot) > 0L) rawSession else null
        val activeModeObj = snap.activeMode?.let { am ->
            if (isStandaloneSessionId(am.modeId)) null else snap.modes.firstOrNull { it.id == am.modeId }
        }
        val activeScheduleModes = snap.modes.filter { it.isScheduledActive(nowLocal) }
        return ModePolicyEngine.evaluate(
            buildBasePolicyContext(
                snap = snap,
                pkg = pkg,
                activeModeObj = activeModeObj,
                activeScheduleModes = activeScheduleModes,
                legacySession = legacySession,
                timedBlock = snap.timedAppBlock,
                nowWall = nowWall,
                nowElapsed = nowElapsed,
                nowLocal = nowLocal,
                boot = boot
            )
        )
    }

    private fun isHardBlockedApp(pkg: String, snap: StoreSnapshot): Boolean {
        if (pkg.isBlank() || pkg == packageName || pkg == "com.android.systemui" || safePackages.contains(pkg)) return false
        return isHardBlockedDecision(preliminaryDecisionForPackage(pkg, snap))
    }

    private fun shouldForceHomeForHardBlock(pkg: String, decision: PolicyDecision, snap: StoreSnapshot): Boolean {
        if (!isHardBlockedDecision(decision)) return false
        if (pkg == YOUTUBE_KIDS_PKG && snap.parentConfig.kidsModeActive) return false
        if (!decision.strict && !decision.enforceWithoutEmergency) return false
        val appWindowCount = runCatching {
            windows.count { runCatching { it.type }.getOrDefault(-1) == AccessibilityWindowInfo.TYPE_APPLICATION }
        }.getOrDefault(1)
        return appWindowCount <= 1
    }

    private fun evaluateForegroundPackageFromWatchdog(pkg: String) {
        if (!screenInteractive || !AppRuntimeState.isAccessibilityBound) return
        if (pkg.isBlank() || pkg == packageName || pkg == "com.android.systemui" || safePackages.contains(pkg)) return

        val snap = store.snapshot.value
        if (!hasActiveWork(snap)) {
            foregroundWatchdog?.stop()
            teardownAllOverlays()
            return
        }

        if ((pkg == YOUTUBE_PKG || pkg == YOUTUBE_KIDS_PKG) && needsContentScanForPkg(pkg, snap)) {
            triggerYouTubeFastScan()
        }

        val decision = preliminaryDecisionForPackage(pkg, snap)
        if (!isHardBlockedDecision(decision)) return

        val now = SystemClock.elapsedRealtime()
        lastWindowStatePkg = pkg
        lastWindowStateElapsedMs = now
        stickyBlockedPkg = pkg
        stickyBlockedUntilMs = now + STICKY_BLOCK_WINDOW_MS

        val duplicate = lastForcedBlockPkg == pkg && now - lastForcedBlockAtMs < AGGRESSIVE_BLOCK_BACKOFF_MS
        if (duplicate) {
            runCatching { evaluate() }
            return
        }

        lastForcedBlockPkg = pkg
        lastForcedBlockAtMs = now
        runCatching { evaluate() }

        if (shouldForceHomeForHardBlock(pkg, decision, snap)) {
            overlayController.markHomeTransition(pkg, now)
            performGlobalAction(GLOBAL_ACTION_HOME)
            handler.postDelayed({ runCatching { evaluate() } }, 80L)
            handler.postDelayed({ runCatching { evaluate() } }, 180L)
        } else {
            handler.postDelayed({ runCatching { evaluate() } }, 80L)
        }
    }

    private fun hasActiveWork(snap: StoreSnapshot): Boolean {
        val nowLocal = LocalDateTime.now()
        val nowWall = System.currentTimeMillis()
        val nowElapsed = SystemClock.elapsedRealtime()
        val boot = serviceBootCount
        val kidsActive = snap.parentConfig.kidsModeActive ||
            snap.parentConfig.toKidsPolicyConfig().schoolSchedule?.active(nowLocal) == true ||
            snap.parentConfig.toKidsPolicyConfig().bedtimeSchedule?.active(nowLocal) == true
        if (kidsActive) return true
        val timedActive = snap.timedAppBlock?.isActive(nowWall, nowElapsed, boot) == true
        if (timedActive) return true
        if (AppRuntimeState.isShieldTemporarilyPaused && !snap.isStrictActive()) return false
        if (snap.activeMode != null) return true
        if (snap.active != null && snap.active.remainingAt(nowWall, nowElapsed, boot) > 0L) return true
        if (snap.modes.any { it.isScheduledActive(nowLocal) }) return true
        if (Store.isScheduleActive(snap.plans, nowLocal)) return true
        return snap.rules.any { it.blocked || it.limit > 0 || it.pause } ||
            snap.enabledBrowserCategories.isNotEmpty() ||
            snap.legacyDomains.isNotEmpty() ||
            snap.legacyShortsEnabled
    }

    private fun needsContentScanForPkg(pkg: String, snap: StoreSnapshot): Boolean {
        if (pkg in SHORT_VIDEO_PACKAGES) return true
        if (isSupportedBrowser(pkg) || isLikelyBrowserPackage(pkg)) return true
        if (snap.parentConfig.kidsModeActive && pkg == YOUTUBE_PKG) return true
        return false
    }

    private fun scheduleNextTick() {
        handler.removeCallbacks(pulse)
        if (!screenInteractive) return
        val snap = store.snapshot.value
        val nowLocal = LocalDateTime.now()
        val nowWall = System.currentTimeMillis()
        val nowElapsed = SystemClock.elapsedRealtime()
        val boot = serviceBootCount
        val kidsActive = snap.parentConfig.kidsModeActive ||
            snap.parentConfig.toKidsPolicyConfig().schoolSchedule?.active(nowLocal) == true ||
            snap.parentConfig.toKidsPolicyConfig().bedtimeSchedule?.active(nowLocal) == true
        val activeTiming = snap.activeMode != null ||
            (snap.active != null && snap.active.remainingAt(nowWall, nowElapsed, boot) > 0L) ||
            (snap.timedAppBlock?.isActive(nowWall, nowElapsed, boot) == true) ||
            snap.modes.any { it.isScheduledActive(nowLocal) } ||
            Store.isScheduleActive(snap.plans, nowLocal)

        val delayMs = when {
            kidsActive || activeTiming -> ACTIVE_TICK_MS
            hasActiveWork(snap) -> LIMIT_TICK_MS
            else -> return
        }
        handler.postDelayed(pulse, delayMs)
    }

    private fun refreshUsageCacheAsync(nowElapsed: Long) {
        if (!usageRefreshing.compareAndSet(false, true)) return
        serviceScope.launch {
            try {
                val items = withContext(Dispatchers.IO) {
                    UsageTracker.queryTodayUsage(this@FocusAccessibility)
                }
                cachedUsageMs = items.associate { it.pkg to it.ms }
                cachedLaunches = items.associate { it.pkg to it.launches }
                lastUsageRefreshMs = nowElapsed
            } finally {
                usageRefreshing.set(false)
            }
        }
    }

    private data class ObservedWindowBundle(
        val observation: OverlayObservation,
        val primaryContentRoot: AccessibilityNodeInfo?,
        val visiblePanes: List<VisibleAppPane>
    )

    private fun observeCurrentWindows(
        snap: StoreSnapshot,
        nowElapsed: Long
    ): ObservedWindowBundle {
        val activeRoot = runCatching { rootInActiveWindow }.getOrNull()
        val activeRootPkg = activeRoot?.packageName?.toString()?.trim()?.takeIf { it.isNotBlank() }
        val activeWindow = runCatching { activeRoot?.window }.getOrNull()
        val activeWinType = runCatching { activeWindow?.type }.getOrNull()
        val activeWindowId = runCatching { activeRoot?.windowId }.getOrNull()

        val allWindows = runCatching { windows }.getOrNull().orEmpty()
            .sortedByDescending { runCatching { it.layer }.getOrDefault(0) }

        val screenHeightPx = resources.displayMetrics.heightPixels.coerceAtLeast(1)
        val screenWidthPx = resources.displayMetrics.widthPixels.coerceAtLeast(1)
        val keyguardLocked = getSystemService(KeyguardManager::class.java)?.isKeyguardLocked == true
        var topAppWindow: AccessibilityWindowInfo? = null
        var topAppPkg: String? = null
        var ownOverlayVisible = false
        var systemShadeExpanded = keyguardLocked
        val visiblePanes = ArrayList<VisibleAppPane>(4)

        val winRect = Rect()
        var fallbackAppWin: AccessibilityWindowInfo? = null
        var fallbackAppPkg: String? = null
        var hasRootlessAppWindow = false
        var focusedRootlessAppWindow = false
        var rootlessForegroundWindowId: Int? = null
        var topApplicationConfirmed = true
        for (win in allWindows) {
            val type = runCatching { win.type }.getOrDefault(-1)
            // Only query roots for window types that can provide application/system identity.
            if (type != AccessibilityWindowInfo.TYPE_APPLICATION &&
                type != AccessibilityWindowInfo.TYPE_SYSTEM &&
                type != AccessibilityWindowInfo.TYPE_ACCESSIBILITY_OVERLAY) continue
            val winRoot = runCatching { win.root }.getOrNull()
            val winPkg = winRoot?.packageName?.toString()?.trim()?.takeIf { it.isNotBlank() }

            if (type == AccessibilityWindowInfo.TYPE_ACCESSIBILITY_OVERLAY && winPkg == packageName) {
                runCatching { win.getBoundsInScreen(winRect) }
                if (winRect.height() >= (screenHeightPx * 0.32f).toInt() || overlayHandles != null) {
                    ownOverlayVisible = true
                }
            }
            if (type == AccessibilityWindowInfo.TYPE_APPLICATION) {
                if (winPkg == null) {
                    hasRootlessAppWindow = true
                    if (runCatching { win.isFocused || win.isActive }.getOrDefault(false)) {
                        focusedRootlessAppWindow = true
                        if (rootlessForegroundWindowId == null) rootlessForegroundWindowId = win.id
                    }
                } else {
                    val focusedOrActive = runCatching { win.isFocused || win.isActive }.getOrDefault(false)
                    val ignoreOwnBg = winPkg == packageName && !focusedOrActive
                    if (!ignoreOwnBg) {
                        val paneBounds = Rect()
                        runCatching { win.getBoundsInScreen(paneBounds) }
                        if (paneBounds.width() > 0 && paneBounds.height() > 0) {
                            visiblePanes.add(VisibleAppPane(winPkg, win, winRoot, focusedOrActive, paneBounds))
                        } else {
                            visiblePanes.add(
                                VisibleAppPane(winPkg, win, winRoot, focusedOrActive, Rect(0, 0, screenWidthPx, screenHeightPx))
                            )
                        }
                        if (focusedOrActive && topAppPkg == null) {
                            topAppPkg = winPkg
                            topAppWindow = win
                        } else if (fallbackAppPkg == null) {
                            fallbackAppPkg = winPkg
                            fallbackAppWin = win
                        }
                    }
                }
            }
            if (type == AccessibilityWindowInfo.TYPE_SYSTEM) {
                val winTitle = runCatching { win.title?.toString().orEmpty() }.getOrDefault("")
                val looksLikeShadeOrKeyguard = (activeWindowId == win.id && activeWinType == AccessibilityWindowInfo.TYPE_SYSTEM &&
                    (activeRootPkg == "com.android.systemui" || activeRootPkg == "android")) ||
                    winPkg == "com.android.systemui" ||
                    winPkg == "android" ||
                    winTitle.contains("notification", ignoreCase = true) ||
                    winTitle.contains("shade", ignoreCase = true) ||
                    winTitle.contains("statusbar", ignoreCase = true) ||
                    winTitle.contains("keyguard", ignoreCase = true) ||
                    winTitle.contains("bouncer", ignoreCase = true) ||
                    winTitle.contains("quicksettings", ignoreCase = true)
                if (looksLikeShadeOrKeyguard) {
                    runCatching { win.getBoundsInScreen(winRect) }
                    if (WindowEvidencePolicy.suspendsOverlay(
                            isSystemWindow = true,
                            isFocused = runCatching { win.isFocused }.getOrDefault(false),
                            isActive = runCatching { win.isActive }.getOrDefault(false),
                            isActiveRootWindow = activeWinType == AccessibilityWindowInfo.TYPE_SYSTEM && activeWindowId == win.id,
                            systemIdentity = looksLikeShadeOrKeyguard,
                            heightFraction = winRect.height().toFloat() / screenHeightPx
                        )) systemShadeExpanded = true
                }
            }
        }
        if (topAppPkg == null && activeWinType == AccessibilityWindowInfo.TYPE_APPLICATION && activeRootPkg != null && !focusedRootlessAppWindow) {
            val rootPane = visiblePanes.firstOrNull { it.window.id == activeWindowId && it.pkg == activeRootPkg }
            if (rootPane != null) {
                topAppPkg = activeRootPkg
                topAppWindow = rootPane.window
            } else if (activeWindow != null && runCatching { activeWindow.isFocused || activeWindow.isActive }.getOrDefault(false)) {
                // Some OEMs momentarily omit the active window from getWindows(). A typed,
                // focused/active root is still stronger evidence than a cached event package.
                topAppPkg = activeRootPkg
                topAppWindow = activeWindow
            }
        }
        if (focusedRootlessAppWindow && rootlessForegroundWindowId == lastWindowStateId &&
            nowElapsed - lastWindowStateElapsedMs in 0L..500L && !lastWindowStatePkg.isNullOrBlank()) {
            // The event belongs to the exact currently visible rootless foreground window.
            // Use as a restrictive hint, never as proof of permission or app departure.
            topAppPkg = lastWindowStatePkg
            topAppWindow = null
            topApplicationConfirmed = false
        } else if (focusedRootlessAppWindow && topAppPkg != null) {
            topApplicationConfirmed = false
        }
        if (topAppPkg == null && fallbackAppPkg != null && !focusedRootlessAppWindow) {
            topAppPkg = fallbackAppPkg
            topAppWindow = fallbackAppWin
            // Unfocused visible task windows can survive a transition. They are not authorization to dismiss.
            topApplicationConfirmed = false
        }
        if (topAppPkg == null && !systemShadeExpanded && (hasRootlessAppWindow || activeRootPkg == null)) {
            val fallbackPkg = lastWindowStatePkg
            if (fallbackPkg != null && fallbackPkg != packageName && nowElapsed - lastWindowStateElapsedMs in 0L..500L) {
                topAppPkg = fallbackPkg
                topApplicationConfirmed = false
            }
        }
        val recentLaunch = lastWindowStatePkg
        if (!systemShadeExpanded &&
            recentLaunch != null &&
            recentLaunch != packageName &&
            nowElapsed - lastWindowStateElapsedMs in 0L..800L &&
            (topAppPkg == null || (topAppPkg == packageName && !AppRuntimeState.isMainActivityForeground)) &&
            snap.timedAppBlock?.packages?.contains(recentLaunch) == true
        ) {
            topAppPkg = recentLaunch
            topApplicationConfirmed = true
        }

        val focusedWindowType = when {
            systemShadeExpanded -> ObservedWindowType.SYSTEM_SHADE_OR_LOCKSCREEN
            activeWinType == AccessibilityWindowInfo.TYPE_INPUT_METHOD -> ObservedWindowType.INPUT_METHOD
            (activeRootPkg == packageName && activeWinType == AccessibilityWindowInfo.TYPE_ACCESSIBILITY_OVERLAY) ||
                (activeWinType == AccessibilityWindowInfo.TYPE_ACCESSIBILITY_OVERLAY && ownOverlayVisible) -> {
                ObservedWindowType.OWN_ACCESSIBILITY_OVERLAY
            }
            activeRootPkg != null || topAppPkg != null -> ObservedWindowType.APPLICATION
            else -> ObservedWindowType.UNKNOWN
        }

        val obs = OverlayObservation(
            screenInteractive = screenInteractive,
            hasActiveWork = hasActiveWork(snap),
            ownPkg = packageName,
            ownActivityResumed = topApplicationConfirmed && topAppPkg == packageName,
            activeWindowPkg = activeRootPkg.takeIf { activeWinType == AccessibilityWindowInfo.TYPE_APPLICATION ||
                focusedWindowType == ObservedWindowType.OWN_ACCESSIBILITY_OVERLAY ||
                focusedWindowType == ObservedWindowType.SYSTEM_SHADE_OR_LOCKSCREEN },
            topApplicationPkg = topAppPkg,
            focusedWindowType = focusedWindowType,
            systemShadeExpanded = systemShadeExpanded,
            nowElapsedMs = nowElapsed,
            topApplicationConfirmed = topApplicationConfirmed
        )

        val contentRoot = when {
            !topApplicationConfirmed -> null
            activeRoot != null && activeRootPkg == topAppPkg && activeRootPkg != packageName &&
                activeWinType == AccessibilityWindowInfo.TYPE_APPLICATION -> activeRoot
            else -> visiblePanes.firstOrNull { it.window == topAppWindow }?.root
        }
        val primaryPane = visiblePanes.firstOrNull { it.window == topAppWindow }
        val distinctPanes = visiblePanes
            .sortedWith(
                compareByDescending<VisibleAppPane> { it.window == topAppWindow }
                    .thenByDescending { it.bounds.width().toLong() * it.bounds.height() }
            )
            .distinctBy { it.pkg }
            .filter { pane ->
                if (primaryPane == null || pane.window.id == primaryPane.window.id) true
                else {
                    val intersection = Rect(pane.bounds)
                    val overlaps = intersection.intersect(primaryPane.bounds)
                    val area = pane.bounds.width().toLong() * pane.bounds.height()
                    val screenArea = screenWidthPx.toLong() * screenHeightPx
                    // Ignore only overlapping, nearly-full-screen, inactive task windows.
                    // Keep genuine smaller split-screen/PiP surfaces.
                    !(overlaps && !pane.focusedOrActive && area >= screenArea * 9 / 10)
                }
            }
        return ObservedWindowBundle(obs, contentRoot, distinctPanes)
    }

    private fun evaluate() {
        if (!AppRuntimeState.isAccessibilityBound) return
        val snap = store.snapshot.value
        if (!screenInteractive || !hasActiveWork(snap)) {
            lastEvaluatedForegroundPkg = null
            overlayController.onAppLeftOrSessionEnded()
            teardownAllOverlays()
            return
        }
        val nowElapsed = SystemClock.elapsedRealtime()
        val nowWall = System.currentTimeMillis()
        val nowLocal = LocalDateTime.now()
        val boot = serviceBootCount
        val bundle = observeCurrentWindows(snap, nowElapsed)
        AppRuntimeState.isAccessibilityInterrupted = false
        val obs = bundle.observation
        if (obs.topApplicationConfirmed && !obs.topApplicationPkg.isNullOrBlank()) {
            lastEvaluatedForegroundPkg = obs.topApplicationPkg
        }

        val rawModeState = snap.activeMode
        if (rawModeState != null &&
            !rawModeState.clock.stopwatchMode &&
            !rawModeState.clock.paused &&
            rawModeState.clock.remaining(nowWall, nowElapsed, boot) == 0L
        ) {
            store.refreshSnapshotAsync()
        }

        val secondaryBlockedPanes = bundle.visiblePanes.filter { it.pkg != packageName }
        val splitScreenModeWithOwnForeground = obs.ownActivityResumed && secondaryBlockedPanes.isNotEmpty()

        val resolution = overlayController.resolveObservation(obs)
        val candidateTargets: List<Pair<String, VisibleAppPane?>> = when (resolution) {
            is OverlayResolution.TeardownAll -> {
                overlayController.onAppLeftOrSessionEnded()
                teardownAllOverlays()
                return
            }
            is OverlayResolution.HideOwnActivity -> {
                if (!splitScreenModeWithOwnForeground) {
                    overlayController.onAppLeftOrSessionEnded()
                    removeOverlayOnly()
                    removeFloatingPill()
                    return
                }
                secondaryBlockedPanes.map { it.pkg to it }
            }
            is OverlayResolution.HideSystemWindow -> {
                overlayController.onSuspendedBySystemWindow()
                removeOverlayOnly()
                removeFloatingPill()
                return
            }
            is OverlayResolution.HoldTransient,
            is OverlayResolution.IgnoreUnknown -> return
            is OverlayResolution.EvaluateApp -> {
                val ordered = ArrayList<Pair<String, VisibleAppPane?>>(4)
                val primaryPane = bundle.visiblePanes.firstOrNull { it.pkg == resolution.targetPkg }
                ordered.add(resolution.targetPkg to primaryPane)
                for (pane in bundle.visiblePanes) {
                    if (obs.topApplicationConfirmed && pane.pkg != resolution.targetPkg && pane.pkg != packageName) {
                        ordered.add(pane.pkg to pane)
                    }
                }
                ordered
            }
        }

        val rawSession = snap.active
        val legacySession = if (rawSession != null && rawSession.remainingAt(nowWall, nowElapsed, boot) == 0L) {
            store.refreshSnapshotAsync()
            null
        } else {
            rawSession
        }

        val activeModeObj: ModeConfig? = snap.activeMode?.let { am ->
            if (isStandaloneSessionId(am.modeId)) null else snap.modes.firstOrNull { it.id == am.modeId }
        }
        val activeScheduleModes = snap.modes.filter { it.isScheduledActive(nowLocal) }
        val hasLaunchLimits = activeModeObj?.appLaunchLimits?.isNotEmpty() == true ||
            activeScheduleModes.any { it.appLaunchLimits.isNotEmpty() }
        val usageCacheTtlMs = if (hasLaunchLimits) LAUNCH_USAGE_CACHE_MS else USAGE_CACHE_MS

        if (lastUsageRefreshMs == 0L || nowElapsed - lastUsageRefreshMs > usageCacheTtlMs) {
            refreshUsageCacheAsync(nowElapsed)
        }

        val dm = resources.displayMetrics
        val timedBlock = snap.timedAppBlock
        if (candidateTargets.none { (candPkg, _) -> isSupportedBrowser(candPkg) || isLikelyBrowserPackage(candPkg) }) {
            browserTracker.onNonBrowserPackage()
        }
        val evaluatedPanes = candidateTargets.map { (candPkg, candPane) ->
            val bypassUntil = bypassUntilByPkg[candPkg] ?: 0L
            if (bypassUntil in 1..nowElapsed) {
                bypassUntilByPkg.remove(candPkg)
            }
            val candRoot = (if (candPkg == obs.topApplicationPkg) {
                if (obs.topApplicationConfirmed) bundle.primaryContentRoot ?: candPane?.root else null
            } else candPane?.root)?.takeIf { it.packageName?.toString() == candPkg }
            val candDecision = evaluateCandidatePackage(
                snap = snap,
                pkg = candPkg,
                contentRoot = candRoot,
                activeModeObj = activeModeObj,
                activeScheduleModes = activeScheduleModes,
                legacySession = legacySession,
                timedBlock = timedBlock,
                nowWall = nowWall,
                nowElapsed = nowElapsed,
                nowLocal = nowLocal,
                boot = boot
            )
            val bounds = candPane?.bounds ?: Rect(0, 0, dm.widthPixels, dm.heightPixels)
            val slotKey = "pane:$candPkg"
            Triple(
                MultiPaneSlotInput(
                    slotKey = slotKey,
                    pkg = candPkg,
                    restricted = candDecision.action != BlockAction.ALLOW,
                    isFocused = candPane?.focusedOrActive == true || candPkg == obs.topApplicationPkg,
                    bounds = ScreenBounds(bounds.left, bounds.top, bounds.right, bounds.bottom)
                ),
                candDecision,
                candPane?.bounds
            )
        }

        val totalVisiblePanes = bundle.visiblePanes.size +
            if (obs.ownActivityResumed && bundle.visiblePanes.none { it.pkg == packageName }) 1 else 0
        val plannedSlots = MultiPaneOverlayPlanner.plan(
            visibleExternalPanes = evaluatedPanes.map { it.first },
            totalVisibleAppPanes = totalVisiblePanes,
            screenWidthPx = dm.widthPixels.coerceAtLeast(1),
            screenHeightPx = dm.heightPixels.coerceAtLeast(1)
        )
        val firstRestrictedIdx = evaluatedPanes.indexOfFirst { it.first.restricted }
        var selectedPkg = candidateTargets.firstOrNull()?.first ?: return
        var selectedPaneBounds: Rect? = null
        var selectedDecision = PolicyDecision(BlockAction.ALLOW, "allow")
        if (firstRestrictedIdx >= 0) {
            selectedPkg = evaluatedPanes[firstRestrictedIdx].first.pkg
            selectedDecision = evaluatedPanes[firstRestrictedIdx].second
            val firstPlanned = plannedSlots.firstOrNull()
            selectedPaneBounds = firstPlanned?.bounds?.let { Rect(it.left, it.top, it.right, it.bottom) }
        }

        val pkg = selectedPkg
        val decision = selectedDecision
        val uiCtx = LocaleHelper.wrapContext(this)
        val currentLang = store.prefs.getString("lang", LocaleHelper.LANG_SYSTEM).orEmpty()
        val isDarkOverlay = isDarkOverlayTheme(uiCtx)

        if (decision.action == BlockAction.ALLOW) {
            val attached = overlayController.attachedKey
            val holdingContentBlockOnUnconfirmed = attached != null &&
                !obs.topApplicationConfirmed &&
                (obs.topApplicationPkg != attached.pkg || attached.action in CONTENT_RESTRICTION_ACTIONS)
            if (holdingContentBlockOnUnconfirmed) return
            if (overlayController.shouldHoldDuringHomeTransition(pkg, nowElapsed)) {
                if (!windowEvaluationQueued) {
                    windowEvaluationQueued = true
                    handler.postDelayed(windowEvalCoalescer, 390L)
                }
                return
            }
            val ownOverlayActive = obs.focusedWindowType == ObservedWindowType.OWN_ACCESSIBILITY_OVERLAY ||
                (overlayHandles != null && overlayWindowHost?.isAttachedToWindow == true)
            if (overlayController.shouldHoldObscuredContentBlock(decision.action, pkg, ownOverlayActive)) {
                return
            }
            if (pkg == YOUTUBE_PKG && overlayController.attachedKey?.reasonCode?.startsWith("youtube_") == true) {
                ytAllowStreak++
                if (ytAllowStreak < 2) return
            }
            ytAllowStreak = 0
            overlayController.clearHomeTransition()
            overlayController.onAppLeftOrSessionEnded()
            removeOverlayOnly()
            overlayController.clearMindfulCountdown()
            updateFloatingTimerPill(uiCtx, snap, nowWall, nowElapsed, boot)
            recordDiagnostic(nowElapsed, pkg, decision, "Allow", timedBlock, snap)
            return
        }
        ytAllowStreak = 0
        if (overlayController.attachedKey?.pkg != pkg) {
            overlayController.clearHomeTransition()
        }

        removeFloatingPill()
        val newKey = OverlayRestrictionKey(
            pkg = pkg,
            action = decision.action,
            reasonCode = decision.reasonCode,
            modeName = decision.modeName,
            strict = decision.strict,
            enforceWithoutEmergency = decision.enforceWithoutEmergency,
            langTag = "$currentLang|dark=$isDarkOverlay"
        )
        val remainingMs = decision.remainingMs ?: legacySession?.remainingAt(nowWall, nowElapsed, boot)
        val remainingLabel = remainingMs?.let {
            uiCtx.getString(R.string.overlay_remaining_fmt, ((it + 59_999L) / MINUTE_MS).toInt())
        }

        if (overlayHandles != null && overlayWindowHost?.isAttachedToWindow != true) removeOverlayOnly()
        when (val directive = overlayController.nextOverlayDirective(newKey, remainingLabel)) {
            is OverlayActionDirective.Remove -> {
                overlayController.onAppLeftOrSessionEnded()
                removeOverlayOnly()
                recordDiagnostic(nowElapsed, pkg, decision, "Remove", timedBlock, snap)
            }
            is OverlayActionDirective.KeepOrUpdateRemaining -> {
                val existing = overlayHandles
                if (existing != null) {
                    val tierChanged = overlaySizeTierForBounds(lastOverlayPaneBounds) != overlaySizeTierForBounds(selectedPaneBounds)
                    if (tierChanged) {
                        // Layout structure differs between MICRO / COMPACT_SPLIT / FULL; rebuild inside host without leaving tiny PiP UI in full screen.
                        attachOverlayForDirective(uiCtx, pkg, decision, newKey, directive.remainingText ?: remainingLabel, nowElapsed, isDarkOverlay, selectedPaneBounds)
                    } else {
                        if (lastOverlayPaneBounds != selectedPaneBounds) {
                            updatePrimaryOverlayPaneBoundsLocked(selectedPaneBounds)
                        }
                        if (directive.remainingText != overlayController.lastRemainingLabel) {
                            if (newKey.action != BlockAction.MINDFUL_PAUSE && newKey.action != BlockAction.KIDS_YOUTUBE_REDIRECT) {
                                existing.remainingView.text = directive.remainingText.orEmpty()
                                existing.remainingView.visibility =
                                    if (directive.remainingText.isNullOrBlank()) View.GONE else View.VISIBLE
                            }
                            overlayController.onOverlayAttached(newKey, directive.remainingText)
                        }
                    }
                }
                recordDiagnostic(nowElapsed, pkg, decision, "KeepOrUpdateRemaining", timedBlock, snap)
            }
            is OverlayActionDirective.UpdateContentInPlace -> {
                val existing = overlayHandles
                val tierChanged = overlaySizeTierForBounds(lastOverlayPaneBounds) != overlaySizeTierForBounds(selectedPaneBounds)
                if (existing != null && overlayController.attachedKey?.langTag == newKey.langTag && !tierChanged) {
                    if (lastOverlayPaneBounds != selectedPaneBounds) {
                        updatePrimaryOverlayPaneBoundsLocked(selectedPaneBounds)
                    }
                    val reason = localizedReasonFor(uiCtx, decision)
                    val showCustom = snap.parentConfig.ageContext != UserAgeContext.UNDER_18 && !snap.parentConfig.kidsModeActive
                    BlockingOverlay.updateDecisionInPlace(
                        handles = existing,
                        context = uiCtx,
                        reasonText = reason,
                        remainingText = directive.remainingText,
                        showEmergency = !decision.enforceWithoutEmergency,
                        modeName = localizedOverlayMode(uiCtx, decision),
                        showStudyLibrary = canOpenStudyLibrary(pkg, decision.action),
                        reasonCode = decision.reasonCode,
                        strict = decision.strict,
                        darkTheme = isDarkOverlay,
                        customQuote = if (showCustom) snap.customOverlayMessage else "",
                        appName = resolveAppLabel(pkg)
                    )
                    if (overlayController.shouldRecordRestrictionEpisode(newKey)) {
                        store.recordBlockEventAsync(pkg, decision.reasonCode, decision.modeName)
                    }
                    overlayController.onOverlayAttached(directive.key, directive.remainingText)
                } else {
                    if (overlayController.shouldRecordRestrictionEpisode(newKey)) {
                        store.recordBlockEventAsync(pkg, decision.reasonCode, decision.modeName)
                    }
                    attachOverlayForDirective(uiCtx, pkg, decision, newKey, remainingLabel, nowElapsed, isDarkOverlay, selectedPaneBounds)
                }
                recordDiagnostic(nowElapsed, pkg, decision, "UpdateContentInPlace", timedBlock, snap)
            }
            is OverlayActionDirective.ShowNew -> {
                if (overlayController.shouldRecordRestrictionEpisode(newKey)) {
                    store.recordBlockEventAsync(pkg, decision.reasonCode, decision.modeName)
                }
                attachOverlayForDirective(uiCtx, pkg, decision, directive.key, directive.remainingText, nowElapsed, isDarkOverlay, selectedPaneBounds)
                recordDiagnostic(nowElapsed, pkg, decision, "ShowNew", timedBlock, snap)
            }
        }

        val secondaryTargets = plannedSlots.drop(1).mapNotNull { slotTarget ->
            val idx = evaluatedPanes.indexOfFirst { it.first.slotKey == slotTarget.slotKey }
            if (idx < 0) null else Triple(slotTarget, evaluatedPanes[idx].second, currentLang to isDarkOverlay)
        }
        syncSecondaryRestrictedPanes(uiCtx, snap, secondaryTargets)
    }

    private fun recordDiagnostic(
        nowElapsed: Long,
        pkg: String,
        decision: PolicyDecision,
        overlayState: String,
        timedBlock: TimedAppBlock?,
        snap: StoreSnapshot
    ) {
        val (ruleId, ruleSource, expiresAt) = when (decision.reasonCode) {
            "timed_app_block" -> Triple(
                "timed_app_block",
                "TimedAppBlock",
                timedBlock?.clock?.let { it.startWall + it.durationMs }
            )
            "mode_app_blocked" -> Triple(
                snap.activeMode?.modeId ?: "scheduled_mode",
                decision.modeName ?: "Mode",
                snap.activeMode?.clock?.let { it.startWall + it.durationMs }
            )
            "focus_boundary", "schedule_boundary" -> Triple(
                "legacy_focus",
                decision.modeName ?: "Focus",
                null
            )
            else -> Triple(decision.reasonCode, decision.modeName ?: "PolicyEngine", null)
        }
        BlockingDiagnosticLog.record(
            BlockingDiagnosticRecord(
                timestampElapsedMs = nowElapsed,
                foregroundPkg = pkg,
                ruleId = ruleId,
                ruleSource = ruleSource,
                ruleExpiresAtWallMs = expiresAt,
                policyGeneration = snap.revision.toLong(),
                serviceBound = AppRuntimeState.isAccessibilityBound,
                bypassActive = (bypassUntilByPkg[pkg] ?: 0L) > nowElapsed,
                decisionAction = decision.action,
                overlayState = overlayState,
                reasonCode = decision.reasonCode
            )
        )
    }

    private fun buildBasePolicyContext(
        snap: StoreSnapshot,
        pkg: String,
        activeModeObj: ModeConfig?,
        activeScheduleModes: List<ModeConfig>,
        legacySession: Session?,
        timedBlock: TimedAppBlock?,
        nowWall: Long,
        nowElapsed: Long,
        nowLocal: LocalDateTime,
        boot: Int
    ): PolicyContext {
        val legacyRule = snap.rules.firstOrNull { it.pkg == pkg }
        val entitlementSubscribed = !snap.parentConfig.kidsModeActive &&
            snap.parentConfig.ageContext == UserAgeContext.ADULT_18_PLUS &&
            snap.cachedSubscriptionUntilMs > nowWall

        return PolicyContext(
            pkg = pkg,
            ownPkg = packageName,
            protectedPackages = safePackages,
            nowWallMs = nowWall,
            nowElapsedMs = nowElapsed,
            nowLocal = nowLocal,
            currentBoot = boot,
            activeMode = activeModeObj,
            activeClock = snap.activeMode?.clock,
            activeScheduleModes = activeScheduleModes,
            legacySessionActive = legacySession?.kind == "focus",
            legacyScheduleActive = Store.isScheduleActive(snap.plans, nowLocal),
            legacyAllowlistMode = snap.legacyAllowlistMode,
            legacyBlockedApps = snap.rules.filter { it.blocked }.map { it.pkg }.toSet(),
            legacyPauseApps = snap.rules.filter { it.pause }.map { it.pkg }.toSet(),
            legacyAppLimitMin = legacyRule?.limit ?: 0,
            legacyShortsEnabled = snap.legacyShortsEnabled,
            legacyDomains = snap.legacyDomains,
            adultPremiumAuthorized = legacySession?.premium == true && legacySession.kind == "focus",
            entitlementSubscribedAdult = entitlementSubscribed,
            kidsPolicy = snap.parentConfig.toKidsPolicyConfig(),
            kidsExceptionUntilElapsedByPkg = snap.parentExceptionsUntilElapsed,
            emergencyBypassUntilElapsed = bypassUntilByPkg[pkg] ?: 0L,
            pausePassUntilElapsed = pausePassUntilByPkg[pkg] ?: 0L,
            todayUsageMsByPkg = cachedUsageMs,
            todayLaunchesByPkg = cachedLaunches,
            enabledBrowserCategories = snap.enabledBrowserCategories,
            approvedYouTubeItems = snap.youtubeItems,
            blockYouTubeHomeRecommendations = snap.ytBlockHome,
            blockYouTubeComments = snap.ytBlockComments,
            installedUserPackages = cachedInstalledUserPkgs,
            timedAppBlock = timedBlock,
            activeStrict = snap.isStrictActive(),
            policyGeneration = snap.revision.toLong()
        )
    }

    private fun evaluateCandidatePackage(
        snap: StoreSnapshot,
        pkg: String,
        contentRoot: AccessibilityNodeInfo?,
        activeModeObj: ModeConfig?,
        activeScheduleModes: List<ModeConfig>,
        legacySession: Session?,
        timedBlock: TimedAppBlock?,
        nowWall: Long,
        nowElapsed: Long,
        nowLocal: LocalDateTime,
        boot: Int
    ): PolicyDecision {
        val basePolicyCtx = buildBasePolicyContext(
            snap = snap,
            pkg = pkg,
            activeModeObj = activeModeObj,
            activeScheduleModes = activeScheduleModes,
            legacySession = legacySession,
            timedBlock = timedBlock,
            nowWall = nowWall,
            nowElapsed = nowElapsed,
            nowLocal = nowLocal,
            boot = boot
        )
        val preliminary = ModePolicyEngine.evaluate(basePolicyCtx)
        if (preliminary.reasonCode == "safe_package" || preliminary.action == BlockAction.BLOCK_FULL ||
            (pkg == YOUTUBE_PKG && preliminary.action == BlockAction.KIDS_YOUTUBE_REDIRECT)) {
            return preliminary
        }

        val ids = HashSet<String>()
        var browserHost: String? = null
        val browserTitle = ""
        val ytSnippet = StringBuilder()
        val ytChannelMeta = StringBuilder()
        val ytTitleMeta = StringBuilder()

        val isBrowser = isSupportedBrowser(pkg) || isLikelyBrowserPackage(pkg)
        val contentModes = listOfNotNull(activeModeObj) + activeScheduleModes
        val needsVideoContent = when (pkg) {
            YOUTUBE_PKG -> snap.legacyShortsEnabled || contentModes.any { it.blockShorts || it.youtubeStudyOnly }
            "com.instagram.android", "com.facebook.katana" -> snap.legacyShortsEnabled || contentModes.any { it.blockReels }
            else -> false
        }
        if (!isBrowser && contentRoot != null && needsVideoContent) {
            lastContentScanMs = nowElapsed
            val collectYtText = activeModeObj?.youtubeStudyOnly == true ||
                activeScheduleModes.any { it.youtubeStudyOnly }
            val selectedNavTokens = ArrayList<String>(2)
            if (pkg == YOUTUBE_PKG) {
                for (anchor in YouTubeAccessibilityRegistry.FAST_ANCHOR_IDS.filter { it in CRITICAL_YT_ANCHORS }) {
                    val found = runCatching {
                        contentRoot.findAccessibilityNodeInfosByViewId("com.google.android.youtube:id/$anchor")
                    }.getOrNull().orEmpty()
                    if (found.isNotEmpty()) {
                        ids.add("com.google.android.youtube:id/$anchor")
                        if (anchor == "pivot_bar") {
                            collectSelectedPivotNavTokens(found.first(), selectedNavTokens)
                        }
                    }
                }
            }
            var sawCommentsTitle = false
            var sawCommentsControls = false
            scanNodes(contentRoot, maxNodes = 260) { node ->
                val fullId = node.viewIdResourceName
                val simpleId = fullId?.substringAfterLast('/')
                if (fullId != null) {
                    ids.add(fullId)
                }
                val txt = node.text?.toString()?.trim().orEmpty()
                val desc = node.contentDescription?.toString()?.trim().orEmpty()
                if (pkg == YOUTUBE_PKG) {
                    if ((simpleId == "horizontal_title_row" && desc.equals("Comments", ignoreCase = true)) ||
                        (simpleId == "modern_title" && (txt.equals("Comments", ignoreCase = true) || txt.equals("टिप्पणियाँ", ignoreCase = true)))
                    ) {
                        sawCommentsTitle = true
                    }
                    if ((simpleId == "information_button" && desc.contains("comments", ignoreCase = true)) ||
                        simpleId == "close_button" ||
                        (node.isEditable && (txt.contains("comment", ignoreCase = true) || txt.contains("टिप्पणी", ignoreCase = true)))
                    ) {
                        sawCommentsControls = true
                    }
                }
                false
            }
            if (pkg == YOUTUBE_PKG &&
                selectedNavTokens.isNotEmpty() &&
                ids.none {
                    val s = it.substringAfterLast('/')
                    s == "collapsing_header_container" || s == "channel_header" || s == "playlist_header" || s == "tabs_bar_view"
                }
            ) {
                ids.addAll(selectedNavTokens)
            }
            if (sawCommentsTitle && sawCommentsControls) {
                ids.add("yt_comments_sheet_open")
            }
            if (collectYtText && pkg == YOUTUBE_PKG && ytSnippet.length < 420) {
                collectYouTubeStudyMetadata(contentRoot, ids, ytSnippet, ytChannelMeta, ytTitleMeta)
            }
        } else if (isBrowser && needsContentScanForPkg(pkg, snap)) {
            lastContentScanMs = nowElapsed
        }

        val browserObs: BrowserObservationResult? = if (isBrowser) {
            val snapshots = collectSamePkgBrowserWindows(
                pkg = pkg,
                fallbackRoot = contentRoot,
                fallbackTitle = browserTitle,
                fallbackViewIds = ids
            )
            browserTracker.evaluate(
                pkg = pkg,
                samePkgWindows = snapshots,
                nowElapsedMs = nowElapsed
            ).also { bObs ->
                ids.addAll(bObs.mergedViewIds)
                browserHost = bObs.resolvedHost
            }
        } else {
            null
        }

        val policyCtx = basePolicyCtx.copy(
            detectedViewIds = ids,
            detectedBrowserHost = if (isBrowser) browserObs?.resolvedHost else browserHost,
            detectedBrowserTitle = browserObs?.effectiveTitle?.ifBlank { browserTitle } ?: browserTitle,
            browserObservation = browserObs,
            detectedYouTubeText = ytSnippet.toString(),
            detectedYouTubeChannelText = ytChannelMeta.toString(),
            detectedYouTubeTitleText = ytTitleMeta.toString()
        )
        // Missing metadata is not authorization. Do not re-open YouTube during loading or event churn.
        return ModePolicyEngine.evaluate(policyCtx)
    }

    private fun collectSelectedPivotNavTokens(pivotRoot: AccessibilityNodeInfo, out: MutableList<String>) {
        val stack = ArrayDeque<Pair<AccessibilityNodeInfo, Int>>()
        stack.add(pivotRoot to 0)
        var visited = 0
        while (stack.isNotEmpty() && visited++ < 32) {
            val (node, depth) = stack.removeFirst()
            val selected = node.isSelected ||
                (node.contentDescription?.toString()?.contains("selected", ignoreCase = true) == true)
            if (selected && node.isVisibleToUser) {
                val combined = "${node.text?.toString().orEmpty()} ${node.contentDescription?.toString().orEmpty()}".lowercase()
                when {
                    "home" in combined || "होम" in combined || "मुख्य" in combined -> out.add("yt_nav_home_selected")
                    "subscription" in combined || "सदस्य" in combined -> out.add("yt_nav_subscriptions_selected")
                    "explore" in combined || "trending" in combined || "एक्सप्लोर" in combined -> out.add("yt_nav_explore_selected")
                }
            }
            if (depth < 3) {
                val cc = minOf(node.childCount, 8)
                for (i in 0 until cc) {
                    node.getChild(i)?.let { stack.add(it to (depth + 1)) }
                }
            }
        }
    }

    private fun isDarkOverlayTheme(ctx: Context): Boolean {
        val systemDark = (ctx.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
        return AppearanceMode.resolveEffectiveDark(store.appearanceMode(), systemDark)
    }

    private fun attachOverlayForDirective(
        uiCtx: Context,
        pkg: String,
        decision: PolicyDecision,
        key: OverlayRestrictionKey,
        remainingLabel: String?,
        nowElapsed: Long,
        darkTheme: Boolean,
        paneBounds: Rect? = null
    ) {
        when (decision.action) {
            BlockAction.MINDFUL_PAUSE -> showMindfulPauseOverlay(uiCtx, pkg, key, nowElapsed, darkTheme, paneBounds)
            BlockAction.KIDS_YOUTUBE_REDIRECT -> showKidsYouTubeOverlay(uiCtx, pkg, key, darkTheme, paneBounds)
            else -> showDecisionOverlay(uiCtx, pkg, decision, key, remainingLabel, darkTheme, paneBounds)
        }
    }

    private fun canOpenStudyLibrary(pkg: String, action: BlockAction): Boolean {
        if (pkg != YOUTUBE_PKG || action !in setOf(BlockAction.BLOCK_YOUTUBE_NON_STUDY, BlockAction.BLOCK_SHORTS)) return false
        val snap = store.snapshot.value
        val parent = snap.parentConfig.toKidsPolicyConfig()
        val now = LocalDateTime.now()
        if (parent.kidsModeActive || parent.schoolSchedule?.active(now) == true || parent.bedtimeSchedule?.active(now) == true || snap.isStrictActive()) return false
        // Do not offer a study shortcut in another active mode or concurrent strict schedule.
        val active = snap.activeMode?.let { active -> snap.modes.firstOrNull { it.id == active.modeId } }
        return active?.youtubeStudyOnly == true && snap.modes.none { it.strictMode && it.isScheduledActive(now) }
    }

    private fun localizedOverlayMode(ctx: Context, decision: PolicyDecision): String? =
        decision.modeName?.let { name ->
            when (name) {
                "Kids Bedtime" -> ctx.getString(R.string.parent_bedtime_dialog_title)
                "School Schedule" -> ctx.getString(R.string.parent_school_dialog_title)
                "Kids Mode" -> ctx.getString(R.string.mode_title_kids)
                else -> store.snapshot.value.modes.firstOrNull { it.name == name }
                    ?.let { LocaleHelper.localizedModeName(ctx, it) } ?: name
            }
        }

    private fun resolveAppLabel(pkg: String): String {
        appLabelCache.get(pkg)?.let { return it }
        val resolved = runCatching {
            val info = packageManager.getApplicationInfo(pkg, 0)
            packageManager.getApplicationLabel(info).toString()
        }.getOrDefault("")
        if (resolved.isNotBlank()) appLabelCache.put(pkg, resolved)
        return resolved
    }

    private fun resolveAppIcon(pkg: String): Drawable? {
        appIconCache.get(pkg)?.let { return it }
        val icon = runCatching { packageManager.getApplicationIcon(pkg) }.getOrNull() ?: return null
        appIconCache.put(pkg, icon)
        return icon
    }

    private fun prewarmBlockedAppCachesAsync(snap: StoreSnapshot) {
        val targetPkgs = buildSet {
            snap.rules.forEach { if (it.blocked || it.limit > 0 || it.pause) add(it.pkg) }
            snap.timedAppBlock?.packages?.let { addAll(it) }
            snap.activeMode?.let { am ->
                snap.modes.firstOrNull { it.id == am.modeId }?.apps?.let { addAll(it) }
            }
            snap.modes.filter { it.favorite && !it.futureScoped }.forEach { addAll(it.apps) }
            add(YOUTUBE_PKG)
            add("com.instagram.android")
        }.take(24).toSet()
        if (targetPkgs == lastWarmedPackages) return
        lastWarmedPackages = targetPkgs
        serviceScope.launch(Dispatchers.IO) {
            for (pkg in targetPkgs) {
                if (appLabelCache.get(pkg) == null) resolveAppLabel(pkg)
                if (appIconCache.get(pkg) == null) resolveAppIcon(pkg)
            }
        }
    }

    private fun formatPillDuration(ms: Long, isStopwatch: Boolean = false): String {
        val totalSec = ((ms + if (isStopwatch) 0L else 999L) / 1000L).coerceAtLeast(0L)
        val hours = totalSec / 3600L
        val mins = (totalSec % 3600L) / 60L
        val secs = totalSec % 60L
        return if (hours > 0L) {
            "%d:%02d:%02d".format(hours, mins, secs)
        } else {
            "%02d:%02d".format(mins, secs)
        }
    }

    private fun clampFloatingPillToScreen() {
        val pill = floatingPill ?: return
        val params = floatingPillParams ?: return
        val wm = getSystemService(WindowManager::class.java) ?: return
        val dm = resources.displayMetrics
        val margin = (14 * dm.density).toInt()
        val topSafe = (48 * dm.density).toInt()
        val bottomSafe = (72 * dm.density).toInt()
        val pillW = pill.root.width.takeIf { it > 0 } ?: (160 * dm.density).toInt()
        val pillH = pill.root.height.takeIf { it > 0 } ?: (48 * dm.density).toInt()
        val clamped = FloatingPillBoundsPolicy.clamp(
            x = params.x,
            y = params.y,
            screenWidthPx = dm.widthPixels,
            screenHeightPx = dm.heightPixels,
            pillWidthPx = pillW,
            pillHeightPx = pillH,
            marginPx = margin,
            topSafePx = topSafe,
            bottomSafePx = bottomSafe
        )
        params.x = clamped.x
        params.y = clamped.y
        runCatching { wm.updateViewLayout(pill.root, params) }
    }

    private fun updateFloatingTimerPill(uiCtx: Context, snap: StoreSnapshot, nowWall: Long, nowElapsed: Long, boot: Int) {
        val activeSessionKey = snap.activeSessionId
        if (!snap.floatingTimerEnabled ||
            snap.parentConfig.kidsModeActive ||
            (activeSessionKey != null && AppRuntimeState.floatingPillHiddenSessionId == activeSessionKey)
        ) {
            removeFloatingPill()
            return
        }
        val activeState = snap.activeMode
        val legacy = snap.active
        val pillText = when {
            activeState != null -> {
                val ms = if (activeState.clock.stopwatchMode) {
                    activeState.clock.elapsed(nowWall, nowElapsed, boot)
                } else {
                    activeState.clock.remaining(nowWall, nowElapsed, boot)
                }
                val modeObj = if (isStandaloneSessionId(activeState.modeId)) null else snap.modes.firstOrNull { it.id == activeState.modeId }
                val label = LocaleHelper.resolveActiveLabel(uiCtx, activeState, modeObj)?.take(12) ?: when {
                    activeState.clock.stopwatchMode -> uiCtx.getString(R.string.focus_stopwatch_title).take(12)
                    else -> activeState.subject.ifBlank { uiCtx.getString(R.string.focus_session_label_default) }.take(12)
                }
                val prefix = if (activeState.clock.paused) "\u23F8 " else ""
                "$prefix$label ${formatPillDuration(ms, isStopwatch = activeState.clock.stopwatchMode)}"
            }
            legacy != null && legacy.kind == "focus" -> {
                val ms = legacy.remaining(this)
                "${legacy.subject.take(10)} ${formatPillDuration(ms)}"
            }
            else -> null
        }

        if (pillText == null) {
            removeFloatingPill()
            return
        }

        val dm = resources.displayMetrics
        val margin = (14 * dm.density).toInt()
        val topSafe = (48 * dm.density).toInt()
        val bottomSafe = (72 * dm.density).toInt()
        val defaultX = (20 * dm.density).toInt()
        val defaultY = (56 * dm.density).toInt()
        val wm = getSystemService(WindowManager::class.java) ?: return

        val currentPill = floatingPill
        val currentParams = floatingPillParams
        if (currentPill != null && currentParams != null) {
            currentPill.labelView.text = pillText
            currentPill.labelView.contentDescription = pillText
            if (!floatingPillDragging && !store.prefs.contains("floating_x") &&
                (currentParams.x != defaultX || currentParams.y != defaultY)
            ) {
                currentParams.x = defaultX
                currentParams.y = defaultY
                runCatching { wm.updateViewLayout(currentPill.root, currentParams) }
            }
            return
        }

        val initClamped = FloatingPillBoundsPolicy.clamp(
            x = store.prefs.getInt("floating_x", defaultX),
            y = store.prefs.getInt("floating_y", defaultY),
            screenWidthPx = dm.widthPixels,
            screenHeightPx = dm.heightPixels,
            pillWidthPx = (160 * dm.density).toInt(),
            pillHeightPx = (48 * dm.density).toInt(),
            marginPx = margin,
            topSafePx = topSafe,
            bottomSafePx = bottomSafe
        )
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.RIGHT
            windowAnimations = 0
            x = initClamped.x
            y = initClamped.y
        }

        lateinit var handles: FloatingPillHandles
        handles = BlockingOverlay.buildFloatingPill(
            context = uiCtx,
            labelText = pillText,
            onDragDelta = { dx, dy ->
                floatingPillDragging = true
                val curDm = resources.displayMetrics
                val nextClamped = FloatingPillBoundsPolicy.clamp(
                    x = params.x - dx,
                    y = params.y + dy,
                    screenWidthPx = curDm.widthPixels,
                    screenHeightPx = curDm.heightPixels,
                    pillWidthPx = handles.root.width.takeIf { it > 0 } ?: (160 * curDm.density).toInt(),
                    pillHeightPx = handles.root.height.takeIf { it > 0 } ?: (48 * curDm.density).toInt(),
                    marginPx = margin,
                    topSafePx = topSafe,
                    bottomSafePx = bottomSafe
                )
                params.x = nextClamped.x
                params.y = nextClamped.y
                runCatching { wm.updateViewLayout(handles.root, params) }
            },
            onDragFinished = {
                floatingPillDragging = false
                store.prefs.edit {
                    putInt("floating_x", params.x)
                    putInt("floating_y", params.y)
                }
            },
            onTap = {
                startActivity(
                    Intent(this@FocusAccessibility, MainActivity::class.java).apply {
                        putExtra("open_tab", 1)
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                    }
                )
            },
            onHide = {
                AppRuntimeState.floatingPillHiddenSessionId = activeSessionKey
                removeFloatingPill()
            }
        )
        runCatching { wm.addView(handles.root, params) }
            .onSuccess {
                floatingPill = handles
                floatingPillParams = params
            }
    }

    private fun removeFloatingPill() {
        floatingPill?.let { h ->
            runCatching { getSystemService(WindowManager::class.java)?.removeViewImmediate(h.root) }
        }
        floatingPill = null
        floatingPillParams = null
        floatingPillDragging = false
    }

    private fun showDecisionOverlay(
        uiCtx: Context,
        pkg: String,
        decision: PolicyDecision,
        key: OverlayRestrictionKey,
        remainingLabel: String?,
        darkTheme: Boolean,
        paneBounds: Rect? = null
    ) {
        val reason = localizedReasonFor(uiCtx, decision)
        val appLabel = resolveAppLabel(pkg)
        val snap = store.snapshot.value
        val customQuote = if (snap.parentConfig.ageContext != UserAgeContext.UNDER_18 && !snap.parentConfig.kidsModeActive) {
            snap.customOverlayMessage
        } else {
            ""
        }

        val handles = BlockingOverlay.build(
            context = uiCtx,
            appName = appLabel,
            reasonText = reason,
            remainingText = remainingLabel,
            showEmergency = !decision.enforceWithoutEmergency,
            reduceMotion = isReducedMotion(),
            darkTheme = darkTheme,
            onReturnHome = { navigateHomeFromBlockedApp() },
            onEmergency = {
                val current = overlayController.attachedKey
                val parent = store.snapshot.value.parentConfig.toKidsPolicyConfig()
                val nowLocal = LocalDateTime.now()
                if (current?.pkg == pkg && !current.enforceWithoutEmergency && !parent.kidsModeActive &&
                    parent.schoolSchedule?.active(nowLocal) != true && parent.bedtimeSchedule?.active(nowLocal) != true) {
                    bypassUntilByPkg[pkg] = SystemClock.elapsedRealtime() + EMERGENCY_BYPASS_MS
                    removeOverlayOnly()
                }
            },
            onOpenSettings = {
                startActivity(
                    Intent(this@FocusAccessibility, MainActivity::class.java).apply {
                        if (overlayController.attachedKey?.enforceWithoutEmergency == true) {
                            putExtra("open_tab", 4)
                        }
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                    }
                )
            },
            appIcon = resolveAppIcon(pkg),
            modeName = localizedOverlayMode(uiCtx, decision),
            showStudyLibrary = canOpenStudyLibrary(pkg, decision.action),
            onOpenStudyLibrary = {
                val current = overlayController.attachedKey
                if (current != null && canOpenStudyLibrary(current.pkg, current.action)) {
                    runCatching { startActivity(Intent(this@FocusAccessibility, MainActivity::class.java).putExtra("open_tab", 5).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)) }
                }
            },
            reasonCode = decision.reasonCode,
            strict = decision.strict,
            customQuote = customQuote,
            paneWidthPx = paneBounds?.width() ?: 0,
            paneHeightPx = paneBounds?.height() ?: 0
        )
        attachOverlay(handles, key, remainingLabel, darkTheme, paneBounds)
    }

    private fun showKidsYouTubeOverlay(
        uiCtx: Context,
        pkg: String,
        key: OverlayRestrictionKey,
        darkTheme: Boolean,
        paneBounds: Rect? = null
    ) {
        val parent = store.snapshot.value.parentConfig
        val launchYtKids = if (parent.allowYouTubeKids && parent.youtubeKidsGuidedDone) packageManager.getLaunchIntentForPackage(YOUTUBE_KIDS_PKG) else null
        val handles = BlockingOverlay.buildKidsYouTubeRedirect(
            context = uiCtx,
            ytKidsInstalled = launchYtKids != null,
            reduceMotion = isReducedMotion(),
            darkTheme = darkTheme,
            onOpenYouTubeKids = {
                val current = store.snapshot.value.parentConfig
                val intent = if (current.allowYouTubeKids && current.youtubeKidsGuidedDone) packageManager.getLaunchIntentForPackage(YOUTUBE_KIDS_PKG) else null
                if (intent != null) runCatching { startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                else runCatching { startActivity(Intent(this@FocusAccessibility, MainActivity::class.java).putExtra("open_tab", 4).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)) }
            },
            onOpenParentArea = {
                startActivity(
                    Intent(this@FocusAccessibility, MainActivity::class.java).apply {
                        putExtra("open_tab", 4)
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                    }
                )
            },
            onReturnHome = {
                navigateHomeFromBlockedApp()
            },
            paneWidthPx = paneBounds?.width() ?: 0,
            paneHeightPx = paneBounds?.height() ?: 0
        )
        attachOverlay(handles, key, null, darkTheme, paneBounds)
    }

    private fun showMindfulPauseOverlay(
        uiCtx: Context,
        pkg: String,
        key: OverlayRestrictionKey,
        nowElapsed: Long,
        darkTheme: Boolean,
        paneBounds: Rect? = null
    ) {
        val deadlineElapsed = overlayController.getOrInitMindfulDeadline(pkg, nowElapsed, MINDFUL_PAUSE_DURATION_MS)
        val appLabel = resolveAppLabel(pkg)

        val handles = BlockingOverlay.buildMindfulPause(
            context = uiCtx,
            appName = appLabel,
            deadlineElapsedMs = deadlineElapsed,
            reduceMotion = isReducedMotion(),
            darkTheme = darkTheme,
            onReturnHome = {
                navigateHomeFromBlockedApp()
            },
            onContinue = {
                pausePassUntilByPkg[pkg] = SystemClock.elapsedRealtime() + PAUSE_PASS_MS
                overlayController.clearMindfulCountdown()
                removeOverlayOnly()
            },
            paneWidthPx = paneBounds?.width() ?: 0,
            paneHeightPx = paneBounds?.height() ?: 0
        )
        attachOverlay(handles, key, null, darkTheme, paneBounds)
    }

    private fun localizedReasonFor(uiCtx: Context, decision: PolicyDecision): String {
        val base = when (decision.reasonCode) {
            "daily_limit_reached", "kids_app_limit" -> uiCtx.getString(R.string.reason_daily_limit)
            "launch_limit_reached" -> uiCtx.getString(R.string.reason_launch_limit)
            "shorts_blocked" -> uiCtx.getString(R.string.reason_shorts)
            "reels_blocked" -> uiCtx.getString(R.string.reason_reels)
            "safe_browsing_blocked", "kids_safe_browsing" -> uiCtx.getString(R.string.reason_safe_browsing)
            "unsupported_browser" -> uiCtx.getString(R.string.reason_unsupported_browser)
            "website_unverified" -> uiCtx.getString(R.string.reason_website_unverified)
            "website_blocked" -> uiCtx.getString(R.string.reason_website)
            "kids_youtube_setup_required" -> uiCtx.getString(R.string.kids_setup_required)
            "youtube_comments_blocked" -> uiCtx.getString(R.string.reason_yt_comments)
            "youtube_home_blocked" -> uiCtx.getString(R.string.reason_yt_home)
            "youtube_no_approved_items" -> uiCtx.getString(R.string.reason_yt_no_items)
            "youtube_unapproved_video" -> uiCtx.getString(R.string.reason_yt_unapproved)
            "kids_browser_restricted", "kids_unapproved_app", "kids_schedule_block" -> uiCtx.getString(R.string.reason_kids_mode)
            "timed_app_block" -> uiCtx.getString(R.string.reason_timed_app_block)
            "schedule_boundary" -> uiCtx.getString(R.string.reason_schedule)
            else -> uiCtx.getString(R.string.reason_focus)
        }
        return base
    }

    private fun isReducedMotion(): Boolean {
        if (store.prefs.getBoolean("reduce_motion", false)) return true
        val scale = runCatching {
            Settings.Global.getFloat(contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
        }.getOrDefault(1f)
        return scale <= 0f
    }

    private fun collectSamePkgBrowserWindows(
        pkg: String,
        fallbackRoot: AccessibilityNodeInfo?,
        fallbackTitle: String,
        fallbackViewIds: Set<String>
    ): List<BrowserWindowSnapshot> {
        val matchingWindows = runCatching { windows }.getOrNull().orEmpty()
            .asSequence()
            .filter { win ->
                val type = runCatching { win.type }.getOrDefault(-1)
                type == AccessibilityWindowInfo.TYPE_APPLICATION ||
                    type == AccessibilityWindowInfo.TYPE_SPLIT_SCREEN_DIVIDER
            }
            .sortedByDescending { runCatching { it.layer }.getOrDefault(0) }
            .mapNotNull { win ->
                val root = runCatching { win.root }.getOrNull() ?: return@mapNotNull null
                val winPkg = root.packageName?.toString()?.trim()
                if (winPkg != pkg) return@mapNotNull null
                extractBrowserWindowSnapshot(
                    pkg = pkg,
                    root = root,
                    isFocused = runCatching { win.isFocused || win.isActive }.getOrDefault(false),
                    windowTitle = runCatching { win.title?.toString()?.trim().orEmpty() }.getOrDefault("")
                )
            }
            .toList()

        if (matchingWindows.isNotEmpty()) {
            return matchingWindows
        }
        val root = fallbackRoot ?: return emptyList()
        return listOf(
            extractBrowserWindowSnapshot(
                pkg = pkg,
                root = root,
                isFocused = true,
                windowTitle = fallbackTitle,
                seedIds = fallbackViewIds
            )
        )
    }

    private fun extractBrowserWindowSnapshot(
        pkg: String,
        root: AccessibilityNodeInfo,
        isFocused: Boolean,
        windowTitle: String,
        seedIds: Set<String> = emptySet()
    ): BrowserWindowSnapshot {
        val winIds = LinkedHashSet<String>(seedIds)
        var visibleHost: String? = null
        var urlBarFocused = false
        var rawUrlText = ""

        for (urlViewId in BROWSER_URL_VIEW_IDS) {
            val matchedNodes = runCatching {
                root.findAccessibilityNodeInfosByViewId("${pkg}:id/$urlViewId")
            }.getOrNull().orEmpty()
            for (urlNode in matchedNodes) {
                urlNode.viewIdResourceName?.let { winIds.add(it) }
                if (urlNode.isFocused) {
                    urlBarFocused = true
                }
                val text = urlNode.text?.toString().orEmpty()
                if (rawUrlText.isBlank() && text.isNotBlank()) {
                    rawUrlText = text
                }
                val parsed = extractBrowserHost(text)
                if (parsed != null && visibleHost == null) {
                    visibleHost = parsed
                }
            }
            if (visibleHost != null && matchedNodes.isNotEmpty()) break
        }
        if (visibleHost == null) {
            for (ntpId in BROWSER_NTP_VIEW_IDS) {
                val foundNtp = runCatching {
                    root.findAccessibilityNodeInfosByViewId("${pkg}:id/$ntpId")
                }.getOrNull().orEmpty()
                if (foundNtp.isNotEmpty()) {
                    winIds.add("${pkg}:id/$ntpId")
                    break
                }
            }
        }

        // Shallow metadata scan avoiding WebView page DOM content and password/editable inputs.
        var pageTitle = windowTitle
        val queue = ArrayDeque<AccessibilityNodeInfo>()
        queue.add(root)
        var scanned = 0
        while (queue.isNotEmpty() && scanned++ < 96) {
            val node = queue.removeFirst()
            val cls = node.className?.toString().orEmpty()
            node.viewIdResourceName?.let { winIds.add(it) }
            val simpleId = node.viewIdResourceName?.substringAfterLast('/')
            if (cls.contains("WebView", ignoreCase = true) || node.isPassword) {
                continue
            }
            if (pageTitle.isBlank() &&
                !node.isEditable &&
                simpleId != "education_title" &&
                simpleId != "education_body" &&
                cls.endsWith("TextView")
            ) {
                val txt = node.text?.toString()?.trim().orEmpty()
                val isTabBadgeOnly = txt.length <= 2 && txt.all { it.isDigit() }
                val isOmniboxHint = txt.startsWith("Search or type", ignoreCase = true)
                if (txt.length in 3..80 && !txt.contains("://") && !isTabBadgeOnly && !isOmniboxHint && txt.any { it.isLetter() }) {
                    pageTitle = txt
                }
            }
            val childCount = minOf(node.childCount, 24)
            for (i in 0 until childCount) {
                node.getChild(i)?.let { queue.add(it) }
            }
        }

        return BrowserWindowSnapshot(
            pkg = pkg,
            isFocused = isFocused,
            viewIds = winIds,
            visibleHost = visibleHost,
            urlBarFocused = urlBarFocused,
            rawUrlText = rawUrlText,
            pageTitle = pageTitle
        )
    }

    private fun scanNodes(
        root: AccessibilityNodeInfo,
        maxNodes: Int,
        visit: (AccessibilityNodeInfo) -> Boolean
    ) {
        val queue = ArrayDeque<AccessibilityNodeInfo>()
        queue.add(root)
        var count = 0
        val deadline = SystemClock.elapsedRealtime() + 80L
        while (queue.isNotEmpty() && count++ < maxNodes && SystemClock.elapsedRealtime() < deadline) {
            val node = queue.removeFirst()
            if (visit(node)) return
            val childCount = minOf(node.childCount, 24, (maxNodes - count - queue.size).coerceAtLeast(0))
            for (i in 0 until childCount) {
                if (SystemClock.elapsedRealtime() >= deadline) break
                node.getChild(i)?.let { queue.add(it) }
            }
        }
    }

    /**
     * Collects bounded title/channel metadata for YouTube Study without reading home/related feeds.
     * Supports both legacy resource IDs and YouTube 21.47+ Litho nodes where channel owner labels
     * appear in accessibility descriptions without view resource IDs.
     */
    private fun collectYouTubeStudyMetadata(
        root: AccessibilityNodeInfo,
        ids: Set<String>,
        out: StringBuilder,
        channelOut: StringBuilder,
        titleOut: StringBuilder
    ) {
        fun extractLithoOwner(raw: String): String? {
            val clean = raw.trim()
            if (clean.length < 3) return null
            val lower = clean.lowercase()
            if (lower.startsWith("subscribe to ")) {
                return clean.substring("subscribe to ".length).trimEnd('.').trim().takeIf { it.length >= 2 }
            }
            if (lower.endsWith(", verified")) {
                return clean.substringBeforeLast(", verified").substringBeforeLast(", Verified").trim().takeIf { it.length >= 2 }
            }
            val subIdx = lower.indexOf(" subscribers")
            if (subIdx > 0) {
                val beforeSub = clean.substring(0, subIdx)
                val strippedCount = beforeSub.replace(Regex("\\s+[\\d.,]+[KMBkmb]?$"), "").trim()
                if (strippedCount.length >= 2 && !strippedCount[0].isDigit()) {
                    return strippedCount
                }
            }
            return null
        }

        fun appendFiltered(raw: String?, dest: StringBuilder, maxLen: Int) {
            val clean = raw?.trim().orEmpty()
            if (clean.length !in 2..120 || dest.length >= maxLen) return
            val lower = clean.lowercase()
            if (lower in YT_IGNORED_CHROME_TEXTS || lower.startsWith("search") || lower.endsWith("ago")) return
            dest.append(' ').append(clean)
        }

        fun isRecommendationStopNode(sid: String?, txt: String?, desc: String?): Boolean {
            if (sid in YouTubeAccessibilityRegistry.WATCH_STOP_CONTAINER_IDS) return true
            val dLow = desc?.trim()?.lowercase().orEmpty()
            val tLow = txt?.trim()?.lowercase().orEmpty()
            return dLow.endsWith(" - play video") || dLow.endsWith(" - play short") ||
                tLow == "action menu" || dLow == "action menu"
        }

        fun isAdSectionNode(txt: String?, desc: String?): Boolean {
            val combined = "${txt.orEmpty()} ${desc.orEmpty()}".lowercase()
            return "collapse ad" in combined || combined.startsWith("sponsored") || " · ad " in combined
        }

        fun walkWatchHeader(node: AccessibilityNodeInfo, budget: IntArray): Boolean {
            if (budget[0]++ > 180 || out.length >= 420) return true
            val sid = node.viewIdResourceName?.substringAfterLast('/')
            val txt = node.text?.toString()
            val desc = node.contentDescription?.toString()
            if (isRecommendationStopNode(sid, txt, desc)) return true
            if (isAdSectionNode(txt, desc)) return false
            if (sid == null || sid !in YT_TIME_BAR_IDS) {
                appendFiltered(txt, out, 420)
                appendFiltered(desc, out, 420)
                val lithoOwner = extractLithoOwner(desc.orEmpty()) ?: extractLithoOwner(txt.orEmpty())
                if (lithoOwner != null) {
                    appendFiltered(lithoOwner, channelOut, 300)
                } else {
                    val dest = when (sid) {
                        "owner_text", "channel_name", "channel_title" -> channelOut
                        "video_title", "title" -> titleOut
                        else -> null
                    }
                    if (dest != null) {
                        appendFiltered(txt, dest, 300)
                        appendFiltered(desc, dest, 300)
                    }
                }
            }
            val cc = minOf(node.childCount, 24)
            for (i in 0 until cc) {
                val child = node.getChild(i) ?: continue
                if (walkWatchHeader(child, budget)) return true
            }
            return false
        }

        fun walkChannelHeader(startNode: AccessibilityNodeInfo, isPlaylistHeader: Boolean) {
            val queue = ArrayDeque<AccessibilityNodeInfo>()
            queue.add(startNode)
            var visited = 0
            while (queue.isNotEmpty() && visited++ < 140 && out.length < 420) {
                val node = queue.removeFirst()
                val sid = node.viewIdResourceName?.substringAfterLast('/')
                val txt = node.text?.toString()
                val desc = node.contentDescription?.toString()
                if (isRecommendationStopNode(sid, txt, desc)) break
                if (isAdSectionNode(txt, desc)) continue
                val lithoOwner = extractLithoOwner(desc.orEmpty()) ?: extractLithoOwner(txt.orEmpty())
                if (lithoOwner != null) {
                    appendFiltered(lithoOwner, out, 420)
                    appendFiltered(lithoOwner, channelOut, 300)
                } else {
                    appendFiltered(txt, out, 420)
                    appendFiltered(desc, out, 420)
                    if (sid in setOf("channel_name", "channel_title", "owner_text", "toolbar_title")) {
                        appendFiltered(txt, channelOut, 300)
                        appendFiltered(desc, channelOut, 300)
                    }
                    if (isPlaylistHeader || sid in setOf("playlist_title", "title", "toolbar_title", "collapsing_toolbar")) {
                        appendFiltered(txt, titleOut, 300)
                        appendFiltered(desc, titleOut, 300)
                    }
                }
                val cc = minOf(node.childCount, 30)
                for (i in 0 until cc) {
                    node.getChild(i)?.let { queue.add(it) }
                }
            }
        }

        var matchedHeaderContainer = false
        scanNodes(root, maxNodes = 160) { node ->
            if (out.length >= 420) return@scanNodes true
            val sid = node.viewIdResourceName?.substringAfterLast('/')
            when {
                sid in YouTubeAccessibilityRegistry.WATCH_CONTAINER_IDS -> {
                    matchedHeaderContainer = true
                    walkWatchHeader(node, intArrayOf(0))
                    true
                }
                sid in YouTubeAccessibilityRegistry.CHANNEL_HEADER_CONTAINER_IDS -> {
                    matchedHeaderContainer = true
                    walkChannelHeader(node, isPlaylistHeader = sid == "playlist_header")
                    false
                }
                else -> false
            }
        }
        // YouTube 21.47 Litho channel/playlist pages can omit collapsing_header_container; scan header region BFS cleanly before video feed items.
        if (!matchedHeaderContainer &&
            out.isEmpty() &&
            YouTubeAccessibilityRegistry.classifyYouTubeScreen(ids) == YouTubeScreenState.CHANNEL_OR_PLAYLIST
        ) {
            val isPlaylist = ids.any { val s = it.substringAfterLast('/'); s == "playlist_header" || s == "playlist_list" }
            val queue = ArrayDeque<AccessibilityNodeInfo>()
            queue.add(root)
            var visited = 0
            while (queue.isNotEmpty() && visited++ < 96 && out.length < 420) {
                val node = queue.removeFirst()
                val sid = node.viewIdResourceName?.substringAfterLast('/')
                if (sid == "pivot_bar" || sid == "tabs_bar_view" || sid == "rich_grid_recycler") continue
                val txt = node.text?.toString()
                val desc = node.contentDescription?.toString()
                if (isRecommendationStopNode(sid, txt, desc)) break
                if (isAdSectionNode(txt, desc)) continue
                val lithoOwner = extractLithoOwner(desc.orEmpty()) ?: extractLithoOwner(txt.orEmpty())
                if (lithoOwner != null) {
                    appendFiltered(lithoOwner, out, 420)
                    appendFiltered(lithoOwner, channelOut, 300)
                } else {
                    if (sid in setOf("channel_name", "channel_title", "owner_text", "toolbar_title")) {
                        appendFiltered(txt, out, 420)
                        appendFiltered(desc, out, 420)
                        appendFiltered(txt, channelOut, 300)
                        appendFiltered(desc, channelOut, 300)
                    }
                    if (isPlaylist && sid in setOf("playlist_title", "title", "toolbar_title", "collapsing_toolbar")) {
                        appendFiltered(txt, out, 420)
                        appendFiltered(desc, out, 420)
                        appendFiltered(txt, titleOut, 300)
                        appendFiltered(desc, titleOut, 300)
                    }
                }
                val cc = minOf(node.childCount, 24)
                for (i in 0 until cc) {
                    node.getChild(i)?.let { queue.add(it) }
                }
            }
        }
        // No trusted header means unknown metadata, not permission to scan the feed for matching names.
    }

    private fun attachOverlay(
        handles: OverlayHandles,
        key: OverlayRestrictionKey,
        remainingLabel: String?,
        darkTheme: Boolean = false,
        paneBounds: Rect? = null
    ) {
        val wm = getSystemService(WindowManager::class.java) ?: run {
            handles.haloAnimator?.cancel()
            handles.cleanup()
            return
        }
        val old = overlayHandles
        val currentHost = overlayWindowHost
        if (old != null && currentHost != null && currentHost.isAttachedToWindow) {
            if (lastOverlayPaneBounds != paneBounds) updatePrimaryOverlayPaneBoundsLocked(paneBounds)
            currentHost.setBackgroundColor((if (darkTheme) "#102019" else "#F8F7F2").toColorInt())
            // Add the new opaque child before removing the old one. No WindowManager churn.
            runCatching {
                currentHost.addView(handles.root, android.widget.FrameLayout.LayoutParams(-1, -1))
                currentHost.removeView(old.root)
                old.haloAnimator?.cancel()
                old.cleanup()
                overlayHandles = handles
                overlayController.onOverlayAttached(key, remainingLabel)
                ViewCompat.setAccessibilityPaneTitle(currentHost, key.reasonCode)
                android.util.Log.d("FocusShield", "Overlay content updated in place")
            }.onFailure {
                currentHost.removeView(handles.root)
                handles.haloAnimator?.cancel()
                handles.cleanup()
            }
            return
        }
        if (old != null || currentHost != null) removeOverlayOnly()
        val host = createOverlayHostFrame(handles, key.reasonCode, darkTheme) {
            navigateHomeFromBlockedApp()
        }
        val params = buildOverlayLayoutParams(paneBounds)
        runCatching { wm.addView(host, params) }
            .onSuccess {
                overlayWindowHost = host
                overlayHandles = handles
                lastOverlayPaneBounds = paneBounds?.let { Rect(it) }
                overlayController.onOverlayAttached(key, remainingLabel)
                android.util.Log.d("FocusShield", "Overlay window attached")
            }
            .onFailure {
                handles.haloAnimator?.cancel()
                handles.cleanup()
                lastOverlayPaneBounds = null
                overlayController.onOverlayDetached()
                android.util.Log.w("FocusShield", "Overlay attachment failed")
            }
    }

    private fun createOverlayHostFrame(
        handles: OverlayHandles,
        paneTitle: String,
        darkTheme: Boolean,
        onBack: () -> Unit
    ): android.widget.FrameLayout =
        object : android.widget.FrameLayout(this) {
            override fun dispatchKeyEvent(event: KeyEvent): Boolean {
                if (event.keyCode == KeyEvent.KEYCODE_BACK && event.action == KeyEvent.ACTION_UP && !event.isCanceled) {
                    onBack()
                    return true
                }
                return super.dispatchKeyEvent(event)
            }

            override fun onTouchEvent(event: MotionEvent): Boolean {
                if (event.actionMasked == MotionEvent.ACTION_UP) {
                    performClick()
                }
                return true
            }

            override fun performClick(): Boolean = super.performClick()
        }.apply {
            isClickable = true
            isFocusable = true
            isFocusableInTouchMode = true
            setBackgroundColor((if (darkTheme) "#102019" else "#F8F7F2").toColorInt())
            ViewCompat.setAccessibilityPaneTitle(this, paneTitle)
            addView(handles.root, android.widget.FrameLayout.LayoutParams(-1, -1))
        }

    private fun overlaySizeTierForBounds(bounds: Rect?): Int {
        val dm = resources.displayMetrics
        val density = dm.density.coerceAtLeast(1f)
        val w = if (bounds != null && bounds.width() > 0) bounds.width() else dm.widthPixels
        val h = if (bounds != null && bounds.height() > 0) bounds.height() else dm.heightPixels
        return when {
            w < (240f * density) || h < (240f * density) -> 2 // MICRO
            h < (540f * density) -> 1 // COMPACT_SPLIT
            else -> 0 // FULL
        }
    }

    private fun updatePrimaryOverlayPaneBoundsLocked(nextBounds: Rect?) {
        val host = overlayWindowHost ?: return
        val wm = getSystemService(WindowManager::class.java) ?: return
        val nowPartial = nextBounds != null && nextBounds.width() > 0 && nextBounds.height() > 0
        val effectiveBounds = if (nowPartial) nextBounds else null
        val params = buildOverlayLayoutParams(effectiveBounds)
        runCatching {
            wm.updateViewLayout(host, params)
            lastOverlayPaneBounds = effectiveBounds?.let { Rect(it) }
        }
    }

    private fun buildOverlayLayoutParams(paneBounds: Rect?): WindowManager.LayoutParams =
        if (paneBounds != null && paneBounds.width() > 0 && paneBounds.height() > 0) {
            WindowManager.LayoutParams(
                paneBounds.width(),
                paneBounds.height(),
                WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
                PixelFormat.OPAQUE
            ).apply {
                gravity = Gravity.TOP or Gravity.LEFT
                x = paneBounds.left
                y = paneBounds.top
                windowAnimations = 0
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                }
            }
        } else {
            WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.OPAQUE
            ).apply {
                screenOrientation = ActivityInfo.SCREEN_ORIENTATION_BEHIND
                windowAnimations = 0
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                }
            }
        }

    private fun syncSecondaryRestrictedPanes(
        uiCtx: Context,
        snap: StoreSnapshot,
        targets: List<Triple<com.stillfocus.core.MultiPaneSlotTarget, PolicyDecision, Pair<String, Boolean>>>
    ) {
        val wm = getSystemService(WindowManager::class.java) ?: return
        val wantedKeys = targets.map { it.first.slotKey }.toSet()
        val staleKeys = secondaryPaneSlots.keys.filter { it !in wantedKeys }
        staleKeys.forEach { k ->
            secondaryPaneSlots.remove(k)?.let { slot ->
                runCatching { wm.removeViewImmediate(slot.host) }
                slot.handles.haloAnimator?.cancel()
                slot.handles.cleanup()
                secondaryRecordedEpisodes.remove(k)
            }
        }
        for ((slotTarget, decision, langDark) in targets) {
            val sb = slotTarget.bounds ?: continue
            val paneRect = Rect(sb.left, sb.top, sb.right, sb.bottom)
            if (paneRect.width() <= 0 || paneRect.height() <= 0) continue
            val pkg = slotTarget.pkg
            val (currentLang, isDarkOverlay) = langDark
            val key = OverlayRestrictionKey(
                pkg = pkg,
                action = decision.action,
                reasonCode = decision.reasonCode,
                modeName = decision.modeName,
                strict = decision.strict,
                enforceWithoutEmergency = decision.enforceWithoutEmergency,
                langTag = "$currentLang|dark=$isDarkOverlay"
            )
            val existing = secondaryPaneSlots[slotTarget.slotKey]
            val remainingMs = decision.remainingMs
            val remainingLabel = remainingMs?.let {
                uiCtx.getString(R.string.overlay_remaining_fmt, ((it + 59_999L) / MINUTE_MS).toInt())
            }
            if (existing != null && existing.key == key) {
                if (existing.bounds != paneRect) {
                    runCatching { wm.updateViewLayout(existing.host, buildOverlayLayoutParams(paneRect)) }
                    secondaryPaneSlots[slotTarget.slotKey] = existing.copy(bounds = paneRect)
                }
                continue
            }
            if (existing != null) {
                runCatching { wm.removeViewImmediate(existing.host) }
                existing.handles.haloAnimator?.cancel()
                existing.handles.cleanup()
            }
            val reason = localizedReasonFor(uiCtx, decision)
            val showCustom = snap.parentConfig.ageContext != UserAgeContext.UNDER_18 && !snap.parentConfig.kidsModeActive
            val handles = when (decision.action) {
                BlockAction.MINDFUL_PAUSE -> {
                    val deadlineElapsed = overlayController.getOrInitMindfulDeadline(pkg, SystemClock.elapsedRealtime(), MINDFUL_PAUSE_DURATION_MS)
                    BlockingOverlay.buildMindfulPause(
                        context = uiCtx,
                        appName = resolveAppLabel(pkg),
                        deadlineElapsedMs = deadlineElapsed,
                        reduceMotion = isReducedMotion(),
                        darkTheme = isDarkOverlay,
                        onReturnHome = { navigateHomeFromBlockedApp(pkg) },
                        onContinue = {
                            pausePassUntilByPkg[pkg] = SystemClock.elapsedRealtime() + PAUSE_PASS_MS
                            overlayController.clearMindfulCountdown()
                            syncSecondaryRestrictedPanes(uiCtx, snap, targets.filter { it.first.pkg != pkg })
                            evaluate()
                        },
                        paneWidthPx = paneRect.width(),
                        paneHeightPx = paneRect.height()
                    )
                }
                BlockAction.KIDS_YOUTUBE_REDIRECT -> {
                    val parent = snap.parentConfig
                    val launchYtKids = if (parent.allowYouTubeKids && parent.youtubeKidsGuidedDone) {
                        packageManager.getLaunchIntentForPackage(YOUTUBE_KIDS_PKG)
                    } else null
                    BlockingOverlay.buildKidsYouTubeRedirect(
                        context = uiCtx,
                        ytKidsInstalled = launchYtKids != null,
                        reduceMotion = isReducedMotion(),
                        darkTheme = isDarkOverlay,
                        onOpenYouTubeKids = {
                            val current = store.snapshot.value.parentConfig
                            val intent = if (current.allowYouTubeKids && current.youtubeKidsGuidedDone) {
                                packageManager.getLaunchIntentForPackage(YOUTUBE_KIDS_PKG)
                            } else null
                            if (intent != null) runCatching { startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                            else runCatching {
                                startActivity(
                                    Intent(this@FocusAccessibility, MainActivity::class.java)
                                        .putExtra("open_tab", 4)
                                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                                )
                            }
                        },
                        onOpenParentArea = {
                            startActivity(
                                Intent(this@FocusAccessibility, MainActivity::class.java).apply {
                                    putExtra("open_tab", 4)
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                                }
                            )
                        },
                        onReturnHome = { navigateHomeFromBlockedApp(pkg) },
                        paneWidthPx = paneRect.width(),
                        paneHeightPx = paneRect.height()
                    )
                }
                else -> BlockingOverlay.build(
                    context = uiCtx,
                    appName = resolveAppLabel(pkg),
                    reasonText = reason,
                    remainingText = remainingLabel,
                    showEmergency = !decision.enforceWithoutEmergency,
                    reduceMotion = isReducedMotion(),
                    darkTheme = isDarkOverlay,
                    onReturnHome = { navigateHomeFromBlockedApp(pkg) },
                    onEmergency = {
                        val parent = store.snapshot.value.parentConfig.toKidsPolicyConfig()
                        val nowLocal = LocalDateTime.now()
                        if (!decision.enforceWithoutEmergency && !parent.kidsModeActive &&
                            parent.schoolSchedule?.active(nowLocal) != true && parent.bedtimeSchedule?.active(nowLocal) != true) {
                            bypassUntilByPkg[pkg] = SystemClock.elapsedRealtime() + EMERGENCY_BYPASS_MS
                            evaluate()
                        }
                    },
                    onOpenSettings = {
                        startActivity(
                            Intent(this@FocusAccessibility, MainActivity::class.java).apply {
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                            }
                        )
                    },
                    appIcon = resolveAppIcon(pkg),
                    modeName = localizedOverlayMode(uiCtx, decision),
                    showStudyLibrary = false,
                    onOpenStudyLibrary = {},
                    reasonCode = decision.reasonCode,
                    strict = decision.strict,
                    customQuote = if (showCustom) snap.customOverlayMessage else "",
                    paneWidthPx = paneRect.width(),
                    paneHeightPx = paneRect.height()
                )
            }
            val host = createOverlayHostFrame(handles, key.reasonCode, isDarkOverlay) {
                navigateHomeFromBlockedApp(pkg)
            }
            runCatching { wm.addView(host, buildOverlayLayoutParams(paneRect)) }
                .onSuccess {
                    secondaryPaneSlots[slotTarget.slotKey] = SecondaryPaneSlot(pkg, key, remainingLabel, paneRect, host, handles)
                    if (secondaryRecordedEpisodes.add(slotTarget.slotKey + "|" + pkg + "|" + key.reasonCode)) {
                        store.recordBlockEventAsync(pkg, decision.reasonCode, decision.modeName)
                    }
                }
                .onFailure {
                    handles.haloAnimator?.cancel()
                    handles.cleanup()
                }
        }
    }

    private fun clearSecondaryPaneSlots() {
        val wm = getSystemService(WindowManager::class.java)
        secondaryPaneSlots.values.forEach { slot ->
            if (wm != null) runCatching { wm.removeViewImmediate(slot.host) }
            slot.handles.haloAnimator?.cancel()
            slot.handles.cleanup()
        }
        secondaryPaneSlots.clear()
        secondaryRecordedEpisodes.clear()
    }

    private fun removeOverlayOnly() {
        clearSecondaryPaneSlots()
        val host = overlayWindowHost
        val handles = overlayHandles
        if (host != null) {
            runCatching { getSystemService(WindowManager::class.java)?.removeViewImmediate(host) }
            android.util.Log.d("FocusShield", "Overlay window detached")
        }
        handles?.haloAnimator?.cancel()
        handles?.cleanup?.invoke()
        overlayWindowHost = null
        overlayHandles = null
        lastOverlayPaneBounds = null
        overlayController.onOverlayDetached()
    }

    private fun teardownAllOverlays() {
        removeOverlayOnly()
        removeFloatingPill()
        overlayController.clearMindfulCountdown()
    }

    override fun onInterrupt() {
        AppRuntimeState.isAccessibilityInterrupted = true
        // Android may interrupt feedback without disconnecting the service. Reevaluate instead of
        // tearing down an active restriction. Actual disable/unbind still removes every window.
        if (screenInteractive) {
            handler.removeCallbacks(windowEvalCoalescer)
            windowEvaluationQueued = false
            queueImmediateEvaluation()
        }
    }

    override fun onUnbind(intent: Intent?): Boolean {
        AppRuntimeState.isAccessibilityBound = false
        ytAllowStreak = 0
        stickyBlockedPkg = null
        stickyBlockedUntilMs = 0L
        foregroundWatchdog?.stop()
        cancelYouTubeFastScans()
        handler.removeCallbacks(pulse)
        handler.removeCallbacks(windowEvalCoalescer)
        windowEvaluationQueued = false
        stateCollector?.cancel()
        appsCollector?.cancel()
        runCatching { unregisterReceiver(screenReceiver) }
        overlayController.onAppLeftOrSessionEnded()
        teardownAllOverlays()
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        AppRuntimeState.isAccessibilityBound = false
        stickyBlockedPkg = null
        stickyBlockedUntilMs = 0L
        foregroundWatchdog?.stop()
        foregroundWatchdog = null
        cancelYouTubeFastScans()
        runCatching { unregisterReceiver(screenReceiver) }
        appsCollector?.cancel()
        stateCollector?.cancel()
        serviceScope.cancel()
        handler.removeCallbacksAndMessages(null)
        teardownAllOverlays()
        super.onDestroy()
    }

    private fun navigateHomeFromBlockedApp(blockedPkgOverride: String? = null) {
        val now = SystemClock.elapsedRealtime()
        if (now - lastHomeRequestElapsed < 500L) return
        lastHomeRequestElapsed = now
        val blockedPkg = blockedPkgOverride ?: overlayController.attachedKey?.pkg
        if (!blockedPkg.isNullOrBlank()) {
            overlayController.markHomeTransition(blockedPkg, now)
        }
        val homeDispatched = performGlobalAction(GLOBAL_ACTION_HOME)
        if (!homeDispatched) {
            runCatching {
                startActivity(
                    Intent(Intent.ACTION_MAIN).apply {
                        addCategory(Intent.CATEGORY_HOME)
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED
                    }
                )
            }
            return
        }
        // Fallback for fullscreen OEM game containers (e.g. XBoost) that swallow GLOBAL_ACTION_HOME.
        handler.postDelayed({
            val activePkg = runCatching { observeCurrentWindows(store.snapshot.value, SystemClock.elapsedRealtime()).observation.topApplicationPkg }.getOrNull()
            if (blockedPkg != null && activePkg == blockedPkg && overlayController.attachedKey?.pkg == blockedPkg) {
                runCatching {
                    startActivity(
                        Intent(Intent.ACTION_MAIN).apply {
                            addCategory(Intent.CATEGORY_HOME)
                            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED
                        }
                    )
                }
            }
        }, 120L)
    }

    companion object {
        private val CONTENT_RESTRICTION_ACTIONS = setOf(
            BlockAction.BLOCK_SHORTS,
            BlockAction.BLOCK_REELS,
            BlockAction.BLOCK_YOUTUBE_NON_STUDY,
            BlockAction.BLOCK_BROWSER_DOMAIN,
            BlockAction.BLOCK_BROWSER_UNSAFE
        )
        private const val ACTIVE_TICK_MS = 1200L
        private const val LIMIT_TICK_MS = 3500L
        private const val USAGE_CACHE_MS = 10_000L
        private const val LAUNCH_USAGE_CACHE_MS = 3_000L
        private const val BROWSER_HOST_CACHE_MS = BrowserSessionTracker.DEFAULT_HIDDEN_TOOLBAR_TTL_MS
        private const val CONTENT_SCAN_DEBOUNCE_MS = 150L
        private const val WINDOW_LIST_COALESCE_MS = 16L
        private const val WATCHDOG_INTERVAL_MS = 120L
        private const val AGGRESSIVE_BLOCK_BACKOFF_MS = 350L
        private const val STICKY_BLOCK_WINDOW_MS = 2_500L
        private const val USAGE_PERM_RECHECK_MS = 2_000L
        private const val YT_FAST_SCAN_COOLDOWN_MS = 1_000L
        private const val EMERGENCY_BYPASS_MS = 60_000L
        private const val PAUSE_PASS_MS = 5 * 60_000L
        private const val MINDFUL_PAUSE_DURATION_MS = 5_000L

        private val YT_IGNORED_CHROME_TEXTS = setOf(
            "like", "dislike", "share", "save", "download", "remix", "clip", "thanks", "ask",
            "more actions", "action menu", "show more", "search", "subscribe", "minimized player",
            "video player", "close minimized player", "pause video", "play video"
        )
        private val YT_TIME_BAR_IDS = setOf(
            "watch_while_time_bar_view", "floaty_bar_time_bar_view", "timestamps_container", "time_bar_total_time"
        )

        private val CRITICAL_YT_ANCHORS = setOf(
            "pivot_bar", "rich_grid_recycler", "watch_panel", "watch_list", "next_gen_watch_layout",
            "reel_recycler", "reel_watch_fragment_root", "shorts_player_view_pager", "channel_header", "playlist_header"
        )
        private val SHORT_VIDEO_PACKAGES = setOf(
            "com.instagram.android",
            YOUTUBE_PKG,
            "com.facebook.katana"
        )
    }
}
