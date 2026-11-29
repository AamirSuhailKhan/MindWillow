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
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat

object FocusScheduler {
    private const val CHANNEL_ID = "focus_sessions"
    private const val NOTIF_COMPLETE_ID = 4102
    private const val ALARM_REQ_COMPLETE = 4101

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
        nm.createNotificationChannel(channel)
    }

    @SuppressLint("MissingPermission")
    fun scheduleCompletion(context: Context, remainingMs: Long) {
        cancelCompletion(context)
        if (remainingMs <= 0L) return
        val am = context.getSystemService(AlarmManager::class.java) ?: return
        val triggerElapsed = SystemClock.elapsedRealtime() + remainingMs
        val pi = completionPendingIntent(context)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && am.canScheduleExactAlarms()) {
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
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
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
            .build()
        runCatching { NotificationManagerCompat.from(context).notify(NOTIF_COMPLETE_ID, notif) }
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
}
