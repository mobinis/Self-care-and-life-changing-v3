# SYSTEMS_AUDIT.md — Life Systems Architecture Audit

**Date:** 2026-11-22  
**Repository:** `mobinis/Self-care-and-life-changing-v3`  
**Playbook Authority:** `Self-Care Hero / BloomQuest Life Systems Implementation Playbook`

---

## 1. Executive Summary & Audit Purpose

This audit inspects the current codebase across data types, state, persistence, UI routes, alarms, and tests to establish the exact boundaries for adding a non-destructive **Life Systems** organizing layer.

The core principle:
```text
Life Area / Purpose
    ↓
Life System (Method)
    ↓
Practices (Existing NodeItems)
    ↓
Today's Action (Minimum / Standard / Stretch)
    ↓
Existing Reminders / Time Blocks
    ↓
Completion (Canonical state.ev)
    ↓
Weekly Review & Adjustment (Friction-based)
```

No existing feature is deleted. No second completion database is introduced. Existing goals, habits, skills, tasks, routines, reminders, time blocks, and reviews remain fully functional.

---

## 2. Inventory of Current Entities & Systems Ingredients

| Entity | Location | Role in Current Architecture | Life Systems Integration Strategy |
|---|---|---|---|
| `NodeItem` | `src/types/index.ts:20-50` | Habits, skills, techniques, courses (`check`, `count`, `quit`, `step`) | Referenced as **practices** via `practiceIds` in `LifeSystem`. Not duplicated. |
| `EventRecord` (`state.ev`) | `src/types/index.ts:52-58` | Canonical completion history `{ t, d, n, c, x }` | **Sole canonical completion history**. Life Systems reads `state.ev`; does NOT create `systemEvents`. |
| `RoutineFlow` (`state.routines`) | `src/types/index.ts:133-146` | Morning/evening step-by-step routines | Optional reference via `linkedRoutineIds`. |
| `HabitStackLink` | `src/types/index.ts:148-154` | Cue-to-habit anchors | Optional reference via `trigger`. |
| `TimeBlockTask` / `ConnectedTimeBlock` | `src/types/index.ts:599` & `relationships.ts` | Scheduled daily timeline intervals | Optional reference via `linkedTimeBlockIds`. |
| `AlertItem` (`state.rm`) | `src/types/index.ts:121-131` | Quick/medicine/prayer alarms | Optional reference via `linkedReminderIds`. Never altered by Life Systems. |
| `AdvancedReminder` / `MultiDayAlarm` | `src/types/index.ts:588`, `573` | Multi-day and recurring native alarm schedules | Read-only references only. No scheduling alterations. |
| `RoadmapGoal` / `ConnectedGoal` | `src/types/index.ts:557` & `relationships.ts` | Outcome targets and milestones | Optional outcome reference via `linkedGoalIds`. Goals remain optional results, not systems. |
| `MeasurableTarget` | `src/types/index.ts:560` | Metric-driven targets | Optional reference via `linkedTargetIds`. |
| `FrictionLogEntry` (`state.frictionLogs`) | `src/types/index.ts:600` | Logs why an action was missed (`low_energy`, `time`, etc.) | Read by Life Systems selectors to suggest system adjustments (`SYSTEMS_DECISIONS.md`). |
| `WeeklyReviewEntry` | `src/types/index.ts:528` | Periodic reflection & commitments | Integrated in Phase 6 to review system friction and triggers. |
| `TransformationDomain` | `src/types/relationships.ts` | 14 canonical life domains | Optional domain reference via `domainId` or `pillarId`. |

---

## 3. Boundary Map: Safe vs. Protected Files

### Protected Boundaries (READ-ONLY — NEVER TOUCH DURING LIFE SYSTEMS WORK)
As mandated by Section 35 of the Playbook (**Absolute Alarm and Reminder Safety Lock**):
- `src/services/nativeReminderBridge.ts` — Capacitor reminder bridge.
- `src/services/NativeAlarmBridge.ts` — Native alarm bridge.
- `src/utils/adaptiveReminderEngine.ts` — Adaptive reminder scheduling math.
- `src/components/reminders/*` — Alarm modals, MultiDayAlarmManager, HighPriorityAlarmModal.
- `src/services/mediaStore.ts` — Media store schema & IndexedDB handling.
- `native/` — The entire native Kotlin Android project (`minSdk 26`, `targetSdk 36`, Room v4, AlarmManager).

### Safe Boundaries for Life Systems Implementation
- `src/types/systems.ts` (New): Data types, normalization, and defaults.
- `src/types/index.ts`: Re-export systems types, optional `systems?: LifeSystem[]` in `AppState`.
- `src/services/storagePersistence.ts`: Schema migration & backup serialization (non-destructive).
- `src/utils/systemSelectors.ts` (New): Pure selectors for system status, Today selection, action levels.
- `src/components/systems/*` (New): System cards, lists, composer, detail view.
- `src/screens/GrowthScreen.tsx`: Add "Systems" as primary tab, preserving all 11 existing hubs.
- `src/screens/TodayScreen.tsx`: Add single "Today's System" card above Agenda, calling existing practice mutations.
- `src/screens/ReflectScreen.tsx`: Systems friction review section.
- `tests/systems-*.test.ts` (New): Compatibility, selector, and integration tests.

---

## 4. Storage & Schema Version Audit

- Current `STORAGE_VERSION = 23` in `src/services/storagePersistence.ts`.
- `AppState` includes `futureHorizonPlans?: FutureHorizonPlan[]` (referenced as schema v24 in comments, but safely defaulting to empty array).
- Strategy: `systems?: LifeSystem[]` will be added as an optional array on `AppState`.
- In `ensureCompleteSchema(state)`:
  ```ts
  if (!state.systems || !Array.isArray(state.systems)) {
    state.systems = [];
  }
  state.systems = state.systems.map(normalizeLifeSystem);
  ```
- This guarantees:
  1. Old saved states (versions 1-23) load with zero data loss and get `systems = []`.
  2. Any existing systems array is preserved and normalized without overwriting user data.
  3. No version bump is performed prematurely or to silence types.

---

## 5. Canonical Completion Invariant

```text
User taps "Do Minimum" on Today's System
    ↓
Look up linked practice ID (NodeItem.id)
    ↓
Call existing AppContext toggleHabit(practiceId)
    ↓
Appends EventRecord to state.ev ({ t: Date.now(), d: todayStr, n: practiceId, c: 1, x: 15 })
    ↓
Pure selector evaluates system status from state.ev
    ↓
Status updates to 'minimum_kept_alive'
```

Zero duplicate event arrays. Zero `systemEvents`. Zero desynchronization between habits and systems.
