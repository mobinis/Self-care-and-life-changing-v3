# Milestone 6 Part 1: Advanced Analytics, Dual-Presentation SVG Charts & Heatmap Preservation

Implementation blueprint for executing **Milestone 6 Part 1 (BQ-018 & BQ-019)** of the BloomQuest Life Operating System, strictly honoring the confirmed two-part roadmap split.

---

## User Review & Critical Decisions

> [!IMPORTANT]
> The user confirmed the following architectural and visual decisions:
> - **Two-Part Delivery**: Part 1 delivers **Milestone 6 Analytics & Visual Charts (BQ-018 & BQ-019)**. Part 2 will deliver **Milestone 6 Guided Reviews (BQ-020)** and **Milestone 7 Safeguards & Backups (BQ-021)**.
> - **Dual-Presentation Charts**: Both **Minimalist Glass Cards with tap-to-inspect tooltips** and **High-Density 7D vs 30D Comparison** will be implemented, equipped with a seamless 1-tap view switcher.
> - **Zero Heatmap Regression**: The existing 28-day habit matrix and calisthenics muscle heatmaps are preserved without modification to their data sources.

---

## 1. Overview & Core Concept

- **What It Delivers**: Transforms the **Insights / Stats Sanctuary** (`StatsScreen.tsx` / `VisualAnalyticsView.tsx`) into an interconnected personal intelligence hub. Users can inspect where their time and energy actually went versus what was planned, track category balance, and observe correlation trends between habit execution and mood.
- **Target Experience**: Offline-first, fast-rendering data visualization with zero third-party charting libraries (pure SVG math) to preserve sub-second APK execution and zero-network privacy.
- **Core Value**: Turns raw time-block executions, completed habit nodes, and transformation logs into actionable self-knowledge without cognitive clutter.

---

## 2. User Experience & Visual Design

### Key User Flows

1. **Viewing Personal Intelligence**: User navigates to the **Insights** tab (`activeTab === 'insights'`).
2. **Dual-Presentation Toggle**:
   - **Minimalist Mode**: Displays uncluttered, airy translucent glass cards for Category Time Allocation (interactive Donut), Planned vs. Actual Execution (Dual-Bar), and Energy Balance (Segmented Distribution). Tapping any SVG segment surfaces an instant inline tooltip with exact hours and percentages.
   - **High-Density Mode**: Switches to a compact comparative cockpit displaying simultaneous 7-Day vs. 30-Day performance bars, variance metrics ($\Delta\%$), and tabular figure lists.
3. **Preserved Heatmap Matrix**: Scrolling down reveals the preserved 28-day Habit Matrix and Calisthenics Muscle Heatmap, completely intact and visually harmonized.

### Visual Identity & Theme

- **Design Language**: Modern Glass OS (translucent slate surfaces, subtle hairline borders, emerald `#34D399`, amber `#E5A93C`, cyan `#06B6D4`, violet `#8B5CF6`).
- **Typography & Tabular Numerals**: Strict application of `font-mono` / `tabular-nums` across all durations, percentages, and timestamps to eliminate layout shift.
- **Anti-Slop Discipline**: Zero static pill capsules for metadata; clean unboxed labels with subtle hairline dividers; no artificial cockpit scoreboards.

---

## 3. Key Product Decisions & Trade-Offs

- **Decision 1: Native SVG Charts vs. Heavy Charting Libraries (Chart.js / Recharts)**
  - *Chosen Approach*: Lightweight, custom React SVG components with mathematical arc and polyline generators.
  - *Why*: Eliminates 200KB+ of dependency bloat, guarantees 100% offline APK compatibility, and enables pixel-perfect Tailwind theme token integration.
- **Decision 2: Dual-Presentation Architecture (Minimalist vs. High-Density)**
  - *Chosen Approach*: Segmented toggle persisted in local view state allowing instant switching without refetching or recalculating underlying data.
  - *Why*: Directly satisfies the user's requirement to combine clean minimalist focus with deep comparative density.
- **Decision 3: Preserving Legacy Heatmaps (BQ-018 Mandate)**
  - *Chosen Approach*: New analytical engines query `connectedTimeBlocks`, `connectedTasks`, and `ev` habit logs alongside legacy structures, ensuring `MultiHeatMapMatrix` and `BodyMuscleHeatmap` continue receiving their native props without schema disruption.

---

## 4. Technical Architecture & Data Strategy

### System Layout Diagram

```text
┌────────────────────────────────────────────────────────────────────────┐
│                        AppState (Schema v20)                           │
│  ├── connectedTimeBlocks[]  (Scheduled/Actual Duration & Category)    │
│  ├── connectedTasks[]       (Status, Energy Level, Priority)           │
│  ├── nodes[] & ev[]         (Habits, Streaks & Daily Checks)          │
│  └── j[]                    (Daily Reflection Entries & Mood Ratings)  │
└───────────────────────────────────┬────────────────────────────────────┘
                                    │
                                    ▼
┌────────────────────────────────────────────────────────────────────────┐
│             src/utils/analytics.ts (Aggregation Engine)                │
│  ├── computePlannedVsActualTime(timeBlocks, dateRange)                 │
│  ├── computeCategoryDistribution(timeBlocks, dateRange)                │
│  ├── computeEnergyLevelDistribution(tasks, timeBlocks)                 │
│  └── computeHabitMoodCorrelation(ev, j, dateRange)                     │
└───────────────────────────────────┬────────────────────────────────────┘
                                    │
                                    ▼
┌────────────────────────────────────────────────────────────────────────┐
│           VisualAnalyticsView.tsx (Insights / Stats Hub)               │
│  ┌──────────────────────────────────────────────────────────────────┐  │
│  │ View Switcher: [ Minimalist Glass Cards ] [ High-Density 7D/30D ]│  │
│  └──────────────────────────────────┬───────────────────────────────┘  │
│                                     │                                  │
│         ┌───────────────────────────┴──────────────────────────┐       │
│         ▼                                                      ▼       │
│  [ Minimalist View ]                                  [ Density View ] │
│  ├── SVG Donut Chart (Categories)                     ├── 7D vs 30D    │
│  ├── SVG Dual-Bar Chart (Planned/Actual)              │   Comparative  │
│  ├── Segmented Bar (Energy Distribution)              │   Grid & Deltas│
│  └── Tap-to-Inspect Tooltips                          └── Tabular List │
│                                                                        │
│  ════════════════════════════════════════════════════════════════════  │
│  Preserved Historical Heatmaps:                                        │
│  ├── MultiHeatMapMatrix.tsx (28-day habit consistency matrix)          │
│  └── BodyMuscleHeatmap.tsx  (Calisthenics muscle activation sets)      │
└────────────────────────────────────────────────────────────────────────┘
```

### Component & Task Mapping

1. **`src/utils/analytics.ts` (BQ-018 Engine)**:
   - Pure, deterministic aggregation queries over `connectedTimeBlocks`, `connectedTasks`, `nodes`, and `j` (journal reflections).
   - Time calculations formatted in minutes and converted to clean display strings (`Xh Ym`).
2. **`src/components/analytics/AnalyticsCharts.tsx` (BQ-019 SVG Charting)**:
   - `CategoryDonutChart`: Computes SVG viewBox circumference arc lengths with hover/tap focus slice state.
   - `PlannedVsActualBarChart`: Renders side-by-side SVG rounded bars for planned vs. completed minutes.
   - `HabitMoodTrendChart`: Smooth SVG polyline with gradient area fill tracking weekly habit consistency vs. evening mood.
   - `EnergyDistributionBar`: Segmented horizontal capacity bar illustrating high/medium/low/recovery workload.
3. **`src/components/analytics/VisualAnalyticsView.tsx` (Integrated Presentation)**:
   - Adds the top segmented view controller: `Minimalist` vs. `High-Density`.
   - Embeds interactive metric inspection cards.
   - Retains `MultiHeatMapMatrix` and `BodyMuscleHeatmap`.
4. **Automated Unit Testing (`tests/bq-018-019-analytics-charts.test.ts`)**:
   - Comprehensive test suite validating math accuracy for category distributions, planned vs. actual time ratios, and SVG arc percentages.

---

## 5. Scope for Part 2 (Next Turn)

Once Part 1 is compiled and verified, Part 2 will implement:
- **`BQ-020` — Connect weekly and monthly reviews**: Guided reflection wizard aggregating focus hours, completed transformation domain goals, habit streaks, and Calisthenics personal bests into an exportable review record.
- **`BQ-021` — Verify backup, restore, export, privacy and offline operation**: Full JSON export/import with schema validation, encrypted PIN lock, zero-cloud verification, and hardware persistence integrity checks.

---

## 6. Part 1 Completion & Verification Record

- [x] **BQ-018 Engine Aggregations**: Implemented `computePlannedVsActualExecution`, `computeCategoryAllocation`, `computeEnergyAllocation`, `computeHabitMoodTrendSeries`, and `computeComparativeMetrics` in `src/utils/analytics.ts`.
- [x] **BQ-019 Pure SVG Charts**: Implemented `CategoryDonutChart`, `PlannedVsActualBarChart`, `HabitMoodTrendChart`, `EnergyDistributionBar`, and `Comparative7d30dGrid` in `src/components/analytics/AnalyticsCharts.tsx`.
- [x] **Dual Presentation Mode**: Added 1-tap style switcher (`Minimalist Cards` vs `High-Density 7D/30D`) in `src/components/analytics/VisualAnalyticsView.tsx` with tap-to-inspect tooltips and preserved heatmaps.
- [x] **Automated Unit Testing**: 85/85 tests passing across 14 test suites (`npm test`).
- [x] **Compilation & Linting**: 0 TypeScript errors (`tsc --noEmit`), clean production build (`npm run build`).
- [x] **Part 2 Ready**: BQ-020 (Reviews) and BQ-021 (Safeguards/Backups) queued for Part 2 execution.

