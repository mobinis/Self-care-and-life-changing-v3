import React from 'react';
import { useApp } from '../context/AppContext';
import { CalendarCheck, Clock, Sprout, BarChart3, Plus } from 'lucide-react';
import { soundManager } from '../utils/soundHaptics';

export const BottomNav: React.FC = () => {
  const { state, activeTab, setActiveTab, setIsActionSheetOpen } = useApp();

  const handleTabClick = (tab: 'today' | 'timeblocking' | 'growth' | 'insights') => {
    soundManager.playChime('click');
    setActiveTab(tab);
  };

  const isTodayActive = activeTab === 'today';
  const isTimeBlockActive = activeTab === 'timeblocking';
  const isGrowthActive =
    activeTab === 'growth' ||
    activeTab === 'systems' ||
    activeTab === 'mindmap' ||
    activeTab === 'things_learned' ||
    activeTab === 'body' ||
    activeTab === 'workout' ||
    activeTab === 'skills' ||
    activeTab === 'learn' ||
    activeTab === 'books' ||
    activeTab === 'videos' ||
    activeTab === 'studio';
  const isInsightsActive =
    activeTab === 'insights' ||
    activeTab === 'stats' ||
    activeTab === 'reflect' ||
    activeTab === 'journal' ||
    activeTab === 'urge';

  const isWide = state.themePersonalization?.desktopLayoutMode === 'wide';

  return (
    <nav
      aria-label="Primary navigation"
      className="fixed bottom-0 left-0 right-0 z-40 bg-[var(--surface)] border-t border-[var(--line)] transition-colors pb-safe"
    >
      <div
        className={`${
          isWide ? 'max-w-xl' : 'max-w-md'
        } mx-auto flex items-center justify-around px-3 py-1.5 relative`}
      >
        {/* Destination 1: Home / Today */}
        <button
          type="button"
          onClick={() => handleTabClick('today')}
          aria-label="Home and Daily Focus"
          aria-current={isTodayActive ? 'page' : undefined}
          className={`flex flex-col items-center justify-center gap-1 min-w-[54px] min-h-[48px] py-1 px-2 rounded-[10px] transition-colors ${
            isTodayActive
              ? 'text-[var(--ember)] font-medium'
              : 'text-[var(--text-2)] hover:text-[var(--text)] font-normal'
          }`}
        >
          <CalendarCheck className="w-5 h-5 stroke-[1.75]" />
          <span className="text-[11px] tracking-tight whitespace-nowrap">Home</span>
        </button>

        {/* Destination 2: Time Block */}
        <button
          type="button"
          onClick={() => handleTabClick('timeblocking')}
          aria-label="Time Blocking and Timeline Schedule"
          aria-current={isTimeBlockActive ? 'page' : undefined}
          className={`flex flex-col items-center justify-center gap-1 min-w-[54px] min-h-[48px] py-1 px-2 rounded-[10px] transition-colors ${
            isTimeBlockActive
              ? 'text-[var(--ember)] font-medium'
              : 'text-[var(--text-2)] hover:text-[var(--text)] font-normal'
          }`}
        >
          <Clock className="w-5 h-5 stroke-[1.75]" />
          <span className="text-[11px] tracking-tight whitespace-nowrap">Time Block</span>
        </button>

        {/* Center Flat Ink Quick Action (+) */}
        <div className="relative -top-2 flex items-center justify-center px-1">
          <button
            type="button"
            onClick={() => {
              soundManager.playChime('click');
              setIsActionSheetOpen(true);
            }}
            aria-label="Quick Action Speed Dial"
            className="w-14 h-14 min-w-[56px] min-h-[56px] rounded-full bg-[var(--primary)] text-[var(--on-primary)] flex items-center justify-center border-2 border-[var(--bg)] hover:opacity-90 transition-opacity"
          >
            <Plus className="w-6 h-6 stroke-[2]" />
          </button>
        </div>

        {/* Destination 3: Life Systems & Growth Hub */}
        <button
          type="button"
          onClick={() => handleTabClick('growth')}
          aria-label="Life Systems and Growth Hub"
          aria-current={isGrowthActive ? 'page' : undefined}
          className={`flex flex-col items-center justify-center gap-1 min-w-[54px] min-h-[48px] py-1 px-2 rounded-[10px] transition-colors ${
            isGrowthActive
              ? 'text-[var(--ember)] font-medium'
              : 'text-[var(--text-2)] hover:text-[var(--text)] font-normal'
          }`}
        >
          <Sprout className="w-5 h-5 stroke-[1.75]" />
          <span className="text-[11px] tracking-tight whitespace-nowrap">Systems</span>
        </button>

        {/* Destination 4: Insights & Personal Analytics */}
        <button
          type="button"
          onClick={() => handleTabClick('insights')}
          aria-label="Analytics and Reflection"
          aria-current={isInsightsActive ? 'page' : undefined}
          className={`flex flex-col items-center justify-center gap-1 min-w-[54px] min-h-[48px] py-1 px-2 rounded-[10px] transition-colors ${
            isInsightsActive
              ? 'text-[var(--ember)] font-medium'
              : 'text-[var(--text-2)] hover:text-[var(--text)] font-normal'
          }`}
        >
          <BarChart3 className="w-5 h-5 stroke-[1.75]" />
          <span className="text-[11px] tracking-tight whitespace-nowrap">Insights</span>
        </button>
      </div>
    </nav>
  );
};
