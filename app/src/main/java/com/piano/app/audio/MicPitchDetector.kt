package com.piano.app.audio

import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import com.piano.app.data.NoteUtils
import com.piano.app.data.PitchReading
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.abs
import kotlin.math.log10
import kotlin.math.sqrt

/**
 * Real-time monophonic pitch detector using the YIN algorithm over AudioRecord PCM input.
 * Optimized for acoustic piano / keyboard tones between C2 (~65 Hz) and C6 (~1050 Hz).
 */
class MicPitchDetector {
    private val sampleRate = 44100
    private val frameSize = 2048
    private val minFrequency = 65f
    private val maxFrequency = 1050f
    private val yinThreshold = 0.16f
    private val minRmsThreshold = 0.012f

    private val isRunning = AtomicBoolean(false)
    private var captureThread: Thread? = null

    private val _isListening = MutableStateFlow(false)
    val isListening: StateFlow<Boolean> = _isListening.asStateFlow()

    private val _currentPitch = MutableStateFlow<PitchReading?>(null)
    val currentPitch: StateFlow<PitchReading?> = _currentPitch.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _detectedNoteEvents = MutableSharedFlow<Int>(extraBufferCapacity = 32)
    val detectedNoteEvents: SharedFlow<Int> = _detectedNoteEvents.asSharedFlow()

    @SuppressLint("MissingPermission")
    fun start() {
        if (!isRunning.compareAndSet(false, true)) return
        _errorMessage.value = null

        captureThread = Thread({
            val minBuf = AudioRecord.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            )
            if (minBuf <= 0) {
                _errorMessage.value = "Microfone indisponível neste dispositivo."
                isRunning.set(false)
                _isListening.value = false
                return@Thread
            }

            val recorder = runCatching {
                AudioRecord(
                    MediaRecorder.AudioSource.VOICE_RECOGNITION,
                    sampleRate,
                    AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,
                    maxOf(minBuf, frameSize * 4)
                )
            }.getOrNull()

            if (recorder == null || recorder.state != AudioRecord.STATE_INITIALIZED) {
                recorder?.release()
                _errorMessage.value = "Não foi possível abrir o microfone. Verifique a permissão."
                isRunning.set(false)
                _isListening.value = false
                return@Thread
            }

            val shortBuffer = ShortArray(frameSize)
            val floatBuffer = FloatArray(frameSize)
            val yinBuffer = FloatArray(frameSize / 2)

            var lastStableMidi = -1
            var lastEmitTimeMs = 0L
            var consecutiveSame = 0
            var silentFrames = 0
            var prevRms = 0f

            try {
                recorder.startRecording()
                _isListening.value = true

                while (isRunning.get()) {
                    val read = recorder.read(shortBuffer, 0, frameSize)
                    if (read < frameSize / 2) continue

                    var sumSq = 0.0
                    for (i in 0 until read) {
                        val s = shortBuffer[i] / 32768f
                        floatBuffer[i] = s
                        sumSq += s * s
                    }
                    val rms = sqrt(sumSq / read).toFloat()
                    val rmsDb = (20.0 * log10(rms.coerceAtLeast(1e-5f).toDouble())).toFloat()

                    if (rms < minRmsThreshold) {
                        silentFrames++
                        prevRms = rms
                        if (silentFrames >= 4) {
                            _currentPitch.value = null
                            consecutiveSame = 0
                            lastStableMidi = -1
                        }
                        continue
                    }
                    silentFrames = 0

                    val result = detectPitchYin(floatBuffer, read, yinBuffer)
                    if (result == null) {
                        _currentPitch.value = null
                        consecutiveSame = 0
                        prevRms = rms
                        continue
                    }

                    val (freqHz, confidence) = result
                    if (freqHz !in minFrequency..maxFrequency) {
                        prevRms = rms
                        continue
                    }

                    val (midi, cents) = NoteUtils.frequencyToMidiAndCents(freqHz)
                    _currentPitch.value = PitchReading(
                        frequencyHz = freqHz,
                        midi = midi,
                        centsOffset = cents,
                        confidence = confidence,
                        rmsDb = rmsDb
                    )

                    val sharpAttack = prevRms > 0f && rms > prevRms * 1.45f && rms > minRmsThreshold * 2f
                    prevRms = rms

                    // Require 2 consecutive close frames to suppress transient clicks/harmonics
                    if (midi == lastStableMidi) {
                        consecutiveSame++
                    } else {
                        lastStableMidi = midi
                        consecutiveSame = 1
                    }

                    val now = System.currentTimeMillis()
                    if (consecutiveSame == 2 && (now - lastEmitTimeMs) > 150L) {
                        lastEmitTimeMs = now
                        _detectedNoteEvents.tryEmit(midi)
                    } else if (sharpAttack && consecutiveSame > 2 && (now - lastEmitTimeMs) > 220L) {
                        // Allow repeated strikes of the same key (e.g., Dó - Dó)
                        lastEmitTimeMs = now
                        _detectedNoteEvents.tryEmit(midi)
                    }
                }
            } catch (_: Throwable) {
                _errorMessage.value = "Erro ao capturar áudio do microfone."
            } finally {
                runCatching {
                    recorder.stop()
                    recorder.release()
                }
                _isListening.value = false
                _currentPitch.value = null
                isRunning.set(false)
            }
        }, "PianoMicPitchThread").apply {
            isDaemon = true
            start()
        }
    }

    fun stop() {
        isRunning.set(false)
        captureThread?.join(300)
        captureThread = null
        _isListening.value = false
        _currentPitch.value = null
    }

    private fun detectPitchYin(
        buffer: FloatArray,
        length: Int,
        yinBuffer: FloatArray
    ): Pair<Float, Float>? {
        val halfLen = minOf(length / 2, yinBuffer.size)
        val minTau = (sampleRate / maxFrequency).toInt().coerceAtLeast(2)
        val maxTau = (sampleRate / minFrequency).toInt().coerceAtMost(halfLen - 2)
        if (minTau >= maxTau) return null

        // Step 1: Squared difference function
        yinBuffer[0] = 1f
        var runningSum = 0f
        for (tau in 1..maxTau) {
            var diffSum = 0f
            var i = 0
            while (i < halfLen) {
                val delta = buffer[i] - buffer[i + tau]
                diffSum += delta * delta
                i++
            }
            runningSum += diffSum
            // Step 2: Cumulative mean normalized difference
            yinBuffer[tau] = if (runningSum > 0f) diffSum * tau / runningSum else 1f
        }

        // Step 3: Absolute threshold
        var tauEstimate = -1
        var tau = minTau
        while (tau <= maxTau) {
            if (yinBuffer[tau] < yinThreshold) {
                while (tau + 1 <= maxTau && yinBuffer[tau + 1] < yinBuffer[tau]) {
                    tau++
                }
                tauEstimate = tau
                break
            }
            tau++
        }

        if (tauEstimate == -1) return null

        // Step 4: Parabolic interpolation for sub-sample accuracy
        val betterTau = if (tauEstimate in 1 until maxTau) {
            val s0 = yinBuffer[tauEstimate - 1]
            val s1 = yinBuffer[tauEstimate]
            val s2 = yinBuffer[tauEstimate + 1]
            val denom = 2f * (2f * s1 - s2 - s0)
            if (abs(denom) > 1e-6f) {
                tauEstimate + (s2 - s0) / denom
            } else {
                tauEstimate.toFloat()
            }
        } else {
            tauEstimate.toFloat()
        }

        val freqHz = sampleRate / betterTau
        val confidence = (1f - yinBuffer[tauEstimate]).coerceIn(0f, 1f)
        return freqHz to confidence
    }
}
