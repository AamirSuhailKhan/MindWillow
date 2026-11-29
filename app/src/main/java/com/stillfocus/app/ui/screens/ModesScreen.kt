package com.stillfocus.app.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.material.icons.filled.ChildCare
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Search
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
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.graphics.toColorInt
import com.stillfocus.app.InstalledAppInfo
import com.stillfocus.app.R
import com.stillfocus.app.Store
import com.stillfocus.app.StoreSnapshot
import com.stillfocus.app.bootCount
import com.stillfocus.app.ui.components.AccessibleSwitchRow
import com.stillfocus.app.ui.components.BotanicalCard
import com.stillfocus.core.ModeCategory
import com.stillfocus.core.ModeConfig
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ModesScreen(
    store: Store,
    snap: StoreSnapshot,
    apps: List<InstalledAppInfo>,
    nowTickMs: Long,
    onActivateMode: (ModeConfig) -> Unit,
    onOpenKidsParent: () -> Unit,
    onNotice: (String) -> Unit
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    var query by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<String>("ALL") }
    var editingMode by remember { mutableStateOf<ModeConfig?>(null) }
    var showCreateCustom by remember { mutableStateOf(false) }
    var showFutureDialog by remember { mutableStateOf(false) }

    val filtered = remember(snap.modes, query, selectedCategory) {
        snap.modes.filter { mode ->
            val matchQuery = query.isBlank() || mode.name.contains(query, ignoreCase = true)
            val matchCat = when (selectedCategory) {
                "ALL" -> true
                "FAV" -> mode.favorite
                else -> mode.category.name == selectedCategory
            }
            matchQuery && matchCat
        }
    }

    val activeState = snap.activeMode
    val activeModeObj = activeState?.let { st -> snap.modes.firstOrNull { it.id == st.modeId } }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(stringResource(R.string.space_modes), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(4.dp))
            Text(stringResource(R.string.modes_headline), style = MaterialTheme.typography.headlineLarge)
        }

        if (activeState != null && activeModeObj != null) {
            item {
                val boot = remember { bootCount(context) }
                val secs = remember(nowTickMs, activeState) {
                    val ms = if (activeState.clock.stopwatchMode) {
                        activeState.clock.elapsed(System.currentTimeMillis(), android.os.SystemClock.elapsedRealtime(), boot)
                    } else {
                        activeState.clock.remaining(System.currentTimeMillis(), android.os.SystemClock.elapsedRealtime(), boot)
                    }
                    (ms / 1000L).coerceAtLeast(0L)
                }
                BotanicalCard(containerColor = MaterialTheme.colorScheme.primaryContainer) {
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
                                text = activeModeObj.name,
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                        Text(
                            text = "%02d:%02d".format(secs / 60, secs % 60),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (activeModeObj.allowPauseResume) {
                            OutlinedButton(
                                onClick = {
                                    if (activeState.clock.paused) store.resumeActiveModeAsync()
                                    else store.pauseActiveModeAsync()
                                },
                                modifier = Modifier.weight(1f)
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
                            onClick = { store.finishActiveModeAsync(complete = false) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(stringResource(R.string.modes_finish))
                        }
                    }
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = onOpenKidsParent,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.ChildCare, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.mode_kids_title))
                }
                Button(
                    onClick = { showCreateCustom = true },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.modes_new_custom))
                }
            }
        }

        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                label = { Text(stringResource(R.string.modes_search_hint)) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val filters = listOf(
                    "ALL" to "All (${snap.modes.size})",
                    "FAV" to "Favorites",
                    ModeCategory.STUDY.name to "Study",
                    ModeCategory.DETOX.name to "Detox",
                    ModeCategory.WELLBEING.name to "Wellbeing",
                    ModeCategory.PRODUCTIVITY.name to "Work",
                    ModeCategory.FAMILY.name to "Family",
                    ModeCategory.SAFETY.name to "Safety",
                    ModeCategory.CUSTOM.name to "Custom"
                )
                filters.forEach { (key, label) ->
                    FilterChip(
                        selected = selectedCategory == key,
                        onClick = { selectedCategory = key },
                        label = { Text(label) }
                    )
                }
            }
        }

        items(filtered, key = { it.id }) { mode ->
            ModeCardRow(
                mode = mode,
                isActive = activeState?.modeId == mode.id || (mode.id == "kids" && snap.parentConfig.kidsModeActive),
                onActivate = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    when {
                        mode.futureScoped -> showFutureDialog = true
                        mode.id == "kids" -> onOpenKidsParent()
                        else -> onActivateMode(mode)
                    }
                },
                onCustomize = {
                    if (mode.futureScoped) showFutureDialog = true
                    else if (mode.id == "kids") onOpenKidsParent()
                    else editingMode = mode
                },
                onToggleFavorite = { store.toggleModeFavoriteAsync(mode.id) }
            )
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
                onNotice("Saved ${updated.name}")
            },
            onDelete = if (mode.id.startsWith("custom_")) {
                {
                    store.deleteCustomModeAsync(mode.id)
                    editingMode = null
                }
            } else null
        )
    }

    if (showCreateCustom) {
        CreateCustomModeDialog(
            onDismiss = { showCreateCustom = false },
            onCreate = { name, durationMin, strict ->
                store.createCustomModeAsync(
                    name = name,
                    iconKey = "tune",
                    colorHex = "#34644E",
                    durationMin = durationMin,
                    apps = emptySet(),
                    allowlist = false,
                    strict = strict
                )
                showCreateCustom = false
                onNotice("Created custom mode")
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
    val accentColor = remember(mode.colorHex) {
        runCatching { Color(mode.colorHex.toColorInt()) }.getOrDefault(Color(0xFF1E5641))
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = if (isActive) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, if (isActive) accentColor else MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(accentColor.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(modeIconFor(mode.iconKey), contentDescription = null, tint = accentColor)
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(mode.name, style = MaterialTheme.typography.titleMedium)
                    val meta = buildList {
                        add(mode.category.name.lowercase().replaceFirstChar { it.uppercase() })
                        if (mode.futureScoped) add("Future") else add("${mode.durationMin}m")
                        if (mode.strictMode) add("Strict")
                        if (mode.scheduleEnabled) add("Scheduled")
                    }.joinToString(" · ")
                    Text(meta, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(onClick = onToggleFavorite) {
                    Icon(
                        imageVector = if (mode.favorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        contentDescription = "Favorite",
                        tint = if (mode.favorite) accentColor else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (mode.allowlistMode) ModeTag("Allowlist")
                if (mode.blockShorts || mode.blockReels) ModeTag("Shorts/Reels")
                if (mode.youtubeStudyOnly) ModeTag("YouTube Study")
                if (mode.blockUnsafeDomains) ModeTag("Safe Browsing")
                if (mode.dndSuggested) ModeTag("Auto DND")
                if (mode.requiresKidsPinToExit) ModeTag("Ad-Free · PIN")
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(onClick = onCustomize, modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.modes_edit))
                }
                Button(onClick = onActivate, modifier = Modifier.weight(1f)) {
                    Text(if (mode.futureScoped) stringResource(R.string.ok) else stringResource(R.string.modes_start))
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

@Composable
private fun ModeCustomizeDialog(
    mode: ModeConfig,
    apps: List<InstalledAppInfo>,
    onDismiss: () -> Unit,
    onSave: (ModeConfig) -> Unit,
    onDelete: (() -> Unit)?
) {
    var name by remember { mutableStateOf(mode.name) }
    var duration by remember { mutableIntStateOf(mode.durationMin) }
    var allowlist by remember { mutableStateOf(mode.allowlistMode) }
    var strict by remember { mutableStateOf(mode.strictMode) }
    var blockShorts by remember { mutableStateOf(mode.blockShorts) }
    var blockReels by remember { mutableStateOf(mode.blockReels) }
    var blockUnsafe by remember { mutableStateOf(mode.blockUnsafeDomains) }
    var dndSuggested by remember { mutableStateOf(mode.dndSuggested) }
    var selectedApps by remember { mutableStateOf(mode.apps) }
    var domainsText by remember { mutableStateOf(mode.domains.joinToString(", ")) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(mode.name) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Mode name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Duration: $duration min", style = MaterialTheme.typography.bodyMedium)
                Slider(
                    value = duration.toFloat(),
                    onValueChange = { duration = (it / 5f).roundToInt() * 5 },
                    valueRange = 5f..180f
                )
                AccessibleSwitchRow("Allowlist mode (only allow selected)", allowlist) { allowlist = it }
                AccessibleSwitchRow("Strict 10s exit delay", strict) { strict = it }
                AccessibleSwitchRow("Block YouTube Shorts", blockShorts) { blockShorts = it }
                AccessibleSwitchRow("Block Instagram / FB Reels", blockReels) { blockReels = it }
                AccessibleSwitchRow("Safe Browsing adult/unsafe domain filter", blockUnsafe) { blockUnsafe = it }
                AccessibleSwitchRow("Enable Do Not Disturb (if permitted)", dndSuggested) { dndSuggested = it }

                OutlinedTextField(
                    value = domainsText,
                    onValueChange = { domainsText = it },
                    label = { Text("Domains (comma-separated)") },
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Target apps (${selectedApps.size})", style = MaterialTheme.typography.labelLarge)
                apps.take(20).forEach { app ->
                    val checked = app.pkg in selectedApps
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                selectedApps = if (checked) selectedApps - app.pkg else selectedApps + app.pkg
                            }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (checked) "✓ ${app.label}" else "○ ${app.label}",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                if (onDelete != null) {
                    TextButton(onClick = onDelete) {
                        Icon(Icons.Default.Delete, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("Delete custom mode", color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanDomains = domainsText.split(',').map { it.trim() }.filter { it.isNotBlank() }.toSet()
                    onSave(
                        mode.copy(
                            name = name.trim().ifBlank { mode.name }.take(40),
                            durationMin = duration.coerceIn(5, 360),
                            allowlistMode = allowlist,
                            strictMode = strict,
                            blockShorts = blockShorts,
                            blockReels = blockReels,
                            blockUnsafeDomains = blockUnsafe,
                            dndSuggested = dndSuggested,
                            apps = selectedApps,
                            domains = cleanDomains
                        )
                    )
                }
            ) { Text(stringResource(R.string.ok)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        }
    )
}

@Composable
private fun CreateCustomModeDialog(
    onDismiss: () -> Unit,
    onCreate: (String, Int, Boolean) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var duration by remember { mutableIntStateOf(30) }
    var strict by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.modes_new_custom)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Mode name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Duration: $duration min", style = MaterialTheme.typography.bodyMedium)
                Slider(
                    value = duration.toFloat(),
                    onValueChange = { duration = (it / 5f).roundToInt() * 5 },
                    valueRange = 5f..180f
                )
                AccessibleSwitchRow("Strict exit delay", strict) { strict = it }
            }
        },
        confirmButton = {
            Button(onClick = { onCreate(name, duration, strict) }, enabled = name.isNotBlank()) {
                Text(stringResource(R.string.ok))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        }
    )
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
