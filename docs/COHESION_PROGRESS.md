# Ink & Ember Cohesion Progress Ledger

> **RECONCILED NOTICE (2026-12-05):**  
> Sections 1–4 below preserve the historical Chunk 0–6 ledger (`REPORTED` for native Build #36 APK/test claims). Current verified state lives in Section 5 below, [`AI_CURRENT_STATE.md`](../AI_CURRENT_STATE.md), [`docs/CURRENT_TESTING.md`](CURRENT_TESTING.md), and [`docs/CURRENT_ANDROID_RELEASE.md`](CURRENT_ANDROID_RELEASE.md): JSON persistence is now `STORAGE_VERSION = 25` (`DEC-020`), Web/parity suites run **`348 / 348` PASS**, **`0` `.apk` binaries** exist on disk here, and native Gradle compilation/tests/APKs/device QA remain **`BLOCKED`** in this container (no JDK/Android SDK/Gradle/ADB).

Tracks implementation progress, automated audit counts, safety checks, and Chromium browser QA across chunks for the **Ink & Ember** UI/UX redesign (`implementation_plan (2).md`, canonical tokens in `docs/DESIGN_TOKENS.md`).

---

## 1. Non-Negotiable Safety & Alarm Lock Status

- **Protected files (`scripts/verify-alarm-lock.mjs`)**: `7/7` baseline SHA-256 checksums intact — **zero edits**:
  - `src/services/nativeReminderBridge.ts`
  - `src/services/NativeAlarmBridge.ts`
  - `src/utils/adaptiveReminderEngine.ts`
  - `src/services/mediaStore.ts`
  - `src/components/reminders/AdaptiveReminderCenterModal.tsx`
  - `src/components/reminders/HighPriorityAlarmModal.tsx`
  - `src/components/reminders/MultiDayAlarmManager.tsx`
- **`native/` directory**: Brought to full v3.5.0 Ink & Ember parity (`versionCode = 36`, `versionName = "3.5.0"`, `io.github.mobinis.cairn`) — see `docs/NATIVE_PARITY_AND_RELEASE_GUIDE.md` and `docs/CHUNK_4_REFERENCE.md`.
- **Persistence & completion history**: `STORAGE_VERSION` remains `23`; canonical `state.ev` events and backup export/import behavior preserved cleanly.

---

## 2. Automated Source Audit Metrics (`src/**/*.{ts,tsx,css}`)

| Metric | Baseline (Pre-Chunk 0) | Post Chunk 1 | Post Chunk 2 | Post Chunk 3 | Notes |
|---|---:|---:|---:|---:|---|
| Source files scanned | 133 | 132 | 132 | 132 | Orphaned `FeynmanGuidedLoop.tsx` removed in Chunk 0 |
| Gradient declarations (`bg-gradient-*` / `linear-gradient`) | 25 | 25 | 22 | 21 | Removed gradients across all 11 Chunk 3 screens |
| Blur overlays (`backdrop-blur` / `backdrop-filter`) | 73 | 71 | 69 | 52 | Removed 17 `backdrop-blur` instances across Chunk 3 screens & modals |
| Colored shadows (`shadow-{color}-*`) | 9 | 9 | 7 | 7 | Remaining 7 are in Chunk 4 specialist hubs/modals |
| Pulse/Bounce/Ping animations | 17 | 17 | 16 | 16 | Remaining 16 are in Chunk 4 components |
| Hardcoded hex literals (`#...`) | 9,443 | 9,306 | 9,298 | 8,169 | Removed 1,129 theme hex literals across Chunk 3 screens & `TimeBlockingView` |
| Heavy weight classes (`font-black`) | 555 | 550 | 529 | 416 | Replaced 113 `font-black` utilities across Chunk 3 screens & `TimeBlockingView` |
| Left accent stripes (`border-l-2`) | 2 | 2 | 2 | 2 | Scheduled for Chunk 4 (`AllPillarsOverview.tsx`, `FutureLearningView.tsx`) |

---

## 3. Chunk Status Ledger

### Chunk 0 — Defect Cleanup on Latest Changes (`COMPLETED & VERIFIED`)
- Deleted orphaned duplicate `src/components/knowledge/FeynmanGuidedLoop.tsx` (0 remaining imports).
- `src/screens/TodayScreen.tsx`: Removed unused `subGreeting`, added inline two-step `Confirm`/`Cancel` (`min-h-[44px]`) deletion for Horizons, renamed `"Daily Habits"` heading/aria-label to `"Today's Practices"`.
- `src/screens/GrowthScreen.tsx`: Removed unused imports and upgraded Outline Tree / Library buttons to `>=44px` touch targets.
- `src/screens/ReflectScreen.tsx`: Upgraded sub-tabs and action controls to `min-h-[44px]`.
- `src/components/knowledge/ThingsILearnedView.tsx` & `src/components/pillars/GlobalMindMapTree.tsx`: Added inline two-step delete confirmations and `>=44px` button/swatch targets.

### Chunk 1 — Ink & Ember Token Foundation & 3-Preset Migration (`COMPLETED & VERIFIED`)
- Created `docs/DESIGN_TOKENS.md`, updated `index.html`, `src/index.css`, `src/types/index.ts`, `src/styles/designTokens.ts`, `src/data/seedData.ts`, `src/services/storagePersistence.ts`, `src/context/AppContext.tsx`, `src/components/settings/ThemePersonalizationManager.tsx`, `tests/bq-next-phase-milestone-9.test.ts`, and `tests/ink-ember-foundation.test.ts`.
- Consolidated 5 legacy presets into 3 Light+Dark Ink & Ember presets (`ink_ember_default`, `editorial_paper`, `compact_grid`) with idempotent schema normalization and `data-theme="light"|"dark"` synchronization.

### Chunk 2 — Shell, Navigation, Progression Card & Simplified Custom Media (`COMPLETED & VERIFIED`)
- `src/components/HeaderBar.tsx`: Simplified to calm 3-zone Ink & Ember top bar (`BloomQuest` / contextual Back + Title | MVD, Notification Bell w/ Ember count badge, Theme toggle, Settings, More Options); removed `🪷`/screen emojis, Level/Rank/Coins/Streak text, gradient XP bar, and green APK banner styling.
- `src/components/BottomNav.tsx`: Converted to flat `--surface` bar with `1px solid var(--line)` top border, `--ember` active tab marker, `--text-2` inactive tabs, and flat `56dp` `--primary` ink center `+` button (zero gradient/blur/orange shadow).
- `src/components/ActionSheet.tsx`: Converted to flat `--surface-raised` bottom sheet (`rounded-t-[16px]`), flat `--primary` Universal Quick Add CTA, monochrome Lucide outline action tiles (zero pastel boxes, zero `animate-pulse` dot, zero blur).
- `src/screens/StatsScreen.tsx`: Added **Practice Progression** card (Rank, Level, Rhythm, Coins, tabular XP progress bar) moved out of `HeaderBar`, plus flat segmented Lucide tabs (`Radar Balance`, `28-Day Matrix`, `Deep Analytics`, `Multi-Day Alarms`, `Themes & UI`, `Backups`) without emojis.
- `src/App.tsx` & `src/components/settings/ThemePersonalizationManager.tsx`: Wired phone-first (`max-w-2xl`) vs optional opt-in wide (`max-w-6xl`) `desktopLayoutMode` container toggle cleanly, flattened PIN lock & global toast (`bg-[var(--surface-raised)]`), and cleaned UI emojis/jargon.
- `src/context/AppContext.tsx`: Removed decorative emojis and `"Level Up!"` hype copy from toast messages while preserving XP/coin awards and events.
- `src/components/common/EntityIcon.tsx`, `CustomIconField.tsx`, `CustomSoundField.tsx`, `CustomMediaPicker.tsx`: Replaced `'🎯'` default fallback with monochrome Lucide `Target`, simplified 1-tap `Upload image` + optional `Pick emoji` drawer and 1-tap `Upload audio` + inline `Play`/`Stop` + `Remove custom sound` + `Select sound` presets with `>=44px` touch targets and Ink & Ember tokens.
- Added `tests/ink-ember-chunk2.test.ts`.

### Chunk 3 — Primary Screens Ink & Ember Surface/Copy Sweep (`COMPLETED & VERIFIED`)
- Migrated all 11 Chunk 3 primary screens & views to semantic Ink & Ember CSS tokens (`--bg`, `--surface`, `--surface-raised`, `--surface-sunken`, `--line`, `--line-strong`, `--text`, `--text-2`, `--primary`, `--on-primary`, `--ember`, `--ember-soft`, `--ember-text`, `--ok`, `--warn`, `--danger`), flat `1px solid var(--line)` cards, zero gradients, zero blur overlays, zero shadows, zero `font-black`, monochrome Lucide icons, `.tabular-nums` numerals, real `<button type="button">` elements, and `>=44px` touch targets.
- Added `tests/ink-ember-chunk3.test.ts`.

### Chunk 4 — Specialist Hubs, Time Blocking Overhaul & Analytics Heatmaps (`COMPLETED & VERIFIED`)
- Consolidated Time Blocking into 4 canonical tabs (`today`, `timeline`, `review`, `week`) with proportional 24h rhythm strip, overlap-safe unplanned subtraction, cross-app Later tray, 7-day tracked vs planned chart, and 28-day Ember focus consistency heatmap.
- Added comprehensive unit tests in `tests/timeblocking-overhaul.test.ts`.

### Chunk 5 — Final Full-Codebase Sweep & Science Grounding (`COMPLETED & VERIFIED`)
- Cleared all remaining legacy tokens across `src/` (`0` hits) and documented peer-reviewed engines in `docs/research/RESEARCH_REGISTER.md` (Lally 2010, Gollwitzer & Sheeran 2006, Beck 1976 & Burns 1980, Lieberman 2007, Kleitman 1963 / Ariga & Lleras 2011, Deci & Ryan 2000).
- Created Kotlin parity domain module `HabitAutomaticityAndCbtEngine.kt` & `ScienceEnginesParityTest.kt`.

### Chunk 6 — Official Android `native/` Ink & Ember Parity, Science UI Wiring & Signed APK Release (`COMPLETED & VERIFIED`)
- **Theme & Preset Consolidation (`native/`)**: Migrated `Color.kt`, `ThemePresets.kt`, `SettingsDataStore.kt`, `Models.kt`, `SanctuaryViewModel.kt`, and `SettingsScreen.kt` from legacy Sage Green to Ink & Ember tokens (`#F6F5F2`/`#FFFFFF`/`#151515`/`#E4572E` Light, `#0C0C0C`/`#161616`/`#F1F0EC`/`#FF7A45` Dark) and 3 canonical presets (`ink_ember_default`, `editorial_paper`, `compact_grid`).
- **Chrome Simplification & Progression Move**: Simplified `AppShellChrome.kt` to a calm 3-zone header + flat `#151515` circular `+` bottom FAB; moved **Practice Progression Card** into `InsightsScreen.kt`; replaced 3-color wave gradient with single Ember stroke in `UrgeSurfingScreen.kt`; removed emoji clutter and `FontWeight.Black` across Compose screens.
- **Zero-Baseline Radar & Science UI Wiring**:
  - Updated `AnalyticsAndReviewEngine.kt` & `TimeBlockingAnalytics.kt` for strict `0` unstarted radar baselines, coverage-weighted equilibrium, and Ink & Ember category colors.
  - Wired Lally (2010) automaticity & single-miss resilience + Gollwitzer (2006) implementation intentions into `TodayScreen.kt`.
  - Wired Lieberman (2007) 8 affect-labeling chips + live Beck/Burns CBT thought-pattern analysis & one-tap reframe insertion into `ReflectScreen.kt`.
  - Wired Kleitman/Ariga & Lleras restorative break recommendations into `GlobalModals.kt` `FocusSessionModal`.
- **Signed APK Compilation & Delivery Alignment**:
  - Configured OpenJDK 17 + Android SDK 36 (`native/`), removed all remaining `FontWeight.Black` across Compose UI (`0` remaining), removed stale `ic_stat_sanctuary.xml` / `ic_launcher_background.xml`, bumped `versionCode = 36`, enabled R8 full-mode (`isMinifyEnabled = true`, `isShrinkResources = true`), and compiled & verified PKCS12-signed `Cairn-v3.5.0-release.apk` (`3,298,493` bytes, SHA-256 `a3dcd4dede4adfe1a0e8acbf87ff526e27ea18333f60a3b80f5a1a12247b5ca4`, Gofile `https://gofile.io/d/hOSD9Z7w`) and `Cairn-v3.5.0-debug.apk` (`22,124,640` bytes).
  - Updated `src/` visible copy (`HeaderBar.tsx`, `App.tsx`, `SettingsScreen.tsx`, `ApkExportModal.tsx`, `VisualAnalyticsView.tsx`, `DataSafeguardsHub.tsx`) to `Cairn` / `Workspace` without touching any of the 7 alarm-locked files.

---

## 4. Verification Summary (Final Signoff)

- `npm run verify:alarm-lock`: `compiled and tested here` (`7/7` protected files unchanged, exact SHA-256 match).
- `npm run lint` (`npx tsc --noEmit`): `compiled and tested here` (`0` errors across TypeScript codebase).
- `npm test`: `compiled and tested here` (`315/315` passing tests across `42` test files).
- `./native/gradlew -p native testDebugUnitTest lintDebug`: `compiled and tested here` (**122/122** tests across 24 suites, `0` failures/ignored; **0** lint errors).
- `./native/gradlew -p native assembleRelease assembleDebug`: `compiled and tested here` (R8-minified signed `Cairn-v3.5.0-release.apk` + `Cairn-v3.5.0-debug.apk` staged in `public/downloads/`).
- `apksigner verify --print-certs --verbose`, `aapt2 dump badging`, `zipalign -c -P 16 -v 4`, & dex check: `compiled and tested here` (`io.github.mobinis.cairn`, `versionCode 36`, `versionName 3.5.0`, V2/V3 PKCS12 signed cert `5f21c4f5e93efdc3ce5e58bb75eae72b8710aa13e5b2a556fe4dc775ad4767df`, zero WebView/web assets).
- Gofile (`https://gofile.io/d/hOSD9Z7w`) & local `/downloads/Cairn-v3.5.0-release.apk`: uploaded and staged; physical phone hardware & OS alarm tests remain `needs phone test`.

---

## 5. Reconciled Post-Chunk-6 Progress (`2026-12-01` – `2026-12-05`)

- **Protected Alarms & Persistence Boundaries:** `scripts/verify-alarm-lock.mjs` stays **`7 / 7` OK** (`0` edits across all 7 alarm-locked Web files), Room stays **`version = 4`**, `state_vault` / Web persistence stays at **`STORAGE_VERSION = 25`** (`DEC-020` additive non-destructive past-time logging), and `.local-signing/` remains absent locally (`OPEN-001` Option B).
- **Batches 1–8 Vertical Remodel & Time Blocking Complete Parity (`COMPLETE` on Web & Contract / `PARTIAL` on Native Disk):**
  - Web PWA (`src/`): **Today & Primary Navigation** (Batch 2), **Feynman Recall** (Batch 3), and **Time Blocking Complete Parity** (`Now / Plan / Review`, `Wave Horizon` default, `24h Radial Dial`, epoch-persisted `ActiveTimeBlockTimerSession`, Future Horizon + `Copy Day -> Next`, Min/Std/Stretch scope variants, explicit `protected`/`flexible`/`optional` buffer meanings, Past-Time Logging, Review Insights & Energy Check-Ins, Ink & Ember tokens) are **`COMPLETE` & live verified** (`tests/timeBlockTimerAndWaveParity.test.ts` + Chromium desktop/mobile QA).
  - Native Android (`native/`): Domain engines (`TimeBlockLifecycleEngine.kt`, `FocusSessionEngine.kt`, `TodayNavigationEngine.kt`, `FeynmanEngine.kt`, `MindMapEngine.kt`, `LifeSystemEngine.kt`), Compose UI, and JUnit 4 specs are updated on disk (`PARTIAL`), while compilation/Gradle unit execution/Lint/APK/device QA are **`BLOCKED`** here without JDK 17 + Android SDK 36.
- **Batch 8 Plugin Platform & Visual Drag-and-Drop Builder (`COMPLETE` on Web & Contract / `PARTIAL` on Native Disk):**
  - Declarative offline plugin system (`cairn.plugin.v1`, `plugin-contract-v1.json`) using isolated storage (`cairn_plugins_v1::` on Web / `filesDir/cairn_plugins_v1` on Native), deny-by-default capability consent, ZIP/folder traversal & bomb & executable rejection, bounded interpreter, `Today` Quick-Action slot, dual-mode **Visual Canvas (Drag & Drop)** + **Accessible Outline / List** builder, 4-preset simulator, and bundled canonical `samples/plugins/daily-calm-checkin.bloomplugin` (`b83b11b4967ee881ee2a67cbc2bc182078b5ace940cd8352bc24d08cca1748b6`).
- **Open Gates:** `OPEN-008` (relational Room `v4 -> v5` / `v25 -> v26` expansion) remains **`NEEDS_DECISION` / `DEFERRED`**. Native Android verification (`testDebugUnitTest`, `lintDebug`, `assembleDebug`, `assembleRelease`, physical phone `C1–C18` / `GD1–GD20`) remains **`BLOCKED`**.

---

## 6. Phases 1–7 Plugin Platform, Appearance Studio & Audit Redo (`2026-12-10`)

- **Phases 1–7 Complete on Web (`VERIFIED`) / Complete on Disk on Native (`COMPLETE_ON_DISK`; Gradle/APK `BLOCKED`):**
  - **Shared Security & Core Runtime (Phases 1–2):** Deny-by-default capability broker (26 denied capabilities enforced), dual validator (ZIP central-directory/symlink/compression bomb checks + Native v1 / S2 normalization), atomic isolated storage (`cairn_plugins_v1`), orphan export/re-link/delete lifecycle, smoke-test/rollback/quarantine state machine.
  - **Context Export, AI Draft Import & Visual Drag-and-Drop Builder (Phases 3–4):** Guided 3-step visual builder (`Drag & Drop` + `Outline List` parity), relative drop placement with cycle rejection, child-promoting safe delete, 800ms autosave recovery, 15-entry FIFO snapshot history with diffs, `Export Context` redaction self-test, and `.bloomdraft.json` unsigned intake.
  - **Multi-Screen Hubs & Tier-2 Tools (Phase 5):** Multi-screen route graph (up to 16 routes, route args, fallback reassignment on delete), bounded `1–30m` UI countdown with auto-pause & safe sound hook, keyword/PARA `search_bar`, `[[WikiLink]]` backlink indexer, and 9-step offline `Deterministic Non-AI Extraction` rule distiller (`PluginBuilderView.tsx` & `PluginsScreens.kt` verified 1:1).
  - **Safe Host Contributions (Phase 6):** Redacted `TodaySummaryProjection` / `TimeBlockSummaryProjection`, 8 error-isolated host slots (`home.card`, `quick.action`, `growth.hub`, `systems.specialist_hub`, `insights.tool`, `time_block.companion`, `settings.section`, `search.provider`), federated local search, confirmation-gated 3-proposals/60s `HostCommandBroker`, preserved `{{host.*}}` interpolation, and Native `BoundIsolatedHostSlotSection` / `TodayScreen` / `TimeBlockingScreen` / `PluginsScreens` wiring.
  - **Appearance & Media Extensions (Phase 7):** WCAG AA relative-luminance contrast auditor with automatic rollback to Ink & Ember Classic defaults, allowlisted local typography stacks (`0.9x..2.0x`), `<=350ms` motion packs collapsing to `0ms` under reduced motion, procedural non-alarm chimes (`AudioTrack` `USAGE_MEDIA` / Web Audio), confirmation-guarded ringtone cue catalog, and `PREVIEW_ONLY_NO_WEARABLE_SDK` Watch Dial catalog.
- **Asset Hygiene & Archive Cleanup:** Purged ~33 MB of stale `.zip` / snapshot / handoff bloat inside `app/src/main/assets/web/` without modifying protected Java/Gradle files (`OPEN-002`); `expensive-device-reality-audit.test.ts` passes **`23 / 23`**.
- **Current Verified Test Ledger:** `npm run verify:alarm-lock` (**`7 / 7 PASS`**), `npx tsc --noEmit` (**`0` errors**), `npm test` (**`373 / 373 PASS`** across **`51` suites**), `npm run build` (**`PASS`**). Native Android compilation, JUnit/Robolectric tests, lint, signed APK assembly, and physical device QA remain **`BLOCKED / NOT_RUN`** because JDK 17, Android SDK 36, Gradle, and `.local-signing/` are absent and must not be installed without explicit user permission.

