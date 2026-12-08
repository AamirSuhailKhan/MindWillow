package com.stillfocus.app

import android.Manifest
import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.SystemClock
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import com.stillfocus.core.STANDALONE_BREAK_ID
import com.stillfocus.core.isStandaloneSessionId

object FocusScheduler {
    private const val CHANNEL_ID = "focus_sessions"
    private const val CHANNEL_ONGOING_ID = "focus_ongoing"
    private const val NOTIF_COMPLETE_ID = 4102
    private const val NOTIF_ONGOING_ID = 4103
    private const val NOTIF_BEDTIME_ID = 4105
    private const val ALARM_REQ_COMPLETE = 4101
    private const val ALARM_REQ_BEDTIME = 4106

    fun hasNotificationPermission(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED

    fun isExactAlarmPermitted(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
            context.getSystemService(AlarmManager::class.java)?.canScheduleExactAlarms() == true

    /**
     * Re-validates exact-alarm permission state and reschedules or cancels the active
     * completion alarm so mid-session OS permission toggles take effect immediately.
     */
    fun resyncCompletionAlarm(context: Context, remainingMs: Long) {
        if (remainingMs <= 0L) {
            cancelCompletion(context)
            return
        }
        scheduleCompletion(context, remainingMs)
    }

    fun resyncCompletionAlarm(context: Context, snap: StoreSnapshot) {
        if (!snap.isSessionActive() || snap.isPaused() || snap.isStopwatch()) {
            cancelCompletion(context)
            return
        }
        val remaining = snap.effectiveRemainingMs(
            context,
            System.currentTimeMillis(),
            SystemClock.elapsedRealtime()
        )
        resyncCompletionAlarm(context, remaining)
    }

    /**
     * Opens the system "Alarms & reminders" screen for this package (Android 12+),
     * falling back to app details on OEMs that disallow the deep link.
     */
    fun openExactAlarmSettings(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
        val pkgUri = "package:${context.packageName}".toUri()
        val req = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
            data = pkgUri
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val fallback = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = pkgUri
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(req) }
            .onFailure { runCatching { context.startActivity(fallback) } }
    }

    fun ensureChannel(context: Context) {
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        val localized = LocaleHelper.wrapContext(context.applicationContext)
        val channel = NotificationChannel(
            CHANNEL_ID,
            localized.getString(R.string.notif_channel_name),
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = localized.getString(R.string.notif_channel_desc)
        }
        val ongoingChannel = NotificationChannel(
            CHANNEL_ONGOING_ID,
            localized.getString(R.string.notif_ongoing_channel_name),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = localized.getString(R.string.notif_ongoing_channel_desc)
            setShowBadge(false)
        }
        nm.createNotificationChannel(channel)
        nm.createNotificationChannel(ongoingChannel)
    }

    @SuppressLint("ScheduleExactAlarm")
    fun scheduleCompletion(context: Context, remainingMs: Long) {
        cancelCompletion(context)
        if (remainingMs <= 0L) return
        val am = context.getSystemService(AlarmManager::class.java) ?: return
        val triggerElapsed = SystemClock.elapsedRealtime() + remainingMs
        val pi = completionPendingIntent(context)
        if (isExactAlarmPermitted(context)) {
            try {
                am.setExactAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, triggerElapsed, pi)
            } catch (_: SecurityException) {
                am.setAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, triggerElapsed, pi)
            }
        } else {
            am.setAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, triggerElapsed, pi)
        }
    }

    fun cancelCompletion(context: Context) {
        val am = context.getSystemService(AlarmManager::class.java) ?: return
        am.cancel(completionPendingIntent(context))
    }

    fun postCompletionNotification(context: Context, title: String, body: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        ensureChannel(context)
        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra("open_tab", 1)
        }
        val contentPi = PendingIntent.getActivity(
            context,
            0,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notif = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_tile_focus)
            .setContentTitle(title)
            .setContentText(body)
            .setAutoCancel(true)
            .setContentIntent(contentPi)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()
        try {
            NotificationManagerCompat.from(context).notify(NOTIF_COMPLETE_ID, notif)
        } catch (_: SecurityException) {
        }
    }

    fun syncOngoingSessionNotification(context: Context, snap: StoreSnapshot) {
        if (!snap.isSessionActive() || snap.parentConfig.kidsModeActive) {
            runCatching { NotificationManagerCompat.from(context).cancel(NOTIF_ONGOING_ID) }
            return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            runCatching { NotificationManagerCompat.from(context).cancel(NOTIF_ONGOING_ID) }
            return
        }
        ensureChannel(context)
        val localized = LocaleHelper.wrapContext(context.applicationContext)
        val am = snap.activeMode
        val legacy = snap.active
        val titleLabel = when {
            am != null -> {
                val modeObj = if (isStandaloneSessionId(am.modeId)) null else snap.modes.firstOrNull { it.id == am.modeId }
                LocaleHelper.resolveActiveLabel(localized, am, modeObj) ?: when {
                    am.clock.stopwatchMode -> localized.getString(R.string.focus_stopwatch_title)
                    am.modeId == STANDALONE_BREAK_ID -> localized.getString(R.string.focus_break_label)
                    else -> am.subject.ifBlank { localized.getString(R.string.focus_session_label_default) }
                }
            }
            legacy != null -> legacy.subject.ifBlank { localized.getString(R.string.focus_session_label_default) }
            else -> localized.getString(R.string.focus_session_label_default)
        }
        val isPaused = snap.isPaused()
        val isStopwatch = snap.isStopwatch()
        val nowWall = System.currentTimeMillis()
        val nowElapsed = SystemClock.elapsedRealtime()
        val ms = snap.effectiveRemainingMs(context, nowWall, nowElapsed)

        val contentPi = PendingIntent.getActivity(
            context,
            1,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra("open_tab", 1)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, CHANNEL_ONGOING_ID)
            .setSmallIcon(R.drawable.ic_tile_focus)
            .setContentTitle(
                if (isPaused) localized.getString(R.string.notif_ongoing_paused_fmt, titleLabel)
                else localized.getString(R.string.notif_ongoing_running_fmt, titleLabel)
            )
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setContentIntent(contentPi)

        if (isPaused) {
            builder.setUsesChronometer(false)
        } else {
            val chronometerWhen = if (isStopwatch) nowWall - ms else nowWall + ms
            builder.setWhen(chronometerWhen)
                .setShowWhen(true)
                .setUsesChronometer(true)
                .setChronometerCountDown(!isStopwatch)
        }

        try {
            NotificationManagerCompat.from(context).notify(NOTIF_ONGOING_ID, builder.build())
        } catch (_: SecurityException) {
        }
    }

    private fun completionPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, FocusAlarmReceiver::class.java).apply {
            action = FocusAlarmReceiver.ACTION_SESSION_EXPIRED
        }
        return PendingIntent.getBroadcast(
            context,
            ALARM_REQ_COMPLETE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun bedtimePendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, FocusAlarmReceiver::class.java).apply {
            action = FocusAlarmReceiver.ACTION_BEDTIME_REMINDER
        }
        return PendingIntent.getBroadcast(
            context,
            ALARM_REQ_BEDTIME,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun scheduleBedtimeReminder(context: Context, enabled: Boolean) {
        val am = context.getSystemService(AlarmManager::class.java) ?: return
        val pi = bedtimePendingIntent(context)
        am.cancel(pi)
        if (!enabled) return
        val now = java.time.ZonedDateTime.now()
        var target = now.withHour(21).withMinute(30).withSecond(0).withNano(0)
        if (!target.isAfter(now.plusMinutes(1))) {
            target = target.plusDays(1)
        }
        runCatching {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, target.toInstant().toEpochMilli(), pi)
        }
    }

    fun postBedtimeReminderNotification(context: Context) {
        if (!hasNotificationPermission(context)) return
        ensureChannel(context)
        val localized = LocaleHelper.wrapContext(context.applicationContext)
        val pi = PendingIntent.getActivity(
            context,
            2,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra("open_tab", 0)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notif = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_tile_focus)
            .setContentTitle(localized.getString(R.string.bedtime_notif_title))
            .setContentText(localized.getString(R.string.bedtime_notif_body))
            .setAutoCancel(true)
            .setContentIntent(pi)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()
        try {
            NotificationManagerCompat.from(context).notify(NOTIF_BEDTIME_ID, notif)
        } catch (_: SecurityException) {
        }
    }
}
