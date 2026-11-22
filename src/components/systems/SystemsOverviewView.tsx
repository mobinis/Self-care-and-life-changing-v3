import React, { useState, useMemo } from 'react';
import { useApp } from '../../context/AppContext';
import type { LifeSystem, SystemLevel } from '../../types/systems';
import {
  computeAllSystemSummaries,
  getEffectivePracticeForAction,
  getEventValueForPractice,
  resolveLinkedEntitiesSummary,
} from '../../utils/systemSelectors';
import { DateUtils } from '../../utils/dateUtils';
import { SystemCard } from './SystemCard';
import { SystemComposerModal } from './SystemComposerModal';
import { SystemDetailModal } from './SystemDetailModal';
import { Plus, Sparkles, BookOpen } from 'lucide-react';

export const SystemsOverviewView: React.FC = () => {
  const {
    state,
    systems,
    addLifeSystem,
    updateLifeSystem,
    pauseLifeSystem,
    resumeLifeSystem,
    archiveLifeSystem,
    deleteLifeSystem,
    toggleHabit,
    incrementCountHabit,
  } = useApp();

  const [activeFilter, setActiveFilter] = useState<'all' | 'active' | 'attention' | 'paused' | 'archived'>('active');
  const [selectedSystemId, setSelectedSystemId] = useState<string | null>(null);
  const [isDetailOpen, setIsDetailOpen] = useState(false);
  const [isComposerOpen, setIsComposerOpen] = useState(false);
  const [editingSystem, setEditingSystem] = useState<LifeSystem | null>(null);

  const today = DateUtils.todayStr();

  const selectedSystem = useMemo(() => {
    if (!selectedSystemId) return null;
    return systems.find(s => s.id === selectedSystemId) || null;
  }, [systems, selectedSystemId]);

  const selectedLinkedEntities = useMemo(() => {
    if (!selectedSystem) return null;
    return resolveLinkedEntitiesSummary(selectedSystem, state);
  }, [selectedSystem, state]);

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

  const summaries = useMemo(() => {
    return computeAllSystemSummaries(systems, state, today, {
      isLowEnergy: state.lowEnergyMode,
      isMvd: state.mvdModeEnabled,
    });
  }, [systems, state, today]);

  const filteredSystems = useMemo(() => {
    return systems.filter(sys => {
      if (activeFilter === 'all') return sys.status !== 'archived';
      if (activeFilter === 'active') return sys.status === 'active';
      if (activeFilter === 'paused') return sys.status === 'paused';
      if (activeFilter === 'archived') return sys.status === 'archived';
      if (activeFilter === 'attention') {
        const summary = summaries.get(sys.id);
        return (
          sys.status === 'active' &&
          (summary?.status === 'needs_adjustment' ||
            summary?.status === 'recovery_available' ||
            (summary?.frictionCount || 0) > 0)
        );
      }
      return true;
    });
  }, [systems, activeFilter, summaries]);

  const stats = useMemo(() => {
    const activeSystems = systems.filter(s => s.status === 'active');
    const completedToday = activeSystems.filter(s => {
      const sum = summaries.get(s.id);
      return (
        sum?.status === 'standard_completed' ||
        sum?.status === 'stretch_available' ||
        sum?.status === 'minimum_kept_alive'
      );
    });
    const needingAttention = activeSystems.filter(s => {
      const sum = summaries.get(s.id);
      return sum?.status === 'needs_adjustment' || (sum?.frictionCount || 0) >= 2;
    });

    return {
      totalActive: activeSystems.length,
      completedTodayCount: completedToday.length,
      attentionCount: needingAttention.length,
    };
  }, [systems, summaries]);

  const handleDoAction = (system: LifeSystem, level: SystemLevel) => {
    const effectivePractice = getEffectivePracticeForAction(system, level, state.nodes);
    if (effectivePractice) {
      if (effectivePractice.k === 'count') {
        const action =
          level === 'minimum' ? system.minimum : level === 'stretch' ? system.stretch : system.standard;
        const target = action?.targetValue && action.targetValue > 0 ? action.targetValue : 1;
        incrementCountHabit(effectivePractice.id, target);
      } else {
        toggleHabit(effectivePractice.id);
      }
    }
  };

  const handleTogglePractice = (practiceId: string) => {
    const practice = (state.nodes || []).find(n => n.id === practiceId);
    if (practice && practice.k === 'count') {
      incrementCountHabit(practiceId, 1);
    } else {
      toggleHabit(practiceId);
    }
  };

  const isPracticeChecked = (practiceId: string) => {
    return (state.ev || []).some(e => e.n === practiceId && e.d === today && (e.c === undefined || e.c > 0));
  };

  const getPracticeCount = (practiceId: string) => {
    return getEventValueForPractice(state.ev || [], practiceId, today);
  };

  const handleOpenDetail = (system: LifeSystem) => {
    setSelectedSystemId(system.id);
    setIsDetailOpen(true);
  };

  const handleOpenEdit = (system: LifeSystem) => {
    setEditingSystem(system);
    setIsDetailOpen(false);
    setIsComposerOpen(true);
  };

  const handleOpenCreate = () => {
    setEditingSystem(null);
    setIsComposerOpen(true);
  };

  const handleSaveSystem = (systemData: Omit<LifeSystem, 'id' | 'createdAt' | 'updatedAt'>) => {
    if (editingSystem) {
      updateLifeSystem(editingSystem.id, systemData);
    } else {
      addLifeSystem(systemData);
    }
    setEditingSystem(null);
  };

  return (
    <div className="space-y-4 pb-8">
      {/* Top Banner */}
      <div className="glass-card relative overflow-hidden rounded-3xl border border-[var(--border-subtle)] bg-[var(--surface-card)] p-4 sm:p-5 shadow-[var(--shadow-card)]">
        <div className="flex items-start justify-between gap-4 flex-wrap sm:flex-nowrap">
          <div className="space-y-1.5 min-w-0">
            <div className="flex items-center gap-2">
              <span className="flex h-6 w-6 items-center justify-center rounded-lg bg-[var(--accent-sage-light)] text-[var(--accent-sage)]">
                <Sparkles className="h-3.5 w-3.5" />
              </span>
              <span className="text-xs font-black uppercase tracking-wider text-[var(--accent-sage)]">
                Life Systems
              </span>
            </div>
            <h2 className="text-base sm:text-lg font-black text-[var(--text-primary)]">
              Repeatable methods that keep momentum alive
            </h2>
            <p className="text-xs text-[var(--text-secondary)] leading-relaxed max-w-xl">
              Goals are optional destinations. Systems organize your practices into clear minimum, standard, and recovery steps so progress continues on low-energy days.
            </p>
          </div>

          <div className="flex items-center gap-2 shrink-0 flex-wrap">
            <a
              href="/life-systems-guide.html"
              target="_blank"
              rel="noopener noreferrer"
              className="min-h-[44px] inline-flex items-center gap-1.5 rounded-2xl border border-[var(--border-subtle)] bg-[var(--surface-card-warm)] hover:border-[var(--accent-sage)] px-3.5 py-2.5 text-xs font-bold text-[var(--text-primary)] transition-colors"
            >
              <BookOpen className="h-4 w-4 text-[var(--accent-sage)]" />
              <span>Learn Systems Guide</span>
            </a>

            <button
              type="button"
              onClick={handleOpenCreate}
              className="min-h-[44px] shrink-0 flex items-center gap-2 rounded-2xl bg-[var(--accent-sage)] hover:opacity-95 px-4 py-2.5 text-xs font-bold text-white shadow-sm transition-all active:scale-[0.98]"
              aria-label="Create new life system"
            >
              <Plus className="h-4 w-4" />
              <span>New System</span>
            </button>
          </div>
        </div>

        {/* Quick Stats Grid */}
        <div className="mt-4 grid grid-cols-3 gap-2.5 pt-3 border-t border-[var(--border-subtle)] text-xs">
          <div className="rounded-2xl bg-[var(--surface-card-warm)] p-2.5 border border-[var(--border-subtle)]">
            <span className="text-[10px] text-[var(--text-muted)] font-bold">Active Systems</span>
            <p className="text-base font-black text-[var(--text-primary)] mt-0.5">{stats.totalActive}</p>
          </div>
          <div className="rounded-2xl bg-[var(--surface-card-warm)] p-2.5 border border-[var(--border-subtle)]">
            <span className="text-[10px] text-[var(--accent-sage)] font-bold">Kept Alive Today</span>
            <p className="text-base font-black text-[var(--accent-sage)] mt-0.5">
              {stats.completedTodayCount} / {stats.totalActive}
            </p>
          </div>
          <div className="rounded-2xl bg-[var(--surface-card-warm)] p-2.5 border border-[var(--border-subtle)]">
            <span className="text-[10px] text-[var(--accent-amber)] font-bold">Needs Attention</span>
            <p className="text-base font-black text-[var(--accent-amber)] mt-0.5">{stats.attentionCount}</p>
          </div>
        </div>
      </div>

      {/* Filter Tabs */}
      <div className="flex items-center justify-between gap-2 overflow-x-auto pb-1 scrollbar-none">
        <div className="flex items-center gap-1.5">
          {(
            [
              { key: 'active', label: 'Active' },
              { key: 'attention', label: 'Needs Attention' },
              { key: 'all', label: 'All' },
              { key: 'paused', label: 'Paused' },
              { key: 'archived', label: 'Archived' },
            ] as const
          ).map(f => (
            <button
              key={f.key}
              type="button"
              onClick={() => setActiveFilter(f.key)}
              className={`min-h-[44px] rounded-xl px-3.5 py-1.5 text-xs font-bold shrink-0 transition-all ${
                activeFilter === f.key
                  ? 'bg-[var(--accent-sage)] text-white shadow-xs'
                  : 'bg-[var(--surface-card)] border border-[var(--border-subtle)] text-[var(--text-secondary)] hover:text-[var(--text-primary)]'
              }`}
            >
              {f.label}
            </button>
          ))}
        </div>
      </div>

      {/* Systems Cards List */}
      {filteredSystems.length > 0 ? (
        <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
          {filteredSystems.map(system => {
            const summary =
              summaries.get(system.id) || {
                systemId: system.id,
                status: 'not_started' as const,
                selectedLevel: 'minimum' as const,
                completedPracticeCount: 0,
                linkedPracticeCount: 0,
                completionPercent: 0,
                activeDaysThisWeek: 0,
                frictionCount: 0,
                missingPracticeIds: [],
              };
            return (
              <SystemCard
                key={system.id}
                system={system}
                summary={summary}
                nodes={state.nodes}
                onDoAction={handleDoAction}
                onOpen={handleOpenDetail}
              />
            );
          })}
        </div>
      ) : (
        <div className="rounded-3xl border border-dashed border-[var(--border-subtle)] bg-[var(--surface-card)] p-8 text-center space-y-3">
          <div className="flex h-14 w-14 mx-auto items-center justify-center rounded-2xl bg-[var(--surface-card-warm)] text-2xl border border-[var(--border-subtle)]">
            ⚙️
          </div>
          <div>
            <h3 className="text-base font-black text-[var(--text-primary)]">
              {activeFilter === 'active'
                ? 'No active life systems yet'
                : `No systems in "${activeFilter}"`}
            </h3>
            <p className="text-xs text-[var(--text-muted)] mt-1 max-w-sm mx-auto">
              Create a life system with a small minimum action to keep daily habits resilient when energy is low.
            </p>
          </div>
          <button
            type="button"
            onClick={handleOpenCreate}
            className="min-h-[44px] inline-flex items-center gap-2 rounded-2xl bg-[var(--accent-sage)] hover:opacity-95 px-5 py-2.5 text-xs font-bold text-white shadow-sm transition-all active:scale-[0.98]"
          >
            <Plus className="h-4 w-4" />
            <span>Create Life System</span>
          </button>
        </div>
      )}

      {/* Detail Modal */}
      <SystemDetailModal
        isOpen={isDetailOpen}
        onClose={() => {
          setIsDetailOpen(false);
          setSelectedSystemId(null);
        }}
        system={selectedSystem}
        summary={selectedSystem ? summaries.get(selectedSystem.id) : undefined}
        nodes={state.nodes}
        frictionLogs={state.frictionLogs}
        linkedEntities={selectedLinkedEntities}
        onTogglePractice={handleTogglePractice}
        isPracticeChecked={isPracticeChecked}
        getPracticeCount={getPracticeCount}
        onDoAction={handleDoAction}
        onEdit={handleOpenEdit}
        onPause={pauseLifeSystem}
        onResume={resumeLifeSystem}
        onArchive={archiveLifeSystem}
        onDelete={deleteLifeSystem}
      />

      {/* Composer Modal */}
      <SystemComposerModal
        isOpen={isComposerOpen}
        onClose={() => {
          setIsComposerOpen(false);
          setEditingSystem(null);
        }}
        onSave={handleSaveSystem}
        initialSystem={editingSystem}
        nodes={state.nodes}
        goals={entityOptions.goals}
        targets={entityOptions.targets}
        routines={entityOptions.routines}
        reminders={entityOptions.reminders}
        timeBlocks={entityOptions.timeBlocks}
      />
    </div>
  );
};
