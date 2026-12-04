# Time Blocking Slice 2 — Past-Time Logging Data & Migration Proposal (`APPROVED — Option A — Implemented`)

**Status:** `APPROVED — Option A — Implemented` (`DEC-020`, resolving `OPEN-009`)  
**Date:** `2026-12-03`  
**Authoritative Target:** `native/` (`io.github.mobinis.cairn`, `com.selfcarehero.nativeapp`, `versionCode = 36`, `versionName = "3.5.0"`, Room `version = 4`, `BackupEngine.STORAGE_VERSION = 25`)  
**Reference Preview Surface:** `src/` (`STORAGE_VERSION = 25`)  
**Related Specs & Boundaries:**
- `public/assets/aistudio/Dedicated_Batch__Time_Blocking_Usability_and_Track__2__e93cb91a.md` (lines 90–126, 252–291, 322–335)
- `public/assets/aistudio/time-blocking-phase8-visual-v2_d4a1b3b4.html`
- `AI_PROTECTED_BOUNDARIES.md` (§2 Protected Persistence, Migrations, Security & User Data)
- `docs/CURRENT_DATA_AND_MIGRATIONS.md`
- `docs/BATCH8_MIGRATION_AND_DESIGN_PROPOSAL.md` (`OPEN-008`, currently `DEFERRED`)

---

## 1. Gate Finding (`CONFIRMED` from Source — Why Implementation Stopped)

Slice 2 (**Past-Time Logging**) **cannot** be implemented cleanly on the existing schema without modifying protected persistence/model/backup boundaries (`AI_PROTECTED_BOUNDARIES.md` §2) or degrading data integrity.

### 1.1 Current Field Inventory (`CONFIRMED`)
1. **`UnplannedTimeLog` (`Models.kt:895-907` & `src/types/index.ts:1002-1014`):**
   - Stores **only** `id`, `date`, `startTime`, `endTime`, `durationMinutes`, `title`, `category`, `notes`, `createdAt`, `hasConflictWithPlanned`, `conflictDetails`.
   - **Missing Slice 2 concepts:**
     - Exact vs. approximate precision & period (`timePrecision`, `timePeriod`: `"morning" | "afternoon" | "evening" | "night" | "anytime"`).
     - Origin & non-destructive entity linkage (`origin`: `"planned" | "unscheduled" | "existing_task"`, `linkedBlockId`, `linkedTaskId`).
     - Actual execution narrative & completion nuance (`whatWasDone`, `outcome`, `partialCompletionPercent`).
     - Interruption & friction (`interrupted`, `frictionTags`, `frictionReason`).
     - Next adjustment (`nextAdjustment`).
     - Non-destructive correction metadata (`updatedAt`, `editHistory`).
2. **`TimeBlockTask` (`Models.kt:853-892` & `src/types/index.ts:955-1000`):**
   - Supports single-block execution fields (`actualStartTime`, `actualEndTime`, `actualDurationMinutes`, `actualActivity`, `actualNotes`, `outcome`, `contextReason`, `blockedBy`, `replacedByActivity`, `checkInStatus`, `checkInCompletedAt`), **but** lacks `timePrecision`, `timePeriod`, `nextAdjustment`, `updatedAt`, and `editHistory`, and cannot store standalone `unscheduled` / `existing_task` past logs or multiple historical partial/recovery logs without duplicating or mutating planned blocks.
3. **`FrictionLogEntry` (`Models.kt:1141-1153`):**
   - Stores only `{ id, taskId, taskTitle, timeBlockId, reason, customNote, note, scheduledTime, timestamp, actionTaken, snoozeDurationMinutes }` (`actionTaken` = `'snooze' | 'miss' | 'dismiss'`). Not a retrospective activity log.

### 1.2 False-Precision & Analytics Hazards Verified in Current Code (`CONFIRMED`)
If approximate past logging omits `startTime` / `endTime` (`""`) on the current unextended `UnplannedTimeLog`:
- `DateTimeUtils.parseTimeMinutes("")` (`DateTimeUtils.kt:153`) and `timeBlockingEngine.ts:656` silently return `9 * 60` (**fabricating `09:00`**).
- `TimeBlockingAnalytics.computeDayTimeSpentOverview` (`TimeBlockingAnalytics.kt:255-266`) and `buildDayAllocationSegments` (`TimeBlockingAnalytics.kt:348-360`) feed that fabricated `09:00` into overlap deduplication and the 24-hour allocation strip.
- Web `timeBlockingAnalytics.ts:85` (`resolveUnplannedInterval`) defaults blank `startTime` to `'12:00'` (**fabricating noon**).
- `SanctuaryViewModel.logUnplannedTime` (`SanctuaryViewModel.kt:1639-1641`) overwrites duration via `max(5, parseTimeMinutes(endTime) - parseTimeMinutes(startTime))`.
- `TimeBlockingScreen.kt:881` formats `"${log.startTime}–${log.endTime} • ${log.title}"`, rendering `"– • Title"` when times are blank.

### 1.3 Why Workarounds Were Rejected
- **Zero field overloading:** Encoding structured fields (`origin`, `timePrecision`, `friction`, `outcome`, `nextAdjustment`, `editHistory`) inside `notes` strings violates `AI_CORE_OPERATING_RULES.md` Rule 6 & Rule 9 and the explicit Slice 2 gate prohibition.
- **Zero shadow models:** Storing Slice 2 records in `localStorage`-only or preview-only state violates Rule 2, Rule 3, and the mandatory Data & Migration Gate.

---

## 2. Exact Old vs. New Schema Comparison

`UnplannedTimeLog` (`AppState.unplannedTimeLogs`) remains the **single canonical owner** of retrospective past-time logs (no second shadow list, no SQL duplication unless Option B is chosen). Planned blocks remain exclusively in `AppState.timeBlocks` (`TimeBlockTask`) and are **never** overwritten by past-time logs.

| Field | Current (`v20..v24`) | Proposed (`Slice 2`) | Semantics & Default / Migration Rule |
|---|---|---|---|
| `id` | `String = ""` | Unchanged | Deterministic ID (`upl_<epochMs>` or normalized import ID) |
| `date` | `String = ""` | Unchanged | `YYYY-MM-DD` (defaults to `todayStr` only if blank/corrupt) |
| `startTime` | `String = ""` | Unchanged | `"HH:mm"` **only** when `timePrecision == "exact"`; strictly `""` when `"approximate"` |
| `endTime` | `String = ""` | Unchanged | `"HH:mm"` **only** when `timePrecision == "exact"`; strictly `""` when `"approximate"` |
| `durationMinutes` | `Int = 0` | Unchanged | Explicit user-entered minutes (clamped `5..1440`), never silently recomputed over approximate entries |
| `title` | `String = ""` | Unchanged | Activity/task title (`"Past session"` fallback if blank) |
| `category` | `String = "admin"` | Unchanged | Category ID matching `TimeBlockingEngine` registry |
| `notes` | `String? = null` | Unchanged | Optional freeform context note |
| `createdAt` | `String = ""` | Unchanged | ISO-8601 creation timestamp (never overwritten on edit) |
| `hasConflictWithPlanned` | `Boolean? = null` | Unchanged | Computed **only** when `timePrecision == "exact"` (`false` for approximate) |
| `conflictDetails` | `String? = null` | Unchanged | Exact overlap description when `timePrecision == "exact"` |
| **`timePrecision`** | *(absent)* | `String? = null` | `"exact" | "approximate"` (`v20..v24` infer: `startTime.isBlank() -> "approximate"`, else `"exact"`) |
| **`timePeriod`** | *(absent)* | `String? = null` | `"morning" | "afternoon" | "evening" | "night" | "anytime"` (used when approximate; `null` for legacy exact logs) |
| **`origin`** | *(absent)* | `String? = null` | `"planned" | "unscheduled" | "existing_task"` (legacy `v20..v24` default to `"unscheduled"`) |
| **`linkedBlockId`** | *(absent)* | `String? = null` | Read-only reference to `TimeBlockTask.id` when `origin == "planned"` (never mutates planned window) |
| **`linkedTaskId`** | *(absent)* | `String? = null` | Read-only reference to `ConnectedTask.id` / `NodeItem.id` when `origin == "existing_task"` |
| **`whatWasDone`** | *(absent)* | `String? = null` | Concise record of actual output completed |
| **`outcome`** | *(absent)* | `String? = null` | `"completed" | "partly_done" | "interrupted" | "overran" | "blocked" | "replaced" | "abandoned"` (`null` or `"completed"` legacy) |
| **`partialCompletionPercent`** | *(absent)* | `Int? = null` | Optional `0..100` when `outcome` is `"partly_done"` or `"interrupted"` |
| **`interrupted`** | *(absent)* | `Boolean? = null` | Explicit interruption flag (separate from friction tags) |
| **`frictionTags`** | *(absent)* | `List<String>? = null` | E.g. `["distraction", "fatigue", "urgent_request", "unclear_scope", "overestimated"]` |
| **`frictionReason`** | *(absent)* | `String? = null` | Human explanation of interruption or friction |
| **`nextAdjustment`** | *(absent)* | `String? = null` | Concrete adaptation for the next similar block or tomorrow |
| **`updatedAt`** | *(absent)* | `String? = null` | ISO-8601 timestamp updated on every edit (`null` until edited) |
| **`editHistory`** | *(absent)* | `List<PastTimeEditEntry>? = null` | Append-only audit trail `{ editedAt, summary, previousDurationMinutes?, previousOutcome? }` (bounded to latest 20 entries per log) |

```kotlin
@Serializable
data class PastTimeEditEntry(
    val editedAt: String = "",
    val summary: String = "",
    val previousDurationMinutes: Int? = null,
    val previousOutcome: String? = null
)
```

---

## 3. Architectural Migration Options (`NEEDS_DECISION`)

### Option A (Recommended): Additive `Models.kt` + `src/types/index.ts` in Encrypted `state_vault` + `BackupEngine` / `STORAGE_VERSION` Bump (Zero Room SQL DDL Migration)
- **How It Persists:**
  - Keeps Room `AppDatabase` at **`version = 4`**, leaving all `11` SQL tables (`Entities.kt`, `SanctuaryDao.kt`, `SanctuaryRepository.kt`, `schemas/{2,3,4}.json`) **100% untouched**.
  - Stores extended `UnplannedTimeLog` entries inside `AppState.unplannedTimeLogs` in encrypted `state_vault` (`AndroidKeystoreJournalCipher` AES-256-GCM), matching how `systems`, `connectedDomains`, `recallAttempts`, `explorationItems`, and existing `unplannedTimeLogs` already persist.
  - Adds optional/nullable Kotlin fields to `Models.kt` (`PastTimeEditEntry`, `UnplannedTimeLog`) and matching TypeScript interfaces to `src/types/index.ts`.
  - Updates `BackupEngine` (`PinSecurityAndBackupEngine.kt`) and Web `storagePersistence.ts` + `backupRestore.ts` with idempotent normalization & backup inventory/checksum support.
- **Version Coordination Note with `OPEN-008` (Batch 8):**
  - `OPEN-008` (`docs/BATCH8_MIGRATION_AND_DESIGN_PROPOSAL.md`, currently `DEFERRED`) previously proposed `v25` for Batch 8 Slice A.
  - Because every Slice 2 field is **additive and nullable/defaulted**, incrementing `STORAGE_VERSION` `24 -> 25` (Native) & `23 -> 25` (Web) for Slice 2 makes `v20..v24` upgrades non-destructive and leaves Batch 8 Slice A cleanly ready to bump `25 -> 26` whenever approved.
- **Pros:** Minimal migration risk; zero SQL `ALTER TABLE` failures across OEM Android SQLite versions; zero impact on `RoomMigrationContractTest` or missing `schemas/1.json`; native `.scb` + Web JSON stay 1:1 symmetric.
- **Cons:** Past-time logs cannot be queried directly via raw Room SQL `WHERE` without reading `state_vault` (which `SanctuaryRepository` already decrypts on load anyway).

### Option B: Room Database `v5` Dedicated `past_time_logs` SQL Table + `MIGRATION_4_5` + `AppState` & Backup Bump
- **What Changes Beyond Option A:**
  - Bump `AppDatabase` `version = 4 -> 5`; export `native/app/schemas/com.selfcarehero.nativeapp.data.AppDatabase/5.json`.
  - Add `PastTimeLogEntity` (`past_time_logs` table with indexes on `date`, `linkedBlockId`, `origin`) to `Entities.kt`, DAO methods to `SanctuaryDao.kt`, atomic upsert/load projection in `SanctuaryRepository.kt`, and `MIGRATION_4_5` in `AppDatabase.kt`.
  - Update `RoomMigrationContractTest.kt` for `v2 -> v5` (note `schemas/1.json` remains missing for `v1 -> v5`).
- **Pros:** Direct SQL projection rows matching `time_blocks` / `friction_logs`.
- **Cons:** Modifies protected Room schema, `AppDatabase.kt`, `Entities.kt`, `SanctuaryDao.kt`, and `SanctuaryRepository.kt` for data that `SanctuaryViewModel` already holds in memory from `state_vault`.

---

## 4. Compatibility, Safety, Analytics & Edge-Case Guarantees (Both Options)

1. **Backward Compatibility (`v20..v24` JSON & `.scb` Backups):**
   - `SanctuaryJson` uses `ignoreUnknownKeys = true`; all new fields have `= null` defaults.
   - `BackupEngine.migrateToLatest()` and Web `storagePersistence.ensureCompleteSchema()` normalize `v20..v24` `unplannedTimeLogs` non-destructively:
     - Existing entries with valid `startTime`/`endTime` get `timePrecision = "exact"`, `origin = "unscheduled"`, `updatedAt = null`.
     - Existing entries with blank `startTime` get `timePrecision = "approximate"`, `timePeriod = timePeriod ?: "anytime"`, `hasConflictWithPlanned = false`.
2. **Plan-vs-Actual Immutability (`TimeBlockTask` Separation):**
   - Logging past work against a planned block (`origin = "planned"`, `linkedBlockId = block.id`) records `durationMinutes`, `whatWasDone`, `outcome`, `frictionTags`/`frictionReason`, and `nextAdjustment` on the **historical log** without rewriting `TimeBlockTask.scheduledTime`, `plannedEndTime`, `estimatedDurationMinutes`, or `notes`.
3. **Analytics Fix for Approximate Entries (Zero Fabricated Timestamps):**
   - Pure helper `TimeBlockingAnalytics.resolveLogIntervalOrNull(log)`: returns `null` whenever `timePrecision == "approximate"` or `startTime` is blank/invalid.
   - Overlap deduplication (`computeDayTimeSpentOverview` & `checkUnplannedTimeOverlap`) runs **only** on logs with a valid exact interval; approximate logs contribute their `durationMinutes` directly without fabricated `09:00`/`12:00` overlap collisions.
   - 24h `buildDayAllocationSegments` omits fabricated clock placement for approximate logs and renders them cleanly as unpinned/approximate summary time.
4. **Orphaned, Duplicate, Malformed & Partially Migrated Handling:**
   - **Orphaned Links:** If `linkedBlockId` or `linkedTaskId` references a deleted block/task, preserve the full `UnplannedTimeLog` read-only with a calm `"Original item removed"` indicator rather than deleting history.
   - **Duplicate IDs / Double-Tap Guard:** Import/migration deduplicates `unplannedTimeLogs` by `id` (keeping newest `updatedAt`/`createdAt`); UI/ViewModel prevents duplicate inserts within an in-flight/idempotent submission window.
   - **Malformed Values:** Clamp `durationMinutes` (`5..1440`), `partialCompletionPercent` (`0..100`), sanitize unknown `timePrecision`/`timePeriod`/`origin`/`outcome` enums to safe defaults, sanitize invalid `date` -> `todayStr`, invalid `"HH:mm"` on exact logs -> downgrade safely to `approximate` instead of crashing or inventing `09:00`.
   - **Idempotence & Rollback:** `migrateToLatest` is strictly idempotent; failed `.scb` or `.json` imports leave `state_vault` and `SettingsDataStore` untouched via existing pre-import restore point (`BackupSafManager`).
5. **Protected Boundaries Untouched:**
   - Zero changes to `alarms/*`, Direct Boot, `AlarmChannelManager`, FGS, `AndroidManifest.xml`, `build.gradle.kts`, signing config, PIN lock/PBKDF2, or `.scb` cipher parameters.

---

## 5. Required Verification Matrix After Decision Approval

1. **Native Kotlin Domain & Migration Tests (`TimeBlockLifecycleParityTest`, `TimeBlockingOverhaulAndCircadianTest`, `PinSecurityBackupMigrationTest`):**
   - Empty dataset; `v20..v24` backup import -> `v25` non-destructive upgrade; exact vs. approximate past-time logging (asserting blank `startTime` & zero `09:00`/`12:00` fabrication); `planned` / `unscheduled` / `existing_task` origins keeping original `TimeBlockTask` immutable; partial completion + interruption + friction + next adjustment; edit/correction appending `editHistory` + `updatedAt`; orphan/duplicate/malformed recovery; `1,000+` past log serialization benchmark.
   - *(If Option B chosen: add Room `MIGRATION_4_5` contract tests in `RoomMigrationContractTest`.)*
2. **Native Compose & Build Verification:**
   - `rememberSaveable` draft survival across process recreation; offline save/edit/reload; large-text, TalkBack, dark/light contrast, and reduced-motion checks; `:app:testDebugUnitTest`, `:app:lintDebug`, and `:app:assembleDebug` (`apksigner`/`aapt2` verified).
3. **Web Preview Parity & Protected-Boundary Checks:**
   - Align `src/types/index.ts`, `src/services/storagePersistence.ts`, `src/utils/backupRestore.ts`, `src/utils/timeBlockingAnalytics.ts`, `TimeBlockingView.tsx` past-time modal/editor + Review ledger strictly to Native behavior; verify `verify:alarm-lock` (`7/7`), `npm test`, `npm run lint`, `npm run build`, and `expensive-device-reality-audit`.

---

## 6. Approved Decision (`DEC-020` / Option A — Implemented `2026-12-03`)

- **Approved Choice:** **Option A** (additive `UnplannedTimeLog` + `PastTimeEditEntry` inside encrypted `state_vault`, `BackupEngine.STORAGE_VERSION = 25`, Web `STORAGE_VERSION = 25`, Room `v4` untouched).
- **Verified Outcomes:** Native `:app:testDebugUnitTest` (`165/165` PASS), `:app:lintDebug` (`0` errors / `85` warnings, `0` Slice 2 file issues), `:app:assembleDebug` (`app-debug.apk` `24,820,356` bytes, SHA-256 `47ad128da4f349e78eb9e9f1ad26615f40db6d7914ee4b6aba8e673b3646ddc7`), Web `verify:alarm-lock` (`7/7`), `npm test` (`336/336`), `npm run lint` (`0` errors), `npm run build` (PASS), and `expensive-device-reality-audit` (`23/23`). Release APK signing and emulator/device QA remain `BLOCKED`.
