# FEATURE_AND_IDEA_LEDGER.md: Cairn Native Features, Ideas, Alarms, Tests & Brand Ledger

Last Updated: 2026-11-25  
Target App: **Cairn** (Android Native Kotlin + Jetpack Compose in `native/`)  
Project Working Title: Self-Care Hero  
Namespace: `com.selfcarehero.nativeapp`  
Current Application ID: `com.aistudio.selfcarehero.kzpvqw.native`  
Target Recommended Application ID: `io.github.mobinis.cairn` (per BRAND_CAIRN.md §7)  
Allowed Status Labels: `"written, not compiled"`, `"compiled and tested here"`, `"needs phone test"`

---

## 1. Application ID & Hardcoded ID Status Audit

| Target ID | Current ID | Status | File Paths / Locations | Action Needed Before First Install |
|---|---|---|---|---|
| `io.github.mobinis.cairn` | `com.aistudio.selfcarehero.kzpvqw.native` | written, not compiled | `native/app/build.gradle.kts` (line 39), `native/app/src/test/java/com/selfcarehero/nativeapp/SkeletonSanityTest.kt` (line 10) | User decision per BRAND_CAIRN.md §7: switch to `io.github.mobinis.cairn` before first real install. Note: Gradle `namespace` stays `com.selfcarehero.nativeapp`. |
| Widget Action ID | `com.selfcarehero.nativeapp.ACTION_WIDGET_UPDATE` | written, not compiled | `native/app/src/main/AndroidManifest.xml`, `native/app/src/main/java/com/selfcarehero/nativeapp/widget/SelfCareHeroWidgetProvider.kt` | Uses namespace-aligned action string; stays internal. |
| Room DB Name | `selfcare_hero_sanctuary.db` | written, not compiled | `native/app/src/main/java/com/selfcarehero/nativeapp/data/AppDatabase.kt` | **LOCKED:** Never rename (prevents orphaning local user data per BRAND_CAIRN.md §2). |
| DataStore Name | `selfcare_hero_settings` | written, not compiled | `native/app/src/main/java/com/selfcarehero/nativeapp/data/SettingsDataStore.kt` | **LOCKED:** Never rename (prevents orphaning user preferences per BRAND_CAIRN.md §2). |
| FileProvider Authority | None declared (SAF URI used) | written, not compiled | `native/app/src/main/java/com/selfcarehero/nativeapp/services/BackupSafManager.kt` | No hardcoded old authority; uses SAF direct content resolver URIs. |

---

## 2. Brand Identity & Visual Assets Register (BRAND_CAIRN.md)

| Item | Specification / Requirement | Status | Exact File Path |
|---|---|---|---|
| Brand Decision & Name | Name is **Cairn**; Tagline is **"Small stones, steady days."** | written, not compiled | `docs/BRAND_CAIRN.md` |
| Brand Mark SVG | 108x108 3-stone flat vector on `#F6F5F2` | written, not compiled | `docs/brand/cairn-mark.svg` |
| Launcher Foreground | 108dp ink `#151515` 3-stone mark inside 66dp safe circle | written, not compiled | `native/app/src/main/res/drawable/ic_launcher_foreground.xml` |
| Launcher Monochrome | 108dp `#000000` monochrome tint layer (Android 13+) | written, not compiled | `native/app/src/main/res/drawable/ic_launcher_monochrome.xml` |
| Launcher Background Color | Paper `#F6F5F2` color resource | written, not compiled | `native/app/src/main/res/values/ic_launcher_background.xml` |
| Adaptive Icon | Adaptive icon referencing background, foreground, monochrome | written, not compiled | `native/app/src/main/res/mipmap-anydpi-v26/ic_launcher.xml` |
| Round Adaptive Icon | Round adaptive icon referencing background, foreground, monochrome | written, not compiled | `native/app/src/main/res/mipmap-anydpi-v26/ic_launcher_round.xml` |
| Status Bar Small Icon | 24dp white-only (`#FFFFFF`) notification icon | written, not compiled | `native/app/src/main/res/drawable/ic_stat_cairn.xml` |
| App Label string | `app_name` = "Cairn" | written, not compiled | `native/app/src/main/res/values/strings.xml` |
| Splash Screen API | `androidx.core:core-splashscreen` setup | written, not compiled | `native/app/build.gradle.kts`, `native/app/src/main/res/values/themes.xml` |
| Visible Copy Cleanliness | Zero visible "BloomQuest" or "Sanctuary" strings | written, not compiled | `native/app/src/main/java/...` |
| Backup File Prefix | `cairn-backup-YYYY-MM-DD` | written, not compiled | `native/app/src/main/java/com/selfcarehero/nativeapp/MainActivity.kt` |

---

## 3. Deep Alarm Tests (Checklist §2.1: AD1–AD20)

| ID | Test Name & Description | Status | Verification Engine / Path |
|---|---|---|---|
| AD1 | Real 1h AlarmClock schedule & cancel (`AlarmManager.getNextAlarmClock`) | written, not compiled | `DeviceSelfTestRunner.kt` -> `runAllDeepAlarmTests` |
| AD2 | Room `alarm_instances` state machine transitions & invalid transition guards | written, not compiled | `DeviceSelfTestRunner.kt`, `AlarmInstanceStateMachine.kt` |
| AD3 | Device-protected store round-trip & corrupt JSON recovery | written, not compiled | `DeviceProtectedAlarmStore.kt` |
| AD4 | PackageManager receivers (6 actions) & Direct Boot flags inspection | written, not compiled | `DeviceSelfTestRunner.kt`, `SelfTestEngine.kt` |
| AD5 | Boot reschedule simulation with fixed clock | written, not compiled | `DeviceSelfTestRunner.kt` |
| AD6 | Watchdog repair of missing AlarmManager trigger | written, not compiled | `DeviceSelfTestRunner.kt`, `AlarmWatchdogWorker.kt` |
| AD7 | Extended time math (DST spring/fall, TZ, leap, month-end, interval, per-day) | written, not compiled | `SelfTestEngine.kt` -> `runExtendedAlarmMathCasesOnDevice` |
| AD8 | Missed-alarm overdue detection & single tagged notification | written, not compiled | `DeviceSelfTestRunner.kt`, `AlarmRingingService.kt` |
| AD9 | Notification channels importance, sound & recreate test channel | written, not compiled | `AlarmChannelManager.kt` |
| AD10 | Live permission policy & values snapshot | written, not compiled | `AlarmPermissionPolicy.kt`, `DeviceSelfTestRunner.kt` |
| AD11 | Audio focus, `USAGE_ALARM`, volume > 0 & BT/wired route check | written, not compiled | `AlarmKlaxonPlayer.kt`, `DeviceSelfTestRunner.kt` |
| AD12 | Vibrator hardware & waveform pattern check | written, not compiled | `DeviceSelfTestRunner.kt` |
| AD13 | Full-screen intent permission & KeyguardManager state | written, not compiled | `DeviceSelfTestRunner.kt`, `HardAlarmActivity.kt` |
| AD14 | Silent foreground service test (`mediaPlayback`, 1s) | written, not compiled | `AlarmRingingService.kt` |
| AD15 | `PARTIAL_WAKE_LOCK` timed acquire & clean release in finally | written, not compiled | `DeviceSelfTestRunner.kt` |
| AD16 | Snooze persistence survives repository re-open | written, not compiled | `DeviceSelfTestRunner.kt`, `NativeAlarmScheduler.kt` |
| AD17 | Same-minute alarm collision deterministic priority (Hard wins over Normal) | written, not compiled | `AlarmInstanceStateMachine.kt`, `DeviceSelfTestRunner.kt` |
| AD18 | Alarm event log writes & 2,000-row retention cap | written, not compiled | `AppDatabase.kt`, `DeviceSelfTestRunner.kt` |
| AD19 | Battery optimization, standby bucket & Doze state | written, not compiled | `DeviceSelfTestRunner.kt` |
| AD20 | Post-restore reschedule routine rebuilds empty schedule | written, not compiled | `DeviceSelfTestRunner.kt`, `NativeAlarmScheduler.kt` |

---

## 4. Guided Live Tests (Checklist §2.4: GD1–GD20) & Phone Checklist (C1–C18)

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
| GD9 | Change time zone | needs phone test | Settings Date & Time shortcut |
| GD10 | Change the clock | needs phone test | Settings Date & Time shortcut |
| GD11 | Airplane mode (offline alarm) | needs phone test | `SanctuaryViewModel.triggerGuidedSelfTest(GUIDED_GD11_AIRPLANE)` |
| GD12 | Phone call during alarm | needs phone test | `SanctuaryViewModel.triggerGuidedSelfTest(GUIDED_GD12_PHONE_CALL)` |
| GD13 | Bluetooth headphones connected | needs phone test | `SanctuaryViewModel.triggerGuidedSelfTest(GUIDED_GD13_BLUETOOTH)` |
| GD14 | Two alarms in the same minute | needs phone test | `SanctuaryViewModel.triggerGuidedSelfTest(GUIDED_GD14_SAME_MINUTE)` |
| GD15 | Notifications off detection & recovery | needs phone test | Notification Settings shortcut |
| GD16 | Exact-alarm permission off detection | needs phone test | Exact Alarm Settings shortcut |
| GD17 | Alarm volume at zero warning | needs phone test | Sound Settings shortcut |
| GD18 | Vibration pattern test | needs phone test | `selfTestRunner.playSelfTestVibration` |
| GD19 | Reminder notification & actions | needs phone test | `selfTestRunner.postSelfTestReminderNotificationWithActions` |
| GD20 | Install over previous build keeps data | needs phone test | Update APK install check |
| C1–C18 | Manual Checklist items (Direct Boot, DND, reboot, font 2.0x, killed from recents, etc.) | needs phone test | `SelfTestSection.kt` -> `SelfTestChecklistCard` |

---

## 5. 32-Feature Parity Register (`docs/PARITY.md` & `FeatureTestRegistryEngine.kt`)

| ID | Title & Section | Status | Automated In-App Registry Test |
|---|---|---|---|
| FEAT_PIN_LOCK | PIN App Lock & Exponential Limiter (§1) | written, not compiled | `FeatureTestRegistryEngine.executeAllFeatureChecks` |
| FEAT_SHELL_MVD | MVD Quick Toggle & Header Progression (§1) | written, not compiled | `FeatureTestRegistryEngine.executeAllFeatureChecks` |
| FEAT_TODAY_CHECKLIST | Today Daily Habits (Check/Count/Quit/Step) (§2.1) | written, not compiled | `FeatureTestRegistryEngine.executeAllFeatureChecks` |
| FEAT_LOW_ENERGY_REST | Low-Energy Mode & Rest-Day Shield (§2.1) | written, not compiled | `FeatureTestRegistryEngine.executeAllFeatureChecks` |
| FEAT_COMEBACK_BONUS | Comeback Bonus & XP/Coin Progression (§2.1) | written, not compiled | `FeatureTestRegistryEngine.executeAllFeatureChecks` |
| FEAT_CONTRACTS_QUESTS | Habit Contracts & Weekly Quests (§2.1) | written, not compiled | `FeatureTestRegistryEngine.executeAllFeatureChecks` |
| FEAT_ROUTINES | Active Routines Runner (§2.1) | written, not compiled | `FeatureTestRegistryEngine.executeAllFeatureChecks` |
| FEAT_SPACED_REP | Things I Learned & Feynman SM-2 (§2.1/§2.3) | written, not compiled | `FeatureTestRegistryEngine.executeAllFeatureChecks` |
| FEAT_HORIZON_PLANS | Future Horizon Plans & Advance Offsets (§2.1) | written, not compiled | `FeatureTestRegistryEngine.executeAllFeatureChecks` |
| FEAT_VIRTUE_DEEDS | Virtue Ledger & Daily Good Deeds (§2.1) | written, not compiled | `FeatureTestRegistryEngine.executeAllFeatureChecks` |
| FEAT_TIME_BLOCKING | Time Blocking Chronology & Free Slot Finder (§2.2) | written, not compiled | `FeatureTestRegistryEngine.executeAllFeatureChecks` |
| FEAT_CALENDAR_VIEWS | Calendar Multi-Column Grid & Timeline Gaps (§2.2) | written, not compiled | `FeatureTestRegistryEngine.executeAllFeatureChecks` |
| FEAT_PLANNED_VS_ACTUAL | Planned vs Actual Time & Variance (§2.2) | written, not compiled | `FeatureTestRegistryEngine.executeAllFeatureChecks` |
| FEAT_BLOCK_CHECKIN | Mandatory End-of-Block Check-In (§2.2) | written, not compiled | `FeatureTestRegistryEngine.executeAllFeatureChecks` |
| FEAT_SHUTDOWN_SYNC | Daily Shutdown Rollover & Journal Sync (§2.2) | written, not compiled | `FeatureTestRegistryEngine.executeAllFeatureChecks` |
| FEAT_LIFE_SYSTEMS | Life Systems & Real-Life Fallback Modes (§2.1/§2.3) | written, not compiled | `FeatureTestRegistryEngine.executeAllFeatureChecks` |
| FEAT_DOMAINS_SKILLS | Growth Domains, Sub-Skills & Mastery Levels (§2.3) | written, not compiled | `FeatureTestRegistryEngine.executeAllFeatureChecks` |
| FEAT_ROADMAP | Roadmap Goals & Hierarchical Steps (§2.3) | written, not compiled | `FeatureTestRegistryEngine.executeAllFeatureChecks` |
| FEAT_MIND_MAP | Orbital Mind Map Layout & Coordinates (§2.3) | written, not compiled | `FeatureTestRegistryEngine.executeAllFeatureChecks` |
| FEAT_CALISTHENICS | Calisthenics Workout & Muscle Volume (§2.3) | written, not compiled | `FeatureTestRegistryEngine.executeAllFeatureChecks` |
| FEAT_TRANSFORMATION | Transformation Studio & Cycles (§2.3) | written, not compiled | `FeatureTestRegistryEngine.executeAllFeatureChecks` |
| FEAT_PROGRESSION_LAB | Progression Lab Measurable Targets (§2.3) | written, not compiled | `FeatureTestRegistryEngine.executeAllFeatureChecks` |
| FEAT_LIBRARY_EXPLORE | Library Books/Videos & Explorations (§2.3) | written, not compiled | `FeatureTestRegistryEngine.executeAllFeatureChecks` |
| FEAT_COMPOUNDING | Compounding Metrics Trajectory (§2.3) | written, not compiled | `FeatureTestRegistryEngine.executeAllFeatureChecks` |
| FEAT_WELLBEING_REL | Digital Wellbeing & Relationships Cadence (§2.3) | written, not compiled | `FeatureTestRegistryEngine.executeAllFeatureChecks` |
| FEAT_REFLECT_REVIEWS | Reflect Journal & Periodic Reviews (§2.4) | written, not compiled | `FeatureTestRegistryEngine.executeAllFeatureChecks` |
| FEAT_INSIGHTS_ANALYTICS | Insights Radar, Correlations & Heatmap (§2.5) | written, not compiled | `FeatureTestRegistryEngine.executeAllFeatureChecks` |
| FEAT_URGE_SURFING | Urge Surfing Waves & Anti-Goals (§2.6) | written, not compiled | `FeatureTestRegistryEngine.executeAllFeatureChecks` |
| FEAT_ALARMS_RESILIENCE | Adaptive Reminders, Multi-Day Alarms & Friction (§2.7) | written, not compiled | `FeatureTestRegistryEngine.executeAllFeatureChecks` |
| FEAT_BACKUP_CRYPTO | Encrypted Backup (.scb AES-GCM) & JSON Round-Trip (§2.8) | written, not compiled | `FeatureTestRegistryEngine.executeAllFeatureChecks` |
| FEAT_OFFLINE_COPILOT | Offline AI Copilot Deterministic Briefing & Q&A (§2.8) | written, not compiled | `FeatureTestRegistryEngine.executeAllFeatureChecks` |
| FEAT_QUICK_ADD_THEME_WIDGET | Universal Quick Add, Themes & Widget State (§2.8) | written, not compiled | `FeatureTestRegistryEngine.executeAllFeatureChecks` |

---

## 6. Ideas & Future Enhancements Register

| Idea / Enhancement | Origin / Section | Status | Implementation Plan & Safeguards |
|---|---|---|---|
| Quick Settings Tile for Timer | Checklist PL-04 | written, not compiled | TileService in `native/.../services/` for 1-tap Focus Timer start/stop (optional). |
| Share Target for Quick Note / Todo | Checklist PL-05 | written, not compiled | `ACTION_SEND` intent filter on MainActivity mapping incoming text to Unscheduled Pool / Quick Add. |
| Respond to System Alarm Intents | Checklist PL-06 | written, not compiled | Handle `ACTION_SET_ALARM` / `ACTION_SHOW_ALARMS` safely without changing existing scheduler. |
| Google Play Protect & Dev Registration Guide | Checklist PL-08 | written, not compiled | Clear in-app or doc instructions for testing side-loaded APK without Play Protect false warnings. |
| Baseline Profile & Startup Trace | Checklist PF-05 | written, not compiled | Optional Macrobenchmark module once running on physical Android test bench. |
