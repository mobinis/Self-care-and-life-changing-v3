import {
  WHOLE_LIFE_DOMAINS,
  findWholeLifeDomain,
  findWholeLifeLesson,
} from './wholeLifeCatalog';
import type {
  AppState,
  RoadmapGoal,
  WholeLifeActionRecord,
  WholeLifeAssessmentState,
  WholeLifeBaselineStatus,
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
const MAX_ACTION_LOGS = 500;
const DUPLICATE_ACTION_COOLDOWN_MS = 5 * 60 * 1000;
const YEAR_2000_MS = 946_684_800_000;
const DAY_MS = 86_400_000;
const ISO_DATE_RE = /^\d{4}-\d{2}-\d{2}$/;

let actionSeq = 0;

function nextWholeLifeActionId(nowMs: number): string {
  actionSeq += 1;
  return `wla_${nowMs}_${actionSeq}`;
}

function toIsoDateOrEmpty(ms: number): string {
  if (!Number.isFinite(ms) || ms <= 0) return '';
  try {
    return new Date(ms).toISOString().slice(0, 10);
  } catch {
    return '';
  }
}

function parseIsoDateMs(raw: string | undefined | null): number | null {
  if (!raw) return null;
  const clean = raw.trim();
  if (!ISO_DATE_RE.test(clean)) return null;
  const parsed = Date.parse(`${clean}T00:00:00.000Z`);
  return Number.isFinite(parsed) ? parsed : null;
}

function normalizeDomainKey(rawId: string | undefined | null): string {
  return (rawId ?? '').trim().replace(/^domain_/, '').replace(/^dom_/, '');
}

const ASSESSMENT_LABELS: Record<WholeLifeAssessmentState, string> = {
  not_assessed: 'Not assessed',
  self_assessed: 'Self-assessed',
  evidence_backed: 'Evidence-backed',
  reassessed: 'Reassessed',
};

export function createInitialWholeLifeProgressState(nowMs = Date.now()): WholeLifeProgressState {
  return {
    activeDomainId: WHOLE_LIFE_DOMAINS[0].id,
    completedLessonIds: [],
    completedExerciseIds: [],
    practicalActionCounts: {},
    practicalActionLogs: [],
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

  const seenLogIds = new Set<string>();
  const practicalActionLogs: WholeLifeActionRecord[] = [];
  if (Array.isArray(obj.practicalActionLogs)) {
    for (const entry of obj.practicalActionLogs) {
      if (!entry || typeof entry !== 'object' || Array.isArray(entry)) continue;
      const rec = entry as Record<string, unknown>;
      const domainId = typeof rec.domainId === 'string' ? rec.domainId : '';
      if (!VALID_DOMAIN_IDS.has(domainId)) continue;
      const safeMs =
        typeof rec.loggedAtMs === 'number' && Number.isFinite(rec.loggedAtMs) && rec.loggedAtMs >= 0
          ? Math.trunc(rec.loggedAtMs)
          : 0;
      const rawDate = typeof rec.dateStr === 'string' ? rec.dateStr.trim() : '';
      const safeDate = parseIsoDateMs(rawDate) !== null ? rawDate : toIsoDateOrEmpty(safeMs);
      const safeId =
        typeof rec.id === 'string' && rec.id.trim().length > 0
          ? rec.id.trim().slice(0, 120)
          : `${domainId}:${safeMs}:${safeDate}`;
      if (seenLogIds.has(safeId)) continue;
      seenLogIds.add(safeId);
      const safeNote = typeof rec.note === 'string' ? rec.note.trim().slice(0, 240) : '';
      practicalActionLogs.push({
        id: safeId,
        domainId,
        loggedAtMs: safeMs,
        dateStr: safeDate,
        ...(safeNote ? { note: safeNote } : {}),
      });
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
    practicalActionLogs: practicalActionLogs.slice(-MAX_ACTION_LOGS),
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
      updatedAtMs: Math.max(0, Math.trunc(nowMs)),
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
    updatedAtMs: Math.max(0, Math.trunc(nowMs)),
  };
}

export function incrementWholeLifePracticalAction(
  progress: WholeLifeProgressState,
  domainId: string,
  nowMs = Date.now(),
  note = ''
): WholeLifeProgressState {
  if (!VALID_DOMAIN_IDS.has(domainId)) return progress;
  const clean = sanitizeWholeLifeProgressState(progress);
  const safeMs = Number.isFinite(nowMs) && nowMs > 0 ? Math.trunc(nowMs) : 0;
  const nextCount = Math.min(1000, (clean.practicalActionCounts[domainId] ?? 0) + 1);
  const dateStr = toIsoDateOrEmpty(safeMs);
  const cleanNote = note.trim().slice(0, 240);
  const record: WholeLifeActionRecord = {
    id: nextWholeLifeActionId(safeMs > 0 ? safeMs : clean.updatedAtMs + 1),
    domainId,
    loggedAtMs: safeMs,
    dateStr,
    ...(cleanNote ? { note: cleanNote } : {}),
  };
  const nextLogs = [...(clean.practicalActionLogs ?? []), record].slice(-MAX_ACTION_LOGS);

  return {
    ...clean,
    practicalActionCounts: {
      ...clean.practicalActionCounts,
      [domainId]: nextCount,
    },
    practicalActionLogs: nextLogs,
    updatedAtMs: safeMs,
  };
}

interface ActionAccounting {
  rawLoggedCount: number;
  creditedActionDays: number;
  effectiveUnits: number;
  duplicateActionsFiltered: number;
  latestReliableTimestampMs: number | null;
  hasUnDatedLegacyOnly: boolean;
}

function computeCreditedActions(
  domainId: string,
  progress: WholeLifeProgressState
): ActionAccounting {
  const rawCount = progress.practicalActionCounts[domainId] ?? 0;
  const logs = (progress.practicalActionLogs ?? []).filter((l) => l.domainId === domainId);
  if (logs.length === 0) {
    if (rawCount > 0) {
      return {
        rawLoggedCount: rawCount,
        creditedActionDays: 0,
        effectiveUnits: 0.5,
        duplicateActionsFiltered: Math.max(0, rawCount - 1),
        latestReliableTimestampMs: null,
        hasUnDatedLegacyOnly: true,
      };
    }
    return {
      rawLoggedCount: 0,
      creditedActionDays: 0,
      effectiveUnits: 0,
      duplicateActionsFiltered: 0,
      latestReliableTimestampMs: null,
      hasUnDatedLegacyOnly: false,
    };
  }

  const sorted = [...logs].sort((a, b) =>
    a.loggedAtMs !== b.loggedAtMs ? a.loggedAtMs - b.loggedAtMs : a.dateStr.localeCompare(b.dateStr)
  );
  const acceptedDates = new Set<string>();
  const acceptedNoteKeys = new Set<string>();
  const lastTimestampByDay = new Map<string, number>();
  let dedupedCount = 0;
  let unDatedAccepted = false;
  let latestReliableTimestampMs: number | null = null;

  for (const rec of sorted) {
    const dateKey =
      parseIsoDateMs(rec.dateStr) !== null ? rec.dateStr : toIsoDateOrEmpty(rec.loggedAtMs);
    const normNote = (rec.note ?? '').trim().toLowerCase();
    if (rec.loggedAtMs >= YEAR_2000_MS) {
      latestReliableTimestampMs = Math.max(latestReliableTimestampMs ?? 0, rec.loggedAtMs);
    }

    if (dateKey) {
      const prevTs = lastTimestampByDay.get(dateKey);
      const isBurstDuplicate =
        rec.loggedAtMs > 0 &&
        prevTs !== undefined &&
        rec.loggedAtMs - prevTs < DUPLICATE_ACTION_COOLDOWN_MS;
      const isNoteDuplicate =
        normNote.length > 0 && acceptedNoteKeys.has(`${dateKey}|${normNote}`);
      if (normNote.length > 0 && !isBurstDuplicate) {
        acceptedNoteKeys.add(`${dateKey}|${normNote}`);
      }
      const alreadyCreditedDay = acceptedDates.has(dateKey);
      if (!isBurstDuplicate && !isNoteDuplicate && !alreadyCreditedDay) {
        acceptedDates.add(dateKey);
        dedupedCount += 1;
        if (rec.loggedAtMs > 0) lastTimestampByDay.set(dateKey, rec.loggedAtMs);
      } else if (!alreadyCreditedDay && !isBurstDuplicate) {
        acceptedDates.add(dateKey);
        dedupedCount += 1;
        if (rec.loggedAtMs > 0) lastTimestampByDay.set(dateKey, rec.loggedAtMs);
      } else if (rec.loggedAtMs > 0 && prevTs === undefined) {
        lastTimestampByDay.set(dateKey, rec.loggedAtMs);
      }
    } else if (!unDatedAccepted) {
      unDatedAccepted = true;
      dedupedCount += 1;
    }
  }

  const totalRaw = Math.max(rawCount, logs.length);
  const creditedActionDays = acceptedDates.size;
  const effectiveUnits =
    creditedActionDays > 0 ? Math.min(3, creditedActionDays) : unDatedAccepted ? 0.5 : 0;

  return {
    rawLoggedCount: totalRaw,
    creditedActionDays,
    effectiveUnits,
    duplicateActionsFiltered: Math.max(0, totalRaw - dedupedCount),
    latestReliableTimestampMs,
    hasUnDatedLegacyOnly: creditedActionDays === 0 && unDatedAccepted,
  };
}

function isMeaningfullyCompletedRoadmapGoal(goal: RoadmapGoal): boolean {
  if (!goal.title.trim()) return false;
  const st = (goal.status ?? '').trim().toLowerCase();
  if (st !== 'completed' && st !== 'achieved') return false;
  if (goal.milestones.length > 0 && !goal.milestones.some((m) => m.done)) return false;
  return true;
}

export function computeWholeLifeDomainReadiness(
  state: AppState,
  domain: WholeLifeDomainSpec,
  referenceNowMs: number | null = null
): WholeLifeDomainReadiness {
  const progress = sanitizeWholeLifeProgressState(state.wholeLifeProgress);
  const linkedScorecards = (state.connectedDomains ?? []).filter((d) =>
    domain.linkedScorecardKeys.includes(d.key)
  );
  const scorecardIds = new Set(linkedScorecards.map((d) => d.id));
  const linkedScorecardBlockIds = new Set(
    linkedScorecards.flatMap((d) => d.linkedBlockIds ?? [])
  );

  // 1. Baseline Assessment Status (never substitute 5.0 when missing/unmeasured)
  const measuredScorecards = linkedScorecards.filter((d) => {
    const st = (d.baseline?.status ?? '').trim().toLowerCase();
    return st === 'measured' || st === 'reassessed';
  });

  const baselineScoreAvg =
    measuredScorecards.length > 0
      ? Number(
          (
            measuredScorecards.reduce(
              (s, d) =>
                s +
                Math.min(
                  10,
                  Math.max(
                    0,
                    Number.isFinite(d.baseline?.currentScore) ? d.baseline.currentScore : 0
                  )
                ),
              0
            ) / measuredScorecards.length
          ).toFixed(1)
        )
      : null;

  const targetScoreAvg =
    measuredScorecards.length > 0
      ? Number(
          (
            measuredScorecards.reduce(
              (s, d) =>
                s +
                Math.min(
                  10,
                  Math.max(
                    0,
                    Number.isFinite(d.baseline?.targetScore) ? d.baseline.targetScore : 0
                  )
                ),
              0
            ) / measuredScorecards.length
          ).toFixed(1)
        )
      : null;

  const isReassessed = measuredScorecards.some((sc) => {
    const st = (sc.baseline?.status ?? '').trim().toLowerCase();
    const prevDate = (sc.baseline?.previousAssessedDate ?? '').trim();
    const currDate = (sc.baseline?.lastAssessedDate ?? '').trim();
    return (
      st === 'reassessed' ||
      (sc.baseline?.assessmentCount ?? 0) >= 2 ||
      (prevDate.length > 0 && currDate.length > 0 && prevDate !== currDate)
    );
  });

  const baselineStatus: WholeLifeBaselineStatus =
    measuredScorecards.length === 0
      ? 'not_assessed'
      : isReassessed
        ? 'reassessed'
        : 'self_assessed';

  // 2. Knowledge & Exercise
  const completedLessons = domain.lessons.filter((l) =>
    progress.completedLessonIds.includes(l.id)
  ).length;
  const totalLessons = domain.lessons.length;
  const exercisePassed = progress.completedExerciseIds.includes(domain.exercise.id);

  // 3. Practical Actions (deduplicated, distinct-day bounded)
  const actionInfo = computeCreditedActions(domain.id, progress);

  // 4. Goals (deduplicated by ID; uncompleted/planned goals never raise evidence)
  let completedGoalsCount = 0;
  let plannedGoalsCount = 0;
  const countedGoalIds = new Set<string>();
  for (const g of state.roadmapGoals ?? []) {
    const gid = g.id || `rg:${g.title.trim().toLowerCase()}`;
    const normDom = normalizeDomainKey(g.domainId);
    const matches =
      Boolean(g.domainId) &&
      (scorecardIds.has(g.domainId) ||
        g.domainId === domain.id ||
        domain.linkedScorecardKeys.includes(normDom));
    if (!matches || countedGoalIds.has(gid)) continue;
    countedGoalIds.add(gid);
    const st = (g.status ?? '').trim().toLowerCase();
    if (isMeaningfullyCompletedRoadmapGoal(g)) {
      completedGoalsCount += 1;
    } else if (st !== 'archived' && st !== 'cancelled') {
      plannedGoalsCount += 1;
    }
  }

  // 5. Time Blocks (deduplicated by ID; planned, skipped, cancelled, retired, paused excluded from completion)
  let completedBlocksCount = 0;
  let plannedBlocksCount = 0;
  let skippedBlocksCount = 0;
  let cancelledBlocksCount = 0;
  const countedBlockIds = new Set<string>();
  const completedBlockDateMs: number[] = [];

  for (const b of state.timeBlocks ?? []) {
    const bid = b.id || `tb:${b.date}:${b.scheduledTime}:${b.title.trim().toLowerCase()}`;
    const normEnt = normalizeDomainKey(b.linkedEntityId);
    const matches =
      (b.linkedEntityType === 'domain' &&
        Boolean(b.linkedEntityId) &&
        (scorecardIds.has(b.linkedEntityId!) ||
          b.linkedEntityId === domain.id ||
          domain.linkedScorecardKeys.includes(normEnt))) ||
      (domain.id === 'wl_money_ventures' && b.linkedEntityType === 'money_pillar') ||
      (Boolean(b.id) && linkedScorecardBlockIds.has(b.id));

    if (!matches || countedBlockIds.has(bid)) continue;
    countedBlockIds.add(bid);

    const st = (b.status ?? '').trim().toLowerCase();
    if (st === 'skipped') {
      skippedBlocksCount += 1;
    } else if (st === 'cancelled') {
      cancelledBlocksCount += 1;
    } else if (st === 'retired') {
      // retired does not inflate either bucket
    } else if (st !== 'paused' && (b.completed || st === 'completed')) {
      completedBlocksCount += 1;
      const dMs = parseIsoDateMs(b.date);
      if (dMs !== null) completedBlockDateMs.push(dMs);
    } else {
      plannedBlocksCount += 1;
    }
  }

  // 6. Evidence Recency (only when reliable timestamps & referenceNowMs exist)
  let recencyMultiplier = 1.0;
  let evidenceRecencyLabel = 'Unknown (no timestamps)';
  const candidateDateMs: number[] = [...completedBlockDateMs];
  for (const sc of measuredScorecards) {
    const dMs = parseIsoDateMs(sc.baseline?.lastAssessedDate);
    if (dMs !== null) candidateDateMs.push(dMs);
  }

  if (referenceNowMs !== null && Number.isFinite(referenceNowMs) && referenceNowMs >= YEAR_2000_MS) {
    let minAgeDays: number | null = null;
    if (
      actionInfo.latestReliableTimestampMs !== null &&
      actionInfo.latestReliableTimestampMs <= referenceNowMs + DAY_MS
    ) {
      minAgeDays = Math.floor(Math.max(0, referenceNowMs - actionInfo.latestReliableTimestampMs) / DAY_MS);
    }
    if (candidateDateMs.length > 0) {
      const latestDateMs = Math.max(...candidateDateMs);
      if (latestDateMs <= referenceNowMs + DAY_MS) {
        const dateAge = Math.floor(Math.max(0, referenceNowMs - latestDateMs) / DAY_MS);
        minAgeDays = minAgeDays !== null ? Math.min(minAgeDays, dateAge) : dateAge;
      }
    }
    if (minAgeDays !== null) {
      if (minAgeDays <= 14) {
        evidenceRecencyLabel = `Recent (${minAgeDays}d ago)`;
      } else if (minAgeDays <= 45) {
        evidenceRecencyLabel = `Aging (${minAgeDays}d ago)`;
      } else {
        evidenceRecencyLabel = `Stale (${minAgeDays}d ago)`;
        if (
          actionInfo.creditedActionDays > 0 &&
          completedBlocksCount === 0 &&
          completedGoalsCount === 0
        ) {
          recencyMultiplier = 0.75;
        }
      }
    }
  } else if (actionInfo.latestReliableTimestampMs !== null || candidateDateMs.length > 0) {
    evidenceRecencyLabel = 'Timestamped';
  }

  // 7. Honest Demonstrated Evidence Index (0..100)
  const knowledgePts =
    totalLessons > 0 ? Math.min(25, Math.max(0, Math.round((completedLessons / totalLessons) * 25))) : 0;
  const exercisePts = exercisePassed ? 25 : 0;
  const actionPts = Math.min(
    25,
    Math.max(0, Math.round((actionInfo.effectiveUnits / 3) * 25 * recencyMultiplier))
  );
  const commitmentUnits = Math.min(2, completedBlocksCount + completedGoalsCount * 1.5);
  const commitmentPts = Math.min(25, Math.max(0, Math.round((commitmentUnits / 2) * 25)));
  const evidenceIndexPct = Math.min(
    100,
    Math.max(0, knowledgePts + exercisePts + actionPts + commitmentPts)
  );

  // 8. Epistemic / Evidence State
  const evidenceBacked =
    (exercisePassed &&
      (actionInfo.creditedActionDays >= 1 ||
        completedBlocksCount >= 1 ||
        completedGoalsCount >= 1)) ||
    completedBlocksCount >= 2 ||
    (completedGoalsCount >= 1 &&
      (completedLessons > 0 || actionInfo.creditedActionDays >= 1 || completedBlocksCount >= 1));

  const assessmentState: WholeLifeAssessmentState =
    baselineStatus === 'reassessed'
      ? 'reassessed'
      : evidenceBacked
        ? 'evidence_backed'
        : baselineStatus === 'self_assessed'
          ? 'self_assessed'
          : 'not_assessed';

  const evidenceQualityLabel =
    evidenceIndexPct === 0 && baselineStatus === 'not_assessed'
      ? 'No evidence yet'
      : evidenceIndexPct === 0
        ? 'Subjective baseline only (no completed evidence)'
        : evidenceBacked &&
            (actionInfo.creditedActionDays >= 2 || completedBlocksCount + completedGoalsCount >= 2)
          ? 'Strong (multi-day & completed outcomes)'
          : evidenceBacked
            ? 'Moderate (mixed exercise & execution)'
            : actionInfo.hasUnDatedLegacyOnly && completedLessons === 0 && !exercisePassed
              ? 'Low (un-timestamped self-logged rep)'
              : 'Partial (single signal — unconfirmed)';

  // 9. Explanation Fields
  const contributedParts: string[] = [];
  if (completedLessons > 0) contributedParts.push(`Lessons ${completedLessons}/${totalLessons} (+${knowledgePts})`);
  if (exercisePassed) contributedParts.push(`Scenario Check (+${exercisePts})`);
  if (actionPts > 0) {
    contributedParts.push(
      actionInfo.creditedActionDays > 0
        ? `${actionInfo.creditedActionDays} distinct day rep(s) (+${actionPts})`
        : `Un-timestamped rep (+${actionPts})`
    );
  }
  if (commitmentPts > 0) {
    const parts: string[] = [];
    if (completedBlocksCount > 0) parts.push(`${completedBlocksCount} completed block(s)`);
    if (completedGoalsCount > 0) parts.push(`${completedGoalsCount} completed goal(s)`);
    contributedParts.push(`${parts.join(', ')} (+${commitmentPts})`);
  }
  const contributedSummary =
    contributedParts.length === 0
      ? 'No demonstrated evidence yet (0/100)'
      : contributedParts.join(' · ');

  const selfReportedSummary =
    baselineScoreAvg !== null
      ? `${baselineScoreAvg}/10 (${baselineStatus === 'reassessed' ? 'reassessed' : 'self-reported'} confidence — excluded from Evidence Index)`
      : 'Not assessed (unknown — no placeholder score substituted)';

  const completedParts: string[] = [];
  if (completedLessons > 0) completedParts.push(`${completedLessons}/${totalLessons} lesson(s)`);
  if (exercisePassed) completedParts.push('scenario check passed');
  if (actionInfo.creditedActionDays > 0) {
    completedParts.push(`${actionInfo.creditedActionDays} distinct action day(s)`);
  } else if (actionInfo.rawLoggedCount > 0) {
    completedParts.push(`${actionInfo.rawLoggedCount} un-timestamped rep(s)`);
  }
  if (completedBlocksCount > 0) completedParts.push(`${completedBlocksCount} completed block(s)`);
  if (completedGoalsCount > 0) completedParts.push(`${completedGoalsCount} completed goal(s)`);
  const completedSummary = completedParts.length === 0 ? 'None yet' : completedParts.join(' · ');

  const unknownParts: string[] = [];
  if (baselineScoreAvg === null) unknownParts.push('baseline self-assessment');
  if (actionInfo.rawLoggedCount > 0 && actionInfo.creditedActionDays === 0) {
    unknownParts.push('action timestamps/recency');
  }
  if (!evidenceBacked) unknownParts.push('real-world consistency');
  const unknownSummary =
    unknownParts.length === 0 ? 'All primary local signals present' : unknownParts.join(', ');

  const missingEvidenceItems: string[] = [];
  if (baselineScoreAvg === null) missingEvidenceItems.push('Self-assessed baseline');
  if (completedLessons < totalLessons) {
    missingEvidenceItems.push(`${totalLessons - completedLessons} lesson(s)`);
  }
  if (!exercisePassed) missingEvidenceItems.push('Scenario check');
  if (actionInfo.creditedActionDays < 3) {
    missingEvidenceItems.push(`${3 - actionInfo.creditedActionDays} distinct action day(s)`);
  }
  if (completedBlocksCount === 0 && completedGoalsCount === 0) {
    missingEvidenceItems.push('Completed time block or goal');
  }

  const excludedParts: string[] = [];
  if (plannedGoalsCount > 0) excludedParts.push(`${plannedGoalsCount} open/planned goal(s)`);
  if (plannedBlocksCount > 0) excludedParts.push(`${plannedBlocksCount} planned block(s)`);
  if (skippedBlocksCount > 0) excludedParts.push(`${skippedBlocksCount} skipped block(s)`);
  if (cancelledBlocksCount > 0) excludedParts.push(`${cancelledBlocksCount} cancelled block(s)`);
  if (actionInfo.duplicateActionsFiltered > 0) {
    excludedParts.push(`${actionInfo.duplicateActionsFiltered} duplicate/same-day tap(s)`);
  }
  const planningExcludedSummary =
    excludedParts.length === 0
      ? 'None'
      : `${excludedParts.join(' · ')} (excluded from Evidence Index)`;

  let nextStepHint = domain.microChallengeTitle;
  if (baselineStatus === 'not_assessed' && evidenceIndexPct === 0) {
    const firstTitle = domain.lessons[0]?.title ?? domain.shortTitle;
    nextStepHint = `Assess baseline or read "${firstTitle}"`;
  } else if (completedLessons < totalLessons) {
    const nextLesson = domain.lessons.find((l) => !progress.completedLessonIds.includes(l.id));
    if (nextLesson) {
      nextStepHint = `Read "${nextLesson.title}" (${nextLesson.durationMinutes}m)`;
    }
  } else if (!exercisePassed) {
    nextStepHint = `Complete ${domain.shortTitle} scenario self-check`;
  } else if (completedBlocksCount === 0 && actionInfo.creditedActionDays === 0) {
    nextStepHint = domain.microChallengeTitle;
  } else if (!evidenceBacked) {
    nextStepHint = 'Complete 1 scheduled block or distinct-day practical rep';
  } else if (baselineStatus === 'self_assessed') {
    nextStepHint = `Reassess ${domain.shortTitle} baseline after practicing`;
  }

  return {
    domain,
    baselineStatus,
    assessmentState,
    assessmentStateLabel: ASSESSMENT_LABELS[assessmentState],
    baselineScoreAvg,
    targetScoreAvg,
    completedLessons,
    totalLessons,
    exercisePassed,
    actionsLogged: actionInfo.rawLoggedCount,
    creditedActionDays: actionInfo.creditedActionDays,
    duplicateActionsFiltered: actionInfo.duplicateActionsFiltered,
    completedGoalsCount,
    plannedGoalsCount,
    completedBlocksCount,
    plannedBlocksCount,
    skippedBlocksCount,
    cancelledBlocksCount,
    knowledgePts,
    exercisePts,
    actionPts,
    commitmentPts,
    evidenceIndexPct,
    evidenceBacked,
    evidenceQualityLabel,
    evidenceRecencyLabel,
    contributedSummary,
    selfReportedSummary,
    completedSummary,
    unknownSummary,
    missingEvidenceItems,
    planningExcludedSummary,
    nextStepHint,
  };
}

export function computeWholeLifePortfolioSummary(
  state: AppState,
  referenceNowMs: number | null = null
): WholeLifePortfolioSummary {
  const domains = WHOLE_LIFE_DOMAINS.map((d) =>
    computeWholeLifeDomainReadiness(state, d, referenceNowMs)
  );
  const avgEvidenceIndexPct =
    domains.length > 0
      ? Math.round(domains.reduce((s, r) => s + r.evidenceIndexPct, 0) / domains.length)
      : 0;
  const assessedDomainsCount = domains.filter((d) => d.baselineStatus !== 'not_assessed').length;
  const evidenceBackedDomainsCount = domains.filter((d) => d.evidenceBacked).length;
  const masteredExercisesCount = domains.filter((d) => d.exercisePassed).length;
  const completedLessonsCount = domains.reduce((s, d) => s + d.completedLessons, 0);
  const totalLessonsCount = domains.reduce((s, d) => s + d.totalLessons, 0);

  const nonZeroDomains = domains.filter((d) => d.evidenceIndexPct > 0);
  const strongestDomain =
    nonZeroDomains.length > 0
      ? [...nonZeroDomains].sort((a, b) => b.evidenceIndexPct - a.evidenceIndexPct)[0]
      : null;
  const bottleneckDomain =
    [...domains].sort((a, b) => a.evidenceIndexPct - b.evidenceIndexPct)[0] ?? null;

  return {
    domains,
    avgEvidenceIndexPct,
    assessedDomainsCount,
    evidenceBackedDomainsCount,
    masteredExercisesCount,
    completedLessonsCount,
    totalLessonsCount,
    strongestDomain,
    bottleneckDomain,
  };
}
