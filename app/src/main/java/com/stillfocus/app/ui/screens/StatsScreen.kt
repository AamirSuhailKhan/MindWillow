package com.stillfocus.app.ui.screens

import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.stillfocus.app.AppIconCache
import com.stillfocus.app.AppUsageInfo
import com.stillfocus.app.InstalledAppInfo
import com.stillfocus.app.R
import com.stillfocus.app.Store
import com.stillfocus.app.StoreSnapshot
import com.stillfocus.app.ui.components.BotanicalCard
import com.stillfocus.app.ui.components.CalmHorizonArt
import com.stillfocus.app.ui.components.GardenIllustration
import com.stillfocus.app.ui.components.LivingGardenSanctuaryCard
import com.stillfocus.app.ui.components.SanctuaryDividerListCard
import com.stillfocus.app.ui.components.SanctuaryEmptyState
import com.stillfocus.app.ui.components.SanctuarySettingsRow
import com.stillfocus.app.ui.components.localizedCompactMinutes
import com.stillfocus.app.ui.components.localizedDurationHours
import com.stillfocus.app.ui.components.rememberAdaptiveLayoutSpec
import com.stillfocus.app.ui.theme.LocalFocusExtras
import com.stillfocus.core.MINUTE_MS
import com.stillfocus.core.UserAgeContext
import com.stillfocus.core.calculateStreak
import com.stillfocus.core.gardenSummary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.TextStyle
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StatsScreen(
    store: Store,
    snap: StoreSnapshot,
    apps: List<InstalledAppInfo>,
    todayUsage: List<AppUsageInfo>,
    usageAllowed: Boolean,
    onOpenSettings: () -> Unit = {},
    onGoalUpdate: (Int) -> Unit = {}
) {
    val extras = LocalFocusExtras.current
    val layoutSpec = rememberAdaptiveLayoutSpec()
    var rangeIdx by remember { mutableIntStateOf(1) } // 0 = Today, 1 = 7d, 2 = 30d
    var selectedBarIndex by remember { mutableIntStateOf(-1) }
    var showGoalDialog by remember { mutableStateOf(false) }
    var showHistoryDialog by remember { mutableStateOf(false) }
    var showClearHistoryConfirm by remember { mutableStateOf(false) }
    var hideSubMinuteNoise by remember { mutableStateOf(true) }

    val zone = ZoneId.systemDefault()
    val today = LocalDate.now(zone)
    val allFocusSessions = remember(snap.history) { snap.history.filter { it.kind == "focus" } }
    val focusSessions = remember(allFocusSessions) {
        allFocusSessions.filter { it.actual > 0L }
    }

    val activeDates = remember(focusSessions) {
        focusSessions
            .filter { it.actual >= MINUTE_MS }
            .map { Instant.ofEpochMilli(it.start).atZone(zone).toLocalDate() }
            .toSet()
    }
    val streak = remember(activeDates, today) { calculateStreak(activeDates, today) }

    val daysInRange = when (rangeIdx) {
        0 -> 1
        1 -> 7
        else -> 30
    }

    val rangeSessions = remember(focusSessions, daysInRange, today) {
        val cutoff = today.minusDays((daysInRange - 1).toLong())
        focusSessions.filter {
            val d = Instant.ofEpochMilli(it.start).atZone(zone).toLocalDate()
            !d.isBefore(cutoff)
        }
    }
    val rangeMinutes = remember(rangeSessions) { (rangeSessions.sumOf { it.actual } / MINUTE_MS).toInt() }
    val totalFocusMs = remember(focusSessions) { focusSessions.sumOf { it.actual } }
    val garden = remember(totalFocusMs) { gardenSummary(totalFocusMs) }

    val todayBuckets = remember(focusSessions, today) {
        val todaySessions = focusSessions.filter {
            Instant.ofEpochMilli(it.start).atZone(zone).toLocalDate() == today
        }
        val bucketMs = LongArray(4)
        for (s in todaySessions) {
            val hr = Instant.ofEpochMilli(s.start).atZone(zone).hour
            val idx = when (hr) {
                in 0..11 -> 0 // Morning
                in 12..16 -> 1 // Afternoon
                in 17..20 -> 2 // Evening
                else -> 3 // Night
            }
            bucketMs[idx] += s.actual
        }
        bucketMs.map { it / MINUTE_MS }
    }

    val chartDates = remember(daysInRange, today) {
        if (daysInRange == 1) {
            listOf(today, today, today, today)
        } else {
            val count = if (daysInRange == 30) 10 else 7
            val step = if (daysInRange == 30) 3 else 1
            (count - 1 downTo 0).map { idx -> today.minusDays((idx * step).toLong()) }
        }
    }
    val chartMinutes = remember(focusSessions, chartDates, daysInRange, todayBuckets) {
        if (daysInRange == 1) {
            todayBuckets
        } else {
            val step = if (daysInRange == 30) 3 else 1
            chartDates.map { bucketEnd ->
                val bucketStart = bucketEnd.minusDays((step - 1).toLong())
                focusSessions
                    .filter {
                        val d = Instant.ofEpochMilli(it.start).atZone(zone).toLocalDate()
                        !d.isBefore(bucketStart) && !d.isAfter(bucketEnd)
                    }
                    .sumOf { it.actual } / MINUTE_MS
            }
        }
    }
    val chartMax = remember(chartMinutes) { chartMinutes.maxOrNull()?.coerceAtLeast(1L) ?: 1L }

    val rangeCutoffMs = remember(today, daysInRange, zone) {
        today.minusDays((daysInRange - 1).toLong()).atStartOfDay(zone).toInstant().toEpochMilli()
    }
    val rangedBlockEvents = remember(snap.blockEvents, rangeCutoffMs) {
        snap.blockEvents.filter { it.ts >= rangeCutoffMs }
    }
    val deviceUsage by produceState(initialValue = todayUsage, rangeIdx, daysInRange, todayUsage, snap.revision) {
        value = if (rangeIdx == 0) {
            todayUsage
        } else {
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                store.usageHistoryForDays(daysInRange).entries.map { AppUsageInfo(it.key, it.value) }
            }
        }
    }
    val totalScreenMins = remember(deviceUsage) {
        (deviceUsage.sumOf { it.ms } / MINUTE_MS).toInt()
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Organic Sanctuary Insights Header + Settings Shortcut
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = stringResource(R.string.insights_title),
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = stringResource(R.string.insights_sub),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surface)
                ) {
                    Icon(Icons.Default.Settings, contentDescription = stringResource(R.string.insights_settings_cta))
                }
            }
        }

        // Range Pills
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = rangeIdx == 0,
                    onClick = { rangeIdx = 0; selectedBarIndex = -1 },
                    label = { Text(stringResource(R.string.range_daily)) }
                )
                FilterChip(
                    selected = rangeIdx == 1,
                    onClick = { rangeIdx = 1; selectedBarIndex = -1 },
                    label = { Text(stringResource(R.string.range_weekly)) }
                )
                FilterChip(
                    selected = rangeIdx == 2,
                    onClick = { rangeIdx = 2; selectedBarIndex = -1 },
                    label = { Text(stringResource(R.string.range_monthly)) }
                )
            }
        }

        // Signature Matcha + Honey Hero Stat Tiles
        item {
            @Composable
            fun FocusHeroTile(modifier: Modifier = Modifier) {
                Surface(
                    modifier = modifier.semantics(mergeDescendants = true) {},
                    shape = RoundedCornerShape(22.dp),
                    color = extras.matchaSoft,
                    border = BorderStroke(1.dp, extras.hairlineBorder)
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Default.Spa, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(
                            text = stringResource(R.string.insights_focus_time),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                        )
                        Text(
                            text = localizedDurationHours(rangeMinutes),
                            style = MaterialTheme.typography.headlineSmall.copy(fontFeatureSettings = "tnum"),
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }

            @Composable
            fun ScreenTimeHeroTile(modifier: Modifier = Modifier) {
                Surface(
                    modifier = modifier.semantics(mergeDescendants = true) {},
                    shape = RoundedCornerShape(22.dp),
                    color = extras.honeyTint,
                    border = BorderStroke(1.dp, extras.hairlineBorder)
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Default.PhoneAndroid, contentDescription = null, tint = extras.honeyInk)
                        Text(
                            text = stringResource(R.string.insights_screen_time),
                            style = MaterialTheme.typography.bodySmall,
                            color = extras.honeyInk.copy(alpha = 0.85f)
                        )
                        Text(
                            text = if (usageAllowed) localizedDurationHours(totalScreenMins)
                            else stringResource(R.string.parent_health_off),
                            style = MaterialTheme.typography.headlineSmall.copy(fontFeatureSettings = "tnum"),
                            color = extras.honeyInk
                        )
                    }
                }
            }

            if (layoutSpec.stackedHeroMetrics) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    FocusHeroTile(Modifier.fillMaxWidth())
                    ScreenTimeHeroTile(Modifier.fillMaxWidth())
                }
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    FocusHeroTile(Modifier.weight(1f))
                    ScreenTimeHeroTile(Modifier.weight(1f))
                }
            }
        }

        // Period Bar Chart Card
        item {
            val chartTitleRes = when (rangeIdx) {
                0 -> R.string.insights_today_chart
                1 -> R.string.insights_weekly_chart
                else -> R.string.insights_month_chart
            }
            BotanicalCard {
                Text(stringResource(chartTitleRes), style = MaterialTheme.typography.titleLarge)
                if (chartMinutes.all { it == 0L }) {
                    CalmHorizonArt(height = 86.dp)
                    Text(
                        text = stringResource(if (daysInRange == 1) R.string.stats_today_empty else R.string.stats_chart_empty),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    val todayLabels = listOf(
                        stringResource(R.string.stats_period_morning),
                        stringResource(R.string.stats_period_afternoon),
                        stringResource(R.string.stats_period_evening),
                        stringResource(R.string.stats_period_night)
                    )
                    val compactLabels = layoutSpec.compactDayLabels
                    Row(
                        modifier = Modifier.fillMaxWidth().height(168.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        chartMinutes.forEachIndexed { idx, mins ->
                            val date = chartDates[idx]
                            val label = when {
                                daysInRange == 1 -> todayLabels[idx]
                                daysInRange == 30 -> "${date.dayOfMonth}"
                                else -> date.dayOfWeek.getDisplayName(
                                    if (compactLabels) TextStyle.NARROW else TextStyle.SHORT,
                                    Locale.getDefault()
                                ).let { raw -> if (!compactLabels && raw.all { it.code < 128 }) raw.take(3) else raw }
                            }
                            val highlighted = selectedBarIndex == idx
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 48.dp)
                                    .clickable { selectedBarIndex = if (highlighted) -1 else idx }
                                    .semantics(mergeDescendants = true) {
                                        contentDescription = "$label: $mins"
                                    },
                                verticalArrangement = Arrangement.Bottom,
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                if (!compactLabels && (daysInRange <= 7 || mins > 0L)) {
                                    Text(
                                        text = "$mins",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1
                                    )
                                    Spacer(Modifier.height(4.dp))
                                }
                                Box(
                                    modifier = Modifier
                                        .height((6 + (104f * mins / chartMax)).dp)
                                        .fillMaxWidth(if (daysInRange == 1) 0.56f else 0.72f)
                                        .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
                                        .background(
                                            if (highlighted) MaterialTheme.colorScheme.tertiary
                                            else MaterialTheme.colorScheme.primary
                                        )
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Clip
                                )
                            }
                        }
                    }
                    if (selectedBarIndex in chartDates.indices) {
                        val selMins = chartMinutes[selectedBarIndex].toInt()
                        val bucketLabel = if (daysInRange == 1) todayLabels[selectedBarIndex] else chartDates[selectedBarIndex].toString()
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = extras.matchaSoft
                        ) {
                            Text(
                                text = "$bucketLabel · ${localizedCompactMinutes(selMins)}",
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }
            }
        }

        // Shield Interceptions Card (real local logs only)
        item {
            BotanicalCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(stringResource(R.string.stats_interceptions_title), style = MaterialTheme.typography.titleLarge)
                    if (rangedBlockEvents.isNotEmpty()) {
                        TextButton(onClick = { showClearHistoryConfirm = true }) {
                            Text(stringResource(R.string.stats_clear_history))
                        }
                    }
                }
                if (rangedBlockEvents.isEmpty()) {
                    Text(
                        text = stringResource(R.string.stats_interceptions_none),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Text(
                        text = pluralStringResource(R.plurals.stats_interceptions_count, rangedBlockEvents.size, rangedBlockEvents.size),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    val byPkg = remember(rangedBlockEvents) {
                        rangedBlockEvents.groupBy { it.pkg }.entries.sortedByDescending { it.value.size }.take(3)
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        byPkg.forEach { (bPkg, events) ->
                            val label = apps.firstOrNull { it.pkg == bPkg }?.label ?: bPkg.substringAfterLast('.')
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                com.stillfocus.app.ui.components.AppIconBadge(pkg = bPkg, size = 24.dp)
                                Text("$label (${events.size})", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
                Text(
                    text = stringResource(R.string.stats_interceptions_note),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Grouped Interactive Highlights (Settings accessible via single top-right ⚙️ button)
        item {
            val totalDurationStr = localizedDurationHours((totalFocusMs / MINUTE_MS).toInt())
            SanctuaryDividerListCard {
                SanctuarySettingsRow(
                    title = stringResource(R.string.insights_goals_row),
                    valueOrSubtitle = pluralStringResource(R.plurals.stat_days_fmt, streak, streak),
                    leadingIcon = Icons.Default.EmojiEvents,
                    showDividerAfter = true,
                    onClick = { showGoalDialog = true }
                )
                SanctuarySettingsRow(
                    title = stringResource(R.string.insights_history_row),
                    valueOrSubtitle = pluralStringResource(
                        R.plurals.insights_sessions_hours_fmt,
                        focusSessions.size,
                        focusSessions.size,
                        totalDurationStr
                    ),
                    leadingIcon = Icons.Default.History,
                    showDividerAfter = false,
                    onClick = { showHistoryDialog = true }
                )
            }
        }

        // Focus Garden Card
        item {
            val stageName = when (garden.stageKey) {
                "seed" -> stringResource(R.string.garden_stage_seed)
                "sprout" -> stringResource(R.string.garden_stage_sprout)
                "sapling" -> stringResource(R.string.garden_stage_sapling)
                "tree" -> stringResource(R.string.garden_stage_tree)
                else -> stringResource(R.string.garden_stage_grove)
            }
            BotanicalCard {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.garden_title), style = MaterialTheme.typography.titleLarge)
                    Surface(shape = RoundedCornerShape(14.dp), color = extras.matchaSoft) {
                        Text(
                            text = stageName,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
                GardenIllustration(garden = garden, height = 96.dp)
                Text(
                    text = pluralStringResource(R.plurals.garden_meta_fmt, garden.leaves, garden.level, garden.leaves, garden.totalMinutes.toInt()),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                val ctx = LocalContext.current
                val shareBody = pluralStringResource(
                    R.plurals.stats_share_fmt,
                    daysInRange,
                    rangeMinutes,
                    daysInRange,
                    streak,
                    garden.leaves
                )
                OutlinedButton(
                    shape = RoundedCornerShape(24.dp),
                    onClick = {
                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, shareBody)
                        }
                        ctx.startActivity(Intent.createChooser(sendIntent, ctx.getString(R.string.stats_share_btn)))
                    },
                    modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp)
                ) {
                    Icon(Icons.Default.Share, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.stats_share_btn))
                }
            }
        }

        // Personal Living Garden (every real completed session sprouted cleanly, never cloned pots)
        item {
            LivingGardenSanctuaryCard(
                sessions = focusSessions,
                garden = garden
            )
        }

        // 28-Day Focus Heatmap
        item {
            val dayMinutesMap = remember(focusSessions) {
                focusSessions.groupBy { Instant.ofEpochMilli(it.start).atZone(zone).toLocalDate() }
                    .mapValues { (_, list) -> (list.sumOf { it.actual } / MINUTE_MS).toInt() }
            }
            val heatDays = remember(today) { (27L downTo 0L).map { today.minusDays(it) } }
            BotanicalCard {
                Text(stringResource(R.string.stats_heatmap_title), style = MaterialTheme.typography.titleLarge)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    heatDays.chunked(7).forEach { weekRow ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            weekRow.forEach { d ->
                                val mins = dayMinutesMap[d] ?: 0
                                val alpha = when {
                                    mins >= 90 -> 1.0f
                                    mins >= 45 -> 0.7f
                                    mins > 0 -> 0.35f
                                    else -> 0.1f
                                }
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(26.dp)
                                        .semantics { contentDescription = "$d: $mins min" },
                                    shape = RoundedCornerShape(6.dp),
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = alpha)
                                ) {}
                            }
                        }
                    }
                }
            }
        }

        // Adult-only completion insights (hidden in Child / Unknown profiles)
        if (snap.parentConfig.ageContext == UserAgeContext.ADULT_18_PLUS && !snap.parentConfig.kidsModeActive) {
            item {
                val topOpened = todayUsage.maxByOrNull { it.launches }
                val totalCompleted = rangeSessions.count {
                    com.stillfocus.core.LivingPlantGrowth.isEligibleCompletedSession(it.kind, it.actual, it.duration, it.finished)
                }
                val completionRate = if (rangeSessions.isEmpty()) 0 else (totalCompleted * 100) / rangeSessions.size
                BotanicalCard(containerColor = extras.lavenderTint.copy(alpha = 0.55f)) {
                    Text(stringResource(R.string.insights_completion_title), style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = pluralStringResource(
                            R.plurals.insights_completion_rate_fmt,
                            rangeSessions.size,
                            completionRate,
                            rangeSessions.size
                        ),
                        style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum")
                    )
                    if (topOpened != null && topOpened.launches > 0) {
                        val pm = LocalContext.current.packageManager
                        val topName = remember(topOpened.pkg, apps) {
                            resolveDisplayAppName(pm, apps, topOpened.pkg)
                        }
                        Text(
                            text = stringResource(R.string.insights_opens_short_fmt, topName, topOpened.launches),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Achievements
        item {
            val allAchievements = listOf(
                "first_session" to stringResource(R.string.ach_first_session),
                "streak_3" to stringResource(R.string.ach_streak_3),
                "streak_7" to stringResource(R.string.ach_streak_7),
                "leaves_10" to stringResource(R.string.ach_leaves_10),
                "hours_10" to stringResource(R.string.ach_hours_10),
                "strict_5" to stringResource(R.string.ach_strict_5),
                "tasks_5" to stringResource(R.string.ach_tasks_5)
            )
            BotanicalCard {
                Text(stringResource(R.string.achievements_title), style = MaterialTheme.typography.titleLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    allAchievements.forEach { (id, label) ->
                        val unlocked = id in snap.unlockedAchievements
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (unlocked) extras.matchaSoft else MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Text(
                                text = (if (unlocked) "✓ " else "") + label,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = if (unlocked) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (unlocked) MaterialTheme.colorScheme.onPrimaryContainer
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Subject Totals
        item {
            BotanicalCard {
                Text(stringResource(R.string.stats_subjects_title), style = MaterialTheme.typography.titleLarge)
                if (rangeSessions.isEmpty()) {
                    SanctuaryEmptyState(
                        icon = Icons.Default.Spa,
                        message = stringResource(R.string.stats_subjects_empty)
                    )
                } else {
                    val maxSubjMins = rangeSessions.groupBy { it.subject }
                        .maxOfOrNull { it.value.sumOf { s -> s.actual } / MINUTE_MS }?.coerceAtLeast(1L) ?: 1L
                    rangeSessions.groupBy { it.subject }.forEach { (subj, items) ->
                        val mins = (items.sumOf { it.actual } / MINUTE_MS).toInt()
                        val displaySubj = if (subj == "General") stringResource(R.string.subject_general) else subj
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(displaySubj, style = MaterialTheme.typography.bodyLarge)
                                Text(
                                    text = localizedDurationHours(mins),
                                    style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            LinearProgressIndicator(
                                progress = { (mins.toFloat() / maxSubjMins).coerceIn(0.05f, 1f) },
                                modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp))
                            )
                        }
                    }
                }
            }
        }

        // Device Screen Time Breakdown
        item {
            val context = LocalContext.current
            BotanicalCard {
                Text(stringResource(R.string.stats_screentime_title), style = MaterialTheme.typography.titleLarge)
                if (!usageAllowed) {
                    SanctuaryEmptyState(
                        icon = Icons.Default.PhoneAndroid,
                        message = stringResource(R.string.stats_screentime_perm),
                        actionLabel = stringResource(R.string.stats_open_usage_btn),
                        onAction = {
                            context.startActivity(
                                Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            )
                        }
                    )
                } else if (deviceUsage.isEmpty()) {
                    SanctuaryEmptyState(
                        icon = Icons.Default.PhoneAndroid,
                        message = stringResource(R.string.stats_screentime_empty)
                    )
                } else {
                    val pm = context.packageManager
                    val maxUsageMs = deviceUsage.maxOfOrNull { it.ms }?.coerceAtLeast(1L) ?: 1L
                    deviceUsage.take(12).forEach { entry ->
                        val label = remember(entry.pkg, apps) {
                            resolveDisplayAppName(pm, apps, entry.pkg)
                        }
                        val iconBmp by produceState<Bitmap?>(
                            initialValue = AppIconCache.getCachedBitmap(context, entry.pkg),
                            key1 = entry.pkg
                        ) {
                            if (value == null) {
                                value = AppIconCache.loadBitmap(context, entry.pkg)
                            }
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                if (iconBmp != null) {
                                    Image(
                                        bitmap = iconBmp!!.asImageBitmap(),
                                        contentDescription = null,
                                        modifier = Modifier.size(28.dp).clip(RoundedCornerShape(7.dp))
                                    )
                                } else {
                                    Surface(
                                        modifier = Modifier.size(28.dp),
                                        shape = RoundedCornerShape(7.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(Icons.Default.Shield, contentDescription = null, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                                Spacer(Modifier.width(10.dp))
                                Text(label, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                val entryMins = (entry.ms / MINUTE_MS).toInt()
                                val minsLabel = localizedCompactMinutes(entryMins)
                                val statText = if (entry.launches > 0) {
                                    stringResource(R.string.insights_opens_short_fmt, minsLabel, entry.launches)
                                } else {
                                    minsLabel
                                }
                                Text(
                                    text = statText,
                                    style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            LinearProgressIndicator(
                                progress = { (entry.ms.toFloat() / maxUsageMs).coerceIn(0.02f, 1f) },
                                modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(4.dp))
                            )
                        }
                    }
                }
            }
        }

        // Recent Sessions
        item {
            BotanicalCard {
                Text(stringResource(R.string.stats_history_title), style = MaterialTheme.typography.titleLarge)
                if (focusSessions.isEmpty()) {
                    SanctuaryEmptyState(
                        icon = Icons.Default.History,
                        message = stringResource(R.string.stats_subjects_empty)
                    )
                } else {
                    focusSessions.take(15).forEach { s ->
                        val d = Instant.ofEpochMilli(s.start).atZone(zone).toLocalDate()
                        val dispSubj = if (s.subject == "General") stringResource(R.string.subject_general) else s.subject
                        val recentDurText = if (s.actual in 1L until MINUTE_MS) {
                            stringResource(R.string.duration_lt_one_min)
                        } else {
                            localizedCompactMinutes((s.actual / MINUTE_MS).toInt())
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("$d · $dispSubj", style = MaterialTheme.typography.bodyMedium)
                            Text(
                                text = recentDurText,
                                style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(12.dp)) }
    }

    if (showGoalDialog) {
        val currentGoal = snap.dailyGoalMin
        AlertDialog(
            onDismissRequest = { showGoalDialog = false },
            title = { Text(stringResource(R.string.insights_goal_dialog_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf(30, 60, 120, 180, 240).forEach { mins ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .clickable {
                                    onGoalUpdate(mins)
                                    showGoalDialog = false
                                }
                                .padding(horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = currentGoal == mins,
                                onClick = {
                                    onGoalUpdate(mins)
                                    showGoalDialog = false
                                }
                            )
                            Text(localizedCompactMinutes(mins), style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showGoalDialog = false }) { Text(stringResource(R.string.ok)) }
            }
        )
    }

    if (showHistoryDialog) {
        val visibleHistory = remember(focusSessions, hideSubMinuteNoise) {
            if (hideSubMinuteNoise) focusSessions.filter { it.actual >= MINUTE_MS } else focusSessions
        }
        AlertDialog(
            onDismissRequest = { showHistoryDialog = false },
            title = { Text(stringResource(R.string.insights_history_dialog_title)) },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 380.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { hideSubMinuteNoise = !hideSubMinuteNoise },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = hideSubMinuteNoise,
                            onCheckedChange = { hideSubMinuteNoise = it }
                        )
                        Text(
                            text = stringResource(R.string.stats_hide_short_canceled),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (visibleHistory.isEmpty()) {
                        Text(stringResource(R.string.insights_no_history), style = MaterialTheme.typography.bodyMedium)
                    } else {
                        visibleHistory.take(30).forEach { s ->
                            val d = Instant.ofEpochMilli(s.start).atZone(zone).toLocalDate()
                            val dispSubj = if (s.subject == "General") stringResource(R.string.subject_general) else s.subject
                            val durationLabel = if (s.actual < MINUTE_MS) {
                                stringResource(
                                    R.string.duration_seconds_fmt,
                                    (s.actual / 1000L).toInt().coerceAtLeast(0)
                                )
                            } else {
                                localizedCompactMinutes((s.actual / MINUTE_MS).toInt())
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("$d · $dispSubj", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                                Text(
                                    text = durationLabel,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = { showHistoryDialog = false }) { Text(stringResource(R.string.ok)) }
            }
        )
    }

    if (showClearHistoryConfirm) {
        AlertDialog(
            onDismissRequest = { showClearHistoryConfirm = false },
            title = { Text(stringResource(R.string.stats_clear_history_confirm_title)) },
            text = { Text(stringResource(R.string.stats_clear_history_confirm_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showClearHistoryConfirm = false
                        store.clearBlockEventsAsync()
                    }
                ) {
                    Text(stringResource(R.string.clear), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearHistoryConfirm = false }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }
}

private fun resolveDisplayAppName(
    pm: PackageManager,
    apps: List<InstalledAppInfo>,
    pkg: String
): String {
    apps.firstOrNull { it.pkg == pkg }?.let { return it.label }
    return runCatching {
        pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString().takeIf { it.isNotBlank() }
    }.getOrNull() ?: pkg
}
