# Cairn Offline BloomPlugin Integration Evidence Report

## Status Summary (Observed After Last Edit)
- **Native Declarative Plugin Platform (`native/`)**: `COMPLETE`
- **Deny-by-Default 4-Capability Allowlist & Single Slot (`approved.plugin.detail`)**: `COMPLETE`
- **Generated Context Pack (`docs/plugin-context/` — 13 files)**: `COMPLETE`
- **Sample Package (`org.cairn.daily-calm-checkin` v1.0.0 `.bloomplugin` + unpacked directory)**: `COMPLETE`
- **Native Unit & Robolectric Tests (`:app:testDebugUnitTest` — 201 total, 30 plugin tests, 0 failures, 0 skipped)**: `COMPLETE`
- **Android Lint (`:app:lintDebug` — 0 errors, BUILD SUCCESSFUL)**: `COMPLETE`
- **Debug APK Assembly & Signature Verification (`app-debug.apk`)**: `COMPLETE`
- **Release APK Assembly (`app-release-unsigned.apk`)**: `PARTIAL` (APK compiled, R8-minified, and packaged at `native/app/build/outputs/apk/release/app-release-unsigned.apk` with identical verified asset SHA-256; release signing is `BLOCKED` because no release keystore exists in container)
- **Physical Device / Emulator UI & Direct Boot Live Test**: `BLOCKED` (no physical Android device or emulator available in container; JVM + Robolectric tests verify persistence, process recreation, quarantine, and boundaries)
- **Legacy Alarm / Native Boundary Integrity (`npm run verify:alarm-lock`)**: `COMPLETE` (7/7 protected files matched baseline SHA-256)

---

## Modified & Generated Files
- `native/app/src/main/java/com/selfcarehero/nativeapp/plugins/PluginSchemaAndProfile.kt`
  - `HostCompatibilityProfile`, versioned package schema (`schemaVersion = 1`, `pluginApiVersion = 1`), explicit graph node registry (`card`, `form`, `record_list`, `state_write`, `delete_record`, `variable_set`, `confirmation`), explicit 4-capability allowlist (`plugin.metadata`, `plugin.storage`, `plugin.themeTokens`, `plugin.localComputation`), explicit deny list (`host.*`, alarms, notifications, background, network, filesystem, Direct Boot, Room, DataStore, security, identity, WebView, reflection), deny-by-default `PluginCapabilityBroker`, ZIP & folder safe readers (`PluginImporter`), strict JSON duplicate-key scanner (`PluginJsonStrictScanner`), ZIP central-directory `S_IFLNK` & duplicate header inspector (`PluginZipCentralDirectoryInspector`), `PluginPackageValidator`, `IsolatedPluginStore`, deterministic `PluginInterpreter`, `PluginVisualEditorEngine`, and `PluginContextPackGenerator`.
- `native/app/src/main/java/com/selfcarehero/nativeapp/ui/screens/PluginsScreens.kt`
  - `PluginsManagerScreen`, `PluginDetailScreen` (`approved.plugin.detail`), `PluginDeclarativeRenderer` (48dp accessible radio buttons for `enum`, live Unicode code-point counter, recent records list, confirmed isolated record delete modal, M3 theme tokens only), and `PluginVisualEditorScreen` (drag-and-drop canvas + accessible outline fallback + deterministic simulator).
- `native/app/src/main/java/com/selfcarehero/nativeapp/ui/SanctuaryViewModel.kt`
  - Enforced single host-owned slot (`approved.plugin.detail`), hardened folder SAF import path/dotfile checks, isolated plugin state execution with confirmed delete and zero host mutations or host navigation.
- `native/app/src/test/java/com/selfcarehero/nativeapp/PluginPlatformContractTest.kt` (28 tests)
- `native/app/src/test/java/com/selfcarehero/nativeapp/PluginHostRobolectricTest.kt` (2 Robolectric tests)
- `native/app/src/main/assets/sample_plugins/daily-calm-checkin.bloomplugin` (`3,130` uncompressed ZIP entry bytes inside APKs; SHA-256 `966b6775013f12280f864657c02c6aa0ee77c2bc586efd4d6ce4cc9b90ef9e27`)
- `docs/plugin-context/` (all 13 authoritative files generated from `PluginContextPackGenerator` + `DAILY_CALM_CHECKIN_PACKAGE/`):
  - `CONTEXT_MANIFEST.json`, `HOST_COMPATIBILITY_PROFILE.json`, `PLUGIN_API_SCHEMA.json`, `GRAPH_NODE_CATALOG.json`, `CAPABILITY_CATALOG.json`, `UI_SLOT_CATALOG.json`, `THEME_TOKEN_CATALOG.json`, `VALIDATION_RULES.md`, `STORAGE_CONTRACT.md`, `PACKAGE_FORMAT.md`, `PROTECTED_BOUNDARIES.md`, `KNOWN_LIMITATIONS.md`, `CHANGELOG.md`

## Protected Subsystems (Verified Untouched)
- `alarms/*`, `DeviceProtectedAlarmStore`, `DirectBootAlarmCodec`, `BootReceiver`, `AlarmReceiver`, `HardAlarmActivity`, `AlarmRingingService`, `AlarmChannelManager`, `AlarmWatchdogWorker`
- `PinSecurity`, `PinAttemptLimiter`, `AndroidKeystoreJournalCipher`
- `AppDatabase` (Room v4, migrations `1->2->3->4`), `StateVault` (`STORAGE_VERSION = 25`), `BackupEngine`, `BackupSafManager`
- `MainActivity.kt`, `TodayScreen.kt`, `ui/theme/*`, `AndroidManifest.xml`, `build.gradle.kts` (`io.github.mobinis.cairn`, `versionCode = 36`, `versionName = "3.5.0"`)
- `app/`, `android/`, `src/`, `native/local.properties` (absent)

---

## Verified Build, Test & Security Artifacts
- `ANDROID_HOME=/opt/android-sdk sh native/gradlew -p native :app:testDebugUnitTest --no-daemon`:
  - `BUILD SUCCESSFUL` — `TOTAL_UNIT_TESTS=201 FAILED=0 ERRORS=0 SKIPPED=0` (`PluginPlatformContractTest`: 28/28 passed; `PluginHostRobolectricTest`: 2/2 passed; `NativeIdentityContractTest`, `WholeAppPolishContractTest`, `RoomMigrationContractTest`, `PinSecurityBackupMigrationTest`, `DirectBootAlarmStoreTest` all passed).
- `ANDROID_HOME=/opt/android-sdk sh native/gradlew -p native :app:lintDebug --no-daemon --max-workers=1`:
  - `BUILD SUCCESSFUL` — `0 errors`, 87 project warnings.
- `ANDROID_HOME=/opt/android-sdk sh native/gradlew -p native :app:assembleDebug --no-daemon --max-workers=1`:
  - `BUILD SUCCESSFUL` — `native/app/build/outputs/apk/debug/app-debug.apk`
  - SHA-256: `bdb7aeab03b1433a189f15880f79379546b2d3671dd321be6a269efb9b3c524a`
  - `aapt2 dump badging`: `package: name='io.github.mobinis.cairn' versionCode='36' versionName='3.5.0'`
  - `apksigner verify`: Verified v2 & v3 with `debugOnly` signing config; zero WebView/HTML/JS assets packaged.
- `native/app/build/outputs/apk/release/app-release-unsigned.apk`:
  - Built from current source after `:app:compileReleaseKotlin` & `:app:minifyReleaseWithR8` (note: combined Gradle stream hit 6m timeout right at final step, output verified present and matching current timestamp and asset SHA-256 `966b6775013f12280f864657c02c6aa0ee77c2bc586efd4d6ce4cc9b90ef9e27`).
  - SHA-256: `81aea76bf6cbf86a089aa2df363c1787b000ba6b34878059d5de083a3a83a584`
  - `aapt2 dump badging`: `package: name='io.github.mobinis.cairn' versionCode='36' versionName='3.5.0'`
- `npm run verify:alarm-lock`:
  - `[ALARM-LOCK OK] All 7 protected alarm/native files match baseline SHA-256 checksums.`
