import React, { useState, useRef, useEffect } from 'react';
import { useApp, type NavigationTab } from '../context/AppContext';
import {
  Moon,
  Sun,
  Lock,
  Bell,
  Layers,
  Bot,
  MoreHorizontal,
  X,
  ChevronLeft,
  Settings,
  Shield,
  Smartphone,
  Wind
} from 'lucide-react';
import { soundManager } from '../utils/soundHaptics';
import { getBackButtonLabel, resolveScreenMeta } from '../utils/todayNavigation';

interface HeaderBarProps {
  onBack?: () => void;
  backTargetTab?: NavigationTab;
  onOpenBreathPacer?: () => void;
}

export const HeaderBar: React.FC<HeaderBarProps> = ({
  onBack,
  backTargetTab = 'today',
  onOpenBreathPacer
}) => {
  const {
    state,
    activeTab,
    setActiveTab,
    toggleTheme,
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

  // Close menu when clicking outside or pressing Escape
  useEffect(() => {
    const handleClickOutside = (e: MouseEvent) => {
      if (menuRef.current && !menuRef.current.contains(e.target as Node)) {
        setIsMenuOpen(false);
      }
    };
    const handleEscape = (e: KeyboardEvent) => {
      if (e.key === 'Escape') {
        setIsMenuOpen(false);
      }
    };
    if (isMenuOpen) {
      document.addEventListener('mousedown', handleClickOutside);
      document.addEventListener('keydown', handleEscape);
    }
    return () => {
      document.removeEventListener('mousedown', handleClickOutside);
      document.removeEventListener('keydown', handleEscape);
    };
  }, [isMenuOpen]);

  const isTodayScreen = activeTab === 'today';
  const screenMeta = resolveScreenMeta(activeTab);
  const backLabel = getBackButtonLabel(backTargetTab);

  const handleBack = () => {
    soundManager.playChime('click');
    if (onBack) {
      onBack();
    } else {
      setActiveTab('today');
    }
  };

  return (
    <header className="relative z-30 flex items-center justify-between gap-3 px-3 py-2.5 sm:px-4 rounded-xl bg-[var(--surface)] border border-[var(--line)] transition-colors">
      {/* Zone 1: Brand Title (Today) or Contextual Back + Title (Sub-screens) */}
      {isTodayScreen ? (
        <div className="min-w-0 flex items-center">
          <h1 className="text-[17px] font-medium tracking-tight text-[var(--text)] whitespace-nowrap truncate">
            Cairn
          </h1>
        </div>
      ) : (
        <div className="flex items-center gap-2.5 min-w-0 flex-1">
          <button
            type="button"
            onClick={handleBack}
            aria-label={backLabel}
            title={backLabel}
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
          aria-label={
            activeReminders.length > 0
              ? `Notifications (${activeReminders.length} active)`
              : 'Notifications'
          }
          className="relative min-w-[44px] min-h-[44px] w-11 h-11 rounded-[10px] bg-[var(--surface-sunken)] border border-[var(--line)] text-[var(--text-2)] hover:text-[var(--text)] hover:border-[var(--line-strong)] transition-colors flex items-center justify-center shrink-0"
        >
          <Bell className="w-4 h-4 stroke-[1.75]" />
          {activeReminders.length > 0 && (
            <span
              className="absolute top-1 right-1 min-w-[16px] h-4 px-1 rounded-full bg-[var(--ember)] text-[var(--on-ember)] text-[10px] font-semibold tabular-nums flex items-center justify-center"
              aria-hidden="true"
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
            aria-haspopup="menu"
            className={`min-w-[44px] min-h-[44px] w-11 h-11 rounded-[10px] border transition-colors flex items-center justify-center shrink-0 ${
              isMenuOpen
                ? 'bg-[var(--primary)] border-[var(--primary)] text-[var(--on-primary)]'
                : 'bg-[var(--surface-sunken)] border-[var(--line)] text-[var(--text-2)] hover:text-[var(--text)] hover:border-[var(--line-strong)]'
            }`}
          >
            <MoreHorizontal className="w-4 h-4 stroke-[1.75]" />
          </button>

          {isMenuOpen && (
            <div
              role="menu"
              aria-label="Tools and Settings"
              className="absolute right-0 top-12 w-64 max-w-[calc(100vw-24px)] p-2 rounded-2xl bg-[var(--surface-raised)] border border-[var(--line-strong)] z-50 animate-fade-in flex flex-col gap-1"
            >
              <div className="px-3 py-1.5 text-[12px] font-medium text-[var(--text-2)] flex items-center justify-between border-b border-[var(--line)]">
                <span>Tools &amp; Settings</span>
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
                role="menuitem"
                onClick={() => {
                  soundManager.playChime('click');
                  setActiveTab('settings');
                  setIsMenuOpen(false);
                }}
                className="min-h-[44px] flex items-center gap-2.5 px-3 py-2 rounded-[10px] text-left text-xs font-medium text-[var(--text)] hover:bg-[var(--surface-sunken)] transition-colors"
              >
                <Settings className="w-4 h-4 stroke-[1.75] text-[var(--text-2)] shrink-0" />
                <div className="flex-1 min-w-0">
                  <div>Settings &amp; Controls</div>
                  <div className="text-[11px] font-normal text-[var(--text-2)] truncate">
                    Appearance, backups &amp; defaults
                  </div>
                </div>
              </button>

              <button
                type="button"
                role="menuitem"
                onClick={() => {
                  soundManager.playChime('click');
                  toggleMvdMode();
                  setIsMenuOpen(false);
                }}
                className="min-h-[44px] flex items-center gap-2.5 px-3 py-2 rounded-[10px] text-left text-xs font-medium text-[var(--text)] hover:bg-[var(--surface-sunken)] transition-colors"
              >
                <Shield
                  className={`w-4 h-4 stroke-[1.75] shrink-0 ${
                    mvdModeEnabled || state.lowEnergyMode ? 'text-[var(--ember-text)]' : 'text-[var(--text-2)]'
                  }`}
                />
                <div className="flex-1 min-w-0">
                  <div>
                    {mvdModeEnabled || state.lowEnergyMode
                      ? 'Exit Low-Energy / MVD'
                      : 'Low-Energy / MVD Mode'}
                  </div>
                  <div className="text-[11px] font-normal text-[var(--text-2)] truncate">
                    Essential items &amp; smaller daily actions
                  </div>
                </div>
              </button>

              {onOpenBreathPacer && (
                <button
                  type="button"
                  role="menuitem"
                  onClick={() => {
                    soundManager.playChime('click');
                    setIsMenuOpen(false);
                    onOpenBreathPacer();
                  }}
                  className="min-h-[44px] flex items-center gap-2.5 px-3 py-2 rounded-[10px] text-left text-xs font-medium text-[var(--text)] hover:bg-[var(--surface-sunken)] transition-colors"
                >
                  <Wind className="w-4 h-4 stroke-[1.75] text-[var(--text-2)] shrink-0" />
                  <div className="flex-1 min-w-0">
                    <div>Breath Pacer (4-4-4-4)</div>
                    <div className="text-[11px] font-normal text-[var(--text-2)] truncate">
                      Guided breathing reset
                    </div>
                  </div>
                </button>
              )}

              <button
                type="button"
                role="menuitem"
                onClick={() => {
                  soundManager.playChime('click');
                  setIsCopilotOpen(true);
                  setIsMenuOpen(false);
                }}
                className="min-h-[44px] flex items-center gap-2.5 px-3 py-2 rounded-[10px] text-left text-xs font-medium text-[var(--text)] hover:bg-[var(--surface-sunken)] transition-colors"
              >
                <Bot className="w-4 h-4 stroke-[1.75] text-[var(--text-2)] shrink-0" />
                <div className="flex-1 min-w-0">
                  <div>Assistant &amp; Cloud AI Hub</div>
                  <div className="text-[11px] font-normal text-[var(--text-2)] truncate">
                    Local helper &amp; server AI
                  </div>
                </div>
              </button>

              <button
                type="button"
                role="menuitem"
                onClick={() => {
                  soundManager.playChime('click');
                  setIsExportModalOpen(true);
                  setIsMenuOpen(false);
                }}
                className="min-h-[44px] flex items-center gap-2.5 px-3 py-2 rounded-[10px] text-left text-xs font-medium text-[var(--text)] hover:bg-[var(--surface-sunken)] transition-colors"
              >
                <Smartphone className="w-4 h-4 stroke-[1.75] text-[var(--text-2)] shrink-0" />
                <div className="flex-1 min-w-0">
                  <div>Android APK &amp; Export</div>
                  <div className="text-[11px] font-normal text-[var(--text-2)] truncate">
                    Build status, ZIP &amp; backups
                  </div>
                </div>
              </button>

              <button
                type="button"
                role="menuitem"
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
                  role="menuitem"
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

