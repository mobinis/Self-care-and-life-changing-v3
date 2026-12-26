
# Cairn — Screen Inventory and Interaction Contracts

**Purpose:** Convert the product blueprint into a concrete native screen inventory. This is not permission to create hundreds of disconnected routes. Related views should remain within the five root destinations and share reusable Compose components.

Each screen must use the global design system, canonical data owners, privacy rules, accessibility states and feature acceptance standard.

---

## 1. Global and shared screens/components

| Screen/component | Purpose and content | Primary interactions | Canonical records |
|---|---|---|---|
| Five-area navigation shell | Persistent Today/Plan/Learn/Vault/You navigation | Switch destinations; preserve useful scroll/selection state; correct Back behavior | None; navigation state only |
| Global Capture sheet | Capture anything immediately from any destination | Text capture, optional type, attachment, auto-save, save to Inbox, later triage | VaultItem/Capture record; specific type after conversion |
| Capture Inbox | Hold unsorted captures | Classify, link, schedule, convert, archive, delete/undo | VaultItem and typed linked records |
| Universal Search | Search across authorized records | Query, filters, recent searches, open canonical record, inspect relationships | Search projection only; canonical records own data |
| Related-record panel | Show linked context without duplicating content | Open linked record, add/remove allowed link, filter relation types | Relationship graph |
| Quick Lock | Protect private areas | Lock now, unlock via configured security | Security state |
| Reminder/Alarm sheet | View and manage scheduled reminders | Dismiss, snooze, edit, inspect permission/health state | Reminder/Alarm records |
| Confirm/Undo sheet | Safe destructive or consequential action | Confirm, cancel, undo where supported | Depends on action |
| Attachment viewer | Show user-selected documents/images/audio/video | Open, annotate, link, export/delete under policy | File/attachment metadata and source owner |

## 2. Today screens

### T-01 — Today Overview / Now

**Question:** What matters now, and what is the next manageable action?

Components in priority order:
1. Date/day and user-selected day mode.
2. Next action card with clear verb, estimated duration (if known), reason and Start/Open action.
3. Short editable daily priorities (user chooses count).
4. Compact schedule preview.
5. Continue learning card with exact path/lesson position.
6. Practice/recall queue summary with a manageable default (roughly 3–5 due items, configurable).
7. Selected routine/essential actions with Minimum/Standard/Stretch variants.
8. Optional wellbeing check-in.
9. Activity/evidence summary: what was actually completed today.
10. Pinned playbooks and Global Capture.

Behavior:
- Items are projections of Plan, Learn, Vault and You records.
- Completing an item updates its owner record and writes appropriate history once.
- Empty state explains how to capture or set a first priority; do not preload fictional tasks.
- Low-energy mode changes workload presentation but never silently deletes obligations.

### T-02 — Next Action / Task Start

Shows one task or activity with concrete starting point, first small step, duration estimate, required materials, reason and completion condition. “Start” opens the relevant lesson/project/task. Allow edit, defer, blocked, partial and complete states. Timer is optional.

### T-03 — Agenda / Schedule Preview

A compact timeline of imminent commitments and time blocks. Open Plan Day for full edit. Show free time and conflicts honestly. Do not make Today a second calendar implementation.

### T-04 — Routine / Essentials detail

Shows routine trigger, action list, Minimum/Standard/Stretch versions, schedule, notes and history. Support partial completion, intentional skip, pause and revision. No punitive streak-loss presentation.

### T-05 — Focus Session

One focused task/lesson with task context, optional countdown/timer, pause/resume/stop and notes. Preserve session after interruption. Timer never blocks task completion. Provide accessible controls and reduced-motion mode.

### T-06 — Low-Energy mode

Shows the user's chosen minimum set of essential tasks and realistic continuity actions. Clearly shows what is reduced and what commitments remain. No shame language or destructive rescheduling.

### T-07 — Recovery / Return After Interruption

Shows previous active context, last saved state, limited unfinished items and one simple next action. Options: resume, choose another item, simplify, reschedule, pause or dismiss. Never dump the entire historical backlog.

### T-08 — Calm Reset

Optional short reset tools/playbooks such as breath pacing, grounding or urge surfing. Explain the purpose and limits. No clinical claims or crisis-care substitute. Allow pinning to Today and personalizing tools.

### T-09 — Today Activity / Pulse

Chronological factual record of actions, learning, practice, completion and evidence. Filters by day/type. Do not invent durations. Open the source record.

## 3. Plan screens

### P-01 — Plan / Day

Vertical timeline with fixed appointments, time blocks, tasks and free time. Add/edit/reschedule blocks; link task/project; start/stop focus session; distinguish estimated and actual duration. Support overnight blocks, time zones and daylight-saving behavior.

### P-02 — Plan / Week

Weekly overview of commitments, blocks, capacity, priorities and flexible work. Support move/reschedule with an accessible edit alternative. Show conflicts and under/over-planned capacity. Avoid dense miniature text.

### P-03 — Plan / Horizon

Long-range view of outcomes, goals, milestones, recurring life commitments, due dates and selected priorities. Filter by domain/time horizon. Each goal displays its desired outcome, baseline/current evidence, linked projects and next action.

### P-04 — Plan / Projects

List/board/timeline options. Show project purpose, objective, status, milestone progress, next task, blockers and connected learning/resources. The user can archive/pause/complete a project with a retrospective rather than deleting its history.

### P-05 — Goal Detail and Editor

Fields: goal/outcome statement, why it matters, life domain, baseline, measurable or narrative success criteria, time horizon, priority, status, review cadence, milestones and links. No mandatory numeric metric if unsuitable. Consequential changes retain history.

### P-06 — Project Detail

Objective, stages, milestones, dependencies, tasks, resources, required capabilities, notes, decisions, actual work, blockers, output artifacts and retrospective. Use one canonical project record.

### P-07 — Task Detail / Editor

Concrete action, starting point, small first step, estimated time, due date, context, materials, linked project/goal/capability, recurrence, status, checklist and completion condition. States: open, partial, deferred, blocked/waiting, completed, no longer relevant. Support undo.

### P-08 — Milestone Detail

What it represents, success criteria, due date, dependent work and evidence expected. Completion should require appropriate confirmation/evidence, not merely scrolling into view.

### P-09 — Routines and Systems

Create/edit routines, triggers, schedule, variants, steps, review date and history. Support experiments and deliberate revision. Avoid creating duplicate Habit and System objects for the same behavior.

### P-10 — Reviews

Daily/weekly/monthly/quarterly/annual reflection with short optional prompts. Pull facts from activity/evidence; never fabricate outcomes. Capture decisions and next actions as explicit records.

### P-11 — Calendar and Reminder Settings

Calendar navigation, time zone, recurring event rules, reminder permissions, quiet hours, notification frequency, exact-alarm state and platform health. Explain unavailable permissions rather than presenting a fake active reminder.

## 4. Learn screens

### L-01 — Learn Home

Continue learning; active/favorite paths; recently visited subjects; foundations to revisit; due recall; recommended next step with reason; subject search and catalog. Recommendations are optional and explain why they appear.

### L-02 — Subject Catalog / Search

Search built-in curricula, personal paths and imported `.clx` content. Filter by domain, difficulty, learning objective and source quality. Distinguish curated, imported, custom and AI-assisted material.

### L-03 — Subject / Branch Overview

Subject purpose, learning outcomes, branches, level/difficulty, prerequisites, source references, available paths and user baseline. Let user choose guided, exploratory or custom route.

### L-04 — Learning Path Map

Visual graph/map with list/outline alternative. Show prerequisite links, alternatives, completed, current, optional and gap/unknown states. Selecting a node opens detail. Do not block exploration; show what remains unproven.

### L-05 — Path Outline

Readable ordered/branched module and lesson list. Show objectives and actual evidence state. Needed for accessibility and when graph maps become too dense.

### L-06 — Concept Detail

Definition, plain-language explanation, first principles/mechanism, examples, counterexamples, misconceptions, sources, linked concepts, prerequisites, notes and current understanding state. Allow user correction and personal explanation.

### L-07 — Lesson Player

Sequence of instructional blocks with visible learning objective, concise progress, explanation, diagram, example, check, practice and resume state. Provide actions: simpler, start at zero, analogy, diagram, why, example, test, prerequisite. Do not overfill with all possible modes at once.

### L-08 — Exercise / Independent Practice

Prompt, instructions, input/interaction, optional hint, submit, feedback and rubric. Store attempt separately from lesson completion. Preserve submitted response/artifact and rubric version.

### L-09 — Guided Practice

Step-by-step demonstration with progressive hints and worked solution. Make it clear when the user is still being guided vs independently assessed.

### L-10 — Scenario / Role-play

Context, roles, turn-by-turn interaction, choices/free response, feedback and reflection. Include defensive social-intelligence scenarios and ethical guardrails.

### L-11 — Recall Queue

Prioritized manageable due items with review, reveal, self-rating and reschedule/pause. Use one scheduler. Avoid a giant shame-inducing backlog.

### L-12 — Recall Detail / Flashcard

Question, answer/criteria, source concept, self-recall interaction and review result. Store review history; do not expose answer prematurely.

### L-13 — Assessment / Teach-back

Assessment instructions, concept/capability criteria, user explanation or performance, rubric, feedback, uncertainty and next-step recommendation. Distinguish formative check from demonstrated competence.

### L-14 — Resource / Video Library

Resource card/list with source, author, date, reliability/license metadata, type, offline state and linked concepts. No fake or mislabelled sample videos.

### L-15 — Resource Detail / Player

Open external link or SAF-selected local media; bookmark progress; timestamp notes; connect concepts, lessons and practice; show source/offline errors honestly.

### L-16 — Curriculum Import / Package Preview

Choose `.clx`, validate manifest/schema/archive, show package provenance, added/updated/removed items and user data effects. Re-import must preserve user notes/progress and require confirmation for destructive content changes.

### L-17 — Learning History

Past lessons, attempts, recall and applications. Filter by subject/path/date. Open artifacts and related capabilities.

## 5. Vault screens

### V-01 — Vault Home

Inbox, recent notes, saved resources and playbooks; optional workspace shortcuts (Life Ledger, Money, Venture, People, Journal). Keep layout configurable and avoid deep folder nesting.

### V-02 — Inbox / Triage

Capture list, filters and selected record. Actions: classify, connect, convert, schedule, archive and delete/undo. Keep original capture content and history.

### V-03 — Notes Library

Search/filter notes and collections; quick new note; sort by recent/domain/type. Note detail has content, references, tags and linked records.

### V-04 — Concept Library / Map

List and optional graph for concepts. Filter by domain, subject, relation and mastery. Graph shows focused neighborhood first; list and text alternatives are required.

### V-05 — Resource Library

Unified books, videos, articles, websites, courses, PDFs, podcasts, papers, tutorials and references. Support source metadata, offline status, tags and linked notes/practice.

### V-06 — Resource Detail

Metadata/source, notes, bookmarks, timestamp notes, related concepts, learning objective and use history. Distinguish local file from external link.

### V-07 — Playbooks

List/collections/search, quick-use and detail. Each guide has trigger, rationale, preparation, steps, common mistakes, quick version, related learning and reflection. Pin to Today.

### V-08 — Playbook Detail / Use Mode

Show one step at a time in quick-use mode; mark which steps were completed; record use and optional reflection. No forced journaling.

### V-09 — Life Ledger

Configurable life records across home, documents/admin, assets/equipment, body/vitals, food/nutrition, knowledge/ideas, people/family, work craft, skills mastery, media/culture and mind/stillness. These preserve the repository's useful 12 Life Atlas realms but are organized as one Vault system.

### V-10 — Journal List / Archive

Chronology and filters only when unlocked/authorized. No private snippets in locked previews. Separate Journal from general Notes.

### V-11 — Journal Editor

Private writing, optional prompts/mood, attachments, autosave and visible encryption/lock state. AI access must be explicitly authorized per use; default deny.

### V-12 — Money Overview (optional module)

Personal/Business scope selector, currency, cash-flow/commitments summary, account and budget overview, masking/lock behavior, navigation to transactions and savings/debt/net worth. Never imply that a missing account means zero net worth.

### V-13 — Finance Transactions and Detail

Record/edit transaction in explicit currency minor units, direction, category, account, date and source. Transfers linked and excluded from double-counted income/expense. Distinguish actual and expected/committed.

### V-14 — Budget / Savings / Debt / Net Worth

Budget vs actual by period/category/currency; savings goals; emergency runway; debt/obligations; assets/liabilities. Show source dates and conversion assumptions. Educational disclaimer where investment content appears.

### V-15 — Venture Overview (optional module)

Venture selector/list, opportunity pipeline, evidence, leads, offers, client delivery, milestones, content pipeline, finance summaries and portfolio. Clear next action and status.

### V-16 — Opportunity / Lead / Offer / Delivery Detail

Evidence, source, confidence, person link (explicit), next action, offer scope/currency/terms, delivery items, dates, milestones and artifacts. Keep personal People and client CRM contexts separated.

### V-17 — Content Pipeline

Stages: IDEA → SCRIPT → EDIT → REVIEW → SCHEDULED → PUBLISHED → RETRO. Link assets, brief, editing task/time blocks, distribution plan, portfolio result and optional metrics. Do not promise virality.

### V-18 — People Workspace (optional)

Private contacts, relationship type, notes and interaction history. Follow-up task creation is explicit. No automatic sharing to Venture.

### V-19 — Recording Library (optional)

User-initiated recordings, playback, links to English practice or evidence, delete/export controls, permissions and backup status. No recording by default.

## 6. You screens

### Y-01 — You Home / Development Observatory

Profile and life-map entry, current focus areas, developing capabilities, recent evidence, progress dimensions, reviews and settings. Calm overview; never a score of the user's worth.

### Y-02 — Personal Profile / Identity

User-editable values, strengths, interests, motivations, preferences, learning profile, constraints, boundaries and history. Label provenance and AI suggestions.

### Y-03 — Life Map / Wheel

Editable domains, assessment confidence, not-assessed vs low, history, focus and optional priorities.

### Y-04 — Capability Registry

Search/filter skills and capabilities by domain, stage, evidence recency and user focus.

### Y-05 — Skill Tree / Competence Map

Prerequisites and alternative paths, current evidence stage, linked practice/learning, recent demonstration and next step. List fallback and accessible text descriptions.

### Y-06 — Capability Detail

Definition, criteria, stages, required prerequisites, lessons/practice, attempts, evidence, assessments, last demonstrated/maintenance date and next action.

### Y-07 — Evidence Portfolio

Artifacts grouped by skill/project/domain/date; privacy controls and export. Distinguish private artifacts from publishable portfolio items.

### Y-08 — Progress Dashboard

Six distinct dimensions, date filters, historical comparison, labels/definitions, uncertainty and links to source activity/evidence.

### Y-09 — Activity Timeline / Achievement Archive

Factual history of meaningful activity and tangible completed work. Filter and inspect records; no fabricated durations.

### Y-10 — Insights

Learning patterns, task completion, skill development, goal outcomes and optional energy/focus patterns. Explain limits, missing data and uncertainty; never diagnose.

### Y-11 — Review Center

Daily/weekly/monthly/quarterly/annual review entry points and saved decisions. Reviews are skippable and evidence-linked.

### Y-12 — Settings / Modules

Toggle optional domains/workspaces visible or hidden without deleting records. Manage favorites, layout and defaults.

### Y-13 — Appearance / Accessibility

Theme, accent, density, font size, line spacing, contrast, color-blind-safe status, reduced motion, sound/haptics, focus mode and notification preferences.

### Y-14 — Privacy / Security / Lock

PIN/biometric, lock timeout, Journal privacy, People/Finance/Recording boundaries, search inclusion, AI permissions, app privacy and security status.

### Y-15 — Backup / Restore / Export

Create and inspect backups, inclusion/exclusion explanation, checksum/status, restore validation and recovery path. Must distinguish device-bound keys from portable backups.

### Y-16 — AI Gateway Settings (optional)

Provider/model, encrypted credential reference, allowed tasks/data scopes, consent history, revoke access, offline fallback and delete configuration. Do not include developer tooling.

## 7. Important state contracts for all screens

Where relevant, every screen needs these explicit states:

- **Empty:** explains what belongs here and how to create the first item; no fake user data.
- **Loading:** responsive progress indication that does not block unrelated app use.
- **Populated:** handles both short and long data/text without layout breakage.
- **Error:** explains what failed, whether data is safe, and the next recovery action.
- **Offline:** clearly identifies features that remain available and external links that need connectivity.
- **Locked:** does not reveal protected content through text, image, metadata or snippets.
- **Permission denied/revoked:** explains missing OS permission and offers settings route where appropriate; never pretends capability is active.
- **Partial:** distinguishes incomplete/deferred/blocked from completed.
- **Interrupted:** resumes exact state and draft.
- **Destructive:** confirmation plus undo/recovery when possible.

## 8. Navigation and interaction conventions

- Every screen has one clear primary action or clearly communicates that it is read-only.
- Secondary actions remain visually subordinate.
- A record opened from another area retains a “back to context” path without changing its canonical owner.
- The Back action returns to the prior meaningful destination, not always the root tab.
- Deep links open validated canonical records and handle missing/deleted records safely.
- Sheets and dialogs are not used to hide entire workflows that need a full screen.
- No inert buttons or decorative cards presented as actionable.
- Drag actions have tap/menu alternatives.
- Destructive operations explain scope and linked-record consequences.
- Saved state is acknowledged; errors cannot silently dismiss unsaved work.

---

## 9. Minimum visual design set before detailed implementation

Create native Compose previews and reference screenshots for:

1. Five-area navigation shell in light/dark theme.
2. Today balanced, low-energy, empty and recovery states.
3. Plan Day timeline, Week calendar, Horizon roadmap and Project board.
4. Learn path map + outline, lesson player, exercise and recall.
5. Vault Inbox, Notes, Resource cards, Playbook and Journal locked/unlocked.
6. You Life Wheel, Skill Tree, Progress dashboard and Evidence archive.
7. Global Capture and Global Search.
8. Money and Venture optional workspaces.
9. Accessibility at 2.0× text and TalkBack focus order.

Each preview must use realistic but explicitly illustrative fixtures. Fixtures must not be shipped or recorded as user progress. Visual QA compares the implemented screen with its design contract and tests real UI behavior, not just screenshot similarity.
