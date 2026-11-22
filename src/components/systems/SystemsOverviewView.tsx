import React, { useState, useMemo } from 'react';
import { useApp } from '../../context/AppContext';
import type { LifeSystem, SystemLevel } from '../../types/systems';
import {
  computeAllSystemSummaries,
  getEffectivePracticeForAction,
} from '../../utils/systemSelectors';
import { DateUtils } from '../../utils/dateUtils';
import { SystemCard } from './SystemCard';
import { SystemComposerModal } from './SystemComposerModal';
import { SystemDetailModal } from './SystemDetailModal';
import { Plus, SlidersHorizontal, Sparkles, AlertCircle, CheckCircle2, Shield } from 'lucide-react';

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
  const [selectedSystem, setSelectedSystem] = useState<LifeSystem | null>(null);
  const [isDetailOpen, setIsDetailOpen] = useState(false);
  const [isComposerOpen, setIsComposerOpen] = useState(false);
  const [editingSystem, setEditingSystem] = useState<LifeSystem | null>(null);

  const today = DateUtils.todayStr();

  // Compute status summaries for all systems
  const summaries = useMemo(() => {
    return computeAllSystemSummaries(systems, state, today, {
      isLowEnergy: state.lowEnergyMode,
      isMvd: state.mvdModeEnabled,
    });
  }, [systems, state, today]);

  // Filter systems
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

  // Overall statistics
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

  // Action execution (Direct invariant through state.ev via toggleHabit / incrementCountHabit)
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
    toggleHabit(practiceId);
  };

  const isPracticeChecked = (practiceId: string) => {
    return (state.ev || []).some(e => e.n === practiceId && e.d === today && (e.c === undefined || e.c > 0));
  };

  const handleOpenDetail = (system: LifeSystem) => {
    setSelectedSystem(system);
    setIsDetailOpen(true);
  };

  const handleOpenEdit = (system: LifeSystem) => {
    setEditingSystem(system);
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
    <div className="space-y-5 pb-12">
      {/* Top Banner / Philosophy Callout */}
      <div className="relative overflow-hidden rounded-3xl border border-emerald-900/40 bg-gradient-to-br from-[#182319] to-[#121613] p-5 shadow-lg">
        <div className="flex items-start justify-between gap-4">
          <div className="space-y-1.5">
            <div className="flex items-center gap-2">
              <span className="flex h-6 w-6 items-center justify-center rounded-lg bg-emerald-500/20 text-emerald-400">
                <Sparkles className="h-3.5 w-3.5" />
              </span>
              <span className="text-xs font-bold uppercase tracking-wider text-emerald-400">
                Life Systems Philosophy
              </span>
            </div>
            <h2 className="text-lg font-bold text-stone-100">
              Repeatable methods beat sheer willpower.
            </h2>
            <p className="text-xs text-stone-300/90 leading-relaxed max-w-xl">
              Goals are optional destinations. Systems are the repeatable daily actions that make momentum inevitable. When energy is low, do the minimum to keep the chain alive without guilt.
            </p>
          </div>

          <button
            type="button"
            onClick={handleOpenCreate}
            className="min-h-[44px] shrink-0 flex items-center gap-2 rounded-2xl bg-emerald-600 hover:bg-emerald-500 px-4 py-2.5 text-xs font-bold text-white shadow-lg shadow-emerald-950/40 transition-all active:scale-[0.98]"
            aria-label="Create new life system"
          >
            <Plus className="h-4 w-4" />
            <span>New System</span>
          </button>
        </div>

        {/* Quick Stats Grid */}
        <div className="mt-4 grid grid-cols-3 gap-2.5 pt-3 border-t border-emerald-950/60 text-xs">
          <div className="rounded-2xl bg-stone-900/60 p-2.5 border border-stone-800/80">
            <span className="text-[10px] text-stone-400 font-medium">Active Systems</span>
            <p className="text-base font-bold text-stone-100 mt-0.5">{stats.totalActive}</p>
          </div>
          <div className="rounded-2xl bg-stone-900/60 p-2.5 border border-stone-800/80">
            <span className="text-[10px] text-emerald-400 font-medium">Active Today</span>
            <p className="text-base font-bold text-emerald-300 mt-0.5">
              {stats.completedTodayCount} / {stats.totalActive}
            </p>
          </div>
          <div className="rounded-2xl bg-stone-900/60 p-2.5 border border-stone-800/80">
            <span className="text-[10px] text-amber-400 font-medium">Friction Attention</span>
            <p className="text-base font-bold text-amber-300 mt-0.5">{stats.attentionCount}</p>
          </div>
        </div>
      </div>

      {/* Filter Tabs & Controls */}
      <div className="flex items-center justify-between gap-2 overflow-x-auto pb-1">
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
              className={`min-h-[36px] rounded-xl px-3.5 py-1.5 text-xs font-semibold transition-all ${
                activeFilter === f.key
                  ? 'bg-emerald-600 text-white shadow-md'
                  : 'bg-stone-900/80 border border-stone-800/90 text-stone-400 hover:text-stone-200'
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
        /* Empty State */
        <div className="rounded-3xl border border-dashed border-stone-800 bg-[#161a17]/50 p-8 text-center space-y-3">
          <div className="flex h-14 w-14 mx-auto items-center justify-center rounded-2xl bg-stone-800/80 text-2xl text-stone-400">
            ⚙️
          </div>
          <div>
            <h3 className="text-base font-bold text-stone-200">
              {activeFilter === 'active'
                ? 'No active life systems yet'
                : `No systems match the "${activeFilter}" filter`}
            </h3>
            <p className="text-xs text-stone-400 mt-1 max-w-sm mx-auto">
              Create a life system with a 2-minute minimum action to make progress effortless on both high and low-energy days.
            </p>
          </div>
          <button
            type="button"
            onClick={handleOpenCreate}
            className="min-h-[44px] inline-flex items-center gap-2 rounded-2xl bg-emerald-600 hover:bg-emerald-500 px-5 py-2.5 text-xs font-bold text-white shadow-md transition-all active:scale-[0.98]"
          >
            <Plus className="h-4 w-4" />
            <span>Create First Life System</span>
          </button>
        </div>
      )}

      {/* Detail Modal */}
      <SystemDetailModal
        isOpen={isDetailOpen}
        onClose={() => {
          setIsDetailOpen(false);
          setSelectedSystem(null);
        }}
        system={selectedSystem}
        summary={selectedSystem ? summaries.get(selectedSystem.id) : undefined}
        nodes={state.nodes}
        frictionLogs={state.frictionLogs}
        onTogglePractice={handleTogglePractice}
        isPracticeChecked={isPracticeChecked}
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
      />
    </div>
  );
};
