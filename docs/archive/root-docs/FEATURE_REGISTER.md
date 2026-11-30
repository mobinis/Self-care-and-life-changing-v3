# BloomQuest — Feature Register (Canonical Baseline)

**Document ID**: BQ-002-FR  
**Associated Task**: BQ-002 (Feature Register and Regression-Test Baseline)  
**Status**: VERIFIED  
**Schema Version**: 19 (`STORAGE_VERSION = 19`)  
**Authority**: `BloomQuest_Canonical_Project_Specification_6215b133.md`  

---

## 1. System Architecture & Entry Points

BloomQuest is an offline-first personal life operating system structured around an AppContext state machine, a two-tier hardware persistence layer, and a 5-tab primary navigation hub.

### Primary Entrypoints
- **Web App Entry**: `/index.html` -> `/src/main.tsx` -> `/src/App.tsx`
- **Global Context**: `/src/context/AppContext.tsx` (Provides state, reducer mutations, XP/Coins calculation, and persistence coordination)
- **Top Bar**: `/src/components/HeaderBar.tsx` (Displays rank badge, level progress, coins balance, offline sync status, variant switcher trigger, copilot trigger, and reminder bell)
- **Bottom Navigation**: `/src/components/BottomNav.tsx` (Switches between `today`, `growth`, `reflect`, `insights`, and `urge`)
- **Global Action Tray**: `/src/components/ActionSheet.tsx` (Central `+` button triggering quick habits, breath pacer, urge logger, routine flow, or navigation)

---

## 2. Core Functional Modules & Screen Register

### 2.1 Tab 1: Today (`/src/screens/TodayScreen.tsx`)
*Purpose: Daily operational command center for habits, routines, quick actions, and time allocation.*

- **Sub-Views**:
  - `habits`: Routine checklists, daily three focus, dynamic pillar progress rings, and habit streak counters.
  - `timeblocking`: Integrated 24-hour visual schedule and task planning matrix (`/src/components/timeblocking/TimeBlockingView.tsx`).
- **Features & Triggers**:
  1. **Dynamic Pillar Progress Rings**: SVG interactive rings for all root pillars (`learn`, `build`, `body`, `mind`, `care`, `faith` + custom pillars). Clicking navigates directly to that pillar's branch.
  2. **Today's Focus Hero Card**: Surfaces the highest-priority incomplete habit with single-tap completion, streak display, and XP rewards.
  3. **Daily Checklist & Counter Habit Controls**:
     - Check habits (`k: 'check'`): Tap to toggle completion for current date (`YYYY-MM-DD`).
     - Counter habits (`k: 'count'`): `+` / `-` incremental buttons for water glasses, reading pages, sets.
     - Slider habits (`k: 'step'`): Multi-step milestone selectors.
  4. **Routine Flow Launcher**: Opens `RoutinePlayerModal` to guide step-by-step through morning/evening routines with chime sounds and automatic linked-habit completion.
  5. **Low-Energy Mode Toggle**: Filters habits down to essential survival habits (`lowEnergyEssentialIds`) with reduced friction.
  6. **Rest-Day Token Shield**: Protects streak continuity when active resting or recovering.
- **Persistence & State**:
  - Mutates `state.ev` (Event records `{ t, d, n, c, x }`).
  - Emits XP via `awardXp` and Coins via `awardCoins`.
  - Stored in IndexedDB + LocalStorage `bloomquest_state_v19`.

---

### 2.2 Tab 2: Growth Lab (`/src/screens/GrowthScreen.tsx`)
*Purpose: Multi-dimensional skill development, calisthenics training, learning roadmap, and active recall.*

- **Sub-Tabs (Secondary Segmented Navigation)**:
  1. `skills` (Skills Tree & Mind Map):
     - Components: `/src/components/pillars/AllPillarsOverview.tsx`, `/src/components/pillars/GlobalMindMapTree.tsx`
     - Features: Root pillar customization, interactive SVG mind-map tree, nested sub-skill creation, drag/reorder, mastery level slider (0-10), target deadline setting, if-then implementation intentions, and habit-stacking anchors.
  2. `body` (Body & Calisthenics Hub):
     - Component: `/src/components/workout/WorkoutHubView.tsx`
     - Features: Interactive SVG muscle heatmap (`BodyMuscleHeatmap.tsx`), workout routine template builder, guided workout execution player (`WorkoutPlayerModal.tsx`) with rest timers, RPE recording, personal best tracking, and volume calculations (reps × kg).
  3. `roadmap` (Future Learning Roadmap):
     - Component: `/src/components/roadmap/FutureLearningView.tsx`
     - Features: Goal breakdown into sequential milestones, priority tagging (`urgent`, `high`, `medium`, `low`), estimated duration, session scheduling, and reminder hooks.
  4. `lab` (Progression Lab & Measurable Targets):
     - Component: `/src/components/progression/ProgressionLabView.tsx`
     - Features: Custom measurable targets across 8 categories (fitness, reading, learning, wellbeing, digital, impact, work, general), baseline vs target value comparisons, milestone checkpoints, and activity record logger (`LogProgressModal.tsx`).
  5. `recall` (Feynman Spaced Repetition):
     - Component: `/src/screens/LearnScreen.tsx`, `/src/components/reading/ActiveRecallDeck.tsx`
     - Features: SM-2 spaced repetition teach-back engine, self-rating (struggled, solid, mastered), next review due calculation, and user explanation storage.
  6. `library` (Curated Wisdom & Media Hub):
     - Components: `/src/screens/BookLibraryScreen.tsx`, `/src/screens/VideoLibraryScreen.tsx`
     - Features: Book tracker (chapters, reading progress %, pages read/total, user ratings, key takeaways) and video masterclasses with direct links and user study notes.

---

### 2.3 Tab 3: Reflect (`/src/screens/ReflectScreen.tsx`)
*Purpose: Confidential self-reflection, emotional tracking, virtue alignment, and relational kindness.*

- **Sub-Tabs**:
  1. `journal`: Daily 5-point mood check-in (Difficult, Low, Neutral, Good, Great), tagged reflection entries, and timestamped journal archives.
  2. `virtues`: Daily virtue compliance matrix (`VirtueLedgerCard.tsx`) tracking stoic/personal principles with evening reflection notes.
  3. `recall`: Fast access to active recall flashcards.
  4. `kindness`: Daily impact deed logger (`ImpactDeedModal.tsx`) categorizing kindness to self vs others, community service, and relationship touchpoints.
- **Security**: Protected by SHA-256 PIN lock (`state.lockJournal`) requiring in-memory verification before revealing confidential reflections.

---

### 2.4 Tab 4: Insights & Deep Analytics (`/src/screens/StatsScreen.tsx`)
*Purpose: Data visualization, consistency evaluation, alarm management, and backup administration.*

- **Sub-Tabs**:
  1. `radar`: Multi-axis radar chart evaluating pillar equilibrium (`PillarBalanceRadarChart.tsx`).
  2. `matrix`: 28-day cross-habit consistency matrix heatmap (`MultiHeatMapMatrix.tsx`) rendering activity density, urge frequency, and streak resilience.
  3. `analytics`: Deep correlations between habit execution and mood deltas (`computeAnalytics`), dominant pillar calculations, and urge surfing success metrics.
  4. `alarms`: Recurring multi-day alarms and interval reminders (`MultiDayAlarmManager.tsx`).
  5. `backups`: In-app snapshots, JSON state export/import, SHA-256 PIN configuration, and cloud backup integration.

---

### 2.5 Tab 5: Urge Surfing Sanctuary (`/src/screens/UrgeSurfingScreen.tsx`)
*Purpose: Real-time mindfulness intervention and somatic de-escalation for urges, cravings, and compulsive behaviors.*

- **Features**:
  - **Animated Sine Wave Canvas**: 60fps de-escalation wave visualization mirroring somatic crest and dissolution.
  - **10-Minute Countdown Timer**: Guided wave surfing with pause/resume and completion chimes.
  - **Somatic Sensation Checkers**: Multi-select tags (facial heat, restless limbs, clenched jaw, chest tightness, shallow breath, stomach knot, racing thoughts).
  - **Contextual Trigger Log**: Categorization (late evening, boredom, screen trigger, fatigue, work stress, social friction).
  - **Pre- vs Post-Intensity Delta**: 1-10 slider tracking real subjective reduction in craving intensity.
  - **Outcome Recording**: Marked as `SURFED`, `RESISTED`, `PARTIAL_LAPSE`, or `FULL_LAPSE` with XP (+25 XP) and coin rewards.

---

## 3. Global Trays, Modals & Utility Components

| Modal / Component | Path | Triggers & Functional Behavior |
| :--- | :--- | :--- |
| **Offline AI Copilot** | `/src/components/copilot/OfflineAiCopilotModal.tsx` | Rule-based and on-device quantized heuristic AI coach; provides guidance, tool calling, and downloadable resource recommendations without remote API dependencies. |
| **Adaptive Reminder Center** | `/src/components/reminders/AdaptiveReminderCenterModal.tsx` | Cross-domain alert aggregator evaluating screen curfews, caffeine cutoff, routine reminders, and relationship cadence check-ins. |
| **Box Breath Pacer** | `/src/components/modals/BreathPacerModal.tsx` | Visual expanding/contracting breathing guide (4s inhale, 4s hold, 4s exhale, 4s hold) with ambient sound synthesis. |
| **Variant Switcher** | `/src/components/modals/VariantSwitcherModal.tsx` | Switches between app personality profiles (`default`, `stoic`, `academic`, `monk`) with independent hardware storage slots. |
| **Downloads & Export Hub** | `/src/components/modals/ApkExportModal.tsx` | Manages full JSON backups, APK distribution links, SHA-256 integrity checksums, and offline data archiving. |
| **PIN Security Gateway** | `/src/App.tsx` (`FullAppPinLock`) | 4-digit PIN lock with client-side SHA-256 verification protecting app launch, confidential journal, or urge logs. |
| **Time Blocking Matrix** | `/src/components/timeblocking/TimeBlockingView.tsx` | 24-hour visual timeline, task duration adjustments, category tagging, buffer slots, day shutdown reports, and timeline sync. |

---

## 4. Hardware Persistence & Storage Key Mapping

| Storage Target | Key / Store Name | Entity Schema | Invariants / Edge Cases |
| :--- | :--- | :--- | :--- |
| **IndexedDB** | `SelfCareHeroHardwareDB` / `hardware_persistence` | `AppState` (v19) | Primary asynchronous offline storage. Survives tab closes and native webview lifecycle. |
| **Preferences / LocalStorage** | `selfcare_hero_${variantId}_hardware_state` | `AppState` (v19) | Synchronous fallback mirror and native Capacitor SharedPreferences layer. |
| **Legacy Mirror** | `bloomquest_state_v19` | `AppState` (v19) | Backward-compatibility key for existing sessions. |
| **Time Blocking Tasks** | `sch_timeblocking_v1` | `TimeBlockingState` | *Storage Split*: Maintained separately in `timeBlockingEngine.ts`. Must be unified in upcoming milestones. |

---

## 5. Gamification & Progression Economics

- **XP Formula**: Level = `Math.floor(Math.sqrt(totalXp / 100)) + 1`; Next Level XP = `level * level * 100`.
- **Rank Tiers**: Novice (L1-4), Apprentice (L5-9), Practitioner (L10-14), Adept (L15-19), Master (L20-29), Grandmaster (L30+).
- **Coin Minting**: Awarded for habit completions, full routine flows (+5), urge surfing completion (+2), and milestone achievements.
- **Reward Shop**: Spendable coins redeemable for custom personal rewards or Rest-Day Shield Tokens.
- **Streak Calculation**: Evaluates contiguous daily event logs (`state.ev`). Rest tokens shield against one-day lapses.
