# Next-Session Batch 8 Deep Handoff

## 0. Purpose

This file is the continuation contract for the next AI session. It supersedes vague instructions such as “continue Batch 8” or “upgrade everything.” It preserves the current three-phase structure while making the next session evidence-first, native-first, and safe for a real installable Android application.

Batch 8 is a coordinated upgrade of the existing BloomQuest/Cairn application. It is not permission to rebuild the app from scratch, create a WebView/PWA substitute, create a preview-only prototype, rewrite protected alarm infrastructure, or implement every future idea without ownership and migration review.

The next session must begin by inspecting the actual `/app/applet` workspace and reconciling this handoff with current source files. Historical reports are evidence leads, not proof. A feature is COMPLETE only when the current source, reachable native route, persistence behavior, tests, and artifact evidence support that status.

---

## 1. Current reported state from the latest attached report

The attached report claims that the full Time Blocking redesign was implemented in `native/` and aligned in `src/`, without touching Batch 8/plugin runtime, protected alarm/security boundaries, or the reported Room schema boundary.

These claims must be independently re-verified in the next session before being repeated as current fact:

- Native unit tests: `166/166` passed across `30` suites; `TimeBlockLifecycleParityTest` reported `12/12`.
- Native lint: `0` errors and `85` warnings.
- Debug APK: `native/app/build/outputs/apk/debug/app-debug.apk`.
- Reported APK size: `23,091,292` bytes.
- Reported APK SHA-256: `697f370a55a87d135c7d5c61952428411a7b71bd4244cde955e98338decbdde7`.
- Reported APK identity: application ID `io.github.mobinis.cairn`, version code `36`, version name `3.5.0`, compile/target SDK `36`.
- Reported APK signature: `apksigner` v2 and v3 true.
- Reported APK contains zero embedded web assets.
- Web alarm-lock: `7/7`.
- Web TypeScript/build: reported zero errors.
- Web tests: `341/341` passed across `46` suites.
- Headless web checks reportedly covered mobile `390x844`, desktop `1280x800`, light/dark themes, Now empty state, Plan Wave Horizon, persisted chapters, striped Buffer Cushion, Radial Dial with active hub and accessible list, 24-hour grid, epoch-persisted timer modal, Review Ledger, past logging, and Energy Before/After.

Reported capability status:

| Capability | Native reported status | Preview reported status | Required next-session treatment |
|---|---|---|---|
| Now / Plan / Review | PARTIAL because device QA is blocked | COMPLETE | Verify real native route and artifact; retain PARTIAL if no runtime evidence |
| Energy Wave / Horizon Timeline | PARTIAL because device QA is blocked | COMPLETE | Trace real data and navigation; no visual-only claim |
| Radial Dial / accessible list | PARTIAL because device QA is blocked | COMPLETE | Verify shared projection model and list fallback |
| Buffer Cushion / protected transition | PARTIAL because device QA is blocked | COMPLETE | Verify persistence, semantics, and no alarm mutation |
| Work/rest/pause/interruption timer | PARTIAL because device QA is blocked | COMPLETE | Verify process-death and monotonic/epoch behavior |
| Planned versus actual / exact and approximate logs | PARTIAL because device QA is blocked | COMPLETE | Verify storage, review, and backup compatibility |
| Batch 8 / `.bloomplugin` | NOT FOUND / DEFERRED | NOT FOUND / DEFERRED | Do not implement plugin runtime in this continuation unless separately approved |

---

## 2. Known blockers and unknowns

The attached report explicitly records these blockers:

1. **Release signing is BLOCKED.** `assembleRelease` cannot be treated as complete because `.local-signing/` is absent.
2. **Room migration verification is BLOCKED.** `RoomMigrationContractTest v1 -> v2` was not verified.
3. **Android instrumentation is BLOCKED.** `androidTest/` is absent.
4. **Physical-device/emulator runtime QA is BLOCKED.** The report says there are zero attached ADB devices and `/dev/kvm` is absent.
5. **Git provenance is UNKNOWN in the reported workspace.** The attached command reported `HAS_GIT=NO`; do not claim commit/revision provenance without checking the current environment.
6. **The reported APK, test counts, and checksums may be stale.** Reproduce them from the current workspace before using them as final evidence.
7. **Room/storage version claims require source confirmation.** The report mentions `STORAGE_VERSION = 25` and also a migration contract v1 -> v2; reconcile what each version means before any persistence edit.
8. **Native navigation/runtime reachability is not proven by unit tests alone.** Trace `MainActivity`/navigation into `TimeBlockingScreen` and verify that Wave, Dial, Now, Plan, Review, timer, logging, and recovery are reachable through real app paths.
9. **Preview completion does not prove native completion.** Preview behavior may be more complete than native runtime behavior. Keep capability statuses separate.
10. **No plugin platform is implemented.** Treat `.bloomplugin`, runtime code loading, plugin storage, plugin permissions, plugin UI slots, and plugin marketplace as deferred unless a later approved batch explicitly opens them.

---

## 3. Protected boundaries

Do not modify these without a separate explicit compatibility plan and approval:

- `native/.../alarms/*`.
- `native/app/src/main/AndroidManifest.xml`.
- `native/app/build.gradle.kts` when the change affects identity, signing, permissions, SDK policy, or protected alarm behavior.
- Direct Boot storage and alarm receivers.
- Alarm ringing service and full-screen alarm activity.
- Alarm scheduling/cancellation/snooze/watchdog/diagnostic paths.
- Protected notification channels.
- Existing Room/DataStore/canonical-vault ownership, migrations, backup/import, checksum, encryption, and atomic replacement behavior.
- Application ID `io.github.mobinis.cairn`, namespace, signing identity, certificate, and manifest identity.
- Existing security/PIN/authentication behavior.
- Existing ordinary notification ownership unless source inspection proves a safe interface.

Time Blocking must never call or become a second deep-alarm system. A time block may reference an existing reminder only through an inspected host-owned boundary. Ordinary focus/timer updates must not reuse protected deep-alarm channels.

Before edits, capture the protected baseline using the repository’s own `verify:alarm-lock` procedure and any available manifest/persistence checks. After edits, rerun it and compare results.

---

# 4. Three-phase execution plan

## Phase 1 — Verify, protect, and define the shared contract

### Objective

Convert the latest report into current, source-backed facts. Do not reimplement Time Blocking before this phase is complete.

### Required actions

1. Confirm the current workspace path and inspect `/app/applet` directly.
2. Determine whether the current workspace has Git metadata. If not, record provenance as UNKNOWN and use file hashes, build identity, and session logs instead of inventing a commit.
3. Read the current continuity files:
   - `AI_CURRENT_STATE.md`
   - `AI_DECISION_LOG.md`
   - `AI_CHANGE_LEDGER.md`
   - `AI_TEST_EVIDENCE.md`
   - `AI_BLOCKERS_AND_UNKNOWNs.md`
   - `AI_FILE_OWNERSHIP_MAP.md`
   - `AI_PROJECT_CONTRACT.md`
   - `docs/CURRENT_NATIVE_PARITY_MAP.md`
   - the latest `AI_SESSION_LOGS/` entry
4. Inspect the actual native entry path from `MainActivity` to the real Time Blocking route.
5. Inspect the active preview path from `src/App.tsx` to the real Time Blocking route.
6. Confirm the authoritative owners for:
   - Time Block records;
   - active timer/session state;
   - actual/past logs;
   - buffers/cushions;
   - review/outcome/friction records;
   - Journal/Feynman Recall records;
   - Mind Map records;
   - reminders and ordinary timer notifications;
   - backup/import;
   - Room/DataStore/canonical-vault persistence.
7. Confirm whether `TimeBlockingWaveAndDial.kt` is imported and reachable rather than merely present.
8. Confirm whether the old `GoogleCalendarTimeGrid` remains active in the preview or is only retained as unused code.
9. Reproduce or invalidate the reported test/build counts. Never silently replace them with historical numbers.
10. Run the protected alarm-lock check before any modification.
11. Capture current APK existence, path, size, SHA-256, package identity, version, certificate, and embedded-asset status.
12. Record every unavailable SDK, emulator, device, keystore, dependency, or instrumentation capability as BLOCKED.
13. Decide whether the existing Time Blocking model can support all reported fields without a new migration. If not, stop that portion at NEEDS_DECISION and write the exact migration/rollback/backup/import plan before editing schema.

### Phase 1 deliverable

Create or update a `Batch8ImplementationRecord` in the project continuity files with:

- active native root;
- active preview root/route;
- application ID, namespace, version name/code;
- current artifact details;
- source/provenance status;
- authoritative state owners;
- protected-file baseline;
- current test/build results;
- exact blockers and unknowns;
- migration/backup decision;
- capability matrix with status.

### Phase 1 gate

Phase 1 is complete only when the next AI can answer, from current source evidence:

- Which native module is active?
- Which preview route is active?
- Which files own Time Blocking state?
- Is Wave/Dial reachable natively?
- Is the old grid still active in preview?
- What is persisted, where, and under which version?
- What exactly is protected?
- Which tests/builds/artifacts were reproduced today?
- Which checks remain blocked?

If any answer is unknown, do not claim Phase 1 COMPLETE; use UNKNOWN or BLOCKED.

---

## Phase 2 — Native implementation and safe adjacent upgrades

### Objective

Complete only the safe, source-backed native work using the verified app as the base. Preview changes follow native behavior; preview is not the source of truth.

### Core Time Blocking requirements

1. Keep one shared authoritative block/session model for Wave, Dial, cards, and accessible list.
2. Keep compact real cards and the accessible list as the authoritative interaction surface.
3. Keep Energy Wave/Horizon Timeline as the primary phone view.
4. Keep Radial Dial/Focus Arc as an optional projection, never the only editing or reading path.
5. Support Now / Plan / Review through real native navigation.
6. Preserve exact times and flexible windows distinctly.
7. Show visible Buffer/Cushion cards with explicit protected/flexible/optional meaning.
8. Support non-drag creation, editing, moving, and supported resize actions.
9. Preserve original plans when actual logs or recovery decisions are recorded.
10. Support exact and approximate past-time logging without fabricated timestamps.
11. Support partial completion, interruption/friction, outcome, and next-adjustment fields only if their ownership and persistence are verified.
12. Persist work/rest/pause/interruption state safely across process death using the existing approved timing convention.
13. Ensure paused time is not counted as work and the timer never silently extends a planned session.
14. Provide safe recovery choices such as smaller version, move, or log/leave incomplete; never silently reschedule.
15. Support empty, busy, current, next, later, conflict, malformed, offline, missed, recovery, and error states.
16. Support large text, TalkBack, dark theme, high contrast, reduced motion, and non-color status cues.
17. Keep the old giant empty calendar canvas and desktop-first behavior out of the primary phone workflow.

### Safe adjacent upgrades allowed in Phase 2

Only implement these when the Phase 1 ownership check confirms that no new unsafe schema, scheduler, or shadow store is required:

- ordinary reminder/work-rest timer reliability through the existing host-owned ordinary notification path;
- Journal/Feynman Recall evidence and optional journal capture through existing owners;
- one bounded Practice Loop across Transformation, Challenge, Learning, and Exploration;
- mind-map capture/search/explicit links/review using existing node/link ownership;
- accessibility, theme, localization, privacy, permission, offline, and error hardening across implemented screens.

### Explicitly not allowed in Phase 2

- deep-alarm redesign;
- advanced multi-reminder redesign;
- a second alarm scheduler;
- cloud sync or automatic conflict merging;
- arbitrary plugin code loading;
- `.bloomplugin` runtime or marketplace;
- plugin-owned alarms or host mutation;
- a new shadow database;
- AI energy/mood/health/productivity inference;
- numeric life-worth/productivity scoring;
- social pressure, streak punishment, or public comparison;
- broad repository deletion/restructuring;
- unrelated transformation of the entire app shell.

### Phase 2 testing gate

Before preview parity work, prove in native tests or clearly status as blocked:

- create/edit/move/log;
- flexible windows and conflict explanation;
- buffer meaning and persistence;
- Start/Pause/Resume/Rest/Finish;
- interruption and recovery;
- process death/recreation;
- exact versus approximate logs;
- planned versus actual separation;
- no duplicate action on retry;
- offline read/write;
- malformed-record recovery;
- timezone/DST/clock behavior where supported;
- large text/TalkBack/reduced motion;
- protected alarm boundary;
- backup/import compatibility;
- migration compatibility if schema changed.

If native runtime/device verification is unavailable, keep native capability status PARTIAL or BLOCKED even when unit tests pass.

---

## Phase 3 — Native/preview parity, verification, APK, and continuity

### Objective

Prove what is actually shipped, distinguish source completion from runtime/release readiness, and leave a durable handoff.

### Required actions

1. Update the preview only for native-proven capabilities.
2. Remove or gate preview-only actions, fake sample data, and unsupported alarm behavior.
3. Run shared fixtures for empty, current, next, later, buffer, conflict, active, paused, rest, finished, partial, interrupted, recovered, missed, exact log, approximate log, offline, malformed, error, large-text, dark, high-contrast, and reduced-motion states.
4. Run web typecheck/build/tests and alarm-lock.
5. Run native unit/lint/build checks in the configured environment.
6. Run instrumentation/device checks if an emulator or device exists. If not, mark BLOCKED and do not imply runtime proof.
7. Run persistence, backup/import, migration, security, protected-boundary, and process-death checks that the current environment supports.
8. Rebuild the debug APK after final native edits.
9. Verify APK:
   - exact path;
   - file size;
   - SHA-256;
   - application ID;
   - namespace;
   - version name/code;
   - certificate fingerprint;
   - v1/v2/v3 signature status where applicable;
   - zero embedded web assets if that remains the requirement;
   - source/build provenance.
10. Keep release signing separate from debug signing. If the release keystore is absent, report release signing BLOCKED.
11. Update:
   - `AI_CURRENT_STATE.md`;
   - `AI_DECISION_LOG.md`;
   - `AI_CHANGE_LEDGER.md`;
   - `AI_TEST_EVIDENCE.md`;
   - `AI_BLOCKERS_AND_UNKNOWNs.md`;
   - `docs/CURRENT_NATIVE_PARITY_MAP.md`;
   - a dated `AI_SESSION_LOGS/` file;
   - the Batch 8 implementation record.
12. Record exact changed files, commands, outputs, artifact details, and every unfinished item.

### Phase 3 completion vocabulary

Use one status per capability:

- `COMPLETE`: current source, reachable route, behavior, persistence, and required evidence pass.
- `PARTIAL`: implementation exists but a required runtime/release/device/migration gate is incomplete.
- `FAILED`: an attempted gate or behavior failed.
- `BLOCKED`: required environment, device, credential, source, or contract is unavailable.
- `UNKNOWN`: not inspected or not reproduced.
- `NEEDS_DECISION`: safe implementation requires product, schema, ownership, or compatibility approval.
- `DEFERRED`: intentionally outside this batch.

Never convert PARTIAL, BLOCKED, UNKNOWN, NEEDS_DECISION, or DEFERRED into COMPLETE for presentation purposes.

---

## 5. Exact next-session opening instruction

Paste this in the next session together with this file and the latest visual guide:

```text
Read NEXT_SESSION_BATCH8_DEEP_HANDOFF.md completely before editing.

This is a continuation of the existing BloomQuest/Cairn native Android app. Do not rebuild from scratch. Do not treat the web preview, static guide, historical test counts, or unused files as proof of native completion.

Start with Phase 1 only:

1. Inspect the actual /app/applet workspace.
2. Reconcile the attached report with current source and continuity files.
3. Trace MainActivity/native navigation to TimeBlockingScreen and all Wave/Dial/Now/Plan/Review routes.
4. Trace src/App.tsx to the active preview route and determine whether GoogleCalendarTimeGrid is still active.
5. Verify current persistence owners, timer/session state, backup/import boundary, and schema/version facts.
6. Run the alarm-lock/protected-boundary baseline before edits.
7. Reproduce current tests/build/APK evidence where the environment allows.
8. Record exact blockers for release signing, migration tests, instrumentation, emulator/device QA, dependencies, or provenance.
9. Do not edit source until the Batch8ImplementationRecord is complete and source ownership is resolved.

After Phase 1, continue through Phase 2 and Phase 3 in the same request only for safe, source-backed work. Native is authoritative. Preview follows native. Preserve deep alarms, Direct Boot, alarm receivers, ringing service, notification channels, watchdogs, diagnostics, persistence, backup/import, security, application ID, namespace, signing identity, and manifest behavior.

Do not start plugins, arbitrary code loading, cloud sync, advanced multi-reminders, a second alarm system, or broad repository cleanup.

At the end, report exact changed files, native status, preview status, tests, APK evidence, release/device blockers, protected-boundary status, and every remaining item using COMPLETE, PARTIAL, FAILED, BLOCKED, UNKNOWN, NEEDS_DECISION, or DEFERRED.
```

---

## 6. Visual reference rule

Use the existing visual guide and supplied references as design constraints:

- Energy Wave/Horizon Timeline is the primary phone view.
- Radial Dial/Focus Arc is optional secondary overview.
- Compact cards and accessible lists are authoritative.
- Warm cream surfaces, dark ink, coral current-time/focus accent, semantic blue/teal/green/amber/lavender accents, restrained ambient gradients, visible striped buffers, rounded compact cards, large readable labels, and minimum 48dp controls.
- Ambient gradients are atmosphere only. They are not energy, mood, circadian, health, illness, or productivity measurements.

Visual polish never substitutes for native navigation, persistence, process-death recovery, accessibility, or APK evidence.

---

## 7. Final handoff requirement

The next session must leave enough evidence for another AI or account to continue without guessing:

- what was inspected;
- what changed;
- what was not changed;
- what passed;
- what failed;
- what is blocked and why;
- what remains unknown;
- what requires a decision;
- what was deferred;
- exact artifacts and hashes;
- exact next command or next safe action.

A final sentence such as “implemented” is not sufficient without this evidence.
