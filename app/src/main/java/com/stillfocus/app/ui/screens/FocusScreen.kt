package com.stillfocus.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stillfocus.app.Monetization
import com.stillfocus.app.PendingSpend
import com.stillfocus.app.R
import com.stillfocus.app.SoundMode
import com.stillfocus.app.StoreSnapshot
import com.stillfocus.app.bootCount
import com.stillfocus.app.ui.components.AccessibleSwitchRow
import com.stillfocus.app.ui.components.BotanicalCard
import com.stillfocus.app.ui.components.ChoiceDropdownRow
import com.stillfocus.app.ui.components.FocusRing
import com.stillfocus.app.ui.components.GardenIllustration
import com.stillfocus.app.ui.components.RecoveryBanner
import com.stillfocus.app.ui.components.StatTile
import com.stillfocus.core.MINUTE_MS
import com.stillfocus.core.gardenSummary
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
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
    reduceMotion: Boolean = false,
    starting: Boolean,
    activeSound: SoundMode,
    money: Monetization,
    pendingRecovery: PendingSpend?,
    onMinutesChange: (Int) -> Unit,
    onSubjectChange: (String) -> Unit,
    onStrictChange: (Boolean) -> Unit,
    onAdvancedChange: (Boolean) -> Unit,
    onPomodoroCycleChange: (Boolean) -> Unit,
    onStopwatchChange: (Boolean) -> Unit = {},
    onStartFocus: () -> Unit,
    onStartBreak: () -> Unit,
    onEndSession: () -> Unit,
    onSoundChange: (SoundMode) -> Unit,
    onSetupBlocking: () -> Unit,
    onOpenMore: () -> Unit,
    onResumeRecovery: () -> Unit,
    onRefundRecovery: () -> Unit
) {
    val context = LocalContext.current
    val session = snap.active
    var confirmStop by remember { mutableStateOf(false) }
    var unlockAt by remember { mutableLongStateOf(0L) }

    val today = LocalDate.now()
    val zone = ZoneId.systemDefault()
    val todayFocusMs = remember(snap.history, today) {
        snap.history
            .filter {
                it.kind == "focus" &&
                    Instant.ofEpochMilli(it.start).atZone(zone).toLocalDate() == today
            }
            .sumOf { it.actual }
    }
    val totalFocusMs = remember(snap.history) {
        snap.history.filter { it.kind == "focus" }.sumOf { it.actual }
    }
    val garden = remember(totalFocusMs) { gardenSummary(totalFocusMs) }

    val headerTitle = when {
        session == null -> stringResource(R.string.focus_headline_idle)
        session.kind == "break" -> stringResource(R.string.focus_headline_break)
        else -> stringResource(R.string.focus_headline_running)
    }

    Text(headerTitle, style = MaterialTheme.typography.headlineLarge)
    Text(
        text = "${today.format(DateTimeFormatter.ofPattern("EEEE, d MMM"))}  •  ${stringResource(R.string.focus_subtitle_idle)}",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )

    if (pendingRecovery != null && session == null) {
        RecoveryBanner(
            pending = pendingRecovery,
            onResume = onResumeRecovery,
            onRefund = onRefundRecovery
        )
    }

    if (!permitted) {
        BotanicalCard(containerColor = MaterialTheme.colorScheme.secondaryContainer) {
            Text(stringResource(R.string.focus_setup_blocking_title), style = MaterialTheme.typography.titleMedium)
            Text(stringResource(R.string.focus_setup_blocking_desc), style = MaterialTheme.typography.bodySmall)
            OutlinedButton(onClick = onSetupBlocking) {
                Text(stringResource(R.string.focus_setup_blocking_cta))
            }
        }
    }

    val activeStopwatch = snap.activeMode?.clock?.takeIf { it.stopwatchMode }
    val displayMs = when {
        activeStopwatch != null -> activeStopwatch.elapsed(
            nowTickMs,
            android.os.SystemClock.elapsedRealtime(),
            bootCount(context)
        )
        session != null -> session.remaining(context)
        stopwatchMode -> 0L
        else -> selectedMinutes * MINUTE_MS
    }
    val seconds = ((displayMs + if (activeStopwatch != null || stopwatchMode) 0L else 999L) / 1000L).coerceAtLeast(0L)
    val ringProgress = when {
        activeStopwatch != null || (session == null && stopwatchMode) -> 1f
        session == null -> 1f
        else -> displayMs.toFloat() / session.duration.coerceAtLeast(1L)
    }

    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val wide = maxWidth >= 600.dp
        if (wide) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                BotanicalCard(Modifier.weight(1f)) {
                    TimerRingBlock(
                        isRunning = session != null,
                        isBreak = session?.kind == "break",
                        reduceMotion = reduceMotion,
                        subjectLabel = session?.subject ?: stringResource(R.string.focus_ready),
                        kindLabel = if (session == null) stringResource(R.string.focus_deep_work)
                        else if (session.kind == "break") stringResource(R.string.focus_break_label)
                        else stringResource(R.string.focus_deep_work),
                        seconds = seconds,
                        progress = ringProgress
                    )
                }
                BotanicalCard(Modifier.weight(1.1f)) {
                    FocusControlsBlock(
                        snap = snap,
                        session = session,
                        selectedMinutes = selectedMinutes,
                        selectedSubject = selectedSubject,
                        strictMode = strictMode,
                        advancedMode = advancedMode,
                        pomodoroCycle = pomodoroCycle,
                        stopwatchMode = stopwatchMode,
                        starting = starting,
                        activeSound = activeSound,
                        money = money,
                        onMinutesChange = onMinutesChange,
                        onSubjectChange = onSubjectChange,
                        onStrictChange = onStrictChange,
                        onAdvancedChange = onAdvancedChange,
                        onPomodoroCycleChange = onPomodoroCycleChange,
                        onStopwatchChange = onStopwatchChange,
                        onStartFocus = onStartFocus,
                        onStartBreak = onStartBreak,
                        onRequestEnd = {
                            confirmStop = true
                            unlockAt = System.currentTimeMillis() + if (session?.strict == true) 10_000L else 0L
                        },
                        onSoundChange = onSoundChange,
                        onOpenMore = onOpenMore
                    )
                }
            }
        } else {
            BotanicalCard {
                TimerRingBlock(
                    isRunning = session != null,
                    isBreak = session?.kind == "break",
                    reduceMotion = reduceMotion,
                    subjectLabel = session?.subject ?: stringResource(R.string.focus_ready),
                    kindLabel = if (session == null) stringResource(R.string.focus_deep_work)
                    else if (session.kind == "break") stringResource(R.string.focus_break_label)
                    else stringResource(R.string.focus_deep_work),
                    seconds = seconds,
                    progress = ringProgress
                )
                Spacer(Modifier.height(4.dp))
                FocusControlsBlock(
                    snap = snap,
                    session = session,
                    selectedMinutes = selectedMinutes,
                    selectedSubject = selectedSubject,
                    strictMode = strictMode,
                    advancedMode = advancedMode,
                    pomodoroCycle = pomodoroCycle,
                    stopwatchMode = stopwatchMode,
                    starting = starting,
                    activeSound = activeSound,
                    money = money,
                    onMinutesChange = onMinutesChange,
                    onSubjectChange = onSubjectChange,
                    onStrictChange = onStrictChange,
                    onAdvancedChange = onAdvancedChange,
                    onPomodoroCycleChange = onPomodoroCycleChange,
                    onStopwatchChange = onStopwatchChange,
                    onStartFocus = onStartFocus,
                    onStartBreak = onStartBreak,
                    onRequestEnd = {
                        confirmStop = true
                        unlockAt = System.currentTimeMillis() + if (session?.strict == true) 10_000L else 0L
                    },
                    onSoundChange = onSoundChange,
                    onOpenMore = onOpenMore
                )
            }
        }
    }

    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        StatTile(
            value = "${todayFocusMs / MINUTE_MS}m",
            label = stringResource(R.string.stat_focus_today),
            modifier = Modifier.weight(1f)
        )
        StatTile(
            value = "${snap.rules.size}",
            label = stringResource(R.string.stat_boundaries),
            modifier = Modifier.weight(1f)
        )
    }

    BotanicalCard {
        val todayMins = (todayFocusMs / MINUTE_MS).toInt()
        Text(
            text = stringResource(R.string.daily_goal_fmt, todayMins, goalMinutes),
            style = MaterialTheme.typography.titleMedium
        )
        LinearProgressIndicator(
            progress = { (todayFocusMs.toFloat() / (goalMinutes * MINUTE_MS)).coerceIn(0f, 1f) },
            modifier = Modifier.fillMaxWidth().height(8.dp)
        )
        Text(
            text = pluralStringResource(R.plurals.leaves_today_fmt, todayMins / 25, todayMins / 25),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        GardenIllustration(garden = garden, height = 88.dp)
    }

    if (confirmStop && session != null) {
        val waitSecs = (((unlockAt - nowTickMs) + 999L) / 1000L).coerceAtLeast(0L)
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
                        confirmStop = false
                        onEndSession()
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
    progress: Float
) {
    val formatted = "%02d:%02d".format(seconds / 60, seconds % 60)
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        FocusRing(progress = progress, isRunning = isRunning, isBreak = isBreak, reduceMotion = reduceMotion) {
            Text(
                text = kindLabel,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = formatted,
                style = TextStyle(
                    fontSize = 48.sp,
                    fontWeight = FontWeight.Light,
                    fontFeatureSettings = "tnum"
                ),
                modifier = Modifier.semantics {
                    contentDescription = formatted
                    if (isRunning) liveRegion = LiveRegionMode.Polite
                }
            )
            Text(
                text = subjectLabel,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FocusControlsBlock(
    snap: StoreSnapshot,
    session: com.stillfocus.app.Session?,
    selectedMinutes: Int,
    selectedSubject: String,
    strictMode: Boolean,
    advancedMode: Boolean,
    pomodoroCycle: Boolean,
    stopwatchMode: Boolean,
    starting: Boolean,
    activeSound: SoundMode,
    money: Monetization,
    onMinutesChange: (Int) -> Unit,
    onSubjectChange: (String) -> Unit,
    onStrictChange: (Boolean) -> Unit,
    onAdvancedChange: (Boolean) -> Unit,
    onPomodoroCycleChange: (Boolean) -> Unit,
    onStopwatchChange: (Boolean) -> Unit,
    onStartFocus: () -> Unit,
    onStartBreak: () -> Unit,
    onRequestEnd: () -> Unit,
    onSoundChange: (SoundMode) -> Unit,
    onOpenMore: () -> Unit
) {
    val haptics = LocalHapticFeedback.current
    if (session == null) {
        AccessibleSwitchRow(
            label = stringResource(R.string.focus_stopwatch_toggle),
            checked = stopwatchMode,
            onCheckedChange = { enabled ->
                onStopwatchChange(enabled)
                if (enabled) onPomodoroCycleChange(false)
            }
        )

        if (!stopwatchMode) {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(15, 25, 50, 90).forEach { preset ->
                    FilterChip(
                        selected = selectedMinutes == preset,
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onMinutesChange(preset)
                        },
                        label = { Text(stringResource(R.string.focus_min_short_fmt, preset)) }
                    )
                }
            }

            Text(
                text = pluralStringResource(R.plurals.focus_duration_fmt, selectedMinutes, selectedMinutes),
                style = MaterialTheme.typography.bodyMedium
            )
            Slider(
                value = selectedMinutes.toFloat(),
                onValueChange = { onMinutesChange(it.roundToInt().coerceIn(5, 180)) },
                valueRange = 5f..180f
            )
        }

        ChoiceDropdownRow(
            label = stringResource(R.string.focus_subject_label),
            value = selectedSubject,
            options = snap.subjects.ifEmpty { listOf("General") },
            onSelect = onSubjectChange
        )

        AccessibleSwitchRow(
            label = stringResource(R.string.focus_strict_label),
            checked = strictMode,
            onCheckedChange = onStrictChange
        )

        AccessibleSwitchRow(
            label = stringResource(R.string.focus_pomodoro_cycle_label),
            checked = pomodoroCycle,
            onCheckedChange = { enabled ->
                onPomodoroCycleChange(enabled)
                if (enabled) onMinutesChange(25)
            }
        )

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

        Button(
            enabled = !starting,
            onClick = {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                onStartFocus()
            },
            modifier = Modifier.fillMaxWidth().height(50.dp)
        ) {
            Text(
                if (starting) stringResource(R.string.focus_checking_btn)
                else stringResource(R.string.focus_start_btn)
            )
        }

        OutlinedButton(
            onClick = onStartBreak,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(stringResource(R.string.focus_break_btn))
        }
    } else {
        if (session.kind == "focus") {
            Text(stringResource(R.string.focus_sound_title), style = MaterialTheme.typography.labelLarge)
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val modes = listOf(
                    SoundMode.OFF to stringResource(R.string.sound_off),
                    SoundMode.SOFT_RAIN to stringResource(R.string.sound_rain),
                    SoundMode.FOREST_WIND to stringResource(R.string.sound_wind),
                    SoundMode.BROWN_NOISE to stringResource(R.string.sound_brown)
                )
                modes.forEach { (mode, label) ->
                    FilterChip(
                        selected = activeSound == mode,
                        onClick = { onSoundChange(mode) },
                        label = { Text(label) }
                    )
                }
            }
        }
        Button(
            onClick = onRequestEnd,
            modifier = Modifier.fillMaxWidth().height(50.dp)
        ) {
            Text(stringResource(R.string.focus_end_btn))
        }
    }
}
