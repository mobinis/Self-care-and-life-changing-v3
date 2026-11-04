import React from 'react';
import { useApp } from '../context/AppContext';
import { CheckCircle2, Heart, Waves, Wind, Timer, X } from 'lucide-react';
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
    <div className="fixed inset-0 z-50 flex items-end justify-center bg-black/60 backdrop-blur-xs transition-opacity animate-fade-in">
      {/* Backdrop tap to close */}
      <div className="absolute inset-0" onClick={() => setIsActionSheetOpen(false)} />

      {/* Bottom Sheet */}
      <div className="relative z-10 w-full max-w-lg bg-[var(--surface-card)] border-t border-[var(--border-subtle)] rounded-t-3xl p-5 shadow-[var(--shadow-elevated)] transition-colors animate-slide-up">
        <div className="flex items-center justify-between pb-3 border-b border-[var(--border-subtle)]">
          <div className="flex items-center gap-2">
            <span className="w-2.5 h-2.5 rounded-full bg-[var(--accent-amber)] animate-pulse" />
            <h3 className="text-sm font-black text-[var(--text-primary)] uppercase tracking-wider">
              Quick Action Sheet
            </h3>
          </div>
          <button
            onClick={() => setIsActionSheetOpen(false)}
            className="w-9 h-9 rounded-full bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] text-[var(--text-muted)] hover:text-[var(--text-primary)] flex items-center justify-center transition-colors active:scale-95"
          >
            <X className="w-4 h-4" />
          </button>
        </div>

        <div className="grid grid-cols-1 gap-2.5 mt-4">
          {/* Action 00: Universal Quick Add */}
          <button
            onClick={() => handleAction(() => openQuickAdd())}
            className="flex items-center gap-3.5 p-3 rounded-2xl bg-[var(--accent-sage)] text-white text-left transition-all active:scale-98 shadow-sm hover:opacity-95"
          >
            <div className="w-10 h-10 rounded-xl bg-white/20 text-white flex items-center justify-center shrink-0">
              <span className="text-xl">⚡</span>
            </div>
            <div>
              <div className="text-xs font-bold text-white flex items-center gap-1.5">
                <span>Universal Quick Add</span>
                <span className="text-[9px] px-1.5 py-0.2 rounded-md bg-white text-[var(--accent-sage)] font-bold">New</span>
              </div>
              <div className="text-[11px] text-white/80">Instant capture: Task, Time Block, Goal, Habit or Skill</div>
            </div>
          </button>

          {/* Action 0: On-Device AI Copilot */}
          <button
            onClick={() => handleAction(() => setIsCopilotOpen(true))}
            className="flex items-center gap-3.5 p-3 rounded-2xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] hover:border-[var(--accent-sage)] text-left transition-all active:scale-98"
          >
            <div className="w-10 h-10 rounded-xl bg-[var(--accent-sage-light)] text-[var(--accent-sage)] flex items-center justify-center shrink-0">
              <span className="text-xl">🤖</span>
            </div>
            <div>
              <div className="text-xs font-bold text-[var(--text-primary)] flex items-center gap-1.5">
                <span>On-Device AI Copilot</span>
                <span className="text-[9px] px-1.5 py-0.2 rounded-md bg-[var(--accent-sage-light)] text-[var(--accent-sage)] font-mono">100% Offline</span>
              </div>
              <div className="text-[11px] text-[var(--text-muted)]">Autonomous offline tool calling (WASM / WebGPU)</div>
            </div>
          </button>

          {/* Action 0b: Downloads & Cloud Hub */}
          <button
            onClick={() => handleAction(() => setIsExportModalOpen(true))}
            className="flex items-center gap-3.5 p-3 rounded-2xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] hover:border-[var(--accent-amber)] text-left transition-all active:scale-98"
          >
            <div className="w-10 h-10 rounded-xl bg-[var(--accent-amber-light)] text-[var(--accent-amber)] flex items-center justify-center shrink-0">
              <span className="text-xl">📥</span>
            </div>
            <div>
              <div className="text-xs font-bold text-[var(--text-primary)] flex items-center gap-1.5">
                <span>Downloads, AI Models & Blueprints</span>
                <span className="text-[9px] px-1.5 py-0.2 rounded-md bg-[var(--accent-amber-light)] text-[var(--accent-amber)] font-mono">Export</span>
              </div>
              <div className="text-[11px] text-[var(--text-muted)]">Download APK, change AI models & export AI suggestions</div>
            </div>
          </button>

          {/* Action 1: Log Workout */}
          <button
            onClick={() => handleAction(() => setActiveTab('body'))}
            className="flex items-center gap-3.5 p-3 rounded-2xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] hover:border-[var(--accent-blue)] text-left transition-all active:scale-98"
          >
            <div className="w-10 h-10 rounded-xl bg-[#EBF4FA] dark:bg-[#1E2830] text-[var(--accent-blue)] flex items-center justify-center shrink-0">
              <span className="text-xl">🏋️</span>
            </div>
            <div>
              <div className="text-xs font-bold text-[var(--text-primary)]">Log Calisthenics Workout</div>
              <div className="text-[11px] text-[var(--text-muted)]">Rep/set logger, muscle heatmap & rest timers</div>
            </div>
          </button>

          {/* Action 2: Add Time Block */}
          <button
            onClick={() => handleAction(() => setActiveTab('today'))}
            className="flex items-center gap-3.5 p-3 rounded-2xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] hover:border-[var(--accent-sage)] text-left transition-all active:scale-98"
          >
            <div className="w-10 h-10 rounded-xl bg-[var(--accent-sage-light)] text-[var(--accent-sage)] flex items-center justify-center shrink-0">
              <span className="text-xl">⏱️</span>
            </div>
            <div>
              <div className="text-xs font-bold text-[var(--text-primary)]">Add Energy Time Block</div>
              <div className="text-[11px] text-[var(--text-muted)]">Hourly blocks, proportional timeline & task engine</div>
            </div>
          </button>

          {/* Action 3: Quick Journal Entry */}
          <button
            onClick={() => handleAction(() => setActiveTab('reflect'))}
            className="flex items-center gap-3.5 p-3 rounded-2xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] hover:border-[var(--accent-amber)] text-left transition-all active:scale-98"
          >
            <div className="w-10 h-10 rounded-xl bg-[var(--accent-amber-light)] text-[var(--accent-amber)] flex items-center justify-center shrink-0">
              <span className="text-xl">✍️</span>
            </div>
            <div>
              <div className="text-xs font-bold text-[var(--text-primary)]">Quick Journal & Reflection</div>
              <div className="text-[11px] text-[var(--text-muted)]">Daily mood check-in & line-height 1.6 journal</div>
            </div>
          </button>

          {/* Action 4: Log Distraction / Friction Gate */}
          <button
            onClick={() => handleAction(() => setActiveTab('urge'))}
            className="flex items-center gap-3.5 p-3 rounded-2xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] hover:border-[var(--accent-coral)] text-left transition-all active:scale-98"
          >
            <div className="w-10 h-10 rounded-xl bg-[#FAECE8] dark:bg-[#36211B] text-[var(--accent-coral)] flex items-center justify-center shrink-0">
              <span className="text-xl">🛑</span>
            </div>
            <div>
              <div className="text-xs font-bold text-[var(--text-primary)]">Log Distraction / Friction Gate</div>
              <div className="text-[11px] text-[var(--text-muted)]">30-second pause gate & steady urge surfer wave</div>
            </div>
          </button>

          {/* Action 5: Set Multi-Day Alarm */}
          <button
            onClick={() => handleAction(() => setActiveTab('insights'))}
            className="flex items-center gap-3.5 p-3 rounded-2xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] hover:border-[var(--accent-purple)] text-left transition-all active:scale-98"
          >
            <div className="w-10 h-10 rounded-xl bg-[#F5EEF8] dark:bg-[#2D2330] text-[var(--accent-purple)] flex items-center justify-center shrink-0">
              <span className="text-xl">⏰</span>
            </div>
            <div>
              <div className="text-xs font-bold text-[var(--text-primary)]">Set Multi-Day Alarm Schedule</div>
              <div className="text-[11px] text-[var(--text-muted)]">Multi-alert times, interval gaps & target deadlines</div>
            </div>
          </button>

          {/* Somatic Box Breathing Option */}
          <button
            onClick={() => handleAction(() => onOpenBreathPacer())}
            className="flex items-center gap-3.5 p-3 rounded-2xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] hover:border-[var(--accent-sage)] text-left transition-all active:scale-98"
          >
            <div className="w-10 h-10 rounded-xl bg-[var(--accent-sage-light)] text-[var(--accent-sage)] flex items-center justify-center shrink-0">
              <Wind className="w-5 h-5" />
            </div>
            <div>
              <div className="text-xs font-bold text-[var(--text-primary)]">Somatic Box Breathing</div>
              <div className="text-[11px] text-[var(--text-muted)]">Visual 4-4-4-4 autonomic vagal calming</div>
            </div>
          </button>
        </div>
      </div>
    </div>
  );
};
