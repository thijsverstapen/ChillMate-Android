package com.bijthijs.chillmate.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.bijthijs.chillmate.ChillMateApplication
import com.bijthijs.chillmate.data.AppPrefs
import com.bijthijs.chillmate.data.NightEntry
import com.bijthijs.chillmate.data.RiskCheckRecord
import com.bijthijs.chillmate.data.StdTestRecord
import com.bijthijs.chillmate.data.DrugDoseTimerRecord
import com.bijthijs.chillmate.data.UserProfile
import com.bijthijs.chillmate.domain.ChillInsightCalculator
import com.bijthijs.chillmate.domain.RedoseDecision
import com.bijthijs.chillmate.domain.SupportDirectory
import com.bijthijs.chillmate.ui.ChillTextField
import com.bijthijs.chillmate.ui.PrimaryButton
import com.bijthijs.chillmate.ui.ScreenScaffold
import com.bijthijs.chillmate.ui.rememberPrefString
import com.bijthijs.chillmate.ui.theme.ChillCard
import com.bijthijs.chillmate.ui.theme.ChillColors
import com.bijthijs.chillmate.ui.theme.SectionTitle
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.launch

// ── Consent & boundaries ─────────────────────────────────────────────────────

/** Port of ConsentBoundariesView: on-device boundary notes. */
@Composable
fun ConsentBoundariesScreen(navController: NavController) {
    val (want, setWant) = rememberPrefString(AppPrefs.Keys.consentBoundaryWant)
    val (no, setNo) = rememberPrefString(AppPrefs.Keys.consentBoundaryNo)
    val (phrase, setPhrase) = rememberPrefString(AppPrefs.Keys.consentCheckInPhrase)
    val (exit, setExit) = rememberPrefString(AppPrefs.Keys.consentExitPlan)

    ScreenScaffold(
        title = "Boundaries",
        subtitle = "What you want, what's off-limits, and how you can leave. Stays on-device.",
        onBack = { navController.popBackStack() }
    ) {
        ConsentMiniCard()

        SectionTitle("What I want tonight")
        ChillTextField(want, setWant, "Examples: slower pace, condoms, checking in, staying with friends", singleLine = false)
        SectionTitle("Hard no")
        ChillTextField(no, setNo, "Examples: no filming, no injection use, no certain acts, no pressure to continue", singleLine = false)
        SectionTitle("Check-in phrase")
        ChillTextField(phrase, setPhrase, "Example: ask me 'green, yellow, or red?'")
        SectionTitle("Exit plan")
        ChillTextField(exit, setExit, "Example: I can call my trusted contact, order a ride, or leave with a friend", singleLine = false)

        ChillCard(tint = ChillColors.mint.copy(alpha = 0.08f)) {
            Text(
                "Consent can be changed or withdrawn at any time. If a memory gap or consent concern " +
                    "appears later, use panic support, your trusted contact, GGD, CSG, or emergency help.",
                color = ChillColors.secondaryText,
                fontSize = 13.sp
            )
        }
    }
}

// ── Helper bridge ────────────────────────────────────────────────────────────

private fun helperSummary(
    profile: UserProfile?,
    entries: List<NightEntry>,
    timers: List<DrugDoseTimerRecord>,
    stiTests: List<StdTestRecord>,
    riskChecks: List<RiskCheckRecord>
): String {
    val now = System.currentTimeMillis()
    val cutoff = now - TimeUnit.DAYS.toMillis(90)
    val recentEntries = entries.filter { it.date >= cutoff }
    val recentTimers = timers.filter { it.startedAt >= cutoff }
    val risky = recentEntries.filter { !it.skippedNight && it.hadSex && it.substances.isNotEmpty() }
    val memoryGaps = recentEntries.count { it.reportedMemoryGap }
    val positive = stiTests.count { it.hasPositiveResult }
    val substances = ChillInsightCalculator.substanceCounts(recentEntries)
        .take(6).joinToString(", ") { "${it.label} (${it.count})" }
    val triggers = ChillInsightCalculator.triggerCounts(recentEntries)
        .take(6).joinToString(", ") { "${it.label} (${it.count})" }
    val medication = profile?.medications?.joinToString("; ") { "${it.name} ${it.dosage}".trim() }.orEmpty()

    val age = profile?.dateOfBirth?.takeIf { it > 0 }?.let {
        java.time.Period.between(
            java.time.Instant.ofEpochMilli(it).atZone(java.time.ZoneId.systemDefault()).toLocalDate(),
            java.time.LocalDate.now()
        ).years.toString()
    } ?: "Not set"

    return """
        ChillMate private helper summary
        Generated: ${com.bijthijs.chillmate.util.formatDateTime(now)}

        Profile
        Name: ${profile?.name?.ifBlank { "Not set" } ?: "Not set"}
        Age: $age
        Sex: ${profile?.sex ?: "Not set"}
        PrEP: ${if (profile?.isOnPrep == true) "Yes, ${profile.prepSchedule}" else "No / not set"}
        Medication: ${medication.ifBlank { "Not set" }}

        Past 90 days
        Nights logged: ${recentEntries.count { !it.skippedNight }}
        Logs with sex + substances: ${risky.size}
        Check-in records: ${recentTimers.size}
        Continued-after-pause records: ${recentTimers.count { it.redoseDecision == RedoseDecision.REDOSED.rawValue }}
        Memory gaps reported: $memoryGaps
        STI tests saved: ${stiTests.size}
        Positive STI tests: $positive
        Risk checks run: ${riskChecks.size}

        Patterns
        Substances: ${substances.ifBlank { "Not enough data" }}
        Triggers: ${triggers.ifBlank { "Not enough data" }}

        Talking points
        - I want help understanding my patterns without judgment.
        - I want to discuss sleep, substances, sex, consent, medication interactions, PrEP/PEP/STI care, or recovery goals.
        - I understand this export is self-reported app data and not a diagnosis.
    """.trimIndent()
}

/** Port of ProfessionalHelperBridgeView: talking points for a GP/GGD/therapist. */
@Composable
fun HelperBridgeScreen(navController: NavController) {
    val context = LocalContext.current
    val app = context.applicationContext as ChillMateApplication
    val profile by app.database.userProfileDao().observeProfile().collectAsState(initial = null)
    val entries by app.database.nightEntryDao().observeAll().collectAsState(initial = emptyList())
    val timers by app.database.drugTimerDao().observeAll().collectAsState(initial = emptyList())
    val tests by app.database.stdTestDao().observeAll().collectAsState(initial = emptyList())
    val riskChecks by app.database.riskCheckDao().observeRecent().collectAsState(initial = emptyList())

    val summary = helperSummary(profile, entries, timers, tests, riskChecks)

    ScreenScaffold(
        title = "Helper summary",
        subtitle = "Private talking points for a GP, GGD, therapist, or addiction-care worker. You decide whether to share it.",
        onBack = { navController.popBackStack() }
    ) {
        ChillCard {
            Text(
                summary,
                color = ChillColors.text,
                fontSize = 12.sp,
                fontFamily = FontFamily.Monospace
            )
        }
        PrimaryButton("Share private summary", onClick = {
            val send = Intent(Intent.ACTION_SEND)
                .setType("text/plain")
                .putExtra(Intent.EXTRA_TEXT, summary)
            context.startActivity(Intent.createChooser(send, "Share summary"))
        })
        Text(
            "Sharing sends this text to the app you pick. Nothing is shared automatically.",
            color = ChillColors.tertiaryText,
            fontSize = 12.sp
        )
    }
}

// ── Drug checking education ──────────────────────────────────────────────────

/** Port of DrugCheckingEducationView. */
@Composable
fun DrugCheckingScreen(navController: NavController) {
    val context = LocalContext.current

    ScreenScaffold(
        title = "Checking info",
        subtitle = "Test results and information reduce uncertainty, but cannot make use risk-free.",
        onBack = { navController.popBackStack() }
    ) {
        listOf(
            Triple(
                "Assume strength can vary",
                "Strength and contents can differ between batches. If you feel pressure to continue, pause and consider support before doing anything else.",
                ChillColors.secondaryBlue
            ),
            Triple(
                "Do not mix to compensate",
                "Mixing stimulants, depressants, poppers with erection medication, or unknown substances can change risk faster than expected.",
                ChillColors.iconAmber
            ),
            Triple(
                "Use the app as a pause point",
                "Check-ins, craving delay, risk checker, and the plan page are meant to slow decisions down, not approve a substance, amount, or combination.",
                ChillColors.mint
            )
        ).forEach { (title, detail, tint) ->
            ChillCard(tint = tint.copy(alpha = 0.10f)) {
                Text(title, color = ChillColors.text, fontWeight = FontWeight.Bold)
                Text(detail, color = ChillColors.secondaryText, fontSize = 13.sp)
            }
        }

        SectionTitle("Dutch information sources")
        listOf(
            "Drugsinfo (Trimbos)" to "https://www.drugsinfo.nl",
            "Trimbos drugs knowledge" to "https://www.trimbos.nl/kennis/drugs/",
            "Rijksoverheid drugs prevention" to "https://www.rijksoverheid.nl/onderwerpen/drugs/drugsgebruik-voorkomen"
        ).forEach { (title, url) ->
            ChillCard(modifier = Modifier.clickable {
                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
            }) {
                Text(title, color = ChillColors.secondaryBlue, fontWeight = FontWeight.SemiBold)
                Text(url, color = ChillColors.tertiaryText, fontSize = 11.sp)
            }
        }
    }
}

// ── Emergency card ───────────────────────────────────────────────────────────

/** Port of EmergencyCardView: a readable card for urgent moments. */
@Composable
fun EmergencyCardScreen(navController: NavController) {
    val context = LocalContext.current
    val app = context.applicationContext as ChillMateApplication
    val profile by app.database.userProfileDao().observeProfile().collectAsState(initial = null)
    val timers by app.database.drugTimerDao().observeAll().collectAsState(initial = emptyList())
    val entries by app.database.nightEntryDao().observeAll().collectAsState(initial = emptyList())

    val (contactName, setContactName) = rememberPrefString(AppPrefs.Keys.trustedContactName)
    val (contactPhone, setContactPhone) = rememberPrefString(AppPrefs.Keys.trustedContactPhone)
    val (allergies, setAllergies) = rememberPrefString(AppPrefs.Keys.emergencyAllergies)
    val (instructions, setInstructions) = rememberPrefString(
        AppPrefs.Keys.emergencyInstructions,
        "If I seem confused, overheated, unconscious, or cannot be woken, call 112."
    )

    val now = System.currentTimeMillis()
    val activeSubstances = timers.filter { it.endsAt > now }.map { it.substanceName }
        .ifEmpty { entries.firstOrNull()?.substances.orEmpty() }
        .take(5)

    val medicationText = profile?.medications?.take(4)
        ?.joinToString(", ") { "${it.name} ${it.dosage}".trim() }
        ?.ifBlank { null } ?: "No medication saved"

    ScreenScaffold(
        title = "Emergency card",
        subtitle = "A simple card for urgent moments. Only include what you're comfortable showing.",
        onBack = { navController.popBackStack() }
    ) {
        ChillCard {
            CardLine("Name", profile?.name?.ifBlank { "Not set" } ?: "Not set")
            CardLine("Medication", medicationText)
            CardLine(
                "Current substances",
                if (activeSubstances.isEmpty()) "None currently tracked" else activeSubstances.joinToString(", ")
            )
            CardLine(
                "Trusted contact",
                listOf(contactName.trim(), contactPhone.trim()).filter { it.isNotEmpty() }
                    .joinToString(", ").ifEmpty { "Not set" }
            )
        }

        SectionTitle("Trusted contact")
        ChillTextField(contactName, setContactName, "Name")
        ChillTextField(contactPhone, setContactPhone, "Phone number")

        SectionTitle("Allergies")
        ChillTextField(allergies, setAllergies, "Known allergies", singleLine = false)

        SectionTitle("Emergency instructions")
        ChillTextField(instructions, setInstructions, "Emergency instructions", singleLine = false)

        SectionTitle("Emergency number")
        val (customNumber, setCustomNumber) = rememberPrefString(AppPrefs.Keys.customEmergencyNumber)
        val country by app.prefs.stringFlow(AppPrefs.Keys.country, "Netherlands")
            .collectAsState(initial = "Netherlands")
        val defaultNumber = SupportDirectory.emergencyNumber(country)
        ChillTextField(customNumber, setCustomNumber, "Custom number (blank = $defaultNumber)")
        Text(
            "Leave blank to use your country default (112 across the EU, 999 in the UK).",
            color = ChillColors.tertiaryText,
            fontSize = 12.sp
        )

        val effectiveNumber = customNumber.trim().ifEmpty { defaultNumber }
        PrimaryButton("Call $effectiveNumber", tint = ChillColors.iconRed, onClick = {
            dial(context, effectiveNumber)
        })
        val phone = contactPhone.filter { it.isDigit() || it == '+' }
        if (phone.isNotEmpty()) {
            PrimaryButton("Call trusted contact", tint = ChillColors.secondaryBlue, onClick = {
                dial(context, phone)
            })
            LocationMessageButton(phone)
        }
    }
}

/**
 * "Text my location" — captures a one-shot coarse location on tap and opens
 * the SMS app with a maps link to the trusted contact. Nothing is sent
 * automatically.
 */
@Composable
private fun LocationMessageButton(phone: String) {
    val context = LocalContext.current
    var status by remember { mutableStateOf<String?>(null) }

    fun composeSms(lat: Double?, lng: Double?) {
        val locationPart =
            if (lat != null && lng != null) " I'm here: https://maps.google.com/?q=$lat,$lng"
            else ""
        val sms = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:$phone"))
            .putExtra("sms_body", "I could use some support right now.$locationPart")
        context.startActivity(sms)
    }

    val permissionLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            captureCoarseLocation(context) { lat, lng -> composeSms(lat, lng) }
        } else {
            status = "Location declined — sending the message without it."
            composeSms(null, null)
        }
    }

    PrimaryButton("Text my location to trusted contact", tint = ChillColors.mint, onClick = {
        permissionLauncher.launch(android.Manifest.permission.ACCESS_COARSE_LOCATION)
    })
    if (status != null) {
        Text(status ?: "", color = ChillColors.tertiaryText, fontSize = 12.sp)
    }
}

@android.annotation.SuppressLint("MissingPermission")
private fun captureCoarseLocation(
    context: android.content.Context,
    onResult: (Double?, Double?) -> Unit
) {
    try {
        val manager = context.getSystemService(android.content.Context.LOCATION_SERVICE)
            as android.location.LocationManager
        val provider = when {
            manager.isProviderEnabled(android.location.LocationManager.NETWORK_PROVIDER) ->
                android.location.LocationManager.NETWORK_PROVIDER
            manager.isProviderEnabled(android.location.LocationManager.GPS_PROVIDER) ->
                android.location.LocationManager.GPS_PROVIDER
            else -> null
        }
        if (provider == null) {
            onResult(null, null); return
        }
        if (android.os.Build.VERSION.SDK_INT >= 30) {
            manager.getCurrentLocation(
                provider, null,
                androidx.core.content.ContextCompat.getMainExecutor(context)
            ) { location -> onResult(location?.latitude, location?.longitude) }
        } else {
            val last = manager.getLastKnownLocation(provider)
            onResult(last?.latitude, last?.longitude)
        }
    } catch (e: Exception) {
        onResult(null, null)
    }
}

@Composable
private fun CardLine(title: String, value: String) {
    Text(title.uppercase(), color = ChillColors.tertiaryText, fontSize = 10.sp, fontWeight = FontWeight.Bold)
    Text(value, color = ChillColors.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
}

// ── Support directory ────────────────────────────────────────────────────────

/** Port of NetherlandsSupportDirectoryView with multi-country resources. */
@Composable
fun SupportDirectoryScreen(navController: NavController) {
    val context = LocalContext.current
    val app = context.applicationContext as ChillMateApplication
    val country by app.prefs.stringFlow(AppPrefs.Keys.country, "Netherlands")
        .collectAsState(initial = "Netherlands")
    val scope = androidx.compose.runtime.rememberCoroutineScope()

    var query by remember { mutableStateOf("") }

    val resources = SupportDirectory.resources(country).filter { resource ->
        val q = query.trim()
        q.isEmpty() || resource.title.contains(q, ignoreCase = true) ||
            resource.detail.contains(q, ignoreCase = true) ||
            resource.tags.any { it.contains(q, ignoreCase = true) }
    }

    ScreenScaffold(
        title = "Support",
        subtitle = "Crisis help, sexual health, drugs, LGBTQ+ support, and practical care.",
        onBack = { navController.popBackStack() }
    ) {
        // Country chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
        ) {
            SupportDirectory.countries.forEach { option ->
                Text(
                    option,
                    color = if (country == option) androidx.compose.ui.graphics.Color.White else ChillColors.secondaryText,
                    fontSize = 13.sp,
                    fontWeight = if (country == option) FontWeight.SemiBold else FontWeight.Normal,
                    modifier = Modifier
                        .padding(end = 8.dp)
                        .clip(RoundedCornerShape(50))
                        .background(if (country == option) ChillColors.primary else ChillColors.surfaceDark)
                        .clickable {
                            scope.launch {
                                app.prefs.setString(AppPrefs.Keys.country, option)
                            }
                        }
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                )
            }
        }

        ChillTextField(query, { query = it }, "Search support")

        resources.forEach { resource ->
            ChillCard(
                modifier = if (resource.url != null) Modifier.clickable {
                    val uri = Uri.parse(resource.url)
                    val intent = if (resource.url.startsWith("tel:")) {
                        Intent(Intent.ACTION_DIAL, uri)
                    } else {
                        Intent(Intent.ACTION_VIEW, uri)
                    }
                    context.startActivity(intent)
                } else Modifier
            ) {
                Text(resource.title, color = ChillColors.text, fontWeight = FontWeight.Bold)
                Text(resource.detail, color = ChillColors.secondaryText, fontSize = 13.sp)
                Text(resource.action, color = ChillColors.secondaryBlue, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}
