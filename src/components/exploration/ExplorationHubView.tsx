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
  HelpCircle,
  Target,
  Trash2,
  Edit3,
  ChevronDown,
  ChevronRight,
  BookOpen,
  Check,
  X,
  PenLine,
  Gem
} from 'lucide-react';
import { computeExplorationScience } from '../../utils/growthScienceEngine';

export const ExplorationHubView: React.FC = () => {
  const {
    state,
    addExplorationItem,
    updateExplorationItem,
    deleteExplorationItem,
    convertExplorationToTaskOrGoal,
    openJournalWithLink,
    addLearnedItem,
    showToast
  } = useApp();

  const [searchQuery, setSearchQuery] = useState('');
  const [selectedTypeFilter, setSelectedTypeFilter] = useState<string>('all');
  const [selectedStatusFilter, setSelectedStatusFilter] = useState<string>('all');
  const [expandedItemId, setExpandedItemId] = useState<string | null>(null);
  const [confirmDeleteId, setConfirmDeleteId] = useState<string | null>(null);
  const [newQuestionInputs, setNewQuestionInputs] = useState<Record<string, string>>({});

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
  const [formResources, setFormResources] = useState<{ title: string; url?: string; notes?: string }[]>([]);

  const explorationItems = state.explorationItems || [];

  const typeConfig: Record<ExplorationItem['type'], { label: string }> = {
    visit_place: { label: 'Places to Visit' },
    activity: { label: 'Activities' },
    event: { label: 'Events & Experiences' },
    idea: { label: 'Creative Ideas' },
    challenge: { label: 'Challenges' },
    project: { label: 'Personal Projects' },
    opportunity: { label: 'Opportunities' }
  };

  const statusConfig: Record<ExplorationItem['status'], { label: string; badgeClass: string }> = {
    idea: { label: 'Spark Idea', badgeClass: 'text-[var(--warn)] bg-[var(--surface-sunken)] border-[var(--line)]' },
    researching: { label: 'Researching', badgeClass: 'text-[var(--cat-mind)] bg-[var(--surface-sunken)] border-[var(--line)]' },
    decided_proceed: { label: 'Committed', badgeClass: 'text-[var(--ok)] bg-[var(--surface-sunken)] border-[var(--ok)]/40' },
    in_progress: { label: 'In Progress', badgeClass: 'text-[var(--ember-text)] bg-[var(--ember-soft)] border-[var(--ember)]/40' },
    completed: { label: 'Completed', badgeClass: 'text-[var(--ok)] bg-[var(--surface-sunken)] border-[var(--ok)]/50' },
    abandoned: { label: 'Shelved', badgeClass: 'text-[var(--text-2)] bg-[var(--surface-sunken)] border-[var(--line)]' },
    converted_to_task: { label: 'Converted to Task', badgeClass: 'text-[var(--cat-learn)] bg-[var(--surface-sunken)] border-[var(--line)]' },
    converted_to_goal: { label: 'Converted to Goal', badgeClass: 'text-[var(--cat-work)] bg-[var(--surface-sunken)] border-[var(--line)]' }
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
      timeEstimateMinutes: formTimeEstimate ? parseInt(formTimeEstimate, 10) : undefined,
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
    setNewQuestionInputs(prev => ({ ...prev, [itemId]: '' }));
    soundManager.playChime('click');
  };

  const explorationScience = computeExplorationScience(explorationItems);

  return (
    <div className="flex flex-col gap-5 text-[var(--text)]">
      {/* Header Banner */}
      <div className="p-5 rounded-xl bg-[var(--surface)] border border-[var(--line)] flex flex-col gap-3">
        <div className="flex flex-col md:flex-row md:items-center justify-between gap-4">
          <div className="flex items-center gap-3.5">
            <div className="w-11 h-11 rounded-xl bg-[var(--surface-sunken)] text-[var(--text)] border border-[var(--line)] flex items-center justify-center shrink-0">
              <Compass className="w-5 h-5" />
            </div>
            <div>
              <h2 className="text-lg font-medium text-[var(--text)] tracking-tight">
                Things I Want To Do &amp; Research
              </h2>
              <p className="text-xs text-[var(--text-2)] mt-0.5 tabular-nums">
                {explorationItems.length} ideas · March Ambidexterity: {explorationScience.ambidexterityLabel} ({explorationScience.explorationSharePct}% exploring) · Curiosity Closure: {explorationScience.curiosityClosurePct}% ({explorationScience.resolvedQuestions}/{explorationScience.totalQuestions} Qs)
              </p>
            </div>
          </div>

          <button
            type="button"
            onClick={openCreateModal}
            className="min-h-[44px] px-4 py-2 rounded-xl bg-[var(--primary)] text-[var(--on-primary)] hover:opacity-90 font-medium text-xs flex items-center justify-center gap-2 shrink-0"
          >
            <Plus className="w-4 h-4" />
            <span>New Exploration</span>
          </button>
        </div>
      </div>

      {/* Filter and Search Bar */}
      <div className="flex flex-col gap-3">
        <div className="flex items-center gap-2">
          <div className="relative flex-1">
            <Search className="w-4 h-4 absolute left-3 top-1/2 -translate-y-1/2 text-[var(--text-2)]" />
            <input
              type="text"
              placeholder="Search ideas, places, challenges..."
              value={searchQuery}
              onChange={e => setSearchQuery(e.target.value)}
              className="w-full min-h-[44px] pl-9 pr-10 py-2 rounded-xl bg-[var(--surface)] border border-[var(--line)] text-xs text-[var(--text)] placeholder-[var(--text-3)] focus:outline-none focus:border-[var(--line-strong)]"
            />
            {searchQuery && (
              <button
                type="button"
                onClick={() => setSearchQuery('')}
                aria-label="Clear search"
                className="absolute right-1 top-1/2 -translate-y-1/2 min-h-[40px] min-w-[40px] flex items-center justify-center text-[var(--text-2)] hover:text-[var(--text)]"
              >
                <X className="w-3.5 h-3.5" />
              </button>
            )}
          </div>
        </div>

        {/* Type Category Filters */}
        <div className="flex items-center gap-1.5 overflow-x-auto pb-1 scrollbar-none">
          <button
            type="button"
            onClick={() => setSelectedTypeFilter('all')}
            aria-pressed={selectedTypeFilter === 'all'}
            className={`min-h-[44px] px-3 py-2 rounded-xl text-xs font-medium shrink-0 border transition-colors ${
              selectedTypeFilter === 'all'
                ? 'bg-[var(--primary)] border-[var(--primary)] text-[var(--on-primary)]'
                : 'bg-[var(--surface)] text-[var(--text-2)] hover:text-[var(--text)] border-[var(--line)]'
            }`}
          >
            All Types
          </button>
          {Object.entries(typeConfig).map(([key, cfg]) => (
            <button
              key={key}
              type="button"
              onClick={() => setSelectedTypeFilter(key)}
              aria-pressed={selectedTypeFilter === key}
              className={`min-h-[44px] px-3 py-2 rounded-xl text-xs font-medium shrink-0 border flex items-center gap-1.5 transition-colors ${
                selectedTypeFilter === key
                  ? 'bg-[var(--primary)] border-[var(--primary)] text-[var(--on-primary)]'
                  : 'bg-[var(--surface)] text-[var(--text-2)] hover:text-[var(--text)] border-[var(--line)]'
              }`}
            >
              <span>{cfg.label}</span>
            </button>
          ))}
        </div>
      </div>

      {/* Exploration Items List */}
      <div className="flex flex-col gap-3">
        {filteredItems.length === 0 ? (
          <div className="p-10 text-center rounded-xl bg-[var(--surface)] border border-[var(--line)] flex flex-col items-center gap-3">
            <Compass className="w-8 h-8 text-[var(--text-2)]" />
            <p className="text-sm font-medium text-[var(--text)]">No exploration items found</p>
            <p className="text-xs text-[var(--text-2)] max-w-sm">
              Capture travel aspirations, books to study, challenges, or side ventures.
            </p>
            <button
              type="button"
              onClick={openCreateModal}
              className="mt-2 min-h-[44px] px-4 py-2 rounded-xl bg-[var(--primary)] text-[var(--on-primary)] font-medium text-xs"
            >
              Add First Item
            </button>
          </div>
        ) : (
          filteredItems.map(item => {
            const isExpanded = expandedItemId === item.id;
            const typeInfo = typeConfig[item.type] || { label: item.type };
            const statusInfo = statusConfig[item.status] || { label: item.status, badgeClass: 'text-[var(--text-2)] bg-[var(--surface-sunken)] border-[var(--line)]' };
            const resolvedCount = (item.researchQuestions || []).filter(q => q.resolved).length;
            const totalQuestions = (item.researchQuestions || []).length;

            return (
              <div
                key={item.id}
                className="rounded-xl bg-[var(--surface)] border border-[var(--line)] hover:border-[var(--line-strong)] transition-colors overflow-hidden text-[var(--text)]"
              >
                {/* Main Card Header */}
                <div className="p-4 flex flex-col gap-3">
                  <div className="flex items-start justify-between gap-3">
                    <div className="flex items-start gap-3 min-w-0">
                      <div className="w-10 h-10 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] flex items-center justify-center text-[var(--text-2)] shrink-0 mt-0.5">
                        <BookOpen className="w-4 h-4" />
                      </div>
                      <div className="min-w-0">
                        <h3 className="text-base font-medium text-[var(--text)]">
                          {item.title}
                        </h3>
                        <div className="flex items-center gap-1.5 flex-wrap text-xs text-[var(--text-2)] mt-0.5">
                          <span className="font-medium text-[var(--ember-text)]">{statusInfo.label}</span>
                          <span aria-hidden="true">·</span>
                          <span>{typeInfo.label}</span>
                        </div>
                        {item.description && (
                          <p className="text-xs text-[var(--text-2)] mt-1 line-clamp-2">
                            {item.description}
                          </p>
                        )}
                      </div>
                    </div>

                    <div className="flex items-center gap-1.5 shrink-0">
                      <button
                        type="button"
                        onClick={() => openEditModal(item)}
                        aria-label={`Edit ${item.title}`}
                        className="min-h-[44px] min-w-[44px] flex items-center justify-center rounded-xl bg-[var(--surface-sunken)] text-[var(--text-2)] hover:text-[var(--text)] border border-[var(--line)]"
                        title="Edit Item"
                      >
                        <Edit3 className="w-4 h-4" />
                      </button>
                      {confirmDeleteId === item.id ? (
                        <div className="flex items-center gap-1.5">
                          <button
                            type="button"
                            onClick={() => {
                              deleteExplorationItem(item.id);
                              setConfirmDeleteId(null);
                            }}
                            aria-label={`Confirm delete ${item.title}`}
                            className="min-h-[44px] px-3 rounded-xl bg-[var(--danger)] text-[var(--on-primary)] text-xs font-medium"
                          >
                            Confirm
                          </button>
                          <button
                            type="button"
                            onClick={() => setConfirmDeleteId(null)}
                            className="min-h-[44px] px-3 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-xs font-medium text-[var(--text)]"
                          >
                            Cancel
                          </button>
                        </div>
                      ) : (
                        <button
                          type="button"
                          onClick={() => setConfirmDeleteId(item.id)}
                          aria-label={`Delete ${item.title}`}
                          className="min-h-[44px] min-w-[44px] flex items-center justify-center rounded-xl bg-[var(--surface-sunken)] text-[var(--text-2)] hover:text-[var(--danger)] border border-[var(--line)]"
                          title="Delete Item"
                        >
                          <Trash2 className="w-4 h-4" />
                        </button>
                      )}
                    </div>
                  </div>

                  {/* Metadata Chips: Tabular Row */}
                  <div className="flex items-center gap-4 text-xs text-[var(--text-2)] flex-wrap pt-2 border-t border-[var(--line)] tabular-nums">
                    {item.location && (
                      <span className="flex items-center gap-1 text-[var(--text-2)]">
                        <MapPin className="w-3.5 h-3.5 text-[var(--ok)]" />
                        <span>{item.location}</span>
                      </span>
                    )}
                    {item.estimatedCost !== undefined && (
                      <span className="flex items-center gap-1 text-[var(--warn)] font-mono">
                        <DollarSign className="w-3.5 h-3.5" />
                        <span>${item.estimatedCost}</span>
                      </span>
                    )}
                    {item.timeEstimateMinutes && (
                      <span className="flex items-center gap-1 text-[var(--text-2)] font-mono">
                        <Clock className="w-3.5 h-3.5 text-[var(--ok)]" />
                        <span>{item.timeEstimateMinutes}m</span>
                      </span>
                    )}
                    {totalQuestions > 0 && (
                      <span className="flex items-center gap-1 text-[var(--cat-mind)] font-mono">
                        <HelpCircle className="w-3.5 h-3.5" />
                        <span>{resolvedCount}/{totalQuestions} Qs Answered</span>
                      </span>
                    )}

                    {/* Expand/Collapse Toggle Button */}
                    <button
                      type="button"
                      onClick={() => setExpandedItemId(isExpanded ? null : item.id)}
                      aria-expanded={isExpanded}
                      className="ml-auto min-h-[44px] px-2 flex items-center gap-1 text-xs font-medium text-[var(--text)] hover:underline"
                    >
                      <span>{isExpanded ? 'Less' : 'Explore & Convert'}</span>
                      {isExpanded ? <ChevronDown className="w-3.5 h-3.5" /> : <ChevronRight className="w-3.5 h-3.5" />}
                    </button>
                  </div>
                </div>

                {/* Collapsible Deep Details */}
                {isExpanded && (
                  <div className="p-4 bg-[var(--surface-sunken)] border-t border-[var(--line)] flex flex-col gap-4">
                    {/* Motivation Block */}
                    {item.motivation && (
                      <div className="p-3 rounded-xl bg-[var(--surface)] border border-[var(--line)]">
                        <span className="text-xs font-medium text-[var(--ok)] block mb-1">
                          Core Motivation &amp; Why It Matters
                        </span>
                        <p className="text-xs text-[var(--text)] italic">
                          &quot;{item.motivation}&quot;
                        </p>
                      </div>
                    )}

                    {/* Research Questions Checklist */}
                    <div className="flex flex-col gap-2">
                      <span className="text-xs font-medium text-[var(--text-2)] tabular-nums">
                        Research Questions ({resolvedCount}/{totalQuestions})
                      </span>

                      <div className="flex flex-col gap-1.5">
                        {(item.researchQuestions || []).map(q => (
                          <button
                            key={q.id}
                            type="button"
                            onClick={() => toggleQuestionResolved(item.id, q.id)}
                            aria-pressed={q.resolved}
                            className="w-full text-left min-h-[44px] p-2.5 rounded-xl bg-[var(--surface)] border border-[var(--line)] flex items-center gap-2.5 hover:border-[var(--line-strong)] transition-colors"
                          >
                            {q.resolved ? (
                              <CheckCircle2 className="w-4 h-4 text-[var(--ok)] shrink-0" />
                            ) : (
                              <Circle className="w-4 h-4 text-[var(--text-2)] shrink-0" />
                            )}
                            <span className={`text-xs ${q.resolved ? 'line-through text-[var(--text-2)]' : 'text-[var(--text)]'}`}>
                              {q.question}
                            </span>
                          </button>
                        ))}

                        {/* Inline Add Question */}
                        <div className="flex items-center gap-2 mt-1">
                          <input
                            type="text"
                            placeholder="Add research question..."
                            value={newQuestionInputs[item.id] || ''}
                            onChange={e => setNewQuestionInputs(prev => ({ ...prev, [item.id]: e.target.value }))}
                            className="flex-1 min-h-[44px] px-3 py-2 rounded-xl bg-[var(--surface)] border border-[var(--line)] text-xs text-[var(--text)] placeholder-[var(--text-3)] focus:outline-none focus:border-[var(--line-strong)]"
                            onKeyDown={e => {
                              if (e.key === 'Enter') {
                                e.preventDefault();
                                handleAddQuestionToItem(item.id, newQuestionInputs[item.id] || '');
                              }
                            }}
                          />
                          <button
                            type="button"
                            onClick={() => handleAddQuestionToItem(item.id, newQuestionInputs[item.id] || '')}
                            className="min-h-[44px] px-3.5 py-2 rounded-xl bg-[var(--surface)] text-[var(--text)] border border-[var(--line)] hover:border-[var(--line-strong)] text-xs font-medium"
                          >
                            Add
                          </button>
                        </div>
                      </div>
                    </div>

                    {/* Saved Resources */}
                    {(item.savedResources || []).length > 0 && (
                      <div className="flex flex-col gap-1.5">
                        <span className="text-xs font-medium text-[var(--text-2)]">
                          Saved Resources &amp; References
                        </span>
                        {(item.savedResources || []).map((res, i) => (
                          <div key={i} className="p-2.5 rounded-xl bg-[var(--surface)] border border-[var(--line)] flex items-center justify-between text-xs">
                            <span className="font-medium text-[var(--text)]">{res.title}</span>
                            {res.url && (
                              <a
                                href={res.url}
                                target="_blank"
                                rel="noreferrer"
                                className="min-h-[44px] px-2 text-[var(--cat-mind)] hover:underline flex items-center gap-1 text-xs"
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
                    <div className="pt-2 border-t border-[var(--line)] flex items-center gap-2 flex-wrap">
                      <span className="text-xs text-[var(--text-2)] font-medium">Convert:</span>
                      <button
                        type="button"
                        onClick={() => convertExplorationToTaskOrGoal(item.id, 'task')}
                        className="min-h-[44px] px-3.5 py-2 rounded-xl bg-[var(--surface)] border border-[var(--line)] text-[var(--text)] hover:border-[var(--line-strong)] text-xs font-medium flex items-center gap-1.5"
                      >
                        <Target className="w-3.5 h-3.5 text-[var(--ok)]" />
                        <span>Create Executable Task</span>
                      </button>

                      <button
                        type="button"
                        onClick={() => convertExplorationToTaskOrGoal(item.id, 'goal')}
                        className="min-h-[44px] px-3.5 py-2 rounded-xl bg-[var(--surface)] border border-[var(--line)] text-[var(--text)] hover:border-[var(--line-strong)] text-xs font-medium flex items-center gap-1.5"
                      >
                        <Compass className="w-3.5 h-3.5 text-[var(--warn)]" />
                        <span>Promote to Long-Term Goal</span>
                      </button>

                      <button
                        type="button"
                        onClick={() => {
                          soundManager.playChime('click');
                          openJournalWithLink(
                            { targetType: 'exploration', targetId: item.id, labelSnapshot: item.title },
                            'study_note'
                          );
                        }}
                        className="min-h-[44px] px-3.5 py-2 rounded-xl bg-[var(--surface)] border border-[var(--line)] text-[var(--ember-text)] hover:border-[var(--line-strong)] text-xs font-medium flex items-center gap-1.5"
                      >
                        <PenLine className="w-3.5 h-3.5" />
                        <span>Explore in Journal</span>
                      </button>

                      <button
                        type="button"
                        onClick={() => {
                          addLearnedItem({
                            title: item.title,
                            takeaway: item.motivation || item.description || item.notes || `Key research insight from ${item.title}.`,
                            pillarId: 'learn',
                            category: typeInfo.label,
                            sourceType: 'experience',
                            sourceTitle: 'Explorations Hub',
                            recallPrompt: `Why does ${item.title} matter and what is its next step?`,
                            recallAnswer: item.motivation || item.description || '',
                          });
                        }}
                        className="min-h-[44px] px-3.5 py-2 rounded-xl bg-[var(--surface)] border border-[var(--line)] text-[var(--ok)] hover:border-[var(--line-strong)] text-xs font-medium flex items-center gap-1.5"
                      >
                        <Gem className="w-3.5 h-3.5" />
                        <span>Save Insight</span>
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
        <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-[var(--modal-backdrop)]">
          <div className="relative w-full max-w-xl max-h-[90vh] overflow-y-auto rounded-2xl bg-[var(--surface-raised)] border border-[var(--line)] p-6 text-[var(--text)] flex flex-col gap-5">
            <div className="flex items-center justify-between pb-3 border-b border-[var(--line)]">
              <div className="flex items-center gap-2.5">
                <Compass className="w-5 h-5 text-[var(--text)]" />
                <h3 className="text-base font-medium text-[var(--text)]">
                  {editingItem ? 'Edit Exploration Item' : 'New Exploration Item'}
                </h3>
              </div>
              <button
                type="button"
                onClick={() => setIsModalOpen(false)}
                aria-label="Close exploration modal"
                className="min-h-[44px] min-w-[44px] flex items-center justify-center rounded-xl bg-[var(--surface-sunken)] text-[var(--text-2)] hover:text-[var(--text)]"
              >
                <X className="w-4 h-4" />
              </button>
            </div>

            <form onSubmit={handleSaveItem} className="flex flex-col gap-4 text-xs">
              <div>
                <label className="block text-xs font-medium text-[var(--text-2)] mb-1">Title *</label>
                <input
                  type="text"
                  required
                  placeholder="e.g. Hike the Pacific Crest Trail"
                  value={formTitle}
                  onChange={e => setFormTitle(e.target.value)}
                  className="w-full min-h-[44px] px-3 py-2 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-[var(--text)] focus:outline-none focus:border-[var(--line-strong)]"
                />
              </div>

              <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
                <div>
                  <label className="block text-xs font-medium text-[var(--text-2)] mb-1">Category Type</label>
                  <select
                    value={formType}
                    onChange={e => setFormType(e.target.value as ExplorationItem['type'])}
                    className="w-full min-h-[44px] px-3 py-2 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-[var(--text)] focus:outline-none focus:border-[var(--line-strong)]"
                  >
                    {Object.entries(typeConfig).map(([k, cfg]) => (
                      <option key={k} value={k}>
                        {cfg.label}
                      </option>
                    ))}
                  </select>
                </div>

                <div>
                  <label className="block text-xs font-medium text-[var(--text-2)] mb-1">Status Workflow</label>
                  <select
                    value={formStatus}
                    onChange={e => setFormStatus(e.target.value as ExplorationItem['status'])}
                    className="w-full min-h-[44px] px-3 py-2 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-[var(--text)] focus:outline-none focus:border-[var(--line-strong)]"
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
                <label className="block text-xs font-medium text-[var(--text-2)] mb-1">Description</label>
                <textarea
                  rows={2}
                  placeholder="Key details, scope, or inspiration..."
                  value={formDescription}
                  onChange={e => setFormDescription(e.target.value)}
                  className="w-full px-3 py-2 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-[var(--text)] focus:outline-none focus:border-[var(--line-strong)]"
                />
              </div>

              <div>
                <label className="block text-xs font-medium text-[var(--text-2)] mb-1">Core Motivation (&quot;Why I want to do this&quot;)</label>
                <input
                  type="text"
                  placeholder="Internal reason, life value, or aspiration"
                  value={formMotivation}
                  onChange={e => setFormMotivation(e.target.value)}
                  className="w-full min-h-[44px] px-3 py-2 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-[var(--text)] focus:outline-none focus:border-[var(--line-strong)]"
                />
              </div>

              <div className="grid grid-cols-1 sm:grid-cols-3 gap-3">
                <div>
                  <label className="block text-xs font-medium text-[var(--text-2)] mb-1">Location</label>
                  <input
                    type="text"
                    placeholder="City / Region"
                    value={formLocation}
                    onChange={e => setFormLocation(e.target.value)}
                    className="w-full min-h-[44px] px-3 py-2 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-[var(--text)] focus:outline-none focus:border-[var(--line-strong)]"
                  />
                </div>
                <div>
                  <label className="block text-xs font-medium text-[var(--text-2)] mb-1">Est. Cost ($)</label>
                  <input
                    type="number"
                    placeholder="0"
                    value={formEstimatedCost}
                    onChange={e => setFormEstimatedCost(e.target.value)}
                    className="w-full min-h-[44px] px-3 py-2 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-[var(--text)] font-mono tabular-nums focus:outline-none focus:border-[var(--line-strong)]"
                  />
                </div>
                <div>
                  <label className="block text-xs font-medium text-[var(--text-2)] mb-1">Est. Minutes</label>
                  <input
                    type="number"
                    placeholder="60"
                    value={formTimeEstimate}
                    onChange={e => setFormTimeEstimate(e.target.value)}
                    className="w-full min-h-[44px] px-3 py-2 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-[var(--text)] font-mono tabular-nums focus:outline-none focus:border-[var(--line-strong)]"
                  />
                </div>
              </div>

              {/* Universal Tags Selector */}
              <div>
                <label className="block text-xs font-medium text-[var(--text-2)] mb-1">Custom Tags</label>
                <UniversalTagPicker
                  selectedTagIds={formTagIds}
                  onChange={setFormTagIds}
                />
              </div>

              <div className="flex items-center justify-end gap-2 pt-3 border-t border-[var(--line)]">
                <button
                  type="button"
                  onClick={() => setIsModalOpen(false)}
                  className="min-h-[44px] px-4 py-2 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-[var(--text-2)] font-medium hover:text-[var(--text)]"
                >
                  Cancel
                </button>
                <button
                  type="submit"
                  className="min-h-[44px] px-5 py-2 rounded-xl bg-[var(--primary)] text-[var(--on-primary)] font-medium hover:opacity-90"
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
