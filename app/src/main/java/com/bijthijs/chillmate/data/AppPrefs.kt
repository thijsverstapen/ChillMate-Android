package com.bijthijs.chillmate.data

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "chillmate_prefs")

/**
 * App-level preferences, replacing the iOS @AppStorage keys that apply on Android.
 * Generic accessors keep the many small keys (boundaries, trusted contact, theme…)
 * from ballooning into dozens of near-identical properties.
 */
class AppPrefs(private val context: Context) {

    object Keys {
        val appLockEnabled = booleanPreferencesKey("appLockEnabled")
        val notificationsEnabled = booleanPreferencesKey("notificationsEnabled")
        val discreetNotifications = booleanPreferencesKey("discreetNotifications")
        val dailyAffirmationsEnabled = booleanPreferencesKey("dailyAffirmationsEnabled")
        val themeStyle = stringPreferencesKey("themeStyle")
        val highContrast = booleanPreferencesKey("highContrast")
        val reducedMotion = booleanPreferencesKey("chillReducedMotion")
        val reductionGoalSessions = longPreferencesKey("reductionGoalSessions")
        val reductionGoalCountSubstanceOnly = booleanPreferencesKey("reductionGoalCountSubstanceOnly")
        val dataRetentionMonths = longPreferencesKey("dataRetentionMonths")
        val autoLockMinutes = longPreferencesKey("autoLockMinutes")
        val appLanguage = stringPreferencesKey("appLanguage")
        val country = stringPreferencesKey("country")
        val trustedContactName = stringPreferencesKey("trustedContactName")
        val trustedContactPhone = stringPreferencesKey("trustedContactPhone")
        val emergencyAllergies = stringPreferencesKey("emergencyAllergies")
        val emergencyInstructions = stringPreferencesKey("emergencyInstructions")
        val consentBoundaryWant = stringPreferencesKey("consentBoundaryWant")
        val consentBoundaryNo = stringPreferencesKey("consentBoundaryNo")
        val consentCheckInPhrase = stringPreferencesKey("consentCheckInPhrase")
        val consentExitPlan = stringPreferencesKey("consentExitPlan")
        val recoveryGoal = stringPreferencesKey("recoveryGoal")
        val recoverySupportPerson = stringPreferencesKey("recoverySupportPerson")
        val recoveryCommitment = stringPreferencesKey("recoveryCommitment")
        val recentlyDeletedItems = stringPreferencesKey("recentlyDeletedItems")
        val cachedAffirmations = stringPreferencesKey("cachedAffirmations")
        val notificationTone = stringPreferencesKey("notificationTone")
        val checkInTime = stringPreferencesKey("checkInTime")
        val affirmationTime = stringPreferencesKey("affirmationTime")
        val lastRiskWarningAt = longPreferencesKey("lastRiskWarningAt")
        val customEmergencyNumber = stringPreferencesKey("customEmergencyNumber")
        val lastSelectedTab = stringPreferencesKey("lastSelectedTab")
        val lastBackgroundedAt = longPreferencesKey("lastBackgroundedAt")
        val lastSnapshotAt = longPreferencesKey("lastSnapshotAt")
        val lastDailyRecoveryScore = longPreferencesKey("lastDailyRecoveryScore")
        val appBackgroundPhotoPath = stringPreferencesKey("appBackgroundPhotoPath")
        val highContrastMode = booleanPreferencesKey("highContrastMode")
        val privacyShieldEnabled = booleanPreferencesKey("privacyShieldEnabled")
        val cloudBackupEnabled = booleanPreferencesKey("cloudBackupEnabled")
        val safetyCheckInsEnabled = booleanPreferencesKey("safetyCheckInsEnabled")
        val weekendSafetyEnabled = booleanPreferencesKey("weekendSafetyEnabled")
        val weeklyDigestEnabled = booleanPreferencesKey("weeklyDigestEnabled")
        val stiReminderEnabled = booleanPreferencesKey("stiReminderEnabled")
        val stiReminderMonths = longPreferencesKey("stiReminderMonths")
        val lastAppUseTimestamp = longPreferencesKey("lastAppUseTimestamp")
        val lastBackupTimestamp = longPreferencesKey("lastBackupTimestamp")
        val lastRestoreTimestamp = longPreferencesKey("lastRestoreTimestamp")
        val lastBackupStatus = stringPreferencesKey("lastBackupStatus")
    }

    fun boolFlow(key: Preferences.Key<Boolean>, default: Boolean = false): Flow<Boolean> =
        context.dataStore.data.map { it[key] ?: default }

    fun stringFlow(key: Preferences.Key<String>, default: String = ""): Flow<String> =
        context.dataStore.data.map { it[key] ?: default }

    fun longFlow(key: Preferences.Key<Long>, default: Long = 0L): Flow<Long> =
        context.dataStore.data.map { it[key] ?: default }

    suspend fun setBool(key: Preferences.Key<Boolean>, value: Boolean) {
        context.dataStore.edit { it[key] = value }
    }

    suspend fun setString(key: Preferences.Key<String>, value: String) {
        context.dataStore.edit { it[key] = value }
    }

    suspend fun setLong(key: Preferences.Key<Long>, value: Long) {
        context.dataStore.edit { it[key] = value }
    }

    suspend fun getBool(key: Preferences.Key<Boolean>, default: Boolean = false): Boolean =
        context.dataStore.data.first()[key] ?: default

    suspend fun getString(key: Preferences.Key<String>, default: String = ""): String =
        context.dataStore.data.first()[key] ?: default

    // Kept for existing call sites.
    val appLockEnabled: Flow<Boolean> get() = boolFlow(Keys.appLockEnabled)
    suspend fun setAppLockEnabled(enabled: Boolean) = setBool(Keys.appLockEnabled, enabled)
}
