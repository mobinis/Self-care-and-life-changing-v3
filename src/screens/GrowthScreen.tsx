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

export const GrowthScreen: React.FC = () => {
  const { state, level, activeTab, addSkillNode, deleteSkillNode, toggleHabit, awardXp, showToast } = useApp();

  // Primary 3-Tab Architecture matching Reference: Domains | Roadmap | Practice & Labs
  const [primaryTab, setPrimaryTab] = useState<'domains' | 'roadmap' | 'practice'>(() => {
    if ((activeTab as string) === 'roadmap') return 'roadmap';
    if (activeTab === 'studio' || activeTab === 'body' || activeTab === 'workout' || activeTab === 'learn' || activeTab === 'books' || activeTab === 'videos') {
      return 'practice';
    }
    return 'domains';
  });

  const [practiceSection, setPracticeSection] = useState<'body' | 'studio' | 'lab' | 'recall' | 'library' | 'exploration' | 'compounding'>(() => {
    if (activeTab === 'studio') return 'studio';
    if (activeTab === 'learn') return 'recall';
    if (activeTab === 'books' || activeTab === 'videos') return 'library';
    return 'body';
  });

  useEffect(() => {
    if ((activeTab as string) === 'roadmap') {
      setPrimaryTab('roadmap');
    } else if (activeTab === 'studio') {
      setPrimaryTab('practice');
      setPracticeSection('studio');
    } else if (activeTab === 'body' || activeTab === 'workout') {
      setPrimaryTab('practice');
      setPracticeSection('body');
    } else if (activeTab === 'learn') {
      setPrimaryTab('practice');
      setPracticeSection('recall');
    } else if (activeTab === 'books' || activeTab === 'videos') {
      setPrimaryTab('practice');
      setPracticeSection('library');
    } else if (activeTab === 'skills' || activeTab === 'growth') {
      setPrimaryTab('domains');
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

  // Mind map zoom/selection
  const [selectedPillarId, setSelectedPillarId] = useState<string>('learn');

  const rootPillars = state.nodes.filter(n => n.p === '0');

  const isCheckedToday = (id: string) => {
    const today = new Date().toISOString().split('T')[0];
    return state.ev.some(e => e.n === id && e.d === today);
  };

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
      {/* 1. Growth Hub Header Navigation (3 Primary Tabs) */}
      <div className="flex flex-col gap-3.5 p-4 sm:p-5 rounded-3xl bg-[var(--surface-card)] border border-[var(--border-subtle)] shadow-[var(--shadow-card)]">
        <div className="flex items-center justify-between">
          <div className="flex items-center gap-2.5">
            <div className="w-10 h-10 rounded-2xl bg-[var(--accent-sage-light)] border border-[var(--accent-sage)]/25 text-[var(--accent-sage)] flex items-center justify-center text-lg shrink-0 shadow-xs">
              🌱
            </div>
            <div>
              <h1 className="text-lg font-black tracking-tight text-[var(--text-primary)]">
                Growth & Learning Hub
              </h1>
              <p className="text-[11px] font-medium text-[var(--text-muted)]">
                Life equilibrium, personal roadmaps & calibrated practice
              </p>
            </div>
          </div>
        </div>

        {/* Primary 3-Tab Segmented Control matching Reference */}
        <div className="grid grid-cols-3 gap-1.5 p-1 rounded-2xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)]">
          <button
            onClick={() => {
              soundManager.playChime('click');
              setPrimaryTab('domains');
            }}
            className={`py-2 px-2 sm:px-3 min-h-[38px] rounded-xl text-xs font-black flex items-center justify-center gap-1.5 transition-all ${
              primaryTab === 'domains'
                ? 'bg-[var(--accent-sage)] text-white shadow-xs'
                : 'text-[var(--text-secondary)] hover:text-[var(--text-primary)]'
            }`}
          >
            <span>🌐</span>
            <span className="truncate">Domains</span>
          </button>

          <button
            onClick={() => {
              soundManager.playChime('click');
              setPrimaryTab('roadmap');
            }}
            className={`py-2 px-2 sm:px-3 min-h-[38px] rounded-xl text-xs font-black flex items-center justify-center gap-1.5 transition-all ${
              primaryTab === 'roadmap'
                ? 'bg-[var(--accent-sage)] text-white shadow-xs'
                : 'text-[var(--text-secondary)] hover:text-[var(--text-primary)]'
            }`}
          >
            <span>🧭</span>
            <span className="truncate">Roadmap</span>
          </button>

          <button
            onClick={() => {
              soundManager.playChime('click');
              setPrimaryTab('practice');
            }}
            className={`py-2 px-2 sm:px-3 min-h-[38px] rounded-xl text-xs font-black flex items-center justify-center gap-1.5 transition-all ${
              primaryTab === 'practice'
                ? 'bg-[var(--accent-sage)] text-white shadow-xs'
                : 'text-[var(--text-secondary)] hover:text-[var(--text-primary)]'
            }`}
          >
            <span>⚡</span>
            <span className="truncate">Practice & Lab</span>
          </button>
        </div>

        {/* Secondary Sub-Navigation when inside Practice & Labs */}
        {primaryTab === 'practice' && (
          <div className="flex items-center gap-1.5 pt-2 border-t border-[var(--border-subtle)] overflow-x-auto scrollbar-none">
            <button
              onClick={() => {
                soundManager.playChime('click');
                setPracticeSection('body');
              }}
              className={`py-1.5 px-3 rounded-xl text-xs font-bold shrink-0 transition-all ${
                practiceSection === 'body'
                  ? 'bg-[var(--accent-amber)] text-white shadow-2xs'
                  : 'bg-[var(--surface-card-warm)] text-[var(--text-secondary)] hover:text-[var(--text-primary)] border border-[var(--border-subtle)]'
              }`}
            >
              💪 Body & Calisthenics
            </button>

            <button
              onClick={() => {
                soundManager.playChime('click');
                setPracticeSection('studio');
              }}
              className={`py-1.5 px-3 rounded-xl text-xs font-bold shrink-0 transition-all ${
                practiceSection === 'studio'
                  ? 'bg-[var(--accent-amber)] text-white shadow-2xs'
                  : 'bg-[var(--surface-card-warm)] text-[var(--text-secondary)] hover:text-[var(--text-primary)] border border-[var(--border-subtle)]'
              }`}
            >
              ✨ Transformation Studio
            </button>

            <button
              onClick={() => {
                soundManager.playChime('click');
                setPracticeSection('lab');
              }}
              className={`py-1.5 px-3 rounded-xl text-xs font-bold shrink-0 transition-all ${
                practiceSection === 'lab'
                  ? 'bg-[var(--accent-amber)] text-white shadow-2xs'
                  : 'bg-[var(--surface-card-warm)] text-[var(--text-secondary)] hover:text-[var(--text-primary)] border border-[var(--border-subtle)]'
              }`}
            >
              🎯 Progression Lab
            </button>

            <button
              onClick={() => {
                soundManager.playChime('click');
                setPracticeSection('recall');
              }}
              className={`py-1.5 px-3 rounded-xl text-xs font-bold shrink-0 transition-all ${
                practiceSection === 'recall'
                  ? 'bg-[var(--accent-amber)] text-white shadow-2xs'
                  : 'bg-[var(--surface-card-warm)] text-[var(--text-secondary)] hover:text-[var(--text-primary)] border border-[var(--border-subtle)]'
              }`}
            >
              🧠 Feynman Recall
            </button>

            <button
              onClick={() => {
                soundManager.playChime('click');
                setPracticeSection('library');
              }}
              className={`py-1.5 px-3 rounded-xl text-xs font-bold shrink-0 transition-all ${
                practiceSection === 'library'
                  ? 'bg-[var(--accent-amber)] text-white shadow-2xs'
                  : 'bg-[var(--surface-card-warm)] text-[var(--text-secondary)] hover:text-[var(--text-primary)] border border-[var(--border-subtle)]'
              }`}
            >
              📚 Library
            </button>

            <button
              onClick={() => {
                soundManager.playChime('click');
                setPracticeSection('exploration');
              }}
              className={`py-1.5 px-3 rounded-xl text-xs font-bold shrink-0 transition-all ${
                practiceSection === 'exploration'
                  ? 'bg-[var(--accent-amber)] text-white shadow-2xs'
                  : 'bg-[var(--surface-card-warm)] text-[var(--text-secondary)] hover:text-[var(--text-primary)] border border-[var(--border-subtle)]'
              }`}
            >
              💡 Exploration
            </button>

            <button
              onClick={() => {
                soundManager.playChime('click');
                setPracticeSection('compounding');
              }}
              className={`py-1.5 px-3 rounded-xl text-xs font-bold shrink-0 transition-all ${
                practiceSection === 'compounding'
                  ? 'bg-[var(--accent-amber)] text-white shadow-2xs'
                  : 'bg-[var(--surface-card-warm)] text-[var(--text-secondary)] hover:text-[var(--text-primary)] border border-[var(--border-subtle)]'
              }`}
            >
              📈 Compounding
            </button>
          </div>
        )}
      </div>

      {/* 2. TAB 1: DOMAINS & LIFE EQUILIBRIUM (Screen #4 in Reference) */}
      {primaryTab === 'domains' && (
        <div className="flex flex-col gap-4">
          {/* Overall Growth Score Card matching Screen #4 */}
          <div className="p-4 sm:p-5 rounded-3xl bg-gradient-to-r from-[var(--surface-card-warm)] via-[var(--surface-card)] to-[var(--surface-card-warm)] border border-[var(--border-subtle)] shadow-[var(--shadow-card)] flex flex-col sm:flex-row sm:items-center justify-between gap-3">
            <div className="flex items-center gap-3.5">
              <div className="w-12 h-12 rounded-2xl bg-[var(--accent-sage-light)] text-[var(--accent-sage)] border border-[var(--accent-sage)]/30 flex items-center justify-center text-xl font-black shrink-0 shadow-xs">
                78%
              </div>
              <div>
                <div className="flex items-center gap-2">
                  <h3 className="text-base font-black text-[var(--text-primary)]">
                    Overall Growth Equilibrium
                  </h3>
                  <span className="text-[10px] px-2 py-0.5 rounded-full bg-[var(--accent-sage-light)] text-[var(--accent-sage)] font-bold">
                    Balanced
                  </span>
                </div>
                <p className="text-xs text-[var(--text-muted)]">
                  Balanced momentum across mind, body & craft • Level {level} Sanctuary
                </p>
              </div>
            </div>

            <div className="flex items-center gap-2 self-start sm:self-auto">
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

              <div className="flex items-center gap-2">
                <div className="flex items-center rounded-xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] p-0.5">
                  <button
                    onClick={() => {
                      soundManager.playChime('click');
                      setSkillsViewMode('all');
                    }}
                    className={`py-1 px-3 rounded-lg text-xs font-bold flex items-center gap-1.5 transition-all ${
                      skillsViewMode === 'all'
                        ? 'bg-[var(--accent-sage)] text-white shadow-xs'
                        : 'text-[var(--text-secondary)] hover:text-[var(--text-primary)]'
                    }`}
                  >
                    <Layers className="w-3.5 h-3.5" />
                    <span>All Pillars</span>
                  </button>
                  <button
                    onClick={() => {
                      soundManager.playChime('click');
                      setSkillsViewMode('outline');
                    }}
                    className={`py-1 px-3 rounded-lg text-xs font-bold flex items-center gap-1.5 transition-all ${
                      skillsViewMode === 'outline'
                        ? 'bg-[var(--accent-sage)] text-white shadow-xs'
                        : 'text-[var(--text-secondary)] hover:text-[var(--text-primary)]'
                    }`}
                  >
                    <List className="w-3.5 h-3.5" />
                    <span>Outline</span>
                  </button>
                  <button
                    onClick={() => {
                      soundManager.playChime('click');
                      setSkillsViewMode('mindmap');
                    }}
                    className={`py-1 px-3 rounded-lg text-xs font-bold flex items-center gap-1.5 transition-all ${
                      skillsViewMode === 'mindmap'
                        ? 'bg-[var(--accent-sage)] text-white shadow-xs'
                        : 'text-[var(--text-secondary)] hover:text-[var(--text-primary)]'
                    }`}
                  >
                    <Network className="w-3.5 h-3.5" />
                    <span>Mind Map</span>
                  </button>
                </div>

                {/* Quick Pillar Creation Launcher */}
                <button
                  onClick={() => {
                    soundManager.playChime('click');
                    setPillarToEdit(null);
                    setIsPillarModalOpen(true);
                  }}
                  className="py-1 px-2.5 rounded-xl bg-[var(--accent-amber)] hover:opacity-95 text-xs font-bold text-white shadow-xs flex items-center gap-1 transition-all"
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
                          <h3 className="text-sm font-black text-[var(--text-primary)] truncate">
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
              <div className="p-4 rounded-3xl bg-[var(--surface-card)] border border-[var(--border-subtle)] shadow-xs">
                <div className="flex items-center gap-2 mb-3">
                  <span className="text-xs font-bold text-[var(--text-muted)]">Select Pillar:</span>
                  <div className="flex items-center gap-1 flex-wrap">
                    {rootPillars.map(p => (
                      <button
                        key={p.id}
                        onClick={() => setSelectedPillarId(p.id)}
                        className={`px-2.5 py-1 rounded-xl text-xs font-bold transition-all ${
                          selectedPillarId === p.id
                            ? 'bg-[var(--accent-sage)] text-white'
                            : 'bg-[var(--surface-card-warm)] text-[var(--text-secondary)] border border-[var(--border-subtle)]'
                        }`}
                      >
                        {p.e} {p.n}
                      </button>
                    ))}
                  </div>
                </div>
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

      {/* 3. TAB 2: LEARNING ROADMAP (Screen #3 in Reference) */}
      {primaryTab === 'roadmap' && <FutureLearningView />}

      {/* 4. TAB 3: PRACTICE & LABS */}
      {primaryTab === 'practice' && (
        <div className="flex flex-col gap-4">
          {practiceSection === 'body' && <WorkoutHubView />}
          {practiceSection === 'studio' && <TransformationStudioView />}
          {practiceSection === 'lab' && <ProgressionLabView />}
          {practiceSection === 'recall' && <LearnScreen />}
          {practiceSection === 'library' && (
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
          {practiceSection === 'exploration' && <ExplorationHubView />}
          {practiceSection === 'compounding' && <LongTermCompoundingGoalsView />}
        </div>
      )}

      {/* CONTEXTUAL ACTION BOTTOM SHEET FOR SKILLS */}
      {selectedSkillForAction && (
        <div className="fixed inset-0 z-50 flex items-end justify-center bg-black/60 backdrop-blur-xs">
          <div className="absolute inset-0" onClick={() => setSelectedSkillForAction(null)} />
          <div className="relative z-10 w-full max-w-md rounded-t-3xl bg-[var(--surface-card)] border-t border-[var(--border-subtle)] p-5 shadow-2xl flex flex-col gap-3">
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
                onClick={() => setSelectedSkillForAction(null)}
                className="w-8 h-8 rounded-full bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] text-[var(--text-muted)] hover:text-[var(--text-primary)] flex items-center justify-center"
              >
                <X className="w-4 h-4" />
              </button>
            </div>

            {/* Actions list */}
            <div className="flex flex-col gap-2 mt-1">
              {/* Action 1: Add Child Sub-skill */}
              <button
                onClick={() => setIsAddChildOpen(true)}
                className="flex items-center gap-3 p-3 rounded-2xl bg-[#242D29] border border-[#384A41] hover:border-[#3D7D62] text-left transition-all light:bg-[#F7F6F2] light:border-[#E5E3DA]"
              >
                <Plus className="w-4 h-4 text-[#3D7D62]" />
                <div>
                  <div className="text-xs font-bold text-[#F4F7F4] light:text-[#1C221E]">Add Sub-Skill</div>
                  <div className="text-[10px] text-[#859A90] light:text-[#5C655E]">Nest a new technique or micro-habit underneath</div>
                </div>
              </button>

              {/* Action 2: Check-in / Toggle */}
              <button
                onClick={() => {
                  soundManager.playChime('success');
                  toggleHabit(selectedSkillForAction.id);
                  setSelectedSkillForAction(null);
                }}
                className="flex items-center gap-3 p-3 rounded-2xl bg-[#242D29] border border-[#384A41] hover:border-[#3D7D62] text-left transition-all light:bg-[#F7F6F2] light:border-[#E5E3DA]"
              >
                <Check className="w-4 h-4 text-[#E5A93C]" />
                <div>
                  <div className="text-xs font-bold text-[#F4F7F4] light:text-[#1C221E]">Check In Today (+15 XP)</div>
                  <div className="text-[10px] text-[#859A90] light:text-[#5C655E]">Log habit repetition for today</div>
                </div>
              </button>

              {/* Action 3: Edit Skill */}
              <button
                onClick={() => {
                  setSkillToEdit(selectedSkillForAction);
                  setIsSkillModalOpen(true);
                  setSelectedSkillForAction(null);
                }}
                className="flex items-center gap-3 p-3 rounded-2xl bg-[#242D29] border border-[#384A41] hover:border-[#3D7D62] text-left transition-all light:bg-[#F7F6F2] light:border-[#E5E3DA]"
              >
                <Edit2 className="w-4 h-4 text-[#859A90]" />
                <div>
                  <div className="text-xs font-bold text-[#F4F7F4] light:text-[#1C221E]">Edit Skill Details</div>
                  <div className="text-[10px] text-[#859A90] light:text-[#5C655E]">Rename, change nature, routine window, anchor cue & notes</div>
                </div>
              </button>

              {/* Action 4: Delete Skill */}
              {selectedSkillForAction.p !== '0' && (
                <button
                  onClick={() => {
                    if (confirm(`Remove skill "${selectedSkillForAction.n}"?`)) {
                      deleteSkillNode(selectedSkillForAction.id);
                      setSelectedSkillForAction(null);
                    }
                  }}
                  className="flex items-center gap-3 p-3 rounded-2xl bg-red-950/30 border border-red-800/40 hover:border-red-600 text-left transition-all"
                >
                  <Trash2 className="w-4 h-4 text-red-400" />
                  <div>
                    <div className="text-xs font-bold text-red-400">Delete Skill</div>
                    <div className="text-[10px] text-red-300/70">Remove from skill tree</div>
                  </div>
                </button>
              )}
            </div>

            {/* Nested Add Sub-skill form if open */}
            {isAddChildOpen && (
              <div className="mt-2 p-3 rounded-2xl bg-[#121413] border border-[#384A41] flex flex-col gap-2 light:bg-[#FAF9F5] light:border-[#E5E3DA]">
                <div className="text-xs font-bold text-[#F4F7F4] light:text-[#1C221E]">
                  Add Child to {selectedSkillForAction.n}
                </div>
                <div className="flex gap-2">
                  <input
                    type="text"
                    value={childEmoji}
                    onChange={e => setChildEmoji(e.target.value)}
                    className="w-12 text-center p-2 rounded-xl bg-[#1B211E] border border-[#384A41] text-xs light:bg-white"
                  />
                  <input
                    type="text"
                    value={childName}
                    onChange={e => setChildName(e.target.value)}
                    placeholder="Sub-skill name..."
                    className="flex-1 p-2 rounded-xl bg-[#1B211E] border border-[#384A41] text-xs text-[#F4F7F4] focus:outline-none focus:border-[#3D7D62] light:bg-white light:border-[#E5E3DA] light:text-[#1C221E]"
                  />
                </div>
                <div className="flex justify-end gap-2 mt-1">
                  <button
                    onClick={() => setIsAddChildOpen(false)}
                    className="py-1 px-3 rounded-lg text-xs font-bold text-[#859A90]"
                  >
                    Cancel
                  </button>
                  <button
                    onClick={handleAddChildSkill}
                    className="py-1 px-4 rounded-lg bg-[#3D7D62] text-white text-xs font-bold"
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
