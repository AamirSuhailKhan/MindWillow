package com.stillfocus.app

import android.animation.ObjectAnimator
import android.animation.PropertyValuesHolder
import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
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
    val haloAnimator: ObjectAnimator
)

object BlockingOverlay {
    fun build(
        context: Context,
        appName: String,
        reasonText: String,
        remainingText: String?,
        onReturnHome: () -> Unit,
        onEmergency: () -> Unit,
        onOpenSettings: () -> Unit
    ): OverlayHandles {
        val dp = context.resources.displayMetrics.density
        fun px(v: Int): Int = (v * dp).toInt()

        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(px(20), px(28), px(20), px(28))
            setBackgroundColor("#F010241B".toColorInt())
            isFocusableInTouchMode = true
            requestFocus()
            setOnKeyListener { _, keyCode, event ->
                if (keyCode == KeyEvent.KEYCODE_BACK && event.action == KeyEvent.ACTION_UP) {
                    onReturnHome()
                    true
                } else {
                    false
                }
            }
        }

        val scroll = ScrollView(context).apply {
            isFillViewport = false
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }

        val card = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(px(24), px(28), px(24), px(24))
            background = GradientDrawable().apply {
                setColor("#173429".toColorInt())
                cornerRadius = px(28).toFloat()
                setStroke(px(1), "#2E5A47".toColorInt())
            }
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }

        val halo = View(context).apply {
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor("#33B9D7A6".toColorInt())
                setStroke(px(2), "#B9D7A6".toColorInt())
            }
            layoutParams = LinearLayout.LayoutParams(px(56), px(56)).apply {
                bottomMargin = px(16)
            }
        }
        val haloAnimator = ObjectAnimator.ofPropertyValuesHolder(
            halo,
            PropertyValuesHolder.ofFloat(View.SCALE_X, 0.92f, 1.08f),
            PropertyValuesHolder.ofFloat(View.SCALE_Y, 0.92f, 1.08f),
            PropertyValuesHolder.ofFloat(View.ALPHA, 0.65f, 1.0f)
        ).apply {
            duration = 2400L
            repeatCount = ObjectAnimator.INFINITE
            repeatMode = ObjectAnimator.REVERSE
            interpolator = AccelerateDecelerateInterpolator()
            start()
        }
        card.addView(halo)

        fun createLabel(textStr: String, sizeSp: Float, colorHex: String, topMarginDp: Int = 0, bold: Boolean = false): TextView {
            return TextView(context).apply {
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
        }

        card.addView(createLabel(context.getString(R.string.overlay_brand), 12f, "#B9D7A6", bold = true))
        card.addView(createLabel(context.getString(R.string.overlay_headline), 26f, "#FFFFFF", topMarginDp = 8, bold = true))
        card.addView(
            createLabel(
                if (appName.isNotBlank()) "$appName · $reasonText" else reasonText,
                15f,
                "#D6E9C7",
                topMarginDp = 8
            )
        )

        val remainingView = createLabel(remainingText.orEmpty(), 14f, "#A9C4B4", topMarginDp = 4, bold = true).apply {
            visibility = if (remainingText.isNullOrBlank()) View.GONE else View.VISIBLE
        }
        card.addView(remainingView)
        card.addView(createLabel(context.getString(R.string.overlay_subhead), 14f, "#9DB8A8", topMarginDp = 8))

        fun styledButton(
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

        card.addView(
            styledButton(
                label = context.getString(R.string.overlay_return_home),
                bgHex = "#D6E9C7",
                textColor = "#143326".toColorInt(),
                topDp = 22,
                onClick = onReturnHome
            )
        )
        card.addView(
            styledButton(
                label = context.getString(R.string.overlay_open_settings),
                bgHex = "#244738",
                textColor = Color.WHITE,
                strokeHex = "#3E6B57",
                topDp = 10,
                onClick = onOpenSettings
            )
        )
        card.addView(
            styledButton(
                label = context.getString(R.string.overlay_emergency),
                bgHex = "#00000000",
                textColor = "#C8DCD0".toColorInt(),
                strokeHex = "#426856",
                topDp = 10,
                onClick = onEmergency
            )
        )

        scroll.addView(card)
        root.addView(scroll)
        return OverlayHandles(root, remainingView, haloAnimator)
    }
}
