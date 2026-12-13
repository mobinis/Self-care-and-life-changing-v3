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
    icon: <BatteryCharging className="w-4 h-4 text-[var(--warn)]" />,
    desc: 'Depleted physical or mental battery'
  },
  {
    id: 'hormonal_shift',
    label: 'Hormonal / Bodily Shift',
    icon: <Waves className="w-4 h-4 text-[var(--cat-learn)]" />,
    desc: 'Cycle phase, circadian lull, somatic fatigue'
  },
  {
    id: 'unexpected_emergency',
    label: 'Unexpected Priority',
    icon: <AlertCircle className="w-4 h-4 text-[var(--danger)]" />,
    desc: 'Urgent external demand intervened'
  },
  {
    id: 'environment_distraction',
    label: 'Environment Distraction',
    icon: <Smartphone className="w-4 h-4 text-[var(--cat-mind)]" />,
    desc: 'Noise, notifications, or disrupted space'
  },
  {
    id: 'overwhelmed',
    label: 'Feeling Overwhelmed',
    icon: <CloudRain className="w-4 h-4 text-[var(--cat-work)]" />,
    desc: 'Cognitive overload or emotional weight'
  },
  {
    id: 'forgot',
    label: 'Simply Forgot',
    icon: <BrainCircuit className="w-4 h-4 text-[var(--ok)]" />,
    desc: 'Missed prompt or anchor cue'
  },
  {
    id: 'muscle_memory_autopilot',
    label: 'Autopilot / Routine Slip',
    icon: <Repeat className="w-4 h-4 text-[var(--cat-body)]" />,
    desc: 'Slipped into old default behaviors'
  },
  {
    id: 'other',
    label: 'Other Circumstance',
    icon: <FileQuestion className="w-4 h-4 text-[var(--text-2)]" />,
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

    showToast('Friction recorded. Calibrating your system.');
    if (onLogged) onLogged();
    onClose();
  };

  return (
    <div className="fixed inset-0 z-50 flex items-end sm:items-center justify-center p-0 sm:p-4 bg-black/70">
      <div
        className="w-full sm:max-w-lg bg-[var(--surface-raised)] border border-[var(--line)] rounded-t-2xl sm:rounded-2xl p-5 sm:p-6 space-y-4 max-h-[90vh] overflow-y-auto text-[var(--text)]"
        onClick={e => e.stopPropagation()}
      >
        {/* Header */}
        <div className="flex items-start justify-between gap-3 border-b border-[var(--line)] pb-3">
          <div>
            <div className="flex items-center gap-2">
              <Waves className="w-5 h-5 text-[var(--ember)]" />
              <h3 className="text-base sm:text-lg font-semibold text-[var(--text)]">
                Friction & Calibration Log
              </h3>
            </div>
            <p className="text-xs text-[var(--text-2)] mt-1">
              Friction is design feedback, not failure — adjust the system around real life.
            </p>
          </div>
          <button
            type="button"
            onClick={onClose}
            aria-label="Close"
            className="min-h-[44px] min-w-[44px] flex items-center justify-center rounded-[10px] bg-[var(--surface-sunken)] border border-[var(--line)] text-[var(--text-2)] hover:text-[var(--text)] transition-colors"
          >
            <X className="w-4 h-4" />
          </button>
        </div>

        {/* Task Context Card */}
        <div className="p-3 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] flex items-center justify-between gap-3">
          <div className="min-w-0">
            <span className="text-[11px] font-medium uppercase tracking-wider text-[var(--text-2)]">
              Paused / Skipped Item
            </span>
            <div className="text-sm font-semibold text-[var(--text)] truncate">
              {taskTitle}
            </div>
          </div>
          {scheduledTime && (
            <span className="text-xs font-mono tabular-nums font-medium px-2 py-1 rounded-lg bg-[var(--surface)] border border-[var(--line)] text-[var(--text-2)] shrink-0">
              {scheduledTime}
            </span>
          )}
        </div>

        {/* 8 Friction Reasons Grid */}
        <div className="space-y-2">
          <label className="text-xs font-medium uppercase tracking-wider text-[var(--text-2)]">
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
                  className={`min-h-[44px] p-2.5 rounded-xl border text-left transition-colors flex items-start gap-2.5 ${
                    isSelected
                      ? 'bg-[var(--ember-soft)] border-[var(--ember)]'
                      : 'bg-[var(--surface-sunken)] border-[var(--line)] hover:border-[var(--line-strong)]'
                  }`}
                >
                  <div className="p-1.5 rounded-lg bg-[var(--surface)] border border-[var(--line)] shrink-0">
                    {r.icon}
                  </div>
                  <div className="min-w-0 flex-1">
                    <div className="text-xs font-semibold text-[var(--text)] flex items-center justify-between">
                      <span>{r.label}</span>
                      {isSelected && <Check className="w-3.5 h-3.5 text-[var(--ember)]" />}
                    </div>
                    <div className="text-[11px] text-[var(--text-2)] leading-tight mt-0.5">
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
          <div className="p-3 rounded-xl bg-[var(--ember-soft)] border border-[var(--ember)] flex items-center justify-between gap-3">
            <div className="min-w-0">
              <div className="text-xs font-semibold text-[var(--ember-text)] flex items-center gap-1.5">
                <ShieldCheck className="w-4 h-4" />
                <span>Switch to Minimum Viable Day?</span>
              </div>
              <p className="text-[11px] text-[var(--text-2)] mt-0.5">
                Collapse today to essential non-negotiable minimum actions.
              </p>
            </div>
            <button
              type="button"
              onClick={() => {
                soundManager.playChime('click');
                setMvdModeEnabled(true);
                showToast('Minimum Viable Day activated. Low cognitive load engaged.');
              }}
              className="min-h-[44px] px-3 py-1.5 rounded-[10px] bg-[var(--primary)] text-[var(--on-primary)] text-xs font-semibold shrink-0 transition-opacity hover:opacity-90"
            >
              Enable MVD
            </button>
          </div>
        )}

        {/* Notes */}
        <div className="space-y-1.5">
          <label className="text-xs font-medium uppercase tracking-wider text-[var(--text-2)]">
            Personal Note (Optional)
          </label>
          <textarea
            value={note}
            onChange={e => setNote(e.target.value)}
            rows={2}
            placeholder="Observations... (e.g. slept poorly, needed unexpected recovery)"
            className="w-full p-2.5 rounded-[10px] bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)] placeholder-[var(--text-3)] focus:outline-hidden focus:border-[var(--line-strong)]"
          />
        </div>

        {/* Actions */}
        <div className="flex items-center gap-2 pt-2">
          <button
            type="button"
            onClick={onClose}
            className="flex-1 min-h-[44px] py-2.5 rounded-[10px] bg-[var(--surface-sunken)] border border-[var(--line)] text-xs font-medium text-[var(--text-2)] hover:text-[var(--text)] transition-colors"
          >
            Skip Logging
          </button>
          <button
            type="button"
            onClick={handleSave}
            className="flex-1 min-h-[44px] py-2.5 rounded-[10px] bg-[var(--primary)] hover:opacity-90 text-[var(--on-primary)] text-xs font-semibold transition-opacity"
          >
            Save & Calibrate
          </button>
        </div>
      </div>
    </div>
  );
};
