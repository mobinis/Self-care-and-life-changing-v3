import React, { useState, useEffect } from 'react';
import { useApp } from '../context/AppContext';
import { FutureLearningView } from '../components/roadmap/FutureLearningView';
import { ProgressionLabView } from '../components/progression/ProgressionLabView';
import { SkillsScreen } from './SkillsScreen';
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
  Sparkles,
  GitBranch,
  Brain,
  BookOpen,
  Compass,
  List,
  Network,
  Plus,
  Check,
  MoreVertical,
  X,
  Target,
  Edit2,
  Trash2,
  Flame,
  ArrowRight,
  Layers,
  Dumbbell,
  Lightbulb,
  TrendingUp
} from 'lucide-react';
import { NodeItem, LearnItem } from '../types';
import { PillarBalanceRadarChart } from '../components/analytics/PillarBalanceRadarChart';
import { soundManager } from '../utils/soundHaptics';
import { DateUtils } from '../utils/dateUtils';

export type GrowthCategory =
  | 'systems'
  | 'domains'
  | 'things_learned'
  | 'roadmap'
  | 'mindmap'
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
  icon: string;
}

const GROWTH_CATEGORIES: GrowthCategoryItem[] = [
  { id: 'systems', name: 'Systems', icon: '⚙️' },
  { id: 'domains', name: 'Domains', icon: '🌐' },
  { id: 'things_learned', name: 'Things I Learned', icon: '💎' },
  { id: 'roadmap', name: 'Roadmap', icon: '🧭' },
  { id: 'mindmap', name: 'Mind Map', icon: '🌿' },
  { id: 'body', name: 'Calisthenics', icon: '💪' },
  { id: 'studio', name: 'Transformation', icon: '✨' },
  { id: 'lab', name: 'Progression Lab', icon: '🎯' },
  { id: 'recall', name: 'Feynman Recall', icon: '🧠' },
  { id: 'library', name: 'Library', icon: '📚' },
  { id: 'exploration', name: 'Explorations', icon: '💡' },
  { id: 'compounding', name: 'Compounding', icon: '📈' },
];

export const GrowthScreen: React.FC = () => {
  const { state, level, activeTab, addSkillNode, deleteSkillNode, toggleHabit, awardXp, showToast } = useApp();

  // Systems first, all 11 Specialized Hubs Preserved (§4 Spec)
  const [selectedCategory, setSelectedCategory] = useState<GrowthCategory>(() => {
    if ((activeTab as string) === 'systems') return 'systems';
    if ((activeTab as string) === 'mindmap') return 'mindmap';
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
  const [childEmoji, setChildEmoji] = useState('🌱');
  const [childNature, setChildNature] = useState<'skill' | 'technique' | 'concept' | 'course' | 'habit'>('technique');

  // Contextual Bottom Sheet inline delete confirmation
  const [confirmDeleteSkillId, setConfirmDeleteSkillId] = useState<string | null>(null);

  const rootPillars = state.nodes.filter(n => n.p === '0');
  const activePractices = state.nodes.filter(n => n.p !== '0' && !n.isArchived);

  const isCheckedToday = (id: string) => {
    const today = DateUtils.todayStr();
    return state.ev.some(e => e.n === id && e.d === today);
  };
  const doneTodayCount = activePractices.filter(n => isCheckedToday(n.id)).length;
  const activeSystemsCount = (state.systems || []).filter(s => s.status === 'active').length;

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
    showToast(`Added sub-skill under ${selectedSkillForAction.n}`);
  };

  return (
    <div className="flex flex-col gap-4 pb-8">
      {/* 1. Primary Systems Hero Banner & Advanced Tools Toggle */}
      <div className="glass-card p-3 sm:p-4 rounded-3xl bg-[var(--surface-card)] border border-[var(--border-subtle)] shadow-[var(--shadow-card)] flex flex-col gap-3">
        <div className="flex items-center justify-between gap-2 flex-wrap">
          <div className="flex items-center gap-2.5">
            <div className="w-10 h-10 rounded-2xl bg-[var(--accent-sage-light)] text-[var(--accent-sage)] border border-[var(--accent-sage)]/30 flex items-center justify-center text-xl font-bold">
              ⚙️
            </div>
            <div>
              <h2 className="text-base sm:text-lg font-black text-[var(--text-primary)]">
                Life Systems Command
              </h2>
              <p className="text-xs text-[var(--text-muted)]">
                Repeatable methods, minimum-viable daily actions, and calm momentum.
              </p>
            </div>
          </div>

          <button
            type="button"
            onClick={() => {
              soundManager.playChime('click');
              setSelectedCategory(selectedCategory === 'systems' ? 'domains' : 'systems');
            }}
            className="min-h-[44px] px-3.5 py-2 rounded-xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] hover:border-[var(--accent-sage)] text-xs font-bold text-[var(--text-primary)] flex items-center gap-1.5 transition-all"
          >
            <span>{selectedCategory === 'systems' ? 'Explore Specialist Hubs (11)' : 'Back to Systems'}</span>
          </button>
        </div>

        {/* Secondary Hub Selector when exploring specialist tools */}
        {selectedCategory !== 'systems' && (
          <div className="pt-2 border-t border-[var(--border-subtle)] animate-fade-in">
            <div className="text-[11px] font-bold text-[var(--text-muted)] uppercase tracking-wider mb-2 px-0.5">
              Specialist Hubs & Analytics
            </div>
            <div className="grid grid-cols-2 sm:grid-cols-4 lg:grid-cols-6 gap-1.5">
              {GROWTH_CATEGORIES.filter(c => c.id !== 'systems').map(cat => {
                const isSelected = selectedCategory === cat.id;
                return (
                  <button
                    key={cat.id}
                    onClick={() => {
                      soundManager.playChime('click');
                      setSelectedCategory(cat.id);
                    }}
                    className={`py-2 px-2.5 rounded-xl text-xs font-bold flex items-center gap-2 transition-all min-h-[44px] ${
                      isSelected
                        ? 'bg-[var(--accent-sage)] dark:bg-[#2D6A4F] text-white shadow-xs'
                        : 'bg-[var(--surface-card-warm)] text-[var(--text-secondary)] hover:text-[var(--text-primary)] hover:border-[var(--accent-sage)]/40 border border-[var(--border-subtle)]'
                    }`}
                    aria-pressed={isSelected}
                  >
                    <span className="text-base shrink-0">{cat.icon}</span>
                    <span className="truncate text-[11px] font-bold">{cat.name}</span>
                  </button>
                );
              })}
            </div>
          </div>
        )}
      </div>

      {/* 2. TAB: LIFE SYSTEMS (Playbook Phase 4) */}
      {selectedCategory === 'systems' && <SystemsOverviewView />}

      {/* 3. TAB 1: DOMAINS & LIFE EQUILIBRIUM (Screen #4 in Reference) */}
      {selectedCategory === 'domains' && (
        <div className="flex flex-col gap-4">
          {/* Domains & Pillars Live Activity Summary */}
          <div className="glass-card p-4 sm:p-5 rounded-3xl bg-[var(--surface-card)] border border-[var(--border-subtle)] shadow-[var(--shadow-card)] flex flex-col sm:flex-row sm:items-center justify-between gap-3">
            <div className="flex items-center gap-3.5">
              <div className="min-w-[52px] h-12 px-2 rounded-2xl bg-[var(--accent-sage-light)] text-[var(--accent-sage)] border border-[var(--accent-sage)]/30 flex items-center justify-center text-sm font-black shrink-0 shadow-xs font-mono">
                {doneTodayCount}/{activePractices.length}
              </div>
              <div>
                <h3 className="text-base font-black text-[var(--text-primary)]">
                  Domains &amp; Practices Overview
                </h3>
                <p className="text-xs text-[var(--text-muted)]">
                  {rootPillars.length} pillars · {activeSystemsCount} active system{activeSystemsCount === 1 ? '' : 's'} · {doneTodayCount} completed today
                </p>
              </div>
            </div>

            <div className="flex items-center gap-2 self-start sm:self-auto flex-wrap">
              <span className="text-xs font-bold text-[var(--accent-amber)] px-3 py-1.5 rounded-xl bg-[var(--accent-amber-light)] border border-[var(--accent-amber)]/25 shadow-2xs">
                🔥 {state.dailyThreeStreak.cur}d streak
              </span>
              <span className="text-xs font-bold text-[var(--accent-amber)] px-3 py-1.5 rounded-xl bg-[var(--accent-amber-light)] border border-[var(--accent-amber)]/25 shadow-2xs">
                🪙 {state.coins} coins
              </span>
            </div>
          </div>

          {/* Hexagonal Radar Chart Visual */}
          <PillarBalanceRadarChart />

          {/* Interactive Skills Tree Container */}
          <div className="flex flex-col gap-3">
            <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-2 p-2.5 rounded-2xl bg-[var(--surface-card)] border border-[var(--border-subtle)] shadow-xs">
              <span className="text-xs font-bold text-[var(--text-muted)] uppercase tracking-wider pl-1">
                Pillars & Skill Tree Breakdown
              </span>

              <div className="flex items-center gap-2 flex-wrap">
                <div className="flex items-center rounded-xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] p-0.5 flex-wrap">
                  <button
                    type="button"
                    onClick={() => {
                      soundManager.playChime('click');
                      setSkillsViewMode('all');
                    }}
                    className={`min-h-[44px] py-1.5 px-3 rounded-lg text-xs font-bold flex items-center gap-1.5 transition-all ${
                      skillsViewMode === 'all'
                        ? 'bg-[var(--accent-sage)] dark:bg-[#2D6A4F] text-white shadow-xs'
                        : 'text-[var(--text-secondary)] hover:text-[var(--text-primary)]'
                    }`}
                  >
                    <Layers className="w-3.5 h-3.5" />
                    <span>All Pillars</span>
                  </button>
                  <button
                    type="button"
                    onClick={() => {
                      soundManager.playChime('click');
                      setSkillsViewMode('outline');
                    }}
                    className={`min-h-[44px] py-1.5 px-3 rounded-lg text-xs font-bold flex items-center gap-1.5 transition-all ${
                      skillsViewMode === 'outline'
                        ? 'bg-[var(--accent-sage)] dark:bg-[#2D6A4F] text-white shadow-xs'
                        : 'text-[var(--text-secondary)] hover:text-[var(--text-primary)]'
                    }`}
                  >
                    <List className="w-3.5 h-3.5" />
                    <span>Outline</span>
                  </button>
                  <button
                    type="button"
                    onClick={() => {
                      soundManager.playChime('click');
                      setSkillsViewMode('mindmap');
                    }}
                    className={`min-h-[44px] py-1.5 px-3 rounded-lg text-xs font-bold flex items-center gap-1.5 transition-all ${
                      skillsViewMode === 'mindmap'
                        ? 'bg-[var(--accent-sage)] dark:bg-[#2D6A4F] text-white shadow-xs'
                        : 'text-[var(--text-secondary)] hover:text-[var(--text-primary)]'
                    }`}
                  >
                    <Network className="w-3.5 h-3.5" />
                    <span>Mind Map</span>
                  </button>
                </div>

                {/* Quick Pillar Creation Launcher */}
                <button
                  type="button"
                  onClick={() => {
                    soundManager.playChime('click');
                    setPillarToEdit(null);
                    setIsPillarModalOpen(true);
                  }}
                  className="min-h-[44px] py-1.5 px-3 rounded-xl bg-[var(--accent-amber)] hover:opacity-95 text-xs font-bold text-white shadow-xs flex items-center gap-1 transition-all"
                  title="Create Custom Pillar"
                >
                  <Plus className="w-3.5 h-3.5" />
                  <span className="hidden sm:inline">Pillar</span>
                </button>
              </div>
            </div>

            {/* 1. ALL PILLARS OVERVIEW VIEW */}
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

            {/* 2. OUTLINE TREE VIEW */}
            {skillsViewMode === 'outline' && (
              <div className="flex flex-col gap-3">
                {rootPillars.map(pillar => {
                  const subNodes = state.nodes.filter(n => n.p === pillar.id);
                  return (
                    <div
                      key={pillar.id}
                      className="p-3.5 rounded-3xl bg-[var(--surface-card)] border border-[var(--border-subtle)] shadow-xs"
                    >
                      <div className="flex items-center justify-between pb-2 mb-2 border-b border-[var(--border-subtle)]">
                        <div className="flex items-center gap-2 min-w-0">
                          <span className="text-xl">{pillar.e}</span>
                          <h3 className="text-sm font-black text-[var(--text-primary)] break-words leading-tight">
                            {pillar.n}
                          </h3>
                          {pillar.isCustom && (
                            <span className="text-[9px] px-1.5 py-0.2 rounded-md bg-[var(--accent-amber-light)] text-[var(--accent-amber)] font-bold">
                              Custom
                            </span>
                          )}
                          <span className="text-[10px] px-2 py-0.5 rounded-full bg-[var(--surface-card-warm)] text-[var(--text-muted)] font-mono">
                            {subNodes.length} items
                          </span>
                        </div>

                        <div className="flex items-center gap-1.5">
                          <button
                            onClick={() => {
                              setPillarToEdit(pillar);
                              setIsPillarModalOpen(true);
                            }}
                            className="p-1.5 rounded-xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] text-[var(--text-secondary)] hover:text-[var(--text-primary)]"
                            title="Edit Pillar"
                          >
                            <Edit2 className="w-3.5 h-3.5" />
                          </button>

                          <button
                            onClick={() => {
                              setSkillToEdit(null);
                              setDefaultParentForSkill(pillar.id);
                              setIsSkillModalOpen(true);
                            }}
                            className="py-1 px-2.5 rounded-xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] hover:border-[var(--accent-sage)] text-[11px] font-bold text-[var(--text-primary)] flex items-center gap-1"
                          >
                            <Plus className="w-3 h-3 text-[var(--accent-sage)]" />
                            <span>Add</span>
                          </button>
                        </div>
                      </div>

                      <div className="flex flex-col gap-2 pl-2">
                        {subNodes.map(node => (
                          <div
                            key={node.id}
                            className="flex items-center justify-between p-2 rounded-xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)]"
                          >
                            <div className="flex items-center gap-2">
                              <span>{node.e}</span>
                              <span className="text-xs font-bold text-[var(--text-primary)]">{node.n}</span>
                              <span className="text-[9px] px-1.5 py-0.2 rounded bg-[var(--surface-card)] text-[var(--text-muted)]">
                                {node.nature}
                              </span>
                            </div>
                            <button
                              onClick={() => {
                                setSkillToEdit(node);
                                setIsSkillModalOpen(true);
                              }}
                              className="p-1 text-[var(--text-muted)] hover:text-[var(--text-primary)]"
                            >
                              <Edit2 className="w-3 h-3" />
                            </button>
                          </div>
                        ))}
                      </div>
                    </div>
                  );
                })}
              </div>
            )}

            {/* 3. MIND MAP VIEW */}
            {skillsViewMode === 'mindmap' && (
              <div className="p-3 sm:p-4 rounded-3xl bg-[var(--surface-card)] border border-[var(--border-subtle)] shadow-xs">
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

      {/* THINGS I LEARNED KNOWLEDGE ARCHIVE & ACTIVE RECALL */}
      {selectedCategory === 'things_learned' && <ThingsILearnedView />}

      {/* 2. MIND MAP DIRECT CATEGORY */}
      {selectedCategory === 'mindmap' && (
        <div className="p-4 rounded-3xl bg-[var(--surface-card)] border border-[var(--border-subtle)] shadow-xs">
          <GlobalMindMapTree
            onOpenAddSkill={(pillarId) => {
              setDefaultParentForSkill(pillarId);
              setIsSkillModalOpen(true);
            }}
          />
        </div>
      )}

      {/* 3. LEARNING ROADMAP */}
      {selectedCategory === 'roadmap' && <FutureLearningView />}

      {/* 4. WORKOUT & CALISTHENICS */}
      {selectedCategory === 'body' && <WorkoutHubView />}

      {/* 5. TRANSFORMATION STUDIO */}
      {selectedCategory === 'studio' && <TransformationStudioView />}

      {/* 6. PROGRESSION LAB */}
      {selectedCategory === 'lab' && <ProgressionLabView />}

      {/* 7. FEYNMAN SPACED RECALL */}
      {selectedCategory === 'recall' && <LearnScreen />}

      {/* 8. CURATED LIBRARY */}
      {selectedCategory === 'library' && (
        <div className="flex flex-col gap-3">
          <div className="flex items-center gap-2 p-2 rounded-2xl bg-[var(--surface-card)] border border-[var(--border-subtle)]">
            <button
              onClick={() => setLibraryFilter('all')}
              className={`px-3 py-1.5 rounded-xl text-xs font-bold ${
                libraryFilter === 'all' ? 'bg-[var(--accent-sage)] text-white' : 'text-[var(--text-secondary)]'
              }`}
            >
              All Curations
            </button>
            <button
              onClick={() => setLibraryFilter('books')}
              className={`px-3 py-1.5 rounded-xl text-xs font-bold ${
                libraryFilter === 'books' ? 'bg-[var(--accent-sage)] text-white' : 'text-[var(--text-secondary)]'
              }`}
            >
              📖 Books
            </button>
            <button
              onClick={() => setLibraryFilter('videos')}
              className={`px-3 py-1.5 rounded-xl text-xs font-bold ${
                libraryFilter === 'videos' ? 'bg-[var(--accent-sage)] text-white' : 'text-[var(--text-secondary)]'
              }`}
            >
              🎬 Videos
            </button>
          </div>
          {libraryFilter !== 'videos' && <BookLibraryScreen />}
          {libraryFilter !== 'books' && <VideoLibraryScreen />}
        </div>
      )}

      {/* 9. EXPLORATIONS & BUCKET LIST */}
      {selectedCategory === 'exploration' && <ExplorationHubView />}

      {/* 10. COMPOUNDING GOALS */}
      {selectedCategory === 'compounding' && <LongTermCompoundingGoalsView />}

      {/* CONTEXTUAL ACTION BOTTOM SHEET FOR SKILLS */}
      {selectedSkillForAction && (
        <div className="fixed inset-0 z-50 flex items-end sm:items-center justify-center bg-black/60 backdrop-blur-xs">
          <div
            className="absolute inset-0"
            onClick={() => {
              setSelectedSkillForAction(null);
              setConfirmDeleteSkillId(null);
            }}
          />
          <div className="relative z-10 w-full max-w-md rounded-t-3xl sm:rounded-3xl bg-[var(--surface-card)] border border-[var(--border-subtle)] p-5 shadow-2xl flex flex-col gap-3">
            <div className="flex items-center justify-between pb-2 border-b border-[var(--border-subtle)]">
              <div className="flex items-center gap-2">
                <span className="text-xl">{selectedSkillForAction.e}</span>
                <div>
                  <h3 className="text-sm font-black text-[var(--text-primary)]">
                    {selectedSkillForAction.n}
                  </h3>
                  <span className="text-[10px] text-[var(--text-muted)] uppercase font-bold">
                    {selectedSkillForAction.nature} • {selectedSkillForAction.importance}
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
                className="min-w-[44px] min-h-[44px] rounded-full bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] text-[var(--text-muted)] hover:text-[var(--text-primary)] flex items-center justify-center"
              >
                <X className="w-4 h-4" />
              </button>
            </div>

            {/* Actions list */}
            <div className="flex flex-col gap-2 mt-1">
              {/* Action 1: Add Child Sub-skill */}
              <button
                type="button"
                onClick={() => setIsAddChildOpen(true)}
                className="min-h-[44px] flex items-center gap-3 p-3 rounded-2xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] hover:border-[var(--accent-sage)] text-left transition-all"
              >
                <Plus className="w-4 h-4 text-[var(--accent-sage)] shrink-0" />
                <div>
                  <div className="text-xs font-bold text-[var(--text-primary)]">Add Sub-Skill</div>
                  <div className="text-[11px] text-[var(--text-muted)]">Nest a new technique or micro-habit underneath</div>
                </div>
              </button>

              {/* Action 2: Check-in / Toggle */}
              <button
                type="button"
                onClick={() => {
                  soundManager.playChime('success');
                  toggleHabit(selectedSkillForAction.id);
                  setSelectedSkillForAction(null);
                }}
                className="min-h-[44px] flex items-center gap-3 p-3 rounded-2xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] hover:border-[var(--accent-sage)] text-left transition-all"
              >
                <Check className="w-4 h-4 text-[var(--accent-amber)] shrink-0" />
                <div>
                  <div className="text-xs font-bold text-[var(--text-primary)]">Check In Today</div>
                  <div className="text-[11px] text-[var(--text-muted)]">Log practice repetition for today</div>
                </div>
              </button>

              {/* Action 3: Edit Skill */}
              <button
                type="button"
                onClick={() => {
                  setSkillToEdit(selectedSkillForAction);
                  setIsSkillModalOpen(true);
                  setSelectedSkillForAction(null);
                }}
                className="min-h-[44px] flex items-center gap-3 p-3 rounded-2xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] hover:border-[var(--accent-sage)] text-left transition-all"
              >
                <Edit2 className="w-4 h-4 text-[var(--text-secondary)] shrink-0" />
                <div>
                  <div className="text-xs font-bold text-[var(--text-primary)]">Edit Skill Details</div>
                  <div className="text-[11px] text-[var(--text-muted)]">Rename, change nature, routine window, anchor cue &amp; notes</div>
                </div>
              </button>

              {/* Action 4: Delete Skill with Inline Confirmation (No window.confirm) */}
              {selectedSkillForAction.p !== '0' && (
                confirmDeleteSkillId === selectedSkillForAction.id ? (
                  <div className="p-3 rounded-2xl bg-rose-500/10 border border-rose-500/35 flex flex-col gap-2">
                    <div className="text-xs font-bold text-rose-600 dark:text-rose-300">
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
                        className="min-h-[44px] flex-1 px-3 rounded-xl bg-rose-600 hover:bg-rose-700 text-white text-xs font-bold"
                      >
                        Confirm delete
                      </button>
                      <button
                        type="button"
                        onClick={() => setConfirmDeleteSkillId(null)}
                        className="min-h-[44px] px-3 rounded-xl bg-[var(--surface-card)] border border-[var(--border-subtle)] text-xs font-bold text-[var(--text-primary)]"
                      >
                        Cancel
                      </button>
                    </div>
                  </div>
                ) : (
                  <button
                    type="button"
                    onClick={() => setConfirmDeleteSkillId(selectedSkillForAction.id)}
                    className="min-h-[44px] flex items-center gap-3 p-3 rounded-2xl bg-rose-500/10 border border-rose-500/30 hover:border-rose-500 text-left transition-all"
                  >
                    <Trash2 className="w-4 h-4 text-rose-500 shrink-0" />
                    <div>
                      <div className="text-xs font-bold text-rose-600 dark:text-rose-400">Delete Skill</div>
                      <div className="text-[11px] text-rose-600/80 dark:text-rose-300/80">Remove from skill tree</div>
                    </div>
                  </button>
                )
              )}
            </div>

            {/* Nested Add Sub-skill form if open */}
            {isAddChildOpen && (
              <div className="mt-2 p-3 rounded-2xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] flex flex-col gap-2">
                <div className="text-xs font-bold text-[var(--text-primary)]">
                  Add Child to {selectedSkillForAction.n}
                </div>
                <div className="flex gap-2">
                  <input
                    type="text"
                    value={childEmoji}
                    onChange={e => setChildEmoji(e.target.value)}
                    aria-label="Sub-skill icon"
                    className="w-12 min-h-[44px] text-center p-2 rounded-xl bg-[var(--surface-card)] border border-[var(--border-subtle)] text-xs text-[var(--text-primary)]"
                  />
                  <input
                    type="text"
                    value={childName}
                    onChange={e => setChildName(e.target.value)}
                    placeholder="Sub-skill name..."
                    aria-label="Sub-skill name"
                    className="flex-1 min-h-[44px] p-2 rounded-xl bg-[var(--surface-card)] border border-[var(--border-subtle)] text-xs text-[var(--text-primary)] focus:outline-none focus:border-[var(--accent-sage)]"
                  />
                </div>
                <div className="flex justify-end gap-2 mt-1">
                  <button
                    type="button"
                    onClick={() => setIsAddChildOpen(false)}
                    className="min-h-[44px] py-1 px-3 rounded-lg text-xs font-bold text-[var(--text-muted)]"
                  >
                    Cancel
                  </button>
                  <button
                    type="button"
                    onClick={handleAddChildSkill}
                    className="min-h-[44px] py-1 px-4 rounded-lg bg-[var(--accent-sage)] dark:bg-[#2D6A4F] text-white text-xs font-bold"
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
