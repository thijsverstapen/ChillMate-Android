package com.bijthijs.chillmate.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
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
import com.bijthijs.chillmate.data.SaferSessionPlan
import com.bijthijs.chillmate.ui.ChillTextField
import com.bijthijs.chillmate.ui.LabeledSwitch
import com.bijthijs.chillmate.ui.PrimaryButton
import com.bijthijs.chillmate.ui.ScreenScaffold
import com.bijthijs.chillmate.ui.theme.ChillCard
import com.bijthijs.chillmate.ui.theme.ChillColors
import com.bijthijs.chillmate.ui.theme.SectionTitle
import com.bijthijs.chillmate.util.formatDay
import kotlinx.coroutines.launch

/** Port of SaferSessionPlanView: a pre-session checklist you fill in sober. */
@Composable
fun SaferSessionPlanScreen(navController: NavController) {
    val app = LocalContext.current.applicationContext as ChillMateApplication
    val scope = rememberCoroutineScope()
    val plans by app.database.saferSessionPlanDao().observeAll().collectAsState(initial = emptyList())

    var editingPlanId by remember { mutableStateOf<String?>(null) }
    var sleepChecked by remember { mutableStateOf(false) }
    var hydrationChecked by remember { mutableStateOf(false) }
    var medsChecked by remember { mutableStateOf(false) }
    var limits by remember { mutableStateOf("") }
    var contactReady by remember { mutableStateOf(false) }
    var transportPlanned by remember { mutableStateOf(false) }
    var transportPlan by remember { mutableStateOf("") }
    var condoms by remember { mutableStateOf(false) }
    var lube by remember { mutableStateOf(false) }
    var prep by remember { mutableStateOf(false) }
    var dontMix by remember { mutableStateOf(false) }
    var partnerMode by remember { mutableStateOf(false) }
    var aftercareForEveryone by remember { mutableStateOf(false) }
    var sharedPlan by remember { mutableStateOf("") }
    var boundaries by remember { mutableStateOf("") }
    var groupMembers by remember { mutableStateOf("") }
    var checkInMinutes by remember { mutableStateOf(90f) }

    val completed = listOf(
        sleepChecked, hydrationChecked, medsChecked, contactReady,
        transportPlanned, condoms, lube, prep, dontMix
    ).count { it }

    ScreenScaffold(
        title = "Safer session plan",
        subtitle = "Decisions made sober are the best ones.",
        onBack = { navController.popBackStack() }
    ) {
        ChillCard {
            Text(
                "$completed of ${SaferSessionPlan.TOTAL_CHECKS} prepared",
                color = ChillColors.mint,
                fontWeight = FontWeight.Bold
            )
            LinearProgressIndicator(
                progress = { completed / SaferSessionPlan.TOTAL_CHECKS.toFloat() },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp),
                color = ChillColors.mint,
                trackColor = ChillColors.darkBackground
            )
        }

        SectionTitle("Body")
        ChillCard {
            LabeledSwitch("Slept enough this week", sleepChecked, { sleepChecked = it })
            LabeledSwitch("Hydrated and eaten today", hydrationChecked, { hydrationChecked = it })
            LabeledSwitch("Checked my medication interactions", medsChecked, { medsChecked = it })
        }

        SectionTitle("Limits")
        ChillTextField(limits, { limits = it }, "What and how much, max? Write it down.", singleLine = false)
        ChillCard {
            LabeledSwitch(
                "I won't mix depressants (GHB/GBL + alcohol)",
                dontMix,
                { dontMix = it },
                subtitle = "The single most dangerous mix in chemsex settings."
            )
        }

        SectionTitle("Safety net")
        ChillCard {
            LabeledSwitch("Someone knows where I am", contactReady, { contactReady = it })
            LabeledSwitch("Way home is planned", transportPlanned, { transportPlanned = it })
            if (transportPlanned) {
                ChillTextField(transportPlan, { transportPlan = it }, "How am I getting home?")
            }
        }

        SectionTitle("Pack")
        ChillCard {
            LabeledSwitch("Condoms packed", condoms, { condoms = it })
            LabeledSwitch("Lube packed", lube, { lube = it })
            LabeledSwitch("PrEP taken / packed", prep, { prep = it })
        }

        SectionTitle("Together")
        ChillCard {
            LabeledSwitch(
                "Partner / group mode",
                partnerMode,
                { partnerMode = it },
                subtitle = "Plan with the people you'll actually be with."
            )
            if (partnerMode) {
                ChillTextField(groupMembers, { groupMembers = it }, "Who is with you? (comma-separated)")
                ChillTextField(sharedPlan, { sharedPlan = it }, "Shared safety plan", singleLine = false)
                ChillTextField(boundaries, { boundaries = it }, "Agreed boundaries", singleLine = false)
                Text(
                    "Check in on each other every ${checkInMinutes.toInt()} min",
                    color = ChillColors.secondaryText,
                    fontSize = 13.sp
                )
                androidx.compose.material3.Slider(
                    value = checkInMinutes,
                    onValueChange = { checkInMinutes = it },
                    valueRange = 30f..240f,
                    steps = 6,
                    colors = androidx.compose.material3.SliderDefaults.colors(
                        thumbColor = ChillColors.mint,
                        activeTrackColor = ChillColors.mint
                    )
                )
                LabeledSwitch(
                    "Aftercare reminder for everyone",
                    aftercareForEveryone,
                    { aftercareForEveryone = it },
                    subtitle = "A group check-in the day after the planned ending time."
                )
            }
        }

        PrimaryButton(if (editingPlanId == null) "Save plan" else "Save changes", tint = ChillColors.mint, onClick = {
            val base = plans.firstOrNull { it.id == editingPlanId } ?: SaferSessionPlan()
            val plan = base.copy(
                sleepChecked = sleepChecked,
                hydrationChecked = hydrationChecked,
                medicationInteractionChecked = medsChecked,
                plannedSubstanceLimits = limits.trim(),
                emergencyContactReady = contactReady,
                transportPlanned = transportPlanned,
                transportPlan = transportPlan.trim(),
                condomsPacked = condoms,
                lubePacked = lube,
                prepTaken = prep,
                dontMixAcknowledged = dontMix,
                partnerModeEnabled = partnerMode,
                sharedSafetyPlan = sharedPlan.trim(),
                agreedBoundaries = boundaries.trim(),
                groupMemberNamesJson = com.bijthijs.chillmate.data.encodeStringList(
                    groupMembers.split(',').map { it.trim() }.filter { it.isNotEmpty() }
                ),
                groupCheckInMinutes = checkInMinutes.toInt(),
                aftercareReminderForEveryone = partnerMode && aftercareForEveryone
            )
            scope.launch {
                app.database.saferSessionPlanDao().upsert(plan)
                val ctx = navController.context
                if (plan.partnerModeEnabled) {
                    // Gentle "check on each other" nudges across the session window.
                    com.bijthijs.chillmate.service.ReminderScheduler.scheduleGroupCheckIns(
                        ctx, plan.plannedDate, plan.endingDate,
                        plan.groupCheckInMinutes, plan.groupMemberNames
                    )
                }
                if (plan.aftercareReminderForEveryone) {
                    com.bijthijs.chillmate.service.ReminderScheduler.scheduleGroupAftercareReminder(
                        ctx, plan.endingDate, plan.groupMemberNames
                    )
                }
                // Post-plan "pause before adding more" check at the ending time.
                com.bijthijs.chillmate.service.ReminderScheduler.schedulePostPlanRedoseCheck(ctx, plan.endingDate)
                // Around-sex PrEP dosing reminders for PrEP users on that schedule.
                val profile = app.database.userProfileDao().getProfile()
                if (profile?.isOnPrep == true &&
                    profile.prepSchedule == com.bijthijs.chillmate.domain.PrepSchedule.AROUND_SEX.rawValue
                ) {
                    com.bijthijs.chillmate.service.ReminderScheduler.schedulePrepReminders(ctx, plan.plannedDate)
                }
                navController.popBackStack()
            }
        })

        if (plans.isNotEmpty()) {
            SectionTitle("Earlier plans")
            plans.take(5).forEach { plan ->
                ChillCard {
                    Row {
                        Text(
                            formatDay(plan.plannedDate),
                            color = ChillColors.text,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            "${plan.completedCount}/${SaferSessionPlan.TOTAL_CHECKS}",
                            color = ChillColors.mint,
                            fontSize = 13.sp
                        )
                    }
                    if (plan.plannedSubstanceLimits.isNotBlank()) {
                        Text(plan.plannedSubstanceLimits, color = ChillColors.secondaryText, fontSize = 13.sp)
                    }
                    Text(
                        "Edit",
                        color = ChillColors.secondaryBlue,
                        fontSize = 13.sp,
                        modifier = Modifier.clickable {
                            editingPlanId = plan.id
                            sleepChecked = plan.sleepChecked
                            hydrationChecked = plan.hydrationChecked
                            medsChecked = plan.medicationInteractionChecked
                            limits = plan.plannedSubstanceLimits
                            contactReady = plan.emergencyContactReady
                            transportPlanned = plan.transportPlanned
                            transportPlan = plan.transportPlan
                            condoms = plan.condomsPacked
                            lube = plan.lubePacked
                            prep = plan.prepTaken
                            dontMix = plan.dontMixAcknowledged
                            partnerMode = plan.partnerModeEnabled
                            sharedPlan = plan.sharedSafetyPlan
                            boundaries = plan.agreedBoundaries
                            groupMembers = plan.groupMemberNames.joinToString(", ")
                            checkInMinutes = plan.groupCheckInMinutes.toFloat()
                        }
                    )
                    Text(
                        "Delete",
                        color = ChillColors.iconRed,
                        fontSize = 13.sp,
                        modifier = Modifier.clickable {
                            scope.launch {
                                com.bijthijs.chillmate.data.RecentlyDeletedStore.record(
                                    app.prefs, "Plan", formatDay(plan.plannedDate),
                                    "${plan.completedCount}/${SaferSessionPlan.TOTAL_CHECKS} prepared"
                                )
                                app.database.saferSessionPlanDao().delete(plan)
                            }
                        }
                    )
                }
            }
        }
    }
}
