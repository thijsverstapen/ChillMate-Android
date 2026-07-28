package com.bijthijs.chillmate

import com.bijthijs.chillmate.data.DrugDoseTimerRecord
import com.bijthijs.chillmate.data.NightEntry
import com.bijthijs.chillmate.data.SaferSessionPlan
import com.bijthijs.chillmate.data.StdTestRecord
import com.bijthijs.chillmate.data.encodeStringList
import com.bijthijs.chillmate.domain.SleepMood
import com.bijthijs.chillmate.domain.StdResultStatus
import com.bijthijs.chillmate.domain.Substance
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Port of ModelLogicTests.swift. */
class ModelLogicTest {

    // ── NightEntry (safety-critical) ─────────────────────────────────────────

    @Test
    fun `no-condom sex flags a PEP concern with a 72-hour deadline`() {
        val entry = NightEntry(hadSex = true, usedCondom = false, skippedNight = false)
        assertTrue(entry.suggestsPepConcern)
        assertTrue(entry.isTrackedEvent)
        assertEquals(72L * 60 * 60 * 1000, entry.pepDeadline - entry.startDate)
    }

    @Test
    fun `a skipped night is never a tracked event or a PEP concern`() {
        val entry = NightEntry(hadSex = true, usedCondom = false, skippedNight = true)
        assertFalse(entry.isTrackedEvent)
        assertFalse(entry.suggestsPepConcern)
    }

    @Test
    fun `protected non-penetrative sex does not raise a PEP concern`() {
        val entry = NightEntry(
            hadSex = true, usedCondom = true, wasPenetrated = false, skippedNight = false
        )
        assertFalse(entry.suggestsPepConcern)
    }

    // ── Drug timers ──────────────────────────────────────────────────────────

    @Test
    fun `effect progress runs 0 to 1 across the dose window clamped at the ends`() {
        val start = 1_000_000_000L
        val timer = DrugDoseTimerRecord(
            substanceName = Substance.MDMA.rawValue, startedAt = start, durationHours = 2.0
        )
        assertTrue(abs(timer.effectProgress(start) - 0.0) < 1e-9)
        assertTrue(abs(timer.effectProgress(start + 3_600_000) - 0.5) < 1e-9)
        assertTrue(abs(timer.effectProgress(timer.endsAt) - 1.0) < 1e-9)
        assertTrue(abs(timer.effectProgress(start + 10 * 3_600_000) - 1.0) < 1e-9)
    }

    @Test
    fun `redose nudge is active in the back half of the window but not after it ends`() {
        val start = 2_000_000_000L
        val timer = DrugDoseTimerRecord(
            substanceName = Substance.MDMA.rawValue, startedAt = start, durationHours = 2.0
        )
        assertFalse(timer.redoseNudgeIsActive(start))                     // progress 0
        assertTrue(timer.redoseNudgeIsActive(start + 3_600_000))          // progress 0.5
        assertFalse(timer.redoseNudgeIsActive(timer.endsAt + 60_000))     // already ended
    }

    // ── Safer session plan ───────────────────────────────────────────────────

    @Test
    fun `completed count tallies only the checklist booleans that are true`() {
        assertEquals(0, SaferSessionPlan().completedCount)
        val plan = SaferSessionPlan(
            sleepChecked = true, hydrationChecked = true, transportPlanned = true
        )
        assertEquals(3, plan.completedCount)
    }

    // ── STI test records (safety-critical) ───────────────────────────────────

    @Test
    fun `a positive in any site marks the record positive and results are due after 7 days`() {
        val test = StdTestRecord(testDate = 0L, genitalResult = StdResultStatus.POSITIVE.rawValue)
        assertTrue(test.hasPositiveResult)
        assertEquals(7L * 24 * 60 * 60 * 1000, test.resultsDueDate - test.testDate)
    }

    @Test
    fun `all-negative results are not flagged positive`() {
        val test = StdTestRecord(
            oralResult = StdResultStatus.NEGATIVE.rawValue,
            genitalResult = StdResultStatus.NEGATIVE.rawValue,
            analResult = StdResultStatus.NEGATIVE.rawValue
        )
        assertFalse(test.hasPositiveResult)
    }

    // ── Sleep mood ───────────────────────────────────────────────────────────

    @Test
    fun `sleep emoji reflects the hours slept`() {
        listOf(7.0 to "😊", 5.0 to "🙂", 3.0 to "🙁", 1.0 to "😢").forEach { (hours, emoji) ->
            assertEquals("$hours h", emoji, SleepMood(hours).emoji)
        }
    }

    // ── JSON list round-trips (Android storage format) ───────────────────────

    @Test
    fun `substance lists survive the JSON round-trip`() {
        val entry = NightEntry(substancesJson = encodeStringList(listOf("MDMA", "GHB")))
        assertEquals(listOf("MDMA", "GHB"), entry.substances)
        assertEquals(emptyList<String>(), NightEntry(substancesJson = "not json").substances)
    }
}
