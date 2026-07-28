package com.bijthijs.chillmate.data

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/**
 * Port of RecentlyDeletedStore: a metadata-only list of what was removed
 * (never the data itself), capped at 40 entries, stored in AppPrefs.
 */
@Serializable
data class RecentlyDeletedItem(
    val kind: String,
    val title: String,
    val detail: String,
    val deletedAt: Long
)

object RecentlyDeletedStore {
    private val json = Json { ignoreUnknownKeys = true }

    fun decode(raw: String): List<RecentlyDeletedItem> =
        runCatching { json.decodeFromString<List<RecentlyDeletedItem>>(raw) }
            .getOrDefault(emptyList())
            .sortedByDescending { it.deletedAt }

    suspend fun record(prefs: AppPrefs, kind: String, title: String, detail: String) {
        val current = decode(prefs.getString(AppPrefs.Keys.recentlyDeletedItems, "[]"))
        val updated = (listOf(
            RecentlyDeletedItem(kind, title, detail, System.currentTimeMillis())
        ) + current).take(40)
        prefs.setString(AppPrefs.Keys.recentlyDeletedItems, json.encodeToString(updated))
    }

    suspend fun clear(prefs: AppPrefs) {
        prefs.setString(AppPrefs.Keys.recentlyDeletedItems, "[]")
    }
}
