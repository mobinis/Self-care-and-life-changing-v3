# AI Current State — BloomQuest / Cairn (v3.5.0)

Last Verified: 2026-12-02 (Batch 7 `PARTIAL` — Native Kotlin Compile PASS, `158/158` Unit Tests PASS across 30 suites, `lintDebug` `0 errors / 85 warnings`, Debug APK `native/app/build/outputs/apk/debug/app-debug.apk` built & verified `7cda45d6...`, Full Web Regression PASS; Release Signing & Device/Emulator Runtime QA remain `BLOCKED`; `.bloomplugin` remains `DEFERRED`)

---

## 1. Repository, Git & Provenance State

| Field | Current Fact | Status |
|---|---|---|
| **Workspace Path** | `/app/applet` | `CONFIRMED` |
| **Upstream Repository** | `https://github.com/mobinis/Self-care-and-life-changing-v3.git` | `CONFIRMED` |
| **Original Audited Commit** | `4acb002a7d874002e47889840411d3874b7ab7e8` (`2026-11-28`, `chore: rebrand to Cairn and update to v3.5.0`) | `CONFIRMED` |
| **Cleanup Commits Upstream** | `cdbb6f95` (`2026-11-30`) -> **`f97a299eb274408dc26403b63867d92dea617e24`** (`2026-11-30 10:24:19 +0600`, `build: enforce persistent release signing`) | `CONFIRMED` |
| **Local Workspace `.git` & Prior `/tmp/` Archives** | **Absent** (`git status` fails: `fatal: not a git repository`). External `/tmp/repo-verify` clone and prior `/tmp/cairn-*.tar.gz` archives are **not present** in this container. | `CONFIRMED` |
| **Unpushed / Workspace Delta vs `f97a299`** | **Web Batches 1–3 (`src/` & `tests/`):** Preserved untouched in this operation. **Native Batches 1–6 (`native/`):** All Time Blocking, Today & Nav, Feynman Recall, Mind Map, Life Systems, and Whole-App Polish files preserved. **Batch 7 Integration & Test Fixes (`native/`):** `domain/LifeSystemEngine.kt` & `ui/screens/LifeSystemsSection.kt` (`QuickPlacement.SPECIFIC_TIME`), `ui/screens/TimeBlockingModals.kt` (`sys.status != "archived"`), `ui/screens/TimeBlockingReviewAndWeek.kt` (`IconButton` import), `domain/TimeBlockLifecycleEngine.kt` (`getBlockDurationMinutes` checks `estimatedDurationMinutes` for non-completed blocks before default `actualDurationMinutes = 30`), `ui/screens/GrowthHubBodyAndMindMap.kt` (`isError = formError != null && name.isBlank()`), and test alignment fixes in `LifeSystemsParityTest.kt`, `TodayAndNavigationParityTest.kt`, `FeynmanRecallParityTest.kt`, `WholeAppPolishContractTest.kt`. **Build Output (gitignored):** `native/app/build/outputs/apk/debug/app-debug.apk` (`22M`, SHA-256 `7cda45d6b4fadf5d5c503ef7b91e3e0f338d437d39ad048f8efe9f5988bd731b`). **Continuity & Docs:** `docs/CURRENT_NATIVE_PARITY_MAP.md`, all `AI_*.md`, and `AI_SESSION_LOGS/2026-12-02_2015_batch7-native-integration-and-verification.md`. | `CONFIRMED` |
| **Current Task Stage** | **Batch 7 — Native Integration, Build & Regression (`PARTIAL`):** Native compilation, `158/158` unit tests, `lintDebug` (`0 errors / 85 warnings`), verified Debug APK (`io.github.mobinis.cairn` `v3.5.0` code `36`), and Web regression `COMPLETE`; Signed Release APK & Device/Emulator QA `BLOCKED` -> **Next Proposed Feature Batch: `Batch 8 — Native Work/Rest Timer and Visual/Feature Debt Review`** | `CONFIRMED` |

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
  - `/app/applet/.local-signing/` and `native/.local-signing/` are **NOT present** in this container mount (`CONFIRMED`), because `.local-signing/` is gitignored and did not travel through remote sync. Under Rule 5 & Rule 9, **do NOT regenerate** a replacement automatically; restore from the owner's offline backup when building/signing a release APK.
- **Local APKs & Download Manifest (`OPEN-005`):**
  - **Debug APK Built & Verified Locally (uncommitted gitignored build output):** `native/app/build/outputs/apk/debug/app-debug.apk` (`22M`, SHA-256 `7cda45d6b4fadf5d5c503ef7b91e3e0f338d437d39ad048f8efe9f5988bd731b`, `io.github.mobinis.cairn`, `versionName = "3.5.0"`, `versionCode = 36`, `apksigner` v2/v3 PASS with debug cert SHA-256 `1d7d2ecb97ab4b799cac1259369c9e98368cb41d273d252423350983bd99fe48`, `aapt2 dump badging` PASS).
  - **Release APK:** **`0` release `.apk` files exist locally (`BLOCKED`)**; `public/downloads/mirrors.json` keeps `localApkAvailable: false`, `localDebugApkAvailable: false`, `mirrors: []`.
- **Package Manager / Lockfiles (`OPEN-004`):** **`npm` (`package-lock.json`) is the sole canonical package manager** (`DEC-009`).
- **Verification Gate (`CONFIRMED` Native & Web + `BLOCKED` Release/Device):**
  - **Native Verified (`CONFIRMED`, OpenJDK `17.0.21.1` + Android SDK 36 in container, no `native/local.properties`):** `:app:compileDebugKotlin` **PASS** (`0` errors), `./native/gradlew -p native testDebugUnitTest` **`158/158` PASS across `30` suites** (`0` failures, `0` errors, `0` skipped), `./native/gradlew -p native lintDebug` **PASS (`0` errors, `85` warnings)**, `./native/gradlew -p native assembleDebug` **PASS** (`22M` APK verified via `apksigner` & `aapt2`), pure Kotlin `0` `android.*`/`androidx.*` imports across all 5 domain engines, and all protected `SettingsScreen` anchors & protected `stat` mtimes untouched.
  - **Web Non-Blocked Checks (`CONFIRMED`, Post-Batch 7):** `npm run verify:alarm-lock` **`7/7`**, `npm test` **`334/334`** (`46` suites / `166` TAP subtests, `0` fail), `npm run lint` (`npx tsc --noEmit`) & `lint_applet` **`0` errors**, `npm run build` (`vite build`, `2374` modules) & `compile_applet` **PASS**, `tests/audit/expensive-device-reality-audit.test.ts` **`23/23` PASS**.
  - **Blocked Locally:** Signed Release APK (`assembleRelease` — `.local-signing/` absent), `RoomMigrationContractTest` `v1 -> v2` (`schemas/1.json` absent; `v2 -> v4` `2/2` passes), Android instrumentation (`androidTest/` absent), emulator (`adb devices` = `0`, `/dev/kvm` absent), rotation/process death, TalkBack runtime, Direct Boot, Doze, R8 runtime, and physical-device QA (`BLOCKED`).
- **Remodeling & Native Parity Status (`docs/CURRENT_NATIVE_PARITY_MAP.md`):**
  - **Batches 1–3 (`Time Blocking`, `Today & Nav`, `Feynman Recall`):** Web (`src/`) **`COMPLETE`** (`isArchived` `DEFERRED` per `DEC-013`); Native (`native/`) **`PARTIAL`** (compiled, unit-tested, linted, Debug-APK packaged; device runtime `BLOCKED`).
  - **Batches 4–6 (`Mind Map`, `Life Systems`, `Whole-App Polish`):** Native (`native/`) **`PARTIAL`** (compiled, unit-tested, linted, Debug-APK packaged; device runtime `BLOCKED`).
  - **Batch 7 (`Native Integration, Build & Regression`):** **`PARTIAL`** (non-device native & web verification `COMPLETE`; Release APK signing & device QA `BLOCKED`).
  - **Plugins / `.bloomplugin` / Visual Builder:** **`DEFERRED`** (zero plugin code exists).

---

## 4. Next Action (`GATE`)

- **Batch 7 Status:** **`PARTIAL`** (Native Kotlin compile, `158/158` unit tests, `lintDebug` `0` errors, verified Debug APK `app-debug.apk` SHA-256 `7cda45d6...`, and full Web regression `COMPLETE`; Release APK signing & Emulator/Device QA **`BLOCKED`**).
- **Next Proposed Feature Batch:** **`Batch 8 — Native Work/Rest Timer and Visual/Feature Debt Review`** (plus restoring `.local-signing/` offline keystore & attaching an emulator/phone when available to finish Batch 7 release signing/device QA).
- **Prohibited without authorization:** Silently regenerating `.local-signing/` keystore, altering protected Room v4 schema/migrations/DAOs, `alarms/`, Direct Boot, notification channels, services, `AndroidManifest.xml`, `build.gradle.kts`, application ID/namespace/signing, `.scb` backup/import codecs, plugins/`.bloomplugin`/visual builder, or claiming release signing/device checks passed.
