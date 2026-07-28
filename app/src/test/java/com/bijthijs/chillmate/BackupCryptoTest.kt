package com.bijthijs.chillmate

import com.bijthijs.chillmate.data.NightEntry
import com.bijthijs.chillmate.data.UserProfile
import com.bijthijs.chillmate.service.BackupService
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupCryptoTest {

    private fun samplePayload() = BackupService.Payload(
        createdAt = 1_234_567L,
        profiles = listOf(UserProfile(name = "Test", homeAddress = "Teststraat 1")),
        nightEntries = listOf(NightEntry(hadSex = true, usedCondom = true)),
        stdTests = emptyList(),
        drugTimers = emptyList(),
        plans = emptyList(),
        journalEntries = emptyList(),
        riskChecks = emptyList(),
        stringPrefs = mapOf("trustedContactName" to "Alex"),
        boolPrefs = mapOf("notificationsEnabled" to true)
    )

    @Test
    fun `encrypt-decrypt round trip preserves the full payload`() {
        val payload = samplePayload()
        val encrypted = BackupService.encrypt(
            BackupService.encodePayload(payload), "correct horse battery".toCharArray()
        )
        val decrypted = BackupService.decrypt(encrypted, "correct horse battery".toCharArray())

        assertEquals(payload.createdAt, decrypted.createdAt)
        assertEquals("Test", decrypted.profiles.single().name)
        assertEquals("Teststraat 1", decrypted.profiles.single().homeAddress)
        assertTrue(decrypted.nightEntries.single().usedCondom)
        assertEquals("Alex", decrypted.stringPrefs["trustedContactName"])
        assertEquals(true, decrypted.boolPrefs["notificationsEnabled"])
    }

    @Test
    fun `wrong passphrase fails cleanly, never returning garbage data`() {
        val encrypted = BackupService.encrypt(
            BackupService.encodePayload(samplePayload()), "right".toCharArray()
        )
        assertThrows(BackupService.WrongPassphraseException::class.java) {
            BackupService.decrypt(encrypted, "wrong".toCharArray())
        }
    }

    @Test
    fun `non-backup files are rejected by the magic header check`() {
        assertThrows(IllegalArgumentException::class.java) {
            BackupService.decrypt(ByteArray(64) { it.toByte() }, "pass".toCharArray())
        }
        assertThrows(IllegalArgumentException::class.java) {
            BackupService.decrypt("short".toByteArray(), "pass".toCharArray())
        }
    }

    @Test
    fun `two exports of the same payload differ (random salt and IV)`() {
        val plaintext = BackupService.encodePayload(samplePayload())
        val a = BackupService.encrypt(plaintext, "pass".toCharArray())
        val b = BackupService.encrypt(plaintext, "pass".toCharArray())
        assertTrue(!a.contentEquals(b))
    }
}
