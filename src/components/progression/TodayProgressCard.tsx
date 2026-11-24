import React, { useState } from 'react';
import { useApp } from '../../context/AppContext';
import { Target, Plus, ArrowRight, ShieldCheck, AlertTriangle } from 'lucide-react';
import { soundManager } from '../../utils/soundHaptics';
import { LogProgressModal } from './LogProgressModal';
import { MeasurableTarget } from '../../types';

export const TodayProgressCard: React.FC = () => {
  const { state, setActiveTab } = useApp();

  const [isLogModalOpen, setIsLogModalOpen] = useState(false);
  const [selectedTarget, setSelectedTarget] = useState<MeasurableTarget | null>(null);

  const activeTargets = state.measurableTargets.filter(t => t.status === 'active');
  const topTargets = activeTargets.slice(0, 3);

  if (topTargets.length === 0) return null;

  const handleQuickLog = (target: MeasurableTarget) => {
    soundManager.playChime('click');
    setSelectedTarget(target);
    setIsLogModalOpen(true);
  };

  const handleGoToLab = () => {
    soundManager.playChime('click');
    setActiveTab('growth');
  };

  return (
    <div className="flex flex-col gap-2.5 p-4 rounded-xl bg-[var(--surface)] border border-[var(--line)]">
      <div className="flex items-center justify-between">
        <div className="flex items-center gap-2">
          <Target className="w-4 h-4 text-[var(--ember)]" />
          <h3 className="text-xs font-semibold uppercase tracking-wider text-[var(--text-2)]">
            Progression Lab Targets
          </h3>
        </div>

        <div className="flex items-center gap-2">
          <button
            type="button"
            onClick={() => {
              soundManager.playChime('click');
              setActiveTab('insights');
            }}
            className="text-xs font-medium text-[var(--ember-text)] hover:underline flex items-center gap-1 min-h-[44px] px-2"
          >
            <span>Analytics</span>
            <ArrowRight className="w-3.5 h-3.5" />
          </button>
          <button
            type="button"
            onClick={handleGoToLab}
            className="text-xs font-medium text-[var(--text)] hover:underline flex items-center gap-1 min-h-[44px] px-2"
          >
            <span>Open Lab</span>
            <ArrowRight className="w-3.5 h-3.5" />
          </button>
        </div>
      </div>

      <div className="grid grid-cols-1 sm:grid-cols-3 gap-2">
        {topTargets.map(t => {
          const percent = t.targetValue > 0 ? Math.min(100, Math.round((t.currentProgress / t.targetValue) * 100)) : 0;
          const isOverCeiling = t.isReductionTarget && t.currentProgress > t.targetValue;

          const size = 38;
          const strokeWidth = 3.5;
          const radius = (size - strokeWidth) / 2;
          const circumference = radius * 2 * Math.PI;
          const offset = circumference - (Math.min(100, percent) / 100) * circumference;

          const ringColor = t.isReductionTarget
            ? isOverCeiling
              ? 'var(--danger)'
              : 'var(--cat-mind)'
            : 'var(--ember)';

          return (
            <div
              key={t.id}
              className="p-3 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] flex items-center justify-between gap-2 transition-colors hover:border-[var(--line-strong)]"
            >
              <div className="flex items-center gap-2.5 min-w-0">
                <div className="relative w-9 h-9 shrink-0 flex items-center justify-center">
                  <svg className="w-full h-full -rotate-90" viewBox={`0 0 ${size} ${size}`}>
                    <circle
                      cx={size / 2}
                      cy={size / 2}
                      r={radius}
                      fill="transparent"
                      stroke="currentColor"
                      strokeWidth={strokeWidth}
                      className="text-[var(--line)]"
                    />
                    <circle
                      cx={size / 2}
                      cy={size / 2}
                      r={radius}
                      fill="transparent"
                      stroke={ringColor}
                      strokeWidth={strokeWidth}
                      strokeDasharray={circumference}
                      strokeDashoffset={offset}
                      strokeLinecap="round"
                    />
                  </svg>
                  <span className="absolute text-xs">{t.icon}</span>
                </div>

                <div className="flex flex-col min-w-0">
                  <h4 className="text-xs font-semibold text-[var(--text)] truncate">
                    {t.title}
                  </h4>
                  <div className="flex items-center gap-1 font-mono tabular-nums text-[11px] text-[var(--text-2)]">
                    <span className="font-semibold text-[var(--text)]">
                      {t.currentProgress}
                    </span>
                    <span>/</span>
                    <span>{t.targetValue} {t.unit}</span>
                  </div>
                </div>
              </div>

              <button
                type="button"
                onClick={() => handleQuickLog(t)}
                className="min-h-[44px] min-w-[44px] rounded-[10px] bg-[var(--primary)] hover:opacity-90 text-[var(--on-primary)] flex items-center justify-center shrink-0 transition-opacity"
                title="Log progress"
                aria-label={`Log progress for ${t.title}`}
              >
                <Plus className="w-4 h-4" />
              </button>
            </div>
          );
        })}
      </div>

      <LogProgressModal
        isOpen={isLogModalOpen}
        onClose={() => {
          setIsLogModalOpen(false);
          setSelectedTarget(null);
        }}
        target={selectedTarget}
      />
    </div>
  );
};
