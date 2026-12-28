package com.example

import com.example.audio.WavSampleDecoder
import com.example.data.model.DortluPattern
import com.example.data.model.MusicMath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder

class MusicMathAndWavTest {

    @Test
    fun westernMidiA4EqualsReferenceHz() {
        assertEquals(440.0, MusicMath.midiToHz(69, 440.0), 0.0001)
        assertEquals(432.0, MusicMath.midiToHz(69, 432.0), 0.0001)
        assertEquals(880.0, MusicMath.midiToHz(81, 440.0), 0.0001)
    }

    @Test
    fun turkish53CommaOctaveDoublesFrequency() {
        val dugah = MusicMath.turkishCommaToHz(commaFromRastG4 = 9, referenceA4Hz = 440.0, ahenkCommaOffset = 0)
        assertEquals(440.0, dugah, 0.0001)

        val rast = MusicMath.turkishCommaToHz(commaFromRastG4 = 0, referenceA4Hz = 440.0, ahenkCommaOffset = 0)
        val gerdaniye = MusicMath.turkishCommaToHz(commaFromRastG4 = 53, referenceA4Hz = 440.0, ahenkCommaOffset = 0)
        assertEquals(rast * 2.0, gerdaniye, 0.0001)
    }

    @Test
    fun dortluAndBesliOffsetsSumTo22And31() {
        val patterns = listOf(
            DortluPattern("cargah_4", "Çargâh", listOf(9, 9, 4), 9, "", false),
            DortluPattern("buselik_4", "Bûselik", listOf(9, 4, 9), 9, "", false),
            DortluPattern("kurdi_4", "Kürdî", listOf(4, 9, 9), 9, "", false),
            DortluPattern("rast_4", "Rast", listOf(9, 8, 5), 9, "", false),
            DortluPattern("ussak_4", "Uşşak", listOf(8, 5, 9), 9, "", false),
            DortluPattern("hicaz_4", "Hicaz", listOf(5, 12, 5), 9, "", false)
        )
        patterns.forEach { p ->
            assertEquals(22, p.cumulativeDortluOffsets.last())
            assertEquals(31, p.cumulativeBesliOffsets.last())
        }
    }

    @Test
    fun wavDecoderParses16BitMonoPcmCorrectly() {
        val sampleRate = 44100
        val frames = 100
        val dataBytes = frames * 2
        val bb = ByteBuffer.allocate(44 + dataBytes).order(ByteOrder.LITTLE_ENDIAN)
        bb.put("RIFF".toByteArray(Charsets.US_ASCII))
        bb.putInt(36 + dataBytes)
        bb.put("WAVE".toByteArray(Charsets.US_ASCII))
        bb.put("fmt ".toByteArray(Charsets.US_ASCII))
        bb.putInt(16)
        bb.putShort(1) // PCM
        bb.putShort(1) // mono
        bb.putInt(sampleRate)
        bb.putInt(sampleRate * 2)
        bb.putShort(2) // block align
        bb.putShort(16) // bits per sample
        bb.put("data".toByteArray(Charsets.US_ASCII))
        bb.putInt(dataBytes)
        repeat(frames) { idx ->
            bb.putShort(if (idx == 0) 16384 else 0)
        }

        val result = WavSampleDecoder.decode(ByteArrayInputStream(bb.array()))
        assertTrue(result.isSuccess)
        val decoded = result.getOrThrow()
        assertEquals(sampleRate, decoded.sampleRate)
        assertEquals(frames, decoded.frameCount)
        assertEquals(0.5f, decoded.pcmMono[0], 0.001f)
        assertEquals(0.0f, decoded.pcmMono[1], 0.001f)
    }
}
