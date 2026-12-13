import React, { useState, useMemo } from 'react';
import { useApp } from '../../context/AppContext';
import {
  WorkoutRoutineTemplate,
  ExerciseMovementPattern,
} from '../../types';
import {
  Dumbbell,
  Play,
  Plus,
  Flame,
  Search,
  Award,
  Trash2,
  Edit2,
  Info,
  Calendar,
  Clock,
  Target,
  Activity,
  CheckCircle2
} from 'lucide-react';
import { WorkoutPlayerModal } from './WorkoutPlayerModal';
import { WorkoutTemplateModal } from './WorkoutTemplateModal';
import { CustomExerciseModal } from './CustomExerciseModal';
import { BodyMuscleHeatmap } from './BodyMuscleHeatmap';
import { EntityIcon } from '../common/EntityIcon';
import { soundManager } from '../../utils/soundHaptics';
import { evaluateWeeklyMuscleBalance } from '../../utils/workoutScience';

export interface DayScheduleItem {
  day: string;
  short: string;
  pattern: ExerciseMovementPattern | 'rest';
  label: string;
}

const DEFAULT_WEEKLY_SPLIT: DayScheduleItem[] = [
  { day: 'Monday', short: 'Mon', pattern: 'push', label: 'Push (Chest & Shoulders)' },
  { day: 'Tuesday', short: 'Tue', pattern: 'pull', label: 'Pull (Lats & Biceps)' },
  { day: 'Wednesday', short: 'Wed', pattern: 'core', label: 'Core & Mobility' },
  { day: 'Thursday', short: 'Thu', pattern: 'push', label: 'Push Hypertrophy' },
  { day: 'Friday', short: 'Fri', pattern: 'pull', label: 'Pull Strength' },
  { day: 'Saturday', short: 'Sat', pattern: 'legs', label: 'Legs & Posterior' },
  { day: 'Sunday', short: 'Sun', pattern: 'rest', label: 'Active Rest & Recovery' }
];

export const WorkoutHubView: React.FC = () => {
  const { state, deleteWorkoutSession, deleteWorkoutTemplate, showToast } = useApp();

  const [workoutTab, setWorkoutTab] = useState<'heatmap' | 'scheduler' | 'routines' | 'exercises' | 'history'>('heatmap');

  const [weeklySplit, setWeeklySplit] = useState<DayScheduleItem[]>(() => {
    try {
      const saved = localStorage.getItem('sch_weekly_split_v1');
      if (saved) return JSON.parse(saved);
    } catch {
      // fallback
    }
    return DEFAULT_WEEKLY_SPLIT;
  });

  const handleUpdateDayPattern = (dayIdx: number, newPattern: ExerciseMovementPattern | 'rest') => {
    const updated = [...weeklySplit];
    const patternLabels: Record<string, string> = {
      push: 'Push (Chest/Triceps)',
      pull: 'Pull (Lats/Biceps)',
      legs: 'Legs & Glutes',
      core: 'Core & Midline',
      cardio: 'High Energy Cardio',
      mobility: 'Joint Mobility',
      rest: 'Active Recovery'
    };
    updated[dayIdx] = {
      ...updated[dayIdx],
      pattern: newPattern,
      label: patternLabels[newPattern] || newPattern
    };
    setWeeklySplit(updated);
    try {
      localStorage.setItem('sch_weekly_split_v1', JSON.stringify(updated));
    } catch {
      // ignore storage failure
    }
    soundManager.playChime('click');
    showToast(`Updated ${updated[dayIdx].day} to ${updated[dayIdx].label}`);
  };

  const todayDayIdx = (new Date().getDay() + 6) % 7;
  const todayScheduled = weeklySplit[todayDayIdx] || weeklySplit[0];

  const [selectedTemplateForRun, setSelectedTemplateForRun] = useState<WorkoutRoutineTemplate | null>(null);
  const [isPlayerOpen, setIsPlayerOpen] = useState(false);

  const [isTemplateModalOpen, setIsTemplateModalOpen] = useState(false);
  const [editingTemplate, setEditingTemplate] = useState<WorkoutRoutineTemplate | null>(null);
  const [isCustomExModalOpen, setIsCustomExModalOpen] = useState(false);

  const [selectedPattern, setSelectedPattern] = useState<string>('all');
  const [exerciseSearch, setExerciseSearch] = useState('');
  const [expandedCuesExerciseId, setExpandedCuesExerciseId] = useState<string | null>(null);
  const [confirmDeleteTemplateId, setConfirmDeleteTemplateId] = useState<string | null>(null);
  const [confirmDeleteSessionId, setConfirmDeleteSessionId] = useState<string | null>(null);

  const weeklyBalance = useMemo(
    () => evaluateWeeklyMuscleBalance(state.workoutSessions),
    [state.workoutSessions]
  );

  const totalWorkouts = state.workoutSessions.length;
  const totalVolumeReps = state.workoutSessions.reduce((sum, w) => sum + w.totalVolumeReps, 0);
  const totalMinutes = state.workoutSessions.reduce((sum, w) => sum + w.durationMinutes, 0);
  const allPersonalBests = state.exerciseLibrary.filter(e => e.personalBest?.maxReps && e.personalBest.maxReps > 0);

  const handleStartWorkout = (tpl?: WorkoutRoutineTemplate) => {
    soundManager.playChime('click');
    setSelectedTemplateForRun(tpl || null);
    setIsPlayerOpen(true);
  };

  const handleOpenEditTemplate = (tpl: WorkoutRoutineTemplate) => {
    setEditingTemplate(tpl);
    setIsTemplateModalOpen(true);
  };

  const patternLabels: Record<ExerciseMovementPattern, string> = {
    push: 'Push',
    pull: 'Pull',
    legs: 'Legs',
    core: 'Core',
    cardio: 'Cardio',
    mobility: 'Mobility'
  };

  const filteredExercises = state.exerciseLibrary.filter(ex => {
    if (selectedPattern !== 'all' && ex.pattern !== selectedPattern) return false;
    if (exerciseSearch.trim()) {
      const q = exerciseSearch.toLowerCase();
      return (
        ex.name.toLowerCase().includes(q) ||
        ex.primaryMuscle.toLowerCase().includes(q) ||
        ex.equipment.toLowerCase().includes(q)
      );
    }
    return true;
  });

  return (
    <div className="flex flex-col gap-4">
      {/* 1. Header Banner & Quick Actions */}
      <div className="p-4 sm:p-5 rounded-xl bg-[var(--surface)] border border-[var(--line)] flex flex-col gap-3.5">
        <div className="flex flex-col sm:flex-row items-start sm:items-center justify-between gap-3">
          <div className="flex items-center gap-3 min-w-0 flex-1">
            <div className="w-10 h-10 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-[var(--ember-text)] flex items-center justify-center shrink-0">
              <Dumbbell className="w-5 h-5 stroke-[1.75]" />
            </div>
            <div className="min-w-0">
              <h3 className="text-base font-semibold text-[var(--text)] tracking-tight">
                Workout &amp; Physical Training
              </h3>
              <p className="text-xs text-[var(--text-2)]">
                Calisthenics, multi-set RPE tracker, rest timer &amp; 6-muscle weekly volume
              </p>
            </div>
          </div>

          <div className="flex items-center gap-2 w-full sm:w-auto flex-wrap shrink-0">
            <button
              type="button"
              onClick={() => handleStartWorkout()}
              className="flex-1 sm:flex-none min-h-[44px] px-4 py-2 rounded-xl bg-[var(--primary)] text-[var(--on-primary)] text-xs font-semibold hover:opacity-90 flex items-center justify-center gap-1.5 transition-opacity"
            >
              <Play className="w-3.5 h-3.5 stroke-[1.75]" />
              <span>Quick Workout</span>
            </button>

            <button
              type="button"
              onClick={() => {
                setEditingTemplate(null);
                setIsTemplateModalOpen(true);
              }}
              className="min-h-[44px] px-3 py-2 rounded-xl bg-[var(--surface-sunken)] hover:border-[var(--line-strong)] border border-[var(--line)] text-xs font-medium text-[var(--text)] flex items-center justify-center gap-1"
            >
              <Plus className="w-3.5 h-3.5 stroke-[1.75] text-[var(--ember-text)]" />
              <span>Routine</span>
            </button>

            <button
              type="button"
              onClick={() => setIsCustomExModalOpen(true)}
              className="min-h-[44px] px-3 py-2 rounded-xl bg-[var(--surface-sunken)] hover:border-[var(--line-strong)] border border-[var(--line)] text-xs font-medium text-[var(--text)] flex items-center justify-center gap-1"
            >
              <Plus className="w-3.5 h-3.5 stroke-[1.75] text-[var(--ember-text)]" />
              <span>Exercise</span>
            </button>
          </div>
        </div>

        {/* Today's Target Split Quick Launcher */}
        <div className="flex items-center justify-between gap-3 p-3 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)]">
          <div className="flex items-center gap-2.5 min-w-0">
            <Target className="w-5 h-5 stroke-[1.75] text-[var(--ember-text)] shrink-0" />
            <div className="min-w-0">
              <div className="text-[11px] font-semibold text-[var(--text-2)] uppercase tracking-wider">
                Today's Target ({todayScheduled.day})
              </div>
              <div className="text-xs font-semibold text-[var(--text)] truncate">
                {todayScheduled.label}
              </div>
            </div>
          </div>
          {todayScheduled.pattern !== 'rest' ? (
            <button
              type="button"
              onClick={() => {
                const match = state.workoutTemplates.find(t =>
                  t.movementPatterns?.includes(todayScheduled.pattern as ExerciseMovementPattern)
                );
                handleStartWorkout(match);
              }}
              className="min-h-[44px] py-2 px-3 rounded-xl bg-[var(--primary)] hover:opacity-90 text-xs font-semibold text-[var(--on-primary)] flex items-center gap-1.5 shrink-0 transition-opacity"
            >
              <Play className="w-3.5 h-3.5 stroke-[1.75]" />
              <span>Start Split</span>
            </button>
          ) : (
            <span className="text-xs font-medium text-[var(--ok)] px-2.5 py-1 rounded-lg bg-[var(--surface)] border border-[var(--line)]">
              Rest &amp; Recovery
            </span>
          )}
        </div>

        {/* 2. Metric Summary Tiles + WHO Weekly Strength Status */}
        <div className="grid grid-cols-2 sm:grid-cols-4 gap-2 pt-2 border-t border-[var(--line)]">
          <div className="p-2.5 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] flex flex-col">
            <span className="text-[11px] font-medium text-[var(--text-2)] uppercase tracking-wider">
              Workouts Done
            </span>
            <div className="flex items-baseline gap-1 mt-0.5">
              <span className="text-xl font-semibold font-mono tabular-nums text-[var(--text)]">
                {totalWorkouts}
              </span>
              <span className="text-[11px] text-[var(--text-2)]">sessions</span>
            </div>
          </div>

          <div className="p-2.5 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] flex flex-col">
            <span className="text-[11px] font-medium text-[var(--text-2)] uppercase tracking-wider">
              Total Reps
            </span>
            <div className="flex items-baseline gap-1 mt-0.5">
              <span className="text-xl font-semibold font-mono tabular-nums text-[var(--ok)]">
                {totalVolumeReps}
              </span>
              <span className="text-[11px] text-[var(--text-2)]">volume</span>
            </div>
          </div>

          <div className="p-2.5 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] flex flex-col">
            <span className="text-[11px] font-medium text-[var(--text-2)] uppercase tracking-wider">
              Active Time
            </span>
            <div className="flex items-baseline gap-1 mt-0.5">
              <span className="text-xl font-semibold font-mono tabular-nums text-[var(--cat-mind)]">
                {totalMinutes}
              </span>
              <span className="text-[11px] text-[var(--text-2)]">mins</span>
            </div>
          </div>

          <div className="p-2.5 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] flex flex-col">
            <span className="text-[11px] font-medium text-[var(--text-2)] uppercase tracking-wider">
              Personal Records
            </span>
            <div className="flex items-baseline gap-1 mt-0.5">
              <span className="text-xl font-semibold font-mono tabular-nums text-[var(--ember-text)]">
                {allPersonalBests.length}
              </span>
              <span className="text-[11px] text-[var(--text-2)]">tracked</span>
            </div>
          </div>
        </div>

        <div className="flex items-center gap-2 text-xs text-[var(--text-2)] px-1">
          <CheckCircle2 className={`w-3.5 h-3.5 stroke-[1.75] shrink-0 ${weeklyBalance.meetsWhoStrengthGuideline ? 'text-[var(--ok)]' : 'text-[var(--text-2)]'}`} />
          <span className="tabular-nums">{weeklyBalance.whoSummary}</span>
        </div>
      </div>

      {/* 3. Section Navigation */}
      <div className="flex items-center gap-1.5 p-1 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] overflow-x-auto scrollbar-none">
        <button
          type="button"
          onClick={() => {
            soundManager.playChime('click');
            setWorkoutTab('heatmap');
          }}
          className={`min-h-[44px] py-2 px-3 rounded-lg text-xs font-medium shrink-0 flex items-center justify-center gap-1.5 transition-colors ${
            workoutTab === 'heatmap'
              ? 'bg-[var(--primary)] text-[var(--on-primary)] font-semibold'
              : 'text-[var(--text-2)] hover:text-[var(--text)]'
          }`}
        >
          <Activity className="w-3.5 h-3.5 stroke-[1.75]" />
          <span>Muscle Map</span>
        </button>

        <button
          type="button"
          onClick={() => {
            soundManager.playChime('click');
            setWorkoutTab('scheduler');
          }}
          className={`min-h-[44px] py-2 px-3 rounded-lg text-xs font-medium shrink-0 flex items-center justify-center gap-1.5 transition-colors ${
            workoutTab === 'scheduler'
              ? 'bg-[var(--primary)] text-[var(--on-primary)] font-semibold'
              : 'text-[var(--text-2)] hover:text-[var(--text)]'
          }`}
        >
          <Calendar className="w-3.5 h-3.5 stroke-[1.75]" />
          <span>Weekly Split</span>
        </button>

        <button
          type="button"
          onClick={() => {
            soundManager.playChime('click');
            setWorkoutTab('routines');
          }}
          className={`min-h-[44px] py-2 px-3 rounded-lg text-xs font-medium shrink-0 flex items-center justify-center gap-1.5 transition-colors ${
            workoutTab === 'routines'
              ? 'bg-[var(--primary)] text-[var(--on-primary)] font-semibold'
              : 'text-[var(--text-2)] hover:text-[var(--text)]'
          }`}
        >
          <Dumbbell className="w-3.5 h-3.5 stroke-[1.75]" />
          <span className="tabular-nums">Routines ({state.workoutTemplates.length})</span>
        </button>

        <button
          type="button"
          onClick={() => {
            soundManager.playChime('click');
            setWorkoutTab('exercises');
          }}
          className={`min-h-[44px] py-2 px-3 rounded-lg text-xs font-medium shrink-0 flex items-center justify-center gap-1.5 transition-colors ${
            workoutTab === 'exercises'
              ? 'bg-[var(--primary)] text-[var(--on-primary)] font-semibold'
              : 'text-[var(--text-2)] hover:text-[var(--text)]'
          }`}
        >
          <Award className="w-3.5 h-3.5 stroke-[1.75]" />
          <span className="tabular-nums">Exercises ({state.exerciseLibrary.length})</span>
        </button>

        <button
          type="button"
          onClick={() => {
            soundManager.playChime('click');
            setWorkoutTab('history');
          }}
          className={`min-h-[44px] py-2 px-3 rounded-lg text-xs font-medium shrink-0 flex items-center justify-center gap-1.5 transition-colors ${
            workoutTab === 'history'
              ? 'bg-[var(--primary)] text-[var(--on-primary)] font-semibold'
              : 'text-[var(--text-2)] hover:text-[var(--text)]'
          }`}
        >
          <Clock className="w-3.5 h-3.5 stroke-[1.75]" />
          <span className="tabular-nums">History ({state.workoutSessions.length})</span>
        </button>
      </div>

      {/* TAB: MUSCLE HEATMAP */}
      {workoutTab === 'heatmap' && (
        <BodyMuscleHeatmap
          onSelectRoutinePattern={(pattern) => {
            setSelectedPattern(pattern);
            setWorkoutTab('exercises');
          }}
        />
      )}

      {/* TAB: WEEKLY SPLIT SCHEDULER */}
      {workoutTab === 'scheduler' && (
        <div className="flex flex-col gap-3 p-4 rounded-xl bg-[var(--surface)] border border-[var(--line)]">
          <div className="flex items-center justify-between pb-2 border-b border-[var(--line)]">
            <div className="flex items-center gap-2">
              <Calendar className="w-4 h-4 stroke-[1.75] text-[var(--ember-text)]" />
              <h4 className="text-xs font-semibold text-[var(--text)] uppercase tracking-wider">
                Weekly Calisthenics Split
              </h4>
            </div>
            <span className="text-[11px] text-[var(--text-2)]">Tap day to reassign focus</span>
          </div>

          {/* 7-Day Matrix */}
          <div className="grid grid-cols-1 sm:grid-cols-7 gap-2">
            {weeklySplit.map((dayItem, idx) => {
              const isToday = idx === todayDayIdx;
              return (
                <div
                  key={dayItem.day}
                  className={`p-2.5 rounded-xl border flex flex-col justify-between gap-2 ${
                    isToday
                      ? 'bg-[var(--surface-sunken)] border-[var(--ember)]'
                      : 'bg-[var(--surface-sunken)] border-[var(--line)]'
                  }`}
                >
                  <div className="flex items-center justify-between">
                    <span className={`text-[11px] font-semibold uppercase tracking-wider ${isToday ? 'text-[var(--ember-text)]' : 'text-[var(--text-2)]'}`}>
                      {dayItem.short}
                    </span>
                    {isToday && (
                      <span className="w-2 h-2 rounded-full bg-[var(--ember)]" aria-label="Today" />
                    )}
                  </div>

                  <div>
                    <span className="text-[10px] font-semibold px-1.5 py-0.5 rounded-lg border border-[var(--line)] bg-[var(--surface)] text-[var(--text)] inline-block uppercase">
                      {dayItem.pattern}
                    </span>
                    <div className="text-[11px] text-[var(--text)] font-medium mt-1 truncate">
                      {dayItem.label}
                    </div>
                  </div>

                  <select
                    aria-label={`${dayItem.day} training focus`}
                    value={dayItem.pattern}
                    onChange={(e) => handleUpdateDayPattern(idx, e.target.value as any)}
                    className="w-full min-h-[44px] text-xs py-1 px-1.5 rounded-lg bg-[var(--surface)] border border-[var(--line)] text-[var(--text)] outline-hidden"
                  >
                    <option value="push">Push</option>
                    <option value="pull">Pull</option>
                    <option value="legs">Legs</option>
                    <option value="core">Core</option>
                    <option value="rest">Rest</option>
                  </select>
                </div>
              );
            })}
          </div>
        </div>
      )}

      {/* TAB: ROUTINES & TEMPLATES */}
      {workoutTab === 'routines' && (
        <div className="grid grid-cols-1 md:grid-cols-2 gap-3">
          {state.workoutTemplates.map(tpl => {
            const linkedTarget = state.measurableTargets.find(t => t.id === tpl.linkedTargetId);
            return (
              <div
                key={tpl.id}
                className="p-4 rounded-xl bg-[var(--surface)] border border-[var(--line)] hover:border-[var(--line-strong)] transition-colors flex flex-col justify-between gap-3.5"
              >
                <div className="space-y-2">
                  <div className="flex items-start justify-between gap-2">
                    <div className="flex items-center gap-3 min-w-0">
                      <div className="w-10 h-10 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] flex items-center justify-center shrink-0">
                        <EntityIcon icon={tpl.icon} sizeClass="w-8 h-8 rounded object-cover" textClass="text-lg" />
                      </div>
                      <div className="min-w-0">
                        <h4 className="text-sm font-semibold text-[var(--text)] truncate">
                          {tpl.name}
                        </h4>
                        <div className="flex items-center gap-1.5 flex-wrap mt-0.5 text-[11px] text-[var(--text-2)] tabular-nums">
                          <span>{tpl.estimatedMinutes}m</span>
                          <span>·</span>
                          <span>{tpl.exercises.length} exercises</span>
                          {linkedTarget && (
                            <span className="px-1.5 py-0.5 rounded-lg text-[10px] font-medium bg-[var(--surface-sunken)] text-[var(--ok)] border border-[var(--line)]">
                              Target: {linkedTarget.title}
                            </span>
                          )}
                        </div>
                      </div>
                    </div>

                    {tpl.isCustom && (
                      confirmDeleteTemplateId === tpl.id ? (
                        <div className="flex items-center gap-1.5 shrink-0">
                          <button
                            type="button"
                            onClick={() => {
                              deleteWorkoutTemplate(tpl.id);
                              setConfirmDeleteTemplateId(null);
                            }}
                            className="min-h-[44px] px-2.5 rounded-lg bg-[var(--danger)] text-[var(--on-danger)] text-xs font-semibold"
                          >
                            Confirm
                          </button>
                          <button
                            type="button"
                            onClick={() => setConfirmDeleteTemplateId(null)}
                            className="min-h-[44px] px-2.5 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)]"
                          >
                            Cancel
                          </button>
                        </div>
                      ) : (
                        <button
                          type="button"
                          onClick={() => setConfirmDeleteTemplateId(tpl.id)}
                          aria-label={`Delete custom routine ${tpl.name}`}
                          className="min-h-[44px] min-w-[44px] flex items-center justify-center p-1.5 rounded-lg text-[var(--text-2)] hover:text-[var(--danger)]"
                        >
                          <Trash2 className="w-4 h-4 stroke-[1.75]" />
                        </button>
                      )
                    )}
                  </div>

                  <p className="text-xs text-[var(--text-2)] line-clamp-2">
                    {tpl.description}
                  </p>

                  <div className="flex flex-wrap gap-1.5 pt-1">
                    {tpl.exercises.map((item, idx) => {
                      const ex = state.exerciseLibrary.find(e => e.id === item.exerciseId);
                      return (
                        <span
                          key={idx}
                          className="px-2 py-1 rounded-lg text-[11px] bg-[var(--surface-sunken)] text-[var(--text-2)] border border-[var(--line)] flex items-center gap-1.5 tabular-nums"
                        >
                          <EntityIcon icon={ex?.icon || 'dumbbell'} sizeClass="w-3.5 h-3.5 rounded object-cover" textClass="text-xs" />
                          <span>{ex?.name || item.exerciseId}</span>
                          <span className="text-[var(--ok)] font-mono font-semibold">
                            {item.sets}×{item.targetReps}
                          </span>
                        </span>
                      );
                    })}
                  </div>
                </div>

                <div className="pt-2.5 border-t border-[var(--line)] flex items-center justify-between gap-2">
                  <button
                    type="button"
                    onClick={() => handleOpenEditTemplate(tpl)}
                    className="min-h-[44px] px-3 py-2 rounded-xl text-xs font-medium text-[var(--text-2)] hover:text-[var(--text)] hover:bg-[var(--surface-sunken)] flex items-center gap-1.5"
                  >
                    <Edit2 className="w-3.5 h-3.5 stroke-[1.75]" />
                    <span>Details</span>
                  </button>

                  <button
                    type="button"
                    onClick={() => handleStartWorkout(tpl)}
                    className="min-h-[44px] px-4 py-2 rounded-xl bg-[var(--primary)] text-[var(--on-primary)] text-xs font-semibold hover:opacity-90 flex items-center gap-1.5"
                  >
                    <Play className="w-3.5 h-3.5 stroke-[1.75]" />
                    <span>Start Workout</span>
                  </button>
                </div>
              </div>
            );
          })}
        </div>
      )}

      {/* TAB: EXERCISE LIBRARY */}
      {workoutTab === 'exercises' && (
        <div className="space-y-3">
          <div className="p-3 rounded-xl bg-[var(--surface)] border border-[var(--line)] space-y-2.5">
            <div className="flex items-center gap-2 px-2">
              <Search className="w-4 h-4 stroke-[1.75] text-[var(--text-2)]" />
              <input
                type="text"
                placeholder="Search exercise, muscle, or equipment..."
                value={exerciseSearch}
                onChange={e => setExerciseSearch(e.target.value)}
                className="w-full min-h-[44px] bg-transparent text-xs text-[var(--text)] placeholder-[var(--text-3)] outline-hidden"
              />
            </div>
            <div className="flex gap-1.5 overflow-x-auto pb-0.5">
              <button
                type="button"
                onClick={() => setSelectedPattern('all')}
                className={`min-h-[44px] px-3 py-1.5 rounded-lg text-xs font-medium transition-colors shrink-0 ${
                  selectedPattern === 'all'
                    ? 'bg-[var(--primary)] text-[var(--on-primary)] font-semibold'
                    : 'bg-[var(--surface-sunken)] text-[var(--text-2)] hover:text-[var(--text)]'
                }`}
              >
                All Patterns ({state.exerciseLibrary.length})
              </button>
              {(Object.keys(patternLabels) as ExerciseMovementPattern[]).map(p => (
                <button
                  key={p}
                  type="button"
                  onClick={() => setSelectedPattern(p)}
                  className={`min-h-[44px] px-3 py-1.5 rounded-lg text-xs font-medium transition-colors shrink-0 ${
                    selectedPattern === p
                      ? 'bg-[var(--primary)] text-[var(--on-primary)] font-semibold'
                      : 'bg-[var(--surface-sunken)] text-[var(--text-2)] hover:text-[var(--text)]'
                  }`}
                >
                  {patternLabels[p]}
                </button>
              ))}
            </div>
          </div>

          <div className="grid grid-cols-1 md:grid-cols-2 gap-2.5">
            {filteredExercises.map(ex => {
              const hasCues = ex.formCues && ex.formCues.length > 0;
              const isCuesExpanded = expandedCuesExerciseId === ex.id;
              return (
                <div
                  key={ex.id}
                  className="p-3.5 rounded-xl bg-[var(--surface)] border border-[var(--line)] flex flex-col justify-between gap-2"
                >
                  <div className="space-y-1.5">
                    <div className="flex items-start justify-between gap-2">
                      <div className="flex items-center gap-2.5">
                        <div className="w-9 h-9 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] flex items-center justify-center shrink-0">
                          <EntityIcon icon={ex.icon} sizeClass="w-7 h-7 rounded object-cover" textClass="text-base" />
                        </div>
                        <div>
                          <h4 className="text-xs sm:text-sm font-semibold text-[var(--text)]">
                            {ex.name}
                          </h4>
                          <div className="text-[11px] text-[var(--text-2)] flex items-center gap-1.5 flex-wrap">
                            <span className="font-semibold text-[var(--ok)] uppercase">{ex.pattern}</span>
                            <span>·</span>
                            <span>{ex.primaryMuscle}</span>
                            <span>·</span>
                            <span>{ex.equipment}</span>
                          </div>
                        </div>
                      </div>

                      {ex.personalBest?.maxReps ? (
                        <div className="px-2 py-0.5 rounded-lg bg-[var(--ember-soft)] border border-[var(--ember)]/30 text-[var(--ember-text)] text-[11px] font-semibold flex items-center gap-1 tabular-nums">
                          <Flame className="w-3 h-3 stroke-[1.75]" />
                          <span>PR: {ex.personalBest.maxReps}</span>
                        </div>
                      ) : null}
                    </div>

                    {hasCues && (
                      <div className="pt-1">
                        <button
                          type="button"
                          onClick={() => setExpandedCuesExerciseId(isCuesExpanded ? null : ex.id)}
                          className="min-h-[44px] px-1 text-xs font-medium text-[var(--ember-text)] hover:underline flex items-center gap-1"
                        >
                          <Info className="w-3.5 h-3.5 stroke-[1.75]" />
                          <span>{isCuesExpanded ? 'Hide Form Tips' : 'View Form Tips'}</span>
                        </button>
                        {isCuesExpanded && (
                          <div className="mt-1.5 p-2.5 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text-2)] space-y-1">
                            {ex.formCues.map((cue, i) => (
                              <div key={i} className="flex items-start gap-1.5">
                                <span className="text-[var(--ember-text)]">•</span>
                                <span className="text-[var(--text)]">{cue}</span>
                              </div>
                            ))}
                          </div>
                        )}
                      </div>
                    )}
                  </div>

                  <div className="pt-2 border-t border-[var(--line)] flex items-center justify-between text-[11px] text-[var(--text-2)] tabular-nums">
                    <span>Standard: {ex.defaultSets} sets × {ex.defaultReps} reps</span>
                    <span>Rest: {ex.defaultRestSeconds}s</span>
                  </div>
                </div>
              );
            })}
          </div>
        </div>
      )}

      {/* TAB: WORKOUT HISTORY */}
      {workoutTab === 'history' && (
        <div className="space-y-3">
          {state.workoutSessions.length === 0 ? (
            <div className="p-8 rounded-xl bg-[var(--surface)] border border-dashed border-[var(--line)] text-center flex flex-col items-center gap-2">
              <Clock className="w-7 h-7 stroke-[1.75] text-[var(--text-2)]" />
              <h4 className="text-sm font-semibold text-[var(--text)]">No workout history logged yet</h4>
              <p className="text-xs text-[var(--text-2)] max-w-sm">
                Start a live session from any routine above to track sets, reps, and PRs.
              </p>
              <button
                type="button"
                onClick={() => handleStartWorkout()}
                className="mt-2 min-h-[44px] px-4 py-2 rounded-xl bg-[var(--primary)] text-[var(--on-primary)] text-xs font-semibold"
              >
                Launch Workout
              </button>
            </div>
          ) : (
            <div className="space-y-2.5">
              {state.workoutSessions.map(session => (
                <div
                  key={session.id}
                  className="p-4 rounded-xl bg-[var(--surface)] border border-[var(--line)] flex flex-col gap-2.5"
                >
                  <div className="flex items-start justify-between gap-2">
                    <div className="flex items-center gap-2.5">
                      <div className="w-9 h-9 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] flex items-center justify-center shrink-0 text-[var(--ember-text)]">
                        <Dumbbell className="w-4 h-4 stroke-[1.75]" />
                      </div>
                      <div>
                        <h4 className="text-sm font-semibold text-[var(--text)]">
                          {session.routineName}
                        </h4>
                        <div className="flex items-center gap-2 text-[11px] text-[var(--text-2)] tabular-nums">
                          <span>{session.date}</span>
                          <span>·</span>
                          <span>{session.durationMinutes}m duration</span>
                          {session.overallRpe && (
                            <>
                              <span>·</span>
                              <span className="font-mono text-[var(--ember-text)] font-semibold">
                                RPE {session.overallRpe}
                              </span>
                            </>
                          )}
                        </div>
                      </div>
                    </div>

                    <div className="flex items-center gap-2">
                      <span className="px-2 py-0.5 rounded-lg text-xs font-mono tabular-nums font-semibold bg-[var(--surface-sunken)] text-[var(--ok)] border border-[var(--line)]">
                        +{session.xpEarned} XP
                      </span>
                      {confirmDeleteSessionId === session.id ? (
                        <div className="flex items-center gap-1.5">
                          <button
                            type="button"
                            onClick={() => {
                              deleteWorkoutSession(session.id);
                              setConfirmDeleteSessionId(null);
                            }}
                            className="min-h-[44px] px-2.5 rounded-lg bg-[var(--danger)] text-[var(--on-danger)] text-xs font-semibold"
                          >
                            Confirm
                          </button>
                          <button
                            type="button"
                            onClick={() => setConfirmDeleteSessionId(null)}
                            className="min-h-[44px] px-2.5 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)]"
                          >
                            Cancel
                          </button>
                        </div>
                      ) : (
                        <button
                          type="button"
                          onClick={() => setConfirmDeleteSessionId(session.id)}
                          aria-label={`Delete workout session ${session.routineName}`}
                          className="min-h-[44px] min-w-[44px] flex items-center justify-center p-1.5 rounded-lg text-[var(--text-2)] hover:text-[var(--danger)]"
                        >
                          <Trash2 className="w-4 h-4 stroke-[1.75]" />
                        </button>
                      )}
                    </div>
                  </div>

                  <div className="grid grid-cols-3 gap-2 p-2.5 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-center tabular-nums">
                    <div>
                      <span className="text-[10px] text-[var(--text-2)] uppercase font-semibold">Volume</span>
                      <div className="text-xs font-semibold font-mono text-[var(--text)] mt-0.5">
                        {session.totalVolumeReps} reps
                      </div>
                    </div>
                    <div>
                      <span className="text-[10px] text-[var(--text-2)] uppercase font-semibold">Exercises</span>
                      <div className="text-xs font-semibold font-mono text-[var(--ok)] mt-0.5">
                        {session.exercises.length} movements
                      </div>
                    </div>
                    <div>
                      <span className="text-[10px] text-[var(--text-2)] uppercase font-semibold">Coins</span>
                      <div className="text-xs font-semibold font-mono text-[var(--ember-text)] mt-0.5">
                        +{session.coinsEarned}
                      </div>
                    </div>
                  </div>

                  {session.newPersonalBests && session.newPersonalBests.length > 0 && (
                    <div className="flex items-center gap-1.5 flex-wrap">
                      {session.newPersonalBests.map((pb, i) => (
                        <span
                          key={i}
                          className="px-2 py-0.5 rounded-lg bg-[var(--ember-soft)] border border-[var(--ember)]/30 text-[var(--ember-text)] text-[11px] font-medium flex items-center gap-1"
                        >
                          <Flame className="w-3 h-3 stroke-[1.75]" />
                          <span>{pb}</span>
                        </span>
                      ))}
                    </div>
                  )}

                  {session.notes && (
                    <p className="text-xs text-[var(--text-2)] italic">
                      "{session.notes}"
                    </p>
                  )}
                </div>
              ))}
            </div>
          )}
        </div>
      )}

      {/* MODALS */}
      <WorkoutPlayerModal
        isOpen={isPlayerOpen}
        onClose={() => setIsPlayerOpen(false)}
        template={selectedTemplateForRun}
      />

      <WorkoutTemplateModal
        isOpen={isTemplateModalOpen}
        onClose={() => setIsTemplateModalOpen(false)}
        initialTemplate={editingTemplate}
      />

      <CustomExerciseModal
        isOpen={isCustomExModalOpen}
        onClose={() => setIsCustomExModalOpen(false)}
      />
    </div>
  );
};
