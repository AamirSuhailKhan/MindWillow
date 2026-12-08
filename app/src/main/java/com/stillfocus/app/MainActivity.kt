package com.stillfocus.app

import android.Manifest
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
import androidx.lifecycle.lifecycleScope
import com.stillfocus.app.ui.activeProgressFraction
import com.stillfocus.app.ui.premium.PremiumActiveFocusScreen
import com.stillfocus.app.ui.premium.PremiumBottomNav
import com.stillfocus.app.ui.premium.PremiumFocusSetupScreen
import com.stillfocus.app.ui.premium.PremiumHomeScreen
import com.stillfocus.app.ui.premium.PremiumOnboardingScreen
import com.stillfocus.app.ui.premium.PremiumPermissionsScreen
import com.stillfocus.app.ui.premium.PremiumRailNav
import com.stillfocus.app.ui.premium.PremiumSettingsScreen
import com.stillfocus.app.ui.premium.PremiumShieldScreen
import com.stillfocus.app.ui.screens.BlockScreen
import com.stillfocus.app.ui.screens.FocusScreen
import com.stillfocus.app.ui.screens.KidsModeScreen
import com.stillfocus.app.ui.screens.ModesScreen
import com.stillfocus.app.ui.screens.MoreScreen
import com.stillfocus.app.ui.screens.PlanScreen
import com.stillfocus.app.ui.screens.StatsScreen
import com.stillfocus.app.ui.toPremiumHomeUiState
import com.stillfocus.app.ui.toPremiumShieldUiState
import com.stillfocus.app.ui.components.formatClockDuration
import com.stillfocus.app.ui.theme.LocalFocusExtras
import com.stillfocus.app.ui.theme.StillFocusTheme
import com.stillfocus.core.AppearanceMode
import com.stillfocus.core.ModeConfig
import com.stillfocus.core.ResponsiveLayoutPolicy
import com.stillfocus.core.StrictExitProof
import com.stillfocus.core.TransitionResult
import com.stillfocus.core.UserAgeContext
import com.stillfocus.core.isStandaloneSessionId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId

class MainActivity : ComponentActivity() {
    private lateinit var store: Store
    private lateinit var money: Monetization
    private val parentAuth = ParentAuthController()
    private var resumeTick by mutableIntStateOf(0)
    private var externalTabRequest by mutableIntStateOf(-1)

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(LocaleHelper.wrapContext(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        store = Store.get(this)
        AmbientAudioBus.restoreSavedSelection(this)
        money = Monetization(this, store)
        externalTabRequest = intent?.getIntExtra("open_tab", -1) ?: -1
        setContent { StillFocusAppRoot() }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        val requested = intent.getIntExtra("open_tab", -1)
        if (requested >= 0) externalTabRequest = requested
    }

    override fun onResume() {
        super.onResume()
        resumeTick++
        if (::store.isInitialized) {
            store.refreshSnapshotAsync(force = false)
            store.refreshAppsAndUsageAsync(force = false)
        }
        if (::money.isInitialized && !money.childSafeIsolated) {
            money.refresh()
        }
    }

    override fun onDestroy() {
        if (!isChangingConfigurations && ::store.isInitialized && !store.snapshot.value.isSessionActive()) {
            AmbientAudioBus.stop(this, clearSavedSelection = false)
        }
        if (::money.isInitialized) money.close()
        super.onDestroy()
    }

    @Composable
    private fun StillFocusAppRoot() {
        var appearanceMode by remember { mutableStateOf(store.appearanceMode()) }
        val systemDark = isSystemInDarkTheme()
        val dark = AppearanceMode.resolveEffectiveDark(appearanceMode, systemDark)
        var reduceMotion by remember { mutableStateOf(store.prefs.getBoolean("reduce_motion", false)) }
        var intro by remember { mutableStateOf(!store.prefs.getBoolean("intro", false)) }
        var goalMinutes by remember { mutableIntStateOf(store.prefs.getInt("goal", 120)) }
        var tab by rememberSaveable { mutableIntStateOf(0) } // 0=Home, 1=Focus, 2=Shield, 3=Plan, 4=Insights
        var shieldSubTab by rememberSaveable { mutableIntStateOf(0) }
        var showSettings by rememberSaveable { mutableStateOf(false) }
        var showAllModes by rememberSaveable { mutableStateOf(false) }
        var showFullFocusStudio by rememberSaveable { mutableStateOf(false) }
        var showFullShieldTools by rememberSaveable { mutableStateOf(false) }
        var showPermissionsScreen by rememberSaveable { mutableStateOf(false) }
        var showFullMoreSettings by rememberSaveable { mutableStateOf(false) }
        var notice by remember { mutableStateOf("") }

        // Hoisted focus setup state so tab switches never wipe selections
        var selectedMinutes by rememberSaveable { mutableIntStateOf(25) }
        var selectedSubject by rememberSaveable { mutableStateOf("General") }
        var strictMode by rememberSaveable { mutableStateOf(false) }
        var advancedMode by rememberSaveable { mutableStateOf(false) }
        var pomodoroCycle by rememberSaveable { mutableStateOf(store.snapshot.value.pomodoroEnabled) }
        var stopwatchMode by rememberSaveable { mutableStateOf(false) }
        var focusIntention by rememberSaveable { mutableStateOf("") }
        var starting by remember { mutableStateOf(false) }
        val activeSound by AmbientAudioBus.selectedMode.collectAsState()
        var handledNaturalFocusId by remember { mutableLongStateOf(store.snapshot.value.lastNaturalFocusEventId) }
        var completedFocusSubject by remember { mutableStateOf<String?>(null) }
        var useDynamicColor by rememberSaveable { mutableStateOf(store.prefs.getBoolean("use_dynamic_color", false)) }
        var accountabilityPartner by remember { mutableStateOf(AccountabilityPartnerStore.get(this@MainActivity)) }
        var showAccountabilityDialog by remember { mutableStateOf(false) }

        fun completedFocusSessionsCount(): Int =
            store.snapshot.value.history.count { session ->
                session.kind == "focus" && session.finished != null
            }

        fun maybePromptReviewAfterCompletion() {
            lifecycleScope.launch {
                ReviewPrompter.maybeAskForReview(
                    activity = this@MainActivity,
                    prefs = store.prefs,
                    completedFocusSessions = completedFocusSessionsCount()
                )
            }
        }

        fun shareLastCompletedFocus() {
            val current = store.snapshot.value
            val last = current.history
                .filter { it.kind == "focus" && it.finished != null }
                .maxByOrNull { it.finished ?: 0L }

            if (last == null) {
                notice = getString(R.string.no_completed_focus_to_share)
                return
            }

            val minutes = (last.actual / 60_000L).toInt().coerceAtLeast(1)
            val subject = last.subject.ifBlank { getString(R.string.focus_session) }
            SessionShareCard.shareTextOnly(
                context = this@MainActivity,
                payload = SessionSharePayload(
                    subject = subject,
                    minutes = minutes,
                    plantName = getString(R.string.share_default_plant_name),
                    streakDays = 0,
                    footerLine = getString(R.string.share_focus_message)
                ),
                chooserTitle = getString(R.string.share_focus)
            )
        }
        val snackbarHostState = remember { SnackbarHostState() }
        val notifDeniedMsg = stringResource(R.string.notif_denied_notice)
        val notifPermLauncher = rememberLauncherForActivityResult(
            ActivityResultContracts.RequestPermission()
        ) { granted ->
            if (!granted) {
                notice = notifDeniedMsg
            }
        }

        fun requestNotificationsIfNeededContextually() {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                !FocusScheduler.hasNotificationPermission(this@MainActivity) &&
                !store.prefs.getBoolean("notif_prompted", false)
            ) {
                store.prefs.edit { putBoolean("notif_prompted", true) }
                notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }

        var tick by remember { mutableLongStateOf(System.currentTimeMillis()) }
        LaunchedEffect(Unit) {
            while (true) {
                tick = System.currentTimeMillis()
                delay(1000L)
            }
        }
        LaunchedEffect(Unit) {
            if (store.prefs.getBoolean("pending_remote_delete_notice", false)) {
                store.prefs.edit { remove("pending_remote_delete_notice") }
                notice = getString(R.string.account_delete_local_done_remote_pending)
            }
        }
        LaunchedEffect(notice) {
            if (notice.isNotBlank()) {
                snackbarHostState.showSnackbar(notice, duration = SnackbarDuration.Short)
                notice = ""
            }
        }

        LaunchedEffect(externalTabRequest) {
            when (externalTabRequest) {
                5 -> {
                    showSettings = false
                    showPermissionsScreen = false
                    tab = 2
                    shieldSubTab = 2
                    showFullShieldTools = true
                    externalTabRequest = -1
                }
                4 -> {
                    showSettings = false
                    showPermissionsScreen = false
                    tab = 2
                    shieldSubTab = 3
                    showFullShieldTools = true
                    externalTabRequest = -1
                }
                1 -> {
                    showSettings = false
                    showPermissionsScreen = false
                    tab = 1
                    externalTabRequest = -1
                }
                0 -> {
                    showSettings = false
                    showPermissionsScreen = false
                    tab = 0
                    externalTabRequest = -1
                }
            }
        }

        DisposableEffect(dark) {
            enableEdgeToEdge(
                statusBarStyle = if (dark) SystemBarStyle.dark(Color.TRANSPARENT)
                else SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
                navigationBarStyle = if (dark) SystemBarStyle.dark(Color.TRANSPARENT)
                else SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
            )
            onDispose {}
        }

        val snap by store.snapshot.collectAsState()
        LaunchedEffect(snap.revision) {
            appearanceMode = store.appearanceMode()
            reduceMotion = store.prefs.getBoolean("reduce_motion", false)
            goalMinutes = store.prefs.getInt("goal", 120)
        }
        val apps by store.installedApps.collectAsState()
        val usageList by store.todayUsage.collectAsState()
        val session = snap.active
        val scheduleNow = remember(tick / 60_000L, snap.revision) {
            LocalDateTime.ofInstant(Instant.ofEpochMilli(tick), ZoneId.systemDefault())
        }
        val kidsPolicy = snap.parentConfig.toKidsPolicyConfig()
        val parentScheduleLocked = kidsPolicy.schoolSchedule?.active(scheduleNow) == true ||
            kidsPolicy.bedtimeSchedule?.active(scheduleNow) == true
        var scheduleAdminUnlocked by rememberSaveable { mutableStateOf(false) }
        LaunchedEffect(parentScheduleLocked, snap.parentConfig.kidsModeActive) {
            if (!parentScheduleLocked || snap.parentConfig.kidsModeActive) {
                scheduleAdminUnlocked = false
            }
        }
        val kidsLocked = snap.parentConfig.kidsModeActive || (parentScheduleLocked && !scheduleAdminUnlocked)
        val systemReduced = remember(resumeTick) {
            runCatching {
                Settings.Global.getFloat(contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) <= 0f
            }.getOrDefault(false)
        }
        val effectiveReduceMotion = reduceMotion || systemReduced

        LaunchedEffect(snap.subjects) {
            if (selectedSubject !in snap.subjects) {
                selectedSubject = snap.subjects.firstOrNull() ?: "General"
            }
        }
        LaunchedEffect(snap.pomodoroEnabled) {
            pomodoroCycle = snap.pomodoroEnabled
        }
        var previousAdultEligible by remember {
            mutableStateOf(!com.stillfocus.core.AdSafetyPolicy.isChildSafeIsolated(snap.parentConfig.ageContext, snap.parentConfig.kidsModeActive))
        }
        LaunchedEffect(snap.parentConfig.ageContext, snap.parentConfig.kidsModeActive) {
            val nowAdultEligible = !com.stillfocus.core.AdSafetyPolicy.isChildSafeIsolated(
                snap.parentConfig.ageContext,
                snap.parentConfig.kidsModeActive
            )
            if (snap.parentConfig.kidsModeActive || com.stillfocus.core.AdSafetyPolicy.shouldResetAdsSession(previousAdultEligible, nowAdultEligible)) {
                parentAuth.lock()
            }
            if (previousAdultEligible != nowAdultEligible) {
                money.onContextSafetyChanged(snap.parentConfig.ageContext, snap.parentConfig.kidsModeActive)
                previousAdultEligible = nowAdultEligible
            }
        }
        LaunchedEffect(snap.lastNaturalFocusEventId) {
            if (snap.lastNaturalFocusEventId > handledNaturalFocusId) {
                handledNaturalFocusId = snap.lastNaturalFocusEventId
                if (!snap.isSessionActive()) {
                    completedFocusSubject = snap.lastNaturalFocusSubject ?: "General"
                    maybePromptReviewAfterCompletion()
                }
            }
        }
        LaunchedEffect(tick) {
            if (snap.isSessionActive() && !snap.isPaused() && !snap.isStopwatch() &&
                snap.effectiveRemainingMs(this@MainActivity, tick) == 0L
            ) {
                store.refreshSnapshotAsync()
            }
        }

        var permPollTick by remember { mutableIntStateOf(0) }
        val permState by produceState(
            initialValue = (AppRuntimeState.lastKnownBlockingEnabled ?: AppRuntimeState.isAccessibilityBound) to
                (AppRuntimeState.lastKnownUsageGranted ?: false),
            resumeTick,
            permPollTick
        ) {
            value = withContext(Dispatchers.IO) {
                val blocking = hasBlocking(this@MainActivity)
                val usage = hasUsage(this@MainActivity)
                AppRuntimeState.lastKnownBlockingEnabled = blocking
                AppRuntimeState.lastKnownUsageGranted = usage
                blocking to usage
            }
        }
        val permitted = permState.first
        val usageAllowed = permState.second
        LaunchedEffect(permitted, usageAllowed, permPollTick) {
            if (!permitted || !usageAllowed) {
                delay(5000L)
                permPollTick++
            }
        }
        val density = LocalDensity.current
        @OptIn(ExperimentalLayoutApi::class)
        val imeVisible = WindowInsets.isImeVisible
        val showChromeNav = !intro && !kidsLocked
        var navOverflowExpanded by remember { mutableStateOf(false) }

        val onSelectNavTab: (Int) -> Unit = { idx ->
            showSettings = false
            showPermissionsScreen = false
            if (idx == 2) {
                shieldSubTab = 0
                showFullShieldTools = false
            }
            if (idx == 0) showAllModes = false
            tab = idx
        }

        StillFocusTheme(
            darkTheme = dark,
            useDynamicColor = useDynamicColor
        ) {
            BoxWithConstraints(Modifier.fillMaxSize()) {
                val layoutSpec = ResponsiveLayoutPolicy.evaluate(
                    widthDp = maxWidth.value.toInt(),
                    fontScale = density.fontScale
                )
                val useAdaptiveNav = layoutSpec.useAdaptiveNavMenu || snap.easyViewEnabled
                val isWideScreen = layoutSpec.useNavigationRail
                Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                bottomBar = {
                    if (showChromeNav && !isWideScreen && !imeVisible) {
                        PremiumBottomNav(
                            selected = tab,
                            useAdaptiveMenu = useAdaptiveNav,
                            overflowExpanded = navOverflowExpanded,
                            onOverflowToggle = { navOverflowExpanded = it },
                            onSelect = onSelectNavTab
                        )
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                ) {
                    if (showChromeNav && isWideScreen) {
                        PremiumRailNav(
                            selected = tab,
                            onSelect = onSelectNavTab
                        )
                        VerticalDivider(color = LocalFocusExtras.current.hairlineBorder, thickness = 1.dp)
                    }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize()
                    ) {
                    if (intro && !kidsLocked) {
                        PremiumOnboardingScreen(
                            onFinish = {
                                store.prefs.edit { putBoolean("intro", true) }
                                intro = false
                            },
                            currentGoalMinutes = goalMinutes,
                            onGoalSelect = {
                                goalMinutes = it
                                store.setPrefIntAsync("goal", it)
                            },
                            currentLang = store.prefs.getString("lang", LocaleHelper.LANG_SYSTEM) ?: LocaleHelper.LANG_SYSTEM,
                            onLanguageSelect = { langCode ->
                                store.prefs.edit { putString("lang", langCode) }
                                recreate()
                            },
                            reduceMotion = effectiveReduceMotion
                        )
                        return@Row
                    }

                    if (kidsLocked) {
                        KidsModeScreen(
                            store = store,
                            snap = snap,
                            apps = apps,
                            usageList = usageList,
                            onNotice = { notice = it },
                            reduceMotion = effectiveReduceMotion,
                            onAuthenticatedExit = {
                                if (snap.parentConfig.kidsModeActive) {
                                    store.updateParentConfigAsync { it.copy(kidsModeActive = false) }
                                    notice = getString(R.string.kids_exited_notice)
                                } else {
                                    parentAuth.markUnlocked()
                                    scheduleAdminUnlocked = true
                                    shieldSubTab = 3
                                    tab = 2
                                }
                            }
                        )
                        return@Row
                    }

                    // Active session mini-strip when browsing other tabs
                    val showMiniStrip = snap.isSessionActive() && tab != 1 && tab != 2 && !showSettings && !showPermissionsScreen && !(tab == 0 && snap.activeMode != null)
                    AnimatedVisibility(visible = showMiniStrip) {
                        val ms = snap.effectiveRemainingMs(this@MainActivity, tick)
                        val secs = ((ms + if (snap.isStopwatch()) 0L else 999L) / 1000L).coerceAtLeast(0L)
                        val activeModeObj = snap.activeMode?.let { am ->
                            if (isStandaloneSessionId(am.modeId)) null else snap.modes.firstOrNull { it.id == am.modeId }
                        }
                        val activeLabel = LocaleHelper.resolveActiveLabel(this@MainActivity, snap.activeMode, activeModeObj)
                        val stripTitle = when {
                            activeLabel != null -> activeLabel
                            snap.isStopwatch() -> {
                                val sub = (snap.activeMode?.subject ?: selectedSubject).let {
                                    if (it == "General") stringResource(R.string.subject_general) else it
                                }
                                "${stringResource(R.string.focus_stopwatch_title)} \u00B7 $sub"
                            }
                            snap.activeMode?.modeId == com.stillfocus.core.STANDALONE_BREAK_ID || session?.kind == "break" -> stringResource(R.string.focus_break_label)
                            snap.activeMode != null -> snap.activeMode!!.subject.let {
                                if (it == "General") stringResource(R.string.subject_general) else it
                            }
                            session != null -> session.subject.let {
                                if (it == "General") stringResource(R.string.subject_general) else it
                            }
                            else -> stringResource(R.string.focus_headline_running)
                        }
                        val pausedSuffix = if (snap.isPaused()) " \u00B7 ${stringResource(R.string.mode_paused_badge)}" else ""
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 6.dp),
                            shape = RoundedCornerShape(18.dp),
                            color = LocalFocusExtras.current.matchaSoft,
                            onClick = { tab = 1 }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "$stripTitle$pausedSuffix \u00B7 ${formatClockDuration(secs)}",
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = stringResource(R.string.nav_focus),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }

                    BackHandler(enabled = showPermissionsScreen) { showPermissionsScreen = false }
                    BackHandler(enabled = showSettings && !showPermissionsScreen) {
                        if (showFullMoreSettings) showFullMoreSettings = false else showSettings = false
                    }
                    BackHandler(enabled = !showSettings && !showPermissionsScreen && tab == 0 && showAllModes) {
                        showAllModes = false
                    }
                    BackHandler(enabled = !showSettings && !showPermissionsScreen && tab == 1 && showFullFocusStudio) {
                        showFullFocusStudio = false
                    }
                    BackHandler(enabled = !showSettings && !showPermissionsScreen && tab == 2 && showFullShieldTools) {
                        showFullShieldTools = false
                    }

                    val targetContentState = when {
                        showPermissionsScreen -> -2
                        showSettings -> -1
                        else -> tab
                    }

                    val startFocusSessionAction: () -> Unit = {
                        val startedMsg = getString(R.string.notice_session_started)
                        val creditsMsg = getString(R.string.notice_insufficient_credits)
                        val failedMsg = getString(R.string.notice_session_failed)
                        requestNotificationsIfNeededContextually()
                        starting = true
                        lifecycleScope.launch {
                            val ok = when {
                                stopwatchMode && !advancedMode -> withContext(Dispatchers.IO) {
                                    store.tryStartStandaloneTimerLocked(
                                        minutes = 180,
                                        subject = selectedSubject,
                                        strict = strictMode,
                                        premium = false,
                                        kind = "focus",
                                        stopwatchMode = true,
                                        intention = focusIntention
                                    ) == TransitionResult.Allowed
                                }
                                !advancedMode -> withContext(Dispatchers.IO) {
                                    store.tryStartStandaloneTimerLocked(
                                        minutes = selectedMinutes,
                                        subject = selectedSubject,
                                        strict = strictMode,
                                        premium = false,
                                        kind = "focus",
                                        stopwatchMode = false,
                                        intention = focusIntention
                                    ) == TransitionResult.Allowed
                                }
                                else -> money.authorizeAndStart(
                                    minutes = selectedMinutes,
                                    subject = selectedSubject,
                                    strict = strictMode,
                                    intention = focusIntention,
                                    stopwatchMode = stopwatchMode && money.premium
                                )
                            }
                            notice = when {
                                ok -> {
                                    if (AmbientAudioBus.selectedMode.value != SoundMode.OFF && !AmbientAudioBus.isPlaying.value) {
                                        AmbientAudioBus.setMode(this@MainActivity, AmbientAudioBus.selectedMode.value)
                                    }
                                    startedMsg
                                }
                                advancedMode -> money.message.ifBlank { creditsMsg }
                                else -> failedMsg
                            }
                            starting = false
                        }
                    }

                    val activateModeAction: (ModeConfig, Boolean, StrictExitProof?, com.stillfocus.core.SessionTemplate?) -> Unit =
                        { mode, replaceConfirmed, proof, tplOverride ->
                            val modeLabel = tplOverride?.name ?: LocaleHelper.localizedModeName(this@MainActivity, mode)
                            val mins = tplOverride?.durationMin ?: mode.durationMin
                            val activatedMsg = getString(R.string.modes_notice_activated_fmt, modeLabel, mins)
                            val kidsNotice = getString(R.string.modes_kids_locked_notice)
                            val emptyAllowNotice = getString(R.string.modes_notice_empty_allowlist)
                            val failedMsg = getString(R.string.notice_session_failed)
                            store.startModeAsync(
                                modeId = mode.id,
                                subject = tplOverride?.subject?.ifBlank { selectedSubject } ?: selectedSubject,
                                durationMinOverride = tplOverride?.durationMin,
                                strictOverride = tplOverride?.strict,
                                replaceActiveConfirmed = replaceConfirmed,
                                strictExitProof = proof,
                                intention = tplOverride?.intention.orEmpty(),
                                sessionLabel = tplOverride?.name.orEmpty()
                            ) { result ->
                                if (result == TransitionResult.Allowed) {
                                    runOnUiThread { requestNotificationsIfNeededContextually() }
                                }
                                notice = when (result) {
                                    TransitionResult.Allowed -> activatedMsg
                                    TransitionResult.RequiresCaregiverPin -> kidsNotice
                                    is TransitionResult.InvalidAllowlist -> emptyAllowNotice
                                    else -> failedMsg
                                }
                            }
                        }

                    val togglePauseResumeAction: () -> Unit = {
                        val handleTransition = { res: TransitionResult ->
                            if (res == TransitionResult.RequiresCaregiverPin) {
                                notice = getString(R.string.modes_kids_locked_notice)
                                shieldSubTab = 3
                                showFullShieldTools = true
                                tab = 2
                            }
                        }
                        if (snap.isPaused()) store.resumeActiveModeAsync(onResult = handleTransition)
                        else store.pauseActiveModeAsync(onResult = handleTransition)
                    }

                    val endSessionAction: (StrictExitProof?) -> Unit = { proof ->
                        store.finishActiveModeAsync(complete = false, strictExitProof = proof) { res ->
                            if (res == TransitionResult.RequiresCaregiverPin) {
                                notice = getString(R.string.modes_kids_locked_notice)
                                shieldSubTab = 3
                                showFullShieldTools = true
                                tab = 2
                            }
                        }
                    }

                    val homeUi = snap.toPremiumHomeUiState(this@MainActivity, tick)
                    val shieldUi = snap.toPremiumShieldUiState(this@MainActivity)

                    AnimatedContent(
                        targetState = targetContentState,
                        modifier = Modifier.weight(1f),
                        transitionSpec = { if (effectiveReduceMotion) androidx.compose.animation.EnterTransition.None togetherWith androidx.compose.animation.ExitTransition.None else fadeIn() togetherWith fadeOut() },
                        label = "mainTabContent"
                    ) { currentTab ->
                        when (currentTab) {
                            -2 -> PremiumPermissionsScreen(
                                accessibilityReady = permitted,
                                usageAccessReady = usageAllowed,
                                notificationReady = FocusScheduler.hasNotificationPermission(this@MainActivity),
                                exactAlarmReady = FocusScheduler.isExactAlarmPermitted(this@MainActivity),
                                onOpenAccessibility = {
                                    runCatching { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
                                },
                                onOpenUsageAccess = {
                                    UsageTracker.openUsageAccessSettings(this@MainActivity)
                                },
                                onOpenNotifications = {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                        !FocusScheduler.hasNotificationPermission(this@MainActivity) &&
                                        !store.prefs.getBoolean("notif_prompted", false)
                                    ) {
                                        requestNotificationsIfNeededContextually()
                                    } else {
                                        val notifIntent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                                            putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
                                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        }
                                        runCatching { startActivity(notifIntent) }
                                    }
                                },
                                onOpenExactAlarm = {
                                    FocusScheduler.openExactAlarmSettings(this@MainActivity)
                                },
                                onBack = { showPermissionsScreen = false }
                            )

                            -1 -> if (!showFullMoreSettings) {
                                PremiumSettingsScreen(
                                    simpleView = snap.easyViewEnabled,
                                    reduceMotion = reduceMotion,
                                    darkModeLabel = when (appearanceMode) {
                                        AppearanceMode.SYSTEM -> stringResource(R.string.appearance_system)
                                        AppearanceMode.LIGHT -> stringResource(R.string.appearance_light)
                                        AppearanceMode.DARK -> stringResource(R.string.appearance_dark)
                                    },
                                    useDynamicColor = useDynamicColor,
                                    accountabilityPartnerName = accountabilityPartner?.name,
                                    onSimpleViewChange = { enabled ->
                                        store.setPrefBooleanAsync("easy_mode", enabled)
                                    },
                                    onReduceMotionChange = { enabled ->
                                        reduceMotion = enabled
                                        store.setPrefBooleanAsync("reduce_motion", enabled)
                                    },
                                    onDynamicColorChange = { enabled ->
                                        useDynamicColor = enabled
                                        store.prefs.edit { putBoolean("use_dynamic_color", enabled) }
                                    },
                                    onAccountabilityClick = {
                                        showAccountabilityDialog = true
                                    },
                                    onAppearanceClick = { showFullMoreSettings = true },
                                    onBackupClick = { showFullMoreSettings = true },
                                    onParentControlsClick = {
                                        showSettings = false
                                        shieldSubTab = 3
                                        showFullShieldTools = true
                                        tab = 2
                                    },
                                    onSupportClick = { showFullMoreSettings = true },
                                    onOpenAllSettings = {
                                        showFullMoreSettings = true
                                        if (snap.parentConfig.ageContext == UserAgeContext.ADULT_18_PLUS) {
                                            money.connect()
                                        }
                                    },
                                    onBack = { showSettings = false }
                                )
                            } else {
                                MoreScreen(
                                    store = store,
                                    snap = snap,
                                    money = money,
                                    parentAuth = parentAuth,
                                    appearanceMode = appearanceMode,
                                    reduceMotion = reduceMotion,
                                    goalMinutes = goalMinutes,
                                    onAppearanceChange = { mode ->
                                        appearanceMode = mode
                                        store.setAppearanceModeAsync(mode)
                                    },
                                    onReduceMotionChange = {
                                        reduceMotion = it
                                        store.setPrefBooleanAsync("reduce_motion", it)
                                    },
                                    onGoalChange = {
                                        goalMinutes = it
                                        store.setPrefIntAsync("goal", it)
                                    },
                                    onLanguageChange = { langCode ->
                                        store.prefs.edit { putString("lang", langCode) }
                                        recreate()
                                    },
                                    onOpenParentArea = {
                                        showFullMoreSettings = false
                                        showSettings = false
                                        shieldSubTab = 3
                                        showFullShieldTools = true
                                        tab = 2
                                    },
                                    onNotice = { notice = it },
                                    onRestartActivity = { recreate() },
                                    backLabel = stringResource(R.string.premium_back_overview),
                                    onBackToInsights = { showFullMoreSettings = false },
                                    onReplayOnboarding = {
                                        showFullMoreSettings = false
                                        showSettings = false
                                        store.prefs.edit { putBoolean("intro", false) }
                                        intro = true
                                    }
                                )
                            }

                            0 -> if (!showAllModes) {
                                val quickModeIds = listOf("study", "deep_work", "sleep", "kids")
                                val quickModes = quickModeIds.mapNotNull { id ->
                                    snap.modes.firstOrNull { it.id == id }?.let { mode ->
                                        id to LocaleHelper.localizedModeName(this@MainActivity, mode)
                                    }
                                }
                                PremiumHomeScreen(
                                    todayMinutes = homeUi.todayMinutes,
                                    activeSession = homeUi.activeSession,
                                    shieldReady = homeUi.shieldReady,
                                    gardenCount = homeUi.gardenCount,
                                    blockedAppsCount = homeUi.blockedAppsCount,
                                    quickModes = quickModes,
                                    onQuickModeClick = { modeId ->
                                        val modeObj = snap.modes.firstOrNull { it.id == modeId }
                                        if (modeObj != null) {
                                            if (snap.isSessionActive()) {
                                                showAllModes = true
                                            } else {
                                                activateModeAction(modeObj, false, null, null)
                                            }
                                        }
                                    },
                                    onOpenAllModes = { showAllModes = true },
                                    onStartFocus = { tab = 1 },
                                    onOpenShield = { tab = 2 },
                                    onOpenPermissions = { showPermissionsScreen = true },
                                    onOpenPlan = { tab = 3 },
                                    onOpenInsights = { tab = 4 },
                                    onOpenSettings = {
                                        showFullMoreSettings = false
                                        showSettings = true
                                        if (snap.parentConfig.ageContext == UserAgeContext.ADULT_18_PLUS) {
                                            money.connect()
                                        }
                                    }
                                )
                            } else {
                                Column(Modifier.fillMaxSize()) {
                                    TextButton(
                                        onClick = { showAllModes = false },
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                                    ) {
                                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                                        Text(
                                            text = stringResource(R.string.premium_back_overview),
                                            modifier = Modifier.padding(start = 6.dp)
                                        )
                                    }
                                    ModesScreen(
                                        store = store,
                                        snap = snap,
                                        apps = apps,
                                        nowTickMs = tick,
                                        onActivateMode = activateModeAction,
                                        onOpenKidsParent = {
                                            shieldSubTab = 3
                                            showFullShieldTools = true
                                            tab = 2
                                        },
                                        onOpenFocus = { tab = 1 },
                                        onOpenBlockApps = {
                                            shieldSubTab = 0
                                            showFullShieldTools = true
                                            tab = 2
                                        },
                                        onNotice = { notice = it },
                                        goalMinutes = goalMinutes,
                                        reduceMotion = effectiveReduceMotion,
                                        onOpenSettings = {
                                            showFullMoreSettings = false
                                            showSettings = true
                                            if (snap.parentConfig.ageContext == UserAgeContext.ADULT_18_PLUS) {
                                                money.connect()
                                            }
                                        }
                                    )
                                }
                            }

                            1 -> if (!showFullFocusStudio) {
                                if (snap.isSessionActive()) {
                                    val ms = snap.effectiveRemainingMs(this@MainActivity, tick)
                                    val secs = ((ms + if (snap.isStopwatch()) 0L else 999L) / 1000L).coerceAtLeast(0L)
                                    val activeModeObj = snap.activeMode?.let { am ->
                                        if (isStandaloneSessionId(am.modeId)) null else snap.modes.firstOrNull { it.id == am.modeId }
                                    }
                                    val activeLabel = LocaleHelper.resolveActiveLabel(this@MainActivity, snap.activeMode, activeModeObj)
                                        ?: (snap.activeMode?.subject ?: snap.active?.subject ?: selectedSubject)
                                    PremiumActiveFocusScreen(
                                        subject = activeLabel,
                                        remainingLabel = formatClockDuration(secs),
                                        progress = snap.activeProgressFraction(this@MainActivity, tick),
                                        blockedAppsCount = homeUi.blockedAppsCount,
                                        strictMode = snap.isStrictActive(),
                                        kidsLocked = kidsLocked,
                                        sessionId = snap.resolvedSessionId() ?: 0L,
                                        nowTickMs = tick,
                                        isPaused = snap.isPaused(),
                                        isStopwatch = snap.isStopwatch(),
                                        onPauseResume = togglePauseResumeAction,
                                        onFinish = endSessionAction,
                                        onOpenShield = { tab = 2 },
                                        onOpenStudioOptions = { showFullFocusStudio = true }
                                    )
                                } else {
                                    PremiumFocusSetupScreen(
                                        selectedMinutes = selectedMinutes,
                                        selectedSubject = selectedSubject,
                                        strictMode = strictMode,
                                        shieldReady = permitted,
                                        onMinutesChange = { selectedMinutes = it },
                                        onSubjectChange = { selectedSubject = it },
                                        onStrictChange = { strictMode = it },
                                        onStart = startFocusSessionAction,
                                        onOpenPermissions = { showPermissionsScreen = true },
                                        onOpenStudioOptions = { showFullFocusStudio = true }
                                    )
                                }
                            } else {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .verticalScroll(rememberScrollState())
                                        .padding(horizontal = 20.dp, vertical = 14.dp),
                                    verticalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    TextButton(onClick = { showFullFocusStudio = false }) {
                                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                                        Text(
                                            text = stringResource(R.string.premium_back_overview),
                                            modifier = Modifier.padding(start = 6.dp)
                                        )
                                    }
                                    Text(
                                        text = stringResource(R.string.space_focus),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    FocusScreen(
                                        snap = snap,
                                        permitted = permitted,
                                        goalMinutes = goalMinutes,
                                        nowTickMs = tick,
                                        selectedMinutes = selectedMinutes,
                                        selectedSubject = selectedSubject,
                                        strictMode = strictMode,
                                        advancedMode = advancedMode,
                                        pomodoroCycle = pomodoroCycle,
                                        stopwatchMode = stopwatchMode,
                                        focusIntention = focusIntention,
                                        reduceMotion = effectiveReduceMotion,
                                        starting = starting,
                                        activeSound = activeSound,
                                        money = money,
                                        pendingRecovery = money.pendingRecovery,
                                        onMinutesChange = { selectedMinutes = it },
                                        onSubjectChange = { selectedSubject = it },
                                        onIntentionChange = { focusIntention = it },
                                        onStrictChange = { strictMode = it },
                                        onAdvancedChange = { advancedMode = it },
                                        onPomodoroCycleChange = {
                                            pomodoroCycle = it
                                            store.setPrefBooleanAsync("pomodoro_cycle", it)
                                        },
                                        onStopwatchChange = { stopwatchMode = it },
                                        onStartFocus = startFocusSessionAction,
                                        onStartBreak = {
                                            val breakLabel = getString(R.string.focus_break_label)
                                            lifecycleScope.launch(Dispatchers.IO) {
                                                store.tryStartStandaloneTimerLocked(
                                                    minutes = 5,
                                                    subject = breakLabel,
                                                    strict = false,
                                                    premium = false,
                                                    kind = "break"
                                                )
                                            }
                                        },
                                        onStartLongBreak = {
                                            val breakLabel = getString(R.string.focus_long_break)
                                            lifecycleScope.launch(Dispatchers.IO) {
                                                store.tryStartStandaloneTimerLocked(
                                                    minutes = 15,
                                                    subject = breakLabel,
                                                    strict = false,
                                                    premium = false,
                                                    kind = "break"
                                                )
                                            }
                                        },
                                        onSaveTemplate = {
                                            val cleanSub = selectedSubject.ifBlank { "General" }
                                            val cleanIntentionText = com.stillfocus.core.LivingPlantGrowth.stripPlantTag(focusIntention).trim()
                                            val tplName = cleanIntentionText.ifBlank { "$cleanSub · $selectedMinutes min" }.take(40)
                                            store.saveSessionTemplateAsync(
                                                com.stillfocus.core.SessionTemplate(
                                                    id = "custom_tpl_${System.currentTimeMillis()}",
                                                    name = tplName,
                                                    modeId = if (pomodoroCycle) "pomodoro" else "study",
                                                    durationMin = selectedMinutes,
                                                    kind = "focus",
                                                    subject = cleanSub,
                                                    strict = strictMode,
                                                    intention = focusIntention
                                                )
                                            )
                                            notice = getString(R.string.focus_template_saved)
                                        },
                                        onPauseResume = togglePauseResumeAction,
                                        onEndSession = endSessionAction,
                                        onSoundChange = { mode ->
                                            AmbientAudioBus.setMode(this@MainActivity, mode)
                                        },
                                        onSetupBlocking = {
                                            shieldSubTab = 0
                                            showFullShieldTools = true
                                            tab = 2
                                        },
                                        onOpenMore = {
                                            showFullMoreSettings = false
                                            showSettings = true
                                            if (snap.parentConfig.ageContext == UserAgeContext.ADULT_18_PLUS) {
                                                money.connect()
                                            }
                                        },
                                        onResumeRecovery = { money.resumeRecoveredSession() },
                                        onRefundRecovery = { money.refundRecoveredSpend() }
                                    )
                                    Spacer(Modifier.height(12.dp))
                                }
                            }

                            2 -> if (!showFullShieldTools) {
                                PremiumShieldScreen(
                                    accessibilityReady = shieldUi.accessibilityReady,
                                    usageAccessReady = shieldUi.usageAccessReady,
                                    blockedAppsCount = shieldUi.blockedAppsCount,
                                    youtubeStudyActive = shieldUi.youtubeStudyActive,
                                    strictModeDefault = strictMode,
                                    onOpenPermissions = { showPermissionsScreen = true },
                                    onChooseBlockedApps = {
                                        shieldSubTab = 0
                                        showFullShieldTools = true
                                    },
                                    onOpenYouTubeStudy = {
                                        shieldSubTab = 2
                                        showFullShieldTools = true
                                    },
                                    onToggleStrictDefault = { enabled -> strictMode = enabled },
                                    onOpenKidsAndSafeApps = {
                                        shieldSubTab = 3
                                        showFullShieldTools = true
                                    },
                                    onOpenAllShieldTools = {
                                        shieldSubTab = 0
                                        showFullShieldTools = true
                                    }
                                )
                            } else {
                                Column(Modifier.fillMaxSize()) {
                                    TextButton(
                                        onClick = { showFullShieldTools = false },
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                                    ) {
                                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                                        Text(
                                            text = stringResource(R.string.premium_back_overview),
                                            modifier = Modifier.padding(start = 6.dp)
                                        )
                                    }
                                    BlockScreen(
                                        store = store,
                                        snap = snap,
                                        apps = apps,
                                        usageList = usageList,
                                        permitted = permitted,
                                        usageAllowed = usageAllowed,
                                        parentAuth = parentAuth,
                                        initialSubTab = shieldSubTab,
                                        resumeTick = resumeTick,
                                        onOpenPlan = { tab = 3 },
                                        onNotice = { notice = it }
                                    )
                                }
                            }

                            3 -> PlanScreen(
                                store = store,
                                snap = snap,
                                onNotice = { notice = it },
                                onStartTimetableFocus = { subj, mins ->
                                    if (!snap.parentConfig.kidsModeActive && !parentScheduleLocked) {
                                        selectedSubject = subj
                                        selectedMinutes = mins.coerceIn(5, 720)
                                        stopwatchMode = false
                                        tab = 1
                                    } else {
                                        notice = getString(R.string.modes_kids_locked_notice)
                                    }
                                }
                            )

                            else -> StatsScreen(
                                store = store,
                                snap = snap,
                                apps = apps,
                                todayUsage = usageList,
                                usageAllowed = usageAllowed,
                                onOpenSettings = {
                                    showSettings = true
                                    if (snap.parentConfig.ageContext == UserAgeContext.ADULT_18_PLUS) {
                                        money.connect()
                                    }
                                },
                                onGoalUpdate = { newGoal ->
                                    goalMinutes = newGoal
                                    store.setPrefIntAsync("goal", newGoal)
                                }
                            )
                        }
                    }
                    }
                }
            }
            completedFocusSubject?.let { finishedSubject ->
                val displayFinished = if (finishedSubject == "General") {
                    stringResource(R.string.subject_general)
                } else {
                    finishedSubject
                }
                AlertDialog(
                    onDismissRequest = { completedFocusSubject = null },
                    title = {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            com.stillfocus.app.ui.components.SessionCompleteArt()
                            Text(stringResource(R.string.focus_complete_title))
                        }
                    },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(stringResource(R.string.focus_complete_desc_fmt, displayFinished))
                            OutlinedButton(
                                onClick = {
                                    shareLastCompletedFocus()
                                    completedFocusSubject = null
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(stringResource(R.string.share_focus))
                            }
                        }
                    },
                    confirmButton = {
                        TextButton(
                            onClick = {
                                completedFocusSubject = null
                                val breakLabel = getString(R.string.focus_break_label)
                                lifecycleScope.launch(Dispatchers.IO) {
                                    store.tryStartStandaloneTimerLocked(
                                        minutes = 5,
                                        subject = breakLabel,
                                        strict = false,
                                        premium = false,
                                        kind = "break"
                                    )
                                }
                            }
                        ) {
                            Text(stringResource(R.string.focus_break_btn))
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { completedFocusSubject = null }) {
                            Text(stringResource(R.string.focus_complete_done))
                        }
                    }
                )
            }
            if (showAccountabilityDialog) {
                var partnerNameInput by remember(showAccountabilityDialog) {
                    mutableStateOf(accountabilityPartner?.name.orEmpty())
                }
                var partnerChannelInput by remember(showAccountabilityDialog) {
                    mutableStateOf(accountabilityPartner?.channelHint ?: "WhatsApp")
                }
                AlertDialog(
                    onDismissRequest = { showAccountabilityDialog = false },
                    title = { Text(stringResource(R.string.accountability_partner)) },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = stringResource(R.string.accountability_partner_subtitle),
                                style = MaterialTheme.typography.bodySmall
                            )
                            OutlinedTextField(
                                value = partnerNameInput,
                                onValueChange = { partnerNameInput = it },
                                label = { Text(stringResource(R.string.accountability_partner_name_hint)) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = partnerChannelInput,
                                onValueChange = { partnerChannelInput = it },
                                label = { Text(stringResource(R.string.accountability_partner_channel_hint)) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            val savedPartner = accountabilityPartner
                            if (savedPartner != null) {
                                OutlinedButton(
                                    onClick = {
                                        val last = snap.history
                                            .filter { it.kind == "focus" && it.finished != null }
                                            .maxByOrNull { it.finished ?: 0L }
                                        if (last == null) {
                                            notice = getString(R.string.no_completed_focus_to_share)
                                        } else {
                                            val mins = (last.actual / 60_000L).toInt().coerceAtLeast(1)
                                            val subj = last.subject.ifBlank { getString(R.string.focus_session) }
                                            AccountabilityShare.share(
                                                context = this@MainActivity,
                                                partner = savedPartner,
                                                minutes = mins,
                                                plantName = getString(R.string.share_default_plant_name),
                                                subject = subj
                                            )
                                        }
                                        showAccountabilityDialog = false
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(stringResource(R.string.accountability_partner_share_now))
                                }
                            }
                        }
                    },
                    confirmButton = {
                        TextButton(
                            onClick = {
                                val trimmed = partnerNameInput.trim()
                                if (trimmed.isBlank()) {
                                    AccountabilityPartnerStore.clear(this@MainActivity)
                                    accountabilityPartner = null
                                } else {
                                    val updated = AccountabilityPartner(
                                        name = trimmed,
                                        channelHint = partnerChannelInput.trim().ifBlank { "WhatsApp" }
                                    )
                                    AccountabilityPartnerStore.save(this@MainActivity, updated)
                                    accountabilityPartner = updated
                                }
                                notice = getString(R.string.accountability_partner_saved)
                                showAccountabilityDialog = false
                            }
                        ) {
                            Text(stringResource(R.string.accountability_partner_save))
                        }
                    },
                    dismissButton = {
                        if (accountabilityPartner != null) {
                            TextButton(
                                onClick = {
                                    AccountabilityPartnerStore.clear(this@MainActivity)
                                    accountabilityPartner = null
                                    notice = getString(R.string.accountability_partner_saved)
                                    showAccountabilityDialog = false
                                }
                            ) {
                                Text(stringResource(R.string.accountability_partner_clear))
                            }
                        } else {
                            TextButton(onClick = { showAccountabilityDialog = false }) {
                                Text(stringResource(R.string.focus_complete_done))
                            }
                        }
                    }
                )
            }
        }
        }
    }
}
