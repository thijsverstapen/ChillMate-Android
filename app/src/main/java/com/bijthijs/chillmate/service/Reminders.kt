package com.bijthijs.chillmate.service

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.bijthijs.chillmate.ChillMateApplication
import com.bijthijs.chillmate.data.AppPrefs
import com.bijthijs.chillmate.domain.Affirmations
import com.bijthijs.chillmate.domain.ChillInsightCalculator
import java.time.DayOfWeek
import java.time.Duration
import java.time.LocalDateTime
import java.time.LocalTime
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.flow.first

/**
 * WorkManager-based reminders — the Android replacement for the iOS notification
 * schedules. Everything is inexact and battery-friendly; there are no exact
 * alarms, no boot receivers, and no foreground services.
 */
object ReminderScheduler {
    private const val WORK_DAILY = "chillmate.daily"
    private const val WORK_CHECK_IN = "chillmate.checkin"
    private const val WORK_WEEKLY = "chillmate.weekly"
    private const val WORK_SNAPSHOT = "chillmate.snapshot"
    private const val WORK_WEEKEND = "chillmate.weekend"
    private const val WORK_STI_ROUTINE = "chillmate.stiRoutine"

    /** Sat/Sun small-hours slots = Friday-night and Saturday-night sessions. */
    private val WEEKEND_SLOTS = listOf(
        DayOfWeek.SATURDAY to LocalTime.of(1, 30),
        DayOfWeek.SATURDAY to LocalTime.of(4, 0),
        DayOfWeek.SUNDAY to LocalTime.of(1, 30),
        DayOfWeek.SUNDAY to LocalTime.of(4, 0)
    )

    /** Called on app start and whenever notification settings change. */
    suspend fun applySettings(context: Context) {
        val prefs = (context.applicationContext as ChillMateApplication).prefs
        val wm = WorkManager.getInstance(context)
        val notificationsEnabled = prefs.getBool(AppPrefs.Keys.notificationsEnabled)

        // The automatic recovery snapshot runs regardless of notifications: it's
        // data protection, not a notification.
        wm.enqueueUniquePeriodicWork(
            WORK_SNAPSHOT,
            ExistingPeriodicWorkPolicy.KEEP,
            PeriodicWorkRequestBuilder<RecoverySnapshotWorker>(24, TimeUnit.HOURS)
                .setInitialDelay(1, TimeUnit.HOURS)
                .build()
        )

        if (!notificationsEnabled) {
            wm.cancelUniqueWork(WORK_DAILY)
            wm.cancelUniqueWork(WORK_CHECK_IN)
            wm.cancelUniqueWork(WORK_WEEKLY)
            repeat(WEEKEND_SLOTS.size) { wm.cancelUniqueWork("$WORK_WEEKEND.$it") }
            wm.cancelUniqueWork(WORK_STI_ROUTINE)
            return
        }

        // iOS defaults: check-in 10:00, affirmations 11:15.
        val affirmationTime = parseTime(prefs.getString(AppPrefs.Keys.affirmationTime), LocalTime.of(11, 15))
        val checkInTime = parseTime(prefs.getString(AppPrefs.Keys.checkInTime), LocalTime.of(10, 0))

        // Cancel-and-reenqueue so changed times take effect on the next occurrence.
        wm.cancelUniqueWork(WORK_DAILY)
        wm.enqueueUniquePeriodicWork(
            WORK_DAILY,
            ExistingPeriodicWorkPolicy.KEEP,
            PeriodicWorkRequestBuilder<DailyReminderWorker>(24, TimeUnit.HOURS)
                .setInitialDelay(delayUntil(affirmationTime))
                .build()
        )

        wm.cancelUniqueWork(WORK_CHECK_IN)
        wm.enqueueUniquePeriodicWork(
            WORK_CHECK_IN,
            ExistingPeriodicWorkPolicy.KEEP,
            PeriodicWorkRequestBuilder<CheckInReminderWorker>(24, TimeUnit.HOURS)
                .setInitialDelay(delayUntil(checkInTime))
                .build()
        )

        // Weekly digest: Sunday evening — opt-in as of iOS 4.1.0.
        if (prefs.getBool(AppPrefs.Keys.weeklyDigestEnabled)) {
            wm.enqueueUniquePeriodicWork(
                WORK_WEEKLY,
                ExistingPeriodicWorkPolicy.KEEP,
                PeriodicWorkRequestBuilder<WeeklyDigestWorker>(7, TimeUnit.DAYS)
                    .setInitialDelay(delayUntilWeekday(DayOfWeek.SUNDAY, LocalTime.of(19, 0)))
                    .build()
            )
        } else {
            wm.cancelUniqueWork(WORK_WEEKLY)
        }

        // Weekend night safety check-ins (iOS 4.1.0): passive "you okay?" pings
        // in the 00:00–06:00 hours of Saturday and Sunday — Friday-night and
        // Saturday-night sessions — two per night. Opt-in; workers self-gate too.
        if (prefs.getBool(AppPrefs.Keys.weekendSafetyEnabled)) {
            WEEKEND_SLOTS.forEachIndexed { index, (day, time) ->
                wm.enqueueUniquePeriodicWork(
                    "$WORK_WEEKEND.$index",
                    ExistingPeriodicWorkPolicy.KEEP,
                    PeriodicWorkRequestBuilder<WeekendSafetyWorker>(7, TimeUnit.DAYS)
                        .setInitialDelay(delayUntilWeekday(day, time))
                        .build()
                )
            }
        } else {
            repeat(WEEKEND_SLOTS.size) { wm.cancelUniqueWork("$WORK_WEEKEND.$it") }
        }

        // Routine STI test reminder (iOS 4.1.0): fires every N months while on.
        if (prefs.getBool(AppPrefs.Keys.stiReminderEnabled)) {
            val months = prefs.longFlow(AppPrefs.Keys.stiReminderMonths, 3L).first().coerceIn(1L, 12L)
            wm.enqueueUniqueWork(
                WORK_STI_ROUTINE,
                androidx.work.ExistingWorkPolicy.KEEP,
                OneTimeWorkRequestBuilder<StiRoutineReminderWorker>()
                    .setInitialDelay(months * 30, TimeUnit.DAYS)
                    .build()
            )
        } else {
            wm.cancelUniqueWork(WORK_STI_ROUTINE)
        }
    }

    /** Reschedules the routine STI reminder from scratch (interval changed). */
    fun rescheduleStiRoutine(context: Context, months: Long) {
        val wm = WorkManager.getInstance(context)
        wm.cancelUniqueWork(WORK_STI_ROUTINE)
        wm.enqueueUniqueWork(
            WORK_STI_ROUTINE,
            androidx.work.ExistingWorkPolicy.REPLACE,
            OneTimeWorkRequestBuilder<StiRoutineReminderWorker>()
                .setInitialDelay(months.coerceIn(1L, 12L) * 30, TimeUnit.DAYS)
                .build()
        )
    }

    /** Next-morning aftercare follow-up after a tracked night is logged. */
    fun scheduleAftercareReminder(context: Context, entryId: String) {
        WorkManager.getInstance(context).enqueue(
            OneTimeWorkRequestBuilder<AftercareReminderWorker>()
                .setInitialDelay(12, TimeUnit.HOURS)
                .setInputData(workDataOf("entryId" to entryId))
                .build()
        )
    }

    /** 48-hour emotional follow-up after a tracked night. */
    fun scheduleFollowUp48h(context: Context) {
        WorkManager.getInstance(context).enqueue(
            OneTimeWorkRequestBuilder<FollowUp48hWorker>()
                .setInitialDelay(48, TimeUnit.HOURS)
                .build()
        )
    }

    /** Results-due reminder at the test's due date (testDate + 7 days on iOS). */
    fun scheduleStdResultReminder(context: Context, dueDateMillis: Long) {
        val delay = maxOf(TimeUnit.HOURS.toMillis(1), dueDateMillis - System.currentTimeMillis())
        WorkManager.getInstance(context).enqueue(
            OneTimeWorkRequestBuilder<StdResultReminderWorker>()
                .setInitialDelay(delay, TimeUnit.MILLISECONDS)
                .build()
        )
    }

    /**
     * Group check-ins during the planned session window: one-shot, dismissible
     * reminders every [intervalMinutes], capped at 6 so this stays a set of
     * gentle nudges — not a background timer.
     */
    fun scheduleGroupCheckIns(
        context: Context,
        plannedStartMillis: Long,
        endingMillis: Long,
        intervalMinutes: Int,
        memberNames: List<String>
    ) {
        val now = System.currentTimeMillis()
        val interval = TimeUnit.MINUTES.toMillis(intervalMinutes.coerceAtLeast(30).toLong())
        var fireAt = maxOf(plannedStartMillis, now) + interval
        var scheduled = 0
        while (fireAt < endingMillis && scheduled < 6) {
            WorkManager.getInstance(context).enqueue(
                OneTimeWorkRequestBuilder<GroupCheckInWorker>()
                    .setInitialDelay(fireAt - now, TimeUnit.MILLISECONDS)
                    .setInputData(workDataOf("members" to memberNames.joinToString(", ")))
                    .build()
            )
            fireAt += interval
            scheduled++
        }
    }

    /**
     * Session check-ins while a dose timer runs: every 90 minutes from
     * start+90 min until the timer ends (port of scheduleSessionCheckIns,
     * capped at 8 one-shots — a 12 h psychedelics window fits). With the
     * opt-in "safety check-ins" setting the wording is more assertive and an
     * extra "Are you okay?" prompt fires at the session end with one-tap
     * Get help / I'm safe actions. All are ordinary dismissible notifications.
     */
    fun scheduleSessionCheckIns(context: Context, timerId: String, startMillis: Long, endMillis: Long) {
        clearSessionCheckIns(context, timerId)
        val wm = WorkManager.getInstance(context)
        val now = System.currentTimeMillis()
        val interval = TimeUnit.MINUTES.toMillis(90)
        var fireAt = maxOf(now, startMillis) + interval
        var index = 0
        while (fireAt < endMillis && index < 8) {
            wm.enqueueUniqueWork(
                "chillmate.session.$timerId.$index",
                androidx.work.ExistingWorkPolicy.REPLACE,
                OneTimeWorkRequestBuilder<SessionCheckInWorker>()
                    .setInitialDelay(fireAt - now, TimeUnit.MILLISECONDS)
                    .setInputData(workDataOf("timerId" to timerId, "index" to index))
                    .build()
            )
            fireAt += interval
            index++
        }
        wm.enqueueUniqueWork(
            "chillmate.sessionEnd.$timerId",
            androidx.work.ExistingWorkPolicy.REPLACE,
            OneTimeWorkRequestBuilder<SessionEndWorker>()
                .setInitialDelay(maxOf(60_000L, endMillis - now), TimeUnit.MILLISECONDS)
                .setInputData(workDataOf("timerId" to timerId))
                .build()
        )
    }

    fun clearSessionCheckIns(context: Context, timerId: String) {
        val wm = WorkManager.getInstance(context)
        repeat(8) { wm.cancelUniqueWork("chillmate.session.$timerId.$it") }
        wm.cancelUniqueWork("chillmate.sessionEnd.$timerId")
    }

    /**
     * The redose window opens at 40% of the effect duration; schedule the
     * "pause before more" nudge so it also arrives when the app is closed
     * (port of scheduleRedoseNudge).
     */
    fun scheduleRedoseNudge(context: Context, timerId: String, startMillis: Long, durationHours: Double) {
        val fireAt = startMillis + (durationHours * 3_600_000.0 * 0.40).toLong()
        val delay = fireAt - System.currentTimeMillis()
        if (delay <= 0) return
        WorkManager.getInstance(context).enqueueUniqueWork(
            "chillmate.redose.$timerId",
            androidx.work.ExistingWorkPolicy.REPLACE,
            OneTimeWorkRequestBuilder<RedoseNudgeWorker>()
                .setInitialDelay(delay, TimeUnit.MILLISECONDS)
                .setInputData(workDataOf("timerId" to timerId))
                .build()
        )
    }

    fun clearRedoseNudge(context: Context, timerId: String) {
        WorkManager.getInstance(context).cancelUniqueWork("chillmate.redose.$timerId")
    }

    /** Generic one-shot reminder with a prebuilt title/body (PEP, PrEP, plan, sleep). */
    private fun scheduleMessage(
        context: Context, uniqueName: String, delayMillis: Long,
        title: String, body: String, destination: String
    ) {
        if (delayMillis <= 0) return
        WorkManager.getInstance(context).enqueueUniqueWork(
            uniqueName,
            androidx.work.ExistingWorkPolicy.REPLACE,
            OneTimeWorkRequestBuilder<ScheduledMessageWorker>()
                .setInitialDelay(delayMillis, TimeUnit.MILLISECONDS)
                .setInputData(workDataOf("title" to title, "body" to body, "dest" to destination))
                .build()
        )
    }

    /**
     * PEP-window reminders (port of schedulePEPWindowReminders): two nudges the
     * next day (9:00 and 15:00) while the 72 h window is open, routing to
     * emergency info. Scheduled when a night that suggests PEP concern is logged.
     */
    fun schedulePEPWindowReminders(context: Context, pepDeadlineMillis: Long) {
        val now = System.currentTimeMillis()
        if (pepDeadlineMillis <= now) return
        val deadline = com.bijthijs.chillmate.util.formatDateTime(pepDeadlineMillis)
        val nowLdt = LocalDateTime.now()
        val morning = nowLdt.toLocalDate().plusDays(1).atTime(9, 0)
        val afternoon = nowLdt.toLocalDate().plusDays(1).atTime(15, 0)
        scheduleMessage(
            context, "chillmate.pep.morning", Duration.between(nowLdt, morning).toMillis(),
            "PEP time window is open",
            "A recent log may indicate a risk. Contact a doctor or sexual health clinic today. Window closes $deadline.",
            "emergency"
        )
        scheduleMessage(
            context, "chillmate.pep.afternoon", Duration.between(nowLdt, afternoon).toMillis(),
            "PEP window still open",
            "You still have time to speak with a clinician before $deadline. Don't wait longer than needed.",
            "emergency"
        )
    }

    fun clearPEPWindowReminders(context: Context) {
        WorkManager.getInstance(context).cancelUniqueWork("chillmate.pep.morning")
        WorkManager.getInstance(context).cancelUniqueWork("chillmate.pep.afternoon")
    }

    /**
     * Around-sex PrEP reminders (port of schedulePrepReminders): first dose 2 h
     * before the planned time, then +24 h and +48 h. Only for PrEP users on the
     * around-sex schedule; wording never prescribes, only points to their plan.
     */
    fun schedulePrepReminders(context: Context, plannedDateMillis: Long) {
        val firstDose = plannedDateMillis - 2L * 3_600_000
        val now = System.currentTimeMillis()
        val items = listOf(
            Triple("chillmate.prep.0", firstDose,
                "PrEP reminder" to "If around-sex PrEP is prescribed for you, follow the schedule your clinician gave you."),
            Triple("chillmate.prep.1", firstDose + 24L * 3_600_000,
                "PrEP follow-up" to "Follow your prescribed PrEP follow-up instructions at the planned time."),
            Triple("chillmate.prep.2", firstDose + 48L * 3_600_000,
                "PrEP follow-up" to "Use your prescribed PrEP plan. Contact a clinician or sexual-health service if you are unsure.")
        )
        items.forEach { (name, at, tb) ->
            if (at > now) scheduleMessage(context, name, at - now, tb.first, tb.second, "saferPlan")
        }
    }

    /** Post-plan redose check at the plan's ending time (port of schedulePostPlanRedoseCheck). */
    fun schedulePostPlanRedoseCheck(context: Context, endingMillis: Long) {
        scheduleMessage(
            context, "chillmate.postplan.redose", endingMillis - System.currentTimeMillis(),
            "Pause before adding more",
            "Your planned ending time has passed. Pause first: are you safe, supported, and still choosing what protects you tomorrow?",
            "saferPlan"
        )
    }

    /** Positive reinforcement when a good night's sleep is logged (port of schedulePositiveSleepNotification). */
    fun schedulePositiveSleepReminder(context: Context, hours: Double) {
        if (hours < 7.0) return
        scheduleMessage(
            context, "chillmate.sleep.positive", 2_000L,
            "Good recovery sleep",
            "You logged ${com.bijthijs.chillmate.util.formatHours(hours)} hours of sleep. That is a strong recovery signal.",
            "home"
        )
    }

    /** Group-plan aftercare reminder: fires ~12 h after the plan's ending time. */
    fun scheduleGroupAftercareReminder(context: Context, endingDateMillis: Long, memberNames: List<String>) {
        val delay = maxOf(TimeUnit.MINUTES.toMillis(30), endingDateMillis + TimeUnit.HOURS.toMillis(12) - System.currentTimeMillis())
        WorkManager.getInstance(context).enqueue(
            OneTimeWorkRequestBuilder<GroupAftercareWorker>()
                .setInitialDelay(delay, TimeUnit.MILLISECONDS)
                .setInputData(workDataOf("members" to memberNames.joinToString(", ")))
                .build()
        )
    }

    fun parseTime(raw: String, default: LocalTime): LocalTime =
        runCatching {
            val (h, m) = raw.split(':').map { it.trim().toInt() }
            LocalTime.of(h, m)
        }.getOrDefault(default)

    private fun delayUntil(time: LocalTime): Duration {
        val now = LocalDateTime.now()
        var next = now.toLocalDate().atTime(time)
        if (!next.isAfter(now)) next = next.plusDays(1)
        return Duration.between(now, next)
    }

    private fun delayUntilWeekday(day: DayOfWeek, time: LocalTime): Duration {
        val now = LocalDateTime.now()
        var next = now.toLocalDate().atTime(time)
        while (next.dayOfWeek != day || !next.isAfter(now)) {
            next = next.plusDays(1)
        }
        return Duration.between(now, next)
    }
}

private data class ReminderEnv(
    val prefs: AppPrefs,
    val discreet: Boolean,
    val tone: String,
    val lang: String
)

private suspend fun reminderEnv(worker: CoroutineWorker): ReminderEnv? {
    val app = worker.applicationContext as ChillMateApplication
    val prefs = app.prefs
    if (!prefs.getBool(AppPrefs.Keys.notificationsEnabled)) return null
    return ReminderEnv(
        prefs = prefs,
        discreet = prefs.getBool(AppPrefs.Keys.discreetNotifications),
        tone = prefs.getString(AppPrefs.Keys.notificationTone, "Gentle"),
        lang = prefs.getString(AppPrefs.Keys.appLanguage, "en")
    )
}

/** Applies the notification tone (Gentle = full, Direct = first sentence, Minimal = vague). */
private fun ReminderEnv.show(
    context: Context,
    id: Int,
    title: String,
    body: String,
    channel: String = Notifications.CHANNEL_CHECKINS,
    destination: String = Notifications.DESTINATION_HOME,
    withCheckInActions: Boolean = false,
    withSafetyActions: Boolean = false
) {
    // iOS tone behavior: Direct rewrites "when you are ready" → "now if you can";
    // Minimal collapses to the discreet wording (handled below via discreet flag).
    val toned = when (tone) {
        "Direct" -> body.replace("when you are ready", "now if you can")
        // iOS Playful tone appends a warm, light sign-off.
        "Playful" -> "$body " + com.bijthijs.chillmate.ui.L10n.translate("Small check, future-you says thanks.", lang)
        else -> body
    }
    val tonedBody = com.bijthijs.chillmate.ui.L10n.translate(toned, lang)
    Notifications.show(
        context, id, com.bijthijs.chillmate.ui.L10n.translate(title, lang), tonedBody,
        discreet = discreet || tone == "Minimal",
        channel = channel,
        destination = destination,
        withCheckInActions = withCheckInActions,
        withSafetyActions = withSafetyActions,
        lang = lang
    )
}

/** Daily affirmation + inactivity nudges + risk-trend warning. */
class DailyReminderWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val env = reminderEnv(this) ?: return Result.success()
        val app = applicationContext as ChillMateApplication
        val prefs = env.prefs

        if (prefs.getBool(AppPrefs.Keys.dailyAffirmationsEnabled)) {
            val cached = prefs.getString(AppPrefs.Keys.cachedAffirmations)
                .split('\n').filter { it.isNotBlank() }
            val pool = cached.ifEmpty { Affirmations.pool }
            val dayIndex = (System.currentTimeMillis() / 86_400_000L).toInt()
            env.show(
                applicationContext,
                Notifications.ID_AFFIRMATION,
                Affirmations.titles[dayIndex % Affirmations.titles.size],
                pool[dayIndex % pool.size],
                channel = Notifications.CHANNEL_AFFIRMATIONS
            )
        }

        val lastUseMillis = prefs.longFlow(AppPrefs.Keys.lastAppUseTimestamp).first()
        if (lastUseMillis > 0) {
            // iOS inactivityDays = [7, 14, 21]
            val daysAway = ((System.currentTimeMillis() - lastUseMillis) / 86_400_000L).toInt()
            if (daysAway in listOf(7, 14, 21)) {
                env.show(
                    applicationContext,
                    Notifications.ID_INACTIVITY,
                    "Maybe add a private log?",
                    "If there was a night out, a skipped night, sleep, or an aftercare moment, you can add it when you feel ready.",
                    withCheckInActions = true
                )
            }
        }

        // Risk-trend warning, at most once a week (port of scheduleRiskWarning).
        val entries = app.database.nightEntryDao().observeAll().first()
        val (recent, previous) = ChillInsightCalculator.riskyLogTrend(entries)
        val lastWarned = prefs.longFlow(AppPrefs.Keys.lastRiskWarningAt).first()
        val weekAgo = System.currentTimeMillis() - TimeUnit.DAYS.toMillis(7)
        if (recent >= 3 && recent > previous && lastWarned < weekAgo) {
            prefs.setLong(AppPrefs.Keys.lastRiskWarningAt, System.currentTimeMillis())
            env.show(
                applicationContext,
                Notifications.ID_RISK,
                "Something may have changed",
                com.bijthijs.chillmate.ui.L10n.translatef(
                    "Risky logs went from %1\$d to %2\$d in three weeks. A quiet look at what changed might help — no judgment.",
                    env.lang, previous, recent
                )
            )
        }
        return Result.success()
    }
}

/** Evening check-in: add sleep, reflection notes, or a skipped night. */
class CheckInReminderWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val env = reminderEnv(this) ?: return Result.success()
        env.show(
            applicationContext,
            Notifications.ID_CHECK_IN,
            "Private check-in",
            "Add sleep, reflection notes, or a skipped night when you are ready.",
            destination = Notifications.DESTINATION_LOG,
            withCheckInActions = true
        )
        return Result.success()
    }
}

/** Sunday digest with streak + weekly score (port of scheduleWeeklySummary). */
class WeeklyDigestWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val env = reminderEnv(this) ?: return Result.success()
        val app = applicationContext as ChillMateApplication
        val entries = app.database.nightEntryDao().observeAll().first()
        val streak = ChillInsightCalculator.recoveryStreakDays(entries)
        val score = ChillInsightCalculator.weeklyScore(entries)
        val streakText =
            if (streak == 1) com.bijthijs.chillmate.ui.L10n.translate("1 day", env.lang)
            else com.bijthijs.chillmate.ui.L10n.translatef("%1\$d days", env.lang, streak)
        env.show(
            applicationContext,
            Notifications.ID_WEEKLY,
            "Your week in ChillMate",
            com.bijthijs.chillmate.ui.L10n.translatef(
                "You're at %1\$s without logged substance use, weekly score %2\$d. Check in when ready.",
                env.lang, streakText, score
            )
        )
        return Result.success()
    }
}

class AftercareReminderWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val env = reminderEnv(this) ?: return Result.success()
        val app = applicationContext as ChillMateApplication
        val entryId = inputData.getString("entryId")
        val entry = entryId?.let { app.database.nightEntryDao().byId(it) }
        // Skip if aftercare was already completed in the meantime.
        if (entry?.aftercareCompletedAt != null) return Result.success()
        env.show(
            applicationContext,
            Notifications.ID_AFTERCARE,
            "Gentle aftercare check-in",
            "How did you sleep, and how do you feel about last night?",
            withCheckInActions = true
        )
        return Result.success()
    }
}

class FollowUp48hWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val env = reminderEnv(this) ?: return Result.success()
        env.show(
            applicationContext,
            Notifications.ID_FOLLOW_UP,
            "48-hour check-in",
            "It's been two days since your last night out. How are you really feeling: sleep, mood, energy?"
        )
        return Result.success()
    }
}

class StdResultReminderWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val env = reminderEnv(this) ?: return Result.success()
        env.show(
            applicationContext,
            Notifications.ID_STD_RESULT,
            "STI results check",
            "If your results are in, add oral, genital, and anal results to ChillMate."
        )
        return Result.success()
    }
}

/**
 * Weekend night safety check-in (iOS 4.1.0): a passive "you okay?" in the
 * small hours of Saturday/Sunday with one-tap "Get help" / "I'm safe".
 */
class WeekendSafetyWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val env = reminderEnv(this) ?: return Result.success()
        if (!env.prefs.getBool(AppPrefs.Keys.weekendSafetyEnabled)) return Result.success()
        env.show(
            applicationContext,
            Notifications.ID_SESSION_CHECK_IN,
            "Checking in",
            "Out tonight? Tap if you want support, or let us know you're safe.",
            destination = "panic",
            withSafetyActions = true
        )
        return Result.success()
    }
}

/** Routine STI test reminder every N months; re-enqueues itself while enabled. */
class StiRoutineReminderWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val env = reminderEnv(this)
        val app = applicationContext as ChillMateApplication
        val enabled = app.prefs.getBool(AppPrefs.Keys.stiReminderEnabled)
        if (env != null && enabled) {
            env.show(
                applicationContext,
                Notifications.ID_STD_RESULT,
                "Time for a routine STI test",
                "Regular testing is self-care, not suspicion. Book a test when you are ready.",
                withCheckInActions = false
            )
        }
        if (enabled) {
            val months = app.prefs.longFlow(AppPrefs.Keys.stiReminderMonths, 3L).first().coerceIn(1L, 12L)
            ReminderScheduler.rescheduleStiRoutine(applicationContext, months)
        }
        return Result.success()
    }
}

/** Generic scheduled reminder carrying a prebuilt title/body/destination. */
class ScheduledMessageWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val env = reminderEnv(this) ?: return Result.success()
        env.show(
            applicationContext,
            Notifications.ID_SESSION_END,
            inputData.getString("title") ?: "Private check-in",
            inputData.getString("body") ?: "Open ChillMate for details.",
            destination = inputData.getString("dest") ?: Notifications.DESTINATION_HOME
        )
        return Result.success()
    }
}

/** Rotating gentle check-in lines, ported 1:1 from NotificationService.swift. */
private val sessionCheckInMessages = listOf(
    "Pause for a second. How's your body doing right now?",
    "Water. Food. Air. Which one do you need?",
    "You don't have to be doing great. How are you actually feeling?",
    "Check in with yourself. Are the people around you still feeling safe to you?",
    "This is just a quiet check. You can close this and everything stays private.",
    "If you need to step outside, that is always okay.",
    "Would hearing a familiar voice help? You can call someone without explaining why.",
    "How is your breathing? Try taking one slow breath before anything else.",
    "No rush. Take a moment, then take the next small step.",
    "If there is chest pain, blue lips, seizure, or someone cannot be woken: call emergency services now.",
    "Your boundaries are still yours right now. Nothing has changed that.",
    "Check your temperature. Are you warm enough? Too warm? Drink something."
)

private suspend fun activeTimer(worker: CoroutineWorker, timerId: String?) =
    (worker.applicationContext as ChillMateApplication).database.drugTimerDao()
        .observeAll().first().firstOrNull { it.id == timerId }

/** Recurring gentle (or assertive, in safety mode) check-in during a dose timer. */
class SessionCheckInWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val env = reminderEnv(this) ?: return Result.success()
        // The timer may have been stopped or shortened since scheduling.
        val timer = activeTimer(this, inputData.getString("timerId")) ?: return Result.success()
        if (timer.endsAt <= System.currentTimeMillis()) return Result.success()
        val safetyMode = env.prefs.getBool(AppPrefs.Keys.safetyCheckInsEnabled)
        val index = inputData.getInt("index", 0)
        env.show(
            applicationContext,
            Notifications.ID_SESSION_CHECK_IN,
            if (safetyMode) "Safety check-in" else "Gentle safety check",
            sessionCheckInMessages[index % sessionCheckInMessages.size],
            destination = "timers",
            withSafetyActions = safetyMode
        )
        return Result.success()
    }
}

/** Safety-mode escalation at the planned session end: "Are you okay?" */
class SessionEndWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val env = reminderEnv(this) ?: return Result.success()
        // iOS only schedules this in safety mode; we decide at fire time.
        if (!env.prefs.getBool(AppPrefs.Keys.safetyCheckInsEnabled)) return Result.success()
        val timer = activeTimer(this, inputData.getString("timerId")) ?: return Result.success()
        // A shortened or extended timer moves the real end; skip stale fires.
        val drift = System.currentTimeMillis() - timer.endsAt
        if (drift < -60_000L || drift > 30 * 60_000L) return Result.success()
        env.show(
            applicationContext,
            Notifications.ID_SESSION_END,
            "Are you okay?",
            "Your session timer has ended. Tap Get help to reach your trusted contact or emergency services, or I'm safe to dismiss.",
            destination = "emergency",
            withSafetyActions = true
        )
        return Result.success()
    }
}

/** "Pause before redosing" at 40% of the effect window. */
class RedoseNudgeWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val env = reminderEnv(this) ?: return Result.success()
        val timer = activeTimer(this, inputData.getString("timerId")) ?: return Result.success()
        val now = System.currentTimeMillis()
        if (timer.endsAt <= now) return Result.success()
        if (timer.redoseDecision != com.bijthijs.chillmate.domain.RedoseDecision.UNDECIDED.rawValue) {
            return Result.success()
        }
        env.show(
            applicationContext,
            Notifications.ID_REDOSE_NUDGE,
            "Pause before redosing",
            "You are partway through the effect window. If more is on your mind, pause first: are you safe, hydrated, and still choosing what protects tomorrow?",
            destination = "timers"
        )
        return Result.success()
    }
}

/** Mid-session "check on each other" nudge for group plans. */
class GroupCheckInWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val env = reminderEnv(this) ?: return Result.success()
        val members = inputData.getString("members").orEmpty()
        env.show(
            applicationContext,
            Notifications.ID_CHECK_IN,
            "Group check-in",
            if (members.isBlank())
                "Quick round: is everyone okay? Water, air, and an honest look at each other."
            else
                com.bijthijs.chillmate.ui.L10n.translatef(
                    "Quick round: are %1\$s okay? Water, air, and an honest look at each other.",
                    env.lang, members
                )
        )
        return Result.success()
    }
}

/** Aftercare nudge for everyone in a group plan. */
class GroupAftercareWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val env = reminderEnv(this) ?: return Result.success()
        val members = inputData.getString("members").orEmpty()
        env.show(
            applicationContext,
            Notifications.ID_AFTERCARE,
            "Group aftercare check-in",
            if (members.isBlank())
                "How is everyone doing after last night? Water, food, sleep — for all of you."
            else
                com.bijthijs.chillmate.ui.L10n.translatef(
                    "How are %1\$s doing after last night? Water, food, sleep — for all of you.",
                    env.lang, members
                ),
            withCheckInActions = true
        )
        return Result.success()
    }
}

class SnoozeWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val env = reminderEnv(this) ?: return Result.success()
        env.show(
            applicationContext,
            Notifications.ID_CHECK_IN,
            inputData.getString("title") ?: "Private check-in",
            inputData.getString("body") ?: "Private check-in available.",
            withCheckInActions = true
        )
        return Result.success()
    }
}

/**
 * Daily encrypted recovery snapshot into app-private storage — the Android
 * counterpart of the iOS on-device recovery backup. Protects against data
 * corruption or an accidental "delete all"; it cannot survive an uninstall
 * (that's what the exported passphrase backup is for).
 */
class RecoverySnapshotWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val app = applicationContext as ChillMateApplication
        return try {
            RecoverySnapshotStore.writeSnapshot(app)
            app.prefs.setLong(AppPrefs.Keys.lastSnapshotAt, System.currentTimeMillis())
            Result.success()
        } catch (e: Exception) {
            Result.retry()
        }
    }
}
