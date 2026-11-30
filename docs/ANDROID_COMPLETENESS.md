# ANDROID_COMPLETENESS.md — Native Cairn Audit Matrix

> **DOCUMENTED-CONFLICT & UNVERIFIED NOTICE (2026-11-29):**  
> Build #36 completeness matrix (`REPORTED`). Locally in `/app/applet`, OpenJDK 17 & Android SDK 36 are **not installed** (`BLOCKED` for re-running `122/122` unit tests, `lintDebug`, or APK builds), `0` `.apk` binaries exist locally on disk, Gofile download-back is **`UNVERIFIED`**, and physical device items remain **`BLOCKED` (`needs phone test`)**. Canonical truth: [`docs/CURRENT_TESTING.md`](CURRENT_TESTING.md) & [`docs/CURRENT_ANDROID_RELEASE.md`](CURRENT_ANDROID_RELEASE.md).

Last Updated: 2026-11-27  
Checklist Spec: `docs/ANDROID_COMPLETENESS_CHECKLIST.md`  
Environment Note: Verified in container with OpenJDK `17.0.21.1+2` + Android SDK 36 (`build-tools;36.0.0`, `platforms;android-36`, `native/local.properties` kept out of git). After completing Ink & Ember weight alignment (`FontWeight.Black` -> `FontWeight.Bold`), deleting stale icon drawables (`ic_stat_sanctuary.xml`, `ic_launcher_background.xml`), bumping `versionCode = 36` (`versionName = "3.5.0"`), and enabling R8 (`isMinifyEnabled = true`, `isShrinkResources = true`), `npm run verify:alarm-lock` passes 7/7, `./native/gradlew -p native testDebugUnitTest` passes **122/122** tests across **24** suites (`0` fail, `0` skip), `lintDebug` passes with **0 errors / 81 warnings**, and both R8-minified signed `Cairn-v3.5.0-release.apk` (`3,298,493` bytes, SHA-256 `a3dcd4dede4adfe1a0e8acbf87ff526e27ea18333f60a3b80f5a1a12247b5ca4`, Gofile `https://gofile.io/d/hOSD9Z7w`) and `Cairn-v3.5.0-debug.apk` (`22,124,640` bytes, SHA-256 `ae2d448921fb6c8b925285d67902eb55c3074dd7ee1faf2c1ba6e9a4680a3152`) passed `aapt2`, `apksigner`, `zipalign`, and dex checks. Every item below uses only `"written, not compiled"`, `"compiled and tested here"`, or `"needs phone test"`.  
Spec Wording Note: `ANDROID_COMPLETENESS_CHECKLIST.md` §0 line 9 requests `PASS/FAIL/NEEDS PHONE`, while §0 line 14 and project policy enforce `"written, not compiled" / "compiled and tested here" / "needs phone test"`; this matrix uses the strict 3-label rule and notes any code gaps explicitly.

---

## ID: Identity & Build
- **ID-01 [P0]** | `compiled and tested here` | Gradle-only native app in `native/`; `NativeIdentityContractTest`, `unzip -l` (zero web/HTML/JS/CSS/WASM assets), and release `.dex` check (all core `com.selfcarehero.nativeapp` components retained, zero `WebView` usage) all pass.
- **ID-02 [P0]** | `compiled and tested here` | Identity gate verified on Build #36 `public/downloads/Cairn-v3.5.0-release.apk`: `aapt2 dump badging` (`package: name='io.github.mobinis.cairn'`, `versionCode='36'`, `versionName='3.5.0'`, `application-label:'Cairn'`, `launchable-activity: com.selfcarehero.nativeapp.MainActivity`), `zipalign -c -P 16 -v 4`, and `apksigner verify` (V2+V3 release cert `5f21c4f5e93efdc3ce5e58bb75eae72b8710aa13e5b2a556fe4dc775ad4767df`) all pass.
- **ID-03 [P0]** | `compiled and tested here` | `applicationId = "io.github.mobinis.cairn"`, launcher `com.selfcarehero.nativeapp.MainActivity`, `PHONE_TEST_CHECKLIST.md` aligned; first-time phone install `needs phone test`.
- **ID-04 [P0]** | `compiled and tested here` | `NativeBuildIdentity.formatBuildInfoLine` in `SettingsScreen` About and `SelfTestEngine` renders live `Cairn Native · v3.5.0 (36) · 2026-11-28T05:01:44Z · 55845be6c356`.
- **ID-05 [P0]** | `compiled and tested here` | Web alarm lock (`npm run verify:alarm-lock`) passes 7/7; legacy `app/` and `android/` untouched.
- **ID-06 [P0]** | `compiled and tested here` | Release APK signed with PKCS12 keystore (`CN=Cairn`, cert SHA-256 `5f21c4f5e93efdc3ce5e58bb75eae72b8710aa13e5b2a556fe4dc775ad4767df`, V2+V3 verified); debug APK signed with `native/debug-only.keystore` (`1d7d2ecb97ab4b799cac1259369c9e98368cb41d273d252423350983bd99fe48`); phone install `needs phone test`.
- **ID-07 [P1]** | `compiled and tested here` | `versionCode = 36`, `versionName = "3.5.0"` verified in `aapt2 dump badging` and `BuildConfig`.
- **ID-08 [P1]** | `compiled and tested here` | `minSdk = 26`, `compileSdk = 36`, `targetSdk = 36` verified in `aapt2 dump badging`.
- **ID-09 [P1]** | `compiled and tested here` | R8 full-mode release build (`isMinifyEnabled = true`, `isShrinkResources = true`, `proguard-android-optimize.txt`, `proguard-rules.pro` keeping `$Companion` serializers + Room + Manifest classes) compiled and dex-checked cleanly; R8 release self-test on phone `needs phone test`.
- **ID-10 [P1]** | `needs phone test` | Cairn adaptive, round & monochrome launcher vectors compiled cleanly in `res/`; visual launcher mask check `needs phone test`.
- **ID-11 [P1]** | `compiled and tested here` | `core-splashscreen` + `installSplashScreen()` + matching `@color/ic_launcher_background` / `@color/cairn_paper_dark` compiled cleanly; visual splash transition `needs phone test`.
- **ID-12 [P1]** | `compiled and tested here` | Settings → About includes **Open-Source Licenses & Attribution** dialog (`Apache-2.0` + DeskClock reference notice) and **Android Install & Play Protect Note**, preserving `"Cairn"`, tagline, and build-info line (`SettingsScreen.kt`).
- **ID-13 [P1]** | `compiled and tested here` | R8-minified release APK verified at `3,298,493` bytes (~3.15 MiB); debug APK verified at `22,124,640` bytes (~21.10 MiB).

## MF: Manifest & Permissions
- **MF-01 [P0]** | `compiled and tested here` | All 6 components declare `android:exported`; asserted in `NativeIdentityContractTest` and `lintDebug`.
- **MF-02 [P0]** | `compiled and tested here` | Zero `SYSTEM_ALERT_WINDOW`, zero `INTERNET`; asserted in `NativeIdentityContractTest` and verified in manifest/APK.
- **MF-03 [P0]** | `compiled and tested here` | `AlarmRingingService` declares `foregroundServiceType="mediaPlayback"` + `FOREGROUND_SERVICE_MEDIA_PLAYBACK`; live Android 14+ foreground service run `needs phone test`.
- **MF-04 [P0]** | `compiled and tested here` | `directBootAware="true"` on `BootReceiver`, `AlarmReceiver`, `AlarmRingingService`, `HardAlarmActivity`; `LOCKED_BOOT_COMPLETED` declared; reboot before unlock `needs phone test`.
- **MF-05 [P0]** | `compiled and tested here` | `HardAlarmActivity` sets `showWhenLocked="true"`, `turnScreenOn="true"`, `excludeFromRecents="true"`, `launchMode="singleTop"`; lockscreen trigger `needs phone test`.
- **MF-06 [P1]** | `needs phone test` | `android:enableOnBackInvokedCallback="true"` in `AndroidManifest.xml`; Compose `BackHandler`/predictive back gesture `needs phone test`.
- **MF-07 [P0]** | `compiled and tested here` | `android:allowBackup="false"`, `backup_rules.xml` & `data_extraction_rules.xml` exclude DB/prefs/DataStore/media.
- **MF-08 [P1]** | `compiled and tested here` | `android:usesCleartextTraffic="false"` and `res/xml/network_security_config.xml` (`cleartextTrafficPermitted="false"`).
- **MF-09..11 [P1]** | `needs phone test` | Multi-window resize, `goAsync()` execution under load, and package visibility (`<queries>` noted as Lint warning in `DeviceSelfTestRunner`).
- **MF-12 [P2]** | `compiled and tested here` | English-only currently (`localeConfig` not needed until translations are added).

## LC: Lifecycle & State
- **LC-01..02 [P0]** | `needs phone test` | `SavedStateHandle` + DataStore/Room state survival on rotation/font scale/process death (`Don't keep activities`).
- **LC-03 [P1]** | `compiled and tested here` | `SanctuaryViewModel` uses `AndroidViewModel` (Application context only); lifecycle-aware `collectAsState`.
- **LC-04..05 [P0/P1]** | `needs phone test` | Offline airplane-mode launch & cold start timing on device.
- **LC-06 [P0]** | `compiled and tested here` | `MIGRATION_1_2`, `MIGRATION_2_3`, `MIGRATION_3_4` + `MY_PACKAGE_REPLACED` reschedule; Robolectric `RoomMigrationContractTest` verifies `2.json -> 4.json` via `MigrationTestHelper` plus v1 -> v4 open (**Gap:** `schemas/1.json` is absent).
- **LC-07 [P1]** | `needs phone test` | Split-screen & window resize manual QA.
- **LC-08 [P1]** | `compiled and tested here` | `SelfCareHeroApp` enables StrictMode ThreadPolicy + VmPolicy in `BuildConfig.DEBUG`; runtime StrictMode violation log `needs phone test`.
- **LC-09 [P1]** | `compiled and tested here` | Event logs capped (2,000 alarm events in `AppDatabase`); further memory profiling `needs phone test`.
- **LC-10 [P0]** | `compiled and tested here` | `@Volatile` double-checked `AppDatabase.getInstance` & `SettingsDataStore` in `SelfCareHeroApp`/`SanctuaryRepository`.

## NV: Navigation & Screens
- **NV-01..02 [P0]** | `needs phone test` | Programmatic 8-route Screen Tour compiled cleanly in `SelfTestEngine`/`MainActivity`; live device tour & back/gesture navigation `needs phone test`.
- **NV-03..11 [P0/P1]** | `needs phone test` | Interactive button actions, notification/widget back stack (`EXTRA_OPEN_ROUTE`), edge-to-edge/IME insets, responsive width (`widthIn(900.dp)`), and empty/error states.

## AL: Alarms & Reminders (Locked Behavior)
- **AL-01..04 [P0]** | `compiled and tested here` | `NativeAlarmScheduler` (`setAlarmClock`/exact/nudge), `AlarmPermissionPolicy`, `AlarmInstanceStateMachine`, `AdaptiveReminderEngine`; unit tests pass in `testDebugUnitTest`.
- **AL-05..20 [P0/P1]** | `needs phone test` | Doze/lockscreen ringing, audio focus/bluetooth/volume, vibrator, snooze survival, overdue timeout, same-minute collision, boot/time/timezone/watchdog — verified via AD1–AD20 & GD1–GD20 on device.
- **AL-21..28 [P0/P1]** | `compiled and tested here` | Permission detection/fix shortcuts (`AlarmHealthCheckSection`), `OemBatteryGuide`, event log, WakeLock timeout release (`finally`), force-stop notes compile & pass unit checks; live device triggers `needs phone test`.
- **AL-29..32 [P0/P1]** | `compiled and tested here` | Custom audio picker/fallback (`MediaAndSoundPolicyTest`), Today card alarm status, zero `SYSTEM_ALERT_WINDOW`; Compose `HardAlarmActivity` font-scale 2.0 check `needs phone test`.

## NT: Notifications
- **NT-01..07 [P0/P1]** | `compiled and tested here` | `AlarmChannelManager` (3 channels), runtime `POST_NOTIFICATIONS` check, white-only `ic_stat_cairn`, immutable `PendingIntent`s compiled & linted cleanly; lock-screen visibility & action taps `needs phone test`.
- **NT-08 [P2]** | `written, not compiled` | **Gap:** Notification group summary for simultaneous reminders not yet implemented (backlog `PL/NT`).

## DT: Data & Storage
- **DT-01 [P0]** | `compiled and tested here` | `exportSchema = true`, zero `fallbackToDestructiveMigration`, migrations `1->2->3->4`, `RoomMigrationContractTest` (`MigrationTestHelper` `2.json -> 4.json` + v1->v4) passes; **Gap:** `schemas/1.json` is absent (`2.json`, `3.json`, `4.json` exist).
- **DT-02 [P0]** | `compiled and tested here` | `withTransaction` & IO dispatcher in `SanctuaryRepository` / `AppDatabase`.
- **DT-03..07 [P0]** | `compiled and tested here` | `LocalCrashReporter` recovery UI, AES-256-GCM + 600k PBKDF2 `.scb` backup (`EncryptedBackupAndGrowthLabTest`), pre-import restore point (`BackupSafManager`), web export import tests (`PinSecurityBackupMigrationTest`); typed reset confirmation `needs phone test`.
- **DT-08..12 [P1]** | `needs phone test` | SAF file picker, storage error toasts, `SettingsDataStore` defaults, AD18/performance check at 10k scale `needs phone test`.

## SC: Security & Privacy
- **SC-01 [P0]** | `compiled and tested here` | 210k PBKDF2-HMAC-SHA256 salted PIN + `PinAttemptLimiter` lockout (`PinSecurityBackupMigrationTest`).
- **SC-02..03 [P1]** | `needs phone test` | `BiometricAuthHelper`, `FLAG_SECURE` & `setRecentsScreenshotEnabled` (`ScreenSecurityEffect`).
- **SC-04..08 [P0/P1]** | `compiled and tested here` | 600k PBKDF2 + AES-GCM, `AndroidKeystoreJournalCipher`, zero cleartext/network/analytics, backup import size/version checks (`EncryptedBackupAndGrowthLabTest`).
- **SC-09..11 [P1/P2]** | `compiled and tested here` | Pinned versions in `libs.versions.toml`, About privacy summary, and R8 minified release APK built (`isMinifyEnabled = true`, `isShrinkResources = true`); R8 release self-test run on phone (`SC-10`) `needs phone test`.

## PF: Performance & Battery
- **PF-01..07 [P1/P2]** | `needs phone test` | Keyed `LazyColumn`s, `Dispatchers.IO`/`Default`, `AlarmWatchdogWorker` (15m PeriodicWork), pure engine unit tests compiled cleanly; device profiling / optional LeakCanary & baseline profile `needs phone test`.

## UX: Usability & Accessibility
- **UX-01..12 [P0/P1/P2]** | `needs phone test` | 48dp min targets (`heightIn(min = 48.dp)`), Ink & Ember tokens in `Color.kt`, zero raw hexes outside `ui/theme/` (`NativeIdentityContractTest`), single `strings.xml` (`app_name`); live TalkBack, RTL, font-scale 2.0 overlap, & reduced-motion QA `needs phone test`. **Gap (UX-06):** Compose screens still contain inline English strings rather than `@string/...` resources.

## PL: Platform Integration
- **PL-01 [P1]** | `needs phone test` | `SelfCareHeroWidgetProvider` wired (`ACTION_WIDGET_UPDATE`); live launcher widget refresh `needs phone test`.
- **PL-02 [P1]** | `compiled and tested here` | Static app shortcuts (`res/xml/shortcuts.xml`: `add_block`, `life_systems`, `today_check`, `alarm_health`) + `MainActivity` `EXTRA_OPEN_ROUTE`/`EXTRA_OPEN_HUB` deep routing compiled & tested in `ScienceEnginesParityTest` (live launcher long-press `needs phone test`).
- **PL-03 [P1]** | `needs phone test` | `ic_launcher_monochrome.xml` compiled in APK; verify Material You tint on Android 13+ launcher.
- **PL-04..07 [P1/P2]** | `written, not compiled` | Optional `TileService`, share target, and system alarm intent routing remain backlog.
- **PL-08 [P1]** | `compiled and tested here` | Added plain-language Android Install & Play Protect fingerprint verification note inside `SettingsScreen.kt` About section (live phone check `needs phone test`).

## DG: Diagnostics & Reliability
- **DG-01..08 [P0/P1]** | `compiled and tested here` | `LocalCrashReporter`, `SelfTestEngine`, `DeviceSelfTestRunner` (`A1–A13`, `AD1–AD20`), `FeatureTestRegistryEngine` (`64` `FEAT_*` probes covering 32 parity features verified in `SelfTestEngineAndReportTest`), Screen Tour, Share/Copy zero-PII reports; live phone execution `needs phone test`.

## TS: Testing
- **TS-01 [P0]** | `compiled and tested here` | `./native/gradlew -p native testDebugUnitTest`: **122** tests across **24** test suites pass (`0 errors, 0 failures, 0 skipped`).
- **TS-02 [P0]** | `compiled and tested here` | `NativeIdentityContractTest.manifestDeclaresExplicitExportFlagsPermissionsAndDirectBoot` passes.
- **TS-03 [P0]** | `compiled and tested here` | `NativeIdentityContractTest` verifies zero WebView/web assets, zero legacy brand names, zero gradients/shadows in icons, zero raw hexes outside theme/icon files.
- **TS-04, TS-08, TS-09 [P1/P2]** | `written, not compiled` | **Gaps:** JaCoCo coverage report (`TS-04`), Paparazzi screenshot tests (`TS-08`), and benchmark/macrobenchmark tests (`TS-09`) are not yet configured.
- **TS-05..07 [P0/P1]** | `compiled and tested here` | `DateTimeAndHorizonTest`, `AdaptiveReminderAndAlarmMathTest`, `ScienceEnginesParityTest`, `TimeBlockingOverhaulAndCircadianTest`, and Robolectric `RoomMigrationContractTest` (`MigrationTestHelper` `2.json -> 4.json` + v1->v4) all pass in `testDebugUnitTest`.
- **TS-10 [P0]** | `needs phone test` | `C1–C18` & `GD1–GD20` in-app checklist (`SelfTestEngine`) + `docs/PHONE_TEST_CHECKLIST.md` ready inside APK for phone verification.

## RL: Release & Distribution
- **RL-01..07 [P0/P1/P2]** | `needs phone test` | Fresh R8-minified signed release APK Build #36 verified (`Cairn-v3.5.0-release.apk`, `3,298,493` bytes, `versionCode=36`, `versionName="3.5.0"`, SHA-256 `a3dcd4dede4adfe1a0e8acbf87ff526e27ea18333f60a3b80f5a1a12247b5ca4`, release cert `5f21c4f5e93efdc3ce5e58bb75eae72b8710aa13e5b2a556fe4dc775ad4767df`, Gofile `https://gofile.io/d/hOSD9Z7w`) plus debug APK (`Cairn-v3.5.0-debug.apk`, `22,124,640` bytes, SHA-256 `ae2d448921fb6c8b925285d67902eb55c3074dd7ee1faf2c1ba6e9a4680a3152`); `aapt2`/`apksigner`/`zipalign` pass; physical phone install & upgrade test `needs phone test`.
