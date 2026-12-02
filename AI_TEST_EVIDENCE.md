# AI Test Evidence — BloomQuest / Cairn

Verified: 2026-12-02 (Post-Native Android Feynman Recall Recovery & Parity Completion)

---

## 1. Environment Reality

- **Host OS & Node:** Linux x64, Node `v22.23.5`, npm `10.9.9` (canonical), OpenSSL, Python `3`, `git` CLI (`not a git repository`), `node_modules/` installed.
- **Java / Android SDK:** `JAVA_HOME`, `ANDROID_HOME`, and `ANDROID_SDK_ROOT` are unset; `java`, `javac`, `keytool`, `gradle`, `adb`, `sdkmanager`, and `apksigner` are **NOT installed** (`BLOCKED`). `bash ./native/gradlew -p native --version` failed cleanly: `ERROR: JAVA_HOME is not set and no 'java' command could be found in your PATH.`
- **Android Devices / Emulators, APKs & Keystore:** None (`0` `.apk` files, `0` devices/emulators, `native/app/src/androidTest/` absent, `.local-signing/` absent — `BLOCKED`).

---

## 2. Executed Commands & Observed Outputs (`CONFIRMED`, Post-Feynman Recovery Edits)

| Command / Check | Scope | Observed Result | Status |
|---|---|---|---|
| `npm run verify:alarm-lock` | 7 protected alarm/bridge/media files (`scripts/verify-alarm-lock.mjs`) | **`7 / 7` OK** (`[ALARM-LOCK OK]`, `exit 0`) | `CONFIRMED` |
| `npm test` (`npx tsx --test tests/*.test.ts`) | `46` Web test files (`46` suites) | **`334 / 334` PASS, `0` fail, `0` skipped** | `CONFIRMED` |
| `lint_applet` (`tsc --noEmit`) | Project-wide TypeScript static typecheck | **`0` errors** (`exit 0`) | `CONFIRMED` |
| `compile_applet` (`vite build`) | Production Web & Workbox PWA build (`vite build`) | **PASS** (`Build succeeded - the applet is compiled`) | `CONFIRMED` |
| `npx --yes tsx --test tests/audit/expensive-device-reality-audit.test.ts` | Device reality static audit (`23` checks, `4` suites) | **`23 / 23` PASS, `0` FAIL** (`exit 0`) | `CONFIRMED` |
| Static Kotlin Contract & Symbol Audit (Node check across `native/app/src/main` & all 5 Feynman Recall `.kt` files) | Verified Ink & Ember literal rule (`Color(0x...)` outside `ui/theme/`), `0` `Color.White` in Feynman files, brand contract literals, `SanctuarySectionCard` public visibility (`TodayScreen.kt:1941`), pure Kotlin `FeynmanEngine.kt` (`0` `android.*` imports), balanced `()`/`{}`/`[]` across all 5 files, `0` unresolved `FeynmanEngine.*`/`viewModel.*` members, and `DEC-013` (`LearnItem`/`LearnedItem` zero `isArchived`) | **`KOTLIN_CHECK_ERRORS=0`** (`0` raw hex violations, `0` unallowlisted brand literals, `0` unbalanced delimiters, `0` unresolved `FeynmanEngine`/`viewModel` references) | `CONFIRMED` (Static only — NOT Kotlin compilation) |
| Protected-boundary `stat` timestamp audit | `build.gradle.kts`, `AndroidManifest.xml`, `Models.kt`, `SanctuaryRepository.kt`, `MainActivity.kt`, `TodayScreen.kt`, `TimeBlockingScreen.kt`, `FeynmanEngine.kt`, `GrowthScreen.kt` | **`0` unintended modifications** (only `FeynmanRecallSection.kt`, `SanctuaryViewModel.kt`, `FeynmanRecallParityTest.kt` carry recovery edit mtimes) | `CONFIRMED` |

---

## 3. Blocked Tests & Unverified Claims (`BLOCKED` / `REPORTED`)

| Category | Exact Suite / Target | Blocker | Status |
|---|---|---|---|
| **Native Kotlin Compilation & JVM Unit Tests** | `./native/gradlew -p native testDebugUnitTest --no-daemon` (existing `24` files + uncompiled `TimeBlockLifecycleParityTest.kt`, `TodayAndNavigationParityTest.kt`, and expanded `FeynmanRecallParityTest.kt` + `ScienceEnginesParityTest.kt`) | Missing JDK 17 & Android SDK 36 in container | **`BLOCKED`** (`written, not compiled in container`) |
| **Android Lint** | `./native/gradlew -p native lintDebug --no-daemon` | Missing JDK 17 & Android SDK 36 | **`BLOCKED`** |
| **Native Debug & Release APK Builds + Release Signing** | `./native/gradlew -p native assembleDebug` / `assembleRelease` & `apksigner verify` | Missing JDK 17 & Android SDK 36; `.local-signing/` keystore currently absent in workspace | **`BLOCKED`** |
| **Room Schema v1 -> v4 Migration Execution** | `RoomMigrationContractTest` (`schemas/2.json`, `3.json`, `4.json` exist; **`1.json` absent**) | Blocked on JDK/SDK + missing `1.json` baseline | **`BLOCKED`** |
| **Encrypted `.scb` Backup / Import Tests** | `EncryptedBackupAndGrowthLabTest`, `PinSecurity`, SAF round-trip | Blocked on JDK/SDK (and SAF UI requires device/emulator) | **`BLOCKED`** |
| **Android Instrumentation (`androidTest`), Process Death, Rotation, Accessibility, Offline, Alarm Regression & Emulator/Physical-Device Tests** | Compose UI runtime tests, configuration change / process-death `rememberSaveable` verification (`editingTopicId`, `navHistoryRaw`, `showMoreToday`, `selectedGrowthHub`), TalkBack screen reader audit, Light/Dark contrast runtime audit, `PHONE_TEST_CHECKLIST.md` (`C1–C18`, `GD1–GD20`), `PHONE_TEST_LIST.md` (`#1–#14`), `SELFTEST_SPEC.md`, Direct Boot pre-unlock reboot, Doze, DND, R8 runtime | `native/app/src/androidTest/` does not exist; zero Android devices/emulators; zero `.apk` binaries on disk; missing JDK/SDK | **`BLOCKED`** (`needs emulator / phone test`) |
