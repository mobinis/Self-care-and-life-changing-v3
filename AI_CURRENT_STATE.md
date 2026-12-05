# AI Current State — BloomQuest / Cairn (v3.5.0)

Last Verified: 2026-12-05 (Audit, Documentation Reconciliation & Fresh Deliverable Packaging + Batch 8 Plugin Platform & Visual Drag-and-Drop Builder: Web PWA + Shared Contracts + Offline `.bloomplugin` Precache + Headless Chromium QA `COMPLETE` & Live Verified; Native Kotlin sources complete on disk (`PARTIAL`), while Native Compile / Gradle Unit Tests / Android Lint / APK / Device QA remain **`BLOCKED`** in container due to missing JDK/Android SDK/Gradle/ADB/APK)

---

## 1. Repository, Git & Provenance State

| Field | Current Fact | Status |
|---|---|---|
| **Workspace Path** | `/app/applet` | `CONFIRMED` |
| **Upstream Repository** | `https://github.com/mobinis/Self-care-and-life-changing-v3.git` | `CONFIRMED` |
| **Original Audited Commit** | `4acb002a7d874002e7889840411d3874b7ab7e8` (`2026-11-28`, `chore: rebrand to Cairn and update to v3.5.0`) | `CONFIRMED` |
| **Cleanup Commits Upstream** | `cdbb6f95` (`2026-11-30`) -> **`f97a299eb274408dc26403b63867d92dea617e24`** (`2026-11-30 10:24:19 +0600`, `build: enforce persistent release signing`) | `CONFIRMED` |
| **Local Workspace `.git` & Signing** | **Absent** (`test -d .git` = `NO_GIT`). Zero `native/local.properties` or `.local-signing/` created. | `CONFIRMED` |
| **Current Task Stage** | **Repo Audit, Documentation Reconciliation & Fresh Packaging Complete:** Reconciled `docs/COHESION_PROGRESS.md`, `docs/SESSION_HANDOFF.md`, `docs/CURRENT_*.md`, `docs/README.md`, `AI_PROTECTED_BOUNDARIES.md`, and `AI_DECISION_LOG.md`; upgraded `PluginsScreens.kt` transient forms to `rememberSaveable`; added `bloomplugin` to Workbox precache (`vite.config.ts`); updated `scripts/package_deliverables.py` (`samples/`, `versionCode 36`) and regenerated fresh `public/downloads/` + `dist/downloads/` ZIPs and reconciled `mirrors.json` (`localApkAvailable: false`, `mirrors: []`). Native toolchain checks remain explicitly **`BLOCKED`** in this container. | `CONFIRMED` |

---

## 2. Application & Build Identity

| Surface | Application ID / Package | Namespace | Version | SDK / Stack |
|---|---|---|---|---|
| **Official Native Android (`native/`)** | `io.github.mobinis.cairn` | `com.selfcarehero.nativeapp` (`PROTECTED`) | `versionCode = 36`, `versionName = "3.5.0"` | `minSdk 26`, `compileSdk 36`, `targetSdk 36`; Kotlin 2.0.21 + Compose BOM `2024.12.01` + Room v4 + `state_vault` `STORAGE_VERSION = 25` + isolated `filesDir/cairn_plugins_v1` |
| **Web PWA & Preview (`src/`)** | `self-care-hero` (`core` preset uses `io.github.mobinis.cairn`) | N/A | `3.5.0` (`STORAGE_VERSION = 25`, isolated `cairn_plugins_v1::`) | React 19, TypeScript 5.7.3, Vite 6, Tailwind CSS v4, `vite-plugin-pwa` (23 precache entries incl. `.bloomplugin`) |
| **Legacy `app/` (`OPEN-002` staged)** | `com.aistudio.selfcarehero.kzpvqw` | `com.example.selfcarehero` | `25` / `"2.5.0"` | `24 / 35 / 35` Kotlin/Compose WebView host; frozen |
| **Legacy `android/` (`OPEN-003` frozen)** | `com.bloomquest.app` | `com.bloomquest.app` | `26` / `"3.4.0"` | `22 / 34 / 34` Capacitor 8.6 Java wrapper (frozen, disabled in CI) |

---

## 3. Signing, Binaries, Lockfiles, Remodeling & Plugin Status

- **Permanent Release Keystore (`OPEN-001` Option B — `CONFIRMED` Absence Locally):**
  - `/app/applet/.local-signing/` and `native/.local-signing/` are **NOT present** in this container (`CONFIRMED`). Under Rule 5 & Rule 9, **never** regenerate a replacement automatically.
- **Local APKs, Deliverables & Toolchain Reality (`BLOCKED` Native / `CONFIRMED` Fresh ZIPs):**
  - Container inspection (`command -v java javac gradle adb aapt2 apksigner` and `test -d /opt/android-sdk`) confirms **ALL** Android/Java build tools and `.apk` binaries are **`MISSING`** (`BLOCKED`).
  - `native/debug-only.keystore` exists on disk. `public/downloads/mirrors.json` keeps `localApkAvailable: false`, `localDebugApkAvailable: false`, `mirrors: []`, and now references the freshly packaged 2026-12-05 ZIPs:
    - `BloomQuest-v3.5.0-Web-and-Docs.zip` / `Cairn-v3.5.0-Offline-Web.zip`: `3,647,906` bytes (SHA-256 `f765274d3bf995c926fa933089953426c0529cb1a3605086cf80c4d863a9a978`)
    - `BloomQuest-v3.5.0-Source-and-AndroidCI.zip` / `Cairn-v3.5.0-Complete-Release.zip`: `13,235,455` bytes (SHA-256 `5f52dc48325444248fb21c21e73f744ed3ce3fef866125820722164bdaf867e7`)
- **Verification Gate (`COMPLETE` Live Web/Contract/Browser vs `BLOCKED` Native/Device):**
  - **Web, Contract & Browser Checks (`COMPLETE` Live `2026-12-05`):**
    - `npm test`: **`348 / 348` PASS** across `47` suites (`0` fail, `0` skipped), including `tests/pluginPlatformParity.test.ts` (`7 / 7` PASS) and `tests/timeBlockTimerAndWaveParity.test.ts` (`5 / 5` PASS).
    - `bun x tsc --noEmit` (`lint_applet`): **`0` errors**.
    - `vite build` (`compile_applet`): **PASS** (`23` precache entries incl. `daily-calm-checkin.bloomplugin`).
    - `npm run verify:alarm-lock`: **`7 / 7` OK**.
    - `npx tsx --test tests/audit/expensive-device-reality-audit.test.ts`: **`23 / 23` PASS** (`4` suites).
    - Kotlin static AST/delimiter & cross-symbol audit: **`121` files, `0` errors**, `0` missing symbols or Ink & Ember theme violations.
    - Headless Chromium (`playwright-cli`, `1440x900` & `390x844` against restarted `http://localhost:3000`): **`0` console/page errors**; verified Downloads hub (`/api/apk-status` + honest `"No Local APK Binary"` + fresh ZIP sizes), `Today` Quick-Action slot, and `Plugins & Studio` visual builder.
    - Protected boundaries: `storagePersistence.ts` (`STORAGE_VERSION = 25`), `cloudCryptoBackup.ts`, Room `v4` (`data/*`), `alarms/*`, `AndroidManifest.xml`, `build.gradle.kts`, and signing remain untouched.
  - **Native Checks (`BLOCKED` in Container):**
    - `:app:compileDebugKotlin`, `:app:testDebugUnitTest` (incl. `PluginPlatformContractTest.kt` & `TimeBlockTimerAndWaveParityTest.kt`), `:app:lintDebug`, `:app:assembleDebug`, `:app:assembleRelease`, `RoomMigrationContractTest` (`schemas/1.json` absent), emulator tests, and physical phone QA are **`BLOCKED`** until run in an environment with JDK 17 + Android SDK 36 + Gradle (+ `.local-signing/` for release).
- **Feature & Schema Gate Status:**
  - **Time Blocking Complete Parity (`Now / Plan / Review`, Wave Horizon, 24h Radial Dial, Epoch Timer, Future Horizon, Buffers, Scope Variants, Recovery Adaptation, Past-Time Logging, Review Insights):** Web Preview **`COMPLETE`**; Native Kotlin **`PARTIAL`** (code + JUnit specs updated on disk; native compile/test/APK/device QA **`BLOCKED`**).
  - **Batch 8 Plugin Platform & Visual Drag-and-Drop Builder (`.bloomplugin`, `plugin-contract-v1.json`, deny-by-default capabilities, isolated `cairn_plugins_v1` storage, lifecycle + rollback + backup/restore, declarative interpreter, visual drag-and-drop & accessible outline builder + simulator):** Web Preview **`COMPLETE`** (`348/348`, Chromium QA PASS); Native Kotlin (`PluginSchemaAndProfile.kt`, `PluginsScreens.kt` w/ `rememberSaveable` resilience, `PluginPlatformContractTest.kt`, `TodayNavigationEngine.kt`, `SanctuaryViewModel.kt`, `GlobalModals.kt`, `SettingsScreen.kt`, `TodayScreen.kt`, `MainActivity.kt`) **`PARTIAL`** (implemented on disk; compile/unit tests/lint/APK/device QA **`BLOCKED`** in container).
  - **Shared `OPEN-008` Relational Migration / PracticeRecords / Transformation / Challenge / Learning Expansion (`v25 -> v26`):** **`NEEDS_DECISION` / `DEFERRED`** (`OPEN-008` preserved cleanly; Room stays `v4` and JSON stays `STORAGE_VERSION = 25`).

---

## 4. Next Action (`GATE`)

1. Run native verification in a machine/CI runner with JDK 17 + Android SDK 36 (`./native/gradlew -p native testDebugUnitTest lintDebug assembleDebug`), verifying `PluginPlatformContractTest`, `TimeBlockTimerAndWaveParityTest`, `PluginsScreens`, `FocusSessionModal`, `WaveDialCanvasSwitcher`, TalkBack, process death, and Direct Boot on an Android emulator or device.
2. Restore `.local-signing/cairn-release.keystore` offline before building/signing any release APK (`./native/gradlew -p native assembleRelease` or `scripts/build_native_signed_apk.sh`).
3. Obtain explicit approval on `OPEN-008` before introducing relational Room tables (`MIGRATION_4_5`) or bumping `STORAGE_VERSION` beyond `25`.
