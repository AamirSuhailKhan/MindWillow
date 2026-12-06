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
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
import androidx.lifecycle.lifecycleScope
import com.stillfocus.app.ui.screens.BlockScreen
import com.stillfocus.app.ui.screens.FocusScreen
import com.stillfocus.app.ui.screens.KidsModeScreen
import com.stillfocus.app.ui.screens.ModesScreen
import com.stillfocus.app.ui.screens.MoreScreen
import com.stillfocus.app.ui.screens.OnboardingScreen
import com.stillfocus.app.ui.screens.PlanScreen
import com.stillfocus.app.ui.screens.StatsScreen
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
        var tab by rememberSaveable { mutableIntStateOf(0) } // 0=Modes, 1=Focus, 2=Shield, 3=Plan, 4=Insights
        var shieldSubTab by rememberSaveable { mutableIntStateOf(0) }
        var showSettings by rememberSaveable { mutableStateOf(false) }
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
                    tab = 2
                    shieldSubTab = 2
                    externalTabRequest = -1
                }
                4 -> {
                    showSettings = false
                    tab = 2
                    shieldSubTab = 3
                    externalTabRequest = -1
                }
                1 -> {
                    showSettings = false
                    tab = 1
                    externalTabRequest = -1
                }
                0 -> {
                    showSettings = false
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
        val navItems = listOf(
            stringResource(R.string.nav_modes) to Icons.Default.GridView,
            stringResource(R.string.nav_focus) to Icons.Default.Timer,
            stringResource(R.string.nav_shield) to Icons.Default.Shield,
            stringResource(R.string.nav_plan) to Icons.Default.CheckCircle,
            stringResource(R.string.nav_insights) to Icons.Default.BarChart
        )
        val navTextStyle = MaterialTheme.typography.labelMedium

        StillFocusTheme(darkTheme = dark) {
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
                        Box(Modifier.fillMaxWidth()) {
                            Column(Modifier.fillMaxWidth()) {
                                HorizontalDivider(color = LocalFocusExtras.current.hairlineBorder, thickness = 1.dp)
                                NavigationBar(
                                    containerColor = MaterialTheme.colorScheme.surface,
                                    tonalElevation = 0.dp
                                ) {
                                    val navItemColors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = LocalFocusExtras.current.matchaSoft,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (useAdaptiveNav) {
                                        for (idx in 0..2) {
                                            val (label, icon) = navItems[idx]
                                            NavigationBarItem(
                                                selected = tab == idx && !showSettings,
                                                onClick = { showSettings = false; if (idx == 2) shieldSubTab = 0; tab = idx },
                                                icon = { Icon(icon, contentDescription = label) },
                                                label = {
                                                    Text(
                                                        text = label,
                                                        style = navTextStyle,
                                                        maxLines = 1,
                                                        softWrap = false
                                                    )
                                                },
                                                colors = navItemColors
                                            )
                                        }
                                        val moreLabel = stringResource(R.string.nav_more)
                                        NavigationBarItem(
                                            selected = tab == 3 || tab == 4,
                                            onClick = { navOverflowExpanded = true },
                                            icon = {
                                                Icon(
                                                    Icons.Default.MoreHoriz,
                                                    contentDescription = stringResource(R.string.nav_menu_desc)
                                                )
                                            },
                                            label = {
                                                Text(
                                                    text = moreLabel,
                                                    style = navTextStyle,
                                                    maxLines = 1,
                                                    softWrap = false
                                                )
                                            },
                                            colors = navItemColors
                                        )
                                    } else {
                                        navItems.forEachIndexed { idx, (label, icon) ->
                                            NavigationBarItem(
                                                selected = tab == idx && !showSettings,
                                                onClick = {
                                                    showSettings = false
                                                    if (idx == 2) shieldSubTab = 0
                                                    tab = idx
                                                },
                                                icon = { Icon(icon, contentDescription = label) },
                                                label = {
                                                    Text(
                                                        text = label,
                                                        style = navTextStyle,
                                                        maxLines = 1,
                                                        softWrap = false,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                },
                                                colors = navItemColors
                                            )
                                        }
                                    }
                                }
                            }
                            if (useAdaptiveNav) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(end = 12.dp)
                                ) {
                                    DropdownMenu(
                                        expanded = navOverflowExpanded,
                                        onDismissRequest = { navOverflowExpanded = false }
                                    ) {
                                        for (idx in 3..4) {
                                            val (destLabel, destIcon) = navItems[idx]
                                            DropdownMenuItem(
                                                leadingIcon = { Icon(destIcon, contentDescription = null) },
                                                trailingIcon = if (tab == idx) {
                                                    { Icon(Icons.Default.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary) }
                                                } else null,
                                                text = { Text(destLabel) },
                                                onClick = {
                                                    navOverflowExpanded = false
                                                    showSettings = false
                                                    tab = idx
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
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
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surface
                        ) {
                            val railColors = NavigationRailItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = LocalFocusExtras.current.matchaSoft,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(8.dp))
                            navItems.forEachIndexed { idx, (label, icon) ->
                                NavigationRailItem(
                                    selected = tab == idx && !showSettings,
                                    onClick = {
                                        showSettings = false
                                        if (idx == 2) shieldSubTab = 0
                                        tab = idx
                                    },
                                    icon = { Icon(icon, contentDescription = label) },
                                    label = {
                                        Text(
                                            text = label,
                                            style = navTextStyle,
                                            textAlign = TextAlign.Center,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    colors = railColors
                                )
                            }
                        }
                        VerticalDivider(color = LocalFocusExtras.current.hairlineBorder, thickness = 1.dp)
                    }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize()
                    ) {
                    if (intro && !kidsLocked) {
                        OnboardingScreen(
                            onComplete = {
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
                    val showMiniStrip = snap.isSessionActive() && tab != 1 && tab != 2 && !showSettings && !(tab == 0 && snap.activeMode != null)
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

                    BackHandler(enabled = showSettings) { showSettings = false }

                    AnimatedContent(
                        targetState = if (showSettings) -1 else tab,
                        modifier = Modifier.weight(1f),
                        transitionSpec = { if (effectiveReduceMotion) androidx.compose.animation.EnterTransition.None togetherWith androidx.compose.animation.ExitTransition.None else fadeIn() togetherWith fadeOut() },
                        label = "mainTabContent"
                    ) { currentTab ->
                        when (currentTab) {
                            -1 -> MoreScreen(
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
                                    showSettings = false
                                    shieldSubTab = 3
                                    tab = 2
                                },
                                onNotice = { notice = it },
                                onRestartActivity = { recreate() },
                                backLabel = stringResource(if (tab == 4) R.string.insights_back_overview else R.string.more_back),
                                onBackToInsights = { showSettings = false },
                                onReplayOnboarding = {
                                    showSettings = false
                                    store.prefs.edit { putBoolean("intro", false) }
                                    intro = true
                                }
                            )
                            0 -> ModesScreen(
                                store = store,
                                snap = snap,
                                apps = apps,
                                nowTickMs = tick,
                                onActivateMode = { mode: ModeConfig, replaceConfirmed: Boolean, proof: StrictExitProof?, tplOverride: com.stillfocus.core.SessionTemplate? ->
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
                                },
                                onOpenKidsParent = {
                                    shieldSubTab = 3
                                    tab = 2
                                },
                                onOpenFocus = { tab = 1 },
                                onOpenBlockApps = { shieldSubTab = 0; tab = 2 },
                                onNotice = { notice = it },
                                goalMinutes = goalMinutes,
                                reduceMotion = effectiveReduceMotion,
                                onOpenSettings = {
                                    showSettings = true
                                    if (snap.parentConfig.ageContext == UserAgeContext.ADULT_18_PLUS) {
                                        money.connect()
                                    }
                                }
                            )

                            1 -> Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalScroll(rememberScrollState())
                                    .padding(horizontal = 20.dp, vertical = 14.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.space_focus),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                val startedMsg = getString(R.string.notice_session_started)
                                val creditsMsg = getString(R.string.notice_insufficient_credits)
                                val failedMsg = getString(R.string.notice_session_failed)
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
                                    onStartFocus = {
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
                                    },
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
                                    onPauseResume = {
                                        val handleTransition = { res: TransitionResult ->
                                            if (res == TransitionResult.RequiresCaregiverPin) {
                                                notice = getString(R.string.modes_kids_locked_notice)
                                                shieldSubTab = 3
                                                tab = 2
                                            }
                                        }
                                        if (snap.isPaused()) store.resumeActiveModeAsync(onResult = handleTransition)
                                        else store.pauseActiveModeAsync(onResult = handleTransition)
                                    },
                                    onEndSession = { proof ->
                                        store.finishActiveModeAsync(complete = false, strictExitProof = proof) { res ->
                                            if (res == TransitionResult.RequiresCaregiverPin) {
                                                notice = getString(R.string.modes_kids_locked_notice)
                                                shieldSubTab = 3
                                                tab = 2
                                            }
                                        }
                                    },
                                    onSoundChange = { mode ->
                                        AmbientAudioBus.setMode(this@MainActivity, mode)
                                    },
                                    onSetupBlocking = { shieldSubTab = 0; tab = 2 },
                                    onOpenMore = {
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

                            2 -> BlockScreen(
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
                    text = { Text(stringResource(R.string.focus_complete_desc_fmt, displayFinished)) },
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
        }
        }
    }
}
