import React, { useState, useEffect } from 'react';
import { AppProvider, useApp } from './context/AppContext';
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
    <div className="min-h-screen bg-[var(--bg-canvas)] flex flex-col items-center justify-center p-6 text-center transition-colors">
      <div className="w-16 h-16 rounded-3xl bg-[var(--surface-card)] border border-[var(--accent-sage)] text-[var(--accent-sage)] flex items-center justify-center text-3xl shadow-xl mb-4">
        <Lock className="w-8 h-8" />
      </div>
      <h2 className="text-xl font-black text-[var(--text-primary)]">BloomQuest</h2>
      <p className="text-xs text-[var(--text-muted)] mt-1 mb-6">Enter your 4-digit PIN to access your sanctuary</p>

      {/* 4 dots */}
      <div className={`flex gap-4 mb-8 ${pinError ? 'animate-shake' : ''}`}>
        {[0, 1, 2, 3].map(idx => (
          <div
            key={idx}
            className={`w-4 h-4 rounded-full border-2 transition-all ${
              pinInput.length > idx
                ? pinError
                  ? 'bg-[#B91C1C] border-[#B91C1C]'
                  : 'bg-[var(--accent-sage)] border-[var(--accent-sage)] scale-110 shadow-sm'
                : 'bg-transparent border-[var(--border-subtle)]'
            }`}
          />
        ))}
      </div>

      {/* 3x4 Keypad */}
      <div className="grid grid-cols-3 gap-3 w-full max-w-xs">
        {['1', '2', '3', '4', '5', '6', '7', '8', '9'].map(d => (
          <button
            key={d}
            onClick={() => handleDigit(d)}
            className="h-14 rounded-2xl bg-[var(--surface-card)] border border-[var(--border-subtle)] text-lg font-bold text-[var(--text-primary)] hover:border-[var(--accent-sage)] active:scale-95 transition-all shadow-xs"
          >
            {d}
          </button>
        ))}
        <div />
        <button
          onClick={() => handleDigit('0')}
          className="h-14 rounded-2xl bg-[var(--surface-card)] border border-[var(--border-subtle)] text-lg font-bold text-[var(--text-primary)] hover:border-[var(--accent-sage)] active:scale-95 transition-all shadow-xs"
        >
          0
        </button>
        <button
          onClick={() => setPinInput(prev => prev.slice(0, -1))}
          className="h-14 rounded-2xl bg-[var(--surface-card)] border border-[var(--border-subtle)] text-xs font-bold text-[var(--text-muted)] active:scale-95 transition-all shadow-xs"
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

  // Sync Android system bar light/dark theme cleanly inside native WebView APK
  useEffect(() => {
    try {
      window.BloomQuestNative?.setSystemTheme?.(Boolean(state.isDarkMode));
    } catch {
      // ignore in browser
    }
  }, [state.isDarkMode]);

  // Native Android hardware Back button handler: close top modal or navigate back to Home tab before exiting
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
        setActiveTab('today');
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
    setActiveTab,
    setIsActionSheetOpen,
    setIsQuickAddOpen,
    setIsReminderModalOpen,
    setIsCopilotOpen,
    setIsExportModalOpen,
    setIsVariantModalOpen
  ]);

  // Global Keyboard Shortcut: Pressing 'q' or 'Ctrl+K' when outside input fields triggers Quick Add
  useEffect(() => {
    const handleKeyDown = (e: KeyboardEvent) => {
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
  }, [openQuickAdd]);

  if (state.pinLockEnabled && state.lockAppLaunch && !isUnlocked) {
    return <FullAppPinLock />;
  }

  return (
    <div className="min-h-screen bg-[var(--bg-canvas)] text-[var(--text-primary)] pb-24 transition-colors">
      <div className="max-w-5xl mx-auto px-3 py-3 sm:px-5 sm:py-4 lg:px-6 flex flex-col gap-4">
        {/* Header Bar */}
        <HeaderBar />

        {/* Active Screen (5-Destination Modern Glass Architecture) */}
        <main>
          {activeTab === 'today' && <TodayScreen />}
          {activeTab === 'timeblocking' && <TimeBlockingView />}
          {(activeTab === 'growth' || activeTab === 'systems' || activeTab === 'mindmap' || activeTab === 'body' || activeTab === 'workout' || activeTab === 'skills' || activeTab === 'learn' || activeTab === 'books' || activeTab === 'videos' || activeTab === 'studio' || activeTab === 'things_learned') && (
            <GrowthScreen />
          )}
          {(activeTab === 'reflect' || activeTab === 'journal') && <ReflectScreen />}
          {(activeTab === 'insights' || activeTab === 'stats') && <StatsScreen />}
          {activeTab === 'urge' && <UrgeSurfingScreen />}
          {activeTab === 'settings' && <SettingsScreen />}
        </main>
      </div>

      {/* Global Toast Notification */}
      {toastMessage && (
        <div
          role="status"
          className="fixed bottom-20 left-1/2 -translate-x-1/2 z-50 max-w-[calc(100vw-24px)] px-4 py-2.5 rounded-2xl bg-[var(--surface-card)] border border-[var(--accent-sage)] text-xs font-bold text-[var(--text-primary)] shadow-2xl flex items-center gap-2 animate-fade-in"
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
