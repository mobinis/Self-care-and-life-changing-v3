import { describe, it } from 'node:test';
import assert from 'node:assert/strict';
import { SeedData } from '../src/data/seedData';
import { DateUtils } from '../src/utils/dateUtils';
import type { LifeSystem } from '../src/types/systems';
import type { AppState, EventRecord, FrictionLogEntry } from '../src/types';
import {
  computeSystemStatusSummary,
  computeAllSystemSummaries,
  selectTodaysSystem,
  getEffectivePracticeForAction,
  suggestSystemAdjustment,
  getAdjustmentExplanation,
  getEventValueForPractice,
  isActionCompleted,
  computeActiveDaysThisWeek,
  getWeekMondayForDate,
  computeWeeklySystemsOverview,
  selectActionForCondition,
  formatPauseReasonLabel,
  selectTodaysSystemWithPausedFallback,
  resolveLinkedEntitiesSummary,
  getWeeklySystemReflectionQuestions,
} from '../src/utils/systemSelectors';

function makeTestSystem(overrides: Partial<LifeSystem> = {}): LifeSystem {
  return {
    ...overrides,
    id: overrides.id || 'sys_test_1',
    name: overrides.name || 'Daily Movement System',
    icon: overrides.icon || '🏃',
    purpose: overrides.purpose || 'Maintain physical mobility and vitality',
    domainId: overrides.domainId ?? null,
    pillarId: overrides.pillarId ?? null,
    practiceIds: overrides.practiceIds || ['practice_walk'],
    linkedGoalIds: overrides.linkedGoalIds || [],
    linkedTargetIds: overrides.linkedTargetIds || [],
    linkedRoutineIds: overrides.linkedRoutineIds || [],
    linkedReminderIds: overrides.linkedReminderIds || [],
    linkedTimeBlockIds: overrides.linkedTimeBlockIds || [],
    minimum: overrides.minimum || {
      level: 'minimum',
      title: '2-min gentle stretching',
      description: 'Quick dynamic mobility before breakfast',
      kind: 'check',
      linkedPracticeIds: ['practice_stretch'],
    },
    standard: overrides.standard || {
      level: 'standard',
      title: '20-min brisk walk or workout',
      description: 'Moderate cardio zone 2',
      kind: 'check',
      linkedPracticeIds: ['practice_walk'],
    },
    stretch: overrides.stretch,
    trigger: overrides.trigger || 'After morning coffee',
    preferredTime: overrides.preferredTime || 'morning',
    activeWeekdays: overrides.activeWeekdays,
    recoveryAction: overrides.recoveryAction || '10 gentle neck rolls and shoulder shrugs',
    recoveryWindowMinutes: overrides.recoveryWindowMinutes || 15,
    reviewCadence: overrides.reviewCadence || 'weekly',
    priority: overrides.priority || 'high',
    status: overrides.status || 'active',
    isVisibleToday: overrides.isVisibleToday ?? true,
    createdAt: overrides.createdAt || 1700000000000,
    updatedAt: overrides.updatedAt || 1700000000000,
  };
}

describe('Life Systems Pure Selectors (Phase 2)', () => {
  const today = DateUtils.todayStr();
  const yesterday = DateUtils.daysAgoStr(1);

  it('evaluates not_started status when no events exist today', () => {
    const system = makeTestSystem();
    const state = SeedData.createInitialState();
    state.ev = []; // clear events

    const summary = computeSystemStatusSummary(system, state, today, { currentTime: '09:00' });
    assert.equal(summary.status, 'not_started');
    assert.equal(summary.selectedLevel, 'minimum');
    assert.equal(summary.completionPercent, 0);
    assert.equal(summary.completedPracticeCount, 0);
  });

  it('evaluates minimum_kept_alive when minimum practice is checked', () => {
    const system = makeTestSystem();
    const state = SeedData.createInitialState();
    state.ev = [
      { t: Date.now(), d: today, n: 'practice_stretch', c: 1, x: 15 },
    ];

    const summary = computeSystemStatusSummary(system, state, today);
    assert.equal(summary.status, 'minimum_kept_alive');
    assert.equal(summary.selectedLevel, 'standard');
    assert.equal(summary.completionPercent, 50);
    assert.equal(summary.completedPracticeCount, 1);
  });

  it('evaluates standard_completed when standard practice is checked', () => {
    const system = makeTestSystem();
    const state = SeedData.createInitialState();
    state.ev = [
      { t: Date.now(), d: today, n: 'practice_walk', c: 1, x: 25 },
    ];

    const summary = computeSystemStatusSummary(system, state, today);
    assert.equal(summary.status, 'standard_completed');
    assert.equal(summary.completionPercent, 100);
  });

  it('evaluates stretch_available when standard is done and stretch is defined', () => {
    const system = makeTestSystem({
      stretch: {
        level: 'stretch',
        title: '45-min trail run or strength',
        description: 'High intensity session',
        kind: 'check',
        linkedPracticeIds: ['practice_run'],
      },
    });
    const state = SeedData.createInitialState();
    state.ev = [
      { t: Date.now(), d: today, n: 'practice_walk', c: 1, x: 25 },
    ];

    const summary = computeSystemStatusSummary(system, state, today);
    assert.equal(summary.status, 'stretch_available');
    assert.equal(summary.selectedLevel, 'stretch');
    assert.equal(summary.completionPercent, 100);
  });

  it('keeps calm afternoon as not_started unless friction, low energy, or a missed cue is explicitly present', () => {
    const system = makeTestSystem({
      preferredTime: 'morning',
      recoveryAction: '5-min deep breathing before bed',
    });
    const state = SeedData.createInitialState();
    state.ev = [];

    // Calm afternoon without missed cues or low energy stays calm not_started
    const calmSummary = computeSystemStatusSummary(system, state, today, {
      currentTime: '15:00',
    });
    assert.equal(calmSummary.status, 'not_started');

    // When a missed cue or low-energy flag is explicitly present, recovery_available surfaces
    const recoverySummary = computeSystemStatusSummary(system, state, today, {
      currentTime: '15:00',
      hasMissedCue: true,
    });
    assert.equal(recoverySummary.status, 'recovery_available');
  });

  it('evaluates paused status when system status is paused or archived', () => {
    const pausedSys = makeTestSystem({ status: 'paused' });
    const archivedSys = makeTestSystem({ status: 'archived' });
    const state = SeedData.createInitialState();

    const sumPaused = computeSystemStatusSummary(pausedSys, state, today);
    const sumArchived = computeSystemStatusSummary(archivedSys, state, today);

    assert.equal(sumPaused.status, 'paused');
    assert.equal(sumArchived.status, 'paused');
  });

  it('evaluates needs_adjustment when friction count reaches threshold', () => {
    const system = makeTestSystem();
    const state = SeedData.createInitialState();
    state.ev = [];
    state.frictionLogs = [
      { id: 'f1', taskId: 'practice_walk', reason: 'low_energy', timestamp: Date.now() },
      { id: 'f2', taskId: 'practice_walk', reason: 'overwhelmed', timestamp: Date.now() },
      { id: 'f3', taskId: 'practice_walk', reason: 'need_more_time', timestamp: Date.now() },
    ];

    const summary = computeSystemStatusSummary(system, state, today);
    assert.equal(summary.status, 'needs_adjustment');
    assert.equal(summary.frictionCount, 3);
  });

  it('handles missing practice IDs gracefully without throwing', () => {
    const system = makeTestSystem({
      practiceIds: ['non_existent_id_999'],
      minimum: {
        level: 'minimum',
        title: 'Deleted habit',
        description: '',
        kind: 'check',
        linkedPracticeIds: ['ghost_practice_404'],
      },
    });
    const state = SeedData.createInitialState();
    state.nodes = []; // No nodes

    const summary = computeSystemStatusSummary(system, state, today, { currentTime: '09:00' });
    assert.ok(Array.isArray(summary.missingPracticeIds));
    assert.ok(summary.missingPracticeIds.includes('non_existent_id_999'));
    assert.ok(summary.missingPracticeIds.includes('ghost_practice_404'));
    assert.equal(summary.status, 'not_started');
  });

  it('respects low energy and MVD override for selectedLevel', () => {
    const system = makeTestSystem();
    const state = SeedData.createInitialState();
    state.ev = [
      { t: Date.now(), d: today, n: 'practice_stretch', c: 1, x: 15 },
    ];

    // Under normal conditions, minimum is done so next is standard
    const normalSummary = computeSystemStatusSummary(system, state, today);
    assert.equal(normalSummary.selectedLevel, 'standard');

    // Under low-energy or MVD, minimum is preserved as selectedLevel
    const lowEnergySummary = computeSystemStatusSummary(system, state, today, {
      isLowEnergy: true,
    });
    assert.equal(lowEnergySummary.selectedLevel, 'minimum');

    const mvdSummary = computeSystemStatusSummary(system, state, today, {
      isMvd: true,
    });
    assert.equal(mvdSummary.selectedLevel, 'minimum');
  });

  it('computes active days this week based on local calendar dates', () => {
    const system = makeTestSystem({ practiceIds: ['p_walk'] });
    const monday = DateUtils.currentWeekMondayStr();
    const tuesday = DateUtils.addDays(monday, 1);
    const wednesday = DateUtils.addDays(monday, 2);

    const events: EventRecord[] = [
      { t: 1, d: monday, n: 'p_walk', c: 1, x: 15 },
      { t: 2, d: tuesday, n: 'p_walk', c: 2, x: 30 },
      { t: 3, d: wednesday, n: 'p_walk', c: 1, x: 15 },
      { t: 4, d: DateUtils.daysAgoStr(20), n: 'p_walk', c: 1, x: 15 }, // outside week
    ];

    const activeDays = computeActiveDaysThisWeek(events, ['p_walk'], today);
    assert.equal(activeDays, 3);
  });

  it('selectTodaysSystem deterministically selects highest priority active system', () => {
    const s1 = makeTestSystem({ id: 's1', priority: 'normal', name: 'Reading' });
    const s2 = makeTestSystem({ id: 's2', priority: 'essential', name: 'Movement' });
    const s3 = makeTestSystem({ id: 's3', priority: 'high', name: 'Coding' });
    const sPaused = makeTestSystem({ id: 's4', priority: 'essential', status: 'paused' });

    const state = SeedData.createInitialState();
    const summaries = computeAllSystemSummaries([s1, s2, s3, sPaused], state, today);

    const picked = selectTodaysSystem([s1, s2, s3, sPaused], summaries, today);
    assert.ok(picked);
    assert.equal(picked?.id, 's2'); // essential priority wins
  });

  it('selectTodaysSystem breaks priority ties using friction count', () => {
    const s1 = makeTestSystem({ id: 's1', priority: 'high', name: 'Hydration' });
    const s2 = makeTestSystem({ id: 's2', priority: 'high', name: 'Sleep hygiene' });

    const state = SeedData.createInitialState();
    state.frictionLogs = [
      { id: 'f1', taskId: s2.id, reason: 'low_energy', timestamp: Date.now() },
      { id: 'f2', taskId: s2.id, reason: 'forgot', timestamp: Date.now() },
    ];

    const summaries = computeAllSystemSummaries([s1, s2], state, today);
    const picked = selectTodaysSystem([s1, s2], summaries, today);

    assert.ok(picked);
    assert.equal(picked?.id, 's2'); // s2 has more friction, gets attention first
  });

  it('suggestSystemAdjustment produces non-shaming suggestions based on friction patterns', () => {
    const summary = {
      systemId: 'sys_1',
      status: 'needs_adjustment' as const,
      selectedLevel: 'minimum' as const,
      completedPracticeCount: 0,
      linkedPracticeCount: 1,
      completionPercent: 0,
      activeDaysThisWeek: 1,
      frictionCount: 3,
      missingPracticeIds: [],
    };

    assert.equal(suggestSystemAdjustment(summary, ['low_energy']), 'lower_minimum');
    assert.equal(suggestSystemAdjustment(summary, ['forgot']), 'change_trigger');
    assert.equal(suggestSystemAdjustment(summary, ['unclear_steps']), 'clarify_steps');
    assert.equal(suggestSystemAdjustment(summary, ['need_more_time']), 'move_time');

    const explanation = getAdjustmentExplanation('lower_minimum');
    assert.ok(explanation.includes('smallest useful action'));
    assert.ok(!explanation.toLowerCase().includes('fail'));
    assert.ok(!explanation.toLowerCase().includes('broken'));
  });

  it('getWeekMondayForDate computes Monday accurately for requested local dates including Sundays', () => {
    // 2026-11-22 is Sunday -> Monday is 2026-11-16
    assert.equal(getWeekMondayForDate('2026-11-22'), '2026-11-16');
    // 2026-11-16 is Monday -> Monday is 2026-11-16
    assert.equal(getWeekMondayForDate('2026-11-16'), '2026-11-16');
    // 2026-11-19 is Thursday -> Monday is 2026-11-16
    assert.equal(getWeekMondayForDate('2026-11-19'), '2026-11-16');
  });

  it('computeWeeklySystemsOverview summarizes active systems, momentum, and adjustments', () => {
    const sys1 = makeTestSystem({ id: 'sys_1', name: 'Movement', practiceIds: ['p_move'] });
    const sys2 = makeTestSystem({ id: 'sys_2', name: 'Reading', practiceIds: ['p_read'] });
    const sysPaused = makeTestSystem({ id: 'sys_3', name: 'PausedSys', status: 'paused' });

    const state = SeedData.createInitialState();
    const monday = getWeekMondayForDate(today);
    state.ev = [
      { t: Date.now(), d: monday, n: 'p_move', c: 1, x: 15 },
      { t: Date.now(), d: DateUtils.addDays(monday, 1), n: 'p_move', c: 1, x: 15 },
    ];
    state.frictionLogs = [
      { id: 'fl_1', taskId: 'sys_2', reason: 'forgot', timestamp: Date.now() },
      { id: 'fl_2', taskId: 'sys_2', reason: 'forgot', timestamp: Date.now() },
      { id: 'fl_3', taskId: 'sys_2', reason: 'forgot', timestamp: Date.now() },
    ];

    const overview = computeWeeklySystemsOverview([sys1, sys2, sysPaused], state, today);
    assert.equal(overview.totalActiveSystems, 2);
    assert.equal(overview.pausedSystemsCount, 1);
    assert.equal(overview.systemsWithMomentumThisWeek, 1);
    assert.equal(overview.averageActiveDaysThisWeek, 1);
    assert.equal(overview.systemsNeedingAdjustment.length, 1);
    assert.equal(overview.systemsNeedingAdjustment[0].system.id, 'sys_2');
    assert.equal(overview.systemsNeedingAdjustment[0].suggestedAdjustment, 'change_trigger');
  });

  it('selectActionForCondition returns tailored non-shaming guidance across all 8 real-life modes', () => {
    const richSystem = makeTestSystem({
      lowEnergyPlan: '2-min floor stretch',
      badMoodPlan: 'Step outside for 60s',
      timePressurePlan: '30-sec desk mobility',
      travelFallback: 'Hotel doorway stretch',
      interruptionPlan: 'Resume gently after lunch',
      emergencyPlan: 'Pause system until emergency settles',
      illnessOrPainPause: 'Pause completely and prioritize rest',
    });

    const normal = selectActionForCondition(richSystem, 'normal');
    assert.equal(normal.recommendPause, false);
    assert.equal(normal.title, richSystem.minimum.title);

    const lowEnergy = selectActionForCondition(richSystem, 'low_energy');
    assert.equal(lowEnergy.title, '2-min floor stretch');
    assert.equal(lowEnergy.recommendPause, false);

    const badMood = selectActionForCondition(richSystem, 'bad_mood');
    assert.equal(badMood.title, 'Step outside for 60s');
    assert.equal(badMood.recommendPause, false);

    const timePressure = selectActionForCondition(richSystem, 'time_pressure');
    assert.equal(timePressure.title, '30-sec desk mobility');
    assert.equal(timePressure.recommendPause, false);

    const travel = selectActionForCondition(richSystem, 'travel');
    assert.equal(travel.title, 'Hotel doorway stretch');
    assert.equal(travel.recommendPause, false);

    const interruption = selectActionForCondition(richSystem, 'interruption');
    assert.equal(interruption.title, 'Resume gently after lunch');
    assert.equal(interruption.recommendPause, false);

    const emergency = selectActionForCondition(richSystem, 'emergency');
    assert.equal(emergency.recommendPause, true);
    assert.equal(emergency.suggestedPauseReason, 'emergency');
    assert.equal(emergency.title, 'Pause system until emergency settles');

    const illness = selectActionForCondition(richSystem, 'illness');
    assert.equal(illness.recommendPause, true);
    assert.equal(illness.suggestedPauseReason, 'illness');
    assert.equal(illness.title, 'Pause completely and prioritize rest');
  });

  it('formatPauseReasonLabel and selectTodaysSystemWithPausedFallback preserve compassionate pause visibility', () => {
    assert.equal(formatPauseReasonLabel('illness'), 'Paused · Illness / Pain');
    assert.equal(formatPauseReasonLabel('emergency'), 'Paused · Emergency');
    assert.equal(formatPauseReasonLabel('travel'), 'Paused · Travel');
    assert.equal(formatPauseReasonLabel('rest'), 'Paused · Rest');
    assert.equal(formatPauseReasonLabel(undefined), 'Paused');

    const pausedSystem = makeTestSystem({
      id: 'sys_paused_ill',
      status: 'paused',
      pausedReason: 'illness',
      isVisibleToday: true,
    });
    const state = SeedData.createInitialState();
    const summaries = computeAllSystemSummaries([pausedSystem], state, today);

    assert.equal(summaries.get('sys_paused_ill')?.status, 'paused');
    assert.equal(summaries.get('sys_paused_ill')?.pausedReason, 'illness');
    assert.equal(selectTodaysSystem([pausedSystem], summaries, today), null);

    const pickedWithFallback = selectTodaysSystemWithPausedFallback([pausedSystem], summaries, today);
    assert.equal(pickedWithFallback?.id, 'sys_paused_ill');
  });

  it('resolveLinkedEntitiesSummary resolves goals, targets, routines, reminders, and time blocks read-only and tracks missing IDs', () => {
    const state = SeedData.createInitialState();
    const snapshotBefore = JSON.stringify({ rm: state.rm, ev: state.ev, routines: state.routines });

    state.connectedGoals = [
      {
        id: 'goal_strength',
        title: 'Build sustainable morning energy',
        description: '',
        domainId: 'fitness_movement',
        pillar: 'body',
        priority: 'high',
        status: 'active',
        progressPercent: 20,
        targetDate: null,
        milestones: [],
        linkedHabitIds: [],
        linkedTaskIds: [],
        createdAt: Date.now(),
        updatedAt: Date.now(),
      },
    ];
    state.measurableTargets = [
      {
        id: 'target_pages',
        title: 'Pages Read Weekly',
        currentValue: 20,
        targetValue: 70,
        unit: 'pages',
        deadline: '2026-12-31',
      },
    ];
    state.connectedTimeBlocks = [
      {
        id: 'block_morning',
        title: 'Morning Walk Window',
        date: today,
        startTime: '07:30',
        endTime: '07:50',
        durationMinutes: 20,
        category: 'health-fitness',
        priority: 'high',
        designation: 'essential',
        linkedEntityType: 'standalone',
        linkedEntityId: null,
        completed: false,
        tags: [],
        createdAt: Date.now(),
        updatedAt: Date.now(),
      },
    ];

    const linkedSys = makeTestSystem({
      linkedGoalIds: ['goal_strength', 'missing_goal'],
      linkedTargetIds: ['target_pages'],
      linkedRoutineIds: ['routine_morning'],
      linkedReminderIds: ['r_daily_learn', 'missing_rem'],
      linkedTimeBlockIds: ['block_morning'],
    });

    const resolved = resolveLinkedEntitiesSummary(linkedSys, state);
    assert.equal(resolved.goals.length, 1);
    assert.equal(resolved.goals[0].title, 'Build sustainable morning energy');
    assert.equal(resolved.targets.length, 1);
    assert.equal(resolved.targets[0].unit, 'pages');
    assert.equal(resolved.routines.length, 1);
    assert.equal(resolved.routines[0].id, 'routine_morning');
    assert.equal(resolved.reminders.length, 1);
    assert.equal(resolved.reminders[0].id, 'r_daily_learn');
    assert.equal(resolved.reminders[0].source, 'alert');
    assert.equal(resolved.timeBlocks.length, 1);
    assert.equal(resolved.timeBlocks[0].timeLabel, '07:30');
    assert.deepEqual(resolved.missingIds, ['missing_goal', 'missing_rem']);

    // Assert pure read-only behavior (zero mutation to alerts, events, routines)
    assert.equal(JSON.stringify({ rm: state.rm, ev: state.ev, routines: state.routines }), snapshotBefore);
  });

  it('getWeeklySystemReflectionQuestions returns the 7 structured reflection prompts', () => {
    const questions = getWeeklySystemReflectionQuestions();
    assert.equal(questions.length, 7);
    assert.ok(questions.some(q => q.toLowerCase().includes('minimum')));
    assert.ok(questions.some(q => q.toLowerCase().includes('enough')));
  });
});

