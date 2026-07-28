package com.bijthijs.chillmate.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.navigation.NavController
import com.bijthijs.chillmate.ui.ChipFlowRow
import com.bijthijs.chillmate.ui.HistorySegment

/**
 * iOS 4.1.0 History tab: Calendar and Journal merged behind a segmented
 * control. Both children render inline (no nested navigation stacks); deep
 * links pick the segment through [HistorySegment].
 */
@Composable
fun HistoryScreen(navController: NavController) {
    var segment by HistorySegment.value

    val selector: @Composable () -> Unit = {
        ChipFlowRow(
            options = listOf("Calendar", "Journal"),
            isSelected = { (it == "Calendar") == (segment == "calendar") },
            onToggle = { segment = if (it == "Calendar") "calendar" else "journal" }
        )
    }

    if (segment == "calendar") {
        CalendarScreen(navController, historySelector = selector)
    } else {
        JournalScreen(historySelector = selector)
    }
}
