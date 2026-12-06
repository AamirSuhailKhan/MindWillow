package com.stillfocus.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.stillfocus.app.R
import com.stillfocus.app.ui.theme.LocalFocusExtras
import com.stillfocus.core.GardenSummary
import kotlin.math.sin

/**
 * Original MindWillow upward botanical-arch emblem representing growth, clarity and forward focus.
 */
@Composable
fun FocusUpLogoMark(
    modifier: Modifier = Modifier,
    size: Dp = 32.dp,
    badgeMode: Boolean = true
) {
    val cs = MaterialTheme.colorScheme
    val extras = LocalFocusExtras.current
    val brandDesc = stringResource(R.string.app_name)

    Box(modifier = modifier.size(size).semantics { contentDescription = brandDesc }) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val w = this.size.width
            val h = this.size.height
            if (badgeMode) {
                drawRoundRect(
                    color = cs.primary,
                    cornerRadius = CornerRadius(w * 0.30f, w * 0.30f)
                )
            }
            val fg = if (badgeMode) cs.onPrimary else cs.primary
            val accent = if (badgeMode) cs.primaryContainer else extras.honeyTint
            val sun = if (badgeMode) extras.honeyTint else cs.tertiary
            val strokeW = (w * 0.085f).coerceAtLeast(2.2f)

            // Left ascending curve
            val leftCurve = Path().apply {
                moveTo(w * 0.32f, h * 0.72f)
                cubicTo(w * 0.32f, h * 0.50f, w * 0.40f, h * 0.36f, w * 0.50f, h * 0.28f)
            }
            drawPath(leftCurve, color = fg, style = Stroke(width = strokeW, cap = StrokeCap.Round))

            // Right ascending curve
            val rightCurve = Path().apply {
                moveTo(w * 0.68f, h * 0.72f)
                cubicTo(w * 0.68f, h * 0.50f, w * 0.60f, h * 0.36f, w * 0.50f, h * 0.28f)
            }
            drawPath(rightCurve, color = accent, style = Stroke(width = strokeW, cap = StrokeCap.Round))

            // Central willow trunk
            drawLine(
                color = fg.copy(alpha = 0.68f),
                start = Offset(w * 0.50f, h * 0.44f),
                end = Offset(w * 0.50f, h * 0.74f),
                strokeWidth = strokeW * 0.82f,
                cap = StrokeCap.Round
            )

            // Calm grounding horizon bar
            drawLine(
                color = accent.copy(alpha = 0.55f),
                start = Offset(w * 0.28f, h * 0.74f),
                end = Offset(w * 0.72f, h * 0.74f),
                strokeWidth = strokeW * 0.72f,
                cap = StrokeCap.Round
            )

            // Rising zenith focal node
            drawCircle(
                color = sun,
                radius = w * 0.068f,
                center = Offset(w * 0.50f, h * 0.19f)
            )
        }
    }
}

/**
 * Calm layered book-and-sprout desktop vector illustration for the Modes welcome header.
 */
@Composable
fun SanctuaryHeroDeskArt(
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val extras = LocalFocusExtras.current

    Canvas(modifier = modifier.size(width = 112.dp, height = 84.dp)) {
        val w = size.width
        val h = size.height

        // Warm morning glow behind books
        drawCircle(
            color = extras.honeyTint.copy(alpha = 0.75f),
            radius = h * 0.36f,
            center = Offset(w * 0.56f, h * 0.44f)
        )

        // Stacked books (warm sand & soft sage)
        drawRoundRect(
            color = extras.honeyTint,
            topLeft = Offset(w * 0.14f, h * 0.70f),
            size = Size(w * 0.54f, h * 0.15f),
            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
        )
        drawRoundRect(
            color = cs.primaryContainer,
            topLeft = Offset(w * 0.18f, h * 0.55f),
            size = Size(w * 0.46f, h * 0.14f),
            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
        )
        // Warm cup sitting gently atop the books
        drawRoundRect(
            color = cs.primary.copy(alpha = 0.85f),
            topLeft = Offset(w * 0.33f, h * 0.37f),
            size = Size(w * 0.16f, h * 0.17f),
            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
        )
        // Gentle steam curve
        val steam = Path().apply {
            moveTo(w * 0.41f, h * 0.33f)
            quadraticTo(w * 0.45f, h * 0.25f, w * 0.39f, h * 0.18f)
        }
        drawPath(steam, color = cs.primary.copy(alpha = 0.35f), style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round))

        // Potted botanical sprout beside books
        drawRoundRect(
            color = cs.tertiary.copy(alpha = 0.85f),
            topLeft = Offset(w * 0.72f, h * 0.62f),
            size = Size(w * 0.18f, h * 0.23f),
            cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx())
        )
        drawLine(
            color = cs.primary,
            start = Offset(w * 0.81f, h * 0.62f),
            end = Offset(w * 0.81f, h * 0.28f),
            strokeWidth = 2.4.dp.toPx(),
            cap = StrokeCap.Round
        )
        val leafL = Path().apply {
            moveTo(w * 0.81f, h * 0.48f)
            quadraticTo(w * 0.66f, h * 0.42f, w * 0.69f, h * 0.30f)
            quadraticTo(w * 0.80f, h * 0.33f, w * 0.81f, h * 0.48f)
        }
        val leafR = Path().apply {
            moveTo(w * 0.81f, h * 0.40f)
            quadraticTo(w * 0.96f, h * 0.34f, w * 0.92f, h * 0.22f)
            quadraticTo(w * 0.82f, h * 0.26f, w * 0.81f, h * 0.40f)
        }
        drawPath(leafL, color = cs.primary.copy(alpha = 0.78f))
        drawPath(leafR, color = cs.primary)
    }
}

/**
 * Subtle organic sprig pair framing the Focus ring, keeping geometry serene and uncluttered.
 */
@Composable
fun BotanicalSprig(
    tint: Color,
    modifier: Modifier = Modifier,
    mirrored: Boolean = false
) {
    Canvas(modifier = modifier.size(width = 36.dp, height = 74.dp)) {
        val w = size.width
        val h = size.height
        fun fx(x: Float) = if (mirrored) w - x else x

        val stem = Path().apply {
            moveTo(fx(w * 0.82f), h * 0.92f)
            quadraticTo(fx(w * 0.34f), h * 0.54f, fx(w * 0.46f), h * 0.10f)
        }
        drawPath(stem, color = tint.copy(alpha = 0.75f), style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round))

        listOf(0.70f to 0.30f, 0.48f to 0.20f, 0.27f to 0.32f).forEach { (yFrac, offsetFrac) ->
            val lx = fx(w * offsetFrac)
            val ly = h * yFrac
            drawOval(
                color = tint.copy(alpha = 0.55f),
                topLeft = Offset(lx - 7.dp.toPx(), ly - 4.dp.toPx()),
                size = Size(14.dp.toPx(), 8.dp.toPx())
            )
        }
    }
}

/**
 * Friendly pastel hill-and-sun scene for Child Sanctuary (Kids Mode).
 */
@Composable
fun KidsGardenMeadowArt(modifier: Modifier = Modifier) {
    val cs = MaterialTheme.colorScheme
    val extras = LocalFocusExtras.current

    Canvas(modifier = modifier.fillMaxWidth().height(92.dp)) {
        val w = size.width
        val h = size.height

        val sunColor = if (extras.isDark) extras.honeyInk else extras.honeyTint
        val cloudColor = if (extras.isDark) extras.skyInk.copy(alpha = 0.72f) else extras.skyTint

        drawCircle(
            color = sunColor,
            radius = 22.dp.toPx(),
            center = Offset(w * 0.82f, h * 0.30f)
        )
        // Soft cloud
        drawCircle(color = cloudColor, radius = 14.dp.toPx(), center = Offset(w * 0.20f, h * 0.28f))
        drawCircle(color = cloudColor, radius = 17.dp.toPx(), center = Offset(w * 0.27f, h * 0.24f))
        drawCircle(color = cloudColor, radius = 13.dp.toPx(), center = Offset(w * 0.33f, h * 0.29f))

        // Gentle rolling hills
        val backHill = Path().apply {
            moveTo(0f, h)
            lineTo(0f, h * 0.62f)
            quadraticTo(w * 0.38f, h * 0.36f, w, h * 0.68f)
            lineTo(w, h)
            close()
        }
        drawPath(backHill, color = extras.matchaSoft)

        val frontHill = Path().apply {
            moveTo(0f, h)
            lineTo(0f, h * 0.78f)
            quadraticTo(w * 0.66f, h * 0.52f, w, h * 0.76f)
            lineTo(w, h)
            close()
        }
        drawPath(frontHill, color = cs.primaryContainer.copy(alpha = 0.9f))
    }
}

/**
 * Calm layered hills + rising dawn line for Onboarding & Empty states.
 */
@Composable
fun CalmHorizonArt(
    modifier: Modifier = Modifier,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    height: Dp = 110.dp
) {
    val cs = MaterialTheme.colorScheme
    val extras = LocalFocusExtras.current

    Canvas(modifier = modifier.fillMaxWidth().height(height)) {
        val w = size.width
        val h = size.height
        val cx = w / 2f

        drawCircle(
            color = extras.honeyTint.copy(alpha = 0.7f),
            radius = h * 0.24f,
            center = Offset(cx, h * 0.42f)
        )
        val arch = Path().apply {
            moveTo(cx - 32.dp.toPx(), h * 0.68f)
            cubicTo(cx - 28.dp.toPx(), h * 0.32f, cx + 28.dp.toPx(), h * 0.32f, cx + 32.dp.toPx(), h * 0.68f)
        }
        drawPath(
            arch,
            color = accentColor,
            style = Stroke(width = 3.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        val ridge = Path().apply {
            moveTo(0f, h * 0.84f)
            quadraticTo(w * 0.32f, h * 0.64f, w * 0.66f, h * 0.78f)
            quadraticTo(w * 0.86f, h * 0.84f, w, h * 0.72f)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        drawPath(ridge, color = cs.primaryContainer.copy(alpha = 0.65f))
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
    val extras = LocalFocusExtras.current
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

        drawCircle(
            color = extras.honeyTint.copy(alpha = 0.55f),
            radius = h * 0.25f,
            center = Offset(w * 0.78f, h * 0.28f)
        )

        // Serene background horizon mound
        val horizonHill = Path().apply {
            moveTo(0f, groundY)
            quadraticTo(w * 0.34f, groundY - 26.dp.toPx(), w, groundY - 4.dp.toPx())
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        drawPath(horizonHill, color = extras.matchaSoft.copy(alpha = 0.75f))

        drawArc(
            color = soil.copy(alpha = 0.28f),
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = true,
            topLeft = Offset(w * 0.20f, groundY - 18.dp.toPx()),
            size = Size(w * 0.60f, 36.dp.toPx())
        )

        val cx = w / 2f
        if (garden.level <= 1) {
            drawCircle(color = soil, radius = 7.dp.toPx(), center = Offset(cx, groundY - 6.dp.toPx()))
            // Tender emerging cotyledon sprout even at Stage 1 / 0 leaves
            val stemTopY = if (garden.leaves >= 1) groundY - 40.dp.toPx() else groundY - 26.dp.toPx()
            val stem = Path().apply {
                moveTo(cx, groundY - 8.dp.toPx())
                quadraticTo(cx - 5.dp.toPx(), (groundY + stemTopY) / 2f, cx, stemTopY)
            }
            drawPath(
                stem,
                color = primary.copy(alpha = if (garden.leaves >= 1) 1f else 0.78f),
                style = Stroke(width = 2.8.dp.toPx(), cap = StrokeCap.Round)
            )
            val budLeft = Path().apply {
                moveTo(cx, stemTopY + 5.dp.toPx())
                quadraticTo(cx - 14.dp.toPx(), stemTopY - 2.dp.toPx(), cx - 10.dp.toPx(), stemTopY - 12.dp.toPx())
                quadraticTo(cx - 1.dp.toPx(), stemTopY - 8.dp.toPx(), cx, stemTopY + 5.dp.toPx())
            }
            val budRight = Path().apply {
                moveTo(cx, stemTopY + 2.dp.toPx())
                quadraticTo(cx + 14.dp.toPx(), stemTopY - 6.dp.toPx(), cx + 11.dp.toPx(), stemTopY - 15.dp.toPx())
                quadraticTo(cx + 2.dp.toPx(), stemTopY - 10.dp.toPx(), cx, stemTopY + 2.dp.toPx())
            }
            drawPath(budLeft, color = primary.copy(alpha = if (garden.leaves >= 1) 0.90f else 0.68f))
            drawPath(budRight, color = secondary.copy(alpha = if (garden.leaves >= 1) 0.85f else 0.58f))
        } else {
            val trunkHeight = (h * (0.28f + 0.08f * garden.level)).coerceAtMost(h * 0.62f)
            drawLine(
                color = soil,
                start = Offset(cx, groundY),
                end = Offset(cx, groundY - trunkHeight),
                strokeWidth = (4 + garden.level).dp.toPx(),
                cap = StrokeCap.Round
            )
            val canopyCount = (garden.level + 2).coerceAtMost(7)
            for (i in 0 until canopyCount) {
                val offsetAngle = (i - canopyCount / 2f) * 0.45f
                val bx = cx + sin(offsetAngle) * (24.dp.toPx() + i * 3.dp.toPx())
                val by = (groundY - trunkHeight) + (i % 2) * 12.dp.toPx() - 10.dp.toPx()
                drawCircle(
                    color = if (i % 2 == 0) primary.copy(alpha = 0.85f) else secondary.copy(alpha = 0.85f),
                    radius = (16 + garden.level * 2).dp.toPx(),
                    center = Offset(bx, by)
                )
                if (garden.level >= 3 && i % 2 == 1) {
                    drawCircle(
                        color = if (i % 3 == 0) extras.peachTint else extras.roseTint,
                        radius = 4.dp.toPx(),
                        center = Offset(bx + 4.dp.toPx(), by - 4.dp.toPx())
                    )
                }
            }
            if (garden.level >= 4) {
                drawCircle(
                    color = extras.honeyTint.copy(alpha = 0.9f),
                    radius = 5.dp.toPx(),
                    center = Offset(cx, groundY - trunkHeight - 16.dp.toPx())
                )
            }
        }
    }
}

/**
 * Geometric study lamp + open volume emblem for the Study Library header.
 */
@Composable
fun StudyLibraryHeroArt(modifier: Modifier = Modifier) {
    val cs = MaterialTheme.colorScheme
    val extras = LocalFocusExtras.current
    Canvas(modifier = modifier.size(width = 76.dp, height = 64.dp)) {
        val w = size.width
        val h = size.height
        drawCircle(color = extras.honeyTint.copy(alpha = 0.65f), radius = h * 0.36f, center = Offset(w * 0.56f, h * 0.42f))
        // Open book pages
        val leftPage = Path().apply {
            moveTo(w * 0.14f, h * 0.78f)
            quadraticTo(w * 0.32f, h * 0.62f, w * 0.50f, h * 0.74f)
            lineTo(w * 0.50f, h * 0.44f)
            quadraticTo(w * 0.32f, h * 0.36f, w * 0.14f, h * 0.48f)
            close()
        }
        val rightPage = Path().apply {
            moveTo(w * 0.86f, h * 0.78f)
            quadraticTo(w * 0.68f, h * 0.62f, w * 0.50f, h * 0.74f)
            lineTo(w * 0.50f, h * 0.44f)
            quadraticTo(w * 0.68f, h * 0.36f, w * 0.86f, h * 0.48f)
            close()
        }
        drawPath(leftPage, color = cs.surface)
        drawPath(rightPage, color = extras.skyTint)
        drawPath(leftPage, color = extras.skyInk.copy(alpha = 0.6f), style = Stroke(width = 1.8.dp.toPx(), join = StrokeJoin.Round))
        drawPath(rightPage, color = extras.skyInk.copy(alpha = 0.6f), style = Stroke(width = 1.8.dp.toPx(), join = StrokeJoin.Round))
        drawCircle(color = cs.primary, radius = 5.dp.toPx(), center = Offset(w * 0.50f, h * 0.22f))
    }
}

/**
 * Calm layered geometric shield for Digital Shield status card.
 */
@Composable
fun ShieldSanctuaryHeroArt(modifier: Modifier = Modifier, active: Boolean = true) {
    val cs = MaterialTheme.colorScheme
    val extras = LocalFocusExtras.current
    Canvas(modifier = modifier.size(width = 58.dp, height = 62.dp)) {
        val w = size.width
        val h = size.height
        val shield = Path().apply {
            moveTo(w * 0.5f, h * 0.08f)
            lineTo(w * 0.88f, h * 0.24f)
            cubicTo(w * 0.88f, h * 0.62f, w * 0.68f, h * 0.82f, w * 0.5f, h * 0.92f)
            cubicTo(w * 0.32f, h * 0.82f, w * 0.12f, h * 0.62f, w * 0.12f, h * 0.24f)
            close()
        }
        drawPath(shield, color = if (active) extras.matchaSoft else extras.peachTint)
        drawPath(shield, color = if (active) cs.primary else extras.peachInk, style = Stroke(width = 2.4.dp.toPx(), join = StrokeJoin.Round))
        drawCircle(color = if (active) cs.primary else extras.peachInk, radius = 6.dp.toPx(), center = Offset(w * 0.5f, h * 0.48f))
    }
}

/**
 * Balanced laurel-arc badge shown on completed session celebrations.
 */
@Composable
fun SessionCompleteArt(modifier: Modifier = Modifier) {
    val cs = MaterialTheme.colorScheme
    val extras = LocalFocusExtras.current
    Canvas(modifier = modifier.size(72.dp)) {
        val w = size.width
        val h = size.height
        drawCircle(color = extras.matchaSoft, radius = w * 0.44f, center = Offset(w * 0.5f, h * 0.5f))
        drawCircle(color = cs.primary, radius = w * 0.36f, center = Offset(w * 0.5f, h * 0.5f), style = Stroke(width = 2.5.dp.toPx()))
        val check = Path().apply {
            moveTo(w * 0.33f, h * 0.52f)
            lineTo(w * 0.45f, h * 0.64f)
            lineTo(w * 0.68f, h * 0.38f)
        }
        drawPath(check, color = cs.primary, style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}
