package com.bijthijs.chillmate.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.bijthijs.chillmate.domain.Substance
import com.bijthijs.chillmate.ui.Routes
import com.bijthijs.chillmate.ui.ScreenScaffold
import com.bijthijs.chillmate.ui.theme.ChillCard
import com.bijthijs.chillmate.ui.theme.ChillColors
import com.bijthijs.chillmate.ui.theme.SectionTitle

/** Port of DrugInfoView: list of substances with effect windows. */
@Composable
fun DrugInfoScreen(navController: NavController) {
    ScreenScaffold(
        title = "Drug info",
        subtitle = "Neutral facts, Dutch sources.",
        onBack = { navController.popBackStack() }
    ) {
        Substance.entries.filter { it != Substance.OTHER && it != Substance.UNKNOWN }.forEach { substance ->
            ChillCard(
                modifier = Modifier.clickable {
                    navController.navigate("${Routes.DRUG_INFO_DETAIL}/${substance.rawValue}")
                }
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(substance.rawValue, color = substance.tint, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        Text(com.bijthijs.chillmate.ui.L10n.t(substance.informationSummary), color = ChillColors.secondaryText, fontSize = 12.sp)
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(substance.durationLabel, color = ChillColors.tertiaryText, fontSize = 12.sp)
                }
            }
        }
    }
}

/** Port of the per-substance detail sheet. */
@Composable
fun DrugInfoDetailScreen(navController: NavController, substance: Substance) {
    val context = LocalContext.current

    ScreenScaffold(
        title = substance.rawValue,
        subtitle = "Typical effect window: ${substance.durationLabel}",
        onBack = { navController.popBackStack() }
    ) {
        ChillCard {
            Text("Overview", color = ChillColors.text, fontWeight = FontWeight.Bold)
            Text(com.bijthijs.chillmate.ui.L10n.t(substance.informationSummary), color = ChillColors.secondaryText, fontSize = 13.sp)
        }

        SectionTitle("Main risks")
        ChillCard {
            substance.mainRisks.forEach {
                Text("• ${com.bijthijs.chillmate.ui.L10n.t(it)}", color = ChillColors.secondaryText, fontSize = 13.sp)
            }
        }

        SectionTitle("Mixing")
        ChillCard(tint = ChillColors.iconAmber.copy(alpha = 0.10f)) {
            substance.mixingRisks.forEach {
                Text("• ${com.bijthijs.chillmate.ui.L10n.t(it)}", color = ChillColors.iconAmber, fontSize = 13.sp)
            }
        }

        SectionTitle("Get help immediately if")
        ChillCard(tint = ChillColors.iconRed.copy(alpha = 0.10f)) {
            substance.seekHelpSigns.forEach {
                Text("• ${com.bijthijs.chillmate.ui.L10n.t(it)}", color = ChillColors.iconRed, fontSize = 13.sp)
            }
            Text(
                "In the Netherlands call 112 for emergencies. Being honest about what was taken saves lives — " +
                    "emergency services are not the police.",
                color = ChillColors.secondaryText,
                fontSize = 12.sp
            )
        }

        val url = substance.referenceUrl
        if (url != null) {
            ChillCard(
                modifier = Modifier.clickable {
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                }
            ) {
                Text("Source: ${substance.referenceLabel}", color = ChillColors.secondaryBlue, fontSize = 13.sp)
                Text(url, color = ChillColors.tertiaryText, fontSize = 11.sp)
            }
        }
    }
}
