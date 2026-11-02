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
    <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/85 backdrop-blur-xs animate-fade-in">
      <div className="w-full max-w-md rounded-3xl bg-[#1B211E] border-2 border-[#E5A93C] p-5 shadow-2xl flex flex-col gap-4 light:bg-white light:border-[#E5A93C] animate-scale-up">
        {/* Header */}
        <div className="flex items-center justify-between pb-3 border-b border-[#384A41]/60 light:border-[#E5E3DA]">
          <div className="flex items-center gap-2.5">
            <div className="w-10 h-10 rounded-2xl bg-[#E5A93C]/20 text-[#E5A93C] flex items-center justify-center text-xl shrink-0 animate-pulse">
              🛑
            </div>
            <div>
              <h3 className="text-sm font-black text-[#F4F7F4] light:text-[#1C221E] uppercase tracking-wider">
                Friction Gate Active
              </h3>
              <p className="text-[11px] text-amber-300/90 font-medium">
                Mandatory 30-Second Autopilot Interrupter
              </p>
            </div>
          </div>
          <button
            onClick={onClose}
            className="w-8 h-8 rounded-full bg-[#242D29] border border-[#384A41] text-[#859A90] hover:text-[#F4F7F4] flex items-center justify-center"
          >
            <X className="w-4 h-4" />
          </button>
        </div>

        {/* 30-Second Pause Dial */}
        <div className="flex flex-col items-center justify-center p-4 rounded-2xl bg-[#141816] border border-[#2B3530]">
          <div className="relative w-24 h-24 flex items-center justify-center">
            {/* Circular progress bar */}
            <svg className="w-full h-full -rotate-90">
              <circle
                cx="48"
                cy="48"
                r="40"
                className="stroke-[#2B3530]"
                strokeWidth="6"
                fill="none"
              />
              <circle
                cx="48"
                cy="48"
                r="40"
                className="stroke-[#E5A93C] transition-all duration-1000"
                strokeWidth="6"
                strokeDasharray={251.2}
                strokeDashoffset={251.2 * (secondsLeft / 30)}
                strokeLinecap="round"
                fill="none"
              />
            </svg>
            <div className="absolute flex flex-col items-center">
              <span className="text-2xl font-black font-mono text-[#F4F7F4] light:text-[#1C221E]">
                {secondsLeft}s
              </span>
              <span className="text-[9px] font-bold text-[#859A90] uppercase">Pause</span>
            </div>
          </div>

          <div className="text-center mt-2">
            <span className="text-xs font-bold text-slate-300">
              Target Cue: <span className="text-rose-400 font-black">{habitName}</span>
            </span>
            <p className="text-[11px] text-[#859A90] mt-0.5 max-w-xs">
              Take 3 slow breaths before reacting. The dopamine spike decays after 30–60 seconds.
            </p>
          </div>
        </div>

        {/* Reflection & Replacement Choice */}
        <div className="space-y-2">
          <label className="text-[11px] font-bold text-[#859A90] uppercase tracking-wider block">
            Select Immediate Positive Replacement:
          </label>
          <div className="space-y-1.5">
            {alternatives.map((alt, idx) => (
              <button
                key={idx}
                type="button"
                onClick={() => setSelectedAlternative(alt)}
                className={`w-full p-2.5 rounded-xl border text-left text-xs font-medium transition-all ${
                  selectedAlternative === alt
                    ? 'bg-[#3D7D62]/20 border-[#3D7D62] text-[#34D399]'
                    : 'bg-[#242D29] border-[#384A41] text-[#859A90]'
                }`}
              >
                {alt}
              </button>
            ))}
          </div>
        </div>

        {/* Action Buttons */}
        <div className="flex items-center justify-between gap-2 pt-2 border-t border-[#384A41]/60">
          {secondsLeft === 0 ? (
            <button
              onClick={handleOvercome}
              className="w-full py-3 px-4 rounded-2xl bg-[#3D7D62] hover:bg-[#2D6A4F] text-white text-xs font-black shadow-lg transition-all flex items-center justify-center gap-2"
            >
              <CheckCircle2 className="w-4 h-4" />
              <span>I Overcame the Impulse! (+30 XP)</span>
            </button>
          ) : (
            <div className="w-full text-center py-2 text-xs font-bold text-[#E5A93C] animate-pulse">
              ⏳ Pause for {secondsLeft}s to break automatic reflex...
            </div>
          )}
        </div>
      </div>
    </div>
  );
};
