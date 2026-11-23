import React, { useState, useMemo } from 'react';
import { useApp } from '../../context/AppContext';
import { Clock, Dumbbell, CheckCircle2, Award, Calendar, BarChart3 } from 'lucide-react';
import { soundManager } from '../../utils/soundHaptics';

export const MultiHeatMapMatrix: React.FC = () => {
  const { state } = useApp();
  const [selectedCell, setSelectedCell] = useState<{
    date: string;
    focusHours: number;
    workoutReps: number;
    habitsDone: number;
    virtueMarks: number;
  } | null>(null);
  const [timeframeDays, setTimeframeDays] = useState<7 | 14 | 28 | 90>(28);

  // Generate days array based on chosen timeframe
  const matrixDays = useMemo(() => {
    const days: string[] = [];
    const today = new Date();
    for (let i = timeframeDays - 1; i >= 0; i--) {
      const d = new Date(today);
      d.setDate(today.getDate() - i);
      days.push(d.toISOString().split('T')[0]);
    }
    return days;
  }, [timeframeDays]);

  // Compute daily metrics for each day
  const dailyMatrix = useMemo(() => {
    const connectedBlocks = state.connectedTimeBlocks || [];
    const unifiedTimeBlocks = state.timeBlocks || [];

    return matrixDays.map(dateStr => {
      let focusMins = 0;
      if (connectedBlocks.length > 0) {
        const dayBlocks = connectedBlocks.filter(b => b.date === dateStr && b.outcome === 'completed');
        focusMins = dayBlocks.reduce((sum, b) => sum + (b.actualDurationMinutes || b.estimatedDurationMinutes || 0), 0);
      } else {
        const dayTasks = unifiedTimeBlocks.filter(t => t.date === dateStr && (t.completed || t.outcome === 'completed'));
        focusMins = dayTasks.reduce((sum, t) => sum + (t.actualDurationMinutes || t.estimatedDurationMinutes || 0), 0);
      }
      const focusHours = Math.round((focusMins / 60) * 10) / 10;

      const dayWorkouts = state.workoutSessions.filter(w => w.date === dateStr);
      const workoutReps = dayWorkouts.reduce((sum, w) => sum + w.totalVolumeReps, 0);

      const dayEvents = state.ev.filter(e => e.d === dateStr && !e.n.startsWith('act_'));
      const habitsDone = dayEvents.length;

      const virtueRecord = (state.virtueRecords || []).find(r => r.date === dateStr);
      const virtueMarks = virtueRecord ? Object.values(virtueRecord.virtues).filter(Boolean).length : 0;

      return {
        date: dateStr,
        focusHours,
        workoutReps,
        habitsDone,
        virtueMarks
      };
    });
  }, [matrixDays, state.connectedTimeBlocks, state.timeBlocks, state.workoutSessions, state.ev, state.virtueRecords]);

  // Unified 5-step Ink & Ember heatmap intensity classes (--heat-0..4)
  const getHeatStepClass = (level: 0 | 1 | 2 | 3 | 4) => {
    if (level === 0) return 'bg-[var(--heat-0)] border-[var(--line)] text-[var(--text-2)]';
    if (level === 1) return 'bg-[var(--heat-1)] border-[var(--line)] text-[var(--text)]';
    if (level === 2) return 'bg-[var(--heat-2)] border-[var(--ember)]/40 text-[var(--text)]';
    if (level === 3) return 'bg-[var(--heat-3)] border-[var(--ember)] text-[var(--on-primary)]';
    return 'bg-[var(--heat-4)] border-[var(--ember)] text-[var(--on-primary)]';
  };

  const getFocusStep = (val: number): 0 | 1 | 2 | 3 | 4 => {
    if (val <= 0) return 0;
    if (val < 1.5) return 1;
    if (val < 3) return 2;
    if (val < 5) return 3;
    return 4;
  };

  const getWorkoutStep = (val: number): 0 | 1 | 2 | 3 | 4 => {
    if (val <= 0) return 0;
    if (val < 30) return 1;
    if (val < 70) return 2;
    if (val < 120) return 3;
    return 4;
  };

  const getHabitStep = (val: number): 0 | 1 | 2 | 3 | 4 => {
    if (val <= 0) return 0;
    if (val < 3) return 1;
    if (val < 6) return 2;
    if (val < 9) return 3;
    return 4;
  };

  const getVirtueStep = (val: number): 0 | 1 | 2 | 3 | 4 => {
    if (val <= 0) return 0;
    if (val < 4) return 1;
    if (val < 8) return 2;
    if (val < 11) return 3;
    return 4;
  };

  const summaryTotals = useMemo(() => {
    const totalFocus = Math.round(dailyMatrix.reduce((sum, d) => sum + d.focusHours, 0) * 10) / 10;
    const totalReps = dailyMatrix.reduce((sum, d) => sum + d.workoutReps, 0);
    const totalHabits = dailyMatrix.reduce((sum, d) => sum + d.habitsDone, 0);
    const totalVirtues = dailyMatrix.reduce((sum, d) => sum + d.virtueMarks, 0);
    return { totalFocus, totalReps, totalHabits, totalVirtues };
  }, [dailyMatrix]);

  const renderLegend = (labels: [string, string, string, string, string], maxLabel: string) => (
    <div className="flex items-center justify-between pt-1.5 border-t border-[var(--line)] text-[10px] text-[var(--text-2)] tabular-nums">
      <span>Less</span>
      <div className="flex items-center gap-1">
        {([0, 1, 2, 3, 4] as const).map((step, i) => (
          <span
            key={step}
            className={`w-2.5 h-2.5 rounded-xs border ${getHeatStepClass(step)}`}
            title={labels[i]}
          />
        ))}
      </div>
      <span>{maxLabel}</span>
    </div>
  );

  return (
    <div className="flex flex-col gap-4 p-4 rounded-xl bg-[var(--surface)] border border-[var(--line)]">
      {/* Header with Timeframe Filters */}
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3 pb-3 border-b border-[var(--line)]">
        <div className="flex items-center gap-2.5">
          <div className="w-9 h-9 rounded-lg bg-[var(--ember-soft)] text-[var(--ember-text)] flex items-center justify-center shrink-0">
            <BarChart3 className="w-5 h-5" />
          </div>
          <div>
            <h3 className="text-sm font-semibold text-[var(--text)] flex items-center gap-2 flex-wrap">
              <span>Multi-Heat Map Contribution Matrix</span>
              <span className="text-[10px] px-2 py-0.5 rounded-full bg-[var(--surface-sunken)] text-[var(--text-2)] font-semibold border border-[var(--line)] uppercase tracking-wider tabular-nums">
                {timeframeDays} Days
              </span>
            </h3>
            <p className="text-[11px] text-[var(--text-2)]">
              Density grid tracking daily focus, calisthenics, habits, and virtues
            </p>
          </div>
        </div>

        {/* Timeframe Filter Buttons */}
        <div className="flex items-center gap-1 p-1 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] self-start sm:self-auto">
          {([7, 14, 28, 90] as const).map(days => (
            <button
              key={days}
              type="button"
              onClick={() => {
                soundManager.playChime('click');
                setTimeframeDays(days);
              }}
              className={`min-h-[36px] px-2.5 py-1 rounded-md text-xs font-semibold tabular-nums transition-colors ${
                timeframeDays === days
                  ? 'bg-[var(--primary)] text-[var(--on-primary)]'
                  : 'text-[var(--text-2)] hover:text-[var(--text)]'
              }`}
            >
              {days}D
            </button>
          ))}
        </div>
      </div>

      {/* Summary KPI Ribbon for Selected Period */}
      <div className="grid grid-cols-2 sm:grid-cols-4 gap-2 p-2.5 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)]">
        <div className="flex flex-col px-2 py-1">
          <span className="text-[10px] text-[var(--text-2)] uppercase font-semibold">Focus Time</span>
          <span className="text-sm font-bold text-[var(--cat-work)] font-mono tabular-nums">{summaryTotals.totalFocus}h</span>
        </div>
        <div className="flex flex-col px-2 py-1">
          <span className="text-[10px] text-[var(--text-2)] uppercase font-semibold">Workout Reps</span>
          <span className="text-sm font-bold text-[var(--cat-body)] font-mono tabular-nums">{summaryTotals.totalReps}</span>
        </div>
        <div className="flex flex-col px-2 py-1">
          <span className="text-[10px] text-[var(--text-2)] uppercase font-semibold">Habits Checked</span>
          <span className="text-sm font-bold text-[var(--ember-text)] font-mono tabular-nums">{summaryTotals.totalHabits}</span>
        </div>
        <div className="flex flex-col px-2 py-1">
          <span className="text-[10px] text-[var(--text-2)] uppercase font-semibold">Virtue Marks</span>
          <span className="text-sm font-bold text-[var(--cat-learn)] font-mono tabular-nums">{summaryTotals.totalVirtues}</span>
        </div>
      </div>

      {/* The 4 Matrices */}
      <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
        {/* Matrix 1: Focus Hours */}
        <div className="p-3.5 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] flex flex-col gap-2">
          <div className="flex items-center justify-between">
            <span className="text-xs font-semibold text-[var(--cat-work)] flex items-center gap-1.5">
              <Clock className="w-3.5 h-3.5" /> Focus Hours (Time-Blocking)
            </span>
            <span className="text-[10px] text-[var(--text-2)] tabular-nums">Max: 6h+</span>
          </div>

          <div className="grid grid-cols-7 gap-1.5 text-center text-[9px] font-mono font-semibold text-[var(--text-2)]">
            <span>M</span><span>T</span><span>W</span><span>T</span><span>F</span><span>S</span><span>S</span>
          </div>

          <div className="grid grid-cols-7 gap-1.5 pt-0.5">
            {dailyMatrix.map(item => (
              <button
                key={item.date}
                type="button"
                onClick={() => {
                  soundManager.playChime('click');
                  setSelectedCell(item);
                }}
                aria-label={`${item.date}: ${item.focusHours}h focus`}
                className={`h-7 rounded border text-[9px] font-mono tabular-nums flex items-center justify-center transition-colors ${getHeatStepClass(getFocusStep(item.focusHours))}`}
                title={`${item.date}: ${item.focusHours}h focus`}
              >
                {item.focusHours > 0 ? `${item.focusHours}h` : ''}
              </button>
            ))}
          </div>

          {renderLegend(['0h', '<1.5h', '<3h', '<5h', '5h+'], '6h+')}
        </div>

        {/* Matrix 2: Workout Volume */}
        <div className="p-3.5 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] flex flex-col gap-2">
          <div className="flex items-center justify-between">
            <span className="text-xs font-semibold text-[var(--cat-body)] flex items-center gap-1.5">
              <Dumbbell className="w-3.5 h-3.5" /> Calisthenics Volume (Reps)
            </span>
            <span className="text-[10px] text-[var(--text-2)] tabular-nums">Max: 120r+</span>
          </div>

          <div className="grid grid-cols-7 gap-1.5 text-center text-[9px] font-mono font-semibold text-[var(--text-2)]">
            <span>M</span><span>T</span><span>W</span><span>T</span><span>F</span><span>S</span><span>S</span>
          </div>

          <div className="grid grid-cols-7 gap-1.5 pt-0.5">
            {dailyMatrix.map(item => (
              <button
                key={item.date}
                type="button"
                onClick={() => {
                  soundManager.playChime('click');
                  setSelectedCell(item);
                }}
                aria-label={`${item.date}: ${item.workoutReps} reps`}
                className={`h-7 rounded border text-[9px] font-mono tabular-nums flex items-center justify-center transition-colors ${getHeatStepClass(getWorkoutStep(item.workoutReps))}`}
                title={`${item.date}: ${item.workoutReps} reps`}
              >
                {item.workoutReps > 0 ? item.workoutReps : ''}
              </button>
            ))}
          </div>

          {renderLegend(['0 reps', '<30 reps', '<70 reps', '<120 reps', '120+ reps'], '120r+')}
        </div>

        {/* Matrix 3: Habit Consistency */}
        <div className="p-3.5 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] flex flex-col gap-2">
          <div className="flex items-center justify-between">
            <span className="text-xs font-semibold text-[var(--ember-text)] flex items-center gap-1.5">
              <CheckCircle2 className="w-3.5 h-3.5" /> Daily Habit Marks
            </span>
            <span className="text-[10px] text-[var(--text-2)] tabular-nums">Max: 10+</span>
          </div>

          <div className="grid grid-cols-7 gap-1.5 text-center text-[9px] font-mono font-semibold text-[var(--text-2)]">
            <span>M</span><span>T</span><span>W</span><span>T</span><span>F</span><span>S</span><span>S</span>
          </div>

          <div className="grid grid-cols-7 gap-1.5 pt-0.5">
            {dailyMatrix.map(item => (
              <button
                key={item.date}
                type="button"
                onClick={() => {
                  soundManager.playChime('click');
                  setSelectedCell(item);
                }}
                aria-label={`${item.date}: ${item.habitsDone} habits`}
                className={`h-7 rounded border text-[9px] font-mono tabular-nums flex items-center justify-center transition-colors ${getHeatStepClass(getHabitStep(item.habitsDone))}`}
                title={`${item.date}: ${item.habitsDone} habits`}
              >
                {item.habitsDone > 0 ? item.habitsDone : ''}
              </button>
            ))}
          </div>

          {renderLegend(['0 habits', '<3 habits', '<6 habits', '<9 habits', '10+ habits'], '10+')}
        </div>

        {/* Matrix 4: Franklin Virtues */}
        <div className="p-3.5 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] flex flex-col gap-2">
          <div className="flex items-center justify-between">
            <span className="text-xs font-semibold text-[var(--cat-learn)] flex items-center gap-1.5">
              <Award className="w-3.5 h-3.5" /> Franklin Virtues Upheld
            </span>
            <span className="text-[10px] text-[var(--text-2)] tabular-nums">Max: 13</span>
          </div>

          <div className="grid grid-cols-7 gap-1.5 text-center text-[9px] font-mono font-semibold text-[var(--text-2)]">
            <span>M</span><span>T</span><span>W</span><span>T</span><span>F</span><span>S</span><span>S</span>
          </div>

          <div className="grid grid-cols-7 gap-1.5 pt-0.5">
            {dailyMatrix.map(item => (
              <button
                key={item.date}
                type="button"
                onClick={() => {
                  soundManager.playChime('click');
                  setSelectedCell(item);
                }}
                aria-label={`${item.date}: ${item.virtueMarks} virtues`}
                className={`h-7 rounded border text-[9px] font-mono tabular-nums flex items-center justify-center transition-colors ${getHeatStepClass(getVirtueStep(item.virtueMarks))}`}
                title={`${item.date}: ${item.virtueMarks} virtues`}
              >
                {item.virtueMarks > 0 ? item.virtueMarks : ''}
              </button>
            ))}
          </div>

          {renderLegend(['0 virtues', '<4 virtues', '<8 virtues', '<11 virtues', '11+ virtues'], '13')}
        </div>
      </div>

      {/* Selected Day Inspector */}
      {selectedCell && (
        <div className="p-3.5 rounded-xl bg-[var(--surface-sunken)] border border-[var(--ember)]/40 flex flex-col sm:flex-row sm:items-center justify-between gap-3">
          <div className="flex items-center gap-2">
            <Calendar className="w-4 h-4 text-[var(--ember-text)]" />
            <div>
              <div className="text-xs font-semibold text-[var(--text)] tabular-nums">
                {selectedCell.date} Breakdown
              </div>
              <div className="text-[10px] text-[var(--text-2)]">Daily snapshot</div>
            </div>
          </div>

          <div className="flex items-center flex-wrap gap-3 text-xs font-mono tabular-nums font-semibold">
            <span className="text-[var(--cat-work)]">{selectedCell.focusHours}h Focus</span>
            <span className="text-[var(--line-strong)]">•</span>
            <span className="text-[var(--cat-body)]">{selectedCell.workoutReps} Reps</span>
            <span className="text-[var(--line-strong)]">•</span>
            <span className="text-[var(--ember-text)]">{selectedCell.habitsDone} Habits</span>
            <span className="text-[var(--line-strong)]">•</span>
            <span className="text-[var(--cat-learn)]">{selectedCell.virtueMarks}/13 Virtues</span>
          </div>
        </div>
      )}
    </div>
  );
};

