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
import { WeeklySystemReviewCard } from '../components/systems/WeeklySystemReviewCard';

export const StatsScreen: React.FC = () => {
  const { state } = useApp();
  const [statsSubTab, setStatsSubTab] = useState<'radar' | 'matrix' | 'analytics' | 'alarms' | 'themes' | 'backups'>('radar');

  const analytics = computeAnalytics(state);
  const insights = computeWeeklyInsights(state);

  return (
    <div className="flex flex-col gap-4">
      {/* Sub-Tab Navigation Bar */}
      <div className="grid grid-cols-2 sm:flex sm:flex-wrap items-center gap-1.5 p-1.5 rounded-2xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] shadow-xs">
        <button
          onClick={() => {
            soundManager.playChime('click');
            setStatsSubTab('radar');
          }}
          className={`py-2 px-2.5 min-h-[36px] rounded-xl text-xs font-black transition-all flex items-center justify-center gap-1.5 ${
            statsSubTab === 'radar'
              ? 'bg-[var(--accent-sage)] text-white shadow-xs'
              : 'text-[var(--text-secondary)] hover:text-[var(--text-primary)]'
          }`}
        >
          <span>🧭</span>
          <span className="truncate">Radar Balance</span>
        </button>

        <button
          onClick={() => {
            soundManager.playChime('click');
            setStatsSubTab('matrix');
          }}
          className={`py-2 px-2.5 min-h-[36px] rounded-xl text-xs font-black transition-all flex items-center justify-center gap-1.5 ${
            statsSubTab === 'matrix'
              ? 'bg-[var(--accent-sage)] text-white shadow-xs'
              : 'text-[var(--text-secondary)] hover:text-[var(--text-primary)]'
          }`}
        >
          <span>📊</span>
          <span className="truncate">28-Day Matrix</span>
        </button>

        <button
          onClick={() => {
            soundManager.playChime('click');
            setStatsSubTab('analytics');
          }}
          className={`py-2 px-2.5 min-h-[36px] rounded-xl text-xs font-black transition-all flex items-center justify-center gap-1.5 ${
            statsSubTab === 'analytics'
              ? 'bg-[var(--accent-sage)] text-white shadow-xs'
              : 'text-[var(--text-secondary)] hover:text-[var(--text-primary)]'
          }`}
        >
          <BarChart3 className="w-3.5 h-3.5 shrink-0" />
          <span className="truncate">Deep Analytics</span>
        </button>

        <button
          onClick={() => {
            soundManager.playChime('click');
            setStatsSubTab('alarms');
          }}
          className={`py-2 px-2.5 min-h-[36px] rounded-xl text-xs font-black transition-all flex items-center justify-center gap-1.5 ${
            statsSubTab === 'alarms'
              ? 'bg-[var(--accent-sage)] text-white shadow-xs'
              : 'text-[var(--text-secondary)] hover:text-[var(--text-primary)]'
          }`}
        >
          <span>⏰</span>
          <span className="truncate">Multi-Day Alarms</span>
        </button>

        <button
          onClick={() => {
            soundManager.playChime('click');
            setStatsSubTab('themes');
          }}
          className={`py-2 px-2.5 min-h-[36px] rounded-xl text-xs font-black transition-all flex items-center justify-center gap-1.5 ${
            statsSubTab === 'themes'
              ? 'bg-[var(--accent-sage)] text-white shadow-xs'
              : 'text-[var(--text-secondary)] hover:text-[var(--text-primary)]'
          }`}
        >
          <Palette className="w-3.5 h-3.5 shrink-0" />
          <span className="truncate">Themes & UI</span>
        </button>

        <button
          onClick={() => {
            soundManager.playChime('click');
            setStatsSubTab('backups');
          }}
          className={`py-2 px-2.5 min-h-[36px] rounded-xl text-xs font-black transition-all flex items-center justify-center gap-1.5 ${
            statsSubTab === 'backups'
              ? 'bg-[var(--accent-sage)] text-white shadow-xs'
              : 'text-[var(--text-secondary)] hover:text-[var(--text-primary)]'
          }`}
        >
          <Database className="w-3.5 h-3.5 shrink-0" />
          <span className="truncate">Safeguards & Backups</span>
        </button>
      </div>

      {/* 0. Pillar Balance Radar Chart View + Weekly Systems Summary */}
      {statsSubTab === 'radar' && (
        <div className="flex flex-col gap-4">
          <PillarBalanceRadarChart />
          <WeeklySystemReviewCard />
        </div>
      )}

      {/* 1. Multi-Heatmap Matrix View */}
      {statsSubTab === 'matrix' && <MultiHeatMapMatrix />}

      {/* 2. Visual Analytics View */}
      {statsSubTab === 'analytics' && (
        <div className="flex flex-col gap-4">
          <VisualAnalyticsView />
          <WeeklySystemReviewCard />
        </div>
      )}

      {/* 3. Multi-Day Alarms View */}
      {statsSubTab === 'alarms' && <MultiDayAlarmManager />}

      {/* 4. Themes & Layouts Manager (M9) */}
      {statsSubTab === 'themes' && <ThemePersonalizationManager />}

      {/* 5. Safeguards, Privacy & Backups Hub (BQ-021) */}
      {statsSubTab === 'backups' && <DataSafeguardsHub />}
    </div>
  );
};
