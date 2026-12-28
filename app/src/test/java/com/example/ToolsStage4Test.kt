package com.example

import com.example.audio.PitchEstimate
import com.example.audio.TunerEvaluator
import com.example.audio.YinPitchDetector
import com.example.data.model.AhenkProfile
import com.example.data.model.MelodyCodec
import com.example.data.model.RecordedNoteEvent
import com.example.data.model.RhythmLibrary
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.math.PI
import kotlin.math.sin

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ToolsStage4Test {

    private fun sineBuffer(freqHz: Double, sampleRate: Int = 44100, size: Int = 2048): FloatArray {
        return FloatArray(size) { i ->
            (0.6 * sin(2.0 * PI * freqHz * i / sampleRate)).toFloat()
        }
    }

    @Test
    fun yinDetectorMeasuresPurePitchesAccuratelyAndIgnoresSilence() {
        val detector = YinPitchDetector(sampleRate = 44100)

        // Silence should return null
        val silence = FloatArray(2048) { 0f }
        assertNull(detector.detect(silence))

        // 440 Hz (A4 / Dügâh)
        val a4 = detector.detect(sineBuffer(440.0))
        assertNotNull(a4)
        assertEquals(440.0, a4!!.frequencyHz, 1.5)
        assertTrue(a4.confidence > 0.8f)

        // 261.63 Hz (C4)
        val c4 = detector.detect(sineBuffer(261.63))
        assertNotNull(c4)
        assertEquals(261.63, c4!!.frequencyHz, 1.5)

        // 392.0 Hz (G4 / Rast)
        val g4 = detector.detect(sineBuffer(392.0))
        assertNotNull(g4)
        assertEquals(392.0, g4!!.frequencyHz, 1.5)
    }

    @Test
    fun tunerEvaluatorHandlesToleranceInWesternMode() {
        val defaultAhenk = AhenkProfile("bolahenk", "Bolahenk", 0, 0, "", false, null)

        val exactA4 = TunerEvaluator.evaluate(
            estimate = PitchEstimate(440.0, 0.99f, -10f),
            isTurkishMode = false,
            referenceA4Hz = 440.0,
            ahenk = defaultAhenk,
            turkishTheory = null,
            toleranceCents = 8.0
        )
        assertEquals("La4", exactA4.noteLabelTr)
        assertEquals(0.0, exactA4.centsDeviation, 0.05)
        assertTrue(exactA4.isInTune)

        // +15 cents sharp should fail ±8 cent tolerance but pass ±20 cent tolerance
        val sharpHz = 440.0 * Math.pow(2.0, 15.0 / 1200.0)
        val tight = TunerEvaluator.evaluate(
            estimate = PitchEstimate(sharpHz, 0.95f, -10f),
            isTurkishMode = false,
            referenceA4Hz = 440.0,
            ahenk = defaultAhenk,
            turkishTheory = null,
            toleranceCents = 8.0
        )
        assertFalse(tight.isInTune)

        val loose = TunerEvaluator.evaluate(
            estimate = PitchEstimate(sharpHz, 0.95f, -10f),
            isTurkishMode = false,
            referenceA4Hz = 440.0,
            ahenk = defaultAhenk,
            turkishTheory = null,
            toleranceCents = 20.0
        )
        assertTrue(loose.isInTune)
    }

    @Test
    fun rhythmLibraryUsulsHaveCanonicalUnitTotals() {
        val byId = RhythmLibrary.patterns.associateBy { it.id }
        assertEquals(4, byId.getValue("tr_sofyan").totalUnits)
        assertEquals(3, byId.getValue("tr_semai").totalUnits)
        assertEquals(5, byId.getValue("tr_turk_aksagi").totalUnits)
        assertEquals(8, byId.getValue("tr_duyek").totalUnits)
        assertEquals(9, byId.getValue("tr_aksak").totalUnits)

        val slow = RhythmLibrary.unitDurationMs(byId.getValue("tr_sofyan"), 60)
        val fast = RhythmLibrary.unitDurationMs(byId.getValue("tr_sofyan"), 120)
        assertEquals(1000L, slow)
        assertEquals(500L, fast)
    }

    @Test
    fun melodyCodecRoundTripsWesternAndTurkishEvents() {
        val original = listOf(
            RecordedNoteEvent(0L, 420L, "Rast", 391.2, true, 0, 4, ""),
            RecordedNoteEvent(450L, 380L, "Segâh", 488.3, true, 17, 6, "♭¹"),
            RecordedNoteEvent(900L, 500L, "Do4", 261.63, false, 60, 0, "")
        )
        val json = MelodyCodec.encode(original)
        val decoded = MelodyCodec.decode(json)
        assertEquals(original.size, decoded.size)
        assertEquals("Segâh", decoded[1].labelTr)
        assertEquals(17, decoded[1].pitchKey)
        assertEquals("♭¹", decoded[1].accidentalSymbol)
        assertEquals(420L, decoded[0].durationMs)
    }
}
