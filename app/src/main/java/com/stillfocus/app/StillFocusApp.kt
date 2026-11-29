package com.stillfocus.app

import android.app.Application
import android.content.ComponentCallbacks2

class StillFocusApp : Application() {
    val store: Store by lazy { Store.create(this) }

    override fun onCreate() {
        super.onCreate()
        AppRuntimeState.registerActivityTracker(this)
    }

    @Suppress("DEPRECATION")
    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        when {
            level >= ComponentCallbacks2.TRIM_MEMORY_BACKGROUND || level == ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN -> {
                AppIconCache.trim(25)
            }
            level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW -> {
                AppIconCache.trim(50)
            }
        }
    }

    override fun onLowMemory() {
        super.onLowMemory()
        AppIconCache.clear()
    }
}
