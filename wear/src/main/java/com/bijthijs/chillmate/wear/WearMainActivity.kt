package com.bijthijs.chillmate.wear

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import androidx.wear.compose.foundation.lazy.ScalingLazyColumn
import androidx.wear.compose.foundation.lazy.items
import androidx.wear.compose.foundation.lazy.rememberScalingLazyListState
import androidx.wear.compose.material.Chip
import androidx.wear.compose.material.ChipDefaults
import androidx.wear.compose.material.CircularProgressIndicator
import androidx.wear.compose.material.Colors
import androidx.wear.compose.material.CompactChip
import androidx.wear.compose.material.Icon
import androidx.wear.compose.material.MaterialTheme
import androidx.wear.compose.material.PositionIndicator
import androidx.wear.compose.material.Scaffold
import androidx.wear.compose.material.Text
import androidx.wear.compose.material.TimeText
import androidx.wear.compose.material.ToggleChip
import androidx.wear.compose.material.ToggleChipDefaults
import androidx.wear.compose.material.Vignette
import androidx.wear.compose.material.VignettePosition
import androidx.wear.compose.navigation.SwipeDismissableNavHost
import androidx.wear.compose.navigation.composable
import androidx.wear.compose.navigation.rememberSwipeDismissableNavController
import kotlinx.coroutines.launch

/**
 * ChillMate on the wrist: a private mirror of the phone's state. Countdowns
 * tick only while the screen is on — end times are synced timestamps, so
 * nothing runs in the background on either device.
 */
class WearMainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WearStateCache.load(this)
        setContent { WearApp() }
    }
}

private val moods = listOf(
    "Grounded" to "🙂", "Okay" to "😌", "Tender" to "🥹",
    "Anxious" to "😟", "Low" to "😔", "Overwhelmed" to "😣"
)

private fun formatRemaining(millis: Long): String {
    if (millis <= 0) return ""
    val totalMinutes = millis / 60_000
    val hours = totalMinutes / 60
    val minutes = totalMinutes % 60
    return when {
        hours > 0 -> "$hours h $minutes m"
        minutes > 0 -> "$minutes m"
        else -> "<1 m"
    }
}

/**
 * Guided box-free breathing: a circle grows for 4 s and shrinks for 4 s while
 * the label alternates. Runs only while this screen is on — no background work.
 */
@Composable
private fun BreathingScreen(lang: String) {
    var active by remember { mutableStateOf(false) }
    var breatheIn by remember { mutableStateOf(true) }
    val scale by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (active && breatheIn) 1.5f else 1.0f,
        animationSpec = androidx.compose.animation.core.tween(4000),
        label = "breath"
    )
    LaunchedEffect(active) {
        breatheIn = true
        while (active) {
            kotlinx.coroutines.delay(4_000)
            breatheIn = !breatheIn
        }
    }

    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.size(120.dp)) {
                Box(
                    modifier = Modifier
                        .size((64 * scale).dp)
                        .background(
                            WearColors.mint.copy(alpha = 0.25f),
                            shape = androidx.compose.foundation.shape.CircleShape
                        )
                )
                Text(
                    WearStrings.t(
                        if (!active) "Ready" else if (breatheIn) "Breathe in" else "Breathe out",
                        lang
                    ),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = WearColors.text
                )
            }
            CompactChip(
                onClick = { active = !active },
                label = {
                    Text(WearStrings.t(if (active) "Stop" else "Start", lang), fontSize = 12.sp)
                },
                colors = ChipDefaults.chipColors(
                    backgroundColor = WearColors.mint.copy(alpha = 0.30f)
                )
            )
        }
    }
}

private fun dial(context: Context, number: String) {
    runCatching {
        context.startActivity(
            Intent(Intent.ACTION_DIAL, Uri.parse("tel:$number"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }
}

@Composable
fun WearApp() {
    val context = LocalContext.current
    val state by WearStateCache.state.collectAsState()
    val lang = state?.language ?: "en"

    LaunchedEffect(Unit) { PhoneLink.pullSnapshot(context.applicationContext) }

    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = System.currentTimeMillis()
            kotlinx.coroutines.delay(1_000)
        }
    }

    MaterialTheme(
        colors = Colors(
            primary = WearColors.primary,
            secondary = WearColors.mint,
            surface = WearColors.surface,
            onPrimary = WearColors.text,
            onSecondary = WearColors.background,
            onSurface = WearColors.text,
            onSurfaceVariant = WearColors.secondaryText
        )
    ) {
        val navController = rememberSwipeDismissableNavController()
        SwipeDismissableNavHost(navController = navController, startDestination = "home") {
            composable("home") { HomeScreen(navController, state, lang, now) }
            composable("timers") { TimersScreen(state, lang, now) }
            composable("start") { StartTimerScreen(navController, state, lang) }
            composable("checkin") { CheckInScreen(state, lang) }
            composable("emergency") { EmergencyScreen(state, lang) }
            composable("breathing") { BreathingScreen(lang) }
        }
    }
}

@Composable
private fun WearScaffold(content: @Composable (androidx.wear.compose.foundation.lazy.ScalingLazyListState) -> Unit) {
    val listState = rememberScalingLazyListState()
    Scaffold(
        timeText = { TimeText() },
        vignette = { Vignette(vignettePosition = VignettePosition.TopAndBottom) },
        positionIndicator = { PositionIndicator(scalingLazyListState = listState) }
    ) {
        content(listState)
    }
}

@Composable
private fun HomeScreen(
    navController: NavHostController,
    state: WearState?,
    lang: String,
    now: Long
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    WearScaffold { listState ->
        ScalingLazyColumn(state = listState, modifier = Modifier.fillMaxSize()) {
            item { ScoreRing(state, lang) }

            if (state == null) {
                item {
                    Text(
                        WearStrings.t("Open ChillMate on your phone to sync", lang),
                        color = WearColors.secondaryText,
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp)
                    )
                }
                item {
                    CompactChip(
                        onClick = { scope.launch { PhoneLink.pullSnapshot(context.applicationContext) } },
                        label = { Text(WearStrings.t("Sync", lang)) },
                        colors = ChipDefaults.secondaryChipColors()
                    )
                }
                return@ScalingLazyColumn
            }

            if (state.streakDays > 0) {
                item {
                    Text(
                        "🌱 ${state.streakDays} ${WearStrings.t("day streak", lang)}",
                        color = WearColors.mint,
                        fontSize = 12.sp
                    )
                }
            }

            val pep = state.pepDeadline
            if (pep != null && pep > now) {
                item {
                    Chip(
                        onClick = { navController.navigate("emergency") },
                        label = { Text(WearStrings.t("PEP window", lang), fontSize = 13.sp) },
                        secondaryLabel = {
                            Text(
                                "${formatRemaining(pep - now)} ${WearStrings.t("left", lang)}",
                                fontSize = 11.sp
                            )
                        },
                        colors = ChipDefaults.chipColors(
                            backgroundColor = WearColors.red.copy(alpha = 0.28f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            val active = state.timers.filter { it.endsAt > now }
            if (active.isNotEmpty()) {
                items(active) { timer ->
                    TimerChip(timer, now, lang) { navController.navigate("timers") }
                }
            }

            item {
                Chip(
                    onClick = { navController.navigate("start") },
                    label = { Text("⏱ " + WearStrings.t("New timer", lang), fontSize = 13.sp) },
                    colors = ChipDefaults.secondaryChipColors(),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            item {
                Chip(
                    onClick = { navController.navigate("checkin") },
                    label = { Text("💜 " + WearStrings.t("Check-in", lang), fontSize = 13.sp) },
                    colors = ChipDefaults.secondaryChipColors(),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            item {
                Chip(
                    onClick = { navController.navigate("breathing") },
                    label = { Text("🫁 " + WearStrings.t("Breathing", lang), fontSize = 13.sp) },
                    colors = ChipDefaults.secondaryChipColors(),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            item {
                Chip(
                    onClick = { navController.navigate("emergency") },
                    label = { Text("🆘 " + WearStrings.t("Emergency", lang), fontSize = 13.sp) },
                    colors = ChipDefaults.chipColors(
                        backgroundColor = WearColors.red.copy(alpha = 0.28f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun ScoreRing(state: WearState?, lang: String) {
    val score = state?.score ?: 88
    val color = WearColors.forScore(score)
    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(110.dp)) {
        CircularProgressIndicator(
            progress = score / 100f,
            indicatorColor = color,
            trackColor = WearColors.surface,
            strokeWidth = 6.dp,
            startAngle = 130f,
            endAngle = 50f,
            modifier = Modifier.fillMaxSize()
        )
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("$score", fontSize = 32.sp, fontWeight = FontWeight.Bold, color = WearColors.text)
            Text(
                WearStrings.t(state?.scoreLabel ?: "steady", lang),
                fontSize = 11.sp,
                color = WearColors.secondaryText
            )
        }
    }
}

@Composable
private fun TimerChip(timer: TimerDto, now: Long, lang: String, onClick: () -> Unit) {
    val remaining = timer.endsAt - now
    Column(modifier = Modifier.fillMaxWidth()) {
        Chip(
            onClick = onClick,
            label = { Text(timer.substance, fontSize = 13.sp) },
            secondaryLabel = {
                Text(
                    if (remaining > 0)
                        "${formatRemaining(remaining)} ${WearStrings.t("remaining", lang)}"
                    else WearStrings.t("Done", lang),
                    fontSize = 11.sp,
                    color = WearColors.forSubstance(timer.substance)
                )
            },
            colors = ChipDefaults.secondaryChipColors(),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun TimersScreen(state: WearState?, lang: String, now: Long) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var feedback by remember { mutableStateOf("") }
    val timers = state?.timers.orEmpty()

    WearScaffold { listState ->
        ScalingLazyColumn(state = listState, modifier = Modifier.fillMaxSize()) {
            item {
                Text(
                    WearStrings.t("Timers", lang),
                    fontWeight = FontWeight.SemiBold,
                    color = WearColors.text
                )
            }
            if (feedback.isNotEmpty()) {
                item { Text(feedback, fontSize = 11.sp, color = WearColors.mint) }
            }
            if (timers.none { it.endsAt > now }) {
                item {
                    Text(
                        WearStrings.t("No active timers", lang),
                        fontSize = 12.sp,
                        color = WearColors.secondaryText
                    )
                }
            }
            items(timers.filter { it.endsAt > now }) { timer ->
                val tint = WearColors.forSubstance(timer.substance)
                Column(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(timer.substance, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = tint)
                    Text(
                        "${formatRemaining(timer.endsAt - now)} ${WearStrings.t("remaining", lang)}",
                        fontSize = 12.sp,
                        color = WearColors.secondaryText
                    )
                    Box(modifier = Modifier.height(6.dp))
                    if (timer.redoseNudgeActive(now)) {
                        Text(
                            WearStrings.t("Redose check", lang),
                            fontSize = 11.sp,
                            color = WearColors.orange
                        )
                        CompactChip(
                            onClick = {
                                scope.launch {
                                    val ok = PhoneLink.send(
                                        context.applicationContext,
                                        ActionPayload("redose", timerId = timer.id, decision = "Still redosed")
                                    )
                                    feedback = WearStrings.t(
                                        if (ok) "Sent to phone" else "Phone not reachable", lang
                                    )
                                }
                            },
                            label = { Text(WearStrings.t("Logged more", lang), fontSize = 11.sp) },
                            colors = ChipDefaults.secondaryChipColors()
                        )
                        CompactChip(
                            onClick = {
                                scope.launch {
                                    val ok = PhoneLink.send(
                                        context.applicationContext,
                                        ActionPayload("redose", timerId = timer.id, decision = "Did not redose")
                                    )
                                    feedback = WearStrings.t(
                                        if (ok) "Sent to phone" else "Phone not reachable", lang
                                    )
                                }
                            },
                            label = { Text(WearStrings.t("Paused or stopped", lang), fontSize = 11.sp) },
                            colors = ChipDefaults.secondaryChipColors()
                        )
                    }
                    CompactChip(
                        onClick = {
                            scope.launch {
                                val ok = PhoneLink.send(
                                    context.applicationContext,
                                    ActionPayload("stop_timer", timerId = timer.id)
                                )
                                feedback = WearStrings.t(
                                    if (ok) "Sent to phone" else "Phone not reachable", lang
                                )
                            }
                        },
                        label = { Text(WearStrings.t("Stop", lang), fontSize = 11.sp) },
                        colors = ChipDefaults.chipColors(
                            backgroundColor = WearColors.red.copy(alpha = 0.28f)
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun StartTimerScreen(navController: NavHostController, state: WearState?, lang: String) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var feedback by remember { mutableStateOf("") }
    val catalog = state?.catalog.orEmpty()

    WearScaffold { listState ->
        ScalingLazyColumn(state = listState, modifier = Modifier.fillMaxSize()) {
            item {
                Text(
                    WearStrings.t("New timer", lang),
                    fontWeight = FontWeight.SemiBold,
                    color = WearColors.text
                )
            }
            item {
                Text(
                    WearStrings.t("Starts a timer on your phone too", lang),
                    fontSize = 11.sp,
                    color = WearColors.secondaryText,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp)
                )
            }
            if (feedback.isNotEmpty()) {
                item { Text(feedback, fontSize = 11.sp, color = WearColors.mint) }
            }
            items(catalog) { entry ->
                val hours = if (entry.hours % 1.0 == 0.0) entry.hours.toInt().toString()
                else String.format(java.util.Locale.US, "%.1f", entry.hours)
                Chip(
                    onClick = {
                        scope.launch {
                            val ok = PhoneLink.send(
                                context.applicationContext,
                                ActionPayload("start_timer", substance = entry.name)
                            )
                            if (ok) {
                                navController.popBackStack()
                            } else {
                                feedback = WearStrings.t("Phone not reachable", lang)
                            }
                        }
                    },
                    label = { Text(entry.name, fontSize = 13.sp) },
                    secondaryLabel = {
                        Text(
                            "${WearStrings.t("typical window", lang)} $hours h",
                            fontSize = 10.sp,
                            color = WearColors.forSubstance(entry.name)
                        )
                    },
                    colors = ChipDefaults.secondaryChipColors(),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun CheckInScreen(state: WearState?, lang: String) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var feedback by remember { mutableStateOf("") }
    var water by remember(state?.waterChecked) { mutableStateOf(state?.waterChecked == true) }
    var food by remember(state?.foodChecked) { mutableStateOf(state?.foodChecked == true) }
    var mood by remember(state?.mood) { mutableStateOf(state?.mood ?: "") }

    fun sendAftercare(newWater: Boolean? = null, newFood: Boolean? = null) {
        scope.launch {
            val ok = PhoneLink.send(
                context.applicationContext,
                ActionPayload("aftercare", water = newWater, food = newFood)
            )
            feedback = WearStrings.t(if (ok) "Sent to phone" else "Phone not reachable", lang)
        }
    }

    WearScaffold { listState ->
        ScalingLazyColumn(state = listState, modifier = Modifier.fillMaxSize()) {
            item {
                Text(
                    WearStrings.t("Check-in", lang),
                    fontWeight = FontWeight.SemiBold,
                    color = WearColors.text
                )
            }
            if (feedback.isNotEmpty()) {
                item { Text(feedback, fontSize = 11.sp, color = WearColors.mint) }
            }
            item {
                ToggleChip(
                    checked = water,
                    onCheckedChange = {
                        water = it
                        sendAftercare(newWater = it)
                    },
                    label = { Text("💧 " + WearStrings.t("Drank water", lang), fontSize = 12.sp) },
                    toggleControl = {
                        Icon(
                            imageVector = ToggleChipDefaults.checkboxIcon(checked = water),
                            contentDescription = null
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
            item {
                ToggleChip(
                    checked = food,
                    onCheckedChange = {
                        food = it
                        sendAftercare(newFood = it)
                    },
                    label = { Text("🍜 " + WearStrings.t("Ate something", lang), fontSize = 12.sp) },
                    toggleControl = {
                        Icon(
                            imageVector = ToggleChipDefaults.checkboxIcon(checked = food),
                            contentDescription = null
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
            // Quick "nothing happened tonight" skip log (iOS watch parity).
            item {
                var skipSent by remember { mutableStateOf(false) }
                Chip(
                    onClick = {
                        if (!skipSent) {
                            scope.launch {
                                val ok = PhoneLink.send(
                                    context.applicationContext,
                                    ActionPayload("skip")
                                )
                                if (ok) skipSent = true
                                feedback = WearStrings.t(
                                    if (ok) "Sent to phone" else "Phone not reachable", lang
                                )
                            }
                        }
                    },
                    label = {
                        Text(
                            "🌙 " + WearStrings.t(
                                if (skipSent) "Logged" else "Nothing happened tonight", lang
                            ),
                            fontSize = 12.sp
                        )
                    },
                    colors = ChipDefaults.secondaryChipColors(),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            // Discreet notification wording, toggled from the wrist.
            item {
                var discreet by remember(state?.discreet) { mutableStateOf(state?.discreet == true) }
                ToggleChip(
                    checked = discreet,
                    onCheckedChange = {
                        discreet = it
                        scope.launch {
                            PhoneLink.send(
                                context.applicationContext,
                                ActionPayload("discreet", enabled = it)
                            )
                        }
                    },
                    label = { Text("🤫 " + WearStrings.t("Discreet wording", lang), fontSize = 12.sp) },
                    toggleControl = {
                        Icon(
                            imageVector = ToggleChipDefaults.checkboxIcon(checked = discreet),
                            contentDescription = null
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
            item {
                Text(
                    WearStrings.t("How do you feel?", lang),
                    fontSize = 12.sp,
                    color = WearColors.secondaryText
                )
            }
            items(moods) { (raw, emoji) ->
                Chip(
                    onClick = {
                        mood = raw
                        scope.launch {
                            val ok = PhoneLink.send(
                                context.applicationContext,
                                ActionPayload("mood", mood = raw)
                            )
                            feedback = WearStrings.t(
                                if (ok) "Sent to phone" else "Phone not reachable", lang
                            )
                        }
                    },
                    label = { Text("$emoji ${WearStrings.t(raw, lang)}", fontSize = 13.sp) },
                    colors = if (mood == raw)
                        ChipDefaults.chipColors(
                            backgroundColor = WearColors.primary.copy(alpha = 0.45f)
                        )
                    else ChipDefaults.secondaryChipColors(),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun EmergencyScreen(state: WearState?, lang: String) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var pinged by remember { mutableStateOf(false) }
    val number = state?.emergencyNumber?.ifBlank { "112" } ?: "112"

    WearScaffold { listState ->
        ScalingLazyColumn(state = listState, modifier = Modifier.fillMaxSize()) {
            item {
                Text(
                    WearStrings.t("Emergency", lang),
                    fontWeight = FontWeight.SemiBold,
                    color = WearColors.red
                )
            }
            item {
                Chip(
                    onClick = { dial(context, number) },
                    label = {
                        Text("📞 $number", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    },
                    colors = ChipDefaults.chipColors(backgroundColor = WearColors.red.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            item {
                Text(
                    WearStrings.t("Call from your watch or phone", lang),
                    fontSize = 11.sp,
                    color = WearColors.secondaryText,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp)
                )
            }
            // "Ping my phone" (iOS watch SOS): raises a loud, actionable
            // notification on the phone with one-tap Get help / I'm safe.
            item {
                Chip(
                    onClick = {
                        if (!pinged) {
                            scope.launch {
                                val ok = PhoneLink.send(
                                    context.applicationContext,
                                    ActionPayload("sos")
                                )
                                if (ok) pinged = true
                            }
                        }
                    },
                    label = {
                        Text(
                            (if (pinged) "✅ " else "📳 ") + WearStrings.t(
                                if (pinged) "Phone alerted" else "Ping my phone", lang
                            ),
                            fontSize = 13.sp
                        )
                    },
                    colors = ChipDefaults.chipColors(
                        backgroundColor = WearColors.orange.copy(alpha = 0.30f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            val trustedPhone = state?.trustedPhone.orEmpty()
            if (trustedPhone.isNotBlank()) {
                item {
                    Text(
                        WearStrings.t("Trusted contact", lang),
                        fontSize = 12.sp,
                        color = WearColors.secondaryText
                    )
                }
                item {
                    Chip(
                        onClick = { dial(context, trustedPhone) },
                        label = {
                            Text(
                                state?.trustedName?.ifBlank { trustedPhone } ?: trustedPhone,
                                fontSize = 13.sp
                            )
                        },
                        secondaryLabel = { Text(trustedPhone, fontSize = 11.sp) },
                        colors = ChipDefaults.secondaryChipColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}
