package com.stillfocus.app.ui.screens

import android.content.Intent
import android.graphics.Bitmap
import android.os.Build
import android.os.PowerManager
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
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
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
import androidx.core.content.edit
import androidx.core.net.toUri
import com.stillfocus.app.AppIconCache
import com.stillfocus.app.AppUsageInfo
import com.stillfocus.app.InstalledAppInfo
import com.stillfocus.app.R
import com.stillfocus.app.Rule
import com.stillfocus.app.Store
import com.stillfocus.app.StoreSnapshot
import com.stillfocus.app.ui.components.AccessibleSwitchRow
import com.stillfocus.app.ui.components.BotanicalCard
import com.stillfocus.app.ui.components.ChoiceDropdownRow
import com.stillfocus.core.CURATED_STUDY_SHORTCUTS
import com.stillfocus.core.DomainCategory
import com.stillfocus.core.MINUTE_MS
import com.stillfocus.core.YouTubeRuleKind
import com.stillfocus.core.normalizeDomainRule
import com.stillfocus.core.parseYouTubeTarget
import com.stillfocus.core.supportedBrowserNames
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
    initialSubTab: Int = 0,
    onNotice: (String) -> Unit
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    var showDisclosure by remember { mutableStateOf(false) }
    var subTab by remember(initialSubTab) { mutableIntStateOf(initialSubTab) } // 0 = Apps, 1 = Web & Safe, 2 = YT Study, 3 = Kids/Parent
    var search by remember { mutableStateOf("") }
    var appFilter by remember { mutableIntStateOf(0) } // 0 = All, 1 = Selected, 2 = Limits/Pause
    var allowlistMode by remember { mutableStateOf(store.prefs.getBoolean("allowlist_mode", false)) }

    val batteryOptimized = remember(permitted) {
        val pm = context.getSystemService(PowerManager::class.java)
        pm != null && !pm.isIgnoringBatteryOptimizations(context.packageName)
    }

    val usageMap = remember(usageList) { usageList.associateBy { it.pkg } }
    val ruleMap = remember(snap.rules) { snap.rules.associateBy { it.pkg } }

    val filteredApps = remember(apps, search, appFilter, ruleMap) {
        apps.filter { app ->
            val matchesQuery = search.isBlank() || app.label.contains(search, ignoreCase = true)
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
            if (permitted && usageAllowed) {
                BotanicalCard(containerColor = MaterialTheme.colorScheme.primaryContainer) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.block_service_on),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = stringResource(R.string.block_usage_on),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                        androidx.compose.material3.TextButton(onClick = { showDisclosure = true }) {
                            Text(stringResource(R.string.block_manage_short))
                        }
                    }
                }
            } else {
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
        }

        if (batteryOptimized && permitted) {
            item {
                val brand = remember {
                    Build.MANUFACTURER.replaceFirstChar { it.uppercase() }.ifBlank { "Android" }
                }
                BotanicalCard(containerColor = MaterialTheme.colorScheme.secondaryContainer) {
                    Text(stringResource(R.string.block_battery_title, brand), style = MaterialTheme.typography.titleMedium)
                    Text(stringResource(R.string.block_battery_desc), style = MaterialTheme.typography.bodySmall)
                    OutlinedButton(
                        onClick = {
                            val batteryIntent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
                            val appInfo = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                data = "package:${context.packageName}".toUri()
                            }
                            runCatching { context.startActivity(batteryIntent) }
                                .onFailure { runCatching { context.startActivity(appInfo) } }
                        }
                    ) {
                        Text(stringResource(R.string.block_battery_cta))
                    }
                }
            }
        }

        item {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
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
                FilterChip(
                    selected = subTab == 2,
                    onClick = { subTab = 2 },
                    label = { Text(stringResource(R.string.block_tab_yt)) }
                )
                FilterChip(
                    selected = subTab == 3,
                    onClick = { subTab = 3 },
                    label = { Text(stringResource(R.string.block_tab_kids)) }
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
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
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
            item {
                BotanicalCard {
                    Text(stringResource(R.string.safe_browsing_title), style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = stringResource(R.string.safe_browsing_unsupported),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    DomainCategory.entries.forEach { cat ->
                        AccessibleSwitchRow(
                            label = cat.label,
                            checked = cat in snap.enabledBrowserCategories
                        ) { enabled ->
                            store.setBrowserCategoryAsync(cat, enabled)
                        }
                    }
                    Text(
                        text = "Supported browsers: ${supportedBrowserNames().joinToString(", ")}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        } else if (subTab == 2) {
            item {
                var ytInput by remember { mutableStateOf("") }
                var blockHome by remember { mutableStateOf(store.prefs.getBoolean("yt_block_home", true)) }
                var blockComments by remember { mutableStateOf(store.prefs.getBoolean("yt_block_comments", true)) }

                BotanicalCard {
                    Text(stringResource(R.string.yt_study_title), style = MaterialTheme.typography.titleLarge)
                    Text(
                        text = stringResource(R.string.yt_study_disclaimer),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    AccessibleSwitchRow(
                        label = stringResource(R.string.yt_study_home_toggle),
                        checked = blockHome
                    ) { v ->
                        blockHome = v
                        store.prefs.edit { putBoolean("yt_block_home", v) }
                    }
                    AccessibleSwitchRow(
                        label = stringResource(R.string.yt_study_comments_toggle),
                        checked = blockComments
                    ) { v ->
                        blockComments = v
                        store.prefs.edit { putBoolean("yt_block_comments", v) }
                    }
                    OutlinedTextField(
                        value = ytInput,
                        onValueChange = { ytInput = it },
                        label = { Text(stringResource(R.string.yt_study_hint)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        enabled = ytInput.isNotBlank(),
                        onClick = {
                            val parsed = parseYouTubeTarget(ytInput)
                            if (parsed != null) {
                                store.addYouTubeItemAsync(parsed)
                                ytInput = ""
                                onNotice("Added ${parsed.label}")
                            } else {
                                onNotice("Enter a valid YouTube channel, video, or playlist link")
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(stringResource(R.string.yt_study_add))
                    }
                    snap.youtubeItems.forEach { item ->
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
                                        YouTubeRuleKind.CHANNEL -> if (item.value.startsWith("@") || item.value.startsWith("channel/")) {
                                            "https://www.youtube.com/${item.value}"
                                        } else {
                                            "https://www.youtube.com/results?search_query=${item.value}"
                                        }
                                    }
                                    runCatching {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, url.toUri()).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                                    }
                                }
                            ) { Text("Open") }
                            TextButton(onClick = { store.deleteYouTubeItemAsync(item.id) }) {
                                Text(stringResource(R.string.delete), color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
            item {
                BotanicalCard {
                    Text("Curated Study Shortcuts", style = MaterialTheme.typography.titleMedium)
                    CURATED_STUDY_SHORTCUTS.forEach { sc ->
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(sc.title, style = MaterialTheme.typography.bodyMedium)
                                Text(sc.channelOrTopic, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            OutlinedButton(
                                onClick = {
                                    runCatching {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, sc.officialUrl.toUri()).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                                    }
                                }
                            ) { Text("Open") }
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
                    onNotice = onNotice
                )
            }
        } else {
            item {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    FilterChip(
                        selected = !allowlistMode,
                        onClick = {
                            allowlistMode = false
                            store.prefs.edit { putBoolean("allowlist_mode", false) }
                        },
                        label = { Text(stringResource(R.string.block_mode_blocklist)) }
                    )
                    FilterChip(
                        selected = allowlistMode,
                        onClick = {
                            allowlistMode = true
                            store.prefs.edit { putBoolean("allowlist_mode", true) }
                        },
                        label = { Text(stringResource(R.string.block_mode_allowlist)) }
                    )
                }
                Spacer(Modifier.height(8.dp))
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
                        label = { Text("${stringResource(R.string.filter_selected)} (${snap.rules.count { it.blocked }})") }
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
                    subtitle = subtitle,
                    checked = blocked,
                    onCheckedChange = { enabled ->
                        onUpdateRule(dailyLimit, enabled, pause)
                    }
                )
            }
            IconButton(onClick = { expanded = !expanded }) {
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
