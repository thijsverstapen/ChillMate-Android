package com.bijthijs.chillmate

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.fragment.app.FragmentActivity
import com.bijthijs.chillmate.service.Notifications
import com.bijthijs.chillmate.ui.PendingDestination
import com.bijthijs.chillmate.ui.RootScreen
import androidx.glance.appwidget.updateAll
import androidx.lifecycle.lifecycleScope
import com.bijthijs.chillmate.ui.theme.ChillMateTheme
import kotlinx.coroutines.launch

/**
 * FragmentActivity (not ComponentActivity) because androidx.biometric's
 * BiometricPrompt requires it for the app-lock screen.
 */
class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        consumeDestination(intent)

        // Screenshot-only demo seeding (port of iOS DemoSeeder). Never runs for
        // a real user — only when launched with `--ez demo_seed true`.
        if (intent?.getBooleanExtra("demo_seed", false) == true) {
            val app = application as ChillMateApplication
            app.appScope.launch {
                com.bijthijs.chillmate.data.DemoSeeder.seed(app)
            }
        }

        // Privacy shield (port of PrivacyShieldView): FLAG_SECURE blocks
        // screenshots and blanks the app in the recents switcher.
        val app = application as ChillMateApplication
        lifecycleScope.launch {
            app.prefs.boolFlow(com.bijthijs.chillmate.data.AppPrefs.Keys.privacyShieldEnabled)
                .collect { enabled ->
                    if (enabled) {
                        window.setFlags(
                            android.view.WindowManager.LayoutParams.FLAG_SECURE,
                            android.view.WindowManager.LayoutParams.FLAG_SECURE
                        )
                    } else {
                        window.clearFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE)
                    }
                }
        }

        setContent {
            ChillMateTheme {
                RootScreen(activity = this)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        consumeDestination(intent)
    }

    override fun onStop() {
        super.onStop()
        val app = application as ChillMateApplication
        app.appScope.launch {
            app.prefs.setLong(
                com.bijthijs.chillmate.data.AppPrefs.Keys.lastBackgroundedAt,
                System.currentTimeMillis()
            )
            // Refresh the score widget with the latest persisted score —
            // the only moment it ever updates (no background work).
            runCatching {
                com.bijthijs.chillmate.widget.ScoreWidget()
                    .updateAll(this@MainActivity.applicationContext)
            }
            // Also mirror pref-only changes (language, emergency contact…)
            // to the watch — Room writes are already covered by the
            // invalidation observer in ChillMateApplication.
            com.bijthijs.chillmate.service.WearSync.push(applicationContext)
        }
    }

    private fun consumeDestination(intent: Intent?) {
        // Launcher shortcut actions (port of the iOS quick actions).
        val fromShortcut = when (intent?.action) {
            "com.bijthijs.chillmate.OPEN_LOG" -> "log"
            "com.bijthijs.chillmate.OPEN_TIMERS" -> "timers"
            "com.bijthijs.chillmate.OPEN_PANIC" -> "panic"
            "com.bijthijs.chillmate.OPEN_ROUTE" -> "route"
            "com.bijthijs.chillmate.OPEN_JOURNAL" -> "journal"
            "com.bijthijs.chillmate.OPEN_RISK" -> "risk"
            else -> null
        }
        val destination = fromShortcut
            ?: intent?.getStringExtra(Notifications.EXTRA_DESTINATION)
            ?: return
        PendingDestination.value.value = destination
        intent?.removeExtra(Notifications.EXTRA_DESTINATION)
    }
}
