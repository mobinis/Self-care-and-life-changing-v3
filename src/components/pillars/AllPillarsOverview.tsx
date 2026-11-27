import React, { useState, useMemo } from 'react';
import { useApp } from '../../context/AppContext';
import {
  Search,
  Plus,
  ChevronDown,
  ChevronRight,
  Edit2,
  Trash2,
  Check,
  FolderPlus,
  Maximize2,
  Minimize2,
  Layers,
  Sparkles,
  MoreVertical,
  Anchor,
  Compass,
  ArrowRight
} from 'lucide-react';
import { NodeItem } from '../../types';
import { soundManager } from '../../utils/soundHaptics';
import { DateUtils } from '../../utils/dateUtils';
import { EntityIcon } from '../common/EntityIcon';

interface AllPillarsOverviewProps {
  onOpenCreatePillar: () => void;
  onOpenEditPillar: (pillar: NodeItem) => void;
  onOpenAddRootSkill: (pillarId: string) => void;
  onOpenEditSkill: (skill: NodeItem) => void;
}

export const AllPillarsOverview: React.FC<AllPillarsOverviewProps> = ({
  onOpenCreatePillar,
  onOpenEditPillar,
  onOpenAddRootSkill,
  onOpenEditSkill
}) => {
  const { state, toggleHabit, incrementCountHabit, showToast } = useApp();

  const [searchQuery, setSearchQuery] = useState('');
  const [isCompact, setIsCompact] = useState(false);

  const today = DateUtils.todayStr();

  // Root pillars (including default, custom, and unassigned archive)
  const rootPillars = useMemo(() => {
    return state.nodes
      .filter(n => n.p === '0')
      .sort((a, b) => {
        // Unassigned archive always at the very bottom
        if (a.id === 'unassigned') return 1;
        if (b.id === 'unassigned') return -1;
        return (a.order ?? 0) - (b.order ?? 0);
      });
  }, [state.nodes]);

  // Expand state per pillar (defaults all to expanded)
  const [expandedPillars, setExpandedPillars] = useState<Record<string, boolean>>(() => {
    const initial: Record<string, boolean> = {};
    state.nodes.filter(n => n.p === '0').forEach(p => {
      initial[p.id] = true;
    });
    return initial;
  });

  // Expand state for root skills with sub-skills
  const [expandedSkills, setExpandedSkills] = useState<Record<string, boolean>>({});

  const togglePillarExpand = (pillarId: string) => {
    soundManager.playChime('click');
    setExpandedPillars(prev => ({
      ...prev,
      [pillarId]: !prev[pillarId]
    }));
  };

  const toggleSkillExpand = (skillId: string) => {
    soundManager.playChime('click');
    setExpandedSkills(prev => ({
      ...prev,
      [skillId]: !prev[skillId]
    }));
  };

  const toggleAllPillars = (expand: boolean) => {
    soundManager.playChime('click');
    const next: Record<string, boolean> = {};
    rootPillars.forEach(p => {
      next[p.id] = expand;
    });
    setExpandedPillars(next);
  };

  const isCheckedToday = (id: string) => state.ev.some(e => e.n === id && e.d === today);
  const getCountToday = (id: string) => {
    const ev = state.ev.find(e => e.n === id && e.d === today);
    return ev ? ev.c : 0;
  };

  // Helper: Get all recursive descendants of a node
  const getAllDescendants = (parentId: string): NodeItem[] => {
    const directChildren = state.nodes.filter(n => n.p === parentId);
    let all = [...directChildren];
    directChildren.forEach(child => {
      all = [...all, ...getAllDescendants(child.id)];
    });
    return all;
  };

  // Filtered pillars and their skills based on search
  const filteredPillarData = useMemo(() => {
    const cleanQuery = searchQuery.trim().toLowerCase();

    return rootPillars.map(pillar => {
      const rootSkills = state.nodes.filter(n => n.p === pillar.id);
      const allDescendants = getAllDescendants(pillar.id);

      // Check if pillar itself matches
      const pillarMatches =
        cleanQuery === '' ||
        pillar.n.toLowerCase().includes(cleanQuery) ||
        (pillar.description && pillar.description.toLowerCase().includes(cleanQuery));

      // Filter root skills matching or with matching descendants
      const matchingRootSkills = rootSkills.filter(skill => {
        if (cleanQuery === '') return true;
        const skillMatches =
          skill.n.toLowerCase().includes(cleanQuery) ||
          (skill.ifThenAnchor && skill.ifThenAnchor.toLowerCase().includes(cleanQuery)) ||
          skill.nature.toLowerCase().includes(cleanQuery);

        const childMatches = getAllDescendants(skill.id).some(child =>
          child.n.toLowerCase().includes(cleanQuery) ||
          (child.ifThenAnchor && child.ifThenAnchor.toLowerCase().includes(cleanQuery))
        );

        return skillMatches || childMatches || pillarMatches;
      });

      return {
        pillar,
        rootSkills: matchingRootSkills,
        totalItemsCount: allDescendants.length,
        visible: pillarMatches || matchingRootSkills.length > 0
      };
    }).filter(item => item.visible);
  }, [rootPillars, state.nodes, searchQuery]);

  return (
    <div className="flex flex-col gap-4">
      {/* Overview Header Controls */}
      <div className="p-4 rounded-xl bg-[var(--surface)] border border-[var(--line)] flex flex-col gap-3.5">
        <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3">
          <div>
            <div className="flex items-center gap-2">
              <Compass className="w-5 h-5 text-[var(--ember)]" />
              <h2 className="text-base font-semibold text-[var(--text)] tracking-tight">
                All Pillars Overview
              </h2>
            </div>
            <p className="text-xs text-[var(--text-2)] mt-0.5">
              Comprehensive live breakdown across all {rootPillars.length} life domains
            </p>
          </div>

          <div className="flex items-center gap-2">
            <button
              type="button"
              onClick={() => {
                soundManager.playChime('click');
                onOpenCreatePillar();
              }}
              className="min-h-[44px] px-3.5 rounded-[10px] bg-[var(--primary)] hover:opacity-90 text-xs font-semibold text-[var(--on-primary)] transition-opacity flex items-center gap-1.5"
            >
              <Plus className="w-4 h-4" />
              <span>New Pillar</span>
            </button>
          </div>
        </div>

        {/* Search Bar & View Density Controls */}
        <div className="flex flex-col sm:flex-row items-center gap-2 pt-2 border-t border-[var(--line)]">
          <div className="relative flex-1 w-full">
            <Search className="w-4 h-4 absolute left-3.5 top-1/2 -translate-y-1/2 text-[var(--text-2)]" />
            <input
              type="text"
              value={searchQuery}
              onChange={e => setSearchQuery(e.target.value)}
              placeholder="Search skills, anchors or domains across all pillars..."
              className="w-full min-h-[44px] pl-9 pr-10 py-2 rounded-[10px] bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)] placeholder-[var(--text-3)] focus:outline-hidden focus:border-[var(--line-strong)]"
            />
            {searchQuery && (
              <button
                type="button"
                onClick={() => setSearchQuery('')}
                aria-label="Clear search"
                className="min-h-[44px] min-w-[44px] absolute right-0 top-1/2 -translate-y-1/2 flex items-center justify-center text-xs text-[var(--text-2)] hover:text-[var(--text)]"
              >
                ✕
              </button>
            )}
          </div>

          <div className="flex items-center gap-1.5 shrink-0 self-end sm:self-auto">
            <button
              type="button"
              onClick={() => toggleAllPillars(true)}
              className="min-h-[44px] py-1.5 px-3 rounded-[10px] bg-[var(--surface-sunken)] border border-[var(--line)] text-xs font-medium text-[var(--text-2)] hover:text-[var(--text)]"
              title="Expand All Pillars"
            >
              Expand All
            </button>
            <button
              type="button"
              onClick={() => toggleAllPillars(false)}
              className="min-h-[44px] py-1.5 px-3 rounded-[10px] bg-[var(--surface-sunken)] border border-[var(--line)] text-xs font-medium text-[var(--text-2)] hover:text-[var(--text)]"
              title="Collapse All Pillars"
            >
              Collapse
            </button>

            <button
              type="button"
              onClick={() => {
                soundManager.playChime('click');
                setIsCompact(!isCompact);
              }}
              className="min-h-[44px] py-1.5 px-3 rounded-[10px] bg-[var(--surface-sunken)] border border-[var(--line)] text-xs font-medium text-[var(--text-2)] hover:text-[var(--text)] flex items-center gap-1"
              title={isCompact ? 'Switch to Detailed View' : 'Switch to Compact View'}
            >
              {isCompact ? <Maximize2 className="w-3.5 h-3.5" /> : <Minimize2 className="w-3.5 h-3.5" />}
              <span>{isCompact ? 'Detailed' : 'Compact'}</span>
            </button>
          </div>
        </div>
      </div>

      {/* Vertically Scrollable Stack of Pillar Accordion Cards */}
      <div className="flex flex-col gap-3">
        {filteredPillarData.map(({ pillar, rootSkills, totalItemsCount }) => {
          const isExpanded = !!expandedPillars[pillar.id];
          const pillarColor = pillar.color || 'var(--cat-body)';

          const allPillarNodes = getAllDescendants(pillar.id);
          const completedCount = allPillarNodes.filter(n => isCheckedToday(n.id)).length;
          const completionPct = allPillarNodes.length > 0
            ? Math.round((completedCount / allPillarNodes.length) * 100)
            : 0;

          return (
            <div
              key={pillar.id}
              className={`rounded-xl bg-[var(--surface)] border transition-colors ${
                pillar.isCustom
                  ? 'border-[var(--line-strong)]'
                  : 'border-[var(--line)]'
              }`}
            >
              {/* Pillar Header Card */}
              <div className="p-3.5 flex items-center justify-between gap-3">
                <button
                  type="button"
                  onClick={() => togglePillarExpand(pillar.id)}
                  className="flex items-center gap-2.5 min-w-0 flex-1 text-left min-h-[44px]"
                >
                  <div
                    className="w-10 h-10 rounded-xl flex items-center justify-center text-xl shrink-0 overflow-hidden bg-[var(--surface-sunken)]"
                    style={{ border: `1.5px solid ${pillarColor}` }}
                  >
                    <EntityIcon icon={pillar.e} sizeClass="w-10 h-10" textClass="text-xl" />
                  </div>

                  <div className="min-w-0">
                    <div className="flex items-center gap-1.5 flex-wrap">
                      <h3 className="text-sm font-semibold text-[var(--text)] truncate">
                        {pillar.n}
                      </h3>
                      {pillar.isCustom && (
                        <span className="text-[10px] px-1.5 py-0.5 rounded-lg bg-[var(--surface-sunken)] text-[var(--warn)] font-medium border border-[var(--line)]">
                          Custom
                        </span>
                      )}
                      {pillar.id === 'unassigned' && (
                        <span className="text-[10px] px-1.5 py-0.5 rounded-lg bg-[var(--surface-sunken)] text-[var(--text-2)] font-medium border border-[var(--line)]">
                          Retained Archive
                        </span>
                      )}
                    </div>

                    <div className="flex items-center gap-2 text-xs text-[var(--text-2)] mt-0.5">
                      <span className="font-mono tabular-nums">{rootSkills.length} root skills</span>
                      <span>·</span>
                      <span className="font-mono tabular-nums">{totalItemsCount} total items</span>
                      {allPillarNodes.length > 0 && (
                        <>
                          <span>·</span>
                          <span className="font-mono tabular-nums text-[var(--ok)] font-medium">
                            {completedCount}/{allPillarNodes.length} today ({completionPct}%)
                          </span>
                        </>
                      )}
                    </div>
                  </div>
                </button>

                {/* Right controls */}
                <div className="flex items-center gap-1.5 shrink-0">
                  <button
                    type="button"
                    onClick={() => {
                      soundManager.playChime('click');
                      onOpenAddRootSkill(pillar.id);
                    }}
                    className="min-h-[44px] px-3 rounded-[10px] bg-[var(--surface-sunken)] border border-[var(--line)] hover:border-[var(--line-strong)] text-xs font-medium text-[var(--text)] flex items-center gap-1.5 transition-colors"
                    title={`Add Root Skill under ${pillar.n}`}
                  >
                    <Plus className="w-3.5 h-3.5 text-[var(--ember)]" />
                    <span className="hidden sm:inline">Root Skill</span>
                  </button>

                  <button
                    type="button"
                    onClick={() => {
                      soundManager.playChime('click');
                      onOpenEditPillar(pillar);
                    }}
                    aria-label={`Edit pillar ${pillar.n}`}
                    className="min-h-[44px] min-w-[44px] flex items-center justify-center rounded-[10px] bg-[var(--surface-sunken)] border border-[var(--line)] text-[var(--text-2)] hover:text-[var(--text)] transition-colors"
                    title="Edit Pillar Settings"
                  >
                    <Edit2 className="w-4 h-4" />
                  </button>

                  <button
                    type="button"
                    onClick={() => togglePillarExpand(pillar.id)}
                    aria-label={isExpanded ? `Collapse ${pillar.n}` : `Expand ${pillar.n}`}
                    className="min-h-[44px] min-w-[44px] flex items-center justify-center rounded-[10px] bg-[var(--surface-sunken)] border border-[var(--line)] text-[var(--text-2)] hover:text-[var(--text)]"
                  >
                    {isExpanded ? <ChevronDown className="w-4 h-4" /> : <ChevronRight className="w-4 h-4" />}
                  </button>
                </div>
              </div>

              {/* Collapsible Content */}
              {isExpanded && (
                <div className="p-3.5 pt-2 border-t border-[var(--line)] flex flex-col gap-2">
                  {pillar.description && (
                    <p className="text-xs text-[var(--text-2)] py-1">
                      {pillar.description}
                    </p>
                  )}

                  {rootSkills.length === 0 ? (
                    <div className="p-6 rounded-xl bg-[var(--surface-sunken)] border border-dashed border-[var(--line)] flex flex-col items-center justify-center text-center gap-2">
                      <Layers className="w-6 h-6 text-[var(--text-2)]" />
                      <div className="text-xs font-semibold text-[var(--text)]">
                        No skills in this pillar yet
                      </div>
                      <p className="text-xs text-[var(--text-2)] max-w-xs">
                        Create root skills or link existing habits in {pillar.n}.
                      </p>
                      <button
                        type="button"
                        onClick={() => onOpenAddRootSkill(pillar.id)}
                        className="mt-1 min-h-[44px] px-3.5 rounded-[10px] bg-[var(--primary)] hover:opacity-90 text-xs font-semibold text-[var(--on-primary)] flex items-center gap-1.5 transition-opacity"
                      >
                        <Plus className="w-3.5 h-3.5" />
                        <span>Add First Root Skill</span>
                      </button>
                    </div>
                  ) : (
                    <div className="flex flex-col gap-2">
                      {rootSkills.map(skill => {
                        const subSkills = state.nodes.filter(n => n.p === skill.id);
                        const isSkillExpanded = !!expandedSkills[skill.id];
                        const checked = isCheckedToday(skill.id);
                        const count = getCountToday(skill.id);

                        return (
                          <div
                            key={skill.id}
                            className={`rounded-xl border transition-colors ${
                              checked
                                ? 'bg-[var(--ember-soft)] border-[var(--ember)]'
                                : 'bg-[var(--surface-sunken)] border-[var(--line)] hover:border-[var(--line-strong)]'
                            } ${isCompact ? 'p-2.5' : 'p-3'}`}
                          >
                            {/* Skill Main Row */}
                            <div className="flex items-center justify-between gap-2.5">
                              <div className="flex items-center gap-2.5 min-w-0 flex-1">
                                <span className="shrink-0">
                                  <EntityIcon icon={skill.e} sizeClass="w-6 h-6" textClass="text-lg" />
                                </span>

                                <div className="min-w-0 flex-1">
                                  <div className="flex items-center gap-1.5 flex-wrap">
                                    <span className="text-xs font-semibold text-[var(--text)] truncate">
                                      {skill.n}
                                    </span>
                                    <span className="text-[10px] px-1.5 py-0.5 rounded-lg bg-[var(--surface)] text-[var(--text-2)] uppercase font-medium border border-[var(--line)]">
                                      {skill.nature}
                                    </span>
                                    {skill.importance === 'critical' && (
                                      <span className="text-[10px] px-1.5 py-0.5 rounded-lg bg-[var(--ember-soft)] text-[var(--ember-text)] font-medium border border-[var(--ember)]">
                                        Critical
                                      </span>
                                    )}
                                  </div>

                                  {!isCompact && (
                                    <div className="flex items-center gap-2 mt-1 text-[11px] text-[var(--text-2)] flex-wrap">
                                      {skill.ifThenAnchor && (
                                        <span className="flex items-center gap-1 truncate max-w-[200px]">
                                          <Anchor className="w-3 h-3 text-[var(--warn)] shrink-0" />
                                          {skill.ifThenAnchor}
                                        </span>
                                      )}
                                      {skill.routineTime && (
                                        <span className="capitalize">
                                          {skill.routineTime === 'anytime' ? 'Flexible' : skill.routineTime}
                                        </span>
                                      )}
                                      {subSkills.length > 0 && (
                                        <span className="font-mono tabular-nums">
                                          ({subSkills.length} sub-items)
                                        </span>
                                      )}
                                    </div>
                                  )}
                                </div>
                              </div>

                              {/* Interactive check / count / action controls */}
                              <div className="flex items-center gap-1.5 shrink-0">
                                {skill.k === 'count' ? (
                                  <div className="flex items-center gap-1 bg-[var(--surface)] border border-[var(--line)] rounded-[10px] px-1.5 min-h-[44px]">
                                    <button
                                      type="button"
                                      onClick={() => incrementCountHabit(skill.id, -1)}
                                      aria-label={`Decrement ${skill.n}`}
                                      className="min-h-[44px] min-w-[36px] flex items-center justify-center text-xs font-semibold text-[var(--text-2)] hover:text-[var(--text)]"
                                    >
                                      -
                                    </button>
                                    <span className="text-xs font-mono tabular-nums font-semibold text-[var(--text)] min-w-[20px] text-center">
                                      {count}
                                    </span>
                                    <button
                                      type="button"
                                      onClick={() => incrementCountHabit(skill.id, 1)}
                                      aria-label={`Increment ${skill.n}`}
                                      className="min-h-[44px] min-w-[36px] flex items-center justify-center text-xs font-semibold text-[var(--ember-text)]"
                                    >
                                      +
                                    </button>
                                  </div>
                                ) : (
                                  <button
                                    type="button"
                                    onClick={() => toggleHabit(skill.id)}
                                    aria-label={checked ? `Unmark ${skill.n}` : `Complete ${skill.n}`}
                                    className={`min-h-[44px] min-w-[44px] rounded-[10px] flex items-center justify-center transition-colors ${
                                      checked
                                        ? 'bg-[var(--primary)] text-[var(--on-primary)]'
                                        : 'bg-[var(--surface)] border border-[var(--line)] text-[var(--text-2)] hover:border-[var(--line-strong)]'
                                    }`}
                                  >
                                    <Check className="w-4 h-4 stroke-[2.5]" />
                                  </button>
                                )}

                                <button
                                  type="button"
                                  onClick={() => onOpenEditSkill(skill)}
                                  className="min-h-[44px] min-w-[44px] flex items-center justify-center rounded-[10px] bg-[var(--surface)] border border-[var(--line)] text-[var(--text-2)] hover:text-[var(--text)]"
                                  title="Edit Skill"
                                  aria-label={`Edit ${skill.n}`}
                                >
                                  <MoreVertical className="w-4 h-4" />
                                </button>

                                {subSkills.length > 0 && (
                                  <button
                                    type="button"
                                    onClick={() => toggleSkillExpand(skill.id)}
                                    className="min-h-[44px] min-w-[44px] flex items-center justify-center rounded-[10px] bg-[var(--surface)] border border-[var(--line)] text-[var(--text-2)] hover:text-[var(--text)]"
                                    aria-label={isSkillExpanded ? `Collapse sub-skills of ${skill.n}` : `Expand sub-skills of ${skill.n}`}
                                  >
                                    {isSkillExpanded ? <ChevronDown className="w-4 h-4" /> : <ChevronRight className="w-4 h-4" />}
                                  </button>
                                )}
                              </div>
                            </div>

                            {/* Nested Sub-Skills Tree (Indented Branch) */}
                            {isSkillExpanded && subSkills.length > 0 && (
                              <div className="mt-2.5 pt-2 border-t border-[var(--line)] flex flex-col gap-1.5 pl-4 ml-2">
                                {subSkills.map(child => {
                                  const childChecked = isCheckedToday(child.id);
                                  return (
                                    <div
                                      key={child.id}
                                      className="flex items-center justify-between p-2 px-3 rounded-xl bg-[var(--surface)] border border-[var(--line)] text-xs"
                                    >
                                      <div className="flex items-center gap-2 min-w-0">
                                        <span className="text-sm shrink-0 flex items-center gap-1">
                                          <ArrowRight className="w-3 h-3 text-[var(--text-2)]" />
                                          <EntityIcon icon={child.e} sizeClass="w-4 h-4" textClass="text-sm" />
                                        </span>
                                        <span className="font-semibold text-[var(--text)] truncate">
                                          {child.n}
                                        </span>
                                        <span className="text-[10px] px-1.5 py-0.5 rounded-lg bg-[var(--surface-sunken)] text-[var(--text-2)] uppercase font-medium border border-[var(--line)]">
                                          {child.nature}
                                        </span>
                                      </div>

                                      <div className="flex items-center gap-1.5">
                                        <button
                                          type="button"
                                          onClick={() => toggleHabit(child.id)}
                                          aria-label={childChecked ? `Unmark ${child.n}` : `Complete ${child.n}`}
                                          className={`min-h-[44px] min-w-[44px] rounded-[10px] flex items-center justify-center transition-colors ${
                                            childChecked
                                              ? 'bg-[var(--primary)] text-[var(--on-primary)]'
                                              : 'bg-[var(--surface-sunken)] border border-[var(--line)] text-[var(--text-2)] hover:border-[var(--line-strong)]'
                                          }`}
                                        >
                                          <Check className="w-3.5 h-3.5 stroke-[2.5]" />
                                        </button>
                                        <button
                                          type="button"
                                          onClick={() => onOpenEditSkill(child)}
                                          aria-label={`Edit ${child.n}`}
                                          className="min-h-[44px] min-w-[44px] flex items-center justify-center rounded-[10px] text-[var(--text-2)] hover:text-[var(--text)]"
                                        >
                                          <Edit2 className="w-3.5 h-3.5" />
                                        </button>
                                      </div>
                                    </div>
                                  );
                                })}
                              </div>
                            )}
                          </div>
                        );
                      })}
                    </div>
                  )}
                </div>
              )}
            </div>
          );
        })}
      </div>
    </div>
  );
};
