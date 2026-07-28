package com.bijthijs.chillmate

import com.bijthijs.chillmate.domain.CombinationRiskAssessment
import com.bijthijs.chillmate.domain.CombinationTiming
import com.bijthijs.chillmate.domain.MedicationRiskCategory
import com.bijthijs.chillmate.domain.MedicationRiskMatch
import com.bijthijs.chillmate.domain.RiskLevel
import com.bijthijs.chillmate.domain.Substance
import org.junit.Assert.assertEquals
import org.junit.Test

/** Covers the three risk dimensions ported from the iOS CombinationAssessment. */
class CombinationRiskAssessmentTest {

    private fun match(cat: MedicationRiskCategory) = MedicationRiskMatch(cat, cat.label)

    @Test fun maoiWithSerotonergicSubstanceIsHigh() {
        val a = CombinationRiskAssessment(
            listOf(Substance.MDMA), CombinationTiming.SAME_SESSION,
            listOf(match(MedicationRiskCategory.MAOI))
        )
        assertEquals(RiskLevel.HIGH, a.serotoninRisk)
    }

    @Test fun twoSerotonergicSubstancesIsHigh() {
        val a = CombinationRiskAssessment(
            listOf(Substance.MDMA, Substance.COCAINE), CombinationTiming.SAME_SESSION, emptyList()
        )
        assertEquals(RiskLevel.HIGH, a.serotoninRisk)
    }

    @Test fun singleSerotonergicSubstanceIsCaution() {
        val a = CombinationRiskAssessment(
            listOf(Substance.MDMA), CombinationTiming.SAME_SESSION, emptyList()
        )
        assertEquals(RiskLevel.CAUTION, a.serotoninRisk)
    }

    @Test fun noSerotonergicIsLower() {
        val a = CombinationRiskAssessment(
            listOf(Substance.ALCOHOL), CombinationTiming.SAME_SESSION, emptyList()
        )
        assertEquals(RiskLevel.LOWER, a.serotoninRisk)
    }

    @Test fun alcoholPlusStimulantIsHighDehydration() {
        val a = CombinationRiskAssessment(
            listOf(Substance.ALCOHOL, Substance.MDMA), CombinationTiming.SAME_SESSION, emptyList()
        )
        assertEquals(RiskLevel.HIGH, a.dehydrationRisk)
    }

    @Test fun stimulantWithinDayIsCautionDehydration() {
        val a = CombinationRiskAssessment(
            listOf(Substance.COCAINE), CombinationTiming.WITHIN_DAY, emptyList()
        )
        assertEquals(RiskLevel.CAUTION, a.dehydrationRisk)
    }

    @Test fun twoStimulantsIsHighOverload() {
        val a = CombinationRiskAssessment(
            listOf(Substance.MDMA, Substance.COCAINE), CombinationTiming.SAME_SESSION, emptyList()
        )
        assertEquals(RiskLevel.HIGH, a.stimulantOverloadRisk)
    }

    @Test fun oneStimulantSameSessionIsCautionOverload() {
        val a = CombinationRiskAssessment(
            listOf(Substance.COCAINE), CombinationTiming.SAME_SESSION, emptyList()
        )
        assertEquals(RiskLevel.CAUTION, a.stimulantOverloadRisk)
    }

    @Test fun oneStimulantWithinDayIsLowerOverload() {
        val a = CombinationRiskAssessment(
            listOf(Substance.COCAINE), CombinationTiming.WITHIN_DAY, emptyList()
        )
        assertEquals(RiskLevel.LOWER, a.stimulantOverloadRisk)
    }

    @Test fun stimulantMedicationCountsTowardOverload() {
        val a = CombinationRiskAssessment(
            listOf(Substance.COCAINE), CombinationTiming.WITHIN_DAY,
            listOf(match(MedicationRiskCategory.STIMULANT_MEDICATION))
        )
        assertEquals(RiskLevel.HIGH, a.stimulantOverloadRisk)
    }

    @Test fun highestPicksMostSevere() {
        assertEquals(RiskLevel.HIGH, RiskLevel.highest(RiskLevel.LOWER, RiskLevel.HIGH, RiskLevel.CAUTION))
        assertEquals(RiskLevel.LOWER, RiskLevel.highest(RiskLevel.LOWER))
    }
}
