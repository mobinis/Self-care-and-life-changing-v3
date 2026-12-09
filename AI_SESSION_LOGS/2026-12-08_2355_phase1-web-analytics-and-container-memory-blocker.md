# Phase 1 Session Log — Web Analytics Zero-Floor Fix & Native Container Limit Audit

**Saved:** 2026-12-08 23:55 PST  
**Baseline:** `io.github.mobinis.cairn` (`v3.5.0`, `versionCode 36`, `com.selfcarehero.nativeapp`, `STORAGE_VERSION = 25`)

---

## 1. Completed & Verified in Phase 1 (Web Analytics Contradictions Fixed)
- **`src/utils/analytics.ts`:**
  - `computeRadialGaugeMetrics`: Changed empty-state `energyBalancePercent` default from `80` to `0` (`0%` when zero energy-logged blocks exist).
  - `computeMultiAxisPillarRadar`: Removed synthetic `Math.max(15, ...)` baseline floors across all 5 dimensions (`learnScore`, `buildScore`, `bodyScore`, `mindScore`, `careScore` now floor cleanly at `0`). Added `activeCount = dimensions.filter(d => d.score > 0).length` so unstarted profiles return `dominantAxis: 'Unstarted'` and `overallSymmetryScore: 0` (coverage-weighted otherwise, matching native `AnalyticsAndReviewEngine.kt`).
- **`src/components/analytics/VisualAnalyticsView.tsx`:**
  - Removed the contradictory ad-hoc 4-pillar `Mind / Body / Craft / Soul` SVG radar (`pillarScores` / `radarSvgData`) in Section 4 and replaced it with unified `Domain Evidence Breakdown` cards driven by `pillarRadarData.dimensions`.
  - Wired top `Pillar Harmony` KPI tile and `handleCopySummary` directly to `pillarRadarData.overallSymmetryScore` and `pillarRadarData.dominantAxis` (`'No activity yet'` when `'Unstarted'`).
  - Replaced hardcoded mood fallback numbers (`4.2 vs 3.5`, `3.2 vs 4.1`, `4.5 vs 3.7`) in `correlations` (`workout`, `screen`, `deed`) with genuine both-group sampling checks (`null` / `'Insufficient data'` / `'—'` when either group lacks logs).
- **`tests/bq-018-019-analytics-charts.test.ts`:**
  - Added regression test `'Zero-floor discipline: empty state reports Unstarted, 0% Symmetry, 0% Energy Balance, and 0 on unstarted axes'`.
- **Verified After Final Edit (`2026-12-08 23:52 PST`):**
  - `node scripts/verify-alarm-lock.mjs`: **PASS** (`7/7` protected files intact).
  - `npm test`: **350/350 PASS** (`46` suites, `0` fail, `0` skipped).
  - `compile_applet` (`vite build`): **PASS**.
  - `lint_applet` (`tsc --noEmit`): **0 errors**.
  - `test ! -e native/local.properties`: **OK**.
  - Headless Chromium (`playwright-cli` `1440x900` on `Insights -> Deep Analytics` & `Radar Balance`): **0 console errors**, top `Pillar Harmony` (`63% symmetry`, `Care & Virtues dominant`) matches Five-Pillar Equilibrium Radar (`63% Symmetry`, `Build & Deep Flow = 0`, `Vitality Balance = 0%`), and `Domain Evidence Breakdown` + `Insufficient data` cards render with zero `4.2` fallback constants.

---

## 2. Native Toolchain & Container Resource Findings (Why Native Gradle Blocked Here)
- **Container Specs Observed:** `4,096 MiB` total RAM, **`0 MiB` swap**, writable `/` and `/tmp` mounted on in-memory `overlay` (every byte unpacked into `/opt/android-sdk`, `/usr/lib/jvm`, `/root/.gradle`, and `native/app/build` consumes `shared` RAM).
- **Stage-by-Stage Empirical Memory Trace:**
  1. Cleaned `/root/.bun`, `/root/.npm` + installed OpenJDK 17 (`openjdk-17-jdk-headless`): `3,013 MiB` RAM available.
  2. Installed Android SDK (`platforms;android-36`, `build-tools;36.0.0`, `platform-tools`, later AGP 8.7.3 auto-added `build-tools;34.0.0` = `424 MiB` total SDK): `2,561 MiB` available (`shared: 1,039 MiB`). Note: container control-plane (`control-plane-api`) automatically respawns `npm run dev` + `vite` + `esbuild` (~`600 MiB` RSS) whenever port 3000 stops.
  3. Ran Gradle `:app:preDebugBuild` (`-Xmx768m -XX:+UseSerialGC --max-workers=1 --no-daemon`): succeeded (`BUILD SUCCESSFUL in 2m 49s`), `/root/.gradle` grew to `915 MiB`, RAM available dropped to `1,411 MiB` (`225 MiB` during Gradle daemon exit).
  4. Ran Gradle `:app:processDebugResources` (`-Xmx640m -XX:MaxMetaspaceSize=224m -XX:+UseSerialGC`): succeeded (`BUILD SUCCESSFUL in 1m 20s`, `RES_EXIT=0`), `/root/.gradle` grew to `1.1 GiB`, RAM available dropped to `1,088 MiB` (`shared: 2,497 MiB` out of `4,096 MiB`).
  5. Ran Gradle `:app:kspDebugKotlin` (`-Xmx576m -XX:MaxMetaspaceSize=224m -XX:+UseSerialGC -Dkotlin.compiler.execution.strategy=in-process`): downloading Room/KSP/Kotlin dependencies + running Gradle client (`~64m`) + Single-Use Daemon + KSP inside `1,088 MiB` exceeded `4,096 MiB` (`0` swap) and OOM-rebooted the container (~15s after start), clearing ephemeral `/usr/lib/jvm`, `/opt/android-sdk`, and `/root/.gradle`.
- **Static Plugin Inventory Captured for Phase 2 (`7` files in `native/.../plugins/`):**
  - `PluginArchiveAndS2Validator.kt` (`PluginArchiveValidator`, `S2*` schema/normalizer)
  - `PluginDraftImporter.kt` (`AiDraftFileEntry`, `AiDraftEnvelope`, `AiDraftValidationPreview`, `PluginDraftImporter`)
  - `PluginExportContext.kt` (`PluginAvailabilityRegistry`, `PluginValidationErrorCatalog`, `PluginExportContextGenerator`)
  - `PluginLifecycleAndRuntime.kt` (`PluginTextSanitizer`, `PluginScreenStateMachine`, `PluginSlotRenderer`, `PluginDataTransferManager`, `PluginLifecycleManager`, `PluginTestRunner`)
  - `PluginSchemaAndProfile.kt` (`PluginPackageValidator`, `PluginImporter`, `IsolatedPluginStore`, `PluginInterpreter`, `PluginVisualEditorEngine`, `PluginContextPackGenerator`)
  - `PluginTier2DomainEngine.kt` (`PluginTier2SearchEngine`, `PluginWikiLinkEngine`, `DeterministicRuleDistiller`, `Tier2ReferencePluginFactory`)
  - `PluginVisualBuilderContracts.kt` (`PluginVisualBuilderEngine`, `Builder*`, `PreExportGateReport`)

---

## 3. Recommended Unblock Path for Native Phases 2–5
- **Run Native Gradle Phases (`:app:compileDebugKotlin`, `:app:testDebugUnitTest`, `:app:lintDebug`, `:app:assembleDebug`) in a container/runner with >= 8 GiB RAM (or persistent disk-backed `/root/.gradle` + swap / GitHub Actions runner `.github/workflows/build-apk.yml`)**, because AGP 8.7.3 + Kotlin 2.0.21 + KSP + Compose + Robolectric requires >1.5 GiB disk caches plus ~1.5–2.5 GiB live JVM heap, exceeding this 4 GiB RAM-backed tmpfs sandbox.
