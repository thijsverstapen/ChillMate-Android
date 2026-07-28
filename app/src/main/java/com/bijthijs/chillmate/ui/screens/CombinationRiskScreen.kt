package com.bijthijs.chillmate.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.bijthijs.chillmate.ChillMateApplication
import com.bijthijs.chillmate.data.RiskCheckRecord
import com.bijthijs.chillmate.data.encodeStringList
import com.bijthijs.chillmate.domain.CombinationTiming
import com.bijthijs.chillmate.domain.MedicationRiskCategory
import com.bijthijs.chillmate.domain.MedicationRiskDatabase
import com.bijthijs.chillmate.domain.Substance
import com.bijthijs.chillmate.domain.SubstanceInteractionChecker
import com.bijthijs.chillmate.ui.ChipFlowRow
import com.bijthijs.chillmate.ui.ChillTextField
import com.bijthijs.chillmate.ui.PrimaryButton
import com.bijthijs.chillmate.ui.ScreenScaffold
import com.bijthijs.chillmate.ui.theme.ChillCard
import com.bijthijs.chillmate.ui.theme.ChillColors
import com.bijthijs.chillmate.ui.theme.SectionTitle
import com.bijthijs.chillmate.util.formatDateTime
import kotlinx.coroutines.launch

/**
 * Port of CombinationRiskCheckerView: substance-pair warnings plus keyword
 * matching of the user's medication against known risk categories.
 */
@Composable
fun CombinationRiskScreen(navController: NavController) {
    val app = LocalContext.current.applicationContext as ChillMateApplication
    val scope = rememberCoroutineScope()
    val profile by app.database.userProfileDao().observeProfile().collectAsState(initial = null)
    val recentChecks by app.database.riskCheckDao().observeRecent().collectAsState(initial = emptyList())

    var selected by remember { mutableStateOf(setOf<Substance>()) }
    var timing by remember { mutableStateOf(CombinationTiming.SAME_SESSION) }
    var medicationText by remember { mutableStateOf("") }

    val substanceWarnings = SubstanceInteractionChecker.warnings(selected)
    val medicationMatches = MedicationRiskDatabase.matches(medicationText)

    val medicationWarnings = buildList {
        val stimulantsSelected = selected.any {
            it in setOf(Substance.MDMA, Substance.THREE_MMC, Substance.COCAINE)
        }
        val depressantsSelected = selected.any {
            it in setOf(Substance.GHB, Substance.GBL, Substance.ALCOHOL, Substance.KETAMINE)
        }
        val erectionMedsSelected = selected.any { it in setOf(Substance.KAMAGRA, Substance.VIAGRA) }

        // Templates + translated category labels, so these translate too.
        val l10n = com.bijthijs.chillmate.ui.L10n
        medicationMatches.forEach { match ->
            val label = l10n.t(match.category.label)
            when (match.category) {
                MedicationRiskCategory.SEROTONERGIC, MedicationRiskCategory.MAOI ->
                    if (stimulantsSelected) add(
                        l10n.tf(
                            "%1\$s medication (%2\$s) with stimulants like MDMA or 3-MMC raises the risk of serotonin syndrome. This can be life-threatening.",
                            label, match.matchedTerm
                        )
                    )
                MedicationRiskCategory.SEDATIVE, MedicationRiskCategory.OPIOID ->
                    if (depressantsSelected) add(
                        l10n.tf(
                            "%1\$s medication (%2\$s) stacks with depressants like GHB/GBL, alcohol, or ketamine and raises the risk of unconsciousness and breathing problems.",
                            label, match.matchedTerm
                        )
                    )
                MedicationRiskCategory.NITRATE_LIKE, MedicationRiskCategory.ALPHA_BLOCKER ->
                    if (erectionMedsSelected || selected.contains(Substance.POPPERS)) add(
                        l10n.tf(
                            "%1\$s medication (%2\$s) with poppers or erection medication can cause a dangerous blood pressure drop.",
                            label, match.matchedTerm
                        )
                    )
                MedicationRiskCategory.STIMULANT_MEDICATION ->
                    if (stimulantsSelected) add(
                        l10n.tf(
                            "Stimulant medication (%1\$s) stacks with recreational stimulants and strains the heart.",
                            match.matchedTerm
                        )
                    )
                MedicationRiskCategory.RITONAVIR_BOOSTER ->
                    if (selected.isNotEmpty()) add(
                        l10n.tf(
                            "Ritonavir/cobicistat (%1\$s) boosts blood levels of many recreational substances. Effects can be much stronger and last longer than expected.",
                            match.matchedTerm
                        )
                    )
            }
        }
    }

    ScreenScaffold(
        title = "Combination risk",
        subtitle = "Check a mix before it happens.",
        onBack = { navController.popBackStack() }
    ) {
        SectionTitle("Substances")
        ChipFlowRow(
            options = Substance.entries.map { it.rawValue },
            isSelected = { raw -> selected.any { it.rawValue == raw } },
            onToggle = { raw ->
                val substance = Substance.fromRaw(raw) ?: return@ChipFlowRow
                selected = if (selected.contains(substance)) selected - substance else selected + substance
            }
        )

        SectionTitle("Within what time frame?")
        ChipFlowRow(
            options = CombinationTiming.entries.map { it.displayName },
            isSelected = { timing.displayName == it },
            onToggle = { name -> timing = CombinationTiming.entries.first { it.displayName == name } },
            tint = ChillColors.secondaryBlue
        )

        SectionTitle("Your medication")
        ChillTextField(
            medicationText,
            { medicationText = it },
            "e.g. sertraline, tamsulosin… (optional)"
        )
        val meds = profile?.medications.orEmpty()
        if (meds.isNotEmpty() && medicationText.isBlank()) {
            Text(
                "From your profile: ${meds.joinToString { it.name }}",
                color = ChillColors.tertiaryText,
                fontSize = 12.sp
            )
            PrimaryButton("Use my saved medication", tint = ChillColors.surfaceDark, onClick = {
                medicationText = meds.joinToString(", ") { it.name }
            })
        }

        if (selected.isNotEmpty()) {
            SectionTitle("Result")
            if (substanceWarnings.isEmpty() && medicationWarnings.isEmpty()) {
                ChillCard(tint = ChillColors.mint.copy(alpha = 0.10f)) {
                    Text("No known high-risk combination found", color = ChillColors.mint, fontWeight = FontWeight.Bold)
                    Text(
                        "No known interaction is not the same as safe. Doses, sleep, and your own body still matter. " +
                            "When in doubt, wait longer and use less.",
                        color = ChillColors.secondaryText,
                        fontSize = 13.sp
                    )
                }
            }
            substanceWarnings.forEach { warning ->
                ChillCard(tint = warning.level.color.copy(alpha = 0.12f)) {
                    Text(com.bijthijs.chillmate.ui.L10n.t(warning.level.label), color = warning.level.color, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    Text(com.bijthijs.chillmate.ui.L10n.t(warning.warning), color = ChillColors.secondaryText, fontSize = 13.sp)
                }
            }
            medicationWarnings.forEach { warning ->
                ChillCard(tint = ChillColors.iconOrange.copy(alpha = 0.12f)) {
                    Text(com.bijthijs.chillmate.ui.L10n.t("Medication interaction"), color = ChillColors.iconOrange, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    Text(warning, color = ChillColors.secondaryText, fontSize = 13.sp)
                }
            }

            // Three named risk dimensions (iOS RiskAssessment): serotonin,
            // dehydration, stimulant overload — each a level with a detail line.
            val assessment = remember(selected, timing, medicationText) {
                com.bijthijs.chillmate.domain.CombinationRiskAssessment(
                    selected.toList(), timing,
                    com.bijthijs.chillmate.domain.MedicationRiskDatabase.matches(medicationText)
                )
            }
            SectionTitle("Risk dimensions")
            RiskDimensionRow("Serotonin syndrome", assessment.serotoninRisk, assessment.serotoninDetail)
            RiskDimensionRow("Dehydration", assessment.dehydrationRisk, assessment.dehydrationDetail)
            RiskDimensionRow("Stimulant overload", assessment.stimulantOverloadRisk, assessment.stimulantDetail)

            PrimaryButton("Save this check", onClick = {
                val record = RiskCheckRecord(
                    medicationText = medicationText.trim(),
                    timing = timing.rawValue,
                    substanceNamesJson = encodeStringList(selected.map { it.rawValue }),
                    warningsJson = encodeStringList(
                        substanceWarnings.map { it.warning } + medicationWarnings
                    ),
                    serotoninLevel = assessment.serotoninRisk.label,
                    dehydrationLevel = assessment.dehydrationRisk.label,
                    stimulantLevel = assessment.stimulantOverloadRisk.label
                )
                scope.launch { app.database.riskCheckDao().upsert(record) }
            })
        }

        if (recentChecks.isNotEmpty()) {
            SectionTitle("Earlier checks")
            recentChecks.take(5).forEach { check ->
                ChillCard {
                    Text(
                        check.substanceNames.joinToString(" + "),
                        color = ChillColors.text,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp
                    )
                    Text(formatDateTime(check.createdAt), color = ChillColors.tertiaryText, fontSize = 11.sp)
                    Text(
                        if (check.warnings.isEmpty()) "No known high-risk combination"
                        else "${check.warnings.size} warning(s)",
                        color = if (check.warnings.isEmpty()) ChillColors.mint else ChillColors.iconOrange,
                        fontSize = 12.sp
                    )
                    // Three risk-dimension pills (blank on records saved before v4).
                    if (check.serotoninLevel.isNotBlank()) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            RiskPill("Serotonin", check.serotoninLevel)
                            RiskPill("Hydration", check.dehydrationLevel)
                            RiskPill("Stimulant", check.stimulantLevel)
                        }
                    }
                }
            }
        }
    }
}

/** A live risk-dimension line: title, level chip, and a plain-language detail. */
@Composable
private fun RiskDimensionRow(title: String, level: com.bijthijs.chillmate.domain.RiskLevel, detail: String) {
    ChillCard(tint = level.tint.copy(alpha = 0.10f)) {
        Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            Text(
                com.bijthijs.chillmate.ui.L10n.t(title),
                color = ChillColors.text,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
                modifier = Modifier.weight(1f)
            )
            Text(
                com.bijthijs.chillmate.ui.L10n.t(level.label),
                color = level.tint,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp
            )
        }
        Text(com.bijthijs.chillmate.ui.L10n.t(detail), color = ChillColors.secondaryText, fontSize = 12.sp)
    }
}

/** Compact label:value chip shown on a saved check card. */
@Composable
private fun RiskPill(title: String, levelLabel: String) {
    val level = com.bijthijs.chillmate.domain.RiskLevel.fromLabel(levelLabel)
    Text(
        "${com.bijthijs.chillmate.ui.L10n.t(title)}: ${com.bijthijs.chillmate.ui.L10n.t(levelLabel)}",
        color = level.tint,
        fontSize = 10.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier
            .clip(androidx.compose.foundation.shape.RoundedCornerShape(8.dp))
            .background(level.tint.copy(alpha = 0.16f))
            .padding(horizontal = 6.dp, vertical = 2.dp)
    )
}
