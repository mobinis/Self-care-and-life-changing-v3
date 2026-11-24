import { describe, it } from 'node:test';
import assert from 'node:assert/strict';
import { SM2Algorithm } from '../src/utils/sm2Algorithm.js';

describe('Modern Spaced Repetition: Stability-Aware Soft-Lapse (No Ease Hell)', () => {
  it('soft-lapses established card (repetitions > 1, interval=60d) with Grade 2 to 25% stability (15d) instead of Day 1', () => {
    const established = {
      repetitions: 5,
      intervalDays: 60,
      easeFactor: 2.5
    };

    // Grade 2: Hesitant / partial recall on established item
    const result = SM2Algorithm.calculate(established, 2);

    assert.equal(result.repetitions, 1, 'repetitions should drop to 1 (reconsolidation) rather than wipe to 0');
    assert.equal(result.intervalDays, 15, 'interval should retain 25% stability (15 days) instead of 1 day');
    assert.ok(result.easeFactor < 2.5, 'ease factor should decrement slightly on hesitant recall');
    assert.ok(result.easeFactor >= 1.3, 'ease factor must respect floor of 1.3');
  });

  it('guarantees minimum soft-lapse interval of 2 days for moderately established card', () => {
    const established = {
      repetitions: 2,
      intervalDays: 6,
      easeFactor: 2.4
    };

    const result = SM2Algorithm.calculate(established, 2);
    assert.equal(result.repetitions, 1);
    assert.equal(result.intervalDays, 2, 'Math.max(2, round(6 * 0.25)) should floor at 2 days');
  });

  it('performs full reset to Day 1 on complete blackout failure (Grade 0 or 1)', () => {
    const established = {
      repetitions: 6,
      intervalDays: 90,
      easeFactor: 2.6
    };

    const blackoutResult = SM2Algorithm.calculate(established, 1);
    assert.equal(blackoutResult.repetitions, 0, 'complete blackout resets repetitions to 0');
    assert.equal(blackoutResult.intervalDays, 1, 'complete blackout resets interval to Day 1');
  });

  it('performs full reset to Day 1 on hesitant recall for brand-new cards (repetitions <= 1)', () => {
    const brandNew = {
      repetitions: 1,
      intervalDays: 1,
      easeFactor: 2.5
    };

    const result = SM2Algorithm.calculate(brandNew, 2);
    assert.equal(result.repetitions, 0, 'new card without established stability resets to 0');
    assert.equal(result.intervalDays, 1, 'new card resets to Day 1');
  });
});
