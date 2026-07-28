package com.bijthijs.chillmate.domain

/**
 * Port of the iOS CombinationAssessment risk model (CareToolsView.swift): from
 * the selected substances, timing, and matched medication categories it derives
 * three named risk dimensions — serotonin, dehydration, and stimulant overload —
 * each a [RiskLevel] with a plain-language detail. Shown as three pills on the
 * combination-risk checker and stored on each saved check.
 */
class CombinationRiskAssessment(
    private val substances: List<Substance>,
    private val timing: CombinationTiming,
    private val medicationMatches: List<MedicationRiskMatch>
) {
    private val substanceSet: Set<Substance> = substances.toSet()

    private val serotonergicSubstances: List<Substance>
        get() = substances.filter {
            it in listOf(Substance.MDMA, Substance.THREE_MMC, Substance.COCAINE, Substance.PSYCHEDELICS)
        }

    private val stimulants: List<Substance>
        get() = substances.filter {
            it in listOf(Substance.MDMA, Substance.THREE_MMC, Substance.COCAINE)
        }

    private fun hasCategory(category: MedicationRiskCategory): Boolean =
        medicationMatches.any { it.category == category }

    val serotoninRisk: RiskLevel
        get() {
            if (hasCategory(MedicationRiskCategory.MAOI) && serotonergicSubstances.isNotEmpty()) return RiskLevel.HIGH
            if (hasCategory(MedicationRiskCategory.SEROTONERGIC) && serotonergicSubstances.size >= 2) return RiskLevel.HIGH
            if (hasCategory(MedicationRiskCategory.SEROTONERGIC) && serotonergicSubstances.isNotEmpty()) return RiskLevel.CAUTION
            return when {
                serotonergicSubstances.size >= 2 -> RiskLevel.HIGH
                serotonergicSubstances.isNotEmpty() -> RiskLevel.CAUTION
                else -> RiskLevel.LOWER
            }
        }

    val dehydrationRisk: RiskLevel
        get() {
            val stimulantLevel = if (stimulants.isEmpty()) RiskLevel.LOWER
            else if (timing == CombinationTiming.WITHIN_DAY) RiskLevel.CAUTION else RiskLevel.HIGH
            val alcoholLevel = if (substanceSet.contains(Substance.ALCOHOL)) RiskLevel.CAUTION else RiskLevel.LOWER
            val combinationLevel =
                if (substanceSet.contains(Substance.ALCOHOL) && stimulants.isNotEmpty()) RiskLevel.HIGH else RiskLevel.LOWER
            return RiskLevel.highest(stimulantLevel, alcoholLevel, combinationLevel)
        }

    val stimulantOverloadRisk: RiskLevel
        get() {
            val medStimulant = if (hasCategory(MedicationRiskCategory.STIMULANT_MEDICATION)) 1 else 0
            val total = stimulants.size + medStimulant
            return when {
                total >= 2 -> RiskLevel.HIGH
                total == 1 -> if (timing == CombinationTiming.SAME_SESSION) RiskLevel.CAUTION else RiskLevel.LOWER
                else -> RiskLevel.LOWER
            }
        }

    val serotoninDetail: String
        get() = when (serotoninRisk) {
            RiskLevel.HIGH -> "You've selected a medication or substance mix that can affect serotonin, a brain chemical involved in mood and body function. Signs to watch for: confusion, fever, agitation, shaking, sweating, or diarrhea. Get help if these appear."
            RiskLevel.CAUTION -> "One of your selections can affect serotonin levels. Risk can increase with repeated use, heat, dehydration, or other medication."
            RiskLevel.LOWER -> "No known serotonin-related combination is selected."
        }

    val dehydrationDetail: String
        get() = when (dehydrationRisk) {
            RiskLevel.HIGH -> "Stimulants, alcohol, heat, dancing, and long sessions can push dehydration and overheating risk up."
            RiskLevel.CAUTION -> "Hydration and cooling matter, especially if sleep, food, or breaks have been limited."
            RiskLevel.LOWER -> "No strong dehydration pattern is selected, but check water, food, temperature, and rest."
        }

    val stimulantDetail: String
        get() = when (stimulantOverloadRisk) {
            RiskLevel.HIGH -> "More than one stimulant pattern is selected, including possible prescribed stimulant medication. Heart rate, anxiety, jaw tension, overheating, and pressure to continue can stack."
            RiskLevel.CAUTION -> "A stimulant is selected in the current timing window. Pause, rest, and give your body time."
            RiskLevel.LOWER -> "No obvious stimulant stacking is selected."
        }
}
