import { AppState } from '../types';

export type PillarAxisKey = 'learn' | 'build' | 'body' | 'mind';
export type RebalanceTargetTab = 'learn' | 'timeblocking' | 'body' | 'reflect';

export interface PillarAxisScore {
  key: PillarAxisKey;
  subject: 'Learn' | 'Build' | 'Body' | 'Mind';
  score: number; // 0..100, strictly 0 baseline when zero evidence exists
  evidenceCount: number;
  breakdownLabel: string;
  targetTab: RebalanceTargetTab;
  actionLabel: string;
  theoryBasis: string;
}

export interface PillarBalanceReport {
  windowDays: number;
  referenceDate: string;
  axes: PillarAxisScore[];
  overallAverage: number;
  equilibriumIndex: number; // 0..100 evenness across all 4 domains (0 if inactive)
  weakestAxis: PillarAxisScore | null;
  strongestAxis: PillarAxisScore | null;
  hasAnyEvidence: boolean;
  rebalanceRecommendation: string;
}

function parseIsoDay(dateStr: string | undefined | null): number | null {
  if (!dateStr || typeof dateStr !== 'string') return null;
  const trimmed = dateStr.trim().slice(0, 10);
  const parts = trimmed.split('-').map(Number);
  if (parts.length !== 3 || parts.some(n => !Number.isFinite(n))) return null;
  const [y, m, d] = parts;
  return Math.floor(Date.UTC(y, m - 1, d) / 86400000);
}

export function getLocalIsoDate(now: Date = new Date()): string {
  const y = now.getFullYear();
  const m = String(now.getMonth() + 1).padStart(2, '0');
  const d = String(now.getDate()).padStart(2, '0');
  return `${y}-${m}-${d}`;
}

/**
 * Checks whether a YYYY-MM-DD (or ISO datetime) falls within [ref - (days - 1), ref].
 */
export function isWithinRollingDays(
  dateStr: string | undefined | null,
  referenceDateStr: string,
  days: number = 7
): boolean {
  const targetDay = parseIsoDay(dateStr);
  const refDay = parseIsoDay(referenceDateStr);
  if (targetDay === null || refDay === null) return false;
  const diff = refDay - targetDay;
  return diff >= 0 && diff < days;
}

const clampScore = (val: number): number => Math.max(0, Math.min(100, Math.round(val)));

/**
 * Computes an honest, zero-baseline 4-pillar behavioral balance report over a rolling 7-day window.
 * Research basis:
 * - Deci & Ryan (2000) Self-Determination Theory: sustainable thriving requires competence, autonomy & vitality.
 * - WHO (2020) Physical Activity & Sedentary Guidelines + Walker (2017) restorative sleep anchors.
 * - Ericsson (1993) Deliberate Practice & Karpicke (2008) active retrieval evidence.
 * - Hayes et al. (2006) ACT / Lieberman et al. (2007) Affect Labeling reflective awareness.
 *
 * Strictly zero baseline: unlogged pillars score 0 instead of inflated synthetic floors.
 */
export function computePillarBalanceReport(
  state: any,
  referenceDateStr: string = getLocalIsoDate()
): PillarBalanceReport {
  const WINDOW_DAYS = 7;
  const s = state || {};

  // 1. LEARN: Feynman retrieval attempts + books/learning events + learn tasks/timeblocks in 7d
  const feynmanList: any[] = s.feynmanAttempts || s.recallAttempts || [];
  const recentRecalls = feynmanList.filter((a: any) =>
    isWithinRollingDays(a.attemptedAt || a.createdAt, referenceDateStr, WINDOW_DAYS)
  ).length;
  const recentLearnNodes = new Set(
    (s.nodes || [])
      .filter((n: any) => n.p === 'learn' || n.p === 'reading' || /learn|read|study|skill/i.test(n.n || ''))
      .map((n: any) => n.id)
  );
  const recentLearnEvents = (s.ev || []).filter(
    (e: any) =>
      isWithinRollingDays(e.d, referenceDateStr, WINDOW_DAYS) &&
      (recentLearnNodes.has(e.n) || /learn|read|study|recall/i.test(e.n || ''))
  ).length;
  const recentLearnBlocks = (s.timeBlocks || []).filter(
    (b: any) =>
      isWithinRollingDays(b.date, referenceDateStr, WINDOW_DAYS) &&
      (b.status === 'done' || b.status === 'completed') &&
      /learn|study|read|research/i.test(`${b.category || ''} ${b.title || ''}`)
  ).length;
  const taskList: any[] = s.tasks || s.connectedTasks || [];
  const recentLearnTasks = taskList.filter(
    (t: any) =>
      (t.completed || t.status === 'done') &&
      isWithinRollingDays(t.completedAt || t.date || t.dueDate, referenceDateStr, WINDOW_DAYS) &&
      /learn|read|study|skill|book/i.test(`${t.category || ''} ${t.title || ''}`)
  ).length;

  const learnEvidence = recentRecalls + recentLearnEvents + recentLearnBlocks + recentLearnTasks;
  const learnScore = clampScore(
    recentRecalls * 18 + recentLearnEvents * 14 + recentLearnBlocks * 18 + recentLearnTasks * 15
  );

  // 2. BUILD: Completed execution tasks + completed deep-work/build timeblocks + project/work events in 7d
  const buildEvents = (s.ev || []).filter((e: any) => {
    if (!isWithinRollingDays(e.d, referenceDateStr, WINDOW_DAYS)) return false;
    const node = (s.nodes || []).find((n: any) => n.id === e.n);
    const parentId = node?.p || '';
    return parentId === 'work' || parentId === 'build' || /build|code|ship|work|project/i.test(`${e.n} ${node?.n || ''}`);
  }).length;

  const completedBuildTasks = taskList.filter(
    (t: any) =>
      (t.completed || t.status === 'done') &&
      isWithinRollingDays(t.completedAt || t.date || t.dueDate, referenceDateStr, WINDOW_DAYS) &&
      !/rest|sleep|mood/i.test(t.category || '')
  ).length;

  const completedBuildBlocks = (s.timeBlocks || []).filter(
    (b: any) =>
      (b.status === 'done' || b.status === 'completed') &&
      isWithinRollingDays(b.date, referenceDateStr, WINDOW_DAYS) &&
      !/sleep|rest|break/i.test(`${b.category || ''} ${b.title || ''}`)
  ).length;

  const buildEvidence = buildEvents + completedBuildTasks + completedBuildBlocks;
  const buildScore = clampScore(completedBuildTasks * 14 + completedBuildBlocks * 18 + buildEvents * 14);

  // 3. BODY: Workouts + body/care events + logged sleep entries in 7d
  const workoutList: any[] = s.workoutLogs || s.workoutSessions || [];
  const recentWorkouts = workoutList.filter((w: any) =>
    isWithinRollingDays(w.date || (w.timestamp ? new Date(w.timestamp).toISOString().slice(0, 10) : ''), referenceDateStr, WINDOW_DAYS)
  ).length;

  const recentBodyEvents = (s.ev || []).filter((e: any) => {
    if (!isWithinRollingDays(e.d, referenceDateStr, WINDOW_DAYS)) return false;
    const node = (s.nodes || []).find((n: any) => n.id === e.n);
    const parentId = node?.p || '';
    return parentId === 'body' || parentId === 'care' || /water|move|walk|sleep|stretch|hygiene|wash/i.test(`${e.n} ${node?.n || ''}`);
  }).length;

  const recentSleepLogs = (s.sleepLogs || []).filter((sleepItem: any) =>
    isWithinRollingDays(sleepItem.date, referenceDateStr, WINDOW_DAYS)
  ).length;

  const bodyEvidence = recentWorkouts + recentBodyEvents + recentSleepLogs;
  const bodyScore = clampScore(recentWorkouts * 22 + recentBodyEvents * 12 + recentSleepLogs * 12);

  // 4. MIND: Journals + mind/calm/reflection events + mood check-ins + urge surfing sessions in 7d
  const journalList: any[] = s.j || s.jr || [];
  const recentJournals = journalList.filter((entry: any) =>
    isWithinRollingDays(entry.d || entry.date || entry.createdAt, referenceDateStr, WINDOW_DAYS)
  ).length;

  const recentMindEvents = (s.ev || []).filter((e: any) => {
    if (!isWithinRollingDays(e.d, referenceDateStr, WINDOW_DAYS)) return false;
    const node = (s.nodes || []).find((n: any) => n.id === e.n);
    const parentId = node?.p || '';
    return parentId === 'mind' || /journal|breath|calm|meditat|urge|reflect/i.test(`${e.n} ${node?.n || ''}`);
  }).length;

  const recentMoodLogs = (s.moodLogs || []).filter((m: any) =>
    isWithinRollingDays(m.date, referenceDateStr, WINDOW_DAYS)
  ).length;

  const mindEvidence = recentJournals + recentMindEvents + recentMoodLogs;
  const mindScore = clampScore(recentJournals * 20 + recentMindEvents * 15 + recentMoodLogs * 15);

  const axes: PillarAxisScore[] = [
    {
      key: 'learn',
      subject: 'Learn',
      score: learnScore,
      evidenceCount: learnEvidence,
      breakdownLabel:
        learnEvidence === 0
          ? 'No study logs in last 7d'
          : `${recentRecalls} recall · ${recentLearnEvents + recentLearnBlocks + recentLearnTasks} study logs`,
      targetTab: 'learn',
      actionLabel: 'Practice Active Recall',
      theoryBasis: 'Karpicke & Roediger (2008) Retrieval Practice'
    },
    {
      key: 'build',
      subject: 'Build',
      score: buildScore,
      evidenceCount: buildEvidence,
      breakdownLabel:
        buildEvidence === 0
          ? 'No execution logs in last 7d'
          : `${completedBuildBlocks} focus blocks · ${completedBuildTasks} tasks`,
      targetTab: 'timeblocking',
      actionLabel: 'Plan Focus Block',
      theoryBasis: 'Deci & Ryan (2000) Competence Needs'
    },
    {
      key: 'body',
      subject: 'Body',
      score: bodyScore,
      evidenceCount: bodyEvidence,
      breakdownLabel:
        bodyEvidence === 0
          ? 'No body/sleep logs in last 7d'
          : `${recentWorkouts} workouts · ${recentBodyEvents + recentSleepLogs} vitality logs`,
      targetTab: 'body',
      actionLabel: 'Log Movement or Care',
      theoryBasis: 'WHO (2020) Physical Vitality Guidelines'
    },
    {
      key: 'mind',
      subject: 'Mind',
      score: mindScore,
      evidenceCount: mindEvidence,
      breakdownLabel:
        mindEvidence === 0
          ? 'No reflection logs in last 7d'
          : `${recentJournals} journals · ${recentMoodLogs + recentMindEvents} calm checks`,
      targetTab: 'reflect',
      actionLabel: 'Open Reflect & Ground',
      theoryBasis: 'Lieberman (2007) Affect Labeling & ACT'
    }
  ];

  const hasAnyEvidence = axes.some(a => a.evidenceCount > 0);
  const overallAverage = Math.round(axes.reduce((acc, a) => acc + a.score, 0) / axes.length);

  let equilibriumIndex = 0;
  if (hasAnyEvidence) {
    const activeAxesCount = axes.filter(a => a.score > 0).length;
    const variance =
      axes.reduce((sum, a) => sum + Math.pow(a.score - overallAverage, 2), 0) / axes.length;
    const stdDev = Math.sqrt(variance);
    const evennessScore = clampScore(100 - stdDev * 2);
    equilibriumIndex = clampScore(Math.round(evennessScore * (activeAxesCount / axes.length)));
  }

  const sortedAsc = [...axes].sort((a, b) => a.score - b.score || a.evidenceCount - b.evidenceCount);
  const sortedDesc = [...axes].sort((a, b) => b.score - a.score || b.evidenceCount - a.evidenceCount);
  const weakestAxis = hasAnyEvidence ? sortedAsc[0] : axes[0];
  const strongestAxis = hasAnyEvidence ? sortedDesc[0] : null;

  let rebalanceRecommendation =
    'Log one small practice, movement, study retrieval, or reflection today to establish your baseline.';
  if (hasAnyEvidence && weakestAxis) {
    if (weakestAxis.score === 0) {
      rebalanceRecommendation = `${weakestAxis.subject} has zero logged evidence over the past 7 days. Adding one small ${weakestAxis.subject.toLowerCase()} check-in restores SDT balance.`;
    } else if (strongestAxis && strongestAxis.score - weakestAxis.score >= 25) {
      rebalanceRecommendation = `${weakestAxis.subject} (${weakestAxis.score}%) trails ${strongestAxis.subject} (${strongestAxis.score}%). Consider one lightweight ${weakestAxis.subject.toLowerCase()} action today.`;
    } else {
      rebalanceRecommendation = `Your 4 behavioral pillars show balanced coverage (${equilibriumIndex}% equilibrium index over 7 days).`;
    }
  }

  return {
    windowDays: WINDOW_DAYS,
    referenceDate: referenceDateStr,
    axes,
    overallAverage,
    equilibriumIndex,
    weakestAxis,
    strongestAxis,
    hasAnyEvidence,
    rebalanceRecommendation
  };
}
