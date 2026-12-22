import React, { useMemo } from 'react';
import { Compass, Sparkles } from 'lucide-react';
import {
  COMPETENCE_STAGES,
  computeCompetenceSummary,
  computeGuiltFreeWeeklyRhythm,
} from '../engines/competenceRhythmEngine';
import { useAppStore } from '../store/AppStore';

export const CompetenceRhythmCard: React.FC<{ today: string }> = ({ today }) => {
  const { state } = useAppStore();
  const competence = useMemo(() => computeCompetenceSummary(state), [state]);
  const rhythm = useMemo(() => computeGuiltFreeWeeklyRhythm(state, today), [state, today]);

  return (
    <div className="cairn-sunken mt-2 space-y-3 p-3">
      <div className="flex flex-wrap items-start justify-between gap-2">
        <div className="min-w-0 space-y-0.5">
          <div className="flex items-center gap-1.5">
            <Compass className="h-3.5 w-3.5 text-[var(--ember-text)]" />
            <span className="text-xs font-semibold text-[var(--text)]">
              7-Stage Competence &amp; Guilt-Free Weekly Rhythm
            </span>
          </div>
          <p className="text-[11px] text-[var(--text-2)]">{rhythm.guiltFreeMessage}</p>
        </div>
        <span className="rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface)] px-2 py-0.5 font-mono-num text-[11px] font-semibold text-[var(--ember-text)]">
          {rhythm.rhythmLabel}
        </span>
      </div>

      {/* 7-Day Rest vs Active Strip */}
      <div className="space-y-1.5">
        <div className="flex items-center justify-between text-[11px] text-[var(--text-2)]">
          <span>Past 7 days · {rhythm.activeDaysCount} active · {rhythm.restDaysCount} rest</span>
          <span className="font-mono-num">{rhythm.totalMoments} moments</span>
        </div>
        <div className="grid grid-cols-7 gap-1">
          {rhythm.days.map((d) => (
            <div
              key={d.date}
              title={`${d.date}: ${d.isActive ? `${d.eventsCount + d.blocksDone + d.journalCount} logged` : 'Rest day'}`}
              className={`flex min-h-[34px] flex-col items-center justify-center rounded-[var(--radius-ctrl)] border text-[10px] font-mono-num ${
                d.isActive
                  ? 'border-[var(--ember)]/45 bg-[var(--ember-soft)] font-semibold text-[var(--ember-text)]'
                  : 'border-[var(--line)] bg-[var(--surface)] text-[var(--text-2)]'
              }`}
            >
              <span>{d.date.slice(8, 10)}</span>
              <span className="text-[10px]">{d.isActive ? 'On' : 'Rest'}</span>
            </div>
          ))}
        </div>
        <p className="text-[11px] text-[var(--text-2)]">{rhythm.recoveryNote}</p>
      </div>

      {/* 7-Stage Competence Distribution */}
      <div className="space-y-1.5 border-t border-[var(--line)] pt-2.5">
        <div className="flex flex-wrap items-center justify-between gap-1 text-[11px]">
          <span className="flex items-center gap-1 font-semibold text-[var(--text)]">
            <Sparkles className="h-3 w-3 text-[var(--ember-text)]" />
            Competence Progression ({competence.items.length} tracked)
          </span>
          <span className="font-mono-num text-[var(--text-2)]">
            {competence.appliedOrHigherCount} Applied+ · Avg stage {competence.avgStageIndex}/6
          </span>
        </div>
        <div className="grid grid-cols-2 gap-1.5 sm:grid-cols-4 lg:grid-cols-7">
          {COMPETENCE_STAGES.map((st) => {
            const count = competence.countsByStage[st.id];
            return (
              <div
                key={st.id}
                title={st.description}
                className={`rounded-[var(--radius-ctrl)] border px-2 py-1.5 text-center ${
                  count > 0
                    ? 'border-[var(--line-strong)] bg-[var(--surface)] text-[var(--text)]'
                    : 'border-[var(--line)] bg-[var(--surface-sunken)] text-[var(--text-2)]'
                }`}
              >
                <p className="font-mono-num text-sm font-bold">{count}</p>
                <p className="truncate text-[10px] font-medium">{st.label}</p>
              </div>
            );
          })}
        </div>
        <p className="text-[11px] text-[var(--text-2)]">{competence.nextGentleStep}</p>
      </div>
    </div>
  );
};
