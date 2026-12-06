package com.stillfocus.app.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.draw.clip
import com.stillfocus.app.R
import com.stillfocus.app.Session
import com.stillfocus.app.ui.theme.LocalFocusExtras
import com.stillfocus.core.GardenSummary
import com.stillfocus.core.LivingPlantGrowth
import com.stillfocus.core.MINUTE_MS
import com.stillfocus.core.PlantSpecies
import java.time.Instant
import java.time.ZoneId
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun plantSpeciesLabel(species: PlantSpecies): String {
    val lang = Locale.getDefault().language
    return if (lang == "hi") species.displayNameHi else species.displayNameEn
}

@Composable
fun plantStageLabel(stageIndex: Int): String = when (stageIndex) {
    0 -> stringResource(R.string.plant_stage_seed)
    1 -> stringResource(R.string.plant_stage_sprout)
    2 -> stringResource(R.string.plant_stage_leafy)
    3 -> stringResource(R.string.plant_stage_budding)
    4 -> stringResource(R.string.plant_stage_flourish)
    else -> stringResource(R.string.plant_stage_bloom)
}

/**
 * Distinct live-growing botanical artwork across 10 plant species.
 * Driven strictly by persisted growth fraction (0f..1f) rather than fake animation loops.
 */
@Composable
fun PlantSpeciesArtwork(
    species: PlantSpecies,
    growth: Float,
    reduceMotion: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 120.dp,
    showHalo: Boolean = true
) {
    val targetGrowth = growth.coerceIn(0f, 1f)
    val smoothGrowth by animateFloatAsState(
        targetValue = targetGrowth,
        animationSpec = tween(durationMillis = if (reduceMotion) 0 else 450, easing = FastOutSlowInEasing),
        label = "plantGrowth"
    )
    val swayDeg by if (!reduceMotion && targetGrowth > 0.005f) {
        val swayTransition = rememberInfiniteTransition(label = "leafSway")
        swayTransition.animateFloat(
            initialValue = -1.8f,
            targetValue = 1.8f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2800, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "sway"
        )
    } else {
        remember { mutableFloatStateOf(0f) }
    }

    val extras = LocalFocusExtras.current
    val dark = extras.isDark
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val cx = w * 0.5f
        val groundY = h * 0.86f
        val haloColor = if (dark) Color(0xFF234736) else Color(0xFFE7F0E0)
        if (showHalo) drawCircle(color = haloColor, radius = minOf(w, h) * 0.44f, center = Offset(cx, h * 0.50f))
        drawSoilBed(cx, groundY, w * 0.34f, h * 0.08f, dark)
        rotate(degrees = swayDeg, pivot = Offset(cx, groundY)) {
            drawSpeciesSpecimen(
                species = species,
                cx = cx,
                groundY = groundY,
                maxHeight = h * 0.66f,
                spreadW = w * 0.44f,
                growth = smoothGrowth,
                dark = dark
            )
        }
    }
}

/** An original local illustration. The specimen uses the authoritative timer fraction. */
@Composable
fun LivingFocusLandscape(
    species: PlantSpecies,
    growth: Float,
    reduceMotion: Boolean,
    modifier: Modifier = Modifier
) {
    val dark = LocalFocusExtras.current.isDark
    BoxWithConstraints(modifier.fillMaxWidth().height(260.dp).clip(RoundedCornerShape(24.dp)),
        contentAlignment = Alignment.Center) {
        val plantSize = minOf(maxWidth, 250.dp)
        Canvas(Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height
            drawRect(
                brush = Brush.verticalGradient(
                    if (dark) listOf(Color(0xFF132A23), Color(0xFF214237), Color(0xFF344F3B))
                    else listOf(Color(0xFFCDE6E0), Color(0xFFE7F2E3), Color(0xFFFCF1D8))
                )
            )
            // Soft celestial glow halo + orb
            drawCircle(
                color = (if (dark) Color(0xFFB7C7AE) else Color(0xFFF6DCA8)).copy(alpha = 0.28f),
                radius = h * 0.21f,
                center = Offset(w * 0.82f, h * 0.19f)
            )
            drawCircle(
                color = if (dark) Color(0xFFC8D7BF) else Color(0xFFF0D29A),
                radius = h * 0.11f,
                center = Offset(w * 0.82f, h * 0.19f)
            )
            val distant = Path().apply {
                moveTo(0f, h * 0.56f)
                quadraticTo(w * 0.26f, h * 0.34f, w * 0.56f, h * 0.56f)
                quadraticTo(w * 0.80f, h * 0.68f, w, h * 0.42f)
                lineTo(w, h); lineTo(0f, h); close()
            }
            drawPath(distant, if (dark) Color(0xFF223F32) else Color(0xFFD2E2C9))
            val far = Path().apply {
                moveTo(0f, h * .64f)
                quadraticTo(w * .22f, h * .36f, w * .48f, h * .63f)
                quadraticTo(w * .77f, h * .79f, w, h * .49f)
                lineTo(w, h); lineTo(0f, h); close()
            }
            drawPath(far, if (dark) Color(0xFF2C4C38) else Color(0xFFBBD3B0))
            val meadow = Path().apply {
                moveTo(0f, h * .79f); quadraticTo(w * .50f, h * .57f, w, h * .79f)
                lineTo(w, h); lineTo(0f, h); close()
            }
            drawPath(meadow, if (dark) Color(0xFF385A40) else Color(0xFFA2C296))
            for (x in listOf(.08f, .16f, .24f, .76f, .85f, .93f)) {
                val px = w * x
                drawLine(Color(0xFF5E845E), Offset(px, h * .87f), Offset(px, h * .52f), strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
                drawOval(
                    if (dark) Color(0xFF4F7557) else Color(0xFF7CA479),
                    topLeft = Offset(px - w * .032f, h * .46f),
                    size = Size(w * .064f, h * .22f)
                )
            }
            val potY = h * .83f
            drawOval(Color.Black.copy(alpha = .14f), Offset(w * .34f, h * .925f), Size(w * .32f, h * .045f))
            val pot = Path().apply {
                moveTo(w * .36f, potY); lineTo(w * .64f, potY)
                lineTo(w * .60f, h * .95f); quadraticTo(w * .50f, h * .98f, w * .40f, h * .95f); close()
            }
            drawPath(pot, if (dark) Color(0xFF9F7058) else Color(0xFFC68B68))
            drawLine(
                color = if (dark) Color(0xFFB5866D) else Color(0xFFDAA27E),
                start = Offset(w * .37f, potY + h * .01f),
                end = Offset(w * .63f, potY + h * .01f),
                strokeWidth = 2.5f.dp.toPx(),
                cap = StrokeCap.Round
            )
            drawOval(
                if (dark) Color(0xFF6B5041) else Color(0xFF7B5D47),
                Offset(w * .36f, potY - h * .02f),
                Size(w * .28f, h * .04f)
            )
        }
        PlantSpeciesArtwork(species = species, growth = growth, reduceMotion = reduceMotion,
            size = plantSize, showHalo = false, modifier = Modifier.align(Alignment.TopCenter))
    }
}

private fun DrawScope.drawSoilBed(cx: Float, groundY: Float, radiusX: Float, heightY: Float, dark: Boolean) {
    val soilBack = if (dark) Color(0xFF3E3027) else Color(0xFF8A6B56)
    val soilFront = if (dark) Color(0xFF534034) else Color(0xFF6D4F3D)
    drawOval(
        color = soilBack,
        topLeft = Offset(cx - radiusX, groundY - heightY * 0.55f),
        size = Size(radiusX * 2f, heightY * 1.15f)
    )
    drawOval(
        color = soilFront,
        topLeft = Offset(cx - radiusX * 0.88f, groundY - heightY * 0.25f),
        size = Size(radiusX * 1.76f, heightY * 0.85f)
    )
}

private fun DrawScope.drawSpeciesSpecimen(
    species: PlantSpecies,
    cx: Float,
    groundY: Float,
    maxHeight: Float,
    spreadW: Float,
    growth: Float,
    dark: Boolean
) {
    val stemColor = when (species) {
        PlantSpecies.BONSAI, PlantSpecies.SMALL_OAK -> if (dark) Color(0xFF9C7B63) else Color(0xFF5C4232)
        PlantSpecies.LAVENDER -> if (dark) Color(0xFF79AE92) else Color(0xFF4F755F)
        PlantSpecies.SUCCULENT -> if (dark) Color(0xFF74B89B) else Color(0xFF3E7B62)
        PlantSpecies.PEACE_LILY -> if (dark) Color(0xFF74B88F) else Color(0xFF2B6244)
        else -> if (dark) Color(0xFF7EC297) else Color(0xFF285942)
    }
    val leafColor = when (species) {
        PlantSpecies.FERN -> if (dark) Color(0xFF66B383) else Color(0xFF2F6B4B)
        PlantSpecies.SUCCULENT -> if (dark) Color(0xFF76BEA0) else Color(0xFF4E8C72)
        PlantSpecies.BONSAI -> if (dark) Color(0xFF6EB487) else Color(0xFF2D6044)
        PlantSpecies.CHERRY_BLOSSOM -> if (dark) Color(0xFF83B995) else Color(0xFF477256)
        PlantSpecies.SMALL_OAK -> if (dark) Color(0xFF67AC78) else Color(0xFF2B5B3B)
        PlantSpecies.PEACE_LILY -> if (dark) Color(0xFF4FA275) else Color(0xFF1E5238)
        else -> if (dark) Color(0xFF77B98E) else Color(0xFF3B6F52)
    }

    if (growth <= 0.005f) {
        val seedColor = if (dark) Color(0xFFD9AE7E) else Color(0xFF946435)
        drawOval(
            color = seedColor,
            topLeft = Offset(cx - spreadW * 0.11f, groundY - maxHeight * 0.08f),
            size = Size(spreadW * 0.22f, maxHeight * 0.09f)
        )
        return
    }

    val sproutT = (growth / 0.25f).coerceIn(0f, 1f)
    val leafT = ((growth - 0.18f) / 0.45f).coerceIn(0f, 1f)
    val bloomT = ((growth - 0.58f) / 0.42f).coerceIn(0f, 1f)

    if (species == PlantSpecies.SUCCULENT) {
        val count = if (leafT < 0.35f) 3 else 7
        val scale = 0.35f + 0.65f * growth
        val baseY = groundY - maxHeight * 0.06f
        for (i in 0 until count) {
            val angle = -70f + (140f * i / (count - 1).coerceAtLeast(1))
            val rad = angle * (PI / 180.0).toFloat()
            val len = maxHeight * 0.48f * scale * (1f - kotlin.math.abs(angle) / 145f)
            val tipX = cx + sin(rad) * len * 0.95f
            val tipY = baseY - cos(rad) * len
            val leaf = Path().apply {
                moveTo(cx, baseY)
                quadraticTo(cx + sin(rad) * len * 0.4f - 8f, baseY - cos(rad) * len * 0.65f, tipX, tipY)
                quadraticTo(cx + sin(rad) * len * 0.6f + 8f, baseY - cos(rad) * len * 0.45f, cx, baseY)
                close()
            }
            drawPath(leaf, color = if (i % 2 == 0) leafColor else leafColor.copy(alpha = 0.85f))
            if (bloomT > 0.2f) {
                drawCircle(
                    color = if (dark) Color(0xFFF0AAB8) else Color(0xFFC97387),
                    radius = (spreadW * 0.055f) * bloomT,
                    center = Offset(tipX, tipY)
                )
            }
        }
        // Inner sculpted jade rosette core
        if (leafT > 0.25f) {
            val innerScale = 0.22f + 0.34f * leafT
            for (i in -1..1) {
                val angle = i * 26f
                val rad = angle * (PI / 180.0).toFloat()
                val len = maxHeight * 0.34f * innerScale
                val tipX = cx + sin(rad) * len * 0.8f
                val tipY = baseY - cos(rad) * len
                val innerLeaf = Path().apply {
                    moveTo(cx, baseY)
                    quadraticTo(cx + sin(rad) * len * 0.35f - 5f, baseY - cos(rad) * len * 0.6f, tipX, tipY)
                    quadraticTo(cx + sin(rad) * len * 0.55f + 5f, baseY - cos(rad) * len * 0.45f, cx, baseY)
                    close()
                }
                drawPath(innerLeaf, color = if (dark) Color(0xFF9AD9BE) else Color(0xFF6BA98E))
            }
        }
        return
    }

    val stemHeight = maxHeight * (0.18f + 0.72f * growth)
    val topY = groundY - stemHeight
    val stemStroke = (spreadW * 0.07f).coerceIn(2.5f, 9f)
    val stemPath = Path().apply {
        moveTo(cx, groundY)
        if (species == PlantSpecies.BONSAI) {
            cubicTo(cx - spreadW * 0.24f, groundY - stemHeight * 0.35f, cx + spreadW * 0.26f, groundY - stemHeight * 0.68f, cx - spreadW * 0.05f, topY)
        } else {
            quadraticTo(cx - spreadW * 0.06f, groundY - stemHeight * 0.55f, cx, topY)
        }
    }
    drawPath(stemPath, color = stemColor, style = Stroke(width = stemStroke, cap = StrokeCap.Round))
    if (species == PlantSpecies.BONSAI && leafT > 0.2f) {
        val branchPath = Path().apply {
            moveTo(cx - spreadW * 0.04f, groundY - stemHeight * 0.52f)
            quadraticTo(cx + spreadW * 0.16f, groundY - stemHeight * 0.62f, cx + spreadW * 0.26f, groundY - stemHeight * 0.68f)
        }
        drawPath(branchPath, color = stemColor, style = Stroke(width = stemStroke * 0.72f, cap = StrokeCap.Round))
    } else if (species == PlantSpecies.SMALL_OAK && leafT > 0.18f) {
        val leftLimb = Path().apply {
            moveTo(cx, groundY - stemHeight * 0.50f)
            quadraticTo(cx - spreadW * 0.14f, groundY - stemHeight * 0.66f, cx - spreadW * 0.24f, groundY - stemHeight * 0.72f)
        }
        val rightLimb = Path().apply {
            moveTo(cx, groundY - stemHeight * 0.44f)
            quadraticTo(cx + spreadW * 0.15f, groundY - stemHeight * 0.60f, cx + spreadW * 0.25f, groundY - stemHeight * 0.68f)
        }
        drawPath(leftLimb, color = stemColor, style = Stroke(width = stemStroke * 0.68f, cap = StrokeCap.Round))
        drawPath(rightLimb, color = stemColor, style = Stroke(width = stemStroke * 0.68f, cap = StrokeCap.Round))
    }

    // Cotyledon early sprout leaves
    val cotSize = spreadW * 0.20f * sproutT
    drawOval(color = leafColor, topLeft = Offset(cx - cotSize * 1.1f, groundY - stemHeight * 0.30f - cotSize * 0.4f), size = Size(cotSize, cotSize * 0.55f))
    drawOval(color = leafColor, topLeft = Offset(cx + cotSize * 0.1f, groundY - stemHeight * 0.34f - cotSize * 0.4f), size = Size(cotSize, cotSize * 0.55f))

    if (leafT > 0f) {
        val midY = groundY - stemHeight * 0.58f
        val leafSpan = spreadW * 0.46f * leafT
        when (species) {
            PlantSpecies.FERN -> {
                for (tier in 1..4) {
                    val y = groundY - stemHeight * (0.22f + tier * 0.15f)
                    val span = leafSpan * (1.15f - tier * 0.18f)
                    drawLine(leafColor, Offset(cx, y), Offset(cx - span, y - span * 0.35f), strokeWidth = stemStroke * 0.7f, cap = StrokeCap.Round)
                    drawLine(leafColor, Offset(cx, y), Offset(cx + span, y - span * 0.35f), strokeWidth = stemStroke * 0.7f, cap = StrokeCap.Round)
                    for (seg in 1..3) {
                        val frac = seg * 0.28f
                        drawOval(leafColor, topLeft = Offset(cx - span * frac - stemStroke * 1.1f, y - span * frac * 0.35f - stemStroke), size = Size(stemStroke * 2.1f, stemStroke * 1.25f))
                        drawOval(leafColor, topLeft = Offset(cx + span * frac - stemStroke * 1.0f, y - span * frac * 0.35f - stemStroke), size = Size(stemStroke * 2.1f, stemStroke * 1.25f))
                    }
                }
            }
            PlantSpecies.BONSAI -> {
                drawOval(color = leafColor, topLeft = Offset(cx - spreadW * 0.44f, topY + stemHeight * 0.14f), size = Size(spreadW * 0.44f * leafT, maxHeight * 0.16f))
                drawOval(color = leafColor.copy(alpha = 0.9f), topLeft = Offset(cx + spreadW * 0.04f, topY + stemHeight * 0.24f), size = Size(spreadW * 0.42f * leafT, maxHeight * 0.15f))
            }
            PlantSpecies.SMALL_OAK -> {
                val r = spreadW * 0.26f * leafT
                drawCircle(color = leafColor.copy(alpha = 0.92f), radius = r, center = Offset(cx - spreadW * 0.24f, groundY - stemHeight * 0.74f))
                drawCircle(color = leafColor.copy(alpha = 0.92f), radius = r * 0.95f, center = Offset(cx + spreadW * 0.24f, groundY - stemHeight * 0.70f))
            }
            PlantSpecies.PEACE_LILY -> {
                for (dir in listOf(-1f, 1f)) {
                    val broad = Path().apply {
                        moveTo(cx, groundY - maxHeight * 0.05f)
                        quadraticTo(cx + dir * leafSpan * 1.1f, groundY - stemHeight * 0.50f, cx + dir * leafSpan * 0.92f, groundY - stemHeight * 0.68f)
                        quadraticTo(cx + dir * leafSpan * 0.35f, groundY - stemHeight * 0.25f, cx, groundY - maxHeight * 0.05f)
                        close()
                    }
                    drawPath(broad, color = leafColor)
                }
            }
            else -> {
                val leftLeaf = Path().apply {
                    moveTo(cx, midY)
                    quadraticTo(cx - leafSpan, midY - leafSpan * 0.65f, cx - leafSpan * 0.85f, midY - leafSpan * 0.12f)
                    quadraticTo(cx - leafSpan * 0.35f, midY + leafSpan * 0.12f, cx, midY)
                    close()
                }
                val rightLeaf = Path().apply {
                    moveTo(cx, midY - stemHeight * 0.08f)
                    quadraticTo(cx + leafSpan, midY - leafSpan * 0.7f, cx + leafSpan * 0.88f, midY - leafSpan * 0.15f)
                    quadraticTo(cx + leafSpan * 0.38f, midY + leafSpan * 0.08f, cx, midY - stemHeight * 0.08f)
                    close()
                }
                drawPath(leftLeaf, leafColor)
                drawPath(rightLeaf, leafColor)
            }
        }
    }

    if (bloomT > 0.02f) {
        when (species) {
            PlantSpecies.SUNFLOWER -> {
                val r = spreadW * 0.28f * bloomT
                val petalColor = if (dark) Color(0xFFF3C65F) else Color(0xFFE7A935)
                val innerPetal = if (dark) Color(0xFFF6D98B) else Color(0xFFF2BE54)
                for (i in 0 until 14) {
                    val deg = i * (360f / 14f)
                    rotate(degrees = deg, pivot = Offset(cx, topY)) {
                        drawOval(
                            color = if (i % 2 == 0) petalColor else innerPetal,
                            topLeft = Offset(cx - r * 0.17f, topY - r * 1.18f),
                            size = Size(r * 0.34f, r * 0.76f)
                        )
                    }
                }
                drawCircle(if (dark) Color(0xFF5D3B23) else Color(0xFF4D2E1A), radius = r * 0.56f, center = Offset(cx, topY))
                drawCircle(Color(0xFF8C6239), radius = r * 0.24f, center = Offset(cx - r * 0.12f, topY - r * 0.12f))
            }
            PlantSpecies.DAISY -> {
                val r = spreadW * 0.25f * bloomT
                val petalColor = if (dark) Color(0xFFF4F3EE) else Color(0xFFFFFFFF)
                for (i in 0 until 12) {
                    rotate(degrees = i * 30f, pivot = Offset(cx, topY)) {
                        drawOval(
                            color = petalColor,
                            topLeft = Offset(cx - r * 0.14f, topY - r * 1.12f),
                            size = Size(r * 0.28f, r * 0.74f)
                        )
                    }
                }
                drawCircle(Color(0xFFE3AF3C), radius = r * 0.42f, center = Offset(cx, topY))
                drawCircle(Color(0xFFF5D376), radius = r * 0.18f, center = Offset(cx - r * 0.1f, topY - r * 0.1f))
            }
            PlantSpecies.LAVENDER -> {
                val spikeColor = if (dark) Color(0xFFAC95DB) else Color(0xFF7B5EA7)
                val accentSpike = if (dark) Color(0xFFCBB8EE) else Color(0xFF9A7EC2)
                for (tier in 0..4) {
                    val y = topY + tier * (maxHeight * 0.062f)
                    val dx = spreadW * 0.09f * bloomT
                    drawOval(spikeColor, topLeft = Offset(cx - dx * 1.55f, y - dx * 0.5f), size = Size(dx * 1.3f, dx * 0.9f))
                    drawOval(accentSpike, topLeft = Offset(cx + dx * 0.25f, y - dx * 0.5f), size = Size(dx * 1.3f, dx * 0.9f))
                }
                drawOval(accentSpike, topLeft = Offset(cx - spreadW * 0.06f * bloomT, topY - maxHeight * 0.05f), size = Size(spreadW * 0.12f * bloomT, maxHeight * 0.07f * bloomT))
            }
            PlantSpecies.TULIP -> {
                val rw = spreadW * 0.23f * bloomT
                val rh = maxHeight * 0.21f * bloomT
                val cupColor = if (dark) Color(0xFFEA8D74) else Color(0xFFD16047)
                val innerCupColor = if (dark) Color(0xFFF2AA95) else Color(0xFFE37E64)
                val cup = Path().apply {
                    moveTo(cx - rw, topY - rh * 0.2f)
                    quadraticTo(cx - rw * 0.8f, topY + rh * 0.65f, cx, topY + rh * 0.62f)
                    quadraticTo(cx + rw * 0.8f, topY + rh * 0.65f, cx + rw, topY - rh * 0.2f)
                    lineTo(cx + rw * 0.35f, topY + rh * 0.05f)
                    lineTo(cx, topY - rh * 0.35f)
                    lineTo(cx - rw * 0.35f, topY + rh * 0.05f)
                    close()
                }
                drawPath(cup, cupColor)
                drawOval(
                    color = innerCupColor,
                    topLeft = Offset(cx - rw * 0.42f, topY - rh * 0.30f),
                    size = Size(rw * 0.84f, rh * 0.72f)
                )
            }
            PlantSpecies.FERN -> {
                // Curled fern fiddlehead crosier instead of flat circle
                val frondR = spreadW * 0.16f * bloomT
                drawArc(
                    color = leafColor,
                    startAngle = 140f,
                    sweepAngle = 290f,
                    useCenter = false,
                    topLeft = Offset(cx - frondR, topY - frondR * 0.8f),
                    size = Size(frondR * 1.9f, frondR * 1.9f),
                    style = Stroke(width = stemStroke * 0.85f, cap = StrokeCap.Round)
                )
                drawCircle(
                    color = if (dark) Color(0xFF8CD3A6) else Color(0xFF4F8E6B),
                    radius = stemStroke * 0.9f * bloomT,
                    center = Offset(cx + frondR * 0.25f, topY + frondR * 0.18f)
                )
            }
            PlantSpecies.BONSAI -> {
                val crownW = spreadW * 0.62f * bloomT
                val highlightLeaf = if (dark) Color(0xFF89CFA2) else Color(0xFF427D5B)
                drawOval(color = leafColor, topLeft = Offset(cx - crownW * 0.56f, topY - maxHeight * 0.13f), size = Size(crownW, maxHeight * 0.20f))
                drawOval(color = highlightLeaf, topLeft = Offset(cx - crownW * 0.36f, topY - maxHeight * 0.17f), size = Size(crownW * 0.70f, maxHeight * 0.14f))
                drawOval(color = leafColor, topLeft = Offset(cx + spreadW * 0.06f, topY + maxHeight * 0.04f), size = Size(crownW * 0.48f, maxHeight * 0.12f))
            }
            PlantSpecies.CHERRY_BLOSSOM -> {
                val blossom = if (dark) Color(0xFFF6B4C4) else Color(0xFFE78EA5)
                val r = spreadW * 0.26f * bloomT
                val centers = listOf(Offset(cx, topY), Offset(cx - r * 0.7f, topY + r * 0.3f), Offset(cx + r * 0.75f, topY + r * 0.25f))
                for (c in centers) {
                    for (p in 0 until 5) {
                        rotate(degrees = p * 72f, pivot = c) {
                            drawOval(
                                color = blossom,
                                topLeft = Offset(c.x - r * 0.16f, c.y - r * 0.56f),
                                size = Size(r * 0.32f, r * 0.44f)
                            )
                        }
                    }
                    drawCircle(Color(0xFFF3D27A), radius = r * 0.14f, center = c)
                }
            }
            PlantSpecies.SMALL_OAK -> {
                val r = spreadW * 0.28f * bloomT
                val canopyDeep = if (dark) Color(0xFF47885C) else Color(0xFF234D32)
                val canopyLight = if (dark) Color(0xFF83C696) else Color(0xFF487E59)
                drawCircle(color = canopyDeep, radius = r * 1.05f, center = Offset(cx, topY + r * 0.12f))
                drawCircle(color = leafColor, radius = r * 0.9f, center = Offset(cx - r * 0.62f, topY + r * 0.26f))
                drawCircle(color = canopyLight, radius = r * 0.85f, center = Offset(cx + r * 0.56f, topY + r * 0.18f))
                drawOval(
                    color = if (dark) Color(0xFFE0B46C) else Color(0xFFB57C35),
                    topLeft = Offset(cx + r * 0.22f, topY + r * 0.22f),
                    size = Size(r * 0.28f, r * 0.36f)
                )
            }
            PlantSpecies.PEACE_LILY -> {
                val sw = spreadW * 0.25f * bloomT
                val sh = maxHeight * 0.24f * bloomT
                val spatheColor = if (dark) Color(0xFFF3F4EE) else Color(0xFFFFFFFF)
                val shadeColor = if (dark) Color(0xFFDCE5DB) else Color(0xFFE4ECE2)
                val spathe = Path().apply {
                    moveTo(cx, topY + sh * 0.45f)
                    cubicTo(cx - sw * 1.15f, topY + sh * 0.12f, cx - sw * 0.95f, topY - sh * 0.62f, cx + sw * 0.12f, topY - sh * 0.92f)
                    cubicTo(cx + sw * 1.05f, topY - sh * 0.38f, cx + sw * 0.92f, topY + sh * 0.28f, cx, topY + sh * 0.45f)
                    close()
                }
                drawPath(spathe, color = spatheColor)
                drawOval(
                    color = shadeColor,
                    topLeft = Offset(cx - sw * 0.22f, topY - sh * 0.30f),
                    size = Size(sw * 0.44f, sh * 0.62f)
                )
                drawOval(
                    color = if (dark) Color(0xFFF2D27A) else Color(0xFFE0B143),
                    topLeft = Offset(cx - sw * 0.13f, topY - sh * 0.42f),
                    size = Size(sw * 0.26f, sh * 0.58f)
                )
            }
            PlantSpecies.SUCCULENT -> Unit
        }
    }
}

/**
 * Scenic Living Garden Sanctuary showing every real earned plant from completed focus sessions.
 * No synthetic plants are fabricated: an empty garden shows quiet prepared beds.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LivingGardenSanctuaryCard(
    sessions: List<Session>,
    garden: GardenSummary,
    modifier: Modifier = Modifier
) {
    val extras = LocalFocusExtras.current
    val dark = extras.isDark
    val completedPlants = remember(sessions) {
        sessions.filter { LivingPlantGrowth.isEligibleCompletedSession(it.kind, it.actual, it.duration, it.finished) }
            .distinctBy { it.id }
            .sortedByDescending { it.start }
            .map { s ->
                val sp = LivingPlantGrowth.speciesForSession(s.id, s.subject, s.intention)
                Triple(s, sp, 1f)
            }
    }
    var selectedIdx by remember(completedPlants.size) { mutableIntStateOf(0) }
    val zone = ZoneId.systemDefault()

    BotanicalCard(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(stringResource(R.string.garden_living_title), style = MaterialTheme.typography.titleLarge)
            Surface(shape = RoundedCornerShape(14.dp), color = extras.matchaSoft) {
                Text(
                    text = "${completedPlants.size}",
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        }

        // Layered living sanctuary landscape canvas (no grid of terracotta pots)
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(172.dp)
        ) {
            val w = size.width
            val h = size.height
            drawRoundRect(
                color = if (dark) Color(0xFF15251D) else Color(0xFFF0F5EA),
                cornerRadius = CornerRadius(24f, 24f)
            )
            // Warm sanctuary sun/moon
            drawCircle(
                color = if (dark) Color(0xFF394E3E) else Color(0xFFF5DEAC),
                radius = h * 0.16f,
                center = Offset(w * 0.80f, h * 0.25f)
            )
            // Far sage hill
            val farHill = Path().apply {
                moveTo(0f, h)
                lineTo(0f, h * 0.62f)
                quadraticTo(w * 0.32f, h * 0.36f, w * 0.68f, h * 0.58f)
                quadraticTo(w * 0.86f, h * 0.66f, w, h * 0.50f)
                lineTo(w, h)
                close()
            }
            drawPath(farHill, if (dark) Color(0xFF1E372A) else Color(0xFFD5E6CC))

            // Near meadow bed
            val nearHill = Path().apply {
                moveTo(0f, h)
                lineTo(0f, h * 0.74f)
                quadraticTo(w * 0.45f, h * 0.60f, w, h * 0.72f)
                lineTo(w, h)
                close()
            }
            drawPath(nearHill, if (dark) Color(0xFF284737) else Color(0xFFBDD8B4))

            // Winding limestone garden path
            val gardenPath = Path().apply {
                moveTo(w * 0.42f, h)
                quadraticTo(w * 0.48f, h * 0.83f, w * 0.56f, h * 0.73f)
                lineTo(w * 0.61f, h * 0.73f)
                quadraticTo(w * 0.55f, h * 0.86f, w * 0.53f, h)
                close()
            }
            drawPath(gardenPath, if (dark) Color(0xFF424E45) else Color(0xFFECEAE0))

            if (completedPlants.isEmpty()) {
                drawSoilBed(w * 0.50f, h * 0.82f, 34f, 12f, dark)
                // Empty garden: prepared soil, not an unearned plant.
            } else {
                completedPlants.take(18).forEachIndexed { idx, (_, species, scaleFactor) ->
                    val col = idx % 6
                    val row = idx / 6
                    val px = w * (0.12f + col * 0.152f + (if (row % 2 == 1) 0.04f else 0f))
                    val py = h * (0.68f + row * 0.11f).coerceAtMost(0.92f)
                    val maxH = h * (0.38f + scaleFactor * 0.14f)
                    drawSpeciesSpecimen(
                        species = species,
                        cx = px,
                        groundY = py,
                        maxHeight = maxH,
                        spreadW = w * 0.11f,
                        growth = scaleFactor,
                        dark = dark
                    )
                }
            }
        }

        if (completedPlants.isEmpty()) {
            Text(
                text = stringResource(R.string.garden_living_empty),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                completedPlants.take(8).forEachIndexed { idx, (sess, sp, _) ->
                    val picked = selectedIdx == idx
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (picked) MaterialTheme.colorScheme.primary else extras.matchaSoft,
                        border = BorderStroke(1.dp, extras.hairlineBorder),
                        modifier = Modifier.clickable { selectedIdx = idx }
                    ) {
                        val dispSubj = if (sess.subject == "General") stringResource(R.string.subject_general) else sess.subject
                        Text(
                            text = "${plantSpeciesLabel(sp)} · $dispSubj",
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Medium,
                            color = if (picked) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onPrimaryContainer,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            val focused = completedPlants.getOrNull(selectedIdx)
            if (focused != null) {
                val (sess, sp, _) = focused
                val dateStr = remember(sess.start) {
                    Instant.ofEpochMilli(sess.start).atZone(zone).toLocalDate().toString()
                }
                val mins = (sess.actual / MINUTE_MS).toInt()
                val dispSubj = if (sess.subject == "General") stringResource(R.string.subject_general) else sess.subject
                Text(
                    text = "${plantSpeciesLabel(sp)} · $dispSubj · ${localizedCompactMinutes(mins)} · $dateStr",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}
