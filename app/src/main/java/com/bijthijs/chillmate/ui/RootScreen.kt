package com.bijthijs.chillmate.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.NearMe
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.fragment.app.FragmentActivity
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.bijthijs.chillmate.ChillMateApplication
import com.bijthijs.chillmate.domain.Substance
import com.bijthijs.chillmate.ui.screens.*
import com.bijthijs.chillmate.ui.theme.ChillColors
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

object Routes {
    const val HOME = "home"
    const val HISTORY = "history"
    const val CARE_GROUP = "careGroup"
    const val CALENDAR = "calendar"
    const val ROUTE = "route"
    const val JOURNAL = "journal"
    const val MORE = "more"
    const val LOG_NIGHT = "logNight"
    const val DRUG_TIMERS = "drugTimers"
    const val DRUG_INFO = "drugInfo"
    const val DRUG_INFO_DETAIL = "drugInfoDetail"
    const val COMBO_CHECKER = "comboChecker"
    const val STD_TESTS = "stdTests"
    const val AFTERCARE = "aftercare"
    const val EMERGENCY = "emergency"
    const val PANIC = "panic"
    const val SAFER_PLAN = "saferPlan"
    const val SETTINGS = "settings"
    const val PROFILE_EDIT = "profileEdit"
    const val SAFETY_AUTOPILOT = "safetyAutopilot"
    const val CONSENT = "consentBoundaries"
    const val RECOVERY = "recoveryMode"
    const val CRAVING_DELAY = "cravingDelay"
    const val INSIGHTS = "privateInsights"
    const val WEEKLY_REFLECTION = "weeklyReflection"
    const val HELPER_BRIDGE = "helperBridge"
    const val DRUG_CHECKING = "drugChecking"
    const val EMERGENCY_CARD = "emergencyCard"
    const val SUPPORT_DIRECTORY = "supportDirectory"
    const val PRIVACY = "privacyReceipt"
    const val SECURITY_CHECK = "securityCheck"
    const val PRIVACY_TIMELINE = "privacyTimeline"
    const val RECENTLY_DELETED = "recentlyDeleted"
    const val PRIVACY_POLICY = "privacyPolicy"
    const val TERMS = "terms"
    const val FEEDBACK = "feedback"
    const val TIP_JAR = "tipJar"
    const val BACKUP = "backup"
    const val TIMELINE = "fullTimeline"
    const val PROFILE_OVERVIEW = "profileOverview"
}

private data class TabItem(val route: String, val label: String, val icon: ImageVector)

// iOS 4.1.0: navigation slims to three tabs — Calendar and Journal merge into
// a segmented History tab, and Safe route folds into "While you're out".
private val tabs = listOf(
    TabItem(Routes.HOME, "Home", Icons.Filled.Home),
    TabItem(Routes.HISTORY, "History", Icons.Filled.CalendarMonth),
    TabItem(Routes.MORE, "More", Icons.Filled.MoreHoriz)
)

/** Destination requested by a tapped notification, consumed by the tab scaffold. */
object PendingDestination {
    val value = androidx.compose.runtime.mutableStateOf<String?>(null)
}

/** Manual "Screen paused" cover, port of the iOS PrivacyShieldView. */
object ScreenPause {
    val active = androidx.compose.runtime.mutableStateOf(false)
}

/** Which History segment shows ("calendar" or "journal"); set by deep links. */
object HistorySegment {
    val value = androidx.compose.runtime.mutableStateOf("calendar")
}

@Composable
fun RootScreen(activity: FragmentActivity) {
    val app = LocalContext.current.applicationContext as ChillMateApplication
    val appLockEnabled by app.prefs.appLockEnabled.collectAsState(initial = null)

    // Keep the language + theme singletons in sync with prefs.
    val language by app.prefs.stringFlow(com.bijthijs.chillmate.data.AppPrefs.Keys.appLanguage, "en")
        .collectAsState(initial = "en")
    val themeRaw by app.prefs.stringFlow(com.bijthijs.chillmate.data.AppPrefs.Keys.themeStyle, "ADAPTIVE")
        .collectAsState(initial = "ADAPTIVE")
    val score by app.prefs.longFlow(com.bijthijs.chillmate.data.AppPrefs.Keys.lastDailyRecoveryScore, 42L)
        .collectAsState(initial = 42L)
    val photoPath by app.prefs.stringFlow(com.bijthijs.chillmate.data.AppPrefs.Keys.appBackgroundPhotoPath)
        .collectAsState(initial = "")
    val highContrast by app.prefs.boolFlow(com.bijthijs.chillmate.data.AppPrefs.Keys.highContrastMode)
        .collectAsState(initial = false)
    val reducedMotion by app.prefs.boolFlow(com.bijthijs.chillmate.data.AppPrefs.Keys.reducedMotion)
        .collectAsState(initial = false)
    val country by app.prefs.stringFlow(com.bijthijs.chillmate.data.AppPrefs.Keys.country, "Netherlands")
        .collectAsState(initial = "Netherlands")
    L10n.language.value = language
    com.bijthijs.chillmate.domain.Substance.referenceCountry = country
    com.bijthijs.chillmate.ui.theme.ThemeStyle.current.value =
        com.bijthijs.chillmate.ui.theme.ThemeStyle.fromRaw(themeRaw)
    com.bijthijs.chillmate.ui.theme.ThemeStyle.currentScore.intValue = score.toInt()
    com.bijthijs.chillmate.ui.theme.ThemeStyle.photoPath.value = photoPath.ifBlank { null }
    com.bijthijs.chillmate.ui.theme.ThemeStyle.highContrast.value = highContrast
    com.bijthijs.chillmate.ui.theme.ThemeStyle.reducedMotion.value = reducedMotion

    // Launch splash: a short logo bloom on cold start, echoing FirstLaunchSplashView.
    var splashDone by remember { mutableStateOf(false) }
    if (!splashDone) {
        LaunchSplash(onFinished = { splashDone = true })
        return
    }

    var profileLoaded by remember { mutableStateOf(false) }
    var profile by remember { mutableStateOf<com.bijthijs.chillmate.data.UserProfile?>(null) }
    LaunchedEffect(Unit) {
        app.database.userProfileDao().observeProfile().collect {
            profile = it
            profileLoaded = true
        }
    }

    var unlocked by remember { mutableStateOf(false) }
    var lockMessage by remember { mutableStateOf<String?>(null) }

    // Auto-lock (iOS AutoLockTimeoutCard): re-lock when returning from the
    // background once the chosen delay has elapsed. Without this the unlocked
    // state would persist for the whole process lifetime.
    androidx.compose.runtime.DisposableEffect(activity) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_START && unlocked && appLockEnabled == true) {
                app.appScope.launch {
                    val backgroundedAt = app.prefs
                        .longFlow(com.bijthijs.chillmate.data.AppPrefs.Keys.lastBackgroundedAt).first()
                    val minutes = app.prefs
                        .longFlow(com.bijthijs.chillmate.data.AppPrefs.Keys.autoLockMinutes).first()
                    if (backgroundedAt > 0L &&
                        (minutes == 0L || System.currentTimeMillis() - backgroundedAt >= minutes * 60_000)
                    ) {
                        unlocked = false
                    }
                }
            }
        }
        activity.lifecycle.addObserver(observer)
        onDispose { activity.lifecycle.removeObserver(observer) }
    }

    // Wait until both the lock preference and profile have loaded.
    val lockPref = appLockEnabled ?: return
    if (!profileLoaded) return

    if (lockPref && !unlocked) {
        LaunchedEffect(Unit) {
            if (AppAuthenticator.canAuthenticate(activity)) {
                AppAuthenticator.authenticate(
                    activity,
                    onSuccess = { unlocked = true },
                    onFailure = { lockMessage = it }
                )
            } else {
                // No credential set up on the device: fail open rather than locking the user out.
                unlocked = true
            }
        }
        LockScreen(
            onUnlockRequested = {
                AppAuthenticator.authenticate(
                    activity,
                    onSuccess = { unlocked = true },
                    onFailure = { lockMessage = it }
                )
            },
            statusMessage = lockMessage
        )
        return
    }

    if (profile == null) {
        ProfileSetupScreen(existingProfile = null, onDone = {})
        return
    }

    androidx.compose.foundation.layout.Box {
        MainTabScaffold()
        if (ScreenPause.active.value) {
            PauseCover(onDismiss = { ScreenPause.active.value = false })
        }
    }
}

/** Full-black cover: tap reveals a Resume button (iOS PrivacyShieldView behavior). */
@Composable
private fun PauseCover(onDismiss: () -> Unit) {
    var showResume by remember { mutableStateOf(false) }
    androidx.compose.foundation.layout.Box(
        modifier = Modifier
            .fillMaxSize()
            .background(androidx.compose.ui.graphics.Color.Black)
            .clickable { showResume = true },
        contentAlignment = androidx.compose.ui.Alignment.Center
    ) {
        androidx.compose.foundation.layout.Column(
            horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally
        ) {
            androidx.compose.foundation.Image(
                painter = androidx.compose.ui.res.painterResource(
                    com.bijthijs.chillmate.R.drawable.chillmate_glyph
                ),
                contentDescription = null,
                modifier = Modifier
                    .size(52.dp)
                    .alpha(0.38f)
            )
            Text(
                L10n.t("Screen paused"),
                color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.46f),
                fontSize = 18.sp
            )
            if (showResume) {
                Text(
                    L10n.t("Resume"),
                    color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.55f),
                    fontSize = 16.sp,
                    modifier = Modifier
                        .padding(top = 24.dp)
                        .clickable(onClick = onDismiss)
                )
            }
        }
    }
}

@Composable
private fun MainTabScaffold() {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    val app = LocalContext.current.applicationContext as ChillMateApplication

    // Navigate when a notification or launcher shortcut asked for a destination.
    val pending by PendingDestination.value
    LaunchedEffect(pending) {
        when (pending) {
            "log" -> navController.navigate(Routes.LOG_NIGHT)
            "timers" -> navController.navigate(Routes.DRUG_TIMERS)
            "panic" -> navController.navigate(Routes.PANIC)
            "route" -> navController.navigate(Routes.ROUTE)
            "journal" -> {
                HistorySegment.value.value = "journal"
                navController.navigate(Routes.HISTORY)
            }
            "emergency" -> navController.navigate(Routes.EMERGENCY)
            "risk" -> navController.navigate(Routes.COMBO_CHECKER)
            "saferPlan" -> navController.navigate(Routes.SAFER_PLAN)
            "aftercare" -> navController.navigate(Routes.AFTERCARE)
            "home" -> navController.navigate(Routes.HOME)
        }
        PendingDestination.value.value = null
    }

    // Restore the last tab, unless the app was in the background for >5 minutes
    // (port of the iOS backgroundResetThreshold behavior).
    LaunchedEffect(Unit) {
        if (PendingDestination.value.value != null) return@LaunchedEffect
        val lastTab = app.prefs.getString(
            com.bijthijs.chillmate.data.AppPrefs.Keys.lastSelectedTab, Routes.HOME
        )
        val backgroundedAt = app.prefs
            .longFlow(com.bijthijs.chillmate.data.AppPrefs.Keys.lastBackgroundedAt)
            .first()
        val fresh = System.currentTimeMillis() - backgroundedAt < 5 * 60 * 1000
        if (fresh && lastTab != Routes.HOME && tabs.any { it.route == lastTab }) {
            navController.navigate(lastTab) { launchSingleTop = true }
        }
    }

    // Remember which tab is active.
    LaunchedEffect(currentRoute) {
        if (tabs.any { it.route == currentRoute }) {
            app.prefs.setString(
                com.bijthijs.chillmate.data.AppPrefs.Keys.lastSelectedTab,
                currentRoute ?: Routes.HOME
            )
        }
    }

    val showBottomBar = tabs.any { it.route == currentRoute }

    Scaffold(
        containerColor = ChillColors.darkBackground,
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(containerColor = androidx.compose.ui.graphics.Color(0xF010131C)) {
                    tabs.forEach { tab ->
                        NavigationBarItem(
                            selected = currentRoute == tab.route,
                            onClick = {
                                navController.navigate(tab.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(tab.icon, contentDescription = L10n.t(tab.label)) },
                            label = { Text(L10n.t(tab.label)) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = ChillColors.primary,
                                selectedTextColor = ChillColors.primary,
                                indicatorColor = ChillColors.primary.copy(alpha = 0.18f),
                                unselectedIconColor = ChillColors.tertiaryText,
                                unselectedTextColor = ChillColors.tertiaryText
                            )
                        )
                    }
                }
            }
        }
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = Routes.HOME,
            modifier = Modifier.padding(padding),
            enterTransition = {
                androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(260)) +
                    androidx.compose.animation.slideInVertically(
                        androidx.compose.animation.core.tween(260)
                    ) { it / 24 }
            },
            exitTransition = {
                androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(180))
            },
            popEnterTransition = {
                androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(220))
            },
            popExitTransition = {
                androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(180)) +
                    androidx.compose.animation.slideOutVertically(
                        androidx.compose.animation.core.tween(220)
                    ) { it / 24 }
            }
        ) {
            composable(Routes.HOME) { DashboardScreen(navController) }
            composable(Routes.HISTORY) { HistoryScreen(navController) }
            composable("${Routes.CARE_GROUP}/{groupId}") { entry ->
                CareGroupScreen(navController, entry.arguments?.getString("groupId"))
            }
            // Kept as pushable destinations for deep links and group members.
            composable(Routes.CALENDAR) { CalendarScreen(navController) }
            composable(Routes.ROUTE) { SafeRouteScreen() }
            composable(Routes.JOURNAL) { JournalScreen() }
            composable(Routes.MORE) { MoreScreen(navController) }
            composable(
                "${Routes.LOG_NIGHT}?entryId={entryId}",
                arguments = listOf(
                    androidx.navigation.navArgument("entryId") {
                        type = androidx.navigation.NavType.StringType
                        nullable = true
                        defaultValue = null
                    }
                )
            ) { entry ->
                LogNightScreen(navController, entry.arguments?.getString("entryId"))
            }
            composable(Routes.DRUG_TIMERS) { DrugTimersScreen(navController) }
            composable(Routes.DRUG_INFO) { DrugInfoScreen(navController) }
            composable("${Routes.DRUG_INFO_DETAIL}/{substance}") { entry ->
                val raw = entry.arguments?.getString("substance") ?: ""
                val substance = Substance.fromRaw(raw) ?: Substance.OTHER
                DrugInfoDetailScreen(navController, substance)
            }
            composable(Routes.COMBO_CHECKER) { CombinationRiskScreen(navController) }
            composable(Routes.STD_TESTS) { StdTestsScreen(navController) }
            composable(Routes.AFTERCARE) { AftercareScreen(navController) }
            composable(Routes.EMERGENCY) { EmergencyScreen(navController) }
            composable(Routes.PANIC) { PanicSupportScreen(navController) }
            composable(Routes.SAFER_PLAN) { SaferSessionPlanScreen(navController) }
            composable(Routes.SETTINGS) { SettingsScreen(navController) }
            composable(Routes.PROFILE_EDIT) { entryEditProfile(navController) }
            composable(Routes.SAFETY_AUTOPILOT) { SafetyAutopilotScreen(navController) }
            composable(Routes.CONSENT) { ConsentBoundariesScreen(navController) }
            composable(Routes.RECOVERY) { RecoveryModeScreen(navController) }
            composable(Routes.CRAVING_DELAY) { CravingDelayScreen(navController) }
            composable(Routes.INSIGHTS) { PrivateInsightsScreen(navController) }
            composable(Routes.WEEKLY_REFLECTION) { WeeklyReflectionScreen(navController) }
            composable(Routes.HELPER_BRIDGE) { HelperBridgeScreen(navController) }
            composable(Routes.DRUG_CHECKING) { DrugCheckingScreen(navController) }
            composable(Routes.EMERGENCY_CARD) { EmergencyCardScreen(navController) }
            composable(Routes.SUPPORT_DIRECTORY) { SupportDirectoryScreen(navController) }
            composable(Routes.PRIVACY) { PrivacyReceiptScreen(navController) }
            composable(Routes.SECURITY_CHECK) { SecurityHealthCheckScreen(navController) }
            composable(Routes.PRIVACY_TIMELINE) { PrivacyTimelineScreen(navController) }
            composable(Routes.RECENTLY_DELETED) { RecentlyDeletedScreen(navController) }
            composable(Routes.PRIVACY_POLICY) { PrivacyPolicyScreen(navController) }
            composable(Routes.TERMS) { TermsScreen(navController) }
            composable(Routes.FEEDBACK) { FeedbackScreen(navController) }
            composable(Routes.TIP_JAR) { TipJarScreen(navController) }
            composable(Routes.BACKUP) { BackupScreen(navController) }
            composable(Routes.TIMELINE) { UnifiedTimelineScreen(navController) }
            composable(Routes.PROFILE_OVERVIEW) { ProfileOverviewScreen(navController) }
        }
    }
}

@Composable
private fun entryEditProfile(navController: androidx.navigation.NavController) {
    val app = LocalContext.current.applicationContext as ChillMateApplication
    val profile by app.database.userProfileDao().observeProfile().collectAsState(initial = null)
    ProfileSetupScreen(
        existingProfile = profile,
        onDone = { navController.popBackStack() }
    )
}
