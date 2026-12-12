import type { JournalEntry } from '../types';

export interface MoodCheckinTarget {
  entryId?: string;
  isUpdate: boolean;
}

/**
 * Ensures same-day mood taps update today's single `#mood_checkin` entry
 * instead of spawning duplicate daily mood journal rows.
 */
export function resolveMoodCheckinEntryTarget(
  journalEntries: JournalEntry[],
  todayStr: string
): MoodCheckinTarget {
  const existing = (journalEntries || []).find(
    (entry) => entry.d === todayStr && Array.isArray(entry.g) && entry.g.includes('#mood_checkin')
  );
  if (existing) {
    return { entryId: existing.id, isUpdate: true };
  }
  return { isUpdate: false };
}
