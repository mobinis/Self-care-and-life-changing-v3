import React from 'react';
import { useApp } from '../context/AppContext';
import { Moon, Sun, Lock, Zap, Bell, Layers, Bot, Download, Plus } from 'lucide-react';
import { soundManager } from '../utils/soundHaptics';

interface HeaderBarProps {
  // Optional extension props
}

export const HeaderBar: React.FC<HeaderBarProps> = () => {
  const {
    state,
    level,
    currentXp,
    neededXp,
    rankTitle,
    toggleTheme,
    toggleLowEnergy,
    lockNow,
    activeReminders,
    setIsReminderModalOpen,
    variantConfig,
    setIsVariantModalOpen,
    setIsCopilotOpen,
    setIsExportModalOpen,
    openQuickAdd
  } = useApp();

  const progressPercent = Math.min(100, Math.round((currentXp / neededXp) * 100));

  return (
    <header className="flex flex-col gap-3 p-4 rounded-3xl bg-[var(--surface-card)] border border-[var(--border-subtle)] shadow-[var(--shadow-card)] transition-colors">
      {/* Profile & Controls */}
      <div className="flex items-center justify-between gap-2">
        <div className="flex items-center gap-3">
          <div className="w-11 h-11 rounded-2xl bg-[var(--accent-sage-light)] text-[var(--accent-sage)] border border-[var(--accent-sage)]/30 flex items-center justify-center text-xl font-bold shadow-xs">
            🌱
          </div>
          <div>
            <div className="flex items-center gap-2">
              <h1 className="text-base font-extrabold tracking-tight text-[var(--text-primary)]">
                {variantConfig.appName}
              </h1>
              <button
                onClick={() => {
                  soundManager.playChime('click');
                  setIsVariantModalOpen(true);
                }}
                className="text-[10px] font-bold px-2 py-0.5 rounded-full bg-[var(--surface-card-warm)] text-[var(--accent-sage)] border border-[var(--border-subtle)] hover:bg-[var(--accent-sage-light)] flex items-center gap-1 transition-all"
                title="Switch Variant / View Hardware Storage"
              >
                <Layers className="w-3 h-3" />
                <span>{variantConfig.variantId.toUpperCase()}</span>
              </button>
              <span className="text-xs font-bold px-2 py-0.5 rounded-full bg-[var(--accent-amber-light)] text-[var(--accent-amber)] border border-[var(--accent-amber)]/30">
                Lv.{level}
              </span>
            </div>
            <p className="text-xs font-medium text-[var(--text-muted)] flex items-center gap-1.5 mt-0.5">
              <span>{rankTitle}</span>
              <span>•</span>
              <span className="text-[var(--accent-amber)] font-semibold">🔥 {state.dailyThreeStreak.cur} Day Streak</span>
            </p>
          </div>
        </div>

        <div className="flex items-center gap-1.5 flex-wrap justify-end">
          {/* Universal Quick Add Button */}
          <button
            onClick={() => {
              soundManager.playChime('click');
              openQuickAdd();
            }}
            title="Universal Quick Add (Tasks, Blocks, Goals, Habits) [Q]"
            className="flex items-center gap-1.5 px-3 py-1.5 min-h-[44px] rounded-xl bg-[var(--accent-sage)] text-white hover:opacity-90 text-xs font-bold shadow-xs transition-all active:scale-95"
          >
            <Plus className="w-4 h-4 stroke-[2.5]" />
            <span className="hidden sm:inline">Add</span>
          </button>

          {/* Carrot-Coins */}
          <div className="flex items-center gap-1 px-2.5 py-1.5 min-h-[44px] rounded-xl bg-[var(--accent-amber-light)] border border-[var(--accent-amber)]/30 text-[var(--accent-amber)] text-xs font-extrabold">
            <span>🪙</span>
            <span>{state.coins}</span>
          </div>

          {/* Adaptive Reminder Notification Bell */}
          <button
            onClick={() => {
              soundManager.playChime('click');
              setIsReminderModalOpen(true);
            }}
            title="Adaptive Reminders & Mindful Cues"
            className="relative w-11 h-11 rounded-xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] text-[var(--text-secondary)] hover:text-[var(--text-primary)] hover:border-[var(--border-default)] transition-colors active:scale-95 flex items-center justify-center"
          >
            <Bell className="w-4 h-4" />
            {activeReminders.length > 0 && (
              <span className="absolute -top-1 -right-1 w-4 h-4 rounded-full bg-[var(--accent-amber)] text-white text-[9px] font-black flex items-center justify-center animate-pulse">
                {activeReminders.length > 9 ? '9+' : activeReminders.length}
              </span>
            )}
          </button>

          {/* Low Energy Mode button */}
          <button
            onClick={toggleLowEnergy}
            title={state.lowEnergyMode ? 'Low-Energy Mode Active' : 'Switch to Low-Energy Mode'}
            className={`w-11 h-11 rounded-xl border text-sm transition-all flex items-center justify-center active:scale-95 ${
              state.lowEnergyMode
                ? 'bg-[var(--accent-sage-light)] border-[var(--accent-sage)] text-[var(--accent-sage)] font-bold'
                : 'bg-[var(--surface-card-warm)] border-[var(--border-subtle)] text-[var(--text-muted)] hover:text-[var(--text-primary)]'
            }`}
          >
            <Zap className="w-4 h-4" />
          </button>

          {/* On-Device AI Copilot */}
          <button
            onClick={() => {
              soundManager.playChime('click');
              setIsCopilotOpen(true);
            }}
            title="On-Device AI Copilot & Offline Tools"
            className="w-11 h-11 rounded-xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] text-[var(--accent-sage)] hover:border-[var(--accent-sage)] transition-colors active:scale-95 flex items-center justify-center"
          >
            <Bot className="w-4 h-4" />
          </button>

          {/* Downloads & AI Hub */}
          <button
            onClick={() => {
              soundManager.playChime('click');
              setIsExportModalOpen(true);
            }}
            title="Downloads Hub: APK, AI Models & Suggestions"
            className="w-11 h-11 rounded-xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] text-[var(--accent-amber)] hover:border-[var(--accent-amber)] transition-colors active:scale-95 flex items-center justify-center"
          >
            <Download className="w-4 h-4" />
          </button>

          {/* Theme Toggle */}
          <button
            onClick={toggleTheme}
            title={state.isDarkMode ? 'Switch to Warm Sunlit Light Theme' : 'Switch to Coordinated Dark Alternative'}
            className="w-11 h-11 rounded-xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] text-[var(--text-secondary)] hover:text-[var(--text-primary)] hover:border-[var(--border-default)] transition-colors active:scale-95 flex items-center justify-center"
          >
            {state.isDarkMode ? <Sun className="w-4 h-4 text-[var(--accent-amber)]" /> : <Moon className="w-4 h-4 text-[var(--accent-sage)]" />}
          </button>

          {/* PIN Lock button if enabled */}
          {state.pinLockEnabled && (
            <button
              onClick={lockNow}
              title="Lock with PIN"
              className="w-11 h-11 rounded-xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] text-[var(--accent-amber)] hover:border-[var(--accent-amber)] transition-colors active:scale-95 flex items-center justify-center"
            >
              <Lock className="w-4 h-4" />
            </button>
          )}
        </div>
      </div>

      {/* XP Strip */}
      <div className="flex items-center gap-3 px-3.5 py-2 rounded-xl bg-[var(--bg-canvas-subtle)] border border-[var(--border-subtle)]">
        <span className="text-[11px] font-bold text-[var(--accent-amber)] whitespace-nowrap">
          XP {currentXp} / {neededXp}
        </span>
        <div className="flex-1 h-2 rounded-full bg-[var(--border-subtle)] overflow-hidden">
          <div
            className="h-full rounded-full bg-gradient-to-r from-[var(--accent-sage)] to-[var(--accent-amber)] transition-all duration-300"
            style={{ width: `${progressPercent}%` }}
          />
        </div>
        <span className="text-[10px] font-medium text-[var(--text-muted)] tabular-nums">
          {progressPercent}%
        </span>
      </div>
    </header>
  );
};
