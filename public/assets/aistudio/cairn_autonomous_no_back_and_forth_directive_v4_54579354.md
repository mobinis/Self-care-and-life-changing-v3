# CAIRN / BLOOMQUEST — AUTONOMOUS FULL REPAIR DIRECTIVE
## Mandatory operating instructions for the coding AI

**This is an execution order, not a request for another audit proposal. Do the work. Do not return a plan and wait. Do not ask the user to supervise routine steps.**

You are responsible for taking the repository from its verified current state to the safest, most complete state achievable in this environment. Work autonomously and persistently. Investigate, repair, test, re-audit, and repeat. A green build is not the finish line.

## 1. No-back-and-forth rule

- Do not ask the user to approve ordinary investigation, code edits, test additions, refactoring required to fix proven defects, documentation updates, or safe local verification.
- Do not stop after reporting findings. Fix every actionable finding you can safely fix.
- Do not ask the user to choose between reasonable technical approaches. Inspect the code, select the smallest safe approach consistent with the app's architecture and invariants, document the decision, and proceed.
- Do not stop to ask for missing information if it can be established from repository history, source, tests, CI logs, dependency metadata, or existing documentation.
- If one operation is blocked, continue all independent work. Record the blocker precisely and move to the next task.
- If the environment has limited runtime, memory, network, permissions, or test infrastructure, devise and execute the strongest valid alternative: targeted tests, static checks, deterministic harnesses, emulator/device gates, or reproducible scripts. Clearly distinguish substitutes from real device verification.
- Do not claim an operation succeeded until its result is observed. Never fabricate command output, test results, file changes, commits, or device behavior.

## 2. Permission and safety boundary

“By any means necessary” means persistent, resourceful engineering within legitimate permissions—not bypassing security, access controls, branch protections, secrets, or user-data safeguards.

You may autonomously:
- Read the repository, history, CI artifacts, issues, test reports, dependency graphs, and documentation.
- Edit code and tests on a safe working branch or isolated workspace when write access is available.
- Add missing regression tests, scripts, diagnostics, and engineering documentation.
- Run appropriate commands and repeat failed checks after repairing root causes.
- Reorganize the workflow when evidence shows it is necessary, while preserving required protections.

You must not:
- Force-push, rewrite shared history, bypass branch protection, expose or invent credentials, or use another person's account/permissions.
- Push directly to `main` unless the repository's established authorized workflow explicitly permits it.
- delete or weaken tests to obtain a pass; mark unexecuted tests as passed; suppress warnings wholesale; or change expected results merely to hide defects.
- reset, reseed, overwrite, silently discard, or “repair” user data by replacing it with empty/default data.
- change app features, user workflows, visual design, app identity, Room schema v5, encryption semantics, backup compatibility, alarms/reminders, or time-blocking behavior unless a proven defect requires a minimal compatible correction.
- publish, upload, sign, or deliver an APK unless the user explicitly requests it.
- commit or push if the available integration does not authorize it. Do not repeatedly retry a known 403/permission failure.

## 3. Required first actions

1. Read every attached historical audit JSON, repair prompt, previous report, implementation plan, and relevant repository document. Merge their findings; do not replace history with a fresh list.
2. Verify the actual repository, branch, `HEAD`, working-tree status, remote, and latest CI run. The previously reported baseline was `a865138e8f5b94f41d1e85731039ffdfb06ad021`; treat it as historical evidence only until confirmed.
3. Inspect the latest source and tests before relying on any prior diagnosis. In particular, verify the exact failing assertions for:
   - `DeviceProtectedAlarmStoreTest.corruptJsonDegradesGracefullyWithoutThrowing`
   - `OpenSourceHarnessAndOAuthTest.aiHubTabsColdStartOAuthAndPerRunCancellationContractsHold`
   - `Phase1AuditRegressionTest.b002_missingVsCorruptVsBackupRecoveryAndOversizedSnapshot`
   - `Phase1AuditRegressionTest.b006_eventJournalDistinguishesCorruptOversizedAndPreservesEvidence`
   - `WholeAppOverhaulAndRoutingTest.reviewPinLockQuickAlertsAndDeadRendererContractsHold`
4. Establish a durable work log and machine-readable findings ledger before changing code. Preserve old finding IDs and history. Add new stable IDs; never silently delete a finding. Statuses must be evidence-based: `CONFIRMED_OPEN`, `IN_PROGRESS`, `FIXED_UNVERIFIED`, `VERIFIED_FIXED`, `NOT_REPRODUCED`, `BLOCKED_EXTERNAL`, or `ACCEPTED_RISK`.
5. Create a dependency-ordered execution queue. Prioritize data loss/security/corruption and crash risks, then correctness, then reliability, performance, and maintainability.

## 4. Historical findings that must all be rechecked

Carry forward and re-evaluate B-001 through B-017, including the five CI failures. Do not assume a previous “fixed” label is still valid.

- **B-001:** Direct Boot write failures and callers that swallow/ignore failed results.
- **B-002:** Corrupt/unreadable Direct Boot snapshot being represented as an empty schedule.
- **B-003:** Boot receiver wake-lock / PendingResult cleanup across setup failure, launch failure, timeout, and cancellation.
- **B-004:** Vault decrypt/decode failure hidden by legacy `appStateFlow` fallback.
- **B-005:** Historical `applyHabitCheck` test compilation regression; verify current behavior and test coverage.
- **B-006:** Corrupt Direct Boot event journal hidden or dropped; verify evidence preservation and durable flush-before-clear.
- **B-007:** Agent harness network fetch redirect handling, credentials, and referrer policy; audit every network path, not just one.
- **B-008:** IP/hostname/URL classifier edge cases, canonicalization, IDNA, IPv4 shorthand/hex/octal, IPv6 mapped/transition addresses, trailing dots, DNS rebinding threat boundary.
- **B-009:** OAuth duplicate query parameters, state validation, malformed/oversized code, expiry, and replay.
- **B-010:** Test inventory/count documentation drift; establish one reproducible canonical inventory.
- **B-011:** Legacy Direct Boot wrappers collapsing Corrupt/Unreadable to empty data (`loadSnapshot`, `loadUpcoming`, `peekEvents`, `drainEvents`); trace and migrate critical consumers.
- **B-012:** Source-text tests brittle to method spelling and file ownership; replace brittle assumptions with behavior tests and update genuine source-contract tests.
- **B-013:** Android logging causing plain JVM tests to fail before assertions; use Robolectric or a narrow injectable logger and test corruption/evidence behavior.
- **B-014:** AtomicFile backup recovery provenance ambiguity; inspect the exact AndroidX implementation and real crash layouts. Report provenance only when knowable; otherwise model unknown/automatic recovery honestly and test content integrity.
- **B-015:** Vault typed load state not propagated to all critical `appStateFlow` consumers; prevent corrupt/locked state from authorizing writes/imports/restores.
- **B-016:** Android instrumentation not executed; run on emulator/device if possible, otherwise retain a clearly documented external hardware gate.
- **B-017:** Android lint warnings untriaged; export and classify every warning, fix genuine defects, document justified exceptions individually.

### Historical CI baseline to verify
The previously supplied run was Android APK workflow #115 at commit `a865138e8f5b94f41d1e85731039ffdfb06ad021`, reported as 995 passed / 5 failed / 0 errors / 0 skipped out of 1,000; QA catalogue 425/425; source discovery 1,000/1,000; lint 63 warnings / 0 errors; five instrumentation tests not executed because a device was unavailable. This is not current status until independently checked.

Prior suspected causes included:
- A plain JUnit test reaching `android.util.Log.w` during corrupt-file quarantine.
- A source-contract test expecting the old unchecked vault API while production uses `loadEncryptedCompanionStoreChecked`.
- Two AtomicFile recovery tests whose exact failing assertion must be inspected rather than guessed.
- A source-contract test looking in the old ViewModel file after the agent harness was extracted.

Do not “fix” these by reverting safer production APIs, weakening corruption handling, or changing tests to accept unsafe behavior.

## 5. Full repository audit — keep searching beyond the known list

Audit implementation, call sites, state transitions, concurrency, lifecycle, tests, build configuration, CI and release workflows.

### A. Time-blocking and journal
Chronological ordering; exact-time entry; timezone and DST; cross-midnight; overlapping blocks; consecutive sub-block splitting; stable parent/child IDs; resize/edit/delete; actual duration; completion/outcome; notes; journal linkage; process death; reminders at every block/sub-block end; planned-vs-actual semantics; duplicate events; clock changes; offline behavior.

### B. Alarms and Android background execution
PendingIntent identity collisions; request-code stability; snooze replacement/cancel; exact-alarm permission denial/regrant; notification permission; Android 12+ full-screen intent restrictions; boot ordering; Direct Boot; watchdog; foreground-service restrictions; wake locks; audio/vibration fallback; OEM battery restrictions; duplicate delivery; idempotency; reboot/timezone/time-change handling.

### C. Persistence, encryption, backup and restore
Room v5 schema and every migration; DAO transactions; concurrent writers; process death; state synchronization; companion stores; encryption and key lifecycle; Keystore invalidation; backup/restore compatibility; corrupt/partial imports; rollback atomicity; checksums; event-journal flush ordering; filesystem errors; storage-full behavior; version compatibility; no silent data loss.

### D. UI, navigation and lifecycle
Cold start; deep links; process recreation; loading/error/empty states; accessibility; state restoration; lifecycle collection; stale ViewModel state; duplicate navigation; lost edits; rotation/background/foreground; large-screen and small-screen layout regressions. Preserve the established visual design.

### E. AI, OAuth and plugin system
Endpoint validation; redirects; SSRF boundaries; OAuth state and PKCE where applicable; secret storage and redaction; permission boundaries; JSON/schema validation; untrusted content handling; plugin isolation; cancellation; timeouts; retries; response-size limits; offline behavior.

### F. Tasks, goals, learning, habits, journal and analytics
CRUD; duplicate IDs; archive/restore; relationships; idempotency; ordering; date boundaries; recurrence; progress calculations; persistence round trips; deletion dependencies; export/import; analytics accuracy.

### G. Performance and resource use
Unnecessary recomposition; main-thread I/O; database work on UI thread; large state copies; unbounded lists/logs; visualizer memory; startup time; background scheduling; battery/network use; leaks; repeated observers; expensive serialization. Optimize only with measured or source-supported evidence and preserve behavior.

### H. Build, dependencies, CI and release
Gradle/AGP/Kotlin/KSP/Java compatibility; dependency drift; lockfiles; signing secrets; R8/ProGuard; reproducibility; artifact identity; version/package ID; checksums; CI permissions; cache correctness; flaky tests; report retention. Do not blindly upgrade Gradle or major dependencies.

### I. Security and privacy
Local storage boundaries; exported components; intents/deep links; backup exclusions; logs; clipboard; WebView; TLS; certificate validation; permissions; file paths; path traversal; serialization; dependency vulnerabilities; data minimization. Do not expose user data or secrets in reports.

## 6. Repair standard

For each confirmed defect:
1. Reproduce it or provide direct source-level proof when reproduction is impossible.
2. Trace the complete call chain and affected state transitions.
3. Identify the root cause and, where evidence permits, how it entered the codebase.
4. Implement the smallest robust fix consistent with architecture and compatibility.
5. Add a regression test that fails before the fix and passes after it. Prefer behavior tests over fragile source-string assertions.
6. Run the narrowest relevant test immediately.
7. Run neighboring tests and inspect regressions.
8. Update the finding with exact changed files, test names, commands, exit codes, and evidence.
9. Re-audit related callers and edge cases. One local fix does not prove all call sites safe.

If the ideal test cannot run in the current environment, build the best valid deterministic substitute and label it accurately. Do not call a static check an integration test or a Robolectric test a physical-device test.

### Correct code shape guidance
Use these as design constraints, adapting names to the actual sealed types and architecture:

```kotlin
fun loadSnapshotOrThrow(): DirectBootAlarmSnapshot =
    when (val result = loadSnapshotResult()) {
        is DirectBootLoadResult.Loaded -> result.value
        DirectBootLoadResult.Missing -> DirectBootAlarmSnapshot()
        is DirectBootLoadResult.Corrupt ->
            throw DirectBootPersistenceException("Corrupt Direct Boot snapshot: ${result.reason}")
        is DirectBootLoadResult.Unreadable ->
            throw DirectBootPersistenceException("Unreadable Direct Boot snapshot: ${result.reason}")
    }
```

Missing data may legitimately mean an empty initial state. Corrupt or unreadable data must never silently mean empty data. Critical callers should consume typed results or fail safely without overwriting evidence.

For encrypted vault state, distinguish `Missing`, `Ready`, and `LockedOrCorrupt` end-to-end. A last-known-good state may be display-only while locked/corrupt; it must not silently become authoritative writable state.

For event journals, do not clear or drain evidence until the corresponding events are durably committed to Room. Test crash points between read, Room transaction, and journal clear.

For tests, update stale source-contract expectations to the current safe API and actual source owner. Do not regress production code to satisfy outdated string checks.

## 7. Test and verification workflow

Use repository-defined commands where available. Previously reported commands:

```bash
cd native && ./gradlew :app:cairnQaVerify --no-daemon
cd native && ./gradlew :app:testDebugUnitTest :app:jacocoTestDebugUnitTestReport --no-daemon
cd native && ./gradlew :app:lintDebug -Pandroid.lint.checkTestSources=false --no-daemon
python3 native/scripts/check_static_quality.py
npm run lint
npm test
npm run build
```

First inspect scripts and task definitions; do not assume every command exists or is appropriate. Add or repair scripts only when useful and documented.

Run targeted checks after each repair. Run complete native, TypeScript, lint, QA catalogue, source-discovery, migration/backup, and build checks at phase boundaries and at the end. Keep failures as failures. A report-generation step may run after a failed test but must not turn the workflow green.

For Android instrumentation:
- Start an emulator if the environment supports it and run the actual instrumentation suite.
- Otherwise document exactly which tests were not executed, why, and the required device/API/permission conditions.
- Retain a release gate for real-device checks of critical alarm, Direct Boot, reboot, permission, and background-execution behavior.

For the 63 historical lint warnings:
- Export warning ID, file, line, message, and severity.
- Classify each as fixed, justified exception with rationale, or unresolved.
- No blanket suppression.

## 8. Workflow improvements

Inspect the existing workflow and make evidence-based improvements so it can complete reliably in constrained environments:
- Separate fast targeted checks from comprehensive phase gates.
- Preserve complete test execution and failure visibility.
- Ensure QA catalogue and source-discovery reconciliation are reproducible.
- Produce machine-readable JSON plus human-readable Markdown reports.
- Retain test, lint, migration, and instrumentation evidence as CI artifacts.
- Make instrumentation requirements explicit rather than silently skipping them.
- Use compatible pinned toolchains and isolate upgrades.
- Avoid expensive full-suite runs after every tiny edit, but never omit the final comprehensive gates.
- Add timeouts and diagnostics that prevent hangs without converting timeouts into passes.
- Ensure CI summary steps execute even after earlier failures, while preserving the original failed status.

Do not add complexity without a demonstrated need. Do not alter product behavior merely to simplify CI.

## 9. Required durable outputs

Maintain and update:
- `docs/engineering/FULL_REPOSITORY_AUDIT_REPORT.md`
- `docs/engineering/FULL_REPOSITORY_AUDIT_FINDINGS.json`

The JSON must include:
- repository, branch, verified HEAD, timestamp, latest CI run and links;
- every historical finding B-001–B-017 with original context and current evidence-based status;
- every new finding with stable ID, severity P0–P3, confidence, exact file/function/line, evidence, reproduction, root cause, impact, fix, expected code shape, tests and verification;
- changes made and rationale;
- command/exit-code/test-count matrix;
- lint warning disposition;
- instrumentation status and device/API details where actually run;
- residual risks, external blockers, and next required action.

The Markdown report must include architecture/workflow context, historical reconciliation, detailed bug reports, repair summaries, test evidence, limitations, and residual risks. Preserve previous reports; link or incorporate them rather than deleting them.

## 10. Stop conditions — strict

Do not stop because:
- one build is green;
- the five known failures are fixed;
- all unit tests pass while instrumentation is unexecuted;
- a static scan reports no findings;
- a previous audit says a finding was fixed;
- the environment cannot run one category of tests;
- a report has been generated.

Continue until:
1. Every actionable finding is `VERIFIED_FIXED`, or
2. It is genuinely `BLOCKED_EXTERNAL` with exact evidence and the work that can proceed independently is complete, or
3. It is an `ACCEPTED_RISK` with explicit technical justification, impact, compensating controls, and a reason it cannot reasonably be fixed now.

Before declaring completion, perform a fresh final audit of the diff and all changed call sites. Verify no unintended changes to features, workflows, UI, schema v5, encryption, backup compatibility, app identity, or user data. Verify tests were not deleted or weakened. Verify all reported commands and counts match actual output.

## 11. Final response format

Return a concise but complete execution report:
- What was actually fixed, with file paths.
- What was added or changed in tests.
- Exact verification commands and results.
- What could not be executed and why.
- Remaining blockers/risks with exact next action.
- Current branch and commit.
- Links to the updated JSON and Markdown reports when available.

Do not end with “Would you like me to continue?” Continue autonomously. Do not claim perfection. State only what the evidence proves.

**Final command: Start now. Inspect the actual repository and attached historical records, then execute the work queue. Do not return merely a plan.**
