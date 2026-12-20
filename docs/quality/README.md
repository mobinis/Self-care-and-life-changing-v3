# Cairn QA System & Cloud Android Emulator Lab

Entry point for Cairn (`io.github.mobinis.cairn`, `v3.6.0`, `versionCode = 37`) quality assurance.

## Quick Run
```bash
bash scripts/quality/run-qa.sh
```
The script reports honest statuses (`PASS`, `FAIL`, `SKIP_ENVIRONMENT`) and never fakes missing JDK/SDK/emulator execution.

## Cloud Android Emulator CI
- Workflow: [`.github/workflows/cairn-qa-emulator.yml`](../../.github/workflows/cairn-qa-emulator.yml)
- Triggers: `push` on `main`, `pull_request` to `main`, `workflow_dispatch` (API `35`/`34`/`26` + optional compatibility matrix), and daily `schedule` at `04:20 UTC`.
- SDK Setup: Deterministic Google `commandlinetools-linux-11076708_latest.zip` + `actions/cache@v6` (mirrors `.github/workflows/native.yml`; avoids broken `android-actions/setup-android@v3`).
- Evidence: `scripts/quality/collect-android-diagnostics.sh` captures Logcat, `dumpsys`, memory info, crash triage, and final screen PNG **inside** `android-emulator-runner@v2` before emulator teardown.
- Summary Gate: `native/scripts/summarize_android_tests.py` enforces `--min-tests 20 --require-all-discovered`.

## Current Verified Counts (Static Source Scan)
| Layer | Files | Test Cases / `@Test` | Status in gVisor Sandbox |
|---|---:|---:|---|
| Kotlin JVM Unit Tests (`native/app/src/test/java`) | 96 | 1013 | `SKIP_ENVIRONMENT` (no JDK/SDK) |
| Android Instrumentation (`native/app/src/androidTest/java`) | 7 (6 test classes + 1 helper) | 22 | `SKIP_ENVIRONMENT` (no JDK/SDK/KVM) |
| Web Engine Tests (`src/engines/__tests__`) | 10 | 50 | `PASS` via `npm test` |

## Documentation Index
- [FEATURE_INVENTORY.md](FEATURE_INVENTORY.md) — Core surfaces & existing deep inventory links
- [TEST_STRATEGY.md](TEST_STRATEGY.md) — Layered verification pyramid & CI gating
- [TEST_MATRIX.md](TEST_MATRIX.md) — Mapping real tests to features and risk tiers
- [DEVICE_MATRIX.md](DEVICE_MATRIX.md) — Emulator API levels & physical-device priorities
- [FAILURE_DIAGNOSIS.md](FAILURE_DIAGNOSIS.md) — Workflow & test failure triage guide
- [BUGS.md](BUGS.md) — Confirmed defects fixed and verified
- [KNOWN_GAPS.md](KNOWN_GAPS.md) — Honest blocked checks & uncovered surfaces
- [RELEASE_QA_CHECKLIST.md](RELEASE_QA_CHECKLIST.md) — Pre-release sign-off checklist

## Existing Reference Docs
- [CAIRN_WHOLE_APP_INVENTORY.md](CAIRN_WHOLE_APP_INVENTORY.md)
- [CAIRN_REQUIREMENTS_TRACEABILITY.md](CAIRN_REQUIREMENTS_TRACEABILITY.md)
- [CI_FAILURE_ANALYSIS_AND_CORRECTIONS.md](CI_FAILURE_ANALYSIS_AND_CORRECTIONS.md)
- [cairn_qa_test_catalogue.json](cairn_qa_test_catalogue.json)
