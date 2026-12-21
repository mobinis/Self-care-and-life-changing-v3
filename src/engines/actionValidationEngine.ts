import type { JournalEntryTypeId, TimeBlockTask, WorkoutExerciseLog } from '../types';
import { calculateEndTime, formatMinutes, parseTimeToMinutes } from './scienceAndSky';

export interface JournalSubmissionInput {
  entryType: JournalEntryTypeId;
  text: string;
  thoughtAuto: string;
  thoughtBalanced: string;
}

export type JournalSubmissionResult =
  | { ok: true; content: string }
  | { ok: false; error: string };

/**
 * Validates journal submissions strictly by entry mode.
 * Fixes W-BUG-04: in `cbt_reframe` mode, never falls back to hidden Daily Note `text`.
 */
export function buildJournalSubmission(input: JournalSubmissionInput): JournalSubmissionResult {
  if (input.entryType === 'cbt_reframe') {
    const auto = input.thoughtAuto.trim();
    const balanced = input.thoughtBalanced.trim();
    if (!auto && !balanced) {
      return { ok: false, error: 'Enter both the unhelpful thought and a balanced perspective.' };
    }
    if (!auto) {
      return { ok: false, error: 'Enter the unhelpful automatic thought first.' };
    }
    if (!balanced) {
      return { ok: false, error: 'Add an evidence-based balanced perspective before saving.' };
    }
    return {
      ok: true,
      content: `Automatic thought: ${auto} | Balanced view: ${balanced}`,
    };
  }

  const trimmed = input.text.trim();
  if (!trimmed) {
    return { ok: false, error: 'Write a quick reflection before saving.' };
  }
  return { ok: true, content: trimmed };
}

export type ReminderTimeResult =
  | { ok: true; time: string }
  | { ok: false; error: string };

const HH_MM_24H_REGEX = /^([01]\d|2[0-3]):([0-5]\d)$/;

/**
 * Strictly validates 24-hour reminder time strings (`HH:mm`).
 */
export function normalizeReminderTime(rawTime: string): ReminderTimeResult {
  const clean = rawTime.trim();
  if (!HH_MM_24H_REGEX.test(clean)) {
    return { ok: false, error: 'Enter a valid 24-hour time (HH:mm).' };
  }
  return { ok: true, time: clean };
}

/**
 * Pure block splitting helper fixing W-BUG-10:
 * - Clears `completed: false` / `status: 'planned'` on BOTH split halves.
 * - Clamps scheduled times within the same calendar date (`<= 23:59`) instead of wrapping past midnight into `00:xx`.
 */
export function splitTimeBlockPure(
  blocks: TimeBlockTask[],
  blockId: string,
  partTwoId: string,
  nowMs: number
): { blocks: TimeBlockTask[]; changed: boolean; error?: string } {
  const blk = blocks.find((b) => b.id === blockId);
  if (!blk) {
    return { blocks, changed: false, error: 'Block not found.' };
  }
  if (blk.estimatedDurationMinutes < 30) {
    return { blocks, changed: false, error: 'Block must be at least 30 minutes to split.' };
  }

  const firstHalf = Math.floor(blk.estimatedDurationMinutes / 2);
  const secondHalf = blk.estimatedDurationMinutes - firstHalf;

  let firstEndTime: string | undefined = blk.plannedEndTime;
  let secondStart = '';
  let secondEndTime: string | undefined;

  if (blk.scheduledTime && HH_MM_24H_REGEX.test(blk.scheduledTime.trim())) {
    const startMins = parseTimeToMinutes(blk.scheduledTime);
    if (startMins + firstHalf >= 1440) {
      firstEndTime = '23:59';
      secondStart = '23:59';
      secondEndTime = '23:59';
    } else {
      firstEndTime = formatMinutes(startMins + firstHalf);
      const secondEndRaw = startMins + firstHalf + secondHalf;
      secondStart = firstEndTime;
      secondEndTime = secondEndRaw >= 1440 ? '23:59' : calculateEndTime(secondStart, secondHalf);
    }
  }

  const updatedFirst: TimeBlockTask = {
    ...blk,
    title: `${blk.title} (Part 1)`,
    estimatedDurationMinutes: firstHalf,
    actualDurationMinutes: firstHalf,
    plannedEndTime: blk.scheduledTime ? firstEndTime : undefined,
    completed: false,
    status: 'planned',
    updatedAt: nowMs,
  };

  const partTwo: TimeBlockTask = {
    ...blk,
    id: partTwoId,
    title: `${blk.title} (Part 2)`,
    estimatedDurationMinutes: secondHalf,
    actualDurationMinutes: secondHalf,
    scheduledTime: secondStart,
    plannedEndTime: secondStart ? secondEndTime : undefined,
    completed: false,
    status: 'planned',
    updatedAt: nowMs,
  };

  return {
    changed: true,
    blocks: blocks.flatMap((b) => (b.id === blockId ? [updatedFirst, partTwo] : [b])),
  };
}

/**
 * Counts only completed workout sets that actually have > 0 reps.
 */
export function countCompletedWorkoutSets(exercises: WorkoutExerciseLog[]): number {
  return exercises.reduce(
    (sum, ex) => sum + ex.sets.filter((st) => st.isCompleted && st.reps > 0).length,
    0
  );
}

let monotonicIdSeq = 0;

/**
 * Generates collision-free monotonic entity IDs even when called multiple times within the same millisecond.
 * Fixes W-BUG-13 (raw Date.now() ID collisions in Web UI).
 */
export function nextMonotonicId(prefix: string, nowMs: number = Date.now()): string {
  const safePrefix = prefix.trim().replace(/[^a-zA-Z0-9_-]/g, '') || 'id';
  monotonicIdSeq += 1;
  return `${safePrefix}_${nowMs}_${monotonicIdSeq}`;
}

export type WebAgentToolDisposition =
  | 'create_time_block'
  | 'add_habit'
  | 'blocked_hard_alarm'
  | 'unsupported';

/**
 * Classifies a queued agent proposal so unsupported tools fail honestly instead of pretending to run.
 * Fixes W-BUG-12.
 */
export function canExecuteWebAgentTool(toolName: string): WebAgentToolDisposition {
  if (toolName === 'create_time_block') return 'create_time_block';
  if (toolName === 'add_habit') return 'add_habit';
  if (toolName === 'modify_hard_alarm') return 'blocked_hard_alarm';
  return 'unsupported';
}

/**
 * Resolves the exact time block created by an AI Hub action for Undo.
 * Never falls back to deleting the last/newest unrelated block in the list.
 * Fixes W-BUG-12.
 */
export function resolveAiUndoBlockTarget(
  blocks: TimeBlockTask[],
  undoTargetId?: string
): { target: TimeBlockTask | null; stale: boolean } {
  const cleanId = typeof undoTargetId === 'string' ? undoTargetId.trim() : '';
  if (!cleanId) return { target: null, stale: true };
  const exact = blocks.find((b) => b.id === cleanId) ?? null;
  return exact ? { target: exact, stale: false } : { target: null, stale: true };
}

