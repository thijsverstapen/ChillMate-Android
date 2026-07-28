package com.bijthijs.chillmate.service

import android.app.backup.BackupAgent
import android.app.backup.BackupDataInput
import android.app.backup.BackupDataOutput
import android.app.backup.FullBackupDataOutput
import android.os.ParcelFileDescriptor
import com.bijthijs.chillmate.data.AppPrefs
import kotlinx.coroutines.runBlocking

/**
 * The Android counterpart of iCloud backup: Auto Backup to the user's Google
 * account, end-to-end encrypted by Android with the device lock-screen secret
 * (cloud backup is additionally declared disableIfNoEncryptionCapabilities).
 *
 * Unlike normal Auto Backup, this agent makes it OPT-IN like iOS: the full
 * backup pass is skipped entirely unless the user enabled "Cloud backup" in
 * Settings. Restore (after reinstall) is always accepted — a restore can only
 * exist if the user had opted in before.
 */
class ChillBackupAgent : BackupAgent() {

    override fun onFullBackup(data: FullBackupDataOutput) {
        val enabled = runCatching {
            runBlocking { AppPrefs(this@ChillBackupAgent).getBool(AppPrefs.Keys.cloudBackupEnabled) }
        }.getOrDefault(false)
        if (enabled) {
            super.onFullBackup(data)
        }
    }

    // Key-value backup is unused; Auto Backup handles everything.
    override fun onBackup(
        oldState: ParcelFileDescriptor?,
        data: BackupDataOutput?,
        newState: ParcelFileDescriptor?
    ) = Unit

    override fun onRestore(
        data: BackupDataInput?,
        appVersionCode: Int,
        newState: ParcelFileDescriptor?
    ) = Unit
}
