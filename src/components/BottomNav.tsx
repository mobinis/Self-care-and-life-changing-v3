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
    <nav className="fixed bottom-0 left-0 right-0 z-40 bg-[#121513]/90 backdrop-blur-xl border-t border-[#283329] shadow-2xl light:bg-white/90 light:border-[#E2E8DF]">
      <div className="max-w-lg mx-auto flex items-center justify-between px-3 py-1.5 relative">
        {/* Destination 1: Today */}
        <button
          onClick={() => handleTabClick('today')}
          aria-label="Today Routine & Habits"
          className={`flex flex-col items-center justify-center gap-0.5 min-w-[56px] min-h-[44px] py-1 px-1.5 rounded-xl transition-all ${
            isTodayActive
              ? 'text-[#87A96B] font-black light:text-[#3D7D62]'
              : 'text-[#859A90] hover:text-[#F4F7F2] font-medium light:text-[#627265]'
          }`}
        >
          <div className={`p-1 rounded-xl transition-all ${isTodayActive ? 'bg-[#87A96B]/20 shadow-xs scale-105 light:bg-[#3D7D62]/15' : ''}`}>
            <CalendarCheck className="w-5 h-5 stroke-[2.2]" />
          </div>
          <span className="text-[10px] tracking-tight">Today</span>
        </button>

        {/* Destination 2: Time Block (First-Class Core Pillar) */}
        <button
          onClick={() => handleTabClick('timeblocking')}
          aria-label="Time Blocking & Timeline"
          className={`flex flex-col items-center justify-center gap-0.5 min-w-[56px] min-h-[44px] py-1 px-1.5 rounded-xl transition-all ${
            isTimeBlockActive
              ? 'text-[#60A5FA] font-black light:text-[#2563EB]'
              : 'text-[#859A90] hover:text-[#F4F7F2] font-medium light:text-[#627265]'
          }`}
        >
          <div className={`p-1 rounded-xl transition-all ${isTimeBlockActive ? 'bg-[#60A5FA]/20 shadow-xs scale-105 light:bg-[#2563EB]/15' : ''}`}>
            <Clock className="w-5 h-5 stroke-[2.2]" />
          </div>
          <span className="text-[10px] tracking-tight">Time Block</span>
        </button>

        {/* Center Speed Dial Button (+) */}
        <div className="relative -top-4 flex items-center justify-center px-1">
          <button
            onClick={() => {
              soundManager.playChime('click');
              setIsActionSheetOpen(true);
            }}
            aria-label="Quick Action Speed Dial"
            className="w-13 h-13 rounded-full bg-[#E5A93C] text-[#121513] flex items-center justify-center shadow-lg shadow-[#E5A93C]/40 hover:scale-110 active:scale-95 transition-all border-2 border-[#121513] light:border-white light:bg-[#D97706] light:text-white"
          >
            <Plus className="w-6 h-6 stroke-[3]" />
          </button>
        </div>

        {/* Destination 3: Growth (Skills, 14 Domains, Roadmaps) */}
        <button
          onClick={() => handleTabClick('growth')}
          aria-label="Growth Lab & Life Domains"
          className={`flex flex-col items-center justify-center gap-0.5 min-w-[56px] min-h-[44px] py-1 px-1.5 rounded-xl transition-all ${
            isGrowthActive
              ? 'text-[#FBBF24] font-black light:text-[#D97706]'
              : 'text-[#859A90] hover:text-[#F4F7F2] font-medium light:text-[#627265]'
          }`}
        >
          <div className={`p-1 rounded-xl transition-all ${isGrowthActive ? 'bg-[#FBBF24]/20 shadow-xs scale-105 light:bg-[#FEF3C7]' : ''}`}>
            <Sprout className="w-5 h-5 stroke-[2.2]" />
          </div>
          <span className="text-[10px] tracking-tight">Growth</span>
        </button>

        {/* Destination 4: Insights & Reflection */}
        <button
          onClick={() => handleTabClick('insights')}
          aria-label="Analytics & Reflection"
          className={`flex flex-col items-center justify-center gap-0.5 min-w-[56px] min-h-[44px] py-1 px-1.5 rounded-xl transition-all ${
            isInsightsActive
              ? 'text-[#C084FC] font-black light:text-[#9333EA]'
              : 'text-[#859A90] hover:text-[#F4F7F2] font-medium light:text-[#627265]'
          }`}
        >
          <div className={`p-1 rounded-xl transition-all ${isInsightsActive ? 'bg-[#C084FC]/20 shadow-xs scale-105 light:bg-[#F3E8FF]' : ''}`}>
            <BarChart3 className="w-5 h-5 stroke-[2.2]" />
          </div>
          <span className="text-[10px] tracking-tight">Insights</span>
        </button>
      </div>
    </nav>
  );
};
