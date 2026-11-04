import {
  AppState,
  AdvancedAnalyticsData,
  WeeklyInsightsData,
  HabitMoodCorrelation,
  PillarBalance,
  UrgeAnalytics,
  WeeklyTopSkill,
  ConnectedTimeBlock,
  ConnectedTask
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
  'deep-work': { label: 'Deep Work', color: '#3B82F6' },
  'learning': { label: 'Learning & Wisdom', color: '#8B5CF6' },
  'fitness': { label: 'Movement & Body', color: '#10B981' },
  'mindfulness': { label: 'Mind & Somatics', color: '#06B6D4' },
  'recovery': { label: 'Rest & Care', color: '#F59E0B' },
  'admin': { label: 'Admin & Operations', color: '#64748B' },
  'personal': { label: 'Personal Growth', color: '#EC4899' },
  'spiritual': { label: 'Faith & Soul', color: '#6366F1' }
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
      color: '#A855F7'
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
    { tier: 'high', label: 'High Focus / Peak Flow', color: '#EF4444' },
    { tier: 'medium', label: 'Moderate Output', color: '#F59E0B' },
    { tier: 'low', label: 'Low Energy / Light Tasks', color: '#10B981' },
    { tier: 'recovery', label: 'Restorative / Recovery', color: '#06B6D4' }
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
