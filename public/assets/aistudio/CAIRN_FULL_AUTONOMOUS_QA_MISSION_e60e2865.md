# CAIRN — FULL AUTONOMOUS QA LAB & ANDROID EMULATOR MISSION
## Single execution contract for the repository agent

**Repository:** https://github.com/mobinis/Self-care-and-life-changing-v3  
**Target branch:** `main`  
**Backup:** The owner has already created a backup branch. Do not create another backup branch unless the repository agent discovers the stated backup is missing and must ask before proceeding.  
**Owner's environment:** Android phone only; no PC; repository managed through cloud tools; Google AI Studio free tier (approximately 4 GB RAM) and ChatGPT Free; prefer free resources.  
**Primary objective:** Make Cairn's QA system comprehensive, repeatable, evidence-driven and as autonomous as practical, so the owner is not forced to discover defects during everyday use.

---

# 1. EXECUTION AUTHORITY AND NON-NEGOTIABLE RULES

The owner explicitly authorizes work directly against **`main`**, because a backup branch already exists. Do not keep the work trapped on `qa/cloud-emulator-foundation`, and do not waste time asking the owner to create another branch.

1. Inspect the live repository and current `main` HEAD first. Treat GitHub's actual files as the source of truth, not previous AI summaries or claimed ZIP contents.
2. Work directly on `main`. If the connected environment has genuine GitHub write capability, commit and push the completed work to `main`. If it is an isolated workspace without write access, make the complete changes locally and produce one upload-ready ZIP with exact repository paths and a clear statement that nothing was pushed. Never pretend a push happened.
3. Do not delete, overwrite, or alter the owner's backup branch.
4. Do not silently discard existing work. Inspect the current workflow, test suites, scripts, Gradle configuration, CI, catalogue, documentation and repository status before editing.
5. Preserve existing functionality and compatible tests. Avoid broad refactors unrelated to QA.
6. Do not invent APIs, screens, features, test results, coverage percentages, repository files, emulator runs or commit SHAs.
7. Do not call static checks, YAML parsing, synthetic XML tests or code inspection “Android emulator tests.” Label each verification accurately.
8. Do not stop after a plan, audit report, workflow-trigger fix, documentation update, a handful of tests, or a ZIP containing only scaffolding. Implement the QA system and run all feasible checks in this execution.
9. Do not let the icon-picker crash or AI provider/model-list issue dominate the mission. Investigate and test them, but cover the entire product.
10. Keep all generated test data synthetic and disposable. Never expose real user data, secrets, tokens, diary entries, vault contents or credentials in logs/artifacts.
11. Make the workflow safe to run repeatedly. Use bounded timeouts, concurrency controls, cleanup and artifact-retention limits.
12. Do not make the owner perform manual feature-by-feature testing. The owner should only need to review the final report and perform unavoidable GitHub/cloud approval or upload actions.

**Important reality check:** No finite test suite can prove the absence of every possible bug. The goal is broad systematic coverage, high-value adversarial exploration, explicit uncovered areas, and continuous expansion based on evidence—not a dishonest claim of “all bugs found.”

---

# 2. FIRST: REPOSITORY RECONNAISSANCE AND BASELINE

Before changing files:

- Read repository instructions (`AGENTS.md`, skill files, contribution instructions and relevant docs).
- Record current `main` commit SHA, working-tree status, branch and remote configuration.
- Inspect the full repository tree, module boundaries and build tooling.
- Identify Android application modules, web modules, libraries, generated code and existing test infrastructure.
- Inspect Gradle wrapper/version, Android Gradle Plugin, Kotlin, Java toolchain, compile/target/min SDK, product flavors, build types and dependency repositories.
- Inspect every GitHub Actions workflow and reusable workflow.
- Inspect existing unit, instrumented, Robolectric, UI, integration, web and static tests. Count real test methods from source; do not rely on stale documentation.
- Inspect current test catalogue, quality docs, audit reports and known issue trackers.
- Inspect app navigation, screen registry, routes, feature flags, permissions, data stores, database entities/DAOs/migrations, workers, alarms, receivers, services, AI providers, network clients, import/export, backup/restore and security boundaries.
- Inspect the actual UI and source for icon selection and AI model discovery.
- Identify which tests can run in free GitHub-hosted runners and which require emulator/device services.
- Establish a baseline by running the checks supported by the current environment before editing. Capture failures separately from environment limitations.

Produce an internal feature inventory before designing new tests. A feature is not covered merely because a related class has a test.

## Baseline report fields

Record:
- Commit and branch.
- Modules and test frameworks discovered.
- Existing test method counts by source set and suite.
- Existing workflows and triggers.
- Existing emulator API levels and device profiles.
- Baseline command, exit code, duration and concise output.
- Environment blockers (JDK, Android SDK, network, quota, emulator/KVM, secrets).
- Known gaps and likely regressions.

---

# 3. BUILD A COMPLETE FEATURE AND BEHAVIOUR INVENTORY

Create a maintained machine-readable inventory and a readable matrix. Derive features from actual source, navigation, UI and app behaviour. Do not assume the list below is exhaustive.

At minimum, discover and map:

## 3.1 App shell and navigation
- Cold start, warm start, process recreation and return from background.
- Every top-level tab, screen, nested route, dialog, sheet, menu, settings page and deep link.
- Back navigation, repeated navigation, invalid routes, missing arguments and restored navigation state.
- Quick actions, shortcuts, widgets, notifications and external intents where present.
- Empty, loading, populated, error and offline states.

## 3.2 Every user-facing feature
For every screen and control:
- Default state and initial rendering.
- Valid, invalid, empty, minimum, maximum and unusually long inputs.
- Save, edit, cancel, delete, undo and repeated actions.
- Rapid taps, double taps, long presses, interrupted actions and rotation/recreation.
- Keyboard visibility, focus, text selection, scrolling and accessibility semantics.
- State persistence after navigation, process death and reboot where relevant.
- Dark/light theme, font scaling, screen sizes and orientation where supported.
- Permission granted, denied, permanently denied, revoked and changed in Settings.
- Offline, slow network, timeout, server error, malformed response and recovery.
- Cross-feature effects and interactions.

## 3.3 Planning, routines, time and alarms
Test scheduling, time blocks, recurrence, time zones, daylight-saving transitions where applicable, midnight/date boundaries, overlap, edits, cancellation, rescheduling, missed alarms, reboot, force-stop, exact-alarm permission changes, notification permission changes, Doze/battery restrictions and duplicate scheduling. Verify no unintended duplicate, lost or incorrectly merged records.

## 3.4 Data, persistence and recovery
- Every Room entity, DAO and repository.
- All schema migrations from supported historical versions.
- Fresh install, upgrade, downgrade handling and corrupt/partial database behaviour.
- DataStore/preferences, caches and device-protected storage.
- Atomic writes, backup/restore, import/export, interrupted writes and low-storage failures.
- Concurrent access, duplicate operations, transaction rollback and process death.
- Encryption, decryption, wrong credentials, tampering, key invalidation and unavailable Keystore.
- Recovery must be explicit and fail safely; never silently report corrupt data as empty or successfully deleted.

## 3.5 AI and provider integrations
Discover all implemented providers and provider modes from code/configuration. Test each independently:
- Provider discovery and availability.
- Model-list retrieval, parsing, filtering, deduplication and display.
- Empty lists, malformed payloads, pagination, provider errors, rate limits and timeouts.
- Provider/model switching, persistence and fallback.
- API-key validation and secure storage; redact secrets.
- Streaming and non-streaming responses, cancellation, retry and partial responses.
- Invalid model IDs, unavailable models, unsupported parameters and context limits.
- HTTP redirects, TLS failures, DNS failures, offline mode and hostile responses.
- Prompt/data boundaries and privacy exclusions.
- Ensure one provider's model list cannot accidentally replace or hide another provider's models.

Specifically investigate:
- The icon-picker crash: reproduce from actual code/UI, find root cause, add regression tests, verify cancel/select/reopen/rapid selection and unusual icon data.
- The AI model discovery issue: determine why only OpenRouter model names appear, trace provider registration and model-list UI state, add per-provider regression tests and verify the fix.

These are examples, not the full scope.

## 3.6 Security and privacy
- Authentication, PIN/biometric gates, lockout, unlock and reset paths.
- Secret storage, log redaction and accidental data leakage.
- URL validation, SSRF, redirect handling, unsafe schemes and local/private address handling.
- Export/import validation, archive traversal, tampering and malformed files.
- Backup integrity, encryption and recovery.
- Intent spoofing, deep-link validation, receiver/worker input validation.
- Ensure synthetic test fixtures never contain real user secrets.

## 3.7 Web companion
If the repository includes a web companion, test all routes and components, forms, state, persistence, responsive layout, accessibility, validation, network errors, API boundaries, lint, unit/component tests, build and browser-level flows where free infrastructure supports them.

## 3.8 Accessibility, compatibility and resilience
- TalkBack/accessibility labels and actions.
- Font scaling, contrast and touch target issues.
- Small and large screens, supported Android versions and API-specific behaviour.
- Locale, Unicode, right-to-left text and unusual date/time formats where supported.
- App lifecycle, low memory, background restrictions, process death and recovery.
- Battery saver, Doze, connectivity transitions and storage pressure.

For each discovered feature, create stable IDs, links to source, risk level, test levels, test scenarios, automation status and evidence. Mark uncovered or unautomatable cases honestly.

---

# 4. TESTING STRATEGY: LAYERS A–H

Build a pyramid with many fast deterministic tests and a meaningful set of real-device/emulator journeys. Avoid relying on UI automation for every assertion.

## Layer A — Static and structural checks
- Kotlin syntax/structural checks already present.
- Android Lint and relevant custom static checks.
- Detekt/ktlint only if compatible and beneficial; do not add expensive tools without reason.
- Web lint/type checks.
- Dependency and secret scanning using available free tools.
- Workflow/YAML syntax and configuration validation.
- Validate test catalogue IDs and ensure links point to real source/tests.
- Detect missing tests, duplicate IDs, dead test files and suspicious skipped/ignored tests.

## Layer B — Unit tests
Test pure logic, validation, state machines, date/time rules, scheduling decisions, AI parsing, security helpers, repositories and error mapping. Use boundary-value, property-based or fuzz-style tests where compatible with existing dependencies. Keep tests deterministic and isolate clocks, random values and dispatchers.

## Layer C — Database and storage integration
Use real Room in-memory or temporary databases where appropriate. Test DAOs, repositories, transactions, migrations, persistence, corruption handling, encryption boundaries, AtomicFile recovery, backup/restore and process-restart scenarios. Verify actual stored results, not only method calls.

## Layer D — Robolectric / Android framework tests
Use Robolectric for framework-dependent logic where it is already configured and reliable. Cover workers, receivers, intents, permission logic, notifications and lifecycle without pretending this replaces emulator validation.

## Layer E — Android instrumentation and UI
Run on a disposable cloud emulator. Exercise actual app screens, navigation, interactions, persistence, lifecycle and framework integrations. Use stable selectors/accessibility semantics and deterministic test fixtures. Avoid brittle coordinate-only taps unless no semantic alternative exists.

## Layer F — End-to-end journeys
Create realistic multi-feature journeys spanning multiple screens and data layers. Include successful journeys and intentionally interrupted/failed journeys. Examples:
- Fresh install → onboarding → create data → edit → navigate away → force-stop → relaunch → verify persistence.
- Create a plan → schedule a time block → trigger/inspect reminder → change permissions → verify safe recovery.
- Configure an AI provider → fetch models → select model → send synthetic request → cancel → switch provider → verify independent state.
- Create protected data → lock → unlock → wrong credential → recovery path → verify data integrity.
- Import/export → malformed archive → reject safely → restore valid archive.
- Rapid navigation and process recreation while writes are pending.
Build equivalent journeys for all major feature families discovered in the repository.

## Layer G — Adversarial, stress and fault injection
Intentionally try to break the app:
- Empty, null, malformed, oversized, Unicode and boundary inputs.
- Rapid/repeated/concurrent actions and duplicate events.
- Randomized sequences of valid UI actions with reproducible seeds.
- Network loss, latency, timeouts, HTTP errors, redirects and malformed responses.
- Permission revocation while work is pending.
- Process death, force-stop, reboot simulation where possible, background/foreground transitions.
- Storage full/partial write, corrupt files, interrupted migration and unavailable encryption keys.
- Clock/time-zone changes and date boundaries.
- Large datasets, repeated scrolling and long-running use.
- Cancellation during network, database and background work.
- Recovery after each injected fault.
All stress tests must be bounded, deterministic where possible and safe for disposable test data. Record random seeds and exact reproduction steps.

## Layer H — Regression and continuous verification
Every confirmed defect must become:
1. A reproducible test.
2. A root-cause note.
3. A fix with minimal scope.
4. A regression test that fails before the fix and passes after it.
5. A catalogue entry linked to the test and evidence.

Run relevant fast checks on each change and broader suites on main/scheduled runs. Do not disable failing tests merely to obtain green CI.

---

# 5. REAL ANDROID CLOUD EMULATOR LAB

Implement a reliable GitHub Actions emulator workflow compatible with the repository's actual Gradle and Android configuration.

## 5.1 Workflow behaviour
- Trigger on pushes to `main` affecting Android source, Gradle files, test files, scripts and relevant workflows.
- Trigger on pull requests targeting `main` with relevant paths.
- Retain manual `workflow_dispatch` with useful inputs only if supported.
- Include a scheduled run on the default branch. Use a valid cron and explain UTC timing.
- Use least-privilege permissions (`contents: read` unless more is demonstrably needed).
- Use concurrency cancellation for superseded runs.
- Set job and step timeouts.
- Use pinned/stable action versions compatible with the repository. Check current compatibility rather than blindly copying old versions.
- Do not expose secrets to forked pull requests.
- Upload test reports and failure evidence even when tests fail (`if: always()` where appropriate).
- Make workflow path filters complete enough not to miss relevant build/test changes.
- Do not use a trigger that only runs on the old QA branch when the target is now `main`.

## 5.2 Emulator configuration
Choose API levels based on min/target SDK and supported compatibility needs. At minimum:
- One primary API level aligned with current target/compile requirements.
- A lower supported API level for compatibility if affordable.
- A second emulator/device profile where practical.
- Use a disposable emulator with stable boot configuration and disabled animations.
- Set locale/time zone deterministically.
- Grant only test-required permissions.
- Capture emulator logs and useful diagnostics on failure.
- Avoid claiming emulator execution unless the action actually booted and ran tests.

## 5.3 Test commands
Derive exact tasks from Gradle modules and plugins. Likely tasks may include:
- `./gradlew test`
- `./gradlew :app:testDebugUnitTest`
- `./gradlew :app:lintDebug`
- `./gradlew :app:connectedDebugAndroidTest`
- Existing JaCoCo/report tasks
- Existing project-specific QA report task

Do not assume task names. Run `./gradlew tasks` or inspect plugins and use actual tasks. Ensure the wrapper is executable in CI. Use bounded workers if runner memory is constrained. Avoid downloading/installing duplicate SDK components unnecessarily.

## 5.4 Emulator test evidence
Collect:
- JUnit XML and HTML reports.
- Android test result XML and relevant screenshots if generated.
- Logcat on failures, with secrets and private content redacted.
- Emulator API, image, architecture and device profile.
- Git commit SHA and workflow run ID.
- Total discovered, executed, passed, failed, skipped and ignored tests.
- Duration and timeout/infrastructure status.
- Failure stack traces and links to artifacts.

Do not make a brittle gate requiring a hardcoded test count that will fail when the suite legitimately changes. Instead reconcile discovered tests and executed results, explain exclusions, and fail on unexplained missing execution, failures or errors. If a minimum count is useful, derive it from the verified current suite and update it intentionally.

---

# 6. TEST CATALOGUE AND COVERAGE INTELLIGENCE

Create or update a machine-readable catalogue (JSON) and human-readable guide.

Each test case should have:
- Stable unique ID.
- Feature/subsystem.
- Scenario and expected outcome.
- Risk/severity.
- Test layer (unit, integration, Robolectric, instrumentation, E2E, adversarial).
- Source file and test method.
- Preconditions/fixture.
- Automation status.
- Last verified commit/run where available.
- Known limitations.

Coverage must be multi-dimensional:
- Feature coverage: which discovered features have tests?
- Scenario coverage: normal, boundary, invalid, interruption, recovery.
- Layer coverage: unit, integration, emulator, E2E.
- Platform coverage: API/device/configuration.
- Risk coverage: high-risk paths and data-loss/security concerns.

Do not equate line coverage with feature coverage. Report line/branch coverage where JaCoCo supports it, but also report feature and scenario gaps. Avoid fabricated percentages.

Create a gap report sorted by risk. Explicitly list features that are untested, only manually covered, or blocked by infrastructure.

---

# 7. AUTONOMOUS QA AGENT AND SMALL MODEL DECISION

The owner suggested a built-in 1B/2B model. Evaluate the idea honestly.

Preferred initial design:
- Deterministic test runner and assertions are the authority.
- AI is an optional planner, scenario generator, log summarizer and failure-clustering assistant.
- Run AI analysis in cloud CI or an external free/low-cost environment when possible, not continuously on the owner's phone.
- Do not require a model download or consume Cairn's normal runtime RAM.
- Never allow generated AI code or test plans to execute with unrestricted repository credentials.
- Require validation and review of generated tests.
- Store prompts/results without real user data or secrets.

Only recommend bundling a small model if a measured proof-of-concept shows a meaningful benefit, acceptable RAM/storage/battery impact, Android compatibility, licensing clarity and offline value. Compare alternatives such as rule-based scenario generation, property-based tests, model-assisted offline report analysis and cloud AI. The QA system must still function if no AI model is available.

---

# 8. TEST FIXTURES, SAFETY AND CLEANUP

- Use synthetic users, synthetic diary/planning entries and fake API responses.
- Isolate databases, preferences, cache, files and device-protected storage using unique test namespaces.
- Clean up test state after each test and after suite failure.
- Never point destructive tests at production endpoints or real user data.
- Use loopback/mock HTTP servers for network tests.
- Use fake clocks and deterministic dispatchers where possible.
- Do not disable TLS/security validation in production code for test convenience.
- Avoid logging access tokens, API keys, diary content, vault data or authentication secrets.
- Use least-privilege GitHub tokens and no token in artifacts.
- Make destructive, long-running or stress tests explicitly opt-in or run only against disposable test state.
- Ensure parallel tests cannot corrupt shared fixtures or race on global state.

---

# 9. BUG TRIAGE AND AUTOMATIC REPORTING

Every failure should be classified as one of:
- Confirmed application defect.
- Test defect/flakiness.
- Environment/infrastructure failure.
- Dependency/build failure.
- Unknown pending reproduction.

For each confirmed or likely app defect, report:
- Unique bug ID.
- Affected feature and source.
- Severity and user impact.
- Exact reproduction steps.
- Expected versus actual behaviour.
- Device/API/configuration.
- Stack trace/log evidence with sensitive data redacted.
- Frequency/reproducibility.
- Suspected root cause, clearly labelled as hypothesis until verified.
- Regression test.
- Fix status and verification run.

Prioritise data loss/corruption, security/privacy, crashes, scheduling failures and silent incorrect results above cosmetic issues.

Generate:
- `CAIRN_QA_SUMMARY.md`
- `CAIRN_QA_RESULTS.json`
- `CAIRN_FEATURE_COVERAGE.md`
- `CAIRN_FEATURE_COVERAGE.json`
- `CAIRN_BUGS.md`
- `CAIRN_TEST_GAPS.md`
- JUnit/Gradle/Android reports and diagnostics

Use repository conventions and avoid duplicate competing reports if equivalent files already exist. Update existing reports rather than creating confusing parallel versions.

---

# 10. PERFORMANCE, STABILITY AND LIMITS

Test bounded performance and stability:
- Cold/warm launch where measurable.
- Navigation and screen rendering.
- Large but realistic datasets.
- Repeated create/edit/delete cycles.
- Long-running worker/scheduling behaviour.
- Memory-sensitive paths and leak indicators where supported.
- Network retries and cancellation.
- Battery/background constraints where emulator permits.
- Database growth and query performance.
- Repeated lifecycle changes.

Set thresholds only when they are measured and meaningful for the runner/device. Report measurements and variance. Do not invent universal thresholds or make CI flaky with unrealistic timing gates.

---

# 11. REQUIRED IMPLEMENTATION DELIVERABLES

Implement actual code and configuration, not just documentation. Reuse and improve existing infrastructure.

Expected deliverables, adjusted to real repository structure:

1. Correct GitHub Actions workflows for main-branch static/unit/integration checks and cloud Android emulator tests.
2. Broad Android instrumentation suites covering actual app flows and framework behaviour.
3. Expanded unit and integration tests for important business logic, persistence, security and provider behaviour.
4. Web test improvements where gaps are found.
5. Reusable deterministic test fixtures, fake clocks, fake providers and loopback server helpers.
6. Test catalogue and feature coverage/gap reports.
7. JUnit/Gradle/Android report aggregation and evidence upload.
8. Failure diagnostics and redaction.
9. Regression tests for defects discovered during the mission.
10. Clear QA documentation and owner operation guide.
11. One consolidated delivery ZIP if remote write access is unavailable.

Do not create empty placeholder tests or tests that only assert `true`. Every test must make a meaningful assertion about real behaviour.

---

# 12. VALIDATION PLAN — RUN IN THIS ORDER

Run the feasible checks and record the exact command and result:

1. Repository status and diff sanity.
2. Workflow/YAML parsing.
3. Python/script syntax and script unit/smoke tests.
4. Kotlin syntax and repository-specific static checks.
5. Web lint, type-check, tests and production build.
6. Android Gradle configuration and task discovery.
7. Android unit tests.
8. Robolectric/integration suites.
9. Android Lint.
10. JaCoCo reports, if configured.
11. Instrumentation tests on the real cloud emulator.
12. End-to-end journeys.
13. Adversarial/fault-injection suites.
14. Test report reconciliation and artifact validation.
15. Secret scan and final changed-file audit.

For each command report:
- Exact command.
- Exit code.
- Passed/failed/skipped counts when available.
- Duration when available.
- Relevant output/artifact.
- Whether it ran locally, in CI, or on an emulator.

If a command cannot run, state exactly why and what remains pending. Do not mark it passed.

---

# 13. GIT AND DELIVERY RULES

The target is `main`, because the owner has already made a backup branch.

If GitHub write access is genuinely available:
- Verify the current `main` HEAD.
- Make the QA implementation on `main`.
- Commit only intended QA/test/configuration and necessary verified bug-fix files.
- Push to `main`.
- Verify the remote `main` SHA and changed-file list after push.
- Report the exact commit SHA and CI run URLs/results.
- Do not claim the emulator passed until the corresponding workflow run completed successfully.

If GitHub write access is not available:
- Keep the complete changes in the isolated workspace.
- Produce one ZIP preserving exact repository-relative paths.
- Include a README with exact branch, upload/patch instructions and changed-file list.
- Include a unified diff against the exact base commit.
- Include validation results and limitations.
- Verify ZIP integrity and contents.
- State plainly that GitHub was not changed and give the base commit SHA.
- Do not split the delivery into multiple confusing archives unless technically unavoidable.

Do not ask the owner to manually recreate directories or edit code. The owner operates from Android. Prefer one artifact and clear minimal actions.

---

# 14. FINAL RESPONSE FORMAT

At completion, give a concise but complete report with:

## A. Repository state
- Branch, before/after commit SHA, whether remote was changed.

## B. Implemented work
- Actual files changed, grouped by workflow, tests, scripts, docs and verified app fixes.
- Number of meaningful test methods added, with source-based counts.

## C. Real test results
A table with each layer, exact run status, passed/failed/skipped counts, and whether it ran on a cloud emulator.

## D. Coverage
- Features discovered.
- Features with automated coverage.
- Scenario/layer gaps.
- High-risk untested areas.
- Do not invent percentages.

## E. Bugs
- Confirmed bugs, severity, evidence and fix/regression status.
- Separate test/infrastructure failures from app defects.

## F. Artifacts
- Report and ZIP links or GitHub Actions artifact/run links.
- Exact changed-file list and commit SHA.

## G. Remaining work
- Anything blocked, not run, flaky or needing real-device verification.

## H. Owner action
Give only the minimum unavoidable next action. Do not send the owner into manual testing.

---

# 15. DEFINITION OF DONE

This mission is not complete merely because a workflow exists or a small number of tests pass.

It is complete only when:
- The actual repository has been inspected.
- A source-derived feature inventory exists.
- The QA branch/history ambiguity is resolved in favour of the authorized `main` target.
- Static, unit, integration and web checks are implemented and run where possible.
- Android emulator instrumentation runs in cloud CI, or is clearly marked blocked with a working workflow ready to run.
- Major user journeys and high-risk subsystems have meaningful automated tests.
- Adversarial and recovery scenarios are included.
- Failures produce actionable, redacted evidence.
- Confirmed bugs gain regression tests.
- Feature and scenario gaps are visible.
- All claims are backed by actual logs, reports or GitHub run evidence.
- One clear final delivery is provided.

**Begin now. Do not respond with only a plan. Inspect the repository, implement the work, validate it, and deliver the complete result in this execution.**
