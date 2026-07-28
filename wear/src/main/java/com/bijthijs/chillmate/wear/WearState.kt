package com.bijthijs.chillmate.wear

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * Watch-side mirror of the phone's WearSync.StatePayload. The JSON is
 * tolerant in both directions (ignoreUnknownKeys + defaults) so phone and
 * watch can update independently.
 */

private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

@Serializable
data class TimerDto(
    val id: String,
    val substance: String,
    val startedAt: Long,
    val endsAt: Long,
    val redoseDecision: String = "Undecided"
) {
    fun progress(at: Long): Float {
        val total = (endsAt - startedAt).coerceAtLeast(60_000L).toFloat()
        return ((at - startedAt).coerceAtLeast(0L) / total).coerceIn(0f, 1f)
    }

    /** Same mid-window rule as the phone: nudge from 40% until the end. */
    fun redoseNudgeActive(at: Long): Boolean =
        endsAt > at && progress(at) >= 0.40f && redoseDecision == "Undecided"
}

@Serializable
data class CatalogItem(val name: String, val hours: Double)

@Serializable
data class WearState(
    val updatedAt: Long = 0L,
    val scoreActive: Boolean = false,
    val score: Int = 88,
    val scoreLabel: String = "steady",
    val streakDays: Int = 0,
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
) {
    fun encode(): ByteArray = json.encodeToString(serializer(), this).encodeToByteArray()
}

/**
 * Local snapshot cache: SharedPreferences so the tile can read it
 * synchronously, plus a StateFlow the Compose UI collects.
 */
object WearStateCache {
    const val STATE_PATH = "/chillmate/state"
    const val ACTION_PATH = "/chillmate/action"
    const val KEY_JSON = "json"

    val state = MutableStateFlow<WearState?>(null)

    fun parse(raw: String): WearState? =
        runCatching { json.decodeFromString<WearState>(raw) }.getOrNull()

    fun load(context: Context): WearState? {
        val raw = prefs(context).getString(KEY_JSON, null) ?: return null
        return parse(raw)?.also { state.value = it }
    }

    fun update(context: Context, raw: String) {
        val parsed = parse(raw) ?: return
        prefs(context).edit().putString(KEY_JSON, raw).apply()
        state.value = parsed
    }

    private fun prefs(context: Context) =
        context.getSharedPreferences("wear_cache", Context.MODE_PRIVATE)
}
