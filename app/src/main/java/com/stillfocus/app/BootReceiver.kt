package com.stillfocus.app

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED &&
            action != Intent.ACTION_TIME_CHANGED &&
            action != Intent.ACTION_TIMEZONE_CHANGED &&
            action != Intent.ACTION_MY_PACKAGE_REPLACED
        ) {
            return
        }
        val pending = goAsync()
        Thread {
            try {
                val appCtx = context.applicationContext
                val store = Store.get(appCtx)
                store.reconcileBackgroundLifecycleLocked(appCtx, syncSurfaces = false)
                FocusWidgetProvider.updateAll(appCtx)
                FocusScheduler.syncOngoingSessionNotification(appCtx, store.snapshot.value)
            } finally {
                pending.finish()
            }
        }.start()
    }
}
