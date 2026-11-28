package com.stillfocus.app.ui.screens

import android.content.Intent
import android.graphics.Bitmap
import android.provider.Settings
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
import com.stillfocus.app.AppIconCache
import com.stillfocus.app.AppUsageInfo
import com.stillfocus.app.InstalledAppInfo
import com.stillfocus.app.R
import com.stillfocus.app.Store
import com.stillfocus.app.StoreSnapshot
import com.stillfocus.app.ui.components.AccessibleSwitchRow
import com.stillfocus.app.ui.components.BotanicalCard
import com.stillfocus.app.ui.components.ChoiceDropdownRow
import com.stillfocus.core.MINUTE_MS
import com.stillfocus.core.normalizeDomainRule
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BlockScreen(
    store: Store,
    snap: StoreSnapshot,
    apps: List<InstalledAppInfo>,
    usageList: List<AppUsageInfo>,
    permitted: Boolean,
    usageAllowed: Boolean,
    onNotice: (String) -> Unit
) {
    val context = LocalContext.current
    var showDisclosure by remember { mutableStateOf(false) }
    var subTab by remember { mutableIntStateOf(0) } // 0 = Apps, 1 = Shorts & Web
    var search by remember { mutableStateOf("") }
    var appFilter by remember { mutableIntStateOf(0) } // 0 = All, 1 = Blocked, 2 = Limits

    val usageMap = remember(usageList) { usageList.associate { it.pkg to it.ms } }
    val ruleMap = remember(snap.rules) { snap.rules.associateBy { it.pkg } }

    val filteredApps = remember(apps, search, appFilter, ruleMap) {
        apps.filter { app ->
            val matchesQuery = search.isBlank() || app.label.contains(search, ignoreCase = true)
            val rule = ruleMap[app.pkg]
            val matchesFilter = when (appFilter) {
                1 -> rule != null
                2 -> rule != null && rule.limit > 0
                else -> true
            }
            matchesQuery && matchesFilter
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(stringResource(R.string.space_block), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(4.dp))
            Text(stringResource(R.string.block_headline), style = MaterialTheme.typography.headlineLarge)
        }

        item {
            BotanicalCard {
                Text(
                    text = if (permitted) stringResource(R.string.block_service_on)
                    else stringResource(R.string.block_service_off),
                    style = MaterialTheme.typography.titleMedium
                )
                Button(onClick = { showDisclosure = true }, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.block_service_cta))
                }
                Text(
                    text = if (usageAllowed) stringResource(R.string.block_usage_on)
                    else stringResource(R.string.block_usage_off),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedButton(
                    onClick = { context.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(stringResource(R.string.block_usage_cta))
                }
            }
        }

        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = subTab == 0,
                    onClick = { subTab = 0 },
                    label = { Text(stringResource(R.string.block_tab_apps)) }
                )
                FilterChip(
                    selected = subTab == 1,
                    onClick = { subTab = 1 },
                    label = { Text(stringResource(R.string.block_tab_selective)) }
                )
            }
        }

        if (subTab == 1) {
            item {
                var shorts by remember { mutableStateOf(store.prefs.getBoolean("shorts", false)) }
                var domains by remember { mutableStateOf(store.prefs.getString("domains", "").orEmpty()) }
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
                        shorts = enabled
                        store.prefs.edit { putBoolean("shorts", enabled) }
                    }
                    OutlinedTextField(
                        value = domains,
                        onValueChange = { domains = it },
                        label = { Text(stringResource(R.string.selective_domains_hint)) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            val normalized = domains.split(',', ' ', '\n')
                                .mapNotNull { normalizeDomainRule(it) }
                                .distinct()
                            val joined = normalized.joinToString(",")
                            store.prefs.edit { putString("domains", joined) }
                            domains = joined
                            onNotice(savedMsg)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(stringResource(R.string.selective_save))
                    }
                }
            }
        } else {
            item {
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    label = { Text(stringResource(R.string.block_search_hint)) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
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
                        label = { Text("${stringResource(R.string.filter_selected)} (${snap.rules.size})") }
                    )
                    FilterChip(
                        selected = appFilter == 2,
                        onClick = { appFilter = 2 },
                        label = { Text(stringResource(R.string.filter_limits)) }
                    )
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
                    val todayMins = ((usageMap[app.pkg] ?: 0L) / MINUTE_MS).toInt()
                    AppRuleRowCard(
                        app = app,
                        blocked = rule != null,
                        dailyLimit = rule?.limit ?: 0,
                        todayUsageMin = if (usageAllowed) todayMins else null,
                        onToggleBlocked = { enabled ->
                            store.rule(app.pkg, if (enabled) 0 else null)
                        },
                        onSelectLimit = { mins ->
                            store.rule(app.pkg, mins)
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
            text = { Text(stringResource(R.string.disclosure_body)) },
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
                TextButton(onClick = { showDisclosure = false }) {
                    Text(stringResource(R.string.disclosure_cancel))
                }
            }
        )
    }
}

@Composable
private fun AppRuleRowCard(
    app: InstalledAppInfo,
    blocked: Boolean,
    dailyLimit: Int,
    todayUsageMin: Int?,
    onToggleBlocked: (Boolean) -> Unit,
    onSelectLimit: (Int) -> Unit
) {
    val context = LocalContext.current
    val iconBitmap by produceState<Bitmap?>(initialValue = null, key1 = app.pkg) {
        value = withContext(Dispatchers.IO) { AppIconCache.getBitmap(context, app.pkg) }
    }
    val offText = stringResource(R.string.limit_off)
    val limitLabel = if (dailyLimit == 0) offText else stringResource(R.string.focus_min_short_fmt, dailyLimit)
    val limitOptions = listOf(
        offText to 0,
        stringResource(R.string.focus_min_short_fmt, 15) to 15,
        stringResource(R.string.focus_min_short_fmt, 30) to 30,
        stringResource(R.string.focus_min_short_fmt, 60) to 60,
        stringResource(R.string.focus_min_short_fmt, 120) to 120
    )

    BotanicalCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (iconBitmap != null) {
                Image(
                    bitmap = iconBitmap!!.asImageBitmap(),
                    contentDescription = null,
                    modifier = Modifier.size(40.dp).clip(RoundedCornerShape(10.dp))
                )
            } else {
                Surface(
                    modifier = Modifier.size(40.dp),
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.Shield, contentDescription = null, modifier = Modifier.size(20.dp))
                    }
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                AccessibleSwitchRow(
                    label = app.label,
                    subtitle = todayUsageMin?.let { stringResource(R.string.block_today_fmt, it) },
                    checked = blocked,
                    onCheckedChange = onToggleBlocked
                )
            }
        }
        AnimatedVisibility(visible = blocked) {
            ChoiceDropdownRow(
                label = stringResource(R.string.block_daily_limit),
                value = limitLabel,
                options = limitOptions.map { it.first },
                onSelect = { selected ->
                    val mins = limitOptions.firstOrNull { it.first == selected }?.second ?: 0
                    onSelectLimit(mins)
                }
            )
        }
    }
}
