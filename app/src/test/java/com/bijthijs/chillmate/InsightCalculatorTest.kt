package com.bijthijs.chillmate

import com.bijthijs.chillmate.data.NightEntry
import com.bijthijs.chillmate.data.encodeStringList
import com.bijthijs.chillmate.domain.ChillInsightCalculator
import java.util.concurrent.TimeUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class InsightCalculatorTest {

    private val now = 1_750_000_000_000L // fixed reference time

    private fun entry(
        daysAgo: Long,
        substances: List<String> = emptyList(),
        hadSex: Boolean = false,
        skipped: Boolean = false,
        triggers: List<String> = emptyList()
    ) = NightEntry(
        date = now - TimeUnit.DAYS.toMillis(daysAgo),
        hadSex = hadSex,
        skippedNight = skipped,
        substancesJson = encodeStringList(substances),
        triggerTagsJson = encodeStringList(triggers)
    )

    @Test
    fun `recovery streak counts days since the last substance log`() {
        assertEquals(0, ChillInsightCalculator.recoveryStreakDays(emptyList(), now))
        val entries = listOf(
            entry(daysAgo = 10, substances = listOf("MDMA")),
            entry(daysAgo = 3, substances = listOf("GHB")),
            entry(daysAgo = 1) // no substances — doesn't reset the streak
        )
        assertEquals(3, ChillInsightCalculator.recoveryStreakDays(entries, now))
    }

    @Test
    fun `risky trend buckets sex-plus-substance logs into 21-day windows`() {
        val entries = listOf(
            entry(daysAgo = 5, substances = listOf("MDMA"), hadSex = true),   // recent
            entry(daysAgo = 10, substances = listOf("GHB"), hadSex = true),   // recent
            entry(daysAgo = 30, substances = listOf("MDMA"), hadSex = true),  // previous
            entry(daysAgo = 5, substances = listOf("MDMA"), hadSex = false),  // not risky (no sex)
            entry(daysAgo = 5, substances = listOf("MDMA"), hadSex = true, skipped = true), // skipped
            entry(daysAgo = 60, substances = listOf("MDMA"), hadSex = true)   // outside both windows
        )
        val (recent, previous) = ChillInsightCalculator.riskyLogTrend(entries, now)
        assertEquals(2, recent)
        assertEquals(1, previous)
    }

    @Test
    fun `trend counts sort by count descending then label`() {
        val entries = listOf(
            entry(1, triggers = listOf("Party", "Stress")),
            entry(2, triggers = listOf("Party")),
            entry(3, triggers = listOf("Boredom"))
        )
        val counts = ChillInsightCalculator.triggerCounts(entries)
        assertEquals("Party", counts[0].label)
        assertEquals(2, counts[0].count)
        // Tied at 1: alphabetical.
        assertEquals(listOf("Boredom", "Stress"), counts.drop(1).map { it.label })
    }

    @Test
    fun `weekly score rewards skipped nights and penalizes risk markers`() {
        val clean = ChillInsightCalculator.weeklyScore(emptyList(), now)
        assertEquals(100, clean)

        val skippedBonusCapped = ChillInsightCalculator.weeklyScore(
            listOf(entry(1, skipped = true)), now
        )
        assertEquals(100, skippedBonusCapped) // 100 + 5, clamped to 100

        val risky = ChillInsightCalculator.weeklyScore(
            listOf(entry(1, substances = listOf("MDMA"), hadSex = true)), now
        )
        // -10 risky log, -10 condomless sex
        assertEquals(80, risky)
    }
}
