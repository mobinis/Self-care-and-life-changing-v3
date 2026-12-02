import React from 'react';
import { useApp } from '../context/AppContext';
import { CalendarCheck, Clock, Sprout, BarChart3, Plus } from 'lucide-react';
import { soundManager } from '../utils/soundHaptics';
import { resolveBottomNavGroup } from '../utils/todayNavigation';

export const BottomNav: React.FC = () => {
  const { state, activeTab, setActiveTab, setIsActionSheetOpen } = useApp();

  const handleTabClick = (tab: 'today' | 'timeblocking' | 'growth' | 'insights') => {
    soundManager.playChime('click');
    setActiveTab(tab);
  };

  const navGroup = resolveBottomNavGroup(activeTab);
  const isTodayActive = navGroup === 'today';
  const isTimeBlockActive = navGroup === 'timeblocking';
  const isGrowthActive = navGroup === 'growth';
  const isInsightsActive = navGroup === 'insights';

  const isWide = state.themePersonalization?.desktopLayoutMode === 'wide';

  return (
    <nav
      aria-label="Primary navigation"
      className="fixed bottom-0 left-0 right-0 z-40 bg-[var(--surface)] border-t border-[var(--line)] transition-colors pb-safe"
    >
      <div
        className={`${
          isWide ? 'max-w-2xl' : 'max-w-md'
        } mx-auto flex items-center justify-around px-3 py-1 relative`}
      >
        {/* Destination 1: Home / Today */}
        <button
          type="button"
          onClick={() => handleTabClick('today')}
          aria-label="Home and Daily Focus"
          aria-current={isTodayActive ? 'page' : undefined}
          className={`relative flex flex-col items-center justify-center gap-0.5 min-w-[54px] min-h-[48px] py-1.5 px-2 rounded-[10px] transition-colors ${
            isTodayActive
              ? 'text-[var(--ember)] font-medium'
              : 'text-[var(--text-2)] hover:text-[var(--text)] font-normal'
          }`}
        >
          {isTodayActive && (
            <span aria-hidden="true" className="absolute top-0.5 left-1/2 -translate-x-1/2 w-5 h-0.5 rounded-full bg-[var(--ember)]" />
          )}
          <CalendarCheck className="w-5 h-5 stroke-[1.75]" />
          <span
            className={`text-[11px] tracking-tight whitespace-nowrap ${
              isTodayActive ? 'text-[var(--ember-text)]' : ''
            }`}
          >
            Home
          </span>
        </button>

        {/* Destination 2: Time Block */}
        <button
          type="button"
          onClick={() => handleTabClick('timeblocking')}
          aria-label="Time Blocking and Timeline Schedule"
          aria-current={isTimeBlockActive ? 'page' : undefined}
          className={`relative flex flex-col items-center justify-center gap-0.5 min-w-[54px] min-h-[48px] py-1.5 px-2 rounded-[10px] transition-colors ${
            isTimeBlockActive
              ? 'text-[var(--ember)] font-medium'
              : 'text-[var(--text-2)] hover:text-[var(--text)] font-normal'
          }`}
        >
          {isTimeBlockActive && (
            <span aria-hidden="true" className="absolute top-0.5 left-1/2 -translate-x-1/2 w-5 h-0.5 rounded-full bg-[var(--ember)]" />
          )}
          <Clock className="w-5 h-5 stroke-[1.75]" />
          <span
            className={`text-[11px] tracking-tight whitespace-nowrap ${
              isTimeBlockActive ? 'text-[var(--ember-text)]' : ''
            }`}
          >
            Time Block
          </span>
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
            className="w-14 h-14 min-w-[56px] min-h-[56px] rounded-full bg-[var(--primary)] text-[var(--on-primary)] flex items-center justify-center border-2 border-[var(--surface)] hover:opacity-90 transition-opacity"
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
          className={`relative flex flex-col items-center justify-center gap-0.5 min-w-[54px] min-h-[48px] py-1.5 px-2 rounded-[10px] transition-colors ${
            isGrowthActive
              ? 'text-[var(--ember)] font-medium'
              : 'text-[var(--text-2)] hover:text-[var(--text)] font-normal'
          }`}
        >
          {isGrowthActive && (
            <span aria-hidden="true" className="absolute top-0.5 left-1/2 -translate-x-1/2 w-5 h-0.5 rounded-full bg-[var(--ember)]" />
          )}
          <Sprout className="w-5 h-5 stroke-[1.75]" />
          <span
            className={`text-[11px] tracking-tight whitespace-nowrap ${
              isGrowthActive ? 'text-[var(--ember-text)]' : ''
            }`}
          >
            Systems
          </span>
        </button>

        {/* Destination 4: Insights & Personal Analytics */}
        <button
          type="button"
          onClick={() => handleTabClick('insights')}
          aria-label="Analytics and Reflection"
          aria-current={isInsightsActive ? 'page' : undefined}
          className={`relative flex flex-col items-center justify-center gap-0.5 min-w-[54px] min-h-[48px] py-1.5 px-2 rounded-[10px] transition-colors ${
            isInsightsActive
              ? 'text-[var(--ember)] font-medium'
              : 'text-[var(--text-2)] hover:text-[var(--text)] font-normal'
          }`}
        >
          {isInsightsActive && (
            <span aria-hidden="true" className="absolute top-0.5 left-1/2 -translate-x-1/2 w-5 h-0.5 rounded-full bg-[var(--ember)]" />
          )}
          <BarChart3 className="w-5 h-5 stroke-[1.75]" />
          <span
            className={`text-[11px] tracking-tight whitespace-nowrap ${
              isInsightsActive ? 'text-[var(--ember-text)]' : ''
            }`}
          >
            Insights
          </span>
        </button>
      </div>
    </nav>
  );
};
