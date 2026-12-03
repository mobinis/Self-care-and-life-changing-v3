# Batch 8 Specification: Transformation, Challenge Hub, Learning, and Exploration

**Status:** SPECIFICATION READY — implementation blocked until the actual AI Studio `/app/applet` workspace or repository containing `native/` and `src/` is attached.

**Prepared:** 2026-12-03

## Why this document exists

The current Manus workspace is `/home/ubuntu/lifeguide`, a separate standalone educational guide. It contains only static HTML, CSS, and JavaScript. Its README states that it does not connect to BloomQuest, modify app data, configure reminders, or change alarms. It has no Android project, no `native/` directory, no React app source, and no Transformation, Challenge Hub, Learning Hub, or Exploration implementation.

Therefore, no feature implementation is claimed here. This document is the implementation contract to apply in the actual BloomQuest/Cairn application workspace after the workspace is attached and inspected.

## Batch boundary

This batch may improve the following product areas:

1. Transformation: turning intentions and life areas into adaptive, humane systems.
2. Challenge Hub: optional, adjustable experiments and challenges that develop competence without shame or coercion.
3. Learning Hub: learning journeys, Feynman Recall integration, spaced retrieval, reflection, and transfer into practice.
4. Exploration: guided discovery of interests, values, environments, experiments, and next actions.
5. Shared foundations: evidence-aware recommendations, accessibility, low-energy paths, progress interpretation, social safety, and native/web parity.

This batch must not start plugin-platform work, visual drag-and-drop builder work, release signing, or unrelated alarm redesign.

## Non-negotiable implementation rule

Every user-visible feature must be implemented in the actual native Android application and then represented in the web preview from the same behavior contract where possible. A preview-only mock, disconnected prototype, WebView wrapper, or static card is not completion.

For each feature, the implementation record must name:

- native screen and Kotlin files;
- web screen and TypeScript files, if the web surface remains supported;
- domain engine or use-case;
- persistence model and migration impact;
- notification or scheduling impact;
- backup/import impact;
- tests;
- parity evidence;
- known differences and blockers.

## Product model

### Transformation

Transformation is not a score, streak, identity verdict, or promise of a fixed life outcome. It is a reviewable process:

`direction → chosen experiment → smallest action → context/cue → observation → reflection → adjustment → recovery or pause`

A Transformation item should contain:

- a personally chosen direction or life area;
- why it matters in the user’s own words;
- a current situation description;
- a small experiment rather than an irreversible commitment;
- minimum, standard, and optional versions;
- normal, low-energy, low-mood, time-pressure, travel, and recovery alternatives;
- an explicit pause/safety rule;
- a review date chosen by the user;
- observed friction and what changed;
- links to related learning, challenge, exploration, and time-block records.

Do not convert the model into a single progress percentage. Show evidence of practice, learning, and adjustment separately from outcome claims.

### Challenge Hub

Challenges are optional experiments, not punishments. Each challenge must include:

- purpose and expected learning value;
- estimated effort and time range;
- prerequisites and accessibility notes;
- minimum viable version;
- standard version;
- stretch version only when appropriate;
- pause, skip, adapt, and stop controls;
- safety boundary and content warning where relevant;
- social mode as opt-in, never required for core use;
- reflection after completion, partial completion, or stopping;
- a way to repeat, remix, or retire the challenge;
- no public leaderboard by default;
- no shame language for missed or declined challenges.

Challenge difficulty must adapt to observed friction and self-reported capacity. A missed challenge is data for redesign, not proof of failure.

Challenge states should be explicit:

`DRAFT → AVAILABLE → CHOSEN → ACTIVE → PAUSED | ADAPTED | COMPLETED | STOPPED | RETIRED`

### Learning Hub

Learning should support active recall and transfer rather than passive consumption alone. A learning item should support:

- a question or concept;
- the learner’s current explanation;
- confidence before recall;
- retrieval attempt without showing the answer first;
- correction and explanation;
- confidence after feedback;
- difficulty and friction;
- next review recommendation;
- an application or teach-back prompt;
- links to Transformation experiments and Exploration notes.

The first native version should use transparent, deterministic scheduling rules. Do not invent opaque AI difficulty or a medical/educational guarantee. Preserve existing Feynman Recall behavior unless a reviewed compatibility plan says otherwise.

Recommended learning flow:

`choose → retrieve → explain → compare/correct → apply → schedule next review → reflect`

### Exploration

Exploration is for discovering possible directions before demanding commitment. It should allow:

- open-ended interest capture;
- values, curiosity, energy, and context prompts;
- categories without forcing a permanent identity label;
- compare-and-contrast notes;
- tiny real-world experiments;
- evidence collected from experience;
- social/context discovery as optional;
- “not for me” and “later” outcomes;
- conversion of a useful discovery into a Transformation experiment or Learning item.

Exploration must not become an infinite content feed. The default next step should be one small, concrete experiment or a deliberate pause.

## Shared psychology and social-science principles

### Autonomy, competence, and relatedness

The interface must support choice, understandable progress, and optional human connection. It must not use coercive streak loss, guilt, forced social comparison, or manipulative urgency as the primary motivation model. The APA summary of self-determination theory describes autonomy, competence, and relatedness as central psychological needs for self-directed motivation and wellbeing: https://www.apa.org/research-practice/conduct-research/self-determination-theory

### Cue, planning, monitoring, and feedback

Use implementation-intention prompts such as “When situation X occurs, I will do action Y,” user-selected cues, self-monitoring, and descriptive feedback. Avoid presenting these as guaranteed habit formation. A 2024 systematic review of digital behavior-change interventions found frequent use of feedback/monitoring, associations, goals/planning, prompts/cues, and self-monitoring, while also noting the need for personalization and ethical care: https://www.jmir.org/2024/1/e54375/

### Context stability and individual variation

The app should show patterns and friction rather than promise that a behavior becomes automatic after a fixed number of days. A recent systematic review reports that self-selection, repeated behavior in stable contexts, planning, self-monitoring, enjoyment, and preparation can influence habit formation, while timing and individual context vary: https://pmc.ncbi.nlm.nih.gov/articles/PMC11641623/

### Learning science

Learning Hub should favor spacing, active retrieval, feedback, application, and metacognitive reflection. The Nature Reviews Psychology manuscript by Carpenter, Pan, and Butler describes spacing and retrieval practice as broadly effective strategies and highlights the need to improve learners’ monitoring and regulation of their own learning: https://sc-pan.github.io/pdf/NRP_2022.pdf

These sources inform design principles; they do not justify medical claims, guaranteed outcomes, or one-size-fits-all schedules.

## Native-first technical requirements

Before editing code, inspect the actual Android project:

- current Room entities, DAOs, migrations, and schema exports;
- `SanctuaryRepository` and `SanctuaryViewModel` boundaries;
- existing domain engines and navigation derivation;
- current Transformation, Challenge, Learning, Exploration, Today, Growth, and Recall screens;
- DataStore and backup/import formats;
- alarm/reminder models and host-owned scheduling interfaces;
- notification channels and diagnostics;
- offline and process-death behavior;
- accessibility semantics and reduced-motion behavior;
- web/native parity tests and audit scripts.

Do not assume Room v4 can store these features. If schema or migration changes are required, stop the implementation at a reviewed migration design and mark it `NEEDS_DECISION` until compatibility, rollback, backup, and import behavior are approved.

The feature must not:

- modify deep alarms casually;
- create a second alarm subsystem;
- bypass Direct Boot or host scheduling;
- change application ID, namespace, signing identity, or protected alarm boundaries;
- silently alter existing users’ data;
- delete historical logs to make metrics look better;
- make social features public by default;
- infer mental-health or medical status;
- use streaks, points, or challenges to pressure users during illness, crisis, or low capacity.

## Suggested native screens and components

Names are provisional until the real tree is inspected:

- `TransformationScreen` with a compact overview, experiment list, friction notes, and review action;
- `ChallengeHubScreen` with filters for capacity, time, life area, and social mode;
- `LearningHubScreen` integrated with existing `FeynmanRecallSection` rather than duplicating recall storage;
- `ExplorationScreen` with prompts, experiments, evidence notes, and conversion actions;
- shared `CapacitySelector`, `ExperimentCard`, `ReflectionSheet`, `PauseSafetyDialog`, and `ProgressEvidenceCard`;
- domain engines for deterministic derivation and testable transitions;
- repository methods that preserve offline behavior and process-death recovery.

These names must not be added blindly. The implementer must map them to existing ownership boundaries and avoid duplicate state owners.

## Required test matrix

### Domain tests

Test:

- state transitions for each hub;
- minimum/standard/stretch selection;
- low-energy and recovery paths;
- pause and safety rules;
- challenge skip, stop, repeat, and retire;
- learning confidence before/after retrieval;
- deterministic next-review calculation;
- exploration conversion to Transformation or Learning;
- no duplicate records when an action is retried;
- timezone-independent date storage where appropriate;
- process-death restoration;
- malformed or legacy backup data.

### Native UI tests

Test:

- phone-sized layouts and large text;
- TalkBack labels and focus order;
- keyboard navigation where applicable;
- dark theme and contrast;
- reduced motion;
- offline launch and offline edits;
- rotation and recreation;
- empty, loading, error, archived, paused, and completed states;
- no shame or coercive copy in missed/declined states.

### Cross-surface parity

For every implemented feature, verify:

- same terminology and state meanings in web and native;
- same minimum/standard/recovery behavior;
- same persistence semantics where both surfaces write data;
- same export/import meaning;
- preview shows actual capability rather than a static imitation;
- native APK contains the working feature;
- any difference is listed in `docs/CURRENT_NATIVE_PARITY_MAP.md`.

### Protected-boundary regression

Run existing alarm-lock, persistence, migration, backup/import, security, and diagnostics tests. Add regression tests proving that Transformation, Challenge, Learning, and Exploration do not retime, cancel, replace, or duplicate deep alarms.

## Batch execution order

1. Attach the real `/app/applet` or repository workspace and verify identity.
2. Read continuity files and inspect existing implementations.
3. Produce a read-only inventory and data model proposal.
4. Implement one smallest vertical slice in native code first: Transformation experiment plus recovery path.
5. Add matching preview behavior only after native behavior is tested.
6. Run native and web tests; update parity map and journal.
7. Implement Challenge Hub vertical slice.
8. Run tests and checkpoint.
9. Implement Learning Hub integration with existing Feynman Recall.
10. Run tests and checkpoint.
11. Implement Exploration vertical slice and conversion links.
12. Run complete regression, APK verification, parity audit, and continuity update.

Do not silently combine all four vertical slices into one untestable rewrite.

## Acceptance criteria

This batch is complete only when:

- all four areas exist as working native Android functionality or are explicitly marked deferred;
- each feature has offline persistence or an explicit reason it does not need persistence;
- low-energy, pause, recovery, and accessibility paths are implemented;
- existing Feynman Recall is reused rather than duplicated;
- no deep-alarm behavior changes;
- native unit tests and UI tests cover state transitions;
- web/native parity is documented;
- APK is rebuilt and its identity/hash recorded;
- release signing and device QA are reported separately if blocked;
- all incomplete, blocked, deferred, and uncertain work is listed;
- continuity files and a detailed session journal are updated.

## Current blocker

Implementation cannot honestly begin in `/home/ubuntu/lifeguide` because that workspace is a standalone static learning guide and contains no native application source. The next session must attach or open the actual AI Studio `/app/applet` workspace or a clone containing the native Android project. Once attached, this specification can be applied one batch at a time.
