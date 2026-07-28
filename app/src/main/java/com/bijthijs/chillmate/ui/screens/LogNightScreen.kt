package com.bijthijs.chillmate.ui.screens

import android.annotation.SuppressLint
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Context
import android.content.Intent
import android.location.LocationManager
import android.os.Build
import android.provider.ContactsContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.core.content.ContextCompat
import androidx.navigation.NavController
import com.bijthijs.chillmate.ChillMateApplication
import com.bijthijs.chillmate.data.NightEntry
import com.bijthijs.chillmate.data.SexPartnerRecord
import com.bijthijs.chillmate.data.encodeStringList
import com.bijthijs.chillmate.domain.ChangeReason
import com.bijthijs.chillmate.domain.ChillTrigger
import com.bijthijs.chillmate.domain.Substance
import com.bijthijs.chillmate.domain.SubstanceInteractionChecker
import com.bijthijs.chillmate.service.ReminderScheduler
import com.bijthijs.chillmate.ui.ChipFlowRow
import com.bijthijs.chillmate.ui.ChillTextField
import com.bijthijs.chillmate.ui.LabeledSwitch
import com.bijthijs.chillmate.ui.PrimaryButton
import com.bijthijs.chillmate.ui.ScreenScaffold
import com.bijthijs.chillmate.ui.theme.ChillCard
import com.bijthijs.chillmate.ui.theme.ChillColors
import com.bijthijs.chillmate.ui.theme.SectionTitle
import com.bijthijs.chillmate.util.formatDateTime
import com.bijthijs.chillmate.util.formatHours
import com.bijthijs.chillmate.util.toEpochMillis
import com.bijthijs.chillmate.util.toLocalDateTime
import kotlinx.coroutines.launch

/**
 * Port of LogNightSheet. One scrolling form covering both modes:
 * "I used" (full night log) and "I didn't use" (skipped night with reasons).
 */
@Composable
fun LogNightScreen(navController: NavController, entryId: String? = null) {
    val context = LocalContext.current
    val app = context.applicationContext as ChillMateApplication
    val scope = rememberCoroutineScope()

    var editingEntry by remember { mutableStateOf<NightEntry?>(null) }
    var tracked by remember { mutableStateOf(true) }
    var startMillis by remember { mutableLongStateOf(System.currentTimeMillis() - 4L * 60 * 60 * 1000) }
    var endMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var selectedSubstances by remember { mutableStateOf(setOf<String>()) }
    var injectedSubstances by remember { mutableStateOf(setOf<String>()) }
    var selectedTriggers by remember { mutableStateOf(setOf<String>()) }
    var selectedReasons by remember { mutableStateOf(setOf<String>()) }
    var hadSex by remember { mutableStateOf(false) }
    var partners by remember { mutableStateOf(listOf<SexPartnerRecord>()) }
    var usedCondom by remember { mutableStateOf(false) }
    var wasPenetrated by remember { mutableStateOf(false) }
    var reportedMemoryGap by remember { mutableStateOf(false) }
    var memorySafeNow by remember { mutableStateOf(false) }
    var memoryConsentConcern by remember { mutableStateOf(false) }
    var memoryNotes by remember { mutableStateOf("") }
    var sleptYet by remember { mutableStateOf(false) }
    var sleepHours by remember { mutableStateOf(6f) }
    var locationName by remember { mutableStateOf("") }
    var latitude by remember { mutableStateOf<Double?>(null) }
    var longitude by remember { mutableStateOf<Double?>(null) }
    var locationStatus by remember { mutableStateOf<String?>(null) }
    var note by remember { mutableStateOf("") }

    // Contact picker for partner records (system picker, no contacts permission needed).
    val contactLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val uri = result.data?.data ?: return@rememberLauncherForActivityResult
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val nameIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
                val numberIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
                partners = partners + SexPartnerRecord(
                    name = if (nameIdx >= 0) cursor.getString(nameIdx).orEmpty() else "",
                    phoneNumber = if (numberIdx >= 0) cursor.getString(numberIdx).orEmpty() else ""
                )
            }
        }
    }

    // Optional coarse location capture — only on tap, never in the background.
    val locationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            captureLocation(context) { lat, lng, status ->
                latitude = lat; longitude = lng; locationStatus = status
                if (lat != null && lng != null) {
                    reverseGeocode(context, lat, lng) { placeName ->
                        if (placeName != null && locationName.isBlank()) locationName = placeName
                    }
                }
            }
        } else {
            locationStatus = "Location permission declined — you can type a place name instead."
        }
    }

    // Edit mode: prefill everything from the existing entry.
    androidx.compose.runtime.LaunchedEffect(entryId) {
        val existing = entryId?.let { app.database.nightEntryDao().byId(it) } ?: return@LaunchedEffect
        editingEntry = existing
        tracked = !existing.skippedNight
        startMillis = existing.startDate
        endMillis = existing.endDate
        selectedSubstances = existing.substances.toSet()
        injectedSubstances = existing.injectionSubstances.toSet()
        selectedTriggers = existing.triggerTags.map { it.rawValue }.toSet()
        selectedReasons = existing.changeReasons.map { it.rawValue }.toSet()
        hadSex = existing.hadSex
        partners = existing.partnerDetails
        usedCondom = existing.usedCondom
        wasPenetrated = existing.wasPenetrated
        reportedMemoryGap = existing.reportedMemoryGap
        memorySafeNow = existing.memorySafeNow
        memoryConsentConcern = existing.memoryConsentConcern
        memoryNotes = existing.memoryNotes
        sleptYet = existing.sleptYet
        sleepHours = existing.sleepHours.toFloat().coerceIn(0f, 14f)
        locationName = existing.locationName
        latitude = existing.locationLatitude
        longitude = existing.locationLongitude
        note = existing.note
    }

    val selectedSubstanceEnums = selectedSubstances
        .mapNotNull { Substance.fromRaw(it) }
        .toSet()
    val interactionWarnings = SubstanceInteractionChecker.warnings(selectedSubstanceEnums)

    ScreenScaffold(
        title = if (editingEntry == null) "Log a night" else "Edit night",
        subtitle = "Private reflection, not judgement.",
        onBack = { navController.popBackStack() }
    ) {
        ChipFlowRow(
            options = listOf("I used", "I didn't use"),
            isSelected = { (it == "I used") == tracked },
            onToggle = { tracked = it == "I used" },
            tint = ChillColors.mint
        )

        SectionTitle("When?")
        ChillCard {
            DateTimeRow("From", startMillis) { startMillis = it; if (endMillis < it) endMillis = it }
            DateTimeRow("Until", endMillis) { endMillis = maxOf(it, startMillis) }
        }

        if (tracked) {
            SectionTitle("What was involved?")
            ChipFlowRow(
                options = Substance.entries.map { it.rawValue },
                isSelected = { selectedSubstances.contains(it) },
                onToggle = {
                    selectedSubstances =
                        if (selectedSubstances.contains(it)) selectedSubstances - it
                        else selectedSubstances + it
                }
            )

            if (interactionWarnings.isNotEmpty()) {
                ChillCard(tint = interactionWarnings.first().level.color.copy(alpha = 0.14f)) {
                    interactionWarnings.forEach { warning ->
                        Text(
                            warning.level.label,
                            color = warning.level.color,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                        Text(com.bijthijs.chillmate.ui.L10n.t(warning.warning), color = ChillColors.secondaryText, fontSize = 13.sp)
                    }
                }
            }

            if (selectedSubstances.isNotEmpty()) {
                SectionTitle("Injected anything?")
                ChipFlowRow(
                    options = selectedSubstances.toList(),
                    isSelected = { injectedSubstances.contains(it) },
                    onToggle = {
                        injectedSubstances =
                            if (injectedSubstances.contains(it)) injectedSubstances - it
                            else injectedSubstances + it
                    },
                    tint = ChillColors.iconRed
                )
            }

            SectionTitle("What set the night off?")
            ChipFlowRow(
                options = ChillTrigger.entries.map { it.rawValue },
                isSelected = { selectedTriggers.contains(it) },
                onToggle = {
                    selectedTriggers =
                        if (selectedTriggers.contains(it)) selectedTriggers - it
                        else selectedTriggers + it
                },
                tint = ChillColors.secondaryBlue
            )

            SectionTitle("Sex")
            ChillCard {
                LabeledSwitch("There was sex", hadSex, { hadSex = it })
                if (hadSex) {
                    LabeledSwitch("Condom used", usedCondom, { usedCondom = it })
                    LabeledSwitch("I was penetrated", wasPenetrated, { wasPenetrated = it })

                    Text("Partners (${maxOf(partners.size, 1)})", color = ChillColors.text, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                    partners.forEach { partner ->
                        Row {
                            Text(
                                partner.displayName + if (partner.phoneNumber.isNotBlank()) " • ${partner.phoneNumber}" else "",
                                color = ChillColors.secondaryText,
                                fontSize = 13.sp,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                "Remove",
                                color = ChillColors.iconRed,
                                fontSize = 12.sp,
                                modifier = Modifier.clickable {
                                    partners = partners.filterNot { it.id == partner.id }
                                }
                            )
                        }
                        // Per-partner exposure flags — these feed the PEP-window heuristic.
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            PartnerFlag("They were penetrated", partner.theyWerePenetrated) {
                                partners = partners.map {
                                    if (it.id == partner.id) it.copy(theyWerePenetrated = !it.theyWerePenetrated) else it
                                }
                            }
                            PartnerFlag("I was penetrated", partner.userWasPenetrated) {
                                partners = partners.map {
                                    if (it.id == partner.id) it.copy(userWasPenetrated = !it.userWasPenetrated) else it
                                }
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            "+ Add from contacts",
                            color = ChillColors.mint,
                            fontSize = 13.sp,
                            modifier = Modifier.clickable {
                                contactLauncher.launch(
                                    Intent(Intent.ACTION_PICK).setType(
                                        ContactsContract.CommonDataKinds.Phone.CONTENT_TYPE
                                    )
                                )
                            }
                        )
                        Text(
                            "+ Add unnamed",
                            color = ChillColors.secondaryBlue,
                            fontSize = 13.sp,
                            modifier = Modifier.clickable {
                                partners = partners + SexPartnerRecord()
                            }
                        )
                    }
                    Text(
                        "Saving partners makes anonymous notification possible later if a test comes back positive.",
                        color = ChillColors.tertiaryText,
                        fontSize = 11.sp
                    )

                    if (!usedCondom || wasPenetrated) {
                        Text(
                            "If you're worried about HIV exposure, PEP works best within 72 hours. " +
                                "Emergency numbers are under Care tools.",
                            color = ChillColors.iconAmber,
                            fontSize = 12.sp
                        )
                    }
                }
            }

            SectionTitle("Memory check")
            ChillCard {
                LabeledSwitch("There's a gap in my memory", reportedMemoryGap, { reportedMemoryGap = it })
                if (reportedMemoryGap) {
                    LabeledSwitch("I feel safe right now", memorySafeNow, { memorySafeNow = it })
                    LabeledSwitch("I have a consent concern", memoryConsentConcern, { memoryConsentConcern = it })
                    ChillTextField(memoryNotes, { memoryNotes = it }, "What do you remember?", singleLine = false)
                    if (memoryConsentConcern) {
                        Text(
                            "You deserve support. The Sexual Assault Center (Centrum Seksueel Geweld) " +
                                "is at 0800-0188, free and confidential.",
                            color = ChillColors.iconPink,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        } else {
            SectionTitle("What was going on?")
            Text(
                "Logging a night where you chose not to use is a win worth recording.",
                color = ChillColors.secondaryText,
                fontSize = 13.sp
            )
            ChipFlowRow(
                options = ChangeReason.entries.map { it.rawValue },
                isSelected = { selectedReasons.contains(it) },
                onToggle = {
                    selectedReasons =
                        if (selectedReasons.contains(it)) selectedReasons - it
                        else selectedReasons + it
                },
                tint = ChillColors.mint
            )
        }

        SectionTitle("Sleep")
        ChillCard {
            LabeledSwitch("I've slept since", sleptYet, { sleptYet = it })
            if (sleptYet) {
                Text(
                    "${formatHours(sleepHours.toDouble())} h",
                    color = ChillColors.secondaryText,
                    fontSize = 13.sp
                )
                Slider(
                    value = sleepHours,
                    onValueChange = { sleepHours = it },
                    valueRange = 0f..14f,
                    steps = 27,
                    colors = SliderDefaults.colors(
                        thumbColor = ChillColors.primary,
                        activeTrackColor = ChillColors.primary
                    )
                )
            }
        }

        SectionTitle("Where?")
        ChillTextField(locationName, { locationName = it }, "Place name (optional)")
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                if (latitude != null) "📍 Location saved (${"%.3f".format(latitude)}, ${"%.3f".format(longitude)})"
                else "📍 Use my current location",
                color = if (latitude != null) ChillColors.mint else ChillColors.secondaryBlue,
                fontSize = 13.sp,
                modifier = Modifier.clickable {
                    locationPermissionLauncher.launch(android.Manifest.permission.ACCESS_COARSE_LOCATION)
                }
            )
            if (latitude != null) {
                Text(
                    "Clear",
                    color = ChillColors.tertiaryText,
                    fontSize = 13.sp,
                    modifier = Modifier.clickable { latitude = null; longitude = null; locationStatus = null }
                )
            }
        }
        if (locationStatus != null) {
            Text(locationStatus ?: "", color = ChillColors.tertiaryText, fontSize = 12.sp)
        }

        ChillTextField(note, { note = it }, "Anything else to remember (optional)", singleLine = false)

        PrimaryButton(
            text = if (editingEntry == null) "Save night" else "Save changes",
            onClick = {
                val base = editingEntry ?: NightEntry()
                val entry = base.copy(
                    date = startMillis,
                    startDate = startMillis,
                    endDate = endMillis,
                    hadSex = tracked && hadSex,
                    partnerCount = maxOf(partners.size, 1),
                    usedCondom = usedCondom,
                    wasPenetrated = wasPenetrated,
                    partnerDetailsJson = NightEntry.encodePartners(if (tracked && hadSex) partners else emptyList()),
                    skippedNight = !tracked,
                    substancesJson = encodeStringList(if (tracked) selectedSubstances.toList() else emptyList()),
                    injectionSubstancesJson = encodeStringList(if (tracked) injectedSubstances.toList() else emptyList()),
                    triggerTagsJson = encodeStringList(if (tracked) selectedTriggers.toList() else emptyList()),
                    changeReasonsJson = encodeStringList(if (!tracked) selectedReasons.toList() else emptyList()),
                    reportedMemoryGap = tracked && reportedMemoryGap,
                    memorySafeNow = memorySafeNow,
                    memoryConsentConcern = memoryConsentConcern,
                    memoryNotes = memoryNotes,
                    sleptYet = sleptYet,
                    sleepHours = if (sleptYet) sleepHours.toDouble() else 0.0,
                    locationName = locationName.trim(),
                    locationLatitude = latitude,
                    locationLongitude = longitude,
                    note = note.trim()
                )
                scope.launch {
                    app.database.nightEntryDao().upsert(entry)
                    if (tracked && editingEntry == null) {
                        // Gentle follow-ups; the workers skip themselves if
                        // notifications are off or aftercare is already done.
                        ReminderScheduler.scheduleAftercareReminder(context, entry.id)
                        ReminderScheduler.scheduleFollowUp48h(context)
                        // Time-critical PEP-window nudges if this log suggests exposure.
                        if (entry.suggestsPepConcern) {
                            ReminderScheduler.schedulePEPWindowReminders(context, entry.pepDeadline)
                        }
                    }
                    // Positive reinforcement for a good night's sleep.
                    if (sleptYet) ReminderScheduler.schedulePositiveSleepReminder(context, entry.sleepHours)
                    navController.popBackStack()
                }
            },
            tint = ChillColors.mint
        )
    }
}

@Composable
private fun PartnerFlag(label: String, selected: Boolean, onToggle: () -> Unit) {
    Text(
        text = (if (selected) "✓ " else "○ ") + com.bijthijs.chillmate.ui.L10n.t(label),
        color = if (selected) ChillColors.mint else ChillColors.tertiaryText,
        fontSize = 12.sp,
        modifier = Modifier.clickable(onClick = onToggle)
    )
}

/** Resolve coordinates to a short place name via the system Geocoder. */
private fun reverseGeocode(
    context: Context,
    lat: Double,
    lng: Double,
    onResult: (String?) -> Unit
) {
    try {
        val geocoder = android.location.Geocoder(context)
        fun nameOf(address: android.location.Address?): String? =
            address?.let {
                listOfNotNull(it.thoroughfare ?: it.featureName, it.locality)
                    .joinToString(", ").ifBlank { null }
            }
        if (Build.VERSION.SDK_INT >= 33) {
            geocoder.getFromLocation(lat, lng, 1) { addresses ->
                onResult(nameOf(addresses.firstOrNull()))
            }
        } else {
            @Suppress("DEPRECATION")
            onResult(nameOf(geocoder.getFromLocation(lat, lng, 1)?.firstOrNull()))
        }
    } catch (e: Exception) {
        onResult(null)
    }
}

@Composable
private fun DateTimeRow(label: String, millis: Long, onChange: (Long) -> Unit) {
    val context = LocalContext.current
    Row {
        Text(label, color = ChillColors.text, fontSize = 14.sp, modifier = Modifier.weight(1f))
        Text(
            formatDateTime(millis),
            color = ChillColors.mint,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.clickable { pickDateTime(context, millis, onChange) }
        )
    }
}

private fun pickDateTime(context: Context, current: Long, onChange: (Long) -> Unit) {
    val dt = current.toLocalDateTime()
    DatePickerDialog(
        context,
        { _, year, month, day ->
            TimePickerDialog(
                context,
                { _, hour, minute ->
                    onChange(
                        dt.withYear(year).withMonth(month + 1).withDayOfMonth(day)
                            .withHour(hour).withMinute(minute).toEpochMillis()
                    )
                },
                dt.hour, dt.minute, true
            ).show()
        },
        dt.year, dt.monthValue - 1, dt.dayOfMonth
    ).show()
}

@SuppressLint("MissingPermission")
private fun captureLocation(context: Context, onResult: (Double?, Double?, String?) -> Unit) {
    try {
        val manager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        val provider = when {
            manager.isProviderEnabled(LocationManager.NETWORK_PROVIDER) -> LocationManager.NETWORK_PROVIDER
            manager.isProviderEnabled(LocationManager.GPS_PROVIDER) -> LocationManager.GPS_PROVIDER
            else -> null
        }
        if (provider == null) {
            onResult(null, null, "Location is turned off on this phone.")
            return
        }
        if (Build.VERSION.SDK_INT >= 30) {
            manager.getCurrentLocation(provider, null, ContextCompat.getMainExecutor(context)) { location ->
                if (location != null) onResult(location.latitude, location.longitude, null)
                else onResult(null, null, "Could not determine location right now.")
            }
        } else {
            val last = manager.getLastKnownLocation(provider)
            if (last != null) onResult(last.latitude, last.longitude, null)
            else onResult(null, null, "Could not determine location right now.")
        }
    } catch (e: Exception) {
        onResult(null, null, "Could not determine location right now.")
    }
}
