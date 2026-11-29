package com.stillfocus.app.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
import androidx.core.net.toUri
import com.stillfocus.app.BuildConfig
import com.stillfocus.app.DndHelper
import com.stillfocus.app.LocaleHelper
import com.stillfocus.app.Monetization
import com.stillfocus.app.R
import com.stillfocus.app.Store
import com.stillfocus.app.StoreSnapshot
import com.stillfocus.app.ui.components.AccessibleSwitchRow
import com.stillfocus.app.ui.components.BotanicalCard
import com.stillfocus.app.ui.components.ChoiceDropdownRow
import com.stillfocus.core.UserAgeContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun MoreScreen(
    store: Store,
    snap: StoreSnapshot,
    money: Monetization,
    dark: Boolean,
    reduceMotion: Boolean,
    goalMinutes: Int,
    onDarkChange: (Boolean) -> Unit,
    onReduceMotionChange: (Boolean) -> Unit,
    onGoalChange: (Int) -> Unit,
    onLanguageChange: (String) -> Unit,
    onOpenParentArea: () -> Unit,
    onNotice: (String) -> Unit,
    onRestartActivity: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var adult by remember(snap.parentConfig.ageContext) {
        mutableStateOf(
            snap.parentConfig.ageContext == UserAgeContext.ADULT_18_PLUS &&
                store.prefs.getBoolean("adult", false)
        )
    }
    var dndAuto by remember { mutableStateOf(store.prefs.getBoolean("dnd_auto", false)) }
    var floatingPill by remember { mutableStateOf(store.prefs.getBoolean("floating_timer", false)) }
    var showRecovery by remember { mutableStateOf(false) }
    var importCode by remember { mutableStateOf("") }
    var showDeleteConfirm by remember { mutableStateOf(false) }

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
                onNotice(if (ok) "Backup exported locally" else "Backup export failed")
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                val ok = withContext(Dispatchers.IO) {
                    runCatching {
                        val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }.orEmpty()
                        store.importLocalBackupJson(text)
                    }.getOrDefault(false)
                }
                onNotice(if (ok) "Backup restored into local SQLite" else "Invalid backup file")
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
            Text(stringResource(R.string.space_more), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(4.dp))
            Text(stringResource(R.string.more_headline), style = MaterialTheme.typography.headlineLarge)
        }

        item {
            val isAdultContext = snap.parentConfig.ageContext == UserAgeContext.ADULT_18_PLUS && !snap.parentConfig.kidsModeActive
            if (!isAdultContext) {
                BotanicalCard(containerColor = MaterialTheme.colorScheme.secondaryContainer) {
                    Text(stringResource(R.string.parent_age_title), style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "Child and unknown-age profiles stay strictly ad-free with billing hidden. Essential focus, study planner, and child safety tools remain free offline.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Button(onClick = onOpenParentArea, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.parent_area_title))
                    }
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

                BotanicalCard {
                    Text(stringResource(R.string.plus_title), style = MaterialTheme.typography.headlineSmall)
                    Text(
                        text = statusLine,
                        fontWeight = FontWeight.SemiBold,
                        color = if (money.premium) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = stringResource(R.string.plus_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = pluralStringResource(R.plurals.plus_credits_fmt, money.credits, money.credits),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium
                    )

                    Button(onClick = { money.buy() }, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.plus_subscribe))
                    }
                    OutlinedButton(
                        onClick = { money.restore(explicit = true) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(stringResource(R.string.plus_restore))
                    }

                    AccessibleSwitchRow(
                        label = stringResource(R.string.plus_adult_toggle),
                        checked = adult
                    ) { checked ->
                        adult = checked
                        store.prefs.edit { putBoolean("adult", checked) }
                    }

                    Button(
                        enabled = adult && !money.busy && !money.premium,
                        onClick = { money.ad() },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            if (money.busy) stringResource(R.string.plus_preparing_ad)
                            else stringResource(R.string.plus_watch_ad)
                        )
                    }

                    TextButton(onClick = { money.refresh() }) {
                        Text(stringResource(R.string.plus_refresh))
                    }
                    TextButton(onClick = { money.privacy() }) {
                        Text(stringResource(R.string.plus_privacy_ads))
                    }
                    TextButton(onClick = { showRecovery = true }) {
                        Text(stringResource(R.string.plus_access_code))
                    }

                    if (money.message.isNotBlank()) {
                        Text(
                            text = money.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    if (BuildConfig.DEBUG) {
                        Text(
                            text = "Debug build: official test ads only. Local test credits are not production entitlements.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        item {
            BotanicalCard {
                AccessibleSwitchRow(
                    label = stringResource(R.string.pref_dark_theme),
                    checked = dark,
                    onCheckedChange = onDarkChange
                )
                AccessibleSwitchRow(
                    label = stringResource(R.string.pref_reduce_motion),
                    checked = reduceMotion,
                    onCheckedChange = onReduceMotionChange
                )
                AccessibleSwitchRow(
                    label = stringResource(R.string.pref_floating_timer),
                    subtitle = "Displays active countdown chip when accessibility service is enabled",
                    checked = floatingPill
                ) { enabled ->
                    floatingPill = enabled
                    store.prefs.edit { putBoolean("floating_timer", enabled) }
                    store.refreshSnapshotAsync()
                }
                AccessibleSwitchRow(
                    label = stringResource(R.string.pref_dnd_auto),
                    subtitle = if (DndHelper.hasPolicyAccess(context)) "DND policy access granted" else "Opens Android Do Not Disturb access settings",
                    checked = dndAuto
                ) { enabled ->
                    if (enabled && !DndHelper.hasPolicyAccess(context)) {
                        DndHelper.openPolicySettings(context)
                        onNotice("Grant Do Not Disturb access and toggle again")
                    } else {
                        dndAuto = enabled
                        store.prefs.edit { putBoolean("dnd_auto", enabled) }
                        if (!enabled) DndHelper.applyFocusDnd(context, store, false)
                    }
                }
                ChoiceDropdownRow(
                    label = stringResource(R.string.pref_language),
                    value = currentLangLabel,
                    options = langOptions.map { it.second },
                    onSelect = { chosen ->
                        val code = langOptions.firstOrNull { it.second == chosen }?.first ?: LocaleHelper.LANG_SYSTEM
                        onLanguageChange(code)
                    }
                )
                ChoiceDropdownRow(
                    label = stringResource(R.string.pref_daily_goal),
                    value = stringResource(R.string.focus_min_short_fmt, goalMinutes),
                    options = listOf(30, 60, 120, 180, 240).map {
                        stringResource(R.string.focus_min_short_fmt, it)
                    },
                    onSelect = { chosen ->
                        val mins = chosen.takeWhile { it.isDigit() }.toIntOrNull() ?: 120
                        onGoalChange(mins)
                    }
                )
                OutlinedButton(
                    onClick = { exportLauncher.launch("focusup-backup.json") },
                    modifier = Modifier.fillMaxWidth()
                ) { Text(stringResource(R.string.pref_backup_export)) }
                OutlinedButton(
                    onClick = { importLauncher.launch(arrayOf("application/json", "text/*")) },
                    modifier = Modifier.fillMaxWidth()
                ) { Text(stringResource(R.string.pref_backup_import)) }

                Text(
                    text = stringResource(R.string.pref_privacy_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                TextButton(onClick = onOpenParentArea) {
                    Text(stringResource(R.string.parent_area_title))
                }
                TextButton(
                    onClick = {
                        val batteryIntent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
                        val fallback = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                            data = "package:${context.packageName}".toUri()
                        }
                        runCatching { context.startActivity(batteryIntent) }
                            .onFailure { runCatching { context.startActivity(fallback) } }
                    }
                ) {
                    Text(stringResource(R.string.pref_battery_help))
                }
                TextButton(
                    onClick = {
                        context.startActivity(
                            Intent(Intent.ACTION_VIEW, "https://play.google.com/store/account/subscriptions".toUri())
                        )
                    }
                ) {
                    Text(stringResource(R.string.pref_manage_subs))
                }
                TextButton(onClick = { showDeleteConfirm = true }) {
                    Text(
                        text = stringResource(R.string.pref_delete_all),
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
        item { Spacer(Modifier.height(12.dp)) }
    }

    val invalidCodeMsg = stringResource(R.string.notice_invalid_code)
    val remoteDeleteFailMsg = stringResource(R.string.notice_remote_delete_failed)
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
                            val cm = context.getSystemService(ClipboardManager::class.java)
                            cm?.setPrimaryClip(ClipData.newPlainText("FocusUp Access Code", money.recoveryCode()))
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
                        if (money.setRecoveryCode(importCode)) {
                            showRecovery = false
                            importCode = ""
                            onRestartActivity()
                        } else {
                            onNotice(invalidCodeMsg)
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

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text(stringResource(R.string.delete_dialog_title)) },
            text = { Text(stringResource(R.string.delete_dialog_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        scope.launch {
                            if (money.deleteRemote()) {
                                withContext(Dispatchers.IO) { store.clear() }
                                onRestartActivity()
                            } else {
                                onNotice(remoteDeleteFailMsg)
                            }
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
}
