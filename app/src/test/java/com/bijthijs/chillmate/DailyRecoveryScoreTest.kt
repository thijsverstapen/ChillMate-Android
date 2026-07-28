package com.bijthijs.chillmate

import com.bijthijs.chillmate.data.NightEntry
import com.bijthijs.chillmate.data.encodeStringList
import com.bijthijs.chillmate.domain.AftercareMood
import com.bijthijs.chillmate.domain.DailyRecoveryScore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Tests for the 1:1 port of the iOS DailyRecoveryScore algorithm. */
class DailyRecoveryScoreTest {

    private fun trackedEntry(
        substances: List<String> = listOf("MDMA"),
        sleptYet: Boolean = false,
        sleepHours: Double = 0.0,
        water: Boolean = false,
        food: Boolean = false,
        mood: AftercareMood = AftercareMood.OKAY,
        symptoms: List<String> = emptyList(),
        date: Long = 1_000_000L
    ) = NightEntry(
        date = date,
        skippedNight = false,
        substancesJson = encodeStringList(substances),
        sleptYet = sleptYet,
        sleepHours = sleepHours,
        aftercareDrankWater = water,
        aftercareAteFood = food,
        aftercareMood = mood.rawValue,
        aftercareSymptomsJson = encodeStringList(symptoms)
    )

    @Test
    fun `score is inactive and displays 88 until a substance-related log exists`() {
        val none = DailyRecoveryScore(emptyList(), recoveryStreakDays = 0)
        assertFalse(none.isActive)
        assertEquals(88, none.displayValue)

        // A tracked night without substances still doesn't activate it.
        val noSubstances = DailyRecoveryScore(
            listOf(trackedEntry(substances = emptyList())), recoveryStreakDays = 0
        )
        assertFalse(noSubstances.isActive)
    }

    @Test
    fun `active score matches the iOS point breakdown`() {
        // sleep 7h+ = 18, water = 12, food = 10, 1 substance = 14-4 = 10,
        // mood okay = 10, streak 0 → ln(2)/ln(30)*18 = 3 (iOS clamps streak to
        // min 1 before the log), no symptoms = 12, HRV neutral = 5 → 80.
        val score = DailyRecoveryScore(
            listOf(
                trackedEntry(
                    sleptYet = true, sleepHours = 7.5, water = true, food = true
                )
            ),
            recoveryStreakDays = 0
        )
        assertTrue(score.isActive)
        assertEquals(80, score.value)
        assertEquals("steady", score.label)
        assertEquals("😄", score.emoji)
    }

    @Test
    fun `anxious mood and symptoms pull the score down`() {
        val calm = DailyRecoveryScore(
            listOf(trackedEntry(sleptYet = true, sleepHours = 7.0)), 0
        )
        val anxious = DailyRecoveryScore(
            listOf(
                trackedEntry(
                    sleptYet = true, sleepHours = 7.0,
                    mood = AftercareMood.ANXIOUS,
                    symptoms = listOf("Anxious", "Shaky", "Exhausted")
                )
            ),
            0
        )
        assertTrue(anxious.value < calm.value)
    }

    @Test
    fun `the streak factor grows logarithmically and caps at 18`() {
        fun scoreWithStreak(days: Int) = DailyRecoveryScore(
            listOf(trackedEntry(sleptYet = true, sleepHours = 7.0)), days
        ).value

        val zero = scoreWithStreak(0)
        val month = scoreWithStreak(30)
        val year = scoreWithStreak(365)
        assertTrue(month > zero)
        // ln-based factor caps at 18 points.
        assertTrue(year - zero <= 18)
    }

    @Test
    fun `score stays within 0-100 and only the latest tracked night counts`() {
        val worst = DailyRecoveryScore(
            listOf(
                trackedEntry(
                    substances = listOf("A", "B", "C", "D", "E"),
                    sleptYet = true, sleepHours = 1.0,
                    mood = AftercareMood.OVERWHELMED,
                    symptoms = List(7) { "Numb" }
                )
            ),
            0
        )
        assertTrue(worst.value in 0..100)

        // The newer (better) entry should determine the score.
        val older = trackedEntry(sleptYet = true, sleepHours = 1.0, date = 1_000L)
        val newer = trackedEntry(sleptYet = true, sleepHours = 8.0, water = true, food = true, date = 2_000L)
        val both = DailyRecoveryScore(listOf(older, newer), 0)
        val newerOnly = DailyRecoveryScore(listOf(newer), 0)
        assertEquals(newerOnly.value, both.value)
    }

    @Test
    fun `labels follow the iOS thresholds`() {
        assertEquals("needs care", DailyRecoveryScore.labelFor(20))
        assertEquals("gentle pace", DailyRecoveryScore.labelFor(45))
        assertEquals("recovering", DailyRecoveryScore.labelFor(70))
        assertEquals("steady", DailyRecoveryScore.labelFor(85))
    }
}
