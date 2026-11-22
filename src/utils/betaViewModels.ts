import type {
  AppState,
  NodeItem,
  TimeBlockTask,
  LearnItem,
  LearnedItem,
} from '../types';
import type {
  LifeSystem,
  SystemConditionMode,
  SystemLevel,
} from '../types/systems';
import { DateUtils } from './dateUtils';
import {
  calculateEndTime,
  loadTimeBlockingState,
  parseTimeMinutes,
  sortTimeBlockTasksChronologically,
} from './timeBlockingEngine';
import {
  computeAllSystemSummaries,
  getEffectivePracticeForAction,
  selectActionForCondition,
  selectTodaysSystemWithPausedFallback,
  type ConditionActionPlan,
  type SystemStatusSummary,
} from './systemSelectors';
import { getDueLearnedItems } from './spacedRepetitionEngine';

export type BetaBlockStatus = 'planned' | 'inProgress' | 'done' | 'moved' | 'skipped' | 'paused';
export type BetaBlockPrimaryAction = 'start' | 'continue' | 'complete' | 'recover' | 'review';

export interface TimeBlockViewModel {
  block: TimeBlockTask;
  startMinute: number;
  endMinute: number;
  durationMinutes: number;
  status: BetaBlockStatus;
  isCurrent: boolean;
  isNext: boolean;
  isLate: boolean;
  linkedLabel?: string;
  linkedReminderLabel?: string;
  primaryAction: BetaBlockPrimaryAction;
}

export interface AgendaBufferSlot {
  id: string;
  startTime: string;
  endTime: string;
  startMinute: number;
  endMinute: number;
  durationMinutes: number;
}

export interface TimeBlockAgendaViewModel {
  localDate: string;
  items: TimeBlockViewModel[];
  currentOrNext: TimeBlockViewModel | null;
  lateBlocks: TimeBlockViewModel[];
  backlogItems: TimeBlockTask[];
  buffers: AgendaBufferSlot[];
  completedCount: number;
  totalCount: number;
  plannedMinutes: number;
}

export function resolveTimeBlockStatus(task: TimeBlockTask): BetaBlockStatus {
  if (task.status) return task.status;
  if (task.completed || task.outcome === 'completed') return 'done';
  if (task.outcome === 'skipped') return 'skipped';
  if (task.outcome === 'postponed' || task.outcome === 'rescheduled') return 'moved';
  if (task.outcome === 'blocked' || task.outcome === 'interrupted') return 'paused';
  if (task.actualStartTime && !task.completed) return 'inProgress';
  return 'planned';
}

function resolveReadOnlyLinkedLabels(
  task: TimeBlockTask,
  state: AppState
): { linkedLabel?: string; linkedReminderLabel?: string } {
  let linkedLabel: string | undefined;
  let linkedReminderLabel: string | undefined;

  if (task.linkedSystemId) {
    const sys = (state.systems || []).find(s => s.id === task.linkedSystemId);
    if (sys) linkedLabel = `System: ${sys.name}`;
  }
  if (!linkedLabel && task.linkedEntityId) {
    const node = (state.nodes || []).find(n => n.id === task.linkedEntityId);
    if (node) {
      linkedLabel = `Practice: ${node.n}`;
    } else {
      const sys = (state.systems || []).find(s => s.id === task.linkedEntityId);
      if (sys) linkedLabel = `System: ${sys.name}`;
      else {
        const goal = (state.connectedGoals || []).find(g => g.id === task.linkedEntityId);
        if (goal) linkedLabel = `Goal: ${goal.title}`;
      }
    }
  }

  if (task.linkedReminderId) {
    const alertHit = (state.rm || []).find(a => a.id === task.linkedReminderId);
    if (alertHit) {
      linkedReminderLabel = `${alertHit.n}${alertHit.tm ? ` (${alertHit.tm})` : ''}`;
    } else {
      const advHit = (state.advancedReminders || []).find(r => r.id === task.linkedReminderId);
      if (advHit) {
        const d = new Date(advHit.scheduledTime);
        const hhmm = `${String(d.getHours()).padStart(2, '0')}:${String(d.getMinutes()).padStart(2, '0')}`;
        linkedReminderLabel = `${advHit.title} (${hhmm})`;
      } else {
        const multiHit = (state.multiDayAlarms || []).find(m => m.id === task.linkedReminderId);
        if (multiHit) {
          linkedReminderLabel = `${multiHit.label}${multiHit.times?.[0] ? ` (${multiHit.times[0]})` : ''}`;
        }
      }
    }
  }

  return { linkedLabel, linkedReminderLabel };
}

/**
 * Pure chronological selector for a single local calendar date's Time Blocking Agenda.
 * Never mutates AppState, never generates fake blocks, never alters reminders.
 */
export function buildTimeBlockAgendaViewModel(
  state: AppState,
  localDateStr: string = DateUtils.todayStr(),
  nowMinutes?: number
): TimeBlockAgendaViewModel {
  const tbState = loadTimeBlockingState(state);
  const allTasks = tbState.tasks || [];
  const todayStr = DateUtils.todayStr();
  const isToday = localDateStr === todayStr;

  const effectiveNowMinutes =
    typeof nowMinutes === 'number'
      ? nowMinutes
      : (() => {
          const d = new Date();
          return d.getHours() * 60 + d.getMinutes();
        })();

  const dayScheduled = sortTimeBlockTasksChronologically(
    allTasks.filter(t => t.date === localDateStr && t.inTimeline && t.scheduledTime)
  );
  const backlogItems = allTasks.filter(t => t.date === localDateStr && (!t.inTimeline || !t.scheduledTime));

  let foundNext = false;
  const preliminary = dayScheduled.map(block => {
    const startMinute = parseTimeMinutes(block.scheduledTime);
    const durationMinutes = Math.max(5, block.actualDurationMinutes || block.estimatedDurationMinutes || 30);
    const endMinute = block.plannedEndTime
      ? parseTimeMinutes(block.plannedEndTime)
      : startMinute + durationMinutes;
    const status = resolveTimeBlockStatus(block);
    const isTerminal = status === 'done' || status === 'skipped' || status === 'moved';
    const isCurrent =
      isToday &&
      !isTerminal &&
      status !== 'paused' &&
      effectiveNowMinutes >= startMinute &&
      effectiveNowMinutes < Math.max(startMinute + 5, endMinute);
    const isLate =
      isToday &&
      !isTerminal &&
      status !== 'paused' &&
      status !== 'inProgress' &&
      effectiveNowMinutes >= Math.max(startMinute + 5, endMinute);

    let isNext = false;
    if (isToday && !isCurrent && !isLate && !isTerminal && status !== 'paused' && startMinute >= effectiveNowMinutes && !foundNext) {
      isNext = true;
      foundNext = true;
    } else if (!isToday && !isTerminal && !foundNext) {
      isNext = true;
      foundNext = true;
    }

    let primaryAction: BetaBlockPrimaryAction = 'start';
    if (status === 'done' || status === 'skipped' || status === 'moved') {
      primaryAction = 'review';
    } else if (status === 'inProgress' || isCurrent) {
      primaryAction = 'continue';
    } else if (isLate || status === 'paused') {
      primaryAction = 'recover';
    } else if (block.checkInStatus === 'pending' && isLate) {
      primaryAction = 'complete';
    }

    const { linkedLabel, linkedReminderLabel } = resolveReadOnlyLinkedLabels(block, state);

    return {
      block,
      startMinute,
      endMinute: Math.max(startMinute + 5, endMinute),
      durationMinutes,
      status,
      isCurrent,
      isNext,
      isLate,
      linkedLabel,
      linkedReminderLabel,
      primaryAction,
    } satisfies TimeBlockViewModel;
  });

  // Fallback next item when nothing upcoming later today
  const currentOrNext =
    preliminary.find(item => item.isCurrent) ||
    preliminary.find(item => item.isNext) ||
    preliminary.find(item => item.status === 'planned' || item.status === 'inProgress') ||
    preliminary[0] ||
    null;

  const lateBlocks = preliminary.filter(item => item.isLate || item.status === 'paused');

  // Detect open buffers (>= 15m) between chronological blocks
  const buffers: AgendaBufferSlot[] = [];
  for (let i = 0; i < preliminary.length - 1; i++) {
    const cur = preliminary[i];
    const nxt = preliminary[i + 1];
    const gap = nxt.startMinute - cur.endMinute;
    if (gap >= 15) {
      const startH = String(Math.floor(cur.endMinute / 60) % 24).padStart(2, '0');
      const startM = String(cur.endMinute % 60).padStart(2, '0');
      const endH = String(Math.floor(nxt.startMinute / 60) % 24).padStart(2, '0');
      const endM = String(nxt.startMinute % 60).padStart(2, '0');
      buffers.push({
        id: `buffer_${cur.block.id}_${nxt.block.id}`,
        startTime: `${startH}:${startM}`,
        endTime: `${endH}:${endM}`,
        startMinute: cur.endMinute,
        endMinute: nxt.startMinute,
        durationMinutes: gap,
      });
    }
  }

  const completedCount = preliminary.filter(i => i.status === 'done').length;
  const plannedMinutes = preliminary.reduce((sum, i) => sum + i.durationMinutes, 0);

  return {
    localDate: localDateStr,
    items: preliminary,
    currentOrNext,
    lateBlocks,
    backlogItems,
    buffers,
    completedCount,
    totalCount: preliminary.length,
    plannedMinutes,
  };
}

export type MissedBlockDecision = 'later' | 'tomorrow' | 'recover' | 'skip' | 'pause';

/**
 * Pure non-cascading update for handling a missed or interrupted time block.
 * Never shifts other blocks automatically and never deletes completion history.
 */
export function applyMissedBlockDecision(
  tasks: TimeBlockTask[],
  blockId: string,
  decision: MissedBlockDecision,
  options: {
    newStartTime?: string;
    todayStr?: string;
    tomorrowStr?: string;
    note?: string;
  } = {}
): TimeBlockTask[] {
  const todayStr = options.todayStr || DateUtils.todayStr();
  const tomorrowStr = options.tomorrowStr || DateUtils.addDays(todayStr, 1);
  const nowIso = new Date().toISOString();

  return tasks.map(t => {
    if (t.id !== blockId) return t; // Strictly non-cascading!
    const duration = Math.max(5, t.estimatedDurationMinutes || 30);

    switch (decision) {
      case 'later': {
        const nextStart = options.newStartTime || t.scheduledTime || '16:00';
        const nextEnd = calculateEndTime(nextStart, duration);
        return {
          ...t,
          date: todayStr,
          scheduledTime: nextStart,
          plannedEndTime: nextEnd,
          inTimeline: true,
          status: 'planned',
          outcome: 'rescheduled',
          contextReason: options.note || t.contextReason || 'Moved later today',
          updatedAt: nowIso,
        };
      }
      case 'tomorrow': {
        const nextStart = options.newStartTime || t.scheduledTime || '09:00';
        const nextEnd = calculateEndTime(nextStart, duration);
        return {
          ...t,
          date: tomorrowStr,
          scheduledTime: nextStart,
          plannedEndTime: nextEnd,
          inTimeline: true,
          status: 'planned',
          outcome: 'postponed',
          contextReason: options.note || t.contextReason || 'Moved to tomorrow',
          updatedAt: nowIso,
        };
      }
      case 'recover': {
        const reducedMinutes = Math.min(15, duration);
        const start = options.newStartTime || t.scheduledTime || '09:00';
        return {
          ...t,
          estimatedDurationMinutes: reducedMinutes,
          actualDurationMinutes: reducedMinutes,
          scheduledTime: start,
          plannedEndTime: calculateEndTime(start, reducedMinutes),
          status: 'inProgress',
          outcome: 'partly_done',
          contextReason: options.note || 'Switched to minimum recovery step',
          updatedAt: nowIso,
        };
      }
      case 'skip':
        return {
          ...t,
          status: 'skipped',
          outcome: 'skipped',
          contextReason: options.note || 'Skipped intentionally; history preserved',
          updatedAt: nowIso,
        };
      case 'pause':
        return {
          ...t,
          status: 'paused',
          outcome: 'blocked',
          contextReason: options.note || 'Paused for illness or emergency',
          updatedAt: nowIso,
        };
      default:
        return t;
    }
  });
}

// =========================================================================
// PURE MIND MAP TREE SELECTORS & STRUCTURAL TRANSFORMATIONS
// =========================================================================

export interface MindMapTreeNode {
  node: NodeItem;
  depth: number;
  descendantCount: number;
  childCount: number;
  isMatched: boolean;
  children: MindMapTreeNode[];
}

export function countNodeDescendants(nodes: NodeItem[], rootId: string): number {
  const childrenByParent = new Map<string, NodeItem[]>();
  for (const n of nodes) {
    if (n.isArchived) continue;
    const list = childrenByParent.get(n.p) || [];
    list.push(n);
    childrenByParent.set(n.p, list);
  }

  let count = 0;
  const visited = new Set<string>([rootId]);
  const stack = [...(childrenByParent.get(rootId) || [])];
  while (stack.length > 0) {
    const cur = stack.pop()!;
    if (visited.has(cur.id)) continue;
    visited.add(cur.id);
    count++;
    const kids = childrenByParent.get(cur.id);
    if (kids) stack.push(...kids);
  }
  return count;
}

export function findMatchingNodeIds(nodes: NodeItem[], query: string): string[] {
  const q = query.trim().toLowerCase();
  if (!q) return [];
  return nodes
    .filter(
      n =>
        !n.isArchived &&
        (n.n.toLowerCase().includes(q) ||
          (n.note && n.note.toLowerCase().includes(q)) ||
          (n.whyLearn && n.whyLearn.toLowerCase().includes(q)))
    )
    .map(n => n.id);
}

export function collectAncestorIds(nodes: NodeItem[], targetId: string): Set<string> {
  const byId = new Map<string, NodeItem>();
  for (const n of nodes) byId.set(n.id, n);

  const ancestors = new Set<string>();
  let cur = byId.get(targetId);
  let guard = 0;
  while (cur && cur.p !== '0' && guard < 100) {
    ancestors.add(cur.p);
    cur = byId.get(cur.p);
    guard++;
  }
  return ancestors;
}

export function buildMindMapTree(
  nodes: NodeItem[],
  options: {
    searchQuery?: string;
    rootPillarId?: string;
  } = {}
): MindMapTreeNode[] {
  const activeNodes = nodes.filter(n => !n.isArchived);
  const query = (options.searchQuery || '').trim().toLowerCase();
  const matchedIds = new Set(query ? findMatchingNodeIds(activeNodes, query) : []);

  // Collect ancestors of matched nodes so filtered view keeps tree context
  const visibleBranchIds = new Set<string>();
  if (query) {
    for (const id of matchedIds) {
      visibleBranchIds.add(id);
      for (const anc of collectAncestorIds(activeNodes, id)) {
        visibleBranchIds.add(anc);
      }
    }
  }

  const childrenMap = new Map<string, NodeItem[]>();
  activeNodes.forEach(n => {
    const arr = childrenMap.get(n.p) || [];
    arr.push(n);
    childrenMap.set(n.p, arr);
  });

  // Sort deterministically by explicit `order`, keeping unassigned pillars last
  for (const [parentId, list] of childrenMap.entries()) {
    list.sort((a, b) => {
      if (parentId === '0') {
        if (a.id === 'unassigned') return 1;
        if (b.id === 'unassigned') return -1;
      }
      const orderDiff = (a.order ?? Number.MAX_SAFE_INTEGER) - (b.order ?? Number.MAX_SAFE_INTEGER);
      if (orderDiff !== 0) return orderDiff;
      return a.n.localeCompare(b.n);
    });
  }

  const buildBranch = (node: NodeItem, depth: number, visited: Set<string>): MindMapTreeNode => {
    visited.add(node.id);
    const rawKids = (childrenMap.get(node.id) || []).filter(k => !visited.has(k.id));
    const filteredKids = query
      ? rawKids.filter(k => visibleBranchIds.has(k.id) || matchedIds.has(node.id))
      : rawKids;

    const children = filteredKids.map(k => buildBranch(k, depth + 1, new Set(visited)));
    const descendantCount = children.reduce((sum, c) => sum + 1 + c.descendantCount, 0);

    return {
      node,
      depth,
      descendantCount,
      childCount: rawKids.length,
      isMatched: matchedIds.has(node.id),
      children,
    };
  };

  let roots = childrenMap.get('0') || [];
  if (options.rootPillarId && options.rootPillarId !== 'all') {
    roots = roots.filter(r => r.id === options.rootPillarId);
  }
  if (query) {
    roots = roots.filter(r => visibleBranchIds.has(r.id) || matchedIds.has(r.id));
  }

  return roots.map(r => buildBranch(r, 0, new Set()));
}

export function reorderSiblingNode(
  nodes: NodeItem[],
  nodeId: string,
  direction: 'up' | 'down'
): NodeItem[] {
  const target = nodes.find(n => n.id === nodeId);
  if (!target) return nodes;

  const siblings = nodes
    .filter(n => n.p === target.p && !n.isArchived)
    .sort((a, b) => {
      const diff = (a.order ?? 0) - (b.order ?? 0);
      return diff !== 0 ? diff : a.n.localeCompare(b.n);
    });

  const idx = siblings.findIndex(s => s.id === nodeId);
  if (idx === -1) return nodes;
  const swapIdx = direction === 'up' ? idx - 1 : idx + 1;
  if (swapIdx < 0 || swapIdx >= siblings.length) return nodes;

  const reordered = [...siblings];
  const [moved] = reordered.splice(idx, 1);
  reordered.splice(swapIdx, 0, moved);

  const newOrderMap = new Map<string, number>();
  reordered.forEach((n, index) => newOrderMap.set(n.id, index + 1));

  return nodes.map(n =>
    newOrderMap.has(n.id) ? { ...n, order: newOrderMap.get(n.id) } : n
  );
}

// =========================================================================
// PURE 3-LAYER TODAY COMMAND CENTER SELECTOR
// =========================================================================

export type TodayScreenStateMode =
  | 'calm_start'
  | 'active'
  | 'low_energy'
  | 'bad_mood'
  | 'time_pressure'
  | 'missed_plan'
  | 'illness_emergency'
  | 'empty';

export interface TodayDueRecallRef {
  id: string;
  title: string;
  source: 'learnStack' | 'learnedItems';
  prompt?: string;
  referenceAnswer?: string;
}

export interface TodayReminderRef {
  id: string;
  title: string;
  timeLabel: string;
  source: 'alert' | 'advanced' | 'multiday';
}

export interface TodayLayersViewModel {
  localDate: string;
  mode: TodayScreenStateMode;
  stateHeadline: string;
  stateSubcopy: string;
  layer1: {
    system: LifeSystem | null;
    summary: SystemStatusSummary | null;
    actionLevel: SystemLevel;
    actionTitle: string;
    actionGuidance: string;
    primaryCtaLabel: string;
    conditionPlan: ConditionActionPlan | null;
    effectivePractice: NodeItem | null;
    linkedAnchor?: string;
  };
  layer2: {
    currentOrNextBlock: TimeBlockViewModel | null;
    lateBlockCount: number;
    dueRecall: TodayDueRecallRef | null;
    dueRecallCount: number;
    recoveryNeeded: boolean;
    nextReminderRef: TodayReminderRef | null;
  };
  layer3: {
    activeSystemsCount: number;
    scheduledBlocksCount: number;
    habitsCompleted: number;
    habitsTotal: number;
    mindMapNodeCount: number;
    learnedCount: number;
  };
}

export function selectTodayLayers(
  state: AppState,
  localDateStr: string = DateUtils.todayStr(),
  nowMinutes?: number,
  conditionOverride: SystemConditionMode = 'normal'
): TodayLayersViewModel {
  const systems = state.systems || [];
  const isLowEnergy = Boolean(state.lowEnergyMode || state.mvdModeEnabled || conditionOverride === 'low_energy');

  const summaries = computeAllSystemSummaries(systems, state, localDateStr, {
    isLowEnergy,
    isMvd: Boolean(state.mvdModeEnabled),
  });

  const primarySystem = selectTodaysSystemWithPausedFallback(systems, summaries, localDateStr);
  const primarySummary = primarySystem ? summaries.get(primarySystem.id) || null : null;

  const agendaVm = buildTimeBlockAgendaViewModel(state, localDateStr, nowMinutes);

  // Due recall discovery across canonical learnStack & learnedItems (read-only)
  const learnedDue = getDueLearnedItems(state.learnedItems || [], localDateStr);
  const learnStackDue = (state.learnStack || []).filter(
    i => !i.nextReviewDue || i.nextReviewDue <= localDateStr
  );

  let dueRecall: TodayDueRecallRef | null = null;
  if (learnedDue.length > 0) {
    const first = learnedDue[0];
    dueRecall = {
      id: first.id,
      title: first.title,
      source: 'learnedItems',
      prompt: first.recallPrompt || `Explain "${first.title}" in your own words`,
      referenceAnswer: first.recallAnswer || first.keyTakeaway || first.takeaway,
    };
  } else if (learnStackDue.length > 0) {
    const first = learnStackDue[0];
    dueRecall = {
      id: first.id,
      title: first.title,
      source: 'learnStack',
      prompt: `Explain "${first.title}" simply`,
      referenceAnswer: first.summary,
    };
  }
  const dueRecallCount = learnedDue.length + learnStackDue.length;

  // Next real reminder reference (NEVER fake rem_sample!)
  let nextReminderRef: TodayReminderRef | null = null;
  if (primarySystem && primarySystem.linkedReminderIds && primarySystem.linkedReminderIds.length > 0) {
    const firstRemId = primarySystem.linkedReminderIds[0];
    const alertHit = (state.rm || []).find(r => r.id === firstRemId);
    const advHit = (state.advancedReminders || []).find(r => r.id === firstRemId);
    const multiHit = (state.multiDayAlarms || []).find(r => r.id === firstRemId);
    if (alertHit) {
      nextReminderRef = {
        id: alertHit.id,
        title: alertHit.n,
        timeLabel: alertHit.tm || alertHit.times?.[0] || '',
        source: 'alert',
      };
    } else if (advHit) {
      const d = new Date(advHit.scheduledTime);
      nextReminderRef = {
        id: advHit.id,
        title: advHit.title,
        timeLabel: `${String(d.getHours()).padStart(2, '0')}:${String(d.getMinutes()).padStart(2, '0')}`,
        source: 'advanced',
      };
    } else if (multiHit) {
      nextReminderRef = {
        id: multiHit.id,
        title: multiHit.label,
        timeLabel: multiHit.times?.[0] || '',
        source: 'multiday',
      };
    }
  }
  if (!nextReminderRef) {
    const pendingAdv = (state.advancedReminders || []).find(r => r.status === 'pending');
    if (pendingAdv) {
      const d = new Date(pendingAdv.scheduledTime);
      nextReminderRef = {
        id: pendingAdv.id,
        title: pendingAdv.title,
        timeLabel: `${String(d.getHours()).padStart(2, '0')}:${String(d.getMinutes()).padStart(2, '0')}`,
        source: 'advanced',
      };
    }
  }

  // Habits summary (excluding root pillars)
  const habits = (state.nodes || []).filter(n => n.p !== '0' && !n.isArchived);
  const completedIds = new Set(
    (state.ev || []).filter(e => e.d === localDateStr && (e.c === undefined || e.c > 0)).map(e => e.n)
  );
  const habitsCompleted = habits.filter(h => completedIds.has(h.id)).length;

  // Determine explicit TodayScreenStateMode
  let mode: TodayScreenStateMode = 'calm_start';
  if (!primarySystem && agendaVm.items.length === 0) {
    mode = 'empty';
  } else if (
    conditionOverride === 'illness' ||
    conditionOverride === 'emergency' ||
    primarySystem?.pausedReason === 'illness' ||
    primarySystem?.pausedReason === 'emergency' ||
    primarySummary?.status === 'paused'
  ) {
    mode = 'illness_emergency';
  } else if (conditionOverride === 'bad_mood') {
    mode = 'bad_mood';
  } else if (conditionOverride === 'time_pressure') {
    mode = 'time_pressure';
  } else if (isLowEnergy) {
    mode = 'low_energy';
  } else if (agendaVm.lateBlocks.length > 0 || primarySummary?.status === 'recovery_available') {
    mode = 'missed_plan';
  } else if (
    agendaVm.currentOrNext?.isCurrent ||
    primarySummary?.status === 'minimum_kept_alive' ||
    primarySummary?.status === 'standard_completed' ||
    primarySummary?.status === 'stretch_available'
  ) {
    mode = 'active';
  } else {
    mode = 'calm_start';
  }

  const copyByMode: Record<TodayScreenStateMode, { headline: string; subcopy: string }> = {
    empty: {
      headline: 'Set up your first Life System',
      subcopy: 'Start with one small, repeatable practice rather than trying to track everything at once.',
    },
    illness_emergency: {
      headline: 'Care first, pause safely',
      subcopy: 'Health and urgent priorities come before tracking. Pausing keeps your system intact without penalty.',
    },
    low_energy: {
      headline: 'Low-energy mode · Minimum focus',
      subcopy: 'One small useful step keeps the system alive without draining today’s reserve.',
    },
    bad_mood: {
      headline: 'Low bandwidth · Keep it gentle',
      subcopy: 'Pick a low-cognitive-load version with zero guilt, or pause for rest if needed.',
    },
    time_pressure: {
      headline: 'Short on time · Single-step path',
      subcopy: 'Take a 1-minute or minimum step without cascading your whole schedule.',
    },
    missed_plan: {
      headline: 'Recovery option ready',
      subcopy: 'A missed cue or late block means switching smoothly to recovery, not starting over.',
    },
    active: {
      headline: 'What matters next',
      subcopy: 'Follow one clear action at a time.',
    },
    calm_start: {
      headline: 'Calm start for today',
      subcopy: 'Begin with your smallest useful step anchored to an existing daily cue.',
    },
  };

  let actionLevel: SystemLevel = 'minimum';
  let actionTitle = '';
  let actionGuidance = '';
  let primaryCtaLabel = 'Do minimum';
  let conditionPlan: ConditionActionPlan | null = null;
  let effectivePractice: NodeItem | null = null;

  if (primarySystem && primarySummary) {
    conditionPlan = selectActionForCondition(primarySystem, conditionOverride);
    if (primarySummary.status === 'paused') {
      actionTitle =
        primarySystem.pausedReason === 'illness'
          ? primarySystem.illnessOrPainPause || 'Paused for illness or pain care — rest first.'
          : primarySystem.pausedReason === 'emergency'
          ? primarySystem.emergencyPlan || 'Paused for urgent priority — resume when ready.'
          : primarySystem.pausedNote || 'Paused calmly without losing progress.';
      actionGuidance = 'Tap Resume whenever your capacity returns.';
      primaryCtaLabel = 'Resume';
      actionLevel = 'minimum';
    } else if (conditionOverride !== 'normal') {
      actionLevel = conditionPlan.level;
      actionTitle = conditionPlan.title;
      actionGuidance = conditionPlan.guidance;
      primaryCtaLabel = conditionPlan.recommendPause ? 'Pause safely' : 'Do minimum';
    } else if (primarySummary.status === 'recovery_available' && primarySystem.recoveryAction) {
      actionLevel = 'minimum';
      actionTitle = primarySystem.recoveryAction;
      actionGuidance = 'Low-friction recovery step after a missed window.';
      primaryCtaLabel = 'Recover';
    } else if (primarySummary.status === 'minimum_kept_alive') {
      actionLevel = 'standard';
      actionTitle = primarySystem.standard.title;
      actionGuidance = primarySystem.standard.description || 'Minimum done — continue with standard when ready.';
      primaryCtaLabel = 'Do standard';
    } else if (primarySummary.status === 'stretch_available' && primarySystem.stretch) {
      actionLevel = 'stretch';
      actionTitle = primarySystem.stretch.title;
      actionGuidance = primarySystem.stretch.description || 'Optional stretch — never mandatory.';
      primaryCtaLabel = 'Choose stretch';
    } else if (primarySummary.status === 'standard_completed') {
      actionLevel = 'standard';
      actionTitle = primarySystem.standard.title;
      actionGuidance = 'Completed for today — rhythm kept alive.';
      primaryCtaLabel = 'Open system';
    } else {
      actionLevel = 'minimum';
      actionTitle = primarySystem.minimum.title;
      actionGuidance = primarySystem.minimum.description || 'Smallest useful action for today.';
      primaryCtaLabel = 'Do minimum';
    }

    effectivePractice = getEffectivePracticeForAction(primarySystem, actionLevel, state.nodes || []);
  } else if (agendaVm.currentOrNext) {
    actionTitle = agendaVm.currentOrNext.block.title;
    actionGuidance = `${agendaVm.currentOrNext.durationMinutes} min planned at ${agendaVm.currentOrNext.block.scheduledTime}`;
    primaryCtaLabel = agendaVm.currentOrNext.isCurrent ? 'Continue' : 'Start now';
  }

  return {
    localDate: localDateStr,
    mode,
    stateHeadline: copyByMode[mode].headline,
    stateSubcopy: copyByMode[mode].subcopy,
    layer1: {
      system: primarySystem,
      summary: primarySummary,
      actionLevel,
      actionTitle,
      actionGuidance,
      primaryCtaLabel,
      conditionPlan,
      effectivePractice,
      linkedAnchor: primarySystem?.trigger,
    },
    layer2: {
      currentOrNextBlock: agendaVm.currentOrNext,
      lateBlockCount: agendaVm.lateBlocks.length,
      dueRecall,
      dueRecallCount,
      recoveryNeeded:
        mode === 'missed_plan' ||
        agendaVm.lateBlocks.length > 0 ||
        primarySummary?.status === 'recovery_available',
      nextReminderRef,
    },
    layer3: {
      activeSystemsCount: systems.filter(s => s.status === 'active').length,
      scheduledBlocksCount: agendaVm.totalCount,
      habitsCompleted,
      habitsTotal: habits.length,
      mindMapNodeCount: (state.nodes || []).filter(n => !n.isArchived).length,
      learnedCount: (state.learnedItems || []).length + (state.learnStack || []).length,
    },
  };
}
