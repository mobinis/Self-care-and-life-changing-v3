# AI Test Evidence — BloomQuest / Cairn

Verified: 2026-12-03 (**LIVE CONFIRMED** in current container for Time Blocking **Slice 2 — Past-Time Logging (`DEC-020` Option A)**: Native `:app:testDebugUnitTest` **`165/165` PASS** across `30` suites, `:app:lintDebug` **`0` errors / `85` warnings** (`0` issues in Slice 2 files), `:app:assembleDebug` **`app-debug.apk` (`24,820,356` bytes, SHA-256 `47ad128da4f349e78eb9e9f1ad26615f40db6d7914ee4b6aba8e673b3646ddc7`)** verified via `apksigner` & `aapt2`; Web checks `verify:alarm-lock` **`7/7`**, `npm run lint` **`0`** errors, `npm test` **`336/336` PASS** across `46` suites, `npm run build` **PASS** / `22` PWA precache entries, `expensive-device-reality-audit.test.ts` **`23/23` PASS**)

---

## 1. Environment Reality

- **Host OS & Node:** Debian 12 x64, Node, npm (canonical; `/bun.lock` removed), `node_modules/` installed. `.git` is absent inside `/app/applet`.
- **Java / Android SDK (`CONFIRMED` Live Provisioned Without `native/local.properties`):**
  - OpenJDK `17.0.21.1` (`/usr/lib/jvm/java-17-openjdk-amd64`), Android SDK (`/opt/android-sdk`: `platforms;android-36`, `build-tools;36.0.0`, `build-tools;34.0.0`, `platform-tools`), and Gradle `8.10.2` configured via env vars (`JAVA_HOME`, `ANDROID_HOME`). `native/local.properties` intentionally remains **absent**.
- **Android Devices / Emulators & Keystore (`BLOCKED`):**
  - `adb devices -l`: **`0` attached devices** (`BLOCKED`).
  - `/dev/kvm`: **absent** (no hardware emulator).
  - `native/app/src/androidTest/`: **absent**.
  - `.local-signing/` and `native/.local-signing/`: **absent** (no permanent release keystore locally).

---

## 2. Executed Commands & Observed Outputs (`CONFIRMED` Live Native, Web & Audit Checks `2026-12-03`)

### A. Native Android (`native/`) Build, Unit Tests, Lint & APK Verification (`CONFIRMED` Live in Current Container `2026-12-03`)

| Command / Check | Scope | Observed Result (`CONFIRMED` Live) | Status |
|---|---|---|---|
| `./native/gradlew -p native testDebugUnitTest --no-daemon` | Full Kotlin debug compilation + all `30` JUnit 4 suites in `native/app/src/test/` | **`165 / 165` PASS, `0` failures, `0` errors, `0` skipped** (`BUILD SUCCESSFUL in 1m 16s`; `:app:compileDebugKotlin` `0` errors, `0` warnings in Slice 2 files, `2` pre-existing `Icons.Filled.DriveFileMove` deprecation warnings in `MindMapSection.kt`) | **`CONFIRMED`** |
| `./native/gradlew -p native lintDebug --no-daemon` | Android Lint across `native/` (`lint-results-debug.xml`) | **PASS — `0` errors, `85` warnings** (`BUILD SUCCESSFUL in 4m 46s`; `0` issues across all 9 Slice 2 Kotlin files) | **`CONFIRMED`** |
| `./native/gradlew -p native assembleDebug --no-daemon` | Native Debug APK assembly | **PASS** (`BUILD SUCCESSFUL in 1m 26s`; `native/app/build/outputs/apk/debug/app-debug.apk`, **`24,820,356` bytes**, SHA-256 **`47ad128da4f349e78eb9e9f1ad26615f40db6d7914ee4b6aba8e673b3646ddc7`**) | **`CONFIRMED`** |
| `apksigner verify --print-certs --verbose` & `aapt2 dump badging` & `zipfile` check | APK signature scheme, package identity & pure-native verification | `Verifies`, `v2=true`, `v3=true`, Signer `CN=SelfCareHero Debug, O=SelfCareHero, C=US`, cert SHA-256 `1d7d2ecb97ab4b799cac1259369c9e98368cb41d273d252423350983bd99fe48`; `io.github.mobinis.cairn`, `versionCode='36'`, `versionName='3.5.0'`, `minSdkVersion:'26'`, `compileSdkVersion='36'`, `targetSdkVersion:'36'`, `application-label:'Cairn'`; **`0` web assets** (`CLEAN_PURE_NATIVE_APK`); `0` `INTERNET`, `0` `SYSTEM_ALERT_WINDOW` | **`CONFIRMED`** |

**`testDebugUnitTest` Suite Breakdown (`CONFIRMED` `165 / 165` across `30` suites):**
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
- `PinSecurityBackupMigrationTest`: `8` (7 existing + `v24->v25` & 1,000-record scale test)
- `RelationshipAndAnalyticsTest`: `3`
- `RoomMigrationContractTest`: `2`
- `ScienceEnginesParityTest`: `9`
- `SelfTestEngineAndReportTest`: `9`
- `SkeletonSanityTest`: `2`
- `TimeBlockLifecycleParityTest`: `11` (10 existing + Slice 2 past-time exact/approximate/linkage/edit-history/orphan/UI wiring test)
- `TimeBlockingEngineTest`: `5`
- `TimeBlockingOverhaulAndCircadianTest`: `5`
- `TodayAndNavigationParityTest`: `5`
- `WholeAppPolishContractTest`: `5`
- `XpStreakAndSm2Test`: `6`

### B. Web Reference, Protected Boundary & Reality Audit Checks (`CONFIRMED` Live in Current Container `2026-12-03`)

| Command / Check | Scope | Observed Result | Status |
|---|---|---|---|
| `npm run verify:alarm-lock` | 7 protected alarm/bridge/media files (`scripts/verify-alarm-lock.mjs`) | **`7 / 7` OK** (`[ALARM-LOCK OK]`, `exit 0`) | `CONFIRMED` |
| `npm run lint` | Project-wide TypeScript static typecheck (`tsc --noEmit`) | **`0` errors** (`exit 0`) | `CONFIRMED` |
| `npm test` | `46` Web test files | **`336 / 336` PASS, `0` fail, `0` skipped** (`exit 0`) | `CONFIRMED` |
| `npm run build` | Production Web & Workbox PWA build (`tsc && vite build`) | **PASS** (`2,381` modules, PWA precache `22` entries, `4714.09 KiB`) | `CONFIRMED` |
| `npx tsx --test tests/audit/expensive-device-reality-audit.test.ts` | Device reality & protected-boundary static audit (`4` suites) | **`23 / 23` PASS** | `CONFIRMED` |
| Protected Boundary & Theme Contract Check | Python + `grep` across `native/app/src` | Room `AppDatabase` version `4` untouched; `.local-signing/` & `native/local.properties` absent; `0` theme violations (`Color.White`/`Color.Black`/`Color(0x...)`/`FontWeight.Black` outside `ui/theme/`); `0` `CairnTimeAlertRed` in `TimeBlockingModals.kt`/analytics (used only for Hard Alarm icons & Now clock line) | `CONFIRMED` |

---

## 3. Blocked Tests & Unverified Claims (`BLOCKED`)

| Category | Exact Suite / Target | Blocker | Status |
|---|---|---|---|
| **Native Release APK Build & Signing** | `./native/gradlew -p native assembleRelease` & release `apksigner verify` | `.local-signing/` (`cairn-release.keystore`) absent in workspace (do NOT regenerate under Rule 5/Rule 9) | **`BLOCKED`** |
| **Room Schema `v1 -> v2` Migration Verification** | `RoomMigrationContractTest` covers `v2 -> v4` (`2/2` PASS); **`schemas/.../1.json` absent** | Missing `1.json` baseline | **`BLOCKED`** (`v1 -> v2` only) |
| **Android Instrumentation (`androidTest`), Process Death, Rotation, Accessibility, Contrast, Offline, Alarm Regression & Emulator/Device QA** | Live Compose UI interaction, configuration change / process-death `rememberSaveable` verification (`MindMapSection`, `LifeSystemsSection`, `FeynmanRecallSection`, `TodayScreen`, `RemindersScreen`, `UrgeSurfingScreen`, `navHistoryRaw`), TalkBack screen reader audit, Ink & Ember Dark/Light runtime contrast audit, `PHONE_TEST_CHECKLIST.md` (`C1–C18`, `GD1–GD20`), `SELFTEST_SPEC`, Direct Boot pre-unlock reboot, Doze, DND, SAF backup round-trip on device, and R8 release runtime execution | `native/app/src/androidTest/` does not exist; `0` ADB devices (`adb devices -l`); `/dev/kvm` absent | **`BLOCKED`** (`needs emulator / phone test`) |
