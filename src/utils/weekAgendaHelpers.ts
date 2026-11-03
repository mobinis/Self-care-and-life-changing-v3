import { TimeBlockTask } from '../types';
import { parseDateISO, formatDateISO, parseTimeMinutes } from './timeBlockingEngine';

export interface DayWorkload {
  date: string;       // YYYY-MM-DD
  dayName: string;   // Mon, Tue, etc.
  totalMinutes: number;
  totalHours: number;
  completedMinutes: number;
  completedHours: number;
  taskCount: number;
  completedCount: number;
  isOverloaded: boolean; // > 360 mins (6 hours)
}

export interface WeekWorkloadSummary {
  days: DayWorkload[];
  totalWeekMinutes: number;
  totalWeekHours: number;
  completedWeekMinutes: number;
  completedWeekHours: number;
  overloadedDayCount: number;
  busiestDay: string | null;
}

const DAY_NAMES = ['Sun', 'Mon', 'Tue', 'Wed', 'Thu', 'Fri', 'Sat'];

/**
 * Computes workload distribution across a 7-day week.
 */
export function computeWeekWorkload(
  tasks: TimeBlockTask[],
  weekDates: Date[]
): WeekWorkloadSummary {
  const days: DayWorkload[] = weekDates.map(d => {
    const dIso = formatDateISO(d);
    const dayName = DAY_NAMES[d.getDay()];
    const dayTasks = tasks.filter(t => t.date === dIso && t.inTimeline);

    const totalMinutes = dayTasks.reduce(
      (sum, t) => sum + (t.actualDurationMinutes || t.estimatedDurationMinutes || 30),
      0
    );
    const completedMinutes = dayTasks
      .filter(t => t.completed)
      .reduce((sum, t) => sum + (t.actualDurationMinutes || t.estimatedDurationMinutes || 30), 0);

    const totalHours = Math.round((totalMinutes / 60) * 10) / 10;
    const completedHours = Math.round((completedMinutes / 60) * 10) / 10;
    const isOverloaded = totalMinutes > 360; // Overload threshold: 6+ hours scheduled

    return {
      date: dIso,
      dayName,
      totalMinutes,
      totalHours,
      completedMinutes,
      completedHours,
      taskCount: dayTasks.length,
      completedCount: dayTasks.filter(t => t.completed).length,
      isOverloaded
    };
  });

  const totalWeekMinutes = days.reduce((sum, d) => sum + d.totalMinutes, 0);
  const completedWeekMinutes = days.reduce((sum, d) => sum + d.completedMinutes, 0);
  const overloadedDayCount = days.filter(d => d.isOverloaded).length;

  let busiestDay: string | null = null;
  let maxMins = 0;
  for (const day of days) {
    if (day.totalMinutes > maxMins) {
      maxMins = day.totalMinutes;
      busiestDay = `${day.dayName} (${day.totalHours}h)`;
    }
  }

  return {
    days,
    totalWeekMinutes,
    totalWeekHours: Math.round((totalWeekMinutes / 60) * 10) / 10,
    completedWeekMinutes,
    completedWeekHours: Math.round((completedWeekMinutes / 60) * 10) / 10,
    overloadedDayCount,
    busiestDay
  };
}

/**
 * Filters and chronologically sorts scheduled agenda items across multiple days.
 */
export function filterAgendaItems(
  tasks: TimeBlockTask[],
  options: {
    query?: string;
    filter?: 'all' | 'pending' | 'completed';
    startDate?: string;
    limitDays?: number;
  } = {}
): TimeBlockTask[] {
  const { query = '', filter = 'all', startDate, limitDays = 30 } = options;

  let items = tasks.filter(t => t.inTimeline && t.scheduledTime && t.date);

  // Status filter
  if (filter === 'pending') {
    items = items.filter(t => !t.completed);
  } else if (filter === 'completed') {
    items = items.filter(t => t.completed);
  }

  // Date range filter
  if (startDate) {
    items = items.filter(t => t.date >= startDate);
  }

  // Text search query
  if (query.trim()) {
    const q = query.toLowerCase().trim();
    items = items.filter(
      t =>
        t.title.toLowerCase().includes(q) ||
        t.category.toLowerCase().includes(q) ||
        (t.notes && t.notes.toLowerCase().includes(q))
    );
  }

  // Chronological sort by Date, then by scheduledTime
  return items.sort((a, b) => {
    if (a.date !== b.date) {
      return a.date.localeCompare(b.date);
    }
    return parseTimeMinutes(a.scheduledTime) - parseTimeMinutes(b.scheduledTime);
  });
}

/**
 * Filters unscheduled backlog pool tasks.
 */
export function filterBacklogPool(
  tasks: TimeBlockTask[],
  options: {
    query?: string;
    category?: string;
    maxDurationMinutes?: number;
  } = {}
): TimeBlockTask[] {
  const { query = '', category = 'all', maxDurationMinutes } = options;

  let pool = tasks.filter(t => !t.inTimeline || !t.scheduledTime);

  if (category !== 'all') {
    pool = pool.filter(t => t.category === category);
  }

  if (maxDurationMinutes && maxDurationMinutes > 0) {
    pool = pool.filter(t => (t.estimatedDurationMinutes || 30) <= maxDurationMinutes);
  }

  if (query.trim()) {
    const q = query.toLowerCase().trim();
    pool = pool.filter(
      t =>
        t.title.toLowerCase().includes(q) ||
        t.category.toLowerCase().includes(q) ||
        (t.notes && t.notes.toLowerCase().includes(q))
    );
  }

  return pool;
}
