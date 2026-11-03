import test from 'node:test';
import assert from 'node:assert/strict';
import {
  calculateFocusRewards,
  evaluateFocusOutcome,
  formatTimeRemaining,
  createInitialFocusSession,
  FOCUS_PRESET_CONFIGS
} from '../src/utils/focusSessionEngine';

test('BQ-011: formatTimeRemaining formats MM:SS accurately', () => {
  assert.equal(formatTimeRemaining(1500), '25:00');
  assert.equal(formatTimeRemaining(59), '00:59');
  assert.equal(formatTimeRemaining(0), '00:00');
  assert.equal(formatTimeRemaining(3665), '61:05');
});

test('BQ-011: evaluateFocusOutcome classifies completion ratios', () => {
  // 1500s target (25m)
  assert.equal(evaluateFocusOutcome(1500, 1500), 'completed');
  assert.equal(evaluateFocusOutcome(1400, 1500), 'completed'); // > 90%
  assert.equal(evaluateFocusOutcome(750, 1500), 'partly_done'); // 50%
  assert.equal(evaluateFocusOutcome(300, 1500), 'interrupted'); // 20%
});

test('BQ-011: calculateFocusRewards scales XP and coins by duration and outcome', () => {
  const completed45 = calculateFocusRewards(45, 'completed');
  assert.ok(completed45.xp >= 35);
  assert.ok(completed45.coins >= 3);

  const partlyDone = calculateFocusRewards(45, 'partly_done');
  assert.ok(partlyDone.xp >= 10);
  assert.ok(partlyDone.xp < completed45.xp);

  const interrupted = calculateFocusRewards(45, 'interrupted');
  assert.equal(interrupted.xp, 5);
  assert.equal(interrupted.coins, 0);
});

test('BQ-011: createInitialFocusSession initializes correct structure and checklist items', () => {
  const session = createInitialFocusSession('Build Parser Module', 45, {
    category: 'deep-work',
    linkedBlockId: 'block_999',
    initialChecklist: ['Write tokenizer', 'Add unit tests', 'Verify benchmark']
  });

  assert.equal(session.title, 'Build Parser Module');
  assert.equal(session.targetMinutes, 45);
  assert.equal(session.remainingSeconds, 2700);
  assert.equal(session.status, 'idle');
  assert.equal(session.linkedBlockId, 'block_999');
  assert.equal(session.checklist.length, 3);
  assert.equal(session.checklist[0].text, 'Write tokenizer');
  assert.equal(session.checklist[0].completed, false);
});

test('BQ-011: FOCUS_PRESET_CONFIGS contains standard presets', () => {
  assert.equal(FOCUS_PRESET_CONFIGS.pomodoro.minutes, 25);
  assert.equal(FOCUS_PRESET_CONFIGS.deep_sprint.minutes, 45);
  assert.equal(FOCUS_PRESET_CONFIGS.ultradian.minutes, 90);
});
