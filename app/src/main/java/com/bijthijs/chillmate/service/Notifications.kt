package com.bijthijs.chillmate.service

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.bijthijs.chillmate.MainActivity
import com.bijthijs.chillmate.R
import java.util.concurrent.TimeUnit

/**
 * Notification plumbing, ported from NotificationService.swift.
 *
 * Only gentle reminders are ever posted (check-ins, affirmations, STI results due,
 * aftercare follow-ups) — never live timers or ongoing notifications. Discreet mode
 * replaces all wording with a neutral "Private check-in" text.
 */
object Notifications {
    const val CHANNEL_CHECKINS = "checkins"
    const val CHANNEL_AFFIRMATIONS = "affirmations"

    const val EXTRA_DESTINATION = "destination"
    const val DESTINATION_LOG = "log"
    const val DESTINATION_HOME = "home"

    const val ACTION_SNOOZE = "com.bijthijs.chillmate.SNOOZE"
    const val ACTION_IM_SAFE = "com.bijthijs.chillmate.IM_SAFE"

    const val ID_CHECK_IN = 100
    const val ID_INACTIVITY = 101
    const val ID_AFFIRMATION = 102
    const val ID_AFTERCARE = 103
    const val ID_STD_RESULT = 104
    const val ID_FOLLOW_UP = 105
    const val ID_WEEKLY = 106
    const val ID_RISK = 107
    const val ID_SESSION_CHECK_IN = 108
    const val ID_REDOSE_NUDGE = 109
    const val ID_SESSION_END = 110
    const val ID_WATCH_SOS = 111

    fun ensureChannels(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_CHECKINS, "Check-ins & reminders",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply { description = "Gentle check-in and follow-up reminders" }
        )
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_AFFIRMATIONS, "Daily affirmations",
                NotificationManager.IMPORTANCE_LOW
            ).apply { description = "A short supportive note, once a day" }
        )
    }

    fun canPost(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED

    fun show(
        context: Context,
        id: Int,
        title: String,
        body: String,
        discreet: Boolean,
        channel: String = CHANNEL_CHECKINS,
        destination: String = DESTINATION_HOME,
        withCheckInActions: Boolean = false,
        withSafetyActions: Boolean = false,
        lang: String = "en"
    ) {
        if (!canPost(context)) return
        ensureChannels(context)

        val shownTitle = if (discreet) "ChillMate" else title
        val shownBody = if (discreet) "Private check-in. Open ChillMate for details." else body

        val contentIntent = PendingIntent.getActivity(
            context, id,
            Intent(context, MainActivity::class.java).putExtra(EXTRA_DESTINATION, destination),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, channel)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(shownTitle)
            .setContentText(shownBody)
            .setStyle(NotificationCompat.BigTextStyle().bigText(shownBody))
            .setContentIntent(contentIntent)
            .setAutoCancel(true)
            .setVisibility(NotificationCompat.VISIBILITY_SECRET)

        if (withCheckInActions) {
            val logIntent = PendingIntent.getActivity(
                context, id + 1000,
                Intent(context, MainActivity::class.java).putExtra(EXTRA_DESTINATION, DESTINATION_LOG),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val snoozeIntent = PendingIntent.getBroadcast(
                context, id + 2000,
                Intent(context, NotificationActionReceiver::class.java)
                    .setAction(ACTION_SNOOZE)
                    .putExtra("notificationId", id)
                    .putExtra("title", title)
                    .putExtra("body", body),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            builder.addAction(0, com.bijthijs.chillmate.ui.L10n.translate("Log now", lang), logIntent)
            builder.addAction(0, com.bijthijs.chillmate.ui.L10n.translate("Remind me in 1 h", lang), snoozeIntent)
        }

        if (withSafetyActions) {
            // Port of the iOS SAFETY_CHECKIN category: one tap to help, one to dismiss.
            val helpIntent = PendingIntent.getActivity(
                context, id + 3000,
                Intent(context, MainActivity::class.java).putExtra(EXTRA_DESTINATION, "emergency"),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val safeIntent = PendingIntent.getBroadcast(
                context, id + 4000,
                Intent(context, NotificationActionReceiver::class.java)
                    .setAction(ACTION_IM_SAFE)
                    .putExtra("notificationId", id),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            builder.addAction(0, com.bijthijs.chillmate.ui.L10n.translate("Get help", lang), helpIntent)
            builder.addAction(0, com.bijthijs.chillmate.ui.L10n.translate("I'm safe", lang), safeIntent)
        }

        NotificationManagerCompat.from(context).notify(id, builder.build())
    }
}

/** Handles the snooze and "I'm safe" notification actions. */
class NotificationActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Notifications.ACTION_IM_SAFE) {
            NotificationManagerCompat.from(context).cancel(intent.getIntExtra("notificationId", 0))
            return
        }
        if (intent.action != Notifications.ACTION_SNOOZE) return
        NotificationManagerCompat.from(context).cancel(intent.getIntExtra("notificationId", 0))
        // iOS snoozeCurrentCheckIn re-notifies after 60 minutes.
        val work = OneTimeWorkRequestBuilder<SnoozeWorker>()
            .setInitialDelay(60, TimeUnit.MINUTES)
            .setInputData(
                workDataOf(
                    "title" to (intent.getStringExtra("title") ?: "Private check-in"),
                    "body" to (intent.getStringExtra("body") ?: "Add sleep, reflection notes, or a skipped night when you are ready.")
                )
            )
            .build()
        WorkManager.getInstance(context).enqueue(work)
    }
}
