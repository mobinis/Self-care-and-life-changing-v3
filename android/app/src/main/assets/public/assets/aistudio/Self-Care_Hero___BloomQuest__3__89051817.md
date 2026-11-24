# Self-Care Hero / BloomQuest
# Life Systems Implementation Playbook

**Purpose:** Add a complete Life Systems experience to the existing app without destroying or weakening current goals, habits, skills, tasks, routines, reminders, time blocks, reviews, analytics, backups, or native Android work.

**Audience:** Google AI Studio sessions working on the same GitHub repository across multiple accounts and quota-limited sessions.

**Repository:** `mobinis/Self-care-and-life-changing-v3`

**Advisory boundary:** This document is an implementation plan for Google AI Studio. It does not authorize changing the GitHub repository, building an APK, changing native Android code, or changing alarms.

---

## 1. Non-Negotiable Mission

The application should help the user operate a repeatable life system, not merely collect goals.

```text
Life area / purpose
    ↓
Life system
    ↓
Practices
    ↓
Today's smallest useful action
    ↓
Existing reminder or time block
    ↓
Completion, partial completion, or recovery
    ↓
Weekly review and adjustment
```

A goal is an optional desired outcome. A system is the repeatable method that makes action easier. The system must help when motivation is low without creating guilt, excessive tracking, or a new maze of screens.

Do not replace the existing app with an untested rewrite. Do not delete working features. Do not create a second completion history. Do not weaken alarm behavior, backup behavior, or native Android reliability.

## 2. Product Language

Use these visible terms:

- **Life area:** body, faith, learning, work, relationships, mental wellbeing, or another broad area.
- **System:** a repeatable method for making progress.
- **Practice:** a repeatable behavior inside a system.
- **Today's action:** the action the user can do now.
- **Minimum:** the smallest useful version that keeps the system alive.
- **Standard:** the normal version.
- **Stretch:** optional higher effort.
- **Trigger / anchor:** a time, event, or existing routine that cues the action.
- **Recovery:** a smaller action after the normal action was missed.
- **Review:** a scheduled moment to adjust based on real friction.
- **Outcome / goal:** an optional result connected to the system.

Avoid “failed,” “broken,” “behind,” “punishment,” and “streak destroyed.” Prefer “not started,” “minimum available,” “minimum kept alive,” “recovery available,” “needs adjustment,” and “paused.”

Example:

```text
Life area: Body and Health
System: Daily Movement
Purpose: Build a healthier and stronger body.
Minimum: 2 minutes of movement.
Standard: 15-minute workout.
Stretch: 30-minute workout.
Trigger: After evening prayer.
Recovery: Do the 2-minute version before bed.
Optional outcome: Improve fitness by March.
```

The system remains useful even when the optional outcome changes.

## 3. Repository Findings and Integration Map

The reviewed repository is a React 19 / TypeScript / Vite 6 app with Tailwind CSS 4, Capacitor 8, IndexedDB through `idb`, Capacitor Preferences, Lucide React, PWA tooling, and a separate native Android/Compose area under `native/`.

Relevant source paths:

- `src/types/index.ts`: `AppState`, `NodeItem`, `EventRecord`, goals, targets, reminders, friction, reviews, time blocks, and related entities.
- `src/types/relationships.ts`: connected domains, goals, tasks, time blocks, transformation cycles, and progress-event relationships.
- `src/context/AppContext.tsx`: state loading, persistence, mutations, navigation, Quick Add, and existing completion actions.
- `src/services/storagePersistence.ts`: IndexedDB, Capacitor Preferences/localStorage mirror, backup/import, schema migrations, and `ensureCompleteSchema`.
- `src/screens/TodayScreen.tsx`: daily command center with focus, agenda, reminders, routines, habits, MVD, low-energy behavior, and friction logging.
- `src/screens/GrowthScreen.tsx`: existing broad hub; adapt it into the visible Systems destination while preserving advanced tools.
- `src/screens/SkillsScreen.tsx`: existing `NodeItem` practice and skill interactions.
- `src/screens/SettingsScreen.tsx`: backups, security, MVD essentials, and device-related behavior.
- `src/styles/designTokens.ts`: presets, density, colors, cards, and touch-size rules.
- `tests/`: `node:test` and `tsx` tests.
- `native/`, `docs/ARCHITECTURE.md`, and `HANDOFF.md`: native boundaries and alarm constraints.

Existing system ingredients include:

- `NodeItem` with `check`, `count`, `quit`, and `step` kinds.
- `state.ev` as the existing completion/event history.
- `routines`, `RoutineFlow`, and routine steps.
- `habitStacks` and `ifThenAnchor` for cue relationships.
- `routineTime` for preferred time.
- low-energy mode and Minimum Viable Day.
- `frictionLogs` for why actions were difficult.
- weekly and period reviews.
- `roadmapGoals`, `roadmapSteps`, and `measurableTargets`.
- connected goals, tasks, and time blocks.
- advanced reminders, multi-day alarms, and native reminder bridges.
- Today as a daily command center and Growth as a broad hub.

The problem is not missing features. The problem is that goals, habits, skills, tasks, routines, targets, roadmaps, transformation, progression, time blocks, and reviews can feel like competing systems. Life Systems must organize those features instead of duplicating them.

## 4. Architecture Rule: Add a Layer, Do Not Replace the World

```text
LifeSystem
    ├── references existing NodeItem practice IDs
    ├── optionally references existing goals and targets
    ├── optionally references existing routines
    ├── optionally references existing reminders and time blocks
    ├── reads existing state.ev completion events
    ├── reads existing frictionLogs
    └── is adjusted through existing review patterns
```

Do not make a LifeSystem own copies of existing habits, tasks, events, reminders, or goals. Do not create `systemEvents`, `systemCompletions`, or a second database. Existing entities remain valid; Life Systems gives the user a clearer organizing layer.

## 5. Proposed Data Model

```ts
export type SystemLevel = 'minimum' | 'standard' | 'stretch';
export type SystemStatus = 'active' | 'paused' | 'archived';
export type SystemActionKind = 'check' | 'count' | 'duration' | 'step' | 'existing_practice';

export interface SystemActionLevel {
  level: SystemLevel;
  title: string;
  description: string;
  kind: SystemActionKind;
  targetValue?: number;
  unit?: string;
  linkedPracticeIds?: string[];
}

export interface LifeSystem {
  id: string;
  name: string;
  icon: string;
  purpose: string;
  whyItMatters?: string;
  domainId?: string | null;
  pillarId?: string | null;
  linkedGoalIds?: string[];
  linkedTargetIds?: string[];
  linkedRoutineIds?: string[];
  linkedReminderIds?: string[];
  linkedTimeBlockIds?: string[];
  practiceIds: string[];
  minimum: SystemActionLevel;
  standard: SystemActionLevel;
  stretch?: SystemActionLevel;
  trigger?: string;
  preferredTime?: 'morning' | 'afternoon' | 'evening' | 'anytime';
  activeWeekdays?: number[];
  recoveryAction?: string;
  recoveryWindowMinutes?: number;
  reviewCadence: 'weekly' | 'monthly';
  lastReviewedAt?: number;
  nextReviewDate?: string;
  priority: 'essential' | 'high' | 'normal' | 'low';
  status: SystemStatus;
  isVisibleToday: boolean;
  createdAt: number;
  updatedAt: number;
}
```

Add `systems?: LifeSystem[]` to `AppState` without making it mandatory during the first compatibility phase. Add optional `systemId` and `systemRole` to `NodeItem` only if the audit proves that linkage is cleaner than system-owned `practiceIds`. Old records must load without new fields.

The existing `EventRecord` is:

```ts
export interface EventRecord {
  t: number;
  d: string;
  n: string;
  c: number;
  x: number;
}
```

`state.ev` remains canonical. A system status is computed from linked practice IDs and existing events.

## 6. Selector Rules

Implement pure selectors for:

- system status;
- linked-practice lookup;
- minimum/standard/stretch selection;
- weekly active days;
- friction count;
- needs-adjustment detection;
- recovery availability;
- Today’s selected system;
- low-energy and MVD preference for minimum actions.

Selectors must handle empty systems, missing or archived practices, missing linked goals, empty actions, archived or paused systems, requested dates, and local calendar boundaries. Selectors must not mutate state and must be deterministic and unit-testable.

A simple first rule is: a system action level is satisfied when at least one linked practice assigned to that level has a positive existing event on the requested local date. Document the rule rather than hiding it inside a score.

## 7. UI Hierarchy

Keep the stable destination structure. The internal route may remain `growth` for compatibility; change visible labels before attempting a route migration.

```text
Today | Time | Systems | Reflect | Insights
```

Today should answer:

1. Which system matters now?
2. What is the smallest useful action?
3. What should happen next?
4. What is the recovery option if the day goes badly?

Recommended order:

```text
Greeting and date
Today's System
Immediate action
Today's Agenda
Next existing Reminder
Today's Practices
Small progress summary
Future Plans
```

Adapt Growth into Systems. Show active systems first and preserve advanced hubs below an `Advanced Tools` section. Preserve Domains, Skills, Mind Map, Transformation, Progression Lab, Roadmap, Library, Things I Learned, Explorations, Compounding, Body, Workout, and Recall.

The first system form should ask only for name, life area, purpose, minimum action, standard action, trigger, preferred time, and recovery. Put stretch, practice links, goal/target links, skills, routines, reminder references, time blocks, review cadence, priority, icon, and Today visibility under More options.

Quick Add may expose `Practice`, `System`, `Task`, `Time Block`, `Reminder`, and `Note`. Existing goal creation must remain available as an outcome path.

## 8. Multi-Session and Multi-Account Protocol

The shared GitHub repository is the source of truth. A new account must not trust memory or earlier chat claims.

At session start:

1. Confirm repository and branch.
2. Confirm AI Studio synchronization.
3. Read `AI_WORKFLOW.md` and `HANDOFF.md`.
4. Read this playbook.
5. Read `SYSTEMS_AUDIT.md`, `SYSTEMS_PROGRESS.md`, `SYSTEMS_DECISIONS.md`, `SYSTEMS_UI_SPEC.md`, and the latest session log if present.
6. Inspect actual current files.
7. Identify protected alarm/native files.
8. List the exact files to change.

Maintain:

```text
SYSTEMS_AUDIT.md
SYSTEMS_PROGRESS.md
SYSTEMS_DECISIONS.md
SYSTEMS_UI_SPEC.md
docs/sessions/YYYY-MM-DD_systems-session-N.md
```

Required progress headings:

```md
# Life Systems Progress
## Current phase
## Current session
## Completed
## In progress
## Not started
## Blocked
## Files changed in the latest session
## Tests run and results
## Data migration status
## UI parity status
## Known risks
## Exact next action
## Stop point for quota
```

Only one account/session modifies the shared repository at a time. Before switching accounts, confirm the previous session is finished, synchronization completed, progress and session files exist, and no file is half-written.

If quota is low, stop after a coherent file group, run the smallest relevant checks, update progress, write the next prompt, synchronize, and end cleanly. Never leave a half-migrated type or broken import.

## 9. Required Implementation Phases

### Phase 0 — Read-only audit

Create or update audit documents. Inspect types, state, creation/edit paths, completion mutations, persistence, migrations, tests, Today, Growth, media, native boundaries, and alarm files. Do not modify application code.

### Phase 1 — Types and compatibility

Add optional types, optional `AppState.systems`, normalization, migration, and backup round-trip coverage. Old states load; systems are not duplicated; existing events remain canonical.

### Phase 2 — Pure logic

Implement and test selectors for status, Today choice, action level, weekly days, friction, adjustment, recovery, MVD, and low-energy behavior.

### Phase 3 — Creation and management

Add create, edit, pause, resume, archive with confirmation, practice links, optional outcome links, minimum, standard, trigger, recovery, cadence, and Today visibility.

### Phase 4 — Systems screen

Adapt Growth. Systems first, advanced tools preserved. Add empty, active, paused, archived, detail, and missing-reference states.

### Phase 5 — Today

Add one Today’s System card. Preserve greeting, date, agenda, time blocks, reminders, routines, MVD, low-energy, friction, future plans, back behavior, and existing visual language.

### Phase 6 — Reflect and Insights

Add compact weekly system review, friction-to-adjustment suggestions, active-day summaries, and systems needing adjustment. Preserve existing analytics formulas.

### Phase 7 — Regression and cleanup

Run all tests, type checks, production build, backup/import verification, old-state compatibility, visual QA, and protected-file diff checks. Do not build an APK unless separately requested.

## 10. Testing Requirements

Test old state with no systems, empty systems, active systems, multiple systems, paused and archived systems, missing practices, archived practices, missing goals, empty actions, check/count/duration/step practices, creation/edit, export/import, migration, repeated migration, local-date boundaries, low-energy, MVD, recovery, needs adjustment, and Today selection.

UI checks must cover empty, active, minimum, standard, stretch, recovery, paused, missing link, dark mode, small phone, keyboard, back behavior, no horizontal overflow, and touch targets.

Use the repository’s exact commands:

```bash
npm test
npx tsc --noEmit
npm run build
```

The exact scripts are in `package.json`: `npm test` runs `npx tsx --test tests/*.test.ts`; `npm run build` runs `tsc && vite build`; `npm run lint` runs `npx tsc --noEmit`.

## 11. Core LLM Rules

Before changing anything, read the workflow, handoff, playbook, progress, decisions, audit, and latest session log. Inspect current code. List files. Explain preservation of old behavior and saved data.

During implementation, do one phase at a time. Do not delete working features. Do not duplicate storage or completion history. Do not change alarm behavior, backup behavior, native Android, or media storage unless explicitly authorized. Preserve visual language and responsive behavior. Use progressive disclosure. Add tests before declaring the phase complete.

After implementation, report every changed file, every test and exact result, migration and backup implications, UI impact, remaining risk, updated handoff documents, and the exact next action. Do not claim completion because the app compiles once.

## 12. Copy-Ready Phase Prompts

### Audit prompt

```text
We are adding a non-destructive Life Systems layer to the existing Self-Care Hero/BloomQuest app. Do not modify application code yet. Read AI_WORKFLOW.md, HANDOFF.md, the Life Systems playbook, FEATURE_REGISTER.md, docs/ARCHITECTURE.md, the current types, AppContext, Today, Growth, Skills, persistence, media, native, alarm, and tests. Audit every current goal, habit, skill, practice, task, routine, target, reminder, time block, review, and completion path. Create or update SYSTEMS_AUDIT.md, SYSTEMS_PROGRESS.md, SYSTEMS_DECISIONS.md, and SYSTEMS_UI_SPEC.md. Record exact safe and protected boundaries. Do not claim implementation is complete.
```

### Types prompt

```text
Implement only optional LifeSystem types, runtime normalization, migration, and backup compatibility after auditing the current schema version. Existing fields remain unchanged. Old states without systems load. Existing state.ev remains the only completion history. Do not change UI, alarms, native code, media storage, or navigation. Add tests for old state, new state, repeated migration, export, and import. Run exact repository checks and update handoff files.
```

### Selector prompt

```text
Implement pure Life Systems selectors and tests. Use existing EventRecord and DateUtils conventions. Cover not started, minimum, standard, stretch, recovery, friction, missing links, paused systems, weekly boundaries, MVD, low energy, and deterministic Today selection. Do not touch UI, alarms, reminders, backup, media, or native code.
```

### UI prompt

```text
Adapt Growth into Systems without adding a new primary tab. Systems appear first; every advanced hub remains. Build clear active, empty, paused, archived, detail, and composer states. Use existing tokens, presets, densities, dark/light behavior, and touch targets. Remove vague labels, fake progress, duplicate cards, and placeholder actions. Do not change Today or alarms in this phase.
```

### Today prompt

```text
Add exactly one Today’s System card to TodayScreen. Preserve agenda, reminders, routines, time blocks, MVD, low-energy, friction logging, future plans, back behavior, and existing visual language. Route completion through existing practice mutations and state.ev. Do not change alarm code, native code, backup code, or create duplicate events. Test every state and viewport.
```

### Final verification prompt

```text
Perform read-only verification. Run npm test, npx tsc --noEmit, and npm run build. Verify old state, new state, persistence, export/import, date boundaries, no duplicate event history, Today density, Growth preservation, MVD, low energy, dark mode, touch targets, and native/alarm file boundaries. Report exact results, defects, and deferred work. Do not make speculative fixes or build an APK.
```

## 13. Manual Acceptance Checklist

- User can create a system with a minimum and standard.
- Stretch is optional.
- Trigger and recovery are understandable.
- Existing practices can be linked.
- Goals remain optional outcomes.
- System appears on Systems and can be opened.
- Do Minimum routes through the existing mutation.
- Existing events update the system status.
- Pause/resume/archive are safe.
- Today shows one clear priority system.
- Recovery is offered without guilt.
- MVD and low-energy prefer minimum.
- Friction can lead to adjustment.
- Old backups load and new backups include systems.
- Existing reminders, alarms, time blocks, routines, reviews, analytics, native work, dark mode, and back behavior remain intact.

## 14. Scope Boundaries

In scope: Life Systems types, selectors, management UI, Today card, terminology, recovery/friction presentation, reviews, insights, backward-compatible persistence, tests, documentation, and the companion educational guide.

Not automatically in scope: native rewrite, alarm scheduling, application ID, signing, WebView fallback, old-code deletion, replacing goals with systems, cloud sync, online AI, APK creation, publication, or changing the user’s overall visual identity.

## 15. Quality Standard

This is not a cosmetic label change and not permission to rewrite the repository. A high-quality result is understandable, safe for old data, safe across sessions, testable, reversible, consistent with the current visual language, compatible with backups, compatible with native boundaries, and small enough to continue across quota-limited sessions.

## 16. Recommended Session Order

```text
Session 1: Read-only audit and documentation
Session 2: Types, normalization, persistence compatibility
Session 3: Pure selectors and unit tests
Session 4: System creation and editing
Session 5: Systems list and detail UI
Session 6: Today integration
Session 7: Reflect and Insights integration
Session 8: Full regression, backup/import, visual QA, and documentation
Session 9: Manual review and release planning only after verification
```

## 17. Definition of Done

The work is complete only when the data model, old-state loading, backups, create/edit flow, practice references, canonical events, Today hierarchy, minimum/standard/stretch, recovery, friction adjustment, Systems presentation, optional goals, existing reminders and alarms, time blocking, routines, reviews, analytics, tests, type checks, build, visual QA, and multi-session documentation are all demonstrated. No APK is produced unless separately requested.

The final user-facing result should feel simple:

```text
Here is the system I am using.
Here is the smallest useful action.
Here is what to do next.
Here is how to recover.
Here is what to adjust when real life changes.
```

---


---

## 18. Implementation Contract

A Life Systems implementation is incomplete if it only adds a title, a card, or a `systems` array that is never used. It must survive old state loading, local-date boundaries, missing references, backup round trips, persistence, low-energy mode, friction logging, and repeated sessions.

Required invariants:

1. `state.ev` remains the only canonical existing completion history.
2. A `LifeSystem` stores links and configuration, not copies of practices, events, reminders, or goals.
3. Missing linked entities do not crash selectors or UI.
4. Paused and archived systems are not selected as Today’s active system.
5. User-facing dates use the repository’s local `DateUtils` conventions.
6. Old backups load with `systems` absent.
7. Large media remains outside state mirrors through the existing media store.
8. New UI uses existing tokens, density, dark/light behavior, and touch rules.
9. Mutations use functional `setState` or existing context actions.
10. TypeScript passing alone is not completion.

Normally safe files include types, pure selectors, focused tests, the systems portion of Growth, focused components, AppContext interfaces/actions, and a narrowly scoped persistence migration after audit. Protected files include alarm scheduling, native receivers/services, application ID/signing, media schema, backup reset behavior, event semantics, and native Android architecture.

## 19. Data Model and Normalization

```ts
export type SystemLevel = 'minimum' | 'standard' | 'stretch';
export type SystemStatus = 'active' | 'paused' | 'archived';
export type SystemPriority = 'essential' | 'high' | 'normal' | 'low';
export type SystemActionKind = 'check' | 'count' | 'duration' | 'step' | 'existing_practice';

export interface SystemActionLevel {
  level: SystemLevel;
  title: string;
  description: string;
  kind: SystemActionKind;
  targetValue?: number;
  unit?: string;
  linkedPracticeIds?: string[];
}

export interface LifeSystem {
  id: string;
  name: string;
  icon: string;
  purpose: string;
  whyItMatters?: string;
  domainId?: string | null;
  pillarId?: string | null;
  practiceIds: string[];
  linkedGoalIds: string[];
  linkedTargetIds: string[];
  linkedRoutineIds: string[];
  linkedReminderIds: string[];
  linkedTimeBlockIds: string[];
  minimum: SystemActionLevel;
  standard: SystemActionLevel;
  stretch?: SystemActionLevel;
  trigger?: string;
  preferredTime?: 'morning' | 'afternoon' | 'evening' | 'anytime';
  activeWeekdays?: number[];
  recoveryAction?: string;
  recoveryWindowMinutes?: number;
  reviewCadence: 'weekly' | 'monthly';
  lastReviewedAt?: number;
  nextReviewDate?: string;
  priority: SystemPriority;
  status: SystemStatus;
  isVisibleToday: boolean;
  createdAt: number;
  updatedAt: number;
}
```

Add `systems?: LifeSystem[]` to `AppState` during compatibility work. Do not make it mandatory until all old-state tests pass. A runtime normalizer should repair missing arrays without overwriting custom values:

```ts
export function normalizeLifeSystem(input: Partial<LifeSystem>): LifeSystem {
  const now = Date.now();
  return {
    id: input.id || `system_${now}`,
    name: input.name?.trim() || 'Untitled system',
    icon: input.icon || 'S',
    purpose: input.purpose || '',
    whyItMatters: input.whyItMatters,
    domainId: input.domainId ?? null,
    pillarId: input.pillarId ?? null,
    practiceIds: [...(input.practiceIds || [])],
    linkedGoalIds: [...(input.linkedGoalIds || [])],
    linkedTargetIds: [...(input.linkedTargetIds || [])],
    linkedRoutineIds: [...(input.linkedRoutineIds || [])],
    linkedReminderIds: [...(input.linkedReminderIds || [])],
    linkedTimeBlockIds: [...(input.linkedTimeBlockIds || [])],
    minimum: input.minimum || { level: 'minimum', title: 'Smallest useful version', description: '', kind: 'check' },
    standard: input.standard || { level: 'standard', title: 'Normal version', description: '', kind: 'check' },
    stretch: input.stretch,
    trigger: input.trigger,
    preferredTime: input.preferredTime || 'anytime',
    activeWeekdays: input.activeWeekdays,
    recoveryAction: input.recoveryAction,
    recoveryWindowMinutes: input.recoveryWindowMinutes,
    reviewCadence: input.reviewCadence || 'weekly',
    lastReviewedAt: input.lastReviewedAt,
    nextReviewDate: input.nextReviewDate,
    priority: input.priority || 'normal',
    status: input.status || 'active',
    isVisibleToday: input.isVisibleToday ?? true,
    createdAt: input.createdAt || now,
    updatedAt: input.updatedAt || now,
  };
}

export function normalizeSystemsState(state: AppState): AppState {
  return {
    ...state,
    systems: Array.isArray(state.systems)
      ? state.systems.map(normalizeLifeSystem)
      : [],
  };
}
```

Before choosing a new migration number, inspect the live branch. The reviewed repository has `STORAGE_VERSION = 23`, while a type comment refers to schema v24. Resolve that discrepancy by auditing constants, localStorage keys, tests, import/export, and release notes. Never bump a version merely to silence a type error.

A migration should be idempotent:

```ts
public migrateToNextSystemsVersion(state: AppState): AppState {
  if (!state.v || state.v < NEXT_CONFIRMED_VERSION) {
    state.systems = Array.isArray(state.systems)
      ? state.systems.map(normalizeLifeSystem)
      : [];
    state.v = NEXT_CONFIRMED_VERSION;
  }
  return state;
}
```

Call it once in the existing sequential migration pipeline. Never reset a non-empty user system array.

## 20. Pure Selectors and Event Semantics

Keep system logic outside React. The repository’s `toggleHabit` writes one event `{ t, d, n, c, x }`; `incrementCountHabit` replaces the day’s event with an updated count. Selectors must support both.

```ts
export interface SystemStatusSummary {
  systemId: string;
  status: 'not_started' | 'minimum_kept_alive' | 'standard_completed' | 'stretch_available' | 'recovery_available' | 'needs_adjustment' | 'paused';
  selectedLevel: SystemLevel;
  completedPracticeCount: number;
  linkedPracticeCount: number;
  completionPercent: number;
  activeDaysThisWeek: number;
  frictionCount: number;
  missingPracticeIds: string[];
}

function eventValue(events: EventRecord[], practiceId: string, date: string): number {
  return events
    .filter(event => event.n === practiceId && event.d === date)
    .reduce((sum, event) => sum + Math.max(0, event.c || 0), 0);
}

function actionCompleted(events: EventRecord[], action: SystemActionLevel, date: string): boolean {
  const ids = action.linkedPracticeIds || [];
  const target = action.targetValue ?? 1;
  return ids.some(id => eventValue(events, id, date) >= target);
}
```

Use an explicit date. Use `DateUtils.getDatesBetween` and local date construction for week windows. Do not use UTC slicing for local-day UI logic.

```ts
export function selectTodaysSystem(
  systems: LifeSystem[],
  summaries: Map<string, SystemStatusSummary>,
): LifeSystem | null {
  const rank = { essential: 0, high: 1, normal: 2, low: 3 } as const;
  return systems
    .filter(system => system.status === 'active' && system.isVisibleToday)
    .sort((a, b) => {
      const priority = rank[a.priority] - rank[b.priority];
      if (priority !== 0) return priority;
      return (summaries.get(b.id)?.frictionCount || 0) - (summaries.get(a.id)?.frictionCount || 0);
    })[0] || null;
}
```

Document whether a system level requires one linked practice or all linked practices. The recommended v1 rule is “at least one linked practice assigned to that level,” because it allows existing habits to act as alternative paths. Changing this later requires a decision record and tests.

## 21. AppContext Integration

Add focused actions to the existing context rather than creating another provider:

```ts
interface AppContextType {
  systems: LifeSystem[];
  addLifeSystem: (input: Omit<LifeSystem, 'id' | 'createdAt' | 'updatedAt'>) => LifeSystem;
  updateLifeSystem: (id: string, updates: Partial<LifeSystem>) => void;
  pauseLifeSystem: (id: string) => void;
  resumeLifeSystem: (id: string) => void;
  archiveLifeSystem: (id: string) => void;
}
```

Use functional state updates:

```ts
const addLifeSystem = useCallback((input: Omit<LifeSystem, 'id' | 'createdAt' | 'updatedAt'>) => {
  const now = Date.now();
  const created = normalizeLifeSystem({ ...input, id: `system_${now}`, createdAt: now, updatedAt: now });
  setState(prev => ({ ...prev, systems: [...(prev.systems || []), created] }));
  return created;
}, []);

const updateLifeSystem = useCallback((id: string, updates: Partial<LifeSystem>) => {
  setState(prev => ({
    ...prev,
    systems: (prev.systems || []).map(system =>
      system.id === id
        ? normalizeLifeSystem({ ...system, ...updates, id, updatedAt: Date.now() })
        : system,
    ),
  }));
}, []);

const pauseLifeSystem = useCallback((id: string) => updateLifeSystem(id, { status: 'paused' }), [updateLifeSystem]);
const resumeLifeSystem = useCallback((id: string) => updateLifeSystem(id, { status: 'active' }), [updateLifeSystem]);
const archiveLifeSystem = useCallback((id: string) => updateLifeSystem(id, { status: 'archived', isVisibleToday: false }), [updateLifeSystem]);
```

The provider’s returned context value must include every new function and `systems`. Persistence already watches the whole `state`; do not add an independent systems persistence effect.

For Do Minimum, call the existing practice mutation. Do not write an event from a component:

```ts
function doMinimum(system: LifeSystem, toggleHabit: (id: string) => void): void {
  const practiceId = system.minimum.linkedPracticeIds?.[0] || system.practiceIds[0];
  if (practiceId) toggleHabit(practiceId);
}
```

For count, duration, or step actions, route through the existing mutation owning that event shape. If no canonical mutation exists, disable the action and explain “Link a practice” instead of pretending it completed.

## 22. Migration and Backup Tests

Use the existing `node:test` and `node:assert/strict` style. Required tests include:

```ts
import { describe, it } from 'node:test';
import assert from 'node:assert/strict';
import { SeedData } from '../src/data/seedData';
import { storagePersistence } from '../src/services/storagePersistence';

describe('Life Systems compatibility', () => {
  it('loads a legacy state without systems', () => {
    const legacy = SeedData.createInitialState() as any;
    delete legacy.systems;
    const migrated = storagePersistence.ensureCompleteSchema(legacy);
    assert.ok(Array.isArray(migrated.systems));
  });

  it('preserves a custom system through repeated migration', () => {
    const state = SeedData.createInitialState() as any;
    state.systems = [{ id: 's1', name: 'Movement', practiceIds: [], minimum: {}, standard: {}, status: 'active', isVisibleToday: true }];
    const migrated = storagePersistence.ensureCompleteSchema(state);
    storagePersistence.ensureCompleteSchema(migrated);
    assert.equal(migrated.systems.length, 1);
    assert.equal(migrated.systems[0].name, 'Movement');
  });

  it('includes systems in backup export', () => {
    const state = SeedData.createInitialState() as any;
    state.systems = [{ id: 's1', name: 'Movement' }];
    const backup = JSON.parse(storagePersistence.exportBackup('v3_full', state));
    assert.equal(backup.state.systems[0].id, 's1');
  });
});
```

Adapt the fixture to the live type shape. Add tests for missing practices, archived practices, missing goals, invalid JSON, import round trip, local dates, and the existing media stripping behavior. Do not change the checksum formula without a compatibility decision.

## 23. UI Reference Patterns

The visual reference image should guide hierarchy, not trigger a full redesign. Preserve warm cards, glass surfaces, sage completion, amber focus, existing presets, dark/light modes, and density settings.

A system card needs one status, one clear primary action, and one secondary open action:

```tsx
function SystemCard({ system, summary, onMinimum, onOpen }: Props) {
  const label = {
    not_started: 'Not started',
    minimum_kept_alive: 'Minimum kept alive',
    standard_completed: 'Standard completed',
    stretch_available: 'Stretch available',
    recovery_available: 'Recovery available',
    needs_adjustment: 'Needs adjustment',
    paused: 'Paused',
  }[summary.status];

  return (
    <article className="rounded-3xl border border-[var(--border-subtle)] bg-[var(--surface-glass)] p-4">
      <p className="text-xs uppercase tracking-[0.12em] text-[var(--text-muted)]">Life system</p>
      <h3 className="mt-1 text-lg font-semibold text-[var(--text-primary)]">{system.name}</h3>
      <p className="mt-1 text-sm text-[var(--text-secondary)]">{label}</p>
      <p className="mt-3 text-sm text-[var(--text-secondary)]">{system.minimum.description}</p>
      <div className="mt-4 flex gap-2">
        <button type="button" className="min-h-11 flex-1 rounded-2xl bg-[var(--accent-primary)] px-3 text-sm font-semibold text-white" onClick={onMinimum}>
          {summary.status === 'recovery_available' ? 'Do recovery' : 'Do minimum'}
        </button>
        <button type="button" className="min-h-11 rounded-2xl border border-[var(--border-default)] px-4" onClick={onOpen} aria-label={`Open ${system.name}`}>
          Open
        </button>
      </div>
    </article>
  );
}
```

Use the project’s existing primitives if available. Do not copy this markup into multiple screens; create one reusable component.

The composer should show name, life area, purpose, minimum, standard, trigger, and recovery first. Put stretch, links, reminders, time blocks, cadence, icon, priority, and visibility under More options. Validate minimum and standard. Do not expose the full relational model in the first viewport.

## 24. Today Integration

Add one Today’s System card near the current Daily Focus. Preserve greeting, date, agenda, reminders, routines, time blocks, MVD, low-energy mode, friction logging, future plans, and back behavior. Rename visible `Daily Habits` to `Today's Practices` only if the change does not break accessibility or tests.

States:

```text
Not started       → Do minimum
Minimum complete  → Do standard (optional)
Standard complete → Stretch (optional) or Finish
Recovery          → Do minimum / recovery
Needs adjustment  → Adjust system / Log friction
Paused            → Resume from Systems
```

Low-energy and MVD should prefer minimum without erasing history. Manual proof: tap Do Minimum, verify exactly one existing `state.ev` event, verify selector status, reload, verify persistence, and verify no second event array exists.

## 25. Friction and Review

The repository already has `FrictionLogEntry` and `logFriction`, which prepends entries and limits them to 200. Systems should read that data and suggest modest adjustments:

```ts
export type SystemAdjustment = 'lower_minimum' | 'change_trigger' | 'move_time' | 'clarify_steps' | 'enable_recovery' | 'pause_temporarily' | 'no_change';

export function suggestSystemAdjustment(summary: SystemStatusSummary, reasons: FrictionReason[]): SystemAdjustment {
  if (reasons.includes('unclear_steps')) return 'clarify_steps';
  if (reasons.includes('forgot')) return 'change_trigger';
  if (reasons.includes('low_energy') || reasons.includes('overwhelmed')) return 'lower_minimum';
  if (reasons.includes('need_more_time')) return 'move_time';
  if (summary.frictionCount >= 3) return 'enable_recovery';
  return 'no_change';
}
```

Say “This system may need a smaller minimum,” not “You failed.” Adjustments apply forward; they do not rewrite history. Do not infer causality from simple correlations.

## 26. Image and Asset Optimization

The repository contains large PNG references and duplicate copies under web and Android asset paths. Keep screenshots and moodboards out of runtime imports unless needed. Determine maximum rendered size before shipping an asset. Prefer WebP for complex raster imagery when supported; keep PNG for transparency and crisp lossless art. Use existing `mediaStore.ts` and `EntityIcon` for user media. Store `media://` references in state, not large base64 values.

```tsx
<picture>
  <source srcSet="/assets/system-hero-640.webp 640w, /assets/system-hero-1024.webp 1024w" type="image/webp" />
  <img src="/assets/system-hero-640.png" alt="" width={640} height={360} loading="lazy" decoding="async" />
</picture>
```

Above-the-fold imagery should be small and may use high priority; below-the-fold imagery can be lazy. Set intrinsic width and height to avoid layout shift. Search duplicate copies before adding an asset. Confirm no large data URI appears in exported state and that existing Layer 2 stripping still works.

## 27. Visual QA

Inspect at approximately 360×800, 390×844, 768×1024, and 1280×800 in light/dark and relevant density settings. Check empty, active, minimum, standard, recovery, needs-adjustment, paused, missing-link, long text, keyboard-open, MVD, low-energy, and Today-with-existing-agenda states.

Record:

- no horizontal overflow;
- primary action visibility;
- 44px touch targets;
- readable compact density;
- keyboard focus;
- useful empty/error/paused states;
- no shame language;
- one primary Today system;
- navigation/back behavior;
- no accidental runtime moodboard or screenshot background.

## 28. Session Templates

```md
# SYSTEMS_PROGRESS.md
## Current phase
## Current session
## Completed
## In progress
## Not started
## Blocked
## Files changed in latest session
## Tests run and exact results
## Data migration status
## Backup/import status
## UI parity status
## Known risks
## Exact next action
## Stop point for quota
```

```md
# Systems Session Log
Date:
Account/session:
Repository branch and sync state:

## User-visible result
## Technical result
## Files changed
## Files intentionally not changed
## Tests run and exact results
## Migration impact
## Backup/import impact
## UI impact
## Alarm safety proof
## Open risks
## Exact next prompt
## Safe stopping point
```

Every changed element should also have a short contract: screen, user decision supported, source data, primary action, empty state, error/missing-reference state, paused state, accessibility label, and reason it belongs above the fold.

## 29. Research-Informed Rules

A 2024 systematic review of 41 digital habit-formation studies reported frequent use of feedback/monitoring, associations, goals/planning, prompts/cues, goal setting, and self-monitoring [1]. A systematic review/meta-analysis reports that many health behaviors take roughly 2–5 months to become automatic, with substantial variation, and rejects the simplistic 21-day promise [2]. A mobile health study of 64 adults over 28 days found an overall reminder association with daily goal achievement and an interaction between reminder frequency and distribution [3]. A 28-study review identified goal setting, self-monitoring, feedback, prompts/cues, rewards, and social support as repeatedly associated with app engagement, while warning about cognitive load and unintended effects of social comparison [4]. A small 14-person pilot combining self-compassion, goal setting, and self-monitoring reported promising short-term findings and emphasized simple, efficient, interactive design, while calling for longer trials [5].

Product consequences: make cue, minimum, feedback, and review visible; do not promise 21-day automaticity; use careful reminder references without changing alarms; reduce cognitive load; use recovery and non-shaming copy; do not make clinical claims.

## 30. Anti-Shortcut Review

Search new diffs for unexplained `any`, `as unknown as`, new localStorage keys, new event arrays, new alarm calls, fake progress, placeholder buttons, hard-coded colors, debug logs, duplicated JSX, missing empty states, and forms without validation. Each finding must be fixed or explained in the session log.

## 31. Phase Review Questions

Types: do old states load, does migration preserve custom data, is the version confirmed, and does backup include systems?

Selectors: are they pure, date-explicit, deterministic, missing-reference safe, and tested for MVD/low energy?

UI: are systems first while advanced tools remain, are states complete, and is the visual language preserved?

Today: is there one primary system, one canonical event path, and no crowding?

Final: do tests, type check, build, backup/import, visual QA, and protected-file diff all pass?

## 32. Copy-Ready Implementation Prompts

### Compatibility

```text
Implement only optional LifeSystem types, normalization, migration, and backup compatibility after confirming the live schema version. Preserve all fields and old backups. Keep state.ev canonical. Do not touch UI, alarms, native code, media storage, or navigation. Add old-state, new-state, repeated-migration, export, and import tests. Report exact files and results.
```

### Pure logic

```text
Implement pure selectors for status, Today selection, minimum/standard/stretch, weekly active days, friction, recovery, needs adjustment, MVD, and low energy. Use current EventRecord and DateUtils conventions. Do not touch UI or alarms. Add boundary and missing-reference tests.
```

### UI

```text
Adapt Growth into Systems without a new primary tab. Preserve every advanced hub. Unslopify the UI: remove vague copy, fake metrics, duplicate cards, decorative complexity, and placeholder actions. Use existing tokens and responsive patterns. Add empty, active, paused, archived, detail, and composer states. Do not touch alarms.
```

### Today

```text
Add one Today’s System card. Preserve agenda, reminders, routines, time blocks, MVD, low-energy, friction, future plans, back behavior, and visual language. Route completion through existing practice mutations. Do not create duplicate events or change any alarm/native/backup code. Test all states and viewports.
```

## 33. References

[1]: https://www.jmir.org/2024/1/e54375/ "Digital Behavior Change Intervention Designs for Habit Formation: Systematic Review"
[2]: https://pmc.ncbi.nlm.nih.gov/articles/PMC11641623/ "Time to Form a Habit: A Systematic Review and Meta-Analysis of Health Behaviour Habit Formation"
[3]: https://pmc.ncbi.nlm.nih.gov/articles/PMC5730820/ "Implementation Intention and Reminder Effects on Behavior Change in a Mobile Health Study"
[4]: https://www.frontiersin.org/journals/psychology/articles/10.3389/fpsyg.2023.1227443/full "Potential associations between behavior change techniques and engagement with mobile health apps: a systematic review"
[5]: https://www.cambridge.org/core/journals/public-health-nutrition/article/efficacy-and-acceptability-of-a-pilot-dietary-intervention-focusing-on-selfcompassion-goal-setting-and-self-monitoring/6260A7168B4A95E9BB1522771288121E "Efficacy and acceptability of a pilot dietary intervention focusing on self-compassion, goal-setting and self-monitoring"

---

## 35. Absolute Alarm and Reminder Safety Lock

This is a hard boundary, not a suggestion.

> **Do not change alarm behavior. Do not refactor alarm code. Do not rename alarm fields. Do not alter scheduling, delivery, snooze, escalation, vibration, sound, permissions, Android bridges, receivers, services, or notification channels as part of Life Systems or UI cleanup.**

The current repository contains multiple reminder and alarm paths, including `AlertItem`, `AdvancedReminder`, `MultiDayAlarm`, adaptive reminders, native reminder bridges, Capacitor Preferences, and native Android alarm infrastructure. The Life Systems feature must treat all of these as read-only integration points unless the user separately authorizes alarm work.

### 35.1 Alarm files are protected by default

Before any implementation session, inspect the current branch and identify every file related to:

- `nativeReminderBridge`.
- Android alarm scheduling.
- Alarm receivers, services, workers, boot receivers, and notification channels.
- `AdvancedReminder` and `MultiDayAlarm` persistence.
- Permission requests.
- Sound, vibration, hard-alarm, snooze, escalation, and dismissal behavior.
- Any Capacitor plugin bridge used by alarms.

Record those files in `SYSTEMS_AUDIT.md` under `Protected alarm boundary`. Unless the user explicitly authorizes alarm changes, the files must remain unchanged.

### 35.2 Permitted Life Systems alarm interaction

The systems feature may display existing reminder information or store a reference to an existing reminder ID. It may not create a new alarm engine.

Permitted examples:

```ts
// Safe: reference an existing reminder without changing its behavior.
interface LifeSystem {
  linkedReminderIds: string[];
}

const linkedReminders = (state.advancedReminders || []).filter(reminder =>
  system.linkedReminderIds.includes(reminder.id),
);
```

```tsx
// Safe: navigate to the existing reminder editor without rewriting it.
<button type="button" onClick={() => openExistingReminderEditor(reminder.id)}>
  Edit existing reminder
</button>
```

Prohibited examples:

```ts
// Prohibited: new system-specific scheduling path.
await nativeReminderBridge.scheduleReminder({
  id: `system_${system.id}`,
  // ...new behavior not already owned by the reminder system
});
```

```ts
// Prohibited: modifying alarm delivery from a systems selector.
updateAdvancedReminder(reminder.id, {
  deliveryMode: 'hard',
  snoozeDurationMinutes: 1,
});
```

The examples above are prohibited unless a separate alarm project is authorized. A Life System may say “Reminder linked” or “No reminder linked.” It must not silently change the reminder’s time, delivery mode, sound, vibration, repeat interval, snooze, escalation, permission, or native scheduling.

### 35.3 Alarm regression gate

Any session that changes an alarm-related file must stop and report:

1. The exact file and line changed.
2. Why the change was necessary.
3. Which user authorization permits it.
4. The old and new scheduling behavior.
5. The native and web test results.
6. The rollback plan.

Without that report, the change is invalid. The preferred result for ordinary Life Systems work is:

```text
Alarm files changed: none.
Alarm behavior changed: none.
Reminder IDs preserved: yes.
Native bridge touched: no.
```

The final verification session must run a repository diff or equivalent file comparison and explicitly confirm that protected alarm files are unchanged.

---

## 36. Unslopify the UI: Make It Clear, Calm, and Actionable

“Unslopify” means removing vague, inflated, overloaded, decorative, or pseudo-smart UI that makes the user work to understand what to do. It does not mean flattening the app into a blank minimalist screen. It means every visible element earns its space and has a clear job.

### 36.1 UI anti-slop rules

Every screen, card, button, label, status, and decorative element must pass these tests:

1. **Purpose test:** Can the implementation explain what this element helps the user decide or do?
2. **Priority test:** Is it more important than the content below it?
3. **Action test:** If it looks interactive, does it work?
4. **Language test:** Is the wording specific enough that a tired user knows what happens next?
5. **Repetition test:** Does another element already communicate the same thing?
6. **Data test:** Is the number or badge based on real repository data rather than placeholder math?
7. **Failure test:** What does it show when data is missing, stale, paused, archived, or unavailable?
8. **Accessibility test:** Does it work with keyboard navigation, screen readers, large text, and reduced motion?
9. **Density test:** Does it remain readable at compact density and on a small phone?
10. **Maintenance test:** Is the component using the existing design tokens and patterns rather than introducing a one-off visual language?

If an element fails one of these tests, remove it, simplify it, or move it behind progressive disclosure.

### 36.2 Prohibited pseudo-completeness

Do not add any of the following merely to make a screen appear sophisticated:

- Decorative progress rings with no real calculation.
- “AI-powered” labels when no model or action exists.
- Buttons that only open a toast saying “coming soon.”
- Cards that repeat the same system name, goal, and task three times.
- Multiple competing primary buttons.
- Generic labels such as “Optimize,” “Level up,” “Unlock potential,” or “Continue journey” when a concrete action can be named.
- Numerical scores without an explanation of how they are calculated.
- Streaks that imply moral failure when a day is missed.
- Empty charts with fake zero data.
- Long onboarding paragraphs before the first useful action.
- Tooltips that hide essential information.
- “Smart suggestions” that cannot be dismissed, edited, or traced to actual data.

### 36.3 Better language patterns

Replace vague copy with concrete copy:

```text
Bad:  Optimize your growth journey
Good: Choose one minimum action for this system

Bad:  Unlock your potential
Good: Do the two-minute version

Bad:  Keep the momentum alive
Good: Read one page before bed

Bad:  You fell behind
Good: Recovery is available today

Bad:  Goal progress: 42%
Good: 3 active days this week

Bad:  Smart reminder enabled
Good: Existing reminder linked for 7:00 PM

Bad:  Review your performance
Good: Adjust the trigger, minimum, or recovery action
```

### 36.4 One screen, one decision

The Today screen should primarily answer one question: “What is the smallest useful action I can take now?” The Systems screen should primarily answer: “Which repeatable methods am I maintaining?” Reflect should primarily answer: “What should I adjust based on what happened?” Insights should primarily answer: “What pattern is worth noticing?”

Do not make every screen answer every question. Cross-links are fine; duplicated dashboards are not.

### 36.5 Element contract

Every new UI element must be documented in the implementation session log using this small contract:

```md
Element:
Screen:
User decision supported:
Source data:
Primary action:
Secondary action:
Empty state:
Error or missing-reference state:
Paused/archived state:
Accessibility label:
Why this belongs above the fold:
Why existing UI cannot already do this:
```

This forces the implementation model to explain its work instead of generating decorative markup.

### 36.6 Component contract example

```tsx
interface SystemStatusRowProps {
  label: string;
  value: string;
  helpText?: string;
  onOpen?: () => void;
}

export function SystemStatusRow({ label, value, helpText, onOpen }: SystemStatusRowProps) {
  const content = (
    <>
      <span className="text-sm text-[var(--text-secondary)]">{label}</span>
      <span className="text-sm font-semibold text-[var(--text-primary)]">{value}</span>
      {helpText && <span className="sr-only">{helpText}</span>}
    </>
  );

  if (!onOpen) {
    return <div className="flex min-h-11 items-center justify-between gap-3">{content}</div>;
  }

  return (
    <button
      type="button"
      onClick={onOpen}
      className="flex min-h-11 w-full items-center justify-between gap-3 text-left"
      aria-label={`${label}: ${value}`}
    >
      {content}
    </button>
  );
}
```

The component has one job, explicit data, a clear accessible label, and no decorative score. It can be reused rather than recreated with slightly different markup across Today, Systems, and Reflect.

---

## 37. Detailed LLM Instructions: The Model Must Know What It Is Doing

Every Google AI Studio implementation prompt should require reasoning that is visible in the work report. The model does not need to expose hidden chain-of-thought. It does need to provide concise, checkable engineering reasoning: what it inspected, what it changed, what invariant it preserved, and how it verified the result.

### 37.1 Required pre-edit explanation

Before editing, the model must produce:

```md
## Pre-edit plan

### User-visible problem

### Existing repository behavior being reused

### Exact files to inspect

### Exact files proposed for change

### Protected files that will not change
- Alarm and native reminder files:
- Backup and import files unless required:
- Media store files unless required:
- Other:

### Data-flow explanation
1. User action:
2. Existing context mutation:
3. Canonical state change:
4. Persistence path:
5. Selector/UI update:

### Compatibility risks

### Tests that will prove the change
```

If the model cannot fill in the data flow, it is not ready to edit.

### 37.2 Required post-edit explanation

```md
## Post-edit proof

### What changed

### Why each changed file was necessary

### Existing behavior preserved

### Alarm safety proof
- Alarm files changed: none / exact list
- Alarm behavior changed: none / exact description
- Native bridge touched: no / exact reason

### Data safety proof
- Old state without systems:
- New state with systems:
- Repeated migration:
- Backup export/import:
- Missing linked practice:

### UI proof
- Small phone:
- Dark mode:
- MVD/low energy:
- Keyboard:
- Empty/paused/recovery states:

### Commands and exact results

### Remaining defects

### Next safe action
```

A model must not replace these sections with “Everything works.”

### 37.3 LLM language for safe implementation

Use direct constraints in prompts:

```text
You are implementing one bounded phase in an existing production-like repository.
Your job is not to redesign the product or demonstrate creativity through extra features.
Your job is to make the smallest correct change that satisfies the phase while preserving existing behavior.

Treat alarm and native reminder code as read-only.
Treat state.ev as the canonical existing completion history.
Treat the current visual tokens and components as the design authority.
Treat old saved state and backups as compatibility requirements.
Treat every missing reference and empty state as a normal case, not an exception to ignore.

Do not invent a new storage model when an existing entity can be referenced.
Do not add a button unless it has a real action and a tested state transition.
Do not add a number unless its source and calculation are documented.
Do not claim success without exact test results and manual QA evidence.
```

### 37.4 Slop detection checklist for code review

Search the diff for:

- `any` added without a documented boundary reason.
- `as unknown as` used to silence a type mismatch.
- `TODO`, `FIXME`, `coming soon`, or `placeholder` inside user-visible completed flows.
- `console.log` debugging left in new UI.
- New hard-coded colors that bypass design tokens.
- New direct `localStorage` keys for systems.
- New event arrays or completion names.
- New alarm scheduling calls.
- Components over 300 lines that combine data, business logic, and presentation.
- Repeated JSX with only label differences instead of a data-driven component.
- Buttons with no `onClick`, forms without validation, or links with `href="#"`.
- Fake progress based on array length when the underlying metric is not defined.

Finding one of these does not automatically mean the code is wrong, but the session must explain it and either fix it or record why it is safe.

---

## 38. Unforeseen Situations: System Design Must Include Real Life

A Life System is not a perfect-day schedule. Each system must answer what happens when the user is tired, sad, sick, busy, interrupted, traveling, underslept, emotionally overwhelmed, or unexpectedly responsible for someone else.

### 38.1 Required planning fields

Every useful system should define:

```text
Normal trigger:
Minimum action:
Standard action:
Stretch action, if any:
Recovery action:
Low-energy version:
Bad-mood version:
Time-pressure version:
Travel or environment fallback:
What counts as enough today:
When to pause instead of push:
Review question:
```

The UI does not need to expose all fields at creation time. The data model or detail view should make them available through progressive disclosure when appropriate.

### 38.2 Scenario mapping

| Situation | System response | UI language |
|---|---|---|
| Low energy | Use minimum or recovery action | “Minimum is enough to keep it alive.” |
| Bad mood | Offer a low-cognitive-load action and optional skip without shame | “Choose the gentlest useful version.” |
| No time | Use a time-pressure fallback | “Do the two-minute version before the next commitment.” |
| Missed trigger | Offer recovery window or a new trigger | “The original cue passed. Choose a new cue.” |
| Travel | Use an environment-independent substitute | “Use the travel version.” |
| Illness or pain | Pause or replace with a safe rest action; do not prescribe medical behavior | “Pause or choose a non-strenuous alternative.” |
| Unexpected emergency | Log context without penalizing the user | “Today changed. Record what happened if useful.” |
| Repeated friction | Suggest system adjustment | “The system may be too large or poorly cued.” |
| Success with spare energy | Offer standard or stretch as optional | “You can continue, but you are not required to.” |

The app must not give medical advice or encourage unsafe exercise during illness or pain. It should allow pausing, replacing, or consulting appropriate care outside the app.

### 38.3 Example system with contingencies

```text
System: Evening Reset
Purpose: Make tomorrow easier and reduce morning chaos.

Normal trigger: After evening prayer.
Minimum: Put one item in tomorrow's place.
Standard: Put away five items and check tomorrow's first commitment.
Stretch: Complete a 10-minute room reset and prepare clothes.

Low-energy version: Put away one item while seated.
Bad-mood version: Drink water, breathe for one minute, then choose one item.
Time-pressure version: Prepare only the first item needed tomorrow.
Travel version: Put the next essential item beside the bag or door.
Recovery: Do the minimum before sleep, even if the normal trigger was missed.
Pause condition: If sick, grieving, or in an emergency, mark the system paused and resume later.
Review question: Was the trigger realistic and was the minimum genuinely small?
```

The system remains valid because its method adapts to conditions while preserving the same purpose.

---

## 39. Full Alarm-Safe Master Prompt for Google AI Studio

```text
We are improving the existing Self-Care Hero/BloomQuest app by adding a non-destructive Life Systems organizing layer.

HARD SAFETY RULE:
Do not change, refactor, rename, reschedule, retime, or otherwise modify any alarm or reminder behavior. Do not touch native alarm code, alarm receivers, notification channels, sound, vibration, snooze, escalation, permissions, or the native reminder bridge. Do not change alarm-related files unless the user separately authorizes an alarm-specific task. Systems may only display or reference existing reminders by ID.

SECOND HARD RULE:
Unslopify the UI. Remove vague labels, fake progress, duplicate cards, decorative complexity, placeholder actions, unnecessary badges, and pseudo-smart copy. Every visible element must have a documented purpose, real source data, a working action if interactive, and empty/error/paused behavior.

Before changing anything:
1. Read AI_WORKFLOW.md, HANDOFF.md, the Life Systems playbook, SYSTEMS_AUDIT.md, SYSTEMS_PROGRESS.md, SYSTEMS_DECISIONS.md, and the latest session log.
2. Inspect the actual current branch and files. Do not trust memory or prior chat claims.
3. Audit schema version constants because the repository may contain comments and storage code that disagree.
4. Identify protected alarm files and confirm they will remain unchanged.
5. Trace the existing action from UI to AppContext mutation to state.ev or the owning entity to persistence.
6. List exact files to change and exact files not to change.

Implementation rules:
- Add systems as an organizing layer, not as a replacement for goals, habits, skills, tasks, routines, targets, reminders, time blocks, reviews, or analytics.
- Keep state.ev as the canonical completion history.
- Reuse toggleHabit, incrementCountHabit, slider, routine, time-block, friction, and backup paths where applicable.
- Do not create systemEvents, duplicate completion arrays, or a new localStorage store.
- Use local calendar date helpers consistent with DateUtils.
- Handle old state without systems, empty systems, missing linked entities, paused systems, archived systems, and partially configured systems.
- Make minimum, standard, stretch, recovery, low-energy, bad-mood, time-pressure, travel, and pause behavior explicit.
- Preserve current design tokens, presets, density, dark/light behavior, touch targets, keyboard behavior, and back behavior.
- Use progressive disclosure. Do not put every advanced field above the fold.
- Prefer concrete copy such as “Do minimum,” “Recovery available,” “Link a practice,” and “Adjust trigger.”
- Do not create a button that only looks complete or displays a fake toast.

Testing rules:
- Add pure selector tests.
- Add old-state and new-state migration tests.
- Add repeated migration/idempotency tests.
- Add backup export/import tests.
- Add date-boundary tests.
- Add event-semantic tests proving one action creates one existing event and no system event history.
- Run npm test, npx tsc --noEmit, and npm run build using the exact package scripts.
- Manually inspect 360x800, 390x844, 768x1024, and 1280x800 in light/dark and relevant density settings.
- Inspect empty, active, minimum, standard, recovery, needs-adjustment, paused, missing-link, MVD, low-energy, keyboard-open, and long-text states.
- Verify protected alarm files are unchanged.

Before reporting completion, provide:
- Exact files changed.
- Exact protected files not changed.
- Data-flow explanation.
- Alarm safety proof.
- Migration and backup proof.
- Test commands and exact results.
- Manual UI QA results.
- Remaining defects and deferred items.
- Updated SYSTEMS_PROGRESS.md, SYSTEMS_DECISIONS.md, and session log.
- One exact next action for the next session.

Do not say “complete” if any required test, state, or documentation is missing.
```

---

## 40. Interactive Teaching Content Required by the Companion HTML Guide

The companion HTML guide should teach the user through decisions rather than present a long manual. It should include these lessons:

1. **What is a system?** Outcome versus repeatable method.
2. **Choose one life area.** Avoid building ten systems at once.
3. **Write the purpose.** The system should remain useful even if a goal changes.
4. **Define minimum, standard, and stretch.** Minimum must be genuinely doable on a bad day.
5. **Choose a cue.** Use an existing time or event rather than a vague intention.
6. **Add recovery.** Decide what happens after the trigger is missed.
7. **Plan for low energy and bad mood.** Create gentler variants without shame.
8. **Plan for interruptions.** Travel, emergencies, illness, and time pressure require fallback rules.
9. **Link existing practices.** Do not duplicate habits or create a second completion history.
10. **Use Today correctly.** One next action, not a catalog of the whole app.
11. **Review friction.** Adjust the system instead of blaming the user.
12. **Protect alarms.** Existing alarms stay as they are; system design must not break them.

The guide must let the user complete at least one system-building exercise, one bad-day planning exercise, and one review exercise. It should save progress locally in the guide only; it must not write to the BloomQuest app’s storage or pretend to configure the app automatically.


---

## 41. Custom Alarm Sounds and Custom Icons — Safe Scope

Custom sounds and icons are allowed only as a media customization layer around existing reminders, alarms, systems, practices, and supported entities. They are not permission to change the alarm engine.

### 41.1 Absolute boundary

Existing alarm behavior must remain exactly as it is. Do not change scheduling, trigger times, repeat rules, delivery modes, hard-alarm behavior, snooze behavior, escalation, dismissal, notification channels, vibration patterns, sound playback timing, permission behavior, Android receivers, Android services, boot handling, background execution, native reminder bridge contracts, or alarm reliability.

Do not refactor alarm code, rename alarm fields, replace the native alarm implementation, create a second alarm engine, create a second reminder database, or change the meaning of an existing reminder ID.

The permitted difference is that an existing supported reminder may reference a validated custom sound or icon. A system may display that reference. It must not retime, reschedule, escalate, or otherwise alter the reminder.

### 41.2 Audit existing fields before adding anything

The reviewed repository already contains relevant paths that must be inspected before new fields are proposed:

- `src/services/mediaStore.ts` stores media assets in IndexedDB and returns `media://` references.
- `src/components/common/CustomMediaPicker.tsx` already handles image selection and compact WebP conversion.
- `src/components/common/EntityIcon.tsx` resolves emoji, paths, URLs, data URLs, and `media://` references.
- `src/services/nativeReminderBridge.ts` is a protected integration boundary.
- `AdvancedReminder` already includes `customAudioKey` and `customAudioUrl` in the reviewed type.
- `MultiDayAlarm` already includes sound-related fields and `customAudioUrl` in the reviewed type.
- `NodeItem.e` is the existing emoji icon field.
- `storagePersistence.ts` already strips oversized `data:image` and `data:audio` values from the Layer 2 mirror.

Before adding a field, search the current branch and reuse an existing field if it safely represents a reference. New fields must be optional and must not store large base64 data inside `AppState`.

A possible new optional icon field, only if the audit proves it is needed, is:

```ts
customIcon?: string | null;
```

The value must be an emoji, built-in icon ID, normal asset path, or `media://` reference according to the project’s existing conventions.

### 41.3 Safe media data flow

```text
User chooses file
    ↓
Existing picker validates and compresses it
    ↓
Existing mediaStore saves the asset in IndexedDB
    ↓
Entity/reminder stores only media:// reference
    ↓
EntityIcon or existing resolver loads the asset for display
    ↓
Existing reminder/alarm path receives only an already-supported reference
```

For images, reuse `CustomMediaPicker` and `EntityIcon`. Do not copy a full data URI into every system, practice, or reminder.

For audio, first confirm which formats and reference forms the existing native bridge supports. If the current bridge supports an existing `customAudioKey`, `customAudioUrl`, or media reference, populate that supported field without changing scheduling. If the bridge cannot safely consume the selected custom asset, do not modify the bridge during this task. Preserve the default sound or clearly mark the asset as unsupported on that platform.

### 41.4 User experience

Add a compact, progressive-disclosure section to existing supported editors:

```text
Custom sound
[Default sound] [Built-in sound] [Choose audio file]
[Preview] [Remove custom sound]

Custom icon
[Existing emoji/icon] [Choose image]
[Preview] [Remove custom icon]
```

Use specific labels such as `Select sound`, `Preview sound`, `Remove custom sound`, `Select icon`, and `Preview icon`. Do not add fake waveform charts, fake audio metrics, vague labels such as “Smart audio,” or controls that only display a toast.

A custom asset is not active until it has been validated and saved. If the media is missing, corrupted, unsupported, or deleted, show a safe fallback and offer removal or replacement. Existing records with no custom asset must continue using their existing defaults.

### 41.5 Validation

Validate file readability, supported MIME type, file size, image dimensions, audio duration if available, and successful loading before saving the reference. Document the limits chosen for the current project and platform. Do not silently convert a file into a format that the native bridge cannot use.

### 41.6 Persistence and backup

Test old state with no custom-media fields, new state with a custom sound reference, new state with a custom icon reference, export/import round trip, deleted media reference, unsupported media, removal/replacement, and Layer 2 quota behavior. The actual media remains in the existing media store or follows the existing backup policy; the entity stores only its reference.

Do not create a new localStorage key or media database. Do not change backup reset behavior. Do not change the checksum formula without a documented compatibility decision.

### 41.7 Alarm regression gate

Before and after implementation, prove that the reminder ID, scheduled timestamp, repeat rule, delivery mode, snooze, escalation, vibration, notification channel, permissions, native bridge method, and receiver/service behavior are unchanged. Confirm that protected alarm/native files have no unintended diff.

The preferred final report is:

```text
Alarm files changed: none.
Alarm behavior changed: none.
Reminder IDs preserved: yes.
Scheduling changed: no.
Native bridge changed: no.
Custom media storage: existing mediaStore only.
Fallback for unsupported custom audio: existing default sound.
```

### 41.8 Required tests and manual QA

Add tests for default reminder, existing custom audio fields, custom sound reference save/reload, custom icon save/reload, backup export/import, old state, missing media fallback, unsupported MIME type, size rejection, remove/replace, oversized data-URI stripping, unchanged alarm payload/timing, and unchanged native alarm files.

Manually inspect default sound, custom sound, custom icon, removal, deleted media, unsupported files, light/dark mode, compact density, small phone, keyboard, back behavior, no horizontal overflow, and existing alarm behavior.

Use the repository’s exact commands:

```bash
npm test
npx tsc --noEmit
npm run build
```

Do not build an APK unless separately requested.

---
