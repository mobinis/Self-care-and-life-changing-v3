import React, { useState } from 'react';
import { useApp } from '../../context/AppContext';
import { FrictionReason } from '../../types';
import { soundManager } from '../../utils/soundHaptics';
import {
  X,
  BatteryLow,
  Moon,
  AlertTriangle,
  Volume2,
  Brain,
  HelpCircle,
  Repeat,
  Sparkles,
  HeartHandshake,
  CheckCircle2
} from 'lucide-react';

interface Props {
  isOpen: boolean;
  onClose: () => void;
  taskId?: string;
  timeBlockId?: string;
  taskTitle?: string;
  initialReason?: FrictionReason;
  onFrictionLogged?: (reason: FrictionReason, note?: string) => void;
}

interface FrictionOption {
  key: FrictionReason;
  label: string;
  description: string;
  icon: React.ReactNode;
  emoji: string;
}

const FRICTION_OPTIONS: FrictionOption[] = [
  {
    key: 'low_energy',
    label: 'Low Energy & Fatigue',
    description: 'Exhausted, low physical stamina or depleted cognitive bandwidth',
    icon: <BatteryLow className="w-4 h-4 text-amber-400" />,
    emoji: '⚡'
  },
  {
    key: 'hormonal_shift',
    label: 'Hormonal & Biological Shift',
    description: 'Cycle fatigue, hormonal fluctuations, PMS, or somatic pain',
    icon: <Moon className="w-4 h-4 text-purple-400" />,
    emoji: '🌙'
  },
  {
    key: 'unexpected_emergency',
    label: 'Unexpected Emergency',
    description: 'Urgent family demand, work crisis, or sudden external shift',
    icon: <AlertTriangle className="w-4 h-4 text-rose-400" />,
    emoji: '🚨'
  },
  {
    key: 'environment_distraction',
    label: 'Environmental Distraction',
    description: 'Noisy setting, digital phone pull, interruptions, or clutter',
    icon: <Volume2 className="w-4 h-4 text-blue-400" />,
    emoji: '🔊'
  },
  {
    key: 'overwhelmed',
    label: 'Overwhelm & Decision Fatigue',
    description: 'Too many competing demands, unclear first step, or paralysis',
    icon: <Brain className="w-4 h-4 text-amber-500" />,
    emoji: '🤯'
  },
  {
    key: 'forgot',
    label: 'Slipped Mind',
    description: 'Absence of a timely cue, out of sight, or forgot to review plan',
    icon: <HelpCircle className="w-4 h-4 text-slate-400" />,
    emoji: '💭'
  },
  {
    key: 'muscle_memory_autopilot',
    label: 'Autopilot Override',
    description: 'Default habit loop took over before conscious pause kicked in',
    icon: <Repeat className="w-4 h-4 text-emerald-400" />,
    emoji: '🔄'
  },
  {
    key: 'other',
    label: 'Other Context',
    description: 'Unique situational circumstance or unlisted friction source',
    icon: <Sparkles className="w-4 h-4 text-teal-400" />,
    emoji: '✨'
  }
];

export const FrictionLogModal: React.FC<Props> = ({
  isOpen,
  onClose,
  taskId,
  timeBlockId,
  taskTitle,
  initialReason,
  onFrictionLogged
}) => {
  const { logFriction, showToast } = useApp();
  const [selectedReason, setSelectedReason] = useState<FrictionReason>(initialReason || 'low_energy');
  const [customNote, setCustomNote] = useState<string>('');

  if (!isOpen) return null;

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    soundManager.playChime('click');

    const entryId = 'fric_' + Date.now();
    logFriction({
      id: entryId,
      taskId: taskId || 'general_friction',
      timeBlockId: timeBlockId,
      reason: selectedReason,
      customNote: customNote.trim(),
      timestamp: Date.now()
    });

    if (onFrictionLogged) {
      onFrictionLogged(selectedReason, customNote.trim());
    }

    showToast('🌱 Friction recorded with zero guilt. Resistance is data.');
    setCustomNote('');
    onClose();
  };

  return (
    <div className="fixed inset-0 z-50 flex items-end sm:items-center justify-center p-0 sm:p-4 bg-black/60 backdrop-blur-xs animate-fade-in">
      <div className="w-full max-w-lg rounded-t-3xl sm:rounded-3xl bg-[var(--surface-card)] border border-[var(--border-subtle)] shadow-2xl overflow-hidden flex flex-col max-h-[90vh]">
        {/* Header */}
        <div className="p-4 sm:p-5 border-b border-[var(--border-subtle)] flex items-center justify-between bg-[var(--surface-card-warm)]">
          <div className="flex items-center gap-2.5">
            <div className="w-10 h-10 rounded-2xl bg-[var(--accent-amber-light)] text-[var(--accent-amber)] border border-[var(--accent-amber)]/25 flex items-center justify-center text-lg font-bold">
              <HeartHandshake className="w-5 h-5 text-[var(--accent-amber)]" />
            </div>
            <div>
              <h2 className="text-sm sm:text-base font-black text-[var(--text-primary)] flex items-center gap-1.5">
                <span>Friction & Resistance Log</span>
              </h2>
              <p className="text-[11px] text-[var(--text-muted)] font-medium">
                {taskTitle ? `Reflecting on "${taskTitle}"` : 'Zero judgment • Friction is data, not failure'}
              </p>
            </div>
          </div>
          <button
            onClick={() => {
              soundManager.playChime('click');
              onClose();
            }}
            className="w-8 h-8 rounded-xl bg-[var(--surface-card)] border border-[var(--border-subtle)] text-[var(--text-muted)] hover:text-[var(--text-primary)] flex items-center justify-center transition-all"
          >
            <X className="w-4 h-4" />
          </button>
        </div>

        {/* Form Body */}
        <form onSubmit={handleSubmit} className="p-4 sm:p-5 overflow-y-auto space-y-4 flex-1">
          <div className="p-3 rounded-2xl bg-[var(--accent-sage-light)]/40 border border-[var(--accent-sage)]/20 text-xs text-[var(--text-secondary)]">
            <span className="font-bold text-[var(--accent-sage)]">Compassionate Science:</span> What made this difficult today? Identifying the obstacle removes guilt and reveals where your environment needs adjustment.
          </div>

          {/* 8 Friction Reasons Grid */}
          <div className="space-y-2">
            <label className="text-[11px] font-black uppercase tracking-wider text-[var(--text-muted)] block">
              Primary Root Cause
            </label>
            <div className="grid grid-cols-1 sm:grid-cols-2 gap-2">
              {FRICTION_OPTIONS.map(opt => {
                const isSelected = selectedReason === opt.key;
                return (
                  <button
                    key={opt.key}
                    type="button"
                    onClick={() => {
                      soundManager.playChime('click');
                      setSelectedReason(opt.key);
                    }}
                    className={`p-3 rounded-2xl border text-left transition-all flex items-start gap-2.5 active:scale-98 cursor-pointer ${
                      isSelected
                        ? 'border-[var(--accent-amber)] bg-[var(--accent-amber-light)] shadow-xs'
                        : 'border-[var(--border-subtle)] bg-[var(--surface-card-warm)] hover:border-[var(--border-default)]'
                    }`}
                  >
                    <span className="text-lg leading-none shrink-0 mt-0.5">{opt.emoji}</span>
                    <div className="min-w-0 flex-1">
                      <div className="text-xs font-bold text-[var(--text-primary)] flex items-center justify-between">
                        <span>{opt.label}</span>
                        {isSelected && <CheckCircle2 className="w-3.5 h-3.5 text-[var(--accent-amber)]" />}
                      </div>
                      <p className="text-[10px] text-[var(--text-muted)] leading-tight mt-0.5">
                        {opt.description}
                      </p>
                    </div>
                  </button>
                );
              })}
            </div>
          </div>

          {/* Optional Reflection Note */}
          <div className="space-y-1.5">
            <label className="text-[11px] font-black uppercase tracking-wider text-[var(--text-muted)] block">
              Context & Adjustments (Optional)
            </label>
            <textarea
              value={customNote}
              onChange={e => setCustomNote(e.target.value)}
              placeholder="e.g. Slept poorly last night, need to scale down expectation or move to tomorrow morning..."
              rows={3}
              className="w-full p-3 rounded-2xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] text-xs text-[var(--text-primary)] placeholder-[var(--text-muted)] focus:outline-hidden focus:border-[var(--accent-sage)] transition-all resize-none"
            />
          </div>

          {/* Action Buttons */}
          <div className="pt-2 flex items-center gap-2">
            <button
              type="button"
              onClick={onClose}
              className="flex-1 py-3 rounded-2xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] text-xs font-bold text-[var(--text-muted)] hover:text-[var(--text-primary)] transition-all"
            >
              Skip Without Logging
            </button>
            <button
              type="submit"
              className="flex-1 py-3 rounded-2xl bg-[var(--accent-amber)] hover:opacity-90 text-white text-xs font-black shadow-md transition-all active:scale-98 flex items-center justify-center gap-1.5"
            >
              <span>🌱</span>
              <span>Log & Release Guilt</span>
            </button>
          </div>
        </form>
      </div>
    </div>
  );
};
