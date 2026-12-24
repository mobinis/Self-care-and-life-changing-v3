# Cairn Android 12 (API 31) Target Device Handoff

Target physical device verified from attached Software Information screenshot:

- **Device:** Samsung Galaxy M31s (`SM-M315F`, region `KSA/KSA,KSA/KSA`)
- **OS:** Android `12` (API `31`)
- **Skin:** One UI Core `4.1`
- **Build:** `SP1A.210812.016.M315FXXS4CWK5`
- **Security Patch / Play System:** Google Play system update `1 November 2026`, SELinux `Enforcing`
- **Kernel:** `4.14.113-25741823`

## Preserved Build & Security Invariants

- Package ID: `io.github.mobinis.cairn`
- `minSdk = 26`, `compileSdk = 36`, `targetSdk = 36` (Android 12 / API 31 is fully supported natively)
- Room schema version `5` (`native/app/schemas/com.selfcarehero.nativeapp.data.AppDatabase/5.json`) untouched
- Keystore/PBKDF2/backup ciphers, Direct Boot alarm storage, and `AndroidManifest.xml` exported components untouched

## Android 12 (API 31) & One UI Core 4.1 Audit Summary

- **PendingIntent immutability:** Every `PendingIntent.getActivity` / `getBroadcast` call in `native/app/src/main/java` specifies `PendingIntent.FLAG_IMMUTABLE` (required on API 31+).
- **Foreground service start safety:** `AlarmReceiver` wraps `ContextCompat.startForegroundService(...)` in `runCatching` with fallback full-screen notification + `AlarmKlaxonPlayer` if Android 12+ raises `ForegroundServiceStartNotAllowedException`.
- **Notifications on Android 12:** No runtime `POST_NOTIFICATIONS` prompt on API 31 (introduced in API 33); `NativeAlarmScheduler.getPermissionSnapshot()` treats runtime permission as granted and checks OS-level `areNotificationsEnabled()` + channel importance. `AlarmHealthCheckSection` copy now accurately states this for API 31–32.
- **Full-screen intent on Android 12:** `canUseFullScreenIntent()` is guarded by `SDK_INT >= UPSIDE_DOWN_CAKE` (auto-granted on API 31).
- **Vibration on Android 12:** `AlarmKlaxonPlayer` and `DeviceSelfTestRunner` use `VibratorManager` on `SDK_INT >= S` (API 31) with `AudioAttributes.USAGE_ALARM` fallback for API 31–32 (avoiding API 33 `VibrationAttributes`).
- **One UI Core 4.1 battery & alarm setup:** Updated `AlarmPermissionPolicy.kt`, `OemBatteryGuide.kt`, and `AlarmHealthCheckSection.kt` to point Samsung users to:
  1. `App Info -> Battery -> Unrestricted`
  2. `Settings -> Battery and device care -> Battery -> Background usage limits -> Never sleeping apps -> Cairn`
  3. `Settings -> Apps -> Special access -> Alarms & reminders -> Cairn`
  4. Turn OFF `Put unused apps to sleep` / `Remove permissions if app is unused`
- **System custom fonts:** User device uses a wide rounded system display font; Cairn uses explicit Compose typography and 48dp touch targets, and CI variation matrix runs `font_scale=1.6` and `0.85` on API 31.
- **4-tab / 14-route & offline Plugins alignment completed across code and tests:**
  - Production copy aligned (`YouSectionViews.kt` Settings subtitle removes AI; `GrowthScreen.kt` `"Remove Starter Videos"`; `AlarmHealthCheckSection.kt` row 5 clarifies Full-Screen Intent auto-grant on Android 13 and older).
  - Unit tests updated: `SeedDefaultsAndVideoHonestyTest.kt`, `Chunk3UiAndWidgetContractTest.kt`, `Phase2NavigationAndHomeTest.kt`, `TodayAndNavigationParityTest.kt`, `OpenSourceHarnessAndOAuthTest.kt`, `qa/CairnUiNavigationAndA11yQaSuiteTest.kt`, `ComposeNavigationAndDeepLinkRobolectricTest.kt`, and `AccessibilityAndScaleComplianceTest.kt`.
  - Instrumentation tests updated: `CairnEndToEndJourneysInstrumentationTest.kt`, `CairnWholeAppScreensAndSubTabsMatrixInstrumentationTest.kt`, `CairnWholeAppChaosReceiversAndAccessibilityInstrumentationTest.kt`, `CairnAggressiveEmulatorChaosInstrumentationTest.kt`, `CairnShareAndResourceImportInstrumentationTest.kt`, and `CairnStateAwareExplorationAndA11yInstrumentationTest.kt`.
- **CI target updated:** `.github/workflows/cairn-qa-emulator.yml` now defaults to `api-level: 31` (Android 12) for exploration, smoke, and shuffled/font-scale variation lanes (with `34` kept as an optional manual `workflow_dispatch` choice).

## Verification Status

- **Passed locally:** `bash scripts/quality/run-qa.sh` (agent skills, Kotlin syntax across 391 files, static quality policy, test inventory integrity `129` unit / `1260` `@Test`, `15` androidTest / `93` `@Test`, `28` TS / `166` cases, `bash -n`, Web `tsc`, Web unit tests, Web production build), plus `run-android-instrumentation-fast.py --self-test` and `verify_uiautomator_screen.py --self-test`.
- **Not executed / blocked locally (`PARTIALLY VERIFIED`):** JDK 17 Gradle compile, Android JVM unit tests, Android Lint (debug), debug APK build, and API 31 emulator instrumentation — no JDK 17, Gradle, Android SDK, `adb`, or `/dev/kvm` in this environment. Run `.github/workflows/cairn-qa-emulator.yml` (`api-level: 31`) and test on your Galaxy M31s (`SM-M315F`, One UI Core 4.1) to complete runtime verification.
