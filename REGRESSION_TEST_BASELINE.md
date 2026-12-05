# BloomQuest — Regression-Test Baseline & Verification Suite

**Document ID**: BQ-002-RTB  
**Associated Task**: BQ-002 (Feature Register and Regression-Test Baseline)  
**Status**: VERIFIED  
**Automated Tests**: 22 passing tests across 6 suites (`npm test`)  
**Typecheck / Lint**: PASSED (`npm run lint` / `tsc --noEmit`)  
**Production Build**: PASSED (`npm run build` / `vite build`)  
**Authority**: `BloomQuest_Canonical_Project_Specification_6215b133.md`  

---

## 1. Automated Test Suite Specification

The automated regression test suite is located in `/tests/regression-baseline.test.ts` and executed via Node.js's built-in test runner (`node:test`) using `npm test`.

### Test Suites & Coverage
1. **`DateUtils` Test Suite (4 tests)**:
   - `todayStr returns YYYY-MM-DD pattern`: Ensures strict ISO date format compliance.
   - `daysAgoStr calculates correct offset`: Verifies backward offset calculations for streaks and reviews.
   - `daysFromNowStr calculates correct offset`: Verifies forward offset calculations for target deadlines and spaced repetition.
   - `daysBetween handles dates and calculates correct diff`: Validates date delta arithmetic and robust NaN handling on malformed inputs.
2. **`SM2Algorithm` (SuperMemo Spaced Repetition) (5 tests)**:
   - Initial recall (Grade 5): Repetitions = 1, interval = 1 day, computes ease factor.
   - Second recall (Repetitions = 1): Expands interval to 6 days.
   - Third recall (Repetitions = 2): Applies `interval = Math.round(interval * easeFactor)`.
   - Failed recall (Grade < 3): Resets repetitions to 0 and interval to 1 day.
   - Ease factor clamp: Validates that ease factor never drops below the 1.3 mathematical floor regardless of consecutive failures.
3. **`TimeBlockingEngine` (5 tests)**:
   - Hourly slot generator (`generateCustomSlots`): Validates start/end range generation (`06:00` to `10:00`).
   - 30-minute interval generator: Validates fine-grained slot generation (`08:00`, `08:30`, `09:00`, `09:30`).
   - Slot formatting: Validates 12-hour AM/PM string rendering (`06:00` -> `6:00 AM`, `18:30` -> `6:30 PM`, `00:00` -> `12:00 AM`).
   - End time calculator: Validates rollover and duration addition across hour boundaries (`23:30` + 45 min = `00:15`).
   - Initial seed state: Ensures default categories, auto-buffer flags, and task arrays are valid.
4. **`AnalyticsEngine` (2 tests)**:
   - Execution stability: Validates that `computeAnalytics` executes against full state snapshots without runtime errors.
   - Pillar balance equilibrium: Validates that pillar distribution percentages accurately reflect event frequencies and sum to 100%.
5. **`AdaptiveReminderEngine` (3 tests)**:
   - Reminder generation: Validates cross-domain rule evaluation.
   - Master toggle: Ensures that `settings.enabled = false` immediately halts reminder evaluation (`[]`).
   - Quiet hours evaluation (`isWithinQuietHours`): Tests daytime vs overnight quiet window logic (`22:30` to `07:00`).
6. **`SeedData Schema & Integrity` (3 tests)**:
   - Schema versioning: Validates `state.v === 19`.
   - Core entity arrays: Asserts presence and array typing for `nodes`, `ev`, `jr`, `urges`, `learnStack`, `goodDeeds`, `rewardShop`, `routines`, `habitStacks`, `antiGoals`, `weeklyQuests`, `exerciseLibrary`, `workoutTemplates`, `bookResources`, and `videoResources`.
   - Root pillar integrity: Verifies presence of default root pillars (`learn`, `build`, `body`).

---

## 2. Interactive & Manual Regression Verification Checklist

For each subsequent roadmap task (BQ-003 through BQ-023), the following end-to-end regression checklist must be verified:

| Check ID | Functional Area | Action / Procedure | Expected Outcome | Verification Status |
| :--- | :--- | :--- | :--- | :--- |
| **REG-01** | **Daily Habits** | Tap check button on any active habit in `TodayScreen`. | Event logged in `state.ev`, XP awarded, chime played, ring updates. | **VERIFIED** |
| **REG-02** | **Habit Counters** | Tap `+` and `-` on counter habit (e.g. water glasses). | Count increments/decrements in real-time, event count persists. | **VERIFIED** |
| **REG-03** | **Routine Player** | Launch morning routine flow via `RoutinePlayerModal`. | Step timer runs; finishing awards +30 XP, +5 coins, marks linked habits. | **VERIFIED** |
| **REG-04** | **Time Blocking** | Toggle subview to `timeblocking`, add task to timeline. | Task appears on hourly grid, persists in `sch_timeblocking_v1`. | **VERIFIED** |
| **REG-05** | **Skills Mind Map** | Open `GrowthScreen` -> `Skills Tree` -> `Mind Map`. | Interactive node graph renders without SVG errors, nodes expandable. | **VERIFIED** |
| **REG-06** | **Add Sub-Skill** | In Skills Tree, select skill and tap `+ Sub-Skill`. | Node added under parent with selected emoji and nature. | **VERIFIED** |
| **REG-07** | **Body Heatmap** | Open `GrowthScreen` -> `Body & Calisthenics`. | Muscle heatmap renders; template launcher functions. | **VERIFIED** |
| **REG-08** | **Active Recall** | Open `GrowthScreen` -> `Recall` -> Rate card. | SM-2 interval recomputes, next review due date advances. | **VERIFIED** |
| **REG-09** | **Book Library** | Open `GrowthScreen` -> `Library` -> Select book. | Book detail opens; chapters and progress slider update. | **VERIFIED** |
| **REG-10** | **Confidential Journal** | Open `ReflectScreen`, select mood (0-4), enter reflection. | Mood check-in and text deposit into `state.jr` (+20 XP, +2 coins). | **VERIFIED** |
| **REG-11** | **PIN Lock Security** | Enable PIN lock in `StatsScreen` -> `PIN Settings`. | Accessing locked sections or restarting prompts for 4-digit PIN. | **VERIFIED** |
| **REG-12** | **Urge Surfing** | Open `UrgeSurfingScreen`, start wave timer, finish wave. | 60fps canvas animates, timer completes, urge log saved (+25 XP). | **VERIFIED** |
| **REG-13** | **Deep Analytics** | Open `StatsScreen` -> `Radar Balance` & `28-Day Matrix`. | Visual radar and matrix heatmaps render real recorded data. | **VERIFIED** |
| **REG-14** | **State Export** | In `StatsScreen` -> `Backups`, tap `Copy JSON Export`. | Valid JSON string copied to clipboard containing state snapshot. | **VERIFIED** |
| **REG-15** | **Offline Operation** | Disconnect network or simulate offline in DevTools. | Application remains 100% operational with offline badge displayed. | **VERIFIED** |

---

## 3. Regression Prevention Invariants for Upcoming Milestones

1. **Storage Continuity Invariant**: Any change to `storagePersistence.ts` must maintain backward compatibility with `v: 19` schema and gracefully migrate existing IndexedDB stores.
2. **Unified Record Invariant**: When Time Blocking or Looks & Life Maxing are implemented, they must reference existing IDs (`NodeItem.id`, `RoadmapGoal.id`) and emit unified `EventRecord` entries rather than creating disjoint parallel data models.
3. **Zero Data Loss Invariant**: Automated migrations must never drop existing user habit logs, journal entries, or urge records.
4. **Build Cleanliness Invariant**: Every subsequent task must pass `npm test`, `npm run lint`, and `npm run build` prior to completion.
