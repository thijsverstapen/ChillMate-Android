package com.bijthijs.chillmate.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.bijthijs.chillmate.ChillMateApplication
import com.bijthijs.chillmate.ui.PrimaryButton
import com.bijthijs.chillmate.ui.ScreenScaffold
import com.bijthijs.chillmate.ui.theme.ChillCard
import com.bijthijs.chillmate.ui.theme.ChillColors

/**
 * Port of SafeRouteHomeView, simplified for Android: hands the route off to the
 * user's maps app instead of tracking location itself (no location permission).
 */
@Composable
fun SafeRouteScreen() {
    val context = LocalContext.current
    val app = context.applicationContext as ChillMateApplication
    val profile by app.database.userProfileDao().observeProfile().collectAsState(initial = null)

    val homeAddress = profile?.homeAddress?.trim().orEmpty()

    ScreenScaffold(title = "Safe route home", subtitle = "Get home without decisions.") {
        ChillCard {
            Text("How it works", color = ChillColors.text, fontWeight = FontWeight.Bold)
            Text(
                "One tap opens walking or transit directions to your home address in your maps app. " +
                    "Set your home address once in Settings → Profile so this works even when thinking feels hard.",
                color = ChillColors.secondaryText,
                fontSize = 13.sp
            )
        }

        if (homeAddress.isEmpty()) {
            ChillCard(tint = ChillColors.iconAmber.copy(alpha = 0.14f)) {
                Text(
                    "No home address saved yet. Add it in Settings → Edit profile.",
                    color = ChillColors.iconAmber,
                    fontSize = 13.sp
                )
            }
        } else {
            ChillCard {
                Text("Home", color = ChillColors.tertiaryText, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Text(homeAddress, color = ChillColors.text, fontSize = 15.sp)
            }
            PrimaryButton("Walking route home", onClick = {
                openMaps(context, homeAddress, "w")
            })
            PrimaryButton("Public transport home", tint = ChillColors.secondaryBlue, onClick = {
                openMaps(context, homeAddress, "r")
            })
        }

        ChillCard {
            Text("Before you head out", color = ChillColors.text, fontWeight = FontWeight.Bold)
            listOf(
                "Tell someone you're leaving and when you expect to be home.",
                "Drink some water and take a moment before choosing a route.",
                "Prefer lit streets and stations over shortcuts.",
                "If something feels wrong, go where people are and call 112."
            ).forEach {
                Text("• ${com.bijthijs.chillmate.ui.L10n.t(it)}", color = ChillColors.secondaryText, fontSize = 13.sp)
            }
        }
    }
}

private fun openMaps(context: android.content.Context, address: String, mode: String) {
    val uri = Uri.parse("https://www.google.com/maps/dir/?api=1&destination=${Uri.encode(address)}&travelmode=${if (mode == "w") "walking" else "transit"}")
    context.startActivity(Intent(Intent.ACTION_VIEW, uri))
}
