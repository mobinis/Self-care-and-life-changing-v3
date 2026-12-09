import {
  AppState,
  AdvancedAnalyticsData,
  WeeklyInsightsData,
  HabitMoodCorrelation,
  PillarBalance,
  UrgeAnalytics,
  WeeklyTopSkill,
  ConnectedTimeBlock,
  ConnectedTask,
  FrictionLogEntry,
  FrictionReason
} from '../types';
import { DateUtils } from './dateUtils';

export function computeAnalytics(state: AppState): AdvancedAnalyticsData {
  // 1. Habit-Mood correlations
  const correlations: HabitMoodCorrelation[] = [];
  const habits = state.nodes.filter(n => n.p !== '0');

  // Map journal entries by date
  const moodByDate = new Map<string, number>();
  state.jr.forEach(j => {
    moodByDate.set(j.d, j.m);
  });

  habits.forEach(habit => {
    const doneDates = new Set(state.ev.filter(e => e.n === habit.id).map(e => e.d));
    let sumDone = 0;
    let countDone = 0;
    let sumNotDone = 0;
    let countNotDone = 0;

    moodByDate.forEach((mood, date) => {
      if (doneDates.has(date)) {
        sumDone += mood;
        countDone++;
      } else {
        sumNotDone += mood;
        countNotDone++;
      }
    });

    if (countDone > 0) {
      const avgDone = sumDone / countDone;
      const avgNotDone = countNotDone > 0 ? sumNotDone / countNotDone : 2.0;
      const deltaPercent = Math.round(((avgDone - avgNotDone) / 4) * 100);
      correlations.push({
        habitName: habit.n,
        habitEmoji: habit.e,
        avgMoodDone: Number(avgDone.toFixed(1)),
        avgMoodNotDone: Number(avgNotDone.toFixed(1)),
        deltaPercent,
        totalDoneDays: countDone
      });
    }
  });

  // 2. Pillar Balance
  const pillarCounts = { learn: 0, build: 0, body: 0 };
  state.ev.forEach(e => {
    const node = state.nodes.find(n => n.id === e.n);
    if (node) {
      if (node.p === 'learn' || node.id === 'learn') pillarCounts.learn++;
      else if (node.p === 'build' || node.id === 'build') pillarCounts.build++;
      else if (node.p === 'body' || node.id === 'body') pillarCounts.body++;
    }
  });

  const totalPillars = (pillarCounts.learn + pillarCounts.build + pillarCounts.body) || 1;
  const learnPercent = Math.round((pillarCounts.learn / totalPillars) * 100);
  const buildPercent = Math.round((pillarCounts.build / totalPillars) * 100);
  const bodyPercent = Math.round((pillarCounts.body / totalPillars) * 100);

  let dominantPillar = 'Balanced';
  if (learnPercent >= 50) dominantPillar = 'Learn';
  else if (buildPercent >= 50) dominantPillar = 'Build';
  else if (bodyPercent >= 50) dominantPillar = 'Body';

  const pillarBalance: PillarBalance = {
    learnPercent,
    buildPercent,
    bodyPercent,
    dominantPillar
  };

  // 3. Urge Analytics
  const urges = state.urges;
  const totalUrges = urges.length;
  let totalIntensity = 0;
  let totalDrop = 0;
  let delayedCount = 0;
  let surfedCount = 0;
  const triggerMap: Record<string, number> = {};
  const sensationMap: Record<string, number> = {};

  urges.forEach(u => {
    totalIntensity += u.preIntensity;
    const post = u.postIntensity ?? u.preIntensity;
    totalDrop += (u.preIntensity - post);
    if (u.outcomeStatus === 'SURFED' || u.outcomeStatus === 'RESISTED') {
      delayedCount++;
    }
    if (u.outcomeStatus === 'SURFED') {
      surfedCount++;
    }
    if (u.trigger) {
      triggerMap[u.trigger] = (triggerMap[u.trigger] || 0) + 1;
    }
    u.somaticSensations.forEach(s => {
      sensationMap[s] = (sensationMap[s] || 0) + 1;
    });
  });

  const avgIntensity = totalUrges > 0 ? Number((totalIntensity / totalUrges).toFixed(1)) : 0;
  const avgIntensityDrop = totalUrges > 0 ? Number((totalDrop / totalUrges).toFixed(1)) : 0;
  const successRate = totalUrges > 0 ? Math.round((delayedCount / totalUrges) * 100) : 100;

  const topTriggers: [string, number][] = Object.entries(triggerMap)
    .sort((a, b) => b[1] - a[1])
    .slice(0, 4);

  const topSomaticSensations: [string, number][] = Object.entries(sensationMap)
    .sort((a, b) => b[1] - a[1])
    .slice(0, 4);

  const urgeAnalytics: UrgeAnalytics = {
    totalUrges,
    avgIntensity,
    delayedCount,
    successRate,
    topTriggers,
    avgIntensityDrop,
    surfedCount,
    topSomaticSensations
  };

  return {
    correlations,
    pillarBalance,
    urgeAnalytics
  };
}

export function computeWeeklyInsights(state: AppState): WeeklyInsightsData {
  const startDate = DateUtils.daysAgoStr(7);
  const endDate = DateUtils.todayStr();

  const recentEvents = state.ev.filter(e => e.d >= startDate && e.d <= endDate);
  const totalXp = recentEvents.reduce((acc, e) => acc + e.x, 0);
  const totalCompletions = recentEvents.length;

  const moodCounts = [0, 0, 0, 0, 0];
  let sumMood = 0;
  let moodTotal = 0;
  state.jr.filter(j => j.d >= startDate && j.d <= endDate).forEach(j => {
    if (j.m >= 0 && j.m <= 4) {
      moodCounts[j.m]++;
      sumMood += j.m;
      moodTotal++;
    }
  });

  const dominantMoodIndex = moodCounts.indexOf(Math.max(...moodCounts));
  const moodEmojis = ['😢', '😔', '😐', '🙂', '😄'];
  const moodLabels = ['Heavy', 'Low', 'Neutral', 'Good', 'Radiant'];

  // Top skills
  const skillCountMap = new Map<string, { xp: number; count: number; days: Set<string> }>();
  recentEvents.forEach(e => {
    const cur = skillCountMap.get(e.n) || { xp: 0, count: 0, days: new Set() };
    cur.xp += e.x;
    cur.count++;
    cur.days.add(e.d);
    skillCountMap.set(e.n, cur);
  });

  const topSkills: WeeklyTopSkill[] = [];
  skillCountMap.forEach((data, id) => {
    const node = state.nodes.find(n => n.id === id);
    if (node) {
      const activeDays = data.days.size;
      const hybridScore = data.xp * 0.4 + data.count * 10 + activeDays * 15;
      let momentumTag = '🌱 Consistent Anchor';
      if (activeDays >= 6) momentumTag = '🔥 7-Day Streak';
      else if (data.count >= 8) momentumTag = '💪 Master Reps';
      else if (data.xp >= 60) momentumTag = '⚡ High Growth';

      topSkills.push({
        id: node.id,
        name: node.n,
        emoji: node.e,
        nature: node.nature,
        importance: node.importance,
        xpEarned: data.xp,
        completionCount: data.count,
        activeDays,
        hybridScore,
        momentumTag
      });
    }
  });

  topSkills.sort((a, b) => b.hybridScore - a.hybridScore);

  return {
    startDate,
    endDate,
    totalXp,
    totalCompletions,
    dailyThreeDays: state.dailyThreeStreak.cur,
    topSkills: topSkills.slice(0, 4),
    moodCounts,
    dominantMoodIndex,
    dominantMoodEmoji: moodEmojis[dominantMoodIndex] || '🙂',
    dominantMoodLabel: moodLabels[dominantMoodIndex] || 'Good',
    averageMood: moodTotal > 0 ? Number((sumMood / moodTotal).toFixed(1)) : 3.0,
    gratitudeEntries: state.goodDeeds.slice(0, 3)
  };
}

// ============================================================
// BQ-018: EXTENDED ANALYTICS & TIME BLOCK AGGREGATIONS
// ============================================================

export interface DailyExecutionPoint {
  date: string;
  dayLabel: string;
  plannedMinutes: number;
  actualMinutes: number;
  efficiencyRatio: number;
}

export interface PlannedVsActualAnalysis {
  totalPlannedMinutes: number;
  totalActualMinutes: number;
  completionRatePercent: number;
  dailySeries: DailyExecutionPoint[];
  averageDailyPlannedMinutes: number;
  averageDailyActualMinutes: number;
}

export interface CategoryAllocationSlice {
  category: string;
  label: string;
  color: string;
  minutes: number;
  percentage: number;
  taskCount: number;
}

export interface EnergyAllocationBreakdown {
  tier: 'high' | 'medium' | 'low' | 'recovery';
  label: string;
  color: string;
  count: number;
  percentage: number;
  totalMinutes: number;
}

export interface HabitMoodTrendPoint {
  date: string;
  dayLabel: string;
  habitsCompleted: number;
  moodRating: number | null; // 0-4 scale or null
}

export interface ComparativeAnalyticsSummary {
  period7d: {
    focusMinutes: number;
    habitCompletions: number;
    tasksCompleted: number;
    avgMood: number;
    plannedMinutes: number;
  };
  period30d: {
    focusMinutes: number;
    habitCompletions: number;
    tasksCompleted: number;
    avgMood: number;
    plannedMinutes: number;
  };
  deltas: {
    focusTimePercent: number;
    habitsPercent: number;
    tasksPercent: number;
    moodDelta: number;
  };
}

const CATEGORY_META: Record<string, { label: string; color: string }> = {
  'deep-work': { label: 'Deep Work', color: 'var(--cat-work)' },
  'learning': { label: 'Learning & Wisdom', color: 'var(--cat-learn)' },
  'fitness': { label: 'Movement & Body', color: 'var(--cat-body)' },
  'mindfulness': { label: 'Mind & Somatics', color: 'var(--cat-mind)' },
  'recovery': { label: 'Rest & Care', color: 'var(--cat-rest)' },
  'admin': { label: 'Admin & Operations', color: 'var(--text-2)' },
  'personal': { label: 'Personal Growth', color: 'var(--cat-people)' },
  'spiritual': { label: 'Faith & Soul', color: 'var(--ember)' }
};

/**
 * Computes planned versus actual focus minutes for each day in the given window.
 */
export function computePlannedVsActualExecution(
  timeBlocks: ConnectedTimeBlock[] = [],
  days: number = 7
): PlannedVsActualAnalysis {
  const dailySeries: DailyExecutionPoint[] = [];
  let totalPlanned = 0;
  let totalActual = 0;

  for (let i = days - 1; i >= 0; i--) {
    const dStr = DateUtils.daysAgoStr(i);
    const dayLabel = DateUtils.getDayLabel(dStr);

    const blocksOnDay = (timeBlocks || []).filter(b => b.date === dStr);
    let dayPlanned = 0;
    let dayActual = 0;

    blocksOnDay.forEach(b => {
      const planned = b.estimatedDurationMinutes ?? b.durationMinutes ?? 30;
      dayPlanned += planned;

      if (b.outcome === 'completed' || b.isCompleted) {
        dayActual += (b.actualDurationMinutes ?? planned);
      } else if (b.outcome === 'partly_done') {
        dayActual += Math.round(planned * 0.5);
      }
    });

    totalPlanned += dayPlanned;
    totalActual += dayActual;

    const ratio = dayPlanned > 0 ? Math.min(100, Math.round((dayActual / dayPlanned) * 100)) : (dayActual > 0 ? 100 : 0);

    dailySeries.push({
      date: dStr,
      dayLabel,
      plannedMinutes: dayPlanned,
      actualMinutes: dayActual,
      efficiencyRatio: ratio
    });
  }

  const completionRatePercent = totalPlanned > 0
    ? Math.min(100, Math.round((totalActual / totalPlanned) * 100))
    : (totalActual > 0 ? 100 : 0);

  return {
    totalPlannedMinutes: totalPlanned,
    totalActualMinutes: totalActual,
    completionRatePercent,
    dailySeries,
    averageDailyPlannedMinutes: Math.round(totalPlanned / (days || 1)),
    averageDailyActualMinutes: Math.round(totalActual / (days || 1))
  };
}

/**
 * Computes category-wise time allocation across a time window.
 */
export function computeCategoryAllocation(
  timeBlocks: ConnectedTimeBlock[] = [],
  days: number = 30
): CategoryAllocationSlice[] {
  const startDate = DateUtils.daysAgoStr(days);
  const relevantBlocks = (timeBlocks || []).filter(b => b.date >= startDate);

  const categoryMap: Record<string, { minutes: number; count: number }> = {};
  let totalMinutes = 0;

  relevantBlocks.forEach(b => {
    const rawCat = (b.category || 'deep-work').toLowerCase();
    const duration = b.actualDurationMinutes ?? b.estimatedDurationMinutes ?? b.durationMinutes ?? 30;
    if (!categoryMap[rawCat]) {
      categoryMap[rawCat] = { minutes: 0, count: 0 };
    }
    categoryMap[rawCat].minutes += duration;
    categoryMap[rawCat].count += 1;
    totalMinutes += duration;
  });

  const slices: CategoryAllocationSlice[] = Object.entries(categoryMap).map(([catKey, data]) => {
    const meta = CATEGORY_META[catKey] || {
      label: catKey.charAt(0).toUpperCase() + catKey.slice(1).replace('-', ' '),
      color: 'var(--cat-learn)'
    };
    const percentage = totalMinutes > 0 ? Math.round((data.minutes / totalMinutes) * 100) : 0;
    return {
      category: catKey,
      label: meta.label,
      color: meta.color,
      minutes: data.minutes,
      percentage,
      taskCount: data.count
    };
  });

  // Sort descending by minutes
  return slices.sort((a, b) => b.minutes - a.minutes);
}

/**
 * Computes workload distribution across energy levels (high, medium, low, recovery).
 */
export function computeEnergyAllocation(
  tasks: ConnectedTask[] = [],
  timeBlocks: ConnectedTimeBlock[] = []
): EnergyAllocationBreakdown[] {
  const energyTally: Record<'high' | 'medium' | 'low' | 'recovery', { count: number; minutes: number }> = {
    high: { count: 0, minutes: 0 },
    medium: { count: 0, minutes: 0 },
    low: { count: 0, minutes: 0 },
    recovery: { count: 0, minutes: 0 }
  };

  let totalCount = 0;

  // Tally from tasks
  (tasks || []).forEach(t => {
    const rawEnergy = (t as unknown as { energyLevel?: string }).energyLevel;
    const level: 'high' | 'medium' | 'low' | 'recovery' =
      rawEnergy === 'high' || rawEnergy === 'medium' || rawEnergy === 'low' || rawEnergy === 'recovery'
        ? rawEnergy
        : (t.priority === 'critical' || t.priority === 'high' ? 'high' : t.priority === 'low' ? 'low' : 'medium');

    if (energyTally[level]) {
      energyTally[level].count++;
      energyTally[level].minutes += (t.actualDurationMinutes ?? t.estimatedDurationMinutes ?? 30);
      totalCount++;
    }
  });

  // Tally from time blocks with priority/energy
  (timeBlocks || []).forEach(b => {
    const rawEnergy = (b as unknown as { energyLevel?: string }).energyLevel;
    const level: 'high' | 'medium' | 'low' | 'recovery' =
      rawEnergy === 'high' || rawEnergy === 'medium' || rawEnergy === 'low' || rawEnergy === 'recovery'
        ? rawEnergy
        : (b.priority === 'critical' || b.priority === 'high' ? 'high' :
           b.priority === 'low' ? 'low' :
           b.category === 'recovery' || b.category === 'rest' ? 'recovery' : 'medium');
    energyTally[level].count++;
    energyTally[level].minutes += (b.actualDurationMinutes ?? b.estimatedDurationMinutes ?? b.durationMinutes ?? 30);
    totalCount++;
  });

  const tiers: Array<{ tier: 'high' | 'medium' | 'low' | 'recovery'; label: string; color: string }> = [
    { tier: 'high', label: 'High Focus / Peak Flow', color: 'var(--danger)' },
    { tier: 'medium', label: 'Moderate Output', color: 'var(--warn)' },
    { tier: 'low', label: 'Low Energy / Light Tasks', color: 'var(--ok)' },
    { tier: 'recovery', label: 'Restorative / Recovery', color: 'var(--cat-mind)' }
  ];

  return tiers.map(t => {
    const data = energyTally[t.tier];
    const percentage = totalCount > 0 ? Math.round((data.count / totalCount) * 100) : 0;
    return {
      tier: t.tier,
      label: t.label,
      color: t.color,
      count: data.count,
      percentage,
      totalMinutes: data.minutes
    };
  });
}

/**
 * Computes daily habit completion count alongside evening journal mood for trend correlation.
 */
export function computeHabitMoodTrendSeries(
  state: AppState,
  days: number = 14
): HabitMoodTrendPoint[] {
  const points: HabitMoodTrendPoint[] = [];

  for (let i = days - 1; i >= 0; i--) {
    const dateStr = DateUtils.daysAgoStr(i);
    const dayLabel = DateUtils.getDayLabel(dateStr);

    const habitsDone = (state.ev || []).filter(e => e.d === dateStr).length;

    // Mood rating from journal entries on this date (0-4)
    const journalEntry = (state.jr || []).find(j => j.d === dateStr);
    const moodRating = journalEntry && journalEntry.m !== undefined ? journalEntry.m : null;

    points.push({
      date: dateStr,
      dayLabel,
      habitsCompleted: habitsDone,
      moodRating
    });
  }

  return points;
}

/**
 * Computes 7-Day vs 30-Day comparative metrics and percentage variance deltas.
 */
export function computeComparativeMetrics(state: AppState): ComparativeAnalyticsSummary {
  const d7Str = DateUtils.daysAgoStr(7);
  const d30Str = DateUtils.daysAgoStr(30);

  // 7-day computations
  const blocks7d = (state.connectedTimeBlocks || []).filter(b => b.date >= d7Str);
  const focus7d = blocks7d
    .filter(b => b.outcome === 'completed' || b.isCompleted)
    .reduce((acc, b) => acc + (b.actualDurationMinutes ?? b.estimatedDurationMinutes ?? 30), 0);
  const planned7d = blocks7d.reduce((acc, b) => acc + (b.estimatedDurationMinutes ?? 30), 0);
  const habits7d = (state.ev || []).filter(e => e.d >= d7Str).length;
  const tasks7d = (state.connectedTasks || []).filter(t => t.status === 'done' && t.updatedAt >= Date.now() - 7 * 86400000).length;

  const moods7d = (state.jr || []).filter(j => j.d >= d7Str && j.m !== undefined).map(j => j.m);
  const avgMood7d = moods7d.length > 0 ? Number((moods7d.reduce((a, b) => a + b, 0) / moods7d.length).toFixed(1)) : 3.0;

  // 30-day computations
  const blocks30d = (state.connectedTimeBlocks || []).filter(b => b.date >= d30Str);
  const focus30d = blocks30d
    .filter(b => b.outcome === 'completed' || b.isCompleted)
    .reduce((acc, b) => acc + (b.actualDurationMinutes ?? b.estimatedDurationMinutes ?? 30), 0);
  const planned30d = blocks30d.reduce((acc, b) => acc + (b.estimatedDurationMinutes ?? 30), 0);
  const habits30d = (state.ev || []).filter(e => e.d >= d30Str).length;
  const tasks30d = (state.connectedTasks || []).filter(t => t.status === 'done' && t.updatedAt >= Date.now() - 30 * 86400000).length;

  const moods30d = (state.jr || []).filter(j => j.d >= d30Str && j.m !== undefined).map(j => j.m);
  const avgMood30d = moods30d.length > 0 ? Number((moods30d.reduce((a, b) => a + b, 0) / moods30d.length).toFixed(1)) : 3.0;

  // Scaled 7-day rate vs weekly average across 30-days for normalized comparison
  const weeklyAvgFocus30d = Math.round(focus30d / 4.28);
  const focusDelta = weeklyAvgFocus30d > 0
    ? Math.round(((focus7d - weeklyAvgFocus30d) / weeklyAvgFocus30d) * 100)
    : 0;

  const weeklyAvgHabits30d = Math.round(habits30d / 4.28);
  const habitsDelta = weeklyAvgHabits30d > 0
    ? Math.round(((habits7d - weeklyAvgHabits30d) / weeklyAvgHabits30d) * 100)
    : 0;

  const tasksDelta = tasks30d > 0
    ? Math.round(((tasks7d * 4.28 - tasks30d) / tasks30d) * 100)
    : 0;

  const moodDelta = Number((avgMood7d - avgMood30d).toFixed(1));

  return {
    period7d: {
      focusMinutes: focus7d,
      habitCompletions: habits7d,
      tasksCompleted: tasks7d,
      avgMood: avgMood7d,
      plannedMinutes: planned7d
    },
    period30d: {
      focusMinutes: focus30d,
      habitCompletions: habits30d,
      tasksCompleted: tasks30d,
      avgMood: avgMood30d,
      plannedMinutes: planned30d
    },
    deltas: {
      focusTimePercent: focusDelta,
      habitsPercent: habitsDelta,
      tasksPercent: tasksDelta,
      moodDelta
    }
  };
}

export type TimeHorizon = '7d' | '14d' | '30d' | '90d';

export function horizonToDays(horizon: TimeHorizon | number): number {
  if (typeof horizon === 'number') return horizon;
  switch (horizon) {
    case '7d': return 7;
    case '14d': return 14;
    case '30d': return 30;
    case '90d': return 90;
    default: return 7;
  }
}

export interface RadialGaugeMetrics {
  focusGoalPercent: number;        // Actual focus minutes vs daily target (e.g., 120m daily target)
  habitConsistencyPercent: number; // Habit completion rate across tracked days
  deepWorkPercent: number;          // % of minutes in deep-work / creative
  energyBalancePercent: number;     // Proportion of recovery / low energy preventing burnout
  averageDailyFocusMinutes: number;
  totalActiveDays: number;
}

/**
 * Computes radial circular gauge metrics for a given time window
 */
export function computeRadialGaugeMetrics(
  state: AppState,
  horizon: TimeHorizon | number = '7d'
): RadialGaugeMetrics {
  const days = horizonToDays(horizon);
  const startDate = DateUtils.daysAgoStr(days);

  // Time block executions
  const relevantBlocks = (state.connectedTimeBlocks || []).filter(b => b.date >= startDate);
  let totalActualMinutes = 0;
  let deepWorkMinutes = 0;
  let recoveryMinutes = 0;
  const activeDaysSet = new Set<string>();

  relevantBlocks.forEach(b => {
    if (b.outcome === 'completed' || b.isCompleted) {
      const mins = b.actualDurationMinutes ?? b.estimatedDurationMinutes ?? b.durationMinutes ?? 30;
      totalActualMinutes += mins;
      activeDaysSet.add(b.date);

      const cat = (b.category || '').toLowerCase();
      if (cat === 'deep-work' || cat === 'code' || cat === 'writing' || cat === 'creative') {
        deepWorkMinutes += mins;
      } else if (cat === 'recovery' || cat === 'health' || cat === 'mindset' || cat === 'care') {
        recoveryMinutes += mins;
      }
    }
  });

  const avgDailyFocus = Math.round(totalActualMinutes / (days || 1));
  const dailyTargetMinutes = 120; // 2 hours daily baseline
  const focusGoalPercent = Math.min(100, Math.round((avgDailyFocus / dailyTargetMinutes) * 100));

  // Habit consistency
  const habitEvents = (state.ev || []).filter(e => e.d >= startDate);
  const totalHabits = state.nodes.filter(n => n.p !== '0' || n.nature === 'habit').length || 1;
  const totalPossible = totalHabits * days;
  const habitConsistencyPercent = totalPossible > 0
    ? Math.min(100, Math.round((habitEvents.length / totalPossible) * 100))
    : 0;

  // Deep work ratio
  const deepWorkPercent = totalActualMinutes > 0
    ? Math.min(100, Math.round((deepWorkMinutes / totalActualMinutes) * 100))
    : 0;

  // Energy Balance
  const energyBalancePercent = totalActualMinutes > 0
    ? Math.min(100, Math.round(((recoveryMinutes * 2 + deepWorkMinutes) / (totalActualMinutes * 1.5)) * 100))
    : 0;

  return {
    focusGoalPercent,
    habitConsistencyPercent,
    deepWorkPercent,
    energyBalancePercent,
    averageDailyFocusMinutes: avgDailyFocus,
    totalActiveDays: activeDaysSet.size
  };
}

export interface MultivariateCorrelationItem {
  key: string;
  factorName: string;
  factorIcon: string;
  category: 'habit' | 'sleep' | 'focus';
  deltaPercent: number;
  sampleDays: number;
  insightProse: string;
  confidence: 'high' | 'moderate' | 'emerging';
}

/**
 * Computes deep correlations between habits, sleep/curfew consistency, and daily mood
 */
export function computeMultivariateCorrelations(
  state: AppState,
  horizon: TimeHorizon | number = '30d'
): MultivariateCorrelationItem[] {
  const days = horizonToDays(horizon);
  const startDate = DateUtils.daysAgoStr(days);

  // Map mood by date (0-4)
  const moodByDate = new Map<string, number>();
  (state.jr || []).forEach(j => {
    if (j.d >= startDate && typeof j.m === 'number') {
      moodByDate.set(j.d, j.m);
    }
  });

  const items: MultivariateCorrelationItem[] = [];

  // 1. Habit-level correlations
  const habits = state.nodes.filter(n => n.p !== '0' || n.nature === 'habit');
  habits.forEach(habit => {
    const doneDates = new Set(
      (state.ev || []).filter(e => e.n === habit.id && e.d >= startDate).map(e => e.d)
    );

    let sumDone = 0;
    let countDone = 0;
    let sumNotDone = 0;
    let countNotDone = 0;

    moodByDate.forEach((mood, d) => {
      if (doneDates.has(d)) {
        sumDone += mood;
        countDone++;
      } else {
        sumNotDone += mood;
        countNotDone++;
      }
    });

    if (countDone >= 2) {
      const avgDone = sumDone / countDone;
      const avgNotDone = countNotDone > 0 ? sumNotDone / countNotDone : 2.0;
      const deltaPercent = Math.round(((avgDone - avgNotDone) / 4) * 100);

      items.push({
        key: `habit_${habit.id}`,
        factorName: habit.n,
        factorIcon: habit.e || '✨',
        category: 'habit',
        deltaPercent,
        sampleDays: countDone,
        confidence: countDone >= 7 ? 'high' : countDone >= 4 ? 'moderate' : 'emerging',
        insightProse: deltaPercent >= 0
          ? `Completing "${habit.n}" is associated with a +${deltaPercent}% uplift in evening mood.`
          : `Skipping "${habit.n}" drops recorded energy by ${Math.abs(deltaPercent)}%.`
      });
    }
  });

  // 2. Circadian Screen Curfew adherence correlation
  const curfewConfig = state.circadianConfig;
  if (curfewConfig && curfewConfig.enabled) {
    let curfewCompliantMoodSum = 0;
    let curfewCompliantCount = 0;
    let curfewBreachedMoodSum = 0;
    let curfewBreachedCount = 0;

    // Check evening screen time logs or blocks past 22:00
    const lateNightDates = new Set<string>();
    (state.connectedTimeBlocks || []).forEach(b => {
      if (b.startTime >= '22:00' && (b.category === 'work' || b.category === 'digital' || b.category === 'deep-work')) {
        lateNightDates.add(b.date);
      }
    });

    moodByDate.forEach((mood, d) => {
      if (lateNightDates.has(d)) {
        curfewBreachedMoodSum += mood;
        curfewBreachedCount++;
      } else {
        curfewCompliantMoodSum += mood;
        curfewCompliantCount++;
      }
    });

    if (curfewCompliantCount >= 2) {
      const avgCompliant = curfewCompliantMoodSum / curfewCompliantCount;
      const avgBreached = curfewBreachedCount > 0 ? curfewBreachedMoodSum / curfewBreachedCount : 2.0;
      const deltaPercent = Math.round(((avgCompliant - avgBreached) / 4) * 100);

      items.push({
        key: 'circadian_screen_curfew',
        factorName: 'Circadian Screen Curfew',
        factorIcon: '🌙',
        category: 'sleep',
        deltaPercent,
        sampleDays: curfewCompliantCount,
        confidence: curfewCompliantCount >= 7 ? 'high' : 'moderate',
        insightProse: `Respecting the ${curfewConfig.screenCurfewHoursBeforeSleep}h pre-sleep screen curfew produces a +${deltaPercent}% surge in next-day mood.`
      });
    }
  }

  // 3. Deep Work (>60m) Focus Day correlation
  const focusDatesWith60m = new Set<string>();
  const dailyFocusMinutes = new Map<string, number>();
  (state.connectedTimeBlocks || []).forEach(b => {
    if (b.outcome === 'completed' || b.isCompleted) {
      const mins = b.actualDurationMinutes ?? b.estimatedDurationMinutes ?? 30;
      dailyFocusMinutes.set(b.date, (dailyFocusMinutes.get(b.date) || 0) + mins);
    }
  });

  dailyFocusMinutes.forEach((mins, d) => {
    if (mins >= 60) focusDatesWith60m.add(d);
  });

  let deepDayMoodSum = 0;
  let deepDayCount = 0;
  let lightDayMoodSum = 0;
  let lightDayCount = 0;

  moodByDate.forEach((mood, d) => {
    if (focusDatesWith60m.has(d)) {
      deepDayMoodSum += mood;
      deepDayCount++;
    } else {
      lightDayMoodSum += mood;
      lightDayCount++;
    }
  });

  if (deepDayCount >= 2) {
    const avgDeep = deepDayMoodSum / deepDayCount;
    const avgLight = lightDayCount > 0 ? lightDayMoodSum / lightDayCount : 2.0;
    const deltaPercent = Math.round(((avgDeep - avgLight) / 4) * 100);

    items.push({
      key: 'deep_work_focus',
      factorName: '60m+ Deep Work Days',
      factorIcon: '⚡',
      category: 'focus',
      deltaPercent,
      sampleDays: deepDayCount,
      confidence: deepDayCount >= 7 ? 'high' : 'moderate',
      insightProse: `Days with over 60 minutes of uninterrupted focus show a +${deltaPercent}% higher evening fulfillment.`
    });
  }

  // Sort by highest positive impact
  return items.sort((a, b) => b.deltaPercent - a.deltaPercent);
}

export interface MultiAxisRadarDimension {
  key: string;
  label: string;
  score: number; // 0 to 100
  color: string;
  icon: string;
  details: string;
}

export interface MultiAxisRadarData {
  dimensions: MultiAxisRadarDimension[];
  dominantAxis: string;
  overallSymmetryScore: number; // 0 to 100
}

/**
 * Computes multi-axis balanced radar polygon scores across 5 pillars
 */
export function computeMultiAxisPillarRadar(
  state: AppState,
  horizon: TimeHorizon | number = '30d'
): MultiAxisRadarData {
  const days = horizonToDays(horizon);
  const startDate = DateUtils.daysAgoStr(days);

  // 1. Learn (Recall, books, wisdom)
  const learnEvents = (state.ev || []).filter(e => {
    if (e.d < startDate) return false;
    const node = (state.nodes || []).find(n => n.id === e.n);
    return node ? node.p === 'learn' || node.id === 'learn' : false;
  }).length;
  const readingSessions = (state.readingSessions || []).filter(r => r.date >= startDate).length;
  const learnRaw = learnEvents * 10 + readingSessions * 15;
  const learnScore = Math.min(100, Math.max(0, Math.round(learnRaw * (30 / days))));

  // 2. Build (Deep work, projects, tasks)
  const buildEvents = (state.ev || []).filter(e => {
    if (e.d < startDate) return false;
    const node = (state.nodes || []).find(n => n.id === e.n);
    return node ? node.p === 'build' || node.id === 'build' : false;
  }).length;
  const completedTasks = (state.connectedTasks || []).filter(t => t.status === 'done').length;
  const buildRaw = buildEvents * 8 + completedTasks * 6;
  const buildScore = Math.min(100, Math.max(0, Math.round(buildRaw * (30 / days))));

  // 3. Body (Calisthenics, movement, workouts)
  const bodyEvents = (state.ev || []).filter(e => {
    if (e.d < startDate) return false;
    const node = (state.nodes || []).find(n => n.id === e.n);
    return node ? node.p === 'body' || node.id === 'body' : false;
  }).length;
  const workoutSessions = (state.workoutSessions || []).filter(w => w.date >= startDate).length;
  const bodyRaw = bodyEvents * 10 + workoutSessions * 20;
  const bodyScore = Math.min(100, Math.max(0, Math.round(bodyRaw * (30 / days))));

  // 4. Mind (Urge surfing, breathwork, meditation)
  const urgesSurfed = (state.urges || []).filter(u => u.d >= startDate && u.outcomeStatus === 'SURFED').length;
  const reflections = (state.jr || []).filter(j => j.d >= startDate).length;
  const mindRaw = urgesSurfed * 15 + reflections * 10;
  const mindScore = Math.min(100, Math.max(0, Math.round(mindRaw * (30 / days))));

  // 5. Care (Kindness, virtues, relationships)
  const deeds = (state.impactDeeds || []).filter(d => d.date >= startDate).length;
  const goodDeeds = (state.goodDeeds || []).filter(d => d.d >= startDate).length;
  const virtuesChecked = (state.virtueRecords || []).filter(v => v.date >= startDate).length;
  const careRaw = deeds * 15 + goodDeeds * 10 + virtuesChecked * 10;
  const careScore = Math.min(100, Math.max(0, Math.round(careRaw * (30 / days))));

  const dimensions: MultiAxisRadarDimension[] = [
    { key: 'learn', label: 'Learn & Wisdom', score: learnScore, color: 'var(--cat-learn)', icon: 'learn', details: `${learnEvents} items studied` },
    { key: 'build', label: 'Build & Deep Flow', score: buildScore, color: 'var(--cat-work)', icon: 'build', details: `${completedTasks} tasks shipped` },
    { key: 'body', label: 'Body & Vitality', score: bodyScore, color: 'var(--cat-body)', icon: 'body', details: `${workoutSessions} workouts completed` },
    { key: 'mind', label: 'Mind & Defusion', score: mindScore, color: 'var(--cat-mind)', icon: 'mind', details: `${urgesSurfed} urges surfed` },
    { key: 'care', label: 'Care & Virtues', score: careScore, color: 'var(--cat-people)', icon: 'care', details: `${deeds + goodDeeds} deeds logged` }
  ];

  // Zero-floor equilibrium: unstarted profiles read Unstarted / 0% Symmetry
  const activeCount = dimensions.filter(d => d.score > 0).length;
  const sorted = [...dimensions].sort((a, b) => b.score - a.score);
  const dominantAxis = activeCount === 0 ? 'Unstarted' : (sorted[0]?.label || 'Balanced');

  // Coverage-weighted symmetry variance
  const avg = dimensions.reduce((acc, d) => acc + d.score, 0) / dimensions.length;
  const variance = dimensions.reduce((acc, d) => acc + Math.pow(d.score - avg, 2), 0) / dimensions.length;
  const overallSymmetryScore = activeCount === 0
    ? 0
    : Math.max(0, Math.min(100, Math.round((100 - Math.sqrt(variance)) * (activeCount / dimensions.length))));

  return {
    dimensions,
    dominantAxis,
    overallSymmetryScore
  };
}

export interface FrictionReasonStat {
  reason: FrictionReason;
  label: string;
  emoji: string;
  count: number;
  percentage: number;
}

export interface FrictionPatternAnalysis {
  totalLogs: number;
  snoozeCount: number;
  missCount: number;
  pauseCount: number;
  topReason: FrictionReasonStat | null;
  breakdown: FrictionReasonStat[];
  peakWindow: 'morning' | 'afternoon' | 'evening' | 'night' | 'none';
  peakWindowLabel: string;
  recommendation: string;
}

const FRICTION_LABELS: Record<FrictionReason, { label: string; emoji: string }> = {
  low_energy: { label: 'Not Enough Energy', emoji: '🔋' },
  lack_of_focus: { label: 'Lack of Focus', emoji: '🎯' },
  unclear_steps: { label: 'Unclear Instructions', emoji: '❓' },
  environment_distraction: { label: 'Distraction / Interruption', emoji: '📱' },
  need_more_time: { label: 'Behind / Need More Time', emoji: '⏳' },
  overwhelmed: { label: 'Feeling Overwhelmed', emoji: '🌊' },
  hormonal_shift: { label: 'Bodily / Circadian Shift', emoji: '🌙' },
  unexpected_emergency: { label: 'Unexpected Priority', emoji: '🚨' },
  forgot: { label: 'Missed Cue / Forgot', emoji: '💭' },
  muscle_memory_autopilot: { label: 'Autopilot Routine Slip', emoji: '🔄' },
  other: { label: 'Other Context', emoji: '✏️' }
};

export function analyzeFrictionPatterns(frictionLogs: FrictionLogEntry[] = []): FrictionPatternAnalysis {
  const logs = Array.isArray(frictionLogs) ? frictionLogs : [];
  const totalLogs = logs.length;

  if (totalLogs === 0) {
    return {
      totalLogs: 0,
      snoozeCount: 0,
      missCount: 0,
      pauseCount: 0,
      topReason: null,
      breakdown: [],
      peakWindow: 'none',
      peakWindowLabel: 'No data yet',
      recommendation: 'Log reasons whenever you snooze or pause an alarm to reveal your peak resistance windows.'
    };
  }

  let snoozeCount = 0;
  let missCount = 0;
  let pauseCount = 0;
  const counts = new Map<FrictionReason, number>();
  const windowCounts: Record<'morning' | 'afternoon' | 'evening' | 'night', number> = {
    morning: 0,
    afternoon: 0,
    evening: 0,
    night: 0
  };

  for (const log of logs) {
    const reason = (log.reason && FRICTION_LABELS[log.reason] ? log.reason : 'other') as FrictionReason;
    counts.set(reason, (counts.get(reason) || 0) + 1);

    if (log.actionTaken === 'snooze') snoozeCount++;
    else if (log.actionTaken === 'miss') missCount++;
    else pauseCount++;

    const ts = Number(log.timestamp);
    if (Number.isFinite(ts) && ts > 0) {
      const hour = new Date(ts).getHours();
      if (hour >= 5 && hour < 12) windowCounts.morning++;
      else if (hour >= 12 && hour < 17) windowCounts.afternoon++;
      else if (hour >= 17 && hour < 22) windowCounts.evening++;
      else windowCounts.night++;
    }
  }

  const breakdown: FrictionReasonStat[] = Array.from(counts.entries())
    .map(([reason, count]) => ({
      reason,
      label: FRICTION_LABELS[reason].label,
      emoji: FRICTION_LABELS[reason].emoji,
      count,
      percentage: Math.round((count / totalLogs) * 100)
    }))
    .sort((a, b) => b.count - a.count);

  const topReason = breakdown[0] || null;
  const sortedWindows = (Object.entries(windowCounts) as Array<['morning' | 'afternoon' | 'evening' | 'night', number]>)
    .sort((a, b) => b[1] - a[1]);
  const topWin = sortedWindows[0]?.[1] > 0 ? sortedWindows[0][0] : 'none';
  const peakWindowLabels: Record<'morning' | 'afternoon' | 'evening' | 'night' | 'none', string> = {
    morning: 'Morning (05:00–12:00)',
    afternoon: 'Afternoon (12:00–17:00)',
    evening: 'Evening (17:00–22:00)',
    night: 'Night (22:00–05:00)',
    none: 'Balanced across hours'
  };

  let recommendation = 'Track friction after snoozes for 5–7 days to tune your alarm windows.';
  if (topReason?.reason === 'low_energy' || topReason?.reason === 'hormonal_shift') {
    recommendation = 'Low energy leads your friction logs — shift heavy blocks earlier or activate Minimum Viable Day (MVD) when fatigued.';
  } else if (topReason?.reason === 'lack_of_focus' || topReason?.reason === 'environment_distraction') {
    recommendation = 'Focus/distraction drives most snoozes — try 15m Time Boxing sprints and mute distracting apps before this window.';
  } else if (topReason?.reason === 'unclear_steps' || topReason?.reason === 'overwhelmed') {
    recommendation = 'Ambiguity or overwhelm stalls execution — split big tasks into 3 micro-actions (⚡ 3x 15m) ahead of time.';
  } else if (topReason?.reason === 'need_more_time') {
    recommendation = 'Tasks frequently overrun — add a 15m Auto-Buffer between blocks or extend block duration.';
  }

  return {
    totalLogs,
    snoozeCount,
    missCount,
    pauseCount,
    topReason,
    breakdown,
    peakWindow: topWin,
    peakWindowLabel: peakWindowLabels[topWin],
    recommendation
  };
}


