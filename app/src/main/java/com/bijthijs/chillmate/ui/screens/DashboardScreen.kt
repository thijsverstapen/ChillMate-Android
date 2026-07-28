package com.bijthijs.chillmate.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Emergency
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.NearMe
import androidx.compose.material.icons.filled.NoteAdd
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.animation.core.animateFloat
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.draw.clip
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.bijthijs.chillmate.ChillMateApplication
import com.bijthijs.chillmate.data.UserProfile
import com.bijthijs.chillmate.domain.Substance
import com.bijthijs.chillmate.domain.SubstanceInteractionChecker
import com.bijthijs.chillmate.ui.IconBadge
import com.bijthijs.chillmate.ui.Routes
import com.bijthijs.chillmate.ui.ScreenScaffold
import com.bijthijs.chillmate.ui.theme.ChillCard
import com.bijthijs.chillmate.ui.theme.ChillColors
import com.bijthijs.chillmate.ui.theme.SectionTitle
import com.bijthijs.chillmate.util.formatDay
import com.bijthijs.chillmate.util.formatRemaining
import java.time.LocalTime
import kotlinx.coroutines.delay

@Composable
fun DashboardScreen(navController: NavController) {
    val app = LocalContext.current.applicationContext as ChillMateApplication
    val profile by app.database.userProfileDao().observeProfile().collectAsState(initial = null)
    val timers by app.database.drugTimerDao().observeAll().collectAsState(initial = emptyList())
    val entries by app.database.nightEntryDao().observeAll().collectAsState(initial = emptyList())
    val plans by app.database.saferSessionPlanDao().observeAll().collectAsState(initial = emptyList())
    val tests by app.database.stdTestDao().observeAll().collectAsState(initial = emptyList())
    val journals by app.database.journalDao().observeAll().collectAsState(initial = emptyList())

    // In-app ticking only: no background service, no persistent notification.
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = System.currentTimeMillis()
            delay(1_000)
        }
    }

    val activeTimers = timers.filter { it.endsAt > now }
    val activeSubstances = activeTimers
        .mapNotNull { Substance.fromRaw(it.substanceName) }
        .toSet()
    val interactionWarnings = SubstanceInteractionChecker.warnings(activeSubstances)

    ScreenScaffold(
        title = greeting(profile),
        subtitle = "Everything you log stays on this phone."
    ) {
        // Shared metrics used by the crisis bar, next-action card, reality-check,
        // stat tiles, and the reduction goal.
        val streak = com.bijthijs.chillmate.domain.ChillInsightCalculator.recoveryStreakDays(entries)
        val dailyScore = androidx.compose.runtime.remember(entries) {
            com.bijthijs.chillmate.domain.DailyRecoveryScore(entries, streak)
        }
        val recentRisky = com.bijthijs.chillmate.domain.ChillInsightCalculator.riskyLogTrend(entries).first
        // iOS realityCheckActive: risky logs pile up, or the active score is very low.
        val realityCheckActive = recentRisky > 3 || (dailyScore.isActive && dailyScore.displayValue < 30)

        LaunchedEffect(dailyScore.displayValue) {
            com.bijthijs.chillmate.ui.theme.ThemeStyle.currentScore.intValue = dailyScore.displayValue
            app.prefs.setLong(
                com.bijthijs.chillmate.data.AppPrefs.Keys.lastDailyRecoveryScore,
                dailyScore.displayValue.toLong()
            )
        }

        // Always-visible crisis affordance (iOS 4.1.0 GetHelpNowBar): the one
        // path that must never be hunted for is the loudest thing on screen.
        run {
            val hour = LocalTime.now().hour
            val escalated = realityCheckActive || hour < 5
            GetHelpNowBar(escalated = escalated) { navController.navigate(Routes.PANIC) }
        }

        // Context-aware "next action" card (iOS TodayFocusCard / SmartNextAction):
        // surfaces the single most relevant next step near the top of Home.
        run {
            val action = smartNextAction(entries, plans, timers, tests, journals, now)
            ChillCard(interactive = true, modifier = Modifier.clickable { navController.navigate(action.route) }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconBadge(action.icon, action.tint)
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(com.bijthijs.chillmate.ui.L10n.t(action.title), color = ChillColors.text, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        Text(action.detail, color = ChillColors.secondaryText, fontSize = 12.sp)
                    }
                    Text("›", color = ChillColors.tertiaryText, fontSize = 20.sp)
                }
            }
        }

        // Reality-check ("calming mode") nudge — appears when signals suggest load.
        if (realityCheckActive) {
            ChillCard(tint = ChillColors.indigo.copy(alpha = 0.14f), interactive = true) {
                Text(com.bijthijs.chillmate.ui.L10n.t("Reality check mode"), color = ChillColors.iconPurple, fontWeight = FontWeight.Bold)
                Text(
                    com.bijthijs.chillmate.ui.L10n.t("A calmer layout is available because recent inputs suggest extra load. No judgment — a slower pace can help when decisions feel noisy."),
                    color = ChillColors.secondaryText,
                    fontSize = 13.sp
                )
                Text(
                    "🫁 " + com.bijthijs.chillmate.ui.L10n.t("Open calming mode"),
                    color = ChillColors.iconPurple,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    modifier = Modifier.clickable { navController.navigate(Routes.PANIC) }
                )
            }
        }

        // Monthly reduction-goal progress (iOS ReductionGoalProgressCard).
        run {
            val goal by app.prefs.longFlow(com.bijthijs.chillmate.data.AppPrefs.Keys.reductionGoalSessions)
                .collectAsState(initial = 0L)
            val substanceOnly by app.prefs.boolFlow(com.bijthijs.chillmate.data.AppPrefs.Keys.reductionGoalCountSubstanceOnly)
                .collectAsState(initial = false)
            if (goal > 0) {
                ReductionGoalCard(entries, goal.toInt(), substanceOnly, now)
            }
        }

        // Quick actions (Panic and Route moved to the crisis bar / During group).
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            QuickAction(Icons.Filled.NoteAdd, "Log night", ChillColors.mint, Modifier.weight(1f)) {
                navController.navigate(Routes.LOG_NIGHT)
            }
            QuickAction(Icons.Filled.Timer, "Timers", ChillColors.primary, Modifier.weight(1f)) {
                navController.navigate(Routes.DRUG_TIMERS)
            }
            QuickAction(Icons.Filled.Bedtime, "Pause", ChillColors.tertiaryText, Modifier.weight(1f)) {
                com.bijthijs.chillmate.ui.ScreenPause.active.value = true
            }
        }

        // PEP countdown card (port of PEPCountdownCard): live window countdown.
        run {
            val pepEntry = entries.firstOrNull { it.suggestsPepConcern && it.pepDeadline > now }
            if (pepEntry != null) {
                val remaining = pepEntry.pepDeadline - now
                val hours = remaining / 3_600_000
                val minutes = (remaining % 3_600_000) / 60_000
                ChillCard(tint = ChillColors.iconRed.copy(alpha = 0.14f), interactive = true) {
                    Text(
                        "PEP time window",
                        color = ChillColors.iconRed,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "${hours} h ${minutes} m left",
                        color = ChillColors.text,
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Black
                    )
                    Text(
                        "A recent log may include HIV exposure. PEP works best started as early as " +
                            "possible within 72 hours. Contact a sexual-health service, your doctor, an out-of-hours clinic, or a hospital now.",
                        color = ChillColors.secondaryText,
                        fontSize = 13.sp
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            "Emergency info",
                            color = ChillColors.iconRed,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            modifier = Modifier.clickable { navController.navigate(Routes.EMERGENCY) }
                        )
                        Text(
                            "Support directory",
                            color = ChillColors.secondaryBlue,
                            fontSize = 13.sp,
                            modifier = Modifier.clickable { navController.navigate(Routes.SUPPORT_DIRECTORY) }
                        )
                    }
                }
            }
        }

        // Health warning card (port of HealthWarningCard): a gentle nudge toward
        // professional support when risky logs pile up in a 3-week window.
        run {
            val (recentRisky, _) = com.bijthijs.chillmate.domain.ChillInsightCalculator.riskyLogTrend(entries)
            if (recentRisky > 3) {
                ChillCard(tint = ChillColors.orange.copy(alpha = 0.14f), interactive = true) {
                    Text(com.bijthijs.chillmate.ui.L10n.t("Health check-in"), color = ChillColors.iconOrange, fontWeight = FontWeight.Bold)
                    Text(
                        com.bijthijs.chillmate.ui.L10n.tf(
                            "You have logged %1\$d nights involving sex and substances in the last 3 weeks. That pattern can carry physical and mental health risks.",
                            recentRisky
                        ),
                        color = ChillColors.secondaryText,
                        fontSize = 13.sp
                    )
                    Text(
                        "Would you like to start talking to a professional helper?",
                        color = ChillColors.text,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "Yes — prepare a summary",
                            color = ChillColors.mint,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            modifier = Modifier.clickable { navController.navigate(Routes.HELPER_BRIDGE) }
                        )
                        Spacer(Modifier.width(12.dp))
                        Text(
                            "A GP, sexual health clinic, or trusted counselor can help without judgment.",
                            color = ChillColors.tertiaryText,
                            fontSize = 11.sp,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Daily recovery score — the exact iOS DailyRecoveryScore algorithm.
        run {
            // iOS 4.1.0: two flat stat tiles up front, everything else behind a
            // disclosure so the calm default stays calm. When the score is not
            // yet active, iOS shows only the emoji (no placeholder 88 number).
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatTile(
                    value = "$streak",
                    unit = if (streak == 1) "day" else "days",
                    label = "Recovery streak",
                    tint = ChillColors.mint,
                    modifier = Modifier.weight(1f)
                ) { navController.navigate(Routes.RECOVERY) }
                StatTile(
                    value = if (dailyScore.isActive) "${dailyScore.displayValue}" else dailyScore.emoji,
                    unit = if (dailyScore.isActive) dailyScore.emoji else "",
                    label = if (dailyScore.isActive) "Today's score" else "Log to activate",
                    tint = ChillColors.secondaryBlue,
                    modifier = Modifier.weight(1f)
                ) { navController.navigate(Routes.PROFILE_OVERVIEW) }
            }

            var showDetails by remember { mutableStateOf(false) }
            if (showDetails) {
                val tracked = entries.count { it.isTrackedEvent }
                val skipped = entries.count { it.skippedNight }
                val substanceTags = entries.sumOf { it.substances.size }
                val sleepAvg = entries.filter { it.sleptYet && it.sleepHours > 0 }
                    .map { it.sleepHours }.average().takeIf { !it.isNaN() }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MetricTile("Logged", "$tracked", "with sex or substances", ChillColors.iconPink, Modifier.weight(1f))
                    MetricTile("Skipped", "$skipped", "all-clear check-ins", ChillColors.iconPurple, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MetricTile("Substances", "$substanceTags", "tags across logs", ChillColors.secondaryBlue, Modifier.weight(1f))
                    MetricTile(
                        "Sleep",
                        sleepAvg?.let { String.format(java.util.Locale.US, "%.1f h", it) } ?: "—",
                        "average logged",
                        ChillColors.iconAmber,
                        Modifier.weight(1f)
                    )
                }
            }
            Text(
                com.bijthijs.chillmate.ui.L10n.t(if (showDetails) "Hide details" else "Show details"),
                color = ChillColors.secondaryBlue,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.clickable { showDetails = !showDetails }
            )
        }

        // The four moment groups (iOS 4.1.0), with the current session moment
        // promoted to the top and annotated with a live "Now" hint.
        run {
            val hour = LocalTime.now().hour
            val moment: Pair<String, String>? = when {
                activeTimers.isNotEmpty() -> "during" to "A dose timer is running"
                entries.any { entry ->
                    val age = now - entry.endDate
                    entry.isTrackedEvent && entry.aftercareCompletedAt == null &&
                        age >= 6L * 3_600_000 && age <= 36L * 3_600_000
                } -> "after" to "Check in on last night"
                hour >= 18 || hour < 4 -> "before" to "Heading out? Set up first"
                else -> null
            }
            val groups = CareGroups.homeGroups.let { base ->
                if (moment == null) base
                else base.sortedByDescending { it.id == moment.first }
            }
            groups.forEach { group ->
                val isNow = moment?.first == group.id
                CareGroupRow(
                    group = group,
                    nowHint = if (isNow) moment?.second else null
                ) { navController.navigate("${Routes.CARE_GROUP}/${group.id}") }
            }
        }

        // Calendar preview: the last 7 days at a glance (tap to open the calendar).
        run {
            val today = java.time.LocalDate.now()
            val days = (6 downTo 0).map { today.minusDays(it.toLong()) }
            val entriesByDate = entries.groupBy {
                java.time.Instant.ofEpochMilli(it.date)
                    .atZone(java.time.ZoneId.systemDefault()).toLocalDate()
            }
            ChillCard(
                interactive = true,
                modifier = Modifier.clickable { navController.navigate(Routes.HISTORY) }
            ) {
                Row {
                    days.forEach { day ->
                        val dayEntries = entriesByDate[day].orEmpty()
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                day.dayOfWeek.name.take(2),
                                color = ChillColors.tertiaryText,
                                fontSize = 9.sp
                            )
                            Text(
                                "${day.dayOfMonth}",
                                color = if (day == today) ChillColors.mint else ChillColors.secondaryText,
                                fontSize = 13.sp,
                                fontWeight = if (day == today) FontWeight.Bold else FontWeight.Normal
                            )
                            Text(
                                when {
                                    dayEntries.any { !it.skippedNight } -> "●"
                                    dayEntries.any { it.skippedNight } -> "○"
                                    else -> " "
                                },
                                color = if (dayEntries.any { !it.skippedNight }) ChillColors.iconOrange else ChillColors.mint,
                                fontSize = 10.sp
                            )
                        }
                    }
                }
            }
        }

        // Affirmation of the day (curated pool, or Gemini-generated cache when available)
        run {
            val dayIndex = (now / 86_400_000L).toInt()
            val affirmation = com.bijthijs.chillmate.domain.Affirmations.pool[
                dayIndex % com.bijthijs.chillmate.domain.Affirmations.pool.size
            ]
            ChillCard(tint = ChillColors.primary.copy(alpha = 0.10f)) {
                Text(
                    com.bijthijs.chillmate.domain.Affirmations.titles[
                        dayIndex % com.bijthijs.chillmate.domain.Affirmations.titles.size
                    ],
                    color = ChillColors.mint,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(affirmation, color = ChillColors.text, fontSize = 14.sp)
            }
        }

        // Interaction warnings across currently active timers
        if (interactionWarnings.isNotEmpty()) {
            ChillCard(tint = interactionWarnings.first().level.color.copy(alpha = 0.14f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Warning, null, tint = interactionWarnings.first().level.color)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "Active combination warning",
                        color = ChillColors.text,
                        fontWeight = FontWeight.Bold
                    )
                }
                interactionWarnings.forEach { warning ->
                    Text(com.bijthijs.chillmate.ui.L10n.t(warning.warning), color = ChillColors.secondaryText, fontSize = 13.sp)
                }
            }
        }

        // Active timers
        if (activeTimers.isNotEmpty()) {
            SectionTitle("Active timers")
            activeTimers.forEach { timer ->
                val substance = Substance.fromRaw(timer.substanceName)
                val progress = timer.effectProgress(now).toFloat()
                ChillCard(
                    modifier = Modifier.clickable { navController.navigate(Routes.DRUG_TIMERS) }
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            timer.substanceName,
                            color = substance?.tint ?: ChillColors.text,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            formatRemaining(timer.endsAt - now),
                            color = ChillColors.mint,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp),
                        color = substance?.tint ?: ChillColors.primary,
                        trackColor = ChillColors.darkBackground
                    )
                    if (timer.redoseNudgeIsActive(now)) {
                        Text(
                            "Mid-window check: still feeling the last dose? Waiting is safer than redosing.",
                            color = ChillColors.iconAmber,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }

        // Recent nights
        SectionTitle("Recent entries")
        if (entries.isEmpty()) {
            ChillCard {
                Icon(Icons.Filled.Bedtime, null, tint = ChillColors.tertiaryText)
                Text(
                    "Nothing logged yet. Logging a night — including nights you didn't use — helps you see your own patterns.",
                    color = ChillColors.secondaryText,
                    fontSize = 13.sp
                )
            }
        } else {
            entries.take(5).forEach { entry ->
                ChillCard {
                    Row {
                        Text(
                            formatDay(entry.date),
                            color = ChillColors.text,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f)
                        )
                        if (entry.skippedNight) {
                            Text("Chose not to use", color = ChillColors.mint, fontSize = 13.sp)
                        }
                    }
                    if (entry.substances.isNotEmpty()) {
                        Text(
                            entry.substances.joinToString(" · "),
                            color = ChillColors.secondaryText,
                            fontSize = 13.sp
                        )
                    }
                    Text(entry.sleepSummary, color = ChillColors.tertiaryText, fontSize = 12.sp)
                    if (entry.suggestsPepConcern && entry.pepDeadline > now) {
                        Text(
                            "Possible PEP window open until ${formatDay(entry.pepDeadline)} — see Care tools.",
                            color = ChillColors.iconAmber,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }
    }
}

private fun greeting(profile: UserProfile?): String {
    val hour = LocalTime.now().hour
    val base = when {
        hour < 6 -> "Take it easy"
        hour < 12 -> "Good morning"
        hour < 18 -> "Good afternoon"
        else -> "Good evening"
    }
    val name = profile?.name?.trim().orEmpty()
    return if (name.isEmpty()) base else "$base, $name"
}

@Composable
private fun QuickAction(
    icon: ImageVector,
    label: String,
    tint: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        IconBadge(icon, tint, size = 52)
        Text(label, color = ChillColors.secondaryText, fontSize = 12.sp)
    }
}

/**
 * iOS 4.1.0 GetHelpNowBar: a solid red, always-visible crisis bar. [escalated]
 * adds a pulsing ring when signals suggest distress or it's the small hours.
 */
@Composable
private fun GetHelpNowBar(escalated: Boolean, onClick: () -> Unit) {
    // Deep, saturated red keeping white text readable (iOS uses the same).
    val barRed = androidx.compose.ui.graphics.Color(0xFFC62828)
    val pulse = androidx.compose.animation.core.rememberInfiniteTransition(label = "helpPulse")
    val ringAlpha by pulse.animateFloat(
        initialValue = 0.55f,
        targetValue = 0.0f,
        animationSpec = androidx.compose.animation.core.infiniteRepeatable(
            animation = androidx.compose.animation.core.tween(1200),
            repeatMode = androidx.compose.animation.core.RepeatMode.Restart
        ),
        label = "helpRing"
    )
    androidx.compose.foundation.layout.Box(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (escalated) Modifier.border(
                    width = 3.dp,
                    color = barRed.copy(alpha = ringAlpha),
                    shape = androidx.compose.foundation.shape.RoundedCornerShape(18.dp)
                ) else Modifier
            )
            .clip(androidx.compose.foundation.shape.RoundedCornerShape(18.dp))
            .background(barRed)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Emergency, null, tint = androidx.compose.ui.graphics.Color.White)
            Spacer(Modifier.width(10.dp))
            Text(
                com.bijthijs.chillmate.ui.L10n.t("Get help now"),
                color = androidx.compose.ui.graphics.Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                modifier = Modifier.weight(1f)
            )
            Text("›", color = androidx.compose.ui.graphics.Color.White, fontSize = 20.sp)
        }
    }
}

/** Flat stat tile from the 4.1.0 mockup (recovery streak / today's score). */
@Composable
private fun StatTile(
    value: String,
    unit: String,
    label: String,
    tint: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier
            .clip(androidx.compose.foundation.shape.RoundedCornerShape(20.dp))
            .background(ChillColors.surfaceDark)
            .clickable(onClick = onClick)
            .padding(14.dp)
    ) {
        Row(verticalAlignment = Alignment.Bottom) {
            Text(value, color = ChillColors.text, fontWeight = FontWeight.Black, fontSize = 28.sp)
            Spacer(Modifier.width(4.dp))
            Text(com.bijthijs.chillmate.ui.L10n.t(unit), color = ChillColors.secondaryText, fontSize = 13.sp)
        }
        Text(
            com.bijthijs.chillmate.ui.L10n.t(label),
            color = tint,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

/** One metric behind the "Show details" disclosure. */
@Composable
private fun MetricTile(
    title: String,
    value: String,
    caption: String,
    tint: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(androidx.compose.foundation.shape.RoundedCornerShape(20.dp))
            .background(ChillColors.surfaceDark)
            .padding(14.dp)
    ) {
        Text(com.bijthijs.chillmate.ui.L10n.t(title), color = tint, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        Text(value, color = ChillColors.text, fontWeight = FontWeight.Black, fontSize = 22.sp)
        Text(com.bijthijs.chillmate.ui.L10n.t(caption), color = ChillColors.tertiaryText, fontSize = 11.sp)
    }
}

/** Full-width Home card for one moment group, with an optional "Now" hint. */
@Composable
private fun CareGroupRow(group: CareGroup, nowHint: String?, onClick: () -> Unit) {
    ChillCard(
        tint = if (nowHint != null) group.tint.copy(alpha = 0.12f) else androidx.compose.ui.graphics.Color.Unspecified,
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBadge(group.icon, group.tint)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        com.bijthijs.chillmate.ui.L10n.t(group.title),
                        color = ChillColors.text,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp
                    )
                    if (nowHint != null) {
                        Spacer(Modifier.width(8.dp))
                        Text(
                            com.bijthijs.chillmate.ui.L10n.t("Now"),
                            color = ChillColors.darkBackground,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black,
                            modifier = Modifier
                                .clip(androidx.compose.foundation.shape.RoundedCornerShape(8.dp))
                                .background(group.tint)
                                .padding(horizontal = 6.dp, vertical = 1.dp)
                        )
                    }
                }
                Text(
                    com.bijthijs.chillmate.ui.L10n.t(nowHint ?: group.subtitle),
                    color = if (nowHint != null) group.tint else ChillColors.tertiaryText,
                    fontSize = 12.sp
                )
            }
            Text("›", color = ChillColors.tertiaryText, fontSize = 20.sp)
        }
    }
}

/** One resolved next-action suggestion (port of iOS SmartNextAction). */
private data class NextAction(
    val title: String,
    val detail: String,
    val icon: ImageVector,
    val tint: androidx.compose.ui.graphics.Color,
    val route: String
)

/**
 * Port of iOS SmartNextAction: picks the single most relevant next step, in
 * priority order — active timer, plan in progress, PEP window, STI results due,
 * morning-after check-in, today already saved, ready to log, else the timeline.
 */
private fun smartNextAction(
    entries: List<com.bijthijs.chillmate.data.NightEntry>,
    plans: List<com.bijthijs.chillmate.data.SaferSessionPlan>,
    timers: List<com.bijthijs.chillmate.data.DrugDoseTimerRecord>,
    tests: List<com.bijthijs.chillmate.data.StdTestRecord>,
    journals: List<com.bijthijs.chillmate.data.JournalEntry>,
    now: Long
): NextAction {
    val zone = java.time.ZoneId.systemDefault()
    val today = java.time.Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
    fun isToday(millis: Long) = java.time.Instant.ofEpochMilli(millis).atZone(zone).toLocalDate() == today

    timers.firstOrNull { it.endsAt > now }?.let { timer ->
        return NextAction(
            "Timer running",
            "${timer.substanceName} is still active. Check the timer before deciding anything else.",
            Icons.Filled.Timer, ChillColors.iconAmber, Routes.DRUG_TIMERS
        )
    }
    plans.firstOrNull { it.endingDate > now }?.let {
        return NextAction(
            "Plan in progress",
            "Your plan is still open. Open it for check-ins and reminders.",
            Icons.Filled.Checklist, ChillColors.mint, Routes.SAFER_PLAN
        )
    }
    entries.firstOrNull { it.suggestsPepConcern && it.pepDeadline > now }?.let {
        return NextAction(
            "PEP time window",
            "A recent log may need quick sexual-health advice. Open emergency info.",
            Icons.Filled.LocalHospital, ChillColors.iconRed, Routes.EMERGENCY
        )
    }
    tests.firstOrNull { it.resultsDueDate <= now && !it.hasPositiveResult &&
        listOf(it.oralResult, it.genitalResult, it.analResult).any { r -> r == com.bijthijs.chillmate.domain.StdResultStatus.PENDING.rawValue } }?.let {
        return NextAction(
            "STI results due",
            "Your test is ready to update with results.",
            Icons.Filled.LocalHospital, ChillColors.iconTeal, Routes.STD_TESTS
        )
    }
    entries.firstOrNull {
        it.isTrackedEvent && it.aftercareCompletedAt == null &&
            (now - it.endDate) in 6L * 3_600_000..36L * 3_600_000
    }?.let {
        return NextAction(
            "Morning-after check-in",
            "Check how you feel after last night.",
            Icons.Filled.SelfImprovement, ChillColors.iconPink, Routes.AFTERCARE
        )
    }
    if (journals.any { isToday(it.date) }) {
        return NextAction(
            "Today is saved",
            "You already have a journal entry for today. Review your history when you want context.",
            Icons.Filled.MenuBook, ChillColors.iconPurple, Routes.HISTORY
        )
    }
    if (entries.none { isToday(it.date) }) {
        return NextAction(
            "Ready when you are",
            "No night has been logged today. Add one only if there is something worth saving.",
            Icons.Filled.NoteAdd, ChillColors.secondaryBlue, Routes.LOG_NIGHT
        )
    }
    return NextAction(
        "Open your timeline",
        "See today next to earlier logs, timers, plans, STI tests, and journal notes.",
        Icons.Filled.CalendarMonth, ChillColors.secondaryBlue, Routes.TIMELINE
    )
}

/** Monthly reduction-goal progress (port of iOS ReductionGoalProgressCard). */
@Composable
private fun ReductionGoalCard(
    entries: List<com.bijthijs.chillmate.data.NightEntry>,
    goal: Int,
    substanceOnly: Boolean,
    now: Long
) {
    val zone = java.time.ZoneId.systemDefault()
    val monthStart = java.time.Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
        .withDayOfMonth(1).atStartOfDay(zone).toInstant().toEpochMilli()
    val count = entries.count { e ->
        e.date >= monthStart && !e.skippedNight &&
            (if (substanceOnly) e.substances.isNotEmpty() else e.hadSex || e.substances.isNotEmpty())
    }
    val progress = (count.toFloat() / goal).coerceIn(0f, 1f)
    val color = when {
        progress < 0.6f -> ChillColors.mint
        progress < 0.85f -> ChillColors.yellow
        else -> ChillColors.red
    }
    ChillCard(tint = color.copy(alpha = 0.10f)) {
        Text("📉 " + com.bijthijs.chillmate.ui.L10n.t("Monthly goal"), color = ChillColors.text, fontWeight = FontWeight.Bold)
        Row(verticalAlignment = Alignment.Bottom) {
            Text("$count", color = color, fontWeight = FontWeight.Black, fontSize = 26.sp)
            Text(
                " / $goal " + com.bijthijs.chillmate.ui.L10n.t(
                    if (substanceOnly) "substance sessions this month" else "sessions this month"
                ),
                color = ChillColors.secondaryText, fontSize = 12.sp
            )
        }
        com.bijthijs.chillmate.ui.ProportionBar(progress, color)
        Text(
            if (count >= goal) com.bijthijs.chillmate.ui.L10n.t("You've reached your limit for this month. Consider pausing.")
            else com.bijthijs.chillmate.ui.L10n.tf("%1\$d sessions remaining this month.", goal - count),
            color = ChillColors.secondaryText, fontSize = 12.sp
        )
    }
}
