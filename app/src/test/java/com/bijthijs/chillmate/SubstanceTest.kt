package com.bijthijs.chillmate

import com.bijthijs.chillmate.domain.Substance
import kotlin.math.abs
import org.junit.Assert.assertTrue
import org.junit.Test

/** Port of SubstanceTests.swift. */
class SubstanceTest {

    @Test
    fun `default timer is the midpoint of the effect window`() {
        Substance.entries.forEach { substance ->
            val expected = (substance.effectWindow.start + substance.effectWindow.endInclusive) / 2
            assertTrue(
                "$substance midpoint mismatch",
                abs(substance.defaultTimerHours - expected) < 1e-9
            )
        }
    }

    @Test
    fun `adjusted timer stays clamped inside the effect window for any body size`() {
        // Deliberately out-of-range inputs to exercise the weight/height clamps.
        val bodies = listOf(20.0 to 100.0, 300.0 to 260.0, 75.0 to 175.0)
        Substance.entries.forEach { substance ->
            bodies.forEach { (weight, height) ->
                val hours = substance.adjustedTimerHours(weight, height)
                assertTrue(
                    "$substance at ${weight}kg/${height}cm fell below its window",
                    hours >= substance.effectWindow.start - 1e-9
                )
                assertTrue(
                    "$substance at ${weight}kg/${height}cm exceeded its window",
                    hours <= substance.effectWindow.endInclusive + 1e-9
                )
            }
        }
    }
}
