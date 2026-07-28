package com.bijthijs.chillmate.ui.screens

import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.bijthijs.chillmate.ChillMateApplication
import com.bijthijs.chillmate.data.encodeStringList
import com.bijthijs.chillmate.domain.AftercareMood
import com.bijthijs.chillmate.domain.AftercareSymptom
import com.bijthijs.chillmate.ui.ChipFlowRow
import com.bijthijs.chillmate.ui.ChillTextField
import com.bijthijs.chillmate.ui.LabeledSwitch
import com.bijthijs.chillmate.ui.PrimaryButton
import com.bijthijs.chillmate.ui.ScreenScaffold
import com.bijthijs.chillmate.ui.theme.ChillCard
import com.bijthijs.chillmate.ui.theme.ChillColors
import com.bijthijs.chillmate.ui.theme.SectionTitle
import com.bijthijs.chillmate.util.formatDay
import com.bijthijs.chillmate.util.formatHours
import kotlinx.coroutines.launch

/** Port of AftercareView: a next-day check-in attached to the most recent night. */
@Composable
fun AftercareScreen(navController: NavController) {
    val app = LocalContext.current.applicationContext as ChillMateApplication
    val scope = rememberCoroutineScope()
    val entries by app.database.nightEntryDao().observeAll().collectAsState(initial = emptyList())

    val trackedNights = entries.filter { !it.skippedNight }.take(5)
    var selectedEntryId by remember { mutableStateOf<String?>(null) }
    val latest = trackedNights.firstOrNull { it.id == selectedEntryId }
        ?: trackedNights.firstOrNull()

    var sleepHours by remember { mutableStateOf(6f) }
    var drankWater by remember { mutableStateOf(false) }
    var ateFood by remember { mutableStateOf(false) }
    var foodNote by remember { mutableStateOf("") }
    var symptoms by remember { mutableStateOf(setOf<String>()) }
    var mood by remember { mutableStateOf(AftercareMood.OKAY) }
    var feeling by remember { mutableStateOf("") }

    ScreenScaffold(
        title = "Aftercare",
        subtitle = "The day after deserves care too.",
        onBack = { navController.popBackStack() }
    ) {
        if (latest == null) {
            ChillCard {
                Text(
                    "No tracked night to check in on yet. Log a night first, then come back the day after.",
                    color = ChillColors.secondaryText,
                    fontSize = 13.sp
                )
            }
            return@ScreenScaffold
        }

        if (trackedNights.size > 1) {
            ChipFlowRow(
                options = trackedNights.map { formatDay(it.date) },
                isSelected = { label -> formatDay(latest.date) == label },
                onToggle = { label ->
                    selectedEntryId = trackedNights.firstOrNull { formatDay(it.date) == label }?.id
                },
                tint = ChillColors.iconPurple
            )
        }
        ChillCard {
            Text("Checking in on", color = ChillColors.tertiaryText, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Text(formatDay(latest.date), color = ChillColors.text, fontWeight = FontWeight.SemiBold)
            if (latest.substances.isNotEmpty()) {
                Text(latest.substances.joinToString(" · "), color = ChillColors.secondaryText, fontSize = 13.sp)
            }
            if (latest.aftercareCompletedAt != null) {
                Text("Aftercare already completed — you can update it below.", color = ChillColors.mint, fontSize = 12.sp)
            }
        }

        SectionTitle("Basics")
        ChillCard {
            Text("Sleep since: ${formatHours(sleepHours.toDouble())} h", color = ChillColors.secondaryText, fontSize = 13.sp)
            Slider(
                value = sleepHours,
                onValueChange = { sleepHours = it },
                valueRange = 0f..14f,
                steps = 27,
                colors = SliderDefaults.colors(thumbColor = ChillColors.primary, activeTrackColor = ChillColors.primary)
            )
            LabeledSwitch("Drank water", drankWater, { drankWater = it })
            LabeledSwitch("Eaten something", ateFood, { ateFood = it })
            if (ateFood) {
                ChillTextField(foodNote, { foodNote = it }, "What did you eat?")
            }
        }

        SectionTitle("How does your body feel?")
        ChipFlowRow(
            options = AftercareSymptom.entries.map { it.rawValue },
            isSelected = { symptoms.contains(it) },
            onToggle = { symptoms = if (symptoms.contains(it)) symptoms - it else symptoms + it },
            tint = ChillColors.iconPurple
        )
        symptoms.mapNotNull { raw -> AftercareSymptom.entries.firstOrNull { it.rawValue == raw } }
            .forEach { symptom ->
                Text(
                    "${symptom.rawValue}: often caused by ${symptom.likelyCause}. It passes.",
                    color = ChillColors.tertiaryText,
                    fontSize = 12.sp
                )
            }

        SectionTitle("Mood")
        ChipFlowRow(
            options = AftercareMood.entries.map { "${it.emoji} ${it.rawValue}" },
            isSelected = { it.endsWith(mood.rawValue) },
            onToggle = { label ->
                mood = AftercareMood.entries.first { label.endsWith(it.rawValue) }
            },
            tint = ChillColors.mint
        )
        ChillTextField(feeling, { feeling = it }, "Anything you want to tell yourself? (optional)", singleLine = false)

        PrimaryButton("Complete aftercare", tint = ChillColors.mint, onClick = {
            scope.launch {
                app.database.nightEntryDao().upsert(
                    latest.copy(
                        aftercareCompletedAt = System.currentTimeMillis(),
                        aftercareSleepRecorded = true,
                        aftercareSleepHours = sleepHours.toDouble(),
                        aftercareDrankWater = drankWater,
                        aftercareAteFood = ateFood,
                        aftercareFoodNote = foodNote.trim(),
                        aftercareSymptomsJson = encodeStringList(symptoms.toList()),
                        aftercareMood = mood.rawValue,
                        aftercareFeeling = feeling.trim()
                    )
                )
                navController.popBackStack()
            }
        })
    }
}
