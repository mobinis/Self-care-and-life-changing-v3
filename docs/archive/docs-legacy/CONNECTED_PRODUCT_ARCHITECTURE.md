# BloomQuest — Connected Product & Relational Architecture

**Document Type:** Core Architectural Specification  
**Task Authority:** BQ-004 (Research and final connected product architecture)  
**Status:** Approved Architectural Authority  
**Schema Predecessor:** AppState Schema v19 (`src/types/index.ts`)  
**Target Migration Schema:** AppState Schema v20 (Planned for BQ-005 / BQ-006)  

---

## 1. System Vision: One Connected Life Operating System

The primary failure mode of productivity and wellness applications is **data siloing**: a user writes a goal in one tab, creates to-do items in another, plans time blocks in a third calendar view, and logs workouts in a fourth, resulting in desynchronized schedules, fragmented progress tracking, and cognitive overwhelm.

BloomQuest eliminates data siloing by organizing all personal growth around an **interconnected graph of shared entities**. Completing, rescheduling, or updating an entity in any view automatically updates all linked views and emits a single, authoritative progress event.

---

## 2. Entity-Relationship (ER) Model

```text
┌────────────────────────────────────────────────────────┐
│               Transformation Domain                    │
│  (e.g., Sleep, Fitness, Career, Emotional Wellbeing)   │
└───────────────────────────┬────────────────────────────┘
                            │ 1 : N
                            ▼
┌────────────────────────────────────────────────────────┐
│                        Goal                            │
│  (Quarterly sprint, milestone target, or life vision)  │
└───────┬───────────────────┬────────────────────┬───────┘
        │ 1:N               │ 1:N                │ 1:N
        ▼                   ▼                    ▼
┌──────────────┐    ┌────────────────┐   ┌───────────────┐
│    Skill     │    │ Habit/Routine  │   │  Task/Action  │
│ (Tree nodes, │    │ (Anchor cues,  │   │ (Checklists,  │
│  reps, SM2)  │    │  daily reps)   │   │  milestones)  │
└───────┬──────┘    └───────┬────────┘   └───────┬───────┘
        │                   │                    │
        │ references        │ references         │ references
        └──────────────┐    │    ┌───────────────┘
                       ▼    ▼    ▼
        ┌────────────────────────────────────────┐
        │               Time Block               │
        │   (Scheduled Day/Week timeline slot,   │
        │    Focus Session, duration, outcome)   │
        └───────────────────┬────────────────────┘
                            │ emits on completion
                            ▼
        ┌────────────────────────────────────────┐
        │             Progress Event             │
        │  (Heatmaps, XP, Radar, Pillar balance) │
        └────────────────────────────────────────┘
```

---

## 3. Relational Entity Specifications

| Entity | Primary ID | Foreign Keys / Relational Links | Role in Interconnected System |
|---|---|---|---|
| **Domain** | `domainId` (string) | `goalIds: string[]` | Top-level life area (1 of 14 transformation domains). Organizes goals and transformation cycles. |
| **Goal** | `goalId` (string) | `domainId?: string`, `parentGoalId?: string`, `skillIds: string[]`, `taskIds: string[]`, `habitIds: string[]` | Directional objective. Aggregates progress from its child skills, habits, and tasks. |
| **Skill** | `skillId` (string) | `goalId?: string`, `domainId?: string`, `parentSkillId?: string`, `timeBlockIds: string[]` | Capability in radial mind map or active recall deck. Tracks proficiency level (0–10) and SM-2 retention. |
| **Habit** | `habitId` (string) | `domainId?: string`, `goalId?: string`, `timeBlockIds: string[]` | Recurring action with implementation anchor (`⚓ [Anchor Cue]`). Tracks streak, consistency, and history. |
| **Task** | `taskId` (string) | `goalId?: string`, `skillId?: string`, `domainId?: string`, `timeBlockId?: string` | One-time or sprint action item with checklist and priority. Directly schedulable into time-blocks. |
| **TimeBlock** | `blockId` (string) | `linkedEntityType: 'task' \| 'habit' \| 'skill' \| 'domain' \| 'standalone'`, `linkedEntityId?: string` | Timeline allocation on Day/Week calendar. Never duplicates the linked task; holds reference only. |
| **ProgressEvent** | `eventId` (string) | `sourceEntityType: string`, `sourceEntityId: string`, `timestamp: number`, `pillar: 'learn' \| 'build' \| 'body'` | Canonical historical record of completed work. Feeds 28-day matrix, muscle heatmap, and radar chart. |

---

## 4. Lifecycle Semantics: Cascade, Archive, Delete & Detach

To prevent accidental data loss or orphaned records, BloomQuest enforces strict lifecycle semantics:

### A. Completion Semantics
- **Atomic Progress**: Completing a task from `TodayScreen`, `TimeBlockingView`, or `FocusSessionModal` marks the task `completed = true`, marks the corresponding time block `outcome = 'completed'`, and emits **exactly one** `ProgressEvent`.
- **Parent Goal Non-Cascade**: Completing a subtask or habit advances the parent goal's progress percentage (`completedItems / totalItems`), but does **not** automatically close the parent goal unless explicitly chosen by the user.

### B. Scheduling & Rescheduling Semantics
- **Reference-Only Scheduling**: Adding a task to a time-block does **not** clone or duplicate the task record. The time-block stores `linkedEntityType = 'task'` and `linkedEntityId = task.id`.
- **Rescheduling**: Moving or resizing a time block updates only the time block's `startTime`, `endTime`, or `date`. The underlying task remains unchanged and intact.

### C. Archival vs Deletion Semantics
- **Soft Archive (Default)**: Archiving a Goal or Domain sets `isArchived = true`. All child habits, tasks, and historical progress events remain intact in the database and historical heatmaps.
- **Detach on Removal**: If a Goal is deleted:
  - Child Tasks and Habits are **not** deleted. Their `goalId` foreign key is safely detached (`goalId = undefined`), moving them to the user's General Backlog.
  - Historical `ProgressEvents` are **never** deleted, preserving historical contribution matrices and XP totals.
- **Hard Delete (Guarded)**: Deleting a single task or habit requires explicit UI confirmation. If a scheduled future time-block points to that item, the user is prompted: *"Keep time block as open placeholder or remove?"*

---

## 5. Event Emission & De-Duplication Pipeline

To prevent double-counting of XP, streaks, or heatmap cells across views:

```text
Action Trigger (e.g. User checks task in Today screen)
                 │
                 ▼
AppContext Dispatcher: completeTask(taskId)
                 │
                 ├─► 1. Check if event already emitted for (taskId, dateStr)
                 │      └─► IF already recorded: STOP (idempotent guard)
                 │
                 ├─► 2. Update task.completed = true
                 │
                 ├─► 3. If linked time-block exists for dateStr:
                 │      └─► Update timeBlock.outcome = 'completed'
                 │
                 ├─► 4. Emit single ProgressEvent { sourceEntityId: taskId, xp: 20, pillar: 'build' }
                 │
                 ├─► 5. Update Daily Three / Pillar progression
                 │
                 └─► 6. Trigger debounced persistence to IndexedDB (Tier 1) & LocalStorage (Tier 2)
```

---

## 6. Cross-Screen Synchronization Topology

The shared state architecture connects all 5 primary navigation tabs seamlessly:

1. **Today Dashboard (`TodayScreen.tsx`)**:
   - Displays scheduled time-blocks for today alongside Daily Three keystone habits and anti-goals.
   - Quick Add creates tasks that can be immediately assigned a time block without leaving the dashboard.
2. **Growth Hub (`GrowthScreen.tsx`)**:
   - **Workouts**: Completing a calisthenics workout marks the workout block complete and highlights the anatomical muscle heatmap.
   - **Mind Map & Skills**: Skills can be scheduled for study directly from the radial tree node drawer.
   - **Time Blocking**: Displays the full day/week timeline with drag-and-drop assignment from the unscheduled backlog.
   - **Transformation Studio (Milestone 5)**: 14 domains map goals and habits directly into the Today schedule.
3. **Reflect Hub (`ReflectScreen.tsx`)**:
   - Evening reflection pulls completed time-blocks and habits into the daily review ledger.
   - Insights from reflection can be converted into an action item with 1 tap.
4. **Insights Hub (`InsightsScreen.tsx`)**:
   - Aggregates progress events from tasks, habits, calisthenics, and reading into the 28-day contribution matrix and pillar balance radar chart.
