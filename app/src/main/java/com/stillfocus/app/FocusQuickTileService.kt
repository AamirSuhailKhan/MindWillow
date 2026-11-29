package com.stillfocus.app

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService

class FocusQuickTileService : TileService() {
    override fun onStartListening() {
        super.onStartListening()
        syncTileState()
    }

    override fun onClick() {
        super.onClick()
        val store = Store.get(this)
        val snap = store.snapshot.value
        val activeMode = snap.activeMode
        val legacyActive = snap.active
        val parentLocked = snap.parentConfig.kidsModeActive || snap.isStrictActive()

        if (parentLocked) {
            openMainApp()
            return
        }

        when {
            activeMode != null -> {
                store.finishActiveModeAsync(complete = false)
                if (snap.autoDndEnabled) {
                    DndHelper.applyFocusDnd(this, store, enable = false)
                }
            }
            legacyActive != null && legacyActive.kind == "focus" -> {
                store.finishAsync(legacyActive)
                if (snap.autoDndEnabled) {
                    DndHelper.applyFocusDnd(this, store, enable = false)
                }
            }
            else -> {
                val defaultMode = snap.modes.firstOrNull { it.id == "study" } ?: snap.modes.first()
                store.startModeAsync(defaultMode.id, subject = "General")
                if (defaultMode.dndSuggested && snap.autoDndEnabled) {
                    DndHelper.applyFocusDnd(this, store, enable = true)
                }
            }
        }
        syncTileState()
    }

    private fun openMainApp() {
        val intent = Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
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
        val snap = Store.get(this).snapshot.value
        val activeMode = snap.activeMode
        val tile = qsTile ?: return
        tile.label = localized.getString(R.string.app_name)
        when {
            snap.parentConfig.kidsModeActive -> {
                tile.state = Tile.STATE_ACTIVE
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    tile.subtitle = localized.getString(R.string.mode_kids_title)
                }
            }
            activeMode != null -> {
                tile.state = Tile.STATE_ACTIVE
                val modeObj = snap.modes.firstOrNull { it.id == activeMode.modeId }
                val modeName = if (modeObj != null) {
                    LocaleHelper.localizedModeName(localized, modeObj)
                } else {
                    localized.getString(R.string.focus_headline_running)
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    tile.subtitle = if (activeMode.clock.paused) {
                        "$modeName · ${localized.getString(R.string.mode_paused_badge)}"
                    } else {
                        modeName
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
