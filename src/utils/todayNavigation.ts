import type { AppState, TimeBlockTask } from '../types';
import type { SystemConditionMode } from '../types/systems';
import type { NavigationTab } from '../context/AppContext';
import { DateUtils } from './dateUtils';
import { loadTimeBlockingState } from './timeBlockingEngine';
import {
  buildHierarchicalDayTimeline,
  type DerivedBlockStateInfo,
  type HierarchicalDayTimeline,
  type TimelineAgendaEntry,
} from './timeBlockLifecycle';
import { selectTodayLayers, type TodayLayersViewModel } from './betaViewModels';

export type BottomNavGroup = 'today' | 'timeblocking' | 'growth' | 'insights';

export interface ScreenMeta {
  title: string;
  subtitle: string;
  navGroup: BottomNavGroup;
  fallbackBackTab: NavigationTab;
}

const SCREEN_META_MAP: Record<NavigationTab, ScreenMeta> = {
  today: {
    title: 'Cairn',
    subtitle: 'Small stones, steady days.',
    navGroup: 'today',
    fallbackBackTab: 'today',
  },
  timeblocking: {
    title: 'Time Blocking',
    subtitle: 'Planned vs actual timeline',
    navGroup: 'timeblocking',
    fallbackBackTab: 'today',
  },
  growth: {
    title: 'Life Systems',
    subtitle: 'Methods, practices & learning',
    navGroup: 'growth',
    fallbackBackTab: 'today',
  },
  systems: {
    title: 'Life Systems',
    subtitle: 'Repeatable minimum & recovery plans',
    navGroup: 'growth',
    fallbackBackTab: 'today',
  },
  mindmap: {
    title: 'Mind Map',
    subtitle: 'Pillars, skills & structure',
    navGroup: 'growth',
    fallbackBackTab: 'growth',
  },
  virtues: {
    title: 'Franklin Virtues',
    subtitle: '13-week character cycle & ledger',
    navGroup: 'growth',
    fallbackBackTab: 'growth',
  },
  things_learned: {
    title: 'Things I Learned',
    subtitle: 'Wisdom archive & saved notes',
    navGroup: 'growth',
    fallbackBackTab: 'growth',
  },
  skills: {
    title: 'Domains & Skills',
    subtitle: 'Competencies & structured practice',
    navGroup: 'growth',
    fallbackBackTab: 'growth',
  },
  learn: {
    title: 'Feynman Recall',
    subtitle: 'Active recall & teach-back review',
    navGroup: 'growth',
    fallbackBackTab: 'today',
  },
  books: {
    title: 'Library · Books',
    subtitle: 'Reading progress & notes',
    navGroup: 'growth',
    fallbackBackTab: 'growth',
  },
  videos: {
    title: 'Library · Videos',
    subtitle: 'Curated study sessions & notes',
    navGroup: 'growth',
    fallbackBackTab: 'growth',
  },
  studio: {
    title: 'Transformation Studio',
    subtitle: 'Long-arc domain cycles',
    navGroup: 'growth',
    fallbackBackTab: 'growth',
  },
  body: {
    title: 'Calisthenics & Body',
    subtitle: 'Workouts, reps & recovery',
    navGroup: 'growth',
    fallbackBackTab: 'growth',
  },
  workout: {
    title: 'Workout Hub',
    subtitle: 'Sessions, sets & timers',
    navGroup: 'growth',
    fallbackBackTab: 'body',
  },
  insights: {
    title: 'Insights',
    subtitle: 'Trends, progression & alarms',
    navGroup: 'insights',
    fallbackBackTab: 'today',
  },
  stats: {
    title: 'Progression & Stats',
    subtitle: 'Consistency & balanced trends',
    navGroup: 'insights',
    fallbackBackTab: 'insights',
  },
  reflect: {
    title: 'Reflect & Journal',
    subtitle: 'Daily notes, reviews & mood',
    navGroup: 'insights',
    fallbackBackTab: 'today',
  },
  journal: {
    title: 'Daily Journal',
    subtitle: 'Private reflections & check-ins',
    navGroup: 'insights',
    fallbackBackTab: 'reflect',
  },
  urge: {
    title: 'Urge Surfing',
    subtitle: 'Wave timer & calm recovery',
    navGroup: 'insights',
    fallbackBackTab: 'reflect',
  },
  settings: {
    title: 'Settings',
    subtitle: 'Appearance, backups & controls',
    navGroup: 'today',
    fallbackBackTab: 'today',
  },
  plugins: {
    title: 'Plugins & Studio',
    subtitle: 'Offline declarative add-ons',
    navGroup: 'today',
    fallbackBackTab: 'today',
  },
  plugin_editor: {
    title: 'Visual Plugin Builder',
    subtitle: 'Drag-and-drop & outline editor',
    navGroup: 'today',
    fallbackBackTab: 'plugins',
  },
  plugin_detail: {
    title: 'Plugin Runner',
    subtitle: 'Isolated declarative workspace',
    navGroup: 'today',
    fallbackBackTab: 'plugins',
  },
};

export function resolveScreenMeta(tab: NavigationTab): ScreenMeta {
  return SCREEN_META_MAP[tab] || SCREEN_META_MAP.today;
}

export function resolveBottomNavGroup(tab: NavigationTab): BottomNavGroup | null {
  if (tab === 'settings' || tab === 'plugins' || tab === 'plugin_editor' || tab === 'plugin_detail') return null;
  return resolveScreenMeta(tab).navGroup;
}

const MAX_NAV_HISTORY = 16;

export function pushNavHistory(
  history: NavigationTab[],
  fromTab: NavigationTab,
  toTab: NavigationTab
): NavigationTab[] {
  if (fromTab === toTab) return history;
  if (toTab === 'today') return [];
  const deduped = history[history.length - 1] === fromTab ? history : [...history, fromTab];
  return deduped.slice(-MAX_NAV_HISTORY);
}

export function resolveBackTab(
  history: NavigationTab[],
  currentTab: NavigationTab
): { targetTab: NavigationTab; nextHistory: NavigationTab[] } {
  if (currentTab === 'today') {
    return { targetTab: 'today', nextHistory: [] };
  }
  const nextHistory = [...history];
  while (nextHistory.length > 0) {
    const candidate = nextHistory.pop()!;
    if (candidate !== currentTab) {
      return { targetTab: candidate, nextHistory };
    }
  }
  const fallback = resolveScreenMeta(currentTab).fallbackBackTab;
  return {
    targetTab: fallback !== currentTab ? fallback : 'today',
    nextHistory: [],
  };
}

export function getBackButtonLabel(targetTab: NavigationTab): string {
  if (targetTab === 'today') return 'Back to Home';
  return `Back to ${resolveScreenMeta(targetTab).title}`;
}

export type TodayScheduleStatus =
  | 'active'
  | 'upcoming'
  | 'recovery_only'
  | 'unscheduled_only'
  | 'all_done'
  | 'empty';

export interface TodayCommandCenterModel {
  todayStr: string;
  lowEnergyMode: boolean;
  todayLayers: TodayLayersViewModel;
  dayTimeline: HierarchicalDayTimeline;
  scheduleStatus: TodayScheduleStatus;
  primaryBlock: TimelineAgendaEntry | null;
  nowBlock: TimelineAgendaEntry | null;
  nextBlock: TimelineAgendaEntry | null;
  plannedBlocks: TimelineAgendaEntry[];
  completedBlocks: Array<{ block: TimeBlockTask; derived: DerivedBlockStateInfo }>;
  recoveryBlocks: TimelineAgendaEntry[];
  unscheduledBlocks: HierarchicalDayTimeline['unscheduledBlocks'];
  scheduledCount: number;
  completedBlocksCount: number;
  totalTodayBlocksCount: number;
  quickStats: {
    activeSystems: number;
    openBlocks: number;
    completedBlocks: number;
    dueRecall: number;
    mindMapNodes: number;
    journalTodayCount: number;
    pendingAlerts: number;
  };
}

export function buildTodayCommandCenterModel(
  state: AppState,
  options: {
    todayStr?: string;
    nowMinutes?: number;
    conditionOverride?: SystemConditionMode;
    activeAlertsCount?: number;
  } = {}
): TodayCommandCenterModel {
  const todayStr = options.todayStr || DateUtils.todayStr();
  const nowMinutes =
    typeof options.nowMinutes === 'number'
      ? options.nowMinutes
      : (() => {
          const d = new Date();
          return d.getHours() * 60 + d.getMinutes();
        })();
  const conditionOverride = options.conditionOverride || 'normal';
  const lowEnergyMode = Boolean(
    state?.lowEnergyMode || state?.mvdModeEnabled || conditionOverride === 'low_energy'
  );

  const todayLayers = selectTodayLayers(state, todayStr, nowMinutes, conditionOverride);
  const tbTasks = Array.isArray(loadTimeBlockingState(state).tasks)
    ? loadTimeBlockingState(state).tasks
    : [];
  const dayTimeline = buildHierarchicalDayTimeline(tbTasks, {
    selectedDate: todayStr,
    todayStr,
    nowMinutes,
    lowEnergyMode,
  });

  const focal = dayTimeline.focalBlock;
  const recoveryBlocks = dayTimeline.recoveryBlocks;
  const unscheduledBlocks = dayTimeline.unscheduledBlocks;
  const completedBlocks = dayTimeline.archiveBlocks.filter(
    entry => entry.derived.canonicalState === 'completed'
  );
  const archiveDoneCount = completedBlocks.length;
  const totalTodayBlocksCount =
    dayTimeline.timelineEntries.length +
    unscheduledBlocks.length +
    dayTimeline.archiveBlocks.length;

  let scheduleStatus: TodayScheduleStatus = 'empty';
  let primaryBlock: TimelineAgendaEntry | null = null;

  if (focal && focal.derived.canonicalState === 'active') {
    scheduleStatus = 'active';
    primaryBlock = focal;
  } else if (focal && focal.derived.canonicalState === 'scheduled') {
    scheduleStatus = 'upcoming';
    primaryBlock = focal;
  } else if (recoveryBlocks.length > 0) {
    scheduleStatus = 'recovery_only';
    primaryBlock = recoveryBlocks[0];
  } else if (unscheduledBlocks.length > 0) {
    scheduleStatus = 'unscheduled_only';
  } else if (dayTimeline.archiveBlocks.length > 0) {
    scheduleStatus = 'all_done';
  } else {
    scheduleStatus = 'empty';
  }

  // Distinct layered focus breakdown: Happening now -> Next -> Planned -> Completed
  const nowBlock: TimelineAgendaEntry | null =
    scheduleStatus === 'active' ? primaryBlock : null;

  const nextBlock: TimelineAgendaEntry | null = nowBlock
    ? dayTimeline.upNextAfterFocal ||
      dayTimeline.timelineEntries.find(
        e => e.block.id !== nowBlock.block.id && e.derived.canonicalState === 'scheduled'
      ) ||
      null
    : scheduleStatus === 'upcoming'
      ? primaryBlock
      : null;

  const excludedIds = new Set<string>(
    [nowBlock?.block.id, nextBlock?.block.id].filter((id): id is string => Boolean(id))
  );

  const plannedBlocks = dayTimeline.timelineEntries.filter(
    e => e.derived.canonicalState === 'scheduled' && !excludedIds.has(e.block.id)
  );

  const pendingAdvanced = (state?.advancedReminders || []).filter(r => r.status === 'pending').length;
  const pendingAlerts =
    typeof options.activeAlertsCount === 'number'
      ? Math.max(options.activeAlertsCount, pendingAdvanced)
      : pendingAdvanced;

  const journalTodayCount = (state?.jr || []).filter(j => j.d === todayStr).length;

  return {
    todayStr,
    lowEnergyMode,
    todayLayers,
    dayTimeline,
    scheduleStatus,
    primaryBlock,
    nowBlock,
    nextBlock,
    plannedBlocks,
    completedBlocks,
    recoveryBlocks,
    unscheduledBlocks,
    scheduledCount: dayTimeline.timelineEntries.length,
    completedBlocksCount: archiveDoneCount,
    totalTodayBlocksCount,
    quickStats: {
      activeSystems: todayLayers.layer3.activeSystemsCount,
      openBlocks: dayTimeline.counts.totalActionable,
      completedBlocks: archiveDoneCount,
      dueRecall: todayLayers.layer2.dueRecallCount,
      mindMapNodes: todayLayers.layer3.mindMapNodeCount,
      journalTodayCount,
      pendingAlerts,
    },
  };
}
