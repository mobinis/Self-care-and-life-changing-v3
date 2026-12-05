# Batch 8 Expanded Scope and Implementation Prompt

## 0. Mission and operating posture

Batch 8 is a **coordinated upgrade program**, not permission for an uncontrolled rewrite. The coding session must extend the verified current native Android life-system app through small, additive, native-first vertical slices. It must preserve the existing app shell, identity, persistence ownership, backup/import contracts, security model, ordinary notification ownership, and deep-alarm state machine. Historical audits and handoff notes are inputs and constraints, not proof that a feature exists or that a reported test count is current.

The implementation team MUST inspect the actual checked-out workspace before editing. The active native module, application ID, namespace, signing identity, persistence owner, navigation graph, current preview route, Room/DataStore versions, and protected-file checksum baseline must be recorded in an implementation record. Contradictory historical documents must be reconciled before code changes. If the source of truth cannot be established, status is `BLOCKED` or `UNKNOWN`; do not guess and do not create a parallel module.

The default implementation target described by the reviews is the maintained pure Kotlin/Jetpack Compose native module, historically referred to as `native/`, with the supported preview/web route treated as a secondary parity surface. This is an assumption to verify, not an authorization to edit. Legacy `android/`, `app/`, guide, audit, and generated-workspace roots must not be treated as active merely because they contain plausible files.

### Required status vocabulary

Every phase, domain, test, artifact, and decision uses exactly one of these statuses:

- **MUST**: required for the scoped Batch 8 release gate; absence blocks completion.
- **SHOULD**: recommended within the batch when it does not endanger protected boundaries or migration safety.
- **DEFERRED**: intentionally outside this batch; do not implement as a shortcut or preview mock.
- **BLOCKED**: cannot be verified or safely implemented because an environment, source, device, credential, or contract prerequisite is absent.
- **UNKNOWN**: not yet inspected or reproduced; never present it as complete.
- **NEEDS_DECISION**: source inspection exposed a product, ownership, schema, security, or compatibility choice requiring explicit approval before code.
- **COMPLETE/PARTIAL/FAILED**: evidence-backed execution outcomes only. Historical claims remain historical until reproduced.

A green design review is not a green build. No feature is claimed implemented by this document.

## 1. Product outcomes

Batch 8 should produce a reliable, phone-first foundation in which a person can understand the current day, make a bounded plan, act on one block, recover from interruption, capture what actually happened, and review useful learning evidence without navigating an empty desktop-style canvas. The product outcome is not a new life-management universe; it is a coherent set of host-owned records and flows with clear planned-versus-actual meaning.

The desired outcomes are:

1. **Low-friction orientation.** Today/Now opens to current context, an active or next block, one primary action, and an honest empty, offline, missed, or recovery state. Cards and lists remain authoritative on a phone.
2. **Reliable time blocking.** A user can create, edit, move, split, or log a non-alarm block through forms/cards, use exact or flexible windows where supported, see deterministic conflicts, and understand buffers as explicit protected, flexible, or optional data.
3. **Safe session recovery.** Start, pause, resume, finish, interruption, rest, and recovery are durable and explainable. Paused minutes are not work; a restored session never silently extends or double-counts.
4. **Honest history.** Actual work and approximate past-time logs remain separate from the original plan. “About 40 minutes yesterday afternoon” stays approximate and is never converted into fabricated exact timestamps.
5. **Offline-first continuity.** Existing data can be read and supported edits can be made without network access. Committed data survives force-close, process death, recreation, and reload according to the existing persistence contract.
6. **Native/preview trust.** Preview exposes only behavior proven in native. Shared versioned fixtures, state labels, actions, and persistence outcomes prevent semantic drift; screenshots are supplementary evidence.
7. **Accessible comprehension.** Every supported flow works with large text, TalkBack, keyboard/switch navigation where applicable, dark/high-contrast themes, reduced motion, non-color status cues, and minimum 48dp primary controls.
8. **Protected platform stability.** Deep alarms, exact-alarm behavior, Direct Boot, receivers, ringing/full-screen services, watchdogs, notification channels, identity, signing, manifest behavior, security, persistence, backup/import, and host scheduling remain intact.
9. **Evidence-backed release readiness.** The final report distinguishes source/design completion from Android SDK, device, OEM, signing, migration, and release verification. No stale test count, artifact hash, or APK identity is reused without reproduction.

## 2. Non-negotiable protected boundaries

The following are protected and MUST NOT be redesigned, replaced, migrated casually, or accessed directly by a Batch 8 feature:

- Deep alarms, exact-alarm policy, alarm persistence, Direct Boot storage, boot/time receivers, ringing service, full-screen alarm activity, watchdogs, alarm diagnostics, and protected notification channels.
- `AlarmManager`, deep-alarm scheduling/cancellation/snooze paths, and any host-owned alarm tables or services. Time Blocking and ordinary timers cannot become a second alarm system.
- Application ID, namespace, signing identity/certificate, manifest permissions, package identity, security boundaries, PIN/authentication behavior, and release identity.
- Existing Room/DataStore/canonical-vault ownership, schema contracts, migrations, backup/import formats, checksum/security validation, and atomic replacement behavior unless a separately approved compatibility plan permits an additive change.
- Existing host navigation and source-of-truth ownership. No legacy-root cleanup or broad repository consolidation is part of Batch 8.
- Cloud synchronization, identity/account changes, remote telemetry, OAuth, cross-device merge, and proprietary backends.

A feature may reference an existing reminder or host-owned ordinary timer only through an inspected, approved interface. It may not create, move, cancel, silence, retime, duplicate, or replace a deep alarm. Ordinary timer updates must not reuse deep-alarm channels.

The protected alarm-lock/checksum baseline is captured before edits and compared after edits. If an unavoidable protected-file change is proposed, the boundary check must explicitly reject it unless a separate approval, compatibility plan, and regression evidence exist.

## 3. Shared architecture and data/state/event rules

### 3.1 Source of truth and ownership

Before coding, create a `Batch8ImplementationRecord` containing: active module path; application ID; namespace; version name/code; signing identity as observed; native entry route; active preview route; ViewModel/use-case owner; repository/DAO or existing entity owner for every record; Room/DataStore/canonical-vault versions; backup/import format; ordinary notification boundary; deep-alarm protected files; and baseline verification commands.

Native is authoritative for behavior and durable state. Preview follows native behavior and may expose only a capability listed as supported in the parity map. No preview-only local store, fake sample history, static mock, or preview-only action is accepted as implementation.

Reuse existing entities and repository transactions wherever possible. Add adapters, mappers, versioned fixtures, and use cases before proposing schema changes. A new entity, field, serialization version, or backup record requires `NEEDS_DECISION` until ownership, exact transformation, rollback/restore, malformed/duplicate/orphan handling, and import compatibility are documented and tested.

### 3.2 Shared Time Block contract

Define one versioned, platform-neutral contract consumed by native and preview. It must cover, where supported:

- stable ID and version;
- title/activity and optional note;
- planned timestamp or flexible window;
- planned duration;
- block state: planned, active, paused, resting, finished, partial, interrupted, missed, recovered, archived;
- planned-versus-actual separation;
- buffer/cushion value and meaning: protected, flexible, or optional;
- conflict explanation;
- actual/approximate log marker;
- session checkpoint and interruption/recovery linkage;
- stable idempotency key and provenance.

Serialization has explicit defaults and rejects incompatible or malformed records visibly. Unknown fields are preserved or rejected according to the existing host contract; never silently reinterpret them.

### 3.3 Shared state and events

Use a unidirectional boundary: immutable UI state, explicit event intents, deterministic reducers/state transitions, and repository/use-case interfaces. The reducer must be pure where possible and testable without Android.

Events include plan create/edit/move/split/log, session start/pause/resume/finish/interruption/recover, buffer/conflict evaluation, journal/recall capture, permission refresh, offline retry, import validation, and accessibility/display-mode changes. Each write carries a stable record/session/action ID. Retrying the same action is idempotent or yields a tested duplicate result.

Keep planned records, actual logs, session checkpoints, recovery decisions, journal notes, recall attempts, and linked knowledge items distinct. Editing a future plan must not rewrite historical actual evidence. A recovery decision is a new linked decision, not a silent mutation of the missed block.

### 3.4 Time and clocks

Use a monotonic elapsed-time source for active duration and a persisted wall-clock anchor for display/recovery. Persist only the minimum checkpoint needed to restore state. Test device clock changes, timezone changes, DST boundaries, midnight/cross-day behavior, sleep, process death, and reboot where the product contract supports it. Stored planned timestamps retain their meaning; display ordering may change with timezone without re-firing alarms. Timer restoration must never silently extend the planned session.

### 3.5 Shared UI rules

The card/list representation is authoritative. A Dial, timeline, graph, or ambient visual is a projection and never the only edit/access path. Every card exposes accessible title, time/window, duration when known, state, planned/actual meaning, and a contextual action. Primary controls are at least 48dp. Status uses text plus icon/shape, not color alone. Empty, loading, error, offline, missed, recovery, and quarantine states are first-class.

## 4. Minimum dependency-ordered phase plan

Batch 8 is intentionally compressed into **three phases**. Each phase may contain multiple vertical slices, but the phase cannot be marked complete until its gate passes. Do not split these back into repeated Time Blocking requests, and do not skip a gate to make the schedule appear shorter.

### Phase 1 — Verify, protect, and define the shared contract (MUST)

1. Confirm the actual workspace, current change state, active native module, application ID, namespace, signing identity, native entry route, active preview route, schemas, repositories, ViewModels, timer/session owner, backup/import adapters, notification/alarm boundaries, and test commands.
2. Capture protected-file checksums, manifest identity/permissions, alarm receiver/service/channel inventory, persistence schema version, and current build/test environment.
3. Mark unavailable SDK, device, emulator, keystore, dependency, or lockfile checks as `BLOCKED`, never passed.
4. Reconcile contradictory historical documents and record all unknowns before editing.
5. Define the shared versioned Time Block/session/log contract, state machine, clock rules, capability matrix, and native/preview ownership. Keep plans, actual logs, session checkpoints, journal/recall evidence, and linked knowledge items distinct.
6. Create shared fixtures for empty, current, next, later, buffer, flexible window, conflict, active, paused, rest, finished, interrupted, recovered, missed, exact log, approximate log, malformed record, offline, and error states.
7. Decide whether existing persistence can be reused through adapters. Any new schema, backup field, scheduler, protected permission, or shadow store becomes `NEEDS_DECISION` before implementation.

**Phase 1 gate:** source ownership, protected boundaries, shared contract, fixture set, migration/backup decision, and baseline evidence are documented. No feature work starts while the active source of truth is unresolved.

### Phase 2 — Native implementation: core Time Blocking and safe adjacent upgrades (MUST)

1. Implement or verify durable local reads/writes through the authoritative repository.
2. Build the phone-first Today/Now hierarchy: current context, active or next block, one primary action, recovery/log-past-time action, and honest empty/offline/error states.
3. Implement the native session flow: Start, Pause, Resume, Finish, rest, interruption, recovery, and process-death checkpoint restoration. Paused time is not work, and the timer never silently extends the planned session.
4. Add compact real block cards and accessible list controls as the authoritative interaction surface. Add Energy Wave/Horizon Timeline and Radial Dial/Focus Arc only as projections of the same shared model; no dial-only or drag-only editing.
5. Add supported one-off planning through forms/cards: exact time or flexible window, non-drag move/resize, conflict explanation, visible buffer meaning, and collapsible day chapters where model-backed.
6. Add exact and approximate past-time logging without fabricated timestamps, planned-versus-actual separation, partial completion, interruption/friction logging, outcomes, next adjustments, and safe recovery choices.
7. Add safe adjacent upgrades using existing owners: ordinary reminder/work-rest timer reliability, Journal/Feynman Recall evidence, one bounded Transformation/Challenge/Learning/Exploration Practice Loop, and mind-map capture/search/link/review where ownership is confirmed.
8. Apply accessibility, large text, TalkBack, keyboard/switch access where applicable, dark/high-contrast themes, reduced motion, localization-safe strings, privacy/permission explanations, offline/error feedback, and non-color status cues across the implemented scope.
9. Make real native navigation reachable and test rotation, recreation, offline saves, idempotent actions, malformed records, and process death before changing the preview.
10. Record plugin-platform compatibility decisions only. Do **not** implement arbitrary code loading, plugin runtime, marketplace, dynamic routes, plugin alarms, or plugin-owned host mutation in this batch.

If an adjacent domain requires new persistence, backup format, scheduler, protected permission, cloud sync, unresolved ownership, or a second source of truth, mark it `NEEDS_DECISION`, `BLOCKED`, or `DEFERRED` and continue the safe domains.

**Phase 2 gate:** the native source/APK supports the approved core and any statused adjacent flows, uses one authoritative model, survives required recovery tests, remains accessible and offline-safe, and does not touch protected alarm infrastructure. Any unavailable migration, device, or build evidence remains explicitly blocked.

### Phase 3 — Native/preview parity, verification, APK, and continuity (MUST)

1. Bring the active preview route to parity only for native-proven capabilities. Remove or gate preview-only controls, fake sample data, and unsupported alarm actions.
2. Run shared fixture/state/action assertions plus supplementary phone-layout checks for empty, busy, current, next, buffer, conflict, active, paused, recovery, approximate-log, offline, error, large-text, dark-theme, high-contrast, and reduced-motion states.
3. Run the full available native/web/lint/build/test set, including offline, process-death, timezone/DST, malformed-data, backup/import, migration, accessibility, security, alarm-lock, and protected-boundary checks.
4. Rebuild the debug APK only in the configured environment. Record exact path, size, SHA-256, application ID, version name/code, certificate fingerprint, and signature status. Debug evidence is not release-signing evidence.
5. Separate source completion, native build, emulator/device, OEM, release-signing, migration, preview, and plugin-readiness gates. Never convert an unavailable gate into a pass.
6. Update the parity map, implementation record, test evidence, blockers/unknowns file, change ledger, and detailed session log with exact changed files and commands.
7. Report every remaining item as `COMPLETE`, `PARTIAL`, `FAILED`, `BLOCKED`, `UNKNOWN`, `NEEDS_DECISION`, or `DEFERRED`, with the exact next action.

**Phase 3 gate:** completion is claimed only for evidence-backed native behavior with matching supported preview behavior. The APK and release/device limitations are reported separately, and all continuity records are current.

## 5. Compact domain implementation matrix

| Domain | Native-first upgrades | Acceptance tests | Dependencies | Deferrals / stop conditions |
|---|---|---|---|---|
| Platform foundations/shared architecture | Versioned Time Block contract; adapters; immutable state/events; monotonic checkpoint recovery; shared cards, buffers, clock, accessibility and parity fixtures. | Same fixture yields same title, time/window, duration, state, buffer meaning, planned/actual values and action labels; alarm actions absent; process death and offline tests pass. | Active module/identity; repository/DAO/ViewModel/timer/backup inspection; clock abstraction; migration decision. | No alarm redesign, identity/namespace/signing/manifest changes, Room rewrite, cloud sync, or unrelated hubs. |
| Today/home navigation | Native Now hierarchy with current/next/active/recovery/empty/offline states; accessible chapters only if model-backed; static NOW indicator; cards authoritative. | Real entry route reachable; one primary action; phone layout; chapter state; NOW text; offline reload; native/preview semantics match. | Actual Today route/state owner; existing model; navigation and UI test infrastructure; SDK/device for runtime checks. | Full Plan/Review, dense calendar, drag-first editing, unsupported Dial, energy inference. |
| Time Blocking/focus/recovery | Form/card block CRUD; exact/flexible windows; conflict explanation; approximate logging; planned/actual separation; bounded session and recovery flow. | Create/edit/move/log; Start→Pause→Resume→Finish; paused excluded; no extension/double count; offline/process death; accessibility. | Existing entities and timer; backup/import; host ordinary timer boundary; approved migration if needed. | Recurrence, adaptive scheduling, drag/dial editing, automatic rescheduling, new schema without approval. |
| Alarms/reminders/timers integrity | Compact ordinary reminder/timer flow through host APIs; idempotent callbacks; recovery surface; ordinary channels distinct from deep alarms. | Create/edit/enable/disable/ack/delete ordinary reminder; process death restoration; no duplicate notifications; denial/offline behavior. | Existing host scheduler/channel contract; occurrence/timezone semantics; Android SDK/device. | Deep alarms, exact-alarm policy, Direct Boot, ringing service, channels, second scheduler, broad recurring redesign. |
| Journal/Feynman Recall/review | Recall-before-answer; explanation/correction; optional journal; exact/approximate evidence; review ledger; existing owner only. | Exactly-once attempts across retry/rotation/process death; offline note; history retained; deterministic review if already supported; parity. | Feynman entities/DAOs; journal/friction owners; navigation; persistence and import contract. | New card DB, shadow scheduler, AI difficulty, rich editor, social/streak mechanics. |
| Transformation/Challenge/Learning/Exploration | One shared Practice Loop: direction, minimum/standard/optional effort, bounded experiment, pause/adapt/retire, optional reflection; link to existing Recall. | Lifecycle transitions; neutral recovery; no duplicate records; retrieval before answer; exploration outcomes; offline/process death; parity map. | Actual domain owners; Today/Growth integration; schema decision; SDK/CI. | Plugin platform, public social, score/diagnosis, opaque AI, infinite feeds, advanced recurrence. |
| Mind map/knowledge organization | Capture title/note/category; detail; search/filter; explicit labeled links; readable lists; reuse node/link owner. | Create/edit/archive/search/link idempotently; missing references recover; offline/process death; deterministic filters; parity. | Existing node/journal/link model; repository transaction; backup/import; preview route. | Graph canvas, AI extraction, bulk merge/dedup, collaboration, new identity, reminders. |
| Plugin/add-on platform and visual composition | **No implementation in core Batch 8.** Only a compatibility decision may be recorded if gates request it; no runtime, package, broker, slot, or storage work starts. | Gate is documentation-only: prove current plugin work is absent or separately approved; protected checks remain unchanged. | Product decisions, host profile, package/quota/security contract, SDK/device, isolated store design. | Explicitly prohibited from starting unrelated plugin-platform implementation. No code loading, marketplace, dynamic routes, plugin alarms, or host mutation. |
| Offline/sync/backup/migration | Durable local writes; explicit offline state; idempotency; compatible backup/import only after inspection; migration note and quarantine path. | Empty/typical/large round trip; malformed/duplicate/orphan rejection; process death; approximate markers; no alarm changes. | Current vault/schema/checksum/atomic replacement; source-backed migration plan; no assumed backend. | Cloud sync, merge, new backup format, encryption redesign, silent conflict resolution. |
| Accessibility/localization/theming/visual system | Shared semantic tokens; 48dp controls; TalkBack roles/focus; large text; dark/high contrast; reduced motion; locale-safe strings; card fallback. | 1x/1.3x/2x text; long locale; TalkBack; contrast; reduced motion; offline/save/error announcements; parity terminology. | Existing Compose theme/string/semantics infrastructure; screen ownership; SDK/device. | Full rebrand, custom font program, RTL/content strategy, decorative ambient metrics, pixel-identical preview. |
| Privacy/security/permissions/user control | Existing settings entry; authoritative permission status; denial/offline explanation; optional fields; local data explanation; safe destructive-action gate. | Granted/denied/unavailable/offline states; no repeated prompts; core offline use continues; no alarm mutation; accessible copy; parity honesty. | Manifest and permission broker inspection; security/backup contracts; platform tests. | New identity/auth, cloud telemetry, cryptographic redesign, deletion/retention redesign, new capability broker. |
| Testing/observability/release/APK | Verification matrix; deterministic domain tests; process/death/offline path; local non-sensitive diagnostics if existing facility; artifact report; parity gate. | Every case statused with evidence; protected regressions; APK provenance; blocked environment clearly named. | SDK/Gradle, emulator/device/OEM, keystore if release, test suites, continuity files. | Release publishing, production rollout, comprehensive OEM program, unrelated cleanup. |

## 6. Required acceptance and verification gates

### 6.1 Functional and state gate (MUST)

A phone-sized native build must support the approved scope without an empty desktop canvas or drag-only interaction. A user can identify current/next context, create/edit supported blocks, log exact or approximate past time, and operate the approved session state machine. Planned duration, active work, paused time, rest, total elapsed, and actual evidence remain separately labeled. A malformed new record produces a visible recovery path while valid neighboring records remain readable.

### 6.2 Offline/process-death/idempotency gate (MUST)

With network unavailable, the app can load existing data and perform supported local edits. Closing, killing, rotating, recreating, or reopening the process retains committed results. Draft restoration follows the existing policy. Repeated save/retry/import/callback operations do not create duplicate blocks, logs, sessions, recoveries, reminders, or recall attempts. If a pending-sync state does not exist, the UI must not claim synchronization.

### 6.3 Migration and backup/import gate (MUST before schema change)

Before any Room, serialized state, canonical-vault, or backup/import edit, record exact old/new versions, SQL or transforms, idempotent rerun behavior, rollback/restore path, older-export compatibility, checksum/security behavior, malformed/unsupported/duplicate/orphan handling, and empty/typical/large dataset tests. If this evidence cannot be produced from the actual source, implementation is `NEEDS_DECISION`; do not create ephemeral preview state or a shadow local database.

### 6.4 Clock/timezone/DST gate (MUST where time behavior is in scope)

Tests cover device clock changes, timezone changes, DST boundaries, cross-midnight ordering, paused intervals, process death, and reboot/Direct Boot where applicable. Stored planned timestamps retain meaning and no alarm re-fires. Any unverified physical behavior is `BLOCKED` or `UNKNOWN`.

### 6.5 Accessibility, localization, and visual gate (MUST)

TalkBack identifies purpose, headings/roles, labels, current state, expanded/collapsed state, and primary action in logical order. All primary controls are at least 48dp. Large text has no essential clipping; dense visuals have readable card/list fallback. Light/dark/high contrast, focus/pressed/error/disabled states, reduced motion, longer strings, plurals, locale-aware dates/times, and keyboard/switch access where applicable are tested. No essential information relies on color, pulse, animation, or transient toast alone.

### 6.6 Security and privacy gate (MUST)

Permission status is derived from authoritative platform state on resume. Denial of ordinary notifications or optional capabilities does not block supported offline planning/logging/review and does not prompt repeatedly. Optional notes, friction, outcomes, and approximate time are genuinely optional. No feature code directly accesses protected alarm storage, `AlarmManager`, Direct Boot, receivers, ringing services, notification channels, identity/signing configuration, or host tables outside approved interfaces.

### 6.7 Native/preview parity gate (MUST)

The same versioned fixture must produce matching required fields, state meanings, terminology, action availability, persistence result, offline/error/recovery meaning, and accessibility semantics for every capability exposed in preview. Unsupported behavior is removed or clearly marked unavailable. Screenshot checks supplement, but do not replace, semantic and behavior assertions.

### 6.8 Build/APK/release gate (MUST for claims; may be BLOCKED by environment)

When the SDK is available, run native unit/UI/lint/build and produce an artifact report containing exact APK path, byte size, SHA-256, application ID, version name/code, certificate fingerprint, signature verification, source revision, and build provenance. Debug success does not establish release signing, Play readiness, OEM reliability, or physical-device alarm delivery. Missing SDK, keystore, emulator, device, or OEM access is reported as an exact blocker.

### 6.9 Protected regression gate (MUST)

Alarm-lock/protected-boundary, persistence/migration, backup/import, security, notification, watchdog, diagnostics, manifest, identity, and parity checks remain green or explicitly blocked. A structural diff confirms no protected component or identity changed. Any protected regression fails the batch gate.

## 7. Evidence checklist

### Before implementation

- [ ] Current workspace path, branch/revision, uncommitted changes, and interrupted-attempt inventory recorded.
- [ ] Active native module, preview route, application ID, namespace, version, signing identity, and navigation graph verified from source/build.
- [ ] Room/DataStore/canonical-vault schema, DAOs, repositories, ViewModels, timer/session engine, backup/import adapters, and ordinary/deep notification boundaries inventoried.
- [ ] Protected alarm files, channels, receivers, services, Direct Boot stores, manifest permissions, security files, and checksum baseline captured.
- [ ] Existing test commands and environment status recorded; stale historical counts labeled historical.
- [ ] Ownership map and native/preview parity map created.
- [ ] Versioned fixtures, state/event contract, test clocks, and accessibility policy agreed.
- [ ] Migration/backup decision recorded as reuse, additive adapter, or `NEEDS_DECISION`.
- [ ] Explicit confirmation that unrelated plugin-platform implementation and advanced multi-reminders are not starting.

### After implementation attempt

- [ ] All changed files and ownership records reviewed; no wrong-root edits.
- [ ] Native navigation and active preview route are reachable.
- [ ] Functional, state-machine, offline, process-death, idempotency, malformed-data, and clock tests run.
- [ ] Backup/import and migration tests run where applicable, with exact dataset coverage.
- [ ] Accessibility, localization, theme, reduced-motion, large-text, TalkBack, and phone-layout checks run.
- [ ] Native/preview fixture and behavior parity run; unsupported controls are gated.
- [ ] Protected alarm, identity, manifest, notification, persistence, backup/import, security, and diagnostics regressions run.
- [ ] APK artifact report produced if build environment permits; debug/release/device/OEM claims separated.
- [ ] Every item has a status from the required vocabulary and evidence or blocker.
- [ ] No feature is described as implemented merely because a design, mock, static preview, or historical handoff says it exists.

## 8. Durable continuity-file updates

The coding session MUST update the project’s durable continuity locations, using the actual repository convention once inspected. At minimum, update or create:

1. **Batch 8 implementation record** — source-of-truth module, identity, routes, owners, schema/version facts, protected baseline, decisions, and changed files.
2. **Parity map** — native screen/file, preview screen/file, shared fixture/contract, persistence owner, actions, notification impact, backup/import impact, accessibility meaning, and deliberate differences.
3. **Verification matrix** — one row per acceptance case with status, exact command or manual procedure, evidence path, environment, and disposition.
4. **Migration/backup compatibility note** — even when no migration is needed, record why the existing model is sufficient and which tests prove it.
5. **Session journal** — chronological commands, revisions, artifacts, blockers, decisions, and final status using `COMPLETE`, `PARTIAL`, `FAILED`, `BLOCKED`, `NEEDS_DECISION`, `DEFERRED`, or `UNKNOWN`.
6. **Protected-boundary report** — before/after checksums or structural comparison for alarms, manifest, identity, notification channels, persistence, backup/import, and security.
7. **APK artifact report** — only when an APK was actually built; include provenance and signature details, not inferred values.

Do not rewrite historical documentation wholesale. Add the minimum source-of-truth clarification and continuity evidence needed for the next coding session to resume safely.

## 9. Explicit prohibitions and stop rules

- Do not start unrelated plugin-platform implementation, package validation, plugin runtime, capability broker, visual slot system, plugin storage, or dynamic composition merely because it appears in the domain reviews. It is outside the core Batch 8 execution unless a separately approved gate explicitly activates it.
- Do not start advanced multi-reminder or recurring-series redesign, new alarm types, deep-alarm integration, or any scheduler replacement unless the existing host model, occurrence/series ownership, timezone/DST behavior, backup/import, and compatibility plan are inspected and separately approved.
- Do not use a static mock, fake sample data, preview-only database, or screenshot as evidence of native implementation.
- Do not change Room, backup/import, identity, manifest, permissions, security, alarm files, or protected notification behavior to make a test pass.
- Do not infer energy, mood, health, circadian status, productivity, intelligence, retention guarantees, or personal worth from visuals or behavior.
- Do not silently extend timers, rewrite plans from actual logs, auto-complete missed work, fabricate exact timestamps, or create a second source of truth.
- Stop and report `BLOCKED`, `UNKNOWN`, or `NEEDS_DECISION` when source ownership, SDK/device verification, migration compatibility, signing, or protected-boundary evidence is unavailable.

## 10. Instruction to the next AI coding session

Begin with Phase 0 and do not edit code until the implementation record and protected baseline are complete. Implement the smallest native-first vertical slice that satisfies the current phase. After each slice, run focused tests, inspect the diff, update the parity map and continuity journal, and re-check protected boundaries. Use existing repository contracts and host-owned ordinary timer/notification seams; never call deep-alarm infrastructure from the time-block layer. Treat every historical claim as unverified until reproduced. At the end, report exact paths, changed files, test commands/results, artifacts, blockers, open decisions, and statuses. If a prerequisite is absent, preserve the working tree, write the decision/blocker evidence, and stop rather than improvising a parallel architecture.
