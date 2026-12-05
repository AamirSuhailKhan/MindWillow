package com.stillfocus.app.ui.screens

import android.os.SystemClock
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.LockClock
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.stillfocus.app.InstalledAppInfo
import com.stillfocus.app.R
import com.stillfocus.app.Store
import com.stillfocus.app.StoreSnapshot
import com.stillfocus.app.bootCount
import com.stillfocus.app.ui.components.AppIconBadge
import com.stillfocus.app.ui.components.BotanicalCard
import com.stillfocus.app.ui.components.localizedCompactMinutes
import com.stillfocus.app.ui.theme.LocalFocusExtras
import com.stillfocus.core.AppPickCategory

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GardenQuickBlockSection(
    store: Store,
    snap: StoreSnapshot,
    apps: List<InstalledAppInfo>,
    resumeTick: Int,
    onNotice: (String) -> Unit,
    protectionAvailable: Boolean = false,
    onOpenSchedules: (() -> Unit)? = null,
    onOpenLimits: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val haptics = LocalHapticFeedback.current
    val extras = LocalFocusExtras.current

    val activeTimed = snap.timedAppBlock
    var selectedPkgs by remember(activeTimed?.packages) {
        mutableStateOf(
            when {
                activeTimed != null && activeTimed.packages.isNotEmpty() -> activeTimed.packages
                snap.focusBlockSelection.isNotEmpty() -> snap.focusBlockSelection
                else -> emptySet()
            }
        )
    }
    // 0 = preset minutes, -1 = until stopped, -2 = custom minutes
    var durationMode by rememberSaveable { mutableIntStateOf(15) }
    var customMinText by rememberSaveable { mutableStateOf("45") }
    var categoryIdx by rememberSaveable { mutableIntStateOf(0) }
    var quickSearch by rememberSaveable { mutableStateOf("") }
    var pickerOpen by rememberSaveable { mutableStateOf(false) }
    var applying by remember { mutableStateOf(false) }

    val nowWall = remember(resumeTick, snap.revision) { System.currentTimeMillis() }
    val nowElapsed = remember(resumeTick, snap.revision) { SystemClock.elapsedRealtime() }
    val boot = remember { bootCount(context) }
    val kidsLocked = remember(snap.parentConfig, resumeTick) { !store.canEditTimedBlocks(snap.parentConfig) }

    LaunchedEffect(activeTimed?.packages, activeTimed?.clock) {
        val rem = activeTimed?.remaining(System.currentTimeMillis(), SystemClock.elapsedRealtime(), boot)
        if (rem != null && rem > 0L) {
            kotlinx.coroutines.delay(rem + 50L)
            store.refreshSnapshotAsync(force = true)
        }
    }

    val quickFilteredApps = remember(apps, quickSearch, categoryIdx) {
        apps.filter { app ->
            val matchQuery = quickSearch.isBlank() ||
                app.label.contains(quickSearch, ignoreCase = true) ||
                app.pkg.contains(quickSearch, ignoreCase = true)
            val matchCat = when (categoryIdx) {
                1 -> app.appCategory == AppPickCategory.GAMES
                2 -> app.appCategory == AppPickCategory.SOCIAL
                3 -> app.appCategory == AppPickCategory.VIDEO
                4 -> app.appCategory == AppPickCategory.SHOPPING
                5 -> app.appCategory == AppPickCategory.STUDY_READ
                else -> true
            }
            matchQuery && matchCat
        }.sortedWith(compareBy<InstalledAppInfo> { it.label.lowercase() }.thenBy { it.pkg })
    }

    val chosenDurationMin: Int? = when {
        durationMode == -1 -> null
        durationMode == -2 -> (customMinText.trim().toIntOrNull() ?: 45).coerceIn(1, 720)
        else -> durationMode
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Active enforcement status banner (strictly separated from saved inactive/always-on rules)
        if (activeTimed != null && activeTimed.isActive(nowWall, nowElapsed, boot)) {
            val remainingMs = activeTimed.remaining(nowWall, nowElapsed, boot)
            val activeSummary = if (remainingMs == null) {
                pluralStringResource(R.plurals.block_timed_until_off_fmt, activeTimed.packages.size, activeTimed.packages.size)
            } else {
                val minsLeft = ((remainingMs + 59_999L) / 60_000L).toInt().coerceAtLeast(1)
                pluralStringResource(
                    R.plurals.block_timed_active_fmt,
                    activeTimed.packages.size,
                    activeTimed.packages.size,
                    localizedCompactMinutes(minsLeft)
                )
            }
            BotanicalCard(containerColor = extras.peachTint) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Default.LockClock, contentDescription = null, tint = extras.peachInk)
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = stringResource(if (protectionAvailable) R.string.block_active_rules_title else R.string.recovery_rule_saved_unavailable),
                            style = MaterialTheme.typography.labelMedium,
                            color = extras.peachInk
                        )
                        Text(
                            text = activeSummary,
                            style = MaterialTheme.typography.titleMedium,
                            color = extras.peachInk
                        )
                    }
                }
                val blockedAppLabels = remember(activeTimed.packages, apps) {
                    activeTimed.packages.map { pkg ->
                        apps.firstOrNull { it.pkg == pkg }?.label ?: pkg.substringAfterLast('.')
                    }
                }
                Text(
                    text = blockedAppLabels.joinToString(", "),
                    style = MaterialTheme.typography.bodySmall,
                    color = extras.peachInk.copy(alpha = 0.88f)
                )
                OutlinedButton(
                    onClick = {
                        if (kidsLocked) {
                            onNotice(resources.getString(R.string.block_kids_edit_locked))
                        } else {
                            store.clearTimedAppBlockAsync { ok ->
                                onNotice(
                                    resources.getString(
                                        if (ok) R.string.block_stopped_notice else R.string.block_kids_edit_locked
                                    )
                                )
                            }
                        }
                    },
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 46.dp)
                ) {
                    Text(stringResource(R.string.block_stop_timed_btn), color = extras.peachInk)
                }
            }
        } else if (selectedPkgs.isEmpty()) {
            BotanicalCard(containerColor = extras.matchaSoft) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    com.stillfocus.app.ui.components.ShieldSanctuaryHeroArt(active = protectionAvailable)
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = stringResource(R.string.block_empty_active_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(R.string.block_empty_active_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // 3-Step Quick Block Apps Builder
        BotanicalCard {
            Text(
                text = stringResource(R.string.recovery_block_setup_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(stringResource(R.string.block_step1_label), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            Text(stringResource(R.string.recovery_draft_explanation), style = MaterialTheme.typography.bodyMedium)
            Text(pluralStringResource(R.plurals.recovery_selected_count, selectedPkgs.size, selectedPkgs.size),
                style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            OutlinedButton(
                onClick = { pickerOpen = true },
                enabled = !applying && !kidsLocked,
                modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 52.dp)
            ) { Text(stringResource(R.string.recovery_choose_apps)) }
            val selectedLabels = remember(selectedPkgs, apps) {
                apps.filter { it.pkg in selectedPkgs }.map { it.label }.take(4)
            }
            if (selectedLabels.isNotEmpty()) Text(selectedLabels.joinToString(", ") + if (selectedPkgs.size > 4) " …" else "",
                style = MaterialTheme.typography.bodyMedium)
            if (!protectionAvailable) Text(stringResource(R.string.recovery_enable_protection), color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyMedium)
            Text(
                text = stringResource(R.string.block_step2_label),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(top = 4.dp)
            )
            Text(
                text = stringResource(R.string.recovery_duration_label),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(15, 25, 30, 50, 60, 120).forEach { mins ->
                    FilterChip(
                        selected = durationMode == mins,
                        onClick = { durationMode = mins },
                        label = { Text(localizedCompactMinutes(mins)) }
                    )
                }
                FilterChip(
                    selected = durationMode == -1,
                    onClick = { durationMode = -1 },
                    label = { Text(stringResource(R.string.block_until_stopped)) }
                )
                FilterChip(
                    selected = durationMode == -2,
                    onClick = { durationMode = -2 },
                    label = { Text(stringResource(R.string.block_custom_min)) }
                )
            }
            if (durationMode == -2) {
                OutlinedTextField(
                    value = customMinText,
                    onValueChange = { raw -> customMinText = raw.filter { it.isDigit() }.take(3) },
                    label = { Text(stringResource(R.string.block_custom_min_hint)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (onOpenSchedules != null || onOpenLimits != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (onOpenSchedules != null) {
                        OutlinedButton(
                            onClick = onOpenSchedules,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.weight(1f).defaultMinSize(minHeight = 44.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.block_step2_schedule_cta),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    if (onOpenLimits != null) {
                        OutlinedButton(
                            onClick = onOpenLimits,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.weight(1f).defaultMinSize(minHeight = 44.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.block_step2_limits_cta),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
            Text(
                text = stringResource(R.string.block_step3_label),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(top = 4.dp)
            )
            Text(
                text = stringResource(R.string.recovery_apply_label),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (activeTimed != null) Text(stringResource(R.string.recovery_replaces_timed_rule), style = MaterialTheme.typography.bodySmall)
            val durLabel = chosenDurationMin?.let { localizedCompactMinutes(it) }
                ?: stringResource(R.string.block_until_stopped)
            val ctaText = when {
                selectedPkgs.isEmpty() -> stringResource(R.string.block_activate_select_hint)
                chosenDurationMin == null -> pluralStringResource(
                    R.plurals.block_activate_until_fmt,
                    selectedPkgs.size,
                    selectedPkgs.size
                )
                else -> pluralStringResource(
                    R.plurals.block_activate_fmt,
                    selectedPkgs.size,
                    selectedPkgs.size,
                    durLabel
                )
            }
            Button(
                enabled = selectedPkgs.isNotEmpty() && !kidsLocked && protectionAvailable && !applying,
                shape = RoundedCornerShape(28.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    val targetPkgs = selectedPkgs
                    applying = true
                    store.setTimedAppBlockAsync(targetPkgs, chosenDurationMin) { ok ->
                        applying = false
                        onNotice(
                            if (ok) resources.getQuantityString(
                                R.plurals.block_started_notice_fmt,
                                targetPkgs.size,
                                targetPkgs.size,
                                durLabel
                            ) else resources.getString(R.string.recovery_block_save_failed)
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 52.dp)
            ) {
                Icon(Icons.Default.Timer, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(ctaText, fontWeight = FontWeight.SemiBold)
            }
        }
    }
    if (pickerOpen) {
        AlertDialog(
            onDismissRequest = { pickerOpen = false },
            title = { Text(stringResource(R.string.recovery_choose_apps)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(pluralStringResource(R.plurals.recovery_selected_count, selectedPkgs.size, selectedPkgs.size))
                    OutlinedTextField(
                        value = quickSearch,
                        onValueChange = { quickSearch = it },
                        label = { Text(stringResource(R.string.block_search_hint)) },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    val cats = listOf(
                        0 to stringResource(R.string.block_cat_all),
                        1 to stringResource(R.string.block_cat_games),
                        2 to stringResource(R.string.block_cat_social),
                        3 to stringResource(R.string.block_cat_video),
                        4 to stringResource(R.string.block_cat_shopping),
                        5 to stringResource(R.string.block_cat_study)
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        cats.forEach { (idx, label) ->
                            FilterChip(
                                selected = categoryIdx == idx,
                                onClick = { categoryIdx = idx },
                                label = { Text(label) }
                            )
                        }
                    }

                    LazyColumn(modifier = Modifier.fillMaxWidth().heightIn(max = 280.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(quickFilteredApps, key = { it.pkg }) { app ->
                            val checked = app.pkg in selectedPkgs
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (checked) extras.matchaSoft else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                border = BorderStroke(
                                    1.dp,
                                    if (checked) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                                    else extras.hairlineBorder
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        selectedPkgs = if (checked) selectedPkgs - app.pkg else selectedPkgs + app.pkg
                                        // Draft selection only. Apply persists the exact selected rule atomically.
                                    }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 48.dp)
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    AppIconBadge(pkg = app.pkg, size = 34.dp)
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            text = app.label,
                                            style = MaterialTheme.typography.bodyLarge,
                                            fontWeight = if (checked) FontWeight.SemiBold else FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Icon(
                                        imageVector = if (checked) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                                        contentDescription = null,
                                        tint = if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    if (quickFilteredApps.isEmpty()) Text(stringResource(R.string.recovery_no_apps), style = MaterialTheme.typography.bodyMedium)
                }
            },
            confirmButton = { TextButton(onClick = { pickerOpen = false }) { Text(stringResource(R.string.recovery_picker_done)) } }
        )
    }

}
