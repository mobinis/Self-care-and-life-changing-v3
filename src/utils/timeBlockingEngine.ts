import { TimeBlockTask, CategoryTag, DayShutdownReport, TimeBlockingState } from '../types';

export const TIMEBLOCKING_STORAGE_KEY = 'sch_timeblocking_v1';

export const DEFAULT_CATEGORY_REGISTRY: CategoryTag[] = [
  { id: 'deep-work', name: 'Deep Work / Goals', colorClass: 'bg-emerald-500/10 text-emerald-400 border-emerald-500/20', icon: '🟢' },
  { id: 'admin', name: 'Admin / Chores', colorClass: 'bg-slate-500/10 text-slate-400 border-slate-500/20', icon: '🔵' },
  { id: 'recovery', name: 'Active Recovery / Rest', colorClass: 'bg-purple-500/10 text-purple-400 border-purple-500/20', icon: '🟣' },
  { id: 'personal', name: 'Personal / Routine', colorClass: 'bg-amber-500/10 text-amber-400 border-amber-500/20', icon: '🟡' },
  { id: 'urgent', name: 'Urgent / High Priority', colorClass: 'bg-rose-500/10 text-rose-400 border-rose-500/20', icon: '🔴' },
  { id: 'creative', name: 'Creative / Passion', colorClass: 'bg-indigo-500/10 text-indigo-400 border-indigo-500/20', icon: '🎨' },
  { id: 'fitness', name: 'Health & Fitness', colorClass: 'bg-teal-500/10 text-teal-400 border-teal-500/20', icon: '🏃' },
  { id: 'social', name: 'Social & Family', colorClass: 'bg-pink-500/10 text-pink-400 border-pink-500/20', icon: '👥' },
  { id: 'buffer', name: 'Buffer / Transition', colorClass: 'bg-sky-500/10 text-sky-400 border-sky-500/20', icon: '🛡️' }
];

export const TIMELINE_HOURLY_SLOTS = [
  '06:00', '07:00', '08:00', '09:00', '10:00', '11:00',
  '12:00', '13:00', '14:00', '15:00', '16:00', '17:00',
  '18:00', '19:00', '20:00', '21:00', '22:00', '23:00'
];

export function getTodayStr(): string {
  const d = new Date();
  const year = d.getFullYear();
  const month = String(d.getMonth() + 1).padStart(2, '0');
  const day = String(d.getDate()).padStart(2, '0');
  return `${year}-${month}-${day}`;
}

export function getTomorrowStr(dateStr?: string): string {
  const base = dateStr ? new Date(dateStr) : new Date();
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
        id: `task_${Date.now() - 8000}`,
        title: 'Deep Architecture & Engine Implementation',
        category: 'deep-work',
        estimatedDurationMinutes: 60,
        actualDurationMinutes: 60,
        scheduledTime: '09:00',
        date: today,
        completed: true,
        completedAt: `${today}T10:00:00Z`,
        inTimeline: true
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
    shutdownReports: []
  };
}

export function loadTimeBlockingState(): TimeBlockingState {
  try {
    const raw = localStorage.getItem(TIMEBLOCKING_STORAGE_KEY);
    if (raw) {
      const parsed = JSON.parse(raw);
      if (parsed && Array.isArray(parsed.tasks) && Array.isArray(parsed.categories)) {
        return {
          tasks: parsed.tasks,
          categories: parsed.categories.length > 0 ? parsed.categories : DEFAULT_CATEGORY_REGISTRY,
          shutdownReports: Array.isArray(parsed.shutdownReports) ? parsed.shutdownReports : [],
          autoBufferEnabled: parsed.autoBufferEnabled ?? true,
          checkpointAlertsEnabled: parsed.checkpointAlertsEnabled ?? true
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
    localStorage.setItem(TIMEBLOCKING_STORAGE_KEY, JSON.stringify(state));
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
    tasks: parsed.tasks,
    categories: Array.isArray(parsed.categories) ? parsed.categories : DEFAULT_CATEGORY_REGISTRY,
    shutdownReports: Array.isArray(parsed.shutdownReports) ? parsed.shutdownReports : [],
    autoBufferEnabled: parsed.autoBufferEnabled ?? true,
    checkpointAlertsEnabled: parsed.checkpointAlertsEnabled ?? true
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
