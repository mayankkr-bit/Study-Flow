package com.mayank.studyflow.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.mayank.studyflow.data.AmbientSound
import com.mayank.studyflow.data.ChimeTone
import java.util.Random
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * 100% offline synthesized audio engine powered by Android AudioTrack.
 * Generates 6 looping ambient focus sounds and 5 short completion chime tones
 * with zero external MP3 assets and safe background thread lifecycle.
 */
class StudyFlowAudioEngine {

    @Volatile
    private var activeSound: AmbientSound = AmbientSound.OFF

    @Volatile
    private var currentVolume: Float = 0.55f

    @Volatile
    private var isLoopRunning: Boolean = false

    @Volatile
    private var activeAmbientTrack: AudioTrack? = null

    private var ambientThread: Thread? = null
    private val lock = Any()

    fun setVolume(volume: Float) {
        currentVolume = volume.coerceIn(0f, 1f)
    }

    fun startAmbient(sound: AmbientSound, volume: Float = currentVolume) {
        currentVolume = volume.coerceIn(0f, 1f)
        if (sound == AmbientSound.OFF) {
            stopAmbient()
            return
        }
        synchronized(lock) {
            if (activeSound == sound && isLoopRunning) return
            stopAmbientLocked()
            activeSound = sound
            isLoopRunning = true

            try {
                val worker = Thread {
                    runAmbientLoop(sound)
                }.apply {
                    name = "StudyFlow-Ambient-${sound.key}"
                    isDaemon = true
                    priority = Thread.MIN_PRIORITY + 1
                }
                ambientThread = worker
                worker.start()
            } catch (_: Throwable) {
                isLoopRunning = false
                activeSound = AmbientSound.OFF
                ambientThread = null
            }
        }
    }

    fun stopAmbient() {
        synchronized(lock) {
            stopAmbientLocked()
        }
    }

    private fun stopAmbientLocked() {
        isLoopRunning = false
        activeSound = AmbientSound.OFF
        val trackToStop = activeAmbientTrack
        activeAmbientTrack = null
        if (trackToStop != null) {
            try {
                trackToStop.pause()
                trackToStop.flush()
                trackToStop.stop()
            } catch (_: Exception) {
            }
        }
        ambientThread?.interrupt()
        ambientThread = null
    }

    private fun runAmbientLoop(sound: AmbientSound) {
        val sampleRate = AMBIENT_SAMPLE_RATE
        val minBuf = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(2048)

        val chunkSize = 1024
        val track = try {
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
        } catch (_: Throwable) {
            return
        }

        activeAmbientTrack = track
        val buffer = ShortArray(chunkSize)
        val rng = Random()
        var brown = 0.0
        var lpState = 0.0
        var hpState = 0.0
        var phase = 0L
        var dropAmp = 0.0
        val fadeSamples = (sampleRate * 0.12).toLong().coerceAtLeast(1L)

        try {
            track.play()
            while (isLoopRunning && !Thread.currentThread().isInterrupted) {
                val baseGain = (currentVolume * 0.48f).toDouble()
                for (i in 0 until chunkSize) {
                    val t = phase.toDouble() / sampleRate.toDouble()
                    val fadeIn = if (phase < fadeSamples) phase.toDouble() / fadeSamples.toDouble() else 1.0
                    val gain = baseGain * fadeIn
                    val sample = when (sound) {
                        AmbientSound.RAIN -> {
                            val white = rng.nextDouble() * 2.0 - 1.0
                            brown = (brown + 0.04 * white) / 1.04
                            lpState = lpState + 0.22 * (white - lpState)
                            if (rng.nextInt(3200) == 0) {
                                dropAmp = 0.28 + rng.nextDouble() * 0.22
                            }
                            dropAmp *= 0.996
                            val drop = dropAmp * sin(2.0 * PI * (1100.0 + (phase % 317)) * t)
                            (brown * 1.9 + lpState * 0.42 + drop) * 0.72
                        }
                        AmbientSound.LOFI_HUM -> {
                            val lfo = 0.85 + 0.15 * sin(2.0 * PI * 0.14 * t)
                            val chord = (
                                sin(2.0 * PI * 110.0 * t) * 0.34 +
                                    sin(2.0 * PI * 164.81 * t) * 0.22 +
                                    sin(2.0 * PI * 220.0 * t) * 0.16 +
                                    sin(2.0 * PI * 261.63 * t) * 0.12
                                ) * lfo
                            val warmth = (rng.nextDouble() * 2.0 - 1.0) * 0.03
                            lpState += 0.08 * (warmth - lpState)
                            chord * 0.55 + lpState
                        }
                        AmbientSound.WHITE_NOISE -> {
                            val white = rng.nextDouble() * 2.0 - 1.0
                            lpState += 0.35 * (white - lpState)
                            lpState * 0.48
                        }
                        AmbientSound.FOREST_WIND -> {
                            val white = rng.nextDouble() * 2.0 - 1.0
                            val sweep = 0.03 + 0.11 * (0.5 + 0.5 * sin(2.0 * PI * 0.09 * t))
                            lpState += sweep * (white - lpState)
                            hpState += 0.008 * (lpState - hpState)
                            val gust = 0.45 + 0.55 * (0.5 + 0.5 * sin(2.0 * PI * 0.055 * t + 1.1))
                            (lpState - hpState) * 1.65 * gust
                        }
                        AmbientSound.CAFE_BROWN -> {
                            val white = rng.nextDouble() * 2.0 - 1.0
                            brown = (brown + 0.025 * white) / 1.025
                            val murmur = sin(2.0 * PI * 0.23 * t) * 0.12 + 0.88
                            brown * 2.8 * murmur
                        }
                        AmbientSound.OFF -> 0.0
                    }

                    val clamped = (sample * gain).coerceIn(-0.95, 0.95)
                    buffer[i] = (clamped * Short.MAX_VALUE).toInt().toShort()
                    phase++
                }
                track.write(buffer, 0, chunkSize)
            }
        } catch (_: Throwable) {
            // Safe exit on interrupt/audio focus loss
        } finally {
            if (activeAmbientTrack === track) {
                activeAmbientTrack = null
            }
            try {
                track.stop()
            } catch (_: Throwable) {
            }
            try {
                track.release()
            } catch (_: Throwable) {
            }
        }
    }

    fun playChime(tone: ChimeTone, volume: Float = 0.72f) {
        val safeVol = volume.coerceIn(0.1f, 1f)
        try {
            Thread {
                playChimeSync(tone, safeVol)
            }.apply {
                name = "StudyFlow-Chime-${tone.key}"
                isDaemon = true
                start()
            }
        } catch (_: Throwable) {
        }
    }

    private fun playChimeSync(tone: ChimeTone, volume: Float) {
        val sampleRate = AMBIENT_SAMPLE_RATE
        val durationSec = when (tone) {
            ChimeTone.WARM_GONG -> 1.9
            ChimeTone.ASCENDING_CHORD -> 1.4
            ChimeTone.SOFT_BELL -> 1.25
            ChimeTone.CRYSTAL_PING -> 1.0
            ChimeTone.WOOD_CHIME -> 0.75
        }
        val totalSamples = (sampleRate * durationSec).toInt()
        val pcm = ShortArray(totalSamples)

        for (i in 0 until totalSamples) {
            val t = i.toDouble() / sampleRate.toDouble()
            val attack = (t / 0.012).coerceIn(0.0, 1.0)
            val s = when (tone) {
                ChimeTone.SOFT_BELL -> {
                    val env = attack * exp(-3.0 * t)
                    (sin(2.0 * PI * 523.25 * t) * 0.65 +
                        sin(2.0 * PI * 783.99 * t) * 0.25 +
                        sin(2.0 * PI * 1046.5 * t) * 0.12) * env
                }
                ChimeTone.CRYSTAL_PING -> {
                    val env = attack * exp(-4.8 * t)
                    (sin(2.0 * PI * 1046.5 * t) * 0.55 +
                        sin(2.0 * PI * 1567.98 * t) * 0.30 +
                        sin(2.0 * PI * 2093.0 * t) * 0.15) * env
                }
                ChimeTone.WARM_GONG -> {
                    val env = attack * exp(-1.6 * t)
                    (sin(2.0 * PI * 196.0 * t) * 0.55 +
                        sin(2.0 * PI * 293.66 * t) * 0.28 +
                        sin(2.0 * PI * 392.0 * t) * 0.17) * env
                }
                ChimeTone.WOOD_CHIME -> {
                    val hit1 = (t / 0.008).coerceIn(0.0, 1.0) * exp(-12.0 * t) * sin(2.0 * PI * 440.0 * t)
                    val t2 = (t - 0.18).coerceAtLeast(0.0)
                    val hit2 = if (t >= 0.18) {
                        (t2 / 0.008).coerceIn(0.0, 1.0) * exp(-10.0 * t2) * sin(2.0 * PI * 587.33 * t2)
                    } else {
                        0.0
                    }
                    (hit1 * 0.72 + hit2 * 0.80)
                }
                ChimeTone.ASCENDING_CHORD -> {
                    val n1 = exp(-3.6 * t) * sin(2.0 * PI * 523.25 * t)
                    val t2 = (t - 0.16).coerceAtLeast(0.0)
                    val n2 = if (t >= 0.16) exp(-3.2 * t2) * sin(2.0 * PI * 659.25 * t2) else 0.0
                    val t3 = (t - 0.32).coerceAtLeast(0.0)
                    val n3 = if (t >= 0.32) exp(-2.5 * t3) * sin(2.0 * PI * 783.99 * t3) else 0.0
                    (n1 * 0.42 + n2 * 0.42 + n3 * 0.50) * attack
                }
            }
            val clamped = (s * volume * 0.72).coerceIn(-0.96, 0.96)
            pcm[i] = (clamped * Short.MAX_VALUE).toInt().toShort()
        }

        val track = try {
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
                .setBufferSizeInBytes(pcm.size * 2)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
        } catch (_: Throwable) {
            return
        }

        try {
            track.write(pcm, 0, pcm.size)
            track.play()
            Thread.sleep((durationSec * 1000L).toLong() + 80L)
        } catch (_: Throwable) {
        } finally {
            try {
                track.stop()
            } catch (_: Throwable) {
            }
            try {
                track.release()
            } catch (_: Throwable) {
            }
        }
    }

    @Volatile
    private var lastClickAtMs: Long = 0L

    private val uiClickLock = Any()
    private val uiClickPcm: ShortArray by lazy { buildUiClickPcm() }

    /** Plays a quiet, tactile ~18ms soft pop/click sound (honors caller mute state). */
    fun playUiClick() {
        val now = System.currentTimeMillis()
        if (now - lastClickAtMs < 35L) return
        lastClickAtMs = now
        try {
            Thread {
                playUiClickSync()
            }.apply {
                name = "StudyFlow-UiClick"
                isDaemon = true
                priority = Thread.NORM_PRIORITY
                start()
            }
        } catch (_: Throwable) {
        }
    }

    private fun buildUiClickPcm(): ShortArray {
        val sampleRate = AMBIENT_SAMPLE_RATE
        val durationSec = 0.018
        val totalSamples = (sampleRate * durationSec).toInt().coerceAtLeast(160)
        val pcm = ShortArray(totalSamples)
        var phase = 0.0
        for (i in 0 until totalSamples) {
            val t = i.toDouble() / sampleRate.toDouble()
            // Soft damped wood-like pop sweeping 820Hz -> 310Hz for pleasant, non-harsh UI feedback
            val freq = 310.0 + 510.0 * exp(-t * 170.0)
            phase += 2.0 * PI * freq / sampleRate.toDouble()
            val attack = (t / 0.0018).coerceIn(0.0, 1.0)
            val env = attack * exp(-t * 195.0)
            val s = sin(phase) * env * 0.14
            pcm[i] = (s.coerceIn(-0.45, 0.45) * Short.MAX_VALUE).toInt().toShort()
        }
        return pcm
    }

    private fun playUiClickSync() {
        val pcm = uiClickPcm
        synchronized(uiClickLock) {
            val track = try {
                AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(AMBIENT_SAMPLE_RATE)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(pcm.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
            } catch (_: Throwable) {
                return
            }
            try {
                track.write(pcm, 0, pcm.size)
                track.play()
                Thread.sleep(28L)
            } catch (_: Throwable) {
            } finally {
                try {
                    track.stop()
                } catch (_: Throwable) {
                }
                try {
                    track.release()
                } catch (_: Throwable) {
                }
            }
        }
    }

    @Volatile
    private var previewRunning: Boolean = false

    @Volatile
    private var previewToken: Long = 0L

    @Volatile
    private var activePreviewTrack: AudioTrack? = null

    private var previewThread: Thread? = null
    private val previewLock = Any()

    /**
     * Plays a free 3-second synthesized preview of an [AmbientSound] with smooth fade-in
     * and fade-out, automatically stopping afterwards. Completely isolated from any active
     * focus timer ambient loop.
     */
    fun previewAmbient3s(
        sound: AmbientSound,
        volume: Float = 0.65f,
        onFinished: (() -> Unit)? = null
    ) {
        if (sound == AmbientSound.OFF) {
            stopPreview()
            onFinished?.invoke()
            return
        }
        val safeVol = volume.coerceIn(0.15f, 1f)
        val myToken: Long
        synchronized(previewLock) {
            stopPreviewLocked()
            myToken = ++previewToken
            previewRunning = true
            try {
                val worker = Thread {
                    runAmbientPreview3s(sound, safeVol, myToken, onFinished)
                }.apply {
                    name = "StudyFlow-Preview-${sound.key}"
                    isDaemon = true
                    priority = Thread.NORM_PRIORITY
                }
                previewThread = worker
                worker.start()
            } catch (_: Throwable) {
                previewRunning = false
                previewThread = null
                onFinished?.invoke()
            }
        }
    }

    /**
     * Plays a free preview of a [ChimeTone] (capped to 3s with smooth fade-out if longer)
     * and cancels any previously active preview.
     */
    fun previewChime3s(
        tone: ChimeTone,
        volume: Float = 0.72f,
        onFinished: (() -> Unit)? = null
    ) {
        val safeVol = volume.coerceIn(0.15f, 1f)
        val myToken: Long
        synchronized(previewLock) {
            stopPreviewLocked()
            myToken = ++previewToken
            previewRunning = true
            try {
                val worker = Thread {
                    try {
                        playChimeSync(tone, safeVol)
                    } finally {
                        if (previewToken == myToken) {
                            previewRunning = false
                            onFinished?.invoke()
                        }
                    }
                }.apply {
                    name = "StudyFlow-ChimePreview-${tone.key}"
                    isDaemon = true
                    priority = Thread.NORM_PRIORITY
                }
                previewThread = worker
                worker.start()
            } catch (_: Throwable) {
                previewRunning = false
                previewThread = null
                onFinished?.invoke()
            }
        }
    }

    /** Immediately stops any active 3-second Shop audio preview without touching timer audio. */
    fun stopPreview() {
        synchronized(previewLock) {
            stopPreviewLocked()
        }
    }

    private fun stopPreviewLocked() {
        previewToken++
        previewRunning = false
        val trackToStop = activePreviewTrack
        activePreviewTrack = null
        if (trackToStop != null) {
            try {
                trackToStop.pause()
                trackToStop.flush()
                trackToStop.stop()
            } catch (_: Exception) {
            }
        }
        previewThread?.interrupt()
        previewThread = null
    }

    private fun runAmbientPreview3s(
        sound: AmbientSound,
        volume: Float,
        token: Long,
        onFinished: (() -> Unit)?
    ) {
        val sampleRate = AMBIENT_SAMPLE_RATE
        val durationSec = 3.0
        val totalSamples = (sampleRate * durationSec).toInt()
        val fadeInSamples = (sampleRate * 0.08).toInt().coerceAtLeast(1)
        val fadeOutSamples = (sampleRate * 0.65).toInt().coerceAtLeast(1)
        val fadeOutStart = (totalSamples - fadeOutSamples).coerceAtLeast(fadeInSamples)
        val chunkSize = 1024

        val minBuf = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(2048)

        val track = try {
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
        } catch (_: Throwable) {
            if (previewToken == token) {
                previewRunning = false
                onFinished?.invoke()
            }
            return
        }

        if (previewToken != token || !previewRunning) {
            try { track.release() } catch (_: Throwable) {}
            return
        }

        activePreviewTrack = track
        val buffer = ShortArray(chunkSize)
        val rng = Random()
        var brown = 0.0
        var lpState = 0.0
        var hpState = 0.0
        var dropAmp = 0.0
        var written = 0
        val baseGain = (volume * 0.50f).toDouble()

        try {
            track.play()
            while (written < totalSamples && previewRunning && previewToken == token && !Thread.currentThread().isInterrupted) {
                val count = minOf(chunkSize, totalSamples - written)
                for (i in 0 until count) {
                    val idx = written + i
                    val t = idx.toDouble() / sampleRate.toDouble()
                    val fadeIn = if (idx < fadeInSamples) idx.toDouble() / fadeInSamples.toDouble() else 1.0
                    val fadeOut = if (idx >= fadeOutStart) {
                        val rem = (totalSamples - idx).toDouble() / fadeOutSamples.toDouble()
                        rem.coerceIn(0.0, 1.0) * rem.coerceIn(0.0, 1.0)
                    } else 1.0
                    val gain = baseGain * fadeIn * fadeOut
                    val sample = when (sound) {
                        AmbientSound.RAIN -> {
                            val white = rng.nextDouble() * 2.0 - 1.0
                            brown = (brown + 0.04 * white) / 1.04
                            lpState += 0.22 * (white - lpState)
                            if (rng.nextInt(3200) == 0) {
                                dropAmp = 0.28 + rng.nextDouble() * 0.22
                            }
                            dropAmp *= 0.996
                            val drop = dropAmp * sin(2.0 * PI * (1100.0 + (idx % 317)) * t)
                            (brown * 1.9 + lpState * 0.42 + drop) * 0.72
                        }
                        AmbientSound.LOFI_HUM -> {
                            val lfo = 0.85 + 0.15 * sin(2.0 * PI * 0.14 * t)
                            val chord = (
                                sin(2.0 * PI * 110.0 * t) * 0.34 +
                                    sin(2.0 * PI * 164.81 * t) * 0.22 +
                                    sin(2.0 * PI * 220.0 * t) * 0.16 +
                                    sin(2.0 * PI * 261.63 * t) * 0.12
                                ) * lfo
                            val warmth = (rng.nextDouble() * 2.0 - 1.0) * 0.03
                            lpState += 0.08 * (warmth - lpState)
                            chord * 0.55 + lpState
                        }
                        AmbientSound.WHITE_NOISE -> {
                            val white = rng.nextDouble() * 2.0 - 1.0
                            lpState += 0.35 * (white - lpState)
                            lpState * 0.48
                        }
                        AmbientSound.FOREST_WIND -> {
                            val white = rng.nextDouble() * 2.0 - 1.0
                            val sweep = 0.03 + 0.11 * (0.5 + 0.5 * sin(2.0 * PI * 0.09 * t))
                            lpState += sweep * (white - lpState)
                            hpState += 0.008 * (lpState - hpState)
                            val gust = 0.45 + 0.55 * (0.5 + 0.5 * sin(2.0 * PI * 0.055 * t + 1.1))
                            (lpState - hpState) * 1.65 * gust
                        }
                        AmbientSound.CAFE_BROWN -> {
                            val white = rng.nextDouble() * 2.0 - 1.0
                            brown = (brown + 0.025 * white) / 1.025
                            val murmur = sin(2.0 * PI * 0.23 * t) * 0.12 + 0.88
                            brown * 2.8 * murmur
                        }
                        AmbientSound.OFF -> 0.0
                    }
                    val clamped = (sample * gain).coerceIn(-0.95, 0.95)
                    buffer[i] = (clamped * Short.MAX_VALUE).toInt().toShort()
                }
                track.write(buffer, 0, count)
                written += count
            }
        } catch (_: Throwable) {
        } finally {
            if (activePreviewTrack === track) {
                activePreviewTrack = null
            }
            try {
                track.stop()
            } catch (_: Throwable) {
            }
            try {
                track.release()
            } catch (_: Throwable) {
            }
            if (previewToken == token) {
                previewRunning = false
                onFinished?.invoke()
            }
        }
    }

    fun release() {
        stopPreview()
        stopAmbient()
    }

    companion object {
        private const val AMBIENT_SAMPLE_RATE = 22_050
    }
}
