package com.bijthijs.chillmate.domain

import androidx.compose.ui.graphics.Color
import com.bijthijs.chillmate.ui.theme.ChillColors

/**
 * String-backed enums ported 1:1 from the iOS models. Raw values are the stable
 * storage keys shared with the iOS app; display strings stay in English for v1.
 */

interface RawEnum {
    val rawValue: String
}

inline fun <reified T> fromRaw(raw: String): T? where T : Enum<T>, T : RawEnum =
    enumValues<T>().firstOrNull { it.rawValue == raw }

enum class ChillTrigger(override val rawValue: String) : RawEnum {
    HORNY("Horny"), LONELY("Lonely"), INVITED("Invited"), APP_DATE("App date"),
    PARTY("Party"), STRESS("Stress"), IMPULSIVE("Impulsive"), PLANNED("Planned"),
    DEPRESSED("Depressed"), NUMB("Numb"), ANXIOUS("Anxious"), GRIEF("Grief"),
    TRAUMA("Trauma"), HEARTBREAK("Heartbreak"), CELEBRATION("Celebration"),
    SOCIAL_PRESSURE("Social pressure"), BOREDOM("Boredom")
}

enum class ChangeReason(override val rawValue: String) : RawEnum {
    STRESS("Stress"), BREAKUP("Breakup"), WORK_PRESSURE("Work pressure"),
    LONELINESS("Loneliness"), MONEY("Money"), HOUSING("Housing"), CONFLICT("Conflict"),
    BOREDOM("Boredom"), DEPRESSION("Depression"), ANXIETY("Anxiety"),
    BEREAVEMENT("Bereavement"), TRAUMA("Trauma"), RELATIONSHIP("Relationship"),
    HEALTH("Health"), MEDICATION("Medication change")
}

enum class AftercareMood(override val rawValue: String, val emoji: String) : RawEnum {
    GROUNDED("Grounded", "🙂"),
    OKAY("Okay", "😌"),
    TENDER("Tender", "🥹"),
    ANXIOUS("Anxious", "😟"),
    LOW("Low", "😔"),
    OVERWHELMED("Overwhelmed", "😣")
}

enum class AftercareSymptom(override val rawValue: String, val likelyCause: String) : RawEnum {
    ANXIOUS("Anxious", "alcohol rebound, stimulant comedown, lack of sleep, or feeling overstimulated"),
    DEPRESSED("Depressed", "serotonin dip, sleep debt, alcohol rebound, or emotional overload"),
    NUMB("Numb", "dissociation, exhaustion, emotional shutdown, or a delayed stress response"),
    EXHAUSTED("Exhausted", "sleep deprivation, dehydration, low food intake, or a long stimulant window"),
    OVERSTIMULATED("Overstimulated", "stimulant overload, too little rest, dehydration, or intense sensory input"),
    SHAKY("Shaky", "stimulants, low blood sugar, dehydration, anxiety, or alcohol rebound"),
    DISSOCIATED("Dissociated", "ketamine or other dissociatives, stress, sleep loss, or feeling unsafe")
}

enum class AdministrationRoute(override val rawValue: String, val displayName: String) : RawEnum {
    SNIFFED("Sniffed", "Nasal"),
    INJECTED("Injected", "Injection"),
    SWALLOWED("Swallowed", "Oral"),
    SMOKED("Smoked", "Inhaled")
}

enum class RedoseDecision(override val rawValue: String, val displayTitle: String) : RawEnum {
    UNDECIDED("Undecided", "Not answered"),
    REDOSED("Still redosed", "Logged more"),
    AVOIDED("Did not redose", "Paused or stopped")
}

enum class StdResultStatus(override val rawValue: String) : RawEnum {
    PENDING("Pending"), NEGATIVE("Negative"), POSITIVE("Positive"), INCONCLUSIVE("Inconclusive")
}

enum class CombinationTiming(override val rawValue: String, val displayName: String) : RawEnum {
    SAME_SESSION("Same session", "Same session"),
    WITHIN_SIX_HOURS("6 h", "Within 6 h"),
    WITHIN_DAY("24 h", "Within 24 h")
}

enum class ProfileSex(override val rawValue: String) : RawEnum {
    PREFER_NOT_TO_SAY("Prefer not to say"), MALE("Male"), FEMALE("Female"),
    NON_BINARY("Non-binary"), OTHER("Other")
}

enum class SexualOrientation(override val rawValue: String) : RawEnum {
    PREFER_NOT_TO_SAY("Prefer not to say"), GAY("Gay"), BISEXUAL("Bisexual"),
    STRAIGHT("Straight"), QUEER("Queer"), QUESTIONING("Questioning"), OTHER("Other")
}

enum class SexualRole(override val rawValue: String) : RawEnum {
    PREFER_NOT_TO_SAY("Prefer not to say"), TOP("Top"), VERSATILE("Versatile"),
    BOTTOM("Bottom"), SIDE("Side"), NOT_APPLICABLE("Not applicable")
}

enum class PrepSchedule(override val rawValue: String) : RawEnum {
    DAILY("Daily"), AROUND_SEX("Around sex")
}

/** Common STIs offered when recording a positive test result. */
val KNOWN_STIS = listOf(
    "Chlamydia", "Gonorrhea", "Syphilis", "HIV", "Hepatitis B", "Hepatitis C",
    "Herpes", "HPV", "Mycoplasma genitalium", "Trichomoniasis"
)

data class SleepMood(val hours: Double) {
    val emoji: String
        get() = when {
            hours >= 6 -> "😊"
            hours >= 4 -> "🙂"
            hours >= 2 -> "🙁"
            hours >= 0 -> "😢"
            else -> "😐"
        }

    val label: String
        get() = when {
            hours >= 6 -> "Rested"
            hours >= 4 -> "Some sleep"
            hours >= 2 -> "Low sleep"
            hours >= 0 -> "Very little sleep"
            else -> "Sleep"
        }
}

enum class RiskLevel(val label: String) {
    LOWER("No known"),
    CAUTION("Caution"),
    HIGH("High");

    val tint: Color
        get() = when (this) {
            LOWER -> ChillColors.mint
            CAUTION -> ChillColors.orange
            HIGH -> ChillColors.red
        }

    val severity: Int get() = ordinal

    companion object {
        fun fromLabel(label: String): RiskLevel = entries.firstOrNull { it.label == label } ?: LOWER
        fun highest(vararg levels: RiskLevel): RiskLevel = levels.maxByOrNull { it.severity } ?: LOWER
    }
}
