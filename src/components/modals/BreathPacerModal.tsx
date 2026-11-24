import React, { useState, useEffect } from 'react';
import { X, Play, Pause, RotateCcw, Wind } from 'lucide-react';
import { soundManager } from '../../utils/soundHaptics';
import {
  BREATH_PROTOCOLS,
  BreathTechniqueId,
  createInitialBreathState,
  getBreathProtocol,
  tickBreathState,
} from '../../utils/breathProtocols';

interface BreathPacerModalProps {
  isOpen: boolean;
  onClose: () => void;
  onComplete?: (xp: number) => void;
  initialTechnique?: BreathTechniqueId;
}

const TECHNIQUE_ORDER: BreathTechniqueId[] = ['sigh', 'resonance', 'box', '478'];

export const BreathPacerModal: React.FC<BreathPacerModalProps> = ({
  isOpen,
  onClose,
  onComplete,
  initialTechnique = 'sigh',
}) => {
  const [technique, setTechnique] = useState<BreathTechniqueId>(initialTechnique);
  const [breathState, setBreathState] = useState(() => createInitialBreathState(initialTechnique));
  const [isPlaying, setIsPlaying] = useState<boolean>(true);

  const protocol = getBreathProtocol(technique);

  useEffect(() => {
    if (!isOpen) return;
    setTechnique(initialTechnique);
    setBreathState(createInitialBreathState(initialTechnique));
    setIsPlaying(true);
  }, [isOpen, initialTechnique]);

  useEffect(() => {
    if (!isOpen || !isPlaying) return;

    const interval = setInterval(() => {
      setBreathState(prev => {
        const { nextState, phaseChanged, cycleCompleted } = tickBreathState(prev, technique);
        if (cycleCompleted) {
          soundManager.playChime('step');
        } else if (phaseChanged) {
          soundManager.playChime('click');
        }
        return nextState;
      });
    }, 1000);

    return () => clearInterval(interval);
  }, [isOpen, isPlaying, technique]);

  if (!isOpen) return null;

  const handleSelectTechnique = (id: BreathTechniqueId) => {
    soundManager.playChime('click');
    setTechnique(id);
    setBreathState(createInitialBreathState(id));
  };

  const handleFinish = () => {
    onComplete?.(20);
    soundManager.playChime('success');
    onClose();
  };

  const ringSizeClass =
    breathState.phase === 'Inhale'
      ? 'w-40 h-40 border-[var(--ok)] bg-[var(--ok)]/10'
      : breathState.phase === 'Top-up Inhale'
      ? 'w-44 h-44 border-[var(--ember)] bg-[var(--ember-soft)]'
      : breathState.phase === 'Hold' || breathState.phase === 'Pause'
      ? 'w-36 h-36 border-[var(--ember)] bg-[var(--surface-raised)]'
      : 'w-28 h-28 border-[var(--line-strong)] bg-[var(--surface-raised)]';

  return (
    <div
      role="dialog"
      aria-modal="true"
      aria-label="Somatic Breath Pacer"
      className="fixed inset-0 z-50 bg-black/55 flex items-center justify-center p-4"
    >
      <div className="w-full max-w-md rounded-xl bg-[var(--surface-raised)] border border-[var(--line)] p-5 sm:p-6 flex flex-col gap-4 max-h-[92vh] overflow-y-auto">
        <div className="flex items-start justify-between gap-2">
          <div>
            <h3 className="text-lg font-semibold text-[var(--text)] flex items-center gap-2">
              <Wind className="w-5 h-5 text-[var(--ok)] shrink-0 stroke-[1.75]" />
              <span>Somatic Breath Pacer</span>
            </h3>
            <p className="text-xs text-[var(--text-2)] mt-0.5">
              Evidence-based autonomic down-regulation &amp; HRV pacing
            </p>
          </div>
          <button
            type="button"
            onClick={onClose}
            aria-label="Close breath pacer"
            className="min-w-[44px] min-h-[44px] rounded-xl text-[var(--text-2)] hover:text-[var(--text)] hover:bg-[var(--surface-sunken)] flex items-center justify-center shrink-0"
          >
            <X className="w-5 h-5 stroke-[1.75]" />
          </button>
        </div>

        {/* Technique Selector */}
        <div className="grid grid-cols-2 gap-2" role="group" aria-label="Breathing protocol">
          {TECHNIQUE_ORDER.map(id => {
            const p = BREATH_PROTOCOLS[id];
            const active = technique === id;
            return (
              <button
                key={id}
                type="button"
                aria-pressed={active}
                onClick={() => handleSelectTechnique(id)}
                className={`min-h-[44px] py-2 px-3 rounded-lg text-xs font-medium border transition-colors text-left ${
                  active
                    ? 'bg-[var(--primary)] border-[var(--primary)] text-[var(--on-primary)] font-semibold'
                    : 'bg-[var(--surface-sunken)] border-[var(--line)] text-[var(--text-2)] hover:text-[var(--text)] hover:border-[var(--line-strong)]'
                }`}
              >
                {p.shortLabel}
              </button>
            );
          })}
        </div>

        {/* Scientific Rationale */}
        <div className="p-3 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] flex flex-col gap-1">
          <div className="flex items-center justify-between gap-2 flex-wrap">
            <span className="text-xs font-semibold text-[var(--text)]">{protocol.label}</span>
            <span className="text-[11px] font-mono text-[var(--ember-text)] tabular-nums">
              {protocol.timingLabel}
            </span>
          </div>
          <p className="text-[11px] text-[var(--text-2)] leading-relaxed">
            {protocol.summary}
          </p>
          <span className="text-[10px] text-[var(--text-3)]">
            Ref: {protocol.citation}
          </span>
        </div>

        {/* Breath Visualizer */}
        <div className="h-52 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] flex flex-col items-center justify-center relative overflow-hidden">
          <div
            className={`rounded-full border-4 flex flex-col items-center justify-center transition-all duration-700 ${ringSizeClass}`}
          >
            <span className="text-[11px] font-semibold uppercase tracking-wider text-[var(--text)] text-center px-2">
              {breathState.phase}
            </span>
            <span className="text-3xl font-semibold font-mono text-[var(--ember-text)] tabular-nums">
              {breathState.secondsRemaining}
            </span>
          </div>

          <div className="absolute bottom-3 text-xs font-medium text-[var(--text-2)] tabular-nums">
            Cycles completed:{' '}
            <span className="text-[var(--text)] font-semibold">{breathState.cyclesCompleted}</span>
          </div>
        </div>

        {/* Controls */}
        <div className="flex items-center gap-3">
          <button
            type="button"
            onClick={() => setIsPlaying(!isPlaying)}
            className="flex-1 min-h-[44px] py-2.5 px-4 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-[var(--text)] font-semibold text-sm flex items-center justify-center gap-2 hover:border-[var(--line-strong)]"
          >
            {isPlaying ? (
              <Pause className="w-4 h-4 text-[var(--ember-text)] stroke-[1.75]" />
            ) : (
              <Play className="w-4 h-4 text-[var(--ok)] stroke-[1.75]" />
            )}
            <span>{isPlaying ? 'Pause' : 'Resume'}</span>
          </button>
          <button
            type="button"
            onClick={() => setBreathState(createInitialBreathState(technique))}
            aria-label="Reset breath session"
            className="min-w-[44px] min-h-[44px] p-3 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-[var(--text-2)] hover:text-[var(--text)] flex items-center justify-center"
            title="Reset"
          >
            <RotateCcw className="w-4 h-4 stroke-[1.75]" />
          </button>
        </div>

        <button
          type="button"
          onClick={handleFinish}
          className="w-full min-h-[44px] py-3 rounded-xl bg-[var(--primary)] text-[var(--on-primary)] font-semibold text-sm hover:opacity-90 transition-opacity tabular-nums"
        >
          Complete Session (+20 XP, +2 Coins)
        </button>
      </div>
    </div>
  );
};
