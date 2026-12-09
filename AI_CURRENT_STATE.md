# AI Current State — Cairn / BloomQuest (v3.5.0)

Last Verified: 2026-12-09 02:58 PST (**PHASE 4 COMPLETE — Area 2 (`LifeSystemsSection`, `GrowthHubBodyAndMindMap`, `TimeBlocking*`, `SanctuaryViewModel.splitTimeBlock`, `RemindersScreen`) aligned cleanly; Chunk A `17/17 PASS`, Chunk B `24/24 PASS` (incl. `TimeBlockLifecycleParityTest 12/12`), Chunk C `34/34 PASS` (`75/75 PASS` total); ONLY PHASE 5 REMAINS**)

---

## 1. Repository, Git & Toolchain State

| Field | Current Fact | Status |
|---|---|---|
| **Workspace Path** | `/app/applet` | `CONFIRMED` |
| **Upstream Repository** | `https://github.com/mobinis/Self-care-and-life-changing-v3.git` | `CONFIRMED` |
| **Local Workspace `.git` & `local.properties`** | Absent (`NO_GIT`; `test ! -e native/local.properties` = `OK`). | `CONFIRMED` |
| **Web Runtime & Tests** | `node_modules` installed; Vite dev server running; `verify:alarm-lock` **7/7 PASS**; `tsc --noEmit` (`0` errors); `compile_applet` **PASS**; `npm test` (`350/350 PASS`, `46` suites); Phase 1 Web analytics zero-floor fix & browser audit **VERIFIED**. | `VERIFIED` |
| **Container Android Toolchain** | Sandbox is `4 GiB` RAM / `0` swap with RAM-backed `overlay` `/` (`shared`). Full AGP + KSP + Gradle caches OOM at `:app:kspDebugKotlin`. **Chunked `kotlinc 2.0.21` verified:** Phase 4 pure-Kotlin chunks **`75/75 PASS`** (`LifeSystemsParityTest` + `LifeSystemPolicyTest` + `WholeAppPolishContractTest` `17/17`, `TimeBlocking*` incl. `TimeBlockLifecycleParityTest 12/12` `24/24`, Regression sweep `34/34`), plus static delimiter/identity/Ink & Ember checks (`8/8` files `0` errors). Full AGP/KSP/Compose/Robolectric/APK verification requires **>= 8 GiB RAM** runner or GitHub Actions (`build-apk.yml`). | `PHASE_4_VERIFIED` |
| **Current Native APK Artifacts** | `native/app/build/outputs/apk/debug/app-debug.apk` needs rebuild after Phase 5 completes; `public/downloads/Cairn-v3.5.0-debug.apk` reflects earlier build. | `REBUILD_PENDING` |

---

## 2. Application & Build Identity

| Surface | Application ID / Package | Namespace | Version | SDK / Stack |
|---|---|---|---|---|
| **Official Native Android (`native/`)** | `io.github.mobinis.cairn` | `com.selfcarehero.nativeapp` (`PROTECTED`) | `versionCode = 36`, `versionName = "3.5.0"` | `minSdk 26`, `compileSdk 36`, `targetSdk 36`; Kotlin 2.0.21 + Compose BOM `2024.12.01` + Room v4 + `state_vault` `STORAGE_VERSION = 25` + isolated `filesDir/cairn_plugins_v1` |
| **Web PWA & Preview (`src/`)** | `self-care-hero` (`core` preset uses `io.github.mobinis.cairn`) | N/A | `3.5.0` (`STORAGE_VERSION = 25`, isolated `cairn_plugins_v1::`) | React 19, TypeScript 5.7.3, Vite 6, Tailwind CSS v4, `vite-plugin-pwa` |
| **Legacy `app/` / `android/`** | Frozen / disabled | N/A | Frozen | Untouched |

---

## 3. Phased Continuation Plan (`AI_SESSION_LOGS/2026-12-08_2130_phased-continuation-plan.md`)

Run **one phase per session** (`kotlinc 2.0.21` chunks work in this 4 GiB container for pure-Kotlin logic/contract fixes; full AGP/KSP/Compose/Robolectric/APK verification requires **>= 8 GiB RAM** or CI `build-apk.yml`; see `AI_SESSION_LOGS/2026-12-09_0258_phase4-area2-complete.md`):

1. **Phase 0 (`COMPLETE`):** Web `node_modules` & Vite dev server restored, full parity audit preserved (`2026-12-08_1725_continuity-checkpoint-and-audit.md`), remaining work split cleanly into Phases 1–5.
2. **Phase 1 (`COMPLETE`):** Web analytics zero-floor fix (`350/350 PASS`, `tsc` `0`, `verify:alarm-lock` `7/7`, Playwright browser check `0` errors) + baseline chunked `kotlinc 2.0.21` audit (`173/190 PASS`, `17 FAIL`, plus `TimeBlockTimerAndWaveParityTest` compiler bug isolated).
3. **Phase 2 (`COMPLETE — VERIFIED VIA CHUNKED KOTLINC`):** Fixed `TimeBlockTimerAndWaveParityTest.kt` (`2/2 PASS`), deduplicated validator helpers across `PluginSchemaAndProfile.kt` & `PluginArchiveAndS2Validator.kt`, fixed all `16` `PluginPlatformContractTest` failures (`73/73 PASS`) + synced `.bloomplugin` (`18` entries).
4. **Phase 3 (`COMPLETE — VERIFIED VIA KOTLINC & STATIC CHECKS`):** Rebuilt Area 1 (`AppShellChrome.kt`, `GlobalModals.kt`, `TodayScreen.kt`, `TodayModals.kt`); Phase 3 target chunk **`22/22 PASS`**, `PluginPlatformContractTest` + Timer **`75/75 PASS`**, static Compose checks (`4/4` files).
5. **Phase 4 (`COMPLETE — VERIFIED VIA KOTLINC & STATIC CHECKS`):** Aligned Area 2: `LifeSystemsSection.kt` (`Anchor:` prefix in `TodaysPrimaryLifeSystemCard`), `GrowthHubBodyAndMindMap.kt` interactive 11-muscle Anterior/Posterior Canvas heat map + `Front | Back | Both` orientation switcher + `Filter Routine >` inspection card, `SanctuaryViewModel.kt` (`splitTimeBlock`), `TimeBlockingWaveAndDial.kt` (`Buffer Cushion` + `Split`), `TimeBlockingReviewAndWeek.kt` (`Copy -> Tomorrow` & `Copy -> +2d`), `TimeBlockingScreen.kt` (`24H TIME GRID (SECONDARY)`), and `RemindersScreen.kt` (`QuietHourDropdownField` interactive 30m `DropdownMenu` selectors on both tabs). Verified **`75/75 PASS`** across Chunks A/B/C (`TimeBlockLifecycleParityTest 12/12 PASS`), `verify:alarm-lock` `7/7`, and static checks (`8/8` files `0` errors).
6. **Phase 5 (`NEXT — FINAL PHASE`):** Rebuild Area 3 (`InsightsScreen.kt` + `AnalyticsAndReviewEngine.kt`, `SettingsScreen.kt` + `ThemeAndSafeguardsPanels.kt`), then run full Gradle verification (`:app:testDebugUnitTest`, `:app:lintDebug`, `:app:assembleDebug`, `apksigner verify` on `>= 8 GiB` RAM runner / CI), Web checks, headless Playwright browser audit, and final continuity sync.

---

## 4. Protected Boundaries & Contract Invariants

- **Never Modify:** `native/.../alarms/*`, `DirectBootAlarmCodec.kt`, `native/.../data/*`, `native/app/schemas/*`, `AndroidManifest.xml`, `native/app/build.gradle.kts`, `native/gradle/libs.versions.toml`, `native/gradle.properties`, `.local-signing/`, `src/types/index.ts`, or the 7 Web alarm-locked files.
- **UI Contract Rules:** Zero `Color.White`, `Color.Black`, `Color(0x`, or `FontWeight.Black` outside `ui/theme/`. All `WholeAppPolishContractTest.kt` and `NativeIdentityContractTest.kt` assertions must pass.
- **Gradle Invocation (Use >= 8 GiB Host for Full Native Build):** `ANDROID_HOME=/opt/android-sdk JAVA_HOME=/usr/lib/jvm/java-17-openjdk-amd64 /app/applet/native/gradlew -p /app/applet/native <tasks> --max-workers=1 --no-daemon --console=plain` (inside this 4 GiB container, use chunked `/opt/kotlin-cli/kotlinc/bin/kotlinc` + JUnit from `CWD = /app/applet/native/app`).
