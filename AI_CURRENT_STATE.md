# AI Current State — Cairn / BloomQuest (v3.5.0)

Last Verified: 2026-12-08 (**CHECKPOINT SAVED BEFORE JDK/SDK PROVISIONING & AREAS 1–3 REBUILD + PLUGIN TEST FIXES**)

---

## 1. Repository, Git & Toolchain State

| Field | Current Fact | Status |
|---|---|---|
| **Workspace Path** | `/app/applet` | `CONFIRMED` |
| **Upstream Repository** | `https://github.com/mobinis/Self-care-and-life-changing-v3.git` | `CONFIRMED` |
| **Local Workspace `.git` & `local.properties`** | Absent (`NO_GIT`; `test ! -e native/local.properties` = `OK`). | `CONFIRMED` |
| **Container Android Toolchain** | Container reset: JDK 17 & Android SDK (`android-36`, `build-tools;36.0.0`) pending re-provisioning in Step 2. | `PENDING_PROVISION` |
| **Current Native APK Artifacts** | `native/app/build/outputs/apk/debug/app-debug.apk` needs fresh rebuild once Areas 1–3 redo and plugin fixes complete; `public/downloads/Cairn-v3.5.0-debug.apk` reflects earlier build. | `REBUILD_PENDING` |

---

## 2. Application & Build Identity

| Surface | Application ID / Package | Namespace | Version | SDK / Stack |
|---|---|---|---|---|
| **Official Native Android (`native/`)** | `io.github.mobinis.cairn` | `com.selfcarehero.nativeapp` (`PROTECTED`) | `versionCode = 36`, `versionName = "3.5.0"` | `minSdk 26`, `compileSdk 36`, `targetSdk 36`; Kotlin 2.0.21 + Compose BOM `2024.12.01` + Room v4 + `state_vault` `STORAGE_VERSION = 25` + isolated `filesDir/cairn_plugins_v1` |
| **Web PWA & Preview (`src/`)** | `self-care-hero` (`core` preset uses `io.github.mobinis.cairn`) | N/A | `3.5.0` (`STORAGE_VERSION = 25`, isolated `cairn_plugins_v1::`) | React 19, TypeScript 5.7.3, Vite 6, Tailwind CSS v4, `vite-plugin-pwa` |
| **Legacy `app/` / `android/`** | Frozen / disabled | N/A | Frozen | Untouched |

---

## 3. Active Work Checkpoint & Continuation Path (`AI_SESSION_LOGS/2026-12-08_1725_continuity-checkpoint-and-audit.md`)

1. **Step 1 (`COMPLETE`):** Truthful continuity checkpoint and full UI/plugin gap audit saved prior to code changes.
2. **Step 2 (`NEXT`):** Provision OpenJDK 17 (`/usr/lib/jvm/java-17-openjdk-amd64`) + Android SDK (`/opt/android-sdk`: `platforms;android-36`, `build-tools;36.0.0`, `platform-tools`), then diagnose the 18 failures in `PluginPlatformContractTest` (`16`) and `PluginHostRobolectricTest` (`2`).
3. **Step 3 (`PENDING`):** Properly rebuild Area 1 (`TodayScreen.kt`, `AppShellChrome.kt`, `TodayModals.kt`, `GlobalModals.kt`) to 1:1 Web Preview layout & behavior.
4. **Step 4 (`PENDING`):** Properly align Area 2 (`GrowthScreen.kt`, `LifeSystemsSection.kt`, `GrowthHubBodyAndMindMap.kt` interactive Anterior/Posterior SVG/Canvas body map, `TimeBlocking*.kt`, `RemindersScreen.kt`).
5. **Step 5 (`PENDING`):** Properly rebuild Area 3 (`InsightsScreen.kt` radar vertex labels, 28-day matrix layout, full Deep Analytics charts; `SettingsScreen.kt` + `ThemeAndSafeguardsPanels.kt` MVD selectable rows, live `{N} found` placeholder badge, font customization, `UX-01`/`UX-02` About rows, Life Systems Guide; Web `src/utils/analytics.ts` + `src/components/analytics/VisualAnalyticsView.tsx` contradiction fixes), clean overlapping `plugins/*.kt`, and fix all 18 failing plugin tests.
6. **Step 6 (`PENDING`):** Full Gradle `:app:testDebugUnitTest` (100% pass), `:app:lintDebug`, `:app:assembleDebug` (+ `:app:assembleRelease` R8 check), `apksigner verify`, Web checks (`verify:alarm-lock`, `tsc --noEmit`, `npm test`, `compile_applet`, `lint_applet`), headless browser visual audit, and final continuity sync.

---

## 4. Protected Boundaries & Contract Invariants

- **Never Modify:** `native/.../alarms/*`, `DirectBootAlarmCodec.kt`, `native/.../data/*`, `native/app/schemas/*`, `AndroidManifest.xml`, `native/app/build.gradle.kts`, `native/gradle/libs.versions.toml`, `.local-signing/`, `src/types/index.ts`, or the 7 Web alarm-locked files.
- **UI Contract Rules:** Zero `Color.White`, `Color.Black`, `Color(0x`, or `FontWeight.Black` outside `ui/theme/`. All `WholeAppPolishContractTest.kt` and `NativeIdentityContractTest.kt` assertions must pass.
- **Gradle Invocation:** `ANDROID_HOME=/opt/android-sdk JAVA_HOME=/usr/lib/jvm/java-17-openjdk-amd64 /app/applet/native/gradlew -p /app/applet/native <tasks> --no-daemon --console=plain`.

