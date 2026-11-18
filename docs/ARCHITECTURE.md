# Self-Care Hero Native — Architecture & Technical Decisions

**Updated:** 2026-11-16 (Chunk 4 Release v3.0.0)  
**Target Module:** `native/` (standalone Gradle root project)  
**Package:** `com.selfcarehero.nativeapp`  
**Chunk 1 Application ID:** `com.aistudio.selfcarehero.kzpvqw.native` (suffixed `.native` to coexist without signature conflicts during install bisect; final release plan reviewed in Chunk 4).

---

## 1. Repository Audit: Three Existing Build Paths (Pre-Rewrite)

Before creating `native/`, the repository held three separate Android build setups mixed together:

1. **`app/` (Native Kotlin Shell + Jetpack Compose `WebViewAssetLoader` Host)**
   - Package `com.example.selfcarehero`, `applicationId = "com.aistudio.selfcarehero.kzpvqw"`, `versionCode = 25`, `versionName = "2.5.0"`, `minSdk = 24`, `targetSdk = 35`.
   - Embeds `app/src/main/assets/web/` (~5.2 MB React bundle) and bridges to `ReminderScheduler.kt`, `HardAlarmActivity.kt`, `BootReceiver.kt`, Room scaffolding, and `SelfCareWidgetProvider.kt`.
   - **Untouched during Chunks 1–3.**
2. **`android/` (Capacitor 8.6 Java Hybrid Shell)**
   - Package `com.bloomquest.app`, Java `MainActivity.java`, `AlarmSchedulerPlugin.java`, `AlarmReceiver.java`, `AlarmActivity.java`, copies `dist/` to `android/app/src/main/assets/public/`.
   - **Untouched during Chunks 1–3.**
3. **`scripts/build_real_apk.sh` + `tmp/build_real_apk.sh` + `build_apk_tmp/` (Hand-Assembled APK Script)**
   - Uses `aapt`, `javac` (against Debian `android-23/android.jar`), `dx`, `zip`, `zipalign`, and generates a throwaway `release.keystore` every run; package `com.bloomquest.sanctuary`, `versionCode = 20500`, `targetSdk = 34`.
   - **Suspect cause of installer failures & key mismatches; kept untouched until Chunk 4 cleanup.**

Additionally, root `.gitignore` previously ignored `.github/` globally, which blocked `.github/workflows/*.yml` from syncing via Git/AI Studio. Un-ignoring `.github/workflows/native.yml` keeps CI backup visibility while preserving all APK/secret exclusions.

---

## 2. Install-Hang Audit & Bisect Strategy (Chunk 1d–1e)

Why v2.5.0 (`com.aistudio.selfcarehero.kzpvqw` / `com.bloomquest.sanctuary`) may hang at "Installing...":
1. **Risky permission flags triggering Play Protect deep scan stalls on sideloaded APKs** (`SYSTEM_ALERT_WINDOW`, `USE_FULL_SCREEN_INTENT`, `SCHEDULE_EXACT_ALARM` + `USE_EXACT_ALARM`, `WAKE_LOCK`, `RECEIVE_BOOT_COMPLETED` in `app/src/main/AndroidManifest.xml`).
2. **Signature / ApplicationId conflicts** with earlier test APKs or differing generated keys (e.g., ephemeral keystore in `scripts/build_real_apk.sh` or missing `debug.keystore` across CI runs).
3. **Hand-assembled packaging quirks** if the installed file came from `build_apk_tmp/` (API-23 platform jar, zip update ordering).

**Bisect Build #1 (Current Chunk 1 Skeleton in `native/`):**
- Clean Jetpack Compose Material 3 app with **zero risky permissions** (no `SYSTEM_ALERT_WINDOW`, no exact alarm permissions, no `INTERNET`, no receivers, no Firebase).
- Separate `applicationId = "com.aistudio.selfcarehero.kzpvqw.native"`.
- Signed deterministically with `native/debug-only.keystore` (via Gradle `signingConfigs`) so every future CI build updates cleanly over prior Chunk 1–3 builds.
- Once the user confirms Build #1 installs quickly, Chunk 2 adds exact-alarm + full-screen-intent permissions (without `SYSTEM_ALERT_WINDOW`, since Android's `setFullScreenIntent` covers lock-screen alarms legitimately).

---

## 3. SDK Levels & Stack Choices

- **Stack:** Kotlin 2.0.21, Jetpack Compose BOM `2024.12.01`, Material 3 `1.3.1`, AGP `8.7.3`, Gradle `8.10.2`.
- **`minSdk = 26` (Android 8.0 Oreo):**
  - Guarantees native `NotificationChannel` support, `adaptive-icon` launcher resources, and `java.time` without desugaring complexity.
- **`compileSdk = 36` / `targetSdk = 36` (Android 16):**
  - Aligns with current Google Play / platform behavior changes: predictive back (`android:enableOnBackInvokedCallback="true"`, `OnBackPressedCallback` only, zero legacy `onBackPressed`), non-opt-out edge-to-edge with Compose window/IME insets, `POST_NOTIFICATIONS` (API 33+), `SCHEDULE_EXACT_ALARM` / `USE_EXACT_ALARM` (API 31+/33+), `canUseFullScreenIntent()` (API 34+), and Android 14–16 foreground service quotas.
- **Persistence (Chunk 2):** Room (`AppDatabase` with explicit `Migration` objects from v1 upward) + Jetpack DataStore (`Preferences`) for theme, PIN hash, MVD state, and reminder defaults. No Firebase (`google-services` omitted).

---

## 4. Target Native Module Structure (`native/`)

```text
native/
  build.gradle.kts              # Root plugins (AGP, Kotlin, Compose)
  settings.gradle.kts           # Standalone rootProject ("SelfCareHeroNative"), includes :app
  gradle.properties             # AndroidX + JVM memory + suppressUnsupportedCompileSdk=35,36
  gradlew / gradlew.bat / gradle/
  debug-only.keystore           # Committed debug-only key for consistent sideload updates
  app/
    build.gradle.kts
    proguard-rules.pro
    src/main/
      AndroidManifest.xml
      res/                      # Adaptive launcher icons, strings, light/dark XML theme
      java/com/selfcarehero/nativeapp/
        MainActivity.kt         # Edge-to-edge Compose entry point
        ui/theme/               # Sage Sanctuary Color, Type, Theme (WCAG AAA light/dark)
        # Added in Chunk 2+:
        # data/                 # Room entities, DAOs, AppDatabase, DataStore settings
        # domain/               # Pure Kotlin logic (XP, SM-2, TimeBlocking, Reminders, Backup)
        # alarms/               # AlarmScheduler, AlarmReceiver, BootReceiver, HardAlarmActivity
        # importexport/         # SAF JSON importer for Schema v21–v23 backups & native export
        # ui/screens/           # Compose screens matching docs/PARITY.md
        # widget/               # Home-screen widget using PendingIntent.FLAG_IMMUTABLE
    src/test/                   # Pure JUnit 4 unit tests matching TS regression suite
```

---

## 5. Hardened Native Alarm Architecture (DeskClock + Fossify Clock Audited)

- **Comparison Basis:** Audited AOSP **DeskClock** (Apache 2.0, credited in `THIRD_PARTY_NOTICES.md`) and **Fossify Clock** (GPL-3.0, behavioral comparison only — zero GPL source copied).
- **Schedule Reliability (`NativeAlarmScheduler`):**
  - Hard alarms call `AlarmManager.setAlarmClock(...)` (`Intent.FLAG_RECEIVER_FOREGROUND` on the PendingIntent, `showIntent` deep-linking directly to `SanctuaryRoute.REMINDERS`); normal alarms use `setExactAndAllowWhileIdle(...)`, falling back cleanly to `setAndAllowWhileIdle(...)` if `SCHEDULE_EXACT_ALARM` is denied.
  - Persists active snoozes (`PendingSnoozeRecord`) in `SharedPreferences` (`KEY_PENDING_SNOOZES`), merges them into `scheduleAllFromRoom()` so snoozes survive reboots/time-changes/reschedules, clears them cleanly when triggered/completed/dismissed/toggled/deleted/reset, tracks `scheduled_keys` to cancel stale alarms, and logs telemetry.
  - Refire protection: `AlarmReceiver` clears firing snoozes first and passes `minLeadMs = 65_000L` to `scheduleAllFromRoom()` so waking early or on the exact minute cannot immediately re-arm the same firing slot.
- **Foreground Service Ringing (`AlarmRingingService` + `AlarmKlaxonPlayer`):**
  - `AlarmReceiver` holds a brief wake lock and starts `AlarmRingingService` (`FOREGROUND_SERVICE_MEDIA_PLAYBACK`), falling back cleanly to a `CHANNEL_HARD_ALARMS` Full-Screen Intent notification + best-effort klaxon if `ForegroundServiceStartNotAllowedException` occurs (e.g., exact alarm denied).
  - `AlarmRingingService` holds a partial CPU `WakeLock`, posts a persistent `CATEGORY_ALARM` / `PRIORITY_MAX` Full-Screen Intent notification on `CHANNEL_HARD_ALARMS` (silent OS channel sound so the service owns playback without clashing), exposes inline **Done (+20 XP) / Snooze / Dismiss** actions, supports **Silence / Resume** (`ACTION_RESUME_RINGING`), hands off overlapping alarms via `CHANNEL_MISSED_ALARMS`, and auto-silences after 5 minutes to `CHANNEL_MISSED_ALARMS`.
  - `AlarmKlaxonPlayer` runs on a dedicated `HandlerThread("selfcare-alarm-klaxon")` using `AudioAttributes.USAGE_ALARM` + `AUDIOFOCUS_GAIN_TRANSIENT`, gradual volume crescendo ramp, leak-safe `MediaPlayer.release()` on failed URIs (`customAudioUrl` -> `TYPE_ALARM` -> `TYPE_RINGTONE` -> `TYPE_NOTIFICATION` -> `ToneGenerator`), and `VibrationAttributes.USAGE_ALARM` (API 33+) / `AudioAttributes.USAGE_ALARM` (API 26–32) guarded by `hasVibrator()`.
- **Lockscreen Activity (`HardAlarmActivity`):**
  - Configured with `setShowWhenLocked(true)`, `setTurnScreenOn(true)`, `FLAG_KEEP_SCREEN_ON`, `FLAG_ALLOW_LOCK_WHILE_SCREEN_ON`, `volumeControlStream = AudioManager.STREAM_ALARM`, `onNewIntent()`, Back-key blocking via `OnBackPressedCallback`, and `ACTION_ALARM_RINGING_STOPPED` sync — **zero `SYSTEM_ALERT_WINDOW` permission**.
- **Reboot, Time, Timezone, Locale, Package & Permission Recovery (`BootReceiver`):**
  - Listens to `BOOT_COMPLETED`, `QUICKBOOT_POWERON`, `com.htc.intent.action.QUICKBOOT_POWERON`, `TIME_SET`, `TIMEZONE_CHANGED`, `LOCALE_CHANGED`, `MY_PACKAGE_REPLACED`, and `SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED`, guarded with `UserManagerCompat.isUserUnlocked` (`LOCKED_BOOT_COMPLETED` is intentionally omitted because Room data uses credential-encrypted storage unlocked on first unlock).
- **Alarm Health Check UI (`AlarmHealthCheckSection`):**
  - Live diagnostic cards + 1-tap fix intents for notifications, channels, exact alarms, FSI lockscreen alerts, battery optimization, background restriction, Battery Saver, DND override, and `STREAM_ALARM` volume, plus **"Test alarm in 10 seconds"** with explicit preflight permission/volume warnings.

---

## 6. Legacy Data Import Format (Chunk 2)

The existing React app exports Schema v23 JSON via `storagePersistence.exportBackup()` and `backupRestore.createExportPayload()`:
```json
{
  "app": "SelfCare Hero",
  "version": 2,
  "schemaVersion": 23,
  "checksum": "chk_...",
  "integrityChecksum": "chk_...",
  "state": { "v": 23, "nodes": [], "ev": [], "jr": [], "rm": [], "multiDayAlarms": [], "timeBlocks": [], ... }
}
```
Chunk 2 will implement an offline SAF picker (`ACTION_OPEN_DOCUMENT`) inside `native/` that parses either `createExportPayload` (`version: 2`) or `exportBackup` snapshots, displays an entity count preview, and imports into Room transactionally without data loss.

---

## 7. Decision Log

- **2026-11-14 (Chunk 1):** Placed standalone Android Gradle project in `native/` instead of modifying `app/` or `android/` to preserve the existing React+WebView fallback cleanly during AI Studio sync on `main`.
- **2026-11-14 (Chunk 1):** Set `minSdk = 26`, `targetSdk = 35`, `compileSdk = 35`, and removed all risky permissions + Firebase from the Chunk 1 skeleton (`com.aistudio.selfcarehero.kzpvqw.native`) to isolate the v2.5.0 install-hang cause.
- **2026-11-14 (Chunk 1):** Configured local AI Studio compilation (`ANDROID_HOME=/opt/android-sdk`, JDK 17, Gradle 8.10.2, `native/debug-only.keystore`) as the main APK build path, with `.github/workflows/native.yml` retained as a backup CI workflow.
- **2026-11-15 (Chunk 2):** Fixed `HardAlarmActivity` `snoozeMinutes` compile error in the synced 32-file Chunk 2 core, generated `Room` v2 schema (`native/app/schemas/.../AppDatabase/2.json`), verified 30/30 Kotlin unit tests across 7 suites (`testDebugUnitTest`), and added `POST_NOTIFICATIONS`, `SCHEDULE_EXACT_ALARM`, `USE_EXACT_ALARM`, `USE_FULL_SCREEN_INTENT`, `WAKE_LOCK`, `RECEIVE_BOOT_COMPLETED`, `VIBRATE` with **zero `SYSTEM_ALERT_WINDOW`**.
- **2026-11-15 (Chunk 2):** Confirmed via `src/` audit (`cloudCryptoBackup.ts`, `googleDriveService.ts`, `TimeBlockingView.tsx`, `GlobalMindMapTree.tsx`, `GrowthScreen.tsx`) that Firebase/Google Drive cloud sync is intentionally omitted offline-first in `native/` unless later requested.
- **2026-11-16 (Chunk 3 & 4):** Completed full Jetpack Compose Material 3 UI parity across all 8 routes (`Today`, `Time Block`, `Growth` 11 hubs + Orbital Mind Map + Calisthenics Player, `Insights` Radar/Heatmap/Execution, `Reflect`, `Urge Surfing`, `Reminders & Permission Cockpit`, `Settings` 5 theme presets + PIN + Rewards + SAF/AES backup), replaced `SelfCareWidgetProvider` with `SelfCareHeroWidgetProvider` (`ACTION_WIDGET_UPDATE` + `FLAG_IMMUTABLE`), bumped `versionCode = 3` (`3.0.0`), enabled R8 (`isMinifyEnabled = true`, `isShrinkResources = true`) with explicit `kotlinx.serialization`/Room/Receiver keep rules, and signed release builds via external PKCS12 keystore kept outside the repo.

- **2026-11-16 (Alarm Hardening Pass):** Audited AOSP DeskClock (Apache 2.0) and Fossify Clock (GPL-3.0 behavioral comparison only); added `AlarmRingingService` (`FOREGROUND_SERVICE_MEDIA_PLAYBACK`), `AlarmKlaxonPlayer` (`HandlerThread`, `USAGE_ALARM` audio + vibration, crescendo, fallback tones), stale PendingIntent pruning + `minLeadMs` refire guard, expanded `BootReceiver` filters (`QUICKBOOT_POWERON`, `LOCALE_CHANGED`, `SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED`), `AlarmHealthCheckSection` with 1-tap Settings fixes & 10s test alarm, and `THIRD_PARTY_NOTICES.md`.
- **2026-11-17 (Alarm Hardening Audit Follow-Up):** Deep side-by-side audit against DeskClock & Fossify Clock closed 7 concrete reliability edge cases: `ForegroundServiceStartNotAllowedException` FSI fallback notification in `AlarmReceiver`, persisted `PendingSnoozeRecord` restoration across reboots/reschedules, overlapping-alarm Missed handoff + `ACTION_RESUME_RINGING` in `AlarmRingingService`, failed `MediaPlayer.release()` + `hasVibrator()` guard in `AlarmKlaxonPlayer`, `STREAM_ALARM` volume key binding + snooze cleanup in `HardAlarmActivity`, `AlarmClockInfo.showIntent` deep-link to `SanctuaryRoute.REMINDERS` in `MainActivity`, `rescheduleAlarms = true` on block check-in/shutdown + 10s test preflight permission warnings, and accurate `BootReceiver` doc sync.

- **2026-11-18 (Hardening Part 1):** Upgraded `compileSdk = 36` and `targetSdk = 36` (Android 16), enabled `android:enableOnBackInvokedCallback="true"`, verified zero `onBackPressed()` or edge-to-edge opt-out usages, and created `docs/HARDENING.md` as the hardening scoreboard + Android 16/17 + MASVS + deletion tracker.

---

## 8. Chunk 4 Manifest, SDK & Store Compliance Notes

- **Minimal Manifest Permissions (`native/app/src/main/AndroidManifest.xml`):** Only `POST_NOTIFICATIONS`, `SCHEDULE_EXACT_ALARM`, `USE_EXACT_ALARM`, `USE_FULL_SCREEN_INTENT`, `WAKE_LOCK`, `RECEIVE_BOOT_COMPLETED`, `VIBRATE`, `FOREGROUND_SERVICE`, and `FOREGROUND_SERVICE_MEDIA_PLAYBACK`. **Zero `SYSTEM_ALERT_WINDOW`**, zero `INTERNET`, and zero `google-services.json` / Firebase SDK dependencies.
- **SDK Choice (`minSdk = 26`, `compileSdk = 36`, `targetSdk = 36`):**
  - `minSdk = 26` ensures native `NotificationChannel` importance controls, adaptive icons, and `java.time` without core library desugaring overhead.
  - `compileSdk = 36` / `targetSdk = 36` satisfies Android 16 predictive back, non-opt-out edge-to-edge behavior, runtime `POST_NOTIFICATIONS` (API 33+), `canScheduleExactAlarms()` (API 31+), `canUseFullScreenIntent()` (API 34+), and Android 14–16 foreground service type/quota enforcement (`mediaPlayback`).
- **Play Store Caveats:**
  - `USE_EXACT_ALARM` is ideal for personal sideloading (auto-granted), but Google Play restricts `USE_EXACT_ALARM` strictly to declared alarm-clock / calendar apps. If publishing a habit app to Play Store later, remove `USE_EXACT_ALARM` and rely solely on user-granted `SCHEDULE_EXACT_ALARM`.
  - Android OS guarantees that force-stopping any app from System Settings cancels scheduled `AlarmManager` triggers until the user opens the app again; Samsung One UI / Xiaomi MIUI autostart & battery guidance in `AlarmHealthCheckSection` mitigates OS background killing.
- **Signing & Coexistence:** Release `applicationId` stays `com.aistudio.selfcarehero.kzpvqw.native` so v3.0.0 installs cleanly alongside any legacy v2.5.0 WebView build without signature collisions. Keep the single external release keystore outside the repo so every future native upgrade installs seamlessly in-place.

---

## 9. Manual Physical Phone Test Checklist (Priority Alarm Verification)

Run these checks on the real phone before deleting legacy `app/`, `android/`, `src/`, or `build_apk_tmp/`:
1. **Alarm Health Check Preflight & Permission Denials:** Deny Notifications, Exact Alarms, Full-Screen Intent, and Battery Exemption -> open **Alarms -> Health Check** -> verify every failing item shows a 1-tap **Fix** button, tap each fix button to grant in OS Settings, return, and verify the score reads healthy.
2. **Screen On:** Tap **"Test alarm in 10 seconds"**, keep the screen on and unlocked, and confirm the high-priority heads-up notification + `AlarmRingingService` sound/vibration fires at 10s with working **Done / Snooze / Dismiss** actions.
3. **Screen Locked:** Tap **"Test alarm in 10 seconds"** and immediately lock the phone. Confirm `HardAlarmActivity` turns the screen on over the lockscreen, ramps up alarm audio + vibration cleanly, ignores Back-key bypass, and requires Friction Reason selection to Snooze/Dismiss.
4. **App Swiped Away:** Arm an alarm or 10s test, swipe Self-Care Hero out of the Recent Apps switcher, wait (both screen on and screen locked), and verify the alarm still fires cleanly (note: do *not* Force Stop in OS Settings).
5. **After Reboot:** Schedule an active alarm, reboot the phone, unlock once after boot, and verify `BootReceiver` automatically re-arms AlarmManager and the alarm rings at its scheduled time without manually opening Self-Care Hero.
6. **Do Not Disturb (DND):** Enable Android Do Not Disturb, check **Alarm Health Check -> 9. Do Not Disturb**, grant channel DND override if prompted, run **"Test alarm in 10 seconds"**, and verify hard alarm audio + vibration still break through.
7. **Battery Saver:** Turn on Android **Battery Saver**, run **"Test alarm in 10 seconds"** (both hard `setAlarmClock` alarm and normal reminder), and verify timely wake without Doze deferral.
8. **Legacy Data Import:** Export a `.json` backup from the older web/WebView app (Schema v19–v24), open **Settings > Backup & Reset > Import JSON**, verify counts in preview, tap **Restore All**, and verify alarms automatically reschedule in **Alarm Health Check**.

