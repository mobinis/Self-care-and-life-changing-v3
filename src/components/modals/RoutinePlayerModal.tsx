import React, { useState, useEffect } from 'react';
import { X, Play, Pause, SkipForward, CheckCircle2, Clock } from 'lucide-react';
import { RoutineFlow } from '../../types';
import { soundManager } from '../../utils/soundHaptics';

interface RoutinePlayerModalProps {
  routine: RoutineFlow;
  isOpen: boolean;
  onClose: () => void;
  onComplete: (routineId: string, habitIdsToMark: string[]) => void;
}

export const RoutinePlayerModal: React.FC<RoutinePlayerModalProps> = ({
  routine,
  isOpen,
  onClose,
  onComplete
}) => {
  const [currentStepIdx, setCurrentStepIdx] = useState<number>(0);
  const [secondsRemaining, setSecondsRemaining] = useState<number>(
    routine?.steps?.[0]?.durationSeconds || 120
  );
  const [isPlaying, setIsPlaying] = useState<boolean>(true);
  const [completedSteps, setCompletedSteps] = useState<Set<number>>(new Set());

  const currentStep = routine?.steps?.[currentStepIdx];
  const isLastStep = routine?.steps ? currentStepIdx === routine.steps.length - 1 : false;

  useEffect(() => {
    if (!currentStep) return;
    setSecondsRemaining(currentStep.durationSeconds);
  }, [currentStepIdx, currentStep]);

  useEffect(() => {
    if (!isPlaying) return;

    const timer = setInterval(() => {
      setSecondsRemaining(prev => {
        if (prev <= 1) {
          soundManager.playChime('step');
          handleNextStep();
          return 0;
        }
        return prev - 1;
      });
    }, 1000);

    return () => clearInterval(timer);
  }, [isPlaying, currentStepIdx]);

  const handleNextStep = () => {
    setCompletedSteps(prev => new Set(prev).add(currentStepIdx));

    if (isLastStep) {
      const habitIds = routine.steps.map(s => s.linkedHabitId).filter(Boolean) as string[];
      onComplete(routine.id, habitIds);
      soundManager.playChime('levelUp');
      onClose();
    } else {
      setCurrentStepIdx(idx => idx + 1);
      soundManager.playChime('step');
    }
  };

  const formatTime = (secs: number) => {
    const m = Math.floor(secs / 60);
    const s = secs % 60;
    return `${m}:${s < 10 ? '0' : ''}${s}`;
  };

  if (!isOpen || !routine) return null;

  return (
    <div className="fixed inset-0 z-50 bg-black/75 flex items-center justify-center p-4">
      <div className="w-full max-w-lg rounded-2xl bg-[var(--surface-raised)] border border-[var(--line)] p-6 flex flex-col gap-5 text-[var(--text)]">
        {/* Header */}
        <div className="flex items-center justify-between">
          <div className="flex items-center gap-2.5">
            {routine.icon && <span className="text-xl">{routine.icon}</span>}
            <div>
              <h3 className="text-base font-medium text-[var(--text)]">
                {routine.name}
              </h3>
              <p className="text-xs text-[var(--text-2)] tabular-nums">
                Step {currentStepIdx + 1} of {routine.steps.length}
              </p>
            </div>
          </div>
          <button
            type="button"
            onClick={onClose}
            aria-label="Close routine player"
            className="min-h-[44px] min-w-[44px] flex items-center justify-center rounded-xl text-[var(--text-2)] hover:text-[var(--text)] hover:bg-[var(--surface-sunken)]"
          >
            <X className="w-5 h-5" />
          </button>
        </div>

        {/* Step Progress indicators */}
        <div className="flex gap-1.5">
          {routine.steps.map((s, idx) => (
            <div
              key={s.id}
              className={`flex-1 h-1.5 rounded-full transition-colors ${
                completedSteps.has(idx)
                  ? 'bg-[var(--ok)]'
                  : idx === currentStepIdx
                  ? 'bg-[var(--ember)]'
                  : 'bg-[var(--surface-sunken)]'
              }`}
            />
          ))}
        </div>

        {/* Current Active Step Card */}
        <div className="rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] p-6 flex flex-col items-center justify-center text-center gap-4">
          <div className="w-12 h-12 rounded-xl bg-[var(--surface)] border border-[var(--line)] text-[var(--ember)] flex items-center justify-center text-2xl">
            {currentStep?.icon ? <span>{currentStep.icon}</span> : <Clock className="w-6 h-6" />}
          </div>

          <div>
            <h4 className="text-lg font-medium text-[var(--text)]">
              {currentStep?.name}
            </h4>
            <p className="text-xs text-[var(--text-2)] mt-1 max-w-sm">
              {currentStep?.guidanceNote}
            </p>
          </div>

          <div className="text-4xl font-medium font-mono tabular-nums tracking-wider text-[var(--ember)]">
            {formatTime(secondsRemaining)}
          </div>
        </div>

        {/* Step list summary */}
        <div className="flex flex-col gap-1.5 max-h-36 overflow-y-auto pr-1">
          {routine.steps.map((step, idx) => (
            <div
              key={step.id}
              className={`flex items-center justify-between p-2.5 rounded-xl text-xs border ${
                idx === currentStepIdx
                  ? 'bg-[var(--ember-soft)] border-[var(--ember)] text-[var(--text)]'
                  : completedSteps.has(idx)
                  ? 'bg-[var(--surface)] border-[var(--line)] text-[var(--text-2)] line-through'
                  : 'bg-[var(--surface-sunken)] border-transparent text-[var(--text-2)]'
              }`}
            >
              <div className="flex items-center gap-2">
                {step.icon && <span>{step.icon}</span>}
                <span className="font-medium">{step.name}</span>
              </div>
              <span className="font-mono tabular-nums text-xs text-[var(--text-2)]">
                {Math.floor(step.durationSeconds / 60)}m
              </span>
            </div>
          ))}
        </div>

        {/* Controls */}
        <div className="flex items-center gap-3">
          <button
            type="button"
            onClick={() => setIsPlaying(!isPlaying)}
            className="min-h-[44px] flex-1 py-2.5 px-4 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-[var(--text)] font-medium text-sm flex items-center justify-center gap-2 hover:border-[var(--line-strong)]"
          >
            {isPlaying ? <Pause className="w-4 h-4 text-[var(--ember)]" /> : <Play className="w-4 h-4 text-[var(--ok)]" />}
            <span>{isPlaying ? 'Pause' : 'Resume'}</span>
          </button>
          <button
            type="button"
            onClick={handleNextStep}
            className="min-h-[44px] py-2.5 px-5 rounded-xl bg-[var(--primary)] text-[var(--on-primary)] font-medium text-sm flex items-center justify-center gap-2 hover:opacity-90"
          >
            {isLastStep ? <CheckCircle2 className="w-4 h-4" /> : <SkipForward className="w-4 h-4" />}
            <span>{isLastStep ? 'Complete' : 'Next Step'}</span>
          </button>
        </div>
      </div>
    </div>
  );
};
