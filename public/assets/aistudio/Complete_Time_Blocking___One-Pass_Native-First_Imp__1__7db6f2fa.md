# Complete Time Blocking — One-Pass Native-First Implementation Prompt

## User instruction

Complete everything related to the Time Blocking redesign in this one implementation request. Do not stop after a visual slice and do not require a second Time Blocking batch.

The work may use internal checkpoints and an internal implementation order, but the AI must continue through the complete Time Blocking scope in this request wherever the actual workspace, data model, tests, and available tools permit.

If something cannot be completed safely, do not silently omit it. Mark it BLOCKED, NEEDS_DECISION, DEFERRED, or UNKNOWN, explain why, and leave the workspace compilable and recoverable.

## Attachments and visual authority

Read these completely before changing anything:

- `BATCH_TIME_BLOCKING_REDESIGN_NATIVE_FIRST.md`;
- `time-blocking-phase8-visual-v2.html`;
- the Energy Wave / Horizon Timeline and Radial Dial design supplied by the user;
- the latest Time Blocking handoff and continuity files.

The old giant empty calendar canvas is rejected. Do not reproduce its excessive blank space, overlapping blocks, tiny labels, unexplained NOW line, or desktop-calendar behavior squeezed into a phone.

The approved visual direction is a cohesive dual-mode experience:

- **Energy Wave / Horizon Timeline:** primary phone view;
- **Radial Dial / Focus Arc:** optional overview and focus mode;
- **actual block cards:** authoritative readable representation in both modes;
- **Now / Plan / Review:** clear product modes, not four unrelated systems.

## First recover the real workspace

Before implementation:

1. inspect the actual workspace path and repository identity;
2. read all continuity files, latest session logs, and the current parity map;
3. inspect current changed files and any partial edits from quota-terminated runs;
4. verify the latest confirmed Time Blocking baseline;
5. inspect current native and web Time Blocking source;
6. inspect Room entities, DAOs, schema exports, migrations, repository, ViewModel, DataStore, backup/import, timer, notifications, alarms, Direct Boot, watchdogs, diagnostics, and tests;
7. determine which requested capabilities already exist, are partial, or are absent;
8. do not reset, delete, or blindly revert valid work;
9. do not claim completion based only on file existence.

## Complete scope

Implement the complete Time Blocking feature in the native Android application first, then bring the preview to genuine parity.

### 1. Now mode

The default Time Blocking entry must show:

- current date and time context;
- current active block, if any;
- one clear primary action;
- next block;
- later blocks;
- visible recovery or buffer space;
- current state: planned, ready, active, paused, completed, partial, missed, interrupted, recovered, cancelled, or flexible;
- Start, Resume, Pause, Finish, Finish Early, Recover, Move, and Log Past actions where valid;
- concise empty-day, completed-day, and open-day states.

The user must understand what to do next without studying a calendar.

### 2. Plan mode

Support:

- one-off future blocks;
- exact start and end or duration;
- flexible time windows;
- scheduled, unscheduled, recovery, or spontaneous origin where supported;
- activity or task association;
- minimum, standard, and stretch versions;
- buffer duration;
- protected recovery space;
- add, edit, move, resize, split, combine, duplicate, copy-day, and delete/cancel controls where safe;
- accessible non-drag editing;
- optional drag interaction only as an enhancement;
- conflict and overlap explanation before saving;
- intentional unscheduled space;
- no forced minute-by-minute planning;
- future-day navigation.

Do not silently turn a flexible block into an exact appointment.

### 3. Energy Wave / Horizon Timeline

Use this as the primary visual view.

It must show compact real block cards with:

- time;
- duration;
- title/activity;
- state;
- buffer;
- next action;
- actual-versus-planned information when available.

Use collapsible day chapters or sections, but do not force fixed lifestyle assumptions. Labels such as Morning, Afternoon, and Evening must be configurable or replaceable.

A subtle time-of-day ambient gradient may be used for atmosphere. It must not claim to measure energy, productivity, circadian health, mood, illness, or biological performance. Users must be able to understand all state and time information without the gradient.

The current-time indicator may use a coral pulse dot and countdown. It must also have text/accessibility semantics, work without animation under reduced motion, and never obscure a block.

### 4. Radial Dial / Focus Arc

Add an optional Timeline/Dial switch.

Dial mode may show:

- 24-hour overview;
- hour and 15-minute tick marks;
- scheduled blocks as rounded perimeter arcs;
- open time as visible space;
- current-time hand;
- active block;
- live countdown;
- one primary Start Focus or Resume action.

Dial mode must not be the only way to understand or edit time. Provide:

- accessible block list fallback;
- text labels for every arc;
- exact start/end and duration labels;
- large-text support;
- TalkBack descriptions;
- non-color states;
- list/card editing controls;
- no required drag interaction;
- correct handling of midnight-crossing blocks if supported.

Both views must read the same authoritative block records. Do not create separate Wave and Dial state.

### 5. Work/rest timer

Implement the timer inside the Time Blocking/practice session model, not as a second alarm system.

Support:

- start;
- pause;
- resume;
- finish early;
- finish at planned end;
- explicit extension;
- short rest;
- long rest;
- custom rest;
- switch to a smaller/recovery version;
- interruption logging;
- actual work duration;
- paused duration;
- rest duration;
- total elapsed duration;
- planned-versus-actual comparison;
- process-death recovery;
- app restart recovery;
- offline operation;
- clear state after cancellation.

Do not count paused time as work. Do not silently extend a block. Do not make ordinary timer notifications behave like deep alarms.

### 6. Past-time logging

Support logging work that occurred without a running timer.

The user must be able to enter:

- past date;
- exact or approximate time;
- approximate time such as “about 40 minutes yesterday afternoon”;
- activity or task;
- planned, unscheduled, or existing-task origin where supported;
- what was done;
- partial completion;
- interruptions;
- friction;
- outcome;
- energy before/after only if optional;
- next adjustment.

Do not invent exact timestamps when the user only remembers an approximation. Preserve the original plan separately from the actual historical log. Allow later correction according to existing data conventions without deleting history silently.

### 7. Review mode

Show:

- planned time;
- actual time;
- approximate versus exact records;
- completed, partial, missed, paused, and interrupted states;
- friction patterns;
- outcomes;
- next adjustment;
- recovery decisions;
- useful links to Today, Growth, Transformation, Learning, Challenge, or Exploration only if those features already exist and ownership is clear.

Do not create a single productivity or life-progress score. Do not punish missed blocks with shame, streak loss, or red failure language.

### 8. Recovery behavior

When a block is missed or interrupted, offer:

- do a smaller version now;
- move it to another time;
- log what happened and leave it incomplete;
- pause or retire the plan where appropriate.

Recovery must be a new decision or linked adaptation, not a silent rewrite of the original plan.

### 9. Accessibility and visual quality

Implement and test:

- phone-first layout;
- large text;
- TalkBack content descriptions and focus order;
- high contrast;
- dark theme;
- reduced motion;
- status shown with text plus icon/shape, not color alone;
- readable block cards;
- large touch targets;
- non-drag editing;
- dial list fallback;
- empty, loading, error, saved, active, paused, missed, and recovery states;
- no essential information hidden in decoration or animation.

## Data and migration gate

Inspect the current data model before changing persistence.

If the current model can safely represent the complete feature, reuse it and add tests.

If Room entities, schema, migrations, backup/import, or authoritative ownership must change:

1. stop the affected implementation before modifying the schema;
2. document the current model;
3. document the proposed model and field ownership;
4. document migration SQL/data transformation;
5. document backup/export/import compatibility;
6. document rollback and malformed/duplicate/orphan handling;
7. document tests for empty, normal, large, and legacy datasets;
8. mark the affected portion NEEDS_DECISION or BLOCKED;
9. do not create a preview-only shadow model.

## Protected boundaries

Do not modify or bypass:

- deep alarms;
- Direct Boot;
- alarm receivers;
- ringing service;
- full-screen alarm activity;
- notification channels;
- ordinary/deep alarm separation;
- watchdogs;
- diagnostics;
- security/PIN behavior;
- application ID;
- namespace;
- signing identity;
- Android manifest;
- backup/import boundaries;
- existing migration behavior;
- existing alarm data.

Time Blocking must not become a second alarm system. Use existing host-owned ordinary timer/notification boundaries, preserve cancellation/rescheduling semantics, and keep ordinary timer behavior distinguishable from deep alarms.

## Native/preview parity

Native Android is authoritative for implementation completion.

Update the preview only after native behavior exists. Ensure parity for:

- Now / Plan / Review;
- compact block cards;
- Wave mode;
- Dial mode;
- planned/actual distinction;
- buffers;
- flexible windows;
- exact/approximate past logs;
- timer semantics;
- pause/resume/recovery;
- empty, error, saved, and accessibility states.

Do not use fake preview data to imply unsupported native behavior.

## Internal implementation order

This is one complete request, not separate user-approved batches. Use this internal order to avoid losing work:

1. recover and inspect;
2. stabilize/verify the existing Slice 1 baseline;
3. finish native data ownership and migration decision;
4. implement Now / Plan / Review and compact cards;
5. implement Wave view, buffers, chapters, and current-time indicator;
6. implement Dial view and accessible fallback;
7. implement future planning and flexible windows;
8. implement work/rest timer and process-death recovery;
9. implement past-time logging;
10. implement review, friction, outcome, and recovery flows;
11. update preview parity;
12. run complete regression and APK verification;
13. update continuity files and session log.

Do not stop merely because an internal substep passes. Continue through the full scope in this request wherever safe and technically possible.

If time, quota, hardware, or an unresolved migration prevents completion, finish the current safe portion, preserve a compilable workspace, document exact remaining work, and report it honestly. Do not claim the whole feature is complete.

## Required tests and verification

Run focused Time Blocking domain and UI tests plus all existing native tests.

Run native lint, debug APK assembly, APK identity/certificate/SHA-256 verification, web tests, TypeScript checks, production web build, alarm-lock checks, protected-boundary checks, persistence checks, backup/import checks, migration checks, and accessibility checks available in the workspace.

Test:

- planned-versus-actual separation;
- exact and approximate logging;
- flexible windows;
- buffers and conflicts;
- timer duration accounting;
- pause/resume/recovery;
- interruption and missed-block recovery;
- process death and offline reload;
- duplicate prevention;
- cross-midnight and timezone/DST behavior as applicable;
- large datasets and legacy backup/import;
- Wave/Dial same-data parity;
- no alarm creation, cancellation, retiming, duplication, or channel misuse.

Update:

- `docs/CURRENT_NATIVE_PARITY_MAP.md`;
- `AI_CURRENT_STATE.md`;
- `AI_CHANGE_LEDGER.md`;
- `AI_TEST_EVIDENCE.md`;
- `AI_BLOCKERS_AND_UNKNOWNs.md`;
- `AI_DECISION_LOG.md`;
- a detailed `AI_SESSION_LOGS/` entry.

## Final report

At the end of this one request, report separately:

- complete native features;
- complete preview features;
- partial features;
- failed features;
- blocked/NEEDS_DECISION features;
- deferred features;
- files changed;
- files intentionally unchanged;
- persistence and migration status;
- backup/import status;
- alarm-boundary status;
- accessibility status;
- native tests;
- web tests;
- lint/build results;
- debug APK path, identity, certificate, and SHA-256;
- release APK status;
- emulator/device status;
- exact unfinished work;
- exact next step.

Do not ask for a second Time Blocking request. Do not silently start Transformation, Challenge Hub, Learning Hub, Exploration, advanced multi-reminders, or plugin-platform work unless those are already required dependencies of the completed Time Blocking feature. Keep those as separate later scopes.
