package com.stillfocus.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.content.edit
import com.stillfocus.app.AppRuntimeState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stillfocus.app.LocaleHelper
import com.stillfocus.app.Monetization
import com.stillfocus.app.PendingSpend
import com.stillfocus.app.R
import com.stillfocus.app.SoundMode
import com.stillfocus.app.StoreSnapshot
import com.stillfocus.app.ui.components.AccessibleSwitchRow
import com.stillfocus.app.ui.components.BotanicalCard
import com.stillfocus.app.ui.components.FocusRing
import com.stillfocus.app.ui.components.PlantSpeciesArtwork
import com.stillfocus.app.ui.components.LivingFocusLandscape
import androidx.compose.material3.LinearProgressIndicator
import com.stillfocus.app.ui.components.RecoveryBanner
import com.stillfocus.app.ui.components.SanctuaryDividerListCard
import com.stillfocus.app.ui.components.SanctuaryDurationSlider
import com.stillfocus.app.ui.components.SanctuaryPrimaryButton
import com.stillfocus.app.ui.components.SanctuarySettingsRow
import com.stillfocus.app.ui.components.ShieldPermissionRecoveryCard
import com.stillfocus.app.ui.components.formatClockDuration
import com.stillfocus.app.ui.components.localizedModeName
import com.stillfocus.app.ui.components.plantSpeciesLabel
import com.stillfocus.app.ui.components.plantStageLabel
import com.stillfocus.app.ui.components.rememberAdaptiveLayoutSpec
import com.stillfocus.app.ui.theme.BodyFontFamily
import com.stillfocus.app.ui.theme.LocalFocusExtras
import com.stillfocus.core.LivingPlantGrowth
import com.stillfocus.core.MINUTE_MS
import com.stillfocus.core.PlantSpecies
import com.stillfocus.core.SessionExitPolicy
import com.stillfocus.core.StrictExitProof
import com.stillfocus.core.UserAgeContext
import com.stillfocus.core.isStandaloneSessionId
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FocusScreen(
    snap: StoreSnapshot,
    permitted: Boolean,
    goalMinutes: Int,
    nowTickMs: Long,
    selectedMinutes: Int,
    selectedSubject: String,
    strictMode: Boolean,
    advancedMode: Boolean,
    pomodoroCycle: Boolean,
    stopwatchMode: Boolean = false,
    focusIntention: String = "",
    reduceMotion: Boolean = false,
    starting: Boolean,
    activeSound: SoundMode,
    money: Monetization,
    pendingRecovery: PendingSpend?,
    onMinutesChange: (Int) -> Unit,
    onSubjectChange: (String) -> Unit,
    onIntentionChange: (String) -> Unit = {},
    onStrictChange: (Boolean) -> Unit,
    onAdvancedChange: (Boolean) -> Unit,
    onPomodoroCycleChange: (Boolean) -> Unit,
    onStopwatchChange: (Boolean) -> Unit = {},
    onStartFocus: () -> Unit,
    onStartBreak: () -> Unit,
    onStartLongBreak: () -> Unit = {},
    onSaveTemplate: () -> Unit = {},
    onPauseResume: () -> Unit = {},
    onEndSession: (StrictExitProof?) -> Unit,
    onSoundChange: (SoundMode) -> Unit,
    onSetupBlocking: () -> Unit,
    onOpenMore: () -> Unit,
    onResumeRecovery: () -> Unit,
    onRefundRecovery: () -> Unit
) {
    val context = LocalContext.current
    val layoutSpec = rememberAdaptiveLayoutSpec()
    val extras = LocalFocusExtras.current
    val session = snap.active
    val activeModeState = snap.activeMode
    val activeModeObj = activeModeState?.let { st ->
        if (isStandaloneSessionId(st.modeId)) null else snap.modes.firstOrNull { it.id == st.modeId }
    }
    val isRunningSession = snap.isSessionActive()
    val isBreakSession = (session?.kind == "break" || activeModeState?.modeId == com.stillfocus.core.STANDALONE_BREAK_ID) && activeModeObj == null
    val isPaused = snap.isPaused()
    val shieldBound by AppRuntimeState.isAccessibilityBoundFlow.collectAsState()
    val shieldInterrupted by AppRuntimeState.isAccessibilityInterruptedFlow.collectAsState()
    val shieldHealthy = permitted && shieldBound && !shieldInterrupted

    var confirmStop by remember { mutableStateOf(false) }
    var strictIssuedAt by remember { mutableLongStateOf(0L) }
    var unlockAt by remember { mutableLongStateOf(0L) }
    var strictIssuedElapsed by remember { mutableLongStateOf(0L) }
    var unlockElapsed by remember { mutableLongStateOf(0L) }
    var stopTargetSessionId by remember { mutableLongStateOf(0L) }
    var showSubjectDialog by remember { mutableStateOf(false) }
    var showSoundDialog by remember { mutableStateOf(false) }
    var showAdvancedOptions by remember { mutableStateOf(false) }

    val requestStopSession = {
        val now = System.currentTimeMillis()
        val nowEl = android.os.SystemClock.elapsedRealtime()
        val delayMs = if (snap.isStrictActive()) SessionExitPolicy.STRICT_EXIT_DELAY_MS else 0L
        strictIssuedAt = now
        strictIssuedElapsed = nowEl
        stopTargetSessionId = snap.resolvedSessionId() ?: 0L
        unlockAt = now + delayMs
        unlockElapsed = nowEl + delayMs
        confirmStop = true
    }

    val headerTitle = when {
        !isRunningSession -> stringResource(R.string.focus_session_title)
        isBreakSession -> stringResource(R.string.focus_headline_break)
        else -> stringResource(R.string.focus_headline_running)
    }
    val headerSub = when {
        !isRunningSession -> stringResource(R.string.focus_subtitle_idle)
        else -> stringResource(R.string.focus_session_sub)
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = headerTitle,
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = headerSub,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (pendingRecovery != null && !isRunningSession) {
            RecoveryBanner(
                pending = pendingRecovery,
                onResume = onResumeRecovery,
                onRefund = onRefundRecovery
            )
        }
        if (!shieldHealthy) {
            val cardTitle = if (!permitted) {
                stringResource(R.string.focus_shield_off_title)
            } else {
                stringResource(R.string.shield_interrupted_title)
            }
            val cardBody = if (!permitted) {
                stringResource(R.string.focus_shield_off_desc)
            } else {
                stringResource(R.string.shield_interrupted_desc)
            }
            ShieldPermissionRecoveryCard(
                title = cardTitle,
                body = cardBody,
                actionLabel = stringResource(R.string.focus_shield_open_btn),
                onAction = onSetupBlocking
            )
        }

        // Top Segmented Selector (Focus | Stopwatch | Pomodoro) when idle
        if (!isRunningSession) {
            val selectedKind = when {
                stopwatchMode -> 1
                pomodoroCycle -> 2
                else -> 0
            }
            val kinds = listOf(
                0 to stringResource(R.string.focus_tab_focus),
                1 to stringResource(R.string.focus_tab_stopwatch),
                2 to stringResource(R.string.focus_tab_pomodoro)
            )
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, extras.hairlineBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                if (layoutSpec.stackedTimerKinds) {
                    Column(
                        modifier = Modifier.padding(4.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        kinds.forEach { (idx, label) ->
                            val active = selectedKind == idx
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 48.dp)
                                    .clip(RoundedCornerShape(24.dp))
                                    .background(if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant)
                                    .clickable {
                                        when (idx) {
                                            0 -> {
                                                onStopwatchChange(false)
                                                onPomodoroCycleChange(false)
                                            }
                                            1 -> {
                                                onStopwatchChange(true)
                                                onPomodoroCycleChange(false)
                                            }
                                            else -> {
                                                onStopwatchChange(false)
                                                onPomodoroCycleChange(true)
                                                onMinutesChange(25)
                                            }
                                        }
                                    }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        kinds.forEach { (idx, label) ->
                            val active = selectedKind == idx
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 44.dp)
                                    .clip(RoundedCornerShape(24.dp))
                                    .background(if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant)
                                    .clickable {
                                        when (idx) {
                                            0 -> {
                                                onStopwatchChange(false)
                                                onPomodoroCycleChange(false)
                                            }
                                            1 -> {
                                                onStopwatchChange(true)
                                                onPomodoroCycleChange(false)
                                            }
                                            else -> {
                                                onStopwatchChange(false)
                                                onPomodoroCycleChange(true)
                                                onMinutesChange(25)
                                            }
                                        }
                                    }
                                    .padding(horizontal = 8.dp, vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        val isStopwatch = snap.isStopwatch()
        val displayMs = when {
            isRunningSession -> snap.effectiveRemainingMs(
                context,
                nowTickMs,
                android.os.SystemClock.elapsedRealtime()
            )
            stopwatchMode -> 0L
            else -> selectedMinutes * MINUTE_MS
        }
        val seconds = ((displayMs + if (isStopwatch || (!isRunningSession && stopwatchMode)) 0L else 999L) / 1000L).coerceAtLeast(0L)
        val totalTargetMs = (activeModeState?.clock?.durationMs ?: session?.duration ?: 1L).coerceAtLeast(1L)
        val ringProgress = when {
            isStopwatch || (!isRunningSession && stopwatchMode) -> 1f
            !isRunningSession -> 1f
            else -> displayMs.toFloat() / totalTargetMs
        }
        val resolvedActiveLabel = LocaleHelper.resolveActiveLabel(context, activeModeState, activeModeObj)
        val rawSubjectLabel = when {
            resolvedActiveLabel != null -> resolvedActiveLabel
            isRunningSession && isBreakSession -> stringResource(R.string.focus_break_subtitle)
            isRunningSession && activeModeState != null -> activeModeState.subject
            session != null -> session.subject
            else -> selectedSubject
        }
        val ringSubjectLabel = if (rawSubjectLabel == "General") {
            stringResource(R.string.subject_general)
        } else {
            rawSubjectLabel
        }
        val ringKindLabel = when {
            isPaused -> stringResource(R.string.mode_paused_badge)
            isBreakSession -> stringResource(R.string.focus_break_label)
            snap.isStopwatch() || (!isRunningSession && stopwatchMode) -> stringResource(R.string.focus_stopwatch_title)
            else -> stringResource(R.string.focus_deep_work)
        }

        val activeIntentionRaw = activeModeState?.intention?.ifBlank { session?.intention.orEmpty() }
            ?: session?.intention.orEmpty()
        val activeIntention = LivingPlantGrowth.stripPlantTag(activeIntentionRaw)
        val activeSpecies = if (isRunningSession) {
            LivingPlantGrowth.speciesForSession(
                sessionId = snap.resolvedSessionId() ?: 0L,
                subject = activeModeState?.subject ?: session?.subject ?: selectedSubject,
                intention = activeIntentionRaw
            )
        } else {
            LivingPlantGrowth.speciesForSession(0L, selectedSubject, focusIntention)
        }
        val plantGrowth = LivingPlantGrowth.fraction(
            active = isRunningSession,
            isBreak = isBreakSession,
            stopwatch = isStopwatch,
            displayMs = displayMs,
            durationMs = totalTargetMs
        )
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val wide = maxWidth >= 600.dp
            val renderTimerBlock: @Composable () -> Unit = {
                TimerRingBlock(
                    isRunning = isRunningSession && !isPaused,
                    isBreak = isBreakSession,
                    reduceMotion = reduceMotion,
                    subjectLabel = ringSubjectLabel,
                    kindLabel = ringKindLabel,
                    seconds = seconds,
                    progress = ringProgress,
                    ringSize = layoutSpec.ringDiameterDp.dp,
                    metadataOutside = layoutSpec.showMetadataOutsideRing,
                    intentionLabel = if (isRunningSession && activeIntention.isNotBlank()) activeIntention else "",
                    plantSpecies = activeSpecies,
                    plantGrowth = plantGrowth,
                    showLivingPlant = !isBreakSession
                )
            }
            if (wide) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    BotanicalCard(
                        modifier = Modifier.weight(1f),
                        containerColor = if (isBreakSession) extras.honeyTint else extras.matchaSoft
                    ) {
                        renderTimerBlock()
                    }
                    Column(Modifier.weight(1.1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        FocusControlsSection(
                            snap = snap,
                            isRunningSession = isRunningSession,
                            isBreakSession = isBreakSession,
                            isPaused = isPaused,
                            canPauseResume = (activeModeObj?.allowPauseResume ?: (activeModeState != null)) && !isBreakSession,
                            selectedMinutes = selectedMinutes,
                            selectedSubject = selectedSubject,
                            strictMode = strictMode,
                            advancedMode = advancedMode,
                            pomodoroCycle = pomodoroCycle,
                            stopwatchMode = stopwatchMode,
                            focusIntention = focusIntention,
                            reduceMotion = reduceMotion,
                            starting = starting,
                            presetColumns = layoutSpec.presetColumns,
                            activeSound = activeSound,
                            money = money,
                            showAdvancedOptions = showAdvancedOptions,
                            onToggleAdvancedOptions = { showAdvancedOptions = !showAdvancedOptions },
                            onOpenSubjectDialog = { showSubjectDialog = true },
                            onOpenSoundDialog = { showSoundDialog = true },
                            onMinutesChange = onMinutesChange,
                            onIntentionChange = onIntentionChange,
                            onStrictChange = onStrictChange,
                            onAdvancedChange = onAdvancedChange,
                            onStartFocus = onStartFocus,
                            onStartBreak = onStartBreak,
                            onStartLongBreak = onStartLongBreak,
                            onSaveTemplate = onSaveTemplate,
                            onPauseResume = onPauseResume,
                            onRequestEnd = requestStopSession,
                            onOpenMore = onOpenMore
                        )
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    if (isRunningSession && !isBreakSession) {
                        renderTimerBlock()
                    } else {
                        BotanicalCard(
                            containerColor = if (isBreakSession) extras.honeyTint else extras.matchaSoft
                        ) {
                            renderTimerBlock()
                        }
                    }
                    FocusControlsSection(
                        snap = snap,
                        isRunningSession = isRunningSession,
                        isBreakSession = isBreakSession,
                        isPaused = isPaused,
                        canPauseResume = (activeModeObj?.allowPauseResume ?: (activeModeState != null)) && !isBreakSession,
                        selectedMinutes = selectedMinutes,
                        selectedSubject = selectedSubject,
                        strictMode = strictMode,
                        advancedMode = advancedMode,
                        pomodoroCycle = pomodoroCycle,
                        stopwatchMode = stopwatchMode,
                        focusIntention = focusIntention,
                        reduceMotion = reduceMotion,
                        starting = starting,
                        presetColumns = layoutSpec.presetColumns,
                        activeSound = activeSound,
                        money = money,
                        showAdvancedOptions = showAdvancedOptions,
                        onToggleAdvancedOptions = { showAdvancedOptions = !showAdvancedOptions },
                        onOpenSubjectDialog = { showSubjectDialog = true },
                        onOpenSoundDialog = { showSoundDialog = true },
                        onMinutesChange = onMinutesChange,
                        onIntentionChange = onIntentionChange,
                        onStrictChange = onStrictChange,
                        onAdvancedChange = onAdvancedChange,
                        onStartFocus = onStartFocus,
                        onStartBreak = onStartBreak,
                        onStartLongBreak = onStartLongBreak,
                        onSaveTemplate = onSaveTemplate,
                        onPauseResume = onPauseResume,
                        onRequestEnd = requestStopSession,
                        onOpenMore = onOpenMore
                    )
                }
            }
        }
    }

    if (showSubjectDialog) {
        val options = snap.subjects.ifEmpty { listOf("General") }
        AlertDialog(
            onDismissRequest = { showSubjectDialog = false },
            title = { Text(stringResource(R.string.focus_subject_label)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    options.forEach { subj ->
                        val displaySubj = if (subj == "General") stringResource(R.string.subject_general) else subj
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .clickable {
                                    onSubjectChange(subj)
                                    showSubjectDialog = false
                                }
                                .padding(horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = subj == selectedSubject,
                                onClick = {
                                    onSubjectChange(subj)
                                    showSubjectDialog = false
                                }
                            )
                            Text(displaySubj, style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSubjectDialog = false }) { Text(stringResource(R.string.cancel)) }
            }
        )
    }

    val soundVol by com.stillfocus.app.AmbientAudioBus.volume.collectAsState()
    if (showSoundDialog) {
        val modes = listOf(
            SoundMode.OFF to stringResource(R.string.sound_off),
            SoundMode.SOFT_RAIN to stringResource(R.string.sound_rain),
            SoundMode.FOREST_WIND to stringResource(R.string.sound_wind),
            SoundMode.OCEAN_WAVES to stringResource(R.string.sound_ocean),
            SoundMode.FLOWING_RIVER to stringResource(R.string.sound_river),
            SoundMode.BROWN_NOISE to stringResource(R.string.sound_brown),
            SoundMode.WHITE_NOISE to stringResource(R.string.sound_white),
            SoundMode.FIREPLACE to stringResource(R.string.sound_fireplace),
            SoundMode.GENTLE_AMBIENCE to stringResource(R.string.sound_ambience)
        )
        val soundPrefs = remember { context.getSharedPreferences("settings", android.content.Context.MODE_PRIVATE) }
        AlertDialog(
            onDismissRequest = { showSoundDialog = false },
            title = { Text(stringResource(R.string.focus_sound_title)) },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 380.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = stringResource(R.string.sound_volume_pct_fmt, (soundVol * 100f).roundToInt()),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    androidx.compose.material3.Slider(
                        value = soundVol,
                        onValueChange = { nextVol ->
                            com.stillfocus.app.AmbientAudioBus.setVolume(context, nextVol)
                            soundPrefs.edit { putFloat("sound_volume", nextVol.coerceIn(0.15f, 1.0f)) }
                        },
                        valueRange = 0.15f..1.0f
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        modes.forEach { (mode, label) ->
                            val selected = activeSound == mode
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 48.dp)
                                    .clickable {
                                        onSoundChange(mode)
                                        showSoundDialog = false
                                    }
                                    .padding(horizontal = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = selected,
                                    onClick = {
                                        onSoundChange(mode)
                                        showSoundDialog = false
                                    }
                                )
                                Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                                if (mode != SoundMode.OFF) {
                                    androidx.compose.material3.TextButton(
                                        onClick = {
                                            if (selected) onSoundChange(SoundMode.OFF)
                                            else onSoundChange(mode)
                                        },
                                        modifier = Modifier.defaultMinSize(minHeight = 44.dp)
                                    ) {
                                        Text(
                                            text = stringResource(if (selected) R.string.sound_preview_stop else R.string.sound_preview_play),
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSoundDialog = false }) { Text(stringResource(R.string.ok)) }
            }
        )
    }

    if (confirmStop && isRunningSession) {
        val nowEl = remember(nowTickMs) { android.os.SystemClock.elapsedRealtime() }
        val waitSecs = (((unlockElapsed - nowEl) + 999L) / 1000L).coerceAtLeast(0L)
        AlertDialog(
            onDismissRequest = { confirmStop = false },
            title = { Text(stringResource(R.string.focus_end_dialog_title)) },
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
                        val proof = if (snap.isStrictActive()) {
                            StrictExitProof(
                                sessionId = stopTargetSessionId,
                                issuedAtWallMs = strictIssuedAt,
                                unlockAtWallMs = unlockAt,
                                issuedAtElapsedMs = strictIssuedElapsed,
                                unlockAtElapsedMs = unlockElapsed,
                                expectedAction = com.stillfocus.core.TransitionAction.FINISH_EARLY,
                                bootCount = com.stillfocus.app.bootCount(context),
                                nonce = java.util.UUID.randomUUID().toString()
                            )
                        } else null
                        confirmStop = false
                        onEndSession(proof)
                    }
                ) {
                    Text(stringResource(R.string.focus_end_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmStop = false }) {
                    Text(stringResource(R.string.focus_keep_going))
                }
            }
        )
    }
}

@Composable
private fun TimerRingBlock(
    isRunning: Boolean,
    isBreak: Boolean,
    reduceMotion: Boolean,
    subjectLabel: String,
    kindLabel: String,
    seconds: Long,
    progress: Float,
    ringSize: Dp = 236.dp,
    metadataOutside: Boolean = false,
    intentionLabel: String = "",
    plantSpecies: PlantSpecies = PlantSpecies.SUNFLOWER,
    plantGrowth: Float = 0f,
    showLivingPlant: Boolean = false
) {
    val formatted = formatClockDuration(seconds)
    val stageIdx = LivingPlantGrowth.stageIndex(plantGrowth)
    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (metadataOutside && !showLivingPlant) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant
            ) {
                Text(
                    text = kindLabel,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
        if (showLivingPlant) {
            LivingFocusLandscape(plantSpecies, plantGrowth, reduceMotion || !isRunning)
            Text(
                text = formatted,
                style = MaterialTheme.typography.displayMedium.copy(fontFeatureSettings = "tnum", fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                modifier = Modifier.semantics {
                    contentDescription = formatted
                    if (isRunning) liveRegion = LiveRegionMode.Polite
                }
            )
            Text(kindLabel, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            Text(subjectLabel, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
            Text(
                stringResource(R.string.garden_growth_stage_fmt, plantStageLabel(stageIdx), (plantGrowth * 100f).roundToInt().coerceIn(0, 100)),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            LinearProgressIndicator(progress = { plantGrowth.coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(8.dp)))
        } else {
        FocusRing(
            progress = progress,
            isRunning = isRunning,
            isBreak = isBreak,
            reduceMotion = reduceMotion,
            size = ringSize
        ) {
            if (!metadataOutside) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Text(
                        text = kindLabel,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Spacer(Modifier.height(4.dp))
            }
            Text(
                text = formatted,
                style = TextStyle(
                    fontFamily = BodyFontFamily,
                    fontSize = if (metadataOutside) 34.sp else 44.sp,
                    fontWeight = FontWeight.Medium,
                    fontFeatureSettings = "tnum"
                ),
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.semantics {
                    contentDescription = formatted
                    if (isRunning) liveRegion = LiveRegionMode.Polite
                }
            )
            if (!metadataOutside) {
                Text(
                    text = subjectLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        }
        if (metadataOutside && !showLivingPlant) {
            Text(
                text = subjectLabel,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (intentionLabel.isNotBlank()) {
            Text(
                text = stringResource(R.string.focus_session_intention_fmt, intentionLabel),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FocusControlsSection(
    snap: StoreSnapshot,
    isRunningSession: Boolean,
    isBreakSession: Boolean,
    isPaused: Boolean,
    canPauseResume: Boolean,
    selectedMinutes: Int,
    selectedSubject: String,
    strictMode: Boolean,
    advancedMode: Boolean,
    pomodoroCycle: Boolean,
    stopwatchMode: Boolean,
    focusIntention: String,
    reduceMotion: Boolean,
    starting: Boolean,
    presetColumns: Int = 3,
    activeSound: SoundMode,
    money: Monetization,
    showAdvancedOptions: Boolean,
    onToggleAdvancedOptions: () -> Unit,
    onOpenSubjectDialog: () -> Unit,
    onOpenSoundDialog: () -> Unit,
    onMinutesChange: (Int) -> Unit,
    onIntentionChange: (String) -> Unit,
    onStrictChange: (Boolean) -> Unit,
    onAdvancedChange: (Boolean) -> Unit,
    onStartFocus: () -> Unit,
    onStartBreak: () -> Unit,
    onStartLongBreak: () -> Unit,
    onSaveTemplate: () -> Unit,
    onPauseResume: () -> Unit,
    onRequestEnd: () -> Unit,
    onOpenMore: () -> Unit
) {
    val haptics = LocalHapticFeedback.current
    val soundLabel = when (activeSound) {
        SoundMode.OFF -> stringResource(R.string.sound_off)
        SoundMode.SOFT_RAIN -> stringResource(R.string.sound_rain)
        SoundMode.FOREST_WIND -> stringResource(R.string.sound_wind)
        SoundMode.OCEAN_WAVES -> stringResource(R.string.sound_ocean)
        SoundMode.FLOWING_RIVER -> stringResource(R.string.sound_river)
        SoundMode.BROWN_NOISE -> stringResource(R.string.sound_brown)
        SoundMode.WHITE_NOISE -> stringResource(R.string.sound_white)
        SoundMode.FIREPLACE -> stringResource(R.string.sound_fireplace)
        SoundMode.GENTLE_AMBIENCE -> stringResource(R.string.sound_ambience)
    }

    val displaySubject = if (selectedSubject == "General") stringResource(R.string.subject_general) else selectedSubject

    // Hoisted so the advanced custom intention field stays in scope below.
    val pickedSpecies = remember(selectedSubject, focusIntention) {
        LivingPlantGrowth.speciesForSession(0L, selectedSubject, focusIntention)
    }
    if (!isRunningSession) {
        SanctuaryDividerListCard {
            if (!stopwatchMode) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(15, 25, 50, 90, 180, 360).chunked(presetColumns.coerceIn(2, 3)).forEach { rowPresets ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowPresets.forEach { preset ->
                                FilterChip(
                                    selected = selectedMinutes == preset,
                                    onClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onMinutesChange(preset)
                                    },
                                    modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp),
                                    label = {
                                        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                                            Text(
                                                text = stringResource(R.string.focus_min_short_fmt, preset),
                                                style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                                                textAlign = TextAlign.Center,
                                                maxLines = 2
                                            )
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
                androidx.compose.material3.HorizontalDivider(color = LocalFocusExtras.current.hairlineBorder)
            }
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    PlantSpeciesArtwork(
                        species = pickedSpecies,
                        growth = 0.88f,
                        reduceMotion = reduceMotion,
                        size = 42.dp
                    )
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.garden_plant_species_label),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = plantSpeciesLabel(pickedSpecies),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(PlantSpecies.entries, key = { it.key }) { species ->
                        FilterChip(
                            selected = species == pickedSpecies,
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onIntentionChange(LivingPlantGrowth.attachPlantTag(focusIntention, species))
                            },
                            label = { Text(plantSpeciesLabel(species)) }
                        )
                    }
                }
            }
        }

        SanctuaryPrimaryButton(
            text = if (starting) stringResource(R.string.focus_checking_btn) else stringResource(R.string.focus_cta_main),
            enabled = !starting,
            reduceMotion = reduceMotion,
            leadingIcon = Icons.Default.PlayArrow,
            onClick = {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                onStartFocus()
            }
        )

        // Grouped Ivory Settings Card
        SanctuaryDividerListCard {
            SanctuarySettingsRow(
                title = stringResource(R.string.focus_subject_label),
                valueOrSubtitle = displaySubject,
                leadingIcon = Icons.AutoMirrored.Filled.MenuBook,
                showDividerAfter = true,
                onClick = onOpenSubjectDialog
            )
            SanctuarySettingsRow(
                title = stringResource(R.string.focus_sound_title),
                valueOrSubtitle = soundLabel,
                leadingIcon = Icons.Default.MusicNote,
                showDividerAfter = true,
                onClick = onOpenSoundDialog
            )
            SanctuarySettingsRow(
                title = stringResource(R.string.focus_strict_label),
                valueOrSubtitle = stringResource(R.string.focus_strict_desc),
                leadingIcon = Icons.Default.Lock,
                showDividerAfter = true,
                trailing = {
                    Switch(
                        checked = strictMode,
                        onCheckedChange = onStrictChange
                    )
                }
            )
            SanctuarySettingsRow(
                title = stringResource(R.string.focus_more_options),
                valueOrSubtitle = if (pomodoroCycle) stringResource(R.string.focus_pomodoro_cycle_label) else null,
                leadingIcon = Icons.Default.Tune,
                showDividerAfter = false,
                onClick = onToggleAdvancedOptions
            )
        }

        AnimatedVisibility(visible = showAdvancedOptions) {
            BotanicalCard {
                val visibleIntentionInput = LivingPlantGrowth.stripPlantTag(focusIntention)
                OutlinedTextField(
                    value = visibleIntentionInput,
                    onValueChange = { typed ->
                        if (typed.length <= 96) {
                            onIntentionChange(LivingPlantGrowth.attachPlantTag(typed, pickedSpecies))
                        }
                    },
                    label = { Text(stringResource(R.string.focus_intention_label)) },
                    placeholder = { Text(stringResource(R.string.focus_intention_hint)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (!stopwatchMode) {
                    Text(
                        text = pluralStringResource(R.plurals.focus_duration_fmt, selectedMinutes, selectedMinutes),
                        style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum")
                    )
                    SanctuaryDurationSlider(
                        value = selectedMinutes.toFloat(),
                        onValueChange = { onMinutesChange(it.roundToInt().coerceIn(5, 720)) },
                        valueRange = 5f..720f
                    )
                }
                OutlinedButton(
                    onClick = onSaveTemplate,
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp)
                ) {
                    Text(stringResource(R.string.focus_save_template))
                }
                if (snap.parentConfig.ageContext == UserAgeContext.ADULT_18_PLUS &&
                    !snap.parentConfig.kidsModeActive &&
                    (com.stillfocus.app.BuildConfig.ADS_ENABLED || com.stillfocus.app.BuildConfig.API_URL.isNotBlank() || money.premium)
                ) {
                    AccessibleSwitchRow(
                        label = stringResource(R.string.focus_advanced_label),
                        checked = advancedMode,
                        subtitle = if (money.premium) stringResource(R.string.focus_advanced_sub_premium)
                        else pluralStringResource(R.plurals.focus_advanced_sub_credits, money.credits, money.credits),
                        onCheckedChange = onAdvancedChange
                    )
                    if (advancedMode && !money.premium && money.credits < selectedMinutes) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.focus_credits_low_fmt, selectedMinutes, money.credits),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = onOpenMore) {
                                Text(stringResource(R.string.focus_open_more))
                            }
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TextButton(
                onClick = onStartBreak,
                modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp)
            ) {
                Text(
                    stringResource(R.string.focus_break_btn),
                    maxLines = 2,
                    textAlign = TextAlign.Center,
                    overflow = TextOverflow.Ellipsis
                )
            }
            TextButton(
                onClick = onStartLongBreak,
                modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp)
            ) {
                Text(
                    stringResource(R.string.focus_long_break),
                    maxLines = 2,
                    textAlign = TextAlign.Center,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    } else {
        if (!isBreakSession) {
            SanctuaryDividerListCard {
                SanctuarySettingsRow(
                    title = stringResource(R.string.focus_sound_title),
                    valueOrSubtitle = soundLabel,
                    leadingIcon = Icons.Default.MusicNote,
                    showDividerAfter = false,
                    onClick = onOpenSoundDialog
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (canPauseResume) {
                OutlinedButton(
                    onClick = onPauseResume,
                    shape = RoundedCornerShape(28.dp),
                    modifier = Modifier.weight(1f).height(54.dp)
                ) {
                    Icon(
                        if (isPaused) Icons.Default.PlayArrow else Icons.Default.Pause,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(if (isPaused) R.string.modes_resume else R.string.modes_pause))
                }
            }
            SanctuaryPrimaryButton(
                text = stringResource(R.string.focus_end_btn),
                reduceMotion = reduceMotion,
                onClick = onRequestEnd,
                modifier = Modifier.weight(1f)
            )
        }
    }
}
