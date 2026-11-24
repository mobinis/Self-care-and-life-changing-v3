import React, { useState } from 'react';
import { useApp } from '../../context/AppContext';
import { ScreenTimeCategory } from '../../types';
import { Smartphone, X, Check } from 'lucide-react';
import { soundManager } from '../../utils/soundHaptics';

interface AddMonitoredAppModalProps {
  isOpen: boolean;
  onClose: () => void;
}

const EMOJI_OPTIONS = ['📱', '📸', '▶️', '🐦', '💬', '📰', '🎮', '📺', '🎧', '🛍️', '💻', '🔥', '⚡', '🛡️'];

const CATEGORY_OPTIONS: { id: ScreenTimeCategory; label: string }[] = [
  { id: 'short_video', label: 'Short Video / Reels' },
  { id: 'social_media', label: 'Social Media Feed' },
  { id: 'entertainment', label: 'Video Entertainment' },
  { id: 'gaming', label: 'Mobile Gaming' },
  { id: 'news', label: 'News & Current Events' },
  { id: 'productive', label: 'Work & Creative' }
];

export const AddMonitoredAppModal: React.FC<AddMonitoredAppModalProps> = ({ isOpen, onClose }) => {
  const { addScreenTimeApp, showToast } = useApp();

  const [name, setName] = useState('');
  const [icon, setIcon] = useState('📱');
  const [category, setCategory] = useState<ScreenTimeCategory>('short_video');
  const [dailyCeilingMinutes, setDailyCeilingMinutes] = useState<number>(20);
  const [isDoomscrollRisk, setIsDoomscrollRisk] = useState<boolean>(true);

  if (!isOpen) return null;

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    if (!name.trim()) {
      showToast('Please provide an app name');
      return;
    }

    addScreenTimeApp({
      name: name.trim(),
      icon,
      category,
      dailyCeilingMinutes: Math.max(5, dailyCeilingMinutes),
      isDoomscrollRisk
    });

    soundManager.playChime('success');
    onClose();
  };

  return (
    <div
      role="dialog"
      aria-modal="true"
      aria-label="Add Monitored App"
      className="fixed inset-0 z-50 bg-[var(--modal-backdrop)] flex items-center justify-center p-3.5 sm:p-4"
    >
      <div className="w-full max-w-md max-h-[90vh] rounded-2xl bg-[var(--surface-raised)] border border-[var(--line)] flex flex-col overflow-hidden">
        {/* Header */}
        <div className="p-4 border-b border-[var(--line)] flex items-center justify-between gap-2">
          <div className="flex items-center gap-2.5 min-w-0">
            <div className="w-10 h-10 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] flex items-center justify-center text-lg shrink-0">
              {icon}
            </div>
            <div className="min-w-0">
              <h3 className="text-base font-semibold text-[var(--text)] truncate">
                Add Monitored App
              </h3>
              <p className="text-[11px] text-[var(--text-muted)]">
                Set mindful daily budgets and doom-scroll alerts
              </p>
            </div>
          </div>

          <button
            type="button"
            onClick={onClose}
            aria-label="Close add monitored app"
            className="min-w-[44px] min-h-[44px] rounded-full bg-[var(--surface-sunken)] border border-[var(--line)] flex items-center justify-center text-[var(--text-muted)] hover:text-[var(--text)] shrink-0"
          >
            <X className="w-4 h-4" />
          </button>
        </div>

        {/* Form Body */}
        <form onSubmit={handleSubmit} className="flex-1 overflow-y-auto p-4 flex flex-col gap-3.5">
          {/* Icon Selector */}
          <div className="flex flex-col gap-1.5">
            <label className="text-[10px] font-semibold text-[var(--text-muted)] uppercase tracking-wider">
              App Icon
            </label>
            <div className="flex items-center gap-1.5 flex-wrap">
              {EMOJI_OPTIONS.map(em => (
                <button
                  key={em}
                  type="button"
                  aria-pressed={icon === em}
                  aria-label={`Select icon ${em}`}
                  onClick={() => {
                    soundManager.playChime('click');
                    setIcon(em);
                  }}
                  className={`min-w-[44px] min-h-[44px] rounded-xl text-base flex items-center justify-center border transition-colors ${
                    icon === em
                      ? 'bg-[var(--primary)] text-[var(--on-primary)] border-[var(--accent)] ring-2 ring-[var(--accent)]'
                      : 'bg-[var(--surface-sunken)] border-[var(--line)] hover:border-[var(--line-strong)]'
                  }`}
                >
                  {em}
                </button>
              ))}
            </div>
          </div>

          {/* App Name */}
          <div className="flex flex-col gap-1">
            <label className="text-[10px] font-semibold text-[var(--text-muted)] uppercase tracking-wider">
              App Name *
            </label>
            <input
              type="text"
              required
              value={name}
              onChange={e => setName(e.target.value)}
              placeholder="e.g. TikTok, Netflix, Discord"
              className="min-h-[44px] p-2.5 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)] focus:outline-none focus:border-[var(--accent)]"
            />
          </div>

          {/* Category */}
          <div className="flex flex-col gap-1">
            <label className="text-[10px] font-semibold text-[var(--text-muted)] uppercase tracking-wider">
              Category
            </label>
            <select
              value={category}
              onChange={e => setCategory(e.target.value as any)}
              className="min-h-[44px] p-2.5 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)] focus:outline-none focus:border-[var(--accent)]"
            >
              {CATEGORY_OPTIONS.map(c => (
                <option key={c.id} value={c.id}>{c.label}</option>
              ))}
            </select>
          </div>

          {/* Daily Ceiling Budget */}
          <div className="flex flex-col gap-1">
            <label className="text-[10px] font-semibold text-[var(--text-muted)] uppercase tracking-wider">
              Daily Ceiling Budget (Minutes)
            </label>
            <div className="flex items-center gap-2 flex-wrap">
              <input
                type="number"
                min={5}
                step={5}
                value={dailyCeilingMinutes}
                onChange={e => setDailyCeilingMinutes(Math.max(5, parseInt(e.target.value, 10) || 5))}
                className="min-h-[44px] p-2.5 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-xs font-semibold text-[var(--text)] focus:outline-none focus:border-[var(--accent)] w-28 text-center tabular-nums"
              />
              <div className="flex items-center gap-1 flex-wrap">
                {[15, 20, 30, 45, 60].map(mins => (
                  <button
                    key={mins}
                    type="button"
                    onClick={() => setDailyCeilingMinutes(mins)}
                    className="min-h-[44px] py-1 px-3 rounded-xl bg-[var(--surface-sunken)] text-xs font-semibold text-[var(--text-muted)] hover:text-[var(--text)] border border-[var(--line)] tabular-nums"
                  >
                    {mins}m
                  </button>
                ))}
              </div>
            </div>
          </div>

          {/* Doomscroll Risk Toggle */}
          <div className="flex items-center justify-between p-3 rounded-2xl bg-[var(--surface-sunken)] border border-[var(--line)] gap-3">
            <div className="flex flex-col min-w-0">
              <span className="text-xs font-semibold text-[var(--text)]">
                High Doom-scroll Risk
              </span>
              <span className="text-[10px] text-[var(--text-muted)]">
                Warns when approaching ceiling and tracks in dopamine shield
              </span>
            </div>
            <button
              type="button"
              role="switch"
              aria-checked={isDoomscrollRisk}
              aria-label="Toggle high doom-scroll risk"
              onClick={() => setIsDoomscrollRisk(!isDoomscrollRisk)}
              className="min-w-[44px] min-h-[44px] flex items-center justify-center shrink-0"
            >
              <span
                className={`w-11 h-6 rounded-full transition-colors relative flex items-center p-0.5 ${
                  isDoomscrollRisk ? 'bg-[var(--accent)]' : 'bg-[var(--surface)] border border-[var(--line)]'
                }`}
              >
                <span
                  className={`w-5 h-5 rounded-full bg-white transition-transform ${
                    isDoomscrollRisk ? 'translate-x-5' : 'translate-x-0'
                  }`}
                />
              </span>
            </button>
          </div>

          {/* Footer Submit */}
          <div className="pt-2 flex items-center justify-end gap-2">
            <button
              type="button"
              onClick={onClose}
              className="min-h-[44px] py-2.5 px-4 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-xs font-semibold text-[var(--text-muted)] hover:text-[var(--text)]"
            >
              Cancel
            </button>
            <button
              type="submit"
              className="min-h-[44px] py-2.5 px-5 rounded-xl bg-[var(--primary)] text-[var(--on-primary)] text-xs font-semibold hover:opacity-90 transition-opacity flex items-center gap-1.5"
            >
              <Check className="w-3.5 h-3.5" />
              <span>Add App</span>
            </button>
          </div>
        </form>
      </div>
    </div>
  );
};
