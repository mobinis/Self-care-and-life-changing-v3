import React, { useState, useRef, useEffect } from 'react';
import { useApp } from '../context/AppContext';
import { Moon, Sun, Lock, Zap, Bell, Layers, Bot, Download, Plus, MoreHorizontal, X } from 'lucide-react';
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

  const [isMenuOpen, setIsMenuOpen] = useState(false);
  const menuRef = useRef<HTMLDivElement>(null);

  // Close menu when clicking outside
  useEffect(() => {
    const handleClickOutside = (e: MouseEvent) => {
      if (menuRef.current && !menuRef.current.contains(e.target as Node)) {
        setIsMenuOpen(false);
      }
    };
    if (isMenuOpen) {
      document.addEventListener('mousedown', handleClickOutside);
    }
    return () => document.removeEventListener('mousedown', handleClickOutside);
  }, [isMenuOpen]);

  const progressPercent = Math.min(100, Math.round((currentXp / neededXp) * 100));

  return (
    <header className="relative z-30 flex flex-col gap-2 p-3.5 sm:p-4 rounded-3xl bg-[var(--surface-card)] border border-[var(--border-subtle)] shadow-[var(--shadow-card)] transition-colors">
      {/* Top Single Row Bar */}
      <div className="flex items-center justify-between gap-3">
        {/* Brand & Identity Lockup */}
        <div className="flex items-center gap-2.5 min-w-0">
          <div className="w-10 h-10 rounded-2xl bg-[var(--accent-amber-light)] text-[var(--accent-amber)] border border-[var(--accent-amber)]/25 flex items-center justify-center text-lg font-black shadow-xs shrink-0">
            {/* Stylized Lotus Bloom */}
            <span className="text-xl leading-none select-none">🪷</span>
          </div>
          <div className="min-w-0">
            <div className="flex items-center gap-1.5 flex-nowrap">
              <h1 className="text-base sm:text-lg font-black tracking-tight text-[var(--text-primary)] whitespace-nowrap">
                BloomQuest
              </h1>
              <span className="text-[10px] font-bold px-1.5 py-0.5 rounded-full bg-[var(--accent-amber-light)] text-[var(--accent-amber)] border border-[var(--accent-amber)]/30 shrink-0">
                Lv.{level}
              </span>
            </div>
            <p className="text-[11px] font-medium text-[var(--text-muted)] flex items-center gap-1.5 truncate">
              <span className="truncate max-w-[90px] xs:max-w-none">{rankTitle}</span>
              <span>•</span>
              <span className="text-[var(--accent-amber)] font-bold shrink-0">🔥 {state.dailyThreeStreak.cur}d</span>
            </p>
          </div>
        </div>

        {/* Right Action Icons (Strict 1-Row, Balanced Touch Targets) */}
        <div className="flex items-center gap-1.5 shrink-0" ref={menuRef}>
          {/* Carrot-Coins Pill */}
          <div className="hidden xs:flex items-center gap-1 px-2.5 py-1.5 min-h-[40px] rounded-xl bg-[var(--accent-amber-light)] border border-[var(--accent-amber)]/25 text-[var(--accent-amber)] text-xs font-black">
            <span>🪙</span>
            <span>{state.coins}</span>
          </div>

          {/* Quick Add Button */}
          <button
            onClick={() => {
              soundManager.playChime('click');
              openQuickAdd();
            }}
            title="Quick Add (Tasks, Time Blocks, Goals, Habits) [Q]"
            aria-label="Universal Quick Add"
            className="w-10 h-10 rounded-xl bg-[var(--accent-amber)] text-white hover:opacity-95 transition-all active:scale-95 flex items-center justify-center shadow-xs"
          >
            <Plus className="w-5 h-5 stroke-[2.6]" />
          </button>

          {/* Adaptive Reminder Notification Bell */}
          <button
            onClick={() => {
              soundManager.playChime('click');
              setIsReminderModalOpen(true);
            }}
            title="Adaptive Reminders & Mindful Cues"
            aria-label="Notifications"
            className="relative w-10 h-10 rounded-xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] text-[var(--text-secondary)] hover:text-[var(--text-primary)] hover:border-[var(--border-default)] transition-colors active:scale-95 flex items-center justify-center"
          >
            <Bell className="w-4 h-4" />
            {activeReminders.length > 0 && (
              <span className="absolute -top-1 -right-1 w-4 h-4 rounded-full bg-[var(--accent-amber)] text-white text-[9px] font-black flex items-center justify-center animate-pulse">
                {activeReminders.length > 9 ? '9+' : activeReminders.length}
              </span>
            )}
          </button>

          {/* Theme Toggle Button */}
          <button
            onClick={toggleTheme}
            title={state.isDarkMode ? 'Switch to Warm Sunlit Light Theme' : 'Switch to Coordinated Dark Alternative'}
            aria-label="Toggle Theme"
            className="w-10 h-10 rounded-xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] text-[var(--text-secondary)] hover:text-[var(--text-primary)] hover:border-[var(--border-default)] transition-colors active:scale-95 flex items-center justify-center"
          >
            {state.isDarkMode ? <Sun className="w-4 h-4 text-[var(--accent-amber)]" /> : <Moon className="w-4 h-4 text-[var(--accent-sage)]" />}
          </button>

          {/* More Utilities Menu Trigger */}
          <div className="relative">
            <button
              onClick={() => {
                soundManager.playChime('click');
                setIsMenuOpen(prev => !prev);
              }}
              title="More Utilities & Tools"
              aria-label="More Options"
              className={`w-10 h-10 rounded-xl border transition-all active:scale-95 flex items-center justify-center ${
                isMenuOpen
                  ? 'bg-[var(--accent-sage-light)] border-[var(--accent-sage)] text-[var(--accent-sage)]'
                  : 'bg-[var(--surface-card-warm)] border-[var(--border-subtle)] text-[var(--text-secondary)] hover:text-[var(--text-primary)]'
              }`}
            >
              <MoreHorizontal className="w-4 h-4" />
            </button>

            {/* Elegant Utilities Dropdown Popover */}
            {isMenuOpen && (
              <div className="absolute right-0 top-12 w-64 p-2 rounded-2xl bg-[var(--surface-card)] border border-[var(--border-default)] shadow-[var(--shadow-elevated)] z-50 animate-fade-in flex flex-col gap-1">
                <div className="px-3 py-1.5 text-[11px] font-black uppercase tracking-wider text-[var(--text-muted)] flex items-center justify-between border-b border-[var(--border-subtle)]">
                  <span>Sanctuary Tools</span>
                  <button
                    onClick={() => setIsMenuOpen(false)}
                    className="p-1 text-[var(--text-muted)] hover:text-[var(--text-primary)]"
                  >
                    <X className="w-3.5 h-3.5" />
                  </button>
                </div>

                {/* Low Energy Mode */}
                <button
                  onClick={() => {
                    toggleLowEnergy();
                    setIsMenuOpen(false);
                  }}
                  className="flex items-center gap-2.5 px-3 py-2 rounded-xl text-left text-xs font-bold text-[var(--text-primary)] hover:bg-[var(--surface-card-warm)] transition-colors"
                >
                  <Zap className={`w-4 h-4 ${state.lowEnergyMode ? 'text-[var(--accent-amber)]' : 'text-[var(--text-muted)]'}`} />
                  <div className="flex-1">
                    <div>{state.lowEnergyMode ? 'Disable Low-Energy' : 'Low-Energy Mode'}</div>
                    <div className="text-[10px] font-normal text-[var(--text-muted)]">Focus only on essential daily habits</div>
                  </div>
                </button>

                {/* On-Device AI Copilot */}
                <button
                  onClick={() => {
                    soundManager.playChime('click');
                    setIsCopilotOpen(true);
                    setIsMenuOpen(false);
                  }}
                  className="flex items-center gap-2.5 px-3 py-2 rounded-xl text-left text-xs font-bold text-[var(--text-primary)] hover:bg-[var(--surface-card-warm)] transition-colors"
                >
                  <Bot className="w-4 h-4 text-[var(--accent-sage)]" />
                  <div className="flex-1">
                    <div className="flex items-center gap-1.5">
                      <span>Offline AI Copilot</span>
                      <span className="text-[9px] px-1 py-0.2 rounded bg-[var(--accent-sage-light)] text-[var(--accent-sage)] font-mono font-bold">WASM</span>
                    </div>
                    <div className="text-[10px] font-normal text-[var(--text-muted)]">Local diagnostic & schedule planner</div>
                  </div>
                </button>

                {/* Downloads & APK Hub */}
                <button
                  onClick={() => {
                    soundManager.playChime('click');
                    setIsExportModalOpen(true);
                    setIsMenuOpen(false);
                  }}
                  className="flex items-center gap-2.5 px-3 py-2 rounded-xl text-left text-xs font-bold text-[var(--text-primary)] hover:bg-[var(--surface-card-warm)] transition-colors"
                >
                  <Download className="w-4 h-4 text-[var(--accent-amber)]" />
                  <div className="flex-1">
                    <div>Downloads & APK Hub</div>
                    <div className="text-[10px] font-normal text-[var(--text-muted)]">Android APK packages & AI models</div>
                  </div>
                </button>

                {/* Variant Switcher */}
                <button
                  onClick={() => {
                    soundManager.playChime('click');
                    setIsVariantModalOpen(true);
                    setIsMenuOpen(false);
                  }}
                  className="flex items-center gap-2.5 px-3 py-2 rounded-xl text-left text-xs font-bold text-[var(--text-primary)] hover:bg-[var(--surface-card-warm)] transition-colors"
                >
                  <Layers className="w-4 h-4 text-[var(--accent-blue)]" />
                  <div className="flex-1">
                    <div>Profile Variant: {variantConfig.variantId.toUpperCase()}</div>
                    <div className="text-[10px] font-normal text-[var(--text-muted)]">Manage hardware persistence tiers</div>
                  </div>
                </button>

                {/* Lock with PIN (if enabled) */}
                {state.pinLockEnabled && (
                  <button
                    onClick={() => {
                      setIsMenuOpen(false);
                      lockNow();
                    }}
                    className="flex items-center gap-2.5 px-3 py-2 rounded-xl text-left text-xs font-bold text-[var(--accent-coral)] hover:bg-[var(--surface-card-warm)] transition-colors"
                  >
                    <Lock className="w-4 h-4" />
                    <div>Lock Sanctuary Now</div>
                  </button>
                )}
              </div>
            )}
          </div>
        </div>
      </div>

      {/* Sleek Integrated XP Progress Line */}
      <div className="flex items-center gap-2.5 px-1 pt-1">
        <span className="text-[10px] font-bold text-[var(--text-muted)] tracking-wider uppercase shrink-0">
          Level {level}
        </span>
        <div className="flex-1 h-1.5 rounded-full bg-[var(--border-subtle)] overflow-hidden">
          <div
            className="h-full rounded-full bg-gradient-to-r from-[var(--accent-sage)] to-[var(--accent-amber)] transition-all duration-300"
            style={{ width: `${progressPercent}%` }}
          />
        </div>
        <span className="text-[10px] font-mono font-bold text-[var(--accent-amber)] tabular-nums shrink-0">
          {currentXp}/{neededXp} XP
        </span>
      </div>
    </header>
  );
};
