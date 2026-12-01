package com.stillfocus.app

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.os.SystemClock
import android.view.View
import android.widget.RemoteViews
import androidx.core.graphics.toColorInt
import com.stillfocus.core.AppearanceMode
import com.stillfocus.core.isStandaloneSessionId
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

class FocusWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val pending = goAsync()
        Thread {
            try {
                val appCtx = context.applicationContext
                Store.get(appCtx).reconcileBackgroundLifecycleLocked(appCtx)
                updateAll(appCtx)
            } finally {
                pending.finish()
            }
        }.start()
    }

    companion object {
        fun updateAll(context: Context) {
            val localized = LocaleHelper.wrapContext(context.applicationContext)
            val manager = AppWidgetManager.getInstance(context) ?: return
            val ids = manager.getAppWidgetIds(ComponentName(context, FocusWidgetProvider::class.java))
            if (ids.isEmpty()) return

            val store = Store.get(context)
            val snap = store.snapshot.value
            val today = LocalDate.now()
            val zone = ZoneId.systemDefault()
            val todayMins = (snap.history
                .filter {
                    it.kind == "focus" &&
                        Instant.ofEpochMilli(it.start).atZone(zone).toLocalDate() == today
                }
                .sumOf { it.actual } / 60_000L).toInt()
            val goal = snap.dailyGoalMin

            val activeMode = snap.activeMode
            val summary = when {
                activeMode != null -> {
                    val modeObj = if (isStandaloneSessionId(activeMode.modeId)) null
                    else snap.modes.firstOrNull { it.id == activeMode.modeId }
                    val modeName = when {
                        modeObj != null -> LocaleHelper.localizedModeName(localized, modeObj)
                        activeMode.clock.stopwatchMode -> localized.getString(R.string.focus_stopwatch_title)
                        else -> activeMode.subject.ifBlank { localized.getString(R.string.focus_session_label_default) }
                    }
                    if (activeMode.clock.paused) {
                        localized.getString(R.string.widget_paused_fmt, modeName)
                    } else {
                        localized.getString(R.string.widget_active_fmt, modeName)
                    }
                }
                snap.active != null -> {
                    localized.getString(R.string.widget_active_fmt, snap.active.subject)
                }
                else -> {
                    localized.getString(R.string.widget_idle_fmt, todayMins, goal)
                }
            }

            val intent = Intent(context, MainActivity::class.java).apply {
                putExtra("open_tab", 1)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            }
            val pendingIntent = PendingIntent.getActivity(
                context,
                1,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val nowWall = System.currentTimeMillis()
            val nowElapsed = SystemClock.elapsedRealtime()
            val boot = bootCount(context)

            val systemDark = (localized.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
            val darkWidget = AppearanceMode.resolveEffectiveDark(store.appearanceMode(), systemDark)
            val brandColor = (if (darkWidget) "#8FC7A2" else "#204A39").toColorInt()
            val summaryColor = (if (darkWidget) "#EAF1EA" else "#203C30").toColorInt()

            for (id in ids) {
                val views = RemoteViews(context.packageName, R.layout.widget_focus).apply {
                    setInt(
                        R.id.widget_root,
                        "setBackgroundResource",
                        if (darkWidget) R.drawable.widget_bg_dark else R.drawable.widget_bg_light
                    )
                    setTextColor(R.id.widget_brand, brandColor)
                    setTextColor(R.id.widget_summary, summaryColor)
                    setTextColor(R.id.widget_chronometer, brandColor)
                    setTextViewText(R.id.widget_brand, localized.getString(R.string.overlay_brand))
                    setTextViewText(R.id.widget_summary, summary)
                    setTextViewText(R.id.widget_action, localized.getString(R.string.widget_cta))
                    setOnClickPendingIntent(R.id.widget_root, pendingIntent)
                    setOnClickPendingIntent(R.id.widget_action, pendingIntent)

                    val running = snap.isSessionActive() && !snap.isPaused() && !snap.parentConfig.kidsModeActive
                    val ms = if (running) snap.effectiveRemainingMs(context, nowWall, nowElapsed) else 0L
                    val isStopwatch = running && snap.isStopwatch()
                    if (running && (isStopwatch || ms > 0L)) {
                        val base = if (isStopwatch) nowElapsed - ms else nowElapsed + ms
                        setViewVisibility(R.id.widget_chronometer, View.VISIBLE)
                        setChronometer(R.id.widget_chronometer, base, null, true)
                        setChronometerCountDown(R.id.widget_chronometer, !isStopwatch)
                    } else {
                        setViewVisibility(R.id.widget_chronometer, View.GONE)
                        setChronometer(R.id.widget_chronometer, nowElapsed, null, false)
                    }
                }
                manager.updateAppWidget(id, views)
            }
        }
    }
}
