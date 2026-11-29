package com.stillfocus.app

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.stillfocus.core.TransitionResult
import com.stillfocus.core.isStandaloneSessionId
import java.util.concurrent.Executors

class FocusQuickTileService : TileService() {
    private val mainHandler = Handler(Looper.getMainLooper())
    private val worker = Executors.newSingleThreadExecutor()

    override fun onStartListening() {
        super.onStartListening()
        syncTileState()
    }

    override fun onClick() {
        super.onClick()
        val store = Store.get(applicationContext)
        worker.execute {
            val snap = store.snapshot.value
            val activeDesc = store.currentActiveSessionDescriptor()
            if (snap.parentConfig.kidsModeActive || activeDesc?.kidsLocked == true || activeDesc?.strict == true) {
                mainHandler.post { openMainApp() }
                return@execute
            }

            val result: TransitionResult = when {
                activeDesc != null -> {
                    val res = store.tryFinishActiveLocked(complete = false)
                    if (res == TransitionResult.Allowed && snap.autoDndEnabled) {
                        DndHelper.applyFocusDnd(applicationContext, store, enable = false)
                    }
                    res
                }
                else -> {
                    val defaultMode = snap.modes.firstOrNull { it.id == "study" }
                        ?: snap.modes.first { !it.futureScoped }
                    val res = store.tryStartModeLocked(defaultMode.id, subject = "General")
                    if (res == TransitionResult.Allowed && defaultMode.dndSuggested && snap.autoDndEnabled) {
                        DndHelper.applyFocusDnd(applicationContext, store, enable = true)
                    }
                    res
                }
            }

            mainHandler.post {
                if (result != TransitionResult.Allowed) {
                    openMainApp()
                } else {
                    syncTileState()
                }
            }
        }
    }

    override fun onDestroy() {
        worker.shutdown()
        super.onDestroy()
    }

    private fun openMainApp() {
        val intent = Intent(this, MainActivity::class.java).apply {
            putExtra("open_tab", 1)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startActivityAndCollapse(
                PendingIntent.getActivity(
                    this,
                    0,
                    intent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            )
        } else {
            startLegacyTileActivity(intent)
        }
    }

    @Suppress("DEPRECATION")
    @SuppressLint("StartActivityAndCollapseDeprecated")
    private fun startLegacyTileActivity(intent: Intent) {
        startActivityAndCollapse(intent)
    }

    private fun syncTileState() {
        val localized = LocaleHelper.wrapContext(applicationContext)
        val snap = Store.get(applicationContext).snapshot.value
        val activeMode = snap.activeMode
        val tile = qsTile ?: return
        tile.label = localized.getString(R.string.app_name)
        when {
            snap.parentConfig.kidsModeActive -> {
                tile.state = Tile.STATE_ACTIVE
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    tile.subtitle = localized.getString(R.string.mode_title_kids)
                }
            }
            activeMode != null -> {
                tile.state = Tile.STATE_ACTIVE
                val modeObj = if (isStandaloneSessionId(activeMode.modeId)) null
                else snap.modes.firstOrNull { it.id == activeMode.modeId }
                val labelName = when {
                    modeObj != null -> LocaleHelper.localizedModeName(localized, modeObj)
                    activeMode.clock.stopwatchMode -> localized.getString(R.string.focus_stopwatch_title)
                    else -> activeMode.subject.ifBlank { localized.getString(R.string.focus_session_label_default) }
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    tile.subtitle = if (activeMode.clock.paused) {
                        "$labelName \u00B7 ${localized.getString(R.string.mode_paused_badge)}"
                    } else {
                        labelName
                    }
                }
            }
            snap.active != null && snap.active.kind == "focus" -> {
                tile.state = Tile.STATE_ACTIVE
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    tile.subtitle = snap.active.subject
                }
            }
            else -> {
                tile.state = Tile.STATE_INACTIVE
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    tile.subtitle = localized.getString(R.string.focus_start_btn)
                }
            }
        }
        tile.updateTile()
    }
}
