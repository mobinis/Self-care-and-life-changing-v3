import React, { useState, useEffect } from 'react';
import { useApp } from '../context/AppContext';
import { FutureLearningView } from '../components/roadmap/FutureLearningView';
import { ProgressionLabView } from '../components/progression/ProgressionLabView';
import { LearnScreen } from './LearnScreen';
import { BookLibraryScreen } from './BookLibraryScreen';
import { VideoLibraryScreen } from './VideoLibraryScreen';
import { AllPillarsOverview } from '../components/pillars/AllPillarsOverview';
import { PillarEditorModal } from '../components/pillars/PillarEditorModal';
import { SkillEditorModal } from '../components/pillars/SkillEditorModal';
import { GlobalMindMapTree } from '../components/pillars/GlobalMindMapTree';
import { WorkoutHubView } from '../components/workout/WorkoutHubView';
import { TransformationStudioView } from '../components/transformation/TransformationStudioView';
import { ExplorationHubView } from '../components/exploration/ExplorationHubView';
import { LongTermCompoundingGoalsView } from '../components/goals/LongTermCompoundingGoalsView';
import { ThingsILearnedView } from '../components/knowledge/ThingsILearnedView';
import { SystemsOverviewView } from '../components/systems/SystemsOverviewView';
import {
  List,
  Network,
  Plus,
  Check,
  X,
  Edit2,
  Trash2,
  Layers,
  Settings2,
  Globe,
  Gem,
  Compass,
  Dumbbell,
  Target,
  Brain,
  BookOpen,
  Lightbulb,
  TrendingUp,
  Flame,
  Coins,
  Film,
  Scale,
  PenLine,
  ArrowRight
} from 'lucide-react';
import { NodeItem } from '../types';
import { PillarBalanceRadarChart } from '../components/analytics/PillarBalanceRadarChart';
import { VirtueLedgerCard } from '../components/habits/VirtueLedgerCard';
import { soundManager } from '../utils/soundHaptics';
import { DateUtils } from '../utils/dateUtils';
import { EntityIcon } from '../components/common/EntityIcon';
import { IsolatedPluginSlotSection } from '../components/plugins/IsolatedPluginSlotSection';
import {
  computeGrowthEcosystemSynergy,
  computeLibraryScience,
} from '../utils/growthScienceEngine';
import { loadAllVideoProgress } from '../utils/videoProgressStore';

export type GrowthCategory =
  | 'systems'
  | 'domains'
  | 'things_learned'
  | 'roadmap'
  | 'mindmap'
  | 'virtues'
  | 'body'
  | 'studio'
  | 'lab'
  | 'recall'
  | 'library'
  | 'exploration'
  | 'compounding';

interface GrowthCategoryItem {
  id: GrowthCategory;
  name: string;
  Icon: React.ComponentType<{ className?: string }>;
}

const GROWTH_CATEGORIES: GrowthCategoryItem[] = [
  { id: 'systems', name: 'Systems', Icon: Settings2 },
  { id: 'domains', name: 'Domains', Icon: Globe },
  { id: 'things_learned', name: 'Things I Learned', Icon: Gem },
  { id: 'roadmap', name: 'Roadmap', Icon: Compass },
  { id: 'mindmap', name: 'Mind Map', Icon: Network },
  { id: 'virtues', name: 'Franklin Virtues', Icon: Scale },
  { id: 'body', name: 'Calisthenics', Icon: Dumbbell },
  { id: 'studio', name: 'Transformation', Icon: Flame },
  { id: 'lab', name: 'Progression Lab', Icon: Target },
  { id: 'recall', name: 'Feynman Recall', Icon: Brain },
  { id: 'library', name: 'Library', Icon: BookOpen },
  { id: 'exploration', name: 'Explorations', Icon: Lightbulb },
  { id: 'compounding', name: 'Compounding', Icon: TrendingUp },
];

export const GrowthScreen: React.FC = () => {
  const { state, activeTab, setActiveTab, addSkillNode, deleteSkillNode, toggleHabit, showToast } = useApp();

  // Systems first, all 12 Specialized Hubs Preserved
  const [selectedCategory, setSelectedCategory] = useState<GrowthCategory>(() => {
    if ((activeTab as string) === 'systems') return 'systems';
    if ((activeTab as string) === 'mindmap') return 'mindmap';
    if ((activeTab as string) === 'virtues') return 'virtues';
    if ((activeTab as string) === 'things_learned') return 'things_learned';
    if ((activeTab as string) === 'roadmap') return 'roadmap';
    if (activeTab === 'studio') return 'studio';
    if (activeTab === 'body' || activeTab === 'workout') return 'body';
    if (activeTab === 'learn') return 'recall';
    if (activeTab === 'books' || activeTab === 'videos') return 'library';
    return 'systems';
  });

  useEffect(() => {
    if ((activeTab as string) === 'systems') {
      setSelectedCategory('systems');
    } else if ((activeTab as string) === 'mindmap') {
      setSelectedCategory('mindmap');
    } else if ((activeTab as string) === 'virtues') {
      setSelectedCategory('virtues');
    } else if ((activeTab as string) === 'things_learned') {
      setSelectedCategory('things_learned');
    } else if ((activeTab as string) === 'roadmap') {
      setSelectedCategory('roadmap');
    } else if (activeTab === 'studio') {
      setSelectedCategory('studio');
    } else if (activeTab === 'body' || activeTab === 'workout') {
      setSelectedCategory('body');
    } else if (activeTab === 'learn') {
      setSelectedCategory('recall');
    } else if (activeTab === 'books' || activeTab === 'videos') {
      setSelectedCategory('library');
    } else if (activeTab === 'skills') {
      setSelectedCategory('domains');
    } else if (activeTab === 'growth') {
      setSelectedCategory('systems');
    }
  }, [activeTab]);

  const [skillsViewMode, setSkillsViewMode] = useState<'all' | 'outline' | 'mindmap'>('all');
  const [libraryFilter, setLibraryFilter] = useState<'all' | 'books' | 'videos'>('all');

  // Pillar & Skill Modals
  const [isPillarModalOpen, setIsPillarModalOpen] = useState(false);
  const [pillarToEdit, setPillarToEdit] = useState<NodeItem | null>(null);
  const [isSkillModalOpen, setIsSkillModalOpen] = useState(false);
  const [skillToEdit, setSkillToEdit] = useState<NodeItem | null>(null);
  const [defaultParentForSkill, setDefaultParentForSkill] = useState<string>('learn');

  // Contextual Bottom Sheet for Skill Actions
  const [selectedSkillForAction, setSelectedSkillForAction] = useState<NodeItem | null>(null);
  const [isAddChildOpen, setIsAddChildOpen] = useState(false);
  const [childName, setChildName] = useState('');
  const [childEmoji, setChildEmoji] = useState('');
  const [childNature] = useState<'skill' | 'technique' | 'concept' | 'course' | 'habit'>('technique');

  // Contextual Bottom Sheet inline delete confirmation
  const [confirmDeleteSkillId, setConfirmDeleteSkillId] = useState<string | null>(null);

  const rootPillars = state.nodes.filter(n => n.p === '0');
  const activePractices = state.nodes.filter(n => n.p !== '0' && !n.isArchived);

  const todayStr = DateUtils.todayStr();
  const isCheckedToday = (id: string) => state.ev.some(e => e.n === id && e.d === todayStr);
  const doneTodayCount = activePractices.filter(n => isCheckedToday(n.id)).length;
  const activeSystemsCount = (state.systems || []).filter(s => s.status === 'active').length;

  const synergy = computeGrowthEcosystemSynergy({
    todayStr,
    virtueRecords: state.virtueRecords,
    journalCountToday: (state.jr || []).filter(j => j.d === todayStr).length,
    learnedItems: state.learnedItems || [],
    compoundingMetrics: state.compoundingMetrics || [],
    explorationItems: state.explorationItems || [],
    transformationCycles: state.transformationCycles || [],
  });

  const completedVideoIds = new Set(
    Object.entries(loadAllVideoProgress())
      .filter(([, rec]) => Boolean(rec?.completed))
      .map(([id]) => id)
  );
  const libraryScience = computeLibraryScience(
    state.bookResources || [],
    state.videoResources || [],
    state.readingSessions || [],
    completedVideoIds
  );

  const handleAddChildSkill = () => {
    if (!selectedSkillForAction || !childName.trim()) return;
    addSkillNode({
      p: selectedSkillForAction.id,
      e: childEmoji || '🌱',
      n: childName.trim(),
      k: 'check',
      g: 1,
      nature: childNature,
      importance: 'medium',
      routineTime: 'morning'
    });
    setChildName('');
    setIsAddChildOpen(false);
    setSelectedSkillForAction(null);
    showToast(`Added practice under ${selectedSkillForAction.n}`);
  };

  return (
    <div className="flex flex-col gap-4 pb-8">
      {/* 1. Primary Systems Hero Banner & Specialist Hubs Toggle */}
      <div className="glass-card p-3 sm:p-4 rounded-xl bg-[var(--surface)] border border-[var(--line)] flex flex-col gap-3">
        <div className="flex items-center justify-between gap-2 flex-wrap">
          <div className="flex items-center gap-2.5">
            <div className="w-10 h-10 rounded-xl bg-[var(--surface-sunken)] text-[var(--primary)] border border-[var(--line)] flex items-center justify-center shrink-0">
              <Settings2 className="w-5 h-5 stroke-[1.75]" />
            </div>
            <div>
              <h2 className="text-base sm:text-lg font-semibold text-[var(--text)]">
                Life Systems
              </h2>
              <p className="text-xs text-[var(--text-2)]">
                Repeatable methods, minimum actions, and recovery plans.
              </p>
            </div>
          </div>

          <button
            type="button"
            onClick={() => {
              soundManager.playChime('click');
              setSelectedCategory(selectedCategory === 'systems' ? 'domains' : 'systems');
            }}
            className="min-h-[44px] px-3.5 py-2 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] hover:border-[var(--line-strong)] text-xs font-medium text-[var(--text)] flex items-center gap-1.5 transition-colors"
          >
            <span>{selectedCategory === 'systems' ? 'Specialist Hubs (12)' : 'Back to Systems'}</span>
          </button>
        </div>

        {/* Secondary Hub Selector when exploring specialist tools */}
        {selectedCategory !== 'systems' && (
          <div className="pt-2 border-t border-[var(--line)]">
            <div className="text-[11px] font-medium text-[var(--text-2)] uppercase tracking-wider mb-2 px-0.5">
              Specialist Hubs
            </div>
            <div className="grid grid-cols-2 sm:grid-cols-3 md:grid-cols-4 gap-2">
              {GROWTH_CATEGORIES.filter(c => c.id !== 'systems').map(cat => {
                const isSelected = selectedCategory === cat.id;
                const Icon = cat.Icon;
                return (
                  <button
                    key={cat.id}
                    type="button"
                    onClick={() => {
                      soundManager.playChime('click');
                      setSelectedCategory(cat.id);
                    }}
                    className={`py-2 px-2.5 rounded-lg text-xs font-medium flex items-center gap-2 transition-colors min-h-[44px] border ${
                      isSelected
                        ? 'bg-[var(--primary)] border-[var(--primary)] text-[var(--on-primary)]'
                        : 'bg-[var(--surface-sunken)] text-[var(--text-2)] hover:text-[var(--text)] hover:border-[var(--line-strong)] border-[var(--line)]'
                    }`}
                    aria-pressed={isSelected}
                  >
                    <Icon className="w-4 h-4 stroke-[1.75] shrink-0" />
                    <span className="truncate text-[11px] font-medium">{cat.name}</span>
                  </button>
                );
              })}
            </div>
          </div>
        )}
      </div>

      {/* 2. TAB: LIFE SYSTEMS */}
      {selectedCategory === 'systems' && (
        <>
          <SystemsOverviewView />
          {/* Cross-Hub Science & Synergy Strip */}
          <div className="p-3.5 rounded-xl bg-[var(--surface)] border border-[var(--line)] flex flex-col gap-2.5">
            <div className="flex items-center justify-between gap-2 flex-wrap">
              <span className="text-xs font-semibold text-[var(--text)]">
                Cross-Hub Ecosystem Synergy
              </span>
              <span className="text-xs font-mono tabular-nums text-[var(--text-2)]">
                Virtues {synergy.virtuesUpheldToday}/13 ({synergy.virtueWeeklyAdherencePct}% 7d) · Retention {synergy.retentionIndexPct}% · Compounding {synergy.avgCompoundingProgressPct}%
              </span>
            </div>
            <div className="flex items-center gap-2 flex-wrap">
              <button
                type="button"
                onClick={() => setSelectedCategory('virtues')}
                className="min-h-[44px] px-3 py-1.5 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] hover:border-[var(--line-strong)] text-xs font-medium text-[var(--text)] flex items-center gap-1.5"
              >
                <Scale className="w-3.5 h-3.5 text-[var(--ember-text)]" />
                <span>Franklin Virtues</span>
              </button>
              <button
                type="button"
                onClick={() => setSelectedCategory('things_learned')}
                className="min-h-[44px] px-3 py-1.5 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] hover:border-[var(--line-strong)] text-xs font-medium text-[var(--text)] flex items-center gap-1.5 tabular-nums"
              >
                <Gem className="w-3.5 h-3.5 text-[var(--ok)]" />
                <span>Things I Learned ({synergy.dueRecallCount} due)</span>
              </button>
              <button
                type="button"
                onClick={() => setSelectedCategory('compounding')}
                className="min-h-[44px] px-3 py-1.5 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] hover:border-[var(--line-strong)] text-xs font-medium text-[var(--text)] flex items-center gap-1.5"
              >
                <TrendingUp className="w-3.5 h-3.5 text-[var(--ember-text)]" />
                <span>Compounding</span>
              </button>
              <button
                type="button"
                onClick={() => setActiveTab('reflect')}
                className="min-h-[44px] px-3 py-1.5 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] hover:border-[var(--line-strong)] text-xs font-medium text-[var(--text)] flex items-center gap-1.5"
              >
                <PenLine className="w-3.5 h-3.5 text-[var(--ember-text)]" />
                <span>Journal Hub ({synergy.journalCountToday} today)</span>
                <ArrowRight className="w-3 h-3 text-[var(--text-2)]" />
              </button>
            </div>
          </div>
          <IsolatedPluginSlotSection slotId="systems.specialist_hub" />
        </>
      )}

      <IsolatedPluginSlotSection slotId="growth.hub" />

      {/* 3. TAB 1: DOMAINS & PRACTICES OVERVIEW */}
      {selectedCategory === 'domains' && (
        <div className="flex flex-col gap-4">
          <div className="glass-card p-4 sm:p-5 rounded-xl bg-[var(--surface)] border border-[var(--line)] flex flex-col sm:flex-row sm:items-center justify-between gap-3">
            <div className="flex items-center gap-3.5">
              <div className="min-w-[52px] h-12 px-2 rounded-xl bg-[var(--surface-sunken)] text-[var(--ember-text)] border border-[var(--line)] flex items-center justify-center text-sm font-medium shrink-0 font-mono tabular-nums">
                {doneTodayCount}/{activePractices.length}
              </div>
              <div>
                <h3 className="text-base font-semibold text-[var(--text)]">
                  Domains &amp; Practices Overview
                </h3>
                <p className="text-xs text-[var(--text-2)] tabular-nums">
                  {rootPillars.length} pillars · {activeSystemsCount} active system{activeSystemsCount === 1 ? '' : 's'} · {doneTodayCount} completed today
                </p>
              </div>
            </div>

            <div className="flex items-center gap-3 self-start sm:self-auto flex-wrap text-xs font-mono tabular-nums text-[var(--text-2)]">
              <span className="font-medium text-[var(--ember-text)] inline-flex items-center gap-1">
                <Flame className="w-3.5 h-3.5 stroke-[1.75]" />
                <span>{state.dailyThreeStreak.cur}d streak</span>
              </span>
              <span aria-hidden="true">·</span>
              <span className="font-medium text-[var(--text)] inline-flex items-center gap-1">
                <Coins className="w-3.5 h-3.5 stroke-[1.75] text-[var(--text-2)]" />
                <span>{state.coins} coins</span>
              </span>
            </div>
          </div>

          <PillarBalanceRadarChart />

          {/* Interactive Skills Tree Container */}
          <div className="flex flex-col gap-3">
            <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-2 p-2.5 rounded-xl bg-[var(--surface)] border border-[var(--line)]">
              <span className="text-xs font-medium text-[var(--text-2)] uppercase tracking-wider pl-1">
                Pillars &amp; Skill Tree
              </span>

              <div className="flex items-center gap-2 flex-wrap">
                <div className="flex items-center rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] p-0.5 flex-wrap">
                  <button
                    type="button"
                    onClick={() => {
                      soundManager.playChime('click');
                      setSkillsViewMode('all');
                    }}
                    className={`min-h-[44px] py-1.5 px-3 rounded-md text-xs font-medium flex items-center gap-1.5 transition-colors ${
                      skillsViewMode === 'all'
                        ? 'bg-[var(--primary)] text-[var(--on-primary)]'
                        : 'text-[var(--text-2)] hover:text-[var(--text)]'
                    }`}
                  >
                    <Layers className="w-3.5 h-3.5 stroke-[1.75]" />
                    <span>All Pillars</span>
                  </button>
                  <button
                    type="button"
                    onClick={() => {
                      soundManager.playChime('click');
                      setSkillsViewMode('outline');
                    }}
                    className={`min-h-[44px] py-1.5 px-3 rounded-md text-xs font-medium flex items-center gap-1.5 transition-colors ${
                      skillsViewMode === 'outline'
                        ? 'bg-[var(--primary)] text-[var(--on-primary)]'
                        : 'text-[var(--text-2)] hover:text-[var(--text)]'
                    }`}
                  >
                    <List className="w-3.5 h-3.5 stroke-[1.75]" />
                    <span>Outline</span>
                  </button>
                  <button
                    type="button"
                    onClick={() => {
                      soundManager.playChime('click');
                      setSkillsViewMode('mindmap');
                    }}
                    className={`min-h-[44px] py-1.5 px-3 rounded-md text-xs font-medium flex items-center gap-1.5 transition-colors ${
                      skillsViewMode === 'mindmap'
                        ? 'bg-[var(--primary)] text-[var(--on-primary)]'
                        : 'text-[var(--text-2)] hover:text-[var(--text)]'
                    }`}
                  >
                    <Network className="w-3.5 h-3.5 stroke-[1.75]" />
                    <span>Mind Map</span>
                  </button>
                </div>

                <button
                  type="button"
                  onClick={() => {
                    soundManager.playChime('click');
                    setPillarToEdit(null);
                    setIsPillarModalOpen(true);
                  }}
                  className="min-h-[44px] py-1.5 px-3 rounded-lg bg-[var(--primary)] text-xs font-medium text-[var(--on-primary)] flex items-center gap-1 hover:opacity-95 transition-opacity"
                  title="Create Custom Pillar"
                >
                  <Plus className="w-3.5 h-3.5 stroke-[1.75]" />
                  <span className="hidden sm:inline">Pillar</span>
                </button>
              </div>
            </div>

            {skillsViewMode === 'all' && (
              <AllPillarsOverview
                onOpenCreatePillar={() => {
                  setPillarToEdit(null);
                  setIsPillarModalOpen(true);
                }}
                onOpenEditPillar={pillar => {
                  setPillarToEdit(pillar);
                  setIsPillarModalOpen(true);
                }}
                onOpenAddRootSkill={pillarId => {
                  setSkillToEdit(null);
                  setDefaultParentForSkill(pillarId);
                  setIsSkillModalOpen(true);
                }}
                onOpenEditSkill={skill => {
                  setSkillToEdit(skill);
                  setIsSkillModalOpen(true);
                }}
              />
            )}

            {skillsViewMode === 'outline' && (
              <div className="flex flex-col gap-3">
                {rootPillars.map(pillar => {
                  const subNodes = state.nodes.filter(n => n.p === pillar.id);
                  return (
                    <div
                      key={pillar.id}
                      className="p-3.5 rounded-xl bg-[var(--surface)] border border-[var(--line)]"
                    >
                      <div className="flex items-center justify-between pb-2 mb-2 border-b border-[var(--line)]">
                        <div className="flex items-center gap-2 min-w-0">
                          <EntityIcon icon={pillar.e} sizeClass="w-6 h-6" textClass="text-lg" />
                          <h3 className="text-sm font-semibold text-[var(--text)] break-words leading-tight">
                            {pillar.n}
                          </h3>
                          {pillar.isCustom && (
                            <span className="text-xs text-[var(--ember-text)] font-medium">
                              · Custom
                            </span>
                          )}
                          <span className="text-xs text-[var(--text-2)] font-mono tabular-nums">
                            · {subNodes.length} items
                          </span>
                        </div>

                        <div className="flex items-center gap-1.5">
                          <button
                            type="button"
                            onClick={() => {
                              setPillarToEdit(pillar);
                              setIsPillarModalOpen(true);
                            }}
                            aria-label={`Edit ${pillar.n}`}
                            className="min-w-[44px] min-h-[44px] rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-[var(--text-2)] hover:text-[var(--text)] flex items-center justify-center"
                            title="Edit Pillar"
                          >
                            <Edit2 className="w-3.5 h-3.5 stroke-[1.75]" />
                          </button>

                          <button
                            type="button"
                            onClick={() => {
                              setSkillToEdit(null);
                              setDefaultParentForSkill(pillar.id);
                              setIsSkillModalOpen(true);
                            }}
                            className="min-h-[44px] py-2 px-3 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] hover:border-[var(--line-strong)] text-xs font-medium text-[var(--text)] flex items-center gap-1"
                          >
                            <Plus className="w-3.5 h-3.5 stroke-[1.75]" />
                            <span>Add</span>
                          </button>
                        </div>
                      </div>

                      <div className="flex flex-col gap-2 pl-2">
                        {subNodes.map(node => (
                          <div
                            key={node.id}
                            className="flex items-center justify-between p-2 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)]"
                          >
                            <div className="flex items-center gap-2 min-w-0">
                              <EntityIcon icon={node.e} sizeClass="w-5 h-5" textClass="text-sm" />
                              <span className="text-xs font-medium text-[var(--text)] truncate">{node.n}</span>
                              <span className="text-[11px] text-[var(--text-2)]">
                                · {node.nature}
                              </span>
                            </div>
                            <button
                              type="button"
                              aria-label={`Edit ${node.n}`}
                              onClick={() => {
                                setSkillToEdit(node);
                                setIsSkillModalOpen(true);
                              }}
                              className="min-w-[44px] min-h-[44px] flex items-center justify-center rounded-lg text-[var(--text-2)] hover:text-[var(--text)]"
                            >
                              <Edit2 className="w-3.5 h-3.5 stroke-[1.75]" />
                            </button>
                          </div>
                        ))}
                      </div>
                    </div>
                  );
                })}
              </div>
            )}

            {skillsViewMode === 'mindmap' && (
              <div className="p-3 sm:p-4 rounded-xl bg-[var(--surface)] border border-[var(--line)]">
                <GlobalMindMapTree
                  onOpenAddSkill={(pillarId) => {
                    setDefaultParentForSkill(pillarId);
                    setIsSkillModalOpen(true);
                  }}
                />
              </div>
            )}
          </div>
        </div>
      )}

      {selectedCategory === 'things_learned' && <ThingsILearnedView />}

      {selectedCategory === 'mindmap' && (
        <div className="p-4 rounded-xl bg-[var(--surface)] border border-[var(--line)]">
          <GlobalMindMapTree
            onOpenAddSkill={(pillarId) => {
              setDefaultParentForSkill(pillarId);
              setIsSkillModalOpen(true);
            }}
          />
        </div>
      )}

      {selectedCategory === 'virtues' && <VirtueLedgerCard />}
      {selectedCategory === 'roadmap' && <FutureLearningView />}
      {selectedCategory === 'body' && <WorkoutHubView />}
      {selectedCategory === 'studio' && <TransformationStudioView />}
      {selectedCategory === 'lab' && <ProgressionLabView />}
      {selectedCategory === 'recall' && <LearnScreen />}

      {selectedCategory === 'library' && (
        <div className="flex flex-col gap-3">
          {/* PQ4R & Paivio Dual-Coding Synthesis Banner */}
          <div className="p-3.5 rounded-xl bg-[var(--surface)] border border-[var(--line)] flex flex-col sm:flex-row sm:items-center justify-between gap-2">
            <div>
              <div className="text-xs font-semibold text-[var(--text)]">
                PQ4R Study &amp; Dual-Coding Summary (Paivio 1971)
              </div>
              <p className="text-[11px] text-[var(--text-2)] tabular-nums mt-0.5">
                {libraryScience.booksCompleted}/{libraryScience.totalBooks} books completed · {libraryScience.totalPagesRead} pages ({libraryScience.avgBookCompletionPct}% avg) · {libraryScience.videosCompleted}/{libraryScience.totalVideos} videos · {libraryScience.totalReadingMinutes}m deep reading · {libraryScience.dualCodingActive ? 'Dual-coding active' : 'Pair reading with video notes'}
              </p>
            </div>
            <button
              type="button"
              onClick={() => setSelectedCategory('things_learned')}
              className="min-h-[44px] px-3 py-1.5 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] hover:border-[var(--line-strong)] text-xs font-medium text-[var(--ember-text)] flex items-center gap-1.5 shrink-0"
            >
              <Gem className="w-3.5 h-3.5" />
              <span>Things I Learned</span>
            </button>
          </div>

          <div className="flex items-center gap-2 p-2 rounded-xl bg-[var(--surface)] border border-[var(--line)] flex-wrap">
            <button
              type="button"
              onClick={() => setLibraryFilter('all')}
              className={`min-h-[44px] px-3 py-2 rounded-lg text-xs font-medium ${
                libraryFilter === 'all' ? 'bg-[var(--primary)] text-[var(--on-primary)]' : 'text-[var(--text-2)]'
              }`}
            >
              All Curations
            </button>
            <button
              type="button"
              onClick={() => setLibraryFilter('books')}
              className={`min-h-[44px] px-3 py-2 rounded-lg text-xs font-medium inline-flex items-center gap-1.5 ${
                libraryFilter === 'books' ? 'bg-[var(--primary)] text-[var(--on-primary)]' : 'text-[var(--text-2)]'
              }`}
            >
              <BookOpen className="w-3.5 h-3.5 stroke-[1.75]" />
              <span>Books</span>
            </button>
            <button
              type="button"
              onClick={() => setLibraryFilter('videos')}
              className={`min-h-[44px] px-3 py-2 rounded-lg text-xs font-medium inline-flex items-center gap-1.5 ${
                libraryFilter === 'videos' ? 'bg-[var(--primary)] text-[var(--on-primary)]' : 'text-[var(--text-2)]'
              }`}
            >
              <Film className="w-3.5 h-3.5 stroke-[1.75]" />
              <span>Videos</span>
            </button>
          </div>
          {libraryFilter !== 'videos' && <BookLibraryScreen />}
          {libraryFilter !== 'books' && <VideoLibraryScreen />}
        </div>
      )}

      {selectedCategory === 'exploration' && <ExplorationHubView />}
      {selectedCategory === 'compounding' && <LongTermCompoundingGoalsView />}

      {/* CONTEXTUAL ACTION BOTTOM SHEET FOR SKILLS */}
      {selectedSkillForAction && (
        <div className="fixed inset-0 z-50 flex items-end sm:items-center justify-center bg-[var(--modal-backdrop)]">
          <div
            className="absolute inset-0"
            onClick={() => {
              setSelectedSkillForAction(null);
              setConfirmDeleteSkillId(null);
            }}
          />
          <div className="relative z-10 w-full max-w-md rounded-t-2xl sm:rounded-2xl bg-[var(--surface-raised)] border border-[var(--line)] p-5 flex flex-col gap-3">
            <div className="flex items-center justify-between pb-2 border-b border-[var(--line)]">
              <div className="flex items-center gap-2">
                <EntityIcon icon={selectedSkillForAction.e} sizeClass="w-7 h-7" textClass="text-lg" />
                <div>
                  <h3 className="text-sm font-semibold text-[var(--text)]">
                    {selectedSkillForAction.n}
                  </h3>
                  <span className="text-[10px] text-[var(--text-2)] uppercase font-medium">
                    {selectedSkillForAction.nature} · {selectedSkillForAction.importance}
                  </span>
                </div>
              </div>
              <button
                type="button"
                aria-label="Close skill actions"
                onClick={() => {
                  setSelectedSkillForAction(null);
                  setConfirmDeleteSkillId(null);
                }}
                className="min-w-[44px] min-h-[44px] rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-[var(--text-2)] hover:text-[var(--text)] flex items-center justify-center"
              >
                <X className="w-4 h-4 stroke-[1.75]" />
              </button>
            </div>

            <div className="flex flex-col gap-2 mt-1">
              <button
                type="button"
                onClick={() => setIsAddChildOpen(true)}
                className="min-h-[44px] flex items-center gap-3 p-3 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] hover:border-[var(--line-strong)] text-left transition-colors"
              >
                <Plus className="w-4 h-4 stroke-[1.75] text-[var(--primary)] shrink-0" />
                <div>
                  <div className="text-xs font-medium text-[var(--text)]">Add Sub-Skill</div>
                  <div className="text-[11px] text-[var(--text-2)]">Nest a new practice underneath</div>
                </div>
              </button>

              <button
                type="button"
                onClick={() => {
                  soundManager.playChime('success');
                  toggleHabit(selectedSkillForAction.id);
                  setSelectedSkillForAction(null);
                }}
                className="min-h-[44px] flex items-center gap-3 p-3 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] hover:border-[var(--line-strong)] text-left transition-colors"
              >
                <Check className="w-4 h-4 stroke-[1.75] text-[var(--ok)] shrink-0" />
                <div>
                  <div className="text-xs font-medium text-[var(--text)]">Check In Today</div>
                  <div className="text-[11px] text-[var(--text-2)]">Log practice repetition for today</div>
                </div>
              </button>

              <button
                type="button"
                onClick={() => {
                  setSkillToEdit(selectedSkillForAction);
                  setIsSkillModalOpen(true);
                  setSelectedSkillForAction(null);
                }}
                className="min-h-[44px] flex items-center gap-3 p-3 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] hover:border-[var(--line-strong)] text-left transition-colors"
              >
                <Edit2 className="w-4 h-4 stroke-[1.75] text-[var(--text-2)] shrink-0" />
                <div>
                  <div className="text-xs font-medium text-[var(--text)]">Edit Skill Details</div>
                  <div className="text-[11px] text-[var(--text-2)]">Rename, change routine window, or cue</div>
                </div>
              </button>

              {/* Delete Skill with Inline Confirmation (No window.confirm) */}
              {selectedSkillForAction.p !== '0' && (
                confirmDeleteSkillId === selectedSkillForAction.id ? (
                  <div className="p-3 rounded-xl bg-[var(--surface-sunken)] border border-[var(--danger)]/40 flex flex-col gap-2">
                    <div className="text-xs font-medium text-[var(--danger)]">
                      Remove "{selectedSkillForAction.n}"? Completion history stays intact.
                    </div>
                    <div className="flex items-center gap-2">
                      <button
                        type="button"
                        onClick={() => {
                          deleteSkillNode(selectedSkillForAction.id);
                          setConfirmDeleteSkillId(null);
                          setSelectedSkillForAction(null);
                        }}
                        className="min-h-[44px] flex-1 px-3 rounded-lg bg-[var(--danger)] text-[var(--on-danger)] text-xs font-medium"
                      >
                        Confirm delete
                      </button>
                      <button
                        type="button"
                        onClick={() => setConfirmDeleteSkillId(null)}
                        className="min-h-[44px] px-3 rounded-lg bg-[var(--surface)] border border-[var(--line)] text-xs font-medium text-[var(--text)]"
                      >
                        Cancel
                      </button>
                    </div>
                  </div>
                ) : (
                  <button
                    type="button"
                    onClick={() => setConfirmDeleteSkillId(selectedSkillForAction.id)}
                    className="min-h-[44px] flex items-center gap-3 p-3 rounded-xl bg-[var(--surface-sunken)] border border-[var(--danger)]/30 hover:border-[var(--danger)] text-left transition-colors"
                  >
                    <Trash2 className="w-4 h-4 stroke-[1.75] text-[var(--danger)] shrink-0" />
                    <div>
                      <div className="text-xs font-medium text-[var(--danger)]">Delete Skill</div>
                      <div className="text-[11px] text-[var(--text-2)]">Remove from skill tree</div>
                    </div>
                  </button>
                )
              )}
            </div>

            {isAddChildOpen && (
              <div className="mt-2 p-3 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] flex flex-col gap-2">
                <div className="text-xs font-medium text-[var(--text)]">
                  Add Child to {selectedSkillForAction.n}
                </div>
                <div className="flex gap-2">
                  <input
                    type="text"
                    value={childEmoji}
                    onChange={e => setChildEmoji(e.target.value)}
                    placeholder="Icon"
                    aria-label="Sub-skill icon"
                    className="w-14 min-h-[44px] text-center p-2 rounded-lg bg-[var(--surface)] border border-[var(--line)] text-xs text-[var(--text)]"
                  />
                  <input
                    type="text"
                    value={childName}
                    onChange={e => setChildName(e.target.value)}
                    placeholder="Sub-skill name..."
                    aria-label="Sub-skill name"
                    className="flex-1 min-h-[44px] p-2 rounded-lg bg-[var(--surface)] border border-[var(--line)] text-xs text-[var(--text)] focus:outline-none focus:border-[var(--line-strong)]"
                  />
                </div>
                <div className="flex justify-end gap-2 mt-1">
                  <button
                    type="button"
                    onClick={() => setIsAddChildOpen(false)}
                    className="min-h-[44px] py-1 px-3 rounded-lg text-xs font-medium text-[var(--text-2)]"
                  >
                    Cancel
                  </button>
                  <button
                    type="button"
                    onClick={handleAddChildSkill}
                    className="min-h-[44px] py-1 px-4 rounded-lg bg-[var(--primary)] text-[var(--on-primary)] text-xs font-medium"
                  >
                    Save
                  </button>
                </div>
              </div>
            )}
          </div>
        </div>
      )}

      {/* Custom Pillar Editor / Creator Modal */}
      <PillarEditorModal
        isOpen={isPillarModalOpen}
        onClose={() => setIsPillarModalOpen(false)}
        pillarToEdit={pillarToEdit}
      />

      {/* Skill Editor / Creator Modal */}
      <SkillEditorModal
        isOpen={isSkillModalOpen}
        onClose={() => setIsSkillModalOpen(false)}
        skillToEdit={skillToEdit}
        defaultParentId={defaultParentForSkill}
      />
    </div>
  );
};
