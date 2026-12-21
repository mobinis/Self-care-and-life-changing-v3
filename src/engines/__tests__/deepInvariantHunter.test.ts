import { describe, it } from 'node:test';
import assert from 'node:assert/strict';
import { applySm2Review as applySm2Feynman } from '../feynmanAndSm2Engine.ts';
import {
  applySm2Review as applySm2Sky,
  computeCompoundingAnalytics,
  computeTransformationScience,
} from '../scienceAndSky.ts';
import { sanitizeImportedSnapshot } from '../stateSanitizer.ts';
import { parseUniversalToolCalls } from '../agentHarnessEngine.ts';
import { createSeedState } from '../../data/seedState.ts';
import type { LearnedItem } from '../../types.ts';

const ISO_DATE = /^\d{4}-\d{2}-\d{2}$/;

function makeItem(overrides: Partial<LearnedItem> = {}): LearnedItem {
  return {
    id: 'li_test',
    title: 'Test card',
    pillarId: 'learn',
    category: 'General',
    takeaway: 'Keep invariants strict.',
    prompt: 'What matters?',
    answer: 'Strict invariants.',
    repetitions: 0,
    easeFactor: 2.5,
    intervalDays: 1,
    nextReviewDate: '2026-12-20',
    ...overrides,
  };
}

describe('Deep Invariant & Corruption Bug Hunter (Web)', () => {
  it('holds SM-2 invariants across hostile NaN/Infinity/negative/overflow inputs in BOTH engines', () => {
    const efs = [Number.NaN, Number.POSITIVE_INFINITY, Number.NEGATIVE_INFINITY, -10, 0, 0.2, 1e9];
    const repsList = [-10, 0, 1, 20, 1e6];
    const intervals = [-30, 0, 1, 365, 999999];
    const grades = [Number.NaN, Number.POSITIVE_INFINITY, -5, 0, 1, 2, 3, 4, 5, 99];

    for (const [name, fn] of [
      ['feynmanAndSm2Engine', applySm2Feynman],
      ['scienceAndSky', applySm2Sky],
    ] as const) {
      for (const easeFactor of efs) {
        for (const repetitions of repsList) {
          for (const intervalDays of intervals) {
            for (const q of grades) {
              const out = fn(makeItem({ easeFactor, repetitions, intervalDays }), q, '2026-12-20');
              assert.ok(Number.isFinite(out.easeFactor) && out.easeFactor >= 1.3 && out.easeFactor <= 5.0, `${name} ef=${out.easeFactor}`);
              assert.ok(Number.isInteger(out.intervalDays) && out.intervalDays >= 1 && out.intervalDays <= 3650, `${name} interval=${out.intervalDays}`);
              assert.ok(Number.isInteger(out.repetitions) && out.repetitions >= 0, `${name} reps=${out.repetitions}`);
              assert.match(out.nextReviewDate, ISO_DATE, `${name} date=${out.nextReviewDate}`);
            }
          }
        }
      }

      let seed = 20261220;
      const nextRand = () => {
        seed = (seed * 1664525 + 1013904223) >>> 0;
        return seed / 0x100000000;
      };
      let card = makeItem();
      for (let i = 0; i < 500; i++) {
        const g = Math.floor(nextRand() * 6);
        card = fn(card, g, '2026-12-20');
        assert.ok(Number.isFinite(card.easeFactor) && card.easeFactor >= 1.3 && card.easeFactor <= 5.0);
        assert.ok(card.intervalDays >= 1 && card.intervalDays <= 3650);
        assert.ok(card.repetitions >= 0);
        assert.match(card.nextReviewDate, ISO_DATE);
      }
    }
  });

  it('guards compounding analytics and transformation science against NaN/Infinity corruption', () => {
    const comp = computeCompoundingAnalytics(
      {
        id: 'cm_bad',
        title: 'Corrupt',
        unit: 'reps',
        baselineValue: Number.NaN,
        currentValue: Number.POSITIVE_INFINITY,
        targetValue: Number.NaN,
        autoCreditEnabled: false,
        cumulativeHistory: [{ date: '2026-12-20', value: Number.NaN, delta: Number.NEGATIVE_INFINITY }],
      },
      'bad-date'
    );
    assert.ok(Number.isFinite(comp.progressPct) && comp.progressPct >= 0 && comp.progressPct <= 100);
    assert.ok(Number.isFinite(comp.velocity7d));
    assert.ok(Number.isFinite(comp.projected30d));

    const sci = computeTransformationScience(
      [
        {
          id: 'domain_health',
          key: 'health',
          name: 'Health',
          category: 'vitality',
          accentHex: '#3D7A5A',
          icon: '💪',
          vision: '',
          desiredOutcome: '',
          whyItMatters: '',
          baseline: {
            currentScore: Number.NaN,
            targetScore: 8,
            status: 'measured',
            ifThenCue: '',
            woopObstacle: '',
            qualitativeNotes: '',
          },
          linkedHabitIds: [],
          linkedTargetIds: [],
          linkedBlockIds: [],
          updatedAt: 1,
        },
      ],
      [],
      []
    );
    assert.ok(Number.isFinite(sci.avgWheelScore));
    assert.ok(Number.isFinite(sci.sdt.vitalityPct));
  });

  it('sanitizes corrupt JSON, prototype pollution, and wrong types without throwing', () => {
    const seed = createSeedState();
    const hostile = [
      '',
      '{{{truncated',
      'null',
      '[]',
      '{"__proto__":{"polluted":"yes"},"constructor":{"prototype":{"admin":true}},"coins":"NaN"}',
      '{"ev":"not-an-array","learnedItems":[{"id":"x","easeFactor":null,"intervalDays":-99}]}',
    ];
    for (const raw of hostile) {
      const res = sanitizeImportedSnapshot(raw, seed);
      assert.ok(res && typeof res.ok === 'boolean');
      assert.equal(({} as Record<string, unknown>).polluted, undefined);
      assert.equal(({} as Record<string, unknown>).admin, undefined);
    }
  });

  it('survives hostile tool-call payloads, JSON bombs, and mixed malformed tags', () => {
    const bombs = [
      '',
      '<tool_call>{bad json</tool_call>',
      '<tool_call>' + '{'.repeat(80) + '}'.repeat(80) + '</tool_call>',
      '```json\n' + '['.repeat(80) + ']'.repeat(80) + '\n```',
      'A'.repeat(70_000),
      '<tool_call>{"name":"inspect_today_overview","arguments":{}}</tool_call>',
    ];
    for (const payload of bombs) {
      const parsed = parseUniversalToolCalls(payload);
      assert.ok(Array.isArray(parsed));
    }
    const valid = parseUniversalToolCalls('<tool_call>{"name":"inspect_today_overview","arguments":{}}</tool_call>');
    assert.equal(valid.length, 1);
    assert.equal(valid[0].toolName, 'inspect_today_overview');
  });
});
