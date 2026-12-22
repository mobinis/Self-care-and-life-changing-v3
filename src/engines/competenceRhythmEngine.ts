import { WHOLE_LIFE_DOMAINS } from './wholeLifeCatalog';
import { addDays } from './scienceAndSky';
import { sanitizeMoneyPillarState } from './moneyPillarEngine';
import { sanitizeWholeLifeProgressState } from './wholeLifeEngine';
import type { AppState } from '../types';

export type CompetenceStageId =
  | 'EXPOSED'
  | 'RECOGNIZES'
  | 'EXPLAINS'
  | 'PRACTICED'
  | 'APPLIED'
  | 'CONSISTENT'
  | 'TEACHABLE';

export interface CompetenceStageSpec {
  id: CompetenceStageId;
  order: number;
  label: string;
  description: string;
}

export const COMPETENCE_STAGES: CompetenceStageSpec[] = [
  { id: 'EXPOSED', order: 0, label: 'Exposed', description: 'Discovered the domain' },
  { id: 'RECOGNIZES', order: 1, label: 'Recognizes', description: 'Spotting core patterns' },
  { id: 'EXPLAINS', order: 2, label: 'Explains', description: 'Completed a lesson or recall' },
  { id: 'PRACTICED', order: 3, label: 'Practiced', description: 'Passed check or tried action' },
  { id: 'APPLIED', order: 4, label: 'Applied', description: 'Lesson + check + real action' },
  { id: 'CONSISTENT', order: 5, label: 'Consistent', description: 'Repeated real-world practice' },
  { id: 'TEACHABLE', order: 6, label: 'Teachable', description: 'Sustained mastery ready to share' },
];

export interface DomainCompetenceItem {
  id: string;
  label: string;
  stage: CompetenceStageId;
  stageOrder: number;
  lessonsDone: number;
  totalLessons: number;
  exercisePassed: boolean;
  actionsLogged: number;
}

export interface CompetenceSummary {
  items: DomainCompetenceItem[];
  countsByStage: Record<CompetenceStageId, number>;
  avgStageIndex: number;
  appliedOrHigherCount: number;
  nextGentleStep: string;
}

export interface WeeklyRhythmDay {
  date: string;
  isActive: boolean;
  eventsCount: number;
  blocksDone: number;
  journalCount: number;
}

export interface WeeklyRhythmSummary {
  days: WeeklyRhythmDay[];
  activeDaysCount: number;
  restDaysCount: number;
  totalMoments: number;
  rhythmLabel: string;
  guiltFreeMessage: string;
  recoveryNote: string;
}

export function classifyCompetenceStage(input: {
  lessonsDone: number;
  totalLessons: number;
  exercisePassed: boolean;
  actionsLogged: number;
  recallCount?: number;
}): CompetenceStageId {
  const safeTotal = Math.max(1, input.totalLessons);
  const done = Math.max(0, input.lessonsDone);
  const actions = Math.max(0, input.actionsLogged);
  const recall = Math.max(0, input.recallCount ?? 0);

  if (done >= safeTotal && input.exercisePassed && actions >= 5) {
    return 'TEACHABLE';
  }
  if (done >= safeTotal && input.exercisePassed && actions >= 3) {
    return 'CONSISTENT';
  }
  if (done >= 1 && input.exercisePassed && actions >= 1) {
    return 'APPLIED';
  }
  if (input.exercisePassed || actions >= 2) {
    return 'PRACTICED';
  }
  if (done >= 1 || recall >= 1) {
    return 'EXPLAINS';
  }
  if (actions >= 1) {
    return 'RECOGNIZES';
  }
  return 'EXPOSED';
}

function stageOrderOf(id: CompetenceStageId): number {
  return COMPETENCE_STAGES.find((s) => s.id === id)?.order ?? 0;
}

export function computeCompetenceSummary(state: AppState): CompetenceSummary {
  const wl = sanitizeWholeLifeProgressState(state.wholeLifeProgress);
  const lessonSet = new Set(wl.completedLessonIds);
  const exerciseSet = new Set(wl.completedExerciseIds);

  const items: DomainCompetenceItem[] = WHOLE_LIFE_DOMAINS.map((dom) => {
    const lessonsDone = dom.lessons.filter((l) => lessonSet.has(l.id)).length;
    const exercisePassed = exerciseSet.has(dom.exercise.id);
    const actionsLogged = wl.practicalActionCounts[dom.id] ?? 0;
    const stage = classifyCompetenceStage({
      lessonsDone,
      totalLessons: dom.lessons.length,
      exercisePassed,
      actionsLogged,
    });
    return {
      id: dom.id,
      label: dom.shortTitle,
      stage,
      stageOrder: stageOrderOf(stage),
      lessonsDone,
      totalLessons: dom.lessons.length,
      exercisePassed,
      actionsLogged,
    };
  });

  // Include Money Pillar summary as a companion track when present
  const mp = sanitizeMoneyPillarState(state.moneyPillar);
  const moneyLessonsDone = Object.values(mp.lessonProgress).filter(
    (lp) => lp.explored || lp.exercisePassed || lp.reflectionSubmitted
  ).length;
  const moneyActions = mp.transactions.length + mp.ventures.length + mp.deliveries.length + mp.leads.length;
  const moneyPassed = mp.exerciseAttempts.some((a) => a.passed);
  const moneyStage = classifyCompetenceStage({
    lessonsDone: moneyLessonsDone,
    totalLessons: 6,
    exercisePassed: moneyPassed,
    actionsLogged: moneyActions,
  });
  items.push({
    id: 'pillar_money',
    label: 'Money & Ventures',
    stage: moneyStage,
    stageOrder: stageOrderOf(moneyStage),
    lessonsDone: moneyLessonsDone,
    totalLessons: Math.max(6, moneyLessonsDone),
    exercisePassed: moneyPassed,
    actionsLogged: moneyActions,
  });

  // Include active .clx packs if any progress exists
  if (state.clxLibrary) {
    for (const pkg of Object.values(state.clxLibrary.packages)) {
      const prog = state.clxLibrary.progressByPackage[pkg.manifest.packageId];
      const totalUnits = pkg.modules.reduce((acc, m) => acc + m.units.length, 0);
      const doneUnits = prog?.completedUnitIds.length ?? 0;
      const passedChecks = Object.values(prog?.exerciseResults ?? {}).filter((r) => r.passed).length;
      const cues = prog?.timestampNotes.length ?? 0;
      if (doneUnits > 0 || passedChecks > 0 || cues > 0) {
        const clxStage = classifyCompetenceStage({
          lessonsDone: doneUnits,
          totalLessons: Math.max(1, totalUnits),
          exercisePassed: passedChecks > 0,
          actionsLogged: cues + passedChecks,
        });
        items.push({
          id: `clx_${pkg.manifest.packageId}`,
          label: pkg.manifest.title,
          stage: clxStage,
          stageOrder: stageOrderOf(clxStage),
          lessonsDone: doneUnits,
          totalLessons: Math.max(1, totalUnits),
          exercisePassed: passedChecks > 0,
          actionsLogged: cues + passedChecks,
        });
      }
    }
  }

  const countsByStage: Record<CompetenceStageId, number> = {
    EXPOSED: 0,
    RECOGNIZES: 0,
    EXPLAINS: 0,
    PRACTICED: 0,
    APPLIED: 0,
    CONSISTENT: 0,
    TEACHABLE: 0,
  };
  let totalOrder = 0;
  let appliedOrHigherCount = 0;
  for (const item of items) {
    countsByStage[item.stage] += 1;
    totalOrder += item.stageOrder;
    if (item.stageOrder >= 4) appliedOrHigherCount += 1;
  }

  const avgStageIndex =
    items.length === 0 ? 0 : Math.round((totalOrder / items.length) * 10) / 10;

  const firstExposed = items.find((i) => i.stage === 'EXPOSED');
  const firstExplains = items.find((i) => i.stage === 'EXPLAINS');
  const nextGentleStep = firstExplains
    ? `Try one quick practice check in ${firstExplains.label} to move from Explains to Practiced.`
    : firstExposed
      ? `Read one short lesson in ${firstExposed.label} when you have 5 calm minutes.`
      : 'Pick one steady domain to teach or summarize in your own words this week.';

  return {
    items,
    countsByStage,
    avgStageIndex,
    appliedOrHigherCount,
    nextGentleStep,
  };
}

export function computeGuiltFreeWeeklyRhythm(
  state: AppState,
  today: string
): WeeklyRhythmSummary {
  const days: WeeklyRhythmDay[] = [];
  for (let i = 6; i >= 0; i -= 1) {
    const date = addDays(today, -i);
    const eventsCount = state.ev.filter((e) => e.d === date).length;
    const blocksDone = state.timeBlocks.filter((b) => b.date === date && b.completed).length;
    const journalCount = state.jr.filter(
      (j) => j.d === date && (j.folder ?? 'active') !== 'trash'
    ).length;
    days.push({
      date,
      isActive: eventsCount > 0 || blocksDone > 0 || journalCount > 0,
      eventsCount,
      blocksDone,
      journalCount,
    });
  }

  const activeDaysCount = days.filter((d) => d.isActive).length;
  const restDaysCount = 7 - activeDaysCount;
  const totalMoments = days.reduce(
    (sum, d) => sum + d.eventsCount + d.blocksDone + d.journalCount,
    0
  );

  let rhythmLabel: string;
  let guiltFreeMessage: string;
  let recoveryNote: string;

  if (activeDaysCount === 0) {
    rhythmLabel = 'Rest & Recovery Week';
    guiltFreeMessage = 'Zero check-ins is allowed. Returning whenever you are ready counts as progress.';
    recoveryNote = 'Start with one gentle 2-minute reflection or anchor whenever energy allows.';
  } else if (activeDaysCount <= 2) {
    rhythmLabel = 'Gentle Spark';
    guiltFreeMessage = `${activeDaysCount} active day${activeDaysCount === 1 ? '' : 's'} with ${restDaysCount} restorative rest day${restDaysCount === 1 ? '' : 's'}. Small returns rebuild momentum cleanly.`;
    recoveryNote = 'No streak debt here — protect your energy and keep one light step in sight.';
  } else if (activeDaysCount <= 5) {
    rhythmLabel = 'Steady Cadence';
    guiltFreeMessage = `${activeDaysCount} active days balanced with ${restDaysCount} recovery day${restDaysCount === 1 ? '' : 's'}. Sustainable rhythm beats burnout.`;
    recoveryNote = 'Rest days consolidate learning and keep consistency calm over months.';
  } else {
    rhythmLabel = 'Full Flow';
    guiltFreeMessage = `${activeDaysCount} active days this week (${totalMoments} logged moments). Make sure to leave deliberate breathing room.`;
    recoveryNote =
      restDaysCount === 0
        ? 'Consider protecting one quiet low-demand evening so full flow stays sustainable.'
        : 'Strong cadence with built-in recovery space.';
  }

  return {
    days,
    activeDaysCount,
    restDaysCount,
    totalMoments,
    rhythmLabel,
    guiltFreeMessage,
    recoveryNote,
  };
}
