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

  // Generate last 28 days array (4 weeks x 7 days)
  const last28Days = useMemo(() => {
    const days: string[] = [];
    const today = new Date();
    for (let i = 27; i >= 0; i--) {
      const d = new Date(today);
      d.setDate(today.getDate() - i);
      days.push(d.toISOString().split('T')[0]);
    }
    return days;
  }, []);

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

    return last28Days.map(dateStr => {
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
  }, [last28Days, state.workoutSessions, state.ev, state.virtueRecords]);

  // Color intensity helpers
  const getFocusColor = (val: number) => {
    if (val === 0) return 'bg-[#181E1B] border-[#2B3530]';
    if (val < 1.5) return 'bg-emerald-950 border-emerald-800 text-emerald-300';
    if (val < 3) return 'bg-emerald-800 border-emerald-600 text-emerald-200';
    if (val < 5) return 'bg-emerald-600 border-emerald-400 text-white';
    return 'bg-emerald-500 border-emerald-300 text-white shadow-sm shadow-emerald-500/30';
  };

  const getWorkoutColor = (val: number) => {
    if (val === 0) return 'bg-[#181E1B] border-[#2B3530]';
    if (val < 30) return 'bg-cyan-950 border-cyan-800 text-cyan-300';
    if (val < 70) return 'bg-cyan-800 border-cyan-600 text-cyan-200';
    if (val < 120) return 'bg-cyan-600 border-cyan-400 text-white';
    return 'bg-cyan-500 border-cyan-300 text-white shadow-sm shadow-cyan-500/30';
  };

  const getHabitColor = (val: number) => {
    if (val === 0) return 'bg-[#181E1B] border-[#2B3530]';
    if (val < 3) return 'bg-amber-950 border-amber-800 text-amber-300';
    if (val < 6) return 'bg-amber-800 border-amber-600 text-amber-200';
    if (val < 9) return 'bg-amber-600 border-amber-400 text-white';
    return 'bg-amber-500 border-amber-300 text-white shadow-sm shadow-amber-500/30';
  };

  const getVirtueColor = (val: number) => {
    if (val === 0) return 'bg-[#181E1B] border-[#2B3530]';
    if (val < 4) return 'bg-purple-950 border-purple-800 text-purple-300';
    if (val < 8) return 'bg-purple-800 border-purple-600 text-purple-200';
    if (val < 11) return 'bg-purple-600 border-purple-400 text-white';
    return 'bg-purple-500 border-purple-300 text-white shadow-sm shadow-purple-500/30';
  };

  return (
    <div className="flex flex-col gap-4 p-4 rounded-3xl bg-[#1B211E] border border-[#384A41] shadow-lg light:bg-white light:border-[#E5E3DA]">
      {/* Header */}
      <div className="flex items-center justify-between pb-3 border-b border-[#384A41]/60 light:border-[#E5E3DA]">
        <div className="flex items-center gap-2.5">
          <div className="w-9 h-9 rounded-xl bg-[#3D7D62]/20 text-[#3D7D62] flex items-center justify-center font-bold text-lg">
            📊
          </div>
          <div>
            <h3 className="text-sm font-black text-[#F4F7F4] light:text-[#1C221E] flex items-center gap-2">
              <span>Multi-Heat Map Contribution Matrix</span>
              <span className="text-[10px] px-2 py-0.5 rounded-full bg-[#242D29] text-[#859A90] font-bold border border-[#384A41]/40 uppercase tracking-wider">
                28 Days
              </span>
            </h3>
            <p className="text-[11px] text-[#859A90] light:text-[#5C655E]">
              GitHub-style density grid tracking daily focus, calisthenics, habits, and virtues
            </p>
          </div>
        </div>
      </div>

      {/* The 4 Matrices */}
      <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
        {/* Matrix 1: Focus Hours */}
        <div className="p-3.5 rounded-2xl bg-[#141816] border border-[#2B3530] flex flex-col gap-2">
          <div className="flex items-center justify-between">
            <span className="text-xs font-bold text-[#34D399] flex items-center gap-1.5">
              <Clock className="w-3.5 h-3.5" /> Focus Hours (Time-Blocking)
            </span>
            <span className="text-[10px] text-[#859A90]">Max: 6h+</span>
          </div>
          <div className="grid grid-cols-7 gap-1.5 pt-1">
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
        </div>

        {/* Matrix 2: Workout Volume */}
        <div className="p-3.5 rounded-2xl bg-[#141816] border border-[#2B3530] flex flex-col gap-2">
          <div className="flex items-center justify-between">
            <span className="text-xs font-bold text-[#38BDF8] flex items-center gap-1.5">
              <Dumbbell className="w-3.5 h-3.5" /> Calisthenics Volume (Reps)
            </span>
            <span className="text-[10px] text-[#859A90]">Max: 120r+</span>
          </div>
          <div className="grid grid-cols-7 gap-1.5 pt-1">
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
        </div>

        {/* Matrix 3: Habit Consistency */}
        <div className="p-3.5 rounded-2xl bg-[#141816] border border-[#2B3530] flex flex-col gap-2">
          <div className="flex items-center justify-between">
            <span className="text-xs font-bold text-[#FBBF24] flex items-center gap-1.5">
              <CheckCircle2 className="w-3.5 h-3.5" /> Daily Habit Marks
            </span>
            <span className="text-[10px] text-[#859A90]">Max: 10+</span>
          </div>
          <div className="grid grid-cols-7 gap-1.5 pt-1">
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
        </div>

        {/* Matrix 4: Franklin Virtues */}
        <div className="p-3.5 rounded-2xl bg-[#141816] border border-[#2B3530] flex flex-col gap-2">
          <div className="flex items-center justify-between">
            <span className="text-xs font-bold text-[#C084FC] flex items-center gap-1.5">
              <Award className="w-3.5 h-3.5" /> Franklin Virtues Upheld
            </span>
            <span className="text-[10px] text-[#859A90]">Max: 13</span>
          </div>
          <div className="grid grid-cols-7 gap-1.5 pt-1">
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
