# Current Architecture — BloomQuest / Cairn (v3.5.0)

Status: **Canonical Current Source of Truth** (`CONFIRMED` against repository source as of 2026-12-05)  
Scope: Documents what is **actually implemented** in `/src/` (Web PWA) and `/native/` (Android Kotlin/Compose). Declarative offline `.bloomplugin` runtime (`plugin-contract-v1.json`) and Visual Drag-and-Drop Builder are implemented on Web (`COMPLETE`) and native Kotlin on disk (`PARTIAL`; native compilation/APK/device QA **`BLOCKED`** here), while isolated `cairn_plugins_v1` boundaries replace unrestricted code execution (`BLOOMPLUGIN_MASTER_SPEC_V3` executable features remain `PROHIBITED`/`BLOCKED`).

---

## 1. Dual-App Overview

| Surface | Root Path | Stack | Package / App ID | Status |
|---|---|---|---|---|
| **Web Preview & Offline PWA** | `/` (`src/`, `index.html`, `vite.config.ts`, `server.js`) | React 19.0.0, TypeScript 5.7.3, Vite 6.0, Tailwind CSS v4, `vite-plugin-pwa` 2.0.0 | `self-care-hero` (`3.5.0`); default variant `core` uses `io.github.mobinis.cairn` (`src/config.ts:21`) | `CONFIRMED` |
| **Official Native Android App** | `native/` | Kotlin 2.0.21, Jetpack Compose BOM `2024.12.01`, Material 3 `1.3.1`, Room `2.6.1` (KSP), DataStore `1.1.1`, WorkManager `2.10.0`, Biometric `1.1.0` | `applicationId = "io.github.mobinis.cairn"`, `namespace = "com.selfcarehero.nativeapp"`, `versionCode = 36`, `versionName = "3.5.0"` | `CONFIRMED` (code on disk; build/APK **`BLOCKED`** here) |
| **Legacy Android WebView Host** | `app/` | Older Kotlin/Compose `WebViewAssetLoader` host (`com.aistudio.selfcarehero.kzpvqw`, `versionCode = 25`) | Frozen skeleton (`OPEN-002` purged stale ZIP bloat from `assets/web/`; `app/` retained for now, read by `tests/audit/expensive-device-reality-audit.test.ts`) | `CONFIRMED` |
| **Legacy Capacitor Wrapper** | `android/` | Capacitor 8.6 Java shell (`com.bloomquest.app`, `versionCode = 26`, `versionName = "3.4.0"`) | Disabled in `.github/workflows/build-apk.yml` (`NEEDS DECISION`) | `CONFIRMED` / `NEEDS DECISION` |

---

## 2. Web Architecture (`src/`)

- **Root State Ownership (`AppContext.tsx`, `src/types/index.ts`):**
  - Single root React context (`src/context/AppContext.tsx`) manages `AppState` (`STORAGE_VERSION = 25` after `DEC-020` Past-Time Logging; `OPEN-008` `v25 -> v26` remains `DEFERRED`).
  - Dual-tier client persistence (`src/services/storagePersistence.ts`, `PROTECTED`): Layer 1 IndexedDB (`SelfCareHeroHardwareDB`, store `hardware_persistence`) + Layer 2 Capacitor `Preferences` / `localStorage` mirror (`selfcare_hero_${variantId}_hardware_state`).
  - `src/utils/cloudCryptoBackup.ts` + `src/services/googleDriveService.ts` + `firebase-applet-config.json` provide optional encrypted cloud backup (`firebase` 13.2.0).
- **Navigation & Shell (`src/App.tsx`, `HeaderBar.tsx`, `BottomNav.tsx`, `ActionSheet.tsx`):**
  - React state/tab shell (`Today`, `Growth`, `Reflect`, `Insights`, `Time Blocking`, `Urge Surfing`, `Book/Video Libraries`, `Plugins & Studio`, `Settings`) + center `+` Speed Dial (`ActionSheet`).
  - **Ink & Ember Design System (`docs/DESIGN_TOKENS.md`):** 3 presets (`ink_ember_default`, `editorial_paper`, `compact_grid`) with `data-theme="light"|"dark"`.
- **Static Variants (`src/config.ts`) — Separate from `.bloomplugin`:**
  - `APP_VARIANTS` defines 4 compile-time boolean feature-flag profiles (`core`, `sprint`, `mind`, `growth`) persisted via `localStorage['selfcare_active_variant']`.
- **Declarative Plugin Platform & Visual Builder (`src/plugins/*`, `src/components/plugins/*`):**
  - Offline `.bloomplugin` ZIP/folder importer (`pluginZip.ts`), SHA-256 + path-traversal + bomb + executable validator (`pluginValidator.ts`), deny-by-default capability consent (`pluginSchema.ts`), isolated `cairn_plugins_v1::` storage & `cairn_plugin_data_v1` export/import (`pluginStorage.ts`), bounded declarative interpreter + narrow host bridge (`pluginInterpreter.ts`, `pluginHostBridge.ts`), and Visual Drag-and-Drop + Accessible Outline Builder + 4-preset simulator (`pluginEditorEngine.ts`, `PluginsWorkspaceView.tsx`).
- **Dev & Download Server (`vite.config.ts`, `server.js`):**
  - Dev runs on port `3000` (`vite --host 0.0.0.0 --port 3000`, HMR disabled in AI Studio iframe constraints). `workbox.globPatterns` includes `bloomplugin` assets for offline sample availability.
  - Both `vite.config.ts` and `server.js` expose `/api/apk-status` and `/downloads/*` backed by `public/downloads/`, while forbidding `/app`, `/native`, `/android`, `/src`, `*.keystore`, `.env*`, etc.

---

## 3. Native Android Architecture (`native/`)

- **Entry & Static Compose Navigation (`native/app/src/main/java/com/selfcarehero/nativeapp/MainActivity.kt`):**
  - Single-activity `FragmentActivity` (`MainActivity`) calling `installSplashScreen()` and `enableEdgeToEdge()`, hosting `SanctuaryAppRoot` with `NavHost` (`rememberNavController()`).
  - **Static host routes (`SanctuaryRoute`):** `today`, `timeblocking`, `growth`, `reflect`, `insights`, `urgesurfing`, `reminders`, `settings`, `plugins`, plus `EXTRA_OPEN_ROUTE` / `EXTRA_OPEN_HUB` deep-linking from notifications & `res/xml/shortcuts.xml`.
  - **UI Screens & Components (`ui/screens/` and `ui/components/`):** `TodayScreen`, `TimeBlockingScreen`, `TimeBlockingWaveAndDial`, `TimeBlockingModals`, `TimeBlockingReviewAndWeek`, `GrowthScreen` (`GrowthHubBodyAndMindMap`, `LifeSystemsSection`, `MindMapSection`, `FeynmanRecallSection`), `ReflectScreen`, `InsightsScreen`, `UrgeSurfingScreen`, `RemindersScreen`, `PluginsScreens`, `SettingsScreen`, `AlarmHealthCheckSection`, `SelfTestSection`, `PinLockScreen`, `AppShellChrome`, `GlobalModals`, `CairnMark`, etc.
  - **Pure Native Confirmation (`CONFIRMED`):** Zero `WebView`, zero `INTERNET` permission, zero `SYSTEM_ALERT_WINDOW`, zero bundled `dist/` assets in `native/`.
- **State, Persistence & Security (`SanctuaryViewModel.kt`, `data/`, `domain/`, `plugins/`):**
  - `SanctuaryViewModel` (`AndroidViewModel`) coordinates Room (`AppDatabase` v4, `selfcare_hero_sanctuary.db`), DataStore (`SettingsDataStore`, `selfcare_hero_settings`), `SanctuaryRepository`, `NativeAlarmScheduler`, and `IsolatedPluginStore` (`filesDir/cairn_plugins_v1`).
  - `domain/` contains pure Kotlin engines/models (habits/Lally automaticity, Beck/Burns CBT, Lieberman affect, breathwork, circadian sleep, SM-2, Feynman, mind map, life systems, time-blocking lifecycle/timer/analytics, encrypted `.scb` backup, PIN PBKDF2 security, alarm state machine/math/watchdog/permissions, self-test).
- **Home Widget (`widget/SelfCareHeroWidgetProvider.kt`):**
  - Uses `com.selfcarehero.nativeapp.ACTION_WIDGET_UPDATE` with `PendingIntent.FLAG_IMMUTABLE`.

---

## 4. Plugin Platform Status (`COMPLETE` Web / `PARTIAL` Native on Disk)

- **Shared Declarative Contract (`tests/fixtures/plugin-contract-v1.json`):** Single schema shared between TypeScript (`src/plugins/pluginSchema.ts`) and Kotlin (`native/app/src/main/java/com/selfcarehero/nativeapp/plugins/PluginSchemaAndProfile.kt`), bundled with canonical offline sample `samples/plugins/daily-calm-checkin.bloomplugin` (also in `public/assets/sample_plugins/` and `native/app/src/main/assets/sample_plugins/`).
- **Strict Sandbox & Boundaries (`DEC-005`, `DEC-021`):**
  - Zero executable code (no APK/DEX, Kotlin/Java, JNI, reflection, JS eval, or WebView); zero network or host filesystem access; zero direct writes to Room `v4`, `state_vault` `STORAGE_VERSION = 25`, `SettingsDataStore`, `.scb` backups, `alarms/*`, `AlarmManager`, or Direct Boot prefs.
  - External publisher signing policy (`OPEN-006`) stays `local_unsigned_dev` until an external release key authority is selected.
