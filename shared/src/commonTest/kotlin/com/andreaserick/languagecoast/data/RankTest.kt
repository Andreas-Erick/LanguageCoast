package com.andreaserick.languagecoast.data

import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RankTest {

    @Test
    fun theLadderClimbsFromADayToThreeYears() {
        assertEquals(13, Rank.entries.size)
        assertEquals(1, Rank.Spark.days)
        assertEquals(3 * 365, Rank.Polyglot.days)
        assertTrue(Rank.entries.zipWithNext().all { (a, b) -> a.days < b.days }, "each rank needs a longer streak")
        assertEquals("XIII", Rank.Polyglot.numeral)
        assertEquals(13, Rank.Polyglot.tier)
    }

    @Test
    fun aRankIsEarnedOnTheDayItsStreakIsReached() {
        assertNull(Rank.earnedWith(0))
        assertEquals(Rank.Spark, Rank.earnedWith(1))
        assertEquals(Rank.Ember, Rank.earnedWith(6))
        assertEquals(Rank.Lantern, Rank.earnedWith(7))
        assertEquals(Rank.Zenith, Rank.earnedWith(1094))
        assertEquals(Rank.Polyglot, Rank.earnedWith(1095))
        assertEquals(Rank.Polyglot, Rank.earnedWith(5000))
    }

    @Test
    fun aRankUpIsOnlyTheStepThatCrossesIntoANewRank() {
        assertEquals(Rank.Spark, Rank.reachedBetween(0, 1))
        assertEquals(Rank.Compass, Rank.reachedBetween(13, 14))
        assertNull(Rank.reachedBetween(14, 15))
        assertNull(Rank.reachedBetween(20, 20))
        // A restored backup can jump several ranks at once: the highest is the one reached.
        assertEquals(Rank.Wayfarer, Rank.reachedBetween(2, 40))
    }

    @Test
    fun progressCountsTheCurrentStreakTowardsTheNextRank() {
        val midway = rankProgress(streak = 17, bestStreak = 17)
        assertEquals(Rank.Compass, midway.earned)
        assertEquals(Rank.Wayfarer, midway.next)
        assertEquals(13, midway.daysToGo)
        assertEquals(3f / 16f, midway.progress)

        // A broken streak keeps the rank, but the count towards the next one starts again.
        val restarted = rankProgress(streak = 2, bestStreak = 40)
        assertEquals(Rank.Wayfarer, restarted.earned)
        assertEquals(Rank.Navigator, restarted.next)
        assertEquals(58, restarted.daysToGo)
        assertEquals(0f, restarted.progress)

        val top = rankProgress(streak = 1200, bestStreak = 1200)
        assertNull(top.next)
        assertEquals(1f, top.progress)
    }

    @Test
    fun theBestStreakOutlivesABrokenStreakAndABackup() = runTest {
        val store = MemoryDataStore()
        // Thirty days in a row, the last one on 8 October; the clock says 9 October.
        store.edit { preferences ->
            preferences[intPreferencesKey("streak_count")] = 30
            preferences[stringPreferencesKey("last_study_date")] = "2026-10-08"
        }
        val settings = memorySettings(store)
        // Saved before ranks: no best streak yet, so the streak is the best known.
        assertEquals(30, settings.bestStreak.first())

        settings.recordStudySession()
        assertEquals(31, settings.bestStreak.first())

        // The streak breaks; the best streak, and with it the rank, stay.
        store.edit { it[stringPreferencesKey("last_study_date")] = "2026-09-01" }
        settings.refreshStreak()
        assertEquals(0, settings.streakCount.first())
        assertEquals(31, settings.bestStreak.first())

        val restored = memorySettings()
        restored.restoreSettings(settings.backupSettings())
        assertEquals(31, restored.bestStreak.first())
    }

    @Test
    fun aBackupFromBeforeRanksRestoresItsStreakAsTheBest() = runTest {
        val restored = memorySettings()
        restored.restoreSettings(BackupSettings(nativeLanguage = "English", streakCount = 12))
        assertEquals(12, restored.bestStreak.first())
    }
}
