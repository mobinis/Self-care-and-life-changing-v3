# AI Current State — Cairn / BloomQuest (v3.5.0)

Last Verified: 2026-12-08 (**NATIVE INK & EMBER PREVIEW ALIGNMENT OVERHAUL COMPLETE — DEBUG APK BUILT, SIGNED & VERIFIED; ALL WEB & UI CONTRACT CHECKS PASSING**)

---

## 1. Repository, Git & Toolchain State

| Field | Current Fact | Status |
|---|---|---|
| **Workspace Path** | `/app/applet` | `CONFIRMED` |
| **Upstream Repository** | `https://github.com/mobinis/Self-care-and-life-changing-v3.git` | `CONFIRMED` |
| **Local Workspace `.git` & `local.properties`** | Absent (`NO_GIT`; `test ! -e native/local.properties` = `OK`). | `CONFIRMED` |
| **Web Build & Tests** | `npm run verify:alarm-lock` (`exit 0`), `npx tsc --noEmit` (`exit 0`), `npm test` (`348/348` across `47` suites). | `PASSED` |
| **Container Android Toolchain** | OpenJDK 17 (`/usr/lib/jvm/java-17-openjdk-amd64`) & Android SDK (`/opt/android-sdk`: `android-36`, `build-tools;36.0.0`, `platform-tools`). | `PROVISIONED` |
| **Debug APK Artifact** | `native/app/build/outputs/apk/debug/app-debug.apk` (`24M`), `apksigner verify` v2/v3 verified. | `BUILT & VERIFIED` |

---

## 2. Application & Build Identity

| Surface | Application ID / Package | Namespace | Version | SDK / Stack |
|---|---|---|---|---|
| **Official Native Android (`native/`)** | `io.github.mobinis.cairn` | `com.selfcarehero.nativeapp` (`PROTECTED`) | `versionCode = 36`, `versionName = "3.5.0"` | `minSdk 26`, `compileSdk 36`, `targetSdk 36`; Kotlin 2.0.21 + Compose BOM `2024.12.01` + Room v4 + `state_vault` `STORAGE_VERSION = 25` + isolated `filesDir/cairn_plugins_v1` |
| **Web PWA & Preview (`src/`)** | `self-care-hero` (`core` preset uses `io.github.mobinis.cairn`) | N/A | `3.5.0` (`STORAGE_VERSION = 25`, isolated `cairn_plugins_v1::`) | React 19, TypeScript 5.7.3, Vite 6, Tailwind CSS v4, `vite-plugin-pwa` |
| **Legacy `app/` / `android/`** | Frozen / disabled | N/A | Frozen | Untouched |

---

## 3. Native UI & Preview Parity Summary (`Steps 1–7 DONE`)

- **Steps 1–3 (`DONE`):** Static `Inter` & `JetBrains Mono` bundled fonts, Ink & Ember light/dark semantic tokens (`LocalSanctuaryStyle`), `CairnDesignKit.kt`, `CairnIcons.kt`, `AppShellChrome.kt`, `GlobalModals.kt`, `PinLockScreen.kt`, and `MainActivity.kt`.
- **Step 4 (`DONE`):** Rebuilt `TodayScreen.kt` (matching `MainActivity` + `TodayNavigationEngine` + `XpAndStreakEngine` + `TimeBlockTimerEngine` + single plugin-detail slot policy) & `TodayModals.kt` (`RoutineFlow`), plus `TimeBlockingScreen.kt`, `TimeBlockingWaveAndDial.kt`, `TimeBlockingReviewAndWeek.kt`, and `TimeBlockingModals.kt`.
- **Step 5 (`DONE`):** Aligned `InsightsScreen.kt` (`Role.Tab` + `48.dp`), `LifeSystemsSection.kt`, `GrowthScreen.kt` (`Role.Tab` + `48.dp`), `FeynmanRecallSection.kt`, `GrowthHubBodyAndMindMap.kt` (`Role.Tab` + `48.dp`), `MindMapSection.kt`, and `PluginsScreens.kt`.
- **Step 6 (`DONE`):** Aligned `ReflectScreen.kt`, `UrgeSurfingScreen.kt`, `RemindersScreen.kt`, `SettingsScreen.kt`, `SelfTestSection.kt`, `AlarmHealthCheckSection.kt`, and `OemBatteryGuideDialog.kt`.
- **Step 7 (`DONE`):** `:app:compileDebugKotlin`, `:app:lintDebug`, and `:app:assembleDebug` succeeded cleanly; `WholeAppPolishContractTest` (`5/5`) and `NativeIdentityContractTest` (`10/10`) passed; `30/32` native unit test suites passed (`230/248` tests, with `18` pre-existing Phase-4 plugin-platform drift failures isolated in `PluginPlatformContractTest` and `PluginHostRobolectricTest`).

---

## 4. Protected Boundaries & Contract Invariants

- **Never Modify:** `native/.../alarms/*`, `DirectBootAlarmCodec.kt`, `native/.../data/*`, `native/app/schemas/*`, `AndroidManifest.xml`, `native/app/build.gradle.kts`, `.local-signing/`, `src/types/index.ts`, or the 7 Web alarm-locked files.
- **UI Contract Rules:** Zero `Color.White`, `Color.Black`, `Color(0x`, or `FontWeight.Black` outside `ui/theme/`. All `WholeAppPolishContractTest.kt` and `NativeIdentityContractTest.kt` assertions pass.
- **Gradle Invocation:** `ANDROID_HOME=/opt/android-sdk JAVA_HOME=/usr/lib/jvm/java-17-openjdk-amd64 /app/applet/native/gradlew -p /app/applet/native <tasks> --no-daemon --console=plain`.
