import type {
  AppState,
  BlockScopeVariant,
  CalisthenicsExercise,
  CompoundingMetric,
  EcosystemRippleEvent,
  WorkoutExerciseLog,
  WorkoutSessionRecord,
} from '../types';
import { addDays, todayStr } from './scienceAndSky';
import {
  advanceWeeklyQuests,
  applyPacedReward,
  evaluateHabitContractsForHabit,
} from './gamificationEngine';
import { applySm2Review } from './feynmanAndSm2Engine';

let rippleIdSeq = 0;

export function appendEcosystemRipple(
  feed: EcosystemRippleEvent[],
  event: Omit<EcosystemRippleEvent, 'id' | 'timestampMs' | 'isUndone'>
): EcosystemRippleEvent[] {
  const now = Date.now();
  const created: EcosystemRippleEvent = {
    ...event,
    id: `rip_${now}_${++rippleIdSeq}`,
    timestampMs: now,
    isUndone: false,
  };
  return [created, ...feed].slice(0, 40);
}

export function normalizeDomainKey(raw?: string): string {
  if (!raw) return '';
  return raw.trim().replace(/^domain_/, '').replace(/^dom_/, '').toLowerCase();
}

export function domainsMatch(a?: string, b?: string): boolean {
  const na = normalizeDomainKey(a);
  const nb = normalizeDomainKey(b);
  return Boolean(na && nb && na === nb);
}

function advanceCompoundingMetrics(
  metrics: CompoundingMetric[],
  opts: { habitId?: string; category?: string; delta: number },
  today: string
): { metrics: CompoundingMetric[]; updatedTitles: string[] } {
  const safeDelta = Number.isFinite(opts.delta) ? opts.delta : 0;
  if (safeDelta <= 0) return { metrics, updatedTitles: [] };
  const updatedTitles: string[] = [];
  const next = metrics.map((m) => {
    if (!m.autoCreditEnabled) return m;
    const matchHabit = opts.habitId && m.linkedHabitId === opts.habitId;
    const matchCat = opts.category && m.linkedCategory === opts.category;
    if (!matchHabit && !matchCat) return m;
    updatedTitles.push(m.title);
    const baseVal = Number.isFinite(m.currentValue) ? m.currentValue : 0;
    const nextVal = Math.max(0, Math.round((baseVal + safeDelta) * 10) / 10);
    return {
      ...m,
      currentValue: nextVal,
      cumulativeHistory: [...m.cumulativeHistory, { date: today, delta: safeDelta, value: nextVal }].slice(-365),
    };
  });
  return { metrics: next, updatedTitles };
}

export function applyHabitLoggedCascade(
  state: AppState,
  habitId: string,
  today = todayStr(),
  nowMs = Date.now()
): { nextState: AppState; summary: string } {
  const node = state.nodes.find((n) => n.id === habitId);
  const habitTitle = node?.n ?? 'Daily Practice';
  const affectedHubs: string[] = ['Today'];

  // 1. Apply daily-paced XP & coins
  const rewarded = applyPacedReward(state, {
    actionKey: 'habit_check',
    rawXp: 15,
    rawCoins: 2,
    entityId: habitId,
    today,
    nowMs,
  });

  // 2. Compounding metrics matching linkedHabitId
  const compRes = advanceCompoundingMetrics(
    rewarded.nextState.compoundingMetrics,
    { habitId, delta: 1 },
    today
  );
  if (compRes.updatedTitles.length > 0) affectedHubs.push('Compounding');

  // 3. Evaluate Habit Contracts
  const contractRes = evaluateHabitContractsForHabit(
    { ...rewarded.nextState, compoundingMetrics: compRes.metrics },
    habitId,
    today,
    nowMs
  );
  if (contractRes.payoutMessages.length > 0) affectedHubs.push('Habit Contracts');

  // 4. Weekly Quests
  const questCategory =
    node?.p === 'work' || node?.p === 'build'
      ? 'focus'
      : node?.p === 'learn'
      ? 'learning'
      : node?.p === 'mind' || node?.p === 'rest'
      ? 'resilience'
      : 'vitality';
  const nextQuests = advanceWeeklyQuests(contractRes.nextState.weeklyQuests, questCategory, 1);

  const summaryParts = [
    `Logged '${habitTitle}' (+${rewarded.awardedXp} XP)`,
    ...(compRes.updatedTitles.length > 0 ? [`Compounding: ${compRes.updatedTitles.join(', ')}`] : []),
    ...contractRes.payoutMessages,
  ];
  const summary = summaryParts.join(' · ');

  return {
    nextState: {
      ...contractRes.nextState,
      weeklyQuests: nextQuests,
      ecosystemFeed: appendEcosystemRipple(contractRes.nextState.ecosystemFeed, {
        dateStr: today,
        sourceHub: 'Today',
        actionTitle: habitTitle,
        summary,
        affectedHubs,
        xpDelta: rewarded.awardedXp,
        coinsDelta: rewarded.awardedCoins,
      }),
    },
    summary,
  };
}

export function applyLifeSystemLoggedCascade(
  state: AppState,
  systemId: string,
  level: BlockScopeVariant,
  today = todayStr(),
  nowMs = Date.now()
): { nextState: AppState; summary: string } {
  const sys = state.systems.find((s) => s.id === systemId);
  const rawXp = level === 'stretch' ? 35 : level === 'standard' ? 25 : 15;
  const rawCoins = level === 'stretch' ? 3 : 1;

  const rewarded = applyPacedReward(state, {
    actionKey: 'life_system_action',
    rawXp,
    rawCoins,
    entityId: systemId,
    today,
    nowMs,
  });

  const nextSystems = rewarded.nextState.systems.map((s) =>
    s.id === systemId
      ? {
          ...s,
          lastLoggedDate: today,
          lastLoggedLevel: level,
          streakDays: s.lastLoggedDate === today ? s.streakDays : s.streakDays + 1,
        }
      : s
  );

  // Sync linked targets if configured
  const linkedTargetIds = new Set(sys?.linkedTargetIds ?? []);
  const nextTargets =
    linkedTargetIds.size > 0
      ? rewarded.nextState.measurableTargets.map((t) =>
          linkedTargetIds.has(t.id)
            ? {
                ...t,
                currentValue: t.currentValue + 1,
                status: t.currentValue + 1 >= t.targetValue ? ('completed' as const) : t.status,
              }
            : t
        )
      : rewarded.nextState.measurableTargets;

  const nextQuests = advanceWeeklyQuests(rewarded.nextState.weeklyQuests, 'resilience', 1);
  const tierName = level === 'minimum' ? 'Minimum' : level === 'stretch' ? 'Stretch' : 'Standard';
  const summary = `${sys?.name ?? 'Life System'} (${tierName}) · +${rewarded.awardedXp} XP`;

  return {
    nextState: {
      ...rewarded.nextState,
      systems: nextSystems,
      measurableTargets: nextTargets,
      weeklyQuests: nextQuests,
      ecosystemFeed: appendEcosystemRipple(rewarded.nextState.ecosystemFeed, {
        dateStr: today,
        sourceHub: 'Life Systems',
        actionTitle: sys?.name ?? 'Life System',
        summary,
        affectedHubs: linkedTargetIds.size > 0 ? ['Life Systems', 'Targets'] : ['Life Systems'],
        xpDelta: rewarded.awardedXp,
        coinsDelta: rewarded.awardedCoins,
      }),
    },
    summary,
  };
}

export function applyTimeBlockCompletedCascade(
  state: AppState,
  blockId: string,
  opts: {
    outcome?: 'completed' | 'partly_done' | 'interrupted';
    actualMinutes?: number;
    notes?: string;
    today?: string;
    nowMs?: number;
  } = {}
): { nextState: AppState; summary: string } {
  const today = opts.today ?? todayStr();
  const nowMs = opts.nowMs ?? Date.now();
  const blk = state.timeBlocks.find((b) => b.id === blockId);
  if (!blk) return { nextState: state, summary: 'Block not found.' };

  const outcome = opts.outcome ?? 'completed';
  const rawActual = opts.actualMinutes ?? blk.estimatedDurationMinutes;
  const actualMins = Number.isFinite(rawActual) ? Math.max(1, Math.round(rawActual)) : 30;
  const rawXp = outcome === 'completed' ? 20 : outcome === 'partly_done' ? 12 : 6;
  const rawCoins = outcome === 'completed' ? 3 : 1;

  const rewarded = applyPacedReward(state, {
    actionKey: 'time_block_complete',
    rawXp,
    rawCoins,
    entityId: blk.id,
    today,
    nowMs,
  });

  let next = rewarded.nextState;
  const affectedHubs: string[] = ['Time Blocking'];

  next = {
    ...next,
    timeBlocks: next.timeBlocks.map((b) =>
      b.id === blockId
        ? {
            ...b,
            completed: outcome === 'completed',
            status: outcome === 'completed' ? 'completed' : 'planned',
            actualDurationMinutes: actualMins,
            outcome,
            notes: opts.notes?.trim() ? opts.notes.trim() : b.notes,
            updatedAt: nowMs,
          }
        : b
    ),
  };

  if (outcome !== 'interrupted') {
    const delta = blk.category === 'deep-work' ? Math.round((actualMins / 60) * 10) / 10 : 1;
    const compRes = advanceCompoundingMetrics(
      next.compoundingMetrics,
      {
        habitId: blk.linkedEntityType === 'habit' || blk.linkedEntityType === 'node' ? blk.linkedEntityId : undefined,
        category: blk.category,
        delta,
      },
      today
    );
    next = { ...next, compoundingMetrics: compRes.metrics };
    if (compRes.updatedTitles.length > 0) affectedHubs.push('Compounding');

    // Back-cascade by linkedEntityType (matching Native CrossHubSynergyEngine)
    const eid = blk.linkedEntityId;
    const etype = blk.linkedEntityType;

    if (outcome === 'completed' && etype === 'target' && eid) {
      next = {
        ...next,
        measurableTargets: next.measurableTargets.map((t) =>
          t.id === eid
            ? {
                ...t,
                currentValue: t.currentValue + 1,
                status: t.currentValue + 1 >= t.targetValue ? 'completed' : t.status,
              }
            : t
        ),
      };
      affectedHubs.push('Targets');
    } else if ((etype === 'system' || blk.linkedSystemId) && (eid || blk.linkedSystemId)) {
      const sysId = blk.linkedSystemId ?? eid!;
      next = {
        ...next,
        systems: next.systems.map((s) =>
          s.id === sysId
            ? {
                ...s,
                lastLoggedDate: today,
                lastLoggedLevel: blk.scopeVariant,
                streakDays: s.lastLoggedDate === today ? s.streakDays : s.streakDays + 1,
              }
            : s
        ),
      };
      affectedHubs.push('Life Systems');
    } else if (outcome === 'completed' && etype === 'roadmap' && eid) {
      next = {
        ...next,
        roadmapGoals: next.roadmapGoals.map((g) => {
          const nextMilestoneIdx = g.milestones.findIndex((m) => !m.done);
          if (g.id !== eid || nextMilestoneIdx === -1) return g;
          const updatedMs = g.milestones.map((m, idx) =>
            idx === nextMilestoneIdx ? { ...m, done: true } : m
          );
          return {
            ...g,
            milestones: updatedMs,
            status: updatedMs.every((m) => m.done) ? 'completed' : g.status,
          };
        }),
      };
      affectedHubs.push('Roadmap');
    } else if (etype === 'reading' && eid) {
      next = {
        ...next,
        bookResources: next.bookResources.map((b) =>
          b.id === eid
            ? {
                ...b,
                currentPage: Math.min(b.totalPages, b.currentPage + Math.max(5, Math.round(actualMins / 2))),
                status:
                  b.currentPage + Math.max(5, Math.round(actualMins / 2)) >= b.totalPages
                    ? 'finished'
                    : 'reading',
              }
            : b
        ),
      };
      affectedHubs.push('Library');
    } else if (etype === 'recall' && eid) {
      next = {
        ...next,
        learnedItems: next.learnedItems.map((l) => (l.id === eid ? applySm2Review(l, 4, today) : l)),
      };
      affectedHubs.push('Recall');
    } else if (etype === 'domain' && eid) {
      next = {
        ...next,
        connectedDomains: next.connectedDomains.map((d) =>
          domainsMatch(d.id, eid) || domainsMatch(d.key, eid)
            ? {
                ...d,
                baseline: {
                  ...d.baseline,
                  currentScore: Math.min(10, Number((d.baseline.currentScore + 0.2).toFixed(1))),
                  lastAssessedDate: today,
                },
                updatedAt: nowMs,
              }
            : d
        ),
      };
      affectedHubs.push('Domains');
    }

    const qCat =
      blk.category === 'deep-work' ? 'focus' : blk.category === 'learning' ? 'learning' : 'vitality';
    next = { ...next, weeklyQuests: advanceWeeklyQuests(next.weeklyQuests, qCat, 1) };
  }

  const summary = `'${blk.title}' ${outcome.replace('_', ' ')} (${actualMins}m · +${rewarded.awardedXp} XP)`;
  return {
    nextState: {
      ...next,
      ecosystemFeed: appendEcosystemRipple(next.ecosystemFeed, {
        dateStr: today,
        sourceHub: 'Time Blocking',
        actionTitle: blk.title,
        summary,
        affectedHubs,
        xpDelta: rewarded.awardedXp,
        coinsDelta: rewarded.awardedCoins,
      }),
    },
    summary,
  };
}

export function evaluateAndSaveWorkoutSession(
  state: AppState,
  input: {
    routineName: string;
    routineId?: string;
    durationMinutes: number;
    overallRpe: number;
    exercises: WorkoutExerciseLog[];
    notes?: string;
    today?: string;
    nowMs?: number;
  }
): { nextState: AppState; prs: string[]; summary: string; saved: boolean } {
  const completedValidSets = input.exercises.reduce(
    (sum, ex) => sum + ex.sets.filter((s) => s.isCompleted && s.reps > 0).length,
    0
  );
  if (completedValidSets === 0) {
    return {
      nextState: state,
      prs: [],
      summary: 'Log at least 1 set with reps before finishing a workout.',
      saved: false,
    };
  }
  const today = input.today ?? todayStr();
  const nowMs = input.nowMs ?? Date.now();
  const prs: string[] = [];
  let totalReps = 0;
  let totalKg = 0;

  const updatedLib: CalisthenicsExercise[] = state.calisthenicsExercises.map((ex) => {
    const matchLog = input.exercises.find((l) => l.exerciseId === ex.id);
    if (!matchLog) return ex;
    const doneSets = matchLog.sets.filter((s) => s.isCompleted && s.reps > 0);
    if (doneSets.length === 0) return ex;

    const sessionBestReps = Math.max(...doneSets.map((s) => s.reps));
    const sessionBestWeight = Math.max(...doneSets.map((s) => s.weightKg));
    const sessionVolKg = doneSets.reduce((acc, s) => acc + s.reps * Math.max(1, s.weightKg), 0);
    const sessionReps = doneSets.reduce((acc, s) => acc + s.reps, 0);
    totalReps += sessionReps;
    totalKg += doneSets.reduce((acc, s) => acc + s.reps * s.weightKg, 0);

    const prevReps = ex.personalBest?.maxReps ?? 0;
    const prevWeight = ex.personalBest?.maxWeightKg ?? 0;
    const prevVol = ex.personalBest?.bestVolumeKg ?? 0;

    if (sessionBestReps > prevReps) {
      prs.push(`${ex.name}: ${sessionBestReps} max reps`);
    } else if (sessionBestWeight > prevWeight && sessionBestWeight > 0) {
      prs.push(`${ex.name}: ${sessionBestWeight}kg PR`);
    }

    return {
      ...ex,
      sessionsCompleted: ex.sessionsCompleted + 1,
      lastLoggedDate: today,
      personalBest: {
        maxReps: Math.max(prevReps, sessionBestReps),
        maxWeightKg: Math.max(prevWeight, sessionBestWeight),
        bestVolumeKg: Math.max(prevVol, Math.round(sessionVolKg * 10) / 10),
        lastPerformedDate: today,
      },
    };
  });

  const sessionRecord: WorkoutSessionRecord = {
    id: `wk_${nowMs}`,
    date: today,
    timestamp: nowMs,
    routineName: input.routineName,
    routineId: input.routineId,
    durationMinutes: Math.max(5, input.durationMinutes),
    totalVolumeReps: totalReps,
    totalVolumeKg: Math.round(totalKg * 10) / 10,
    overallRpe: input.overallRpe,
    exercises: input.exercises,
    newPersonalBests: prs,
    notes: input.notes?.trim() || undefined,
  };

  const baseXp = 25 + Math.min(25, Math.floor(totalReps / 10)) + (prs.length > 0 ? 15 : 0);
  const rewarded = applyPacedReward(state, {
    actionKey: 'workout_complete',
    rawXp: baseXp,
    rawCoins: prs.length > 0 ? 7 : 5,
    entityId: sessionRecord.id,
    today,
    nowMs,
  });

  const compRes = advanceCompoundingMetrics(
    rewarded.nextState.compoundingMetrics,
    { category: 'health', delta: 1 },
    today
  );
  const nextQuests = advanceWeeklyQuests(rewarded.nextState.weeklyQuests, 'vitality', 1);
  const summary =
    prs.length > 0
      ? `${input.routineName} · New PR: ${prs[0]} (+${rewarded.awardedXp} XP)`
      : `${input.routineName} · ${totalReps} reps @ RPE ${input.overallRpe} (+${rewarded.awardedXp} XP)`;

  return {
    nextState: {
      ...rewarded.nextState,
      calisthenicsExercises: updatedLib,
      workoutSessions: [sessionRecord, ...rewarded.nextState.workoutSessions],
      compoundingMetrics: compRes.metrics,
      weeklyQuests: nextQuests,
      ecosystemFeed: appendEcosystemRipple(rewarded.nextState.ecosystemFeed, {
        dateStr: today,
        sourceHub: 'Calisthenics & Body',
        actionTitle: input.routineName,
        summary,
        affectedHubs: prs.length > 0 ? ['Calisthenics', 'PR Vault', 'Weekly Quests'] : ['Calisthenics', 'Weekly Quests'],
        xpDelta: rewarded.awardedXp,
        coinsDelta: rewarded.awardedCoins,
      }),
    },
    prs,
    summary,
    saved: true,
  };
}

export function computeMovementReadinessSummary(
  exercises: CalisthenicsExercise[],
  sessions: WorkoutSessionRecord[],
  today = todayStr()
) {
  const weekAgo = addDays(today, -6);
  const recentSessions = sessions.filter((s) => s.date >= weekAgo && s.date <= today);
  const pushSets = recentSessions.reduce(
    (sum, s) =>
      sum +
      s.exercises
        .filter((e) => e.pattern === 'push')
        .reduce((a, e) => a + e.sets.filter((st) => st.isCompleted).length, 0),
    0
  );
  const pullSets = recentSessions.reduce(
    (sum, s) =>
      sum +
      s.exercises
        .filter((e) => e.pattern === 'pull')
        .reduce((a, e) => a + e.sets.filter((st) => st.isCompleted).length, 0),
    0
  );
  const legSets = recentSessions.reduce(
    (sum, s) =>
      sum +
      s.exercises
        .filter((e) => e.pattern === 'legs')
        .reduce((a, e) => a + e.sets.filter((st) => st.isCompleted).length, 0),
    0
  );

  // WHO guideline: >= 2 muscle-strengthening days/week + balanced push:pull ratio
  const whoStrengthDaysMet = recentSessions.length >= 2;
  const ratio = pullSets === 0 ? (pushSets > 0 ? `${pushSets}:0 (add pull)` : 'Even') : `${pushSets}:${pullSets}`;

  return {
    sessionsThisWeek: recentSessions.length,
    whoStrengthDaysMet,
    pushSets,
    pullSets,
    legSets,
    pushPullLabel: ratio,
    totalExercises: exercises.length,
  };
}
