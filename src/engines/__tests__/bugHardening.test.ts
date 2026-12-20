/// <reference types="node" />
import assert from 'node:assert/strict';
import test from 'node:test';
import { createSeedState } from '../../data/seedState';
import {
  applyTimeBlockCompletedCascade,
  appendEcosystemRipple,
} from '../ecosystemCascadeEngine';
import {
  applyPacedReward,
  applyVideoWatchProgress,
  createHabitContract,
} from '../gamificationEngine';
import {
  computeFitToView,
  createMindMapRelationship,
  resolveRootPillarId,
} from '../mindMapEngine';
import {
  addDays,
  buildSkyHorizonBands,
  calculateEndTime,
  daysBetween,
  formatMinutes,
  getMonthGridDates,
  getWeekDates,
  parseTimeToMinutes,
  resolveCurrentSkyPhase,
} from '../scienceAndSky';
import { sanitizeImportedSnapshot } from '../stateSanitizer';

test('gamification guards reject NaN/Infinity caps, rewards, coins, and empty contract habits', () => {
  const seed = createSeedState();
  const poisoned = {
    ...seed,
    coins: Number.NaN,
    dailyXpSoftCap: Number.NaN,
    dailyXpHardCap: Number.POSITIVE_INFINITY,
    xpLimiterLedger: {
      '2026-12-17': {
        dateStr: '2026-12-17',
        rawXpEarned: Number.NaN,
        awardedXp: Number.NaN,
        coinsEarned: Number.NaN,
        actionCounts: {},
      },
    },
  };

  const res = applyPacedReward(poisoned, {
    actionKey: 'habit_check',
    rawXp: Number.NaN,
    rawCoins: Number.POSITIVE_INFINITY,
    entityId: 'h_deep',
    today: '2026-12-17',
    nowMs: 1700000000000,
  });

  assert.equal(Number.isFinite(res.awardedXp), true);
  assert.equal(Number.isFinite(res.awardedCoins), true);
  assert.equal(Number.isFinite(res.nextState.coins), true);
  assert.equal(Number.isFinite(res.nextState.xpLimiterLedger['2026-12-17']?.awardedXp), true);

  const emptyHabitContract = createHabitContract(seed, '   ', 'Blank Habit', 20, 7, '2026-12-17');
  assert.equal(emptyHabitContract.success, false);

  const richSeed = { ...seed, coins: 200 };
  const targetHabit = richSeed.nodes.find((n) => n.nature === 'habit')?.id ?? 'h1';
  const badStakeContract = createHabitContract(richSeed, targetHabit, 'Deep Habit', Number.NaN, Number.POSITIVE_INFINITY, '2026-12-17');
  assert.equal(badStakeContract.success, true);
  const created = badStakeContract.nextState.habitContracts[0];
  assert.ok(created);
  assert.equal(Number.isFinite(created.stakedCoins), true);
  assert.equal(Number.isFinite(created.targetDays), true);
});

test('scienceAndSky handles malformed dates, NaN times, and post-midnight bedtimes safely', () => {
  assert.match(addDays('invalid-date', 3), /^\d{4}-\d{2}-\d{2}$/);
  assert.equal(Number.isFinite(daysBetween('2026-02-31', '2026-03-01')), true);
  assert.equal(getWeekDates('bad-date').length, 7);
  assert.equal(getMonthGridDates('bad-date').length, 42);

  assert.equal(parseTimeToMinutes('99:99'), (99 % 24) * 60 + 59);
  assert.equal(parseTimeToMinutes('abc:def'), 0);
  assert.equal(formatMinutes(Number.NaN), '00:00');
  assert.equal(calculateEndTime('23:30', Number.NaN), '00:00');

  const bands = buildSkyHorizonBands({
    enabled: true,
    wakeTimeStr: '08:00',
    bedTimeStr: '01:00',
    caffeineCutoffHoursBeforeSleep: 10,
    screenCurfewHoursBeforeSleep: 2,
  });
  assert.equal(bands.length, 6);
  for (const band of bands) {
    assert.ok(band.endMinute > band.startMinute, `Band ${band.id} inverted: ${band.startMinute}..${band.endMinute}`);
  }
  const latePhase = resolveCurrentSkyPhase(30, {
    enabled: true,
    wakeTimeStr: '08:00',
    bedTimeStr: '01:00',
    caffeineCutoffHoursBeforeSleep: 10,
    screenCurfewHoursBeforeSleep: 2,
  });
  assert.ok(latePhase.band.id.length > 0);
  assert.ok(latePhase.phase.length > 0);
});

test('mindMapEngine guards parent cycles, NaN viewport transforms, and duplicate relationship IDs', () => {
  const seed = createSeedState();
  const cyclicNodes = [
    ...seed.nodes.filter((n) => n.id !== 'cyc_a' && n.id !== 'cyc_b'),
    { ...seed.nodes[0], id: 'cyc_a', p: 'cyc_b', n: 'Cycle A' },
    { ...seed.nodes[0], id: 'cyc_b', p: 'cyc_a', n: 'Cycle B' },
  ];
  const rootId = resolveRootPillarId(cyclicNodes, 'cyc_a');
  assert.ok(rootId.length > 0);

  const nanFit = computeFitToView(
    [{
      id: 'p1',
      label: 'A',
      emoji: '🌱',
      kind: 'pillar',
      pillarId: 'body',
      x: Number.NaN,
      y: 10,
      width: 100,
      height: 40,
      depth: 0,
      side: 0,
      colorHex: '#000',
      childCount: 0,
      hiddenDescendantCount: 0,
      isCollapsed: false,
      isMatched: false,
      isDimmed: false,
      isOnSelectedPath: false,
    }],
    0,
    Number.NaN
  );
  assert.equal(Number.isFinite(nanFit.zoom), true);
  assert.equal(Number.isFinite(nanFit.panX), true);
  assert.equal(Number.isFinite(nanFit.panY), true);

  const activeNodes = seed.nodes.filter((n) => n.p !== '0');
  assert.ok(activeNodes.length >= 3);
  const first = createMindMapRelationship(seed.nodes, [], activeNodes[0].id, activeNodes[1].id, 'Supports');
  assert.equal(first.validation.valid, true);
  const second = createMindMapRelationship(seed.nodes, first.habitStacks, activeNodes[1].id, activeNodes[2].id, 'Prerequisite');
  assert.equal(second.validation.valid, true);
  assert.equal(second.habitStacks.length, 2);
  assert.notEqual(second.habitStacks[0].id, second.habitStacks[1].id);
});

test('stateSanitizer validates nested objects, caps arrays, and strips malformed elements', () => {
  const seed = createSeedState();
  const oversizedFeed = Array.from({ length: 80 }, (_, idx) => ({
    id: `rip_${idx}`,
    timestampMs: 1700000000000 + idx,
    sourceHub: 'today',
    actionTitle: `Action ${idx}`,
    summary: 'ok',
    affectedHubs: ['today'],
    xpDelta: 5,
    coinsDelta: 1,
    date: '2026-12-17',
  }));
  const crafted = JSON.stringify({
    nodes: [
      { id: 'valid_node', p: '0', e: '🌱', n: 'Valid', k: 'check', g: 1 },
      { id: 'missing_name', p: '0', n: 42 },
      'corrupt-node-string',
    ],
    ev: [
      { t: 1700000000000, d: '2026-12-17', n: 'valid_node', c: 1, x: 10 },
      { t: 'bad', d: 'invalid', c: -99 },
    ],
    xpLimiterLedger: {
      '2026-12-17': { rawXpEarned: -10, awardedXp: 999999, coinsEarned: 'bad', actionCounts: { test: 2 } },
      'not-a-date': { rawXpEarned: 10, awardedXp: 10 },
    },
    dayNotes: {
      '2026-12-17': 'Clean note',
      'bad-key': 'Should drop',
    },
    morningRoutine: {
      id: 'mr_test',
      name: 'Morning',
      steps: [{ id: 's1', name: 'Hydrate', durationSeconds: 90 }, 'bad-step'],
    },
    activeTimer: {
      phase: 'invalid_phase',
      targetWorkSeconds: -50,
    },
    ecosystemFeed: oversizedFeed,
  });

  const res = sanitizeImportedSnapshot(crafted, seed);
  assert.equal(res.ok, true);
  if (!res.ok) return;

  assert.equal(res.state.nodes.length, 1);
  assert.equal(res.state.ev.length, 1);
  assert.equal(res.state.xpLimiterLedger['not-a-date'], undefined);
  assert.equal(res.state.xpLimiterLedger['2026-12-17']?.awardedXp, 999_999);
  assert.equal(res.state.dayNotes['bad-key'], undefined);
  assert.equal(res.state.morningRoutine.steps.length, 1);
  assert.equal(res.state.morningRoutine.steps[0]?.durationSeconds, 90);
  assert.equal(res.state.activeTimer, null);
  assert.equal(res.state.ecosystemFeed.length, 40);
});

test('ecosystemCascadeEngine emits unique ripple IDs and guards non-finite durations', () => {
  const seed = createSeedState();
  const s1 = appendEcosystemRipple(
    [],
    { dateStr: '2026-12-17', sourceHub: 'today', actionTitle: 'A', summary: 'A', affectedHubs: ['today'], xpDelta: 5, coinsDelta: 1 }
  );
  const s2 = appendEcosystemRipple(
    s1,
    { dateStr: '2026-12-17', sourceHub: 'today', actionTitle: 'B', summary: 'B', affectedHubs: ['today'], xpDelta: 5, coinsDelta: 1 }
  );
  assert.notEqual(s2[0]?.id, s2[1]?.id);

  const blk = seed.timeBlocks[0];
  assert.ok(blk);
  const res = applyTimeBlockCompletedCascade(seed, blk.id, {
    outcome: 'completed',
    actualMinutes: Number.NaN,
    today: '2026-12-17',
    nowMs: 1700000000000,
  });
  const updated = res.nextState.timeBlocks.find((b) => b.id === blk.id);
  assert.ok(updated && Number.isFinite(updated.actualDurationMinutes));
});

test('applyVideoWatchProgress grants paced XP only on forward progress and respects daily hard cap', () => {
  const seed = createSeedState();
  const targetVideo = seed.videoResources[0];
  assert.ok(targetVideo && targetVideo.durationSeconds > 60);

  // Backward or NaN progress grants zero XP
  const nanRes = applyVideoWatchProgress(seed, {
    videoId: targetVideo.id,
    watchedSeconds: Number.NaN,
    today: '2026-12-18',
    nowMs: 1700000000000,
  });
  assert.equal(nanRes.changed, false);
  assert.equal(nanRes.awardedXp, 0);

  const forwardRes = applyVideoWatchProgress(seed, {
    videoId: targetVideo.id,
    watchedSeconds: targetVideo.watchedSeconds + 30,
    today: '2026-12-18',
    nowMs: 1700000001000,
  });
  assert.equal(forwardRes.changed, true);
  assert.equal(forwardRes.forwardProgress, true);
  assert.equal(forwardRes.awardedXp, 10);
  assert.equal(forwardRes.nextState.xpLimiterLedger['2026-12-18']?.awardedXp, 10);

  // Seeking backward updates timestamp without awarding extra XP
  const backwardRes = applyVideoWatchProgress(forwardRes.nextState, {
    videoId: targetVideo.id,
    watchedSeconds: targetVideo.watchedSeconds,
    today: '2026-12-18',
    nowMs: 1700000002000,
  });
  assert.equal(backwardRes.forwardProgress, false);
  assert.equal(backwardRes.awardedXp, 0);
  assert.equal(backwardRes.nextState.xpLimiterLedger['2026-12-18']?.awardedXp, 10);

  // Reaching hard XP cap throttles awarded XP to 0 even on forward progress
  const capped = {
    ...forwardRes.nextState,
    dailyXpSoftCap: 100,
    dailyXpHardCap: 200,
    xpLimiterLedger: {
      '2026-12-18': {
        dateStr: '2026-12-18',
        rawXpEarned: 200,
        awardedXp: 200,
        coinsEarned: 10,
        actionCounts: {},
      },
    },
  };
  const cappedRes = applyVideoWatchProgress(capped, {
    videoId: targetVideo.id,
    watchedSeconds: targetVideo.durationSeconds,
    today: '2026-12-18',
    nowMs: 1700000003000,
  });
  assert.equal(cappedRes.forwardProgress, true);
  assert.equal(cappedRes.awardedXp, 0);
  assert.equal(cappedRes.nextState.videoResources.find((v) => v.id === targetVideo.id)?.completed, true);
});

