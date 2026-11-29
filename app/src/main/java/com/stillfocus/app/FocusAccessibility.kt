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
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import androidx.core.net.toUri
import com.stillfocus.core.BlockAction
import com.stillfocus.core.MINUTE_MS
import com.stillfocus.core.ModeConfig
import com.stillfocus.core.ModePolicyEngine
import com.stillfocus.core.PolicyContext
import com.stillfocus.core.PolicyDecision
import com.stillfocus.core.UserAgeContext
import com.stillfocus.core.YOUTUBE_KIDS_PKG
import com.stillfocus.core.YOUTUBE_PKG
import com.stillfocus.core.extractBrowserHost
import com.stillfocus.core.isLikelyBrowserPackage
import com.stillfocus.core.isSupportedBrowser
import com.stillfocus.core.safePackage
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

    private var stateCollector: Job? = null
    private var overlayHandles: OverlayHandles? = null
    private var floatingPill: TextView? = null
    private var floatingPillParams: WindowManager.LayoutParams? = null
    private var floatingPillDragging = false
    private var blockedPkg = ""
    private var blockedAction: BlockAction? = null
    private var blockedReason = ""
    private var blockedRemainingLabel: String? = null
    private var blockedLang = ""

    private val bypassUntilByPkg = HashMap<String, Long>()
    private val pausePassUntilByPkg = HashMap<String, Long>()
    private var safePackages: Set<String> = emptySet()

    @Volatile
    private var lastUsageRefreshMs = 0L

    @Volatile
    private var cachedUsageMs: Map<String, Long> = emptyMap()

    @Volatile
    private var cachedLaunches: Map<String, Int> = emptyMap()
    private val usageRefreshing = AtomicBoolean(false)

    private var lastContentScanMs = 0L
    private var lastBrowserPkg = ""
    private var cachedBrowserHost: String? = null
    private var cachedBrowserHostAtMs = 0L
    private var lastBrowserTitle = ""
    private var screenInteractive = true

    private val pulse = object : Runnable {
        override fun run() {
            runCatching { evaluate() }.onFailure { removeOverlay(); removeFloatingPill() }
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
                    removeFloatingPill()
                }
                Intent.ACTION_SCREEN_ON, Intent.ACTION_USER_PRESENT -> {
                    screenInteractive = true
                    runCatching { evaluate() }.onFailure { removeOverlay(); removeFloatingPill() }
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
            store.snapshot.collect { snap ->
                syncDnd(snap)
                runCatching { evaluate() }.onFailure { removeOverlay(); removeFloatingPill() }
                scheduleNextTick()
            }
        }
    }

    private fun syncDnd(snap: StoreSnapshot) {
        if (!snap.autoDndEnabled) return
        val mode = snap.activeMode?.let { am -> snap.modes.firstOrNull { it.id == am.modeId } }
        val isPaused = snap.activeMode?.clock?.paused == true
        val shouldDnd = mode?.dndSuggested == true && !isPaused
        DndHelper.applyFocusDnd(this, store, enable = shouldDnd)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null || !screenInteractive) return
        val eventPkg = event.packageName?.toString().orEmpty()
        if (eventPkg == packageName) return

        val snap = store.snapshot.value
        val hasAnyWork = hasActiveWork(snap)
        if (!hasAnyWork) {
            removeOverlay()
            removeFloatingPill()
            return
        }

        val isWindowChange = event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED
        if (!isWindowChange) {
            val now = SystemClock.elapsedRealtime()
            val needsContentScan = needsContentScanForPkg(eventPkg, snap)
            if (!needsContentScan || now - lastContentScanMs < CONTENT_SCAN_DEBOUNCE_MS) {
                return
            }
        }

        runCatching { evaluate() }.onFailure { removeOverlay(); removeFloatingPill() }
    }

    private fun hasActiveWork(snap: StoreSnapshot): Boolean {
        val nowLocal = LocalDateTime.now()
        val kidsActive = snap.parentConfig.kidsModeActive ||
            snap.parentConfig.toKidsPolicyConfig().schoolSchedule?.active(nowLocal) == true ||
            snap.parentConfig.toKidsPolicyConfig().bedtimeSchedule?.active(nowLocal) == true
        if (kidsActive) return true
        if (snap.activeMode != null) return true
        if (snap.active != null && snap.active.remaining(this) > 0L) return true
        if (snap.modes.any { it.isScheduledActive(nowLocal) }) return true
        if (Store.isScheduleActive(snap.plans, nowLocal)) return true
        return snap.rules.any { it.limit > 0 || it.pause } ||
            snap.modes.any { !it.futureScoped && it.enabled && (it.appLimitsMin.isNotEmpty() || it.appLaunchLimits.isNotEmpty() || it.mindfulPauseApps.isNotEmpty()) } ||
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
        val kidsActive = snap.parentConfig.kidsModeActive ||
            snap.parentConfig.toKidsPolicyConfig().schoolSchedule?.active(nowLocal) == true ||
            snap.parentConfig.toKidsPolicyConfig().bedtimeSchedule?.active(nowLocal) == true
        val activeTiming = snap.activeMode != null ||
            (snap.active != null && snap.active.remaining(this) > 0L) ||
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

    private fun evaluate() {
        if (!screenInteractive) {
            removeOverlay()
            removeFloatingPill()
            return
        }
        val snap = store.snapshot.value
        if (!hasActiveWork(snap)) {
            removeOverlay()
            removeFloatingPill()
            return
        }

        val rawSession = snap.active
        val legacySession = if (rawSession != null && rawSession.remaining(this) == 0L) {
            store.refreshSnapshotAsync()
            null
        } else {
            rawSession
        }

        val root = rootInActiveWindow ?: return
        val pkg = root.packageName?.toString().orEmpty()
        if (pkg.isBlank()) return

        if (pkg == packageName || !safePackage(pkg, packageName, safePackages)) {
            removeOverlay()
            removeFloatingPill()
            return
        }

        val nowElapsed = SystemClock.elapsedRealtime()
        val nowWall = System.currentTimeMillis()
        val nowLocal = LocalDateTime.now()
        val boot = bootCount(this)

        val bypassUntil = bypassUntilByPkg[pkg] ?: 0L
        if (bypassUntil in 1..nowElapsed) {
            bypassUntilByPkg.remove(pkg)
        }

        val activeModeObj: ModeConfig? = snap.activeMode?.let { am ->
            snap.modes.firstOrNull { it.id == am.modeId }
        }
        val activeScheduleModes = snap.modes.filter { it.isScheduledActive(nowLocal) }
        val hasLaunchLimits = activeModeObj?.appLaunchLimits?.isNotEmpty() == true ||
            activeScheduleModes.any { it.appLaunchLimits.isNotEmpty() }
        val usageCacheTtlMs = if (hasLaunchLimits) LAUNCH_USAGE_CACHE_MS else USAGE_CACHE_MS

        if (lastUsageRefreshMs == 0L || nowElapsed - lastUsageRefreshMs > usageCacheTtlMs) {
            refreshUsageCacheAsync(nowElapsed)
        }

        val ids = HashSet<String>()
        var browserHost: String? = null
        var browserTitle = ""
        val ytSnippet = StringBuilder()

        val isBrowser = isSupportedBrowser(pkg) || isLikelyBrowserPackage(pkg)
        if (!isBrowser || pkg != lastBrowserPkg) {
            lastBrowserPkg = pkg
            cachedBrowserHost = null
            cachedBrowserHostAtMs = 0L
            lastBrowserTitle = ""
        }

        if (needsContentScanForPkg(pkg, snap)) {
            lastContentScanMs = nowElapsed
            val collectYtText = activeModeObj?.youtubeStudyOnly == true ||
                activeScheduleModes.any { it.youtubeStudyOnly }
            scanNodes(root, maxNodes = 180) { node ->
                val fullId = node.viewIdResourceName
                if (fullId != null) {
                    ids.add(fullId)
                    if (isBrowser && browserHost == null) {
                        val simple = fullId.substringAfterLast('/')
                        if (simple in BROWSER_URL_VIEW_IDS) {
                            browserHost = extractBrowserHost(node.text?.toString().orEmpty())
                        }
                    }
                }
                if (isBrowser && browserTitle.isEmpty()) {
                    val txt = node.text?.toString()?.trim().orEmpty()
                    val isTabBadgeOnly = txt.length <= 2 && txt.all { it.isDigit() }
                    val isOmniboxHint = txt.startsWith("Search or type", ignoreCase = true)
                    if (txt.length in 3..80 && !txt.contains("://") && !isTabBadgeOnly && !isOmniboxHint && txt.any { it.isLetter() }) {
                        browserTitle = txt
                    }
                }
                if (collectYtText && pkg == YOUTUBE_PKG && ytSnippet.length < 350) {
                    val txt = node.text?.toString()?.trim().orEmpty()
                    val desc = node.contentDescription?.toString()?.trim().orEmpty()
                    if (txt.length in 2..60) ytSnippet.append(' ').append(txt)
                    if (desc.length in 2..60) ytSnippet.append(' ').append(desc)
                }
                false
            }
        }

        if (isBrowser) {
            val titleChanged = browserTitle.isNotEmpty() &&
                lastBrowserTitle.isNotEmpty() &&
                !browserTitle.equals(lastBrowserTitle, ignoreCase = true)
            if (browserHost != null) {
                cachedBrowserHost = browserHost
                cachedBrowserHostAtMs = nowElapsed
            } else if (titleChanged) {
                cachedBrowserHost = null
                cachedBrowserHostAtMs = 0L
            } else if (cachedBrowserHost != null && nowElapsed - cachedBrowserHostAtMs <= BROWSER_HOST_CACHE_MS) {
                browserHost = cachedBrowserHost
            }
            if (browserTitle.isNotEmpty()) {
                lastBrowserTitle = browserTitle
            }
        }

        val legacyRule = snap.rules.firstOrNull { it.pkg == pkg }
        val entitlementSubscribed = !snap.parentConfig.kidsModeActive &&
            snap.parentConfig.ageContext == UserAgeContext.ADULT_18_PLUS &&
            snap.cachedSubscriptionUntilMs > nowWall

        val policyCtx = PolicyContext(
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
            emergencyBypassUntilElapsed = bypassUntil,
            pausePassUntilElapsed = pausePassUntilByPkg[pkg] ?: 0L,
            todayUsageMsByPkg = cachedUsageMs,
            todayLaunchesByPkg = cachedLaunches,
            detectedViewIds = ids,
            detectedBrowserHost = browserHost,
            detectedBrowserTitle = browserTitle,
            detectedYouTubeText = ytSnippet.toString(),
            enabledBrowserCategories = snap.enabledBrowserCategories,
            approvedYouTubeItems = snap.youtubeItems,
            blockYouTubeHomeRecommendations = snap.ytBlockHome,
            blockYouTubeComments = snap.ytBlockComments
        )

        val decision = ModePolicyEngine.evaluate(policyCtx)
        val uiCtx = LocaleHelper.wrapContext(this)

        when (decision.action) {
            BlockAction.ALLOW -> {
                removeOverlay()
                updateFloatingTimerPill(uiCtx, snap, nowWall, nowElapsed, boot)
            }
            BlockAction.MINDFUL_PAUSE -> {
                removeFloatingPill()
                showMindfulPauseOverlay(uiCtx, pkg)
            }
            BlockAction.KIDS_YOUTUBE_REDIRECT -> {
                removeFloatingPill()
                showKidsYouTubeOverlay(uiCtx, pkg)
            }
            else -> {
                removeFloatingPill()
                showDecisionOverlay(uiCtx, pkg, decision, legacySession)
            }
        }
    }

    private fun formatPillDuration(ms: Long): String {
        val totalSec = (ms / 1000L).coerceAtLeast(0L)
        val hours = totalSec / 3600L
        val mins = (totalSec % 3600L) / 60L
        val secs = totalSec % 60L
        return if (hours > 0L) {
            "%d:%02d:%02d".format(hours, mins, secs)
        } else {
            "%02d:%02d".format(mins, secs)
        }
    }

    private fun updateFloatingTimerPill(uiCtx: Context, snap: StoreSnapshot, nowWall: Long, nowElapsed: Long, boot: Int) {
        if (!snap.floatingTimerEnabled || snap.parentConfig.kidsModeActive) {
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
                val modeObj = snap.modes.firstOrNull { it.id == activeState.modeId }
                val label = if (modeObj != null) {
                    LocaleHelper.localizedModeName(uiCtx, modeObj).take(12)
                } else {
                    uiCtx.getString(R.string.focus_headline_running).take(12)
                }
                val prefix = if (activeState.clock.paused) "⏸ " else ""
                "$prefix$label ${formatPillDuration(ms)}"
            }
            legacy != null && legacy.kind == "focus" -> {
                val ms = legacy.remaining(this)
                "Focus ${formatPillDuration(ms)}"
            }
            else -> null
        }

        if (pillText == null) {
            removeFloatingPill()
            return
        }

        val defaultX = (16 * resources.displayMetrics.density).toInt()
        val defaultY = (44 * resources.displayMetrics.density).toInt()
        val wm = getSystemService(WindowManager::class.java) ?: return

        val currentPill = floatingPill
        val currentParams = floatingPillParams
        if (currentPill != null && currentParams != null) {
            currentPill.text = pillText
            if (!floatingPillDragging && !store.prefs.contains("floating_x") &&
                (currentParams.x != defaultX || currentParams.y != defaultY)
            ) {
                currentParams.x = defaultX
                currentParams.y = defaultY
                runCatching { wm.updateViewLayout(currentPill, currentParams) }
            }
            return
        }

        val dm = resources.displayMetrics
        val savedX = store.prefs.getInt("floating_x", defaultX).coerceIn(0, (dm.widthPixels - 80).coerceAtLeast(0))
        val savedY = store.prefs.getInt("floating_y", defaultY).coerceIn(0, (dm.heightPixels - 80).coerceAtLeast(0))
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.END
            x = savedX
            y = savedY
        }

        lateinit var pill: TextView
        pill = BlockingOverlay.buildFloatingPill(
            context = uiCtx,
            labelText = pillText,
            onDragDelta = { dx, dy ->
                floatingPillDragging = true
                val maxX = (resources.displayMetrics.widthPixels - pill.width.coerceAtLeast(60)).coerceAtLeast(0)
                val maxY = (resources.displayMetrics.heightPixels - pill.height.coerceAtLeast(40)).coerceAtLeast(0)
                params.x = (params.x - dx).coerceIn(0, maxX)
                params.y = (params.y + dy).coerceIn(0, maxY)
                runCatching { wm.updateViewLayout(pill, params) }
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
                    Intent(this@FocusAccessibility, MainActivity::class.java).addFlags(
                        Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
                    )
                )
            }
        )
        runCatching { wm.addView(pill, params) }
            .onSuccess {
                floatingPill = pill
                floatingPillParams = params
            }
    }

    private fun removeFloatingPill() {
        floatingPill?.let { v ->
            runCatching { getSystemService(WindowManager::class.java)?.removeViewImmediate(v) }
        }
        floatingPill = null
        floatingPillParams = null
        floatingPillDragging = false
    }

    private fun showDecisionOverlay(uiCtx: Context, pkg: String, decision: PolicyDecision, legacySession: Session?) {
        val reason = localizedReasonFor(uiCtx, decision)
        val remainingMs = decision.remainingMs ?: legacySession?.remaining(this)
        val remainingLabel = remainingMs?.let {
            uiCtx.getString(R.string.overlay_remaining_fmt, ((it + 59_999L) / MINUTE_MS).toInt())
        }
        val currentLang = store.prefs.getString("lang", LocaleHelper.LANG_SYSTEM).orEmpty()
        val existing = overlayHandles
        if (existing != null &&
            blockedAction == decision.action &&
            blockedPkg == pkg &&
            blockedReason == reason &&
            blockedLang == currentLang
        ) {
            if (blockedRemainingLabel != remainingLabel) {
                blockedRemainingLabel = remainingLabel
                existing.remainingView.text = remainingLabel.orEmpty()
                existing.remainingView.visibility = if (remainingLabel.isNullOrBlank()) View.GONE else View.VISIBLE
            }
            return
        }

        removeOverlay()
        blockedPkg = pkg
        blockedAction = decision.action
        blockedReason = reason
        blockedRemainingLabel = remainingLabel
        blockedLang = currentLang

        val appLabel = runCatching {
            val info = packageManager.getApplicationInfo(pkg, 0)
            packageManager.getApplicationLabel(info).toString()
        }.getOrDefault("")

        val handles = BlockingOverlay.build(
            context = uiCtx,
            appName = appLabel,
            reasonText = reason,
            remainingText = remainingLabel,
            showEmergency = !decision.enforceWithoutEmergency,
            reduceMotion = isReducedMotion(),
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
                    Intent(this@FocusAccessibility, MainActivity::class.java).apply {
                        if (decision.enforceWithoutEmergency) {
                            putExtra("open_tab", 4)
                        }
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                    }
                )
            }
        )
        attachOverlay(handles)
    }

    private fun showKidsYouTubeOverlay(uiCtx: Context, pkg: String) {
        val currentLang = store.prefs.getString("lang", LocaleHelper.LANG_SYSTEM).orEmpty()
        if (overlayHandles != null && blockedAction == BlockAction.KIDS_YOUTUBE_REDIRECT && blockedPkg == pkg && blockedLang == currentLang) {
            return
        }
        removeOverlay()
        blockedPkg = pkg
        blockedAction = BlockAction.KIDS_YOUTUBE_REDIRECT
        blockedReason = "kids_youtube_redirect"
        blockedRemainingLabel = null
        blockedLang = currentLang

        val launchYtKids = packageManager.getLaunchIntentForPackage(YOUTUBE_KIDS_PKG)
        val handles = BlockingOverlay.buildKidsYouTubeRedirect(
            context = uiCtx,
            ytKidsInstalled = launchYtKids != null,
            reduceMotion = isReducedMotion(),
            onOpenYouTubeKids = {
                removeOverlay()
                val intent = launchYtKids?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    ?: Intent(Intent.ACTION_VIEW, "https://play.google.com/store/apps/details?id=$YOUTUBE_KIDS_PKG".toUri())
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                runCatching { startActivity(intent) }.onFailure { performGlobalAction(GLOBAL_ACTION_HOME) }
            },
            onOpenParentArea = {
                removeOverlay()
                startActivity(
                    Intent(this@FocusAccessibility, MainActivity::class.java).apply {
                        putExtra("open_tab", 4)
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                    }
                )
            },
            onReturnHome = {
                removeOverlay()
                performGlobalAction(GLOBAL_ACTION_HOME)
            }
        )
        attachOverlay(handles)
    }

    private fun showMindfulPauseOverlay(uiCtx: Context, pkg: String) {
        val currentLang = store.prefs.getString("lang", LocaleHelper.LANG_SYSTEM).orEmpty()
        if (overlayHandles != null && blockedAction == BlockAction.MINDFUL_PAUSE && blockedPkg == pkg && blockedLang == currentLang) {
            return
        }
        removeOverlay()
        blockedPkg = pkg
        blockedAction = BlockAction.MINDFUL_PAUSE
        blockedReason = "mindful_pause"
        blockedRemainingLabel = null
        blockedLang = currentLang

        val appLabel = runCatching {
            val info = packageManager.getApplicationInfo(pkg, 0)
            packageManager.getApplicationLabel(info).toString()
        }.getOrDefault("")

        val handles = BlockingOverlay.buildMindfulPause(
            context = uiCtx,
            appName = appLabel,
            reduceMotion = isReducedMotion(),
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

    private fun localizedReasonFor(uiCtx: Context, decision: PolicyDecision): String {
        val base = when (decision.reasonCode) {
            "daily_limit_reached", "kids_app_limit" -> uiCtx.getString(R.string.reason_daily_limit)
            "launch_limit_reached" -> uiCtx.getString(R.string.reason_launch_limit)
            "shorts_blocked" -> uiCtx.getString(R.string.reason_shorts)
            "reels_blocked" -> uiCtx.getString(R.string.reason_reels)
            "safe_browsing_blocked", "kids_safe_browsing" -> uiCtx.getString(R.string.reason_safe_browsing)
            "unsupported_browser" -> uiCtx.getString(R.string.reason_unsupported_browser)
            "website_blocked" -> uiCtx.getString(R.string.reason_website)
            "youtube_comments_blocked" -> uiCtx.getString(R.string.reason_yt_comments)
            "youtube_home_blocked" -> uiCtx.getString(R.string.reason_yt_home)
            "kids_browser_restricted", "kids_unapproved_app", "kids_schedule_block" -> uiCtx.getString(R.string.reason_kids_mode)
            "schedule_boundary" -> uiCtx.getString(R.string.reason_schedule)
            else -> uiCtx.getString(R.string.reason_focus)
        }
        return if (!decision.modeName.isNullOrBlank()) "${decision.modeName} · $base" else base
    }

    private fun isReducedMotion(): Boolean {
        if (store.prefs.getBoolean("reduce_motion", false)) return true
        val scale = runCatching {
            Settings.Global.getFloat(contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
        }.getOrDefault(1f)
        return scale <= 0f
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

    private fun attachOverlay(handles: OverlayHandles) {
        val wm = getSystemService(WindowManager::class.java) ?: run {
            handles.haloAnimator?.cancel()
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
                handles.haloAnimator?.cancel()
                handles.cleanup()
                blockedPkg = ""
                blockedAction = null
                blockedReason = ""
                blockedRemainingLabel = null
                blockedLang = ""
            }
    }

    private fun removeOverlay() {
        overlayHandles?.let { handles ->
            handles.haloAnimator?.cancel()
            handles.cleanup()
            runCatching { getSystemService(WindowManager::class.java)?.removeViewImmediate(handles.root) }
        }
        overlayHandles = null
        blockedPkg = ""
        blockedAction = null
        blockedReason = ""
        blockedRemainingLabel = null
        blockedLang = ""
    }

    override fun onInterrupt() {
        removeOverlay()
        removeFloatingPill()
    }

    override fun onUnbind(intent: Intent?): Boolean {
        removeOverlay()
        removeFloatingPill()
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        runCatching { unregisterReceiver(screenReceiver) }
        stateCollector?.cancel()
        serviceScope.cancel()
        handler.removeCallbacksAndMessages(null)
        removeOverlay()
        removeFloatingPill()
        super.onDestroy()
    }

    companion object {
        private const val ACTIVE_TICK_MS = 1200L
        private const val LIMIT_TICK_MS = 3500L
        private const val USAGE_CACHE_MS = 10_000L
        private const val LAUNCH_USAGE_CACHE_MS = 3_000L
        private const val BROWSER_HOST_CACHE_MS = 15_000L
        private const val CONTENT_SCAN_DEBOUNCE_MS = 350L
        private const val HOME_BYPASS_MS = 1500L
        private const val EMERGENCY_BYPASS_MS = 60_000L
        private const val PAUSE_PASS_MS = 5 * 60_000L

        private val SHORT_VIDEO_PACKAGES = setOf(
            "com.instagram.android",
            YOUTUBE_PKG,
            "com.facebook.katana"
        )

        private val BROWSER_URL_VIEW_IDS = setOf(
            "url_bar",
            "mozac_browser_toolbar_url_view",
            "url_field",
            "location_bar_edit_text",
            "url_bar_text"
        )
    }
}
