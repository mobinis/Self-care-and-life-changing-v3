import React from 'react';
import { useApp } from '../context/AppContext';
import { Plus, X, Clock, Dumbbell, BookOpen, Waves, Wind, Bot, Bell, Download } from 'lucide-react';
import { soundManager } from '../utils/soundHaptics';

interface ActionSheetProps {
  onOpenBreathPacer: () => void;
  onOpenFocusTimer: () => void;
}

export const ActionSheet: React.FC<ActionSheetProps> = ({ onOpenBreathPacer, onOpenFocusTimer: _onOpenFocusTimer }) => {
  const {
    isActionSheetOpen,
    setIsActionSheetOpen,
    setActiveTab,
    setIsCopilotOpen,
    setIsExportModalOpen,
    openQuickAdd
  } = useApp();

  if (!isActionSheetOpen) return null;

  const handleAction = (action: () => void) => {
    soundManager.playChime('click');
    setIsActionSheetOpen(false);
    action();
  };

  return (
    <div className="fixed inset-0 z-50 flex items-end justify-center bg-black/50 transition-opacity animate-fade-in">
      {/* Backdrop tap to close */}
      <div className="absolute inset-0" onClick={() => setIsActionSheetOpen(false)} />

      {/* Bottom Sheet Modal */}
      <div
        role="dialog"
        aria-modal="true"
        aria-label="Quick Actions"
        className="relative z-10 w-full max-w-lg bg-[var(--surface-raised)] border-t border-x border-[var(--line)] rounded-t-[16px] p-4 sm:p-5 transition-colors animate-slide-up max-h-[90vh] overflow-y-auto"
      >
        {/* Grab Handle */}
        <div className="w-10 h-1 bg-[var(--line-strong)] rounded-full mx-auto mb-3" />

        {/* Sheet Header */}
        <div className="flex items-center justify-between pb-3 border-b border-[var(--line)]">
          <h3 className="text-base font-medium text-[var(--text)]">Quick Actions</h3>
          <button
            type="button"
            onClick={() => setIsActionSheetOpen(false)}
            aria-label="Close action sheet"
            className="min-w-[44px] min-h-[44px] w-11 h-11 rounded-[10px] bg-[var(--surface-sunken)] border border-[var(--line)] text-[var(--text-2)] hover:text-[var(--text)] flex items-center justify-center transition-colors"
          >
            <X className="w-4 h-4 stroke-[1.75]" />
          </button>
        </div>

        {/* Primary Action: Universal Quick Add */}
        <div className="mt-4">
          <button
            type="button"
            onClick={() => handleAction(() => openQuickAdd())}
            className="w-full min-h-[56px] flex items-center gap-3 p-3.5 rounded-xl bg-[var(--primary)] text-[var(--on-primary)] hover:opacity-90 transition-opacity text-left"
          >
            <div className="w-9 h-9 rounded-[10px] border border-current/20 flex items-center justify-center shrink-0">
              <Plus className="w-5 h-5 stroke-[2]" />
            </div>
            <div className="min-w-0 flex-1">
              <div className="text-sm font-medium">Universal Quick Add</div>
              <div className="text-xs opacity-80 truncate">
                Capture a task, time block, goal, habit, or skill
              </div>
            </div>
          </button>
        </div>

        {/* 2-Column Organized Grid of Core Actions */}
        <div className="grid grid-cols-2 gap-2.5 mt-3 pb-2">
          <button
            type="button"
            onClick={() => handleAction(() => setActiveTab('timeblocking'))}
            className="min-h-[76px] flex flex-col justify-between p-3 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] hover:border-[var(--line-strong)] transition-colors text-left"
          >
            <Clock className="w-5 h-5 stroke-[1.75] text-[var(--text)] mb-2" />
            <div>
              <div className="text-xs font-medium text-[var(--text)]">Time Block</div>
              <div className="text-[11px] text-[var(--text-2)] truncate mt-0.5">Plan schedule slots</div>
            </div>
          </button>

          <button
            type="button"
            onClick={() => handleAction(() => setActiveTab('body'))}
            className="min-h-[76px] flex flex-col justify-between p-3 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] hover:border-[var(--line-strong)] transition-colors text-left"
          >
            <Dumbbell className="w-5 h-5 stroke-[1.75] text-[var(--text)] mb-2" />
            <div>
              <div className="text-xs font-medium text-[var(--text)]">Log Workout</div>
              <div className="text-[11px] text-[var(--text-2)] truncate mt-0.5">Reps, sets & recovery</div>
            </div>
          </button>

          <button
            type="button"
            onClick={() => handleAction(() => setActiveTab('reflect'))}
            className="min-h-[76px] flex flex-col justify-between p-3 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] hover:border-[var(--line-strong)] transition-colors text-left"
          >
            <BookOpen className="w-5 h-5 stroke-[1.75] text-[var(--text)] mb-2" />
            <div>
              <div className="text-xs font-medium text-[var(--text)]">Reflect & Journal</div>
              <div className="text-[11px] text-[var(--text-2)] truncate mt-0.5">Mood & day review</div>
            </div>
          </button>

          <button
            type="button"
            onClick={() => handleAction(() => onOpenBreathPacer())}
            className="min-h-[76px] flex flex-col justify-between p-3 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] hover:border-[var(--line-strong)] transition-colors text-left"
          >
            <Wind className="w-5 h-5 stroke-[1.75] text-[var(--text)] mb-2" />
            <div>
              <div className="text-xs font-medium text-[var(--text)]">Breath Pacer</div>
              <div className="text-[11px] text-[var(--text-2)] truncate mt-0.5">Cyclic sighing, coherence & box</div>
            </div>
          </button>

          <button
            type="button"
            onClick={() => handleAction(() => setActiveTab('urge'))}
            className="min-h-[76px] flex flex-col justify-between p-3 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] hover:border-[var(--line-strong)] transition-colors text-left"
          >
            <Waves className="w-5 h-5 stroke-[1.75] text-[var(--text)] mb-2" />
            <div>
              <div className="text-xs font-medium text-[var(--text)]">Urge Surfing</div>
              <div className="text-[11px] text-[var(--text-2)] truncate mt-0.5">Pause & wait out urges</div>
            </div>
          </button>

          <button
            type="button"
            onClick={() => handleAction(() => setIsCopilotOpen(true))}
            className="min-h-[76px] flex flex-col justify-between p-3 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] hover:border-[var(--line-strong)] transition-colors text-left"
          >
            <Bot className="w-5 h-5 stroke-[1.75] text-[var(--text)] mb-2" />
            <div>
              <div className="text-xs font-medium text-[var(--text)]">Offline Assistant</div>
              <div className="text-[11px] text-[var(--text-2)] truncate mt-0.5">Local notes & planner</div>
            </div>
          </button>

          <button
            type="button"
            onClick={() => handleAction(() => setActiveTab('insights'))}
            className="min-h-[76px] flex flex-col justify-between p-3 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] hover:border-[var(--line-strong)] transition-colors text-left"
          >
            <Bell className="w-5 h-5 stroke-[1.75] text-[var(--text)] mb-2" />
            <div>
              <div className="text-xs font-medium text-[var(--text)]">Reminders & Alarms</div>
              <div className="text-[11px] text-[var(--text-2)] truncate mt-0.5">Review active schedules</div>
            </div>
          </button>

          <button
            type="button"
            onClick={() => handleAction(() => setIsExportModalOpen(true))}
            className="min-h-[76px] flex flex-col justify-between p-3 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] hover:border-[var(--line-strong)] transition-colors text-left"
          >
            <Download className="w-5 h-5 stroke-[1.75] text-[var(--text)] mb-2" />
            <div>
              <div className="text-xs font-medium text-[var(--text)]">Downloads Hub</div>
              <div className="text-[11px] text-[var(--text-2)] truncate mt-0.5">Offline app, source & backups</div>
            </div>
          </button>
        </div>
      </div>
    </div>
  );
};
