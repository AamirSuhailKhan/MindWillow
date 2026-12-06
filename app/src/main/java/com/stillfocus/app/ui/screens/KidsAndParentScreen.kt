package com.stillfocus.app.ui.screens

import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.hardware.biometrics.BiometricManager
import android.hardware.biometrics.BiometricPrompt
import android.os.Build
import android.os.CancellationSignal
import android.os.PersistableBundle
import android.os.SystemClock
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChildCare
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import com.stillfocus.app.AppIconCache
import com.stillfocus.app.AppRuntimeState
import com.stillfocus.app.AppUsageInfo
import com.stillfocus.app.InstalledAppInfo
import com.stillfocus.app.ParentAuthController
import com.stillfocus.app.PinVerifyResult
import com.stillfocus.app.R
import com.stillfocus.app.Store
import com.stillfocus.app.StoreSnapshot
import com.stillfocus.app.ui.components.AccessibleSwitchRow
import com.stillfocus.app.ui.components.BotanicalCard
import com.stillfocus.app.ui.components.FocusUpLogoMark
import com.stillfocus.app.ui.components.KidsGardenMeadowArt
import com.stillfocus.app.ui.components.SearchableAppPickerDialog
import com.stillfocus.app.ui.theme.LocalFocusExtras
import com.stillfocus.core.FAMILY_LINK_PKG
import com.stillfocus.core.KidsLearningActivity
import com.stillfocus.core.ParentSensitiveAction
import com.stillfocus.core.RecoveryBackupPolicy
import com.stillfocus.core.StudyCatalog
import com.stillfocus.core.UserAgeContext
import com.stillfocus.core.YOUTUBE_KIDS_PKG
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.time.DayOfWeek
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun KidsModeScreen(
    store: Store,
    snap: StoreSnapshot,
    apps: List<InstalledAppInfo>,
    usageList: List<AppUsageInfo>,
    onNotice: (String) -> Unit,
    reduceMotion: Boolean = false,
    onAuthenticatedExit: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val parentConfig = snap.parentConfig
    val usageMap = remember(usageList) { usageList.associateBy { it.pkg } }
    val appMap = remember(apps) { apps.associateBy { it.pkg } }
    val approvedPackages = remember(parentConfig.approvedApps, appMap) {
        parentConfig.approvedApps.filter { it != context.packageName && it != YOUTUBE_KIDS_PKG && it != "com.google.android.youtube" }.sorted()
    }
    var showUnlockDialog by rememberSaveable { mutableStateOf(false) }

    val ytKidsIntent = remember(apps, parentConfig.youtubeKidsGuidedDone) {
        context.packageManager.getLaunchIntentForPackage(YOUTUBE_KIDS_PKG)
    }
    val extras = LocalFocusExtras.current
    val cs = MaterialTheme.colorScheme
    val kidTilePalettes = listOf(
        extras.skyTint to extras.skyInk,
        extras.matchaSoft to cs.onSurface,
        extras.honeyTint to extras.honeyInk,
        extras.lavenderTint to extras.lavenderInk
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            BotanicalCard(containerColor = extras.matchaSoft) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    FocusUpLogoMark(size = 28.dp)
                    Spacer(Modifier.width(10.dp))
                    Icon(Icons.Default.ChildCare, contentDescription = null, tint = cs.primary)
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.mode_kids_title), style = MaterialTheme.typography.labelLarge, color = cs.primary)
                }
                Text(stringResource(R.string.kids_headline), style = MaterialTheme.typography.headlineLarge, color = cs.onBackground)
                Text(stringResource(R.string.kids_subhead), style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant)
                Spacer(Modifier.height(4.dp))
                KidsGardenMeadowArt()
            }
        }

        if (parentConfig.allowYouTubeKids) {
            item {
                val videoCap = parentConfig.appLimitsMin[YOUTUBE_KIDS_PKG] ?: 0
                val videoUsed = usageMap[YOUTUBE_KIDS_PKG]?.ms ?: 0L
                val videoLimitReached = videoCap > 0 && videoUsed >= videoCap * 60_000L
                BotanicalCard(containerColor = extras.skyTint) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.PlayCircle, contentDescription = null, tint = extras.skyInk)
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(stringResource(R.string.kids_yt_kids_title), style = MaterialTheme.typography.titleMedium, color = extras.skyInk)
                            Text(
                                text = stringResource(R.string.kids_yt_disclaimer_short),
                                style = MaterialTheme.typography.bodySmall,
                                color = extras.skyInk.copy(alpha = 0.82f)
                            )
                        }
                    }
                    if (videoCap > 0) {
                        Text(stringResource(R.string.kids_video_allowance_fmt, ((videoCap * 60_000L - videoUsed).coerceAtLeast(0L) + 59_999L).div(60_000L).toInt()), color = extras.skyInk)
                    }
                    Button(
                        enabled = !videoLimitReached,
                        onClick = {
                            val launch = ytKidsIntent?.takeIf { parentConfig.youtubeKidsGuidedDone }?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            if (launch == null) {
                                onNotice(context.getString(R.string.kids_setup_required))
                            } else runCatching { context.startActivity(launch) }
                                .onFailure { onNotice(context.getString(R.string.kids_install_yt_kids_notice)) }
                        },
                        shape = RoundedCornerShape(999.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = cs.primary,
                            contentColor = cs.onPrimary
                        ),
                        modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp)
                    ) {
                        Text(when {
                            videoLimitReached -> stringResource(R.string.reason_daily_limit)
                            ytKidsIntent != null && parentConfig.youtubeKidsGuidedDone -> stringResource(R.string.kids_open_yt_kids)
                            else -> stringResource(R.string.kids_setup_required)
                        })
                    }
                }
            }
        }

        if (approvedPackages.isEmpty()) {
            item {
                BotanicalCard {
                    Text(stringResource(R.string.kids_no_apps), style = MaterialTheme.typography.bodyMedium)
                }
            }
        } else {
            items(approvedPackages.size, key = { approvedPackages[it] }) { idx ->
                val pkg = approvedPackages[idx]
                val info = appMap[pkg]
                val resolvedMeta by produceState<Pair<String, Boolean>?>(initialValue = null, pkg, info) {
                    value = if (info != null) {
                        info.label to true
                    } else {
                        withContext(Dispatchers.IO) {
                            runCatching {
                                val ai = context.packageManager.getApplicationInfo(pkg, 0)
                                context.packageManager.getApplicationLabel(ai).toString() to true
                            }.getOrNull()
                        }
                    }
                }
                val ytKidsName = stringResource(R.string.kids_yt_kids_title)
                val familyLinkName = stringResource(R.string.kids_family_link_title)
                val friendlyFallback = when (pkg) {
                    YOUTUBE_KIDS_PKG -> ytKidsName
                    "com.google.android.apps.kids.familylink" -> familyLinkName
                    else -> pkg.substringAfterLast('.').replaceFirstChar { it.uppercase() }
                }
                val label = info?.label ?: resolvedMeta?.first ?: friendlyFallback
                val canLaunch = info != null || resolvedMeta?.second == true
                val limitMin = parentConfig.appLimitsMin[pkg] ?: 0
                val usedMin = ((usageMap[pkg]?.ms ?: 0L) / 60_000L).toInt()
                val iconBitmap by produceState<Bitmap?>(
                    initialValue = AppIconCache.getCachedBitmap(context, pkg),
                    pkg
                ) {
                    if (value == null) {
                        value = AppIconCache.loadBitmap(context, pkg)
                    }
                }
                val (tileBg, tileInk) = kidTilePalettes[idx % kidTilePalettes.size]

                BotanicalCard(containerColor = tileBg) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        if (iconBitmap != null) {
                            Image(
                                bitmap = iconBitmap!!.asImageBitmap(),
                                contentDescription = label,
                                modifier = Modifier.size(48.dp).clip(RoundedCornerShape(14.dp))
                            )
                            Spacer(Modifier.width(12.dp))
                        }
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.titleMedium,
                                color = tileInk,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val capText = when {
                                !canLaunch -> stringResource(R.string.kids_status_not_installed)
                                limitMin > 0 -> stringResource(R.string.kids_status_usage_fmt, usedMin, limitMin)
                                else -> stringResource(R.string.kids_status_approved)
                            }
                            Text(capText, style = MaterialTheme.typography.bodySmall, color = tileInk.copy(alpha = 0.8f))
                        }
                        Spacer(Modifier.width(8.dp))
                        val limitReached = limitMin > 0 && usedMin >= limitMin
                        Button(
                            enabled = canLaunch && !limitReached,
                            shape = RoundedCornerShape(999.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = cs.primary,
                                contentColor = cs.onPrimary
                            ),
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                            onClick = {
                                val launch = context.packageManager.getLaunchIntentForPackage(pkg)?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                if (launch != null) {
                                    runCatching { context.startActivity(launch) }
                                } else {
                                    onNotice(context.getString(R.string.kids_open_missing_notice))
                                }
                            }
                        ) {
                            Text(
                                when {
                                    !canLaunch -> stringResource(R.string.action_missing)
                                    limitReached -> stringResource(R.string.reason_daily_limit)
                                    else -> stringResource(R.string.action_open)
                                }
                            )
                        }
                    }
                }
            }
        }

        // Interactive Offline Learning Activities for Child Sanctuary (zero ads, zero network, 100% local)
        item {
            var selectedActivityId by rememberSaveable { mutableStateOf<String?>(null) }
            val activeActivity = StudyCatalog.kidsActivities.firstOrNull { it.id == selectedActivityId }
            BotanicalCard(containerColor = extras.matchaSoft) {
                Text(stringResource(R.string.kids_activities_title), style = MaterialTheme.typography.titleMedium, color = cs.onPrimaryContainer)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    StudyCatalog.kidsActivities.forEach { act ->
                        val titleStr = when (act.titleKey) {
                            "calm_breathing" -> stringResource(R.string.kids_activity_breathing)
                            "quiet_reading" -> stringResource(R.string.kids_activity_reading)
                            "math_practice" -> stringResource(R.string.kids_activity_math)
                            else -> stringResource(R.string.kids_activity_creative)
                        }
                        FilterChip(
                            selected = selectedActivityId == act.id,
                            onClick = { selectedActivityId = if (selectedActivityId == act.id) null else act.id },
                            label = { Text("$titleStr (${act.suggestedMinutes}m)") }
                        )
                    }
                }
                activeActivity?.let { cur ->
                    KidsInteractiveActivityPanel(
                        activity = cur,
                        reduceMotion = reduceMotion,
                        cs = cs
                    )
                }
            }
        }

        item {
            Spacer(Modifier.height(6.dp))
            OutlinedButton(
                onClick = { showUnlockDialog = true },
                shape = RoundedCornerShape(999.dp),
                modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp)
            ) {
                Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.kids_parent_unlock))
            }
        }
    }

    if (showUnlockDialog) {
        ParentPinDialog(
            store = store,
            biometricAllowed = parentConfig.biometricEnabled,
            onDismiss = { showUnlockDialog = false },
            onAuthenticated = {
                showUnlockDialog = false
                if (onAuthenticatedExit != null) {
                    onAuthenticatedExit()
                } else {
                    store.updateParentConfigAsync { it.copy(kidsModeActive = false) }
                    onNotice(context.getString(R.string.kids_exited_notice))
                }
            }
        )
    }
}

private data class SketchStroke(
    val colorArgb: Int,
    val points: List<Offset>
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun KidsInteractiveActivityPanel(
    activity: KidsLearningActivity,
    reduceMotion: Boolean,
    cs: androidx.compose.material3.ColorScheme
) {
    Surface(shape = RoundedCornerShape(16.dp), color = cs.surface, modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            when (activity.id) {
                "kids_breath" -> {
                    var step by rememberSaveable { mutableIntStateOf(0) }
                    var cycles by rememberSaveable { mutableIntStateOf(0) }
                    LaunchedEffect(Unit) {
                        while (true) {
                            delay(4000L)
                            val next = (step + 1) % 3
                            if (next == 0) cycles += 1
                            step = next
                        }
                    }
                    val targetScale = when (step) {
                        0 -> 0.92f
                        1 -> 0.92f
                        else -> 0.48f
                    }
                    val haloScale by animateFloatAsState(
                        targetValue = targetScale,
                        animationSpec = tween(durationMillis = if (reduceMotion) 0 else 3600),
                        label = "kidsBreathHalo"
                    )
                    val promptText = when (step) {
                        0 -> stringResource(R.string.kids_breathing_in)
                        1 -> stringResource(R.string.kids_breathing_hold)
                        else -> stringResource(R.string.kids_breathing_out)
                    }
                    Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Canvas(modifier = Modifier.size(136.dp)) {
                            val outerRadius = size.minDimension * 0.45f
                            val liveRadius = outerRadius * haloScale
                            drawCircle(color = cs.primaryContainer.copy(alpha = 0.55f), radius = outerRadius)
                            drawCircle(color = cs.primary.copy(alpha = 0.25f), radius = liveRadius)
                            drawCircle(
                                color = cs.primary,
                                radius = liveRadius,
                                style = Stroke(width = 4.dp.toPx())
                            )
                        }
                        Text(promptText, style = MaterialTheme.typography.titleMedium, color = cs.primary)
                        if (cycles > 0) {
                            Text(
                                text = stringResource(R.string.kids_breath_cycle_fmt, cycles),
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant
                            )
                        }
                    }
                }
                "kids_math" -> {
                    var questionIdx by rememberSaveable { mutableIntStateOf(0) }
                    var score by rememberSaveable { mutableIntStateOf(0) }
                    var streak by rememberSaveable { mutableIntStateOf(0) }
                    var feedbackMsg by remember { mutableStateOf("") }
                    val opType = questionIdx % 3
                    val a = 3 + ((questionIdx * 7 + 5) % 12)
                    val b = 2 + ((questionIdx * 5 + 3) % 9)
                    val (promptExpr, correctAns) = when (opType) {
                        0 -> "$a + $b = ?" to (a + b)
                        1 -> {
                            val big = maxOf(a, b) + 3
                            val small = minOf(a, b)
                            "$big - $small = ?" to (big - small)
                        }
                        else -> {
                            val x = 2 + (questionIdx % 8)
                            val y = 2 + ((questionIdx * 3 + 1) % 8)
                            "$x × $y = ?" to (x * y)
                        }
                    }
                    val options = remember(questionIdx, correctAns) {
                        listOf(
                            correctAns,
                            (correctAns + 2),
                            (correctAns - 1).coerceAtLeast(1),
                            (correctAns + 4)
                        ).distinct().let { list ->
                            val shift = questionIdx % list.size
                            list.drop(shift) + list.take(shift)
                        }
                    }
                    val correctNotice = stringResource(R.string.kids_math_correct_msg)
                    val retryNoticeFmt = stringResource(R.string.kids_math_retry_fmt, correctAns)
                    Text(
                        text = stringResource(R.string.kids_math_score_fmt, score, streak),
                        style = MaterialTheme.typography.labelLarge,
                        color = cs.primary
                    )
                    Text(
                        text = stringResource(R.string.kids_math_question_fmt, promptExpr),
                        style = MaterialTheme.typography.headlineSmall,
                        color = cs.onSurface
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        options.forEach { opt ->
                            OutlinedButton(
                                onClick = {
                                    if (opt == correctAns) {
                                        score += 1
                                        streak += 1
                                        feedbackMsg = correctNotice
                                    } else {
                                        streak = 0
                                        feedbackMsg = retryNoticeFmt
                                    }
                                    questionIdx += 1
                                },
                                modifier = Modifier.defaultMinSize(minWidth = 68.dp, minHeight = 48.dp)
                            ) {
                                Text(opt.toString(), style = MaterialTheme.typography.titleMedium)
                            }
                        }
                    }
                    if (feedbackMsg.isNotBlank()) {
                        Text(feedbackMsg, style = MaterialTheme.typography.bodySmall, color = cs.primary)
                    }
                }
                "kids_reading" -> {
                    var page by rememberSaveable { mutableIntStateOf(0) }
                    val stories = listOf(
                        stringResource(R.string.kids_read_1_title) to stringResource(R.string.kids_read_1_body),
                        stringResource(R.string.kids_read_2_title) to stringResource(R.string.kids_read_2_body),
                        stringResource(R.string.kids_read_3_title) to stringResource(R.string.kids_read_3_body),
                        stringResource(R.string.kids_read_4_title) to stringResource(R.string.kids_read_4_body)
                    )
                    val safePage = page.coerceIn(0, stories.lastIndex)
                    val (storyTitle, storyBody) = stories[safePage]
                    Text(
                        text = stringResource(R.string.kids_read_page_fmt, safePage + 1, stories.size),
                        style = MaterialTheme.typography.labelMedium,
                        color = cs.primary
                    )
                    Text(storyTitle, style = MaterialTheme.typography.titleMedium, color = cs.onSurface)
                    Text(storyBody, style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            enabled = safePage > 0,
                            onClick = { page = (safePage - 1).coerceAtLeast(0) },
                            modifier = Modifier.weight(1f).defaultMinSize(minHeight = 46.dp)
                        ) { Text(stringResource(R.string.kids_read_prev)) }
                        Button(
                            onClick = { page = (safePage + 1) % stories.size },
                            modifier = Modifier.weight(1f).defaultMinSize(minHeight = 46.dp)
                        ) { Text(stringResource(R.string.kids_read_next)) }
                    }
                }
                else -> {
                    val isDarkTheme = LocalFocusExtras.current.isDark
                    val palette = remember(isDarkTheme) {
                        if (isDarkTheme) {
                            listOf(
                                Color(0xFF6ECF9A),
                                Color(0xFFF0B347),
                                Color(0xFF62B4E0),
                                Color(0xFFB893E6)
                            )
                        } else {
                            listOf(
                                Color(0xFF204A39),
                                Color(0xFFB27B29),
                                Color(0xFF2F637A),
                                Color(0xFF6B4C7A)
                            )
                        }
                    }
                    var selectedIdx by rememberSaveable { mutableIntStateOf(0) }
                    val selectedColorArgb = palette[selectedIdx.coerceIn(0, palette.lastIndex)].toArgb()
                    val strokes = remember { mutableStateListOf<SketchStroke>() }
                    var activeStrokePoints by remember { mutableStateOf<List<Offset>>(emptyList()) }
                    Text(stringResource(R.string.kids_sketch_hint), style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                    val sketchColorLabel = stringResource(R.string.modes_customize_color)
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                        palette.forEachIndexed { idx, swatch ->
                            val isSelected = idx == selectedIdx
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .semantics {
                                        contentDescription = "$sketchColorLabel ${idx + 1}"
                                        selected = isSelected
                                    }
                                    .clickable(role = Role.RadioButton) { selectedIdx = idx },
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(if (isSelected) 32.dp else 26.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(swatch)
                                        .then(
                                            if (isSelected) Modifier.border(2.dp, cs.onSurface, RoundedCornerShape(999.dp))
                                            else Modifier
                                        )
                                )
                            }
                        }
                    }
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(164.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(cs.surfaceVariant.copy(alpha = 0.45f))
                            .pointerInput(selectedColorArgb) {
                                detectDragGestures(
                                    onDragStart = { start ->
                                        activeStrokePoints = listOf(start)
                                    },
                                    onDrag = { change, _ ->
                                        change.consume()
                                        activeStrokePoints = activeStrokePoints + change.position
                                    },
                                    onDragEnd = {
                                        if (activeStrokePoints.size >= 2) {
                                            strokes.add(SketchStroke(selectedColorArgb, activeStrokePoints))
                                        }
                                        activeStrokePoints = emptyList()
                                    },
                                    onDragCancel = {
                                        activeStrokePoints = emptyList()
                                    }
                                )
                            }
                    ) {
                        fun drawPoly(color: Color, pts: List<Offset>) {
                            if (pts.size < 2) return
                            val path = Path().apply {
                                moveTo(pts.first().x, pts.first().y)
                                for (i in 1 until pts.size) {
                                    lineTo(pts[i].x, pts[i].y)
                                }
                            }
                            drawPath(
                                path = path,
                                color = color,
                                style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                            )
                        }
                        strokes.forEach { st -> drawPoly(Color(st.colorArgb), st.points) }
                        drawPoly(Color(selectedColorArgb), activeStrokePoints)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            enabled = strokes.isNotEmpty(),
                            onClick = { if (strokes.isNotEmpty()) strokes.removeAt(strokes.lastIndex) },
                            modifier = Modifier.weight(1f).defaultMinSize(minHeight = 46.dp)
                        ) { Text(stringResource(R.string.kids_sketch_undo)) }
                        OutlinedButton(
                            enabled = strokes.isNotEmpty(),
                            onClick = { strokes.clear() },
                            modifier = Modifier.weight(1f).defaultMinSize(minHeight = 46.dp)
                        ) { Text(stringResource(R.string.kids_sketch_clear)) }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun ParentAreaContent(
    store: Store,
    snap: StoreSnapshot,
    apps: List<InstalledAppInfo>,
    permitted: Boolean,
    usageAllowed: Boolean,
    parentAuth: ParentAuthController,
    onNotice: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val parentConfig = snap.parentConfig
    var authTick by remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }
    val unlocked = parentAuth.isUnlocked(snap.parentPinSet, parentConfig.kidsModeActive, authTick)
    var showPinPrompt by remember { mutableStateOf(false) }
    var pendingSensitiveAction by remember { mutableStateOf<ParentSensitiveAction?>(null) }
    var showSetupPin by remember { mutableStateOf(false) }
    var pinChangeRequested by remember { mutableStateOf(false) }
    var showRemovePinConfirm by remember { mutableStateOf(false) }
    var newRecoveryDisplay by remember { mutableStateOf<String?>(null) }
    var showSchoolPicker by remember { mutableStateOf(false) }
    var showBedtimePicker by remember { mutableStateOf(false) }
    var showApprovedPicker by remember { mutableStateOf(false) }
    var showTempPassPicker by remember { mutableStateOf(false) }

    fun touchUnlock() {
        parentAuth.touch(snap.parentPinSet, parentConfig.kidsModeActive)
        authTick = SystemClock.elapsedRealtime()
    }

    LaunchedEffect(unlocked, snap.parentPinSet, parentConfig.kidsModeActive) {
        while (unlocked && snap.parentPinSet) {
            delay(5_000L)
            authTick = SystemClock.elapsedRealtime()
            if (!parentAuth.isUnlocked(snap.parentPinSet, parentConfig.kidsModeActive, authTick)) {
                break
            }
        }
    }

    val strongBioAvailable = remember {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return@remember false
        val bm = context.getSystemService(BiometricManager::class.java)
        bm?.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG) ==
            BiometricManager.BIOMETRIC_SUCCESS
    }

    val appMap = remember(apps) { apps.associateBy { it.pkg } }
    val extras = LocalFocusExtras.current

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        BotanicalCard(containerColor = extras.honeyTint) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Shield, contentDescription = null, tint = extras.honeyInk)
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.parent_area_title), style = MaterialTheme.typography.titleMedium, color = extras.honeyInk)
            }
            Text(stringResource(R.string.parent_pin_disclaimer), style = MaterialTheme.typography.bodySmall, color = extras.honeyInk.copy(alpha = 0.85f))
            if (snap.parentPinSet && !unlocked) {
                Button(
                    onClick = { showPinPrompt = true },
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp)
                ) {
                    Text(stringResource(R.string.parent_pin_enter))
                }
            }
        }

        if (!snap.parentPinSet || unlocked) {
            BotanicalCard {
                Text(stringResource(R.string.parent_age_title), style = MaterialTheme.typography.titleMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        UserAgeContext.UNKNOWN to stringResource(R.string.parent_age_unknown),
                        UserAgeContext.UNDER_18 to stringResource(R.string.parent_age_under18),
                        UserAgeContext.ADULT_18_PLUS to stringResource(R.string.parent_age_adult)
                    ).forEach { (ctx, label) ->
                        FilterChip(
                            selected = parentConfig.ageContext == ctx,
                            onClick = {
                                touchUnlock()
                                store.updateParentConfigAsync { it.copy(ageContext = ctx) }
                                onNotice(context.getString(R.string.parent_age_set_fmt, label))
                            },
                            label = { Text(label) }
                        )
                    }
                }
            }

            BotanicalCard {
                Text(stringResource(R.string.parent_lock_recovery_title), style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = {
                            touchUnlock()
                            if (snap.parentPinSet && parentAuth.requiresFreshReauth(true, ParentSensitiveAction.CHANGE_PIN)) {
                                pendingSensitiveAction = ParentSensitiveAction.CHANGE_PIN
                            } else {
                                pinChangeRequested = false
                                showSetupPin = true
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(stringResource(if (snap.parentPinSet) R.string.parent_pin_change else R.string.parent_pin_setup))
                    }
                    if (snap.parentPinSet && unlocked) {
                        OutlinedButton(
                            onClick = {
                                parentAuth.lock()
                                authTick = SystemClock.elapsedRealtime()
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text(stringResource(R.string.parent_lock_area_btn)) }
                    }
                }
                if (snap.parentPinSet && unlocked) {
                    TextButton(
                        onClick = {
                            touchUnlock()
                            if (parentConfig.kidsModeActive) {
                                onNotice(context.getString(R.string.parent_pin_remove_kids_error))
                            } else if (parentAuth.requiresFreshReauth(true, ParentSensitiveAction.REMOVE_PIN)) {
                                pendingSensitiveAction = ParentSensitiveAction.REMOVE_PIN
                            } else {
                                showRemovePinConfirm = true
                            }
                        }
                    ) {
                        Text(stringResource(R.string.parent_pin_remove), color = MaterialTheme.colorScheme.error)
                    }
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    AccessibleSwitchRow(
                        label = stringResource(R.string.parent_pin_biometric),
                        subtitle = if (strongBioAvailable) stringResource(R.string.parent_biometric_disclosure)
                        else stringResource(R.string.parent_biometric_unavailable),
                        checked = parentConfig.biometricEnabled && strongBioAvailable
                    ) { enabled ->
                        touchUnlock()
                        if (!strongBioAvailable && enabled) {
                            onNotice(context.getString(R.string.parent_biometric_unavailable))
                        } else {
                            store.updateParentConfigAsync { it.copy(biometricEnabled = enabled) }
                        }
                    }
                } else {
                    Text(
                        text = stringResource(R.string.parent_biometric_unavailable),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                AccessibleSwitchRow(
                    label = stringResource(R.string.mode_kids_title),
                    subtitle = stringResource(R.string.kids_subhead),
                    checked = parentConfig.kidsModeActive
                ) { active ->
                    touchUnlock()
                    if (active && !snap.parentPinSet) {
                        pinChangeRequested = false
                        showSetupPin = true
                        onNotice(context.getString(R.string.parent_pin_required_notice))
                    } else {
                        if (active) {
                            parentAuth.lock()
                            authTick = SystemClock.elapsedRealtime()
                        }
                        store.updateParentConfigAsync { it.copy(kidsModeActive = active) }
                    }
                }
            }

            BotanicalCard {
                Text(stringResource(R.string.parent_yt_kids_guide_title), style = MaterialTheme.typography.titleMedium)
                Text(stringResource(R.string.parent_yt_kids_guide_body), style = MaterialTheme.typography.bodySmall)
                Surface(shape = RoundedCornerShape(14.dp), color = extras.skyTint) {
                    Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(stringResource(R.string.kids_yt_checklist_1), style = MaterialTheme.typography.bodySmall, color = extras.skyInk)
                        Text(stringResource(R.string.kids_yt_checklist_2), style = MaterialTheme.typography.bodySmall, color = extras.skyInk)
                        Text(stringResource(R.string.kids_yt_checklist_3), style = MaterialTheme.typography.bodySmall, color = extras.skyInk)
                    }
                }
                AccessibleSwitchRow(stringResource(R.string.parent_yt_kids_allow), parentConfig.allowYouTubeKids) { enabled ->
                    touchUnlock()
                    store.updateParentConfigAsync { it.copy(allowYouTubeKids = enabled) }
                }
                AccessibleSwitchRow(stringResource(R.string.parent_yt_kids_reviewed), parentConfig.youtubeKidsGuidedDone) { done ->
                    touchUnlock()
                    store.updateParentConfigAsync { it.copy(youtubeKidsGuidedDone = done) }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = {
                            touchUnlock()
                            val launch = context.packageManager.getLaunchIntentForPackage(YOUTUBE_KIDS_PKG)?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                ?: Intent(Intent.ACTION_VIEW, "https://play.google.com/store/apps/details?id=$YOUTUBE_KIDS_PKG".toUri())
                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            runCatching { context.startActivity(launch) }
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text(stringResource(R.string.kids_yt_kids_title)) }
                    OutlinedButton(
                        onClick = {
                            touchUnlock()
                            val launch = context.packageManager.getLaunchIntentForPackage(FAMILY_LINK_PKG)?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                ?: Intent(Intent.ACTION_VIEW, "https://play.google.com/store/apps/details?id=$FAMILY_LINK_PKG".toUri())
                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            runCatching { context.startActivity(launch) }
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text(stringResource(R.string.kids_family_link_title)) }
                }
            }

            BotanicalCard {
                Text(stringResource(R.string.parent_controls_title), style = MaterialTheme.typography.titleMedium)
                AccessibleSwitchRow(stringResource(R.string.parent_restrict_browser), parentConfig.restrictBrowser) { v ->
                    touchUnlock()
                    store.updateParentConfigAsync { it.copy(restrictBrowser = v) }
                }
                AccessibleSwitchRow(stringResource(R.string.parent_safe_browsing), parentConfig.safeBrowsing) { v ->
                    touchUnlock()
                    store.updateParentConfigAsync { it.copy(safeBrowsing = v) }
                }
                val schoolStartStr = "%02d:%02d".format(parentConfig.schoolStartMin / 60, parentConfig.schoolStartMin % 60)
                val schoolEndStr = "%02d:%02d".format(parentConfig.schoolEndMin / 60, parentConfig.schoolEndMin % 60)
                val schoolDaysLabel = DayOfWeek.entries
                    .filterIndexed { i, _ -> (parentConfig.schoolDaysMask and (1 shl i)) != 0 }
                    .joinToString(", ") { it.getDisplayName(TextStyle.SHORT, Locale.getDefault()) }
                AccessibleSwitchRow(
                    label = stringResource(R.string.parent_school_schedule_fmt, schoolStartStr, schoolEndStr),
                    subtitle = schoolDaysLabel,
                    checked = parentConfig.schoolEnabled
                ) { v ->
                    touchUnlock()
                    store.updateParentConfigAsync { it.copy(schoolEnabled = v) }
                }
                OutlinedButton(
                    onClick = {
                        touchUnlock()
                        showSchoolPicker = true
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(stringResource(R.string.parent_school_config_btn))
                }
                val bedStartStr = "%02d:%02d".format(parentConfig.bedtimeStartMin / 60, parentConfig.bedtimeStartMin % 60)
                val bedEndStr = "%02d:%02d".format(parentConfig.bedtimeEndMin / 60, parentConfig.bedtimeEndMin % 60)
                val bedDaysLabel = DayOfWeek.entries
                    .filterIndexed { i, _ -> (parentConfig.bedtimeDaysMask and (1 shl i)) != 0 }
                    .joinToString(", ") { it.getDisplayName(TextStyle.SHORT, Locale.getDefault()) }
                AccessibleSwitchRow(
                    label = stringResource(R.string.parent_bedtime_schedule_fmt, bedStartStr, bedEndStr),
                    subtitle = bedDaysLabel,
                    checked = parentConfig.bedtimeEnabled
                ) { v ->
                    touchUnlock()
                    store.updateParentConfigAsync { it.copy(bedtimeEnabled = v) }
                }
                OutlinedButton(
                    onClick = {
                        touchUnlock()
                        showBedtimePicker = true
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(stringResource(R.string.parent_bedtime_config_btn))
                }
                val okLabel = stringResource(R.string.parent_health_ok)
                val offLabel = stringResource(R.string.parent_health_off)
                val interruptedLabel = stringResource(R.string.parent_health_interrupted)
                val shieldBound by AppRuntimeState.isAccessibilityBoundFlow.collectAsState()
                val shieldInterrupted by AppRuntimeState.isAccessibilityInterruptedFlow.collectAsState()
                val accessLabel = when {
                    !permitted -> offLabel
                    !shieldBound || shieldInterrupted -> interruptedLabel
                    else -> okLabel
                }
                Text(
                    text = stringResource(
                        R.string.parent_health_fmt,
                        accessLabel,
                        if (usageAllowed) okLabel else offLabel
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            BotanicalCard {
                Text(stringResource(R.string.parent_checklist_title), style = MaterialTheme.typography.titleMedium)
                Text(
                    text = stringResource(R.string.parent_checklist_body),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            BotanicalCard {
                Text(stringResource(R.string.parent_approved_apps_fmt, parentConfig.approvedApps.size), style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = {
                            touchUnlock()
                            showApprovedPicker = true
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(stringResource(R.string.parent_manage_approved_apps, parentConfig.approvedApps.size, apps.size))
                    }
                }
                OutlinedButton(
                    onClick = {
                        touchUnlock()
                        showTempPassPicker = true
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(stringResource(R.string.parent_grant_temp_pass))
                }

                val approvedList = remember(parentConfig.approvedApps, context.packageName) {
                    parentConfig.approvedApps.filter { it != context.packageName }.sorted()
                }
                approvedList.forEach { pkg ->
                    val label = appMap[pkg]?.label ?: when (pkg) {
                        YOUTUBE_KIDS_PKG -> stringResource(R.string.kids_yt_kids_title)
                        FAMILY_LINK_PKG -> stringResource(R.string.kids_family_link_title)
                        else -> pkg
                    }
                    val cap = parentConfig.appLimitsMin[pkg] ?: 0
                    Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = label,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (cap > 0) stringResource(R.string.focus_min_short_fmt, cap) else stringResource(R.string.parent_no_cap),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            TextButton(
                                onClick = {
                                    touchUnlock()
                                    store.updateParentConfigAsync { pc -> pc.copy(approvedApps = pc.approvedApps - pkg) }
                                }
                            ) {
                                Text(
                                    text = stringResource(R.string.delete),
                                    color = MaterialTheme.colorScheme.error,
                                    softWrap = false,
                                    maxLines = 1
                                )
                            }
                        }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(
                                0 to stringResource(R.string.parent_no_cap),
                                15 to stringResource(R.string.focus_min_short_fmt, 15),
                                30 to stringResource(R.string.focus_min_short_fmt, 30),
                                60 to stringResource(R.string.focus_min_short_fmt, 60)
                            ).forEach { (m, l) ->
                                FilterChip(
                                    selected = cap == m,
                                    onClick = {
                                        touchUnlock()
                                        store.updateParentConfigAsync { pc ->
                                            val nextMap = pc.appLimitsMin.toMutableMap()
                                            if (m <= 0) nextMap.remove(pkg) else nextMap[pkg] = m
                                            pc.copy(appLimitsMin = nextMap)
                                        }
                                    },
                                    label = { Text(l) }
                                )
                            }
                            if (pkg != YOUTUBE_KIDS_PKG) {
                                FilterChip(
                                    selected = false,
                                    onClick = {
                                        touchUnlock()
                                        store.grantParentExceptionAsync(pkg, 15)
                                        onNotice(context.getString(R.string.parent_exception_granted_fmt, label))
                                    },
                                    label = { Text(stringResource(R.string.parent_plus_15m_pass)) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showApprovedPicker) {
        SearchableAppPickerDialog(
            title = stringResource(R.string.parent_approved_apps_fmt, parentConfig.approvedApps.size),
            apps = apps,
            selectedPackages = parentConfig.approvedApps,
            onTogglePackage = { pkg ->
                touchUnlock()
                store.updateParentConfigAsync { pc ->
                    val nextSet = if (pkg in pc.approvedApps) pc.approvedApps - pkg else pc.approvedApps + pkg
                    pc.copy(approvedApps = nextSet)
                }
            },
            onDismiss = { showApprovedPicker = false }
        )
    }

    if (showTempPassPicker) {
        val eligibleApps = remember(apps) { apps.filter { it.pkg != YOUTUBE_KIDS_PKG } }
        SearchableAppPickerDialog(
            title = stringResource(R.string.parent_grant_temp_pass),
            apps = eligibleApps,
            selectedPackages = emptySet(),
            singleSelect = true,
            onTogglePackage = { pkg ->
                if (pkg == YOUTUBE_KIDS_PKG) return@SearchableAppPickerDialog
                touchUnlock()
                val label = appMap[pkg]?.label ?: pkg
                store.grantParentExceptionAsync(pkg, 15)
                onNotice(context.getString(R.string.parent_exception_granted_fmt, label))
            },
            onDismiss = { showTempPassPicker = false }
        )
    }

    if (showPinPrompt) {
        ParentPinDialog(
            store = store,
            biometricAllowed = parentConfig.biometricEnabled,
            onDismiss = { showPinPrompt = false },
            onAuthenticated = {
                parentAuth.markUnlocked()
                authTick = SystemClock.elapsedRealtime()
                showPinPrompt = false
            },
            onResetSessionInvalidate = {
                parentAuth.lock()
                authTick = SystemClock.elapsedRealtime()
            }
        )
    }

    pendingSensitiveAction?.let { action ->
        ParentPinDialog(
            store = store,
            biometricAllowed = parentConfig.biometricEnabled,
            onDismiss = { pendingSensitiveAction = null },
            onAuthenticated = {
                pendingSensitiveAction = null
                when (action) {
                    ParentSensitiveAction.CHANGE_PIN -> {
                        pinChangeRequested = true
                        showSetupPin = true
                    }
                    ParentSensitiveAction.REMOVE_PIN -> {
                        showRemovePinConfirm = true
                    }
                    else -> Unit
                }
            },
            onResetSessionInvalidate = {
                parentAuth.lock()
                authTick = SystemClock.elapsedRealtime()
            }
        )
    }

    if (showSetupPin) {
        SetupPinDialog(
            onDismiss = {
                showSetupPin = false
                pinChangeRequested = false
            },
            onConfirmPin = { pin ->
                val wasChangingPin = pinChangeRequested
                scope.launch {
                    val recovery = withContext(Dispatchers.Default) { store.vault.setParentPin(pin) }
                    if (recovery != null) {
                        newRecoveryDisplay = recovery
                        showSetupPin = false
                        pinChangeRequested = false
                        if (wasChangingPin) {
                            parentAuth.lock()
                        } else {
                            parentAuth.markUnlocked()
                        }
                        authTick = SystemClock.elapsedRealtime()
                        store.refreshSnapshotAsync()
                    } else {
                        onNotice(context.getString(R.string.parent_pin_invalid_digits))
                    }
                }
            }
        )
    }

    if (showRemovePinConfirm) {
        AlertDialog(
            onDismissRequest = { showRemovePinConfirm = false },
            title = { Text(stringResource(R.string.parent_pin_remove_confirm_title)) },
            text = { Text(stringResource(R.string.parent_pin_remove_confirm_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showRemovePinConfirm = false
                        scope.launch {
                            withContext(Dispatchers.IO) { store.vault.clearParentPin() }
                            store.updateParentConfigAsync { it.copy(kidsModeActive = false, biometricEnabled = false) }
                            parentAuth.lock()
                            authTick = SystemClock.elapsedRealtime()
                            onNotice(context.getString(R.string.parent_pin_removed_notice))
                        }
                    }
                ) { Text(stringResource(R.string.parent_pin_remove), color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { showRemovePinConfirm = false }) { Text(stringResource(R.string.cancel)) }
            }
        )
    }

    newRecoveryDisplay?.let { rec ->
        RecoveryBackupDialog(
            code = rec,
            isRotated = false,
            strongBiometricAvailable = strongBioAvailable,
            showBiometricOptIn = !parentConfig.biometricEnabled && strongBioAvailable,
            onCopyCode = {
                copySensitiveClip(context, "MindWillow Parent Recovery", rec)
                onNotice(context.getString(R.string.parent_recovery_copied))
            },
            onConfirmSaved = { enableBiometric ->
                if (RecoveryBackupPolicy.canEnrollBiometricOnPinSetup(strongBioAvailable, enableBiometric)) {
                    store.updateParentConfigAsync { it.copy(biometricEnabled = true) }
                }
                newRecoveryDisplay = null
            }
        )
    }

    if (showSchoolPicker) {
        SimpleRangeDialog(
            title = stringResource(R.string.parent_school_dialog_title),
            initStart = parentConfig.schoolStartMin,
            initEnd = parentConfig.schoolEndMin,
            initDaysMask = parentConfig.schoolDaysMask,
            onDismiss = { showSchoolPicker = false },
            onConfirm = { s, e, days ->
                touchUnlock()
                store.updateParentConfigAsync {
                    it.copy(schoolStartMin = s, schoolEndMin = e, schoolDaysMask = days, schoolEnabled = true)
                }
                showSchoolPicker = false
            }
        )
    }

    if (showBedtimePicker) {
        SimpleRangeDialog(
            title = stringResource(R.string.parent_bedtime_dialog_title),
            initStart = parentConfig.bedtimeStartMin,
            initEnd = parentConfig.bedtimeEndMin,
            initDaysMask = parentConfig.bedtimeDaysMask,
            onDismiss = { showBedtimePicker = false },
            onConfirm = { s, e, days ->
                touchUnlock()
                store.updateParentConfigAsync {
                    it.copy(bedtimeStartMin = s, bedtimeEndMin = e, bedtimeDaysMask = days, bedtimeEnabled = true)
                }
                showBedtimePicker = false
            }
        )
    }
}

@Composable
fun ParentPinDialog(
    store: Store,
    biometricAllowed: Boolean,
    onDismiss: () -> Unit,
    onAuthenticated: () -> Unit,
    onResetSessionInvalidate: () -> Unit = {}
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val scope = rememberCoroutineScope()
    var pinInput by remember { mutableStateOf("") }
    var recoveryMode by remember { mutableStateOf(false) }
    var recoveryCodeInput by remember { mutableStateOf("") }
    var newPinInput by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf("") }
    var checking by remember { mutableStateOf(false) }
    var lockoutSecs by remember { mutableLongStateOf(0L) }
    var canAttemptBioLockout by remember { mutableStateOf(false) }
    var rotatedRecoveryToConfirm by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        val (secs, bioOk) = withContext(Dispatchers.IO) {
            store.vault.currentPinLockoutRemainingSeconds() to store.vault.canAttemptBiometric()
        }
        lockoutSecs = secs
        canAttemptBioLockout = bioOk
    }

    rotatedRecoveryToConfirm?.let { rotatedCode ->
        RecoveryBackupDialog(
            code = rotatedCode,
            isRotated = true,
            strongBiometricAvailable = false,
            showBiometricOptIn = false,
            onCopyCode = {
                copySensitiveClip(context, "MindWillow Parent Recovery", rotatedCode)
            },
            onConfirmSaved = {
                rotatedRecoveryToConfirm = null
                onAuthenticated()
            }
        )
        return
    }

    val canUseBio = remember(biometricAllowed) {
        if (!biometricAllowed || Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return@remember false
        val bm = context.getSystemService(BiometricManager::class.java)
        bm?.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG) ==
            BiometricManager.BIOMETRIC_SUCCESS
    }
    val canAttemptBioNow = canUseBio && lockoutSecs == 0L && canAttemptBioLockout

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (recoveryMode) stringResource(R.string.parent_pin_forgot) else stringResource(R.string.parent_pin_enter)) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 380.dp)
                    .imePadding()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (!recoveryMode) {
                    OutlinedTextField(
                        value = pinInput,
                        onValueChange = { if (it.length <= 8 && it.all(Char::isDigit)) pinInput = it },
                        label = { Text(stringResource(R.string.parent_pin_hint)) },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (canUseBio && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        val promptTitle = stringResource(R.string.parent_bio_prompt_title)
                        val promptNeg = stringResource(R.string.parent_bio_prompt_neg)
                        OutlinedButton(
                            enabled = canAttemptBioNow,
                            onClick = {
                                scope.launch {
                                    val (bioAllowedNow, curLockout) = withContext(Dispatchers.IO) {
                                        store.vault.canAttemptBiometric() to store.vault.currentPinLockoutRemainingSeconds()
                                    }
                                    if (!bioAllowedNow) {
                                        lockoutSecs = curLockout
                                        canAttemptBioLockout = false
                                        errorMsg = context.getString(R.string.parent_bio_locked_out)
                                        return@launch
                                    }
                                    val prompt = BiometricPrompt.Builder(context)
                                        .setTitle(promptTitle)
                                        .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG)
                                        .setNegativeButton(promptNeg, ContextCompat.getMainExecutor(context)) { _, _ -> }
                                        .build()
                                    prompt.authenticate(
                                        CancellationSignal(),
                                        ContextCompat.getMainExecutor(context),
                                        object : BiometricPrompt.AuthenticationCallback() {
                                            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult?) {
                                                scope.launch {
                                                    val stillAllowed = withContext(Dispatchers.IO) { store.vault.canAttemptBiometric() }
                                                    if (stillAllowed) {
                                                        onAuthenticated()
                                                    } else {
                                                        errorMsg = context.getString(R.string.parent_bio_locked_out)
                                                    }
                                                }
                                            }
                                            override fun onAuthenticationError(errorCode: Int, errString: CharSequence?) {
                                                errorMsg = errString?.toString().orEmpty()
                                            }
                                        }
                                    )
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text(stringResource(R.string.parent_pin_biometric)) }
                        if (!canAttemptBioNow && lockoutSecs > 0L) {
                            Text(
                                text = stringResource(R.string.parent_bio_locked_out),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                    TextButton(onClick = { recoveryMode = true; errorMsg = "" }) {
                        Text(stringResource(R.string.parent_pin_forgot))
                    }
                } else {
                    Text(
                        text = stringResource(R.string.parent_recovery_reset_instructions),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = recoveryCodeInput,
                        onValueChange = { recoveryCodeInput = it },
                        label = { Text(stringResource(R.string.parent_recovery_code_hint)) },
                        keyboardOptions = KeyboardOptions(
                            autoCorrectEnabled = false,
                            capitalization = KeyboardCapitalization.Characters,
                            keyboardType = KeyboardType.Ascii
                        ),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = newPinInput,
                        onValueChange = { if (it.length <= 8 && it.all(Char::isDigit)) newPinInput = it },
                        label = { Text(stringResource(R.string.parent_new_pin_hint)) },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    TextButton(onClick = { recoveryMode = false; errorMsg = "" }) {
                        Text(stringResource(R.string.parent_pin_enter))
                    }
                }
                if (errorMsg.isNotBlank()) {
                    Text(errorMsg, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !checking,
                onClick = {
                    if (checking) return@Button
                    checking = true
                    scope.launch {
                        try {
                            if (!recoveryMode) {
                                val res = withContext(Dispatchers.Default) { store.vault.verifyParentPin(pinInput) }
                                when (res) {
                                    PinVerifyResult.Success, PinVerifyResult.NotConfigured -> onAuthenticated()
                                    is PinVerifyResult.Wrong -> {
                                        pinInput = ""
                                        lockoutSecs = withContext(Dispatchers.Default) { store.vault.currentPinLockoutRemainingSeconds() }
                                        errorMsg = resources.getQuantityString(
                                            R.plurals.parent_pin_wrong_fmt,
                                            res.attemptsRemaining,
                                            res.attemptsRemaining
                                        )
                                    }
                                    is PinVerifyResult.LockedOut -> {
                                        pinInput = ""
                                        lockoutSecs = res.remainingSeconds
                                        errorMsg = context.getString(R.string.parent_pin_locked_fmt, res.remainingSeconds)
                                    }
                                    PinVerifyResult.VaultError -> {
                                        errorMsg = context.getString(R.string.parent_pin_vault_error)
                                    }
                                }
                            } else {
                                val (res, rotatedCode) = withContext(Dispatchers.Default) {
                                    store.vault.resetPinWithRecovery(recoveryCodeInput, newPinInput)
                                }
                                when (res) {
                                    PinVerifyResult.Success -> {
                                        pinInput = ""
                                        recoveryCodeInput = ""
                                        newPinInput = ""
                                        errorMsg = ""
                                        onResetSessionInvalidate()
                                        if (rotatedCode != null) {
                                            rotatedRecoveryToConfirm = rotatedCode
                                        } else {
                                            onAuthenticated()
                                        }
                                    }
                                    is PinVerifyResult.LockedOut -> {
                                        lockoutSecs = res.remainingSeconds
                                        errorMsg = context.getString(R.string.parent_pin_locked_fmt, res.remainingSeconds)
                                    }
                                    PinVerifyResult.VaultError -> {
                                        errorMsg = context.getString(R.string.parent_pin_vault_error)
                                    }
                                    else -> errorMsg = context.getString(R.string.parent_recovery_invalid)
                                }
                            }
                        } finally {
                            checking = false
                        }
                    }
                }
            ) { Text(stringResource(R.string.parent_pin_unlock)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        }
    )
}

@Composable
private fun RecoveryBackupDialog(
    code: String,
    isRotated: Boolean,
    strongBiometricAvailable: Boolean,
    showBiometricOptIn: Boolean,
    onCopyCode: () -> Unit,
    onConfirmSaved: (enableBiometric: Boolean) -> Unit
) {
    var lastFourInput by remember(code) { mutableStateOf("") }
    var ackChecked by remember(code) { mutableStateOf(false) }
    var copiedFeedback by remember(code) { mutableStateOf(false) }
    var optInBiometric by remember(code) { mutableStateOf(false) }

    val expectedLast4 = remember(code) { RecoveryBackupPolicy.lastFourCharacters(code) }
    val normalizedLast4 = RecoveryBackupPolicy.normalizeCode(lastFourInput)
    val last4Mismatch = normalizedLast4.length == 4 && normalizedLast4 != expectedLast4
    val canConfirm = normalizedLast4.length == 4 &&
        RecoveryBackupPolicy.isBackupAcknowledged(code, ackChecked, lastFourInput)

    AlertDialog(
        onDismissRequest = {},
        properties = DialogProperties(
            dismissOnBackPress = false,
            dismissOnClickOutside = false
        ),
        title = {
            Text(
                stringResource(
                    if (isRotated) R.string.parent_recovery_rotated_title
                    else R.string.parent_recovery_save_title
                )
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .imePadding()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = stringResource(
                        if (isRotated) R.string.parent_recovery_rotated_desc
                        else R.string.parent_recovery_save_desc
                    ),
                    style = MaterialTheme.typography.bodySmall
                )
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    SelectionContainer {
                        Text(
                            text = code,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                        )
                    }
                }
                OutlinedButton(
                    onClick = {
                        copiedFeedback = true
                        onCopyCode()
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(stringResource(R.string.access_copy))
                }
                if (copiedFeedback) {
                    Text(
                        text = stringResource(R.string.parent_recovery_copied),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Text(
                    text = stringResource(R.string.parent_recovery_instructions),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = lastFourInput,
                    onValueChange = { lastFourInput = RecoveryBackupPolicy.normalizeCode(it).take(4) },
                    label = { Text(stringResource(R.string.parent_recovery_last4_hint)) },
                    keyboardOptions = KeyboardOptions(
                        autoCorrectEnabled = false,
                        capitalization = KeyboardCapitalization.Characters,
                        keyboardType = KeyboardType.Ascii
                    ),
                    singleLine = true,
                    isError = last4Mismatch,
                    supportingText = if (last4Mismatch) {
                        { Text(stringResource(R.string.parent_recovery_last4_mismatch)) }
                    } else {
                        null
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { ackChecked = !ackChecked },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = ackChecked,
                        onCheckedChange = { ackChecked = it }
                    )
                    Text(
                        text = stringResource(R.string.parent_recovery_ack_checkbox),
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f)
                    )
                }
                if (showBiometricOptIn && strongBiometricAvailable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    AccessibleSwitchRow(
                        label = stringResource(R.string.parent_pin_biometric),
                        subtitle = stringResource(R.string.parent_biometric_disclosure),
                        checked = optInBiometric,
                        onCheckedChange = { optInBiometric = it }
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirmSaved(optInBiometric) },
                enabled = canConfirm
            ) {
                Text(stringResource(R.string.ok))
            }
        }
    )
}

@Composable
private fun SetupPinDialog(
    onDismiss: () -> Unit,
    onConfirmPin: (String) -> Unit
) {
    var pin1 by remember { mutableStateOf("") }
    var pin2 by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.parent_pin_setup)) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp)
                    .imePadding()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(stringResource(R.string.parent_pin_disclaimer), style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(
                    value = pin1,
                    onValueChange = { if (it.length <= 8 && it.all(Char::isDigit)) pin1 = it },
                    label = { Text(stringResource(R.string.parent_pin_hint)) },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = pin2,
                    onValueChange = { if (it.length <= 8 && it.all(Char::isDigit)) pin2 = it },
                    label = { Text(stringResource(R.string.parent_confirm_pin_hint)) },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirmPin(pin1) },
                enabled = pin1.length in 4..8 && pin1 == pin2
            ) { Text(stringResource(R.string.ok)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun SimpleRangeDialog(
    title: String,
    initStart: Int,
    initEnd: Int,
    initDaysMask: Int,
    onDismiss: () -> Unit,
    onConfirm: (Int, Int, Int) -> Unit
) {
    val context = LocalContext.current
    var pickingStart by remember { mutableStateOf(true) }
    val startPicker = rememberTimePickerState(initStart / 60, initStart % 60, is24Hour = true)
    val endPicker = rememberTimePickerState(initEnd / 60, initEnd % 60, is24Hour = true)
    var daysMask by remember { mutableIntStateOf(if (initDaysMask == 0) 127 else initDaysMask) }
    var errorMsg by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    DayOfWeek.entries.forEachIndexed { idx, dow ->
                        FilterChip(
                            selected = (daysMask and (1 shl idx)) != 0,
                            onClick = {
                                daysMask = daysMask xor (1 shl idx)
                                errorMsg = ""
                            },
                            label = { Text(dow.getDisplayName(TextStyle.SHORT, Locale.getDefault())) }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = pickingStart,
                        onClick = { pickingStart = true; errorMsg = "" },
                        label = {
                            Text(
                                stringResource(
                                    R.string.time_start_prefix,
                                    "%02d:%02d".format(startPicker.hour, startPicker.minute)
                                )
                            )
                        }
                    )
                    FilterChip(
                        selected = !pickingStart,
                        onClick = { pickingStart = false; errorMsg = "" },
                        label = {
                            Text(
                                stringResource(
                                    R.string.time_end_prefix,
                                    "%02d:%02d".format(endPicker.hour, endPicker.minute)
                                )
                            )
                        }
                    )
                }
                if (pickingStart) TimePicker(state = startPicker) else TimePicker(state = endPicker)
                if (errorMsg.isNotBlank()) {
                    Text(errorMsg, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val s = startPicker.hour * 60 + startPicker.minute
                    val e = endPicker.hour * 60 + endPicker.minute
                    if (s == e || daysMask == 0) {
                        errorMsg = context.getString(R.string.time_equal_error)
                    } else {
                        onConfirm(s, e, daysMask)
                    }
                }
            ) { Text(stringResource(R.string.ok)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        }
    )
}

internal fun copySensitiveClip(context: Context, label: String, secret: String) {
    val cm = context.getSystemService(ClipboardManager::class.java) ?: return
    val clip = ClipData.newPlainText(label, secret).apply {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            description.extras = PersistableBundle().apply {
                putBoolean(ClipDescription.EXTRA_IS_SENSITIVE, true)
            }
        }
    }
    cm.setPrimaryClip(clip)
}
