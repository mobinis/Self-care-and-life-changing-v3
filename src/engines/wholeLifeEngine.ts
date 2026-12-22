import {
  WHOLE_LIFE_DOMAINS,
  findWholeLifeDomain,
  findWholeLifeLesson,
} from './wholeLifeCatalog';
import type {
  AppState,
  WholeLifeDomainReadiness,
  WholeLifeDomainSpec,
  WholeLifePortfolioSummary,
  WholeLifeProgressState,
} from '../types';

const VALID_DOMAIN_IDS = new Set(WHOLE_LIFE_DOMAINS.map((d) => d.id));
const VALID_LESSON_IDS = new Set(
  WHOLE_LIFE_DOMAINS.flatMap((d) => d.lessons.map((l) => l.id))
);
const VALID_EXERCISE_IDS = new Set(WHOLE_LIFE_DOMAINS.map((d) => d.exercise.id));

const FORBIDDEN_RECORD_KEYS = new Set(['__proto__', 'constructor', 'prototype']);

export function createInitialWholeLifeProgressState(nowMs = Date.now()): WholeLifeProgressState {
  return {
    activeDomainId: WHOLE_LIFE_DOMAINS[0].id,
    completedLessonIds: [],
    completedExerciseIds: [],
    practicalActionCounts: {},
    updatedAtMs: nowMs,
  };
}

export function sanitizeWholeLifeProgressState(raw: unknown): WholeLifeProgressState {
  const base = createInitialWholeLifeProgressState(0);
  if (!raw || typeof raw !== 'object' || Array.isArray(raw)) return base;
  const obj = raw as Record<string, unknown>;

  const activeDomainId =
    typeof obj.activeDomainId === 'string' && VALID_DOMAIN_IDS.has(obj.activeDomainId)
      ? obj.activeDomainId
      : base.activeDomainId;

  const completedLessonIds = Array.isArray(obj.completedLessonIds)
    ? Array.from(
        new Set(
          obj.completedLessonIds.filter(
            (id): id is string => typeof id === 'string' && VALID_LESSON_IDS.has(id)
          )
        )
      )
    : [];

  const completedExerciseIds = Array.isArray(obj.completedExerciseIds)
    ? Array.from(
        new Set(
          obj.completedExerciseIds.filter(
            (id): id is string => typeof id === 'string' && VALID_EXERCISE_IDS.has(id)
          )
        )
      )
    : [];

  const practicalActionCounts: Record<string, number> = {};
  if (
    obj.practicalActionCounts &&
    typeof obj.practicalActionCounts === 'object' &&
    !Array.isArray(obj.practicalActionCounts)
  ) {
    for (const [key, val] of Object.entries(obj.practicalActionCounts)) {
      if (
        FORBIDDEN_RECORD_KEYS.has(key) ||
        !VALID_DOMAIN_IDS.has(key) ||
        typeof val !== 'number' ||
        !Number.isFinite(val)
      ) {
        continue;
      }
      practicalActionCounts[key] = Math.max(0, Math.min(1000, Math.trunc(val)));
    }
  }

  const updatedAtMs =
    typeof obj.updatedAtMs === 'number' && Number.isFinite(obj.updatedAtMs) && obj.updatedAtMs >= 0
      ? Math.trunc(obj.updatedAtMs)
      : 0;

  return {
    activeDomainId,
    completedLessonIds,
    completedExerciseIds,
    practicalActionCounts,
    updatedAtMs,
  };
}

export function validateWholeLifeCatalogIntegrity(): string[] {
  const errors: string[] = [];
  if (WHOLE_LIFE_DOMAINS.length !== 16) {
    errors.push(`Expected 16 whole-life domains, found ${WHOLE_LIFE_DOMAINS.length}`);
  }
  const seenDomainIds = new Set<string>();
  const seenLessonIds = new Set<string>();
  const seenCompIds = new Set<string>();
  const seenExIds = new Set<string>();

  for (const dom of WHOLE_LIFE_DOMAINS) {
    if (seenDomainIds.has(dom.id)) errors.push(`Duplicate domain id: ${dom.id}`);
    seenDomainIds.add(dom.id);
    if (!dom.nonClinicalBoundaryNote.trim()) {
      errors.push(`Missing nonClinicalBoundaryNote for ${dom.id}`);
    }
    if (dom.competencies.length < 2) {
      errors.push(`Expected >=2 competencies for ${dom.id}`);
    }
    for (const c of dom.competencies) {
      if (seenCompIds.has(c.id)) errors.push(`Duplicate competency id: ${c.id}`);
      seenCompIds.add(c.id);
    }
    if (dom.lessons.length < 2) {
      errors.push(`Expected >=2 lessons for ${dom.id}`);
    }
    for (const l of dom.lessons) {
      if (seenLessonIds.has(l.id)) errors.push(`Duplicate lesson id: ${l.id}`);
      seenLessonIds.add(l.id);
      if (!l.recallPrompt.trim() || !l.recallAnswer.trim()) {
        errors.push(`Missing recallPrompt/Answer on ${l.id}`);
      }
    }
    if (seenExIds.has(dom.exercise.id)) errors.push(`Duplicate exercise id: ${dom.exercise.id}`);
    seenExIds.add(dom.exercise.id);
    if (
      dom.exercise.correctIndex < 0 ||
      dom.exercise.correctIndex >= dom.exercise.options.length
    ) {
      errors.push(`Invalid exercise correctIndex on ${dom.exercise.id}`);
    }
  }
  return errors;
}

export function evaluateWholeLifeExercise(
  progress: WholeLifeProgressState,
  domainId: string,
  chosenIndex: number,
  nowMs = Date.now()
): {
  nextProgress: WholeLifeProgressState;
  isCorrect: boolean;
  explanation: string;
} {
  const dom = findWholeLifeDomain(domainId);
  if (!dom) {
    return { nextProgress: progress, isCorrect: false, explanation: 'Unknown domain.' };
  }
  const isCorrect = chosenIndex === dom.exercise.correctIndex;
  const clean = sanitizeWholeLifeProgressState(progress);
  const completedExerciseIds =
    isCorrect && !clean.completedExerciseIds.includes(dom.exercise.id)
      ? [...clean.completedExerciseIds, dom.exercise.id]
      : clean.completedExerciseIds;

  return {
    nextProgress: {
      ...clean,
      completedExerciseIds,
      updatedAtMs: nowMs,
    },
    isCorrect,
    explanation: dom.exercise.explanation,
  };
}

export function toggleWholeLifeLessonCompletion(
  progress: WholeLifeProgressState,
  lessonId: string,
  nowMs = Date.now()
): WholeLifeProgressState {
  if (!findWholeLifeLesson(lessonId)) return progress;
  const clean = sanitizeWholeLifeProgressState(progress);
  const exists = clean.completedLessonIds.includes(lessonId);
  const completedLessonIds = exists
    ? clean.completedLessonIds.filter((id) => id !== lessonId)
    : [...clean.completedLessonIds, lessonId];
  return {
    ...clean,
    completedLessonIds,
    updatedAtMs: nowMs,
  };
}

export function incrementWholeLifePracticalAction(
  progress: WholeLifeProgressState,
  domainId: string,
  nowMs = Date.now()
): WholeLifeProgressState {
  if (!VALID_DOMAIN_IDS.has(domainId)) return progress;
  const clean = sanitizeWholeLifeProgressState(progress);
  const nextCount = Math.min(1000, (clean.practicalActionCounts[domainId] ?? 0) + 1);
  return {
    ...clean,
    practicalActionCounts: {
      ...clean.practicalActionCounts,
      [domainId]: nextCount,
    },
    updatedAtMs: nowMs,
  };
}

export function computeWholeLifeDomainReadiness(
  state: AppState,
  domain: WholeLifeDomainSpec
): WholeLifeDomainReadiness {
  const progress = sanitizeWholeLifeProgressState(state.wholeLifeProgress);
  const linkedScorecards = (state.connectedDomains ?? []).filter((d) =>
    domain.linkedScorecardKeys.includes(d.key)
  );
  const baselineScoreAvg =
    linkedScorecards.length > 0
      ? Number(
          (
            linkedScorecards.reduce((s, d) => s + (d.baseline?.currentScore ?? 0), 0) /
            linkedScorecards.length
          ).toFixed(1)
        )
      : 5;
  const targetScoreAvg =
    linkedScorecards.length > 0
      ? Number(
          (
            linkedScorecards.reduce((s, d) => s + (d.baseline?.targetScore ?? 8), 0) /
            linkedScorecards.length
          ).toFixed(1)
        )
      : 8;

  const completedLessons = domain.lessons.filter((l) =>
    progress.completedLessonIds.includes(l.id)
  ).length;
  const totalLessons = domain.lessons.length;
  const exercisePassed = progress.completedExerciseIds.includes(domain.exercise.id);
  const actionsLogged = progress.practicalActionCounts[domain.id] ?? 0;

  const scorecardIds = new Set(linkedScorecards.map((d) => d.id));
  const linkedGoalsCount = (state.roadmapGoals ?? []).filter(
    (g) => g.domainId && (scorecardIds.has(g.domainId) || domain.linkedScorecardKeys.includes(g.domainId))
  ).length;
  const linkedBlocksCount = (state.timeBlocks ?? []).filter(
    (b) =>
      (b.linkedEntityType === 'domain' && b.linkedEntityId && scorecardIds.has(b.linkedEntityId)) ||
      (domain.id === 'wl_money_ventures' && b.linkedEntityType === 'money_pillar')
  ).length;

  // Weighted readiness (0..100): baseline health 40%, lessons 30%, interactive check 20%, applied action/blocks 10%
  const basePct = Math.min(10, Math.max(0, baselineScoreAvg)) / 10;
  const lessonPct = totalLessons > 0 ? completedLessons / totalLessons : 0;
  const checkPct = exercisePassed ? 1 : 0;
  const actionPct = Math.min(1, (actionsLogged + linkedGoalsCount + linkedBlocksCount) / 2);
  const readinessPct = Math.round(
    basePct * 40 + lessonPct * 30 + checkPct * 20 + actionPct * 10
  );

  let nextStepHint = domain.microChallengeTitle;
  if (completedLessons < totalLessons) {
    const nextLesson = domain.lessons.find(
      (l) => !progress.completedLessonIds.includes(l.id)
    );
    if (nextLesson) {
      nextStepHint = `Read "${nextLesson.title}" (${nextLesson.durationMinutes}m)`;
    }
  } else if (!exercisePassed) {
    nextStepHint = `Complete ${domain.shortTitle} scenario self-check`;
  } else if (actionsLogged === 0 && linkedBlocksCount === 0) {
    nextStepHint = domain.microChallengeTitle;
  }

  return {
    domain,
    baselineScoreAvg,
    targetScoreAvg,
    completedLessons,
    totalLessons,
    exercisePassed,
    actionsLogged,
    linkedGoalsCount,
    linkedBlocksCount,
    readinessPct,
    nextStepHint,
  };
}

export function computeWholeLifePortfolioSummary(state: AppState): WholeLifePortfolioSummary {
  const domains = WHOLE_LIFE_DOMAINS.map((d) => computeWholeLifeDomainReadiness(state, d));
  const avgReadinessPct =
    domains.length > 0
      ? Math.round(domains.reduce((s, r) => s + r.readinessPct, 0) / domains.length)
      : 0;
  const masteredExercisesCount = domains.filter((d) => d.exercisePassed).length;
  const completedLessonsCount = domains.reduce((s, d) => s + d.completedLessons, 0);
  const totalLessonsCount = domains.reduce((s, d) => s + d.totalLessons, 0);

  const sortedByReadiness = [...domains].sort((a, b) => b.readinessPct - a.readinessPct);
  const strongestDomain = sortedByReadiness[0] ?? null;
  const bottleneckDomain = [...domains].sort((a, b) => a.readinessPct - b.readinessPct)[0] ?? null;

  return {
    domains,
    avgReadinessPct,
    masteredExercisesCount,
    completedLessonsCount,
    totalLessonsCount,
    strongestDomain,
    bottleneckDomain,
  };
}
