# AI Current State — Cairn / BloomQuest (v3.5.0)

Last Verified: 2026-12-08 (**STEP 3 COMPLETE — FOUNDATION, CHROME, MODALS, TODAY & TIME BLOCKING OVERHAULED TO INK & EMBER; STEP 4 IN PROGRESS**)

---

## 1. Repository, Git & Provenance State

| Field | Current Fact | Status |
|---|---|---|
| **Workspace Path** | `/app/applet` | `CONFIRMED` |
| **Upstream Repository** | `https://github.com/mobinis/Self-care-and-life-changing-v3.git` | `CONFIRMED` |
| **Local Workspace `.git` & Signing** | **Absent** (`test -d .git` = `NO_GIT`). Zero `native/local.properties` or `.local-signing/` present. | `CONFIRMED` |
| **Web Dev Server (`localhost:3000`)** | Dependencies installed; `vite` running on port `3000` (`HTTP/1.1 200 OK`). | `CONFIRMED` |
| **Container Android Toolchain** | `/opt/android-sdk` and `/usr/lib/jvm` were cleared on container restart and must be reinstalled before running `:app:assembleDebug` / `:app:testDebugUnitTest` / `:app:lintDebug`. | `NEEDS_REINSTALL` |

---

## 2. Application & Build Identity

| Surface | Application ID / Package | Namespace | Version | SDK / Stack |
|---|---|---|---|---|
| **Official Native Android (`native/`)** | `io.github.mobinis.cairn` | `com.selfcarehero.nativeapp` (`PROTECTED`) | `versionCode = 36`, `versionName = "3.5.0"` | `minSdk 26`, `compileSdk 36`, `targetSdk 36`; Kotlin 2.0.21 + Compose BOM `2024.12.01` + Room v4 + `state_vault` `STORAGE_VERSION = 25` + isolated `filesDir/cairn_plugins_v1` |
| **Web PWA & Preview (`src/`)** | `self-care-hero` (`core` preset uses `io.github.mobinis.cairn`) | N/A | `3.5.0` (`STORAGE_VERSION = 25`, isolated `cairn_plugins_v1::`) | React 19, TypeScript 5.7.3, Vite 6, Tailwind CSS v4, `vite-plugin-pwa` |
| **Legacy `app/` / `android/`** | Frozen / disabled | N/A | Frozen | Untouched |

---

## 3. Native UI & Preview Parity Progress (Current Overhaul)

- **User Directive:** Replace the native Android (`Cairn`) UI theme, typography (`Inter` + `JetBrains Mono`), Lucide-style icons, flat Ink & Ember card geometry, navigation chrome, and screen layouts to match the Web **Preview** (`src/` + Chrome Preview screenshots) 1:1 — **without** using a WebView shell. Keep 100% real Jetpack Compose screens wired to `SanctuaryViewModel`, Room v4, and alarm engines. Fix Dark Mode using layered `#0C0C0C` / `#161616` / `#1F1F1F` / `#111111` tokens and accessible `#FF9468` / `#58B87D` / `#E5A93C` / `#E66767` tones. Restyle native-only diagnostics/security views in the same Ink & Ember style, then install JDK 17 + Android SDK and compile/verify the full Debug APK.
- **Completed (`Steps 1–3`):**
  - Bundled static `Inter` (`inter_{regular,medium,semibold,bold}.otf`) and `JetBrains Mono` (`jetbrains_mono_{regular,medium,semibold,bold}.ttf`) in `native/app/src/main/res/font/`.
  - Rebuilt `ui/theme/{Color.kt,Type.kt,ThemePresets.kt,Theme.kt}` & `res/values/{colors.xml,themes.xml}` with full Light & Dark `LocalSanctuaryStyle.current` semantic tokens.
  - Built shared Ink & Ember components in `ui/components/CairnDesignKit.kt` and 36+ Lucide vector icons in `ui/components/CairnIcons.kt`.
  - Overhauled `AppShellChrome.kt`, `GlobalModals.kt`, `PinLockScreen.kt`, `MainActivity.kt`, `TodayScreen.kt`, `TodayModals.kt`, `TimeBlockingScreen.kt`, `TimeBlockingWaveAndDial.kt`, `TimeBlockingReviewAndWeek.kt`, and `TimeBlockingModals.kt`.
- **Remaining (`Steps 4–6`):**
  - **Step 4 (`IN_PROGRESS`):** Align `InsightsScreen.kt`, `LifeSystemsSection.kt`, `GrowthScreen.kt`, `FeynmanRecallSection.kt`, `GrowthHubBodyAndMindMap.kt`, `MindMapSection.kt`, and `PluginsScreens.kt`.
  - **Step 5 (`PENDING`):** Align `ReflectScreen.kt`, `UrgeSurfingScreen.kt`, `RemindersScreen.kt`, `SettingsScreen.kt`, `SelfTestSection.kt`, `AlarmHealthCheckSection.kt`, and `OemBatteryGuideDialog.kt`.
  - **Step 6 (`PENDING`):** Reinstall OpenJDK 17 + Android SDK (`android-36`, `build-tools;36.0.0`, `platform-tools`), run `:app:testDebugUnitTest`, `:app:lintDebug`, `:app:assembleDebug`, verify `app-debug.apk` with `apksigner`, run `npm run verify:alarm-lock`, and remove `native/local.properties` if created.

---

## 4. Protected Boundaries & Contract Invariants

- **Never Modify:** `native/.../alarms/*`, `DirectBootAlarmCodec.kt`, `native/.../data/*`, `native/app/schemas/*`, `AndroidManifest.xml`, `native/app/build.gradle.kts`, `.local-signing/`, `src/types/index.ts`, or the 7 Web alarm-locked files.
- **UI Contract Rules:** Zero `Color.White`, `Color.Black`, `Color(0x`, or `FontWeight.Black` outside `ui/theme/`. Preserve all token assertions enforced by `WholeAppPolishContractTest.kt` and `NativeIdentityContractTest.kt`.
- **Always Run Gradle From `/app/applet/native`:** `ANDROID_HOME=/opt/android-sdk JAVA_HOME=/usr/lib/jvm/java-17-openjdk-amd64 /app/applet/native/gradlew -p /app/applet/native <tasks> --no-daemon --console=plain`.
