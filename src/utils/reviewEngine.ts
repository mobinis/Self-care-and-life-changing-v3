import { AppState, PeriodReviewEntry, ReviewPeriodSummary, ReviewPeriodType } from '../types';
import { DateUtils } from './dateUtils';

/**
 * Standard curated friction tags for qualitative bottleneck analysis
 */
export const FRICTION_TAG_OPTIONS = [
  '#procrastination',
  '#distraction',
  '#fatigue',
  '#overwhelm',
  '#burnout',
  '#poor_sleep',
  '#schedule_clash',
  '#perfectionism',
  '#low_motivation',
  '#digital_drift'
] as const;

/**
 * Helper to compute date range for weekly or monthly reviews
 */
export function calculatePeriodDateRange(
  periodType: ReviewPeriodType,
  referenceDateStr?: string
): { startDate: string; endDate: string } {
  const endDate = referenceDateStr || DateUtils.todayStr();
  const endD = new Date(endDate + 'T12:00:00');
  const daysOffset = periodType === 'weekly' ? 6 : 29;

  const startD = new Date(endD);
  startD.setDate(startD.getDate() - daysOffset);

  const startYear = startD.getFullYear();
  const startMonth = String(startD.getMonth() + 1).padStart(2, '0');
  const startDay = String(startD.getDate()).padStart(2, '0');
  const startDate = `${startYear}-${startMonth}-${startDay}`;

  return { startDate, endDate };
}

/**
 * Formats minutes into human-readable hours and minutes string (e.g., '14h 20m')
 */
export function formatMinutesToHoursMinutes(minutes: number): string {
  if (!minutes || minutes <= 0) return '0m';
  const hrs = Math.floor(minutes / 60);
  const remainingMins = minutes % 60;
  if (hrs > 0 && remainingMins > 0) return `${hrs}h ${remainingMins}m`;
  if (hrs > 0) return `${hrs}h`;
  return `${remainingMins}m`;
}

/**
 * Pure deterministic data aggregator for a specified review period
 */
export function aggregateReviewPeriodData(
  state: AppState,
  periodType: ReviewPeriodType,
  customStartDate?: string,
  customEndDate?: string
): ReviewPeriodSummary {
  const { startDate, endDate } = customStartDate && customEndDate
    ? { startDate: customStartDate, endDate: customEndDate }
    : calculatePeriodDateRange(periodType);

  const startMs = new Date(startDate + 'T00:00:00').getTime();
  const endMs = new Date(endDate + 'T23:59:59.999').getTime();

  // 1. Focus Time (Time Blocks)
  let focusMinutesPlanned = 0;
  let focusMinutesCompleted = 0;

  if (state.connectedTimeBlocks && state.connectedTimeBlocks.length > 0) {
    state.connectedTimeBlocks.forEach(tb => {
      if (tb.date >= startDate && tb.date <= endDate) {
        focusMinutesPlanned += tb.durationMinutes || 0;
        if (tb.outcome === 'completed') {
          focusMinutesCompleted += tb.actualDurationMinutes ?? tb.durationMinutes ?? 0;
        } else if (tb.actualDurationMinutes && tb.actualDurationMinutes > 0) {
          focusMinutesCompleted += tb.actualDurationMinutes;
        }
      }
    });
  }

  const focusCompletionRate = focusMinutesPlanned > 0
    ? Math.min(100, Math.round((focusMinutesCompleted / focusMinutesPlanned) * 100))
    : focusMinutesCompleted > 0 ? 100 : 0;

  // 2. Completed Tasks
  let tasksCompletedCount = 0;
  if (state.connectedTasks && state.connectedTasks.length > 0) {
    tasksCompletedCount = state.connectedTasks.filter(task => {
      if (task.status !== 'done') return false;
      const ts = task.completedAt || task.updatedAt || task.createdAt;
      return ts >= startMs && ts <= endMs;
    }).length;
  }

  // 3. Completed Goals
  let goalsCompletedCount = 0;
  if (state.connectedGoals && state.connectedGoals.length > 0) {
    goalsCompletedCount = state.connectedGoals.filter(goal => {
      if (goal.status !== 'completed' && goal.progressPercent !== 100) return false;
      const ts = goal.completedAt || goal.updatedAt || goal.createdAt;
      return ts >= startMs && ts <= endMs;
    }).length;
  }

  // 4. Domain Milestones Hit
  const domainMilestonesHit: { domainKey: string; domainName: string; count: number }[] = [];
  if (state.connectedDomains && state.connectedDomains.length > 0) {
    state.connectedDomains.forEach(domain => {
      let count = 0;
      // count completed tasks in this domain
      if (state.connectedTasks) {
        count += state.connectedTasks.filter(t => {
          if (t.domainId !== domain.id || t.status !== 'done') return false;
          const ts = t.completedAt || t.updatedAt;
          return ts ? ts >= startMs && ts <= endMs : false;
        }).length;
      }
      // count completed goals in this domain
      if (state.connectedGoals) {
        count += state.connectedGoals.filter(g => {
          if (g.domainId !== domain.id || (g.status !== 'completed' && g.progressPercent !== 100)) return false;
          const ts = g.completedAt || g.updatedAt;
          return ts ? ts >= startMs && ts <= endMs : false;
        }).length;
      }

      if (count > 0) {
        domainMilestonesHit.push({
          domainKey: domain.key,
          domainName: domain.name,
          count
        });
      }
    });
  }

  // 5. Habits Consistency & Streaks
  const habits = (state.nodes || []).filter(n => n.type === 'habit');
  const habitEvents = (state.ev || []).filter(e => {
    const d = e.t ? new Date(e.t).toISOString().split('T')[0] : '';
    return d >= startDate && d <= endDate;
  });

  const habitsTrackedDays = periodType === 'weekly' ? 7 : 30;
  const totalPossibleHabitCompletions = habits.length * habitsTrackedDays;
  const actualHabitCompletions = habitEvents.length;

  const habitConsistencyPercent = totalPossibleHabitCompletions > 0
    ? Math.min(100, Math.round((actualHabitCompletions / totalPossibleHabitCompletions) * 100))
    : actualHabitCompletions > 0 ? 100 : 0;

  const bestHabitStreak = habits.reduce((max, h) => {
    const streak = h.streak || 0;
    return streak > max ? streak : max;
  }, state.dailyThreeStreak?.best || 0);

  // 6. Workout Sessions & Physical Training
  let workoutSessionsCount = 0;
  let workoutVolumeKg = 0;
  if (state.workoutSessions && state.workoutSessions.length > 0) {
    const periodWorkouts = state.workoutSessions.filter(w => {
      const d = w.date || new Date(w.timestamp).toISOString().split('T')[0];
      return d >= startDate && d <= endDate;
    });
    workoutSessionsCount = periodWorkouts.length;
    periodWorkouts.forEach(w => {
      if (w.exercises) {
        w.exercises.forEach(ex => {
          if (ex.sets) {
            ex.sets.forEach(set => {
              if (set.completed && set.weight && set.reps) {
                workoutVolumeKg += set.weight * set.reps;
              }
            });
          }
        });
      }
    });
  }

  // 7. Reading & Knowledge Sessions
  let readingPagesCount = 0;
  if (state.readingSessions && state.readingSessions.length > 0) {
    state.readingSessions.forEach(rs => {
      const d = rs.date || new Date(rs.timestamp).toISOString().split('T')[0];
      if (d >= startDate && d <= endDate) {
        const pages = Math.max(0, (rs.endPage || 0) - (rs.startPage || 0));
        readingPagesCount += pages;
      }
    });
  }

  // 8. Screen Time & Intentionality
  let screenTimeMinutesTotal = 0;
  let intentionalMinutesTotal = 0;
  if (state.screenTimeSessions && state.screenTimeSessions.length > 0) {
    state.screenTimeSessions.forEach(st => {
      const d = st.date || new Date(st.timestamp).toISOString().split('T')[0];
      if (d >= startDate && d <= endDate) {
        const mins = st.durationMinutes || 0;
        screenTimeMinutesTotal += mins;
        if (st.isIntentional) {
          intentionalMinutesTotal += mins;
        }
      }
    });
  }
  const intentionalScreenTimePercent = screenTimeMinutesTotal > 0
    ? Math.round((intentionalMinutesTotal / screenTimeMinutesTotal) * 100)
    : 100;

  // 9. Mood & Energy
  let totalMoodPoints = 0;
  let moodCount = 0;
  if (state.jr && state.jr.length > 0) {
    state.jr.forEach(j => {
      if (j.d >= startDate && j.d <= endDate && typeof j.m === 'number') {
        totalMoodPoints += j.m;
        moodCount += 1;
      }
    });
  }
  const averageMoodScore = moodCount > 0 ? Number((totalMoodPoints / moodCount).toFixed(1)) : 3.0;

  return {
    periodType,
    startDate,
    endDate,
    focusMinutesPlanned,
    focusMinutesCompleted,
    focusCompletionRate,
    tasksCompletedCount,
    goalsCompletedCount,
    domainMilestonesHit,
    habitsTrackedDays,
    habitConsistencyPercent,
    bestHabitStreak,
    workoutSessionsCount,
    workoutVolumeKg: workoutVolumeKg > 0 ? Math.round(workoutVolumeKg) : undefined,
    readingPagesCount,
    screenTimeMinutesTotal,
    intentionalScreenTimePercent,
    averageMoodScore
  };
}

/**
 * Generates an exportable Markdown summary of a PeriodReviewEntry
 */
export function generateReviewMarkdownExport(review: PeriodReviewEntry): string {
  const pName = review.periodType === 'monthly' ? 'Monthly' : 'Weekly';
  const summary = review.summary;

  let md = `# 🪞 ${pName} Reflection & Synthesis\n`;
  md += `**Date Period:** ${review.weekStartDate} to ${review.weekEndDate}\n`;
  md += `**Completed On:** ${new Date(review.completedAt).toLocaleDateString()} at ${new Date(review.completedAt).toLocaleTimeString()}\n`;
  md += `**Vitality Rating:** ${'★'.repeat(review.vitalityRating || 4)}${'☆'.repeat(5 - (review.vitalityRating || 4))} (${review.vitalityRating || 4}/5)\n\n`;

  if (summary) {
    md += `## 📊 Quantitative Execution Snapshot\n\n`;
    md += `| Metric | Achieved Value |\n`;
    md += `| :--- | :--- |\n`;
    md += `| **Deep Focus Time** | ${formatMinutesToHoursMinutes(summary.focusMinutesCompleted)} (${summary.focusCompletionRate}% of planned ${formatMinutesToHoursMinutes(summary.focusMinutesPlanned)}) |\n`;
    md += `| **Tasks Completed** | ${summary.tasksCompletedCount} tasks |\n`;
    md += `| **Goals Reached** | ${summary.goalsCompletedCount} goals |\n`;
    md += `| **Habit Consistency** | ${summary.habitConsistencyPercent}% (Best streak: ${summary.bestHabitStreak} days) |\n`;
    md += `| **Workouts Completed** | ${summary.workoutSessionsCount} sessions${summary.workoutVolumeKg ? ` (${summary.workoutVolumeKg} kg volume)` : ''} |\n`;
    md += `| **Pages Read** | ${summary.readingPagesCount} pages |\n`;
    md += `| **Intentional Screen-Time** | ${summary.intentionalScreenTimePercent}% (${formatMinutesToHoursMinutes(summary.screenTimeMinutesTotal)} total) |\n`;
    md += `| **Average Mood Score** | ${summary.averageMoodScore.toFixed(1)} / 4.0 |\n\n`;

    if (summary.domainMilestonesHit.length > 0) {
      md += `### 🎯 Transformation Domain Progress\n`;
      summary.domainMilestonesHit.forEach(d => {
        md += `- **${d.domainName}**: ${d.count} completed milestones\n`;
      });
      md += `\n`;
    }
  }

  md += `## 🏆 Wins & Breakthroughs\n`;
  md += `${review.winsText ? review.winsText : '*(No wins recorded)*'}\n\n`;

  md += `## ⚠️ Bottlenecks & Friction Points\n`;
  if (review.frictionTags && review.frictionTags.length > 0) {
    md += `**Friction Tags:** ${review.frictionTags.join(', ')}\n\n`;
  }
  md += `${review.frictionNotes ? review.frictionNotes : '*(No friction notes recorded)*'}\n\n`;

  md += `## 🧭 Forward Commitments for Next Period\n`;
  if (review.focusDomainName) {
    md += `**Focus Domain:** ${review.focusDomainName}\n`;
  }
  if (review.focusSkillName) {
    md += `**Focus Skill:** ${review.focusSkillName}\n`;
  }
  md += `${review.nextPeriodCommitments ? review.nextPeriodCommitments : '*(No forward commitments recorded)*'}\n\n`;

  md += `---\n*Generated by BloomQuest Offline Life Operating System • 100% Client-Side Privacy Guaranteed*\n`;

  return md;
}
