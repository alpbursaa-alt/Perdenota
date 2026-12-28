package com.example.audio

import android.content.res.AssetManager
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Process
import com.example.data.model.InstrumentManifest
import com.example.data.model.InstrumentStatus
import com.example.data.model.SampleEntry
import java.io.File
import java.io.FileInputStream
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.tanh

sealed class PlayResult {
    data class Playing(val voiceKey: String, val usedSampleFile: String, val targetHz: Double, val rootHz: Double) : PlayResult()
    data class MissingSamples(val instrumentId: String, val instrumentNameTr: String) : PlayResult()
    data class UnsupportedFormat(val file: String, val reason: String) : PlayResult()
}

private class LoadedSample(
    val entry: SampleEntry,
    val decoded: DecodedSample
) {
    val hasValidLoop: Boolean
        get() {
            val start = entry.loopStartFrame ?: return false
            val end = entry.loopEndFrame ?: return false
            return start >= 0 && end > start + 64 && end <= decoded.frameCount
        }
}

private class ActiveVoice {
    @Volatile var active: Boolean = false
    var voiceKey: String = ""
    var sample: LoadedSample? = null
    var position: Double = 0.0
    var rate: Double = 1.0
    var gain: Float = 1.0f

    // Smooth ADSR-lite envelope
    var envLevel: Float = 0f
    var envStage: Int = STAGE_IDLE // 0 idle, 1 attack, 2 sustain, 3 release
    var attackStep: Float = 0.005f
    var releaseStep: Float = 0.0005f
    var startOrder: Long = 0L

    // Crossfade helper when looping
    var crossfadeFrames: Int = 0
    var loopStart: Int = 0
    var loopEnd: Int = 0
    var isLooping: Boolean = false

    companion object {
        const val STAGE_IDLE = 0
        const val STAGE_ATTACK = 1
        const val STAGE_SUSTAIN = 2
        const val STAGE_RELEASE = 3
    }
}

/**
 * Real-sample polyphonic low-latency audio engine.
 * - ZERO synthetic tones / oscillator beeps.
 * - 4-point Catmull-Rom cubic interpolation for accurate 53-comma pitch resampling.
 * - Equal-power crossfade sustain looping for sustained instruments (Ney, Violin, Cello).
 * - Click-free Attack/Release envelope + soft-clip limiter.
 * - 16-voice polyphony with oldest-releasing voice stealing.
 */
class SampleAudioEngine(
    private val assets: AssetManager,
    private val outputSampleRate: Int = 44100,
    private val maxVoices: Int = 16,
    private val internalSamplesDir: File? = null
) {
    private val lock = Any()
    private val loadedByInstrument = mutableMapOf<String, List<LoadedSample>>()
    private val manifestsByInstrument = mutableMapOf<String, InstrumentManifest>()
    private val statusList = mutableListOf<InstrumentStatus>()
    private val percussionSamples = mutableMapOf<String, LoadedSample>()
    @Volatile var loadedPercussionCount: Int = 0
        private set

    private val voices = Array(maxVoices) { ActiveVoice() }
    private var voiceCounter = 0L

    @Volatile var masterVolume: Float = 0.85f
    @Volatile var attackScale: Float = 1.0f
    @Volatile var releaseScale: Float = 1.0f

    private val running = AtomicBoolean(false)
    private var mixerThread: Thread? = null
    private var audioTrack: AudioTrack? = null

    fun scanAndLoadAll(manifests: List<InstrumentManifest>): List<InstrumentStatus> {
        val audioExtensions = setOf("wav", "ogg", "flac")
        val newStatuses = mutableListOf<InstrumentStatus>()

        synchronized(lock) {
            loadedByInstrument.clear()
            manifestsByInstrument.clear()

            for (manifest in manifests) {
                manifestsByInstrument[manifest.id] = manifest
                val folderPath = "samples/${manifest.id}"
                val folderFiles = runCatching {
                    assets.list(folderPath)
                        ?.filter { name ->
                            val ext = name.substringAfterLast('.', "").lowercase()
                            ext in audioExtensions
                        }
                        ?.sorted()
                        ?: emptyList()
                }.getOrDefault(emptyList())

                val declaredFileSet = manifest.samples.map { it.file }.toSet()
                val unmanifested = folderFiles.filter { it !in declaredFileSet }
                val missing = mutableListOf<String>()
                val loaded = mutableListOf<LoadedSample>()
                var lastError: String? = null

                for (entry in manifest.samples) {
                    val assetPath = "$folderPath/${entry.file}"
                    if (entry.file !in folderFiles) {
                        missing.add(entry.file)
                        continue
                    }
                    val ext = entry.file.substringAfterLast('.', "").lowercase()
                    if (ext != "wav") {
                        lastError = "Şu an doğrudan PCM WAV destekleniyor ($ext dosyası dönüştürülmeli)."
                        continue
                    }
                    val decodeResult = runCatching {
                        assets.open(assetPath).use { WavSampleDecoder.decode(it).getOrThrow() }
                    }
                    decodeResult.onSuccess { decoded ->
                        loaded.add(LoadedSample(entry, decoded))
                    }.onFailure { err ->
                        lastError = "${entry.file}: ${err.message}"
                    }
                }

                loadedByInstrument[manifest.id] = loaded
                var declaredCount = manifest.samples.size

                // Merge offline-cached / user-imported WAVs from internalSamplesDir/<id>/
                val localDir = internalSamplesDir?.let { File(it, manifest.id) }
                if (localDir != null && localDir.isDirectory) {
                    val loadedFiles = loaded.map { it.entry.file }.toMutableSet()
                    val metaFile = File(localDir, SampleMetaCodec.META_FILE_NAME)
                    val metaEntries = if (metaFile.exists()) {
                        SampleMetaCodec.decode(runCatching { metaFile.readText() }.getOrDefault(""))
                            ?.samples.orEmpty()
                    } else {
                        emptyList()
                    }
                    val metaByName = metaEntries.associateBy { it.file }

                    val localWavs = localDir.listFiles { f ->
                        f.isFile && f.extension.equals("wav", ignoreCase = true)
                    }.orEmpty().sortedBy { it.name }

                    for (wavFile in localWavs) {
                        if (wavFile.name in loadedFiles) continue
                        val decodeResult = runCatching {
                            FileInputStream(wavFile).use { WavSampleDecoder.decode(it).getOrThrow() }
                        }
                        decodeResult.onSuccess { decoded ->
                            val entry = metaByName[wavFile.name] ?: run {
                                val parsed = NotePitchParser.parse(wavFile.name)
                                val loopStart = if (manifest.supportsLoop && decoded.frameCount > 8000) {
                                    (decoded.frameCount * 0.35).toInt()
                                } else null
                                val loopEnd = if (manifest.supportsLoop && decoded.frameCount > 8000) {
                                    (decoded.frameCount * 0.78).toInt()
                                } else null
                                SampleEntry(
                                    file = wavFile.name,
                                    rootHz = parsed?.hz ?: 440.0,
                                    rootMidi = parsed?.midi,
                                    minHz = null,
                                    maxHz = null,
                                    loopStartFrame = loopStart,
                                    loopEndFrame = loopEnd,
                                    crossfadeFrames = if (loopStart != null) 2048 else 0,
                                    gain = 1.0f
                                )
                            }
                            loaded.add(LoadedSample(entry, decoded))
                            loadedFiles.add(wavFile.name)
                        }.onFailure { err ->
                            lastError = "${wavFile.name}: ${err.message}"
                        }
                    }
                    declaredCount = maxOf(declaredCount, loaded.size)
                    loadedByInstrument[manifest.id] = loaded
                }

                newStatuses.add(
                    InstrumentStatus(
                        manifest = manifest,
                        loadedSampleCount = loaded.size,
                        declaredSampleCount = declaredCount,
                        unmanifestedFiles = unmanifested,
                        missingFiles = if (loaded.isEmpty()) missing else emptyList(),
                        loadError = if (loaded.isEmpty()) lastError else null
                    )
                )
            }

            statusList.clear()
            statusList.addAll(newStatuses)
        }
        scanAndLoadPercussion()
        return newStatuses
    }

    private fun scanAndLoadPercussion() {
        val folderPath = "samples/percussion"
        val map = mutableMapOf<String, LoadedSample>()
        val files = runCatching {
            assets.list(folderPath)
                ?.filter { it.substringAfterLast('.', "").lowercase() == "wav" }
                ?: emptyList()
        }.getOrDefault(emptyList())

        for (file in files) {
            val key = file.substringBeforeLast('.').lowercase()
            val decoded = runCatching {
                assets.open("$folderPath/$file").use { WavSampleDecoder.decode(it).getOrThrow() }
            }.getOrNull() ?: continue
            val entry = SampleEntry(
                file = file,
                rootHz = 1.0,
                rootMidi = null,
                minHz = null,
                maxHz = null,
                loopStartFrame = null,
                loopEndFrame = null,
                crossfadeFrames = 0,
                gain = 1.0f
            )
            map[key] = LoadedSample(entry, decoded)
        }

        val localPercDir = internalSamplesDir?.let { File(it, "percussion") }
        if (localPercDir != null && localPercDir.isDirectory) {
            val localWavs = localPercDir.listFiles { f ->
                f.isFile && f.extension.equals("wav", ignoreCase = true)
            }.orEmpty().sortedBy { it.name }
            for (wavFile in localWavs) {
                val key = wavFile.nameWithoutExtension.lowercase()
                if (key in map) continue
                val decoded = runCatching {
                    FileInputStream(wavFile).use { WavSampleDecoder.decode(it).getOrThrow() }
                }.getOrNull() ?: continue
                val entry = SampleEntry(
                    file = wavFile.name,
                    rootHz = 1.0,
                    rootMidi = null,
                    minHz = null,
                    maxHz = null,
                    loopStartFrame = null,
                    loopEndFrame = null,
                    crossfadeFrames = 0,
                    gain = 1.0f
                )
                map[key] = LoadedSample(entry, decoded)
            }
        }

        synchronized(lock) {
            percussionSamples.clear()
            percussionSamples.putAll(map)
            loadedPercussionCount = map.size
        }
    }

    /**
     * Plays real WAV percussion stroke ("dum", "tek", "teke") from assets/samples/percussion/
     * if present. Never synthesizes artificial clicks or beeps.
     */
    fun playPercussion(strokeId: String, accent: Boolean = false): Boolean {
        val sample = synchronized(lock) {
            percussionSamples[strokeId.lowercase()]
                ?: percussionSamples["tek"]
                ?: percussionSamples.values.firstOrNull()
        } ?: return false

        if (!running.get()) {
            runCatching { start() }
        }

        val voiceKey = "perc_$strokeId"
        val rate = sample.decoded.sampleRate.toDouble() / outputSampleRate.toDouble()
        synchronized(lock) {
            val voice = voices.firstOrNull { it.active && it.voiceKey == voiceKey }
                ?: pickFreeOrStolenVoice()
            voice.sample = sample
            voice.voiceKey = voiceKey
            voice.position = 0.0
            voice.rate = rate.coerceIn(0.25, 4.0)
            voice.gain = if (accent) 1.0f else 0.72f
            voice.envLevel = 0f
            voice.envStage = ActiveVoice.STAGE_ATTACK
            voice.attackStep = 1f / max(1f, (1.5f * outputSampleRate / 1000f))
            voice.releaseStep = 1f / max(1f, (120f * outputSampleRate / 1000f))
            voice.isLooping = false
            voice.loopStart = 0
            voice.loopEnd = 0
            voice.crossfadeFrames = 0
            voice.startOrder = ++voiceCounter
            voice.active = true
        }
        return true
    }

    fun getStatuses(): List<InstrumentStatus> = synchronized(lock) { statusList.toList() }

    fun getActiveVoiceCount(): Int = synchronized(lock) {
        voices.count { it.active && it.envStage != ActiveVoice.STAGE_IDLE }
    }

    fun start() {
        if (running.getAndSet(true)) return
        val bufferFrames = 256
        val minBufBytes = AudioTrack.getMinBufferSize(
            outputSampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_FLOAT
        ).coerceAtLeast(bufferFrames * 4 * 2)

        val trackBuilder = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_FLOAT)
                    .setSampleRate(outputSampleRate)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setBufferSizeInBytes(minBufBytes)
            .setTransferMode(AudioTrack.MODE_STREAM)

        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            trackBuilder.setPerformanceMode(AudioTrack.PERFORMANCE_MODE_LOW_LATENCY)
        }

        val track = trackBuilder.build()
        audioTrack = track
        track.play()

        mixerThread = Thread({
            Process.setThreadPriority(Process.THREAD_PRIORITY_URGENT_AUDIO)
            val mixBuffer = FloatArray(bufferFrames)
            while (running.get()) {
                renderBuffer(mixBuffer)
                track.write(mixBuffer, 0, mixBuffer.size, AudioTrack.WRITE_BLOCKING)
            }
        }, "PerdeNotaAudioMixer").apply { start() }
    }

    fun noteOn(instrumentId: String, voiceKey: String, targetHz: Double, velocity: Float = 1.0f): PlayResult {
        val manifest: InstrumentManifest
        val samples: List<LoadedSample>
        synchronized(lock) {
            manifest = manifestsByInstrument[instrumentId]
                ?: return PlayResult.MissingSamples(instrumentId, instrumentId)
            samples = loadedByInstrument[instrumentId].orEmpty()
        }

        if (samples.isEmpty()) {
            return PlayResult.MissingSamples(manifest.id, manifest.nameTr)
        }

        val bestSample = pickNearestSample(samples, targetHz)
            ?: return PlayResult.MissingSamples(manifest.id, manifest.nameTr)

        // Make sure mixer thread is started only when needed (still safe if already started)
        if (!running.get()) {
            runCatching { start() }
        }

        val rate = (targetHz / bestSample.entry.rootHz) *
            (bestSample.decoded.sampleRate.toDouble() / outputSampleRate.toDouble())
        val attackMs = (manifest.defaultAttackMs * attackScale).coerceIn(1.5f, 350f)
        val releaseMs = (manifest.defaultReleaseMs * releaseScale).coerceIn(20f, 2000f)

        synchronized(lock) {
            // Re-use existing voice for same key if currently held, otherwise allocate/steal
            val voice = voices.firstOrNull { it.active && it.voiceKey == voiceKey }
                ?: pickFreeOrStolenVoice()

            voice.sample = bestSample
            voice.voiceKey = voiceKey
            voice.position = 0.0
            voice.rate = rate.coerceIn(0.0625, 16.0)
            voice.gain = (manifest.defaultGain * bestSample.entry.gain * velocity.coerceIn(0.1f, 1.2f))
            voice.envLevel = if (voice.active) voice.envLevel * 0.25f else 0f
            voice.envStage = ActiveVoice.STAGE_ATTACK
            voice.attackStep = 1f / max(1f, (attackMs * outputSampleRate / 1000f))
            voice.releaseStep = 1f / max(1f, (releaseMs * outputSampleRate / 1000f))
            voice.isLooping = manifest.supportsLoop && bestSample.hasValidLoop
            if (voice.isLooping) {
                voice.loopStart = bestSample.entry.loopStartFrame!!
                voice.loopEnd = bestSample.entry.loopEndFrame!!
                val loopLen = voice.loopEnd - voice.loopStart
                voice.crossfadeFrames = min(bestSample.entry.crossfadeFrames, loopLen / 3).coerceAtLeast(0)
            } else {
                voice.loopStart = 0
                voice.loopEnd = 0
                voice.crossfadeFrames = 0
            }
            voice.startOrder = ++voiceCounter
            voice.active = true
        }

        return PlayResult.Playing(
            voiceKey = voiceKey,
            usedSampleFile = bestSample.entry.file,
            targetHz = targetHz,
            rootHz = bestSample.entry.rootHz
        )
    }

    fun noteOff(voiceKey: String) {
        synchronized(lock) {
            for (v in voices) {
                if (v.active && v.voiceKey == voiceKey && v.envStage != ActiveVoice.STAGE_RELEASE) {
                    v.envStage = ActiveVoice.STAGE_RELEASE
                }
            }
        }
    }

    fun stopAll() {
        synchronized(lock) {
            for (v in voices) {
                if (v.active) {
                    v.envStage = ActiveVoice.STAGE_RELEASE
                }
            }
        }
    }

    fun release() {
        if (!running.getAndSet(false)) return
        runCatching { mixerThread?.join(300) }
        mixerThread = null
        runCatching {
            audioTrack?.stop()
            audioTrack?.release()
        }
        audioTrack = null
        synchronized(lock) {
            voices.forEach {
                it.active = false
                it.sample = null
                it.envStage = ActiveVoice.STAGE_IDLE
            }
        }
    }

    private fun pickNearestSample(samples: List<LoadedSample>, targetHz: Double): LoadedSample? {
        if (samples.isEmpty()) return null
        val inRange = samples.filter { s ->
            val minOk = s.entry.minHz == null || targetHz >= s.entry.minHz
            val maxOk = s.entry.maxHz == null || targetHz <= s.entry.maxHz
            minOk && maxOk
        }
        val pool = if (inRange.isNotEmpty()) inRange else samples
        return pool.minByOrNull { s -> abs(ln(targetHz / s.entry.rootHz)) }
    }

    private fun pickFreeOrStolenVoice(): ActiveVoice {
        voices.firstOrNull { !it.active }?.let { return it }
        voices.filter { it.envStage == ActiveVoice.STAGE_RELEASE }
            .minByOrNull { it.envLevel }?.let { return it }
        return voices.minByOrNull { it.startOrder } ?: voices[0]
    }

    private fun renderBuffer(out: FloatArray) {
        out.fill(0f)
        val vol = masterVolume.coerceIn(0f, 1f)

        synchronized(lock) {
            for (v in voices) {
                if (!v.active) continue
                val loaded = v.sample ?: run {
                    v.active = false
                    continue
                }
                val pcm = loaded.decoded.pcmMono
                val maxIdx = pcm.size - 1
                if (maxIdx < 4) {
                    v.active = false
                    continue
                }

                for (i in out.indices) {
                    // Envelope update
                    when (v.envStage) {
                        ActiveVoice.STAGE_ATTACK -> {
                            v.envLevel += v.attackStep
                            if (v.envLevel >= 1f) {
                                v.envLevel = 1f
                                v.envStage = ActiveVoice.STAGE_SUSTAIN
                            }
                        }
                        ActiveVoice.STAGE_RELEASE -> {
                            v.envLevel -= v.releaseStep
                            if (v.envLevel <= 0f) {
                                v.envLevel = 0f
                                v.active = false
                                v.envStage = ActiveVoice.STAGE_IDLE
                                break
                            }
                        }
                    }

                    // Sample interpolation with optional equal-power crossfade sustain loop
                    val rawSample = if (v.isLooping && v.loopEnd > v.loopStart) {
                        val pos = v.position
                        val fade = v.crossfadeFrames
                        val fadeStart = v.loopEnd - fade
                        if (fade > 0 && pos >= fadeStart) {
                            val t = ((pos - fadeStart) / fade.toDouble()).coerceIn(0.0, 1.0)
                            val wOut = cos(t * PI * 0.5).toFloat()
                            val wIn = sin(t * PI * 0.5).toFloat()
                            val sA = sampleHermite(pcm, pos)
                            val sB = sampleHermite(pcm, v.loopStart + (pos - fadeStart))
                            sA * wOut + sB * wIn
                        } else {
                            sampleHermite(pcm, pos)
                        }
                    } else {
                        if (v.position >= maxIdx) {
                            v.active = false
                            v.envStage = ActiveVoice.STAGE_IDLE
                            break
                        }
                        sampleHermite(pcm, v.position)
                    }

                    out[i] += rawSample * v.gain * v.envLevel

                    v.position += v.rate
                    if (v.isLooping && v.position >= v.loopEnd) {
                        val loopLen = (v.loopEnd - v.loopStart).toDouble()
                        v.position = v.loopStart + ((v.position - v.loopStart) % loopLen)
                    }
                }
            }
        }

        // Apply master volume and gentle soft limiter to avoid digital clipping on chords
        for (i in out.indices) {
            out[i] = tanh((out[i] * vol).toDouble()).toFloat()
        }
    }

    /**
     * 4-point Catmull-Rom / cubic Hermite interpolation for crisp microtonal comma resampling.
     */
    private fun sampleHermite(pcm: FloatArray, pos: Double): Float {
        val last = pcm.size - 1
        val i1 = pos.toInt().coerceIn(0, last)
        val frac = (pos - i1).toFloat()

        val y0 = pcm[(i1 - 1).coerceAtLeast(0)]
        val y1 = pcm[i1]
        val y2 = pcm[(i1 + 1).coerceAtMost(last)]
        val y3 = pcm[(i1 + 2).coerceAtMost(last)]

        val c0 = y1
        val c1 = 0.5f * (y2 - y0)
        val c2 = y0 - 2.5f * y1 + 2f * y2 - 0.5f * y3
        val c3 = 0.5f * (y3 - y0) + 1.5f * (y1 - y2)
        return ((c3 * frac + c2) * frac + c1) * frac + c0
    }
}
