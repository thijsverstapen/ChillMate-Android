package com.bijthijs.chillmate.domain

/** Port of MedicationRiskData.swift: keyword matching for risky medication categories. */

data class MedicationRiskMatch(
    val category: MedicationRiskCategory,
    val matchedTerm: String
)

enum class MedicationRiskCategory(val label: String, val aliases: List<String>) {
    SEROTONERGIC(
        "Affects serotonin",
        listOf(
            "ssri", "snri", "tramadol", "lithium", "linezolid", "mirtazapine", "venlafaxine",
            "fluoxetine", "sertraline", "citalopram", "escitalopram", "paroxetine", "duloxetine",
            "vortioxetine", "dextromethorphan", "sumatriptan", "triptan", "st johns wort"
        )
    ),
    MAOI("MAOI", listOf("maoi", "phenelzine", "tranylcypromine", "moclobemide", "selegiline")),
    SEDATIVE(
        "Sedative",
        listOf(
            "benzodiazepine", "benzo", "diazepam", "alprazolam", "lorazepam", "oxazepam",
            "temazepam", "zolpidem", "zopiclone", "pregabalin", "gabapentin", "baclofen", "quetiapine"
        )
    ),
    OPIOID(
        "Opioid",
        listOf("opioid", "opiate", "oxycodone", "morphine", "fentanyl", "codeine", "methadone", "buprenorphine", "tramadol")
    ),
    NITRATE_LIKE(
        "Nitrate-like",
        listOf("nitrate", "nitroglycerin", "glyceryl trinitrate", "isosorbide", "mononitrate", "dinitrate", "nicorandil", "riociguat")
    ),
    ALPHA_BLOCKER(
        "Alpha blocker",
        listOf("alpha blocker", "tamsulosin", "doxazosin", "alfuzosin", "prazosin", "terazosin")
    ),
    STIMULANT_MEDICATION(
        "Stimulant medication",
        listOf(
            "methylphenidate", "ritalin", "concerta", "dexamfetamine", "dexamphetamine",
            "lisdexamfetamine", "vyvanse", "elvanse", "adderall", "modafinil", "bupropion"
        )
    ),
    RITONAVIR_BOOSTER("Ritonavir/cobicistat", listOf("ritonavir", "cobicistat"));
}

object MedicationRiskDatabase {
    fun matches(text: String): List<MedicationRiskMatch> {
        val normalizedText = normalized(text)
        if (normalizedText.isBlank()) return emptyList()

        val found = mutableListOf<MedicationRiskMatch>()
        for (category in MedicationRiskCategory.entries) {
            for (alias in category.aliases) {
                if (contains(normalized(alias), normalizedText)) {
                    found += MedicationRiskMatch(category, alias)
                    break
                }
            }
        }
        return found
    }

    private fun normalized(value: String): String =
        value.lowercase().replace(Regex("[^a-z0-9]+"), " ").trim()

    private fun contains(alias: String, text: String): Boolean =
        " $text ".contains(" $alias ")
}

data class MedicationSuggestion(
    val id: String,
    val name: String,
    val detail: String
)

object MedicationSuggestionDatabase {
    fun suggestions(query: String, savedMedicationNames: List<String>): List<MedicationSuggestion> {
        val normalizedQuery = normalized(query)
        if (normalizedQuery.length < 2) return emptyList()

        val suggestions = mutableListOf<MedicationSuggestion>()
        for (name in savedMedicationNames) {
            if (normalized(name).contains(normalizedQuery)) {
                suggestions += MedicationSuggestion("saved-$name", name, "From your profile")
            }
        }

        val knownNames = MedicationRiskCategory.entries
            .flatMap { it.aliases }
            .map { alias -> alias.split(" ").joinToString(" ") { w -> w.replaceFirstChar(Char::uppercase) } }
            .sorted()

        for (name in knownNames) {
            if (!normalized(name).contains(normalizedQuery)) continue
            if (suggestions.any { normalized(it.name) == normalized(name) }) continue
            suggestions += MedicationSuggestion("known-${normalized(name)}", name, "Common interaction category")
        }

        return suggestions.take(6)
    }

    private fun normalized(value: String): String =
        value.lowercase().replace(Regex("[^a-z0-9]+"), " ").trim()
}
