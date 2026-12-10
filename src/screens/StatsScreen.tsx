import React, { useState } from 'react';
import { useApp } from '../context/AppContext';
import {
  Compass,
  CalendarDays,
  BarChart3,
  AlarmClock,
  Palette,
  Database
} from 'lucide-react';
import { VisualAnalyticsView } from '../components/analytics/VisualAnalyticsView';
import { MultiHeatMapMatrix } from '../components/analytics/MultiHeatMapMatrix';
import { PillarBalanceRadarChart } from '../components/analytics/PillarBalanceRadarChart';
import { MultiDayAlarmManager } from '../components/reminders/MultiDayAlarmManager';
import { DataSafeguardsHub } from '../components/settings/DataSafeguardsHub';
import { ThemePersonalizationManager } from '../components/settings/ThemePersonalizationManager';
import { soundManager } from '../utils/soundHaptics';
import { WeeklySystemReviewCard } from '../components/systems/WeeklySystemReviewCard';
import { IsolatedPluginSlotSection } from '../components/plugins/IsolatedPluginSlotSection';

export const StatsScreen: React.FC = () => {
  const { state, level, currentXp, neededXp, rankTitle } = useApp();
  const [statsSubTab, setStatsSubTab] = useState<
    'radar' | 'matrix' | 'analytics' | 'alarms' | 'themes' | 'backups'
  >('radar');

  const progressPercent = Math.min(100, Math.round((currentXp / Math.max(1, neededXp)) * 100));

  const subTabs: Array<{
    id: typeof statsSubTab;
    label: string;
    Icon: React.ComponentType<{ className?: string }>;
  }> = [
    { id: 'radar', label: 'Radar Balance', Icon: Compass },
    { id: 'matrix', label: '28-Day Matrix', Icon: CalendarDays },
    { id: 'analytics', label: 'Deep Analytics', Icon: BarChart3 },
    { id: 'alarms', label: 'Multi-Day Alarms', Icon: AlarmClock },
    { id: 'themes', label: 'Themes & UI', Icon: Palette },
    { id: 'backups', label: 'Backups', Icon: Database }
  ];

  return (
    <div className="flex flex-col gap-4">
      {/* Progression Card (Consolidated from HeaderBar into Insights) */}
      <section
        aria-label="Practice Progression"
        className="p-4 rounded-xl bg-[var(--surface)] border border-[var(--line)] flex flex-col gap-2.5 transition-colors"
      >
        <div className="flex items-baseline justify-between gap-3 flex-wrap">
          <div className="min-w-0">
            <div className="text-[12px] font-medium text-[var(--text-2)]">Progression</div>
            <div className="text-base font-medium text-[var(--text)] truncate">{rankTitle}</div>
          </div>
          <div className="flex items-center gap-3 text-xs text-[var(--text-2)] tabular-nums shrink-0">
            <span className="font-medium text-[var(--text)]">Level {level}</span>
            <span aria-hidden="true">·</span>
            <span>{state.dailyThreeStreak.cur}d rhythm</span>
            <span aria-hidden="true">·</span>
            <span>{state.coins} coins</span>
          </div>
        </div>

        <div className="flex items-center gap-3">
          <div className="flex-1 h-2 rounded-full bg-[var(--surface-sunken)] overflow-hidden">
            <div
              className="h-full rounded-full bg-[var(--primary)] transition-all duration-300"
              style={{ width: `${progressPercent}%` }}
            />
          </div>
          <span className="text-xs font-medium text-[var(--text-2)] tabular-nums shrink-0">
            {currentXp}/{neededXp} XP
          </span>
        </div>
      </section>

      {/* Sub-Tab Segmented Track */}
      <div
        role="tablist"
        aria-label="Insights sections"
        className="grid grid-cols-2 sm:flex sm:flex-wrap items-center gap-1 p-1 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)]"
      >
        {subTabs.map(({ id, label, Icon }) => {
          const active = statsSubTab === id;
          return (
            <button
              key={id}
              type="button"
              role="tab"
              aria-selected={active}
              onClick={() => {
                soundManager.playChime('click');
                setStatsSubTab(id);
              }}
              className={`min-h-[44px] py-2 px-3 rounded-[10px] text-xs font-medium transition-colors flex items-center justify-center gap-1.5 whitespace-nowrap ${
                active
                  ? 'bg-[var(--primary)] text-[var(--on-primary)]'
                  : 'text-[var(--text-2)] hover:text-[var(--text)]'
              }`}
            >
              <Icon className="w-4 h-4 stroke-[1.75] shrink-0" />
              <span className="truncate">{label}</span>
            </button>
          );
        })}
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

      {/* 3. Multi-Day Alarms View (Protected Component) */}
      {statsSubTab === 'alarms' && <MultiDayAlarmManager />}

      {/* 4. Themes & Layouts Manager */}
      {statsSubTab === 'themes' && <ThemePersonalizationManager />}

      {/* 5. Safeguards, Privacy & Backups Hub */}
      {statsSubTab === 'backups' && <DataSafeguardsHub />}

      {/* 6. Phase 6 Tier-3 Error-Isolated Insights Tool Slot */}
      <IsolatedPluginSlotSection slotId="insights.tool" />
    </div>
  );
};
