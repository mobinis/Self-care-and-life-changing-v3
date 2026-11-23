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

export const HeaderBar: React.FC<HeaderBarProps> = () => {
  const {
    state,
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

  const getScreenMeta = (): { title: string; subtitle: string } => {
    switch (activeTab) {
      case 'timeblocking':
        return {
          title: 'Time Blocking',
          subtitle: 'Planned vs actual timeline'
        };
      case 'growth':
      case 'systems':
      case 'mindmap':
      case 'things_learned':
      case 'skills':
      case 'learn':
      case 'books':
      case 'videos':
      case 'studio':
      case 'body':
      case 'workout':
        return {
          title: 'Life Systems',
          subtitle: 'Methods, practices & learning'
        };
      case 'reflect':
      case 'journal':
        return {
          title: 'Reflect & Journal',
          subtitle: 'Daily notes, reviews & logs'
        };
      case 'insights':
      case 'stats':
        return {
          title: 'Insights',
          subtitle: 'Trends, progression & alarms'
        };
      case 'urge':
        return {
          title: 'Urge Surfing',
          subtitle: 'Wave timer & recovery log'
        };
      case 'settings':
        return {
          title: 'Settings',
          subtitle: 'Appearance, backups & controls'
        };
      default:
        return {
          title: 'BloomQuest',
          subtitle: 'Personal practice workspace'
        };
    }
  };

  const isTodayScreen = activeTab === 'today';
  const screenMeta = getScreenMeta();

  return (
    <header className="relative z-30 flex items-center justify-between gap-3 px-3 py-2.5 sm:px-4 rounded-xl bg-[var(--surface)] border border-[var(--line)] transition-colors">
      {/* Zone 1: Brand Title (Today) or Contextual Back + Title (Sub-screens) */}
      {isTodayScreen ? (
        <div className="min-w-0 flex items-center">
          <h1 className="text-[17px] font-medium tracking-tight text-[var(--text)] whitespace-nowrap truncate">
            BloomQuest
          </h1>
        </div>
      ) : (
        <div className="flex items-center gap-2.5 min-w-0 flex-1">
          <button
            type="button"
            onClick={() => {
              soundManager.playChime('click');
              setActiveTab('today');
            }}
            aria-label="Back to Home"
            title="Return to Home"
            className="min-w-[44px] min-h-[44px] w-11 h-11 rounded-[10px] bg-[var(--surface-sunken)] border border-[var(--line)] hover:border-[var(--line-strong)] text-[var(--text-2)] hover:text-[var(--text)] transition-colors flex items-center justify-center shrink-0"
          >
            <ChevronLeft className="w-5 h-5 stroke-[1.75]" />
          </button>
          <div className="min-w-0 flex-1">
            <h1 className="text-[16px] sm:text-[17px] font-medium tracking-tight text-[var(--text)] truncate leading-tight">
              {screenMeta.title}
            </h1>
            <p className="text-[12px] font-normal text-[var(--text-2)] truncate leading-snug">
              {screenMeta.subtitle}
            </p>
          </div>
        </div>
      )}

      {/* Zone 2 & 3: Compact Utility Cluster (All controls >= 44px) */}
      <div className="flex items-center gap-1.5 shrink-0" ref={menuRef}>
        {/* MVD Mode Indicator / Toggle */}
        <button
          type="button"
          onClick={() => {
            soundManager.playChime('click');
            toggleMvdMode();
          }}
          title={
            mvdModeEnabled
              ? 'Minimum Viable Day active — tap to restore full view'
              : 'Switch to Minimum Viable Day'
          }
          aria-label="Toggle Minimum Viable Day"
          aria-pressed={mvdModeEnabled}
          className={`relative min-w-[44px] min-h-[44px] w-11 h-11 rounded-[10px] border transition-colors items-center justify-center shrink-0 ${
            isTodayScreen ? 'hidden min-[360px]:flex' : 'hidden sm:flex'
          } ${
            mvdModeEnabled
              ? 'bg-[var(--ember-soft)] border-[var(--ember)] text-[var(--ember-text)]'
              : 'bg-[var(--surface-sunken)] border-[var(--line)] text-[var(--text-2)] hover:text-[var(--text)] hover:border-[var(--line-strong)]'
          }`}
        >
          <Shield className="w-4 h-4 stroke-[1.75]" />
          {mvdModeEnabled && (
            <span className="sr-only">Minimum Viable Day Active</span>
          )}
        </button>

        {/* Reminder Notification Bell */}
        <button
          type="button"
          onClick={() => {
            soundManager.playChime('click');
            setIsReminderModalOpen(true);
          }}
          title="Reminders & cues"
          aria-label="Notifications"
          className="relative min-w-[44px] min-h-[44px] w-11 h-11 rounded-[10px] bg-[var(--surface-sunken)] border border-[var(--line)] text-[var(--text-2)] hover:text-[var(--text)] hover:border-[var(--line-strong)] transition-colors flex items-center justify-center shrink-0"
        >
          <Bell className="w-4 h-4 stroke-[1.75]" />
          {activeReminders.length > 0 && (
            <span
              className="absolute top-1.5 right-1.5 min-w-[16px] h-4 px-1 rounded-full bg-[var(--ember)] text-white text-[10px] font-medium tabular-nums flex items-center justify-center"
              aria-label={`${activeReminders.length} active reminders`}
            >
              {activeReminders.length > 9 ? '9+' : activeReminders.length}
            </span>
          )}
        </button>

        {/* Theme Toggle */}
        <button
          type="button"
          onClick={toggleTheme}
          title={state.isDarkMode ? 'Switch to Light Mode' : 'Switch to Dark Mode'}
          aria-label="Toggle Theme"
          className="min-w-[44px] min-h-[44px] w-11 h-11 rounded-[10px] bg-[var(--surface-sunken)] border border-[var(--line)] text-[var(--text-2)] hover:text-[var(--text)] hover:border-[var(--line-strong)] transition-colors flex items-center justify-center shrink-0"
        >
          {state.isDarkMode ? (
            <Sun className="w-4 h-4 stroke-[1.75] text-[var(--text)]" />
          ) : (
            <Moon className="w-4 h-4 stroke-[1.75] text-[var(--text)]" />
          )}
        </button>

        {/* Settings Gear (sm+) */}
        <button
          type="button"
          onClick={() => {
            soundManager.playChime('click');
            setActiveTab('settings');
          }}
          title="Settings"
          aria-label="Settings"
          className={`hidden sm:flex min-w-[44px] min-h-[44px] w-11 h-11 rounded-[10px] border transition-colors items-center justify-center shrink-0 ${
            activeTab === 'settings'
              ? 'bg-[var(--primary)] border-[var(--primary)] text-[var(--on-primary)]'
              : 'bg-[var(--surface-sunken)] border-[var(--line)] text-[var(--text-2)] hover:text-[var(--text)] hover:border-[var(--line-strong)]'
          }`}
        >
          <Settings className="w-4 h-4 stroke-[1.75]" />
        </button>

        {/* More Utilities Menu */}
        <div className="relative shrink-0">
          <button
            type="button"
            onClick={() => {
              soundManager.playChime('click');
              setIsMenuOpen(prev => !prev);
            }}
            title="More options"
            aria-label="More Options"
            aria-expanded={isMenuOpen}
            className={`min-w-[44px] min-h-[44px] w-11 h-11 rounded-[10px] border transition-colors flex items-center justify-center shrink-0 ${
              isMenuOpen
                ? 'bg-[var(--primary)] border-[var(--primary)] text-[var(--on-primary)]'
                : 'bg-[var(--surface-sunken)] border-[var(--line)] text-[var(--text-2)] hover:text-[var(--text)] hover:border-[var(--line-strong)]'
            }`}
          >
            <MoreHorizontal className="w-4 h-4 stroke-[1.75]" />
          </button>

          {isMenuOpen && (
            <div className="absolute right-0 top-12 w-64 p-2 rounded-2xl bg-[var(--surface-raised)] border border-[var(--line-strong)] z-50 animate-fade-in flex flex-col gap-1">
              <div className="px-3 py-1.5 text-[12px] font-medium text-[var(--text-2)] flex items-center justify-between border-b border-[var(--line)]">
                <span>Tools & Settings</span>
                <button
                  type="button"
                  onClick={() => setIsMenuOpen(false)}
                  aria-label="Close tools menu"
                  className="min-w-[44px] min-h-[44px] -mr-2 flex items-center justify-center text-[var(--text-2)] hover:text-[var(--text)] rounded-lg"
                >
                  <X className="w-4 h-4 stroke-[1.75]" />
                </button>
              </div>

              <button
                type="button"
                onClick={() => {
                  soundManager.playChime('click');
                  setActiveTab('settings');
                  setIsMenuOpen(false);
                }}
                className="min-h-[44px] flex items-center gap-2.5 px-3 py-2 rounded-[10px] text-left text-xs font-medium text-[var(--text)] hover:bg-[var(--surface-sunken)] transition-colors"
              >
                <Settings className="w-4 h-4 stroke-[1.75] text-[var(--text-2)] shrink-0" />
                <div className="flex-1 min-w-0">
                  <div>Settings & Sanctuary Controls</div>
                  <div className="text-[11px] font-normal text-[var(--text-2)] truncate">
                    Appearance, backups & defaults
                  </div>
                </div>
              </button>

              <button
                type="button"
                onClick={() => {
                  soundManager.playChime('click');
                  toggleMvdMode();
                  setIsMenuOpen(false);
                }}
                className="min-h-[44px] flex items-center gap-2.5 px-3 py-2 rounded-[10px] text-left text-xs font-medium text-[var(--text)] hover:bg-[var(--surface-sunken)] transition-colors"
              >
                <Shield
                  className={`w-4 h-4 stroke-[1.75] shrink-0 ${
                    mvdModeEnabled ? 'text-[var(--ember-text)]' : 'text-[var(--text-2)]'
                  }`}
                />
                <div className="flex-1 min-w-0">
                  <div>{mvdModeEnabled ? 'Exit Minimum Viable Day' : 'Minimum Viable Day'}</div>
                  <div className="text-[11px] font-normal text-[var(--text-2)] truncate">
                    Focus on essential practices only
                  </div>
                </div>
              </button>

              <button
                type="button"
                onClick={() => {
                  toggleLowEnergy();
                  setIsMenuOpen(false);
                }}
                className="min-h-[44px] flex items-center gap-2.5 px-3 py-2 rounded-[10px] text-left text-xs font-medium text-[var(--text)] hover:bg-[var(--surface-sunken)] transition-colors"
              >
                <Zap
                  className={`w-4 h-4 stroke-[1.75] shrink-0 ${
                    state.lowEnergyMode ? 'text-[var(--ember-text)]' : 'text-[var(--text-2)]'
                  }`}
                />
                <div className="flex-1 min-w-0">
                  <div>{state.lowEnergyMode ? 'Disable Low-Energy' : 'Low-Energy Mode'}</div>
                  <div className="text-[11px] font-normal text-[var(--text-2)] truncate">
                    Switch to smaller daily actions
                  </div>
                </div>
              </button>

              <button
                type="button"
                onClick={() => {
                  soundManager.playChime('click');
                  setIsCopilotOpen(true);
                  setIsMenuOpen(false);
                }}
                className="min-h-[44px] flex items-center gap-2.5 px-3 py-2 rounded-[10px] text-left text-xs font-medium text-[var(--text)] hover:bg-[var(--surface-sunken)] transition-colors"
              >
                <Bot className="w-4 h-4 stroke-[1.75] text-[var(--text-2)] shrink-0" />
                <div className="flex-1 min-w-0">
                  <div>Offline Assistant</div>
                  <div className="text-[11px] font-normal text-[var(--text-2)] truncate">
                    Local schedule & note lookup
                  </div>
                </div>
              </button>

              <button
                type="button"
                onClick={() => {
                  soundManager.playChime('click');
                  setIsExportModalOpen(true);
                  setIsMenuOpen(false);
                }}
                className="min-h-[44px] flex items-center gap-2.5 px-3 py-2 rounded-[10px] text-left text-xs font-medium text-[var(--text)] hover:bg-[var(--surface-sunken)] transition-colors"
              >
                <Smartphone className="w-4 h-4 stroke-[1.75] text-[var(--text-2)] shrink-0" />
                <div className="flex-1 min-w-0">
                  <div>Android APK & Export</div>
                  <div className="text-[11px] font-normal text-[var(--text-2)] truncate">
                    Build status, ZIP & backups
                  </div>
                </div>
              </button>

              <button
                type="button"
                onClick={() => {
                  soundManager.playChime('click');
                  setIsVariantModalOpen(true);
                  setIsMenuOpen(false);
                }}
                className="min-h-[44px] flex items-center gap-2.5 px-3 py-2 rounded-[10px] text-left text-xs font-medium text-[var(--text)] hover:bg-[var(--surface-sunken)] transition-colors"
              >
                <Layers className="w-4 h-4 stroke-[1.75] text-[var(--text-2)] shrink-0" />
                <div className="flex-1 min-w-0">
                  <div>Profile Variant · {variantConfig.variantId.toUpperCase()}</div>
                  <div className="text-[11px] font-normal text-[var(--text-2)] truncate">
                    Local storage tiers
                  </div>
                </div>
              </button>

              {state.pinLockEnabled && (
                <button
                  type="button"
                  onClick={() => {
                    setIsMenuOpen(false);
                    lockNow();
                  }}
                  className="min-h-[44px] flex items-center gap-2.5 px-3 py-2 rounded-[10px] text-left text-xs font-medium text-[var(--danger)] hover:bg-[var(--surface-sunken)] transition-colors"
                >
                  <Lock className="w-4 h-4 stroke-[1.75] shrink-0" />
                  <div>Lock App Now</div>
                </button>
              )}
            </div>
          )}
        </div>
      </div>
    </header>
  );
};
