package com.bijthijs.chillmate.domain

import androidx.compose.ui.graphics.Color
import com.bijthijs.chillmate.ui.theme.ChillColors

/**
 * Port of Substance.swift. `rawValue` is the stable storage key, exactly as on iOS,
 * so entries logged on either platform describe the same substance.
 */
enum class Substance(val rawValue: String) {
    CANNABIS("Cannabis"),
    ALCOHOL("Alcohol"),
    MDMA("MDMA"),
    THREE_MMC("3MMC"),
    KETAMINE("Ketamine"),
    GHB("GHB"),
    GBL("GBL"),
    COCAINE("Cocaine"),
    POPPERS("Poppers"),
    KAMAGRA("Kamagra"),
    VIAGRA("Viagra"),
    PSYCHEDELICS("Psychedelics"),
    UNKNOWN("Unknown"),
    OTHER("Other");

    companion object {
        fun fromRaw(raw: String): Substance? = entries.firstOrNull { it.rawValue == raw }

        /**
         * Country driving the reference links (iOS reads the same "country"
         * default). Synced from prefs by RootScreen so non-Dutch users get
         * their national drug-information service instead of Drugsinfo.nl.
         */
        var referenceCountry: String = "Netherlands"
    }

    val tint: Color
        get() = when (this) {
            CANNABIS, MDMA, GBL, POPPERS -> ChillColors.mint
            ALCOHOL -> ChillColors.orange
            THREE_MMC -> ChillColors.red
            KETAMINE -> ChillColors.primary
            GHB, COCAINE, KAMAGRA -> ChillColors.secondaryBlue
            VIAGRA, PSYCHEDELICS -> ChillColors.indigo
            UNKNOWN -> ChillColors.gray
            OTHER -> ChillColors.teal
        }

    /** Typical effect window in hours (lower..upper). */
    val effectWindow: ClosedFloatingPointRange<Double>
        get() = when (this) {
            CANNABIS -> 2.0..6.0
            ALCOHOL -> 1.0..6.0
            MDMA -> 3.0..6.0
            THREE_MMC -> 2.0..4.0
            KETAMINE -> 1.0..2.0
            GHB, GBL -> 1.5..3.0
            COCAINE -> 0.5..1.5
            POPPERS -> 0.05..0.2
            KAMAGRA, VIAGRA -> 4.0..6.0
            PSYCHEDELICS -> 6.0..12.0
            UNKNOWN, OTHER -> 1.0..4.0
        }

    val defaultTimerHours: Double
        get() = (effectWindow.start + effectWindow.endInclusive) / 2

    fun adjustedTimerHours(weightKg: Double, heightCm: Double): Double {
        val defaultWeight = 75.0
        val defaultHeight = 175.0
        val safeWeight = weightKg.coerceIn(35.0, 180.0)
        val safeHeight = heightCm.coerceIn(130.0, 220.0)
        val bodyFactor = (safeWeight / defaultWeight) * 0.75 + (safeHeight / defaultHeight) * 0.25
        val adjusted = defaultTimerHours * bodyFactor.coerceIn(0.72, 1.28)
        return adjusted.coerceIn(effectWindow.start, effectWindow.endInclusive)
    }

    val durationLabel: String
        get() {
            fun fmt(v: Double) = if (v % 1.0 == 0.0) v.toInt().toString() else v.toString().trimEnd('0').trimEnd('.')
            return "${fmt(effectWindow.start)}-${fmt(effectWindow.endInclusive)} h"
        }

    val informationSummary: String
        get() = when (this) {
            CANNABIS -> "Can affect memory, coordination, anxiety, and sleep. Effects vary strongly by route and strength."
            ALCOHOL -> "Can lower boundaries and coordination. Mixing with sedatives, GHB/GBL, or other depressants can be dangerous."
            MDMA -> "Stimulant/empathogen effects can include warmth, jaw tension, overheating, and a next-day dip."
            THREE_MMC -> "A stimulant cathinone. Can raise heart rate, reduce sleep, and make it harder to pause."
            KETAMINE -> "Dissociative effects can affect balance, memory, and consent clarity."
            GHB -> "Effects can become unpredictable quickly. Mixing with alcohol or sedatives can cause unconsciousness or breathing problems."
            GBL -> "Converts to GHB in the body and carries similar risks, especially with alcohol or sedatives."
            COCAINE -> "Stimulant effects can strain the heart, reduce sleep, and increase impulsive decisions."
            POPPERS -> "Short-acting vasodilator. Avoid with erectile dysfunction medication because blood pressure can drop sharply."
            KAMAGRA -> "Often contains sildenafil. Avoid with poppers or nitrates because blood pressure can drop dangerously."
            VIAGRA -> "Sildenafil for erections. Avoid with poppers or nitrates because blood pressure can drop dangerously."
            PSYCHEDELICS -> "Can strongly change perception and emotions. Setting, support, and mental state matter."
            UNKNOWN -> "Unknown substances are harder to predict. Avoid mixing and seek help if something feels wrong."
            OTHER -> "Use this only for private reflection when something is not listed."
        }

    val mainRisks: List<String>
        get() = when (this) {
            CANNABIS -> listOf("Anxiety or paranoia", "Memory and coordination changes", "Stronger effects with edibles or high-potency products")
            ALCOHOL -> listOf("Lowered inhibition", "Vomiting or injury risk", "Breathing risk when mixed with depressants")
            MDMA -> listOf("Overheating and dehydration", "Jaw tension and high heart rate", "Next-day low mood or sleep disruption")
            THREE_MMC -> listOf("Strong urge to continue", "High heart rate and anxiety", "Sleep loss and low mood afterwards")
            KETAMINE -> listOf("Dissociation and falls", "Memory gaps", "Consent clarity can be affected")
            GHB, GBL -> listOf("Unconsciousness can happen quickly", "Breathing problems when mixed", "Harder to judge safety and consent")
            COCAINE -> listOf("Heart strain", "Anxiety or agitation", "Sleep loss and impulsive decisions")
            POPPERS -> listOf("Blood pressure drop", "Dizziness or fainting", "Higher risk with erectile medication")
            KAMAGRA, VIAGRA -> listOf("Blood pressure effects", "Headache or dizziness", "Dangerous with poppers or nitrates")
            PSYCHEDELICS -> listOf("Strong emotional shifts", "Panic or confusion", "Long duration and setting sensitivity")
            UNKNOWN -> listOf("Unknown strength", "Unknown contents", "Higher risk when mixed")
            OTHER -> listOf("Unknown risk profile", "Timing and amount may be uncertain", "Avoid mixing unknown substances")
        }

    val mixingRisks: List<String>
        get() = when (this) {
            GHB, GBL -> listOf("Avoid alcohol, benzodiazepines, opioids, ketamine, and other sedatives.")
            POPPERS -> listOf("Avoid Viagra, Kamagra, sildenafil, nitrates, nicorandil, or riociguat.")
            KAMAGRA, VIAGRA -> listOf("Avoid poppers and nitrate-like medication because blood pressure can drop sharply.")
            MDMA, THREE_MMC, COCAINE -> listOf("Avoid stacking stimulants and be careful with serotonergic medication or MAOIs.")
            ALCOHOL -> listOf("Avoid GHB/GBL, benzodiazepines, opioids, ketamine, and heavy stimulant use.")
            KETAMINE -> listOf("Avoid depressant stacks and settings where falls, water, stairs, or consent confusion are likely.")
            else -> listOf("Avoid unknown mixes, pressure to continue, and combining with medication without professional advice.")
        }

    val seekHelpSigns: List<String>
        get() = listOf(
            "Chest pain, seizure, fainting, or cannot be woken",
            "Blue lips, slow breathing, overheating, or severe confusion",
            "Severe panic, hallucinations, or feeling unsafe with people nearby"
        )

    val referenceLabel: String
        get() = when (this) {
            UNKNOWN, OTHER -> "No source"
            // ED medication: always a sildenafil reference, never a recreational-drug service.
            KAMAGRA, VIAGRA -> "Apotheek.nl sildenafil"
            else -> when (referenceCountry) {
                "United Kingdom" -> "Talk to FRANK"
                "Germany" -> "drugcom.de"
                "France" -> "Drogues Info Service"
                "Spain" -> "Energy Control"
                "United States" -> "DanceSafe"
                "Ireland" -> "Drugs.ie"
                "Australia" -> "Alcohol and Drug Foundation"
                else -> "Drugsinfo.nl"
            }
        }

    val referenceUrl: String?
        get() = when (this) {
            UNKNOWN, OTHER -> null
            // ED medication: always a sildenafil reference, never a recreational-drug service.
            KAMAGRA, VIAGRA -> "https://www.apotheek.nl/medicijnen/sildenafil"
            else -> when (referenceCountry) {
                // Non-Dutch regions get their national service's stable landing
                // page rather than a Dutch page or a fragile per-drug deep link.
                "United Kingdom" -> "https://www.talktofrank.com/drugs-a-z"
                "Germany" -> "https://www.drugcom.de/drogenlexikon/"
                "France" -> "https://www.drogues-info-service.fr/"
                "Spain" -> "https://energycontrol.org/"
                "United States" -> "https://dancesafe.org/drug-information/"
                "Ireland" -> "https://www.drugs.ie/drugtypes/"
                "Australia" -> "https://adf.org.au/drug-facts/"
                else -> when (this) {
                    CANNABIS -> "https://www.drugsinfo.nl/cannabis"
                    ALCOHOL -> "https://www.drugsinfo.nl/alcohol"
                    MDMA -> "https://www.drugsinfo.nl/xtc"
                    THREE_MMC -> "https://www.drugsinfo.nl/3-mmc"
                    KETAMINE -> "https://www.drugsinfo.nl/ketamine"
                    GHB -> "https://www.drugsinfo.nl/ghb"
                    GBL -> "https://www.drugsinfo.nl/gbl"
                    COCAINE -> "https://www.drugsinfo.nl/cocaine"
                    POPPERS -> "https://www.drugsinfo.nl/poppers"
                    PSYCHEDELICS -> "https://www.drugsinfo.nl/lsd"
                    else -> null
                }
            }
        }
}
