# Cairn — Permanent Verification Ledger

**Honesty Rule:** Never mark any check `VERIFIED` if its underlying environment did not execute, if assertions were synthetic/source-text only, or if a downstream runner failed. Separate **Static Analysis**, **Compilation**, **Unit Tests**, **Instrumentation Tests**, **Emulator Execution**, **Physical-Device Verification**, and **Real User-Journey Verification**.

---

## 1. Authoritative Verification History Ledger

| Date | Check Type | Exact Command / Runner | Environment | Source State / Commit | Result | Counts & Details | Failures / Skips / Blockers & Limits |
|---|---|---|---|---|---|---|---|
| **2026-12-20** | **Unit Tests (Web Engine)** | `npm test` | Local container (`Node v22.24.0`, `npm 10.9.9`) | Local workspace (`GIT_ABSENT`) | **`VERIFIED` (Engine logic only)** | `13` test files, **`64 / 64 PASS`** (`2,042.89 ms`) | Proves pure TS logic only; does **not** verify React DOM rendering, mobile layout, browser `localStorage`, or Playwright E2E. |
| **2026-12-20** | **Static Analysis & Inventory** | `bash scripts/quality/run-qa.sh --tier 1` | Local container (`Python 3.11.2`, `Node v22.24.0`) | Local workspace (`GIT_ABSENT`) | **`VERIFIED` (Static/Web only)** | `7/7 PASS`: `verify_agent_skills.py`, `check_kotlin_syntax.py` (295 `.kt`), `check_static_quality.py`, `validate-test-inventory.py` (`1,034` unit / `84` `androidTest` / `64` TS), Web `tsc`, `npm test` | Python regex syntax check is **not** `kotlinc`; cannot catch Kotlin type/override/exhaustiveness errors. |
| **2026-12-20** | **Script Syntax & Self-Tests** | `bash -n scripts/quality/*.sh`, `/bin/sh -n` on runner scripts, `verify_uiautomator_screen.py --self-test`, `run-android-instrumentation-fast.py --self-test`, `generate-bug-report.py --self-test`, `node --check sync-bugs-to-github-issues.js` | Local container | Local workspace (`GIT_ABSENT`) | **`VERIFIED` (Syntax & Synthetic fixtures only)** | All exited `0` | Self-tests use **hand-crafted synthetic XML/log fixtures** — NOT real Compose `uiautomator dump` output or real emulator runs. |
| **Prior CI Run `#10`** | **Compilation (Android Main)** | `./gradlew :app:compileDebugKotlin` (`Cairn Android Emulator QA Lab #10`) | GitHub Actions CI | Commit `c087a38` | **`FAILED`** | `0` JUnit XML tests executed | Failed on `ProviderModelCatalog.kt:128` (`when` exhaustiveness, `N-BUG-11`) & `RemindersScreen.kt:1271` (`viewModel` scope, `N-BUG-12`). Both patched on local disk later, **uncompiled locally**. |
| **Prior CI Run `#13`** | **Compilation (AndroidTest) + Emulator** | `:app:compileDebugAndroidTestKotlin` (`Cairn Android Emulator QA Lab #13`, run `50749832649`) | GitHub Actions CI | Commit `cca1ef6` | **`FAILED` / `SKIPPED`** | APK build job **`FAILED`**; `Emulator Smoke & Chaos` and `Compatibility Matrix` **`SKIPPED`** | 3 API-drift compile errors (`N-BUG-19`..`N-BUG-21`). Local disk fixes written, **uncompiled locally**; `.git` absent prevents confirming commit match. |
| **2026-12-20** | **Compilation / Unit / `androidTest` / Emulator (Android)** | `:app:compileDebugKotlin`, `:app:assembleDebug`, `:app:assembleRelease`, `:app:lintDebug`, `:app:testDebugUnitTest`, `:app:compileDebugAndroidTestKotlin`, `adb install` | Local container | Local workspace (`GIT_ABSENT`) | **`BLOCKED`** | `0` Kotlin files compiled; `0 / 1,034` JVM `@Test` executed; `0 / 84` `androidTest` executed | **Blockers:** `java`, `javac`, `kotlinc`, `gradle`, `adb`, `emulator`, `JAVA_HOME`, `ANDROID_HOME`, and `/dev/kvm` are all **absent**. |
| **2026-12-20** | **Trust Audit of Existing Android Tests** | Direct source audit (`TEST_TRUST_AUDIT.md`) | Local container | Local workspace | **`VERIFIED` (Audit Complete)** | `86 / 1,034` (`8.3%`) JVM tests read `.kt`/manifest text; `123` `androidTest` calls duplicate JVM engines; `0` UI-driven `am kill` process-death tests; `T-01`..`T-09` false-pass patterns logged | Proves test inventory counts (`1,034` / `84`) overstate behavioral confidence until fixed and run on CI. |
| **2026-12-21** | **Phase 2.5 & Governance File/Link Integrity** | File counts, Markdown link validator (`docs/governance/*`, `docs/product/phase_2_5/*`), & `sha256sum` baseline check | Local container | Local workspace (`GIT_ABSENT`) | **`VERIFIED` (Docs, Links & Repo Integrity)** | `6/6` governance docs + `14/14` Phase 2.5 docs verified & cross-linked (`0` broken local links); `0` changes to code, tests, manifests, schemas, CI, or Phase 0/1/2 docs | Documentation-only phase; **no** Kotlin/Compose/Web code executed or changed. |

---

## 2. Current Verification Standing Across Verification Layers

| Layer | Current Status | Notes |
|---|---|---|
| **Static Analysis (Syntax / Inventory / Agent Skills)** | **`VERIFIED`** (`2026-12-20`) | Passing locally (`check_kotlin_syntax.py`, `check_static_quality.py`, `validate-test-inventory.py`, `verify_agent_skills.py`, `tsc`). |
| **Android Compilation (`assembleDebug` / `lintDebug` / `assembleRelease`)** | **`FAILED` (Last CI `#13`) / `BLOCKED` (Local)** | Must be re-verified in JDK 17 + Android SDK 36 CI before any Phase 3 refactor. |
| **Native JVM Unit Tests (`1,034 @Test`)** | **`BLOCKED` (Local)** | `86` are source-text assertions; remainder need real Gradle execution. |
| **Web Engine Unit Tests (`64` cases)** | **`VERIFIED`** (`64/64 PASS`) | Pure TypeScript engine logic only. |
| **Android Instrumentation (`84 @Test`)** | **`FAILED` (`cca1ef6`) / `BLOCKED` (Local)** | Contains weak assertions (`T-01`..`T-09`) and `0` UI-driven process-death tests (`TEST_TRUST_AUDIT.md`). |
| **Emulator Execution (API 35 / 34 / 26)** | **`SKIPPED` (Last CI) / `BLOCKED` (Local)** | Real `uiautomator dump` XML capture & Compose ATF (API 34+) never executed on current tree. |
| **Physical-Device Verification** | **`UNVERIFIED`** | Direct Boot reboot recovery, OEM `BiometricPrompt`, SAF picker, and real `RECORD_AUDIO` / `SpeechRecognizer` (`OD-11`, no code yet) never executed on physical device. |
| **Real User-Journey Verification** | **`UNVERIFIED`** | `0 / 28` features verified end-to-end across UI -> Persistence -> `am kill` -> Restore (`UNVERIFIED_FEATURES.md`). |
