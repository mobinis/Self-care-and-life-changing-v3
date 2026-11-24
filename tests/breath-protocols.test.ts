import test from 'node:test';
import assert from 'node:assert/strict';
import {
  BREATH_PROTOCOLS,
  createInitialBreathState,
  getBreathProtocol,
  tickBreathState,
} from '../src/utils/breathProtocols';

test('cyclic sighing runs double inhale (2s + 1s) followed by 6s exhale and 1s pause per 10s cycle', () => {
  const sigh = getBreathProtocol('sigh');
  const totalSeconds = sigh.steps.reduce((acc, s) => acc + s.seconds, 0);
  assert.equal(totalSeconds, 10);
  assert.deepEqual(
    sigh.steps.map(s => [s.phase, s.seconds]),
    [
      ['Inhale', 2],
      ['Top-up Inhale', 1],
      ['Exhale', 6],
      ['Pause', 1],
    ]
  );

  let st = createInitialBreathState('sigh');
  assert.equal(st.phase, 'Inhale');
  assert.equal(st.secondsRemaining, 2);

  // Tick 1: still Inhale (1s left)
  let res = tickBreathState(st, 'sigh');
  st = res.nextState;
  assert.equal(res.phaseChanged, false);
  assert.equal(st.phase, 'Inhale');
  assert.equal(st.secondsRemaining, 1);

  // Tick 2: transitions to Top-up Inhale (1s)
  res = tickBreathState(st, 'sigh');
  st = res.nextState;
  assert.equal(res.phaseChanged, true);
  assert.equal(res.cycleCompleted, false);
  assert.equal(st.phase, 'Top-up Inhale');
  assert.equal(st.secondsRemaining, 1);

  // Tick 3: transitions to Exhale (6s)
  res = tickBreathState(st, 'sigh');
  st = res.nextState;
  assert.equal(st.phase, 'Exhale');
  assert.equal(st.secondsRemaining, 6);

  // Tick through Exhale + Pause to finish cycle (6 + 1 ticks)
  for (let i = 0; i < 7; i++) {
    res = tickBreathState(st, 'sigh');
    st = res.nextState;
  }

  assert.equal(res.cycleCompleted, true);
  assert.equal(st.cyclesCompleted, 1);
  assert.equal(st.phase, 'Inhale');
  assert.equal(st.secondsRemaining, 2);
});

test('all breathing protocols expose valid positive step durations', () => {
  for (const key of Object.keys(BREATH_PROTOCOLS) as Array<keyof typeof BREATH_PROTOCOLS>) {
    const protocol = BREATH_PROTOCOLS[key];
    assert.ok(protocol.steps.length >= 2);
    for (const step of protocol.steps) {
      assert.ok(step.seconds > 0);
    }
  }
});
