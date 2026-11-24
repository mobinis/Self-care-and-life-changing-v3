import { describe, it } from 'node:test';
import assert from 'node:assert/strict';
import { computeCircadianWindows, evaluateCircadianStatus } from '../src/utils/circadianSleep.js';

describe('Chronobiology & Sleep Architecture Engine', () => {
  it('computes dynamic caffeine cutoff and wind-down gate for 23:00 bedtime', () => {
    const windows = computeCircadianWindows('23:00', '07:00');

    // Bedtime 23:00 minus 9.5 hours = 13:30
    assert.equal(windows.caffeineCutoffTime, '13:30', 'caffeine cutoff must be 9.5h before bedtime to safeguard Slow-Wave Sleep');
    // Bedtime 23:00 minus 75 min = 21:45
    assert.equal(windows.windDownStartTime, '21:45', 'melatonin gate must open 75 min before bedtime');
    // Wake 07:00 + 45m = 07:45; + 3.5h = 10:30
    assert.equal(windows.peakCognitiveStart, '07:45');
    assert.equal(windows.peakCognitiveEnd, '10:30');
    // Wake 07:00 + 6.5h = 13:30; + 8.5h = 15:30
    assert.equal(windows.postPrandialDipStart, '13:30');
    assert.equal(windows.postPrandialDipEnd, '15:30');
  });

  it('computes dynamic caffeine cutoff correctly for late night 01:00 bedtime across midnight', () => {
    const windows = computeCircadianWindows('01:00', '09:00');

    // Bedtime 01:00 (60 mins) minus 570 mins = -510 mins => 930 mins => 15:30
    assert.equal(windows.caffeineCutoffTime, '15:30');
    // Bedtime 01:00 minus 75 mins = 23:45
    assert.equal(windows.windDownStartTime, '23:45');
  });

  it('correctly detects Peak Cortisol & Executive Focus in the morning', () => {
    const status = evaluateCircadianStatus('09:00', '23:00', '07:00');
    assert.equal(status.zone, 'peak_alertness');
    assert.match(status.zoneTitle, /Peak Cortisol/);
    assert.equal(status.isWindDownActive, false);
  });

  it('correctly detects Circadian Melatonin Gate within 75m of bedtime', () => {
    const status = evaluateCircadianStatus('22:15', '23:00', '07:00');
    assert.equal(status.zone, 'wind_down_gate');
    assert.equal(status.isWindDownActive, true);
    assert.equal(status.minutesUntilBedtime, 45);
  });

  it('correctly flags Adenosine Clearance Window past caffeine cutoff', () => {
    const status = evaluateCircadianStatus('16:00', '23:00', '07:00');
    assert.equal(status.zone, 'caffeine_cleared');
    assert.equal(status.isCaffeineClear, true);
  });
});
