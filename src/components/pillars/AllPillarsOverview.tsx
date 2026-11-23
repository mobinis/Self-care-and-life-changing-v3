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
      <div className="p-4 rounded-3xl bg-[var(--surface-raised)] border border-[var(--line)] shadow-xs flex flex-col gap-3.5">
        <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3">
          <div>
            <div className="flex items-center gap-2">
              <span className="text-xl">🌐</span>
              <h2 className="text-base font-black text-[var(--text)] tracking-tight">
                All Pillars Overview
              </h2>
            </div>
            <p className="text-[11px] text-[var(--text-muted)] mt-0.5">
              Comprehensive live breakdown across all {rootPillars.length} life domains
            </p>
          </div>

          <div className="flex items-center gap-2">
            {/* Create Pillar Action */}
            <button
              onClick={() => {
                soundManager.playChime('click');
                onOpenCreatePillar();
              }}
              className="min-h-[44px] px-3.5 rounded-xl bg-[var(--accent)] hover:bg-[var(--accent-hover)] active:scale-95 text-xs font-bold text-[var(--text-inverse)] shadow-xs transition-all flex items-center gap-1.5"
            >
              <Plus className="w-4 h-4" />
              <span>+ New Pillar</span>
            </button>
          </div>
        </div>

        {/* Search Bar & View Density Controls */}
        <div className="flex flex-col sm:flex-row items-center gap-2 pt-1 border-t border-[var(--line)]">
          <div className="relative flex-1 w-full">
            <Search className="w-4 h-4 absolute left-3.5 top-1/2 -translate-y-1/2 text-[var(--text-muted)]" />
            <input
              type="text"
              value={searchQuery}
              onChange={e => setSearchQuery(e.target.value)}
              placeholder="Search skills, anchors or domains across all pillars..."
              className="w-full min-h-[44px] pl-9 pr-8 py-2 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)] placeholder-[var(--text-dim)] focus:outline-hidden focus:border-[var(--accent)]"
            />
            {searchQuery && (
              <button
                onClick={() => setSearchQuery('')}
                className="min-h-[44px] min-w-[44px] absolute right-0 top-1/2 -translate-y-1/2 flex items-center justify-center text-xs text-[var(--text-muted)] hover:text-[var(--text)]"
              >
                ✕
              </button>
            )}
          </div>

          <div className="flex items-center gap-1.5 shrink-0 self-end sm:self-auto">
            {/* Expand / Collapse All */}
            <button
              onClick={() => toggleAllPillars(true)}
              className="min-h-[44px] py-1.5 px-3 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-[11px] font-bold text-[var(--text-muted)] hover:text-[var(--text)]"
              title="Expand All Pillars"
            >
              Expand All
            </button>
            <button
              onClick={() => toggleAllPillars(false)}
              className="min-h-[44px] py-1.5 px-3 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-[11px] font-bold text-[var(--text-muted)] hover:text-[var(--text)]"
              title="Collapse All Pillars"
            >
              Collapse
            </button>

            {/* Compact / Detailed Density Toggle */}
            <button
              onClick={() => {
                soundManager.playChime('click');
                setIsCompact(!isCompact);
              }}
              className="min-h-[44px] py-1.5 px-3 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-[11px] font-bold text-[var(--text-muted)] hover:text-[var(--text)] flex items-center gap-1"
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
          const pillarColor = pillar.color || '#3D7D62';

          // Completed habits under this pillar today
          const allPillarNodes = getAllDescendants(pillar.id);
          const completedCount = allPillarNodes.filter(n => isCheckedToday(n.id)).length;
          const completionPct = allPillarNodes.length > 0
            ? Math.round((completedCount / allPillarNodes.length) * 100)
            : 0;

          return (
            <div
              key={pillar.id}
              className={`rounded-3xl bg-[var(--surface-raised)] border transition-all shadow-xs ${
                pillar.isCustom
                  ? 'border-[var(--line-strong)] hover:border-[var(--accent)]'
                  : 'border-[var(--line)]'
              }`}
            >
              {/* Pillar Header Card */}
              <div
                className="p-3.5 flex items-center justify-between gap-3 cursor-pointer select-none"
                onClick={() => togglePillarExpand(pillar.id)}
              >
                <div className="flex items-center gap-2.5 min-w-0">
                  <div
                    className="w-10 h-10 rounded-2xl flex items-center justify-center text-xl shrink-0 shadow-xs overflow-hidden"
                    style={{ backgroundColor: `${pillarColor}25`, border: `1.5px solid ${pillarColor}` }}
                  >
                    <EntityIcon icon={pillar.e} sizeClass="w-10 h-10" textClass="text-xl" />
                  </div>

                  <div className="min-w-0">
                    <div className="flex items-center gap-1.5 flex-wrap">
                      <h3 className="text-sm font-black text-[var(--text)] truncate">
                        {pillar.n}
                      </h3>
                      {pillar.isCustom && (
                        <span className="text-[9px] px-1.5 py-0.5 rounded-md bg-[var(--surface-sunken)] text-[var(--warn)] font-bold border border-[var(--line)]">
                          Custom
                        </span>
                      )}
                      {pillar.id === 'unassigned' && (
                        <span className="text-[9px] px-1.5 py-0.5 rounded-md bg-[var(--surface-sunken)] text-[var(--text-muted)] font-bold border border-[var(--line)]">
                          Retained Archive
                        </span>
                      )}
                    </div>

                    <div className="flex items-center gap-2 text-[11px] text-[var(--text-muted)] mt-0.5">
                      <span className="font-mono tabular-nums">{rootSkills.length} root skills</span>
                      <span>·</span>
                      <span className="font-mono tabular-nums">{totalItemsCount} total items</span>
                      {allPillarNodes.length > 0 && (
                        <>
                          <span>·</span>
                          <span className="font-mono tabular-nums text-[var(--accent)] font-bold">
                            {completionPct}% today
                          </span>
                        </>
                      )}
                    </div>
                  </div>
                </div>

                {/* Right controls */}
                <div className="flex items-center gap-1.5 shrink-0" onClick={e => e.stopPropagation()}>
                  {/* Quick Add Root Skill Button */}
                  <button
                    onClick={() => {
                      soundManager.playChime('click');
                      onOpenAddRootSkill(pillar.id);
                    }}
                    className="min-h-[44px] px-3 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] hover:border-[var(--accent)] text-xs font-bold text-[var(--text)] flex items-center gap-1.5 transition-all"
                    title={`Add Root Skill under ${pillar.n}`}
                  >
                    <Plus className="w-3.5 h-3.5 text-[var(--accent)]" />
                    <span className="hidden sm:inline">+ Root Skill</span>
                  </button>

                  {/* Edit Pillar Trigger */}
                  <button
                    onClick={() => {
                      soundManager.playChime('click');
                      onOpenEditPillar(pillar);
                    }}
                    className="min-h-[44px] min-w-[44px] flex items-center justify-center p-2 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-[var(--text-muted)] hover:text-[var(--text)] transition-all"
                    title="Edit Pillar Settings"
                  >
                    <Edit2 className="w-4 h-4" />
                  </button>

                  {/* Expand Chevron */}
                  <button
                    onClick={() => togglePillarExpand(pillar.id)}
                    className="min-h-[44px] min-w-[44px] flex items-center justify-center p-2 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-[var(--text-muted)] hover:text-[var(--text)]"
                  >
                    {isExpanded ? <ChevronDown className="w-4 h-4" /> : <ChevronRight className="w-4 h-4" />}
                  </button>
                </div>
              </div>

              {/* Collapsible Content */}
              {isExpanded && (
                <div className="p-3.5 pt-0 border-t border-[var(--line)] flex flex-col gap-2">
                  {pillar.description && (
                    <p className="text-[11px] text-[var(--text-muted)] italic py-1">
                      "{pillar.description}"
                    </p>
                  )}

                  {rootSkills.length === 0 ? (
                    <div className="p-6 rounded-2xl bg-[var(--surface-sunken)] border border-dashed border-[var(--line)] flex flex-col items-center justify-center text-center gap-2">
                      <span className="text-2xl">🌱</span>
                      <div className="text-xs font-bold text-[var(--text)]">
                        No skills in this pillar yet
                      </div>
                      <p className="text-[11px] text-[var(--text-muted)] max-w-xs">
                        Create root skills or link existing habits to cultivate mastery in {pillar.n}.
                      </p>
                      <button
                        onClick={() => onOpenAddRootSkill(pillar.id)}
                        className="mt-1 min-h-[44px] px-3.5 rounded-xl bg-[var(--accent)] hover:bg-[var(--accent-hover)] text-xs font-bold text-[var(--text-inverse)] shadow-xs flex items-center gap-1.5 transition-all"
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
                            className={`rounded-2xl border transition-all ${
                              checked
                                ? 'bg-[var(--accent-muted)] border-[var(--accent)]'
                                : 'bg-[var(--surface-sunken)] border-[var(--line)] hover:border-[var(--line-strong)]'
                            } ${isCompact ? 'p-2' : 'p-3'}`}
                          >
                            {/* Skill Main Row */}
                            <div className="flex items-center justify-between gap-2.5">
                              <div className="flex items-center gap-2.5 min-w-0 flex-1">
                                <span className="shrink-0">
                                  <EntityIcon icon={skill.e} sizeClass="w-6 h-6" textClass="text-lg" />
                                </span>

                                <div className="min-w-0 flex-1">
                                  <div className="flex items-center gap-1.5 flex-wrap">
                                    <span className="text-xs font-bold text-[var(--text)] truncate">
                                      {skill.n}
                                    </span>
                                    <span className="text-[9px] px-1.5 py-0.5 rounded-md bg-[var(--surface)] text-[var(--text-muted)] uppercase font-bold border border-[var(--line)]">
                                      {skill.nature}
                                    </span>
                                    {skill.importance === 'critical' && (
                                      <span className="text-[9px] px-1.5 py-0.5 rounded-md bg-[var(--warn)]/15 text-[var(--warn)] font-bold border border-[var(--warn)]/30">
                                        ⭐ Critical
                                      </span>
                                    )}
                                  </div>

                                  {!isCompact && (
                                    <div className="flex items-center gap-2 mt-1 text-[10px] text-[var(--text-muted)]">
                                      {skill.ifThenAnchor && (
                                        <span className="flex items-center gap-1 truncate max-w-[180px]">
                                          <Anchor className="w-3 h-3 text-[var(--warn)] shrink-0" />
                                          {skill.ifThenAnchor}
                                        </span>
                                      )}
                                      {skill.routineTime && (
                                        <span>
                                          {skill.routineTime === 'morning' ? '🌅 Morning' : skill.routineTime === 'afternoon' ? '☀️ Afternoon' : skill.routineTime === 'evening' ? '🌙 Evening' : '🔄 Flexible'}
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
                                  <div className="flex items-center gap-1 bg-[var(--surface)] border border-[var(--line)] rounded-xl px-2 py-1 min-h-[44px]">
                                    <button
                                      onClick={() => incrementCountHabit(skill.id, -1)}
                                      aria-label={`Decrement ${skill.n}`}
                                      className="min-h-[40px] min-w-[32px] flex items-center justify-center text-xs font-bold text-[var(--text-muted)] hover:text-[var(--text)]"
                                    >
                                      -
                                    </button>
                                    <span className="text-xs font-mono tabular-nums font-bold text-[var(--text)] min-w-[20px] text-center">
                                      {count}
                                    </span>
                                    <button
                                      onClick={() => incrementCountHabit(skill.id, 1)}
                                      aria-label={`Increment ${skill.n}`}
                                      className="min-h-[40px] min-w-[32px] flex items-center justify-center text-xs font-bold text-[var(--accent)] hover:text-[var(--accent-hover)]"
                                    >
                                      +
                                    </button>
                                  </div>
                                ) : (
                                  <button
                                    onClick={() => toggleHabit(skill.id)}
                                    aria-label={checked ? `Unmark ${skill.n}` : `Complete ${skill.n}`}
                                    className={`min-h-[44px] min-w-[44px] rounded-xl flex items-center justify-center transition-all ${
                                      checked
                                        ? 'bg-[var(--accent)] text-[var(--text-inverse)] shadow-xs'
                                        : 'bg-[var(--surface)] border border-[var(--line)] text-[var(--text-muted)] hover:border-[var(--accent)]'
                                    }`}
                                  >
                                    <Check className="w-4 h-4 stroke-[3]" />
                                  </button>
                                )}

                                {/* Edit Skill */}
                                <button
                                  onClick={() => onOpenEditSkill(skill)}
                                  className="min-h-[44px] min-w-[44px] flex items-center justify-center p-2 rounded-xl bg-[var(--surface)] border border-[var(--line)] text-[var(--text-muted)] hover:text-[var(--text)]"
                                  title="Edit Skill"
                                  aria-label={`Edit ${skill.n}`}
                                >
                                  <MoreVertical className="w-4 h-4" />
                                </button>

                                {/* Expand Nested Sub-Skills */}
                                {subSkills.length > 0 && (
                                  <button
                                    onClick={() => toggleSkillExpand(skill.id)}
                                    className="min-h-[44px] min-w-[44px] flex items-center justify-center p-2 rounded-xl bg-[var(--surface)] border border-[var(--line)] text-[var(--text-muted)] hover:text-[var(--text)]"
                                    aria-label={isSkillExpanded ? `Collapse sub-skills of ${skill.n}` : `Expand sub-skills of ${skill.n}`}
                                  >
                                    {isSkillExpanded ? <ChevronDown className="w-4 h-4" /> : <ChevronRight className="w-4 h-4" />}
                                  </button>
                                )}
                              </div>
                            </div>

                            {/* Nested Sub-Skills Tree (Indented Branch) */}
                            {isSkillExpanded && subSkills.length > 0 && (
                              <div className="mt-2.5 pt-2 border-t border-[var(--line)] flex flex-col gap-1.5 pl-4 border-l-2 border-[var(--line-strong)] ml-2">
                                {subSkills.map(child => {
                                  const childChecked = isCheckedToday(child.id);
                                  return (
                                    <div
                                      key={child.id}
                                      className="flex items-center justify-between p-2 px-3 rounded-xl bg-[var(--surface)] border border-[var(--line)] text-xs"
                                    >
                                      <div className="flex items-center gap-2 min-w-0">
                                        <span className="text-sm shrink-0 flex items-center gap-1">
                                          <span>↳</span>
                                          <EntityIcon icon={child.e} sizeClass="w-4 h-4" textClass="text-sm" />
                                        </span>
                                        <span className="font-bold text-[var(--text)] truncate">
                                          {child.n}
                                        </span>
                                        <span className="text-[8px] px-1 py-0.5 rounded-md bg-[var(--surface-sunken)] text-[var(--text-muted)] uppercase font-bold border border-[var(--line)]">
                                          {child.nature}
                                        </span>
                                      </div>

                                      <div className="flex items-center gap-1.5">
                                        <button
                                          onClick={() => toggleHabit(child.id)}
                                          aria-label={childChecked ? `Unmark ${child.n}` : `Complete ${child.n}`}
                                          className={`min-h-[44px] min-w-[44px] rounded-lg flex items-center justify-center transition-all ${
                                            childChecked
                                              ? 'bg-[var(--accent)] text-[var(--text-inverse)]'
                                              : 'bg-[var(--surface-sunken)] border border-[var(--line)] text-[var(--text-muted)] hover:border-[var(--accent)]'
                                          }`}
                                        >
                                          <Check className="w-3.5 h-3.5 stroke-[3]" />
                                        </button>
                                        <button
                                          onClick={() => onOpenEditSkill(child)}
                                          aria-label={`Edit ${child.n}`}
                                          className="min-h-[44px] min-w-[44px] flex items-center justify-center p-2 rounded-lg text-[var(--text-muted)] hover:text-[var(--text)]"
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
