package com.stillfocus.app

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object AmbientAudioBus {
    private val _selectedMode = MutableStateFlow(SoundMode.OFF)
    val selectedMode: StateFlow<SoundMode> = _selectedMode.asStateFlow()

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _volume = MutableStateFlow(0.7f)
    val volume: StateFlow<Float> = _volume.asStateFlow()

    private const val PREF_FILE = "settings"
    private const val KEY_SOUND_MODE = "sound_mode"
    private const val KEY_SOUND_VOL = "sound_volume"

    private fun saveModePref(context: Context, mode: SoundMode) {
        context.applicationContext.getSharedPreferences(PREF_FILE, Context.MODE_PRIVATE)
            .edit { putString(KEY_SOUND_MODE, mode.id) }
    }

    fun restoreSavedSelection(context: Context) {
        val prefs = context.applicationContext.getSharedPreferences(PREF_FILE, Context.MODE_PRIVATE)
        val savedVol = prefs.getFloat(KEY_SOUND_VOL, 0.7f).coerceIn(0.15f, 1.0f)
        _volume.value = savedVol
        val savedMode = SoundMode.fromId(prefs.getString(KEY_SOUND_MODE, SoundMode.OFF.id))
        if (!_isPlaying.value) {
            _selectedMode.value = savedMode
        }
    }

    internal fun publish(mode: SoundMode, playing: Boolean) {
        _selectedMode.value = mode
        _isPlaying.value = playing
    }

    fun setVolume(context: Context, volume: Float) {
        val clamped = volume.coerceIn(0.15f, 1.0f)
        _volume.value = clamped
        context.applicationContext.getSharedPreferences(PREF_FILE, Context.MODE_PRIVATE)
            .edit { putFloat(KEY_SOUND_VOL, clamped) }
        if (_selectedMode.value == SoundMode.OFF) return
        val appCtx = context.applicationContext
        runCatching {
            appCtx.startService(
                Intent(appCtx, AmbientAudioService::class.java).apply {
                    action = AmbientAudioService.ACTION_VOLUME
                    putExtra(AmbientAudioService.EXTRA_VOLUME, clamped)
                }
            )
        }
    }

    fun setMode(context: Context, mode: SoundMode, playNow: Boolean = true) {
        val appCtx = context.applicationContext
        saveModePref(appCtx, mode)
        if (mode == SoundMode.OFF) {
            stop(appCtx, clearSavedSelection = true)
            return
        }
        _selectedMode.value = mode
        if (!playNow) return
        val intent = Intent(appCtx, AmbientAudioService::class.java).apply {
            action = AmbientAudioService.ACTION_PLAY
            putExtra(AmbientAudioService.EXTRA_MODE, mode.id)
            putExtra(AmbientAudioService.EXTRA_VOLUME, _volume.value)
        }
        runCatching { ContextCompat.startForegroundService(appCtx, intent) }
            .onFailure {
                runCatching { appCtx.startService(intent) }
            }
    }

    fun pauseForSession(context: Context) {
        if (_selectedMode.value == SoundMode.OFF || !_isPlaying.value) return
        val appCtx = context.applicationContext
        runCatching {
            appCtx.startService(Intent(appCtx, AmbientAudioService::class.java).apply { action = AmbientAudioService.ACTION_PAUSE })
        }
    }

    fun resumeForSession(context: Context) {
        if (_selectedMode.value == SoundMode.OFF || _isPlaying.value) return
        val appCtx = context.applicationContext
        runCatching {
            ContextCompat.startForegroundService(
                appCtx,
                Intent(appCtx, AmbientAudioService::class.java).apply { action = AmbientAudioService.ACTION_RESUME }
            )
        }
    }

    fun stop(context: Context, clearSavedSelection: Boolean = true) {
        val appCtx = context.applicationContext
        if (clearSavedSelection) {
            saveModePref(appCtx, SoundMode.OFF)
            _selectedMode.value = SoundMode.OFF
        }
        _isPlaying.value = false
        runCatching { appCtx.stopService(Intent(appCtx, AmbientAudioService::class.java)) }
    }
}

/**
 * Media-playback foreground service for soothing focus background audio with proper
 * AudioFocusRequest handling and session-end shutdown guarantees.
 */
class AmbientAudioService : Service() {
    private lateinit var engine: AmbientAudio
    private var desiredMode: SoundMode = SoundMode.OFF
    private var pausedByUser = false
    private var pausedByFocusLoss = false
    private var audioFocusRequest: AudioFocusRequest? = null

    private val audioFocusListener = AudioManager.OnAudioFocusChangeListener { focusChange ->
        when (focusChange) {
            AudioManager.AUDIOFOCUS_GAIN -> {
                pausedByFocusLoss = false
                engine.setDucked(false)
                if (!pausedByUser && desiredMode != SoundMode.OFF) {
                    val started = engine.setMode(desiredMode)
                    AmbientAudioBus.publish(desiredMode, started)
                    updateForegroundNotification()
                }
            }
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> {
                engine.setDucked(true)
            }
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> {
                if (engine.activeMode != SoundMode.OFF) {
                    pausedByFocusLoss = true
                    engine.stop()
                    AmbientAudioBus.publish(desiredMode, false)
                    updateForegroundNotification()
                }
            }
            AudioManager.AUDIOFOCUS_LOSS -> {
                stopPlaybackAndSelf()
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        engine = AmbientAudio(applicationContext)
        ensureAudioChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopPlaybackAndSelf()
                return START_NOT_STICKY
            }
            ACTION_PAUSE -> {
                pausedByUser = true
                engine.stop()
                AmbientAudioBus.publish(desiredMode, false)
                updateForegroundNotification()
                return START_NOT_STICKY
            }
            ACTION_VOLUME -> {
                val vol = intent.getFloatExtra(EXTRA_VOLUME, AmbientAudioBus.volume.value)
                engine.setVolume(vol)
                return START_NOT_STICKY
            }
            ACTION_RESUME -> {
                startForegroundWithType(buildNotification(playing = false))
                if (desiredMode == SoundMode.OFF) {
                    stopPlaybackAndSelf()
                } else if (requestAudioFocus()) {
                    pausedByUser = false
                    pausedByFocusLoss = false
                    val started = engine.setMode(desiredMode, AmbientAudioBus.volume.value)
                    if (started) {
                        AmbientAudioBus.publish(desiredMode, true)
                        updateForegroundNotification()
                    } else {
                        stopPlaybackAndSelf()
                    }
                } else {
                    pausedByFocusLoss = true
                    AmbientAudioBus.publish(desiredMode, false)
                    updateForegroundNotification()
                }
                return START_NOT_STICKY
            }
            else -> {
                val id = intent?.getStringExtra(EXTRA_MODE).orEmpty()
                val reqVol = intent?.getFloatExtra(EXTRA_VOLUME, AmbientAudioBus.volume.value) ?: AmbientAudioBus.volume.value
                val nextMode = SoundMode.entries.firstOrNull { it.id == id } ?: SoundMode.OFF
                if (nextMode == SoundMode.OFF) {
                    stopPlaybackAndSelf()
                    return START_NOT_STICKY
                }
                desiredMode = nextMode
                pausedByUser = false
                pausedByFocusLoss = false
                startForegroundWithType(buildNotification(playing = false))
                if (requestAudioFocus()) {
                    val started = engine.setMode(nextMode, reqVol)
                    if (started) {
                        AmbientAudioBus.publish(nextMode, true)
                        updateForegroundNotification()
                    } else {
                        stopPlaybackAndSelf()
                    }
                } else {
                    pausedByFocusLoss = true
                    AmbientAudioBus.publish(nextMode, false)
                    updateForegroundNotification()
                }
                return START_NOT_STICKY
            }
        }
    }

    override fun onDestroy() {
        abandonAudioFocus()
        engine.stop()
        AmbientAudioBus.publish(SoundMode.OFF, false)
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun stopPlaybackAndSelf() {
        desiredMode = SoundMode.OFF
        pausedByUser = false
        pausedByFocusLoss = false
        abandonAudioFocus()
        engine.stop()
        AmbientAudioBus.publish(SoundMode.OFF, false)
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun startForegroundWithType(notif: Notification) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(NOTIF_AUDIO_ID, notif, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)
        } else {
            startForeground(NOTIF_AUDIO_ID, notif)
        }
    }

    private fun updateForegroundNotification() {
        val playing = engine.activeMode != SoundMode.OFF && !pausedByUser && !pausedByFocusLoss
        startForegroundWithType(buildNotification(playing = playing))
    }

    private fun requestAudioFocus(): Boolean {
        val am = getSystemService(AudioManager::class.java) ?: return true
        val req = audioFocusRequest ?: AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
            )
            .setAcceptsDelayedFocusGain(true)
            .setOnAudioFocusChangeListener(audioFocusListener)
            .build()
            .also { audioFocusRequest = it }
        return am.requestAudioFocus(req) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
    }

    private fun abandonAudioFocus() {
        val am = getSystemService(AudioManager::class.java) ?: return
        audioFocusRequest?.let { runCatching { am.abandonAudioFocusRequest(it) } }
        audioFocusRequest = null
    }

    private fun ensureAudioChannel() {
        val nm = getSystemService(NotificationManager::class.java) ?: return
        val localized = LocaleHelper.wrapContext(applicationContext)
        val ch = NotificationChannel(
            CHANNEL_AUDIO_ID,
            localized.getString(R.string.audio_channel_name),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = localized.getString(R.string.audio_channel_desc)
            setShowBadge(false)
        }
        nm.createNotificationChannel(ch)
    }

    private fun buildNotification(playing: Boolean): Notification {
        val localized = LocaleHelper.wrapContext(applicationContext)
        val modeLabel = when (desiredMode) {
            SoundMode.SOFT_RAIN -> localized.getString(R.string.sound_rain)
            SoundMode.FOREST_WIND -> localized.getString(R.string.sound_wind)
            SoundMode.OCEAN_WAVES -> localized.getString(R.string.sound_ocean)
            SoundMode.FLOWING_RIVER -> localized.getString(R.string.sound_river)
            SoundMode.BROWN_NOISE -> localized.getString(R.string.sound_brown)
            SoundMode.WHITE_NOISE -> localized.getString(R.string.sound_white)
            SoundMode.FIREPLACE -> localized.getString(R.string.sound_fireplace)
            SoundMode.GENTLE_AMBIENCE -> localized.getString(R.string.sound_ambience)
            SoundMode.OFF -> localized.getString(R.string.sound_off)
        }
        val contentIntent = PendingIntent.getActivity(
            this,
            51,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra("open_tab", 1)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val toggleIntent = PendingIntent.getService(
            this,
            52,
            Intent(this, AmbientAudioService::class.java).apply {
                action = if (playing) ACTION_PAUSE else ACTION_RESUME
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val stopIntent = PendingIntent.getService(
            this,
            53,
            Intent(this, AmbientAudioService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val subtitle = if (playing) {
            modeLabel
        } else {
            "$modeLabel · ${localized.getString(R.string.audio_paused_label)}"
        }
        return NotificationCompat.Builder(this, CHANNEL_AUDIO_ID)
            .setSmallIcon(R.drawable.ic_tile_focus)
            .setContentTitle(localized.getString(R.string.focus_sound_title))
            .setContentText(subtitle)
            .setContentIntent(contentIntent)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .addAction(
                0,
                localized.getString(if (playing) R.string.audio_action_pause else R.string.audio_action_resume),
                toggleIntent
            )
            .addAction(0, localized.getString(R.string.audio_action_stop), stopIntent)
            .build()
    }

    companion object {
        const val ACTION_PLAY = "com.stillfocus.app.AUDIO_PLAY"
        const val ACTION_PAUSE = "com.stillfocus.app.AUDIO_PAUSE"
        const val ACTION_RESUME = "com.stillfocus.app.AUDIO_RESUME"
        const val ACTION_STOP = "com.stillfocus.app.AUDIO_STOP"
        const val ACTION_VOLUME = "com.stillfocus.app.AUDIO_VOLUME"
        const val EXTRA_MODE = "sound_mode"
        const val EXTRA_VOLUME = "sound_volume"
        private const val CHANNEL_AUDIO_ID = "focus_audio"
        private const val NOTIF_AUDIO_ID = 4104
    }
}
