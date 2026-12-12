# Master Continuation Handbook & Session Handoff — Cairn / BloomQuest v3.5.0

**Generated:** 2026-12-09 04:30 PST  
**Project:** **Self-care-and-life-changing-v3** (`Cairn`, `io.github.mobinis.cairn`, `v3.5.0`, `versionCode 36`, Gradle namespace `com.selfcarehero.nativeapp`, Web `STORAGE_VERSION = 25`).  
**Current Checkpoint:** **Phases 0, 1, 2, 3, and 4 are 100% COMPLETE**. **Only Phase 5 (Area 3 Insights & Settings + final native build/APK closeout) remains.**

---

## 1. Executive Summary & Progress Breakdown

| Phase | Scope | Status | Verification Summary |
|---|---|---|---|
| **Phase 0** | Repo audit & preservation | `COMPLETE` | Web dev server running, alarm locks verified 7/7. |
| **Phase 1** | Web analytics zero-floor fix | `COMPLETE` | 350/350 Web unit tests pass, Playwright browser check 0 errors. |
| **Phase 2** | Native plugins & compiler tests | `COMPLETE` | `PluginPlatformContractTest` 73/73 PASS, `TimeBlockTimerAndWaveParityTest` 2/2 PASS. |
| **Phase 3** | Area 1: Today Screen & App Chrome | `COMPLETE` | AppShellChrome, GlobalModals, TodayScreen, TodayModals rebuilt; 22/22 pure-Kotlin tests pass. |
| **Phase 4** | Area 2: Life Systems, Body Map, Time Blocking & Reminders | `COMPLETE` | LifeSystemsSection, GrowthHubBodyAndMindMap (11-muscle Anterior/Posterior Canvas heatmap + orientation switcher + inspection card), SanctuaryViewModel (`splitTimeBlock`), TimeBlockingWaveAndDial (`Buffer Cushion` + `Split`), TimeBlockingReviewAndWeek (`Copy -> Tomorrow` + `Copy -> +2d`), TimeBlockingScreen (`24H TIME GRID (SECONDARY)`), RemindersScreen (`QuietHourDropdownField` interactive 30m dropdowns). **75/75 pure-Kotlin tests pass (incl. `TimeBlockLifecycleParityTest 12/12`), alarm locks 7/7 OK, static checks 0 errors.** |
| **Phase 5** | Area 3: Insights & Settings + Final Closeout | **`NEXT / FINAL PHASE`** | Rebuild `InsightsScreen.kt` + `AnalyticsAndReviewEngine.kt` and `SettingsScreen.kt` + `ThemeAndSafeguardsPanels.kt`, run full Gradle suite / CI APK build, and perform final Web/browser verification. |

---

## 2. Container Environment & Toolchain Constraints

- **Container Specs:** 4 GiB RAM / 0 swap host with RAM-backed overlay root (`shared`).
- **Gradle limitation:** Running full AGP / KSP (`:app:kspDebugKotlin`) inside this 4 GiB container causes OOM at container level because of in-RAM overlay caches + Vite dev server RSS.
- **Solution Used & Verified:** Standalone OpenJDK 17 + `/opt/kotlin-cli/kotlinc/bin/kotlinc` (`CWD = /app/applet/native/app`) running JUnit 4 (`/tmp/kotlinc_deps/*.jar`) for pure-Kotlin domain logic and contract test validation. Full AGP/Compose/Robolectric compilation and APK assembly run on a `>= 8 GiB` RAM runner or GitHub Actions (`build-apk.yml`).

---

## 3. Protected Boundaries & Contract Rules (CRITICAL)

- **NEVER MODIFY:**
  - `native/app/src/main/java/com/selfcarehero/nativeapp/alarms/*` (all 12 files)
  - `native/app/src/main/java/com/selfcarehero/nativeapp/domain/alarms/DirectBootAlarmCodec.kt`
  - `native/app/src/main/java/com/selfcarehero/nativeapp/data/*` (Room v4 schema/migrations/DAOs)
  - `native/app/schemas/*`
  - `AndroidManifest.xml`
  - `native/app/build.gradle.kts`
  - `native/gradle/libs.versions.toml`
  - `native/gradle.properties`
  - `.local-signing/`
  - `src/types/index.ts`
  - The 7 Web alarm-locked files (verified via `node scripts/verify-alarm-lock.mjs` -> `7/7 OK`).
- **UI Styling Rule:** Zero `Color.White`, `Color.Black`, `Color(0x`, or `FontWeight.Black` outside `ui/theme/`. All `WholeAppPolishContractTest.kt` and `NativeIdentityContractTest.kt` assertions must pass.

---

## 4. Phase 5 Prompt (Ready to Copy-Paste for Continuation)

When resuming work after syncing or compaction, pass the following exact prompt to execute Phase 5:

```text
Execute ONLY Phase 5 (Area 3 + Full Verification & APK Closeout) from AI_SESSION_LOGS/2026-12-08_2130_phased-continuation-plan.md and AI_SESSION_LOGS/2026-12-08_1725_continuity-checkpoint-and-audit.md.

1. Align InsightsScreen.kt & AnalyticsAndReviewEngine.kt (outer vertex labels on 4-axis and 5-axis radars, 70% benchmark ring, Max: top-right on MatrixDomainGridCard, full Deep Analytics charts matching Web Preview).
2. Align SettingsScreen.kt & ThemeAndSafeguardsPanels.kt (MVD selectable rows without noisy checkboxes, customNote on Recent Friction Logs, live {N} found placeholder count, structured UX-01/UX-02/On-Device About rows + Life Systems Guide dialog) preserving all NativeIdentityContractTest tokens.
3. Verify test ! -e native/local.properties and run full Gradle suite (:app:testDebugUnitTest, :app:lintDebug, :app:assembleDebug) with safe flags on a >= 8 GiB RAM host / CI + apksigner verify (if in 4 GiB container, use chunked kotlinc + static checks and note CI build); run Web verify:alarm-lock, npm test, compile_applet + lint_applet, restart_dev_server, and playwright-cli browser visual audit; update AI_CURRENT_STATE.md, AI_TEST_EVIDENCE.md, AI_CHANGE_LEDGER.md, and AI_SESSION_LOGS/.
```
