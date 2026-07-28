package com.bijthijs.chillmate.service

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import com.bijthijs.chillmate.ChillMateApplication
import java.io.File
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Automatic on-device recovery snapshot, the Android counterpart of the iOS
 * encrypted recovery backup. A daily worker serializes everything and encrypts
 * it with a hardware-backed Android Keystore key into app-private storage.
 *
 * Protects against corruption or an accidental "delete all data". It cannot
 * survive an uninstall (the Keystore key and file are both removed then) —
 * cross-install recovery is what the passphrase export is for.
 */
object RecoverySnapshotStore {
    private const val KEY_ALIAS = "chillmate_recovery"
    private const val FILE_NAME = "recovery.snapshot"

    private fun snapshotFile(app: ChillMateApplication): File =
        File(app.filesDir, FILE_NAME)

    fun hasSnapshot(app: ChillMateApplication): Boolean = snapshotFile(app).exists()

    suspend fun writeSnapshot(app: ChillMateApplication) {
        val plaintext = BackupService.encodePayload(
            BackupService.buildPayload(app.database, app.prefs)
        )
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key())
        val bytes = cipher.iv + cipher.doFinal(plaintext)
        snapshotFile(app).writeBytes(bytes)
    }

    suspend fun restoreSnapshot(app: ChillMateApplication) {
        val bytes = snapshotFile(app).readBytes()
        val iv = bytes.copyOfRange(0, 12)
        val ciphertext = bytes.copyOfRange(12, bytes.size)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(128, iv))
        val payload = BackupService.decodePayload(cipher.doFinal(ciphertext))
        BackupService.restore(app.database, payload)
        BackupService.restorePrefs(app.prefs, payload)
    }

    private fun key(): SecretKey {
        val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (keyStore.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return it }

        val generator = KeyGenerator.getInstance(
            KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore"
        )
        generator.init(
            KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
        )
        return generator.generateKey()
    }
}
