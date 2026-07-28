package com.bijthijs.chillmate.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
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
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.bijthijs.chillmate.ChillMateApplication
import com.bijthijs.chillmate.data.StdTestRecord
import com.bijthijs.chillmate.data.encodeStringList
import com.bijthijs.chillmate.domain.KNOWN_STIS
import com.bijthijs.chillmate.domain.StdResultStatus
import com.bijthijs.chillmate.ui.ChipFlowRow
import com.bijthijs.chillmate.ui.ChillTextField
import com.bijthijs.chillmate.ui.PrimaryButton
import com.bijthijs.chillmate.ui.ScreenScaffold
import com.bijthijs.chillmate.ui.theme.ChillCard
import com.bijthijs.chillmate.ui.theme.ChillColors
import com.bijthijs.chillmate.ui.theme.SectionTitle
import com.bijthijs.chillmate.util.formatFullDate
import com.bijthijs.chillmate.util.toLocalDate
import kotlinx.coroutines.launch

/** Port of STDTestsView: log tests per site (oral/genital/anal) and their results. */
@Composable
fun StdTestsScreen(navController: NavController) {
    val context = LocalContext.current
    val app = context.applicationContext as ChillMateApplication
    val scope = rememberCoroutineScope()
    val records by app.database.stdTestDao().observeAll().collectAsState(initial = emptyList())
    val nightEntries by app.database.nightEntryDao().observeAll().collectAsState(initial = emptyList())

    var adding by remember { mutableStateOf(false) }
    var editingId by remember { mutableStateOf<String?>(null) }
    var editOral by remember { mutableStateOf(StdResultStatus.PENDING) }
    var editGenital by remember { mutableStateOf(StdResultStatus.PENDING) }
    var editAnal by remember { mutableStateOf(StdResultStatus.PENDING) }
    var editFoundStis by remember { mutableStateOf(setOf<String>()) }
    var testDate by remember { mutableStateOf(System.currentTimeMillis()) }
    var oral by remember { mutableStateOf(StdResultStatus.PENDING) }
    var genital by remember { mutableStateOf(StdResultStatus.PENDING) }
    var anal by remember { mutableStateOf(StdResultStatus.PENDING) }
    var foundStis by remember { mutableStateOf(setOf<String>()) }
    var notes by remember { mutableStateOf("") }
    var resultPhotoPath by remember { mutableStateOf<String?>(null) }
    val photoPicker = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        uri?.let { picked ->
            com.bijthijs.chillmate.util.ImageStore.save(context, picked)?.let { path ->
                resultPhotoPath?.let { com.bijthijs.chillmate.util.ImageStore.delete(it) }
                resultPhotoPath = path
            }
        }
    }

    val anyPositive = listOf(oral, genital, anal).any { it == StdResultStatus.POSITIVE }

    ScreenScaffold(
        title = "STI tests",
        subtitle = "Regular testing is self-care, not suspicion.",
        onBack = { navController.popBackStack() }
    ) {
        ChillCard {
            Text("Testing rhythm", color = ChillColors.text, fontWeight = FontWeight.Bold)
            Text(
                "With multiple partners, every 3 months is the common advice in the Netherlands — " +
                    "free and anonymous at many sexual-health clinics. On PrEP you're usually tested at every check-up anyway.",
                color = ChillColors.secondaryText,
                fontSize = 13.sp
            )
        }

        if (!adding) {
            PrimaryButton("Log a test", onClick = { adding = true })
        } else {
            SectionTitle("New test")
            ChillCard {
                androidx.compose.foundation.layout.Row {
                    Text("Test date", color = ChillColors.text, fontSize = 14.sp, modifier = Modifier.weight(1f))
                    Text(
                        formatFullDate(testDate),
                        color = ChillColors.mint,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp,
                        modifier = Modifier.clickable {
                            val dt = testDate.toLocalDate()
                            android.app.DatePickerDialog(
                                context,
                                { _, y, m, d ->
                                    testDate = java.time.LocalDate.of(y, m + 1, d)
                                        .atTime(12, 0)
                                        .atZone(java.time.ZoneId.systemDefault())
                                        .toInstant().toEpochMilli()
                                },
                                dt.year, dt.monthValue - 1, dt.dayOfMonth
                            ).show()
                        }
                    )
                }
            }
            listOf(
                Triple("Oral", oral) { v: StdResultStatus -> oral = v },
                Triple("Genital", genital) { v: StdResultStatus -> genital = v },
                Triple("Anal", anal) { v: StdResultStatus -> anal = v }
            ).forEach { (label, value, setter) ->
                Text(label, color = ChillColors.text, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                ChipFlowRow(
                    options = StdResultStatus.entries.map { it.rawValue },
                    isSelected = { value.rawValue == it },
                    onToggle = { raw ->
                        setter(StdResultStatus.entries.first { it.rawValue == raw })
                    },
                    tint = ChillColors.iconPink
                )
            }

            if (anyPositive) {
                SectionTitle("Which STI was found?")
                ChipFlowRow(
                    options = KNOWN_STIS,
                    isSelected = { foundStis.contains(it) },
                    onToggle = {
                        foundStis = if (foundStis.contains(it)) foundStis - it else foundStis + it
                    },
                    tint = ChillColors.iconOrange
                )
                ChillCard(tint = ChillColors.iconPink.copy(alpha = 0.10f)) {
                    Text(
                        "A positive result says nothing about your worth. Most STIs are easy to treat — " +
                            "your GP or a sexual-health clinic will guide you, and partner notification can be done anonymously.",
                        color = ChillColors.secondaryText,
                        fontSize = 13.sp
                    )
                }
            }

            ChillTextField(notes, { notes = it }, "Notes (optional)")

            // Optional photo of the result document (iOS 4.0.0 parity).
            resultPhotoPath?.let { path ->
                com.bijthijs.chillmate.util.ImageStore.load(path)?.let { bitmap ->
                    androidx.compose.foundation.Image(
                        bitmap = bitmap,
                        contentDescription = null,
                        contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                        modifier = Modifier
                            .size(72.dp)
                            .clip(androidx.compose.foundation.shape.RoundedCornerShape(12.dp))
                            .clickable {
                                com.bijthijs.chillmate.util.ImageStore.delete(path)
                                resultPhotoPath = null
                            }
                    )
                    Text("Tap the photo to remove it.", color = ChillColors.tertiaryText, fontSize = 11.sp)
                }
            }
            Text(
                if (resultPhotoPath == null) "+ Add a photo of the result (optional)" else "Replace photo",
                color = ChillColors.secondaryBlue,
                fontSize = 13.sp,
                modifier = Modifier.clickable {
                    photoPicker.launch(
                        androidx.activity.result.PickVisualMediaRequest(
                            androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia.ImageOnly
                        )
                    )
                }
            )

            PrimaryButton("Save test", tint = ChillColors.mint, onClick = {
                val allPending = listOf(oral, genital, anal).all { it == StdResultStatus.PENDING }
                val record = StdTestRecord(
                    testDate = testDate,
                    oralResult = oral.rawValue,
                    genitalResult = genital.rawValue,
                    analResult = anal.rawValue,
                    foundStisJson = encodeStringList(foundStis.toList()),
                    notes = notes.trim(),
                    resultPhotoPath = resultPhotoPath
                )
                scope.launch {
                    app.database.stdTestDao().upsert(record)
                    if (allPending) {
                        // Reminder at the results-due date (testDate + 7 days, like iOS).
                        com.bijthijs.chillmate.service.ReminderScheduler.scheduleStdResultReminder(
                            context, record.resultsDueDate
                        )
                    }
                    adding = false
                    oral = StdResultStatus.PENDING
                    genital = StdResultStatus.PENDING
                    anal = StdResultStatus.PENDING
                    foundStis = emptySet()
                    notes = ""
                    resultPhotoPath = null
                }
            })
        }

        SectionTitle("History")
        if (records.isEmpty()) {
            Text("No tests logged yet.", color = ChillColors.tertiaryText, fontSize = 13.sp)
        }
        records.forEach { record ->
            ChillCard {
                Row {
                    Text(
                        formatFullDate(record.testDate),
                        color = ChillColors.text,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        "Delete",
                        color = ChillColors.iconRed,
                        fontSize = 13.sp,
                        modifier = Modifier.clickable {
                            scope.launch {
                                com.bijthijs.chillmate.data.RecentlyDeletedStore.record(
                                    app.prefs, "STI test", formatFullDate(record.testDate),
                                    "Oral ${record.oralResult} • Genital ${record.genitalResult} • Anal ${record.analResult}"
                                )
                                record.resultPhotoPath?.let {
                                    com.bijthijs.chillmate.util.ImageStore.delete(it)
                                }
                                app.database.stdTestDao().delete(record)
                            }
                        }
                    )
                }
                Text(
                    "Oral ${record.oralResult} • Genital ${record.genitalResult} • Anal ${record.analResult}",
                    color = if (record.hasPositiveResult) ChillColors.iconOrange else ChillColors.secondaryText,
                    fontSize = 13.sp
                )
                if (record.foundStis.isNotEmpty()) {
                    Text(record.foundStis.joinToString(", "), color = ChillColors.iconOrange, fontSize = 13.sp)
                }
                if (record.notes.isNotBlank()) {
                    Text(record.notes, color = ChillColors.tertiaryText, fontSize = 12.sp)
                }
                record.resultPhotoPath?.let { path ->
                    com.bijthijs.chillmate.util.ImageStore.load(path)?.let { bitmap ->
                        androidx.compose.foundation.Image(
                            bitmap = bitmap,
                            contentDescription = null,
                            contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                            modifier = Modifier
                                .size(72.dp)
                                .clip(androidx.compose.foundation.shape.RoundedCornerShape(12.dp))
                        )
                    }
                }
                if (editingId == record.id) {
                    listOf(
                        Triple("Oral", editOral) { v: StdResultStatus -> editOral = v },
                        Triple("Genital", editGenital) { v: StdResultStatus -> editGenital = v },
                        Triple("Anal", editAnal) { v: StdResultStatus -> editAnal = v }
                    ).forEach { (label, value, setter) ->
                        Text(label, color = ChillColors.text, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                        ChipFlowRow(
                            options = StdResultStatus.entries.map { it.rawValue },
                            isSelected = { value.rawValue == it },
                            onToggle = { raw -> setter(StdResultStatus.entries.first { it.rawValue == raw }) },
                            tint = ChillColors.iconPink
                        )
                    }
                    if (listOf(editOral, editGenital, editAnal).any { it == StdResultStatus.POSITIVE }) {
                        Text("Which STI was found?", color = ChillColors.text, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                        ChipFlowRow(
                            options = KNOWN_STIS,
                            isSelected = { editFoundStis.contains(it) },
                            onToggle = {
                                editFoundStis = if (editFoundStis.contains(it)) editFoundStis - it else editFoundStis + it
                            },
                            tint = ChillColors.iconOrange
                        )
                    }
                    PrimaryButton("Save results", tint = ChillColors.mint, onClick = {
                        scope.launch {
                            app.database.stdTestDao().upsert(
                                record.copy(
                                    oralResult = editOral.rawValue,
                                    genitalResult = editGenital.rawValue,
                                    analResult = editAnal.rawValue,
                                    foundStisJson = encodeStringList(editFoundStis.toList())
                                )
                            )
                            editingId = null
                        }
                    })
                } else {
                    Text(
                        "Update results",
                        color = ChillColors.mint,
                        fontSize = 13.sp,
                        modifier = Modifier.clickable {
                            editingId = record.id
                            editOral = StdResultStatus.entries.first { it.rawValue == record.oralResult }
                            editGenital = StdResultStatus.entries.first { it.rawValue == record.genitalResult }
                            editAnal = StdResultStatus.entries.first { it.rawValue == record.analResult }
                            editFoundStis = record.foundStis.toSet()
                        }
                    )
                }
                if (record.hasPositiveResult) {
                    val found = record.foundStis.joinToString(", ").ifEmpty { "an STI" }
                    val message = "Hi, I wanted to let you know that I recently had an STI test " +
                        "with a positive result for $found. It may be a good idea to get tested " +
                        "and contact your GP or a sexual-health clinic. This is a private heads-up."
                    // Partners with phone numbers from nights in the 90 days before the test.
                    val windowStart = record.testDate - 90L * 24 * 60 * 60 * 1000
                    val partners = nightEntries
                        .filter { it.date in windowStart..record.testDate }
                        .flatMap { it.partnerDetails }
                        .filter { it.phoneNumber.isNotBlank() }
                        .distinctBy { it.phoneNumber }
                    partners.forEach { partner ->
                        Text(
                            "Notify ${partner.displayName} by SMS",
                            color = ChillColors.secondaryBlue,
                            fontSize = 13.sp,
                            modifier = Modifier.clickable {
                                val sms = android.content.Intent(
                                    android.content.Intent.ACTION_SENDTO,
                                    android.net.Uri.parse("smsto:${partner.phoneNumber.filter { c -> c.isDigit() || c == '+' }}")
                                ).putExtra("sms_body", message)
                                context.startActivity(sms)
                            }
                        )
                    }
                    Text(
                        "Share notification text",
                        color = ChillColors.secondaryBlue,
                        fontSize = 13.sp,
                        modifier = Modifier.clickable {
                            val send = android.content.Intent(android.content.Intent.ACTION_SEND)
                                .setType("text/plain")
                                .putExtra(android.content.Intent.EXTRA_TEXT, message)
                            context.startActivity(android.content.Intent.createChooser(send, "Notify a partner"))
                        }
                    )
                    Text(
                        "Sending a warning is voluntary. Review and edit every message before it leaves your " +
                            "messages app. A GP or sexual-health clinic can also help with anonymous partner notification.",
                        color = ChillColors.tertiaryText,
                        fontSize = 11.sp
                    )
                }
            }
        }
    }
}
