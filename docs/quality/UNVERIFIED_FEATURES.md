# Cairn — Phase 0 Unverified Features Matrix

**Audit Date:** 2026-12-20 (container clock)  
**Purpose:** Honestly separate what **is** verified (typically pure Kotlin/TS engine logic or static checks) from what **is NOT verified** (real Compose UI interactions, Room/Keystore runtime, OS integrations, process death, emulator rendering, Web browser E2E).

Status Definitions:
- **`ENGINE-ONLY`:** Pure TypeScript tests pass (`npm test`) and/or pure Kotlin JVM tests exist (unexecuted locally); real UI/runtime behavior is unverified.
- **`UNVERIFIED`:** No trustworthy end-to-end UI, persistence, or OS-boundary test has executed on real Android/browser runtime.
- **`BLOCKED`:** Execution blocked locally by missing JDK 17 / Android SDK / `adb` / `/dev/kvm`.
- **`BROKEN (CONFIRMED)`:** Defect confirmed directly in source code.

---

## 1. Core Feature Verification Matrix (`FEAT-01`–`FEAT-28`)

| ID | Feature Area | Verified Today | Unverified / Missing Coverage | Severity if Broken | Status |
|---|---|---|---|---|---|
| `FEAT-01` | **Today Dashboard & Check-Ins** | Web TS engine logic (`npm test`); JVM tests exist (unrun) | Real Compose check-in CRUD, streak updates visible in UI, `am kill` survival, Web browser E2E | `CRITICAL` | `UNVERIFIED` / `BLOCKED` |
| `FEAT-02` | **Primary Navigation Shell** | Source inspected | Bottom tab `"Reflect"` routes to `INSIGHTS` (`AppShellChrome.kt:931-938`, **`P-02`**); Web mobile bottom bar omits Reflect (`src/App.tsx:565-572`); route tests only check `hasText("")` | `HIGH` | **`BROKEN (CONFIRMED)`** |
| `FEAT-03` | **Time Blocking & 24h Square Grid** | Engine tests on Web (`npm test`) & JVM (unrun) | `androidTest` silently skips `"24h Blocks"`/`"Next day"`/`"Previous day"` if absent; occupied-hour sheet check uses `*IfPresent`; no CRUD + process-death test | `CRITICAL` | `UNVERIFIED` / `BLOCKED` |
| `FEAT-04` | **Habits, Skills & Goal Tracking** | Engine logic tests | No real UI create → check-in → edit → delete → `am kill` → verify cycle on emulator | `CRITICAL` | `UNVERIFIED` / `BLOCKED` |
| `FEAT-05` | **Reflect / Journal / Fieldbook** | Engine logic tests; Robolectric file covers some form validation (unrun) | Unreachable directly from `"Reflect"` tab due to `P-02`; missing on Web mobile bottom bar; heavy-dataset test never verifies seeded journals render | `HIGH` | `UNVERIFIED` / **`BROKEN (CONFIRMED)`** |
| `FEAT-06` | **Insights & Analytics** | Engine tests (`npm test` passed on Web); JVM tests (unrun) | Real chart rendering, NaN/empty-state UI on Android, heavy dataset rendering accuracy | `MEDIUM` | `ENGINE-ONLY` / `UNVERIFIED` |
| `FEAT-07` | **Growth Hubs (14 Hubs)** | Inventory confirms 14 hubs exist; Robolectric covers subsets (unrun) | `allFourteenGrowthHubsLaunchRenderAndSurviveRecreation` only asserts `hasText("")` — never checks hub title/content or real interactive flows | `HIGH` | `UNVERIFIED` / `BLOCKED` |
| `FEAT-08` | **Skill Lab / Library / Courses** | Static check + seed data inspected | `SeedDataFactory` ships sample `BigBuckBunny.mp4` URLs (`PinSecurityAndBackupEngine.kt:972,976`); real video playback/offline behavior unverified | `HIGH` | `UNVERIFIED` / `BLOCKED` |
| `FEAT-09` | **Becoming Studio** | File inspected (`3,413` LOC) | Large monolithic UI; no verified end-to-end UI flow or process-death test | `MEDIUM` | `UNVERIFIED` / `BLOCKED` |
| `FEAT-10` | **Mind Map / Living Life Web** | File inspected (`3,289` LOC) | Touch pan/zoom, node creation/deletion, and rendering performance unverified on real emulator/browser | `MEDIUM` | `UNVERIFIED` / `BLOCKED` |
| `FEAT-11` | **Alarms & Klaxon Playback** | Static scan completed | **7 bare empty `catch` blocks** in `AlarmKlaxonPlayer.kt` + 1 in `AlarmRingingService.kt` + 1 bare in `BootReceiver.kt`; real ringing/audio/vibration/dismissal unverified | `CRITICAL` | `UNVERIFIED` / `BLOCKED` |
| `FEAT-12` | **Direct Boot & Reboot Alarm Recovery** | Source scan (`BootReceiver.kt`) | Physical-device reboot `LOCKED_BOOT_COMPLETED` and OEM Doze/battery-killer immunity unverified | `CRITICAL` | `UNVERIFIED` / `BLOCKED` |
| `FEAT-13` | **Reminders & Notifications** | Inventory only | Runtime notification channel creation, permission denial fallback, snooze/dismiss action intents unverified | `HIGH` | `UNVERIFIED` / `BLOCKED` |
| `FEAT-14` | **PIN Lock & App Launch Security** | Domain engine tests exist (unrun); `isDarkMode` checked on recreate | Real `am kill` lock re-enforcement, lockout timing under wall/monotonic clock changes, UI keyboard/accessibility unverified | `CRITICAL` | `UNVERIFIED` / `BLOCKED` |
| `FEAT-15` | **Biometric Authentication** | None on hardware | Hardware `BiometricPrompt` UI, enrolled/unenrolled sensors, cancel/fallback-to-PIN paths unverified | `HIGH` | `UNVERIFIED` |
| `FEAT-16` | **Room Database & Schema v5 Migrations** | Schema files `2..5.json` present; `0` destructive migrations | Real Room migration execution on Android API 26/34/35 and real UI-driven persistence across `am kill` unverified (Run `#13` failed to compile migration test) | `CRITICAL` | `BLOCKED` / `UNVERIFIED` |
| `FEAT-17` | **Android Keystore Vault & Encryption** | Unit/instrumentation files exist (unrun) | Hardware-backed Keystore, corruption recovery, and keystore invalidation on emulator/device unverified | `CRITICAL` | `BLOCKED` / `UNVERIFIED` |
| `FEAT-18` | **Backup Export / Import & Codec** | Engine tests exist (Web passed; JVM unrun) | Real `DocumentsUI` SAF picker round-trip, corrupt ZIP UI error messaging, restore-over-existing-data UI flow unverified | `HIGH` | `UNVERIFIED` / `BLOCKED` |
| `FEAT-19` | **AI Hub & Agent Harness** | Engine tests on Web (`npm test`) | Live Gemini/OpenRouter/Groq/Anthropic/Ollama HTTP endpoints intentionally excluded (loopback only); real Android UI chat/tool execution unverified | `HIGH` | `ENGINE-ONLY` / `UNVERIFIED` |
| `FEAT-20` | **Plugin Platform v2 & Visual Editor** | Engine/contract tests exist (unrun); `plugins/` = `17,260` LOC | **`N-BUG-22`:** `plugin://` unreachable via `EXTRA_OPEN_ROUTE` (`MainActivity.kt:171,175,400`); visual editor CRUD & sandbox runtime unverified | `HIGH` | **`BROKEN (CONFIRMED)`** |
| `FEAT-21` | **Low-Energy / MVD Mode** | Static presence confirmed | End-to-end UI reduction behavior, toggle persistence across `am kill`, and alarm interaction while MVD active unverified | `MEDIUM` | `UNVERIFIED` / `BLOCKED` |
| `FEAT-22` | **Breath Pacer & Pocket Wins / Thought Reframe** | More-sheet tiles exist | `moreOptionsEverySingleQuickTileAndRowOpensAndReturnsSafely` dismisses without verifying target screen opened | `LOW` | `UNVERIFIED` / `BLOCKED` |
| `FEAT-23` | **Quick Actions Speed Dial (`+`)** | Button exists on Android & Web | `quickActionsSpeedDialEveryTileRoutesWithoutCrash` dismisses without verifying target route opened | `MEDIUM` | `UNVERIFIED` / `BLOCKED` |
| `FEAT-24` | **Settings, Theme & Icon Picker** | `isDarkMode` checked on `scenario.recreate()` (unrun) | `settingsIconPickerClickDoesNotCrashWithoutGalleryOrPicker` never asserts fallback toast/error; real Gallery/Files SAF return intent unverified | `MEDIUM` | `UNVERIFIED` / `BLOCKED` |
| `FEAT-25` | **Home Screen Widget (`SelfCareHeroWidgetProvider`)** | Source inspected (`101` LOC; commented empty catch `L82`) | Real launcher pinning, widget update broadcasts, and tap-through intents unverified on emulator | `LOW` | `UNVERIFIED` / `BLOCKED` |
| `FEAT-26` | **Accessibility (TalkBack / ATF / Font Scale / Focus)** | Static contract checks only | Real Compose Accessibility Test Framework requires API 34+ emulator/device (Robolectric ATF is inconclusive); font scale/TalkBack focus traversal unverified | `HIGH` | `BLOCKED` / `UNVERIFIED` |
| `FEAT-27` | **Web Companion UI & Mobile Layout** | Pure TS `npm test` **64/64 PASS**; `tsc` **PASS** | **Zero** Playwright E2E browser tests in CI; mobile nav omits Reflect; visual palette diverges from Native (`Ink & Ember` vs `Warm Organic Editorial`) | `MEDIUM` | `UNVERIFIED` |
| `FEAT-28` | **Deep Links & Malformed Intent Fuzzing** | Fuzz test file exists (unrun) | Fuzz tests assert only `hasText("", substring = true)`; never verify safe fallback to `Today` or catch `N-BUG-22` | `HIGH` | `UNVERIFIED` / `BLOCKED` |

---

## 2. Features with NO Meaningful UI / Behavioral Test Coverage (Q13)

Highest-risk completely uncovered real-user paths:

1. **Full Daily Loop + Process Death:** Create habit → check in → create time block → write journal → `am kill` → cold relaunch → verify exact data intact.
2. **Real Alarm Lifecycle:** Schedule hard/normal alarm → background/lock screen → alarm fires → audio plays (with empty-catch risk!) → snooze/dismiss → reboot recovery.
3. **Real SAF Backup Export & Restore:** Export encrypted backup via Android picker → clear/modify data → import backup via picker → verify exact state restored (and corrupt file cleanly rejected with user-visible error).
4. **Hardware `BiometricPrompt` & PIN Lockout:** Cold launch lock enforcement, failed attempts, cooldown across process kill, biometric fallback.
5. **Plugin v2 Deep Links & Runtime:** External `plugin://` intent launch (`N-BUG-22` currently breaks it!) and visual editor save/reload/delete.
6. **Real Video / Media Playback in Skill Lab:** Seeded `BigBuckBunny.mp4` dependency, offline/error fallback state, progress persistence.
7. **Live Multi-Provider LLM Requests:** All automated tests use loopback mocks; real network TLS/401/429/streaming/cancellation behavior is opt-in manual only.
8. **Web Browser E2E Flows:** Zero automated browser click-throughs for desktop or mobile (`< 768px`) layouts in CI.
9. **Compose Accessibility Test Framework (API 34+):** Touch targets, contrast, content descriptions, and merged semantics on real Android rendering.
10. **True `uiautomator dump` Destination Detection:** Script verified only on synthetic XML fixtures.

---

## 3. Summary Table

| Status | Count (of 28 features) |
|---|---:|
| **`VERIFIED` (end-to-end runtime)** | **0** |
| **`BROKEN (CONFIRMED)`** | **3** (`FEAT-02`, `FEAT-05` nav reachability, `FEAT-20` `plugin://` extra) |
| **`ENGINE-ONLY` / `UNVERIFIED` / `BLOCKED`** | **25** (pure engine tests exist/pass on Web, real UI/OS/process-death behavior unverified or blocked by missing JDK/emulator) |
