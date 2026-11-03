# BloomQuest — Testing & Verification Guide

**Document Authority:** Section 10 & 11 of BloomQuest Canonical Product Specification  
**Test Framework:** Node.js 22 built-in `node:test` + TypeScript execution via `tsx`  
**Execution Standard:** Zero Regressions, Automated Baseline Verification before and after every task  

---

## 1. Quick Test Commands

| Command | Target | Success Criteria | Duration |
|---|---|---|---|
| `npm test` | Automated pure-logic unit test suite | 22/22 tests passing, 0 failures | ~210 ms |
| `npm run lint` | TypeScript type-checker (`tsc --noEmit`) | Clean exit, 0 errors | ~2.5 s |
| `npm run build` | Production Vite bundle compilation | Output files written to `/dist` | ~3.8 s |

---

## 2. Automated Test Suite (`tests/regression-baseline.test.ts`)

The automated regression test suite protects core algorithms and calculations from silent regressions:

### Suite 1: DateUtils
- `todayStr returns YYYY-MM-DD pattern`: Asserts regex matching `^\d{4}-\d{2}-\d{2}$`.
- `daysAgoStr calculates correct offset`: Verifies subtracting days returns accurate ISO date string.
- `daysFromNowStr calculates correct offset`: Verifies forward-projecting dates.
- `daysBetween handles dates and calculates correct diff`: Verifies day difference calculations and boundary handling for invalid dates.

### Suite 2: SM2 Algorithm (Spaced Repetition Engine)
- `initial grade 5 recall sets repetitions=1, interval=1, and computes ease factor`: Validates SuperMemo-2 first-pass calculations.
- `second successful recall (repetitions=1) expands interval to 6 days`: Validates SM2 second-stage expansion.
- `third successful recall applies easeFactor multiplication`: Validates interval scaling factor ($I_{n} = I_{n-1} \times EF$).
- `failed recall (grade < 3) resets repetitions to 0 and interval to 1`: Validates penalty reset on memory lapse.
- `ease factor never drops below minimum threshold of 1.3`: Validates boundary floor constraint ($EF \ge 1.3$).

### Suite 3: Time Blocking Engine
- `generateCustomSlots generates accurate hourly range`: Verifies time slot array generation between configured bounds.
- `generateCustomSlots generates 30-minute intervals`: Verifies 30-minute sub-slot slicing.
- `formatTimeSlotLabel accurately labels 12h AM/PM strings`: Tests 24h to 12h formatting (e.g. `14:00` -> `02:00 PM`).
- `calculateEndTime calculates correct duration roll`: Tests start time + duration minutes roll over hours.
- `createInitialSeedState yields valid initial configuration`: Verifies initial time blocking engine state.

### Suite 4: Analytics Engine
- `computeAnalytics executes on seed data without throwing`: Validates full aggregation pipeline.
- `pillar percentages sum to 100 or 0 when balanced`: Validates proportional radar chart calculations.

### Suite 5: Adaptive Reminder Engine
- `generateAdaptiveReminders returns reminder items for configured state`: Validates scheduled reminder generation.
- `generateAdaptiveReminders returns empty list when settings.enabled is false`: Validates silence switch.
- `isWithinQuietHours accurately evaluates daytime vs overnight quiet windows`: Tests quiet hour boundaries including overnight spans.

### Suite 6: Seed Data Schema & Integrity
- `createInitialState contains required schema version 19`: Ensures `STORAGE_VERSION = 19`.
- `createInitialState contains core entity arrays`: Verifies existence of habits, quests, journal entries, and skills.
- `createInitialState root pillars are present and valid`: Verifies presence of Learn, Build, and Body pillars.

---

## 3. Four Non-Negotiable Regression Invariants

Before any change is declared verified, the developer or agent MUST verify:

1. **Storage Integrity (Invariant 1)**: Existing saved user data in IndexedDB (`SelfCareHeroHardwareDB`) and LocalStorage (`selfcare_hero_${variantId}_hardware_state`) must never be wiped, truncated, or invalidated. Schema migrations must be strictly backward compatible.
2. **Offline-First Resilience (Invariant 2)**: Core planning, tracking, wave meditation, audio synthesis, and analytics must function with zero network access. No remote CDN links or API calls may be introduced.
3. **Execution Scope Discipline (Invariant 3)**: Only the currently authorized task ID may be worked on. Unrelated refactoring, screen restyling, or feature insertion is strictly forbidden.
4. **Clean Verification Pipeline (Invariant 4)**: `npm test`, `npm run lint`, and `npm run build` must all pass without errors or suppressed exceptions.

---

## 4. Manual Regression Test Procedures (REG-01 through REG-15)

Refer to `/REGRESSION_TEST_BASELINE.md` for full step-by-step reproduction instructions for all 15 manual QA checks:
- **REG-01**: Daily Pillar Checkbox Toggle & XP Award
- **REG-02**: Weekly Quest Progress & Claim
- **REG-03**: Urge Surfing 10-Minute Sine Wave & Audio Completion
- **REG-04**: Somatic Breath Pacer & Box Breathing Cycle
- **REG-05**: Muscle Heat Map & Calisthenics Exercise Logger
- **REG-06**: Spaced Repetition Active Recall Deck (SM-2)
- **REG-07**: Time Blocking Grid & Slot Creation
- **REG-08**: Radial Mind Map Visualizer & Node Inspection
- **REG-09**: Franklin 13-Virtues Evening Ledger
- **REG-10**: Offline AI Copilot & Blueprint Download
- **REG-11**: Adaptive Reminder Center & Audio Chime Test
- **REG-12**: 10-Slot Snapshot & Restore Guard
- **REG-13**: Salted PIN Privacy Lock
- **REG-14**: Emergency "Reset Day" Low-Energy Mode
- **REG-15**: Full JSON Export & Re-import
