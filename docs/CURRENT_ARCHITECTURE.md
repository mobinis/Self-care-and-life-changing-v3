# Current Architecture — BloomQuest / Cairn (v3.5.0)

Status: **Canonical Current Source of Truth** (`CONFIRMED` against repository source as of 2026-11-29)  
Scope: Documents what is **actually implemented** in `/src/` (Web PWA) and `/native/` (Android Kotlin/Compose). Proposed future plugin architecture (`BLOOMPLUGIN_MASTER_SPEC_V3`) is **NOT** implemented (`PROPOSED` / `BLOCKED`).

---

## 1. Dual-App Overview

| Surface | Root Path | Stack | Package / App ID | Status |
|---|---|---|---|---|
| **Web Preview & Offline PWA** | `/` (`src/`, `index.html`, `vite.config.ts`, `server.js`) | React 19.0.0, TypeScript 5.7.3, Vite 6.0, Tailwind CSS v4, `vite-plugin-pwa` 2.0.0 | `self-care-hero` (`3.5.0`); default variant `core` uses `io.github.mobinis.cairn` (`src/config.ts:21`) | `CONFIRMED` |
| **Official Native Android App** | `native/` | Kotlin 2.0.21, Jetpack Compose BOM `2024.12.01`, Material 3 `1.3.1`, Room `2.6.1` (KSP), DataStore `1.1.1`, WorkManager `2.10.0`, Biometric `1.1.0` | `applicationId = "io.github.mobinis.cairn"`, `namespace = "com.selfcarehero.nativeapp"`, `versionCode = 36`, `versionName = "3.5.0"` | `CONFIRMED` |
| **Legacy Android WebView Host** | `app/` | Older Kotlin/Compose `WebViewAssetLoader` host (`com.aistudio.selfcarehero.kzpvqw`, `versionCode = 25`) | Frozen skeleton (`OPEN-002` purged stale ZIP bloat from `assets/web/`; `app/` retained for now, read by `tests/audit/expensive-device-reality-audit.test.ts`) | `CONFIRMED` |
| **Legacy Capacitor Wrapper** | `android/` | Capacitor 8.6 Java shell (`com.bloomquest.app`, `versionCode = 26`, `versionName = "3.4.0"`) | Disabled in `.github/workflows/build-apk.yml` (`NEEDS DECISION`) | `CONFIRMED` / `NEEDS DECISION` |

---

## 2. Web Architecture (`src/`)

- **Root State Ownership (`AppContext.tsx`, `src/types/index.ts`):**
  - Single root React context (`src/context/AppContext.tsx`, 5,257 lines) manages `AppState` (`STORAGE_VERSION = 23`).
  - Dual-tier client persistence (`src/services/storagePersistence.ts`, `PROTECTED`): Layer 1 IndexedDB (`SelfCareHeroHardwareDB`, store `hardware_persistence`) + Layer 2 Capacitor `Preferences` / `localStorage` mirror (`selfcare_hero_${variantId}_hardware_state`).
  - `src/utils/cloudCryptoBackup.ts` + `src/services/googleDriveService.ts` + `firebase-applet-config.json` provide optional encrypted cloud backup (`firebase` 13.2.0).
- **Navigation & Shell (`src/App.tsx`, `HeaderBar.tsx`, `BottomNav.tsx`, `ActionSheet.tsx`):**
  - Static React state/tab shell (Today, Growth, Reflect, Insights, Time Blocking, Urge Surfing, Book/Video Libraries, Settings) + center `+` Speed Dial (`ActionSheet`).
  - **Ink & Ember Design System (`docs/DESIGN_TOKENS.md`):** 3 presets (`ink_ember_default`, `editorial_paper`, `compact_grid`) with `data-theme="light"|"dark"`.
- **Static Variants (`src/config.ts`) — NOT Plugins:**
  - `APP_VARIANTS` defines 4 compile-time boolean feature-flag profiles (`core`, `sprint`, `mind`, `growth`) persisted via `localStorage['selfcare_active_variant']`.
  - **Clarification (`CONFIRMED`):** These are static feature-flag presets, **not** a runtime plugin loader, `.bloomplugin` parser, sandbox, or graph interpreter.
- **Dev & Download Server (`vite.config.ts`, `server.js`):**
  - Dev runs on port `3000` (`vite --host 0.0.0.0 --port 3000`, HMR disabled in AI Studio iframe constraints).
  - Both `vite.config.ts` and `server.js` expose `/api/apk-status` and `/downloads/*` backed by `public/downloads/`, while forbidding `/app`, `/native`, `/android`, `/src`, `*.keystore`, `.env*`, etc.

---

## 3. Native Android Architecture (`native/`)

- **Entry & Static Compose Navigation (`native/app/src/main/java/com/selfcarehero/nativeapp/MainActivity.kt`):**
  - Single-activity `FragmentActivity` (`MainActivity`) calling `installSplashScreen()` and `enableEdgeToEdge()`, hosting `SanctuaryAppRoot` with `NavHost` (`rememberNavController()`).
  - **Static routes (`SanctuaryRoute`):** `today`, `timeblocking`, `growth`, `reflect`, `insights`, `urgesurfing`, `reminders`, `settings`, plus `EXTRA_OPEN_ROUTE` / `EXTRA_OPEN_HUB` deep-linking from notifications & `res/xml/shortcuts.xml`.
  - **UI Screens & Components (`22` Kotlin files under `ui/screens/` and `ui/components/`):** `TodayScreen`, `TimeBlockingScreen`, `GrowthScreen` (with `GrowthHubBodyAndMindMap`, `LifeSystemsSection`), `ReflectScreen`, `InsightsScreen`, `UrgeSurfingScreen`, `RemindersScreen`, `SettingsScreen`, `AlarmHealthCheckSection`, `SelfTestSection`, `PinLockScreen`, `AppShellChrome`, `GlobalModals`, `CairnMark`, etc.
  - **Pure Native Confirmation (`CONFIRMED`):** Zero `WebView`, zero `INTERNET` permission, zero `SYSTEM_ALERT_WINDOW`, zero bundled `dist/` assets in `native/`.
- **State, Persistence & Security (`SanctuaryViewModel.kt`, `data/`, `domain/`):**
  - `SanctuaryViewModel` (`AndroidViewModel`) coordinates Room (`AppDatabase` v4, `selfcare_hero_sanctuary.db`), DataStore (`SettingsDataStore`, `selfcare_hero_settings`), `SanctuaryRepository`, and `NativeAlarmScheduler`.
  - `domain/` contains 30 pure Kotlin engines/models (habits/Lally automaticity, Beck/Burns CBT, Lieberman affect, breathwork, circadian sleep, SM-2, Feynman, time-blocking analytics, encrypted `.scb` backup, PIN PBKDF2 security, alarm state machine/math/watchdog/permissions, self-test).
- **Home Widget (`widget/SelfCareHeroWidgetProvider.kt`):**
  - Uses `com.selfcarehero.nativeapp.ACTION_WIDGET_UPDATE` with `PendingIntent.FLAG_IMMUTABLE`.

---

## 4. Plugin Platform Status (`CONFIRMED` Absent)

- **Zero plugin runtime exists** in `src/` or `native/`.
- No `.bloomplugin` parser, manifest validator, graph schema, capability broker, plugin storage, or visual node editor is present in the codebase (`PROPOSED` / `BLOCKED` pending clean-baseline signoff and Phase 0 decisions).
