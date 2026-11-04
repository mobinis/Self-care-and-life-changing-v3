import React, { useState } from 'react';
import { useApp } from '../context/AppContext';
import { computeAnalytics, computeWeeklyInsights } from '../utils/analytics';
import { BarChart3, Database, Palette } from 'lucide-react';
import { VisualAnalyticsView } from '../components/analytics/VisualAnalyticsView';
import { MultiHeatMapMatrix } from '../components/analytics/MultiHeatMapMatrix';
import { PillarBalanceRadarChart } from '../components/analytics/PillarBalanceRadarChart';
import { MultiDayAlarmManager } from '../components/reminders/MultiDayAlarmManager';
import { DataSafeguardsHub } from '../components/settings/DataSafeguardsHub';
import { ThemePersonalizationManager } from '../components/settings/ThemePersonalizationManager';
import { soundManager } from '../utils/soundHaptics';

export const StatsScreen: React.FC = () => {
  const { state } = useApp();
  const [statsSubTab, setStatsSubTab] = useState<'radar' | 'matrix' | 'analytics' | 'alarms' | 'themes' | 'backups'>('radar');

  const analytics = computeAnalytics(state);
  const insights = computeWeeklyInsights(state);

  return (
    <div className="flex flex-col gap-4">
      {/* Sub-Tab Navigation Bar */}
      <div className="flex items-center gap-1 p-1 rounded-2xl bg-[#1B211E] border border-[#384A41] overflow-x-auto shadow-xs light:bg-white light:border-[#E5E3DA] scrollbar-none">
        <button
          onClick={() => {
            soundManager.playChime('click');
            setStatsSubTab('radar');
          }}
          className={`py-2 px-3 rounded-xl text-xs font-black shrink-0 transition-all flex items-center justify-center gap-1.5 ${
            statsSubTab === 'radar'
              ? 'bg-[#3D7D62] text-white shadow-sm'
              : 'text-[#859A90] hover:text-[#F4F7F4] light:text-[#5C655E]'
          }`}
        >
          <span>🕸️ Radar Balance</span>
        </button>

        <button
          onClick={() => {
            soundManager.playChime('click');
            setStatsSubTab('matrix');
          }}
          className={`py-2 px-3 rounded-xl text-xs font-black shrink-0 transition-all flex items-center justify-center gap-1.5 ${
            statsSubTab === 'matrix'
              ? 'bg-[#3D7D62] text-white shadow-sm'
              : 'text-[#859A90] hover:text-[#F4F7F4] light:text-[#5C655E]'
          }`}
        >
          <span>📊 28-Day Matrix</span>
        </button>

        <button
          onClick={() => {
            soundManager.playChime('click');
            setStatsSubTab('analytics');
          }}
          className={`py-2 px-3 rounded-xl text-xs font-black shrink-0 transition-all flex items-center justify-center gap-1.5 ${
            statsSubTab === 'analytics'
              ? 'bg-[#3D7D62] text-white shadow-sm'
              : 'text-[#859A90] hover:text-[#F4F7F4] light:text-[#5C655E]'
          }`}
        >
          <BarChart3 className="w-3.5 h-3.5" />
          <span>Deep Analytics</span>
        </button>

        <button
          onClick={() => {
            soundManager.playChime('click');
            setStatsSubTab('alarms');
          }}
          className={`py-2 px-3 rounded-xl text-xs font-black shrink-0 transition-all flex items-center justify-center gap-1.5 ${
            statsSubTab === 'alarms'
              ? 'bg-[#3D7D62] text-white shadow-sm'
              : 'text-[#859A90] hover:text-[#F4F7F4] light:text-[#5C655E]'
          }`}
        >
          <span>⏰ Multi-Day Alarms</span>
        </button>

        <button
          onClick={() => {
            soundManager.playChime('click');
            setStatsSubTab('themes');
          }}
          className={`py-2 px-3 rounded-xl text-xs font-black shrink-0 transition-all flex items-center justify-center gap-1.5 ${
            statsSubTab === 'themes'
              ? 'bg-[#3D7D62] text-white shadow-sm'
              : 'text-[#859A90] hover:text-[#F4F7F4] light:text-[#5C655E]'
          }`}
        >
          <Palette className="w-3.5 h-3.5" />
          <span>Themes & UI</span>
        </button>

        <button
          onClick={() => {
            soundManager.playChime('click');
            setStatsSubTab('backups');
          }}
          className={`py-2 px-3 rounded-xl text-xs font-black shrink-0 transition-all flex items-center justify-center gap-1.5 ${
            statsSubTab === 'backups'
              ? 'bg-[#3D7D62] text-white shadow-sm'
              : 'text-[#859A90] hover:text-[#F4F7F4] light:text-[#5C655E]'
          }`}
        >
          <Database className="w-3.5 h-3.5" />
          <span>Safeguards & Backups</span>
        </button>
      </div>

      {/* 0. Pillar Balance Radar Chart View */}
      {statsSubTab === 'radar' && <PillarBalanceRadarChart />}

      {/* 1. Multi-Heatmap Matrix View */}
      {statsSubTab === 'matrix' && <MultiHeatMapMatrix />}

      {/* 2. Visual Analytics View */}
      {statsSubTab === 'analytics' && <VisualAnalyticsView />}

      {/* 3. Multi-Day Alarms View */}
      {statsSubTab === 'alarms' && <MultiDayAlarmManager />}

      {/* 4. Themes & Layouts Manager (M9) */}
      {statsSubTab === 'themes' && <ThemePersonalizationManager />}

      {/* 5. Safeguards, Privacy & Backups Hub (BQ-021) */}
      {statsSubTab === 'backups' && <DataSafeguardsHub />}
    </div>
  );
};
