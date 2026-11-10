import React, { useState } from 'react';
import { useApp } from '../../context/AppContext';
import { FrictionReason } from '../../types';
import {
  X,
  BatteryCharging,
  Waves,
  AlertCircle,
  Smartphone,
  CloudRain,
  BrainCircuit,
  Repeat,
  FileQuestion,
  ShieldCheck,
  Check
} from 'lucide-react';
import { soundManager } from '../../utils/soundHaptics';

interface FrictionLogModalProps {
  isOpen: boolean;
  onClose: () => void;
  taskId: string;
  taskTitle: string;
  scheduledTime?: string;
  onLogged?: () => void;
}

const REASONS: Array<{
  id: FrictionReason;
  label: string;
  icon: React.ReactNode;
  desc: string;
}> = [
  {
    id: 'low_energy',
    label: 'Low Energy',
    icon: <BatteryCharging className="w-4 h-4 text-amber-400" />,
    desc: 'Depleted physical or mental battery'
  },
  {
    id: 'hormonal_shift',
    label: 'Hormonal / Bodily Shift',
    icon: <Waves className="w-4 h-4 text-purple-400" />,
    desc: 'Cycle phase, circadian lull, somatic fatigue'
  },
  {
    id: 'unexpected_emergency',
    label: 'Unexpected Priority',
    icon: <AlertCircle className="w-4 h-4 text-rose-400" />,
    desc: 'Urgent external demand intervened'
  },
  {
    id: 'environment_distraction',
    label: 'Environment Distraction',
    icon: <Smartphone className="w-4 h-4 text-blue-400" />,
    desc: 'Noise, notifications, or disrupted space'
  },
  {
    id: 'overwhelmed',
    label: 'Feeling Overwhelmed',
    icon: <CloudRain className="w-4 h-4 text-indigo-400" />,
    desc: 'Cognitive overload or emotional weight'
  },
  {
    id: 'forgot',
    label: 'Simply Forgot',
    icon: <BrainCircuit className="w-4 h-4 text-emerald-400" />,
    desc: 'Missed prompt or anchor cue'
  },
  {
    id: 'muscle_memory_autopilot',
    label: 'Autopilot / Routine Slip',
    icon: <Repeat className="w-4 h-4 text-teal-400" />,
    desc: 'Slipped into old default behaviors'
  },
  {
    id: 'other',
    label: 'Other Circumstance',
    icon: <FileQuestion className="w-4 h-4 text-zinc-400" />,
    desc: 'Unique context or emergent reason'
  }
];

export const FrictionLogModal: React.FC<FrictionLogModalProps> = ({
  isOpen,
  onClose,
  taskId,
  taskTitle,
  scheduledTime,
  onLogged
}) => {
  const { logFriction, showToast, state, setMvdModeEnabled } = useApp();
  const [selectedReason, setSelectedReason] = useState<FrictionReason>('low_energy');
  const [note, setNote] = useState('');

  if (!isOpen) return null;

  const handleSave = () => {
    soundManager.playChime('click');
    logFriction({
      id: 'fric_' + Date.now() + '_' + Math.random().toString(36).slice(2, 6),
      taskId,
      taskTitle: taskTitle || 'Scheduled Task',
      reason: selectedReason,
      note: note.trim() || undefined,
      scheduledTime,
      timestamp: Date.now()
    });

    showToast('🌱 Friction recorded with compassion. Calibrating your sanctuary.');
    if (onLogged) onLogged();
    onClose();
  };

  return (
    <div className="fixed inset-0 z-50 flex items-end sm:items-center justify-center p-0 sm:p-4 bg-black/60 backdrop-blur-xs animate-fade-in">
      <div
        className="w-full sm:max-w-lg bg-[var(--surface-card)] border border-[var(--border-subtle)] rounded-t-3xl sm:rounded-3xl shadow-2xl p-5 sm:p-6 space-y-4 max-h-[90vh] overflow-y-auto"
        onClick={e => e.stopPropagation()}
      >
        {/* Header */}
        <div className="flex items-start justify-between gap-3 border-b border-[var(--border-subtle)] pb-3">
          <div>
            <div className="flex items-center gap-2">
              <span className="text-xl">🌊</span>
              <h3 className="text-base sm:text-lg font-black text-[var(--text-primary)]">
                Friction & Compassion Log
              </h3>
            </div>
            <p className="text-xs text-[var(--text-muted)] mt-1">
              Friction is not failure — it is vital calibration data for your sanctuary.
            </p>
          </div>
          <button
            onClick={onClose}
            aria-label="Close"
            className="p-1.5 rounded-xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] text-[var(--text-muted)] hover:text-[var(--text-primary)] transition-all"
          >
            <X className="w-4 h-4" />
          </button>
        </div>

        {/* Task Context Card */}
        <div className="p-3 rounded-2xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] flex items-center justify-between gap-3">
          <div className="min-w-0">
            <span className="text-[10px] font-bold uppercase tracking-wider text-[var(--text-muted)]">
              Paused / Skipped Item
            </span>
            <div className="text-sm font-black text-[var(--text-primary)] truncate">
              {taskTitle}
            </div>
          </div>
          {scheduledTime && (
            <span className="text-xs font-mono font-bold px-2 py-1 rounded-lg bg-[var(--surface-card)] border border-[var(--border-subtle)] text-[var(--text-muted)] shrink-0">
              {scheduledTime}
            </span>
          )}
        </div>

        {/* 8 Friction Reasons Grid */}
        <div className="space-y-2">
          <label className="text-[11px] font-black uppercase tracking-wider text-[var(--text-muted)]">
            What was the primary source of friction?
          </label>
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-2">
            {REASONS.map(r => {
              const isSelected = selectedReason === r.id;
              return (
                <button
                  key={r.id}
                  type="button"
                  onClick={() => {
                    soundManager.playChime('click');
                    setSelectedReason(r.id);
                  }}
                  className={`p-2.5 rounded-2xl border text-left transition-all active:scale-98 flex items-start gap-2.5 ${
                    isSelected
                      ? 'bg-[var(--accent-amber-light)] border-[var(--accent-amber)] shadow-xs'
                      : 'bg-[var(--surface-card-warm)] border-[var(--border-subtle)] hover:border-[var(--border-default)]'
                  }`}
                >
                  <div className="p-1.5 rounded-xl bg-[var(--surface-card)] border border-[var(--border-subtle)] shrink-0">
                    {r.icon}
                  </div>
                  <div className="min-w-0 flex-1">
                    <div className="text-xs font-bold text-[var(--text-primary)] flex items-center justify-between">
                      <span>{r.label}</span>
                      {isSelected && <Check className="w-3.5 h-3.5 text-[var(--accent-amber)]" />}
                    </div>
                    <div className="text-[10px] text-[var(--text-muted)] leading-tight mt-0.5">
                      {r.desc}
                    </div>
                  </div>
                </button>
              );
            })}
          </div>
        </div>

        {/* MVD Suggestion Shortcut when fatigued */}
        {(selectedReason === 'low_energy' || selectedReason === 'overwhelmed') && !state.mvdModeEnabled && (
          <div className="p-3 rounded-2xl bg-amber-500/10 border border-amber-500/30 flex items-center justify-between gap-3">
            <div className="min-w-0">
              <div className="text-xs font-black text-amber-500 flex items-center gap-1.5">
                <ShieldCheck className="w-3.5 h-3.5" />
                <span>Switch to Minimum Viable Day?</span>
              </div>
              <p className="text-[10px] text-[var(--text-muted)] mt-0.5">
                Collapse today to only 3 essential non-negotiable micro-wins.
              </p>
            </div>
            <button
              type="button"
              onClick={() => {
                soundManager.playChime('click');
                setMvdModeEnabled(true);
                showToast('🛡️ Minimum Viable Day activated. Low cognitive load engaged.');
              }}
              className="px-2.5 py-1.5 rounded-xl bg-amber-500 text-white text-xs font-black shrink-0 active:scale-95 transition-all"
            >
              Enable MVD
            </button>
          </div>
        )}

        {/* Notes */}
        <div className="space-y-1.5">
          <label className="text-[11px] font-black uppercase tracking-wider text-[var(--text-muted)]">
            Personal Note (Optional)
          </label>
          <textarea
            value={note}
            onChange={e => setNote(e.target.value)}
            rows={2}
            placeholder="Gentle observations... (e.g. slept poorly, needed unexpected recovery)"
            className="w-full p-2.5 rounded-xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] text-xs text-[var(--text-primary)] placeholder-[var(--text-muted)] focus:outline-hidden focus:border-[var(--accent-amber)]"
          />
        </div>

        {/* Actions */}
        <div className="flex items-center gap-2 pt-2">
          <button
            type="button"
            onClick={onClose}
            className="flex-1 py-2.5 rounded-xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] text-xs font-bold text-[var(--text-muted)] hover:text-[var(--text-primary)] active:scale-98 transition-all"
          >
            Skip Logging
          </button>
          <button
            type="button"
            onClick={handleSave}
            className="flex-1 py-2.5 rounded-xl bg-[var(--accent-amber)] hover:opacity-90 text-white text-xs font-black shadow-xs active:scale-98 transition-all"
          >
            Save & Calibrate
          </button>
        </div>
      </div>
    </div>
  );
};
