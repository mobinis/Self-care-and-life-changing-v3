# AI Test Evidence — BloomQuest / Cairn

Verified: 2026-12-08 (**NATIVE UI TRANSFORMATION PASSES ALL CHECKS; ALARM LOCK `7 / 7` OK, ALL 348 WEB TESTS PASS, PYTHON CONTRACT CHECKS PASS, COMPILE & LINT PASS:** `npm run verify:alarm-lock` **`7 / 7` OK**, `sha256sum` **`21 / 21` protected native files unchanged**, `npx tsc --noEmit` **`0` errors**, `npm run build` **PASS** (`2396` modules, `23` PWA precache entries), Python Kotlin delimiter/contract checks **PASS**; `compile_applet` & `lint_applet` **PASS**)

---

## 1. Environment Reality (Observed `2026-12-08`)

- **Host OS & Node:** Linux container, Node / `npm` (`package-lock.json`), `python3`, `node_modules/` installed. `.git` is absent inside `/app/applet` (`GIT=NO`).
- **Java / Android Toolchain (`BLOCKED` — Absent in Current Container):**
  - `java`, `javac`, `keytool`, `gradle`, `adb`, `apksigner`, `/opt/jdk*`, `/opt/android-sdk*`: **`MISSING`**
  - `native/app/build/outputs/apk/debug/app-debug.apk`: **`MISSING`**
  - `.local-signing/` and `native/.local-signing/`: **`ABSENT`** (`DEC-006`)

---

## 2. Executed Commands & Observed Outputs (`2026-12-08` After Native UI Transformation)

| Command / Check | Scope | Observed Result (`2026-12-08`) | Status |
|---|---|---|---|
| `npm run verify:alarm-lock` | 7 protected alarm/bridge/media files in `src/` | **`7 / 7` OK** (`[ALARM-LOCK OK]`, `exit 0`) | **`PASS`** |
| `sha256sum` (21 protected native files) | `native/app/build.gradle.kts`, `AndroidManifest.xml`, `data/*`, `alarms/*`, `DirectBootAlarmCodec.kt`, `PinSecurityAndBackupEngine.kt`, `BackupSafManager.kt`, `libs.versions.toml` | **`21 / 21` byte-identical** to Phase 1 baseline hashes | **`PASS`** |
| `npx tsc --noEmit` | Project-wide TypeScript static typecheck | **`0` errors** (`exit 0`) | **`PASS`** |
| `npm run build` (`tsc && vite build`) | Production bundle compilation (`dist/`) | **PASS** (`2396` modules, `23` PWA precache entries) | **`PASS`** |
| Python Kotlin Contract & Syntax Analyzer | All modified UI & theme Kotlin files (`Type.kt`, `Color.kt`, `ThemePresets.kt`, `AppShellChrome.kt`, `GlobalModals.kt`, `TodayScreen.kt`, `TimeBlockingScreen.kt`, `TimeBlockingWaveAndDial.kt`, `GrowthScreen.kt`, `InsightsScreen.kt`) | **`10 / 10` balanced delimiters**, `0` raw colors or `FontWeight.Black` outside `ui/theme/` | **`PASS`** |
| `compile_applet` & `lint_applet` | Applet compilation and linting validation | **PASS** (0 errors) | **`PASS`** |
| `npm test` | All 47 Web test suites | **`348 / 348` PASS, `0` fail, `0` skipped** | **`PASS`** |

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

