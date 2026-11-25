# BloomQuest — Canonical Product, Design & Engineering Specification

**Document type:** Canonical project requirements and implementation authority  
**Status:** Approved direction; implementation not yet authorised beyond BQ-001 audit  
**Visual identity:** A — Modern Glass OS  
**Organisation:** Hybrid  
**Visual intensity:** Immersive  
**Core product principle:** One interconnected, offline-first personal life operating system  
**Execution rule:** One task at a time, verified and documented before the next task begins.

> This document consolidates the user's previous redesign, transformation-studio, time-blocking, interconnection, analytics, research, and multi-session handoff requirements. If older project notes conflict with this document, this document is the current product direction unless the user explicitly changes it. Existing working features and user data must not be discarded to satisfy a visual redesign.

---

## 0. Non-negotiable instructions to every AI or developer

1. Read this entire document before proposing or changing code.
2. Do not implement the whole roadmap at once. Work on **one task ID only** at a time.
3. The currently authorised task is **BQ-001 — Existing Project Audit and Verified Baseline**. Do not begin BQ-002 or any implementation task until BQ-001 is documented and the user or project owner authorises the next task.
4. Inspect the actual supplied repository and source. Do not rely on old assistant claims, old handoffs, screenshots, generated bundles or assumptions when source can be inspected.
5. Do not silently delete, replace, rename, rewrite, migrate or redesign existing functionality or data.
6. Before every change, identify scope, dependencies, affected files, risks and acceptance criteria. Make the smallest safe change.
7. After a task, run appropriate tests/builds, inspect the diff, record exact commands and outcomes, document unresolved issues, and only then mark it verified.
8. Never claim a test, build, commit, GitHub update, APK, migration or feature is complete unless it actually succeeded and evidence is recorded.
9. If the supplied archive is damaged, incomplete, lacks Git history, or contains conflicting project variants, document that and stop where reliable inspection is no longer possible. Do not repair or invent missing source during the audit.
10. Do not commit credentials, signing keys, private user data, journal entries or other secrets. Treat any exposed private signing material as a security incident requiring owner review and possible key rotation.
11. Keep the app local-first and offline-capable. Online functionality must be optional, transparent and consent-based, especially for sensitive personal information.
12. If a task cannot be completed safely in one session, stop at a clean checkpoint and write a handoff for the next session/account.

### Task status vocabulary

- `NOT STARTED`
- `IN PROGRESS`
- `BLOCKED`
- `IMPLEMENTED — NOT VERIFIED`
- `VERIFIED`
- `REGRESSION FOUND`
- `DEFERRED — APPROVED`

A task is `VERIFIED` only when its acceptance criteria and relevant tests pass. A visual preview alone is not verification.

---

## 1. Product vision and principles

BloomQuest should become a coherent personal life operating system that helps a person decide what matters, turn intentions into actions, allocate time realistically, learn and practise skills, improve selected areas of life, reflect, and understand progress.

### Product principles

- **One connected system:** goals, skills, tasks, habits, routines, learning plans, time blocks, milestones, notes and reviews are linked records—not isolated copies.
- **One source of truth:** completing or rescheduling an item from one screen updates all relevant screens.
- **Action from anywhere:** create, edit, link, schedule, complete, pause and review items from any relevant context.
- **Offline-first:** core planning, tracking, reflection, analytics and backup workflows work without internet.
- **Private by default:** personal records remain local unless the user explicitly chooses an online action after a clear disclosure.
- **Preserve existing features:** new functionality extends the app; it does not erase or casually replace existing tools.
- **Flexible, humane progress:** missed days invite review or rescheduling, not punishment, shame or forced streak recovery.
- **Evidence-aware:** distinguish recorded facts, user-entered estimates, recommendations and research interpretations.
- **Accessible and practical:** readable contrast, touch targets, reduced motion, clear labels and usable non-chart alternatives.

## 2. Approved visual direction

Use **Modern Glass OS**, **Hybrid organisation**, **Immersive visual intensity**.

- Premium, modern glass surfaces, layered depth, restrained translucency, clear hierarchy and refined motion.
- Immersive presentation is welcome, but clarity, speed, accessibility, legibility and battery/performance take priority.
- Keep navigation predictable and information architecture coherent; do not scatter tools across unrelated destinations.
- Use reusable design tokens and shared components after the current design system is audited.
- Do not treat previous Nature/Sage design proposals as the current visual authority. Existing useful brand assets may be retained where compatible, but the approved direction is Modern Glass OS.
- Avoid excessive neon, clutter, decorative charts, leaderboard pressure, shame-based scoring, body-rating interfaces and unnecessary onboarding friction.

## 3. Core architecture: interconnected records

The following is a conceptual relationship model, not permission to replace the existing schema blindly:

```text
Life Areas / Domains
  └── Goals
       ├── Projects / Learning Roadmaps
       ├── Skills
       │    └── Sub-skills
       ├── Habits / Routines
       ├── Tasks / Actions
       │    ├── Checklist items
       │    ├── Notes
       │    └── Resources
       ├── Milestones
       └── Time Blocks
            ├── Planned duration
            ├── Actual duration
            └── Session outcome

Linked records generate Progress Events
  ├── Existing heatmap activity
  ├── Consistency and streak history
  ├── Charts and summaries
  └── Reviews and milestones
```

### Interconnection requirements

- A record should have a stable ID and explicit relationship IDs where appropriate.
- Do not create a second task when scheduling an existing task. A time block references the task.
- A task may be linked to a goal, skill, roadmap item, habit, domain or project where relevant.
- A time block may be created from a task, skill action, habit, learning item, transformation action or quick-add flow.
- Completing a task updates its linked views and emits the appropriate progress event once; avoid duplicate counting.
- Completing one subtask must not automatically complete its parent goal unless the goal's defined completion rule says so.
- Rescheduling updates the same block/task relationship, not copies in multiple screens.
- Pausing or archiving a parent should not silently delete unrelated child records or historical evidence.
- Define deletion, archive, detach and cascade semantics explicitly before implementation.
- Existing records and historical events must remain interpretable after schema changes.

### Universal Quick Add

Provide a consistent global/contextual Quick Add for:

- Task / to-do
- Goal
- Skill / sub-skill
- Habit / routine
- Learning topic / roadmap item
- Time block
- Note / reflection
- Milestone

Allow linking to an existing goal, skill, project, domain, roadmap item or time block during creation when useful. Keep the flow lightweight; do not force users through a large form for simple entries.

## 4. Time Blocking & Time Boxing — core feature

Time Blocking is a first-class operating feature, not a minor calendar utility. It should be accessible from primary navigation or a clearly visible Today entry, with quick access from relevant Growth Lab and task contexts.

### 4.1 Views

- **Day:** detailed timeline, current time, blocks, gaps and breaks.
- **Week:** weekly overview, workload distribution and unscheduled items.
- **Agenda:** chronological list of upcoming blocks and deadlines.
- **Focus:** active block, timer, objective, checklist, notes and completion controls.
- **Backlog:** unscheduled tasks and actions.
- **Review:** planned versus actual time, completed work, interruptions, carryovers and adjustments.

### 4.2 Create blocks from anywhere

Users must be able to:

- Schedule an existing task without duplicating it.
- Create a new task, skill action, habit, learning item or transformation action directly inside a time block.
- Schedule a roadmap goal's subtopic, a book/video learning action, a workout, a routine or a personal improvement action.
- Turn a reflection insight into an action and schedule it.
- Drag or otherwise assign a backlog item to a calendar time where platform interaction supports it.
- Use Quick Add to create an item and choose its time immediately.

Every relevant item should expose a contextual `Schedule` / `Add to Time Blocking` action.

### 4.3 Block fields and controls

Each block should support, as relevant:

- Title, description and linked record IDs.
- Start, end and estimated duration.
- Category, user-defined tags, priority and optional location.
- One-time or recurring schedule.
- Preparation checklist, notes, attachments and resources.
- Reminder/notification settings.
- Actual start/end and completion outcome.
- Reschedule, duplicate, split, extend, shorten, pause and cancel.
- Optional completion reflection and next action.
- Fixed, flexible or protected designation.

### 4.4 Time-boxing behaviour

- Let users allocate a realistic duration to a task and compare estimate with actual time.
- Support custom session lengths; do not force one productivity method or fixed duration.
- Allow unfinished work to be carried forward, split, paused or rescheduled.
- Include breaks, meals, rest and personal commitments.
- Warn about overlapping blocks; let the user choose the resolution.
- Support optional buffers between demanding sessions.
- Allow lighter-day and low-energy planning.
- Never fill every empty minute automatically or imply that every minute must be productive.

### 4.5 Focus session

When a block starts, provide a focused view with:

- Current task and linked goal/skill/domain.
- Countdown or elapsed timer.
- Pause, resume, finish and abandon controls.
- Quick notes and checklist.
- Distraction-reduced presentation.
- Optional ambient sound / existing focus tools where available.
- Completion outcome: done, partly done, interrupted or skipped.

A focus session should update the linked record and analytics once. Completing the linked task elsewhere should be reflected in the block without contradictory states.

### 4.6 Optional scheduling assistance

Suggestions may consider user-approved preferences such as deadlines, priorities, availability, estimated duration, commitments, preferred hours, energy preferences and workload balance. Suggestions must be explainable and user-approved. Never silently rearrange the user's schedule.

## 5. Growth Lab: Looks & Life Maxing — Personal Transformation Studio

Add a dedicated functional destination beside the existing Growth Lab tools. It must not be a static inspiration page or separate mini-app. It uses the shared goals/tasks/skills/time-block/progress system.

### 5.1 Fourteen optional, customisable domains

1. **Appearance and grooming:** hygiene, hair, skincare routines, dental habits, wardrobe, style and presentation.
2. **Fitness and movement:** strength, cardio, mobility, exercise consistency and recovery.
3. **Posture and body language:** ergonomics, movement breaks, posture awareness, comfort and confident presentation.
4. **Nutrition and hydration:** meal planning, cooking, hydration and sustainable food routines.
5. **Sleep and recovery:** sleep routines, wind-down habits, rest and energy reflection.
6. **Communication:** speaking, listening, writing, storytelling, presentation, voice clarity and language learning.
7. **Social confidence and relationships:** conversation practice, boundaries, assertiveness, conflict reflection and relationship maintenance.
8. **Emotional wellbeing:** journaling, stress-management habits, self-compassion, values and personal support plans.
9. **Knowledge and learning:** reading, study, critical thinking, problem-solving, recall, creativity and digital literacy.
10. **Career and earning capability:** career direction, employable skills, portfolio, CV/resume, interviews, networking, freelancing, entrepreneurship learning and professional development.
11. **Financial capability:** budgeting, savings habits, financial literacy, debt awareness, subscriptions and scam awareness.
12. **Lifestyle and environment:** time management, room/workspace organisation, decluttering, personal administration and digital distractions.
13. **Digital presence and reputation:** portfolio, professional profile, privacy, online communication, website and digital footprint.
14. **Values and life direction:** personal values, meaningful goals, community contribution, family, long-term vision and life balance.

### 5.2 Domain functionality

Each domain should support:

- Personal vision and desired outcome.
- Optional baseline, including `Not measured` and `Prefer not to say`.
- Why it matters to the user.
- Main goal and nested sub-goals.
- Actions, tasks and habits.
- Schedule, time blocks and reminders.
- Custom tags and notes.
- Learning resources and linked skills.
- Qualitative and/or quantitative evidence.
- Milestones, reflections and next adjustments.
- Pause, resume, edit, archive and delete.

Do not force measurement. No attractiveness scores, body rankings, medical diagnosis, dangerous procedures/products, skin bleaching, extreme dieting, unsafe supplements, coercive social tactics or guaranteed earning claims.

### 5.3 Transformation cycles

Offer optional 7-day, 30-day, 60-day, 90-day and custom cycles. These are planning intervals, not guaranteed scientific transformation timelines. Each cycle supports a small number of chosen priorities, realistic weekly actions, scheduled blocks, reflection and a choice to continue, change, pause or finish. Missed days must not trigger punishment.

## 6. Analytics and progression — extend, never replace

Preserve existing heatmaps and progression trackers. Audit their current formulas and meanings before extending them. New charts must use real recorded data and clearly identify time period, units and calculation method.

### Chart selection

| Chart | Suitable question |
|---|---|
| Pie/donut | What parts make up a small, meaningful whole? |
| Bar | How do categories compare? |
| Stacked bar | How does planned versus actual time compare by category? |
| Line | How has a measure changed over time? |
| Area | How has cumulative activity or time allocation changed? |
| Radar | Optional multidimensional overview of user-selected domains; no judgement score |
| Calendar heatmap | Preserve activity/consistency history |
| Progress ring | One goal, milestone or cycle |
| Timeline | Past milestones and upcoming commitments |
| Scatter | Optional comparison of two user-recorded measures; do not imply causation |

### Analytics to add

- Time distribution by category (e.g. learning, work, fitness, personal care, relationships, rest and custom categories).
- Planned versus actual time.
- Completed, partly completed, skipped and rescheduled items.
- Goal and skill progression.
- Weekly/monthly consistency.
- Learning time and milestones.
- Habit history.
- Transformation-domain progress.
- Focus duration and interruptions, only if recorded.
- Workload balance and unallocated time.
- Milestones over time.

### Chart quality and honesty

- Use pie/donut charts for a small number of categories that genuinely make up a whole. Prefer bars for many categories or precise comparisons.
- Provide title, period, unit, readable labels and values.
- Provide text/table alternatives and meaningful empty states.
- Offer useful date and category filters.
- Do not fabricate, infer or smooth missing data into apparent facts.
- Do not use a single score to claim the user's worth, attractiveness, discipline or overall life quality.
- Prefer factual statements such as `4 of 6 scheduled hours recorded as completed` over invented `discipline scores`.

## 7. Information architecture — proposed, subject to audit

```text
TODAY
  - Today's priorities
  - Next time block
  - Daily checklist
  - Quick actions
  - Daily progress

TIME
  - Day
  - Week
  - Agenda
  - Focus
  - Backlog
  - Review

GROWTH LAB
  - Learning Roadmap
  - Skills
  - Looks & Life Maxing
  - Habits and routines
  - Recall and learning
  - Library
  - Existing Growth Lab tools

REFLECT
  - Journal
  - Mood and reflection
  - Breathing
  - Existing reflection tools

INSIGHTS
  - Existing heatmaps
  - Existing progression trackers
  - Time analytics
  - Goal and skill analytics
  - Domain analytics
  - Weekly and monthly reviews

GLOBAL QUICK ADD
  - Task, goal, skill, habit, learning item, time block, note, milestone
```

This is a proposed map, not permission to remove or relocate existing functionality without review. Preserve backward-compatible routes and add contextual links where moving a feature would create disruption.

## 8. Research requirements and evidence discipline

Research the product from at least these 12 perspectives:

1. Behaviour change and habit formation.
2. Goal setting and implementation intentions.
3. Time management and self-regulation.
4. Physical activity and fitness.
5. Ergonomics and posture.
6. Sleep and recovery.
7. Nutrition and food routines.
8. Grooming and personal presentation.
9. Communication and social skills.
10. Career and employability.
11. Financial capability.
12. Digital wellbeing, privacy and environment.

Prefer systematic reviews, meta-analyses, public-health guidance, recognised standards, government frameworks and reputable educational sources. For every source, record title, author/organisation, URL, publication date, access date, finding, limitations and the product decision it informs. Separate source findings from team interpretation. Do not overstate causality or convert population guidance into universal individual prescriptions.

Research should guide safe, practical product decisions; it should not delay BQ-001 or authorise unrequested implementation.

## 9. Privacy, security, offline and data safeguards

- Maintain local-first/offline operation for core features.
- Personal plans, journal/reflection, time history and transformation records are local by default.
- Do not upload private notes, photographs, body-related details or financial records without clear, informed, explicit user action.
- Make online features optional and clearly indicate when information will be sent online and why.
- Preserve current backup, restore, import and export behaviour.
- Extend backups to include new records and relationships, with versioning and integrity checks.
- Define deletion/archive/detach semantics; do not accidentally cascade-delete unrelated data.
- Provide user-controlled export and deletion.
- Sensitive domains must be optional and hideable.
- Maintain accessible contrast, touch targets, reduced motion, focus order and chart alternatives.
- Inspect current credential/configuration files before any GitHub publishing. Never commit private signing keys or secrets.

### Migration safeguards

Do not replace the existing storage model until its current schema, persistence layers, backup formats and compatibility paths are understood. Use versioned, tested migrations with backup/recovery. Preserve user data and backward compatibility. Never run destructive migration or restore tests against a user's only copy of real data.

## 10. GitHub as durable project memory and multi-session workflow

GitHub should contain the canonical specification, status, decisions, tasks, tests and handoffs so work can continue across sessions, accounts or environments.

Suggested structure (adapt to the actual repository after audit; do not create it during BQ-001 unless specifically authorised):

```text
/
├── README.md
├── PROJECT_STATUS.md
├── ROADMAP.md
├── FEATURE_REGISTER.md
├── ARCHITECTURE.md
├── DESIGN_SYSTEM.md
├── TESTING.md
├── CHANGELOG.md
├── CONTRIBUTING.md
├── RELEASE_CHECKLIST.md
├── HANDOFF.md
├── DECISIONS/
├── TASKS/
└── docs/
    ├── product/
    ├── ux/
    ├── engineering/
    ├── testing/
    ├── research/
    └── handoffs/
```

### Session handoff template

```text
SESSION:
DATE:
BRANCH:
LAST VERIFIED COMMIT:
WORKTREE STATUS:

CURRENT MILESTONE:
CURRENT TASK ID:
TASK STATUS:

COMPLETED:
FILES CHANGED:
TEST COMMANDS:
TEST RESULTS:
FEATURES REGRESSION-CHECKED:

KNOWN BUGS:
BLOCKERS:
DOCUMENTATION UPDATED:

NEXT SINGLE TASK:
ACCEPTANCE CRITERIA:
FILES OR FEATURES THAT MUST NOT BE OVERWRITTEN:
```

A new session must read `README.md`, `PROJECT_STATUS.md`, `HANDOFF.md`, `ROADMAP.md`, this canonical specification and the active task record. It must verify branch, commit and working-tree state before editing. If GitHub is unavailable, record the blocker; never claim a remote update that did not occur.

## 11. One-task-at-a-time execution protocol

For each authorised task:

1. Read the task record and relevant docs.
2. Inspect relevant source and dependencies.
3. State exact scope, exclusions, acceptance criteria and risk.
4. Make the smallest safe change for that task only.
5. Run relevant tests/builds and inspect output.
6. Review the diff and check adjacent existing features.
7. Update task status and documentation with exact evidence.
8. Commit the verified change if repository/credentials are available and owner policy permits.
9. Produce a handoff identifying the next single task.
10. Stop. Do not begin the next task without authorisation.

If a task is too large, split it into smaller tasks and request/record approval. Do not bundle unrelated changes. Never mark implementation complete when verification is pending.

## 12. Proposed roadmap — not permission to execute yet

| Order | Task ID | Scope |
|---:|---|---|
| 1 | BQ-001 | Audit existing project, features, architecture, data, risks and verified baseline |
| 2 | BQ-002 | Feature register and regression-test baseline |
| 3 | BQ-003 | GitHub documentation and session handoff structure |
| 4 | BQ-004 | Research and final connected product architecture |
| 5 | BQ-005 | Shared goals/skills/tasks/time-block relationship design |
| 6 | BQ-006 | Safe data migration design and test strategy |
| 7 | BQ-007 | Shared task and goal data model |
| 8 | BQ-008 | Universal Quick Add and record linking |
| 9 | BQ-009 | Time Blocking day view |
| 10 | BQ-010 | Week, agenda and backlog views |
| 11 | BQ-011 | Time boxing and focus sessions |
| 12 | BQ-012 | Connect skills, habits, learning and roadmap items |
| 13 | BQ-013 | Connect Today, Growth Lab and Reflect |
| 14 | BQ-014 | Looks & Life Maxing page structure |
| 15 | BQ-015 | Fourteen domains and domain details |
| 16 | BQ-016 | Transformation goals, actions and cycles |
| 17 | BQ-017 | Connect time blocks to transformation actions |
| 18 | BQ-018 | Extend analytics while preserving heatmaps |
| 19 | BQ-019 | Add appropriate pie/donut, bar, line and other charts |
| 20 | BQ-020 | Connect weekly and monthly reviews |
| 21 | BQ-021 | Verify backup, restore, export, privacy and offline operation |
| 22 | BQ-022 | Full regression, accessibility and performance checks |
| 23 | BQ-023 | Final polish, release documentation and handoff |

The audit may recommend splitting or reordering future tasks based on verified dependencies. Do not execute them as part of BQ-001.

## 13. Overall acceptance criteria

The combined project is complete only when:

- Every existing feature has been audited and accounted for.
- Existing functionality and user data are preserved.
- Time Blocking works as a core feature.
- Users can create tasks, skills, habits and learning items from the planner.
- Existing tasks can be scheduled without duplication.
- Linked records update consistently across relevant screens.
- Looks & Life Maxing is a functional Growth Lab destination with 14 optional/customisable domains.
- Users can create goals, sub-goals, tasks, notes, tags, schedules and reviews.
- Existing heatmaps and progression trackers remain functional.
- New charts display accurate recorded data and are chosen appropriately.
- Planned versus actual time and progress reviews work.
- Users can pause, edit, reschedule and archive safely.
- New data persists and survives app restarts.
- Backup/restore includes new records and relationships.
- Offline operation and privacy protections remain intact.
- Existing data survives migration.
- Relevant automated/manual tests pass.
- Documentation and handoff accurately state what was verified.

## 14. Current authorised task: BQ-001

**Task:** Existing Project Audit and Verified Baseline  
**Status:** `IN PROGRESS` until its audit report and handoff are complete.  
**Scope:** inspect the supplied project without changing application source, dependencies, build configuration, data schema, UI or behaviour.

### BQ-001 objectives

- Identify the actual project structure and active application entry point(s).
- Inventory existing screens, features, navigation, components and services.
- Map current state/data types, persistence layers, backup/restore and schema/version handling.
- Identify existing analytics, heatmaps, progression trackers and their data sources.
- Identify native Android/Capacitor/WebView boundaries and build paths.
- Identify tests, scripts, dependency/build environment and whether verification can be run safely.
- Identify archive integrity problems, missing source, duplicate project trees, stale generated bundles and security-sensitive files.
- Record contradictions between README, handoff notes and actual source.
- Produce a factual baseline and blockers; distinguish verified facts from claims in documentation.

### BQ-001 exclusions

Do **not** redesign screens, add Time Blocking, add Looks & Life Maxing, add charts, refactor architecture, update dependencies, migrate data, repair archive files, create new app features, alter user data or begin BQ-002. Documentation of the audit is allowed; application implementation is not.

### BQ-001 acceptance criteria

- A source-backed file/feature inventory exists.
- Main runtime entry point and platform packaging path are identified.
- Current data schema and persistence layers are described with version identifiers.
- Existing Growth Lab, roadmap, skills, analytics/heatmap, backup/restore and privacy paths are identified.
- Tests/build commands are listed with actual outcomes, or clearly marked not run and why.
- Archive/repository integrity and security risks are documented.
- Conflicts between source and older docs are documented.
- No application source or user data was modified.
- A handoff names exactly one next task, but does not begin it.

---

## Appendix A — Research topics to verify and source-register

Use current primary/review sources and record full URLs in the project research register. Suggested source families include WHO physical-activity guidance, CDC sleep guidance, NIOSH ergonomics, OECD financial competence frameworks, government employability/transferable-skills frameworks, systematic reviews of habit formation and digital behaviour-change interventions, implementation-intention meta-analyses, time-management meta-analyses, and recognised chart-design/accessibility guidance. Confirm current versions and exact findings before using them in product copy.

## Appendix B — Important implementation philosophy

BloomQuest should not become dozens of independent productivity tools. It should be built around a small set of shared concepts—goals, skills, tasks, habits, time blocks and progress events. Every new feature should use those concepts. The interface may have multiple destinations, but the underlying records and progress must remain connected. The aim is a supportive system that helps the user live intentionally, not a system that turns every part of life into a score.
