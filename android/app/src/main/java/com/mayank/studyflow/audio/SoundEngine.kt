package com.mayank.studyflow.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.mayank.studyflow.data.AmbientSound
import com.mayank.studyflow.data.ChimeSound
import kotlin.concurrent.thread
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Zero-dependency procedural PCM synthesizer for all 6 ambient soundscapes
 * and 5 session-end chimes — works 100% offline with crisp, loop-seamless audio.
 */
object SoundEngine {
    private const val SAMPLE_RATE = 22_050

    @Volatile
    private var ambientTrack: AudioTrack? = null

    @Volatile
    private var ambientThread: Thread? = null

    @Volatile
    private var ambientRunning = false

    @Volatile
    private var currentAmbient: AmbientSound = AmbientSound.OFF

    @Volatile
    private var ambientVolume: Float = 0.7f

    fun setAmbientVolume(volume: Float) {
        ambientVolume = volume.coerceIn(0f, 1f)
    }

    fun startAmbient(sound: AmbientSound, volume: Float = ambientVolume) {
        ambientVolume = volume.coerceIn(0f, 1f)
        if (sound == AmbientSound.OFF || ambientVolume <= 0.01f) {
            stopAmbient()
            return
        }
        if (ambientRunning && currentAmbient == sound) return
        stopAmbient()
        currentAmbient = sound
        ambientRunning = true

        ambientThread = thread(start = true, isDaemon = true, name = "sf-ambient-${sound.id}") {
            val bufferSamples = 2048
            val minBufBytes = AudioTrack.getMinBufferSize(
                SAMPLE_RATE,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(bufferSamples * 2)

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
                            .setSampleRate(SAMPLE_RATE)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(minBufBytes)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
            } catch (_: Throwable) {
                ambientRunning = false
                return@thread
            }

            ambientTrack = track
            val pcm = ShortArray(bufferSamples)
            var last = 0f
            var last2 = 0f
            var phase = 0f
            var crackleTimer = 0
            val rng = Random(System.nanoTime())

            try {
                track.play()
                while (ambientRunning) {
                    for (i in pcm.indices) {
                        val white = rng.nextFloat() * 2f - 1f
                        val sample = when (sound) {
                            AmbientSound.WHITE_NOISE -> {
                                last = last * 0.65f + white * 0.35f
                                last * 0.24f
                            }
                            AmbientSound.RAIN -> {
                                last = last * 0.80f + white * 0.20f
                                last2 = last2 * 0.94f + last * 0.06f
                                val lfo = 0.82f + 0.18f * sin(phase)
                                phase += 0.00018f
                                (last * 0.16f + last2 * 0.22f) * lfo
                            }
                            AmbientSound.FOREST -> {
                                last = last * 0.92f + white * 0.08f
                                val breeze = 0.55f + 0.45f * sin(phase * 0.6f)
                                phase += 0.00022f
                                var bird = 0f
                                if (rng.nextFloat() < 0.000045f) crackleTimer = 2600
                                if (crackleTimer > 0) {
                                    val t = (2600 - crackleTimer) / 2600f
                                    bird = sin(2.0 * PI * (2100.0 + sin(t * 14.0) * 320.0) * t).toFloat() *
                                        sin(t * PI).toFloat() * 0.08f
                                    crackleTimer--
                                }
                                last * 0.20f * breeze + bird
                            }
                            AmbientSound.FIREPLACE -> {
                                last = last * 0.96f + white * 0.04f
                                var pop = 0f
                                if (rng.nextFloat() < 0.0003f) {
                                    pop = (rng.nextFloat() * 2f - 1f) * 0.45f
                                }
                                last * 0.30f + pop * 0.28f
                            }
                            AmbientSound.CAFE -> {
                                last = last * 0.88f + white * 0.12f
                                val murmur = 0.72f + 0.28f * sin(phase) * sin(phase * 0.37f)
                                phase += 0.00055f
                                last * 0.22f * murmur
                            }
                            AmbientSound.OFF -> 0f
                        }
                        val scaled = sample * ambientVolume
                        val clamped = (scaled.coerceIn(-0.95f, 0.95f) * Short.MAX_VALUE).toInt()
                        pcm[i] = clamped.toShort()
                    }
                    track.write(pcm, 0, pcm.size)
                }
            } catch (_: Throwable) {
                // Stop quietly on audio focus/device teardown
            } finally {
                try { track.stop() } catch (_: Exception) {}
                try { track.release() } catch (_: Exception) {}
                if (ambientTrack === track) ambientTrack = null
            }
        }
    }

    fun stopAmbient() {
        ambientRunning = false
        currentAmbient = AmbientSound.OFF
        val t = ambientThread
        ambientThread = null
        try { t?.interrupt() } catch (_: Exception) {}
        val tr = ambientTrack
        ambientTrack = null
        try {
            tr?.pause()
            tr?.flush()
            tr?.release()
        } catch (_: Exception) {}
    }

    fun playChime(chime: ChimeSound) {
        thread(start = true, isDaemon = true, name = "sf-chime-${chime.id}") {
            val samples = when (chime) {
                ChimeSound.CLASSIC_BELL -> synthToneSequence(
                    listOf(Tone(784.0, 0.0, 0.9, 0.45), Tone(1568.0, 0.0, 0.65, 0.18), Tone(1046.5, 0.32, 1.0, 0.38))
                )
                ChimeSound.CRYSTAL_ZEN -> synthToneSequence(
                    listOf(Tone(528.0, 0.0, 1.6, 0.42), Tone(1056.0, 0.0, 1.2, 0.18), Tone(792.0, 0.25, 1.4, 0.25))
                )
                ChimeSound.DIGITAL_BEEP -> synthToneSequence(
                    listOf(Tone(1040.0, 0.0, 0.14, 0.32), Tone(1040.0, 0.20, 0.14, 0.32), Tone(1320.0, 0.40, 0.28, 0.35))
                )
                ChimeSound.VICTORY_FANFARE -> synthToneSequence(
                    listOf(
                        Tone(523.25, 0.0, 0.22, 0.34),
                        Tone(659.25, 0.14, 0.22, 0.34),
                        Tone(783.99, 0.28, 0.26, 0.36),
                        Tone(1046.5, 0.44, 0.78, 0.44)
                    )
                )
                ChimeSound.SOFT_MARIMBA -> synthToneSequence(
                    listOf(
                        Tone(440.0, 0.0, 0.30, 0.42),
                        Tone(554.37, 0.16, 0.30, 0.40),
                        Tone(659.25, 0.32, 0.55, 0.44)
                    )
                )
            }
            playOneShot(samples)
        }
    }

    fun playBuddyCheer() {
        thread(start = true, isDaemon = true, name = "sf-buddy-cheer") {
            val samples = synthToneSequence(
                listOf(Tone(698.46, 0.0, 0.14, 0.24), Tone(932.33, 0.10, 0.24, 0.26))
            )
            playOneShot(samples)
        }
    }

    private data class Tone(val freq: Double, val startSec: Double, val durSec: Double, val amp: Double)

    private fun synthToneSequence(tones: List<Tone>): ShortArray {
        val totalSec = tones.maxOfOrNull { it.startSec + it.durSec } ?: 0.5
        val len = (totalSec * SAMPLE_RATE).toInt().coerceAtLeast(1)
        val mix = DoubleArray(len)
        for (tone in tones) {
            val start = (tone.startSec * SAMPLE_RATE).toInt()
            val count = (tone.durSec * SAMPLE_RATE).toInt()
            for (i in 0 until count) {
                val idx = start + i
                if (idx >= len) break
                val t = i.toDouble() / SAMPLE_RATE
                val attack = (t / 0.012).coerceAtMost(1.0)
                val decay = exp(-3.4 * (t / tone.durSec))
                val wave = sin(2.0 * PI * tone.freq * t) + 0.22 * sin(4.0 * PI * tone.freq * t)
                mix[idx] += wave * attack * decay * tone.amp
            }
        }
        return ShortArray(len) { i ->
            (mix[i].coerceIn(-0.95, 0.95) * Short.MAX_VALUE).toInt().toShort()
        }
    }

    private fun playOneShot(pcm: ShortArray) {
        try {
            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_NOTIFICATION_EVENT)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(SAMPLE_RATE)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(pcm.size * 2)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
            track.write(pcm, 0, pcm.size)
            track.play()
            Thread.sleep(((pcm.size.toDouble() / SAMPLE_RATE) * 1000.0).toLong() + 120L)
            track.stop()
            track.release()
        } catch (_: Throwable) {
            // Safe no-op if audio device is unavailable
        }
    }
}
