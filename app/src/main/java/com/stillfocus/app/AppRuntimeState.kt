package com.stillfocus.app

import android.Manifest
import android.app.Activity
import android.app.AlarmManager
import android.app.Application
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import androidx.core.content.ContextCompat
import com.stillfocus.core.ShieldHealthSnapshot

object AppRuntimeState {
    @Volatile
    var isMainActivityForeground: Boolean = false

    @Volatile
    var isAccessibilityBound: Boolean = false

    @Volatile
    var isAccessibilityInterrupted: Boolean = false

    @Volatile
    var isShieldTemporarilyPaused: Boolean = false

    @Volatile
    var floatingPillHiddenSessionId: Long? = null

    fun registerActivityTracker(app: Application) {
        app.registerActivityLifecycleCallbacks(object : Application.ActivityLifecycleCallbacks {
            override fun onActivityStarted(activity: Activity) {
                if (activity is MainActivity) {
                    isMainActivityForeground = true
                }
            }

            override fun onActivityResumed(activity: Activity) {
                if (activity is MainActivity) {
                    isMainActivityForeground = true
                }
            }

            override fun onActivityPaused(activity: Activity) {
                if (activity is MainActivity && !activity.isChangingConfigurations) {
                    isMainActivityForeground = false
                }
            }

            override fun onActivityStopped(activity: Activity) {
                if (activity is MainActivity && !activity.isChangingConfigurations) {
                    isMainActivityForeground = false
                }
            }

            override fun onActivityDestroyed(activity: Activity) {
                if (activity is MainActivity && !activity.isChangingConfigurations) {
                    isMainActivityForeground = false
                }
            }

            override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) {}
            override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) {}
        })
    }

    fun isLikelySideloadRestricted(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return false
        return runCatching {
            val info = context.packageManager.getInstallSourceInfo(context.packageName)
            info.installingPackageName.isNullOrBlank()
        }.getOrDefault(true)
    }

    fun computeShieldHealth(context: Context): ShieldHealthSnapshot {
        val settingEnabled = hasBlocking(context)
        val notificationsGranted = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        val exactAlarmsGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.getSystemService(AlarmManager::class.java)?.canScheduleExactAlarms() == true
        } else {
            true
        }
        val batteryIgnored = context.getSystemService(PowerManager::class.java)
            ?.isIgnoringBatteryOptimizations(context.packageName) == true

        return ShieldHealthSnapshot(
            accessibilitySettingEnabled = settingEnabled,
            serviceBound = isAccessibilityBound,
            serviceInterrupted = isAccessibilityInterrupted,
            usageStatsGranted = hasUsage(context),
            notificationsGranted = notificationsGranted,
            exactAlarmsGranted = exactAlarmsGranted,
            batteryOptimizationIgnored = batteryIgnored,
            likelySideloadRestricted = isLikelySideloadRestricted(context),
            temporarilyPaused = isShieldTemporarilyPaused
        )
    }
}
