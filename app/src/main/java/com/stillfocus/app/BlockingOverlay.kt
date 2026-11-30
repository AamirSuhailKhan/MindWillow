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
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.core.graphics.toColorInt

data class OverlayHandles(
    val root: View,
    val remainingView: TextView,
    val haloAnimator: ObjectAnimator?,
    val appReasonView: TextView? = null,
    val settingsButton: Button? = null,
    val emergencyButton: Button? = null,
    val cleanup: () -> Unit = {},
    val modeView: TextView? = null,
    val studyButton: Button? = null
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
        onOpenStudyLibrary: () -> Unit = {}
    ): OverlayHandles {
        val dp = context.resources.displayMetrics.density
        fun px(v: Int): Int = (v * dp).toInt()

        val cardBg = if (darkTheme) "#16241D" else "#FFFEFC"
        val cardStroke = if (darkTheme) "#2B3E33" else "#DDE0D5"
        val brandInk = if (darkTheme) "#8FC7A2" else "#204A39"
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
        val card = createCard(context, ::px, bgHex = cardBg, strokeHex = cardStroke)

        val (halo, haloAnimator) = createBreathingHalo(
            context = context,
            px = ::px,
            sizeDp = 64,
            durationMs = 2400L,
            reduceMotion = reduceMotion,
            fillHex = haloFill,
            strokeHex = brandInk,
            iconTintHex = brandInk
        )
        card.addView(createLabel(context, ::px, context.getString(R.string.overlay_brand), 13f, brandInk, bold = true))
        if (appIcon != null) {
            haloAnimator?.cancel()
            card.addView(android.widget.ImageView(context).apply {
                setImageDrawable(appIcon)
                scaleType = android.widget.ImageView.ScaleType.FIT_CENTER
                importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
                layoutParams = LinearLayout.LayoutParams(px(84), px(84)).apply { topMargin = px(20); bottomMargin = px(12) }
            })
        } else card.addView(halo)
        val modeView = createLabel(context, ::px, modeName.orEmpty(), 14f, brandInk, topMarginDp = 8, bold = true).apply {
            visibility = if (modeName.isNullOrBlank()) View.GONE else View.VISIBLE
        }
        card.addView(modeView)
        card.addView(createLabel(context, ::px, if (appName.isNotBlank()) context.getString(R.string.overlay_app_restricted_fmt, appName) else context.getString(R.string.overlay_headline), 27f, titleInk, topMarginDp = 8, bold = true))

        val appReasonView = createLabel(
            context,
            ::px,
            reasonText,
            15f,
            brandInk,
            topMarginDp = 8,
            bold = true
        )
        card.addView(appReasonView)

        val remainingView = createLabel(context, ::px, remainingText.orEmpty(), 14f, brandInk, topMarginDp = 6, bold = true).apply {
            visibility = if (remainingText.isNullOrBlank()) View.GONE else View.VISIBLE
        }
        remainingView.setPadding(px(12), px(12), px(12), px(12))
        remainingView.background = GradientDrawable().apply {
            setColor((if (darkTheme) "#234736" else "#E4EFE0").toColorInt())
            cornerRadius = px(16).toFloat()
        }
        card.addView(remainingView)
        card.addView(createLabel(context, ::px, context.getString(R.string.overlay_sanctuary_quote), 14f, titleInk, topMarginDp = 10, bold = true))
        card.addView(createLabel(context, ::px, context.getString(R.string.overlay_subhead), 13f, bodyInk, topMarginDp = 4))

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
        return OverlayHandles(
            root = root,
            remainingView = remainingView,
            haloAnimator = haloAnimator,
            appReasonView = appReasonView,
            settingsButton = settingsButton,
            emergencyButton = emergencyButton,
            modeView = modeView,
            studyButton = studyButton
        )
    }

    fun updateDecisionInPlace(
        handles: OverlayHandles,
        context: Context,
        reasonText: String,
        remainingText: String?,
        showEmergency: Boolean,
        modeName: String? = null,
        showStudyLibrary: Boolean = false
    ) {
        handles.studyButton?.visibility = if (showStudyLibrary) View.VISIBLE else View.GONE
        handles.modeView?.apply { text = modeName.orEmpty(); visibility = if (modeName.isNullOrBlank()) View.GONE else View.VISIBLE }
        handles.appReasonView?.text = reasonText
        handles.remainingView.text = remainingText.orEmpty()
        handles.remainingView.visibility = if (remainingText.isNullOrBlank()) View.GONE else View.VISIBLE
        handles.settingsButton?.text = if (showEmergency) {
            context.getString(R.string.overlay_open_settings)
        } else {
            context.getString(R.string.overlay_open_parent_area)
        }
        handles.emergencyButton?.visibility = if (showEmergency) View.VISIBLE else View.GONE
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
            setPadding(px(4), px(8), px(8), px(8))
            minimumHeight = px(40)
            gravity = Gravity.CENTER_VERTICAL
            contentDescription = labelText
            this.onDragDelta = onDragDelta
            this.onDragFinished = onDragFinished
            this.onSingleTap = onTap
        }
        val hideButton = TextView(context).apply {
            text = "\u2715"
            textSize = 13f
            setTextColor("#DDE6DA".toColorInt())
            gravity = Gravity.CENTER
            minimumWidth = px(40)
            minimumHeight = px(40)
            setPadding(px(6), px(6), px(6), px(6))
            contentDescription = context.getString(R.string.pill_hide_cd)
            setOnClickListener { onHide() }
        }
        container.addView(labelView)
        container.addView(hideButton)
        return FloatingPillHandles(container, labelView, hideButton)
    }

    private fun createRootContainer(context: Context, px: (Int) -> Int, darkTheme: Boolean, onBack: () -> Unit): LinearLayout =
        LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(px(20), px(28), px(20), px(28))
            setBackgroundColor((if (darkTheme) "#102019" else "#F8F7F2").toColorInt())
            isFocusableInTouchMode = true
            requestFocus()
            setOnKeyListener { _, keyCode, event ->
                if (keyCode == KeyEvent.KEYCODE_BACK && event.action == KeyEvent.ACTION_UP) {
                    onBack()
                    true
                } else {
                    false
                }
            }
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
