import React, { useState, useMemo } from 'react';
import { useApp } from '../../context/AppContext';
import { DateUtils } from '../../utils/dateUtils';
import { Sparkles, Flame, Clock, Dumbbell, CheckCircle2, Award, Calendar } from 'lucide-react';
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

  // Compute daily metrics for each of the 28 days
  const dailyMatrix = useMemo(() => {
    // Focus hours from connectedTimeBlocks (unified state) or legacy storage
    const connectedBlocks = state.connectedTimeBlocks || [];
    let timeBlockingTasks: any[] = [];
    if (connectedBlocks.length === 0) {
      try {
        const raw = localStorage.getItem('sch_timeblocking_v1');
        if (raw) {
          const parsed = JSON.parse(raw);
          timeBlockingTasks = parsed.tasks || [];
        }
      } catch (e) {}
    }

    return matrixDays.map(dateStr => {
      // 1. Focus hours (minutes / 60)
      let focusMins = 0;
      if (connectedBlocks.length > 0) {
        const dayBlocks = connectedBlocks.filter(b => b.date === dateStr && b.outcome === 'completed');
        focusMins = dayBlocks.reduce((sum, b) => sum + (b.actualDurationMinutes || b.estimatedDurationMinutes || 0), 0);
      } else {
        const dayTasks = timeBlockingTasks.filter((t: any) => t.date === dateStr && t.completed);
        focusMins = dayTasks.reduce((sum: number, t: any) => sum + (t.actualDurationMinutes || t.estimatedDurationMinutes || t.durationMinutes || 0), 0);
      }
      const focusHours = Math.round((focusMins / 60) * 10) / 10;

      // 2. Workout Volume (total reps logged)
      const dayWorkouts = state.workoutSessions.filter(w => w.date === dateStr);
      const workoutReps = dayWorkouts.reduce((sum, w) => sum + w.totalVolumeReps, 0);

      // 3. Habit Consistency (distinct completed habits in ev)
      const dayEvents = state.ev.filter(e => e.d === dateStr && !e.n.startsWith('act_'));
      const habitsDone = dayEvents.length;

      // 4. Virtue Marks (from Franklin records)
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
  }, [matrixDays, state.workoutSessions, state.ev, state.virtueRecords]);

  // Color intensity helpers with full light/dark theme contrast
  const getFocusColor = (val: number) => {
    if (val === 0) return 'bg-[#181E1B] border-[#2B3530] light:bg-[#EFECE6] light:border-[#DDD8CE]';
    if (val < 1.5) return 'bg-emerald-950 border-emerald-800 text-emerald-300 light:bg-emerald-100 light:border-emerald-300 light:text-emerald-800';
    if (val < 3) return 'bg-emerald-800 border-emerald-600 text-emerald-200 light:bg-emerald-200 light:border-emerald-400 light:text-emerald-900';
    if (val < 5) return 'bg-emerald-600 border-emerald-400 text-white light:bg-emerald-400 light:border-emerald-500 light:text-emerald-950';
    return 'bg-emerald-500 border-emerald-300 text-white shadow-sm shadow-emerald-500/30 light:bg-emerald-600';
  };

  const getWorkoutColor = (val: number) => {
    if (val === 0) return 'bg-[#181E1B] border-[#2B3530] light:bg-[#EFECE6] light:border-[#DDD8CE]';
    if (val < 30) return 'bg-cyan-950 border-cyan-800 text-cyan-300 light:bg-cyan-100 light:border-cyan-300 light:text-cyan-800';
    if (val < 70) return 'bg-cyan-800 border-cyan-600 text-cyan-200 light:bg-cyan-200 light:border-cyan-400 light:text-cyan-900';
    if (val < 120) return 'bg-cyan-600 border-cyan-400 text-white light:bg-cyan-400 light:border-cyan-500 light:text-cyan-950';
    return 'bg-cyan-500 border-cyan-300 text-white shadow-sm shadow-cyan-500/30 light:bg-cyan-600';
  };

  const getHabitColor = (val: number) => {
    if (val === 0) return 'bg-[#181E1B] border-[#2B3530] light:bg-[#EFECE6] light:border-[#DDD8CE]';
    if (val < 3) return 'bg-amber-950 border-amber-800 text-amber-300 light:bg-amber-100 light:border-amber-300 light:text-amber-800';
    if (val < 6) return 'bg-amber-800 border-amber-600 text-amber-200 light:bg-amber-200 light:border-amber-400 light:text-amber-900';
    if (val < 9) return 'bg-amber-600 border-amber-400 text-white light:bg-amber-400 light:border-amber-500 light:text-amber-950';
    return 'bg-amber-500 border-amber-300 text-white shadow-sm shadow-amber-500/30 light:bg-amber-600';
  };

  const getVirtueColor = (val: number) => {
    if (val === 0) return 'bg-[#181E1B] border-[#2B3530] light:bg-[#EFECE6] light:border-[#DDD8CE]';
    if (val < 4) return 'bg-purple-950 border-purple-800 text-purple-300 light:bg-purple-100 light:border-purple-300 light:text-purple-800';
    if (val < 8) return 'bg-purple-800 border-purple-600 text-purple-200 light:bg-purple-200 light:border-purple-400 light:text-purple-900';
    if (val < 11) return 'bg-purple-600 border-purple-400 text-white light:bg-purple-400 light:border-purple-500 light:text-purple-950';
    return 'bg-purple-500 border-purple-300 text-white shadow-sm shadow-purple-500/30 light:bg-purple-600';
  };

  const summaryTotals = useMemo(() => {
    const totalFocus = Math.round(dailyMatrix.reduce((sum, d) => sum + d.focusHours, 0) * 10) / 10;
    const totalReps = dailyMatrix.reduce((sum, d) => sum + d.workoutReps, 0);
    const totalHabits = dailyMatrix.reduce((sum, d) => sum + d.habitsDone, 0);
    const totalVirtues = dailyMatrix.reduce((sum, d) => sum + d.virtueMarks, 0);
    return { totalFocus, totalReps, totalHabits, totalVirtues };
  }, [dailyMatrix]);

  return (
    <div className="flex flex-col gap-4 p-4 rounded-3xl bg-[#1B211E] border border-[#384A41] shadow-lg light:bg-white light:border-[#E5E3DA]">
      {/* Header with Timeframe Filters */}
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3 pb-3 border-b border-[#384A41]/60 light:border-[#E5E3DA]">
        <div className="flex items-center gap-2.5">
          <div className="w-9 h-9 rounded-xl bg-[#3D7D62]/20 text-[#3D7D62] flex items-center justify-center font-bold text-lg">
            📊
          </div>
          <div>
            <h3 className="text-sm font-black text-[#F4F7F4] light:text-[#1C221E] flex items-center gap-2">
              <span>Multi-Heat Map Contribution Matrix</span>
              <span className="text-[10px] px-2 py-0.5 rounded-full bg-[#242D29] text-[#859A90] font-bold border border-[#384A41]/40 uppercase tracking-wider light:bg-[#FAF9F6]">
                {timeframeDays} Days
              </span>
            </h3>
            <p className="text-[11px] text-[#859A90] light:text-[#5C655E]">
              GitHub-style density grid tracking daily focus, calisthenics, habits, and virtues
            </p>
          </div>
        </div>

        {/* Timeframe Filter Buttons */}
        <div className="flex items-center gap-1 p-1 rounded-xl bg-[#141816] border border-[#2B3530] light:bg-[#FAF9F6] light:border-[#E5E3DA] self-start sm:self-auto">
          {([7, 14, 28, 90] as const).map(days => (
            <button
              key={days}
              onClick={() => {
                soundManager.playChime('click');
                setTimeframeDays(days);
              }}
              className={`px-2.5 py-1 rounded-lg text-xs font-bold transition-all ${
                timeframeDays === days
                  ? 'bg-[#3D7D62] text-white shadow-xs'
                  : 'text-[#859A90] hover:text-[#F4F7F4] light:text-[#5C655E] light:hover:text-[#1C221E]'
              }`}
            >
              {days}D
            </button>
          ))}
        </div>
      </div>

      {/* Summary KPI Ribbon for Selected Period */}
      <div className="grid grid-cols-2 sm:grid-cols-4 gap-2 p-2.5 rounded-2xl bg-[#141816] border border-[#2B3530] light:bg-[#FAF9F6] light:border-[#E5E3DA]">
        <div className="flex flex-col px-2 py-1">
          <span className="text-[10px] text-[#859A90] uppercase font-bold">Focus Time</span>
          <span className="text-sm font-black text-[#34D399] font-mono">{summaryTotals.totalFocus}h</span>
        </div>
        <div className="flex flex-col px-2 py-1">
          <span className="text-[10px] text-[#859A90] uppercase font-bold">Workout Reps</span>
          <span className="text-sm font-black text-[#38BDF8] font-mono">{summaryTotals.totalReps}</span>
        </div>
        <div className="flex flex-col px-2 py-1">
          <span className="text-[10px] text-[#859A90] uppercase font-bold">Habits Checked</span>
          <span className="text-sm font-black text-[#FBBF24] font-mono">{summaryTotals.totalHabits}</span>
        </div>
        <div className="flex flex-col px-2 py-1">
          <span className="text-[10px] text-[#859A90] uppercase font-bold">Virtue Marks</span>
          <span className="text-sm font-black text-[#C084FC] font-mono">{summaryTotals.totalVirtues}</span>
        </div>
      </div>

      {/* The 4 Matrices */}
      <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
        {/* Matrix 1: Focus Hours */}
        <div className="p-3.5 rounded-2xl bg-[#141816] border border-[#2B3530] light:bg-[#FAF9F6] light:border-[#E5E3DA] flex flex-col gap-2">
          <div className="flex items-center justify-between">
            <span className="text-xs font-bold text-[#34D399] flex items-center gap-1.5">
              <Clock className="w-3.5 h-3.5" /> Focus Hours (Time-Blocking)
            </span>
            <span className="text-[10px] text-[#859A90]">Max: 6h+</span>
          </div>

          {/* 7-Day Weekday Header */}
          <div className="grid grid-cols-7 gap-1.5 text-center text-[9px] font-mono font-bold text-[#859A90]">
            <span>M</span><span>T</span><span>W</span><span>T</span><span>F</span><span>S</span><span>S</span>
          </div>

          <div className="grid grid-cols-7 gap-1.5 pt-0.5">
            {dailyMatrix.map(item => (
              <div
                key={item.date}
                onClick={() => {
                  soundManager.playChime('click');
                  setSelectedCell(item);
                }}
                className={`h-7 rounded-lg border text-[9px] font-mono flex items-center justify-center cursor-pointer transition-all hover:scale-105 ${getFocusColor(item.focusHours)}`}
                title={`${item.date}: ${item.focusHours}h focus`}
              >
                {item.focusHours > 0 ? `${item.focusHours}h` : ''}
              </div>
            ))}
          </div>

          {/* Intensity Legend */}
          <div className="flex items-center justify-between pt-1 border-t border-white/5 light:border-black/5 text-[9px] text-[#859A90]">
            <span>Less</span>
            <div className="flex items-center gap-1">
              <span className="w-2.5 h-2.5 rounded-xs bg-[#181E1B] light:bg-[#EFECE6] border border-[#2B3530] light:border-[#DDD8CE]" title="0h" />
              <span className="w-2.5 h-2.5 rounded-xs bg-emerald-950 border border-emerald-800" title="<1.5h" />
              <span className="w-2.5 h-2.5 rounded-xs bg-emerald-800 border border-emerald-600" title="<3h" />
              <span className="w-2.5 h-2.5 rounded-xs bg-emerald-600 border border-emerald-400" title="<5h" />
              <span className="w-2.5 h-2.5 rounded-xs bg-emerald-500 border border-emerald-300" title="5h+" />
            </div>
            <span>6h+</span>
          </div>
        </div>

        {/* Matrix 2: Workout Volume */}
        <div className="p-3.5 rounded-2xl bg-[#141816] border border-[#2B3530] light:bg-[#FAF9F6] light:border-[#E5E3DA] flex flex-col gap-2">
          <div className="flex items-center justify-between">
            <span className="text-xs font-bold text-[#38BDF8] flex items-center gap-1.5">
              <Dumbbell className="w-3.5 h-3.5" /> Calisthenics Volume (Reps)
            </span>
            <span className="text-[10px] text-[#859A90]">Max: 120r+</span>
          </div>

          {/* 7-Day Weekday Header */}
          <div className="grid grid-cols-7 gap-1.5 text-center text-[9px] font-mono font-bold text-[#859A90]">
            <span>M</span><span>T</span><span>W</span><span>T</span><span>F</span><span>S</span><span>S</span>
          </div>

          <div className="grid grid-cols-7 gap-1.5 pt-0.5">
            {dailyMatrix.map(item => (
              <div
                key={item.date}
                onClick={() => {
                  soundManager.playChime('click');
                  setSelectedCell(item);
                }}
                className={`h-7 rounded-lg border text-[9px] font-mono flex items-center justify-center cursor-pointer transition-all hover:scale-105 ${getWorkoutColor(item.workoutReps)}`}
                title={`${item.date}: ${item.workoutReps} reps`}
              >
                {item.workoutReps > 0 ? item.workoutReps : ''}
              </div>
            ))}
          </div>

          {/* Intensity Legend */}
          <div className="flex items-center justify-between pt-1 border-t border-white/5 light:border-black/5 text-[9px] text-[#859A90]">
            <span>Less</span>
            <div className="flex items-center gap-1">
              <span className="w-2.5 h-2.5 rounded-xs bg-[#181E1B] light:bg-[#EFECE6] border border-[#2B3530] light:border-[#DDD8CE]" title="0 reps" />
              <span className="w-2.5 h-2.5 rounded-xs bg-cyan-950 border border-cyan-800" title="<30 reps" />
              <span className="w-2.5 h-2.5 rounded-xs bg-cyan-800 border border-cyan-600" title="<70 reps" />
              <span className="w-2.5 h-2.5 rounded-xs bg-cyan-600 border border-cyan-400" title="<120 reps" />
              <span className="w-2.5 h-2.5 rounded-xs bg-cyan-500 border border-cyan-300" title="120+ reps" />
            </div>
            <span>120r+</span>
          </div>
        </div>

        {/* Matrix 3: Habit Consistency */}
        <div className="p-3.5 rounded-2xl bg-[#141816] border border-[#2B3530] light:bg-[#FAF9F6] light:border-[#E5E3DA] flex flex-col gap-2">
          <div className="flex items-center justify-between">
            <span className="text-xs font-bold text-[#FBBF24] flex items-center gap-1.5">
              <CheckCircle2 className="w-3.5 h-3.5" /> Daily Habit Marks
            </span>
            <span className="text-[10px] text-[#859A90]">Max: 10+</span>
          </div>

          {/* 7-Day Weekday Header */}
          <div className="grid grid-cols-7 gap-1.5 text-center text-[9px] font-mono font-bold text-[#859A90]">
            <span>M</span><span>T</span><span>W</span><span>T</span><span>F</span><span>S</span><span>S</span>
          </div>

          <div className="grid grid-cols-7 gap-1.5 pt-0.5">
            {dailyMatrix.map(item => (
              <div
                key={item.date}
                onClick={() => {
                  soundManager.playChime('click');
                  setSelectedCell(item);
                }}
                className={`h-7 rounded-lg border text-[9px] font-mono flex items-center justify-center cursor-pointer transition-all hover:scale-105 ${getHabitColor(item.habitsDone)}`}
                title={`${item.date}: ${item.habitsDone} habits`}
              >
                {item.habitsDone > 0 ? item.habitsDone : ''}
              </div>
            ))}
          </div>

          {/* Intensity Legend */}
          <div className="flex items-center justify-between pt-1 border-t border-white/5 light:border-black/5 text-[9px] text-[#859A90]">
            <span>Less</span>
            <div className="flex items-center gap-1">
              <span className="w-2.5 h-2.5 rounded-xs bg-[#181E1B] light:bg-[#EFECE6] border border-[#2B3530] light:border-[#DDD8CE]" title="0 habits" />
              <span className="w-2.5 h-2.5 rounded-xs bg-amber-950 border border-amber-800" title="<3 habits" />
              <span className="w-2.5 h-2.5 rounded-xs bg-amber-800 border border-amber-600" title="<6 habits" />
              <span className="w-2.5 h-2.5 rounded-xs bg-amber-600 border border-amber-400" title="<9 habits" />
              <span className="w-2.5 h-2.5 rounded-xs bg-amber-500 border border-amber-300" title="10+ habits" />
            </div>
            <span>10+</span>
          </div>
        </div>

        {/* Matrix 4: Franklin Virtues */}
        <div className="p-3.5 rounded-2xl bg-[#141816] border border-[#2B3530] light:bg-[#FAF9F6] light:border-[#E5E3DA] flex flex-col gap-2">
          <div className="flex items-center justify-between">
            <span className="text-xs font-bold text-[#C084FC] flex items-center gap-1.5">
              <Award className="w-3.5 h-3.5" /> Franklin Virtues Upheld
            </span>
            <span className="text-[10px] text-[#859A90]">Max: 13</span>
          </div>

          {/* 7-Day Weekday Header */}
          <div className="grid grid-cols-7 gap-1.5 text-center text-[9px] font-mono font-bold text-[#859A90]">
            <span>M</span><span>T</span><span>W</span><span>T</span><span>F</span><span>S</span><span>S</span>
          </div>

          <div className="grid grid-cols-7 gap-1.5 pt-0.5">
            {dailyMatrix.map(item => (
              <div
                key={item.date}
                onClick={() => {
                  soundManager.playChime('click');
                  setSelectedCell(item);
                }}
                className={`h-7 rounded-lg border text-[9px] font-mono flex items-center justify-center cursor-pointer transition-all hover:scale-105 ${getVirtueColor(item.virtueMarks)}`}
                title={`${item.date}: ${item.virtueMarks} virtues`}
              >
                {item.virtueMarks > 0 ? item.virtueMarks : ''}
              </div>
            ))}
          </div>

          {/* Intensity Legend */}
          <div className="flex items-center justify-between pt-1 border-t border-white/5 light:border-black/5 text-[9px] text-[#859A90]">
            <span>Less</span>
            <div className="flex items-center gap-1">
              <span className="w-2.5 h-2.5 rounded-xs bg-[#181E1B] light:bg-[#EFECE6] border border-[#2B3530] light:border-[#DDD8CE]" title="0 virtues" />
              <span className="w-2.5 h-2.5 rounded-xs bg-purple-950 border border-purple-800" title="<4 virtues" />
              <span className="w-2.5 h-2.5 rounded-xs bg-purple-800 border border-purple-600" title="<8 virtues" />
              <span className="w-2.5 h-2.5 rounded-xs bg-purple-600 border border-purple-400" title="<11 virtues" />
              <span className="w-2.5 h-2.5 rounded-xs bg-purple-500 border border-purple-300" title="11+ virtues" />
            </div>
            <span>13</span>
          </div>
        </div>
      </div>

      {/* Selected Day Inspector */}
      {selectedCell && (
        <div className="p-3.5 rounded-2xl bg-[#242D29] border border-[#3D7D62]/40 flex flex-col sm:flex-row sm:items-center justify-between gap-3 animate-fade-in light:bg-[#F7F6F2]">
          <div className="flex items-center gap-2">
            <Calendar className="w-4 h-4 text-[#E5A93C]" />
            <div>
              <div className="text-xs font-bold text-[#F4F7F4] light:text-[#1C221E]">
                {selectedCell.date} Breakdown
              </div>
              <div className="text-[10px] text-[#859A90]">Daily holistic snapshot</div>
            </div>
          </div>

          <div className="flex items-center gap-3 text-xs font-mono font-bold">
            <span className="text-emerald-400">{selectedCell.focusHours}h Focus</span>
            <span className="text-[#384A41]">•</span>
            <span className="text-cyan-400">{selectedCell.workoutReps} Reps</span>
            <span className="text-[#384A41]">•</span>
            <span className="text-amber-400">{selectedCell.habitsDone} Habits</span>
            <span className="text-[#384A41]">•</span>
            <span className="text-purple-400">{selectedCell.virtueMarks}/13 Virtues</span>
          </div>
        </div>
      )}
    </div>
  );
};
