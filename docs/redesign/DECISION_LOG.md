# Cairn — Redesign Decision Log

Canonical log for the native Android redesign (`docs/redesign/`). Historical pre-redesign decisions `D-01`–`D-13` remain preserved in `docs/quality/CAIRN_DECISION_LOG.md`.

---

## R-001 — Phase 0 Read-Only Baseline & Parallel Checkpoint Namespace (2026-12-19)
- **Context:** The repository already has 11 historical docs in `docs/quality/` (including `CAIRN_DECISION_LOG.md` through D-13). The Master Execution Prompt mandates 6 persistent checkpoint docs under `docs/redesign/` and forbids modifying app source before Phase 1 approval.
- **Decision:** Create the 6 checkpoint docs in `docs/redesign/` without deleting or overwriting anything in `docs/quality/`, and make zero edits to `native/app/src/` or `src/` during Phase 0.
- **Reason:** Preserves full audit history while establishing clean multi-account session recovery checkpoints.
- **Approval Required:** None (Phase 0 discovery).

## R-002 — Preserve `io.github.mobinis.cairn` Identity & Protected Infrastructure (2026-12-19)
- **Context:** Earlier historical files mention `BloomQuest` (`BloomQuest-Restored-Checkpoint-Android.zip`, `bloomquest-release.zip`), while `native/app/build.gradle.kts` and `AGENTS.md` establish `applicationId = "io.github.mobinis.cairn"` and `APP_DISPLAY_NAME = "Cairn"`.
- **Decision:** Retain `io.github.mobinis.cairn`, `com.selfcarehero.nativeapp` namespace, Room schema v5 (`5.json`), Keystore/PIN/backup encryption, Direct Boot alarms, and `AndroidManifest.xml` exported components untouched.
- **Rejected Alternative:** Renaming package/applicationId or creating a fresh database — violates protected invariants and risks breaking updates/user data.

## R-003 — Planned Redesign Palette Transition (Deferred to Phase 1 Approval)
- **Context:** Current default `InkEmberLight*` (`#F6F5F2` / `#FFFFFF` / `#111111` / `#E4572E`) and `InkEmberDark*` (`#0C0C0C`) diverge from the requested **Warm Organic Editorial** identity (`#F7F4EC`, `#EEE9DD`, `#302F29`, `#777469`, `#84947A`, `#C77D62`, `#E9CF83`, `#DCE6D6`, and warm evening charcoal dark mode).
- **Decision:** Keep existing preset customization architecture (`ThemePresets.kt`, `ThemePersonalizationSettings`, Tier-4 plugin theme packs) and evolve the default preset tokens + contrast-validated warm evening dark palette in Phase 1 — once authorized.
- **Rejected Alternative:** Hardcoding a single palette and stripping `ThemePresets.kt` personalization/plugin theme support.

## R-004 — Time Blocking Default View & Projection Gating (Deferred to Phase 3 Approval)
- **Context:** `TimeBlockingScreen.kt` defaults `selectedCanvas` to `"wave"` and eagerly calculates 7+ projections simultaneously (`hierarchicalResult`, `waveDialProjection`, `dayOverview`, `allocationSegments`, `weeklyOverview`, `cognitiveLoad`, `crossAppIdeas`).
- **Decision:** In Phase 3, switch default experience to a clear chronological timeline (preserving wave/dial as optional alternate views), gate expensive projections to the active view only, and eliminate the 11 pre-existing `!!` operators in `Square24HourDayGrid.kt`.
- **Rejected Alternative:** Deleting wave/dial or almanac analytics engines — violates feature preservation.

## R-005 — Baseline QA Compile Defect Fix Deferred Until Phase 1/9 Authorization
- **Context:** Confirmed `CairnWorkflowAndIntegrationQaSuiteTest.kt:583` calls `out.assistantMessage.isNotBlank()` where `assistantMessage` is `AgentTurnMessage` (property `text: String`).
- **Decision:** Document as a confirmed baseline defect in Phase 0 and fix to `out.assistantMessage.text.isNotBlank()` immediately after implementation is authorized (do not edit source during read-only Phase 0).

## R-006 — Mind Map Outline-First Default + Graph Toggle (Deferred to Phase 5 Approval)
- **Context:** `MindMapSection.kt` is 3,305 LOC with custom spatial Canvas rendering.
- **Decision:** Present a structured expandable outline as the default experience (with search, nested relationships, node details, and progress) while retaining the spatial graph view as an optional cached/optimized mode.

## R-007 — Container Environment Constraints (Recorded Honestly)
- **Context:** This container lacks `.git`, JDK (`java`/`javac`), `kotlinc`, `gradle`, `adb`, and `emulator`.
- **Decision:** Record every Git/Gradle/device verification item as `BLOCKED` locally; never fabricate build/test/screenshot outcomes. Real Gradle/Lint/Unit/APK verification runs via GitHub Actions CI (`.github/workflows/native.yml`).

## R-008 — WCAG AA Contrast Tuning for Warm Paper Reference Palette (2026-12-19)
- **Context:** Automated contrast check flagged three raw reference combinations slightly below WCAG AA `4.5:1`: `#777469` on `#F7F4EC` (`4.26:1`), `#FCFBF7` on `#C77D62` (`3.10:1`), and `#8A6818` on `#F6EBC6` (`4.32:1`).
- **Decision:** Keep exact reference hues as dedicated tokens (`CairnSageLight = #84947A`, `CairnTerracottaLight = #C77D62`, `CairnButterYellowLight = #E9CF83`, `CairnSoftGreenLight = #DCE6D6`, `InkEmberLightOutline = #777469`) for borders, rails, dots, and accents; tune text/fill roles slightly deeper (`InkEmberLightText2 = #5F5C52`, `InkEmberLightEmber = #A5583E`, `InkEmberLightEmberText = #944A32`, `InkEmberLightWarn = #735611`, `CatJoyLight = #735611`) so **33/33** light/dark text-surface and category pairs pass `>= 4.5:1`.

## R-009 — Semantic Editorial Primitives Instead of Universal Card Wrapper (2026-12-19)
- **Context:** Phase 1 requires reusable components suited to timelines, lists, empty states, progress, search, and statuses without turning every feature into stacked identical cards.
- **Decision:** Added 7 caller-composable primitives to `CairnDesignKit.kt` (`CairnEditorialDivider`, `CairnListRow`, `CairnEmptyState`, `CairnProgressTrack`, `CairnStatusDot`, `CairnSearchField`, `CairnTimelineBlockSurface`) with `modifier` at root, slot APIs, zero boolean shape flags, zero raw colors, and `>= 48.dp` touch targets. Preserved all existing component signatures for zero breakage across untouched screens.

## R-010 — Guard Idle `LivingCairnStackCard` Animation Under `reducedMotion` (2026-12-19)
- **Context:** `SanctuaryDepthWidgets.kt` ran `rememberInfiniteTransition` unconditionally even when `reducedMotion` was enabled.
- **Decision:** Short-circuit to static `motePhase = 0f` when `style.reducedMotion` is true to honor accessibility and avoid idle GPU/CPU drain.

## R-011 — Four-Environment Navigation Labels Without Breaking Tested Route Contracts (2026-12-19)
- **Context:** Phase 2 clarifies the bottom navigation bar around 4 primary environments (**Home**, **Plan**, **Grow**, **Reflect**) + center **Quick Add** FAB. `TodayAndNavigationParityTest.kt` strictly checks `TodayNavigationEngine.resolveRouteMeta` titles (`"Cairn"`, `"Time Blocking"`, `"Insights"`, `"Reflect & Journal"`, etc.) and `resolveBottomNavGroup` enum values (`TODAY`, `TIME_BLOCK`, `GROWTH`, `INSIGHTS`).
- **Decision:** Update `SanctuaryBottomBar` display labels to **Home**, **Plan**, **Grow**, **Reflect** and center FAB to **Quick Add** (terracotta `#A5583E` light / `#D9947A` dark, `4.99:1` / `6.93:1` WCAG AA contrast) while preserving `BottomNavGroupId` enum names, all 12 `SanctuaryRoute` IDs, and `resolveRouteMeta` strings untouched.

## R-012 — Expand Existing `submitQuickAdd` for All 9 Contextual Creation Types (2026-12-19)
- **Context:** `UniversalQuickAddDialog` previously exposed 6 creation types (`task`, `timeblock`, `goal`, `habit`, `skill`, `exploration`). Phase 2 calls for Task, Time block, Goal, Habit, Skill, Learning item, Journal entry, Experience, and Reminder without introducing a second creation or storage architecture.
- **Decision:** Extend `SanctuaryViewModel.submitQuickAdd` (preserving signature and `exploration` compatibility) to reuse existing `AppState` collections (`learnedItems`, `jr`, `goodDeeds` for positive life experiences/moments, and `rm` with `rescheduleAlarms = true`). Added `HH:mm` validation for `reminder` alongside `timeblock` in `UniversalQuickAddDialog`.

## R-013 — Full-Height Accent Rail in `CairnTimelineBlockSurface` (2026-12-19)
- **Context:** During Phase 2 integration into `TodayScreen.kt`, inspection revealed `CairnTimelineBlockSurface`'s 4dp accent rail `Box` used `.heightIn(min = 48.dp)` without `.fillMaxHeight()` inside an `IntrinsicSize.Min` `Row`, which would clip the rail short on multi-line agenda blocks.
- **Decision:** Apply `.height(IntrinsicSize.Min)` on the outer `Row` and `.fillMaxHeight()` on the 4dp rail `Box` so the accent rail spans the full height of every timeline block cleanly.

## R-014 — Chronological Timeline Default with Preserved 24h Color Grid (2026-12-19)
- **Context:** `TimeBlockingAlmanacViews.kt` defaulted `viewMode` to `"cozy"` (`Square24HourDayGrid`), forcing users into a spatial grid before seeing their chronological schedule.
- **Decision:** Default `viewMode` to `"timeline"` (`"Day timeline"`), use `CairnTimelineBlockSurface`, `CairnStatusDot`, `CairnEmptyState`, and `CairnEditorialDivider`, explicitly distinguish Planned vs Actual duration, hard alarms, notes/journal links, series/sub-block parts (`Part X/Y`), and direct check-in entry points, while keeping `Square24HourDayGrid` intact as the `"24h Grid"` secondary view.
- **Rejected Alternative:** Deleting `Square24HourDayGrid` — violates feature preservation.

## R-015 — Active-View-Only Projection Gating in `TimeBlockingScreen` (2026-12-19)
- **Context:** `TimeBlockingScreen.kt` eagerly calculated 8 unused/dead projections (`categoryMap`, `connectedDayBlocks`, `metrics`, `dayGaps`, `selectedCanvas`, `waveDialProjection`, `circadianStatus`, `cognitiveLoad`, `crossAppIdeas`) plus 3 `REVIEW`-only analytics models on every composition regardless of active tab, and `TimeBlockingAlmanacViews.kt` computed `layoutOverlappingBlocks` even when in list view.
- **Decision:** Remove dead unused computations and unused `CircadianSleepEngine` import; gate `dateTasks`/`pendingCheckIns` to `TODAY || REVIEW`, `almanacRhythm`/`hierarchicalError` to `TODAY`, `dayOverview`/`allocationSegments` (nullable to avoid recomputing empty days)/`weeklyOverview` to `REVIEW`, and `layoutOverlappingBlocks` to `viewMode == "cozy"`. Surface `pending_check_ins_strip` and `today_quick_planning_tools` (Split range, Log unplanned, Day shutdown) directly on `TODAY`.

## R-016 — Eliminate All 11 Non-Null Assertions in `Square24HourDayGrid.kt` (2026-12-19)
- **Context:** `Square24HourDayGrid.kt` contained 11 pre-existing `!!` non-null assertions in `HourSquareTile`, posing avoidable runtime crash risk.
- **Decision:** Replace all 11 `!!` operators with explicit null-safe checks (`primaryBlock == null || primaryPalette == null` and `primaryBlock != null && primaryPalette != null`). Repo-wide main-source `!!` operator count drops from 12 → **1** (`OpenSourceHarnessClient.kt:151`).

## R-017 — Unify Editorial Patterns Across Tasks & Goals Without Duplicating Stores (2026-12-19)
- **Context:** `AlmanacInboxTabContent` (Tasks) lacked search/category filters and metadata dots, while `RoadmapHubOverhaul.kt` (Goals & Milestones) used raw `OutlinedTextField`, `LinearProgressIndicator`, uppercase status badges, and 6 `CairnSectionKicker` usages.
- **Decision:** Reuse existing `TimeBlockTask` and `RoadmapGoal`/`RoadmapStep` stores; upgrade both screens with `CairnSearchField`, `CairnEmptyState`, `CairnStatusDot`, `CairnEditorialDivider`, `CairnProgressTrack`, and `CairnTimelineBlockSurface`, and eliminate all `CairnSectionKicker` usages in `RoadmapHubOverhaul.kt`.

## R-018 — Keep Things I Want To Do Explicitly Independent From Skills & Goals (2026-12-19)
- **Context:** `ExplorationsHubSection` mixed `"To Roadmap"` / `"To Target"` / `"Connected Goal"` actions with an ambiguous title (`"Explorations & Things To Do"`).
- **Decision:** Retitle to `"Things I Want To Do"` with explicit independence copy, add search and `All`/`Open`/`Converted` filters, apply `CairnEmptyState`/`CairnStatusDot`/`CairnEditorialDivider`, remove all 3 `CairnSectionKicker` usages inside the section, bump resource rows to `48.dp`, and preserve optional conversion, 7-day pilot, scheduling, journal links, research questions, subtasks, and SM-2 card creation intact.

## R-019 — Mind Map Outline-First Default Executed (2026-12-19)
- **Context:** `MindMapSection.kt` defaulted `viewModeId` to `MindMapViewMode.CANVAS.id`, forcing spatial layout calculation on first open even though `studioSurfaceMode` defaults to `"ledger"`.
- **Decision:** Implementing `R-006`, default `viewModeId` to `MindMapViewMode.OUTLINE.id`, place `"Outline"` first in `CairnSegmentBar` (`Outline` / `Hierarchy` / `Constellation`), and upgrade the search box to `CairnSearchField` (removing unused `KeyboardActions` import). Spatial canvas layout now skips automatically while Outline mode is active, while keeping both `RADIAL` and `CANVAS` views intact.

## R-020 — Eliminate All 77 Remaining Grow-Module `CairnSectionKicker` Usages (2026-12-19)
- **Context:** The 7 Grow files still contained 77 `CairnSectionKicker` references (often paired with shouting ALL-CAPS labels).
- **Decision:** Replace all 70 call sites with calm sentence-case `MaterialTheme.typography.labelMedium` + `FontWeight.SemiBold` and remove all 7 `CairnSectionKicker` imports, lowering repo-wide debt from **17 files / 153 refs → 10 files / 76 refs** (with zero duplicate `fontWeight`, zero `!!`, zero raw colors, and all 14 `GrowthHub` domains preserved).

## R-021 — Calm Editorial Reflect, Insights & Wellbeing Pass (2026-12-19)
- **Context:** `ReflectScreen.kt` used a raw `OutlinedTextField` search box and `HorizontalDivider`; `InsightsScreen.kt` and `ElevatedWellbeingAndImpactHubs.kt` still carried 10 `CairnSectionKicker` refs, raw `HorizontalDivider`s, and a `LinearProgressIndicator`.
- **Decision:** Upgrade Journal search to `CairnSearchField` (keeping encryption, PIN lock, folders, tags, drafts, and entity links intact), replace `LinearProgressIndicator` with `CairnProgressTrack` (honoring `reducedMotion`), replace dividers with `CairnEditorialDivider`, and remove all 10 `CairnSectionKicker` refs (lowering repo-wide debt to **8 files / 66 refs**).

## R-022 — Zero Real Non-Null Assertions (`!!`) Repo-Wide (2026-12-19)
- **Context:** After Phase 3 removed 11 `!!` operators in `Square24HourDayGrid.kt`, only 1 real `!!` operator remained in `native/app/src/main/java` (`domain/harness/OpenSourceHarnessClient.kt:151`, `sessionRes.exceptionOrNull()!!`).
- **Decision:** Replace with an explicit safe fallback (`sessionRes.exceptionOrNull() ?: IllegalStateException("OpenCode session creation failed.")`). Main-source real `!!` count drops from **12 → 0** (`alarms/DeviceSelfTestRunner.kt:462` is a corrupt-JSON string literal).

## R-023 — Zero `CairnSectionKicker` UI Call Sites Repo-Wide (2026-12-19)
- **Context:** The final 7 UI files still carried 65 `CairnSectionKicker` references (`PluginWorkspaceV2Screens.kt` 19, `RewardStoreModal.kt` 11, `SelfTestSection.kt` 11, `ManualAiHandoffContent.kt` 10, `PluginHostAndAppearanceComponents.kt` 8, `AlarmHealthCheckSection.kt` 4, `CairnDesignKit.kt` 2).
- **Decision:** Replace all 65 UI references with calm sentence-case `MaterialTheme.typography.labelMedium` + `FontWeight.SemiBold`, remove their imports, and collapse 13 duplicate `fontWeight = FontWeight.SemiBold,` lines (`AlarmHealthCheckSection.kt` 3, `SelfTestSection.kt` 10). Keep only the legacy token definition in `ui/theme/Type.kt` for backward compatibility, aligning cleanly with `WellnessAndNutritionAndWholeAppUiTest.kt:328`.

## R-024 — Cross-Module 48dp Touch Targets & Unused-Import Polish (2026-12-19)
- **Context:** Phase 8 cross-module audit across `ui/` found 15 interactive clickable controls below `48.dp` (`SkillWorkspaceAndLedgerViews.kt` 8, `TimeBlockingUnifiedAndHorizon.kt` 5, `AiHubV3Screen.kt` 1, `SanctuaryCozyWidgets.kt` 1) and 7 confirmed unused imports in UI files (leaving ViewModel imports untouched to avoid risking hidden usages without a live Kotlin compiler).
- **Decision:** Raise all 15 clickable targets to `48.dp` minimum, delete the 7 verified unused imports, keep `reducedMotion` guarding the sole `rememberInfiniteTransition` site (`SanctuaryDepthWidgets.kt`), and add `Phase8IntegrationAndPolishTest.kt` to lock these invariants in CI.

## R-025 — Phase 9 Final Container Sweep & Honest CI/Device Boundary (2026-12-19)
- **Context:** All redesign implementation phases (`1–8`) are on disk along with 8 new unit test suites (`27` new `@Test` cases; `916` total across `78` test files) and the fixed baseline QA test (`CairnWorkflowAndIntegrationQaSuiteTest.kt:583`). This container has no `.git`, JDK, Gradle, Android SDK, `adb`, or emulator.
- **Decision:** Close Phase 9 with full static/security/contract verification recorded in `TEST_AND_VERIFICATION_LOG.md`, leaving every Gradle/Lint/APK/Room-migration/backup/alarm/device/ATF check explicitly labeled `BLOCKED` until executed in GitHub Actions CI (`.github/workflows/native.yml`) or on an Android SDK 36 host. Zero unexecuted checks are marked `PASS` or `VERIFIED`.

## R-026 — Deep Redo Hardening: Coroutines, Monotonic Retry, Progress Tracks & Zero `ui/` Unused Imports (2026-12-19)
- **Context:** Re-auditing all 9 phases under `cairn-defensive-security-bug-hunt` uncovered 4 real concurrency/reliability bugs and 3 previously skipped cleanup items: (1) `FeatureTestRegistryEngine.runProbe` caught `Throwable` including `CancellationException` and fatal `Error`s; (2) `AlarmWatchdogWorker.doWork` turned `CancellationException` into `Result.retry()`; (3) `NativeAlarmScheduler.recordEventSync` & `flushDirectBootEventsToRoom` swallowed `CancellationException` via `runCatching`; (4) `DirectAiTransportClient` retry backoff used wall-clock `System.currentTimeMillis()`; (5) 15 determinate `LinearProgressIndicator` call sites remained outside `CairnProgressTrack`; (6) 15 unused imports remained in `ui/SanctuaryViewModel*.kt` plus 2 in `CairnWorkflowAndIntegrationQaSuiteTest.kt`.
- **Decision:** Fix all 4 concurrency/timer bugs in place, migrate all 15 determinate progress bars to `CairnProgressTrack` (keeping only `SelfTestSection.kt:360`'s indeterminate loading bar), delete all 18 verified unused imports (including newly unused `StrokeCap` in `LifeAtlasSection.kt`), and add `Phase9HardeningAndAuditTest.kt` (4 tests) to lock these guarantees in CI.

