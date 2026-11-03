import test from 'node:test';
import assert from 'node:assert/strict';
import {
  computeWeekWorkload,
  filterAgendaItems,
  filterBacklogPool
} from '../src/utils/weekAgendaHelpers';
import { TimeBlockTask } from '../src/types';

test('BQ-010: computeWeekWorkload computes daily load, total hours, and flags overloads', () => {
  const weekDates = [
    new Date('2026-11-02T12:00:00Z'), // Mon
    new Date('2026-11-03T12:00:00Z'), // Tue
    new Date('2026-11-04T12:00:00Z'), // Wed
    new Date('2026-11-05T12:00:00Z'), // Thu
    new Date('2026-11-06T12:00:00Z'), // Fri
    new Date('2026-11-07T12:00:00Z'), // Sat
    new Date('2026-11-08T12:00:00Z')  // Sun
  ];

  const tasks: TimeBlockTask[] = [
    // 2 hours on Monday
    {
      id: 't1',
      title: 'Deep Architecture',
      category: 'deep-work',
      estimatedDurationMinutes: 120,
      actualDurationMinutes: 120,
      scheduledTime: '09:00',
      date: '2026-11-02',
      completed: true,
      inTimeline: true
    },
    // 7 hours on Tuesday (overloaded > 360m)
    {
      id: 't2',
      title: 'Full Marathon Study',
      category: 'deep-work',
      estimatedDurationMinutes: 420,
      actualDurationMinutes: 420,
      scheduledTime: '08:00',
      date: '2026-11-03',
      completed: false,
      inTimeline: true
    },
    // Unscheduled backlog task (should NOT count toward workload)
    {
      id: 't3',
      title: 'Backlog Item',
      category: 'admin',
      estimatedDurationMinutes: 60,
      actualDurationMinutes: 60,
      scheduledTime: '',
      date: '2026-11-03',
      completed: false,
      inTimeline: false
    }
  ];

  const workload = computeWeekWorkload(tasks, weekDates);

  assert.equal(workload.days.length, 7);
  assert.equal(workload.days[0].totalHours, 2);
  assert.equal(workload.days[0].completedHours, 2);
  assert.equal(workload.days[0].isOverloaded, false);

  assert.equal(workload.days[1].totalHours, 7);
  assert.equal(workload.days[1].completedHours, 0);
  assert.equal(workload.days[1].isOverloaded, true); // > 6h

  assert.equal(workload.totalWeekHours, 9);
  assert.equal(workload.completedWeekHours, 2);
  assert.equal(workload.overloadedDayCount, 1);
  assert.ok(workload.busiestDay?.includes('Tue'));
});

test('BQ-010: filterAgendaItems filters by status, search query, and sorts chronologically', () => {
  const tasks: TimeBlockTask[] = [
    {
      id: 't1',
      title: 'React 19 Deep Dive',
      category: 'deep-work',
      estimatedDurationMinutes: 60,
      actualDurationMinutes: 60,
      scheduledTime: '14:00',
      date: '2026-11-03',
      completed: false,
      inTimeline: true
    },
    {
      id: 't2',
      title: 'Morning Calisthenics',
      category: 'fitness',
      estimatedDurationMinutes: 45,
      actualDurationMinutes: 45,
      scheduledTime: '07:30',
      date: '2026-11-03',
      completed: true,
      inTimeline: true
    },
    {
      id: 't3',
      title: 'Code Review & PRs',
      category: 'deep-work',
      estimatedDurationMinutes: 30,
      actualDurationMinutes: 30,
      scheduledTime: '09:00',
      date: '2026-11-04',
      completed: false,
      inTimeline: true
    }
  ];

  // All chronological
  const all = filterAgendaItems(tasks, { filter: 'all' });
  assert.equal(all.length, 3);
  assert.equal(all[0].id, 't2'); // 2026-11-03 07:30
  assert.equal(all[1].id, 't1'); // 2026-11-03 14:00
  assert.equal(all[2].id, 't3'); // 2026-11-04 09:00

  // Status: pending
  const pending = filterAgendaItems(tasks, { filter: 'pending' });
  assert.equal(pending.length, 2);
  assert.ok(!pending.some(t => t.completed));

  // Query search
  const searched = filterAgendaItems(tasks, { query: 'calisthenics' });
  assert.equal(searched.length, 1);
  assert.equal(searched[0].id, 't2');
});

test('BQ-010: filterBacklogPool filters unscheduled items by duration and category', () => {
  const tasks: TimeBlockTask[] = [
    {
      id: 'b1',
      title: 'Read System Design Paper',
      category: 'deep-work',
      estimatedDurationMinutes: 30,
      actualDurationMinutes: 30,
      scheduledTime: '',
      date: '2026-11-03',
      completed: false,
      inTimeline: false
    },
    {
      id: 'b2',
      title: 'Inbox Zero Sprint',
      category: 'admin',
      estimatedDurationMinutes: 15,
      actualDurationMinutes: 15,
      scheduledTime: '',
      date: '2026-11-03',
      completed: false,
      inTimeline: false
    },
    {
      id: 't_scheduled',
      title: 'Already Scheduled Task',
      category: 'admin',
      estimatedDurationMinutes: 30,
      actualDurationMinutes: 30,
      scheduledTime: '10:00',
      date: '2026-11-03',
      completed: false,
      inTimeline: true
    }
  ];

  const pool = filterBacklogPool(tasks);
  assert.equal(pool.length, 2);

  // Category filter
  const deepWorkOnly = filterBacklogPool(tasks, { category: 'deep-work' });
  assert.equal(deepWorkOnly.length, 1);
  assert.equal(deepWorkOnly[0].id, 'b1');

  // Max duration filter (<= 20m)
  const quickTasks = filterBacklogPool(tasks, { maxDurationMinutes: 20 });
  assert.equal(quickTasks.length, 1);
  assert.equal(quickTasks[0].id, 'b2');
});
