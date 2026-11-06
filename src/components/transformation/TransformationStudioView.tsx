import React, { useState, useMemo } from 'react';
import { useApp } from '../../context/AppContext';
import {
  TransformationDomain,
  TransformationDomainKey
} from '../../types';
import { soundManager } from '../../utils/soundHaptics';
import {
  Sparkles,
  Target,
  Calendar,
  Clock,
  Search,
  Filter,
  CheckCircle2,
  ChevronRight,
  Flame,
  Layers,
  ArrowUpRight,
  Award,
  Play
} from 'lucide-react';
import {
  createInitialTransformationDomains,
  getDomainGroupCategory,
  getDomainPresets
} from '../../services/relationshipEngine';
import { DomainDetailModal } from './DomainDetailModal';
import { TransformationCycleModal } from './TransformationCycleModal';

export const TransformationStudioView: React.FC = () => {
  const { state, openQuickAdd, scheduleDomainAction, showToast } = useApp();

  const [searchQuery, setSearchQuery] = useState('');
  const [selectedCategoryFilter, setSelectedCategoryFilter] = useState<'all' | 'vitality' | 'capability' | 'interpersonal' | 'active'>('all');
  const [selectedDomainForDetail, setSelectedDomainForDetail] = useState<TransformationDomain | null>(null);
  const [isCycleModalOpen, setIsCycleModalOpen] = useState(false);

  // All 14 Domains from State or Initial Seed
  const allDomains = useMemo(() => {
    return state.connectedDomains && state.connectedDomains.length > 0
      ? state.connectedDomains
      : createInitialTransformationDomains();
  }, [state.connectedDomains]);

  // Active Transformation Cycle (Most recent active cycle)
  const activeCycle = useMemo(() => {
    return (state.transformationCycles || []).find(c => c.status === 'active') || null;
  }, [state.transformationCycles]);

  // Filtered Domains
  const filteredDomains = useMemo(() => {
    return allDomains.filter(domain => {
      // Search text
      if (searchQuery.trim()) {
        const q = searchQuery.toLowerCase();
        const matchesName = domain.name.toLowerCase().includes(q);
        const matchesVision = domain.vision.toLowerCase().includes(q);
        const matchesTags = domain.tags?.some(t => t.toLowerCase().includes(q));
        if (!matchesName && !matchesVision && !matchesTags) return false;
      }

      // Category filter
      if (selectedCategoryFilter === 'active') {
        return activeCycle?.domainIds.includes(domain.id) || domain.isActive;
      }
      if (selectedCategoryFilter !== 'all') {
        const cat = getDomainGroupCategory(domain.key);
        if (cat !== selectedCategoryFilter) return false;
      }

      return true;
    });
  }, [allDomains, searchQuery, selectedCategoryFilter, activeCycle]);

  // High-level statistics
  const stats = useMemo(() => {
    const measuredCount = allDomains.filter(d => d.baseline.status === 'measured').length;
    const totalGoals = (state.connectedGoals || []).length;
    const totalBlocks = (state.connectedTimeBlocks || []).filter(b => b.linkedEntityType === 'domain').length;
    return {
      totalDomains: allDomains.length,
      measuredCount,
      totalGoals,
      totalBlocks
    };
  }, [allDomains, state.connectedGoals, state.connectedTimeBlocks]);

  return (
    <div className="flex flex-col gap-4 animate-fade-in pb-12">
      {/* 1. HERO / TRANSFORMATION CYCLE BANNER */}
      {activeCycle ? (
        <div className="p-4 sm:p-5 rounded-3xl bg-gradient-to-br from-[#1E2E25] to-[#121A15] border border-[#3D7D62]/50 shadow-xl relative overflow-hidden light:from-[#EBF7F0] light:to-[#E0EFE7] light:border-[#B2D8C3]">
          <div className="absolute top-0 right-0 w-48 h-48 bg-[#10B981]/10 rounded-full blur-3xl pointer-events-none" />
          <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4 relative z-10">
            <div className="space-y-1">
              <div className="flex items-center gap-2">
                <span className="py-0.5 px-2 rounded-full bg-[#10B981]/20 border border-[#10B981]/40 text-[10px] font-mono font-bold text-[#10B981] uppercase">
                  Active Transformation Cycle
                </span>
                <span className="text-xs text-[#859A90] font-mono">
                  Started {activeCycle.startDate}
                </span>
              </div>
              <h2 className="text-base sm:text-lg font-black text-[#F4F7F4] light:text-[#1C221E] tracking-tight">
                {activeCycle.cycleDuration === 'custom'
                  ? `${activeCycle.customDays || 30}-Day Custom Sprint`
                  : `${activeCycle.cycleDuration}-Day Intentional Sprint`}
              </h2>
              <p className="text-xs text-[#859A90] light:text-[#5C655E] max-w-md">
                Focusing on {activeCycle.domainIds.length} intentional domains. Gentle, evidence-aware personal growth without pressure.
              </p>
            </div>

            <button
              onClick={() => {
                soundManager.playChime('click');
                setIsCycleModalOpen(true);
              }}
              className="py-2 px-4 rounded-2xl bg-[#3D7D62] text-white text-xs font-bold hover:bg-[#2D6A4F] transition-all shadow-md active:scale-95 flex items-center justify-center gap-1.5 shrink-0"
            >
              <Award className="w-4 h-4 text-[#FDE68A]" />
              <span>Review & Adjust Cycle</span>
            </button>
          </div>

          {/* Selected Focus Domains Chips */}
          <div className="flex flex-wrap gap-2 mt-3 pt-3 border-t border-[#384A41]/40">
            {activeCycle.domainIds.map(dId => {
              const dom = allDomains.find(d => d.id === dId);
              if (!dom) return null;
              return (
                <button
                  key={dId}
                  onClick={() => {
                    soundManager.playChime('click');
                    setSelectedDomainForDetail(dom);
                  }}
                  className="py-1 px-2.5 rounded-xl bg-[#242D29]/80 border border-[#3D7D62]/50 text-xs font-bold text-[#F4F7F4] flex items-center gap-1.5 hover:border-[#10B981] transition-all light:bg-white light:text-[#1C221E]"
                >
                  <span>{dom.icon}</span>
                  <span>{dom.name}</span>
                  <ChevronRight className="w-3 h-3 text-[#859A90]" />
                </button>
              );
            })}
          </div>
        </div>
      ) : (
        <div className="p-4 sm:p-5 rounded-3xl bg-gradient-to-br from-[#1B221E] to-[#121614] border border-[#384A41] shadow-lg flex flex-col sm:flex-row sm:items-center justify-between gap-4 light:bg-white light:border-[#E5E3DA]">
          <div className="space-y-1">
            <div className="flex items-center gap-2">
              <span className="text-lg">🌟</span>
              <h3 className="text-sm sm:text-base font-black text-[#F4F7F4] light:text-[#1C221E]">
                Looks & Life Maxing — Personal Transformation Studio
              </h3>
            </div>
            <p className="text-xs text-[#859A90] light:text-[#5C655E] max-w-lg">
              Cultivate 14 customizable life domains with voluntary baselines, connected goals, and 1-tap time-block scheduling.
            </p>
          </div>

          <button
            onClick={() => {
              soundManager.playChime('click');
              setIsCycleModalOpen(true);
            }}
            className="py-2 px-4 rounded-2xl bg-[#06B6D4] text-[#121413] text-xs font-bold hover:bg-[#0891B2] transition-all shadow-md active:scale-95 flex items-center justify-center gap-1.5 shrink-0"
          >
            <Sparkles className="w-4 h-4" />
            <span>Start a Growth Cycle</span>
          </button>
        </div>
      )}

      {/* 2. STATS OVERVIEW CHIPS */}
      <div className="grid grid-cols-2 sm:grid-cols-4 gap-2">
        <div className="p-3 rounded-2xl bg-[#1B211E] border border-[#384A41] light:bg-white light:border-[#E5E3DA]">
          <div className="text-[10px] text-[#859A90] uppercase font-bold tracking-wider">
            Total Domains
          </div>
          <div className="text-base font-black text-[#F4F7F4] light:text-[#1C221E] mt-0.5">
            {stats.totalDomains} Available
          </div>
        </div>
        <div className="p-3 rounded-2xl bg-[#1B211E] border border-[#384A41] light:bg-white light:border-[#E5E3DA]">
          <div className="text-[10px] text-[#859A90] uppercase font-bold tracking-wider">
            Measured Baselines
          </div>
          <div className="text-base font-black text-[#10B981] mt-0.5">
            {stats.measuredCount} / {stats.totalDomains}
          </div>
        </div>
        <div className="p-3 rounded-2xl bg-[#1B211E] border border-[#384A41] light:bg-white light:border-[#E5E3DA]">
          <div className="text-[10px] text-[#859A90] uppercase font-bold tracking-wider">
            Connected Goals
          </div>
          <div className="text-base font-black text-[#06B6D4] mt-0.5">
            {stats.totalGoals} Goals
          </div>
        </div>
        <div className="p-3 rounded-2xl bg-[#1B211E] border border-[#384A41] light:bg-white light:border-[#E5E3DA]">
          <div className="text-[10px] text-[#859A90] uppercase font-bold tracking-wider">
            Scheduled Actions
          </div>
          <div className="text-base font-black text-[#E5A93C] mt-0.5">
            {stats.totalBlocks} Blocks
          </div>
        </div>
      </div>

      {/* 3. SEARCH & CATEGORY FILTER BAR */}
      <div className="p-3.5 rounded-3xl bg-[#1B211E] border border-[#384A41] shadow-sm space-y-3 light:bg-white light:border-[#E5E3DA]">
        <div className="relative">
          <Search className="w-4 h-4 text-[#859A90] absolute left-3.5 top-1/2 -translate-y-1/2 pointer-events-none" />
          <input
            type="text"
            value={searchQuery}
            onChange={e => setSearchQuery(e.target.value)}
            placeholder="Search domains (e.g. Grooming, Posture, Sleep, Career, Financial)..."
            className="w-full pl-9 pr-3 py-2 rounded-2xl bg-[#121614] border border-[#384A41] text-xs text-[#F4F7F4] placeholder-[#859A90]/60 outline-hidden focus:border-[#3D7D62] light:bg-[#F9F8F5] light:border-[#E5E3DA] light:text-[#1C221E]"
          />
        </div>

        {/* Filter Chips */}
        <div className="flex items-center gap-1.5 overflow-x-auto pb-1 scrollbar-none">
          {[
            { id: 'all', label: 'All Domains (14)' },
            { id: 'active', label: 'Active Focus' },
            { id: 'vitality', label: 'Physical & Vitality (5)' },
            { id: 'capability', label: 'Mind & Capability (4)' },
            { id: 'interpersonal', label: 'Social & Environment (5)' }
          ].map(f => (
            <button
              key={f.id}
              onClick={() => {
                soundManager.playChime('click');
                setSelectedCategoryFilter(f.id as any);
              }}
              className={`py-1.5 px-3 rounded-xl text-xs font-bold shrink-0 transition-all ${
                selectedCategoryFilter === f.id
                  ? 'bg-[#3D7D62] text-white shadow-xs'
                  : 'bg-[#121614] border border-[#384A41]/70 text-[#859A90] hover:text-[#F4F7F4] light:bg-[#F9F8F5] light:border-[#E5E3DA] light:text-[#5C655E]'
              }`}
            >
              {f.label}
            </button>
          ))}
        </div>
      </div>

      {/* 4. FOURTEEN DOMAIN CARDS GRID */}
      <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
        {filteredDomains.map(domain => {
          const category = getDomainGroupCategory(domain.key);
          const categoryBadge =
            category === 'vitality'
              ? 'Physical & Vitality'
              : category === 'capability'
              ? 'Mind & Capability'
              : 'Social & Environment';

          const domainGoals = (state.connectedGoals || []).filter(
            g => g.domainId === domain.id || domain.goalIds?.includes(g.id)
          );

          const presets = getDomainPresets(domain.key);
          const quickPreset = presets[0];

          return (
            <div
              key={domain.id}
              className="p-4 rounded-3xl bg-[#1B211E] border border-[#384A41] hover:border-[#3D7D62]/60 transition-all duration-200 flex flex-col justify-between gap-3 group light:bg-white light:border-[#E5E3DA]"
            >
              <div>
                <div className="flex items-start justify-between gap-2 mb-2">
                  <div className="flex items-center gap-2.5">
                    <span className="text-2xl p-2 rounded-2xl bg-[#242D29] border border-[#384A41]/60 group-hover:scale-105 transition-transform shrink-0">
                      {domain.icon}
                    </span>
                    <div>
                      <span className="text-[9px] font-bold uppercase tracking-wider text-[#06B6D4] px-1.5 py-0.5 rounded-md bg-[#06B6D4]/10 border border-[#06B6D4]/20">
                        {categoryBadge}
                      </span>
                      <h3 className="text-xs sm:text-sm font-bold text-[#F4F7F4] light:text-[#1C221E] break-words leading-tight mt-0.5">
                        {domain.name}
                      </h3>
                    </div>
                  </div>

                  <span
                    className={`text-[9px] font-bold px-2 py-0.5 rounded-full shrink-0 ${
                      domain.baseline.status === 'measured'
                        ? 'bg-[#10B981]/20 text-[#10B981] border border-[#10B981]/30'
                        : domain.baseline.status === 'prefer_not_to_say'
                        ? 'bg-[#8B5CF6]/20 text-[#C4B5FD] border border-[#8B5CF6]/30'
                        : 'bg-[#859A90]/20 text-[#859A90] border border-[#859A90]/30'
                    }`}
                  >
                    {domain.baseline.status === 'measured'
                      ? 'Measured'
                      : domain.baseline.status === 'prefer_not_to_say'
                      ? 'Private'
                      : 'Unmeasured'}
                  </span>
                </div>

                <p className="text-[11px] text-[#859A90] light:text-[#5C655E] line-clamp-2 leading-relaxed">
                  {domain.vision}
                </p>
              </div>

              <div className="pt-2 border-t border-[#384A41]/40 flex items-center justify-between gap-2">
                <span className="text-[10px] text-[#859A90]">
                  {domainGoals.length} {domainGoals.length === 1 ? 'Goal' : 'Goals'} Linked
                </span>

                <div className="flex items-center gap-1.5">
                  {quickPreset && (
                    <button
                      onClick={() => {
                        soundManager.playChime('click');
                        scheduleDomainAction(
                          domain.id,
                          quickPreset.title,
                          quickPreset.durationMinutes,
                          new Date().toISOString().split('T')[0],
                          quickPreset.defaultStartTime || '11:00'
                        );
                        showToast(`Scheduled "${quickPreset.title}" (${quickPreset.durationMinutes}m)`);
                      }}
                      className="py-1 px-2.5 rounded-xl bg-[#2A5643]/50 border border-[#3D7D62] text-[11px] font-bold text-[#34D399] hover:bg-[#2A5643] transition-all flex items-center gap-1"
                      title={`Quick Schedule: ${quickPreset.title} (${quickPreset.durationMinutes}m)`}
                    >
                      <Clock className="w-3 h-3" />
                      <span>{quickPreset.durationMinutes}m</span>
                    </button>
                  )}

                  <button
                    onClick={() => {
                      soundManager.playChime('click');
                      setSelectedDomainForDetail(domain);
                    }}
                    className="py-1 px-3 rounded-xl bg-[#242D29] border border-[#384A41] text-xs font-bold text-[#F4F7F4] hover:bg-[#3D7D62] hover:text-white transition-all flex items-center gap-1 light:bg-[#F9F8F5] light:border-[#E5E3DA] light:text-[#1C221E]"
                  >
                    <span>Details</span>
                    <ArrowUpRight className="w-3 h-3 text-[#859A90] group-hover:text-white" />
                  </button>
                </div>
              </div>
            </div>
          );
        })}
      </div>

      {/* Domain Detail Modal */}
      {selectedDomainForDetail && (
        <DomainDetailModal
          domain={selectedDomainForDetail}
          isOpen={true}
          onClose={() => setSelectedDomainForDetail(null)}
        />
      )}

      {/* Transformation Cycle Modal */}
      {isCycleModalOpen && (
        <TransformationCycleModal
          isOpen={true}
          activeCycle={activeCycle}
          onClose={() => setIsCycleModalOpen(false)}
        />
      )}
    </div>
  );
};
