package com.stillfocus.app

import android.app.Application

class StillFocusApp : Application() {
    val store: Store by lazy { Store.create(this) }

    override fun onCreate() {
        super.onCreate()
        AppRuntimeState.registerActivityTracker(this)
    }
}
