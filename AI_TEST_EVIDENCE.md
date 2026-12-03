# AI Test Evidence — BloomQuest / Cairn

Verified: 2026-12-02 (Batch 7 `PARTIAL` — Native Compile, `158/158` Unit Tests, `lintDebug`, Debug APK & Web Regression Verified; Release Signing & Device QA Remain `BLOCKED`)

---

## 1. Environment Reality

- **Host OS & Node:** Linux x64, Node, npm (canonical), Python `3`, `node_modules/` installed. `.git` is absent inside `/app/applet`.
- **Java / Android SDK (`CONFIRMED` in Container):**
  - OpenJDK `17.0.21.1` (`/usr/lib/jvm/java-17-openjdk-amd64`)
  - Android SDK (`/opt/android-sdk`: `platforms;android-36`, `build-tools;36.0.0`, `build-tools;35.0.0`, `build-tools;34.0.0`, `platform-tools`)
  - Gradle `8.10.2` wrapper cached in `/root/.gradle` (env-passed; `native/local.properties` intentionally NOT created).
- **Android Devices / Emulators & Keystore (`BLOCKED`):**
  - `adb devices -l`: **`0` attached devices** (`adb kill-server` executed cleanly).
  - `/dev/kvm`: **absent** (no hardware emulator).
  - `native/app/src/androidTest/`: **absent**.
  - `.local-signing/` and `native/.local-signing/`: **absent** (no permanent release keystore locally).

---

## 2. Executed Commands & Observed Outputs (`CONFIRMED`, Post-Batch 7 Integration Fixes)

### A. Native Android (`native/`) Build, Unit Tests, Lint & APK Verification

| Command / Check | Scope | Observed Result | Status |
|---|---|---|---|
| `./native/gradlew -p native :app:compileDebugKotlin --no-daemon` | Full Kotlin debug source compilation | **PASS** (`0` errors; 2 existing deprecation warnings on `Icons.Filled.DriveFileMove` in `MindMapSection.kt:1011,1446`) | `CONFIRMED` |
| `./native/gradlew -p native testDebugUnitTest --no-daemon` | All `30` JUnit 4 suites in `native/app/src/test/` | **`158 / 158` PASS, `0` failures, `0` errors, `0` skipped** (see suite breakdown below) | `CONFIRMED` |
| `./native/gradlew -p native lintDebug --no-daemon` | Android Lint across `native/` (`lint-results-debug.txt` `28K`, `.html` `245K`, `.xml` `83K`) | **PASS — `0` errors, `85` warnings** (`51` `GradleDependency`, `13` `ObsoleteSdkInt`, `5` `UnusedAttribute`, `3` `UnusedResources`, `3` `AndroidGradlePluginVersion`, `2` `QueryPermissionsNeeded`, `2` `InlinedApi`, `2` `HardcodedText` in `widget_self_care_hero.xml`, `1` `UsableSpace`, `1` `RedundantLabel`, `1` `Overdraw`) | `CONFIRMED` |
| `./native/gradlew -p native assembleDebug --no-daemon` | Native Debug APK assembly (`native/app/build/outputs/apk/debug/app-debug.apk`, `22M`) | **PASS** (`BUILD SUCCESSFUL in 4m 12s`; SHA-256: `7cda45d6b4fadf5d5c503ef7b91e3e0f338d437d39ad048f8efe9f5988bd731b`) | `CONFIRMED` |
| `apksigner verify --print-certs --verbose native/app/build/outputs/apk/debug/app-debug.apk` | APK signature scheme & debug cert verification | **Verifies** (`v2=true`, `v3=true`; Signer #1 `CN=SelfCareHero Debug, O=SelfCareHero, C=US`; cert SHA-256 `1d7d2ecb97ab4b799cac1259369c9e98368cb41d273d252423350983bd99fe48`) | `CONFIRMED` |
| `aapt2 dump badging native/app/build/outputs/apk/debug/app-debug.apk` | APK package identity, SDK targets, launcher & permissions | **PASS**: `name='io.github.mobinis.cairn'`, `versionCode='36'`, `versionName='3.5.0'`, `compileSdkVersion='36'`, `targetSdkVersion:'36'`, `application-label:'Cairn'`, `launchable-activity='com.selfcarehero.nativeapp.MainActivity'`, `13` expected permissions (`0` `INTERNET`, `0` `SYSTEM_ALERT_WINDOW`) | `CONFIRMED` |

**`testDebugUnitTest` Suite Breakdown (`158 / 158` across `30` suites):**
- `AdaptiveReminderAndAlarmMathTest`: `13`
- `AlarmEventAndDiagnosticTest`: `3`
- `AlarmInstanceStateMachineTest`: `5`
- `AlarmPermissionPolicyTest`: `6`
- `AlarmRingingPolicyTest`: `4`
- `AlarmWatchdogPolicyTest`: `3`
- `CalendarGridAndShutdownSyncTest`: `3`
- `Chunk3UiAndWidgetContractTest`: `3`
- `DateTimeAndHorizonTest`: `5`
- `DeviceProtectedAlarmStoreTest`: `3`
- `DirectBootAlarmStoreTest`: `1`
- `EncryptedBackupAndGrowthLabTest`: `5`
- `FeynmanRecallParityTest`: `7`
- `LifeSystemPolicyTest`: `6`
- `LifeSystemsParityTest`: `6`
- `MediaAndSoundPolicyTest`: `4`
- `MindMapParityTest`: `8`
- `NativeIdentityContractTest`: `10`
- `PinSecurityBackupMigrationTest`: `7`
- `RelationshipAndAnalyticsTest`: `3`
- `RoomMigrationContractTest`: `2`
- `ScienceEnginesParityTest`: `9`
- `SelfTestEngineAndReportTest`: `9`
- `SkeletonSanityTest`: `2`
- `TimeBlockLifecycleParityTest`: `5`
- `TimeBlockingEngineTest`: `5`
- `TimeBlockingOverhaulAndCircadianTest`: `5`
- `TodayAndNavigationParityTest`: `5`
- `WholeAppPolishContractTest`: `5`
- `XpStreakAndSm2Test`: `6`

### B. Web Reference, Protected Boundary & Reality Audit Checks

| Command / Check | Scope | Observed Result | Status |
|---|---|---|---|
| `npm run verify:alarm-lock` | 7 protected alarm/bridge/media files (`scripts/verify-alarm-lock.mjs`) | **`7 / 7` OK** (`[ALARM-LOCK OK]`, `exit 0`) | `CONFIRMED` |
| `npm test` | `46` Web test files (`166` TAP subtests) | **`334 / 334` PASS, `0` fail, `0` skipped** (`exit 0`) | `CONFIRMED` |
| `npm run lint` (`npx tsc --noEmit`) & `lint_applet` | Project-wide TypeScript static typecheck | **`0` errors** (`exit 0`) | `CONFIRMED` |
| `npm run build` (`tsc && vite build`) & `compile_applet` | Production Web & Workbox PWA build (`2,374` modules, `vite v6.4.6`, PWA `22` entries `4678.98 KiB`) | **PASS** | `CONFIRMED` |
| `npx --yes tsx --test tests/audit/expensive-device-reality-audit.test.ts` | Device reality static audit (`23` checks, `4` suites) | **`23 / 23` PASS, `0` fail** (`exit 0`) | `CONFIRMED` |
| Pure Kotlin & Protected Boundary Check | `MindMapEngine`, `LifeSystemEngine`, `FeynmanEngine`, `TimeBlockLifecycleEngine`, `TimeBlockingEngine`, `SettingsScreen` anchors, protected `stat` mtimes (`build.gradle.kts`, `AndroidManifest.xml`, `Models.kt`, `PinSecurityAndBackupEngine.kt`, `SettingsScreen.kt`, `SelfTestSection.kt`, `AppDatabase.kt`, `SanctuaryRepository.kt`, `AlarmReceiver.kt`, `BootReceiver.kt`), `.local-signing/` & `native/local.properties` absence | **`0` `android.*`/`androidx.*` imports in pure engines; all `SettingsScreen` anchors & protected `stat` mtimes 100% untouched; `.local-signing/` and `native/local.properties` absent** | `CONFIRMED` |

---

## 3. Blocked Tests & Unverified Claims (`BLOCKED`)

| Category | Exact Suite / Target | Blocker | Status |
|---|---|---|---|
| **Native Release APK Build & Signing** | `./native/gradlew -p native assembleRelease` & release `apksigner verify` | `.local-signing/` (`cairn-release.keystore`) absent in workspace (do NOT regenerate under Rule 5/Rule 9) | **`BLOCKED`** |
| **Room Schema `v1 -> v2` Migration Verification** | `RoomMigrationContractTest` covers `v2 -> v4` (`2/2` PASS); **`schemas/.../1.json` absent** | Missing `1.json` baseline | **`BLOCKED`** (`v1 -> v2` only) |
| **Android Instrumentation (`androidTest`), Process Death, Rotation, Accessibility, Contrast, Offline, Alarm Regression & Emulator/Device QA** | Live Compose UI interaction, configuration change / process-death `rememberSaveable` verification (`MindMapSection`, `LifeSystemsSection`, `FeynmanRecallSection`, `TodayScreen`, `RemindersScreen`, `UrgeSurfingScreen`, `navHistoryRaw`), TalkBack screen reader audit, Ink & Ember Dark/Light runtime contrast audit, `PHONE_TEST_CHECKLIST.md` (`C1–C18`, `GD1–GD20`), `SELFTEST_SPEC`, Direct Boot pre-unlock reboot, Doze, DND, SAF backup round-trip on device, and R8 release runtime execution | `native/app/src/androidTest/` does not exist; `0` ADB devices (`adb devices -l`); `/dev/kvm` absent | **`BLOCKED`** (`needs emulator / phone test`) |
