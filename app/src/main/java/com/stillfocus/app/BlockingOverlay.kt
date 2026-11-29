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
    val cleanup: () -> Unit = {}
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
        onReturnHome: () -> Unit,
        onEmergency: () -> Unit,
        onOpenSettings: () -> Unit
    ): OverlayHandles {
        val dp = context.resources.displayMetrics.density
        fun px(v: Int): Int = (v * dp).toInt()

        val root = createRootContainer(context, ::px, onReturnHome)
        val scroll = createScrollContainer(context)
        val card = createCard(context, ::px)

        val (halo, haloAnimator) = createBreathingHalo(
            context = context,
            px = ::px,
            sizeDp = 64,
            durationMs = 2400L,
            reduceMotion = reduceMotion
        )
        card.addView(halo)

        card.addView(createLabel(context, ::px, context.getString(R.string.overlay_brand), 12f, "#204A39", bold = true))
        card.addView(createLabel(context, ::px, context.getString(R.string.overlay_headline), 25f, "#203C30", topMarginDp = 8, bold = true))

        val appReasonView = createLabel(
            context,
            ::px,
            if (appName.isNotBlank()) "$appName \u00B7 $reasonText" else reasonText,
            15f,
            "#204A39",
            topMarginDp = 8,
            bold = true
        )
        card.addView(appReasonView)

        val remainingView = createLabel(context, ::px, remainingText.orEmpty(), 14f, "#204A39", topMarginDp = 6, bold = true).apply {
            visibility = if (remainingText.isNullOrBlank()) View.GONE else View.VISIBLE
        }
        card.addView(remainingView)
        card.addView(createLabel(context, ::px, context.getString(R.string.overlay_sanctuary_quote), 14f, "#203C30", topMarginDp = 10, bold = true))
        card.addView(createLabel(context, ::px, context.getString(R.string.overlay_subhead), 13f, "#5D6E62", topMarginDp = 4))

        card.addView(
            styledButton(
                context = context,
                px = ::px,
                label = context.getString(R.string.overlay_return_home),
                bgHex = "#204A39",
                textColor = Color.WHITE,
                cornerDp = 28,
                topDp = 22,
                onClick = onReturnHome
            )
        )
        val settingsButton = styledButton(
            context = context,
            px = ::px,
            label = if (showEmergency) context.getString(R.string.overlay_open_settings)
            else context.getString(R.string.overlay_open_parent_area),
            bgHex = "#EFEFE8",
            textColor = "#203C30".toColorInt(),
            strokeHex = "#D6DACD",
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
            textColor = "#5D6E62".toColorInt(),
            strokeHex = "#C8D0C2",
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
            emergencyButton = emergencyButton
        )
    }

    fun updateDecisionInPlace(
        handles: OverlayHandles,
        context: Context,
        appName: String,
        reasonText: String,
        remainingText: String?,
        showEmergency: Boolean
    ) {
        handles.appReasonView?.text = if (appName.isNotBlank()) "$appName \u00B7 $reasonText" else reasonText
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
        onOpenYouTubeKids: () -> Unit,
        onOpenParentArea: () -> Unit,
        onReturnHome: () -> Unit
    ): OverlayHandles {
        val dp = context.resources.displayMetrics.density
        fun px(v: Int): Int = (v * dp).toInt()

        val root = createRootContainer(context, ::px, onReturnHome)
        val scroll = createScrollContainer(context)
        val card = createCard(context, ::px, bgHex = "#F8F7F2", strokeHex = "#BFD7DF")

        val (halo, haloAnimator) = createBreathingHalo(
            context = context,
            px = ::px,
            sizeDp = 68,
            durationMs = 2600L,
            reduceMotion = reduceMotion,
            fillHex = "#66D2E5EB",
            strokeHex = "#193844",
            iconTintHex = "#193844"
        )
        card.addView(halo)

        card.addView(createLabel(context, ::px, context.getString(R.string.overlay_brand), 12f, "#193844", bold = true))
        card.addView(createLabel(context, ::px, context.getString(R.string.kids_yt_redirect_title), 24f, "#193844", topMarginDp = 8, bold = true))
        card.addView(createLabel(context, ::px, context.getString(R.string.kids_yt_redirect_desc), 15f, "#35535E", topMarginDp = 10))
        val noteView = createLabel(context, ::px, context.getString(R.string.kids_yt_disclaimer_short), 12f, "#5D6E62", topMarginDp = 8)
        card.addView(noteView)

        card.addView(
            styledButton(
                context = context,
                px = ::px,
                label = if (ytKidsInstalled) context.getString(R.string.kids_open_yt_kids) else context.getString(R.string.kids_install_yt_kids),
                bgHex = "#204A39",
                textColor = Color.WHITE,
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
                bgHex = "#D2E5EB",
                textColor = "#193844".toColorInt(),
                strokeHex = "#B7D1DA",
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
                textColor = "#193844".toColorInt(),
                strokeHex = "#B7D1DA",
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
        onReturnHome: () -> Unit,
        onContinue: () -> Unit
    ): OverlayHandles {
        val dp = context.resources.displayMetrics.density
        fun px(v: Int): Int = (v * dp).toInt()

        val root = createRootContainer(context, ::px, onReturnHome)
        val scroll = createScrollContainer(context)
        val card = createCard(context, ::px, bgHex = "#F8F7F2", strokeHex = "#E4D3B5")

        val (halo, haloAnimator) = createBreathingHalo(
            context = context,
            px = ::px,
            sizeDp = 84,
            durationMs = 2500L,
            reduceMotion = reduceMotion,
            fillHex = "#66E9CA9C",
            strokeHex = "#946421",
            iconTintHex = "#3E290D"
        )
        card.addView(halo)

        val displayApp = appName.ifBlank { context.getString(R.string.app_name) }
        card.addView(createLabel(context, ::px, context.getString(R.string.overlay_brand), 12f, "#946421", bold = true))
        card.addView(createLabel(context, ::px, context.getString(R.string.pause_headline), 25f, "#203C30", topMarginDp = 8, bold = true))
        card.addView(createLabel(context, ::px, context.getString(R.string.pause_subhead_fmt, displayApp), 15f, "#5D6E62", topMarginDp = 8))

        fun initialSecs(): Int = ((deadlineElapsedMs - SystemClock.elapsedRealtime() + 999L) / 1000L).toInt().coerceIn(0, 5)
        val countdownView = createLabel(
            context,
            ::px,
            context.getString(R.string.pause_countdown_fmt, initialSecs().coerceAtLeast(1)),
            16f,
            "#946421",
            topMarginDp = 10,
            bold = true
        )
        card.addView(countdownView)

        card.addView(
            styledButton(
                context = context,
                px = ::px,
                label = context.getString(R.string.overlay_return_home),
                bgHex = "#204A39",
                textColor = Color.WHITE,
                cornerDp = 28,
                topDp = 22,
                onClick = onReturnHome
            )
        )

        val continueBtn = styledButton(
            context = context,
            px = ::px,
            label = context.getString(R.string.pause_continue_btn),
            bgHex = "#EFEFE8",
            textColor = "#7B877E".toColorInt(),
            strokeHex = "#D6DACD",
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
                continueBtn.setTextColor("#7B877E".toColorInt())
            } else {
                countdownView.visibility = View.GONE
                continueBtn.isEnabled = true
                continueBtn.alpha = 1f
                continueBtn.setTextColor("#203C30".toColorInt())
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

    private fun createRootContainer(context: Context, px: (Int) -> Int, onBack: () -> Unit): LinearLayout =
        LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(px(20), px(28), px(20), px(28))
            setBackgroundColor("#E8172E24".toColorInt())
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
