package com.stillfocus.app.ui.premium

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ProgressIndicatorDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.stillfocus.app.ui.theme.LocalFocusExtras

@Composable
fun PremiumPage(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val extras = LocalFocusExtras.current
    Box(
        modifier = modifier
            .background(if (extras.isDark) PremiumGradients.NightCanopy else PremiumGradients.Sanctuary)
            .padding(horizontal = PremiumDimens.PagePadding)
    ) {
        content()
    }
}

@Composable
fun PremiumCard(
    modifier: Modifier = Modifier,
    tint: Color = MaterialTheme.colorScheme.surface,
    border: Color = LocalFocusExtras.current.hairlineBorder,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(PremiumDimens.CardRadius),
        colors = CardDefaults.cardColors(containerColor = tint),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier
                .border(
                    width = 1.dp,
                    color = border,
                    shape = RoundedCornerShape(PremiumDimens.CardRadius)
                )
                .padding(20.dp),
            content = content
        )
    }
}

@Composable
fun PremiumHeroCard(
    title: String,
    subtitle: String,
    primaryText: String,
    onPrimaryClick: () -> Unit,
    modifier: Modifier = Modifier,
    trailing: @Composable BoxScope.() -> Unit = {}
) {
    val heroTint = if (LocalFocusExtras.current.isDark) PremiumColors.NightElevated else PremiumColors.Evergreen
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(PremiumDimens.CardRadius),
        colors = CardDefaults.cardColors(containerColor = heroTint),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(PremiumGradients.Evergreen)
                .padding(22.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(end = 92.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.86f)
                )
                PremiumPrimaryButton(
                    text = primaryText,
                    onClick = onPrimaryClick,
                    light = true
                )
            }
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .size(84.dp)
            ) {
                trailing()
            }
        }
    }
}

@Composable
fun PremiumPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    light: Boolean = false,
    enabled: Boolean = true
) {
    val cs = MaterialTheme.colorScheme
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.defaultMinSize(minHeight = PremiumDimens.TouchTarget),
        shape = RoundedCornerShape(PremiumDimens.ButtonRadius),
        colors = ButtonDefaults.buttonColors(
            containerColor = if (light) Color.White else cs.primary,
            contentColor = if (light) PremiumColors.Evergreen else cs.onPrimary,
            disabledContainerColor = cs.surfaceVariant,
            disabledContentColor = cs.onSurfaceVariant
        )
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
fun PremiumSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.defaultMinSize(minHeight = PremiumDimens.TouchTarget),
        shape = RoundedCornerShape(PremiumDimens.ButtonRadius)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
fun PremiumSectionTitle(
    title: String,
    subtitle: String? = null,
    action: String? = null,
    onActionClick: (() -> Unit)? = null
) {
    val cs = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = cs.onBackground
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant
                )
            }
        }
        if (action != null && onActionClick != null) {
            Text(
                text = action,
                modifier = Modifier
                    .clip(RoundedCornerShape(99.dp))
                    .clickable { onActionClick() }
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                style = MaterialTheme.typography.labelLarge,
                color = cs.primary,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
fun PremiumStatusBanner(
    title: String,
    subtitle: String,
    status: ShieldStatus,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    val extras = LocalFocusExtras.current
    val cs = MaterialTheme.colorScheme
    val (bg, titleColor, subColor) = when (status) {
        ShieldStatus.Protected -> Triple(extras.statusActiveBg, extras.statusActiveInk, extras.statusActiveInk.copy(alpha = 0.84f))
        ShieldStatus.NeedsSetup -> Triple(extras.honeyTint, extras.honeyInk, extras.honeyInk.copy(alpha = 0.84f))
        ShieldStatus.Off -> Triple(extras.statusOffBg, extras.statusOffInk, extras.statusOffInk.copy(alpha = 0.84f))
    }
    val icon = when (status) {
        ShieldStatus.Protected -> Icons.Default.Shield
        ShieldStatus.NeedsSetup -> Icons.Default.Lock
        ShieldStatus.Off -> Icons.Default.Timer
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(bg)
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Surface(
            modifier = Modifier.size(44.dp),
            shape = CircleShape,
            color = cs.surface.copy(alpha = 0.85f)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = cs.primary
                )
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = titleColor
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = subColor
            )
        }
    }
}

enum class ShieldStatus {
    Protected,
    NeedsSetup,
    Off
}

@Composable
fun PremiumFocusRing(
    progress: Float,
    minutesLabel: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    val extras = LocalFocusExtras.current
    val cs = MaterialTheme.colorScheme
    val animated by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        label = "premium_focus_ring_progress"
    )

    Box(
        modifier = modifier.size(220.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(220.dp)) {
            drawCircle(
                color = extras.matchaSoft,
                style = Stroke(width = 18.dp.toPx(), cap = StrokeCap.Round)
            )
            drawArc(
                color = cs.primary,
                startAngle = -90f,
                sweepAngle = 360f * animated,
                useCenter = false,
                style = Stroke(width = 18.dp.toPx(), cap = StrokeCap.Round)
            )
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = minutesLabel,
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.Bold,
                color = cs.onBackground
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = cs.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
fun PremiumModeChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = {
            Text(
                text = label,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            )
        },
        shape = RoundedCornerShape(99.dp)
    )
}

@Composable
fun PremiumMetricCard(
    title: String,
    value: String,
    caption: String,
    tint: Color,
    modifier: Modifier = Modifier,
    contentColor: Color = MaterialTheme.colorScheme.onSurface
) {
    PremiumCard(
        modifier = modifier,
        tint = tint
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            color = contentColor.copy(alpha = 0.78f)
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = contentColor
        )
        Text(
            text = caption,
            style = MaterialTheme.typography.bodySmall,
            color = contentColor.copy(alpha = 0.78f)
        )
    }
}

@Composable
fun PremiumProgressRow(
    label: String,
    value: String,
    progress: Float
) {
    val cs = MaterialTheme.colorScheme
    val extras = LocalFocusExtras.current
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = label,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodyMedium,
                color = cs.onSurface
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = cs.primary
            )
        }
        LinearProgressIndicator(
            progress = { progress.coerceIn(0f, 1f) },
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(RoundedCornerShape(99.dp)),
            color = cs.primary,
            trackColor = extras.matchaSoft,
            strokeCap = StrokeCap.Round
        )
    }
}

