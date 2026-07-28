package com.bijthijs.chillmate

import com.bijthijs.chillmate.domain.MedicationRiskCategory
import com.bijthijs.chillmate.domain.MedicationRiskDatabase
import com.bijthijs.chillmate.domain.MedicationSuggestionDatabase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MedicationRiskTest {

    @Test
    fun `known medication names map to their risk categories`() {
        val cases = listOf(
            "sertraline 50mg" to MedicationRiskCategory.SEROTONERGIC,
            "I take Tramadol sometimes" to MedicationRiskCategory.OPIOID,
            "diazepam before flights" to MedicationRiskCategory.SEDATIVE,
            "isosorbide mononitrate" to MedicationRiskCategory.NITRATE_LIKE,
            "tamsulosin" to MedicationRiskCategory.ALPHA_BLOCKER,
            "Ritalin in the morning" to MedicationRiskCategory.STIMULANT_MEDICATION,
            "boosted with ritonavir" to MedicationRiskCategory.RITONAVIR_BOOSTER
        )
        cases.forEach { (text, category) ->
            val matches = MedicationRiskDatabase.matches(text)
            assertTrue("'$text' should match $category", matches.any { it.category == category })
        }
    }

    @Test
    fun `matching is word-bounded and ignores case and punctuation`() {
        // "concertati" must not match the "concerta" alias.
        assertTrue(MedicationRiskDatabase.matches("concertati").isEmpty())
        assertTrue(MedicationRiskDatabase.matches("CONCERTA, daily").isNotEmpty())
        assertTrue(MedicationRiskDatabase.matches("").isEmpty())
        assertTrue(MedicationRiskDatabase.matches("vitamin d and magnesium").isEmpty())
    }

    @Test
    fun `tramadol is both serotonergic and an opioid`() {
        val categories = MedicationRiskDatabase.matches("tramadol").map { it.category }.toSet()
        assertTrue(categories.contains(MedicationRiskCategory.SEROTONERGIC))
        assertTrue(categories.contains(MedicationRiskCategory.OPIOID))
    }

    @Test
    fun `suggestions require two characters, prefer saved meds, and cap at six`() {
        assertTrue(MedicationSuggestionDatabase.suggestions("s", emptyList()).isEmpty())

        val withSaved = MedicationSuggestionDatabase.suggestions("sert", listOf("Sertraline"))
        assertEquals("Sertraline", withSaved.first().name)

        val many = MedicationSuggestionDatabase.suggestions("a", emptyList())
        assertTrue(many.size <= 6)
        val broad = MedicationSuggestionDatabase.suggestions("in", emptyList())
        assertTrue(broad.size <= 6)
    }
}
