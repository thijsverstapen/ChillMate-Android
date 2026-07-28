package com.bijthijs.chillmate.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.bijthijs.chillmate.ChillMateApplication
import com.bijthijs.chillmate.data.AppPrefs
import com.bijthijs.chillmate.service.BackupService
import com.bijthijs.chillmate.ui.ChillTextField
import com.bijthijs.chillmate.ui.PrimaryButton
import com.bijthijs.chillmate.ui.ScreenScaffold
import com.bijthijs.chillmate.ui.theme.ChillCard
import com.bijthijs.chillmate.ui.theme.ChillColors
import com.bijthijs.chillmate.ui.theme.SectionTitle
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Android counterpart of EncryptedBackupService's UI: passphrase-encrypted
 * export/import through the system file picker. No cloud involved unless the
 * user saves the file to one themselves.
 */
@Composable
fun BackupScreen(navController: NavController) {
    val context = LocalContext.current
    val app = context.applicationContext as ChillMateApplication
    val scope = rememberCoroutineScope()

    var passphrase by remember { mutableStateOf("") }
    var statusText by remember { mutableStateOf<String?>(null) }
    var pendingImportUri by remember { mutableStateOf<Uri?>(null) }
    var confirmRestore by remember { mutableStateOf(false) }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val pass = passphrase.toCharArray()
        scope.launch {
            statusText = try {
                val bytes = withContext(Dispatchers.IO) {
                    val data = BackupService.export(app.database, pass, app.prefs)
                    context.contentResolver.openOutputStream(uri)?.use { it.write(data) }
                        ?: error("Could not open the selected location")
                    data
                }
                app.prefs.setLong(AppPrefs.Keys.lastBackupTimestamp, System.currentTimeMillis())
                app.prefs.setString(AppPrefs.Keys.lastBackupStatus, "Encrypted backup exported (${bytes.size / 1024} kB)")
                "Backup exported. Keep the passphrase somewhere safe — without it the file cannot be opened."
            } catch (e: Exception) {
                "Export failed: ${e.message}"
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            pendingImportUri = uri
            confirmRestore = true
        }
    }

    ScreenScaffold(
        title = "Encrypted backup",
        subtitle = "AES-256 encrypted with your passphrase. Goes only where you save it.",
        onBack = { navController.popBackStack() }
    ) {
        ChillCard {
            Text("How it works", color = ChillColors.text, fontWeight = FontWeight.Bold)
            Text(
                "Everything (profile, logs, timers, tests, plans, journal, risk checks) is bundled into " +
                    "one file, encrypted on this phone with the passphrase below, and saved wherever you " +
                    "choose. Restoring replaces the data currently in the app.",
                color = ChillColors.secondaryText,
                fontSize = 13.sp
            )
        }

        SectionTitle("Passphrase")
        ChillTextField(passphrase, { passphrase = it }, "Backup passphrase (min 6 characters)")
        Text(
            "There is no recovery if you forget it. That's the point.",
            color = ChillColors.tertiaryText,
            fontSize = 12.sp
        )

        PrimaryButton(
            "Export encrypted backup",
            enabled = passphrase.length >= 6,
            onClick = {
                exportLauncher.launch("chillmate-backup-${LocalDate.now()}.cmbackup")
            }
        )
        PrimaryButton(
            "Restore from backup",
            tint = ChillColors.secondaryBlue,
            enabled = passphrase.length >= 6,
            onClick = { importLauncher.launch(arrayOf("*/*")) }
        )

        SectionTitle("Automatic snapshot")
        run {
            val lastSnapshot by app.prefs.longFlow(
                com.bijthijs.chillmate.data.AppPrefs.Keys.lastSnapshotAt
            ).collectAsState(initial = 0L)
            ChillCard {
                Text(
                    "ChillMate keeps a daily encrypted snapshot on this phone (hardware-backed key). " +
                        "It protects against data corruption or an accidental delete — it does not " +
                        "survive uninstalling the app." +
                        if (lastSnapshot > 0) "\nLast snapshot: ${com.bijthijs.chillmate.util.formatDateTime(lastSnapshot)}"
                        else "\nNo snapshot yet — one is made within a day of using the app.",
                    color = ChillColors.secondaryText,
                    fontSize = 13.sp
                )
            }
            PrimaryButton(
                "Restore automatic snapshot",
                tint = ChillColors.iconOrange,
                enabled = lastSnapshot > 0,
                onClick = {
                    scope.launch {
                        statusText = try {
                            withContext(Dispatchers.IO) {
                                com.bijthijs.chillmate.service.RecoverySnapshotStore.restoreSnapshot(app)
                            }
                            app.prefs.setLong(
                                com.bijthijs.chillmate.data.AppPrefs.Keys.lastRestoreTimestamp,
                                System.currentTimeMillis()
                            )
                            "Snapshot restored."
                        } catch (e: Exception) {
                            "Snapshot restore failed: ${e.message}"
                        }
                    }
                }
            )
        }

        if (statusText != null) {
            ChillCard(tint = ChillColors.mint.copy(alpha = 0.10f)) {
                Text(statusText ?: "", color = ChillColors.secondaryText, fontSize = 13.sp)
            }
        }
    }

    if (confirmRestore) {
        AlertDialog(
            onDismissRequest = { confirmRestore = false },
            containerColor = ChillColors.surfaceDark,
            title = { Text("Replace current data?", color = ChillColors.text) },
            text = {
                Text(
                    "Restoring this backup replaces everything currently in ChillMate on this phone.",
                    color = ChillColors.secondaryText
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmRestore = false
                    val uri = pendingImportUri ?: return@TextButton
                    val pass = passphrase.toCharArray()
                    scope.launch {
                        statusText = try {
                            withContext(Dispatchers.IO) {
                                val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                                    ?: error("Could not read the selected file")
                                val payload = BackupService.decrypt(bytes, pass)
                                BackupService.restore(app.database, payload)
                                BackupService.restorePrefs(app.prefs, payload)
                            }
                            app.prefs.setLong(AppPrefs.Keys.lastRestoreTimestamp, System.currentTimeMillis())
                            "Backup restored."
                        } catch (e: BackupService.WrongPassphraseException) {
                            "Could not decrypt: wrong passphrase or corrupted file."
                        } catch (e: Exception) {
                            "Restore failed: ${e.message}"
                        }
                    }
                }) { Text("Restore", color = ChillColors.iconOrange) }
            },
            dismissButton = {
                TextButton(onClick = { confirmRestore = false }) {
                    Text("Cancel", color = ChillColors.secondaryText)
                }
            }
        )
    }
}
