package com.bijthijs.chillmate.domain

import com.bijthijs.chillmate.data.NightEntry
import kotlin.math.ln
import kotlin.math.min

/**
 * 1:1 port of the iOS DailyRecoveryScore (DashboardView.swift).
 *
 * The score activates after the first substance-related log; until then it
 * shows a neutral 88 ("not active"). HRV comes from HealthKit on iOS; the
 * Android build has no health-platform access, so the HRV factor uses the
 * same neutral 5 points iOS assigns when no reading is available.
 */
class DailyRecoveryScore(entries: List<NightEntry>, recoveryStreakDays: Int) {

    data class Factor(val name: String, val caption: String)

    val isActive: Boolean
    val value: Int
    val label: String
    val emoji: String
    val factors: List<Factor>

    val displayValue: Int get() = if (isActive) value else 88

    init {
        var hasEverLoggedSubstances = false
        var latest: NightEntry? = null
        var latestDate = Long.MIN_VALUE

        for (entry in entries) {
            if (entry.skippedNight) continue
            if (entry.substances.isNotEmpty()) hasEverLoggedSubstances = true
            if (entry.date > latestDate) {
                latest = entry
                latestDate = entry.date
            }
        }

        if (!hasEverLoggedSubstances) {
            isActive = false
            value = 0
            label = "not active"
            emoji = "😄"
            factors = listOf(
                Factor("Daily score", "make a substance-related log to activate"),
                Factor("Sleep", "starts after activation"),
                Factor("Hydration", "starts after activation"),
                Factor("Food", "starts after activation"),
                Factor("Substances", "no substance use logged"),
                Factor("Streak", "$recoveryStreakDays d"),
                Factor("Symptoms", "starts after activation")
            )
        } else {
            val sleep = sleepPoints(latest)
            val hydration = if (latest?.aftercareDrankWater == true) 12 else 5
            val food = if (latest?.aftercareAteFood == true) 10 else 4
            val substance = substancePoints(latest)
            val anxiety = anxietyPoints(latest)
            val recovery = min(
                18.0,
                ln(maxOf(1, recoveryStreakDays).toDouble() + 1) / ln(30.0) * 18
            ).toInt()
            val symptoms = symptomPoints(latest)
            val hrv = 5 // no HRV source on Android — iOS neutral value

            isActive = true
            value = (sleep + hydration + food + substance + anxiety + recovery + symptoms + hrv)
                .coerceIn(0, 100)
            label = labelFor(value)
            emoji = emojiFor(value)
            factors = listOf(
                Factor(
                    "Sleep",
                    if (latest?.sleptYet == true)
                        "${NightEntry.formatHours(latest.sleepHours)} h" else "not logged"
                ),
                Factor("Hydration", if (latest?.aftercareDrankWater == true) "checked" else "unknown"),
                Factor("Food", if (latest?.aftercareAteFood == true) "checked" else "unknown"),
                Factor("Substances", if (latest?.substances?.isNotEmpty() == true) "logged" else "clear"),
                Factor("Anxiety", anxietyCaption(latest)),
                Factor("Streak", "$recoveryStreakDays d"),
                Factor(
                    "Symptoms",
                    latest?.aftercareSymptoms?.takeIf { it.isNotEmpty() }
                        ?.let { "${it.size} selected" } ?: "none"
                )
            )
        }
    }

    private fun sleepPoints(entry: NightEntry?): Int {
        if (entry == null || !entry.sleptYet) return 7
        return when {
            entry.sleepHours >= 7 -> 18
            entry.sleepHours >= 6 -> 16
            entry.sleepHours >= 4 -> 11
            entry.sleepHours >= 2 -> 6
            else -> 2
        }
    }

    private fun substancePoints(entry: NightEntry?): Int {
        if (entry == null) return 12
        if (entry.substances.isEmpty()) return 15
        return maxOf(2, 14 - entry.substances.size * 4)
    }

    private fun anxietyPoints(entry: NightEntry?): Int {
        if (entry == null) return 7
        val mood = fromRaw<AftercareMood>(entry.aftercareMood) ?: AftercareMood.OKAY
        if (entry.aftercareSymptoms.contains(AftercareSymptom.ANXIOUS) ||
            mood == AftercareMood.ANXIOUS || mood == AftercareMood.OVERWHELMED
        ) return 2
        if (mood == AftercareMood.LOW) return 4
        return 10
    }

    private fun symptomPoints(entry: NightEntry?): Int {
        if (entry == null) return 8
        return maxOf(0, 12 - entry.aftercareSymptoms.size * 2)
    }

    private fun anxietyCaption(entry: NightEntry?): String {
        if (entry == null) return "unknown"
        val mood = fromRaw<AftercareMood>(entry.aftercareMood) ?: AftercareMood.OKAY
        return if (entry.aftercareSymptoms.contains(AftercareSymptom.ANXIOUS)) "selected"
        else mood.rawValue.lowercase()
    }

    companion object {
        fun labelFor(value: Int): String = when {
            value < 35 -> "needs care"
            value < 60 -> "gentle pace"
            value < 80 -> "recovering"
            else -> "steady"
        }

        fun emojiFor(value: Int): String = when {
            value < 35 -> "😟"
            value < 60 -> "😐"
            value < 80 -> "🙂"
            else -> "😄"
        }
    }
}
