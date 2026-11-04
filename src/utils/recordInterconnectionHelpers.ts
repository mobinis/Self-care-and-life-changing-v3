/**
 * BloomQuest Record Interconnection Helper Engine (BQ-012)
 * Pure, deterministic utilities to connect skills, habits, books,
 * video masterclasses, active recall, and roadmap steps directly
 * into scheduled time blocks and focus sprints.
 */

import {
  NodeItem,
  BookResourceItem,
  VideoResourceItem,
  RoadmapStep,
  RoadmapGoal,
  StudyTopic,
  LearnItem,
  TimeBlockTask,
  ConnectedTimeBlock,
  AppState
} from '../types';
import { calculateEndTime, getTodayStr } from './timeBlockingEngine';
import { createProgressEvent } from '../services/relationshipEngine';

export interface InterconnectedSchedulePrefill {
  title: string;
  category: string;
  duration: number;
  date: string;
  startTime?: string;
  notes: string;
  sourceType: 'skill' | 'habit' | 'book' | 'video' | 'roadmap_step' | 'active_recall';
  sourceId: string;
  linkedSkillId?: string;
  linkedGoalId?: string;
  linkedDomainId?: string;
}

/**
 * Parses duration strings like "45m", "1h 15m", "30 min" into minutes.
 */
export function parseDurationLabelToMinutes(label?: string, fallback: number = 30): number {
  if (!label) return fallback;
  const cleaned = label.toLowerCase().trim();
  
  // Hours and minutes format: "1h 30m"
  const hrMatch = cleaned.match(/(\d+)\s*(?:h|hr|hour|hours)/);
  const minMatch = cleaned.match(/(\d+)\s*(?:m|min|minute|minutes)/);
  
  let total = 0;
  if (hrMatch) total += parseInt(hrMatch[1], 10) * 60;
  if (minMatch) total += parseInt(minMatch[1], 10);
  
  if (total > 0) return total;

  // Pure digits: "45"
  const pureDigits = parseInt(cleaned, 10);
  return !isNaN(pureDigits) && pureDigits > 0 ? pureDigits : fallback;
}

/**
 * Creates schedule prefill from a Skill or Habit NodeItem.
 */
export function createSchedulePrefillFromSkill(
  node: NodeItem,
  targetDate?: string,
  targetStartTime?: string
): InterconnectedSchedulePrefill {
  const isHabit = node.nature === 'habit' || node.k === 'check';
  const prefix = isHabit ? '🌿 Habit:' : '⚡ Skill:';
  
  let duration = 25;
  if (node.importance === 'critical') duration = 45;
  else if (node.importance === 'high') duration = 30;
  else if (node.importance === 'medium') duration = 25;
  else if (node.importance === 'low') duration = 15;

  let category = 'deep-work';
  if (node.p === 'vitality' || node.p === 'body') category = 'fitness';
  else if (node.p === 'mindfulness') category = 'mindfulness';
  else if (isHabit) category = 'habits';

  const notesParts: string[] = [];
  if (node.ifThenAnchor) notesParts.push(`Anchor: ${node.ifThenAnchor}`);
  if (node.routineTime) notesParts.push(`Preferred Routine: ${node.routineTime}`);
  if (node.note) notesParts.push(`Note: ${node.note}`);

  return {
    title: `${prefix} ${node.n}`,
    category,
    duration,
    date: targetDate || getTodayStr(),
    startTime: targetStartTime || '09:00',
    notes: notesParts.join(' | ') || `Practicing ${node.n}`,
    sourceType: isHabit ? 'habit' : 'skill',
    sourceId: node.id,
    linkedSkillId: node.id
  };
}

/**
 * Creates schedule prefill from a Book Guide or Chapter.
 */
export function createSchedulePrefillFromBook(
  book: BookResourceItem,
  chapterTitle?: string,
  targetDate?: string,
  targetStartTime?: string
): InterconnectedSchedulePrefill {
  const title = chapterTitle
    ? `📖 Read: ${book.title} — ${chapterTitle}`
    : `📖 Read: ${book.title}`;

  return {
    title,
    category: 'learning',
    duration: 30,
    date: targetDate || getTodayStr(),
    startTime: targetStartTime || '19:30',
    notes: `Author: ${book.author} | Key Takeaways & Applied Practice`,
    sourceType: 'book',
    sourceId: book.id,
    linkedDomainId: book.linkedDomainId,
    linkedSkillId: book.linkedSkillId
  };
}

/**
 * Creates schedule prefill from a Video Masterclass.
 */
export function createSchedulePrefillFromVideo(
  video: VideoResourceItem,
  targetDate?: string,
  targetStartTime?: string
): InterconnectedSchedulePrefill {
  const parsedDur = parseDurationLabelToMinutes(video.durationLabel, 25);
  const instructor = video.instructor ? `Instructor: ${video.instructor} | ` : '';

  return {
    title: `🎥 Masterclass: ${video.title}`,
    category: 'learning',
    duration: parsedDur,
    date: targetDate || getTodayStr(),
    startTime: targetStartTime || '14:00',
    notes: `${instructor}${video.description || video.category}`,
    sourceType: 'video',
    sourceId: video.id,
    linkedDomainId: video.linkedDomainId,
    linkedSkillId: video.linkedSkillId
  };
}

/**
 * Creates schedule prefill from a Roadmap Step & Goal.
 */
export function createSchedulePrefillFromRoadmapStep(
  step: RoadmapStep,
  goal?: RoadmapGoal | null,
  targetDate?: string,
  targetStartTime?: string
): InterconnectedSchedulePrefill {
  const dur = step.durationMinutes || (goal?.estimatedDurationMinutes ?? 45);
  const goalTitle = goal ? ` [Goal: ${goal.title}]` : '';

  return {
    title: `🎯 Step: ${step.title}${goalTitle}`,
    category: 'deep-work',
    duration: Math.max(15, dur),
    date: targetDate || step.plannedDate || getTodayStr(),
    startTime: targetStartTime || step.sessionTime || '10:00',
    notes: step.notes || (goal ? `Working on roadmap milestone: ${goal.title}` : 'Roadmap step execution'),
    sourceType: 'roadmap_step',
    sourceId: step.id,
    linkedGoalId: goal?.id || step.goalId,
    linkedSkillId: goal?.linkedSkillId || undefined
  };
}

/**
 * Creates schedule prefill from an Active Recall Study Topic.
 */
export function createSchedulePrefillFromStudyTopic(
  topic: StudyTopic,
  targetDate?: string,
  targetStartTime?: string
): InterconnectedSchedulePrefill {
  return {
    title: `🧠 Recall: ${topic.n}`,
    category: 'learning',
    duration: 20,
    date: targetDate || getTodayStr(),
    startTime: targetStartTime || '08:30',
    notes: `Spaced Repetition Phase ${topic.ph} | Review Step ${topic.s}`,
    sourceType: 'active_recall',
    sourceId: topic.id
  };
}

/**
 * Creates schedule prefill from a Mental Model / Active Recall Learn Item.
 */
export function createSchedulePrefillFromLearnItem(
  item: LearnItem,
  targetDate?: string,
  targetStartTime?: string
): InterconnectedSchedulePrefill {
  return {
    title: `🧠 Recall: ${item.title}`,
    category: 'learning',
    duration: 25,
    date: targetDate || getTodayStr(),
    startTime: targetStartTime || '08:30',
    notes: `${item.summary} | Feynman teach-back session`,
    sourceType: 'active_recall',
    sourceId: item.id
  };
}

/**
 * Injects a prefilled schedule item directly into the AppState's connectedTimeBlocks
 * and emits a cross-entity relationship event, guaranteeing offline persistence.
 */
export function injectPrefilledBlockIntoState(
  state: AppState,
  prefill: InterconnectedSchedulePrefill
): {
  updatedState: AppState;
  createdBlock: ConnectedTimeBlock;
  createdTask: TimeBlockTask;
} {
  const blockId = `tb_${Date.now()}_${Math.random().toString(36).substring(2, 7)}`;
  const startTime = prefill.startTime || '09:00';
  const endTime = calculateEndTime(startTime, prefill.duration);

  const createdBlock: ConnectedTimeBlock = {
    id: blockId,
    title: prefill.title,
    date: prefill.date,
    startTime,
    endTime,
    estimatedDurationMinutes: prefill.duration,
    actualDurationMinutes: prefill.duration,
    category: prefill.category,
    linkedEntityType: prefill.sourceType === 'habit' ? 'habit' : prefill.sourceType === 'skill' ? 'skill' : 'task',
    linkedEntityId: prefill.sourceId,
    linkedSkillId: prefill.linkedSkillId,
    linkedGoalId: prefill.linkedGoalId,
    linkedDomainId: prefill.linkedDomainId,
    domainId: prefill.linkedDomainId,
    tags: [],
    priority: 'medium',
    designation: 'flexible',
    outcome: 'scheduled',
    checklist: [],
    notes: prefill.notes,
    createdAt: Date.now(),
    updatedAt: Date.now()
  };

  const createdTask: TimeBlockTask = {
    id: blockId,
    title: prefill.title,
    category: prefill.category,
    completed: false,
    inTimeline: true,
    scheduledTime: startTime,
    date: prefill.date,
    actualDurationMinutes: prefill.duration,
    estimatedDurationMinutes: prefill.duration,
    notes: prefill.notes
  };

  const existingBlocks = state.connectedTimeBlocks || [];
  const nextBlocks = [...existingBlocks, createdBlock];

  // Record a relationship progress event
  const progressEvent = createProgressEvent({
    sourceEntityType: prefill.sourceType === 'habit' ? 'habit' : prefill.sourceType === 'skill' ? 'skill' : 'task',
    sourceEntityId: prefill.sourceId,
    pillar: prefill.category === 'fitness' ? 'body' : prefill.category === 'deep-work' ? 'build' : 'learn',
    xpEarned: 10,
    coinsEarned: 2,
    dateStr: prefill.date,
    metadata: {
      timeBlockId: blockId,
      title: prefill.title,
      duration: prefill.duration
    }
  });

  const updatedState: AppState = {
    ...state,
    connectedTimeBlocks: nextBlocks,
    progressEvents: [...(state.progressEvents || []), progressEvent]
  };

  return {
    updatedState,
    createdBlock,
    createdTask
  };
}
