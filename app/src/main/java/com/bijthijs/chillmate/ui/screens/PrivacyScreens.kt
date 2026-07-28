package com.bijthijs.chillmate.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.bijthijs.chillmate.ChillMateApplication
import com.bijthijs.chillmate.data.AppPrefs
import com.bijthijs.chillmate.data.RecentlyDeletedStore
import com.bijthijs.chillmate.ui.PrimaryButton
import com.bijthijs.chillmate.ui.Routes
import com.bijthijs.chillmate.ui.ScreenScaffold
import com.bijthijs.chillmate.ui.theme.ChillCard
import com.bijthijs.chillmate.ui.theme.ChillColors
import com.bijthijs.chillmate.ui.theme.SectionTitle
import com.bijthijs.chillmate.util.formatDateTime
import kotlinx.coroutines.launch

// ── Privacy receipt (dashboard) ──────────────────────────────────────────────

/** Port of PrivacyReceiptView: what's kept on this phone and which protections are on. */
@Composable
fun PrivacyReceiptScreen(navController: NavController) {
    val app = LocalContext.current.applicationContext as ChillMateApplication
    val appLock by app.prefs.boolFlow(AppPrefs.Keys.appLockEnabled).collectAsState(initial = false)
    val notifications by app.prefs.boolFlow(AppPrefs.Keys.notificationsEnabled).collectAsState(initial = false)
    val discreet by app.prefs.boolFlow(AppPrefs.Keys.discreetNotifications).collectAsState(initial = false)
    val lastBackup by app.prefs.longFlow(AppPrefs.Keys.lastBackupTimestamp).collectAsState(initial = 0L)

    ScreenScaffold(
        title = "Privacy",
        subtitle = "What ChillMate keeps on this phone and which protections are on.",
        onBack = { navController.popBackStack() }
    ) {
        ReceiptRow(
            "Saved on this phone", true,
            "Profile, logs, timers, STI tests, plans, risk checks, journal entries, trusted contact, and preferences."
        )
        ReceiptRow(
            "App sandbox encryption", true,
            "Data lives in the app's private, device-encrypted storage. Android app backup is disabled."
        )
        ReceiptRow(
            "App lock", appLock,
            if (appLock) "Fingerprint, face, or device PIN before the app opens."
            else "Off. Turn it on in Settings for an extra layer."
        )
        ReceiptRow(
            "Health platforms", false,
            "ChillMate has no connection to Health Connect or any health platform on this phone. By design."
        )
        ReceiptRow(
            "Notifications", notifications,
            if (notifications) "On. Discreet lock-screen wording is ${if (discreet) "on" else "off"}."
            else "Notifications are off."
        )
        ReceiptRow(
            "Encrypted backup", lastBackup > 0,
            if (lastBackup > 0) "Last passphrase-encrypted export: ${formatDateTime(lastBackup)}."
            else "No backup exported yet. Backups are optional and passphrase-encrypted."
        )
        run {
            val cloudBackup by app.prefs.boolFlow(
                com.bijthijs.chillmate.data.AppPrefs.Keys.cloudBackupEnabled
            ).collectAsState(initial = false)
            ReceiptRow(
                "Cloud backup", cloudBackup,
                if (cloudBackup) "Android backs data up to your Google account, end-to-end encrypted with your device lock."
                else "Off. Data only leaves this phone in backups you export yourself."
            )
        }

        SectionTitle("More privacy tools")
        NavRow("Security check") { navController.navigate(Routes.SECURITY_CHECK) }
        NavRow("Privacy timeline") { navController.navigate(Routes.PRIVACY_TIMELINE) }
        NavRow("Recently deleted") { navController.navigate(Routes.RECENTLY_DELETED) }
        NavRow("Privacy Policy") { navController.navigate(Routes.PRIVACY_POLICY) }
        NavRow("Terms of Use") { navController.navigate(Routes.TERMS) }
    }
}

@Composable
private fun ReceiptRow(title: String, enabled: Boolean, detail: String) {
    ChillCard {
        Row {
            Text(
                title,
                color = ChillColors.text,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            Text(
                if (enabled) "On" else "Off",
                color = if (enabled) ChillColors.mint else ChillColors.tertiaryText,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp
            )
        }
        Text(detail, color = ChillColors.secondaryText, fontSize = 13.sp)
    }
}

@Composable
private fun NavRow(title: String, onClick: () -> Unit) {
    ChillCard(modifier = Modifier.clickable(onClick = onClick)) {
        Row {
            Text(title, color = ChillColors.text, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            Text("›", color = ChillColors.tertiaryText, fontSize = 18.sp)
        }
    }
}

// ── Security health check ────────────────────────────────────────────────────

/** Port of SecurityHealthCheckView. */
@Composable
fun SecurityHealthCheckScreen(navController: NavController) {
    val app = LocalContext.current.applicationContext as ChillMateApplication
    val appLock by app.prefs.boolFlow(AppPrefs.Keys.appLockEnabled).collectAsState(initial = false)
    val discreet by app.prefs.boolFlow(AppPrefs.Keys.discreetNotifications).collectAsState(initial = false)
    val lastBackup by app.prefs.longFlow(AppPrefs.Keys.lastBackupTimestamp).collectAsState(initial = 0L)

    val checks = listOf(
        Triple("Local encryption", "App data lives in Android's device-encrypted private storage.", true),
        Triple("App lock", "Fingerprint, face, or PIN before opening.", appLock),
        Triple("Encrypted backup", "A passphrase-encrypted export exists somewhere safe.", lastBackup > 0),
        Triple("Discreet notifications", "Lock-screen text stays vague.", discreet),
        Triple("No health platform sync", "Nothing is shared with Health Connect — always on, by design.", true)
    )
    val onCount = checks.count { it.third }

    ScreenScaffold(
        title = "Security check",
        subtitle = "$onCount of ${checks.size} protections are on.",
        onBack = { navController.popBackStack() }
    ) {
        checks.forEach { (title, detail, isOn) ->
            ChillCard(tint = if (isOn) ChillColors.mint.copy(alpha = 0.08f) else ChillColors.surfaceDark) {
                Row {
                    Text(
                        if (isOn) "✓" else "○",
                        color = if (isOn) ChillColors.mint else ChillColors.tertiaryText,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "  $title",
                        color = ChillColors.text,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                }
                Text(detail, color = ChillColors.secondaryText, fontSize = 13.sp)
            }
        }
    }
}

// ── Privacy timeline ─────────────────────────────────────────────────────────

/** Port of PrivacyTimelineView: history of backups, restores, and privacy choices. */
@Composable
fun PrivacyTimelineScreen(navController: NavController) {
    val app = LocalContext.current.applicationContext as ChillMateApplication
    val lastBackup by app.prefs.longFlow(AppPrefs.Keys.lastBackupTimestamp).collectAsState(initial = 0L)
    val lastRestore by app.prefs.longFlow(AppPrefs.Keys.lastRestoreTimestamp).collectAsState(initial = 0L)
    val lastUse by app.prefs.longFlow(AppPrefs.Keys.lastAppUseTimestamp).collectAsState(initial = 0L)
    val backupStatus by app.prefs.stringFlow(AppPrefs.Keys.lastBackupStatus).collectAsState(initial = "")
    val appLock by app.prefs.boolFlow(AppPrefs.Keys.appLockEnabled).collectAsState(initial = false)
    val discreet by app.prefs.boolFlow(AppPrefs.Keys.discreetNotifications).collectAsState(initial = false)

    ScreenScaffold(
        title = "Privacy timeline",
        subtitle = "A simple history of backups, restores, lock choices, and privacy settings.",
        onBack = { navController.popBackStack() }
    ) {
        TimelineRow("Encrypted backup", backupStatus.ifBlank { if (lastBackup > 0) "Exported" else "Never exported" }, lastBackup)
        TimelineRow("Backup restore", "Latest restore attempt", lastRestore)
        TimelineRow("App lock", if (appLock) "Biometric/PIN lock is on" else "No extra app lock is on", 0L)
        TimelineRow("Notifications", if (discreet) "Discreet text is on" else "Detailed text may show", 0L)
        TimelineRow("Last opened", "Latest app activity saved locally", lastUse)
    }
}

@Composable
private fun TimelineRow(title: String, detail: String, timestamp: Long) {
    ChillCard {
        Text(title, color = ChillColors.text, fontWeight = FontWeight.Bold)
        Text(detail, color = ChillColors.secondaryText, fontSize = 13.sp)
        if (timestamp > 0) {
            Text(formatDateTime(timestamp), color = ChillColors.tertiaryText, fontSize = 11.sp)
        }
    }
}

// ── Recently deleted ─────────────────────────────────────────────────────────

/** Port of RecentlyDeletedView: metadata of removed items, never the data itself. */
@Composable
fun RecentlyDeletedScreen(navController: NavController) {
    val app = LocalContext.current.applicationContext as ChillMateApplication
    val scope = rememberCoroutineScope()
    val raw by app.prefs.stringFlow(AppPrefs.Keys.recentlyDeletedItems, "[]").collectAsState(initial = "[]")
    val items = RecentlyDeletedStore.decode(raw)

    ScreenScaffold(
        title = "Recently deleted",
        subtitle = "Helps you remember what was removed. To restore actual data, use an encrypted backup.",
        onBack = { navController.popBackStack() }
    ) {
        if (items.isEmpty()) {
            Text("No deleted items have been recorded.", color = ChillColors.tertiaryText, fontSize = 13.sp)
        } else {
            items.forEach { item ->
                ChillCard {
                    Text(item.title, color = ChillColors.text, fontWeight = FontWeight.Bold)
                    Text(item.detail, color = ChillColors.secondaryText, fontSize = 13.sp)
                    Text(
                        "${item.kind} • ${formatDateTime(item.deletedAt)}",
                        color = ChillColors.tertiaryText,
                        fontSize = 11.sp
                    )
                }
            }
            PrimaryButton("Clear this list", tint = ChillColors.iconOrange, onClick = {
                scope.launch { RecentlyDeletedStore.clear(app.prefs) }
            })
        }
    }
}
