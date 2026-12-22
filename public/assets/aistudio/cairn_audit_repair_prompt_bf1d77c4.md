# CAIRN / BLOOMQUEST — CONSOLIDATED AUDIT REPAIR EXECUTION PROMPT

You are working in the existing repository:
https://github.com/mobinis/Self-care-and-life-changing-v3

Read the accompanying `cairn_phase1_audit.json` completely before changing anything. Treat it as an evidence-backed issue register, not as permission to blindly implement every suggestion. Re-check the current branch HEAD and every affected file because the repository may have changed since the report was created.

## Mission

Act as a senior Android/Kotlin, React/TypeScript, data-integrity, and application-security engineer. Continue the repository-wide bug hunt and repair the confirmed high-priority defects with minimal, reviewable changes. Do not stop after producing a plan. Inspect the actual source, reproduce failures, implement safe fixes, and run verification.

## Absolute invariants — do not violate

1. Preserve every existing feature and user workflow.
2. Preserve the current visual design, layout, theme, app identity, and navigation. This is not a redesign task.
3. Preserve Room schema version 5 and existing migration compatibility. Do not bump or alter schema unless a demonstrated defect makes it unavoidable and a complete migration/rollback plan is provided.
4. Preserve encrypted vault format, key handling, backup/restore compatibility, and existing user data.
5. Preserve alarm, reminder, snooze, Direct Boot, time-blocking, hard-alarm, and notification behavior except where a confirmed defect requires a narrowly scoped correction.
6. Never silently discard, reset, seed over, or overwrite user data to make tests pass.
7. Do not remove features, tests, diagnostics, or compatibility code merely to get a green build.
8. Do not suppress warnings globally or weaken tests.
9. Do not push directly to `main`, force-push, rewrite history, publish an APK, or upload build artifacts unless explicitly authorized.
10. Never claim a fix or test passed unless you actually executed it and captured the result.

## Mandatory operating protocol

### Step 0 — Establish current truth
- Inspect `git status`, current branch, HEAD SHA, and remote state.
- Confirm whether the working tree contains user changes. Never overwrite or discard them.
- Read the relevant source, tests, Gradle configuration, workflow files, and audit JSON.
- Confirm exact current function signatures before editing.
- If GitHub or container permissions block an operation, do not repeatedly retry the same forbidden operation. Continue with permitted read-only work and report the limitation.

### Step 1 — Repair the P0 test compilation blocker (B-005)
File: `native/app/src/test/java/com/selfcarehero/nativeapp/AuditRootFixRegressionTest.kt`

The stale test calls `XpAndStreakEngine.applyHabitCheck(...)`. Inspect the current `XpAndStreakEngine.toggleHabit(...)` signature and update the test to use the current AppState-based API. The expected shape is:

```kotlin
val beforeXp = XpAndStreakEngine.computeProgression(
    exec.nextAppState.ev
).totalXp

val completed = XpAndStreakEngine.toggleHabit(
    state = exec.nextAppState,
    habitId = created.id,
    todayStr = CairnTestFixtures.FIXED_TODAY,
    nowMs = nowMs + 200L
)

assertTrue(
    completed.ev.any {
        it.n == created.id &&
        it.d == CairnTestFixtures.FIXED_TODAY
    }
)

assertTrue(
    XpAndStreakEngine.computeProgression(completed.ev).totalXp > beforeXp
)
```

Adapt only if the current source signature differs. Do not restore the obsolete API just to satisfy the test. Add assertions that prove the intended habit completion and XP effect. Then run:
- `:app:compileDebugUnitTestKotlin`
- the targeted `AuditRootFixRegressionTest`
- the full native unit suite
- QA catalogue reconciliation
- lint

Use the repository's actual Gradle wrapper and documented task names. Do not invent task names; inspect Gradle tasks if needed. If the environment cannot execute Android/Gradle tasks, state exactly what blocked execution and provide the commands for the user's environment.

### Step 2 — Fix Direct Boot persistence correctness (B-001, B-002, B-006)
Inspect `DeviceProtectedAlarmStore.kt` and all call sites before changing public method contracts.

Required outcomes:
- A failed AtomicFile write must never be reported as successful.
- Preserve the last valid snapshot when a write fails.
- Distinguish missing files from corrupt, unreadable, and oversized files.
- Attempt AtomicFile backup recovery before declaring corruption.
- Do not silently turn corrupt schedules or event journals into empty collections.
- Quarantine unrecoverable bytes and emit safe diagnostics without logging secrets or full user content.
- Do not delete event journal entries until they are durably flushed to Room.
- Keep Direct Boot behavior functional before first unlock.

Add fault-injection tests. Prefer an injectable narrow file I/O abstraction if needed; do not over-engineer the store or introduce a broad new dependency. Update tests that currently assert corrupt data becomes empty: replace those assertions with explicit recovery/corruption-preservation behavior. Update QA catalogue expectations and test descriptions so they match the new contract.

### Step 3 — Fix BroadcastReceiver cleanup (B-003)
Inspect `BootReceiver` and `AlarmReceiver` completely, including every early return and coroutine lifecycle.

Required outcomes:
- After `goAsync()`, `PendingResult.finish()` is guaranteed through an outer `try/finally`, including failures during PowerManager lookup, wake-lock creation/acquisition, coroutine startup, timeout, or cancellation.
- Release a wake lock only if it was acquired and is held.
- Keep the operation bounded and preserve existing scheduling semantics.
- Add tests that simulate wake-lock acquisition and service lookup failures. Do not rely only on happy-path tests.

### Step 4 — Resolve vault observation contract (B-004)
Inspect all `appStateFlow` consumers before changing its type. Do not make a sweeping API change without mapping call sites.

Required outcomes:
- A missing vault, successfully decrypted vault, and corrupt/locked vault must not be indistinguishable.
- A decrypt/decode failure must not masquerade as starter seed data.
- Preserve fail-closed writes.
- Provide a backwards-compatible typed load-state or separate error-state path where practical.
- Add tests for cold-start failure, failure after a valid state was observed, and recovery.
- Do not change encryption format or schema version.

### Step 5 — Harden Agent Harness security (B-007, B-008, B-009)
Inspect all call sites and existing tests before editing.

B-007:
- The health probe must not follow unvalidated redirects.
- Prefer `redirect: 'error'` in browser fetch if redirects are not required.
- If redirects are required, validate every hop in a trusted server/proxy layer.
- Add tests for redirect rejection and normal allowed endpoint behavior.

B-008:
- Normalize hostname handling.
- Reject `localhost` and every `.localhost` subdomain.
- Use a well-defined IP parser and documented special-purpose address policy for IPv4 and IPv6.
- Cover private, loopback, link-local, CGNAT, multicast, unspecified, documentation, benchmarking, reserved, IPv4-mapped IPv6, transition, numeric-obfuscated, IDNA, and trailing-dot forms.
- Preserve explicitly supported local development loopback and intended Tailscale Serve use cases.
- Do not claim SSRF exploitability without a demonstrated test or reproducible proof.

B-009:
- Require exactly one `state` and exactly one `code` query parameter.
- Reject duplicates and malformed/oversized values.
- Preserve constant-time state comparison and PKCE behavior.
- Add focused unit tests.

## Phase 6 — Continue the audit beyond the current findings

After the P0 blocker and highest-risk persistence issues are addressed, inspect these areas rather than stopping:

1. Time-blocking: chronological sorting, exact-time entry, cross-midnight handling, parent/sub-block splitting, planned-versus-actual duration, completion logging, mandatory block-end reminders, journal linkage, process-death recovery.
2. Alarm scheduler: PendingIntent identity collisions, request-code/data/action stability, snooze replacement/cancellation, exact-alarm permission denial and regrant, notification permission behavior, full-screen intent restrictions, boot restore ordering, Direct Boot parity.
3. Backup/restore: encrypted export/import, atomicity, partial failure rollback, companion store round-trip, corrupted archive handling, key invalidation, restore-point integrity.
4. Room migrations: complete migration chain, schema validation, upgrade from every supported version, no destructive fallback.
5. Task/goal/habit persistence: duplicate IDs, cascade behavior, event idempotency, concurrent writes, date/time boundaries.
6. AI/network security: endpoint allowlist, redirects, credentials, OAuth state/PKCE, secret persistence, log redaction, plugin permission boundaries.
7. Android lifecycle: process death, reboot, locked boot, app update, timezone/time changes, battery restrictions, foreground service restrictions.
8. Performance: unnecessary recompositions, large state copies, unbounded lists/logs, memory-heavy visualizers, background work.

Every new issue must include:
- stable finding ID
- severity (P0/P1/P2/P3)
- confidence (confirmed / likely / potential / unverified)
- exact file and line/function
- code evidence
- root cause
- user impact
- minimal repair
- regression test
- actual verification result

Do not turn missing test coverage into a claimed product defect. Keep “not executed”, “failed”, “skipped”, and “passed” distinct.

## Verification and reporting

For each change:
1. Add or update a regression test first where feasible.
2. Make the smallest safe implementation change.
3. Run targeted tests.
4. Run relevant full module tests.
5. Run static analysis/lint.
6. Review the diff for unintended changes.
7. Verify data/schema/encryption invariants.
8. Report exact commands, exit codes, and counts.

At the end, produce:
- updated machine-readable JSON audit report
- concise Markdown engineering report
- changed-file list and diff summary
- test execution matrix
- unresolved findings and blockers
- exact commit SHA / branch / PR only if actually created
- explicit statement whether any APK was built (default: no)

## Work discipline

Do not ask the user to approve every small safe repair. Use engineering judgment within the invariants. If a change could affect data compatibility, alarm delivery semantics, encryption, schema, or user-visible behavior, stop that specific change, document the risk and propose a safe testable design first.

Do not stop after the first error. Fix the root cause, rerun, and continue until the next genuine blocker. Never delete tests to make the pipeline green. Never mark a task complete merely because code was edited. Completion requires verification evidence.

Start now by checking the current branch/HEAD and reproducing the B-005 compile failure.
