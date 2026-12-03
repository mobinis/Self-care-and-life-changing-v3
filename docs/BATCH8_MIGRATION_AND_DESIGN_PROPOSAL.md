# Batch 8 Deep Design Review — Decision-Gate Answers & Compatibility / Migration Proposal (`NEEDS_DECISION`)

**Status:** `NEEDS_DECISION` (Gate Stop before Batch 8 Slice A code)  
**Date:** `2026-12-02`  
**Authorized Scope:** Inspect actual repository -> Answer Decision Gates `Q1–Q10` with source evidence -> Stop and deliver Compatibility & Migration Proposal before touching protected models, Room/DataStore persistence, backup/import codecs, or Slice A feature implementation.  
**Related Specs:**  
- `public/assets/aistudio/Batch_8_Deep_Design_Review_728097f6.md`  
- `public/assets/aistudio/Batch_8_Specification__Transformation__Challenge_H_22928da4.md`  
- `AI_PROTECTED_BOUNDARIES.md` & `docs/CURRENT_DATA_AND_MIGRATIONS.md`

---

## 1. Decision-Gate Answers (Verified from Source Code Only)

### Q1. Which existing entity currently owns a task, practice, goal, system, or life area?

| Concept | Native Android Owner (`native/.../domain/Models.kt`) | Web PWA Owner (`src/types/index.ts`, `src/types/systems.ts`) | Notes & Current Overlaps (`CONFIRMED`) |
|---|---|---|---|
| **Task / Time Block** | `TimeBlockTask` (`AppState.timeBlocks`, Room `time_blocks`), `ConnectedTask` (`connectedTasks`), `ConnectedTimeBlock` (`connectedTimeBlocks`) | `TimeBlockTask` (`timeBlocks`), `ConnectedTask` (`connectedTasks`), `ConnectedTimeBlock` (`connectedTimeBlocks`) | Native `BackupEngine.migrateToV22` (`PinSecurityAndBackupEngine.kt:491-503`) projects `connectedTimeBlocks` and backlog `connectedTasks` into `timeBlocks`; `TimeBlockingEngine` + `TimeBlockLifecycleEngine` are the active schedulers. |
| **Practice / Habit / Skill / Pillar** | `NodeItem` (`AppState.nodes`, Room `skill_nodes`); completions recorded in `EventRecord` (`AppState.ev`, Room `xp_events`: `{ t, d, n, c, x }`) | `NodeItem` (`nodes`), `EventRecord` (`ev`) | `SeedDataFactory.initialNodes()` (`PinSecurityAndBackupEngine.kt:568-598`) seeds 6 pillars (`learn`, `build`, `body`, `mind`, `care`, `faith`) + habits/skills/techniques/concepts. `EventRecord` only carries `(t, d, n, c, x)` and has no capacity-mode, origin, version (`minimum`/`standard`/`stretch`), friction, or outcome fields. |
| **Goal** | `ConnectedGoal` (`connectedGoals`), `RoadmapGoal` + `RoadmapStep` (`roadmapGoals`, `roadmapSteps`) | `ConnectedGoal` (`connectedGoals`), `RoadmapGoal` + `RoadmapStep` | `ConnectedGoal` links `domainId`, `habitIds`, `skillIds`, `taskIds`, and `milestones`. `RoadmapGoal` is separate inside `GrowthHub.ROADMAP`. |
| **System** | `LifeSystem` (`AppState.systems`, `Models.kt:1495-1547`) with `SystemActionLevel` (`minimum`, `standard`, `stretch`) and optional string fallbacks (`lowEnergyPlan`, `badMoodPlan`, `timePressurePlan`, `travelFallback`, `interruptionPlan`, `emergencyPlan`, `illnessOrPainPause`) | `LifeSystem` (`src/types/systems.ts`, `AppState.systems`) | Stored inside `AppState.systems` in encrypted `state_vault` (no dedicated Room table). Links `domainId`, `pillarId`, `practiceIds`, `linkedGoalIds`, `linkedTimeBlockIds`, `linkedReminderIds`. Daily execution (`SanctuaryViewModel.executeLifeSystemAction:2457`) currently only toggles `NodeItem` via `XpAndStreakEngine.toggleHabit` (which deletes today's `EventRecord` on second tap and fails silently when `practiceIds` is empty). |
| **Life Area / Transformation Direction** | `TransformationDomain` (`connectedDomains`, `Models.kt:1225-1248`, 14 canonical seeded domains in `RelationshipEngine.createInitialTransformationDomains:267-292`) + `TransformationCycle` (`transformationCycles`, `Models.kt:1350-1364`) | `TransformationDomain` (`connectedDomains`), `TransformationCycle` (`transformationCycles`) | `TransformationDomain` holds `vision`, `desiredOutcome`, `whyItMatters`, `baseline`, and cross-links (`goalIds`, `habitIds`, `skillIds`, `taskIds`, `timeBlockIds`). Stored in `state_vault` (no dedicated Room table). |
| **Friction & Activity Logs** | `FrictionLogEntry` (`AppState.frictionLogs`, Room `friction_logs`: `{ id, taskId, taskTitle, reason, actionTaken, timestamp, note }`), `ActivityRecord` (`activityRecords`), `ProgressEventRecord` (`progressEvents`) | Same fields in `src/types/index.ts` | `FrictionLogEntry` is attached to alarms/time-blocks and `LifeSystemEngine` keyword counts; `ActivityRecord` is used by workout/reading/screen-time/deeds trackers. Neither captures the shared Slice A Practice Loop fields in typed cross-platform models. |
| **Challenge / Learning / Exploration (Out of Slice A Scope)** | `WeeklyQuest`, `HabitContract`, `AntiGoalItem`, `LearnedItem` (Room `learned_items`), `LearnItem` (`learnStack`), `RecallAttempt` (`recallAttempts`), `ExplorationItem` (`explorationItems`) | Same fields in `src/types/index.ts` | Preserved intact; **do not** modify in Slice A (`Challenge` = Slice B, `Learning` = Slice C, `Exploration` = Slice D). |

---

### Q2. Which existing screen owns Today, Growth, Feynman Recall, and navigation state?

- **Native Navigation & Back Stack (`native/`):** `MainActivity.kt` owns `NavHost` (`rememberNavController()`), `rememberSaveable navHistoryRaw`, `TodayNavigationEngine` route/back stack logic, and `BackHandler`. `SanctuaryRoute` defines 8 routes (`TODAY`, `GROWTH`, `TIME_BLOCK`, `INSIGHTS`, `REFLECT`, `URGE_SURFING`, `REMINDERS`, `SETTINGS`).
- **Native Selected Growth Sub-Hub (`native/`):** `SanctuaryViewModel.selectedGrowthHub` (`SavedStateHandle` key `"growthHub"` over `12` `GrowthHub` values: `DOMAINS`, `ROADMAP`, `SYSTEMS`, `STUDIO`, `LAB`, `RECALL`, `LIBRARY`, `EXERCISE`, `RELATIONSHIPS`, `SCREENTIME`, `EXPLORATION`, `COMPOUNDING`).
- **Native Today Screen (`native/`):** `TodayScreen.kt` (Time Blocking focal strip, Quick Access Grid, Due Recall strip, Next Alert strip, More-for-today drawer, embeds `TodaysPrimaryLifeSystemCard` from `LifeSystemsSection.kt`).
- **Native Growth, Transformation Studio, Life Systems & Feynman Recall (`native/`):**
  - `GrowthScreen.kt`: dispatches `GrowthHub` tabs (`STUDIO` renders `TransformationStudioHubSection`; `SYSTEMS` renders `LifeSystemsHubSection` from `LifeSystemsSection.kt`; `RECALL` renders `FeynmanRecallHubSection` from `FeynmanRecallSection.kt`; `EXPLORATION` renders `ExplorationsHubSection`).
- **Web Reference (`src/`):** `src/App.tsx` (`activeTab` + `navHistory`), `src/screens/TodayScreen.tsx` (embeds `src/components/systems/TodaysSystemCard.tsx`), `src/screens/GrowthScreen.tsx` (renders `TransformationStudioView`, `SystemsOverviewView`, `ExplorationHubView`), `src/screens/LearnScreen.tsx` + `src/components/recall/BetaFeynmanLoop.tsx` (`Feynman Recall`).

---

### Q3. Can the Practice Loop be represented without a Room migration?

**Answer: NO — requires an approved `NEEDS_DECISION` compatibility & migration proposal before coding.**

1. **Actual Room v4 Mechanics (`CONFIRMED`):**
   - `AppDatabase.kt` (`version = 4`) has `11` tables (`Entities.kt`): `skill_nodes`, `xp_events`, `time_blocks`, `alarm_reminders`, `future_plans`, `learned_items`, `journal_entries`, `friction_logs`, `state_vault`, `alarm_instances`, `alarm_events`.
   - `SanctuaryRepository.kt:50-128` persists the **entire serialized, AES-256-GCM encrypted `AppState` JSON** in `state_vault` (`singletonKey = "primary"`, `fullStateJson TEXT`), using `SanctuaryJson` (`ignoreUnknownKeys = true`).
   - Features such as `systems`, `connectedDomains`, `transformationCycles`, `recallAttempts`, `activityRecords`, and `explorationItems` already persist inside `state_vault` (`AppState`) without separate SQL tables.
2. **Why Slice A STILL triggers the Hard-Stop Migration & Backup Gate (`CONFIRMED`):**
   - **No existing typed entity cleanly represents a `PracticeRecord`:** `EventRecord` (`t, d, n, c, x`) and `FrictionLogEntry` (`taskId, reason, note, actionTaken`) lack typed fields for `origin` (`scheduled | unscheduled | recovery | spontaneous`), `selectedVersion` (`minimum | standard | stretch | adapted | paused`), `capacityMode`, completion vs partial/stopped/paused outcome, `frictionNote`, `outcomeNote`, or `experimentId` / `practiceId`. Overloading `EventRecord.n` or stuffing untyped JSON blobs into `ActivityRecord.metadata` would violate Rule 6 & Data Safeguards.
   - **No existing typed entity cleanly represents a bounded `TransformationExperiment` + review loop:** Neither `LifeSystem` nor `TransformationCycle` has `currentSituation`, hypothesis / bounded attempt target / end date, explicit `continue | adapt | pause | retire` decision log, `retired` status distinct from `archived`, or suggestion dismissal tracking (`"not useful"`).
   - **Durable `CapacityMode` does not exist in `SettingsDataStore` or `AppState`:** `SettingsDataStore.kt` (`UserPreferencesSnapshot`) only persists booleans `mvdModeEnabled` and `lowEnergyMode`, while `TodaysPrimaryLifeSystemCard`'s 8-mode `conditionId` (`LifeSystemsSection.kt:122` / `TodayScreen.tsx:88`) is ephemeral UI state lost on process death. Extending `UserPreferencesSnapshot` / `Keys` / `AppState` modifies protected persistence boundaries (`AI_PROTECTED_BOUNDARIES.md` §2).
   - **Backup/Import & Cross-Surface Schema Boundaries are Protected:** Adding fields to `AppState` (`Models.kt`, `src/types/index.ts`), `BackupEngine` (`PinSecurityAndBackupEngine.kt`, `STORAGE_VERSION = 24`), `storagePersistence.ts` (`STORAGE_VERSION = 23`), or `backupRestore.ts` (`ExportInventorySummary` / `inventoryDiff`) touches explicitly protected files.

---

### Q4. If not, what exact migration and backup compatibility are required?

See **Section 2 (`NEEDS_DECISION` Compatibility & Migration Proposal)** below for the two explicit options (**Option A [Recommended]: `AppState` v25 inside `state_vault` + `SettingsDataStore` + Backup v25** vs **Option B: Room v5 SQL tables + `MIGRATION_4_5` + `AppState` v25**), exact field schemas, non-destructive migration rules, rollback/backup compatibility across `v20..v25`, malformed/orphan/duplicate handling, and dataset tests.

---

### Q5. Which existing reminder path can host ordinary timer notifications safely? (Deferred to Slice E)

- `AlarmChannelManager.kt` (`native/.../alarms/AlarmChannelManager.kt:1-97`) currently declares three channels:
  1. `CHANNEL_NORMAL_REMINDERS` (`"selfcare_normal_reminders_v1"`, `IMPORTANCE_HIGH`, standard sound)
  2. `CHANNEL_HARD_ALARMS` (`"selfcare_hard_alarms_v2"`, `IMPORTANCE_HIGH`, `setBypassDnd(true)`, `USAGE_ALARM`)
  3. `CHANNEL_MISSED_ALARMS` (`"selfcare_missed_alarms_v1"`, `IMPORTANCE_DEFAULT`)
- `FocusSessionModal` (`GlobalModals.kt:315-420`) currently runs purely as an in-memory Compose coroutine countdown without foreground service or notifications.
- **Safe Host Path for Future Slice E:** Introduce a dedicated ordinary timer notification channel (e.g. `"selfcare_focus_timer_v1"`, `IMPORTANCE_LOW` or `IMPORTANCE_DEFAULT`, non-DND-bypassing, non-full-screen-intent) handled by a dedicated timer notification helper that **never** registers inside `NativeAlarmScheduler.scheduleAllFromRoom()`, `AlarmReceiver`, `AlarmRingingService`, `HardAlarmActivity`, or `DeviceProtectedAlarmStore`. *(Do not create or touch any channel in Slice A.)*

---

### Q6. Which deep-alarm files and tests prove that the new features cannot interfere?

- **Protected Web Files & Lock Script:** `scripts/verify-alarm-lock.mjs` (`7/7` SHA-256 locked files under `src/`).
- **Protected Native Alarm Package (`native/app/src/main/java/com/selfcarehero/nativeapp/alarms/`):** `AlarmChannelManager.kt`, `AlarmInstanceRouter.kt`, `AlarmKlaxonPlayer.kt`, `AlarmReceiver.kt`, `AlarmRingingService.kt`, `AlarmScheduleGateway.kt`, `AlarmWatchdogWorker.kt`, `BootReceiver.kt`, `DeviceProtectedAlarmStore.kt`, `DeviceSelfTestRunner.kt`, `HardAlarmActivity.kt`, `NativeAlarmScheduler.kt`, `NudgeAlarmWorker.kt`. Notice `NativeAlarmScheduler.scheduleAllFromRoom()` reads **only** `multiDayAlarms`, `rm`, `timeBlocks` (when `reminderEnabled == true` / `hardAlarmEnabled == true`), and `futureHorizonPlans`.
- **Native Alarm & Policy Test Suites (`8` alarm suites + `LifeSystem` policy/parity suites):**
  - `AdaptiveReminderAndAlarmMathTest` (`13` tests)
  - `AlarmEventAndDiagnosticTest` (`3` tests)
  - `AlarmInstanceStateMachineTest` (`5` tests)
  - `AlarmPermissionPolicyTest` (`6` tests)
  - `AlarmRingingPolicyTest` (`4` tests)
  - `AlarmWatchdogPolicyTest` (`3` tests)
  - `DeviceProtectedAlarmStoreTest` (`3` tests)
  - `DirectBootAlarmStoreTest` (`1` test)
  - Plus `LifeSystemsParityTest` (`time block builder links system safely with zero implicit alarm mutation` asserting `reminderEnabled == false`, `hardAlarmEnabled == false`) and `LifeSystemPolicyTest` (`linkedRemindersAndFrictionSuggestionsResolveReadOnlyWithoutMutatingAlarms`).

---

### Q7. Which web and native surfaces are authoritative for each piece of data?

- **Official Maintained Product:** `native/` (Kotlin + Compose, Room `v4` `selfcare_hero_sanctuary.db` + encrypted `state_vault` + `SettingsDataStore` `selfcare_hero_settings`, `BackupEngine.STORAGE_VERSION = 24`) is authoritative for Android delivery.
- **Reference Web PWA & Preview Surface:** `src/` (IndexedDB `SelfCareHeroHardwareDB` + `localStorage` mirror, `STORAGE_VERSION = 23`) is the cross-platform reference preview. Note `native/` already leads `src/` (`v24` vs `v23` for `futureHorizonPlans`, `systems`, `timeBlockingSettings`, `recallAttempts`).
- **Per-Data Rule for Batch 8:** New Slice A models must be authored **native Android first** (`native/`), with `src/` preview updated strictly to reflect behavior that actually exists in `native/` (zero preview-only shadow stores) and bi-directional JSON/export compatibility preserved cleanly.

---

### Q8. Which current visuals are outdated because of hierarchy, not merely color or decoration?

1. **Growth Hub Grid Overload (`GrowthScreen.kt`):** Renders 12 equal-weight `GrowthHub` tiles in a dense menu grid plus an aggregate `radar.overallSymmetryScore%` header score, obscuring primary action vs optional tools.
2. **Split Plan/Direction/Action Ownership (`GrowthScreen.kt` & `LifeSystemsSection.kt`):** `STUDIO` (`TransformationDomain` + `TransformationCycle`) and `SYSTEMS` (`LifeSystem`) are visually fragmented across separate hubs alongside `DOMAINS`, `ROADMAP`, `LAB`, and `COMPOUNDING`.
3. **Crowded Today System Card (`LifeSystemsSection.kt:55-280` & `TodaysSystemCard.tsx`):** Stacks a status badge, `minimum`/`standard`/`stretch` action text, an 8-mode horizontal condition strip, adaptation prompt, linked time-block scheduling, weekly review trigger, and primary/complete controls into one tall card where condition state isn't persisted across process death.

---

### Q9. Which current features are unclear because of naming, missing explanation, or missing state feedback?

1. **Fragmented Vocabulary:** "Domains" (`DOMAINS` 6 pillars), "Transformation Studio" (`connectedDomains` 14 domains + `TransformationCycle`), "Systems" (`LifeSystem`), and "Roadmap" (`RoadmapGoal`) overlap conceptually without explaining how *Direction -> One Bounded Experiment -> Daily Practice -> Review* fit together.
2. **Ambiguous Completion vs Undoing on Today (`SanctuaryViewModel.executeLifeSystemAction:2457`):** Tapping the primary action calls `toggleHabit`, which silently removes today's `EventRecord` if tapped twice and performs **no logged practice** when a system/experiment has no linked `NodeItem`.
3. **Ephemeral Capacity / Condition Strip (`LifeSystemsSection.kt:122`):** Selecting "Low Energy" or "Illness / Pause" alters temporary preview text inside the card but does not persist globally across screens or process death (`CapacityMode` vs boolean `lowEnergyMode`).
4. **Missing Review Decision Feedback (`WeeklySystemsReviewDialog`):** Currently adjusts `minimum.title`, `trigger`, and `weeklyReviewPrompt`, with no explicit **Continue / Adapt / Pause / Retire** hypothesis decision or history preserved separately from past completions.

---

### Q10. What is the smallest vertical slice that proves the architecture before adding more screens?

**Slice A:** One **Shared Practice Loop** (`PracticeRecord` + `CapacityMode` persistence) backing **one native bounded `TransformationExperiment`** + explicit `Continue / Adapt / Pause / Retire` review + **Today integration** + offline/process-death persistence + accessibility/reduced-motion support — reusing existing `TransformationDomain` (or user-defined direction) and `NodeItem`/`EventRecord` links cleanly without creating duplicate tasks, progress scores, or alarm paths, and **without** starting Challenge Hub, Learning Hub integration, Exploration overhaul, Focus Timer notifications, or multi-reminder scheduling.

---

## 2. Compatibility & Migration Proposal (`NEEDS_DECISION` — `OPEN-008`)

Because **Q3 & Q4** confirm that Slice A cannot represent typed `PracticeRecord` logs, bounded `TransformationExperiment` review states, or durable multi-mode `CapacityMode` without modifying protected persistence/model/backup boundaries, **implementation is paused pending approval of Option A or Option B.**

### 2.1 Current Entity & Schema Inventory (`CONFIRMED`)

- **Native Room DB (`AppDatabase.kt`, `version = 4`):**
  1. `skill_nodes` (`NodeItem`)
  2. `xp_events` (`EventRecord`: `rowId, timestamp, dateStr, nodeId, countDelta, xpDelta`)
  3. `time_blocks` (`TimeBlockTask`)
  4. `alarm_reminders` (`MultiDayAlarm`, `AlertItem`)
  5. `future_plans` (`FutureHorizonPlan`)
  6. `learned_items` (`LearnedItem`)
  7. `journal_entries` (`JournalEntry`)
  8. `friction_logs` (`FrictionLogEntry`)
  9. `state_vault` (`StateVaultEntity`: `singletonKey = "primary"`, `schemaVersion`, `updatedAtEpochMs`, `fullStateJson` AES-256-GCM encrypted)
  10. `alarm_instances` (`AlarmInstanceRecord`)
  11. `alarm_events` (`AlarmEventRecord`)
- **Native DataStore (`SettingsDataStore.kt`, `selfcare_hero_settings`):** `29` keys including `mvd_mode_enabled`, `low_energy_mode`, PIN lock hashes/lockout, reminder delivery defaults, user profile/preset. **No `capacity_mode` string key exists.**
- **Portable AppState JSON:** Native `BackupEngine.STORAGE_VERSION = 24`; Web `src/services/storagePersistence.ts` `STORAGE_VERSION = 23`; encrypted `.scb` archive uses `PBKDF2WithHmacSHA256` (600k) + AES-256-GCM (`EncryptedBackupAndCopilotEngine.kt`).

### 2.2 Proposed Entity Ownership Map (Zero Duplication)

| Concern | Canonical Owner | Explicit Non-Duplication Rule |
|---|---|---|
| **Tasks / Scheduled Time** | `TimeBlockTask` (`AppState.timeBlocks`, Room `time_blocks`) | Optional `PracticeRecord.linkedTimeBlockId` / `TransformationExperiment.linkedSystemId` references; no second task list. |
| **Habits / Skills / Daily Counts** | `NodeItem` + `EventRecord` (`AppState.nodes`, `AppState.ev`) | Existing habit check-offs remain in `EventRecord`; Slice A does **not** alter `EventRecord` semantics or `state.ev`. |
| **Practice Loop Execution Evidence (NEW)** | `PracticeRecord` (`AppState.practiceRecords`) | Append-only log of actual practice attempts (`origin`, `versionUsed`, `capacityMode`, `status`, `durationMinutes`, `frictionNote`, `outcomeNote`), completely separate from plans/definitions. |
| **Bounded Transformation Experiment (NEW)** | `TransformationExperiment` (`AppState.transformationExperiments`) | Holds direction (`domainId` / custom `directionTitle`), `reason`, `currentSituation`, `hypothesis`, bounded `minimum` / `standard` / optional `stretch`, condition alternatives + explicit safety/pause plan, `status` (`active | paused | adapted | retired`), and `reviewDecisions` (`continue | adapt | pause | retire`). Leaves existing `LifeSystem` (`systems`) and `TransformationCycle` (`transformationCycles`) untouched! |
| **User Capacity Mode (NEW)** | `capacityMode: String` on `AppState` + `CAPACITY_MODE` in `SettingsDataStore` | Values: `"normal" | "low_capacity" | "low_mood" | "time_pressure" | "travel" | "recovery"`. Backward-synced with `lowEnergyMode` / `mvdModeEnabled` (`low_capacity` / `recovery` preserve legacy MVD flag compatibility without overwriting richer mode on resume). |
| **Alarms / Direct Boot / Channels / PIN / `.scb` Crypto** | **Untouched** | Zero edits to `alarms/*`, `AlarmChannelManager`, `PinSecurity`, or `.scb` cipher parameters. |

### 2.3 Migration Options for Decision (`NEEDS_DECISION`)

#### Option A (Recommended): `AppState` Schema `v25` inside Encrypted `state_vault` + `SettingsDataStore` Key + Backup `v25` (Zero Room SQL DDL Migration)
- **Why Recommended:** Mirrors the established repository architecture (`systems`, `connectedDomains`, `transformationCycles`, `recallAttempts`, and `explorationItems` all live inside encrypted `state_vault` via `AppState` without altering Room's 11 SQL tables or `v4` schema). Zero risk of Room `Migration` table-alter failures on devices upgrading from `v1..v4`, preserves Room `schemas/2,3,4.json` untouched, and aligns naturally with `.scb` & JSON cross-platform export/import.
- **Exact Proposed Changes (Only After Approval):**
  1. **`Models.kt` & `src/types/index.ts`:**
     - Add `@Serializable data class PracticeRecord(...)`, `@Serializable data class ExperimentReviewDecision(...)`, `@Serializable data class TransformationExperiment(...)`, `@Serializable data class ExperimentAlternatives(...)` (covering normal, low-capacity, low-mood, time-pressure, travel, recovery, plus explicit pause/safety note).
     - Add optional backward-compatible fields on `AppState` with empty/default fallbacks:
       - `val practiceRecords: List<PracticeRecord>? = null`
       - `val transformationExperiments: List<TransformationExperiment>? = null`
       - `val capacityMode: String? = null`
       - `val dismissedExperimentSuggestionIds: List<String>? = null`
  2. **`SettingsDataStore.kt`:**
     - Add `Keys.CAPACITY_MODE = stringPreferencesKey("capacity_mode")` and `UserPreferencesSnapshot.capacityMode: String = "normal"`.
     - `setCapacityMode(mode)`: persists exact `capacityMode`; keeps `lowEnergyMode` & `mvdModeEnabled` synced cleanly when toggling legacy MVD switch without discarding user's selected non-normal mode unless explicitly reset to `"normal"`.
  3. **`PinSecurityAndBackupEngine.kt` (`BackupEngine.STORAGE_VERSION = 25`) & `src/services/storagePersistence.ts` + `src/utils/backupRestore.ts` (`STORAGE_VERSION = 25`):**
     - `BackupEngine.migrateToV25(state)` (additive & idempotent): preserves `v20..v24` payloads losslessly, initializes `practiceRecords = state.practiceRecords.orEmpty()`, `transformationExperiments = state.transformationExperiments.orEmpty()`, infers `capacityMode = normalizeCapacityMode(state.capacityMode, state.lowEnergyMode, state.mvdModeEnabled)`, updates `ExportInventorySummary` (`experimentsCount`, `practiceRecordsCount`) and `inventoryDiff`.
     - Web `ensureCompleteSchema()` + `validateBackupPayload()` add identical defensive normalization so exported JSON stays compatible across Web Preview and Native APK.

#### Option B: Room Database `v5` SQL Projection Tables + `MIGRATION_4_5` + `AppState` `v25`
- **What Changes Beyond Option A:**
  - Bump `AppDatabase` `version = 4` -> `5`, export `native/app/schemas/com.selfcarehero.nativeapp.data.AppDatabase/5.json`.
  - Add 2 SQL entities (`transformation_experiments`, `practice_records`) in `Entities.kt`, DAOs in `SanctuaryDao.kt`, atomic inserts in `SanctuaryRepository.persistFullState`, and `AppDatabase.MIGRATION_4_5` creating both tables + indexes (`index_practice_records_experimentId`, `index_practice_records_dateStr`, `index_transformation_experiments_status`).
  - Update `RoomMigrationContractTest` for `v2 -> v5` and `v1 -> v5`.
- **Trade-off:** Enables direct indexed SQL queries on `practice_records` without decrypting `state_vault`, but **increases migration surface** inside protected `AppDatabase.kt`, `Entities.kt`, `SanctuaryDao.kt`, and `SanctuaryRepository.kt` (still zero edits to `alarms/*`, `alarm_reminders`, `alarm_instances`, `alarm_events`).

### 2.4 Data Safeguards (Applies to Both Option A and Option B)

1. **Zero Silent Reclassification:** Existing `LifeSystem` items, `TransformationCycle`s, `NodeItem`s, `EventRecord`s, and `FrictionLogEntry` rows are **never** silently deleted, archived, completed, failed, or auto-converted into `TransformationExperiment`s. Optional user-initiated linking or "Start experiment from existing domain/system" must be explicit.
2. **Rollback & Backup Restoration Path:**
   - Pre-import restore snapshot logic (`BackupSafManager` / `BackupEngine`) stays intact; failed JSON/checksum/zip imports leave existing `state_vault` and `SettingsDataStore` untouched.
   - Because `SanctuaryJson` sets `ignoreUnknownKeys = true` and `BackupEngine.validateAndPrepareImport` accepts `v20..v25`, older `v20..v24` `.json`/`.scb` backups import cleanly into `v25` with empty `practiceRecords` / `transformationExperiments` and derived `capacityMode`, and `v25` payloads retain standard `export_payload_v2` wrapping + FNV-1a checksum.
3. **Handling Orphaned, Duplicate, Malformed, and Partially Migrated Records (Pure Normalization Function):**
   - **Orphaned References:** If `PracticeRecord.experimentId` points to a missing/retired `TransformationExperiment` or `linkedDomainId`/`linkedSystemId`/`linkedTimeBlockId` is missing, preserve the `PracticeRecord` and its `experimentTitleSnapshot` read-only with `"Unlinked direction/experiment"` rather than dropping user practice history.
   - **Duplicate IDs:** Deduplicate `transformationExperiments`, `practiceRecords`, and `reviewDecisions` deterministically on import/migration, keeping the record with latest `updatedAt` / `completedAtEpochMs` (or merging distinct fields). Also guard rapid double-tap logging with an in-flight/idempotent window so one tap cannot write two identical `PracticeRecord`s.
   - **Malformed / Out-of-Range Fields:** Unknown `capacityMode`, `origin`, `selectedVersion`, `status`, or `decision` enums normalize cleanly to safe defaults (`"normal"`, `"unscheduled"`, `"minimum"`, `"paused"`, etc.); negative/zero target attempts clamp to `>= 1`; blank IDs/dates get deterministic fallback IDs (`nowMs`) and `DateTimeUtils.todayStr()`; blank titles become `"Untitled experiment"` / `"Untitled practice"`.
   - **Partially Migrated Records:** Repeated calls to `migrateToLatest()` are strictly idempotent (`migrate(migrate(x)) == migrate(x)`); interrupted writes are atomic inside `SanctuaryRepository.persistFullState` (`db.withTransaction`) and `SettingsDataStore.edit`.
4. **Required Migration & Parity Test Matrix (To Run Before Slice A Sign-Off):**
   - **Empty Dataset (`0` systems, `0` domains, `0` experiments, `0` practice records):** Clean first boot + empty-state guidance without crash.
   - **Typical Legacy Dataset (`v20..v24` backup with 14 `TransformationDomain`s, 2 `LifeSystem`s, `NodeItem`s, `EventRecord`s, `MultiDayAlarm`s):** Non-destructive upgrade verifies `v25`, `0` lost habits/events/alarms, `0` unexpected reclassifications.
   - **Large Dataset Benchmark:** `1,000+` `PracticeRecord`s + `50` `TransformationExperiment`s + `500+` `EventRecord`s round-trip through JSON `.scb` export/import + `migrateToLatest()` without OOM/hangs or duplicate IDs.
   - **Domain & Resilience Tests:** State transitions (`active`, `paused`, `adapted`, `retired`), low-capacity/low-mood/time-pressure/travel/recovery selection, explicit safety/pause path, `continue | adapt | pause | retire` review preserving past `PracticeRecord` history, duplicate-submit prevention, process-death `SavedStateHandle` + `rememberSaveable` + `SettingsDataStore` restoration, offline operation, and alarm non-interference (`NativeAlarmScheduler` & existing `44` alarm unit tests unchanged).
