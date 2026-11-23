import React, { useState, useEffect } from 'react';
import { useApp } from '../../context/AppContext';
import { ShieldAlert, Pause, RotateCcw, HeartHandshake, CheckCircle2, X } from 'lucide-react';
import { soundManager } from '../../utils/soundHaptics';

export const FrictionGateModal: React.FC<{
  isOpen: boolean;
  habitName: string;
  onClose: () => void;
  onOvercome: () => void;
  onProceedAnyway?: () => void;
}> = ({ isOpen, habitName, onClose, onOvercome, onProceedAnyway }) => {
  const { awardXp, showToast } = useApp();
  const [secondsLeft, setSecondsLeft] = useState(30);
  const [isTimerRunning, setIsTimerRunning] = useState(true);
  const [reflectionAnswer, setReflectionAnswer] = useState('');
  const [selectedAlternative, setSelectedAlternative] = useState<string>('Drink a cold glass of water');

  useEffect(() => {
    if (!isOpen) return;
    setSecondsLeft(30);
    setIsTimerRunning(true);
    setReflectionAnswer('');
  }, [isOpen]);

  useEffect(() => {
    if (!isOpen || !isTimerRunning || secondsLeft <= 0) return;
    const interval = setInterval(() => {
      setSecondsLeft(prev => {
        if (prev <= 1) {
          soundManager.playChime('levelUp');
          return 0;
        }
        return prev - 1;
      });
    }, 1000);
    return () => clearInterval(interval);
  }, [isOpen, isTimerRunning, secondsLeft]);

  if (!isOpen) return null;

  const alternatives = [
    'Drink a cold glass of water',
    'Do 10 slow pushups or squats',
    '3 deep cycles of Box Breathing',
    'Step outside for 2 minutes of fresh air',
    'Write the urge down and close the screen'
  ];

  const handleOvercome = () => {
    soundManager.playChime('levelUp');
    awardXp(30);
    showToast('🛡️ Friction Gate passed! Impulse broken (+30 XP)');
    onOvercome();
    onClose();
  };

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/70 animate-fade-in">
      <div className="w-full max-w-md rounded-3xl bg-[var(--surface-raised)] border border-[var(--warn)] p-5 shadow-2xl flex flex-col gap-4 text-[var(--text)] animate-scale-up">
        {/* Header */}
        <div className="flex items-center justify-between pb-3 border-b border-[var(--line)]">
          <div className="flex items-center gap-2.5">
            <div className="w-10 h-10 rounded-2xl bg-[var(--surface-sunken)] text-[var(--warn)] border border-[var(--line)] flex items-center justify-center text-xl shrink-0">
              🛑
            </div>
            <div>
              <h3 className="text-sm font-black text-[var(--text)] uppercase tracking-wider">
                Friction Gate Active
              </h3>
              <p className="text-[11px] text-[var(--warn)] font-medium">
                Mandatory 30-Second Autopilot Interrupter
              </p>
            </div>
          </div>
          <button
            onClick={onClose}
            aria-label="Close friction gate"
            className="min-h-[44px] min-w-[44px] rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-[var(--text-muted)] hover:text-[var(--text)] flex items-center justify-center"
          >
            <X className="w-4 h-4" />
          </button>
        </div>

        {/* 30-Second Pause Dial */}
        <div className="flex flex-col items-center justify-center p-4 rounded-2xl bg-[var(--surface-sunken)] border border-[var(--line)]">
          <div className="relative w-24 h-24 flex items-center justify-center">
            {/* Circular progress bar */}
            <svg className="w-full h-full -rotate-90">
              <circle
                cx="48"
                cy="48"
                r="40"
                stroke="var(--line)"
                strokeWidth="6"
                fill="none"
              />
              <circle
                cx="48"
                cy="48"
                r="40"
                stroke="var(--warn)"
                className="transition-all duration-1000"
                strokeWidth="6"
                strokeDasharray={251.2}
                strokeDashoffset={251.2 * (secondsLeft / 30)}
                strokeLinecap="round"
                fill="none"
              />
            </svg>
            <div className="absolute flex flex-col items-center">
              <span className="text-2xl font-black font-mono tabular-nums text-[var(--text)]">
                {secondsLeft}s
              </span>
              <span className="text-[9px] font-bold text-[var(--text-muted)] uppercase">Pause</span>
            </div>
          </div>

          <div className="text-center mt-2">
            <span className="text-xs font-bold text-[var(--text-muted)]">
              Target Cue: <span className="text-[var(--danger)] font-black">{habitName}</span>
            </span>
            <p className="text-[11px] text-[var(--text-muted)] mt-0.5 max-w-xs">
              Take 3 slow breaths before reacting. The dopamine spike decays after 30–60 seconds.
            </p>
          </div>
        </div>

        {/* Reflection & Replacement Choice */}
        <div className="space-y-2">
          <label className="text-[11px] font-bold text-[var(--text-muted)] uppercase tracking-wider block">
            Select Immediate Positive Replacement:
          </label>
          <div className="space-y-1.5">
            {alternatives.map((alt, idx) => (
              <button
                key={idx}
                type="button"
                onClick={() => setSelectedAlternative(alt)}
                className={`w-full min-h-[44px] p-2.5 px-3 rounded-xl border text-left text-xs font-medium transition-all ${
                  selectedAlternative === alt
                    ? 'bg-[var(--accent)] text-[var(--text-inverse)] border-[var(--accent)] shadow-xs'
                    : 'bg-[var(--surface-sunken)] border-[var(--line)] text-[var(--text-muted)] hover:text-[var(--text)]'
                }`}
              >
                {alt}
              </button>
            ))}
          </div>
        </div>

        {/* Action Buttons */}
        <div className="flex items-center justify-between gap-2 pt-2 border-t border-[var(--line)]">
          {secondsLeft === 0 ? (
            <button
              onClick={handleOvercome}
              className="w-full min-h-[44px] py-3 px-4 rounded-2xl bg-[var(--accent)] hover:bg-[var(--accent-hover)] text-[var(--text-inverse)] text-xs font-black shadow-xs transition-all flex items-center justify-center gap-2"
            >
              <CheckCircle2 className="w-4 h-4" />
              <span>I Overcame the Impulse! (+30 XP)</span>
            </button>
          ) : (
            <div className="w-full text-center py-2 text-xs font-bold font-mono tabular-nums text-[var(--warn)]">
              ⏳ Pause for {secondsLeft}s to break automatic reflex...
            </div>
          )}
        </div>
      </div>
    </div>
  );
};
