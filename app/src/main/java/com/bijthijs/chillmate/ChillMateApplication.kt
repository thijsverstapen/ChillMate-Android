package com.bijthijs.chillmate

import android.app.Application
import androidx.room.InvalidationTracker
import com.bijthijs.chillmate.data.AppPrefs
import com.bijthijs.chillmate.data.ChillMateDatabase
import com.bijthijs.chillmate.service.ReminderScheduler
import com.bijthijs.chillmate.service.WearSync
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class ChillMateApplication : Application() {
    lateinit var database: ChillMateDatabase
        private set
    lateinit var prefs: AppPrefs
        private set

    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override fun onCreate() {
        super.onCreate()
        database = ChillMateDatabase.get(this)
        prefs = AppPrefs(this)

        appScope.launch {
            // Mirror of the iOS lastAppUseTimestamp bookkeeping + reminder refresh.
            prefs.setLong(AppPrefs.Keys.lastAppUseTimestamp, System.currentTimeMillis())
            ReminderScheduler.applySettings(this@ChillMateApplication)
            WearSync.push(this@ChillMateApplication)
        }

        // Any write to the tables the watch mirrors re-pushes the snapshot,
        // debounced so multi-step edits collapse into one Data Layer item.
        val wearDirty = Channel<Unit>(Channel.CONFLATED)
        database.invalidationTracker.addObserver(
            object : InvalidationTracker.Observer(
                arrayOf("night_entries", "drug_dose_timers", "user_profile")
            ) {
                override fun onInvalidated(tables: Set<String>) {
                    wearDirty.trySend(Unit)
                }
            }
        )
        appScope.launch {
            for (unused in wearDirty) {
                delay(500)
                WearSync.push(this@ChillMateApplication)
            }
        }
    }
}
