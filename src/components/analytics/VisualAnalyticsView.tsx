import React, { useState, useMemo } from 'react';
import { useApp } from '../../context/AppContext';
import {
  ActivityRecord,
  MeasurableTarget,
  WorkoutSessionRecord,
  ReadingSessionRecord,
  ScreenTimeSessionRecord,
  ImpactDeedRecord
} from '../../types';
import {
  BarChart3,
  Calendar,
  TrendingUp,
  Award,
  Zap,
  Dumbbell,
  BookOpen,
  Smartphone,
  Heart,
  Compass,
  ArrowUpRight,
  ArrowDownRight,
  CheckCircle2,
  Clock,
  Info,
  ChevronRight,
  Share2,
  Copy,
  Target,
  BarChart2,
  LayoutGrid,
  Activity
} from 'lucide-react';
import { DateUtils } from '../../utils/dateUtils';
import { soundManager } from '../../utils/soundHaptics';
import {
  computePlannedVsActualExecution,
  computeCategoryAllocation,
  computeEnergyAllocation,
  computeHabitMoodTrendSeries,
  computeComparativeMetrics,
  computeRadialGaugeMetrics,
  computeMultiAxisPillarRadar,
  computeMultivariateCorrelations,
  analyzeFrictionPatterns
} from '../../utils/analytics';
import {
  CategoryDonutChart,
  PlannedVsActualBarChart,
  HabitMoodTrendChart,
  EnergyDistributionBar,
  Comparative7d30dGrid,
  RadialGaugeCluster,
  PillarRadarOverlay,
  MultivariateCorrelationsCard
} from './AnalyticsCharts';

type TimeframeOption = '7d' | '14d' | '30d' | '90d' | 'all';
type HeatmapDomain = 'all' | 'workout' | 'reading' | 'digital' | 'impact' | 'habit';
type ChartPresentation = 'minimalist' | 'density';

export const VisualAnalyticsView: React.FC = () => {
  const { state, showToast } = useApp();

  const [timeframe, setTimeframe] = useState<TimeframeOption>('30d');
  const [heatmapDomain, setHeatmapDomain] = useState<HeatmapDomain>('all');
  const [selectedHeatmapDate, setSelectedHeatmapDate] = useState<string | null>(null);
  const [chartPresentation, setChartPresentation] = useState<ChartPresentation>('minimalist');

  const today = DateUtils.todayStr();

  // 1. Calculate Timeframe Bounds
  const daysCount = useMemo(() => {
    switch (timeframe) {
      case '7d': return 7;
      case '14d': return 14;
      case '30d': return 30;
      case '90d': return 90;
      case 'all': return 180;
    }
  }, [timeframe]);

  const startDateStr = useMemo(() => DateUtils.daysAgoStr(daysCount), [daysCount]);

  // Filtered records within timeframe
  const filteredActivities = useMemo(() => {
    return state.activityRecords.filter(a => a.date >= startDateStr && a.date <= today);
  }, [state.activityRecords, startDateStr, today]);

  const filteredWorkouts = useMemo(() => {
    return state.workoutSessions.filter(w => w.date >= startDateStr && w.date <= today);
  }, [state.workoutSessions, startDateStr, today]);

  const filteredReading = useMemo(() => {
    return state.readingSessions.filter(r => r.date >= startDateStr && r.date <= today);
  }, [state.readingSessions, startDateStr, today]);

  const filteredScreenTime = useMemo(() => {
    return (state.screenTimeSessions || []).filter(s => s.date >= startDateStr && s.date <= today);
  }, [state.screenTimeSessions, startDateStr, today]);

  const filteredImpact = useMemo(() => {
    return (state.impactDeeds || []).filter(i => i.date >= startDateStr && i.date <= today);
  }, [state.impactDeeds, startDateStr, today]);

  // 2. High-Level Aggregates
  const totalActiveMinutes = useMemo(() => {
    const fromWorkouts = filteredWorkouts.reduce((acc, w) => acc + (w.durationMinutes || 0), 0);
    const fromReading = filteredReading.reduce((acc, r) => acc + (r.durationMinutes || 0), 0);
    const fromActs = filteredActivities
      .filter(a => a.domain !== 'workout' && a.domain !== 'reading')
      .reduce((acc, a) => acc + (a.durationMinutes || 0), 0);
    return fromWorkouts + fromReading + fromActs;
  }, [filteredWorkouts, filteredReading, filteredActivities]);

  const totalPagesRead = useMemo(() => {
    return filteredReading.reduce((acc, r) => acc + (r.pagesRead || 0), 0);
  }, [filteredReading]);

  const totalDeedsCount = filteredImpact.length;
  const totalWorkoutsCount = filteredWorkouts.length;

  // 4. Rolling Heatmap Grid (Last 14 weeks = 98 days)
  const heatmapData = useMemo(() => {
    const totalDays = 98; // 14 weeks
    const todayObj = new Date();
    // Find current day of week (0 Sun, 1 Mon... 6 Sat). We want Mon=0, Sun=6
    const dayOfWeek = (todayObj.getDay() + 6) % 7; 
    // Align so the grid ends on the end of current week or today
    const days: {
      date: string;
      count: number;
      intensity: 0 | 1 | 2 | 3 | 4;
      details: {
        workouts: number;
        readingPages: number;
        digitalMins: number;
        impactDeeds: number;
        habits: number;
        mood?: number;
      };
    }[] = [];

    // Map out date counts
    for (let i = totalDays - 1; i >= 0; i--) {
      const dateStr = DateUtils.daysAgoStr(i);
      
      const dayWorkouts = state.workoutSessions.filter(w => w.date === dateStr);
      const dayReading = state.readingSessions.filter(r => r.date === dateStr);
      const dayDigital = (state.screenTimeSessions || []).filter(s => s.date === dateStr);
      const dayImpact = (state.impactDeeds || []).filter(d => d.date === dateStr);
      const dayHabits = state.ev.filter(e => e.d === dateStr);
      const dayJournal = state.jr.find(j => j.d === dateStr);

      let count = 0;
      if (heatmapDomain === 'all') {
        count = dayWorkouts.length + dayReading.length + dayImpact.length + (dayHabits.length > 0 ? 1 : 0);
      } else if (heatmapDomain === 'workout') {
        count = dayWorkouts.length;
      } else if (heatmapDomain === 'reading') {
        count = dayReading.reduce((a, b) => a + b.pagesRead, 0) > 0 ? dayReading.length : 0;
      } else if (heatmapDomain === 'digital') {
        count = dayDigital.length;
      } else if (heatmapDomain === 'impact') {
        count = dayImpact.length;
      } else if (heatmapDomain === 'habit') {
        count = dayHabits.length;
      }

      let intensity: 0 | 1 | 2 | 3 | 4 = 0;
      if (count === 1) intensity = 1;
      else if (count === 2) intensity = 2;
      else if (count >= 3 && count < 5) intensity = 3;
      else if (count >= 5) intensity = 4;

      days.push({
        date: dateStr,
        count,
        intensity,
        details: {
          workouts: dayWorkouts.length,
          readingPages: dayReading.reduce((a, b) => a + b.pagesRead, 0),
          digitalMins: dayDigital.reduce((a, b) => a + b.durationMinutes, 0),
          impactDeeds: dayImpact.length,
          habits: dayHabits.length,
          mood: dayJournal?.m
        }
      });
    }

    return days;
  }, [state, heatmapDomain]);

  // Selected date details
  const activeDateInfo = useMemo(() => {
    if (!selectedHeatmapDate) return null;
    return heatmapData.find(d => d.date === selectedHeatmapDate) || null;
  }, [selectedHeatmapDate, heatmapData]);

  // 5. Cross-Domain Behavioral Correlations Engine
  const correlations = useMemo(() => {
    // 1. Workout vs Mood
    let workoutDaysMoodSum = 0;
    let workoutDaysCount = 0;
    let restDaysMoodSum = 0;
    let restDaysCount = 0;

    // 2. High Screen Time vs Mood
    let highScreenMoodSum = 0;
    let highScreenCount = 0;
    let lowScreenMoodSum = 0;
    let lowScreenCount = 0;

    // 3. Impact Deeds vs Mood
    let deedDaysMoodSum = 0;
    let deedDaysCount = 0;
    let noDeedDaysMoodSum = 0;
    let noDeedDaysCount = 0;

    state.jr.forEach(j => {
      const hasWorkout = state.workoutSessions.some(w => w.date === j.d);
      if (hasWorkout) {
        workoutDaysMoodSum += j.m;
        workoutDaysCount++;
      } else {
        restDaysMoodSum += j.m;
        restDaysCount++;
      }

      const screenMinutes = (state.screenTimeSessions || [])
        .filter(s => s.date === j.d)
        .reduce((acc, s) => acc + s.durationMinutes, 0);

      if (screenMinutes >= 45) {
        highScreenMoodSum += j.m;
        highScreenCount++;
      } else {
        lowScreenMoodSum += j.m;
        lowScreenCount++;
      }

      const hasDeed = (state.impactDeeds || []).some(d => d.date === j.d);
      if (hasDeed) {
        deedDaysMoodSum += j.m;
        deedDaysCount++;
      } else {
        noDeedDaysMoodSum += j.m;
        noDeedDaysCount++;
      }
    });

    const hasWorkoutSample = workoutDaysCount > 0 && restDaysCount > 0;
    const workoutAvg = workoutDaysCount > 0 ? Number((workoutDaysMoodSum / workoutDaysCount).toFixed(1)) : null;
    const restAvg = restDaysCount > 0 ? Number((restDaysMoodSum / restDaysCount).toFixed(1)) : null;
    const workoutMoodDelta = workoutAvg !== null && restAvg !== null ? Number((workoutAvg - restAvg).toFixed(2)) : null;
    const workoutDeltaPercent = workoutMoodDelta !== null ? Math.round((workoutMoodDelta / 5) * 100) : null;

    const hasScreenSample = highScreenCount > 0 && lowScreenCount > 0;
    const highScreenAvg = highScreenCount > 0 ? Number((highScreenMoodSum / highScreenCount).toFixed(1)) : null;
    const lowScreenAvg = lowScreenCount > 0 ? Number((lowScreenMoodSum / lowScreenCount).toFixed(1)) : null;
    const screenMoodDelta = lowScreenAvg !== null && highScreenAvg !== null ? Number((lowScreenAvg - highScreenAvg).toFixed(2)) : null;
    const screenDeltaPercent = screenMoodDelta !== null ? Math.round((screenMoodDelta / 5) * 100) : null;

    const hasDeedSample = deedDaysCount > 0 && noDeedDaysCount > 0;
    const deedAvg = deedDaysCount > 0 ? Number((deedDaysMoodSum / deedDaysCount).toFixed(1)) : null;
    const noDeedAvg = noDeedDaysCount > 0 ? Number((noDeedDaysMoodSum / noDeedDaysCount).toFixed(1)) : null;
    const deedMoodDelta = deedAvg !== null && noDeedAvg !== null ? Number((deedAvg - noDeedAvg).toFixed(2)) : null;
    const deedDeltaPercent = deedMoodDelta !== null ? Math.round((deedMoodDelta / 5) * 100) : null;

    return {
      workout: {
        workoutAvg,
        restAvg,
        delta: workoutMoodDelta,
        deltaPercent: workoutDeltaPercent,
        sampleCount: workoutDaysCount + restDaysCount,
        hasSample: hasWorkoutSample
      },
      screen: {
        lowScreenAvg,
        highScreenAvg,
        delta: screenMoodDelta,
        deltaPercent: screenDeltaPercent,
        sampleCount: highScreenCount + lowScreenCount,
        hasSample: hasScreenSample
      },
      deed: {
        deedAvg,
        noDeedAvg,
        delta: deedMoodDelta,
        deltaPercent: deedDeltaPercent,
        sampleCount: deedDaysCount + noDeedDaysCount,
        hasSample: hasDeedSample
      }
    };
  }, [state]);

  // 6. Measurable Target Velocities & Forecast Projections
  const targetProjections = useMemo(() => {
    return state.measurableTargets.map(target => {
      // Find progress made in the last 7 and 30 days
      const sevenDaysAgo = DateUtils.daysAgoStr(7);
      const thirtyDaysAgo = DateUtils.daysAgoStr(30);

      const recentActs7 = state.activityRecords.filter(a => a.targetId === target.id && a.date >= sevenDaysAgo);
      const recentActs30 = state.activityRecords.filter(a => a.targetId === target.id && a.date >= thirtyDaysAgo);

      const progress7 = recentActs7.reduce((acc, a) => acc + a.value, 0);
      const progress30 = recentActs30.reduce((acc, a) => acc + a.value, 0);

      const dailyVelocity7 = progress7 / 7;
      const dailyVelocity30 = progress30 / 30;
      const chosenVelocity = dailyVelocity7 > 0 ? dailyVelocity7 : (dailyVelocity30 > 0 ? dailyVelocity30 : 0.5);

      const remaining = Math.max(0, target.targetValue - (target.currentProgress ?? 0));
      const daysToComplete = chosenVelocity > 0 ? Math.ceil(remaining / chosenVelocity) : 999;
      const projectedDateStr = daysToComplete < 365 ? DateUtils.daysFromNowStr(daysToComplete) : 'Over 1 year';

      const percent = Math.min(100, Math.round(((target.currentProgress ?? 0) / (target.targetValue || 1)) * 100));

      return {
        target,
        progress7,
        dailyVelocity: chosenVelocity,
        remaining,
        daysToComplete,
        projectedDateStr,
        percent,
        isOnTrack: daysToComplete <= (target.targetDate ? DateUtils.daysBetween(today, target.targetDate) : 60)
      };
    });
  }, [state.measurableTargets, state.activityRecords, today]);

  // 6. Milestone 6 Advanced Analytical Datasets
  const plannedVsActualData = useMemo(() => {
    return computePlannedVsActualExecution(state.connectedTimeBlocks || [], daysCount <= 7 ? 7 : 14);
  }, [state.connectedTimeBlocks, daysCount]);

  const categoryAllocationData = useMemo(() => {
    return computeCategoryAllocation(state.connectedTimeBlocks || [], daysCount);
  }, [state.connectedTimeBlocks, daysCount]);

  const energyAllocationData = useMemo(() => {
    return computeEnergyAllocation(state.connectedTasks || [], state.connectedTimeBlocks || []);
  }, [state.connectedTasks, state.connectedTimeBlocks]);

  const habitMoodTrendData = useMemo(() => {
    return computeHabitMoodTrendSeries(state, daysCount <= 7 ? 7 : 14);
  }, [state, daysCount]);

  const comparativeData = useMemo(() => {
    return computeComparativeMetrics(state);
  }, [state]);

  const radialGaugeMetrics = useMemo(() => {
    return computeRadialGaugeMetrics(state, timeframe === 'all' ? '90d' : timeframe);
  }, [state, timeframe]);

  const pillarRadarData = useMemo(() => {
    return computeMultiAxisPillarRadar(state, timeframe === 'all' ? '30d' : timeframe);
  }, [state, timeframe]);

  const multivariateCorrelations = useMemo(() => {
    return computeMultivariateCorrelations(state, timeframe === 'all' ? '30d' : timeframe);
  }, [state, timeframe]);

  // Copy Analytics Summary to Clipboard
  const handleCopySummary = () => {
    soundManager.playChime('click');
    const text = `📊 Cairn Visual Progress Summary (${timeframe.toUpperCase()})\n` +
      `• Total Active Minutes: ${totalActiveMinutes} mins\n` +
      `• Workouts Completed: ${totalWorkoutsCount}\n` +
      `• Pages Read: ${totalPagesRead}\n` +
      `• Impact Deeds: ${totalDeedsCount}\n` +
      `• Pillar Symmetry: ${pillarRadarData.overallSymmetryScore}%\n` +
      `• Dominant Pillar: ${pillarRadarData.dominantAxis}\n` +
      `• Active Targets: ${targetProjections.filter(t => t.target.status === 'active').length} tracked`;
    navigator.clipboard.writeText(text);
    showToast('Progress summary copied to clipboard! ✨');
  };

  return (
    <div className="flex flex-col gap-5">
      {/* 1. Header & Timeframe Selector Bar */}
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3 p-4 rounded-xl bg-[var(--surface)] border border-[var(--line)]">
        <div>
          <div className="flex items-center gap-2">
            <BarChart3 className="w-5 h-5 text-[var(--ember)]" />
            <h2 className="text-base font-medium tracking-tight text-[var(--text)]">
              Visual Analytics & Equilibrium
            </h2>
            <span className="text-[10px] font-medium px-2 py-0.5 rounded-md bg-[var(--surface-sunken)] text-[var(--text-2)] border border-[var(--line)]">
              My Progress
            </span>
          </div>
          <p className="text-[11px] text-[var(--text-2)] mt-0.5">
            Empirical habit correlations, 5-pillar equilibrium radar &amp; milestone trajectories
          </p>
        </div>

        <div className="flex items-center gap-1.5 flex-wrap">
          {(['7d', '14d', '30d', '90d'] as TimeframeOption[]).map(t => {
            const isSelected = timeframe === t;
            return (
              <button
                key={t}
                type="button"
                onClick={() => {
                  soundManager.playChime('click');
                  setTimeframe(t);
                }}
                className={`px-3 py-1.5 min-h-[44px] rounded-lg text-xs tabular-nums font-medium transition-colors ${
                  isSelected
                    ? 'bg-[var(--primary)] text-[var(--on-primary)]'
                    : 'bg-[var(--surface-sunken)] text-[var(--text-2)] hover:text-[var(--text)] border border-[var(--line)]'
                }`}
              >
                {t.toUpperCase()}
              </button>
            );
          })}

          <button
            type="button"
            onClick={handleCopySummary}
            className="p-2 min-h-[44px] min-w-[44px] flex items-center justify-center rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-[var(--text-2)] hover:text-[var(--text)] transition-colors"
            title="Copy Progress Report"
            aria-label="Copy progress summary"
          >
            <Share2 className="w-4 h-4" />
          </button>
        </div>
      </div>

      {/* 2. Top Aggregate Metric Tiles */}
      <div className="grid grid-cols-2 sm:grid-cols-4 gap-2.5">
        <div className="p-3.5 rounded-xl bg-[var(--surface)] border border-[var(--line)] flex flex-col justify-between">
          <div className="flex items-center justify-between text-[var(--text-2)]">
            <span className="text-[10px] font-medium uppercase tracking-wider">Active Focus</span>
            <Clock className="w-3.5 h-3.5 text-[var(--ember)]" />
          </div>
          <div className="mt-1.5 flex items-baseline gap-1">
            <span className="text-2xl font-medium tabular-nums text-[var(--text)]">
              {totalActiveMinutes}
            </span>
            <span className="text-xs text-[var(--text-2)]">mins</span>
          </div>
          <span className="text-[10px] text-[var(--text-2)] mt-0.5">
            across workouts & reading
          </span>
        </div>

        <div className="p-3.5 rounded-xl bg-[var(--surface)] border border-[var(--line)] flex flex-col justify-between">
          <div className="flex items-center justify-between text-[var(--text-2)]">
            <span className="text-[10px] font-medium uppercase tracking-wider">Pillar Harmony</span>
            <Compass className="w-3.5 h-3.5 text-[var(--primary)]" />
          </div>
          <div className="mt-1.5 flex items-baseline gap-1">
            <span className="text-2xl font-medium tabular-nums text-[var(--text)]">
              {pillarRadarData.overallSymmetryScore}%
            </span>
            <span className="text-xs text-[var(--text-2)]">symmetry</span>
          </div>
          <span className="text-[10px] text-[var(--text-2)] truncate">
            {pillarRadarData.dominantAxis === 'Unstarted'
              ? 'No activity yet'
              : `${pillarRadarData.dominantAxis} dominant`}
          </span>
        </div>

        <div className="p-3.5 rounded-xl bg-[var(--surface)] border border-[var(--line)] flex flex-col justify-between">
          <div className="flex items-center justify-between text-[var(--text-2)]">
            <span className="text-[10px] font-medium uppercase tracking-wider">Total Output</span>
            <Award className="w-3.5 h-3.5 text-[var(--ember)]" />
          </div>
          <div className="mt-1.5 flex items-baseline gap-1">
            <span className="text-2xl font-medium tabular-nums text-[var(--text)]">
              {filteredActivities.length}
            </span>
            <span className="text-xs text-[var(--text-2)]">records</span>
          </div>
          <span className="text-[10px] text-[var(--text-2)]">
            {totalWorkoutsCount} lift • {totalPagesRead} pgs • {totalDeedsCount} deeds
          </span>
        </div>

        <div className="p-3.5 rounded-xl bg-[var(--surface)] border border-[var(--line)] flex flex-col justify-between">
          <div className="flex items-center justify-between text-[var(--text-2)]">
            <span className="text-[10px] font-medium uppercase tracking-wider">Target Pace</span>
            <Target className="w-3.5 h-3.5 text-[var(--primary)]" />
          </div>
          <div className="mt-1.5 flex items-baseline gap-1">
            <span className="text-2xl font-medium tabular-nums text-[var(--text)]">
              {targetProjections.filter(t => t.isOnTrack && t.target.status === 'active').length}
            </span>
            <span className="text-xs text-[var(--text-2)]">/ {targetProjections.filter(t => t.target.status === 'active').length} on pace</span>
          </div>
          <span className="text-[10px] text-[var(--text-2)] mt-0.5">
            steady forward velocity
          </span>
        </div>
      </div>

      {/* 2.5 Advanced Analytical SVG Charts Suite with Dual Presentation Mode */}
      <div className="flex flex-col gap-4">
        {/* View Switcher Header Bar */}
        <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3 p-3.5 rounded-xl bg-[var(--surface)] border border-[var(--line)]">
          <div className="flex items-center gap-2.5">
            <div className="w-8 h-8 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] flex items-center justify-center">
              <BarChart2 className="w-4 h-4 text-[var(--text)]" />
            </div>
            <div>
              <div className="flex items-center gap-2">
                <h3 className="text-xs font-medium uppercase tracking-wider text-[var(--text)]">
                  Analytical Visualization Suite
                </h3>
                <span className="text-[9px] tabular-nums px-2 py-0.5 rounded-md bg-[var(--surface-sunken)] text-[var(--text-2)] font-medium border border-[var(--line)]">
                  Pure SVG Engine
                </span>
              </div>
              <p className="text-[11px] text-[var(--text-2)]">
                Dual-mode execution adherence, category time allocation & normalized velocity
              </p>
            </div>
          </div>

          {/* Interactive Dual Style Switcher */}
          <div className="flex items-center p-1 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)]">
            <button
              type="button"
              onClick={() => {
                soundManager.playChime('click');
                setChartPresentation('minimalist');
              }}
              className={`flex items-center gap-1.5 px-3 py-1.5 min-h-[44px] rounded-md text-xs font-medium transition-colors ${
                chartPresentation === 'minimalist'
                  ? 'bg-[var(--primary)] text-[var(--on-primary)]'
                  : 'text-[var(--text-2)] hover:text-[var(--text)]'
              }`}
            >
              <LayoutGrid className="w-3.5 h-3.5" />
              <span>Minimalist Cards</span>
            </button>
            <button
              type="button"
              onClick={() => {
                soundManager.playChime('click');
                setChartPresentation('density');
              }}
              className={`flex items-center gap-1.5 px-3 py-1.5 min-h-[44px] rounded-md text-xs font-medium transition-colors ${
                chartPresentation === 'density'
                  ? 'bg-[var(--primary)] text-[var(--on-primary)]'
                  : 'text-[var(--text-2)] hover:text-[var(--text)]'
              }`}
            >
              <BarChart3 className="w-3.5 h-3.5" />
              <span>High-Density 7D/30D</span>
            </button>
          </div>
        </div>

        {/* Radial Circular Progress Gauges */}
        <RadialGaugeCluster metrics={radialGaugeMetrics} />

        {/* Five-Pillar Spider Radar Equilibrium */}
        <PillarRadarOverlay radarData={pillarRadarData} />

        {/* Multivariate Behavioral Correlations */}
        <MultivariateCorrelationsCard correlations={multivariateCorrelations} />

        {/* Dynamic Presentation Content */}
        {chartPresentation === 'minimalist' ? (
          <div className="flex flex-col gap-4">
            {/* Planned vs Actual Focus Time */}
            <PlannedVsActualBarChart analysis={plannedVsActualData} />

            {/* Category Donut & Energy Distribution Side-by-Side on Desktop */}
            <div className="grid grid-cols-1 lg:grid-cols-2 gap-4">
              <CategoryDonutChart
                slices={categoryAllocationData}
                totalHoursLabel={`${timeframe.toUpperCase()} Focus`}
              />
              <EnergyDistributionBar breakdown={energyAllocationData} />
            </div>

            {/* Habit & Mood Correlation Polyline Curve */}
            <HabitMoodTrendChart points={habitMoodTrendData} />
          </div>
        ) : (
          <div className="flex flex-col gap-4">
            {/* 7D vs 30D High-Density Normalized Comparison Cockpit */}
            <Comparative7d30dGrid summary={comparativeData} />

            {/* Side-by-Side Detailed Breakdown */}
            <div className="grid grid-cols-1 lg:grid-cols-2 gap-4">
              <CategoryDonutChart
                slices={categoryAllocationData}
                totalHoursLabel={`${timeframe.toUpperCase()} Distribution`}
              />
              <PlannedVsActualBarChart analysis={plannedVsActualData} />
            </div>

            <EnergyDistributionBar breakdown={energyAllocationData} />
            <HabitMoodTrendChart points={habitMoodTrendData} />
          </div>
        )}
      </div>

      {/* 3. Cross-Domain Activity Heatmap Grid */}
      <div className="p-4 rounded-xl bg-[var(--surface)] border border-[var(--line)] flex flex-col gap-3.5">
        <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-2.5">
          <div>
            <div className="flex items-center gap-2">
              <Calendar className="w-4 h-4 text-[var(--ember)]" />
              <h3 className="text-sm font-medium text-[var(--text)]">
                14-Week Unified Contribution Heatmap
              </h3>
            </div>
            <p className="text-[11px] text-[var(--text-2)]">
              Rolling 98-day cross-domain activity density. Click any square to view day logs.
            </p>
          </div>

          {/* Domain Filter Chips */}
          <div className="flex items-center gap-1 overflow-x-auto pb-1 scrollbar-none">
            {[
              { id: 'all', label: 'All' },
              { id: 'workout', label: 'Workouts', icon: <Dumbbell className="w-3 h-3" /> },
              { id: 'reading', label: 'Reading', icon: <BookOpen className="w-3 h-3" /> },
              { id: 'digital', label: 'Digital', icon: <Smartphone className="w-3 h-3" /> },
              { id: 'impact', label: 'Impact', icon: <Heart className="w-3 h-3" /> },
              { id: 'habit', label: 'Habits', icon: <CheckCircle2 className="w-3 h-3" /> }
            ].map(d => {
              const isSelected = heatmapDomain === d.id;
              return (
                <button
                  key={d.id}
                  type="button"
                  onClick={() => {
                    soundManager.playChime('click');
                    setHeatmapDomain(d.id as HeatmapDomain);
                  }}
                  className={`px-2.5 py-1 min-h-[44px] rounded-lg text-[11px] font-medium shrink-0 flex items-center gap-1.5 transition-colors ${
                    isSelected
                      ? 'bg-[var(--primary)] text-[var(--on-primary)]'
                      : 'bg-[var(--surface-sunken)] text-[var(--text-2)] hover:text-[var(--text)] border border-[var(--line)]'
                  }`}
                >
                  {d.icon}
                  <span>{d.label}</span>
                </button>
              );
            })}
          </div>
        </div>

        {/* Heatmap Matrix (Columns = Weeks, Rows = Days Mon..Sun) */}
        <div className="overflow-x-auto pb-2 scrollbar-none">
          <div className="inline-block min-w-full">
            <div className="flex items-start gap-1.5">
              {/* Day Labels */}
              <div className="flex flex-col gap-1 text-[9px] tabular-nums text-[var(--text-2)] pr-1 pt-0.5 select-none">
                <span className="h-3.5 leading-3.5">M</span>
                <span className="h-3.5 leading-3.5 opacity-0">T</span>
                <span className="h-3.5 leading-3.5">W</span>
                <span className="h-3.5 leading-3.5 opacity-0">T</span>
                <span className="h-3.5 leading-3.5">F</span>
                <span className="h-3.5 leading-3.5 opacity-0">S</span>
                <span className="h-3.5 leading-3.5">S</span>
              </div>

              {/* 14 Weeks Columns */}
              <div className="grid grid-flow-col grid-rows-7 gap-1">
                {heatmapData.map((d) => {
                  const isSelected = selectedHeatmapDate === d.date;
                  const isToday = d.date === today;

                  const heatStyles: Record<number, string> = {
                    0: 'bg-[var(--heat-0)] border-[var(--line)]',
                    1: 'bg-[var(--heat-1)] text-white border-transparent',
                    2: 'bg-[var(--heat-2)] text-white border-transparent',
                    3: 'bg-[var(--heat-3)] text-white border-transparent',
                    4: 'bg-[var(--heat-4)] text-[var(--on-primary)] border-transparent',
                  };

                  const bgClass = heatStyles[d.intensity] || heatStyles[0];

                  return (
                    <button
                      key={d.date}
                      type="button"
                      onClick={() => {
                        soundManager.playChime('click');
                        setSelectedHeatmapDate(isSelected ? null : d.date);
                      }}
                      className={`w-3.5 h-3.5 rounded-xs border transition-colors hover:z-10 relative ${bgClass} ${
                        isSelected ? 'ring-2 ring-[var(--primary)] z-10' : ''
                      } ${isToday ? 'border-dashed border-[var(--ember)]' : ''}`}
                      title={`${d.date}: ${d.count} activities`}
                      aria-label={`${d.date}: ${d.count} activities`}
                    />
                  );
                })}
              </div>
            </div>

            {/* Legend */}
            <div className="flex items-center justify-between text-[10px] text-[var(--text-2)] mt-2 pt-2 border-t border-[var(--line)]">
              <span>98 Days Rolling History</span>
              <div className="flex items-center gap-1.5">
                <span>Less</span>
                <div className="w-2.5 h-2.5 rounded-xs bg-[var(--heat-0)] border border-[var(--line)]" />
                <div className="w-2.5 h-2.5 rounded-xs bg-[var(--heat-1)]" />
                <div className="w-2.5 h-2.5 rounded-xs bg-[var(--heat-2)]" />
                <div className="w-2.5 h-2.5 rounded-xs bg-[var(--heat-3)]" />
                <div className="w-2.5 h-2.5 rounded-xs bg-[var(--heat-4)]" />
                <span>More</span>
              </div>
            </div>
          </div>
        </div>

        {/* Selected Date Detail Drawer */}
        {activeDateInfo && (
          <div className="p-3.5 rounded-lg bg-[var(--surface-raised)] border border-[var(--line)] flex flex-col gap-2">
            <div className="flex items-center justify-between">
              <div className="flex items-center gap-2">
                <span className="text-xs font-medium text-[var(--text)]">
                  {DateUtils.getDayLabel(activeDateInfo.date)} ({activeDateInfo.date})
                </span>
                {activeDateInfo.date === today && (
                  <span className="text-[9px] font-medium px-1.5 py-0.5 rounded-md bg-[var(--surface-sunken)] border border-[var(--line)] text-[var(--ember)]">
                    Today
                  </span>
                )}
              </div>
              <button
                type="button"
                onClick={() => setSelectedHeatmapDate(null)}
                className="text-[10px] font-medium text-[var(--text-2)] hover:text-[var(--text)] min-h-[44px] min-w-[44px] flex items-center justify-center"
                aria-label="Close date details"
              >
                Close ✕
              </button>
            </div>

            <div className="grid grid-cols-2 sm:grid-cols-5 gap-2 text-xs">
              <div className="p-2 rounded-lg bg-[var(--surface)] border border-[var(--line)]">
                <span className="text-[10px] text-[var(--text-2)] block">Workouts</span>
                <span className="font-medium text-[var(--text)] tabular-nums">
                  {activeDateInfo.details.workouts > 0 ? `${activeDateInfo.details.workouts} session(s)` : 'Rest'}
                </span>
              </div>
              <div className="p-2 rounded-lg bg-[var(--surface)] border border-[var(--line)]">
                <span className="text-[10px] text-[var(--text-2)] block">Reading</span>
                <span className="font-medium text-[var(--text)] tabular-nums">
                  {activeDateInfo.details.readingPages > 0 ? `${activeDateInfo.details.readingPages} pages` : '—'}
                </span>
              </div>
              <div className="p-2 rounded-lg bg-[var(--surface)] border border-[var(--line)]">
                <span className="text-[10px] text-[var(--text-2)] block">Screen Time</span>
                <span className="font-medium text-[var(--text)] tabular-nums">
                  {activeDateInfo.details.digitalMins > 0 ? `${activeDateInfo.details.digitalMins} mins` : '—'}
                </span>
              </div>
              <div className="p-2 rounded-lg bg-[var(--surface)] border border-[var(--line)]">
                <span className="text-[10px] text-[var(--text-2)] block">Impact</span>
                <span className="font-medium text-[var(--text)] tabular-nums">
                  {activeDateInfo.details.impactDeeds > 0 ? `${activeDateInfo.details.impactDeeds} deed(s)` : '—'}
                </span>
              </div>
              <div className="p-2 rounded-lg bg-[var(--surface)] border border-[var(--line)]">
                <span className="text-[10px] text-[var(--text-2)] block">Daily Mood</span>
                <span className="font-medium text-[var(--text)] tabular-nums">
                  {activeDateInfo.details.mood ? `${activeDateInfo.details.mood}/5` : 'Not logged'}
                </span>
              </div>
            </div>
          </div>
        )}
      </div>

      {/* 4. Domain Evidence & Pillar Contribution Summary */}
      <div className="p-4 rounded-xl bg-[var(--surface)] border border-[var(--line)] flex flex-col gap-3">
        <div className="flex items-center justify-between gap-2 flex-wrap">
          <div className="flex items-center gap-2">
            <Compass className="w-4 h-4 text-[var(--ember)]" />
            <h3 className="text-sm font-medium text-[var(--text)]">
              Domain Evidence Breakdown
            </h3>
          </div>
          <span className="text-xs font-medium text-[var(--ember)] tabular-nums">
            {pillarRadarData.overallSymmetryScore}% Symmetry · {pillarRadarData.dominantAxis}
          </span>
        </div>
        <p className="text-[11px] text-[var(--text-2)]">
          Verified session evidence feeding your 5-pillar equilibrium radar within the selected window.
        </p>

        <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-2.5">
          <div className="p-3.5 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] flex items-center justify-between">
            <div className="flex items-center gap-2.5 min-w-0">
              <div className="w-9 h-9 rounded-lg bg-[var(--surface)] border border-[var(--line)] flex items-center justify-center shrink-0">
                <BookOpen className="w-4 h-4 text-[var(--cat-learn)]" />
              </div>
              <div className="min-w-0">
                <span className="text-xs font-medium text-[var(--text)] block truncate">
                  Learn &amp; Wisdom
                </span>
                <p className="text-[10px] text-[var(--text-2)] truncate">
                  {totalPagesRead} pages • {filteredReading.length} sessions
                </p>
              </div>
            </div>
            <span className="text-sm font-medium text-[var(--text)] tabular-nums shrink-0 ml-2">
              {pillarRadarData.dimensions.find(d => d.key === 'learn')?.score ?? 0}%
            </span>
          </div>

          <div className="p-3.5 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] flex items-center justify-between">
            <div className="flex items-center gap-2.5 min-w-0">
              <div className="w-9 h-9 rounded-lg bg-[var(--surface)] border border-[var(--line)] flex items-center justify-center shrink-0">
                <Zap className="w-4 h-4 text-[var(--cat-work)]" />
              </div>
              <div className="min-w-0">
                <span className="text-xs font-medium text-[var(--text)] block truncate">
                  Build &amp; Deep Flow
                </span>
                <p className="text-[10px] text-[var(--text-2)] truncate">
                  {targetProjections.filter(t => t.target.status === 'active').length} targets • {filteredActivities.length} logs
                </p>
              </div>
            </div>
            <span className="text-sm font-medium text-[var(--text)] tabular-nums shrink-0 ml-2">
              {pillarRadarData.dimensions.find(d => d.key === 'build')?.score ?? 0}%
            </span>
          </div>

          <div className="p-3.5 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] flex items-center justify-between">
            <div className="flex items-center gap-2.5 min-w-0">
              <div className="w-9 h-9 rounded-lg bg-[var(--surface)] border border-[var(--line)] flex items-center justify-center shrink-0">
                <Dumbbell className="w-4 h-4 text-[var(--cat-body)]" />
              </div>
              <div className="min-w-0">
                <span className="text-xs font-medium text-[var(--text)] block truncate">
                  Body &amp; Vitality
                </span>
                <p className="text-[10px] text-[var(--text-2)] truncate">
                  {totalWorkoutsCount} workouts • {filteredWorkouts.reduce((a, b) => a + b.durationMinutes, 0)}m
                </p>
              </div>
            </div>
            <span className="text-sm font-medium text-[var(--text)] tabular-nums shrink-0 ml-2">
              {pillarRadarData.dimensions.find(d => d.key === 'body')?.score ?? 0}%
            </span>
          </div>

          <div className="p-3.5 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] flex items-center justify-between">
            <div className="flex items-center gap-2.5 min-w-0">
              <div className="w-9 h-9 rounded-lg bg-[var(--surface)] border border-[var(--line)] flex items-center justify-center shrink-0">
                <Heart className="w-4 h-4 text-[var(--cat-people)]" />
              </div>
              <div className="min-w-0">
                <span className="text-xs font-medium text-[var(--text)] block truncate">
                  Care &amp; Virtues
                </span>
                <p className="text-[10px] text-[var(--text-2)] truncate">
                  {totalDeedsCount} deeds • {state.relationshipContacts?.length || 0} contacts
                </p>
              </div>
            </div>
            <span className="text-sm font-medium text-[var(--text)] tabular-nums shrink-0 ml-2">
              {pillarRadarData.dimensions.find(d => d.key === 'care')?.score ?? 0}%
            </span>
          </div>
        </div>
      </div>

      {/* 5. Empirical Behavioral Correlations */}
      <div className="p-4 rounded-xl bg-[var(--surface)] border border-[var(--line)] flex flex-col gap-3">
        <div className="flex items-center justify-between">
          <div className="flex items-center gap-2">
            <Activity className="w-4 h-4 text-[var(--ember)]" />
            <h3 className="text-sm font-medium text-[var(--text)]">
              Cross-Domain Behavioral Correlations
            </h3>
          </div>
          <span className="text-[10px] font-medium text-[var(--text-2)]">
            Empirical Math
          </span>
        </div>
        <p className="text-[11px] text-[var(--text-2)]">
          How your physical training, screen discipline, and kindness correlate with your logged daily mood.
        </p>

        <div className="grid grid-cols-1 md:grid-cols-3 gap-3 pt-1">
          {/* 1. Workout vs Mood */}
          <div className="p-3.5 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] flex flex-col justify-between">
            <div>
              <div className="flex items-center justify-between gap-2">
                <span className="text-[11px] font-medium text-[var(--text)] flex items-center gap-1.5">
                  <Dumbbell className="w-3.5 h-3.5 text-[var(--cat-body)]" />
                  <span>Physical vs. Mood</span>
                </span>
                <span className="text-[10px] tabular-nums font-medium px-1.5 py-0.5 rounded-md bg-[var(--surface)] border border-[var(--line)] text-[var(--text)]">
                  {correlations.workout.hasSample && correlations.workout.deltaPercent !== null
                    ? `${correlations.workout.deltaPercent >= 0 ? '+' : ''}${correlations.workout.deltaPercent}% Valence`
                    : 'Insufficient data'}
                </span>
              </div>
              <p className="text-[11px] text-[var(--text-2)] mt-1.5">
                {correlations.workout.hasSample ? (
                  <>
                    On workout days, your average mood is <strong className="text-[var(--text)] font-medium tabular-nums">{correlations.workout.workoutAvg} / 5</strong> compared to <strong className="text-[var(--text-2)] tabular-nums">{correlations.workout.restAvg} / 5</strong> on rest days.
                  </>
                ) : (
                  'Log mood check-ins across both workout and rest days to measure your empirical somatic mood shift.'
                )}
              </p>
            </div>
            <div className="mt-3 pt-2 border-t border-[var(--line)] flex items-center justify-between text-[10px] text-[var(--text-2)]">
              <span>Somatic uplift</span>
              <span className="text-[var(--text)] font-medium">
                {correlations.workout.hasSample && correlations.workout.delta !== null
                  ? (correlations.workout.delta > 0 ? 'Positive Lift' : correlations.workout.delta < 0 ? 'Negative Shift' : 'Neutral')
                  : '—'}
              </span>
            </div>
          </div>

          {/* 2. Low Screen vs Calm */}
          <div className="p-3.5 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] flex flex-col justify-between">
            <div>
              <div className="flex items-center justify-between gap-2">
                <span className="text-[11px] font-medium text-[var(--text)] flex items-center gap-1.5">
                  <Smartphone className="w-3.5 h-3.5 text-[var(--cat-work)]" />
                  <span>Digital Restraint</span>
                </span>
                <span className="text-[10px] tabular-nums font-medium px-1.5 py-0.5 rounded-md bg-[var(--surface)] border border-[var(--line)] text-[var(--text)]">
                  {correlations.screen.hasSample && correlations.screen.deltaPercent !== null
                    ? `${correlations.screen.deltaPercent >= 0 ? '+' : ''}${correlations.screen.deltaPercent}% Calm`
                    : 'Insufficient data'}
                </span>
              </div>
              <p className="text-[11px] text-[var(--text-2)] mt-1.5">
                {correlations.screen.hasSample ? (
                  <>
                    Low screen-time days (&lt;45m) average <strong className="text-[var(--text)] font-medium tabular-nums">{correlations.screen.lowScreenAvg} / 5</strong> mood vs <strong className="text-[var(--text-2)] tabular-nums">{correlations.screen.highScreenAvg} / 5</strong> on heavy screen days.
                  </>
                ) : (
                  'Log screen-time sessions alongside daily mood entries across light and heavy days to compute digital calm impact.'
                )}
              </p>
            </div>
            <div className="mt-3 pt-2 border-t border-[var(--line)] flex items-center justify-between text-[10px] text-[var(--text-2)]">
              <span>Dopamine regulation</span>
              <span className="text-[var(--text)] font-medium">
                {correlations.screen.hasSample && correlations.screen.delta !== null
                  ? (correlations.screen.delta > 0 ? 'Protective' : correlations.screen.delta < 0 ? 'Watch' : 'Neutral')
                  : '—'}
              </span>
            </div>
          </div>

          {/* 3. Kindness vs Fulfillment */}
          <div className="p-3.5 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] flex flex-col justify-between">
            <div>
              <div className="flex items-center justify-between gap-2">
                <span className="text-[11px] font-medium text-[var(--text)] flex items-center gap-1.5">
                  <Heart className="w-3.5 h-3.5 text-[var(--cat-people)]" />
                  <span>Kindness &amp; Deeds</span>
                </span>
                <span className="text-[10px] tabular-nums font-medium px-1.5 py-0.5 rounded-md bg-[var(--surface)] border border-[var(--line)] text-[var(--text)]">
                  {correlations.deed.hasSample && correlations.deed.deltaPercent !== null
                    ? `${correlations.deed.deltaPercent >= 0 ? '+' : ''}${correlations.deed.deltaPercent}% Fulfillment`
                    : 'Insufficient data'}
                </span>
              </div>
              <p className="text-[11px] text-[var(--text-2)] mt-1.5">
                {correlations.deed.hasSample && correlations.deed.delta !== null ? (
                  <>
                    Days with altruistic deeds differ by <strong className="text-[var(--text)] font-medium tabular-nums">{correlations.deed.delta >= 0 ? '+' : ''}{correlations.deed.delta} pts</strong> in recorded mood (<strong className="text-[var(--text)] font-medium tabular-nums">{correlations.deed.deedAvg} / 5</strong> vs <strong className="text-[var(--text-2)] tabular-nums">{correlations.deed.noDeedAvg} / 5</strong>).
                  </>
                ) : (
                  'Log mood entries alongside impact deeds and baseline days to measure prosocial mood uplift.'
                )}
              </p>
            </div>
            <div className="mt-3 pt-2 border-t border-[var(--line)] flex items-center justify-between text-[10px] text-[var(--text-2)]">
              <span>Prosocial bond</span>
              <span className="text-[var(--text)] font-medium">
                {correlations.deed.hasSample && correlations.deed.delta !== null
                  ? (correlations.deed.delta > 0 ? 'Synergistic' : correlations.deed.delta < 0 ? 'Variable' : 'Neutral')
                  : '—'}
              </span>
            </div>
          </div>
        </div>
      </div>

      {/* 6. Measurable Target Velocities & Projections */}
      <div className="p-4 rounded-xl bg-[var(--surface)] border border-[var(--line)] flex flex-col gap-3.5">
        <div className="flex items-center justify-between">
          <div className="flex items-center gap-2">
            <TrendingUp className="w-4 h-4 text-[var(--ember)]" />
            <h3 className="text-sm font-medium text-[var(--text)]">
              Target Velocity & Completion Projections
            </h3>
          </div>
          <span className="text-[10px] font-medium text-[var(--text-2)]">
            Dynamic Forecast
          </span>
        </div>
        <p className="text-[11px] text-[var(--text-2)]">
          Projected completion dates calculated from real daily log velocities over the last 30 days.
        </p>

        <div className="grid grid-cols-1 md:grid-cols-2 gap-3">
          {targetProjections.map((proj) => {
            const { target, dailyVelocity, remaining, daysToComplete, projectedDateStr, percent, isOnTrack } = proj;
            return (
              <div
                key={target.id}
                className="p-3.5 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] flex flex-col gap-2.5"
              >
                <div className="flex items-start justify-between gap-2">
                  <div className="flex items-center gap-2">
                    <span className="text-lg">{target.icon}</span>
                    <div>
                      <h4 className="text-xs font-medium text-[var(--text)]">
                        {target.title}
                      </h4>
                      <span className="text-[10px] text-[var(--text-2)] tabular-nums">
                        {target.currentProgress ?? 0} / {target.targetValue} {target.unit} ({percent}%)
                      </span>
                    </div>
                  </div>

                  <span
                    className={`text-[9px] font-medium tabular-nums px-2 py-0.5 rounded-md border ${
                      isOnTrack
                        ? 'bg-[var(--surface)] border-[var(--line)] text-[var(--text)]'
                        : 'bg-[var(--surface)] border-[var(--line)] text-[var(--ember)]'
                    }`}
                  >
                    {isOnTrack ? 'On Track' : 'Needs Focus'}
                  </span>
                </div>

                {/* Progress Bar */}
                <div className="w-full bg-[var(--surface)] rounded-full h-1.5 overflow-hidden border border-[var(--line)]">
                  <div
                    className="bg-[var(--primary)] h-full rounded-full transition-all duration-300"
                    style={{ width: `${percent}%` }}
                  />
                </div>

                {/* Velocity and Projections Metrics */}
                <div className="grid grid-cols-3 gap-2 pt-1 border-t border-[var(--line)] text-center text-[10px]">
                  <div>
                    <span className="text-[var(--text-2)] block">Daily Velocity</span>
                    <span className="font-medium tabular-nums text-[var(--text)]">
                      +{dailyVelocity.toFixed(1)} {target.unit}/d
                    </span>
                  </div>
                  <div>
                    <span className="text-[var(--text-2)] block">Remaining</span>
                    <span className="font-medium tabular-nums text-[var(--ember)]">
                      {remaining} {target.unit}
                    </span>
                  </div>
                  <div>
                    <span className="text-[var(--text-2)] block">Forecast Date</span>
                    <span className="font-medium text-[var(--text)]">
                      {projectedDateStr}
                    </span>
                  </div>
                </div>
              </div>
            );
          })}
        </div>
      </div>

      {/* 7. Cumulative Compounding Curves & Horizons */}
      {(() => {
        const compoundingMetrics = state.compoundingMetrics || [];
        const connectedGoals = state.connectedGoals || [];

        return (
          <div className="p-4 rounded-xl bg-[var(--surface)] border border-[var(--line)] flex flex-col gap-3.5">
            <div className="flex items-center justify-between">
              <div className="flex items-center gap-2">
                <TrendingUp className="w-4 h-4 text-[var(--ember)]" />
                <h3 className="text-sm font-medium text-[var(--text)]">
                  Cumulative Compounding Curves & Horizons
                </h3>
              </div>
              <span className="text-[10px] tabular-nums font-medium text-[var(--text-2)]">
                {compoundingMetrics.length} Metrics Monitored
              </span>
            </div>
            <p className="text-[11px] text-[var(--text-2)]">
              Long-term compounding tracks logarithmic and cumulative growth curves over multi-year horizons rather than single-day sprints.
            </p>

            {compoundingMetrics.length === 0 ? (
              <div className="p-4 rounded-lg bg-[var(--surface-sunken)] border border-dashed border-[var(--line)] text-center">
                <span className="text-xl mb-1 block text-[var(--text-2)]">🌱</span>
                <p className="text-xs font-medium text-[var(--text)]">
                  No Compounding Horizon Metrics Active Yet
                </p>
                <p className="text-[11px] text-[var(--text-2)] mt-1">
                  Define compounding metrics under the Growth &gt; Compounding Goals Hub.
                </p>
              </div>
            ) : (
              <div className="grid grid-cols-1 md:grid-cols-2 gap-3">
                {compoundingMetrics.map(metric => {
                  const linkedGoal = connectedGoals.find(g => g.id === metric.goalId);
                  const totalDelta = metric.targetValue - metric.baselineValue;
                  const achievedDelta = metric.currentValue - metric.baselineValue;
                  const progressPct = totalDelta > 0 
                    ? Math.min(100, Math.max(0, Math.round((achievedDelta / totalDelta) * 100))) 
                    : 0;

                  return (
                    <div
                      key={metric.id}
                      className="p-3.5 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] flex flex-col gap-2.5"
                    >
                      <div className="flex items-start justify-between gap-2">
                        <div>
                          <h4 className="text-xs font-medium text-[var(--text)]">
                            {linkedGoal?.title || 'Compounding Metric'}
                          </h4>
                          <span className="text-[10px] text-[var(--text-2)] tabular-nums">
                            Baseline: {metric.baselineValue} {metric.unit} • Current: {metric.currentValue} {metric.unit}
                          </span>
                        </div>
                        <span className="text-xs font-medium text-[var(--ember)] tabular-nums">
                          {progressPct}%
                        </span>
                      </div>

                      {/* Progress Bar */}
                      <div className="w-full bg-[var(--surface)] rounded-full h-1.5 overflow-hidden border border-[var(--line)]">
                        <div
                          className="bg-[var(--primary)] h-full rounded-full transition-all duration-300"
                          style={{ width: `${progressPct}%` }}
                        />
                      </div>

                      {/* Target & History Summary */}
                      <div className="grid grid-cols-3 gap-2 pt-1 border-t border-[var(--line)] text-center text-[10px]">
                        <div>
                          <span className="text-[var(--text-2)] block">Target Goal</span>
                          <span className="font-medium text-[var(--text)] tabular-nums">
                            {metric.targetValue} {metric.unit}
                          </span>
                        </div>
                        <div>
                          <span className="text-[var(--text-2)] block">Gain So Far</span>
                          <span className="font-medium text-[var(--ember)] tabular-nums">
                            +{achievedDelta > 0 ? achievedDelta : 0} {metric.unit}
                          </span>
                        </div>
                        <div>
                          <span className="text-[var(--text-2)] block">Logged Points</span>
                          <span className="font-medium text-[var(--text)] tabular-nums">
                            {metric.cumulativeHistory?.length || 0} checks
                          </span>
                        </div>
                      </div>
                    </div>
                  );
                })}
              </div>
            )}
          </div>
        );
      })()}

      {/* 9. Friction Pattern Analysis & Resistance Calibration */}
      {(() => {
        const frictionStats = analyzeFrictionPatterns(state.frictionLogs || []);
        return (
          <div className="glass-card p-4 rounded-xl bg-[var(--surface)] border border-[var(--line)] flex flex-col gap-3.5">
            <div className="flex items-center justify-between gap-2 flex-wrap">
              <div className="flex items-center gap-2">
                <Activity className="w-4 h-4 text-[var(--ember)]" />
                <h3 className="text-sm font-medium text-[var(--text)]">
                  Friction Pattern Analysis (Alarms & Tasks)
                </h3>
              </div>
              <span className="text-[10px] tabular-nums font-medium px-2 py-0.5 rounded-md bg-[var(--surface-sunken)] border border-[var(--line)] text-[var(--ember)]">
                {frictionStats.totalLogs} logged {frictionStats.totalLogs === 1 ? 'event' : 'events'}
              </span>
            </div>

            <p className="text-[11px] text-[var(--text-2)]">
              {frictionStats.recommendation}
            </p>

            {frictionStats.totalLogs === 0 ? (
              <div className="p-3.5 rounded-lg bg-[var(--surface-sunken)] border border-dashed border-[var(--line)] text-center text-xs text-[var(--text-2)]">
                No alarm snoozes or task friction logged yet. Patterns appear automatically after snoozing or logging resistance.
              </div>
            ) : (
              <div className="flex flex-col gap-3">
                <div className="grid grid-cols-3 gap-2 text-center">
                  <div className="p-2.5 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)]">
                    <div className="text-[10px] text-[var(--text-2)]">Top Blocker</div>
                    <div className="text-xs font-medium text-[var(--text)] truncate mt-0.5">
                      {frictionStats.topReason ? `${frictionStats.topReason.emoji} ${frictionStats.topReason.label}` : '—'}
                    </div>
                  </div>
                  <div className="p-2.5 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)]">
                    <div className="text-[10px] text-[var(--text-2)]">Snooze / Miss</div>
                    <div className="text-xs tabular-nums font-medium text-[var(--text)] mt-0.5">
                      {frictionStats.snoozeCount} / {frictionStats.missCount}
                    </div>
                  </div>
                  <div className="p-2.5 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)]">
                    <div className="text-[10px] text-[var(--text-2)]">Peak Window</div>
                    <div className="text-xs font-medium text-[var(--ember)] truncate mt-0.5">
                      {frictionStats.peakWindowLabel}
                    </div>
                  </div>
                </div>

                <div className="flex flex-col gap-2">
                  {frictionStats.breakdown.slice(0, 5).map(item => (
                    <div key={item.reason} className="flex flex-col gap-1">
                      <div className="flex items-center justify-between text-[11px]">
                        <span className="font-medium text-[var(--text)]">
                          {item.emoji} {item.label}
                        </span>
                        <span className="tabular-nums text-[var(--text-2)]">
                          {item.count} ({item.percentage}%)
                        </span>
                      </div>
                      <div className="w-full h-1.5 rounded-full bg-[var(--surface-sunken)] border border-[var(--line)] overflow-hidden">
                        <div
                          className="h-full rounded-full bg-[var(--ember)] transition-all duration-300"
                          style={{ width: `${item.percentage}%` }}
                        />
                      </div>
                    </div>
                  ))}
                </div>
              </div>
            )}
          </div>
        );
      })()}
    </div>
  );
};
