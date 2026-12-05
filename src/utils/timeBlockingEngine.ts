import {
  TimeBlockTask,
  CategoryTag,
  DayShutdownReport,
  TimeBlockingState,
  AppState,
  TimeBlockingSettings,
  UnplannedTimeLog,
  PastTimePrecision,
  PastTimePeriod,
  PastTimeOrigin,
  PastTimeOutcome,
  PastTimeEditEntry,
  NodeItem,
  EnergyCheckInLevel
} from '../types';
import type { ConnectedTask } from '../types/relationships';
export type { CategoryTag };
import {
  connectedTimeBlockToTimeBlockTask,
  timeBlockTaskToConnectedTimeBlock,
  connectedTaskToTimeBlockTask,
  timeBlockTaskToConnectedTask
} from '../services/relationshipEngine';

export const TIMEBLOCKING_STORAGE_KEY = 'sch_timeblocking_v1';

export const DEFAULT_CATEGORY_REGISTRY: CategoryTag[] = [
  { id: 'deep-work', name: 'Deep Work / Goals', colorClass: 'bg-[var(--surface-sunken)] text-[var(--cat-work)] border-[var(--line)]', icon: '•' },
  { id: 'admin', name: 'Admin / Chores', colorClass: 'bg-[var(--surface-sunken)] text-[var(--text-2)] border-[var(--line)]', icon: '•' },
  { id: 'recovery', name: 'Active Recovery / Rest', colorClass: 'bg-[var(--surface-sunken)] text-[var(--cat-rest)] border-[var(--line)]', icon: '•' },
  { id: 'personal', name: 'Personal / Routine', colorClass: 'bg-[var(--surface-sunken)] text-[var(--ember-text)] border-[var(--line)]', icon: '•' },
  { id: 'urgent', name: 'Urgent / High Priority', colorClass: 'bg-[var(--ember-soft)] text-[var(--danger)] border-[var(--danger)]/30', icon: '•' },
  { id: 'creative', name: 'Creative / Passion', colorClass: 'bg-[var(--surface-sunken)] text-[var(--cat-learn)] border-[var(--line)]', icon: '•' },
  { id: 'fitness', name: 'Health & Fitness', colorClass: 'bg-[var(--surface-sunken)] text-[var(--cat-body)] border-[var(--line)]', icon: '•' },
  { id: 'social', name: 'Social & Family', colorClass: 'bg-[var(--surface-sunken)] text-[var(--cat-people)] border-[var(--line)]', icon: '•' },
  { id: 'buffer', name: 'Buffer / Transition', colorClass: 'bg-[var(--surface-sunken)] text-[var(--cat-mind)] border-[var(--line)]', icon: '•' }
];

export const TIMELINE_HOURLY_SLOTS = [
  '06:00', '07:00', '08:00', '09:00', '10:00', '11:00',
  '12:00', '13:00', '14:00', '15:00', '16:00', '17:00',
  '18:00', '19:00', '20:00', '21:00', '22:00', '23:00'
];

export function generateCustomSlots(
  startHour: number = 6,
  endHour: number = 23,
  stepMinutes: 30 | 60 = 60
): string[] {
  const slots: string[] = [];
  const sH = Math.max(0, Math.min(23, Math.floor(startHour)));
  const eH = Math.max(sH, Math.min(23, Math.floor(endHour)));

  for (let h = sH; h <= eH; h++) {
    slots.push(`${String(h).padStart(2, '0')}:00`);
    if (stepMinutes === 30 && h <= eH) {
      slots.push(`${String(h).padStart(2, '0')}:30`);
    }
  }
  return slots;
}

export function getTodayStr(): string {
  const d = new Date();
  const year = d.getFullYear();
  const month = String(d.getMonth() + 1).padStart(2, '0');
  const day = String(d.getDate()).padStart(2, '0');
  return `${year}-${month}-${day}`;
}

export function getTomorrowStr(dateStr?: string): string {
  const base = dateStr && /^\d{4}-\d{2}-\d{2}$/.test(dateStr)
    ? parseDateISO(dateStr)
    : (dateStr ? new Date(dateStr) : new Date());
  const tomorrow = new Date(base);
  tomorrow.setDate(tomorrow.getDate() + 1);
  const year = tomorrow.getFullYear();
  const month = String(tomorrow.getMonth() + 1).padStart(2, '0');
  const day = String(tomorrow.getDate()).padStart(2, '0');
  return `${year}-${month}-${day}`;
}

export function getCurrentTimeSlot(): string {
  const now = new Date();
  const h = now.getHours();
  if (h < 6) return '06:00';
  if (h > 23) return '23:00';
  return `${String(h).padStart(2, '0')}:00`;
}

export function formatTimeSlotLabel(slot: string): string {
  const [hStr, mStr] = slot.split(':');
  const h = parseInt(hStr, 10);
  const m = mStr || '00';
  const ampm = h >= 12 ? 'PM' : 'AM';
  const displayH = h % 12 === 0 ? 12 : h % 12;
  return `${displayH}:${m} ${ampm}`;
}

export function calculateEndTime(startSlot: string, durationMinutes: number): string {
  if (!startSlot) return '';
  const [hStr, mStr] = startSlot.split(':');
  const startMins = parseInt(hStr, 10) * 60 + parseInt(mStr || '0', 10);
  const endMins = startMins + durationMinutes;
  const endH = Math.floor(endMins / 60) % 24;
  const endM = endMins % 60;
  return `${String(endH).padStart(2, '0')}:${String(endM).padStart(2, '0')}`;
}

export function createInitialSeedState(): TimeBlockingState {
  const today = getTodayStr();
  return {
    categories: [...DEFAULT_CATEGORY_REGISTRY],
    autoBufferEnabled: true,
    checkpointAlertsEnabled: true,
    tasks: [
      {
        id: `task_${Date.now() - 10000}`,
        title: 'Morning Sun Exposure & Breath Ritual',
        category: 'recovery',
        estimatedDurationMinutes: 20,
        actualDurationMinutes: 20,
        scheduledTime: '07:00',
        date: today,
        completed: true,
        completedAt: `${today}T07:20:00Z`,
        inTimeline: true
      },
      {
        id: `tb_ref_learn_programming`,
        title: 'Learn programming',
        category: 'deep-work',
        estimatedDurationMinutes: 60,
        actualDurationMinutes: 45,
        scheduledTime: '09:00',
        plannedEndTime: '10:00',
        actualStartTime: '09:00',
        actualEndTime: '09:45',
        date: today,
        completed: true,
        completedAt: `${today}T09:45:00Z`,
        inTimeline: true,
        outcome: 'completed',
        notes: '',
        actualNotes: ''
      },
      {
        id: `task_${Date.now() - 7000}`,
        title: 'Active Recovery & Somatic Unwind',
        category: 'buffer',
        estimatedDurationMinutes: 15,
        actualDurationMinutes: 15,
        scheduledTime: '10:00',
        date: today,
        completed: false,
        inTimeline: true,
        isBuffer: true
      },
      {
        id: `task_${Date.now() - 6000}`,
        title: 'Review System Pull Requests & Roadmap Sync',
        category: 'admin',
        estimatedDurationMinutes: 45,
        actualDurationMinutes: 45,
        scheduledTime: '11:00',
        date: today,
        completed: false,
        inTimeline: true
      },
      {
        id: `task_${Date.now() - 5000}`,
        title: 'Aerobic Movement & Posture Reset',
        category: 'fitness',
        estimatedDurationMinutes: 30,
        actualDurationMinutes: 30,
        scheduledTime: '14:00',
        date: today,
        completed: false,
        inTimeline: true
      },
      {
        id: `task_${Date.now() - 4000}`,
        title: 'Brain Dump: Outline Offline Audio Synthesizer',
        category: 'creative',
        estimatedDurationMinutes: 45,
        actualDurationMinutes: 45,
        scheduledTime: '',
        date: today,
        completed: false,
        inTimeline: false
      },
      {
        id: `task_${Date.now() - 3000}`,
        title: 'Brain Dump: Clean Inbox & Export Progress Backup',
        category: 'admin',
        estimatedDurationMinutes: 20,
        actualDurationMinutes: 20,
        scheduledTime: '',
        date: today,
        completed: false,
        inTimeline: false
      },
      {
        id: `task_${Date.now() - 2000}`,
        title: 'Brain Dump: Family Call & Gratitude Journal',
        category: 'social',
        estimatedDurationMinutes: 25,
        actualDurationMinutes: 25,
        scheduledTime: '',
        date: today,
        completed: false,
        inTimeline: false
      }
    ],
    shutdownReports: [],
    settings: {
      startHour: 6,
      endHour: 23,
      slotInterval: 60
    },
    unplannedTimeLogs: [],
    daySessions: {}
  };
}

export function syncTimeBlockingFromAppState(appState: AppState): TimeBlockingState {
  const taskMap = new Map<string, TimeBlockTask>();

  // 1. Canonical v22 unified timeBlocks (highest priority)
  if (Array.isArray(appState.timeBlocks)) {
    for (const tb of appState.timeBlocks) {
      if (tb && tb.id) {
        taskMap.set(tb.id, tb);
      }
    }
  }

  // 2. Merge any connectedTimeBlocks not already present in canonical timeBlocks
  if (Array.isArray(appState.connectedTimeBlocks)) {
    for (const block of appState.connectedTimeBlocks) {
      if (!taskMap.has(block.id)) {
        const tb = connectedTimeBlockToTimeBlockTask(block);
        taskMap.set(tb.id, tb);
      }
    }
  }

  // 3. Merge connectedTasks (backlog or unscheduled pool items)
  if (Array.isArray(appState.connectedTasks)) {
    for (const task of appState.connectedTasks) {
      if (!taskMap.has(task.id)) {
        const linkedBlock = appState.connectedTimeBlocks?.find(b => b.id === task.timeBlockId || b.id === task.id);
        const tb = connectedTaskToTimeBlockTask(task, linkedBlock);
        taskMap.set(tb.id, tb);
      }
    }
  }

  const tasks: TimeBlockTask[] = sortTimeBlockTasksChronologically(Array.from(taskMap.values()));

  // Read custom categories & preferences
  let categories = [...DEFAULT_CATEGORY_REGISTRY];
  if (Array.isArray(appState.customCategories) && appState.customCategories.length > 0) {
    const existingIds = new Set(categories.map(c => c.id));
    for (const customCat of appState.customCategories) {
      if (!existingIds.has(customCat.id)) {
        categories.push(customCat);
        existingIds.add(customCat.id);
      }
    }
  }

  const storedTbSettings = appState.userSettings?.timeBlockingSettings;
  let settings: TimeBlockingSettings = {
    ...(storedTbSettings || {}),
    startHour: storedTbSettings?.startHour ?? 6,
    endHour: storedTbSettings?.endHour ?? 23,
    slotInterval: storedTbSettings?.slotInterval ?? 60,
    trackingPreference: storedTbSettings?.trackingPreference,
    chapterLabels: storedTbSettings?.chapterLabels,
    preferredCanvasMode: storedTbSettings?.preferredCanvasMode || 'wave',
    ambientGradientEnabled: storedTbSettings?.ambientGradientEnabled ?? true,
    shortRestMinutes: storedTbSettings?.shortRestMinutes ?? 5,
    longRestMinutes: storedTbSettings?.longRestMinutes ?? 15,
  };
  let autoBufferEnabled = true;
  let checkpointAlertsEnabled = true;
  let shutdownReports: DayShutdownReport[] = [];

  try {
    const storage = typeof window !== 'undefined' ? window.localStorage : undefined;
    const raw = storage ? storage.getItem(TIMEBLOCKING_STORAGE_KEY) : null;
    if (raw) {
      const parsed = JSON.parse(raw);
      if (Array.isArray(parsed.categories) && parsed.categories.length > 0) {
        const catMap = new Map(categories.map(c => [c.id, c]));
        parsed.categories.forEach((c: CategoryTag) => catMap.set(c.id, c));
        categories = Array.from(catMap.values());
      }
      if (parsed.settings && !appState.userSettings?.timeBlockingSettings) {
        settings = parsed.settings;
      }
      if (parsed.autoBufferEnabled !== undefined) autoBufferEnabled = parsed.autoBufferEnabled;
      if (parsed.checkpointAlertsEnabled !== undefined) checkpointAlertsEnabled = parsed.checkpointAlertsEnabled;
      if (Array.isArray(parsed.shutdownReports)) shutdownReports = parsed.shutdownReports;
    }
  } catch {
    // fallback
  }

  return {
    tasks,
    categories,
    shutdownReports,
    autoBufferEnabled,
    checkpointAlertsEnabled,
    settings,
    unplannedTimeLogs: normalizePastTimeLogs(appState.unplannedTimeLogs || []),
    daySessions: appState.timeBlockingDaySessions || {}
  };
}

export function syncTimeBlockingToAppState(
  input: TimeBlockTask[] | TimeBlockingState,
  currentAppState: AppState
): AppState {
  const tbTasks = sortTimeBlockTasksChronologically(Array.isArray(input) ? input : input.tasks);
  const unplannedLogs = !Array.isArray(input) && input.unplannedTimeLogs ? input.unplannedTimeLogs : currentAppState.unplannedTimeLogs;
  const daySessions = !Array.isArray(input) && input.daySessions ? input.daySessions : currentAppState.timeBlockingDaySessions;
  const categories = !Array.isArray(input) && Array.isArray(input.categories)
    ? input.categories.filter(c => c.isCustom)
    : currentAppState.customCategories;
  const incomingSettings = !Array.isArray(input) ? input.settings : undefined;
  const nextUserSettings = incomingSettings
    ? {
        ...currentAppState.userSettings,
        timeBlockingSettings: {
          ...currentAppState.userSettings?.timeBlockingSettings,
          ...incomingSettings
        }
      }
    : currentAppState.userSettings;

  const existingBlocksMap = new Map((currentAppState.connectedTimeBlocks || []).map(b => [b.id, b]));
  const existingTasksMap = new Map((currentAppState.connectedTasks || []).map(t => [t.id, t]));

  const updatedBlocks = tbTasks
    .filter(tb => tb.inTimeline)
    .map(tb => {
      const prev = existingBlocksMap.get(tb.id);
      const converted = timeBlockTaskToConnectedTimeBlock(tb);
      return prev
        ? { ...prev, ...converted, updatedAt: Date.now() }
        : converted;
    });

  const updatedTasks = tbTasks.map(tb => {
    const prev = existingTasksMap.get(tb.id);
    const converted = timeBlockTaskToConnectedTask(tb);
    return prev
      ? { ...prev, ...converted, updatedAt: Date.now() }
      : converted;
  });

  return {
    ...currentAppState,
    timeBlocks: tbTasks,
    connectedTimeBlocks: updatedBlocks,
    connectedTasks: updatedTasks,
    unplannedTimeLogs: unplannedLogs,
    timeBlockingDaySessions: daySessions,
    customCategories: categories,
    userSettings: nextUserSettings
  };
}

export function loadTimeBlockingState(appState?: AppState): TimeBlockingState {
  if (
    appState &&
    ((Array.isArray(appState.timeBlocks) && appState.timeBlocks.length > 0) ||
      (Array.isArray(appState.connectedTimeBlocks) && appState.connectedTimeBlocks.length > 0) ||
      (Array.isArray(appState.connectedTasks) && appState.connectedTasks.length > 0) ||
      (typeof appState.v === 'number' && appState.v >= 22))
  ) {
    return syncTimeBlockingFromAppState(appState);
  }

  try {
    const storage = typeof window !== 'undefined' ? window.localStorage : undefined;
    const raw = storage ? storage.getItem(TIMEBLOCKING_STORAGE_KEY) : null;
    if (raw) {
      const parsed = JSON.parse(raw);
      if (parsed && Array.isArray(parsed.tasks) && Array.isArray(parsed.categories)) {
        return {
          tasks: sortTimeBlockTasksChronologically(parsed.tasks),
          categories: parsed.categories.length > 0 ? parsed.categories : DEFAULT_CATEGORY_REGISTRY,
          shutdownReports: Array.isArray(parsed.shutdownReports) ? parsed.shutdownReports : [],
          autoBufferEnabled: parsed.autoBufferEnabled ?? true,
          checkpointAlertsEnabled: parsed.checkpointAlertsEnabled ?? true,
          settings: parsed.settings || {
            startHour: 6,
            endHour: 23,
            slotInterval: 60
          },
          unplannedTimeLogs: Array.isArray(parsed.unplannedTimeLogs) ? parsed.unplannedTimeLogs : [],
          daySessions: parsed.daySessions || {}
        };
      }
    }
  } catch (err) {
    console.warn('[TimeBlockingEngine] Failed to load localStorage state, seeding fresh', err);
  }
  const seeded = createInitialSeedState();
  saveTimeBlockingState(seeded);
  return seeded;
}

export function saveTimeBlockingState(state: TimeBlockingState): void {
  try {
    if (typeof window !== 'undefined' && window.localStorage) {
      const sanitizedMeta = {
        categories: state.categories,
        shutdownReports: state.shutdownReports,
        autoBufferEnabled: state.autoBufferEnabled,
        checkpointAlertsEnabled: state.checkpointAlertsEnabled,
        settings: state.settings
      };
      window.localStorage.setItem(TIMEBLOCKING_STORAGE_KEY, JSON.stringify({
        ...sanitizedMeta,
        tasks: state.tasks,
        unplannedTimeLogs: state.unplannedTimeLogs,
        daySessions: state.daySessions
      }));
    }
  } catch (err) {
    console.error('[TimeBlockingEngine] Failed to persist state to localStorage', err);
  }
}

export function exportTimeBlockingJson(state: TimeBlockingState): string {
  return JSON.stringify(state, null, 2);
}

export function importTimeBlockingJson(jsonString: string): TimeBlockingState {
  const parsed = JSON.parse(jsonString);
  if (!parsed || !Array.isArray(parsed.tasks)) {
    throw new Error('Invalid JSON format: missing tasks array');
  }
  return {
    tasks: sortTimeBlockTasksChronologically(parsed.tasks),
    categories: Array.isArray(parsed.categories) ? parsed.categories : DEFAULT_CATEGORY_REGISTRY,
    shutdownReports: Array.isArray(parsed.shutdownReports) ? parsed.shutdownReports : [],
    autoBufferEnabled: parsed.autoBufferEnabled ?? true,
    checkpointAlertsEnabled: parsed.checkpointAlertsEnabled ?? true,
    settings: parsed.settings || { startHour: 6, endHour: 23, slotInterval: 60 },
    unplannedTimeLogs: Array.isArray(parsed.unplannedTimeLogs) ? parsed.unplannedTimeLogs : [],
    daySessions: parsed.daySessions || {}
  };
}

// Compute daily analytics
export function computeDailyTimeMetrics(tasks: TimeBlockTask[], dateStr: string) {
  const dayTasks = tasks.filter(t => t.date === dateStr);
  const scheduledTasks = dayTasks.filter(t => t.inTimeline);
  const completedTasks = dayTasks.filter(t => t.completed);

  const estimatedMinutes = scheduledTasks.reduce((acc, t) => acc + (t.estimatedDurationMinutes || 0), 0);
  const completedMinutes = completedTasks.reduce((acc, t) => acc + (t.actualDurationMinutes || t.estimatedDurationMinutes || 0), 0);
  
  const estimatedHours = Number((estimatedMinutes / 60).toFixed(1));
  const completedHours = Number((completedMinutes / 60).toFixed(1));
  const focusScore = estimatedHours > 0 ? Math.min(100, Math.round((completedHours / estimatedHours) * 100)) : (completedTasks.length > 0 ? 100 : 0);

  // Category distribution
  const categoryHours: Record<string, number> = {};
  dayTasks.forEach(t => {
    const mins = t.actualDurationMinutes || t.estimatedDurationMinutes || 30;
    categoryHours[t.category] = (categoryHours[t.category] || 0) + mins;
  });

  return {
    totalTasks: dayTasks.length,
    scheduledTasks: scheduledTasks.length,
    unscheduledTasks: dayTasks.filter(t => !t.inTimeline).length,
    completedTasks: completedTasks.length,
    estimatedHours,
    completedHours,
    focusScore,
    categoryHours
  };
}

export interface TaskPlannedVsActual {
  taskId: string;
  title: string;
  plannedDurationMinutes: number;
  actualDurationMinutes: number;
  plannedMinutes: number;
  actualMinutes: number;
  differenceMinutes: number; // actual - planned (e.g. 45 - 60 = -15)
  differenceLabel: string;
  differenceSummary: string;
  outcome: string;
  notes: string;
  plannedStartTime: string;
  plannedEndTime: string;
}

/**
 * Computes the official planned vs actual comparison for any time block task.
 * Follows the mandatory BloomQuest specification:
 * - Planned duration and actual duration remain separate
 * - Difference is actual - planned (e.g., 45 - 60 = -15m)
 * - Shorter duration does NOT downgrade outcome
 * - Notes remain 'None' unless explicitly provided
 */
export function computeTaskPlannedVsActual(task: TimeBlockTask): TaskPlannedVsActual {
  const planned = task.estimatedDurationMinutes || 0;
  const actual = task.completed
    ? (task.actualDurationMinutes !== undefined ? task.actualDurationMinutes : planned)
    : (task.actualDurationMinutes || planned);
  const diff = actual - planned;
  let diffLabel = 'On schedule';
  if (diff < 0) {
    diffLabel = `${Math.abs(diff)}m under planned duration`;
  } else if (diff > 0) {
    diffLabel = `${diff}m over planned duration`;
  }

  const startTime = task.scheduledTime || '09:00';
  const endTime = task.plannedEndTime || calculateEndTime(startTime, planned);

  return {
    taskId: task.id,
    title: task.title,
    plannedDurationMinutes: planned,
    actualDurationMinutes: actual,
    plannedMinutes: planned,
    actualMinutes: actual,
    differenceMinutes: diff,
    differenceLabel: diffLabel,
    differenceSummary: diffLabel,
    outcome: task.outcome || (task.completed ? 'completed' : 'scheduled'),
    notes: task.actualNotes && task.actualNotes.trim().length > 0 ? task.actualNotes.trim() : (task.notes && task.notes.trim().length > 0 ? task.notes.trim() : 'None'),
    plannedStartTime: startTime,
    plannedEndTime: endTime
  };
}

// Trigger browser Web Notification with sound fallback
export async function sendCheckpointNotification(title: string, body: string, icon = '⏱️'): Promise<boolean> {
  if (typeof window === 'undefined') return false;

  if ('Notification' in window) {
    if (Notification.permission === 'granted') {
      try {
        new Notification(`${icon} ${title}`, {
          body,
          icon: '/icon.svg',
          badge: '/icon.svg'
        });
        return true;
      } catch (e) {
        console.warn('Native notification failed', e);
      }
    } else if (Notification.permission !== 'denied') {
      const perm = await Notification.requestPermission();
      if (perm === 'granted') {
        try {
          new Notification(`${icon} ${title}`, {
            body,
            icon: '/icon.svg'
          });
          return true;
        } catch (e) {
          console.warn('Notification prompt allowed but send failed', e);
        }
      }
    }
  }

  // Play audio chime as fallback
  try {
    const audioCtx = new (window.AudioContext || (window as unknown as { webkitAudioContext: typeof AudioContext }).webkitAudioContext)();
    const osc = audioCtx.createOscillator();
    const gain = audioCtx.createGain();
    osc.type = 'sine';
    osc.frequency.setValueAtTime(587.33, audioCtx.currentTime); // D5
    osc.frequency.exponentialRampToValueAtTime(880, audioCtx.currentTime + 0.15); // A5
    gain.gain.setValueAtTime(0.2, audioCtx.currentTime);
    gain.gain.exponentialRampToValueAtTime(0.001, audioCtx.currentTime + 0.4);
    osc.connect(gain);
    gain.connect(audioCtx.destination);
    osc.start();
    osc.stop(audioCtx.currentTime + 0.4);
  } catch (e) {
    // Ignore audio context error
  }

  return false;
}

// === GOOGLE CALENDAR MULTI-VIEW UTILITIES ===

export function formatDateISO(d: Date): string {
  const year = d.getFullYear();
  const month = String(d.getMonth() + 1).padStart(2, '0');
  const day = String(d.getDate()).padStart(2, '0');
  return `${year}-${month}-${day}`;
}

export function parseDateISO(dStr: string): Date {
  const [y, m, d] = dStr.split('-').map(Number);
  return new Date(y, (m || 1) - 1, d || 1);
}

export function getWeekDays(baseDate: Date): Date[] {
  const current = new Date(baseDate);
  const dayOfWeek = current.getDay(); // 0 is Sunday, 1 is Monday...
  // Normalize Monday as first day: Monday is 0, Sunday is 6
  const diffToMonday = dayOfWeek === 0 ? -6 : 1 - dayOfWeek;
  const monday = new Date(current);
  monday.setDate(current.getDate() + diffToMonday);

  const days: Date[] = [];
  for (let i = 0; i < 7; i++) {
    const nextDay = new Date(monday);
    nextDay.setDate(monday.getDate() + i);
    days.push(nextDay);
  }
  return days;
}

export function getThreeDays(baseDate: Date): Date[] {
  const days: Date[] = [];
  for (let i = 0; i < 3; i++) {
    const next = new Date(baseDate);
    next.setDate(baseDate.getDate() + i);
    days.push(next);
  }
  return days;
}

export function getMonthGridDays(year: number, month: number): Date[] {
  const firstDayOfMonth = new Date(year, month, 1);
  const dayOfWeek = firstDayOfMonth.getDay(); // 0 Sunday, 1 Monday...
  const diffToMonday = dayOfWeek === 0 ? -6 : 1 - dayOfWeek;
  const startGrid = new Date(firstDayOfMonth);
  startGrid.setDate(firstDayOfMonth.getDate() + diffToMonday);

  const days: Date[] = [];
  for (let i = 0; i < 35; i++) {
    // 5 weeks grid
    const next = new Date(startGrid);
    next.setDate(startGrid.getDate() + i);
    days.push(next);
  }
  return days;
}

export function formatMonthTitle(d: Date): string {
  return d.toLocaleDateString('en-US', { month: 'long', year: 'numeric' });
}

export function formatDayHeader(d: Date): { dayName: string; dayNum: number; isToday: boolean } {
  const dayName = d.toLocaleDateString('en-US', { weekday: 'short' });
  const dayNum = d.getDate();
  const today = new Date();
  const isToday =
    d.getDate() === today.getDate() &&
    d.getMonth() === today.getMonth() &&
    d.getFullYear() === today.getFullYear();

  return { dayName, dayNum, isToday };
}

export function parseTimeMinutes(timeStr: string): number {
  if (!timeStr) return 9 * 60; // default 09:00
  const [hStr, mStr] = timeStr.split(':');
  return (parseInt(hStr, 10) || 0) * 60 + (parseInt(mStr, 10) || 0);
}

export function formatMinutesToTime(totalMins: number): string {
  const h = Math.floor(totalMins / 60) % 24;
  const m = totalMins % 60;
  return `${String(h).padStart(2, '0')}:${String(m).padStart(2, '0')}`;
}

export function syncWorkoutToTimeline(session: {
  routineName: string;
  durationMinutes: number;
  date?: string;
  notes?: string;
}): void {
  try {
    const currentState = loadTimeBlockingState();
    const dateStr = session.date || getTodayStr();
    const currentSlot = getCurrentTimeSlot();
    const taskId = 'tb_workout_' + Date.now();
    const workoutDuration = Math.max(15, session.durationMinutes || 45);
    const workoutTask: TimeBlockTask = {
      id: taskId,
      title: session.routineName || 'Calisthenics & Physical Training',
      category: 'fitness',
      estimatedDurationMinutes: workoutDuration,
      actualDurationMinutes: workoutDuration,
      scheduledTime: currentSlot,
      date: dateStr,
      completed: true,
      completedAt: new Date().toISOString(),
      inTimeline: true,
      notes: session.notes || 'Workout auto-synced to timeline'
    };
    currentState.tasks.push(workoutTask);
    saveTimeBlockingState(currentState);
  } catch (err) {
    console.warn('[TimeBlockingEngine] Failed to auto-sync workout to timeline', err);
  }
}

/**
 * Milestone 13 — Task L: Advanced Overlap Detection & Dynamic Buffer Analysis
 */
export interface TimeBlockOverlap<T = any> {
  blockAId: string;
  blockBId: string;
  blockA?: T;
  blockB?: T;
  date?: string;
  overlapMinutes: number;
}

export function detectTimeBlockOverlaps<T extends { id: string; date?: string; scheduledTime?: string; startTime?: string; endTime?: string; estimatedDurationMinutes?: number; durationMinutes?: number }>(
  blocks: T[]
): TimeBlockOverlap<T>[] {
  const overlaps: TimeBlockOverlap<T>[] = [];
  const parsed = blocks.map(b => {
    const timeStr = b.startTime || b.scheduledTime || '';
    const startM = parseTimeMinutes(timeStr);
    const dur = b.estimatedDurationMinutes || b.durationMinutes || 30;
    const endM = b.endTime ? parseTimeMinutes(b.endTime) : startM + dur;
    return { raw: b, id: b.id, date: b.date || '', startM, endM };
  }).filter(b => !isNaN(b.startM) && !isNaN(b.endM));

  for (let i = 0; i < parsed.length; i++) {
    for (let j = i + 1; j < parsed.length; j++) {
      const a = parsed[i];
      const b = parsed[j];
      // Only compare blocks occurring on the same date (or if both have no date specified)
      if (a.date && b.date && a.date !== b.date) {
        continue;
      }
      const maxStart = Math.max(a.startM, b.startM);
      const minEnd = Math.min(a.endM, b.endM);
      if (minEnd > maxStart) {
        overlaps.push({
          blockAId: a.id,
          blockBId: b.id,
          blockA: a.raw,
          blockB: b.raw,
          date: a.date || b.date,
          overlapMinutes: minEnd - maxStart
        });
      }
    }
  }
  return overlaps;
}

/**
 * Milestone 13 — Tasks J & K: Composite Completion Math for Multi-Task Allocation in Time Blocks
 */
export function calculateGroupedBlockProgress(
  allocatedTaskIdsOrBlock: string[] | undefined | { allocatedTaskIds?: string[] },
  allTasks: Array<{ id: string; status?: string; completed?: boolean }>
): { totalTasks: number; completedTasks: number; percent: number; percentComplete: number } {
  let ids: string[] = [];
  if (Array.isArray(allocatedTaskIdsOrBlock)) {
    ids = allocatedTaskIdsOrBlock;
  } else if (allocatedTaskIdsOrBlock && typeof allocatedTaskIdsOrBlock === 'object' && Array.isArray(allocatedTaskIdsOrBlock.allocatedTaskIds)) {
    ids = allocatedTaskIdsOrBlock.allocatedTaskIds;
  }

  if (!ids || ids.length === 0) {
    return { totalTasks: 0, completedTasks: 0, percent: 0, percentComplete: 0 };
  }
  const matching = allTasks.filter(t => ids.includes(t.id));
  if (matching.length === 0) {
    return { totalTasks: ids.length, completedTasks: 0, percent: 0, percentComplete: 0 };
  }
  const doneCount = matching.filter(t => t.status === 'done' || t.completed).length;
  const percent = Math.round((doneCount / matching.length) * 100);
  return {
    totalTasks: matching.length,
    completedTasks: doneCount,
    percent,
    percentComplete: percent
  };
}

// === SECTION 1: CONSECUTIVE TIME RANGE SPLIT & UNPLANNED TIME HELPERS ===

export interface ConsecutiveBlockSegmentInput {
  id?: string;
  title: string;
  durationMinutes: number;
  category: string;
  notes?: string;
  hardAlarmEnabled?: boolean;
}

/**
 * Creates genuine, independently tracked consecutive blocks within an overall time period.
 * Example: 10:10 PM - 10:40 PM split into Block 1 (10m: 10:10-10:20) and Block 2 (20m: 10:20-10:40).
 */
export function createConsecutiveBlockSeries(
  arg1: string | { parentRangeId?: string; startTime?: string; startSlot?: string; date: string; segments: ConsecutiveBlockSegmentInput[] },
  arg2?: string,
  arg3?: string,
  arg4?: ConsecutiveBlockSegmentInput[]
): TimeBlockTask[] {
  let parentRangeId: string;
  let startSlot: string;
  let date: string;
  let segments: ConsecutiveBlockSegmentInput[];

  if (typeof arg1 === 'object') {
    parentRangeId = arg1.parentRangeId || `range_${Date.now()}`;
    startSlot = arg1.startTime || arg1.startSlot || '09:00';
    date = arg1.date;
    segments = arg1.segments;
  } else {
    parentRangeId = arg1;
    startSlot = arg2 || '09:00';
    date = arg3 || getTodayStr();
    segments = arg4 || [];
  }

  let currentStartMinutes = parseTimeMinutes(startSlot);
  const total = segments.length;

  return segments.map((seg, idx) => {
    const startH = Math.floor(currentStartMinutes / 60) % 24;
    const startM = currentStartMinutes % 60;
    const scheduledTime = `${String(startH).padStart(2, '0')}:${String(startM).padStart(2, '0')}`;

    const dur = seg.durationMinutes;
    const endMinutes = currentStartMinutes + dur;
    const endH = Math.floor(endMinutes / 60) % 24;
    const endM = endMinutes % 60;
    const plannedEndTime = `${String(endH).padStart(2, '0')}:${String(endM).padStart(2, '0')}`;

    currentStartMinutes = endMinutes;

    return {
      id: seg.id || `tb_block_${Date.now()}_${idx}_${Math.random().toString(36).substring(2, 7)}`,
      title: seg.title.trim() || `Block ${idx + 1}`,
      category: seg.category || 'deep_work',
      estimatedDurationMinutes: dur,
      actualDurationMinutes: dur,
      scheduledTime,
      plannedEndTime,
      date,
      completed: false,
      inTimeline: true,
      notes: seg.notes || '',
      parentRangeId,
      orderInSeries: idx + 1,
      seriesTotalBlocks: total,
      normalCheckInRequired: true,
      hardAlarmEnabled: !!seg.hardAlarmEnabled,
      checkInStatus: 'pending'
    };
  });
}

/**
 * Recalculates consecutive start and planned end times for a series of blocks when durations or order change.
 */
export function recalculateConsecutiveBlockSeries(
  tasksInSeries: TimeBlockTask[],
  initialStartTime?: string
): TimeBlockTask[] {
  if (tasksInSeries.length === 0) return [];
  const sorted = [...tasksInSeries].sort((a, b) => (a.orderInSeries ?? 0) - (b.orderInSeries ?? 0));
  const baseStart = initialStartTime || sorted[0].scheduledTime || '09:00';
  let curM = parseTimeMinutes(baseStart);
  const total = sorted.length;

  return sorted.map((task, idx) => {
    const startH = Math.floor(curM / 60) % 24;
    const startM = curM % 60;
    const scheduledTime = `${String(startH).padStart(2, '0')}:${String(startM).padStart(2, '0')}`;

    const dur = task.estimatedDurationMinutes || 15;
    const endMins = curM + dur;
    const endH = Math.floor(endMins / 60) % 24;
    const endM = endMins % 60;
    const plannedEndTime = `${String(endH).padStart(2, '0')}:${String(endM).padStart(2, '0')}`;

    curM = endMins;

    return {
      ...task,
      scheduledTime,
      plannedEndTime,
      orderInSeries: idx + 1,
      seriesTotalBlocks: total
    };
  });
}

/**
 * Evaluates whether an unplanned time log overlaps planned timeline blocks on the same date.
 * Guarantees that planned and unplanned logs remain separate without silent double-counting.
 */
export function checkUnplannedTimeOverlap(
  arg1: { date?: string; startTime: string; endTime?: string; durationMinutes?: number } | string,
  arg2: TimeBlockTask[] | string,
  arg3?: TimeBlockTask[],
  arg4?: string
): {
  hasConflict: boolean;
  hasOverlap: boolean;
  conflictingTasks: TimeBlockTask[];
  conflictMessage: string;
  conflictDetails: string;
} {
  let date: string | undefined;
  let startTime: string;
  let endTime: string | undefined;
  let durationMinutes: number | undefined;
  let plannedTasks: TimeBlockTask[];

  if (typeof arg1 === 'object') {
    date = arg1.date;
    startTime = arg1.startTime;
    endTime = arg1.endTime;
    durationMinutes = arg1.durationMinutes;
    plannedTasks = Array.isArray(arg2) ? arg2 : [];
  } else {
    startTime = arg1;
    endTime = typeof arg2 === 'string' ? arg2 : undefined;
    plannedTasks = Array.isArray(arg3) ? arg3 : (Array.isArray(arg2) ? arg2 : []);
    date = arg4;
  }

  if (!isValidHHMM(startTime)) {
    return {
      hasConflict: false,
      hasOverlap: false,
      conflictingTasks: [],
      conflictMessage: '',
      conflictDetails: ''
    };
  }

  const uStart = parseTimeMinutes(startTime.trim());
  const uEnd = endTime && isValidHHMM(endTime) && endTime.trim() !== startTime.trim()
    ? parseTimeMinutes(endTime.trim())
    : uStart + (durationMinutes || 60);

  const sameDayTasks = plannedTasks.filter(t => {
    if (date && t.date && t.date !== date) return false;
    return !!t.scheduledTime;
  });

  const conflicting: TimeBlockTask[] = [];

  for (const t of sameDayTasks) {
    const tStart = parseTimeMinutes(t.scheduledTime);
    const dur = t.estimatedDurationMinutes || 30;
    const tEnd = t.plannedEndTime ? parseTimeMinutes(t.plannedEndTime) : tStart + dur;

    // Standard interval overlap condition
    if (Math.max(uStart, tStart) < Math.min(uEnd, tEnd)) {
      conflicting.push(t);
    }
  }

  const conflictMessage = conflicting.length > 0
    ? `Notice: This unplanned period (${startTime}–${endTime || 'end'}) overlaps ${conflicting.length} planned block(s): ${conflicting.map(c => `"${c.title}" (${c.scheduledTime})`).join(', ')}. Both records remain distinct and are not double-counted.`
    : '';

  return {
    hasConflict: conflicting.length > 0,
    hasOverlap: conflicting.length > 0,
    conflictingTasks: conflicting,
    conflictMessage,
    conflictDetails: conflictMessage
  };
}

/**
 * Canonical chronological sorting for TimeBlockTask array.
 * Strictly guarantees that tasks are ordered by their start time minutes regardless of creation order.
 * Tie-breaker 1: End time minutes
 * Tie-breaker 2: Series index (orderInSeries)
 * Tie-breaker 3: ID string comparison
 */
export function sortTimeBlockTasksChronologically(tasks: TimeBlockTask[]): TimeBlockTask[] {
  if (!Array.isArray(tasks) || tasks.length <= 1) return [...(tasks || [])];
  
  return [...tasks].sort((a, b) => {
    // 1. Primary: Start time
    const aStart = parseTimeMinutes(a.scheduledTime || '09:00');
    const bStart = parseTimeMinutes(b.scheduledTime || '09:00');
    if (aStart !== bStart) {
      return aStart - bStart;
    }

    // 2. Secondary: End time
    const aDur = a.estimatedDurationMinutes || 30;
    const bDur = b.estimatedDurationMinutes || 30;
    const aEnd = a.plannedEndTime ? parseTimeMinutes(a.plannedEndTime) : aStart + aDur;
    const bEnd = b.plannedEndTime ? parseTimeMinutes(b.plannedEndTime) : bStart + bDur;
    if (aEnd !== bEnd) {
      return aEnd - bEnd;
    }

    // 3. Consecutive series order if present
    const aOrder = a.orderInSeries ?? 0;
    const bOrder = b.orderInSeries ?? 0;
    if (aOrder !== bOrder) {
      return aOrder - bOrder;
    }

    // 4. Fallback deterministic tie-breaker
    return (a.id || '').localeCompare(b.id || '');
  });
}

/**
 * Adds a new custom category to state and persists it.
 */
export function addCustomCategory(
  state: TimeBlockingState,
  category: { name: string; icon?: string; colorClass?: string; hexColor?: string }
): { state: TimeBlockingState; category: CategoryTag } {
  const catId = `custom_${Date.now()}_${Math.random().toString(36).slice(2, 6)}`;
  const newCat: CategoryTag = {
    id: catId,
    name: category.name.trim() || 'Custom Category',
    icon: category.icon || '•',
    colorClass: category.colorClass || 'bg-[var(--surface-sunken)] text-[var(--ember-text)] border-[var(--line)]',
    hexColor: category.hexColor || 'var(--ember)',
    isCustom: true,
    isArchived: false
  };

  const updatedCategories = [...(state.categories || DEFAULT_CATEGORY_REGISTRY), newCat];
  const updatedState: TimeBlockingState = {
    ...state,
    categories: updatedCategories
  };

  saveTimeBlockingState(updatedState);
  return { state: updatedState, category: newCat };
}

/**
 * Archives or unarchives a category in state.
 */
export function archiveCategory(
  state: TimeBlockingState,
  categoryId: string,
  isArchived: boolean = true
): TimeBlockingState {
  const updatedCategories = (state.categories || DEFAULT_CATEGORY_REGISTRY).map(cat => {
    if (cat.id === categoryId) {
      return { ...cat, isArchived };
    }
    return cat;
  });

  const updatedState: TimeBlockingState = {
    ...state,
    categories: updatedCategories
  };

  saveTimeBlockingState(updatedState);
  return updatedState;
}

/**
 * Renames a category and updates existing task references.
 */
export function renameCategory(
  state: TimeBlockingState,
  categoryId: string,
  newName: string
): TimeBlockingState {
  const trimmed = newName.trim();
  if (!trimmed) return state;

  const updatedCategories = (state.categories || DEFAULT_CATEGORY_REGISTRY).map(cat => {
    if (cat.id === categoryId) {
      return { ...cat, name: trimmed };
    }
    return cat;
  });

  const updatedState: TimeBlockingState = {
    ...state,
    categories: updatedCategories
  };

  saveTimeBlockingState(updatedState);
  return updatedState;
}

// === SLICE 2: PAST-TIME LOGGING PURE HELPERS ===

const HHMM_REGEX = /^([01]\d|2[0-3]):[0-5]\d$/;
const ISO_DATE_ONLY_REGEX = /^\d{4}-\d{2}-\d{2}$/;
const VALID_PERIODS: PastTimePeriod[] = ['morning', 'afternoon', 'evening', 'night', 'anytime'];
const VALID_ORIGINS: PastTimeOrigin[] = ['planned', 'unscheduled', 'existing_task'];
const VALID_OUTCOMES: PastTimeOutcome[] = [
  'completed',
  'partly_done',
  'interrupted',
  'overran',
  'blocked',
  'replaced',
  'abandoned'
];

export const DEFAULT_PAST_TIME_FRICTION_TAGS: Array<{ id: string; label: string }> = [
  { id: 'distraction', label: 'Distraction' },
  { id: 'fatigue', label: 'Low energy' },
  { id: 'urgent_request', label: 'Urgent request' },
  { id: 'unclear_scope', label: 'Unclear scope' },
  { id: 'overestimated', label: 'Underestimated time' },
  { id: 'context_switch', label: 'Context switch' }
];

export const MAX_PAST_TIME_EDIT_HISTORY = 20;

export const VALID_ENERGY_CHECKINS: EnergyCheckInLevel[] = [
  'low',
  'steady',
  'high',
  'prefer_not_to_say'
];

export interface PastTimeLogDraft {
  existingLogId?: string;
  date: string;
  title: string;
  category: string;
  timePrecision: PastTimePrecision;
  startTime: string;
  endTime: string;
  timePeriod: PastTimePeriod;
  durationMinutes: number;
  origin: PastTimeOrigin;
  linkedBlockId?: string;
  linkedTaskId?: string;
  whatWasDone?: string;
  outcome: PastTimeOutcome;
  partialCompletionPercent?: number;
  interrupted?: boolean;
  frictionTags?: string[];
  frictionReason?: string;
  nextAdjustment?: string;
  energyBefore?: EnergyCheckInLevel;
  energyAfter?: EnergyCheckInLevel;
  notes?: string;
}

export function isValidHHMM(raw?: string | null): boolean {
  return Boolean(raw && HHMM_REGEX.test(raw.trim()));
}

export function formatPastTimePeriodLabel(period?: string): string {
  switch ((period || '').trim().toLowerCase()) {
    case 'morning':
      return 'Morning';
    case 'afternoon':
      return 'Afternoon';
    case 'evening':
      return 'Evening';
    case 'night':
      return 'Night';
    default:
      return 'Anytime';
  }
}

export function formatPastTimeOutcomeLabel(outcome?: string): string {
  switch ((outcome || '').trim().toLowerCase()) {
    case 'completed':
      return 'Completed';
    case 'partly_done':
      return 'Partly done';
    case 'interrupted':
      return 'Interrupted';
    case 'overran':
      return 'Overran';
    case 'blocked':
      return 'Blocked';
    case 'replaced':
      return 'Replaced';
    case 'abandoned':
      return 'Abandoned';
    default:
      return 'Logged';
  }
}

export function formatPastTimeWindowLabel(log: UnplannedTimeLog): string {
  const isApprox = log.timePrecision === 'approximate' || !isValidHHMM(log.startTime);
  if (!isApprox && isValidHHMM(log.endTime)) {
    return `${log.startTime.trim()}–${log.endTime.trim()}`;
  }
  if (!isApprox) {
    return `${log.startTime.trim()} (~${Math.max(5, log.durationMinutes)}m)`;
  }
  return `~${formatPastTimePeriodLabel(log.timePeriod)} (~${Math.max(5, log.durationMinutes)}m)`;
}

export function validatePastTimeLogDraft(draft: PastTimeLogDraft): string | null {
  if (!draft.title || !draft.title.trim()) {
    return 'Enter what you worked on before saving.';
  }
  if (!Number.isFinite(draft.durationMinutes) || draft.durationMinutes < 5 || draft.durationMinutes > 1440) {
    return 'Duration must be between 5 and 1,440 minutes.';
  }
  if (draft.timePrecision === 'exact') {
    if (!isValidHHMM(draft.startTime)) {
      return 'Enter a valid start time in HH:mm format (or switch to Approximate).';
    }
    if (draft.endTime && draft.endTime.trim() && !isValidHHMM(draft.endTime)) {
      return 'Enter a valid end time in HH:mm format.';
    }
    if (draft.endTime && draft.endTime.trim()) {
      const s = parseTimeMinutes(draft.startTime.trim());
      const e = parseTimeMinutes(draft.endTime.trim());
      if (e <= s) {
        return 'End time must be later than start time.';
      }
    }
  }
  if (
    draft.partialCompletionPercent !== undefined &&
    (draft.partialCompletionPercent < 0 || draft.partialCompletionPercent > 100)
  ) {
    return 'Completion percentage must be between 0% and 100%.';
  }
  return null;
}

export function normalizePastTimeLog(
  log: UnplannedTimeLog,
  todayStr: string = getTodayStr(),
  fallbackId?: string
): UnplannedTimeLog {
  const cleanId = (log.id || '').trim() || fallbackId || 'upl_norm';
  const cleanDate = log.date && ISO_DATE_ONLY_REGEX.test(log.date.trim()) ? log.date.trim() : todayStr;
  const cleanTitle = (log.title || '').trim() || 'Past session';
  const cleanCategory = (log.category || '').trim() || 'admin';
  const hasValidStart = isValidHHMM(log.startTime);
  const requestedPrecision = (log.timePrecision || '').trim().toLowerCase();

  const resolvedPrecision: PastTimePrecision =
    requestedPrecision === 'exact'
      ? hasValidStart
        ? 'exact'
        : 'approximate'
      : requestedPrecision === 'approximate'
      ? 'approximate'
      : hasValidStart
      ? 'exact'
      : 'approximate';

  const normPeriodRaw = (log.timePeriod || '').trim().toLowerCase() as PastTimePeriod;
  const normalizedPeriod = VALID_PERIODS.includes(normPeriodRaw) ? normPeriodRaw : undefined;

  let finalStart = '';
  let finalEnd = '';
  let finalDuration = 30;
  let finalPeriod: PastTimePeriod | undefined = normalizedPeriod;
  let finalHasConflict = log.hasConflictWithPlanned;
  let finalConflictDetails = log.conflictDetails?.trim() || undefined;

  if (resolvedPrecision === 'approximate') {
    finalStart = '';
    finalEnd = '';
    finalDuration = Math.min(1440, Math.max(5, Math.round(log.durationMinutes > 0 ? log.durationMinutes : 30)));
    finalPeriod = normalizedPeriod || 'anytime';
    finalHasConflict = false;
    finalConflictDetails = undefined;
  } else {
    finalStart = log.startTime.trim();
    const sMin = parseTimeMinutes(finalStart);
    const endRaw = (log.endTime || '').trim();
    if (isValidHHMM(endRaw) && parseTimeMinutes(endRaw) > sMin) {
      const eMin = parseTimeMinutes(endRaw);
      finalEnd = endRaw;
      finalDuration =
        log.durationMinutes >= 5 && log.durationMinutes <= 1440
          ? Math.round(log.durationMinutes)
          : Math.min(1440, Math.max(5, eMin - sMin));
    } else {
      finalDuration = Math.min(1440, Math.max(5, Math.round(log.durationMinutes > 0 ? log.durationMinutes : 30)));
      finalEnd = formatMinutesToTime(Math.min(23 * 60 + 59, sMin + finalDuration));
    }
  }

  const originRaw = (log.origin || '').trim().toLowerCase() as PastTimeOrigin;
  const resolvedOrigin: PastTimeOrigin = VALID_ORIGINS.includes(originRaw)
    ? originRaw
    : log.linkedBlockId
    ? 'planned'
    : log.linkedTaskId
    ? 'existing_task'
    : 'unscheduled';

  const outcomeRaw = (log.outcome || '').trim().toLowerCase() as PastTimeOutcome;
  const resolvedOutcome = VALID_OUTCOMES.includes(outcomeRaw) ? outcomeRaw : undefined;

  const resolvedPartial =
    log.partialCompletionPercent !== undefined
      ? Math.min(100, Math.max(0, Math.round(log.partialCompletionPercent)))
      : undefined;

  const resolvedTags = Array.isArray(log.frictionTags)
    ? Array.from(new Set(log.frictionTags.map(t => t.trim()).filter(Boolean)))
    : undefined;

  const resolvedHistory = Array.isArray(log.editHistory) && log.editHistory.length > 0
    ? log.editHistory.slice(-MAX_PAST_TIME_EDIT_HISTORY)
    : undefined;

  const energyBeforeRaw = (log.energyBefore || '').trim().toLowerCase() as EnergyCheckInLevel;
  const resolvedEnergyBefore = VALID_ENERGY_CHECKINS.includes(energyBeforeRaw)
    ? energyBeforeRaw
    : undefined;
  const energyAfterRaw = (log.energyAfter || '').trim().toLowerCase() as EnergyCheckInLevel;
  const resolvedEnergyAfter = VALID_ENERGY_CHECKINS.includes(energyAfterRaw)
    ? energyAfterRaw
    : undefined;

  return {
    ...log,
    id: cleanId,
    date: cleanDate,
    startTime: finalStart,
    endTime: finalEnd,
    durationMinutes: finalDuration,
    title: cleanTitle,
    category: cleanCategory,
    notes: log.notes?.trim() || undefined,
    hasConflictWithPlanned: finalHasConflict,
    conflictDetails: finalConflictDetails,
    timePrecision: resolvedPrecision,
    timePeriod: finalPeriod,
    origin: resolvedOrigin,
    linkedBlockId: resolvedOrigin === 'planned' ? log.linkedBlockId?.trim() || undefined : undefined,
    linkedTaskId: resolvedOrigin === 'existing_task' ? log.linkedTaskId?.trim() || undefined : undefined,
    whatWasDone: log.whatWasDone?.trim() || undefined,
    outcome: resolvedOutcome,
    partialCompletionPercent: resolvedPartial,
    frictionTags: resolvedTags && resolvedTags.length > 0 ? resolvedTags : undefined,
    frictionReason: log.frictionReason?.trim() || undefined,
    nextAdjustment: log.nextAdjustment?.trim() || undefined,
    energyBefore: resolvedEnergyBefore,
    energyAfter: resolvedEnergyAfter,
    updatedAt: log.updatedAt?.trim() || undefined,
    editHistory: resolvedHistory
  };
}

export function normalizePastTimeLogs(
  logs: UnplannedTimeLog[],
  todayStr: string = getTodayStr()
): UnplannedTimeLog[] {
  if (!Array.isArray(logs) || logs.length === 0) return [];
  const byId = new Map<string, UnplannedTimeLog>();
  logs.forEach((raw, idx) => {
    if (!raw || typeof raw !== 'object') return;
    const norm = normalizePastTimeLog(raw, todayStr, `upl_legacy_${idx}`);
    const existing = byId.get(norm.id);
    if (!existing) {
      byId.set(norm.id, norm);
    } else {
      const existingStamp = existing.updatedAt || existing.createdAt || '';
      const candidateStamp = norm.updatedAt || norm.createdAt || '';
      if (candidateStamp > existingStamp) {
        byId.set(norm.id, norm);
      }
    }
  });
  return Array.from(byId.values());
}

export function upsertPastTimeLog(
  existingLogs: UnplannedTimeLog[],
  draft: PastTimeLogDraft,
  plannedTasks: TimeBlockTask[],
  todayStr: string = getTodayStr(),
  nowIso: string = new Date().toISOString(),
  nowMs: number = Date.now()
): { logs: UnplannedTimeLog[]; saved: UnplannedTimeLog } {
  const precision: PastTimePrecision =
    draft.timePrecision === 'exact' && isValidHHMM(draft.startTime) ? 'exact' : 'approximate';

  let resolvedStart = '';
  let resolvedEnd = '';
  const safeDuration = Math.min(1440, Math.max(5, Math.round(draft.durationMinutes || 30)));

  if (precision === 'exact') {
    resolvedStart = draft.startTime.trim();
    const sMin = parseTimeMinutes(resolvedStart);
    const endTrimmed = (draft.endTime || '').trim();
    resolvedEnd =
      isValidHHMM(endTrimmed) && parseTimeMinutes(endTrimmed) > sMin
        ? endTrimmed
        : formatMinutesToTime(Math.min(23 * 60 + 59, sMin + safeDuration));
  }

  const overlap =
    precision === 'exact'
      ? checkUnplannedTimeOverlap(
          {
            date: draft.date || todayStr,
            startTime: resolvedStart,
            endTime: resolvedEnd,
            durationMinutes: safeDuration
          },
          plannedTasks
        )
      : null;

  const normalizedOrigin: PastTimeOrigin = VALID_ORIGINS.includes(draft.origin) ? draft.origin : 'unscheduled';
  const normalizedOutcome: PastTimeOutcome = VALID_OUTCOMES.includes(draft.outcome) ? draft.outcome : 'completed';
  const partialPct =
    normalizedOutcome === 'partly_done' || normalizedOutcome === 'interrupted'
      ? draft.partialCompletionPercent
      : undefined;

  const existing = draft.existingLogId
    ? existingLogs.find(l => l.id === draft.existingLogId)
    : undefined;

  let logId = existing?.id;
  if (!logId) {
    const idSet = new Set(existingLogs.map(l => l.id));
    let candidate = `upl_${nowMs}`;
    let suffix = 1;
    while (idSet.has(candidate)) {
      candidate = `upl_${nowMs}_${suffix++}`;
    }
    logId = candidate;
  }

  let nextHistory: PastTimeEditEntry[] | undefined = existing?.editHistory;
  if (existing) {
    const changes: string[] = [];
    if (existing.durationMinutes !== safeDuration) {
      changes.push(`duration ${existing.durationMinutes}m → ${safeDuration}m`);
    }
    if ((existing.outcome || '') !== normalizedOutcome) {
      changes.push(
        `outcome ${formatPastTimeOutcomeLabel(existing.outcome)} → ${formatPastTimeOutcomeLabel(normalizedOutcome)}`
      );
    }
    const prevWin = formatPastTimeWindowLabel(existing);
    const nextWin = formatPastTimeWindowLabel({
      id: logId,
      date: draft.date || todayStr,
      startTime: resolvedStart,
      endTime: resolvedEnd,
      durationMinutes: safeDuration,
      title: draft.title,
      category: draft.category,
      createdAt: existing.createdAt,
      timePrecision: precision,
      timePeriod: precision === 'approximate' ? draft.timePeriod : undefined
    });
    if (prevWin !== nextWin) {
      changes.push(`window ${prevWin} → ${nextWin}`);
    }
    if (existing.title.trim() !== draft.title.trim()) {
      changes.push('title updated');
    }
    const summary = changes.length > 0 ? changes.join('; ') : 'Edited past log details';
    const entry: PastTimeEditEntry = {
      editedAt: nowIso,
      summary,
      previousDurationMinutes: existing.durationMinutes,
      previousOutcome: existing.outcome
    };
    nextHistory = [...(existing.editHistory || []), entry].slice(-MAX_PAST_TIME_EDIT_HISTORY);
  }

  const built = normalizePastTimeLog(
    {
      id: logId,
      date: draft.date || todayStr,
      startTime: resolvedStart,
      endTime: resolvedEnd,
      durationMinutes: safeDuration,
      title: draft.title.trim(),
      category: draft.category || 'admin',
      notes: draft.notes,
      createdAt: existing?.createdAt || nowIso,
      hasConflictWithPlanned: precision === 'exact' ? Boolean(overlap?.hasOverlap) : false,
      conflictDetails: precision === 'exact' ? overlap?.conflictDetails || undefined : undefined,
      timePrecision: precision,
      timePeriod: precision === 'approximate' ? draft.timePeriod || 'anytime' : undefined,
      origin: normalizedOrigin,
      linkedBlockId: normalizedOrigin === 'planned' ? draft.linkedBlockId : undefined,
      linkedTaskId: normalizedOrigin === 'existing_task' ? draft.linkedTaskId : undefined,
      whatWasDone: draft.whatWasDone,
      outcome: normalizedOutcome,
      partialCompletionPercent: partialPct,
      interrupted:
        Boolean(draft.interrupted) ||
        normalizedOutcome === 'interrupted' ||
        Boolean(draft.frictionTags && draft.frictionTags.length > 0) ||
        Boolean(draft.frictionReason && draft.frictionReason.trim()),
      frictionTags: draft.frictionTags,
      frictionReason: draft.frictionReason,
      nextAdjustment: draft.nextAdjustment,
      energyBefore: draft.energyBefore,
      energyAfter: draft.energyAfter,
      updatedAt: existing ? nowIso : undefined,
      editHistory: nextHistory
    },
    todayStr
  );

  const logs = existing
    ? existingLogs.map(item => (item.id === existing.id ? built : item))
    : [built, ...existingLogs];
  return { logs, saved: built };
}

export function resolvePastTimeLinkStatus(
  log: UnplannedTimeLog,
  blocks: TimeBlockTask[],
  connectedTasks: ConnectedTask[] = [],
  nodes: NodeItem[] = []
): { origin: PastTimeOrigin; displayLabel: string; isOrphaned: boolean } {
  const origin: PastTimeOrigin = VALID_ORIGINS.includes(log.origin as PastTimeOrigin)
    ? (log.origin as PastTimeOrigin)
    : log.linkedBlockId
    ? 'planned'
    : log.linkedTaskId
    ? 'existing_task'
    : 'unscheduled';

  if (origin === 'planned') {
    if (!log.linkedBlockId) return { origin, displayLabel: 'Planned block', isOrphaned: false };
    const found = blocks.find(b => b.id === log.linkedBlockId);
    return found
      ? {
          origin,
          displayLabel: `Planned: ${found.title}${found.scheduledTime ? ` (${found.scheduledTime})` : ''}`,
          isOrphaned: false
        }
      : { origin, displayLabel: 'Original item removed', isOrphaned: true };
  }

  if (origin === 'existing_task') {
    if (!log.linkedTaskId) return { origin, displayLabel: 'Existing task', isOrphaned: false };
    const t = connectedTasks.find(x => x.id === log.linkedTaskId);
    const b = blocks.find(x => x.id === log.linkedTaskId);
    const n = nodes.find(x => x.id === log.linkedTaskId);
    const label = t?.title || b?.title || n?.n;
    return label
      ? { origin, displayLabel: `Task: ${label}`, isOrphaned: false }
      : { origin, displayLabel: 'Original item removed', isOrphaned: true };
  }

  return { origin: 'unscheduled', displayLabel: 'Unscheduled', isOrphaned: false };
}




