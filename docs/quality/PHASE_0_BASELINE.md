# Cairn — Phase 0: Real Project Baseline

**Audit Date:** 2026-12-20 (container clock)  
**Scope:** Read-only baseline audit of Native Android (`native/`), Web Companion (`src/`), QA/CI workflows, tests, and product teardown documentation (`docs/product/`).  
**Phase Rules Honored:** Zero production code edited. Zero tests weakened. Zero CI changes made. Zero commits or pushes performed. Phase 1 has **NOT** been started.

---

## Executive Summary

Cairn has a large, mostly well-structured codebase (`182` native `.kt` files / `176,629` LOC; `51` web `.ts/.tsx` files / `30,565` LOC) with **zero** `runBlocking`, **zero** `fallbackToDestructiveMigration`, **zero** `allowMainThreadQueries`, **zero** vacuous `assertTrue(true)` tests, and **64/64 passing web engine tests**.

However, the **real verification baseline is far weaker than previous documentation implied**:

1. **No Android compilation or emulator execution ran locally** (`java`, `javac`, `kotlinc`, `gradle`, `adb`, `emulator`, and `/dev/kvm` are all absent).
2. **No `.git` directory exists in this workspace**, so it is impossible to verify whether local fixes are present in the latest GitHub commit (`cca1ef6`).
3. **Last observed remote CI Run `#13` (`cca1ef6`, run `50749832649`) FAILED** at `:app:compileDebugAndroidTestKotlin` with 3 API-drift errors. Local source patches (`N-BUG-19`..`N-BUG-21`) exist on disk, **but have never been compiled by JDK 17**.
4. **86 / 1,034 (`8.3%`) JVM unit tests read `.kt`/`AndroidManifest.xml` source text directly** rather than executing code.
5. **Multiple `androidTest` methods use false-pass assertions** (`hasText("")`, silent `if (...isNotEmpty())` / `*IfPresent` skips, missing destination checks, missing seeded-data rendering checks, and baking the `"Reflect" → INSIGHTS` bug into a passing test).
6. **Zero real UI-driven process-death (`am kill`) data-survival tests exist** in `androidTest`.
7. **Confirmed open production bug `N-BUG-22`:** `MainActivity.kt:171,175,400` strips `:` and `/` from `EXTRA_OPEN_ROUTE`, making `plugin://` deep links unreachable via that intent extra.
8. **Confirmed stale/broken documentation references:** `docs/quality/TEST_GAPS.md:11` references a nonexistent zip archive (`public/downloads/CAIRN_MAIN_AGGRESSIVE_QA_SYSTEM.zip`), and `docs/product/EXISTING_PRODUCT_AUDIT.md:18` undercounts Web `src/` (`34` files / `25,418` LOC vs actual `38` non-test / `51` total files, `28,452` non-test / `30,565` total LOC).

---

## Companion Phase 0 Deliverables

- [`VERIFICATION_EVIDENCE.md`](VERIFICATION_EVIDENCE.md) — Exact tools, commands, outputs, file counts, and remote CI vs local gap.
- [`UNVERIFIED_FEATURES.md`](UNVERIFIED_FEATURES.md) — Feature-by-feature (`FEAT-01`..`FEAT-28`) audit of what is vs is not actually tested/verified.
- [`TEST_TRUST_AUDIT.md`](TEST_TRUST_AUDIT.md) — Line-level audit of source-read pseudo-tests, weak `androidTest` assertions, silent skips, duplicate JVM/androidTest coverage, and `verify_uiautomator_screen.py` limitations.

---

## Answers to All 15 Phase 0 Investigation Questions

### Finding P0-01 (Q1): Do all newly added files actually exist?
- **Evidence & source reference:** Directory listing of repository files, `scripts/quality/`, `docs/quality/`, and `public/downloads/`. Verified `scripts/quality/verify_uiautomator_screen.py`, `scripts/quality/run-aggressive-emulator-chaos.sh`, `scripts/quality/collect-android-diagnostics.sh`, `docs/quality/EMULATOR_QA_PIPELINE_REPORT.md`, and `.github/workflows/cairn-qa-emulator.yml` all exist. However, `docs/quality/TEST_GAPS.md:11` cites `public/downloads/CAIRN_MAIN_AGGRESSIVE_QA_SYSTEM.zip`, and `ls -lh public/downloads` shows **only** `BloomQuest-App-Release.zip` (`23M`, Dec 21 05:13).
- **Observed behaviour:** All recently edited QA scripts, workflow files, and `EMULATOR_QA_PIPELINE_REPORT.md` exist on disk; the archive `public/downloads/CAIRN_MAIN_AGGRESSIVE_QA_SYSTEM.zip` does **not** exist.
- **Expected behaviour:** Every file path referenced in active QA documentation exists on disk.
- **Severity:** `LOW` (documentation integrity).
- **Verification status:** **`VERIFIED` (for existence check; defect confirmed in `TEST_GAPS.md:11`)**.
- **Consequences for users:** No direct runtime impact, but engineers/handoffs looking for the referenced QA zip will hit a dead reference.
- **Recommended next action:** Remove or correct the dead zip reference in `TEST_GAPS.md` (and any matching mention in `QUALITY_DASHBOARD.md`) after Phase 0 sign-off.

---

### Finding P0-02 (Q2): Are the reported changes present in the latest commit?
- **Evidence & source reference:** `test -d .git` returned `GIT_ABSENT`. No commit history, branch ref, HEAD SHA, or remote tracking metadata is present in the workspace.
- **Observed behaviour:** Cannot run `git log`, `git status`, `git diff`, or compare local files against GitHub commit `cca1ef6`.
- **Expected behaviour:** Local workspace state can be reconciled against exact commit SHA and remote CI run SHA.
- **Severity:** `HIGH` (traceability blocker).
- **Verification status:** **`BLOCKED`**.
- **Consequences for users:** Risk of claiming local fixes (`N-BUG-19`..`N-BUG-21`, QA script upgrades) are live on GitHub `main` when they exist only on local disk.
- **Recommended next action:** Reconcile local workspace changes against the real git checkout/PR before declaring any CI fix pushed or active.

---

### Finding P0-03 (Q3): Do the Android production sources compile?
- **Evidence & source reference:** Environment tool check (`java`, `javac`, `kotlinc`, `gradle`, `JAVA_HOME`, `ANDROID_HOME`, `ANDROID_SDK_ROOT` all missing). Static checks ran via `scripts/quality/check_kotlin_syntax.py` (295 `.kt` files) and `scripts/quality/check_static_quality.py` (182 main `.kt` files, 0 violations).
- **Observed behaviour:** Static syntax/pattern checks passed, **but actual Kotlin/AGP/KSP/Compose compilation (`:app:compileDebugKotlin`, `:app:assembleDebug`) did not run locally**.
- **Expected behaviour:** `:app:compileDebugKotlin` and `:app:assembleDebug` execute cleanly under JDK 17 + Android SDK 36.
- **Severity:** `CRITICAL` (verification blocker).
- **Verification status:** **`BLOCKED` locally** (static checks only; **never** treat Python syntax checks as Kotlin compilation).
- **Consequences for users:** Type errors, unresolved references, non-exhaustive `when` branches, KSP/Room schema mismatches, and R8 issues cannot be caught locally (as demonstrated previously in CI Run `#10` and Run `#13`).
- **Recommended next action:** Run `:app:assembleDebug` and `:app:compileDebugKotlin` in GitHub Actions CI or a JDK 17 + Android SDK 36 environment.

---

### Finding P0-04 (Q4): Do Android JVM tests compile and execute?
- **Evidence & source reference:** `native/app/src/test/` contains `100` `.kt` files (`1,034 @Test` methods per `validate-test-inventory.py`). Local JDK/Gradle absent.
- **Observed behaviour:** `:app:testDebugUnitTest` could **not** compile or execute locally.
- **Expected behaviour:** All `1,034` JVM `@Test` methods compile and execute cleanly, producing JUnit XML results.
- **Severity:** `CRITICAL` (verification blocker).
- **Verification status:** **`BLOCKED` locally**.
- **Consequences for users:** Pure domain regressions, Robolectric Compose hub regressions, and test compile drift remain unverified locally.
- **Recommended next action:** Execute `:app:testDebugUnitTest` in CI and inspect real JUnit XML counts (not inventory counts).

---

### Finding P0-05 (Q5): Do Android instrumentation tests compile and execute?
- **Evidence & source reference:** Remote CI Run `#13` (`cca1ef6`, GitHub Actions run `50749832649`) **FAILED** at `:app:compileDebugAndroidTestKotlin` due to 3 API-drift errors (`CairnAiProvidersAndAdversarialInstrumentationTest.kt:205-211`, `CairnPersistenceMigrationAndRecoveryInstrumentationTest.kt:208`, `CairnWholeAppDataAndPersistenceVariationsInstrumentationTest.kt:69`). Local fixes (`N-BUG-19`..`N-BUG-21`) exist on disk, **uncompiled** due to missing JDK 17/Android SDK. `native/app/src/androidTest/` contains `13` `.kt` files (`84 @Test` methods).
- **Observed behaviour:** Last known real compiler verdict is **`FAILED`**. Local patches are unverified by the Kotlin compiler or any emulator.
- **Expected behaviour:** `:app:compileDebugAndroidTestKotlin` compiles cleanly and all `84` `@Test` methods execute on API 35/34/26 emulators.
- **Severity:** `CRITICAL`.
- **Verification status:** **`FAILED` (last observed CI Run `#13`) / `BLOCKED` (local re-verification)**.
- **Consequences for users:** Instrumentation suite has been completely blocked from running on the emulator in CI Run `#13`, hiding runtime crashes, regressions, and UI bugs.
- **Recommended next action:** Push/run the patched branch through `:app:compileDebugAndroidTestKotlin` and emulator execution in CI to obtain real JUnit XML results.

---

### Finding P0-06 (Q6): Does the actual app install and launch on an emulator?
- **Evidence & source reference:** Container lacks `adb`, `emulator`, Android SDK, and `/dev/kvm`. No emulator logcat/screenshot/APK-install output from the current local state exists.
- **Observed behaviour:** No real emulator install, cold launch, or runtime verification occurred for the current local tree.
- **Expected behaviour:** Debug APK installs via `adb install`, launches `MainActivity`, renders `Today` without crash/ANR across API 35/34/26.
- **Severity:** `CRITICAL` (verification blocker).
- **Verification status:** **`BLOCKED`**.
- **Consequences for users:** Launch crashes, OEM/API-level incompatibilities, Compose startup exceptions, and ANRs are unverified.
- **Recommended next action:** Run `emulator-app-exploration` and `instrumentation-smoke` CI jobs on real emulators and inspect captured screenshots/logcat.

---

### Finding P0-07 (Q7): Do all navigation destinations open the correct screens?
- **Evidence & source reference:**
  - `native/app/src/main/java/com/selfcarehero/nativeapp/ui/components/AppShellChrome.kt:931-938`: Bottom tab labeled `"Reflect"` has `selected = activeNavGroup == BottomNavGroupId.INSIGHTS` and invokes `onSelectRoute(SanctuaryRoute.INSIGHTS)`.
  - `native/app/src/main/java/com/selfcarehero/nativeapp/MainActivity.kt:171,175,400`: `SAFE_NAV_EXTRA_REGEX = Regex("^[a-z0-9_]{1,48}$")` strips `:` and `/` before line 400 checks `pendingRoute.startsWith("plugin://")`, making `plugin://` unreachable via `EXTRA_OPEN_ROUTE` (**`N-BUG-22`**).
  - `src/App.tsx:565-572`: Web mobile bottom bar shows `Home`, `Schedule`, `+`, `Growth`, `Insights` — omitting `Reflect`/Journal completely on viewports `< 768px`.
  - `CairnWholeAppScreensAndSubTabsMatrixInstrumentationTest.kt:46-82`: Tests assert only `hasText("", substring = true)` instead of destination-specific titles/content.
- **Observed behaviour:** At least **two confirmed navigation defects** exist (`"Reflect"` tab opens `INSIGHTS`; `plugin://` intent extra is unreachable) plus Web mobile bottom bar omits `Reflect`, and emulator route tests do not verify destination identity.
- **Expected behaviour:** Every tab label matches its destination screen, every declared deep link/intent extra is reachable and validated safely, and route tests assert destination-specific headings/state.
- **Severity:** `HIGH`.
- **Verification status:** **Defects `VERIFIED` by source inspection; runtime rendering `UNVERIFIED`**.
- **Consequences for users:** Users tapping "Reflect" land on Analytics/Insights instead of journaling/reflection; external `plugin://` launcher intents silently drop; Web mobile users cannot reach Reflect directly from the bottom bar.
- **Recommended next action:** Fix `AppShellChrome.kt`/`TodayNavigationEngine.kt` route labeling/mapping, fix `MainActivity.kt` deep-link extra parsing safely, align Web mobile nav, and upgrade route matrix assertions in Phase 1.

---

### Finding P0-08 (Q8): Do the UI hierarchy checks detect incorrect screens?
- **Evidence & source reference:** `scripts/quality/verify_uiautomator_screen.py` (tested via `--self-test` against **synthetic** XML fixtures). No real Compose `uiautomator dump` XML from API 35/34/26 emulators has been run through this script.
- **Observed behaviour:** Script self-tests pass against hand-crafted XML only. Real Jetpack Compose semantics trees frequently merge text nodes, emit `content-desc` differently, or leave labels outside `text=""` attributes.
- **Expected behaviour:** `verify_uiautomator_screen.py` is validated against real captured `uiautomator dump` XML from live Cairn screens on API 35/34/26 (and catches deliberate wrong-screen mismatches).
- **Severity:** `HIGH`.
- **Verification status:** **`UNVERIFIED` on real emulator** (self-test passing does NOT prove Android UI detection works).
- **Consequences for users:** False confidence or brittle CI failures when the script first encounters real Compose hierarchy dumps.
- **Recommended next action:** Capture real `uiautomator dump` XML per route on CI emulator run, inspect accuracy, and add sanitized real XML fixtures to regression tests.

---

### Finding P0-09 (Q9): Do the actual user controls work?
- **Evidence & source reference:** `CairnWholeAppScreensAndSubTabsMatrixInstrumentationTest.kt` (`moreOptionsEverySingleQuickTileAndRowOpensAndReturnsSafely`, `quickActionsSpeedDialEveryTileRoutesWithoutCrash`, `square24HourDayGridOccupiedAndOpenHourInteractionOpensSheetsSafely`), `CairnAggressiveEmulatorChaosInstrumentationTest.kt` (`settingsIconPickerClickDoesNotCrashWithoutGalleryOrPicker`, `heavyDatasetStressRendersHomePlanAndReflectWithoutOomOrAnr`), and `UNVERIFIED_FEATURES.md`.
- **Observed behaviour:** Almost zero end-to-end CRUD workflows (create → verify rendered → edit → delete → relaunch) are executed through real Compose UI controls on an emulator. Web companion has **zero** Playwright E2E tests wired into CI (`npm test` runs only pure TS engine tests).
- **Expected behaviour:** Core user controls (logging habits, creating/editing/deleting time blocks, writing journal entries, setting alarms, changing settings, importing/exporting backups) are exercised end-to-end via real UI on Android and Web.
- **Severity:** `HIGH`.
- **Verification status:** **`UNVERIFIED`**.
- **Consequences for users:** Buttons can be wired to wrong callbacks, silently no-op, drop state, or fail validation without tests catching it.
- **Recommended next action:** Add targeted end-to-end UI CRUD tests for the primary user journeys in Phase 1 (both Android Compose and Web Playwright).

---

### Finding P0-10 (Q10): Does user data survive process death?
- **Evidence & source reference:**
  - `CairnEndToEndJourneysInstrumentationTest.kt`: `themeTogglePersistsAcrossRecreationAndDeepLinkOpensAiHub` tests only `scenario.recreate()` (configuration/activity recreation) + `SettingsDataStore.isDarkMode`, **not** OS process death (`am kill`).
  - `scripts/quality/run-aggressive-emulator-chaos.sh`: `process_death_relaunch` only checks that `"today"` displays `"Cairn"` after `am kill` — it never creates user data first.
  - Across all 13 `androidTest` files, **0 tests** create user records via UI, kill the app process, relaunch, and assert the records persisted.
- **Observed behaviour:** UI-driven process-death survival is completely untested on Android.
- **Expected behaviour:** Critical user data (habits, check-ins, time blocks, journals, alarms, settings, PIN lock state) survives `am kill` and cold relaunch without loss or corruption.
- **Severity:** `CRITICAL`.
- **Verification status:** **`UNVERIFIED`**.
- **Consequences for users:** Silent data loss on background OS kills, memory pressure, or task-switcher swipes would go completely undetected.
- **Recommended next action:** Build explicit process-death survival tests (seed via UI → verify visible → `am kill` → cold relaunch → assert exact records present) on emulator.

---

### Finding P0-11 (Q11): Are there known crashes, ANRs, or data-loss scenarios?
- **Evidence & source reference:**
  - **Empty `catch` blocks in production Kotlin (`11` total):**
    - `AlarmKlaxonPlayer.kt`: **7** bare empty catches (`L334`, `L510`, `L547`, `L605`, `L617`, `L624`, `L630`)
    - `AlarmRingingService.kt`: **1** bare empty catch (`L469`)
    - `BootReceiver.kt`: **2** catches (`L55` bare empty; `L174` commented swallow)
    - `SelfCareHeroWidgetProvider.kt`: **1** commented swallow (`L82`)
  - **`.first(...)` / `.last(...)` calls in production Kotlin:** **`111` occurrences** (each requires individual verification that it is guarded against `NoSuchElementException`; spot examples include `Type.kt:113`, `TodayScreen.kt:2346`, `LifeSystemsSection.kt:436,457`, `GrowthScreen.kt:295,916`, `TimeBlockingAlmanacViews.kt:373-374`, `PluginVisualEditorScreen.kt:166,169`, `CloudAiHubDialogContent.kt:586`).
  - **Monolithic file sizes / maintainability & state-loss risk:** `GrowthScreen.kt` (5,584 LOC), `SanctuaryViewModel.kt` (4,680 LOC), `PluginSchemaAndProfile.kt` (4,267 LOC), `TodayScreen.kt` (3,881 LOC), `BecomingStudioSection.kt` (3,413 LOC), `MindMapSection.kt` (3,289 LOC), `PluginVisualEditorScreen.kt` (3,237 LOC).
  - **Good signals confirmed:** `0` `runBlocking`, `0` `fallbackToDestructiveMigration`, `0` `allowMainThreadQueries`, `0` `TODO`/`FIXME`/`HACK`/`XXX` markers in `native/app/src/main/java/` and `src/`.
  - **Confirmed open defect `N-BUG-22`:** `MainActivity.kt:171,175,400` breaks `plugin://` intent deep links.
  - **Confirmed `SeedDataFactory` sample/hardcoded content:** `PinSecurityAndBackupEngine.kt:972,976` uses `BigBuckBunny.mp4` sample video URLs; `L495,985` seeds `"Hike Pacific Crest Trail Section"`; `L672,680` seeds `"Daily Prayer (Namaz)"` as default content.
- **Observed behaviour:** Silent exception swallowing in alarm audio/boot paths (9 bare empty catches), 111 unreviewed `.first()`/`.last()` calls, oversized monolithic screens/VMs, and unreachable `plugin://` deep link extra. Runtime ANR/crash behavior on emulator is unobserved.
- **Expected behaviour:** Exceptions in alarm playback/boot/widget paths are logged/surfaced or explicitly classified; collection accesses use safe alternatives (`firstOrNull()` / explicit guards); critical screens stay modular and testable.
- **Severity:** `HIGH` (alarm silent failures & potential `NoSuchElementException`).
- **Verification status:** **Static risks `VERIFIED` by source scan; runtime crash/ANR rate `UNVERIFIED`**.
- **Consequences for users:** Alarms could silently fail to play audio or recover after boot without diagnostics; unexpected empty lists could trigger runtime crashes.
- **Recommended next action:** Audit the 9 bare empty catches in `alarms/` and review unguarded `.first()`/`.last()` sites in Phase 1; capture real ANR/tombstone telemetry on emulator runs.

---

### Finding P0-12 (Q12): Are existing QA tests meaningful, or do they produce false passes?
- **Evidence & source reference:** Full breakdown in [`TEST_TRUST_AUDIT.md`](TEST_TRUST_AUDIT.md).
  - `86 / 1,034` (`8.3%`) JVM `@Test` methods across `39 / 100` files read `.kt` or `AndroidManifest.xml` source text directly via `.readText()`.
  - `CairnWholeAppScreensAndSubTabsMatrixInstrumentationTest.kt`: `hasText("", substring = true)` on route/hub checks; 5 `*IfPresent` calls; quick-tile/speed-dial tests dismiss overlays without asserting destination.
  - `CairnAggressiveEmulatorChaosInstrumentationTest.kt`: 3 silent `if (...isNotEmpty())` skips on `"24h Blocks"`, `"Next day"`, `"Previous day"`; `heavyDatasetStressRendersHomePlanAndReflectWithoutOomOrAnr` never asserts any of the 185 seeded records rendered; `settingsIconPickerClickDoesNotCrashWithoutGalleryOrPicker` never asserts a fallback message.
  - `CairnWholeAppChaosReceiversAndAccessibilityInstrumentationTest.kt`: fuzz tests assert only `hasText("", substring = true)`.
  - `CairnEndToEndJourneysInstrumentationTest.kt:54-55`: asserts `"Reflect"` tab opens `"Insights"`, baking bug `P-02` into a passing test.
- **Observed behaviour:** Both JVM and `androidTest` suites contain meaningful engine/logic tests **mixed with** source-regex pseudo-tests and shallow/silent-skip UI tests capable of false passes. (Positively: `0` vacuous `assertTrue(true)`, `0` `@Ignore`/`@Disabled`, `0` empty catches inside test files.)
- **Expected behaviour:** Tests assert real user-visible behavior, state persistence, and error handling — failing loudly when controls disappear, routes mismatch, or seeded data fails to render.
- **Severity:** `HIGH`.
- **Verification status:** **`VERIFIED` by direct source audit**.
- **Consequences for users:** A green badge can coexist with missing buttons, broken routes, missing seeded data, or wrong screen destinations.
- **Recommended next action:** Track source-read tests separately from runtime tests, eliminate silent skips and `hasText("")` assertions, and fix the `P-02`-endorsing assertion once `P-02` is fixed.

---

### Finding P0-13 (Q13): Which features have no meaningful test coverage?
- **Evidence & source reference:** Full matrix in [`UNVERIFIED_FEATURES.md`](UNVERIFIED_FEATURES.md).
- **Observed behaviour:** While pure JVM/TS engines cover many math/validation rules, real Compose UI interaction, end-to-end persistence, live external APIs, hardware biometrics, real SAF picker round-trips, real reboot Direct Boot delivery, Accessibility Test Framework (API 34+), and Web Playwright E2E coverage are missing or unexecuted.
- **Expected behaviour:** Every user-facing feature has at least one trustworthy behavioral test verifying its real user journey and failure modes.
- **Severity:** `HIGH`.
- **Verification status:** **`VERIFIED` (gap inventory confirmed)**.
- **Consequences for users:** Regressions in UI wiring, OS integration, and persistence can ship silently.
- **Recommended next action:** Prioritize UI/persistence coverage for the core daily loop (Today → Time Block → Habit Check-In → Reflect → Process Death → Alarms → Backup/Restore) before peripheral surfaces.

---

### Finding P0-14 (Q14): Which tests are duplicated, obsolete, or unreliable?
- **Evidence & source reference:** Full catalog in [`TEST_TRUST_AUDIT.md`](TEST_TRUST_AUDIT.md).
  - **Duplicated:** `123` calls inside `androidTest` invoke pure JVM domain engines already covered in `src/test/` (e.g., `BackupEngine`, `EncryptedBackupCodec`, `PinSecurity`, `XpAndStreakEngine`, `TimeBlockingAlmanacEngine`, `TodayNavigationEngine`, `CloudAiHubEngine`, `OpenRouterOAuthHelper`, `ProviderModelCatalog`, `McpProtocolKernel`).
  - **Unreliable / Source-coupled:** `86` JVM `@Test` methods read raw source text (e.g. `WholeAppPolishContractTest.kt` `6/6`, `NativeIdentityContractTest.kt` `7/10`, `CairnPerformanceReleaseAndCiQaSuiteTest.kt` `12/32`, `CairnUiNavigationAndA11yQaSuiteTest.kt` `13/63`). Refactoring formatting/identifiers breaks them even when behavior is identical; buggy runtime logic passes them if keywords appear in text.
  - **No exact duplicate `@Test` method names** found across the 13 `androidTest` files.
- **Observed behaviour:** Emulator runtime is spent re-testing pure Kotlin math instead of real Compose UI, process death, and Android OS boundaries; source-text tests inflate test counts.
- **Expected behaviour:** Pure logic runs fast on JVM; `androidTest` focuses exclusively on Android runtime boundaries (UI, Room/Keystore, WorkManager, Alarms, Receivers, process death, SAF, accessibility).
- **Severity:** `MEDIUM`.
- **Verification status:** **`VERIFIED` by direct source audit**.
- **Consequences for users:** Slower, noisier CI with lower real bug-detection yield per test minute.
- **Recommended next action:** Relabel/separate static contract tests from behavioral test metrics, and migrate pure-domain `androidTest` assertions down to JVM tests while replacing emulator slots with true UI/persistence checks.

---

### Finding P0-15 (Q15): Are the product teardown documents consistent with the actual code?
- **Evidence & source reference:** Direct comparison of `docs/product/EXISTING_PRODUCT_AUDIT.md` (and `PRODUCT_PROBLEM_REGISTER.md`, `IDEAL_END_PRODUCT_BLUEPRINT.md`, `INFORMATION_ARCHITECTURE.md`) against live source files.
  - **Matches verified:** Native `182` `.kt` files / `176,629` LOC; `domain` = `71` files (`63` + `8` `domain/harness`); exact LOC of all 8 dominant native files (`GrowthScreen.kt` 5,584, `SanctuaryViewModel.kt` 4,680, `PluginSchemaAndProfile.kt` 4,267, `TodayScreen.kt` 3,881, `BecomingStudioSection.kt` 3,413, `MindMapSection.kt` 3,289, `PluginVisualEditorScreen.kt` 3,237, `FieldbookSection.kt` 2,967); `SanctuaryRoute` = 12; `GrowthHub` = 14; `AppDatabase` v5 (`schemas: 2..5`); root clutter (`BloomQuest-Restored-Checkpoint-Android.zip`, `bloomquest-release.zip`, `checkpoints/`, `AI_SESSION_LOGS/`, `walkthrough.md`); `"Reflect"` → `INSIGHTS` (`AppShellChrome.kt:931-938`); Web mobile bottom nav omits Reflect (`src/App.tsx:565-572`); `BigBuckBunny.mp4`, `Daily Prayer (Namaz)`, `Hike Pacific Crest Trail Section` in `PinSecurityAndBackupEngine.kt`. All cited file paths across the 4 product docs exist (`0 MISSING`).
  - **Mismatch found:** `EXISTING_PRODUCT_AUDIT.md:18` states Web (`src/`) has **`34 TS/TSX files` / `25,418 LOC`**. Actual live count is **`51 TS/TSX files` / `30,565 LOC` total** (`38` non-test files / `28,452` LOC + `13` test files / `2,113` LOC). Delta: **`+4` non-test files / `+3,034` non-test LOC** (or `+17` total files / `+5,147` total LOC).
- **Observed behaviour:** Product teardown findings are substantially accurate and all cited source paths exist, except the Web file/LOC snapshot is stale.
- **Expected behaviour:** Inventory numbers in `EXISTING_PRODUCT_AUDIT.md` match live `src/` counts and distinguish non-test vs test files.
- **Severity:** `LOW`.
- **Verification status:** **`VERIFIED` (snapshot discrepancy confirmed)**.
- **Consequences for users:** Minor documentation drift in planning baselines.
- **Recommended next action:** Refresh the Web footprint row in `EXISTING_PRODUCT_AUDIT.md` to `38 non-test (28,452 LOC) + 13 test (2,113 LOC) = 51 files (30,565 LOC)`.

---

## Master Phase 0 Status Summary

| Category | Status | Items |
|---|---|---|
| **VERIFIED** | Verified directly in this session | Web `npm test` (`64/64 PASS`, 13 files); Tier-1 static QA (`7/7 PASS` — syntax, static rules, inventory, `tsc`, agent skills); exact repo counts (`182` native main / `100` unit / `13` `androidTest` / `51` web `src/`); confirmed defects `N-BUG-22` (`MainActivity.kt` `plugin://` regex), `P-02` (`"Reflect"` → `INSIGHTS`), Web mobile nav omitting Reflect, stale `TEST_GAPS.md:11` zip ref, stale `EXISTING_PRODUCT_AUDIT.md:18` Web LOC count; `11` empty catch sites (`9` bare) & `111` `.first()`/`.last()` sites in main Kotlin; `0` `runBlocking` / `fallbackToDestructiveMigration` / `allowMainThreadQueries` / `TODO`; `86` source-read JVM tests & `androidTest` weak/silent-skip patterns; `verify_uiautomator_screen.py` synthetic `--self-test` only. |
| **FAILED** | Confirmed failure (last real execution) | Remote CI Run `#13` (`cca1ef6`, run `50749832649`) `:app:compileDebugAndroidTestKotlin` **FAILED** (3 API-drift errors; local patches `N-BUG-19`..`N-BUG-21` are **uncompiled** and unverified). |
| **BLOCKED** | Cannot execute in this container | Git commit verification (`Q2`, `.git` absent); `:app:compileDebugKotlin` & `:app:assembleDebug` (`Q3`, no JDK 17 / Android SDK 36); `:app:testDebugUnitTest` (`Q4`, no JDK 17 / Gradle); `:app:compileDebugAndroidTestKotlin` & emulator `androidTest` execution (`Q5`, no JDK 17 / SDK / `adb`); real emulator install/launch/API 35-34-26 checks (`Q6`, no `adb` / `emulator` / `/dev/kvm`). |
| **UNVERIFIED** | Not yet proven by real behavioral tests | Real Compose `uiautomator dump` detection accuracy (`Q8`); end-to-end Compose CRUD user controls (`Q9`); UI-driven process-death (`am kill`) data survival (`Q10`); runtime crash/ANR rate across screens (`Q11`); hardware `BiometricPrompt`, real `DocumentsUI` SAF picker round-trips, real reboot Direct Boot alarms, live LLM API calls, Compose ATF API 34+, and Web Playwright E2E UI flows (`Q13`). |

**Gate Statement:** Cairn is **NOT** verified as release-ready or bug-free. Phase 1 must begin only after reviewing this baseline and prioritizing: (1) getting a clean CI JDK 17 + emulator run for `N-BUG-19`..`N-BUG-21`, (2) fixing `N-BUG-22` and `P-02`, (3) adding real UI-driven process-death and CRUD tests, and (4) cleaning silent-skip/false-pass assertions.
