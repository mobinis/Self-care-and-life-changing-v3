import React, { useState } from 'react';
import { useApp } from '../../context/AppContext';
import { ExplorationItem } from '../../types';
import { soundManager } from '../../utils/soundHaptics';
import { UniversalTagPicker } from '../tags/UniversalTagPicker';
import {
  Compass,
  Plus,
  Search,
  Filter,
  CheckCircle2,
  Circle,
  Clock,
  DollarSign,
  MapPin,
  Calendar,
  ExternalLink,
  ArrowRight,
  Sparkles,
  Target,
  Trash2,
  Edit3,
  ChevronDown,
  ChevronRight,
  BookOpen,
  Check,
  X
} from 'lucide-react';

export const ExplorationHubView: React.FC = () => {
  const {
    state,
    addExplorationItem,
    updateExplorationItem,
    deleteExplorationItem,
    convertExplorationToTaskOrGoal,
    showToast
  } = useApp();

  const [searchQuery, setSearchQuery] = useState('');
  const [selectedTypeFilter, setSelectedTypeFilter] = useState<string>('all');
  const [selectedStatusFilter, setSelectedStatusFilter] = useState<string>('all');
  const [expandedItemId, setExpandedItemId] = useState<string | null>(null);

  // New/Edit Modal State
  const [isModalOpen, setIsModalOpen] = useState(false);
  const [editingItem, setEditingItem] = useState<ExplorationItem | null>(null);

  // Form Fields
  const [formTitle, setFormTitle] = useState('');
  const [formDescription, setFormDescription] = useState('');
  const [formType, setFormType] = useState<ExplorationItem['type']>('idea');
  const [formMotivation, setFormMotivation] = useState('');
  const [formNotes, setFormNotes] = useState('');
  const [formLocation, setFormLocation] = useState('');
  const [formEstimatedCost, setFormEstimatedCost] = useState<string>('');
  const [formTimeEstimate, setFormTimeEstimate] = useState<string>('60');
  const [formPriority, setFormPriority] = useState<ExplorationItem['priority']>('medium');
  const [formStatus, setFormStatus] = useState<ExplorationItem['status']>('idea');
  const [formTagIds, setFormTagIds] = useState<string[]>([]);
  const [formQuestions, setFormQuestions] = useState<{ id: string; question: string; answer?: string; resolved: boolean }[]>([]);
  const [newQuestionText, setNewQuestionText] = useState('');
  const [formResources, setFormResources] = useState<{ title: string; url?: string; notes?: string }[]>([]);
  const [newResTitle, setNewResTitle] = useState('');
  const [newResUrl, setNewResUrl] = useState('');

  const explorationItems = state.explorationItems || [];

  const typeConfig: Record<ExplorationItem['type'], { label: string; emoji: string }> = {
    visit_place: { label: 'Places to Visit', emoji: '🗺️' },
    activity: { label: 'Activities', emoji: '🏄' },
    event: { label: 'Events & Experiences', emoji: '🎪' },
    idea: { label: 'Creative Ideas', emoji: '💡' },
    challenge: { label: 'Challenges', emoji: '🏆' },
    project: { label: 'Personal Projects', emoji: '🛠️' },
    opportunity: { label: 'Opportunities', emoji: '🌟' }
  };

  const statusConfig: Record<ExplorationItem['status'], { label: string; color: string }> = {
    idea: { label: 'Spark Idea', color: 'text-amber-400 bg-amber-950/60 border-amber-800/60' },
    researching: { label: 'Researching', color: 'text-cyan-400 bg-cyan-950/60 border-cyan-800/60' },
    decided_proceed: { label: 'Committed', color: 'text-emerald-400 bg-emerald-950/60 border-emerald-800/60' },
    in_progress: { label: 'In Progress', color: 'text-blue-400 bg-blue-950/60 border-blue-800/60' },
    completed: { label: 'Completed', color: 'text-[#87A96B] bg-[#252D22] border-[#87A96B]' },
    abandoned: { label: 'Shelved', color: 'text-slate-400 bg-slate-900 border-slate-700' },
    converted_to_task: { label: 'Converted to Task', color: 'text-purple-400 bg-purple-950/60 border-purple-800/60' },
    converted_to_goal: { label: 'Converted to Goal', color: 'text-indigo-400 bg-indigo-950/60 border-indigo-800/60' }
  };

  const filteredItems = explorationItems.filter(item => {
    if (selectedTypeFilter !== 'all' && item.type !== selectedTypeFilter) return false;
    if (selectedStatusFilter !== 'all' && item.status !== selectedStatusFilter) return false;
    if (searchQuery.trim()) {
      const q = searchQuery.toLowerCase();
      const matchTitle = item.title.toLowerCase().includes(q);
      const matchDesc = item.description?.toLowerCase().includes(q);
      const matchNotes = item.notes?.toLowerCase().includes(q);
      const matchMotiv = item.motivation?.toLowerCase().includes(q);
      if (!matchTitle && !matchDesc && !matchNotes && !matchMotiv) return false;
    }
    return true;
  });

  const openCreateModal = () => {
    soundManager.playChime('click');
    setEditingItem(null);
    setFormTitle('');
    setFormDescription('');
    setFormType('idea');
    setFormMotivation('');
    setFormNotes('');
    setFormLocation('');
    setFormEstimatedCost('');
    setFormTimeEstimate('60');
    setFormPriority('medium');
    setFormStatus('idea');
    setFormTagIds([]);
    setFormQuestions([]);
    setFormResources([]);
    setIsModalOpen(true);
  };

  const openEditModal = (item: ExplorationItem) => {
    soundManager.playChime('click');
    setEditingItem(item);
    setFormTitle(item.title);
    setFormDescription(item.description || '');
    setFormType(item.type);
    setFormMotivation(item.motivation || '');
    setFormNotes(item.notes || '');
    setFormLocation(item.location || '');
    setFormEstimatedCost(item.estimatedCost ? String(item.estimatedCost) : '');
    setFormTimeEstimate(item.timeEstimateMinutes ? String(item.timeEstimateMinutes) : '60');
    setFormPriority(item.priority || 'medium');
    setFormStatus(item.status || 'idea');
    setFormTagIds(item.tagIds || []);
    setFormQuestions(item.researchQuestions || []);
    setFormResources(item.savedResources || []);
    setIsModalOpen(true);
  };

  const handleSaveItem = (e: React.FormEvent) => {
    e.preventDefault();
    if (!formTitle.trim()) return;

    const payload = {
      title: formTitle.trim(),
      description: formDescription.trim(),
      type: formType,
      motivation: formMotivation.trim(),
      notes: formNotes.trim(),
      location: formLocation.trim() || undefined,
      estimatedCost: formEstimatedCost ? parseFloat(formEstimatedCost) : undefined,
      budgetCurrency: 'USD',
      timeEstimateMinutes: formTimeEstimate ? parseInt(formTimeEstimate) : undefined,
      priority: formPriority,
      status: formStatus,
      tagIds: formTagIds,
      researchQuestions: formQuestions,
      savedResources: formResources,
      subtasks: editingItem?.subtasks || [],
      createdTaskIds: editingItem?.createdTaskIds || []
    };

    if (editingItem) {
      updateExplorationItem(editingItem.id, payload);
      showToast(`Updated "${formTitle.trim()}"`);
    } else {
      addExplorationItem(payload);
    }
    setIsModalOpen(false);
  };

  const toggleQuestionResolved = (itemId: string, qId: string) => {
    soundManager.playChime('click');
    const target = explorationItems.find(e => e.id === itemId);
    if (!target) return;
    const updated = (target.researchQuestions || []).map(q =>
      q.id === qId ? { ...q, resolved: !q.resolved } : q
    );
    updateExplorationItem(itemId, { researchQuestions: updated });
  };

  const handleAddQuestionToItem = (itemId: string, qText: string) => {
    if (!qText.trim()) return;
    const target = explorationItems.find(e => e.id === itemId);
    if (!target) return;
    const newQ = {
      id: 'q_' + Date.now(),
      question: qText.trim(),
      resolved: false
    };
    updateExplorationItem(itemId, {
      researchQuestions: [...(target.researchQuestions || []), newQ]
    });
    soundManager.playChime('click');
  };

  return (
    <div className="flex flex-col gap-6">
      {/* Header Banner */}
      <div className="p-5 rounded-3xl bg-[#171D15] border border-[#2B3827] shadow-xl text-white flex flex-col md:flex-row md:items-center justify-between gap-4">
        <div className="flex items-center gap-3.5">
          <div className="w-12 h-12 rounded-2xl bg-[#87A96B]/20 text-[#87A96B] border border-[#87A96B]/40 flex items-center justify-center text-2xl shadow-md">
            💡
          </div>
          <div>
            <div className="flex items-center gap-2">
              <h2 className="text-lg font-black text-[#F4F7F2] tracking-tight">
                Things I Want To Do & Research
              </h2>
              <span className="text-[10px] font-bold px-2 py-0.5 rounded-full bg-[#252D22] text-[#87A96B] border border-[#33402E]">
                {explorationItems.length} ideas
              </span>
            </div>
            <p className="text-xs text-[#859A90] mt-0.5">
              Curate aspirations, places, challenges, and questions without cluttering day-to-day habit trees.
            </p>
          </div>
        </div>

        <button
          onClick={openCreateModal}
          className="px-4 py-2.5 rounded-2xl bg-[#87A96B] text-[#141A13] hover:bg-[#97B97B] font-extrabold text-xs uppercase tracking-wider shadow-md flex items-center justify-center gap-2 active:scale-95 transition-all shrink-0"
        >
          <Plus className="w-4 h-4 stroke-[3]" />
          <span>New Exploration</span>
        </button>
      </div>

      {/* Filter and Search Bar */}
      <div className="flex flex-col gap-3">
        <div className="flex items-center gap-2">
          <div className="relative flex-1">
            <Search className="w-4 h-4 absolute left-3 top-1/2 -translate-y-1/2 text-[#859A90]" />
            <input
              type="text"
              placeholder="Search ideas, places, challenges..."
              value={searchQuery}
              onChange={e => setSearchQuery(e.target.value)}
              className="w-full pl-9 pr-3 py-2.5 rounded-2xl bg-[#1C2419] border border-[#2B3827] text-xs text-[#F4F7F2] placeholder-[#859A90] focus:outline-none focus:border-[#87A96B]"
            />
            {searchQuery && (
              <button
                onClick={() => setSearchQuery('')}
                className="absolute right-3 top-1/2 -translate-y-1/2 text-xs text-[#859A90] hover:text-white"
              >
                ✕
              </button>
            )}
          </div>
        </div>

        {/* Type Category Filters */}
        <div className="flex items-center gap-1.5 overflow-x-auto pb-1 scrollbar-none">
          <button
            onClick={() => setSelectedTypeFilter('all')}
            className={`px-3 py-1.5 rounded-xl text-xs font-bold shrink-0 transition-all ${
              selectedTypeFilter === 'all'
                ? 'bg-[#87A96B] text-[#141A13]'
                : 'bg-[#1C2419] text-[#859A90] hover:text-[#F4F7F2] border border-[#2B3827]'
            }`}
          >
            All Types
          </button>
          {Object.entries(typeConfig).map(([key, cfg]) => (
            <button
              key={key}
              onClick={() => setSelectedTypeFilter(key)}
              className={`px-3 py-1.5 rounded-xl text-xs font-bold shrink-0 flex items-center gap-1.5 transition-all ${
                selectedTypeFilter === key
                  ? 'bg-[#87A96B] text-[#141A13]'
                  : 'bg-[#1C2419] text-[#859A90] hover:text-[#F4F7F2] border border-[#2B3827]'
              }`}
            >
              <span>{cfg.emoji}</span>
              <span>{cfg.label}</span>
            </button>
          ))}
        </div>
      </div>

      {/* Exploration Items List */}
      <div className="flex flex-col gap-3">
        {filteredItems.length === 0 ? (
          <div className="p-12 text-center rounded-3xl bg-[#171D15] border border-[#2B3827] flex flex-col items-center gap-3">
            <span className="text-4xl">💡</span>
            <p className="text-sm font-bold text-[#F4F7F2]">No exploration items found</p>
            <p className="text-xs text-[#859A90] max-w-sm">
              Capture your travel aspirations, books to study, challenges, or side ventures.
            </p>
            <button
              onClick={openCreateModal}
              className="mt-2 px-4 py-2 rounded-xl bg-[#87A96B] text-[#141A13] font-bold text-xs"
            >
              Add First Item
            </button>
          </div>
        ) : (
          filteredItems.map(item => {
            const isExpanded = expandedItemId === item.id;
            const typeInfo = typeConfig[item.type] || { label: item.type, emoji: '💡' };
            const statusInfo = statusConfig[item.status] || { label: item.status, color: 'text-slate-400 bg-slate-800' };
            const resolvedCount = (item.researchQuestions || []).filter(q => q.resolved).length;
            const totalQuestions = (item.researchQuestions || []).length;

            return (
              <div
                key={item.id}
                className="rounded-3xl bg-[#171D15] border border-[#2B3827] shadow-md hover:border-[#87A96B]/50 transition-all overflow-hidden text-white"
              >
                {/* Main Card Header */}
                <div className="p-4 flex flex-col gap-3">
                  <div className="flex items-start justify-between gap-3">
                    <div className="flex items-start gap-3">
                      <div className="w-10 h-10 rounded-2xl bg-[#252D22] border border-[#33402E] flex items-center justify-center text-xl shrink-0 mt-0.5">
                        {typeInfo.emoji}
                      </div>
                      <div>
                        <div className="flex items-center gap-2 flex-wrap">
                          <h3 className="text-base font-bold text-[#F4F7F2]">
                            {item.title}
                          </h3>
                          <span className={`text-[10px] font-bold px-2 py-0.5 rounded-full border ${statusInfo.color}`}>
                            {statusInfo.label}
                          </span>
                        </div>
                        {item.description && (
                          <p className="text-xs text-[#859A90] mt-1 line-clamp-2">
                            {item.description}
                          </p>
                        )}
                      </div>
                    </div>

                    <div className="flex items-center gap-1 shrink-0">
                      <button
                        onClick={() => openEditModal(item)}
                        className="p-1.5 rounded-xl bg-[#252D22] text-[#859A90] hover:text-[#F4F7F2] border border-[#33402E]"
                        title="Edit Item"
                      >
                        <Edit3 className="w-3.5 h-3.5" />
                      </button>
                      <button
                        onClick={() => {
                          if (confirm(`Remove "${item.title}"?`)) {
                            deleteExplorationItem(item.id);
                          }
                        }}
                        className="p-1.5 rounded-xl bg-[#252D22] text-rose-400 hover:text-rose-300 border border-[#33402E]"
                        title="Delete Item"
                      >
                        <Trash2 className="w-3.5 h-3.5" />
                      </button>
                    </div>
                  </div>

                  {/* Metadata Chips: Zero-Pill Tabular Row */}
                  <div className="flex items-center gap-4 text-xs font-semibold text-[#859A90] flex-wrap pt-1 border-t border-[#2B3827]/60">
                    {item.location && (
                      <span className="flex items-center gap-1 text-slate-300">
                        <MapPin className="w-3.5 h-3.5 text-[#87A96B]" />
                        <span>{item.location}</span>
                      </span>
                    )}
                    {item.estimatedCost !== undefined && (
                      <span className="flex items-center gap-1 text-amber-300 font-mono">
                        <DollarSign className="w-3.5 h-3.5 text-[#E5A93C]" />
                        <span>${item.estimatedCost}</span>
                      </span>
                    )}
                    {item.timeEstimateMinutes && (
                      <span className="flex items-center gap-1 text-slate-300">
                        <Clock className="w-3.5 h-3.5 text-[#87A96B]" />
                        <span>{item.timeEstimateMinutes}m</span>
                      </span>
                    )}
                    {totalQuestions > 0 && (
                      <span className="flex items-center gap-1 text-cyan-300">
                        <Sparkles className="w-3.5 h-3.5 text-cyan-400" />
                        <span>{resolvedCount}/{totalQuestions} Qs Answered</span>
                      </span>
                    )}

                    {/* Expand/Collapse Toggle Button */}
                    <button
                      onClick={() => setExpandedItemId(isExpanded ? null : item.id)}
                      className="ml-auto flex items-center gap-1 text-xs font-bold text-[#87A96B] hover:underline"
                    >
                      <span>{isExpanded ? 'Less' : 'Explore & Convert'}</span>
                      {isExpanded ? <ChevronDown className="w-3.5 h-3.5" /> : <ChevronRight className="w-3.5 h-3.5" />}
                    </button>
                  </div>
                </div>

                {/* Collapsible Deep Details */}
                {isExpanded && (
                  <div className="p-4 bg-[#141A12] border-t border-[#2B3827] flex flex-col gap-4 animate-fade-in">
                    {/* Motivation Block */}
                    {item.motivation && (
                      <div className="p-3 rounded-2xl bg-[#1C2419] border border-[#2B3827]">
                        <span className="text-[10px] font-black uppercase text-[#87A96B] tracking-wider block mb-1">
                          Core Motivation & Why It Matters
                        </span>
                        <p className="text-xs text-[#F4F7F2] italic">
                          "{item.motivation}"
                        </p>
                      </div>
                    )}

                    {/* Research Questions Checklist */}
                    <div className="flex flex-col gap-2">
                      <span className="text-xs font-black uppercase text-[#859A90] tracking-wider flex items-center justify-between">
                        <span>Research Questions ({resolvedCount}/{totalQuestions})</span>
                      </span>

                      <div className="flex flex-col gap-1.5">
                        {(item.researchQuestions || []).map(q => (
                          <div
                            key={q.id}
                            onClick={() => toggleQuestionResolved(item.id, q.id)}
                            className="p-2.5 rounded-xl bg-[#1C2419] border border-[#2B3827] flex items-center gap-2.5 cursor-pointer hover:border-[#87A96B]/40 transition-colors"
                          >
                            {q.resolved ? (
                              <CheckCircle2 className="w-4 h-4 text-[#87A96B] shrink-0" />
                            ) : (
                              <Circle className="w-4 h-4 text-[#859A90] shrink-0" />
                            )}
                            <span className={`text-xs ${q.resolved ? 'line-through text-[#859A90]' : 'text-[#F4F7F2]'}`}>
                              {q.question}
                            </span>
                          </div>
                        ))}

                        {/* Inline Add Question */}
                        <div className="flex items-center gap-2 mt-1">
                          <input
                            type="text"
                            placeholder="Add research question..."
                            id={`new_q_${item.id}`}
                            className="flex-1 px-3 py-1.5 rounded-xl bg-[#252D22] border border-[#33402E] text-xs text-white placeholder-[#859A90] focus:outline-none focus:border-[#87A96B]"
                            onKeyDown={e => {
                              if (e.key === 'Enter') {
                                const input = e.currentTarget;
                                handleAddQuestionToItem(item.id, input.value);
                                input.value = '';
                              }
                            }}
                          />
                          <button
                            onClick={() => {
                              const input = document.getElementById(`new_q_${item.id}`) as HTMLInputElement;
                              if (input && input.value) {
                                handleAddQuestionToItem(item.id, input.value);
                                input.value = '';
                              }
                            }}
                            className="px-3 py-1.5 rounded-xl bg-[#252D22] text-[#87A96B] border border-[#87A96B]/50 hover:bg-[#87A96B] hover:text-[#141A13] text-xs font-bold"
                          >
                            Add
                          </button>
                        </div>
                      </div>
                    </div>

                    {/* Saved Resources */}
                    {(item.savedResources || []).length > 0 && (
                      <div className="flex flex-col gap-1.5">
                        <span className="text-[10px] font-black uppercase text-[#859A90] tracking-wider">
                          Saved Resources & References
                        </span>
                        {(item.savedResources || []).map((res, i) => (
                          <div key={i} className="p-2 rounded-xl bg-[#1C2419] border border-[#2B3827] flex items-center justify-between text-xs">
                            <span className="font-semibold text-slate-200">{res.title}</span>
                            {res.url && (
                              <a
                                href={res.url}
                                target="_blank"
                                rel="noreferrer"
                                className="text-cyan-400 hover:underline flex items-center gap-1 text-[11px]"
                              >
                                <span>Link</span>
                                <ExternalLink className="w-3 h-3" />
                              </a>
                            )}
                          </div>
                        ))}
                      </div>
                    )}

                    {/* 1-Tap Conversion Action Bar */}
                    <div className="pt-2 border-t border-[#2B3827] flex items-center gap-2 flex-wrap">
                      <span className="text-xs text-[#859A90] font-bold">1-Tap Conversion:</span>
                      <button
                        onClick={() => convertExplorationToTaskOrGoal(item.id, 'task')}
                        className="px-3 py-1.5 rounded-xl bg-[#252D22] border border-[#87A96B]/60 text-[#87A96B] hover:bg-[#87A96B] hover:text-[#141A13] text-xs font-bold flex items-center gap-1.5 transition-all"
                      >
                        <Target className="w-3.5 h-3.5" />
                        <span>Create Executable Task</span>
                      </button>

                      <button
                        onClick={() => convertExplorationToTaskOrGoal(item.id, 'goal')}
                        className="px-3 py-1.5 rounded-xl bg-[#252D22] border border-[#E5A93C]/60 text-[#E5A93C] hover:bg-[#E5A93C] hover:text-[#141A13] text-xs font-bold flex items-center gap-1.5 transition-all"
                      >
                        <Sparkles className="w-3.5 h-3.5" />
                        <span>Promote to Long-Term Goal</span>
                      </button>
                    </div>
                  </div>
                )}
              </div>
            );
          })
        )}
      </div>

      {/* Create / Edit Modal */}
      {isModalOpen && (
        <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/80 backdrop-blur-sm animate-fade-in">
          <div className="relative w-full max-w-xl max-h-[90vh] overflow-y-auto rounded-3xl bg-[#141A13] border border-[#2B3827] shadow-2xl p-6 text-white flex flex-col gap-5">
            <div className="flex items-center justify-between pb-3 border-b border-[#2B3827]">
              <div className="flex items-center gap-2">
                <span className="text-xl">💡</span>
                <h3 className="text-base font-black text-[#F4F7F2]">
                  {editingItem ? 'Edit Exploration Item' : 'New Exploration Item'}
                </h3>
              </div>
              <button
                onClick={() => setIsModalOpen(false)}
                className="p-1.5 rounded-xl bg-[#252D22] text-[#859A90] hover:text-white"
              >
                <X className="w-4 h-4" />
              </button>
            </div>

            <form onSubmit={handleSaveItem} className="flex flex-col gap-4 text-xs">
              <div>
                <label className="block text-[11px] font-bold text-[#859A90] mb-1">Title *</label>
                <input
                  type="text"
                  required
                  placeholder="e.g. Hike the Pacific Crest Trail"
                  value={formTitle}
                  onChange={e => setFormTitle(e.target.value)}
                  className="w-full px-3 py-2.5 rounded-xl bg-[#1C2419] border border-[#2B3827] text-white focus:outline-none focus:border-[#87A96B]"
                />
              </div>

              <div className="grid grid-cols-2 gap-3">
                <div>
                  <label className="block text-[11px] font-bold text-[#859A90] mb-1">Category Type</label>
                  <select
                    value={formType}
                    onChange={e => setFormType(e.target.value as ExplorationItem['type'])}
                    className="w-full px-3 py-2 rounded-xl bg-[#1C2419] border border-[#2B3827] text-white focus:outline-none focus:border-[#87A96B]"
                  >
                    {Object.entries(typeConfig).map(([k, cfg]) => (
                      <option key={k} value={k}>
                        {cfg.emoji} {cfg.label}
                      </option>
                    ))}
                  </select>
                </div>

                <div>
                  <label className="block text-[11px] font-bold text-[#859A90] mb-1">Status Workflow</label>
                  <select
                    value={formStatus}
                    onChange={e => setFormStatus(e.target.value as ExplorationItem['status'])}
                    className="w-full px-3 py-2 rounded-xl bg-[#1C2419] border border-[#2B3827] text-white focus:outline-none focus:border-[#87A96B]"
                  >
                    {Object.entries(statusConfig).map(([k, cfg]) => (
                      <option key={k} value={k}>
                        {cfg.label}
                      </option>
                    ))}
                  </select>
                </div>
              </div>

              <div>
                <label className="block text-[11px] font-bold text-[#859A90] mb-1">Description</label>
                <textarea
                  rows={2}
                  placeholder="Key details, scope, or inspiration..."
                  value={formDescription}
                  onChange={e => setFormDescription(e.target.value)}
                  className="w-full px-3 py-2 rounded-xl bg-[#1C2419] border border-[#2B3827] text-white focus:outline-none focus:border-[#87A96B]"
                />
              </div>

              <div>
                <label className="block text-[11px] font-bold text-[#859A90] mb-1">Core Motivation ("Why I want to do this")</label>
                <input
                  type="text"
                  placeholder="Internal reason, life value, or bucket list aspiration"
                  value={formMotivation}
                  onChange={e => setFormMotivation(e.target.value)}
                  className="w-full px-3 py-2 rounded-xl bg-[#1C2419] border border-[#2B3827] text-white focus:outline-none focus:border-[#87A96B]"
                />
              </div>

              <div className="grid grid-cols-3 gap-3">
                <div>
                  <label className="block text-[11px] font-bold text-[#859A90] mb-1">Location</label>
                  <input
                    type="text"
                    placeholder="City / Region"
                    value={formLocation}
                    onChange={e => setFormLocation(e.target.value)}
                    className="w-full px-3 py-2 rounded-xl bg-[#1C2419] border border-[#2B3827] text-white focus:outline-none focus:border-[#87A96B]"
                  />
                </div>
                <div>
                  <label className="block text-[11px] font-bold text-[#859A90] mb-1">Est. Cost ($)</label>
                  <input
                    type="number"
                    placeholder="0"
                    value={formEstimatedCost}
                    onChange={e => setFormEstimatedCost(e.target.value)}
                    className="w-full px-3 py-2 rounded-xl bg-[#1C2419] border border-[#2B3827] text-white focus:outline-none focus:border-[#87A96B]"
                  />
                </div>
                <div>
                  <label className="block text-[11px] font-bold text-[#859A90] mb-1">Est. Minutes</label>
                  <input
                    type="number"
                    placeholder="60"
                    value={formTimeEstimate}
                    onChange={e => setFormTimeEstimate(e.target.value)}
                    className="w-full px-3 py-2 rounded-xl bg-[#1C2419] border border-[#2B3827] text-white focus:outline-none focus:border-[#87A96B]"
                  />
                </div>
              </div>

              {/* Universal Tags Selector */}
              <div>
                <label className="block text-[11px] font-bold text-[#859A90] mb-1">Custom Tags</label>
                <UniversalTagPicker
                  selectedTagIds={formTagIds}
                  onChange={setFormTagIds}
                />
              </div>

              <div className="flex items-center justify-end gap-2 pt-3 border-t border-[#2B3827]">
                <button
                  type="button"
                  onClick={() => setIsModalOpen(false)}
                  className="px-4 py-2 rounded-xl bg-[#252D22] text-[#859A90] font-bold hover:text-white"
                >
                  Cancel
                </button>
                <button
                  type="submit"
                  className="px-5 py-2 rounded-xl bg-[#87A96B] text-[#141A13] font-bold hover:bg-[#97B97B]"
                >
                  {editingItem ? 'Save Changes' : 'Create Item'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
};
