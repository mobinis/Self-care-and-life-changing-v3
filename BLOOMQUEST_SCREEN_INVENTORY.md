# BloomQuest — Complete Screen & Feature Inventory

**Document ID**: BQ-CANONICAL-INVENTORY  
**Status**: VERIFIED & AUDITED  
**Repository**: `mobinis/Self-care-and-life-changing-v3`  
**Framework**: React 19 (TypeScript) + Vite 6 + Tailwind CSS v4  
**Date**: 2026-11-04  

---

## 1. System Architecture & Navigation Topology

BloomQuest is an offline-first personal life operating system structured around an interconnected entity graph, dual-tier hardware storage (`localStorage` + `IndexedDB`), and a hybrid navigation architecture.

### Primary Layout Shell (`src/App.tsx`)
- **Header Bar** (`src/components/HeaderBar.tsx`):
  - Hero avatar/emblem with variant indicator badge (`DEFAULT`, `STOIC`, `ACADEMIC`, `MONK`)
  - Rank title, current level badge (e.g. `Lv.1`), streak counter (`🔥 X Day Streak`)
  - Universal Quick Add trigger (`+ Add` or `[Q]` keyboard shortcut)
  - Carrot-Coins balance indicator (`🪙 X`)
  - Adaptive Reminder notification bell with active alert counter chip
  - Top Action utilities: Offline AI Copilot, Theme toggle, Downloads/Export hub, Lock Now
- **Bottom Navigation Dock** (`src/components/BottomNav.tsx`):
  - 4 primary tabs: **Today** (`today`), **Time Block** (`timeblocking`), **Growth** (`growth`), **Insights** (`insights`)
  - Central elevated Speed-Dial FAB (`+`) opening contextual `ActionSheet.tsx`
  - Internal direct route support for `reflect` (Reflect/Journal) and `urge` (Urge Surfing Sanctuary)
- **Security Gateway** (`FullAppPinLock` in `src/App.tsx` & `PinVerificationModal.tsx`):
  - SHA-256 client-side PIN protection for app launch, confidential journal, or urge logs.

---

## 2. Core Functional Screen Inventory

### Screen 1: Today (`src/screens/TodayScreen.tsx`)
*Daily operational command center for routines, daily habits, and connected time-blocking.*
- **Top Greeting & Level Progress**: Rank title, level progression bar, XP needed for next rank, Low-Energy Mode toggle (`🌿 Low-Energy`).
- **Dynamic Pillar Progress Rings**: SVG circular progress gauges for active pillars (`learn`, `build`, `body`, `mind`, `care`, `faith` + custom user pillars). 1-tap navigation directly into the corresponding pillar's tree.
- **Today's Focus Card**: Surfaces highest-priority incomplete habit with single-tap completion, streak counter, and XP award.
- **Today's Schedule & Time-Blocking Summary**: Shows the current active time block, upcoming scheduled blocks, planned vs actual durations, and 1-tap jump to the timeline.
- **Active Transformation Focus**: Highlights active Transformation Cycle domains (e.g. Sleep & Recovery, Posture, Knowledge) with scheduled blocks and milestone links.
- **Daily Checklist & Counter Habit Section**:
  - Check habits (`check`): 1-tap toggle for date `YYYY-MM-DD`.
  - Counter habits (`count`): Incremental `+` / `-` controls for water glasses, pages, reps.
  - Multi-step sliders (`step`): Visual progress markers.
  - Edit checklist modal launcher (`EditDailyChecklistModal.tsx`).
- **Routine Flow Launcher**: Step-by-step guided routine launcher (`RoutinePlayerModal.tsx`) with sound chimes and automated linked habit completion.
- **Progression Card**: Embedded `TodayProgressCard.tsx` displaying target progress and milestones.

---

### Screen 2: Time Blocking (`src/components/timeblocking/TimeBlockingView.tsx`)
*24-hour visual time scheduler, calendar agenda, and planned-vs-actual execution tracker.*
- **Timeline Sub-Views**:
  - `hourly`: 24-hour visual schedule with interactive slot allocation (30-min/60-min intervals), current-time indicator line, and timeline gap finder.
  - `calendar`: Multi-span views including **Day**, **3-Day**, **Week**, and **Month** grids with workload calculations.
  - `heatmap`: Multi-day schedule density and productivity distribution.
  - `categories`: Deep-dive into category/pillar distribution (Deep Work, Health, Mind, Rest, etc.).
- **Block Lifecycle & Planned vs Actual**:
  - Start/end time, duration, energy tier (High, Medium, Low, Restorative), and color.
  - Execution outcome tracking: `planned`, `in_progress`, `completed`, `partially_completed`, `missed`, `rescheduled`, `cancelled`.
  - Actual duration minutes, notes, and completion verification.
- **Interactive Focus Session Launcher** (`FocusSessionModal.tsx`):
  - Pomodoro & custom countdown timer with procedural ambient soundscapes.
  - Somatic breath pacer sync and distraction shield.
- **Day Shutdown Ritual** (`DayShutdownReport`):
  - Evening reflection on planned vs actual hours, wins, and carry-over backlog.

---

### Screen 3: Growth Lab (`src/screens/GrowthScreen.tsx`)
*Holistic personal growth hub housing 9 specialized development sub-views.*
- **Secondary Segmented Navigation**:
  1. `skills` (**Skills Mind Map & Tree**):
     - `AllPillarsOverview.tsx`: Root pillar cards with total XP, mastery percentage, and sub-skill counts.
     - `GlobalMindMapTree.tsx`: Interactive SVG radial graph showing parent-child skill hierarchies.
     - `SkillEditorModal.tsx` & `PillarEditorModal.tsx`: Creation/editing of skills, technique nature, importance, target deadlines, why-learn rationale, and implementation intentions (`ifThenAnchor`).
  2. `studio` (**Transformation Studio** — `TransformationStudioView.tsx`):
     - 14 Canonical Transformation Domains (Grooming, Movement, Posture, Nutrition, Sleep, Communication, Social Confidence, Emotional Wellbeing, Learning, Career, Finances, Environment, Digital Presence, Life Values).
     - 6-week to 12-week Transformation Cycles (`TransformationCycleModal.tsx`), baseline status vs target metrics, and linked goals/habits.
  3. `body` (**Body & Workout Hub** — `WorkoutHubView.tsx`):
     - Interactive SVG muscle activation heatmap (`BodyMuscleHeatmap.tsx`).
     - Routine template builder (`WorkoutTemplateModal.tsx`) and custom exercise library (`CustomExerciseModal.tsx`).
     - Guided workout execution player (`WorkoutPlayerModal.tsx`) with rest countdown timers, RPE scales, and volume logging.
  4. `roadmap` (**Future Learning Roadmap** — `FutureLearningView.tsx`):
     - Multi-milestone learning goals with nested sub-steps, calendar dates, prerequisites, and priority tags.
     - Timestamped study notes generator and direct schedule prefill into Time Blocking.
  5. `lab` (**Progression Lab & Measurable Targets** — `ProgressionLabView.tsx`):
     - Custom quantitative target tracking across 8 domains (baseline vs current vs goal).
     - Activity log recording (`LogProgressModal.tsx`) and milestone awards.
  6. `recall` (**Active Recall & Feynman Engine** — `LearnScreen.tsx` & `ActiveRecallDeck.tsx`):
     - SuperMemo SM-2 spaced repetition flashcards with quality grades (0–5).
     - Feynman technique teach-back explanation prompts and interval calculation.
  7. `library` (**Wisdom & Media Library** — `BookLibraryScreen.tsx` & `VideoLibraryScreen.tsx`):
     - Book reading tracker with chapters read, percentage, key takeaways (`CustomBookModal.tsx`, `ReadingSessionModal.tsx`).
     - Curated video masterclasses with direct links and study notes (`AddMasterclassModal.tsx`).
  8. `exploration` (**Exploration & Research Hub** — `ExplorationHubView.tsx`):
     - "Things I Want To Do & Research" distinct from formal skills.
     - Question capture, resources, offline notes, and research-to-action conversion.
  9. `compounding` (**Long-Term Compounding Goals** — `LongTermCompoundingGoalsView.tsx`):
     - Lifetime and multi-year vision decomposition across 6 hierarchical levels.
     - Milestone chains, cumulative metrics, and progress projections.

---

### Screen 4: Reflect & Journal (`src/screens/ReflectScreen.tsx`)
*Confidential self-reflection, emotional tracking, virtue alignment, and periodic reviews.*
- **Sub-Tabs**:
  1. `journal`: Daily 5-point mood rating (Difficult, Low, Neutral, Good, Great), tagged reflection entries, and 1-tap "Insert Accomplishments" compiler.
  2. `reviews`: Guided Weekly, Monthly, and Quarterly Review Wizard (`ReviewWizardModal.tsx`) and historical logs (`ReviewHistoryList.tsx`).
  3. `virtues`: Stoic & ethical virtue compliance ledger (`VirtueLedgerCard.tsx`).
  4. `recall`: Direct access to active recall deck.
  5. `kindness`: Daily impact deed logger (`ImpactDeedModal.tsx` & `RelationshipContactModal.tsx`).
  6. `personalize`: In-app theme customization (`ThemePersonalizationManager.tsx`).
  7. `safeguards`: Data backups and security hub (`DataSafeguardsHub.tsx`).

---

### Screen 5: Insights & Analytics (`src/screens/StatsScreen.tsx`)
*Visual analytics, multi-axis balance radar, heatmaps, alarms, and data integrity.*
- **Sub-Tabs**:
  1. `radar`: Multi-axis SVG radar chart (`PillarBalanceRadarChart.tsx`) displaying pillar equilibrium.
  2. `matrix`: 28-day cross-habit consistency matrix heatmap (`MultiHeatMapMatrix.tsx`) showing density and streak resilience.
  3. `analytics`: Deep correlations between habit execution and mood deltas, category planned vs actual hours, and urge surf success rate (`VisualAnalyticsView.tsx` & `AnalyticsCharts.tsx`).
  4. `alarms`: Recurring multi-day alarms and high-priority alarms (`MultiDayAlarmManager.tsx`).
  5. `themes`: Interface styling and layout density management.
  6. `backups`: Pre-wipe safety snapshots, JSON export/import, and Google Drive cloud backup sync (`DataSafeguardsHub.tsx`).

---

### Screen 6: Urge Surfing Sanctuary (`src/screens/UrgeSurfingScreen.tsx`)
*Real-time somatic de-escalation for urges, cravings, and compulsive behaviors.*
- **Visual Sine Wave Canvas**: 60fps dynamic HTML5 Canvas rendering wave cresting and subsidence.
- **10-Minute Guided Timer**: Somatic breath-guided surfing countdown.
- **Somatic Sensation Checkers**: Multi-select tags (facial heat, restless limbs, clenched jaw, chest tightness, shallow breath, stomach knot, racing thoughts).
- **Trigger Logging & Intensity Sliders**: Pre- vs post-intensity scale (1-10) and outcome recording (`SURFED`, `RESISTED`, `PARTIAL_LAPSE`, `FULL_LAPSE`).

---

## 3. Global Trays, Modals & Utility Components

| Component | Path | Function |
| :--- | :--- | :--- |
| **ActionSheet** | `src/components/ActionSheet.tsx` | Central speed-dial (+) for Quick Habit, Breath Pacer, Urge Surf, Routine Flow, Focus Session |
| **UniversalQuickAddModal** | `src/components/modals/UniversalQuickAddModal.tsx` | Fast capture for Tasks, TimeBlocks, Goals, Habits, or Skills with cross-entity linking and tags |
| **BreathPacerModal** | `src/components/modals/BreathPacerModal.tsx` | Box breathing (4-4-4-4) and 4-7-8 relaxing breath guide with soothing audio synthesis |
| **FocusSessionModal** | `src/components/timeblocking/FocusSessionModal.tsx` | Interactive deep focus timer with ambient soundscapes and distraction shield |
| **AdaptiveReminderCenterModal** | `src/components/reminders/AdaptiveReminderCenterModal.tsx` | Aggregates time curfews, caffeine cutoffs, habit prompts, and missed alerts |
| **HighPriorityAlarmModal** | `src/components/reminders/HighPriorityAlarmModal.tsx` | Fullscreen urgent audio/visual alarm modal with persistent snooze |
| **OfflineAiCopilotModal** | `src/components/copilot/OfflineAiCopilotModal.tsx` | Local-first diagnostic heuristic coach with tool calling and suggestions |
| **VariantSwitcherModal** | `src/components/modals/VariantSwitcherModal.tsx` | Profile switcher (`Default`, `Stoic`, `Academic`, `Monk`) with isolated storage slots |
| **ApkExportModal** | `src/components/modals/ApkExportModal.tsx` | Downloadable distribution package, integrity checksums, and JSON state backup |
| **UniversalTagPicker** | `src/components/tags/UniversalTagPicker.tsx` | Cross-cutting custom color-coded tags across tasks, goals, blocks, and notes |
