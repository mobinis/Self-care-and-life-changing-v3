# Whole-App Native Android Diagnosis, Architecture & UX Overhaul Plan

**Date:** 2026-12-13  
**Product:** Cairn / BloomQuest (`v3.5.0`, `versionCode = 36`, `io.github.mobinis.cairn`)  
**Official Codebase:** `native/` (Kotlin + Jetpack Compose)  
**Target Device:** Samsung Galaxy M31s (`360x800 dp`, Android 12 / One UI 4.1)  
**Design Direction:** Local-first, English, monochrome Ink & Ember, `48.dp` touch targets, plain language

---

## 1. Phase 1 Diagnosis — End-to-End Native Journey Matrix

| Journey / Surface | Status | Root Cause & Exact Evidence |
|---|---|---|
| **Offline Copilot -> Action Routing** | `CONFIRMED` Defect | `EncryptedBackupAndCopilotEngine.kt:351-383` emits `suggestedActionType` (`urge_surf`, `log_habit`, `review_sm2`, `create_time_block`), but `MainActivity.kt:631-637` ignores `suggestedActionType` and checks only `contains("MVD")` or `contains("Time")`, misrouting urge, SM-2 recall, and habit actions to `REFLECT`. |
| **Breath Pacer Completion & XP** | `CONFIRMED` Defect | `MainActivity.kt:564-567` shows toast `"Calm restored (+10 XP)"` without adding an `EventRecord` to `AppState.ev`. Meanwhile `TodayScreen.kt:1845` opens a duplicate `TodayModals.BreathPacerDialog` that awards zero XP and ignores `BreathProtocolEngine` cycling. |
| **Review Lock Enforcement (`lockReviews`)** | `CONFIRMED` Defect | `Models.kt:1491` defines `AppState.lockReviews: Boolean? = null` (`SettingsDataStore` defaults `false`), while `ThemeAndSafeguardsPanels.kt:808` initializes the toggle to `appState.lockReviews ?: true` (false ON display). `ReflectScreen.kt:914` enforces `lockReviews`, while `InsightsScreen.kt` renders analytics unlocked even when `pinLockEnabled && lockReviews == true`. |
| **Quick Alert Pause vs Hard Alarm** | `CONFIRMED` Defect | `AlertItem` (`Models.kt:157-174`) already carries `active: Boolean? = true` and `deliveryMode: String?`, yet `RemindersScreen.kt:447-456` renders only a single `"Alarm"` switch toggling `deliveryMode`, giving Quick Alerts no pause/resume toggle on the card. |
| **Split Companion Storage & Reset** | `CONFIRMED` Defect | `SanctuaryViewModel.kt:288-321` stores `journal_hub_json`, `video_progress_json`, and `cloud_ai_hub_json` in `SharedPreferences("cairn_companion_hub_v1")` outside Room `AppState` and `PinSecurityAndBackupEngine`. `performFactoryReset()` (`SanctuaryViewModel.kt:3804-3817`) clears journal & video prefs but leaves `cloud_ai_hub_json` stale and displays outdated `"Reset to clean v25 starter state"`. |
| **Dead Duplicate Declarative Renderer** | `CONFIRMED` Defect | `ui/components/PluginDeclarativeRenderer.kt` (`420` lines) has zero callers; all runtime slots import `ui/screens/PluginDeclarativeRenderer`. |
| **Cloud AI Hub vs `AndroidManifest.xml`** | `DOCUMENTED-CONFLICT` / `BLOCKED` | Protected `AndroidManifest.xml:1-29` declares zero `android.permission.INTERNET`. Any remote HTTPS or local bridge call from `CloudAiHubEngine` will throw `SecurityException` on-device until approved manifest addition is authorized. |
| **Growth Hub Navigation & Copy** | `CONFIRMED` UX Gap | `GrowthScreen.kt:195-270` hides 12 hubs behind `"Specialist Hubs (12)"` or renders an ungrouped 12-tile wall. Academic author citations (`Dunlosky`, `Rohrer & Taylor`, `Schoenfeld 2017`, `Ebbinghaus`, `Bjork`, `Prochaska`, `Deci-Ryan SDT`, `Paivio`, `March`, `Loewenstein`, `Clear`, `Lally`, `Ericsson`) and technical labels (`Comparative Cockpit`, `Synthesis Wizard`, `(Secondary)`) leak into UI chrome. |
| **Small-Screen (`360x800 dp`) Dialogs** | `CONFIRMED` Defect | Multiple dialogs omit `imePadding()` and/or `verticalScroll()` (`GlobalModals.kt:1222`, `TodayModals.kt:533,633`, `TimeBlockingModals.kt:1769`, `LifeSystemsSection.kt:1296,1488`, `MindMapSection.kt:1936`, `PluginsScreens.kt:4293`). |
| **Protected Self-Test & Telemetry Checks** | `BLOCKED` / `NOT RUN` | No JDK, Android SDK, Gradle, or `adb` is present in this workspace (`which java kotlinc gradle adb` empty). Native Kotlin compilation and Galaxy M31s execution remain `BLOCKED`. |
| **Stray Nested Workspace Directory** | `NEEDS DECISION` | `app/applet/` contains `3` stale duplicate files (`AlarmInstanceMapper.kt`, `SECTION_14_CLOUD_AI_HUB_REPORT_2026-12-12.md`, `2026-12-12_cloud-ai-hub-and-universal-platforms.md`). Flagged for explicit cleanup approval. |

---

## 2. Phase 2 Architecture Comparison & Chosen Solutions

### Decision A — Companion State, Backup/Restore, and Factory Reset
- **Option 1 (Full Schema Unification, Approval-Gated):** Bump Room schema + `BackupEngine` format to v5 so `journal_hub_json`, `video_progress_json`, and `cloud_ai_hub_json` serialize into encrypted `.scb` / `.json` exports automatically.
  - *Trade-off:* Touches protected `AppDatabase.kt`, `SanctuaryRepository.kt`, and `PinSecurityAndBackupEngine.kt`.
- **Option 2 (Safe Non-Protected Integrity First + Guarded Bridge):** Immediately clear all three companion keys (`journal_hub_json`, `video_progress_json`, `cloud_ai_hub_json`) inside `SanctuaryViewModel.performFactoryReset()`, standardize reset messaging, and record Option 1 as an approval-gated protected-boundary change.
- **Chosen:** **Option 2 now** (reversible, zero protected-file risk) + flag Option 1 explicitly for user authorization.

### Decision B — Breath Pacer & Copilot Briefing Routing
- **Option 1:** Patch lambdas directly inside `MainActivity.kt` and keep a separate `TodayModals.BreathPacerDialog`.
- **Option 2 (Pure Domain Engine + Single Shared Modal):** Extract pure Kotlin logic into `domain/CopilotRoutingAndBreathEngine.kt` (unit-testable under JVM JUnit without Android runtime) for:
  1. `resolveBriefingAction(rec)` -> maps `suggestedActionType` (`urge_surf` -> open shared Breath Pacer / Urge route; `log_habit` -> `TODAY`; `review_sm2` -> `GROWTH` + `GrowthHub.RECALL`; `create_time_block` -> `TIME_BLOCK`).
  2. `recordCompletedBreathCycle(state, techniqueLabel, nowMs, todayStr)` -> appends real `+10 XP` `EventRecord` (`n = "breath_pacer"`) into `AppState.ev` so Progression & Radar reflect completed breathing.
  3. Unify `TodayScreen.kt` `"Breath Pacer"` tile onto `viewModel.setBreathPacerOpen(true)` so there is one source of truth.
- **Chosen:** **Option 2** — eliminates fake XP toast, fixes all 4 Copilot briefing paths, removes duplicated modal state, and makes routing 100% JUnit-testable.

### Decision C — Dead Renderer Removal & Incremental ViewModel Modularity
- **Option 1:** Immediate large-scale breakup of `6,889`-line `SanctuaryViewModel.kt` across many new files without a Kotlin compiler in this container.
- **Option 2:** Immediately delete the confirmed dead duplicate `ui/components/PluginDeclarativeRenderer.kt` (`0` callers), extract pure helper engines (`domain/CopilotRoutingAndBreathEngine.kt`, `domain/UxPlainLanguageAndReminderHelpers.kt`), and stage future ViewModel delegate splits (`CloudAiDelegate`, `JournalDelegate`) behind compiler verification.
- **Chosen:** **Option 2** — zero risk of unverified signature drift without `kotlinc` while removing dead code and isolating new domain logic cleanly.

### Decision D — Cloud AI Hub Offline Honesty & Protected Manifest Gate
- **Chosen:** Keep `CloudAiHubEngine` and `CloudAiHubDialogContent` honest in UI (`android.permission.INTERNET` is not enabled in the manifest yet, so network requests are blocked at OS level on Android until approved; local offline helper & pre-flight redaction diff preview remain usable).

---

## 3. Phase 3 Plain-Language UX, IA & Galaxy M31s (`360x800 dp`) Plan

1. **Growth Hub Grouped Navigation (`GrowthScreen.kt`):**
   - Replace hidden `"Specialist Hubs (12)"` wall with 4 plain-language groups (`Core Practice`, `Goals & Systems`, `Learning & Memory`, `Body & Character`) visible/expandable cleanly, while keeping existing `TodayNavigationEngine.resolveRouteMeta` hub titles and `Role.Tab` + `48.dp` touch contracts intact.
2. **Academic Citation & Jargon Removal (Zero Test Contract Regression):**
   - Replace citations/jargon in `GrowthScreen.kt`, `FeynmanRecallSection.kt`, `GrowthHubBodyAndMindMap.kt`, `InsightsScreen.kt`, `ReflectScreen.kt`, and `TimeBlockingScreen.kt` with clear everyday descriptions (e.g., `"MEMORY STRENGTH & DUE CARDS"`, `"7-DAY WORKOUT BALANCE"`, `"ACTIVE GOAL TRACKING"`, `"7-DAY VS 30-DAY SUMMARY"`, `"WEEKLY & MONTHLY REVIEW"`, `"FULL-DAY SCHEDULE"`).
   - Preserve every exact contract string required by `WholeAppPolishContractTest.kt` (`FeynmanRecallHubSection(`, `LifeSystemsHubSection(`, `MindMapOrbitalCanvasSection(`, `Unified14WeekHeatmapCard`, `70% benchmark`, `compounding curve`, `No books in your library yet`, etc.).
3. **Reminders Quick Alert Clarity (`RemindersScreen.kt`, `SanctuaryViewModel.kt`):**
   - Add `toggleQuickAlertActive(alertId, enabled)` using `AlertItem.active`, keeping the card's primary switch intuitive (`Active` vs `Hard Alarm` chip/toggle) and clearly labeled in plain English.
4. **Privacy & Small-Screen Polish:**
   - Gate `InsightsScreen.kt` behind `PinLockGateScreen` when `appState.pinLockEnabled && appState.lockReviews == true && !isUnlocked` (and pass `onBack` cleanly from `MainActivity.kt`).
   - Align `ThemeAndSafeguardsPanels.kt:808` default (`appState.lockReviews ?: false`) with `SettingsDataStore`.
   - Sweep remaining modal `Dialog` containers for `.imePadding()` + `.verticalScroll(rememberScrollState())` so soft keyboards and large font scales never clip buttons on `360x800 dp`.
