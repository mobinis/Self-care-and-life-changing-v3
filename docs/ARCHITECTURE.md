# Self-Care Hero Native — Architecture & Technical Decisions

**Updated:** 2026-11-14 (Chunk 1)  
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
- **`compileSdk = 35` / `targetSdk = 35` (Android 15):**
  - Required for edge-to-edge compliance, `POST_NOTIFICATIONS` (API 33+), `SCHEDULE_EXACT_ALARM` (API 31+), `USE_FULL_SCREEN_INTENT` permission gating (`canUseFullScreenIntent` on API 34+), and proper foreground/alarm behavior.
- **Persistence (Chunk 2):** Room (`AppDatabase` with explicit `Migration` objects from v1 upward) + Jetpack DataStore (`Preferences`) for theme, PIN hash, MVD state, and reminder defaults. No Firebase (`google-services` omitted).

---

## 4. Target Native Module Structure (`native/`)

```text
native/
  build.gradle.kts              # Root plugins (AGP, Kotlin, Compose)
  settings.gradle.kts           # Standalone rootProject ("SelfCareHeroNative"), includes :app
  gradle.properties             # AndroidX + JVM memory + suppressUnsupportedCompileSdk=35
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

## 5. Planned Native Alarm Architecture (Chunk 2)

- Reminders stored natively in Room (`MultiDayAlarmEntity`, `AlertEntity`, `FutureHorizonPlanEntity`, `TimeBlockEntity`), zero WebView dependency.
- Before scheduling: verify `AlarmManager.canScheduleExactAlarms()` on API 31+ (redirect to `ACTION_REQUEST_SCHEDULE_EXACT_ALARM` if missing) and `NotificationManager.canUseFullScreenIntent()` on API 34+ (redirect to `ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT` if denied).
- Hard alarms use `AlarmManager.setAlarmClock(...)` (shows system alarm clock status & wakes reliably from Doze) targeting a dedicated `IMPORTANCE_HIGH` channel (`USAGE_ALARM`).
- `HardAlarmActivity` calls `setShowWhenLocked(true)` and `setTurnScreenOn(true)` (API 27+) and is launched via `NotificationCompat.Builder.setFullScreenIntent(...)` — **no `SYSTEM_ALERT_WINDOW` permission**.
- `BootReceiver` handles `BOOT_COMPLETED`, `MY_PACKAGE_REPLACED`, `TIME_SET`, and `TIMEZONE_CHANGED` to reschedule all enabled future alarms.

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
