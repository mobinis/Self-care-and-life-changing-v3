import React, { useState, useEffect, useMemo } from 'react';
import { useApp } from '../../context/AppContext';
import {
  WorkoutRoutineTemplate,
  WorkoutExerciseLog,
  WorkoutSet,
  ExerciseItem
} from '../../types';
import {
  X,
  Play,
  Pause,
  Plus,
  Trash2,
  CheckCircle2,
  Circle,
  Clock,
  ChevronRight,
  ChevronLeft,
  ChevronDown,
  ChevronUp,
  Info,
  Flame,
  Award,
  Volume2,
  VolumeX,
  FastForward
} from 'lucide-react';
import { soundManager } from '../../utils/soundHaptics';
import { EntityIcon } from '../common/EntityIcon';
import { getRpeAutoregulationGuidance } from '../../utils/workoutScience';

interface WorkoutPlayerModalProps {
  isOpen: boolean;
  onClose: () => void;
  template?: WorkoutRoutineTemplate | null;
}

export const WorkoutPlayerModal: React.FC<WorkoutPlayerModalProps> = ({
  isOpen,
  onClose,
  template
}) => {
  const { state, saveWorkoutSession, showToast } = useApp();

  const [workoutSeconds, setWorkoutSeconds] = useState(0);
  const [isWorkoutPaused, setIsWorkoutPaused] = useState(false);
  const [workoutPhase, setWorkoutPhase] = useState<'prep' | 'work' | 'rest' | 'complete'>('work');

  const [exerciseLogs, setExerciseLogs] = useState<WorkoutExerciseLog[]>([]);
  const [activeExerciseIndex, setActiveExerciseIndex] = useState(0);

  const defaultPrepConfig = state.workoutTimerConfig?.preparationSeconds || 15;
  const [prepSecondsRemaining, setPrepSecondsRemaining] = useState<number | null>(null);
  const [prepTimerTarget, setPrepTimerTarget] = useState<number>(defaultPrepConfig);
  const [isPrepTimerActive, setIsPrepTimerActive] = useState(false);

  const [restSecondsRemaining, setRestSecondsRemaining] = useState<number | null>(null);
  const [isRestTimerActive, setIsRestTimerActive] = useState(false);

  const [showFormCues, setShowFormCues] = useState(false);
  const [isAddExerciseOpen, setIsAddExerciseOpen] = useState(false);
  const [addSearch, setAddSearch] = useState('');
  const [overallNotes, setOverallNotes] = useState('');
  const [overallRpe, setOverallRpe] = useState<number>(7.5);
  const [isFinishing, setIsFinishing] = useState(false);
  const [soundEnabled, setSoundEnabled] = useState(true);

  useEffect(() => {
    if (!isOpen) return;

    setWorkoutSeconds(0);
    setIsWorkoutPaused(false);
    setActiveExerciseIndex(0);
    setPrepSecondsRemaining(null);
    setIsPrepTimerActive(false);
    setRestSecondsRemaining(null);
    setIsRestTimerActive(false);
    setIsFinishing(false);
    setWorkoutPhase('work');

    if (template && template.exercises.length > 0) {
      const logs: WorkoutExerciseLog[] = template.exercises.map(te => {
        const exItem = state.exerciseLibrary.find(e => e.id === te.exerciseId);
        const sets: WorkoutSet[] = Array.from({ length: te.sets }).map((_, i) => ({
          setNumber: i + 1,
          reps: te.targetReps,
          weightKg: te.targetWeightKg || 0,
          isCompleted: false,
          rpe: 7
        }));

        return {
          exerciseId: te.exerciseId,
          exerciseName: exItem?.name || 'Exercise',
          pattern: exItem?.pattern || 'push',
          icon: exItem?.icon || 'dumbbell',
          sets,
          notes: te.notes || ''
        };
      });
      setExerciseLogs(logs);
    } else {
      const defaultEx = state.exerciseLibrary[0] || {
        id: 'ex_pushup',
        name: 'Standard Push-Up',
        pattern: 'push' as const,
        icon: 'dumbbell',
        defaultSets: 3,
        defaultReps: 15,
        defaultRestSeconds: 60
      };
      setExerciseLogs([
        {
          exerciseId: defaultEx.id,
          exerciseName: defaultEx.name,
          pattern: defaultEx.pattern,
          icon: defaultEx.icon,
          sets: [
            { setNumber: 1, reps: defaultEx.defaultReps, weightKg: 0, isCompleted: false, rpe: 7 },
            { setNumber: 2, reps: defaultEx.defaultReps, weightKg: 0, isCompleted: false, rpe: 7.5 },
            { setNumber: 3, reps: defaultEx.defaultReps, weightKg: 0, isCompleted: false, rpe: 8 }
          ],
          notes: ''
        }
      ]);
    }
  }, [isOpen, template]);

  useEffect(() => {
    if (!isOpen || isWorkoutPaused || isFinishing) return;
    const interval = setInterval(() => {
      setWorkoutSeconds(prev => prev + 1);
    }, 1000);
    return () => clearInterval(interval);
  }, [isOpen, isWorkoutPaused, isFinishing]);

  useEffect(() => {
    if (!isPrepTimerActive || prepSecondsRemaining === null) return;
    if (prepSecondsRemaining <= 0) {
      if (soundEnabled) {
        soundManager.playWhistle();
      }
      soundManager.vibrate([60, 40, 80]);
      setIsPrepTimerActive(false);
      setPrepSecondsRemaining(null);
      setWorkoutPhase('work');
      showToast('Preparation complete. Begin your set.');
      return;
    }

    if (soundEnabled && (prepSecondsRemaining === 3 || prepSecondsRemaining === 2 || prepSecondsRemaining === 1)) {
      soundManager.playCountdownPing(prepSecondsRemaining);
      soundManager.vibrate(25);
    }

    const interval = setInterval(() => {
      setPrepSecondsRemaining(prev => (prev !== null && prev > 0 ? prev - 1 : 0));
    }, 1000);
    return () => clearInterval(interval);
  }, [isPrepTimerActive, prepSecondsRemaining, soundEnabled]);

  useEffect(() => {
    if (!isRestTimerActive || restSecondsRemaining === null) return;
    if (restSecondsRemaining <= 0) {
      if (soundEnabled) {
        soundManager.playWhistle();
      }
      soundManager.vibrate([60, 40, 80]);
      setIsRestTimerActive(false);
      setRestSecondsRemaining(0);
      setWorkoutPhase('work');
      showToast('Rest complete. Start your set.');
      return;
    }

    if (soundEnabled && (restSecondsRemaining === 3 || restSecondsRemaining === 2 || restSecondsRemaining === 1)) {
      soundManager.playCountdownPing(restSecondsRemaining);
      soundManager.vibrate(25);
    }

    const interval = setInterval(() => {
      setRestSecondsRemaining(prev => (prev !== null && prev > 0 ? prev - 1 : 0));
    }, 1000);
    return () => clearInterval(interval);
  }, [isRestTimerActive, restSecondsRemaining, soundEnabled]);

  const activeRpeGuidance = useMemo(
    () => getRpeAutoregulationGuidance(overallRpe),
    [overallRpe]
  );

  if (!isOpen) return null;

  const activeLog = exerciseLogs[activeExerciseIndex];
  const activeExMeta = state.exerciseLibrary.find(e => e.id === activeLog?.exerciseId);

  const formatTime = (secs: number) => {
    const m = Math.floor(secs / 60);
    const s = secs % 60;
    return `${m.toString().padStart(2, '0')}:${s.toString().padStart(2, '0')}`;
  };

  const handleStartPreparation = (seconds?: number) => {
    const duration = seconds ?? prepTimerTarget ?? 15;
    const clamped = Math.max(15, Math.min(120, duration));
    setPrepTimerTarget(clamped);
    setPrepSecondsRemaining(clamped);
    setIsPrepTimerActive(true);
    setWorkoutPhase('prep');
    soundManager.playChime('click');
  };

  const handleAdjustPrep = (delta: number) => {
    setPrepSecondsRemaining(prev => {
      if (prev === null) return Math.max(15, delta);
      return Math.max(0, prev + delta);
    });
  };

  const handleSkipPrep = () => {
    setIsPrepTimerActive(false);
    setPrepSecondsRemaining(null);
    setWorkoutPhase('work');
    soundManager.playChime('click');
  };

  const handleStartRest = (seconds: number) => {
    setRestSecondsRemaining(seconds);
    setIsRestTimerActive(true);
    setWorkoutPhase('rest');
  };

  const handleAdjustRest = (delta: number) => {
    setRestSecondsRemaining(prev => {
      if (prev === null) return Math.max(15, delta);
      return Math.max(0, prev + delta);
    });
  };

  const handleToggleSetComplete = (setIdx: number) => {
    if (!activeLog) return;
    soundManager.playChime('click');

    const updatedLogs = [...exerciseLogs];
    const currentSet = updatedLogs[activeExerciseIndex].sets[setIdx];
    const willBeComplete = !currentSet.isCompleted;

    updatedLogs[activeExerciseIndex].sets[setIdx] = {
      ...currentSet,
      isCompleted: willBeComplete,
      completedAt: willBeComplete ? Date.now() : undefined
    };

    setExerciseLogs(updatedLogs);

    if (willBeComplete) {
      const restDuration = activeExMeta?.defaultRestSeconds || 60;
      handleStartRest(restDuration);
    }
  };

  const handleUpdateSetReps = (setIdx: number, delta: number) => {
    if (!activeLog) return;
    const updatedLogs = [...exerciseLogs];
    const cur = updatedLogs[activeExerciseIndex].sets[setIdx];
    updatedLogs[activeExerciseIndex].sets[setIdx] = {
      ...cur,
      reps: Math.max(0, cur.reps + delta)
    };
    setExerciseLogs(updatedLogs);
  };

  const handleUpdateSetWeight = (setIdx: number, delta: number) => {
    if (!activeLog) return;
    const updatedLogs = [...exerciseLogs];
    const cur = updatedLogs[activeExerciseIndex].sets[setIdx];
    updatedLogs[activeExerciseIndex].sets[setIdx] = {
      ...cur,
      weightKg: Math.max(0, Math.round((cur.weightKg + delta) * 10) / 10)
    };
    setExerciseLogs(updatedLogs);
  };

  const handleUpdateSetRpe = (setIdx: number, rpe: number) => {
    if (!activeLog) return;
    const updatedLogs = [...exerciseLogs];
    updatedLogs[activeExerciseIndex].sets[setIdx] = {
      ...updatedLogs[activeExerciseIndex].sets[setIdx],
      rpe
    };
    setExerciseLogs(updatedLogs);
  };

  const handleAddSet = () => {
    if (!activeLog) return;
    const updatedLogs = [...exerciseLogs];
    const lastSet = activeLog.sets[activeLog.sets.length - 1];
    const newSetNumber = activeLog.sets.length + 1;
    updatedLogs[activeExerciseIndex].sets.push({
      setNumber: newSetNumber,
      reps: lastSet ? lastSet.reps : 10,
      weightKg: lastSet ? lastSet.weightKg : 0,
      isCompleted: false,
      rpe: lastSet ? lastSet.rpe : 7
    });
    setExerciseLogs(updatedLogs);
  };

  const handleRemoveSet = (setIdx: number) => {
    if (!activeLog || activeLog.sets.length <= 1) return;
    const updatedLogs = [...exerciseLogs];
    updatedLogs[activeExerciseIndex].sets = updatedLogs[activeExerciseIndex].sets
      .filter((_, i) => i !== setIdx)
      .map((s, idx) => ({ ...s, setNumber: idx + 1 }));
    setExerciseLogs(updatedLogs);
  };

  const handleAddExerciseToWorkout = (ex: ExerciseItem) => {
    soundManager.playChime('click');
    const newLog: WorkoutExerciseLog = {
      exerciseId: ex.id,
      exerciseName: ex.name,
      pattern: ex.pattern,
      icon: ex.icon,
      sets: Array.from({ length: ex.defaultSets }).map((_, i) => ({
        setNumber: i + 1,
        reps: ex.defaultReps,
        weightKg: 0,
        isCompleted: false,
        rpe: 7
      })),
      notes: ''
    };
    setExerciseLogs([...exerciseLogs, newLog]);
    setActiveExerciseIndex(exerciseLogs.length);
    setIsAddExerciseOpen(false);
  };

  const totalCompletedSets = exerciseLogs.reduce(
    (sum, ex) => sum + ex.sets.filter(s => s.isCompleted).length,
    0
  );
  const totalSets = exerciseLogs.reduce((sum, ex) => sum + ex.sets.length, 0);

  const totalVolumeReps = exerciseLogs.reduce(
    (sum, ex) =>
      sum + ex.sets.filter(s => s.isCompleted).reduce((sSum, s) => sSum + s.reps, 0),
    0
  );

  const handleFinishWorkout = () => {
    const elapsedMinutes = Math.max(1, Math.round(workoutSeconds / 60));
    saveWorkoutSession({
      routineName: template?.name || 'Physical Training Session',
      routineId: template?.id || null,
      durationMinutes: elapsedMinutes,
      exercises: exerciseLogs,
      overallRpe,
      notes: overallNotes.trim()
    });
    onClose();
  };

  return (
    <div className="fixed inset-0 z-50 flex items-end sm:items-center justify-center p-0 sm:p-4 bg-black/75 overflow-y-auto">
      <div className="relative w-full max-w-2xl sm:my-auto rounded-t-[16px] sm:rounded-2xl bg-[var(--surface-raised)] border border-[var(--line)] p-4 sm:p-5 text-[var(--text)] max-h-[95vh] flex flex-col">
        {/* Top Control Bar */}
        <div className="flex items-center justify-between gap-2 pb-3 border-b border-[var(--line)]">
          <div className="flex items-center gap-2.5 min-w-0">
            <div className="w-10 h-10 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] flex items-center justify-center shrink-0">
              <EntityIcon icon={template?.icon || activeLog?.icon || 'dumbbell'} sizeClass="w-8 h-8 rounded object-cover" textClass="text-lg" />
            </div>
            <div className="min-w-0">
              <h3 className="text-sm sm:text-base font-semibold break-words tracking-tight leading-snug">
                {template?.name || 'Workout Session'}
              </h3>
              <div className="flex items-center gap-2 text-[11px] text-[var(--text-2)] font-mono tabular-nums flex-wrap">
                <span className="flex items-center gap-1">
                  <Clock className="w-3 h-3 stroke-[1.75] text-[var(--ember-text)]" />
                  {formatTime(workoutSeconds)}
                </span>
                <span>·</span>
                <span>Sets: {totalCompletedSets}/{totalSets}</span>
                <span>·</span>
                <span className={`px-1.5 py-0.5 rounded font-sans font-semibold uppercase text-[10px] border ${
                  workoutPhase === 'prep'
                    ? 'bg-[var(--surface-sunken)] text-[var(--cat-mind)] border-[var(--line-strong)]'
                    : workoutPhase === 'rest'
                    ? 'bg-[var(--ember-soft)] text-[var(--ember-text)] border-[var(--ember)]/30'
                    : 'bg-[var(--surface-sunken)] text-[var(--ok)] border-[var(--line)]'
                }`}>
                  {workoutPhase}
                </span>
              </div>
            </div>
          </div>

          <div className="flex items-center gap-1.5 shrink-0">
            <button
              type="button"
              onClick={() => setIsWorkoutPaused(!isWorkoutPaused)}
              aria-label={isWorkoutPaused ? 'Resume session' : 'Pause session'}
              className="min-h-[44px] min-w-[44px] flex items-center justify-center p-2 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-[var(--text-2)] hover:text-[var(--text)]"
            >
              {isWorkoutPaused ? <Play className="w-4 h-4 stroke-[1.75] text-[var(--ok)]" /> : <Pause className="w-4 h-4 stroke-[1.75]" />}
            </button>
            <button
              type="button"
              onClick={() => setSoundEnabled(!soundEnabled)}
              aria-label={soundEnabled ? 'Mute chimes' : 'Enable chimes'}
              className="min-h-[44px] min-w-[44px] flex items-center justify-center p-2 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-[var(--text-2)] hover:text-[var(--text)]"
            >
              {soundEnabled ? <Volume2 className="w-4 h-4 stroke-[1.75] text-[var(--ember-text)]" /> : <VolumeX className="w-4 h-4 stroke-[1.75]" />}
            </button>
            <button
              type="button"
              onClick={() => setIsFinishing(true)}
              className="min-h-[44px] px-3 py-2 rounded-xl bg-[var(--primary)] text-[var(--on-primary)] text-xs font-semibold hover:opacity-90 flex items-center gap-1"
            >
              <Award className="w-3.5 h-3.5 stroke-[1.75]" />
              <span>Finish</span>
            </button>
            <button
              type="button"
              onClick={onClose}
              aria-label="Close workout player"
              className="min-h-[44px] min-w-[44px] flex items-center justify-center p-2 rounded-xl hover:bg-[var(--surface-sunken)] text-[var(--text-2)] hover:text-[var(--text)]"
            >
              <X className="w-5 h-5 stroke-[1.75]" />
            </button>
          </div>
        </div>

        {/* PREPARATION COUNTDOWN BANNER */}
        {prepSecondsRemaining !== null && (
          <div className="mt-3 p-3.5 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line-strong)] flex flex-wrap items-center justify-between gap-3">
            <div>
              <div className="text-[11px] uppercase font-semibold text-[var(--cat-mind)] tracking-wider">
                Preparation Interval · {activeLog?.exerciseName || 'Upcoming Set'}
              </div>
              <div className="text-2xl font-semibold font-mono tabular-nums text-[var(--text)] flex items-baseline gap-2">
                <span>{prepSecondsRemaining}s</span>
                <span className="text-xs text-[var(--text-2)] font-sans font-medium">
                  {prepSecondsRemaining <= 3 ? 'Get ready' : 'Assume starting position'}
                </span>
              </div>
            </div>

            <div className="flex items-center gap-1.5 ml-auto">
              <button
                type="button"
                onClick={() => handleAdjustPrep(-5)}
                className="min-h-[44px] px-2.5 py-1 rounded-lg bg-[var(--surface)] text-xs font-medium text-[var(--text-2)] border border-[var(--line)]"
              >
                -5s
              </button>
              <button
                type="button"
                onClick={() => handleAdjustPrep(15)}
                className="min-h-[44px] px-2.5 py-1 rounded-lg bg-[var(--surface)] text-xs font-medium text-[var(--text-2)] border border-[var(--line)]"
              >
                +15s
              </button>
              <button
                type="button"
                onClick={() => setIsPrepTimerActive(!isPrepTimerActive)}
                aria-label={isPrepTimerActive ? 'Pause preparation' : 'Resume preparation'}
                className="min-h-[44px] min-w-[44px] flex items-center justify-center p-2 rounded-lg bg-[var(--surface)] text-[var(--text)] border border-[var(--line)]"
              >
                {isPrepTimerActive ? <Pause className="w-4 h-4 stroke-[1.75]" /> : <Play className="w-4 h-4 stroke-[1.75]" />}
              </button>
              <button
                type="button"
                onClick={handleSkipPrep}
                className="min-h-[44px] px-3 py-1 rounded-lg bg-[var(--primary)] text-[var(--on-primary)] text-xs font-semibold"
              >
                Start Set
              </button>
            </div>
          </div>
        )}

        {/* REST TIMER BANNER */}
        {restSecondsRemaining !== null && (
          <div className="mt-3 p-3 rounded-xl bg-[var(--ember-soft)] border border-[var(--ember)]/30 flex items-center justify-between gap-3">
            <div className="flex items-center gap-3">
              <Clock className="w-5 h-5 stroke-[1.75] text-[var(--ember-text)]" />
              <div>
                <div className="text-[11px] uppercase font-semibold text-[var(--ember-text)] tracking-wider">
                  Rest Interval
                </div>
                <div className="text-lg font-semibold font-mono tabular-nums text-[var(--text)]">
                  {formatTime(restSecondsRemaining)}
                </div>
              </div>
            </div>

            <div className="flex items-center gap-1.5">
              <button
                type="button"
                onClick={() => handleAdjustRest(-15)}
                className="min-h-[44px] px-2.5 py-1 rounded-lg bg-[var(--surface)] text-xs font-medium text-[var(--text)] border border-[var(--line)]"
              >
                -15s
              </button>
              <button
                type="button"
                onClick={() => handleAdjustRest(30)}
                className="min-h-[44px] px-2.5 py-1 rounded-lg bg-[var(--surface)] text-xs font-medium text-[var(--text)] border border-[var(--line)]"
              >
                +30s
              </button>
              <button
                type="button"
                onClick={() => setIsRestTimerActive(!isRestTimerActive)}
                aria-label={isRestTimerActive ? 'Pause rest' : 'Resume rest'}
                className="min-h-[44px] min-w-[44px] flex items-center justify-center p-2 rounded-lg bg-[var(--surface)] text-[var(--text)] border border-[var(--line)]"
              >
                {isRestTimerActive ? <Pause className="w-4 h-4 stroke-[1.75]" /> : <Play className="w-4 h-4 stroke-[1.75]" />}
              </button>
              <button
                type="button"
                onClick={() => {
                  setIsRestTimerActive(false);
                  setRestSecondsRemaining(null);
                  setWorkoutPhase('work');
                }}
                className="min-h-[44px] px-3 py-1 rounded-lg bg-[var(--primary)] text-[var(--on-primary)] text-xs font-semibold"
              >
                Skip
              </button>
            </div>
          </div>
        )}

        {/* Exercise Sequence Stepper */}
        <div className="flex items-center gap-1.5 overflow-x-auto py-3 no-scrollbar">
          {exerciseLogs.map((log, idx) => {
            const isCompleted = log.sets.every(s => s.isCompleted);
            const isActive = idx === activeExerciseIndex;
            return (
              <button
                key={idx}
                type="button"
                onClick={() => {
                  soundManager.playChime('click');
                  setActiveExerciseIndex(idx);
                }}
                className={`min-h-[44px] px-3 py-1.5 rounded-xl text-xs font-medium flex items-center gap-1.5 shrink-0 border transition-colors ${
                  isActive
                    ? 'bg-[var(--primary)] text-[var(--on-primary)] border-[var(--primary)] font-semibold'
                    : isCompleted
                    ? 'bg-[var(--surface-sunken)] text-[var(--ok)] border-[var(--line)]'
                    : 'bg-[var(--surface-sunken)] text-[var(--text-2)] hover:text-[var(--text)] border-[var(--line)]'
                }`}
              >
                <EntityIcon icon={log.icon} sizeClass="w-4 h-4 rounded object-cover" textClass="text-xs" />
                <span className="max-w-[120px] truncate">{log.exerciseName}</span>
                {isCompleted && <CheckCircle2 className="w-3.5 h-3.5 stroke-[1.75] text-[var(--ok)]" />}
              </button>
            );
          })}

          <button
            type="button"
            onClick={() => setIsAddExerciseOpen(true)}
            className="min-h-[44px] px-3 py-1.5 rounded-xl bg-[var(--surface-sunken)] text-[var(--text-2)] hover:text-[var(--text)] text-xs font-medium border border-dashed border-[var(--line)] flex items-center gap-1 shrink-0"
          >
            <Plus className="w-3.5 h-3.5 stroke-[1.75]" />
            <span>Add</span>
          </button>
        </div>

        {/* ACTIVE EXERCISE MAIN CARD */}
        {activeLog ? (
          <div className="overflow-y-auto flex-1 space-y-3 pr-1">
            <div className="p-3.5 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] flex flex-col gap-2.5">
              <div className="flex items-start justify-between gap-2">
                <div className="flex items-center gap-2.5">
                  <div className="w-10 h-10 rounded-xl bg-[var(--surface)] border border-[var(--line)] flex items-center justify-center shrink-0">
                    <EntityIcon icon={activeLog.icon} sizeClass="w-8 h-8 rounded object-cover" textClass="text-lg" />
                  </div>
                  <div>
                    <div className="flex items-center gap-1.5">
                      <h4 className="text-base font-semibold text-[var(--text)]">
                        {activeLog.exerciseName}
                      </h4>
                      <span className="px-1.5 py-0.5 rounded-lg text-[10px] font-semibold bg-[var(--surface)] text-[var(--text-2)] border border-[var(--line)] uppercase">
                        {activeLog.pattern}
                      </span>
                    </div>
                    <div className="text-xs text-[var(--text-2)] flex items-center gap-2 mt-0.5 flex-wrap">
                      <span>{activeExMeta?.primaryMuscle}</span>
                      {activeExMeta?.equipment && (
                        <>
                          <span>·</span>
                          <span>{activeExMeta.equipment}</span>
                        </>
                      )}
                      {activeExMeta?.personalBest?.maxReps && (
                        <>
                          <span>·</span>
                          <span className="text-[var(--ember-text)] font-semibold flex items-center gap-0.5 tabular-nums">
                            <Flame className="w-3 h-3 stroke-[1.75]" /> PR: {activeExMeta.personalBest.maxReps} reps
                          </span>
                        </>
                      )}
                    </div>
                  </div>
                </div>

                <div className="flex items-center gap-1.5 shrink-0">
                  <button
                    type="button"
                    onClick={() => handleStartPreparation(prepTimerTarget)}
                    className="min-h-[44px] px-2.5 py-1.5 rounded-lg bg-[var(--surface)] text-[var(--cat-mind)] text-xs font-medium flex items-center gap-1 border border-[var(--line)]"
                    title={`Start ${prepTimerTarget}s preparation countdown before set`}
                  >
                    <FastForward className="w-3.5 h-3.5 stroke-[1.75]" />
                    <span className="tabular-nums">Prep ({prepTimerTarget}s)</span>
                  </button>

                  {activeExMeta?.formCues && activeExMeta.formCues.length > 0 && (
                    <button
                      type="button"
                      onClick={() => setShowFormCues(!showFormCues)}
                      className="min-h-[44px] px-2.5 py-1.5 rounded-lg bg-[var(--surface)] text-[var(--text-2)] hover:text-[var(--text)] text-xs font-medium flex items-center gap-1 border border-[var(--line)]"
                    >
                      <Info className="w-3.5 h-3.5 stroke-[1.75] text-[var(--ember-text)]" />
                      <span>Cues</span>
                      {showFormCues ? <ChevronUp className="w-3.5 h-3.5" /> : <ChevronDown className="w-3.5 h-3.5" />}
                    </button>
                  )}
                </div>
              </div>

              {showFormCues && activeExMeta?.formCues && (
                <div className="p-2.5 rounded-xl bg-[var(--surface)] border border-[var(--line)] space-y-1">
                  <div className="text-[11px] font-semibold uppercase tracking-wider text-[var(--ember-text)]">
                    Biomechanics &amp; Execution Tips
                  </div>
                  <ul className="text-xs text-[var(--text)] space-y-1 list-disc list-inside">
                    {activeExMeta.formCues.map((cue, i) => (
                      <li key={i}>{cue}</li>
                    ))}
                  </ul>
                </div>
              )}
            </div>

            {/* SETS LOGGING TABLE */}
            <div className="space-y-2">
              <div className="grid grid-cols-12 gap-1 px-3 text-[11px] font-semibold uppercase text-[var(--text-2)] tracking-wider">
                <span className="col-span-2 text-center">Set</span>
                <span className="col-span-4 text-center">Reps</span>
                <span className="col-span-3 text-center">Weight (kg)</span>
                <span className="col-span-3 text-center">Status</span>
              </div>

              {activeLog.sets.map((set, sIdx) => {
                const setGuidance = getRpeAutoregulationGuidance(set.rpe || 7);
                return (
                  <div
                    key={sIdx}
                    className={`p-2.5 rounded-xl border transition-colors flex flex-col gap-2 ${
                      set.isCompleted
                        ? 'bg-[var(--surface-sunken)] border-[var(--ok)]/50'
                        : 'bg-[var(--surface)] border-[var(--line)]'
                    }`}
                  >
                    <div className="grid grid-cols-12 gap-1 items-center">
                      <div className="col-span-2 text-center font-mono tabular-nums font-semibold text-sm">
                        <span
                          className={`w-7 h-7 mx-auto rounded-full flex items-center justify-center ${
                            set.isCompleted
                              ? 'bg-[var(--ok)] text-[var(--on-ok)]'
                              : 'bg-[var(--surface-sunken)] text-[var(--text-2)]'
                          }`}
                        >
                          {set.setNumber}
                        </span>
                      </div>

                      <div className="col-span-4 flex items-center justify-center gap-1">
                        <button
                          type="button"
                          aria-label={`Decrease set ${set.setNumber} reps`}
                          onClick={() => handleUpdateSetReps(sIdx, -1)}
                          className="min-w-[36px] min-h-[44px] rounded-lg bg-[var(--surface-sunken)] text-xs font-semibold text-[var(--text-2)] hover:text-[var(--text)] flex items-center justify-center"
                        >
                          -
                        </button>
                        <input
                          type="number"
                          aria-label={`Set ${set.setNumber} reps`}
                          min={0}
                          value={set.reps}
                          onChange={e => {
                            const val = parseInt(e.target.value, 10) || 0;
                            const updatedLogs = [...exerciseLogs];
                            updatedLogs[activeExerciseIndex].sets[sIdx].reps = val;
                            setExerciseLogs(updatedLogs);
                          }}
                          className="w-12 min-h-[44px] rounded-lg bg-[var(--surface-sunken)] text-center font-mono tabular-nums font-semibold text-sm text-[var(--text)] outline-hidden border border-[var(--line)]"
                        />
                        <button
                          type="button"
                          aria-label={`Increase set ${set.setNumber} reps`}
                          onClick={() => handleUpdateSetReps(sIdx, 1)}
                          className="min-w-[36px] min-h-[44px] rounded-lg bg-[var(--surface-sunken)] text-xs font-semibold text-[var(--text-2)] hover:text-[var(--text)] flex items-center justify-center"
                        >
                          +
                        </button>
                      </div>

                      <div className="col-span-3 flex items-center justify-center gap-1">
                        <button
                          type="button"
                          aria-label={`Decrease set ${set.setNumber} weight`}
                          onClick={() => handleUpdateSetWeight(sIdx, -2.5)}
                          className="min-w-[32px] min-h-[44px] rounded-lg bg-[var(--surface-sunken)] text-xs font-semibold text-[var(--text-2)] hover:text-[var(--text)] flex items-center justify-center"
                        >
                          -
                        </button>
                        <input
                          type="number"
                          aria-label={`Set ${set.setNumber} weight kg`}
                          step={0.5}
                          min={0}
                          value={set.weightKg}
                          onChange={e => {
                            const val = parseFloat(e.target.value) || 0;
                            const updatedLogs = [...exerciseLogs];
                            updatedLogs[activeExerciseIndex].sets[sIdx].weightKg = val;
                            setExerciseLogs(updatedLogs);
                          }}
                          className="w-12 min-h-[44px] rounded-lg bg-[var(--surface-sunken)] text-center font-mono tabular-nums font-semibold text-xs text-[var(--text)] outline-hidden border border-[var(--line)]"
                        />
                        <button
                          type="button"
                          aria-label={`Increase set ${set.setNumber} weight`}
                          onClick={() => handleUpdateSetWeight(sIdx, 2.5)}
                          className="min-w-[32px] min-h-[44px] rounded-lg bg-[var(--surface-sunken)] text-xs font-semibold text-[var(--text-2)] hover:text-[var(--text)] flex items-center justify-center"
                        >
                          +
                        </button>
                      </div>

                      <div className="col-span-3 flex items-center justify-center gap-1">
                        <button
                          type="button"
                          onClick={() => handleToggleSetComplete(sIdx)}
                          className={`flex-1 min-h-[44px] rounded-xl text-xs font-semibold flex items-center justify-center gap-1 transition-colors ${
                            set.isCompleted
                              ? 'bg-[var(--ok)] text-[var(--on-ok)]'
                              : 'bg-[var(--surface-sunken)] hover:border-[var(--line-strong)] text-[var(--text-2)] hover:text-[var(--text)] border border-[var(--line)]'
                          }`}
                        >
                          {set.isCompleted ? (
                            <>
                              <CheckCircle2 className="w-4 h-4 stroke-[1.75]" />
                              <span>Done</span>
                            </>
                          ) : (
                            <>
                              <Circle className="w-4 h-4 stroke-[1.75]" />
                              <span>Log</span>
                            </>
                          )}
                        </button>
                        {activeLog.sets.length > 1 && (
                          <button
                            type="button"
                            aria-label={`Remove set ${set.setNumber}`}
                            onClick={() => handleRemoveSet(sIdx)}
                            className="min-h-[44px] min-w-[36px] flex items-center justify-center text-[var(--text-2)] hover:text-[var(--danger)]"
                          >
                            <Trash2 className="w-3.5 h-3.5 stroke-[1.75]" />
                          </button>
                        )}
                      </div>
                    </div>

                    {/* RIR-Based RPE Autoregulation (Helms / Zourdos 2016) */}
                    <div className="flex flex-wrap items-center justify-between gap-2 text-[11px] pt-1.5 border-t border-[var(--line)]">
                      <span className="text-[var(--text-2)] font-medium">
                        RPE ({setGuidance.rirLabel}):
                      </span>
                      <div className="flex items-center gap-1">
                        {[6, 7, 8, 9, 10].map(r => (
                          <button
                            key={r}
                            type="button"
                            onClick={() => handleUpdateSetRpe(sIdx, r)}
                            className={`min-w-[36px] min-h-[36px] rounded-lg text-xs font-semibold font-mono tabular-nums transition-colors ${
                              set.rpe === r
                                ? 'bg-[var(--primary)] text-[var(--on-primary)]'
                                : 'bg-[var(--surface-sunken)] text-[var(--text-2)] hover:text-[var(--text)]'
                            }`}
                          >
                            {r}
                          </button>
                        ))}
                      </div>
                    </div>
                  </div>
                );
              })}
            </div>

            <div className="flex items-center justify-between gap-2 pt-2">
              <button
                type="button"
                onClick={handleAddSet}
                className="min-h-[44px] px-3 py-2 rounded-xl bg-[var(--surface-sunken)] hover:border-[var(--line-strong)] border border-[var(--line)] text-xs font-medium text-[var(--text)] flex items-center gap-1.5"
              >
                <Plus className="w-3.5 h-3.5 stroke-[1.75] text-[var(--ember-text)]" />
                <span>Add Set</span>
              </button>

              <div className="flex items-center gap-2">
                <button
                  type="button"
                  disabled={activeExerciseIndex === 0}
                  onClick={() => setActiveExerciseIndex(activeExerciseIndex - 1)}
                  className="min-h-[44px] px-3 py-2 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-xs font-medium text-[var(--text)] disabled:opacity-30 flex items-center gap-1"
                >
                  <ChevronLeft className="w-3.5 h-3.5 stroke-[1.75]" />
                  <span>Prev</span>
                </button>
                <button
                  type="button"
                  disabled={activeExerciseIndex === exerciseLogs.length - 1}
                  onClick={() => setActiveExerciseIndex(activeExerciseIndex + 1)}
                  className="min-h-[44px] px-4 py-2 rounded-xl bg-[var(--primary)] text-xs font-semibold text-[var(--on-primary)] disabled:opacity-30 flex items-center gap-1"
                >
                  <span>Next Exercise</span>
                  <ChevronRight className="w-3.5 h-3.5 stroke-[1.75]" />
                </button>
              </div>
            </div>
          </div>
        ) : null}

        {/* FINISH WORKOUT CONFIRMATION MODAL */}
        {isFinishing && (
          <div className="fixed inset-0 z-60 flex items-center justify-center p-4 bg-black/75">
            <div className="w-full max-w-md rounded-2xl bg-[var(--surface-raised)] border border-[var(--line)] p-5 flex flex-col gap-4 text-[var(--text)]">
              <div className="text-center space-y-1">
                <div className="w-11 h-11 mx-auto rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] flex items-center justify-center text-[var(--ember-text)]">
                  <Award className="w-6 h-6 stroke-[1.75]" />
                </div>
                <h4 className="text-base font-semibold">Complete Workout Session</h4>
                <p className="text-xs text-[var(--text-2)]">
                  Review your training metrics and save to your session log.
                </p>
              </div>

              <div className="grid grid-cols-3 gap-2 p-3 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-center tabular-nums">
                <div>
                  <div className="text-[10px] text-[var(--text-2)] uppercase font-semibold">Duration</div>
                  <div className="text-sm font-semibold font-mono mt-0.5">
                    {Math.max(1, Math.round(workoutSeconds / 60))}m
                  </div>
                </div>
                <div>
                  <div className="text-[10px] text-[var(--text-2)] uppercase font-semibold">Total Reps</div>
                  <div className="text-sm font-semibold font-mono text-[var(--ok)] mt-0.5">
                    {totalVolumeReps}
                  </div>
                </div>
                <div>
                  <div className="text-[10px] text-[var(--text-2)] uppercase font-semibold">Sets Done</div>
                  <div className="text-sm font-semibold font-mono text-[var(--ember-text)] mt-0.5">
                    {totalCompletedSets}/{totalSets}
                  </div>
                </div>
              </div>

              {/* Overall RPE + Autoregulation Guidance */}
              <div className="space-y-2">
                <div className="flex items-center justify-between text-xs tabular-nums">
                  <span className="font-semibold text-[var(--text-2)]">Session RPE:</span>
                  <span className="font-mono font-semibold text-[var(--ok)]">{overallRpe} / 10 ({activeRpeGuidance.rirLabel})</span>
                </div>
                <div className="grid grid-cols-5 gap-1.5">
                  {[6, 7, 8, 9, 10].map(r => (
                    <button
                      key={r}
                      type="button"
                      onClick={() => setOverallRpe(r)}
                      className={`min-h-[44px] rounded-lg text-xs font-semibold font-mono tabular-nums transition-colors ${
                        overallRpe === r
                          ? 'bg-[var(--primary)] text-[var(--on-primary)]'
                          : 'bg-[var(--surface-sunken)] text-[var(--text-2)] hover:text-[var(--text)] border border-[var(--line)]'
                      }`}
                    >
                      {r}
                    </button>
                  ))}
                </div>
                <p className="text-[11px] text-[var(--text-2)] leading-relaxed">
                  {activeRpeGuidance.guidance}
                </p>
              </div>

              <div className="space-y-1">
                <label className="text-xs font-semibold text-[var(--text-2)]">Workout Notes</label>
                <textarea
                  rows={2}
                  placeholder="How did recovery, technique, or tempo feel?"
                  value={overallNotes}
                  onChange={e => setOverallNotes(e.target.value)}
                  className="w-full p-2.5 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)] placeholder-[var(--text-3)] outline-hidden focus:border-[var(--primary)] resize-none"
                />
              </div>

              <div className="flex items-center justify-end gap-2 pt-2 border-t border-[var(--line)]">
                <button
                  type="button"
                  onClick={() => setIsFinishing(false)}
                  className="min-h-[44px] px-4 py-2 rounded-xl text-xs font-medium text-[var(--text-2)] hover:bg-[var(--surface-sunken)]"
                >
                  Keep Training
                </button>
                <button
                  type="button"
                  onClick={handleFinishWorkout}
                  className="min-h-[44px] px-5 py-2 rounded-xl bg-[var(--primary)] hover:opacity-90 text-[var(--on-primary)] text-xs font-semibold"
                >
                  Log Session
                </button>
              </div>
            </div>
          </div>
        )}

        {/* ADD EXERCISE SELECTOR DRAWER */}
        {isAddExerciseOpen && (
          <div className="fixed inset-0 z-60 flex items-center justify-center p-4 bg-black/75">
            <div className="w-full max-w-md max-h-[85vh] rounded-2xl bg-[var(--surface-raised)] border border-[var(--line)] p-5 flex flex-col">
              <div className="flex items-center justify-between pb-3 border-b border-[var(--line)]">
                <h4 className="text-sm font-semibold">Add Exercise to Active Workout</h4>
                <button
                  type="button"
                  onClick={() => setIsAddExerciseOpen(false)}
                  aria-label="Close add exercise drawer"
                  className="min-h-[44px] min-w-[44px] flex items-center justify-center p-1 text-[var(--text-2)] hover:text-[var(--text)]"
                >
                  <X className="w-4 h-4 stroke-[1.75]" />
                </button>
              </div>

              <div className="py-3">
                <input
                  type="text"
                  placeholder="Search exercise..."
                  value={addSearch}
                  onChange={e => setAddSearch(e.target.value)}
                  className="w-full min-h-[44px] px-3 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)] placeholder-[var(--text-3)] outline-hidden focus:border-[var(--primary)]"
                />
              </div>

              <div className="overflow-y-auto flex-1 space-y-1.5 pr-1 max-h-[50vh]">
                {state.exerciseLibrary
                  .filter(ex =>
                    addSearch.trim()
                      ? ex.name.toLowerCase().includes(addSearch.toLowerCase()) ||
                        ex.primaryMuscle.toLowerCase().includes(addSearch.toLowerCase())
                      : true
                  )
                  .map(ex => (
                    <button
                      type="button"
                      key={ex.id}
                      onClick={() => handleAddExerciseToWorkout(ex)}
                      className="w-full min-h-[44px] p-2.5 rounded-xl bg-[var(--surface-sunken)] hover:border-[var(--line-strong)] border border-[var(--line)] flex items-center justify-between text-left transition-colors"
                    >
                      <div className="flex items-center gap-2.5">
                        <EntityIcon icon={ex.icon} sizeClass="w-7 h-7 rounded object-cover" textClass="text-base" />
                        <div>
                          <div className="text-xs font-semibold text-[var(--text)]">
                            {ex.name}
                          </div>
                          <span className="text-[11px] text-[var(--text-2)]">
                            {ex.primaryMuscle} · {ex.equipment}
                          </span>
                        </div>
                      </div>
                      <span className="text-xs text-[var(--ember-text)] font-semibold">+ Add</span>
                    </button>
                  ))}
              </div>
            </div>
          </div>
        )}
      </div>
    </div>
  );
};
