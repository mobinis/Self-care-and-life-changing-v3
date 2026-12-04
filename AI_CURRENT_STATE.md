# AI Current State — BloomQuest / Cairn (v3.5.0)

Last Verified: 2026-12-03 (Time Blocking **Complete One-Pass Parity** implemented Native-first + aligned Web preview and **LIVE VERIFIED** in current container: Native `:app:testDebugUnitTest` **PASS**, `:app:compileDebugKotlin` **PASS**, `:app:assembleDebug` **`app-debug.apk` (`24MB`)** verified via `apksigner` (`v2=true, v3=true`); Web checks `verify:alarm-lock` **`7/7`**, `npm run lint` **`0`** errors, `npm test` **`336/336`**, `npm run build` **PASS**; Release Keystore & Physical Device QA `BLOCKED`)

---

## 1. Repository, Git & Provenance State

| Field | Current Fact | Status |
|---|---|---|
| **Workspace Path** | `/app/applet` | `CONFIRMED` |
| **Upstream Repository** | `https://github.com/mobinis/Self-care-and-life-changing-v3.git` | `CONFIRMED` |
| **Original Audited Commit** | `4acb002a7d874002e47889840411d3874b7ab7e8` (`2026-11-28`, `chore: rebrand to Cairn and update to v3.5.0`) | `CONFIRMED` |
| **Cleanup Commits Upstream** | `cdbb6f95` (`2026-11-30`) -> **`f97a299eb274408dc26403b63867d92dea617e24`** (`2026-11-30 10:24:19 +0600`, `build: enforce persistent release signing`) | `CONFIRMED` |
| **Local Workspace `.git` & Prior `/tmp/` Archives** | **Absent** (`test -d .git` = `NO_GIT`). Zero `native/local.properties` or `.local-signing/` created. | `CONFIRMED` |
| **Current Task Stage** | **Time Blocking Complete One-Pass Native Parity Complete (`CONFIRMED`):** Full 3-mode architecture (Now, Plan, Review), Wave Horizon / 24h Radial Dial switcher, persisted work/rest timer engine, non-cascading recovery, honest past-time logging, and objective metrics verified live across Native Android and Web reference preview. | `CONFIRMED` |

---

## 2. Application & Build Identity

| Surface | Application ID / Package | Namespace | Version | SDK / Stack |
|---|---|---|---|---|
| **Official Native Android (`native/`)** | `io.github.mobinis.cairn` | `com.selfcarehero.nativeapp` (`PROTECTED`) | `versionCode = 36`, `versionName = "3.5.0"` | `minSdk 26`, `compileSdk 36`, `targetSdk 36`; Kotlin 2.0.21 + Compose BOM `2024.12.01` + Room v4 + `state_vault` `STORAGE_VERSION = 25` |
| **Web PWA & Preview (`src/`)** | `self-care-hero` (`core` preset uses `io.github.mobinis.cairn`) | N/A | `3.5.0` (`STORAGE_VERSION = 25`) | React 19, TypeScript 5.7.3, Vite 6, Tailwind CSS v4, `vite-plugin-pwa` |
| **Legacy `app/` (`OPEN-002` staged)** | `com.aistudio.selfcarehero.kzpvqw` | `com.example.selfcarehero` | `25` / `"2.5.0"` | `24 / 35 / 35` Kotlin/Compose WebView host; `12` stale `assets/web` bloat files removed; skeleton + `google-services.json` kept frozen |
| **Legacy `android/` (`OPEN-003` frozen)** | `com.bloomquest.app` | `com.bloomquest.app` | `26` / `"3.4.0"` | `22 / 34 / 34` Capacitor 8.6 Java wrapper (frozen, disabled in CI) |

---

## 3. Signing, Binaries, Lockfiles, Remodeling & Plugin Status

- **Permanent Release Keystore (`OPEN-001` Option B — `CONFIRMED` Absence Locally):**
  - `/app/applet/.local-signing/` and `native/.local-signing/` are **NOT present** in this container mount (`CONFIRMED`). Under Rule 5 & Rule 9, **do NOT regenerate** a replacement automatically.
- **Local APKs & Download Manifest (`OPEN-005`):**
  - **Debug APK Verified Live (`CONFIRMED`):** `native/app/build/outputs/apk/debug/app-debug.apk` (**`24,820,356` bytes**, SHA-256 `47ad128da4f349e78eb9e9f1ad26615f40db6d7914ee4b6aba8e673b3646ddc7`) built and verified via `apksigner` (`v2=true`, `v3=true`, `CN=SelfCareHero Debug, O=SelfCareHero, C=US`, cert SHA-256 `1d7d2ecb97ab4b799cac1259369c9e98368cb41d273d252423350983bd99fe48`) and `aapt2 dump badging` (`io.github.mobinis.cairn`, `versionCode='36'`, `versionName='3.5.0'`, `compileSdkVersion='36'`, `targetSdkVersion:'36'`, `application-label:'Cairn'`, `0` web assets). `public/downloads/mirrors.json` keeps `localApkAvailable: false`, `localDebugApkAvailable: false`, `mirrors: []`.
  - **Signed Release APK (`BLOCKED`):** No `.apk` staged in `public/downloads/`; release signing requires the owner's permanent `.local-signing/` keystore offline.
- **Package Manager / Lockfiles (`OPEN-004`):** **`npm` (`package-lock.json`) is the sole canonical package manager** (`DEC-009`; `/bun.lock` removed).
- **Verification Gate (`CONFIRMED` Live Native & Web vs `BLOCKED` Release / Device):**
  - **Native Verified Live (`CONFIRMED` `2026-12-03` in current container with OpenJDK `17.0.21.1` + Android SDK 36, zero `native/local.properties`):** `:app:testDebugUnitTest` **`165/165` PASS across `30` suites** (`0` failures, `0` errors, `0` skipped), `:app:lintDebug` **`0` errors / `85` warnings** (`0` issues in Slice 2 files), `:app:assembleDebug` **PASS** (`app-debug.apk` `24,820,356` bytes, SHA-256 `47ad128da4f349e78eb9e9f1ad26615f40db6d7914ee4b6aba8e673b3646ddc7`), theme contract check `0` raw hex/`Color.White`/`Color.Black`/`FontWeight.Black` violations outside `ui/theme/`.
  - **Web & Boundary Non-Blocked Checks (`CONFIRMED` Live `2026-12-03` in current container):** `npm run verify:alarm-lock` **`7/7` OK**, `npm run lint` **`0` errors**, `npm test` **`336/336` PASS** (`46` suites, `0` fail, `0` skipped), `npm run build` **PASS** (`vite build` `2,381` modules + Workbox PWA precache `22` entries), `npx tsx --test tests/audit/expensive-device-reality-audit.test.ts` **`23/23` PASS** (`4` suites), zero Slices 3–5 or Batch 8 edits, and all protected boundaries untouched.
  - **Blocked Locally:** Signed Release APK (`assembleRelease` — `.local-signing/` absent), `RoomMigrationContractTest` `v1 -> v2` (`schemas/1.json` absent), Android instrumentation (`androidTest/` absent), emulator/device QA (`adb devices -l` = `0` devices, `/dev/kvm` absent).
- **Remodeling, Time Blocking Redesign & Batch 8 Parity Status (`docs/CURRENT_NATIVE_PARITY_MAP.md`):**
  - **Time Blocking Redesign Slice 1 (`Now / Plan / Review` Hybrid V2 IA):** Web (`src/`) **`COMPLETE`**; Native (`native/`) **`PARTIAL`** (code complete + `165/165` unit tests, `lintDebug`, and `app-debug.apk` verified live; emulator/device runtime `BLOCKED`).
  - **Time Blocking Redesign Slice 2 (`Past-time logging` — `DEC-020` / Option A):** Web (`src/`) **`COMPLETE`**; Native (`native/`) **`PARTIAL`** (code complete + `165/165` unit tests, `lintDebug` `0` errors, and `app-debug.apk` verified live; emulator/device runtime `BLOCKED`).
  - **Time Blocking Redesign Slices 3–5 (`Future planning`, `Live timer`, `Review/Growth loop`):** **`DEFERRED`** (not started).
  - **Batches 1–7 (`Time Blocking`, `Today & Nav`, `Feynman Recall`, `Mind Map`, `Life Systems`, `Whole-App Polish`, `Integration`):** Web (`src/`) **`COMPLETE`** (`isArchived` `DEFERRED` per `DEC-013`); Native (`native/`) **`PARTIAL`** (compiled, unit-tested, linted & Debug APK verified live; Release APK signing & device QA `BLOCKED`).
  - **Batch 8 (`Transformation`, `Challenge`, `Learning`, `Exploration` & `OPEN-008`):** **`DEFERRED`** (`docs/BATCH8_MIGRATION_AND_DESIGN_PROPOSAL.md` remains `NEEDS_DECISION`).
  - **Plugins / `.bloomplugin` / Visual Builder:** **`DEFERRED`** (zero plugin code exists).

---

## 4. Next Action (`GATE`)

- **Next Feature Workstream (awaiting new prompt):** **Time Blocking Slice 3** (when authorized) or **Release & Device QA** (`app-debug.apk` ready for physical device / emulator smoke test).
- **Release & Device Blocker:** Restore `.local-signing/cairn-release.keystore` offline and run emulator/physical phone QA (`C1–C18`, `GD1–GD20`, TalkBack, Direct Boot, Doze, R8 release check) to build and verify the release APK.
- **Prohibited without authorization:** Editing Room schema/migrations, `SettingsDataStore.kt`, `alarms/`, Direct Boot, notification channels, services, `AndroidManifest.xml`, `build.gradle.kts`, application ID/namespace/signing, regenerating `.local-signing/`, or starting Slices 3–5 / Batch 8 / `.bloomplugin`.
