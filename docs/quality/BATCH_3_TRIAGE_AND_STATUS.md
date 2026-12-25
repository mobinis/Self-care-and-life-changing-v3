# Batch 3 Triage & Fix Register — Issues `#81` to `#121` (120 / 367)

- **Repository:** `mobinis/Self-care-and-life-changing-v3`
- **Master List:** [`OPEN_ISSUES_BATCH_PLAN.md`](OPEN_ISSUES_BATCH_PLAN.md) (`open-issues-snapshot.json`)
- **Date:** `2026-12-24`
- **Batch Scope:** Exact 40 issues assigned to `batch == 3` (`#81`–`#117` and `#119`–`#121`; note `#118` belongs to `batch == 4`).
- **Verification Constraint:** Local container has no JDK 17, Android SDK 36, `adb`, `/dev/kvm`, or authenticated GitHub token. Statuses distinguish **verified in current source** vs **already proved by passing CI APK compilation** vs **requires emulator Monkey re-verification before closing**.

## Summary of Batch 3 (40 Issues)

| Status | Count | Meaning |
|---|---:|---|
| `ALREADY_FIXED_IN_HEAD` | 35 | Root cause verified fixed in current repository code (`22` Pixel Launcher ANR detection/recovery + umbrella infra routing fixes, `13` resolved Kotlin compile errors already proved passing by CI `#51599142789` APK builds). |
| `NEEDS_CI_VERIFY` | 5 | Historical Cairn `MainActivity` Monkey ANR (`#103`–`#107` from `3d40a98c`); main-thread startup/analytics/avatar disk & CPU bottlenecks were moved to `Dispatchers.IO` and scoped `remember` blocks in `P3-PERF-01`/`N-BUG-35`/`N-BUG-36`, pending a fresh API 31 emulator Monkey stress run to confirm non-reproduction. |

## Issue-by-Issue Pinpoint Table

| # | Sev | Source / Cluster | Pinpoint Location / Signature | Status | Evidence / Action |
|---:|---|---|---|---|---|
| `#81` | CRITICAL | `chaos_harness` / `OS_LAUNCHER_INFRA_DIALOG` | `CHAOS:adversarial:../../etc/passwd` (`Pixel Launcher isn't responding`) | `ALREADY_FIXED_IN_HEAD` | Fixed by `QA-CHAOS-02`/`EL-022`: `verify_uiautomator_screen.py:207–223` + `run-aggressive-emulator-chaos.sh:465–555` isolate & dismiss Pixel Launcher ANRs (`INFRA_LAUNCHER_ANR`), verified in CI `50971666463` & `50980784781`. |
| `#82` | CRITICAL | `chaos_harness` / `OS_LAUNCHER_INFRA_DIALOG` | `CHAOS:adversarial:<script>` (`Pixel Launcher isn't responding`) | `ALREADY_FIXED_IN_HEAD` | Same Pixel Launcher ANR modal from run `e490c6c2`; fixed by `QA-CHAOS-02`. |
| `#83` | CRITICAL | `chaos_harness` / `OS_LAUNCHER_INFRA_DIALOG` | `CHAOS:adversarial:empty` (`Pixel Launcher isn't responding`) | `ALREADY_FIXED_IN_HEAD` | Same Pixel Launcher ANR modal from run `e490c6c2`; fixed by `QA-CHAOS-02`. |
| `#84` | CRITICAL | `chaos_harness` / `OS_LAUNCHER_INFRA_DIALOG` | `CHAOS:adversarial:javascript:alert(1)` (`Pixel Launcher isn't responding`) | `ALREADY_FIXED_IN_HEAD` | Same Pixel Launcher ANR modal from run `e490c6c2`; fixed by `QA-CHAOS-02`. |
| `#85` | CRITICAL | `chaos_harness` / `OS_LAUNCHER_INFRA_DIALOG` | `CHAOS:adversarial:nonexistent_route_xyz` (`Pixel Launcher isn't responding`) | `ALREADY_FIXED_IN_HEAD` | Same Pixel Launcher ANR modal from run `e490c6c2`; fixed by `QA-CHAOS-02`. |
| `#86` | CRITICAL | `chaos_harness` / `OS_LAUNCHER_INFRA_DIALOG` | `CHAOS:adversarial:plugin://` (`Pixel Launcher isn't responding`) | `ALREADY_FIXED_IN_HEAD` | Same Pixel Launcher ANR modal from run `e490c6c2`; fixed by `QA-CHAOS-02`. |
| `#87` | CRITICAL | `chaos_harness` / `OS_LAUNCHER_INFRA_DIALOG` | `CHAOS:adversarial:plugin://nonexistent` (`Pixel Launcher isn't responding`) | `ALREADY_FIXED_IN_HEAD` | Same Pixel Launcher ANR modal from run `e490c6c2`; fixed by `QA-CHAOS-02`. |
| `#88` | CRITICAL | `chaos_harness` / `OS_LAUNCHER_INFRA_DIALOG` | `CHAOS:adversarial:plugin://nonexistent/screen` (`Pixel Launcher isn't responding`) | `ALREADY_FIXED_IN_HEAD` | Same Pixel Launcher ANR modal from run `e490c6c2`; fixed by `QA-CHAOS-02`. |
| `#89` | CRITICAL | `chaos_harness` / `OS_LAUNCHER_INFRA_DIALOG` | `CHAOS:cold_launch` (`Pixel Launcher isn't responding`) | `ALREADY_FIXED_IN_HEAD` | Same Pixel Launcher ANR modal from run `e490c6c2`; fixed by `QA-CHAOS-02`. |
| `#90` | CRITICAL | `chaos_harness` / `OS_LAUNCHER_INFRA_DIALOG` | `CHAOS:font_scale:0.85` (`Pixel Launcher isn't responding`) | `ALREADY_FIXED_IN_HEAD` | Same Pixel Launcher ANR modal from run `e490c6c2`; fixed by `QA-CHAOS-02`. |
| `#91` | CRITICAL | `chaos_harness` / `OS_LAUNCHER_INFRA_DIALOG` | `CHAOS:font_scale:1.3` (`Pixel Launcher isn't responding`) | `ALREADY_FIXED_IN_HEAD` | Same Pixel Launcher ANR modal from run `e490c6c2`; fixed by `QA-CHAOS-02`. |
| `#92` | CRITICAL | `chaos_harness` / `OS_LAUNCHER_INFRA_DIALOG` | `CHAOS:font_scale:1.5` (`Pixel Launcher isn't responding`) | `ALREADY_FIXED_IN_HEAD` | Same Pixel Launcher ANR modal from run `e490c6c2`; fixed by `QA-CHAOS-02`. |
| `#93` | CRITICAL | `chaos_harness` / `OS_LAUNCHER_INFRA_DIALOG` | `CHAOS:font_scale:2.0` (`Pixel Launcher isn't responding`) | `ALREADY_FIXED_IN_HEAD` | Same Pixel Launcher ANR modal from run `e490c6c2`; fixed by `QA-CHAOS-02`. |
| `#94` | CRITICAL | `chaos_harness` / `OS_LAUNCHER_INFRA_DIALOG` | `CHAOS:hub:body` (`Pixel Launcher isn't responding`) | `ALREADY_FIXED_IN_HEAD` | Same Pixel Launcher ANR modal from run `e490c6c2`; fixed by `QA-CHAOS-02`. |
| `#95` | CRITICAL | `chaos_harness` / `OS_LAUNCHER_INFRA_DIALOG` | `CHAOS:hub:compounding` (`Pixel Launcher isn't responding`) | `ALREADY_FIXED_IN_HEAD` | Same Pixel Launcher ANR modal from run `e490c6c2`; fixed by `QA-CHAOS-02`. |
| `#96` | CRITICAL | `chaos_harness` / `OS_LAUNCHER_INFRA_DIALOG` | `CHAOS:hub:domains` (`Pixel Launcher isn't responding`) | `ALREADY_FIXED_IN_HEAD` | Same Pixel Launcher ANR modal from run `e490c6c2`; fixed by `QA-CHAOS-02`. |
| `#97` | CRITICAL | `chaos_harness` / `OS_LAUNCHER_INFRA_DIALOG` | `CHAOS:hub:exploration` (`Pixel Launcher isn't responding`) | `ALREADY_FIXED_IN_HEAD` | Same Pixel Launcher ANR modal from run `e490c6c2`; fixed by `QA-CHAOS-02`. |
| `#98` | CRITICAL | `chaos_harness` / `OS_LAUNCHER_INFRA_DIALOG` | `CHAOS:hub:lab` (`Pixel Launcher isn't responding`) | `ALREADY_FIXED_IN_HEAD` | Same Pixel Launcher ANR modal from run `e490c6c2`; fixed by `QA-CHAOS-02`. |
| `#99` | CRITICAL | `chaos_harness` / `OS_LAUNCHER_INFRA_DIALOG` | `CHAOS:hub:library` (`Pixel Launcher isn't responding`) | `ALREADY_FIXED_IN_HEAD` | Same Pixel Launcher ANR modal from run `e490c6c2`; fixed by `QA-CHAOS-02`. |
| `#100` | CRITICAL | `chaos_harness` / `OS_LAUNCHER_INFRA_DIALOG` | `CHAOS:hub:life_atlas` (`Pixel Launcher isn't responding`) | `ALREADY_FIXED_IN_HEAD` | Same Pixel Launcher ANR modal from run `e490c6c2`; fixed by `QA-CHAOS-02`. |
| `#101` | HIGH | `chaos_harness` / `OS_LAUNCHER_INFRA_DIALOG` | `CHAOS:infra:LAUNCHER_ANR` (`recovery=RECOVERED`) | `ALREADY_FIXED_IN_HEAD` | Recovered non-Cairn `Pixel Launcher` infra modal (`77a49dbf`); `QA-CHAOS-03` + QA Lab v2 (`sync-bugs-to-github-issues.js`) route infra events to the single umbrella infra issue rather than standalone bug issues. |
| `#102` | HIGH | `logcat` / `OS_LAUNCHER_INFRA_DIALOG` | `INFRA_ANR:com.google.android.apps.nexuslauncher` | `ALREADY_FIXED_IN_HEAD` | Companion logcat line of `#101` (`NexusLauncherActivity`); routed to umbrella infra reporting in QA Lab v2. |
| `#103` | CRITICAL | `monkey_chaos` / `APP_ANR` | `// NOT RESPONDING: io.github.mobinis.cairn (pid 5704)` | `NEEDS_CI_VERIFY` | Historical Monkey ANR in `3d40a98c`; main-thread startup/analytics/avatar disk & CPU work was subsequently moved to `Dispatchers.IO` and tab-scoped `remember` blocks (`P3-PERF-01`/`N-BUG-35`/`N-BUG-36`). Verified all `SanctuaryViewModel` crash/self-test IO callers use `Dispatchers.IO`. Re-verify with live API 31 emulator Monkey pass before closing. |
| `#104` | CRITICAL | `monkey_chaos` / `APP_ANR` | `ANR in io.github.mobinis.cairn (...MainActivity)` | `NEEDS_CI_VERIFY` | Same Monkey ANR incident as `#103` (`monkey.txt:584`). |
| `#105` | CRITICAL | `logcat` / `APP_ANR` | `ANR:io.github.mobinis.cairn` (`Input dispatching timed out`) | `NEEDS_CI_VERIFY` | Same Monkey ANR incident (`logcat.txt:55981`, `Application does not have a focused window` during `--pct-appswitch 5` 5ms-throttle Monkey burst); confirm clean on API 31 emulator Monkey CI. |
| `#106` | HIGH | `chaos_harness` / `CHAOS_OR_EXPLORATION_STEP` | `CHAOS:logcat:monkey` | `NEEDS_CI_VERIFY` | Duplicate chaos logcat report of `#103`–`#105` ANR. |
| `#107` | HIGH | `chaos_harness` / `CHAOS_OR_EXPLORATION_STEP` | `CHAOS:monkey` (`[EXIT_144]`, `seed=20261220`) | `NEEDS_CI_VERIFY` | Monkey terminated with exit code 144 from the `#103`–`#105` ANR; re-verify under live API 31 emulator CI. |
| `#108` | CRITICAL | `gradle_compile` / `KOTLIN_COMPILE_ERROR` | `ErrorHandlingHardeningTest.kt:156` (`PluginWorkspaceV2Engine`) | `ALREADY_FIXED_IN_HEAD` | Fixed in current source: line 156 now constructs `PluginWorkspaceV2Store(app.filesDir)`, and CI `#51599142789` compiled `:app:testDebugUnitTest` cleanly. |
| `#109` | CRITICAL | `gradle_compile` / `KOTLIN_COMPILE_ERROR` | `ErrorHandlingHardeningTest.kt:15` (`PluginWorkspaceV2Engine`) | `ALREADY_FIXED_IN_HEAD` | Import fixed at line 15 (`com.selfcarehero.nativeapp.plugins.PluginWorkspaceV2Store`). |
| `#110` | CRITICAL | `gradle_compile` / `KOTLIN_COMPILE_ERROR` | `EnglishPracticeStudioEngine.kt:919` (`RewardEvalResult`) | `ALREADY_FIXED_IN_HEAD` | Line 852 now uses `RewardGrantOutcome?`; zero `RewardEvalResult` references remain and CI `#51599142789` built debug APKs cleanly. |
| `#111` | CRITICAL | `gradle_compile` / `KOTLIN_COMPILE_ERROR` | `InsightsScreen.kt:418` (`@Composable invocations`) | `ALREADY_FIXED_IN_HEAD` | Fixed in current `InsightsScreen.kt`; verified by passing `:app:assembleDebug` in CI `#51599142789`. |
| `#112` | CRITICAL | `gradle_compile` / `KOTLIN_COMPILE_ERROR` | `InsightsScreen.kt:888` (`@Composable invocations`) | `ALREADY_FIXED_IN_HEAD` | Fixed inside `item(key = "insights_competence_rhythm")`; passes `:app:assembleDebug`. |
| `#113` | CRITICAL | `gradle_compile` / `KOTLIN_COMPILE_ERROR` | `InsightsScreen.kt:891` (`@Composable invocations`) | `ALREADY_FIXED_IN_HEAD` | Fixed in `InsightsScreen.kt`; passes `:app:assembleDebug`. |
| `#114` | CRITICAL | `gradle_compile` / `KOTLIN_COMPILE_ERROR` | `InsightsScreen.kt:892` (`@Composable invocations`) | `ALREADY_FIXED_IN_HEAD` | Fixed in `InsightsScreen.kt`; passes `:app:assembleDebug`. |
| `#115` | CRITICAL | `gradle_compile` / `KOTLIN_COMPILE_ERROR` | `InsightsScreen.kt:893` (`@Composable invocations`) | `ALREADY_FIXED_IN_HEAD` | Fixed in `InsightsScreen.kt`; passes `:app:assembleDebug`. |
| `#116` | CRITICAL | `gradle_compile` / `KOTLIN_COMPILE_ERROR` | `EnglishPracticeStudioEngine.kt:919` (`RewardEvalResult`, test-build log) | `ALREADY_FIXED_IN_HEAD` | Duplicate compile log line of `#110`; resolved. |
| `#117` | CRITICAL | `gradle_compile` / `KOTLIN_COMPILE_ERROR` | `InsightsScreen.kt:899` (`@Composable invocations`) | `ALREADY_FIXED_IN_HEAD` | Fixed in `InsightsScreen.kt`; passes `:app:assembleDebug`. |
| `#119` | CRITICAL | `gradle_compile` / `KOTLIN_COMPILE_ERROR` | `InsightsScreen.kt:905` (`@Composable invocations`) | `ALREADY_FIXED_IN_HEAD` | Fixed in `InsightsScreen.kt`; passes `:app:assembleDebug`. |
| `#120` | CRITICAL | `gradle_compile` / `KOTLIN_COMPILE_ERROR` | `InsightsScreen.kt:888` (`@Composable invocations`, test-build log) | `ALREADY_FIXED_IN_HEAD` | Duplicate compile log line of `#112`; resolved. |
| `#121` | CRITICAL | `gradle_compile` / `KOTLIN_COMPILE_ERROR` | `InsightsScreen.kt:911` (`@Composable invocations`) | `ALREADY_FIXED_IN_HEAD` | Fixed in `InsightsScreen.kt`; passes `:app:assembleDebug`. |
