import React, { useEffect, useState } from 'react';
import { Check, Dumbbell, Pause, Play, Plus, RotateCcw, Timer, Trophy, X } from 'lucide-react';
import { countCompletedWorkoutSets } from '../engines/actionValidationEngine';
import { parseSafeNumberInput } from '../engines/stateSanitizer';
import { useAppStore } from '../store/AppStore';
import type { WorkoutExerciseLog, WorkoutRoutineTemplate } from '../types';
import { useDialogEscape } from './useDialogA11y';

export const WorkoutPlayerModal: React.FC<{
  open: boolean;
  initialRoutine?: WorkoutRoutineTemplate;
  onClose: () => void;
}> = ({ open, initialRoutine, onClose }) => {
  const { state, completeWorkoutSession } = useAppStore();
  const [routineName, setRoutineName] = useState(
    initialRoutine?.name ?? 'Custom Calisthenics Session'
  );
  const [exerciseLogs, setExerciseLogs] = useState<WorkoutExerciseLog[]>([]);
  const [overallRpe, setOverallRpe] = useState(7);
  const [notes, setNotes] = useState('');
  const [elapsedSec, setElapsedSec] = useState(0);
  const [restSec, setRestSec] = useState(0);
  const [restRunning, setRestRunning] = useState(false);
  const [completionResult, setCompletionResult] = useState<{
    prs: string[];
    summary: string;
  } | null>(null);
  const [workoutError, setWorkoutError] = useState<string | null>(null);

  useEffect(() => {
    if (!open) return;
    setCompletionResult(null);
    setWorkoutError(null);
    setElapsedSec(0);
    setRestSec(0);
    setRestRunning(false);
    setNotes('');
    const sourceExercises = initialRoutine
      ? initialRoutine.exercises
          .map((re): WorkoutExerciseLog | null => {
            const ex = state.calisthenicsExercises.find((c) => c.id === re.exerciseId);
            if (!ex) return null;
            return {
              exerciseId: ex.id,
              exerciseName: ex.name,
              pattern: ex.pattern,
              sets: Array.from({ length: re.sets }, (_, i) => ({
                setNumber: i + 1,
                reps: re.targetReps,
                weightKg: re.targetWeightKg ?? ex.defaultWeightKg ?? 0,
                rpe: 7,
                isCompleted: false,
              })),
            };
          })
          .filter((x): x is WorkoutExerciseLog => x !== null)
      : state.calisthenicsExercises.slice(0, 3).map((ex) => ({
          exerciseId: ex.id,
          exerciseName: ex.name,
          pattern: ex.pattern,
          sets: Array.from({ length: ex.defaultSets }, (_, i) => ({
            setNumber: i + 1,
            reps: ex.defaultReps,
            weightKg: ex.defaultWeightKg ?? 0,
            rpe: 7,
            isCompleted: false,
          })),
        }));

    setRoutineName(initialRoutine?.name ?? 'Full Body Strength Check');
    setExerciseLogs(sourceExercises);
  }, [open, initialRoutine, state.calisthenicsExercises]);

  useEffect(() => {
    if (!open || completionResult) return;
    const id = setInterval(() => {
      setElapsedSec((s) => s + 1);
      setRestSec((r) => (restRunning && r > 0 ? r - 1 : r));
    }, 1000);
    return () => clearInterval(id);
  }, [open, restRunning, completionResult]);

  useEffect(() => {
    if (restRunning && restSec === 0) setRestRunning(false);
  }, [restRunning, restSec]);

  useDialogEscape(open, onClose);

  if (!open) return null;

  const toggleSetDone = (exIdx: number, setIdx: number) => {
    const targetEx = exerciseLogs[exIdx];
    const targetSet = targetEx?.sets[setIdx];
    const willBeDone = Boolean(targetSet && !targetSet.isCompleted);
    setExerciseLogs((prev) =>
      prev.map((ex, ei) =>
        ei !== exIdx
          ? ex
          : {
              ...ex,
              sets: ex.sets.map((st, si) => (si === setIdx ? { ...st, isCompleted: !st.isCompleted } : st)),
            }
      )
    );
    if (willBeDone) {
      setWorkoutError(null);
    }
    if (willBeDone && targetEx) {
      const defRest =
        state.calisthenicsExercises.find((c) => c.id === targetEx.exerciseId)?.defaultRestSeconds ?? 90;
      setRestSec(defRest);
      setRestRunning(true);
    }
  };

  const updateSetField = (
    exIdx: number,
    setIdx: number,
    field: 'reps' | 'weightKg',
    rawVal: string
  ) => {
    const safeVal = parseSafeNumberInput(rawVal, 0, 0, 1000);
    setExerciseLogs((prev) =>
      prev.map((ex, ei) =>
        ei !== exIdx
          ? ex
          : {
              ...ex,
              sets: ex.sets.map((st, si) => (si === setIdx ? { ...st, [field]: safeVal } : st)),
            }
      )
    );
  };

  const addSetToExercise = (exIdx: number) => {
    setExerciseLogs((prev) =>
      prev.map((ex, ei) => {
        if (ei !== exIdx) return ex;
        const last = ex.sets[ex.sets.length - 1] ?? { reps: 8, weightKg: 0 };
        return {
          ...ex,
          sets: [
            ...ex.sets,
            {
              setNumber: ex.sets.length + 1,
              reps: last.reps,
              weightKg: last.weightKg,
              rpe: 7,
              isCompleted: false,
            },
          ],
        };
      })
    );
  };

  const totalCompletedSets = countCompletedWorkoutSets(exerciseLogs);

  const finishWorkout = () => {
    if (totalCompletedSets === 0) {
      setWorkoutError('Log at least 1 set with > 0 reps before saving this workout.');
      return;
    }
    setWorkoutError(null);
    const res = completeWorkoutSession({
      routineName,
      routineId: initialRoutine?.id,
      durationMinutes: Math.max(5, Math.round(elapsedSec / 60)),
      overallRpe,
      exercises: exerciseLogs,
      notes,
    });
    if (!res.saved) {
      setWorkoutError(res.summary);
      return;
    }
    setCompletionResult(res);
  };

  return (
    <div
      role="dialog"
      aria-modal="true"
      aria-label={routineName}
      onClick={(e) => {
        if (e.target === e.currentTarget) onClose();
      }}
      className="fixed inset-0 z-50 flex items-center justify-center bg-black/60 p-3 sm:p-4"
    >
      <div className="cairn-card max-h-[90vh] w-full max-w-[660px] space-y-3.5 overflow-y-auto bg-[var(--surface-raised)]">
        {/* Header */}
        <div className="flex items-start justify-between gap-2 border-b border-[var(--line)] pb-3">
          <div className="flex items-center gap-2.5">
            <div className="flex h-10 w-10 items-center justify-center rounded-[var(--radius-ctrl)] bg-[var(--ember-soft)] text-[var(--ember-text)]">
              <Dumbbell className="h-5 w-5" />
            </div>
            <div>
              <h3 className="font-display text-base font-bold text-[var(--text)]">{routineName}</h3>
              <p className="font-mono-num text-xs text-[var(--text-2)]">
                Elapsed {Math.floor(elapsedSec / 60)}:{String(elapsedSec % 60).padStart(2, '0')} ·{' '}
                {totalCompletedSets} sets completed
              </p>
            </div>
          </div>
          <button
            type="button"
            onClick={onClose}
            aria-label="Close workout player"
            className="flex h-10 w-10 items-center justify-center rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)]"
          >
            <X className="h-4 w-4" />
          </button>
        </div>

        {completionResult ? (
          <div className="space-y-3 py-4 text-center">
            <Trophy className="mx-auto h-10 w-10 text-[var(--ember)]" />
            <h4 className="font-display text-lg font-bold text-[var(--text)]">Session Saved</h4>
            <p className="text-xs text-[var(--text-2)]">{completionResult.summary}</p>
            {completionResult.prs.length > 0 && (
              <div className="cairn-sunken mx-auto max-w-md space-y-1 p-3 text-left text-xs">
                <p className="font-semibold text-[var(--ok)]">New Personal Bests</p>
                {completionResult.prs.map((pr) => (
                  <p key={pr} className="font-mono-num text-[var(--text)]">
                    • {pr}
                  </p>
                ))}
              </div>
            )}
            <button
              type="button"
              onClick={onClose}
              className="min-h-[42px] rounded-[var(--radius-ctrl)] bg-[var(--primary)] px-6 text-xs font-semibold text-[var(--on-primary)]"
            >
              Return to Calisthenics Hub
            </button>
          </div>
        ) : (
          <>
            {/* Live Rest Timer Bar */}
            <div className="cairn-sunken flex flex-wrap items-center justify-between gap-2 px-3 py-2.5">
              <div className="flex items-center gap-2">
                <Timer className="h-4 w-4 text-[var(--ember-text)]" />
                <span className="text-xs font-semibold text-[var(--text)]">Rest Timer</span>
                <span className="font-mono-num text-sm font-bold text-[var(--ember-text)]">
                  {Math.floor(restSec / 60)}:{String(restSec % 60).padStart(2, '0')}
                </span>
              </div>
              <div className="flex items-center gap-1.5">
                <button
                  type="button"
                  onClick={() => {
                    if (restSec === 0) setRestSec(90);
                    setRestRunning((r) => !r);
                  }}
                  className="flex min-h-[32px] items-center gap-1 rounded-[var(--radius-ctrl)] bg-[var(--primary)] px-2.5 text-xs font-semibold text-[var(--on-primary)]"
                >
                  {restRunning ? <Pause className="h-3 w-3" /> : <Play className="h-3 w-3" />}
                  {restRunning ? 'Pause' : 'Start 90s'}
                </button>
                <button
                  type="button"
                  onClick={() => setRestSec((s) => s + 30)}
                  className="min-h-[32px] rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface)] px-2 font-mono-num text-xs font-semibold"
                >
                  +30s
                </button>
                <button
                  type="button"
                  onClick={() => {
                    setRestRunning(false);
                    setRestSec(0);
                  }}
                  aria-label="Reset rest timer"
                  className="flex h-[32px] w-[32px] items-center justify-center rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface)]"
                >
                  <RotateCcw className="h-3.5 w-3.5" />
                </button>
              </div>
            </div>

            {/* Exercise Set Tables */}
            <div className="space-y-3">
              {exerciseLogs.map((ex, exIdx) => (
                <section key={`${ex.exerciseId}_${exIdx}`} className="cairn-sunken space-y-2 p-3">
                  <div className="flex items-center justify-between gap-2">
                    <div>
                      <p className="text-[11px] font-semibold uppercase text-[var(--ember-text)]">
                        {ex.pattern}
                      </p>
                      <h4 className="text-sm font-semibold text-[var(--text)]">{ex.exerciseName}</h4>
                    </div>
                    <button
                      type="button"
                      onClick={() => addSetToExercise(exIdx)}
                      className="flex min-h-[30px] items-center gap-1 rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface)] px-2 text-[11px] font-semibold"
                    >
                      <Plus className="h-3 w-3" /> Add Set
                    </button>
                  </div>

                  <div className="space-y-1.5">
                    {ex.sets.map((st, setIdx) => (
                      <div
                        key={st.setNumber}
                        className={`grid grid-cols-[44px_1fr_1fr_72px] items-center gap-2 rounded-[var(--radius-ctrl)] border px-2.5 py-1.5 text-xs ${
                          st.isCompleted
                            ? 'border-[var(--ok)]/40 bg-[var(--ok-soft)]'
                            : 'border-[var(--line)] bg-[var(--surface)]'
                        }`}
                      >
                        <span className="font-mono-num font-bold text-[var(--text-2)]">
                          S{st.setNumber}
                        </span>
                        <label className="flex items-center gap-1">
                          <input
                            type="number"
                            min={0}
                            value={st.reps}
                            onChange={(e) => updateSetField(exIdx, setIdx, 'reps', e.target.value)}
                            aria-label={`${ex.exerciseName} set ${st.setNumber} reps`}
                            className="min-h-[30px] w-full rounded border border-[var(--line)] bg-[var(--surface-sunken)] px-2 font-mono-num text-xs"
                          />
                          <span className="text-[11px] text-[var(--text-3)]">reps</span>
                        </label>
                        <label className="flex items-center gap-1">
                          <input
                            type="number"
                            min={0}
                            value={st.weightKg}
                            onChange={(e) => updateSetField(exIdx, setIdx, 'weightKg', e.target.value)}
                            aria-label={`${ex.exerciseName} set ${st.setNumber} kg`}
                            className="min-h-[30px] w-full rounded border border-[var(--line)] bg-[var(--surface-sunken)] px-2 font-mono-num text-xs"
                          />
                          <span className="text-[11px] text-[var(--text-3)]">kg</span>
                        </label>
                        <button
                          type="button"
                          onClick={() => toggleSetDone(exIdx, setIdx)}
                          className={`flex min-h-[32px] items-center justify-center gap-1 rounded-[var(--radius-ctrl)] text-xs font-semibold ${
                            st.isCompleted
                              ? 'bg-[var(--ok)] text-white'
                              : 'border border-[var(--line-strong)] bg-[var(--surface-sunken)] text-[var(--text)]'
                          }`}
                        >
                          <Check className="h-3.5 w-3.5" />
                          {st.isCompleted ? 'Done' : 'Log'}
                        </button>
                      </div>
                    ))}
                  </div>
                </section>
              ))}
            </div>

            {/* Session Effort (RPE) + Notes */}
            <div className="grid grid-cols-1 gap-2 sm:grid-cols-3">
              <label className="cairn-sunken space-y-1 p-2.5 text-xs">
                <span className="font-semibold text-[var(--text-2)]">Session RPE: {overallRpe}/10</span>
                <input
                  type="range"
                  min={4}
                  max={10}
                  value={overallRpe}
                  onChange={(e) => setOverallRpe(Number(e.target.value))}
                  className="w-full accent-[var(--ember)]"
                />
              </label>
              <input
                type="text"
                value={notes}
                onChange={(e) => setNotes(e.target.value)}
                placeholder="Form quality, joint comfort, progression notes..."
                className="sm:col-span-2 min-h-[42px] rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-3 text-xs"
              />
            </div>

            {workoutError && (
              <p
                role="alert"
                className="rounded-[var(--radius-ctrl)] border border-[var(--danger)]/40 bg-[var(--danger-soft)] px-3 py-2 text-xs font-medium text-[var(--danger)]"
              >
                {workoutError}
              </p>
            )}

            <button
              type="button"
              onClick={finishWorkout}
              aria-disabled={totalCompletedSets === 0}
              className={`flex min-h-[44px] w-full items-center justify-center gap-2 rounded-[var(--radius-ctrl)] text-sm font-semibold ${
                totalCompletedSets === 0
                  ? 'border border-[var(--line-strong)] bg-[var(--surface-sunken)] text-[var(--text-2)]'
                  : 'bg-[var(--ember)] text-[var(--on-ember)]'
              }`}
            >
              <Check className="h-4 w-4" />
              Complete Workout ({totalCompletedSets} sets)
            </button>
          </>
        )}
      </div>
    </div>
  );
};
