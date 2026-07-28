package com.bijthijs.chillmate.service

import android.content.Context
import android.content.Intent
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import com.bijthijs.chillmate.MainActivity
import com.bijthijs.chillmate.R
import com.bijthijs.chillmate.data.JournalEntry
import com.bijthijs.chillmate.util.formatDay

/**
 * Port of SpotlightService: makes journal entries findable from device/launcher
 * search via dynamic shortcuts.
 *
 * Deliberate privacy difference from iOS: Android shortcut labels are visible
 * on a long-press of the app icon, so only "Journal: <date>" is indexed —
 * never the entry text that iOS puts in the Spotlight description.
 */
object SearchIndexService {
    private const val PREFIX = "journal-"
    private const val MAX_ENTRIES = 3

    fun refreshJournalIndex(context: Context, entries: List<JournalEntry>) {
        runCatching {
            // Drop stale journal shortcuts, keep other dynamic shortcuts intact.
            val stale = ShortcutManagerCompat.getDynamicShortcuts(context)
                .map { it.id }
                .filter { it.startsWith(PREFIX) }
            if (stale.isNotEmpty()) {
                ShortcutManagerCompat.removeDynamicShortcuts(context, stale)
            }

            entries.take(MAX_ENTRIES).forEach { entry ->
                val shortcut = ShortcutInfoCompat.Builder(context, "$PREFIX${entry.id}")
                    .setShortLabel("Journal: ${formatDay(entry.date)}")
                    .setLongLabel("Journal reflection, ${formatDay(entry.date)}")
                    .setIcon(IconCompat.createWithResource(context, R.drawable.ic_notification))
                    .setIntent(
                        Intent(context, MainActivity::class.java)
                            .setAction("com.bijthijs.chillmate.OPEN_JOURNAL")
                    )
                    .build()
                ShortcutManagerCompat.pushDynamicShortcut(context, shortcut)
            }
        }
    }

    fun removeAll(context: Context) {
        runCatching {
            val ids = ShortcutManagerCompat.getDynamicShortcuts(context)
                .map { it.id }
                .filter { it.startsWith(PREFIX) }
            ShortcutManagerCompat.removeDynamicShortcuts(context, ids)
        }
    }
}
