package com.bijthijs.chillmate.ui.screens

import androidx.compose.animation.core.animateFloat
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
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
import com.bijthijs.chillmate.ChillMateApplication
import com.bijthijs.chillmate.data.ProfileMedication
import com.bijthijs.chillmate.data.UserProfile
import com.bijthijs.chillmate.domain.PrepSchedule
import com.bijthijs.chillmate.domain.ProfileSex
import com.bijthijs.chillmate.domain.SexualOrientation
import com.bijthijs.chillmate.domain.SexualRole
import com.bijthijs.chillmate.ui.ChipFlowRow
import com.bijthijs.chillmate.ui.ChillTextField
import com.bijthijs.chillmate.ui.LabeledSwitch
import com.bijthijs.chillmate.ui.PrimaryButton
import com.bijthijs.chillmate.ui.ScreenScaffold
import com.bijthijs.chillmate.ui.theme.ChillCard
import com.bijthijs.chillmate.ui.theme.ChillColors
import com.bijthijs.chillmate.ui.theme.ThemeStyle
import com.bijthijs.chillmate.ui.theme.SectionTitle
import com.bijthijs.chillmate.util.formatFullDate
import java.time.LocalDate
import java.time.Period
import java.time.ZoneOffset
import kotlinx.coroutines.launch

/**
 * Port of ProfileSetupBackupImportCard: restore an encrypted backup during
 * onboarding instead of setting up from scratch. A successful restore inserts
 * the profile, which flips RootScreen straight into the main app.
 */
/**
 * iOS 4.2.0 onboarding progress: a thin bar that fills as you move through the
 * steps, with faint ticks marking each screen so the length reads at a glance.
 */
@Composable
private fun OnboardingProgressBar(step: Int, count: Int, modifier: Modifier = Modifier) {
    val target = (step + 1).toFloat() / count.coerceAtLeast(1)
    val fraction by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (ThemeStyle.reducedMotion.value) target else target,
        animationSpec = androidx.compose.animation.core.spring(
            dampingRatio = 0.82f,
            stiffness = androidx.compose.animation.core.Spring.StiffnessMediumLow
        ),
        label = "onboardingProgress"
    )
    androidx.compose.foundation.layout.Box(
        modifier = modifier
            .height(5.dp)
            .clip(RoundedCornerShape(3.dp))
            .background(androidx.compose.ui.graphics.Color.White.copy(alpha = 0.16f))
    ) {
        androidx.compose.foundation.layout.Box(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(fraction.coerceIn(0.05f, 1f))
                .clip(RoundedCornerShape(3.dp))
                .background(ChillColors.mint)
        )
        Row(modifier = Modifier.fillMaxSize()) {
            repeat(count - 1) {
                Spacer(Modifier.weight(1f))
                androidx.compose.foundation.layout.Box(
                    modifier = Modifier
                        .width(2.dp)
                        .fillMaxHeight()
                        .background(ChillColors.darkBackground.copy(alpha = 0.55f))
                )
            }
            Spacer(Modifier.weight(1f))
        }
    }
}

/** Orbiting dots around the glyph — port of the iOS "Care" step orbit animation. */
@Composable
private fun OrbitingDots() {
    val transition = androidx.compose.animation.core.rememberInfiniteTransition(label = "orbit")
    val angle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = androidx.compose.animation.core.infiniteRepeatable(
            animation = androidx.compose.animation.core.tween(6_000, easing = androidx.compose.animation.core.LinearEasing)
        ),
        label = "orbitAngle"
    )
    androidx.compose.foundation.layout.Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(110.dp),
        contentAlignment = androidx.compose.ui.Alignment.Center
    ) {
        androidx.compose.foundation.Image(
            painter = androidx.compose.ui.res.painterResource(
                com.bijthijs.chillmate.R.drawable.chillmate_glyph
            ),
            contentDescription = null,
            modifier = Modifier.size(44.dp)
        )
        listOf(
            0f to ChillColors.mint,
            120f to ChillColors.primary,
            240f to ChillColors.secondaryBlue
        ).forEach { (offset, color) ->
            val radians = Math.toRadians((angle + offset).toDouble())
            val radius = 44f
            androidx.compose.foundation.layout.Box(
                modifier = Modifier
                    .offset(
                        x = (radius * kotlin.math.cos(radians)).dp,
                        y = (radius * kotlin.math.sin(radians)).dp
                    )
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(color)
            )
        }
    }
}

/** Ping rings around the brand glyph — port of the iOS "Ready" step animation. */
@Composable
private fun PingRings() {
    val transition = androidx.compose.animation.core.rememberInfiniteTransition(label = "ping")
    val progress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = androidx.compose.animation.core.infiniteRepeatable(
            animation = androidx.compose.animation.core.tween(2_200),
            repeatMode = androidx.compose.animation.core.RepeatMode.Restart
        ),
        label = "pingProgress"
    )
    androidx.compose.foundation.layout.Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(150.dp),
        contentAlignment = androidx.compose.ui.Alignment.Center
    ) {
        listOf(0f, 0.33f, 0.66f).forEach { offset ->
            val ringProgress = (progress + offset) % 1f
            androidx.compose.foundation.layout.Box(
                modifier = Modifier
                    .size((40 + 110 * ringProgress).dp)
                    .clip(CircleShape)
                    .border(
                        1.5.dp,
                        ChillColors.mint.copy(alpha = (1f - ringProgress) * 0.5f),
                        CircleShape
                    )
            )
        }
        androidx.compose.foundation.Image(
            painter = androidx.compose.ui.res.painterResource(
                com.bijthijs.chillmate.R.drawable.chillmate_glyph
            ),
            contentDescription = null,
            modifier = Modifier.size(56.dp)
        )
    }
}

@Composable
private fun OnboardingRestoreCard() {
    val context = LocalContext.current
    val app = context.applicationContext as ChillMateApplication
    val scope = rememberCoroutineScope()
    var passphrase by remember { mutableStateOf("") }
    var status by remember { mutableStateOf<String?>(null) }

    val importLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val pass = passphrase.toCharArray()
        scope.launch {
            status = try {
                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                        ?: error("Could not read the selected file")
                    val payload = com.bijthijs.chillmate.service.BackupService.decrypt(bytes, pass)
                    com.bijthijs.chillmate.service.BackupService.restore(app.database, payload)
                    com.bijthijs.chillmate.service.BackupService.restorePrefs(app.prefs, payload)
                }
                null // profile now exists; RootScreen switches to the main app
            } catch (e: com.bijthijs.chillmate.service.BackupService.WrongPassphraseException) {
                "Could not decrypt: wrong passphrase or corrupted file."
            } catch (e: Exception) {
                "Restore failed: ${e.message}"
            }
        }
    }

    ChillCard(interactive = true) {
        Text("Already used ChillMate?", color = ChillColors.mint, fontWeight = FontWeight.Bold)
        Text(
            "Restore an encrypted backup file instead of starting over.",
            color = ChillColors.secondaryText,
            fontSize = 13.sp
        )
        ChillTextField(passphrase, { passphrase = it }, "Backup passphrase")
        PrimaryButton(
            "Choose backup file",
            tint = ChillColors.mint,
            enabled = passphrase.length >= 6,
            onClick = { importLauncher.launch(arrayOf("*/*")) }
        )
        if (status != null) {
            Text(status ?: "", color = ChillColors.iconOrange, fontSize = 12.sp)
        }
    }
}

/**
 * Port of ProfileSetupView: first-run onboarding and later profile editing.
 * The profile stays on-device and feeds body-adjusted timer durations.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileSetupScreen(existingProfile: UserProfile?, onDone: () -> Unit) {
    val app = LocalContext.current.applicationContext as ChillMateApplication
    val scope = rememberCoroutineScope()

    var name by remember(existingProfile) { mutableStateOf(existingProfile?.name ?: "") }
    var dobMillis by remember(existingProfile) {
        mutableStateOf(
            existingProfile?.dateOfBirth?.takeIf { it > 0 }
                ?: LocalDate.now().minusYears(25).atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli()
        )
    }
    var sex by remember(existingProfile) {
        mutableStateOf(existingProfile?.sex ?: ProfileSex.PREFER_NOT_TO_SAY.rawValue)
    }
    var orientation by remember(existingProfile) {
        mutableStateOf(existingProfile?.sexualOrientation ?: SexualOrientation.PREFER_NOT_TO_SAY.rawValue)
    }
    var role by remember(existingProfile) {
        mutableStateOf(existingProfile?.sexualRole ?: SexualRole.PREFER_NOT_TO_SAY.rawValue)
    }
    var onPrep by remember(existingProfile) { mutableStateOf(existingProfile?.isOnPrep ?: false) }
    var prepSchedule by remember(existingProfile) {
        mutableStateOf(existingProfile?.prepSchedule ?: PrepSchedule.DAILY.rawValue)
    }
    var weight by remember(existingProfile) {
        mutableStateOf((existingProfile?.weightKg ?: 75.0).toFloat())
    }
    var height by remember(existingProfile) {
        mutableStateOf((existingProfile?.heightCm ?: 175.0).toFloat())
    }
    var homeAddress by remember(existingProfile) {
        mutableStateOf(existingProfile?.homeAddress ?: "")
    }
    var medications by remember(existingProfile) {
        mutableStateOf(existingProfile?.medications ?: emptyList())
    }
    var newMedName by remember { mutableStateOf("") }
    var newMedDosage by remember { mutableStateOf("") }
    var newMedTakenAt by remember { mutableStateOf(java.time.LocalTime.of(9, 0)) }
    var newMedEffectiveHours by remember { mutableStateOf(8f) }
    var showDatePicker by remember { mutableStateOf(false) }
    var profileImagePath by remember(existingProfile) {
        mutableStateOf(existingProfile?.profileImagePath)
    }

    val context = LocalContext.current
    val photoPicker = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            profileImagePath?.let { com.bijthijs.chillmate.util.ImageStore.delete(it) }
            profileImagePath = com.bijthijs.chillmate.util.ImageStore.save(context, uri)
        }
    }

    val age = Period.between(
        java.time.Instant.ofEpochMilli(dobMillis).atZone(ZoneOffset.UTC).toLocalDate(),
        LocalDate.now()
    ).years
    val isAdult = age >= 18

    // Four-step onboarding (port of ProfileSetupStep); editing shows everything at once.
    val isOnboarding = existingProfile == null
    var step by remember { mutableStateOf(0) }
    val onboardingHaptics = androidx.compose.ui.platform.LocalHapticFeedback.current
    val stepTitles = listOf("Welcome", "Identity & health", "Body & safety", "Ready")
    fun show(n: Int) = !isOnboarding || step == n

    ScreenScaffold(
        title = if (isOnboarding) "Welcome to ChillMate" else "Edit profile",
        subtitle = if (isOnboarding) "Step ${step + 1} of 4 — ${stepTitles[step]}"
        else "Private by design: everything stays on this phone."
    ) {
        if (isOnboarding) {
            // iOS 4.2.0: a filling progress bar with segment ticks in place of
            // the old dots, plus a Skip control on every step but the last.
            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                OnboardingProgressBar(
                    step = step,
                    count = 4,
                    modifier = Modifier.weight(1f)
                )
                if (step < 3) {
                    Text(
                        com.bijthijs.chillmate.ui.L10n.t("Skip"),
                        color = ChillColors.tertiaryText,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .clickable { step = 3 }
                            .padding(start = 12.dp)
                    )
                }
            }
        }

        // Orbiting-dots flourish on the middle steps, stilled under Reduce Motion.
        if (isOnboarding && (step == 1 || step == 2) &&
            !com.bijthijs.chillmate.ui.theme.ThemeStyle.reducedMotion.value
        ) {
            OrbitingDots()
        }

        if (show(0) && isOnboarding) {
            ChillCard {
                Text("Before we start", color = ChillColors.text, fontWeight = FontWeight.Bold)
                Text(
                    "ChillMate is a harm-reduction companion for adults. It never judges, never shares, " +
                        "and keeps everything on this phone. It is not medical advice.",
                    color = ChillColors.secondaryText,
                    fontSize = 13.sp
                )
            }
            // iOS "Track privately" value-prop slide, folded into step 0.
            ChillCard {
                Text(
                    com.bijthijs.chillmate.ui.L10n.t("Track privately"),
                    color = ChillColors.mint,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    com.bijthijs.chillmate.ui.L10n.t("Your last 3 months, in one place"),
                    color = ChillColors.text,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
                Text(
                    com.bijthijs.chillmate.ui.L10n.t(
                        "Log the parts you want to remember, like sleep, substances, and aftercare. Then see your Chills, patterns, and wellbeing score in one private overview."
                    ),
                    color = ChillColors.secondaryText,
                    fontSize = 13.sp
                )
            }
            OnboardingRestoreCard()
        }

        if (show(0)) {
        SectionTitle("About you")
        Row {
            val bitmap = profileImagePath?.let { com.bijthijs.chillmate.util.ImageStore.load(it) }
            if (bitmap != null) {
                androidx.compose.foundation.Image(
                    bitmap = bitmap,
                    contentDescription = "Profile photo",
                    contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                )
            }
            Text(
                if (bitmap == null) "+ Add profile photo (optional)" else "Change photo",
                color = ChillColors.secondaryBlue,
                fontSize = 13.sp,
                modifier = Modifier
                    .clickable {
                        photoPicker.launch(
                            androidx.activity.result.PickVisualMediaRequest(
                                androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia.ImageOnly
                            )
                        )
                    }
            )
        }
        ChillTextField(name, { name = it }, "First name or nickname")
        ChillCard(modifier = Modifier.clickable { showDatePicker = true }) {
            Text("Date of birth", color = ChillColors.tertiaryText, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Text(
                "${formatFullDate(dobMillis)} • $age years",
                color = if (isAdult) ChillColors.text else ChillColors.iconRed,
                fontSize = 15.sp
            )
            if (!isAdult) {
                Text("ChillMate is for adults (18+).", color = ChillColors.iconRed, fontSize = 12.sp)
            }
        }

        if (showDatePicker) {
            val state = rememberDatePickerState(initialSelectedDateMillis = dobMillis)
            DatePickerDialog(
                onDismissRequest = { showDatePicker = false },
                confirmButton = {
                    TextButton(onClick = {
                        state.selectedDateMillis?.let { dobMillis = it }
                        showDatePicker = false
                    }) { Text("OK") }
                },
                dismissButton = {
                    TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
                }
            ) {
                DatePicker(state = state)
            }
        }
        } // end step 0

        if (show(1)) {
        Text("Sex", color = ChillColors.text, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
        ChipFlowRow(
            options = ProfileSex.entries.map { it.rawValue },
            isSelected = { sex == it },
            onToggle = { sex = it }
        )
        Text("Orientation", color = ChillColors.text, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
        ChipFlowRow(
            options = SexualOrientation.entries.map { it.rawValue },
            isSelected = { orientation == it },
            onToggle = { orientation = it }
        )
        Text("Role", color = ChillColors.text, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
        ChipFlowRow(
            options = SexualRole.entries.map { it.rawValue },
            isSelected = { role == it },
            onToggle = { role = it }
        )

        } // end step 1

        if (show(2)) {
        SectionTitle("Body")
        Text(
            "Used only to adjust suggested timer durations to your body.",
            color = ChillColors.tertiaryText,
            fontSize = 12.sp
        )
        ChillCard {
            Text("Weight: ${weight.toInt()} kg", color = ChillColors.secondaryText, fontSize = 13.sp)
            Slider(
                value = weight, onValueChange = { weight = it }, valueRange = 35f..180f,
                colors = SliderDefaults.colors(thumbColor = ChillColors.primary, activeTrackColor = ChillColors.primary)
            )
            Text("Height: ${height.toInt()} cm", color = ChillColors.secondaryText, fontSize = 13.sp)
            Slider(
                value = height, onValueChange = { height = it }, valueRange = 130f..220f,
                colors = SliderDefaults.colors(thumbColor = ChillColors.primary, activeTrackColor = ChillColors.primary)
            )
        }

        SectionTitle("PrEP")
        ChillCard {
            LabeledSwitch("I take PrEP", onPrep, { onPrep = it })
            if (onPrep) {
                ChipFlowRow(
                    options = PrepSchedule.entries.map { it.rawValue },
                    isSelected = { prepSchedule == it },
                    onToggle = { prepSchedule = it },
                    tint = ChillColors.mint
                )
            }
        }

        SectionTitle("Home address")
        Text(
            "Powers the one-tap Safe Route Home. Optional but worth it.",
            color = ChillColors.tertiaryText,
            fontSize = 12.sp
        )
        ChillTextField(homeAddress, { homeAddress = it }, "Street, number, city")

        SectionTitle("Medication")
        Text(
            "Saved medication is checked automatically in the combination risk checker.",
            color = ChillColors.tertiaryText,
            fontSize = 12.sp
        )
        medications.forEach { med ->
            ChillCard {
                Row {
                    Text(
                        med.name + if (med.dosage.isNotBlank()) " • ${med.dosage}" else "",
                        color = ChillColors.text,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        "Remove",
                        color = ChillColors.iconRed,
                        fontSize = 13.sp,
                        modifier = Modifier.clickable {
                            medications = medications.filterNot { it.id == med.id }
                        }
                    )
                }
                Text(
                    "Taken ${com.bijthijs.chillmate.util.formatTime(med.takenAtMillis)} • effective ~${
                        com.bijthijs.chillmate.util.formatHours(med.effectiveHours)
                    } h",
                    color = ChillColors.tertiaryText,
                    fontSize = 12.sp
                )
            }
        }
        ChillTextField(newMedName, { newMedName = it }, "Medication name")
        // Autocomplete from saved meds + known interaction categories (iOS MedicationSuggestionDatabase).
        val suggestions = com.bijthijs.chillmate.domain.MedicationSuggestionDatabase.suggestions(
            newMedName, medications.map { it.name }
        )
        if (suggestions.isNotEmpty() && suggestions.none { it.name.equals(newMedName.trim(), ignoreCase = true) }) {
            suggestions.forEach { suggestion ->
                Text(
                    "${suggestion.name} — ${suggestion.detail}",
                    color = ChillColors.secondaryBlue,
                    fontSize = 13.sp,
                    modifier = Modifier.clickable { newMedName = suggestion.name }
                )
            }
        }
        ChillTextField(newMedDosage, { newMedDosage = it }, "Dosage (optional)")
        Row {
            Text("Usually taken at", color = ChillColors.secondaryText, fontSize = 13.sp, modifier = Modifier.weight(1f))
            Text(
                String.format(java.util.Locale.US, "%02d:%02d", newMedTakenAt.hour, newMedTakenAt.minute),
                color = ChillColors.mint,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp,
                modifier = Modifier.clickable {
                    android.app.TimePickerDialog(
                        context,
                        { _, hour, minute -> newMedTakenAt = java.time.LocalTime.of(hour, minute) },
                        newMedTakenAt.hour, newMedTakenAt.minute, true
                    ).show()
                }
            )
        }
        Text(
            "Stays effective ~${newMedEffectiveHours.toInt()} h",
            color = ChillColors.secondaryText,
            fontSize = 13.sp
        )
        Slider(
            value = newMedEffectiveHours,
            onValueChange = { newMedEffectiveHours = it },
            valueRange = 1f..24f,
            colors = SliderDefaults.colors(thumbColor = ChillColors.primary, activeTrackColor = ChillColors.primary)
        )
        PrimaryButton("Add medication", tint = ChillColors.surfaceDark, onClick = {
            if (newMedName.isNotBlank()) {
                medications = medications + ProfileMedication(
                    name = newMedName.trim(),
                    dosage = newMedDosage.trim(),
                    takenAtMillis = java.time.LocalDate.now().atTime(newMedTakenAt)
                        .atZone(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli(),
                    effectiveHours = newMedEffectiveHours.toDouble()
                )
                newMedName = ""
                newMedDosage = ""
            }
        })
        } // end step 2

        if (isOnboarding && show(3)) {
            if (!ThemeStyle.reducedMotion.value) PingRings()
            ChillCard(interactive = true) {
                Text("You're set, ${name.trim().ifEmpty { "friend" }} 💜", color = ChillColors.mint, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Text(
                    "Everything you just entered stays on this phone. You can turn on gentle " +
                        "reminders, the app lock, themes, and encrypted backups any time in Settings.",
                    color = ChillColors.secondaryText,
                    fontSize = 13.sp
                )
                Text(
                    "ChillMate never judges. It's here for before, during, and after.",
                    color = ChillColors.secondaryText,
                    fontSize = 13.sp
                )
            }
        }

        // Onboarding step navigation
        if (isOnboarding) {
            Row(horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(10.dp)) {
                if (step > 0) {
                    PrimaryButton(
                        "Back",
                        tint = ChillColors.surfaceDark,
                        modifier = Modifier.weight(1f),
                        onClick = { step-- }
                    )
                }
                if (step < 3) {
                    PrimaryButton(
                        "Next",
                        enabled = step != 0 || (isAdult && name.isNotBlank()),
                        modifier = Modifier.weight(1f),
                        onClick = { step++ }
                    )
                }
            }
        }

        if (isOnboarding && step == 3) {
            // iOS 4.2.0 interactive "Your tools" slide: tap the moment you're in
            // and it springs to the top with a "Now" badge — a one-time rehearsal
            // of the self-arranging dashboard, with a soft haptic on selection.
            SectionTitle("Your tools")
            val haptics = onboardingHaptics
            var careLead by remember { mutableStateOf<String?>(null) }
            ChillCard {
                Text(
                    com.bijthijs.chillmate.ui.L10n.t("Grouped by the moment"),
                    color = ChillColors.text,
                    fontWeight = FontWeight.Bold
                )
                val ordered = CareGroups.homeGroups.sortedByDescending { it.id == careLead }
                ordered.forEach { group ->
                    val isLead = careLead == group.id
                    Row(
                        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(13.dp))
                            .background(
                                if (isLead) androidx.compose.ui.graphics.Color.White.copy(alpha = 0.10f)
                                else androidx.compose.ui.graphics.Color.Transparent
                            )
                            .clickable {
                                // Haptics and motion are separate accessibility axes;
                                // the tactile confirmation fires even under Reduce Motion.
                                haptics.performHapticFeedback(
                                    androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress
                                )
                                careLead = group.id
                            }
                            .padding(horizontal = 6.dp, vertical = 4.dp)
                    ) {
                        com.bijthijs.chillmate.ui.IconBadge(group.icon, group.tint, size = 36)
                        Spacer(Modifier.size(10.dp))
                        androidx.compose.foundation.layout.Column(modifier = Modifier.weight(1f)) {
                            Text(
                                com.bijthijs.chillmate.ui.L10n.t(group.title),
                                color = ChillColors.text,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp
                            )
                            Text(
                                com.bijthijs.chillmate.ui.L10n.t(group.subtitle),
                                color = ChillColors.tertiaryText,
                                fontSize = 11.sp
                            )
                        }
                        if (isLead) {
                            Text(
                                com.bijthijs.chillmate.ui.L10n.t("Now"),
                                color = group.tint,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Black,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(group.tint.copy(alpha = 0.22f))
                                    .padding(horizontal = 7.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
                Text(
                    com.bijthijs.chillmate.ui.L10n.t(
                        if (careLead == null) "Tap the one you're in right now"
                        else "The moment you're in rises to the top"
                    ),
                    color = ChillColors.tertiaryText,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            // iOS 4.1.0 in-wizard notification controls: pick the reminder
            // types up front; each schedules or clears immediately.
            SectionTitle("Reminders (optional)")
            ChillCard {
                val notifPermission = androidx.activity.compose.rememberLauncherForActivityResult(
                    androidx.activity.result.contract.ActivityResultContracts.RequestPermission()
                ) { granted ->
                    scope.launch {
                        app.prefs.setBool(
                            com.bijthijs.chillmate.data.AppPrefs.Keys.notificationsEnabled, granted
                        )
                        com.bijthijs.chillmate.service.ReminderScheduler.applySettings(context)
                    }
                }
                val notificationsOn by app.prefs
                    .boolFlow(com.bijthijs.chillmate.data.AppPrefs.Keys.notificationsEnabled)
                    .collectAsState(initial = false)
                LabeledSwitch(
                    label = "Gentle reminders",
                    checked = notificationsOn,
                    onCheckedChange = { enabled ->
                        if (enabled && android.os.Build.VERSION.SDK_INT >= 33 &&
                            !com.bijthijs.chillmate.service.Notifications.canPost(context)
                        ) {
                            notifPermission.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            scope.launch {
                                app.prefs.setBool(
                                    com.bijthijs.chillmate.data.AppPrefs.Keys.notificationsEnabled, enabled
                                )
                                com.bijthijs.chillmate.service.ReminderScheduler.applySettings(context)
                            }
                        }
                    },
                    subtitle = "Never a live timer — only dismissible check-ins you chose."
                )
                if (notificationsOn) {
                    listOf(
                        Triple(
                            com.bijthijs.chillmate.data.AppPrefs.Keys.weekendSafetyEnabled,
                            "Night safety check-ins",
                            "On weekend nights (12 to 6 am), a discreet \"you okay?\" with one-tap help."
                        ),
                        Triple(
                            com.bijthijs.chillmate.data.AppPrefs.Keys.safetyCheckInsEnabled,
                            "Session safety check-ins",
                            "While a dose timer runs, more noticeable check-ins with fast help."
                        ),
                        Triple(
                            com.bijthijs.chillmate.data.AppPrefs.Keys.weeklyDigestEnabled,
                            "Weekly summary",
                            "A Sunday-evening digest of your streak and score."
                        ),
                        Triple(
                            com.bijthijs.chillmate.data.AppPrefs.Keys.stiReminderEnabled,
                            "STI test reminders",
                            "A gentle reminder to test on a regular schedule."
                        )
                    ).forEach { (key, label, caption) ->
                        val checked by app.prefs.boolFlow(key).collectAsState(initial = false)
                        LabeledSwitch(
                            label = label,
                            checked = checked,
                            onCheckedChange = {
                                scope.launch {
                                    app.prefs.setBool(key, it)
                                    com.bijthijs.chillmate.service.ReminderScheduler.applySettings(context)
                                }
                            },
                            subtitle = caption
                        )
                    }
                }
            }
        }

        if (!isOnboarding || step == 3) {
        PrimaryButton(
            text = if (existingProfile == null) "Start using ChillMate" else "Save profile",
            enabled = isAdult && name.isNotBlank(),
            tint = ChillColors.mint,
            onClick = {
                val profile = (existingProfile ?: UserProfile()).copy(
                    profileImagePath = profileImagePath,
                    name = name.trim(),
                    dateOfBirth = dobMillis,
                    sex = sex,
                    sexualOrientation = orientation,
                    sexualRole = role,
                    isOnPrep = onPrep,
                    prepSchedule = prepSchedule,
                    weightKg = weight.toDouble(),
                    heightCm = height.toDouble(),
                    homeAddress = homeAddress.trim()
                ).withMedications(medications)
                // Completion haptic (iOS 4.2.0 heavy impact as the intro lands).
                onboardingHaptics.performHapticFeedback(
                    androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress
                )
                scope.launch {
                    app.database.userProfileDao().upsert(profile)
                    onDone()
                }
            }
        )
        }
    }
}
