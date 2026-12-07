# AI Current State — BloomQuest / Cairn (v3.5.0)

Last Verified: 2026-12-05 (**SIGNED DEBUG APK BUILT & VERIFIED:** `:app:testDebugUnitTest` **`176 / 176` PASS** (`32` suites), `:app:lintDebug` **`0` errors**, `:app:assembleDebug` **PASS** -> `Cairn-v3.5.0-debug.apk` (`23,356,465` B, v2+v3 verified, hosted locally & on Gofile `https://gofile.io/d/lTIjvjqJ`), `:app:assembleRelease` R8 compilation/shrinking **PASS** (`app-release-unsigned.apk`), Web `348/348` PASS, `7/7` alarm-lock OK, `0` TS errors, Vite build PASS, Chromium QA PASS; **Release Signing (`Cairn-v3.5.0-release.apk`) = `BLOCKED`** pending `.local-signing/cairn-release.keystore` (`DEC-006`); **Physical Phone QA = `BLOCKED` (`needs phone test`)**)

---

## 1. Repository, Git & Provenance State

| Field | Current Fact | Status |
|---|---|---|
| **Workspace Path** | `/app/applet` | `CONFIRMED` |
| **Upstream Repository** | `https://github.com/mobinis/Self-care-and-life-changing-v3.git` | `CONFIRMED` |
| **Original Audited Commit** | `4acb002a7d874002e7889840411d3874b7ab7e8` (`2026-11-28`, `chore: rebrand to Cairn and update to v3.5.0`) | `CONFIRMED` |
| **Cleanup Commits Upstream** | `cdbb6f95` (`2026-11-30`) -> **`f97a299eb274408dc26403b63867d92dea617e24`** (`2026-11-30 10:24:19 +0600`, `build: enforce persistent release signing`) | `CONFIRMED` |
| **Local Workspace `.git` & Signing** | **Absent** (`test -d .git` = `NO_GIT`). Zero `native/local.properties` or `.local-signing/` created. | `CONFIRMED` |
| **Current Task Stage** | **Native Verification, Signed Debug APK & Gofile Hosting Complete:** Provisioned JDK `17.0.21.1+2` + Android SDK 35/36 (`build-tools;36.0.0`); added R8 `kotlinx.serialization` rules (`proguard-rules.pro`), resolved missing imports (`SanctuaryViewModel.kt`, `TimeBlockingReviewAndWeek.kt`), fixed `TimeBlockLifecycleEngine.kt` malformed-slot parity bug, updated `Chunk3UiAndWidgetContractTest.kt` (11 routes) & `PluginPlatformContractTest.kt` (`field_note` + capability declarations); verified `176/176` unit tests, `lintDebug` (`0` errors), signed Debug APK (`aapt2`/`zipalign`/`apksigner`/zero-WebView), R8 unsigned release compilation, staged `/downloads/Cairn-v3.5.0-debug.apk`, and uploaded to `https://gofile.io/d/lTIjvjqJ`. | `CONFIRMED` |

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
- **Built & Staged APK Deliverables (`2026-12-05`):**
  - **Verified Signed Debug APK (`Cairn-v3.5.0-debug.apk`) — `CONFIRMED`:**
    - Path: `native/app/build/outputs/apk/debug/app-debug.apk` & staged (`*.apk` gitignored) at `public/downloads/Cairn-v3.5.0-debug.apk` + `.sha256`.
    - Size / SHA-256: **`23,356,465` bytes** (`22.27 MB`) | `2079a1a7adc8a982077ce6d9db0b9f5dab943910f7bbf81f1cdfb499c1ed3946`.
    - Signed with `native/debug-only.keystore` (`CN=SelfCareHero Debug, O=SelfCareHero, C=US`, cert SHA-256 `1d7d2ecb97ab4b799cac1259369c9e98368cb41d273d252423350983bd99fe48`, APK Signature Scheme v2 + v3, `zipalign -c -v 4` PASS, zero `.html`/`.js`/`WebView`).
    - Download URLs: `/downloads/Cairn-v3.5.0-debug.apk` (live HTTP `200` on `localhost:3000`) & temporary guest upload on Gofile.io `https://gofile.io/d/lTIjvjqJ` (`HTTP 200` verified). `mirrors.json` sets `"localDebugApkAvailable": true`, `"localApkAvailable": false`.
  - **Release Build (`:app:assembleRelease`) — R8 Compile `CONFIRMED` / Release Signing `BLOCKED`:**
    - `compileReleaseKotlin`, `lintVitalRelease`, `minifyReleaseWithR8`, `shrinkReleaseRes`, and `packageRelease` succeeded (`app-release-unsigned.apk`, `3,641,483` bytes). **NOT signed or distributed** because `.local-signing/cairn-release.keystore` is absent (`DEC-006`).
  - **ZIP Archives (`public/downloads/`):**
    - `BloomQuest-v3.5.0-Web-and-Docs.zip` / `Cairn-v3.5.0-Offline-Web.zip`: `3,647,906` bytes (SHA-256 `f765274d3bf995c926fa933089953426c0529cb1a3605086cf80c4d863a9a978`)
    - `BloomQuest-v3.5.0-Source-and-AndroidCI.zip` / `Cairn-v3.5.0-Complete-Release.zip`: `13,235,455` bytes (SHA-256 `5f52dc48325444248fb21c21e73f744ed3ce3fef866125820722164bdaf867e7`)
- **Verification Gate Summary (`2026-12-05`):**
  - **Native Gradle (`CONFIRMED` after final Kotlin/ProGuard edit):**
    - `:app:testDebugUnitTest`: **`176 / 176` PASS** across `32` suites (`0` fail, `0` errors, `0` skipped — incl. `PluginPlatformContractTest`, `TimeBlockTimerAndWaveParityTest`, `TimeBlockLifecycleParityTest`, `WholeAppPolishContractTest`).
    - `:app:lintDebug`: **PASS** (`0` errors, `86` warnings, `1` info).
    - `:app:assembleDebug` + `aapt2`/`zipalign`/`apksigner`/`unzip -l`: **PASS**.
    - `:app:assembleRelease` (`lintVitalRelease` + `minifyReleaseWithR8` + `shrinkReleaseRes`): **PASS** (unsigned output; release signing **`BLOCKED`**).
  - **Web, Contract & Browser Checks (`CONFIRMED`):**
    - `npm run verify:alarm-lock`: **`7 / 7` OK**.
    - `npx tsc --noEmit`: **`0` errors**.
    - `npm test`: **`348 / 348` PASS** across `47` suites.
    - `npm run build` (`vite build`): **PASS** (`23` precache entries).
    - `tests/audit/expensive-device-reality-audit.test.ts`: **`22 / 23` PASS** (1 pre-existing fail on untouched frozen `app/src/main/assets/web` zip check; `/api/apk-status` + ZIPs pass).
    - Headless Chromium (`playwright-cli` `1440x900` against restarted `http://localhost:3000`): **`0` console/page errors**; Downloads hub renders `Debug APK (22.27 MB)` + `Gofile.io (Signed Debug APK)` cleanly.
  - **Blocked Checks:**
    - **Signed Release APK (`Cairn-v3.5.0-release.apk`):** **`BLOCKED`** (`.local-signing/cairn-release.keystore` missing).
    - **Device / Emulator QA (`adb`, TalkBack, Direct Boot, Doze/DND, R8 runtime):** **`BLOCKED` (`needs phone test`)** (no `adb`, no `/dev/kvm`, no attached device, `androidTest` absent).
    - **`RoomMigrationContractTest` `1 -> 2`:** **`BLOCKED`** (`schemas/1.json` absent; `2->3->4` pass inside `testDebugUnitTest`).
- **Feature & Schema Gate Status:**
  - **Time Blocking Complete Parity (`Now / Plan / Review`, Wave Horizon, 24h Radial Dial, Epoch Timer, Future Horizon, Buffers, Scope Variants, Recovery Adaptation, Past-Time Logging, Review Insights):** **`compiled and tested here`** (Unit tests + Debug APK; physical device **`needs phone test`**).
  - **Batch 8 Plugin Platform & Visual Drag-and-Drop Builder (`.bloomplugin`, `plugin-contract-v1.json`, `cairn_plugins_v1` storage, bounded interpreter, `Today` Quick-Action slot, DnD & outline builder, 4-preset simulator):** **`compiled and tested here`** (Unit tests + Debug APK; physical device **`needs phone test`**).
  - **Shared `OPEN-008` Relational Migration / PracticeRecords / Transformation / Challenge / Learning Expansion (`v25 -> v26`):** **`NEEDS_DECISION` / `DEFERRED`** (Room stays `v4` and JSON stays `STORAGE_VERSION = 25`).

---

## 4. Next Action (`GATE`)

1. Install and verify `Cairn-v3.5.0-debug.apk` on a real Android phone (`docs/PHONE_TEST_CHECKLIST.md`: `C1–C18`, `GD1–GD20`, Direct Boot reboot, TalkBack, `PluginsScreens`, `TimeBlockingScreen`).
2. Supply the permanent `.local-signing/cairn-release.keystore` offline (`OPEN-001` Option B / `DEC-006`) and run `scripts/build_native_signed_apk.sh` when ready to ship a release-signed APK.
3. Obtain explicit approval on `OPEN-008` before introducing relational Room tables (`MIGRATION_4_5`) or bumping `STORAGE_VERSION` beyond `25`.
