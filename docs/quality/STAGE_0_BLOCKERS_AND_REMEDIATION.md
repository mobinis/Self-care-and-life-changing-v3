# Cairn — Stage 0 Blockers, P3-GATE-05 Extraction Map & Remediation Plan

**Date:** 2026-12-21  
**Stage Scope:** `Stage 0 — Readiness and Verification` (`AUTHORIZED`); `Phase 3 Stages 1–5` (`NOT AUTHORIZED`).  
**Cross-References:** [`STAGE_0_READINESS_REPORT.md`](STAGE_0_READINESS_REPORT.md) · [`STAGE_0_VERIFICATION_EVIDENCE.md`](STAGE_0_VERIFICATION_EVIDENCE.md) · [`PRODUCT_ROADMAP.md`](../governance/PRODUCT_ROADMAP.md) · [`OPEN_TECHNICAL_DECISIONS_AND_RISKS.md`](../product/phase_2_5/OPEN_TECHNICAL_DECISIONS_AND_RISKS.md)

---

## 1. Stage 0 Blockers Preventing Transition to Stage 1

| Blocker ID | Linked Gate / TD | Concrete Evidence | Who Can Unblock | Exact Remediation Required |
|---|---|---|---|---|
| **`B-S0-01`** | `P3-GATE-02` | All `8` Gradle commands (`:app:compileDebugKotlin`, `:app:compileDebugUnitTestKotlin`, `:app:compileDebugAndroidTestKotlin`, `:app:assembleDebug`, `:app:assembleDebugAndroidTest`, `:app:testDebugUnitTest`, `:app:lintDebug`, `:app:check`) failed (`exit=1`: `JAVA_HOME is not set`); no local `java`, `ANDROID_HOME`, `adb`, `emulator`, or `/dev/kvm`. Historical CI Run `#13` (`cca1ef6`) failed `:app:compileDebugAndroidTestKotlin` (`N-BUG-19`..`21`) and CI Run `#18` (`50783748711`) failed `:app:compileDebugUnitTestKotlin` (`N-BUG-23`, `N-BUG-24`). Local patches exist on disk uncompiled. | **Owner** (sync & trigger CI) | Sync workspace to GitHub -> run `.github/workflows/native.yml` (units + Lint + Debug APK) and `.github/workflows/cairn-qa-emulator.yml` (API 35 instrumentation + exploration) -> verify green JUnit XML + non-zero test counts. |
| **`B-S0-02`** | Repo Sync | `.git` is absent locally (`git rev-parse` exit `128`). Remote `main` (`ab3af74a`) has pending audit-doc PR (`CAIRN_GITHUB_SYNC_MANIFEST.md`) and lacks these Stage 0 deliverables and any unpushed local patches. | **Owner** (manual Git sync) | Manually diff/copy updated local files into local Git clone of `mobinis/Self-care-and-life-changing-v3`, open review branch/PR, verify no secrets/unwanted diffs, and merge cleanly. |
| **`B-S0-03`** | `P3-GATE-03` / `TD-02` | **Code guard implemented locally (`PARTIALLY VERIFIED`):** `native/app/build.gradle.kts` (`verifyReleaseSigning` + `releaseSigningGatedTasks`) now fails closed if release signing inputs are incomplete, and `.github/workflows/native.yml` blocks partial secrets, empty base64 keystores, missing/debug `apksigner` verification, and unsigned tagged `v*` releases. **Still blocked:** canonical GitHub Secrets (`RELEASE_KEYSTORE_BASE64`, passwords, alias) and live CI verification of `:app:assembleRelease`. | **Owner** + CI Run | Owner provisions/confirms canonical release keystore in GitHub Secrets (`RELEASE_KEYSTORE_BASE64`, passwords, alias), records its SHA-256 cert fingerprint, and runs `native.yml` to verify signed `:app:assembleRelease` (`verifyReleaseSigning`). *(Zero secrets stored in repo.)* |
| **`B-S0-04`** | `P3-GATE-04` / `TD-01` | Repo has `AppDatabase/2.json`–`5.json` (`5.json` = `1,167` lines; `13/13` tables match `Entities.kt`) and `RoomMigrationContractTest` now tests synthetic v2->v5 preservation across all `13` v5 tables + `PRAGMA integrity_check` / `foreign_key_check`, but **`0` real owner `.scb` backups or `.db` files** exist in the repository. | **Owner** (supplies fixture) | Export a non-empty, anonymized `.scb` backup (and optionally anonymized Room v5 `.db` snapshot from debug build) covering Tasks, TimeBlocks, Habits, Courses/SM-2, Fieldbook playbooks, Life Atlas items, Alarms, and Journal entries so Stage 1 `MigrationTestHelper` can prove `100%` lossless v5 -> v6 migration. |
| **`B-S0-05`** | `P3-GATE-05` | `Theme.kt:13-14` and `ThemePresets.kt:20-22` import `PluginThemePack`, `PluginFontPack`, and `PluginAppearanceAndMediaEngine` directly from `plugins/`. Deleting `plugins/` in Stage 3 would break compilation across `Theme`, `MainActivity`, `HardAlarmActivity`, `LifeAtlasSection`, `SanctuaryViewModel`, and tests. | **Authorized Stage 1 Work** | Plan is documented below (**§2**). Actual code move remains **`NOT AUTHORIZED`** until Stage 1 approval. |
| **`B-S0-06`** | Quality Debt | Carried open defects & trust gaps from `PHASE_0_BASELINE.md` / `TEST_TRUST_AUDIT.md`: `N-BUG-22` (`MainActivity.kt:171` strips `plugin://`), `P-02` (`AppShellChrome.kt:931-938` routes `"Reflect"` to `INSIGHTS`), `86` source-text JVM tests, weak `androidTest` assertions (`hasText("")`), `11` empty catches (`9` in `alarms/`+`BootReceiver`), `111` `.first()`/`.last()`, `BigBuckBunny.mp4` seed item, and `TEST_GAPS.md:11` dead zip path. | **Authorized Stage 0/1/2 Work** | Address compiler/CI blockers first; replace placebo tests & fix `N-BUG-22` / `P-02` / unsafe `.first()` / empty alarm catches cleanly in authorized implementation stages. |

---

## 2. `P3-GATE-05` Exact Theme Decoupling Extraction Map & Acceptance Criteria (`DOCUMENTED ONLY`)

> **Boundary Note:** This section specifies the exact design for Stage 1 execution. **Zero files have been moved or edited in Stage 0.**

### 2.1 Current Dependency Graph (`VERIFIED` on Live Code)
- **Reverse direction (`plugins/` -> `ui.theme`):** **`0` imports.**
- **Coupled direction (`ui.theme` -> `plugins/`):** **`5` imports across `2` files**:
  1. `ui/theme/Theme.kt:13-14`: imports `PluginFontPack`, `PluginThemePack` (used as parameters on `SelfCareHeroNativeTheme` lines `71-72`, passed to `buildStyleConfig` at lines `81-82`).
  2. `ui/theme/ThemePresets.kt:20-22`: imports `PluginAppearanceAndMediaEngine`, `PluginFontPack`, `PluginThemePack` (used in `mapTier4FontPackToPresetId` lines `223-234`, `buildScreenStyleConfig` lines `241-242` & `295` `PluginAppearanceAndMediaEngine.auditAndApplyThemePack(it)`, `buildStyleConfig` lines `709-710`, and `ResolveScreenSanctuaryStyle` lines `815-816`).
- **Transitive `plugins` types referenced outside `ui.theme`:**
  - `PluginThemePack`: `PluginAppearanceAndMediaEngine.kt`, `SanctuaryViewModel.kt`, `PluginHostAndAppearanceComponents.kt`, `Theme.kt`, `ThemePresets.kt` (`5` files).
  - `PluginFontPack`: `PluginAppearanceAndMediaEngine.kt`, `SanctuaryViewModel.kt`, `Theme.kt`, `ThemePresets.kt` (`4` files).
  - `ThemeVariantPalette`: `PluginAppearanceAndMediaEngine.kt` (consumed structurally via `.light` / `.dark` in `ThemePresets.kt:297, 386-405`).
  - `SelfCareHeroNativeTheme`: `MainActivity.kt`, `HardAlarmActivity.kt`, `LifeAtlasSection.kt`, `Theme.kt`, `ComposeHubsAndFormsRobolectricTest.kt`, `ComposeScreensAndAccessibilityRobolectricTest.kt`, `CairnPinAlarmsAndWorkersInstrumentationTest.kt`, `CairnPinAndHomeInstrumentationTest.kt` (`8` files; only `MainActivity.kt` passes `tier4ThemePack` / `tier4FontPack`).
  - `PluginAppearanceAndMediaEngine` callers (`10` files): `PluginAppearanceAndMediaEngine.kt`, `PluginExportContext.kt`, `PluginSchemaAndProfile.kt`, `SanctuaryViewModel.kt`, `SanctuaryViewModelPlugins.kt`, `PluginHostAndAppearanceComponents.kt`, `PluginVisualEditorScreen.kt`, `ThemePresets.kt`, `PluginPlatformContractTest.kt`, `CairnAggressiveWholeAppFuzzAndStressTest.kt`.

### 2.2 Target Extraction Plan (Stage 1 Execution)
1. **Target Destination Package / Module:** `core:designsystem` (initial logical package `com.selfcarehero.nativeapp.core.designsystem` or sub-Gradle module `:core:designsystem` if multi-module split is enacted in Stage 1).
2. **Types & Logic to Move Out of `plugins/PluginAppearanceAndMediaEngine.kt`:**
   - Move `ThemeVariantPalette`, `PluginThemePack` (or canonical design-token alias `CairnThemePack`), `PluginFontPack` (`CairnFontPack`), `ContrastPairCheck`, `ThemePackAuditReport`, and the pure WCAG AA luminance/contrast auditor (`relativeLuminance`, `computeWcagContrastRatio`, `auditAndApplyThemePack`, `BUILTIN_THEME_PACKS.first()` Ink & Ember fallback) into `core.designsystem`.
   - Update `PluginAppearanceAndMediaEngine.kt` (until `plugins/` is retired in Stage 3) to import/re-export or typealias those designsystem models rather than owning them.
3. **Update Callers (`0` functional change to colors/typography):**
   - `Theme.kt` and `ThemePresets.kt`: replace `com.selfcarehero.nativeapp.plugins.*` imports with `core.designsystem` imports.
   - `MainActivity.kt`, `SanctuaryViewModel.kt`, `PluginHostAndAppearanceComponents.kt`: accept the extracted `core.designsystem` theme/font pack models cleanly (no `tier4ThemePack` / `plugins.*` leakage into `:core:designsystem`).
   - Keep `PluginAudioPack`, `PluginMotionPack`, `WatchDialPreset`, `AudioTrack` tone synthesis, and plugin-bundle validation inside `plugins/` until Stage 3 retires them.

### 2.3 Stage 1 Acceptance Criteria (`P3-GATE-05` -> `PASS` Only After Execution)
- `grep -rn 'com\.selfcarehero\.nativeapp\.plugins' native/app/src/main/java/com/selfcarehero/nativeapp/ui/theme` returns **`0` matches** (and `0` inside `core/designsystem`).
- Existing WCAG AA contrast rollback tests and `ComposeScreensAndAccessibilityRobolectricTest` pass under real JDK 17 Gradle (`:app:testDebugUnitTest`).
- `:app:assembleDebug` and `:app:lintDebug` pass with zero broken serialization compatibility for existing persisted appearance settings.
