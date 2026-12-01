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
    val corner16Px: Int = 16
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
        reasonCode == "website_unverified" -> R.string.overlay_guidance_unknown_site
        reasonCode.startsWith("youtube_") -> R.string.overlay_guidance_yt_study
        reasonCode in setOf("shorts_blocked", "reels_blocked") -> R.string.overlay_guidance_short_video
        strict -> R.string.overlay_guidance_strict
        else -> R.string.overlay_guidance_default
    }
    return when {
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
        customQuote: String = ""
    ): OverlayHandles {
        val dp = context.resources.displayMetrics.density
        fun px(v: Int): Int = (v * dp).toInt()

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

        val root = createRootContainer(context, ::px, darkTheme, onReturnHome)
        val scroll = createScrollContainer(context)
        val card = createCard(context, ::px, bgHex = style.cardBg, strokeHex = style.cardStroke)

        val headerRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }
        val brandPill = createLabel(context, ::px, context.getString(R.string.overlay_brand), 11f, brandInk, bold = true).apply {
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT)
            setPadding(px(8), px(4), px(8), px(4))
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
        }
        headerRow.addView(brandPill)
        headerRow.addView(badgeView)
        card.addView(headerRow)

        val (halo, haloAnimator) = if (appIcon == null) {
            createBreathingHalo(
                context = context,
                px = ::px,
                sizeDp = 64,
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
        if (appIcon != null) {
            iconFrame = FrameLayout(context).apply {
                setPadding(px(12), px(12), px(12), px(12))
                background = GradientDrawable().apply {
                    setColor(style.accentBg.toColorInt())
                    cornerRadius = px(24).toFloat()
                    setStroke(px(1), style.cardStroke.toColorInt())
                }
                layoutParams = LinearLayout.LayoutParams(px(88), px(88)).apply { topMargin = px(18); bottomMargin = px(8) }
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
            (halo.layoutParams as? LinearLayout.LayoutParams)?.topMargin = px(16)
            card.addView(halo)
        }

        val modeView = createLabel(context, ::px, modeName.orEmpty(), 13f, brandInk, topMarginDp = 4, bold = true).apply {
            visibility = if (modeName.isNullOrBlank()) View.GONE else View.VISIBLE
        }
        card.addView(modeView)

        val headlineView = createLabel(
            context,
            ::px,
            if (appName.isNotBlank()) context.getString(R.string.overlay_app_restricted_fmt, appName) else context.getString(R.string.overlay_headline),
            24f,
            titleInk,
            topMarginDp = 8,
            bold = true
        )
        card.addView(headlineView)

        val appReasonView = createLabel(context, ::px, reasonText, 15f, brandInk, topMarginDp = 8, bold = true)
        card.addView(appReasonView)

        val guidanceView = createLabel(context, ::px, style.guidanceText, 13f, bodyInk, topMarginDp = 6)
        card.addView(guidanceView)

        val remainingView = createLabel(context, ::px, remainingText.orEmpty(), 14f, style.accentInk, topMarginDp = 12, bold = true).apply {
            visibility = if (remainingText.isNullOrBlank()) View.GONE else View.VISIBLE
        }
        remainingView.setPadding(px(14), px(10), px(14), px(10))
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
        val quoteView = createLabel(context, ::px, quoteText, 14f, titleInk, topMarginDp = 12, bold = true)
        card.addView(quoteView)
        card.addView(createLabel(context, ::px, context.getString(R.string.overlay_subhead), 12f, bodyInk, topMarginDp = 2))

        card.addView(
            styledButton(
                context = context,
                px = ::px,
                label = context.getString(R.string.overlay_return_home),
                bgHex = primaryBg,
                textColor = primaryFg,
                cornerDp = 28,
                topDp = 20,
                onClick = onReturnHome
            )
        )
        val studyButton = styledButton(
            context = context, px = ::px, label = context.getString(R.string.study_library_title),
            bgHex = secondaryBg, textColor = titleInk.toColorInt(), strokeHex = secondaryStroke,
            topDp = 10, onClick = onOpenStudyLibrary
        ).apply { visibility = if (showStudyLibrary) View.VISIBLE else View.GONE }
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
            topDp = 10,
            onClick = onOpenSettings
        )
        card.addView(settingsButton)

        val emergencyButton = styledButton(
            context = context,
            px = ::px,
            label = context.getString(R.string.overlay_emergency),
            bgHex = "#00000000",
            textColor = bodyInk.toColorInt(),
            strokeHex = emergencyStroke,
            cornerDp = 18,
            topDp = 10,
            onClick = onEmergency
        ).apply {
            visibility = if (showEmergency) View.VISIBLE else View.GONE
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
            corner16Px = px(16)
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
        }
        if (appName.isNotBlank()) {
            handles.headlineView?.text = context.getString(R.string.overlay_app_restricted_fmt, appName)
        }
        handles.guidanceView?.text = style.guidanceText
        handles.studyButton?.visibility = if (showStudyLibrary) View.VISIBLE else View.GONE
        handles.modeView?.apply { text = modeName.orEmpty(); visibility = if (modeName.isNullOrBlank()) View.GONE else View.VISIBLE }
        handles.appReasonView?.text = reasonText
        handles.remainingView.apply {
            text = remainingText.orEmpty()
            visibility = if (remainingText.isNullOrBlank()) View.GONE else View.VISIBLE
            setTextColor(style.accentInk.toColorInt())
            background = GradientDrawable().apply {
                setColor(style.accentBg.toColorInt())
                cornerRadius = handles.corner16Px.toFloat()
            }
        }
        handles.quoteView?.text = if (!reasonCode.startsWith("kids_") && customQuote.isNotBlank()) {
            customQuote
        } else {
            context.getString(R.string.overlay_sanctuary_quote)
        }
        handles.settingsButton?.text = if (showEmergency) {
            context.getString(R.string.overlay_open_settings)
        } else {
            context.getString(R.string.overlay_open_parent_area)
        }
        handles.emergencyButton?.visibility = if (showEmergency) View.VISIBLE else View.GONE
        ViewCompat.setAccessibilityPaneTitle(handles.root, "${style.badgeText}: $reasonText")
    }

    fun buildKidsYouTubeRedirect(
        context: Context,
        ytKidsInstalled: Boolean,
        reduceMotion: Boolean = false,
        darkTheme: Boolean = false,
        onOpenYouTubeKids: () -> Unit,
        onOpenParentArea: () -> Unit,
        onReturnHome: () -> Unit
    ): OverlayHandles {
        val dp = context.resources.displayMetrics.density
        fun px(v: Int): Int = (v * dp).toInt()

        val cardBg = if (darkTheme) "#16241D" else "#F8F7F2"
        val cardStroke = if (darkTheme) "#2D4E5A" else "#BFD7DF"
        val skyInk = if (darkTheme) "#CBE9F2" else "#193844"
        val subInk = if (darkTheme) "#A8C6CF" else "#35535E"
        val noteInk = if (darkTheme) "#B8C7BC" else "#5D6E62"
        val haloFill = if (darkTheme) "#44284B57" else "#66D2E5EB"
        val primaryBg = if (darkTheme) "#8FC7A2" else "#204A39"
        val primaryFg = if (darkTheme) "#0B2A1C".toColorInt() else Color.WHITE
        val secBg = if (darkTheme) "#18323B" else "#D2E5EB"

        val root = createRootContainer(context, ::px, darkTheme, onReturnHome)
        val scroll = createScrollContainer(context)
        val card = createCard(context, ::px, bgHex = cardBg, strokeHex = cardStroke)

        val (halo, haloAnimator) = createBreathingHalo(
            context = context,
            px = ::px,
            sizeDp = 68,
            durationMs = 2600L,
            reduceMotion = reduceMotion,
            fillHex = haloFill,
            strokeHex = skyInk,
            iconTintHex = skyInk
        )
        card.addView(halo)

        card.addView(createLabel(context, ::px, context.getString(R.string.overlay_brand), 12f, skyInk, bold = true))
        card.addView(createLabel(context, ::px, context.getString(R.string.kids_yt_redirect_title), 24f, skyInk, topMarginDp = 8, bold = true))
        card.addView(createLabel(context, ::px, context.getString(R.string.kids_yt_redirect_desc), 15f, subInk, topMarginDp = 10))
        val noteView = createLabel(context, ::px, context.getString(R.string.kids_yt_disclaimer_short), 12f, noteInk, topMarginDp = 8)
        card.addView(noteView)

        card.addView(
            styledButton(
                context = context,
                px = ::px,
                label = if (ytKidsInstalled) context.getString(R.string.kids_open_yt_kids) else context.getString(R.string.kids_setup_required),
                bgHex = primaryBg,
                textColor = primaryFg,
                cornerDp = 28,
                topDp = 22,
                onClick = onOpenYouTubeKids
            )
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
                topDp = 10,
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
                topDp = 10,
                onClick = onOpenParentArea
            )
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
        onContinue: () -> Unit
    ): OverlayHandles {
        val dp = context.resources.displayMetrics.density
        fun px(v: Int): Int = (v * dp).toInt()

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

        val root = createRootContainer(context, ::px, darkTheme, onReturnHome)
        val scroll = createScrollContainer(context)
        val card = createCard(context, ::px, bgHex = cardBg, strokeHex = cardStroke)

        val (halo, haloAnimator) = createBreathingHalo(
            context = context,
            px = ::px,
            sizeDp = 84,
            durationMs = 2500L,
            reduceMotion = reduceMotion,
            fillHex = haloFill,
            strokeHex = amberInk,
            iconTintHex = amberInk
        )
        card.addView(halo)

        val displayApp = appName.ifBlank { context.getString(R.string.app_name) }
        card.addView(createLabel(context, ::px, context.getString(R.string.overlay_brand), 12f, amberInk, bold = true))
        card.addView(createLabel(context, ::px, context.getString(R.string.pause_headline), 25f, titleInk, topMarginDp = 8, bold = true))
        card.addView(createLabel(context, ::px, context.getString(R.string.pause_subhead_fmt, displayApp), 15f, bodyInk, topMarginDp = 8))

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

    private fun createRootContainer(context: Context, px: (Int) -> Int, darkTheme: Boolean, onBack: () -> Unit): LinearLayout =
        object : LinearLayout(context) {
            override fun dispatchKeyEvent(event: KeyEvent): Boolean {
                if (event.keyCode == KeyEvent.KEYCODE_BACK && event.action == KeyEvent.ACTION_UP && !event.isCanceled) {
                    onBack()
                    return true
                }
                return super.dispatchKeyEvent(event)
            }
        }.apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(px(20), px(28), px(20), px(28))
            setBackgroundColor((if (darkTheme) "#102019" else "#F8F7F2").toColorInt())
            isClickable = true
            isFocusable = true
            isFocusableInTouchMode = true
            requestFocus()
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
        strokeHex: String = "#DDE0D5"
    ): LinearLayout =
        LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(px(24), px(28), px(24), px(24))
            background = GradientDrawable().apply {
                setColor(bgHex.toColorInt())
                cornerRadius = px(28).toFloat()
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
        onClick: () -> Unit
    ): Button = Button(context).apply {
        text = label
        isAllCaps = false
        textSize = 15f
        setTextColor(textColor)
        setPadding(px(16), px(12), px(16), px(12))
        minimumHeight = px(50)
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
