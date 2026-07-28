# Keep kotlinx.serialization generated serializers
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** { *** Companion; }
-keepclasseswithmembers class com.bijthijs.chillmate.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# WorkManager instantiates every Worker reflectively by class name via its default
# WorkerFactory. work-runtime ships consumer keep rules, but this build has never run
# on hardware — a stripped Worker fails silently (a reminder that just never fires), so
# we keep them explicitly. Covers DailyReminderWorker, CheckInReminderWorker,
# WeeklyDigestWorker, AftercareReminderWorker, FollowUp48hWorker, StdResultReminderWorker,
# WeekendSafetyWorker, StiRoutineReminderWorker, ScheduledMessageWorker, SessionCheckInWorker,
# SessionEndWorker, RedoseNudgeWorker, GroupCheckInWorker, GroupAftercareWorker,
# SnoozeWorker, RecoverySnapshotWorker.
-keep class * extends androidx.work.ListenableWorker {
    <init>(android.content.Context, androidx.work.WorkerParameters);
}

# The custom BackupAgent, the Glance widget receiver, the notification-action receiver,
# and the Wear Data Layer / tile services are all declared in AndroidManifest.xml, so AGP
# already generates keep rules for them. Room, Play Billing, and AICore ship their own
# consumer rules. No further keeps are required for those.
