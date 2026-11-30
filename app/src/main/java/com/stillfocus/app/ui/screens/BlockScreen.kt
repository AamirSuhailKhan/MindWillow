package com.stillfocus.app.ui.screens

import android.content.Intent
import android.graphics.Bitmap
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import com.stillfocus.app.AppIconCache
import com.stillfocus.app.AppRuntimeState
import com.stillfocus.app.AppUsageInfo
import com.stillfocus.app.InstalledAppInfo
import com.stillfocus.app.LocaleHelper
import com.stillfocus.app.ParentAuthController
import com.stillfocus.app.R
import com.stillfocus.app.Rule
import com.stillfocus.app.Store
import com.stillfocus.app.StoreSnapshot
import com.stillfocus.app.daysFromMask
import com.stillfocus.app.ui.components.AccessibleSwitchRow
import com.stillfocus.app.ui.components.BotanicalCard
import com.stillfocus.app.ui.components.ChoiceDropdownRow
import com.stillfocus.app.ui.components.SanctuaryDividerListCard
import com.stillfocus.app.ui.components.SanctuaryPrimaryButton
import com.stillfocus.app.ui.components.SanctuarySettingsRow
import com.stillfocus.app.ui.theme.LocalFocusExtras
import com.stillfocus.core.CURATED_STUDY_SHORTCUTS
import com.stillfocus.core.DomainCategory
import com.stillfocus.core.MINUTE_MS
import com.stillfocus.core.ModeCategory
import com.stillfocus.core.ModeConfig
import com.stillfocus.core.NextScheduledRestriction
import com.stillfocus.core.STANDALONE_BREAK_ID
import com.stillfocus.core.Schedule
import com.stillfocus.core.ShieldProtectionStage
import com.stillfocus.core.ShieldStatusEvaluator
import com.stillfocus.core.YouTubeRuleKind
import com.stillfocus.core.YouTubeStudyItem
import com.stillfocus.core.normalizeDomainRule
import com.stillfocus.core.parseYouTubeTarget
import com.stillfocus.core.supportedBrowserNames
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.DayOfWeek
import java.time.LocalDateTime
import java.time.format.TextStyle
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BlockScreen(
    store: Store,
    snap: StoreSnapshot,
    apps: List<InstalledAppInfo>,
    usageList: List<AppUsageInfo>,
    permitted: Boolean,
    usageAllowed: Boolean,
    parentAuth: ParentAuthController,
    initialSubTab: Int = 0,
    resumeTick: Int = 0,
    onOpenPlan: () -> Unit = {},
    onNotice: (String) -> Unit
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val extras = LocalFocusExtras.current

    var showDisclosure by remember { mutableStateOf(false) }
    var showManageShield by remember { mutableStateOf(false) }
    var showSchedulesDialog by remember { mutableStateOf(false) }
    var shieldPauseTrigger by remember { mutableIntStateOf(0) }
    var subTab by remember(initialSubTab) { mutableIntStateOf(initialSubTab) }
    var search by remember { mutableStateOf("") }
    var appFilter by remember { mutableIntStateOf(0) } // 0 = All, 1 = Selected, 2 = Limits/Pause
    val allowlistMode = snap.legacyAllowlistMode

    val health = remember(
        permitted,
        usageAllowed,
        resumeTick,
        shieldPauseTrigger,
        AppRuntimeState.isAccessibilityBound,
        AppRuntimeState.isAccessibilityInterrupted,
        AppRuntimeState.isShieldTemporarilyPaused
    ) {
        AppRuntimeState.computeShieldHealth(context)
    }

    val batteryOptimized = !health.batteryOptimizationIgnored

    val usageMap = remember(usageList) { usageList.associateBy { it.pkg } }
    val ruleMap = remember(snap.rules) { snap.rules.associateBy { it.pkg } }
    val blockedCount = remember(snap.rules) { snap.rules.count { it.blocked } }
    val limitsCount = remember(snap.rules) { snap.rules.count { it.limit > 0 || it.pause } }
    val nowLocal = remember(resumeTick, snap.revision) { LocalDateTime.now() }
    val shieldStatus = remember(health, snap, nowLocal, blockedCount, limitsCount, allowlistMode) {
        val activeModeState = snap.activeMode
        val isBreak = activeModeState?.modeId == STANDALONE_BREAK_ID
        val activeModeConfig = activeModeState?.takeIf { !isBreak }?.let { am ->
            snap.modes.firstOrNull { it.id == am.modeId }
        }
        val activeLabel = when {
            activeModeConfig != null -> LocaleHelper.localizedModeName(context, activeModeConfig)
            activeModeState != null && !isBreak -> activeModeState.subject.ifBlank {
                context.getString(R.string.focus_session_label_default)
            }
            snap.active?.kind == "focus" -> snap.active.subject
            else -> null
        }
        val scheduledCandidates = snap.modes.filter { !it.futureScoped && it.enabled && it.scheduleEnabled }
        val activeSchedModes = scheduledCandidates.filter { it.isScheduledActive(nowLocal) }
        val shieldSchedules = snap.plans.map { Schedule(it.start, it.end, daysFromMask(it.days)) }
        val hasModeLimits = snap.modes.any { !it.futureScoped && it.enabled && it.appLimitsMin.isNotEmpty() }
        ShieldStatusEvaluator.evaluate(
            health = health,
            nowLocal = nowLocal,
            configuredBlockedApps = blockedCount,
            configuredLimitsCount = limitsCount,
            configuredPauseCount = snap.rules.count { it.pause },
            configuredShortsEnabled = snap.legacyShortsEnabled,
            configuredAllowlistMode = allowlistMode,
            hasAnyModeDailyLimits = hasModeLimits,
            activeSessionOrModeLabel = activeLabel,
            activeModeConfig = activeModeConfig,
            activeScheduledModes = activeSchedModes,
            shieldSchedules = shieldSchedules,
            scheduledModeCandidates = scheduledCandidates,
            kidsPolicy = snap.parentConfig.toKidsPolicyConfig()
        )
    }

    val filteredApps = remember(apps, search, appFilter, ruleMap) {
        apps.filter { app ->
            val matchesQuery = search.isBlank() ||
                app.label.contains(search, ignoreCase = true) ||
                app.pkg.contains(search, ignoreCase = true)
            val rule = ruleMap[app.pkg]
            val matchesFilter = when (appFilter) {
                1 -> rule?.blocked == true
                2 -> rule != null && (rule.limit > 0 || rule.pause)
                else -> true
            }
            matchesQuery && matchesFilter
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .imePadding(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Organic Sanctuary Header
        item {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = stringResource(R.string.shield_title),
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = stringResource(R.string.shield_sub),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Accurate 6-State Shield Protection Status Card
        item {
            val nextScheduleText = shieldStatus.nextScheduled?.let { nxt ->
                val timeText = "%02d:%02d".format(nxt.startMin / 60, nxt.startMin % 60)
                val localizedSource = when (nxt.sourceType) {
                    NextScheduledRestriction.ScheduleSourceType.SHIELD_PLAN ->
                        stringResource(R.string.shield_schedule_unnamed)
                    NextScheduledRestriction.ScheduleSourceType.KIDS_SCHOOL ->
                        stringResource(R.string.parent_school_dialog_title)
                    NextScheduledRestriction.ScheduleSourceType.KIDS_BEDTIME ->
                        stringResource(R.string.parent_bedtime_dialog_title)
                    NextScheduledRestriction.ScheduleSourceType.MODE_SCHEDULE -> {
                        val tmpl = nxt.modeTemplateKey
                        if (!tmpl.isNullOrBlank()) {
                            LocaleHelper.localizedModeName(
                                context,
                                ModeConfig(
                                    id = tmpl,
                                    templateKey = tmpl,
                                    name = nxt.label,
                                    iconKey = "tune",
                                    colorHex = "#204A39",
                                    category = ModeCategory.CUSTOM,
                                    durationMin = 30
                                )
                            )
                        } else {
                            nxt.label
                        }
                    }
                }
                val whenStr = when (nxt.daysAhead) {
                    0 -> stringResource(R.string.shield_schedule_today_fmt, timeText, localizedSource)
                    1 -> stringResource(R.string.shield_schedule_tomorrow_fmt, timeText, localizedSource)
                    else -> {
                        val dayName = nxt.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault())
                        stringResource(R.string.shield_schedule_day_fmt, dayName, timeText, localizedSource)
                    }
                }
                stringResource(R.string.shield_next_schedule_fmt, whenStr)
            }

            when (shieldStatus.stage) {
                ShieldProtectionStage.PAUSED -> {
                    BotanicalCard(containerColor = extras.statusOffBg) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = stringResource(R.string.shield_paused_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = extras.statusOffInk
                            )
                            Text(
                                text = stringResource(R.string.shield_paused_desc),
                                style = MaterialTheme.typography.bodySmall,
                                color = extras.statusOffInk.copy(alpha = 0.88f)
                            )
                            if (nextScheduleText != null) {
                                Text(
                                    text = nextScheduleText,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = extras.statusOffInk
                                )
                            }
                            SanctuaryPrimaryButton(
                                text = stringResource(R.string.shield_resume_btn),
                                onClick = {
                                    AppRuntimeState.isShieldTemporarilyPaused = false
                                    shieldPauseTrigger++
                                    store.refreshSnapshotAsync()
                                }
                            )
                        }
                    }
                }
                ShieldProtectionStage.INTERRUPTED -> {
                    BotanicalCard(containerColor = extras.statusOffBg) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = stringResource(R.string.shield_interrupted_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = extras.statusOffInk
                            )
                            Text(
                                text = stringResource(R.string.shield_interrupted_desc),
                                style = MaterialTheme.typography.bodySmall,
                                color = extras.statusOffInk.copy(alpha = 0.88f)
                            )
                            if (nextScheduleText != null) {
                                Text(
                                    text = nextScheduleText,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = extras.statusOffInk
                                )
                            }
                            SanctuaryPrimaryButton(
                                text = stringResource(R.string.shield_open_a11y_settings),
                                onClick = { context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
                            )
                        }
                    }
                }
                ShieldProtectionStage.ACTIVE_ENFORCING, ShieldProtectionStage.READY_ARMED -> {
                    val enforcingNow = shieldStatus.stage == ShieldProtectionStage.ACTIVE_ENFORCING
                    val cardBg = if (enforcingNow) extras.statusActiveBg else extras.skyTint
                    val cardInk = if (enforcingNow) extras.statusActiveInk else extras.skyInk
                    val titleRes = if (enforcingNow) R.string.shield_protection_on else R.string.shield_protection_ready
                    val subtitleText = if (enforcingNow) {
                        when {
                            shieldStatus.enforcingKids -> stringResource(R.string.shield_active_kids_desc)
                            shieldStatus.activeRestrictedAppsCount > 0 -> pluralStringResource(
                                R.plurals.shield_summary_fmt,
                                shieldStatus.activeRestrictedAppsCount,
                                shieldStatus.activeRestrictedAppsCount
                            )
                            !shieldStatus.activeLabel.isNullOrBlank() -> stringResource(
                                R.string.shield_active_mode_fmt,
                                shieldStatus.activeLabel.orEmpty()
                            )
                            else -> stringResource(R.string.shield_active_monitors_desc)
                        }
                    } else {
                        when {
                            blockedCount > 0 && allowlistMode -> pluralStringResource(
                                R.plurals.shield_ready_will_allow_fmt,
                                blockedCount,
                                blockedCount
                            )
                            blockedCount > 0 -> pluralStringResource(
                                R.plurals.shield_ready_will_restrict_fmt,
                                blockedCount,
                                blockedCount
                            )
                            else -> stringResource(R.string.shield_ready_empty_desc)
                        }
                    }

                    BotanicalCard(containerColor = cardBg) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.surface),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (enforcingNow) Icons.Default.CheckCircle else Icons.Default.Shield,
                                        contentDescription = null,
                                        tint = cardInk
                                    )
                                }
                                Column {
                                    Text(
                                        text = stringResource(titleRes),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = cardInk
                                    )
                                    Text(
                                        text = subtitleText,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = cardInk.copy(alpha = 0.88f)
                                    )
                                }
                            }
                            Switch(
                                checked = true,
                                onCheckedChange = { showManageShield = true }
                            )
                        }
                        if (enforcingNow && !shieldStatus.enforcingSessionOrMode && blockedCount > 0) {
                            Text(
                                text = pluralStringResource(R.plurals.shield_ready_will_restrict_fmt, blockedCount, blockedCount),
                                style = MaterialTheme.typography.bodySmall,
                                color = cardInk.copy(alpha = 0.88f)
                            )
                        }
                        if (nextScheduleText != null) {
                            Text(
                                text = nextScheduleText,
                                style = MaterialTheme.typography.bodySmall,
                                color = cardInk
                            )
                        }
                        if (shieldStatus.limitedByUsageAccess) {
                            Text(
                                text = stringResource(R.string.shield_limited_usage_desc),
                                style = MaterialTheme.typography.bodySmall,
                                color = extras.honeyInk
                            )
                        }
                        if (!usageAllowed) {
                            OutlinedButton(
                                onClick = { context.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)) },
                                shape = RoundedCornerShape(24.dp),
                                modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp)
                            ) {
                                Text(stringResource(R.string.block_usage_cta))
                            }
                        }
                    }
                }
                ShieldProtectionStage.TURNED_OFF -> {
                    BotanicalCard(containerColor = extras.statusOffBg) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = stringResource(R.string.shield_protection_off),
                                style = MaterialTheme.typography.titleMedium,
                                color = extras.statusOffInk
                            )
                            Text(
                                text = stringResource(R.string.block_service_off),
                                style = MaterialTheme.typography.bodySmall,
                                color = extras.statusOffInk.copy(alpha = 0.88f)
                            )
                            if (nextScheduleText != null) {
                                Text(
                                    text = nextScheduleText,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = extras.statusOffInk
                                )
                            }
                            SanctuaryPrimaryButton(
                                text = stringResource(R.string.shield_turn_on),
                                onClick = { showDisclosure = true }
                            )
                            if (health.likelySideloadRestricted) {
                                Text(
                                    text = stringResource(R.string.disclosure_restricted_note),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = extras.statusOffInk.copy(alpha = 0.9f)
                                )
                                OutlinedButton(
                                    onClick = {
                                        context.startActivity(
                                            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                                data = "package:${context.packageName}".toUri()
                                            }
                                        )
                                    },
                                    shape = RoundedCornerShape(24.dp),
                                    modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp)
                                ) {
                                    Text(stringResource(R.string.disclosure_open_app_info))
                                }
                            }
                            if (!usageAllowed) {
                                OutlinedButton(
                                    onClick = { context.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)) },
                                    shape = RoundedCornerShape(24.dp),
                                    modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp)
                                ) {
                                    Text(stringResource(R.string.block_usage_cta))
                                }
                            }
                        }
                    }
                }
            }
        }

        if (permitted && batteryOptimized) {
            item {
                val brand = remember {
                    Build.MANUFACTURER.replaceFirstChar { it.uppercase() }.ifBlank { "Android" }
                }
                BotanicalCard(containerColor = extras.honeyTint) {
                    Text(
                        text = stringResource(R.string.block_battery_title, brand),
                        style = MaterialTheme.typography.titleMedium,
                        color = extras.honeyInk
                    )
                    Text(
                        text = stringResource(R.string.block_battery_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = extras.honeyInk.copy(alpha = 0.88f)
                    )
                    OutlinedButton(
                        onClick = {
                            val intent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
                            val fallback = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                data = "package:${context.packageName}".toUri()
                            }
                            runCatching { context.startActivity(intent) }
                                .onFailure { runCatching { context.startActivity(fallback) } }
                        },
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp)
                    ) {
                        Text(stringResource(R.string.block_battery_cta))
                    }
                }
            }
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !health.exactAlarmsGranted) {
            item {
                BotanicalCard(containerColor = extras.skyTint) {
                    Text(
                        text = stringResource(R.string.exact_alarm_fallback_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = extras.skyInk
                    )
                    OutlinedButton(
                        onClick = {
                            val req = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                                data = "package:${context.packageName}".toUri()
                            }
                            val fallback = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                data = "package:${context.packageName}".toUri()
                            }
                            runCatching { context.startActivity(req) }
                                .onFailure { runCatching { context.startActivity(fallback) } }
                        },
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp)
                    ) {
                        Text(stringResource(R.string.exact_alarm_allow_cta))
                    }
                }
            }
        }

        // Sub-Tab Pill Strip (FlowRow wraps cleanly at 1.0x..2.0x font scales with no edge clipping)
        item {
            val shieldTabs = listOf(
                0 to stringResource(R.string.block_tab_apps),
                1 to stringResource(R.string.block_tab_selective),
                2 to stringResource(R.string.block_tab_yt),
                3 to stringResource(R.string.block_tab_kids)
            )
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                shieldTabs.forEach { (idx, label) ->
                    FilterChip(
                        selected = subTab == idx,
                        onClick = { subTab = idx },
                        label = { Text(label) }
                    )
                }
            }
        }

        if (subTab == 1) {
            item {
                val shorts = snap.legacyShortsEnabled
                var domains by remember(snap.legacyDomains) {
                    mutableStateOf(snap.legacyDomains.joinToString(","))
                }
                val savedMsg = stringResource(R.string.selective_save)

                BotanicalCard {
                    Text(stringResource(R.string.selective_title), style = MaterialTheme.typography.titleLarge)
                    Text(
                        text = stringResource(R.string.selective_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    AccessibleSwitchRow(
                        label = stringResource(R.string.selective_shorts),
                        checked = shorts
                    ) { enabled ->
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        store.setPrefBooleanAsync("shorts", enabled)
                    }
                    Text(
                        text = stringResource(R.string.reels_experimental_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    val igBlocked = ruleMap["com.instagram.android"]?.blocked == true
                    val fbBlocked = ruleMap["com.facebook.katana"]?.blocked == true
                    if (!igBlocked || !fbBlocked) {
                        OutlinedButton(
                            onClick = {
                                if (!igBlocked) {
                                    val r = ruleMap["com.instagram.android"]
                                    store.rule("com.instagram.android", r?.limit ?: 0, true, r?.pause == true)
                                }
                                if (!fbBlocked) {
                                    val r = ruleMap["com.facebook.katana"]
                                    store.rule("com.facebook.katana", r?.limit ?: 0, true, r?.pause == true)
                                }
                                onNotice(context.getString(R.string.reels_block_full_done))
                            },
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(stringResource(R.string.reels_block_full_cta))
                        }
                    }
                    OutlinedTextField(
                        value = domains,
                        onValueChange = { domains = it },
                        label = { Text(stringResource(R.string.selective_domains_hint)) },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    SanctuaryPrimaryButton(
                        text = stringResource(R.string.selective_save),
                        onClick = {
                            val normalized = domains.split(',', ' ', '\n')
                                .mapNotNull { normalizeDomainRule(it) }
                                .distinct()
                            val joined = normalized.joinToString(",")
                            store.setLegacyDomainsAsync(joined)
                            domains = joined
                            onNotice(savedMsg)
                        }
                    )
                }
            }
            item {
                BotanicalCard {
                    Text(stringResource(R.string.safe_browsing_title), style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = stringResource(R.string.safe_browsing_unsupported),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = stringResource(R.string.block_heuristic_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    DomainCategory.entries.forEach { cat ->
                        val catLabel = when (cat) {
                            DomainCategory.ADULT_UNSAFE -> stringResource(R.string.domain_cat_unsafe)
                            DomainCategory.SOCIAL -> stringResource(R.string.domain_cat_social)
                            DomainCategory.VIDEO_ENTERTAINMENT -> stringResource(R.string.domain_cat_video)
                            DomainCategory.GAMING -> stringResource(R.string.domain_cat_gaming)
                            DomainCategory.SHOPPING -> stringResource(R.string.domain_cat_shopping)
                        }
                        AccessibleSwitchRow(
                            label = catLabel,
                            checked = cat in snap.enabledBrowserCategories
                        ) { enabled ->
                            store.setBrowserCategoryAsync(cat, enabled)
                        }
                    }
                    Text(
                        text = stringResource(R.string.block_supported_browsers_fmt, supportedBrowserNames().joinToString(", ")),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        } else if (subTab == 2) {
            item {
                var ytInput by remember { mutableStateOf("") }
                var libraryQuery by remember { mutableStateOf("") }
                val now = java.time.LocalDateTime.now()
                val parentPolicy = snap.parentConfig.toKidsPolicyConfig()
                val editsLocked = snap.isStrictActive() || parentPolicy.kidsModeActive ||
                    parentPolicy.schoolSchedule?.active(now) == true || parentPolicy.bedtimeSchedule?.active(now) == true ||
                    snap.modes.any { it.strictMode && it.isScheduledActive(now) }
                val blockHome = snap.ytBlockHome
                val blockComments = snap.ytBlockComments

                BotanicalCard(containerColor = extras.matchaSoft) {
                    Icon(Icons.Default.PlayCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(32.dp))
                    Text(stringResource(R.string.study_library_title), style = MaterialTheme.typography.headlineSmall)
                    Text(stringResource(R.string.study_library_description), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (editsLocked) Text(stringResource(R.string.study_library_locked), color = MaterialTheme.colorScheme.tertiary)
                    Text(
                        text = stringResource(R.string.yt_study_disclaimer),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    AccessibleSwitchRow(
                        label = stringResource(R.string.yt_study_home_toggle),
                        checked = blockHome
                    ) { v ->
                        if (!editsLocked) store.setPrefBooleanAsync("yt_block_home", v)
                    }
                    AccessibleSwitchRow(
                        label = stringResource(R.string.yt_study_comments_toggle),
                        checked = blockComments
                    ) { v ->
                        if (!editsLocked) store.setPrefBooleanAsync("yt_block_comments", v)
                    }
                    if (snap.youtubeItems.isEmpty()) {
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.yt_empty_allowlist_warning),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                                OutlinedButton(
                                    onClick = {
                                        store.addYouTubeItemAsync(
                                            YouTubeStudyItem(0L, YouTubeRuleKind.CHANNEL, "@khanacademy", "Khan Academy")
                                        )
                                        store.addYouTubeItemAsync(
                                            YouTubeStudyItem(0L, YouTubeRuleKind.CHANNEL, "@NCERTOFFICIAL", "NCERT Official")
                                        )
                                        onNotice(context.getString(R.string.yt_starter_added))
                                    },
                                    enabled = !editsLocked,
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(stringResource(R.string.yt_add_starter_channels))
                                }
                            }
                        }
                    }
                    OutlinedTextField(
                        value = ytInput,
                        onValueChange = { ytInput = it },
                        label = { Text(stringResource(R.string.yt_study_hint)) },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    SanctuaryPrimaryButton(
                        text = stringResource(R.string.yt_study_add),
                        enabled = ytInput.isNotBlank() && !editsLocked,
                        onClick = {
                            val parsed = parseYouTubeTarget(ytInput)
                            if (parsed != null) {
                                store.addYouTubeItemAsync(parsed)
                                ytInput = ""
                                onNotice(context.getString(R.string.block_yt_added_fmt, parsed.label))
                            } else {
                                onNotice(context.getString(R.string.block_yt_invalid))
                            }
                        }
                    )
                    OutlinedTextField(value = libraryQuery, onValueChange = { libraryQuery = it },
                        label = { Text(stringResource(R.string.study_library_search)) }, singleLine = true,
                        modifier = Modifier.fillMaxWidth())
                    val filtered = snap.youtubeItems.filter { it.label.contains(libraryQuery, ignoreCase = true) || it.value.contains(libraryQuery, ignoreCase = true) }
                    if (filtered.isEmpty() && libraryQuery.isNotBlank()) Text(stringResource(R.string.study_library_no_results))
                    filtered.forEach { item ->
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(item.label, style = MaterialTheme.typography.bodyMedium)
                                Text("${item.kind.name}: ${item.value}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            TextButton(
                                onClick = {
                                    val url = when (item.kind) {
                                        YouTubeRuleKind.VIDEO -> "https://www.youtube.com/watch?v=${item.value}"
                                        YouTubeRuleKind.PLAYLIST -> "https://www.youtube.com/playlist?list=${item.value}"
                                        YouTubeRuleKind.CHANNEL -> if (item.value.startsWith("@") || item.value.startsWith("channel/") || item.value.startsWith("c/") || item.value.startsWith("user/")) {
                                            "https://www.youtube.com/${item.value}"
                                        } else {
                                            "https://www.youtube.com/results?search_query=${android.net.Uri.encode(item.value)}"
                                        }
                                    }
                                    runCatching {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, url.toUri()).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                                    }
                                }
                            ) { Text(stringResource(R.string.action_open)) }
                            TextButton(enabled = !editsLocked, onClick = { store.deleteYouTubeItemAsync(item.id) }) {
                                Text(stringResource(R.string.delete), color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
            item {
                val now = java.time.LocalDateTime.now()
                val parent = snap.parentConfig.toKidsPolicyConfig()
                val locked = snap.isStrictActive() || parent.kidsModeActive ||
                    parent.schoolSchedule?.active(now) == true || parent.bedtimeSchedule?.active(now) == true ||
                    snap.modes.any { it.strictMode && it.isScheduledActive(now) }
                BotanicalCard(containerColor = extras.skyTint) {
                    Text(stringResource(R.string.block_shortcuts_title), style = MaterialTheme.typography.titleMedium, color = extras.skyInk)
                    Text(stringResource(R.string.study_catalog_hint), style = MaterialTheme.typography.bodySmall, color = extras.skyInk)
                    CURATED_STUDY_SHORTCUTS.forEach { sc ->
                        val candidate = parseYouTubeTarget(sc.officialUrl, sc.title)
                        val approved = candidate != null && snap.youtubeItems.any { it.kind == candidate.kind && it.value == candidate.value }
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(sc.title, style = MaterialTheme.typography.bodyMedium)
                                Text(sc.channelOrTopic, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            OutlinedButton(
                                shape = RoundedCornerShape(20.dp),
                                enabled = approved || (!locked && candidate != null),
                                onClick = {
                                    if (approved) runCatching {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, sc.officialUrl.toUri()).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                                    } else if (!locked && candidate != null) store.addYouTubeItemAsync(candidate)
                                }
                            ) { Text(stringResource(if (approved) R.string.action_open else R.string.study_approve)) }
                        }
                    }
                }
            }
        } else if (subTab == 3) {
            item {
                ParentAreaContent(
                    store = store,
                    snap = snap,
                    apps = apps,
                    permitted = permitted,
                    usageAllowed = usageAllowed,
                    parentAuth = parentAuth,
                    onNotice = onNotice
                )
            }
        } else {
            // Signature Grouped Protection Overview Card
            item {
                SanctuaryDividerListCard {
                    SanctuarySettingsRow(
                        title = stringResource(R.string.shield_row_blocked_apps),
                        valueOrSubtitle = pluralStringResource(R.plurals.shield_apps_count_fmt, blockedCount, blockedCount),
                        leadingIcon = Icons.Default.Apps,
                        showDividerAfter = true,
                        onClick = { appFilter = 1 }
                    )
                    SanctuarySettingsRow(
                        title = stringResource(R.string.shield_row_daily_limits),
                        valueOrSubtitle = pluralStringResource(R.plurals.shield_limits_count_fmt, limitsCount, limitsCount),
                        leadingIcon = Icons.Default.HourglassTop,
                        showDividerAfter = true,
                        onClick = { appFilter = 2 }
                    )
                    SanctuarySettingsRow(
                        title = stringResource(R.string.shield_row_shorts_reels),
                        valueOrSubtitle = stringResource(if (snap.legacyShortsEnabled) R.string.shield_shorts_on else R.string.shield_shorts_off),
                        leadingIcon = Icons.Default.PlayCircle,
                        showDividerAfter = true,
                        onClick = { subTab = 1 }
                    )
                    SanctuarySettingsRow(
                        title = stringResource(R.string.shield_row_schedule),
                        valueOrSubtitle = pluralStringResource(R.plurals.shield_schedule_count_fmt, snap.plans.size, snap.plans.size),
                        leadingIcon = Icons.Default.Schedule,
                        showDividerAfter = false,
                        onClick = { showSchedulesDialog = true }
                    )
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.shield_choose_block),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        FilterChip(
                            selected = !allowlistMode,
                            onClick = { store.setPrefBooleanAsync("allowlist_mode", false) },
                            label = { Text(stringResource(R.string.block_mode_blocklist)) }
                        )
                        FilterChip(
                            selected = allowlistMode,
                            onClick = { store.setPrefBooleanAsync("allowlist_mode", true) },
                            label = { Text(stringResource(R.string.block_mode_allowlist)) }
                        )
                    }
                    OutlinedTextField(
                        value = search,
                        onValueChange = { search = it },
                        label = { Text(stringResource(R.string.block_search_hint)) },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        FilterChip(
                            selected = appFilter == 0,
                            onClick = { appFilter = 0 },
                            label = { Text("${stringResource(R.string.filter_all)} (${apps.size})") }
                        )
                        FilterChip(
                            selected = appFilter == 1,
                            onClick = { appFilter = 1 },
                            label = { Text("${stringResource(R.string.filter_selected)} ($blockedCount)") }
                        )
                        FilterChip(
                            selected = appFilter == 2,
                            onClick = { appFilter = 2 },
                            label = { Text(stringResource(R.string.filter_limits)) }
                        )
                    }
                }
            }

            if (apps.isEmpty()) {
                item {
                    BotanicalCard {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.5.dp)
                            Text(stringResource(R.string.block_apps_loading))
                        }
                    }
                }
            } else if (filteredApps.isEmpty()) {
                item {
                    BotanicalCard {
                        Text(stringResource(R.string.block_apps_empty), style = MaterialTheme.typography.bodyMedium)
                    }
                }
            } else {
                items(filteredApps, key = { it.pkg }) { app ->
                    val rule = ruleMap[app.pkg]
                    val usage = usageMap[app.pkg]
                    AppRuleRowCard(
                        app = app,
                        rule = rule,
                        allowlistMode = allowlistMode,
                        todayUsageMin = if (usageAllowed) ((usage?.ms ?: 0L) / MINUTE_MS).toInt() else null,
                        todayLaunches = if (usageAllowed) (usage?.launches ?: 0) else 0,
                        onUpdateRule = { limit, blocked, pause ->
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            store.rule(app.pkg, limit, blocked, pause)
                        }
                    )
                }
            }
        }
        item { Spacer(Modifier.height(12.dp)) }
    }

    if (showDisclosure) {
        AlertDialog(
            onDismissRequest = { showDisclosure = false },
            title = { Text(stringResource(R.string.disclosure_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.disclosure_body))
                    if (health.likelySideloadRestricted) {
                        Text(
                            text = stringResource(R.string.disclosure_restricted_note),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDisclosure = false
                        context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                    }
                ) {
                    Text(stringResource(R.string.disclosure_agree))
                }
            },
            dismissButton = {
                Row {
                    if (health.likelySideloadRestricted) {
                        TextButton(
                            onClick = {
                                context.startActivity(
                                    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                        data = "package:${context.packageName}".toUri()
                                    }
                                )
                            }
                        ) {
                            Text(stringResource(R.string.disclosure_open_app_info))
                        }
                    }
                    TextButton(onClick = { showDisclosure = false }) {
                        Text(stringResource(R.string.disclosure_cancel))
                    }
                }
            }
        )
    }

    if (showManageShield) {
        val strictOrKids = snap.parentConfig.kidsModeActive || snap.isStrictActive()
        AlertDialog(
            onDismissRequest = { showManageShield = false },
            title = { Text(stringResource(R.string.shield_manage_title)) },
            text = {
                Text(stringResource(R.string.shield_manage_desc))
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showManageShield = false
                        context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                    }
                ) {
                    Text(stringResource(R.string.shield_open_a11y_settings))
                }
            },
            dismissButton = {
                Row {
                    if (!strictOrKids) {
                        TextButton(
                            onClick = {
                                showManageShield = false
                                AppRuntimeState.isShieldTemporarilyPaused = true
                                shieldPauseTrigger++
                                store.refreshSnapshotAsync()
                            }
                        ) {
                            Text(stringResource(R.string.shield_pause_temp_btn))
                        }
                    }
                    TextButton(onClick = { showManageShield = false }) {
                        Text(stringResource(R.string.cancel))
                    }
                }
            }
        )
    }

    if (showSchedulesDialog) {
        AlertDialog(
            onDismissRequest = { showSchedulesDialog = false },
            title = { Text(stringResource(R.string.shield_schedule_sheet_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (snap.plans.isEmpty()) {
                        Text(
                            text = stringResource(R.string.shield_schedule_empty),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        snap.plans.forEach { pl ->
                            val dayNames = DayOfWeek.entries
                                .filterIndexed { i, _ -> (pl.days and (1 shl i)) != 0 }
                                .joinToString(", ") { it.getDisplayName(TextStyle.SHORT, Locale.getDefault()) }
                            val startText = "%02d:%02d".format(pl.start / 60, pl.start % 60)
                            val endText = "%02d:%02d".format(pl.end / 60, pl.end % 60)
                            Text(
                                text = "$startText – $endText · $dayNames",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showSchedulesDialog = false
                        onOpenPlan()
                    }
                ) {
                    Text(stringResource(R.string.shield_schedule_open_plan))
                }
            },
            dismissButton = {
                TextButton(onClick = { showSchedulesDialog = false }) {
                    Text(stringResource(R.string.ok))
                }
            }
        )
    }
}

@Composable
private fun AppRuleRowCard(
    app: InstalledAppInfo,
    rule: Rule?,
    allowlistMode: Boolean,
    todayUsageMin: Int?,
    todayLaunches: Int,
    onUpdateRule: (limit: Int, blocked: Boolean, pause: Boolean) -> Unit
) {
    val context = LocalContext.current
    var expanded by remember(app.pkg) { mutableStateOf(false) }
    val iconBitmap by produceState<Bitmap?>(initialValue = null, key1 = app.pkg) {
        value = withContext(Dispatchers.IO) { AppIconCache.getBitmap(context, app.pkg) }
    }
    val dailyLimit = rule?.limit ?: 0
    val blocked = rule?.blocked == true
    val pause = rule?.pause == true

    val offText = stringResource(R.string.limit_off)
    val limitLabel = if (dailyLimit == 0) offText else stringResource(R.string.focus_min_short_fmt, dailyLimit)
    val limitOptions = listOf(
        offText to 0,
        stringResource(R.string.focus_min_short_fmt, 15) to 15,
        stringResource(R.string.focus_min_short_fmt, 30) to 30,
        stringResource(R.string.focus_min_short_fmt, 60) to 60,
        stringResource(R.string.focus_min_short_fmt, 120) to 120
    )

    val subtitle = when {
        todayUsageMin != null && todayLaunches > 0 ->
            pluralStringResource(R.plurals.block_today_opens_fmt, todayLaunches, todayUsageMin, todayLaunches)
        todayUsageMin != null ->
            stringResource(R.string.block_today_fmt, todayUsageMin)
        allowlistMode -> stringResource(R.string.block_allow_toggle)
        else -> null
    }

    BotanicalCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (iconBitmap != null) {
                Image(
                    bitmap = iconBitmap!!.asImageBitmap(),
                    contentDescription = null,
                    modifier = Modifier.size(36.dp).clip(RoundedCornerShape(10.dp))
                )
            } else {
                Surface(
                    modifier = Modifier.size(36.dp),
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.Shield, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                }
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                AccessibleSwitchRow(
                    label = app.label,
                    subtitle = subtitle,
                    checked = blocked,
                    onCheckedChange = { enabled ->
                        onUpdateRule(dailyLimit, enabled, pause)
                    }
                )
            }
            IconButton(
                onClick = { expanded = !expanded },
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = stringResource(R.string.block_daily_limit)
                )
            }
        }
        AnimatedVisibility(visible = expanded || blocked || dailyLimit > 0 || pause) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ChoiceDropdownRow(
                    label = stringResource(R.string.block_daily_limit),
                    value = limitLabel,
                    options = limitOptions.map { it.first },
                    onSelect = { selected ->
                        val mins = limitOptions.firstOrNull { it.first == selected }?.second ?: 0
                        onUpdateRule(mins, blocked, pause)
                    }
                )
                AccessibleSwitchRow(
                    label = stringResource(R.string.block_pause_toggle),
                    subtitle = stringResource(R.string.block_pause_sub),
                    checked = pause,
                    onCheckedChange = { enabled ->
                        onUpdateRule(dailyLimit, blocked, enabled)
                    }
                )
            }
        }
    }
}
