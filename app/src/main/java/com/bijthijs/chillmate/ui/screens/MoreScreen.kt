package com.bijthijs.chillmate.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Emergency
import androidx.compose.material.icons.filled.EventNote
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.PanTool
import androidx.compose.material.icons.filled.PauseCircle
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.bijthijs.chillmate.ui.IconBadge
import com.bijthijs.chillmate.ui.Routes
import com.bijthijs.chillmate.ui.ScreenScaffold
import com.bijthijs.chillmate.ui.theme.ChillCard
import com.bijthijs.chillmate.ui.theme.ChillColors
import com.bijthijs.chillmate.ui.theme.SectionTitle

/**
 * iOS 4.1.0 More hub: the care tools moved to the four Home moment groups, so
 * More carries setup, help & safety, and about — plus an Android "More tools"
 * section so nothing loses its entry point.
 */
@Composable
fun MoreScreen(navController: NavController) {
    ScreenScaffold(title = "More", subtitle = "Your setup, help, and everything else.") {
        SectionTitle("Your setup")
        ToolRow(Icons.Filled.Badge, "Profile", "Your details and score factors", ChillColors.secondaryBlue) {
            navController.navigate(Routes.PROFILE_OVERVIEW)
        }
        ToolRow(Icons.Filled.Settings, "Settings", "Locks, alerts, look, and your data", ChillColors.tertiaryText) {
            navController.navigate(Routes.SETTINGS)
        }
        ToolRow(Icons.Filled.Shield, "Privacy dashboard", "What's stored and what's protected", ChillColors.primary) {
            navController.navigate(Routes.PRIVACY)
        }

        SectionTitle("Help & safety")
        ToolRow(Icons.Filled.Badge, "Emergency card", "Name, medication, trusted contact", ChillColors.iconRed) {
            navController.navigate(Routes.EMERGENCY_CARD)
        }
        ToolRow(Icons.Filled.SupportAgent, "Support directory", "Help lines for your country", ChillColors.secondaryBlue) {
            navController.navigate(Routes.SUPPORT_DIRECTORY)
        }
        ToolRow(Icons.Filled.Emergency, "Panic support", "Grounding and emergency numbers", ChillColors.iconRed) {
            navController.navigate(Routes.PANIC)
        }

        SectionTitle("More tools")
        ToolRow(Icons.Filled.PauseCircle, "Craving delay", "A 10 minute pause before deciding", ChillColors.primary) {
            navController.navigate(Routes.CRAVING_DELAY)
        }
        ToolRow(Icons.Filled.AutoAwesome, "Safety autopilot", "What might help next, from your logs", ChillColors.secondaryBlue) {
            navController.navigate(Routes.SAFETY_AUTOPILOT)
        }
        ToolRow(Icons.Filled.Timeline, "Full timeline", "Everything you saved, in order", ChillColors.secondaryBlue) {
            navController.navigate(Routes.TIMELINE)
        }

        SectionTitle("About the app")
        ToolRow(Icons.Filled.Favorite, "Support the developer", "An optional tip — everything stays free", ChillColors.iconPink) {
            navController.navigate(Routes.TIP_JAR)
        }
        ToolRow(Icons.Filled.Email, "Feedback", "Report a bug or share an idea", ChillColors.iconTeal) {
            navController.navigate(Routes.FEEDBACK)
        }
    }
}

@Composable
private fun ToolRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    tint: Color,
    onClick: () -> Unit
) {
    ChillCard(modifier = Modifier.clickable(onClick = onClick)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBadge(icon, tint)
            Spacer(Modifier.width(12.dp))
            Column {
                Text(title, color = ChillColors.text, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                Text(subtitle, color = ChillColors.tertiaryText, fontSize = 12.sp)
            }
        }
    }
}
