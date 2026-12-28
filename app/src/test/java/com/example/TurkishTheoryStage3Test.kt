package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.json.TheoryJsonLoader
import com.example.data.model.MusicMath
import com.example.data.model.TurkishCurriculum
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.math.abs

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class TurkishTheoryStage3Test {

    private fun loadTheory() =
        TheoryJsonLoader(ApplicationProvider.getApplicationContext<Context>().assets).loadTurkishTheory()

    @Test
    fun canonicalMakamlarHaveExact53CommaOctaveAndValidRoles() {
        val theory = loadTheory()
        val expectedIds = setOf("rast", "ussak", "huseyni", "hicaz", "buselik", "kurdi")
        assertEquals(6, theory.makamlar.size)
        assertEquals(expectedIds, theory.makamlar.map { it.id }.toSet())

        theory.makamlar.forEach { makam ->
            assertTrue("${makam.id} should have 8 scale degrees", makam.scaleCommas.size == 8)
            val span = makam.scaleCommas.last() - makam.scaleCommas.first()
            assertEquals("${makam.id} octave span must equal 53 commas", 53, span)
            assertTrue("${makam.id} durak must be in scale", makam.durakComma in makam.scaleCommas)
            assertTrue("${makam.id} guclu must be in scale", makam.gucluComma in makam.scaleCommas)
            assertTrue("${makam.id} seyirSteps must not be empty", makam.seyirSteps.isNotEmpty())
            assertNotNull(theory.findPerde(makam.durakComma))
            assertNotNull(theory.findPerde(makam.gucluComma))
            assertNotNull(theory.findPerde(makam.yedenComma))
        }

        // Hicaz 4'lü (5-12-5) on Dügâh (9): 9, 14, 26, 31
        val hicaz = theory.makamlar.first { it.id == "hicaz" }
        assertEquals(listOf(9, 14, 26, 31), hicaz.scaleCommas.take(4))

        // Rast yeden = Irak (-5), Bûselik yeden = Nîm Zîrgüle (4)
        val rast = theory.makamlar.first { it.id == "rast" }
        assertEquals(-5, rast.yedenComma)
        val buselik = theory.makamlar.first { it.id == "buselik" }
        assertEquals(4, buselik.yedenComma)
    }

    @Test
    fun extendedPerdelerAnd12TetComparisonMathAreAccurate() {
        val theory = loadTheory()
        val irak = theory.findPerde(-5)
        assertEquals("Irak", irak.nameTr)
        val muhayyer = theory.findPerde(62)
        assertEquals("Muhayyer", muhayyer.nameTr)

        // Irak (-5) must sound strictly lower than Rast (0)
        val irakHz = MusicMath.turkishCommaToHz(-5, 440.0, 0)
        val rastHz = MusicMath.turkishCommaToHz(0, 440.0, 0)
        assertTrue(irakHz < rastHz)

        // Dügâh (9) matches A4 (440 Hz) exactly at offset 0
        val dugahCmp = MusicMath.compareTurkishTo12Tet(9, "Dügâh", 440.0, 0)
        assertEquals(440.0, dugahCmp.turkishHz, 0.01)
        assertEquals(0.0, dugahCmp.centsDiffTurkishMinusWestern, 0.05)

        // Segâh (17) is 8 commas above Dügâh (~181.13 cents) -> ~19 cents flatter than B4 (200 cents)
        val segahCmp = MusicMath.compareTurkishTo12Tet(17, "Segâh", 440.0, 0)
        assertTrue(abs(segahCmp.centsDiffTurkishMinusWestern) > 10.0)
        assertTrue(segahCmp.centsDiffTurkishMinusWestern < 0.0)
    }

    @Test
    fun turkishCurriculumAndGeckiExercisesAreValid() {
        val theory = loadTheory()
        val lessons = TurkishCurriculum.buildLessons(theory)
        assertEquals(8, lessons.size)
        lessons.forEach { lesson ->
            assertTrue("${lesson.id} summary empty", lesson.summaryParagraphs.isNotEmpty())
            assertTrue("${lesson.id} seyir empty", lesson.seyirSteps.isNotEmpty())
            assertTrue("${lesson.id} practice empty", lesson.practice.targetCommas.isNotEmpty())
            assertTrue("${lesson.id} quiz empty", lesson.quiz.isNotEmpty())
            lesson.quiz.forEach { q ->
                assertTrue("${q.id} correctIndex out of range", q.correctIndex in q.options.indices)
            }
        }

        val dortluIds = theory.dortluler.map { it.id }.toSet()
        assertEquals(6, theory.geckiExercises.size)
        theory.geckiExercises.forEach { ex ->
            assertTrue("${ex.id} partA empty", ex.partACommas.isNotEmpty())
            assertTrue("${ex.id} partB empty", ex.partBCommas.isNotEmpty())
            assertTrue("${ex.id} invalid startDortluId ${ex.startDortluId}", ex.startDortluId in dortluIds)
            assertTrue("${ex.id} invalid targetDortluId ${ex.targetDortluId}", ex.targetDortluId in dortluIds)
        }
    }
}
