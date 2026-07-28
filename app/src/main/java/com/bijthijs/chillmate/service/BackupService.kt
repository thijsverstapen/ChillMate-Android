package com.bijthijs.chillmate.service

import com.bijthijs.chillmate.data.ChillMateDatabase
import com.bijthijs.chillmate.data.DrugDoseTimerRecord
import com.bijthijs.chillmate.data.JournalEntry
import com.bijthijs.chillmate.data.NightEntry
import com.bijthijs.chillmate.data.RiskCheckRecord
import com.bijthijs.chillmate.data.SaferSessionPlan
import com.bijthijs.chillmate.data.StdTestRecord
import com.bijthijs.chillmate.data.UserProfile
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec
import kotlinx.coroutines.flow.first
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/**
 * Passphrase-encrypted backup, the Android counterpart of EncryptedBackupService.
 * AES-256-GCM with a PBKDF2-derived key; the file never leaves the device unless
 * the user explicitly saves or shares it.
 *
 * File format: "CMBK1" magic • 16-byte salt • 12-byte IV • ciphertext(JSON payload).
 */
object BackupService {
    private val MAGIC = "CMBK1".toByteArray(Charsets.US_ASCII)
    private const val SALT_LENGTH = 16
    private const val IV_LENGTH = 12
    private const val PBKDF2_ITERATIONS = 150_000
    private const val KEY_BITS = 256

    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    @Serializable
    data class Payload(
        val version: Int = 2,
        val createdAt: Long,
        val profiles: List<UserProfile>,
        val nightEntries: List<NightEntry>,
        val stdTests: List<StdTestRecord>,
        val drugTimers: List<DrugDoseTimerRecord>,
        val plans: List<SaferSessionPlan>,
        val journalEntries: List<JournalEntry>,
        val riskChecks: List<RiskCheckRecord>,
        /** v2: string preferences (boundaries, trusted contact, settings). */
        val stringPrefs: Map<String, String> = emptyMap(),
        val boolPrefs: Map<String, Boolean> = emptyMap()
    )

    class WrongPassphraseException : Exception("Could not decrypt backup — wrong passphrase or corrupted file")

    /** String preferences carried in backups (v2+). */
    private val backedUpStringKeys = listOf(
        com.bijthijs.chillmate.data.AppPrefs.Keys.trustedContactName,
        com.bijthijs.chillmate.data.AppPrefs.Keys.trustedContactPhone,
        com.bijthijs.chillmate.data.AppPrefs.Keys.emergencyAllergies,
        com.bijthijs.chillmate.data.AppPrefs.Keys.emergencyInstructions,
        com.bijthijs.chillmate.data.AppPrefs.Keys.consentBoundaryWant,
        com.bijthijs.chillmate.data.AppPrefs.Keys.consentBoundaryNo,
        com.bijthijs.chillmate.data.AppPrefs.Keys.consentCheckInPhrase,
        com.bijthijs.chillmate.data.AppPrefs.Keys.consentExitPlan,
        com.bijthijs.chillmate.data.AppPrefs.Keys.recoveryGoal,
        com.bijthijs.chillmate.data.AppPrefs.Keys.recoverySupportPerson,
        com.bijthijs.chillmate.data.AppPrefs.Keys.recoveryCommitment,
        com.bijthijs.chillmate.data.AppPrefs.Keys.country,
        com.bijthijs.chillmate.data.AppPrefs.Keys.appLanguage,
        com.bijthijs.chillmate.data.AppPrefs.Keys.themeStyle,
        com.bijthijs.chillmate.data.AppPrefs.Keys.notificationTone,
        com.bijthijs.chillmate.data.AppPrefs.Keys.checkInTime,
        com.bijthijs.chillmate.data.AppPrefs.Keys.affirmationTime,
        com.bijthijs.chillmate.data.AppPrefs.Keys.customEmergencyNumber
    )

    private val backedUpBoolKeys = listOf(
        com.bijthijs.chillmate.data.AppPrefs.Keys.notificationsEnabled,
        com.bijthijs.chillmate.data.AppPrefs.Keys.discreetNotifications,
        com.bijthijs.chillmate.data.AppPrefs.Keys.dailyAffirmationsEnabled
    )

    suspend fun buildPayload(
        db: ChillMateDatabase,
        prefs: com.bijthijs.chillmate.data.AppPrefs? = null
    ): Payload {
        val stringPrefs = prefs?.let { p ->
            backedUpStringKeys.associate { it.name to p.getString(it) }
                .filterValues { it.isNotEmpty() }
        } ?: emptyMap()
        val boolPrefs = prefs?.let { p ->
            backedUpBoolKeys.associate { it.name to p.getBool(it) }
        } ?: emptyMap()

        return Payload(
            createdAt = System.currentTimeMillis(),
            profiles = listOfNotNull(db.userProfileDao().getProfile()),
            nightEntries = db.nightEntryDao().observeAll().first(),
            stdTests = db.stdTestDao().observeAll().first(),
            drugTimers = db.drugTimerDao().observeAll().first(),
            plans = db.saferSessionPlanDao().observeAll().first(),
            journalEntries = db.journalDao().observeAll().first(),
            riskChecks = db.riskCheckDao().observeRecent().first(),
            stringPrefs = stringPrefs,
            boolPrefs = boolPrefs
        )
    }

    fun encodePayload(payload: Payload): ByteArray =
        json.encodeToString(payload).toByteArray(Charsets.UTF_8)

    fun decodePayload(bytes: ByteArray): Payload =
        json.decodeFromString(bytes.toString(Charsets.UTF_8))

    suspend fun export(
        db: ChillMateDatabase,
        passphrase: CharArray,
        prefs: com.bijthijs.chillmate.data.AppPrefs? = null
    ): ByteArray = encrypt(encodePayload(buildPayload(db, prefs)), passphrase)

    /** Encrypts arbitrary plaintext into the CMBK1 container (testable without a DB). */
    fun encrypt(plaintext: ByteArray, passphrase: CharArray): ByteArray {
        val random = SecureRandom()
        val salt = ByteArray(SALT_LENGTH).also(random::nextBytes)
        val iv = ByteArray(IV_LENGTH).also(random::nextBytes)

        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, deriveKey(passphrase, salt), GCMParameterSpec(128, iv))
        val ciphertext = cipher.doFinal(plaintext)

        return MAGIC + salt + iv + ciphertext
    }

    fun decrypt(data: ByteArray, passphrase: CharArray): Payload {
        require(data.size > MAGIC.size + SALT_LENGTH + IV_LENGTH) { "Not a ChillMate backup file" }
        require(data.copyOfRange(0, MAGIC.size).contentEquals(MAGIC)) { "Not a ChillMate backup file" }

        val salt = data.copyOfRange(MAGIC.size, MAGIC.size + SALT_LENGTH)
        val iv = data.copyOfRange(MAGIC.size + SALT_LENGTH, MAGIC.size + SALT_LENGTH + IV_LENGTH)
        val ciphertext = data.copyOfRange(MAGIC.size + SALT_LENGTH + IV_LENGTH, data.size)

        val plaintext = try {
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, deriveKey(passphrase, salt), GCMParameterSpec(128, iv))
            cipher.doFinal(ciphertext)
        } catch (e: Exception) {
            throw WrongPassphraseException()
        }
        return json.decodeFromString(plaintext.toString(Charsets.UTF_8))
    }

    /** Restores the preference subset carried in v2 backups. */
    suspend fun restorePrefs(prefs: com.bijthijs.chillmate.data.AppPrefs, payload: Payload) {
        val stringKeys = backedUpStringKeys.associateBy { it.name }
        payload.stringPrefs.forEach { (name, value) ->
            stringKeys[name]?.let { prefs.setString(it, value) }
        }
        val boolKeys = backedUpBoolKeys.associateBy { it.name }
        payload.boolPrefs.forEach { (name, value) ->
            boolKeys[name]?.let { prefs.setBool(it, value) }
        }
    }

    /** Replaces all current data with the backup contents. */
    suspend fun restore(db: ChillMateDatabase, payload: Payload) {
        db.nightEntryDao().deleteAll()
        db.stdTestDao().deleteAll()
        db.drugTimerDao().deleteAll()
        db.saferSessionPlanDao().deleteAll()
        db.journalDao().deleteAll()
        db.riskCheckDao().deleteAll()
        db.userProfileDao().deleteAll()

        payload.profiles.forEach { db.userProfileDao().upsert(it) }
        payload.nightEntries.forEach { db.nightEntryDao().upsert(it) }
        payload.stdTests.forEach { db.stdTestDao().upsert(it) }
        payload.drugTimers.forEach { db.drugTimerDao().upsert(it) }
        payload.plans.forEach { db.saferSessionPlanDao().upsert(it) }
        payload.journalEntries.forEach { db.journalDao().upsert(it) }
        payload.riskChecks.forEach { db.riskCheckDao().upsert(it) }
    }

    private fun deriveKey(passphrase: CharArray, salt: ByteArray): SecretKeySpec {
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val key = factory.generateSecret(PBEKeySpec(passphrase, salt, PBKDF2_ITERATIONS, KEY_BITS))
        return SecretKeySpec(key.encoded, "AES")
    }
}
