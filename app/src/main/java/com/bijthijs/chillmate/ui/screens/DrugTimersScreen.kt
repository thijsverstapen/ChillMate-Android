package com.bijthijs.chillmate.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.bijthijs.chillmate.ChillMateApplication
import com.bijthijs.chillmate.data.DrugDoseTimerRecord
import com.bijthijs.chillmate.domain.AdministrationRoute
import com.bijthijs.chillmate.domain.RedoseDecision
import com.bijthijs.chillmate.domain.Substance
import com.bijthijs.chillmate.ui.ChipFlowRow
import com.bijthijs.chillmate.ui.ChillTextField
import com.bijthijs.chillmate.ui.PrimaryButton
import com.bijthijs.chillmate.ui.ScreenScaffold
import com.bijthijs.chillmate.ui.theme.ChillCard
import com.bijthijs.chillmate.ui.theme.ChillColors
import com.bijthijs.chillmate.ui.theme.SectionTitle
import com.bijthijs.chillmate.util.formatHours
import com.bijthijs.chillmate.util.formatRemaining
import com.bijthijs.chillmate.util.formatTime
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Port of DrugTimerView. Android version deliberately has no Live Activity /
 * foreground service equivalent: timers tick only while the app is open, and
 * end times are plain timestamps so nothing is lost when the app is closed.
 */
@Composable
fun DrugTimersScreen(navController: NavController) {
    val app = LocalContext.current.applicationContext as ChillMateApplication
    val scope = rememberCoroutineScope()
    val timers by app.database.drugTimerDao().observeAll().collectAsState(initial = emptyList())
    val profile by app.database.userProfileDao().observeProfile().collectAsState(initial = null)

    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = System.currentTimeMillis()
            delay(1_000)
        }
    }

    var selectedSubstance by remember { mutableStateOf<Substance?>(null) }
    var route by remember { mutableStateOf(AdministrationRoute.SWALLOWED) }
    var personName by remember { mutableStateOf("") }
    var doseNote by remember { mutableStateOf("") }
    var durationHours by remember { mutableStateOf(0f) }

    val suggestedHours = selectedSubstance?.let { substance ->
        val p = profile
        if (p != null) substance.adjustedTimerHours(p.weightKg, p.heightCm)
        else substance.defaultTimerHours
    }

    val activeTimers = timers.filter { it.endsAt > now }
    val pastTimers = timers.filter { it.endsAt <= now }

    ScreenScaffold(
        title = "Drug timers",
        subtitle = "Timers run in-app only — no background tracking.",
        onBack = { navController.popBackStack() }
    ) {
        SectionTitle("Start a timer")
        ChipFlowRow(
            options = Substance.entries.map { it.rawValue },
            isSelected = { selectedSubstance?.rawValue == it },
            onToggle = { raw ->
                selectedSubstance = Substance.fromRaw(raw)
                durationHours = 0f
            }
        )

        val substance = selectedSubstance
        if (substance != null) {
            ChillCard {
                Text(
                    "${substance.rawValue} • typical window ${substance.durationLabel}",
                    color = substance.tint,
                    fontWeight = FontWeight.SemiBold
                )
                Text(com.bijthijs.chillmate.ui.L10n.t(substance.informationSummary), color = ChillColors.secondaryText, fontSize = 13.sp)

                Text("How was it taken?", color = ChillColors.text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                ChipFlowRow(
                    options = AdministrationRoute.entries.map { it.displayName },
                    isSelected = { route.displayName == it },
                    onToggle = { name ->
                        route = AdministrationRoute.entries.first { it.displayName == name }
                    },
                    tint = ChillColors.secondaryBlue
                )

                val effective = if (durationHours > 0f) durationHours.toDouble() else (suggestedHours ?: substance.defaultTimerHours)
                Text(
                    "Duration: ${formatHours(effective)} h" +
                        if (durationHours == 0f && profile != null) " (adjusted to your body profile)" else "",
                    color = ChillColors.secondaryText,
                    fontSize = 13.sp
                )
                Slider(
                    value = if (durationHours > 0f) durationHours else (suggestedHours ?: substance.defaultTimerHours).toFloat(),
                    onValueChange = { durationHours = it },
                    valueRange = substance.effectWindow.start.toFloat()..substance.effectWindow.endInclusive.toFloat(),
                    colors = SliderDefaults.colors(
                        thumbColor = substance.tint,
                        activeTrackColor = substance.tint
                    )
                )

                ChillTextField(personName, { personName = it }, "Who is this for? (optional)")
                ChillTextField(doseNote, { doseNote = it }, "Dose note (optional)")

                PrimaryButton("Start timer", tint = substance.tint, onClick = {
                    val record = DrugDoseTimerRecord(
                        substanceName = substance.rawValue,
                        startedAt = System.currentTimeMillis(),
                        durationHours = effective,
                        administrationRoute = route.rawValue,
                        personName = personName.trim(),
                        doseNote = doseNote.trim()
                    )
                    scope.launch {
                        app.database.drugTimerDao().upsert(record)
                        com.bijthijs.chillmate.service.ReminderScheduler.scheduleSessionCheckIns(
                            app, record.id, record.startedAt, record.endsAt
                        )
                        com.bijthijs.chillmate.service.ReminderScheduler.scheduleRedoseNudge(
                            app, record.id, record.startedAt, record.durationHours
                        )
                        selectedSubstance = null
                        personName = ""
                        doseNote = ""
                        durationHours = 0f
                    }
                })
            }
        }

        if (activeTimers.isNotEmpty()) {
            SectionTitle("Running")
            activeTimers.forEach { timer ->
                TimerCard(timer, now,
                    onDecision = { decision ->
                        scope.launch {
                            app.database.drugTimerDao().update(
                                timer.copy(
                                    redoseDecision = decision.rawValue,
                                    redoseDecisionAt = System.currentTimeMillis()
                                )
                            )
                        }
                    },
                    onDelete = {
                        scope.launch {
                            com.bijthijs.chillmate.data.RecentlyDeletedStore.record(
                                app.prefs, "Timer", timer.substanceName,
                                "Started ${formatTime(timer.startedAt)}"
                            )
                            app.database.drugTimerDao().delete(timer)
                            com.bijthijs.chillmate.service.ReminderScheduler
                                .clearSessionCheckIns(app, timer.id)
                            com.bijthijs.chillmate.service.ReminderScheduler
                                .clearRedoseNudge(app, timer.id)
                        }
                    },
                    onDurationChange = { newHours ->
                        scope.launch {
                            app.database.drugTimerDao().update(timer.copy(durationHours = newHours))
                            // Re-anchor the session reminders to the new end time.
                            com.bijthijs.chillmate.service.ReminderScheduler.scheduleSessionCheckIns(
                                app, timer.id, timer.startedAt,
                                timer.startedAt + (newHours * 3_600_000).toLong()
                            )
                            com.bijthijs.chillmate.service.ReminderScheduler.scheduleRedoseNudge(
                                app, timer.id, timer.startedAt, newHours
                            )
                        }
                    }
                )
            }
        }

        if (pastTimers.isNotEmpty()) {
            SectionTitle("Finished")
            pastTimers.take(10).forEach { timer ->
                ChillCard {
                    Row {
                        Text(
                            timer.substanceName,
                            color = ChillColors.secondaryText,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            "ended ${formatTime(timer.endsAt)}",
                            color = ChillColors.tertiaryText,
                            fontSize = 12.sp
                        )
                    }
                    val decision = RedoseDecision.entries.firstOrNull { it.rawValue == timer.redoseDecision }
                    if (decision != null && decision != RedoseDecision.UNDECIDED) {
                        Text(decision.displayTitle, color = ChillColors.mint, fontSize = 12.sp)
                    }
                    Text(
                        "Remove",
                        color = ChillColors.iconRed,
                        fontSize = 13.sp,
                        modifier = Modifier.clickable {
                            scope.launch {
                                com.bijthijs.chillmate.data.RecentlyDeletedStore.record(
                                    app.prefs, "Timer", timer.substanceName,
                                    "Ended ${formatTime(timer.endsAt)}"
                                )
                                app.database.drugTimerDao().delete(timer)
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun TimerCard(
    timer: DrugDoseTimerRecord,
    now: Long,
    onDecision: (RedoseDecision) -> Unit,
    onDelete: () -> Unit,
    onDurationChange: (Double) -> Unit = {}
) {
    val substance = Substance.fromRaw(timer.substanceName)
    var adjusting by remember { mutableStateOf(false) }
    ChillCard {
        Row {
            Text(
                timer.substanceName + if (timer.personName.isNotBlank()) " • ${timer.personName}" else "",
                color = substance?.tint ?: ChillColors.text,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            Text(formatRemaining(timer.endsAt - now), color = ChillColors.mint, fontWeight = FontWeight.SemiBold)
        }
        LinearProgressIndicator(
            progress = { timer.effectProgress(now).toFloat() },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp),
            color = substance?.tint ?: ChillColors.primary,
            trackColor = ChillColors.darkBackground
        )
        Text(
            "Started ${formatTime(timer.startedAt)} • ends ${formatTime(timer.endsAt)}",
            color = ChillColors.tertiaryText,
            fontSize = 12.sp
        )
        if (timer.doseNote.isNotBlank()) {
            Text(timer.doseNote, color = ChillColors.secondaryText, fontSize = 13.sp)
        }
        if (timer.redoseNudgeIsActive(now) && timer.redoseDecision == RedoseDecision.UNDECIDED.rawValue) {
            Text(
                "Mid-window check: did you take more?",
                color = ChillColors.iconAmber,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Logged more",
                    color = ChillColors.iconOrange,
                    fontSize = 13.sp,
                    modifier = Modifier.clickable { onDecision(RedoseDecision.REDOSED) }
                )
                Text(
                    "Paused or stopped",
                    color = ChillColors.mint,
                    fontSize = 13.sp,
                    modifier = Modifier.clickable { onDecision(RedoseDecision.AVOIDED) }
                )
            }
        }
        if (adjusting && substance != null) {
            Text(
                "Duration: ${formatHours(timer.durationHours)} h",
                color = ChillColors.secondaryText,
                fontSize = 13.sp
            )
            Slider(
                value = timer.durationHours.toFloat(),
                onValueChange = { onDurationChange(it.toDouble()) },
                valueRange = substance.effectWindow.start.toFloat()..substance.effectWindow.endInclusive.toFloat(),
                colors = SliderDefaults.colors(
                    thumbColor = substance.tint,
                    activeTrackColor = substance.tint
                )
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                if (adjusting) "Done adjusting" else "Adjust duration",
                color = ChillColors.secondaryBlue,
                fontSize = 13.sp,
                modifier = Modifier.clickable { adjusting = !adjusting }
            )
            Text(
                "Remove timer",
                color = ChillColors.iconRed,
                fontSize = 13.sp,
                modifier = Modifier.clickable(onClick = onDelete)
            )
        }
    }
}
