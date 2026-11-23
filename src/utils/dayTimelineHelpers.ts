import { ConnectedTimeBlock, TaskPriority } from '../types/relationships';
import { calculateEndTime, parseTimeMinutes } from './timeBlockingEngine';

export interface TimelineGap {
  startTime: string; // "10:30"
  endTime: string;   // "11:30"
  durationMinutes: number;
  gapType: 'focus_window' | 'rest_gap';
  isPast?: boolean;
}

export interface EnergyBadgeInfo {
  level: 'high' | 'medium' | 'low' | 'recovery';
  label: string;
  icon: string;
  colorClass: string;
  bgClass: string;
  borderClass: string;
}

/**
 * Finds all unscheduled time windows (gaps) between startHour:00 and endHour:00 on a given day.
 */
export function findTimelineGaps(
  blocks: ConnectedTimeBlock[],
  startHour: number = 6,
  endHour: number = 23
): TimelineGap[] {
  const dayStartMins = startHour * 60;
  const dayEndMins = endHour * 60;

  // Filter valid blocks with start and end times, sort chronologically
  const sortedBlocks = [...blocks]
    .filter(b => b.startTime && b.endTime)
    .map(b => {
      const startMins = parseTimeMinutes(b.startTime);
      const endMins = parseTimeMinutes(b.endTime);
      return { ...b, startMins, endMins };
    })
    .sort((a, b) => a.startMins - b.startMins);

  const gaps: TimelineGap[] = [];
  let currentCursor = dayStartMins;

  for (const block of sortedBlocks) {
    if (block.startMins > currentCursor) {
      const gapMins = block.startMins - currentCursor;
      if (gapMins >= 10) { // Only show gaps >= 10 minutes
        const startH = Math.floor(currentCursor / 60);
        const startM = currentCursor % 60;
        const endH = Math.floor(block.startMins / 60);
        const endM = block.startMins % 60;

        const startTimeStr = `${String(startH).padStart(2, '0')}:${String(startM).padStart(2, '0')}`;
        const endTimeStr = `${String(endH).padStart(2, '0')}:${String(endM).padStart(2, '0')}`;

        gaps.push({
          startTime: startTimeStr,
          endTime: endTimeStr,
          durationMinutes: gapMins,
          gapType: gapMins <= 30 ? 'rest_gap' : 'focus_window'
        });
      }
    }
    // Advance cursor to end of this block (handling any overlapping blocks)
    currentCursor = Math.max(currentCursor, block.endMins);
  }

  // Final gap from last block to dayEndMins
  if (currentCursor < dayEndMins) {
    const gapMins = dayEndMins - currentCursor;
    if (gapMins >= 10) {
      const startH = Math.floor(currentCursor / 60);
      const startM = currentCursor % 60;
      const endH = Math.floor(dayEndMins / 60);
      const endM = dayEndMins % 60;

      const startTimeStr = `${String(startH).padStart(2, '0')}:${String(startM).padStart(2, '0')}`;
      const endTimeStr = `${String(endH).padStart(2, '0')}:${String(endM).padStart(2, '0')}`;

      gaps.push({
        startTime: startTimeStr,
        endTime: endTimeStr,
        durationMinutes: gapMins,
        gapType: gapMins <= 30 ? 'rest_gap' : 'focus_window'
      });
    }
  }

  return gaps;
}

/**
 * Adjusts block duration by deltaMinutes, clamped between minMinutes and maxMinutes.
 */
export function adjustBlockDuration(
  block: ConnectedTimeBlock,
  deltaMinutes: number,
  minMinutes: number = 15,
  maxMinutes: number = 360
): ConnectedTimeBlock {
  const currentDuration = block.actualDurationMinutes || block.estimatedDurationMinutes || 30;
  const newDuration = Math.max(minMinutes, Math.min(maxMinutes, currentDuration + deltaMinutes));
  const newEndTime = calculateEndTime(block.startTime, newDuration);

  return {
    ...block,
    estimatedDurationMinutes: newDuration,
    actualDurationMinutes: newDuration,
    endTime: newEndTime,
    updatedAt: Date.now()
  };
}

/**
 * Finds the earliest free gap that can accommodate a requested duration in minutes.
 */
export function findNextFreeSlot(
  blocks: ConnectedTimeBlock[],
  durationMinutes: number,
  startHour: number = 6,
  endHour: number = 23
): { startTime: string; endTime: string } | null {
  const gaps = findTimelineGaps(blocks, startHour, endHour);
  const matchingGap = gaps.find(g => g.durationMinutes >= durationMinutes);

  if (!matchingGap) return null;

  const endTime = calculateEndTime(matchingGap.startTime, durationMinutes);
  return {
    startTime: matchingGap.startTime,
    endTime
  };
}

/**
 * Resolves the energy badge details for a given set of tags or category.
 */
export function getEnergyBadge(tags: string[] = [], category: string = ''): EnergyBadgeInfo {
  const energyTag = tags.find(t => t.startsWith('energy:'));
  const explicitLevel = energyTag ? (energyTag.split(':')[1] as 'high' | 'medium' | 'low' | 'recovery') : null;

  if (explicitLevel === 'high' || (!explicitLevel && (category === 'deep-work' || category === 'workout'))) {
    return {
      level: 'high',
      label: 'High Energy',
      icon: '⚡',
      colorClass: 'text-[var(--ember-text)]',
      bgClass: 'bg-[var(--ember-soft)]',
      borderClass: 'border-[var(--ember)]/30'
    };
  }

  if (explicitLevel === 'recovery' || (!explicitLevel && (category === 'mindfulness' || category === 'recovery' || category === 'buffer'))) {
    return {
      level: 'recovery',
      label: 'Recovery',
      icon: '🌿',
      colorClass: 'text-[var(--ok)]',
      bgClass: 'bg-[var(--surface-sunken)]',
      borderClass: 'border-[var(--ok)]/30'
    };
  }

  if (explicitLevel === 'low' || (!explicitLevel && (category === 'admin' || category === 'shallow-work'))) {
    return {
      level: 'low',
      label: 'Low Energy',
      icon: '☕',
      colorClass: 'text-[var(--cat-mind)]',
      bgClass: 'bg-[var(--surface-sunken)]',
      borderClass: 'border-[var(--cat-mind)]/30'
    };
  }

  return {
    level: 'medium',
    label: 'Moderate Energy',
    icon: '🎯',
    colorClass: 'text-[var(--cat-body)]',
    bgClass: 'bg-[var(--surface-sunken)]',
    borderClass: 'border-[var(--cat-body)]/30'
  };
}
