import React, { useState } from 'react';
import {
  CategoryAllocationSlice,
  PlannedVsActualAnalysis,
  DailyExecutionPoint,
  EnergyAllocationBreakdown,
  HabitMoodTrendPoint,
  ComparativeAnalyticsSummary,
  RadialGaugeMetrics,
  MultiAxisRadarData,
  MultivariateCorrelationItem
} from '../../utils/analytics';
import { soundManager } from '../../utils/soundHaptics';
import {
  Clock,
  Zap,
  TrendingUp,
  CheckCircle2,
  Smile,
  BarChart2,
  Calendar,
  Layers,
  ArrowUpRight,
  ArrowDownRight,
  Info,
  Compass,
  Activity,
  Moon,
  ShieldCheck,
  ChevronDown,
  ChevronUp,
  Target
} from 'lucide-react';

// ============================================================
// 1. INTERACTIVE SVG CATEGORY DONUT CHART
// ============================================================

interface CategoryDonutChartProps {
  slices: CategoryAllocationSlice[];
  totalHoursLabel?: string;
}

export const CategoryDonutChart: React.FC<CategoryDonutChartProps> = ({
  slices,
  totalHoursLabel
}) => {
  const [activeSliceIndex, setActiveSliceIndex] = useState<number | null>(null);

  const radius = 70;
  const strokeWidth = 24;
  const center = 110;
  const circumference = 2 * Math.PI * radius;

  const totalMinutes = slices.reduce((acc, s) => acc + s.minutes, 0);
  const totalHours = (totalMinutes / 60).toFixed(1);

  const activeSlice = activeSliceIndex !== null && slices[activeSliceIndex]
    ? slices[activeSliceIndex]
    : slices[0] || null;

  let accumulatedPercent = 0;

  return (
    <div className="flex flex-col sm:flex-row items-center gap-6 p-4 rounded-xl bg-[var(--surface)] border border-[var(--line)]">
      {/* SVG Canvas */}
      <div className="relative w-[220px] h-[220px] shrink-0 flex items-center justify-center">
        <svg
          viewBox="0 0 220 220"
          className="w-full h-full -rotate-90 transform origin-center"
        >
          {/* Background circle track */}
          <circle
            cx={center}
            cy={center}
            r={radius}
            fill="transparent"
            stroke="var(--surface-sunken)"
            strokeWidth={strokeWidth}
          />

          {/* Slices */}
          {slices.map((slice, index) => {
            const strokeDasharray = `${(slice.percentage / 100) * circumference} ${circumference}`;
            const strokeDashoffset = -((accumulatedPercent / 100) * circumference);
            accumulatedPercent += slice.percentage;

            const isSelected = activeSliceIndex === index;

            return (
              <circle
                key={slice.category}
                cx={center}
                cy={center}
                r={radius}
                fill="transparent"
                stroke={slice.color}
                strokeWidth={isSelected ? strokeWidth + 4 : strokeWidth}
                strokeDasharray={strokeDasharray}
                strokeDashoffset={strokeDashoffset}
                className="transition-all duration-200 cursor-pointer hover:opacity-90"
                onClick={() => {
                  soundManager.playChime('click');
                  setActiveSliceIndex(index);
                }}
                onMouseEnter={() => setActiveSliceIndex(index)}
              />
            );
          })}
        </svg>

        {/* Center Readout */}
        <div className="absolute inset-0 flex flex-col items-center justify-center text-center pointer-events-none p-4">
          {activeSlice ? (
            <>
              <span className="text-[10px] font-medium uppercase tracking-wider text-[var(--text-2)] truncate max-w-[110px]">
                {activeSlice.label}
              </span>
              <span className="text-xl font-medium text-[var(--text)] tabular-nums my-0.5">
                {activeSlice.percentage}%
              </span>
              <span className="text-[11px] font-medium text-[var(--ember)] tabular-nums">
                {Math.floor(activeSlice.minutes / 60)}h {activeSlice.minutes % 60}m
              </span>
            </>
          ) : (
            <>
              <span className="text-[10px] font-medium uppercase text-[var(--text-2)]">Total Focus</span>
              <span className="text-xl font-medium text-[var(--text)] tabular-nums">
                {totalHours}h
              </span>
              <span className="text-[10px] text-[var(--text-2)]">Logged</span>
            </>
          )}
        </div>
      </div>

      {/* Legend & Details Column */}
      <div className="flex-1 w-full space-y-2">
        <div className="flex items-center justify-between pb-1.5 border-b border-[var(--line)]">
          <span className="text-xs font-medium text-[var(--text-2)] uppercase tracking-wider">Category Allocation</span>
          <span className="text-xs font-medium text-[var(--ember)] tabular-nums">{totalHours}h total</span>
        </div>

        <div className="grid grid-cols-1 gap-1.5 max-h-[160px] overflow-y-auto scrollbar-none pr-1">
          {slices.map((s, idx) => (
            <button
              key={s.category}
              type="button"
              onClick={() => {
                soundManager.playChime('click');
                setActiveSliceIndex(idx);
              }}
              className={`flex items-center justify-between p-2 min-h-[44px] rounded-lg border text-left transition-colors ${
                activeSliceIndex === idx
                  ? 'bg-[var(--surface-raised)] border-[var(--line-strong)]'
                  : 'bg-[var(--surface-sunken)] border-[var(--line)] hover:border-[var(--line-strong)]'
              }`}
            >
              <div className="flex items-center gap-2 min-w-0">
                <span
                  className="w-2.5 h-2.5 rounded-full shrink-0"
                  style={{ backgroundColor: s.color }}
                />
                <span className="text-xs font-medium text-[var(--text)] truncate">
                  {s.label}
                </span>
              </div>
              <div className="flex items-center gap-2.5 shrink-0 text-xs tabular-nums">
                <span className="text-[var(--text-2)]">
                  {Math.floor(s.minutes / 60)}h {s.minutes % 60}m
                </span>
                <span className="font-medium text-[var(--text)] w-8 text-right">
                  {s.percentage}%
                </span>
              </div>
            </button>
          ))}
        </div>
      </div>
    </div>
  );
};

// ============================================================
// 2. INTERACTIVE PLANNED VS ACTUAL DUAL-BAR CHART
// ============================================================

interface PlannedVsActualBarChartProps {
  analysis: PlannedVsActualAnalysis;
}

export const PlannedVsActualBarChart: React.FC<PlannedVsActualBarChartProps> = ({
  analysis
}) => {
  const [selectedPoint, setSelectedPoint] = useState<DailyExecutionPoint | null>(null);

  const series = analysis.dailySeries;
  const maxMinutes = Math.max(
    ...series.map(s => Math.max(s.plannedMinutes, s.actualMinutes)),
    120 // minimum baseline height
  );

  const chartHeight = 140;

  return (
    <div className="p-4 rounded-xl bg-[var(--surface)] border border-[var(--line)] space-y-3">
      {/* Header with KPI and Legend */}
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-2 pb-2 border-b border-[var(--line)]">
        <div>
          <h4 className="text-xs font-medium uppercase tracking-wider text-[var(--text)]">
            Planned vs. Actual Focus Time
          </h4>
          <p className="text-[11px] text-[var(--text-2)]">
            Execution adherence: <strong className="text-[var(--ember)] tabular-nums">{analysis.completionRatePercent}%</strong> across period
          </p>
        </div>

        <div className="flex items-center gap-4 text-xs tabular-nums">
          <div className="flex items-center gap-1.5">
            <span className="w-2.5 h-2.5 rounded-xs bg-[var(--surface-sunken)] border border-[var(--line)]" />
            <span className="text-[var(--text-2)]">Planned</span>
          </div>
          <div className="flex items-center gap-1.5">
            <span className="w-2.5 h-2.5 rounded-xs bg-[var(--primary)]" />
            <span className="text-[var(--text)] font-medium">Actual Completed</span>
          </div>
        </div>
      </div>

      {/* SVG Bars Grid */}
      <div className="relative pt-4 pb-1 overflow-x-auto">
        <div className="flex items-end justify-between gap-2 h-[140px] px-2 min-w-[420px]">
          {series.map(point => {
            const plannedHeight = (point.plannedMinutes / maxMinutes) * chartHeight;
            const actualHeight = (point.actualMinutes / maxMinutes) * chartHeight;
            const isSelected = selectedPoint?.date === point.date;

            return (
              <button
                key={point.date}
                type="button"
                className="flex-1 flex flex-col items-center gap-1.5 h-full justify-end group cursor-pointer"
                onClick={() => {
                  soundManager.playChime('click');
                  setSelectedPoint(isSelected ? null : point);
                }}
              >
                {/* Dual Bars Container */}
                <div className="w-full flex items-end justify-center gap-1 h-[140px] relative">
                  {/* Planned Bar */}
                  <div
                    className={`w-2.5 sm:w-3.5 rounded-t-xs transition-colors duration-200 ${
                      isSelected
                        ? 'bg-[var(--line-strong)]'
                        : 'bg-[var(--surface-sunken)] border-t border-x border-[var(--line)]'
                    }`}
                    style={{ height: `${Math.max(4, plannedHeight)}px` }}
                  />

                  {/* Actual Bar */}
                  <div
                    className={`w-2.5 sm:w-3.5 rounded-t-xs transition-colors duration-200 ${
                      isSelected
                        ? 'bg-[var(--ember)]'
                        : 'bg-[var(--primary)]'
                    }`}
                    style={{ height: `${Math.max(4, actualHeight)}px` }}
                  />
                </div>

                {/* Day Label */}
                <span className={`text-[10px] tabular-nums tracking-tighter truncate max-w-[42px] transition-colors ${
                  isSelected ? 'text-[var(--ember)] font-medium' : 'text-[var(--text-2)]'
                }`}>
                  {point.dayLabel}
                </span>
              </button>
            );
          })}
        </div>
      </div>

      {/* Interactive Tooltip Card */}
      {selectedPoint && (
        <div className="p-3 rounded-lg bg-[var(--surface-raised)] border border-[var(--line)] flex items-center justify-between text-xs">
          <div className="flex items-center gap-2">
            <Calendar className="w-3.5 h-3.5 text-[var(--ember)]" />
            <span className="font-medium text-[var(--text)]">{selectedPoint.dayLabel} ({selectedPoint.date})</span>
          </div>
          <div className="flex items-center gap-3 text-[11px] tabular-nums">
            <span className="text-[var(--text-2)]">Planned: {selectedPoint.plannedMinutes}m</span>
            <span className="text-[var(--text)] font-medium">Actual: {selectedPoint.actualMinutes}m</span>
            <span className="py-0.5 px-2 rounded-md bg-[var(--surface-sunken)] border border-[var(--line)] text-[var(--ember)] font-medium">
              {selectedPoint.efficiencyRatio}%
            </span>
          </div>
        </div>
      )}
    </div>
  );
};

// ============================================================
// 3. SMOOTH SVG HABIT-MOOD TREND CHART
// ============================================================

interface HabitMoodTrendChartProps {
  points: HabitMoodTrendPoint[];
}

export const HabitMoodTrendChart: React.FC<HabitMoodTrendChartProps> = ({
  points
}) => {
  const [activePoint, setActivePoint] = useState<HabitMoodTrendPoint | null>(null);

  if (points.length === 0) return null;

  const maxHabits = Math.max(...points.map(p => p.habitsCompleted), 6);
  const width = 500;
  const height = 120;
  const paddingX = 20;
  const paddingY = 15;

  const dx = (width - paddingX * 2) / (points.length - 1 || 1);

  // SVG coordinates for habits curve
  const habitCoords = points.map((p, i) => {
    const x = paddingX + i * dx;
    const y = height - paddingY - (p.habitsCompleted / maxHabits) * (height - paddingY * 2);
    return { x, y, point: p };
  });

  // Polyline points string
  const habitPointsStr = habitCoords.map(c => `${c.x},${c.y}`).join(' ');

  return (
    <div className="p-4 rounded-xl bg-[var(--surface)] border border-[var(--line)] space-y-3">
      <div className="flex items-center justify-between pb-2 border-b border-[var(--line)]">
        <div>
          <h4 className="text-xs font-medium uppercase tracking-wider text-[var(--text)] flex items-center gap-1.5">
            <TrendingUp className="w-3.5 h-3.5 text-[var(--ember)]" />
            <span>Habit Consistency & Mood Correlation</span>
          </h4>
          <p className="text-[11px] text-[var(--text-2)]">
            Daily habit check-ins charted alongside evening reflection state
          </p>
        </div>

        <div className="flex items-center gap-3 text-xs tabular-nums">
          <span className="flex items-center gap-1.5 text-[var(--text)]">
            <span className="w-2.5 h-0.5 bg-[var(--primary)]" /> Habits
          </span>
          <span className="flex items-center gap-1.5 text-[var(--ember)]">
            <span className="w-2 h-2 rounded-full bg-[var(--ember)]" /> Mood Rating
          </span>
        </div>
      </div>

      {/* SVG Line Canvas */}
      <div className="relative w-full overflow-hidden">
        <svg viewBox={`0 0 ${width} ${height}`} className="w-full h-[120px] overflow-visible">
          {/* Subtle baseline */}
          <line
            x1={paddingX}
            y1={height - paddingY}
            x2={width - paddingX}
            y2={height - paddingY}
            stroke="var(--line)"
            strokeWidth="1"
          />

          {/* Habit Trend Line */}
          <polyline
            fill="none"
            stroke="var(--primary)"
            strokeWidth="2"
            strokeLinecap="round"
            strokeLinejoin="round"
            points={habitPointsStr}
          />

          {/* Points & Interactive Nodes */}
          {habitCoords.map((c) => (
            <g key={c.point.date}>
              <circle
                cx={c.x}
                cy={c.y}
                r="3.5"
                fill="var(--surface)"
                stroke="var(--primary)"
                strokeWidth="2"
                className="cursor-pointer transition-opacity hover:opacity-80"
                onClick={() => {
                  soundManager.playChime('click');
                  setActivePoint(c.point);
                }}
              />

              {/* Mood Dot if present */}
              {c.point.moodRating !== null && (
                <circle
                  cx={c.x}
                  cy={height - paddingY - (c.point.moodRating / 4) * (height - paddingY * 2)}
                  r="3"
                  fill="var(--ember)"
                  stroke="var(--surface)"
                  strokeWidth="1"
                />
              )}
            </g>
          ))}
        </svg>

        {/* Date Footnotes */}
        <div className="flex justify-between text-[9px] tabular-nums text-[var(--text-2)] px-3 mt-1">
          <span>{points[0]?.dayLabel}</span>
          <span>{points[Math.floor(points.length / 2)]?.dayLabel}</span>
          <span>{points[points.length - 1]?.dayLabel}</span>
        </div>
      </div>

      {/* Selected Day Point Inspector */}
      {activePoint && (
        <div className="p-3 rounded-lg bg-[var(--surface-raised)] border border-[var(--line)] flex items-center justify-between text-xs">
          <div className="flex items-center gap-2">
            <span className="font-medium text-[var(--text)]">{activePoint.dayLabel} ({activePoint.date})</span>
          </div>
          <div className="flex items-center gap-3 text-[11px] tabular-nums">
            <span className="text-[var(--text)] font-medium">{activePoint.habitsCompleted} Habits</span>
            <span className="text-[var(--ember)]">
              {activePoint.moodRating !== null
                ? `Mood: ${activePoint.moodRating}/4`
                : 'No reflection'}
            </span>
          </div>
        </div>
      )}
    </div>
  );
};

// ============================================================
// 4. ENERGY LEVEL CAPACITY BREAKDOWN BAR
// ============================================================

interface EnergyDistributionBarProps {
  breakdown: EnergyAllocationBreakdown[];
}

export const EnergyDistributionBar: React.FC<EnergyDistributionBarProps> = ({
  breakdown
}) => {
  const [selectedTier, setSelectedTier] = useState<EnergyAllocationBreakdown | null>(null);

  return (
    <div className="p-4 rounded-xl bg-[var(--surface)] border border-[var(--line)] space-y-3">
      <div className="flex items-center justify-between">
        <div>
          <h4 className="text-xs font-medium uppercase tracking-wider text-[var(--text)] flex items-center gap-1.5">
            <Zap className="w-3.5 h-3.5 text-[var(--ember)]" />
            <span>Energy & Cognitive Capacity Allocation</span>
          </h4>
          <p className="text-[11px] text-[var(--text-2)]">
            Proportion of workload across peak flow, steady pace, and recovery
          </p>
        </div>
      </div>

      {/* Segmented Capacity Bar */}
      <div className="w-full h-3.5 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] overflow-hidden flex p-0.5 gap-0.5">
        {breakdown.map(tier => {
          if (tier.percentage === 0) return null;
          return (
            <button
              key={tier.tier}
              type="button"
              onClick={() => {
                soundManager.playChime('click');
                setSelectedTier(selectedTier?.tier === tier.tier ? null : tier);
              }}
              style={{
                width: `${tier.percentage}%`,
                backgroundColor: tier.color
              }}
              className="h-full rounded-xs cursor-pointer hover:opacity-90 transition-opacity"
              title={`${tier.label}: ${tier.percentage}%`}
            />
          );
        })}
      </div>

      {/* Legend Grid */}
      <div className="grid grid-cols-2 sm:grid-cols-4 gap-2 pt-1">
        {breakdown.map(tier => (
          <button
            key={tier.tier}
            type="button"
            onClick={() => {
              soundManager.playChime('click');
              setSelectedTier(selectedTier?.tier === tier.tier ? null : tier);
            }}
            className={`p-2 min-h-[44px] rounded-lg border text-left transition-colors ${
              selectedTier?.tier === tier.tier
                ? 'bg-[var(--surface-raised)] border-[var(--line-strong)]'
                : 'bg-[var(--surface-sunken)] border-[var(--line)] hover:border-[var(--line-strong)]'
            }`}
          >
            <div className="flex items-center gap-1.5">
              <span
                className="w-2 h-2 rounded-full shrink-0"
                style={{ backgroundColor: tier.color }}
              />
              <span className="text-[10px] font-medium text-[var(--text-2)] truncate">
                {tier.label.split('/')[0]}
              </span>
            </div>
            <div className="flex items-baseline justify-between mt-1">
              <span className="text-sm font-medium text-[var(--text)] tabular-nums">
                {tier.percentage}%
              </span>
              <span className="text-[10px] text-[var(--text-2)] tabular-nums">
                {Math.floor(tier.totalMinutes / 60)}h
              </span>
            </div>
          </button>
        ))}
      </div>
    </div>
  );
};

// ============================================================
// 5. HIGH-DENSITY 7-DAY VS 30-DAY COMPARATIVE COCKPIT GRID
// ============================================================

interface Comparative7d30dGridProps {
  summary: ComparativeAnalyticsSummary;
}

export const Comparative7d30dGrid: React.FC<Comparative7d30dGridProps> = ({
  summary
}) => {
  const { period7d, period30d, deltas } = summary;

  const metrics = [
    {
      title: 'Focus Execution Hours',
      unit: 'hrs',
      value7d: (period7d.focusMinutes / 60).toFixed(1),
      value30d: (period30d.focusMinutes / 60).toFixed(1),
      normalized30d: (period30d.focusMinutes / 4.28 / 60).toFixed(1),
      delta: deltas.focusTimePercent,
      isPositiveGood: true
    },
    {
      title: 'Habit Anchor Completions',
      unit: 'checks',
      value7d: period7d.habitCompletions,
      value30d: period30d.habitCompletions,
      normalized30d: Math.round(period30d.habitCompletions / 4.28),
      delta: deltas.habitsPercent,
      isPositiveGood: true
    },
    {
      title: 'Actionable Tasks Cleared',
      unit: 'tasks',
      value7d: period7d.tasksCompleted,
      value30d: period30d.tasksCompleted,
      normalized30d: Math.round(period30d.tasksCompleted / 4.28),
      delta: deltas.tasksPercent,
      isPositiveGood: true
    },
    {
      title: 'Average Reflection Mood',
      unit: '/ 4',
      value7d: period7d.avgMood.toFixed(1),
      value30d: period30d.avgMood.toFixed(1),
      normalized30d: period30d.avgMood.toFixed(1),
      delta: Math.round(deltas.moodDelta * 25), // convert 0-4 scale delta to percent
      isPositiveGood: true
    }
  ];

  return (
    <div className="p-4 rounded-xl bg-[var(--surface)] border border-[var(--line)] space-y-4">
      <div className="flex items-center justify-between pb-2 border-b border-[var(--line)]">
        <div>
          <h4 className="text-xs font-medium uppercase tracking-wider text-[var(--text)] flex items-center gap-1.5">
            <BarChart2 className="w-3.5 h-3.5 text-[var(--ember)]" />
            <span>High-Density 7-Day vs. 30-Day Comparative Cockpit</span>
          </h4>
          <p className="text-[11px] text-[var(--text-2)]">
            Normalized 7-day velocity versus 30-day baseline average
          </p>
        </div>
        <span className="text-[10px] tabular-nums px-2 py-0.5 rounded-md bg-[var(--surface-sunken)] text-[var(--text)] font-medium border border-[var(--line)]">
          Normalized Velocity
        </span>
      </div>

      {/* Comparison Rows */}
      <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
        {metrics.map(m => {
          const isUp = m.delta >= 0;
          return (
            <div
              key={m.title}
              className="p-3 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] flex flex-col justify-between gap-2.5"
            >
              <div className="flex items-center justify-between">
                <span className="text-xs font-medium text-[var(--text-2)]">
                  {m.title}
                </span>
                <span
                  className={`flex items-center gap-0.5 text-[11px] font-medium tabular-nums px-1.5 py-0.5 rounded-md border ${
                    isUp
                      ? 'border-[var(--line)] text-[var(--text)]'
                      : 'border-[var(--line)] text-[var(--text-2)]'
                  }`}
                >
                  {isUp ? <ArrowUpRight className="w-3 h-3 text-[var(--ember)]" /> : <ArrowDownRight className="w-3 h-3 text-[var(--text-2)]" />}
                  {isUp ? `+${m.delta}%` : `${m.delta}%`}
                </span>
              </div>

              {/* Comparative Values */}
              <div className="grid grid-cols-2 gap-2 pt-1 border-t border-[var(--line)]">
                <div>
                  <div className="text-[10px] uppercase text-[var(--text-2)]">Past 7 Days</div>
                  <div className="text-base font-medium text-[var(--text)] tabular-nums">
                    {m.value7d} <span className="text-[10px] text-[var(--text-2)] font-normal">{m.unit}</span>
                  </div>
                </div>

                <div>
                  <div className="text-[10px] uppercase text-[var(--text-2)]">30D Wk Avg</div>
                  <div className="text-base font-medium text-[var(--text-2)] tabular-nums">
                    {m.normalized30d} <span className="text-[10px] text-[var(--text-2)] font-normal">{m.unit}</span>
                  </div>
                </div>
              </div>

              {/* Comparative Mini Progress Ratio Bar */}
              <div className="w-full h-1.5 rounded-full bg-[var(--surface)] overflow-hidden flex border border-[var(--line)]">
                <div
                  className="h-full bg-[var(--primary)] transition-all duration-300"
                  style={{
                    width: `${Math.min(100, (Number(m.value7d) / (Number(m.normalized30d) || 1)) * 50)}%`
                  }}
                />
              </div>
            </div>
          );
        })}
      </div>
    </div>
  );
};

// ============================================================
// 6. RADIAL CIRCULAR PROGRESS GAUGES
// ============================================================

interface RadialGaugeProps {
  value: number; // 0-100
  title: string;
  subtitle: string;
  icon: React.ReactNode;
  strokeColor: string;
}

export const RadialProgressGauge: React.FC<RadialGaugeProps> = ({
  value,
  title,
  subtitle,
  icon,
  strokeColor
}) => {
  const radius = 38;
  const strokeWidth = 6;
  const circumference = 2 * Math.PI * radius;
  const clampedValue = Math.max(0, Math.min(100, Math.round(value)));
  const strokeDashoffset = circumference - (clampedValue / 100) * circumference;

  return (
    <div className="flex flex-col items-center p-3.5 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] transition-colors hover:border-[var(--line-strong)]">
      <div className="relative w-24 h-24 flex items-center justify-center">
        <svg viewBox="0 0 100 100" className="w-full h-full -rotate-90 transform">
          {/* Track */}
          <circle
            cx="50"
            cy="50"
            r={radius}
            fill="transparent"
            stroke="var(--surface)"
            strokeWidth={strokeWidth}
          />
          {/* Progress */}
          <circle
            cx="50"
            cy="50"
            r={radius}
            fill="transparent"
            stroke={strokeColor}
            strokeWidth={strokeWidth}
            strokeDasharray={circumference}
            strokeDashoffset={strokeDashoffset}
            strokeLinecap="round"
            className="transition-all duration-500 ease-out"
          />
        </svg>

        {/* Center Text */}
        <div className="absolute inset-0 flex flex-col items-center justify-center pointer-events-none">
          <div className="text-base font-medium text-[var(--text)] tabular-nums">
            {clampedValue}%
          </div>
          <div className="text-[10px] text-[var(--text-2)] flex items-center">
            {icon}
          </div>
        </div>
      </div>

      <div className="mt-2 text-center w-full">
        <div className="text-xs font-medium text-[var(--text)] truncate">
          {title}
        </div>
        <div className="text-[10px] text-[var(--text-2)] tabular-nums truncate mt-0.5">
          {subtitle}
        </div>
      </div>
    </div>
  );
};

export const RadialGaugeCluster: React.FC<{ metrics: RadialGaugeMetrics }> = ({ metrics }) => {
  return (
    <div className="grid grid-cols-2 sm:grid-cols-4 gap-3">
      <RadialProgressGauge
        value={metrics.focusGoalPercent}
        title="Focus Target"
        subtitle={`${metrics.averageDailyFocusMinutes}m / 120m daily`}
        icon={<Clock className="w-3 h-3 text-[var(--ember)]" />}
        strokeColor="var(--ember)"
      />
      <RadialProgressGauge
        value={metrics.habitConsistencyPercent}
        title="Habit Cadence"
        subtitle={`${metrics.totalActiveDays} active days`}
        icon={<CheckCircle2 className="w-3 h-3 text-[var(--cat-body)]" />}
        strokeColor="var(--cat-body)"
      />
      <RadialProgressGauge
        value={metrics.deepWorkPercent}
        title="Deep Work"
        subtitle="Uninterrupted focus"
        icon={<Zap className="w-3 h-3 text-[var(--cat-work)]" />}
        strokeColor="var(--cat-work)"
      />
      <RadialProgressGauge
        value={metrics.energyBalancePercent}
        title="Vitality Balance"
        subtitle="Sustainable pacing"
        icon={<Activity className="w-3 h-3 text-[var(--cat-mind)]" />}
        strokeColor="var(--cat-mind)"
      />
    </div>
  );
};

// ============================================================
// 7. MULTI-AXIS PILLAR SPIDER RADAR OVERLAY
// ============================================================

export const PillarRadarOverlay: React.FC<{ radarData: MultiAxisRadarData }> = ({ radarData }) => {
  const [selectedAxis, setSelectedAxis] = useState<number | null>(null);

  const cx = 130;
  const cy = 130;
  const maxRadius = 85;
  const numAxes = radarData.dimensions.length;

  const getCoordinates = (index: number, score: number) => {
    const angle = (index * 2 * Math.PI) / numAxes - Math.PI / 2;
    const r = (score / 100) * maxRadius;
    const x = cx + r * Math.cos(angle);
    const y = cy + r * Math.sin(angle);
    return { x, y, angle };
  };

  const points = radarData.dimensions.map((dim, i) => {
    const { x, y } = getCoordinates(i, dim.score);
    return `${x},${y}`;
  }).join(' ');

  const levels = [0.25, 0.5, 0.75, 1.0];
  const activeDim = selectedAxis !== null ? radarData.dimensions[selectedAxis] : null;

  return (
    <div className="p-4 rounded-xl bg-[var(--surface)] border border-[var(--line)]">
      <div className="flex items-center justify-between mb-3">
        <div className="flex items-center gap-2">
          <Compass className="w-4 h-4 text-[var(--ember)]" />
          <h3 className="text-sm font-medium text-[var(--text)]">
            Five-Pillar Equilibrium Radar
          </h3>
        </div>
        <div className="flex items-center gap-2">
          <span className="text-[11px] text-[var(--text-2)] hidden sm:inline">
            Dominant: <span className="text-[var(--text)] font-medium">{radarData.dominantAxis}</span>
          </span>
          <span className="text-[10px] tabular-nums px-2 py-0.5 rounded-md bg-[var(--surface-sunken)] text-[var(--ember)] font-medium border border-[var(--line)]">
            {radarData.overallSymmetryScore}% Symmetry
          </span>
        </div>
      </div>

      <div className="flex flex-col sm:flex-row items-center gap-4">
        {/* Radar SVG */}
        <div className="relative w-[260px] h-[260px] shrink-0 flex items-center justify-center">
          <svg viewBox="0 0 260 260" className="w-full h-full">
            {/* Concentric grid webs */}
            {levels.map((level, lvlIdx) => {
              const gridPts = radarData.dimensions.map((_, i) => {
                const { x, y } = getCoordinates(i, level * 100);
                return `${x},${y}`;
              }).join(' ');
              return (
                <polygon
                  key={lvlIdx}
                  points={gridPts}
                  fill="transparent"
                  stroke="var(--line)"
                  strokeWidth="1"
                  strokeDasharray={lvlIdx < 3 ? '3,3' : undefined}
                />
              );
            })}

            {/* Axis spokes */}
            {radarData.dimensions.map((dim, i) => {
              const { x, y } = getCoordinates(i, 100);
              return (
                <line
                  key={dim.key}
                  x1={cx}
                  y1={cy}
                  x2={x}
                  y2={y}
                  stroke="var(--line)"
                  strokeWidth="1"
                />
              );
            })}

            {/* Filled data polygon */}
            <polygon
              points={points}
              fill="var(--surface-sunken)"
              stroke="var(--primary)"
              strokeWidth="2"
            />

            {/* Node Points & Tap Targets */}
            {radarData.dimensions.map((dim, i) => {
              const { x, y } = getCoordinates(i, dim.score);
              const isSelected = selectedAxis === i;
              return (
                <g key={`point-${dim.key}`} className="cursor-pointer" onClick={() => setSelectedAxis(isSelected ? null : i)}>
                  <circle
                    cx={x}
                    cy={y}
                    r={isSelected ? 5 : 3.5}
                    fill={isSelected ? 'var(--ember)' : 'var(--primary)'}
                    stroke="var(--surface)"
                    strokeWidth="1.5"
                    className="transition-all"
                  />
                </g>
              );
            })}

            {/* Axis Labels */}
            {radarData.dimensions.map((dim, i) => {
              const angle = (i * 2 * Math.PI) / numAxes - Math.PI / 2;
              const labelR = maxRadius + 20;
              const lx = cx + labelR * Math.cos(angle);
              const ly = cy + labelR * Math.sin(angle);
              const isSelected = selectedAxis === i;

              return (
                <text
                  key={`label-${dim.key}`}
                  x={lx}
                  y={ly}
                  textAnchor="middle"
                  dominantBaseline="central"
                  onClick={() => setSelectedAxis(isSelected ? null : i)}
                  className={`text-[10px] font-medium cursor-pointer transition-colors ${
                    isSelected ? 'fill-[var(--ember)]' : 'fill-[var(--text-2)]'
                  }`}
                >
                  {dim.label}
                </text>
              );
            })}
          </svg>
        </div>

        {/* Dimension Breakdown Details */}
        <div className="flex-1 w-full space-y-2">
          <div className="text-[11px] uppercase tracking-wider text-[var(--text-2)]">
            Pillar Equilibrium Spectrum
          </div>
          <div className="space-y-1.5">
            {radarData.dimensions.map((dim, i) => {
              const isSelected = selectedAxis === i;
              return (
                <button
                  key={dim.key}
                  type="button"
                  onClick={() => setSelectedAxis(isSelected ? null : i)}
                  className={`w-full p-2 min-h-[44px] rounded-lg transition-colors cursor-pointer flex items-center justify-between border ${
                    isSelected
                      ? 'bg-[var(--surface-raised)] border-[var(--line-strong)]'
                      : 'bg-[var(--surface-sunken)] border-[var(--line)] hover:border-[var(--line-strong)]'
                  }`}
                >
                  <div className="flex items-center gap-2">
                    <span className="w-2 h-2 rounded-full" style={{ backgroundColor: dim.color || 'var(--primary)' }} />
                    <div className="text-left">
                      <div className="text-xs font-medium text-[var(--text)] flex items-center gap-1.5">
                        {dim.label}
                        <span className="text-[10px] text-[var(--text-2)] font-normal">
                          · {dim.details}
                        </span>
                      </div>
                    </div>
                  </div>

                  <div className="flex items-center gap-2">
                    <div className="w-16 h-1.5 rounded-full bg-[var(--surface)] border border-[var(--line)] overflow-hidden">
                      <div
                        className="h-full rounded-full transition-all"
                        style={{ width: `${dim.score}%`, backgroundColor: dim.color || 'var(--primary)' }}
                      />
                    </div>
                    <span className="text-xs font-medium text-[var(--text)] tabular-nums w-8 text-right">
                      {dim.score}
                    </span>
                  </div>
                </button>
              );
            })}
          </div>

          {activeDim && (
            <div className="p-2.5 rounded-lg bg-[var(--surface-raised)] border border-[var(--line)] text-xs text-[var(--text)] flex items-center justify-between mt-2">
              <span className="font-medium text-[var(--ember)]">{activeDim.label}:</span>
              <span className="text-[var(--text-2)] tabular-nums">{activeDim.details} ({activeDim.score}/100)</span>
            </div>
          )}
        </div>
      </div>
    </div>
  );
};

// ============================================================
// 8. MULTIVARIATE CORRELATIONS ANALYSIS
// ============================================================

export const MultivariateCorrelationsCard: React.FC<{ correlations: MultivariateCorrelationItem[] }> = ({
  correlations
}) => {
  const [isCollapsed, setIsCollapsed] = useState(false);

  if (!correlations || correlations.length === 0) {
    return null;
  }

  return (
    <div className="p-4 rounded-xl bg-[var(--surface)] border border-[var(--line)]">
      <div
        className="flex items-center justify-between cursor-pointer select-none"
        onClick={() => setIsCollapsed(!isCollapsed)}
      >
        <div className="flex items-center gap-2">
          <Activity className="w-4 h-4 text-[var(--ember)]" />
          <div>
            <h3 className="text-sm font-medium text-[var(--text)]">
              Multivariate Behavioral Drivers
            </h3>
            <p className="text-[11px] text-[var(--text-2)]">
              Correlations between sleep curfews, habits, focus, and evening mood
            </p>
          </div>
        </div>

        <button
          type="button"
          className="p-2 min-h-[44px] min-w-[44px] flex items-center justify-center rounded-lg text-[var(--text-2)] hover:text-[var(--text)] transition-colors"
          aria-label={isCollapsed ? 'Expand correlations' : 'Collapse correlations'}
        >
          {isCollapsed ? <ChevronDown className="w-4 h-4" /> : <ChevronUp className="w-4 h-4" />}
        </button>
      </div>

      {!isCollapsed && (
        <div className="mt-4 space-y-2.5">
          {correlations.map(item => {
            const isPositive = item.deltaPercent >= 0;
            return (
              <div
                key={item.key}
                className="p-3 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] flex flex-col sm:flex-row sm:items-center justify-between gap-2.5"
              >
                <div className="flex items-start gap-2.5">
                  <span className="w-8 h-8 rounded-lg bg-[var(--surface)] border border-[var(--line)] flex items-center justify-center shrink-0 text-sm">
                    {item.factorIcon}
                  </span>
                  <div>
                    <div className="flex items-center gap-2">
                      <span className="text-xs font-medium text-[var(--text)]">
                        {item.factorName}
                      </span>
                      <span className="text-[10px] uppercase px-1.5 py-0.5 rounded-md bg-[var(--surface)] border border-[var(--line)] text-[var(--text-2)]">
                        {item.confidence} confidence
                      </span>
                    </div>
                    <p className="text-[11px] text-[var(--text-2)] mt-0.5">
                      {item.insightProse}
                    </p>
                  </div>
                </div>

                <div className="flex items-center gap-3 self-end sm:self-center shrink-0">
                  <div className="text-right">
                    <span
                      className={`inline-flex items-center gap-0.5 text-xs font-medium tabular-nums px-2 py-0.5 rounded-md border ${
                        isPositive
                          ? 'border-[var(--line)] text-[var(--text)]'
                          : 'border-[var(--line)] text-[var(--text-2)]'
                      }`}
                    >
                      {isPositive ? <ArrowUpRight className="w-3 h-3 text-[var(--ember)]" /> : <ArrowDownRight className="w-3 h-3 text-[var(--text-2)]" />}
                      {isPositive ? `+${item.deltaPercent}%` : `${item.deltaPercent}%`}
                    </span>
                    <div className="text-[9px] tabular-nums text-[var(--text-2)] mt-0.5">
                      {item.sampleDays} days logged
                    </div>
                  </div>
                </div>
              </div>
            );
          })}
        </div>
      )}
    </div>
  );
};
