package com.bijthijs.chillmate.domain

import com.bijthijs.chillmate.data.NightEntry
import java.time.temporal.ChronoUnit
import java.util.concurrent.TimeUnit

data class TrendCount(val label: String, val count: Int)

/** Port of ChillInsightCalculator from CareToolsView.swift. */
object ChillInsightCalculator {

    fun recoveryStreakDays(entries: List<NightEntry>, now: Long = System.currentTimeMillis()): Int {
        val latestUse = entries
            .filter { it.substances.isNotEmpty() }
            .maxOfOrNull { it.date } ?: return 0
        val days = ChronoUnit.DAYS.between(
            java.time.Instant.ofEpochMilli(latestUse).atZone(java.time.ZoneId.systemDefault()).toLocalDate(),
            java.time.Instant.ofEpochMilli(now).atZone(java.time.ZoneId.systemDefault()).toLocalDate()
        )
        return maxOf(0, days.toInt())
    }

    /** Risky = tracked night with sex + substances. Recent = last 21 days, previous = 21 before that. */
    fun riskyLogTrend(entries: List<NightEntry>, now: Long = System.currentTimeMillis()): Pair<Int, Int> {
        val recentCutoff = now - TimeUnit.DAYS.toMillis(21)
        val previousCutoff = now - TimeUnit.DAYS.toMillis(42)
        var recent = 0
        var previous = 0
        for (entry in entries) {
            if (entry.skippedNight || !entry.hadSex || entry.substances.isEmpty()) continue
            when {
                entry.date >= recentCutoff -> recent++
                entry.date >= previousCutoff -> previous++
            }
        }
        return recent to previous
    }

    fun triggerCounts(entries: List<NightEntry>): List<TrendCount> =
        sortedCounts(entries.flatMap { it.triggerTags.map { tag -> tag.rawValue } })

    fun changeReasonCounts(entries: List<NightEntry>): List<TrendCount> =
        sortedCounts(entries.flatMap { it.changeReasons.map { reason -> reason.rawValue } })

    fun substanceCounts(entries: List<NightEntry>): List<TrendCount> =
        sortedCounts(entries.flatMap { it.substances })

    /**
     * The weekly "chill score" (0–100), computed transparently from the last
     * 7 days of logs: start at 100, subtract 20 per memory gap, 10 per risky
     * log (sex + substances), 10 per condomless-sex log, 10 per very short
     * sleep (<4 h); add 5 per deliberately skipped night.
     */
    fun weeklyScore(entries: List<NightEntry>, now: Long = System.currentTimeMillis()): Int {
        val cutoff = now - TimeUnit.DAYS.toMillis(7)
        val week = entries.filter { it.date >= cutoff }
        var score = 100
        week.forEach { entry ->
            if (entry.reportedMemoryGap) score -= 20
            if (!entry.skippedNight && entry.hadSex && entry.substances.isNotEmpty()) score -= 10
            if (!entry.skippedNight && entry.hadSex && !entry.usedCondom) score -= 10
            if (entry.sleptYet && entry.sleepHours < 4) score -= 10
            if (entry.skippedNight) score += 5
        }
        return score.coerceIn(0, 100)
    }

    private fun sortedCounts(values: List<String>): List<TrendCount> =
        values.groupingBy { it }.eachCount()
            .map { TrendCount(it.key, it.value) }
            .sortedWith(compareByDescending<TrendCount> { it.count }.thenBy { it.label })

    /** Ordered by severity so a day's strongest signal wins (iOS `higher`). */
    enum class DayLevel { NONE, CLEAR, SUBSTANCE, RISKY }

    /** A day-by-day activity map for the last [days] days, oldest first. */
    fun heatmap(entries: List<NightEntry>, days: Int, now: Long = System.currentTimeMillis()): List<DayLevel> {
        val zone = java.time.ZoneId.systemDefault()
        val start = java.time.Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
        val byDay = HashMap<java.time.LocalDate, DayLevel>()
        for (entry in entries) {
            val day = java.time.Instant.ofEpochMilli(entry.date).atZone(zone).toLocalDate()
            val level = when {
                entry.substances.isNotEmpty() ->
                    if (entry.hadSex && !entry.skippedNight) DayLevel.RISKY else DayLevel.SUBSTANCE
                else -> DayLevel.CLEAR
            }
            val existing = byDay[day]
            if (existing == null || level.ordinal > existing.ordinal) byDay[day] = level
        }
        return (maxOf(1, days) - 1 downTo 0).map { offset ->
            byDay[start.minusDays(offset.toLong())] ?: DayLevel.NONE
        }
    }

    /** Longest run of consecutive substance-free days ("personal best"). */
    fun longestClearStreak(entries: List<NightEntry>, now: Long = System.currentTimeMillis()): Int {
        val zone = java.time.ZoneId.systemDefault()
        val substanceDays = entries
            .filter { it.substances.isNotEmpty() }
            .map { java.time.Instant.ofEpochMilli(it.date).atZone(zone).toLocalDate() }
            .sorted()
        val last = substanceDays.lastOrNull() ?: return 0

        var longest = 0
        for (index in 1 until substanceDays.size) {
            val gap = ChronoUnit.DAYS.between(substanceDays[index - 1], substanceDays[index]).toInt()
            longest = maxOf(longest, maxOf(0, gap - 1))
        }
        val sinceLast = ChronoUnit.DAYS
            .between(last, java.time.Instant.ofEpochMilli(now).atZone(zone).toLocalDate()).toInt()
        return maxOf(longest, maxOf(0, sinceLast))
    }

    /** Average recorded sleep after substance nights vs clear nights. */
    fun averageSleep(entries: List<NightEntry>, substanceNights: Boolean): Double? {
        val matching = entries.filter {
            it.sleptYet && it.sleepHours > 0 &&
                (if (substanceNights) it.substances.isNotEmpty() else it.substances.isEmpty())
        }
        if (matching.isEmpty()) return null
        return matching.sumOf { it.sleepHours } / matching.size
    }
}
