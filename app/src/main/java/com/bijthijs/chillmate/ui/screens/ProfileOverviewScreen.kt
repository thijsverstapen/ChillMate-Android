package com.bijthijs.chillmate.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.bijthijs.chillmate.ChillMateApplication
import com.bijthijs.chillmate.domain.ChillInsightCalculator
import com.bijthijs.chillmate.domain.DailyRecoveryScore
import com.bijthijs.chillmate.ui.PrimaryButton
import com.bijthijs.chillmate.ui.Routes
import com.bijthijs.chillmate.ui.ScoreRing
import com.bijthijs.chillmate.ui.ScreenScaffold
import com.bijthijs.chillmate.ui.theme.ChillCard
import com.bijthijs.chillmate.ui.theme.ChillColors
import com.bijthijs.chillmate.ui.theme.SectionTitle
import com.bijthijs.chillmate.util.ImageStore
import com.bijthijs.chillmate.util.formatFullDate
import java.time.LocalDate
import java.time.Period
import java.time.ZoneId

/** Port of ProfileOverviewView: profile, stats, and score factors in one place. */
@Composable
fun ProfileOverviewScreen(navController: NavController) {
    val app = LocalContext.current.applicationContext as ChillMateApplication
    val profile by app.database.userProfileDao().observeProfile().collectAsState(initial = null)
    val entries by app.database.nightEntryDao().observeAll().collectAsState(initial = emptyList())
    val journals by app.database.journalDao().observeAll().collectAsState(initial = emptyList())

    val streak = ChillInsightCalculator.recoveryStreakDays(entries)
    val score = remember(entries) { DailyRecoveryScore(entries, streak) }

    val age = profile?.dateOfBirth?.takeIf { it > 0 }?.let {
        Period.between(
            java.time.Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).toLocalDate(),
            LocalDate.now()
        ).years
    }

    ScreenScaffold(
        title = "Your profile",
        subtitle = "Keep the details that shape your private overview up to date.",
        onBack = { navController.popBackStack() }
    ) {
        ChillCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                val bitmap = profile?.profileImagePath?.let { ImageStore.load(it) }
                if (bitmap != null) {
                    Image(
                        bitmap = bitmap,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                    )
                    Spacer(Modifier.width(14.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        profile?.name?.ifBlank { "No name set" } ?: "No profile",
                        color = ChillColors.text,
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp
                    )
                    if (age != null) {
                        Text("$age years", color = ChillColors.secondaryText, fontSize = 13.sp)
                    }
                }
                ScoreRing(
                    score = score.displayValue,
                    label = score.label,
                    emoji = score.emoji,
                    modifier = Modifier.width(120.dp),
                    size = 96
                )
            }
        }

        SectionTitle("Score factors")
        ChillCard {
            score.factors.forEach { factor ->
                Row {
                    Text(factor.name, color = ChillColors.text, fontSize = 14.sp, modifier = Modifier.weight(1f))
                    Text(factor.caption, color = ChillColors.secondaryText, fontSize = 13.sp)
                }
            }
        }

        SectionTitle("Your numbers")
        ChillCard {
            OverviewLine("Recovery streak", "$streak days")
            OverviewLine("Nights logged", "${entries.count { !it.skippedNight }}")
            OverviewLine("Nights deliberately skipped", "${entries.count { it.skippedNight }}")
            OverviewLine("Journal reflections", "${journals.size}")
        }

        val p = profile
        if (p != null) {
            SectionTitle("Details")
            ChillCard {
                OverviewLine("Sex", p.sex)
                OverviewLine("Orientation", p.sexualOrientation)
                OverviewLine("Role", p.sexualRole)
                OverviewLine("PrEP", if (p.isOnPrep) p.prepSchedule else "Not on PrEP")
                OverviewLine("Body", "${p.weightKg.toInt()} kg • ${p.heightCm.toInt()} cm")
                if (p.homeAddress.isNotBlank()) OverviewLine("Home", p.homeAddress)
                if (p.medications.isNotEmpty()) {
                    OverviewLine("Medication", p.medications.joinToString(", ") { it.name })
                }
                OverviewLine("Profile since", formatFullDate(p.createdAt))
            }
        }

        PrimaryButton("Edit profile", onClick = { navController.navigate(Routes.PROFILE_EDIT) })
    }
}

@Composable
private fun OverviewLine(title: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth()) {
        Text(
            com.bijthijs.chillmate.ui.L10n.t(title),
            color = ChillColors.tertiaryText,
            fontSize = 13.sp,
            modifier = Modifier.weight(1f)
        )
        Text(
            com.bijthijs.chillmate.ui.L10n.t(value),
            color = ChillColors.text,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}
