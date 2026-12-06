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
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

enum class SoundMode(val id: String) {
    OFF("off"),
    SOFT_RAIN("rain"),
    FOREST_WIND("wind"),
    OCEAN_WAVES("ocean"),
    FLOWING_RIVER("river"),
    BROWN_NOISE("brown"),
    WHITE_NOISE("white"),
    FIREPLACE("fireplace"),
    GENTLE_AMBIENCE("ambience");

    companion object {
        fun fromId(id: String?): SoundMode = entries.firstOrNull { it.id == id } ?: OFF
    }
}

class AmbientAudio(private val context: Context) {
    private var player: MediaPlayer? = null
    private var track: AudioTrack? = null
    private var synthJob: Job? = null
    private val scope = CoroutineScope(Dispatchers.Default)

    @Volatile
    private var gainScale: Float = 1f

    @Volatile
    private var userVolume: Float = 0.7f

    @Volatile
    var activeMode: SoundMode = SoundMode.OFF
        private set

    fun setVolume(volume: Float) {
        userVolume = volume.coerceIn(0.15f, 1.0f)
        val eff = 0.35f * gainScale * userVolume
        runCatching { player?.setVolume(eff, eff) }
    }

    fun setMode(mode: SoundMode, volume: Float = userVolume): Boolean {
        userVolume = volume.coerceIn(0.15f, 1.0f)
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
                        val eff = 0.35f * gainScale * userVolume
                        setVolume(eff, eff)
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
            SoundMode.FOREST_WIND,
            SoundMode.OCEAN_WAVES,
            SoundMode.FLOWING_RIVER,
            SoundMode.BROWN_NOISE,
            SoundMode.WHITE_NOISE,
            SoundMode.FIREPLACE,
            SoundMode.GENTLE_AMBIENCE -> startSynthesizedLoop(mode)
        }
    }

    fun setDucked(ducked: Boolean) {
        gainScale = if (ducked) 0.28f else 1f
        val eff = 0.35f * gainScale * userVolume
        runCatching { player?.setVolume(eff, eff) }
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
            var lowPass = 0.0
            var midPass = 0.0
            var prevRaw = 0.0
            var popEnv = 0.0
            var lfoPhase = 0.0
            var padPhaseA = 0.0
            var padPhaseC = 0.0
            var padPhaseE = 0.0
            val lfoStep = (2.0 * PI * 0.12) / sampleRate
            val oceanStep = (2.0 * PI * 0.11) / sampleRate
            val riverStep = (2.0 * PI * 0.90) / sampleRate
            val padStepA = (2.0 * PI * 220.0) / sampleRate
            val padStepC = (2.0 * PI * 277.18) / sampleRate
            val padStepE = (2.0 * PI * 329.63) / sampleRate
            try {
                while (isActive) {
                    val scale = gainScale * userVolume
                    for (i in buf.indices) {
                        val white = rng.nextDouble(-1.0, 1.0)
                        brown = (brown + 0.02 * white) / 1.02
                        lowPass = lowPass * 0.65 + white * 0.35
                        midPass = midPass * 0.80 + (white - prevRaw) * 0.20
                        prevRaw = white

                        val rawSignal = when (mode) {
                            SoundMode.FOREST_WIND -> {
                                lfoPhase = (lfoPhase + lfoStep) % (2.0 * PI)
                                brown * 3.0 * (0.45 + 0.35 * sin(lfoPhase))
                            }
                            SoundMode.OCEAN_WAVES -> {
                                lfoPhase = (lfoPhase + oceanStep) % (2.0 * PI)
                                val swell = ((1.0 + sin(lfoPhase)) * 0.5).pow(1.6)
                                (brown * 2.4 + lowPass * 0.32) * (0.20 + 0.72 * swell)
                            }
                            SoundMode.FLOWING_RIVER -> {
                                lfoPhase = (lfoPhase + riverStep) % (2.0 * PI)
                                val ripple = 0.72 + 0.24 * sin(lfoPhase)
                                (brown * 1.45 + lowPass * 0.42 + midPass * 0.12) * ripple
                            }
                            SoundMode.BROWN_NOISE -> brown * 2.15
                            SoundMode.WHITE_NOISE -> lowPass * 0.62
                            SoundMode.FIREPLACE -> {
                                if (popEnv < 0.02 && rng.nextDouble() < 0.00045) {
                                    popEnv = rng.nextDouble(0.28, 0.72)
                                }
                                popEnv *= 0.88
                                val crackle = white * popEnv * 0.55
                                brown * 2.4 + crackle
                            }
                            SoundMode.GENTLE_AMBIENCE -> {
                                padPhaseA = (padPhaseA + padStepA) % (2.0 * PI)
                                padPhaseC = (padPhaseC + padStepC) % (2.0 * PI)
                                padPhaseE = (padPhaseE + padStepE) % (2.0 * PI)
                                lfoPhase = (lfoPhase + lfoStep * 0.65) % (2.0 * PI)
                                val breath = 0.65 + 0.35 * sin(lfoPhase)
                                // Calm harmonic triad (A3 + C#4 + E4) with independent phase accumulators
                                val pad = (
                                    sin(padPhaseA) * 0.24 +
                                        sin(padPhaseC) * 0.16 +
                                        sin(padPhaseE) * 0.14
                                ) * breath + brown * 0.9
                                pad * 0.85
                            }
                            else -> 0.0
                        }
                        val sample = (rawSignal * scale * 16000.0).toInt().coerceIn(-32000, 32000)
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
