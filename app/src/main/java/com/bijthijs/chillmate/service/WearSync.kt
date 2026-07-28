package com.bijthijs.chillmate.service

import android.content.Context
import com.bijthijs.chillmate.ChillMateApplication
import com.bijthijs.chillmate.data.AppPrefs
import com.bijthijs.chillmate.domain.ChillInsightCalculator
import com.bijthijs.chillmate.domain.DailyRecoveryScore
import com.bijthijs.chillmate.domain.Substance
import com.bijthijs.chillmate.domain.SupportDirectory
import com.google.android.gms.wearable.PutDataMapRequest
import com.google.android.gms.wearable.Wearable
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.tasks.await
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/**
 * Phone → watch state sync over the Wearable Data Layer (Bluetooth via Play
 * services; the transfer itself never goes over the internet). The watch is a read-mostly
 * mirror: it renders this snapshot and sends small action messages back
 * ([PhoneWearListenerService]), which re-push a fresh snapshot. Timers stay
 * plain timestamps — the watch ticks them only while its screen is on,
 * matching the no-background-timers rule on both devices.
 */
object WearSync {

    const val STATE_PATH = "/chillmate/state"
    const val ACTION_PATH = "/chillmate/action"
    const val KEY_JSON = "json"

    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    @Serializable
    data class TimerDto(
        val id: String,
        val substance: String,
        val startedAt: Long,
        val endsAt: Long,
        val redoseDecision: String
    )

    @Serializable
    data class CatalogItem(val name: String, val hours: Double)

    @Serializable
    data class StatePayload(
        val updatedAt: Long,
        val scoreActive: Boolean,
        val score: Int,
        val scoreLabel: String,
        val streakDays: Int,
        val pepDeadline: Long? = null,
        val emergencyNumber: String = "112",
        val trustedName: String = "",
        val trustedPhone: String = "",
        val language: String = "en",
        val waterChecked: Boolean = false,
        val foodChecked: Boolean = false,
        val mood: String = "",
        val discreet: Boolean = false,
        val timers: List<TimerDto> = emptyList(),
        val catalog: List<CatalogItem> = emptyList()
    )

    @Serializable
    data class ActionPayload(
        val type: String,
        val substance: String? = null,
        val timerId: String? = null,
        val decision: String? = null,
        val water: Boolean? = null,
        val food: Boolean? = null,
        val mood: String? = null,
        val enabled: Boolean? = null
    )

    fun decodeAction(bytes: ByteArray): ActionPayload? =
        runCatching { json.decodeFromString<ActionPayload>(bytes.decodeToString()) }.getOrNull()

    suspend fun buildPayload(context: Context): StatePayload {
        val app = context.applicationContext as ChillMateApplication
        val entries = app.database.nightEntryDao().observeAll().first()
        val timers = app.database.drugTimerDao().observeAll().first()
        val profile = app.database.userProfileDao().getProfile()
        val prefs = app.prefs

        val streak = ChillInsightCalculator.recoveryStreakDays(entries)
        val score = DailyRecoveryScore(entries, streak)

        val now = System.currentTimeMillis()
        val pepDeadline = entries
            .filter { it.suggestsPepConcern && it.pepDeadline > now }
            .maxOfOrNull { it.pepDeadline }

        val country = prefs.getString(AppPrefs.Keys.country, "Netherlands")
        val custom = prefs.getString(AppPrefs.Keys.customEmergencyNumber)
        val latest = entries.filter { !it.skippedNight }.maxByOrNull { it.date }

        return StatePayload(
            updatedAt = now,
            scoreActive = score.isActive,
            score = score.displayValue,
            scoreLabel = DailyRecoveryScore.labelFor(score.displayValue),
            streakDays = streak,
            pepDeadline = pepDeadline,
            emergencyNumber = custom.ifBlank { SupportDirectory.emergencyNumber(country) },
            trustedName = prefs.getString(AppPrefs.Keys.trustedContactName),
            trustedPhone = prefs.getString(AppPrefs.Keys.trustedContactPhone),
            language = prefs.getString(AppPrefs.Keys.appLanguage, "en"),
            waterChecked = latest?.aftercareDrankWater == true,
            foodChecked = latest?.aftercareAteFood == true,
            mood = latest?.aftercareMood ?: "",
            discreet = prefs.getBool(AppPrefs.Keys.discreetNotifications),
            timers = timers
                .filter { it.endsAt > now - 12L * 60 * 60 * 1000 }
                .sortedBy { it.endsAt }
                .take(6)
                .map { TimerDto(it.id, it.substanceName, it.startedAt, it.endsAt, it.redoseDecision) },
            catalog = Substance.entries
                .filter { it != Substance.UNKNOWN }
                .map { substance ->
                    val hours = if (profile != null)
                        substance.adjustedTimerHours(profile.weightKg, profile.heightCm)
                    else substance.defaultTimerHours
                    CatalogItem(substance.rawValue, hours)
                }
        )
    }

    /** Pushes the current snapshot; a no-op when Play services / a watch is absent. */
    suspend fun push(context: Context) {
        runCatching {
            val payload = buildPayload(context)
            val request = PutDataMapRequest.create(STATE_PATH).apply {
                dataMap.putString(KEY_JSON, json.encodeToString(payload))
            }.asPutDataRequest().setUrgent()
            Wearable.getDataClient(context.applicationContext).putDataItem(request).await()
        }
    }
}
