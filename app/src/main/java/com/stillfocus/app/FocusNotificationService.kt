package com.stillfocus.app

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.SystemClock
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.stillfocus.core.ModeCatalog
import com.stillfocus.core.NotificationFilterPolicy
import com.stillfocus.core.safePackage
import java.time.LocalDateTime

/**
 * Strictly optional user-enabled NotificationListenerService that locally silences non-ongoing
 * notifications from packages restricted by the active focus mode, timed block, or blocked list.
 *
 * Privacy guarantee: Reads only [StatusBarNotification.getPackageName], [android.app.Notification.category],
 * and [StatusBarNotification.isOngoing]. Notification titles, message text, sender names, and extras
 * are never accessed, logged, saved, or transmitted off-device.
 */
class FocusNotificationService : NotificationListenerService() {
    override fun onListenerConnected() {
        super.onListenerConnected()
        AppRuntimeState.isNotificationListenerBound = true
    }

    override fun onListenerDisconnected() {
        AppRuntimeState.isNotificationListenerBound = false
        super.onListenerDisconnected()
    }

    override fun onDestroy() {
        AppRuntimeState.isNotificationListenerBound = false
        super.onDestroy()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        sbn ?: return
        val appCtx = applicationContext
        val store = Store.get(appCtx)
        val snap = store.ensureLoadedLocked()
        val nowWall = System.currentTimeMillis()
        val nowElapsed = SystemClock.elapsedRealtime()
        val boot = bootCount(appCtx)
        val nowLocal = LocalDateTime.now()

        val restricted = HashSet<String>(snap.rules.filter { it.blocked }.map { it.pkg })
        snap.timedAppBlock?.takeIf { it.isActive(nowWall, nowElapsed, boot) }?.packages?.let {
            restricted.addAll(it)
        }
        val activeModeId = snap.activeMode?.modeId
        if (!activeModeId.isNullOrBlank()) {
            val activeMode = snap.modes.firstOrNull { it.id == activeModeId }
            if (activeMode != null && !activeMode.allowlistMode) {
                restricted.addAll(activeMode.apps)
            }
        }
        snap.modes
            .filter { !it.futureScoped && it.enabled && it.scheduleEnabled && it.isScheduledActive(nowLocal) && !it.allowlistMode }
            .forEach { restricted.addAll(it.apps) }

        val shouldDismiss = NotificationFilterPolicy.shouldDismiss(
            pkg = sbn.packageName.orEmpty(),
            ownPkg = appCtx.packageName,
            category = sbn.notification?.category,
            isOngoing = sbn.isOngoing || ((sbn.notification?.flags ?: 0) and android.app.Notification.FLAG_FOREGROUND_SERVICE) != 0,
            protectedPackages = ModeCatalog.DEFAULT_READING_STUDY_PACKAGES,
            listenerEnabled = true,
            userOptedIn = snap.notifFilterEnabled,
            restrictedPackagesNow = restricted
        )
        if (shouldDismiss && !AppRuntimeState.isShieldTemporarilyPaused) {
            runCatching { cancelNotification(sbn.key) }
        }
    }

    companion object {
        fun hasNotificationListenerAccess(context: Context): Boolean {
            val flat = Settings.Secure.getString(
                context.contentResolver,
                "enabled_notification_listeners"
            ).orEmpty()
            val expected = ComponentName(context, FocusNotificationService::class.java).flattenToString()
            val shortName = ComponentName(context, FocusNotificationService::class.java).flattenToShortString()
            return flat.split(':').any { entry ->
                val trimmed = entry.trim()
                trimmed.equals(expected, ignoreCase = true) || trimmed.equals(shortName, ignoreCase = true)
            }
        }

        fun openNotificationListenerSettings(context: Context) {
            val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                Intent(Settings.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS).apply {
                    putExtra(
                        Settings.EXTRA_NOTIFICATION_LISTENER_COMPONENT_NAME,
                        ComponentName(context, FocusNotificationService::class.java).flattenToString()
                    )
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            } else {
                Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            val fallback = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            runCatching { context.startActivity(intent) }
                .onFailure { runCatching { context.startActivity(fallback) } }
        }
    }
}
