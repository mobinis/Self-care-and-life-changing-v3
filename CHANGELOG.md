# BloomQuest / Cairn Changelog

> **DOCUMENTED-CONFLICT & RECONCILIATION NOTE (2026-11-29):**  
> All historical changelog entries below are preserved verbatim. Note that current `native/app/build.gradle.kts` sets **`versionCode = 36`** (line 18 below cites `35`), `0` `.apk` binaries exist locally on disk (only `.apk.sha256` sidecars exist), `scripts/package_deliverables.py` was later updated so it no longer writes into frozen `app/`, and `docs/NATIVE_PARITY_AND_RELEASE_GUIDE.md` is archived in `docs/archive/docs-legacy/`. See [`docs/CURRENT_ANDROID_RELEASE.md`](docs/CURRENT_ANDROID_RELEASE.md) and [`docs/CURRENT_KNOWN_LIMITATIONS.md`](docs/CURRENT_KNOWN_LIMITATIONS.md) for current facts.

All notable changes, bug fixes, and feature additions to BloomQuest / Cairn are documented here.

## [Version 3.5.0] - 2026-11-27

### 🎨 Ink & Ember Design System (Chunks 0–5 Complete)
- **Full-Codebase Semantic Token Sweep**: Migrated all 132 source modules in `src/` to unified **Ink & Ember** tokens (`--bg`, `--surface`, `--surface-raised`, `--surface-sunken`, `--line`, `--line-strong`, `--text`, `--text-2`, `--primary`, `--on-primary`, `--ember`, `--ember-soft`, `--ember-text`, `--ok`, `--warn`, `--danger`), zero decorative gradients, zero `backdrop-blur`, zero `font-black`, and zero `rounded-3xl` pills.
- **3 Light + Dark Presets**: Consolidated theme presets into `ink_ember_default`, `editorial_paper`, and `compact_grid` with live `data-theme="light"|"dark"` syncing.
- **Time Blocking 4-Tab Consolidation**: Streamlined 10+ views into 4 canonical tabs (`Today`, `Timeline`, `Review`, `Week`) with proportional 24h Day Rhythm Strip, overlap-safe unplanned subtraction, cross-app Later tray, and Focus Session logging.

### 🧠 Peer-Reviewed Science & Research Engines (`docs/research/RESEARCH_REGISTER.md`)
- **Habit Automaticity (Lally et al., 2010)**: 66-day exponential saturation curve ($A(d) = 1 - e^{-d/22}$) with single-miss resilience.
- **Implementation Intentions (Gollwitzer & Sheeran, 2006)**: Explicit `If [Anchor Cue] -> Then [Action]` behavioral planning.
- **Offline CBT Pattern & Affect Labeling (Beck 1976 / Burns 1980 / Lieberman 2007)**: 8 local distortion classifiers paired with 8 one-tap RVLPFC affect-labeling chips.
- **Ultradian Restorative Breaks (Kleitman 1963 / Ariga & Lleras 2011)**: Scaled recovery prompts inside `FocusSessionModal`.
- **SDT 4-Pillar Equilibrium Radar (Deci & Ryan, 2000)**: Strict zero-baseline scoring weighted by active pillar coverage (`Learn`, `Build`, `Body`, `Mind`).
- **Native Kotlin Parity (`native/`)**: Migrated official `native/` Compose app (`io.github.mobinis.cairn`, `versionCode 35`, `versionName 3.5.0`) to Ink & Ember tokens/3-preset consolidation (`ink_ember_default`, `editorial_paper`, `compact_grid`), moved Practice Progression to `InsightsScreen.kt`, wired Lally automaticity + Gollwitzer cues in `TodayScreen.kt`, Lieberman affect labeling + Beck/Burns CBT checker in `ReflectScreen.kt`, Kleitman break advice in `FocusSessionModal`, and enforced zero-baseline SDT radar scoring in `AnalyticsAndReviewEngine.kt`.

### 📦 Clean Release Pipeline & Verification
- Purged 16 MB+ stale ZIP bloat from Android assets and legacy archives in `public/downloads/`.
- Built, R8-minified, ZIP-aligned, and PKCS12-signed **`Cairn-v3.5.0-release.apk`** and **`Cairn-v3.5.0-debug.apk`** directly from `native/` using OpenJDK 17 + Android SDK 36, verified via `apksigner` and `aapt2`.
- Updated `/api/apk-status`, `/downloads/*`, `ApkExportModal.tsx`, `scripts/package_deliverables.py`, and `.github/workflows/native.yml` to serve verified `native/` APK binaries and live Gofile mirrors (`docs/NATIVE_PARITY_AND_RELEASE_GUIDE.md`).

---

## [Version 1.9.0] - 2026-11-04

### 📊 Milestone 6 Part 1: Advanced Analytics & Pure SVG Chart Suite
- **Extended Analytics Queries (`src/utils/analytics.ts`)**:
  - `computePlannedVsActualExecution`: Aggregates planned vs completed actual focus minutes, adherence ratio, and daily execution series.
  - `computeCategoryAllocation`: Categorizes time blocks into deep-work, learning, fitness, mindfulness, recovery, admin, personal, and spiritual with normalized percentage distribution.
  - `computeEnergyAllocation`: Evaluates workload capacity distribution across High, Medium, Low, and Recovery tiers.
  - `computeHabitMoodTrendSeries`: Correlates daily habit completion counts against evening reflection mood ratings.
  - `computeComparativeMetrics`: Normalizes 7-day velocity versus 30-day baseline average with percentage deltas ($\Delta\%$).
- **Interactive Pure SVG Charting Suite (`src/components/analytics/AnalyticsCharts.tsx`)**:
  - `CategoryDonutChart`: Interactive SVG donut with stroke-dasharray math, center focus readout, and tap-to-inspect category legend.
  - `PlannedVsActualBarChart`: Dual grouped vertical SVG bars (planned vs actual) with tap-to-inspect inspection cards.
  - `HabitMoodTrendChart`: Smooth SVG polyline with gradient area fill tracking habit check-in frequency and mood points.
  - `EnergyDistributionBar`: Segmented capacity bar with percentage badges and energy level dots.
  - `Comparative7d30dGrid`: High-density cockpit grid displaying side-by-side 7-day vs 30-day comparative metrics and progress ratio indicators.
- **Dual Presentation Switcher (`src/components/analytics/VisualAnalyticsView.tsx`)**:
  - 1-tap style switcher toggling between **Minimalist Cards** (clean glass cards with tap-to-inspect tooltips) and **High-Density 7D/30D** (cockpit comparison with normalized delta percentages).
  - Preserved 100% of rolling 98-day cross-domain heatmap, 28-day habit matrix, calisthenics muscle heatmaps, and 4-pillar polar radar chart.
- **Verification**:
  - 85/85 unit tests passing across 14 test suites (`npm test`).
  - Strict TypeScript check passing with 0 errors (`tsc --noEmit`).
  - Production build successful (`npm run build`).

---

## [Version 1.6.0-native] - 2026-11-01

### 🚀 Major Milestone: Full Native Android APK Compiled & Installed
- **Installed Native Build Environment**:
  - Configured OpenJDK 17 (`openjdk-17-jdk-headless`).
  - Installed Android Command Line Tools (`cmdline-tools/latest`) and Android Platform 35 (`platforms;android-35`, `build-tools;35.0.0`).
- **Resolved Kotlin & Android Build Issues**:
  - Added `androidx.webkit:webkit:1.12.1` dependency in `app/build.gradle.kts`.
  - Configured Java target compatibility to Java 17 (`sourceCompatibility = JavaVersion.VERSION_17`, `jvmTarget = "17"`).
  - Resolved duplicate `SageGreenPrimary` declarations in `ui/theme/Color.kt`.
  - Added dynamic resource lookup for `default_web_client_id` in `FirestoreSyncRepository.kt`.
  - Restored `ForestSage900` reference in `Color.kt`.
- **Successful APK Output**:
  - Successfully ran `./gradlew assembleDebug`.
  - Generated full 31.2 MB installable package (`BloomQuest.apk`).
  - Uploaded to direct CDN mirrors with instant 1-tap installation on Samsung / Android devices.

---

## [Version 1.5.0] - Earlier Checkpoint
- **Interactive Habit Dashboard**:
  - Daily habit check-ins with sound effects and confetti celebrations.
  - Urge Surfing module with interactive breathing timer and distress reduction graph.
  - Video and Audio meditation libraries with offline support.
  - Focus mode and Life Sprint progression tracking.
  - PWA offline service worker and local IndexedDB storage.
