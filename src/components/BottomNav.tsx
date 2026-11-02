import React from 'react';
import { useApp } from '../context/AppContext';
import { CalendarCheck, Dumbbell, Sprout, Heart, BarChart3, Plus } from 'lucide-react';
import { soundManager } from '../utils/soundHaptics';

export const BottomNav: React.FC = () => {
  const { activeTab, setActiveTab, setIsActionSheetOpen } = useApp();

  const handleTabClick = (tab: 'today' | 'body' | 'growth' | 'reflect' | 'insights') => {
    soundManager.playChime('click');
    setActiveTab(tab);
  };

  const isTodayActive = activeTab === 'today';
  const isBodyActive = activeTab === 'body' || activeTab === 'workout';
  const isGrowthActive = activeTab === 'growth' || activeTab === 'skills' || activeTab === 'learn' || activeTab === 'books' || activeTab === 'videos';
  const isReflectActive = activeTab === 'reflect' || activeTab === 'journal' || activeTab === 'urge';
  const isInsightsActive = activeTab === 'insights' || activeTab === 'stats';

  return (
    <nav className="fixed bottom-0 left-0 right-0 z-40 bg-[#141816]/95 backdrop-blur-md border-t border-[#384A41] shadow-2xl light:bg-white/95 light:border-[#E5E3DA]">
      <div className="max-w-lg mx-auto flex items-center justify-between px-3 py-1.5 relative">
        {/* Tab 1: Today */}
        <button
          onClick={() => handleTabClick('today')}
          aria-label="Today Execution Hub"
          className={`flex flex-col items-center justify-center gap-0.5 min-w-[48px] min-h-[44px] py-1 px-1.5 rounded-xl transition-all ${
            isTodayActive
              ? 'text-[#34D399] font-black light:text-[#2D6A4F]'
              : 'text-[#859A90] hover:text-[#F4F7F4] font-medium light:text-[#5C655E]'
          }`}
        >
          <div className={`p-1 rounded-xl transition-all ${isTodayActive ? 'bg-[#2A5643]/40 shadow-xs shadow-[#34D399]/20 scale-105 light:bg-[#E8F3ED]' : ''}`}>
            <CalendarCheck className="w-5 h-5 stroke-[2.2]" />
          </div>
          <span className="text-[10px] tracking-tight">Today</span>
        </button>

        {/* Tab 2: Body (Calisthenics & Fitness Hub) */}
        <button
          onClick={() => handleTabClick('body')}
          aria-label="Body Fitness & Heatmap Hub"
          className={`flex flex-col items-center justify-center gap-0.5 min-w-[48px] min-h-[44px] py-1 px-1.5 rounded-xl transition-all ${
            isBodyActive
              ? 'text-[#38BDF8] font-black light:text-[#0284C7]'
              : 'text-[#859A90] hover:text-[#F4F7F4] font-medium light:text-[#5C655E]'
          }`}
        >
          <div className={`p-1 rounded-xl transition-all ${isBodyActive ? 'bg-[#0369A1]/30 shadow-xs shadow-[#38BDF8]/20 scale-105 light:bg-[#E0F2FE]' : ''}`}>
            <Dumbbell className="w-5 h-5 stroke-[2.2]" />
          </div>
          <span className="text-[10px] tracking-tight">Body</span>
        </button>

        {/* Center Floating Speed Dial Button (+) */}
        <div className="relative -top-4 flex items-center justify-center px-1">
          <button
            onClick={() => {
              soundManager.playChime('click');
              setIsActionSheetOpen(true);
            }}
            aria-label="Quick Action Speed Dial"
            className="w-13 h-13 rounded-full bg-[#E5A93C] text-[#121413] flex items-center justify-center shadow-lg shadow-[#E5A93C]/40 hover:scale-110 active:scale-95 transition-all border-2 border-[#141816] light:border-white"
          >
            <Plus className="w-6 h-6 stroke-[3]" />
          </button>
        </div>

        {/* Tab 3: Growth (Mind Map & Skill Tree) */}
        <button
          onClick={() => handleTabClick('growth')}
          aria-label="Growth Mind Map & Skills"
          className={`flex flex-col items-center justify-center gap-0.5 min-w-[48px] min-h-[44px] py-1 px-1.5 rounded-xl transition-all ${
            isGrowthActive
              ? 'text-[#FBBF24] font-black light:text-[#D97706]'
              : 'text-[#859A90] hover:text-[#F4F7F4] font-medium light:text-[#5C655E]'
          }`}
        >
          <div className={`p-1 rounded-xl transition-all ${isGrowthActive ? 'bg-[#78350F]/30 shadow-xs shadow-[#FBBF24]/20 scale-105 light:bg-[#FEF3C7]' : ''}`}>
            <Sprout className="w-5 h-5 stroke-[2.2]" />
          </div>
          <span className="text-[10px] tracking-tight">Growth</span>
        </button>

        {/* Tab 4: Reflect (Active Recall, Journal & Virtues) */}
        <button
          onClick={() => handleTabClick('reflect')}
          aria-label="Reflect Journal & Virtues"
          className={`flex flex-col items-center justify-center gap-0.5 min-w-[48px] min-h-[44px] py-1 px-1.5 rounded-xl transition-all ${
            isReflectActive
              ? 'text-[#C084FC] font-black light:text-[#9333EA]'
              : 'text-[#859A90] hover:text-[#F4F7F4] font-medium light:text-[#5C655E]'
          }`}
        >
          <div className={`p-1 rounded-xl transition-all ${isReflectActive ? 'bg-[#581C87]/30 shadow-xs shadow-[#C084FC]/20 scale-105 light:bg-[#F3E8FF]' : ''}`}>
            <Heart className="w-5 h-5 stroke-[2.2]" />
          </div>
          <span className="text-[10px] tracking-tight">Reflect</span>
        </button>

        {/* Tab 5: Insights & Settings */}
        <button
          onClick={() => handleTabClick('insights')}
          aria-label="Insights Matrix & Alarms"
          className={`flex flex-col items-center justify-center gap-0.5 min-w-[48px] min-h-[44px] py-1 px-1.5 rounded-xl transition-all ${
            isInsightsActive
              ? 'text-[#34D399] font-black light:text-[#2D6A4F]'
              : 'text-[#859A90] hover:text-[#F4F7F4] font-medium light:text-[#5C655E]'
          }`}
        >
          <div className={`p-1 rounded-xl transition-all ${isInsightsActive ? 'bg-[#2A5643]/40 shadow-xs shadow-[#34D399]/20 scale-105 light:bg-[#E8F3ED]' : ''}`}>
            <BarChart3 className="w-5 h-5 stroke-[2.2]" />
          </div>
          <span className="text-[10px] tracking-tight">Insights</span>
        </button>
      </div>
    </nav>
  );
};
