package com.bijthijs.chillmate.service

import com.bijthijs.chillmate.ChillMateApplication
import com.bijthijs.chillmate.data.DrugDoseTimerRecord
import com.bijthijs.chillmate.domain.RedoseDecision
import com.bijthijs.chillmate.domain.Substance
import com.bijthijs.chillmate.domain.fromRaw
import com.google.android.gms.wearable.MessageEvent
import com.google.android.gms.wearable.WearableListenerService
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking

/**
 * Applies the small action messages the watch sends (start/stop a dose timer,
 * answer the redose nudge, tick aftercare water/food, log a mood) and then
 * re-pushes a fresh state snapshot so the watch reflects the change at once.
 * Bound by Play services only while a message arrives — no persistent work.
 */
class PhoneWearListenerService : WearableListenerService() {

    override fun onMessageReceived(event: MessageEvent) {
        if (event.path != WearSync.ACTION_PATH) return
        val action = WearSync.decodeAction(event.data) ?: return
        val app = applicationContext as ChillMateApplication

        runBlocking {
            when (action.type) {
                "start_timer" -> {
                    val substance = action.substance?.let { Substance.fromRaw(it) }
                    if (substance != null) {
                        val profile = app.database.userProfileDao().getProfile()
                        val hours = if (profile != null)
                            substance.adjustedTimerHours(profile.weightKg, profile.heightCm)
                        else substance.defaultTimerHours
                        val record = DrugDoseTimerRecord(
                            substanceName = substance.rawValue,
                            durationHours = hours,
                            doseNote = "Logged from watch"
                        )
                        app.database.drugTimerDao().upsert(record)
                        ReminderScheduler.scheduleSessionCheckIns(
                            applicationContext, record.id, record.startedAt, record.endsAt
                        )
                        ReminderScheduler.scheduleRedoseNudge(
                            applicationContext, record.id, record.startedAt, record.durationHours
                        )
                    }
                }

                "stop_timer" -> withTimer(app, action.timerId) { timer ->
                    // End now: timers are timestamps, so "stopping" is shortening.
                    val elapsedHours =
                        (System.currentTimeMillis() - timer.startedAt) / 3_600_000.0
                    app.database.drugTimerDao()
                        .update(timer.copy(durationHours = maxOf(0.02, elapsedHours)))
                    ReminderScheduler.clearSessionCheckIns(applicationContext, timer.id)
                    ReminderScheduler.clearRedoseNudge(applicationContext, timer.id)
                }

                "redose" -> withTimer(app, action.timerId) { timer ->
                    val decision = action.decision?.let { fromRaw<RedoseDecision>(it) }
                    if (decision != null) {
                        app.database.drugTimerDao().update(
                            timer.copy(
                                redoseDecision = decision.rawValue,
                                redoseDecisionAt = System.currentTimeMillis()
                            )
                        )
                    }
                }

                "aftercare" -> withLatestNight(app) { entry ->
                    app.database.nightEntryDao().upsert(
                        entry.copy(
                            aftercareDrankWater = action.water ?: entry.aftercareDrankWater,
                            aftercareAteFood = action.food ?: entry.aftercareAteFood
                        )
                    )
                }

                "mood" -> withLatestNight(app) { entry ->
                    if (!action.mood.isNullOrBlank()) {
                        app.database.nightEntryDao().upsert(entry.copy(aftercareMood = action.mood))
                    }
                }

                // Watch quick skip: log "nothing happened tonight" from the wrist.
                "skip" -> {
                    app.database.nightEntryDao().upsert(
                        com.bijthijs.chillmate.data.NightEntry(skippedNight = true)
                    )
                }

                // Watch SOS: surface a loud, actionable "your watch asked for
                // help" notification with one-tap Get help / I'm safe.
                "sos" -> {
                    Notifications.show(
                        applicationContext,
                        Notifications.ID_WATCH_SOS,
                        com.bijthijs.chillmate.ui.L10n.translate(
                            "Watch check-in",
                            app.prefs.getString(
                                com.bijthijs.chillmate.data.AppPrefs.Keys.appLanguage, "en"
                            )
                        ),
                        com.bijthijs.chillmate.ui.L10n.translate(
                            "You pinged your phone from your watch. Tap Get help to reach your trusted contact or emergency services.",
                            app.prefs.getString(
                                com.bijthijs.chillmate.data.AppPrefs.Keys.appLanguage, "en"
                            )
                        ),
                        discreet = false,
                        destination = "emergency",
                        withSafetyActions = true
                    )
                }

                // Watch toggled discreet notification wording.
                "discreet" -> action.enabled?.let {
                    app.prefs.setBool(
                        com.bijthijs.chillmate.data.AppPrefs.Keys.discreetNotifications, it
                    )
                }

                "refresh" -> Unit // fall through to the push below
            }
            WearSync.push(applicationContext)
        }
    }

    private suspend fun withTimer(
        app: ChillMateApplication,
        timerId: String?,
        block: suspend (DrugDoseTimerRecord) -> Unit
    ) {
        if (timerId == null) return
        val timer = app.database.drugTimerDao().observeAll().first()
            .firstOrNull { it.id == timerId } ?: return
        block(timer)
    }

    private suspend fun withLatestNight(
        app: ChillMateApplication,
        block: suspend (com.bijthijs.chillmate.data.NightEntry) -> Unit
    ) {
        val entry = app.database.nightEntryDao().observeAll().first()
            .filter { !it.skippedNight }
            .maxByOrNull { it.date } ?: return
        block(entry)
    }
}
