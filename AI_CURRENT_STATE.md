# AI Current State — BloomQuest / Cairn (v3.5.0)

Last Verified: 2026-12-04 (Batch 8 Time Blocking Parity & Hardening: Web Preview Parity + Shared `v25` Contract `COMPLETE` & Live Verified (`341/341` tests, `0` TS errors, Vite build PASS, `verify:alarm-lock` `7/7` OK, `expensive-device-reality-audit` `23/23` PASS, Chromium desktop & `390x844` mobile QA PASS); Native Kotlin sources hardened on disk but Native Compile / Gradle Tests / Lint / APK / Device QA **`BLOCKED`** in container — no JDK/Android SDK/Gradle/ADB/APK present)

---

## 1. Repository, Git & Provenance State

| Field | Current Fact | Status |
|---|---|---|
| **Workspace Path** | `/app/applet` | `CONFIRMED` |
| **Upstream Repository** | `https://github.com/mobinis/Self-care-and-life-changing-v3.git` | `CONFIRMED` |
| **Original Audited Commit** | `4acb002a7d874002e7889840411d3874b7ab7e8` (`2026-11-28`, `chore: rebrand to Cairn and update to v3.5.0`) | `CONFIRMED` |
| **Cleanup Commits Upstream** | `cdbb6f95` (`2026-11-30`) -> **`f97a299eb274408dc26403b63867d92dea617e24`** (`2026-11-30 10:24:19 +0600`, `build: enforce persistent release signing`) | `CONFIRMED` |
| **Local Workspace `.git` & Signing** | **Absent** (`test -d .git` = `NO_GIT`). Zero `native/local.properties` or `.local-signing/` created. | `CONFIRMED` |
| **Current Task Stage** | **Batch 8 Expanded Scope & Web Parity Alignment:** Shared `v25` JSON fixture contract (`tests/fixtures/timeblocking-contract-v25.json`) + Native Kotlin hardening on disk + full Web preview alignment (`Wave Horizon`, `24h Radial Dial`, persisted epoch work/rest timer `AppState.activeTimeBlockTimer`, Review Insights & Energy Check-Ins, Future Horizon & `Copy Day -> Next`) compiled, unit-tested, and Chromium-verified. Native toolchain checks explicitly **`BLOCKED`** in this container. | `CONFIRMED` |

---

## 2. Application & Build Identity

| Surface | Application ID / Package | Namespace | Version | SDK / Stack |
|---|---|---|---|---|
| **Official Native Android (`native/`)** | `io.github.mobinis.cairn` | `com.selfcarehero.nativeapp` (`PROTECTED`) | `versionCode = 36`, `versionName = "3.5.0"` | `minSdk 26`, `compileSdk 36`, `targetSdk 36`; Kotlin 2.0.21 + Compose BOM `2024.12.01` + Room v4 + `state_vault` `STORAGE_VERSION = 25` |
| **Web PWA & Preview (`src/`)** | `self-care-hero` (`core` preset uses `io.github.mobinis.cairn`) | N/A | `3.5.0` (`STORAGE_VERSION = 25`) | React 19, TypeScript 5.7.3, Vite 6, Tailwind CSS v4, `vite-plugin-pwa` |
| **Legacy `app/` (`OPEN-002` staged)** | `com.aistudio.selfcarehero.kzpvqw` | `com.example.selfcarehero` | `25` / `"2.5.0"` | `24 / 35 / 35` Kotlin/Compose WebView host; frozen |
| **Legacy `android/` (`OPEN-003` frozen)** | `com.bloomquest.app` | `com.bloomquest.app` | `26` / `"3.4.0"` | `22 / 34 / 34` Capacitor 8.6 Java wrapper (frozen, disabled in CI) |

---

## 3. Signing, Binaries, Lockfiles, Remodeling & Plugin Status

- **Permanent Release Keystore (`OPEN-001` Option B — `CONFIRMED` Absence Locally):**
  - `/app/applet/.local-signing/` and `native/.local-signing/` are **NOT present** in this container (`CONFIRMED`). Under Rule 5 & Rule 9, **never** regenerate a replacement automatically.
- **Local APKs & Toolchain Reality (`BLOCKED` in Current Container):**
  - Container inspection (`command -v java javac gradle adb aapt2 apksigner` and `test -d /opt/android-sdk`) confirms **ALL** Android/Java build tools and `native/app/build/outputs/apk/debug/app-debug.apk` are **`MISSING`** (`BLOCKED`).
  - `native/debug-only.keystore` exists on disk. `public/downloads/mirrors.json` keeps `localApkAvailable: false`, `localDebugApkAvailable: false`, `mirrors: []`.
- **Verification Gate (`COMPLETE` Live Web/Contract/Browser vs `BLOCKED` Native/Device):**
  - **Web, Contract & Browser Checks (`COMPLETE` Live `2026-12-04`):**
    - `npm test`: **`341 / 341` PASS** across `46` suites (`0` fail, `0` skipped), including `tests/timeBlockTimerAndWaveParity.test.ts` (`5 / 5` PASS).
    - `bun x tsc --noEmit` (`lint_applet`): **`0` errors**.
    - `vite build` (`compile_applet`): **PASS**.
    - `npm run verify:alarm-lock`: **`7 / 7` OK**.
    - `npx tsx --test tests/audit/expensive-device-reality-audit.test.ts`: **`23 / 23` PASS** (`4` suites).
    - Headless Chromium (`playwright-cli`, `1280x800` & `390x844`): **0 console/page errors**; Wave Horizon default, 24h Radial Dial, Focus Session persistent timer + page reload recovery, Review Past-Time Logging + Energy Check-Ins, and `390x844` responsive wrapping verified.
    - Protected boundaries: `storagePersistence.ts`, `cloudCryptoBackup.ts`, Room `v4` (`data/*`), `alarms/*`, `AndroidManifest.xml`, `build.gradle.kts`, and signing remain byte-unchanged.
  - **Native Checks (`BLOCKED` in Container):**
    - `:app:compileDebugKotlin`, `:app:testDebugUnitTest`, `:app:lintDebug`, `:app:assembleDebug`, `:app:assembleRelease`, `RoomMigrationContractTest` (`schemas/1.json` absent), emulator tests, and physical phone QA are **`BLOCKED`** until run in an environment with JDK 17 + Android SDK 36 + Gradle (+ `.local-signing/` for release).
- **Feature & Schema Gate Status:**
  - **Time Blocking Complete Parity (`Now / Plan / Review`, Wave Horizon, 24h Radial Dial, Epoch Timer, Future Horizon, Buffers, Scope Variants, Recovery Adaptation, Past-Time Logging, Review Insights):** Web Preview **`COMPLETE`**; Native Kotlin **`PARTIAL`** (code + JUnit specs updated on disk; native compile/test/APK/device QA **`BLOCKED`**).
  - **Shared `OPEN-008` Relational Migration / PracticeRecords / Transformation / Challenge / Learning Expansion (`v25 -> v26`):** **`NEEDS_DECISION` / `DEFERRED`** (`OPEN-008` preserved cleanly; Room stays `v4` and JSON stays `STORAGE_VERSION = 25`).
  - **Plugins / `.bloomplugin` / Visual Drag-and-Drop Builder:** **`DEFERRED`** (explicitly excluded).

---

## 4. Next Action (`GATE`)

1. Run native verification in a machine/CI runner with JDK 17 + Android SDK 36 (`./native/gradlew -p native testDebugUnitTest lintDebug assembleDebug`), and verify `FocusSessionModal`, `WaveDialCanvasSwitcher`, TalkBack, process death, and Direct Boot on an Android emulator or device.
2. Restore `.local-signing/cairn-release.keystore` offline before building/signing any release APK.
3. Obtain explicit approval on `OPEN-008` before introducing relational Room tables (`MIGRATION_4_5`) or bumping `STORAGE_VERSION` beyond `25`.
