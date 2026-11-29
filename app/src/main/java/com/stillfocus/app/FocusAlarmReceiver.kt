package com.stillfocus.app

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class FocusAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != ACTION_SESSION_EXPIRED) return
        val pending = goAsync()
        Thread {
            try {
                val store = Store.get(context.applicationContext)
                store.reconcileBackgroundLifecycleLocked(context.applicationContext)
                FocusWidgetProvider.updateAll(context.applicationContext)
            } finally {
                pending.finish()
            }
        }.start()
    }

    companion object {
        const val ACTION_SESSION_EXPIRED = "com.stillfocus.app.ACTION_SESSION_EXPIRED"
    }
}
