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
  Sparkles,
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
    <div className="flex flex-col sm:flex-row items-center gap-6 p-4 rounded-3xl bg-[#1B211E]/90 border border-[#384A41]/80 shadow-md light:bg-white light:border-[#E5E3DA]">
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
            stroke="#242D29"
            strokeWidth={strokeWidth}
            className="light:stroke-[#F0EFEA]"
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
                className="transition-all duration-300 cursor-pointer hover:opacity-90"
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
              <span className="text-[10px] font-bold uppercase tracking-wider text-[#859A90] light:text-[#5C655E] truncate max-w-[110px]">
                {activeSlice.label}
              </span>
              <span className="text-xl font-black font-mono text-[#F4F7F4] light:text-[#1C221E] my-0.5">
                {activeSlice.percentage}%
              </span>
              <span className="text-[10px] font-mono text-[#34D399] font-bold">
                {Math.floor(activeSlice.minutes / 60)}h {activeSlice.minutes % 60}m
              </span>
            </>
          ) : (
            <>
              <span className="text-[10px] font-bold uppercase text-[#859A90]">Total Focus</span>
              <span className="text-xl font-black font-mono text-[#F4F7F4] light:text-[#1C221E]">
                {totalHours}h
              </span>
              <span className="text-[10px] text-[#859A90]">Logged</span>
            </>
          )}
        </div>
      </div>

      {/* Legend & Details Column */}
      <div className="flex-1 w-full space-y-2">
        <div className="flex items-center justify-between pb-1 border-b border-[#384A41]/40">
          <span className="text-xs font-bold text-[#859A90] uppercase tracking-wider">Category Allocation</span>
          <span className="text-xs font-mono font-bold text-[#E5A93C]">{totalHours}h total</span>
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
              className={`flex items-center justify-between p-2 rounded-xl border text-left transition-all ${
                activeSliceIndex === idx
                  ? 'bg-[#242D29] border-[#3D7D62] shadow-xs light:bg-[#EFECE6]'
                  : 'bg-[#18201C]/60 border-transparent hover:border-[#384A41]/40'
              }`}
            >
              <div className="flex items-center gap-2 min-w-0">
                <span
                  className="w-2.5 h-2.5 rounded-full shrink-0"
                  style={{ backgroundColor: s.color }}
                />
                <span className="text-xs font-bold text-[#F4F7F4] light:text-[#1C221E] truncate">
                  {s.label}
                </span>
              </div>
              <div className="flex items-center gap-2.5 shrink-0 font-mono text-xs">
                <span className="text-[#859A90]">
                  {Math.floor(s.minutes / 60)}h {s.minutes % 60}m
                </span>
                <span className="font-bold text-[#F4F7F4] light:text-[#1C221E] w-8 text-right">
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
    <div className="p-4 rounded-3xl bg-[#1B211E]/90 border border-[#384A41]/80 shadow-md space-y-3 light:bg-white light:border-[#E5E3DA]">
      {/* Header with KPI and Legend */}
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-2 pb-2 border-b border-[#384A41]/40">
        <div>
          <h4 className="text-xs font-black uppercase tracking-wider text-[#F4F7F4] light:text-[#1C221E]">
            Planned vs. Actual Focus Time
          </h4>
          <p className="text-[11px] text-[#859A90]">
            Execution adherence: <strong className="text-[#34D399] font-mono">{analysis.completionRatePercent}%</strong> across period
          </p>
        </div>

        <div className="flex items-center gap-4 text-xs font-mono">
          <div className="flex items-center gap-1.5">
            <span className="w-2.5 h-2.5 rounded-sm bg-[#384A41] light:bg-[#D4D2C9]" />
            <span className="text-[#859A90]">Planned</span>
          </div>
          <div className="flex items-center gap-1.5">
            <span className="w-2.5 h-2.5 rounded-sm bg-[#10B981]" />
            <span className="text-[#34D399] font-bold">Actual Completed</span>
          </div>
        </div>
      </div>

      {/* SVG Bars Grid */}
      <div className="relative pt-4 pb-1">
        <div className="flex items-end justify-between gap-2 h-[140px] px-2">
          {series.map(point => {
            const plannedHeight = (point.plannedMinutes / maxMinutes) * chartHeight;
            const actualHeight = (point.actualMinutes / maxMinutes) * chartHeight;
            const isSelected = selectedPoint?.date === point.date;

            return (
              <div
                key={point.date}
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
                    className={`w-2.5 sm:w-3.5 rounded-t-md transition-all duration-300 ${
                      isSelected
                        ? 'bg-[#4B6357] light:bg-[#B8B5AA]'
                        : 'bg-[#2A3730] group-hover:bg-[#3D5046] light:bg-[#E5E3DA]'
                    }`}
                    style={{ height: `${Math.max(4, plannedHeight)}px` }}
                  />

                  {/* Actual Bar */}
                  <div
                    className={`w-2.5 sm:w-3.5 rounded-t-md transition-all duration-300 ${
                      isSelected
                        ? 'bg-[#34D399] shadow-sm'
                        : 'bg-[#10B981] group-hover:bg-[#34D399]'
                    }`}
                    style={{ height: `${Math.max(4, actualHeight)}px` }}
                  />
                </div>

                {/* Day Label */}
                <span className={`text-[10px] font-mono tracking-tighter truncate max-w-[42px] transition-colors ${
                  isSelected ? 'text-[#34D399] font-bold' : 'text-[#859A90]'
                }`}>
                  {point.dayLabel}
                </span>
              </div>
            );
          })}
        </div>
      </div>

      {/* Interactive Tooltip Card */}
      {selectedPoint && (
        <div className="p-2.5 rounded-2xl bg-[#242D29] border border-[#3D7D62]/60 flex items-center justify-between text-xs animate-fade-in light:bg-[#F4F7F2] light:border-[#C5DDCF]">
          <div className="flex items-center gap-2">
            <Calendar className="w-3.5 h-3.5 text-[#34D399]" />
            <span className="font-bold text-[#F4F7F4] light:text-[#1C221E]">{selectedPoint.dayLabel} ({selectedPoint.date})</span>
          </div>
          <div className="flex items-center gap-3 font-mono text-[11px]">
            <span className="text-[#859A90]">Planned: {selectedPoint.plannedMinutes}m</span>
            <span className="text-[#34D399] font-bold">Actual: {selectedPoint.actualMinutes}m</span>
            <span className="py-0.5 px-1.5 rounded-md bg-[#10B981]/20 text-[#10B981] font-bold">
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

  // Gradient area path string
  const areaPathStr = `M ${habitCoords[0].x},${height - paddingY} ` +
    habitCoords.map(c => `L ${c.x},${c.y}`).join(' ') +
    ` L ${habitCoords[habitCoords.length - 1].x},${height - paddingY} Z`;

  return (
    <div className="p-4 rounded-3xl bg-[#1B211E]/90 border border-[#384A41]/80 shadow-md space-y-3 light:bg-white light:border-[#E5E3DA]">
      <div className="flex items-center justify-between pb-2 border-b border-[#384A41]/40">
        <div>
          <h4 className="text-xs font-black uppercase tracking-wider text-[#F4F7F4] light:text-[#1C221E] flex items-center gap-1.5">
            <TrendingUp className="w-3.5 h-3.5 text-[#34D399]" />
            <span>Habit Consistency & Mood Correlation</span>
          </h4>
          <p className="text-[11px] text-[#859A90]">
            Daily habit check-ins charted alongside evening reflection state
          </p>
        </div>

        <div className="flex items-center gap-3 text-xs font-mono">
          <span className="flex items-center gap-1.5 text-[#34D399]">
            <span className="w-2.5 h-0.5 bg-[#34D399]" /> Habits
          </span>
          <span className="flex items-center gap-1.5 text-[#E5A93C]">
            <span className="w-2 h-2 rounded-full bg-[#E5A93C]" /> Mood Rating
          </span>
        </div>
      </div>

      {/* SVG Line & Area Canvas */}
      <div className="relative w-full overflow-hidden">
        <svg viewBox={`0 0 ${width} ${height}`} className="w-full h-[120px] overflow-visible">
          <defs>
            <linearGradient id="habitAreaGradient" x1="0" y1="0" x2="0" y2="1">
              <stop offset="0%" stopColor="#10B981" stopOpacity="0.3" />
              <stop offset="100%" stopColor="#10B981" stopOpacity="0.0" />
            </linearGradient>
          </defs>

          {/* Area Fill */}
          <path d={areaPathStr} fill="url(#habitAreaGradient)" />

          {/* Habit Trend Line */}
          <polyline
            fill="none"
            stroke="#10B981"
            strokeWidth="2.5"
            strokeLinecap="round"
            strokeLinejoin="round"
            points={habitPointsStr}
          />

          {/* Points & Interactive Nodes */}
          {habitCoords.map((c, i) => (
            <g key={c.point.date}>
              <circle
                cx={c.x}
                cy={c.y}
                r="3.5"
                fill="#1B211E"
                stroke="#34D399"
                strokeWidth="2"
                className="cursor-pointer hover:scale-150 transition-transform"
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
                  fill="#E5A93C"
                  stroke="#121614"
                  strokeWidth="1"
                />
              )}
            </g>
          ))}
        </svg>

        {/* Date Footnotes */}
        <div className="flex justify-between text-[9px] font-mono text-[#859A90] px-3 mt-1">
          <span>{points[0]?.dayLabel}</span>
          <span>{points[Math.floor(points.length / 2)]?.dayLabel}</span>
          <span>{points[points.length - 1]?.dayLabel}</span>
        </div>
      </div>

      {/* Selected Day Point Inspector */}
      {activePoint && (
        <div className="p-2.5 rounded-2xl bg-[#242D29] border border-[#3D7D62]/60 flex items-center justify-between text-xs animate-fade-in light:bg-[#F4F7F2]">
          <div className="flex items-center gap-2">
            <span className="font-bold text-[#F4F7F4] light:text-[#1C221E]">{activePoint.dayLabel} ({activePoint.date})</span>
          </div>
          <div className="flex items-center gap-3 font-mono text-[11px]">
            <span className="text-[#34D399] font-bold">✨ {activePoint.habitsCompleted} Habits</span>
            <span className="text-[#E5A93C]">
              {activePoint.moodRating !== null
                ? `Mood: ${activePoint.moodRating}/4 ${['😢', '😔', '😐', '🙂', '😄'][activePoint.moodRating] || ''}`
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
    <div className="p-4 rounded-3xl bg-[#1B211E]/90 border border-[#384A41]/80 shadow-md space-y-3 light:bg-white light:border-[#E5E3DA]">
      <div className="flex items-center justify-between">
        <div>
          <h4 className="text-xs font-black uppercase tracking-wider text-[#F4F7F4] light:text-[#1C221E] flex items-center gap-1.5">
            <Zap className="w-3.5 h-3.5 text-[#E5A93C]" />
            <span>Energy & Cognitive Capacity Allocation</span>
          </h4>
          <p className="text-[11px] text-[#859A90]">
            Proportion of workload across peak flow, steady pace, and recovery
          </p>
        </div>
      </div>

      {/* Segmented Capacity Bar */}
      <div className="w-full h-3.5 rounded-xl bg-[#242D29] overflow-hidden flex p-0.5 gap-0.5 light:bg-[#EFECE6]">
        {breakdown.map(tier => {
          if (tier.percentage === 0) return null;
          return (
            <div
              key={tier.tier}
              onClick={() => {
                soundManager.playChime('click');
                setSelectedTier(selectedTier?.tier === tier.tier ? null : tier);
              }}
              style={{
                width: `${tier.percentage}%`,
                backgroundColor: tier.color
              }}
              className="h-full rounded-md cursor-pointer hover:opacity-90 transition-all"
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
            className={`p-2 rounded-2xl border text-left transition-all ${
              selectedTier?.tier === tier.tier
                ? 'bg-[#242D29] border-[#3D7D62] light:bg-[#EFECE6]'
                : 'bg-[#18201C]/60 border-[#384A41]/30 hover:border-[#384A41]'
            }`}
          >
            <div className="flex items-center gap-1.5">
              <span
                className="w-2 h-2 rounded-full shrink-0"
                style={{ backgroundColor: tier.color }}
              />
              <span className="text-[10px] font-bold text-[#859A90] truncate">
                {tier.label.split('/')[0]}
              </span>
            </div>
            <div className="flex items-baseline justify-between mt-1">
              <span className="text-sm font-black font-mono text-[#F4F7F4] light:text-[#1C221E]">
                {tier.percentage}%
              </span>
              <span className="text-[10px] font-mono text-[#859A90]">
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
    <div className="p-4 rounded-3xl bg-[#1B211E]/95 border border-[#384A41] shadow-lg space-y-4 light:bg-white light:border-[#E5E3DA]">
      <div className="flex items-center justify-between pb-2 border-b border-[#384A41]/40">
        <div>
          <h4 className="text-xs font-black uppercase tracking-wider text-[#F4F7F4] light:text-[#1C221E] flex items-center gap-1.5">
            <BarChart2 className="w-3.5 h-3.5 text-[#06B6D4]" />
            <span>High-Density 7-Day vs. 30-Day Comparative Cockpit</span>
          </h4>
          <p className="text-[11px] text-[#859A90]">
            Normalized 7-day velocity versus 30-day baseline average
          </p>
        </div>
        <span className="text-[10px] font-mono px-2 py-0.5 rounded-full bg-[#06B6D4]/10 text-[#06B6D4] font-bold border border-[#06B6D4]/20">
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
              className="p-3 rounded-2xl bg-[#18201C] border border-[#384A41]/60 flex flex-col justify-between gap-2.5 light:bg-[#FAF9F5] light:border-[#E5E3DA]"
            >
              <div className="flex items-center justify-between">
                <span className="text-xs font-bold text-[#859A90] light:text-[#5C655E]">
                  {m.title}
                </span>
                <span
                  className={`flex items-center gap-0.5 text-[11px] font-mono font-bold px-1.5 py-0.2 rounded-md ${
                    isUp
                      ? 'bg-[#10B981]/20 text-[#34D399]'
                      : 'bg-[#EF4444]/20 text-[#F87171]'
                  }`}
                >
                  {isUp ? <ArrowUpRight className="w-3 h-3" /> : <ArrowDownRight className="w-3 h-3" />}
                  {isUp ? `+${m.delta}%` : `${m.delta}%`}
                </span>
              </div>

              {/* Comparative Values */}
              <div className="grid grid-cols-2 gap-2 pt-1 border-t border-[#384A41]/30">
                <div>
                  <div className="text-[10px] uppercase text-[#859A90] font-mono">Past 7 Days</div>
                  <div className="text-base font-black font-mono text-[#F4F7F4] light:text-[#1C221E]">
                    {m.value7d} <span className="text-[10px] text-[#859A90] font-normal">{m.unit}</span>
                  </div>
                </div>

                <div>
                  <div className="text-[10px] uppercase text-[#859A90] font-mono">30D Wk Avg</div>
                  <div className="text-base font-black font-mono text-[#859A90] light:text-[#5C655E]">
                    {m.normalized30d} <span className="text-[10px] text-[#859A90] font-normal">{m.unit}</span>
                  </div>
                </div>
              </div>

              {/* Comparative Mini Progress Ratio Bar */}
              <div className="w-full h-1.5 rounded-full bg-[#242D29] overflow-hidden flex light:bg-[#E5E3DA]">
                <div
                  className="h-full bg-[#10B981] transition-all"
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
  badgeLabel?: string;
}

export const RadialProgressGauge: React.FC<RadialGaugeProps> = ({
  value,
  title,
  subtitle,
  icon,
  strokeColor
}) => {
  const radius = 38;
  const strokeWidth = 8;
  const circumference = 2 * Math.PI * radius;
  const clampedValue = Math.max(0, Math.min(100, Math.round(value)));
  const strokeDashoffset = circumference - (clampedValue / 100) * circumference;

  return (
    <div className="flex flex-col items-center p-3.5 rounded-2xl bg-[#18201C] border border-[#384A41]/60 light:bg-[#FAF9F5] light:border-[#E5E3DA] transition-all hover:border-[#34D399]/40">
      <div className="relative w-24 h-24 flex items-center justify-center">
        <svg viewBox="0 0 100 100" className="w-full h-full -rotate-90 transform">
          {/* Track */}
          <circle
            cx="50"
            cy="50"
            r={radius}
            fill="transparent"
            stroke="#242D29"
            strokeWidth={strokeWidth}
            className="light:stroke-[#E2DFD2]"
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
            className="transition-all duration-700 ease-out"
          />
        </svg>

        {/* Center Text */}
        <div className="absolute inset-0 flex flex-col items-center justify-center pointer-events-none">
          <div className="text-lg font-black font-mono text-[#F4F7F4] light:text-[#1C221E] tabular-nums">
            {clampedValue}%
          </div>
          <div className="text-[10px] text-[#859A90] light:text-[#5C655E] flex items-center">
            {icon}
          </div>
        </div>
      </div>

      <div className="mt-2 text-center w-full">
        <div className="text-xs font-bold text-[#F4F7F4] light:text-[#1C221E] truncate">
          {title}
        </div>
        <div className="text-[10px] text-[#859A90] light:text-[#5C655E] font-mono truncate mt-0.5">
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
        icon={<Clock className="w-2.5 h-2.5" />}
        strokeColor="#10B981"
      />
      <RadialProgressGauge
        value={metrics.habitConsistencyPercent}
        title="Habit Cadence"
        subtitle={`${metrics.totalActiveDays} active days`}
        icon={<CheckCircle2 className="w-2.5 h-2.5" />}
        strokeColor="#06B6D4"
      />
      <RadialProgressGauge
        value={metrics.deepWorkPercent}
        title="Deep Work"
        subtitle="Uninterrupted focus"
        icon={<Zap className="w-2.5 h-2.5" />}
        strokeColor="#8B5CF6"
      />
      <RadialProgressGauge
        value={metrics.energyBalancePercent}
        title="Vitality Balance"
        subtitle="Sustainable pacing"
        icon={<Activity className="w-2.5 h-2.5" />}
        strokeColor="#F59E0B"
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
    <div className="p-4 rounded-3xl bg-[#1B211E]/90 border border-[#384A41]/80 shadow-md light:bg-white light:border-[#E5E3DA]">
      <div className="flex items-center justify-between mb-3">
        <div className="flex items-center gap-2">
          <Compass className="w-4 h-4 text-[#34D399]" />
          <h3 className="text-sm font-bold text-[#F4F7F4] light:text-[#1C221E]">
            Five-Pillar Equilibrium Radar
          </h3>
        </div>
        <div className="flex items-center gap-2">
          <span className="text-[11px] font-mono text-[#859A90] light:text-[#5C655E] hidden sm:inline">
            Dominant: <span className="text-[#34D399] font-bold">{radarData.dominantAxis}</span>
          </span>
          <span className="text-[10px] font-mono px-2 py-0.5 rounded-full bg-[#10B981]/15 text-[#34D399] font-bold border border-[#10B981]/30 tabular-nums">
            {radarData.overallSymmetryScore}% Symmetry
          </span>
        </div>
      </div>

      <div className="flex flex-col sm:flex-row items-center gap-4">
        {/* Radar SVG */}
        <div className="relative w-[260px] h-[260px] shrink-0 flex items-center justify-center">
          <svg viewBox="0 0 260 260" className="w-full h-full">
            <defs>
              <linearGradient id="radarFillGrad" x1="0%" y1="0%" x2="100%" y2="100%">
                <stop offset="0%" stopColor="#10B981" stopOpacity="0.45" />
                <stop offset="100%" stopColor="#06B6D4" stopOpacity="0.2" />
              </linearGradient>
            </defs>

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
                  stroke="#384A41"
                  strokeWidth="1"
                  strokeDasharray={lvlIdx < 3 ? '3,3' : undefined}
                  className="light:stroke-[#DDD9CE]"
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
                  stroke="#384A41"
                  strokeWidth="1"
                  className="light:stroke-[#DDD9CE]"
                />
              );
            })}

            {/* Filled data polygon */}
            <polygon
              points={points}
              fill="url(#radarFillGrad)"
              stroke="#34D399"
              strokeWidth="2.5"
              className="drop-shadow-[0_0_8px_rgba(52,211,153,0.3)]"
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
                    r={isSelected ? 6 : 4}
                    fill={dim.color || '#34D399'}
                    stroke="#18201C"
                    strokeWidth="2"
                    className="transition-all"
                  />
                  {isSelected && (
                    <circle
                      cx={x}
                      cy={y}
                      r="9"
                      fill="transparent"
                      stroke={dim.color || '#34D399'}
                      strokeWidth="1.5"
                      strokeDasharray="2,2"
                    />
                  )}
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
                  className={`text-[10px] font-bold cursor-pointer transition-colors ${
                    isSelected ? 'fill-[#34D399]' : 'fill-[#859A90] light:fill-[#5C655E]'
                  }`}
                >
                  {dim.icon} {dim.label}
                </text>
              );
            })}
          </svg>
        </div>

        {/* Dimension Breakdown Details */}
        <div className="flex-1 w-full space-y-2">
          <div className="text-[11px] uppercase tracking-wider text-[#859A90] light:text-[#5C655E] font-mono">
            Pillar Equilibrium Spectrum
          </div>
          <div className="space-y-1.5">
            {radarData.dimensions.map((dim, i) => {
              const isSelected = selectedAxis === i;
              return (
                <div
                  key={dim.key}
                  onClick={() => setSelectedAxis(isSelected ? null : i)}
                  className={`p-2 rounded-xl transition-all cursor-pointer flex items-center justify-between border ${
                    isSelected
                      ? 'bg-[#10B981]/15 border-[#34D399]/50'
                      : 'bg-[#18201C] border-[#384A41]/40 hover:border-[#384A41]/80 light:bg-[#FAF9F5] light:border-[#E5E3DA]'
                  }`}
                >
                  <div className="flex items-center gap-2">
                    <span className="text-base">{dim.icon}</span>
                    <div>
                      <div className="text-xs font-bold text-[#F4F7F4] light:text-[#1C221E] flex items-center gap-1.5">
                        {dim.label}
                        <span className="text-[10px] text-[#859A90] font-normal font-mono">
                          · {dim.details}
                        </span>
                      </div>
                    </div>
                  </div>

                  <div className="flex items-center gap-2">
                    <div className="w-16 h-1.5 rounded-full bg-[#242D29] overflow-hidden light:bg-[#E5E3DA]">
                      <div
                        className="h-full rounded-full transition-all"
                        style={{ width: `${dim.score}%`, backgroundColor: dim.color || '#34D399' }}
                      />
                    </div>
                    <span className="text-xs font-mono font-bold text-[#F4F7F4] light:text-[#1C221E] tabular-nums w-8 text-right">
                      {dim.score}
                    </span>
                  </div>
                </div>
              );
            })}
          </div>

          {activeDim && (
            <div className="p-2.5 rounded-xl bg-[#10B981]/10 border border-[#10B981]/30 text-xs text-[#34D399] flex items-center justify-between mt-2">
              <span className="font-bold">{activeDim.icon} {activeDim.label}:</span>
              <span className="text-[#F4F7F4] light:text-[#1C221E] font-mono">{activeDim.details} ({activeDim.score}/100)</span>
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
    <div className="p-4 rounded-3xl bg-[#1B211E]/90 border border-[#384A41]/80 shadow-md light:bg-white light:border-[#E5E3DA]">
      <div
        className="flex items-center justify-between cursor-pointer select-none"
        onClick={() => setIsCollapsed(!isCollapsed)}
      >
        <div className="flex items-center gap-2">
          <Sparkles className="w-4 h-4 text-[#F59E0B]" />
          <div>
            <h3 className="text-sm font-bold text-[#F4F7F4] light:text-[#1C221E]">
              Multivariate Behavioral Drivers
            </h3>
            <p className="text-[11px] text-[#859A90] light:text-[#5C655E]">
              Correlations between sleep curfews, habits, focus, and evening mood
            </p>
          </div>
        </div>

        <button
          type="button"
          className="p-1 rounded-lg text-[#859A90] hover:text-[#F4F7F4] transition-colors"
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
                className="p-3 rounded-2xl bg-[#18201C] border border-[#384A41]/60 flex flex-col sm:flex-row sm:items-center justify-between gap-2.5 light:bg-[#FAF9F5] light:border-[#E5E3DA]"
              >
                <div className="flex items-start gap-2.5">
                  <span className="text-xl p-1.5 rounded-xl bg-[#242D29] shrink-0 light:bg-[#EAE7DD]">
                    {item.factorIcon}
                  </span>
                  <div>
                    <div className="flex items-center gap-2">
                      <span className="text-xs font-bold text-[#F4F7F4] light:text-[#1C221E]">
                        {item.factorName}
                      </span>
                      <span
                        className={`text-[9px] font-mono uppercase px-1.5 py-0.2 rounded font-semibold ${
                          item.confidence === 'high'
                            ? 'bg-[#10B981]/20 text-[#34D399]'
                            : item.confidence === 'moderate'
                            ? 'bg-[#06B6D4]/20 text-[#06B6D4]'
                            : 'bg-[#F59E0B]/20 text-[#FBBF24]'
                        }`}
                      >
                        {item.confidence} confidence
                      </span>
                    </div>
                    <p className="text-[11px] text-[#859A90] light:text-[#5C655E] mt-0.5">
                      {item.insightProse}
                    </p>
                  </div>
                </div>

                <div className="flex items-center gap-3 self-end sm:self-center shrink-0">
                  <div className="text-right">
                    <span
                      className={`inline-flex items-center gap-0.5 text-xs font-mono font-bold px-2 py-0.5 rounded-lg ${
                        isPositive
                          ? 'bg-[#10B981]/20 text-[#34D399]'
                          : 'bg-[#EF4444]/20 text-[#F87171]'
                      }`}
                    >
                      {isPositive ? <ArrowUpRight className="w-3 h-3" /> : <ArrowDownRight className="w-3 h-3" />}
                      {isPositive ? `+${item.deltaPercent}%` : `${item.deltaPercent}%`}
                    </span>
                    <div className="text-[9px] font-mono text-[#859A90] light:text-[#5C655E] mt-0.5">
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
