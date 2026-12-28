package com.example

import androidx.test.core.app.ApplicationProvider
import com.example.audio.NotePitchParser
import com.example.audio.RepoPackSpec
import com.example.audio.RepoTreeWavEntry
import com.example.audio.SampleAudioEngine
import com.example.audio.SampleMetaCodec
import com.example.audio.SamplePackSelector
import com.example.data.model.InstrumentManifest
import com.example.data.model.InstrumentVisualizerType
import com.example.data.model.MusicSection
import com.example.data.model.SampleEntry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.sin

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SamplePackManagerTest {

    @Test
    fun notePitchParserParsesCommonSampleFilenames() {
        val c4 = NotePitchParser.parse("piano_C4.wav")
        assertNotNull(c4)
        assertEquals(60, c4!!.midi)
        assertEquals(261.63, c4.hz, 0.2)

        val eb5 = NotePitchParser.parse("Violin_Eb5.wav")
        assertNotNull(eb5)
        assertEquals(75, eb5!!.midi)

        val fs3 = NotePitchParser.parse("Cello_F#3_v1.wav")
        assertNotNull(fs3)
        assertEquals(54, fs3!!.midi)

        val a4 = NotePitchParser.parse("A4.wav")
        assertNotNull(a4)
        assertEquals(69, a4!!.midi)
        assertEquals(440.0, a4.hz, 0.05)

        val cs4 = NotePitchParser.parse("Cs4_mf.wav")
        assertNotNull(cs4)
        assertEquals(61, cs4!!.midi)

        val invalid = NotePitchParser.parse("frame_drum_hit_rr1.wav")
        assertNull(invalid)
    }

    @Test
    fun selectorPicksSparselySpacedNotesFromConsistentFolder() {
        val notes = listOf("C3", "C#3", "D3", "D#3", "E3", "F3", "F#3", "G3", "G#3", "A3", "A#3", "B3", "C4", "C#4", "D4", "E4", "F4", "G4", "A4", "B4", "C5")
        val fakeTree = notes.map { n ->
            RepoTreeWavEntry(path = "Keys/Upright Nr1/Upright_${n}_mf.wav", sizeBytes = 400_000L)
        } + RepoTreeWavEntry(path = "Keys/Upright Nr1/Pedal_noise.wav", sizeBytes = 80_000L)

        val spec = RepoPackSpec(
            owner = "sgossner",
            repo = "VSCO-2-CE",
            pathKeywordGroups = listOf(listOf("upright nr1")),
            excludeTokens = listOf("pedal", "noise"),
            preferTokens = listOf("mf"),
            targetSampleCount = 8,
            minSemitoneGap = 3
        )

        val selected = SamplePackSelector.selectMatchingWavs(fakeTree, spec, isPercussion = false)
        assertTrue(selected.size in 4..8)
        // Verify excluded noise file was not picked
        assertTrue(selected.none { it.first.path.contains("Pedal_noise") })
        // Verify pitches are strictly ascending and spaced apart
        val midis = selected.mapNotNull { it.second?.midi }
        for (i in 1 until midis.size) {
            assertTrue(midis[i] - midis[i - 1] >= 3)
        }
    }

    @Test
    fun zipSlipGuardBlocksTraversalPaths() {
        val destDir = File.createTempFile("zip_test", "").apply {
            delete()
            mkdirs()
        }
        try {
            assertTrue(SamplePackSelector.isSafeZipDestination(destDir, "folder/piano_C4.wav"))
            assertTrue(SamplePackSelector.isSafeZipDestination(destDir, "A4.wav"))
            assertFalse(SamplePackSelector.isSafeZipDestination(destDir, "../evil.wav"))
            assertFalse(SamplePackSelector.isSafeZipDestination(destDir, "..\\evil.wav"))
        } finally {
            destDir.deleteRecursively()
        }
    }

    @Test
    fun sampleMetaCodecRoundTripsEntries() {
        val sample = SampleEntry(
            file = "piano_C4.wav",
            rootHz = 261.6256,
            rootMidi = 60,
            minHz = null,
            maxHz = null,
            loopStartFrame = 1000,
            loopEndFrame = 5000,
            crossfadeFrames = 2048,
            gain = 0.9f
        )
        val encoded = SampleMetaCodec.encode("VSCO-2-CE", "CC0 1.0", listOf(sample))
        val decoded = SampleMetaCodec.decode(encoded)
        assertNotNull(decoded)
        assertEquals("VSCO-2-CE", decoded!!.source)
        assertEquals("CC0 1.0", decoded.license)
        assertEquals(1, decoded.samples.size)
        assertEquals("piano_C4.wav", decoded.samples[0].file)
        assertEquals(60, decoded.samples[0].rootMidi)
        assertEquals(261.6256, decoded.samples[0].rootHz, 0.0001)
    }

    @Test
    fun sampleAudioEngineLoadsOfflineWavFromInternalStorage() {
        val context = ApplicationProvider.getApplicationContext<android.app.Application>()
        val cacheRoot = File(context.cacheDir, "offline_engine_test_${System.nanoTime()}").apply { mkdirs() }
        val pianoDir = File(cacheRoot, "piano").apply { mkdirs() }
        val wavFile = File(pianoDir, "piano_A4.wav")
        wavFile.writeBytes(buildSinePcm16Wav(freqHz = 440.0, sampleRate = 44100, frames = 2048))

        File(pianoDir, SampleMetaCodec.META_FILE_NAME).writeText(
            SampleMetaCodec.encode(
                source = "Test Offline Pack",
                license = "CC0 1.0",
                samples = listOf(
                    SampleEntry(
                        file = "piano_A4.wav",
                        rootHz = 440.0,
                        rootMidi = 69,
                        minHz = null,
                        maxHz = null,
                        loopStartFrame = null,
                        loopEndFrame = null,
                        crossfadeFrames = 0,
                        gain = 1.0f
                    )
                )
            )
        )

        try {
            val engine = SampleAudioEngine(
                assets = context.assets,
                internalSamplesDir = cacheRoot
            )
            val manifest = InstrumentManifest(
                id = "piano",
                nameTr = "Akustik Piyano",
                section = MusicSection.WESTERN,
                supportsLoop = false,
                recommendedSpacing = "test",
                defaultAttackMs = 4f,
                defaultReleaseMs = 200f,
                defaultGain = 1f,
                visualizer = InstrumentVisualizerType.PIANO,
                samples = emptyList()
            )
            val statuses = engine.scanAndLoadAll(listOf(manifest))
            assertEquals(1, statuses.size)
            assertTrue(statuses[0].hasSamples)
            assertEquals(1, statuses[0].loadedSampleCount)
            assertNull(statuses[0].loadError)
        } finally {
            cacheRoot.deleteRecursively()
        }
    }

    private fun buildSinePcm16Wav(freqHz: Double, sampleRate: Int, frames: Int): ByteArray {
        val dataBytes = frames * 2
        val totalBytes = 44 + dataBytes
        val buf = ByteBuffer.allocate(totalBytes).order(ByteOrder.LITTLE_ENDIAN)
        buf.put("RIFF".toByteArray(Charsets.US_ASCII))
        buf.putInt(totalBytes - 8)
        buf.put("WAVE".toByteArray(Charsets.US_ASCII))
        buf.put("fmt ".toByteArray(Charsets.US_ASCII))
        buf.putInt(16)
        buf.putShort(1) // PCM
        buf.putShort(1) // mono
        buf.putInt(sampleRate)
        buf.putInt(sampleRate * 2)
        buf.putShort(2) // block align
        buf.putShort(16) // bits per sample
        buf.put("data".toByteArray(Charsets.US_ASCII))
        buf.putInt(dataBytes)
        for (i in 0 until frames) {
            val s = (sin(2.0 * PI * freqHz * i / sampleRate) * 16000.0).toInt().toShort()
            buf.putShort(s)
        }
        return buf.array()
    }
}
