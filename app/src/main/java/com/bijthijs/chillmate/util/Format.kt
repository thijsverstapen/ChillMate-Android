package com.bijthijs.chillmate.util

import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val dayFormatter = DateTimeFormatter.ofPattern("EEE d MMM", Locale.getDefault())
private val dateTimeFormatter = DateTimeFormatter.ofPattern("d MMM HH:mm", Locale.getDefault())
private val timeFormatter = DateTimeFormatter.ofPattern("HH:mm", Locale.getDefault())
private val fullDateFormatter = DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.getDefault())

fun Long.toLocalDateTime(): LocalDateTime =
    LocalDateTime.ofInstant(Instant.ofEpochMilli(this), ZoneId.systemDefault())

fun Long.toLocalDate(): LocalDate = toLocalDateTime().toLocalDate()

fun LocalDateTime.toEpochMillis(): Long =
    atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

fun formatDay(millis: Long): String = dayFormatter.format(millis.toLocalDateTime())
fun formatDateTime(millis: Long): String = dateTimeFormatter.format(millis.toLocalDateTime())
fun formatTime(millis: Long): String = timeFormatter.format(millis.toLocalDateTime())
fun formatFullDate(millis: Long): String = fullDateFormatter.format(millis.toLocalDateTime())

/** "1 h 23 m" style remaining-time label for timers. */
fun formatRemaining(millisRemaining: Long): String {
    if (millisRemaining <= 0) return "Done"
    val totalMinutes = millisRemaining / 60_000
    val hours = totalMinutes / 60
    val minutes = totalMinutes % 60
    return when {
        hours > 0 -> "${hours} h ${minutes} m"
        minutes > 0 -> "${minutes} m"
        else -> "<1 m"
    }
}

fun formatHours(value: Double): String =
    if (value % 1.0 == 0.0) value.toInt().toString() else String.format(Locale.US, "%.1f", value)
