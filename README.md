# ChillMate for Android

A clean-room Android port of the ChillMate iOS app: a private harm-reduction and
sexual-health companion for adults. Built with Kotlin, Jetpack Compose, and Room.

## What's included

| Area | Screens |
|---|---|
| Home | Dashboard with greeting, daily affirmation, recovery streak + weekly glance, quick actions, active timers, live combination warnings, recent entries, PEP-window hints |
| Logging | "Log a night" flow — start/end time pickers, substances, injection flags, triggers, sex details with per-partner records (contact picker), memory check, sleep, optional GPS location, notes; plus "I didn't use" mode with change reasons |
| Calendar | Month grid with tracked/skipped markers and per-day detail |
| Journal | Guided reflection prompts + photos (system photo picker, stored privately) |
| Route | Safe Route Home — one tap opens walking/transit directions to your saved home address |
| Care tools | Drug timers, panic support, emergency info, personal emergency card, safer session plan (incl. partner/group mode), combination risk checker, drug info, aftercare check-in, STI tests (custom dates, partner-notification composer), craving delay, safety autopilot, consent & boundaries, recovery mode, private insights, weekly reflection, helper summary (shareable), drug-checking education, multi-country support directory (NL/BE/DE/UK/FR/ES) |
| Privacy | Privacy dashboard/receipt, security health check, privacy timeline, recently deleted, privacy policy, terms |
| Notifications | Optional gentle reminders via WorkManager: evening check-in (log-now/snooze actions), inactivity nudges (3/7/14 days), daily affirmations, next-morning aftercare follow-up, 48-hour check-in, STI results-due — with a discreet-wording mode |
| AI | Daily affirmations can be regenerated fully on-device with **Gemini Nano (AICore)** on supported phones; a curated 60-message pool (ported from iOS) is the always-available fallback |
| Backup | Passphrase-encrypted export/import (AES-256-GCM, PBKDF2) through the system file picker |
| Tip jar | Optional consumable tips via Play Billing (`tip_coffee`, `tip_pizza`, `tip_generous` — create these in Play Console) |
| Settings | Profile (incl. photo), biometric app lock, notification controls, 5 appearance themes, EN/NL language for UI chrome, country picker, encrypted backup, feedback via email, legal pages, delete-all-data |

Data model, substance data, interaction warnings, medication risk matching,
insight calculators, and the support directories are 1:1 ports from the iOS
source, using the same string raw values as storage keys.

## Deliberately NOT included (Google Play constraints)

- **No Health Connect / health platform integration.** The iOS HealthKitService
  (heart rate, HRV, sleep, workouts, sexual activity) has no Android counterpart here.
- **No live background timers.** iOS Live Activities are not ported. Drug timers are
  plain stored timestamps that tick only while the app is open — no foreground
  service, no persistent/ongoing notification, no exact alarms, no boot receiver.
  Reminders are ordinary, dismissible WorkManager notifications.

Permissions declared by the app: `USE_BIOMETRIC`, `POST_NOTIFICATIONS` (opt-in
reminders), and location (only when the user taps "use my current location"
while logging). The merged manifest also carries `INTERNET`, `ACCESS_NETWORK_STATE`,
`FOREGROUND_SERVICE`, `RECEIVE_BOOT_COMPLETED` and `WAKE_LOCK` transitively from
Play Billing, Play services (Wear) and WorkManager — ChillMate's own code makes no
network calls and starts no services or boot receivers. No analytics.
`allowBackup=true` with a custom `ChillBackupAgent` (opt-in, see below).

Platform equivalents of the remaining iOS integrations:

- **iCloud → Android Auto Backup** (opt-in via a custom BackupAgent, like the iOS
  toggle): data backs up to the user's Google account, end-to-end encrypted with
  the device lock (`disableIfNoEncryptionCapabilities`), restores after reinstall.
- **Siri/App Intents → Google Assistant App Actions**: the four launcher
  shortcuts carry `OPEN_APP_FEATURE` capability bindings ("Hey Google, open
  panic in ChillMate"). Full voice rollout additionally requires shortcuts
  review in Play Console.
- **Spotlight → launcher search**: journal entries are indexed as dynamic
  shortcuts ("Journal: <date>" — deliberately date-only, never content, since
  Android shortcut labels are visible on long-press).
- **Score-only home-screen widget** (Glance), refreshed only when the app runs.

- **Apple Watch app → Wear OS companion** (`:wear` module, same package):
  recovery-score ring + tile, live-while-visible drug-timer countdowns with
  redose answers, start-a-timer-from-the-wrist, aftercare water/food + mood
  check-ins that write back to the phone, PEP-window countdown, and an
  emergency screen (local number + trusted contact dialing). Syncs over the
  Play services Data Layer (Bluetooth) — no internet, no Health Services, no
  background work; the watch is a mirror of phone state plus small action
  messages.

Still iOS-only: Live Activities.

Languages: English, Dutch, Spanish, German, and French all cover the interface,
enums, notifications, drug information, interaction warnings, emergency/panic
guidance, and legal pages.

## Visual design

The UI is a port of the iOS "liquid glass" system: diagonal gradient backdrops
(Adaptive/Dusk/Sunrise/Liquid purple/Mint glass, matching `LiquidGlass.swift`),
one uniform frosted-glass card surface with gradient borders, tinted icon-badge
page headers, capsule buttons with the brand gradient and glow shadow, and the
real ChillMate icon artwork (launcher icon, Android 12 system splash, in-app
splash painting, lock screen glyph). Screens fade/slide between destinations.

Recent additions toward parity: full unified timeline, recently-deleted
recording on every delete, editing for nights/STI results/plans, notification
tones + configurable times + weekly digest with score + risk warning, backup v2
with preferences + daily Keystore recovery snapshot + onboarding restore,
reverse geocoding + per-partner flags, aftercare night picker, bar charts in
insights, custom emergency number + location SMS, medication timing fields +
autocomplete, four-step onboarding, launcher shortcuts, and tab restore.

Final parity pass: the **real iOS DailyRecoveryScore algorithm** (1:1 port,
HRV factor neutral since there's no health platform) drives a dashboard score
ring and the score-adaptive backdrop; **privacy shield** (FLAG_SECURE — blocks
screenshots, blanks the recents switcher); **photo background style** with iOS
dimming; **high-contrast mode**; **profile overview page** with score factors
and stats; **real backdrop blur** via Haze (RenderEffect on Android 12+, scrim
fallback below); haptic feedback; ping-ring onboarding finale; timer duration
adjustment; group aftercare reminders; and iOS-verified notification constants
(inactivity 7/14/21 days, 60-min snooze, 10:00 check-in default, Direct-tone
wording). Localization: Dutch covers interface, enums, notifications, drug
info, emergency/panic guidance, and legal pages; Spanish, German, and French
cover the interface chrome.

## Testing

`./gradlew testDebugUnitTest` — 45 unit tests, ported from the iOS suites
(SubstanceTests, ModelLogicTests, SubstanceInteractionsTests) plus Android-side
coverage for the DailyRecoveryScore port, medication risk matching, insight
calculators, the combination-risk assessment (serotonin/dehydration/stimulant
dimensions), and the backup crypto round-trip (wrong-passphrase and corrupt-file
rejection included).

Tracking iOS through **4.2.0 (build 420)**: country-aware references (US/IE/AU +
worldwide), session/weekend/routine safety notifications, STI result photos,
richer insights + on-device weekly reflection, the four-moment Home with a
crisis bar and three-tab History, the combination-risk dimension pills, and the
4.2.0 onboarding overhaul (interactive "Your tools" slide, segment-tick progress
bar, Skip, Reduce Motion setting, haptics). Screenshot demo data seeds with
`adb shell am start -n com.bijthijs.chillmate/.MainActivity --ez demo_seed true`.

## Building

Open the project in Android Studio, or:

```
./gradlew assembleDebug            # phone APK
./gradlew :wear:assembleDebug      # Wear OS companion APK
```

- compileSdk/targetSdk 35, minSdk 26 (AICore/Gemini requires Android 12+ at
  runtime and silently falls back below that)
- AGP 9.2.1, Kotlin 2.2.10, Gradle 9.6, Compose BOM 2024.12.01, Room 2.7.1,
  WorkManager 2.10, Play Billing 7.1, AI Edge AICore (experimental)

## Architecture notes

- Single activity (`MainActivity`, a `FragmentActivity` for BiometricPrompt),
  Compose Navigation with five bottom tabs mirroring the iOS tab bar
  (Home, Calendar, Route, Journal, More).
- Room database `chillmate.db` with entities mirroring the SwiftData models:
  `UserProfile`, `NightEntry`, `StdTestRecord`, `DrugDoseTimerRecord`,
  `SaferSessionPlan`, `JournalEntry`, `RiskCheckRecord`. List-typed fields are
  stored as JSON strings, exactly like the iOS models store JSON `Data`.
- App lock uses `androidx.biometric` with device-credential fallback; if no
  credential is configured the app fails open rather than locking the user out.
- The "chill" dark palette is a direct port of `LiquidGlass.swift`.
- Wear companion: the phone serializes a JSON snapshot (score, timers, PEP
  deadline, emergency info, substance catalog with body-adjusted durations)
  into one Data Layer item on every relevant Room write (invalidation-tracker
  observer, debounced) and on backgrounding; `PhoneWearListenerService`
  applies watch actions to Room and re-pushes. The watch caches the snapshot
  in SharedPreferences so the tile renders synchronously and offline.
