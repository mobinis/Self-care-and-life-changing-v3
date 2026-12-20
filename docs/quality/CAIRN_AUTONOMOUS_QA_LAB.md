# Cairn Autonomous QA Lab — Foundation and Operating Plan

## Purpose

Cairn is maintained from an Android phone using cloud development tools. The QA system must therefore execute in cloud CI, be operable from GitHub's mobile website, and never require Android Studio or a local AI model on the maintainer's 4 GB phone.

The first goal is not to add an AI agent. It is to close the current evidence gap: the repository has a substantial JVM/Robolectric suite, but Android instrumentation tests have historically been inventoried rather than executed in CI.

## Current repository baseline (snapshot; re-check before relying on counts)

- Native Android app: Kotlin + Jetpack Compose, Room schema v5, min SDK 26, compile/target SDK 36.
- `native/app/build.gradle.kts` already defines `:app:testDebugUnitTest`, JaCoCo reporting, Android Lint, `:app:cairnQaReport`, and `:app:cairnQaVerify`.
- `docs/quality/CAIRN_QA_TEST_CATALOGUE.md` records 1,006 native JVM/Robolectric `@Test` methods across 94 files, plus 5 instrumentation test methods across 2 files. These counts are a snapshot, not proof that all user journeys are covered.
- `.github/workflows/native.yml` runs JVM tests, JaCoCo, lint, the Cairn QA report, and a debug APK build. It does not invoke `connectedDebugAndroidTest`.
- The five existing instrumentation tests cover Android Keystore encryption/tamper detection, Room migration, notification channels, PIN-gate interaction, and Compose component interaction/accessibility contracts.

## Phase 1 — execute the existing instrumentation suite

Add `.github/workflows/cairn-qa-emulator.yml` (provided with this foundation bundle).

It runs on:
- manual `workflow_dispatch` (so it can be started from the GitHub mobile app/site);
- pull requests touching native app code or the workflow;
- a daily schedule.

It uses a disposable Android emulator in GitHub-hosted CI, runs `:app:connectedDebugAndroidTest`, and uploads test reports. Logcat and activity diagnostics are captured only on failure.

The emulator uses API 35 while compiling against SDK 36. This is intentional: the app's minimum SDK is 26, and the first goal is to execute the existing instrumentation suite on a stable emulator image. Expand the API/device matrix only after this baseline is green and reliable.

## Phase 2 — make the test inventory honest

For each feature, record:
- screens and navigation entry/exit paths;
- visible controls and expected state changes;
- persistence touched;
- permissions, notifications, alarms, network, and lifecycle dependencies;
- relevant unit, Robolectric, instrumentation, and end-to-end tests;
- untested states and risk rating.

Coverage must distinguish:
1. source-level test existence;
2. test execution in CI;
3. assertion coverage of expected behavior;
4. actual UI/device journey coverage.

Never use a raw test-method count as a substitute for feature coverage.

## Phase 3 — add deterministic end-to-end journeys

Add Compose UI or UIAutomator journeys for high-value user flows. Begin with:
- fresh install and first launch;
- navigation across major hubs;
- create/edit/complete/reopen a representative item;
- verify persistence after process death/relaunch;
- progression and ecosystem feed consistency;
- backup/export/import using synthetic test data;
- AI provider configuration and model catalog display using mocked HTTP responses;
- icon selection and other interaction paths that have caused real crashes.

Tests must use test-only app state and test-only API fixtures. Do not run destructive tests against the maintainer's real installation or personal backups.

## Phase 4 — adversarial and stateful testing

Use deterministic seeded generators and explicit state-machine invariants before introducing AI-generated actions.

Examples:
- repeated create/edit/delete/undo sequences;
- rapid duplicate taps;
- blank, very long, Unicode, emoji, RTL, and boundary-value inputs;
- navigation away during save/load;
- process death during a write;
- offline, timeout, malformed response, and provider error paths;
- permission denied/revoked;
- clock changes, reboot, and background/foreground transitions.

Every randomized failure must record its seed, action trace, app/build SHA, device/API, logs, and test database snapshot. A confirmed failure becomes a stable regression test.

## Phase 5 — AI-assisted exploration (not AI-as-judge)

Google AI Studio and ChatGPT Free may be used to:
- inspect sanitized feature inventories and test reports;
- propose missing edge cases and cross-feature journeys;
- draft test code and review test quality;
- cluster failures and suggest likely causes.

The AI must not:
- receive personal Cairn databases, private journals, backups, encryption keys, passwords, or API tokens;
- control the production app or use the maintainer's real data;
- mark tests as passed without deterministic assertions;
- automatically merge generated code or disable failing tests.

Keep AI optional. If free quotas are exhausted or the provider is unavailable, deterministic CI must continue working.

## Data-safety rules

- Use disposable emulator instances and synthetic fixtures.
- Never install a test build over the maintainer's everyday Cairn installation.
- Never run destructive tests on a personal backup.
- Do not upload secrets or personal user data in artifacts or AI prompts.
- Keep release signing keys and production credentials out of test logs and artifacts.
- Verify Room migration and backup/restore behavior using generated fixtures.
- Preserve application ID, signing identity, Room schema history, encryption behavior, Direct Boot and alarm safeguards.

## How to start a run from Android

1. Open the repository on GitHub.
2. Open **Actions**.
3. Select **Cairn Android Emulator QA**.
4. Tap **Run workflow** and confirm.
5. Open the resulting run and inspect the test report/artifact if it fails.

A successful run proves only that the tests which actually executed passed. It does not prove every screen, control, or possible user journey is covered.

## Free-tier and reliability notes

The repository is public, so GitHub's current documentation lists standard GitHub-hosted runners as free and unlimited for public repositories, and documents Android SDK hardware acceleration support on Linux runners. This should be rechecked if repository visibility or GitHub policy changes.

Emulator availability, boot time, and third-party action compatibility can still fail independently of Cairn. Treat infrastructure failures separately from product-test failures; do not report an infrastructure failure as a Cairn regression or as a passing test.

## Release gate policy

Do not make emulator infrastructure a hard release blocker until it has demonstrated stable green runs. Once reliable:
- compile, unit tests, lint, and QA report remain required;
- instrumentation tests become required for release candidates;
- critical data-integrity, migration, encryption, or crash failures block release;
- flaky tests are quarantined with an issue and owner, never silently ignored.

## Immediate next steps after this foundation

1. Run the emulator workflow manually and confirm the current five instrumentation tests execute.
2. Fix infrastructure or test failures before expanding the suite.
3. Reconcile QA counts and reports with actual executed test results.
4. Build the feature/control inventory and map coverage gaps.
5. Add deterministic end-to-end journeys, then seeded adversarial tests.
6. Introduce AI-assisted scenario generation only after the execution and evidence pipeline is trustworthy.
