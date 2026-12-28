package com.example.audio

import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import com.example.data.model.AhenkProfile
import com.example.data.model.MusicMath
import com.example.data.model.TurkishTheoryData
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.abs
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sqrt

data class PitchEstimate(
    val frequencyHz: Double,
    val confidence: Float, // 0f..1f (higher is cleaner periodic pitch)
    val rmsDb: Float
)

data class TunerReading(
    val frequencyHz: Double,
    val noteLabelTr: String,
    val subtitle: String,
    val targetHz: Double,
    val centsDeviation: Double,
    val commaDeviation: Double,
    val isInTune: Boolean,
    val confidence: Float,
    val rmsDb: Float,
    val isTurkishMode: Boolean
)

/**
 * On-device monophonic YIN pitch detector (de Cheveigné & Kawahara, 2002).
 * Pure Kotlin with zero Android dependencies for accurate JVM unit testing.
 */
class YinPitchDetector(
    private val sampleRate: Int = 44100,
    private val minHz: Double = 60.0,
    private val maxHz: Double = 1050.0,
    private val threshold: Double = 0.14,
    private val minRmsAmplitude: Double = 0.008
) {
    fun detect(samples: FloatArray): PitchEstimate? {
        val n = samples.size
        if (n < 512) return null

        // 1. RMS energy gate to ignore silence / room floor noise
        var sumSq = 0.0
        for (s in samples) {
            sumSq += s * s
        }
        val rms = sqrt(sumSq / n)
        if (rms < minRmsAmplitude) return null
        val rmsDb = (20.0 * log10(rms.coerceAtLeast(1e-6))).toFloat()

        val maxLag = (sampleRate / minHz).toInt().coerceAtMost(n / 2 - 2)
        val minLag = (sampleRate / maxHz).toInt().coerceAtLeast(2)
        if (maxLag <= minLag) return null

        val halfWindow = n / 2
        val diff = DoubleArray(maxLag + 1)

        // 2. Squared difference function d(tau)
        for (tau in 1..maxLag) {
            var acc = 0.0
            for (i in 0 until halfWindow) {
                val delta = (samples[i] - samples[i + tau]).toDouble()
                acc += delta * delta
            }
            diff[tau] = acc
        }

        // 3. Cumulative mean normalized difference function d'(tau)
        val cmndf = DoubleArray(maxLag + 1)
        cmndf[0] = 1.0
        var runningSum = 0.0
        for (tau in 1..maxLag) {
            runningSum += diff[tau]
            cmndf[tau] = if (runningSum > 1e-12) diff[tau] * tau / runningSum else 1.0
        }

        // 4. Absolute threshold search — pick the first dip below threshold
        var tauEstimate = -1
        for (tau in minLag..maxLag) {
            if (cmndf[tau] < threshold) {
                var t = tau
                while (t + 1 <= maxLag && cmndf[t + 1] < cmndf[t]) {
                    t++
                }
                tauEstimate = t
                break
            }
        }

        // Fallback: global minimum if slightly noisier (only if reasonably periodic)
        if (tauEstimate == -1) {
            var bestTau = minLag
            var bestVal = cmndf[minLag]
            for (tau in (minLag + 1)..maxLag) {
                if (cmndf[tau] < bestVal) {
                    bestVal = cmndf[tau]
                    bestTau = tau
                }
            }
            if (bestVal > 0.35) return null
            tauEstimate = bestTau
        }

        val dipValue = cmndf[tauEstimate].coerceIn(0.0, 1.0)
        val confidence = (1.0 - dipValue).toFloat().coerceIn(0f, 1f)

        // 5. Parabolic interpolation around tauEstimate for sub-sample precision
        val betterTau: Double = if (tauEstimate > 1 && tauEstimate < maxLag) {
            val s0 = cmndf[tauEstimate - 1]
            val s1 = cmndf[tauEstimate]
            val s2 = cmndf[tauEstimate + 1]
            val denom = 2.0 * (2.0 * s1 - s2 - s0)
            if (abs(denom) > 1e-9) {
                (tauEstimate + (s2 - s0) / denom).coerceIn(minLag.toDouble(), maxLag.toDouble())
            } else {
                tauEstimate.toDouble()
            }
        } else {
            tauEstimate.toDouble()
        }

        val freqHz = sampleRate.toDouble() / betterTau
        if (freqHz < minHz || freqHz > maxHz) return null

        return PitchEstimate(
            frequencyHz = freqHz,
            confidence = confidence,
            rmsDb = rmsDb
        )
    }
}

object TunerEvaluator {
    const val CENTS_PER_COMMA = 1200.0 / 53.0 // ~22.6415 cents

    fun evaluate(
        estimate: PitchEstimate,
        isTurkishMode: Boolean,
        referenceA4Hz: Double,
        ahenk: AhenkProfile,
        turkishTheory: TurkishTheoryData?,
        toleranceCents: Double
    ): TunerReading {
        return if (isTurkishMode && turkishTheory != null) {
            // Find nearest integer comma index relative to written A4 (Dügâh = comma 9)
            val rawCommasFromA4 =
                53.0 * kotlin.math.ln(estimate.frequencyHz / referenceA4Hz) / kotlin.math.ln(2.0)
            val writtenComma = (rawCommasFromA4 - ahenk.commaOffsetFromWritten + 9.0).roundToInt()
            val perde = turkishTheory.findPerde(writtenComma)
            val targetHz = MusicMath.turkishCommaToHz(
                commaFromRastG4 = writtenComma,
                referenceA4Hz = referenceA4Hz,
                ahenkCommaOffset = ahenk.commaOffsetFromWritten
            )
            val cents = MusicMath.centsBetween(estimate.frequencyHz, targetHz)
            val commas = cents / CENTS_PER_COMMA
            TunerReading(
                frequencyHz = estimate.frequencyHz,
                noteLabelTr = perde.nameTr,
                subtitle = "Koma $writtenComma · ${ahenk.nameTr}",
                targetHz = targetHz,
                centsDeviation = cents,
                commaDeviation = commas,
                isInTune = abs(cents) <= toleranceCents,
                confidence = estimate.confidence,
                rmsDb = estimate.rmsDb,
                isTurkishMode = true
            )
        } else {
            val continuousMidi = MusicMath.hzToContinuousMidi(estimate.frequencyHz, referenceA4Hz)
            val nearestMidi = continuousMidi.roundToInt()
            val display = MusicMath.westernNoteToDisplay(nearestMidi, referenceA4Hz)
            val targetHz = MusicMath.midiToHz(nearestMidi, referenceA4Hz)
            val cents = MusicMath.centsBetween(estimate.frequencyHz, targetHz)
            val commas = cents / CENTS_PER_COMMA
            TunerReading(
                frequencyHz = estimate.frequencyHz,
                noteLabelTr = display.labelTr,
                subtitle = display.subtitle,
                targetHz = targetHz,
                centsDeviation = cents,
                commaDeviation = commas,
                isInTune = abs(cents) <= toleranceCents,
                confidence = estimate.confidence,
                rmsDb = estimate.rmsDb,
                isTurkishMode = false
            )
        }
    }
}

/**
 * Lifecycle-safe microphone capture helper using AudioRecord + YinPitchDetector.
 * Only starts when user explicitly enables microphone capture after granting RECORD_AUDIO.
 */
class MicPitchMonitor(
    private val sampleRate: Int = 44100,
    private val windowSize: Int = 2048
) {
    private val running = AtomicBoolean(false)
    private var captureThread: Thread? = null
    private val detector = YinPitchDetector(sampleRate = sampleRate)

    private val _isListening = MutableStateFlow(false)
    val isListening: StateFlow<Boolean> = _isListening.asStateFlow()

    private val _latestEstimate = MutableStateFlow<PitchEstimate?>(null)
    val latestEstimate: StateFlow<PitchEstimate?> = _latestEstimate.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    @SuppressLint("MissingPermission")
    fun start(): Boolean {
        if (running.get()) return true

        val minBuf = AudioRecord.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        )
        if (minBuf <= 0) {
            _errorMessage.value = "Cihaz mikrofon tamponu başlatılamadı."
            return false
        }

        val bufferSizeBytes = maxOf(minBuf * 2, windowSize * 2 * 2)
        val record = try {
            AudioRecord(
                MediaRecorder.AudioSource.MIC,
                sampleRate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                bufferSizeBytes
            )
        } catch (e: SecurityException) {
            _errorMessage.value = "Mikrofon izni verilmedi."
            return false
        } catch (e: Exception) {
            _errorMessage.value = "Mikrofon açılamadı: ${e.message ?: "bilinmeyen hata"}"
            return false
        }

        if (record.state != AudioRecord.STATE_INITIALIZED) {
            runCatching { record.release() }
            _errorMessage.value = "Mikrofon donanımı kullanılamıyor."
            return false
        }

        running.set(true)
        _isListening.value = true
        _errorMessage.value = null

        captureThread = Thread({
            val shortBuf = ShortArray(windowSize)
            val floatBuf = FloatArray(windowSize)
            var smoothedHz: Double? = null
            var silentFrames = 0

            try {
                record.startRecording()
                while (running.get()) {
                    val read = record.read(shortBuf, 0, shortBuf.size)
                    if (read <= 0) continue

                    val inv = 1.0f / 32768.0f
                    for (i in 0 until read) {
                        floatBuf[i] = shortBuf[i] * inv
                    }
                    if (read < floatBuf.size) {
                        for (i in read until floatBuf.size) floatBuf[i] = 0f
                    }

                    val raw = detector.detect(floatBuf)
                    if (raw != null && raw.confidence >= 0.52f) {
                        silentFrames = 0
                        val prev = smoothedHz
                        val nextHz = if (prev != null && abs(raw.frequencyHz - prev) / prev < 0.08) {
                            prev * 0.65 + raw.frequencyHz * 0.35
                        } else {
                            raw.frequencyHz
                        }
                        smoothedHz = nextHz
                        _latestEstimate.value = raw.copy(frequencyHz = nextHz)
                    } else {
                        silentFrames++
                        if (silentFrames > 8) {
                            smoothedHz = null
                            _latestEstimate.value = null
                        }
                    }
                }
            } catch (_: Exception) {
                if (running.get()) {
                    _errorMessage.value = "Mikrofon akışı kesildi."
                }
            } finally {
                runCatching {
                    record.stop()
                    record.release()
                }
                _isListening.value = false
                running.set(false)
            }
        }, "PerdeNotaYinMic").apply {
            isDaemon = true
            start()
        }

        return true
    }

    fun stop() {
        running.set(false)
        captureThread?.interrupt()
        runCatching { captureThread?.join(250) }
        captureThread = null
        _isListening.value = false
        _latestEstimate.value = null
    }
}
