package com.stillfocus.app

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class FocusAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action != ACTION_SESSION_EXPIRED && action != ACTION_BEDTIME_REMINDER) return
        val pending = goAsync()
        Thread {
            try {
                val appCtx = context.applicationContext
                val store = Store.get(appCtx)
                if (action == ACTION_BEDTIME_REMINDER) {
                    val snap = store.ensureLoadedLocked()
                    if (snap.gentleBedtimeReminder && !snap.isSessionActive() && !snap.parentConfig.kidsModeActive) {
                        FocusScheduler.postBedtimeReminderNotification(appCtx)
                    }
                    FocusScheduler.scheduleBedtimeReminder(appCtx, snap.gentleBedtimeReminder)
                } else {
                    store.reconcileBackgroundLifecycleLocked(appCtx, syncSurfaces = false)
                    val snap = store.snapshot.value
                    FocusScheduler.resyncCompletionAlarm(appCtx, snap)
                    FocusWidgetProvider.updateAll(appCtx)
                    FocusScheduler.syncOngoingSessionNotification(appCtx, snap)
                }
            } finally {
                pending.finish()
            }
        }.start()
    }

    companion object {
        const val ACTION_SESSION_EXPIRED = "com.stillfocus.app.ACTION_SESSION_EXPIRED"
        const val ACTION_BEDTIME_REMINDER = "com.stillfocus.app.ACTION_BEDTIME_REMINDER"
    }
}
