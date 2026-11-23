import React from 'react';
import { useApp } from '../context/AppContext';
import { CalendarCheck, Clock, Sprout, BarChart3, Plus } from 'lucide-react';
import { soundManager } from '../utils/soundHaptics';

export const BottomNav: React.FC = () => {
  const { activeTab, setActiveTab, setIsActionSheetOpen } = useApp();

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
  const isInsightsActive = activeTab === 'insights' || activeTab === 'stats' || activeTab === 'reflect' || activeTab === 'journal' || activeTab === 'urge';

  return (
    <nav className="fixed bottom-0 left-0 right-0 z-40 bg-[var(--surface-glass)] backdrop-blur-xl border-t border-[var(--border-subtle)] shadow-[var(--shadow-elevated)] transition-colors pb-safe">
      <div className="max-w-md mx-auto flex items-center justify-around px-3 py-1.5 relative">
        {/* Destination 1: Home / Today */}
        <button
          onClick={() => handleTabClick('today')}
          aria-label="Home and Daily Focus"
          className={`flex flex-col items-center justify-center gap-1 min-w-[54px] min-h-[48px] py-1 px-2 rounded-2xl transition-all active:scale-95 ${
            isTodayActive
              ? 'text-[var(--accent-amber)] font-black'
              : 'text-[var(--text-muted)] hover:text-[var(--text-primary)] font-semibold'
          }`}
        >
          <div className={`p-1 rounded-xl transition-all ${isTodayActive ? 'text-[var(--accent-amber)] scale-110' : ''}`}>
            <CalendarCheck className="w-5 h-5 stroke-[2.2]" />
          </div>
          <span className="text-[10px] tracking-tight">Home</span>
        </button>

        {/* Destination 2: Time Block */}
        <button
          onClick={() => handleTabClick('timeblocking')}
          aria-label="Time Blocking and Timeline Schedule"
          className={`flex flex-col items-center justify-center gap-1 min-w-[54px] min-h-[48px] py-1 px-2 rounded-2xl transition-all active:scale-95 ${
            isTimeBlockActive
              ? 'text-[var(--accent-amber)] font-black'
              : 'text-[var(--text-muted)] hover:text-[var(--text-primary)] font-semibold'
          }`}
        >
          <div className={`p-1 rounded-xl transition-all ${isTimeBlockActive ? 'text-[var(--accent-amber)] scale-110' : ''}`}>
            <Clock className="w-5 h-5 stroke-[2.2]" />
          </div>
          <span className="text-[10px] tracking-tight">Time Block</span>
        </button>

        {/* Center Floating Speed Dial Action Button (+) */}
        <div className="relative -top-3 flex items-center justify-center px-1">
          <button
            onClick={() => {
              soundManager.playChime('click');
              setIsActionSheetOpen(true);
            }}
            aria-label="Quick Action Speed Dial"
            className="w-13 h-13 rounded-full bg-gradient-to-tr from-[#EA580C] via-[#F97316] to-[#FB923C] text-white flex items-center justify-center shadow-lg shadow-orange-500/35 hover:scale-105 active:scale-95 transition-all border-[3px] border-[var(--surface-card)]"
          >
            <Plus className="w-6 h-6 stroke-[3]" />
          </button>
        </div>



        {/* Destination 3: Life Systems & Growth Hub */}
        <button
          onClick={() => handleTabClick('growth')}
          aria-label="Life Systems and Growth Hub"
          className={`flex flex-col items-center justify-center gap-1 min-w-[54px] min-h-[48px] py-1 px-2 rounded-2xl transition-all active:scale-95 ${
            isGrowthActive
              ? 'text-[var(--accent-amber)] font-black'
              : 'text-[var(--text-muted)] hover:text-[var(--text-primary)] font-semibold'
          }`}
        >
          <div className={`p-1 rounded-xl transition-all ${isGrowthActive ? 'text-[var(--accent-amber)] scale-110' : ''}`}>
            <Sprout className="w-5 h-5 stroke-[2.2]" />
          </div>
          <span className="text-[10px] tracking-tight">Systems</span>
        </button>

        {/* Destination 4: Insights & Personal Analytics */}
        <button
          onClick={() => handleTabClick('insights')}
          aria-label="Analytics and Reflection"
          className={`flex flex-col items-center justify-center gap-1 min-w-[54px] min-h-[48px] py-1 px-2 rounded-2xl transition-all active:scale-95 ${
            isInsightsActive
              ? 'text-[var(--accent-amber)] font-black'
              : 'text-[var(--text-muted)] hover:text-[var(--text-primary)] font-semibold'
          }`}
        >
          <div className={`p-1 rounded-xl transition-all ${isInsightsActive ? 'text-[var(--accent-amber)] scale-110' : ''}`}>
            <BarChart3 className="w-5 h-5 stroke-[2.2]" />
          </div>
          <span className="text-[10px] tracking-tight">Insights</span>
        </button>
      </div>
    </nav>
  );
};
