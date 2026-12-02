# AI Current State — BloomQuest / Cairn (v3.5.0)

Last Verified: 2026-12-02 (Native Android Feynman Recall Parity Recovered, Repaired & Code Complete — Uncompiled in Container; Next: `combined native Mind Map, Life Systems, and whole-app phone polish`)

---

## 1. Repository, Git & Provenance State

| Field | Current Fact | Status |
|---|---|---|
| **Workspace Path** | `/app/applet` | `CONFIRMED` |
| **Upstream Repository** | `https://github.com/mobinis/Self-care-and-life-changing-v3.git` | `CONFIRMED` |
| **Original Audited Commit** | `4acb002a7d874002e47889840411d3874b7ab7e8` (`2026-11-28`, `chore: rebrand to Cairn and update to v3.5.0`) | `CONFIRMED` |
| **Cleanup Commits Upstream** | `cdbb6f95` (`2026-11-30`) -> **`f97a299eb274408dc26403b63867d92dea617e24`** (`2026-11-30 10:24:19 +0600`, `build: enforce persistent release signing`) | `CONFIRMED` |
| **Local Workspace `.git` & Prior `/tmp/` Archives** | **Absent** (`git status` fails: `fatal: not a git repository`). External `/tmp/repo-verify` clone and prior `/tmp/cairn-*.tar.gz` archives from earlier sessions are **not present** in this container. | `CONFIRMED` |
| **Unpushed / Workspace Delta vs `f97a299`** | **Batch 1 Time Blocking Web (`src/` & `tests/`):** `src/utils/timeBlockLifecycle.ts` (new), `src/components/timeblocking/TimeBlockEditSheet.tsx` (new), `tests/timeblocking-remodel-batch1.test.ts` (new), `src/components/timeblocking/BetaTimeBlockAgenda.tsx` (modified), `src/components/timeblocking/TimeBlockingView.tsx` (modified). **Batch 2 Today & Navigation Web (`src/` & `tests/`):** `src/utils/todayNavigation.ts` (new), `tests/today-nav-remodel-batch2.test.ts` (new), `src/App.tsx`, `src/components/HeaderBar.tsx`, `src/components/BottomNav.tsx`, `src/components/ActionSheet.tsx`, `src/screens/TodayScreen.tsx` (modified). **Batch 3 Feynman Recall Web (`src/` & `tests/`):** `tests/feynman-recall-remodel-batch3.test.ts` (new), `src/utils/feynmanEngine.ts` (modified), `src/context/AppContext.tsx` (modified `recordRecallAttempt` sync only), `src/components/recall/BetaFeynmanLoop.tsx` (modified), `src/screens/LearnScreen.tsx` (modified). **Native Android Time Blocking Parity (`native/`):** `domain/TimeBlockLifecycleEngine.kt` (new), `TimeBlockLifecycleParityTest.kt` (new, uncompiled), `SanctuaryViewModel.kt`, `TimeBlockingModals.kt`, `TimeBlockingReviewAndWeek.kt`, `TimeBlockingScreen.kt` (modified). **Native Android Today & Primary Navigation Parity (`native/`):** `domain/TodayNavigationEngine.kt` (new), `TodayAndNavigationParityTest.kt` (new, uncompiled), `AppShellChrome.kt`, `GlobalModals.kt`, `MainActivity.kt`, `TodayScreen.kt` (modified). **Native Android Feynman Recall Parity (`native/`, recovered & repaired):** `ui/screens/FeynmanRecallSection.kt` (new + repaired), `FeynmanRecallParityTest.kt` (new + expanded, uncompiled), `domain/FeynmanEngine.kt`, `SanctuaryViewModel.kt`, `ui/screens/GrowthScreen.kt` (modified). **Permanent Rules & Continuity (2026-12-01/02):** `AI_CORE_OPERATING_RULES.md`, `AI_PROJECT_CONTRACT.md`, `AI_CURRENT_STATE.md`, `AI_CHANGE_LEDGER.md`, `AI_DECISION_LOG.md`, `AI_BLOCKERS_AND_UNKNOWNs.md`, `AI_TEST_EVIDENCE.md`, `AI_FILE_OWNERSHIP_MAP.md`, `docs/README.md`, `docs/CURRENT_NATIVE_PARITY_MAP.md` (updated), `AI_SESSION_LOGS/2026-12-01_{0135,0235,0955,2145,2215,2235,2255}_*.md`, `AI_SESSION_LOGS/2026-12-02_0005_native-feynman-recall-recovery-and-parity.md`. **Environment/External diffs:** `bun.lock` on disk (`npm` canonical), local `app/google-services.json`, and 3 absent upstream large ZIPs (`bloomquest-release.zip`, `BloomQuest-Restored-Checkpoint-Android.zip`, `public/downloads/BloomQuest-App-Release.zip`). | `CONFIRMED` |
| **Current Task Stage** | **Native Android Time Blocking + Today & Primary Navigation + Feynman Recall (`native/`) `CODE COMPLETE` (Uncompiled in container; Gradle/JDK/SDK/device `BLOCKED`)** -> Exact Next Step: **`combined native Mind Map, Life Systems, and whole-app phone polish`** | `CONFIRMED` |

---

## 2. Application & Build Identity

| Surface | Application ID / Package | Namespace | Version | SDK / Stack |
|---|---|---|---|---|
| **Official Native Android (`native/`)** | `io.github.mobinis.cairn` | `com.selfcarehero.nativeapp` (`PROTECTED`) | `versionCode = 36`, `versionName = "3.5.0"` | `minSdk 26`, `compileSdk 36`, `targetSdk 36`; Kotlin 2.0.21 + Compose BOM `2024.12.01` + Room v4 + DataStore |
| **Web PWA & Preview (`src/`)** | `self-care-hero` (`core` preset uses `io.github.mobinis.cairn`) | N/A | `3.5.0` (`STORAGE_VERSION = 23`) | React 19, TypeScript 5.7.3, Vite 6, Tailwind CSS v4, `vite-plugin-pwa` |
| **Legacy `app/` (`OPEN-002` staged)** | `com.aistudio.selfcarehero.kzpvqw` | `com.example.selfcarehero` | `25` / `"2.5.0"` | `24 / 35 / 35` Kotlin/Compose WebView host; `12` stale `assets/web` bloat files removed; skeleton + `google-services.json` kept frozen |
| **Legacy `android/` (`OPEN-003` frozen)** | `com.bloomquest.app` | `com.bloomquest.app` | `26` / `"3.4.0"` | `22 / 34 / 34` Capacitor 8.6 Java wrapper (frozen, disabled in CI) |

---

## 3. Signing, Binaries, Lockfiles, Remodeling & Plugin Status

- **Permanent Release Keystore (`OPEN-001` Option B — `CONFIRMED` Absence Locally):**
  - `f97a299` enforces reading `.local-signing/cairn-release.keystore` without auto-regeneration (Rule 5 compliant).
  - **Current workspace status:** `/app/applet/.local-signing/` is **NOT present** in this container mount (`CONFIRMED` via `ls`), because it is gitignored and did not travel through remote sync. Under Rule 5 & Rule 9, **do NOT regenerate** a replacement automatically; restore from the owner's offline backup when building/signing a release APK. Actual APK signing remains **`BLOCKED`** here without JDK 17, Android SDK 36, and the keystore.
- **Local APKs & Download Manifest (`OPEN-005`):** **`0` `.apk` files exist locally**. `public/downloads/mirrors.json` sets `localApkAvailable: false`, `localDebugApkAvailable: false`, `mirrors: []`.
- **Package Manager / Lockfiles (`OPEN-004`):** **`npm` (`package-lock.json`, `176,897` B) is the sole canonical package manager** (`DEC-009`). Note: `bun.lock` (`103,268` B) is present on disk (`CONFIRMED` — container/remote state), while `npm ci` / `npm test` remain canonical.
- **Verification Gate (`npm` / Web & Native Static Contracts):**
  - **Web non-blocked checks (re-verified post-native edits):** `npm run verify:alarm-lock` **`7/7`**, `npm test` **`334/334`** (`46` suites), `npm run lint` (`tsc --noEmit`) **`0` errors**, `compile_applet` / `vite build` **PASS**, `expensive-device-reality-audit.test.ts` **`23/23` PASS**.
  - **Native static contract & symbol checks:** `KOTLIN_CHECK_ERRORS=0` across `FeynmanEngine.kt`, `SanctuaryViewModel.kt`, `FeynmanRecallSection.kt`, `GrowthScreen.kt`, and `FeynmanRecallParityTest.kt` (`0` raw `Color(0x...)` literals outside `ui/theme/`, `0` `Color.White`, `0` unallowlisted brand strings, `0` unused imports, `0` unresolved `viewModel.*`/`FeynmanEngine.*` calls, balanced `()`/`{}`/`[]`, pure `FeynmanEngine.kt` with `0` `android.*` imports, `DEC-013` `Models.kt` preserved).
  - **Native compilation, JVM unit tests (`TimeBlockLifecycleParityTest.kt`, `TodayAndNavigationParityTest.kt`, `FeynmanRecallParityTest.kt`, `ScienceEnginesParityTest.kt`), Android Lint, Debug/Release APK builds, signing, emulator, Direct Boot, Doze, R8, and physical-device checks:** **`BLOCKED`** locally (missing JDK 17, Android SDK 36, Gradle toolchain, `adb`, emulator/device, `.local-signing/`).
- **Remodeling & Native Parity Status (`docs/CURRENT_NATIVE_PARITY_MAP.md`):**
  - **Batch 1 — Time Blocking:** Web (`src/`) **`COMPLETE`**; Native Android (`native/`) **`CODE COMPLETE` (Uncompiled in Container — Gradle/device `BLOCKED`)**.
  - **Batch 2 — Today & Navigation:** Web (`src/`) **`COMPLETE`**; Native Android (`native/` — `TodayNavigationEngine.kt`, `AppShellChrome.kt`, `GlobalModals.kt`, `MainActivity.kt`, `TodayScreen.kt`, `TodayAndNavigationParityTest.kt`) **`CODE COMPLETE` (Uncompiled in Container — Gradle/device `BLOCKED`)**.
  - **Batch 3 — Feynman Recall:** Web (`src/`) **`COMPLETE`** (`isArchived` `DEFERRED`); Native Android (`native/` — `FeynmanEngine.kt`, `FeynmanRecallSection.kt`, `GrowthScreen.kt`, `SanctuaryViewModel.kt`, `FeynmanRecallParityTest.kt`) **`CODE COMPLETE` (Uncompiled in Container — Gradle/device `BLOCKED`)** (`isArchived` `DEFERRED` per `DEC-013`).
  - **Mind Map, Life Systems, Whole-App Polish, Plugins / `.bloomplugin` / Visual Builder:** **`NOT_STARTED`**.
- **Plugin Platform:** **Zero plugin code exists** (`CONFIRMED`). Static `APP_VARIANTS` in `src/config.ts` are boolean feature-flag presets, not plugins.

---

## 4. Next Action (`GATE`)

- **Exact Next Step:** **`combined native Mind Map, Life Systems, and whole-app phone polish`** (`GrowthHubBodyAndMindMap.kt`, `LifeSystemsSection.kt`, whole-app `native/` phone polish).
- **Prohibited without authorization:** Silently regenerating `.local-signing/` keystore, altering protected Room v4 schema/migrations/DAOs, `alarms/`, Direct Boot, notification channels, services, `AndroidManifest.xml`, `build.gradle.kts`, application ID/namespace/signing, `.scb` backup/import codecs, Mind Map (in this turn), Life Systems (in this turn), plugins/`.bloomplugin`/visual builder, or claiming uncompiled native checks passed.
