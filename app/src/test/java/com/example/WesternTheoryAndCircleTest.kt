package com.example

import com.example.data.model.CircleOfFifthsData
import com.example.data.model.WesternCurriculum
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WesternTheoryAndCircleTest {

    @Test
    fun circleOfFifthsHas12KeysAnd7DiatonicChordsEach() {
        assertEquals(12, CircleOfFifthsData.keys.size)
        CircleOfFifthsData.keys.forEach { key ->
            val chords = key.diatonicMajorChords
            assertEquals(7, chords.size)
            assertEquals("I", chords[0].roman)
            assertEquals("V", chords[4].roman)
            assertEquals("vii°", chords[6].roman)
            assertEquals(3, chords[0].midiNotes.size)
        }
        assertEquals(11, CircleOfFifthsData.subdominantIndex(0)) // F is IV of C
        assertEquals(1, CircleOfFifthsData.dominantIndex(0))     // G is V of C
    }

    @Test
    fun westernCurriculumLessonsAreValid() {
        assertEquals(6, WesternCurriculum.lessons.size)
        WesternCurriculum.lessons.forEach { lesson ->
            assertTrue(lesson.examples.isNotEmpty())
            assertTrue(lesson.practice.targetMidis.isNotEmpty())
            assertTrue(lesson.quiz.isNotEmpty())
            lesson.quiz.forEach { q ->
                assertTrue(q.correctIndex in q.options.indices)
            }
        }
    }
}
