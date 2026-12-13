import React, { useEffect, useMemo, useRef, useState } from 'react';
import {
  Archive,
  ArchiveRestore,
  Brain,
  Calendar,
  Check,
  Clock,
  CloudRain,
  Download,
  Edit3,
  Eye,
  FileText,
  Filter,
  Frown,
  Link2,
  ListChecks,
  Meh,
  PenLine,
  Plus,
  RotateCcw,
  Search,
  Send,
  Shield,
  Smile,
  Sun,
  Tag,
  Trash2,
  Upload,
  X,
} from 'lucide-react';
import { useApp } from '../../context/AppContext';
import { soundManager } from '../../utils/soundHaptics';
import { DateUtils } from '../../utils/dateUtils';
import { compileDailyAccomplishments } from '../../utils/crossScreenSyncEngine';
import { EntityIcon } from '../common/EntityIcon';
import {
  AFFECT_LABELS,
  analyzeJournalThoughtPatterns,
  appendAffectLabelPrefix,
} from '../../utils/cbtReframeEngine';
import { resolveMoodCheckinEntryTarget } from '../../utils/moodCheckinHelper';
import {
  archiveJournalEntryMeta,
  buildAllGrowthJournalLinkCandidates,
  buildHydratedJournalEntries,
  clearJournalDraft,
  createDefaultJournalFilters,
  exportJournalHubSnapshot,
  filterJournalEntries,
  formatJournalTimestampLocal,
  hasActiveJournalFilters,
  loadJournalDraft,
  loadJournalHubStore,
  restoreJournalEntryMeta,
  resolveJournalLinks,
  saveJournalDraft,
  softDeleteJournalEntryMeta,
  upsertJournalEntryMetadata,
  validateAndImportJournalHubSnapshot,
  validateJournalEntryInput,
  type HydratedJournalEntry,
  type JournalEntityLink,
  type JournalEntryType,
  type JournalFilterOptions,
  type JournalFilterView,
  type JournalHubStorePayload,
} from '../../utils/journalHubEngine';
import type { JournalRewritePreview } from '../../utils/cloudAiHubEngine';
import { JournalSelectionRewriteModal } from './JournalSelectionRewriteModal';

const MOOD_LEVELS = [
  { level: 0, label: 'Difficult', Icon: CloudRain },
  { level: 1, label: 'Low', Icon: Frown },
  { level: 2, label: 'Neutral', Icon: Meh },
  { level: 3, label: 'Good', Icon: Smile },
  { level: 4, label: 'Great', Icon: Sun },
];

const ENTRY_TYPE_LABELS: Record<JournalEntryType, string> = {
  freewrite: 'Freewrite',
  daily_checkin: 'Daily Check-in',
  study_note: 'Study Note',
  cbt_reframe: 'CBT Reframe',
  defusion: 'ACT Defusion',
  review: 'Review Note',
};

const LINK_TYPE_LABELS: Record<JournalEntityLink['targetType'], string> = {
  goal: 'Goal',
  roadmap: 'Roadmap',
  timeblock: 'Time Block',
  book: 'Book',
  video: 'Video',
  checkin: 'Check-in',
  domain: 'Domain',
  virtue: 'Virtue',
  exploration: 'Exploration',
  lesson: 'Lesson',
};

export const JournalHubView: React.FC = () => {
  const {
    state,
    setState,
    saveJournalEntry,
    updateJournalEntryContent,
    deleteJournalEntry,
    journalLinkPrefill,
    clearJournalLinkPrefill,
    setActiveTab,
    showToast,
  } = useApp();

  const today = DateUtils.todayStr();
  const bodyTextareaRef = useRef<HTMLTextAreaElement | null>(null);
  const editorSectionRef = useRef<HTMLFormElement | null>(null);

  // Store snapshot state synced with localStorage companion store
  const [hubStore, setHubStore] = useState<JournalHubStorePayload>(() => loadJournalHubStore());
  const [recoveredDraftBanner, setRecoveredDraftBanner] = useState<boolean>(() => Boolean(loadJournalDraft()));

  // Editor state initialized from recovered draft if present
  const initialDraft = useMemo(() => loadJournalDraft(), []);
  const existingTodayEntry = state.jr.find(j => j.d === today);

  const [editingEntryId, setEditingEntryId] = useState<string | null>(initialDraft?.editingEntryId ?? null);
  const [titleInput, setTitleInput] = useState<string>(initialDraft?.title ?? '');
  const [entryType, setEntryType] = useState<JournalEntryType>(initialDraft?.entryType ?? 'freewrite');
  const [selectedMood, setSelectedMood] = useState<number>(
    initialDraft?.mood ?? (existingTodayEntry ? existingTodayEntry.m : 3)
  );
  const [moodSaved, setMoodSaved] = useState<boolean>(Boolean(existingTodayEntry));
  const [entryText, setEntryText] = useState<string>(initialDraft?.body ?? '');
  const [tagInput, setTagInput] = useState<string>(initialDraft?.tagsRaw ?? '#focus, #peace');
  const [links, setLinks] = useState<JournalEntityLink[]>(initialDraft?.links ?? []);
  const [selectedLinkChoice, setSelectedLinkChoice] = useState<string>('');
  const [selectedAffectId, setSelectedAffectId] = useState<string | null>(null);
  const [editorError, setEditorError] = useState<string | null>(null);
  const [draftStatus, setDraftStatus] = useState<'idle' | 'saving' | 'saved' | 'error'>(
    initialDraft ? 'saved' : 'idle'
  );
  const [draftErrorMsg, setDraftErrorMsg] = useState<string | null>(null);
  const [confirmDiscardDraft, setConfirmDiscardDraft] = useState<boolean>(false);

  // Search, Filters, Reader, Delete Confirmation, Backup Drawer
  const [filters, setFilters] = useState<JournalFilterOptions>(() => createDefaultJournalFilters());
  const [readingEntry, setReadingEntry] = useState<HydratedJournalEntry | null>(null);
  const [confirmTrashId, setConfirmTrashId] = useState<string | null>(null);
  const [confirmPurgeId, setConfirmPurgeId] = useState<string | null>(null);
  const [showBackupPanel, setShowBackupPanel] = useState<boolean>(false);
  const [backupImportJson, setBackupImportJson] = useState<string>('');
  const [backupFeedback, setBackupFeedback] = useState<string | null>(null);
  const [selectionRange, setSelectionRange] = useState<{ start: number; end: number }>({
    start: 0,
    end: 0,
  });
  const [rewriteModalOpen, setRewriteModalOpen] = useState<boolean>(false);
  const [rewriteTargetEntryId, setRewriteTargetEntryId] = useState<string | null>(null);
  const [rewriteTargetBody, setRewriteTargetBody] = useState<string>('');

  const thoughtPatterns = useMemo(() => analyzeJournalThoughtPatterns(entryText), [entryText]);
  const linkCandidates = useMemo(() => buildAllGrowthJournalLinkCandidates(state), [state]);

  const hydratedEntries = useMemo(
    () => buildHydratedJournalEntries(state.jr, hubStore),
    [state.jr, hubStore]
  );

  const filteredEntries = useMemo(
    () => filterJournalEntries(hydratedEntries, filters),
    [hydratedEntries, filters]
  );

  const folderCounts = useMemo(() => {
    let active = 0;
    let linked = 0;
    let archived = 0;
    let trash = 0;
    for (const e of hydratedEntries) {
      if (e.deletedAtUtc) {
        trash++;
      } else if (e.archivedAtUtc) {
        archived++;
      } else {
        active++;
        if (e.links.length > 0) linked++;
      }
    }
    return { active, linked, archived, trash };
  }, [hydratedEntries]);

  // Consume external link prefill (e.g., Book/Video Study, Franklin Virtues, Domain, Exploration, Lesson)
  useEffect(() => {
    if (!journalLinkPrefill) return;
    setEditingEntryId(null);
    setEntryType(journalLinkPrefill.entryType);
    const prefix =
      journalLinkPrefill.link.targetType === 'virtue'
        ? 'Virtue Reflection'
        : journalLinkPrefill.link.targetType === 'domain'
          ? 'Domain Reflection'
          : journalLinkPrefill.link.targetType === 'lesson'
            ? 'Lesson Deepening'
            : journalLinkPrefill.link.targetType === 'exploration'
              ? 'Exploration Notes'
              : 'Study Note';
    setTitleInput(`${prefix}: ${journalLinkPrefill.link.labelSnapshot}`);
    setLinks(prev => {
      const key = `${journalLinkPrefill.link.targetType}:${journalLinkPrefill.link.targetId}`;
      if (prev.some(l => `${l.targetType}:${l.targetId}` === key)) return prev;
      return [...prev, journalLinkPrefill.link];
    });
    const autoTag =
      journalLinkPrefill.link.targetType === 'virtue' ? '#virtues' : '#study_note';
    setTagInput(prev => {
      if (prev.toLowerCase().includes(autoTag)) return prev;
      return prev.trim() ? `${prev}, ${autoTag}` : autoTag;
    });
    clearJournalLinkPrefill();
    setTimeout(() => {
      editorSectionRef.current?.scrollIntoView({ behavior: 'smooth', block: 'start' });
      bodyTextareaRef.current?.focus();
    }, 50);
  }, [journalLinkPrefill]);

  // Autosave draft with debounce & explicit error surfacing
  const isFirstMountRef = useRef(true);
  useEffect(() => {
    if (isFirstMountRef.current) {
      isFirstMountRef.current = false;
      return;
    }
    const hasContent = Boolean(entryText.trim() || titleInput.trim() || links.length > 0);
    if (!hasContent) {
      clearJournalDraft();
      setHubStore(loadJournalHubStore());
      setDraftStatus('idle');
      setDraftErrorMsg(null);
      return;
    }

    setDraftStatus('saving');
    const handle = setTimeout(() => {
      const res = saveJournalDraft({
        editingEntryId,
        title: titleInput,
        body: entryText,
        mood: selectedMood,
        tagsRaw: tagInput,
        entryType,
        links,
      });
      setHubStore(loadJournalHubStore());
      if (res.ok) {
        setDraftStatus('saved');
        setDraftErrorMsg(null);
      } else {
        setDraftStatus('error');
        setDraftErrorMsg(res.error || 'Could not autosave draft locally.');
      }
    }, 280);

    return () => clearTimeout(handle);
  }, [editingEntryId, titleInput, entryText, selectedMood, tagInput, entryType, links]);

  const resetEditor = () => {
    setEditingEntryId(null);
    setTitleInput('');
    setEntryText('');
    setTagInput('#focus, #peace');
    setEntryType('freewrite');
    setLinks([]);
    setSelectedAffectId(null);
    setEditorError(null);
    clearJournalDraft();
    setHubStore(loadJournalHubStore());
    setRecoveredDraftBanner(false);
    setConfirmDiscardDraft(false);
    setDraftStatus('idle');
  };

  const handleMoodSelect = (level: number) => {
    soundManager.playChime('click');
    setSelectedMood(level);
    setMoodSaved(true);
    const target = resolveMoodCheckinEntryTarget(state.jr, today);
    if (target.isUpdate && target.entryId) {
      const existing = state.jr.find(j => j.id === target.entryId);
      updateJournalEntryContent(target.entryId, {
        mood: level,
        text:
          existing && !existing.t.startsWith('Daily mood check-in:')
            ? existing.t
            : `Daily mood check-in: ${MOOD_LEVELS[level].label}`,
      });
      const nextStore = upsertJournalEntryMetadata(target.entryId, {
        entryType: 'daily_checkin',
      });
      setHubStore(nextStore);
      showToast(`Mood updated: ${MOOD_LEVELS[level].label}`);
    } else {
      const createdId = saveJournalEntry(
        `Daily mood check-in: ${MOOD_LEVELS[level].label}`,
        level,
        ['#mood_checkin'],
        target.entryId ? { entryId: target.entryId } : undefined
      );
      const nextStore = upsertJournalEntryMetadata(createdId, {
        entryType: 'daily_checkin',
      });
      setHubStore(nextStore);
      showToast(`Mood recorded: ${MOOD_LEVELS[level].label} (+20 XP)`);
    }
  };

  const handleInsertAccomplishments = () => {
    soundManager.playChime('click');
    const acc = compileDailyAccomplishments(state, today);
    if (!acc.formattedJournalSnippet) {
      showToast('No logged activity for today yet.');
      return;
    }
    setEntryText(prev =>
      prev ? `${prev}\n\n${acc.formattedJournalSnippet}` : acc.formattedJournalSnippet
    );
    showToast('Accomplishments inserted into reflection.');
  };

  const handleInsertActDefusion = () => {
    soundManager.playChime('click');
    const snippet = [
      'Thought Defusion Check:',
      '• Notice: I notice my mind having the thought that ',
      '• Fact vs. story: What is directly true right now? ',
      '• Small step: One values-aligned action I can take today: ',
    ].join('\n');
    setEntryText(prev => (prev ? `${prev}\n\n${snippet}` : snippet));
    setEntryType('defusion');
    if (!tagInput.toLowerCase().includes('#defusion')) {
      setTagInput(prev => (prev ? `${prev}, #defusion` : '#defusion'));
    }
    showToast('ACT Thought Defusion prompt inserted.');
  };

  const handleAddSelectedLink = () => {
    if (!selectedLinkChoice) return;
    const [targetType, ...rest] = selectedLinkChoice.split(':');
    const targetId = rest.join(':');
    const candidate = linkCandidates.find(
      c => c.targetType === targetType && c.targetId === targetId
    );
    if (!candidate) return;
    if (links.some(l => l.targetType === candidate.targetType && l.targetId === candidate.targetId)) {
      return;
    }
    setLinks(prev => [...prev, candidate]);
    setSelectedLinkChoice('');
  };

  const handleSaveEntry = (e: React.FormEvent) => {
    e.preventDefault();
    const validation = validateJournalEntryInput({
      title: titleInput,
      body: entryText,
      mood: selectedMood,
      tags: tagInput,
    });

    if (!validation.valid) {
      setEditorError(validation.error || 'Please complete your reflection before saving.');
      soundManager.playChime('click');
      return;
    }

    setEditorError(null);
    if (editingEntryId) {
      updateJournalEntryContent(editingEntryId, {
        text: validation.normalizedBody,
        mood: validation.normalizedMood,
        tags: validation.normalizedTags,
      });
      const nextStore = upsertJournalEntryMetadata(editingEntryId, {
        title: validation.normalizedTitle,
        entryType,
        links,
      });
      setHubStore(nextStore);
      soundManager.playChime('success');
      showToast('Journal entry updated.');
    } else {
      const createdId = saveJournalEntry(
        validation.normalizedBody,
        validation.normalizedMood,
        validation.normalizedTags
      );
      const nextStore = upsertJournalEntryMetadata(createdId, {
        title: validation.normalizedTitle,
        entryType,
        links,
      });
      setHubStore(nextStore);
      soundManager.playChime('success');
      showToast('Reflection saved to Journal Hub (+20 XP, +2 coins).');
    }

    resetEditor();
  };

  const handleStartEdit = (entry: HydratedJournalEntry) => {
    soundManager.playChime('click');
    setEditingEntryId(entry.id);
    setTitleInput(entry.title);
    setEntryText(entry.body);
    setSelectedMood(entry.mood);
    setTagInput(entry.tags.join(', '));
    setEntryType(entry.entryType);
    setLinks(entry.links);
    setEditorError(null);
    setReadingEntry(null);
    editorSectionRef.current?.scrollIntoView({ behavior: 'smooth', block: 'start' });
    setTimeout(() => bodyTextareaRef.current?.focus(), 80);
  };

  const handleArchiveToggle = (entry: HydratedJournalEntry, archived: boolean) => {
    soundManager.playChime('click');
    const nextStore = archiveJournalEntryMeta(entry.id, archived);
    setHubStore(nextStore);
    if (readingEntry?.id === entry.id) setReadingEntry(null);
    showToast(archived ? 'Entry moved to Archived.' : 'Entry restored from Archive.');
  };

  const handleMoveToTrash = (entryId: string) => {
    soundManager.playChime('click');
    const nextStore = softDeleteJournalEntryMeta(entryId);
    setHubStore(nextStore);
    setConfirmTrashId(null);
    if (readingEntry?.id === entryId) setReadingEntry(null);
    if (editingEntryId === entryId) resetEditor();
    showToast('Moved entry to Trash. You can restore or permanently delete it there.');
  };

  const handleRestoreFromTrash = (entryId: string) => {
    soundManager.playChime('success');
    const nextStore = restoreJournalEntryMeta(entryId);
    setHubStore(nextStore);
    showToast('Journal entry restored.');
  };

  const handlePurgeForever = (entryId: string) => {
    soundManager.playChime('click');
    deleteJournalEntry(entryId);
    setHubStore(loadJournalHubStore());
    setConfirmPurgeId(null);
    if (readingEntry?.id === entryId) setReadingEntry(null);
    showToast('Entry permanently deleted.');
  };

  const handleOpenLinkTarget = (link: JournalEntityLink) => {
    soundManager.playChime('click');
    if (link.targetType === 'timeblock') setActiveTab('timeblocking');
    else if (link.targetType === 'book') setActiveTab('books');
    else if (link.targetType === 'video') setActiveTab('videos');
    else if (link.targetType === 'virtue') setActiveTab('virtues');
    else if (link.targetType === 'domain') setActiveTab('studio');
    else if (link.targetType === 'lesson') setActiveTab('things_learned');
    else if (link.targetType === 'goal' || link.targetType === 'roadmap' || link.targetType === 'exploration') {
      setActiveTab('growth');
    }
  };

  const handleDownloadJournalBackup = () => {
    const envelope = exportJournalHubSnapshot(state.jr);
    const jsonStr = JSON.stringify(envelope, null, 2);
    const blob = new Blob([jsonStr], { type: 'application/json' });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = `cairn-journal-hub-backup-${today}.json`;
    document.body.appendChild(a);
    a.click();
    document.body.removeChild(a);
    URL.revokeObjectURL(url);
    setBackupFeedback('Journal Hub JSON backup downloaded.');
    soundManager.playChime('success');
  };

  const handleRestoreJournalBackup = () => {
    const res = validateAndImportJournalHubSnapshot(backupImportJson);
    if (!res.valid || !res.entries) {
      setBackupFeedback(res.error || 'Invalid journal backup file.');
      return;
    }
    setState(prev => ({
      ...prev,
      jr: res.entries!,
    }));
    setHubStore(loadJournalHubStore());
    setBackupImportJson('');
    setBackupFeedback(`Restored ${res.entries.length} journal entries cleanly.`);
    soundManager.playChime('success');
    showToast(`Restored ${res.entries.length} journal entries.`);
  };

  return (
    <div className="flex flex-col gap-4">
      {/* Privacy & Quick Actions Header Strip */}
      <div className="p-3.5 rounded-xl bg-[var(--surface)] border border-[var(--line)] flex flex-wrap items-center justify-between gap-2.5">
        <div className="flex items-center gap-2.5 min-w-0">
          <div className="w-9 h-9 rounded-lg bg-[var(--ember-soft)] border border-[var(--ember)]/30 text-[var(--ember-text)] flex items-center justify-center shrink-0">
            <Shield className="w-4 h-4 stroke-[1.75]" />
          </div>
          <div className="min-w-0">
            <div className="text-xs font-semibold text-[var(--text)] flex items-center gap-2 flex-wrap">
              <span>Journal Hub · Local &amp; Private</span>
              <span className="text-[11px] font-mono tabular-nums text-[var(--text-2)]">
                {folderCounts.active} active · {folderCounts.linked} linked
              </span>
            </div>
            <p className="text-[11px] text-[var(--text-2)]">
              Private writing stays off Home overview cards. Drafts autosave on this device.
            </p>
          </div>
        </div>

        <div className="flex items-center gap-2 flex-wrap">
          <button
            type="button"
            onClick={() => {
              soundManager.playChime('click');
              setShowBackupPanel(p => !p);
            }}
            className="min-h-[44px] px-3 py-2 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] hover:border-[var(--line-strong)] text-xs font-medium text-[var(--text)] flex items-center gap-1.5"
          >
            <Download className="w-3.5 h-3.5 stroke-[1.75]" />
            <span>Journal Backup</span>
          </button>

          <button
            type="button"
            onClick={() => {
              soundManager.playChime('click');
              if (editingEntryId) resetEditor();
              editorSectionRef.current?.scrollIntoView({ behavior: 'smooth', block: 'start' });
              setTimeout(() => bodyTextareaRef.current?.focus(), 60);
            }}
            className="min-h-[44px] px-3.5 py-2 rounded-lg bg-[var(--primary)] text-[var(--on-primary)] text-xs font-semibold hover:opacity-90 flex items-center gap-1.5"
          >
            <PenLine className="w-3.5 h-3.5 stroke-[1.75]" />
            <span>Write Entry</span>
          </button>
        </div>
      </div>

      {/* Collapsible Journal JSON Backup / Restore Drawer */}
      {showBackupPanel && (
        <div className="p-4 rounded-xl bg-[var(--surface)] border border-[var(--line)] flex flex-col gap-3">
          <div className="flex items-center justify-between gap-2">
            <h3 className="text-xs font-semibold text-[var(--text)] uppercase tracking-wider">
              Journal Hub Local Backup &amp; Restore
            </h3>
            <button
              type="button"
              onClick={() => setShowBackupPanel(false)}
              aria-label="Close journal backup drawer"
              className="min-w-[44px] min-h-[44px] rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-[var(--text-2)] flex items-center justify-center"
            >
              <X className="w-4 h-4 stroke-[1.75]" />
            </button>
          </div>

          <div className="flex flex-wrap items-center gap-2">
            <button
              type="button"
              onClick={handleDownloadJournalBackup}
              className="min-h-[44px] px-3.5 py-2 rounded-lg bg-[var(--primary)] text-[var(--on-primary)] text-xs font-semibold flex items-center gap-1.5"
            >
              <Download className="w-3.5 h-3.5 stroke-[1.75]" />
              <span>Export Journal JSON</span>
            </button>
          </div>

          <div className="flex flex-col gap-2 pt-2 border-t border-[var(--line)]">
            <label className="text-[11px] font-medium text-[var(--text-2)]">
              Restore from Exported Journal JSON
            </label>
            <textarea
              rows={3}
              value={backupImportJson}
              onChange={e => setBackupImportJson(e.target.value)}
              placeholder="Paste journal backup JSON payload here..."
              className="w-full p-2.5 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs font-mono text-[var(--text)]"
            />
            <div className="flex items-center justify-between gap-2 flex-wrap">
              <span className="text-[11px] text-[var(--text-2)]">
                {backupFeedback || 'Validates checksum and schema before applying.'}
              </span>
              <button
                type="button"
                onClick={handleRestoreJournalBackup}
                disabled={!backupImportJson.trim()}
                className="min-h-[44px] px-3.5 py-2 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs font-semibold text-[var(--text)] disabled:opacity-40 flex items-center gap-1.5"
              >
                <Upload className="w-3.5 h-3.5 stroke-[1.75]" />
                <span>Validate &amp; Restore</span>
              </button>
            </div>
          </div>
        </div>
      )}

      {/* Daily Mood Check-In */}
      <div className="p-4 rounded-xl bg-[var(--surface)] border border-[var(--line)]">
        <div className="flex items-center justify-between mb-3">
          <span className="text-xs font-semibold text-[var(--text-2)] uppercase tracking-wider">
            Daily Mood Check-In
          </span>
          {moodSaved && (
            <span className="text-[11px] text-[var(--ok)] font-medium flex items-center gap-1">
              <Check className="w-3.5 h-3.5 stroke-[1.75]" /> Recorded
            </span>
          )}
        </div>

        <div className="grid grid-cols-5 gap-2">
          {MOOD_LEVELS.map(m => {
            const isSelected = selectedMood === m.level;
            const MoodIcon = m.Icon;
            return (
              <button
                key={m.level}
                type="button"
                onClick={() => handleMoodSelect(m.level)}
                className={`min-h-[44px] flex flex-col items-center justify-center gap-1 py-2.5 px-1 rounded-lg border transition-colors ${
                  isSelected
                    ? 'bg-[var(--primary)] border-[var(--primary)] text-[var(--on-primary)] font-semibold'
                    : 'bg-[var(--surface-sunken)] border-[var(--line)] text-[var(--text-2)] hover:text-[var(--text)] hover:border-[var(--line-strong)]'
                }`}
              >
                <MoodIcon className="w-4 h-4 stroke-[1.75]" />
                <span className="text-[11px] tracking-tight">{m.label}</span>
              </button>
            );
          })}
        </div>
      </div>

      {/* Journal Entry Editor */}
      <form
        ref={editorSectionRef}
        onSubmit={handleSaveEntry}
        className="p-4 rounded-xl bg-[var(--surface)] border border-[var(--line)] flex flex-col gap-3"
      >
        {/* Draft Recovery Banner */}
        {recoveredDraftBanner && (
          <div
            role="status"
            className="p-2.5 rounded-lg bg-[var(--ember-soft)] border border-[var(--ember)]/35 flex items-center justify-between gap-2 flex-wrap text-xs"
          >
            <span className="text-[var(--ember-text)] font-medium">
              Draft recovered from local storage.
            </span>
            {confirmDiscardDraft ? (
              <div className="flex items-center gap-1.5">
                <button
                  type="button"
                  onClick={resetEditor}
                  className="min-h-[44px] px-3 py-1.5 rounded-lg bg-[var(--surface)] border border-[var(--danger)] text-[var(--danger)] font-semibold"
                >
                  Confirm Discard
                </button>
                <button
                  type="button"
                  onClick={() => setConfirmDiscardDraft(false)}
                  className="min-h-[44px] px-2.5 py-1.5 rounded-lg text-[var(--text-2)]"
                >
                  Keep
                </button>
              </div>
            ) : (
              <button
                type="button"
                onClick={() => setConfirmDiscardDraft(true)}
                className="min-h-[44px] px-3 py-1.5 rounded-lg bg-[var(--surface)] border border-[var(--line)] text-[var(--text)] font-medium"
              >
                Discard Draft
              </button>
            )}
          </div>
        )}

        <div className="flex items-center justify-between flex-wrap gap-2">
          <div className="flex items-center gap-2 flex-wrap">
            <span className="text-xs font-semibold text-[var(--text)] uppercase tracking-wider">
              {editingEntryId ? 'Edit Journal Entry' : 'New Journal Entry'}
            </span>
            <span className="text-[11px] text-[var(--text-2)] tabular-nums">
              {draftStatus === 'saving'
                ? 'Saving draft...'
                : draftStatus === 'saved'
                  ? 'Draft saved locally'
                  : draftStatus === 'error'
                    ? draftErrorMsg || 'Draft save error'
                    : 'Local & Private'}
            </span>
          </div>

          <div className="flex flex-wrap items-center gap-2">
            {editingEntryId && (
              <button
                type="button"
                onClick={resetEditor}
                className="min-h-[44px] py-2 px-3 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs font-medium text-[var(--text-2)] hover:text-[var(--text)]"
              >
                Cancel Edit
              </button>
            )}
            <button
              type="button"
              onClick={handleInsertActDefusion}
              className={`min-h-[44px] py-2 px-3 rounded-lg border text-xs font-medium flex items-center gap-1.5 transition-colors ${
                selectedMood <= 1
                  ? 'bg-[var(--ember-soft)] border-[var(--ember)]/30 text-[var(--ember-text)]'
                  : 'bg-[var(--surface-sunken)] border-[var(--line)] text-[var(--text)] hover:border-[var(--line-strong)]'
              }`}
            >
              <Brain className="w-3.5 h-3.5 stroke-[1.75]" />
              <span>ACT Defusion</span>
            </button>
            <button
              type="button"
              onClick={handleInsertAccomplishments}
              className="min-h-[44px] py-2 px-3 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs font-medium text-[var(--text)] hover:border-[var(--line-strong)] flex items-center gap-1.5 transition-colors"
            >
              <ListChecks className="w-3.5 h-3.5 stroke-[1.75] text-[var(--ember-text)]" />
              <span>Insert Accomplishments</span>
            </button>
            <button
              type="button"
              onClick={() => {
                const start = bodyTextareaRef.current?.selectionStart ?? selectionRange.start;
                const end = bodyTextareaRef.current?.selectionEnd ?? selectionRange.end;
                if (end <= start || !entryText.slice(start, end).trim()) {
                  showToast('Highlight specific words or sentences in the text box first.');
                  return;
                }
                soundManager.playChime('click');
                setSelectionRange({ start, end });
                setRewriteTargetEntryId(editingEntryId);
                setRewriteTargetBody(entryText);
                setRewriteModalOpen(true);
              }}
              className="min-h-[44px] py-2 px-3 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs font-medium text-[var(--text)] hover:border-[var(--line-strong)] flex items-center gap-1.5 transition-colors"
            >
              <Edit3 className="w-3.5 h-3.5 stroke-[1.75] text-[var(--ember-text)]" />
              <span>
                AI Rewrite Selection
                {selectionRange.end > selectionRange.start
                  ? ` (${selectionRange.end - selectionRange.start})`
                  : ''}
              </span>
            </button>
            {editingEntryId && hubStore.metadataById[editingEntryId]?.rewriteOriginalBody && (
              <button
                type="button"
                onClick={() => {
                  const orig = hubStore.metadataById[editingEntryId]?.rewriteOriginalBody;
                  if (!orig) return;
                  soundManager.playChime('click');
                  setEntryText(orig);
                  updateJournalEntryContent(editingEntryId, { text: orig });
                  const nextStore = upsertJournalEntryMetadata(editingEntryId, {
                    rewriteOriginalBody: null,
                    rewriteProviderLabel: null,
                  });
                  setHubStore(nextStore);
                  showToast('Restored pre-rewrite original text.');
                }}
                className="min-h-[44px] py-2 px-3 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs font-medium text-[var(--ember-text)] flex items-center gap-1.5"
              >
                <RotateCcw className="w-3.5 h-3.5 stroke-[1.75]" />
                <span>Restore Original</span>
              </button>
            )}
          </div>
        </div>

        {/* Optional Title & Entry Type */}
        <div className="grid grid-cols-1 sm:grid-cols-3 gap-2">
          <input
            type="text"
            aria-label="Journal entry title (optional)"
            value={titleInput}
            maxLength={160}
            onChange={e => setTitleInput(e.target.value)}
            placeholder="Optional title (e.g. Clarity after evening walk)"
            className="sm:col-span-2 min-h-[44px] px-3 py-2 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)] placeholder-[var(--text-2)] outline-hidden focus:border-[var(--primary)]"
          />
          <select
            aria-label="Entry Type"
            value={entryType}
            onChange={e => setEntryType(e.target.value as JournalEntryType)}
            className="min-h-[44px] px-3 py-2 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs font-medium text-[var(--text)] outline-hidden focus:border-[var(--primary)]"
          >
            {Object.entries(ENTRY_TYPE_LABELS).map(([k, label]) => (
              <option key={k} value={k}>
                {label}
              </option>
            ))}
          </select>
        </div>

        {/* Lieberman (2007) Affect Labeling */}
        <div className="flex flex-col gap-1.5">
          <div className="flex items-center justify-between gap-2">
            <span className="text-[11px] font-medium text-[var(--text-2)]">
              Affect Label (Lieberman 2007 · tap to name feeling)
            </span>
            {selectedAffectId && (
              <span className="text-[10px] text-[var(--ember-text)] font-medium">
                {AFFECT_LABELS.find(a => a.id === selectedAffectId)?.regulationNote}
              </span>
            )}
          </div>
          <div className="flex items-center gap-1.5 overflow-x-auto pb-1 scrollbar-none" role="group" aria-label="Affect labels">
            {AFFECT_LABELS.map(item => {
              const isActive = selectedAffectId === item.id;
              return (
                <button
                  key={item.id}
                  type="button"
                  aria-pressed={isActive}
                  onClick={() => {
                    soundManager.playChime('click');
                    setSelectedAffectId(item.id);
                    setEntryText(prev => appendAffectLabelPrefix(prev, item));
                  }}
                  className={`min-h-[44px] px-3 py-1.5 rounded-lg text-xs font-medium border shrink-0 transition-colors ${
                    isActive
                      ? 'bg-[var(--primary)] border-[var(--primary)] text-[var(--on-primary)]'
                      : 'bg-[var(--surface-sunken)] border-[var(--line)] text-[var(--text-2)] hover:text-[var(--text)]'
                  }`}
                >
                  {item.label}
                </button>
              );
            })}
          </div>
        </div>

        <textarea
          ref={bodyTextareaRef}
          aria-label="Journal reflection text"
          value={entryText}
          onChange={e => {
            setEntryText(e.target.value);
            if (editorError) setEditorError(null);
          }}
          onSelect={e => {
            const target = e.currentTarget;
            setSelectionRange({
              start: target.selectionStart ?? 0,
              end: target.selectionEnd ?? 0,
            });
          }}
          onKeyUp={e => {
            const target = e.currentTarget;
            setSelectionRange({
              start: target.selectionStart ?? 0,
              end: target.selectionEnd ?? 0,
            });
          }}
          onMouseUp={e => {
            const target = e.currentTarget;
            setSelectionRange({
              start: target.selectionStart ?? 0,
              end: target.selectionEnd ?? 0,
            });
          }}
          rows={4}
          placeholder="What felt challenging today? Where was there a small win or moment of calm? Write freely..."
          className="w-full p-3.5 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)] placeholder-[var(--text-2)] outline-hidden focus:border-[var(--primary)] transition-colors leading-[1.6] resize-y"
        />

        {editorError && (
          <div
            role="alert"
            className="p-2.5 rounded-lg bg-[var(--surface-sunken)] border border-[var(--danger)] text-xs text-[var(--danger)] font-medium"
          >
            {editorError}
          </div>
        )}

        {/* Local CBT Pattern Check */}
        {thoughtPatterns.length > 0 && (
          <div className="p-3.5 rounded-xl bg-[var(--ember-soft)] border border-[var(--ember)]/30 flex flex-col gap-2">
            <div className="flex items-center justify-between gap-2 flex-wrap">
              <span className="text-xs font-semibold text-[var(--ember-text)] flex items-center gap-1.5">
                <Brain className="w-3.5 h-3.5 stroke-[1.75]" />
                <span>CBT Pattern Check ({thoughtPatterns.length} detected locally)</span>
              </span>
              <span className="text-[10px] text-[var(--text-2)]">
                Beck (1976) · 100% On-Device
              </span>
            </div>
            {thoughtPatterns.slice(0, 2).map(pattern => (
              <div
                key={pattern.id}
                className="p-2.5 rounded-lg bg-[var(--surface)] border border-[var(--line)] flex flex-col gap-1.5"
              >
                <div className="flex items-center justify-between gap-2 flex-wrap">
                  <span className="text-xs font-semibold text-[var(--text)]">{pattern.name}</span>
                  <span className="text-[10px] font-mono text-[var(--text-2)]">
                    &ldquo;{pattern.matchedPhrase}&rdquo;
                  </span>
                </div>
                <p className="text-[11px] text-[var(--text-2)] leading-relaxed">
                  {pattern.socraticQuestion}
                </p>
                <button
                  type="button"
                  onClick={() => {
                    soundManager.playChime('click');
                    setEntryText(prev =>
                      prev.includes(pattern.suggestedReframeSnippet)
                        ? prev
                        : `${prev.trimEnd()}\n\n${pattern.suggestedReframeSnippet}`
                    );
                    showToast(`Inserted balanced ${pattern.name} reframe.`);
                  }}
                  className="min-h-[44px] self-start px-3 py-1.5 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] hover:border-[var(--line-strong)] text-xs font-medium text-[var(--ember-text)]"
                >
                  Insert Balanced Reframe
                </button>
              </div>
            ))}
          </div>
        )}

        {/* Connect to App Context (ID Links) */}
        <div className="flex flex-col gap-2 p-3 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)]">
          <div className="flex items-center justify-between gap-2 flex-wrap">
            <span className="text-[11px] font-semibold text-[var(--text-2)] flex items-center gap-1.5">
              <Link2 className="w-3.5 h-3.5 stroke-[1.75]" />
              <span>Link to Virtue, Goal, Domain, Book, Video, or Lesson (Optional)</span>
            </span>
          </div>
          <div className="flex flex-wrap items-center gap-2">
            <select
              aria-label="Choose item to link"
              value={selectedLinkChoice}
              onChange={e => setSelectedLinkChoice(e.target.value)}
              className="flex-1 min-w-[200px] min-h-[44px] px-2.5 py-1.5 rounded-lg bg-[var(--surface)] border border-[var(--line)] text-xs text-[var(--text)]"
            >
              <option value="">Select a Virtue, Goal, Domain, Book, Video, or Lesson...</option>
              {linkCandidates.map(c => (
                <option key={`${c.targetType}:${c.targetId}`} value={`${c.targetType}:${c.targetId}`}>
                  [{LINK_TYPE_LABELS[c.targetType]}] {c.labelSnapshot}
                </option>
              ))}
            </select>
            <button
              type="button"
              onClick={handleAddSelectedLink}
              disabled={!selectedLinkChoice}
              className="min-h-[44px] px-3 py-2 rounded-lg bg-[var(--surface)] border border-[var(--line)] text-xs font-medium text-[var(--text)] disabled:opacity-40 flex items-center gap-1"
            >
              <Plus className="w-3.5 h-3.5 stroke-[1.75]" />
              <span>Link Item</span>
            </button>
          </div>
          {links.length > 0 && (
            <div className="flex flex-wrap gap-1.5 pt-1">
              {links.map(link => (
                <span
                  key={`${link.targetType}:${link.targetId}`}
                  className="inline-flex items-center gap-1.5 px-2.5 py-1 rounded-md bg-[var(--surface)] border border-[var(--line)] text-[11px] text-[var(--text)]"
                >
                  <span className="text-[var(--ember-text)] font-medium">
                    {LINK_TYPE_LABELS[link.targetType]}:
                  </span>
                  <span className="truncate max-w-[180px]">{link.labelSnapshot}</span>
                  <button
                    type="button"
                    aria-label={`Remove link ${link.labelSnapshot}`}
                    onClick={() =>
                      setLinks(prev =>
                        prev.filter(
                          l => !(l.targetType === link.targetType && l.targetId === link.targetId)
                        )
                      )
                    }
                    className="p-0.5 text-[var(--text-2)] hover:text-[var(--danger)]"
                  >
                    <X className="w-3 h-3" />
                  </button>
                </span>
              ))}
            </div>
          )}
        </div>

        {/* Quick Domain Tag Suggestions */}
        {(state.connectedDomains || []).length > 0 && (
          <div className="flex items-center gap-1.5 flex-wrap text-xs">
            <span className="text-[var(--text-2)] font-medium">Tag Domain:</span>
            {(state.connectedDomains || []).slice(0, 5).map(d => (
              <button
                key={d.id}
                type="button"
                onClick={() => {
                  const tag = `#${d.key}`;
                  if (!tagInput.toLowerCase().includes(tag.toLowerCase())) {
                    setTagInput(prev => (prev ? `${prev}, ${tag}` : tag));
                  }
                }}
                className="min-h-[44px] px-3 py-1.5 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-[var(--text)] hover:border-[var(--line-strong)] flex items-center gap-1.5 transition-colors"
              >
                <EntityIcon
                  icon={d.icon}
                  sizeClass="w-4 h-4 rounded object-cover"
                  textClass="text-sm leading-none"
                />
                <span>{d.name}</span>
              </button>
            ))}
          </div>
        )}

        <div className="flex flex-wrap items-center justify-between gap-2">
          <div className="flex items-center gap-1.5 flex-1 min-w-[160px] max-w-xs">
            <Tag className="w-4 h-4 stroke-[1.75] text-[var(--text-2)] shrink-0" />
            <input
              type="text"
              aria-label="Journal tags"
              value={tagInput}
              onChange={e => setTagInput(e.target.value)}
              placeholder="#tags..."
              className="w-full min-h-[44px] py-2 px-2.5 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)] outline-hidden focus:border-[var(--primary)]"
            />
          </div>

          <button
            type="submit"
            className="py-2.5 px-4 min-h-[44px] rounded-lg bg-[var(--primary)] hover:opacity-90 text-[var(--on-primary)] text-xs font-semibold transition-colors flex items-center gap-1.5"
          >
            <Send className="w-3.5 h-3.5 stroke-[1.75]" />
            <span>{editingEntryId ? 'Save Changes' : 'Save Reflection (+20 XP)'}</span>
          </button>
        </div>
      </form>

      {/* Search, View Folders & Filters */}
      <div className="p-4 rounded-xl bg-[var(--surface)] border border-[var(--line)] flex flex-col gap-3">
        <div className="flex items-center justify-between flex-wrap gap-2">
          <span className="text-xs font-semibold text-[var(--text-2)] uppercase tracking-wider flex items-center gap-1.5">
            <FileText className="w-3.5 h-3.5 stroke-[1.75]" />
            <span>Saved Journal Library ({filteredEntries.length})</span>
          </span>

          {hasActiveJournalFilters(filters) && (
            <button
              type="button"
              onClick={() => setFilters(createDefaultJournalFilters())}
              className="min-h-[44px] px-3 py-1.5 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs font-medium text-[var(--ember-text)]"
            >
              Clear filters
            </button>
          )}
        </div>

        {/* Folder Tabs */}
        <div className="flex items-center gap-1.5 overflow-x-auto pb-1 scrollbar-none">
          {(
            [
              { id: 'recent', label: `Recent (${folderCounts.active})` },
              { id: 'calendar', label: 'Calendar' },
              { id: 'linked', label: `Linked (${folderCounts.linked})` },
              { id: 'archived', label: `Archived (${folderCounts.archived})` },
              { id: 'trash', label: `Trash (${folderCounts.trash})` },
            ] as Array<{ id: JournalFilterView; label: string }>
          ).map(tab => (
            <button
              key={tab.id}
              type="button"
              onClick={() =>
                setFilters(prev => ({
                  ...prev,
                  view: tab.id,
                  dateStr: tab.id === 'calendar' && !prev.dateStr ? today : tab.id !== 'calendar' ? '' : prev.dateStr,
                }))
              }
              className={`min-h-[44px] px-3 py-1.5 rounded-lg text-xs font-medium whitespace-nowrap border transition-colors ${
                filters.view === tab.id
                  ? 'bg-[var(--primary)] border-[var(--primary)] text-[var(--on-primary)] font-semibold'
                  : 'bg-[var(--surface-sunken)] border-[var(--line)] text-[var(--text-2)] hover:text-[var(--text)]'
              }`}
            >
              {tab.label}
            </button>
          ))}
        </div>

        {/* Search + Filter Controls */}
        <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-2">
          <div className="relative sm:col-span-2">
            <Search className="w-4 h-4 stroke-[1.75] text-[var(--text-2)] absolute left-3 top-1/2 -translate-y-1/2 pointer-events-none" />
            <input
              type="text"
              aria-label="Search journal entries"
              value={filters.query}
              onChange={e => setFilters(prev => ({ ...prev, query: e.target.value }))}
              placeholder="Search notes, #tags, titles, or linked items..."
              className="w-full min-h-[44px] pl-9 pr-11 py-2 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)] placeholder:text-[var(--text-2)] focus:outline-none focus:border-[var(--primary)]"
            />
            {filters.query && (
              <button
                type="button"
                aria-label="Clear journal search"
                onClick={() => setFilters(prev => ({ ...prev, query: '' }))}
                className="min-w-[44px] min-h-[44px] absolute right-0 top-1/2 -translate-y-1/2 flex items-center justify-center text-[var(--text-2)]"
              >
                <X className="w-4 h-4" />
              </button>
            )}
          </div>

          <select
            aria-label="Filter by entry type"
            value={filters.entryType}
            onChange={e =>
              setFilters(prev => ({ ...prev, entryType: e.target.value as JournalFilterOptions['entryType'] }))
            }
            className="min-h-[44px] px-2.5 py-2 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)]"
          >
            <option value="all">All Types</option>
            {Object.entries(ENTRY_TYPE_LABELS).map(([k, label]) => (
              <option key={k} value={k}>
                {label}
              </option>
            ))}
          </select>

          <div className="flex items-center gap-2">
            <input
              type="date"
              aria-label="Filter by date"
              value={filters.dateStr}
              onChange={e => setFilters(prev => ({ ...prev, dateStr: e.target.value }))}
              className="flex-1 min-h-[44px] px-2.5 py-2 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)] tabular-nums"
            />
            {filters.dateStr && (
              <button
                type="button"
                aria-label="Clear date filter"
                onClick={() => setFilters(prev => ({ ...prev, dateStr: '' }))}
                className="min-w-[44px] min-h-[44px] rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-[var(--text-2)] flex items-center justify-center"
              >
                <X className="w-3.5 h-3.5" />
              </button>
            )}
          </div>
        </div>

        {/* Active Tag Filter Chip */}
        {filters.tag && (
          <div className="flex items-center gap-2 text-xs">
            <Filter className="w-3.5 h-3.5 text-[var(--ember-text)]" />
            <span className="text-[var(--text-2)]">Filtered by tag:</span>
            <button
              type="button"
              onClick={() => setFilters(prev => ({ ...prev, tag: '' }))}
              className="min-h-[44px] px-2.5 py-1 rounded-md bg-[var(--ember-soft)] text-[var(--ember-text)] font-medium flex items-center gap-1"
            >
              <span>{filters.tag}</span>
              <X className="w-3 h-3" />
            </button>
          </div>
        )}

        {/* Entry Cards (All matching entries — no slice(-4) truncation) */}
        {filteredEntries.length === 0 ? (
          <div className="p-6 rounded-xl bg-[var(--surface-sunken)] border border-dashed border-[var(--line)] text-center flex flex-col items-center gap-2.5">
            <FileText className="w-6 h-6 text-[var(--text-2)]" />
            <div className="text-xs font-semibold text-[var(--text)]">
              {filters.view === 'trash'
                ? 'Trash is empty'
                : filters.view === 'archived'
                  ? 'No archived reflections yet'
                  : 'No matching reflections'}
            </div>
            <p className="text-[11px] text-[var(--text-2)] max-w-sm">
              {hasActiveJournalFilters(filters)
                ? 'Try clearing your search or filters to see your other entries.'
                : 'Write your first reflection above to start building a calm, searchable archive.'}
            </p>
            {hasActiveJournalFilters(filters) && (
              <button
                type="button"
                onClick={() => setFilters(createDefaultJournalFilters())}
                className="min-h-[44px] px-4 py-2 rounded-lg bg-[var(--primary)] text-[var(--on-primary)] text-xs font-semibold"
              >
                Reset Filters
              </button>
            )}
          </div>
        ) : (
          <div className="flex flex-col gap-2.5">
            {filteredEntries.map(entry => {
              const moodInfo = MOOD_LEVELS[entry.mood] || MOOD_LEVELS[3];
              const MoodIcon = moodInfo.Icon;
              const resolvedLinks = resolveJournalLinks(entry.links, state);

              return (
                <article
                  key={entry.id}
                  className="p-3.5 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] flex flex-col gap-2"
                >
                  <div className="flex items-start justify-between gap-2 flex-wrap">
                    <div className="min-w-0 flex-1">
                      <div className="flex items-center gap-1.5 flex-wrap">
                        <MoodIcon className="w-3.5 h-3.5 stroke-[1.75] text-[var(--ember-text)]" />
                        <span className="text-[11px] font-medium text-[var(--text-2)]">
                          {moodInfo.label}
                        </span>
                        <span aria-hidden="true" className="text-[var(--text-3)]">·</span>
                        <span className="text-[11px] font-medium text-[var(--ember-text)]">
                          {ENTRY_TYPE_LABELS[entry.entryType]}
                        </span>
                        <span aria-hidden="true" className="text-[var(--text-3)]">·</span>
                        <span className="text-[11px] font-mono tabular-nums text-[var(--text-2)]">
                          {entry.dateStr}
                        </span>
                      </div>
                      {entry.title && (
                        <h4 className="text-sm font-semibold text-[var(--text)] mt-1">
                          {entry.title}
                        </h4>
                      )}
                    </div>

                    <div className="flex items-center gap-1 shrink-0 flex-wrap">
                      <button
                        type="button"
                        onClick={() => setReadingEntry(entry)}
                        aria-label={`Open journal entry ${entry.title || entry.dateStr}`}
                        className="min-h-[44px] px-2.5 py-1.5 rounded-lg bg-[var(--surface)] border border-[var(--line)] text-xs font-medium text-[var(--text)] hover:border-[var(--line-strong)] flex items-center gap-1"
                      >
                        <Eye className="w-3.5 h-3.5 stroke-[1.75]" />
                        <span>Open</span>
                      </button>

                      {!entry.deletedAtUtc && (
                        <>
                          <button
                            type="button"
                            onClick={() => handleStartEdit(entry)}
                            aria-label={`Edit journal entry ${entry.title || entry.dateStr}`}
                            className="min-h-[44px] px-2.5 py-1.5 rounded-lg bg-[var(--surface)] border border-[var(--line)] text-xs font-medium text-[var(--text)] hover:border-[var(--line-strong)] flex items-center gap-1"
                          >
                            <Edit3 className="w-3.5 h-3.5 stroke-[1.75]" />
                            <span>Edit</span>
                          </button>

                          <button
                            type="button"
                            onClick={() => handleArchiveToggle(entry, !entry.archivedAtUtc)}
                            aria-label={
                              entry.archivedAtUtc
                                ? `Unarchive entry ${entry.title || entry.dateStr}`
                                : `Archive entry ${entry.title || entry.dateStr}`
                            }
                            className="min-w-[44px] min-h-[44px] px-2 py-1.5 rounded-lg bg-[var(--surface)] border border-[var(--line)] text-[var(--text-2)] hover:text-[var(--text)] flex items-center justify-center"
                            title={entry.archivedAtUtc ? 'Restore from Archive' : 'Archive'}
                          >
                            {entry.archivedAtUtc ? (
                              <ArchiveRestore className="w-3.5 h-3.5 stroke-[1.75]" />
                            ) : (
                              <Archive className="w-3.5 h-3.5 stroke-[1.75]" />
                            )}
                          </button>

                          {confirmTrashId === entry.id ? (
                            <div className="flex items-center gap-1">
                              <button
                                type="button"
                                onClick={() => handleMoveToTrash(entry.id)}
                                className="min-h-[44px] px-2.5 py-1.5 rounded-lg bg-[var(--surface)] border border-[var(--danger)] text-xs font-semibold text-[var(--danger)]"
                              >
                                Move to Trash
                              </button>
                              <button
                                type="button"
                                onClick={() => setConfirmTrashId(null)}
                                className="min-h-[44px] px-2 text-xs text-[var(--text-2)]"
                              >
                                Cancel
                              </button>
                            </div>
                          ) : (
                            <button
                              type="button"
                              onClick={() => setConfirmTrashId(entry.id)}
                              aria-label={`Delete journal entry ${entry.title || entry.dateStr}`}
                              className="min-w-[44px] min-h-[44px] px-2 py-1.5 rounded-lg bg-[var(--surface)] border border-[var(--line)] text-[var(--text-2)] hover:text-[var(--danger)] flex items-center justify-center"
                              title="Move to Trash"
                            >
                              <Trash2 className="w-3.5 h-3.5 stroke-[1.75]" />
                            </button>
                          )}
                        </>
                      )}

                      {entry.deletedAtUtc && (
                        <>
                          <button
                            type="button"
                            onClick={() => handleRestoreFromTrash(entry.id)}
                            className="min-h-[44px] px-2.5 py-1.5 rounded-lg bg-[var(--surface)] border border-[var(--ok)]/40 text-xs font-medium text-[var(--ok)] flex items-center gap-1"
                          >
                            <RotateCcw className="w-3.5 h-3.5 stroke-[1.75]" />
                            <span>Restore</span>
                          </button>
                          {confirmPurgeId === entry.id ? (
                            <div className="flex items-center gap-1">
                              <button
                                type="button"
                                onClick={() => handlePurgeForever(entry.id)}
                                className="min-h-[44px] px-2.5 py-1.5 rounded-lg bg-[var(--surface)] border border-[var(--danger)] text-xs font-semibold text-[var(--danger)]"
                              >
                                Confirm Purge
                              </button>
                              <button
                                type="button"
                                onClick={() => setConfirmPurgeId(null)}
                                className="min-h-[44px] px-2 text-xs text-[var(--text-2)]"
                              >
                                Cancel
                              </button>
                            </div>
                          ) : (
                            <button
                              type="button"
                              onClick={() => setConfirmPurgeId(entry.id)}
                              className="min-h-[44px] px-2.5 py-1.5 rounded-lg bg-[var(--surface)] border border-[var(--line)] text-xs font-medium text-[var(--danger)]"
                            >
                              Delete Forever
                            </button>
                          )}
                        </>
                      )}
                    </div>
                  </div>

                  <p className="text-xs text-[var(--text)] whitespace-pre-line line-clamp-4 leading-relaxed">
                    {entry.body}
                  </p>

                  {resolvedLinks.length > 0 && (
                    <div className="flex flex-wrap gap-1.5 pt-1">
                      {resolvedLinks.map(link => (
                        <button
                          key={`${link.targetType}:${link.targetId}`}
                          type="button"
                          disabled={!link.exists}
                          onClick={() => handleOpenLinkTarget(link)}
                          className={`min-h-[36px] text-[11px] font-medium px-2.5 py-1 rounded-md border flex items-center gap-1.5 ${
                            link.exists
                              ? 'bg-[var(--ember-soft)] text-[var(--ember-text)] border-[var(--ember)]/30 hover:opacity-90'
                              : 'bg-[var(--surface)] text-[var(--text-2)] border-[var(--line)] opacity-75 cursor-default'
                          }`}
                        >
                          <Clock className="w-3 h-3 stroke-[1.75]" />
                          <span>
                            {LINK_TYPE_LABELS[link.targetType]}: {link.resolvedTitle}
                          </span>
                        </button>
                      ))}
                    </div>
                  )}

                  {entry.tags.length > 0 && (
                    <div className="flex flex-wrap gap-1.5 pt-0.5">
                      {entry.tags.map((tag, i) => (
                        <button
                          key={`${tag}-${i}`}
                          type="button"
                          onClick={() => setFilters(prev => ({ ...prev, tag }))}
                          className="text-[10px] px-2 py-0.5 rounded-md bg-[var(--surface)] text-[var(--text-2)] hover:text-[var(--text)] border border-[var(--line)] font-medium"
                        >
                          {tag}
                        </button>
                      ))}
                    </div>
                  )}
                </article>
              );
            })}
          </div>
        )}
      </div>

      {/* Entry Reader Modal */}
      {readingEntry && (
        <div
          role="dialog"
          aria-modal="true"
          aria-label={readingEntry.title || `Journal Entry ${readingEntry.dateStr}`}
          className="fixed inset-0 z-50 bg-[var(--modal-backdrop)] flex items-center justify-center p-4"
        >
          <div className="w-full max-w-xl max-h-[88vh] rounded-xl bg-[var(--surface)] border border-[var(--line)] p-5 flex flex-col gap-3 overflow-hidden">
            <div className="flex items-start justify-between gap-2 pb-2.5 border-b border-[var(--line)]">
              <div className="min-w-0">
                <div className="text-[11px] font-mono tabular-nums text-[var(--text-2)] flex items-center gap-2 flex-wrap">
                  <Calendar className="w-3.5 h-3.5" />
                  <span>{formatJournalTimestampLocal(readingEntry.createdAtUtc)}</span>
                  <span>·</span>
                  <span>{ENTRY_TYPE_LABELS[readingEntry.entryType]}</span>
                </div>
                <h3 className="text-base font-semibold text-[var(--text)] mt-1">
                  {readingEntry.title || `${(MOOD_LEVELS[readingEntry.mood] || MOOD_LEVELS[3]).label} Reflection (${readingEntry.dateStr})`}
                </h3>
              </div>

              <button
                type="button"
                aria-label="Close journal reader"
                onClick={() => setReadingEntry(null)}
                className="min-w-[44px] min-h-[44px] rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-[var(--text-2)] flex items-center justify-center"
              >
                <X className="w-4 h-4 stroke-[1.75]" />
              </button>
            </div>

            <div className="flex-1 overflow-y-auto pr-1 text-xs text-[var(--text)] whitespace-pre-line leading-relaxed">
              {readingEntry.body}
            </div>

            {resolveJournalLinks(readingEntry.links, state).length > 0 && (
              <div className="flex flex-wrap gap-1.5 pt-2 border-t border-[var(--line)]">
                {resolveJournalLinks(readingEntry.links, state).map(link => (
                  <button
                    key={`${link.targetType}:${link.targetId}`}
                    type="button"
                    disabled={!link.exists}
                    onClick={() => {
                      setReadingEntry(null);
                      handleOpenLinkTarget(link);
                    }}
                    className="min-h-[40px] px-3 py-1.5 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--ember-text)] font-medium"
                  >
                    {LINK_TYPE_LABELS[link.targetType]}: {link.resolvedTitle}
                  </button>
                ))}
              </div>
            )}

            {readingEntry.rewriteOriginalBody && (
              <div className="p-2.5 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] flex items-center justify-between gap-2 flex-wrap text-xs">
                <span className="text-[var(--text-2)]">
                  Includes approved AI rewrite ({readingEntry.rewriteProviderLabel || 'Cloud AI'})
                </span>
                <button
                  type="button"
                  onClick={() => {
                    const orig = readingEntry.rewriteOriginalBody;
                    if (!orig) return;
                    soundManager.playChime('click');
                    updateJournalEntryContent(readingEntry.id, { text: orig });
                    const nextStore = upsertJournalEntryMetadata(readingEntry.id, {
                      rewriteOriginalBody: null,
                      rewriteProviderLabel: null,
                    });
                    setHubStore(nextStore);
                    setReadingEntry(prev =>
                      prev
                        ? {
                            ...prev,
                            body: orig,
                            rewriteOriginalBody: null,
                            rewriteProviderLabel: null,
                          }
                        : null
                    );
                    if (editingEntryId === readingEntry.id) setEntryText(orig);
                    showToast('Restored pre-rewrite original journal text.');
                  }}
                  className="min-h-[40px] px-3 py-1 rounded-lg bg-[var(--surface)] border border-[var(--line)] font-medium text-[var(--ember-text)] flex items-center gap-1"
                >
                  <RotateCcw className="w-3.5 h-3.5" />
                  <span>Restore Original Before Rewrite</span>
                </button>
              </div>
            )}

            <div className="flex items-center justify-end gap-2 pt-2 border-t border-[var(--line)] flex-wrap">
              {!readingEntry.deletedAtUtc && (
                <button
                  type="button"
                  onClick={() => {
                    const selected =
                      typeof window !== 'undefined' ? window.getSelection()?.toString().trim() || '' : '';
                    if (selected) {
                      const idx = readingEntry.body.indexOf(selected);
                      if (idx >= 0) {
                        soundManager.playChime('click');
                        setSelectionRange({ start: idx, end: idx + selected.length });
                        setRewriteTargetEntryId(readingEntry.id);
                        setRewriteTargetBody(readingEntry.body);
                        setRewriteModalOpen(true);
                        return;
                      }
                    }
                    handleStartEdit(readingEntry);
                    showToast('Highlight text in the editor, then tap AI Rewrite Selection.');
                  }}
                  className="min-h-[44px] px-3.5 py-2 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs font-medium text-[var(--text)] flex items-center gap-1.5"
                >
                  <Edit3 className="w-3.5 h-3.5 stroke-[1.75] text-[var(--ember-text)]" />
                  <span>AI Rewrite Selection</span>
                </button>
              )}
              {!readingEntry.deletedAtUtc && (
                <button
                  type="button"
                  onClick={() => handleStartEdit(readingEntry)}
                  className="min-h-[44px] px-4 py-2 rounded-lg bg-[var(--primary)] text-[var(--on-primary)] text-xs font-semibold flex items-center gap-1.5"
                >
                  <Edit3 className="w-3.5 h-3.5 stroke-[1.75]" />
                  <span>Edit Entry</span>
                </button>
              )}
              <button
                type="button"
                onClick={() => setReadingEntry(null)}
                className="min-h-[44px] px-4 py-2 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs font-medium text-[var(--text)]"
              >
                Close
              </button>
            </div>
          </div>
        </div>
      )}

      {/* Selected-Text AI Rewrite Modal */}
      <JournalSelectionRewriteModal
        isOpen={rewriteModalOpen}
        entryId={rewriteTargetEntryId}
        fullBody={rewriteTargetBody}
        selectionStart={selectionRange.start}
        selectionEnd={selectionRange.end}
        onClose={() => setRewriteModalOpen(false)}
        onApproveApply={(preview: JournalRewritePreview) => {
          soundManager.playChime('success');
          if (preview.entryId) {
            const target = state.jr.find(j => j.id === preview.entryId);
            if (target) {
              const existingOrig = hubStore.metadataById[preview.entryId]?.rewriteOriginalBody;
              const nextStore = upsertJournalEntryMetadata(preview.entryId, {
                rewriteOriginalBody: existingOrig ?? target.t,
                rewriteProviderLabel: preview.providerLabel,
              });
              setHubStore(nextStore);
              updateJournalEntryContent(preview.entryId, { text: preview.mergedFullBody });
              if (readingEntry?.id === preview.entryId) {
                setReadingEntry(prev =>
                  prev
                    ? {
                        ...prev,
                        body: preview.mergedFullBody,
                        rewriteOriginalBody: existingOrig ?? target.t,
                        rewriteProviderLabel: preview.providerLabel,
                      }
                    : null
                );
              }
            }
          }
          if (!preview.entryId || editingEntryId === preview.entryId) {
            setEntryText(preview.mergedFullBody);
          }
          setRewriteModalOpen(false);
          showToast('Selected journal passage updated (original preserved).');
        }}
      />
    </div>
  );
};
