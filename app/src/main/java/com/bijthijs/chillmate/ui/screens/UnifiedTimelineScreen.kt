package com.bijthijs.chillmate.ui.screens

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.bijthijs.chillmate.ChillMateApplication
import com.bijthijs.chillmate.domain.AdministrationRoute
import com.bijthijs.chillmate.domain.fromRaw
import com.bijthijs.chillmate.ui.IconBadge
import com.bijthijs.chillmate.ui.ScreenScaffold
import com.bijthijs.chillmate.ui.theme.ChillCard
import com.bijthijs.chillmate.ui.theme.ChillColors
import com.bijthijs.chillmate.util.formatDateTime
import com.bijthijs.chillmate.util.formatHours
import com.bijthijs.chillmate.util.formatDay

private data class TimelineEvent(
    val date: Long,
    val title: String,
    val detail: String,
    val icon: ImageVector,
    val tint: Color
)

/** Port of UnifiedTimelineView: one private timeline across every record type. */
@Composable
fun UnifiedTimelineScreen(navController: NavController) {
    val app = LocalContext.current.applicationContext as ChillMateApplication
    val entries by app.database.nightEntryDao().observeAll().collectAsState(initial = emptyList())
    val journals by app.database.journalDao().observeAll().collectAsState(initial = emptyList())
    val timers by app.database.drugTimerDao().observeAll().collectAsState(initial = emptyList())
    val plans by app.database.saferSessionPlanDao().observeAll().collectAsState(initial = emptyList())
    val tests by app.database.stdTestDao().observeAll().collectAsState(initial = emptyList())

    val events = buildList {
        entries.forEach {
            add(
                TimelineEvent(
                    it.date,
                    if (it.skippedNight) "Skipped night" else "Night log",
                    if (it.skippedNight) "Marked as skipped"
                    else "${it.partnerSummary}, ${it.substances.ifEmpty { listOf("no substances") }.joinToString(", ")}",
                    if (it.skippedNight) Icons.Filled.NightsStay else Icons.Filled.Bedtime,
                    if (it.skippedNight) ChillColors.iconPurple else ChillColors.iconPink
                )
            )
        }
        journals.forEach {
            add(
                TimelineEvent(
                    it.date, "Journal",
                    it.rememberClearly.ifEmpty { "Saved reflection" },
                    Icons.Filled.MenuBook, ChillColors.iconPurple
                )
            )
        }
        timers.forEach {
            val route = fromRaw<AdministrationRoute>(it.administrationRoute)?.displayName ?: "Saved route"
            add(
                TimelineEvent(
                    it.startedAt, "${it.substanceName} check-in",
                    "$route, ${formatHours(it.durationHours)} h reminder",
                    Icons.Filled.Timer, ChillColors.iconAmber
                )
            )
        }
        plans.forEach {
            add(
                TimelineEvent(
                    it.plannedDate, "Before-night plan",
                    it.transportPlan.ifEmpty { "Ends ${formatDateTime(it.endingDate)}" },
                    Icons.Filled.Checklist, ChillColors.mint
                )
            )
        }
        tests.forEach {
            add(
                TimelineEvent(
                    it.testDate, "STI test",
                    if (it.hasPositiveResult) "Positive result saved"
                    else "Results ${formatDay(it.resultsDueDate)}",
                    Icons.Filled.FavoriteBorder, ChillColors.iconTeal
                )
            )
        }
    }.sortedByDescending { it.date }.take(80)

    ScreenScaffold(
        title = "Full timeline",
        subtitle = "One private timeline with logs, journal notes, plans, timers, and STI tests.",
        onBack = { navController.popBackStack() }
    ) {
        if (events.isEmpty()) {
            ChillCard {
                Text("Nothing has been saved yet.", color = ChillColors.secondaryText, fontSize = 14.sp)
            }
        }
        events.forEach { event ->
            ChillCard {
                Row(verticalAlignment = Alignment.Top) {
                    IconBadge(event.icon, event.tint, size = 36)
                    Spacer(Modifier.width(12.dp))
                    androidx.compose.foundation.layout.Column {
                        Text(event.title, color = ChillColors.text, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        Text(event.detail, color = ChillColors.secondaryText, fontSize = 12.sp)
                        Text(formatDateTime(event.date), color = ChillColors.tertiaryText, fontSize = 11.sp)
                    }
                }
            }
        }
    }
}
