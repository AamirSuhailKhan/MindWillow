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

    @Volatile
    var activeMode: SoundMode = SoundMode.OFF
        private set

    fun setMode(mode: SoundMode): Boolean {
        if (mode == activeMode && (mode == SoundMode.OFF || player != null || track != null)) {
            return mode != SoundMode.OFF
        }
        stop()
        gainScale = 1f
        return when (mode) {
            SoundMode.OFF -> true
            SoundMode.SOFT_RAIN -> {
                val created = runCatching {
                    MediaPlayer.create(context, R.raw.soft_rain)?.apply {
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
                }.getOrNull()
                if (created != null) {
                    player = created
                    activeMode = mode
                    true
                } else {
                    activeMode = SoundMode.OFF
                    false
                }
            }
            SoundMode.FOREST_WIND, SoundMode.BROWN_NOISE -> startSynthesizedLoop(mode)
        }
    }

    fun setDucked(ducked: Boolean) {
        gainScale = if (ducked) 0.28f else 1f
        runCatching { player?.setVolume(0.35f * gainScale, 0.35f * gainScale) }
    }

    private fun startSynthesizedLoop(mode: SoundMode): Boolean {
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
        }.getOrNull() ?: return false

        val played = runCatching { audioTrack.play() }.isSuccess
        if (!played) {
            runCatching { audioTrack.release() }
            activeMode = SoundMode.OFF
            return false
        }

        track = audioTrack
        activeMode = mode

        synthJob = scope.launch {
            val buf = ShortArray(minBuf / 2)
            val rng = Random(System.currentTimeMillis())
            var brown = 0.0
            var lfoPhase = 0.0
            val lfoStep = (2.0 * PI * 0.12) / sampleRate
            try {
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
            } finally {
                // Release AudioTrack only after write() exits so stop() never races native playback buffers.
                runCatching { audioTrack.stop() }
                runCatching { audioTrack.release() }
            }
        }
        return true
    }

    fun stop() {
        activeMode = SoundMode.OFF
        val oldJob = synthJob
        synthJob = null
        val oldTrack = track
        track = null
        runCatching { oldTrack?.pause() }
        runCatching { oldTrack?.flush() }
        oldJob?.cancel()
        if (oldJob == null && oldTrack != null) {
            runCatching { oldTrack.stop() }
            runCatching { oldTrack.release() }
        }
        runCatching { player?.release() }
        player = null
    }
}
