import React, { useState, useMemo } from 'react';
import { useApp } from '../../context/AppContext';
import { TransformationDomain } from '../../types';
import { soundManager } from '../../utils/soundHaptics';
import { DateUtils } from '../../utils/dateUtils';
import {
  Layers,
  Clock,
  Search,
  ChevronRight,
  ArrowUpRight,
  Award,
  PenLine,
  Gem
} from 'lucide-react';
import {
  createInitialTransformationDomains,
  getDomainGroupCategory,
  getDomainPresets
} from '../../services/relationshipEngine';
import { DomainDetailModal } from './DomainDetailModal';
import { TransformationCycleModal } from './TransformationCycleModal';
import { EntityIcon } from '../common/EntityIcon';
import { computeTransformationScience } from '../../utils/growthScienceEngine';

export const TransformationStudioView: React.FC = () => {
  const { state, scheduleDomainAction, openJournalWithLink, addLearnedItem, showToast } = useApp();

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
      if (searchQuery.trim()) {
        const q = searchQuery.toLowerCase();
        const matchesName = domain.name.toLowerCase().includes(q);
        const matchesVision = domain.vision.toLowerCase().includes(q);
        const matchesTags = domain.tags?.some(t => t.toLowerCase().includes(q));
        if (!matchesName && !matchesVision && !matchesTags) return false;
      }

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

  // High-level statistics & SDT / Prochaska science summary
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

  const scienceSummary = useMemo(
    () =>
      computeTransformationScience(
        allDomains,
        state.transformationCycles || [],
        state.connectedGoals || []
      ),
    [allDomains, state.transformationCycles, state.connectedGoals]
  );

  return (
    <div className="flex flex-col gap-4 pb-12">
      {/* 1. HERO / TRANSFORMATION CYCLE BANNER */}
      {activeCycle ? (
        <div className="p-4 sm:p-5 rounded-xl bg-[var(--surface-raised)] border border-[var(--ok)]/50">
          <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
            <div className="space-y-1">
              <div className="flex items-center gap-2 flex-wrap text-xs">
                <span className="font-mono font-semibold text-[var(--ok)] uppercase tracking-wider">
                  Active Transformation Cycle
                </span>
                <span aria-hidden="true" className="text-[var(--text-3)]">·</span>
                <span className="text-[var(--text-2)] font-mono tabular-nums">
                  Started {activeCycle.startDate}
                </span>
              </div>
              <h2 className="text-base sm:text-lg font-semibold text-[var(--text)] tracking-tight tabular-nums">
                {activeCycle.cycleDuration === 'custom'
                  ? `${activeCycle.customDays || 30}-Day Custom Sprint`
                  : `${activeCycle.cycleDuration}-Day Intentional Sprint`}
              </h2>
              <p className="text-xs text-[var(--text-2)] max-w-md tabular-nums">
                Focusing on {activeCycle.domainIds.length} intentional domains. Gentle, evidence-aware personal growth without pressure.
              </p>
            </div>

            <button
              type="button"
              onClick={() => {
                soundManager.playChime('click');
                setIsCycleModalOpen(true);
              }}
              className="min-h-[44px] py-2 px-4 rounded-xl bg-[var(--primary)] text-[var(--on-primary)] text-xs font-semibold hover:opacity-90 transition-opacity flex items-center justify-center gap-1.5 shrink-0"
            >
              <Award className="w-4 h-4" />
              <span>Review &amp; Adjust Cycle</span>
            </button>
          </div>

          {/* Selected Focus Domains */}
          <div className="flex flex-wrap gap-2 mt-3 pt-3 border-t border-[var(--line)]">
            {activeCycle.domainIds.map(dId => {
              const dom = allDomains.find(d => d.id === dId);
              if (!dom) return null;
              return (
                <button
                  key={dId}
                  type="button"
                  onClick={() => {
                    soundManager.playChime('click');
                    setSelectedDomainForDetail(dom);
                  }}
                  className="min-h-[44px] py-1 px-3 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-xs font-semibold text-[var(--text)] flex items-center gap-1.5 hover:border-[var(--ok)] transition-colors"
                >
                  <EntityIcon icon={dom.icon} sizeClass="w-4 h-4 rounded object-cover" textClass="text-sm leading-none" />
                  <span>{dom.name}</span>
                  <ChevronRight className="w-3.5 h-3.5 text-[var(--text-2)]" />
                </button>
              );
            })}
          </div>
        </div>
      ) : (
        <div className="p-4 sm:p-5 rounded-xl bg-[var(--surface-raised)] border border-[var(--line)] flex flex-col sm:flex-row sm:items-center justify-between gap-4">
          <div className="space-y-1">
            <div className="flex items-center gap-2">
              <Layers className="w-5 h-5 text-[var(--ember-text)] shrink-0" />
              <h3 className="text-sm sm:text-base font-semibold text-[var(--text)]">
                Life Transformation Studio
              </h3>
            </div>
            <p className="text-xs text-[var(--text-2)] max-w-lg">
              Cultivate 14 customizable life domains with voluntary baselines, connected goals, and 1-tap time-block scheduling.
            </p>
          </div>

          <button
            type="button"
            onClick={() => {
              soundManager.playChime('click');
              setIsCycleModalOpen(true);
            }}
            className="min-h-[44px] py-2 px-4 rounded-xl bg-[var(--primary)] text-[var(--on-primary)] text-xs font-semibold hover:opacity-90 transition-opacity flex items-center justify-center gap-1.5 shrink-0"
          >
            <Layers className="w-4 h-4" />
            <span>Start a Growth Cycle</span>
          </button>
        </div>
      )}

      {/* 2. STATS & SDT / TRANSTHEORETICAL SCIENCE OVERVIEW */}
      <div className="grid grid-cols-2 sm:grid-cols-4 gap-2">
        <div className="p-3 rounded-xl bg-[var(--surface)] border border-[var(--line)]">
          <div className="text-[10px] text-[var(--text-2)] uppercase font-semibold tracking-wider">
            Stage of Change
          </div>
          <div className="text-base font-semibold text-[var(--text)] mt-0.5 tabular-nums">
            {scienceSummary.stageOfChange}
          </div>
          <div className="text-[11px] text-[var(--text-2)] mt-0.5 tabular-nums">
            Prochaska · {stats.totalDomains} domains
          </div>
        </div>
        <div className="p-3 rounded-xl bg-[var(--surface)] border border-[var(--line)]">
          <div className="text-[10px] text-[var(--text-2)] uppercase font-semibold tracking-wider">
            Measured Baselines
          </div>
          <div className="text-base font-semibold text-[var(--ok)] mt-0.5 tabular-nums">
            {stats.measuredCount} / {stats.totalDomains} ({scienceSummary.measuredPct}%)
          </div>
          <div className="text-[11px] text-[var(--text-2)] mt-0.5 tabular-nums">
            Vitality SDT: {scienceSummary.sdtNeeds.autonomyVitalityPct}%
          </div>
        </div>
        <div className="p-3 rounded-xl bg-[var(--surface)] border border-[var(--line)]">
          <div className="text-[10px] text-[var(--text-2)] uppercase font-semibold tracking-wider">
            Competence SDT
          </div>
          <div className="text-base font-semibold text-[var(--cat-mind)] mt-0.5 tabular-nums">
            {scienceSummary.sdtNeeds.competencePct}% · {stats.totalGoals} Goals
          </div>
          <div className="text-[11px] text-[var(--text-2)] mt-0.5">
            Deci &amp; Ryan mastery
          </div>
        </div>
        <div className="p-3 rounded-xl bg-[var(--surface)] border border-[var(--line)]">
          <div className="text-[10px] text-[var(--text-2)] uppercase font-semibold tracking-wider">
            Relatedness SDT
          </div>
          <div className="text-base font-semibold text-[var(--ember-text)] mt-0.5 tabular-nums">
            {scienceSummary.sdtNeeds.relatednessPct}% · {stats.totalBlocks} Blocks
          </div>
          <div className="text-[11px] text-[var(--text-2)] mt-0.5">
            Scheduled practices
          </div>
        </div>
      </div>

      {/* 3. SEARCH & CATEGORY FILTER BAR */}
      <div className="p-3.5 rounded-xl bg-[var(--surface)] border border-[var(--line)] space-y-3">
        <div className="relative">
          <Search className="w-4 h-4 text-[var(--text-2)] absolute left-3.5 top-1/2 -translate-y-1/2 pointer-events-none" />
          <input
            type="text"
            value={searchQuery}
            onChange={e => setSearchQuery(e.target.value)}
            placeholder="Search domains (e.g. Grooming, Posture, Sleep, Career, Financial)..."
            aria-label="Search life domains"
            className="w-full min-h-[44px] pl-9 pr-3 py-2 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)] placeholder-[var(--text-3)] focus:outline-none focus:border-[var(--ember)]"
          />
        </div>

        {/* Filter Buttons */}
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
              type="button"
              aria-pressed={selectedCategoryFilter === f.id}
              onClick={() => {
                soundManager.playChime('click');
                setSelectedCategoryFilter(f.id as any);
              }}
              className={`min-h-[44px] py-1.5 px-3 rounded-xl text-xs font-semibold shrink-0 transition-colors border ${
                selectedCategoryFilter === f.id
                  ? 'bg-[var(--primary)] border-[var(--primary)] text-[var(--on-primary)]'
                  : 'bg-[var(--surface-sunken)] border-[var(--line)] text-[var(--text-2)] hover:text-[var(--text)]'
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
              className="p-4 rounded-xl bg-[var(--surface)] border border-[var(--line)] hover:border-[var(--line-strong)] transition-colors flex flex-col justify-between gap-3"
            >
              <div>
                <div className="flex items-start justify-between gap-2 mb-2">
                  <div className="flex items-center gap-2.5 min-w-0">
                    <span className="text-2xl w-11 h-11 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] flex items-center justify-center shrink-0">
                      <EntityIcon icon={domain.icon} sizeClass="w-7 h-7 rounded object-cover" textClass="text-2xl leading-none" />
                    </span>
                    <div className="min-w-0">
                      <span className="text-[11px] font-medium text-[var(--text-2)]">
                        {categoryBadge} ·{' '}
                        <span
                          className={
                            domain.baseline.status === 'measured'
                              ? 'text-[var(--ok)] font-semibold'
                              : domain.baseline.status === 'prefer_not_to_say'
                                ? 'text-[var(--cat-learn)] font-semibold'
                                : 'text-[var(--text-2)]'
                          }
                        >
                          {domain.baseline.status === 'measured'
                            ? 'Measured'
                            : domain.baseline.status === 'prefer_not_to_say'
                              ? 'Private'
                              : 'Unmeasured'}
                        </span>
                      </span>
                      <h3 className="text-xs sm:text-sm font-semibold text-[var(--text)] break-words leading-tight mt-0.5">
                        {domain.name}
                      </h3>
                    </div>
                  </div>
                </div>

                <p className="text-[11px] text-[var(--text-2)] line-clamp-2 leading-relaxed">
                  {domain.vision}
                </p>
              </div>

              <div className="pt-2 border-t border-[var(--line)] flex items-center justify-between gap-2 flex-wrap">
                <span className="text-[11px] text-[var(--text-2)] tabular-nums">
                  {domainGoals.length} {domainGoals.length === 1 ? 'Goal' : 'Goals'}
                </span>

                <div className="flex items-center gap-1.5 flex-wrap">
                  <button
                    type="button"
                    aria-label={`Journal about ${domain.name}`}
                    onClick={() => {
                      soundManager.playChime('click');
                      openJournalWithLink(
                        { targetType: 'domain', targetId: domain.id, labelSnapshot: domain.name },
                        'freewrite'
                      );
                    }}
                    className="min-h-[44px] min-w-[44px] py-1 px-2.5 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] hover:border-[var(--line-strong)] text-xs font-medium text-[var(--ember-text)] flex items-center justify-center gap-1"
                    title="Reflect on domain in Journal Hub"
                  >
                    <PenLine className="w-3.5 h-3.5" />
                  </button>
                  <button
                    type="button"
                    aria-label={`Extract lesson from ${domain.name}`}
                    onClick={() => {
                      addLearnedItem({
                        title: `${domain.name} Principle`,
                        takeaway: domain.vision || `Key insight applied to ${domain.name}.`,
                        pillarId: 'mind',
                        category: categoryBadge,
                        sourceType: 'experience',
                        sourceTitle: 'Transformation Studio',
                        recallPrompt: `What is your core guiding principle for ${domain.name}?`,
                        recallAnswer: domain.vision,
                      });
                    }}
                    className="min-h-[44px] min-w-[44px] py-1 px-2.5 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] hover:border-[var(--line-strong)] text-xs font-medium text-[var(--ok)] flex items-center justify-center"
                    title="Save principle to Things I Learned"
                  >
                    <Gem className="w-3.5 h-3.5" />
                  </button>
                  {quickPreset && (
                    <button
                      type="button"
                      onClick={() => {
                        soundManager.playChime('click');
                        scheduleDomainAction(
                          domain.id,
                          quickPreset.title,
                          quickPreset.durationMinutes,
                          DateUtils.todayStr(),
                          quickPreset.defaultStartTime || '11:00'
                        );
                        showToast(`Scheduled "${quickPreset.title}" (${quickPreset.durationMinutes}m)`);
                      }}
                      className="min-h-[44px] py-1 px-3 rounded-xl bg-[var(--surface-sunken)] border border-[var(--ok)]/40 text-xs font-semibold text-[var(--ok)] hover:border-[var(--ok)] transition-colors flex items-center gap-1 tabular-nums"
                      title={`Quick Schedule: ${quickPreset.title} (${quickPreset.durationMinutes}m)`}
                    >
                      <Clock className="w-3.5 h-3.5" />
                      <span>{quickPreset.durationMinutes}m</span>
                    </button>
                  )}

                  <button
                    type="button"
                    onClick={() => {
                      soundManager.playChime('click');
                      setSelectedDomainForDetail(domain);
                    }}
                    className="min-h-[44px] py-1 px-3 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-xs font-semibold text-[var(--text)] hover:border-[var(--ember)] transition-colors flex items-center gap-1"
                  >
                    <span>Details</span>
                    <ArrowUpRight className="w-3.5 h-3.5 text-[var(--text-2)]" />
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
