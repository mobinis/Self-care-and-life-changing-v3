# AI Current State — BloomQuest / Cairn (v3.5.0)

Last Verified: 2026-12-07 (**PHASE 3C VISUAL BUILDER v1 WRITTEN ON DISK; NATIVE BUILD/TEST `NOT_RUN` (`BLOCKED` IN CONTAINER):** Workspace `/app/applet` currently lacks `.git`, `java`/`javac`/`keytool`, Android SDK (`/opt/android-sdk`), `adb`, `apksigner`, `native/app/build/outputs/apk/debug/app-debug.apk`, and `.local-signing/`. Phases 2a–3c (`PluginVisualBuilderContracts.kt`, `PluginSchemaAndProfile.kt`, `PluginExportContext.kt`, `PluginDraftImporter.kt`, `PluginArchiveAndS2Validator.kt`, `PluginLifecycleAndRuntime.kt`, `SanctuaryViewModel.kt`, `PluginsScreens.kt`, synced `docs/plugin-context/*`, 34-row `docs/UI_PARITY_LEDGER.md`, tests `#01`–`#64`) are written & statically verified on disk; `npm run verify:alarm-lock` **7/7 OK**, `21/21` protected native SHA-256 unchanged, `npx tsc --noEmit` **0 errors**, `npm run build` **PASS**; Gradle `:app:testDebugUnitTest` / `:app:lintDebug` / `:app:assembleDebug` / Device QA / TalkBack / Fresh-AI remain **`NOT_RUN` / `BLOCKED`** `[D-001]`)

---

## 1. Repository, Git & Provenance State

| Field | Current Fact | Status |
|---|---|---|
| **Workspace Path** | `/app/applet` | `CONFIRMED` |
| **Upstream Repository** | `https://github.com/mobinis/Self-care-and-life-changing-v3.git` | `CONFIRMED` |
| **Original Audited Commit** | `4acb002a7d874002e7889840411d3874b7ab7e8` (`2026-11-28`, `chore: rebrand to Cairn and update to v3.5.0`) | `CONFIRMED` |
| **Cleanup Commits Upstream** | `cdbb6f95` (`2026-11-30`) -> **`f97a299eb274408dc26403b63867d92dea617e24`** (`2026-11-30 10:24:19 +0600`, `build: enforce persistent release signing`) | `CONFIRMED` |
| **Local Workspace `.git` & Signing** | **Absent** (`test -d .git` = `NO_GIT`). Zero `native/local.properties` or `.local-signing/` present. | `CONFIRMED` |
| **Current Task Stage** | **Phase 3c — Visual Builder v1 On Disk (`PARTIAL` pending native compile/test):** Added `PluginVisualBuilderContracts.kt`, `PluginNodeType.CONTAINER`, pre-commit drop/connection guardrails, 12-metric live compatibility checker, Canvas + Accessible Outline parity, catalog Property Form inspector, `.bloomdraft.json` bidirectional load/export, `SavedStateHandle` + disk process-death recovery preserving invalid local drafts, 10-gate pre-export ZIP/stage verification, synced 15-file `docs/plugin-context/*` & `daily-calm-checkin.bloomplugin`, 34-row `docs/UI_PARITY_LEDGER.md`, and tests `#56`–`#64`. | `COMPLETE_ON_DISK` (`NOT_RUN_NO_JDK`) |

---

## 2. Application & Build Identity

| Surface | Application ID / Package | Namespace | Version | SDK / Stack |
|---|---|---|---|---|
| **Official Native Android (`native/`)** | `io.github.mobinis.cairn` | `com.selfcarehero.nativeapp` (`PROTECTED`) | `versionCode = 36`, `versionName = "3.5.0"` | `minSdk 26`, `compileSdk 36`, `targetSdk 36`; Kotlin 2.0.21 + Compose BOM `2024.12.01` + Room v4 + `state_vault` `STORAGE_VERSION = 25` + isolated `filesDir/cairn_plugins_v1` |
| **Web PWA & Preview (`src/`)** | `self-care-hero` (`core` preset uses `io.github.mobinis.cairn`) | N/A | `3.5.0` (`STORAGE_VERSION = 25`, isolated `cairn_plugins_v1::`) | React 19, TypeScript 5.7.3, Vite 6, Tailwind CSS v4, `vite-plugin-pwa` (23 precache entries incl. `.bloomplugin`) |
| **Legacy `app/` (`OPEN-002` staged)** | `com.aistudio.selfcarehero.kzpvqw` | `com.example.selfcarehero` | `25` / `"2.5.0"` | `24 / 35 / 35` Kotlin/Compose WebView host; frozen |
| **Legacy `android/` (`OPEN-003` frozen)** | `com.bloomquest.app` | `com.bloomquest.app` | `26` / `"3.4.0"` | `22 / 34 / 34` Capacitor 8.6 Java wrapper (frozen, disabled in CI) |

---

## 3. Signing, Binaries, Lockfiles, Protected Boundaries & Plugin Status

- **Permanent Release Keystore (`OPEN-001` Option B — `CONFIRMED` Absence Locally):**
  - `/app/applet/.local-signing/` and `native/.local-signing/` are **NOT present** in this container (`CONFIRMED`). Under Rule 5 & Rule 9, **never** regenerate a replacement automatically.
- **Native Build & APK Deliverables (2026-12-07 Container State):**
  - **Container Native Toolchain:** `java`, `javac`, `keytool`, `gradle`, `adb`, `apksigner`, `/opt/jdk*`, `/opt/android-sdk*`, and `native/app/build/outputs/apk/debug/app-debug.apk` are ALL currently **absent** in this container (`BLOCKED`).
  - Historical 2026-12-05 APK builds predated Phases 2a–3c plugin changes; a fresh `:app:testDebugUnitTest`, `:app:lintDebug`, and `:app:assembleDebug` is required on a runner with JDK 17 + Android SDK 36.
- **Verification Gate Summary (`2026-12-07` After Final Edit):**
  - **Protected Boundaries:** `npm run verify:alarm-lock` (**`7 / 7` OK**); `sha256sum` across all **21/21** protected native files matches Phase 1 baseline cleanly.
  - **Web Build & Typecheck:** `npx tsc --noEmit` (**`0` errors**); `npm run build` (**PASS**, `2396` modules, `23` precache entries).
  - **Static Kotlin & Context Checks:** Python delimiter balance (`0` errors across all 10 Kotlin source/test files), ViewModel/Builder symbol cross-references (`80/80` ViewModel calls & `22/22` `PluginVisualBuilderEngine` calls resolved), 15/15 `docs/plugin-context/*` files valid & synced, `DAILY_CALM_CHECKIN_PACKAGE` & `daily-calm-checkin.bloomplugin` SHA-256 bit-identical.
  - **Native Gradle / Device / TalkBack / Fresh-AI (`NOT_RUN` / `BLOCKED`):** `:app:testDebugUnitTest` (`#01`–`#64`), `:app:lintDebug`, `:app:assembleDebug`, physical device QA, TalkBack/200% font/dark/high-contrast verification, and Fresh-AI external test remain **`NOT_RUN`** / **`BLOCKED`** here.
- **Feature & Schema Gate Status:**
  - **Time Blocking Complete Parity:** Implemented (`2026-12-03` verified; re-verification needed alongside Phase 2–3c on Android runner).
  - **BloomPlugin Phases 2a–3c (`Offline Runtime`, `Export Context`, `Import AI Draft`, `Visual Builder v1`):** **Implemented on disk** (`tests #01–#64`); runtime Gradle/APK/Device/Fresh-AI verification pending `[D-001]`.
  - **Tiers 2–5 (`Psycho-Cybernetics`, `Second Brain`, `Journal Hub`, `HOME_CARD`/`QUICK_ACTION` contributions, Theme/Font/Anim/Audio packs, Ringtone, Watch Dials) & `OPEN-008` (`v25 -> v26`):** **Strictly `DEFERRED` / `NOT SUPPORTED`**.

---

## 4. Next Action (`GATE`)

1. Run `sh native/gradlew -p native testDebugUnitTest lintDebug assembleDebug --no-daemon` on CI (`.github/workflows/native.yml`) or a JDK 17 + Android SDK 36 environment (`[D-001]`).
2. Install the resulting Debug APK on an Android device/emulator to verify Visual Builder v1 Canvas & Outline parity, TalkBack/a11y, process recreation, Direct Boot, and protected alarms, plus run S9.8 Fresh-AI testing.
3. Supply offline `.local-signing/cairn-release.keystore` (`DEC-006`) before release signing, and resolve `[D-003]`–`[D-006]` / `OPEN-008` before starting Phase 4–6.
