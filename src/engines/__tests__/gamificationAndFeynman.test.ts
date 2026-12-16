/// <reference types="node" />
import assert from 'node:assert/strict';
import test from 'node:test';
import { createSeedState } from '../../data/seedState';
import {
  applySm2Review,
  detectCognitiveDistortions,
  evaluateFeynmanCalibration,
} from '../feynmanAndSm2Engine';
import {
  applyPacedReward,
  computeDailyPaceStatus,
  createHabitContract,
  evaluateHabitContractsForHabit,
  redeemRewardStoreItem,
  useRestDayShield,
} from '../gamificationEngine';

test('daily XP pace tapers smoothly at soft cap and halts at hard cap', () => {
  let state = createSeedState();
  state = {
    ...state,
    dailyXpSoftCap: 100,
    dailyXpHardCap: 200,
    xpLimiterLedger: {
      '2026-12-15': {
        dateStr: '2026-12-15',
        rawXpEarned: 0,
        awardedXp: 110,
        coinsEarned: 0,
        actionCounts: {},
      },
    },
  };

  const taperPace = computeDailyPaceStatus(state, '2026-12-15');
  assert.equal(taperPace.multiplierPercent, 50);
  assert.equal(taperPace.tierLabel, 'Gentle Taper');

  const rewarded = applyPacedReward(state, {
    actionKey: 'habit_check',
    rawXp: 20,
    rawCoins: 4,
    entityId: 'h_deep',
    today: '2026-12-15',
    nowMs: 1700000000000,
  });
  assert.equal(rewarded.awardedXp, 10);

  const cappedState = {
    ...state,
    xpLimiterLedger: {
      '2026-12-15': {
        dateStr: '2026-12-15',
        rawXpEarned: 200,
        awardedXp: 200,
        coinsEarned: 10,
        actionCounts: {},
      },
    },
  };
  const cappedRes = applyPacedReward(cappedState, {
    actionKey: 'habit_check',
    rawXp: 30,
    rawCoins: 5,
    entityId: 'h_deep',
    today: '2026-12-15',
    nowMs: 1700000001000,
  });
  assert.equal(cappedRes.awardedXp, 0);
  assert.equal(cappedRes.awardedCoins, 0);
});

test('reward store cooldowns, habit contracts 2x payout, and rest-day shield protection', () => {
  const seed = createSeedState();
  const richState = { ...seed, coins: 200, restDayShields: 2 };
  const cooldownItem = richState.rewardCatalog.find((r) => r.cooldownHours > 0) ?? richState.rewardCatalog[1];
  assert.ok(cooldownItem);

  const r1 = redeemRewardStoreItem(richState, cooldownItem.id, '2026-12-15', 1000);
  assert.equal(r1.success, true);
  assert.ok(r1.nextState.coins < 200);

  // Cooldown check immediately afterwards
  const r2 = redeemRewardStoreItem(r1.nextState, cooldownItem.id, '2026-12-15', 2000);
  assert.equal(r2.success, false);

  const contractRes = createHabitContract(r1.nextState, 'h_deep', 'Deep Work', 20, 3, '2026-12-15');
  assert.equal(contractRes.success, true);

  let s = useRestDayShield(contractRes.nextState, '2026-12-14').nextState;
  s = evaluateHabitContractsForHabit(s, 'h_deep', '2026-12-15', 5000).nextState;
  const winCheck = evaluateHabitContractsForHabit(s, 'h_deep', '2026-12-16', 6000);
  assert.ok(winCheck.payoutMessages.some((m) => m.includes('won')));
  const wonContract = winCheck.nextState.habitContracts[0];
  assert.equal(wonContract.status, 'won');
});

test('Feynman calibration catches illusion of competence, SM-2 schedules future interval, and CBT detects distortions', () => {
  const illusion = evaluateFeynmanCalibration(5, 'fuzzy', 'I kinda remember some pieces about dopamine.');
  assert.equal(illusion.miscalibrated, true);
  assert.equal(illusion.label, 'Confidence Gap Caught');

  const calibrated = evaluateFeynmanCalibration(
    4,
    'good',
    'Spaced retrieval strengthens memory consolidation by forcing active reconstruction across longer intervals each cycle.'
  );
  assert.equal(calibrated.miscalibrated, false);
  assert.equal(calibrated.intervalDays, 5);

  const seed = createSeedState();
  const card = seed.learnedItems[0];
  const reviewed = applySm2Review(card, 5, '2026-12-15');
  assert.ok(reviewed.intervalDays >= 1);
  assert.ok(reviewed.nextReviewDate > '2026-12-15');

  const cbt = detectCognitiveDistortions('I am a failure and this will never work every single time');
  assert.ok(cbt.length >= 2);
});
