import React, { useState } from 'react';
import { useApp } from '../../context/AppContext';
import { ScreenTimeCategory, ScreenTimeAppUsage } from '../../types';
import {
  Smartphone,
  X,
  CheckCircle2,
  AlertTriangle,
  ShieldCheck,
  Clock,
  Wind
} from 'lucide-react';
import { soundManager } from '../../utils/soundHaptics';
import { DateUtils } from '../../utils/dateUtils';

interface ScreenTimeSessionModalProps {
  isOpen: boolean;
  onClose: () => void;
  preselectedApp?: ScreenTimeAppUsage | null;
  onOpenBreathPacer?: () => void;
}

const TRIGGER_CUES = [
  'Boredom / Idle Waiting',
  'Post-lunch / Afternoon Fatigue',
  'Procrastinating on Hard Task',
  'Stress / Emotional Overwhelm',
  'Meal Companion / Eating Habit',
  'Bedtime Decompression Habit'
];

export const ScreenTimeSessionModal: React.FC<ScreenTimeSessionModalProps> = ({
  isOpen,
  onClose,
  preselectedApp = null,
  onOpenBreathPacer
}) => {
  const { state, logScreenTimeSession, showToast } = useApp();

  const [selectedAppId, setSelectedAppId] = useState<string>(
    preselectedApp ? preselectedApp.id : state.screenTimeApps[0]?.id || ''
  );
  const [customAppName, setCustomAppName] = useState('');
  const [customCategory, setCustomCategory] = useState<ScreenTimeCategory>('social_media');
  const [durationMinutes, setDurationMinutes] = useState<number>(15);
  const [isIntentional, setIsIntentional] = useState<boolean>(true);
  const [triggerCue, setTriggerCue] = useState<string>('');
  const [notes, setNotes] = useState<string>('');
  const [sessionDate] = useState<string>(DateUtils.todayStr());

  if (!isOpen) return null;

  const currentApp = state.screenTimeApps.find(a => a.id === selectedAppId);

  const handleInsertTimestamp = () => {
    soundManager.playChime('click');
    const stamp = `[${DateUtils.todayStr()} ${new Date().toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' })}] `;
    setNotes(prev => (prev ? `${prev}\n${stamp}` : stamp));
  };

  const handleSave = () => {
    if (durationMinutes <= 0) {
      showToast('Please enter a duration greater than 0');
      return;
    }

    const appName = currentApp ? currentApp.name : customAppName.trim() || 'General Screen Time';
    const category = currentApp ? currentApp.category : customCategory;

    logScreenTimeSession({
      appId: currentApp ? currentApp.id : undefined,
      appName,
      category,
      durationMinutes,
      isIntentional,
      notes: notes.trim() || undefined,
      triggerCue: triggerCue || undefined,
      date: sessionDate
    });

    onClose();
  };

  return (
    <div
      role="dialog"
      aria-modal="true"
      aria-labelledby="screen-time-modal-title"
      className="fixed inset-0 z-50 bg-black/80 flex items-center justify-center p-3.5 sm:p-4"
    >
      <div className="w-full max-w-lg max-h-[92vh] rounded-3xl bg-[var(--bg-surface)] border border-[var(--border-subtle)] flex flex-col overflow-hidden text-[var(--text-primary)]">
        {/* Header */}
        <div className="p-4 border-b border-[var(--border-subtle)] flex items-center justify-between gap-2">
          <div className="flex items-center gap-2.5 min-w-0">
            <div className="w-10 h-10 rounded-xl bg-[var(--bg-raised)] border border-[var(--warn)] text-[var(--warn)] flex items-center justify-center shrink-0">
              <Smartphone className="w-5 h-5" />
            </div>
            <div className="min-w-0">
              <h3 id="screen-time-modal-title" className="text-base font-semibold text-[var(--text-primary)] truncate">
                Log Screen Time
              </h3>
              <p className="text-[11px] text-[var(--text-muted)]">
                Track intentional vs. impulsive usage against daily ceilings
              </p>
            </div>
          </div>

          <button
            type="button"
            aria-label="Close modal"
            onClick={() => {
              soundManager.playChime('click');
              onClose();
            }}
            className="min-w-[44px] min-h-[44px] rounded-xl bg-[var(--bg-raised)] border border-[var(--border-subtle)] flex items-center justify-center text-[var(--text-muted)] hover:text-[var(--text-primary)] transition-colors shrink-0"
          >
            <X className="w-4 h-4" />
          </button>
        </div>

        {/* Scrollable Body */}
        <div className="flex-1 overflow-y-auto p-4 flex flex-col gap-4">
          {/* App Selection */}
          <div className="flex flex-col gap-1.5">
            <label className="text-[10px] font-semibold text-[var(--text-muted)] uppercase tracking-wider">
              Monitored App / Activity
            </label>
            <select
              value={selectedAppId}
              onChange={e => setSelectedAppId(e.target.value)}
              className="min-h-[44px] px-3 rounded-xl bg-[var(--bg-raised)] border border-[var(--border-subtle)] text-xs font-semibold text-[var(--text-primary)] focus:outline-none focus:border-[var(--primary)]"
            >
              {state.screenTimeApps.map(app => (
                <option key={app.id} value={app.id}>
                  {app.name} (Budget: {app.dailyCeilingMinutes}m/day)
                </option>
              ))}
              <option value="custom">Other / Custom App</option>
            </select>
          </div>

          {selectedAppId === 'custom' && (
            <div className="grid grid-cols-1 sm:grid-cols-2 gap-3 p-3 rounded-2xl bg-[var(--bg-raised)] border border-[var(--border-subtle)]">
              <div className="flex flex-col gap-1">
                <label className="text-[10px] font-semibold text-[var(--text-muted)]">App Name</label>
                <input
                  type="text"
                  value={customAppName}
                  onChange={e => setCustomAppName(e.target.value)}
                  placeholder="e.g. Short Video Feed"
                  className="min-h-[44px] px-3 rounded-xl bg-[var(--bg-canvas)] border border-[var(--border-subtle)] text-xs text-[var(--text-primary)] focus:outline-none focus:border-[var(--primary)]"
                />
              </div>

              <div className="flex flex-col gap-1">
                <label className="text-[10px] font-semibold text-[var(--text-muted)]">Category</label>
                <select
                  value={customCategory}
                  onChange={e => setCustomCategory(e.target.value as ScreenTimeCategory)}
                  className="min-h-[44px] px-3 rounded-xl bg-[var(--bg-canvas)] border border-[var(--border-subtle)] text-xs text-[var(--text-primary)] focus:outline-none focus:border-[var(--primary)]"
                >
                  <option value="short_video">Short Video / Reels</option>
                  <option value="social_media">Social Media Feed</option>
                  <option value="entertainment">Entertainment</option>
                  <option value="gaming">Gaming</option>
                  <option value="news">News</option>
                  <option value="productive">Productive / Work</option>
                </select>
              </div>
            </div>
          )}

          {/* Intentionality Dual Selector */}
          <div className="flex flex-col gap-1.5">
            <label className="text-[10px] font-semibold text-[var(--text-muted)] uppercase tracking-wider">
              Session Quality
            </label>
            <div className="grid grid-cols-2 gap-2 p-1.5 rounded-2xl bg-[var(--bg-canvas)] border border-[var(--border-subtle)]">
              <button
                type="button"
                onClick={() => {
                  soundManager.playChime('click');
                  setIsIntentional(true);
                }}
                className={`min-h-[44px] px-3 rounded-xl text-xs font-semibold flex items-center justify-center gap-1.5 transition-colors ${
                  isIntentional
                    ? 'bg-[var(--primary)] text-[var(--on-primary)]'
                    : 'text-[var(--text-muted)] hover:text-[var(--text-primary)]'
                }`}
              >
                <ShieldCheck className="w-4 h-4" />
                <span>Intentional & Bounded</span>
              </button>

              <button
                type="button"
                onClick={() => {
                  soundManager.playChime('timer');
                  setIsIntentional(false);
                }}
                className={`min-h-[44px] px-3 rounded-xl text-xs font-semibold flex items-center justify-center gap-1.5 transition-colors border ${
                  !isIntentional
                    ? 'bg-[var(--bg-raised)] text-[var(--warn)] border-[var(--warn)]'
                    : 'border-transparent text-[var(--text-muted)] hover:text-[var(--text-primary)]'
                }`}
              >
                <AlertTriangle className="w-4 h-4" />
                <span>Impulsive / Unplanned</span>
              </button>
            </div>
          </div>

          {/* Duration Selector */}
          <div className="flex flex-col gap-2 p-3.5 rounded-2xl bg-[var(--bg-raised)] border border-[var(--border-subtle)]">
            <div className="flex items-center justify-between">
              <span className="text-[10px] font-semibold text-[var(--text-muted)] uppercase tracking-wider">
                Duration (Minutes)
              </span>
              <span className="text-base font-semibold font-mono tabular-nums text-[var(--warn)]">
                {durationMinutes} min
              </span>
            </div>

            <div className="flex items-center gap-1.5 flex-wrap">
              {[5, 10, 15, 20, 30, 45, 60, 90].map(mins => (
                <button
                  key={mins}
                  type="button"
                  onClick={() => {
                    soundManager.playChime('click');
                    setDurationMinutes(mins);
                  }}
                  className={`min-h-[44px] min-w-[44px] px-3 rounded-xl text-xs font-semibold tabular-nums transition-colors border ${
                    durationMinutes === mins
                      ? 'bg-[var(--primary)] text-[var(--on-primary)] border-[var(--primary)]'
                      : 'bg-[var(--bg-surface)] text-[var(--text-muted)] hover:text-[var(--text-primary)] border-[var(--border-subtle)]'
                  }`}
                >
                  {mins}m
                </button>
              ))}
            </div>
          </div>

          {/* Trigger Cue Selector */}
          <div className="flex flex-col gap-1.5">
            <label className="text-[10px] font-semibold text-[var(--text-muted)] uppercase tracking-wider">
              What Triggered This Session?
            </label>
            <div className="grid grid-cols-1 sm:grid-cols-2 gap-1.5">
              {TRIGGER_CUES.map(cue => (
                <button
                  key={cue}
                  type="button"
                  onClick={() => {
                    soundManager.playChime('click');
                    setTriggerCue(triggerCue === cue ? '' : cue);
                  }}
                  className={`min-h-[44px] px-3 rounded-xl text-[11px] font-semibold text-left transition-colors truncate border ${
                    triggerCue === cue
                      ? 'bg-[var(--bg-raised)] border-[var(--warn)] text-[var(--warn)]'
                      : 'bg-[var(--bg-raised)] border-[var(--border-subtle)] text-[var(--text-muted)] hover:text-[var(--text-primary)]'
                  }`}
                >
                  {cue}
                </button>
              ))}
            </div>
          </div>

          {/* Notes & Timestamp */}
          <div className="flex flex-col gap-1.5">
            <div className="flex items-center justify-between">
              <label className="text-[10px] font-semibold text-[var(--text-muted)] uppercase tracking-wider">
                Reflection & Context
              </label>
              <button
                type="button"
                onClick={handleInsertTimestamp}
                className="min-h-[44px] px-2 text-[11px] font-semibold text-[var(--warn)] hover:underline flex items-center gap-1"
              >
                <Clock className="w-3.5 h-3.5" />
                <span>Insert Timestamp</span>
              </button>
            </div>
            <textarea
              rows={2}
              value={notes}
              onChange={e => setNotes(e.target.value)}
              placeholder="What were you feeling right before opening the app? What helped you stop?"
              className="p-3 rounded-xl bg-[var(--bg-raised)] border border-[var(--border-subtle)] text-xs text-[var(--text-primary)] placeholder:text-[var(--text-muted)] focus:outline-none focus:border-[var(--primary)]"
            />
          </div>

          {/* Grounding Reset Prompt if unplanned */}
          {!isIntentional && (
            <div className="p-3.5 rounded-2xl bg-[var(--bg-raised)] border border-[var(--warn)] flex items-start gap-2.5">
              <Wind className="w-4 h-4 text-[var(--warn)] shrink-0 mt-0.5" />
              <div className="text-[11px] text-[var(--text-secondary)] leading-relaxed">
                <strong className="text-[var(--text-primary)]">Pause &amp; Reset:</strong> Checking feeds often follows boredom or discomfort. A short physiological sigh or breathing reset helps interrupt the automatic loop.
                {onOpenBreathPacer && (
                  <button
                    type="button"
                    onClick={() => {
                      onClose();
                      onOpenBreathPacer();
                    }}
                    className="mt-2 min-h-[44px] px-3 rounded-xl bg-[var(--primary)] text-[var(--on-primary)] text-xs font-semibold flex items-center gap-1.5"
                  >
                    <Wind className="w-3.5 h-3.5" />
                    <span>Open Breathing Reset</span>
                  </button>
                )}
              </div>
            </div>
          )}
        </div>

        {/* Footer */}
        <div className="p-4 border-t border-[var(--border-subtle)] flex items-center justify-between gap-3">
          <button
            type="button"
            onClick={onClose}
            className="min-h-[44px] px-4 rounded-xl bg-[var(--bg-raised)] border border-[var(--border-subtle)] text-xs font-semibold text-[var(--text-muted)] hover:text-[var(--text-primary)] transition-colors"
          >
            Cancel
          </button>

          <button
            type="button"
            onClick={handleSave}
            className="flex-1 min-h-[44px] px-5 rounded-xl bg-[var(--primary)] text-[var(--on-primary)] text-xs font-semibold hover:opacity-90 transition-opacity flex items-center justify-center gap-2"
          >
            <CheckCircle2 className="w-4 h-4" />
            <span>Save Screen-Time Record</span>
          </button>
        </div>
      </div>
    </div>
  );
};
