# Cairn Implementation Status & Phase Handoff

## Active Phase Completed: Prompt 0 — Restore a trustworthy, buildable baseline
- **Date:** 2026-12-23
- **Branch / Commit SHA:** `NOT_AVAILABLE` (no `.git` directory in this container; working directly on synced workspace files).
- **Previous referenced baseline SHA (from prompt pack):** `bf1e9fb8e33b0f8116d8bff86f7047b24c78bf29` (CI runs `51273178852` and `51273178819` — re-checked directly against current workspace source).
- **Scope respected:** Defect repair only. No redesign, no unrelated refactors, no new product features, no protected invariants changed (Room schema `v5`, `AppState.v = 23`, `io.github.mobinis.cairn`, encryption/Keystore/PIN codec, Direct Boot alarms, and `AndroidManifest.xml` untouched).

---

## 1. Lane-by-Lane Verification Status

| Lane | Command / Check | Status | Notes |
|---|---|---|---|
| Bun frozen install | `bun install --frozen-lockfile` (`bun v1.4.5`) | **PASS** | `Checked 46 installs across 134 packages (no changes) [11.00ms]`. `@tailwindcss/vite` is consistently in `devDependencies` in both `package.json:18` and `bun.lock:13`. |
| Web TypeScript typecheck | `lint_applet` / `tsc --noEmit` (via `run-qa.sh --tier 3`) | **PASS** | `0` errors. |
| Web unit tests | `node scripts/quality/run-web-tests.mjs` (via `run-qa.sh --tier 3`) | **PASS** | `114/114` cases across `20` TS test files (from `validate-test-inventory.py` / `run-qa.sh`). |
| Web production build | `compile_applet` / `vite build` (via `run-qa.sh --tier 3`) | **PASS** | Build succeeded. |
| Agent skills & workflow links | `python3 .github/scripts/verify_agent_skills.py` (via `run-qa.sh --tier 3`) | **PASS** | `exit=0`. |
| Kotlin syntax trap checker | `python3 native/scripts/check_kotlin_syntax.py native/app/src` (via `run-qa.sh --tier 3`) | **PASS** | `exit=0`. |
| Cairn static quality policy | `python3 native/scripts/check_static_quality.py` (via `run-qa.sh --tier 3`) | **PASS** | `exit=0`. |
| Test inventory integrity | `python3 scripts/quality/validate-test-inventory.py` | **PASS** | `121` unit files (`1,215 @Test`), `13` androidTest files (`87 @Test`, `87` discovered), `20` TS test files (`114` cases), `0` errors. |
| Quality shell syntax | `bash -n scripts/quality/*.sh` (via `run-qa.sh --tier 3`) | **PASS** | `exit=0`. |
| Cross-file static Kotlin contract audit | Custom state-machine lexer + import/enum/data-class/nullability audit | **PASS** | Uncovered real compile errors below; post-fix re-check: `REMAINING_PATTERN_HITS=0`. |
| Android `:app:compileDebugKotlin` / `:app:assembleDebug` | Gradle / JDK 17 | **BLOCKED** | `java`, `javac`, `gradle`, `kotlinc`, and `ANDROID_HOME` are not installed in this container. Must run in CI (`native.yml` / `cairn-qa-emulator.yml`). |
| Android `:app:compileDebugAndroidTestKotlin` / androidTest APK | Gradle / JDK 17 | **BLOCKED** | Same JDK 17 / Android SDK blocker. |
| Android JVM unit tests (`:app:testDebugUnitTest`) | Gradle / JDK 17 | **BLOCKED** | Same JDK 17 / Android SDK blocker (`1,215 @Test` not executed). |
| Android Lint (`:app:lintDebug`) | Gradle / JDK 17 | **BLOCKED** | Same JDK 17 / Android SDK blocker. |
| Android emulator instrumentation / exploration | `adb` / emulator / KVM | **BLOCKED** | No `adb`, Android SDK, emulator, or `/dev/kvm`. Not reported as clean. |

**Overall Prompt 0 baseline result:** **PARTIAL (Web/static/lockfile baseline PASS; Android compile/test fixes applied statically and verified with cross-file checks, awaiting JDK 17 + Android SDK CI to confirm real Kotlin compilation and execution).**

---

## 2. Files Changed & Root-Cause Defects Fixed

### Production (`native/app/src/main/java/`) — 7 files, 8 compile errors
1. `native/app/src/main/java/com/selfcarehero/nativeapp/domain/CompetenceRhythmEngine.kt:179-192`
   - **Defect:** Accessed nonexistent `JournalEntry.folder` (`Models.kt:145`). Trash/archive state lives in `JournalHubMetadata.deletedAtMs` (`JournalHubEngine.kt:45`).
   - **Fix:** Added optional `journalMetadataById: Map<String, JournalHubMetadata> = emptyMap()` parameter to `computeWeeklyRhythm` and checked `journalMetadataById[entry.id]?.deletedAtMs == null` (preserves all existing callers).
2. `native/app/src/main/java/com/selfcarehero/nativeapp/domain/EnglishPracticeStudioEngine.kt:851-918`
   - **Defect:** Constructed nonexistent `GamificationAndRewardEngine.RewardEvalResult(current, xpDelta, coinsDelta)`; `formatRewardSuffix` takes `RewardGrantOutcome`.
   - **Fix:** Captured `var rewardOutcome: RewardGrantOutcome? = null` from `evaluateAndApplyReward(...)` and formatted it directly (`rewardOutcome?.let { GamificationAndRewardEngine.formatRewardSuffix(it) }.orEmpty()`).
3. `native/app/src/main/java/com/selfcarehero/nativeapp/domain/GlobalSearchEngine.kt:528`
   - **Defect:** Referenced nonexistent `LearningLessonProgress.lastUpdatedAtMs` (`Models.kt:2263` defines `lastTouchedAtMs`).
   - **Fix:** Replaced with `progress?.lastTouchedAtMs ?: 0L`.
4. `native/app/src/main/java/com/selfcarehero/nativeapp/domain/MoneyPillarEngine.kt:1323`
   - **Defect:** Compared `LifeAtlasItem.realm: String` directly against enum `LifeRealm.MONEY_ASSETS`.
   - **Fix:** Replaced with `LifeAtlasEngine.resolveRealm(it.realm) == LifeRealm.MONEY_ASSETS`.
5. `native/app/src/main/java/com/selfcarehero/nativeapp/domain/WholeAppControlRegistry.kt:927, 935-936`
   - **Defect (x2):** Referenced nonexistent `WholeLifeDomainSpec.tagline` (actual field: `summary`) and nonexistent `MoneyVenture.modelType` (actual field: `modelKind: MoneyVentureModelKind`).
   - **Fix:** Replaced with `d.summary` and `v.modelKind.label` / `v.modelKind.id`.
6. `native/app/src/main/java/com/selfcarehero/nativeapp/ui/SanctuaryViewModelWholeLife.kt:76`
   - **Defect:** Called `.any` directly on nullable `AppState.learnedItems: List<LearnedItem>?`.
   - **Fix:** Replaced with `appState.value.learnedItems.orEmpty().any`.
7. `native/app/src/main/java/com/selfcarehero/nativeapp/ui/screens/WholeLifeDomainsSection.kt:455`
   - **Defect:** Referenced nonexistent enum entry `ToolkitTab.TOOLKIT` (valid: `DUMP`, `MATRIX`, `RESET`, `DECIDE`, `COMPASSION`, `BOUNDARIES`).
   - **Fix:** Replaced with canonical default `ToolkitTab.DUMP` (matching `MainActivity.kt`, `TimeBlockingScreen.kt`, `TodayScreen.kt`, and `SanctuaryViewModelToolkit.kt`).

### Unit Tests (`native/app/src/test/java/`) — 6 files, 8 compile errors
8. `native/app/src/test/java/com/selfcarehero/nativeapp/AccessibilityAndScaleComplianceTest.kt:28-29`
   - **Defect:** Imported `com.selfcarehero.nativeapp.domain.SanctuaryRoute` instead of `com.selfcarehero.nativeapp.ui.SanctuaryRoute`.
   - **Fix:** Corrected import package.
9. `native/app/src/test/java/com/selfcarehero/nativeapp/DataIntegrityAndDriftDiagnosticsTest.kt:20, 314`
   - **Defect:** Imported/called nonexistent `OemBatteryGuide` instead of `OemBatteryGuideCatalog`.
   - **Fix:** Updated import and call to `OemBatteryGuideCatalog.findById(brandId)`.
10. `native/app/src/test/java/com/selfcarehero/nativeapp/ErrorHandlingHardeningTest.kt:15, 155`
    - **Defect:** Imported/instantiated nonexistent `PluginWorkspaceV2Engine(app.filesDir)` instead of `PluginWorkspaceV2Store(app.filesDir)`.
    - **Fix:** Updated import and instantiation to `PluginWorkspaceV2Store`.
11. `native/app/src/test/java/com/selfcarehero/nativeapp/PersonalDevelopmentEcosystemEngineTest.kt:201`
    - **Defect:** Called `.any` directly on nullable `AppState.learnedItems`.
    - **Fix:** Replaced with `complete.nextState.learnedItems.orEmpty().any`.
12. `native/app/src/test/java/com/selfcarehero/nativeapp/V4CapabilitiesEngineTest.kt:13, 120`
    - **Defect:** Imported/called filename `PinSecurityAndBackupEngine.migrateToLatest(...)` instead of object `BackupEngine.migrateToLatest(...)`.
    - **Fix:** Updated import and call to `BackupEngine`.
13. `native/app/src/test/java/com/selfcarehero/nativeapp/WholeLifeDomainEngineTest.kt:18, 382, 475-476`
    - **Defect (x3):** Referenced `PinSecurityAndBackupEngine.migrateToLatest(...)` instead of `BackupEngine.migrateToLatest(...)`, and constructed `MoneyVenture` with `modelType = MoneyVentureModelKind.AI_PRODUCT.id, status = MoneyVentureStatus.VALIDATING.id` instead of `modelKind = MoneyVentureModelKind.AI_PRODUCT_STARTUP, status = MoneyVentureStatus.VALIDATING`.
    - **Fix:** Updated import/call to `BackupEngine` and corrected `MoneyVenture` enum arguments.

---

## 3. Contracts Re-Checked & Confirmed Clean in Current Workspace
- `package.json` & `bun.lock`: `@tailwindcss/vite` matches in `devDependencies` (`^4.3.5`); frozen install passes with Bun `1.4.5`. (Note: an unused `package-lock.json` remains on disk at root; unreferenced by `.github/`, `scripts/`, or `package.json`, left untouched to avoid unrequested deletion.)
- `SettingsScreen.kt:3`: `import android.graphics.Bitmap` is already present.
- `PersonalDevelopmentAssessmentEngine.kt:9, 75` & `PersonalDevelopmentPracticeViews.kt:633, 635`: `whatWasMissing` matches `LearningStructuredFeedback`.
- `MoneyPillarPracticeViews.kt:134, 149`: `pb.tagline` matches `MoneyBusinessModelPlaybook.tagline` (`MoneyPillarCurriculumCatalog.kt:60`).
- `LearnWorkspaceEngine.kt:434`: `it.lastUpdatedAtMs` is on `LearningScenarioProgress` (`Models.kt:2294`), which does define `lastUpdatedAtMs`.
- `PersonalDevelopmentEcosystemEngine.kt:706, 763`: `lastUpdatedAtMs` is on `LearningScenarioProgress` (valid).
- `SanctuaryViewModelMoney.kt:419, 788`: `res.updatedState` (`MoneyWipTransitionResult.Allowed`) and `outcome.updatedState` (`MoneyExerciseOutcome`) match declarations in `MoneyPillarEngine.kt:123, 132`.
- `SanctuaryViewModelPersonalDev.kt`: uses `LearningCascadeResult` (`PersonalDevelopmentEcosystemEngine.kt:119`), matching `.accepted` and `.nextState`.
- `DirectAiProviderKind`: all 8 enum entries present in `AiContextGraphBuilder.kt`.
- `AppState.clxLibrary`: all current call sites use safe access (`?.` / `ClxLearningEngine.sanitizeLibrary(...)`).

---

## 4. Known Blockers & Unverified Areas
- **No local JDK 17 / Android SDK / `kotlinc` / `gradle` / `adb` / KVM:** Therefore, real Kotlin typechecking across all 300+ `.kt` files (including Compose compiler plugin checks and any subtle overload/inference errors outside the scanned contract patterns) could **not** execute locally. Push to GitHub to run `Repository Checks`, `Native Android APK`, and `Cairn Android Emulator QA Lab` before treating the Android build baseline as fully `VERIFIED`.
- **No `.git` metadata locally:** Cannot report a live git commit SHA or branch name, or push commits from this environment.
- **Note on `InsightsScreen.kt:803`:** `CompetenceRhythmEngine.computeWeeklyRhythm(appState, today)` still compiles cleanly using the default `emptyMap()` for `journalMetadataById`. Passing `_journalCompanionStore.value.metadataById` from UI state can be evaluated in a future feature/UX phase if desired.

---

## 5. Active Phase Completed: Prompt 1 — Whole-repository UX architecture and complete screen inventory
- **Date:** 2026-12-23
- **Scope respected:** Architecture, UX audit, screen inventory, and design principles documentation only. **No UI code changes** and **no protected invariants touched**.
- **Deliverables Created (`docs/design/`):**
  1. `docs/design/CAIRN_INFORMATION_ARCHITECTURE.md` — 5-destination route tree, utility route rules, canonical data ownership map, shell chrome contract, 24-item system-gate/overlay hierarchy, and alignment roadmap.
  2. `docs/design/CAIRN_UX_AUDIT.md` — 14 evidence-based findings (`UX-001` through `UX-014`), including 5 **High** issues (`UX-001` narrow header width, `UX-002` `GrowthHub` owner drift, `UX-005` Search legacy `GROWTH/*` detours & Web Recall split, `UX-006` triple stacked header chrome, `UX-007` oversized monolithic screens). Also confirmed **`0` files** in `ui/screens/` & `ui/components/` contain raw `Color(0x...)` or `FontWeight.Black`.
  3. `docs/design/CAIRN_SCREEN_COVERAGE_MATRIX.md` — **100% live-source coverage**: `16/16` Native `SanctuaryRoute`, `14/14` Native `GrowthHub`, `21` workspace sub-sections (`Plan` 5, `Learn` 4, `Vault` 6, `You` 6) + `3` `TimeBlockingMode`s + `4` `MoneyWorkspaceNavigation` sections, `24` Native gates/overlays/modals/dialogs, `17/17` Web `VALID_ROUTES`, `13/13` Web `GROWTH_HUB_OWNERS`, and `8` Web lazy modals.
  4. `docs/design/CAIRN_DESIGN_PRINCIPLES.md` — Ratified hybrid **Editorial Calm** design language uniting *Editorial Calm*, *Canopy*, *Signal*, *Focus System*, *Nocturne*, and *Monastic Minimal*, with explicit trade-off resolutions, 10 non-negotiable interaction/accessibility rules, and breakpoint targets.
- **Verification Status:**
  - Static enum/route coverage & Markdown link verification: see final Prompt 1 handoff report.
  - Android runtime/emulator rendering, TalkBack, and `1.3x`–`1.5x` font-scale screenshots: **`BLOCKED`** (no JDK 17 / Android SDK / `adb` / KVM in this container).

---

## 6. Active Phase Completed: Prompt 2 — Build the hybrid design system and shared app shell
- **Date:** 2026-12-23
- **Scope respected:** Extended existing single token system (`Color.kt`, `ThemePresets.kt`, `src/index.css`), canonical primitives (`CairnDesignKit.kt`, `DesignPrimitives.tsx`), and shared shell (`AppShellChrome.kt`, workspace context rows, `src/App.tsx`, `src/views/YouView.tsx`) plus internal-only Compose preview gallery and contrast/contract tests. **No business logic, state ownership, database schema, or feature routing changed** (`UX-002`, `UX-003`, `UX-004`, `UX-005` remain queued for Prompt 3).
- **Files Created / Updated:**
  - Native Theme & Tokens: `Color.kt`, `ThemePresets.kt` (added `info`, `infoSoft`, `focus`, `selection`, `selectionSoft`, `canopy`, `canopySoft` semantic tokens; fixed **dark-mode `colorScheme.onError` WCAG contrast bug** by switching `InkEmberLightOnPrimary` -> `style.onPrimary`).
  - Native Canonical Primitives: `CairnDesignKit.kt` (added `loading` state to `CairnPrimaryButton`; added `CairnTextButton`, `CairnDestructiveButton`, `CairnIconButton`, `CairnTextField`, `CairnMetadataRow`, `CairnStatusBanner`, `CairnResourceRow`, `CairnActionPanel`; zero raw `Color(0x...)` or `FontWeight.Black`).
  - Native Shell & Chrome (`UX-001`, `UX-006`): `AppShellChrome.kt` (`BoxWithConstraints` keeps 3 compact `48dp` header buttons on `< 380dp` while keeping all 5 on `>= 380dp` for existing androidTest compatibility; added `Alarms & Reminders` row in `SanctuaryMoreMenuSheet`; tightened search bar vertical spacing); removed redundant duplicate `titleLarge` headings in `PlanHubScreen.kt`, `LearnHubScreen.kt`, `VaultHubScreen.kt`, `YouHubScreen.kt`.
  - Native Internal-Only Gallery: `ui/design/CairnDesignGallery.kt` (`@Preview` fixtures for light/dark, `360dp`/`840dp`, long text, `1.5x` font scale; not wired into `MainActivity.kt`).
  - Native Tests: `CairnDesignSystemContractTest.kt` (light/dark WCAG AA contrast including dark `onError`, `48dp` targets, canonical API presence, zero raw colors).
  - Web Tokens & Primitives: `src/index.css` (added matching `--info`, `--info-soft`, `--focus`, `--selection`, `--selection-soft`, `--canopy`, `--canopy-soft` tokens; wired `:focus-visible` to `var(--focus)`), `src/components/DesignPrimitives.tsx`.
  - Web Shell & Audited Fixes: `src/views/YouView.tsx` (`UX-008`: migrated Profile to `CairnTextField`, multi-line `CairnTextArea`, `CairnButton`), `src/App.tsx` (`UX-009`: concise `"Money"` label on `< sm` header; `UX-012`: bumped mobile bottom nav to `min-h-[48px]`).
  - Web Tests: `src/engines/designSystem.test.ts` (4/4 passing: semantic token parity, light/dark WCAG AA contrast, `48px` target & `focus-visible` wiring).
- **Verification Status:**
  - `compile_applet` (`vite build`): **PASS**
  - `lint_applet` (`tsc --noEmit`): **PASS**
  - `npx --yes tsx --test src/engines/designSystem.test.ts`: **PASS** (`4/4`)
  - `python3 native/scripts/check_kotlin_syntax.py native/app/src`: **PASS** (`368` files, `0` traps)
  - `python3 native/scripts/check_static_quality.py`: **PASS** (`233` main, `122` unit, `13` androidTest, `0` violations)
  - `python3 scripts/quality/validate-test-inventory.py`: **PASS** (`122` unit files / `1,218 @Test`, `13` androidTest files / `87 @Test`, `21` TS test files / `118` cases)
  - Live Web Playwright verification (`1440×900` light `You -> Profile`, `1440×900` dark `Today`, `360×780` mobile `Money`): **PASS** (`0` console errors; `Core Direction Statement` wraps cleanly; mobile header displays untruncated `"Money"`; mobile bottom nav buttons are `>= 48px`; zero horizontal overflow).
  - Android Gradle `:app:compileDebugKotlin`, `:app:testDebugUnitTest`, `:app:lintDebug`, Compose preview rendering, and API 35/34/26 emulator checks: **`BLOCKED`** (no JDK 17 / Android SDK / `adb` / KVM in this container).

---

## 7. Active Phase Completed: Prompt 3 — Redesign the five primary workspaces: Today, Plan, Learn, Vault, You
- **Date:** 2026-12-23
- **Scope respected:** Five primary workspaces + routing/search parity alignment across Web and Native using the Prompt 2 Editorial Calm primitives. Zero duplicate stores, zero mock dashboards, zero protected invariants touched.
- **Files Changed & Key Fixes:**
  - **Routing & Search Parity (`UX-002`, `UX-003`, `UX-005`):**
    - `src/engines/navigationParityEngine.ts`: Fixed silent `if / else if` bug where passing `section` + `hub` dropped `learnResourceMode` (`recall` / `explorations` / `books`) and `youBodyMode` (`body` / `virtues`); aligned `urge` `navGroup` to `'today'` (matching Native `Phase2NavigationAndHomeTest.kt:51`).
    - `src/engines/commandPaletteEngine.ts`: Fixed `hub-recall` to route to `learn` / `resources` / `hub: 'recall'` (`"Feynman Recall (Learn)"`) and updated `nav-urge` title to `"(Today)"`.
    - `src/engines/__tests__/navigationParityEngine.test.ts` & `src/engines/__tests__/commandPaletteEngine.test.ts`: Added regression assertions for `section` + `hub` sub-mode preservation, `urge` -> `'today'`, and `hub-recall` -> `learn`.
    - Native `MainActivity.kt` `GlobalSearchOverlay`: Intentionally preserved item-level `GROWTH/*` deep-link routes so `selectClxPackage` / `selectWholeLifeDomain` keep opening exact target items (documented in `CAIRN_SCREEN_COVERAGE_MATRIX.md`).
  - **Native Workspaces (`PlanHubScreen.kt`, `LearnHubScreen.kt`, `VaultHubScreen.kt`, `YouHubScreen.kt`):**
    - Replaced wrapping `FlowRow` top section chip strips with single-row horizontally scrollable `LazyRow` tab strips using stable `key = { it.id }` (`48dp` targets, zero multi-line wrapping on `360dp` / `1.5x` font scale).
    - Upgraded bare loading spinners and error cards to `CairnStatusBanner(LOADING / DANGER)` with actionable `Retry Load` recovery wired to existing `viewModel.retryLoadState()`.
    - Cleaned up unused `ExperimentalLayoutApi`, `FlowRow`, `CircularProgressIndicator`, and `CairnCard` imports.
  - **Web Workspaces (`PlanView.tsx`, `LearnView.tsx`, `VaultView.tsx`, `YouView.tsx`):**
    - `PlanView.tsx`: Added derived read-only `1 · Goals → 2 · Milestones → 3 · Unscheduled → 4 · Time Blocks` relationship strip, actionable `CairnEmptyState` cards, singular/plural grammar fix (`1 cycle`), and non-truncating horizon input placeholder.
    - `LearnView.tsx`: Added honest `CairnEmptyState` when no active `.clx`/domain/book/video is in progress and styled `MONEY_NON_ADVISORY_NOTICE` with `CairnStatusBanner(tone="info")`.
    - `VaultView.tsx`: Renamed misleading `"Recall & Records"` tab to `"Life Records"`, added `"Practice Recall in Learn →"` button (while keeping saved recall history accessible below), replaced raw storage disclaimer with `CairnStatusBanner(tone="info")`, replaced raw filter `<input>` with `CairnSearchField`, and fixed singular/plural count labels (`1 entry`).
    - `YouView.tsx`: Upgraded pace summary to `CairnMetadataRow` with tabular numerals and clarified separation of Personal Development, Money & Ventures, and App Configuration.
- **Verification Status:**
  - `compile_applet` (`vite build`): **PASS**
  - `lint_applet` (`tsc --noEmit`): **PASS**
  - `npm test` (full Web suite): **PASS** (`118/118`, `0` failed, `0` skipped)
  - `python3 native/scripts/check_kotlin_syntax.py native/app/src`: **PASS** (`368` files, `0` traps)
  - `python3 native/scripts/check_static_quality.py`: **PASS** (`233` main, `122` unit, `13` androidTest, `0` violations)
  - `python3 scripts/quality/validate-test-inventory.py`: **PASS** (`122` unit files / `1,218 @Test`, `13` androidTest files / `87 @Test`, `21` TS test files / `118` cases)
  - Live Web Playwright verification (`1440×900` Plan, Learn Finance, Vault Life Records, Vault -> Learn Recall click-through `#/learn?section=resources&resMode=recall`, `#/urge` -> `Today` nav highlight, `360×800` mobile You & Plan): **PASS** (`0` console errors, `0` warnings, `0` horizontal overflow).
  - Android Gradle `:app:compileDebugKotlin`, `:app:testDebugUnitTest`, `:app:lintDebug`, Compose preview rendering, and API 35/34/26 emulator checks: **`BLOCKED`** (no JDK 17 / Android SDK / `adb` / KVM in this container).

---

## 8. Active Phase Completed: Prompt 4 — Reorganize Growth, all 14 Growth hubs, Money, and Time Blocking
- **Date:** 2026-12-23
- **Scope respected:** Compact Growth directory with complete 14/14 Native & 13/13 Web hub ownership metadata, Money workspace tab-bar refinement (preserving all real Money models and validation), and Time Blocking ownership bridge to `Plan` (preserving full execution depth and zero duplicate stores). **No protected invariants touched.**
- **Files Changed & Key Improvements:**
  - **Growth Directory & Ownership (`TodayNavigationEngine.kt`, `GrowthNavigationHeader.kt`, `GrowthView.tsx`):**
    - `TodayNavigationEngine.kt`: Added explicit, strictly distinct `sectionHint` values for all 14 Native `GrowthHub` entries (previously `studio`, `lab`, `compounding`, `library`, and `exploration` fell back to generic hints).
    - `GrowthNavigationHeader.kt`: Added hub purpose (`hubMeta.subtitle`, `maxLines = 2`) under `owner · sectionHint`; renamed `"Quick tools"` to `"Related tools"` and converted its wrapping `FlowRow` to a single-row horizontally scrollable `LazyRow` (`key = { it.first }`) while keeping `"All 14 areas"` collapsed by default.
    - `src/views/GrowthView.tsx`: Raised `"Open in {ownerSpec.ownerLabel}"` and `"All 13 areas"` buttons from `min-h-[36px]` to `min-h-[44px]`.
  - **Money Workspace (`MoneyPillarScreen.kt`, `MoneyView.tsx`):**
    - `MoneyPillarScreen.kt`: Removed `@OptIn(ExperimentalLayoutApi::class)` from `MoneyPillarWorkspaceOverlay` and converted the wrapping secondary subsection `FlowRow` switcher into a single-row `LazyRow` with stable keys (`key = { it.first }`).
    - `src/views/MoneyView.tsx`: Fixed the double-active indicator spotted in Prompt 2 by removing the redundant nested terracotta underline inside the dark active primary tab; raised primary 4-tab buttons to `min-h-[48px]` and both `ledger` and `secondaryTabs` buttons to `min-h-[44px] sm:min-h-[40px]`.
  - **Time Blocking (`TimeBlockingScreen.kt`, `TimeBlockingView.tsx`, `src/App.tsx`):**
    - `TimeBlockingScreen.kt`: Added compact `item(key = "timeblocking_owner_bar")` row displaying `"Execution view · Owned by Plan"` with a `CairnTextButton("Open Plan")` routing to `SanctuaryRoute.PLAN`.
    - `src/views/TimeBlockingView.tsx` & `src/App.tsx`: Added optional `onOpenPlan?: () => void` prop wired to `navigateTo('plan')`, added quiet `"← Plan"` button (`min-h-[40px]`) beside Preferences (`h-10 w-10`) on `>= sm`, and bumped Undo button to `min-h-[44px]`.
  - **Contract Tests (`TodayAndNavigationParityTest.kt`, `src/engines/__tests__/navigationParityEngine.test.ts`):**
    - Native: Asserted non-blank `resolveGrowthHubMeta(hubId).subtitle` and strictly distinct non-blank `ownerAction.sectionHint` across all 14 `GrowthHub` IDs (preserving all existing owner/back assertions).
    - Web: Asserted non-empty `label`, `ownerLabel`, and strictly distinct `sectionHint` across all 13 `GROWTH_HUB_OWNERS`, plus confirmed `resolveBackFallback` on `timeblocking` returns `plan`.
- **Verification Status:**
  - `compile_applet` (`vite build`): **PASS**
  - `lint_applet` (`tsc --noEmit`): **PASS**
  - `npm test` (full Web suite): **PASS** (`118/118`, `0` failed, `0` skipped)
  - `python3 native/scripts/check_kotlin_syntax.py native/app/src`: **PASS** (`368` files, `0` traps)
  - `python3 native/scripts/check_static_quality.py`: **PASS** (`233` main, `122` unit, `13` androidTest, `0` violations)
  - `python3 scripts/quality/validate-test-inventory.py`: **PASS** (`122` unit files / `1,218 @Test`, `13` androidTest files / `87 @Test`, `21` TS test files / `118` cases)
  - Live Web Playwright verification (`#/money` `360×800` & `1440×900` + `Ledger`/`Ventures` sub-tabs `h: 44`, `#/timeblocking` `1440×900` & `360×800` + `"← Plan"` click -> `#/plan`, `#/growth?hub=studio` -> `Plan Workspace`): **PASS** (`0` console errors, `0` warnings, `0` horizontal overflow, single clean active state on Money primary tabs, `48px` primary tabs & mobile bottom nav).
  - Android Gradle `:app:compileDebugKotlin`, `:app:testDebugUnitTest`, `:app:lintDebug`, Compose preview rendering, and API 35/34/26 emulator checks: **`BLOCKED`** (no JDK 17 / Android SDK / `adb` / KVM in this container).

---

## 9. Active Phase Completed: Prompt 5 — Redesign supporting routes, modal flows, and web companion parity
- **Date:** 2026-12-23
- **Scope respected:** Hardened every supporting route and critical modal across Native & Web for honest state disclosure, form validation, destructive-action confirmations, privacy hygiene, `Escape`/Back dismissal, and `44px` mobile touch targets. **No protected invariants touched.**
- **Files Changed & Key Fixes:**
  - **Native Privacy & Overlay Orchestration (`UX-010`, `UX-011`):**
    - `InsightsScreen.kt`: Collected `viewModel.journalRecords` and passed derived `journalMetadataById` into `CompetenceRhythmEngine.computeWeeklyRhythm(appState, today, journalMetadataById)` so soft-deleted journal entries are excluded from weekly rhythm counts.
    - `MainActivity.kt`: Dismissed `showActionSheet` inside `navigateTo()`, `handleBack()`, and added `showActionSheet` to `BackHandler(enabled = ...)` so the Speed Dial sheet can never linger behind route changes or eat back presses.
  - **Web Supporting Routes (`InsightsReflectSettings.tsx`, `AiHubView.tsx`):**
    - `InsightsView`: Removed fabricated `4.0` average mood fallback (shows `"No mood entries yet"` when empty); routed `"Journal"` button explicitly via `onNavigate('reflect')` to keep `Reflect` and `Insights` distinct; bumped sub-tabs to `min-h-[44px] sm:min-h-[40px]`.
    - `UrgeView`: Added inline confirmation (`Confirm Reset` / `Cancel`) before resetting an anti-goal streak, inline validation error for blank boundary titles, and `min-h-[44px] sm:min-h-[40px]` controls.
    - `RemindersView`: Replaced fabricated `"Samsung Galaxy M31s Alarm Checklist — PASS"` rows with an honest `CairnStatusBanner(tone="info")` and state matrix distinguishing `Scheduled State (localStorage preview)` vs `Android only` / `Unavailable in browser` for permissions, OEM battery exemptions, sound delivery, and boot recovery.
    - `SettingsView`: Added inline validation/save feedback on Profile, removed hardcoded `"Galaxy M31s"` text, and updated Data & Privacy copy to accurately describe browser `localStorage` + plain JSON vs Android Keystore encryption.
    - `PluginsView`: Added `"Browser Sandbox · Local Only"` `CairnStatusBanner`, blank-name validation, disabled `Run Routine` state when paused (`"Paused — enable this plugin to run"`), and `min-h-[44px] sm:min-h-[40px]` controls.
    - `AiHubView`: Added explicit `Mode: Offline only` / `Pending` / `Executed` / `Denied` state pills right under the header (never implying a cloud API is connected) and raised 6-tab buttons to `min-h-[44px] sm:min-h-[40px]`.
  - **Web Modals (`src/components/NativeModals.tsx`):**
    - `BackupHubModal`: Added two-step confirmation (`Replace all browser data with sample seed?`) before `resetDemoState()`, empty-draft validation before `importBackupJson()`, and honest plain-JSON export toast (`unencrypted`). Confirmed all Web dialogs already bind `useDialogEscape` (`Escape` key).
  - **Regression Tests:**
    - `CompetenceRhythmEngineTest.kt`: Added `weeklyRhythmExcludesSoftDeletedJournalEntriesWhenMetadataProvided`.
    - `src/engines/__tests__/navigationParityEngine.test.ts`: Verified `reflect` (`vault?section=journal`) and `insights` (`you?section=insights`) stay distinct, plus `ai_hub`/`reminders`/`settings`/`plugins`/`plugin_editor`/`plugin_detail` report `isChildRoute: true` with honest parent back-fallback.
- **Verification Status:**
  - `compile_applet` (`vite build`): **PASS**
  - `lint_applet` (`tsc --noEmit`): **PASS** *(fixed initial `CairnStatusBanner` `detail` -> `message` prop mismatch caught by `tsc`)*
  - `npm test` (full Web suite): **PASS** (`118/118`, `0` failed, `0` skipped)
  - `python3 native/scripts/check_kotlin_syntax.py native/app/src`: **PASS** (`368` files, `0` traps)
  - `python3 native/scripts/check_static_quality.py`: **PASS** (`233` main, `122` unit, `13` androidTest, `0` violations)
  - `python3 scripts/quality/validate-test-inventory.py`: **PASS** (`122` unit files / `1,219 @Test`, `13` androidTest files / `87 @Test`, `21` TS test files / `118` cases)
  - Live Web Playwright verification (`#/reminders` Reliability, `#/ai_hub` `360×800`, `#/plugins` validation, `#/urge` `360×800` reset confirm, `#/settings` -> Backup Hub `Reset Seed` confirm + `Escape` close, `#/reflect` vs `#/insights`): **PASS** (`0` console errors, `0` warnings, `0` horizontal overflow, `0` fake `PASS`/`M31s` badges).
  - Android Gradle `:app:compileDebugKotlin`, `:app:testDebugUnitTest`, `:app:lintDebug`, Compose preview rendering, and API 35/34/26 emulator checks: **`BLOCKED`** (no JDK 17 / Android SDK / `adb` / KVM in this container).

---

## 10. Prompt 6 Completed — Canonical Curated-Resource & Research-Pack Model
- **Status:** Web build, lint, `128/128` unit tests, Kotlin syntax/static quality checks, and test inventory validation **PASSED**; local Android Gradle/unit/emulator execution **`BLOCKED`** (no JDK 17 / Android SDK / `adb` / KVM).
- **Files Created / Updated:**
  - `/docs/product/CURATED_RESOURCES_DATA_OWNERSHIP.md` — Canonical store vs read-only legacy projection ownership map, zero-fabrication rules, and privacy boundaries.
  - `/src/types.ts` — Added optional `AppState.curatedLibrary?: CuratedLibraryState` (`v` stays `23`) plus extensible `CuratedResourceKind`, `CuratedResourceRecord`, `ResearchPack`, `ResearchPackReference`, `ResearchClaim`, `ResearchSynthesis`, and `CuratedMergeUndoRecord` types.
  - `/src/engines/curatedResourceEngine.ts` — Pure TS engine for extensible kind normalization (preserving unknown custom types verbatim), strict `http`/`https` canonical URL normalization, DOI/ISBN (incl. `ISBN-10`/`ISBN-13`)/arXiv normalizers, duplicate candidate matching, resource & research-pack validation, zero-fabrication `plain`/`apa_like`/`bibtex` citations, lossless merge/undo, archive/soft-delete/restore, read-only `projectExistingLibraryResources` aligned with exact Web `AppState` fields (`bookResources`, `videoResources`, `clxLibrary.progressByPackage`, `explorationItems`), and `sanitizeCuratedLibraryState`.
  - `/src/engines/stateSanitizer.ts` — Wired `sanitizeCuratedLibraryState` into `sanitizeImportedSnapshot` while leaving legacy snapshots without `curatedLibrary` as `undefined`.
  - `/native/app/src/main/java/com/selfcarehero/nativeapp/domain/Models.kt` — Added optional `val curatedLibrary: CuratedLibraryState? = null` to `AppState` (Room schema stays `v5`, `AppState.v` stays `23`).
  - `/native/app/src/main/java/com/selfcarehero/nativeapp/domain/CuratedResourceModels.kt` — `@Serializable` Kotlin models and `CuratedResourceKinds` constants preserving unknown custom kinds verbatim.
  - `/native/app/src/main/java/com/selfcarehero/nativeapp/domain/CuratedResourceEngine.kt` — Pure Kotlin engine mirroring Web behavior, reusing `SafeExternalLinkPolicy.normalizeSafeHttpUrl`, projecting `bookResources`, `videoResources`, `courses`, `clxLibrary`, and `explorationItems.savedResources` read-only with zero duplication.
  - `/src/engines/__tests__/curatedResourceEngine.test.ts` — `10` new `node:test` cases covering URL/DOI/ISBN/arXiv normalization, unknown kinds, honest citations, duplicates, validation, lossless merge/undo, soft-delete/restore, read-only seed projection, prototype-pollution stripping, and legacy backup round-trip.
  - `/native/app/src/test/java/com/selfcarehero/nativeapp/CuratedResourceEngineTest.kt` — `7` new JUnit 4 `@Test` cases mirroring the Kotlin domain contract and `kotlinx.serialization` legacy fixture migration.
- **Root-Cause Defect Caught & Fixed During Prompt 6:**
  - `normalizeIsbn` initially failed on `ISBN-13:` / `ISBN-10:` prefixed strings because the regex only stripped `isbn[:\s-]*`. Fixed in both Web (`curatedResourceEngine.ts`) and Native (`CuratedResourceEngine.kt`) to strip optional `ISBN-10` / `ISBN-13` prefixes before digit validation.
- **Protected Invariants Verified Untouched:** Room schema `v5`, `AppState.v = 23`, `io.github.mobinis.cairn`, encryption/Keystore/PIN codec, Direct Boot alarms, and `AndroidManifest.xml`.
- **Verification Results:**
  - `compile_applet` (`vite build`): **PASS**
  - `lint_applet` (`tsc --noEmit`): **PASS**
  - `npm test` (full Web suite): **PASS** (`128/128`, `0` fail, `0` skipped, `22` TS test files)
  - `python3 native/scripts/check_kotlin_syntax.py native/app/src`: **PASS** (`371` files, `0` traps)
  - `python3 native/scripts/check_static_quality.py`: **PASS** (`235` main, `123` unit, `13` androidTest, `0` violations)
  - `python3 scripts/quality/validate-test-inventory.py`: **PASS** (`123` unit files / `1,226 @Test`, `13` androidTest files / `87 @Test`, `22` TS test files / `128` cases)
  - Android Gradle `:app:compileDebugKotlin`, `:app:testDebugUnitTest`, `:app:lintDebug`, and emulator checks: **`BLOCKED`** (no JDK 17 / Android SDK / `adb` / KVM in this container).

---

## 11. Prompt 7 Completed — Universal Resource Capture, Bulk Import & Android Share Integration
- **Status:** Web build, TypeScript typecheck, `135/135` Web unit tests, live Playwright desktop/mobile browser verification (`0` console errors, `0` horizontal overflow at `360×844` and `320×800`), Kotlin syntax/static quality checks, and test inventory validation **PASSED**; local Android Gradle/JVM/Lint/emulator execution **`BLOCKED`** (no JDK 17 / Android SDK / `adb` / KVM).
- **Files Created / Updated:**
  - **Web Engines & Tests:**
    - `/src/engines/curatedPdfInspector.ts` — Pure client-side PDF header/size check (`10 MB` cap), `/Info`/XMP metadata parser, and bounded `FlateDecode` / uncompressed `BT..ET` text extractor with honest status reporting (`full_text`, `partial_text`, `metadata_only`, `encrypted_or_unsupported`, `invalid_pdf`).
    - `/src/engines/curatedResourceImportEngine.ts` — SSRF-safe URL checker, opt-in bounded (`5s`, `256 KB`) metadata lookup (`tryFetchSafeUrlMetadata`), `stageUrlInput`, `stageMultiUrlLines`, `stageCsvImport`, `stageBibtexImport`, `stageJsonResearchPack` (supporting top-level and nested `{ pack: ... }` wrappers), `stageMarkdownResearchPack` (including `## Research Question` subheading capture, numbered `1. [Title](url)` and `[1]` key resolution, and unresolved claim review flags), `stagePdfFileImport`, `stageTextFileImport`, and idempotent `commitStagedImport` (`add_new` / `skip_duplicate` / `merge_into_existing`, `resources_only` / `new_pack` / `existing_pack`).
    - `/src/engines/__tests__/curatedResourceImportEngine.test.ts` — `7` `node:test` cases covering SSRF blocking, multi-URL partial isolation + dedupe, CSV/BibTeX staging, Markdown claim citation resolution + review flagging, JSON nested/top-level pack idempotent commit, PDF inspection (valid + encrypted + invalid), and text file import.
  - **Web UI & Search:**
    - `/src/store/AppStore.tsx` — Added `commitCuratedImport`, `archiveCuratedResource`, `softDeleteCuratedResource`, and `restoreDeletedCuratedResource` wired into canonical `AppState.curatedLibrary` (`AppState.v` stays `23`).
    - `/src/engines/commandPaletteEngine.ts`, `/src/components/CommandPalette.tsx`, `/src/components/NativeModals.tsx` — Indexed captured resources & Research Packs in Global Search; added `Add / Import Resource or Research Pack` action and Quick Capture shortcut.
    - `/src/components/ResearchPackCard.tsx`, `/src/components/ResourceCaptureModal.tsx` — Interactive universal capture/bulk-import modal (Single URL, Multi-URL batch, Bulk Pack auto-detect/MD/JSON/CSV/BibTeX, Files/PDF) with staged duplicate/error isolation and expandable Research Pack citation (`Plain` / `APA` / `BibTeX`) + claim evidence review cards.
    - `/src/views/VaultView.tsx`, `/src/views/LearnView.tsx`, `/src/App.tsx` — Shared canonical library surface across `Vault -> Saved Resources` and `Learn -> Books & Pilots` (archive, soft-delete/restore, and Pack inspection without duplicating legacy books/courses).
  - **Native Domain, Security & ViewModel:**
    - `/native/app/src/main/java/com/selfcarehero/nativeapp/domain/CuratedNetworkSafety.kt` — Strict HTTP/HTTPS SSRF guard checking both IP literals and resolved `InetAddress` hops (blocking loopback, RFC1918, CGNAT `100.64.0.0/10`, link-local, ULA/IPv6 private, `.local`/`.internal`), manual redirect re-validation (`<= 3` hops), `5s` timeout, and `256 KB` body cap.
    - `/native/app/src/main/java/com/selfcarehero/nativeapp/domain/CuratedPdfInspector.kt` — Pure JVM bounded PDF metadata & text extractor mirroring Web honesty guarantees (`10 MB` cap, `24` stream limit, `512 KB` decompression limit).
    - `/native/app/src/main/java/com/selfcarehero/nativeapp/domain/CuratedResourceImportEngine.kt` — Pure Kotlin bulk import & idempotent commit engine mirroring TS behavior.
    - `/native/app/src/main/java/com/selfcarehero/nativeapp/data/ShareIntentResourceExtractor.kt` — Bounded `ACTION_SEND` & `ACTION_SEND_MULTIPLE` text/URL/JSON/Markdown/PDF extractor tolerating missing extras and `ContentResolver` failures with per-item error isolation.
    - `/native/app/src/main/java/com/selfcarehero/nativeapp/ui/SanctuaryViewModel.kt`, `SanctuaryViewModelCurated.kt`, `domain/GlobalSearchEngine.kt` — Staged import VM state (`stagedImportPreview`, `isFetchingUrlMetadata`, `pendingShareIntent`), Search indexing + `OPEN_RESOURCE_CAPTURE` / `OPEN_VAULT_RESOURCES` actions.
  - **Native Manifest, UI & Tests:**
    - `/native/app/src/main/AndroidManifest.xml` — Added `ACTION_SEND` (`text/plain`, `application/pdf`, `application/json`, `text/*`) and `ACTION_SEND_MULTIPLE` (`text/plain`, `application/pdf`, `text/*`) `<intent-filter>` entries on `.MainActivity` (`launchMode="singleTop"`). *MASVS-PLATFORM audit:* share payloads are staged into interactive review only after `isVaultAwaitingInitialHydration == false` and `!requiresAppLaunchPin`, with URI/scheme SSRF checks and `2 MB`/`10 MB` read ceilings before any persistence occurs; Room `v5`, PIN/biometric/Keystore encryption, and Direct Boot alarms untouched.
    - `/native/app/src/main/java/com/selfcarehero/nativeapp/ui/screens/UniversalResourceCaptureDialog.kt`, `VaultSectionViews.kt`, `VaultHubScreen.kt`, `LearnSectionViews.kt`, `LearnHubScreen.kt`, `GlobalModals.kt`, `MainActivity.kt`.
    - `/native/app/src/test/java/com/selfcarehero/nativeapp/CuratedResourceImportEngineTest.kt` (`7` `@Test`) and `/native/app/src/androidTest/java/com/selfcarehero/nativeapp/CairnShareAndResourceImportInstrumentationTest.kt` (`3` `@Test`).
- **Defects Caught & Fixed During Prompt 7 Verification:**
  - Empty `catch (_: Exception)` in `CuratedPdfInspector.kt` caught by `check_static_quality.py` -> fixed to track exception class cleanly.
  - Mobile horizontal overflow (`360px` viewport) in `VaultView.tsx` (`445px` scrollWidth) & `LearnView.tsx` (`504px` scrollWidth) caught during live Playwright mobile critique -> fixed flex wrapping (`flex-wrap`, `w-full min-w-0 sm:w-auto sm:shrink-0`), verified `360/360` and `320/320` zero-overflow in Round 2.
  - Markdown `## Research Question` multi-line subheading + `1. [Title](url)` numbered citation resolution + nested JSON `{ pack: ... }` unwrapping aligned across TS and Kotlin engines and tests; aligned `CuratedResourceImportEngineTest.kt` encrypted-PDF assertion (`encRes.ok == true`, `extractedText == ""`) with `CuratedPdfInspector` contract.
- **Verification Results:**
  - `compile_applet` (`vite build`): **PASS**
  - `lint_applet` (`tsc --noEmit`): **PASS**
  - `npm test` (full Web suite): **PASS** (`135/135`, `0` fail, `0` skipped across `23` TS test files)
  - Live Web Playwright verification (`1440×900` Vault/Learn/CommandPalette/QuickAdd/Multi-URL/Markdown Deep Research Pack + `360×844` & `320×800` mobile reflow): **PASS** (`0` console errors, `0` horizontal overflow)
  - `python3 native/scripts/check_kotlin_syntax.py native/app/src`: **PASS** (`379` files, `0` traps)
  - `python3 native/scripts/check_static_quality.py`: **PASS** (`241` main, `124` unit, `14` androidTest, `0` violations)
  - `python3 scripts/quality/validate-test-inventory.py`: **PASS** (`124` unit files / `1,233 @Test`, `14` androidTest files / `90 @Test`, `23` TS test files / `135` cases)
  - Android Gradle `:app:compileDebugKotlin`, `:app:testDebugUnitTest` (`CuratedResourceImportEngineTest`), `:app:lintDebug`, and emulator `androidTest` (`CairnShareAndResourceImportInstrumentationTest`): **`BLOCKED`** (no JDK 17 / Android SDK / `adb` / KVM in this container).

---

## 12. Prompt 8 Completed — Intelligent Classification, Evidence-Aware Routing & Cross-Linking
- **Status:** Web build, TypeScript typecheck, `149/149` Web unit tests, Kotlin syntax/static quality checks, and test inventory validation **PASSED**; local Android Gradle/JVM/Lint/emulator execution **`BLOCKED`** (no JDK 17 / Android SDK / `adb` / KVM).
- **Files Created / Updated:**
  - **Models & Sanitizers (Additive; `AppState.v = 23` and Room schema `v5` untouched):**
    - `/src/types.ts` & `/native/app/src/main/java/com/selfcarehero/nativeapp/domain/CuratedResourceModels.kt` — Added `ClassificationEvidence`, `ResourceClassificationState`, `ClassificationCorrectionRecord`, optional `classification` on `CuratedResourceRecord`, and optional `classificationCorrections` on `CuratedLibraryState`.
    - `/src/engines/curatedResourceEngine.ts` & `/native/app/src/main/java/com/selfcarehero/nativeapp/domain/CuratedResourceEngine.kt` — Updated `sanitizeCuratedLibraryState` / `sanitizeResource` to validate, clamp (`[0.0, 1.0]`), bound, and preserve classification state and correction history across import/export without breaking legacy snapshots.
  - **Pure Classification & Evidence-Aware Routing Engines:**
    - `/src/engines/curatedResourceClassifier.ts` & `/native/app/src/main/java/com/selfcarehero/nativeapp/domain/CuratedResourceClassifier.kt` — Deterministic classifier (`det_v1`) reusing real canonical taxonomies (16 Whole-Life Domains, 6 Personal Development Domains, 7 Money Tracks) plus conservative dynamic entity linking (`roadmapGoals`, `connectedGoals`, `courses`, `explorationItems`, `nodes`, `moneyPillar.ventures`). Confidence routing: High (`>= 0.78`) auto-applies only reversible domain/tags/link edges (`auto_applied`), Medium (`0.45..0.7799`) routes to `needs_review` without forcing `domainId`, Low (`< 0.45`) stays `unclassified`. Never auto-creates goals, tasks, assessments, or financial opportunities. Includes privacy-first `buildMinimalClassificationPayload` (omits `userNotes`/`highlights` unless opted in), strict `parseAndValidateAiClassificationResponse` (drops hallucinated IDs, deterministic fallback on malformed JSON), and pure user actions (`acceptClassificationSuggestion`, `rejectClassificationSuggestion`, `confirmUserClassification`, `unlinkEntityFromResource`, `markSourceAvailability`, `reclassifyPendingResources`).
  - **Import, Search, State & UI Wiring:**
    - `/src/engines/curatedResourceImportEngine.ts` & `/native/app/src/main/java/com/selfcarehero/nativeapp/domain/CuratedResourceImportEngine.kt` — Wired `applyAutoClassificationOnImport` into `commitStagedImport` (respecting saved user correction history).
    - `/src/engines/commandPaletteEngine.ts`, `/src/components/CommandPalette.tsx`, & `/native/app/src/main/java/com/selfcarehero/nativeapp/domain/GlobalSearchEngine.kt` — Indexed & surfaced domain, topic tags, provenance, linked entity labels, review status, and `broken_link` status.
    - `/src/store/AppStore.tsx` & `/native/app/src/main/java/com/selfcarehero/nativeapp/ui/SanctuaryViewModelCurated.kt` — Exposed `acceptCuratedClassification`, `rejectCuratedClassification`, `updateCuratedClassification`, `unlinkCuratedEntity`, `markCuratedSourceStatus`, and `reclassifyPendingCuratedResources`; passed full state context into `commitStagedImport`.
    - `/src/views/VaultView.tsx` & `/src/views/LearnView.tsx` — Added Review Queue filter chip, Reclassify Pending button, domain/confidence/broken-link badges, expandable "Why suggested" evidence drawer, Accept/Dismiss/Unlink/Broken Link controls, and shared canonical `curatedResources` cards in Learn (same resource ID, zero copies).
    - `/native/app/src/main/java/com/selfcarehero/nativeapp/ui/screens/UniversalResourceCaptureDialog.kt` & `VaultSectionViews.kt` — Enhanced `CuratedCapturedResourceCard` with domain/classification/broken-link badges, unlink chips, expandable "Why this was suggested" evidence section, Accept/Dismiss/Broken Link actions (`48dp` targets), and review-pending count + Reclassify Pending button.
  - **Regression Tests:**
    - `/src/engines/__tests__/curatedResourceClassifier.test.ts` — `14` `node:test` cases.
    - `/native/app/src/test/java/com/selfcarehero/nativeapp/CuratedResourceClassifierTest.kt` — `9` JUnit 4 `@Test` methods.
- **Defects Caught & Fixed During Verification:**
  - Two test-fixture mismatches in `curatedResourceClassifier.test.ts` (medium-confidence fixture scored `0.36` with one keyword instead of `0.56` with two, `RoadmapGoal` shape used `{ why, status, milestones }`, and `searchCommandItems` accepts a single object) -> fixed in both TS and Kotlin tests; re-ran clean.
- **Verification Results:**
  - `compile_applet` (`vite build`): **PASS**
  - `lint_applet` (`tsc --noEmit`): **PASS** (`0` errors)
  - `npm test` (full Web suite): **PASS** (`149/149`, `0` fail, `0` skipped across `24` TS test files)
  - `python3 native/scripts/check_kotlin_syntax.py native/app/src`: **PASS** (`381` files, `0` traps)
  - `python3 native/scripts/check_static_quality.py`: **PASS** (`242` main, `125` unit, `14` androidTest, `0` violations)
  - `python3 scripts/quality/validate-test-inventory.py`: **PASS** (`125` unit files / `1,242 @Test`, `14` androidTest files / `90 @Test`, `24` TS test files / `149` cases)
  - Android Gradle `:app:compileDebugKotlin`, `:app:testDebugUnitTest` (`CuratedResourceClassifierTest`), `:app:lintDebug`, and emulator checks: **`BLOCKED`** (no JDK 17 / Android SDK / `adb` / KVM in this container).
  - Live browser visual pass on Prompt 8 Vault/Learn UI additions: **`NOT_RUN`** in this resumed turn (web build/typecheck/tests passed).

---

## 13. Prompt 9 Completed — Research & Resource Experience inside Learn, Vault & Search
- **Status:** Web build, TypeScript typecheck, `155/155` Web unit tests, live Playwright desktop & mobile verification (`0` console errors, `0` warnings, `0` horizontal overflow), Kotlin syntax/static quality checks, and test inventory validation **PASSED**; local Android Gradle/JVM/Lint/emulator execution **`BLOCKED`** (no JDK 17 / Android SDK / `adb` / KVM).
- **Files Created / Updated:**
  - **Pure Discovery & Search Engines:**
    - `/src/engines/researchDiscoveryEngine.ts` & `/native/app/src/main/java/com/selfcarehero/nativeapp/domain/ResearchDiscoveryEngine.kt` — Pure filtering/grouping across canonical `curatedLibrary` (`Continue`, `Recent`, `Packs`, `Topics`, `Saved`, `Review`), `includePrivateNotes` privacy gate (`false` in Learn & Global Search, `true` in Vault), canonical `ResearchSourceRole` filtering, missing-metadata & broken-link flags.
    - `/src/engines/commandPaletteEngine.ts` & `/native/app/src/main/java/com/selfcarehero/nativeapp/domain/GlobalSearchEngine.kt` — Indexed title, author, source, URL, topics, tags, descriptions, pack names, claims, open questions, and linked entities without leaking `userNotes`; added contextual actions (`Open resource`, `Continue learning`, `Review classification`, `Open pack`).
  - **Web UI & State:**
    - `/src/components/ResearchDiscoveryPanel.tsx`, `/src/components/ResearchDetailModals.tsx` (`ResourceDetailModal`, `ResearchPackDetailModal`), `/src/components/ResearchPackCard.tsx`, `/src/components/CommandPalette.tsx`, `/src/views/LearnView.tsx`, `/src/views/VaultView.tsx`, `/src/store/AppStore.tsx`, `/src/App.tsx`.
    - Distinct visual blocks for **Source Text & File**, **Inferred Suggestion**, and **User Notes & Highlights (Private)** (hidden until clicked); honest missing-metadata banners; `Plain`/`APA`/`BibTeX` citation toggle; pack synthesis/claims/contradictory-flag/open-question views; compact collapsible filters in Learn and Command Palette; `flex-wrap` discovery tabs + concise placeholder for clean `360px` mobile display.
  - **Native Android UI & ViewModel:**
    - `/native/app/src/main/java/com/selfcarehero/nativeapp/ui/screens/ResearchDetailDialogs.kt`, `LearnSectionViews.kt`, `VaultSectionViews.kt`, `UniversalResourceCaptureDialog.kt`, `GlobalSearchOverlay.kt`, `SanctuaryViewModel.kt`, `SanctuaryViewModelCurated.kt`, `MainActivity.kt`.
    - Routed `OPEN_VAULT_RESOURCES` curated resource/pack hits directly to detail dialogs without clearing Global Search state; `48dp` interactive targets; zero raw colors or `FontWeight.Black`.
  - **Regression Tests:**
    - `/src/engines/__tests__/researchDiscoveryEngine.test.ts` (`6` `node:test` cases).
    - `/native/app/src/test/java/com/selfcarehero/nativeapp/ResearchDiscoveryEngineTest.kt` (`5` JUnit 4 `@Test` methods).
- **Defects Caught & Fixed During Prompt 9 Verification:**
  - Canonical `ResearchSourceRole` mismatch (`contradictory`/`background`/`example` -> `primary`/`secondary`/`review`/`opinion`/`documentation`/`data`) fixed in `ResearchDiscoveryPanel.tsx`, `CommandPalette.tsx`, `LearnSectionViews.kt`, and `researchDiscoveryEngine.test.ts`.
  - **Command Palette state wipe bug caught by live Playwright test:** `App.tsx` conditionally unmounted `CommandPaletteModal` when `paletteOpen` turned `false`, wiping `query`, `filtersOpen`, and `resourceFilters` when opening/closing a resource detail modal. Fixed by keeping `CommandPaletteModal` mounted after first open (`paletteMountedRef`), guarding `useMemo` with `if (!open) return []`, and adding a `Clear` query button; re-verified `preservedQuery === "Deliberate"` and `filtersExpanded === true`.
  - Mobile `360px` tab clipping in `ResearchDiscoveryPanel.tsx` -> switched tablist from `overflow-x-auto` to `flex-wrap` with tighter padding and shorter search placeholder.
- **Protected Invariants Verified Untouched:** Room schema `v5`, `AppState.v = 23`, `io.github.mobinis.cairn`, encryption/Keystore/PIN codec, Direct Boot alarms, `AndroidManifest.xml`, and `P3-DATA-01` files.
- **Verification Results:**
  - `compile_applet` (`vite build`): **PASS**
  - `lint_applet` (`tsc --noEmit`): **PASS** (`0` errors)
  - `npm test` (full Web suite): **PASS** (`155/155`, `0` fail, `0` skipped across `25` TS test files)
  - `python3 native/scripts/check_kotlin_syntax.py native/app/src`: **PASS** (`384` files, `0` traps)
  - `python3 native/scripts/check_static_quality.py`: **PASS** (`244` main, `126` unit, `14` androidTest, `0` violations)
  - `python3 scripts/quality/validate-test-inventory.py`: **PASS** (`126` unit files / `1,247 @Test`, `14` androidTest files / `90 @Test`, `25` TS test files / `155` cases)
  - Live Web Playwright verification (`1440×900` & `360×844` Learn discovery panel, real UI URL import + reload persistence, private note isolation in Learn & Command Palette vs Vault search, `ResourceDetailModal` Source/Inferred/Private blocks + `APA` citation, Command Palette filter & state preservation across modal inspect/dismiss): **PASS** (`0` console errors, `0` warnings, `0` horizontal overflow)
  - Android Gradle `:app:compileDebugKotlin`, `:app:testDebugUnitTest` (`ResearchDiscoveryEngineTest`), `:app:lintDebug`, and emulator checks: **`BLOCKED`** (no JDK 17 / Android SDK / `adb` / KVM in this container).

---

## 14. Prompt 10 Completed — Rebuild QA Lab Around Real Runtime Behavior
- **Status:** Web build, TypeScript typecheck, `158/158` Web unit tests, QA script self-tests, shell syntax checks, Kotlin syntax/static quality checks, and test inventory validation **PASSED**; local Android Gradle/JVM/Lint/emulator execution **`BLOCKED`** (no JDK 17 / Android SDK / `adb` / KVM).
- **Audit Report:** `/docs/quality/QA_LAB_AUDIT.md` (mechanism-by-mechanism audit, 6-layer verification architecture A–F, defects found, remediations applied, and explicit execution blockers).
- **Files Created / Updated:**
  - **Canonical Route & GrowthHub Contract Registry (Kotlin + Web TS):**
    - `/native/app/src/main/java/com/selfcarehero/nativeapp/domain/QaContractRegistry.kt` — 6 verification layers (`UNIT_DOMAIN`, `COMPOSE_ROBOLECTRIC`, `ANDROID_INSTRUMENTATION`, `MODEL_EXPLORATION`, `VISUAL_VERIFICATION`, `ON_DEVICE_SELF_INSPECTION`), finding classes (`APP_DEFECT`, `TEST_HARNESS_DEFECT`, `INFRA_FAILURE`, `INCONCLUSIVE`), canonical contracts for all **16 `SanctuaryRoute`s** and all **14 `GrowthHub`s**, `validateCompleteness(...)`, `classifyRunVerdict(...)` (returns `NOT_EXECUTED` when `executed == 0`), and `ON_DEVICE_LIMITATION_DISCLOSURE`.
    - `/src/engines/qaContractRegistry.ts` — Mirror 6-layer taxonomy, finding classes, `classifyRunVerdict(...)`, all **17 `WEB_ROUTE_CONTRACTS`**, **13 `WEB_GROWTH_HUB_CONTRACTS`**, and `validateWebContractCompleteness()`.
  - **Hardened Instrumentation Driver & Tests:**
    - `/native/app/src/androidTest/java/com/selfcarehero/nativeapp/testutil/CairnUiTestDriver.kt` — Added PIN-redacted `semanticsSnapshot`, `diagnoseMatcherFailure`, `requireTextVisible`, and `requireVerifyContract`, with failure-reason + semantics diagnostics on required clicks.
    - `/native/app/src/androidTest/java/com/selfcarehero/nativeapp/CairnAggressiveEmulatorChaosInstrumentationTest.kt` — Fixed silent-skip bug in `timeBlocking24hSquareGridSurvivesRapidTabAndDateStress()` (previously checked stale labels `"24h Blocks"`, `"Next day"`, `"Previous day"` inside `if (...isNotEmpty())` blocks); now strictly asserts `"Today"`, `"24h Grid"`, `"planned"`, `"Next date"`, and `"Previous date"`.
    - `/native/app/src/androidTest/java/com/selfcarehero/nativeapp/CairnWholeAppScreensAndSubTabsMatrixInstrumentationTest.kt` — Replaced `clickTextIfPresent(composeRule, "Low-Energy On")` restore path with strict `requireClickText`.
    - `/native/app/src/androidTest/java/com/selfcarehero/nativeapp/CairnEndToEndJourneysInstrumentationTest.kt` — Added `primaryRoutesSatisfyCanonicalContractsAndAdversarialDeepLinksFallBackSafely()` and `uiPersistedFixtureTagAndThemeSurviveColdRelaunchWithExactValues()` (external `am kill` remains in `run-aggressive-emulator-chaos.sh` so the instrumentation runner does not terminate itself).
  - **Hardened QA Scripts & CI Workflow:**
    - `/scripts/quality/verify_uiautomator_screen.py` — Expanded `ROUTE_EXPECTED_TOKENS` from 12 to all **16 `SanctuaryRoute`s** (added `plan`, `learn`, `vault`, `you`) and updated `--self-test`.
    - `/scripts/quality/run-aggressive-emulator-chaos.sh` — Expanded route sweep to all **16** routes, tracks APK install + route/hub coverage, emits `exploration-coverage.json` (also in EXIT trap), and fails non-zero when APK install or route/hub coverage is incomplete.
    - `/scripts/quality/generate-bug-report.py` — Added `infer_finding_class()` / `finding_class`, separate `passed`/`failed`/`skipped`/`blocked`/`not_run`/`inconclusive` counts, `--coverage-json`, `--require-route-coverage`, `--require-apk-installed`, `--static-only`, and `--run-label`; refuses `CLEAN` when APK not installed, coverage incomplete, or blocked/not_run/inconclusive > 0; expanded `--self-test`.
    - `/scripts/quality/sync-bugs-to-github-issues.js` & `sync-bugs-to-github-issues.test.js` — Blocks clean-streak credit when `blocked`/`not_run`/`inconclusive` > 0 and surfaces `finding_class` in issues and comments; added 2 regression tests.
    - `/.github/workflows/cairn-qa-emulator.yml` — Wired `--coverage-json`, `--require-route-coverage`, `--require-apk-installed`, and `--run-label` into the `emulator-app-exploration` Bug Radar step.
  - **Rebuilt On-Device QA Lab UI (Native Kotlin):**
    - `/native/app/src/main/java/com/selfcarehero/nativeapp/domain/SelfTestEngine.kt` — Added separate `skipped`/`blocked`/`notRun`/`inconclusive` and contract counts, `limitationsDisclosure`, `openFindings`, and `collectOpenFindings(state)` while preserving legacy 8-route tour compatibility for existing unit tests.
    - `/native/app/src/main/java/com/selfcarehero/nativeapp/ui/screens/SelfTestSection.kt` — Added `detailedCountsLine` and on-device limitation disclosure, expandable `OpenFindingsCard` (with `QaFindingClass` badge, evidence, repro), `QaLayersAndCoverageCard` (A–F layers), and toggleable `RouteAndHubContractCard` (16 routes / 14 hubs); relabeled legacy tour card honestly as `"LEGACY 8-ROUTE SMOKE TOUR"`. Removed unused `QaContractKind` / `QaScreenContract` imports.
  - **Unit Tests Added:**
    - `/native/app/src/test/java/com/selfcarehero/nativeapp/QaContractRegistryTest.kt` (`4` JUnit 4 `@Test` methods).
    - `/src/engines/__tests__/qaContractRegistry.test.ts` (`3` `node:test` cases).
- **Protected Invariants Verified Untouched:** Room schema `v5`, `AppState.v = 23`, `io.github.mobinis.cairn`, encryption/Keystore/PIN codec, Direct Boot alarms, `AndroidManifest.xml`, and `P3-DATA-01` files.
- **Verification Results:**
  - `compile_applet` (`vite build`): **PASS**
  - `lint_applet` (`tsc --noEmit`): **PASS** (`0` errors)
  - `npm test` (full Web suite): **PASS** (`158/158`, `0` fail, `0` skipped across `26` TS test files)
  - `python3 scripts/quality/generate-bug-report.py --self-test`: **PASS**
  - `python3 scripts/quality/verify_uiautomator_screen.py --self-test`: **PASS**
  - `node --test scripts/quality/sync-bugs-to-github-issues.test.js`: **PASS**
  - `bash -n scripts/quality/*.sh`: **PASS**
  - `python3 native/scripts/check_kotlin_syntax.py native/app/src`: **PASS**
  - `python3 native/scripts/check_static_quality.py`: **PASS**
  - `python3 scripts/quality/validate-test-inventory.py`: **PASS** (`127` unit files / `1,251 @Test`, `14` androidTest files / `92 @Test` / `92` discovered, `26` TS test files / `158` cases)
  - Android Gradle `:app:compileDebugKotlin`, `:app:testDebugUnitTest` (`QaContractRegistryTest`), `:app:lintDebug`, and emulator `androidTest` / chaos exploration runs (`cairn-qa-emulator.yml`): **`BLOCKED`** (no JDK 17 / Android SDK / `adb` / KVM in this container).
  - Live Web Playwright pass: **`NOT_RUN`** (no Web UI components were modified in Prompt 10).

---

## 15. Prompt 11 Completed — State-Aware Exploration, Visual Regression, Accessibility & Device Matrix
- **Status:** Web build, TypeScript typecheck, `162/162` Web unit tests, live Playwright 4-viewport visual/a11y audit (`0` horizontal overflow, `0` unlabeled controls, `0` console errors/warnings; fixed `PreviewInspectorBar` touch targets & `urge`/`reminders`/`plugins` duplicate labels), Python explorer & layout/a11y self-tests, Kotlin syntax/static checks, and test inventory validation **PASSED**; local Android Gradle/JVM/Lint/emulator execution **`BLOCKED`** (no JDK 17 / Android SDK / `adb` / KVM).
- **Matrix Specification:** `/docs/quality/VISUAL_AND_DEVICE_MATRIX.md` & `/scripts/quality/visual_baselines/manifest.json` (`auto_approve: false`, derived from real `build.gradle.kts`: `minSdk = 26`, `targetSdk = 36`, `versionName = 3.6.0`, `versionCode = 37`, CI APIs `26`/`34`/`35`, API `36` emulator gap documented honestly).
- **Files Created / Updated:**
  - `/scripts/quality/state_aware_explorer.py` — Deterministic seeded action-graph UIAutomator explorer with `QA_FX_` destructive-action safety guard, `exploration-trace.jsonl` replay logging, and crash/ANR/blank/unresponsive/duplicate-submit/IME-obstruction/focus-loss anomaly checks (`--self-test` PASS).
  - `/scripts/quality/analyze_ui_layout_and_a11y.py` — Layout bounds analyzer (overflow, system-bar overlap, clipped text, overlapping clickables, broken scroll containers, `<48dp` targets), TalkBack semantics audit (missing/duplicate labels, traversal anomalies), and manual-review-only visual baseline comparator (`--self-test` PASS).
  - `/native/app/src/main/java/com/selfcarehero/nativeapp/domain/QaExplorationInvariants.kt` & `QaExplorationInvariantsTest.kt` (`4` `@Test`).
  - `/src/engines/qaExplorationInvariants.ts` & `src/engines/__tests__/qaExplorationInvariants.test.ts` (`4` `node:test`, aligned `negative_coins` code & real `HabitStackLink.triggerHabitId`/`followUpHabitId` references).
  - `/native/app/src/androidTest/java/com/selfcarehero/nativeapp/CairnStateAwareExplorationAndA11yInstrumentationTest.kt` (`1` `@Test` verifying TalkBack labels & real Room `AppState` invariants across primary tabs).
  - `/scripts/quality/run-aggressive-emulator-chaos.sh` & `/.github/workflows/cairn-qa-emulator.yml` — Added `wm size`/`wm density` reset in EXIT trap, 3-viewport sweep (`360dp`, `390dp`, `840dp`), `LAYOUT_AND_A11Y.md` summary output, and deterministic state-aware exploration step.
  - **Live Web A11y Fixes:** `/src/components/PreviewInspectorBar.tsx` (raised `Fidelity` & preview theme toggle to `36px`/`36×36px`) and `/src/views/InsightsReflectSettings.tsx` (disambiguated `aria-label`s & raised touch targets on Urge, Reminders, and Plugins).
- **Verification Results:**
  - `compile_applet` (`vite build`): **PASS**
  - `lint_applet` (`tsc --noEmit`): **PASS** (`0` errors)
  - `npm test`: **PASS** (`162/162`, `0` fail, `0` skipped across `27` TS test files)
  - `python3 scripts/quality/state_aware_explorer.py --self-test`: **PASS**
  - `python3 scripts/quality/analyze_ui_layout_and_a11y.py --self-test`: **PASS**
  - `bash -n scripts/quality/run-aggressive-emulator-chaos.sh`: **PASS**
  - `python3 native/scripts/check_kotlin_syntax.py native/app/src`: **PASS** (`389` files, `0` traps)
  - `python3 native/scripts/check_static_quality.py`: **PASS** (`246` main, `128` unit, `15` androidTest, `0` violations)
  - `python3 scripts/quality/validate-test-inventory.py`: **PASS** (`128` unit files / `1,255 @Test`, `15` androidTest files / `93 @Test` / `93` discovered, `27` TS test files / `162` cases)
  - Live Web Playwright audit (`360×800`, `390×844`, `430×932`, `1280×800` across 14 routes + post-fix re-verify on `urge`/`reminders`/`plugins`): **PASS** (`0` overflow, `0` unlabeled controls, `0` duplicate labels post-fix, `fidH: 36`, `thSize: 36x36`, `0` console errors/warnings).
  - Android Gradle/JVM/Lint/emulator execution: **`BLOCKED`** (no JDK 17 / Android SDK / `adb` / KVM).

---

## 16. Prompt 12 Completed — Actionable Bug Reporting, Deduplication & Regression Closure
- **Status:** Web build, TypeScript typecheck, `166/166` Web unit tests (`4` new in `bugReportEngine.test.ts`), `9/9` CI issue-sync tests (`2` new recurrence/closure tests), `generate-bug-report.py --self-test` (cascade grouping + line-independent fingerprints + `HIGH` compile severity), live Playwright end-to-end Web reporting verification (`1280×800` & `360×800` with redaction, local inbox save, closure gate enforcement, `0` console errors/warnings, `0` horizontal overflow), Kotlin syntax/static checks (`392` files, `0` violations), and test inventory validation (`129` unit files / `1,259 @Test`, `15` androidTest files / `93 @Test`, `28` TS test files / `166` cases) **PASSED**; local Android Gradle/JVM/Lint/emulator execution **`BLOCKED`** (no JDK 17 / Android SDK / `adb` / KVM).
- **Files Created / Updated:**
  - **Web Engine, Modal & Shell:**
    - `/src/engines/bugReportEngine.ts` — Default redaction of PINs (`"PIN is ..."`, `pin code=...`), API keys, Bearer/bare `token=` secrets, emails, phones, URL query tokens, currency figures, and private journal/notes; line-number/timestamp/hex-independent SHA-256 fingerprinting; severity + rationale inference; cascade grouping; `rawDbAttached: false` / `fullStateAttached: false`; local inbox (`cairn_local_bug_inbox_v1`) working with zero GitHub token; strict `verified_fixed` closure gate requiring commit SHA + passing regression test.
    - `/src/engines/__tests__/bugReportEngine.test.ts` (`4` `node:test` cases; also caught and fixed bare `token=` and conversational `"PIN is ..."` redaction gap across Web & Native).
    - `/src/components/ReportProblemModal.tsx` — Compose flow, sanitized preview, attachment consent & include/exclude toggles, Copy Markdown, Export JSON, Local Inbox tab with evidence completeness %, and `Verify Fixed` closure validation.
    - `/src/App.tsx` — Global `"Report a Problem"` entry in `Tools & Settings` menu accessible from every Web screen.
  - **Native Engine, Tests & Shell:**
    - `/native/app/src/main/java/com/selfcarehero/nativeapp/domain/BugReportEngine.kt` & `/native/app/src/test/java/com/selfcarehero/nativeapp/BugReportEngineTest.kt` (`4` JUnit 4 `@Test` methods).
    - `/native/app/src/main/java/com/selfcarehero/nativeapp/ui/screens/ReportProblemDialog.kt` — Category selector chips, redaction notice, expected/actual/repro inputs, explicit opt-in metadata checkboxes, sanitized preview, and clipboard export (never attaches raw DBs or full state, never silently posts to GitHub).
    - `/native/app/src/main/java/com/selfcarehero/nativeapp/ui/components/AppShellChrome.kt` & `/native/app/src/main/java/com/selfcarehero/nativeapp/MainActivity.kt` — Wired `"Report a Problem"` into `SanctuaryMoreMenuSheet` passing `activeRoute` and `subArea` from every screen.
  - **CI Bug Radar & GitHub Issue Sync:**
    - `/scripts/quality/generate-bug-report.py` — Line-number/timestamp/hex-independent `normalize_signature`, `HIGH` (non-`CRITICAL`) severity for `gradle_compile`, same-file `group_cascading_compile_errors()` (`child_evidence`), Markdown rendering of grouped cascading count, and expanded `--self-test`.
    - `/scripts/quality/sync-bugs-to-github-issues.js` & `sync-bugs-to-github-issues.test.js` — Tracks `cairn-recurrence`, `cairn-first-seen`, `cairn-last-seen`, `cairn-affected-commits`, and grouped `child_evidence`, preserves non-closing default behavior (`autoCloseResolved=false`), and supports `requireVerifiedRegressionTest` closure gating (`verifiedFixedSha` + `regressionTestName` + `regressionTestPassed`).
- **Protected Invariants Verified Untouched:** Room schema `v5`, `AppState.v = 23`, `io.github.mobinis.cairn`, encryption/Keystore/PIN codec, Direct Boot alarms, `AndroidManifest.xml`, and `P3-DATA-01` files.
- **Verification Results:**
  - `compile_applet` (`vite build`): **PASS**
  - `lint_applet` (`tsc --noEmit`): **PASS** (`0` errors)
  - `npm test`: **PASS** (`166/166`, `0` fail, `0` skipped across `28` TS test files)
  - `node --test scripts/quality/sync-bugs-to-github-issues.test.js`: **PASS** (`9/9`)
  - `python3 scripts/quality/generate-bug-report.py --self-test`: **PASS**
  - `python3 native/scripts/check_kotlin_syntax.py native/app/src`: **PASS** (`392` files, `0` traps)
  - `python3 native/scripts/check_static_quality.py`: **PASS** (`248` main, `129` unit, `15` androidTest, `0` violations)
  - `python3 scripts/quality/validate-test-inventory.py`: **PASS** (`129` unit files / `1,259 @Test`, `15` androidTest files / `93 @Test` / `93` discovered, `28` TS test files / `166` cases)
  - Live Web Playwright verification (`1280×800` & `360×800` global menu -> `Report a Problem` -> PII/PIN/API-key/token redaction preview -> Local Inbox save -> `Verify Fixed` rejection & closure): **PASS** (`0` console errors, `0` warnings, `0` horizontal overflow)
  - Android Gradle `:app:compileDebugKotlin`, `:app:testDebugUnitTest` (`BugReportEngineTest`), `:app:lintDebug`, and emulator runs: **`BLOCKED`** (no JDK 17 / Android SDK / `adb` / KVM in this container).

---

## 17. Prompt 13 Completed — Product-Wide Integration, Regression Closure & "Cut the Fat" Pass

- **Status:** Web production build (`vite build`), TypeScript typecheck (`tsc --noEmit`), `166/166` Web unit tests (`28` files), `9/9` CI issue-sync tests, all `4` Python QA/UI/Bug-Radar self-tests, `verify_agent_skills.py`, Kotlin syntax (`391` files, `0` traps) & static quality (`247` main / `129` unit / `15` androidTest, `0` violations), test inventory validation (`1,259` JVM `@Test` + `93` `androidTest` `@Test` + `166` Web cases), and live headless Chromium (`playwright-cli`) multi-viewport audits (`1280×800` & `360×800`) **PASSED**. Android Gradle/JVM/Lint/emulator runs remain **`BLOCKED`** locally (no JDK 17 / Android SDK / `adb` / KVM).
- **Dead Code Removed & Test-Contract Guardrails (Pass 1 & Pass 2):**
  - Deleted confirmed unreferenced legacy files already staged in `/native/scripts/deleted_legacy_files.txt`: `/native/app/src/main/java/com/selfcarehero/nativeapp/ui/components/CloudAiHubDialogContent.kt` (`39.1 KB`) and `/native/app/src/main/res/drawable/ic_launcher_background.xml` (`330 B`).
  - Removed verified zero-caller Native UI functions & unused imports across 7 Kotlin files: `PluginWorkspaceV2HubContent` & `PluginWorkspaceV2StudioScreen` (`PluginWorkspaceV2Screens.kt`, ~1,122 LOC; live runner preserved), `TimeBlockingNowSection` & `TimeBlockingPlanSection` (`TimeBlockingReviewAndWeek.kt`, ~198 LOC), `TimeBlockRowCard` / `CalendarSubViewSection` / `IdeaPullRow` (`TimeBlockingScreen.kt`, ~285 LOC), `PlannedTodayRow` (`TodayScreen.kt`), `iconForGrowthHub` (`GrowthNavigationHeader.kt`), `categoryAccentColor` (`TimeBlockingAlmanacViews.kt`), and `lifeRealmIcon` (`CairnDesignKit.kt`).
  - Removed unused `MoneyHeaderChip` and `Rocket` import from `/src/views/MoneyView.tsx` after an `O(N)` repository symbol pass.
  - Intentionally retained `TimeBlockingWaveAndDial.kt` (`1,317` LOC) and `TimeBlockingUnifiedAndHorizon.kt` because `TimeBlockLifecycleParityTest.kt:448,488-492,689-691`, `Phase8IntegrationAndPolishTest.kt:64`, `UnifiedAgendaAndHorizonEngineTest.kt:220`, and `WellnessAndNutritionAndWholeAppUiTest.kt:310,320` inspect those symbols/texts directly, preserving 100% existing test integrity.
- **Evidence-Based UX Simplifications (Zero Feature Loss):**
  - `/src/views/PlanView.tsx`: Replaced the redundant 4-card top grid (which duplicated the 5-tab `PLAN_SECTIONS` switcher directly beneath it) with a single-line monospace telemetry strip while preserving all 5 tabs and the 4-step `Command` planning chain.
  - `/src/views/LearnView.tsx`: Collapsed 4 oversized top metric boxes into a compact single-line telemetry summary and streamlined header actions to primary `Recall (due)` + secondary `Add / Import` (eliminating redundant top-bar duplicate to `English Voice Studio`), bringing `Learn sections` tabs smoothly above the fold on `360px` mobile.
  - `/src/views/VaultView.tsx`: Converted the ~105px always-expanded `Browser Storage Mode` status banner into a 1-line inline disclosure with an accessible `Details` toggle (`aria-expanded`), and removed the duplicate `Add / Import` button inside the Captured URLs toolbar.
  - `/src/views/YouView.tsx`: Collapsed the duplicate 4-card overview navigation grid into a compact live Money summary + inline jump strip, and collapsed the 5-card `App Configuration & Tools` grid in `settings` into a compact quick-tool bar directly above `<SettingsView />`.
  - `/src/views/AiHubView.tsx`: Collapsed the 4 boxed status chips (`Mode: Offline only`, `Pending`, `Executed`, `Denied`) in the header into one concise monospace queue summary line.
  - `/native/app/src/main/java/com/selfcarehero/nativeapp/ui/screens/LearnSectionViews.kt`: Streamlined Overview shortcut chips from 7 to the 4 distinct studio/capture entries (removing tab duplicates) and collapsed secondary Library filters (`Completion`, `Topic`, `Difficulty`, `Learning Domain`) inside a `"More filters (N)"` toggle.
  - `/native/app/src/main/java/com/selfcarehero/nativeapp/ui/screens/VaultSectionViews.kt`: Collapsed secondary `Status` and `Topics` filter rows inside a `"More filters (N)"` drawer while keeping Search, primary `Type` chips, and CTAs directly accessible.
- **Prompt Pack Boundary:** Inspected `public/assets/aistudio/cairn_implementation_prompt_pack_92d93764.md` — Prompt 13 is the final prompt in the prompt pack; no Prompt 14 exists.
- **Release Deliverables Published:**
  - [`docs/quality/FINAL_RELEASE_QUALITY_AND_CUT_THE_FAT_REPORT.md`](../quality/FINAL_RELEASE_QUALITY_AND_CUT_THE_FAT_REPORT.md) — covers "Cut the Fat" evidence audit, final 16-route/14-hub + Web coverage, UX/Bug closure status, QA trust guarantees, research workflow & privacy boundary, narrow-screen measurements, and remaining-risk register (explicitly keeping Issue `#74` / `QA-RUN26-API34-LOCK-SYNC`, `N-BUG-35`/`N-BUG-36`, `CONTENT-SAMPLE-VIDEO-01`, `P3-VOICE-01`, and missing local JDK/SDK open & transparent).
  - Updated [`docs/quality/TEST_GAPS.md`](../quality/TEST_GAPS.md) with exact current test inventory counts.
- **Protected Invariants Verified Untouched:** Room schema `v5`, `AppState.v = 23`, `io.github.mobinis.cairn`, encryption/Keystore/PIN codec, Direct Boot alarms, `AndroidManifest.xml`, and `P3-DATA-01` files.
- **Final Programme Verification Ledger (Run After Last Code Edit):**
  - `compile_applet` (`vite build`): **PASS**
  - `lint_applet` (`tsc --noEmit`): **PASS** (`0` errors)
  - `npm test`: **PASS** (`28` TS test files, `166/166` cases)
  - `node --test scripts/quality/sync-bugs-to-github-issues.test.js`: **PASS** (`9/9`)
  - `generate-bug-report.py --self-test`, `verify_uiautomator_screen.py --self-test`, `state_aware_explorer.py --self-test`, `analyze_ui_layout_and_a11y.py --self-test`: **ALL PASS**
  - `bash -n scripts/quality/*.sh` & `python3 .github/scripts/verify_agent_skills.py`: **PASS**
  - `python3 native/scripts/check_kotlin_syntax.py native/app/src`: **PASS** (`391` Kotlin files, `0` traps)
  - `python3 native/scripts/check_static_quality.py`: **PASS** (`247` main, `129` unit, `15` androidTest, `0` violations)
  - `python3 scripts/quality/validate-test-inventory.py`: **PASS** (`129` unit files / `1,259 @Test`, `15` androidTest files / `93 @Test` / `93` discovered, `28` TS files / `166` cases)
  - `bash scripts/quality/run-qa.sh`: **PASS on `8/8` runnable Tier 3 checks**, **`SKIP_ENVIRONMENT` on `4` Android Gradle/emulator checks** (`OVERALL: PARTIAL`)
  - Live Web Playwright verification (`1280×800` & `360×800` across `#/plan`, `#/learn`, `#/vault`, `#/today`, `#/you` Overview & Settings, `#/ai-hub`, `#/settings`, `#/reminders`): **PASS** (`scrollWidth === clientWidth` on all routes, `0` unlabeled controls, `0` console errors/warnings)
  - Android Gradle `:app:compileDebugKotlin`, `:app:testDebugUnitTest`, `:app:lintDebug`, `:app:assembleDebug`, `:app:assembleRelease`, and Cloud Emulator instrumentation (`API 35 / 34 / 26`): **`BLOCKED`** locally (requires GitHub Actions CI execution).
