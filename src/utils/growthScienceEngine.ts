import type {
  BookResourceItem,
  CompoundingMetric,
  ConnectedGoal,
  ExplorationItem,
  LearnedItem,
  ReadingSessionRecord,
  TransformationCycle,
  TransformationDomain,
  VideoResourceItem,
  VirtueRecord,
} from '../types';
import { DateUtils } from './dateUtils';
import { isLearnedItemDue } from './spacedRepetitionEngine';
import { buildFranklinWeeklyMatrix } from './virtueEngine';
import { calcReadingPercent } from './libraryResourceEngine';

export interface CompoundingSparkPoint {
  date: string;
  value: number;
  normalizedY: number; // 0..1 where 1 is max
}

export interface CompoundingAnalytics {
  progressPct: number;
  activeDaysLogged: number;
  lallyAutomaticityPct: number; // Lally (2010) 66-day habit asymptotic curve
  lallyStageLabel: 'Initiating' | 'Building Groove' | 'Stabilizing' | 'Automatic';
  velocity7dPerDay: number;
  velocity30dPerDay: number;
  clear1PctMultiplier30d: number; // (1.01)^30 = 1.35x
  clear1PctMultiplier365d: number; // (1.01)^365 = 37.78x
  projected30dValue: number;
  estimatedDaysToTarget: number | null;
  sparklinePoints: CompoundingSparkPoint[];
}

export function computeCompoundingAnalytics(
  metric: CompoundingMetric,
  todayStr: string = DateUtils.todayStr()
): CompoundingAnalytics {
  const target = Math.max(1, Number(metric.targetValue) || 1);
  const current = Math.max(0, Number(metric.currentValue) || 0);
  const baseline = Math.max(0, Number(metric.baselineValue) || 0);
  const progressPct = Math.max(0, Math.min(100, Math.round((current / target) * 100)));

  const history = Array.isArray(metric.cumulativeHistory) ? metric.cumulativeHistory : [];
  const distinctDates = new Set(history.map(h => h.date).filter(Boolean));
  const activeDaysLogged = distinctDates.size;

  // Lally et al. (2010): asymptotic curve reaching ~95% automaticity at day 66 (tau = 22)
  const lallyRaw = activeDaysLogged <= 0 ? 0 : (1 - Math.exp(-activeDaysLogged / 22)) * 100;
  const lallyAutomaticityPct = Math.max(0, Math.min(100, Math.round(lallyRaw)));
  const lallyStageLabel: CompoundingAnalytics['lallyStageLabel'] =
    activeDaysLogged >= 50
      ? 'Automatic'
      : activeDaysLogged >= 21
        ? 'Stabilizing'
        : activeDaysLogged >= 7
          ? 'Building Groove'
          : 'Initiating';

  const start7d = DateUtils.addDays(todayStr, -6);
  const start30d = DateUtils.addDays(todayStr, -29);
  let delta7d = 0;
  let delta30d = 0;
  for (const pt of history) {
    if (!pt.date) continue;
    const d = Number(pt.delta) || 0;
    if (pt.date >= start7d && pt.date <= todayStr) delta7d += d;
    if (pt.date >= start30d && pt.date <= todayStr) delta30d += d;
  }

  const velocity7dPerDay = Number((delta7d / 7).toFixed(2));
  const velocity30dPerDay = Number((delta30d / 30).toFixed(2));
  const bestVelocity = velocity7dPerDay > 0 ? velocity7dPerDay : velocity30dPerDay;

  const remaining = Math.max(0, target - current);
  const estimatedDaysToTarget =
    remaining === 0
      ? 0
      : bestVelocity > 0
        ? Math.ceil(remaining / bestVelocity)
        : null;

  const projected30dValue = Number((current + bestVelocity * 30).toFixed(1));

  // Build >= 2 sparkline points so chart renders smoothly even after 0 or 1 log
  const rawSeries: Array<{ date: string; value: number }> =
    history.length >= 2
      ? history.slice(-14).map(h => ({ date: h.date, value: h.value }))
      : history.length === 1
        ? [
            { date: 'Start', value: baseline },
            { date: history[0].date, value: history[0].value },
          ]
        : [
            { date: 'Start', value: baseline },
            { date: todayStr, value: current },
          ];

  const maxVal = Math.max(1, ...rawSeries.map(p => p.value), baseline);
  const sparklinePoints: CompoundingSparkPoint[] = rawSeries.map(p => ({
    date: p.date,
    value: p.value,
    normalizedY: Math.max(0, Math.min(1, p.value / maxVal)),
  }));

  return {
    progressPct,
    activeDaysLogged,
    lallyAutomaticityPct,
    lallyStageLabel,
    velocity7dPerDay,
    velocity30dPerDay,
    clear1PctMultiplier30d: 1.35,
    clear1PctMultiplier365d: 37.78,
    projected30dValue,
    estimatedDaysToTarget,
    sparklinePoints,
  };
}

export type TranstheoreticalStage =
  | 'Contemplation'
  | 'Preparation'
  | 'Action'
  | 'Maintenance';

export interface TransformationScienceSummary {
  totalDomains: number;
  measuredDomains: number;
  measuredPct: number;
  activeCyclesCount: number;
  completedCyclesCount: number;
  stageOfChange: TranstheoreticalStage;
  sdtNeeds: {
    autonomyVitalityPct: number;
    competencePct: number;
    relatednessPct: number;
  };
}

const VITALITY_KEYS = new Set(['health', 'vitality', 'body', 'sleep', 'diet', 'mindset', 'resilience']);
const COMPETENCE_KEYS = new Set(['career', 'focus', 'learning', 'wealth', 'systems', 'execution', 'build', 'intellect']);
const RELATEDNESS_KEYS = new Set(['relationships', 'character', 'creativity', 'environment', 'joy', 'contribution']);

export function computeTransformationScience(
  domains: TransformationDomain[],
  cycles: TransformationCycle[],
  goals: ConnectedGoal[]
): TransformationScienceSummary {
  const totalDomains = domains.length;
  const measuredDomains = domains.filter(d => d.baseline?.status === 'measured').length;
  const measuredPct = totalDomains > 0 ? Math.round((measuredDomains / totalDomains) * 100) : 0;

  const activeCyclesCount = cycles.filter(c => c.status === 'active').length;
  const completedCyclesCount = cycles.filter(c => c.status === 'completed').length;

  let vitTotal = 0;
  let vitReady = 0;
  let compTotal = 0;
  let compReady = 0;
  let relTotal = 0;
  let relReady = 0;

  for (const d of domains) {
    const key = (d.key || '').toLowerCase();
    const hasActivity =
      d.baseline?.status === 'measured' ||
      (d.goalIds?.length || 0) > 0 ||
      (d.habitIds?.length || 0) > 0 ||
      (d.skillIds?.length || 0) > 0;
    if (VITALITY_KEYS.has(key)) {
      vitTotal++;
      if (hasActivity) vitReady++;
    } else if (RELATEDNESS_KEYS.has(key)) {
      relTotal++;
      if (hasActivity) relReady++;
    } else if (COMPETENCE_KEYS.has(key) || key) {
      compTotal++;
      if (hasActivity) compReady++;
    }
  }

  const activeGoalsCount = goals.filter(g => g.status === 'active' || g.status === 'completed').length;
  let stageOfChange: TranstheoreticalStage = 'Contemplation';
  if (completedCyclesCount >= 1 && (activeCyclesCount >= 1 || measuredDomains >= 5)) {
    stageOfChange = 'Maintenance';
  } else if (activeCyclesCount >= 1 || activeGoalsCount >= 2) {
    stageOfChange = 'Action';
  } else if (measuredDomains >= 1 || activeGoalsCount >= 1) {
    stageOfChange = 'Preparation';
  }

  return {
    totalDomains,
    measuredDomains,
    measuredPct,
    activeCyclesCount,
    completedCyclesCount,
    stageOfChange,
    sdtNeeds: {
      autonomyVitalityPct: vitTotal > 0 ? Math.round((vitReady / vitTotal) * 100) : 0,
      competencePct: compTotal > 0 ? Math.round((compReady / compTotal) * 100) : 0,
      relatednessPct: relTotal > 0 ? Math.round((relReady / relTotal) * 100) : 0,
    },
  };
}

export interface ExplorationScienceSummary {
  totalCount: number;
  exploringCount: number;
  committedCount: number;
  explorationSharePct: number;
  ambidexterityLabel: 'Fresh Canvas' | 'High Exploration' | 'Balanced Ambidexterity' | 'High Execution';
  totalQuestions: number;
  resolvedQuestions: number;
  curiosityClosurePct: number;
}

export function computeExplorationScience(items: ExplorationItem[]): ExplorationScienceSummary {
  const list = Array.isArray(items) ? items : [];
  let exploringCount = 0;
  let committedCount = 0;
  let totalQuestions = 0;
  let resolvedQuestions = 0;

  for (const item of list) {
    if (item.status === 'idea' || item.status === 'researching') {
      exploringCount++;
    } else if (item.status !== 'abandoned') {
      committedCount++;
    }
    const qs = Array.isArray(item.researchQuestions) ? item.researchQuestions : [];
    totalQuestions += qs.length;
    resolvedQuestions += qs.filter(q => q.resolved).length;
  }

  const activeTotal = exploringCount + committedCount;
  const explorationSharePct = activeTotal > 0 ? Math.round((exploringCount / activeTotal) * 100) : 0;

  // March (1991) Exploration-vs-Exploitation organizational learning balance
  let ambidexterityLabel: ExplorationScienceSummary['ambidexterityLabel'] = 'Fresh Canvas';
  if (activeTotal > 0) {
    if (explorationSharePct >= 70) ambidexterityLabel = 'High Exploration';
    else if (explorationSharePct <= 30) ambidexterityLabel = 'High Execution';
    else ambidexterityLabel = 'Balanced Ambidexterity';
  }

  const curiosityClosurePct =
    totalQuestions > 0 ? Math.round((resolvedQuestions / totalQuestions) * 100) : 0;

  return {
    totalCount: list.length,
    exploringCount,
    committedCount,
    explorationSharePct,
    ambidexterityLabel,
    totalQuestions,
    resolvedQuestions,
    curiosityClosurePct,
  };
}

export interface MemoryRetentionScienceSummary {
  totalItems: number;
  dueNowCount: number;
  meanEaseFactor: number;
  retentionIndexPct: number; // Ebbinghaus retrievability proxy across deck
  earlyCount: number; // seedling + familiar
  retainedCount: number; // retained + deep
  durableCount: number; // mastered
  retainedRatioPct: number;
}

export function computeMemoryRetentionScience(
  items: LearnedItem[],
  todayStr: string = DateUtils.todayStr()
): MemoryRetentionScienceSummary {
  const list = Array.isArray(items) ? items : [];
  if (list.length === 0) {
    return {
      totalItems: 0,
      dueNowCount: 0,
      meanEaseFactor: 2.5,
      retentionIndexPct: 0,
      earlyCount: 0,
      retainedCount: 0,
      durableCount: 0,
      retainedRatioPct: 0,
    };
  }

  let dueNowCount = 0;
  let efSum = 0;
  let retrievabilitySum = 0;
  let earlyCount = 0;
  let retainedCount = 0;
  let durableCount = 0;

  for (const item of list) {
    const due = isLearnedItemDue(item, todayStr);
    if (due) dueNowCount++;

    const ef = Number(item.easeFactor) || 2.5;
    efSum += ef;

    const reps = Math.max(0, Number(item.repetitions) || 0);
    const interval = Math.max(1, Number(item.intervalDays) || 1);
    // Ebbinghaus stability proxy: e^(-overdue/S) where S scales with interval & EF
    const stability = Math.max(1.5, interval * (ef / 2.2));
    const overdueDays =
      item.nextReviewDate && item.nextReviewDate < todayStr
        ? Math.max(0, DateUtils.daysBetween(item.nextReviewDate, todayStr))
        : 0;
    const baseStrength = reps === 0 ? 0.45 : Math.min(0.98, 0.62 + reps * 0.08);
    const retrievability = baseStrength * Math.exp(-overdueDays / stability);
    retrievabilitySum += Math.max(0.1, Math.min(1, retrievability));

    if (item.masteryLevel === 'mastered') durableCount++;
    else if (item.masteryLevel === 'deep' || item.masteryLevel === 'retained') retainedCount++;
    else earlyCount++;
  }

  const totalItems = list.length;
  const meanEaseFactor = Number((efSum / totalItems).toFixed(2));
  const retentionIndexPct = Math.round((retrievabilitySum / totalItems) * 100);
  const retainedRatioPct = Math.round(((retainedCount + durableCount) / totalItems) * 100);

  return {
    totalItems,
    dueNowCount,
    meanEaseFactor,
    retentionIndexPct,
    earlyCount,
    retainedCount,
    durableCount,
    retainedRatioPct,
  };
}

export interface LibraryScienceSummary {
  totalBooks: number;
  booksCompleted: number;
  booksActive: number;
  totalPagesRead: number;
  avgBookCompletionPct: number;
  totalVideos: number;
  videosCompleted: number;
  dualCodingActive: boolean; // Paivio (1971): visual + verbal channels both active
  totalReadingMinutes: number;
}

export function computeLibraryScience(
  books: BookResourceItem[],
  videos: VideoResourceItem[],
  readingSessions: ReadingSessionRecord[],
  completedVideoIds: Set<string> = new Set()
): LibraryScienceSummary {
  const bList = Array.isArray(books) ? books : [];
  const vList = Array.isArray(videos) ? videos : [];
  const rList = Array.isArray(readingSessions) ? readingSessions : [];

  let booksCompleted = 0;
  let booksActive = 0;
  let totalPagesRead = 0;
  let pctSum = 0;

  for (const b of bList) {
    const pct = calcReadingPercent(b.pagesRead || 0, b.totalPages || 0, b.chapters);
    pctSum += pct;
    totalPagesRead += Math.max(0, Number(b.pagesRead) || 0);
    if (b.status === 'completed' || pct >= 100) booksCompleted++;
    else if (b.status === 'reading' || pct > 0) booksActive++;
  }

  const videosCompleted = vList.filter(v => completedVideoIds.has(v.id)).length;
  const totalReadingMinutes = rList.reduce((acc, s) => acc + Math.max(0, Number(s.durationMinutes) || 0), 0);

  return {
    totalBooks: bList.length,
    booksCompleted,
    booksActive,
    totalPagesRead,
    avgBookCompletionPct: bList.length > 0 ? Math.round(pctSum / bList.length) : 0,
    totalVideos: vList.length,
    videosCompleted,
    dualCodingActive: (booksActive + booksCompleted) > 0 && (videosCompleted > 0 || vList.length > 0),
    totalReadingMinutes,
  };
}

export interface GrowthEcosystemSynergy {
  virtuesUpheldToday: number;
  virtueWeeklyAdherencePct: number;
  journalCountToday: number;
  dueRecallCount: number;
  retentionIndexPct: number;
  compoundingMetricsCount: number;
  avgCompoundingProgressPct: number;
  explorationCount: number;
  activeCyclesCount: number;
  synergyScorePct: number;
}

export function computeGrowthEcosystemSynergy(input: {
  todayStr: string;
  virtueRecords?: VirtueRecord[];
  journalCountToday: number;
  learnedItems?: LearnedItem[];
  compoundingMetrics?: CompoundingMetric[];
  explorationItems?: ExplorationItem[];
  transformationCycles?: TransformationCycle[];
}): GrowthEcosystemSynergy {
  const matrix = buildFranklinWeeklyMatrix(input.virtueRecords, input.todayStr);
  const todayRec = (input.virtueRecords || []).find(r => r.date === input.todayStr);
  const virtuesUpheldToday = Object.values(todayRec?.virtues || {}).filter(Boolean).length;

  const mem = computeMemoryRetentionScience(input.learnedItems || [], input.todayStr);
  const compList = input.compoundingMetrics || [];
  const avgComp =
    compList.length > 0
      ? Math.round(
          compList.reduce(
            (sum, m) => sum + Math.min(100, Math.round((Math.max(0, m.currentValue) / Math.max(1, m.targetValue)) * 100)),
            0
          ) / compList.length
        )
      : 0;
  const expList = input.explorationItems || [];
  const activeCyclesCount = (input.transformationCycles || []).filter(c => c.status === 'active').length;

  // Balanced cross-hub vitality score (0..100) across reflection, virtue, retention, compounding, and transformation
  const virtueScore = Math.min(25, Math.round((matrix.adherencePct / 100) * 25));
  const recallScore = mem.totalItems > 0 ? Math.min(25, Math.round((mem.retentionIndexPct / 100) * 25)) : 0;
  const compoundingScore = compList.length > 0 ? Math.min(25, Math.round((avgComp / 100) * 25)) : 0;
  const practiceScore =
    (input.journalCountToday > 0 ? 10 : 0) +
    (activeCyclesCount > 0 ? 10 : 0) +
    (expList.length > 0 ? 5 : 0);

  return {
    virtuesUpheldToday,
    virtueWeeklyAdherencePct: matrix.adherencePct,
    journalCountToday: input.journalCountToday,
    dueRecallCount: mem.dueNowCount,
    retentionIndexPct: mem.retentionIndexPct,
    compoundingMetricsCount: compList.length,
    avgCompoundingProgressPct: avgComp,
    explorationCount: expList.length,
    activeCyclesCount,
    synergyScorePct: Math.min(100, virtueScore + recallScore + compoundingScore + practiceScore),
  };
}
