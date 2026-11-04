# Part 1 & Part 2 Comprehensive Rework & Deep Integration

Holistic upgrade plan to rework, deepen, and polish **Part 1 (Advanced Analytics, SVG Visualizations & Correlations)** and **Part 2 (Periodic Reviews, Streak Recaps & Enhanced Data Safeguards)** into a unified, evidence-based personal operating system.

---

## User Review & Critical Decisions

> [!IMPORTANT]
> The user confirmed the following requirements:
> - **Part 1 Scope (Analytics & Charts)**: Incorporate (1) Interactive date range filters (7D, 14D, 30D, 90D), (2) New SVG chart types including Radial Capacity Gauges & Multi-Axis Radar overlay, and (3) Deeper multivariate correlations connecting habit completion, circadian sleep consistency, and evening mood.
> - **Part 2 Scope (Reviews & Safeguards)**: Incorporate (1) Automated review schedule reminder banners & 4-week streak recaps, and (3) Enhanced multi-slot snapshot preview inspection and pre-restore side-by-side entity diffing.
> - **Visual Presentation**: Balanced glass cards with collapsible detail sections, unboxed metadata with typographic separators (`·`), and strict tabular numerals.

---

## 1. Overview & Core Concept

- **What It Delivers**:
  - **Part 1 Analytics Rework**: Upgrades `VisualAnalyticsView.tsx` and `src/utils/analytics.ts` from fixed time windows into a dynamic analytical engine. Users can toggle time horizons (7 Days, 14 Days, 30 Days, 90 Days, or custom), inspect interactive radial completion gauges, and explore statistical correlations linking circadian screen curfews/sleep windows with daily focus duration and evening mood uplift.
  - **Part 2 Reviews & Safeguards Rework**: Enhances `ReflectScreen.tsx`, `ReviewWizardModal.tsx`, and `DataSafeguardsHub.tsx` with automated review due notifications, rolling 4-week streak consistency recaps, and a rich snapshot inspector modal that visualizes the exact contents and entity diffs of any saved backup before restoring.
- **Target Experience**: 100% offline-first, fast SVG rendering with zero external charting libraries, preserving sub-second execution on mobile devices.

---

## 2. User Experience & Visual Design

### Key User Flows

1. **Analytics Hub (`StatsScreen.tsx` / `VisualAnalyticsView.tsx`)**:
   - **Time Horizon Selector**: Quick-tap segmented controller (`7D`, `14D`, `30D`, `90D`) dynamically updates all SVG arcs, dual-bars, and polyline trends.
   - **Radial Goal & Consistency Gauges**: SVG circular progress meters illustrating Daily Focus Target % and Weekly Habit Consistency % with animated SVG stroke dashoffsets.
   - **Circadian & Habit-Mood Correlation Matrix**: Visual correlation cards ranking habits and circadian curfew adherence by their empirical impact on next-day energy and evening mood.
2. **Review Synthesis & Schedule Banners (`ReflectScreen.tsx`)**:
   - **Review Due Banner**: When the current week or month review is due (or past due), a quiet non-coercive glass banner prompts: `"Your weekly reflection is ready for synthesis (+50 XP)"`.
   - **4-Week Streak Recap**: Compact calendar grid displaying rolling 28-day streak momentum across all active pillars.
   - **4-Step Synthesis Wizard**: Quantitative snapshot with custom range override, qualitative breakthroughs, friction tagging, and forward commitments.
3. **Snapshot Inspection & Diffing (`DataSafeguardsHub.tsx`)**:
   - **Inspect Snapshot Button (`👁️ Inspect`)**: Opens a modal showing the exact snapshot timestamp, schema version, and side-by-side comparison table between the current state and the snapshot.
   - **Safeguard Confirmation**: Pre-restore safety snapshots taken automatically before applying any restored state.

### Visual Identity & Theme
- **Surface**: Modern Glass OS (`#1E241B` dark slate / `#F4F7F2` warm sage light mode).
- **Typography**: Clean display text paired with `tabular-nums` / `font-mono` for all metrics, percentages, and timestamps.
- **Collapsible Cards**: Each major analytics and review module features a clean collapsible header with chevron toggle to let users tailor dashboard density.

---

## 3. Key Product Decisions & Trade-Offs

- **Decision 1: Native SVG Radial Gauges vs External Canvas**:
  - *Chosen Approach*: Lightweight mathematical SVG circles (`2 * π * r * (1 - pct)`).
  - *Why*: 0 dependency bloat, resolution-independent scaling across mobile APKs, and seamless integration with Tailwind color tokens.
- **Decision 2: Multivariate Correlation Engine**:
  - *Chosen Approach*: Correlate not only habit completion with mood, but also circadian screen curfew adherence and total deep focus minutes.
  - *Why*: Gives users actionable diagnostic feedback answering *"Why was my mood low on Tuesday?"*
- **Decision 3: Snapshot Inspection Guard**:
  - *Chosen Approach*: Read-only snapshot viewer modal that parses the snapshot's serialized state and renders an entity breakdown diff before the user types `CONFIRM`.
  - *Why*: Prevents accidental overwrites where a user restores an older backup with fewer records.

---

## 4. Technical Architecture & Data Strategy

### System Architecture Diagram

```text
┌─────────────────────────────────────────────────────────────────────────────┐
│                             AppState (Schema v20)                           │
│  ├── connectedTimeBlocks[] (Planned/Actual time, category, energy)          │
│  ├── connectedTasks[]      (Tasks done, domain milestones)                  │
│  ├── nodes[] & ev[]        (Habits, completion timestamps)                  │
│  ├── circadianConfig       (Wake/Bed times, screen curfew)                  │
│  ├── snapshots[]           (10-slot backup state checkpoints)               │
│  └── weeklyReviews[]       (Periodic review history & commitments)          │
└──────────────────────────────────────┬──────────────────────────────────────┘
                                       │
        ┌──────────────────────────────┴─────────────────────────────┐
        ▼                                                            ▼
┌──────────────────────────────────────────────┐ ┌───────────────────────────┐
│     src/utils/analytics.ts (Part 1 Engine)   │ │src/utils/reviewEngine.ts  │
│  ├── computePlannedVsActualExecution(range)  │ │ (Part 2 Engine)           │
│  ├── computeCategoryAllocation(range)        │ ├── aggregateReviewData()   │
│  ├── computeMultivariateCorrelations()       │ ├── checkReviewDueStatus()  │
│  ├── computeRadialGaugeMetrics()             │ └── computeRollingStreak()  │
│  └── computePillarRadarPoints()              └─────────────┬───────────────┘
└──────────────────────┬───────────────────────┘             │
                       │                                     │
                       ▼                                     ▼
┌──────────────────────────────────────────────┐ ┌───────────────────────────┐
│ AnalyticsCharts.tsx & VisualAnalyticsView    │ │ ReviewWizard & History    │
│  ├── Interactive Time Range [7D, 14D, 30D]   │ │  ├── Review Due Banner    │
│  ├── SVG Radial Progress Gauges              │ │  ├── 4-Week Streak Recap  │
│  ├── Category Donut & Dual-Bar Charts        │ │  └── 4-Step Synthesis     │
│  ├── Multi-Axis Pillar Radar Overlay         └─────────────┬───────────────┘
│  └── Preserved Habit/Muscle Heatmaps                       │
└──────────────────────────────────────────────┘             ▼
                                                 ┌───────────────────────────┐
                                                 │ DataSafeguardsHub.tsx     │
                                                 │  ├── Snapshot Inspector   │
                                                 │  ├── Side-by-Side Diff    │
                                                 │  ├── Checksummed Export   │
                                                 │  └── Local PIN Security   │
                                                 └───────────────────────────┘
```

### Component & File Work Plan

1. **Part 1: Analytics Engine & Charts Upgrade**:
   - `src/utils/analytics.ts`:
     - Add `TimeHorizon` type (`'7d' | '14d' | '30d' | '90d'`).
     - Add `computeRadialGaugeMetrics` calculating daily focus target % and habit adherence %.
     - Add `computeCircadianMoodCorrelation` evaluating screen curfew compliance vs next-day mood.
   - `src/components/analytics/AnalyticsCharts.tsx`:
     - Add `RadialProgressGauge`: Pure SVG circular meter with animated dashoffset.
     - Add `PillarRadarOverlay`: Interactive multi-axis spider graph with Learn, Build, Body, Mind, and Care axes.
   - `src/components/analytics/VisualAnalyticsView.tsx`:
     - Add time horizon filter bar (`7D`, `14D`, `30D`, `90D`).
     - Integrate collapsible glass cards for Category Allocation, Planned vs Actual, Radial Gauges, Radar Overlay, and Multivariate Correlations.
     - Preserve legacy 28-day matrix and muscle heatmaps intact.

2. **Part 2: Reviews & Data Safeguards Upgrade**:
   - `src/utils/reviewEngine.ts`:
     - Add `isReviewDue(state, periodType)` evaluating days elapsed since last review.
     - Add `computeRollingStreakRecap(state, days)` returning 28-day pillar adherence map.
   - `src/components/reviews/ReviewHistoryList.tsx` & `ReflectScreen.tsx`:
     - Add prominent `ReviewDueBanner` with 1-tap launcher into the review wizard.
     - Add `RollingStreakRecapCard` illustrating recent daily consistency.
   - `src/components/settings/DataSafeguardsHub.tsx`:
     - Add `SnapshotInspectorModal`: Allows viewing any saved snapshot's detailed entity count, XP, date, and comparison diff against live state before restoring.
     - Ensure pre-restore backup snapshot is automatically created before any restore action.

3. **Automated Unit Testing & Verification**:
   - `tests/bq-020-021-reviews-safeguards.test.ts` & `tests/bq-018-019-analytics-charts.test.ts`:
     - Test time horizon filtering and radial gauge math.
     - Test circadian-mood correlation calculation.
     - Test review due date evaluation and snapshot inspector diffing.
     - Verify full suite passes (`npm test`), 0 TypeScript errors (`tsc --noEmit`), and clean production build (`npm run build`).

---

## 5. Verification & Acceptance Criteria

- [ ] All 4 time horizons (`7D`, `14D`, `30D`, `90D`) dynamically update chart metrics without layout shift.
- [ ] SVG Radial Progress Gauges render correctly with tabular percentages.
- [ ] Circadian screen curfew adherence is statistically correlated with evening mood.
- [ ] Review due reminder banner appears when reviews are due, with 1-tap wizard launch.
- [ ] Snapshot Inspector Modal allows deep-inspecting snapshots and side-by-side entity diffs.
- [ ] `npm test` passes 100% of unit tests.
- [ ] `compile_applet` succeeds with 0 compiler errors.
