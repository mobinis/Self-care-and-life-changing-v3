# BloomQuest Next-Phase Master Feature Requirements & Implementation Architecture

A comprehensive, production-grade architectural specification and implementation roadmap integrating the 10 major requirement areas (Parts 1–10) and 29 implementation tasks (Tasks A–AC) into BloomQuest's offline-first, single-state engine without regression or data loss.

---

## User Review & Critical Decisions

> [!IMPORTANT]
> The architectural decisions below synthesize the user's explicit Phase 1 clarifications and canonical project invariants:

- **Confirmed Decision 1 (Scope & Sequencing)**: The architecture and roadmap comprehensively encompass all 29 feature areas (Tasks A through AC across Parts 1–10). Implementation is structured into safe, sequential milestones (Milestones 9 through 14), beginning with foundational shared data/tag/theme infrastructure before building specialized domain experiences.
- **Confirmed Decision 2 (Offline Audio Engine)**: Hybrid audio architecture combining zero-download procedural Web Audio API synthesis (pure sine/triangle/square harmonics for chimes, digital alarms, and ascending timer beeps) with a client-side Custom Audio Import Manager (caching base64/ArrayBuffer sound files in IndexedDB with user preview and category assignment).
- **Confirmed Decision 3 (UI Style & Theme Architecture)**: Centralized design-token architecture (`src/styles/designTokens.ts` and Tailwind CSS variables) supporting global visual style presets (Modern Glass OS, Minimalist, Material-inspired, Compact Productivity, Immersive) and user-selectable layout modes, with optional per-screen layout overrides while preserving shared component handlers, touch targets ($\ge 44\text{px}$), and accessibility.

---

## 1. Overview & Core Concept

BloomQuest evolves from a habit and focus tool into a complete, reliable, offline-first **Personal Life Operating System**. The platform unifies high-ambition long-term planning with daily physical execution:
- **High-Alert Awareness**: A multi-tiered notification and alarm engine that cannot be accidentally missed when the user requests high-priority alerts, paired with flexible multi-quiet-hour schedules.
- **Ambitious Exploration**: A distinct "Things I Want To Do & Research" hub to capture ideas, challenges, places, and projects without polluting structured skill trees.
- **Deep Compounding**: Multi-year goals decomposing through 6 levels of resolution down to scheduled daily time blocks, with cumulative progression tracking.
- **Adaptive Personalization**: An extensible multi-theme and multi-style engine adapting typography, spatial density, elevation, and card geometry to individual user cognitive preferences.

---

## 2. User Experience & Visual Design Strategy

### 2.1 Centralized Design Tokens & Interface Styles

```
┌────────────────────────────────────────────────────────────────────────┐
│                   BLOOMQUEST CENTRALIZED DESIGN SYSTEM                 │
│                                                                        │
│   [ Token Layer: CSS Variables & Tailwind Semantic Utilities ]         │
│   --bg-canvas, --surface-card, --border-subtle, --accent-primary,      │
│   --font-display, --radius-card, --elevation-shadow, --density-pad     │
└───────────────────────────────────┬────────────────────────────────────┘
                                    │
         ┌──────────────────────────┴──────────────────────────┐
         ▼                                                     ▼
┌───────────────────────────────┐     ┌──────────────────────────────────┐
│     GLOBAL STYLE PRESETS      │     │       LAYOUT DENSITY MODES       │
│                               │     │                                  │
│ 1. Modern Glass OS (Approved) │     │ 1. Spacious Mobile (Touch 48px)  │
│    Translucent slate, glow    │     │    Natural thumb zone, breathing │
│ 2. Clean Minimalist           │     │                                  │
│    High contrast, flat line   │     │ 2. Compact Productivity          │
│ 3. Material Sanctuary         │     │    High information density      │
│    Warm elevation, paper-feel │     │                                  │
│ 4. Deep Editorial             │     │ 3. Dashboard Multi-Column        │
│    Serif headers, muted ink   │     │    2-3 responsive columns        │
└───────────────────────────────┘     └──────────────────────────────────┘
```

- **Zero-Pill Discipline**: Metadata (due dates, categories, priorities, estimated minutes) is rendered as clean, unboxed text with subtle typographic differentiation (`text-xs font-semibold text-slate-400`), reserving pill shapes strictly for interactive toggles.
- **Thumb-Zone Ergonomics**: Bottom 40% of the mobile viewport houses action triggers, snooze selectors, and navigation; top 30% houses non-blocking headers; sticky elements are capped at <15% of viewport height.
- **High-Visibility Alarms**: High-priority alarm screens utilize full-viewport modal takeovers with bold tabular countdown numerals, high-contrast action bars (Acknowledge, Snooze 5m/15m/Custom, Reschedule), and clear reasoning context ("Why this matters").

---

## 3. Architecture Impact & Requirements Mapping (Parts 1–10)

| Requirement Part | Subsystem | Existing State (v1.9.0 / v20) | Required Architectural Expansion |
| :--- | :--- | :--- | :--- |
| **Part 1** | **Advanced Reminder & Alarm Engine** | `AdaptiveReminderCenterModal`, `MultiDayAlarmManager` | 6 alert levels, multi-schedule quiet hours (sleep, afternoon rest, work), escalation ladders, snooze manager, missed alert vault, hybrid procedural Web Audio synthesis + local audio file import. |
| **Part 2** | **Things I Want To Do & Research** | None (ad-hoc ideas stored in brain dump) | Dedicated `explorationItems` entity store with 22 structured fields, research questions, budget/cost, status workflow, and 1-tap conversion to connected tasks/blocks. |
| **Part 3** | **Universal Custom Tag System** | `roadmapTags` (partial) | Universal `sharedTags` registry with custom hex colors, cross-entity referencing (`tagIds[]` on goals, tasks, skills, blocks, habits, notes), search, and filtering. |
| **Part 4** | **Long-Term Goals & Compounding** | `connectedGoals` (flat milestones) | Hierarchical goal decomposition (Goal $\rightarrow$ Milestone $\rightarrow$ Phase $\rightarrow$ Month $\rightarrow$ Week $\rightarrow$ Task $\rightarrow$ TimeBlock), cumulative metric compounding (hours, money, reps, km). |
| **Part 5** | **Learning Roadmap Upgrade** | `FutureLearningView`, `roadmapGoals` | Actionable daily/weekly task generation under roadmap nodes, multi-mode item classification (`learn`, `practise`, `do`, `research`, `build`), spaced practice links. |
| **Part 6** | **Workout & Activity Timer** | `WorkoutPlayerModal` (basic rest beeps) | Preparation phase countdown (15s–120s), phase transitions (warmup, work, rest, cooldown), set/round tracker, synthesized auditory signals and haptics. |
| **Part 7** | **Themes & Multi-Style Interface** | Light/Dark toggle + Sage Sanctuary | Centralized Design Token system, 5 global visual styles (Glass, Minimal, Material, Editorial, Compact), typography scale, layout density switcher. |
| **Part 8** | **Connected Task Management** | `connectedTasks`, `connectedTimeBlocks` | Multi-task allocation per time block, grouped task progress rings, bidirectional completion propagation. |
| **Part 9** | **Analytics & Progress** | SVG Charts, Radar, Heatmaps | Add stacked bar charts, cumulative compounding curves, multi-variable correlation overlays, scatter distributions. |
| **Part 10** | **Privacy & Offline Sovereignty** | Schema v20, Dual-Tier IndexedDB | Zero external cloud telemetry, local-only encrypted export/import, explicit permission disclosures for Android native capabilities. |

---

## 4. Technical Architecture & Data Strategy

### 4.1 System Topology & Data Flow

```
┌─────────────────────────────────────────────────────────────────────────────┐
│                           BLOOMQUEST APPLICATION CORE                       │
│                                                                             │
│  ┌───────────────────────────────┐     ┌─────────────────────────────────┐  │
│  │     STORAGE & PERSISTENCE     │     │      AUDIO & SENSORY ENGINE     │  │
│  │  - IndexedDB (Layer 1)        │◄────┤  - Web Audio Procedural Synth   │  │
│  │  - LocalStorage (Layer 2)     │     │  - IndexedDB Audio Sample Store │  │
│  │  - AppState Schema v21        │     │  - Capacitor Haptics Engine     │  │
│  └───────────────┬───────────────┘     └─────────────────┬───────────────┘  │
│                  │                                       │                  │
│                  ▼                                       ▼                  │
│  ┌───────────────────────────────────────────────────────────────────────┐  │
│  │                        UNIFIED STATE CONTEXT                          │  │
│  │  - Connected Entities: Goals, Tasks, Blocks, Tags, Domains, Habits    │  │
│  │  - Exploration Hub: "Things I Want To Do" + Research Items            │  │
│  │  - Alarm Engine: Multi-Schedule Quiet Hours, Escalations, Snoozes     │  │
│  │  - Design Engine: Active Theme Preset, Layout Density, Token Map      │  │
│  └───────────────────────────────────┬───────────────────────────────────┘  │
│                                      │                                      │
│         ┌────────────────────────────┼────────────────────────────┐         │
│         ▼                            ▼                            ▼         │
│  ┌──────────────┐             ┌──────────────┐             ┌──────────────┐ │
│  │ TODAY SCREEN │             │ GROWTH LAB   │             │ REFLECT &    │ │
│  │ - Time Block │             │ - Goals Tree │             │ SETTINGS     │ │
│  │ - Quick Add  │             │ - Skills Mind│             │ - Reminders  │ │
│  │ - Active Run │             │ - Roadmap v2 │             │ - Personalize│ │
│  │ - Multi-Task │             │ - Things ToDo│             │ - Safeguards │ │
│  └──────────────┘             └──────────────┘             └──────────────┘ │
└─────────────────────────────────────────────────────────────────────────────┘
```

### 4.2 Data Model Proposal (Schema v21 Extension)

The schema seamlessly extends Schema v20 with full backward compatibility:

```typescript
// 1. Universal Custom Tags
export interface SharedTag {
  id: string;
  name: string;
  colorHex: string;
  category?: string;
  createdAt: number;
}

// 2. Advanced Reminder & Alarm Configuration
export type AlertLevel = 'quiet' | 'normal' | 'noticeable' | 'strong' | 'persistent' | 'high_priority';

export interface QuietHourSchedule {
  id: string;
  name: string; // e.g. "Overnight Sleep", "Afternoon Rest", "Deep Work"
  daysOfWeek: number[]; // 0=Sun .. 6=Sat
  startTime: string; // "23:00"
  endTime: string; // "07:00"
  enabled: boolean;
  allowedAlertLevels: AlertLevel[]; // e.g. ['high_priority']
  allowedCategories: string[]; // e.g. ['workout', 'emergency']
}

export interface AdvancedReminder {
  id: string;
  linkedEntityId: string; // taskId, goalId, blockId, explorationId, habitId
  linkedEntityType: 'task' | 'goal' | 'timeblock' | 'exploration' | 'habit' | 'custom';
  title: string;
  scheduledTime: number; // UTC timestamp
  alertLevel: AlertLevel;
  soundPreset: string; // 'bell_chime', 'digital_siren', 'harp_resonance', 'custom_1'
  customAudioKey?: string; // ID of audio file in IndexedDB
  vibrationPattern: 'none' | 'subtle' | 'pulse' | 'sos' | 'continuous';
  repeatIntervalMinutes?: number;
  maxRepetitions?: number;
  escalateLevel?: boolean;
  snoozeCount: number;
  status: 'pending' | 'triggered' | 'snoozed' | 'acknowledged' | 'missed';
  dismissedAt?: number;
}

// 3. Things I Want To Do & Research System
export interface ExplorationItem {
  id: string;
  title: string;
  description: string;
  type: 'visit_place' | 'activity' | 'event' | 'idea' | 'challenge' | 'project' | 'opportunity';
  tagIds: string[];
  motivation: string;
  notes: string;
  researchQuestions: { id: string; question: string; answer?: string; resolved: boolean }[];
  savedResources: { title: string; url?: string; notes?: string }[];
  location?: string;
  estimatedCost?: number;
  budgetCurrency?: string;
  timeEstimateMinutes?: number;
  preparationNotes?: string;
  desiredDate?: string;
  deadline?: string;
  priority: 'low' | 'medium' | 'high' | 'critical';
  status: 'idea' | 'researching' | 'decided_proceed' | 'in_progress' | 'completed' | 'abandoned';
  linkedGoalId?: string;
  createdTaskIds: string[];
  subtasks: { id: string; title: string; completed: boolean }[];
  createdAt: number;
  updatedAt: number;
}

// 4. Hierarchical Goal & Compounding Metrics
export interface CompoundingMetric {
  id: string;
  goalId: string;
  unit: string; // 'hours', 'usd', 'reps', 'pages', 'km'
  baselineValue: number;
  targetValue: number;
  currentValue: number;
  cumulativeHistory: { date: string; delta: number; value: number }[];
}

export interface HierarchicalMilestone {
  id: string;
  goalId: string;
  phaseId?: string;
  title: string;
  targetDate: string;
  completed: boolean;
  childTaskIds: string[];
  order: number;
}

// 5. Workout Preparation Timer
export interface WorkoutTimerConfig {
  preparationSeconds: number; // e.g. 15s to 60s
  warmupSeconds: number;
  workSeconds: number;
  restSeconds: number;
  setsCount: number;
  roundsCount: number;
  cooldownSeconds: number;
  audioCues: {
    prepStart: string;
    prepEnd: string;
    countdownThreeTwoOne: boolean;
    workStartWhistle: boolean;
    restChime: boolean;
  };
}

// 6. Theme & Interface Style State
export type InterfaceStylePreset = 'modern_glass' | 'clean_minimal' | 'material_sanctuary' | 'deep_editorial' | 'compact_productivity';
export type LayoutDensity = 'spacious' | 'comfortable' | 'compact';

export interface ThemePersonalizationSettings {
  activePreset: InterfaceStylePreset;
  layoutDensity: LayoutDensity;
  accentColor: string;
  borderRadiusFactor: number; // 0 (sharp) to 1.5 (rounded-3xl)
  reducedMotion: boolean;
  screenOverrides: Record<string, { preset?: InterfaceStylePreset; density?: LayoutDensity }>;
}
```

---

## 5. Android Technical Feasibility & Reliability Analysis

1. **Foreground vs. Background Execution**:
   - Web Audio API and JavaScript timers operate with microsecond accuracy when the application is active in the foreground or as a progressive web app.
   - For an installed Android APK when the process is backgrounded or killed, standard browser timers are suspended by Android Doze mode and OEM battery managers (Samsung OneUI, Xiaomi MIUI).
2. **Native Alarm Strategy**:
   - Hybrid Capacitor local notifications bridge schedules native Android `AlarmManager.setExactAndAllowWhileIdle()` alerts for critical reminders.
   - In-app modal takeovers render high-visibility alarms whenever the app is opened or active.
   - Transparent user disclosure: The Settings Hub will clearly display an "Alarm Reliability & Permissions Diagnostic" explaining Doze mode, battery unrestricted settings, and notification channel privileges.

---

## 6. Multi-Milestone Task Breakdown (Tasks A through AC)

The 29 canonical tasks are organized into 6 focused, non-breaking milestones:

### Milestone 9: Foundation — Universal Tags & Theme Architecture (Tasks A, B, X, Y, Z)
- [ ] **Task A**: Shared Data Architecture & Schema v21 migration pipeline (zero data loss, dual-tier fallback).
- [ ] **Task B**: Universal Custom Tag System (create, rename, color-code, cross-entity filter).
- [ ] **Task X**: Custom Theme Architecture & Design Tokens (`src/styles/designTokens.ts`).
- [ ] **Task Y**: Multiple Interface Style Presets (Modern Glass, Minimal, Material, Editorial, Compact).
- [ ] **Task Z**: Personalization & Settings Experience (density selector, style previews, per-screen overrides).

### Milestone 10: Advanced Reminders, Sounds & Multi-Quiet Hours (Tasks P, Q, R, S, T, U, V, W)
- [ ] **Task P**: Central Reminder Architecture & Multi-Level Alert Engine (6 configurable intensities).
- [ ] **Task Q**: Hybrid Audio Engine (Web Audio harmonic synthesis + custom audio file upload/caching).
- [ ] **Task R**: High-Visibility Full-Screen Alarm Modal & Countdown Presentation.
- [ ] **Task S**: Snooze Engine (1m, 5m, 15m, 1h, custom) & Escalating Follow-up Ladders.
- [ ] **Task T**: Multi-Schedule Quiet Hours Manager (independent weekday/weekend/afternoon rest periods).
- [ ] **Task U**: Quiet-Hour Exception System (priority rules, category filters, emergency bypasses).
- [ ] **Task V**: Missed Reminder Experience (dedicated cockpit to acknowledge, snooze, or reschedule).
- [ ] **Task W**: Android Notification Reliability & Permission Diagnostics.

### Milestone 11: Things I Want To Do & Research Hub (Tasks C, D)
- [ ] **Task C**: "Things I Want To Do" Hub (custom categories, multi-field metadata, places, challenges).
- [ ] **Task D**: Research & Exploration Engine (question tracking, resource repository, budget/cost estimator, 1-tap conversion to actionable tasks).

### Milestone 12: Long-Term Goals, Compounding & Learning Roadmap (Tasks E, F, G, H)
- [ ] **Task E**: Long-Term Multi-Year Goal Architecture (flexible duration, baselines, currency, evidence).
- [ ] **Task F**: 6-Level Hierarchical Goal Decomposition (Goal $\rightarrow$ Milestone $\rightarrow$ Phase $\rightarrow$ Month $\rightarrow$ Week $\rightarrow$ Task).
- [ ] **Task G**: Compounding Progress Engine (cumulative tracking of hours, reps, savings, distance).
- [ ] **Task H**: Learning Roadmap Upgrade (actionable daily/weekly task generation under nodes, 5 item modes).

### Milestone 13: Connected Time Management & Workout Timer (Tasks I, J, K, L, M, N, O)
- [ ] **Task I**: Shared Task Entity Management (eliminating duplicate records across views).
- [ ] **Task J**: Multi-Task Allocation per Time Block (nesting multiple tasks inside one block).
- [ ] **Task K**: Grouped Task Progress Rings & Composite Completion Math.
- [ ] **Task L**: Advanced Time Blocking Grid (overlap detection, dynamic buffer indicators, rescheduling).
- [ ] **Task M**: Workout Preparation Timer (configurable 15s–120s countdown with audio warnings).
- [ ] **Task N**: Workout Interval Sequences (warmup, work, rest, transitions, cooldown).
- [ ] **Task O**: Android Timer Background Reliability & Audio Synthesizer Integration.

### Milestone 14: Analytics, Privacy & Full Verification (Tasks AA, AB, AC)
- [ ] **Task AA**: Advanced Cumulative Analytics (stacked bars, compounding trajectory curves, multi-axis correlations).
- [ ] **Task AB**: Privacy Audit & Backup/Restore Synchronization (schema v21 encrypted export/import).
- [ ] **Task AC**: Full End-to-End Regression & Accessibility Audit (retaining 100% test pass rate).

---

## 7. Testing & Verification Strategy

- **Test Suite Continuity**: All 117 existing automated tests across 15 suites must continuously pass with 0 failures (`npm test`).
- **New Automated Test Suites**: Each milestone introduces dedicated unit tests under `/tests/` validating schema migrations, sound generation parameters, quiet hour boundary evaluation, compounding math, and hierarchical entity links.
- **Strict One-Task-at-a-Time Rule**: Code modifications will be scoped strictly to the authorized task ID, followed by `npm test`, `tsc --noEmit`, and `compile_applet` before concluding each step.
