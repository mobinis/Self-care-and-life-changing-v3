import test from 'node:test';
import assert from 'node:assert/strict';
import type { JournalEntry } from '../src/types';
import { resolveMoodCheckinEntryTarget } from '../src/utils/moodCheckinHelper';

test('BUG-003: second mood selection on the same date updates existing #mood_checkin entry instead of creating duplicates', () => {
  const entries: JournalEntry[] = [
    {
      id: 'jr_today_mood',
      d: '2026-12-12',
      m: 3,
      t: 'Daily mood check-in: Neutral',
      g: ['#mood_checkin'],
    },
    {
      id: 'jr_yesterday_mood',
      d: '2026-12-11',
      m: 4,
      t: 'Daily mood check-in: Steady / Good',
      g: ['#mood_checkin'],
    },
  ];

  const todayTarget = resolveMoodCheckinEntryTarget(entries, '2026-12-12');
  assert.equal(todayTarget.isUpdate, true);
  assert.equal(todayTarget.entryId, 'jr_today_mood');

  const tomorrowTarget = resolveMoodCheckinEntryTarget(entries, '2026-12-13');
  assert.equal(tomorrowTarget.isUpdate, false);
  assert.equal(tomorrowTarget.entryId, undefined);
});
