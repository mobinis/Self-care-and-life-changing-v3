/**
 * BloomQuest Cross-Screen Synchronization Engine (BQ-013)
 * Pure, deterministic functions connecting Today, Growth Lab,
 * Time-Blocking, and Reflect views.
 */

import {
  AppState,
  ConnectedTimeBlock,
  ConnectedTask,
  ConnectedGoal,
  NodeItem,
  RoadmapStep,
  RoadmapGoal,
  UrgeItem
} from '../types';
import { parseTimeMinutes, getTodayStr, calculateEndTime } from './timeBlockingEngine';
import { createProgressEvent } from '../services/relationshipEngine';

export interface TodayFocusSummary {
  todayDate: string;
  activeBlock: ConnectedTimeBlock | null;
  nextUpcomingBlock: ConnectedTimeBlock | null;
  todayBlocks: ConnectedTimeBlock[];
  totalBlocks: number;
  completedBlocks: number;
  completionPercent: number;
  totalHabitsCount: number;
  completedHabitsCount: number;
  habitsPercent: number;
}

export interface DailyAccomplishmentSummary {
  date: string;
  completedBlocks: { title: string; durationMinutes: number; category: string }[];
  completedDomainActions?: { title: string; domainName: string; durationMinutes: number }[];
  activeCycleFocus?: { cycleTitle: string; focusDomains: string[] };
  completedHabits: { title: string; nature: string; emoji: string }[];
  completedSteps: { title: string; goalTitle?: string }[];
  surfedUrges: { trigger: string; durationSeconds: number; outcome: string }[];
  totalXpEarned: number;
  totalCoinsEarned: number;
  formattedJournalSnippet: string;
}

/**
 * Computes live Today focus summary including active time block,
 * next upcoming block, and daily completion metrics.
 */
export function getTodayFocusSummary(
  state: AppState,
  todayDate: string = getTodayStr(),
  currentMinutes?: number
): TodayFocusSummary {
  if (currentMinutes === undefined) {
    const now = new Date();
    currentMinutes = now.getHours() * 60 + now.getMinutes();
  }

  const allBlocks = state.connectedTimeBlocks || [];
  const todayBlocks = allBlocks
    .filter(b => b.date === todayDate)
    .sort((a, b) => parseTimeMinutes(a.startTime) - parseTimeMinutes(b.startTime));

  const isBlockFinished = (b: ConnectedTimeBlock) => Boolean(b.isCompleted || b.outcome === 'completed');

  const totalBlocks = todayBlocks.length;
  const completedBlocks = todayBlocks.filter(isBlockFinished).length;
  const completionPercent = totalBlocks > 0 ? Math.round((completedBlocks / totalBlocks) * 100) : 0;

  // Find active block (current minute falls within [start, end])
  const activeBlock = todayBlocks.find(b => {
    if (isBlockFinished(b)) return false;
    const startM = parseTimeMinutes(b.startTime);
    const endM = parseTimeMinutes(b.endTime);
    return currentMinutes >= startM && currentMinutes < endM;
  }) || null;

  // Find next upcoming block (start time > current minute)
  const nextUpcomingBlock = todayBlocks.find(b => {
    if (isBlockFinished(b)) return false;
    const startM = parseTimeMinutes(b.startTime);
    return startM > currentMinutes;
  }) || null;

  // Habit metrics
  const activeHabits = state.nodes.filter(n => n.p !== '0' && !n.isArchived);
  const completedHabits = activeHabits.filter(h =>
    state.ev.some(e => e.n === h.id && e.d === todayDate && e.c > 0)
  );

  const totalHabitsCount = activeHabits.length;
  const completedHabitsCount = completedHabits.length;
  const habitsPercent = totalHabitsCount > 0 ? Math.round((completedHabitsCount / totalHabitsCount) * 100) : 0;

  return {
    todayDate,
    activeBlock,
    nextUpcomingBlock,
    todayBlocks,
    totalBlocks,
    completedBlocks,
    completionPercent,
    totalHabitsCount,
    completedHabitsCount,
    habitsPercent
  };
}

/**
 * Compiles all daily accomplishments across Time-Blocks, Habits, Roadmap Steps,
 * Urge Surfing, and XP into a clean markdown reflection summary.
 */
export function compileDailyAccomplishments(
  state: AppState,
  dateStr: string = getTodayStr()
): DailyAccomplishmentSummary {
  const isBlockFinished = (b: ConnectedTimeBlock) => Boolean(b.isCompleted || b.outcome === 'completed');

  // 1. Completed Time Blocks
  const finishedBlocks = (state.connectedTimeBlocks || []).filter(
    b => b.date === dateStr && isBlockFinished(b)
  );

  const completedBlocks = finishedBlocks.map(b => ({
    title: b.title,
    durationMinutes: b.durationMinutes ?? b.actualDurationMinutes ?? b.estimatedDurationMinutes ?? 30,
    category: b.category
  }));

  // 1b. Transformation Domain Actions
  const domainsList = state.connectedDomains || [];
  const completedDomainActions = finishedBlocks
    .filter(b => b.linkedEntityType === 'domain' || b.domainId || b.linkedDomainId)
    .map(b => {
      const domId = b.domainId || b.linkedDomainId || b.linkedEntityId;
      const matchedDomain = domainsList.find(d => d.id === domId);
      return {
        title: b.title,
        domainName: matchedDomain ? `${matchedDomain.icon} ${matchedDomain.name}` : 'Transformation Studio',
        durationMinutes: b.durationMinutes ?? b.actualDurationMinutes ?? b.estimatedDurationMinutes ?? 30
      };
    });

  // 1c. Active Transformation Cycle Focus
  const activeCycle = (state.transformationCycles || []).find(c => c.status === 'active');
  let activeCycleFocus: DailyAccomplishmentSummary['activeCycleFocus'];
  if (activeCycle) {
    const focusNames = activeCycle.domainIds
      .map(id => domainsList.find(d => d.id === id)?.name)
      .filter((n): n is string => Boolean(n));
    activeCycleFocus = {
      cycleTitle: `${activeCycle.cycleDuration === 'custom' ? `${activeCycle.customDays || 30}-Day` : `${activeCycle.cycleDuration}-Day`} Sprint`,
      focusDomains: focusNames
    };
  }

  // 2. Completed Habits
  const activeHabits = state.nodes.filter(n => n.p !== '0' && !n.isArchived);
  const completedHabits = activeHabits
    .filter(h => state.ev.some(e => e.n === h.id && e.d === dateStr && e.c > 0))
    .map(h => ({
      title: h.n,
      nature: h.nature || 'habit',
      emoji: h.e || '✨'
    }));

  // 3. Completed Roadmap Steps
  const completedSteps = (state.roadmapSteps || [])
    .filter(s => s.isCompleted)
    .map(s => {
      const parentGoal = (state.roadmapGoals || []).find(g => g.id === s.goalId);
      return {
        title: s.title,
        goalTitle: parentGoal?.title
      };
    });

  // 4. Surfed Urges
  const surfedUrges = (state.urges || [])
    .filter(u => u.d === dateStr && (u.outcomeStatus === 'SURFED' || u.outcomeStatus === 'RESISTED'))
    .map(u => ({
      trigger: u.trigger,
      durationSeconds: u.durationSeconds,
      outcome: u.outcomeStatus
    }));

  // 5. XP & Coins from Today's Events
  const todayEvents = state.ev.filter(e => e.d === dateStr);
  const totalXpEarned = todayEvents.reduce((acc, e) => acc + (e.x || 0), 0);
  const todayProgressEvents = (state.progressEvents || []).filter(pe => pe.date === dateStr);
  const totalCoinsEarned = todayProgressEvents.reduce((acc, pe) => acc + (pe.coinsEarned || 0), 0);

  // Formatted Journal Snippet
  const snippetLines: string[] = [];
  snippetLines.push(`📅 **Daily Accomplishments (${dateStr})**\n`);

  if (activeCycleFocus && activeCycleFocus.focusDomains.length > 0) {
    snippetLines.push(`🌟 **Active Focus Cycle:** ${activeCycleFocus.cycleTitle} (${activeCycleFocus.focusDomains.join(', ')})`);
    snippetLines.push('');
  }

  if (completedDomainActions.length > 0) {
    snippetLines.push(`✨ **Transformation Protocols Completed:**`);
    completedDomainActions.forEach(d => snippetLines.push(`• ${d.title} (${d.durationMinutes}m • ${d.domainName})`));
    snippetLines.push('');
  }

  if (completedBlocks.length > 0) {
    const totalMinutes = completedBlocks.reduce((acc, b) => acc + b.durationMinutes, 0);
    snippetLines.push(`⏱️ **Time Blocks Completed (${totalMinutes}m):**`);
    completedBlocks.forEach(b => snippetLines.push(`• ${b.title} (${b.durationMinutes}m, ${b.category})`));
    snippetLines.push('');
  }

  if (completedHabits.length > 0) {
    snippetLines.push(`🌿 **Habits & Rituals Kept:**`);
    completedHabits.forEach(h => snippetLines.push(`• ${h.emoji} ${h.title} (${h.nature})`));
    snippetLines.push('');
  }

  if (completedSteps.length > 0) {
    snippetLines.push(`🎯 **Roadmap Milestones:**`);
    completedSteps.forEach(s => snippetLines.push(`• ${s.title}${s.goalTitle ? ` [Goal: ${s.goalTitle}]` : ''}`));
    snippetLines.push('');
  }

  if (surfedUrges.length > 0) {
    snippetLines.push(`🌊 **Urges Mindfully Surfed:**`);
    surfedUrges.forEach(u => snippetLines.push(`• ${u.trigger} (${Math.round(u.durationSeconds / 60)}m, ${u.outcome})`));
    snippetLines.push('');
  }

  if (totalXpEarned > 0 || totalCoinsEarned > 0) {
    snippetLines.push(`⭐ **Progression:** +${totalXpEarned} XP earned | +${totalCoinsEarned} Coins`);
  }

  const formattedJournalSnippet = snippetLines.join('\n').trim();

  return {
    date: dateStr,
    completedBlocks,
    completedDomainActions,
    activeCycleFocus,
    completedHabits,
    completedSteps,
    surfedUrges,
    totalXpEarned,
    totalCoinsEarned,
    formattedJournalSnippet
  };
}

/**
 * Handles unified completion across entities and emits canonical progress events.
 */
export function handleCrossEntityCompletion(
  state: AppState,
  entityType: 'task' | 'habit' | 'goal' | 'step',
  entityId: string,
  todayDate: string = getTodayStr()
): {
  updatedState: AppState;
  xpEarned: number;
  coinsEarned: number;
} {
  let xpEarned = 15;
  let coinsEarned = 3;
  let pillar: 'learn' | 'build' | 'body' = 'build';

  let nextBlocks = [...(state.connectedTimeBlocks || [])];
  let nextSteps = [...(state.roadmapSteps || [])];
  let nextGoals = [...(state.roadmapGoals || [])];

  if (entityType === 'task') {
    nextBlocks = nextBlocks.map(b => (b.id === entityId ? { ...b, isCompleted: true, updatedAt: Date.now() } : b));
    xpEarned = 20;
    coinsEarned = 5;
  } else if (entityType === 'step') {
    nextSteps = nextSteps.map(s => (s.id === entityId ? { ...s, isCompleted: true, updatedAt: Date.now() } : s));
    xpEarned = 25;
    coinsEarned = 5;
    pillar = 'learn';
  } else if (entityType === 'goal') {
    nextGoals = nextGoals.map(g => (g.id === entityId ? { ...g, status: 'completed', updatedAt: Date.now() } : g));
    xpEarned = 100;
    coinsEarned = 25;
  } else if (entityType === 'habit') {
    xpEarned = 10;
    coinsEarned = 2;
    pillar = 'body';
  }

  const progressEvent = createProgressEvent({
    sourceEntityType: entityType,
    sourceEntityId: entityId,
    pillar,
    xpEarned,
    coinsEarned,
    dateStr: todayDate,
    metadata: { crossScreenSync: true }
  });

  const updatedState: AppState = {
    ...state,
    connectedTimeBlocks: nextBlocks,
    roadmapSteps: nextSteps,
    roadmapGoals: nextGoals,
    progressEvents: [...(state.progressEvents || []), progressEvent],
    coins: state.coins + coinsEarned
  };

  return {
    updatedState,
    xpEarned,
    coinsEarned
  };
}
