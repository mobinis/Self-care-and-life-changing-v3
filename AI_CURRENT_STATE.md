# AI Current State — BloomQuest / Cairn (v3.5.0)

Last Verified: 2026-12-03 (Time Blocking Redesign **Slice 1** Hybrid Visual Direction verified live: `:app:testDebugUnitTest` **`163/163`** PASS across `30` suites, `:app:lintDebug` **`0` errors / `85` warnings**, Debug APK `2ef632fb...` `apksigner`+`aapt2` verified, `verify:alarm-lock` **`7/7`**, `npm test` **`335/335`**, `lint_applet` **`0`** errors, `compile_applet` PASS; Release Signing & Device QA `BLOCKED`; Time Blocking Slices 2–5 & Batch 8 `DEFERRED`)

---

## 1. Repository, Git & Provenance State

| Field | Current Fact | Status |
|---|---|---|
| **Workspace Path** | `/app/applet` | `CONFIRMED` |
| **Upstream Repository** | `https://github.com/mobinis/Self-care-and-life-changing-v3.git` | `CONFIRMED` |
| **Original Audited Commit** | `4acb002a7d874002e47889840411d3874b7ab7e8` (`2026-11-28`, `chore: rebrand to Cairn and update to v3.5.0`) | `CONFIRMED` |
| **Cleanup Commits Upstream** | `cdbb6f95` (`2026-11-30`) -> **`f97a299eb274408dc26403b63867d92dea617e24`** (`2026-11-30 10:24:19 +0600`, `build: enforce persistent release signing`) | `CONFIRMED` |
| **Local Workspace `.git` & Prior `/tmp/` Archives** | **Absent** (`test -d .git` = `NO_GIT`). Prior `/tmp/` archives absent; `/bun.lock` was removed during Turn 1 npm normalization (`DEC-009`). Zero Gradle/Java processes running. | `CONFIRMED` |
| **Unpushed / Workspace Delta vs `f97a299`** | **Native (`native/`):** Implemented Time Blocking Slice 1 + Hybrid Visual Direction (`TimeBlockLifecycleEngine.kt`, `TimeBlockingReviewAndWeek.kt`, `TimeBlockingScreen.kt`, `TimeBlockLifecycleParityTest.kt` `10/10`, zero Room/Models/DataStore/alarm changes). **Web (`src/` & `tests/`):** Aligned `TimeBlockingView.tsx` & `BetaTimeBlockAgenda.tsx` to `Now \| Plan \| Review`, `Now-first Practice Rail`, `Active Session Focus`, `Flexible Day Rail`, `Honest Review Ledger`, `Finish`, `Recover 15m`, `Move slot`, `Let go`, and `Log past time`; updated `tests/beta-redesign-enforcement.test.ts` and `tests/timeblocking-remodel-batch1.test.ts`. **Build Output (gitignored):** `native/app/build/outputs/apk/debug/app-debug.apk` (`24,767,847` bytes, SHA-256 `2ef632fb8017126d3804f6a931d27185ea69d17c8fdce8e4323679c7ee8ba300`, `apksigner` & `aapt2` verified live). **Docs & Continuity:** Added `docs/TIME_BLOCKING_INSPECTION.md` and `AI_SESSION_LOGS/2026-12-03_0836_time-blocking-slice1-hybrid-direction.md`; updated `AI_*.md` and `docs/CURRENT_NATIVE_PARITY_MAP.md`. | `CONFIRMED` |
| **Current Task Stage** | **Time Blocking Redesign Slice 1 (`PARTIAL` for full shipping):** Native implementation, hybrid visual hierarchy, preview alignment, unit tests, lint, and Debug APK verified; Release APK signing & Device/Emulator QA `BLOCKED`; **stopped after Slice 1** with Time Blocking Slices 2–5 & Batch 8 `DEFERRED`. | `CONFIRMED` |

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
  - `/app/applet/.local-signing/` and `native/.local-signing/` are **NOT present** in this container mount (`CONFIRMED`). Under Rule 5 & Rule 9, **do NOT regenerate** a replacement automatically.
- **Local APKs & Download Manifest (`OPEN-005`):**
  - **Debug APK Built & Verified Locally (uncommitted gitignored build output):** `native/app/build/outputs/apk/debug/app-debug.apk` (`24,767,847` bytes, SHA-256 `2ef632fb8017126d3804f6a931d27185ea69d17c8fdce8e4323679c7ee8ba300`, `io.github.mobinis.cairn`, `versionName = "3.5.0"`, `versionCode = 36`, `apksigner` v2/v3 PASS with debug cert SHA-256 `1d7d2ecb97ab4b799cac1259369c9e98368cb41d273d252423350983bd99fe48`, `aapt2 dump badging` PASS).
  - **Release APK:** **`0` release `.apk` files exist locally (`BLOCKED`)**; `public/downloads/mirrors.json` keeps `localApkAvailable: false`, `localDebugApkAvailable: false`, `mirrors: []`.
- **Package Manager / Lockfiles (`OPEN-004`):** **`npm` (`package-lock.json`) is the sole canonical package manager** (`DEC-009`; `/bun.lock` removed).
- **Verification Gate (`CONFIRMED` Native & Web + `BLOCKED` Release/Device):**
  - **Native Verified (`CONFIRMED`, OpenJDK `17.0.21.1` + Android SDK 36 present in `/opt/android-sdk`, no `native/local.properties`):** `:app:compileDebugKotlin` **PASS** (`0` errors), `./native/gradlew -p native testDebugUnitTest --no-daemon --max-workers=2 --console=plain` **`163/163` PASS across `30` suites**, `./native/gradlew -p native lintDebug --no-daemon --max-workers=1 --console=plain` **PASS (`0` errors, `85` warnings)**, `./native/gradlew -p native assembleDebug --no-daemon --max-workers=2 --console=plain` **PASS** (`24,767,847` bytes APK verified live via `apksigner` & `aapt2`), pure Kotlin `0` `android.*`/`androidx.*` imports in `TimeBlockLifecycleEngine.kt`, and all protected boundaries untouched.
  - **Web Non-Blocked Checks (`CONFIRMED`, Re-verified Live `2026-12-03`):** `npm run verify:alarm-lock` **`7/7`**, `npm test` **`335/335`** (`46` suites, `0` fail), `lint_applet` (`tsc --noEmit`) **`0` errors**, `compile_applet` **PASS**.
  - **Blocked Locally:** Signed Release APK (`assembleRelease` — `.local-signing/` absent), `RoomMigrationContractTest` `v1 -> v2` (`schemas/1.json` absent; `v2 -> v4` `2/2` passes), Android instrumentation (`androidTest/` absent), emulator (`adb` absent / `0` devices, `/dev/kvm` absent), rotation/process death, TalkBack runtime, Direct Boot, Doze, R8 runtime, and physical-device QA (`BLOCKED`).
- **Remodeling, Time Blocking Redesign & Batch 8 Parity Status (`docs/CURRENT_NATIVE_PARITY_MAP.md`):**
  - **Time Blocking Redesign Slice 1 (`Now / Plan / Review` Hybrid IA):** Web (`src/`) **`COMPLETE`**; Native (`native/`) **`PARTIAL`** (compiled, unit-tested `10/10`, linted, Debug-APK packaged; device runtime `BLOCKED`).
  - **Time Blocking Redesign Slices 2–5 (`Past-time logging`, `Future planning`, `Live timer`, `Review/Growth loop`):** **`DEFERRED`** (not started).
  - **Batches 1–3 (`Time Blocking`, `Today & Nav`, `Feynman Recall`):** Web (`src/`) **`COMPLETE`** (`isArchived` `DEFERRED` per `DEC-013`); Native (`native/`) **`PARTIAL`** (device runtime `BLOCKED`).
  - **Batches 4–7 (`Mind Map`, `Life Systems`, `Whole-App Polish`, `Integration`):** Native (`native/`) **`PARTIAL`** (device QA & release signing `BLOCKED`).
  - **Batch 8 (`Transformation`, `Challenge`, `Learning`, `Exploration` & `OPEN-008`):** **`DEFERRED`** during Time Blocking Redesign (`docs/BATCH8_MIGRATION_AND_DESIGN_PROPOSAL.md` remains `NEEDS_DECISION`).
  - **Plugins / `.bloomplugin` / Visual Builder:** **`DEFERRED`** (zero plugin code exists).

---

## 4. Next Action (`GATE`)

- **Next Authorized Slice:** Inspect/approve **Time Blocking Redesign Slice 2 (`Past-time logging`)** (and keep Slices 3–5, Batch 8, and `.bloomplugin` deferred until requested).
- **Release Signing & Device QA Blockers:** Restore `.local-signing/` offline keystore & attach an emulator/physical phone when available to execute `assembleRelease` and device QA.
- **Prohibited without authorization:** Starting Time Blocking Slices 2–5, starting Batch 8 before migration decision, regenerating `.local-signing/` keystore, altering `alarms/`, Direct Boot, notification channels, services, `AndroidManifest.xml`, `build.gradle.kts`, application ID/namespace/signing, `.scb` cipher parameters, Room schema/migrations, `Models.kt`, `SettingsDataStore.kt`, or `.bloomplugin`.
