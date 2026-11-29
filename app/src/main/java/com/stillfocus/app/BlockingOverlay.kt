package com.stillfocus.app

import android.animation.ObjectAnimator
import android.animation.PropertyValuesHolder
import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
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
    val cleanup: () -> Unit = {}
)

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

        val (halo, haloAnimator) = createBreathingHalo(context, ::px, sizeDp = 56, durationMs = 2400L, reduceMotion = reduceMotion)
        card.addView(halo)

        card.addView(createLabel(context, ::px, context.getString(R.string.overlay_brand), 12f, "#B9D7A6", bold = true))
        card.addView(createLabel(context, ::px, context.getString(R.string.overlay_headline), 26f, "#FFFFFF", topMarginDp = 8, bold = true))
        card.addView(
            createLabel(
                context,
                ::px,
                if (appName.isNotBlank()) "$appName · $reasonText" else reasonText,
                15f,
                "#D6E9C7",
                topMarginDp = 8
            )
        )

        val remainingView = createLabel(context, ::px, remainingText.orEmpty(), 14f, "#A9C4B4", topMarginDp = 4, bold = true).apply {
            visibility = if (remainingText.isNullOrBlank()) View.GONE else View.VISIBLE
        }
        card.addView(remainingView)
        card.addView(createLabel(context, ::px, context.getString(R.string.overlay_subhead), 14f, "#9DB8A8", topMarginDp = 8))

        card.addView(
            styledButton(
                context = context,
                px = ::px,
                label = context.getString(R.string.overlay_return_home),
                bgHex = "#D6E9C7",
                textColor = "#143326".toColorInt(),
                topDp = 22,
                onClick = onReturnHome
            )
        )
        card.addView(
            styledButton(
                context = context,
                px = ::px,
                label = if (showEmergency) context.getString(R.string.overlay_open_settings)
                else context.getString(R.string.overlay_open_parent_area),
                bgHex = "#244738",
                textColor = Color.WHITE,
                strokeHex = "#3E6B57",
                topDp = 10,
                onClick = onOpenSettings
            )
        )
        if (showEmergency) {
            card.addView(
                styledButton(
                    context = context,
                    px = ::px,
                    label = context.getString(R.string.overlay_emergency),
                    bgHex = "#00000000",
                    textColor = "#C8DCD0".toColorInt(),
                    strokeHex = "#426856",
                    topDp = 10,
                    onClick = onEmergency
                )
            )
        }

        scroll.addView(card)
        root.addView(scroll)
        return OverlayHandles(root, remainingView, haloAnimator)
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
        val card = createCard(context, ::px, bgHex = "#153C47", strokeHex = "#3B7D8C")

        val (halo, haloAnimator) = createBreathingHalo(context, ::px, sizeDp = 64, durationMs = 2600L, reduceMotion = reduceMotion)
        card.addView(halo)

        card.addView(createLabel(context, ::px, context.getString(R.string.overlay_brand), 12f, "#B9E3EA", bold = true))
        card.addView(createLabel(context, ::px, context.getString(R.string.kids_yt_redirect_title), 24f, "#FFFFFF", topMarginDp = 8, bold = true))
        card.addView(createLabel(context, ::px, context.getString(R.string.kids_yt_redirect_desc), 15f, "#D6F0F4", topMarginDp = 10))
        val noteView = createLabel(context, ::px, context.getString(R.string.kids_yt_disclaimer_short), 12f, "#9FC9D0", topMarginDp = 8)
        card.addView(noteView)

        card.addView(
            styledButton(
                context = context,
                px = ::px,
                label = if (ytKidsInstalled) context.getString(R.string.kids_open_yt_kids) else context.getString(R.string.kids_install_yt_kids),
                bgHex = "#D6F0F4",
                textColor = "#103039".toColorInt(),
                topDp = 22,
                onClick = onOpenYouTubeKids
            )
        )
        card.addView(
            styledButton(
                context = context,
                px = ::px,
                label = context.getString(R.string.overlay_return_home),
                bgHex = "#215360",
                textColor = Color.WHITE,
                strokeHex = "#458899",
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
                textColor = "#C2E2E8".toColorInt(),
                strokeHex = "#458899",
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
        reduceMotion: Boolean = false,
        onReturnHome: () -> Unit,
        onContinue: () -> Unit
    ): OverlayHandles {
        val dp = context.resources.displayMetrics.density
        fun px(v: Int): Int = (v * dp).toInt()

        val root = createRootContainer(context, ::px, onReturnHome)
        val scroll = createScrollContainer(context)
        val card = createCard(context, ::px)

        val (halo, haloAnimator) = createBreathingHalo(context, ::px, sizeDp = 84, durationMs = 2500L, reduceMotion = reduceMotion)
        card.addView(halo)

        val displayApp = appName.ifBlank { context.getString(R.string.app_name) }
        card.addView(createLabel(context, ::px, context.getString(R.string.overlay_brand), 12f, "#B9D7A6", bold = true))
        card.addView(createLabel(context, ::px, context.getString(R.string.pause_headline), 26f, "#FFFFFF", topMarginDp = 8, bold = true))
        card.addView(createLabel(context, ::px, context.getString(R.string.pause_subhead_fmt, displayApp), 15f, "#D6E9C7", topMarginDp = 8))

        val countdownView = createLabel(context, ::px, context.getString(R.string.pause_countdown_fmt, 5), 16f, "#E6B87A", topMarginDp = 10, bold = true)
        card.addView(countdownView)

        card.addView(
            styledButton(
                context = context,
                px = ::px,
                label = context.getString(R.string.overlay_return_home),
                bgHex = "#D6E9C7",
                textColor = "#143326".toColorInt(),
                topDp = 22,
                onClick = onReturnHome
            )
        )

        val continueBtn = styledButton(
            context = context,
            px = ::px,
            label = context.getString(R.string.pause_continue_btn),
            bgHex = "#244738",
            textColor = "#7FA08E".toColorInt(),
            strokeHex = "#3E6B57",
            topDp = 10,
            onClick = onContinue
        ).apply {
            isEnabled = false
            alpha = 0.55f
        }
        card.addView(continueBtn)

        val timerHandler = Handler(Looper.getMainLooper())
        var secondsLeft = 5
        val ticker = object : Runnable {
            override fun run() {
                secondsLeft--
                if (secondsLeft > 0) {
                    countdownView.text = context.getString(R.string.pause_countdown_fmt, secondsLeft)
                    timerHandler.postDelayed(this, 1000L)
                } else {
                    countdownView.visibility = View.GONE
                    continueBtn.isEnabled = true
                    continueBtn.alpha = 1f
                    continueBtn.setTextColor(Color.WHITE)
                }
            }
        }
        timerHandler.postDelayed(ticker, 1000L)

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
        onTap: () -> Unit
    ): TextView {
        val dp = context.resources.displayMetrics.density
        fun px(v: Int): Int = (v * dp).toInt()
        val touchSlop = android.view.ViewConfiguration.get(context).scaledTouchSlop
        var downRawX = 0f
        var downRawY = 0f
        var lastRawX = 0f
        var lastRawY = 0f
        var dragging = false
        return object : TextView(context) {
            override fun performClick(): Boolean {
                super.performClick()
                return true
            }
        }.apply {
            text = labelText
            textSize = 12f
            setTextColor(Color.WHITE)
            setTypeface(typeface, android.graphics.Typeface.BOLD)
            setPadding(px(12), px(7), px(12), px(7))
            background = GradientDrawable().apply {
                setColor("#E6173D31".toColorInt())
                cornerRadius = px(20).toFloat()
                setStroke(px(1), "#80B9D7A6".toColorInt())
            }
            contentDescription = labelText
            setOnClickListener { onTap() }
            setOnTouchListener { v, event ->
                when (event.actionMasked) {
                    android.view.MotionEvent.ACTION_DOWN -> {
                        downRawX = event.rawX
                        downRawY = event.rawY
                        lastRawX = event.rawX
                        lastRawY = event.rawY
                        dragging = false
                        true
                    }
                    android.view.MotionEvent.ACTION_MOVE -> {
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
                            onDragDelta(stepDx, stepDy)
                        }
                        true
                    }
                    android.view.MotionEvent.ACTION_UP -> {
                        if (dragging) {
                            onDragFinished()
                        } else {
                            v.performClick()
                        }
                        dragging = false
                        true
                    }
                    android.view.MotionEvent.ACTION_CANCEL -> {
                        if (dragging) onDragFinished()
                        dragging = false
                        true
                    }
                    else -> false
                }
            }
        }
    }

    private fun createRootContainer(context: Context, px: (Int) -> Int, onBack: () -> Unit): LinearLayout =
        LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(px(20), px(28), px(20), px(28))
            setBackgroundColor("#F010241B".toColorInt())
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
        bgHex: String = "#173429",
        strokeHex: String = "#2E5A47"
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
        reduceMotion: Boolean
    ): Pair<View, ObjectAnimator?> {
        val container = android.widget.FrameLayout(context).apply {
            layoutParams = LinearLayout.LayoutParams(px(sizeDp), px(sizeDp)).apply {
                bottomMargin = px(16)
            }
        }
        val halo = View(context).apply {
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor("#33B9D7A6".toColorInt())
                setStroke(px(2), "#B9D7A6".toColorInt())
            }
            layoutParams = android.widget.FrameLayout.LayoutParams(
                android.widget.FrameLayout.LayoutParams.MATCH_PARENT,
                android.widget.FrameLayout.LayoutParams.MATCH_PARENT
            )
        }
        val icon = android.widget.ImageView(context).apply {
            setImageResource(R.drawable.ic_tile_focus)
            setColorFilter("#E8F5E9".toColorInt())
            layoutParams = android.widget.FrameLayout.LayoutParams(px(26), px(26)).apply {
                gravity = Gravity.CENTER
            }
        }
        container.addView(halo)
        container.addView(icon)
        if (reduceMotion) return container to null
        val anim = ObjectAnimator.ofPropertyValuesHolder(
            halo,
            PropertyValuesHolder.ofFloat(View.SCALE_X, 0.85f, 1.15f),
            PropertyValuesHolder.ofFloat(View.SCALE_Y, 0.85f, 1.15f),
            PropertyValuesHolder.ofFloat(View.ALPHA, 0.55f, 1.0f)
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
        topDp: Int,
        onClick: () -> Unit
    ): Button = Button(context).apply {
        text = label
        isAllCaps = false
        textSize = 15f
        setTextColor(textColor)
        setPadding(px(16), px(12), px(16), px(12))
        minimumHeight = px(48)
        background = GradientDrawable().apply {
            setColor(bgHex.toColorInt())
            cornerRadius = px(16).toFloat()
            if (strokeHex != null) setStroke(px(1), strokeHex.toColorInt())
        }
        layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = px(topDp) }
        setOnClickListener { onClick() }
    }
}
