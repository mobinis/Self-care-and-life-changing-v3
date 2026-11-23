import React, { useMemo, useState } from 'react';
import { useApp } from '../../context/AppContext';
import type { LifeSystem } from '../../types/systems';
import {
  computeWeeklySystemsOverview,
  getWeeklySystemReflectionQuestions,
} from '../../utils/systemSelectors';
import { DateUtils } from '../../utils/dateUtils';
import { SystemComposerModal } from './SystemComposerModal';
import {
  Sparkles,
  AlertCircle,
  Calendar,
  CheckCircle2,
  SlidersHorizontal,
  ArrowRight,
  ChevronDown,
  ChevronUp,
  MessageSquare,
} from 'lucide-react';
import { EntityIcon } from '../common/EntityIcon';

interface WeeklySystemReviewCardProps {
  onOpenSystemsTab?: () => void;
}

export const WeeklySystemReviewCard: React.FC<WeeklySystemReviewCardProps> = ({
  onOpenSystemsTab,
}) => {
  const { state, systems, updateLifeSystem, setActiveTab } = useApp();
  const [editingSystem, setEditingSystem] = useState<LifeSystem | null>(null);
  const [isComposerOpen, setIsComposerOpen] = useState(false);
  const [showReflectionQuestions, setShowReflectionQuestions] = useState(false);

  const today = DateUtils.todayStr();
  const reflectionQuestions = useMemo(() => getWeeklySystemReflectionQuestions(), []);

  const overview = useMemo(() => {
    return computeWeeklySystemsOverview(systems, state, today);
  }, [systems, state, today]);

  const entityOptions = useMemo(() => {
    const goals = [
      ...(state.connectedGoals || []).map(g => ({ id: g.id, title: g.title })),
      ...(state.roadmapGoals || []).map(g => ({ id: g.id, title: g.title })),
    ];
    const targets = (state.measurableTargets || []).map(t => ({
      id: t.id,
      title: `${t.title}${t.unit ? ` (${t.unit})` : ''}`,
    }));
    const routines = (state.routines || []).map(r => ({
      id: r.id,
      name: `${r.name}${r.targetTime ? ` · ${r.targetTime}` : ''}`,
    }));
    const reminders = [
      ...(state.rm || []).map(a => ({
        id: a.id,
        title: a.n,
        timeLabel: a.tm || (a.times?.[0] ?? ''),
      })),
      ...(state.advancedReminders || []).map(r => {
        const d = new Date(r.scheduledTime);
        return {
          id: r.id,
          title: r.title,
          timeLabel: `${String(d.getHours()).padStart(2, '0')}:${String(d.getMinutes()).padStart(2, '0')}`,
        };
      }),
      ...(state.multiDayAlarms || []).map(m => ({
        id: m.id,
        title: m.label,
        timeLabel: m.times?.[0] || '',
      })),
    ];
    const timeBlocks = [
      ...(state.timeBlocks || []).map(tb => ({
        id: tb.id,
        title: `${tb.title}${tb.scheduledTime ? ` (${tb.scheduledTime})` : ''}`,
      })),
      ...(state.connectedTimeBlocks || []).map(cb => ({
        id: cb.id,
        title: `${cb.title}${cb.startTime ? ` (${cb.startTime})` : ''}`,
      })),
    ];
    return { goals, targets, routines, reminders, timeBlocks };
  }, [state]);

  if (overview.totalActiveSystems === 0 && overview.pausedSystemsCount === 0) {
    return null;
  }

  const handleOpenEdit = (system: LifeSystem) => {
    setEditingSystem(system);
    setIsComposerOpen(true);
  };

  const handleSaveAdjustment = (updates: Omit<LifeSystem, 'id' | 'createdAt' | 'updatedAt'>) => {
    if (!editingSystem) return;
    updateLifeSystem(editingSystem.id, updates);
    setEditingSystem(null);
    setIsComposerOpen(false);
  };

  return (
    <section
      aria-label="Weekly life systems review"
      className="glass-card rounded-xl border border-[var(--line)] bg-[var(--surface)] p-4 sm:p-5 space-y-4"
    >
      {/* Header */}
      <div className="flex items-start justify-between gap-3 flex-wrap">
        <div className="flex items-center gap-2.5">
          <div className="flex h-9 w-9 items-center justify-center rounded-[10px] bg-[var(--surface-sunken)] text-[var(--ember-text)] border border-[var(--line)]">
            <Sparkles className="h-4 w-4 stroke-[1.75]" />
          </div>
          <div>
            <h3 className="text-sm font-medium text-[var(--text)]">
              Weekly Life Systems Review
            </h3>
            <p className="text-[11px] text-[var(--text-2)]">
              Repeatable consistency & gentle adjustments based on friction
            </p>
          </div>
        </div>

        <button
          type="button"
          onClick={() => (onOpenSystemsTab ? onOpenSystemsTab() : setActiveTab('growth'))}
          className="min-h-[44px] flex items-center gap-1 text-xs font-medium text-[var(--text-2)] hover:text-[var(--text)] hover:underline px-2 rounded-[10px]"
        >
          <span>Manage Systems</span>
          <ArrowRight className="h-3.5 w-3.5 stroke-[1.75]" />
        </button>
      </div>

      {/* Compact Stats Summary */}
      <div className="grid grid-cols-3 gap-2.5 text-xs">
        <div className="rounded-[10px] bg-[var(--surface-sunken)] border border-[var(--line)] p-2.5">
          <span className="text-[10px] font-medium text-[var(--text-2)] block">Active Systems</span>
          <span className="text-base font-medium text-[var(--text)] tabular-nums">
            {overview.totalActiveSystems}
          </span>
        </div>
        <div className="rounded-[10px] bg-[var(--surface-sunken)] border border-[var(--line)] p-2.5">
          <span className="text-[10px] font-medium text-[var(--ok)] block">Avg Active Days</span>
          <span className="text-base font-medium text-[var(--ok)] tabular-nums">
            {overview.averageActiveDaysThisWeek} / 7
          </span>
        </div>
        <div className="rounded-[10px] bg-[var(--surface-sunken)] border border-[var(--line)] p-2.5">
          <span className="text-[10px] font-medium text-[var(--warn)] block">Needs Adjust</span>
          <span className="text-base font-medium text-[var(--warn)] tabular-nums">
            {overview.systemsNeedingAdjustment.length}
          </span>
        </div>
      </div>

      {/* Systems Needing Adjustment (Friction -> Forward Adaptation) */}
      {overview.systemsNeedingAdjustment.length > 0 && (
        <div className="space-y-2">
          <div className="flex items-center gap-1.5 text-[11px] font-medium uppercase tracking-wider text-[var(--warn)] px-0.5">
            <AlertCircle className="h-3.5 w-3.5 stroke-[1.75]" />
            <span>Suggested Adjustments</span>
          </div>
          {overview.systemsNeedingAdjustment.map(item => (
            <div
              key={item.system.id}
              className="rounded-[10px] border border-[var(--warn)]/35 bg-[var(--surface-sunken)] p-3.5 flex flex-col sm:flex-row sm:items-center justify-between gap-3"
            >
              <div className="space-y-1 min-w-0">
                <div className="flex items-center gap-2 flex-wrap">
                  <div className="flex h-6 w-6 shrink-0 items-center justify-center rounded-[8px] overflow-hidden border border-[var(--line)] bg-[var(--surface)]">
                    <EntityIcon
                      icon={item.system.icon}
                      alt={item.system.name}
                      sizeClass="w-6 h-6 rounded-[8px] object-cover"
                      textClass="text-base leading-none"
                    />
                  </div>
                  <span className="text-xs font-medium text-[var(--text)]">
                    {item.system.name}
                  </span>
                  <span className="rounded-[8px] bg-[var(--surface)] border border-[var(--warn)]/30 px-1.5 py-0.5 text-[10px] font-medium text-[var(--warn)] tabular-nums">
                    {item.summary.frictionCount} friction events
                  </span>
                </div>
                <p className="text-xs text-[var(--text-2)] leading-relaxed">
                  {item.adjustmentNote}
                </p>
              </div>
              <button
                type="button"
                onClick={() => handleOpenEdit(item.system)}
                className="min-h-[44px] shrink-0 flex items-center justify-center gap-1.5 rounded-[10px] bg-[var(--primary)] hover:opacity-90 px-3.5 py-2 text-xs font-medium text-[var(--on-primary)] transition-colors"
              >
                <SlidersHorizontal className="h-3.5 w-3.5 stroke-[1.75]" />
                <span>Edit system</span>
              </button>
            </div>
          ))}
        </div>
      )}

      {/* Active Systems Weekly Rhythm List */}
      {overview.items.length > 0 && (
        <div className="space-y-2">
          <div className="flex items-center gap-1.5 text-[11px] font-medium uppercase tracking-wider text-[var(--text-2)] px-0.5">
            <Calendar className="h-3.5 w-3.5 text-[var(--text-2)] stroke-[1.75]" />
            <span>This Week by System</span>
          </div>
          <div className="space-y-1.5">
            {overview.items.map(item => (
              <div
                key={item.system.id}
                className="flex items-center justify-between gap-2 rounded-[10px] border border-[var(--line)] bg-[var(--surface-sunken)] px-3.5 py-2.5"
              >
                <div className="flex items-center gap-2.5 min-w-0">
                  <div className="flex h-7 w-7 shrink-0 items-center justify-center rounded-[8px] overflow-hidden border border-[var(--line)] bg-[var(--surface)]">
                    <EntityIcon
                      icon={item.system.icon}
                      alt={item.system.name}
                      sizeClass="w-7 h-7 rounded-[8px] object-cover"
                      textClass="text-lg leading-none"
                    />
                  </div>
                  <div className="min-w-0">
                    <p className="text-xs font-medium text-[var(--text)] truncate">
                      {item.system.name}
                    </p>
                    <p className="text-[10px] text-[var(--text-2)] truncate">
                      Minimum: {item.system.minimum.title}
                    </p>
                    {item.system.weeklyReviewPrompt && (
                      <p className="text-[10px] text-[var(--ember-text)] truncate mt-0.5">
                        Focus prompt: {item.system.weeklyReviewPrompt}
                      </p>
                    )}
                  </div>
                </div>
                <div className="flex items-center gap-2 shrink-0">
                  <span className="text-xs font-medium text-[var(--text)] tabular-nums">
                    {item.summary.activeDaysThisWeek}/7 days
                  </span>
                  {item.summary.status === 'standard_completed' || item.summary.status === 'minimum_kept_alive' ? (
                    <CheckCircle2 className="h-4 w-4 text-[var(--ok)] stroke-[1.75]" />
                  ) : null}
                </div>
              </div>
            ))}
          </div>
        </div>
      )}

      {/* Collapsible Weekly Reflection Questions */}
      <div className="pt-1">
        <button
          type="button"
          aria-expanded={showReflectionQuestions}
          onClick={() => setShowReflectionQuestions(prev => !prev)}
          className="min-h-[44px] w-full flex items-center justify-between rounded-[10px] bg-[var(--surface-sunken)] border border-[var(--line)] px-3.5 py-2 text-xs font-medium text-[var(--text-2)] hover:text-[var(--text)] transition-colors"
        >
          <span className="flex items-center gap-2">
            <MessageSquare className="h-3.5 w-3.5 text-[var(--text-2)] stroke-[1.75]" />
            <span className="tabular-nums">Weekly Reflection Questions ({reflectionQuestions.length} prompts)</span>
          </span>
          {showReflectionQuestions ? <ChevronUp className="h-4 w-4 stroke-[1.75]" /> : <ChevronDown className="h-4 w-4 stroke-[1.75]" />}
        </button>

        {showReflectionQuestions && (
          <ol className="mt-2.5 space-y-2 rounded-[10px] border border-[var(--line)] bg-[var(--surface-sunken)] p-3.5 list-decimal list-inside">
            {reflectionQuestions.map((question, idx) => (
              <li key={idx} className="text-xs text-[var(--text-2)] leading-relaxed">
                {question}
              </li>
            ))}
          </ol>
        )}
      </div>

      <SystemComposerModal
        isOpen={isComposerOpen}
        onClose={() => {
          setIsComposerOpen(false);
          setEditingSystem(null);
        }}
        onSave={handleSaveAdjustment}
        initialSystem={editingSystem}
        nodes={state.nodes}
        goals={entityOptions.goals}
        targets={entityOptions.targets}
        routines={entityOptions.routines}
        reminders={entityOptions.reminders}
        timeBlocks={entityOptions.timeBlocks}
      />
    </section>
  );
};
