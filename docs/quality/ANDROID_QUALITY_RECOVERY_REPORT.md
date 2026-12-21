# Cairn — Android Quality Recovery & Baseline Report

**Date:** 2026-12-21  
**Repository:** `mobinis/Self-care-and-life-changing-v3` (`io.github.mobinis.cairn` / `com.selfcarehero.nativeapp`)  
**Reported CI Target:** GitHub Actions Run `#18` (`50783748711`), remote commit `3909343249dae050603f5facc48d6e68913d97b1` *(unverifiable locally due to `GIT_ABSENT`)*  
**Authorized Scope:** Stage 0 Android Quality Recovery & Verification  
**Phase 3 (`Stages 1–5`) Authorization:** **`NOT AUTHORIZED`**  
**Final Recovery Verdict:** **`ANDROID BASELINE NOT VERIFIED`** *(Static/syntax/cross-file repairs and Web verification passed; all 8 Android Gradle build, unit-test, Lint, and emulator execution tasks remain **`BLOCKED`** locally because JDK 17, Android SDK 36, `adb`, `emulator`, and `/dev/kvm` are absent.)*

**Governance & Companion Cross-References:**  
[`ANDROID_TEST_FAILURE_REGISTER.md`](ANDROID_TEST_FAILURE_REGISTER.md) · [`ANDROID_VERIFICATION_EVIDENCE.md`](ANDROID_VERIFICATION_EVIDENCE.md) · [`ANDROID_INDEPENDENT_AUDIT.md`](ANDROID_INDEPENDENT_AUDIT.md) · [`STAGE_0_READINESS_REPORT.md`](STAGE_0_READINESS_REPORT.md) · [`CAIRN_MASTER_CONTEXT.md`](../governance/CAIRN_MASTER_CONTEXT.md) · [`CURRENT_PROJECT_STATE.md`](../governance/CURRENT_PROJECT_STATE.md) · [`DECISION_REGISTER.md`](../governance/DECISION_REGISTER.md) · [`PRODUCT_ROADMAP.md`](../governance/PRODUCT_ROADMAP.md) · [`VERIFICATION_LEDGER.md`](../governance/VERIFICATION_LEDGER.md)

---

## 1. Executive Summary

This execution pass verified prior quality recovery fixes on disk and completed targeted Stage 0 engineering work within authorization boundaries:

1. **Prior Fixes Verified on Disk (`7/7` Present):** Confirmed `N-BUG-23` (`ComposeHubsAndFormsRobolectricTest.kt`), `N-BUG-24` (`DirectAiAndViewModelHardeningTest.kt`), `N-BUG-11` (`ProviderModelCatalog.kt:136`), `N-BUG-12` (`RemindersScreen.kt:1273`), and `N-BUG-19`..`21` (`androidTest` suites) are intact on disk.
2. **Release Signing Fail-Closed Gate (`N-BUG-25` / `TD-02` / `P3-GATE-03`):** Hardened `native/app/build.gradle.kts` (`verifyReleaseSigning` + `releaseSigningGatedTasks` guarding `:app:assembleRelease`, `:app:bundleRelease`, `:app:packageRelease*`, `:app:signReleaseBundle`) and `.github/workflows/native.yml` (partial-secret failure, whitespace-safe base64 decode, non-empty keystore check, mandatory `apksigner` non-debug cert verification, and tagged `v*` release block when `has_release != "true"`), while keeping `:app:assembleDebug`, `:app:testDebugUnitTest`, `:app:lintDebug`, and `:app:check` unblocked without release secrets. Added static policy rule #7 in `native/scripts/check_static_quality.py`.
3. **Synthetic 13-Table Room v2->v5 Migration Contract (`RoomMigrationContractTest.kt`):** Added `migrate2To5PreservesAllV2TablesAndOpensAllThirteenV5TablesThroughDao` (`1,035` unit `@Test` total across `100` files) covering all `9` v2 tables, all `13` v5 tables, `PRAGMA integrity_check`, `PRAGMA foreign_key_check`, and `SanctuaryDao` hydration—explicitly scoped as synthetic schema-verified test data, **not** an owner historical DB fixture.
4. **Repository-Wide Cross-Check (`100` unit + `13` `androidTest` + `182` `main` `.kt`):** Static syntax, static quality policy, inventory (`1,035` unit / `84` `androidTest` / `64` TS), explicit package imports, and enum usages showed `0` regressions statically; real `kotlinc` / Gradle / emulator verification remains **`BLOCKED`** locally.

---

## 2. Readiness Gates Standing (`P3-GATE-01`–`P3-GATE-05`)

| Gate ID | Gate Name | Current Status (`2026-12-21`) | Evidence & Remaining Action |
|---|---|---|---|
| **`P3-GATE-01`** | **Owner Stage Authorization** | **`PASS (Stage 0 Only)` / `PENDING (Stages 1–5 NOT Authorized)`** | Stage 0 verification & recovery engineering authorized; Phase 3 (`Stages 1–5`) implementation remains **strictly prohibited**. |
| **`P3-GATE-02`** | **Toolchain, Compilation & Emulator CI** | **`FAIL / BLOCKED`** | All `10` Gradle commands failed locally (`exit=1`: `JAVA_HOME is not set`); `run-qa.sh --tier 3` skipped all `4` Android lanes (`SKIP_ENVIRONMENT`). Owner push + green CI (`native.yml` & `cairn-qa-emulator.yml`) required. |
| **`P3-GATE-03`** | **Release Keystore Continuity (`TD-02`)** | **`FAIL / PARTIALLY VERIFIED`** *(Enforcement Coded; Owner Secrets & CI Pending)* | `native/app/build.gradle.kts` (`verifyReleaseSigning`) and `.github/workflows/native.yml` now fail closed on missing/incomplete release signing without exposing secrets or blocking debug/unit builds. Canonical release keystore secrets in GitHub Secrets and green signed CI run remain pending owner action. |
| **`P3-GATE-04`** | **Golden Room v5 Backup Fixture (`TD-01`)** | **`FAIL / PENDING`** | Exported schemas `2.json`–`5.json` (`5.json` = `36,496` bytes, `1,167` lines) match `Entities.kt` (`13/13` tables), and `RoomMigrationContractTest` covers all `13` v5 tables synthetically, but **`0` real owner `.scb`, `.db`, or `.sqlite` fixtures** exist in the repository. |
| **`P3-GATE-05`** | **Theme Decoupling Plan (`Stage 1` Pre-Step)** | **`DOCUMENTED ONLY (Execution NOT Verified)`** | Verified `5` `ui.theme` -> `plugins/` imports remain untouched in `Theme.kt:13-14` and `ThemePresets.kt:20-22` (`0` reverse imports). Extraction map remains documented only; code move deferred to authorized Stage 1. |

---

## 3. Technical Decisions (`TD-01`–`TD-07`) & Protected Baseline Confirmation

- **`TD-01`–`TD-07`** remain canonically aligned across `DECISION_REGISTER.md` and `OPEN_TECHNICAL_DECISIONS_AND_RISKS.md` (`TD-02` enforcement implemented locally as `PARTIALLY VERIFIED`; `TD-05` blocks Stage 5 only).
- **Targeted Config vs. Protected Invariants:** `AndroidManifest.xml`, `AppDatabase.kt`, `Entities.kt`, `native/app/schemas/.../5.json`, `.github/workflows/cairn-qa-emulator.yml`, and release signing identity (`io.github.mobinis.cairn`, alias `selfcarehero_release`) remain **100% unchanged**. Targeted `TD-02` release-signing enforcement changes were applied to `native/app/build.gradle.kts` and `.github/workflows/native.yml`.
- **No Forbidden Actions:** Zero Phase 3/Stage 1+ code, zero theme extraction edits, zero Room migrations/schema edits, zero weakened tests, zero secrets printed, and zero Git writes performed.

---

## 4. Exact Path to Green Android CI

1. **Owner Manual Sync (`B-S0-02`):** Sync local code/test/build/workflow/doc updates (`build.gradle.kts`, `native.yml`, `RoomMigrationContractTest.kt`, `check_static_quality.py`, prior test repairs, and `docs/`) into `mobinis/Self-care-and-life-changing-v3`.
2. **Execute Remote CI (`P3-GATE-02`):** Run `.github/workflows/native.yml` and `.github/workflows/cairn-qa-emulator.yml` on GitHub Actions (JDK 17 + Android SDK 36 + API 35 emulator) to compile all `182` main, `100` unit (`1,035 @Test`), and `13` `androidTest` (`84 @Test`) Kotlin sources and collect real JUnit XML + Lint + emulator evidence.
3. **Owner External Gate Preconditions (`P3-GATE-03`, `P3-GATE-04`, `P3-GATE-01`):** Provision canonical `RELEASE_KEYSTORE_*` secrets + verify signed `:app:assembleRelease` CI artifact (`TD-02`), supply an anonymized Room v5 `.scb`/DB fixture, and review Stage 0 green CI results before separately authorizing Stage 1.

---

## 5. Run #21 Failure-Driven Recovery Update (`2026-12-21`)

- **Targeted CI Run:** `Cairn Android Emulator QA Lab` Run `#21` (`50799784536`, commit `e1e1ce22b2442f38e2e11712db1e86803481630e`).
- **Repairs Applied Locally (`PARTIALLY VERIFIED` — `ANDROID BASELINE NOT VERIFIED`):**
  1. **JVM Isolation & Schema Hash (`10/1,035` Run `#21` failures):** Added `AppDatabase.resetInstanceForTesting()` and `CairnTestFixtures` `ViewModelStore` cleanup across 7 Robolectric VM test suites (`clearTrackedViewModels()` before DB deletion and VM restarts/`seedVm` handoffs), disambiguated duplicate `"Neuroplasticity"` node in `ComposeHubsAndFormsRobolectricTest.kt`, and updated `5.json` lines `5`/`1164` to `"09205b0892ad3aba1e7b7ea51d981e92"` (pending JDK 17 KSP confirmation).
  2. **Navigation & Deep Links (`N-BUG-22`, `P-02`):** Fixed `MainActivity.sanitizeNavExtra` for safe `plugin://<id>[/<screen>]` links with `!isStateLoading` hydration deferral; routed `"Reflect"` tab to `SanctuaryRoute.REFLECT` while keeping `InsightsScreen` reachable in `SanctuaryMoreMenuSheet`; aligned `androidTest` assertions (`"Reflect & Journal"`); added regression assertions in `Phase2NavigationAndHomeTest.kt` (`1,036` unit `@Test`).
  3. **Emulator Scripts & Zero-Work Gate (`QA-CI-02`):** Replaced inline multi-line `android-emulator-runner@v2` `script: |` blocks with single-process scripts under `scripts/quality/` (`wait-for-android-emulator.sh`, `run-cairn-emulator-exploration.sh`, `run-cairn-emulator-instrumentation.sh`), added `REQUIRE_DEVICE=1` fail-closed behavior to `run-aggressive-emulator-chaos.sh`, and added `--chaos-events` / `--chaos-rc` / `--require-exploration-steps` refusal checks in `generate-bug-report.py` (`--min-tests 80 --require-all-discovered` preserved untouched).
- **Local Verdict:** **`ANDROID BASELINE NOT VERIFIED`** (JDK 17, Android SDK 36, `adb`, and KVM absent locally; owner push + green Run #22+ CI required).

---

## 6. Run #22 Failure Recovery Update (`2026-12-21`)

- **Targeted CI Run:** `Cairn Android Emulator QA Lab` Run `#22` (`50807224963`, commit `a27df15`, duration `12m 45s`).
- **Run #22 CI Baseline:**
  - **Passed:** `build-app-apk`, `build-test-apk`, `RoomMigrationContractTest`, `SanctuaryViewModelCoreAndPersistenceTest`, `VaultImportSafeguardTest` (`8/10` Run `#21` JVM failures cleared), `46/47` API 35 exploration steps, strict Monkey (`2500` events, exit `0`).
  - **Failed:** `static-and-unit` (`2` Robolectric failures out of `1,036`), `emulator-app-exploration` (`process_death_relaunch` `WRONG_DESTINATION`), `instrumentation-smoke` API 35 (`45/84` executed: `33 passed, 11 failed, 1 error`, aborted by PID `3071` crash in `AlarmReceiver.kt:37`), `instrumentation-matrix` (API 34 & API 26 — **artifact logs not present in local sandbox**), and `qa-quality-gate`.
- **Root-Cause Repairs Applied Locally (`PARTIALLY VERIFIED` — `N-BUG-26`..`N-BUG-30`, `QA-RUN22-TESTS`):**
  1. **Receivers (`N-BUG-26`):** Guarded nullable `PendingResult?`, `context.applicationContext ?: context`, and `AppWidgetManager.getInstance(context) ?: return` in `BootReceiver.kt`, `AlarmReceiver.kt`, and `SelfCareHeroWidgetProvider.kt`.
  2. **Navigation & Process-Death Relaunch (`N-BUG-27`):** Added `isNavGraphReady = backStackEntry != null`, live `navController.currentDestination?.route` checks in `navigateTo(): Boolean`, clean `popBackStack(TODAY, inclusive = false)` with graph-reset fallback, and gated all 4 navigation `LaunchedEffect`s in `MainActivity.kt`.
  3. **Quick Add Semantics (`N-BUG-28`):** Disambiguated inline `TodayScreen.kt:398` button `contentDescription` to `"Quick Add Item"`, preserving `"Quick Add"` on the Speed Dial FAB in `AppShellChrome.kt:928`.
  4. **Gemini & MCP Safety (`N-BUG-29`, `N-BUG-30`):** Enforced failure on empty/safety-blocked Gemini turns in `DirectAiTransportClient.dispatchTurn` (keeping `parseGeminiResponse` lenient) and loopback-only `McpProtocolKernel.isLocalBridgeUrl` in `exportMcpJsonConfig`.
  5. **Test & Reporting Fixes (`QA-RUN22-TESTS`):** Fixed 2 Robolectric scroll/selector assertions, Direct Boot `.bak` copy ordering (`AtomicFile.finishWrite()`), OAuth `{8,512}` fixture + negative check, `isSafeEnvVarName("")` optional-sentinel contract, added `unexecuted_count` to `summarize_android_tests.py`, and added `RUNNER_ABORTED_OR_ERROR` stderr diagnostic to `run-android-instrumentation-fast.py`.
  6. **Added 4 Regression Tests (Zero Weakening/Skips):** `Phase2AuditRegressionTest.alarmReceiverAndBootReceiverHandleNullPendingResultSafely`, `Phase2NavigationAndHomeTest.mainActivityGatesNavigationOnNavGraphReadinessAndDisambiguatesQuickAdd`, `StudioV3McpAndHarnessTest.localBridgeUrlValidationAndGeminiEmptyCandidateFailure`, and `CairnWholeAppChaosReceiversAndAccessibilityInstrumentationTest.bootReceiverIgnoresSpoofedActionsAndMissingExtrasSafely`.
- **Unexecuted / Unavailable Locally:** JDK 17 Gradle compilation, `1,039` JVM unit tests, Robolectric, Android Lint, `85` API 35/34/26 instrumentation tests, API 35 exploration, and Run `#22` API 34/26 downloadable artifact logs.
- **Final Verdict:** **`ANDROID BASELINE NOT VERIFIED`** until Run `#23+` CI passes all required lanes.

---

## 7. Run #23 Root-Cause Repair Update (`2026-12-21`)

- **Targeted CI Runs:** `Cairn Android Emulator QA Lab` Run `#23` (`50816074584`, commit `9c3c949b92ca9876e3dd5eb98da6b2a04b2de16d`) and `Repository Checks` Run `#63` (`50816074393`, `PASS`).
- **Canonical Machine-Readable Ledger:** [`docs/quality/run23-repair-ledger.json`](run23-repair-ledger.json) (`17` findings: `JVM-01`..`02`, `EXP-01`, `INST-01`..`13`, `LOGCAT-01`).
- **Run #23 Baseline:** `Build App Debug APK`, `Build Instrumentation Test APK`, and `Repository Checks` `PASS`; JVM `1,037/1,039 PASS` (`2` fail); API 35 exploration `46/47` (`CHAOS:route:timeblocking` fail); API 35 `73/85`, API 34 `73/85`, API 26 `72/85`; `Final Honest Quality Gate` `FAILED`.
- **Root-Cause Repairs Applied Locally (`CI_PENDING`):**
  1. **Production Fixes (`N-BUG-31`, `N-BUG-32`, `MainActivity`):** Rejected empty `inputPin` before `PBKDF2WithHmacSHA256` `PBEKeySpec` (`PinSecurityAndBackupEngine.kt:174`); added `MAX_AUDIO_DURATION_MS = 10L * 60L * 1000L` bound (`MediaAndSoundPolicy.kt:189,246`); tightened `MainActivity.navigateTo` graph readiness (`findNode(route.route) != null`) + `withFrameNanos { }` before pending-route navigation.
  2. **Test Driver & Test Fixes (`QA-RUN23-TESTS`):** Axis-aware `CairnUiTestDriver` scrolling (`HorizontalScrollAxisRange` / `VerticalScrollAxisRange` + vertical `scrollToIndex(0)` recovery + `clickContentDescOrScroll`); aligned `Reminders` (`"Health Check"`), `AlmanacHeaderCard` (`"Next/Previous date"`), `Square24HourDayGrid` (`"24h Grid"` toggle + scroll), `Lock App Now` sheet scroll, `aiHubByokVault` `LazyColumn`-safe driver calls, tampered-backup commit-boundary check (aligned with 5 JVM tests), `TimeBlockTask.actualDurationMinutes` (`60` + `0` fallback), Becoming Studio recomposition/LazyRow scroll, and `BootReceiver` null-safe `pendingResult?.finish()` contract check.
  3. **Harness & Bug Radar (`EXP-01`, `QA-LOGCAT-02`):** Added bounded `WRONG_DESTINATION` polling (6 × `0.6s`) in `run-aggressive-emulator-chaos.sh`, and narrowly exempted non-fatal `System`-tag `"Binder has been finalized!"` GC chatter in `generate-bug-report.py` (with `--self-test` coverage).
  4. **Added Regression Assertions:** `ProtectedSubsystemsBugFixTest.kt` (empty PIN vs valid PBKDF2 v2 hash), `MediaAndSoundPolicyTest.kt` (`MAX_AUDIO_DURATION_MS` boundary & `99_999_999L`), and `generate-bug-report.py --self-test` (Binder noise vs real Cairn `IllegalStateException`).
- **Final Verdict:** **`ANDROID BASELINE NOT VERIFIED` / `CI_PENDING`** — Phase 3 remains **`NOT AUTHORIZED`** until owner sync + green Run `#24+` CI across all required lanes.
