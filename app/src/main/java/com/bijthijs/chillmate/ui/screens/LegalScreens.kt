package com.bijthijs.chillmate.ui.screens

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.bijthijs.chillmate.ui.ScreenScaffold
import com.bijthijs.chillmate.ui.theme.ChillCard
import com.bijthijs.chillmate.ui.theme.ChillColors

/** Port of LegalViews.swift, with the Apple-specific rows rewritten for Android. */

@Composable
private fun LegalCard(title: String, rows: List<String>) {
    ChillCard {
        Text(com.bijthijs.chillmate.ui.L10n.t(title), color = ChillColors.text, fontWeight = FontWeight.Bold)
        rows.forEach {
            Text("✓ ${com.bijthijs.chillmate.ui.L10n.t(it)}", color = ChillColors.secondaryText, fontSize = 13.sp)
        }
    }
}

@Composable
fun PrivacyPolicyScreen(navController: NavController) {
    ScreenScaffold(
        title = "Privacy Policy",
        subtitle = "Plain-language privacy summary.",
        onBack = { navController.popBackStack() }
    ) {
        LegalCard(
            "What ChillMate can save",
            listOf(
                "Your profile, photo, medication notes, trusted contact, home address, settings, and preferences.",
                "Private logs, sleep notes, STI test records, plans, journal entries, risk checks, check-ins, and emergency-card details.",
                "Optional information you choose to add from your photo library or location."
            )
        )
        LegalCard(
            "How it is used",
            listOf(
                "To show your private overview, reminders, aftercare prompts, STI follow-ups, emergency shortcuts, and wellbeing reflections.",
                "To create passphrase-encrypted backups only when you export one yourself.",
                "Never for ads, analytics, or profiling — ChillMate never sends your data anywhere."
            )
        )
        LegalCard(
            "What ChillMate does not do",
            listOf(
                "No ads, no selling personal information, and no sharing health or sexual-health details for marketing.",
                "No connection to Health Connect or any health platform on this phone.",
                "No medical diagnosis, treatment decisions, dosage advice, or confirmation that a substance, amount, or combination is safe.",
                "Messages to contacts are created only when you choose to send them."
            )
        )
        LegalCard(
            "Control and deletion",
            listOf(
                "You can delete logs, plans, STI tests, timers, risk checks, journal entries, and all data inside the app.",
                "Android permission controls remain available in system settings for Notifications and Location.",
                "If you need urgent help, do not wait for the app. Call local emergency services."
            )
        )
    }
}

@Composable
fun TermsScreen(navController: NavController) {
    ScreenScaffold(
        title = "Terms",
        subtitle = "Use ChillMate as a private wellbeing and reflection tool.",
        onBack = { navController.popBackStack() }
    ) {
        ChillCard(tint = ChillColors.iconAmber.copy(alpha = 0.10f)) {
            Text("Not medical advice", color = ChillColors.iconAmber, fontWeight = FontWeight.Bold)
            Text(
                "ChillMate is a harm-reduction and reflection companion. It cannot confirm that any " +
                    "substance, amount, or combination is safe, and it is not a substitute for " +
                    "professional medical care.",
                color = ChillColors.secondaryText,
                fontSize = 13.sp
            )
        }
        LegalCard(
            "Age and app use",
            listOf(
                "ChillMate is intended for adults only.",
                "You are responsible for deciding what information you save and who you share it with."
            )
        )
        LegalCard(
            "Safety boundaries",
            listOf(
                "ChillMate does not encourage substance use, sex, or mixing substances.",
                "ChillMate does not provide dosing, medical, legal, or emergency-services advice.",
                "Emergency guidance is intentionally simple: if there is immediate danger, call local emergency services."
            )
        )
        LegalCard(
            "Professional support",
            listOf(
                "Use the Support directory for sexual-health, crisis, addiction-care, and practical support resources.",
                "For STI, PrEP, PEP, medication, mental-health, or substance concerns, contact a GP, GGD, pharmacist, clinician, counselor, or other qualified professional.",
                "The app can help organize notes for a conversation, but it cannot replace that conversation."
            )
        )
        LegalCard(
            "Information & sources",
            listOf(
                "All wellbeing and harm-reduction information in ChillMate is compiled from verified, official public-health sources.",
                "It is reviewed and updated from time to time as those sources change or new information becomes available.",
                "ChillMate and its maker are not liable in any way for any decision, action, or outcome based on the app. Always confirm anything important with a qualified professional or official service."
            )
        )
    }
}
