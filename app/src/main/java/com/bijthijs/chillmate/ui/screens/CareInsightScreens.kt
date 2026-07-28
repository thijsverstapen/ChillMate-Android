package com.bijthijs.chillmate.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.bijthijs.chillmate.ChillMateApplication
import com.bijthijs.chillmate.data.AppPrefs
import com.bijthijs.chillmate.domain.ChillInsightCalculator
import com.bijthijs.chillmate.domain.RedoseDecision
import com.bijthijs.chillmate.domain.TrendCount
import com.bijthijs.chillmate.ui.ChillTextField
import com.bijthijs.chillmate.ui.PrimaryButton
import com.bijthijs.chillmate.ui.Routes
import com.bijthijs.chillmate.ui.ScreenScaffold
import com.bijthijs.chillmate.ui.rememberPrefString
import com.bijthijs.chillmate.ui.theme.ChillCard
import com.bijthijs.chillmate.ui.theme.ChillColors
import com.bijthijs.chillmate.ui.theme.SectionTitle
import com.bijthijs.chillmate.util.formatDateTime
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.delay

// ── Safety Autopilot ─────────────────────────────────────────────────────────

private data class AutopilotAction(
    val priority: Priority,
    val title: String,
    val detail: String
) {
    enum class Priority(val label: String) {
        URGENT("Urgent"), CAUTION("Caution"), SUPPORT("Support"), GOOD("Steady");

        val tint: Color
            get() = when (this) {
                URGENT -> ChillColors.red
                CAUTION -> ChillColors.orange
                SUPPORT -> ChillColors.secondaryBlue
                GOOD -> ChillColors.mint
            }
    }
}

/** Port of SafetyAutopilotView: reads your logs and surfaces what might help next. */
@Composable
fun SafetyAutopilotScreen(navController: NavController) {
    val app = LocalContext.current.applicationContext as ChillMateApplication
    val entries by app.database.nightEntryDao().observeAll().collectAsState(initial = emptyList())
    val timers by app.database.drugTimerDao().observeAll().collectAsState(initial = emptyList())
    val plans by app.database.saferSessionPlanDao().observeAll().collectAsState(initial = emptyList())

    val now = System.currentTimeMillis()
    val latestEntry = entries.firstOrNull()
    val activeTimer = timers.firstOrNull { it.endsAt > now }
    val pepEntry = entries.firstOrNull { it.suggestsPepConcern && it.pepDeadline > now }
    val streak = ChillInsightCalculator.recoveryStreakDays(entries)
    val (recentRisky, previousRisky) = ChillInsightCalculator.riskyLogTrend(entries)

    val actions = buildList {
        if (pepEntry != null) {
            val hours = maxOf(0, (pepEntry.pepDeadline - now) / 3_600_000).toInt()
            add(
                AutopilotAction(
                    AutopilotAction.Priority.URGENT, "PEP window is active",
                    com.bijthijs.chillmate.ui.L10n.tf(
                        "It has been less than 72 hours since a log that may include HIV exposure. Contact a sexual-health service, your doctor, an out-of-hours clinic, or a hospital now. About %1\$d hours remain.",
                        hours
                    )
                )
            )
        }
        if (activeTimer != null) {
            val progress = (activeTimer.effectProgress(now) * 100).toInt()
            val nudge = activeTimer.redoseNudgeIsActive(now)
            add(
                AutopilotAction(
                    if (nudge) AutopilotAction.Priority.CAUTION else AutopilotAction.Priority.SUPPORT,
                    if (nudge) "Pause before continuing" else "Check-in is active",
                    com.bijthijs.chillmate.ui.L10n.tf(
                        "%1\$s check-in is %2\$d%% through. Check water, food, body temperature, support, and whether you still feel safe.",
                        activeTimer.substanceName, progress
                    )
                )
            )
        }
        if (latestEntry?.reportedMemoryGap == true) {
            val urgent = latestEntry.memoryNeedsHelp || latestEntry.memoryConsentConcern || latestEntry.memoryInjuries
            add(
                AutopilotAction(
                    if (urgent) AutopilotAction.Priority.URGENT else AutopilotAction.Priority.CAUTION,
                    "Memory gap protocol",
                    "Keep it simple: are you safe now, hurt, missing anything, worried about consent, or " +
                        "needing help? If yes, contact someone you trust or professional support."
                )
            )
        }
        if (latestEntry != null && !latestEntry.skippedNight) {
            if (latestEntry.sleptYet && latestEntry.sleepHours < 3) {
                add(
                    AutopilotAction(
                        AutopilotAction.Priority.CAUTION, "Low sleep recovery",
                        "Less than 3 hours of sleep was logged. Keep today simple: water, food, rest, " +
                            "and avoid stacking stimulants."
                    )
                )
            }
            if (!latestEntry.aftercareDrankWater || !latestEntry.aftercareAteFood) {
                add(
                    AutopilotAction(
                        AutopilotAction.Priority.SUPPORT, "Body basics",
                        "Aftercare is incomplete. Drink water slowly and eat something gentle if you can."
                    )
                )
            }
        }
        val upcomingPlan = plans.firstOrNull {
            it.plannedDate > now && it.plannedDate < now + TimeUnit.HOURS.toMillis(36)
        }
        if (upcomingPlan == null) {
            add(
                AutopilotAction(
                    AutopilotAction.Priority.SUPPORT, "Plan before the next night",
                    "A short plan helps: ending time, transport, medication check, substance limits, " +
                        "condoms/lube, emergency contact, and boundaries."
                )
            )
        }
        if (recentRisky >= 3 && recentRisky > previousRisky) {
            add(
                AutopilotAction(
                    AutopilotAction.Priority.CAUTION, "Something may have changed",
                    com.bijthijs.chillmate.ui.L10n.tf(
                        "Risky logs increased from %1\$d to %2\$d. Look at stress, loneliness, money, housing, conflict, boredom, or breakup patterns.",
                        previousRisky, recentRisky
                    )
                )
            )
        }
        if (isEmpty()) {
            add(
                AutopilotAction(
                    AutopilotAction.Priority.GOOD, "No urgent action right now",
                    "Your recent logs do not show an urgent window right now. Keep your lock on, plan " +
                        "ahead, and use the pause tool if cravings show up."
                )
            )
        }
    }.take(5)

    ScreenScaffold(
        title = "Safety autopilot",
        subtitle = "A calm place to see what might help next.",
        onBack = { navController.popBackStack() }
    ) {
        // Status metrics
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatusMetric("Streak", "${streak}d", ChillColors.mint, Modifier.weight(1f))
            StatusMetric(
                "Risk trend", "$recentRisky/3w",
                if (recentRisky > previousRisky) ChillColors.orange else ChillColors.secondaryBlue,
                Modifier.weight(1f)
            )
            StatusMetric(
                "Timer", if (activeTimer == null) "None" else "Active",
                if (activeTimer == null) ChillColors.tertiaryText else ChillColors.secondaryBlue,
                Modifier.weight(1f)
            )
        }

        SectionTitle("Do next")
        actions.forEach { action ->
            ChillCard(tint = action.priority.tint.copy(alpha = 0.10f)) {
                Text(
                    action.priority.label.uppercase(),
                    color = action.priority.tint,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Black
                )
                Text(action.title, color = ChillColors.text, fontWeight = FontWeight.Bold)
                Text(action.detail, color = ChillColors.secondaryText, fontSize = 13.sp)
            }
        }

        SectionTitle("More support")
        PrimaryButton("Helper summary for a professional", tint = ChillColors.mint, onClick = {
            navController.navigate(Routes.HELPER_BRIDGE)
        })
        PrimaryButton("Drug-checking info", tint = ChillColors.iconAmber, onClick = {
            navController.navigate(Routes.DRUG_CHECKING)
        })

        ConsentMiniCard()
    }
}

@Composable
private fun StatusMetric(title: String, value: String, tint: Color, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(androidx.compose.foundation.shape.RoundedCornerShape(20.dp))
            .background(ChillColors.surfaceDark)
            .height(74.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(value, color = tint, fontWeight = FontWeight.Bold, fontSize = 17.sp)
        Text(title, color = ChillColors.tertiaryText, fontSize = 11.sp)
    }
}

@Composable
internal fun ConsentMiniCard() {
    ChillCard(tint = ChillColors.mint.copy(alpha = 0.08f)) {
        Text("Consent basics", color = ChillColors.mint, fontWeight = FontWeight.Bold)
        listOf(
            "Clear is better than assumed.",
            "Pressure, fear, blackout, or being unable to respond means stop.",
            "A simple check-in phrase can make boundaries easier to protect."
        ).forEach {
            Text("✓ $it", color = ChillColors.secondaryText, fontSize = 13.sp)
        }
    }
}

// ── Private insights ─────────────────────────────────────────────────────────

/** Port of PrivateInsightsView: neutral 90-day pattern signals, calculated locally. */
@Composable
fun PrivateInsightsScreen(navController: NavController) {
    val app = LocalContext.current.applicationContext as ChillMateApplication
    val allEntries by app.database.nightEntryDao().observeAll().collectAsState(initial = emptyList())
    val timers by app.database.drugTimerDao().observeAll().collectAsState(initial = emptyList())
    val journals by app.database.journalDao().observeAll().collectAsState(initial = emptyList())

    // iOS 4.0.0: selectable 30/90-day window.
    var windowDays by remember { mutableStateOf(90) }
    val cutoff = System.currentTimeMillis() - TimeUnit.DAYS.toMillis(windowDays.toLong())
    val entries = allEntries.filter { it.date >= cutoff }

    val avgSleep = entries.filter { it.sleptYet }.map { it.sleepHours }.average().takeIf { !it.isNaN() }
    val lateTimers = timers.count {
        val hour = java.time.Instant.ofEpochMilli(it.startedAt)
            .atZone(java.time.ZoneId.systemDefault()).hour
        hour in 2..6
    }

    ScreenScaffold(
        title = "Private insights",
        subtitle = "Patterns are shown as neutral signals, never as judgment. Everything here is calculated locally from your logs.",
        onBack = { navController.popBackStack() }
    ) {
        com.bijthijs.chillmate.ui.ChipFlowRow(
            options = listOf("30 days", "90 days"),
            isSelected = { (it == "30 days") == (windowDays == 30) },
            onToggle = { windowDays = if (it == "30 days") 30 else 90 }
        )

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            InsightMetric("Nights", "${entries.count { !it.skippedNight }}", ChillColors.secondaryBlue, Modifier.weight(1f))
            InsightMetric("Risky logs", "${ChillInsightCalculator.riskyLogTrend(entries).first}", ChillColors.orange, Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            InsightMetric(
                "Continued",
                "${timers.count { it.redoseDecision == RedoseDecision.REDOSED.rawValue }}",
                ChillColors.red, Modifier.weight(1f)
            )
            InsightMetric("Journal", "${journals.size}", ChillColors.mint, Modifier.weight(1f))
        }

        // Milestones: current clear streak + personal best (iOS 4.0.0).
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            MilestoneTile(
                value = ChillInsightCalculator.recoveryStreakDays(allEntries),
                label = "Current clear streak",
                tint = ChillColors.mint,
                modifier = Modifier.weight(1f)
            )
            MilestoneTile(
                value = ChillInsightCalculator.longestClearStreak(allEntries),
                label = "Personal best",
                tint = ChillColors.iconAmber,
                modifier = Modifier.weight(1f)
            )
        }

        // Recent-nights heatmap: the last 35 days, 7 per row (iOS 4.0.0).
        SectionTitle("Recent nights")
        ChillCard {
            HeatmapGrid(ChillInsightCalculator.heatmap(allEntries, 35))
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                HeatmapLegend(ChillInsightCalculator.DayLevel.CLEAR, "Clear")
                HeatmapLegend(ChillInsightCalculator.DayLevel.SUBSTANCE, "Used")
                HeatmapLegend(ChillInsightCalculator.DayLevel.RISKY, "Sex + substances")
            }
        }

        // Weekly score + nights-per-day chart (stand-ins for the iOS Swift Charts).
        run {
            val score = ChillInsightCalculator.weeklyScore(entries)
            ChillCard {
                Text("Weekly score: $score", color = ChillColors.mint, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Text(
                    "100 minus points for memory gaps, risky logs, condomless sex, and very short sleep — " +
                        "plus points for deliberately skipped nights. A signal, not a grade.",
                    color = ChillColors.tertiaryText,
                    fontSize = 12.sp
                )
            }
            val today = java.time.LocalDate.now()
            val days = (13 downTo 0).map { today.minusDays(it.toLong()) }
            val perDay = days.map { day ->
                entries.count {
                    !it.skippedNight &&
                        java.time.Instant.ofEpochMilli(it.date)
                            .atZone(java.time.ZoneId.systemDefault()).toLocalDate() == day
                }.toFloat()
            }
            SectionTitle("Nights, last 14 days")
            ChillCard {
                com.bijthijs.chillmate.ui.BarChart(
                    values = perDay,
                    labels = days.map { it.dayOfMonth.toString() },
                    tint = ChillColors.secondaryBlue
                )
            }
        }

        TrendList("What led to it?", "Add trigger tags in logs to build this map.", ChillInsightCalculator.triggerCounts(entries), ChillColors.secondaryBlue)
        TrendList("What changed?", "When risky logs increase, reasons you tag will appear here.", ChillInsightCalculator.changeReasonCounts(entries), ChillColors.orange)
        TrendList("Substances", "No substances logged in the selected window.", ChillInsightCalculator.substanceCounts(entries), ChillColors.primary)

        // Sleep after substance vs clear nights (iOS 4.0.0).
        run {
            val substanceAvg = ChillInsightCalculator.averageSleep(entries, substanceNights = true)
            val clearAvg = ChillInsightCalculator.averageSleep(entries, substanceNights = false)
            SectionTitle("Sleep patterns")
            ChillCard {
                BaselineLine(
                    "After substance nights",
                    substanceAvg?.let { String.format(java.util.Locale.US, "%.1f h", it) } ?: "—"
                )
                BaselineLine(
                    "After clear nights",
                    clearAvg?.let { String.format(java.util.Locale.US, "%.1f h", it) } ?: "—"
                )
                if (substanceAvg != null && clearAvg != null && clearAvg - substanceAvg >= 0.5) {
                    Text(
                        com.bijthijs.chillmate.ui.L10n.tf(
                            "You tend to sleep about %1\$s hours more after a clear night.",
                            String.format(java.util.Locale.US, "%.1f", clearAvg - substanceAvg)
                        ),
                        color = ChillColors.secondaryText,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        SectionTitle("Your baseline")
        ChillCard {
            BaselineLine("Average logged sleep", avgSleep?.let { String.format(java.util.Locale.US, "%.1f h", it) } ?: "Not enough data")
            BaselineLine("Late timer starts (02:00–06:00)", "$lateTimers")
            BaselineLine("Memory gaps", "${entries.count { it.reportedMemoryGap }}")
            Text(
                "Baseline means \"usual for you,\" not \"good\" or \"bad.\" The app uses this to show when something changes.",
                color = ChillColors.tertiaryText,
                fontSize = 12.sp
            )
        }
    }
}

@Composable
private fun InsightMetric(title: String, value: String, tint: Color, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(androidx.compose.foundation.shape.RoundedCornerShape(20.dp))
            .background(ChillColors.surfaceDark)
            .height(90.dp),
        horizontalAlignment = Alignment.Start,
        verticalArrangement = Arrangement.Center
    ) {
        Text("  $value", color = tint, fontWeight = FontWeight.Bold, fontSize = 24.sp)
        Text("  $title", color = ChillColors.tertiaryText, fontSize = 12.sp)
    }
}

@Composable
private fun MilestoneTile(value: Int, label: String, tint: Color, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(androidx.compose.foundation.shape.RoundedCornerShape(20.dp))
            .background(ChillColors.surfaceDark)
            .height(100.dp)
            .padding(14.dp),
        horizontalAlignment = Alignment.Start,
        verticalArrangement = Arrangement.Center
    ) {
        Text("$value", color = ChillColors.text, fontWeight = FontWeight.Bold, fontSize = 28.sp)
        Text(
            com.bijthijs.chillmate.ui.L10n.t(label),
            color = tint,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

private fun heatColor(level: ChillInsightCalculator.DayLevel): Color = when (level) {
    ChillInsightCalculator.DayLevel.NONE -> Color.White.copy(alpha = 0.10f)
    ChillInsightCalculator.DayLevel.CLEAR -> ChillColors.mint.copy(alpha = 0.85f)
    ChillInsightCalculator.DayLevel.SUBSTANCE -> ChillColors.orange.copy(alpha = 0.85f)
    ChillInsightCalculator.DayLevel.RISKY -> ChillColors.red.copy(alpha = 0.85f)
}

@Composable
private fun HeatmapGrid(levels: List<ChillInsightCalculator.DayLevel>) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        levels.chunked(7).forEach { week ->
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                week.forEach { level ->
                    androidx.compose.foundation.layout.Box(
                        modifier = Modifier
                            .weight(1f)
                            .aspectRatio(1f)
                            .clip(androidx.compose.foundation.shape.RoundedCornerShape(5.dp))
                            .background(heatColor(level))
                    )
                }
                // Pad a trailing partial week so cells keep their size.
                repeat(7 - week.size) {
                    androidx.compose.foundation.layout.Box(
                        modifier = Modifier.weight(1f).aspectRatio(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun HeatmapLegend(level: ChillInsightCalculator.DayLevel, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        androidx.compose.foundation.layout.Box(
            modifier = Modifier
                .size(10.dp)
                .clip(androidx.compose.foundation.shape.RoundedCornerShape(3.dp))
                .background(heatColor(level))
        )
        Text(
            "  " + com.bijthijs.chillmate.ui.L10n.t(label),
            color = ChillColors.secondaryText,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun BaselineLine(title: String, value: String) {
    Row {
        Text(title, color = ChillColors.text, fontSize = 14.sp, modifier = Modifier.weight(1f))
        Text(value, color = ChillColors.secondaryText, fontSize = 14.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
internal fun TrendList(title: String, emptyText: String, counts: List<TrendCount>, tint: Color) {
    SectionTitle(title)
    if (counts.isEmpty()) {
        Text(emptyText, color = ChillColors.tertiaryText, fontSize = 13.sp)
    } else {
        val top = counts.take(6)
        val max = top.maxOf { it.count }.coerceAtLeast(1)
        ChillCard {
            top.forEach { item ->
                Row {
                    Text(item.label, color = ChillColors.text, fontSize = 14.sp, modifier = Modifier.weight(1f))
                    Text("${item.count}", color = tint, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }
                com.bijthijs.chillmate.ui.ProportionBar(item.count.toFloat() / max, tint)
            }
        }
    }
}

// ── Weekly reflection ────────────────────────────────────────────────────────

/** Port of WeeklyReflectionView: the last 7 days at a glance plus gentle prompts. */
@Composable
fun WeeklyReflectionScreen(navController: NavController) {
    val app = LocalContext.current.applicationContext as ChillMateApplication
    val allEntries by app.database.nightEntryDao().observeAll().collectAsState(initial = emptyList())
    val allJournals by app.database.journalDao().observeAll().collectAsState(initial = emptyList())

    val cutoff = System.currentTimeMillis() - TimeUnit.DAYS.toMillis(7)
    val entries = allEntries.filter { it.date >= cutoff }
    val journals = allJournals.filter { it.date >= cutoff }

    ScreenScaffold(
        title = "Weekly reflection",
        subtitle = "The last 7 days, for noticing patterns without judging yourself.",
        onBack = { navController.popBackStack() }
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            InsightMetric("Nights", "${entries.count { !it.skippedNight }}", ChillColors.iconPink, Modifier.weight(1f))
            InsightMetric("Substance logs", "${entries.count { it.substances.isNotEmpty() }}", ChillColors.secondaryBlue, Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            InsightMetric("Journals", "${journals.size}", ChillColors.iconPurple, Modifier.weight(1f))
            InsightMetric("Memory gaps", "${entries.count { it.reportedMemoryGap }}", ChillColors.iconOrange, Modifier.weight(1f))
        }

        // On-device AI reflection (iOS 4.0.0): hidden when Gemini Nano is absent.
        run {
            var aiReflection by remember { mutableStateOf<String?>(null) }
            val context = LocalContext.current
            LaunchedEffect(entries.size, journals.size) {
                aiReflection = com.bijthijs.chillmate.service.AffirmationAiService.generateWeeklyReflection(
                    context = context,
                    chillCount = entries.count { !it.skippedNight },
                    substanceLogCount = entries.count { it.substances.isNotEmpty() },
                    journalCount = journals.size,
                    memoryGapCount = entries.count { it.reportedMemoryGap },
                    averageSleepHours = entries.filter { it.sleptYet && it.sleepHours > 0 }
                        .map { it.sleepHours }.average().takeIf { !it.isNaN() },
                    languageCode = com.bijthijs.chillmate.ui.L10n.language.value
                )
            }
            // iOS shows no reflection UI at all when the on-device model is
            // unavailable; only reveal the card once real text arrives (the
            // majority of Android devices without Gemini Nano show nothing,
            // rather than a loading line that flashes then vanishes).
            aiReflection?.let { text ->
                SectionTitle("This week, in a few words")
                ChillCard(tint = ChillColors.primary.copy(alpha = 0.10f)) {
                    Text(text, color = ChillColors.text, fontSize = 14.sp)
                    Text(
                        "Generated on this phone from this week's counts only. Nothing leaves your device.",
                        color = ChillColors.tertiaryText,
                        fontSize = 11.sp
                    )
                }
            }
        }

        SectionTitle("Gentle prompts")
        ChillCard(tint = ChillColors.iconPurple.copy(alpha = 0.10f)) {
            listOf(
                "What felt easier this week than expected?",
                "Was there a moment where you needed support sooner?",
                "What is one small boundary that would help next time?"
            ).forEach {
                Text("○ $it", color = ChillColors.text, fontSize = 14.sp)
            }
        }
        PrimaryButton("Write it down in the journal", tint = ChillColors.iconPurple, onClick = {
            navController.navigate(Routes.JOURNAL)
        })
    }
}

// ── Recovery mode ────────────────────────────────────────────────────────────

/** Port of RecoveryModeView: streak, goals, and common triggers — no-shame zone. */
@Composable
fun RecoveryModeScreen(navController: NavController) {
    val app = LocalContext.current.applicationContext as ChillMateApplication
    val entries by app.database.nightEntryDao().observeAll().collectAsState(initial = emptyList())

    val streak = ChillInsightCalculator.recoveryStreakDays(entries)
    val topTriggers = ChillInsightCalculator.triggerCounts(entries).take(4)

    val (goal, setGoal) = rememberPrefString(AppPrefs.Keys.recoveryGoal)
    val (supportPerson, setSupportPerson) = rememberPrefString(AppPrefs.Keys.recoverySupportPerson)
    val (commitment, setCommitment) = rememberPrefString(AppPrefs.Keys.recoveryCommitment)

    ScreenScaffold(
        title = "Recovery mode",
        subtitle = "Reducing, stopping, or a quieter stretch. A reset is information, not failure.",
        onBack = { navController.popBackStack() }
    ) {
        ChillCard(tint = ChillColors.primary.copy(alpha = 0.12f)) {
            Text("$streak", color = ChillColors.text, fontSize = 54.sp, fontWeight = FontWeight.Black)
            Text("days since logged substance use", color = ChillColors.secondaryText, fontSize = 15.sp)
        }

        ChillTextField(goal, setGoal, "My goal (e.g. no stimulant nights for two weeks)", singleLine = false)
        ChillTextField(supportPerson, setSupportPerson, "Who can I contact?", singleLine = false)
        ChillTextField(commitment, setCommitment, "What helped last time?", singleLine = false)

        PrimaryButton("Start 10-minute craving delay", onClick = {
            navController.navigate(Routes.CRAVING_DELAY)
        })

        TrendList("Common triggers", "Trigger tags from logs will appear here.", topTriggers, ChillColors.primary)
    }
}

// ── Craving delay ────────────────────────────────────────────────────────────

/** Port of CravingDelayView: a 10-minute pause orb before deciding. */
@Composable
fun CravingDelayScreen(navController: NavController) {
    val app = LocalContext.current.applicationContext as ChillMateApplication
    val timers by app.database.drugTimerDao().observeAll().collectAsState(initial = emptyList())

    var startedAt by remember { mutableStateOf<Long?>(null) }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(startedAt) {
        while (startedAt != null) {
            now = System.currentTimeMillis()
            delay(1_000)
        }
    }

    val totalSeconds = 10 * 60
    val remaining = startedAt?.let {
        maxOf(0, totalSeconds - ((now - it) / 1000).toInt())
    } ?: totalSeconds
    val latestTimer = timers.firstOrNull()

    ScreenScaffold(
        title = "Craving delay",
        subtitle = "A 10 minute pause before deciding.",
        onBack = { navController.popBackStack() }
    ) {
        if (latestTimer != null) {
            ChillCard(tint = ChillColors.secondaryBlue.copy(alpha = 0.08f)) {
                Text("Earlier log reminder", color = ChillColors.text, fontWeight = FontWeight.Bold)
                Text(
                    "${latestTimer.substanceName} was logged at ${formatDateTime(latestTimer.startedAt)}. " +
                        "Check-in progress: ${(latestTimer.effectProgress(now) * 100).toInt()}%.",
                    color = ChillColors.secondaryText,
                    fontSize = 13.sp
                )
            }
        }

        // The orb
        Box(modifier = Modifier.fillMaxWidth().height(220.dp), contentAlignment = Alignment.Center) {
            Box(
                modifier = Modifier
                    .size(160.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(
                            listOf(
                                ChillColors.primary.copy(alpha = 0.55f),
                                ChillColors.mint.copy(alpha = 0.65f)
                            )
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    String.format(java.util.Locale.US, "%02d:%02d", remaining / 60, remaining % 60),
                    color = Color.White,
                    fontSize = 34.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        Text(
            if (remaining == 0 && startedAt != null) "Pause complete. Decide slowly."
            else "Let the first urge pass before choosing.",
            color = ChillColors.secondaryText,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.fillMaxWidth(),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )

        PrimaryButton(
            if (startedAt == null) "Start 10 min pause" else "Restart pause",
            onClick = { startedAt = System.currentTimeMillis() }
        )
        PrimaryButton("Open check-in", tint = ChillColors.secondaryBlue, onClick = {
            navController.navigate(Routes.DRUG_TIMERS)
        })

        ChillCard(tint = ChillColors.primary.copy(alpha = 0.08f)) {
            Text("During the pause", color = ChillColors.text, fontWeight = FontWeight.Bold)
            Text(
                "Breathe slowly, drink water if safe, check your body, remember what was already logged, " +
                    "and ask whether waiting would protect tomorrow-you.",
                color = ChillColors.secondaryText,
                fontSize = 13.sp
            )
        }
    }
}
