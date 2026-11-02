import React, { useState, useMemo, useRef } from 'react';
import { useApp } from '../../context/AppContext';
import { NodeItem } from '../../types';
import {
  ZoomIn,
  ZoomOut,
  RotateCcw,
  Sparkles,
  Target,
  Clock,
  Heart,
  Plus,
  Sliders,
  AlertCircle,
  Calendar,
  X,
  Edit3,
  Check,
  ChevronRight,
  Flame,
  Info
} from 'lucide-react';
import { soundManager } from '../../utils/soundHaptics';

export const GlobalMindMapTree: React.FC<{
  onOpenAddSkill?: (pillarId: string) => void;
}> = ({ onOpenAddSkill }) => {
  const { state, setState, showToast } = useApp();

  const [zoomLevel, setZoomLevel] = useState(1);
  const [searchQuery, setSearchQuery] = useState('');
  const [selectedPillarFilter, setSelectedPillarFilter] = useState<string>('all');
  const [editingNode, setEditingNode] = useState<NodeItem | null>(null);

  // Motivation & Details Drawer Modal
  const [isMotivationModalOpen, setIsMotivationModalOpen] = useState(false);
  const [whyLearnText, setWhyLearnText] = useState('');
  const [lifeBenefitsText, setLifeBenefitsText] = useState('');
  const [deadlineText, setDeadlineText] = useState('');
  const [customEmoji, setCustomEmoji] = useState('🌱');
  const [sliderLevel, setSliderLevel] = useState<number>(5);

  const rootPillars = useMemo(() => {
    return state.nodes
      .filter(n => n.p === '0' && !n.isArchived)
      .sort((a, b) => {
        if (a.id === 'unassigned') return 1;
        if (b.id === 'unassigned') return -1;
        return (a.order ?? 0) - (b.order ?? 0);
      });
  }, [state.nodes]);

  // Pillar theme styling
  const pillarColors: Record<string, { bg: string; border: string; text: string; glow: string }> = {
    learn: { bg: '#1E293B', border: '#3B82F6', text: '#60A5FA', glow: 'rgba(59, 130, 246, 0.3)' },
    build: { bg: '#292218', border: '#E5A93C', text: '#FBBF24', glow: 'rgba(229, 169, 60, 0.3)' },
    body: { bg: '#1A2922', border: '#3D7D62', text: '#34D399', glow: 'rgba(61, 125, 98, 0.3)' },
    mind: { bg: '#261F35', border: '#8B5CF6', text: '#A78BFA', glow: 'rgba(139, 92, 246, 0.3)' },
    care: { bg: '#182C29', border: '#14B8A6', text: '#2DD4BF', glow: 'rgba(20, 184, 166, 0.3)' },
    faith: { bg: '#2C2518', border: '#F59E0B', text: '#FCD34D', glow: 'rgba(245, 158, 11, 0.3)' }
  };

  // Handle Level Slider drag
  const handleSliderChange = (nodeId: string, newLevel: number) => {
    setState(prev => ({
      ...prev,
      nodes: prev.nodes.map(n =>
        n.id === nodeId ? { ...n, masteryLevel: newLevel } : n
      )
    }));
    soundManager.playChime('click');
  };

  // Open Motivation Drawer
  const handleOpenMotivationModal = (node: NodeItem) => {
    setEditingNode(node);
    setWhyLearnText(node.whyLearn || '');
    setLifeBenefitsText(node.lifeBenefits || '');
    setDeadlineText(node.targetDeadline || '');
    setCustomEmoji(node.e || '🌱');
    setSliderLevel(node.masteryLevel ?? 5);
    setIsMotivationModalOpen(true);
  };

  // Save Motivation & Metadata
  const handleSaveMotivation = () => {
    if (!editingNode) return;
    setState(prev => ({
      ...prev,
      nodes: prev.nodes.map(n =>
        n.id === editingNode.id
          ? {
              ...n,
              whyLearn: whyLearnText.trim(),
              lifeBenefits: lifeBenefitsText.trim(),
              targetDeadline: deadlineText.trim() || undefined,
              e: customEmoji,
              masteryLevel: sliderLevel
            }
          : n
      )
    }));
    soundManager.playChime('success');
    showToast(`Updated motivation & deadline for ${editingNode.n}`);
    setIsMotivationModalOpen(false);
  };

  // Red-Line Deadline remaining days calculator
  const calculateDaysRemaining = (deadlineStr?: string) => {
    if (!deadlineStr) return null;
    const deadline = new Date(deadlineStr).getTime();
    const now = new Date().setHours(0, 0, 0, 0);
    const diffDays = Math.ceil((deadline - now) / (1000 * 60 * 60 * 24));
    return diffDays;
  };

  return (
    <div className="flex flex-col gap-4">
      {/* 1. Header Toolbar & Zoom Controls */}
      <div className="flex flex-col sm:flex-row items-start sm:items-center justify-between gap-3 p-4 rounded-3xl bg-[#1B211E] border border-[#384A41] shadow-xs light:bg-white light:border-[#E5E3DA]">
        <div className="flex items-center gap-3">
          <div className="w-10 h-10 rounded-2xl bg-[#3D7D62]/20 border border-[#3D7D62]/40 text-[#3D7D62] flex items-center justify-center text-xl font-bold">
            🧠
          </div>
          <div>
            <h3 className="text-sm font-black text-[#F4F7F4] light:text-[#1C221E] flex items-center gap-2">
              <span>Global Mind Map & Interconnected Skill Tree</span>
              <span className="text-[10px] px-2 py-0.5 rounded-full bg-[#242D29] text-[#859A90] font-bold uppercase tracking-wider">
                All Pillars Active
              </span>
            </h3>
            <p className="text-[11px] text-[#859A90] light:text-[#5C655E]">
              Simultaneous global branch view with 0–10 level sliders, red-line deadlines & motivation logs
            </p>
          </div>
        </div>

        {/* Zoom & Search Controls */}
        <div className="flex items-center gap-2 w-full sm:w-auto justify-end">
          <div className="flex items-center gap-1 p-1 rounded-xl bg-[#242D29] border border-[#384A41]/60 light:bg-[#F7F6F2] light:border-[#E5E3DA]">
            <button
              onClick={() => setZoomLevel(prev => Math.max(0.7, prev - 0.1))}
              className="p-1.5 rounded-lg text-[#859A90] hover:text-[#F4F7F4] transition-all"
              title="Zoom Out"
            >
              <ZoomOut className="w-4 h-4" />
            </button>
            <span className="text-[10px] font-mono font-bold text-[#859A90] px-1">
              {Math.round(zoomLevel * 100)}%
            </span>
            <button
              onClick={() => setZoomLevel(prev => Math.min(1.4, prev + 0.1))}
              className="p-1.5 rounded-lg text-[#859A90] hover:text-[#F4F7F4] transition-all"
              title="Zoom In"
            >
              <ZoomIn className="w-4 h-4" />
            </button>
            <button
              onClick={() => setZoomLevel(1)}
              className="p-1.5 rounded-lg text-[#859A90] hover:text-[#F4F7F4] transition-all"
              title="Reset Zoom"
            >
              <RotateCcw className="w-3.5 h-3.5" />
            </button>
          </div>
        </div>
      </div>

      {/* 2. Global Pillar Filter Bar */}
      <div className="flex items-center gap-1.5 p-1 rounded-2xl bg-[#1B211E] border border-[#384A41] overflow-x-auto light:bg-white light:border-[#E5E3DA] scrollbar-none">
        <button
          onClick={() => setSelectedPillarFilter('all')}
          className={`py-1.5 px-3 rounded-xl text-xs font-bold shrink-0 transition-all ${
            selectedPillarFilter === 'all'
              ? 'bg-[#3D7D62] text-white shadow-xs'
              : 'text-[#859A90] hover:text-[#F4F7F4] light:text-[#5C655E]'
          }`}
        >
          🌿 All Pillars Combined
        </button>
        {rootPillars.map(p => (
          <button
            key={p.id}
            onClick={() => setSelectedPillarFilter(p.id)}
            className={`py-1.5 px-3 rounded-xl text-xs font-bold shrink-0 flex items-center gap-1.5 transition-all ${
              selectedPillarFilter === p.id
                ? 'bg-[#3D7D62] text-white shadow-xs'
                : 'text-[#859A90] hover:text-[#F4F7F4] light:text-[#5C655E]'
            }`}
          >
            <span>{p.e}</span>
            <span>{p.n}</span>
          </button>
        ))}
      </div>

      {/* 3. Global SVG Interconnected Canvas Tree */}
      <div className="overflow-x-auto rounded-3xl bg-[#121614] border border-[#2B3530] p-4 min-h-[520px] shadow-inner relative">
        <div
          className="transition-transform duration-200 origin-top-left space-y-6"
          style={{ transform: `scale(${zoomLevel})` }}
        >
          {/* Central Root Node */}
          <div className="flex justify-center">
            <div className="px-5 py-3 rounded-2xl bg-[#1E241B] border-2 border-[#3D7D62] shadow-lg shadow-[#3D7D62]/20 flex items-center gap-2.5">
              <span className="text-2xl animate-pulse">🌱</span>
              <div>
                <div className="text-xs font-black text-[#F4F7F4] uppercase tracking-wider">SelfCare Hero OS</div>
                <div className="text-[10px] text-[#859A90]">Global Mastery Node Hub</div>
              </div>
            </div>
          </div>

          {/* Pillars & Sub-Skill Tree Branches Grid */}
          <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-5">
            {rootPillars
              .filter(p => selectedPillarFilter === 'all' || selectedPillarFilter === p.id)
              .map(pillar => {
                const childSkills = state.nodes.filter(n => n.p === pillar.id && !n.isArchived);
                const theme = pillarColors[pillar.id] || {
                  bg: '#1E241B',
                  border: '#3D7D62',
                  text: '#34D399',
                  glow: 'rgba(61, 125, 98, 0.3)'
                };

                return (
                  <div
                    key={pillar.id}
                    className="flex flex-col gap-3 p-4 rounded-3xl border transition-all"
                    style={{
                      backgroundColor: theme.bg,
                      borderColor: theme.border,
                      boxShadow: `0 4px 20px ${theme.glow}`
                    }}
                  >
                    {/* Pillar Root Branch Header */}
                    <div className="flex items-center justify-between pb-2 border-b border-white/10">
                      <div className="flex items-center gap-2">
                        <span className="text-2xl">{pillar.e}</span>
                        <div>
                          <h4 className="text-xs font-black uppercase tracking-wider" style={{ color: theme.text }}>
                            {pillar.n}
                          </h4>
                          <span className="text-[10px] text-slate-400">
                            {childSkills.length} interconnected skills
                          </span>
                        </div>
                      </div>

                      {onOpenAddSkill && (
                        <button
                          onClick={() => onOpenAddSkill(pillar.id)}
                          className="w-7 h-7 rounded-xl bg-white/10 hover:bg-white/20 flex items-center justify-center text-white transition-all"
                          title="Add Skill"
                        >
                          <Plus className="w-3.5 h-3.5" />
                        </button>
                      )}
                    </div>

                    {/* Connected Skills List */}
                    {childSkills.length === 0 ? (
                      <div className="p-3 rounded-2xl bg-black/20 border border-dashed border-white/10 text-center text-[11px] text-slate-400">
                        No skills attached yet. Tap + to attach first skill.
                      </div>
                    ) : (
                      <div className="space-y-3">
                        {childSkills.map(skill => {
                          const currentLevel = skill.masteryLevel ?? 5;
                          const daysLeft = calculateDaysRemaining(skill.targetDeadline);

                          return (
                            <div
                              key={skill.id}
                              className="p-3 rounded-2xl bg-black/30 border border-white/10 hover:border-white/25 transition-all flex flex-col gap-2 relative overflow-hidden"
                            >
                              {/* Red-Line Target Deadline Indicator */}
                              {daysLeft !== null && (
                                <div className="flex items-center justify-between pb-1 border-b border-red-500/20">
                                  <div className="flex items-center gap-1 text-[10px] font-bold text-rose-400">
                                    <Clock className="w-3 h-3 text-rose-500" />
                                    <span>Target Deadline:</span>
                                    <span>{skill.targetDeadline}</span>
                                  </div>
                                  <span
                                    className={`text-[9px] font-mono font-bold px-1.5 py-0.2 rounded-md ${
                                      daysLeft <= 7
                                        ? 'bg-rose-500/30 text-rose-300 border border-rose-500/40 animate-pulse'
                                        : 'bg-amber-500/20 text-amber-300'
                                    }`}
                                  >
                                    {daysLeft < 0 ? 'Overdue' : `${daysLeft}d remaining`}
                                  </span>
                                </div>
                              )}

                              {/* Skill Title & Nature */}
                              <div className="flex items-center justify-between">
                                <div className="flex items-center gap-2">
                                  <span className="text-xl">{skill.e}</span>
                                  <div>
                                    <div className="text-xs font-bold text-white truncate max-w-[150px]">
                                      {skill.n}
                                    </div>
                                    <span className="text-[9px] px-1.5 py-0.2 rounded-md bg-white/10 text-slate-300 uppercase font-bold">
                                      {skill.nature} • {skill.importance}
                                    </span>
                                  </div>
                                </div>

                                <button
                                  onClick={() => handleOpenMotivationModal(skill)}
                                  className="p-1.5 rounded-lg bg-white/10 hover:bg-white/20 text-slate-300 hover:text-white transition-all flex items-center gap-1 text-[10px] font-bold"
                                  title="Edit Motivation & Goals"
                                >
                                  <Edit3 className="w-3 h-3" />
                                  <span>Details</span>
                                </button>
                              </div>

                              {/* Interactive Skill Level Slider (0–10) */}
                              <div className="flex flex-col gap-1 pt-1 border-t border-white/10">
                                <div className="flex items-center justify-between text-[10px]">
                                  <span className="text-slate-400 flex items-center gap-1">
                                    <Sliders className="w-3 h-3" />
                                    <span>Mastery Slider:</span>
                                  </span>
                                  <span className="font-mono font-bold text-amber-300">
                                    Level {currentLevel} / 10
                                  </span>
                                </div>

                                <input
                                  type="range"
                                  min="0"
                                  max="10"
                                  step="1"
                                  value={currentLevel}
                                  onChange={(e) => handleSliderChange(skill.id, parseInt(e.target.value, 10))}
                                  className="w-full h-1.5 bg-black/40 rounded-lg appearance-none cursor-pointer accent-[#E5A93C]"
                                />
                              </div>

                              {/* Motivation Highlights (if present) */}
                              {skill.whyLearn && (
                                <div className="p-2 rounded-xl bg-white/5 text-[10px] text-slate-300 italic border-l-2 border-[#3D7D62]">
                                  "{skill.whyLearn}"
                                </div>
                              )}
                            </div>
                          );
                        })}
                      </div>
                    )}
                  </div>
                );
              })}
          </div>
        </div>
      </div>

      {/* 4. Skill Motivation & Red-Line Deadline Modal Drawer */}
      {isMotivationModalOpen && editingNode && (
        <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/80 backdrop-blur-xs animate-fade-in">
          <div className="w-full max-w-lg rounded-3xl bg-[#1B211E] border border-[#384A41] p-5 shadow-2xl flex flex-col gap-4 light:bg-white light:border-[#E5E3DA] animate-scale-up">
            <div className="flex items-center justify-between pb-3 border-b border-[#384A41]/60 light:border-[#E5E3DA]">
              <div className="flex items-center gap-2">
                <span className="text-2xl">{customEmoji}</span>
                <div>
                  <h4 className="text-sm font-black text-[#F4F7F4] light:text-[#1C221E]">
                    {editingNode.n}
                  </h4>
                  <span className="text-[10px] text-[#859A90] uppercase tracking-wider font-bold">
                    Motivation Drawer & Target Tracker
                  </span>
                </div>
              </div>
              <button
                onClick={() => setIsMotivationModalOpen(false)}
                className="w-8 h-8 rounded-full bg-[#242D29] border border-[#384A41] text-[#859A90] hover:text-[#F4F7F4] flex items-center justify-center"
              >
                <X className="w-4 h-4" />
              </button>
            </div>

            {/* Form Fields */}
            <div className="space-y-3">
              {/* Emoji Selector */}
              <div>
                <label className="text-[11px] font-bold text-[#859A90] uppercase tracking-wider">
                  Skill Icon
                </label>
                <div className="flex items-center gap-2 mt-1">
                  {['🌱', '⚡', '🧠', '💪', '🎯', '🔥', '🧗', '🎨', '🛡️', '📚'].map(emoji => (
                    <button
                      key={emoji}
                      type="button"
                      onClick={() => setCustomEmoji(emoji)}
                      className={`w-8 h-8 rounded-xl flex items-center justify-center text-lg border transition-all ${
                        customEmoji === emoji
                          ? 'border-[#3D7D62] bg-[#3D7D62]/30 scale-110'
                          : 'border-[#384A41] bg-[#242D29]'
                      }`}
                    >
                      {emoji}
                    </button>
                  ))}
                </div>
              </div>

              {/* Mastery Level Slider */}
              <div>
                <div className="flex items-center justify-between text-[11px] font-bold text-[#859A90] uppercase tracking-wider">
                  <span>Current Mastery Level</span>
                  <span className="font-mono text-[#E5A93C] text-xs">Level {sliderLevel} / 10</span>
                </div>
                <input
                  type="range"
                  min="0"
                  max="10"
                  value={sliderLevel}
                  onChange={e => setSliderLevel(parseInt(e.target.value, 10))}
                  className="w-full h-2 mt-1 bg-[#242D29] rounded-lg appearance-none cursor-pointer accent-[#E5A93C]"
                />
              </div>

              {/* Red-Line Target Deadline */}
              <div>
                <label className="text-[11px] font-bold text-[#859A90] uppercase tracking-wider flex items-center gap-1.5">
                  <Clock className="w-3.5 h-3.5 text-rose-400" />
                  <span>Target Deadline (Red-Line Countdown)</span>
                </label>
                <input
                  type="date"
                  value={deadlineText}
                  onChange={e => setDeadlineText(e.target.value)}
                  className="w-full mt-1 px-3 py-2 rounded-xl bg-[#242D29] border border-[#384A41] text-xs text-[#F4F7F4] focus:border-[#3D7D62] outline-hidden light:bg-[#F7F6F2] light:text-[#1C221E]"
                />
              </div>

              {/* Why I Want to Learn This */}
              <div>
                <label className="text-[11px] font-bold text-[#859A90] uppercase tracking-wider flex items-center gap-1.5">
                  <Heart className="w-3.5 h-3.5 text-[#3D7D62]" />
                  <span>Why I Want to Learn This</span>
                </label>
                <textarea
                  value={whyLearnText}
                  onChange={e => setWhyLearnText(e.target.value)}
                  rows={2}
                  placeholder="The intrinsic emotional reason driving this mastery..."
                  className="w-full mt-1 p-2.5 rounded-xl bg-[#242D29] border border-[#384A41] text-xs text-[#F4F7F4] placeholder-[#859A90]/60 focus:border-[#3D7D62] outline-hidden resize-none light:bg-[#F7F6F2] light:text-[#1C221E]"
                />
              </div>

              {/* Key Life Benefits */}
              <div>
                <label className="text-[11px] font-bold text-[#859A90] uppercase tracking-wider flex items-center gap-1.5">
                  <Sparkles className="w-3.5 h-3.5 text-[#E5A93C]" />
                  <span>Key Life Benefits & Core Value</span>
                </label>
                <textarea
                  value={lifeBenefitsText}
                  onChange={e => setLifeBenefitsText(e.target.value)}
                  rows={2}
                  placeholder="How this will transform your vitality, career, or character..."
                  className="w-full mt-1 p-2.5 rounded-xl bg-[#242D29] border border-[#384A41] text-xs text-[#F4F7F4] placeholder-[#859A90]/60 focus:border-[#3D7D62] outline-hidden resize-none light:bg-[#F7F6F2] light:text-[#1C221E]"
                />
              </div>
            </div>

            {/* Save Buttons */}
            <div className="flex items-center justify-end gap-2 pt-3 border-t border-[#384A41]/60 light:border-[#E5E3DA]">
              <button
                type="button"
                onClick={() => setIsMotivationModalOpen(false)}
                className="px-4 py-2 rounded-xl text-xs font-bold text-[#859A90] hover:bg-[#242D29]"
              >
                Cancel
              </button>
              <button
                type="button"
                onClick={handleSaveMotivation}
                className="px-5 py-2.5 rounded-xl bg-[#3D7D62] hover:bg-[#2D6A4F] text-white text-xs font-black shadow-md flex items-center gap-1.5"
              >
                <Check className="w-4 h-4" />
                <span>Save Metadata</span>
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
};
