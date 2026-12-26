# AGENTS.md — Repository Engineering & Check-In Instructions

## Owner Prompts & Blueprint Location (Top-Level, Distinguishable)

- **Approved Blueprint Bundle (verbatim):** `CAIRN_BLUEPRINT/` — `00_READ_ME_FIRST.md` … `08_SCREEN_INVENTORY_AND_CONTRACTS.md`, `MANIFEST.txt`, `README.md`. Implementation phases live in `CAIRN_BLUEPRINT/05_OPENCODE_EXECUTION_PROMPTS.md`; screen contracts in `CAIRN_BLUEPRINT/08_SCREEN_INVENTORY_AND_CONTRACTS.md`.
- **Recovered Source Prompt:** `CAIRN_SOURCE_PROMPT/PROMPT-SRC-001_foundational_whole_life_prompt.md` (reconstruction; see its provenance note).
- **Authoritative reconciled specification:** `docs/context/MASTER_REQUIREMENTS.md`.
- Older links using `docs/context/PROMPT_ARCHIVE/` point to these top-level directories.


This file defines persistent coding-agent workflow rules for **Cairn** (`io.github.mobinis.cairn`). Follow these instructions on every code change, review, and check-in.

## 0. Root-Cause-First Engineering & Recursive Learning (Non-Negotiable Core Rule)

1. **Primary Rule:** A green workflow is not proof that a bug is fixed; a passing test is not proof that software is correct. Never optimize for green CI at the expense of correctness, reliability, maintainability, security, or user experience. Understand, explain, fix actual root causes, verify fixes honestly, and prevent the same class of defect from recurring.
2. **Mandatory 11-Point Bug Investigation:** For EVERY discovered bug, investigate and record (in the PR/bug log or engineering report):
   - (1) **Observed behaviour**, (2) **Expected behaviour**, (3) **Reproduction** steps/inputs/conditions, (4) **Root cause** (defective logic/state/config/assumption), (5) **Underlying mechanism**, (6) **Impact**, (7) **Consequences** if unfixed, (8) **Scope** (related defects sharing the cause), (9) **Correct fix** & alternatives considered, (10) **Verification** evidence, and (11) **Regression prevention** (permanent test/safeguard). Never mark a bug resolved merely because a symptom disappears.
3. **Forbidden Shortcuts & Strict Workaround Policy:** NEVER delete, disable, skip, quarantine, or weaken failing tests (`@Ignore`, `@Disabled`, vacuous assertions); change expected values to match buggy output without proof; catch and silently ignore exceptions; insert arbitrary delays (`Thread.sleep`), retries, or fallbacks to mask race/timing bugs; suppress CI errors/warnings or disable lint/compiler/security gates (`continue-on-error: true`); add mocks that hide real broken integrations; introduce undocumented duplicate patches; claim a fix succeeded without testing affected behaviour; or make unrelated risky edits. A workaround is permitted **only** for a verified external limitation and MUST be labelled with limitations, risks, owner/action required, and a permanent-fix plan.
4. **Fix-and-Verify Loop:** Follow `DISCOVER -> REPRODUCE -> INVESTIGATE -> IDENTIFY ROOT CAUSE -> ASSESS IMPACT -> PLAN FIX -> IMPLEMENT -> ADD REGRESSION TEST -> VERIFY TARGETED FIX -> RUN RELATED TESTS -> REVIEW DIFF -> DOCUMENT LESSON`. Always inspect whether multiple bugs share a single architectural root cause before patching symptoms separately.
5. **Recursive Engineering Learning:** Maintain [`docs/engineering/ENGINEERING_LESSONS.md`](docs/engineering/ENGINEERING_LESSONS.md) as a permanent knowledge base. Every meaningful defect fix MUST add an entry covering: Bug ID & date, Root cause & technical explanation, Why previous safeguards failed, Incorrect assumption/pattern, Actual correction, Regression test added, Verification status, Affected components/risks, Reusable prevention rule, and Related incidents.
6. **Mandatory Pre-Task Learning Review:** Before modifying code on any substantial task, inspect `AGENTS.md`, [`docs/engineering/ENGINEERING_LESSONS.md`](docs/engineering/ENGINEERING_LESSONS.md), [`docs/quality/BUG_REGISTER.md`](docs/quality/BUG_REGISTER.md), [`docs/quality/TEST_GAPS.md`](docs/quality/TEST_GAPS.md), related regression tests, previous fixes in the touched modules, and known architectural limitations. Answer: *(1) Has this happened before? (2) Did a prior fix introduce something similar? (3) Which lesson applies? (4) What could break elsewhere? (5) How will verification run?* Update `ENGINEERING_LESSONS.md` when new reusable learning emerges.
7. **Honest CI Reporting & Strict Quality Gate:** Every report MUST separately state: **Tests genuinely passed**, **Tests genuinely failed**, **Tests not executed** (with blocker), **Tests skipped/quarantined** (with reason), **Known unresolved defects**, **Temporary workarounds**, and **Remaining risks**. **NEVER** report `COMPLETE`, `VERIFIED`, or `FIXED` when a build fails, lint/tests fail or are skipped, or target runtime tests (e.g., JDK 17 Gradle / Android Emulator CI) could not execute—record `PARTIALLY VERIFIED` with exact blockers instead.

## 1. Repository & Stack Overview

- **Native Android App (`native/`)** — Primary production target:
  - Package / Identity: `applicationId = "io.github.mobinis.cairn"`, `namespace = "com.selfcarehero.nativeapp"`.
  - Build & Toolchain: AGP `8.7.3`, Kotlin `2.0.21`, KSP `2.0.21-1.0.28`, JDK `17`, `compileSdk = 36`, `targetSdk = 36`, `minSdk = 26`.
  - UI: **100% Jetpack Compose** (`composeBom = 2024.12.01`, Material 3 `1.3.1`), Navigation Compose `2.8.4` (`androidx.navigation.compose`, not Navigation 3).
  - Persistence & Security: Room `2.6.1` (schema version `5` under `native/app/schemas/`), DataStore Preferences, WorkManager, Android Keystore encryption, Biometric/PIN lock, Direct Boot alarm storage, R8 enabled for release (`isMinifyEnabled = true`, `isShrinkResources = true`).
  - Existing Test & Lint Stack: JUnit 4, `kotlinx-coroutines-test`, `androidx.room:room-testing`, Robolectric `4.14.1`, `androidx.test:core`, `androidx.test.ext:junit`, and Android Lint (`abortOnError = true`, `checkReleaseBuilds = false`).
  - **Formatter/Linter Status:** Android Lint (`:app:lintDebug`) is configured. No Kotlin formatter plugin (`ktlint`, `spotless`, or `detekt`) is currently installed—preserve existing Kotlin formatting style and do **not** add Gradle plugins or dependencies without verifying AGP/Kotlin/Compose compatibility first.
- **Native-only repository (since Phase 2 preview removal):** The React/Vite preview, root JS manifests/lockfiles, web CI steps, `docs/site/`, and Pages deployment were removed per Blueprint Prompt 2. See `docs/rebuild/DELETION_LOG.md`. Do not reintroduce a web preview or root Node package.
- **Installed Android Agent Skills (`.agents/skills/`)** — Tracked central directory containing all 12 `SKILL.md` files and 4 upstream repository licenses. See [`.agents/skills/README.md`](.agents/skills/README.md).

## 2. Build, Lint & Test Commands

Run Android Gradle commands from `native/` with JDK 17 and Android SDK 36 (note: Gradle/Kotlin daemons require ~4–6 GB available RAM; if an environment cannot run Gradle due to memory/SDK constraints, report the exact blocker rather than claiming tests passed):

```bash
# Focused unit test class or method (run during iteration and after simplification edits)
cd native && ./gradlew :app:testDebugUnitTest --tests "com.selfcarehero.nativeapp.<TestClass>" --no-daemon

# Full native unit test suite
cd native && ./gradlew :app:testDebugUnitTest --no-daemon

# Android Lint (debug)
cd native && ./gradlew :app:lintDebug -Pandroid.lint.checkTestSources=false --no-daemon

# Debug APK build
cd native && ./gradlew :app:assembleDebug --no-daemon

# Release APK build (R8/shrinking; requires signing config if assembling signed release)
cd native && ./gradlew :app:assembleRelease --no-daemon
```

For repository-wide static/inventory QA checks at repository root:

```bash
bash scripts/quality/run-qa.sh --tier 1
```

## 3. Mandatory Common Gate (Every Code Change & Check-In)

Apply this proportionate common gate on **every** code change before considering work complete or opening/updating a PR:

0. **Pre-Task Learning Review (Before Editing Code)**
   - Inspect [`docs/engineering/ENGINEERING_LESSONS.md`](docs/engineering/ENGINEERING_LESSONS.md), [`docs/quality/BUG_REGISTER.md`](docs/quality/BUG_REGISTER.md), [`docs/quality/TEST_GAPS.md`](docs/quality/TEST_GAPS.md), and existing regression tests for the affected area before implementing fixes or features.
   - If fixing a bug, complete the 11-point root-cause investigation and check whether related files share the same defective pattern (`Scope`).
1. **Simplify Changed Code**
   - Read and apply [`.agents/skills/chrisbanes/skills/skills/simplify-changes/SKILL.md`](.agents/skills/chrisbanes/skills/skills/simplify-changes/SKILL.md) to the changed diff.
   - Check the four concerns (helper reuse, simpler logic, wasted work, and clarity of abstractions). Follow the skill's report-only default unless local cleanup edits are authorized; if edits are made, rerun focused tests immediately afterward and verify behavior is unchanged.
2. **Formatter/Linter, Build & Focused Tests**
   - Always run `bash scripts/quality/run-qa.sh --tier 1` at repository root plus `:app:lintDebug`, `:app:assembleDebug`, and `:app:testDebugUnitTest` when JDK 17 + Android SDK are available.
   - Do not add unrelated app changes, paid services, or unchecked Gradle dependencies, and never use forbidden shortcuts to make failing checks appear green.
3. **Affected User Journeys & Device Verification**
   - Explicitly list every affected user journey (including applicable empty, loading, success, error, offline, low-energy, back-navigation, dark-theme, or font-scale states).
   - When an Android device or emulator and the `android` CLI are available, read and use [`.agents/skills/android/skills/devtools/android-cli/SKILL.md`](.agents/skills/android/skills/devtools/android-cli/SKILL.md) to install/launch `io.github.mobinis.cairn`, inspect layout/screenshots, and verify each affected journey.
   - When no device/emulator or `android` CLI is available, state that clearly as a blocked check—never imply device verification occurred or mark Android runtime changes `VERIFIED` / `FIXED`.
4. **Security-Risk Review**
   - Perform a brief security-risk check on **every** change (secrets/keys, sensitive logs, intent/URI validation, storage exposure, permissions, WebView absence).
   - Escalate to the full OWASP MASVS v2.0 checklist in [`.agents/skills/liuyi0808/android-review/skills/security-audit/SKILL.md`](.agents/skills/liuyi0808/android-review/skills/security-audit/SKILL.md) whenever a change touches **accounts, personal/health/journal data, storage (Room/DataStore/files/backups), cryptography/Keystore/PIN/biometrics, networking, permissions, WebViews, exported Android components, or release security**.
5. **Explicit Check-In Record & Knowledge Base Update**
   - Append a reusable lesson to [`docs/engineering/ENGINEERING_LESSONS.md`](docs/engineering/ENGINEERING_LESSONS.md) for every meaningful defect fixed and update [`docs/quality/BUG_REGISTER.md`](docs/quality/BUG_REGISTER.md) / [`docs/quality/TEST_GAPS.md`](docs/quality/TEST_GAPS.md) honestly (`VERIFIED` vs `PARTIALLY VERIFIED`).
   - Every PR description (using [`.github/pull_request_template.md`](.github/pull_request_template.md)) and agent handoff summary **must** record:
     - Prior engineering lessons reviewed and new lesson ID(s) added.
     - Which skills were read and applied (and why specialized skills were or were not applicable).
     - Honest breakdown of: tests/checks **passed**, **failed**, **not executed** (with blocker), **skipped/quarantined**, **unresolved defects**, **temporary workarounds**, and **remaining risks**.

## 4. Proportionate Specialized Skills

Load and apply these skills **only** when the changed code or risk profile calls for them. **Use Compose-only skills only for Jetpack Compose code** (never apply them to non-Compose code such as XML widgets, BroadcastReceivers, WorkManager workers, Room DAOs, or web files).

| Trigger / Change Area | Skill to Read & Apply | Key Constraints |
|---|---|---|
| **Any Jetpack Compose UI change** | [Compose UI testing patterns](.agents/skills/chrisbanes/skills/skills/compose-ui-testing-patterns/SKILL.md) | Compose-only. Prefer the smallest useful test type; test visible behavior, semantics, and interaction states. |
| **Any Jetpack Compose screen/insets/bar/IME change** | [Edge-to-edge Compose UI](.agents/skills/android/skills/system/edge-to-edge/SKILL.md) | Compose-only; Cairn uses `targetSdk = 36` (`>= 35`). Verify system bar contrast, insets without double padding, bottom controls, and keyboard behavior. |
| **Any Jetpack Compose UI or accessibility change** | [Enable Compose accessibility checks](.agents/skills/skydoves/android-testing-skills/compose/debug/enabling-accessibility-checks/SKILL.md) | Compose-only. Meaningful Accessibility Test Framework runs require API 34+ on a real device/emulator; Robolectric results are inconclusive. |
| **Adding test harnesses, test modules, or auditing test coverage** | [Android testing strategy and setup](.agents/skills/android/skills/testing/testing-setup/SKILL.md) | Keep Cairn's existing JUnit 4 / Robolectric / Room-testing stack where possible; verify AGP 8.7.3 & Kotlin 2.0.21 compatibility before modifying dependencies. |
| **Tablet, foldable, multi-window, or adaptive layout changes** | [Adaptive Compose UI](.agents/skills/android/skills/jetpack-compose/adaptive/SKILL.md) | Compose-only. Skill targets Jetpack Navigation 3; Cairn currently uses `androidx.navigation.compose` (`2.8.4`), so adapt layout/pane guidance without breaking existing navigation. |
| **Keyboard, Tab, arrow, D-pad, or desktop focus work** | [Compose focus navigation](.agents/skills/chrisbanes/skills/skills/compose-focus-navigation/SKILL.md) | Compose-only. Apply when non-touch focus traversal is in scope. |
| **Reusable Compose component or design-system API work** | [Compose component API design](.agents/skills/chrisbanes/skills/skills/compose-component-design/SKILL.md) | Compose-only. Apply when creating or refactoring shared components (`Modifier`, slots, state hoisting). |
| **Setting up or updating a CI Compose preview screenshot catalog** | [Capture Compose preview screenshots in CI](.agents/skills/skydoves/android-testing-skills/compose/preview/capturing-preview-screenshots-in-ci/SKILL.md) | Compose-only. Uses HotSwan + emulator/device; produces a browsable catalog rather than pixel-diff regression testing. |
| **Release shrinking, ProGuard/R8 keep rules, or APK size work** | [R8 configuration analyzer](.agents/skills/android/skills/performance/r8-analyzer/SKILL.md) | Targeted R8 analysis for release builds (`isMinifyEnabled = true`, `isShrinkResources = true`), not a general Gradle debugger. |
| **ViewModel, Room, Keystore or async companion store changes** | [Cairn Coroutines & StateFlow Safety](.agents/skills/cairn/coroutines-stateflow-safety/SKILL.md) | Keep `updateState` lambdas pure, guard startup hydration against write-seq overwrites, fail-closed Keystore on Android, cancel prior audio tracks. |
| **Compose layout, redesign, scroll, or styling changes** | [Cairn Compose Performance & Stability](.agents/skills/cairn/compose-performance-stability/SKILL.md) | Zero raw colors or `FontWeight.Black` outside `ui/theme/`, flat `LazyColumn` scroll, `imePadding()` inside inner container, 48dp hitboxes. |
| **AI agent, Gemini bot, or whole-app control changes** | [Cairn Mobile AI Agent Harness](.agents/skills/cairn/mobile-ai-agent-harness/SKILL.md) | Direct `x-goog-api-key` Gemini + OpenAI/Anthropic/local transport, `Freefall`/`OpenSky`/`Spacedive` autonomy modes, encrypted key vault, hard-alarm immutability. |
| **Security audits, bug hunts, URL/ZIP/storage hardening** | [Cairn Defensive Security & Bug Hunt](.agents/skills/cairn/defensive-security-bug-hunt/SKILL.md) | Strictly defensive audit across Android & web preview: strict URI parsing, ZIP bounds, AtomicFile, monotonic timers, prototype-pollution guards, honest privacy copy. |

## 5. Protected Invariants (Do Not Alter Unless Explicitly Requested)

Unless the task explicitly asks for it (and triggers the full `security-audit` skill plus migration/contract tests), do not modify:

- Room schema version `5` (`native/app/schemas/com.selfcarehero.nativeapp.data.AppDatabase/5.json`) or storage/vault version numbers.
- Backup encryption, PIN/biometric lock, or Android Keystore cipher implementations.
- Direct Boot alarm scheduling/storage or `AndroidManifest.xml` exported components/permissions.
- App identity (`io.github.mobinis.cairn`) or release signing configuration.

## 6. CI Reality & External Branch Protection Settings

**Important:** Coding-agent skills in `.agents/skills/` do **not** run automatically in GitHub Actions CI—there is no automated AI review runner wired into CI. Agents and human reviewers apply the skills locally and record the results in the PR checklist.

Deterministic verification runs automatically in GitHub Actions across three primary workflows:

- **Workflow `Repository Checks`** ([`.github/workflows/repo-checks.yml`](.github/workflows/repo-checks.yml)) → job **`verify-agent-skills`**
  - Runs on every `pull_request` and `push` to `main`/`master` (no path filter).
  - Executes `python3 .github/scripts/verify_agent_skills.py` to deterministically validate the installed `SKILL.md` files, 4 upstream license files, absence of pack wrapper markers, and local Markdown links across `AGENTS.md`, `.agents/skills/README.md`, and `.github/pull_request_template.md`.
- **Workflow `Native Android APK`** ([`.github/workflows/native.yml`](.github/workflows/native.yml)) → job **`build-native-apk`**
  - Runs on `pull_request` and `push` (`main`, `master`, `v*`) when `native/**`, `.github/workflows/native.yml`, or `.github/scripts/**` change (and on manual `workflow_dispatch`).
  - Runs Android identity validation, `:app:assembleDebug`, APK badging/zipalign/apksigner/Room-v5-schema/no-WebView verification, blocking `:app:testDebugUnitTest` unit tests, and blocking `:app:lintDebug` Android Lint (bypassable only via manual `workflow_dispatch` with `skip_tests: true`).
- **Workflow `Cairn QA & Cloud Android Emulator Lab`** ([`.github/workflows/cairn-qa-emulator.yml`](.github/workflows/cairn-qa-emulator.yml))
  - Runs static QA/web/Kotlin syntax/inventory/JVM tests, API 35 cloud Android emulator instrumentation (`--min-tests 80` across 84 `@Test` methods), aggressive chaos/deep-link/rotation/font-scale/Monkey stress testing, logcat + screenshot diagnostics, `BUG_LOG.md` crash triage, and automated GitHub Issue syncing (plus API 34/26 matrix).

To make these deterministic checks mandatory before merging into `main`, configure a **GitHub Repository Ruleset** (or classic Branch Protection rule) on `main`:

1. Go to **GitHub → Settings → Rules → Rulesets → New branch ruleset** (or **Settings → Branches → Branch protection rules** for `main`).
2. Target the default branch (`main`).
3. Enable **Require a pull request before merging** (so `.github/pull_request_template.md` is presented on every PR).
4. Enable **Require status checks to pass** and **Require branches to be up to date before merging**.
5. Add required status check(s) using the exact job names:
   - **`verify-agent-skills`** (runs on every PR, including docs/skills/CI-only PRs).
   - **`build-native-apk`** (note: because `native.yml` uses path filters for `native/**`, `.github/workflows/native.yml`, and `.github/scripts/**`, if you add `build-native-apk` as a required check on `main`, either only open PRs touching those paths or remove the `paths:` filter under `pull_request:` in `.github/workflows/native.yml` so GitHub does not leave non-Android PRs waiting for `build-native-apk`).

## 7. Persistent Project Memory (2026-12-25)

- **Native-only Android app:** This repository is now a **production-quality native Android app** under `native/` (Kotlin + Jetpack Compose). The old React/Vite preview (`src/`), root JS package files, `docs/site/`, and Pages workflows were removed in Phase 2 after porting unique playbook content natively (`LifeSkillsPlaybookParityTest`). Do not recreate a web companion.
- **UI/UX guidance:** Use the installed `ui-ux-pro-max` skill (`/root/.agents/skills/ui-ux-pro-max`) for visual design system, accessibility, interaction, responsive, and polish decisions. Apply it alongside the repo's existing design documents and protected invariants.
- **Repository cleanliness:** Delete verified unreferenced prototype junk/assets/screens rather than keeping dead weight; verify zero references and honest tests before removing. Do not commit local `node_modules/` or regenerated lockfiles that are not the source of truth.
- **Verification:** Local environment lacks JDK 17 / Android SDK / Gradle; Android compile/lint/unit/instrumentation/emulator verification must run through GitHub Actions CI and be reported honestly as PARTIALLY VERIFIED until CI passes.
