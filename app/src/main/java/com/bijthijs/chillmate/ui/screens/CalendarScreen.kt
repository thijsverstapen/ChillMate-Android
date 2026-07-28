package com.bijthijs.chillmate.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.bijthijs.chillmate.ChillMateApplication
import com.bijthijs.chillmate.ui.PrimaryButton
import com.bijthijs.chillmate.ui.Routes
import com.bijthijs.chillmate.ui.ScreenScaffold
import com.bijthijs.chillmate.ui.theme.ChillCard
import com.bijthijs.chillmate.ui.theme.ChillColors
import com.bijthijs.chillmate.ui.theme.SectionTitle
import com.bijthijs.chillmate.util.formatDay
import com.bijthijs.chillmate.util.formatTime
import com.bijthijs.chillmate.util.toLocalDate
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.launch

/**
 * Port of CalendarOverviewView: month grid with markers per logged night.
 * [historySelector] is the segmented Calendar/Journal switch injected when this
 * renders inside the 4.1.0 History tab.
 */
@Composable
fun CalendarScreen(
    navController: NavController,
    historySelector: (@Composable () -> Unit)? = null
) {
    val app = LocalContext.current.applicationContext as ChillMateApplication
    val scope = rememberCoroutineScope()
    val entries by app.database.nightEntryDao().observeAll().collectAsState(initial = emptyList())

    var month by remember { mutableStateOf(YearMonth.now()) }
    var selectedDate by remember { mutableStateOf(LocalDate.now()) }

    val entriesByDate = entries.groupBy { it.date.toLocalDate() }
    val selectedEntries = entriesByDate[selectedDate].orEmpty()

    ScreenScaffold(
        title = if (historySelector != null) "History" else "Calendar",
        subtitle = "Your months at a glance."
    ) {
        historySelector?.invoke()
        ChillCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { month = month.minusMonths(1) }) {
                    Icon(
                        Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = "Previous month",
                        tint = ChillColors.text
                    )
                }
                Text(
                    month.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault())),
                    color = ChillColors.text,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center
                )
                IconButton(onClick = { month = month.plusMonths(1) }) {
                    Icon(
                        Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = "Next month",
                        tint = ChillColors.text
                    )
                }
            }

            // Weekday headers, Monday-first like the Dutch locale expects.
            Row(modifier = Modifier.fillMaxWidth()) {
                listOf("Mo", "Tu", "We", "Th", "Fr", "Sa", "Su").forEach { day ->
                    Text(
                        day,
                        color = ChillColors.tertiaryText,
                        fontSize = 11.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            val firstOfMonth = month.atDay(1)
            val leadingBlanks = (firstOfMonth.dayOfWeek.value - DayOfWeek.MONDAY.value + 7) % 7
            val totalCells = leadingBlanks + month.lengthOfMonth()
            val rows = (totalCells + 6) / 7

            repeat(rows) { rowIndex ->
                Row(modifier = Modifier.fillMaxWidth()) {
                    repeat(7) { colIndex ->
                        val cellIndex = rowIndex * 7 + colIndex
                        val dayNumber = cellIndex - leadingBlanks + 1
                        if (dayNumber in 1..month.lengthOfMonth()) {
                            val date = month.atDay(dayNumber)
                            val dayEntries = entriesByDate[date].orEmpty()
                            val isSelected = date == selectedDate
                            val hasTracked = dayEntries.any { !it.skippedNight }
                            val hasSkipped = dayEntries.any { it.skippedNight }
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                                    .padding(2.dp)
                                    .clip(CircleShape)
                                    .background(
                                        when {
                                            isSelected -> ChillColors.primary
                                            else -> androidx.compose.ui.graphics.Color.Transparent
                                        }
                                    )
                                    .clickable { selectedDate = date },
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    "$dayNumber",
                                    color = when {
                                        isSelected -> androidx.compose.ui.graphics.Color.White
                                        date == LocalDate.now() -> ChillColors.mint
                                        else -> ChillColors.secondaryText
                                    },
                                    fontSize = 13.sp
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                    if (hasTracked) Dot(ChillColors.iconOrange)
                                    if (hasSkipped) Dot(ChillColors.mint)
                                }
                            }
                        } else {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                            )
                        }
                    }
                }
            }
        }

        // Month stats (port of the iOS calendar overview metrics).
        run {
            val monthEntries = entries.filter {
                val d = it.date.toLocalDate()
                d.year == month.year && d.month == month.month
            }
            val tracked = monthEntries.count { !it.skippedNight }
            val skipped = monthEntries.count { it.skippedNight }
            val substanceNights = monthEntries.count { it.substances.isNotEmpty() }
            val streak = com.bijthijs.chillmate.domain.ChillInsightCalculator.recoveryStreakDays(entries)
            ChillCard {
                Row {
                    MonthStat("Nights", "$tracked", ChillColors.iconOrange, Modifier.weight(1f))
                    MonthStat("Skipped", "$skipped", ChillColors.mint, Modifier.weight(1f))
                    MonthStat("With substances", "$substanceNights", ChillColors.secondaryBlue, Modifier.weight(1f))
                    MonthStat("Streak", "${streak}d", ChillColors.iconGreen, Modifier.weight(1f))
                }
            }
        }

        SectionTitle(
            selectedDate.format(DateTimeFormatter.ofPattern("EEEE d MMMM", Locale.getDefault()))
        )
        if (selectedEntries.isEmpty()) {
            Text("Nothing logged this day.", color = ChillColors.tertiaryText, fontSize = 13.sp)
            PrimaryButton("Log this night", onClick = { navController.navigate(Routes.LOG_NIGHT) })
        } else {
            selectedEntries.forEach { entry ->
                ChillCard {
                    Row {
                        Text(
                            if (entry.skippedNight) "Chose not to use" else "Night logged",
                            color = if (entry.skippedNight) ChillColors.mint else ChillColors.text,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f)
                        )
                        Text(formatTime(entry.createdAt), color = ChillColors.tertiaryText, fontSize = 12.sp)
                    }
                    if (entry.substances.isNotEmpty()) {
                        Text(entry.substances.joinToString(" · "), color = ChillColors.secondaryText, fontSize = 13.sp)
                    }
                    if (entry.hadSex) {
                        Text(entry.saferSexSummary + " • " + entry.partnerSummary, color = ChillColors.secondaryText, fontSize = 13.sp)
                    }
                    Text(entry.sleepSummary, color = ChillColors.tertiaryText, fontSize = 12.sp)
                    if (entry.note.isNotBlank()) {
                        Text(entry.note, color = ChillColors.secondaryText, fontSize = 13.sp)
                    }
                    Text(
                        "Edit entry",
                        color = ChillColors.secondaryBlue,
                        fontSize = 13.sp,
                        modifier = Modifier.clickable {
                            navController.navigate("${Routes.LOG_NIGHT}?entryId=${entry.id}")
                        }
                    )
                    Text(
                        "Delete entry",
                        color = ChillColors.iconRed,
                        fontSize = 13.sp,
                        modifier = Modifier.clickable {
                            scope.launch {
                                com.bijthijs.chillmate.data.RecentlyDeletedStore.record(
                                    app.prefs, "Night log", formatDay(entry.date),
                                    if (entry.skippedNight) "Skipped night"
                                    else entry.substances.joinToString(", ").ifEmpty { "Night entry" }
                                )
                                app.database.nightEntryDao().delete(entry)
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun MonthStat(
    label: String,
    value: String,
    color: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, color = color, fontWeight = FontWeight.Bold, fontSize = 18.sp)
        Text(
            com.bijthijs.chillmate.ui.L10n.t(label),
            color = ChillColors.tertiaryText,
            fontSize = 10.sp,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun Dot(color: androidx.compose.ui.graphics.Color) {
    Box(
        modifier = Modifier
            .size(4.dp)
            .clip(CircleShape)
            .background(color)
    )
}
