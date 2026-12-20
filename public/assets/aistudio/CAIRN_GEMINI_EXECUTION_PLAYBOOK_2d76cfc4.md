# CAIRN — COMPLETE AUTONOMOUS QUALITY ENGINEERING & ANDROID EMULATOR LAB
## Execution specification for Gemini / Google AI Studio

**Target repository:** `https://github.com/mobinis/Self-care-and-life-changing-v3`  
**Target branch:** `main`  
**Authority:** The repository owner has already made a backup branch and explicitly authorizes this work to be applied directly to `main`. Do not create another branch, do not stop to ask for permission to edit, and do not spend the session producing another plan.  
**Primary outcome:** Build, integrate, execute, and document a durable QA system that discovers and tests the real application—not a pretend test suite or a collection of unexecuted scripts.

---

# 0. NON-NEGOTIABLE EXECUTION RULES

1. **Inspect before changing.** Fetch and inspect the live repository and current `main`. Do not assume old reports, ZIPs, branches, patches, test counts, or previous agent claims describe the current code.
2. **Work on `main`.** If you have authenticated GitHub write access, make changes directly on `main` and push them. If you do not, work in the current workspace against a clean checkout of `main`, then produce one complete ZIP containing every changed/new repository file and a concise upload/commit instruction. Never pretend you pushed.
3. **Do the work, not just describe it.** Do not return a plan as the deliverable. Inspect, implement, run what is possible, diagnose, fix, rerun, and package evidence.
4. **Never fake test execution.** A test is “passed” only when its command actually ran and exited successfully. A workflow file existing is not proof that GitHub Actions ran. An emulator test is not “passed” unless an emulator actually booted and the test ran on it.
5. **Keep the existing architecture.** Read the project structure, Gradle configuration, manifests, source sets, dependency versions, CI, and existing tests. Extend the current conventions. Do not replace the build system or introduce a second testing architecture without a clear, documented reason.
6. **No destructive test data.** Tests must use isolated synthetic data, dedicated test databases/preferences/files, disposable accounts or fakes, and reliable cleanup. Never use real user data or real credentials.
7. **Fix root causes.** Do not hide failures with broad exception swallowing, disabled tests, relaxed assertions, arbitrary sleeps, flaky retries, or ignored errors.
8. **Preserve working features.** Make the smallest safe production changes. Add regression tests for every confirmed defect.
9. **Evidence over confidence.** Record exact commands, environment, timestamps, exit codes, test counts, skipped tests, emulator/API versions, and artifact paths. Mark unknown/unavailable honestly.
10. **No scope tunnel vision.** Previously reported examples (icon picker crash and incomplete AI-provider model lists) must be checked, but the whole app must be inventoried and tested. Do not let these two issues consume the whole project.
11. **Resource-aware.** Assume the development workspace may have limited RAM/CPU/disk and may not include Android SDK, emulator, or KVM. Use GitHub-hosted runners for actual emulator execution when local execution is unavailable. Do not repeatedly attempt impossible local emulator boots.
12. **Do not stop after the first red test.** Classify failures, fix project-caused issues, rerun affected suites, then run the broad regression set. Preserve external/environment failures as explicit blockers with evidence.
13. **No unsupported guarantees.** A finite QA system cannot prove the absence of all bugs. State tested coverage and known gaps.
14. **Keep user workload minimal.** Prefer one integrated change set and one ZIP if direct push is unavailable. Do not ask the owner to manually create dozens of nested files.
15. **Do not commit secrets, signing keys, real API keys, private logs, user databases, or generated build junk.**

---

# 1. DEFINE THE END STATE BEFORE IMPLEMENTING

The finished repository should contain a maintainable QA system with these capabilities:

- A discoverable inventory of app features, screens, navigation routes, user actions, permissions, background work, data stores, external integrations, and important state transitions.
- A traceable matrix mapping each feature and risk to test cases and execution layers.
- Fast deterministic tests for business logic and edge cases.
- Database, repository, serialization, migration, and persistence tests.
- Android component and UI tests that run on real Android emulators in CI.
- End-to-end user journeys across multiple features.
- Fault injection for network, process death, lifecycle, permissions, storage pressure, invalid data, provider errors, and concurrency.
- Regression tests for every confirmed bug.
- Automated logs, screenshots, test reports, coverage reports, and failure bundles.
- GitHub Actions workflows that run on relevant pushes/PRs and on a scheduled cadence.
- A concise human-readable dashboard/report explaining what ran, what failed, what was fixed, what was skipped, and why.
- A documented way to run the same suites locally and in CI.
- Stable test fixtures and cleanup so repeated runs do not contaminate one another.

**Definition of done:** The system is implemented in the actual repository, project-caused failures have been fixed where safely possible, the available tests have been run, Android emulator execution is configured and actually attempted in CI if access permits, and a truthful evidence report is delivered.

---

# 2. PHASE A — REPOSITORY RECONNAISSANCE (DO NOT SKIP)

## 2.1 Establish the actual source of truth

Run and record:

```bash
git status --short --branch
git remote -v
git branch --show-current
git log -8 --oneline --decorate
git rev-parse HEAD
git diff --stat
```

Then fetch the remote if credentials/network permit:

```bash
git fetch origin --prune
git status
git log -5 --oneline origin/main
```

Confirm:
- The checked-out source is the latest intended `main`.
- Whether the workspace has pre-existing uncommitted user changes.
- Whether the remote is writable.
- Whether the workspace is a complete clone or a partial export.
- Whether existing QA work is already present.

Do not overwrite pre-existing user work. If the workspace is not clean, inspect and preserve those changes. Do not reset hard, clean, force-push, rebase destructively, or discard files.

## 2.2 Map the project

Inspect at minimum:

```text
README and project documentation
settings.gradle / settings.gradle.kts
root and module build.gradle files
gradle/libs.versions.toml (if present)
gradle wrapper and properties
AndroidManifest.xml in every module/source set
src/main, src/test, src/androidTest
all app modules and library modules
.github/workflows
existing scripts
database entities, DAOs, migrations
repositories and data sources
navigation graph/routes
ViewModels/state holders
services, receivers, workers, alarms
AI/provider adapters and model discovery
web companion/backend code, if present
security and URL handling
existing tests, test fixtures, mock servers and fakes
```

Use search tools such as `rg`, `find`, Gradle task listing, and IDE/project inspection. Do not rely on filenames alone: follow call chains from UI event to ViewModel/use case/repository/database/network and back.

## 2.3 Discover the build and test environment

Record:
- JDK version required and available.
- Gradle wrapper version.
- Android Gradle Plugin version.
- compileSdk, targetSdk, minSdk.
- Kotlin and Compose versions if used.
- Available Android SDK packages and licenses.
- Whether `adb`, emulator, KVM, Docker, and network access exist.
- Available RAM, CPU and disk.
- Existing CI runner type and limits.
- Whether GitHub Actions is enabled and whether this agent can inspect runs.

Run safe discovery commands, for example:

```bash
java -version
./gradlew --version
./gradlew tasks --all
adb version
adb devices -l
emulator -list-avds
```

Commands may be unavailable. Record that; do not manufacture output.

## 2.4 Establish a baseline before fixes

Run the current build and tests before making changes, within available resources:

```bash
./gradlew test
./gradlew lint
./gradlew assembleDebug
```

Discover exact project task names first. If the above task names are not valid for this project, use the correct module-qualified tasks. Capture:
- command,
- start/end time,
- exit code,
- test totals,
- failing tests,
- warnings,
- generated report paths,
- environmental blockers.

Do not “fix” baseline failures by deleting tests. Save the baseline report so improvements can be compared.

## 2.5 Create a feature inventory from code, not imagination

Create `docs/quality/FEATURE_INVENTORY.md`.

For every discovered feature record:

| Field | Required content |
|---|---|
| Feature ID | Stable ID such as FEAT-001 |
| Feature name | User-visible name |
| Entry point | Screen, route, notification, widget, deep link, API |
| User actions | Tap, type, save, cancel, reorder, delete, etc. |
| State | Empty, loading, success, error, offline, restored |
| Data | Entities, preferences, files, remote records |
| Dependencies | Services, providers, permissions, OS APIs |
| Risk | Critical/high/medium/low and reason |
| Existing tests | Exact test files/names |
| Gaps | Missing scenarios |
| Planned tests | IDs in test matrix |

Inventory all features found. Include hidden or non-screen behaviour such as startup, backup/restore, migrations, notification actions, receivers, scheduled jobs, import/export, AI settings, provider model discovery, web routes and deep links.

Do not claim “all features” until you have searched the complete repository and reconciled source modules with the inventory.

---

# 3. PHASE B — TEST STRATEGY AND COVERAGE MODEL

## 3.1 Use the right test layer for each risk

Do not test everything through slow UI automation. Put each assertion at the cheapest reliable layer and retain a smaller set of true end-to-end tests.

| Layer | Purpose | Typical location | Run cadence |
|---|---|---|---|
| Static checks | Formatting, lint, dependency/security checks, forbidden patterns | Gradle / scripts | Every PR/push |
| Unit | Pure logic, validation, state transitions, calculations | `src/test` | Every PR/push |
| Repository/data | Mapping, caching, retries, errors, persistence contracts | `src/test` or integration source set | Every PR/push |
| Database | DAOs, transactions, constraints, migrations, reopen/restart | `src/androidTest` or supported JVM DB tests | PR + nightly |
| Robolectric | Android-dependent code without booting emulator, only if compatible | `src/test` | PR |
| Instrumentation | Real framework APIs, services, receivers, permissions, storage | `src/androidTest` | Emulator CI |
| UI/E2E | Real user journeys and accessibility-facing behaviour | Android test source set | PR smoke + nightly full |
| Stress/chaos | Repetition, concurrency, failure/recovery, resource pressure | Dedicated suites | Nightly |
| Manual exploratory | Human-only or unsupported hardware checks | documented checklist | Release candidate |

Pick libraries compatible with the current dependency versions. Do not add a large dependency solely because it is fashionable. If the project already uses JUnit, MockK/Mockito, Compose UI test, Espresso, Room, WorkManager test APIs, or MockWebServer, reuse the established stack where appropriate.

## 3.2 Risk scoring

Score each feature using:
- Impact if broken: 1–5.
- Likelihood of failure/change: 1–5.
- Exposure/frequency: 1–5.
- Data-loss/security multiplier where relevant.

Use the score to prioritize, not to omit low-scoring features. Every feature gets baseline functional coverage. High-risk areas get more edge, fault, lifecycle, and E2E coverage.

## 3.3 Test ID and traceability conventions

Use stable IDs:
- `UT-###` unit
- `DATA-###` repository/data
- `DB-###` database
- `AND-###` Android instrumentation
- `UI-###` UI/E2E
- `CHAOS-###` fault/stress
- `SEC-###` security/privacy
- `REG-###` regression

Create `docs/quality/TEST_MATRIX.md` mapping:
`Feature ID -> risk -> test ID -> test class/method -> command/suite -> result`.

Every feature must have at least:
1. One normal successful path.
2. One invalid/negative path.
3. One boundary or state-transition path where meaningful.
4. A persistence/relaunch assertion if it stores data.
5. An error/recovery path if it depends on external systems.

---

# 4. PHASE C — BUILD THE TEST FOUNDATION

## 4.1 Test architecture

Implement reusable test infrastructure, adapting to actual project architecture:

- Deterministic fake clock/time provider.
- Deterministic ID/UUID provider if production architecture allows injection.
- Fake repositories and in-memory implementations.
- Test database factory and isolated database names.
- Test preferences/data-store factory.
- Fake notification/alarm scheduler.
- Fake WorkManager scheduler or test driver.
- Mock HTTP server and deterministic network responses.
- Fake AI provider clients and model catalog responses.
- Test dispatchers and coroutine scheduler.
- Main-thread/dispatcher rule appropriate to current stack.
- Test data builders and fixture factories.
- Screenshot and log capture utilities for instrumentation.
- Common assertions for persisted state and navigation.
- Cleanup hooks that run even after failure.

Do not create production-only test seams that distort app behaviour. Prefer constructor injection and existing abstractions. If a seam is required, keep it narrow and documented.

## 4.2 Determinism rules

- No arbitrary `Thread.sleep` to wait for UI or background work.
- Prefer idling resources, coroutine test scheduler, WorkManager test driver, observable state, explicit synchronization, or bounded polling with clear timeout.
- Fix timezone and locale for tests when date/time behaviour is asserted.
- Use fixed clock values and seeded random data.
- Avoid real network calls in unit/integration tests.
- Never depend on real provider API availability for core CI.
- Keep test order independent.
- Each test must create and clean its own state.
- A rerun must produce the same expected result.

## 4.3 Test fixture safety

Use synthetic names and content. Test fixtures must not contain real tokens, personal records, user data or production backups. Test keys must be fake and clearly marked.

Create helpers to:
- create isolated app state,
- reset state,
- seed required data,
- capture state before/after,
- verify cleanup,
- preserve failure artifacts before cleanup.

---

# 5. PHASE D — COMPREHENSIVE FEATURE TESTING

For every feature found in Phase A, implement tests using the following scenario catalogue. Apply only relevant scenarios, and record why an irrelevant scenario does not apply.

## 5.1 Standard behaviour for every feature

Test:
- First launch / empty state.
- Typical valid input.
- Minimum and maximum supported values.
- Missing optional values.
- Missing required values.
- Leading/trailing whitespace.
- Unicode, emoji, combining characters, RTL text.
- Very long strings and large collections.
- Duplicate submissions / double taps.
- Rapid repeated actions.
- Cancel/back navigation.
- Rotation/configuration change where supported.
- App background/foreground.
- Process death and restoration.
- Save, edit, reopen, delete.
- State consistency after navigation away and back.
- Correct loading, empty, success and error UI.
- Accessibility labels, focus order, touch target and content description where applicable.

## 5.2 Navigation and UI

Test:
- Every route opens from its intended entry point.
- Back navigation from every screen.
- Deep links and invalid/malformed deep links.
- Unknown route handling.
- Repeated navigation and rapid taps.
- Navigation after process recreation.
- State survives expected transitions.
- No dead-end screen, blank screen, stuck spinner, or invisible control.
- Dialog, sheet, menu, dropdown and picker open/close paths.
- Keyboard visibility, IME actions, focus and text entry.
- Screen sizes, density, font scale, dark/light theme if supported.
- Landscape and configuration changes if supported.
- Accessibility service / TalkBack-friendly semantics where testable.

## 5.3 Forms, input and validation

Test:
- Empty input.
- Whitespace-only.
- Valid and invalid formats.
- Min/max length.
- Numeric overflow and underflow.
- Decimal and locale-specific separators.
- Negative values and zero.
- Unicode and RTL.
- Malformed pasted content.
- Repeated submit.
- Submit while loading.
- Cancel during validation.
- Error message correctness and focus behaviour.
- No partial save after validation failure.

## 5.4 CRUD and persistence

For each entity:
- Create, read, update, delete.
- Duplicate creation and unique constraints.
- Delete missing item.
- Update stale/nonexistent item.
- Transaction rollback.
- Related/foreign-key data behaviour.
- Sorting/filtering/searching.
- Pagination or large list if present.
- Concurrent edits.
- App restart/reopen.
- Database close/reopen.
- Process death.
- Migration from every supported historical schema version.
- Corrupt/partial database handling, with safe recovery and no silent data destruction.
- Backup/export/import round trip if supported.
- Invalid, oversized, truncated or incompatible import file.
- Cancellation during import/export.
- Disk full or I/O failure simulation where feasible.

## 5.5 Scheduling, reminders, alarms, notifications and background work

Do not focus only on alarms; test the entire app. For scheduling features specifically:
- Create, edit, enable, disable, snooze, dismiss and delete.
- Duplicate schedule prevention.
- Past and future times.
- Midnight, day/month/year boundaries.
- Leap day and daylight-saving/timezone changes where relevant.
- 12/24-hour format.
- Device reboot and app update.
- Process death.
- Exact/inexact alarm permission state.
- Notification permission denied/granted/revoked.
- Notification channel changes.
- Do Not Disturb behaviour where testable.
- Battery optimization restrictions.
- Background execution restrictions.
- Rescheduling after boot/update/timezone/time change.
- Multiple schedules firing and collision handling.
- Notification action and deep-link destination.
- Repeated receiver delivery / idempotency.
- WorkManager retry/backoff/constraints/cancellation.
- No duplicate, lost, or permanently stuck work.
- Validate actual persisted schedule and resulting UI, not merely method invocation.

Use fake clock and scheduler for fast deterministic tests; use a smaller number of emulator tests to verify Android integration.

## 5.6 AI providers, model discovery and requests

Test every provider adapter discovered in the repository, not just one provider:
- Provider configuration and validation.
- Add/edit/remove provider.
- API key missing, malformed, invalid, revoked and expired.
- Key masking and secure storage.
- Provider-specific base URL and endpoint validation.
- Model list fetch success, empty, malformed and error response.
- Model names, IDs, labels, context limits and capabilities map correctly.
- Models from provider A must not leak into provider B's list.
- Switching provider refreshes the correct model list.
- Cached model list and cache expiry.
- Offline model list behaviour.
- Pagination and large model catalogs if supported.
- Rate limits, 401, 403, 404, 408, 429 and 5xx responses.
- Timeout, connection reset, malformed JSON and partial stream.
- Cancellation while loading or generating.
- Retry/backoff without duplicate user-visible messages.
- Streaming response and stream interruption.
- Empty response and very large response.
- Context overflow and unsupported capability.
- Provider-specific request formatting.
- No secret in logs, crash reports, UI errors or exported diagnostics.
- Provider switching does not silently use stale credentials or stale models.

**Specific regression investigation: AI model list showed only OpenRouter model names.**
1. Trace provider selection UI to model repository/service and API adapter.
2. Identify whether model cache/keying, provider ID mapping, response parsing, filtering, or shared state causes leakage.
3. Build fake server fixtures for every supported provider and distinct model IDs.
4. Assert selecting each provider shows only its own expected models.
5. Assert provider switch refreshes state and handles failure/empty state.
6. Fix root cause, not just the UI list.
7. Add regression tests at adapter, repository/ViewModel and UI layer where appropriate.

Do not call live paid APIs in CI. Use deterministic fake servers. Optional smoke tests against real APIs must be disabled by default and require explicitly supplied secrets.

## 5.7 Icon and visual selection controls

**Specific regression investigation: icon picker crash.**
1. Find the exact icon picker implementation and all call sites.
2. Trace item selection, icon identifier mapping, state update, persistence and rendering.
3. Test every icon entry or generate a data-driven test over the full catalog.
4. Test first, middle, last and unknown icon identifiers.
5. Test rapid selection, repeated selection, selection after filtering/search, cancel and reopening.
6. Test empty or malformed icon catalog.
7. Test missing resource/drawable and fallback behaviour.
8. Test process recreation and persisted selection.
9. Test theme, density and configuration changes if relevant.
10. Capture Logcat and stack trace on failure.
11. Fix the actual crash source and add regression coverage.

Also test other pickers and selectors, not only icons.

## 5.8 Search, filters, sorting and lists

Test:
- Exact, partial, case-insensitive and Unicode search.
- No results.
- Special characters and punctuation.
- Empty query.
- Rapid query changes.
- Filter combinations and clearing filters.
- Sorting ascending/descending and stable ordering.
- Duplicate records.
- Large data sets.
- Pagination/loading if present.
- State restoration after navigation/relaunch.

## 5.9 Import/export, backup and restore (if present)

Test:
- Valid export and import.
- Round-trip equality.
- Empty data.
- Large data.
- Unsupported version.
- Corrupt archive/file.
- Missing required fields.
- Unexpected fields.
- Duplicate IDs.
- Partial writes and interrupted operation.
- Storage permission denial.
- Filename/path traversal attempts.
- Sensitive data redaction and encryption claims.
- Restore confirmation and rollback safety.
- Never overwrite live user data during tests.

## 5.10 Web companion/backend (if present)

Inventory it separately. Test:
- Routes and API contracts.
- Input validation and serialization.
- Authentication/authorization.
- CORS and CSRF protections where applicable.
- Rate limiting.
- URL and redirect validation.
- Error status and response schema.
- Mobile viewport and browser interaction if UI exists.
- Android/web contract compatibility.
- Offline or backend-unavailable state.
- No test credentials or secrets in bundles/logs.

---

# 6. PHASE E — ADVERSARIAL, FAULT-INJECTION AND STRESS LAB

The goal is to expose failures safely and reproducibly. Never attack production systems or use real user data.

## 6.1 Input fuzzing

For parsers, serializers, validators, deep links, import files and API responses, generate:
- Empty input.
- Null/missing fields.
- Wrong types.
- Unknown enum values.
- Extremely long strings.
- Huge arrays/lists.
- Nested structures.
- Unicode, emoji, RTL and combining marks.
- Control characters and newlines.
- Invalid encodings.
- Boundary numeric values.
- Integer overflow candidates.
- NaN/infinity where floating point is accepted.
- Duplicate keys/IDs.
- Truncated payloads.
- Randomized but seeded malformed input.

Assert: no crash, no ANR, no silent corruption, no secret leakage, and clear validation/error state. Fuzz tests must be bounded and deterministic in CI; run longer campaigns nightly.

## 6.2 Network chaos

Use a mock server or injected network layer to simulate:
- Offline before request.
- Network disappears mid-request.
- DNS failure.
- Connection refused.
- Slow response.
- Timeout.
- Reset during body/stream.
- HTTP 400, 401, 403, 404, 408, 409, 413, 422, 429, 500, 502, 503, 504.
- Invalid content type.
- Malformed JSON.
- Empty body.
- Oversized body.
- Partial response.
- Rate limit and retry-after.
- Duplicate response / replay.
- Captive portal-like response if relevant.

Verify bounded retries, cancellation, correct user messaging, no infinite spinner, no duplicate writes and no stale state.

## 6.3 Lifecycle and process chaos

Test:
- Background during a pending operation.
- Foreground during a pending operation.
- Activity recreation.
- Process kill and relaunch.
- App force-stop then launch.
- Device reboot in emulator where feasible.
- Permission revoked while app is open.
- Notification permission changed in settings.
- Locale/timezone changed.
- Theme/font scale changed.
- Low-memory process recreation where reproducible.
- Pending operation cancellation and recovery.

## 6.4 Concurrency and race conditions

Test:
- Double taps.
- Two saves for same entity.
- Update/delete collision.
- Two screens editing same state.
- Multiple provider refresh requests.
- Search requests returning out of order.
- Multiple workers processing same item.
- Repeated receiver delivery.
- Concurrent DB reads/writes.
- Cancel versus completion race.

Assert consistent state and idempotent behaviour.

## 6.5 Resource and endurance testing

Use bounded, documented limits:
- Large database/list.
- Repeated navigation.
- Repeated create/edit/delete.
- Repeated open/close of dialogs and pickers.
- Repeated AI request simulation.
- Repeated schedule creation/cancellation.
- Long-running background work.
- Memory growth and leaked activities.
- CPU spikes and slow startup.
- Disk usage growth.
- Battery/network impact where measurement is available.

Define a baseline and thresholds from observed project behaviour. Do not invent universal performance thresholds. Flag regressions against baseline and explain environment variance.

## 6.6 Security and privacy testing

Inspect and test:
- Exported Android components.
- Intent/deep-link validation.
- WebView configuration if present.
- File provider/path configuration.
- URL allowlists and unsafe schemes.
- Authentication and authorization checks.
- API key storage and redaction.
- Logs and crash reports for secrets.
- Sensitive data in backups and diagnostics.
- SQL injection risks where raw SQL is used.
- Path traversal in file handling.
- Insecure cleartext traffic.
- Debug-only behaviour accidentally enabled in release.
- Dependency vulnerabilities using available scanners.
- Overly broad permissions.
- PendingIntent mutability/immutability and component exposure where relevant.

Do not run destructive penetration tests against live services. Use local fakes and static inspection. Report security findings with severity, evidence, and safe reproduction steps.

---

# 7. PHASE F — ANDROID EMULATOR LAB

## 7.1 Where emulator tests should run

**Preferred:** GitHub Actions on GitHub-hosted Linux runners with a supported Android emulator action or a maintained Android SDK/emulator setup.

**Fallback order:**
1. Existing project CI emulator infrastructure, if reliable.
2. GitHub-hosted runner with Android SDK and emulator.
3. Another approved cloud CI runner already available to the repository.
4. Local emulator only if SDK, hardware acceleration and resources are genuinely available.
5. If none is available, configure the workflow and provide exact blocked status. Do not claim emulator execution.

Do not expect a browser-only AI Studio workspace to run a full Android emulator unless it demonstrably has Android SDK, emulator binary, virtualization/KVM and sufficient resources.

## 7.2 Emulator matrix

Inspect minSdk/targetSdk and choose realistic supported API levels. Do not blindly choose unsupported images. At minimum plan:
- Minimum supported API level.
- A middle supported API level.
- Current target API level.
- Latest stable API level available in CI, if compatible.

Use a small PR smoke matrix to control time/cost and a broader nightly matrix. Include relevant ABI/system image and Google APIs only if the app requires them. Document every chosen image and why.

## 7.3 Emulator device profiles

Select a compact representative set:
- Phone profile at normal density.
- Smaller/low-resolution phone if layout risk warrants.
- Larger phone/high-density profile if relevant.
- Tablet/foldable only if the app claims support and layout behaviour differs.

Test font scale and display size using emulator settings/ADB where safe. Do not create a huge matrix that makes CI unusable.

## 7.4 What must execute on emulator

At minimum:
- App installs and launches.
- Startup completes without crash.
- Critical navigation smoke paths.
- Icon selection and persisted selection.
- AI provider/model selection using fake network.
- Database create/edit/reopen.
- Notifications/alarms/receivers where applicable.
- Permission grant/deny/revoke.
- Background/foreground and activity recreation.
- Deep links.
- One or more full critical user journeys.
- Capture screenshots, UI hierarchy or relevant evidence on failure.

Do not substitute Robolectric or unit tests for these Android integration tests. Those tools are complementary, not equivalent.

## 7.5 GitHub Actions emulator workflow requirements

Create or update a workflow under `.github/workflows/` following repository naming conventions, for example `cairn-android-emulator-qa.yml`.

It should:
- Run on `push` to `main`.
- Run on `pull_request` targeting `main`.
- Run on `workflow_dispatch`.
- Run nightly on a scheduled UTC cadence.
- Use least-privilege permissions.
- Use a concurrency group to avoid redundant overlapping runs where appropriate.
- Set Gradle caching safely.
- Set up the exact JDK required by the project.
- Set up Android SDK and accept licenses through supported actions.
- Cache Gradle/SDK components where appropriate without hiding stale dependency problems.
- Build before tests.
- Run JVM unit tests and lint/static checks.
- Boot emulator(s) for instrumentation tests.
- Wait for emulator readiness with a bounded timeout.
- Disable animations where appropriate for UI stability.
- Install and run instrumentation tests.
- Save test result XML, HTML reports, coverage reports, Logcat, screenshots and relevant diagnostics.
- Upload artifacts even on failure (`if: always()`).
- Set a sensible timeout.
- Fail the workflow when a required test fails.
- Clearly separate required gates from optional/non-blocking exploratory jobs.
- Avoid printing secrets.
- Avoid unpinned or abandoned actions where practical; use stable, maintained versions and pin securely according to project policy.
- Include a nightly broader matrix and bounded stress/fuzz suite.
- Use no real provider credentials in default CI.

A workflow that merely builds an APK is not an emulator test workflow. A workflow that declares an emulator but never runs instrumentation tests is not sufficient.

## 7.6 Example workflow shape

Adapt this to the actual repository and current supported actions. Do not copy blindly or invent Gradle task names:

```yaml
name: Cairn Android QA

on:
  push:
    branches: [main]
  pull_request:
    branches: [main]
  workflow_dispatch:
  schedule:
    - cron: "23 18 * * *"

permissions:
  contents: read

concurrency:
  group: cairn-qa-${{ github.ref }}
  cancel-in-progress: true

jobs:
  unit-and-static:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4
      - name: Set up JDK
        uses: actions/setup-java@v4
        with:
          distribution: temurin
          java-version: "PROJECT_REQUIRED_JDK"
          cache: gradle
      - name: Validate and test
        run: |
          chmod +x ./gradlew
          ./gradlew PROJECT_LINT_TASK PROJECT_UNIT_TEST_TASK

  android-emulator:
    runs-on: ubuntu-latest
    needs: unit-and-static
    steps:
      - uses: actions/checkout@v4
      - name: Set up JDK and Android SDK
        # Add maintained SDK/emulator setup appropriate to this project.
        run: echo "Replace with verified project-compatible setup"
      - name: Run instrumentation on emulator
        run: ./gradlew PROJECT_CONNECTED_ANDROID_TEST_TASK
      - name: Upload diagnostics
        if: always()
        uses: actions/upload-artifact@v4
        with:
          name: android-emulator-qa-results
          path: |
            **/build/reports/**
            **/build/outputs/androidTest-results/**
            **/build/outputs/logs/**
```

The placeholders above are deliberate. Replace them with real project task names, real JDK/API values, and a verified emulator setup. Never commit placeholder tasks or a workflow that cannot run.

---

# 8. PHASE G — LOGGING, FAILURE CAPTURE AND DIAGNOSTICS

## 8.1 What to capture for every failure

Create a failure bundle containing, where available:
- Test ID and test name.
- Feature ID.
- Build commit SHA.
- Workflow run URL/ID.
- Device model/profile and Android API.
- App version/build variant.
- Test start/end time and timezone.
- Exact command and exit code.
- Exception and complete relevant stack trace.
- Logcat around failure.
- Screenshot.
- UI hierarchy/XML dump for UI failures.
- Test report XML/HTML.
- Relevant app state snapshot with secrets and personal data redacted.
- Network request/response metadata with credentials and sensitive payloads redacted.
- Reproduction steps.
- Expected versus actual result.

Never dump API keys, tokens, passwords, personal records, or full user databases into CI artifacts.

## 8.2 Android Logcat capture

Use bounded capture and preserve output even when tests fail. Example patterns (adapt to the runner and test step):

```bash
adb logcat -c
# Run the emulator test command here.
adb logcat -d -v threadtime > artifacts/logcat.txt || true
```

Prefer capturing logs during the test as well as after it, because emulator teardown may erase the buffer. If a test fails:
- Capture full logcat.
- Search for `FATAL EXCEPTION`, `AndroidRuntime`, `ANR`, `SecurityException`, database errors and relevant app tags.
- Preserve the original log before filtering.
- Create a short extracted summary, but retain the original artifact.

## 8.3 Test reports and coverage

Publish:
- JUnit XML.
- HTML unit test reports.
- Android instrumentation result files.
- JaCoCo or the project’s existing coverage format.
- Coverage by module/package where available.
- A summary of uncovered high-risk paths.

Do not chase a vanity coverage percentage. Use coverage to find missing critical paths. If a line is hard to cover, explain why and test behaviour at another appropriate layer.

## 8.4 Failure classification

Every failure must be classified as one of:
- `PRODUCT_BUG`
- `TEST_BUG`
- `BUILD_OR_CONFIGURATION`
- `ENVIRONMENT_OR_INFRASTRUCTURE`
- `EXTERNAL_SERVICE`
- `FLAKY_OR_NONDETERMINISTIC`
- `UNKNOWN_NEEDS_TRIAGE`

Do not label a product bug as infrastructure just because it is difficult. Do not label a missing SDK as an app failure. Keep evidence and classification separate from speculation.

---

# 9. PHASE H — BUG TRIAGE, FIXING AND REGRESSION

## 9.1 Bug report template

Create `docs/quality/BUGS.md` or a structured issue template. Each finding should include:

```text
Bug ID:
Title:
Severity: Critical / High / Medium / Low
Category:
Feature ID:
Build/commit:
Device/API:
Test ID:
Status: Open / Confirmed / Fixed / Regressed / Blocked
Preconditions:
Exact reproduction steps:
Expected:
Actual:
Evidence/artifact paths:
Relevant stack trace/log lines:
Root cause:
Fix:
Regression test:
Retest result:
Related risks:
```

Severity guidance:
- Critical: data loss/corruption, security compromise, app unusable for core purpose.
- High: crash or major core flow broken for common use.
- Medium: meaningful feature malfunction with workaround.
- Low: minor visual or edge behaviour issue.

## 9.2 Fix loop

For each confirmed defect:
1. Reproduce it with the smallest reliable test.
2. Capture evidence before changing code.
3. Trace the failure to the root cause.
4. Add a regression test that fails before the fix when feasible.
5. Make the smallest safe production change.
6. Run the new regression test.
7. Run the affected module suite.
8. Run related integration/UI tests.
9. Run broad regression tests.
10. Confirm no unrelated behaviour changed.
11. Update bug report with exact result and commit.

Do not bundle unrelated refactors into a bug fix. Do not make assertions weaker merely to pass.

## 9.3 Fix priority

Fix in this order unless dependency analysis requires otherwise:
1. Data loss/corruption and security/privacy.
2. Crashes, startup failures and broken critical flows.
3. Incorrect persistence, scheduling, notifications and background work.
4. Provider/model selection and external integration correctness.
5. Navigation and core interaction failures.
6. Other functional issues.
7. Visual/accessibility/performance refinements.

---

# 10. PHASE I — REPORTING AND AUTOMATION

Create `docs/quality/` with a simple, maintainable structure such as:

```text
docs/quality/
  README.md
  FEATURE_INVENTORY.md
  TEST_STRATEGY.md
  TEST_MATRIX.md
  DEVICE_MATRIX.md
  FAILURE_DIAGNOSIS.md
  BUGS.md
  KNOWN_GAPS.md
  RELEASE_QA_CHECKLIST.md
scripts/quality/
  run-qa.sh
  collect-android-diagnostics.sh
  summarize-test-results.py
  validate-test-inventory.py
.github/workflows/
  cairn-android-qa.yml
```

Adapt names if equivalent files already exist. Avoid duplicate docs and workflows.

## 10.1 One-command entry point

Provide a script or documented command that:
- Runs the fast suite first.
- Runs lint/static checks.
- Runs JVM tests.
- Runs available integration tests.
- Runs emulator tests only when the environment supports them or when explicitly requested.
- Collects reports and diagnostics.
- Returns non-zero if required tests fail.
- Clearly prints what was skipped and why.

Do not make a local script silently pass when emulator tests were skipped. Use distinct statuses such as `PASS`, `FAIL`, `SKIP_ENVIRONMENT`, `NOT_CONFIGURED`.

## 10.2 CI cadence

Recommended structure:
- Every push/PR: lint, compile, unit tests, fast integration tests, emulator smoke test.
- Nightly: wider API/device matrix, all instrumentation tests, broader E2E, bounded fuzz/chaos/stress, coverage and dependency/security scan.
- Release candidate: full required suite and documented manual-only checks.

Avoid excessive parallel emulator jobs that exceed runner resources. Use sharding only if test infrastructure and report aggregation are reliable.

## 10.3 Summary report

Generate a machine-readable JSON summary and a human-readable Markdown summary. Include:
- Commit SHA.
- Workflow run and environment.
- Total/pass/fail/skipped/blocked counts.
- Results by test layer and feature.
- Regression status.
- Coverage summary.
- Bugs found/fixed/open.
- Emulator/API matrix actually executed.
- Artifact links/paths.
- Known gaps and next action.

The report must distinguish:
- Implemented.
- Configured.
- Executed.
- Passed.
- Failed.
- Skipped.
- Blocked.

These are not interchangeable.

---

# 11. PHASE J — OPTIONAL AI-ASSISTED QA (NOT THE TEST AUTHORITY)

The owner asked whether a small built-in 1B/2B model could help. Evaluate rather than assume.

## Preferred architecture

- Deterministic test code, assertions and explicit oracles are the authority.
- AI is optional assistance for proposing scenarios, clustering failures, summarizing logs, suggesting reproduction steps and finding gaps in the feature/test matrix.
- AI-generated tests must be reviewed, made deterministic and converted into ordinary executable tests before they become required gates.
- Never let AI mark a test passed without actual assertion results.
- Never upload secrets, personal data, full production databases or sensitive logs to a model.

## Compare alternatives

1. No embedded model: deterministic scripts and conventional tests only. Lowest complexity and most reliable.
2. Cloud LLM-assisted triage: useful for large logs, but requires network/provider credentials and privacy controls.
3. Small local model: potentially useful offline, but costs RAM, storage, startup time and maintenance; may be too large for the workspace/device.
4. Hybrid: deterministic tests plus optional cloud/local summarizer. Recommended only if a measured benefit exists.

Before adding a model, document:
- Model license and redistribution rights.
- Actual artifact size.
- Runtime compatibility.
- RAM/CPU and latency measurements on the target CI runner.
- Whether inference is available in the environment.
- Privacy and prompt-injection protections.
- Fallback when model unavailable.
- Measurable benefit versus ordinary parsers/rules.

Do not bundle a model just to claim AI-powered QA. The QA system must work fully without it.

---

# 12. PHASE K — VALIDATION AND EXECUTION ORDER

Follow this order. If a prerequisite is unavailable, mark the dependent step blocked and continue with independent work.

## Step 1 — Reconnaissance
- Confirm latest `main`.
- Inspect clean/dirty state.
- Inventory modules, build tasks, features and current tests.
- Record baseline environment.

## Step 2 — Baseline
- Run compile/build.
- Run existing unit tests.
- Run lint/static checks.
- Record failures without changing them yet.

## Step 3 — Architecture
- Define test layers and dependencies.
- Add deterministic test seams/fakes.
- Add isolated fixtures and cleanup.
- Confirm test source sets and Gradle tasks.

## Step 4 — Feature coverage
- Create feature inventory and traceability matrix.
- Add missing unit/data/database tests for all features.
- Add regression tests for known reported defects.
- Add adversarial and fault scenarios.

## Step 5 — Android integration
- Add instrumentation and UI tests.
- Validate app launch and critical user journeys.
- Add emulator workflow and matrix.
- Ensure logs and artifacts upload on failure.

## Step 6 — Diagnose and fix
- Run the fast suite.
- Fix root causes.
- Rerun regression and affected suites.
- Run broad suite.
- Do not stop at the first failure.

## Step 7 — CI execution
- Push to `main` if authenticated write access is available.
- Observe actual GitHub Actions run.
- Inspect failed job logs and artifacts.
- Fix workflow or code failures and rerun.
- If no push permission, package the complete patch and state that CI execution awaits owner upload.

## Step 8 — Final audit
- Check `git diff --check`.
- Check no secrets or generated build output are included.
- Check scripts are executable where needed.
- Check workflow YAML parses.
- Check all Gradle task names are real.
- Check documentation commands match actual scripts.
- Check tests are not disabled/ignored to force green.
- Check every feature in inventory has a coverage status.
- Check reports are reproducible.

---

# 13. COMMANDS AND HOW TO USE THEM

First inspect the project and list actual tasks:

```bash
./gradlew tasks --all
```

Typical commands (replace placeholders with real module/task names discovered from the repository):

```bash
# Fast JVM tests
./gradlew test

# Lint
./gradlew lint

# Debug build
./gradlew assembleDebug

# Connected Android tests (requires a booted compatible emulator/device)
./gradlew connectedAndroidTest

# Coverage, only if configured
./gradlew jacocoTestReport

# Full project check, only if task exists
./gradlew check
```

For multi-module projects, use the exact module-qualified tasks. Record the actual task names in `docs/quality/README.md`.

Useful emulator diagnostics:

```bash
adb devices -l
adb shell getprop ro.build.version.sdk
adb shell getprop ro.product.model
adb shell dumpsys activity activities
adb shell dumpsys package YOUR_APPLICATION_ID
adb logcat -d -v threadtime
```

For a failing test:
1. Preserve raw report and Logcat.
2. Identify test ID and exact assertion/exception.
3. Inspect app and test source.
4. Reproduce with the narrowest test.
5. Add/confirm regression test.
6. Fix and rerun.

Do not put placeholder `YOUR_APPLICATION_ID` in a final runnable script. Discover the real application ID from Gradle/manifest or pass it as a validated parameter.

---

# 14. IMPLEMENTATION QUALITY REQUIREMENTS

- Follow Kotlin/Java/style conventions already present.
- Use structured concurrency and cancellation correctly.
- Avoid global mutable test state.
- Avoid real sleeps.
- Avoid unbounded retries.
- Avoid broad `catch (Throwable)` in production code.
- Avoid suppressing warnings without a reason.
- Avoid hard-coded secrets.
- Avoid tests that depend on test execution order.
- Avoid giant all-in-one test classes; organize by feature and behaviour.
- Use parameterized/data-driven tests for catalogs and input matrices.
- Keep test names descriptive: `selectingUnknownIcon_usesFallback_withoutCrashing`.
- Assertions should verify user-visible or persisted outcomes, not just that a function was called.
- Keep flaky UI tests isolated and diagnose flakiness rather than hiding it.
- Add comments only where the reason is not obvious.
- Update dependency versions only when necessary and compatible.
- Keep production dependencies separate from test-only dependencies.
- Avoid adding a large testing library if the existing stack can do the job.
- Ensure test code does not ship into release APK unless the build configuration explicitly requires it.

---

# 15. DELIVERABLE FILES

Create or update only what is justified by the actual repository. Expected deliverables:

1. **Feature inventory** — all discovered app capabilities and their risks.
2. **Test strategy** — layer selection, principles, risk model and execution cadence.
3. **Test matrix** — feature-to-test traceability.
4. **Test infrastructure** — fixtures, fakes, clocks, dispatchers, DB and network helpers.
5. **Expanded test suites** — unit, data, database, Android instrumentation, UI/E2E, fault and stress tests as supported.
6. **Regression tests** — every confirmed bug, including icon picker and provider model-list defects if reproducible.
7. **Android emulator workflow** — real emulator boot and instrumentation execution, with PR/push/manual/nightly triggers.
8. **Diagnostic scripts** — Logcat, screenshots, report aggregation and failure summary.
9. **QA run script** — one entry point with honest skip/fail statuses.
10. **Reports and docs** — how to run, interpret, troubleshoot and extend the lab.
11. **Known gaps** — hardware, emulator, external API, security, accessibility or other tests that cannot be automated.
12. **Final evidence report** — actual commands/results and links/paths to artifacts.

Do not create empty placeholder files merely to satisfy this list. If an item is not appropriate, explain why.

---

# 16. FINAL RESPONSE FORMAT — REQUIRED

When finished, return a concise but evidence-rich report with these exact sections:

## A. Repository state
- Branch and final commit SHA.
- Whether changes were pushed to `main`.
- If not pushed, explain the exact access limitation and provide one complete ZIP.

## B. What changed
- Main implementation changes.
- New/updated workflows.
- New test suites.
- Documentation and scripts.

## C. Coverage
- Number of discovered features.
- Number with baseline coverage.
- Number with expanded edge/fault coverage.
- Number of test cases by layer.
- Explicitly list uncovered features.

## D. Actual execution results
For each command/job:
- Exact command or workflow.
- Environment/JDK/Gradle/API/device.
- Passed/failed/skipped counts.
- Exit code.
- Report/artifact location.

## E. Bugs found and fixed
For each:
- ID, severity, root cause, fix, regression test and retest result.

## F. Emulator evidence
- Did an emulator actually boot?
- Which Android API/device profile?
- Which instrumentation tests actually ran?
- Link/path to Logcat, screenshots and test reports.
- If not run, state why and what must happen next.

## G. Remaining risks and blockers
- Only concrete, evidence-based items.
- Distinguish app defects from infrastructure limitations.

## H. Owner action
- If pushed: say no manual file upload is needed.
- If not pushed: give the smallest possible exact action to apply the single ZIP or patch.
- Do not ask the owner to recreate nested folders manually.

---

# 17. FINAL SELF-CHECK BEFORE CLAIMING COMPLETION

Answer each honestly:

- Did I inspect the live latest `main`?
- Did I preserve pre-existing changes?
- Did I inspect every module and relevant source set?
- Did I inventory actual features from code?
- Does every feature have a traceable coverage status?
- Did I run baseline tests before modifying?
- Did I add tests that assert real outcomes?
- Did I investigate the icon picker crash?
- Did I investigate provider-specific model discovery?
- Did I test more than alarms?
- Did I test persistence and recovery?
- Did I test malformed and adversarial inputs?
- Did I test network failures and cancellation?
- Did I test lifecycle/process recreation?
- Did I configure real Android emulator execution?
- Did an emulator actually boot and run tests?
- Did I capture Logcat and failure artifacts?
- Did I fix confirmed project bugs and add regression tests?
- Did I rerun affected and broad suites after fixes?
- Did I validate workflow syntax and task names?
- Did I avoid hiding or disabling failures?
- Did I check for secrets and destructive test behaviour?
- Did I document all skipped/blocked areas?
- Can another developer reproduce the results from the documentation?

If any answer is “no”, do not claim full completion. State the missing item and its reason.

---

# 18. START EXECUTION NOW

Start with Phase A and continue through every phase. Do not stop after reconnaissance or after writing documentation. Do not send another high-level plan and wait for approval. The owner has authorized direct changes to `main` and has already made a backup branch.

**Your job is to deliver the working QA lab, not to tell the owner how they could build one.**

Inspect the repository, implement the system, execute every test that the environment genuinely supports, use GitHub-hosted Android emulators for real Android integration testing, diagnose and fix failures, collect evidence, and deliver the result. If a capability is blocked by missing credentials, permissions, SDK, emulator infrastructure or runner access, document the exact blocker and still complete every independent task possible.
