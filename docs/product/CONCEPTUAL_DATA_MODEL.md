# Cairn — Conceptual Data Model Specification

**Document Status:** **`PROVISIONAL` — DESIGN & SPECIFICATION ONLY.**  
**Protected Invariant:** **Zero changes to Room schema version `5`** (`AppDatabase.kt`, `Entities.kt`, `native/app/schemas/com.selfcarehero.nativeapp.data.AppDatabase/5.json`). This document defines the **conceptual target model** and how it maps cleanly to existing storage without a destructive wipe.

---

## 1. Existing Persistence Reality (`VERIFIED FACT`)

- **Native Android (`AppDatabase.kt`, v5, `SanctuaryDao.kt` = `74` functions):**
  - `13` Room tables: `skill_nodes`, `xp_events`, `time_blocks`, `alarm_reminders`, `future_plans`, `learned_items`, `journal_entries`, `friction_logs`, `state_vault`, `alarm_instances`, `alarm_events`, `companion_stores`, `ecosystem_feed`.
  - **Architectural hazard:** `state_vault.fullStateJson` (`Entities.kt:145-151`) stores the **entire `AppState` JSON blob** alongside the normalized tables, plus `companion_stores` stores arbitrary keyed JSON blobs — creating dual-source-of-truth drift risk!
  - Strong security assets: `AndroidKeystoreJournalCipher`, `SettingsDataStore`, `DeviceProtectedAlarmStore`, `allowBackup="false"`.
- **Web Companion (`src/store/AppStore.tsx`):**
  - **Plaintext `localStorage`** fragmented across **5+ keys**: `cairn_unified_state_v28` (migrates `v27`), `cairn_toolkit_matrix_v1`, `cairn_toolkit_decision_v1`, `SOUND_PREF_KEY`, `cairn_ai_hub_v3`, plus timestamped `_corrupt_backup_*` quarantine keys.

---

## 2. Conceptual Entity Relationship Diagram (`PROPOSED DESIGN`)

```mermaid
erDiagram
    USER_PREFERENCES ||--o{ OPTIONAL_PACK_STATE : toggles
    DEVELOPMENT_GOAL }o--o{ SKILL : targets
    DEVELOPMENT_GOAL }o--o| LEARNING_PATH : follows
    LEARNING_PATH ||--|{ LESSON : orders
    SKILL ||--o{ SKILL : "parentId (tree)"
    SKILL ||--o{ LESSON : teaches
    LESSON ||--o{ RESOURCE : cites
    LESSON ||--o{ PRACTICE_SESSION : rehearsed_by
    SKILL ||--o{ HABIT : reinforced_by
    HABIT ||--o{ REMINDER : schedules
    SKILL ||--o{ APPLICATION_ATTEMPT : applied_in
    SKILL ||--o{ NOTE : annotated_by
    NOTE ||--o| REVIEW_CARD : spawns
    REVIEW_CARD ||--o{ PROGRESS_EVIDENCE : emits
    PRACTICE_SESSION ||--o| PROGRESS_EVIDENCE : emits
    APPLICATION_ATTEMPT ||--o| PROGRESS_EVIDENCE : emits
    LESSON ||--o| PROGRESS_EVIDENCE : emits
    JOURNAL_ENTRY }o--o{ SKILL : links
```

---

## 3. All 13 Conceptual Entities

| Entity | Purpose | Important Fields | Relationships | Owner | Lifecycle | Persistence (Native / Web) | Deletion Behavior | Backup / Offline |
|---|---|---|---|---|---|---|---|---|
| **1. `UserPreferences`** | Comfort, theme, onboarding, caps, optional toggles | `onboardingCompleted`, `lowEnergyMode`, `recallDailyCap` (`3`), `themeId`, `darkMode`, `fontPreset`, `showOptionalXp` (`OFF` default, `OD-08`), `showCalendarView` (`OD-09`), `pinEnabled`, `flagSecure`, `lastActiveDate` | 1:1 local profile | Settings slice | Singleton; updated directly | `SettingsDataStore` / `AppStore` | Reset restores defaults; never deletes user records | Included (excl. device-bound Keystore key) / **100% offline** |
| **2. `DevelopmentGoal`** | Plain-language focus (*"Speak calmer"*) | `id`, `title`, `whyItMatters`, `areaId`, `linkedPathId?`, `status` (`ACTIVE`/`PAUSED`/`ACHIEVED`/`ARCHIVED`), `createdAt`, `updatedAt` | Links `LearningPath` & `Skill`s | Goals/Progress slice | Active → Paused → Archived | `future_plans` or `companion_stores` / `AppStore` | Soft-archive default; hard delete preserves child evidence | Included / **100% offline** |
| **3. `Skill` (incl. Path/Subskill/Technique)** | Core growth tree node | `id`, `parentId?`, `kind` (`AREA`/`SKILL`/`SUBSKILL`/`TECHNIQUE`/`CONCEPT`), `title`, `icon?`, `packId?`, `archived`, `sortOrder` | Self-tree (`parentId`); links Lessons, Habits, Notes, Evidence | Learn slice | Created by user/pack → Archived | `skill_nodes` / `AppStore` | Archive preserves history; deleting parent requires explicit promote-children vs cascade choice (**no orphans!**) | Included / **100% offline** |
| **4. `LearningPath`** | Ordered sequence of lessons & drills | `id`, `title`, `summary`, `targetPace` (`GENTLE`/`STEADY`/`FLEXIBLE`), `status` (`AVAILABLE`/`ACTIVE`/`PAUSED`/`COMPLETED`), `currentLessonId?`, `packId?`, `source` (`BUNDLED`/`CUSTOM`) | Orders `Lesson`s; referenced by `DevelopmentGoal` | Learn slice | Preview → Active → Paused/Complete | Bundled read-only JSON + progress in `companion_stores` (or v6 table later) | Pausing/removing keeps all past `ProgressEvidence` & `Note`s | Progress backed up; bundled content shipped in APK / **100% offline** |
| **5. `Lesson`** | Short offline-readable unit | `id`, `pathId?`, `skillId`, `title`, `goalText`, `bodyMarkdown` (≤ 250w), `exampleScript`, `practicePromptId?`, `microChallengeText?`, `orderIndex` | Belongs to `Skill`/`Path`; cites `Resource`s | Learn slice | Static bundled or user-created | Bundled JSON / `learned_items` metadata | Deleting user lesson preserves spawned `Note`s & `ProgressEvidence` | User lessons backed up / **100% offline** |
| **6. `Resource`** | Book card, external video link (`OD-04`), or Playbook script | `id`, `type` (`BOOK`/`VIDEO_LINK`/`SCRIPT`/`USER_LINK`), `title`, `authorOrSource?`, `externalUrl?` (`https://` validated!), `offlineSummary`, `skillId?`, `isBundledScript`, `createdAt` | Referenced by `Lesson` / `Skill` | Library slice | Added → Read/Used → Archived | `learned_items` / `companion_stores` / `AppStore` | Deleting unlinks from Lesson without deleting user `Note`s | Included / Summaries & scripts **100% offline**; external URLs require network |
| **7. `PracticeSession`** | Logged timed active drill | `id`, `skillId`, `lessonId?`, `exerciseTitle`, `variant` (`MINIMUM`/`STANDARD`/`STRETCH`), `durationSec`, `selfFeel` (`RUSHED`/`OKAY`/`STEADY`), `shortNote?`, `completedAtMs` | Emits `PRACTISED` `ProgressEvidence` | Practice slice | Immutable history record | `companion_stores` or future additive table (`v5→v6`) | User delete removes session + recomputes derived stage | Included / **100% offline** |
| **8. `ApplicationAttempt`** | Off-phone real-world try | `id`, `skillId`, `lessonId?`, `promptText`, `outcomeNote?`, `difficultyFeedback` (`EASIER`/`GOOD`/`TOO_HARD`), `occurredAtMs`, `linkedJournalId?` | Emits `APPLIED` `ProgressEvidence`; optional link to `JournalEntry` | Practice/Progress slice | Immutable (editable note) | `companion_stores` or future `v6` table | Deleting recomputes derived skill stage cleanly | Included / **100% offline** |
| **9. `JournalEntry`** | Encrypted private reflection | `id`, `dateStr`, `moodLevel` (`1..5`), `feelingChips[]`, `promptId?`, `bodyText` (**encrypted at rest on Android!**), `cbtReframeJson?`, `tags[]` (`WIN`/`FRICTION`/`LESSON`), `linkedSkillIds[]`, `updatedAtMs` | Optional soft link to `Skill` / `ApplicationAttempt` | Journal slice | Draft → Saved → Edited → Deleted | `journal_entries` (Keystore AES) / Web plaintext `localStorage` (`OD-05`) | Explicit confirm; deletes entry **only** (never deletes linked `Skill`) | Encrypted inside `.scb` / **100% offline** |
| **10. `Note`** | Reusable learning takeaway (consolidates `Fieldbook`/`Atlas` pending `OD-10`) | `id`, `skillId?`, `resourceId?`, `lessonId?`, `title?`, `body`, `feynmanPrompt?`, `createdAtMs`, `updatedAtMs` | Optional 1:1 `ReviewCard` | Library/Notes slice | Active → Archived → Deleted | `companion_stores` / `learned_items` | Deleting asks whether to keep/delete linked `ReviewCard` | Included / **100% offline** |
| **11. `ReviewCard` (SM-2)** | Single spaced-recall item | `id`, `noteId?`, `skillId`, `prompt`, `answer`, `repetitions`, `easeFactor` (`>= 1.3`, bounded), `intervalDays` (`1..max`), `nextReviewDate`, `archived` | Emits `RECALL_PASSED` `ProgressEvidence` | Recall slice (1 canonical SM-2 engine!) | Active → Rated → Archived | `learned_items` / `AppStore` | Soft-archive preserves history | Included / **100% offline** |
| **12. `ProgressEvidence`** | **Canonical source of truth for skill stage!** | `id`, `skillId`, `type` (`EXPLORED`/`PRACTISED`/`APPLIED`/`RECALL_PASSED`), `sourceEntityType`, `sourceEntityId`, `occurredAtMs`, `variant?` | Derived from `Lesson`, `PracticeSession`, `ApplicationAttempt`, `ReviewCard` | Progress slice (append-oriented) | Written on real action; never faked by XP/sliders! | Future additive `v6` table (or derived projection over existing Room tables!) | Recomputed deterministically when source record is deleted | Included / **100% offline** |
| **13. `Habit` & `Reminder` & `OptionalPackState`** | Repeatable scaled habit (`LifeSystem`), decoupled alarms, pack toggles | **Habit:** `id`, `skillId?`, `minimum`, `standard`, `stretch`, `ifThenAnchor`, `fallbackPlan`, `activeDays`, `paused`. **Reminder:** `id`, `scope` (`ESSENTIAL_ALARM` vs `PRACTICE_NUDGE`), `times`, `deliveryMode`, `enabled`, `linkedHabitId?`. **Pack:** `packId`, `enabled`, `enabledAtMs` | `Habit` may link `Reminder`; **`ESSENTIAL_ALARM` strictly isolated from streaks/AI!** | Habits & Alarms slices | Active → Paused → Archived | `skill_nodes`/`companion_stores` + `alarm_reminders`, `alarm_instances`, `alarm_events` + `DeviceProtectedAlarmStore` | Pausing/deleting a Habit **never** deletes an `ESSENTIAL_ALARM`! | Included (alarms re-scheduled on restore!) / **100% offline** |

---

## 4. Data Integrity Rules (Preventing Duplication, Drift, Orphans & Loss)

1. **Single Authoritative Stage Formula:** Skill stage (`Unstarted`..`Consistent`) is **always computed** from `ProgressEvidence` rows — never stored as an editable slider or duplicated counter!
2. **Eliminate Dual Source of Truth Gradually:** Target **per-slice repository ownership** (normalized Room tables authoritative for hot collections; `state_vault.fullStateJson` treated as versioned backup/migration snapshot only — **phased migration later, NOT a big-bang rewrite**).
3. **Referential Hygiene Without Rigid Broken Cascades:** Deleting a `Resource`, `Lesson`, or `Habit` uses **soft-nullable links** (`sourceEntityId` + title snapshot if needed) or **Archive-first** default so historical `JournalEntry` and `ProgressEvidence` records are never silently wiped.
4. **Hard Alarm Isolation Invariant:** `ESSENTIAL_ALARM` (`wake-up`, `medicine`) is stored separately in `alarm_reminders` + `DeviceProtectedAlarmStore` (Direct Boot) and **never** mutated by learning paths, pack toggles, comeback resets, or AI suggestions.
5. **Fail-Closed Encryption & Corruption Quarantine:** On Android Keystore decryption failure or malformed JSON backup, **never** overwrite stored bytes with empty seed state — preserve raw payload and expose explicit recovery UI (`/settings/backup`).
6. **Pre-Import Snapshot & Unknown-Key Tolerance:** Any `.scb`/JSON restore first writes an automatic local restore point; JSON deserializers must set `ignoreUnknownKeys = true` so older/newer backups survive retired fields (`plugins/`, `harness/`).
7. **Idempotent First-Launch Seeding:** Onboarding seeds use deterministic pack-scoped IDs inside one transaction so killing the app mid-onboarding never duplicates items.
8. **Sensitive Data Separation:** Unlocked private `JournalEntry` text is **never** placed in `SavedStateHandle`, notification extras, crash logs, or intent payloads.
