package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.json.TheoryJsonLoader
import com.example.data.local.GameStatsEntity
import com.example.data.local.UserProgressEntity
import com.example.data.model.BadgeCatalog
import com.example.data.model.EarCategory
import com.example.data.model.GameGenerator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class GamesStage5Test {

    private fun loadTheory() =
        TheoryJsonLoader(ApplicationProvider.getApplicationContext<Context>().assets).loadTurkishTheory()

    @Test
    fun dailyChallengeIsDeterministicPerDateAndCoversAll5Categories() {
        val theory = loadTheory()
        val d1a = GameGenerator.generateDailyChallenge("2026-12-28", theory)
        val d1b = GameGenerator.generateDailyChallenge("2026-12-28", theory)
        val d2 = GameGenerator.generateDailyChallenge("2026-12-29", theory)

        assertEquals(5, d1a.size)
        assertEquals(d1a.map { it.options }, d1b.map { it.options })
        assertEquals(d1a.map { it.correctIndex }, d1b.map { it.correctIndex })
        assertEquals(EarCategory.entries.toSet(), d1a.map { it.category }.toSet())

        // Different day produces at least one different question/order
        assertNotEquals(d1a.map { it.id }, d2.map { it.id })

        d1a.forEach { q ->
            assertTrue(q.correctIndex in q.options.indices)
            if (q.isTurkish) {
                assertTrue(q.turkishCommas.isNotEmpty())
            } else {
                assertTrue(q.westernStepsMidi.isNotEmpty())
            }
        }
    }

    @Test
    fun echoChallengesAndSingTargetsAreValidForBothTraditions() {
        val theory = loadTheory()
        val westEcho = GameGenerator.generateEchoChallenge(false, 4, theory)
        assertEquals(4, westEcho.targetKeys.size)
        assertEquals(4, westEcho.targetLabels.size)

        val trEcho = GameGenerator.generateEchoChallenge(true, 5, theory)
        assertEquals(5, trEcho.targetKeys.size)
        assertEquals(5, trEcho.targetLabels.size)

        assertTrue(GameGenerator.singTargets(false).size >= 5)
        assertTrue(GameGenerator.singTargets(true).size >= 5)
    }

    @Test
    fun badgeCatalogUnlocksAccuratelyFromStats() {
        assertEquals(8, BadgeCatalog.badges.size)
        val freshUser = UserProgressEntity()
        val freshStats = GameStatsEntity()
        assertFalse(BadgeCatalog.badges.first { it.id == "first_step" }.isUnlocked(freshUser, emptyList(), freshStats))
        assertFalse(BadgeCatalog.badges.first { it.id == "ear_sharp" }.isUnlocked(freshUser, emptyList(), freshStats))
        assertFalse(BadgeCatalog.badges.first { it.id == "daily_hero" }.isUnlocked(freshUser, emptyList(), freshStats))

        val activeUser = freshUser.copy(notesPlayedCount = 12, currentStreakDays = 3)
        val activeStats = freshStats.copy(earCorrect = 10, echoWins = 3, singWins = 2, dailyCompletedCount = 1)
        assertTrue(BadgeCatalog.badges.first { it.id == "first_step" }.isUnlocked(activeUser, emptyList(), activeStats))
        assertTrue(BadgeCatalog.badges.first { it.id == "streak_3" }.isUnlocked(activeUser, emptyList(), activeStats))
        assertTrue(BadgeCatalog.badges.first { it.id == "ear_sharp" }.isUnlocked(activeUser, emptyList(), activeStats))
        assertTrue(BadgeCatalog.badges.first { it.id == "echo_master" }.isUnlocked(activeUser, emptyList(), activeStats))
        assertTrue(BadgeCatalog.badges.first { it.id == "voice_keeper" }.isUnlocked(activeUser, emptyList(), activeStats))
        assertTrue(BadgeCatalog.badges.first { it.id == "daily_hero" }.isUnlocked(activeUser, emptyList(), activeStats))
    }
}
