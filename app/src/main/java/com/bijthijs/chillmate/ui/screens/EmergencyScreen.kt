package com.bijthijs.chillmate.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.bijthijs.chillmate.ui.PrimaryButton
import com.bijthijs.chillmate.ui.ScreenScaffold
import com.bijthijs.chillmate.ui.theme.ChillCard
import com.bijthijs.chillmate.ui.theme.ChillColors
import com.bijthijs.chillmate.ui.theme.SectionTitle

/** Port of EmergencyNetherlandsView + the NL support directory. */
/** Effective emergency number: custom override, else the country default. */
@Composable
internal fun rememberEmergencyNumber(): String {
    val app = LocalContext.current.applicationContext as com.bijthijs.chillmate.ChillMateApplication
    val custom by app.prefs.stringFlow(com.bijthijs.chillmate.data.AppPrefs.Keys.customEmergencyNumber)
        .collectAsState(initial = "")
    val country by app.prefs.stringFlow(com.bijthijs.chillmate.data.AppPrefs.Keys.country, "Netherlands")
        .collectAsState(initial = "Netherlands")
    return custom.trim().ifEmpty {
        com.bijthijs.chillmate.domain.SupportDirectory.emergencyNumber(country)
    }
}

@Composable
fun EmergencyScreen(navController: NavController) {
    val context = LocalContext.current
    val emergencyNumber = rememberEmergencyNumber()

    ScreenScaffold(
        title = "Emergency",
        subtitle = "When it stops being a night out.",
        onBack = { navController.popBackStack() }
    ) {
        ChillCard(tint = ChillColors.iconRed.copy(alpha = 0.12f)) {
            Text("Call 112 now if someone", color = ChillColors.iconRed, fontWeight = FontWeight.Bold)
            listOf(
                "is unconscious or cannot be woken",
                "has a seizure, chest pain, or blue lips",
                "is breathing slowly or strangely",
                "is severely overheated or very confused"
            ).forEach {
                Text("• ${com.bijthijs.chillmate.ui.L10n.t(it)}", color = ChillColors.text, fontSize = 14.sp)
            }
            Text(
                "Be honest about what was taken. Emergency services in the Netherlands are there to help, " +
                    "not to involve the police.",
                color = ChillColors.secondaryText,
                fontSize = 12.sp
            )
        }
        PrimaryButton("Call $emergencyNumber", tint = ChillColors.iconRed, onClick = {
            dial(context, emergencyNumber)
        })

        SectionTitle("While you wait for help")
        ChillCard {
            listOf(
                "Stay with them. Keep them on their side (recovery position).",
                "Keep the airway free; don't give food or water.",
                "Cool them down if they're overheated; keep them warm if cold.",
                "Collect what they took (or packaging) for the paramedics."
            ).forEach {
                Text("• ${com.bijthijs.chillmate.ui.L10n.t(it)}", color = ChillColors.secondaryText, fontSize = 13.sp)
            }
        }

        SectionTitle("Not an emergency, still need someone")
        SupportLink(context, "113 Zelfmoordpreventie", "If you might hurt yourself or cannot stay safe. Call 113 or 0800-0113.", "https://www.113.nl")
        SupportLink(context, "GGD sexual health", "STI testing, PrEP and PEP questions, vaccination, and sexual health support.", "https://www.ggd.nl")
        SupportLink(context, "Drugs Infolijn (Trimbos)", "Dutch drug information and harm-reduction support.", "https://www.drugsinfo.nl")
        SupportLink(context, "Centrum Seksueel Geweld", "Support after sexual assault, coercion, or a consent concern. 0800-0188.", "https://centrumseksueelgeweld.nl")

        SectionTitle("PEP after a risky moment")
        ChillCard(tint = ChillColors.iconAmber.copy(alpha = 0.10f)) {
            Text(
                "PEP can prevent HIV after exposure but must start within 72 hours — the sooner the better. " +
                    "Outside office hours, go to the emergency department (SEH) or call the GGD. " +
                    "If you're on PrEP and took it as prescribed, PEP is usually not needed.",
                color = ChillColors.secondaryText,
                fontSize = 13.sp
            )
        }
    }
}

@Composable
private fun SupportLink(context: Context, title: String, detail: String, url: String) {
    ChillCard(
        modifier = Modifier.clickable {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        }
    ) {
        Text(title, color = ChillColors.secondaryBlue, fontWeight = FontWeight.SemiBold)
        Text(detail, color = ChillColors.secondaryText, fontSize = 13.sp)
    }
}

internal fun dial(context: Context, number: String) {
    context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$number")))
}
