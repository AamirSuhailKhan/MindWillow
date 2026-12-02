package com.stillfocus.app

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.util.AttributeSet
import android.view.View
import androidx.core.graphics.toColorInt

enum class ShieldArtVariant {
    SANCTUARY,
    TIMED_BLOCK,
    SHORTS_GUARD,
    STUDY_MODE,
    KIDS_WOODLAND,
    MINDFUL_PAUSE
}

/**
 * Lightweight native Android Canvas illustration for the Accessibility blocking overlay.
 * Pre-allocates Paint/Path objects outside onDraw to guarantee zero allocation during frames.
 */
class GardenShieldArtView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {
    private var darkTheme: Boolean = false
    private var variant: ShieldArtVariant = ShieldArtVariant.SANCTUARY

    constructor(
        context: Context,
        darkTheme: Boolean,
        variant: ShieldArtVariant
    ) : this(context, null) {
        this.darkTheme = darkTheme
        this.variant = variant
        applyPalette()
    }
    private val skyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val hillPaintBack = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val hillPaintFront = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val stemPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val leafPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val bloomPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val sunPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }

    private val backHillPath = Path()
    private val frontHillPath = Path()
    private val stemPath = Path()
    private val leafLeftPath = Path()
    private val leafRightPath = Path()

    init {
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
        applyPalette()
    }

    private fun applyPalette() {
        when (variant) {
            ShieldArtVariant.KIDS_WOODLAND -> {
                skyPaint.color = (if (darkTheme) "#1B2820" else "#F4EFE4").toColorInt()
                sunPaint.color = (if (darkTheme) "#4D3B1D" else "#F3D79B").toColorInt()
                hillPaintBack.color = (if (darkTheme) "#24392C" else "#DDE9D5").toColorInt()
                hillPaintFront.color = (if (darkTheme) "#2D4735" else "#C6DBC0").toColorInt()
                stemPaint.color = (if (darkTheme) "#84B990" else "#2F5B40").toColorInt()
                leafPaint.color = (if (darkTheme) "#5E9970" else "#4C7D5A").toColorInt()
                bloomPaint.color = (if (darkTheme) "#F0C37C" else "#DFA655").toColorInt()
            }
            ShieldArtVariant.STUDY_MODE -> {
                skyPaint.color = (if (darkTheme) "#162427" else "#EEF6F8").toColorInt()
                sunPaint.color = (if (darkTheme) "#2A4A53" else "#CBE3EA").toColorInt()
                hillPaintBack.color = (if (darkTheme) "#1D3237" else "#D9EBF0").toColorInt()
                hillPaintFront.color = (if (darkTheme) "#244046" else "#C5DFDF").toColorInt()
                stemPaint.color = (if (darkTheme) "#88C9D8" else "#215564").toColorInt()
                leafPaint.color = (if (darkTheme) "#4D8E9B" else "#3D7A87").toColorInt()
                bloomPaint.color = (if (darkTheme) "#BCE6EF" else "#8CC2D0").toColorInt()
            }
            ShieldArtVariant.SHORTS_GUARD -> {
                skyPaint.color = (if (darkTheme) "#24191E" else "#FBF3F4").toColorInt()
                sunPaint.color = (if (darkTheme) "#4B2A35" else "#F1D4DA").toColorInt()
                hillPaintBack.color = (if (darkTheme) "#2C2026" else "#F2E2E6").toColorInt()
                hillPaintFront.color = (if (darkTheme) "#382730" else "#E6D0D6").toColorInt()
                stemPaint.color = (if (darkTheme) "#D79AAA" else "#743448").toColorInt()
                leafPaint.color = (if (darkTheme) "#945668" else "#9E586B").toColorInt()
                bloomPaint.color = (if (darkTheme) "#F0B9C6" else "#C77D90").toColorInt()
            }
            ShieldArtVariant.TIMED_BLOCK -> {
                skyPaint.color = (if (darkTheme) "#1E1C17" else "#FAF3EA").toColorInt()
                sunPaint.color = (if (darkTheme) "#4A3623" else "#F3D9C4").toColorInt()
                hillPaintBack.color = (if (darkTheme) "#262820" else "#EDE3D5").toColorInt()
                hillPaintFront.color = (if (darkTheme) "#2D392C" else "#D7DFCE").toColorInt()
                stemPaint.color = (if (darkTheme) "#E0A682" else "#7F472B").toColorInt()
                leafPaint.color = (if (darkTheme) "#638C6B" else "#486B4F").toColorInt()
                bloomPaint.color = (if (darkTheme) "#F2C5A5" else "#C87F5B").toColorInt()
            }
            ShieldArtVariant.MINDFUL_PAUSE,
            ShieldArtVariant.SANCTUARY -> {
                skyPaint.color = (if (darkTheme) "#14241C" else "#EFF5EA").toColorInt()
                sunPaint.color = (if (darkTheme) "#2B4A38" else "#DCECD0").toColorInt()
                hillPaintBack.color = (if (darkTheme) "#1B3126" else "#E0EBDA").toColorInt()
                hillPaintFront.color = (if (darkTheme) "#234032" else "#CCE0C6").toColorInt()
                stemPaint.color = (if (darkTheme) "#90C9A4" else "#234C3A").toColorInt()
                leafPaint.color = (if (darkTheme) "#5E9D76" else "#47654E").toColorInt()
                bloomPaint.color = (if (darkTheme) "#E6CB8E" else "#D7B46E").toColorInt()
            }
        }
    }

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return

        val corner = h * 0.22f
        canvas.drawRoundRect(0f, 0f, w, h, corner, corner, skyPaint)

        // Warm sanctuary horizon circle
        canvas.drawCircle(w * 0.72f, h * 0.36f, h * 0.26f, sunPaint)

        // Gentle layered hills
        backHillPath.reset()
        backHillPath.moveTo(0f, h)
        backHillPath.lineTo(0f, h * 0.72f)
        backHillPath.quadTo(w * 0.34f, h * 0.48f, w * 0.74f, h * 0.68f)
        backHillPath.quadTo(w * 0.88f, h * 0.75f, w, h * 0.65f)
        backHillPath.lineTo(w, h)
        backHillPath.close()
        canvas.drawPath(backHillPath, hillPaintBack)

        frontHillPath.reset()
        frontHillPath.moveTo(0f, h)
        frontHillPath.lineTo(0f, h * 0.82f)
        frontHillPath.quadTo(w * 0.42f, h * 0.65f, w, h * 0.78f)
        frontHillPath.lineTo(w, h)
        frontHillPath.close()
        canvas.drawPath(frontHillPath, hillPaintFront)

        // Central botanical stem + leaves + bud/petal
        val cx = w * 0.5f
        val baseY = h * 0.88f
        val topY = h * 0.24f
        stemPaint.strokeWidth = (h * 0.045f).coerceAtLeast(3f)
        stemPath.reset()
        stemPath.moveTo(cx, baseY)
        stemPath.quadTo(cx - w * 0.03f, h * 0.54f, cx, topY)
        canvas.drawPath(stemPath, stemPaint)

        leafLeftPath.reset()
        leafLeftPath.moveTo(cx, h * 0.62f)
        leafLeftPath.quadTo(cx - w * 0.16f, h * 0.50f, cx - w * 0.12f, h * 0.38f)
        leafLeftPath.quadTo(cx - w * 0.04f, h * 0.44f, cx, h * 0.62f)
        canvas.drawPath(leafLeftPath, leafPaint)

        leafRightPath.reset()
        leafRightPath.moveTo(cx, h * 0.54f)
        leafRightPath.quadTo(cx + w * 0.16f, h * 0.42f, cx + w * 0.13f, h * 0.30f)
        leafRightPath.quadTo(cx + w * 0.04f, h * 0.37f, cx, h * 0.54f)
        canvas.drawPath(leafRightPath, leafPaint)

        // Crown petals / blossom
        val budR = h * 0.095f
        canvas.drawCircle(cx - budR * 0.55f, topY + budR * 0.2f, budR * 0.72f, leafPaint)
        canvas.drawCircle(cx + budR * 0.55f, topY + budR * 0.2f, budR * 0.72f, leafPaint)
        canvas.drawCircle(cx, topY - budR * 0.2f, budR * 0.9f, bloomPaint)
    }
}
