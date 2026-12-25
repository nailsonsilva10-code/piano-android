package com.piano.app.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.piano.app.data.InstrumentVoice
import com.piano.app.data.NoteUtils
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.tanh

/**
 * Lightweight polyphonic real-time synthesizer using AudioTrack.
 * Produces warm piano, electric piano, and organ timbres with zero external soundfont files.
 */
class PianoSynthesizer {
    private val sampleRate = 44100
    private val bufferFrames = 512
    private val isRunning = AtomicBoolean(false)
    private val voices = CopyOnWriteArrayList<ActiveVoice>()
    private var audioThread: Thread? = null

    @Volatile
    var currentVoice: InstrumentVoice = InstrumentVoice.ACOUSTIC_PIANO

    private class ActiveVoice(
        val midi: Int,
        val frequency: Double,
        val voiceType: InstrumentVoice,
        val velocity: Float,
        var phase: Double = 0.0,
        var ageSeconds: Double = 0.0,
        @Volatile var releasing: Boolean = false,
        var releaseElapsed: Double = 0.0,
        val isClick: Boolean = false,
        val maxDuration: Double = 3.2
    ) {
        fun sample(dt: Double): Double {
            ageSeconds += dt
            if (isClick) {
                val env = exp(-ageSeconds * 55.0)
                val s = sin(phase) * env * velocity * 0.45
                phase += 2.0 * PI * frequency * dt
                return s
            }

            if (releasing) {
                releaseElapsed += dt
            }

            val attack = (ageSeconds / 0.008).coerceIn(0.0, 1.0)
            val pitchDecayBoost = (frequency / 261.63).coerceIn(0.65, 2.6)

            val raw = when (voiceType) {
                InstrumentVoice.ACOUSTIC_PIANO -> {
                    val decay = exp(-ageSeconds * 1.45 * pitchDecayBoost)
                    val releaseEnv = if (releasing) exp(-releaseElapsed * 14.0) else 1.0
                    val f1 = sin(phase)
                    val f2 = sin(phase * 2.0) * 0.42 * exp(-ageSeconds * 2.2)
                    val f3 = sin(phase * 3.0) * 0.22 * exp(-ageSeconds * 3.5)
                    val f4 = sin(phase * 4.0) * 0.10 * exp(-ageSeconds * 5.0)
                    val hammer = sin(phase * 6.0) * 0.08 * exp(-ageSeconds * 24.0)
                    (f1 + f2 + f3 + f4 + hammer) * 0.56 * attack * decay * releaseEnv
                }

                InstrumentVoice.ELECTRIC_PIANO -> {
                    val decay = exp(-ageSeconds * 1.15 * (0.8 + 0.25 * pitchDecayBoost))
                    val releaseEnv = if (releasing) exp(-releaseElapsed * 10.0) else 1.0
                    val tremolo = 0.88 + 0.12 * sin(2.0 * PI * 4.5 * ageSeconds)
                    val bell = sin(phase * 7.0) * 0.14 * exp(-ageSeconds * 11.0)
                    val mod = sin(phase * 2.0) * 0.35 * exp(-ageSeconds * 3.0)
                    (sin(phase + mod) * 0.72 + bell) * 0.62 * attack * decay * releaseEnv * tremolo
                }

                InstrumentVoice.SOFT_ORGAN -> {
                    val decay = if (ageSeconds < 2.5) 0.92 else exp(-(ageSeconds - 2.5) * 1.6)
                    val releaseEnv = if (releasing) exp(-releaseElapsed * 12.0) else 1.0
                    val drawbar = sin(phase) * 0.62 +
                        sin(phase * 2.0) * 0.26 +
                        sin(phase * 3.0) * 0.16 +
                        sin(phase * 4.0) * 0.08
                    drawbar * 0.52 * attack * decay * releaseEnv
                }
            }

            phase += 2.0 * PI * frequency * dt
            if (phase > 2.0 * PI * 1024.0) {
                phase -= 2.0 * PI * 1024.0
            }
            return raw * velocity
        }

        fun isFinished(): Boolean {
            if (isClick) return ageSeconds > 0.09
            if (releasing && releaseElapsed > 0.45) return true
            return ageSeconds > maxDuration
        }
    }

    fun start() {
        if (!isRunning.compareAndSet(false, true)) return

        audioThread = Thread({
            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(bufferFrames * 2)

            val track = runCatching {
                AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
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
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .setBufferSizeInBytes(minBuf)
                    .build()
            }.getOrNull()

            if (track == null) {
                isRunning.set(false)
                return@Thread
            }

            val pcm = ShortArray(bufferFrames)
            val dt = 1.0 / sampleRate

            try {
                track.play()
                while (isRunning.get()) {
                    var hasAudio = voices.isNotEmpty()
                    if (hasAudio) {
                        for (i in pcm.indices) {
                            var mix = 0.0
                            for (v in voices) {
                                mix += v.sample(dt)
                            }
                            val softClipped = tanh(mix * 0.95)
                            pcm[i] = (softClipped * Short.MAX_VALUE * 0.85)
                                .toInt()
                                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                                .toShort()
                        }
                        voices.removeIf { it.isFinished() }
                    } else {
                        pcm.fill(0)
                    }

                    track.write(pcm, 0, pcm.size)
                }
            } catch (_: Throwable) {
                // Swallow teardown interruptions cleanly
            } finally {
                runCatching {
                    track.stop()
                    track.release()
                }
            }
        }, "PianoSynthThread").apply {
            priority = Thread.MAX_PRIORITY
            isDaemon = true
            start()
        }
    }

    fun noteOn(midi: Int, velocity: Float = 0.82f) {
        if (!isRunning.get()) start()
        // Retrigger cleanly if the same key is already sounding
        voices.forEach { if (!it.isClick && it.midi == midi) it.releasing = true }
        // Limit max polyphony so older notes decay gracefully on low-end devices
        while (voices.size > 16) {
            voices.firstOrNull()?.let { voices.remove(it) } ?: break
        }
        voices.add(
            ActiveVoice(
                midi = midi,
                frequency = NoteUtils.midiToFrequency(midi),
                voiceType = currentVoice,
                velocity = velocity.coerceIn(0.15f, 1.0f)
            )
        )
    }

    fun noteOff(midi: Int) {
        voices.forEach {
            if (!it.isClick && it.midi == midi) {
                it.releasing = true
            }
        }
    }

    fun playMetronomeClick(accent: Boolean) {
        if (!isRunning.get()) start()
        voices.add(
            ActiveVoice(
                midi = -1,
                frequency = if (accent) 1320.0 else 880.0,
                voiceType = InstrumentVoice.ACOUSTIC_PIANO,
                velocity = if (accent) 0.72f else 0.44f,
                isClick = true,
                maxDuration = 0.08
            )
        )
    }

    fun releaseAll() {
        voices.forEach { it.releasing = true }
    }

    fun stop() {
        isRunning.set(false)
        voices.clear()
        audioThread?.join(250)
        audioThread = null
    }
}
