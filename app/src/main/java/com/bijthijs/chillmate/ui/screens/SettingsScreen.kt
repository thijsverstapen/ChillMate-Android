package com.bijthijs.chillmate.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ListAlt
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.filled.Accessibility
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.ManageAccounts
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Watch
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.bijthijs.chillmate.ChillMateApplication
import com.bijthijs.chillmate.data.AppPrefs
import com.bijthijs.chillmate.service.AffirmationAiService
import com.bijthijs.chillmate.service.Notifications
import com.bijthijs.chillmate.service.ReminderScheduler
import com.bijthijs.chillmate.ui.IconBadge
import com.bijthijs.chillmate.ui.L10n
import com.bijthijs.chillmate.ui.LabeledSwitch
import com.bijthijs.chillmate.ui.PrimaryButton
import com.bijthijs.chillmate.ui.Routes
import com.bijthijs.chillmate.ui.ScreenScaffold
import com.bijthijs.chillmate.ui.theme.ChillCard
import com.bijthijs.chillmate.ui.theme.ChillColors
import com.bijthijs.chillmate.ui.theme.ThemeStyle
import com.bijthijs.chillmate.util.formatFullDate
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Port of SettingsView. Mirrors the iOS category pattern: a scannable landing
 * list of category cards, each opening a focused sub-page with just that
 * category's controls — instead of one endless scroll.
 */
/**
 * Categories mirror the iOS SettingsSectionPage order, titles, subtitles, and
 * symbols exactly (adapted per platform: Fingerprint not Face ID, Google not
 * iCloud, Wear OS not Apple Watch). Icons are uniformly primary-tinted like iOS.
 */
private enum class SettingsCategory(val title: String, val subtitle: String, val icon: ImageVector) {
    PRIVACY("Privacy & lock", "Fingerprint, PIN, and local protection", Icons.Filled.Lock),
    PRIVACY_DASHBOARD("Privacy dashboard", "What is stored, exported, and never shared", Icons.AutoMirrored.Filled.ListAlt),
    PERMISSIONS("Permissions", "System access", Icons.Filled.VerifiedUser),
    NOTIFICATIONS("Notifications", "Check-ins and affirmations", Icons.Filled.Notifications),
    BACKUP("Backup", "Encrypted backup and restore", Icons.Filled.CloudUpload),
    ACCESSIBILITY("Accessibility", "Readable, calm, and one-handed app behavior", Icons.Filled.Accessibility),
    APPEARANCE("Appearance", "Adaptive background and photos", Icons.Filled.Palette),
    LANGUAGE("Language", "Interface language", Icons.Filled.Translate),
    WEAR("Wear OS", "Companion preferences", Icons.Filled.Watch),
    GOALS("Reduction goals", "Max sessions per month and reduction tracking", Icons.AutoMirrored.Filled.TrendingDown),
    SAFETY("Safety review", "Medical wording, evidence limits, and review status", Icons.Filled.VerifiedUser),
    ACCOUNT("Account data", "Export backup, delete account, and stored data", Icons.Filled.ManageAccounts)
}

@Composable
fun SettingsScreen(navController: NavController) {
    val context = LocalContext.current
    val app = context.applicationContext as ChillMateApplication
    val scope = rememberCoroutineScope()

    var category by remember { mutableStateOf<SettingsCategory?>(null) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    // System back returns to the category list before leaving Settings.
    BackHandler(enabled = category != null) { category = null }

    val current = category
    ScreenScaffold(
        title = current?.let { L10n.t(it.title) } ?: "Settings",
        subtitle = current?.let { L10n.t(it.subtitle) } ?: "Locks, alerts, look, and your data",
        onBack = { if (category != null) category = null else navController.popBackStack() }
    ) {
        when (current) {
            null -> {
                // Flat list of category cards, exactly like iOS.
                SettingsCategory.entries.forEach { c ->
                    if (c == SettingsCategory.PRIVACY_DASHBOARD) {
                        CategoryCard(c) { navController.navigate(Routes.PRIVACY) }
                    } else {
                        CategoryCard(c) { category = c }
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    appVersionText(context),
                    color = ChillColors.tertiaryText,
                    fontSize = 12.sp,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
            }
            SettingsCategory.PRIVACY -> PrivacyLockSettings(app, scope)
            SettingsCategory.PRIVACY_DASHBOARD -> Unit // navigates out from the landing
            SettingsCategory.PERMISSIONS -> PermissionsSettings(app, scope, context)
            SettingsCategory.NOTIFICATIONS -> NotificationsSettings(app, scope, context)
            SettingsCategory.BACKUP -> BackupSettings(app, scope, context, navController)
            SettingsCategory.ACCESSIBILITY -> AccessibilitySettings(app, scope)
            SettingsCategory.APPEARANCE -> AppearanceSettings(app, scope, context)
            SettingsCategory.LANGUAGE -> LanguageSettings(app, scope)
            SettingsCategory.WEAR -> WearSettings()
            SettingsCategory.GOALS -> GoalsSettings(app, scope)
            SettingsCategory.SAFETY -> SafetyReviewSettings()
            SettingsCategory.ACCOUNT -> AccountDataSettings(app, scope, context, navController) { showDeleteConfirm = true }
        }
    }

    if (showDeleteConfirm) {
        DeleteAllDialog(app, context, scope) { showDeleteConfirm = false }
    }
}

private fun appVersionText(context: android.content.Context): String = runCatching {
    val pkg = context.packageManager.getPackageInfo(context.packageName, 0)
    val code = if (Build.VERSION.SDK_INT >= 28) pkg.longVersionCode else pkg.versionCode.toLong()
    "ChillMate ${pkg.versionName} ($code)"
}.getOrDefault("ChillMate")

@Composable
private fun CategoryCard(category: SettingsCategory, onClick: () -> Unit) {
    ChillCard(modifier = Modifier.clickable(onClick = onClick)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            // Uniform primary-tinted icon badge, matching iOS.
            IconBadge(category.icon, ChillColors.primary)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(L10n.t(category.title), color = ChillColors.text, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                Text(L10n.t(category.subtitle), color = ChillColors.tertiaryText, fontSize = 12.sp)
            }
            Text("›", color = ChillColors.tertiaryText, fontSize = 20.sp)
        }
    }
}

// ── Notifications ────────────────────────────────────────────────────────────

@Composable
private fun NotificationsSettings(app: ChillMateApplication, scope: CoroutineScope, context: android.content.Context) {
    val notificationsEnabled by app.prefs.boolFlow(AppPrefs.Keys.notificationsEnabled).collectAsState(initial = false)
    val discreet by app.prefs.boolFlow(AppPrefs.Keys.discreetNotifications).collectAsState(initial = false)
    val affirmations by app.prefs.boolFlow(AppPrefs.Keys.dailyAffirmationsEnabled).collectAsState(initial = false)
    val language by app.prefs.stringFlow(AppPrefs.Keys.appLanguage, "en").collectAsState(initial = "en")

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        scope.launch {
            app.prefs.setBool(AppPrefs.Keys.notificationsEnabled, granted)
            ReminderScheduler.applySettings(context)
        }
    }

    ChillCard {
        LabeledSwitch(
            label = "Gentle reminders",
            checked = notificationsEnabled,
            onCheckedChange = { enabled ->
                if (enabled && Build.VERSION.SDK_INT >= 33 && !Notifications.canPost(context)) {
                    permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    scope.launch {
                        app.prefs.setBool(AppPrefs.Keys.notificationsEnabled, enabled)
                        ReminderScheduler.applySettings(context)
                    }
                }
            },
            subtitle = "Evening check-in, inactivity nudges, aftercare follow-ups, and STI results reminders. Never a live timer."
        )
        if (notificationsEnabled) {
            LabeledSwitch(
                label = "Discreet wording",
                checked = discreet,
                onCheckedChange = { scope.launch { app.prefs.setBool(AppPrefs.Keys.discreetNotifications, it) } },
                subtitle = "Lock-screen text stays vague (\"Private check-in\")."
            )
            LabeledSwitch(
                label = "Daily affirmations",
                checked = affirmations,
                onCheckedChange = { scope.launch { app.prefs.setBool(AppPrefs.Keys.dailyAffirmationsEnabled, it) } },
                subtitle = "A short supportive note, once a day."
            )
            val safetyCheckIns by app.prefs.boolFlow(AppPrefs.Keys.safetyCheckInsEnabled).collectAsState(initial = false)
            LabeledSwitch(
                label = "Safety check-ins during sessions",
                checked = safetyCheckIns,
                onCheckedChange = { scope.launch { app.prefs.setBool(AppPrefs.Keys.safetyCheckInsEnabled, it) } },
                subtitle = "While a dose timer is running, send more noticeable check-ins with a one-tap way to reach your trusted contact or emergency services if something feels wrong."
            )
            val weekendSafety by app.prefs.boolFlow(AppPrefs.Keys.weekendSafetyEnabled).collectAsState(initial = false)
            LabeledSwitch(
                label = "Weekend night check-ins",
                checked = weekendSafety,
                onCheckedChange = {
                    scope.launch {
                        app.prefs.setBool(AppPrefs.Keys.weekendSafetyEnabled, it)
                        ReminderScheduler.applySettings(context)
                    }
                },
                subtitle = "On weekend nights (12 to 6 am), a discreet \"you okay?\" with one-tap help."
            )
            val weeklyDigest by app.prefs.boolFlow(AppPrefs.Keys.weeklyDigestEnabled).collectAsState(initial = false)
            LabeledSwitch(
                label = "Weekly summary",
                checked = weeklyDigest,
                onCheckedChange = {
                    scope.launch {
                        app.prefs.setBool(AppPrefs.Keys.weeklyDigestEnabled, it)
                        ReminderScheduler.applySettings(context)
                    }
                },
                subtitle = "Sunday evening digest of your streak, score, and recent logs."
            )
            val stiReminder by app.prefs.boolFlow(AppPrefs.Keys.stiReminderEnabled).collectAsState(initial = false)
            LabeledSwitch(
                label = "STI test reminders",
                checked = stiReminder,
                onCheckedChange = {
                    scope.launch {
                        app.prefs.setBool(AppPrefs.Keys.stiReminderEnabled, it)
                        ReminderScheduler.applySettings(context)
                    }
                },
                subtitle = "Remind you to get tested on a regular schedule."
            )
            if (stiReminder) {
                val months by app.prefs.longFlow(AppPrefs.Keys.stiReminderMonths, 3L).collectAsState(initial = 3L)
                val options = listOf(
                    1L to "Every month", 2L to "Every 2 months", 3L to "Every 3 months",
                    6L to "Every 6 months", 12L to "Once a year"
                )
                com.bijthijs.chillmate.ui.ChipFlowRow(
                    options = options.map { it.second },
                    isSelected = { label -> options.first { it.second == label }.first == months },
                    onToggle = { label ->
                        val value = options.first { it.second == label }.first
                        scope.launch {
                            app.prefs.setLong(AppPrefs.Keys.stiReminderMonths, value)
                            ReminderScheduler.rescheduleStiRoutine(context, value)
                        }
                    }
                )
            }
        }
    }

    if (notificationsEnabled) {
        ChillCard {
            Text("Wording", color = ChillColors.text, fontWeight = FontWeight.Bold)
            val tone by app.prefs.stringFlow(AppPrefs.Keys.notificationTone, "Gentle").collectAsState(initial = "Gentle")
            com.bijthijs.chillmate.ui.ChipFlowRow(
                options = listOf("Gentle", "Direct", "Minimal", "Playful"),
                isSelected = { it == tone },
                onToggle = { scope.launch { app.prefs.setString(AppPrefs.Keys.notificationTone, it) } }
            )
            Text(
                "Gentle: full wording. Direct: one short sentence. Minimal: only \"Private check-in\". Playful: light, but still serious.",
                color = ChillColors.tertiaryText,
                fontSize = 12.sp
            )
            val checkInTime by app.prefs.stringFlow(AppPrefs.Keys.checkInTime, "10:00").collectAsState(initial = "10:00")
            val affirmationTime by app.prefs.stringFlow(AppPrefs.Keys.affirmationTime, "11:15").collectAsState(initial = "11:15")
            TimeRow("Daily check-in", checkInTime) { newTime ->
                scope.launch {
                    app.prefs.setString(AppPrefs.Keys.checkInTime, newTime)
                    ReminderScheduler.applySettings(context)
                }
            }
            TimeRow("Daily affirmation", affirmationTime) { newTime ->
                scope.launch {
                    app.prefs.setString(AppPrefs.Keys.affirmationTime, newTime)
                    ReminderScheduler.applySettings(context)
                }
            }
        }
    }

    if (notificationsEnabled && affirmations) {
        var aiStatus by remember { mutableStateOf<String?>(null) }
        var aiBusy by remember { mutableStateOf(false) }
        ChillCard {
            Text("On-device AI affirmations", color = ChillColors.text, fontWeight = FontWeight.Bold)
            Text(
                "On supported phones, Gemini Nano can write fresh affirmations fully on-device — " +
                    "nothing leaves your phone. Otherwise the built-in set is used.",
                color = ChillColors.secondaryText,
                fontSize = 13.sp
            )
            PrimaryButton(
                if (aiBusy) "Generating…" else "Refresh with on-device AI",
                enabled = !aiBusy,
                tint = ChillColors.iconPurple,
                onClick = {
                    aiBusy = true
                    scope.launch {
                        val generated = AffirmationAiService.generateAffirmations(context, 14, language)
                        aiStatus = if (generated != null) {
                            app.prefs.setString(AppPrefs.Keys.cachedAffirmations, generated.joinToString("\n"))
                            "Generated ${generated.size} fresh affirmations on-device."
                        } else {
                            "Gemini Nano isn't available on this phone — using the curated set instead."
                        }
                        aiBusy = false
                    }
                }
            )
            aiStatus?.let { Text(it, color = ChillColors.tertiaryText, fontSize = 12.sp) }
        }
    }
}

// ── Privacy & lock ───────────────────────────────────────────────────────────

@Composable
private fun PrivacyLockSettings(app: ChillMateApplication, scope: CoroutineScope) {
    val appLockEnabled by app.prefs.boolFlow(AppPrefs.Keys.appLockEnabled).collectAsState(initial = false)
    ChillCard {
        LabeledSwitch(
            label = "Lock ChillMate",
            checked = appLockEnabled,
            onCheckedChange = { enabled -> scope.launch { app.prefs.setAppLockEnabled(enabled) } },
            subtitle = "Fingerprint, face, or device PIN before the app opens."
        )
        val shieldEnabled by app.prefs.boolFlow(AppPrefs.Keys.privacyShieldEnabled).collectAsState(initial = false)
        LabeledSwitch(
            label = "Privacy shield",
            checked = shieldEnabled,
            onCheckedChange = { scope.launch { app.prefs.setBool(AppPrefs.Keys.privacyShieldEnabled, it) } },
            subtitle = "Blocks screenshots and blanks ChillMate in the app switcher."
        )
        if (appLockEnabled) {
            val autoLock by app.prefs.longFlow(AppPrefs.Keys.autoLockMinutes).collectAsState(initial = 0L)
            Text("Auto-lock", color = ChillColors.text, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
            val lockOptions = listOf(
                0L to "Immediately", 1L to "After 1 minute", 5L to "After 5 minutes",
                15L to "After 15 minutes", 60L to "After 1 hour"
            )
            com.bijthijs.chillmate.ui.ChipFlowRow(
                options = lockOptions.map { it.second },
                isSelected = { label -> lockOptions.first { it.second == label }.first == autoLock },
                onToggle = { label ->
                    val v = lockOptions.first { it.second == label }.first
                    scope.launch { app.prefs.setLong(AppPrefs.Keys.autoLockMinutes, v) }
                },
                tint = ChillColors.secondaryBlue
            )
        }
    }
}

// ── Permissions (Android system access) ──────────────────────────────────────

@Composable
private fun PermissionsSettings(app: ChillMateApplication, scope: CoroutineScope, context: android.content.Context) {
    val notifGranted = Build.VERSION.SDK_INT < 33 || Notifications.canPost(context)
    ChillCard {
        Text("System access", color = ChillColors.text, fontWeight = FontWeight.Bold)
        PermissionRow("Notifications", if (notifGranted) "Allowed" else "Not allowed")
        PermissionRow("Location", "Used only on a tap while logging a night — never in the background")
        PermissionRow("Health platform", "Not used — ChillMate never connects to Health Connect")
        Text(
            "ChillMate never uploads your data. Network access exists only so Play Store tips and " +
                "watch pairing work. Manage system permissions in Android settings.",
            color = ChillColors.tertiaryText,
            fontSize = 12.sp
        )
        PrimaryButton("Open app settings", tint = ChillColors.surfaceDark, onClick = {
            runCatching {
                context.startActivity(
                    android.content.Intent(
                        android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        android.net.Uri.fromParts("package", context.packageName, null)
                    ).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            }
        })
    }
}

@Composable
private fun PermissionRow(label: String, value: String) {
    Row {
        Text(L10n.t(label), color = ChillColors.text, fontSize = 14.sp, modifier = Modifier.weight(1f))
        Text(L10n.t(value), color = ChillColors.secondaryText, fontSize = 12.sp)
    }
}

// ── Backup ───────────────────────────────────────────────────────────────────

@Composable
private fun BackupSettings(
    app: ChillMateApplication,
    scope: CoroutineScope,
    context: android.content.Context,
    navController: NavController
) {
    ChillCard {
        val cloudBackup by app.prefs.boolFlow(AppPrefs.Keys.cloudBackupEnabled).collectAsState(initial = false)
        LabeledSwitch(
            label = "Cloud backup (Google)",
            checked = cloudBackup,
            onCheckedChange = { enabled ->
                scope.launch {
                    app.prefs.setBool(AppPrefs.Keys.cloudBackupEnabled, enabled)
                    if (enabled) android.app.backup.BackupManager(context).dataChanged()
                }
            },
            subtitle = "The iCloud equivalent: Android backs your data up to your Google account, " +
                "end-to-end encrypted with your device lock. Restores automatically after a reinstall."
        )
        Text(
            "Off by default. Only runs when your phone has a screen lock (the encryption key), " +
                "on charge and on Wi-Fi, per Android's backup schedule.",
            color = ChillColors.tertiaryText,
            fontSize = 12.sp
        )
    }
    NavCard("Encrypted backup", "Passphrase-encrypted export and restore.") {
        navController.navigate(Routes.BACKUP)
    }
}

// ── Wear OS ──────────────────────────────────────────────────────────────────

@Composable
private fun WearSettings() {
    ChillCard {
        Text("Wear OS companion", color = ChillColors.text, fontWeight = FontWeight.Bold)
        Text(
            "If you install ChillMate on a paired Wear OS watch, it mirrors your recovery score, " +
                "dose timers, aftercare check-ins, and emergency contacts automatically over Bluetooth. " +
                "There is nothing to configure here — open the app on your phone once to sync, and add " +
                "the ChillMate tile on your watch face.",
            color = ChillColors.secondaryText,
            fontSize = 13.sp
        )
        Text(
            "The watch syncs over Bluetooth and uses no health sensors; it only reflects what this phone holds.",
            color = ChillColors.tertiaryText,
            fontSize = 12.sp
        )
    }
}

// ── Appearance ───────────────────────────────────────────────────────────────

@Composable
private fun AppearanceSettings(app: ChillMateApplication, scope: CoroutineScope, context: android.content.Context) {
    val themeRaw by app.prefs.stringFlow(AppPrefs.Keys.themeStyle, "ADAPTIVE").collectAsState(initial = "ADAPTIVE")
    val photoPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) scope.launch {
            val old = app.prefs.getString(AppPrefs.Keys.appBackgroundPhotoPath)
            if (old.isNotBlank()) com.bijthijs.chillmate.util.ImageStore.delete(old)
            val path = com.bijthijs.chillmate.util.ImageStore.save(context, uri)
            if (path != null) {
                app.prefs.setString(AppPrefs.Keys.appBackgroundPhotoPath, path)
                app.prefs.setString(AppPrefs.Keys.themeStyle, ThemeStyle.PHOTO.name)
            }
        }
    }
    com.bijthijs.chillmate.ui.ChipFlowRow(
        options = ThemeStyle.entries.map { it.label },
        isSelected = { label -> ThemeStyle.fromRaw(themeRaw).label == label },
        onToggle = { label ->
            val style = ThemeStyle.entries.first { it.label == label }
            if (style == ThemeStyle.PHOTO) {
                photoPickerLauncher.launch(
                    androidx.activity.result.PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            } else {
                scope.launch { app.prefs.setString(AppPrefs.Keys.themeStyle, style.name) }
            }
        }
    )
    if (ThemeStyle.fromRaw(themeRaw) == ThemeStyle.PHOTO) {
        Text(
            "Your photo is dimmed behind the content, like on iOS. Tap \"Photo\" again to pick another.",
            color = ChillColors.tertiaryText,
            fontSize = 12.sp
        )
    }
}

// ── Accessibility ────────────────────────────────────────────────────────────

@Composable
private fun AccessibilitySettings(app: ChillMateApplication, scope: CoroutineScope) {
    ChillCard {
        val highContrast by app.prefs.boolFlow(AppPrefs.Keys.highContrastMode).collectAsState(initial = false)
        LabeledSwitch(
            label = "High contrast",
            checked = highContrast,
            onCheckedChange = { scope.launch { app.prefs.setBool(AppPrefs.Keys.highContrastMode, it) } },
            subtitle = "Flat near-black background, near-opaque cards, stronger borders."
        )
        val reducedMotion by app.prefs.boolFlow(AppPrefs.Keys.reducedMotion).collectAsState(initial = false)
        LabeledSwitch(
            label = "Reduce motion",
            checked = reducedMotion,
            onCheckedChange = { scope.launch { app.prefs.setBool(AppPrefs.Keys.reducedMotion, it) } },
            subtitle = "Stills the onboarding parallax, orbiting dots, and other decorative animation."
        )
        Text(
            "ChillMate also follows your Android display settings: system font size and display size apply everywhere.",
            color = ChillColors.secondaryText,
            fontSize = 13.sp
        )
    }
}

// ── Language ─────────────────────────────────────────────────────────────────

@Composable
private fun LanguageSettings(app: ChillMateApplication, scope: CoroutineScope) {
    val language by app.prefs.stringFlow(AppPrefs.Keys.appLanguage, "en").collectAsState(initial = "en")
    val languageNames = listOf(
        "English" to "en", "Nederlands" to "nl", "Español" to "es", "Deutsch" to "de", "Français" to "fr"
    )
    com.bijthijs.chillmate.ui.ChipFlowRow(
        options = languageNames.map { it.first },
        isSelected = { label -> languageNames.first { it.first == label }.second == language },
        onToggle = { label ->
            scope.launch {
                app.prefs.setString(AppPrefs.Keys.appLanguage, languageNames.first { it.first == label }.second)
            }
        },
        tint = ChillColors.mint
    )
    Text(
        "Dutch has the deepest coverage (interface, drug info, legal). Spanish, German, and " +
            "French cover the interface chrome; detailed content stays English there for now.",
        color = ChillColors.tertiaryText,
        fontSize = 12.sp
    )
}

// ── Account data (export, retention, delete) ─────────────────────────────────

@Composable
private fun AccountDataSettings(
    app: ChillMateApplication,
    scope: CoroutineScope,
    context: android.content.Context,
    navController: NavController,
    onDeleteAll: () -> Unit
) {
    ChillCard {
        Text("How ChillMate handles data on Android", color = ChillColors.text, fontWeight = FontWeight.Bold)
        Text(
            "• Everything is stored on this phone, in the app's private storage.\n" +
                "• No analytics and no tracking; ChillMate never uploads what you log.\n" +
                "• No connection to Health Connect or any health platform on this phone.\n" +
                "• Cloud backup is opt-in and end-to-end encrypted; the passphrase export is always available.",
            color = ChillColors.secondaryText,
            fontSize = 13.sp
        )
    }

    val csvExporter = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) scope.launch {
            runCatching {
                val rows = app.database.nightEntryDao().observeAll().first()
                context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { w ->
                    w.write("Date,StartDate,EndDate,HadSex,SkippedNight,Substances,PartnerCount,UsedCondom,WasPenetrated,SleptYet,SleepHours,Note\n")
                    rows.forEach { e ->
                        fun q(s: String) = "\"" + s.replace("\"", "\"\"") + "\""
                        w.write(
                            listOf(
                                formatFullDate(e.date), e.startDate.toString(), e.endDate.toString(),
                                e.hadSex.toString(), e.skippedNight.toString(),
                                q(e.substances.joinToString("; ")), e.partnerCount.toString(),
                                e.usedCondom.toString(), e.wasPenetrated.toString(),
                                e.sleptYet.toString(), e.sleepHours.toString(), q(e.note)
                            ).joinToString(",") + "\n"
                        )
                    }
                }
            }
        }
    }
    NavCard("Export as CSV", "Save your night logs to a spreadsheet file.") {
        csvExporter.launch("chillmate-logs.csv")
    }

    ChillCard {
        val retention by app.prefs.longFlow(AppPrefs.Keys.dataRetentionMonths).collectAsState(initial = 0L)
        Text("Data retention", color = ChillColors.text, fontWeight = FontWeight.Bold)
        val retentionOptions = listOf(
            0L to "Keep everything", 6L to "6 months", 12L to "1 year", 24L to "2 years", 36L to "3 years"
        )
        com.bijthijs.chillmate.ui.ChipFlowRow(
            options = retentionOptions.map { it.second },
            isSelected = { label -> retentionOptions.first { it.second == label }.first == retention },
            onToggle = { label ->
                val v = retentionOptions.first { it.second == label }.first
                scope.launch { app.prefs.setLong(AppPrefs.Keys.dataRetentionMonths, v) }
            },
            tint = ChillColors.secondaryBlue
        )
        if (retention > 0L) {
            PrimaryButton("Delete entries older than that now", tint = ChillColors.surfaceDark, onClick = {
                scope.launch {
                    val cutoff = java.time.LocalDate.now().minusMonths(retention)
                        .atStartOfDay(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()
                    val old = app.database.nightEntryDao().observeAll().first().filter { it.date < cutoff }
                    old.forEach { app.database.nightEntryDao().delete(it) }
                }
            })
        }
    }

    NavCard("Privacy Policy", "Plain-language summary.") { navController.navigate(Routes.PRIVACY_POLICY) }
    NavCard("Terms of Use", "What the app is and isn't.") { navController.navigate(Routes.TERMS) }

    PrimaryButton("Delete all data", tint = ChillColors.iconRed, onClick = onDeleteAll)
}

// ── Reduction goals ──────────────────────────────────────────────────────────

@Composable
private fun GoalsSettings(app: ChillMateApplication, scope: CoroutineScope) {
    ChillCard {
        val goal by app.prefs.longFlow(AppPrefs.Keys.reductionGoalSessions).collectAsState(initial = 0L)
        val substanceOnly by app.prefs.boolFlow(AppPrefs.Keys.reductionGoalCountSubstanceOnly).collectAsState(initial = false)
        Text("Monthly session limit", color = ChillColors.text, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
        val goalOptions = listOf(0L, 1L, 2L, 3L, 4L, 6L, 8L, 10L)
        com.bijthijs.chillmate.ui.ChipFlowRow(
            options = goalOptions.map { if (it == 0L) "No limit" else "$it" },
            isSelected = { label -> (if (label == "No limit") 0L else label.toLong()) == goal },
            onToggle = { label ->
                val v = if (label == "No limit") 0L else label.toLong()
                scope.launch { app.prefs.setLong(AppPrefs.Keys.reductionGoalSessions, v) }
            },
            tint = ChillColors.mint
        )
        if (goal > 0L) {
            LabeledSwitch(
                label = "Count substance use only",
                checked = substanceOnly,
                onCheckedChange = { scope.launch { app.prefs.setBool(AppPrefs.Keys.reductionGoalCountSubstanceOnly, it) } },
                subtitle = "Otherwise every logged night with sex or substances counts toward the goal."
            )
        }
        Text(
            "When set, a monthly-goal progress card appears on Home.",
            color = ChillColors.tertiaryText,
            fontSize = 12.sp
        )
    }
}

// ── Safety review ────────────────────────────────────────────────────────────

@Composable
private fun SafetyReviewSettings() {
    ChillCard {
        listOf(
            "Risk wording uses caution levels instead of claiming a combination is safe.",
            "Substance, STI, PrEP, and emergency content includes source links where practical.",
            "ChillMate supports safer decisions, but it is not a substitute for medical, legal, or emergency care."
        ).forEach {
            Text("• " + L10n.t(it), color = ChillColors.secondaryText, fontSize = 13.sp)
        }
        Text(
            L10n.t("This app can support safer decisions, but it cannot diagnose, treat, or replace emergency or professional medical care."),
            color = ChillColors.iconRed,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

// ── Delete-all dialog ────────────────────────────────────────────────────────

@Composable
private fun DeleteAllDialog(
    app: ChillMateApplication,
    context: android.content.Context,
    scope: CoroutineScope,
    onClose: () -> Unit
) {
    var confirmText by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = { confirmText = ""; onClose() },
        containerColor = ChillColors.surfaceDark,
        title = { Text("Delete everything?", color = ChillColors.text) },
        text = {
            Column {
                Text(
                    "This removes your profile, all logged nights, timers, tests, plans, and journal " +
                        "entries from this phone. There is no backup and no undo.",
                    color = ChillColors.secondaryText
                )
                Spacer(Modifier.height(12.dp))
                Text(L10n.t("Type DELETE to confirm."), color = ChillColors.tertiaryText, fontSize = 12.sp)
                com.bijthijs.chillmate.ui.ChillTextField(confirmText, { confirmText = it }, "DELETE")
            }
        },
        confirmButton = {
            TextButton(
                enabled = confirmText.trim() == "DELETE",
                onClick = {
                    scope.launch {
                        with(app.database) {
                            nightEntryDao().deleteAll()
                            stdTestDao().deleteAll()
                            drugTimerDao().deleteAll()
                            saferSessionPlanDao().deleteAll()
                            journalDao().deleteAll()
                            riskCheckDao().deleteAll()
                            userProfileDao().deleteAll()
                        }
                        com.bijthijs.chillmate.service.SearchIndexService.removeAll(context)
                        confirmText = ""
                        onClose()
                    }
                }
            ) {
                Text("Delete", color = if (confirmText.trim() == "DELETE") ChillColors.iconRed else ChillColors.tertiaryText)
            }
        },
        dismissButton = {
            TextButton(onClick = { confirmText = ""; onClose() }) {
                Text("Cancel", color = ChillColors.secondaryText)
            }
        }
    )
}

// ── Shared helpers ───────────────────────────────────────────────────────────

@Composable
private fun TimeRow(label: String, value: String, onChange: (String) -> Unit) {
    val context = LocalContext.current
    Row {
        Text(L10n.t(label), color = ChillColors.text, fontSize = 14.sp, modifier = Modifier.weight(1f))
        Text(
            value,
            color = ChillColors.mint,
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp,
            modifier = Modifier.clickable {
                val time = ReminderScheduler.parseTime(value, java.time.LocalTime.of(20, 30))
                android.app.TimePickerDialog(
                    context,
                    { _, hour, minute -> onChange(String.format(java.util.Locale.US, "%02d:%02d", hour, minute)) },
                    time.hour, time.minute, true
                ).show()
            }
        )
    }
}

@Composable
private fun NavCard(title: String, subtitle: String, onClick: () -> Unit) {
    ChillCard(modifier = Modifier.clickable(onClick = onClick)) {
        Row {
            Text(L10n.t(title), color = ChillColors.text, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            Text("›", color = ChillColors.tertiaryText, fontSize = 18.sp)
        }
        Text(L10n.t(subtitle), color = ChillColors.tertiaryText, fontSize = 12.sp)
    }
}
