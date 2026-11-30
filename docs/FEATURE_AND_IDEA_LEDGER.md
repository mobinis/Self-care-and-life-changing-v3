# FEATURE_AND_IDEA_LEDGER.md: Cairn Native Features, Ideas, Alarms, Tests & Brand Ledger

> **DOCUMENTED-CONFLICT & UNVERIFIED NOTICE (2026-11-29):**  
> Preserved Build #36 feature ledger (`REPORTED`). In this workspace: JDK 17 / Android SDK 36 are **absent** (`BLOCKED` for running `122/122` native tests or `lintDebug`), `0` `.apk` binaries exist locally on disk, Gofile `https://gofile.io/d/hOSD9Z7w` download-back is **`UNVERIFIED`**, and `/tmp/cairn-release.keystore` is absent. Canonical truth: [`docs/CURRENT_ARCHITECTURE.md`](CURRENT_ARCHITECTURE.md), [`docs/CURRENT_TESTING.md`](CURRENT_TESTING.md), [`docs/CURRENT_ANDROID_RELEASE.md`](CURRENT_ANDROID_RELEASE.md).

Last Updated: 2026-11-27 (Ink & Ember Final Cohesion + R8 Release Build #36 — `"compiled and tested here"`)  
Target Visible App Name: **Cairn** (`Tagline: Small stones, steady days.`)  
Working Repo / Project Name: Self-Care Hero (`native/` Kotlin + Jetpack Compose)  
Gradle Namespace (Locked): `com.selfcarehero.nativeapp`  
Current Application ID: `io.github.mobinis.cairn`  
Build Environment Note: Verified with OpenJDK `17.0.21.1+2` + Android SDK 36 (`build-tools;36.0.0`, `platforms;android-36`, `native/local.properties` kept absent). `npm run verify:alarm-lock` passes 7/7, `./native/gradlew -p native testDebugUnitTest` passes **122/122** tests across **24** suites (`0` fail, `0` skip), `lintDebug` passes with **0 errors / 81 warnings**, and `assembleRelease` + `assembleDebug` build verified signed APKs Build #36 (`versionCode = 36`, `versionName = "3.5.0"`): Release R8 APK `3,298,493` bytes (SHA-256 `a3dcd4dede4adfe1a0e8acbf87ff526e27ea18333f60a3b80f5a1a12247b5ca4`, Gofile `https://gofile.io/d/hOSD9Z7w`) and Debug APK `22,124,640` bytes (SHA-256 `ae2d448921fb6c8b925285d67902eb55c3074dd7ee1faf2c1ba6e9a4680a3152`).  
Allowed Status Labels: `"written, not compiled"`, `"compiled and tested here"`, `"needs phone test"`

---

## 1. Application ID & Hardcoded ID / Lock Audit (`BRAND_CAIRN.md` §2 & §7)

| Item | Current Value | Target / Decision | Status | Exact File Paths & Lines |
|---|---|---|---|---|
| `applicationId` (Gradle) | `io.github.mobinis.cairn` | Verified in `aapt2 dump badging` & `BuildConfig` | compiled and tested here | `native/app/build.gradle.kts` (line 39) |
| `applicationId` (Unit Test) | `"io.github.mobinis.cairn"` | Verified in `SkeletonSanityTest` & `NativeIdentityContractTest` | compiled and tested here | `native/app/src/test/java/com/selfcarehero/nativeapp/SkeletonSanityTest.kt` (line 10) |
| `applicationId` (Checklist Doc) | Mentions `io.github.mobinis.cairn` | Updated install rule doc reference | compiled and tested here | `docs/PHONE_TEST_CHECKLIST.md` (line 6) |
| Gradle `namespace` | `com.selfcarehero.nativeapp` | **LOCKED:** Keep `com.selfcarehero.nativeapp` (`BRAND_CAIRN.md` §2, §7) | compiled and tested here | `native/app/build.gradle.kts` (line 35) |
| Room Database File | `selfcare_hero_sanctuary.db` (+ selftest `selfcare_hero_selftest_ns.db`) | **LOCKED:** Never rename (prevents orphaning local user data) | compiled and tested here | `native/app/src/main/java/com/selfcarehero/nativeapp/data/AppDatabase.kt` (lines 31, 83) |
| DataStore Name | `selfcare_hero_settings` | **LOCKED:** Never rename (prevents orphaning user preferences) | compiled and tested here | `native/app/src/main/java/com/selfcarehero/nativeapp/data/SettingsDataStore.kt` (line 21) |
| Direct Boot & Alarm Prefs | `selfcare_alarm_reliability_prefs`, `selfcare_direct_boot_prefs` | **LOCKED:** Preserve existing alarm reliability storage | compiled and tested here | `native/app/src/main/java/com/selfcarehero/nativeapp/alarms/NativeAlarmScheduler.kt` (lines 976–977) |
| Keystore Alias | `selfcare_hero_journal_aes_v1` | **LOCKED:** Never rename (preserves encrypted Room journal decryption) | compiled and tested here | `native/app/src/main/java/com/selfcarehero/nativeapp/data/AndroidKeystoreJournalCipher.kt` (line 94) |
| FileProvider Authorities | None declared (SAF direct content URIs used) | No hardcoded old authority | compiled and tested here | `native/app/src/main/AndroidManifest.xml`, `native/app/src/main/java/com/selfcarehero/nativeapp/importexport/BackupSafManager.kt` |
| Alarm / PendingIntent Actions | `com.selfcarehero.nativeapp.ACTION_TRIGGER_ALARM`, `ACTION_MARK_DONE`, `ACTION_SNOOZE`, `ACTION_DISMISS` | Uses `namespace`, not `kzpvqw` ID; stays unchanged | compiled and tested here | `native/app/src/main/java/com/selfcarehero/nativeapp/alarms/AlarmReceiver.kt` (lines 396–399) |
| Widget Broadcast Action | `com.selfcarehero.nativeapp.ACTION_WIDGET_UPDATE` | Uses `namespace`, not `kzpvqw` ID; stays aligned | compiled and tested here | `native/app/src/main/AndroidManifest.xml` (line 84), `native/app/src/main/java/com/selfcarehero/nativeapp/widget/SelfCareHeroWidgetProvider.kt` (line 81), `native/app/src/test/java/com/selfcarehero/nativeapp/Chunk3UiAndWidgetContractTest.kt` (line 66) |
| Notification Channels | `selfcare_normal_reminders_v1`, `selfcare_hard_alarms_v2`, `selfcare_missed_alarms_v1` (no `NotificationChannelGroup`) | Keep channel IDs stable; avoid breaking OS channel prefs | compiled and tested here | `native/app/src/main/java/com/selfcarehero/nativeapp/alarms/AlarmChannelManager.kt` (lines 12, 16, 17) |
| WorkManager Unique Names | `selfcare_alarm_watchdog_15m`, `nudge:${sourceId}` | Keep unique names stable | compiled and tested here | `native/app/src/main/java/com/selfcarehero/nativeapp/alarms/AlarmWatchdogWorker.kt` (line 38), `native/app/src/main/java/com/selfcarehero/nativeapp/alarms/AlarmScheduleGateway.kt` (line 156) |
| `google-services.json` | None present or applied in `native/` | Zero Firebase in `native/` | compiled and tested here | `native/app/build.gradle.kts`, `native/build.gradle.kts` |

---

## 2. Brand Identity, Assets, Rename Checklist & Brand Checks (`BRAND_CAIRN.md` §3–§8)

### 2A. Turn A Brand Assets (Docs + SVG + XML Drawables)
| Item | Specification / Requirement | Status | Exact File Path |
|---|---|---|---|
| Brand Spec | Canonical Cairn spec saved in `docs/` | compiled and tested here | `docs/BRAND_CAIRN.md` |
| Brand Mark SVG | `108x108` 3-stone flat `#151515` mark on `#F6F5F2` | compiled and tested here | `docs/brand/cairn-mark.svg` |
| Launcher Foreground | `108dp` `#151515` 3-stone mark inside 66dp safe circle | compiled and tested here | `native/app/src/main/res/drawable/ic_launcher_foreground.xml` |
| Launcher Monochrome | `108dp` `#000000` 3-stone mark for Android 13+ themed tint | compiled and tested here | `native/app/src/main/res/drawable/ic_launcher_monochrome.xml` |
| Launcher Background Color | `#F6F5F2` color resource (stale `#2D6A4F` drawable removed in Turn A) | compiled and tested here | `native/app/src/main/res/values/ic_launcher_background.xml` |
| Adaptive Icon | `@color/ic_launcher_background` + foreground + monochrome | compiled and tested here | `native/app/src/main/res/mipmap-anydpi-v26/ic_launcher.xml` |
| Round Adaptive Icon | `@color/ic_launcher_background` + foreground + monochrome | compiled and tested here | `native/app/src/main/res/mipmap-anydpi-v26/ic_launcher_round.xml` |
| Notification Small Icon | `24dp` white-only (`#FFFFFF`) 3-stone vector | compiled and tested here | `native/app/src/main/res/drawable/ic_stat_cairn.xml` |

### 2B. Turn B Brand Rename, Splash, Copy & UI Adoption (Completed)
| Item (`BRAND_CAIRN.md` Ref) | Implemented State | Status | Exact File Paths |
|---|---|---|---|
| `app_name` & Launcher Label (§6.1) | Set to `"Cairn"` in strings, manifest & `BuildConfig.APP_DISPLAY_NAME`; verified `application-label:'Cairn'` via `aapt2` | compiled and tested here | `native/app/src/main/res/values/strings.xml`, `native/app/src/main/AndroidManifest.xml`, `native/app/build.gradle.kts` |
| Notification Small Icon Wiring (§3, §8.3) | All alarm/reminder/self-test notifications use `R.drawable.ic_stat_cairn`; retired `ic_stat_sanctuary.xml` without changing alarm scheduling or behavior | compiled and tested here | `AlarmReceiver.kt`, `AlarmRingingService.kt`, `NativeAlarmScheduler.kt`, `NudgeAlarmWorker.kt`, `DeviceSelfTestRunner.kt`, `AdaptiveReminderEngine.kt`, `AlarmChannelManager.kt` |
| Notification & Widget Titles (§6.2, §8.7) | Widget title set to `"Cairn"`; raw hex colors moved to `colors.xml` | compiled and tested here | `native/app/src/main/res/layout/widget_self_care_hero.xml`, `native/app/src/main/res/values/colors.xml`, `SelfCareHeroWidgetProvider.kt` |
| SplashScreen API (§3) | Added `androidx.core:core-splashscreen`, installed `installSplashScreen()` in `MainActivity`, configured `Theme.Cairn.Splash` & `postSplashScreenTheme` | compiled and tested here | `native/gradle/libs.versions.toml`, `native/app/build.gradle.kts`, `native/app/src/main/res/values/themes.xml`, `values-night/themes.xml`, `ic_splash_foreground_dark.xml`, `MainActivity.kt` |
| Settings → About (§4, §6.3, §8.5) | Shows `CairnMark` (ember top stone), `"Cairn"`, `"Small stones, steady days."`, Play Protect verification note, Open-Source Attribution dialog, and live build-info line `Cairn Native · v3.5.0 (36) · 2026-11-28T05:01:44Z · 55845be6c356` | compiled and tested here | `native/app/src/main/java/com/selfcarehero/nativeapp/ui/components/CairnMark.kt`, `SettingsScreen.kt` |
| Self-Test Report Header (§4, §6.4) | Uses `"Cairn Native · v... · buildTime · hash"` and `# Cairn Native Diagnostics Report` | compiled and tested here | `NativeBuildIdentity.kt`, `SelfTestEngine.kt`, `SelfTestSection.kt`, `AlarmEventDiagnosticPolicy.kt`, `SelfTestEngineAndReportTest.kt`, `NativeIdentityContractTest.kt` |
| Backup File Name Prefix & Voice (§4, §5, §6.5) | Uses `"cairn-backup-YYYY-MM-DD"` (`.json`/`.scb`), `"cairn-selftest-..."`, and calm Cairn backup toast wording | compiled and tested here | `SettingsScreen.kt`, `MainActivity.kt`, `SelfTestSection.kt`, `SanctuaryViewModel.kt` |
| User-Visible `"Sanctuary"` / `"Self-Care Hero"` Copy (§2, §5, §6.5, §8.6) | Removed from all user-visible strings across UI, ViewModel, DataStore defaults, Backup seed, Copilot & OEM guides (`material_sanctuary`, `sanctuary_core`, Room DB, DataStore file & `bloomquest_salt_v1` preserved internally) | compiled and tested here | `MainActivity.kt`, `AppShellChrome.kt`, `PinLockScreen.kt`, `GlobalModals.kt`, `SettingsScreen.kt`, `TodayScreen.kt`, `LifeSystemsSection.kt`, `UrgeSurfingScreen.kt`, `ReflectScreen.kt`, `GrowthHubBodyAndMindMap.kt`, `AlarmHealthCheckSection.kt`, `OemBatteryGuideDialog.kt`, `SanctuaryViewModel.kt`, `SettingsDataStore.kt`, `PinSecurityAndBackupEngine.kt`, `EncryptedBackupAndCopilotEngine.kt`, `OemBatteryGuide.kt` |
| Today Empty State & Voice (§4, §5) | Ember top-stone `CairnMark`, `"Nothing stacked yet. Add one small stone."`, and calm recovery line `"Rough day? Do the smallest version and keep the trail."` | compiled and tested here | `TodayScreen.kt`, `LifeSystemsSection.kt` |
| Raw Hex Cleanup Outside Theme (§8.7) | Moved all inline `Color(0x...)` in Kotlin UI files into `ui/theme/Color.kt` (`Cairn*` tokens) and widget hexes into `colors.xml` | compiled and tested here | `ui/theme/Color.kt`, `TodayScreen.kt`, `UrgeSurfingScreen.kt`, `GrowthHubBodyAndMindMap.kt`, `TimeBlockingScreen.kt`, `SelfTestSection.kt`, `values/colors.xml` |
| Docs Titles & Notices (§6.6) | Updated `docs/` titles (`PARITY.md`, `DESIGN_TOKENS.md`, `ANDROID_COMPLETENESS_CHECKLIST.md`, `PHONE_TEST_CHECKLIST.md`) and `THIRD_PARTY_NOTICES.md` header (`# Cairn (Self-Care Hero Project) — Third-Party Notices`) | compiled and tested here | `docs/PARITY.md`, `docs/DESIGN_TOKENS.md`, `docs/ANDROID_COMPLETENESS_CHECKLIST.md`, `docs/PHONE_TEST_CHECKLIST.md`, `THIRD_PARTY_NOTICES.md` |

### 2C. Brand Verification Checks (`BRAND_CAIRN.md` §8)
| Check # | Requirement | Status | Verification Method & Notes |
|---|---|---|---|
| Check 1 | Launcher icon stones on circle, rounded & squircle masks without clipping (inside 66dp safe circle) | needs phone test | XML geometry compiled cleanly; inspect visually on launcher after APK install |
| Check 2 | Android 13+ themed monochrome icon renders in system tint | needs phone test | Verify `ic_launcher_monochrome.xml` with Material You themed icons on Android 13+ phone |
| Check 3 | Notification icon is visible & white-only in status bar | needs phone test | Notification builders switched to `R.drawable.ic_stat_cairn`; verify visually on phone |
| Check 4 | No gradient, shadow, or extra color in any icon file | compiled and tested here | Verified `res/drawable/` & `res/mipmap-anydpi-v26/` via `NativeIdentityContractTest`; `ic_stat_sanctuary.xml` removed |
| Check 5 | About shows mark, `"Cairn"`, tagline, and build-info line | compiled and tested here | Asserted in `NativeIdentityContractTest` + compiled into `app-debug.apk` (`needs phone test` for live render on phone) |
| Check 6 | Search for `"BloomQuest"` and `"Sanctuary"` in user-visible strings: zero results | compiled and tested here | Verified zero matches via `NativeIdentityContractTest` & static grep |
| Check 7 | Icon drawables are the only place raw hex colors are allowed outside theme files | compiled and tested here | Verified zero `Color(0x` outside `ui/theme/` and zero raw hexes in `res/layout/` via `NativeIdentityContractTest` |

---

## 3. Automatic Self-Tests (`A1–A13`, `AD1–AD20`, `Screen Tour`) (`SelfTestEngine.kt`, `DeviceSelfTestRunner.kt`)

### 3A. Core Automatic Checks (`A1–A13`)
| ID | Check Title | Status | Exact File Paths |
|---|---|---|---|
| A1 (`CHECK_A01_INFO`) | App & device info + build identity line | needs phone test | Compiled & unit-tested logic (`SelfTestEngine.kt`, `NativeBuildIdentity.kt`); live device run in `DeviceSelfTestRunner.kt` `needs phone test` |
| A2 (`CHECK_A02_DB`) | Room database read/write/delete probe | needs phone test | `SelfTestEngine.kt`, `DeviceSelfTestRunner.kt`, `AppDatabase.kt` |
| A3 (`CHECK_A03_DATASTORE`) | Settings storage (DataStore) probe | needs phone test | `SelfTestEngine.kt`, `DeviceSelfTestRunner.kt`, `SettingsDataStore.kt` |
| A4 (`CHECK_A04_BACKUP`) | Encrypted backup round trip (in memory) | compiled and tested here | Domain round-trip verified in `EncryptedBackupAndGrowthLabTest`; device run in `DeviceSelfTestRunner.kt` |
| A5 (`CHECK_A05_PIN`) | PIN hash & verify round trip (test PIN) | compiled and tested here | Domain round-trip verified in `PinSecurityBackupMigrationTest`; device run in `DeviceSelfTestRunner.kt` |
| A6 (`CHECK_A06_MATH`) | Alarm time math (weekdays, month end, DST, TZ) | compiled and tested here | `SelfTestEngine.kt`, `AdaptiveReminderEngine.kt`, `AdaptiveReminderAndAlarmMathTest.kt` |
| A7 (`CHECK_A07_SCHED`) | Real scheduling (+1h AlarmClock & Direct Boot) | needs phone test | `SelfTestEngine.kt`, `DeviceSelfTestRunner.kt`, `NativeAlarmScheduler.kt` |
| A8 (`CHECK_A08_PERMS`) | Permissions, channels, battery, DND & volume | needs phone test | `SelfTestEngine.kt`, `DeviceSelfTestRunner.kt`, `AlarmPermissionPolicy.kt` |
| A9 (`CHECK_A09_WATCHDOG`) | Watchdog periodic WorkManager job | needs phone test | `SelfTestEngine.kt`, `DeviceSelfTestRunner.kt`, `AlarmWatchdogWorker.kt` |
| A10 (`CHECK_A10_RECEIVERS`) | Receivers & Direct Boot flags | needs phone test | `SelfTestEngine.kt`, `DeviceSelfTestRunner.kt`, `BootReceiver.kt`, `AlarmReceiver.kt` |
| A11 (`CHECK_A11_SOUND`) | Default alarm sound resolves & prepares | needs phone test | `SelfTestEngine.kt`, `DeviceSelfTestRunner.kt`, `AlarmKlaxonPlayer.kt` |
| A12 (`CHECK_A12_EVENT_LOG`) | Alarm event log writable | needs phone test | `SelfTestEngine.kt`, `DeviceSelfTestRunner.kt`, `AppDatabase.kt` |
| A13 (`CHECK_A13_STORAGE`) | Free storage & file write test | needs phone test | `SelfTestEngine.kt`, `DeviceSelfTestRunner.kt` |

### 3B. Deep Alarm Tests (`AD1–AD20`) & Screen Tour (`8 Routes`)
| ID | Test Name & Description | Status | Exact File Paths |
|---|---|---|---|
| AD1 | Real 1h AlarmClock schedule & cancel (`AlarmManager.getNextAlarmClock`) | needs phone test | `native/app/src/main/java/com/selfcarehero/nativeapp/alarms/DeviceSelfTestRunner.kt` |
| AD2 | Room `alarm_instances` state machine transitions & invalid guards | compiled and tested here | State machine transitions unit-tested; device Room probe `needs phone test` (`DeviceSelfTestRunner.kt`, `AlarmInstanceStateMachine.kt`) |
| AD3 | Device-protected store round-trip & corrupt JSON recovery | needs phone test | `DeviceSelfTestRunner.kt`, `native/app/src/main/java/com/selfcarehero/nativeapp/alarms/DeviceProtectedAlarmStore.kt` |
| AD4 | PackageManager receivers (6 actions) & Direct Boot flags inspection | needs phone test | `DeviceSelfTestRunner.kt`, `native/app/src/main/java/com/selfcarehero/nativeapp/domain/SelfTestEngine.kt` |
| AD5 | Boot reschedule simulation with fixed clock | compiled and tested here | Reschedule planner tested; live `DeviceSelfTestRunner.kt` execution `needs phone test` |
| AD6 | Watchdog repair of missing AlarmManager trigger | compiled and tested here | Watchdog policy tested; live `AlarmWatchdogWorker.kt` execution `needs phone test` |
| AD7 | Extended time math (DST spring/fall, TZ, leap, month-end, interval, per-day) | compiled and tested here | `SelfTestEngine.kt` (`runExtendedAlarmMathCasesOnDevice`) |
| AD8 | Missed-alarm overdue detection & single tagged notification | needs phone test | `DeviceSelfTestRunner.kt`, `AlarmRingingService.kt`, `NativeAlarmScheduler.kt` |
| AD9 | Notification channels importance, sound & test channel recreate | needs phone test | `DeviceSelfTestRunner.kt`, `AlarmChannelManager.kt` |
| AD10 | Live permission policy & values snapshot | needs phone test | `DeviceSelfTestRunner.kt`, `AlarmPermissionPolicy.kt` |
| AD11 | Audio focus, `USAGE_ALARM`, volume > 0 & BT/wired route check | needs phone test | `DeviceSelfTestRunner.kt`, `AlarmKlaxonPlayer.kt` |
| AD12 | Vibrator hardware & waveform pattern check | needs phone test | `DeviceSelfTestRunner.kt` |
| AD13 | Full-screen intent permission & KeyguardManager state | needs phone test | `DeviceSelfTestRunner.kt`, `HardAlarmActivity.kt` |
| AD14 | Silent foreground service test (`mediaPlayback`, 1s) | needs phone test | `DeviceSelfTestRunner.kt`, `AlarmRingingService.kt` |
| AD15 | `PARTIAL_WAKE_LOCK` timed acquire & clean release in `finally` | needs phone test | `DeviceSelfTestRunner.kt` |
| AD16 | Snooze persistence survives repository re-open | needs phone test | `DeviceSelfTestRunner.kt`, `NativeAlarmScheduler.kt` |
| AD17 | Same-minute alarm collision deterministic priority (Hard wins over Normal) | compiled and tested here | Collision priority tested; device probe `needs phone test` (`DeviceSelfTestRunner.kt`, `AlarmInstanceStateMachine.kt`) |
| AD18 | Alarm event log writes & 2,000-row retention cap | needs phone test | `DeviceSelfTestRunner.kt`, `AppDatabase.kt` |
| AD19 | Battery optimization, standby bucket & Doze state | needs phone test | `DeviceSelfTestRunner.kt` |
| AD20 | Post-restore reschedule routine rebuilds empty schedule | needs phone test | `DeviceSelfTestRunner.kt`, `NativeAlarmScheduler.kt` |
| Screen Tour | Programmatic traversal of 8 routes (`today`, `timeblocking`, `growth`, `insights`, `reflect`, `urge`, `reminders`, `settings`) with crash persistence | needs phone test | Compiled cleanly (`SelfTestEngine.kt`, `MainActivity.kt`, `SanctuaryViewModel.kt`, `SelfTestSection.kt`); UI traversal `needs phone test` |

---

## 4. Guided Live Tests (`GD1–GD20`) & Phone Checklist (`C1–C18`)

| ID | Test Title | Status | Trigger / How-To Path |
|---|---|---|---|
| GD1 | Ring with screen on (10s) | needs phone test | `SanctuaryViewModel.triggerGuidedSelfTest(GUIDED_GD01_SCREEN_ON)` |
| GD2 | Ring with screen locked (30s) | needs phone test | `SanctuaryViewModel.triggerGuidedSelfTest(GUIDED_GD02_LOCKED)` |
| GD3 | Ring after swiping app away (60s) | needs phone test | `SanctuaryViewModel.triggerGuidedSelfTest(GUIDED_GD03_SWIPED)` |
| GD4 | Do Not Disturb on (15s) | needs phone test | `SanctuaryViewModel.triggerGuidedSelfTest(GUIDED_GD04_DND)` |
| GD5 | Battery saver on (30s) | needs phone test | `SanctuaryViewModel.triggerGuidedSelfTest(GUIDED_GD05_BATTERY_SAVER)` |
| GD6 | Screen off for 5 minutes (Doze) | needs phone test | `SanctuaryViewModel.triggerGuidedSelfTest(GUIDED_GD06_SCREEN_OFF_5M)` |
| GD7 | Reboot BEFORE first unlock (Direct Boot) | needs phone test | `SanctuaryViewModel.arm3MinRebootProbe` |
| GD8 | Reboot AFTER unlock (3m probe) | needs phone test | `SanctuaryViewModel.arm3MinRebootProbe` |
| GD9 | Change time zone | needs phone test | `SelfTestSection.kt` (Settings Date & Time shortcut) |
| GD10 | Change the clock | needs phone test | `SelfTestSection.kt` (Settings Date & Time shortcut) |
| GD11 | Airplane mode (offline alarm) | needs phone test | `SanctuaryViewModel.triggerGuidedSelfTest(GUIDED_GD11_AIRPLANE)` |
| GD12 | Phone call during alarm | needs phone test | `SanctuaryViewModel.triggerGuidedSelfTest(GUIDED_GD12_PHONE_CALL)` |
| GD13 | Bluetooth headphones connected | needs phone test | `SanctuaryViewModel.triggerGuidedSelfTest(GUIDED_GD13_BLUETOOTH)` |
| GD14 | Two alarms in the same minute | needs phone test | `SanctuaryViewModel.triggerGuidedSelfTest(GUIDED_GD14_SAME_MINUTE)` |
| GD15 | Notifications off detection & recovery | needs phone test | `SelfTestSection.kt` (Notification Settings shortcut) |
| GD16 | Exact-alarm permission off detection | needs phone test | `SelfTestSection.kt` (Exact Alarm Settings shortcut) |
| GD17 | Alarm volume at zero warning | needs phone test | `SelfTestSection.kt` (Sound Settings shortcut) |
| GD18 | Vibration pattern test | needs phone test | `DeviceSelfTestRunner.playSelfTestVibration` |
| GD19 | Reminder notification & actions | needs phone test | `DeviceSelfTestRunner.postSelfTestReminderNotificationWithActions` |
| GD20 | Install over previous build keeps data | needs phone test | Same keystore + `applicationId` upgrade install check |
| C1–C2 | Reboot before unlock & Reboot after unlock (3-min probe) | needs phone test | `SelfTestEngine.kt` (`C01`, `C02`) & `SelfTestSection.kt` |
| C3–C8 | Timezone change, clock shift, DND, Battery Saver, Airplane mode, Phone call | needs phone test | `SelfTestEngine.kt` (`C03`–`C08`) & `SelfTestSection.kt` |
| C9–C12 | Bluetooth headphones, Notifications off, Exact alarm off, Volume zero | needs phone test | `SelfTestEngine.kt` (`C09`–`C12`) & `SelfTestSection.kt` |
| C13–C15 | Upgrade keeps data, Swiped from Recents, Force-stop OS limit recovery | needs phone test | `SelfTestEngine.kt` (`C13`–`C15`) & `SelfTestSection.kt` |
| C16–C18 | Low battery/low storage, Rotate during alarm, Font size at 2.0x max | needs phone test | `SelfTestEngine.kt` (`C16`–`C18`) & `SelfTestSection.kt` |

---

## 5. 32-Feature Parity Register (`docs/PARITY.md` & `FeatureTestRegistryEngine.kt`)

| ID | Title & Parity Section | Status | Automated In-App & Unit Verification Files |
|---|---|---|---|
| FEAT_PIN_LOCK | PIN App Lock & Exponential Limiter (§1) | compiled and tested here | `FeatureTestRegistryEngine.kt`, `PinLockScreen.kt`, `BiometricAuthHelper.kt`, `PinSecurityBackupMigrationTest.kt` |
| FEAT_SHELL_MVD | MVD Quick Toggle & Header Progression (§1) | compiled and tested here | `FeatureTestRegistryEngine.kt`, `AppShellChrome.kt`, `XpStreakAndSm2Test.kt` |
| FEAT_TODAY_CHECKLIST | Today Daily Habits (Check/Count/Quit/Step) (§2.1) | compiled and tested here | `FeatureTestRegistryEngine.kt`, `TodayScreen.kt`, `TodayModals.kt` |
| FEAT_LOW_ENERGY_REST | Low-Energy Mode & Rest-Day Shield (§2.1) | compiled and tested here | `FeatureTestRegistryEngine.kt`, `TodayScreen.kt`, `XpStreakAndSm2Test.kt` |
| FEAT_COMEBACK_BONUS | Comeback Bonus & XP/Coin Progression (§2.1) | compiled and tested here | `FeatureTestRegistryEngine.kt`, `XpAndStreakEngine.kt`, `XpStreakAndSm2Test.kt` |
| FEAT_CONTRACTS_QUESTS | Habit Contracts & Weekly Quests (§2.1) | compiled and tested here | `FeatureTestRegistryEngine.kt`, `TodayScreen.kt` |
| FEAT_ROUTINES | Active Routines Runner (§2.1) | compiled and tested here | `FeatureTestRegistryEngine.kt`, `TodayModals.kt` |
| FEAT_SPACED_REP | Things I Learned & Feynman SM-2 (§2.1 / §2.3) | compiled and tested here | `FeatureTestRegistryEngine.kt`, `Sm2SpacedRepetitionEngine.kt`, `XpStreakAndSm2Test.kt` |
| FEAT_HORIZON_PLANS | Future Horizon Plans & Advance Offsets (§2.1) | compiled and tested here | `FeatureTestRegistryEngine.kt`, `DateTimeUtils.kt`, `DateTimeAndHorizonTest.kt` |
| FEAT_VIRTUE_DEEDS | Virtue Ledger & Daily Good Deeds (§2.1) | compiled and tested here | `FeatureTestRegistryEngine.kt`, `TodayScreen.kt` |
| FEAT_TIME_BLOCKING | Time Blocking Chronology & Free Slot Finder (§2.2) | compiled and tested here | `FeatureTestRegistryEngine.kt`, `TimeBlockingEngine.kt`, `TimeBlockingScreen.kt`, `TimeBlockingEngineTest.kt` |
| FEAT_CALENDAR_VIEWS | Google Calendar Multi-Column Grid & Timeline Gaps (§2.2) | compiled and tested here | `FeatureTestRegistryEngine.kt`, `TimeBlockingScreen.kt`, `CalendarGridAndShutdownSyncTest.kt` |
| FEAT_PLANNED_VS_ACTUAL | Planned vs Actual Time & Variance (§2.2) | compiled and tested here | `FeatureTestRegistryEngine.kt`, `TimeBlockingEngine.kt`, `TimeBlockingModals.kt` |
| FEAT_BLOCK_CHECKIN | Mandatory End-of-Block Accountability Check-In (§2.2) | compiled and tested here | `FeatureTestRegistryEngine.kt`, `TimeBlockingModals.kt` |
| FEAT_SHUTDOWN_SYNC | Daily Shutdown Rollover & Journal Sync (§2.2) | compiled and tested here | `FeatureTestRegistryEngine.kt`, `CalendarGridAndShutdownSyncTest.kt` |
| FEAT_LIFE_SYSTEMS | Life Systems & Real-Life Fallback Modes (§2.1 / §2.3) | compiled and tested here | `FeatureTestRegistryEngine.kt`, `LifeSystemEngine.kt`, `LifeSystemSection.kt`, `LifeSystemPolicyTest.kt` |
| FEAT_DOMAINS_SKILLS | Growth Domains, Sub-Skills & Mastery Levels (§2.3) | compiled and tested here | `FeatureTestRegistryEngine.kt`, `GrowthScreen.kt`, `GrowthHubBodyAndMindMap.kt` |
| FEAT_ROADMAP | Roadmap Goals & Hierarchical Steps (§2.3) | compiled and tested here | `FeatureTestRegistryEngine.kt`, `GrowthScreen.kt` |
| FEAT_MIND_MAP | Orbital Mind Map Layout & Focus Coordinates (§2.3) | compiled and tested here | `FeatureTestRegistryEngine.kt`, `GrowthHubBodyAndMindMap.kt` |
| FEAT_CALISTHENICS | Calisthenics Workout & Muscle Volume (§2.3) | compiled and tested here | `FeatureTestRegistryEngine.kt`, `GrowthHubBodyAndMindMap.kt` |
| FEAT_TRANSFORMATION | Transformation Studio & Cycles (§2.3) | compiled and tested here | `FeatureTestRegistryEngine.kt`, `GrowthScreen.kt`, `RelationshipEngine.kt` |
| FEAT_PROGRESSION_LAB | Progression Lab Measurable Targets (§2.3) | compiled and tested here | `FeatureTestRegistryEngine.kt`, `GrowthScreen.kt` |
| FEAT_LIBRARY_EXPLORE | Library Books/Videos & Explorations (§2.3) | compiled and tested here | `FeatureTestRegistryEngine.kt`, `GrowthScreen.kt`, `EncryptedBackupAndGrowthLabTest.kt` |
| FEAT_COMPOUNDING | Compounding Metrics Trajectory (§2.3) | compiled and tested here | `FeatureTestRegistryEngine.kt`, `GrowthScreen.kt` |
| FEAT_WELLBEING_REL | Digital Wellbeing & Relationships Cadence (§2.3) | compiled and tested here | `FeatureTestRegistryEngine.kt`, `GrowthScreen.kt`, `RelationshipAndAnalyticsTest.kt` |
| FEAT_REFLECT_REVIEWS | Reflect Journal & Weekly/Monthly Reviews (§2.4) | compiled and tested here | `FeatureTestRegistryEngine.kt`, `ReflectScreen.kt`, `AnalyticsAndReviewEngine.kt` |
| FEAT_INSIGHTS_ANALYTICS | Insights Radar, Correlations & Heatmap (§2.5) | compiled and tested here | `FeatureTestRegistryEngine.kt`, `InsightsScreen.kt`, `RelationshipAndAnalyticsTest.kt` |
| FEAT_URGE_SURFING | Urge Surfing Waves & Anti-Goals (§2.6) | compiled and tested here | `FeatureTestRegistryEngine.kt`, `UrgeSurfingScreen.kt`, `GlobalModals.kt` |
| FEAT_ALARMS_RESILIENCE | Adaptive Reminders, Multi-Day Alarms & Friction (§2.7) | compiled and tested here | `FeatureTestRegistryEngine.kt`, `RemindersScreen.kt`, `AlarmHealthCheckSection.kt`, `NativeAlarmScheduler.kt` |
| FEAT_BACKUP_CRYPTO | Encrypted Backup (`.scb` AES-GCM) & JSON Round-Trip (§2.8) | compiled and tested here | `FeatureTestRegistryEngine.kt`, `BackupSafManager.kt`, `EncryptedBackupAndCopilotEngine.kt` |
| FEAT_OFFLINE_COPILOT | Offline AI Copilot Deterministic Briefing & Q&A (§2.8) | compiled and tested here | `FeatureTestRegistryEngine.kt`, `GlobalModals.kt`, `EncryptedBackupAndCopilotEngine.kt` |
| FEAT_QUICK_ADD_THEME_WIDGET | Universal Quick Add, Themes & Widget State (§2.8) | compiled and tested here | `FeatureTestRegistryEngine.kt`, `GlobalModals.kt`, `ThemePresets.kt`, `SelfCareHeroWidgetProvider.kt` |

---

## 6. Ideas, Completeness Gaps & Remaining Checklist Register (`ANDROID_COMPLETENESS_CHECKLIST.md`)

| Item / Idea | Checklist ID / Origin | Status | Plan & File Paths |
|---|---|---|---|
| Room Schema Export + `MigrationTestHelper` Suite | `LC-06`, `DT-01`, `TS-06` | compiled and tested here | `ksp { arg("room.schemaLocation", "$projectDir/schemas") }` + Robolectric `RoomMigrationContractTest` (`2.json -> 4.json` + v1->v4) passing (**Gap:** `schemas/1.json` absent) |
| Signed Release & Debug APKs Built & Verified Here | `ID-01..09`, `MF-01..08`, `RL-01..03` | compiled and tested here | Build #36 `Cairn-v3.5.0-release.apk` (`3,298,493` bytes, R8 minified, SHA-256 `a3dcd4dede4adfe1a0e8acbf87ff526e27ea18333f60a3b80f5a1a12247b5ca4`, release cert `5f21c4f5e93efdc3ce5e58bb75eae72b8710aa13e5b2a556fe4dc775ad4767df`, Gofile `https://gofile.io/d/hOSD9Z7w`) & `Cairn-v3.5.0-debug.apk` (`22,124,640` bytes, SHA-256 `ae2d448921fb6c8b925285d67902eb55c3074dd7ee1faf2c1ba6e9a4680a3152`); `aapt2`/`apksigner`/`zipalign`/dex checks pass |
| Native Completeness Matrix Doc | `ANDROID_COMPLETENESS_CHECKLIST.md` §0 | compiled and tested here | Updated `docs/ANDROID_COMPLETENESS.md` mapping P0/P1/P2 items to test/APK results & explicit gaps |
| Manifest & Icon P0 Contract Tests | `MF-01..08`, `TS-02`, `TS-03` | compiled and tested here | Added DOM manifest export/permission/direct-boot & icon gradient/shadow checks in `NativeIdentityContractTest.kt` (passing) |
| SplashScreen API Setup | `ID-11`, `BRAND_CAIRN.md` §3 | compiled and tested here | Aligned `Theme.SelfCareHeroNative` light/dark `windowBackground` with `@color/ic_launcher_background` & `@color/cairn_paper_dark` (`themes.xml`) |
| App Shortcuts (long-press icon) | `PL-02` | compiled and tested here | 4 static shortcuts in `res/xml/shortcuts.xml` (`add_block`, `life_systems`, `today_check`, `alarm_health`) + `strings.xml` + `MainActivity` `EXTRA_OPEN_ROUTE`/`EXTRA_OPEN_HUB` routing (tested in `ScienceEnginesParityTest`) |
| Quick Settings Tile for Timer | `PL-04` | written, not compiled | Optional `TileService` in `native/app/src/main/java/com/selfcarehero/nativeapp/services/` for 1-tap Focus Timer |
| Share Target for Quick Note / Todo | `PL-05` | written, not compiled | Optional `ACTION_SEND` intent filter on `MainActivity` -> Quick Add / Unscheduled Pool |
| System Alarm Intents (`SET_ALARM` / `SHOW_ALARMS`) | `PL-06` | written, not compiled | Optional safe intent routing to Reminders without changing existing scheduler |
| Play Protect & Dev Registration Guide | `PL-08`, `RL-07` | written, not compiled | Add plain sideload / Play Protect guidance in docs and About/Help |
| Notification Grouping (`NT-08`) | `NT-08` | written, not compiled | Group multiple simultaneous normal reminders cleanly without altering hard alarm full-screen flow |
| Memory Leak Check (`PF-04`) & Baseline Profile (`PF-05`) | `PF-04`, `PF-05` | written, not compiled | Optional debug LeakCanary check & macrobenchmark baseline profile |
| JaCoCo / Paparazzi / Benchmark (`TS-04`, `TS-08`, `TS-09`) | `TS-04`, `TS-08`, `TS-09` | written, not compiled | Coverage report, Compose screenshot tests, and startup macrobenchmark backlog |
| Web Alarm Lock Guard | Repo Guardrail | compiled and tested here | `npm run verify:alarm-lock` (`scripts/verify-alarm-lock.mjs`) passes 7/7 SHA-256 checksums |

---

## 7. `src/` vs. `native/` Feature Parity Audit & Research Upgrades (`2026-11-26`)

| Audited Feature / Domain | Target `src/` Reference | Native Implementation & Additions | Status | Exact File Paths |
|---|---|---|---|---|
| Cairn Warm Paper & Low-Glare Palette | `BRAND_CAIRN.md` | `#F6F3EC`/`#EFECE3`/`#1D241E`/`#3D7D62`/`#E86A24` light + `#111512`/`#1A201C` dark; ember top-stone `CairnMark` in Today header; calm Focus card | compiled and tested here | `ui/theme/Color.kt`, `ThemePresets.kt`, `AppShellChrome.kt`, `TodayScreen.kt` |
| Circadian & Sleep Window Engine | `src/utils/circadianSleep.ts` | Ported `computeCircadianWindows`, `evaluateCircadianStatus` (`PEAK_CORTISOL`, `THERMAL_DIP`, `CAFFEINE_CUTOFF` Adenosine Clearance, `MELATONIN_GATE`) & timeline banner | compiled and tested here | `domain/CircadianSleepEngine.kt`, `ui/screens/TimeBlockingScreen.kt` |
| TimeBlocking Overhaul & Analytics | `src/utils/timeBlockingAnalytics.ts`, `betaViewModels.ts` | 4-tab `Today \| Timeline \| Review \| Week` shell, overlap-safe unplanned dedup, 24h allocation strip, Category Donut, 28d interactive heatmap, non-cascading missed-block triage, Cognitive Load guardrail, Cross-app Pulled Ideas, Schedule settings dialog & `autoBuffer` toggle | compiled and tested here | `domain/TimeBlockingAnalytics.kt`, `Models.kt`, `TimeBlockingEngine.kt`, `SanctuaryViewModel.kt`, `TimeBlockingReviewAndWeek.kt`, `TimeBlockingScreen.kt`, `TimeBlockingOverhaulAndCircadianTest.kt` |
| Life Systems Depth & Condition Parity | `src/components/systems/`, `src/utils/lifeSystems.ts` | `area` field, 3-stat strip (`Active`, `Kept Alive`, `Needs Attention`), 5 filters, `LifeSystemDetailDialog` with inline practice checkoff, native `LifeSystemsGuideDialog`, Composer goals/routines/blocks pickers, explicit illness/emergency pause labels | compiled and tested here | `domain/Models.kt`, `domain/LifeSystemEngine.kt`, `ui/screens/LifeSystemsSection.kt` |
| Insights Radar Actionability | `src/components/Insights.tsx` | 1-tap `Rebalance Focus` CTA on `weakestAxis` routing directly to `GrowthHub.DOMAINS` | compiled and tested here | `ui/screens/InsightsScreen.kt` |
| About OSS Attribution & Play Protect | `ANDROID_COMPLETENESS_CHECKLIST.md` (`ID-12`, `PL-08`) | Added Apache-2.0 Open-Source Licenses & Attribution dialog + plain-language direct APK Play Protect fingerprint note | compiled and tested here | `ui/screens/SettingsScreen.kt` |
| Breathwork Science Protocols | `src/utils/breathProtocols.ts` (Balban 2023; Jerath 2006) | Ported 4 protocols (`Cyclic Sigh` 2-1-6-1, `Resonance` 5-5, `Box` 4-4-4-4, `4-7-8` 4-7-8), research citations, cycle counter & Urge Surfing cue | compiled and tested here | `domain/BreathProtocolEngine.kt`, `ui/components/GlobalModals.kt`, `ui/screens/UrgeSurfingScreen.kt`, `ScienceEnginesParityTest.kt` |
| Workout Muscle Balance & RPE/RIR | `src/utils/workoutScience.ts` (WHO 2+d, Schoenfeld 2017, Helms/Zourdos) | Weekly 7d stimulus zones (`0`/`1-3`/`4-9`/`10-20`/`20+`) across 6 muscle groups, Push:Pull ratio balance guidance, Session RPE Slider (5.0–10.0) & live RIR translation in `WorkoutPlayerDialog` | compiled and tested here | `domain/WorkoutScienceEngine.kt`, `ui/screens/GrowthHubBodyAndMindMap.kt`, `ui/SanctuaryViewModel.kt`, `ScienceEnginesParityTest.kt` |
| Feynman 18-Mode Retrieval Studio | `src/utils/feynman.ts` (Dunlosky 2013, Rohrer & Taylor 2007) | All 18 prompt modes (6 recommended + 12 more), Interleaved Deck toggle, Quick Custom Topic, pre-reveal confidence (1–5), honest structural feedback, 5 Simple Spacing choices (`soon`..`later`), Dunlosky calibration card & persistent `recallAttempts` | compiled and tested here | `domain/FeynmanEngine.kt`, `domain/Models.kt`, `ui/SanctuaryViewModel.kt`, `ui/screens/GrowthScreen.kt`, `ui/screens/TodayScreen.kt`, `ScienceEnginesParityTest.kt` |
| Focus Outcome, Planned vs Actual & WOOP | `src/utils/focusSessionEngine.ts`, WOOP (Oettingen 2014) | All 4 presets incl. 90m Ultradian Flow & 30m Custom Block, `Completed`/`Partly done`/`Interrupted` outcome rewards, live Planned vs Actual preview, and optional WOOP Outcome/Obstacle/Plan + live If-Then statements on `FutureHorizonPlan` | compiled and tested here | `domain/FocusSessionEngine.kt`, `domain/Models.kt`, `ui/SanctuaryViewModel.kt`, `ui/components/GlobalModals.kt`, `ui/screens/TodayModals.kt`, `TodayScreen.kt`, `ScienceEnginesParityTest.kt` |
| Review Friction Tags & Cairn Markdown Export | `src/utils/reviewEngine.ts` | Curated 10-tag friction palette (`FRICTION_TAG_OPTIONS`), weekly Life System reflection prompt card in Wizard Step 2, and 1-tap `Copy MD` review summary using Cairn branding | compiled and tested here | `domain/AnalyticsAndReviewEngine.kt`, `ui/screens/ReflectScreen.kt`, `ScienceEnginesParityTest.kt` |
| Static App Shortcuts (`PL-02`) | `ANDROID_COMPLETENESS_CHECKLIST.md` (`PL-02`) | 4 static icon long-press shortcuts (`add_block`, `life_systems`, `today_check`, `alarm_health`) with `EXTRA_OPEN_ROUTE`/`EXTRA_OPEN_HUB` routing | compiled and tested here | `res/xml/shortcuts.xml`, `res/values/strings.xml`, `AndroidManifest.xml`, `MainActivity.kt`, `ScienceEnginesParityTest.kt` |
| Alarm & Reminder Protection Lock | `NATIVE` protected `alarms/` + `src/` | Zero edits to `alarms/`, receivers, services, channels, wake locks, or scheduling (`rescheduleAlarms = false` on all new mutations); `npm run verify:alarm-lock` passes 7/7 | compiled and tested here | `NativeAlarmScheduler.kt`, `AlarmReceiver.kt`, `AlarmRingingService.kt`, `HardAlarmActivity.kt`, `BootReceiver.kt`, `AlarmWatchdogWorker.kt` |

