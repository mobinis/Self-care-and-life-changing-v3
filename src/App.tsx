import React, { useState, useEffect, useRef, useCallback } from 'react';
import { AppProvider, useApp, type NavigationTab } from './context/AppContext';
import { HeaderBar } from './components/HeaderBar';
import { BottomNav } from './components/BottomNav';
import { ActionSheet } from './components/ActionSheet';
import { TodayScreen } from './screens/TodayScreen';
import { GrowthScreen } from './screens/GrowthScreen';
import { ReflectScreen } from './screens/ReflectScreen';
import { StatsScreen } from './screens/StatsScreen';
import { WorkoutHubView } from './components/workout/WorkoutHubView';
import { TimeBlockingView } from './components/timeblocking/TimeBlockingView';
import { UrgeSurfingScreen } from './screens/UrgeSurfingScreen';
import { SettingsScreen } from './screens/SettingsScreen';
import { PluginsWorkspaceView } from './components/plugins/PluginsWorkspaceView';
import { BreathPacerModal } from './components/modals/BreathPacerModal';
import { AdaptiveReminderCenterModal } from './components/reminders/AdaptiveReminderCenterModal';
import { VariantSwitcherModal } from './components/modals/VariantSwitcherModal';
import { OfflineAiCopilotModal } from './components/copilot/OfflineAiCopilotModal';
import { ApkExportModal } from './components/modals/ApkExportModal';
import { UniversalQuickAddModal } from './components/modals/UniversalQuickAddModal';
import { FocusSessionModal } from './components/timeblocking/FocusSessionModal';
import { OfflineIndicator } from './components/pwa/OfflineIndicator';
import { HighPriorityAlarmModal } from './components/reminders/HighPriorityAlarmModal';
import { Lock } from 'lucide-react';
import { soundManager } from './utils/soundHaptics';
import { pushNavHistory, resolveBackTab } from './utils/todayNavigation';
import { getSharedPluginStore } from './plugins/pluginHostBridge';
import { applyAppearancePackCssVariables } from './plugins/pluginAppearanceEngine';

const FullAppPinLock: React.FC = () => {
  const { unlockWithPin } = useApp();
  const [pinInput, setPinInput] = useState<string>('');
  const [pinError, setPinError] = useState<boolean>(false);

  const handleDigit = async (d: string) => {
    if (pinInput.length >= 4) return;
    const next = pinInput + d;
    setPinInput(next);
    soundManager.playChime('click');

    if (next.length === 4) {
      const ok = await unlockWithPin(next);
      if (!ok) {
        setPinError(true);
        setTimeout(() => {
          setPinInput('');
          setPinError(false);
        }, 800);
      }
    }
  };

  return (
    <div className="min-h-screen bg-[var(--bg)] flex flex-col items-center justify-center p-6 text-center transition-colors">
      <div className="w-14 h-14 rounded-xl bg-[var(--surface)] border border-[var(--line)] text-[var(--text)] flex items-center justify-center mb-4">
        <Lock className="w-6 h-6 stroke-[1.75]" />
      </div>
      <h2 className="text-xl font-medium text-[var(--text)]">Cairn</h2>
      <p className="text-xs text-[var(--text-2)] mt-1 mb-6">Enter your 4-digit PIN to continue</p>

      {/* 4 dots */}
      <div className={`flex gap-4 mb-8 ${pinError ? 'animate-shake' : ''}`}>
        {[0, 1, 2, 3].map(idx => (
          <div
            key={idx}
            className={`w-3.5 h-3.5 rounded-full border transition-colors ${
              pinInput.length > idx
                ? pinError
                  ? 'bg-[var(--danger)] border-[var(--danger)]'
                  : 'bg-[var(--primary)] border-[var(--primary)]'
                : 'bg-transparent border-[var(--line-strong)]'
            }`}
          />
        ))}
      </div>

      {/* 3x4 Keypad */}
      <div className="grid grid-cols-3 gap-3 w-full max-w-xs">
        {['1', '2', '3', '4', '5', '6', '7', '8', '9'].map(d => (
          <button
            key={d}
            type="button"
            onClick={() => handleDigit(d)}
            className="h-14 rounded-xl bg-[var(--surface)] border border-[var(--line)] text-lg font-medium tabular-nums text-[var(--text)] hover:border-[var(--line-strong)] transition-colors"
          >
            {d}
          </button>
        ))}
        <div />
        <button
          type="button"
          onClick={() => handleDigit('0')}
          className="h-14 rounded-xl bg-[var(--surface)] border border-[var(--line)] text-lg font-medium tabular-nums text-[var(--text)] hover:border-[var(--line-strong)] transition-colors"
        >
          0
        </button>
        <button
          type="button"
          onClick={() => setPinInput(prev => prev.slice(0, -1))}
          className="h-14 rounded-xl bg-[var(--surface)] border border-[var(--line)] text-xs font-medium text-[var(--text-2)] hover:text-[var(--text)] transition-colors"
        >
          DEL
        </button>
      </div>
    </div>
  );
};

const AppContent: React.FC = () => {
  const {
    state,
    activeTab,
    isUnlocked,
    toastMessage,
    setActiveTab,
    isActionSheetOpen,
    setIsActionSheetOpen,
    isQuickAddOpen,
    setIsQuickAddOpen,
    isReminderModalOpen,
    setIsReminderModalOpen,
    isVariantModalOpen,
    setIsVariantModalOpen,
    isCopilotOpen,
    setIsCopilotOpen,
    isExportModalOpen,
    setIsExportModalOpen,
    openQuickAdd
  } = useApp();
  const [isBreathPacerOpen, setIsBreathPacerOpen] = useState(false);
  const [isFocusSessionOpen, setIsFocusSessionOpen] = useState(false);

  // Track recent navigation transitions for truthful multi-step Back behavior
  const [navHistory, setNavHistory] = useState<NavigationTab[]>([]);
  const prevTabRef = useRef<NavigationTab>(activeTab);
  const isPoppingBackRef = useRef(false);

  useEffect(() => {
    const previous = prevTabRef.current;
    if (previous !== activeTab) {
      if (isPoppingBackRef.current) {
        isPoppingBackRef.current = false;
      } else {
        setNavHistory(prev => pushNavHistory(prev, previous, activeTab));
      }
      prevTabRef.current = activeTab;
    }
  }, [activeTab]);

  const handleNavigateBack = useCallback(() => {
    const { targetTab, nextHistory } = resolveBackTab(navHistory, activeTab);
    isPoppingBackRef.current = true;
    setNavHistory(nextHistory);
    setActiveTab(targetTab);
  }, [navHistory, activeTab, setActiveTab]);

  const { targetTab: backTargetTab } = resolveBackTab(navHistory, activeTab);

  // Sync Android system bar light/dark theme cleanly inside native WebView APK
  useEffect(() => {
    try {
      window.BloomQuestNative?.setSystemTheme?.(Boolean(state.isDarkMode));
    } catch {
      // ignore in browser
    }
  }, [state.isDarkMode]);

  // Restore saved Tier-4 Appearance & Media Pack CSS overrides cleanly on mount/theme flip
  useEffect(() => {
    try {
      const store = getSharedPluginStore();
      const sel = store.loadAppearanceSelection();
      if (sel.themePack || sel.fontPack || sel.motionPack) {
        const hostReducedMotion =
          typeof window !== 'undefined' &&
          typeof window.matchMedia === 'function' &&
          window.matchMedia('(prefers-reduced-motion: reduce)').matches;
        applyAppearancePackCssVariables({
          themePack: sel.themePack ?? undefined,
          fontPack: sel.fontPack ?? undefined,
          motionPack: sel.motionPack ?? undefined,
          isDarkTheme: Boolean(state.isDarkMode),
          hostReducedMotion: Boolean(state.themePersonalization?.reducedMotion || hostReducedMotion),
        });
      }
    } catch {
      // keep Ink & Ember CSS defaults cleanly if plugin storage unavailable
    }
  }, [state.isDarkMode, state.themePersonalization?.reducedMotion]);

  // Native Android hardware Back button handler: close top modal or navigate back step before exiting
  useEffect(() => {
    (window as any).__bloomQuestHandleBack = (): 'handled' | 'exit' => {
      if (isFocusSessionOpen) {
        setIsFocusSessionOpen(false);
        return 'handled';
      }
      if (isBreathPacerOpen) {
        setIsBreathPacerOpen(false);
        return 'handled';
      }
      if (isQuickAddOpen) {
        setIsQuickAddOpen(false);
        return 'handled';
      }
      if (isActionSheetOpen) {
        setIsActionSheetOpen(false);
        return 'handled';
      }
      if (isReminderModalOpen) {
        setIsReminderModalOpen(false);
        return 'handled';
      }
      if (isCopilotOpen) {
        setIsCopilotOpen(false);
        return 'handled';
      }
      if (isExportModalOpen) {
        setIsExportModalOpen(false);
        return 'handled';
      }
      if (isVariantModalOpen) {
        setIsVariantModalOpen(false);
        return 'handled';
      }
      if (activeTab !== 'today') {
        handleNavigateBack();
        return 'handled';
      }
      return 'exit';
    };
    return () => {
      delete (window as any).__bloomQuestHandleBack;
    };
  }, [
    isFocusSessionOpen,
    isBreathPacerOpen,
    isQuickAddOpen,
    isActionSheetOpen,
    isReminderModalOpen,
    isCopilotOpen,
    isExportModalOpen,
    isVariantModalOpen,
    activeTab,
    handleNavigateBack,
    setIsActionSheetOpen,
    setIsQuickAddOpen,
    setIsReminderModalOpen,
    setIsCopilotOpen,
    setIsExportModalOpen,
    setIsVariantModalOpen
  ]);

  // Global Keyboard Shortcuts: 'q' / 'Ctrl+K' -> Quick Add, 'Escape' -> close topmost modal
  useEffect(() => {
    const handleKeyDown = (e: KeyboardEvent) => {
      if (e.key === 'Escape') {
        if (isFocusSessionOpen) {
          setIsFocusSessionOpen(false);
          return;
        }
        if (isBreathPacerOpen) {
          setIsBreathPacerOpen(false);
          return;
        }
        if (isQuickAddOpen) {
          setIsQuickAddOpen(false);
          return;
        }
        if (isActionSheetOpen) {
          setIsActionSheetOpen(false);
          return;
        }
        if (isReminderModalOpen) {
          setIsReminderModalOpen(false);
          return;
        }
        if (isCopilotOpen) {
          setIsCopilotOpen(false);
          return;
        }
        if (isExportModalOpen) {
          setIsExportModalOpen(false);
          return;
        }
        if (isVariantModalOpen) {
          setIsVariantModalOpen(false);
          return;
        }
        return;
      }

      const activeTag = document.activeElement?.tagName?.toLowerCase();
      const isInput = activeTag === 'input' || activeTag === 'textarea' || activeTag === 'select';
      if (isInput) return;

      if (e.key === 'q' || e.key === 'Q' || ((e.metaKey || e.ctrlKey) && e.key === 'k')) {
        e.preventDefault();
        soundManager.playChime('click');
        openQuickAdd();
      }
    };

    window.addEventListener('keydown', handleKeyDown);
    return () => window.removeEventListener('keydown', handleKeyDown);
  }, [
    openQuickAdd,
    isFocusSessionOpen,
    isBreathPacerOpen,
    isQuickAddOpen,
    isActionSheetOpen,
    isReminderModalOpen,
    isCopilotOpen,
    isExportModalOpen,
    isVariantModalOpen,
    setIsQuickAddOpen,
    setIsActionSheetOpen,
    setIsReminderModalOpen,
    setIsCopilotOpen,
    setIsExportModalOpen,
    setIsVariantModalOpen
  ]);

  if (state.pinLockEnabled && state.lockAppLaunch && !isUnlocked) {
    return <FullAppPinLock />;
  }

  const desktopLayoutMode = state.themePersonalization?.desktopLayoutMode === 'wide' ? 'wide' : 'phone';

  return (
    <div
      data-layout-mode={desktopLayoutMode}
      className="min-h-screen bg-[var(--bg)] text-[var(--text)] pb-24 transition-colors"
    >
      <div
        className={`${
          desktopLayoutMode === 'wide' ? 'max-w-6xl lg:px-8' : 'max-w-2xl'
        } mx-auto px-3 py-3 sm:px-5 sm:py-4 flex flex-col gap-4`}
      >
        {/* Header Bar */}
        <HeaderBar
          onBack={handleNavigateBack}
          backTargetTab={backTargetTab}
          onOpenBreathPacer={() => setIsBreathPacerOpen(true)}
        />

        {/* Active Screen */}
        <main>
          {activeTab === 'today' && <TodayScreen />}
          {activeTab === 'timeblocking' && <TimeBlockingView />}
          {(activeTab === 'growth' || activeTab === 'systems' || activeTab === 'mindmap' || activeTab === 'virtues' || activeTab === 'body' || activeTab === 'workout' || activeTab === 'skills' || activeTab === 'learn' || activeTab === 'books' || activeTab === 'videos' || activeTab === 'studio' || activeTab === 'things_learned') && (
            <GrowthScreen />
          )}
          {(activeTab === 'reflect' || activeTab === 'journal') && <ReflectScreen />}
          {(activeTab === 'insights' || activeTab === 'stats') && <StatsScreen />}
          {activeTab === 'urge' && <UrgeSurfingScreen />}
          {activeTab === 'settings' && <SettingsScreen />}
          {(activeTab === 'plugins' || activeTab === 'plugin_editor' || activeTab === 'plugin_detail') && (
            <PluginsWorkspaceView mode={activeTab} />
          )}
        </main>
      </div>

      {/* Global Toast Notification */}
      {toastMessage && (
        <div
          role="status"
          className="fixed bottom-24 left-1/2 -translate-x-1/2 sm:left-auto sm:right-6 sm:translate-x-0 z-50 max-w-[calc(100vw-24px)] px-4 py-2.5 rounded-xl bg-[var(--surface-raised)] border border-[var(--line-strong)] text-xs font-medium text-[var(--text)] flex items-center gap-2 animate-fade-in"
        >
          <span className="truncate">{toastMessage}</span>
        </div>
      )}

      {/* Connectivity & Offline Indicator */}
      <OfflineIndicator />

      {/* Universal Quick Add Modal (Task, TimeBlock, Goal, Habit, Skill) */}
      <UniversalQuickAddModal />

      {/* Contextual Action Sheet (+) */}
      <ActionSheet
        onOpenBreathPacer={() => setIsBreathPacerOpen(true)}
        onOpenFocusTimer={() => setIsFocusSessionOpen(true)}
      />

      {/* Global Interactive Focus Session Modal */}
      <FocusSessionModal
        isOpen={isFocusSessionOpen}
        onClose={() => setIsFocusSessionOpen(false)}
      />

      {/* Global Breath Pacer Modal */}
      {isBreathPacerOpen && (
        <BreathPacerModal isOpen={true} onClose={() => setIsBreathPacerOpen(false)} />
      )}

      {/* Unified Adaptive Reminder Center Modal */}
      <AdaptiveReminderCenterModal
        isOpen={isReminderModalOpen}
        onClose={() => setIsReminderModalOpen(false)}
        onNavigateToTab={(tab) => setActiveTab(tab)}
        onOpenBreathPacer={() => setIsBreathPacerOpen(true)}
      />

      {/* Multi-Variant & Hardware Persistence Modal */}
      <VariantSwitcherModal
        isOpen={isVariantModalOpen}
        onClose={() => setIsVariantModalOpen(false)}
      />

      {/* On-Device Quantized AI Copilot & Offline Tool Calling Modal */}
      <OfflineAiCopilotModal
        isOpen={isCopilotOpen}
        onClose={() => setIsCopilotOpen(false)}
      />

      {/* Full-Screen High-Priority Alarm Modal (Milestone 10) */}
      <HighPriorityAlarmModal />

      {/* Unified Downloads & Cloud Backup Hub */}
      <ApkExportModal
        isOpen={isExportModalOpen}
        onClose={() => setIsExportModalOpen(false)}
      />

      {/* Persistent Bottom Navigation */}
      <BottomNav />
    </div>
  );
};

export const App: React.FC = () => {
  return (
    <AppProvider>
      <AppContent />
    </AppProvider>
  );
};
export default App;
