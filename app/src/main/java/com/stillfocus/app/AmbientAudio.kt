package com.stillfocus.app

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.MediaPlayer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

enum class SoundMode(val id: String) {
    OFF("off"),
    SOFT_RAIN("rain"),
    FOREST_WIND("wind"),
    BROWN_NOISE("brown")
}

class AmbientAudio(private val context: Context) {
    private var player: MediaPlayer? = null
    private var track: AudioTrack? = null
    private var synthJob: Job? = null
    private val scope = CoroutineScope(Dispatchers.Default)

    @Volatile
    private var gainScale: Float = 1f

    var activeMode: SoundMode = SoundMode.OFF
        private set

    fun setMode(mode: SoundMode) {
        if (mode == activeMode && (mode == SoundMode.OFF || player != null || track != null)) return
        stop()
        activeMode = mode
        gainScale = 1f
        when (mode) {
            SoundMode.OFF -> Unit
            SoundMode.SOFT_RAIN -> {
                player = MediaPlayer.create(context, R.raw.soft_rain)?.apply {
                    setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    isLooping = true
                    setVolume(0.35f * gainScale, 0.35f * gainScale)
                    start()
                }
            }
            SoundMode.FOREST_WIND, SoundMode.BROWN_NOISE -> startSynthesizedLoop(mode)
        }
    }

    fun setDucked(ducked: Boolean) {
        gainScale = if (ducked) 0.28f else 1f
        runCatching { player?.setVolume(0.35f * gainScale, 0.35f * gainScale) }
    }

    private fun startSynthesizedLoop(mode: SoundMode) {
        val sampleRate = 22050
        val minBuf = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(2048)

        val audioTrack = runCatching {
            AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(minBuf * 2)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()
        }.getOrNull() ?: return

        track = audioTrack
        runCatching { audioTrack.play() }.onFailure {
            stop()
            return
        }

        synthJob = scope.launch {
            val buf = ShortArray(minBuf / 2)
            val rng = Random(System.currentTimeMillis())
            var brown = 0.0
            var lfoPhase = 0.0
            val lfoStep = (2.0 * PI * 0.12) / sampleRate
            while (isActive) {
                val scale = gainScale
                for (i in buf.indices) {
                    val white = rng.nextDouble(-1.0, 1.0)
                    brown = (brown + 0.02 * white) / 1.02
                    val gain = if (mode == SoundMode.FOREST_WIND) {
                        lfoPhase += lfoStep
                        if (lfoPhase > 2.0 * PI) lfoPhase -= 2.0 * PI
                        0.45 + 0.35 * sin(lfoPhase)
                    } else {
                        0.65
                    }
                    val sample = (brown * 3.2 * gain * scale * 16000.0).toInt().coerceIn(-32000, 32000)
                    buf[i] = sample.toShort()
                }
                val written = runCatching { audioTrack.write(buf, 0, buf.size) }.getOrDefault(-1)
                if (written < 0) break
            }
        }
    }

    fun stop() {
        activeMode = SoundMode.OFF
        synthJob?.cancel()
        synthJob = null
        runCatching { player?.release() }
        player = null
        runCatching {
            track?.stop()
            track?.release()
        }
        track = null
    }
}
