package com.stillfocus.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChildCare
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.Weekend
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.graphics.toColorInt
import com.stillfocus.app.InstalledAppInfo
import com.stillfocus.app.LocaleHelper
import com.stillfocus.app.R
import com.stillfocus.app.Store
import com.stillfocus.app.StoreSnapshot
import com.stillfocus.app.bootCount
import com.stillfocus.app.ui.components.AccessibleSwitchRow
import com.stillfocus.app.ui.components.BotanicalCard
import com.stillfocus.app.ui.components.FocusUpLogoMark
import com.stillfocus.app.ui.components.ModeAccentTile
import com.stillfocus.app.ui.components.SanctuaryDividerListCard
import com.stillfocus.app.ui.components.SanctuaryDurationSlider
import com.stillfocus.app.ui.components.SanctuaryHeroDeskArt
import com.stillfocus.app.ui.components.SanctuaryPrimaryButton
import com.stillfocus.app.ui.components.SanctuarySectionHeader
import com.stillfocus.app.ui.components.SanctuaryStatusBadge
import com.stillfocus.app.ui.components.localizedCompactMinutes
import com.stillfocus.app.ui.components.SanctuarySettingsRow
import com.stillfocus.app.ui.components.SearchableAppPickerDialog
import com.stillfocus.app.ui.components.formatClockDuration
import com.stillfocus.app.ui.components.localizedCategoryName
import com.stillfocus.app.ui.components.localizedModeName
import com.stillfocus.app.ui.components.rememberAdaptiveLayoutSpec
import com.stillfocus.app.ui.theme.LocalFocusExtras
import com.stillfocus.app.ui.theme.modeCardTint
import com.stillfocus.core.AllowlistValidationReport
import com.stillfocus.core.LivingPlantGrowth
import com.stillfocus.core.MINUTE_MS
import com.stillfocus.core.ModeCatalog
import com.stillfocus.core.ModeCategory
import com.stillfocus.core.ModeConfig
import com.stillfocus.core.ModeRecommendationEngine
import com.stillfocus.core.SessionExitPolicy
import com.stillfocus.core.SessionTemplate
import com.stillfocus.core.StrictExitProof
import com.stillfocus.core.isStandaloneSessionId
import com.stillfocus.core.parseDomainRuleInput
import com.stillfocus.core.validateAllowlist
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.roundToInt

private data class StrictSwitchPrompt(
    val targetMode: ModeConfig,
    val sessionId: Long,
    val issuedAtWallMs: Long,
    val unlockAtWallMs: Long,
    val issuedAtElapsedMs: Long,
    val unlockAtElapsedMs: Long,
    val templateOverride: com.stillfocus.core.SessionTemplate? = null
)

private data class ReplaceModePrompt(
    val targetMode: ModeConfig,
    val templateOverride: com.stillfocus.core.SessionTemplate? = null
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ModesScreen(
    store: Store,
    snap: StoreSnapshot,
    apps: List<InstalledAppInfo>,
    nowTickMs: Long,
    onActivateMode: (ModeConfig, Boolean, StrictExitProof?, com.stillfocus.core.SessionTemplate?) -> Unit,
    onOpenKidsParent: () -> Unit,
    onNotice: (String) -> Unit,
    goalMinutes: Int = snap.dailyGoalMin,
    reduceMotion: Boolean = false,
    onOpenSettings: () -> Unit = {},
    onOpenFocus: () -> Unit = {},
    onOpenBlockApps: () -> Unit = {}
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val extras = LocalFocusExtras.current

    var showLibrary by rememberSaveable { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("ALL") }
    var editingMode by remember { mutableStateOf<ModeConfig?>(null) }
    var showCreateCustom by remember { mutableStateOf(false) }
    var showFutureDialog by remember { mutableStateOf(false) }
    var confirmStop by remember { mutableStateOf(false) }
    var stopIssuedAt by remember { mutableLongStateOf(0L) }
    var stopSessionId by remember { mutableLongStateOf(0L) }
    var unlockAt by remember { mutableLongStateOf(0L) }
    var stopIssuedElapsed by remember { mutableLongStateOf(0L) }
    var unlockElapsed by remember { mutableLongStateOf(0L) }
    var pendingStrictSwitch by remember { mutableStateOf<StrictSwitchPrompt?>(null) }
    var pendingReplaceMode by remember { mutableStateOf<ReplaceModePrompt?>(null) }
    var pendingAllowlistReview by remember { mutableStateOf<Pair<ModeConfig, AllowlistValidationReport>?>(null) }
    var showPresetUpdatesDialog by remember { mutableStateOf(false) }

    val installedPkgSet = remember(apps) {
        apps.map { it.pkg }.toSet().takeIf { it.isNotEmpty() }
    }
    val defaultHexById = remember { ModeCatalog.defaultModes().associate { it.id to it.colorHex } }
    fun customColorOverride(m: ModeConfig): String? =
        if (m.id.startsWith("custom_") || !m.colorHex.equals(defaultHexById[m.id], ignoreCase = true)) m.colorHex else null

    val zone = ZoneId.systemDefault()
    val today = LocalDate.now(zone)
    val todayFocusMins = remember(snap.history, today) {
        (snap.history
            .filter { it.kind == "focus" && Instant.ofEpochMilli(it.start).atZone(zone).toLocalDate() == today }
            .sumOf { it.actual } / MINUTE_MS).toInt()
    }
    val goalPct = remember(todayFocusMins, goalMinutes) {
        if (goalMinutes <= 0) 0 else ((todayFocusMins * 100f) / goalMinutes).roundToInt().coerceIn(0, 100)
    }
    val greeting = remember(nowTickMs / 60_000L) {
        when (LocalTime.now().hour) {
            in 4..11 -> R.string.greeting_morning
            in 12..16 -> R.string.greeting_afternoon
            else -> R.string.greeting_evening
        }
    }

    val favouriteModes = remember(snap.modes) {
        val explicitFavs = snap.modes.filter { it.favorite && !it.futureScoped }
        if (explicitFavs.size >= 3) explicitFavs.take(3)
        else {
            val defaults = listOf("study", "deep_focus", "kids")
                .mapNotNull { id -> snap.modes.firstOrNull { it.id == id } }
            (explicitFavs + defaults).distinctBy { it.id }.take(3)
        }
    }
    val quickStudyMode = remember(snap.modes) {
        snap.modes.firstOrNull { it.id == "study" } ?: snap.modes.first { !it.futureScoped }
    }

    val filtered = remember(snap.modes, query, selectedCategory) {
        snap.modes.filter { mode ->
            if (mode.futureScoped) return@filter false
            val displayName = LocaleHelper.localizedModeName(context, mode)
            val matchQuery = query.isBlank() ||
                mode.name.contains(query, ignoreCase = true) ||
                displayName.contains(query, ignoreCase = true)
            val matchCat = when (selectedCategory) {
                "ALL" -> true
                "FAV" -> mode.favorite
                else -> mode.category.name == selectedCategory
            }
            matchQuery && matchCat
        }
    }
    val futureModes = remember(snap.modes) { snap.modes.filter { it.futureScoped } }

    val activeState = snap.activeMode
    val activeModeObj = activeState?.let { st ->
        if (isStandaloneSessionId(st.modeId)) null else snap.modes.firstOrNull { it.id == st.modeId }
    }

    fun proceedTransitionAfterAllowlist(
        mode: ModeConfig,
        tplOverride: com.stillfocus.core.SessionTemplate? = null
    ) {
        when {
            snap.parentConfig.kidsModeActive -> {
                onNotice(context.getString(R.string.modes_kids_locked_notice))
                onOpenKidsParent()
            }
            snap.isSessionActive() && snap.isStrictActive() -> {
                val now = System.currentTimeMillis()
                val nowEl = android.os.SystemClock.elapsedRealtime()
                pendingStrictSwitch = StrictSwitchPrompt(
                    targetMode = mode,
                    sessionId = snap.resolvedSessionId() ?: 0L,
                    issuedAtWallMs = now,
                    unlockAtWallMs = now + SessionExitPolicy.STRICT_EXIT_DELAY_MS,
                    issuedAtElapsedMs = nowEl,
                    unlockAtElapsedMs = nowEl + SessionExitPolicy.STRICT_EXIT_DELAY_MS,
                    templateOverride = tplOverride
                )
            }
            snap.isSessionActive() -> {
                pendingReplaceMode = ReplaceModePrompt(mode, tplOverride)
            }
            else -> onActivateMode(mode, false, null, tplOverride)
        }
    }

    fun requestActivateMode(mode: ModeConfig) {
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        when {
            mode.futureScoped -> showFutureDialog = true
            mode.id == "kids" -> onOpenKidsParent()
            snap.parentConfig.kidsModeActive -> {
                onNotice(context.getString(R.string.modes_kids_locked_notice))
                onOpenKidsParent()
            }
            mode.allowlistMode -> {
                val report = mode.validateAllowlist(installedPkgSet)
                pendingAllowlistReview = mode to report
            }
            else -> proceedTransitionAfterAllowlist(mode)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Brand Top Bar
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FocusUpLogoMark(size = 30.dp)
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surface)
                ) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = stringResource(R.string.insights_settings_cta),
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        // The two most important actions are available above the long mode catalogue.
        item {
            BotanicalCard(containerColor = extras.matchaSoft) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(stringResource(greeting), style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer)
                        Text(stringResource(R.string.modes_welcome_sub), style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer)
                    }
                    SanctuaryHeroDeskArt()
                }
                SanctuaryPrimaryButton(text = stringResource(R.string.recovery_start_focus),
                    leadingIcon = Icons.Default.PlayArrow, reduceMotion = reduceMotion, onClick = onOpenFocus)
                OutlinedButton(onClick = onOpenBlockApps,
                    modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 52.dp),
                    shape = RoundedCornerShape(18.dp)) {
                    Icon(Icons.Default.Shield, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.recovery_block_apps))
                }
            }
        }

        // Live Running Mode / Timer Banner
        if (activeState != null) {
            item {
                val boot = remember { bootCount(context) }
                val secs = remember(nowTickMs, activeState) {
                    val ms = if (activeState.clock.stopwatchMode) {
                        activeState.clock.elapsed(System.currentTimeMillis(), android.os.SystemClock.elapsedRealtime(), boot)
                    } else {
                        activeState.clock.remaining(System.currentTimeMillis(), android.os.SystemClock.elapsedRealtime(), boot)
                    }
                    ((ms + if (activeState.clock.stopwatchMode) 0L else 999L) / 1000L).coerceAtLeast(0L)
                }
                val resolvedLabel = LocaleHelper.resolveActiveLabel(context, activeState, activeModeObj)
                val bannerTitle = when {
                    resolvedLabel != null -> resolvedLabel
                    activeState.clock.stopwatchMode -> "${stringResource(R.string.focus_stopwatch_title)} \u00B7 ${activeState.subject}"
                    else -> activeState.subject.ifBlank { stringResource(R.string.focus_session_label_default) }
                }
                val allowPause = activeModeObj?.allowPauseResume ?: true
                BotanicalCard(containerColor = extras.matchaSoft) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.modes_active_title),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = bannerTitle,
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            if (activeState.clock.paused) {
                                Text(
                                    text = stringResource(R.string.mode_paused_badge),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        Text(
                            text = formatClockDuration(secs),
                            style = MaterialTheme.typography.headlineSmall.copy(fontFeatureSettings = "tnum"),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    val pinLockedNotice = stringResource(R.string.modes_kids_locked_notice)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (allowPause) {
                            OutlinedButton(
                                onClick = {
                                    val onTransition = { res: com.stillfocus.core.TransitionResult ->
                                        if (res == com.stillfocus.core.TransitionResult.RequiresCaregiverPin) {
                                            onNotice(pinLockedNotice)
                                            onOpenKidsParent()
                                        }
                                    }
                                    if (activeState.clock.paused) store.resumeActiveModeAsync(onResult = onTransition)
                                    else store.pauseActiveModeAsync(onResult = onTransition)
                                },
                                shape = RoundedCornerShape(24.dp),
                                modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp)
                            ) {
                                Icon(
                                    if (activeState.clock.paused) Icons.Default.PlayArrow else Icons.Default.Pause,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(stringResource(if (activeState.clock.paused) R.string.modes_resume else R.string.modes_pause))
                            }
                        }
                        Button(
                            onClick = {
                                if (!snap.isStrictActive()) {
                                    store.finishActiveModeAsync(complete = false) { res ->
                                        if (res == com.stillfocus.core.TransitionResult.RequiresCaregiverPin) {
                                            onNotice(pinLockedNotice)
                                            onOpenKidsParent()
                                        }
                                    }
                                } else {
                                    val now = System.currentTimeMillis()
                                    val nowEl = android.os.SystemClock.elapsedRealtime()
                                    stopIssuedAt = now
                                    stopSessionId = snap.resolvedSessionId() ?: 0L
                                    unlockAt = now + SessionExitPolicy.STRICT_EXIT_DELAY_MS
                                    stopIssuedElapsed = nowEl
                                    unlockElapsed = nowEl + SessionExitPolicy.STRICT_EXIT_DELAY_MS
                                    confirmStop = true
                                }
                            },
                            shape = RoundedCornerShape(24.dp),
                            modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp)
                        ) {
                            Text(stringResource(R.string.modes_finish))
                        }
                    }
                }
            }
        }

        // Daily Focus Progress Card + Primary CTA
        item {
            BotanicalCard(containerColor = extras.matchaSoft) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.modes_today_focus),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "$goalPct%",
                        style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Text(
                    text = "${localizedCompactMinutes(todayFocusMins)} / ${localizedCompactMinutes(goalMinutes)}",
                    style = MaterialTheme.typography.headlineSmall.copy(fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.onSurface
                )
                LinearProgressIndicator(
                    progress = { (goalPct / 100f).coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )
                if (activeState == null) {
                    Spacer(Modifier.height(2.dp))
                    SanctuaryPrimaryButton(
                        text = stringResource(R.string.quick_study_duration, quickStudyMode.durationMin),
                        reduceMotion = reduceMotion,
                        leadingIcon = Icons.Default.PlayArrow,
                        onClick = { requestActivateMode(quickStudyMode) }
                    )
                }
            }
        }

        // Reviewable Versioned Preset Update Banner (when upgrading V2.1/V2.2 built-in lists safely)
        if (snap.presetUpdates.isNotEmpty()) {
            item {
                BotanicalCard(containerColor = extras.skyTint) {
                    Text(
                        text = stringResource(R.string.modes_preset_updates_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = extras.skyInk
                    )
                    Text(
                        text = pluralStringResource(
                            R.plurals.modes_preset_updates_desc,
                            snap.presetUpdates.size,
                            snap.presetUpdates.size
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = extras.skyInk.copy(alpha = 0.88f)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { showPresetUpdatesDialog = true },
                            shape = RoundedCornerShape(24.dp),
                            modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp)
                        ) {
                            Text(stringResource(R.string.modes_preset_review_btn))
                        }
                        TextButton(
                            onClick = { store.dismissPresetUpdatesAsync() },
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        ) {
                            Text(stringResource(R.string.modes_preset_dismiss_btn))
                        }
                    }
                }
            }
        }

        // Favourite Mode Tiles (3-col standard, 2-col or stacked responsively at >= 1.35x / narrow)
        item {
            val favSpec = rememberAdaptiveLayoutSpec()
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = stringResource(R.string.modes_fav_section),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                when (favSpec.favouriteColumns) {
                    1 -> {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            favouriteModes.forEach { mode ->
                                val (bg, fg) = modeCardTint(mode.category, mode.templateKey, customColorOverride(mode))
                                val isActive = activeState?.modeId == mode.id || (mode.id == "kids" && snap.parentConfig.kidsModeActive)
                                ModeAccentTile(
                                    title = localizedModeName(mode),
                                    subtitle = if (mode.id == "kids") stringResource(R.string.modes_tag_kids_short) else localizedCompactMinutes(mode.durationMin),
                                    icon = modeIconFor(mode.iconKey),
                                    containerColor = bg,
                                    contentColor = fg,
                                    isActive = isActive,
                                    onClick = { requestActivateMode(mode) },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                    2 -> {
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            maxItemsInEachRow = 2,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            favouriteModes.forEach { mode ->
                                val (bg, fg) = modeCardTint(mode.category, mode.templateKey, customColorOverride(mode))
                                val isActive = activeState?.modeId == mode.id || (mode.id == "kids" && snap.parentConfig.kidsModeActive)
                                ModeAccentTile(
                                    title = localizedModeName(mode),
                                    subtitle = if (mode.id == "kids") stringResource(R.string.modes_tag_kids_short) else localizedCompactMinutes(mode.durationMin),
                                    icon = modeIconFor(mode.iconKey),
                                    containerColor = bg,
                                    contentColor = fg,
                                    isActive = isActive,
                                    onClick = { requestActivateMode(mode) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                    else -> {
                        Row(
                            modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            favouriteModes.forEach { mode ->
                                val (bg, fg) = modeCardTint(mode.category, mode.templateKey, customColorOverride(mode))
                                val isActive = activeState?.modeId == mode.id || (mode.id == "kids" && snap.parentConfig.kidsModeActive)
                                ModeAccentTile(
                                    title = localizedModeName(mode),
                                    subtitle = if (mode.id == "kids") stringResource(R.string.modes_tag_kids_short) else localizedCompactMinutes(mode.durationMin),
                                    icon = modeIconFor(mode.iconKey),
                                    containerColor = bg,
                                    contentColor = fg,
                                    isActive = isActive,
                                    onClick = { requestActivateMode(mode) },
                                    modifier = Modifier.weight(1f).fillMaxHeight()
                                )
                            }
                        }
                    }
                }
            }
        }

        // Deterministic Local Mode Recommendation + Gentle Bedtime Cue (hidden in Simple View)
        if (!snap.easyViewEnabled) item {
            val nowLocal = remember(nowTickMs / 60_000L) { LocalDateTime.now() }
            val urgentExam = remember(snap.exams, today) {
                snap.exams.any { ex ->
                    runCatching { ChronoUnit.DAYS.between(today, LocalDate.parse(ex.examDate)) in 0..7 }.getOrDefault(false)
                }
            }
            val rec = remember(nowLocal.hour, nowLocal.dayOfWeek, urgentExam, snap.tasks.size, snap.youtubeItems.size, snap.studyPreferences) {
                ModeRecommendationEngine.recommend(
                    nowLocal = nowLocal,
                    hasUrgentExam = urgentExam,
                    pendingTasksCount = snap.tasks.count { !it.done },
                    approvedYouTubeCount = snap.youtubeItems.size,
                    studyPreferences = snap.studyPreferences
                )
            }
            val recMode = snap.modes.firstOrNull { it.id == rec.modeId && !it.futureScoped }
            val bedtimeHint = snap.gentleBedtimeReminder && (nowLocal.hour > 21 || (nowLocal.hour == 21 && nowLocal.minute >= 30))
            val targetMode = if (bedtimeHint) snap.modes.firstOrNull { it.id == "sleep" } ?: recMode else recMode
            if (targetMode != null) {
                val (bg, fg) = modeCardTint(targetMode.category, targetMode.templateKey, customColorOverride(targetMode))
                val reasonStr = when (if (bedtimeHint) "rec_reason_night" else rec.reasonKey) {
                    "rec_reason_night" -> stringResource(R.string.rec_reason_night)
                    "rec_reason_morning" -> stringResource(R.string.rec_reason_morning)
                    "rec_reason_exam" -> stringResource(R.string.rec_reason_exam)
                    "rec_reason_yt_study" -> stringResource(R.string.rec_reason_yt_study)
                    "rec_reason_weekend" -> stringResource(R.string.rec_reason_weekend)
                    "rec_reason_tasks" -> stringResource(R.string.rec_reason_tasks)
                    else -> stringResource(R.string.rec_reason_steady)
                }
                BotanicalCard(containerColor = bg) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SanctuaryStatusBadge(
                            text = stringResource(R.string.modes_recommended_title),
                            containerColor = fg.copy(alpha = 0.14f),
                            contentColor = fg,
                            leadingIcon = modeIconFor(targetMode.iconKey),
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = localizedCompactMinutes(targetMode.durationMin),
                            style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                            color = fg,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                    Text(localizedModeName(targetMode), style = MaterialTheme.typography.titleLarge, color = fg)
                    Text(reasonStr, style = MaterialTheme.typography.bodySmall, color = fg.copy(alpha = 0.85f))
                    OutlinedButton(
                        onClick = { requestActivateMode(targetMode) },
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp)
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.modes_template_start))
                    }
                }
            }
        }

        // Reusable Focus Session Templates
        if (!snap.easyViewEnabled && snap.sessionTemplates.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SanctuarySectionHeader(title = stringResource(R.string.modes_templates_title))
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(snap.sessionTemplates, key = { it.id }) { tpl: SessionTemplate ->
                            val modeRef = snap.modes.firstOrNull { it.id == tpl.modeId } ?: quickStudyMode
                            val (tBg, tFg) = modeCardTint(modeRef.category, modeRef.templateKey, customColorOverride(modeRef))
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = tBg,
                                modifier = Modifier.width(220.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = tpl.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = tFg,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    val subjLabel = if (tpl.subject == "General") stringResource(R.string.subject_general) else tpl.subject
                                    Text(
                                        text = "${localizedCompactMinutes(tpl.durationMin)} · $subjLabel",
                                        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                        color = tFg.copy(alpha = 0.85f),
                                        maxLines = 1
                                    )
                                    val cleanTplIntention = LivingPlantGrowth.stripPlantTag(tpl.intention)
                                    if (cleanTplIntention.isNotBlank()) {
                                        Text(
                                            text = cleanTplIntention,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = tFg.copy(alpha = 0.78f),
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Button(
                                            onClick = {
                                                if (snap.parentConfig.kidsModeActive) {
                                                    onNotice(context.getString(R.string.modes_kids_locked_notice))
                                                    onOpenKidsParent()
                                                } else if (modeRef.allowlistMode) {
                                                    val report = modeRef.validateAllowlist(installedPkgSet)
                                                    if (!report.safeToActivate) {
                                                        pendingAllowlistReview = modeRef to report
                                                    } else {
                                                        proceedTransitionAfterAllowlist(modeRef, tpl)
                                                    }
                                                } else {
                                                    proceedTransitionAfterAllowlist(modeRef, tpl)
                                                }
                                            },
                                            shape = RoundedCornerShape(20.dp),
                                            modifier = Modifier.weight(1f).defaultMinSize(minHeight = 40.dp)
                                        ) {
                                            Text(stringResource(R.string.modes_template_start))
                                        }
                                        if (tpl.id.startsWith("custom_tpl_")) {
                                            TextButton(
                                                onClick = { store.deleteSessionTemplateAsync(tpl.id) },
                                                modifier = Modifier.defaultMinSize(minHeight = 40.dp)
                                            ) {
                                                Text(stringResource(R.string.delete), color = MaterialTheme.colorScheme.error)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Progressive Disclosure Trigger Row: Built-in 24 Modes + Custom Modes
        item {
            val builtInCount = remember(snap.modes) {
                snap.modes.count { !it.futureScoped && !it.id.startsWith("custom_") }
            }
            val customCount = remember(snap.modes) {
                snap.modes.count { !it.futureScoped && it.id.startsWith("custom_") }
            }
            val librarySub = when {
                showLibrary -> stringResource(R.string.modes_hide_library)
                customCount > 0 -> pluralStringResource(R.plurals.modes_custom_sub_fmt, customCount, customCount)
                else -> stringResource(R.string.modes_library_title)
            }
            SanctuaryDividerListCard {
                SanctuarySettingsRow(
                    title = pluralStringResource(R.plurals.modes_all_count_fmt, builtInCount, builtInCount),
                    valueOrSubtitle = librarySub,
                    leadingIcon = Icons.Default.GridView,
                    showDividerAfter = true,
                    onClick = { showLibrary = !showLibrary }
                )
                SanctuarySettingsRow(
                    title = stringResource(R.string.modes_new_custom),
                    leadingIcon = Icons.Default.Add,
                    showDividerAfter = false,
                    onClick = { showCreateCustom = true }
                )
            }
        }

        // Expandable Complete 24-Mode Library
        if (showLibrary) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        label = { Text(stringResource(R.string.modes_search_hint)) },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    val filters = listOf(
                        "ALL" to stringResource(R.string.modes_filter_all_fmt, snap.modes.count { !it.futureScoped }),
                        "FAV" to stringResource(R.string.modes_filter_fav),
                        ModeCategory.STUDY.name to stringResource(R.string.modes_cat_study),
                        ModeCategory.DETOX.name to stringResource(R.string.modes_cat_detox),
                        ModeCategory.WELLBEING.name to stringResource(R.string.modes_cat_wellbeing),
                        ModeCategory.PRODUCTIVITY.name to stringResource(R.string.modes_cat_productivity),
                        ModeCategory.FAMILY.name to stringResource(R.string.modes_cat_family),
                        ModeCategory.SAFETY.name to stringResource(R.string.modes_cat_safety),
                        ModeCategory.CUSTOM.name to stringResource(R.string.modes_cat_custom)
                    )
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(vertical = 2.dp)
                    ) {
                        items(filters, key = { it.first }) { (key, label) ->
                            FilterChip(
                                selected = selectedCategory == key,
                                onClick = { selectedCategory = key },
                                label = { Text(label) }
                            )
                        }
                    }
                }
            }

            items(filtered, key = { it.id }) { mode ->
                ModeCardRow(
                    mode = mode,
                    isActive = activeState?.modeId == mode.id || (mode.id == "kids" && snap.parentConfig.kidsModeActive),
                    onActivate = { requestActivateMode(mode) },
                    onCustomize = {
                        if (mode.futureScoped) showFutureDialog = true
                        else if (mode.id == "kids") onOpenKidsParent()
                        else editingMode = mode
                    },
                    onToggleFavorite = { store.toggleModeFavoriteAsync(mode.id) }
                )
            }
            if (futureModes.isNotEmpty() && query.isBlank() && selectedCategory == "ALL") {
                item {
                    BotanicalCard(containerColor = MaterialTheme.colorScheme.surfaceVariant) {
                        Text(
                            text = stringResource(R.string.modes_future_section_title),
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = stringResource(R.string.modes_future_group_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        futureModes.forEach { future ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { showFutureDialog = true }
                                    .padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = localizedModeName(future),
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(Modifier.width(8.dp))
                                Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.secondaryContainer) {
                                    Text(
                                        text = stringResource(R.string.modes_tag_future),
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(12.dp)) }
    }

    editingMode?.let { mode ->
        ModeCustomizeDialog(
            mode = mode,
            apps = apps,
            onDismiss = { editingMode = null },
            onSave = { updated ->
                store.saveModeAsync(updated)
                editingMode = null
                onNotice(context.getString(R.string.modes_notice_saved_fmt, LocaleHelper.localizedModeName(context, updated)))
            },
            onDelete = if (mode.id.startsWith("custom_")) {
                {
                    store.deleteCustomModeAsync(mode.id)
                    editingMode = null
                }
            } else null,
            onResetDefaults = if (!mode.id.startsWith("custom_") && !mode.futureScoped) {
                {
                    val modeName = LocaleHelper.localizedModeName(context, mode)
                    store.resetModeToRecommendedDefaultsAsync(mode.id)
                    editingMode = null
                    onNotice(context.getString(R.string.modes_reset_done_fmt, modeName))
                }
            } else null
        )
    }

    if (showPresetUpdatesDialog && snap.presetUpdates.isNotEmpty()) {
        val appLabelMap = remember(apps) { apps.associate { it.pkg to it.label } }
        fun friendlyPresetPkg(pkg: String): String = appLabelMap[pkg] ?: when (pkg) {
            "com.dts.freefiremax" -> "Free Fire MAX"
            "com.ludo.king" -> "Ludo King"
            "com.JindoBlu.FourPlayers" -> "1 2 3 4 Player Games"
            "in.startv.hotstar" -> "JioHotstar"
            "com.jio.media.ondemand" -> "JioCinema"
            "org.readera" -> "ReadEra"
            "com.flyersoft.moonreader" -> "Moon+ Reader"
            else -> pkg.substringAfterLast('.').replaceFirstChar { it.uppercase() }
        }
        AlertDialog(
            onDismissRequest = { showPresetUpdatesDialog = false },
            title = { Text(stringResource(R.string.modes_preset_dialog_title)) },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = stringResource(R.string.modes_preset_dialog_intro),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    snap.presetUpdates.forEach { upd ->
                        val modeObj = snap.modes.firstOrNull { it.id == upd.modeId }
                        val title = modeObj?.let { localizedModeName(it) } ?: upd.modeName
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                Text(
                                    text = pluralStringResource(
                                        R.plurals.modes_preset_add_count_fmt,
                                        upd.addedApps.size,
                                        upd.addedApps.size
                                    ),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                if (upd.installedAddedApps.isNotEmpty()) {
                                    Text(
                                        text = stringResource(
                                            R.string.modes_preset_installed_fmt,
                                            upd.installedAddedApps.joinToString(", ") { friendlyPresetPkg(it) }
                                        ),
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                                if (upd.customized) {
                                    Text(
                                        text = stringResource(R.string.modes_preset_customized_note),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        store.acceptPresetUpdatesAsync()
                        showPresetUpdatesDialog = false
                        onNotice(context.getString(R.string.modes_preset_updated_notice))
                    }
                ) {
                    Text(stringResource(R.string.modes_preset_accept_all))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        store.dismissPresetUpdatesAsync()
                        showPresetUpdatesDialog = false
                    }
                ) {
                    Text(stringResource(R.string.modes_preset_dismiss_btn))
                }
            }
        )
    }

    if (showCreateCustom) {
        CreateCustomModeDialog(
            apps = apps,
            onDismiss = { showCreateCustom = false },
            onCreate = { name, category, iconKey, colorHex, durationMin, selectedApps, allowlist, strict, schedEnabled, schedStartMin, schedEndMin, schedDays ->
                store.createCustomModeAsync(
                    name = name,
                    iconKey = iconKey,
                    colorHex = colorHex,
                    durationMin = durationMin,
                    apps = selectedApps,
                    allowlist = allowlist,
                    strict = strict,
                    category = category,
                    scheduleEnabled = schedEnabled,
                    scheduleStartMin = schedStartMin,
                    scheduleEndMin = schedEndMin,
                    scheduleDays = schedDays
                )
                showCreateCustom = false
                onNotice(context.getString(R.string.modes_notice_created))
            }
        )
    }

    if (confirmStop && activeState != null) {
        val nowEl = remember(nowTickMs) { android.os.SystemClock.elapsedRealtime() }
        val waitSecs = (((unlockElapsed - nowEl) + 999L) / 1000L).coerceAtLeast(0L)
        AlertDialog(
            onDismissRequest = { confirmStop = false },
            title = { Text(stringResource(R.string.strict_exit_dialog_title)) },
            text = {
                Text(
                    if (waitSecs > 0L) pluralStringResource(R.plurals.focus_end_dialog_wait_fmt, waitSecs.toInt(), waitSecs.toInt())
                    else stringResource(R.string.focus_end_dialog_ready)
                )
            },
            confirmButton = {
                TextButton(
                    enabled = waitSecs == 0L,
                    onClick = {
                        val proof = StrictExitProof(
                            sessionId = stopSessionId,
                            issuedAtWallMs = stopIssuedAt,
                            unlockAtWallMs = unlockAt,
                            issuedAtElapsedMs = stopIssuedElapsed,
                            unlockAtElapsedMs = unlockElapsed,
                            expectedAction = com.stillfocus.core.TransitionAction.FINISH_EARLY,
                            bootCount = com.stillfocus.app.bootCount(context),
                            nonce = java.util.UUID.randomUUID().toString()
                        )
                        confirmStop = false
                        val pinLockedNotice = context.getString(R.string.modes_kids_locked_notice)
                        store.finishActiveModeAsync(complete = false, strictExitProof = proof) { res ->
                            if (res == com.stillfocus.core.TransitionResult.RequiresCaregiverPin) {
                                onNotice(pinLockedNotice)
                                onOpenKidsParent()
                            }
                        }
                    }
                ) { Text(stringResource(R.string.focus_end_confirm)) }
            },
            dismissButton = {
                TextButton(onClick = { confirmStop = false }) {
                    Text(stringResource(R.string.focus_keep_going))
                }
            }
        )
    }

    pendingStrictSwitch?.let { prompt ->
        val nowEl = remember(nowTickMs) { android.os.SystemClock.elapsedRealtime() }
        val waitSecs = (((prompt.unlockAtElapsedMs - nowEl) + 999L) / 1000L).coerceAtLeast(0L)
        val targetName = prompt.templateOverride?.name ?: localizedModeName(prompt.targetMode)
        val targetMins = prompt.templateOverride?.durationMin ?: prompt.targetMode.durationMin
        AlertDialog(
            onDismissRequest = { pendingStrictSwitch = null },
            title = { Text(stringResource(R.string.strict_exit_dialog_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        stringResource(
                            R.string.modes_strict_switch_desc_fmt,
                            targetName,
                            targetMins
                        )
                    )
                    Text(
                        if (waitSecs > 0L) pluralStringResource(R.plurals.focus_end_dialog_wait_fmt, waitSecs.toInt(), waitSecs.toInt())
                        else stringResource(R.string.focus_end_dialog_ready),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = waitSecs == 0L,
                    onClick = {
                        val proof = StrictExitProof(
                            sessionId = prompt.sessionId,
                            issuedAtWallMs = prompt.issuedAtWallMs,
                            unlockAtWallMs = prompt.unlockAtWallMs,
                            issuedAtElapsedMs = prompt.issuedAtElapsedMs,
                            unlockAtElapsedMs = prompt.unlockAtElapsedMs,
                            expectedAction = com.stillfocus.core.TransitionAction.SWITCH_MODE,
                            bootCount = com.stillfocus.app.bootCount(context),
                            nonce = java.util.UUID.randomUUID().toString()
                        )
                        pendingStrictSwitch = null
                        onActivateMode(prompt.targetMode, true, proof, prompt.templateOverride)
                    }
                ) { Text(stringResource(R.string.modes_switch_confirm)) }
            },
            dismissButton = {
                TextButton(onClick = { pendingStrictSwitch = null }) {
                    Text(stringResource(R.string.focus_keep_going))
                }
            }
        )
    }

    pendingReplaceMode?.let { prompt ->
        val target = prompt.targetMode
        val targetName = prompt.templateOverride?.name ?: localizedModeName(target)
        val targetMins = prompt.templateOverride?.durationMin ?: target.durationMin
        AlertDialog(
            onDismissRequest = { pendingReplaceMode = null },
            title = { Text(stringResource(R.string.modes_switch_title)) },
            text = {
                Text(stringResource(R.string.modes_switch_desc_fmt, targetName, targetMins))
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingReplaceMode = null
                        onActivateMode(target, true, null, prompt.templateOverride)
                    }
                ) { Text(stringResource(R.string.modes_switch_confirm)) }
            },
            dismissButton = {
                TextButton(onClick = { pendingReplaceMode = null }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }

    pendingAllowlistReview?.let { (mode, report) ->
        val modeName = localizedModeName(mode)
        val appLabelMap = remember(apps) { apps.associate { it.pkg to it.label } }
        fun friendlyPkg(pkg: String): String = appLabelMap[pkg] ?: when (pkg) {
            "com.amazon.kindle" -> "Amazon Kindle"
            "com.google.android.apps.books" -> "Google Play Books"
            "com.adobe.reader" -> "Adobe Acrobat"
            else -> pkg.substringAfterLast('.').replaceFirstChar { it.uppercase() }
        }
        AlertDialog(
            onDismissRequest = { pendingAllowlistReview = null },
            title = { Text(stringResource(R.string.allowlist_review_title_fmt, modeName)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        stringResource(
                            if (report.safeToActivate) R.string.allowlist_review_ready_desc
                            else R.string.allowlist_review_empty_desc
                        ),
                        style = MaterialTheme.typography.bodySmall
                    )
                    if (report.installedApprovedApps.isNotEmpty()) {
                        Text(stringResource(R.string.allowlist_installed_label), style = MaterialTheme.typography.labelMedium)
                        Text(
                            report.installedApprovedApps.joinToString(", ") { friendlyPkg(it) },
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    if (report.unavailableApprovedApps.isNotEmpty()) {
                        Text(stringResource(R.string.allowlist_missing_label), style = MaterialTheme.typography.labelMedium)
                        Text(
                            report.unavailableApprovedApps.joinToString(", ") { friendlyPkg(it) },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        stringResource(R.string.allowlist_system_label),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            },
            confirmButton = {
                if (report.safeToActivate) {
                    TextButton(
                        onClick = {
                            pendingAllowlistReview = null
                            proceedTransitionAfterAllowlist(mode)
                        }
                    ) { Text(stringResource(R.string.allowlist_confirm_start_cta)) }
                } else {
                    TextButton(
                        onClick = {
                            pendingAllowlistReview = null
                            editingMode = mode
                        }
                    ) { Text(stringResource(R.string.allowlist_pick_apps_cta)) }
                }
            },
            dismissButton = {
                Row {
                    if (report.safeToActivate) {
                        TextButton(
                            onClick = {
                                pendingAllowlistReview = null
                                editingMode = mode
                            }
                        ) { Text(stringResource(R.string.allowlist_pick_apps_cta)) }
                    }
                    TextButton(onClick = { pendingAllowlistReview = null }) {
                        Text(stringResource(R.string.cancel))
                    }
                }
            }
        )
    }

    if (showFutureDialog) {
        AlertDialog(
            onDismissRequest = { showFutureDialog = false },
            title = { Text(stringResource(R.string.modes_future_badge)) },
            text = { Text(stringResource(R.string.modes_future_desc)) },
            confirmButton = {
                TextButton(onClick = { showFutureDialog = false }) {
                    Text(stringResource(R.string.ok))
                }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ModeCardRow(
    mode: ModeConfig,
    isActive: Boolean,
    onActivate: () -> Unit,
    onCustomize: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    val isCustomTint = mode.id.startsWith("custom_") ||
        ModeCatalog.defaultModes().firstOrNull { it.id == mode.id }?.colorHex?.equals(mode.colorHex, ignoreCase = true) != true
    val (tintBg, tintFg) = modeCardTint(mode.category, mode.templateKey, if (isCustomTint) mode.colorHex else null)

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = if (isActive) LocalFocusExtras.current.matchaSoft else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (isActive) 1.5.dp else 1.dp,
            color = if (isActive) MaterialTheme.colorScheme.primary else LocalFocusExtras.current.hairlineBorder
        )
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(tintBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(modeIconFor(mode.iconKey), contentDescription = null, tint = tintFg)
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(localizedModeName(mode), style = MaterialTheme.typography.titleMedium)
                    val meta = buildList {
                        add(localizedCategoryName(mode.category))
                        if (mode.futureScoped) add(stringResource(R.string.modes_tag_future))
                        else add(stringResource(R.string.focus_min_short_fmt, mode.durationMin))
                        if (mode.strictMode) add(stringResource(R.string.modes_tag_strict))
                        if (mode.scheduleEnabled) add(stringResource(R.string.modes_tag_scheduled))
                    }.joinToString(" · ")
                    Text(meta, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(onClick = onToggleFavorite, modifier = Modifier.size(48.dp)) {
                    Icon(
                        imageVector = if (mode.favorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        contentDescription = stringResource(R.string.modes_fav_desc),
                        tint = if (mode.favorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            val tags = buildList {
                if (mode.allowlistMode) add(stringResource(R.string.modes_tag_allowlist))
                if (mode.blockShorts || mode.blockReels) add(stringResource(R.string.modes_tag_shorts_reels))
                if (mode.youtubeStudyOnly) add(stringResource(R.string.modes_tag_yt_study))
                if (mode.blockUnsafeDomains) add(stringResource(R.string.modes_tag_safe_browsing))
                if (mode.dndSuggested) add(stringResource(R.string.modes_tag_auto_dnd))
                if (mode.requiresKidsPinToExit) add(stringResource(R.string.modes_tag_kids_pin))
            }
            AnimatedVisibility(visible = tags.isNotEmpty()) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    tags.forEach { ModeTag(it) }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = onCustomize,
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp)
                ) {
                    Text(stringResource(R.string.modes_edit))
                }
                Button(
                    onClick = onActivate,
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp)
                ) {
                    Text(if (mode.futureScoped) stringResource(R.string.modes_preview_btn) else stringResource(R.string.modes_start))
                }
            }
        }
    }
}

@Composable
private fun ModeTag(label: String) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

private val MODE_COLOR_PALETTE = listOf(
    "#204A39", "#3A6351", "#456D59", "#1D4E89",
    "#5A4D7C", "#946421", "#BA433D", "#2F4858"
)

private val MODE_ICON_CHOICES = listOf(
    "book", "bolt", "timer", "school", "work", "bedtime",
    "detox", "web_study", "games", "sunny", "family", "weekend",
    "spa", "air", "tune"
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun ModeCustomizeDialog(
    mode: ModeConfig,
    apps: List<InstalledAppInfo>,
    onDismiss: () -> Unit,
    onSave: (ModeConfig) -> Unit,
    onDelete: (() -> Unit)?,
    onResetDefaults: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val localizedDefaultName = remember(mode) { LocaleHelper.localizedModeName(context, mode) }
    var name by remember { mutableStateOf(mode.name) }
    var iconKey by remember { mutableStateOf(mode.iconKey) }
    var colorHex by remember { mutableStateOf(mode.colorHex) }
    var duration by remember { mutableIntStateOf(mode.durationMin) }
    var allowlist by remember { mutableStateOf(mode.allowlistMode) }
    var strict by remember { mutableStateOf(mode.strictMode) }
    var allowPause by remember { mutableStateOf(mode.allowPauseResume) }
    var blockShorts by remember { mutableStateOf(mode.blockShorts) }
    var blockReels by remember { mutableStateOf(mode.blockReels) }
    var youtubeStudy by remember { mutableStateOf(mode.youtubeStudyOnly) }
    var browserAllowlist by remember { mutableStateOf(mode.browserAllowlistMode) }
    var blockUnsafe by remember { mutableStateOf(mode.blockUnsafeDomains) }
    var dndSuggested by remember { mutableStateOf(mode.dndSuggested) }
    var selectedApps by remember { mutableStateOf(mode.apps) }
    var pauseApps by remember { mutableStateOf(mode.mindfulPauseApps) }
    var appLimitsMin by remember { mutableStateOf(mode.appLimitsMin) }
    var appLaunchLimits by remember { mutableStateOf(mode.appLaunchLimits) }
    var domainsText by remember { mutableStateOf(mode.domains.joinToString(", ")) }
    var scheduleEnabled by remember { mutableStateOf(mode.scheduleEnabled) }
    var scheduleStartMin by remember { mutableIntStateOf(mode.scheduleStartMin) }
    var scheduleEndMin by remember { mutableIntStateOf(mode.scheduleEndMin) }
    var scheduleDays by remember { mutableStateOf(mode.scheduleDays) }

    var showAppPicker by remember { mutableStateOf(false) }
    var showPausePicker by remember { mutableStateOf(false) }
    var showLimitTargetPicker by remember { mutableStateOf(false) }
    var editingLimitPkg by remember { mutableStateOf<String?>(null) }
    var pickingScheduleStart by remember { mutableStateOf(false) }
    var pickingScheduleEnd by remember { mutableStateOf(false) }

    val parsedDomains = remember(domainsText) { parseDomainRuleInput(domainsText) }
    val invalidDomains = parsedDomains.rejected
    val invalidEmptyAllowlist = allowlist && selectedApps.isEmpty() && !blockShorts && !blockReels && !youtubeStudy
    val invalidSchedule = scheduleEnabled && (scheduleStartMin == scheduleEndMin || scheduleDays.isEmpty())
    val appLabelMap = remember(apps) { apps.associate { it.pkg to it.label } }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(localizedDefaultName) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .imePadding()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(R.string.modes_customize_name_hint)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(stringResource(R.string.modes_customize_color), style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    maxItemsInEachRow = 4,
                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val colorTitle = stringResource(R.string.modes_customize_color)
                    MODE_COLOR_PALETTE.forEachIndexed { idx, hex ->
                        val swatchColor = remember(hex) { runCatching { Color(hex.toColorInt()) }.getOrDefault(Color(0xFF204A39)) }
                        val isSwatchSelected = colorHex.equals(hex, ignoreCase = true)
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .semantics {
                                    contentDescription = "$colorTitle ${idx + 1}"
                                    selected = isSwatchSelected
                                }
                                .clickable(role = Role.RadioButton) { colorHex = hex },
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(swatchColor),
                                contentAlignment = Alignment.Center
                            ) {
                                if (isSwatchSelected) {
                                    Icon(Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
                Text(stringResource(R.string.modes_customize_icon), style = MaterialTheme.typography.labelLarge)
                val iconTitle = stringResource(R.string.modes_customize_icon)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    items(MODE_ICON_CHOICES, key = { it }) { key ->
                        val isIconSelected = iconKey == key
                        val iconReadable = key.replace('_', ' ')
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .semantics {
                                    contentDescription = "$iconTitle: $iconReadable"
                                    selected = isIconSelected
                                }
                                .clickable(role = Role.RadioButton) { iconKey = key },
                            contentAlignment = Alignment.Center
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = if (isIconSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                                border = if (isIconSelected) BorderStroke(1.dp, MaterialTheme.colorScheme.primary) else null,
                                modifier = Modifier.size(40.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(modeIconFor(key), contentDescription = null, modifier = Modifier.size(20.dp))
                                }
                            }
                        }
                    }
                }
                Text(stringResource(R.string.modes_customize_duration_fmt, duration), style = MaterialTheme.typography.bodyMedium)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf(15, 25, 50, 90, 180, 360).forEach { mins ->
                        FilterChip(
                            selected = duration == mins,
                            onClick = { duration = mins },
                            label = { Text(stringResource(R.string.focus_min_short_fmt, mins)) }
                        )
                    }
                }
                SanctuaryDurationSlider(
                    value = duration.toFloat(),
                    onValueChange = { duration = ((it / 5f).roundToInt() * 5).coerceIn(5, 720) },
                    valueRange = 5f..720f
                )
                AccessibleSwitchRow(stringResource(R.string.modes_customize_allowlist), allowlist) { allowlist = it }
                if (invalidEmptyAllowlist) {
                    Text(
                        text = stringResource(R.string.modes_customize_empty_allowlist_warn),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
                AccessibleSwitchRow(stringResource(R.string.modes_customize_strict), strict) { strict = it }
                AccessibleSwitchRow(stringResource(R.string.modes_customize_pause_resume), allowPause) { allowPause = it }
                AccessibleSwitchRow(stringResource(R.string.modes_customize_shorts), blockShorts) { blockShorts = it }
                AccessibleSwitchRow(stringResource(R.string.modes_customize_reels), blockReels) { blockReels = it }
                AccessibleSwitchRow(stringResource(R.string.modes_customize_yt_study), youtubeStudy) { youtubeStudy = it }
                AccessibleSwitchRow(stringResource(R.string.modes_customize_browser_allowlist), browserAllowlist) { browserAllowlist = it }
                AccessibleSwitchRow(stringResource(R.string.modes_customize_safe_browsing), blockUnsafe) { blockUnsafe = it }
                AccessibleSwitchRow(stringResource(R.string.modes_customize_dnd), dndSuggested) { dndSuggested = it }

                OutlinedTextField(
                    value = domainsText,
                    onValueChange = { domainsText = it },
                    label = { Text(stringResource(R.string.modes_customize_domains_hint)) },
                    isError = invalidDomains.isNotEmpty(),
                    supportingText = if (invalidDomains.isNotEmpty()) {
                        {
                            Text(
                                text = stringResource(R.string.modes_domains_invalid_fmt, invalidDomains.joinToString(", ")),
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    } else null,
                    modifier = Modifier.fillMaxWidth()
                )

                AccessibleSwitchRow(stringResource(R.string.modes_customize_schedule_enable), scheduleEnabled) { scheduleEnabled = it }
                if (scheduleEnabled) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { pickingScheduleStart = true }, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Default.Schedule, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(stringResource(R.string.time_start_prefix, "%02d:%02d".format(scheduleStartMin / 60, scheduleStartMin % 60)))
                        }
                        OutlinedButton(onClick = { pickingScheduleEnd = true }, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Default.Schedule, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(stringResource(R.string.time_end_prefix, "%02d:%02d".format(scheduleEndMin / 60, scheduleEndMin % 60)))
                        }
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        DayOfWeek.entries.forEach { dow ->
                            FilterChip(
                                selected = dow in scheduleDays,
                                onClick = {
                                    scheduleDays = if (dow in scheduleDays) scheduleDays - dow else scheduleDays + dow
                                },
                                label = { Text(dow.getDisplayName(TextStyle.SHORT, Locale.getDefault())) }
                            )
                        }
                    }
                    if (invalidSchedule) {
                        Text(
                            text = stringResource(R.string.time_equal_error),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }

                OutlinedButton(
                    onClick = { showAppPicker = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(stringResource(R.string.modes_customize_choose_apps_fmt, selectedApps.size))
                }
                OutlinedButton(
                    onClick = { showPausePicker = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(stringResource(R.string.modes_customize_choose_pause_apps_fmt, pauseApps.size))
                }

                Text(stringResource(R.string.modes_customize_app_limits_title), style = MaterialTheme.typography.labelLarge)
                OutlinedButton(
                    onClick = { showLimitTargetPicker = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(stringResource(R.string.modes_customize_app_limits_add))
                }
                val cappedPkgs = (appLimitsMin.keys + appLaunchLimits.keys).distinct().sorted()
                cappedPkgs.forEach { pkg ->
                    val mins = appLimitsMin[pkg] ?: 0
                    val opens = appLaunchLimits[pkg] ?: 0
                    val label = appLabelMap[pkg] ?: pkg
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = pluralStringResource(R.plurals.modes_customize_app_limit_fmt, opens, label, mins, opens),
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(
                            onClick = { editingLimitPkg = pkg },
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        ) {
                            Text(stringResource(R.string.modes_edit))
                        }
                    }
                }

                if (onResetDefaults != null) {
                    OutlinedButton(
                        onClick = onResetDefaults,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp)
                    ) {
                        Text(stringResource(R.string.modes_reset_defaults))
                    }
                }

                if (onDelete != null) {
                    TextButton(onClick = onDelete) {
                        Icon(Icons.Default.Delete, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text(stringResource(R.string.modes_customize_delete), color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !invalidEmptyAllowlist && !invalidSchedule && invalidDomains.isEmpty(),
                onClick = {
                    val cleanDomains = parsedDomains.normalized
                    onSave(
                        mode.copy(
                            name = name.trim().ifBlank { mode.name }.take(40),
                            iconKey = iconKey,
                            colorHex = colorHex,
                            durationMin = duration.coerceIn(5, 720),
                            allowlistMode = allowlist,
                            strictMode = strict,
                            allowPauseResume = allowPause,
                            blockShorts = blockShorts,
                            blockReels = blockReels,
                            youtubeStudyOnly = youtubeStudy,
                            browserAllowlistMode = browserAllowlist,
                            blockUnsafeDomains = blockUnsafe,
                            dndSuggested = dndSuggested,
                            apps = selectedApps,
                            mindfulPauseApps = pauseApps,
                            appLimitsMin = appLimitsMin,
                            appLaunchLimits = appLaunchLimits,
                            domains = cleanDomains,
                            scheduleEnabled = scheduleEnabled,
                            scheduleStartMin = scheduleStartMin,
                            scheduleEndMin = scheduleEndMin,
                            scheduleDays = scheduleDays
                        )
                    )
                }
            ) { Text(stringResource(R.string.ok)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        }
    )

    if (showAppPicker) {
        SearchableAppPickerDialog(
            title = stringResource(R.string.modes_customize_choose_apps_fmt, selectedApps.size),
            apps = apps,
            selectedPackages = selectedApps,
            onTogglePackage = { pkg ->
                selectedApps = if (pkg in selectedApps) selectedApps - pkg else selectedApps + pkg
            },
            onClearAll = { selectedApps = emptySet() },
            onDismiss = { showAppPicker = false }
        )
    }

    if (showPausePicker) {
        SearchableAppPickerDialog(
            title = stringResource(R.string.modes_customize_choose_pause_apps_fmt, pauseApps.size),
            apps = apps,
            selectedPackages = pauseApps,
            onTogglePackage = { pkg ->
                pauseApps = if (pkg in pauseApps) pauseApps - pkg else pauseApps + pkg
            },
            onClearAll = { pauseApps = emptySet() },
            onDismiss = { showPausePicker = false }
        )
    }

    if (showLimitTargetPicker) {
        SearchableAppPickerDialog(
            title = stringResource(R.string.modes_customize_app_limits_add),
            apps = apps,
            selectedPackages = appLimitsMin.keys + appLaunchLimits.keys,
            singleSelect = true,
            onTogglePackage = { pkg -> editingLimitPkg = pkg },
            onDismiss = { showLimitTargetPicker = false }
        )
    }

    editingLimitPkg?.let { targetPkg ->
        val targetLabel = appLabelMap[targetPkg] ?: targetPkg
        var mins by remember(targetPkg) { mutableIntStateOf(appLimitsMin[targetPkg] ?: 0) }
        var opens by remember(targetPkg) { mutableIntStateOf(appLaunchLimits[targetPkg] ?: 0) }
        AlertDialog(
            onDismissRequest = { editingLimitPkg = null },
            title = { Text(targetLabel) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.block_daily_limit), style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(0, 15, 30, 60, 120).forEach { m ->
                            FilterChip(
                                selected = mins == m,
                                onClick = { mins = m },
                                label = { Text(if (m == 0) stringResource(R.string.limit_off) else stringResource(R.string.focus_min_short_fmt, m)) }
                            )
                        }
                    }
                    Text(stringResource(R.string.modes_customize_app_limits_title), style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(0, 5, 10, 20, 30).forEach { o ->
                            FilterChip(
                                selected = opens == o,
                                onClick = { opens = o },
                                label = { Text(if (o == 0) stringResource(R.string.limit_off) else "$o") }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        appLimitsMin = appLimitsMin.toMutableMap().apply {
                            if (mins <= 0) remove(targetPkg) else put(targetPkg, mins)
                        }
                        appLaunchLimits = appLaunchLimits.toMutableMap().apply {
                            if (opens <= 0) remove(targetPkg) else put(targetPkg, opens)
                        }
                        editingLimitPkg = null
                    }
                ) { Text(stringResource(R.string.ok)) }
            },
            dismissButton = {
                TextButton(onClick = { editingLimitPkg = null }) { Text(stringResource(R.string.cancel)) }
            }
        )
    }

    if (pickingScheduleStart) {
        val state = rememberTimePickerState(scheduleStartMin / 60, scheduleStartMin % 60, is24Hour = true)
        AlertDialog(
            onDismissRequest = { pickingScheduleStart = false },
            title = { Text(stringResource(R.string.time_start_prefix, "")) },
            text = { TimePicker(state = state) },
            confirmButton = {
                Button(onClick = {
                    scheduleStartMin = state.hour * 60 + state.minute
                    pickingScheduleStart = false
                }) { Text(stringResource(R.string.ok)) }
            },
            dismissButton = {
                TextButton(onClick = { pickingScheduleStart = false }) { Text(stringResource(R.string.cancel)) }
            }
        )
    }

    if (pickingScheduleEnd) {
        val state = rememberTimePickerState(scheduleEndMin / 60, scheduleEndMin % 60, is24Hour = true)
        AlertDialog(
            onDismissRequest = { pickingScheduleEnd = false },
            title = { Text(stringResource(R.string.time_end_prefix, "")) },
            text = { TimePicker(state = state) },
            confirmButton = {
                Button(onClick = {
                    scheduleEndMin = state.hour * 60 + state.minute
                    pickingScheduleEnd = false
                }) { Text(stringResource(R.string.ok)) }
            },
            dismissButton = {
                TextButton(onClick = { pickingScheduleEnd = false }) { Text(stringResource(R.string.cancel)) }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun CreateCustomModeDialog(
    apps: List<InstalledAppInfo>,
    onDismiss: () -> Unit,
    onCreate: (
        name: String,
        category: ModeCategory,
        iconKey: String,
        colorHex: String,
        durationMin: Int,
        apps: Set<String>,
        allowlist: Boolean,
        strict: Boolean,
        scheduleEnabled: Boolean,
        scheduleStartMin: Int,
        scheduleEndMin: Int,
        scheduleDays: Set<DayOfWeek>
    ) -> Unit
) {
    var step by remember { mutableIntStateOf(1) }
    var name by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(ModeCategory.CUSTOM) }
    var iconKey by remember { mutableStateOf("tune") }
    var colorHex by remember { mutableStateOf("#234C3A") }
    var duration by remember { mutableIntStateOf(30) }
    var allowlist by remember { mutableStateOf(false) }
    var strict by remember { mutableStateOf(false) }
    var selectedApps by remember { mutableStateOf<Set<String>>(emptySet()) }
    var scheduleEnabled by remember { mutableStateOf(false) }
    var scheduleStartMin by remember { mutableIntStateOf(9 * 60) }
    var scheduleEndMin by remember { mutableIntStateOf(17 * 60) }
    var scheduleDays by remember { mutableStateOf(DayOfWeek.entries.toSet()) }
    var pickingStart by remember { mutableStateOf(false) }
    var pickingEnd by remember { mutableStateOf(false) }
    var showAppPicker by remember { mutableStateOf(false) }
    val invalidAllowlist = allowlist && selectedApps.isEmpty()
    val invalidSchedule = scheduleEnabled && (scheduleStartMin == scheduleEndMin || scheduleDays.isEmpty())

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(stringResource(R.string.modes_new_custom))
                Text(
                    text = stringResource(R.string.modes_builder_step_fmt, step, 4),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .imePadding()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                when (step) {
                    1 -> {
                        Text(stringResource(R.string.modes_builder_step1_title), style = MaterialTheme.typography.titleSmall)
                        OutlinedTextField(
                            value = name,
                            onValueChange = { name = it },
                            label = { Text(stringResource(R.string.modes_customize_name_hint)) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(stringResource(R.string.modes_builder_purpose_label), style = MaterialTheme.typography.labelLarge)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            listOf(
                                ModeCategory.STUDY,
                                ModeCategory.DETOX,
                                ModeCategory.WELLBEING,
                                ModeCategory.PRODUCTIVITY,
                                ModeCategory.CUSTOM
                            ).forEach { cat ->
                                FilterChip(
                                    selected = category == cat,
                                    onClick = { category = cat },
                                    label = { Text(localizedCategoryName(cat)) }
                                )
                            }
                        }
                    }
                    2 -> {
                        Text(stringResource(R.string.modes_builder_step2_title), style = MaterialTheme.typography.titleSmall)
                        AccessibleSwitchRow(stringResource(R.string.modes_customize_allowlist), allowlist) { allowlist = it }
                        if (invalidAllowlist) {
                            Text(
                                text = stringResource(R.string.modes_customize_empty_allowlist_warn),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                        OutlinedButton(onClick = { showAppPicker = true }, modifier = Modifier.fillMaxWidth()) {
                            Text(stringResource(R.string.modes_customize_choose_apps_fmt, selectedApps.size))
                        }
                    }
                    3 -> {
                        Text(stringResource(R.string.modes_builder_step3_title), style = MaterialTheme.typography.titleSmall)
                        Text(stringResource(R.string.modes_customize_duration_fmt, duration), style = MaterialTheme.typography.bodyMedium)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            listOf(15, 25, 45, 60, 120).forEach { mins ->
                                FilterChip(
                                    selected = duration == mins,
                                    onClick = { duration = mins },
                                    label = { Text(stringResource(R.string.focus_min_short_fmt, mins)) }
                                )
                            }
                        }
                        SanctuaryDurationSlider(
                            value = duration.toFloat(),
                            onValueChange = { duration = ((it / 5f).roundToInt() * 5).coerceIn(5, 720) },
                            valueRange = 5f..720f
                        )
                        AccessibleSwitchRow(stringResource(R.string.modes_customize_schedule_enable), scheduleEnabled) { scheduleEnabled = it }
                        if (scheduleEnabled) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = { pickingStart = true }, modifier = Modifier.weight(1f)) {
                                    Text(stringResource(R.string.time_start_prefix, "%02d:%02d".format(scheduleStartMin / 60, scheduleStartMin % 60)))
                                }
                                OutlinedButton(onClick = { pickingEnd = true }, modifier = Modifier.weight(1f)) {
                                    Text(stringResource(R.string.time_end_prefix, "%02d:%02d".format(scheduleEndMin / 60, scheduleEndMin % 60)))
                                }
                            }
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                DayOfWeek.entries.forEach { dow ->
                                    FilterChip(
                                        selected = dow in scheduleDays,
                                        onClick = { scheduleDays = if (dow in scheduleDays) scheduleDays - dow else scheduleDays + dow },
                                        label = { Text(dow.getDisplayName(TextStyle.SHORT, Locale.getDefault())) }
                                    )
                                }
                            }
                            if (invalidSchedule) {
                                Text(stringResource(R.string.time_equal_error), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                    else -> {
                        Text(stringResource(R.string.modes_builder_step4_title), style = MaterialTheme.typography.titleSmall)
                        Text(stringResource(R.string.modes_customize_color), style = MaterialTheme.typography.labelLarge)
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            maxItemsInEachRow = 4,
                            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            val builderColorTitle = stringResource(R.string.modes_customize_color)
                            MODE_COLOR_PALETTE.forEachIndexed { idx, hex ->
                                val swatchColor = remember(hex) { runCatching { Color(hex.toColorInt()) }.getOrDefault(Color(0xFF234C3A)) }
                                val isSwatchSelected = colorHex.equals(hex, ignoreCase = true)
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .semantics {
                                            contentDescription = "$builderColorTitle ${idx + 1}"
                                            selected = isSwatchSelected
                                        }
                                        .clickable(role = Role.RadioButton) { colorHex = hex },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clip(CircleShape)
                                            .background(swatchColor),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (isSwatchSelected) {
                                            Icon(Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }
                        }
                        Text(stringResource(R.string.modes_customize_icon), style = MaterialTheme.typography.labelLarge)
                        val builderIconTitle = stringResource(R.string.modes_customize_icon)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            items(MODE_ICON_CHOICES, key = { it }) { key ->
                                val isIconSelected = iconKey == key
                                val iconReadable = key.replace('_', ' ')
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .semantics {
                                            contentDescription = "$builderIconTitle: $iconReadable"
                                            selected = isIconSelected
                                        }
                                        .clickable(role = Role.RadioButton) { iconKey = key },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = if (isIconSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                                        modifier = Modifier.size(40.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(modeIconFor(key), contentDescription = null, modifier = Modifier.size(20.dp))
                                        }
                                    }
                                }
                            }
                        }
                        AccessibleSwitchRow(stringResource(R.string.modes_customize_strict), strict) { strict = it }
                        Text(
                            text = pluralStringResource(R.plurals.modes_builder_review_fmt, selectedApps.size, name.trim().ifBlank { "Custom" }, localizedCategoryName(category), duration, selectedApps.size),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        },
        confirmButton = {
            if (step < 4) {
                val canAdvance = when (step) {
                    1 -> name.isNotBlank()
                    2 -> !invalidAllowlist
                    3 -> !invalidSchedule
                    else -> true
                }
                Button(onClick = { step++ }, enabled = canAdvance) {
                    Text(stringResource(R.string.modes_builder_next))
                }
            } else {
                Button(
                    onClick = {
                        onCreate(name, category, iconKey, colorHex, duration, selectedApps, allowlist, strict, scheduleEnabled, scheduleStartMin, scheduleEndMin, scheduleDays)
                    },
                    enabled = name.isNotBlank() && !invalidAllowlist && !invalidSchedule
                ) {
                    Text(stringResource(R.string.modes_builder_save))
                }
            }
        },
        dismissButton = {
            if (step > 1) {
                TextButton(onClick = { step-- }) { Text(stringResource(R.string.modes_builder_back)) }
            } else {
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
            }
        }
    )

    if (showAppPicker) {
        SearchableAppPickerDialog(
            title = stringResource(R.string.modes_customize_choose_apps_fmt, selectedApps.size),
            apps = apps,
            selectedPackages = selectedApps,
            onTogglePackage = { pkg ->
                selectedApps = if (pkg in selectedApps) selectedApps - pkg else selectedApps + pkg
            },
            onClearAll = { selectedApps = emptySet() },
            onDismiss = { showAppPicker = false }
        )
    }
    if (pickingStart) {
        val state = rememberTimePickerState(scheduleStartMin / 60, scheduleStartMin % 60, is24Hour = true)
        AlertDialog(
            onDismissRequest = { pickingStart = false },
            title = { Text(stringResource(R.string.time_start_prefix, "")) },
            text = { TimePicker(state = state) },
            confirmButton = {
                Button(onClick = { scheduleStartMin = state.hour * 60 + state.minute; pickingStart = false }) { Text(stringResource(R.string.ok)) }
            },
            dismissButton = { TextButton(onClick = { pickingStart = false }) { Text(stringResource(R.string.cancel)) } }
        )
    }
    if (pickingEnd) {
        val state = rememberTimePickerState(scheduleEndMin / 60, scheduleEndMin % 60, is24Hour = true)
        AlertDialog(
            onDismissRequest = { pickingEnd = false },
            title = { Text(stringResource(R.string.time_end_prefix, "")) },
            text = { TimePicker(state = state) },
            confirmButton = {
                Button(onClick = { scheduleEndMin = state.hour * 60 + state.minute; pickingEnd = false }) { Text(stringResource(R.string.ok)) }
            },
            dismissButton = { TextButton(onClick = { pickingEnd = false }) { Text(stringResource(R.string.cancel)) } }
        )
    }
}

fun modeIconFor(key: String): ImageVector = when (key) {
    "book", "menu_book" -> Icons.AutoMirrored.Filled.MenuBook
    "child" -> Icons.Default.ChildCare
    "play_learn", "no_shorts" -> Icons.Default.PlayCircle
    "bolt" -> Icons.Default.Bolt
    "timer" -> Icons.Default.Timer
    "school" -> Icons.Default.School
    "bedtime" -> Icons.Default.Bedtime
    "work" -> Icons.Default.Work
    "detox", "no_reels", "minimal", "trending_down" -> Icons.Default.Shield
    "web_study", "shield_web" -> Icons.Default.Public
    "games" -> Icons.Default.SportsEsports
    "sunny" -> Icons.Default.WbSunny
    "family", "groups", "diversity" -> Icons.Default.Groups
    "weekend" -> Icons.Default.Weekend
    "spa" -> Icons.Default.Spa
    "air" -> Icons.Default.Air
    "lock" -> Icons.Default.Lock
    else -> Icons.Default.Tune
}
