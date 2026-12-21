# Cairn Android Emulator QA Pipeline Report

**Baseline Inspected:** Commit `cca1ef6` · Failing GitHub Actions Run `#13` (`50749832649`)  
**Status:** **PARTIALLY VERIFIED** *(static, YAML, shell syntax, and Python self-tests pass in this sandbox; JDK 17 Gradle compilation, Android Lint, and live emulator runs require GitHub Actions CI)*

---

## 1. Run #13 Root-Cause Diagnosis (`:app:compileDebugAndroidTestKotlin`)

All three compiler errors blocking Run `#13` were **outdated callers inside `androidTest`**, not production API regressions:

| Test File & Line | Failure | Verified Production Signature | Fix Applied |
|---|---|---|---|
| `CairnAiProvidersAndAdversarialInstrumentationTest.kt:205-209` | `customRedactions` passed as parameter to `CloudAiHubEngine.buildPreflightContextDiff(...)` | `buildPreflightContextDiff(state: AppState, policy: CloudContextSharePolicy)` (`CloudAiHubEngine.kt:849-852`); `customRedactions` is a property on `CloudContextSharePolicy` (`CloudAiHubEngine.kt:134`) | Moved `customRedactions = listOf(fakeSecret)` inside `CloudContextSharePolicy(...)` |
| `CairnPersistenceMigrationAndRecoveryInstrumentationTest.kt:208` | `nowMs` passed to `store.loadSnapshotResult(...)` | `fun loadSnapshotResult(): DirectBootLoadResult<DirectBootAlarmSnapshot>` (`DeviceProtectedAlarmStore.kt:309`) | Called `store.loadSnapshotResult()` with zero arguments |
| `CairnWholeAppDataAndPersistenceVariationsInstrumentationTest.kt:69-72` | `getStateVaultSync()` unresolved (causing cascading errors on `rawRow!!.fullStateJson`) | `SanctuaryDao.getPrimaryVaultSync(): StateVaultEntity?` (`SanctuaryDao.kt:42`); `fullStateJson` IS valid on `StateVaultEntity` (`Entities.kt:150`) | Renamed `getStateVaultSync()` → `getPrimaryVaultSync()` |

### Bonus Real Defect Uncovered During Inspection
- **`N-BUG-22` (`MainActivity.kt:171, 400`):** `EXTRA_OPEN_ROUTE` passes through `SAFE_NAV_EXTRA_REGEX = Regex("^[a-z0-9_]{1,48}$")`, which strips `:` and `/`, making the `if (pendingRoute.startsWith("plugin://"))` handler at line `400` unreachable via `EXTRA_OPEN_ROUTE`. Left unchanged in production to keep this mission narrowly scoped; tracked in `docs/quality/BUG_REGISTER.md` and `docs/quality/TEST_GAPS.md`.

---

## 2. Rebuilt Independent Workflow Graph (`.github/workflows/cairn-qa-emulator.yml`)

```text
  build-app-apk (:app:assembleDebug)
        ├──► emulator-app-exploration (API 35: real UI exploration + strict Monkey)
        │       └── runs even if build-test-apk fails!
        │
  build-test-apk (:app:assembleDebugAndroidTest)
        │
  [build-app-apk + build-test-apk]
        ├──► instrumentation-smoke (API 35: 84 @Test methods, zero-Gradle ADB)
        └──► instrumentation-matrix (API 34 & API 26, fail-fast: false)

  static-and-unit (skills, Kotlin syntax, policy, inventory, Web, JVM, JaCoCo, Lint)

  ALL 6 LANES ──► qa-quality-gate (if: always(), exits non-zero on ANY non-success required lane)
```

Key pipeline fixes:
- **Decoupled APK compilation:** `:app:assembleDebug` and `:app:assembleDebugAndroidTest` run in separate jobs so test compile drift never blocks app-only emulator exploration.
- **No silent cancellations of deep runs:** `concurrency` cancels superseded PR commits only (`cancel-in-progress: ${{ github.event_name == 'pull_request' }}`); `push`, `schedule`, and `workflow_dispatch` runs keep distinct groups and finish.
- **Truthful final gate:** `qa-quality-gate` publishes exact per-lane status (`success`/`failure`/`skipped`/`cancelled`) and fails loudly if any required lane did not succeed. Zero `continue-on-error: true` masking.
- **`native.yml` unchanged (manual-only):** Still uses `workflow_dispatch:` with `publish-release` gated on `tests_verified == true`.

---

## 3. Emulator Exploration & Evidence Upgrades

- **`scripts/quality/verify_uiautomator_screen.py` (NEW, self-tested):** Parses Android `uiautomator dump` XML to reject blank screens, wrong foreground packages, malformed XML, OS crash/ANR dialogs (`"keeps stopping"`, `"isn't responding"`, `"Close app"`), and wrong destinations against exact `TodayNavigationEngine.resolveRouteMeta()` titles for all 12 `SanctuaryRoute`s and 14 `GrowthHub`s.
- **`scripts/quality/run-aggressive-emulator-chaos.sh`:**
  - Replaced `pidof`-only `"alive"` checks with `verify_screen_state` (`uiautomator dump` + `verify_uiautomator_screen.py`).
  - Removed silent `|| true` masking from required ADB commands (`run_checked_adb` records exact exit code, command, stderr snippet, sequence ID, API level, and commit SHA).
  - Properly single-quotes hostile adversarial payloads (`<script>`, `""`, `../../etc/passwd`, `javascript:alert(1)`, `plugin://...`) for remote Android `sh` and resets via `am force-stop` before each payload to prove safe fallback to `today`.
  - Captures screenshots for all 12 routes, key hubs (`life_atlas`, `body`, `mindmap`, `virtues`), `font_scale=2.0`, landscape rotation, dark mode, post-process-death relaunch, and up to 40 failures.
  - Checks `adb logcat` delta after every phase for newly emitted Cairn crashes, ANRs, or `SecurityException`s.
  - **Removed `--ignore-security-exceptions` from Android Monkey**; logs reproducible `MONKEY_SEED` and exact replay command in `chaos-meta.json` and `chaos-summary.txt`.
- **`scripts/quality/collect-android-diagnostics.sh`:** Replaces silent `|| true` with explicit `diagnostics-errors.txt` logging (`DIAG_FAILED:<label>:rc=<rc>`), adds `ui-dump-final.xml`, and flags `SecurityException` lines in `crash-triage.txt`.

---

## 4. What Is Actually Verified vs Unverified

| Area | Status | Notes |
|---|---|---|
| 3 Run #13 `androidTest` fixes | **Static checked — NOT compiled** | Requires JDK 17 Gradle `:app:compileDebugAndroidTestKotlin` in GitHub Actions |
| Workflow YAML & job graph | **PASS (local parse)** | All 3 workflows parsed and validated structurally; live Actions execution pending push |
| `verify_uiautomator_screen.py` | **PASS (`--self-test`)** | Synthetic XML fixtures cover valid match, wrong destination, ANR dialog, blank UI, wrong package, malformed XML |
| `run-aggressive-emulator-chaos.sh` & `collect-android-diagnostics.sh` | **PASS (`bash -n`) — NOT run on emulator** | Inline `android-emulator-runner` blocks also checked with `/bin/sh -n`; requires KVM Android emulator in CI |
| Live API 35 / 34 / 26 emulator runs | **NOT EXECUTED** | Blocked in sandbox (no JDK 17, Android SDK 36, `adb`, or `/dev/kvm`) |
| `MainActivity.kt` `plugin://` route extra (`N-BUG-22`) | **OPEN** | Documented only; unchanged to avoid altering `MainActivity` security validation outside mission scope |
