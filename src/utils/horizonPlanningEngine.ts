import { AdvanceReminderOffset, AdvanceOffsetUnit } from '../types';

/**
 * Parses a local YYYY-MM-DD date string and optional HH:mm time string into a Date
 * WITHOUT UTC midnight drift.
 */
export function parseLocalDateTime(dateStr: string, timeStr: string = '09:00'): Date {
  const [y, m, d] = (dateStr || '').split('-').map(Number);
  const [hh, mm] = (timeStr || '09:00').split(':').map(Number);
  const date = new Date();
  if (Number.isFinite(y) && Number.isFinite(m) && Number.isFinite(d) && y > 1970 && m >= 1 && m <= 12 && d >= 1 && d <= 31) {
    date.setFullYear(y, m - 1, d);
  }
  date.setHours(Number.isFinite(hh) ? hh : 9, Number.isFinite(mm) ? mm : 0, 0, 0);
  return date;
}

/**
 * Formats a Date into local YYYY-MM-DD (avoids UTC shift from Date.toISOString()).
 */
export function formatLocalDateStr(date: Date = new Date()): string {
  const y = date.getFullYear();
  const m = String(date.getMonth() + 1).padStart(2, '0');
  const d = String(date.getDate()).padStart(2, '0');
  return `${y}-${m}-${d}`;
}

/**
 * Calculates the exact epoch timestamp for an advance reminder offset based on an event start timestamp.
 * Safely clamps month-end dates (e.g., March 31 - 1 month -> Feb 28/29 instead of spilling to March 3).
 */
export function calculateAdvanceReminderTimestamp(
  targetEpochMs: number,
  offsetValue: number,
  offsetUnit: AdvanceOffsetUnit
): number {
  const reminderDate = new Date(targetEpochMs);

  switch (offsetUnit) {
    case 'months': {
      const originalDay = reminderDate.getDate();
      reminderDate.setDate(1);
      reminderDate.setMonth(reminderDate.getMonth() - offsetValue);
      const daysInTargetMonth = new Date(
        reminderDate.getFullYear(),
        reminderDate.getMonth() + 1,
        0
      ).getDate();
      reminderDate.setDate(Math.min(originalDay, daysInTargetMonth));
      break;
    }
    case 'weeks':
      reminderDate.setDate(reminderDate.getDate() - offsetValue * 7);
      break;
    case 'days':
      reminderDate.setDate(reminderDate.getDate() - offsetValue);
      break;
    case 'hours':
      reminderDate.setHours(reminderDate.getHours() - offsetValue);
      break;
  }

  return reminderDate.getTime();
}

/**
 * Returns a human-friendly string for the offset (e.g., "1 month before", "3 days before")
 */
export function formatOffsetLabel(offsetValue: number, offsetUnit: AdvanceOffsetUnit): string {
  const unitSingular = offsetUnit.replace(/s$/, '');
  const unitText = offsetValue === 1 ? unitSingular : offsetUnit;
  return `${offsetValue} ${unitText} before`;
}

/**
 * Default standard multi-tiered advance reminders for long-term / horizon events
 */
export function createDefaultAdvanceOffsets(): AdvanceReminderOffset[] {
  return [
    {
      id: 'adv_1m',
      offsetUnit: 'months',
      offsetValue: 1,
      enabled: false,
      intensity: 'normal'
    },
    {
      id: 'adv_1w',
      offsetUnit: 'weeks',
      offsetValue: 1,
      enabled: true,
      intensity: 'normal'
    },
    {
      id: 'adv_3d',
      offsetUnit: 'days',
      offsetValue: 3,
      enabled: true,
      intensity: 'normal'
    },
    {
      id: 'adv_1d',
      offsetUnit: 'days',
      offsetValue: 1,
      enabled: true,
      intensity: 'hard'
    },
    {
      id: 'adv_2h',
      offsetUnit: 'hours',
      offsetValue: 2,
      enabled: true,
      intensity: 'hard'
    }
  ];
}

export interface WoopSummaryResult {
  isComplete: boolean;
  ifThenStatement: string | null;
  outcomeText: string | null;
}

/**
 * Formats optional WOOP (Wish, Outcome, Obstacle, Plan — Oettingen, 2014)
 * into a concise non-prescriptive implementation intention string.
 */
export function buildWoopImplementationIntention(input: {
  woopOutcome?: string;
  woopObstacle?: string;
  woopPlan?: string;
}): WoopSummaryResult {
  const outcome = (input.woopOutcome || '').trim();
  const obstacle = (input.woopObstacle || '').trim();
  const plan = (input.woopPlan || '').trim();

  const ifThenStatement =
    obstacle && plan ? `If "${obstacle}", then I will "${plan}".` : null;

  return {
    isComplete: Boolean(outcome && obstacle && plan),
    ifThenStatement,
    outcomeText: outcome || null,
  };
}

