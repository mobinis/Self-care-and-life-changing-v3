import React from 'react';
import { useApp } from '../context/AppContext';
import { Plus, X, Clock, Dumbbell, BookOpen, Waves, Wind, Bot, Bell, Download, Sparkles } from 'lucide-react';
import { soundManager } from '../utils/soundHaptics';

interface ActionSheetProps {
  onOpenBreathPacer: () => void;
  onOpenFocusTimer: () => void;
}

export const ActionSheet: React.FC<ActionSheetProps> = ({ onOpenBreathPacer, onOpenFocusTimer }) => {
  const { isActionSheetOpen, setIsActionSheetOpen, setActiveTab, setIsCopilotOpen, setIsExportModalOpen, openQuickAdd } = useApp();

  if (!isActionSheetOpen) return null;

  const handleAction = (action: () => void) => {
    soundManager.playChime('click');
    setIsActionSheetOpen(false);
    action();
  };

  return (
    <div className="fixed inset-0 z-50 flex items-end justify-center bg-black/50 backdrop-blur-sm transition-opacity animate-fade-in">
      {/* Backdrop tap to close */}
      <div className="absolute inset-0" onClick={() => setIsActionSheetOpen(false)} />

      {/* Bottom Sheet Modal */}
      <div className="relative z-10 w-full max-w-lg bg-[var(--surface-card)] border-t border-[var(--border-subtle)] rounded-t-[2rem] p-5 shadow-[var(--shadow-elevated)] transition-colors animate-slide-up max-h-[90vh] overflow-y-auto">
        {/* Grab Handle */}
        <div className="w-12 h-1.5 bg-[var(--border-default)] rounded-full mx-auto mb-3" />

        {/* Sheet Header */}
        <div className="flex items-center justify-between pb-3 border-b border-[var(--border-subtle)]">
          <div className="flex items-center gap-2">
            <span className="w-2.5 h-2.5 rounded-full bg-[var(--accent-amber)] animate-pulse" />
            <h3 className="text-sm font-black text-[var(--text-primary)] uppercase tracking-wider">
              Quick Actions
            </h3>
          </div>
          <button
            onClick={() => setIsActionSheetOpen(false)}
            aria-label="Close action sheet"
            className="w-8 h-8 rounded-full bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] text-[var(--text-muted)] hover:text-[var(--text-primary)] flex items-center justify-center transition-colors active:scale-95"
          >
            <X className="w-4 h-4" />
          </button>
        </div>

        {/* Hero Primary Action: Universal Quick Add */}
        <div className="mt-4">
          <button
            onClick={() => handleAction(() => openQuickAdd())}
            className="w-full flex items-center justify-between p-3.5 rounded-2xl bg-gradient-to-r from-[#EA580C] via-[#F97316] to-[#FB923C] text-white shadow-md shadow-orange-500/25 active:scale-98 transition-transform text-left"
          >
            <div className="flex items-center gap-3">
              <div className="w-10 h-10 rounded-xl bg-white/20 text-white flex items-center justify-center text-lg font-black shrink-0">
                <Plus className="w-6 h-6 stroke-[3]" />
              </div>
              <div>
                <div className="text-sm font-black text-white flex items-center gap-2">
                  <span>Universal Quick Add</span>
                  <span className="text-[9px] px-1.5 py-0.5 rounded-full bg-white text-orange-600 font-extrabold uppercase">Fast</span>
                </div>
                <div className="text-[11px] text-white/90">Instant capture: Task, Time Block, Goal, Habit or Skill</div>
              </div>
            </div>
            <Sparkles className="w-5 h-5 text-amber-200 shrink-0 ml-2" />
          </button>
        </div>

        {/* 2-Column Organized Grid of Core Actions */}
        <div className="grid grid-cols-2 gap-2.5 mt-3.5 pb-2">
          {/* Action 1: Time Block */}
          <button
            onClick={() => handleAction(() => setActiveTab('timeblocking'))}
            className="flex flex-col p-3 rounded-2xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] hover:border-[var(--accent-amber)] active:scale-98 transition-all text-left group"
          >
            <div className="w-9 h-9 rounded-xl bg-amber-100 dark:bg-amber-950/40 text-amber-600 dark:text-amber-400 flex items-center justify-center mb-2 group-hover:scale-105 transition-transform">
              <Clock className="w-5 h-5 stroke-[2.2]" />
            </div>
            <div className="text-xs font-bold text-[var(--text-primary)]">Time Block</div>
            <div className="text-[10px] text-[var(--text-muted)] line-clamp-1 mt-0.5">Plan schedule slots</div>
          </button>

          {/* Action 2: Workout Session */}
          <button
            onClick={() => handleAction(() => setActiveTab('body'))}
            className="flex flex-col p-3 rounded-2xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] hover:border-[var(--accent-blue)] active:scale-98 transition-all text-left group"
          >
            <div className="w-9 h-9 rounded-xl bg-blue-100 dark:bg-blue-950/40 text-blue-600 dark:text-blue-400 flex items-center justify-center mb-2 group-hover:scale-105 transition-transform">
              <Dumbbell className="w-5 h-5 stroke-[2.2]" />
            </div>
            <div className="text-xs font-bold text-[var(--text-primary)]">Log Workout</div>
            <div className="text-[10px] text-[var(--text-muted)] line-clamp-1 mt-0.5">Reps, sets & heatmap</div>
          </button>

          {/* Action 3: Journal & Reflection */}
          <button
            onClick={() => handleAction(() => setActiveTab('reflect'))}
            className="flex flex-col p-3 rounded-2xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] hover:border-[var(--accent-amber)] active:scale-98 transition-all text-left group"
          >
            <div className="w-9 h-9 rounded-xl bg-orange-100 dark:bg-orange-950/40 text-orange-600 dark:text-orange-400 flex items-center justify-center mb-2 group-hover:scale-105 transition-transform">
              <BookOpen className="w-5 h-5 stroke-[2.2]" />
            </div>
            <div className="text-xs font-bold text-[var(--text-primary)]">Reflect & Journal</div>
            <div className="text-[10px] text-[var(--text-muted)] line-clamp-1 mt-0.5">Mood & day check-in</div>
          </button>

          {/* Action 4: Somatic Breath Pacer */}
          <button
            onClick={() => handleAction(() => onOpenBreathPacer())}
            className="flex flex-col p-3 rounded-2xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] hover:border-[var(--accent-sage)] active:scale-98 transition-all text-left group"
          >
            <div className="w-9 h-9 rounded-xl bg-emerald-100 dark:bg-emerald-950/40 text-emerald-600 dark:text-emerald-400 flex items-center justify-center mb-2 group-hover:scale-105 transition-transform">
              <Wind className="w-5 h-5 stroke-[2.2]" />
            </div>
            <div className="text-xs font-bold text-[var(--text-primary)]">Breath Pacer</div>
            <div className="text-[10px] text-[var(--text-muted)] line-clamp-1 mt-0.5">4-4-4-4 box breathing</div>
          </button>

          {/* Action 5: Urge Surfing */}
          <button
            onClick={() => handleAction(() => setActiveTab('urge'))}
            className="flex flex-col p-3 rounded-2xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] hover:border-[var(--accent-coral)] active:scale-98 transition-all text-left group"
          >
            <div className="w-9 h-9 rounded-xl bg-rose-100 dark:bg-rose-950/40 text-rose-600 dark:text-rose-400 flex items-center justify-center mb-2 group-hover:scale-105 transition-transform">
              <Waves className="w-5 h-5 stroke-[2.2]" />
            </div>
            <div className="text-xs font-bold text-[var(--text-primary)]">Urge Surfing</div>
            <div className="text-[10px] text-[var(--text-muted)] line-clamp-1 mt-0.5">Pause & ride the wave</div>
          </button>

          {/* Action 6: On-Device AI Copilot */}
          <button
            onClick={() => handleAction(() => setIsCopilotOpen(true))}
            className="flex flex-col p-3 rounded-2xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] hover:border-[var(--accent-sage)] active:scale-98 transition-all text-left group"
          >
            <div className="w-9 h-9 rounded-xl bg-teal-100 dark:bg-teal-950/40 text-teal-600 dark:text-teal-400 flex items-center justify-center mb-2 group-hover:scale-105 transition-transform">
              <Bot className="w-5 h-5 stroke-[2.2]" />
            </div>
            <div className="text-xs font-bold text-[var(--text-primary)] flex items-center gap-1">
              <span>AI Copilot</span>
              <span className="text-[8px] px-1 py-0.2 rounded bg-teal-200/50 dark:bg-teal-900/50 text-teal-700 dark:text-teal-300 font-mono">Offline</span>
            </div>
            <div className="text-[10px] text-[var(--text-muted)] line-clamp-1 mt-0.5">Local smart tools</div>
          </button>

          {/* Action 7: Smart Reminders */}
          <button
            onClick={() => handleAction(() => setActiveTab('insights'))}
            className="flex flex-col p-3 rounded-2xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] hover:border-[var(--accent-purple)] active:scale-98 transition-all text-left group"
          >
            <div className="w-9 h-9 rounded-xl bg-purple-100 dark:bg-purple-950/40 text-purple-600 dark:text-purple-400 flex items-center justify-center mb-2 group-hover:scale-105 transition-transform">
              <Bell className="w-5 h-5 stroke-[2.2]" />
            </div>
            <div className="text-xs font-bold text-[var(--text-primary)]">Reminders</div>
            <div className="text-[10px] text-[var(--text-muted)] line-clamp-1 mt-0.5">Multi-alert alarms</div>
          </button>

          {/* Action 8: Downloads & Export */}
          <button
            onClick={() => handleAction(() => setIsExportModalOpen(true))}
            className="flex flex-col p-3 rounded-2xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] hover:border-[var(--accent-amber)] active:scale-98 transition-all text-left group"
          >
            <div className="w-9 h-9 rounded-xl bg-stone-100 dark:bg-stone-900 text-stone-600 dark:text-stone-400 flex items-center justify-center mb-2 group-hover:scale-105 transition-transform">
              <Download className="w-5 h-5 stroke-[2.2]" />
            </div>
            <div className="text-xs font-bold text-[var(--text-primary)]">Downloads Hub</div>
            <div className="text-[10px] text-[var(--text-muted)] line-clamp-1 mt-0.5">APK & AI model export</div>
          </button>
        </div>
      </div>
    </div>
  );
};
