package com.stillfocus.app.ui.components

import android.content.Context
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import com.stillfocus.app.InstalledAppInfo
import com.stillfocus.app.LocaleHelper
import com.stillfocus.core.ModeCategory
import com.stillfocus.core.ModeConfig
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.stillfocus.app.PendingSpend
import com.stillfocus.app.R
import com.stillfocus.core.GardenSummary
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun BotanicalCard(
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = containerColor,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
        tonalElevation = 1.dp
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            content = content
        )
    }
}

@Composable
fun StatTile(
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.semantics(mergeDescendants = true) {},
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun AccessibleSwitchRow(
    label: String,
    checked: Boolean,
    subtitle: String? = null,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .toggleable(
                value = checked,
                role = Role.Switch,
                onValueChange = onCheckedChange
            )
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            Text(label, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
            if (!subtitle.isNullOrBlank()) {
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Switch(checked = checked, onCheckedChange = null)
    }
}

@Composable
fun ChoiceDropdownRow(
    label: String,
    value: String,
    options: List<String>,
    onSelect: (String) -> Unit
) {
    var open by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .clickable { open = true }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        Box {
            OutlinedButton(onClick = { open = true }) {
                Text(value)
                Spacer(Modifier.width(4.dp))
                Icon(Icons.Default.ArrowDropDown, contentDescription = null)
            }
            DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
                options.forEach { opt ->
                    DropdownMenuItem(
                        text = { Text(opt) },
                        onClick = {
                            onSelect(opt)
                            open = false
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun RecoveryBanner(
    pending: PendingSpend,
    onResume: () -> Unit,
    onRefund: () -> Unit
) {
    BotanicalCard(containerColor = MaterialTheme.colorScheme.primaryContainer) {
        Text(
            text = stringResource(R.string.recovery_title),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onPrimaryContainer
        )
        Text(
            text = stringResource(R.string.recovery_desc_fmt, pending.minutes, pending.subject),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onPrimaryContainer
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(onClick = onResume) {
                Text(stringResource(R.string.recovery_resume))
            }
            TextButton(onClick = onRefund) {
                Text(stringResource(R.string.recovery_refund))
            }
        }
    }
}

@Composable
fun FocusRing(
    progress: Float,
    isRunning: Boolean,
    isBreak: Boolean,
    reduceMotion: Boolean = false,
    size: Dp = 236.dp,
    content: @Composable () -> Unit
) {
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = if (reduceMotion) 0 else 450, easing = FastOutSlowInEasing),
        label = "timerProgress"
    )
    val transition = rememberInfiniteTransition(label = "ringAura")
    val auraScale by transition.animateFloat(
        initialValue = 0.96f,
        targetValue = if (reduceMotion) 0.96f else 1.03f,
        animationSpec = infiniteRepeatable(
            animation = tween(2600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "auraScale"
    )
    val primary = if (isBreak) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val track = MaterialTheme.colorScheme.surfaceVariant

    Box(
        modifier = Modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(size)) {
            val center = Offset(this.size.width / 2f, this.size.height / 2f)
            val strokePx = 12.dp.toPx()
            val radius = (this.size.minDimension / 2f) - strokePx * 1.4f

            if (isRunning && !reduceMotion) {
                drawCircle(
                    color = primary.copy(alpha = 0.08f),
                    radius = (radius + strokePx) * auraScale,
                    center = center
                )
            }

            // Subtle minute tick marks around the perimeter
            for (i in 0 until 60) {
                val angle = (i * 6.0 - 90.0) * PI / 180.0
                val outerR = radius + strokePx * 0.9f
                val innerR = outerR - if (i % 5 == 0) 6.dp.toPx() else 3.dp.toPx()
                drawLine(
                    color = track,
                    start = Offset(
                        center.x + (innerR * cos(angle)).toFloat(),
                        center.y + (innerR * sin(angle)).toFloat()
                    ),
                    end = Offset(
                        center.x + (outerR * cos(angle)).toFloat(),
                        center.y + (outerR * sin(angle)).toFloat()
                    ),
                    strokeWidth = if (i % 5 == 0) 2.dp.toPx() else 1.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            // Base circular track
            drawArc(
                color = track,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(center.x - radius, center.y - radius),
                size = Size(radius * 2f, radius * 2f),
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )

            // Active sweep arc
            if (animatedProgress > 0f) {
                drawArc(
                    brush = Brush.sweepGradient(listOf(primary, secondary, primary)),
                    startAngle = -90f,
                    sweepAngle = 360f * animatedProgress,
                    useCenter = false,
                    topLeft = Offset(center.x - radius, center.y - radius),
                    size = Size(radius * 2f, radius * 2f),
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )
            }
        }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            content()
        }
    }
}

@Composable
fun GardenIllustration(
    garden: GardenSummary,
    modifier: Modifier = Modifier,
    height: Dp = 110.dp
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val soil = MaterialTheme.colorScheme.tertiary
    val desc = pluralStringResource(R.plurals.garden_meta_fmt, garden.leaves, garden.level, garden.leaves, garden.totalMinutes.toInt())

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .semantics { contentDescription = desc }
    ) {
        val w = size.width
        val h = size.height
        val groundY = h * 0.84f

        // Ground mound
        drawArc(
            color = soil.copy(alpha = 0.25f),
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = true,
            topLeft = Offset(w * 0.18f, groundY - 18.dp.toPx()),
            size = Size(w * 0.64f, 36.dp.toPx())
        )

        val cx = w / 2f
        if (garden.level <= 1) {
            drawCircle(color = soil, radius = 10.dp.toPx(), center = Offset(cx, groundY - 8.dp.toPx()))
            if (garden.leaves >= 1) {
                val sprout = Path().apply {
                    moveTo(cx, groundY - 10.dp.toPx())
                    quadraticTo(cx - 14.dp.toPx(), groundY - 34.dp.toPx(), cx + 6.dp.toPx(), groundY - 40.dp.toPx())
                }
                drawPath(sprout, color = primary, style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round))
            }
        } else {
            val trunkHeight = (h * (0.28f + 0.08f * garden.level)).coerceAtMost(h * 0.62f)
            drawLine(
                color = soil,
                start = Offset(cx, groundY),
                end = Offset(cx, groundY - trunkHeight),
                strokeWidth = (4 + garden.level).dp.toPx(),
                cap = StrokeCap.Round
            )
            val canopyCount = (garden.level + 1).coerceAtMost(6)
            for (i in 0 until canopyCount) {
                val offsetAngle = (i - canopyCount / 2f) * 0.45f
                val bx = cx + sin(offsetAngle) * (24.dp.toPx() + i * 3.dp.toPx())
                val by = (groundY - trunkHeight) + (i % 2) * 12.dp.toPx() - 10.dp.toPx()
                drawCircle(
                    color = if (i % 2 == 0) primary.copy(alpha = 0.85f) else secondary.copy(alpha = 0.85f),
                    radius = (16 + garden.level * 2).dp.toPx(),
                    center = Offset(bx, by)
                )
            }
        }
    }
}

fun formatClockDuration(seconds: Long): String {
    val safe = seconds.coerceAtLeast(0L)
    val h = safe / 3600L
    val m = (safe % 3600L) / 60L
    val s = safe % 60L
    return if (h > 0L) "%d:%02d:%02d".format(h, m, s) else "%02d:%02d".format(m, s)
}

@Composable
fun localizedModeName(mode: ModeConfig): String =
    LocaleHelper.localizedModeName(LocalContext.current, mode)

@Composable
fun localizedCategoryName(category: ModeCategory): String = when (category) {
    ModeCategory.STUDY -> stringResource(R.string.modes_cat_study)
    ModeCategory.DETOX -> stringResource(R.string.modes_cat_detox)
    ModeCategory.WELLBEING -> stringResource(R.string.modes_cat_wellbeing)
    ModeCategory.PRODUCTIVITY -> stringResource(R.string.modes_cat_productivity)
    ModeCategory.FAMILY -> stringResource(R.string.modes_cat_family)
    ModeCategory.SAFETY -> stringResource(R.string.modes_cat_safety)
    ModeCategory.CUSTOM -> stringResource(R.string.modes_cat_custom)
}

@Composable
fun SearchableAppPickerDialog(
    title: String,
    subtitle: String? = null,
    apps: List<InstalledAppInfo>,
    selectedPackages: Set<String>,
    singleSelect: Boolean = false,
    onTogglePackage: (String) -> Unit,
    onClearAll: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    var selectedOnly by remember { mutableStateOf(false) }

    val filtered = remember(apps, query, selectedOnly, selectedPackages) {
        apps.filter { app ->
            val matchQuery = query.isBlank() ||
                app.label.contains(query, ignoreCase = true) ||
                app.pkg.contains(query, ignoreCase = true)
            val matchSel = !selectedOnly || app.pkg in selectedPackages
            matchQuery && matchSel
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, style = MaterialTheme.typography.titleLarge)
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .imePadding(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text(stringResource(R.string.picker_search_hint)) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = if (query.isNotEmpty()) {
                        {
                            IconButton(onClick = { query = "" }) {
                                Icon(Icons.Default.Close, contentDescription = stringResource(R.string.delete))
                            }
                        }
                    } else null,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (!singleSelect) {
                        FilterChip(
                            selected = !selectedOnly,
                            onClick = { selectedOnly = false },
                            label = { Text("${stringResource(R.string.filter_all)} (${apps.size})") }
                        )
                        FilterChip(
                            selected = selectedOnly,
                            onClick = { selectedOnly = true },
                            label = { Text("${stringResource(R.string.filter_selected)} (${selectedPackages.size})") }
                        )
                        Spacer(Modifier.weight(1f))
                        if (onClearAll != null && selectedPackages.isNotEmpty()) {
                            TextButton(onClick = onClearAll) {
                                Text(stringResource(R.string.picker_clear_all))
                            }
                        }
                    } else {
                        Text(
                            text = stringResource(R.string.picker_selected_count_fmt, selectedPackages.size, apps.size),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (filtered.isEmpty()) {
                    Text(
                        text = stringResource(R.string.picker_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 16.dp)
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 320.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        items(filtered, key = { it.pkg }) { app ->
                            val isSelected = app.pkg in selectedPackages
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 48.dp)
                                    .clickable {
                                        onTogglePackage(app.pkg)
                                        if (singleSelect) onDismiss()
                                    }
                                    .padding(horizontal = 4.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (singleSelect) {
                                    RadioButton(
                                        selected = isSelected,
                                        onClick = {
                                            onTogglePackage(app.pkg)
                                            onDismiss()
                                        }
                                    )
                                } else {
                                    Checkbox(
                                        checked = isSelected,
                                        onCheckedChange = { onTogglePackage(app.pkg) }
                                    )
                                }
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        text = app.label,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = app.pkg,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) {
                Text(stringResource(R.string.ok))
            }
        }
    )
}
