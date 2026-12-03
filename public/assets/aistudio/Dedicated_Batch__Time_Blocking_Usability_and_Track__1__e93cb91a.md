# Dedicated Batch: Time Blocking Usability and Tracking Redesign

**Priority:** Critical usability correction

**Status:** Ready to send to the actual BloomQuest/Cairn Android workspace. Do not implement in the standalone `/home/ubuntu/lifeguide` guide.

## Why this is a separate batch

Time Blocking is currently described as confusing, frustrating, difficult to use, and difficult to track on a phone. It should not be treated as a cosmetic visual refresh. The problem is a combined failure of information hierarchy, planning flow, live execution, historical logging, and explanation.

This batch must improve the complete phone workflow:

1. understand today;
2. plan future blocks;
3. start a block;
4. know what to do while time is running;
5. pause, adapt, or recover when reality changes;
6. log what happened in the past;
7. review patterns without turning the app into a spreadsheet.

This batch must be implemented in native Android first. The web preview must not show capabilities that the native app does not contain.

## First rule: inspect before changing

Before editing code, inspect the current native and web Time Blocking implementation, domain engines, Room entities, repository, ViewModel, notification/timer boundaries, Today integration, backup/import, and tests.

Answer from the source:

- What currently represents a time block?
- Is a block a plan, an alarm, a task, a calendar event, or several overlapping concepts?
- Which fields are already persisted?
- Can actual work and historical records be stored without a Room migration?
- Which existing timer or notification code can be reused?
- Does the current model distinguish planned time from actual time?
- What happens after pause, interruption, process death, timezone changes, or midnight?
- How are unscheduled blocks represented?
- How does Time Blocking currently reach Today?
- Which code is protected because it belongs to deep alarms or Direct Boot?

If a schema or migration change is required, stop before implementing it and produce a migration, backup/import, rollback, and compatibility proposal. Do not invent a preview-only local-storage model.

## Product goal

Time Blocking should answer three questions immediately:

- **Now:** What block is active or should happen next?
- **Plan:** What needs a place later?
- **Review:** What actually happened?

These must be separate modes. Do not force users to edit a dense calendar to complete a simple block.

## New information architecture

### Now mode

The first Time Blocking screen should open to the current context, not an empty calendar canvas.

Show:

- current date and clear time context;
- active block, if any;
- next block;
- one primary action: Start, Resume, Finish, or Log past time;
- planned versus elapsed time when a block is active;
- a small recovery action when the current block was missed;
- a compact list of today’s blocks with clear status.

The primary screen must not show every advanced field at once.

### Plan mode

Planning should be a guided flow, not a precision-demanding drag-and-drop canvas.

The user should be able to:

- create a block from a task or create an independent block;
- choose date;
- choose start time and duration, or choose a flexible time window;
- choose planned activity;
- select scheduled, unscheduled, or recovery origin where supported;
- choose minimum, standard, or stretch intention;
- add an optional note or expected outcome;
- duplicate a block to another day;
- move or resize a block with accessible controls;
- leave a gap between blocks;
- mark a block as flexible rather than falsely precise.

The app must support both exact and approximate planning. A user who cannot predict the day should not be forced to pretend that every minute is known.

### Review mode

Review must allow:

- past-time logging;
- planned start/end versus actual start/end;
- partial completion;
- interrupted work;
- work done without a planned block;
- reason for a mismatch;
- what was done;
- result or outcome;
- energy before/after, optional;
- friction and interruption tags;
- next adjustment;
- link to a Transformation experiment, Challenge, Learning item, or Exploration experiment where those features exist.

Past logging must never rewrite the original plan. Preserve both planned and actual records.

## Past-time logging

Add a clearly named action such as **Log past time** from Now and Review modes.

Minimum flow:

1. choose date;
2. choose approximate or exact start/end;
3. choose activity or write a short description;
4. choose planned block, existing task, or unscheduled work;
5. record what was done;
6. optionally record outcome and friction;
7. save without requiring a timer to have been running.

Support incomplete information. If the user only remembers “about 40 minutes in the afternoon,” allow approximate logging and label it approximate. Do not fabricate exact timestamps.

Support correction later while preserving an edit history or updated timestamp according to existing data conventions.

## Future planning

Future planning should support:

- one-off block;
- repeating block only if the existing model safely supports it;
- copy this day to another day;
- move a block;
- split a block;
- combine adjacent blocks;
- mark flexible;
- leave unscheduled space;
- plan a recovery version;
- preview conflicts before saving.

Do not turn this batch into advanced multi-reminder scheduling. Ordinary time blocks and deep alarms must remain separate concepts.

## Live timer behavior

If the requested work/rest timer is implemented in this batch, it must belong to the active practice record and Time Blocking session. It must not create a second alarm subsystem.

The active timer must support:

- start;
- pause;
- resume;
- finish early;
- finish at planned end;
- extend with explicit confirmation;
- switch to recovery or shorter version;
- record interruption;
- record actual elapsed work;
- record rest separately;
- recover after process death;
- clear, explainable state after app restart;
- offline operation.

The timer must distinguish:

- planned duration;
- active work duration;
- paused duration;
- rest duration;
- total elapsed session time.

Do not call paused time completed work. Do not silently extend a session.

## Recovery design

When a block is missed or interrupted, show three calm choices:

- Do a smaller version now;
- Move it to another time;
- Log what happened and leave it incomplete.

Do not show red failure language, streak loss, or an accusation that the user wasted time.

A recovery action must be a new decision or linked adaptation, not a silent rewrite of the original plan.

## Visual redesign requirements

The redesign must fix hierarchy before decoration.

Use a phone-first structure with:

- one primary action per screen;
- clear Now, Plan, and Review modes;
- large touch targets;
- readable time and duration hierarchy;
- short labels that explain the action;
- status expressed with text and icon/shape, not color alone;
- progressive disclosure for notes and advanced settings;
- no dense wall of equal-weight cards;
- no tiny drag handles as the only way to edit time;
- no color-only indication of missed, active, completed, or flexible;
- empty states that explain the next action;
- clear confirmation after saving;
- accessible controls for move, resize, split, and log;
- dark theme, large text, TalkBack, reduced motion, and low-energy visual mode;
- no animation required to understand the timer.

Recommended visual hierarchy:

1. current state;
2. next action;
3. time relationship;
4. activity;
5. optional details.

## Domain behavior

Represent these concepts separately wherever the current architecture permits:

- planned block;
- actual session;
- rest interval;
- interruption;
- recovery action;
- historical log;
- flexible time window.

Do not create duplicate copies of the same task merely because it has several reminders or occurrences. Do not convert an ordinary block into a deep alarm.

Potential state model, subject to source inspection:

`PLANNED → ACTIVE → PAUSED → ACTIVE → COMPLETED`

Alternative outcomes:

`PLANNED → MISSED`

`PLANNED → ADAPTED`

`PLANNED → CANCELLED`

`ACTIVE → INTERRUPTED → RECOVERED | LOGGED | ABANDONED`

These states must be deterministic, persisted safely, and covered by tests.

## Native implementation order

### Slice 1: information architecture and current-day clarity

Refactor the native Time Blocking screen into Now, Plan, and Review entry points without changing persistence or alarms. Improve labels, empty states, status hierarchy, and phone layout. Prove that the user can understand and start the current block.

### Slice 2: historical logging

Add past-time logging using the current data model if possible. Preserve planned versus actual information. If Room changes are required, stop for migration review.

### Slice 3: future planning controls

Add one-off planning, flexible windows, move/resize/accessibility controls, copy-day support, and conflict explanation. Keep advanced recurrence out unless already supported safely.

### Slice 4: live work/rest session

Add start/pause/resume/finish/recovery and actual-versus-planned tracking. Reuse host-owned ordinary notification/timer boundaries. Do not touch deep alarms.

### Slice 5: review and evidence

Add concise outcome, friction, interruption, and next-adjustment logging. Connect to Growth and the shared Practice Loop without duplicating records.

Each slice ends with tests, debug APK build, parity update, continuity update, and a checkpoint. Do not begin the next slice while the current one is partial without reporting it.

## Required tests

### Domain tests

Cover:

- creation and editing of blocks;
- exact and flexible time windows;
- planned versus actual separation;
- past-time logging with exact and approximate times;
- partial completion;
- missed blocks;
- interruption and recovery;
- pause/resume duration accounting;
- process-death restoration;
- offline save and reload;
- duplicate prevention;
- cross-midnight behavior;
- timezone and daylight-saving behavior if timestamps use local time;
- invalid durations and overlapping blocks;
- edits that preserve historical records.

### Native UI tests

Cover:

- phone-sized layout;
- large text;
- TalkBack labels and focus order;
- dark theme and contrast;
- reduced motion;
- empty day;
- busy day;
- active timer;
- missed block;
- recovery state;
- past-time log;
- future planning;
- process recreation;
- offline use.

### Protected-boundary tests

Run existing alarm-lock, Direct Boot, notification, watchdog, diagnostics, persistence, backup/import, security, and migration tests. Add proof that Time Blocking does not:

- retime deep alarms;
- cancel deep alarms;
- duplicate deep alarms;
- use deep-alarm channels for ordinary timer updates;
- bypass host-owned scheduling;
- change manifest or identity.

### Web/native parity

The preview may display a feature only when native supports the same behavior. Compare:

- Now/Plan/Review terminology;
- planned versus actual records;
- past-time logging;
- recovery states;
- timer semantics;
- accessibility meaning;
- empty and error states.

Record every mismatch in `docs/CURRENT_NATIVE_PARITY_MAP.md`.

## Speed without sacrificing quality or security

The fastest safe route is not parallel implementation of every requested feature. It is a narrow vertical slice with short verification loops:

1. inspect and document;
2. implement one native slice;
3. run focused tests;
4. run protected-boundary checks;
5. build and verify the debug APK;
6. update parity and continuity files;
7. checkpoint;
8. continue to the next slice.

Do not skip migration review, backup/import testing, security checks, or native verification to save time. Do skip decorative polish that does not improve hierarchy or comprehension until the behavior is stable.

## Acceptance criteria

Time Blocking is not complete until a new user can, on a phone:

- understand what is happening now;
- create a future block without a dense calendar interaction;
- start and pause a session;
- see actual versus planned time;
- recover after an interruption;
- log something completed in the past without having started a timer;
- record what was done;
- review what created friction;
- adjust a future plan;
- use the feature offline;
- use it with large text and accessibility services;
- do all of this without changing deep alarms or creating a second alarm system.

The completion report must separately state native implementation, preview parity, tests, debug APK, release signing, emulator/device QA, and any blocked migration or hardware work.
