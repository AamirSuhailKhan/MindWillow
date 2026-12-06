package com.stillfocus.app.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.BatterySaver
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Subscriptions
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
import androidx.core.net.toUri
import com.stillfocus.app.BackupImportMode
import com.stillfocus.app.BackupPreview
import com.stillfocus.app.BuildConfig
import com.stillfocus.app.DeleteAccountResult
import com.stillfocus.app.DndHelper
import com.stillfocus.app.LocaleHelper
import com.stillfocus.app.Monetization
import com.stillfocus.app.ParentAuthController
import com.stillfocus.app.R
import com.stillfocus.app.RecoveryCodeResult
import com.stillfocus.app.Store
import com.stillfocus.app.StoreSnapshot
import com.stillfocus.app.ui.components.AccessibleSwitchRow
import com.stillfocus.app.ui.components.BotanicalCard
import com.stillfocus.app.ui.components.ChoiceDropdownRow
import com.stillfocus.app.ui.components.FocusUpLogoMark
import com.stillfocus.app.ui.components.SanctuaryDividerListCard
import com.stillfocus.app.ui.components.SanctuaryPrimaryButton
import com.stillfocus.app.ui.components.SanctuarySettingsRow
import com.stillfocus.app.ui.components.localizedCompactMinutes
import com.stillfocus.app.ui.theme.LocalFocusExtras
import com.stillfocus.core.AppearanceMode
import com.stillfocus.core.BlockingDiagnosticLog
import com.stillfocus.core.ParentSensitiveAction
import com.stillfocus.core.UserAgeContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MoreScreen(
    store: Store,
    snap: StoreSnapshot,
    money: Monetization,
    parentAuth: ParentAuthController,
    appearanceMode: AppearanceMode,
    reduceMotion: Boolean,
    goalMinutes: Int,
    onAppearanceChange: (AppearanceMode) -> Unit,
    onReduceMotionChange: (Boolean) -> Unit,
    onGoalChange: (Int) -> Unit,
    onLanguageChange: (String) -> Unit,
    onOpenParentArea: () -> Unit,
    onNotice: (String) -> Unit,
    onRestartActivity: () -> Unit,
    backLabel: String? = null,
    onBackToInsights: (() -> Unit)? = null,
    onReplayOnboarding: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val extras = LocalFocusExtras.current
    val cs = MaterialTheme.colorScheme

    val dndAuto = snap.autoDndEnabled
    val floatingPill = snap.floatingTimerEnabled
    val kidsPolicyNow = remember(snap.revision, snap.parentConfig) { snap.parentConfig.toKidsPolicyConfig() }
    val nowLocalMore = LocalDateTime.now()
    val policySettingsLocked = snap.isStrictActive() ||
        kidsPolicyNow.kidsModeActive ||
        kidsPolicyNow.schoolSchedule?.active(nowLocalMore) == true ||
        kidsPolicyNow.bedtimeSchedule?.active(nowLocalMore) == true
    var showRecovery by remember { mutableStateOf(false) }
    var showFaq by remember { mutableStateOf(false) }
    var showDevInfo by remember { mutableStateOf(false) }
    var showDiagExport by remember { mutableStateOf(false) }
    var importCode by remember { mutableStateOf("") }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showDeletePinPrompt by remember { mutableStateOf(false) }
    var pendingBackupJson by remember { mutableStateOf<String?>(null) }
    var pendingBackupPreview by remember { mutableStateOf<BackupPreview?>(null) }
    var restoreMode by remember { mutableStateOf(BackupImportMode.MERGE) }
    var applyParentConfig by remember { mutableStateOf(false) }
    var showRestorePinPrompt by remember { mutableStateOf(false) }

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) {
            scope.launch {
                val ok = withContext(Dispatchers.IO) {
                    runCatching {
                        val json = store.exportLocalBackupJson()
                        context.contentResolver.openOutputStream(uri)?.use { it.write(json.toByteArray(Charsets.UTF_8)) }
                        true
                    }.getOrDefault(false)
                }
                onNotice(context.getString(if (ok) R.string.backup_export_ok else R.string.backup_export_fail))
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                val loaded = withContext(Dispatchers.IO) {
                    runCatching {
                        val maxChars = com.stillfocus.core.LocalBackupCodec.MAX_BACKUP_CHARS
                        val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { reader ->
                            val sb = StringBuilder()
                            val buf = CharArray(8192)
                            while (sb.length <= maxChars) {
                                val read = reader.read(buf)
                                if (read < 0) break
                                val take = minOf(read, maxChars + 1 - sb.length)
                                sb.append(buf, 0, take)
                            }
                            if (sb.length > maxChars) return@runCatching null
                            sb.toString()
                        }.orEmpty()
                        val preview = store.previewLocalBackupJson(text)
                        if (preview != null) text to preview else null
                    }.getOrNull()
                }
                if (loaded == null) {
                    onNotice(context.getString(R.string.backup_import_fail))
                } else {
                    pendingBackupJson = loaded.first
                    pendingBackupPreview = loaded.second
                    restoreMode = BackupImportMode.MERGE
                    applyParentConfig = false
                }
            }
        }
    }

    val currentLang = store.prefs.getString("lang", LocaleHelper.LANG_SYSTEM) ?: LocaleHelper.LANG_SYSTEM
    val langOptions = listOf(
        LocaleHelper.LANG_SYSTEM to stringResource(R.string.lang_system),
        LocaleHelper.LANG_EN to stringResource(R.string.lang_en),
        LocaleHelper.LANG_HI to stringResource(R.string.lang_hi)
    )
    val currentLangLabel = langOptions.firstOrNull { it.first == currentLang }?.second ?: langOptions[0].second
    val copiedMessage = stringResource(R.string.access_copied)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    FocusUpLogoMark(size = 24.dp)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.space_more), style = MaterialTheme.typography.labelMedium, color = cs.primary)
                }
                if (onBackToInsights != null) {
                    TextButton(onClick = onBackToInsights) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(backLabel ?: stringResource(R.string.insights_back_overview))
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
            Text(stringResource(R.string.more_headline), style = MaterialTheme.typography.headlineLarge, color = cs.onBackground)
        }

        if (!snap.vaultHealthy) {
            item {
                BotanicalCard(containerColor = cs.errorContainer) {
                    Text(
                        text = stringResource(R.string.more_vault_warning_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = cs.onErrorContainer
                    )
                    Text(
                        text = stringResource(R.string.more_vault_warning_body),
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onErrorContainer
                    )
                }
            }
        }

        item {
            val isAdultContext = snap.parentConfig.ageContext == UserAgeContext.ADULT_18_PLUS && !snap.parentConfig.kidsModeActive
            if (!isAdultContext) {
                BotanicalCard(containerColor = extras.skyTint) {
                    Text(stringResource(R.string.parent_age_title), style = MaterialTheme.typography.titleMedium, color = extras.skyInk)
                    Text(
                        text = stringResource(R.string.pref_age_adfree_summary),
                        style = MaterialTheme.typography.bodySmall,
                        color = extras.skyInk.copy(alpha = 0.85f)
                    )
                    SanctuaryPrimaryButton(
                        text = stringResource(R.string.parent_area_title),
                        reduceMotion = reduceMotion,
                        onClick = onOpenParentArea
                    )
                }
            } else if (!BuildConfig.ADS_ENABLED && BuildConfig.API_URL.isBlank() && !money.premium) {
                BotanicalCard(containerColor = extras.matchaSoft) {
                    Text(stringResource(R.string.app_name), style = MaterialTheme.typography.headlineSmall)
                    Text(
                        text = stringResource(R.string.plus_adfree_edition_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant
                    )
                }
            } else {
                val statusLine = when {
                    money.subscriptionStatus == "PENDING" -> stringResource(R.string.plus_pending)
                    money.premium && money.subscriptionStatus == "SUBSCRIPTION_STATE_IN_GRACE_PERIOD" ->
                        stringResource(R.string.plus_grace)
                    money.premium && money.subscriptionStatus == "SUBSCRIPTION_STATE_CANCELED" ->
                        stringResource(R.string.plus_cancelled)
                    money.premium -> stringResource(R.string.plus_active)
                    else -> stringResource(R.string.plus_offer_fmt, money.price)
                }
                val cardBg = if (money.premium) extras.matchaSoft else extras.honeyTint
                val cardInk = if (money.premium) cs.onSurface else extras.honeyInk

                BotanicalCard(containerColor = cardBg) {
                    Text(stringResource(R.string.plus_title), style = MaterialTheme.typography.headlineSmall, color = cardInk)
                    Text(
                        text = statusLine,
                        fontWeight = FontWeight.SemiBold,
                        color = if (money.premium) cs.primary else cardInk
                    )
                    Text(
                        text = stringResource(R.string.plus_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = cardInk.copy(alpha = 0.82f)
                    )
                    Text(
                        text = pluralStringResource(R.plurals.plus_credits_fmt, money.credits, money.credits),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = cardInk
                    )

                    SanctuaryPrimaryButton(
                        text = stringResource(R.string.plus_subscribe),
                        reduceMotion = reduceMotion,
                        onClick = { money.buy() }
                    )
                    OutlinedButton(
                        onClick = { money.restore(explicit = true) },
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 46.dp)
                    ) {
                        Text(stringResource(R.string.plus_restore))
                    }

                    if (BuildConfig.ADS_ENABLED) {
                        Button(
                            enabled = !money.busy && !money.premium,
                            onClick = { money.ad() },
                            shape = RoundedCornerShape(999.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = cs.surface,
                                contentColor = cs.onSurface
                            ),
                            modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 46.dp)
                        ) {
                            Text(
                                if (money.busy) stringResource(R.string.plus_preparing_ad)
                                else stringResource(R.string.plus_watch_ad)
                            )
                        }
                    } else {
                        Text(
                            text = stringResource(R.string.plus_adfree_edition_note),
                            style = MaterialTheme.typography.bodySmall,
                            color = cardInk.copy(alpha = 0.8f)
                        )
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        TextButton(onClick = { money.refresh() }) {
                            Text(stringResource(R.string.plus_refresh), color = cardInk)
                        }
                        if (BuildConfig.ADS_ENABLED) {
                            TextButton(onClick = { money.privacy() }) {
                                Text(stringResource(R.string.plus_privacy_ads), color = cardInk)
                            }
                        }
                        TextButton(onClick = { showRecovery = true }) {
                            Text(stringResource(R.string.plus_access_code), color = cardInk)
                        }
                    }

                    if (money.message.isNotBlank()) {
                        Text(
                            text = money.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.primary
                        )
                    }
                    if (BuildConfig.DEBUG) {
                        Text(
                            text = stringResource(R.string.more_debug_test_note),
                            style = MaterialTheme.typography.bodySmall,
                            color = cardInk.copy(alpha = 0.72f)
                        )
                    }
                }
            }
        }

        item {
            SanctuaryDividerListCard {
                Column(Modifier.padding(horizontal = 16.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = stringResource(R.string.pref_appearance_mode),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf(
                            AppearanceMode.SYSTEM to R.string.appearance_system,
                            AppearanceMode.LIGHT to R.string.appearance_light,
                            AppearanceMode.DARK to R.string.appearance_dark
                        ).forEach { (mode, labelRes) ->
                            FilterChip(
                                selected = appearanceMode == mode,
                                onClick = { onAppearanceChange(mode) },
                                label = { Text(stringResource(labelRes)) }
                            )
                        }
                    }
                    HorizontalDivider(color = extras.hairlineBorder.copy(alpha = 0.65f))
                    AccessibleSwitchRow(
                        label = stringResource(R.string.pref_reduce_motion),
                        checked = reduceMotion,
                        onCheckedChange = onReduceMotionChange
                    )
                    HorizontalDivider(color = extras.hairlineBorder.copy(alpha = 0.65f))
                    AccessibleSwitchRow(
                        label = stringResource(R.string.pref_easy_view),
                        subtitle = stringResource(R.string.pref_easy_view_desc),
                        checked = snap.easyViewEnabled
                    ) { enabled ->
                        store.setPrefBooleanAsync("easy_mode", enabled)
                    }
                    HorizontalDivider(color = extras.hairlineBorder.copy(alpha = 0.65f))
                    AccessibleSwitchRow(
                        label = stringResource(R.string.pref_floating_timer),
                        subtitle = stringResource(R.string.pref_floating_timer_desc),
                        checked = floatingPill
                    ) { enabled ->
                        store.setPrefBooleanAsync("floating_timer", enabled)
                    }
                    if (floatingPill) {
                        TextButton(
                            onClick = {
                                store.prefs.edit {
                                    remove("floating_x")
                                    remove("floating_y")
                                }
                                onNotice(context.getString(R.string.more_floating_reset_notice))
                            }
                        ) {
                            Text(stringResource(R.string.more_floating_reset_pos))
                        }
                    }
                    HorizontalDivider(color = extras.hairlineBorder.copy(alpha = 0.65f))
                    AccessibleSwitchRow(
                        label = stringResource(R.string.pref_dnd_auto),
                        subtitle = if (DndHelper.hasPolicyAccess(context)) {
                            stringResource(R.string.pref_dnd_granted_desc)
                        } else {
                            stringResource(R.string.pref_dnd_settings_desc)
                        },
                        checked = dndAuto
                    ) { enabled ->
                        if (enabled && !DndHelper.hasPolicyAccess(context)) {
                            DndHelper.openPolicySettings(context)
                            onNotice(context.getString(R.string.more_dnd_grant_notice))
                        } else {
                            store.setPrefBooleanAsync("dnd_auto", enabled)
                            if (!enabled) DndHelper.applyFocusDnd(context, store, false)
                        }
                    }
                    HorizontalDivider(color = extras.hairlineBorder.copy(alpha = 0.65f))
                    AccessibleSwitchRow(
                        label = stringResource(R.string.more_bedtime_cue),
                        subtitle = stringResource(R.string.more_bedtime_cue_sub),
                        checked = snap.gentleBedtimeReminder
                    ) { enabled ->
                        store.setGentleBedtimeReminderAsync(enabled)
                    }
                    HorizontalDivider(color = extras.hairlineBorder.copy(alpha = 0.65f))
                    var overlayMsgDraft by remember(snap.customOverlayMessage) { mutableStateOf(snap.customOverlayMessage) }
                    Column(Modifier.padding(vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = overlayMsgDraft,
                            onValueChange = { if (it.length <= 120) overlayMsgDraft = it },
                            label = { Text(stringResource(R.string.more_overlay_msg_title)) },
                            placeholder = { Text(stringResource(R.string.more_overlay_msg_hint)) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedButton(
                            onClick = {
                                store.setCustomOverlayMessageAsync(overlayMsgDraft)
                                onNotice(context.getString(R.string.study_note_saved))
                            },
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 46.dp)
                        ) {
                            Text(stringResource(R.string.more_overlay_msg_save))
                        }
                    }
                    HorizontalDivider(color = extras.hairlineBorder.copy(alpha = 0.65f))
                    ChoiceDropdownRow(
                        label = stringResource(R.string.pref_language),
                        value = currentLangLabel,
                        options = langOptions.map { it.second },
                        onSelect = { chosen ->
                            val code = langOptions.firstOrNull { it.second == chosen }?.first ?: LocaleHelper.LANG_SYSTEM
                            onLanguageChange(code)
                        }
                    )
                    HorizontalDivider(color = extras.hairlineBorder.copy(alpha = 0.65f))
                    val goalLabels = listOf(
                        30 to localizedCompactMinutes(30),
                        60 to localizedCompactMinutes(60),
                        120 to localizedCompactMinutes(120),
                        180 to localizedCompactMinutes(180),
                        240 to localizedCompactMinutes(240)
                    )
                    ChoiceDropdownRow(
                        label = stringResource(R.string.pref_daily_goal),
                        value = localizedCompactMinutes(goalMinutes),
                        options = goalLabels.map { it.second },
                        onSelect = { chosen ->
                            val mins = goalLabels.firstOrNull { it.second == chosen }?.first ?: 120
                            onGoalChange(mins)
                        }
                    )
                }
            }
        }

        item {
            val isAdultContext = snap.parentConfig.ageContext == UserAgeContext.ADULT_18_PLUS && !snap.parentConfig.kidsModeActive
            SanctuaryDividerListCard {
                SanctuarySettingsRow(
                    title = stringResource(R.string.pref_backup_export),
                    leadingIcon = Icons.Default.CloudDownload,
                    showDividerAfter = true,
                    onClick = { exportLauncher.launch("mindwillow-backup.json") }
                )
                SanctuarySettingsRow(
                    title = stringResource(R.string.pref_backup_import),
                    leadingIcon = Icons.Default.UploadFile,
                    showDividerAfter = true,
                    onClick = {
                        if (policySettingsLocked) {
                            onNotice(context.getString(R.string.more_policy_locked_notice))
                        } else {
                            importLauncher.launch(arrayOf("application/json", "text/*"))
                        }
                    }
                )
                if (isAdultContext) {
                    SanctuarySettingsRow(
                        title = stringResource(R.string.parent_area_title),
                        leadingIcon = Icons.Default.Shield,
                        showDividerAfter = true,
                        onClick = onOpenParentArea
                    )
                }
                SanctuarySettingsRow(
                    title = stringResource(R.string.more_replay_onboarding),
                    leadingIcon = Icons.Default.Replay,
                    showDividerAfter = true,
                    onClick = onReplayOnboarding
                )
                val showPlaySubs = snap.parentConfig.ageContext == UserAgeContext.ADULT_18_PLUS &&
                    (BuildConfig.ADS_ENABLED || BuildConfig.API_URL.isNotBlank() || money.premium)

                SanctuarySettingsRow(
                    title = stringResource(R.string.pref_battery_help),
                    leadingIcon = Icons.Default.BatterySaver,
                    showDividerAfter = showPlaySubs,
                    onClick = {
                        val batteryIntent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
                        val fallback = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                            data = "package:${context.packageName}".toUri()
                        }
                        runCatching { context.startActivity(batteryIntent) }
                            .onFailure { runCatching { context.startActivity(fallback) } }
                    }
                )
                if (showPlaySubs) {
                    SanctuarySettingsRow(
                        title = stringResource(R.string.pref_manage_subs),
                        leadingIcon = Icons.Default.Subscriptions,
                        showDividerAfter = false,
                        onClick = {
                            context.startActivity(
                                Intent(Intent.ACTION_VIEW, "https://play.google.com/store/account/subscriptions".toUri())
                            )
                        }
                    )
                }
            }
        }

        item {
            BotanicalCard {
                Text(stringResource(R.string.more_about_title), style = MaterialTheme.typography.titleMedium)
                Text(
                    text = stringResource(R.string.more_version_fmt, BuildConfig.VERSION_NAME),
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant
                )
                if (BuildConfig.DEBUG) {
                    SanctuarySettingsRow(
                        title = stringResource(R.string.more_dev_info_title),
                        leadingIcon = Icons.Default.Shield,
                        showDividerAfter = showDevInfo,
                        onClick = { showDevInfo = !showDevInfo },
                        trailing = {
                            Icon(
                                imageVector = if (showDevInfo) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                contentDescription = null
                            )
                        }
                    )
                    AnimatedVisibility(visible = showDevInfo) {
                        SelectionContainer {
                            Column(
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.more_build_info_title),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = cs.primary
                                )
                                Text(
                                    text = stringResource(
                                        R.string.more_build_info_desc_fmt,
                                        BuildConfig.APPLICATION_ID,
                                        BuildConfig.VERSION_NAME,
                                        BuildConfig.VERSION_CODE,
                                        BuildConfig.BUILD_COMMIT,
                                        BuildConfig.BUILD_TIME_UTC
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = cs.onSurfaceVariant
                                )
                                Text(
                                    text = stringResource(
                                        R.string.more_build_diag_events_fmt,
                                        BlockingDiagnosticLog.snapshot().size
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = cs.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
                SanctuarySettingsRow(
                    title = stringResource(R.string.more_help_faq_title),
                    leadingIcon = Icons.AutoMirrored.Filled.HelpOutline,
                    showDividerAfter = true,
                    onClick = { showFaq = !showFaq },
                    trailing = {
                        Icon(
                            imageVector = if (showFaq) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = null
                        )
                    }
                )
                AnimatedVisibility(visible = showFaq) {
                    Text(
                        text = stringResource(R.string.more_help_faq_body),
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant
                    )
                }
                SanctuarySettingsRow(
                    title = stringResource(R.string.more_diag_export_title),
                    valueOrSubtitle = stringResource(R.string.more_diag_export_sub),
                    leadingIcon = Icons.Default.Shield,
                    showDividerAfter = false,
                    onClick = { showDiagExport = true }
                )
            }
        }

        item {
            val offlinePrivacyOnly = !BuildConfig.ADS_ENABLED && BuildConfig.API_URL.isBlank()
            BotanicalCard(containerColor = cs.surfaceVariant) {
                Text(
                    text = stringResource(if (offlinePrivacyOnly) R.string.pref_privacy_note_offline else R.string.pref_privacy_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant
                )
                OutlinedButton(
                    enabled = !policySettingsLocked || snap.parentPinSet,
                    onClick = {
                        if (policySettingsLocked && !snap.parentPinSet) {
                            onNotice(context.getString(R.string.more_policy_locked_notice))
                        } else {
                            showDeleteConfirm = true
                        }
                    },
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 46.dp)
                ) {
                    Text(
                        text = stringResource(R.string.pref_delete_all),
                        color = cs.error
                    )
                }
            }
        }
        if (money.hasPendingRemoteDelete) {
            item {
                BotanicalCard(containerColor = extras.honeyTint) {
                    Text(
                        text = stringResource(R.string.account_delete_pending_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = extras.honeyInk
                    )
                    Text(
                        text = stringResource(R.string.account_delete_pending_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = extras.honeyInk.copy(alpha = 0.85f)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { scope.launch { money.retryPendingRemoteDelete(silent = false) } },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(stringResource(R.string.account_delete_pending_retry))
                        }
                        TextButton(onClick = { money.dismissPendingRemoteDelete() }) {
                            Text(stringResource(R.string.account_delete_pending_dismiss))
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(12.dp)) }
    }

    val invalidCodeMsg = stringResource(R.string.notice_invalid_code)
    val vaultSaveFailMsg = stringResource(R.string.recovery_vault_save_failed)
    val localDeletedPendingMsg = stringResource(R.string.account_delete_local_done_remote_pending)

    fun executeRestore(json: String, mode: BackupImportMode, withParent: Boolean) {
        scope.launch {
            val ok = withContext(Dispatchers.IO) {
                store.importLocalBackupJson(json, mode, applyParentConfig = withParent)
            }
            pendingBackupJson = null
            pendingBackupPreview = null
            onNotice(context.getString(if (ok) R.string.backup_import_ok else R.string.backup_import_fail))
        }
    }

    val currentPreview = pendingBackupPreview
    val currentBackupJson = pendingBackupJson
    if (currentPreview != null && currentBackupJson != null) {
        val exportedStr = remember(currentPreview.exportedAt) {
            if (currentPreview.exportedAt <= 0L) ""
            else DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm", Locale.getDefault())
                .format(Instant.ofEpochMilli(currentPreview.exportedAt).atZone(ZoneId.systemDefault()))
        }
        AlertDialog(
            onDismissRequest = {
                pendingBackupPreview = null
                pendingBackupJson = null
            },
            title = { Text(stringResource(R.string.backup_preview_title)) },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 380.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (exportedStr.isNotEmpty()) {
                        Text(exportedStr, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    }
                    Text(
                        text = stringResource(
                            R.string.backup_preview_summary_fmt,
                            currentPreview.schema,
                            currentPreview.subjectsCount,
                            currentPreview.tasksCount,
                            currentPreview.chaptersCount,
                            currentPreview.examsCount,
                            currentPreview.plansCount,
                            currentPreview.customModesCount,
                            currentPreview.rulesCount,
                            currentPreview.historyCount
                        ),
                        style = MaterialTheme.typography.bodySmall
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(
                            selected = restoreMode == BackupImportMode.MERGE,
                            onClick = { restoreMode = BackupImportMode.MERGE },
                            label = { Text(stringResource(R.string.backup_mode_merge)) }
                        )
                        FilterChip(
                            selected = restoreMode == BackupImportMode.REPLACE,
                            onClick = { restoreMode = BackupImportMode.REPLACE },
                            label = { Text(stringResource(R.string.backup_mode_replace)) }
                        )
                    }
                    if (currentPreview.includesParentConfig) {
                        AccessibleSwitchRow(
                            label = stringResource(R.string.backup_apply_parent),
                            checked = applyParentConfig
                        ) { applyParentConfig = it }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if ((applyParentConfig || restoreMode == BackupImportMode.REPLACE) && snap.parentPinSet) {
                            showRestorePinPrompt = true
                        } else {
                            executeRestore(currentBackupJson, restoreMode, applyParentConfig)
                        }
                    }
                ) { Text(stringResource(R.string.backup_restore_confirm)) }
            },
            dismissButton = {
                TextButton(onClick = {
                    pendingBackupPreview = null
                    pendingBackupJson = null
                }) { Text(stringResource(R.string.cancel)) }
            }
        )
    }

    if (showRestorePinPrompt && currentBackupJson != null) {
        ParentPinDialog(
            store = store,
            biometricAllowed = snap.parentConfig.biometricEnabled,
            onDismiss = { showRestorePinPrompt = false },
            onAuthenticated = {
                showRestorePinPrompt = false
                executeRestore(currentBackupJson, restoreMode, applyParentConfig)
            }
        )
    }

    if (showRecovery) {
        AlertDialog(
            onDismissRequest = { showRecovery = false },
            title = { Text(stringResource(R.string.access_dialog_title)) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(stringResource(R.string.access_dialog_desc), style = MaterialTheme.typography.bodySmall)
                    SelectionContainer {
                        Text(money.recoveryCode(), fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodySmall)
                    }
                    OutlinedButton(
                        onClick = {
                            copySensitiveClip(context, "MindWillow Access Code", money.recoveryCode())
                            onNotice(copiedMessage)
                        }
                    ) {
                        Text(stringResource(R.string.access_copy))
                    }
                    OutlinedTextField(
                        value = importCode,
                        onValueChange = { importCode = it },
                        label = { Text(stringResource(R.string.access_input_hint)) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = importCode.trim().replace("-", "").replace(" ", "").length == 64,
                    onClick = {
                        val candidate = importCode
                        scope.launch {
                            when (money.setRecoveryCode(candidate)) {
                                RecoveryCodeResult.SUCCESS -> {
                                    showRecovery = false
                                    importCode = ""
                                    onRestartActivity()
                                }
                                RecoveryCodeResult.INVALID_FORMAT -> onNotice(invalidCodeMsg)
                                RecoveryCodeResult.VAULT_SAVE_FAILED -> onNotice(vaultSaveFailMsg)
                            }
                        }
                    }
                ) {
                    Text(stringResource(R.string.access_restore_btn))
                }
            },
            dismissButton = {
                TextButton(onClick = { showRecovery = false }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }

    fun executeFullDeletion() {
        scope.launch {
            val result = money.deleteAllData()
            parentAuth.lock()
            if (result == DeleteAccountResult.LOCAL_CLEARED_REMOTE_PENDING) {
                store.prefs.edit { putBoolean("pending_remote_delete_notice", true) }
            }
            onRestartActivity()
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text(stringResource(R.string.delete_dialog_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.delete_dialog_body))
                    if (snap.parentConfig.ageContext == UserAgeContext.ADULT_18_PLUS &&
                        (BuildConfig.ADS_ENABLED || BuildConfig.API_URL.isNotBlank() || money.premium)
                    ) {
                        TextButton(
                            onClick = {
                                runCatching {
                                    context.startActivity(
                                        Intent(
                                            Intent.ACTION_VIEW,
                                            "https://play.google.com/store/account/subscriptions".toUri()
                                        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    )
                                }
                            }
                        ) {
                            Text(stringResource(R.string.delete_manage_play_subs))
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        if (snap.parentPinSet && parentAuth.requiresFreshReauth(true, ParentSensitiveAction.DELETE_ALL_DATA)) {
                            showDeletePinPrompt = true
                        } else {
                            executeFullDeletion()
                        }
                    }
                ) {
                    Text(stringResource(R.string.delete_confirm), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }

    if (showDeletePinPrompt) {
        ParentPinDialog(
            store = store,
            biometricAllowed = snap.parentConfig.biometricEnabled,
            onDismiss = { showDeletePinPrompt = false },
            onAuthenticated = {
                showDeletePinPrompt = false
                executeFullDeletion()
            }
        )
    }

    if (showDiagExport) {
        val diagSummary = remember(snap.revision) {
            val flavor = if (BuildConfig.ADS_ENABLED) "monetized" else "adfree"
            val events = BlockingDiagnosticLog.snapshot().takeLast(12).joinToString("; ") { rec ->
                "${rec.decisionAction}:${rec.reasonCode}:${rec.overlayState}"
            }.ifBlank { "none" }
            buildString {
                appendLine("MindWillow Diagnostics (Sanitized)")
                appendLine("appId=${BuildConfig.APPLICATION_ID} version=${BuildConfig.VERSION_NAME}(${BuildConfig.VERSION_CODE}) flavor=$flavor sdk=${android.os.Build.VERSION.SDK_INT}")
                appendLine("a11yBound=${com.stillfocus.app.AppRuntimeState.isAccessibilityBound} interrupted=${com.stillfocus.app.AppRuntimeState.isAccessibilityInterrupted} paused=${com.stillfocus.app.AppRuntimeState.isShieldTemporarilyPaused}")
                appendLine("notifBound=${com.stillfocus.app.AppRuntimeState.isNotificationListenerBound} notifFilter=${snap.notifFilterEnabled} vaultHealthy=${snap.vaultHealthy}")
                appendLine("activeMode=${snap.activeMode?.modeId ?: "none"} rules=${snap.rules.size} modes=${snap.modes.size}")
                append("recentReasons=[$events]")
            }
        }
        AlertDialog(
            onDismissRequest = { showDiagExport = false },
            title = { Text(stringResource(R.string.more_diag_export_title)) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.more_diag_export_notice), style = MaterialTheme.typography.bodySmall)
                    SelectionContainer {
                        Text(diagSummary, style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        copySensitiveClip(context, "MindWillow Sanitized Diagnostics", diagSummary)
                        showDiagExport = false
                        onNotice(context.getString(R.string.more_diag_copied))
                    }
                ) { Text(stringResource(R.string.more_diag_copy_btn)) }
            },
            dismissButton = {
                TextButton(onClick = { showDiagExport = false }) { Text(stringResource(R.string.cancel)) }
            }
        )
    }
}
