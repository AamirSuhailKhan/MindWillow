package com.stillfocus.app

import android.content.Context
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
import androidx.lifecycle.lifecycleScope
import com.stillfocus.app.ui.screens.BlockScreen
import com.stillfocus.app.ui.screens.FocusScreen
import com.stillfocus.app.ui.screens.MoreScreen
import com.stillfocus.app.ui.screens.OnboardingScreen
import com.stillfocus.app.ui.screens.PlanScreen
import com.stillfocus.app.ui.screens.StatsScreen
import com.stillfocus.app.ui.theme.StillFocusTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    private lateinit var store: Store
    private lateinit var money: Monetization
    private lateinit var audio: AmbientAudio
    private var resumeTick by mutableIntStateOf(0)

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(LocaleHelper.wrapContext(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        store = Store.get(this)
        money = Monetization(this, store)
        audio = AmbientAudio(this)
        money.connect()
        setContent { StillFocusAppRoot() }
    }

    override fun onResume() {
        super.onResume()
        resumeTick++
        if (::store.isInitialized) {
            store.refreshSnapshotAsync()
            store.refreshAppsAndUsageAsync()
        }
        if (::money.isInitialized) {
            money.refresh()
        }
    }

    override fun onStop() {
        if (::audio.isInitialized) audio.stop()
        super.onStop()
    }

    override fun onDestroy() {
        if (::audio.isInitialized) audio.stop()
        if (::money.isInitialized) money.close()
        super.onDestroy()
    }

    @Composable
    private fun StillFocusAppRoot() {
        var dark by remember { mutableStateOf(store.prefs.getBoolean("dark", false)) }
        var intro by remember { mutableStateOf(!store.prefs.getBoolean("intro", false)) }
        var goalMinutes by remember { mutableIntStateOf(store.prefs.getInt("goal", 120)) }
        var tab by rememberSaveable { mutableIntStateOf(0) }
        var notice by remember { mutableStateOf("") }

        // Hoisted focus setup state so tab switches never wipe selections
        var selectedMinutes by rememberSaveable { mutableIntStateOf(25) }
        var selectedSubject by rememberSaveable { mutableStateOf("General") }
        var strictMode by rememberSaveable { mutableStateOf(false) }
        var advancedMode by rememberSaveable { mutableStateOf(false) }
        var pomodoroCycle by rememberSaveable { mutableStateOf(false) }
        var starting by remember { mutableStateOf(false) }
        var activeSound by remember { mutableStateOf(SoundMode.OFF) }
        var prevActiveSession by remember { mutableStateOf<Session?>(null) }
        var manualStopSessionId by remember { mutableStateOf<Long?>(null) }
        var completedFocusSubject by remember { mutableStateOf<String?>(null) }

        var tick by remember { mutableLongStateOf(System.currentTimeMillis()) }
        LaunchedEffect(Unit) {
            while (true) {
                tick = System.currentTimeMillis()
                delay(1000L)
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
        val apps by store.installedApps.collectAsState()
        val usageList by store.todayUsage.collectAsState()
        val session = snap.active

        LaunchedEffect(snap.subjects) {
            if (selectedSubject !in snap.subjects) {
                selectedSubject = snap.subjects.firstOrNull() ?: "General"
            }
        }

        LaunchedEffect(session?.id) {
            val prev = prevActiveSession
            if (prev != null && session == null && prev.kind == "focus" && manualStopSessionId != prev.id) {
                if (pomodoroCycle) {
                    withContext(Dispatchers.IO) {
                        store.start(5, "Break", strict = false, premium = false, kind = "break")
                    }
                } else {
                    completedFocusSubject = prev.subject
                }
            }
            prevActiveSession = session
            if (session == null) {
                audio.stop()
                activeSound = SoundMode.OFF
                manualStopSessionId = null
            }
        }
        LaunchedEffect(tick) {
            if (session != null && session.remaining(this@MainActivity) == 0L) {
                store.refreshSnapshotAsync()
            }
        }

        val permitted = remember(resumeTick, tick / 3000L) { hasBlocking(this) }
        val usageAllowed = remember(resumeTick, tick / 3000L) { hasUsage(this) }

        StillFocusTheme(darkTheme = dark) {
            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                bottomBar = {
                    if (!intro) {
                        val navItems = listOf(
                            stringResource(R.string.nav_focus) to Icons.Default.Timer,
                            stringResource(R.string.nav_block) to Icons.Default.Shield,
                            stringResource(R.string.nav_plan) to Icons.Default.CheckCircle,
                            stringResource(R.string.nav_stats) to Icons.Default.BarChart,
                            stringResource(R.string.nav_more) to Icons.Default.Settings
                        )
                        NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                            navItems.forEachIndexed { idx, (label, icon) ->
                                NavigationBarItem(
                                    selected = tab == idx,
                                    onClick = {
                                        tab = idx
                                        if (idx == 4) money.connect()
                                    },
                                    icon = { Icon(icon, contentDescription = label) },
                                    label = { Text(label) }
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                ) {
                    if (intro) {
                        OnboardingScreen(
                            onComplete = {
                                store.prefs.edit { putBoolean("intro", true) }
                                intro = false
                            }
                        )
                        return@Scaffold
                    }

                    // Active session mini-strip when browsing other tabs
                    AnimatedVisibility(visible = session != null && tab != 0) {
                        session?.let { s ->
                            val secs = ((s.remaining(this@MainActivity) + 999L) / 1000L).coerceAtLeast(0L)
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp, vertical = 6.dp),
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.primaryContainer,
                                onClick = { tab = 0 }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${s.subject} · %02d:%02d".format(secs / 60, secs % 60),
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    Text(
                                        text = stringResource(R.string.nav_focus),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }

                    AnimatedVisibility(visible = notice.isNotBlank()) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 6.dp),
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(notice, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                                TextButton(onClick = { notice = "" }) {
                                    Text(stringResource(R.string.ok))
                                }
                            }
                        }
                    }

                    AnimatedContent(
                        targetState = tab,
                        modifier = Modifier.weight(1f),
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "mainTabContent"
                    ) { currentTab ->
                        when (currentTab) {
                            0 -> Column(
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
                                    starting = starting,
                                    activeSound = activeSound,
                                    money = money,
                                    pendingRecovery = money.pendingRecovery,
                                    onMinutesChange = { selectedMinutes = it },
                                    onSubjectChange = { selectedSubject = it },
                                    onStrictChange = { strictMode = it },
                                    onAdvancedChange = { advancedMode = it },
                                    onPomodoroCycleChange = { pomodoroCycle = it },
                                    onStartFocus = {
                                        starting = true
                                        lifecycleScope.launch {
                                            val ok = if (!advancedMode) {
                                                withContext(Dispatchers.IO) {
                                                    store.start(selectedMinutes, selectedSubject, strictMode, premium = false)
                                                }
                                            } else {
                                                money.authorizeAndStart(selectedMinutes, selectedSubject, strictMode)
                                            }
                                            notice = when {
                                                ok -> startedMsg
                                                advancedMode -> creditsMsg
                                                else -> failedMsg
                                            }
                                            starting = false
                                        }
                                    },
                                    onStartBreak = {
                                        lifecycleScope.launch(Dispatchers.IO) {
                                            store.start(5, "Break", strict = false, premium = false, kind = "break")
                                        }
                                    },
                                    onEndSession = {
                                        session?.let {
                                            manualStopSessionId = it.id
                                            store.finishAsync(it)
                                        }
                                    },
                                    onSoundChange = { mode ->
                                        audio.setMode(mode)
                                        activeSound = audio.activeMode
                                    },
                                    onSetupBlocking = { tab = 1 },
                                    onOpenMore = { tab = 4; money.connect() },
                                    onResumeRecovery = { money.resumeRecoveredSession() },
                                    onRefundRecovery = { money.refundRecoveredSpend() }
                                )
                                Spacer(Modifier.height(12.dp))
                            }

                            1 -> BlockScreen(
                                store = store,
                                snap = snap,
                                apps = apps,
                                usageList = usageList,
                                permitted = permitted,
                                usageAllowed = usageAllowed,
                                onNotice = { notice = it }
                            )

                            2 -> PlanScreen(
                                store = store,
                                snap = snap,
                                onNotice = { notice = it }
                            )

                            3 -> StatsScreen(
                                store = store,
                                snap = snap,
                                apps = apps,
                                todayUsage = usageList,
                                usageAllowed = usageAllowed
                            )

                            else -> MoreScreen(
                                store = store,
                                money = money,
                                dark = dark,
                                goalMinutes = goalMinutes,
                                onDarkChange = {
                                    dark = it
                                    store.prefs.edit { putBoolean("dark", it) }
                                },
                                onGoalChange = {
                                    goalMinutes = it
                                    store.prefs.edit { putInt("goal", it) }
                                    store.refreshSnapshotAsync()
                                },
                                onLanguageChange = { langCode ->
                                    store.prefs.edit { putString("lang", langCode) }
                                    recreate()
                                },
                                onNotice = { notice = it },
                                onRestartActivity = { recreate() }
                            )
                        }
                    }
                }
            }
            completedFocusSubject?.let { finishedSubject ->
                AlertDialog(
                    onDismissRequest = { completedFocusSubject = null },
                    title = { Text(stringResource(R.string.focus_complete_title)) },
                    text = { Text(stringResource(R.string.focus_complete_desc_fmt, finishedSubject)) },
                    confirmButton = {
                        TextButton(
                            onClick = {
                                completedFocusSubject = null
                                lifecycleScope.launch(Dispatchers.IO) {
                                    store.start(5, "Break", strict = false, premium = false, kind = "break")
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
