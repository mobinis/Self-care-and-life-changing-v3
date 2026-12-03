# AI Test Evidence — BloomQuest / Cairn

Verified: 2026-12-03 (Time Blocking Redesign **Slice 1** Hybrid Visual Direction Verified Live: `:app:compileDebugKotlin` `0` errors, `:app:testDebugUnitTest` **`163/163` PASS** across `30` suites, `:app:lintDebug` **`0` errors / `85` warnings**, Debug APK `2ef632fb8017126d3804f6a931d27185ea69d17c8fdce8e4323679c7ee8ba300` `apksigner`+`aapt2` verified, `verify:alarm-lock` **`7/7`**, `npm test` **`335/335`**, `lint_applet` **`0`** errors, `compile_applet` PASS; `adb` not found / `NO_KVM`, `.local-signing/` absent)

---

## 1. Environment Reality

- **Host OS & Node:** Debian 12 x64, Node, npm (canonical; `/bun.lock` removed), Python `3`, `node_modules/` installed. `.git` is absent inside `/app/applet`.
- **Java / Android SDK (`CONFIRMED` Provisioned in Container):**
  - OpenJDK `17.0.21.1` (`/usr/lib/jvm/java-17-openjdk-amd64`)
  - Android SDK (`/opt/android-sdk`: `platforms;android-36`, `build-tools;36.0.0`, `build-tools;35.0.0`, `build-tools;34.0.0`, `platform-tools`)
  - Gradle `8.10.2` wrapper cached in `/root/.gradle` (env-passed; `native/local.properties` intentionally NOT created).
- **Android Devices / Emulators & Keystore (`BLOCKED`):**
  - `adb devices -l`: **`0` attached devices** (`List of devices attached` empty).
  - `/dev/kvm`: **absent** (no hardware emulator).
  - `native/app/src/androidTest/`: **absent**.
  - `.local-signing/` and `native/.local-signing/`: **absent** (no permanent release keystore locally).

---

## 2. Executed Commands & Observed Outputs (`CONFIRMED`, Time Blocking Slice 1 Live Verification)

### A. Native Android (`native/`) Build, Unit Tests, Lint & APK Verification

| Command / Check | Scope | Observed Result | Status |
|---|---|---|---|
| `./native/gradlew -p native testDebugUnitTest --no-daemon --max-workers=2 --console=plain` | Full Kotlin debug compilation + all `30` JUnit 4 suites in `native/app/src/test/` (preceded by focused `TimeBlockLifecycleParityTest` run) | **`163 / 163` PASS, `0` failures, `0` errors, `0` skipped** (`BUILD SUCCESSFUL in 1m 12s`; `:app:compileDebugKotlin` `0` errors/warnings) | `CONFIRMED` |
| `./native/gradlew -p native lintDebug --no-daemon --max-workers=1 --console=plain` | Android Lint across `native/` (`native/app/build/reports/lint-results-debug.{html,xml}`) | **PASS — `0` errors, `85` warnings** (`BUILD SUCCESSFUL in 4m 44s`) | `CONFIRMED` |
| `./native/gradlew -p native assembleDebug --no-daemon --max-workers=2 --console=plain` | Native Debug APK assembly (`native/app/build/outputs/apk/debug/app-debug.apk`, `24,767,847` bytes) | **PASS** (`BUILD SUCCESSFUL in 1m 18s`; SHA-256: `2ef632fb8017126d3804f6a931d27185ea69d17c8fdce8e4323679c7ee8ba300`) | `CONFIRMED` |
| `apksigner verify --print-certs --verbose native/app/build/outputs/apk/debug/app-debug.apk` | APK signature scheme & debug cert verification | **Verifies** (`v2=true`, `v3=true`; Signer #1 `CN=SelfCareHero Debug, O=SelfCareHero, C=US`; cert SHA-256 `1d7d2ecb97ab4b799cac1259369c9e98368cb41d273d252423350983bd99fe48`) | `CONFIRMED` |
| `aapt2 dump badging native/app/build/outputs/apk/debug/app-debug.apk` | APK package identity, SDK targets & permissions | **PASS**: `name='io.github.mobinis.cairn'`, `versionCode='36'`, `versionName='3.5.0'`, `compileSdkVersion='36'`, `minSdkVersion:'26'`, `targetSdkVersion:'36'` | `CONFIRMED` |

**`testDebugUnitTest` Suite Breakdown (`163 / 163` across `30` suites):**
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
- `TimeBlockLifecycleParityTest`: `10` (5 existing + 5 Slice 1 & hybrid direction tests)
- `TimeBlockingEngineTest`: `5`
- `TimeBlockingOverhaulAndCircadianTest`: `5`
- `TodayAndNavigationParityTest`: `5`
- `WholeAppPolishContractTest`: `5`
- `XpStreakAndSm2Test`: `6`

### B. Web Reference, Protected Boundary & Reality Audit Checks

| Command / Check | Scope | Observed Result | Status |
|---|---|---|---|
| `npm run verify:alarm-lock` | 7 protected alarm/bridge/media files (`scripts/verify-alarm-lock.mjs`) | **`7 / 7` OK** (`[ALARM-LOCK OK]`, `exit 0`) | `CONFIRMED` |
| `npm test` | `46` Web test files (`167` TAP subtests) | **`335 / 335` PASS, `0` fail, `0` skipped** (`exit 0`, `14105.5ms`) | `CONFIRMED` |
| `lint_applet` (`bun x tsc --noEmit`) | Project-wide TypeScript static typecheck | **`0` errors** (`exit 0`) | `CONFIRMED` |
| `compile_applet` | Production Web & Workbox PWA build | **PASS** | `CONFIRMED` |
| Pure Kotlin & Protected Boundary Check | `TimeBlockLifecycleEngine.kt` (`0` `android.*`/`androidx.*` imports), `domain/` (`1` pre-existing `android.content.Context` in `LocalCrashReporter.kt` only), `.local-signing/` & `native/local.properties` absent, protected alarm/manifest/Room/Models/SettingsDataStore files untouched | **Verified (`0` violations)** | `CONFIRMED` |

---

## 3. Blocked Tests & Unverified Claims (`BLOCKED`)

| Category | Exact Suite / Target | Blocker | Status |
|---|---|---|---|
| **Native Release APK Build & Signing** | `./native/gradlew -p native assembleRelease` & release `apksigner verify` | `.local-signing/` (`cairn-release.keystore`) absent in workspace (do NOT regenerate under Rule 5/Rule 9) | **`BLOCKED`** |
| **Room Schema `v1 -> v2` Migration Verification** | `RoomMigrationContractTest` covers `v2 -> v4` (`2/2` PASS); **`schemas/.../1.json` absent** | Missing `1.json` baseline | **`BLOCKED`** (`v1 -> v2` only) |
| **Android Instrumentation (`androidTest`), Process Death, Rotation, Accessibility, Contrast, Offline, Alarm Regression & Emulator/Device QA** | Live Compose UI interaction, configuration change / process-death `rememberSaveable` verification (`MindMapSection`, `LifeSystemsSection`, `FeynmanRecallSection`, `TodayScreen`, `RemindersScreen`, `UrgeSurfingScreen`, `navHistoryRaw`), TalkBack screen reader audit, Ink & Ember Dark/Light runtime contrast audit, `PHONE_TEST_CHECKLIST.md` (`C1–C18`, `GD1–GD20`), `SELFTEST_SPEC`, Direct Boot pre-unlock reboot, Doze, DND, SAF backup round-trip on device, and R8 release runtime execution | `native/app/src/androidTest/` does not exist; `0` ADB devices (`adb devices -l`); `/dev/kvm` absent | **`BLOCKED`** (`needs emulator / phone test`) |
