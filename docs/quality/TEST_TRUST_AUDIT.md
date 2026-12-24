# Cairn — Phase 0 Test Trust Audit

**Audit Date:** 2026-12-20 (container clock)  
**Purpose:** Measure how much Cairn's existing test suites (`1,034` JVM `@Test`, `84` `androidTest` `@Test`, `64` Web test cases, plus QA scripts) actually verify **real user behavior** versus producing **false passes**, **source-text checks**, **silent skips**, or **duplicate engine coverage**.

---

## 1. Suite-Level Trust Snapshot

| Suite | Inventory Size | Executed in Phase 0? | Trust Classification | Major Defect / Limitation |
|---|---:|---|---|---|
| **Native JVM (`src/test/`)** | `100` files / `1,034 @Test` | **`BLOCKED`** (no JDK 17) | **Mixed** | `86 / 1,034` (`8.3%`) read `.kt`/`AndroidManifest.xml` text directly; only `2` Robolectric files test Hub/Screen Compose interactions (`8 @Test` total) |
| **Native Instrumentation (`src/androidTest/`)** | `13` files / `84 @Test` | **`FAILED` in CI Run `#13` / `BLOCKED` locally** | **Low-to-Medium** | Multiple `hasText("")` assertions, silent `if (...isNotEmpty())` / `*IfPresent` skips, `0` UI-driven process-death survival tests, `123` calls duplicating pure JVM domain engines, `P-02` baked into a passing test |
| **Web Companion (`src/**/*.test.ts`)** | `13` files / `64` cases | **`VERIFIED` (`64/64 PASS`, 2.04s)** | **Medium (Engine only)** | Pure TS logic tests only; **0** Playwright browser E2E tests in CI |
| **UI Hierarchy Script (`verify_uiautomator_screen.py`)** | 1 script (`--self-test`) | **`VERIFIED` (synthetic XML only)** | **Unproven on Android** | Never validated against real Compose `uiautomator dump` output on API 35/34/26 |

**Positive Hygiene Confirmed (do not lose this):**
- **`0`** vacuous `assertTrue(true)` remaining in JVM or `androidTest` files.
- **`0`** `@Ignore` / `@Disabled` annotations hiding broken tests.
- **`0`** empty `catch` blocks inside JVM test files.
- **`0`** exact duplicate `@Test` method names across the 13 `androidTest` files.

---

## 2. JVM Unit Test Audit (`100` files / `1,034 @Test`)

### 2.1 Source-Text / Regex Pseudo-Tests (`86 / 1,034` = `8.3%`)
**Evidence:** **`39 / 100` JVM test files** invoke `.readText()` on `.kt` source files or `AndroidManifest.xml`. These tests do **not** execute app logic; they search raw source text for keywords/patterns.

| File | Source-Read `@Test` Count | Total `@Test` in File | Share |
|---|---:|---:|---:|
| `CairnUiNavigationAndA11yQaSuiteTest.kt` | **13** | 63 | 20.6% |
| `CairnPerformanceReleaseAndCiQaSuiteTest.kt` | **12** | 32 | 37.5% |
| `NativeIdentityContractTest.kt` | **7** | 10 | 70.0% |
| `CairnSecurityPrivacyAndBackupQaSuiteTest.kt` | **7** | 36 | 19.4% |
| `WholeAppPolishContractTest.kt` | **6** | 6 | **100.0%** |
| `VaultImportSafeguardTest.kt` | **5** | 27 | 18.5% |
| `CairnAndroidLifecycleAndAlarmsQaSuiteTest.kt` | **5** | 42 | 11.9% |
| `PluginPlatformContractTest.kt` | **4** | 87 | 4.6% |
| `Phase8IntegrationAndPolishTest.kt` | **3** | 4 | 75.0% |
| Remaining 30 files with `.readText()` | **24** | — | — |
| **Total source-read `@Test` methods** | **`86`** | **`1,034`** | **`8.3%`** |

- **Why this matters:** Source-text assertions create **false confidence** (a keyword appearing in a comment, dead branch, or unreachable `plugin://` handler passes!) and **false fragility** (refactoring valid code breaks tests).
- **Non-source-read JVM tests:** `948 / 1,034` (`91.7%`).
- **Robolectric / Compose coverage:** `13` JVM test files use `RobolectricTestRunner` / `createComposeRule`, of which **only `2`** exercise real Hub/Screen Compose interactions:
  - `ComposeHubsAndFormsRobolectricTest.kt` (`4 @Test`)
  - `ComposeScreensAndAccessibilityRobolectricTest.kt` (`4 @Test`)

---

## 3. Instrumentation Test Audit (`13` files / `84 @Test`) — Specific False-Pass & Weakness Findings

### Finding T-01: Shallow `hasText("", substring = true)` Route & Hub Assertions
- **Evidence:** `CairnWholeAppScreensAndSubTabsMatrixInstrumentationTest.kt`
  - `allTwelveRoutesLaunchAndSurviveRecreationWithoutCrash` (`L46-63`)
  - `allFourteenGrowthHubsLaunchRenderAndSurviveRecreation` (`L65-82`)
- **Observed behaviour:** Asserts only that **any** single text node exists anywhere on screen (`hasText("", substring = true)`).
- **Expected behaviour:** Asserts the **specific** expected destination header, hub title, or unique testTag/contentDesc rendered.
- **Severity:** `HIGH`.
- **Verification status:** **`VERIFIED` by source audit**.
- **Consequences for users:** A route redirecting to the wrong screen (or an empty error screen with a single word) passes 100%.
- **Recommended next action:** Replace generic `hasText("")` with per-route and per-hub expected-content assertions in Phase 1.

### Finding T-02: Quick-Tile & Speed-Dial Tests Never Verify Destination
- **Evidence:** `CairnWholeAppScreensAndSubTabsMatrixInstrumentationTest.kt`
  - `moreOptionsEverySingleQuickTileAndRowOpensAndReturnsSafely` (`L312-347`)
  - `quickActionsSpeedDialEveryTileRoutesWithoutCrash` (`L369-395`)
- **Observed behaviour:** Taps each tile, immediately dismisses the overlay, and taps Home — **never asserting that the intended target screen/sheet opened**.
- **Expected behaviour:** Asserts the specific target screen/sheet/action result before returning.
- **Severity:** `HIGH`.
- **Verification status:** **`VERIFIED` by source audit**.
- **Consequences for users:** Broken or miswired quick-action tiles pass undetected.
- **Recommended next action:** Add an explicit destination assertion per tile.

### Finding T-03: Silent Skips (`*IfPresent` & `if (...isNotEmpty())`) Hide Missing Controls
- **Evidence:**
  - `CairnWholeAppScreensAndSubTabsMatrixInstrumentationTest.kt`: **`5` `*IfPresent` calls** (e.g. `L145` `square24HourDayGridOccupiedAndOpenHourInteractionOpensSheetsSafely` silently skips occupied-hour sheet check via `if (clickContentDescIfPresent(...))`).
  - `CairnAggressiveEmulatorChaosInstrumentationTest.kt:148-165` (`timeBlocking24hSquareGridSurvivesRapidTabAndDateStress`): **`3` silent `if (...isNotEmpty())` skips** for `"24h Blocks"`, `"Next day"`, and `"Previous day"`.
- **Observed behaviour:** If those controls disappear, change labels, or fail to render, the test quietly skips interaction and reports **PASS**.
- **Expected behaviour:** Required controls are asserted present (`assertExists()` / `assertIsDisplayed()`), failing loudly when missing.
- **Severity:** `HIGH`.
- **Verification status:** **`VERIFIED` by source audit**.
- **Consequences for users:** Deleted or broken scheduling controls vanish from the app without tripping CI.
- **Recommended next action:** Convert all mandatory-control `if (...isNotEmpty())` and `*IfPresent` branches to hard assertions.

### Finding T-04: Heavy Dataset Stress Test Never Verifies Seeded Data Rendered
- **Evidence:** `CairnAggressiveEmulatorChaosInstrumentationTest.kt:170-212` (`heavyDatasetStressRendersHomePlanAndReflectWithoutOomOrAnr`).
- **Observed behaviour:** Seeds 40 journals, 25 reminders, and 120 time blocks, then clicks Plan → Reflect (waiting for `"Insights"`!) → Home — **never asserting ANY of the 185 seeded records actually rendered**.
- **Expected behaviour:** Verifies concrete seeded titles/counts appear in each view without OOM/ANR.
- **Severity:** `HIGH`.
- **Verification status:** **`VERIFIED` by source audit**.
- **Consequences for users:** A broken query or empty list renderer passes the stress test effortlessly.
- **Recommended next action:** Assert representative seeded items render in Plan, Reflect/Insights, and Home.

### Finding T-05: Missing-Picker Settings Test Never Verifies User Feedback
- **Evidence:** `CairnAggressiveEmulatorChaosInstrumentationTest.kt:129-140` (`settingsIconPickerClickDoesNotCrashWithoutGalleryOrPicker`).
- **Observed behaviour:** Clicks `"Choose icon"` and calls `waitForIdle()` — **never asserts a fallback toast/snackbar/error message appeared**.
- **Expected behaviour:** Confirms non-crashing graceful fallback **and** user-visible explanation when no picker exists.
- **Severity:** `MEDIUM`.
- **Verification status:** **`VERIFIED` by source audit**.
- **Consequences for users:** A button silently converted into a no-op passes.
- **Recommended next action:** Assert expected fallback UI feedback.

### Finding T-06: Fuzz Tests Only Check `hasText("")` — Miss `N-BUG-22`
- **Evidence:** `CairnWholeAppChaosReceiversAndAccessibilityInstrumentationTest.kt`
  - `intentExtrasFuzzMatrixOnMainActivityNeverCrashes` (`L83-105`)
  - `pluginDeepLinkRouteFuzzOnMainActivityNeverCrashes` (`L305-321`)
- **Observed behaviour:** Checks only `hasText("", substring = true)`; never verifies safe fallback to Home on malicious inputs, and never catches that valid `plugin://` intent extras are stripped by `SAFE_NAV_EXTRA_REGEX`.
- **Expected behaviour:** Invalid inputs land safely on Home without crash/state corruption; valid `plugin://` routes actually open the plugin detail destination.
- **Severity:** `HIGH`.
- **Verification status:** **`VERIFIED` by source audit**.
- **Consequences for users:** Real deep-link breakage (`N-BUG-22`) passes the fuzz suite cleanly.
- **Recommended next action:** Add positive valid-route assertions alongside negative fuzz assertions.

### Finding T-07: Passing Test Encodes Navigation Bug `P-02`
- **Evidence:** `CairnEndToEndJourneysInstrumentationTest.kt:54-55` (`coldLaunchHomeNavigatesAcrossAllPrimaryTabsWithoutError`).
- **Observed behaviour:** Tapping `"Reflect"` waits for `hasText("Insights")`, explicitly locking in the wrong destination bug (`AppShellChrome.kt:931-938`) as passing behavior. Also across all 3 `@Test` methods in this file, only **`1` `assertTrue`** checks actual persisted state (`isDarkMode == true` via `SettingsDataStore`).
- **Expected behaviour:** Tapping `"Reflect"` opens the Reflect/Journal screen (or the tab label is renamed `"Insights"` intentionally with Reflect routed separately).
- **Severity:** `HIGH`.
- **Verification status:** **`VERIFIED` by source audit**.
- **Consequences for users:** Fixing `P-02` will break the outdated test unless both are updated together; meanwhile CI rewards the wrong behavior.
- **Recommended next action:** Update test expectation together with the `P-02` navigation fix in Phase 1.

### Finding T-08: Zero UI-Driven Process-Death (`am kill`) Data-Survival Tests
- **Evidence:** Across all 13 `androidTest` files and `scripts/quality/run-aggressive-emulator-chaos.sh`.
  - `themeTogglePersistsAcrossRecreationAndDeepLinkOpensAiHub` uses `scenario.recreate()` (activity recreation, NOT process death).
  - `process_death_relaunch` in the chaos script kills the process without creating any user data first, then only checks `"Cairn"` appears on `"today"`.
- **Observed behaviour:** **0 tests** write user data via UI, kill the OS process, cold-relaunch, and confirm the data survived.
- **Expected behaviour:** Core user records (habits, check-ins, time blocks, journals, alarms, settings, PIN lock) survive real `am kill` and relaunch.
- **Severity:** `CRITICAL`.
- **Verification status:** **`VERIFIED` (gap confirmed)**.
- **Consequences for users:** Real process-death persistence bugs go completely undetected.
- **Recommended next action:** Add explicit UI → `am kill` → relaunch → assert-exact-records tests in Phase 1.

### Finding T-09: Heavy Duplication of Pure JVM Domain Logic Inside `androidTest`
- **Evidence:** **`123` calls** inside `androidTest` invoke pure JVM domain engines already tested on JVM (`BackupEngine`, `EncryptedBackupCodec`, `PinSecurity`, `XpAndStreakEngine`, `TimeBlockingAlmanacEngine`, `TodayNavigationEngine`, `CloudAiHubEngine`, `OpenRouterOAuthHelper`, `ProviderModelCatalog`, `McpProtocolKernel`), notably inside `CairnWholeAppDataAndPersistenceVariationsInstrumentationTest.kt` and `CairnAggressiveEmulatorChaosInstrumentationTest.kt:215`.
- **Observed behaviour:** Scarce emulator time runs pure Kotlin math instead of real Android UI, Room/Keystore, alarms, receivers, and process death.
- **Expected behaviour:** Pure logic stays on JVM (fast); `androidTest` focuses exclusively on Android runtime boundaries.
- **Severity:** `MEDIUM`.
- **Verification status:** **`VERIFIED` by source audit**.
- **Consequences for users:** Bloated emulator duration with weak incremental defect-detection value.
- **Recommended next action:** Deduplicate pure-domain `androidTest` calls down to JVM tests and repurpose emulator runtime for true end-to-end UI/persistence checks.

---

## 4. External / Script Verification Limits

| Artifact | What Was Verified | Why Not Trusted as Runtime Proof |
|---|---|---|
| `scripts/quality/verify_uiautomator_screen.py` | `--self-test` passes on synthetic XML | Real Compose semantics dumps on API 35/34/26 differ from hand-crafted XML (node merging, `content-desc` vs `text`) |
| `scripts/quality/run-aggressive-emulator-chaos.sh` | `bash -n` syntax passes | Never executed against a real booted emulator after the rewrite |
| `scripts/quality/check_kotlin_syntax.py` | Passed across 295 `.kt` files | Regex/brace scanner only; missed Run `#10` and Run `#13` Kotlin compiler errors |

---

## 5. Trust Summary Table

| Category | Count / Finding |
|---|---|
| **`VERIFIED` trustworthy automated runtime tests executed in Phase 0** | **64** Web pure TS engine tests (`npm test`) |
| **`VERIFIED` audit defects in tests** | `86` source-read JVM tests (`8.3%`), `123` duplicated domain calls in `androidTest`, `T-01`..`T-09` (weak `hasText("")`, silent skips, missing CRUD/data assertions, `P-02` baked in, 0 UI process-death tests) |
| **`FAILED`** | CI Run `#13` `:app:compileDebugAndroidTestKotlin` (3 errors; local patches uncompiled) |
| **`BLOCKED`** | All `1,034` JVM `@Test` and all `84` `androidTest` `@Test` execution locally (no JDK 17 / Android SDK / emulator) |
| **`UNVERIFIED`** | Real `uiautomator dump` detection, real Compose UI controls, real Android persistence after `am kill`, Web browser E2E flows |

---

## 6. Prompt 2 Remediation Status (2026-12-24)

The following audit findings have been remediated in source (`PARTIALLY VERIFIED` pending live JDK 17 / API 31/34/35 emulator CI execution):

- **T-02 (`quickActionsSpeedDialEveryTileRoutesWithoutCrash`, `moreOptionsEverySingleQuickTileAndRowOpensAndReturnsSafely`):** Now asserts 12 unique tile labels, verifies `"Quick Actions"` closes, asserts exact destination markers for all 12 tiles, dismisses overlays, taps `"Today"`, and verifies `CairnUiTestDriver.assertOnHomeToday(...)`.
- **T-03 (`square24HourDayGridOccupiedAndOpenHourInteractionOpensSheetsSafely`, `darkModeAndLightModeToggleStressAcrossMultipleRoutes`):** Removed silent `if` skips; deterministically seeds `"Grid Probe Block"` at `"10:00"` on `DateTimeUtils.todayStr()`, asserts open-hour and occupied-hour sheets open/close, and strictly asserts dark/light toggle persistence across `Plan`, `Learn`, `You`, `Today`, and `scenario.recreate()`.
- **T-04 (`heavyDatasetStressRendersHomePlanAndReflectWithoutOomOrAnr`):** Replaced hardcoded `"2026-12-20"` with `DateTimeUtils.todayStr()` and added explicit assertions that real seeded records (`Heavy Block #`, `Stress Reminder #`, `Stress reflection #`) render in Calendar/Time Blocking, Reminders/Quick Alerts, and Reflect & Journal before returning to Home.
- **T-05 (`settingsIconPickerClickDoesNotCrashWithoutGalleryOrPicker`):** Added post-click UI integrity assertions (`"Choose icon"` intact, no `"Encrypted Vault Attention Needed"`, `"More Options"` present).
- **T-06 / Broad `hasText("Cairn")` Home Checks:** Replaced broad `hasText("Cairn")` checks across matrix, chaos/fuzz, and end-to-end suites with `CairnUiTestDriver.assertOnHomeToday(...)` (`"Now"` tab + `"More Options"` + no `"Back to "` + no `"Encrypted Vault Attention Needed"`).
- **Chaos Harness Verification:** Added `scripts/quality/run-aggressive-emulator-chaos.test.sh` (3/3 mock-`adb` tests PASS) proving `14/14` routes & `14/14` hubs happy path, `pm path` install failure refusal, and preserved original ADB exit codes (`rc=7`, `rc=42`). Real booted-emulator runs remain `BLOCKED` locally.

