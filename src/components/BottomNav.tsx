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
  const isGrowthActive = activeTab === 'growth' || activeTab === 'body' || activeTab === 'workout' || activeTab === 'skills' || activeTab === 'learn' || activeTab === 'books' || activeTab === 'videos' || activeTab === 'studio';
  const isInsightsActive = activeTab === 'insights' || activeTab === 'stats' || activeTab === 'reflect' || activeTab === 'journal' || activeTab === 'urge';

  return (
    <nav className="fixed bottom-0 left-0 right-0 z-40 bg-[var(--surface-card)] border-t border-[var(--border-subtle)] shadow-[var(--shadow-elevated)] transition-colors">
      <div className="max-w-lg mx-auto flex items-center justify-between px-3 py-2 relative">
        {/* Destination 1: Today */}
        <button
          onClick={() => handleTabClick('today')}
          aria-label="Today Routine & Habits"
          className={`flex flex-col items-center justify-center gap-0.5 min-w-[58px] min-h-[48px] py-1 px-1.5 rounded-2xl transition-all ${
            isTodayActive
              ? 'text-[var(--accent-sage)] font-black'
              : 'text-[var(--text-muted)] hover:text-[var(--text-primary)] font-medium'
          }`}
        >
          <div className={`p-1.5 rounded-xl transition-all ${isTodayActive ? 'bg-[var(--accent-sage-light)] shadow-xs scale-105' : ''}`}>
            <CalendarCheck className="w-5 h-5 stroke-[2.2]" />
          </div>
          <span className="text-[11px] tracking-tight">Today</span>
        </button>

        {/* Destination 2: Time Block (First-Class Core Pillar) */}
        <button
          onClick={() => handleTabClick('timeblocking')}
          aria-label="Time Blocking & Timeline"
          className={`flex flex-col items-center justify-center gap-0.5 min-w-[58px] min-h-[48px] py-1 px-1.5 rounded-2xl transition-all ${
            isTimeBlockActive
              ? 'text-[var(--accent-amber)] font-black'
              : 'text-[var(--text-muted)] hover:text-[var(--text-primary)] font-medium'
          }`}
        >
          <div className={`p-1.5 rounded-xl transition-all ${isTimeBlockActive ? 'bg-[var(--accent-amber-light)] shadow-xs scale-105' : ''}`}>
            <Clock className="w-5 h-5 stroke-[2.2]" />
          </div>
          <span className="text-[11px] tracking-tight">Time Block</span>
        </button>

        {/* Center Speed Dial Button (+) */}
        <div className="relative -top-4 flex items-center justify-center px-1">
          <button
            onClick={() => {
              soundManager.playChime('click');
              setIsActionSheetOpen(true);
            }}
            aria-label="Quick Action Speed Dial"
            className="w-13 h-13 rounded-full bg-[var(--accent-amber)] text-white flex items-center justify-center shadow-lg shadow-[var(--accent-amber)]/30 hover:scale-105 active:scale-95 transition-all border-2 border-[var(--surface-card)]"
          >
            <Plus className="w-6 h-6 stroke-[3]" />
          </button>
        </div>

        {/* Destination 3: Growth (Skills, 14 Domains, Roadmaps) */}
        <button
          onClick={() => handleTabClick('growth')}
          aria-label="Growth Lab & Life Domains"
          className={`flex flex-col items-center justify-center gap-0.5 min-w-[58px] min-h-[48px] py-1 px-1.5 rounded-2xl transition-all ${
            isGrowthActive
              ? 'text-[var(--accent-sage)] font-black'
              : 'text-[var(--text-muted)] hover:text-[var(--text-primary)] font-medium'
          }`}
        >
          <div className={`p-1.5 rounded-xl transition-all ${isGrowthActive ? 'bg-[var(--accent-sage-light)] shadow-xs scale-105' : ''}`}>
            <Sprout className="w-5 h-5 stroke-[2.2]" />
          </div>
          <span className="text-[11px] tracking-tight">Growth</span>
        </button>

        {/* Destination 4: Insights & Reflection */}
        <button
          onClick={() => handleTabClick('insights')}
          aria-label="Analytics & Reflection"
          className={`flex flex-col items-center justify-center gap-0.5 min-w-[58px] min-h-[48px] py-1 px-1.5 rounded-2xl transition-all ${
            isInsightsActive
              ? 'text-[var(--accent-purple)] font-black'
              : 'text-[var(--text-muted)] hover:text-[var(--text-primary)] font-medium'
          }`}
        >
          <div className={`p-1.5 rounded-xl transition-all ${isInsightsActive ? 'bg-[var(--accent-purple)]/15 shadow-xs scale-105' : ''}`}>
            <BarChart3 className="w-5 h-5 stroke-[2.2]" />
          </div>
          <span className="text-[11px] tracking-tight">Insights</span>
        </button>
      </div>
    </nav>
  );
};
