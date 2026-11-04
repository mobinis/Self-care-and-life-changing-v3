# BloomQuest Changelog

All notable changes, bug fixes, and feature additions to BloomQuest are documented here.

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
