package com.bijthijs.chillmate

import com.bijthijs.chillmate.domain.Substance
import com.bijthijs.chillmate.domain.SubstanceInteraction
import com.bijthijs.chillmate.domain.SubstanceInteractionChecker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Port of SubstanceInteractionsTests.swift — safety-critical behavior. */
class SubstanceInteractionsTest {

    @Test
    fun `a combination only warns when every substance in it is present`() {
        // GHB + alcohol is a known critical pair; GHB on its own must not warn.
        assertTrue(SubstanceInteractionChecker.warnings(setOf(Substance.GHB)).isEmpty())
        assertTrue(SubstanceInteractionChecker.warnings(emptySet()).isEmpty())
        assertTrue(
            SubstanceInteractionChecker.warnings(setOf(Substance.GHB, Substance.ALCOHOL)).isNotEmpty()
        )
    }

    @Test
    fun `known pairs surface at the documented severity`() {
        val cases = listOf(
            setOf(Substance.GHB, Substance.ALCOHOL) to SubstanceInteraction.Level.CRITICAL,
            setOf(Substance.GBL, Substance.ALCOHOL) to SubstanceInteraction.Level.CRITICAL,
            setOf(Substance.POPPERS, Substance.VIAGRA) to SubstanceInteraction.Level.CRITICAL,
            setOf(Substance.POPPERS, Substance.KAMAGRA) to SubstanceInteraction.Level.CRITICAL,
            setOf(Substance.COCAINE, Substance.MDMA) to SubstanceInteraction.Level.SERIOUS,
            setOf(Substance.ALCOHOL, Substance.KETAMINE) to SubstanceInteraction.Level.SERIOUS,
            setOf(Substance.GHB, Substance.COCAINE) to SubstanceInteraction.Level.CAUTION
        )
        cases.forEach { (combo, expected) ->
            val match = SubstanceInteractionChecker.warnings(combo)
                .firstOrNull { it.substances == combo }
            assertNotNull("Expected a warning whose substances are exactly $combo", match)
            assertEquals("$combo severity", expected, match!!.level)
        }
    }

    @Test
    fun `warnings are ordered most-severe first`() {
        // This set triggers both a critical (GHB+alcohol) and a caution (GHB+cocaine).
        val levels = SubstanceInteractionChecker
            .warnings(setOf(Substance.GHB, Substance.ALCOHOL, Substance.COCAINE))
            .map { it.level }
        assertTrue(levels.size >= 2)
        assertEquals(levels.sortedByDescending { it.rank }, levels)
    }

    @Test
    fun `severity ordering is critical over serious over caution`() {
        assertTrue(SubstanceInteraction.Level.CAUTION.rank < SubstanceInteraction.Level.SERIOUS.rank)
        assertTrue(SubstanceInteraction.Level.SERIOUS.rank < SubstanceInteraction.Level.CRITICAL.rank)
    }
}
