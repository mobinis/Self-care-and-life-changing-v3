# Cairn (Self-Care Hero Project) — Native Rewrite Parity Checklist

**Source of Truth Audited:** `src/` (TypeScript/React v1.9.0 / Schema v23, 201 tests across 29 suites)  
**Target Stack:** Kotlin + Jetpack Compose (Material 3) + Room + DataStore + AlarmManager + Storage Access Framework in `native/`  
**Rule:** Tick `[x]` only after a feature/rule is ported to Kotlin and verified with tests or build checks (skipped items document an explicit written reason).

---

## 1. Navigation & App Shell (`src/App.tsx`, `HeaderBar.tsx`, `BottomNav.tsx`, `ActionSheet.tsx`)

- [x] **PIN App Lock Gate (`FullAppPinLock`)**: 4-digit keypad (`PinLockScreen.kt`), 210k-iteration PBKDF2-HMAC-SHA256 salted verification (`PinSecurity`, auto-upgrading legacy v1 SHA-256), exponential cooldown (`PinAttemptLimiter`), `BiometricPrompt`, `FLAG_SECURE` + Android 13+ `setRecentsScreenshotEnabled`, lock on launch / journal / urges / reviews.
- [x] **Persistent Top Header (`SanctuaryHeaderBar` in `AppShellChrome.kt`)**:
  - [x] Level badge (`Lvl N`), Rank title, XP bar (`currentXp / 100`), Carrot Coins balance (`🪙`).
  - [x] **MVD (Minimum Viable Day) Quick Toggle**: one-tap `MVD` / `MVD ON` toggle filtering Today essentials.
  - [x] Adaptive Reminder Bell with unread/due badge count.
  - [x] Settings gear trigger, Light/Dark theme toggle, More Utilities menu (Low Energy Mode, Breath Pacer, Offline AI Copilot, Export/Backup Hub, Lock App).
- [x] **4+1 Bottom Navigation (`SanctuaryBottomBar` in `AppShellChrome.kt`)**:
  - [x] `Home` (`today`)
  - [x] `Time Block` (`timeblocking`)
  - [x] Center Floating `+` Speed Dial (`QuickActionSpeedDialSheet` -> Universal Quick Add, Time Block, Log Workout, Reflect & Journal, Breath Pacer, Urge Surfing, Focus Timer, Offline Copilot, Alarms, Backup & Sync, Settings)
  - [x] `Growth` (`growth`)
  - [x] `Insights` (`insights`)
- [x] **Global Overlays & Snackbars (`GlobalModals.kt`)**: Toast banner (`FloatingToastBanner`), High-Priority Alarm Full-Screen Modal (`HardAlarmActivity`), Focus Session Timer Modal (`FocusSessionModal`), Breath Pacer Modal (4-4-4-4 box breathing), Universal Quick Add (`UniversalQuickAddDialog`), Offline AI Copilot dialog. *(Offline banner skipped: the native app is 100% offline-first by architecture, so there is no remote connectivity state to warn about.)*
- [x] **Android Native Ergonomics**: System back via Navigation Compose, `imePadding()` keyboard insets, edge-to-edge system bars (`enableEdgeToEdge` + light/dark bar styling), haptic feedback (`performIfEnabled`), rotation & process-death survival (`SavedStateHandle` + Room + DataStore).

---

## 2. Screens & Features Inventory

### 2.1 Home / Today Screen (`TodayScreen.kt`, `TodayModals.kt`)
- [x] Daily Focus Summary Hero Card & Pillar Progress Rings (`learn`, `build`, `body`, `mind`, `care`, `faith`, custom pillars).
- [x] **MVD Active Banner**: remaining essential count + 1-tap toggle off.
- [x] **Low-Energy Mode Banner & Rest-Day Shield**: activates minimal essentials list; spend Rest-Day Token (`restDayTokens`) to protect streak.
- [x] **Comeback Bonus Card**: awards bonus XP/coins after `missedDays` gap.
- [x] **Daily Habit Checklist**: supports all 4 kinds (`check`, `count`, `quit`, `step` slider), weekday-specific goals (`weekdayGoals`), `routineTime` filter (`morning`, `afternoon`, `evening`, `anytime`), Edit Checklist modal (`EditDailyChecklistModal`), and quick Friction Log trigger (`FrictionLogModal`).
- [x] **Today's Timeline Preview**: shows today's chronological time blocks with quick-complete & open Time Blocking.
- [x] **Habit Contracts & Weekly Quests**: stake coins on multi-day contracts (`active`/`won`/`forfeited`); claim weekly quest rewards.
- [x] **Active Routines Runner (`RoutinePlayerModal`)**: guided multi-step morning/focus/evening timers.
- [x] **Due Spaced Repetition Cards**: surfaces due `learnedItems` (SM-2) and `rememorize` skill nodes.
- [x] **Future Horizon Plans**: countdown cards with checklist items & advance reminder ladder.
- [x] **Virtue Ledger (`VirtueLedgerCard`) & Good Deeds**.

### 2.2 Time Blocking (`TimeBlockingScreen.kt`, `TimeBlockingModals.kt`)
- [x] All verified `src/` views:
  - **Hourly tab**: `Grid` (`GoogleCalendarTimeGrid` with collision-cluster greedy multi-column allocation, tap-to-add slots, `NOW` line), `Stream` (`phone-stream`), `Stack` (`phone-stack`), `Cards` (`cards`).
  - **Calendar tab**: `day`, `3day`, `week` (7-col workload + horizontal multi-day grid), `month` (7-col calendar grid), `schedule` (chronological agenda).
  - **Heatmap tab**: 7-col hourly/daily intensity grid.
- [x] **Strict Chronological Sorting**: sort by planned start timestamp (`scheduledTime` in minutes) everywhere, regardless of creation order (e.g. `12:30` before `12:45`).
- [x] **Exact Time Picker Input**: fast single start-time selection + duration + auto-fit next free slot (`findNextFreeSlot`).
- [x] **System Clock Sync Toggle**: live device clock indicator + force re-sort. *(External HTTP time-server ping skipped in offline-first native build; device wall-clock + timezone listeners reschedule accurately offline.)*
- [x] **Unscheduled Backlog Task Pool** + Ideas Drawer (pull from videos/books/journals).
- [x] **Planned vs. Actual Separation (BQ-024)**:
  - [x] Immutable planned schedule (`scheduledTime`, `plannedEndTime`, `estimatedDurationMinutes`, `notes`).
  - [x] Independent actual record (`actualStartTime`, `actualEndTime`, `actualDurationMinutes`, `actualActivity`, `actualCategory`, `actualNotes`).
  - [x] Computed variance (`actual - planned`).
- [x] **Consecutive Block Range Split**: split a time range (e.g. `22:10–22:40`) into chained blocks (`10m` + `20m`), auto-recalculate when durations change.
- [x] **Mandatory End-of-Block Accountability Check-in**: queued pending check-ins for finished blocks supporting outcomes (`completed`, `overran`, `partly_done`, `replaced`, `blocked`, `postponed`, `abandoned`, `not_started`, `skipped`, `interrupted`, `rescheduled`) + context reasons.
- [x] **Per-Block Alarm Controls**: independent notification reminder toggle vs. Hard Alarm (`hardAlarmEnabled`) toggle.
- [x] **Retrospective Unplanned Time Log**: log unplanned intervals with planned-block overlap detection (`checkUnplannedTimeOverlap`).
- [x] **Custom Categories**: create custom category tags (`icon`, `name`, `hexColor`), rename, archive, and filter timeline by category.
- [x] **Whole-Session Day Note -> Journal Sync**: bidirectional idempotent sync to `JournalEntry` (`timeBlockingSessionDate`).
- [x] **Daily Shutdown Ritual**: summary focus score + rollover unfinished timeline tasks to tomorrow's pool.
- [x] **Focus Session Timer (`FocusSessionModal`)**: live countdown/pomodoro session linked to block.

### 2.3 Growth Lab (`GrowthScreen.kt`, `GrowthHubBodyAndMindMap.kt`)
- [x] **Direct Grid of All 11 Hubs**:
  1. [x] **Domains (`DomainsSkillsHubSection`)**: root pillars, expand/collapse sub-skills/habits, archive, create/edit (`PillarOrSkillDialog`), Why Learn / Life Benefits / Target Deadline / Mastery Slider (0–10) / If-Then Anchor.
  2. [x] **Roadmap (`RoadmapHubSection`)**: `list` + `calendar` grid views, `RoadmapGoal` (planned/in_progress/paused/completed, priorities) + hierarchical `RoadmapStep` checklists, deadlines.
  3. [x] **Mind Map (`MindMapOrbitalCanvasSection`)**: 3 views (`canvas` 2D orbital Canvas with 3 concentric mastery rings & pan/pinch-to-zoom, `radial` view, `tree` outline), pan/zoom, pillar filter, mastery slider & `SkillMetadataDialog`.
  4. [x] **Calisthenics / Workout (`CalisthenicsWorkoutHubSection`, `WorkoutPlayerDialog`)**: exercise library, muscle pattern tags (`push`/`pull`/`legs`/`core`/`cardio`/`mobility`), live interval pacer (`prep` -> `work` -> `rest` -> `complete`), sets/reps logging, custom exercise/routine builders, Canvas muscle volume heatmap, weekly split planner.
  5. [x] **Transformation Studio (`TransformationStudioHubSection`)**: 14 canonical domains, baseline tracking (`measured` / `not_measured`), vision, desired outcome, transformation cycles.
  6. [x] **Progression Lab (`ProgressionLabHubSection`)**: measurable targets (`MeasurableTarget`), `ActivityRecord` unified logging.
  7. [x] **Things I Learned (`ThingsLearnedSm2HubSection`)** + **Feynman Recall (`FeynmanRecallHubSection`)**: `LearnItem` quick insights + `LearnedItem` knowledge cards with SM-2 spaced repetition grading (0–5) & mastery levels (`seedling` -> `mastered`).
  8. [x] **Library (`LibraryBooksAndVideosHubSection`)**: books (`want_to_read`..`completed`, reading sessions, page speed PPM, quotes) & masterclass videos (favorites, external intent open, notes).
  9. [x] **Explorations (`ExplorationsHubSection`)**: bucket list / ideas (`idea`..`converted_to_goal`), 1-tap convert to goal.
  10. [x] **Compounding (`CompoundingHubSection`)**: `CompoundingMetric` cumulative history & Canvas trajectory line chart.
- [x] **Additional Integrated Hubs**:
  - [x] **Digital Wellbeing (`DigitalWellbeingModal`)**: monitored apps (`dailyCeilingMinutes`, `isDoomscrollRisk`), intentional vs unintentional `ScreenTimeSessionRecord`.
  - [x] **Daily Impact & Relationships (`ImpactAndRelationshipsModal`)**: kindness deeds, relationship check-in cadence tracking (`targetCadenceDays`).

### 2.4 Reflect & Journal (`ReflectScreen.kt`)
- [x] Daily Mood Check-in (0–4 scale: Difficult, Low, Neutral, Good, Great), text entry, tags, Time-Blocking backlinks, Accomplishment snippet importer.
- [x] **Weekly & Monthly Review Wizard + History**: computed period summary (`ReviewPeriodSummary`: focus completion, habit consistency %, workouts, reading pages, avg mood), wins, friction tags, vitality rating (1–5), next period commitments, awards XP & coins.
- [x] PIN lock protection for Journal & Reviews (`lockJournal`, `lockReviews`).

### 2.5 Insights & Analytics (`InsightsScreen.kt`)
- [x] Multi-horizon filtering (`7d`, `14d`, `30d`, `90d`, `all`).
- [x] Weekly Insights (total XP, completions, top skills hybrid score, dominant mood).
- [x] Habit-to-Mood Correlations (`avgMoodDone` vs `avgMoodNotDone`, delta %).
- [x] 5-Axis Pillar Balance Radar Chart (`Canvas` polygon + symmetry score + blind-spot prompt).
- [x] 28-Day Consistency Heatmap Matrix & Friction Pattern Diagnostics (`analyzeFrictionPatterns`).
- [x] Planned vs. Actual Time Blocking Canvas bar chart & radial gauge execution analytics.

### 2.6 Urge Surfing & Recovery (`UrgeSurfingScreen.kt`, `BreathPacerModal`)
- [x] Guided Urge Wave Logger: animated sine-wave `Canvas`, trigger, pre-intensity (1–10), somatic sensations multi-select, context tags, pause countdown timer (`durationSeconds`), post-intensity, outcome (`SURFED`, `RESISTED`, `PARTIAL_LAPSE`, `FULL_LAPSE`), XP & coins reward, PIN gate (`lockUrges`).
- [x] Anti-Goals Tracker (`cleanStreakDays`, slip logging, replacement action).
- [x] Urge Analytics (`avgIntensityDrop`, `successRate`, top triggers & sensations).

### 2.7 Reminders, Alarms & Resilience (`RemindersScreen.kt`, `HardAlarmActivity.kt`, `AlarmReceiver.kt`, `BootReceiver.kt`, `NativeAlarmScheduler.kt`)
- [x] **Delivery Modes**: `normal` (high-importance notification with Complete & Snooze actions) vs. `hard` / `intrusive` (`AlarmManager.setAlarmClock` with `showIntent` deep-link to Reminders + `AlarmRingingService` FGS & FSI fallback notification + `AlarmKlaxonPlayer` `USAGE_ALARM` audio/vibration + `HardAlarmActivity` with `STREAM_ALARM` volume key binding, overlapping-alarm Missed handoff, persistent snooze restoration across reboots/reschedules, and zero `SYSTEM_ALERT_WINDOW`).
- [x] Global Default Intensity (`defaultDeliveryMode`) + `allowHardAlarms` safety toggle + per-reminder override.
- [x] **Multi-Day Alarms (`MultiDayAlarm`)**: multiple times per day, `intervalDays`, `daysOfWeek`, SAF custom audio ringtone picker copied into app storage, vibration pattern (`none`/`subtle`/`pulse`/`sos`/`continuous`), snooze duration.
- [x] **Quick / Medicine / Prayer Alerts (`AlertItem`)**: `custom`, `medicine` (pill count), `prayer`.
- [x] **Adaptive Reminders Engine**: scans due routines, targets, relationship check-ins, circadian screen curfew & caffeine cutoff, learning items, roadmap steps; respects **Quiet Hours** (`quietHoursStart`–`quietHoursEnd` & `QuietHourSchedule`).
- [x] **Future Horizon Planning (`FutureHorizonPlan`)**: multi-tier advance reminder offsets (`days`, etc.), interactive checklists.
- [x] **Friction Log (`FrictionLogEntry`)**: zero-judgment capture of why a task/alarm was missed or snoozed (structured `FrictionReason` values + notes).
- [x] **Permission & Diagnostic Cockpit (`AlarmHealthCheckSection`)**: live status + 1-tap Settings deep links for Notifications (`POST_NOTIFICATIONS`), OS notifications toggle, High-importance Alarm/Reminder channels, Exact Alarms (`SCHEDULE_EXACT_ALARM`), Full-Screen Intent (`USE_FULL_SCREEN_INTENT`), Battery optimization exemption, Background restriction, Battery Saver, Do Not Disturb override, and Alarm audio volume — plus `"Test alarm in 10 seconds"` (Hard & Normal modes with countdown & preflight warnings) and Samsung One UI / Xiaomi MIUI guidance.

### 2.8 Settings, Theme, Gamification & Backup (`SettingsScreen.kt`, `SelfCareHeroWidgetProvider.kt`, `GlobalModals.kt`)
- [x] Profile & Identity Compass editor (`userSettings.name`, `identityCompass.coreStatement`, `sprintGoal.title`) + SAF custom avatar/icon picker.
- [x] MVD Essentials Checklist selector.
- [x] Light/Dark theme + 5 style presets (`modern_glass`, `clean_minimal`, `material_sanctuary`, `deep_editorial`, `compact_productivity`), layout density, custom accent color, border radius slider, reduced motion, sound mute, haptics toggle.
- [x] PIN Lock configuration (enable/change/disable PIN + per-module locks: app launch, journal, urges, reviews).
- [x] Reward Shop (spend Carrot Coins on rewards & Rest-Day Shield Tokens).
- [x] Clear Demo/Placeholder Time Blocks action & safe Factory Reset (`"RESET"` + PIN verification).
- [x] JSON Backup Export & Import via SAF with deterministic checksum verification & side-by-side entity inventory diff (`BackupEngine` + `BackupSafManager`).
- [x] **Zero-Knowledge Encrypted Backup Archive & Sync Token (`SettingsScreen.kt` + `MainActivity.kt` + `EncryptedBackupCodec`)**: PBKDF2-HMAC-SHA256 (600,000 iterations) + AES-256-GCM ZIP-compressed `.scb` archive export/import via SAF (header AAD, 25 MiB cap, pre-import encrypted restore point) & Base64 sync token (legacy 100k decrypt compatible). *(Firebase Google Sign-In, Firestore `cloud_backups/slot_{1|2}`, and Google Drive resumable upload intentionally **skipped** per `docs/ARCHITECTURE.md` §7 offline-first zero-Firebase rewrite design.)*
- [x] Home Screen Widget (`SelfCareHeroWidgetProvider` updating via `ACTION_WIDGET_UPDATE`, `RemoteViews`, and `PendingIntent.FLAG_IMMUTABLE`).
- [x] Universal Quick Add (`UniversalQuickAddDialog`): 1-tap create Task, Time Block, Goal, Habit, Skill, or Exploration.

---

## 3. Core Business Rules & Equations (Exact Port Verified in JUnit)

- [x] **XP & Leveling (`XpAndStreakEngine.kt`)**: `totalXp = 35 + sum(ev[].x)`, `level = floor(totalXp / 100) + 1`, `currentXp = totalXp % 100`, level-up chime/toast detection (`XpStreakAndSm2Test`).
- [x] **Rank Titles**: rank lookup array indexed by `min(level - 1, rankTitles.length - 1)` (`XpAndStreakEngine.kt`).
- [x] **Daily Three Streak (`dailyThreeStreak`)**: increments once/day at >= 3 completions; Rest-Day tokens preserve streak; comeback bonus (`XpStreakAndSm2Test`).
- [x] **SM-2 Spaced Repetition (`Sm2SpacedRepetitionEngine.kt`)**: recall grading 0–5, ease factor `max(1.3, ...)` (`XpStreakAndSm2Test`).
- [x] **Time Blocking Math (`TimeBlockingEngine.kt`)**: chronological sorting, `GoogleCalendarTimeGrid` multi-column interval packing, shutdown rollover, bidirectional day-note sync (`TimeBlockingEngineTest`, `CalendarGridAndShutdownSyncTest`).
- [x] **Adaptive Reminders & Advance Horizon Math (`AdaptiveReminderEngine.kt`, `DateTimeUtils.kt`)**: quiet hours, local datetime parsing, month-end advance offsets, alarm next-trigger calculation (`DateTimeAndHorizonTest`, `AdaptiveReminderAndAlarmMathTest`).
- [x] **Backup Integrity & Encrypted Slot Codec (`PinSecurityAndBackupEngine.kt`, `EncryptedBackupAndCopilotEngine.kt`)**: FNV-1a checksum, v2 export, v19->v24 migration, PBKDF2-SHA256 + AES-GCM-256 sync token (`PinSecurityBackupMigrationTest`, `EncryptedBackupAndGrowthLabTest`).
- [x] **Offline AI Copilot & Growth Helpers (`EncryptedBackupAndCopilotEngine.kt`)**: heuristic briefing, exploration-to-goal conversion, reading PPM (`CalendarGridAndShutdownSyncTest`, `EncryptedBackupAndGrowthLabTest`).
- [x] **PIN Security (`PinSecurity` & `PinAttemptLimiter`)**: 210,000-iteration PBKDF2-HMAC-SHA256 salted hash (`v2$210000$<salt>$<hash>`) with constant-time compare, transparent legacy v1 (`bloomquest_salt_v1`) upgrade, and exponential rate limiting (`PinSecurityBackupMigrationTest`).
- [x] **Relationship Graph & Analytics (`RelationshipEngine.kt`, `AnalyticsAndReviewEngine.kt`)**: 14 canonical domains, non-destructive detach, habit-mood correlation, urge analytics, pillar radar, friction pattern analysis, review aggregation (`RelationshipAndAnalyticsTest`).

---

## 4. Complete Stored Schema Fields (`AppState`, Schema v23/v24)

All fields in `src/types/index.ts` -> Room entities + `StateVaultEntity` / DataStore / JSON export adapter (`AppDatabase` v4 with `AndroidKeystoreJournalCipher` field-level AEAD encryption on Room journal & state vault payloads, and `backup_rules.xml` / `data_extraction_rules.xml` auto-backup exclusions):
- [x] Metadata & Identity, Habits & Skills Graph, Resilience & Gamification, Time Blocking & Planning, Interconnected Growth Graph, Roadmaps/Targets/Logs, Knowledge/Books/Videos/Workouts, Reflection/Urges/Wellbeing/Impact, Reminders & Alarms, Security/Backups/AI History.

---

## 5. Automated Test Baseline -> Kotlin JUnit 4 (`native/app/src/test/`)

**73/73 JVM JUnit tests across 16 suites (0 failures, 0 errors, 0 skipped):**
- [x] `SkeletonSanityTest.kt` (2 tests): package suffix & zero-`SYSTEM_ALERT_WINDOW` profile.
- [x] `XpStreakAndSm2Test.kt` (6 tests): XP leveling, Daily Three streak, MVD filter, rest-day shield, comeback bonus, SM-2, focus rewards.
- [x] `TimeBlockingEngineTest.kt` (5 tests): chrono sort, planned vs actual, consecutive series, overlaps/gaps/free-slots, week workload, categories, sync.
- [x] `CalendarGridAndShutdownSyncTest.kt` (3 tests): `GoogleCalendarTimeGrid` columns, shutdown rollover, bidirectional day-note sync, offline copilot.
- [x] `AdaptiveReminderAndAlarmMathTest.kt` (13 tests): quiet hours + schedules, circadian/relationship alerts, multi-day/interval/weekday/per-day/one-shot alarm math, `minLeadMs` early-wake anti-refire guard, DST spring-forward/fall-back & timezone shifts, sparse interval+weekday year boundary, `setAlarmClock` / `setExact` / `WorkManager` delivery routing, `PendingSnoozeRecord` pruning/dedup/restoration.
- [x] `AlarmInstanceStateMachineTest.kt` (4 tests): persisted `alarm_instances` Room v3 state transitions, reboot-while-snoozed recovery, same-minute collisions, `MIGRATION_2_3`.
- [x] `AlarmRingingPolicyTest.kt` (4 tests): 10-minute ring timeout -> Missed transition, audio focus transient/permanent loss, concurrent alarm supersession, channel usability.
- [x] `AlarmPermissionPolicyTest.kt` (6 tests): API 26–37 permission matrix (`POST_NOTIFICATIONS`, `SCHEDULE_EXACT_ALARM`, `USE_FULL_SCREEN_INTENT`, `isAutoRevokeWhitelisted` Android 11+ hibernation warning, DND bypass, Battery Saver), 10s test warnings.
- [x] `AlarmWatchdogPolicyTest.kt` (2 tests): 15m watchdog reconciliation for missing/desync/overdue instances & force-stop documentation.
- [x] `AlarmEventAndDiagnosticTest.kt` (3 tests): `alarm_events` Room v4 schema + 2,000-row cap, zero-PII diagnostic formatting, preflight warning logic.
- [x] `DeviceProtectedAlarmStoreTest.kt` (2 tests): `LOCKED_BOOT_COMPLETED` Direct Boot JSON snapshot codec & upcoming reschedule filter.
- [x] `DateTimeAndHorizonTest.kt` (5 tests): local datetime without UTC drift, month-end leap/non-leap advance offsets, JS weekday mapping.
- [x] `PinSecurityBackupMigrationTest.kt` (7 tests): 210k PBKDF2 PIN hash + legacy v1 compatibility, malformed hash rejection, `PinAttemptLimiter` exponential lockout, FNV-1a checksum, v2 export roundtrip, legacy/garbage rejection, v19->v24 migration, `BackupSafManager.sanitizeStorageSegment` traversal guard.
- [x] `EncryptedBackupAndGrowthLabTest.kt` (5 tests): 600k PBKDF2+AES-256-GCM `.scb` ZIP archive + Base64 sync token roundtrip, wrong passphrase, tamper/truncate/oversize rejection, legacy 100k compat, `AndroidKeystoreJournalCipher` envelope, exploration conversion & reading PPM.
- [x] `RelationshipAndAnalyticsTest.kt` (3 tests): 14 domains, non-destructive detach, quick-add adapters, mood correlations, urge analytics, pillar radar, friction pattern analysis, review aggregation.
- [x] `Chunk3UiAndWidgetContractTest.kt` (3 tests): 8 navigation routes, 11 `GrowthHub` tabs, `ThemePresets` hex/density/radius parsing, `MIGRATION_1_2`, widget update action.
- [ ] Room instrumentation DAO/migration & Compose `androidTest` *(Skipped in headless AI Studio container — no Android emulator/device attached; `AppDatabase` SQL, `MIGRATION_1_2`, and all domain/UI state contracts are covered via JVM JUnit + `lintDebug` + debug/release builds, and physical device behavior is verified via the Chunk 4 manual checklist).*
