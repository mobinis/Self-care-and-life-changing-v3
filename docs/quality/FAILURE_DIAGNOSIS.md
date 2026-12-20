# Failure Diagnosis Guide

## 1. Workflow Issues Fixed in `.github/workflows/cairn-qa-emulator.yml`
| Defect Found in Prior Draft ZIP | Root Cause | Fix Applied |
|---|---|---|
| `android-actions/setup-android@v3` SDK failure | Fails with `Wrong version in preinstalled sdkmanager` (see `CI_FAILURE_ANALYSIS_AND_CORRECTIONS.md` §1) | Replaced with deterministic Google `commandlinetools-linux-11076708_latest.zip` + `actions/cache@v6` matching `.github/workflows/native.yml` |
| Empty `logcat.txt` & `dumpsys` artifacts | Separate step ran **after** `reactivecircus/android-emulator-runner@v2` had already killed the emulator | Moved `scripts/quality/collect-android-diagnostics.sh` **inside** `script:` using `set +e` / `GRADLE_RC=$?` before exit |
| Never ran on `main` | Trigger branch was hardcoded to `qa/cloud-emulator-foundation` | Updated `push:` and `pull_request:` triggers to `branches: [main]`, added `api_level` `26`/`34`/`35` + nightly compatibility matrix |
| Compile failure in `CairnPersistenceMigrationAndRecoveryInstrumentationTest.kt:70` | Unescaped double quotes inside Kotlin string literal: `assertEquals("{"v":25,"coins":42}", ...)` | Converted to raw triple-quoted string `"""{"v":25,"coins":42}"""` and added regex guard in `scripts/quality/validate-test-inventory.py` |

## 2. Artifact Triage Order When Emulator Job Fails
1. Download `cairn-emulator-smoke-api35-<run_id>` (or matrix artifact).
2. Read `instrumentation-summary.md` first — identifies missing/failed/skipped cases.
3. Read `crash-triage.txt` — pre-filtered `FATAL EXCEPTION`, `ANR`, `OutOfMemoryError`, `SecurityException`.
4. Inspect `final-screen.png` for unexpected dialogs (ANR, permission prompt, lock screen, wrong tab).
5. Inspect `logcat.txt`, `activities.txt`, `alarms.txt`, `notifications.txt`, and `meminfo.txt`.
6. Check `run-meta.txt` for `gradle_exit_code`, device API level, and model.
