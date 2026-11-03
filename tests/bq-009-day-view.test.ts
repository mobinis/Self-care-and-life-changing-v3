import test from 'node:test';
import assert from 'node:assert/strict';
import {
  findTimelineGaps,
  adjustBlockDuration,
  findNextFreeSlot,
  getEnergyBadge
} from '../src/utils/dayTimelineHelpers';
import type { ConnectedTimeBlock } from '../src/types/relationships';

test('BQ-009: findTimelineGaps detects unscheduled gaps between blocks', () => {
  const blocks: ConnectedTimeBlock[] = [
    {
      id: 'b1',
      date: '2026-11-03',
      startTime: '08:00',
      endTime: '09:00',
      estimatedDurationMinutes: 60,
      linkedEntityType: 'standalone',
      title: 'Morning Deep Work',
      category: 'deep-work',
      tags: [],
      priority: 'high',
      designation: 'protected',
      outcome: 'scheduled',
      checklist: [],
      createdAt: 1000,
      updatedAt: 1000
    },
    {
      id: 'b2',
      date: '2026-11-03',
      startTime: '10:30',
      endTime: '11:30',
      estimatedDurationMinutes: 60,
      linkedEntityType: 'standalone',
      title: 'Team Sync & Architecture',
      category: 'admin',
      tags: [],
      priority: 'medium',
      designation: 'flexible',
      outcome: 'scheduled',
      checklist: [],
      createdAt: 1000,
      updatedAt: 1000
    }
  ];

  // For a day starting at 07:00 and ending at 13:00:
  // Gap 1: 07:00 -> 08:00 (60 mins, focus_window)
  // [Block 1: 08:00 -> 09:00]
  // Gap 2: 09:00 -> 10:30 (90 mins, focus_window)
  // [Block 2: 10:30 -> 11:30]
  // Gap 3: 11:30 -> 13:00 (90 mins, focus_window)

  const gaps = findTimelineGaps(blocks, 7, 13);
  assert.equal(gaps.length, 3);
  assert.equal(gaps[0].startTime, '07:00');
  assert.equal(gaps[0].endTime, '08:00');
  assert.equal(gaps[0].durationMinutes, 60);

  assert.equal(gaps[1].startTime, '09:00');
  assert.equal(gaps[1].endTime, '10:30');
  assert.equal(gaps[1].durationMinutes, 90);
  assert.equal(gaps[1].gapType, 'focus_window');

  assert.equal(gaps[2].startTime, '11:30');
  assert.equal(gaps[2].endTime, '13:00');
  assert.equal(gaps[2].durationMinutes, 90);
});

test('BQ-009: findTimelineGaps flags short intervals as rest_gap', () => {
  const blocks: ConnectedTimeBlock[] = [
    {
      id: 'b1',
      date: '2026-11-03',
      startTime: '09:00',
      endTime: '09:45',
      estimatedDurationMinutes: 45,
      linkedEntityType: 'standalone',
      title: 'Sprint 1',
      category: 'deep-work',
      tags: [],
      priority: 'high',
      designation: 'flexible',
      outcome: 'scheduled',
      checklist: [],
      createdAt: 1000,
      updatedAt: 1000
    },
    {
      id: 'b2',
      date: '2026-11-03',
      startTime: '10:00',
      endTime: '10:45',
      estimatedDurationMinutes: 45,
      linkedEntityType: 'standalone',
      title: 'Sprint 2',
      category: 'deep-work',
      tags: [],
      priority: 'high',
      designation: 'flexible',
      outcome: 'scheduled',
      checklist: [],
      createdAt: 1000,
      updatedAt: 1000
    }
  ];

  const gaps = findTimelineGaps(blocks, 9, 11);
  // Between 09:45 and 10:00 is a 15-minute gap
  const restGap = gaps.find(g => g.startTime === '09:45');
  assert.ok(restGap);
  assert.equal(restGap.durationMinutes, 15);
  assert.equal(restGap.gapType, 'rest_gap');
});

test('BQ-009: adjustBlockDuration increments and clamps duration properly', () => {
  const block: ConnectedTimeBlock = {
    id: 'b_test',
    date: '2026-11-03',
    startTime: '10:00',
    endTime: '10:30',
    estimatedDurationMinutes: 30,
    actualDurationMinutes: 30,
    linkedEntityType: 'standalone',
    title: 'Focus Sprint',
    category: 'deep-work',
    tags: [],
    priority: 'medium',
    designation: 'flexible',
    outcome: 'scheduled',
    checklist: [],
    createdAt: 1000,
    updatedAt: 1000
  };

  const increased = adjustBlockDuration(block, 15);
  assert.equal(increased.estimatedDurationMinutes, 45);
  assert.equal(increased.endTime, '10:45');

  const decreased = adjustBlockDuration(block, -20, 15);
  assert.equal(decreased.estimatedDurationMinutes, 15); // clamped at min 15
  assert.equal(decreased.endTime, '10:15');
});

test('BQ-009: findNextFreeSlot returns earliest gap fitting the duration', () => {
  const blocks: ConnectedTimeBlock[] = [
    {
      id: 'b1',
      date: '2026-11-03',
      startTime: '08:00',
      endTime: '08:45',
      estimatedDurationMinutes: 45,
      linkedEntityType: 'standalone',
      title: 'Block 1',
      category: 'deep-work',
      tags: [],
      priority: 'medium',
      designation: 'flexible',
      outcome: 'scheduled',
      checklist: [],
      createdAt: 1000,
      updatedAt: 1000
    },
    {
      id: 'b2',
      date: '2026-11-03',
      startTime: '09:00',
      endTime: '10:00',
      estimatedDurationMinutes: 60,
      linkedEntityType: 'standalone',
      title: 'Block 2',
      category: 'deep-work',
      tags: [],
      priority: 'medium',
      designation: 'flexible',
      outcome: 'scheduled',
      checklist: [],
      createdAt: 1000,
      updatedAt: 1000
    }
  ];

  // Gap 1: 08:45 to 09:00 (15 min) -> cannot fit 30 min
  // Gap 2: 10:00 to 22:00 -> fits 30 min!
  const slot = findNextFreeSlot(blocks, 30, 8, 22);
  assert.ok(slot);
  assert.equal(slot.startTime, '10:00');
  assert.equal(slot.endTime, '10:30');
});

test('BQ-009: getEnergyBadge maps energy tags and categories accurately', () => {
  const highBadge = getEnergyBadge(['energy:high']);
  assert.equal(highBadge.level, 'high');
  assert.equal(highBadge.icon, '⚡');

  const recoveryBadge = getEnergyBadge([], 'recovery');
  assert.equal(recoveryBadge.level, 'recovery');
  assert.equal(recoveryBadge.icon, '🌿');

  const lowBadge = getEnergyBadge(['energy:low']);
  assert.equal(lowBadge.level, 'low');
  assert.equal(lowBadge.icon, '☕');

  const defaultBadge = getEnergyBadge([]);
  assert.equal(defaultBadge.level, 'medium');
  assert.equal(defaultBadge.icon, '🎯');
});
