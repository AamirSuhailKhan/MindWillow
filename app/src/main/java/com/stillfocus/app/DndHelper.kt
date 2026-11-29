package com.stillfocus.app

import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.core.content.edit

object DndHelper {
    private const val PREF_PREV_FILTER = "dnd_prev_filter"
    private const val PREF_APPLIED_BY_APP = "dnd_applied_by_app"
    private const val PREF_APPLIED_FILTER = "dnd_applied_filter"

    fun hasPolicyAccess(context: Context): Boolean =
        runCatching {
            context.getSystemService(NotificationManager::class.java)?.isNotificationPolicyAccessGranted == true
        }.getOrDefault(false)

    fun openPolicySettings(context: Context) {
        runCatching {
            context.startActivity(
                Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }

    fun applyFocusDnd(context: Context, store: Store, enable: Boolean) {
        if (!hasPolicyAccess(context)) return
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        runCatching {
            if (enable) {
                val cur = nm.currentInterruptionFilter
                if (!store.prefs.getBoolean(PREF_APPLIED_BY_APP, false)) {
                    if (cur == NotificationManager.INTERRUPTION_FILTER_ALL) {
                        store.prefs.edit {
                            putInt(PREF_PREV_FILTER, cur)
                            putInt(PREF_APPLIED_FILTER, NotificationManager.INTERRUPTION_FILTER_PRIORITY)
                            putBoolean(PREF_APPLIED_BY_APP, true)
                        }
                        nm.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_PRIORITY)
                    }
                }
            } else if (store.prefs.getBoolean(PREF_APPLIED_BY_APP, false)) {
                val applied = store.prefs.getInt(PREF_APPLIED_FILTER, NotificationManager.INTERRUPTION_FILTER_PRIORITY)
                val prev = store.prefs.getInt(PREF_PREV_FILTER, NotificationManager.INTERRUPTION_FILTER_ALL)
                // Only restore if the user has not manually overridden DND to another state
                if (nm.currentInterruptionFilter == applied) {
                    nm.setInterruptionFilter(prev)
                }
                store.prefs.edit { putBoolean(PREF_APPLIED_BY_APP, false) }
            }
        }
    }
}
