# AI Test Evidence — BloomQuest / Cairn

Verified: 2026-12-07 (**PHASE 3C STATIC & PROTECTED-BOUNDARY CHECKS PASS; NATIVE GRADLE / APK / DEVICE CHECKS `NOT_RUN` / `BLOCKED` IN CONTAINER:** `npm run verify:alarm-lock` **`7 / 7` OK**, `sha256sum` **`21 / 21` protected native files unchanged**, `npx tsc --noEmit` **`0` errors**, `npm run build` **PASS** (`2396` modules, `23` PWA precache entries), Python Kotlin delimiter/symbol/context-pack/sample-bundle check **PASS**; `:app:testDebugUnitTest` (`#01`–`#64`), `:app:lintDebug`, `:app:assembleDebug`, Device QA, TalkBack, and Fresh-AI remain **`NOT_RUN` / `BLOCKED`** because `java`, `javac`, `gradle`, Android SDK, `adb`, and `apksigner` are absent in the container)

---

## 1. Environment Reality (Observed `2026-12-07`)

- **Host OS & Node:** Linux container, Node / `npm` (`package-lock.json`), `python3`, `node_modules/` installed. `.git` is absent inside `/app/applet` (`GIT=NO`).
- **Java / Android Toolchain (`BLOCKED` — Absent in Current Container):**
  - `java`, `javac`, `keytool`, `gradle`, `adb`, `apksigner`, `/opt/jdk*`, `/opt/android-sdk*`: **`MISSING`**
  - `native/app/build/outputs/apk/debug/app-debug.apk`: **`MISSING`** (earlier 2026-12-05 container build pre-dated Phases 2a–3c)
  - `.local-signing/` and `native/.local-signing/`: **`ABSENT`** (`DEC-006`)

---

## 2. Executed Commands & Observed Outputs (`2026-12-07` After Final Edit)

| Command / Check | Scope | Observed Result (`2026-12-07`) | Status |
|---|---|---|---|
| `npm run verify:alarm-lock` | 7 protected alarm/bridge/media files in `src/` | **`7 / 7` OK** (`[ALARM-LOCK OK]`, `exit 0`) | **`PASS`** |
| `sha256sum` (21 protected native files) | `native/app/build.gradle.kts`, `AndroidManifest.xml`, `data/*`, `alarms/*`, `DirectBootAlarmCodec.kt`, `PinSecurityAndBackupEngine.kt`, `BackupSafManager.kt`, `libs.versions.toml` | **`21 / 21` byte-identical** to Phase 1 baseline hashes | **`PASS`** |
| `npx tsc --noEmit` | Project-wide TypeScript static typecheck | **`0` errors** (`exit 0`) | **`PASS`** |
| `npm run build` (`tsc && vite build`) | Production bundle compilation (`dist/`) | **PASS** (`2396` modules, `23` PWA precache entries) | **`PASS`** |
| Python Kotlin Static Analyzer | All `10` plugin/UI/test `.kt` files (`PluginVisualBuilderContracts`, `PluginSchemaAndProfile`, `PluginExportContext`, `PluginDraftImporter`, `PluginArchiveAndS2Validator`, `PluginLifecycleAndRuntime`, `SanctuaryViewModel`, `PluginsScreens`, `PluginPlatformContractTest`, `PluginHostRobolectricTest`) | **`10 / 10` balanced delimiters**, `80 / 80` `viewModel.*` calls matched, `22 / 22` `PluginVisualBuilderEngine.*` calls matched, `0` missing symbols | **`PASS`** |
| Python Context Pack & Sample Bundle Check | All `15` `docs/plugin-context/*` files + `DAILY_CALM_CHECKIN_PACKAGE/` + `daily-calm-checkin.bloomplugin` | **`15 / 15` valid JSON/Markdown**, `container` node & `PHASE_3C_VISUAL_BUILDER_V1_ON_DISK_BUILD_UNVERIFIED_IN_CONTAINER` synced; ZIP & folder bit-identical with valid `SHA256SUMS.json` | **`PASS`** |

---

## 3. Blocked / Not Run Suites (`2026-12-07`)

| Check / Command | Why Blocked / Not Run | Required Environment / Action | Status |
|---|---|---|---|
| `sh native/gradlew -p native testDebugUnitTest --no-daemon` (`#01`–`#64`) | `java`/`javac` and Android SDK absent in container | Run on CI (`.github/workflows/native.yml`) or host with JDK 17 + Android SDK 36 | **`NOT_RUN`** (`BLOCKED`) |
| `sh native/gradlew -p native lintDebug --no-daemon` | `java` and Android SDK absent in container | Same as above | **`NOT_RUN`** (`BLOCKED`) |
| `sh native/gradlew -p native assembleDebug --no-daemon` & APK identity/SHA-256 verify | `java`, Android SDK, `apksigner`, and `aapt2` absent in container | Same as above | **`NOT_RUN`** (`BLOCKED`) |
| Signed Release APK (`Cairn-v3.5.0-release.apk`) | `.local-signing/cairn-release.keystore` (`DEC-006`) absent | User supplies offline `.local-signing/cairn-release.keystore` | **`BLOCKED`** |
| Device / Emulator / TalkBack / Process Death / Protected Alarm Smoke QA | No `adb`, `/dev/kvm`, or physical device attached | Physical Android phone / emulator | **`NOT_RUN`** (`UNVERIFIED`) |
| S9.8 Fresh-AI Bidirectional `.bloomdraft.json` External Test | Requires external AI sessions outside offline build container | Run with external AI sessions after native APK build | **`NOT_RUN`** (`UNVERIFIED`) |

