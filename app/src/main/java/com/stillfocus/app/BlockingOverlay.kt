package com.stillfocus.app

import android.animation.ObjectAnimator
import android.animation.PropertyValuesHolder
import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.AttributeSet
import android.view.Gravity
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.animation.AccelerateDecelerateInterpolator
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.core.graphics.toColorInt
import androidx.core.view.ViewCompat

data class OverlayHandles(
    val root: View,
    val remainingView: TextView,
    val haloAnimator: ObjectAnimator?,
    val appReasonView: TextView? = null,
    val settingsButton: Button? = null,
    val emergencyButton: Button? = null,
    val cleanup: () -> Unit = {},
    val modeView: TextView? = null,
    val studyButton: Button? = null,
    val badgeView: TextView? = null,
    val guidanceView: TextView? = null,
    val headlineView: TextView? = null,
    val quoteView: TextView? = null,
    val cardContainer: LinearLayout? = null,
    val iconFrame: FrameLayout? = null,
    val cardStrokePx: Int = 2,
    val corner24Px: Int = 24,
    val corner28Px: Int = 28,
    val corner16Px: Int = 16,
    val compactMode: Int = 0
)

data class FloatingPillHandles(
    val root: LinearLayout,
    val labelView: PillTouchTextView,
    val hideButton: TextView
)

/**
 * Custom accessible pill view overriding performClick cleanly to eliminate
 * ClickableViewAccessibility warnings while supporting drag-vs-tap semantics.
 */
class PillTouchTextView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : TextView(context, attrs) {
    var onDragDelta: ((Int, Int) -> Unit)? = null
    var onDragFinished: (() -> Unit)? = null
    var onSingleTap: (() -> Unit)? = null

    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop
    private var downRawX = 0f
    private var downRawY = 0f
    private var lastRawX = 0f
    private var lastRawY = 0f
    private var dragging = false

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downRawX = event.rawX
                downRawY = event.rawY
                lastRawX = event.rawX
                lastRawY = event.rawY
                dragging = false
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                val totalDx = event.rawX - downRawX
                val totalDy = event.rawY - downRawY
                if (!dragging && kotlin.math.hypot(totalDx.toDouble(), totalDy.toDouble()) > touchSlop) {
                    dragging = true
                }
                if (dragging) {
                    val stepDx = (event.rawX - lastRawX).toInt()
                    val stepDy = (event.rawY - lastRawY).toInt()
                    lastRawX = event.rawX
                    lastRawY = event.rawY
                    onDragDelta?.invoke(stepDx, stepDy)
                }
                return true
            }
            MotionEvent.ACTION_UP -> {
                val wasDragging = dragging
                dragging = false
                if (wasDragging) {
                    onDragFinished?.invoke()
                } else {
                    performClick()
                }
                return true
            }
            MotionEvent.ACTION_CANCEL -> {
                val wasDragging = dragging
                dragging = false
                if (wasDragging) onDragFinished?.invoke()
                return true
            }
        }
        return super.onTouchEvent(event)
    }

    override fun performClick(): Boolean {
        super.performClick()
        onSingleTap?.invoke()
        return true
    }
}

private data class BlockingShieldStyle(
    val cardBg: String,
    val cardStroke: String,
    val accentBg: String,
    val accentInk: String,
    val badgeText: String,
    val guidanceText: String
)

private fun resolveShieldStyle(
    context: Context,
    reasonCode: String,
    strict: Boolean,
    darkTheme: Boolean
): BlockingShieldStyle {
    val badgeRes = when {
        reasonCode in setOf("daily_limit_reached", "kids_app_limit") -> R.string.overlay_badge_daily_limit
        reasonCode == "launch_limit_reached" -> R.string.overlay_badge_launch_limit
        reasonCode == "timed_app_block" -> R.string.overlay_badge_timed_block
        reasonCode in setOf("shorts_blocked", "reels_blocked") -> R.string.overlay_badge_short_video
        reasonCode.startsWith("youtube_") -> R.string.overlay_badge_yt_study
        reasonCode == "website_unverified" -> R.string.overlay_badge_unknown_site
        reasonCode in setOf("website_blocked", "safe_browsing_blocked", "kids_safe_browsing", "unsupported_browser") -> R.string.overlay_badge_browser
        reasonCode.startsWith("kids_") -> R.string.overlay_badge_kids
        reasonCode == "schedule_boundary" -> R.string.overlay_badge_schedule
        strict -> R.string.overlay_badge_strict
        else -> R.string.overlay_badge_focus
    }
    val guidanceRes = when {
        reasonCode.startsWith("kids_") -> R.string.overlay_guidance_kids
        reasonCode == "timed_app_block" -> R.string.overlay_guidance_timed_block
        reasonCode == "website_unverified" -> R.string.overlay_guidance_unknown_site
        reasonCode.startsWith("youtube_") -> R.string.overlay_guidance_yt_study
        reasonCode in setOf("shorts_blocked", "reels_blocked") -> R.string.overlay_guidance_short_video
        strict -> R.string.overlay_guidance_strict
        else -> R.string.overlay_guidance_default
    }
    return when {
        reasonCode == "timed_app_block" -> BlockingShieldStyle(
            cardBg = if (darkTheme) "#1A1B16" else "#FFFDF9",
            cardStroke = if (darkTheme) "#4E3A2B" else "#E9D2C0",
            accentBg = if (darkTheme) "#38261B" else "#F7E4D5",
            accentInk = if (darkTheme) "#F1BEA0" else "#743B21",
            badgeText = context.getString(badgeRes),
            guidanceText = context.getString(guidanceRes)
        )
        reasonCode in setOf("daily_limit_reached", "launch_limit_reached", "kids_app_limit") -> BlockingShieldStyle(
            cardBg = if (darkTheme) "#1C1A17" else "#FFFCFA",
            cardStroke = if (darkTheme) "#4D3327" else "#ECCFC1",
            accentBg = if (darkTheme) "#362119" else "#F6DFD3",
            accentInk = if (darkTheme) "#F2BFA9" else "#6B3420",
            badgeText = context.getString(badgeRes),
            guidanceText = context.getString(guidanceRes)
        )
        reasonCode in setOf("shorts_blocked", "reels_blocked") -> BlockingShieldStyle(
            cardBg = if (darkTheme) "#1D171B" else "#FFFBFC",
            cardStroke = if (darkTheme) "#4B2B36" else "#E9C9D2",
            accentBg = if (darkTheme) "#361E26" else "#F3DCE2",
            accentInk = if (darkTheme) "#EEB5C4" else "#682B3D",
            badgeText = context.getString(badgeRes),
            guidanceText = context.getString(guidanceRes)
        )
        reasonCode.startsWith("youtube_") || reasonCode in setOf("website_blocked", "website_unverified", "safe_browsing_blocked", "kids_safe_browsing", "unsupported_browser") -> BlockingShieldStyle(
            cardBg = if (darkTheme) "#142024" else "#FAFDFF",
            cardStroke = if (darkTheme) "#2A4752" else "#C6DCE4",
            accentBg = if (darkTheme) "#1E333B" else "#D2E5EB",
            accentInk = if (darkTheme) "#CBE9F2" else "#193844",
            badgeText = context.getString(badgeRes),
            guidanceText = context.getString(guidanceRes)
        )
        reasonCode.startsWith("kids_") -> BlockingShieldStyle(
            cardBg = if (darkTheme) "#1A1B14" else "#FFFDF8",
            cardStroke = if (darkTheme) "#4B3C22" else "#E6D5B6",
            accentBg = if (darkTheme) "#3A2D1C" else "#F6E8CE",
            accentInk = if (darkTheme) "#E7C186" else "#5C3D12",
            badgeText = context.getString(badgeRes),
            guidanceText = context.getString(guidanceRes)
        )
        reasonCode == "schedule_boundary" -> BlockingShieldStyle(
            cardBg = if (darkTheme) "#191822" else "#FCFBFD",
            cardStroke = if (darkTheme) "#3D3654" else "#D5CEE6",
            accentBg = if (darkTheme) "#2B263D" else "#D9D2EC",
            accentInk = if (darkTheme) "#DBD4F0" else "#2E2647",
            badgeText = context.getString(badgeRes),
            guidanceText = context.getString(guidanceRes)
        )
        else -> BlockingShieldStyle(
            cardBg = if (darkTheme) "#16241D" else "#FFFEFC",
            cardStroke = if (darkTheme) "#2B3E33" else "#DDE0D5",
            accentBg = if (darkTheme) "#234736" else "#E4EFE0",
            accentInk = if (darkTheme) "#8FC7A2" else "#204A39",
            badgeText = context.getString(badgeRes),
            guidanceText = context.getString(guidanceRes)
        )
    }
}

private enum class OverlaySizeTier {
    FULL,
    COMPACT_SPLIT,
    MICRO
}

private fun resolveOverlaySizeTier(
    context: Context,
    px: (Int) -> Int,
    paneWidthPx: Int,
    paneHeightPx: Int
): OverlaySizeTier {
    val dm = context.resources.displayMetrics
    val w = if (paneWidthPx > 0) paneWidthPx else dm.widthPixels
    val h = if (paneHeightPx > 0) paneHeightPx else dm.heightPixels
    return when {
        w < px(240) || h < px(240) -> OverlaySizeTier.MICRO
        h < px(540) -> OverlaySizeTier.COMPACT_SPLIT
        else -> OverlaySizeTier.FULL
    }
}

object BlockingOverlay {
    fun build(
        context: Context,
        appName: String,
        reasonText: String,
        remainingText: String?,
        showEmergency: Boolean = true,
        reduceMotion: Boolean = false,
        darkTheme: Boolean = false,
        onReturnHome: () -> Unit,
        onEmergency: () -> Unit,
        onOpenSettings: () -> Unit,
        appIcon: android.graphics.drawable.Drawable? = null,
        modeName: String? = null,
        showStudyLibrary: Boolean = false,
        onOpenStudyLibrary: () -> Unit = {},
        reasonCode: String = "focus_block",
        strict: Boolean = false,
        customQuote: String = "",
        paneWidthPx: Int = 0,
        paneHeightPx: Int = 0
    ): OverlayHandles {
        val dp = context.resources.displayMetrics.density
        fun px(v: Int): Int = (v * dp).toInt()
        val sizeTier = resolveOverlaySizeTier(context, ::px, paneWidthPx, paneHeightPx)
        val isMicro = sizeTier == OverlaySizeTier.MICRO
        val isCompact = sizeTier == OverlaySizeTier.COMPACT_SPLIT

        val style = resolveShieldStyle(context, reasonCode, strict, darkTheme)
        val brandInk = style.accentInk
        val titleInk = if (darkTheme) "#EAF1EA" else "#203C30"
        val bodyInk = if (darkTheme) "#B8C7BC" else "#5D6E62"
        val haloFill = if (darkTheme) "#338FC7A2" else "#55C5D8B3"
        val primaryBg = if (darkTheme) "#8FC7A2" else "#204A39"
        val primaryFg = if (darkTheme) "#0B2A1C".toColorInt() else Color.WHITE
        val secondaryBg = if (darkTheme) "#203229" else "#EFEFE8"
        val secondaryStroke = if (darkTheme) "#2B3E33" else "#D6DACD"
        val emergencyStroke = if (darkTheme) "#3D5547" else "#C8D0C2"

        val root = createRootContainer(
            context, ::px, darkTheme, onReturnHome,
            hPadDp = if (isMicro) 6 else if (isCompact) 12 else 20,
            vPadDp = if (isMicro) 6 else if (isCompact) 10 else 28
        )
        val scroll = createScrollContainer(context)
        val card = createCard(
            context, ::px, bgHex = style.cardBg, strokeHex = style.cardStroke,
            hPadDp = if (isMicro) 10 else if (isCompact) 16 else 24,
            topPadDp = if (isMicro) 10 else if (isCompact) 14 else 28,
            bottomPadDp = if (isMicro) 10 else if (isCompact) 14 else 24,
            cornerDp = if (isMicro) 16 else if (isCompact) 22 else 28
        )

        val headerRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }
        val brandPill = createLabel(
            context, ::px,
            if (isMicro) context.getString(R.string.app_name) else context.getString(R.string.overlay_brand),
            if (isMicro) 11f else 11f,
            brandInk, bold = true
        ).apply {
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT)
            setPadding(px(if (isMicro) 4 else 8), px(2), px(if (isMicro) 4 else 8), px(2))
            maxLines = 1
        }
        val badgeView = createLabel(context, ::px, style.badgeText, 12f, style.accentInk, bold = true).apply {
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                marginStart = px(6)
            }
            setPadding(px(12), px(5), px(12), px(5))
            background = GradientDrawable().apply {
                setColor(style.accentBg.toColorInt())
                cornerRadius = px(999).toFloat()
            }
            visibility = View.GONE
        }
        headerRow.addView(brandPill)
        headerRow.addView(badgeView)
        card.addView(headerRow)

        if (!isMicro && !isCompact) {
            val artVariant = when {
                reasonCode.startsWith("kids_") -> ShieldArtVariant.KIDS_WOODLAND
                reasonCode == "timed_app_block" -> ShieldArtVariant.TIMED_BLOCK
                reasonCode in setOf("shorts_blocked", "reels_blocked") -> ShieldArtVariant.SHORTS_GUARD
                reasonCode.startsWith("youtube_") || reasonCode in setOf("website_blocked", "website_unverified", "safe_browsing_blocked", "unsupported_browser") -> ShieldArtVariant.STUDY_MODE
                else -> ShieldArtVariant.SANCTUARY
            }
            card.addView(
                GardenShieldArtView(context, darkTheme, artVariant).apply {
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        px(64)
                    ).apply { topMargin = px(12) }
                }
            )
        }

        val iconDp = if (isCompact) 48 else 88
        val haloDp = if (isCompact) 44 else 64
        val (halo, haloAnimator) = if (!isMicro && appIcon == null) {
            createBreathingHalo(
                context = context,
                px = ::px,
                sizeDp = haloDp,
                durationMs = 2400L,
                reduceMotion = reduceMotion,
                fillHex = haloFill,
                strokeHex = brandInk,
                iconTintHex = brandInk
            )
        } else {
            null to null
        }
        var iconFrame: FrameLayout? = null
        if (!isMicro && appIcon != null) {
            iconFrame = FrameLayout(context).apply {
                setPadding(px(if (isCompact) 8 else 12), px(if (isCompact) 8 else 12), px(if (isCompact) 8 else 12), px(if (isCompact) 8 else 12))
                background = GradientDrawable().apply {
                    setColor(style.accentBg.toColorInt())
                    cornerRadius = px(if (isCompact) 14 else 24).toFloat()
                    setStroke(px(1), style.cardStroke.toColorInt())
                }
                layoutParams = LinearLayout.LayoutParams(px(iconDp), px(iconDp)).apply {
                    topMargin = px(if (isCompact) 8 else 18)
                    bottomMargin = px(if (isCompact) 4 else 8)
                }
                addView(
                    android.widget.ImageView(context).apply {
                        setImageDrawable(appIcon)
                        scaleType = android.widget.ImageView.ScaleType.FIT_CENTER
                        importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
                        layoutParams = FrameLayout.LayoutParams(-1, -1)
                    }
                )
            }
            card.addView(iconFrame)
        } else if (halo != null) {
            (halo.layoutParams as? LinearLayout.LayoutParams)?.apply {
                topMargin = px(if (isCompact) 8 else 16)
                bottomMargin = px(if (isCompact) 6 else 16)
            }
            card.addView(halo)
        }

        val modeView = createLabel(context, ::px, modeName.orEmpty(), if (isCompact) 12f else 13f, brandInk, topMarginDp = 2, bold = true).apply {
            visibility = if (isMicro || modeName.isNullOrBlank()) View.GONE else View.VISIBLE
        }
        card.addView(modeView)

        val headlineView = createLabel(
            context,
            ::px,
            if (isMicro) {
                appName.ifBlank { context.getString(R.string.overlay_compact_blocked) }
            } else if (appName.isNotBlank()) {
                context.getString(R.string.overlay_app_restricted_fmt, appName)
            } else {
                context.getString(R.string.overlay_headline)
            },
            if (isMicro) 12f else if (isCompact) 18f else 24f,
            titleInk,
            topMarginDp = if (isMicro) 4 else if (isCompact) 4 else 8,
            bold = true
        ).apply {
            if (isMicro) {
                maxLines = 1
                ellipsize = android.text.TextUtils.TruncateAt.END
            }
        }
        card.addView(headlineView)

        val appReasonView = createLabel(
            context, ::px,
            if (isMicro) "" else reasonText,
            if (isMicro) 11f else if (isCompact) 13f else 15f,
            brandInk,
            topMarginDp = if (isMicro) 2 else if (isCompact) 4 else 8,
            bold = !isMicro
        ).apply {
            if (isMicro) {
                visibility = View.GONE
            }
        }
        card.addView(appReasonView)

        val guidanceView = createLabel(context, ::px, style.guidanceText, 12f, bodyInk, topMarginDp = 4).apply {
            if (isMicro) visibility = View.GONE
            else if (isCompact) maxLines = 2
        }
        card.addView(guidanceView)

        val remainingView = createLabel(
            context, ::px, remainingText.orEmpty(),
            if (isCompact) 12f else 14f, style.accentInk,
            topMarginDp = if (isCompact) 6 else 12, bold = true
        ).apply {
            visibility = if (isMicro || remainingText.isNullOrBlank()) View.GONE else View.VISIBLE
        }
        remainingView.setPadding(px(12), px(if (isCompact) 6 else 10), px(12), px(if (isCompact) 6 else 10))
        remainingView.background = GradientDrawable().apply {
            setColor(style.accentBg.toColorInt())
            cornerRadius = px(16).toFloat()
        }
        card.addView(remainingView)

        val quoteText = if (!reasonCode.startsWith("kids_") && customQuote.isNotBlank()) {
            customQuote
        } else {
            context.getString(R.string.overlay_sanctuary_quote)
        }
        val quoteView = createLabel(context, ::px, quoteText, 14f, titleInk, topMarginDp = 12, bold = true).apply {
            if (isMicro || isCompact) visibility = View.GONE
        }
        card.addView(quoteView)
        card.addView(createLabel(context, ::px, context.getString(R.string.overlay_subhead), 12f, bodyInk, topMarginDp = 2).apply {
            if (isMicro || isCompact) visibility = View.GONE
        })

        card.addView(
            styledButton(
                context = context,
                px = ::px,
                label = context.getString(R.string.overlay_return_home),
                bgHex = primaryBg,
                textColor = primaryFg,
                cornerDp = 28,
                topDp = if (isMicro) 6 else if (isCompact) 10 else 20,
                minHeightDp = if (isMicro) 36 else if (isCompact) 44 else 50,
                vPadDp = if (isMicro) 6 else if (isCompact) 8 else 12,
                textSp = if (isMicro) 12f else if (isCompact) 14f else 15f,
                onClick = onReturnHome
            )
        )
        val studyButton = styledButton(
            context = context, px = ::px, label = context.getString(R.string.study_library_title),
            bgHex = secondaryBg, textColor = titleInk.toColorInt(), strokeHex = secondaryStroke,
            topDp = if (isCompact) 8 else 10,
            minHeightDp = if (isCompact) 42 else 50,
            vPadDp = if (isCompact) 8 else 12,
            textSp = if (isCompact) 14f else 15f,
            onClick = onOpenStudyLibrary
        ).apply { visibility = if (!isMicro && showStudyLibrary) View.VISIBLE else View.GONE }
        card.addView(studyButton)
        val settingsButton = styledButton(
            context = context,
            px = ::px,
            label = if (showEmergency) context.getString(R.string.overlay_open_settings)
            else context.getString(R.string.overlay_open_parent_area),
            bgHex = secondaryBg,
            textColor = titleInk.toColorInt(),
            strokeHex = secondaryStroke,
            cornerDp = 18,
            topDp = if (isCompact) 8 else 10,
            minHeightDp = if (isCompact) 42 else 50,
            vPadDp = if (isCompact) 8 else 12,
            textSp = if (isCompact) 14f else 15f,
            onClick = onOpenSettings
        ).apply {
            visibility = if (!isMicro && reasonCode.startsWith("kids_")) View.VISIBLE else View.GONE
        }
        card.addView(settingsButton)

        val emergencyButton = styledButton(
            context = context,
            px = ::px,
            label = context.getString(R.string.overlay_emergency),
            bgHex = "#00000000",
            textColor = bodyInk.toColorInt(),
            strokeHex = emergencyStroke,
            cornerDp = 18,
            topDp = if (isCompact) 8 else 10,
            minHeightDp = if (isCompact) 42 else 50,
            vPadDp = if (isCompact) 8 else 12,
            textSp = if (isCompact) 14f else 15f,
            onClick = onEmergency
        ).apply {
            visibility = if (!isMicro && showEmergency) View.VISIBLE else View.GONE
        }
        card.addView(emergencyButton)

        scroll.addView(card)
        root.addView(scroll)
        ViewCompat.setAccessibilityPaneTitle(root, "${style.badgeText}: $reasonText")
        return OverlayHandles(
            root = root,
            remainingView = remainingView,
            haloAnimator = haloAnimator,
            appReasonView = appReasonView,
            settingsButton = settingsButton,
            emergencyButton = emergencyButton,
            modeView = modeView,
            studyButton = studyButton,
            badgeView = badgeView,
            guidanceView = guidanceView,
            headlineView = headlineView,
            quoteView = quoteView,
            cardContainer = card,
            iconFrame = iconFrame,
            cardStrokePx = px(1).coerceAtLeast(1),
            corner24Px = px(24),
            corner28Px = px(28),
            corner16Px = px(16),
            compactMode = when (sizeTier) {
                OverlaySizeTier.MICRO -> 2
                OverlaySizeTier.COMPACT_SPLIT -> 1
                OverlaySizeTier.FULL -> 0
            }
        )
    }

    fun updateDecisionInPlace(
        handles: OverlayHandles,
        context: Context,
        reasonText: String,
        remainingText: String?,
        showEmergency: Boolean,
        modeName: String? = null,
        showStudyLibrary: Boolean = false,
        reasonCode: String = "focus_block",
        strict: Boolean = false,
        darkTheme: Boolean = false,
        customQuote: String = "",
        appName: String = ""
    ) {
        val isMicro = handles.compactMode == 2
        val style = resolveShieldStyle(context, reasonCode, strict, darkTheme)
        handles.cardContainer?.background = GradientDrawable().apply {
            setColor(style.cardBg.toColorInt())
            cornerRadius = handles.corner28Px.toFloat()
            setStroke(handles.cardStrokePx, style.cardStroke.toColorInt())
        }
        handles.iconFrame?.background = GradientDrawable().apply {
            setColor(style.accentBg.toColorInt())
            cornerRadius = handles.corner24Px.toFloat()
            setStroke(handles.cardStrokePx, style.cardStroke.toColorInt())
        }
        handles.badgeView?.apply {
            text = style.badgeText
            setTextColor(style.accentInk.toColorInt())
            background = GradientDrawable().apply {
                setColor(style.accentBg.toColorInt())
                cornerRadius = 999f * resources.displayMetrics.density
            }
            visibility = View.GONE
        }
        if (isMicro) {
            handles.headlineView?.text = appName.ifBlank { context.getString(R.string.overlay_compact_blocked) }
            handles.appReasonView?.visibility = View.GONE
        } else {
            handles.headlineView?.text = if (appName.isNotBlank()) {
                context.getString(R.string.overlay_app_restricted_fmt, appName)
            } else {
                context.getString(R.string.overlay_headline)
            }
            handles.appReasonView?.text = reasonText
            handles.appReasonView?.visibility = View.VISIBLE
        }
        handles.guidanceView?.apply {
            text = style.guidanceText
            visibility = if (isMicro) View.GONE else View.VISIBLE
        }
        handles.studyButton?.visibility = if (!isMicro && showStudyLibrary) View.VISIBLE else View.GONE
        handles.modeView?.apply {
            text = modeName.orEmpty()
            visibility = if (isMicro || modeName.isNullOrBlank()) View.GONE else View.VISIBLE
        }
        handles.remainingView.apply {
            text = remainingText.orEmpty()
            visibility = if (isMicro || remainingText.isNullOrBlank()) View.GONE else View.VISIBLE
            setTextColor(style.accentInk.toColorInt())
            background = GradientDrawable().apply {
                setColor(style.accentBg.toColorInt())
                cornerRadius = handles.corner16Px.toFloat()
            }
        }
        handles.quoteView?.apply {
            text = if (!reasonCode.startsWith("kids_") && customQuote.isNotBlank()) {
                customQuote
            } else {
                context.getString(R.string.overlay_sanctuary_quote)
            }
            visibility = if (handles.compactMode != 0) View.GONE else View.VISIBLE
        }
        handles.settingsButton?.apply {
            text = if (showEmergency) {
                context.getString(R.string.overlay_open_settings)
            } else {
                context.getString(R.string.overlay_open_parent_area)
            }
            visibility = if (!isMicro && reasonCode.startsWith("kids_")) View.VISIBLE else View.GONE
        }
        handles.emergencyButton?.visibility = if (!isMicro && showEmergency) View.VISIBLE else View.GONE
        ViewCompat.setAccessibilityPaneTitle(handles.root, "${style.badgeText}: $reasonText")
    }

    fun buildKidsYouTubeRedirect(
        context: Context,
        ytKidsInstalled: Boolean,
        reduceMotion: Boolean = false,
        darkTheme: Boolean = false,
        onOpenYouTubeKids: () -> Unit,
        onOpenParentArea: () -> Unit,
        onReturnHome: () -> Unit,
        paneWidthPx: Int = 0,
        paneHeightPx: Int = 0
    ): OverlayHandles {
        val dp = context.resources.displayMetrics.density
        fun px(v: Int): Int = (v * dp).toInt()
        val sizeTier = resolveOverlaySizeTier(context, ::px, paneWidthPx, paneHeightPx)
        val isMicro = sizeTier == OverlaySizeTier.MICRO
        val isCompact = sizeTier != OverlaySizeTier.FULL

        val cardBg = if (darkTheme) "#16241D" else "#F8F7F2"
        val cardStroke = if (darkTheme) "#2D4E5A" else "#BFD7DF"
        val skyInk = if (darkTheme) "#CBE9F2" else "#193844"
        val subInk = if (darkTheme) "#A8C6CF" else "#35535E"
        val noteInk = if (darkTheme) "#B8C7BC" else "#5D6E62"
        val haloFill = if (darkTheme) "#44284B57" else "#66D2E5EB"
        val primaryBg = if (darkTheme) "#8FC7A2" else "#204A39"
        val primaryFg = if (darkTheme) "#0B2A1C".toColorInt() else Color.WHITE
        val secBg = if (darkTheme) "#18323B" else "#D2E5EB"

        val root = createRootContainer(
            context, ::px, darkTheme, onReturnHome,
            hPadDp = if (isCompact) 12 else 20,
            vPadDp = if (isCompact) 10 else 28
        )
        val scroll = createScrollContainer(context)
        val card = createCard(
            context, ::px, bgHex = cardBg, strokeHex = cardStroke,
            hPadDp = if (isCompact) 14 else 24,
            topPadDp = if (isCompact) 12 else 28,
            bottomPadDp = if (isCompact) 12 else 24,
            cornerDp = if (isCompact) 20 else 28
        )

        val (halo, haloAnimator) = if (isCompact) {
            createBreathingHalo(
                context = context,
                px = ::px,
                sizeDp = 44,
                durationMs = 2600L,
                reduceMotion = reduceMotion,
                fillHex = haloFill,
                strokeHex = skyInk,
                iconTintHex = skyInk
            )
        } else null to null
        if (!isMicro && !isCompact) {
            card.addView(
                GardenShieldArtView(context, darkTheme, ShieldArtVariant.KIDS_WOODLAND).apply {
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        px(64)
                    ).apply { bottomMargin = px(12) }
                }
            )
        }
        halo?.let { card.addView(it) }

        card.addView(createLabel(context, ::px, context.getString(R.string.overlay_brand), 11f, skyInk, bold = true))
        card.addView(createLabel(context, ::px, context.getString(R.string.kids_yt_redirect_title), if (isCompact) 17f else 24f, skyInk, topMarginDp = if (isCompact) 4 else 8, bold = true))
        card.addView(createLabel(context, ::px, context.getString(R.string.kids_yt_redirect_desc), if (isCompact) 12f else 15f, subInk, topMarginDp = if (isCompact) 4 else 10).apply {
            if (isMicro) visibility = View.GONE
        })
        val noteView = createLabel(context, ::px, context.getString(R.string.kids_yt_disclaimer_short), 11f, noteInk, topMarginDp = 4).apply {
            if (isCompact) visibility = View.GONE
        }
        card.addView(noteView)

        card.addView(
            styledButton(
                context = context,
                px = ::px,
                label = if (ytKidsInstalled) context.getString(R.string.kids_open_yt_kids) else context.getString(R.string.kids_setup_required),
                bgHex = primaryBg,
                textColor = primaryFg,
                cornerDp = 28,
                topDp = if (isCompact) 10 else 22,
                minHeightDp = if (isCompact) 42 else 50,
                vPadDp = if (isCompact) 8 else 12,
                onClick = onOpenYouTubeKids
            ).apply {
                if (isMicro) visibility = View.GONE
            }
        )
        card.addView(
            styledButton(
                context = context,
                px = ::px,
                label = context.getString(R.string.overlay_return_home),
                bgHex = secBg,
                textColor = skyInk.toColorInt(),
                strokeHex = cardStroke,
                cornerDp = 18,
                topDp = if (isCompact) 8 else 10,
                minHeightDp = if (isMicro) 36 else if (isCompact) 42 else 50,
                vPadDp = if (isCompact) 8 else 12,
                onClick = onReturnHome
            )
        )
        card.addView(
            styledButton(
                context = context,
                px = ::px,
                label = context.getString(R.string.overlay_open_parent_area),
                bgHex = "#00000000",
                textColor = skyInk.toColorInt(),
                strokeHex = cardStroke,
                cornerDp = 18,
                topDp = 8,
                minHeightDp = if (isCompact) 40 else 50,
                vPadDp = if (isCompact) 8 else 12,
                onClick = onOpenParentArea
            ).apply {
                if (isMicro) visibility = View.GONE
            }
        )

        scroll.addView(card)
        root.addView(scroll)
        return OverlayHandles(root, noteView, haloAnimator)
    }

    fun buildMindfulPause(
        context: Context,
        appName: String,
        deadlineElapsedMs: Long,
        reduceMotion: Boolean = false,
        darkTheme: Boolean = false,
        onReturnHome: () -> Unit,
        onContinue: () -> Unit,
        paneWidthPx: Int = 0,
        paneHeightPx: Int = 0
    ): OverlayHandles {
        val dp = context.resources.displayMetrics.density
        fun px(v: Int): Int = (v * dp).toInt()
        val isCompact = resolveOverlaySizeTier(context, ::px, paneWidthPx, paneHeightPx) != OverlaySizeTier.FULL

        val cardBg = if (darkTheme) "#16241D" else "#F8F7F2"
        val cardStroke = if (darkTheme) "#524129" else "#E4D3B5"
        val amberInk = if (darkTheme) "#F5DBB6" else "#946421"
        val titleInk = if (darkTheme) "#EAF1EA" else "#203C30"
        val bodyInk = if (darkTheme) "#B8C7BC" else "#5D6E62"
        val haloFill = if (darkTheme) "#55322618" else "#66E9CA9C"
        val primaryBg = if (darkTheme) "#8FC7A2" else "#204A39"
        val primaryFg = if (darkTheme) "#0B2A1C".toColorInt() else Color.WHITE
        val secBg = if (darkTheme) "#203229" else "#EFEFE8"
        val secDisabledInk = if (darkTheme) "#85968B" else "#7B877E"
        val secStroke = if (darkTheme) "#2B3E33" else "#D6DACD"

        val root = createRootContainer(
            context, ::px, darkTheme, onReturnHome,
            hPadDp = if (isCompact) 12 else 20,
            vPadDp = if (isCompact) 10 else 28
        )
        val scroll = createScrollContainer(context)
        val card = createCard(
            context, ::px, bgHex = cardBg, strokeHex = cardStroke,
            hPadDp = if (isCompact) 16 else 24,
            topPadDp = if (isCompact) 14 else 28,
            bottomPadDp = if (isCompact) 14 else 24,
            cornerDp = if (isCompact) 20 else 28
        )

        if (!isCompact) {
            card.addView(
                GardenShieldArtView(context, darkTheme, ShieldArtVariant.MINDFUL_PAUSE).apply {
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        px(64)
                    ).apply { bottomMargin = px(12) }
                }
            )
        }
        val (halo, haloAnimator) = if (isCompact) {
            createBreathingHalo(
                context = context,
                px = ::px,
                sizeDp = 46,
                durationMs = 2500L,
                reduceMotion = reduceMotion,
                fillHex = haloFill,
                strokeHex = amberInk,
                iconTintHex = amberInk
            ).also { it.first.let { h -> card.addView(h) } }
        } else {
            null to null
        }

        val displayApp = appName.ifBlank { context.getString(R.string.app_name) }
        card.addView(createLabel(context, ::px, context.getString(R.string.overlay_brand), 11f, amberInk, bold = true))
        card.addView(createLabel(context, ::px, context.getString(R.string.pause_headline), if (isCompact) 18f else 25f, titleInk, topMarginDp = if (isCompact) 4 else 8, bold = true))
        card.addView(createLabel(context, ::px, context.getString(R.string.pause_subhead_fmt, displayApp), if (isCompact) 13f else 15f, bodyInk, topMarginDp = if (isCompact) 4 else 8))

        fun initialSecs(): Int = ((deadlineElapsedMs - SystemClock.elapsedRealtime() + 999L) / 1000L).toInt().coerceIn(0, 5)
        val countdownView = createLabel(
            context,
            ::px,
            context.getString(R.string.pause_countdown_fmt, initialSecs().coerceAtLeast(1)),
            16f,
            amberInk,
            topMarginDp = 10,
            bold = true
        )
        card.addView(countdownView)

        card.addView(
            styledButton(
                context = context,
                px = ::px,
                label = context.getString(R.string.overlay_return_home),
                bgHex = primaryBg,
                textColor = primaryFg,
                cornerDp = 28,
                topDp = 22,
                onClick = onReturnHome
            )
        )

        val continueBtn = styledButton(
            context = context,
            px = ::px,
            label = context.getString(R.string.pause_continue_btn),
            bgHex = secBg,
            textColor = secDisabledInk.toColorInt(),
            strokeHex = secStroke,
            cornerDp = 18,
            topDp = 10,
            onClick = onContinue
        )
        card.addView(continueBtn)

        fun applyPauseTick() {
            val secs = initialSecs()
            if (secs > 0) {
                countdownView.visibility = View.VISIBLE
                countdownView.text = context.getString(R.string.pause_countdown_fmt, secs)
                continueBtn.isEnabled = false
                continueBtn.alpha = 0.65f
                continueBtn.setTextColor(secDisabledInk.toColorInt())
            } else {
                countdownView.visibility = View.GONE
                continueBtn.isEnabled = true
                continueBtn.alpha = 1f
                continueBtn.setTextColor(titleInk.toColorInt())
            }
        }
        applyPauseTick()

        val timerHandler = Handler(Looper.getMainLooper())
        val ticker = object : Runnable {
            override fun run() {
                applyPauseTick()
                if (initialSecs() > 0) {
                    timerHandler.postDelayed(this, 250L)
                }
            }
        }
        if (initialSecs() > 0) {
            timerHandler.postDelayed(ticker, 250L)
        }

        scroll.addView(card)
        root.addView(scroll)
        return OverlayHandles(
            root = root,
            remainingView = countdownView,
            haloAnimator = haloAnimator,
            cleanup = { timerHandler.removeCallbacksAndMessages(null) }
        )
    }

    fun buildFloatingPill(
        context: Context,
        labelText: String,
        onDragDelta: (dx: Int, dy: Int) -> Unit = { _, _ -> },
        onDragFinished: () -> Unit = {},
        onTap: () -> Unit,
        onHide: () -> Unit = {}
    ): FloatingPillHandles {
        val dp = context.resources.displayMetrics.density
        fun px(v: Int): Int = (v * dp).toInt()
        val container = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = GradientDrawable().apply {
                setColor("#EB204A39".toColorInt())
                cornerRadius = px(24).toFloat()
                setStroke(px(1), "#99C5D8B3".toColorInt())
            }
            setPadding(px(12), px(4), px(6), px(4))
        }
        val labelView = PillTouchTextView(context).apply {
            text = labelText
            textSize = 12f
            setTextColor("#F8F7F2".toColorInt())
            setTypeface(typeface, android.graphics.Typeface.BOLD)
            setPadding(px(8), px(10), px(8), px(10))
            minimumHeight = px(48)
            gravity = Gravity.CENTER_VERTICAL
            contentDescription = labelText
            this.onDragDelta = onDragDelta
            this.onDragFinished = onDragFinished
            this.onSingleTap = onTap
        }
        val hideButton = TextView(context).apply {
            text = "\u2715"
            textSize = 14f
            setTextColor("#DDE6DA".toColorInt())
            gravity = Gravity.CENTER
            minimumWidth = px(48)
            minimumHeight = px(48)
            setPadding(px(8), px(8), px(8), px(8))
            contentDescription = context.getString(R.string.pill_hide_cd)
            accessibilityDelegate = object : View.AccessibilityDelegate() {
                override fun onInitializeAccessibilityNodeInfo(host: View, info: android.view.accessibility.AccessibilityNodeInfo) {
                    super.onInitializeAccessibilityNodeInfo(host, info)
                    info.className = Button::class.java.name
                }
            }
            setOnClickListener { onHide() }
        }
        container.addView(labelView)
        container.addView(hideButton)
        return FloatingPillHandles(container, labelView, hideButton)
    }

    private fun createRootContainer(
        context: Context,
        px: (Int) -> Int,
        darkTheme: Boolean,
        onBack: () -> Unit,
        hPadDp: Int = 20,
        vPadDp: Int = 28
    ): LinearLayout =
        object : LinearLayout(context) {
            override fun dispatchKeyEvent(event: KeyEvent): Boolean {
                if (event.keyCode == KeyEvent.KEYCODE_BACK && event.action == KeyEvent.ACTION_UP && !event.isCanceled) {
                    onBack()
                    return true
                }
                return super.dispatchKeyEvent(event)
            }

            override fun onTouchEvent(event: MotionEvent): Boolean {
                if (event.actionMasked == MotionEvent.ACTION_UP) {
                    performClick()
                }
                return true
            }

            override fun performClick(): Boolean = super.performClick()
        }.apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(px(hPadDp), px(vPadDp), px(hPadDp), px(vPadDp))
            setBackgroundColor((if (darkTheme) "#102019" else "#F8F7F2").toColorInt())
            isClickable = true
            isFocusable = true
            isFocusableInTouchMode = true
        }

    private fun createScrollContainer(context: Context): ScrollView =
        ScrollView(context).apply {
            isFillViewport = false
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }

    private fun createCard(
        context: Context,
        px: (Int) -> Int,
        bgHex: String = "#F8F7F2",
        strokeHex: String = "#DDE0D5",
        hPadDp: Int = 24,
        topPadDp: Int = 28,
        bottomPadDp: Int = 24,
        cornerDp: Int = 28
    ): LinearLayout =
        LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(px(hPadDp), px(topPadDp), px(hPadDp), px(bottomPadDp))
            background = GradientDrawable().apply {
                setColor(bgHex.toColorInt())
                cornerRadius = px(cornerDp).toFloat()
                setStroke(px(1), strokeHex.toColorInt())
            }
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }

    private fun createBreathingHalo(
        context: Context,
        px: (Int) -> Int,
        sizeDp: Int,
        durationMs: Long,
        reduceMotion: Boolean,
        fillHex: String = "#55C5D8B3",
        strokeHex: String = "#204A39",
        iconTintHex: String = "#204A39"
    ): Pair<View, ObjectAnimator?> {
        val container = android.widget.FrameLayout(context).apply {
            layoutParams = LinearLayout.LayoutParams(px(sizeDp), px(sizeDp)).apply {
                bottomMargin = px(16)
            }
        }
        val halo = View(context).apply {
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(fillHex.toColorInt())
                setStroke(px(2), strokeHex.toColorInt())
            }
            layoutParams = android.widget.FrameLayout.LayoutParams(
                android.widget.FrameLayout.LayoutParams.MATCH_PARENT,
                android.widget.FrameLayout.LayoutParams.MATCH_PARENT
            )
        }
        val icon = android.widget.ImageView(context).apply {
            setImageResource(R.drawable.ic_tile_focus)
            setColorFilter(iconTintHex.toColorInt())
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
            layoutParams = android.widget.FrameLayout.LayoutParams(px(28), px(28)).apply {
                gravity = Gravity.CENTER
            }
        }
        container.addView(halo)
        container.addView(icon)
        if (reduceMotion) return container to null
        val anim = ObjectAnimator.ofPropertyValuesHolder(
            halo,
            PropertyValuesHolder.ofFloat(View.SCALE_X, 0.88f, 1.12f),
            PropertyValuesHolder.ofFloat(View.SCALE_Y, 0.88f, 1.12f),
            PropertyValuesHolder.ofFloat(View.ALPHA, 0.65f, 1.0f)
        ).apply {
            duration = durationMs
            repeatCount = ObjectAnimator.INFINITE
            repeatMode = ObjectAnimator.REVERSE
            interpolator = AccelerateDecelerateInterpolator()
            start()
        }
        return container to anim
    }

    private fun createLabel(
        context: Context,
        px: (Int) -> Int,
        textStr: String,
        sizeSp: Float,
        colorHex: String,
        topMarginDp: Int = 0,
        bold: Boolean = false
    ): TextView = TextView(context).apply {
        text = textStr
        textSize = sizeSp
        gravity = Gravity.CENTER
        setTextColor(colorHex.toColorInt())
        if (bold) setTypeface(typeface, android.graphics.Typeface.BOLD)
        layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = px(topMarginDp) }
    }

    private fun styledButton(
        context: Context,
        px: (Int) -> Int,
        label: String,
        bgHex: String,
        textColor: Int,
        strokeHex: String? = null,
        cornerDp: Int = 18,
        topDp: Int,
        minHeightDp: Int = 50,
        vPadDp: Int = 12,
        textSp: Float = 15f,
        onClick: () -> Unit
    ): Button = Button(context).apply {
        text = label
        isAllCaps = false
        textSize = textSp
        setTextColor(textColor)
        setPadding(px(14), px(vPadDp), px(14), px(vPadDp))
        minimumHeight = px(minHeightDp)
        background = GradientDrawable().apply {
            setColor(bgHex.toColorInt())
            cornerRadius = px(cornerDp).toFloat()
            if (strokeHex != null) setStroke(px(1), strokeHex.toColorInt())
        }
        layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = px(topDp) }
        setOnClickListener { onClick() }
    }
}
