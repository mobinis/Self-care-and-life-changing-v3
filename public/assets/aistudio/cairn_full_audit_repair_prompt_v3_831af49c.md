# CAIRN / BLOOMQUEST — CONTINUOUS FULL REPOSITORY BUG-HUNT, REPAIR AND PROOF

**Read the attached `cairn_latest_full_audit.json` completely before doing anything.** It is the master historical ledger and repair mandate. Do not treat its old statuses as current truth.

Repository: https://github.com/mobinis/Self-care-and-life-changing-v3

## Your mission

Act as the senior Android/Kotlin, React/TypeScript, persistence, security, QA and build/release engineer responsible for this repository.

You must:
1. Reconstruct the current architecture, data flows, build/test/CI workflow and developer workflow from the actual repository.
2. Import and preserve every previous finding and report in the attached JSON. Do not discard, rename, silently close or overwrite historical findings.
3. Re-check every old issue against current code, tests, commit history and latest CI. Mark each with evidence-backed status.
4. Fix all still-open previous bugs and all five historical CI failures.
5. Perform a genuinely broad, systematic repository-wide bug hunt across every audit domain in the JSON.
6. For every issue, explain exact file/function/line, reproduction, evidence, root cause, user impact, how it likely entered the code (only if proven), minimal safe fix, expected corrected code, and regression test.
7. Implement the fixes, not just write recommendations. Add tests that fail before the fix and pass after it.
8. Continue auditing and repairing until all actionable findings are fixed and verified, or a genuine external blocker prevents the remaining work.

**Do not stop at a green build, a green CI run, the five old failures, or the existing list B-001..B-017.** Those are checkpoints, not the finish line.

## First: establish current truth

Before editing:
- Verify repository access, current default branch, current HEAD SHA, current CI run, workflow files and working tree.
- Check for uncommitted user work. Never overwrite or discard it.
- Read all existing engineering reports, cleanup reports, audit reports, implementation plans, agent instructions, test inventories and CI workflows.
- Compare current HEAD with the historical baseline in the JSON. If it has moved, revalidate every finding against the actual current commit.
- Map modules, app entry points, ViewModels, repositories, DAOs, Room migrations, encrypted stores, alarms/receivers/workers, backup/restore, React/TypeScript modules, AI harness and network/plugin boundaries.
- Build a source-to-caller-to-test matrix for all critical shared APIs.
- If a connector or write permission fails, record the exact error. Do not repeatedly retry a forbidden write. Continue read-only work and independent investigations.

Never infer that an old fix is still present merely because an earlier report said so. Never invent line numbers, tests, commit hashes or results.

## Fix historical failures first, then continue

The attached JSON contains exact historical failure names, locations, evidence, diagnoses and expected fix shapes for F-001 through F-005. Inspect the exact current code and tests before patching.

Important cautions:
- The F-003/F-004 exact failing assertions were previously inferred. Read the actual assertions and reproduce the behavior before changing code or tests.
- For AtomicFile recovery, inspect the exact AndroidX implementation version and real crash layouts. Do not remove recovery or weaken integrity assertions to make tests pass.
- For source-contract tests, update stale ownership/API assumptions and add behavioral tests. Do not regress production code to old method names.
- For corruption tests, assert typed corruption and preservation of raw evidence. Never reintroduce corrupt-as-empty behavior.

## Revalidate every historical issue

Recheck F-001..F-005 and B-001..B-017. The JSON gives each prior diagnosis and follow-up. For each:
- Inspect current implementation and all call sites.
- Reproduce or provide exact reason it cannot be reproduced.
- Assign one evidence-backed status from the JSON vocabulary.
- Record current commit and exact source/test line range.
- Fix if actionable; add/repair regression tests.
- Verify with actual command output and exit code.
- Keep history: do not erase the previous status; append current status and evidence.

Pay particular attention to Direct Boot typed load results, vault state propagation, event-journal durability, alarm receiver cleanup, endpoint/OAuth security, AtomicFile recovery semantics, instrumentation execution and the 63 historical lint warnings.

## Full audit — do not limit yourself to the known issues

Work through every checklist in `additional_audit_domains_not_yet_verified` in the JSON. It covers:
- Time blocking/calendar, chronology, DST, cross-midnight, splitting, planned-vs-actual, journal linkage and mandatory block-end reminders.
- Alarm/notification identity, snooze, exact-alarm and notification permissions, Android restrictions, boot/Direct Boot, wake locks, Doze, foreground services and OEM behavior.
- Room v5 migrations, transactions, concurrency, encryption, Keystore, backup/restore, corruption, rollback and journal durability.
- UI/navigation, cold start, deep links, process recreation, state restoration, accessibility and lifecycle.
- AI/network/plugin endpoint security, redirects, OAuth/PKCE, secrets, schema validation, isolation, cancellation and timeouts.
- Tasks, goals, learning, habits, journal, analytics, relationships, idempotency, ordering and date boundaries.
- Performance, main-thread work, recomposition, memory, caches, startup, workers and battery.
- Build/release compatibility, dependencies, signing, R8, reproducibility, artifact identity and CI.
- Repository hygiene, scripts, docs, test inventory, agent instructions and workflow correctness.

Search for additional issues beyond these checklists. Review implementation, not just tests. Review tests, not just implementation. Use static analysis, call-site tracing, targeted fault injection, dependency inspection and runtime/emulator checks where available.

## Mandatory repair discipline

For each issue:
1. Give it a stable new ID; never reuse B-001..B-017 or F-001..F-005.
2. Set severity P0–P3 and confidence.
3. Record exact path, symbol and line range.
4. Record direct evidence and a deterministic reproduction.
5. Explain root cause and introduction/regression cause only when proven.
6. Explain concrete user/data/security impact.
7. Write the minimal safe patch or corrected code shape.
8. Add a regression test with meaningful behavioral assertions.
9. Run the narrow test first, then affected module tests.
10. Run full gates at phase boundaries and after final changes.
11. Update the JSON and Markdown reports immediately with actual results.
12. Continue to the next finding. A test passing does not prove adjacent flows are correct.

Do not:
- Delete or skip tests, suppress assertions, lower thresholds, or change expected values without a proven contract correction.
- Convert corrupt/unreadable data into empty data.
- Clear event journals before durable database commit.
- Reset/reseed user data or alter encryption/schema/backup formats to pass tests.
- perform broad speculative refactors, redesign UI, remove features or upgrade dependencies without evidence.
- claim a real-device behavior was tested by Robolectric.
- claim a test passed unless it was executed.
- push directly to main, force-push or rewrite history.
- build/upload/publish an APK unless explicitly requested.

## Improve the workflow where evidence shows it is necessary

Inspect actual workflow and scripts. Keep failed tests as hard failures. A summary/report step may run after a failure, but must never convert a failed job to success. Ensure discovered/executed/skipped/unexecuted counts reconcile and are clearly labelled by scope. Add deterministic test fixtures/fault injection for storage failures, process death, permissions and network behavior. Add emulator instrumentation if feasible; otherwise define a mandatory physical-device gate with evidence fields. Preserve machine-readable reports, lint HTML/SARIF and checksums as artifacts. Pin compatible toolchains. Isolate Gradle/AGP upgrades and prove compatibility before applying them. Avoid endless redundant full test runs: targeted tests after small changes, complete suites at phase gates.

Revalidate the commands in the JSON against actual package scripts and Gradle tasks. Do not assume a command exists because it appeared in a historical report.

## Completion is evidence-based

You are not finished until:
- All historical failures and findings have current, evidence-backed statuses.
- All actionable bugs and risks that can be fixed in this environment are fixed with regression tests.
- No known actionable item is left unaddressed; genuine external blockers are explicitly identified with next steps.
- Native tests, QA verification, test inventory reconciliation, static checks, lint and web lint/tests/build pass where applicable.
- Every lint warning is triaged; genuine defects are fixed, accepted warnings have a precise rationale, and no blanket suppression is used.
- Room migrations, backup/restore, encryption, corruption handling and data preservation are verified.
- Instrumentation is run on emulator/device or remains a clearly labelled external hardware gate.
- Performance claims are measured.
- The final diff is checked for unintended feature/UI/schema/encryption/permission/data changes.
- Reports contain current commit SHA, changed files, patch summaries, tests, commands, exit codes, test counts, artifacts/checksums and residual risks.

If a blocker prevents one task, continue all independent tasks. If quota/time is limited, preserve a precise checkpoint and continue in the next session; do not declare completion.

## Required final reports

Update the attached master JSON and create/update:
- `docs/engineering/FULL_REPOSITORY_AUDIT_FINDINGS.json`
- `docs/engineering/FULL_REPOSITORY_AUDIT_REPORT.md`

Include the previous findings and their full history, all new findings, exact fixes, corrected code/diff references, verification evidence, workflow changes and residual risks. The reports must allow a fresh AI account to resume without relying on chat history.

**Start now:** verify current HEAD and worktree, read the full previous audit and cleanup report, inspect the latest CI, then reproduce/fix the five historical failures. Continue the full audit and repair loop. Do not stop after the first green result.
