# FEATURE_AND_IDEA_LEDGER.md: Cairn Native Features, Ideas, Alarms, Tests & Brand Ledger

Last Updated: 2026-11-25 (Turn A: Docs + Cairn XML/SVG Brand Assets)  
Target Visible App Name: **Cairn** (`Tagline: Small stones, steady days.`)  
Working Repo / Project Name: Self-Care Hero (`native/` Kotlin + Jetpack Compose)  
Gradle Namespace (Locked): `com.selfcarehero.nativeapp`  
Current Application ID: `com.aistudio.selfcarehero.kzpvqw.native`  
Recommended Application ID (Pending User Decision before first phone install): `io.github.mobinis.cairn`  
Build Environment Note: No JDK (`java` / `JAVA_HOME`) or Android SDK (`ANDROID_HOME`) is installed in this container, so all `native/` code and XML assets are `"written, not compiled"` here.  
Allowed Status Labels: `"written, not compiled"`, `"compiled and tested here"`, `"needs phone test"`

---

## 1. Application ID & Hardcoded ID / Lock Audit (`BRAND_CAIRN.md` §2 & §7)

| Item | Current Value | Target / Decision | Status | Exact File Paths & Lines |
|---|---|---|---|---|
| `applicationId` (Gradle) | `com.aistudio.selfcarehero.kzpvqw.native` | Switch to `io.github.mobinis.cairn` before first real phone install (or document risk if user keeps old ID) | written, not compiled | `native/app/build.gradle.kts` (line 39) |
| `applicationId` (Unit Test) | `"com.aistudio.selfcarehero.kzpvqw.native"` | Update when `applicationId` changes | written, not compiled | `native/app/src/test/java/com/selfcarehero/nativeapp/SkeletonSanityTest.kt` (line 10) |
| `applicationId` (Checklist Doc) | Mentions `com.aistudio.selfcarehero.kzpvqw.native` | Update doc reference when `applicationId` changes | written, not compiled | `docs/PHONE_TEST_CHECKLIST.md` (line 6) |
| Gradle `namespace` | `com.selfcarehero.nativeapp` | **LOCKED:** Keep `com.selfcarehero.nativeapp` (`BRAND_CAIRN.md` §2, §7) | written, not compiled | `native/app/build.gradle.kts` (line 35) |
| Room Database File | `selfcare_hero_sanctuary.db` (+ selftest `selfcare_hero_selftest_ns.db`) | **LOCKED:** Never rename (prevents orphaning local user data) | written, not compiled | `native/app/src/main/java/com/selfcarehero/nativeapp/data/AppDatabase.kt` (lines 31, 83) |
| DataStore Name | `selfcare_hero_settings` | **LOCKED:** Never rename (prevents orphaning user preferences) | written, not compiled | `native/app/src/main/java/com/selfcarehero/nativeapp/data/SettingsDataStore.kt` (line 21) |
| Direct Boot & Alarm Prefs | `selfcare_alarm_reliability_prefs`, `selfcare_direct_boot_prefs` | **LOCKED:** Preserve existing alarm reliability storage | written, not compiled | `native/app/src/main/java/com/selfcarehero/nativeapp/alarms/NativeAlarmScheduler.kt` (lines 976–977) |
| Keystore Alias | `selfcare_hero_journal_aes_v1` | **LOCKED:** Never rename (preserves encrypted Room journal decryption) | written, not compiled | `native/app/src/main/java/com/selfcarehero/nativeapp/data/AndroidKeystoreJournalCipher.kt` (line 94) |
| FileProvider Authorities | None declared (SAF direct content URIs used) | No hardcoded old authority | written, not compiled | `native/app/src/main/AndroidManifest.xml`, `native/app/src/main/java/com/selfcarehero/nativeapp/importexport/BackupSafManager.kt` |
| Alarm / PendingIntent Actions | `com.selfcarehero.nativeapp.ACTION_TRIGGER_ALARM`, `ACTION_MARK_DONE`, `ACTION_SNOOZE`, `ACTION_DISMISS` | Uses `namespace`, not `kzpvqw` ID; stays unchanged | written, not compiled | `native/app/src/main/java/com/selfcarehero/nativeapp/alarms/AlarmReceiver.kt` (lines 396–399) |
| Widget Broadcast Action | `com.selfcarehero.nativeapp.ACTION_WIDGET_UPDATE` | Uses `namespace`, not `kzpvqw` ID; stays aligned | written, not compiled | `native/app/src/main/AndroidManifest.xml` (line 84), `native/app/src/main/java/com/selfcarehero/nativeapp/widget/SelfCareHeroWidgetProvider.kt` (line 81), `native/app/src/test/java/com/selfcarehero/nativeapp/Chunk3UiAndWidgetContractTest.kt` (line 66) |
| Notification Channels | `selfcare_normal_reminders_v1`, `selfcare_hard_alarms_v2`, `selfcare_missed_alarms_v1` (no `NotificationChannelGroup`) | Keep channel IDs stable; avoid breaking OS channel prefs | written, not compiled | `native/app/src/main/java/com/selfcarehero/nativeapp/alarms/AlarmChannelManager.kt` (lines 12, 16, 17) |
| WorkManager Unique Names | `selfcare_alarm_watchdog_15m`, `nudge:${sourceId}` | Keep unique names stable | written, not compiled | `native/app/src/main/java/com/selfcarehero/nativeapp/alarms/AlarmWatchdogWorker.kt` (line 38), `native/app/src/main/java/com/selfcarehero/nativeapp/alarms/AlarmScheduleGateway.kt` (line 156) |
| `google-services.json` | None present or applied in `native/` | Zero Firebase in `native/` | written, not compiled | `native/app/build.gradle.kts`, `native/build.gradle.kts` |

---

## 2. Brand Identity, Assets, Rename Checklist & Brand Checks (`BRAND_CAIRN.md` §3–§8)

### 2A. Turn A Brand Assets (Docs + SVG + XML Drawables)
| Item | Specification / Requirement | Status | Exact File Path |
|---|---|---|---|
| Brand Spec | Canonical Cairn spec saved in `docs/` | written, not compiled | `docs/BRAND_CAIRN.md` |
| Brand Mark SVG | `108x108` 3-stone flat `#151515` mark on `#F6F5F2` | written, not compiled | `docs/brand/cairn-mark.svg` |
| Launcher Foreground | `108dp` `#151515` 3-stone mark inside 66dp safe circle | written, not compiled | `native/app/src/main/res/drawable/ic_launcher_foreground.xml` |
| Launcher Monochrome | `108dp` `#000000` 3-stone mark for Android 13+ themed tint | written, not compiled | `native/app/src/main/res/drawable/ic_launcher_monochrome.xml` |
| Launcher Background Color | `#F6F5F2` color resource (stale `#2D6A4F` drawable removed in Turn A) | written, not compiled | `native/app/src/main/res/values/ic_launcher_background.xml` |
| Adaptive Icon | `@color/ic_launcher_background` + foreground + monochrome | written, not compiled | `native/app/src/main/res/mipmap-anydpi-v26/ic_launcher.xml` |
| Round Adaptive Icon | `@color/ic_launcher_background` + foreground + monochrome | written, not compiled | `native/app/src/main/res/mipmap-anydpi-v26/ic_launcher_round.xml` |
| Notification Small Icon | `24dp` white-only (`#FFFFFF`) 3-stone vector | written, not compiled | `native/app/src/main/res/drawable/ic_stat_cairn.xml` |

### 2B. Pending Turn B / Turn C Brand Rename & UI Adoption Work (No Kotlin Edits Yet)
| Item (`BRAND_CAIRN.md` Ref) | Current State vs Target State | Status | Exact File Paths |
|---|---|---|---|
| `app_name` & Launcher Label (§6.1) | Currently `"Self-Care Hero Native"`; target `"Cairn"` | written, not compiled | `native/app/src/main/res/values/strings.xml` (line 3), `native/app/src/main/AndroidManifest.xml` (line 26) |
| Notification Small Icon Wiring (§3, §8.3) | 8 notification builder calls still use `R.drawable.ic_stat_sanctuary`; switch to `R.drawable.ic_stat_cairn`, then retire `ic_stat_sanctuary.xml` | written, not compiled | `AlarmReceiver.kt` (287, 337), `AlarmRingingService.kt` (90, 253, 361), `NativeAlarmScheduler.kt` (717), `DeviceSelfTestRunner.kt` (597, 1482) |
| Notification & Widget Titles (§6.2) | Widget layout & provider still show `"🌿 Self-Care Hero"`; update to `"Cairn"` and remove raw hexes `#FF1A241E`, `#FFF4F7F4`, `#FFA8C5B5`, `#FFE5A93C` (§8.7) | written, not compiled | `native/app/src/main/res/layout/widget_self_care_hero.xml`, `SelfCareHeroWidgetProvider.kt` (line 61) |
| SplashScreen API (§3) | `androidx.core:core-splashscreen` is not in `libs.versions.toml` or `themes.xml` yet; currently uses `@color/sage_canvas_light` / `@color/sage_canvas_dark` | written, not compiled | `native/gradle/libs.versions.toml`, `native/app/build.gradle.kts`, `native/app/src/main/res/values/themes.xml`, `native/app/src/main/res/values-night/themes.xml` |
| Settings → About (§4, §6.3, §8.5) | Missing Cairn mark + tagline `"Small stones, steady days."`; displays `"Self-Care Hero Native"` (`BuildConfig.APP_DISPLAY_NAME`) | written, not compiled | `native/app/src/main/java/com/selfcarehero/nativeapp/ui/screens/SettingsScreen.kt` (lines 761–836), `native/app/build.gradle.kts` (line 46), `NativeBuildIdentity.kt` (line 4) |
| Self-Test Report Header (§4, §6.4) | Uses `"=== Self-Care Hero Device Self-Test..."` and `NativeBuildIdentity.DEFAULT_APP_NAME`; target `"Cairn Native · version · build time · source hash"` | written, not compiled | `SelfTestEngine.kt` (lines 1536, 1673), `SelfTestSection.kt` (line 365), `AlarmEventDiagnosticPolicy.kt` (line 122), `NativeIdentityContractTest.kt` (line 104) |
| Backup File Name Prefix (§4, §6.5) | Uses `"selfcare-hero-backup-..."`; target `"cairn-backup-YYYY-MM-DD"` | written, not compiled | `SettingsScreen.kt` (line 662), `MainActivity.kt` (line 447) |
| User-Visible `"Sanctuary"` / `"Self-Care Hero"` Copy (§2, §5, §6.5, §8.6) | `"Sanctuary"` and `"Self-Care Hero"` remain in user-visible UI strings; `"BloomQuest"` has 0 matches in `native/` UI (`LEGACY_SALT` `"bloomquest_salt_v1"` is internal crypto only) | written, not compiled | `MainActivity.kt` (196), `AppShellChrome.kt` (140, 343), `PinLockScreen.kt` (65), `SettingsScreen.kt` (219, 435, 443, 493), `UrgeSurfingScreen.kt` (79), `GrowthHubBodyAndMindMap.kt` (182), `SanctuaryViewModel.kt` (510, 517, 1997), `SettingsDataStore.kt` (47, 112), `PinSecurityAndBackupEngine.kt` (527, 850), `EncryptedBackupAndCopilotEngine.kt` (379), `OemBatteryGuide.kt`, `OemBatteryGuideDialog.kt`, `AlarmHealthCheckSection.kt` |
| Today Empty State & Voice (§4, §5) | Apply Ember top-stone Cairn mark and calm guilt-free copy (`"Nothing stacked yet. Add one small stone."`, etc.) | written, not compiled | `native/app/src/main/java/com/selfcarehero/nativeapp/ui/screens/TodayScreen.kt` |
| Docs Titles & Notices (§6.6) | Update docs titles and `THIRD_PARTY_NOTICES.md` header to include Cairn | written, not compiled | `THIRD_PARTY_NOTICES.md`, `docs/PARITY.md`, `docs/ANDROID_COMPLETENESS_CHECKLIST.md`, `docs/DESIGN_TOKENS.md` |

### 2C. Brand Verification Checks (`BRAND_CAIRN.md` §8)
| Check # | Requirement | Status | Verification Method & Notes |
|---|---|---|---|
| Check 1 | Launcher icon stones on circle, rounded & squircle masks without clipping (inside 66dp safe circle) | needs phone test | XML geometry verified against spec; inspect visually on launcher after APK install |
| Check 2 | Android 13+ themed monochrome icon renders in system tint | needs phone test | Verify `ic_launcher_monochrome.xml` with Material You themed icons on Android 13+ phone |
| Check 3 | Notification icon is visible & white-only in status bar | needs phone test | Blocked on switching Kotlin `.setSmallIcon` to `R.drawable.ic_stat_cairn` in Turn B, then verify on phone |
| Check 4 | No gradient, shadow, or extra color in any icon file | written, not compiled | Stale green `drawable/ic_launcher_background.xml` removed in Turn A; check again after `ic_stat_sanctuary.xml` retirement |
| Check 5 | About shows mark, `"Cairn"`, tagline, and build-info line | written, not compiled | Pending Turn B Kotlin UI update in `SettingsScreen.kt` |
| Check 6 | Search for `"BloomQuest"` and `"Sanctuary"` in user-visible strings: zero results | written, not compiled | `"BloomQuest"` = 0 in `native/` UI; `"Sanctuary"` user-visible strings listed in §2B for Turn B cleanup |
| Check 7 | Icon drawables are the only place raw hex colors are allowed outside theme files | written, not compiled | `widget_self_care_hero.xml` still has raw hex colors (listed in §2B for Turn B) |

---

## 3. Automatic Self-Tests (`A1–A13`, `AD1–AD20`, `Screen Tour`) (`SelfTestEngine.kt`, `DeviceSelfTestRunner.kt`)

### 3A. Core Automatic Checks (`A1–A13`)
| ID | Check Title | Status | Exact File Paths |
|---|---|---|---|
| A1 (`CHECK_A01_INFO`) | App & device info + build identity line | written, not compiled | `SelfTestEngine.kt`, `DeviceSelfTestRunner.kt`, `NativeBuildIdentity.kt` |
| A2 (`CHECK_A02_DB`) | Room database read/write/delete probe | written, not compiled | `SelfTestEngine.kt`, `DeviceSelfTestRunner.kt`, `AppDatabase.kt` |
| A3 (`CHECK_A03_DATASTORE`) | Settings storage (DataStore) probe | written, not compiled | `SelfTestEngine.kt`, `DeviceSelfTestRunner.kt`, `SettingsDataStore.kt` |
| A4 (`CHECK_A04_BACKUP`) | Encrypted backup round trip (in memory) | written, not compiled | `SelfTestEngine.kt`, `DeviceSelfTestRunner.kt`, `EncryptedBackupAndCopilotEngine.kt` |
| A5 (`CHECK_A05_PIN`) | PIN hash & verify round trip (test PIN) | written, not compiled | `SelfTestEngine.kt`, `DeviceSelfTestRunner.kt`, `PinSecurityAndBackupEngine.kt` |
| A6 (`CHECK_A06_MATH`) | Alarm time math (weekdays, month end, DST, TZ) | written, not compiled | `SelfTestEngine.kt`, `AdaptiveReminderEngine.kt` |
| A7 (`CHECK_A07_SCHED`) | Real scheduling (+1h AlarmClock & Direct Boot) | written, not compiled | `SelfTestEngine.kt`, `DeviceSelfTestRunner.kt`, `NativeAlarmScheduler.kt` |
| A8 (`CHECK_A08_PERMS`) | Permissions, channels, battery, DND & volume | written, not compiled | `SelfTestEngine.kt`, `DeviceSelfTestRunner.kt`, `AlarmPermissionPolicy.kt` |
| A9 (`CHECK_A09_WATCHDOG`) | Watchdog periodic WorkManager job | written, not compiled | `SelfTestEngine.kt`, `DeviceSelfTestRunner.kt`, `AlarmWatchdogWorker.kt` |
| A10 (`CHECK_A10_RECEIVERS`) | Receivers & Direct Boot flags | written, not compiled | `SelfTestEngine.kt`, `DeviceSelfTestRunner.kt`, `BootReceiver.kt`, `AlarmReceiver.kt` |
| A11 (`CHECK_A11_SOUND`) | Default alarm sound resolves & prepares | written, not compiled | `SelfTestEngine.kt`, `DeviceSelfTestRunner.kt`, `AlarmKlaxonPlayer.kt` |
| A12 (`CHECK_A12_EVENT_LOG`) | Alarm event log writable | written, not compiled | `SelfTestEngine.kt`, `DeviceSelfTestRunner.kt`, `AppDatabase.kt` |
| A13 (`CHECK_A13_STORAGE`) | Free storage & file write test | written, not compiled | `SelfTestEngine.kt`, `DeviceSelfTestRunner.kt` |

### 3B. Deep Alarm Tests (`AD1–AD20`) & Screen Tour (`8 Routes`)
| ID | Test Name & Description | Status | Exact File Paths |
|---|---|---|---|
| AD1 | Real 1h AlarmClock schedule & cancel (`AlarmManager.getNextAlarmClock`) | written, not compiled | `native/app/src/main/java/com/selfcarehero/nativeapp/alarms/DeviceSelfTestRunner.kt` |
| AD2 | Room `alarm_instances` state machine transitions & invalid guards | written, not compiled | `DeviceSelfTestRunner.kt`, `native/app/src/main/java/com/selfcarehero/nativeapp/domain/AlarmInstanceStateMachine.kt` |
| AD3 | Device-protected store round-trip & corrupt JSON recovery | written, not compiled | `DeviceSelfTestRunner.kt`, `native/app/src/main/java/com/selfcarehero/nativeapp/alarms/DeviceProtectedAlarmStore.kt` |
| AD4 | PackageManager receivers (6 actions) & Direct Boot flags inspection | written, not compiled | `DeviceSelfTestRunner.kt`, `native/app/src/main/java/com/selfcarehero/nativeapp/domain/SelfTestEngine.kt` |
| AD5 | Boot reschedule simulation with fixed clock | written, not compiled | `DeviceSelfTestRunner.kt` |
| AD6 | Watchdog repair of missing AlarmManager trigger | written, not compiled | `DeviceSelfTestRunner.kt`, `AlarmWatchdogWorker.kt` |
| AD7 | Extended time math (DST spring/fall, TZ, leap, month-end, interval, per-day) | written, not compiled | `SelfTestEngine.kt` (`runExtendedAlarmMathCasesOnDevice`) |
| AD8 | Missed-alarm overdue detection & single tagged notification | written, not compiled | `DeviceSelfTestRunner.kt`, `AlarmRingingService.kt`, `NativeAlarmScheduler.kt` |
| AD9 | Notification channels importance, sound & test channel recreate | written, not compiled | `DeviceSelfTestRunner.kt`, `AlarmChannelManager.kt` |
| AD10 | Live permission policy & values snapshot | written, not compiled | `DeviceSelfTestRunner.kt`, `AlarmPermissionPolicy.kt` |
| AD11 | Audio focus, `USAGE_ALARM`, volume > 0 & BT/wired route check | written, not compiled | `DeviceSelfTestRunner.kt`, `AlarmKlaxonPlayer.kt` |
| AD12 | Vibrator hardware & waveform pattern check | written, not compiled | `DeviceSelfTestRunner.kt` |
| AD13 | Full-screen intent permission & KeyguardManager state | written, not compiled | `DeviceSelfTestRunner.kt`, `HardAlarmActivity.kt` |
| AD14 | Silent foreground service test (`mediaPlayback`, 1s) | written, not compiled | `DeviceSelfTestRunner.kt`, `AlarmRingingService.kt` |
| AD15 | `PARTIAL_WAKE_LOCK` timed acquire & clean release in `finally` | written, not compiled | `DeviceSelfTestRunner.kt` |
| AD16 | Snooze persistence survives repository re-open | written, not compiled | `DeviceSelfTestRunner.kt`, `NativeAlarmScheduler.kt` |
| AD17 | Same-minute alarm collision deterministic priority (Hard wins over Normal) | written, not compiled | `DeviceSelfTestRunner.kt`, `AlarmInstanceStateMachine.kt` |
| AD18 | Alarm event log writes & 2,000-row retention cap | written, not compiled | `DeviceSelfTestRunner.kt`, `AppDatabase.kt` |
| AD19 | Battery optimization, standby bucket & Doze state | written, not compiled | `DeviceSelfTestRunner.kt` |
| AD20 | Post-restore reschedule routine rebuilds empty schedule | written, not compiled | `DeviceSelfTestRunner.kt`, `NativeAlarmScheduler.kt` |
| Screen Tour | Programmatic traversal of 8 routes (`today`, `timeblocking`, `growth`, `insights`, `reflect`, `urge`, `reminders`, `settings`) with crash persistence | written, not compiled | `SelfTestEngine.kt` (`defaultScreenTourCatalog`), `MainActivity.kt`, `SanctuaryViewModel.kt`, `SelfTestSection.kt` |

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
| FEAT_PIN_LOCK | PIN App Lock & Exponential Limiter (§1) | written, not compiled | `FeatureTestRegistryEngine.kt`, `PinLockScreen.kt`, `BiometricAuthHelper.kt`, `PinSecurityBackupMigrationTest.kt` |
| FEAT_SHELL_MVD | MVD Quick Toggle & Header Progression (§1) | written, not compiled | `FeatureTestRegistryEngine.kt`, `AppShellChrome.kt`, `XpStreakAndSm2Test.kt` |
| FEAT_TODAY_CHECKLIST | Today Daily Habits (Check/Count/Quit/Step) (§2.1) | written, not compiled | `FeatureTestRegistryEngine.kt`, `TodayScreen.kt`, `TodayModals.kt` |
| FEAT_LOW_ENERGY_REST | Low-Energy Mode & Rest-Day Shield (§2.1) | written, not compiled | `FeatureTestRegistryEngine.kt`, `TodayScreen.kt`, `XpStreakAndSm2Test.kt` |
| FEAT_COMEBACK_BONUS | Comeback Bonus & XP/Coin Progression (§2.1) | written, not compiled | `FeatureTestRegistryEngine.kt`, `XpAndStreakEngine.kt`, `XpStreakAndSm2Test.kt` |
| FEAT_CONTRACTS_QUESTS | Habit Contracts & Weekly Quests (§2.1) | written, not compiled | `FeatureTestRegistryEngine.kt`, `TodayScreen.kt` |
| FEAT_ROUTINES | Active Routines Runner (§2.1) | written, not compiled | `FeatureTestRegistryEngine.kt`, `TodayModals.kt` |
| FEAT_SPACED_REP | Things I Learned & Feynman SM-2 (§2.1 / §2.3) | written, not compiled | `FeatureTestRegistryEngine.kt`, `Sm2SpacedRepetitionEngine.kt`, `XpStreakAndSm2Test.kt` |
| FEAT_HORIZON_PLANS | Future Horizon Plans & Advance Offsets (§2.1) | written, not compiled | `FeatureTestRegistryEngine.kt`, `DateTimeUtils.kt`, `DateTimeAndHorizonTest.kt` |
| FEAT_VIRTUE_DEEDS | Virtue Ledger & Daily Good Deeds (§2.1) | written, not compiled | `FeatureTestRegistryEngine.kt`, `TodayScreen.kt` |
| FEAT_TIME_BLOCKING | Time Blocking Chronology & Free Slot Finder (§2.2) | written, not compiled | `FeatureTestRegistryEngine.kt`, `TimeBlockingEngine.kt`, `TimeBlockingScreen.kt`, `TimeBlockingEngineTest.kt` |
| FEAT_CALENDAR_VIEWS | Google Calendar Multi-Column Grid & Timeline Gaps (§2.2) | written, not compiled | `FeatureTestRegistryEngine.kt`, `TimeBlockingScreen.kt`, `CalendarGridAndShutdownSyncTest.kt` |
| FEAT_PLANNED_VS_ACTUAL | Planned vs Actual Time & Variance (§2.2) | written, not compiled | `FeatureTestRegistryEngine.kt`, `TimeBlockingEngine.kt`, `TimeBlockingModals.kt` |
| FEAT_BLOCK_CHECKIN | Mandatory End-of-Block Accountability Check-In (§2.2) | written, not compiled | `FeatureTestRegistryEngine.kt`, `TimeBlockingModals.kt` |
| FEAT_SHUTDOWN_SYNC | Daily Shutdown Rollover & Journal Sync (§2.2) | written, not compiled | `FeatureTestRegistryEngine.kt`, `CalendarGridAndShutdownSyncTest.kt` |
| FEAT_LIFE_SYSTEMS | Life Systems & Real-Life Fallback Modes (§2.1 / §2.3) | written, not compiled | `FeatureTestRegistryEngine.kt`, `LifeSystemEngine.kt`, `LifeSystemSection.kt`, `LifeSystemPolicyTest.kt` |
| FEAT_DOMAINS_SKILLS | Growth Domains, Sub-Skills & Mastery Levels (§2.3) | written, not compiled | `FeatureTestRegistryEngine.kt`, `GrowthScreen.kt`, `GrowthHubBodyAndMindMap.kt` |
| FEAT_ROADMAP | Roadmap Goals & Hierarchical Steps (§2.3) | written, not compiled | `FeatureTestRegistryEngine.kt`, `GrowthScreen.kt` |
| FEAT_MIND_MAP | Orbital Mind Map Layout & Focus Coordinates (§2.3) | written, not compiled | `FeatureTestRegistryEngine.kt`, `GrowthHubBodyAndMindMap.kt` |
| FEAT_CALISTHENICS | Calisthenics Workout & Muscle Volume (§2.3) | written, not compiled | `FeatureTestRegistryEngine.kt`, `GrowthHubBodyAndMindMap.kt` |
| FEAT_TRANSFORMATION | Transformation Studio & Cycles (§2.3) | written, not compiled | `FeatureTestRegistryEngine.kt`, `GrowthScreen.kt`, `RelationshipEngine.kt` |
| FEAT_PROGRESSION_LAB | Progression Lab Measurable Targets (§2.3) | written, not compiled | `FeatureTestRegistryEngine.kt`, `GrowthScreen.kt` |
| FEAT_LIBRARY_EXPLORE | Library Books/Videos & Explorations (§2.3) | written, not compiled | `FeatureTestRegistryEngine.kt`, `GrowthScreen.kt`, `EncryptedBackupAndGrowthLabTest.kt` |
| FEAT_COMPOUNDING | Compounding Metrics Trajectory (§2.3) | written, not compiled | `FeatureTestRegistryEngine.kt`, `GrowthScreen.kt` |
| FEAT_WELLBEING_REL | Digital Wellbeing & Relationships Cadence (§2.3) | written, not compiled | `FeatureTestRegistryEngine.kt`, `GrowthScreen.kt`, `RelationshipAndAnalyticsTest.kt` |
| FEAT_REFLECT_REVIEWS | Reflect Journal & Weekly/Monthly Reviews (§2.4) | written, not compiled | `FeatureTestRegistryEngine.kt`, `ReflectScreen.kt`, `AnalyticsAndReviewEngine.kt` |
| FEAT_INSIGHTS_ANALYTICS | Insights Radar, Correlations & Heatmap (§2.5) | written, not compiled | `FeatureTestRegistryEngine.kt`, `InsightsScreen.kt`, `RelationshipAndAnalyticsTest.kt` |
| FEAT_URGE_SURFING | Urge Surfing Waves & Anti-Goals (§2.6) | written, not compiled | `FeatureTestRegistryEngine.kt`, `UrgeSurfingScreen.kt`, `GlobalModals.kt` |
| FEAT_ALARMS_RESILIENCE | Adaptive Reminders, Multi-Day Alarms & Friction (§2.7) | written, not compiled | `FeatureTestRegistryEngine.kt`, `RemindersScreen.kt`, `AlarmHealthCheckSection.kt`, `NativeAlarmScheduler.kt` |
| FEAT_BACKUP_CRYPTO | Encrypted Backup (`.scb` AES-GCM) & JSON Round-Trip (§2.8) | written, not compiled | `FeatureTestRegistryEngine.kt`, `BackupSafManager.kt`, `EncryptedBackupAndCopilotEngine.kt` |
| FEAT_OFFLINE_COPILOT | Offline AI Copilot Deterministic Briefing & Q&A (§2.8) | written, not compiled | `FeatureTestRegistryEngine.kt`, `GlobalModals.kt`, `EncryptedBackupAndCopilotEngine.kt` |
| FEAT_QUICK_ADD_THEME_WIDGET | Universal Quick Add, Themes & Widget State (§2.8) | written, not compiled | `FeatureTestRegistryEngine.kt`, `GlobalModals.kt`, `ThemePresets.kt`, `SelfCareHeroWidgetProvider.kt` |

---

## 6. Ideas, Completeness Gaps & Remaining Checklist Register (`ANDROID_COMPLETENESS_CHECKLIST.md`)

| Item / Idea | Checklist ID / Origin | Status | Plan & File Paths |
|---|---|---|---|
| Native Completeness Matrix Doc | `ANDROID_COMPLETENESS_CHECKLIST.md` §0 | written, not compiled | Generate `docs/ANDROID_COMPLETENESS.md` mapping every P0/P1/P2 ID to evidence |
| SplashScreen API Setup | `ID-11`, `BRAND_CAIRN.md` §3 | written, not compiled | Add `androidx.core:core-splashscreen` to `native/gradle/libs.versions.toml` & `build.gradle.kts`, update `themes.xml` (`postSplashScreenTheme`) |
| App Shortcuts (long-press icon) | `PL-02` | written, not compiled | Add static/dynamic shortcuts (`shortcuts.xml`): Add reminder, Start timer, Add block, Open today |
| Quick Settings Tile for Timer | `PL-04` | written, not compiled | Optional `TileService` in `native/app/src/main/java/com/selfcarehero/nativeapp/services/` for 1-tap Focus Timer |
| Share Target for Quick Note / Todo | `PL-05` | written, not compiled | Optional `ACTION_SEND` intent filter on `MainActivity` -> Quick Add / Unscheduled Pool |
| System Alarm Intents (`SET_ALARM` / `SHOW_ALARMS`) | `PL-06` | written, not compiled | Optional safe intent routing to Reminders without changing existing scheduler |
| Play Protect & Dev Registration Guide | `PL-08`, `RL-07` | written, not compiled | Add plain sideload / Play Protect guidance in docs and About/Help |
| Notification Grouping (`NT-08`) | `NT-08` | written, not compiled | Group multiple simultaneous normal reminders cleanly without altering hard alarm full-screen flow |
| Memory Leak Check (`PF-04`) & Baseline Profile (`PF-05`) | `PF-04`, `PF-05` | written, not compiled | Optional debug LeakCanary check & macrobenchmark baseline profile once built with Android Studio |
| Robolectric & Screenshot Tests (`TS-07`, `TS-08`) | `TS-07`, `TS-08` | written, not compiled | Evaluate offline Robolectric/Paparazzi feasibility or document environment limits in `docs/ANDROID_COMPLETENESS.md` |
| Web Alarm Lock Guard | Repo Guardrail | compiled and tested here | `npm run verify:alarm-lock` (`scripts/verify-alarm-lock.mjs`) passes 7/7 SHA-256 checksums |
