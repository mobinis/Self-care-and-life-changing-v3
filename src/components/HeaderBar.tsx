import React, { useState, useRef, useEffect } from 'react';
import { useApp } from '../context/AppContext';
import {
  Moon,
  Sun,
  Lock,
  Zap,
  Bell,
  Layers,
  Bot,
  Download,
  MoreHorizontal,
  X,
  ChevronLeft,
  Settings,
  Shield,
  Smartphone
} from 'lucide-react';
import { soundManager } from '../utils/soundHaptics';

interface HeaderBarProps {
  // Optional extension props
}

interface ScreenMeta {
  title: string;
  subtitle: string;
  emoji: string;
}

export const HeaderBar: React.FC<HeaderBarProps> = () => {
  const {
    state,
    level,
    currentXp,
    neededXp,
    rankTitle,
    activeTab,
    setActiveTab,
    toggleTheme,
    toggleLowEnergy,
    mvdModeEnabled,
    toggleMvdMode,
    lockNow,
    activeReminders,
    setIsReminderModalOpen,
    variantConfig,
    setIsVariantModalOpen,
    setIsCopilotOpen,
    setIsExportModalOpen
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

  // Determine current screen metadata for non-today views
  const getScreenMeta = (): ScreenMeta => {
    switch (activeTab) {
      case 'timeblocking':
        return {
          title: 'Time Blocking',
          subtitle: 'Planned vs Actual • 24h Timeline',
          emoji: '⏱️'
        };
      case 'growth':
      case 'skills':
      case 'learn':
      case 'books':
      case 'videos':
      case 'studio':
      case 'body':
      case 'workout':
        return {
          title: 'Growth Lab',
          subtitle: 'Equilibrium, Skills & Roadmaps',
          emoji: '🌱'
        };
      case 'reflect':
      case 'journal':
        return {
          title: 'Reflect & Journal',
          subtitle: 'Mindful Introspection & Sanctuary Log',
          emoji: '🪞'
        };
      case 'insights':
      case 'stats':
        return {
          title: 'Insights & Analytics',
          subtitle: 'Personal Trends & Equilibrium Metrics',
          emoji: '📊'
        };
      case 'urge':
        return {
          title: 'Urge Surfing',
          subtitle: 'Mindful Craving Regulation & Wave Timer',
          emoji: '🌊'
        };
      case 'settings':
        return {
          title: 'Settings & Controls',
          subtitle: 'Personalize, safeguard, and calibrate your sanctuary',
          emoji: '⚙️'
        };
      default:
        return {
          title: 'BloomQuest',
          subtitle: 'Personal Sanctuary',
          emoji: '🪷'
        };
    }
  };

  const isTodayScreen = activeTab === 'today';
  const screenMeta = getScreenMeta();

  return (
    <header className="relative z-30 flex flex-col gap-2 p-3 sm:p-4 rounded-3xl bg-[var(--surface-card)] border border-[var(--border-subtle)] shadow-[var(--shadow-card)] transition-colors">
      {/* Top Single Row Bar */}
      <div className="flex items-center justify-between gap-2.5">
        {/* Left Side: Brand Lockup (Today) OR Contextual Navigation (Sub-screens) */}
        {isTodayScreen ? (
          <div className="flex items-center gap-2 min-w-0 flex-1">
            <div className="hidden min-[440px]:flex w-10 h-10 rounded-2xl bg-[var(--accent-amber-light)] text-[var(--accent-amber)] border border-[var(--accent-amber)]/25 items-center justify-center text-lg font-black shadow-xs shrink-0">
              <span className="text-xl leading-none select-none">🪷</span>
            </div>
            <div className="min-w-0 flex-1">
              <div className="flex items-center gap-1.5">
                <h1 className="text-[15px] min-[360px]:text-[17px] sm:text-lg font-black tracking-tight text-[var(--text-primary)] truncate leading-tight">
                  BloomQuest
                </h1>
                <span className="hidden min-[420px]:inline text-[11px] font-semibold text-[var(--accent-amber)] shrink-0">
                  Lv.{level}
                </span>
              </div>
              <div className="text-[11px] font-medium text-[var(--text-muted)] flex items-center gap-1.5">
                <span className="truncate font-semibold">{rankTitle}</span>
                <span className="hidden sm:inline">•</span>
                <span className="hidden sm:inline text-[var(--accent-amber)] font-bold shrink-0">{state.dailyThreeStreak.cur}d streak</span>
                <span className="hidden md:inline">•</span>
                <span className="hidden md:inline text-[var(--accent-amber)] font-bold shrink-0">{state.coins} coins</span>
              </div>
            </div>
          </div>
        ) : (
          <div className="flex items-center gap-2 min-w-0 flex-1">
            <button
              onClick={() => {
                soundManager.playChime('click');
                setActiveTab('today');
              }}
              aria-label="Back to Home"
              title="Return to Today"
              className="min-w-[44px] min-h-[44px] w-11 h-11 rounded-2xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] hover:border-[var(--accent-sage)] text-[var(--text-secondary)] hover:text-[var(--text-primary)] transition-all active:scale-95 flex items-center justify-center shrink-0"
            >
              <ChevronLeft className="w-5 h-5" />
            </button>
            <div className="w-10 h-10 rounded-2xl bg-[var(--accent-sage-light)] text-[var(--accent-sage)] border border-[var(--accent-sage)]/25 flex items-center justify-center text-lg shrink-0 shadow-xs hidden sm:flex">
              <span className="select-none">{screenMeta.emoji}</span>
            </div>
            <div className="min-w-0 flex-1">
              <h1 className="text-[16px] sm:text-lg font-black tracking-tight text-[var(--text-primary)] truncate leading-tight">
                {screenMeta.title}
              </h1>
              <p className="text-[11px] font-medium text-[var(--text-muted)] truncate leading-snug mt-0.5">
                {screenMeta.subtitle}
              </p>
            </div>
          </div>
        )}

        {/* Right Action Icons (Unified, Ergonomic Responsive Touch Targets >= 44px) */}
        <div className="flex items-center gap-1 sm:gap-1.5 shrink-0" ref={menuRef}>
          {/* MVD Mode Toggle Button (always visible on Today and sm+ screens; in More menu on phone sub-screens) */}
          <button
            onClick={() => {
              soundManager.playChime('click');
              toggleMvdMode();
            }}
            title={mvdModeEnabled ? 'Minimum Viable Day (MVD) Active — Tap to restore all tasks' : 'Switch to Minimum Viable Day (MVD Mode)'}
            aria-label="Toggle Minimum Viable Day"
            className={`relative min-w-[44px] min-h-[44px] w-11 h-11 rounded-2xl border transition-all active:scale-95 items-center justify-center shrink-0 ${
              isTodayScreen ? 'hidden min-[360px]:flex' : 'hidden sm:flex'
            } ${
              mvdModeEnabled
                ? 'bg-amber-500/20 border-amber-500 text-amber-500 shadow-xs'
                : 'bg-[var(--surface-card-warm)] border-[var(--border-subtle)] text-[var(--text-secondary)] hover:text-[var(--text-primary)] hover:border-[var(--border-default)]'
            }`}
          >
            <Shield className={`w-4 h-4 ${mvdModeEnabled ? 'stroke-[2.5] text-amber-500' : ''}`} />
            {mvdModeEnabled && (
              <span className="absolute -bottom-1 px-1 rounded-xs bg-amber-500 text-white text-[7px] font-black leading-tight tracking-tighter">
                MVD
              </span>
            )}
          </button>

          {/* Adaptive Reminder Notification Bell */}
          <button
            onClick={() => {
              soundManager.playChime('click');
              setIsReminderModalOpen(true);
            }}
            title="Adaptive Reminders & Mindful Cues"
            aria-label="Notifications"
            className="relative min-w-[44px] min-h-[44px] w-11 h-11 rounded-2xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] text-[var(--text-secondary)] hover:text-[var(--text-primary)] hover:border-[var(--border-default)] transition-colors active:scale-95 flex items-center justify-center shrink-0"
          >
            <Bell className="w-4 h-4" />
            {activeReminders.length > 0 && (
              <span className="absolute -top-1 -right-1 w-4 h-4 rounded-full bg-[var(--accent-amber)] text-white text-[9px] font-black flex items-center justify-center">
                {activeReminders.length > 9 ? '9+' : activeReminders.length}
              </span>
            )}
          </button>

          {/* Theme Toggle Button */}
          <button
            onClick={toggleTheme}
            title={state.isDarkMode ? 'Switch to Warm Sunlit Light Theme' : 'Switch to Coordinated Dark Alternative'}
            aria-label="Toggle Theme"
            className="min-w-[44px] min-h-[44px] w-11 h-11 rounded-2xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] text-[var(--text-secondary)] hover:text-[var(--text-primary)] hover:border-[var(--border-default)] transition-colors active:scale-95 flex items-center justify-center shrink-0"
          >
            {state.isDarkMode ? (
              <Sun className="w-4 h-4 text-[var(--accent-amber)]" />
            ) : (
              <Moon className="w-4 h-4 text-[var(--accent-sage)]" />
            )}
          </button>

          {/* Settings Screen Gear Trigger (directly visible on sm+ screens, in More menu on mobile) */}
          <button
            onClick={() => {
              soundManager.playChime('click');
              setActiveTab('settings');
            }}
            title="Settings & Sanctuary Controls"
            aria-label="Settings"
            className={`hidden sm:flex min-w-[44px] min-h-[44px] w-11 h-11 rounded-2xl border transition-colors active:scale-95 items-center justify-center shrink-0 ${
              activeTab === 'settings'
                ? 'bg-[var(--accent-amber-light)] border-[var(--accent-amber)] text-[var(--accent-amber)]'
                : 'bg-[var(--surface-card-warm)] border-[var(--border-subtle)] text-[var(--text-secondary)] hover:text-[var(--text-primary)] hover:border-[var(--border-default)]'
            }`}
          >
            <Settings className="w-4 h-4" />
          </button>

          {/* More Utilities Menu Trigger */}
          <div className="relative shrink-0">
            <button
              onClick={() => {
                soundManager.playChime('click');
                setIsMenuOpen(prev => !prev);
              }}
              title="More Utilities & Tools"
              aria-label="More Options"
              className={`min-w-[44px] min-h-[44px] w-11 h-11 rounded-2xl border transition-all active:scale-95 flex items-center justify-center shrink-0 ${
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

                {/* Settings & Sanctuary Controls (Direct on mobile) */}
                <button
                  onClick={() => {
                    soundManager.playChime('click');
                    setActiveTab('settings');
                    setIsMenuOpen(false);
                  }}
                  className="flex items-center gap-2.5 px-3 py-2 rounded-xl text-left text-xs font-bold text-[var(--text-primary)] hover:bg-[var(--surface-card-warm)] transition-colors"
                >
                  <Settings className="w-4 h-4 text-[var(--accent-amber)]" />
                  <div className="flex-1">
                    <div>Settings & Sanctuary Controls</div>
                    <div className="text-[10px] font-normal text-[var(--text-muted)]">Personalize, backup & calibrate sanctuary</div>
                  </div>
                </button>

                {/* Minimum Viable Day (MVD) toggle inside overflow menu */}
                <button
                  onClick={() => {
                    soundManager.playChime('click');
                    toggleMvdMode();
                    setIsMenuOpen(false);
                  }}
                  className="flex items-center gap-2.5 px-3 py-2 rounded-xl text-left text-xs font-bold text-[var(--text-primary)] hover:bg-[var(--surface-card-warm)] transition-colors"
                >
                  <Shield className={`w-4 h-4 ${mvdModeEnabled ? 'text-amber-500' : 'text-[var(--text-muted)]'}`} />
                  <div className="flex-1">
                    <div>{mvdModeEnabled ? 'Exit Minimum Viable Day' : 'Minimum Viable Day (MVD)'}</div>
                    <div className="text-[10px] font-normal text-[var(--text-muted)]">Keep only non-negotiable essentials active</div>
                  </div>
                </button>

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

                {/* Android Build & APK Hub */}
                <button
                  type="button"
                  onClick={() => {
                    soundManager.playChime('click');
                    setIsExportModalOpen(true);
                    setIsMenuOpen(false);
                  }}
                  className="flex items-center gap-2.5 px-3 py-2 rounded-xl text-left text-xs font-bold text-white bg-[var(--accent-sage)] hover:opacity-90 transition-all shadow-xs"
                >
                  <Smartphone className="w-4 h-4 text-emerald-200" />
                  <div className="flex-1">
                    <div className="flex items-center justify-between">
                      <span>Android APK & Source Hub</span>
                      <span className="text-[9px] px-1.5 py-0.2 rounded-full bg-black/20 text-white font-mono font-bold">CI / ZIP</span>
                    </div>
                    <div className="text-[10px] text-emerald-100/90 font-normal">Live build status, project ZIP & mirrors</div>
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
                    <div>Downloads & Cloud Hub</div>
                    <div className="text-[10px] font-normal text-[var(--text-muted)]">Source code, mirrors & AI models</div>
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

      {/* Sleek Integrated XP Progress Line (Displayed on Today screen) */}
      {isTodayScreen && (
        <div className="flex items-center gap-2.5 px-1 pt-0.5">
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
      )}
    </header>
  );
};
