package com.bijthijs.chillmate.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.EventNote
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.NearMe
import androidx.compose.material.icons.filled.PanTool
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.Spa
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
import com.bijthijs.chillmate.ui.L10n
import com.bijthijs.chillmate.ui.Routes
import com.bijthijs.chillmate.ui.ScreenScaffold
import com.bijthijs.chillmate.ui.theme.ChillCard
import com.bijthijs.chillmate.ui.theme.ChillColors

/**
 * Port of the iOS 4.1.0 CareToolGroup/CareToolCatalog: Home shows four
 * "moment" groups instead of a dozen competing cards, and each group pushes a
 * landing page that lists its member tools with identical rows.
 */

data class CareTool(
    val route: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val tint: Color
)

data class CareGroup(
    val id: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val tint: Color,
    val members: List<CareTool>
)

object CareGroups {
    /** The four groups shown on Home, in session order (iOS homeGroups 1:1). */
    val homeGroups = listOf(
        CareGroup(
            id = "before",
            title = "Before you go",
            subtitle = "Plan · combos · substances · boundaries",
            icon = Icons.Filled.Checklist,
            tint = ChillColors.secondaryBlue,
            members = listOf(
                CareTool(Routes.SAFER_PLAN, "Plan", "Before-Chill checklist", Icons.Filled.Checklist, ChillColors.mint),
                CareTool(Routes.COMBO_CHECKER, "Risk checker", "Safety signals", Icons.Filled.Science, ChillColors.iconOrange),
                CareTool(Routes.DRUG_INFO, "Substance info", "Safety reference", Icons.Filled.MedicalServices, ChillColors.iconPurple),
                CareTool(Routes.CONSENT, "Boundaries", "Consent and exit plan", Icons.Filled.PanTool, ChillColors.iconTeal),
                CareTool(Routes.DRUG_CHECKING, "Checking info", "Where to test your drugs", Icons.Filled.Verified, ChillColors.mint)
            )
        ),
        CareGroup(
            id = "during",
            title = "While you're out",
            subtitle = "Check-in timers · safe route home",
            icon = Icons.Filled.Timer,
            tint = ChillColors.iconAmber,
            members = listOf(
                CareTool(Routes.DRUG_TIMERS, "Check-ins", "Recovery reminders", Icons.Filled.Timer, ChillColors.iconAmber),
                CareTool(Routes.ROUTE, "Safe route home", "Plan transport and share location", Icons.Filled.NearMe, ChillColors.mint),
                CareTool(Routes.EMERGENCY, "Emergency Information", "Numbers, contact, and location message", Icons.Filled.LocalHospital, ChillColors.iconRed)
            )
        ),
        CareGroup(
            id = "after",
            title = "Aftercare & health",
            subtitle = "Morning check-in · STI tests",
            icon = Icons.Filled.SelfImprovement,
            tint = ChillColors.iconGreen,
            members = listOf(
                CareTool(Routes.AFTERCARE, "Aftercare", "Check in tomorrow", Icons.Filled.SelfImprovement, ChillColors.iconPink),
                CareTool(Routes.STD_TESTS, "STI tests", "Dates and results", Icons.Filled.FavoriteBorder, ChillColors.iconTeal)
            )
        ),
        CareGroup(
            id = "patterns",
            title = "Your patterns",
            subtitle = "Insights · recovery · weekly reflection",
            icon = Icons.Filled.Insights,
            tint = ChillColors.iconPurple,
            members = listOf(
                CareTool(Routes.INSIGHTS, "Insights", "Private patterns", Icons.Filled.Insights, ChillColors.secondaryBlue),
                CareTool(Routes.RECOVERY, "Recovery mode", "Goals and cravings", Icons.Filled.Spa, ChillColors.iconGreen),
                CareTool(Routes.WEEKLY_REFLECTION, "Weekly reflection", "A private, on-device summary", Icons.Filled.EventNote, ChillColors.iconPurple),
                CareTool(Routes.HELPER_BRIDGE, "Helper summary", "Share with a professional", Icons.Filled.Description, ChillColors.secondaryBlue)
            )
        )
    )

    fun byId(id: String?): CareGroup = homeGroups.firstOrNull { it.id == id } ?: homeGroups.first()
}

/** Shared full-width tool row, identical on Home group pages and the More hub. */
@Composable
fun CareToolRow(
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
            Column(modifier = Modifier.weight(1f)) {
                Text(L10n.t(title), color = ChillColors.text, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                Text(L10n.t(subtitle), color = ChillColors.tertiaryText, fontSize = 12.sp)
            }
            Text("›", color = ChillColors.tertiaryText, fontSize = 20.sp)
        }
    }
}

/** Landing page for one Home moment group. */
@Composable
fun CareGroupScreen(navController: NavController, groupId: String?) {
    val group = CareGroups.byId(groupId)
    ScreenScaffold(
        title = group.title,
        subtitle = group.subtitle,
        onBack = { navController.popBackStack() }
    ) {
        group.members.forEach { tool ->
            CareToolRow(tool.icon, tool.title, tool.subtitle, tool.tint) {
                navController.navigate(tool.route)
            }
        }
    }
}
