# Batch 8 Deep Design Review

**Scope:** Transformation, Challenge Hub, Learning Hub, Exploration, and their shared foundations.

**Status:** Design review only. No source-code implementation is claimed because the current attached workspace is `/home/ubuntu/lifeguide`, a separate static guide rather than the BloomQuest/Cairn Android application.

## The central correction

The app should not receive four new hubs that each invent their own goals, tasks, progress meters, reminders, logs, and motivational language. That would create four competing systems and make Today harder to understand.

The better model is a single **Practice Loop** with four lenses:

- **Transformation** answers: “What direction or life area am I trying to improve, protect, or understand?”
- **Exploration** answers: “What might be worth trying or learning before committing?”
- **Challenge** answers: “What small experiment will I try now?”
- **Learning** answers: “What did I understand, remember, and apply?”

All four lenses should connect to the same underlying experiment, practice, observation, and review records. They should not create separate task universes.

The shared lifecycle is:

`direction → question → experiment → scheduled or unscheduled practice → observation → learning or evidence → review → adapt, continue, pause, or retire`

This makes the features coherent. A user can explore a possible direction, turn it into a small challenge, log what happened, recall what was learned, and attach the result to a Transformation direction. A user can also use Transformation without Challenges, Learning without Exploration, or any feature without social participation.

## What should change in the information architecture

### Today remains the action surface

Today should not become a dashboard of every metric. It should show only what helps the user decide what to do next:

1. one recommended or selected practice;
2. the current capacity mode;
3. the minimum viable action;
4. any active timer or block;
5. one recovery option when the plan is disrupted;
6. a compact “why this matters” link;
7. a short reflection prompt after completion.

Transformation, Challenge, Learning, and Exploration should be entered from Today through context-sensitive actions, not displayed as four large competing feeds.

### Growth becomes the meaning and review surface

Growth should show patterns, evidence, reflections, and learning connections. It must not present a single “life progress” score. It should distinguish:

- action evidence: what was attempted or completed;
- learning evidence: what became clearer or more retrievable;
- context evidence: when and where friction occurred;
- outcome evidence: what changed in the user’s situation;
- uncertainty: what is not yet known.

A user should be able to say “this was useful,” “this was too much,” “this worked only in the morning,” or “I am unsure” without being forced into success/failure.

### Hub screens are workspaces, not feeds

Each hub should open with a small number of deliberate choices:

- continue an existing item;
- review evidence;
- start a small experiment;
- browse a limited set of relevant options;
- pause or simplify.

Avoid infinite scroll, daily content quotas, aggressive badges, public ranking, and unexplained recommendations. Exploration especially needs a stopping point and a clear conversion into action or intentional non-action.

## Shared domain model

Names are provisional until the actual source tree is inspected. The following model is a design target, not permission to change Room immediately.

### Direction

A user-defined area of importance or curiosity. Examples include learning a language, physical wellbeing, creative work, relationships, faith, or making home life easier.

A Direction contains:

- stable identifier;
- user-authored title;
- optional description and reason;
- life area/category;
- current status: active, paused, dormant, retired;
- preferred review interval;
- creation and update timestamps;
- optional links to existing systems;
- no numeric life-worth or identity score.

### Question

An open question that supports Exploration or Learning. It should preserve uncertainty instead of forcing an answer.

Examples:

- “Would a shorter evening reset be easier to repeat?”
- “Which study method helps recall this concept?”
- “Do I actually enjoy this kind of creative work?”

### Experiment

A bounded, reversible attempt. It is the central bridge between the four lenses.

An Experiment contains:

- direction or question reference;
- user-defined hypothesis or intention;
- smallest viable version;
- standard version;
- optional stretch version;
- context or cue;
- expected duration or number of attempts;
- capacity alternatives;
- pause and safety rule;
- observation prompts;
- review date;
- current lifecycle state;
- source lens: transformation, challenge, learning, or exploration.

### Practice record

A record of what actually happened. It must be separate from the plan so the app does not rewrite history when the plan changes.

A Practice record may contain:

- planned versus actual start and end;
- scheduled, unscheduled, recovery, or spontaneous origin;
- selected version: minimum, standard, stretch, adapted, or paused;
- completion state;
- interruption reason;
- note about what was done;
- energy before/after, if the user chooses;
- friction tags;
- outcome and next action;
- timer reference if a work/rest session was used.

### Learning record

A record of what the user can retrieve, explain, correct, and apply. It should integrate with existing Feynman Recall rather than duplicate it.

### Reflection

A lightweight observation attached to a Practice, Experiment, Learning record, or Exploration item. Reflection must remain optional and quick. The system should not demand journaling after every action.

## Adaptive behavior without hidden manipulation

The app should adapt to evidence, but users must understand why it suggests something.

### Capacity mode

Use an explicit, user-controlled capacity selector such as:

- low capacity;
- normal capacity;
- high capacity;
- recovery or care mode.

Do not infer depression, illness, burnout, or mental-health status from behavior. The selector changes the available version of an action; it does not diagnose the user.

### Adaptation rules

Initial rules should be deterministic and visible:

- if a user repeatedly chooses the minimum, keep the minimum prominent and offer a smaller setup step;
- if a user reports the same friction several times, suggest changing the cue, environment, duration, or sequence;
- if a user skips an item, offer pause, reschedule, simplify, or retire—not a guilt message;
- if a user completes a practice comfortably several times, offer an optional experiment with a slightly larger standard, never an automatic escalation;
- if the user reports pain, illness, danger, or distress, show the defined pause/safety path and avoid performance pressure;
- if an experiment reaches its review date, ask for a decision rather than silently renewing it.

Every suggestion should offer “why am I seeing this?” and “not useful” controls. The app should store the user’s decision, not punish refusal.

## Transformation redesign

Transformation should move away from vague self-improvement language and toward a reviewable chain of evidence.

The main screen should have three layers:

1. **Direction:** the user’s chosen area and reason.
2. **Current experiment:** one active, bounded change.
3. **Evidence:** what happened, what was learned, and what should change.

The primary action should be “Continue experiment,” “Simplify,” “Review,” or “Pause,” depending on state. It should not be “increase your score.”

A transformation review should ask at most three questions:

- What actually happened?
- What made it easier or harder?
- What should happen next: continue, simplify, change context, pause, or retire?

A review may link to a challenge, timer record, learning card, or exploration note. It must not duplicate those records.

## Challenge Hub redesign

Challenge Hub should be a workshop for bounded experiments, not a gamification layer over the whole app.

A challenge card should show:

- what it is for;
- approximate effort;
- minimum version;
- what to notice;
- how to stop safely;
- whether social participation is optional;
- what happens after completion.

Before starting, the user chooses a commitment level. During the challenge, the user can switch to the minimum, pause, skip one occurrence, or stop the experiment. Afterward, the app asks for evidence and learning rather than awarding arbitrary points.

Social features, if added later, should be opt-in and privacy-preserving. No public failure history, default comparison, social pressure, or requirement to invite others should exist in the core flow.

## Learning Hub redesign

Learning Hub should not become a library catalogue. It should help users learn from material and experience.

A useful learning item includes:

- a question;
- a retrieval attempt;
- an explanation in the user’s own words;
- confidence before seeing feedback;
- correction or refinement;
- a practical example;
- a later retrieval date;
- an optional teach-back or application action.

The app should make retrieval easy to start and easy to stop. It should not create an unbounded backlog. The user must be able to snooze, archive, combine, or retire learning items without losing historical attempts.

Existing Feynman Recall should remain the owner of recall-specific data. Learning Hub can provide navigation, context, and links. It must not create a second confidence scale, review scheduler, or card database without a migration decision.

## Exploration redesign

Exploration should help a user discover fit, not consume recommendations endlessly.

A guided Exploration path should be:

1. choose a broad curiosity, value, situation, or problem;
2. generate or write a small question;
3. select one low-cost experiment;
4. define what evidence would be useful;
5. try it in real life;
6. record “interesting,” “not for me,” “needs another context,” or “ready to develop”;
7. convert it into a Direction, Experiment, Learning item, or deliberate archive.

The app should support “not now” and “not for me” as valid outcomes. Exploration is not failed transformation when the answer is negative.

Recommendations should be based on explicit user inputs and past usefulness, not opaque personality claims. If AI is used later, generated suggestions must be labelled as suggestions, remain editable, and never be represented as scientific assessment.

## How the timer fits without creating another system

The work/rest timer belongs to a Practice record and optionally an Experiment. It does not become a second alarm system.

A timer session may have origin:

- scheduled block;
- unscheduled practice;
- recovery session;
- challenge;
- learning review;
- exploration experiment.

The timer records actual work, rest, interruptions, notes, and outcome. It should not create deep alarms or alter existing alarms. Ordinary timer notifications must use the host-owned notification boundary and remain distinguishable from deep alarms.

A completed timer session should be usable as evidence in Transformation and Growth without forcing the user to open multiple screens.

## How multi-reminders fit without duplicating alarms

Multiple reminders belong to the existing host reminder model after inspection and compatibility approval. They are occurrences attached to a task or practice, not separate tasks and not a replacement for deep alarms.

The feature must preserve:

- per-weekday variations;
- multiple times per weekday;
- occurrence-level versus series-level edits;
- skip, snooze, disable, and restore;
- timezone and DST handling;
- duplicate/conflict detection;
- backup/import;
- Direct Boot and host scheduling;
- watchdog and diagnostics.

If the current model cannot represent this, the implementation must stop at a migration proposal. It must not store a shadow reminder list only in the preview or local UI state.

## Visual direction

The visual system should make hierarchy obvious:

- one primary action per screen;
- clear separation between plan, action, evidence, and review;
- calm neutral surfaces with one action color and one caution color;
- status shown with text plus icon or shape, not color alone;
- compact cards with progressive disclosure;
- no dense dashboard of equal-weight tiles;
- no decorative progress that cannot be explained;
- no animation required to understand the state;
- large touch targets and clear focus order;
- empty states that explain what to do next;
- recovery states that are as designed as success states.

The visual language should be consistent across native and preview. The preview must not imply features that the APK does not contain.

## Data and migration safeguards

Before schema changes, produce:

- current entity and schema inventory;
- proposed entity ownership map;
- migration version and SQL/data transformations;
- rollback or backup restoration path;
- import/export compatibility rules;
- handling for orphaned, duplicate, malformed, and partially migrated records;
- tests for existing users with empty, typical, and large datasets.

No data should be silently reclassified as completed, archived, failed, or deleted.

## Implementation sequence

### Slice A: shared Practice Loop and Transformation experiment

Implement one native vertical slice with offline persistence, low-capacity alternatives, pause/review, and Today integration. Do not add all hub screens yet.

### Slice B: Challenge Hub

Reuse Experiment and Practice records. Add challenge-specific discovery, optional participation, stop/pause/reflect flows, and tests.

### Slice C: Learning Hub integration

Reuse Feynman Recall. Add learning navigation, application links, and transparent review support without duplicating recall storage.

### Slice D: Exploration

Add question-to-experiment flow, evidence outcomes, and conversion links. Keep recommendations bounded and explainable.

### Slice E: timer and reminder compatibility

Add the work/rest timer to Practice records. Separately inspect and design multi-reminder migration. Do not combine timer notifications with deep alarm scheduling.

Each slice ends with a build, tests, parity review, continuity update, and checkpoint. Do not proceed when the current slice is partial without reporting it.

## What success should feel like

The user should be able to open Today and understand the next small action without studying a new system. The user should be able to explore without committing, challenge without being punished, learn without maintaining duplicate cards, transform without chasing a score, pause without losing dignity, and review without rewriting history.

If a proposed feature increases the number of places where the same task, reminder, score, or note can exist, it must be rejected or redesigned before implementation.

## Decision gates before coding

The implementer must answer these questions from the actual source, not assumptions:

1. Which existing entity currently owns a task, practice, goal, system, or life area?
2. Which existing screen owns Today, Growth, Feynman Recall, and navigation state?
3. Can the Practice Loop be represented without a Room migration?
4. If not, what exact migration and backup compatibility are required?
5. Which existing reminder path can host ordinary timer notifications safely?
6. Which deep-alarm files and tests prove that the new features cannot interfere?
7. Which web and native surfaces are authoritative for each piece of data?
8. Which current visuals are outdated because of hierarchy, not merely color or decoration?
9. Which current features are unclear because of naming, missing explanation, or missing state feedback?
10. What is the smallest vertical slice that proves the architecture before adding more screens?

Until these questions are answered from the real repository, implementation is not authorized.
