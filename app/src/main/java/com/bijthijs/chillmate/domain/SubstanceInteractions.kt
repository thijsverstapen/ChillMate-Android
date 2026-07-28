package com.bijthijs.chillmate.domain

import androidx.compose.ui.graphics.Color
import com.bijthijs.chillmate.ui.theme.ChillColors

/** Port of SubstanceInteractions.swift: pairwise combination warnings. */
data class SubstanceInteraction(
    val substances: Set<Substance>,
    val level: Level,
    val warning: String
) {
    enum class Level(val rank: Int, val label: String) {
        CAUTION(1, "Worth noting"),
        SERIOUS(2, "Significant risk"),
        CRITICAL(3, "High-risk combination");

        val color: Color
            get() = when (this) {
                CAUTION -> ChillColors.yellow
                SERIOUS -> ChillColors.orange
                CRITICAL -> ChillColors.red
            }
    }
}

object SubstanceInteractionChecker {
    private val interactions = listOf(
        SubstanceInteraction(
            setOf(Substance.GHB, Substance.ALCOHOL), SubstanceInteraction.Level.CRITICAL,
            "GHB and alcohol together strongly increase the risk of unconsciousness and breathing problems. This combination has caused deaths. Seek immediate help if someone cannot be woken."
        ),
        SubstanceInteraction(
            setOf(Substance.GBL, Substance.ALCOHOL), SubstanceInteraction.Level.CRITICAL,
            "GBL converts to GHB in the body. Combined with alcohol, the risk of losing consciousness or stopping breathing rises sharply. This is a life-threatening combination."
        ),
        SubstanceInteraction(
            setOf(Substance.GHB, Substance.GBL), SubstanceInteraction.Level.CRITICAL,
            "GHB and GBL are effectively the same substance. Combining them stacks the dose unpredictably and can cause sudden unconsciousness."
        ),
        SubstanceInteraction(
            setOf(Substance.POPPERS, Substance.KAMAGRA), SubstanceInteraction.Level.CRITICAL,
            "Poppers and Kamagra together can cause a sudden, dangerous drop in blood pressure. This can lead to fainting, stroke, or cardiac arrest. Do not combine these."
        ),
        SubstanceInteraction(
            setOf(Substance.POPPERS, Substance.VIAGRA), SubstanceInteraction.Level.CRITICAL,
            "Poppers and Viagra together can cause a dangerous blood pressure drop. This is a high-risk combination. Avoid it."
        ),
        SubstanceInteraction(
            setOf(Substance.GHB, Substance.KETAMINE), SubstanceInteraction.Level.SERIOUS,
            "GHB and ketamine combine depressant and dissociative effects. This increases the risk of losing the ability to respond to problems around you."
        ),
        SubstanceInteraction(
            setOf(Substance.GBL, Substance.KETAMINE), SubstanceInteraction.Level.SERIOUS,
            "GBL and ketamine together carry a higher risk of losing control and difficulty getting help."
        ),
        SubstanceInteraction(
            setOf(Substance.ALCOHOL, Substance.KETAMINE), SubstanceInteraction.Level.SERIOUS,
            "Alcohol and ketamine together combine depressant effects and can cause deeper disorientation and breathing problems."
        ),
        SubstanceInteraction(
            setOf(Substance.COCAINE, Substance.MDMA), SubstanceInteraction.Level.SERIOUS,
            "Cocaine and MDMA both strain the heart. Combined, the risk of irregular heartbeat and overheating is significantly higher."
        ),
        SubstanceInteraction(
            setOf(Substance.COCAINE, Substance.THREE_MMC), SubstanceInteraction.Level.SERIOUS,
            "Cocaine and 3-MMC together stack stimulant effects on the heart and raise the risk of cardiac problems and anxiety."
        ),
        SubstanceInteraction(
            setOf(Substance.MDMA, Substance.THREE_MMC), SubstanceInteraction.Level.SERIOUS,
            "MDMA and 3-MMC together increase stimulant and serotonergic load. The combination raises heart rate, temperature, and the chance of a difficult crash."
        ),
        SubstanceInteraction(
            setOf(Substance.GHB, Substance.COCAINE), SubstanceInteraction.Level.CAUTION,
            "Stimulants can mask GHB effects, making it harder to notice when a dose is too high. This increases the risk of accidental overdose."
        ),
        SubstanceInteraction(
            setOf(Substance.GBL, Substance.COCAINE), SubstanceInteraction.Level.CAUTION,
            "Stimulants can mask GBL effects, making it harder to notice when a dose is too high."
        ),
    )

    fun warnings(selected: Set<Substance>): List<SubstanceInteraction> =
        interactions
            .filter { selected.containsAll(it.substances) }
            .sortedByDescending { it.level.rank }
}
