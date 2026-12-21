import React, { useEffect, useMemo, useRef, useState } from 'react';
import {
  ArrowRight,
  BookOpen,
  Brain,
  Check,
  Clock,
  Compass,
  Copy,
  Grid2x2,
  Inbox,
  Pause,
  Play,
  RotateCcw,
  Scale,
  Search,
  Sparkles,
  Wind,
  X,
} from 'lucide-react';
import {
  DEFAULT_DECISION_DRAFT,
  DEFAULT_MATRIX_ITEMS,
  LIFE_SKILL_PLAYBOOKS,
  PLAYBOOK_CATEGORIES,
  sanitizeDecisionDraft,
  sanitizeMatrixItems,
  sanitizePlaybookChecks,
  type PersistedMatrixItem,
  type PlaybookCategoryId,
} from '../data/lifeSkillsPlaybook';
import { useAppStore } from '../store/AppStore';
import { findTimelineGaps, todayStr } from '../engines/scienceAndSky';
import { readGuardedLocalStorageJson } from '../engines/stateSanitizer';
import { nextMonotonicId } from '../engines/actionValidationEngine';
import { useDialogEscape } from './useDialogA11y';
import type { TimeBlockEnergy } from '../types';

export type ToolkitTabId = 'dump' | 'matrix' | 'reset' | 'decide' | 'playbook';

type MatrixItem = PersistedMatrixItem;

const MATRIX_STORAGE_KEY = 'cairn_toolkit_matrix_v1';
const DECISION_STORAGE_KEY = 'cairn_toolkit_decision_v1';
const PLAYBOOK_CHECKS_KEY = 'cairn_playbook_checks_v1';

function writeJsonStorage(key: string, value: unknown): void {
  try {
    window.localStorage.setItem(key, JSON.stringify(value));
  } catch {
    // Ignore storage quota or restricted-mode errors gracefully
  }
}

interface ResetPreset {
  id: string;
  mood: string;
  subtitle: string;
  minutes: number;
  category: string;
  steps: string[];
}

const RESET_PRESETS: ResetPreset[] = [
  {
    id: 'scattered',
    mood: 'Scattered',
    subtitle: 'Too many open loops',
    minutes: 3,
    category: 'systems',
    steps: [
      'Close every tab except one single scratch note.',
      'Write the 3 loudest thoughts pulling at your attention.',
      'Pick ONE 15-minute next physical action and hide the other two.',
    ],
  },
  {
    id: 'foggy',
    mood: 'Foggy',
    subtitle: 'Low mental clarity',
    minutes: 4,
    category: 'health',
    steps: [
      'Stand up, drink a full glass of cool water.',
      'Look toward the furthest horizon or window for 30 seconds.',
      'Roll shoulders slowly and take 10 crisp nasal breaths.',
    ],
  },
  {
    id: 'wired',
    mood: 'Wired',
    subtitle: 'Tense or rushing',
    minutes: 3,
    category: 'rest',
    steps: [
      'Drop your jaw and soften the space between your brows.',
      'Do 5 physiological sighs (double inhale nose, long slow exhale).',
      'Lower your work pace by 20% for the next block.',
    ],
  },
  {
    id: 'heavy',
    mood: 'Heavy',
    subtitle: 'Stuck or resisting',
    minutes: 2,
    category: 'relationships',
    steps: [
      'Name the feeling neutrally: "Starting feels heavy right now."',
      'Shrink the target to an embarrassingly easy 5-minute version.',
      'Promise yourself permission to stop after the timer chimes.',
    ],
  },
  {
    id: 'steady',
    mood: 'Steady',
    subtitle: 'Ready to deepen',
    minutes: 2,
    category: 'deep-work',
    steps: [
      'Silence notifications for the next focus sprint.',
      'State the exact finished artifact you want to hold in 45 minutes.',
      'Place one hand on desk, exhale, and begin immediately.',
    ],
  },
];

const DECISION_CRITERIA = [
  { id: 'energy', label: 'Energy & joy', weight: 1 },
  { id: 'growth', label: 'Long-term growth', weight: 1.3 },
  { id: 'values', label: 'Fits my values', weight: 1.2 },
  { id: 'reversible', label: 'Easy to adjust later', weight: 0.9 },
] as const;

function inferQuickBlockMeta(line: string): { category: string; energy: TimeBlockEnergy; durationMinutes: number } {
  const lower = line.toLowerCase();
  if (/walk|gym|run|stretch|water|meal|workout|yoga|mobility/.test(lower)) {
    return { category: 'health', energy: 'calm', durationMinutes: 30 };
  }
  if (/read|study|learn|course|review|notes|feynman|book/.test(lower)) {
    return { category: 'learning', energy: 'steady', durationMinutes: 30 };
  }
  if (/call|text|email|friend|mom|dad|family|thank|gift|check.?in/.test(lower)) {
    return { category: 'relationships', energy: 'calm', durationMinutes: 20 };
  }
  if (/nap|rest|journal|reflect|wind|sleep|meditat|breath/.test(lower)) {
    return { category: 'rest', energy: 'calm', durationMinutes: 20 };
  }
  if (/plan|budget|clean|organize|tidy|admin|pay|taxes|invoice/.test(lower)) {
    return { category: 'systems', energy: 'steady', durationMinutes: 25 };
  }
  return { category: 'deep-work', energy: 'deep', durationMinutes: 45 };
}

export const RealLifeToolkitModal: React.FC<{
  open: boolean;
  initialTab?: ToolkitTabId;
  initialPlaybookId?: string;
  onClose: () => void;
  onJumpToTimeline?: () => void;
}> = ({ open, initialTab = 'dump', initialPlaybookId, onClose, onJumpToTimeline }) => {
  const { state, createTimeBlock, addLearnedItem, saveJournalEntry, showToast } = useAppStore();
  useDialogEscape(open, onClose);
  const [tab, setTab] = useState<ToolkitTabId>(initialTab);
  const today = todayStr();

  // Playbook browsing & step check-offs
  const [pbCategory, setPbCategory] = useState<'all' | PlaybookCategoryId>('all');
  const [pbQuery, setPbQuery] = useState('');
  const [activePlaybookId, setActivePlaybookId] = useState<string>(
    initialPlaybookId ?? LIFE_SKILL_PLAYBOOKS[0].id
  );
  const [initialPbLoad] = useState(() => readGuardedLocalStorageJson(PLAYBOOK_CHECKS_KEY));
  const [pbChecks, setPbChecks] = useState<Record<string, boolean>>(() =>
    sanitizePlaybookChecks(initialPbLoad.value)
  );
  const skipFirstPbWrite = useRef(initialPbLoad.corrupt);

  useEffect(() => {
    if (open) {
      setTab(initialTab);
      if (initialPlaybookId) {
        setActivePlaybookId(initialPlaybookId);
        setPbCategory('all');
        setPbQuery('');
      }
    }
  }, [open, initialTab, initialPlaybookId]);

  useEffect(() => {
    if (skipFirstPbWrite.current) {
      skipFirstPbWrite.current = false;
      return;
    }
    writeJsonStorage(PLAYBOOK_CHECKS_KEY, pbChecks);
  }, [pbChecks]);

  // 1. Brain Dump state
  const [dumpText, setDumpText] = useState('');
  const [dumpDestination, setDumpDestination] = useState<'inbox' | 'auto_slot'>('inbox');
  const dumpLines = useMemo(
    () =>
      dumpText
        .split('\n')
        .map((l) => l.replace(/^[-*•\d.)\s]+/, '').trim())
        .filter((l) => l.length > 0)
        .slice(0, 12),
    [dumpText]
  );

  // 2. Eisenhower 2×2 Matrix (persisted safely in localStorage)
  const [matrixInput, setMatrixInput] = useState('');
  const [matrixQuad, setMatrixQuad] = useState<MatrixItem['quadrant']>('do');
  const [initialMatrixLoad] = useState(() => readGuardedLocalStorageJson(MATRIX_STORAGE_KEY));
  const [matrixItems, setMatrixItems] = useState<MatrixItem[]>(() =>
    initialMatrixLoad.value ? sanitizeMatrixItems(initialMatrixLoad.value) : DEFAULT_MATRIX_ITEMS
  );
  const skipFirstMatrixWrite = useRef(initialMatrixLoad.corrupt);

  useEffect(() => {
    if (skipFirstMatrixWrite.current) {
      skipFirstMatrixWrite.current = false;
      return;
    }
    writeJsonStorage(MATRIX_STORAGE_KEY, matrixItems);
  }, [matrixItems]);

  // 3. State Reset timer
  const [selectedResetId, setSelectedResetId] = useState('scattered');
  const selectedReset = RESET_PRESETS.find((p) => p.id === selectedResetId) ?? RESET_PRESETS[0];
  const [resetSeconds, setResetSeconds] = useState(selectedReset.minutes * 60);
  const [resetRunning, setResetRunning] = useState(false);

  useEffect(() => {
    setResetRunning(false);
    setResetSeconds(selectedReset.minutes * 60);
  }, [selectedResetId, selectedReset.minutes]);

  useEffect(() => {
    if (!resetRunning || !open) return;
    const id = window.setInterval(() => {
      setResetSeconds((s) => {
        if (s <= 1) {
          setResetRunning(false);
          showToast('Reset complete — step back in gently.');
          return 0;
        }
        return s - 1;
      });
    }, 1000);
    return () => window.clearInterval(id);
  }, [resetRunning, open, showToast]);

  // 4. 5-Min Decision Matrix (persisted safely in localStorage)
  const [initialDecisionLoad] = useState(() => readGuardedLocalStorageJson(DECISION_STORAGE_KEY));
  const [initialDecision] = useState(() => sanitizeDecisionDraft(initialDecisionLoad.value));
  const [decTitle, setDecTitle] = useState(initialDecision.decTitle || DEFAULT_DECISION_DRAFT.decTitle);
  const [optA, setOptA] = useState(initialDecision.optA);
  const [optB, setOptB] = useState(initialDecision.optB);
  const [scoresA, setScoresA] = useState<Record<string, number>>(initialDecision.scoresA);
  const [scoresB, setScoresB] = useState<Record<string, number>>(initialDecision.scoresB);
  const skipFirstDecisionWrite = useRef(initialDecisionLoad.corrupt);

  useEffect(() => {
    if (skipFirstDecisionWrite.current) {
      skipFirstDecisionWrite.current = false;
      return;
    }
    writeJsonStorage(DECISION_STORAGE_KEY, { decTitle, optA, optB, scoresA, scoresB });
  }, [decTitle, optA, optB, scoresA, scoresB]);

  useEffect(() => {
    if (initialPbLoad.corrupt || initialMatrixLoad.corrupt || initialDecisionLoad.corrupt) {
      showToast('Some saved toolkit data was unreadable and backed up before resetting.');
    }
  }, [initialPbLoad.corrupt, initialMatrixLoad.corrupt, initialDecisionLoad.corrupt, showToast]);

  const totalA = DECISION_CRITERIA.reduce((sum, c) => sum + (scoresA[c.id] ?? 3) * c.weight, 0);
  const totalB = DECISION_CRITERIA.reduce((sum, c) => sum + (scoresB[c.id] ?? 3) * c.weight, 0);
  const sumAB = Math.max(1, totalA + totalB);
  const pctA = Math.round((totalA / sumAB) * 100);
  const isNearTie = Math.abs(totalA - totalB) < 0.5;
  const winnerOptionName = isNearTie ? `Test ${optA} vs ${optB}` : totalA > totalB ? optA : optB;
  const winnerLabel = isNearTie ? 'Near tie — run a small 48h test' : winnerOptionName;

  const filteredPlaybooks = useMemo(() => {
    const q = pbQuery.trim().toLowerCase();
    return LIFE_SKILL_PLAYBOOKS.filter((pb) => {
      if (pbCategory !== 'all' && pb.category !== pbCategory) return false;
      if (!q) return true;
      return `${pb.title} ${pb.whenToUse} ${pb.steps.join(' ')} ${pb.scripts.map((s) => s.text).join(' ')}`
        .toLowerCase()
        .includes(q);
    });
  }, [pbCategory, pbQuery]);

  const activePlaybook =
    filteredPlaybooks.find((p) => p.id === activePlaybookId) ??
    filteredPlaybooks[0] ??
    LIFE_SKILL_PLAYBOOKS.find((p) => p.id === activePlaybookId) ??
    LIFE_SKILL_PLAYBOOKS[0];

  if (!open) return null;

  const handleSendDump = () => {
    if (dumpLines.length === 0) return;
    const gaps = findTimelineGaps(state.timeBlocks, today, state.circadianConfig, 20);
    let gapIdx = 0;

    for (const line of dumpLines) {
      const meta = inferQuickBlockMeta(line);
      const slot = dumpDestination === 'auto_slot' ? gaps[gapIdx] : undefined;
      if (slot) gapIdx++;
      createTimeBlock({
        title: line,
        date: today,
        scheduledTime: slot?.startTime,
        durationMinutes: meta.durationMinutes,
        category: meta.category,
        energy: meta.energy,
        inTimeline: Boolean(slot),
      });
    }
    setDumpText('');
    showToast(
      `Captured ${dumpLines.length} ${dumpLines.length === 1 ? 'task' : 'tasks'} into ${
        dumpDestination === 'auto_slot' ? 'your day' : 'Ready to place'
      }`
    );
    onClose();
    onJumpToTimeline?.();
  };

  const handleAddMatrixItem = () => {
    const trimmed = matrixInput.trim();
    if (!trimmed) return;
    setMatrixItems((prev) => [{ id: nextMonotonicId('mx'), text: trimmed, quadrant: matrixQuad }, ...prev]);
    setMatrixInput('');
  };

  const handlePromoteMatrixToBlock = (item: MatrixItem) => {
    const meta = inferQuickBlockMeta(item.text);
    const gaps = findTimelineGaps(state.timeBlocks, today, state.circadianConfig, 20);
    createTimeBlock({
      title: item.text,
      date: today,
      scheduledTime: item.quadrant === 'do' ? gaps[0]?.startTime : undefined,
      durationMinutes: meta.durationMinutes,
      category: meta.category,
      energy: meta.energy,
      inTimeline: item.quadrant === 'do' && Boolean(gaps[0]),
    });
    setMatrixItems((prev) => prev.filter((x) => x.id !== item.id));
    showToast(
      item.quadrant === 'do' && gaps[0]
        ? `Scheduled '${item.text}' at ${gaps[0].startTime}`
        : `Sent '${item.text}' to Ready to place`
    );
  };

  const handleSaveDecision = () => {
    const question = decTitle.trim() || `${optA} vs ${optB}`;
    saveJournalEntry({
      d: today,
      m: 4,
      emotionLabels: ['Focused'],
      type: 'daily_reflection',
      t: `Decision check: "${question}" — ${optA} (${totalA.toFixed(1)}) vs ${optB} (${totalB.toFixed(
        1
      )}). Leaning: ${winnerLabel}.`,
      tags: ['decision', 'clarity'],
      linkedEntityLabels: [],
      folder: 'active',
    });
    showToast('Saved decision clarity note to Reflect');
    setDecTitle('');
  };

  const handleScheduleDecision = () => {
    const title = decTitle.trim() ? `${decTitle.trim()}: ${winnerOptionName}` : winnerOptionName;
    const gaps = findTimelineGaps(state.timeBlocks, today, state.circadianConfig, 25);
    createTimeBlock({
      title,
      date: today,
      scheduledTime: gaps[0]?.startTime,
      durationMinutes: 30,
      category: 'deep-work',
      energy: 'steady',
      inTimeline: Boolean(gaps[0]),
    });
    showToast(
      gaps[0] ? `Scheduled '${title}' at ${gaps[0].startTime}` : `Added '${title}' to Ready to place`
    );
    onClose();
    onJumpToTimeline?.();
  };

  const handleCopyScript = (text: string) => {
    if (navigator.clipboard?.writeText) {
      navigator.clipboard
        .writeText(text)
        .then(() => showToast('Copied script to clipboard'))
        .catch(() => showToast('Select the script text to copy'));
      return;
    }
    showToast('Select the script text to copy');
  };

  const handleSchedulePlaybook = (pb: (typeof LIFE_SKILL_PLAYBOOKS)[number]) => {
    const gaps = findTimelineGaps(state.timeBlocks, today, state.circadianConfig, pb.durationMinutes);
    createTimeBlock({
      title: pb.title,
      date: today,
      scheduledTime: gaps[0]?.startTime,
      durationMinutes: Math.max(15, pb.durationMinutes),
      category: pb.blockCategory,
      energy: 'calm',
      inTimeline: Boolean(gaps[0]),
    });
    showToast(
      gaps[0]
        ? `Scheduled '${pb.title}' at ${gaps[0].startTime}`
        : `Added '${pb.title}' to Ready to place`
    );
  };

  const handleSavePlaybookRecall = (pb: (typeof LIFE_SKILL_PLAYBOOKS)[number]) => {
    addLearnedItem(pb.title, pb.whenToUse, pb.recallPrompt, pb.recallAnswer, pb.pillarId, 'Life Skill');
    showToast(`Saved '${pb.title}' to Feynman Recall`);
  };

  const tabs: Array<{ id: ToolkitTabId; label: string; icon: React.ComponentType<{ className?: string }> }> = [
    { id: 'playbook', label: 'Playbook', icon: BookOpen },
    { id: 'dump', label: 'Dump', icon: Brain },
    { id: 'matrix', label: '2×2 Sort', icon: Grid2x2 },
    { id: 'reset', label: 'Reset', icon: Wind },
    { id: 'decide', label: 'Decide', icon: Scale },
  ];

  const resetTotal = selectedReset.minutes * 60;
  const resetPct = Math.max(0, Math.min(100, ((resetTotal - resetSeconds) / Math.max(1, resetTotal)) * 100));

  return (
    <div
      className="fixed inset-0 z-50 flex items-end justify-center bg-black/45 p-0 backdrop-blur-[2px] sm:items-center sm:p-4"
      onClick={(e) => {
        if (e.target === e.currentTarget) onClose();
      }}
    >
      <div
        role="dialog"
        aria-modal="true"
        aria-label="Practical Life Toolkit"
        tabIndex={-1}
        className="flex max-h-[90vh] w-full max-w-3xl flex-col overflow-hidden rounded-t-[20px] border border-[var(--line-strong)] bg-[var(--surface)] shadow-2xl sm:rounded-[20px]"
      >
        {/* Header */}
        <div className="flex items-start justify-between gap-3 border-b border-[var(--line)] px-5 py-4">
          <div className="flex items-center gap-2.5">
            <span
              className="flex h-9 w-9 items-center justify-center rounded-xl border"
              style={{
                backgroundColor: 'var(--cat-mind-soft)',
                borderColor: 'var(--cat-mind-border)',
                color: 'var(--cat-mind)',
              }}
            >
              <Compass className="h-4 w-4" />
            </span>
            <div>
              <h2 className="font-display text-lg font-semibold leading-tight text-[var(--text)]">
                Life Toolkit
              </h2>
              <p className="text-xs text-[var(--text-2)]">
                Quiet offline tools to clear your head, prioritize, reset, and decide.
              </p>
            </div>
          </div>
          <button
            type="button"
            onClick={onClose}
            aria-label="Close Life Toolkit"
            className="flex h-9 w-9 items-center justify-center rounded-lg border border-[var(--line)] bg-[var(--surface-sunken)] text-[var(--text-2)] hover:text-[var(--text)]"
          >
            <X className="h-4 w-4" />
          </button>
        </div>

        {/* Segmented Tabs */}
        <div className="border-b border-[var(--line)] bg-[var(--surface-sunken)]/55 px-3 py-2.5 sm:px-4">
          <div className="grid grid-cols-5 gap-1 rounded-[var(--radius-ctrl)] bg-[var(--surface-sunken)] p-1">
            {tabs.map((item) => {
              const Icon = item.icon;
              const active = tab === item.id;
              return (
                <button
                  key={item.id}
                  type="button"
                  onClick={() => setTab(item.id)}
                  className={`flex min-h-[38px] items-center justify-center gap-1.5 rounded-[calc(var(--radius-ctrl)-3px)] px-2 text-xs font-semibold transition-all ${
                    active
                      ? 'bg-[var(--surface)] text-[var(--text)] shadow-sm'
                      : 'text-[var(--text-2)] hover:text-[var(--text)]'
                  }`}
                >
                  <Icon className="h-3.5 w-3.5 shrink-0" />
                  <span className="truncate">{item.label}</span>
                </button>
              );
            })}
          </div>
        </div>

        {/* Body */}
        <div className="flex-1 space-y-4 overflow-y-auto p-4 pb-6 sm:p-5">
          {tab === 'dump' && (
            <div className="space-y-4">
              <p className="text-xs leading-relaxed text-[var(--text-2)]">
                Put every stray task or worry on its own line. Cairn gently guesses the category and duration so you can place them cleanly onto your day canvas.
              </p>

              <textarea
                value={dumpText}
                onChange={(e) => setDumpText(e.target.value)}
                rows={5}
                placeholder={'Walk outside for 20 minutes\nDraft project outline\nCall mom to check in\nOrganize weekly budget\nRead 25 pages before sleep'}
                className="w-full rounded-xl border border-[var(--line-strong)] bg-[var(--surface-sunken)]/60 p-3.5 text-sm leading-relaxed text-[var(--text)] placeholder:text-[var(--text-3)]"
              />

              {dumpLines.length > 0 && (
                <div className="space-y-1.5 rounded-xl border border-[var(--line)] bg-[var(--surface-sunken)]/40 p-3">
                  <p className="text-xs font-semibold text-[var(--text)]">
                    Ready to capture ({dumpLines.length})
                  </p>
                  <div className="space-y-1">
                    {dumpLines.map((line, i) => {
                      const meta = inferQuickBlockMeta(line);
                      return (
                        <div key={`${line}-${i}`} className="flex items-center justify-between gap-2 text-xs">
                          <span className="truncate text-[var(--text)]">{line}</span>
                          <span className="font-mono-num shrink-0 text-[11px] text-[var(--text-2)]">
                            {meta.durationMinutes}m · {meta.category.replace('-', ' ')}
                          </span>
                        </div>
                      );
                    })}
                  </div>
                </div>
              )}

              <div className="flex flex-wrap items-center justify-between gap-3">
                <div className="inline-flex rounded-[var(--radius-ctrl)] bg-[var(--surface-sunken)] p-1 text-xs">
                  <button
                    type="button"
                    onClick={() => setDumpDestination('inbox')}
                    className={`flex min-h-[34px] items-center gap-1.5 rounded-md px-3 font-semibold ${
                      dumpDestination === 'inbox' ? 'bg-[var(--surface)] text-[var(--text)] shadow-sm' : 'text-[var(--text-2)]'
                    }`}
                  >
                    <Inbox className="h-3.5 w-3.5" /> Inbox tray
                  </button>
                  <button
                    type="button"
                    onClick={() => setDumpDestination('auto_slot')}
                    className={`flex min-h-[34px] items-center gap-1.5 rounded-md px-3 font-semibold ${
                      dumpDestination === 'auto_slot' ? 'bg-[var(--surface)] text-[var(--text)] shadow-sm' : 'text-[var(--text-2)]'
                    }`}
                  >
                    <Clock className="h-3.5 w-3.5" /> Auto-fit today
                  </button>
                </div>

                <button
                  type="button"
                  disabled={dumpLines.length === 0}
                  onClick={handleSendDump}
                  className="inline-flex min-h-[42px] items-center gap-1.5 rounded-[var(--radius-ctrl)] bg-[var(--ember)] px-4 text-xs font-semibold text-[var(--on-ember)] disabled:opacity-45"
                >
                  Capture {dumpLines.length || ''} to Time Blocking
                  <ArrowRight className="h-3.5 w-3.5" />
                </button>
              </div>
            </div>
          )}

          {tab === 'matrix' && (
            <div className="space-y-4">
              <div className="flex flex-wrap gap-2">
                <input
                  type="text"
                  value={matrixInput}
                  onChange={(e) => setMatrixInput(e.target.value)}
                  onKeyDown={(e) => {
                    if (e.key === 'Enter') handleAddMatrixItem();
                  }}
                  placeholder="Add something competing for your attention..."
                  className="min-h-[40px] flex-1 rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface-sunken)]/60 px-3 text-xs"
                />
                <select
                  value={matrixQuad}
                  onChange={(e) => setMatrixQuad(e.target.value as MatrixItem['quadrant'])}
                  aria-label="Choose priority quadrant"
                  className="min-h-[40px] rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface)] px-2.5 text-xs"
                >
                  <option value="do">Do now</option>
                  <option value="schedule">Schedule</option>
                  <option value="batch">Batch later</option>
                  <option value="drop">Let go</option>
                </select>
                <button
                  type="button"
                  onClick={handleAddMatrixItem}
                  className="min-h-[40px] rounded-[var(--radius-ctrl)] bg-[var(--primary)] px-3.5 text-xs font-semibold text-[var(--on-primary)]"
                >
                  Sort
                </button>
              </div>

              <div className="grid grid-cols-1 gap-2.5 sm:grid-cols-2">
                {(
                  [
                    { id: 'do', title: 'Do now', hint: 'Urgent & meaningful', bg: 'var(--cat-work-soft)', bd: 'var(--cat-work-border)', ink: 'var(--cat-work-ink)' },
                    { id: 'schedule', title: 'Schedule', hint: 'Important, protect time', bg: 'var(--cat-body-soft)', bd: 'var(--cat-body-border)', ink: 'var(--cat-body-ink)' },
                    { id: 'batch', title: 'Batch later', hint: 'Low-energy admin', bg: 'var(--cat-mind-soft)', bd: 'var(--cat-mind-border)', ink: 'var(--cat-mind-ink)' },
                    { id: 'drop', title: 'Let go', hint: 'Release the noise', bg: 'var(--cat-rest-soft)', bd: 'var(--cat-rest-border)', ink: 'var(--cat-rest-ink)' },
                  ] as const
                ).map((q) => {
                  const items = matrixItems.filter((it) => it.quadrant === q.id);
                  return (
                    <div
                      key={q.id}
                      style={{ backgroundColor: q.bg, borderColor: q.bd, color: q.ink }}
                      className="space-y-2 rounded-xl border p-3"
                    >
                      <div>
                        <p className="text-xs font-semibold">{q.title}</p>
                        <p className="text-[11px] opacity-75">{q.hint}</p>
                      </div>
                      {items.length === 0 ? (
                        <p className="py-2 text-[11px] opacity-60">Empty — calm space.</p>
                      ) : (
                        <div className="space-y-1.5">
                          {items.map((it) => (
                            <div
                              key={it.id}
                              className="flex items-center justify-between gap-2 rounded-lg border bg-[var(--surface)]/88 px-2.5 py-2 text-xs text-[var(--text)]"
                              style={{ borderColor: q.bd }}
                            >
                              <span className="min-w-0 flex-1 truncate">{it.text}</span>
                              {q.id === 'drop' ? (
                                <button
                                  type="button"
                                  onClick={() => setMatrixItems((prev) => prev.filter((x) => x.id !== it.id))}
                                  className="shrink-0 text-[11px] font-semibold text-[var(--text-3)] hover:text-[var(--danger)]"
                                >
                                  Clear
                                </button>
                              ) : (
                                <button
                                  type="button"
                                  onClick={() => handlePromoteMatrixToBlock(it)}
                                  className="shrink-0 rounded-md border border-[var(--line)] bg-[var(--surface-sunken)] px-2 py-0.5 text-[10px] font-semibold text-[var(--text)] hover:border-[var(--ember)]"
                                >
                                  {q.id === 'do' ? 'Slot' : 'Inbox'}
                                </button>
                              )}
                            </div>
                          ))}
                        </div>
                      )}
                    </div>
                  );
                })}
              </div>
            </div>
          )}

          {tab === 'reset' && (
            <div className="space-y-4">
              <div className="flex flex-wrap gap-1.5">
                {RESET_PRESETS.map((p) => {
                  const active = p.id === selectedResetId;
                  return (
                    <button
                      key={p.id}
                      type="button"
                      onClick={() => setSelectedResetId(p.id)}
                      className={`min-h-[36px] rounded-[var(--radius-ctrl)] border px-3 text-xs font-semibold transition-colors ${
                        active
                          ? 'border-[var(--primary)] bg-[var(--primary)] text-[var(--on-primary)]'
                          : 'border-[var(--line)] bg-[var(--surface-sunken)] text-[var(--text-2)] hover:text-[var(--text)]'
                      }`}
                    >
                      {p.mood}
                    </button>
                  );
                })}
              </div>

              <div className="rounded-2xl border border-[var(--line)] bg-[var(--surface-sunken)]/50 p-4">
                <div className="flex flex-wrap items-center justify-between gap-3">
                  <div>
                    <p className="font-display text-lg font-semibold text-[var(--text)]">
                      {selectedReset.mood} reset
                    </p>
                    <p className="text-xs text-[var(--text-2)]">
                      {selectedReset.subtitle} · {selectedReset.minutes} min gentle check-in
                    </p>
                  </div>
                  <div className="font-mono-num text-2xl font-semibold text-[var(--ember-text)]">
                    {Math.floor(resetSeconds / 60)}:{String(resetSeconds % 60).padStart(2, '0')}
                  </div>
                </div>

                <div className="mt-3 h-1.5 overflow-hidden rounded-full bg-[var(--line)]">
                  <div
                    className="h-full bg-[var(--ember)] transition-[width] duration-500"
                    style={{ width: `${resetPct}%` }}
                  />
                </div>

                <ol className="mt-4 space-y-2">
                  {selectedReset.steps.map((step, i) => (
                    <li key={i} className="flex items-start gap-2.5 text-xs leading-relaxed text-[var(--text)]">
                      <span className="font-mono-num mt-0.5 flex h-5 w-5 shrink-0 items-center justify-center rounded-md border border-[var(--line)] bg-[var(--surface)] text-[10px] font-semibold text-[var(--text-2)]">
                        {i + 1}
                      </span>
                      <span>{step}</span>
                    </li>
                  ))}
                </ol>

                <div className="mt-4 flex items-center gap-2">
                  <button
                    type="button"
                    onClick={() => setResetRunning((r) => !r)}
                    className="inline-flex min-h-[40px] flex-1 items-center justify-center gap-1.5 rounded-[var(--radius-ctrl)] bg-[var(--ember)] text-xs font-semibold text-[var(--on-ember)]"
                  >
                    {resetRunning ? <Pause className="h-3.5 w-3.5" /> : <Play className="h-3.5 w-3.5" />}
                    {resetRunning ? 'Pause' : resetSeconds === 0 ? 'Done' : 'Begin reset'}
                  </button>
                  <button
                    type="button"
                    onClick={() => {
                      setResetRunning(false);
                      setResetSeconds(selectedReset.minutes * 60);
                    }}
                    aria-label="Restart reset timer"
                    className="flex h-[40px] w-[40px] items-center justify-center rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface)] text-[var(--text-2)]"
                  >
                    <RotateCcw className="h-4 w-4" />
                  </button>
                </div>
              </div>
            </div>
          )}

          {tab === 'decide' && (
            <div className="space-y-4">
              <input
                type="text"
                value={decTitle}
                onChange={(e) => setDecTitle(e.target.value)}
                placeholder="What decision are you weighing? (e.g., Ship v1 tonight vs polish tomorrow)"
                className="min-h-[40px] w-full rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface-sunken)]/60 px-3 text-xs"
              />
              <div className="grid grid-cols-2 gap-2.5">
                <input
                  type="text"
                  value={optA}
                  onChange={(e) => setOptA(e.target.value)}
                  className="min-h-[38px] rounded-[var(--radius-ctrl)] border px-3 text-xs font-semibold"
                  style={{
                    backgroundColor: 'var(--cat-work-soft)',
                    borderColor: 'var(--cat-work-border)',
                    color: 'var(--cat-work-ink)',
                  }}
                />
                <input
                  type="text"
                  value={optB}
                  onChange={(e) => setOptB(e.target.value)}
                  className="min-h-[38px] rounded-[var(--radius-ctrl)] border px-3 text-xs font-semibold"
                  style={{
                    backgroundColor: 'var(--cat-mind-soft)',
                    borderColor: 'var(--cat-mind-border)',
                    color: 'var(--cat-mind-ink)',
                  }}
                />
              </div>

              <div className="space-y-3 rounded-xl border border-[var(--line)] bg-[var(--surface-sunken)]/45 p-3.5">
                {DECISION_CRITERIA.map((c) => (
                  <div key={c.id} className="space-y-1.5">
                    <div className="flex items-center justify-between text-xs">
                      <span className="font-medium text-[var(--text)]">{c.label}</span>
                      <span className="font-mono-num text-[11px] text-[var(--text-2)]">
                        {scoresA[c.id]} vs {scoresB[c.id]}
                      </span>
                    </div>
                    <div className="grid grid-cols-2 gap-3">
                      <input
                        type="range"
                        min={1}
                        max={5}
                        value={scoresA[c.id]}
                        onChange={(e) => setScoresA((s) => ({ ...s, [c.id]: Number(e.target.value) }))}
                        aria-label={`${optA} score for ${c.label}`}
                        className="w-full accent-[var(--cat-work)]"
                      />
                      <input
                        type="range"
                        min={1}
                        max={5}
                        value={scoresB[c.id]}
                        onChange={(e) => setScoresB((s) => ({ ...s, [c.id]: Number(e.target.value) }))}
                        aria-label={`${optB} score for ${c.label}`}
                        className="w-full accent-[var(--cat-mind)]"
                      />
                    </div>
                  </div>
                ))}
              </div>

              <div className="space-y-2.5 rounded-xl border border-[var(--line)] bg-[var(--surface)] p-3.5">
                <div className="flex h-2.5 overflow-hidden rounded-full bg-[var(--surface-sunken)]">
                  <div style={{ width: `${pctA}%`, backgroundColor: 'var(--cat-work)' }} className="transition-[width] duration-300" />
                  <div style={{ width: `${100 - pctA}%`, backgroundColor: 'var(--cat-mind)' }} className="transition-[width] duration-300" />
                </div>
                <div className="flex flex-wrap items-center justify-between gap-2 text-xs">
                  <p className="flex items-center gap-1.5 font-semibold text-[var(--text)]">
                    <Sparkles className="h-3.5 w-3.5 text-[var(--ember)]" />
                    Leaning: {winnerLabel}
                  </p>
                  <div className="flex flex-wrap items-center gap-2">
                    <button
                      type="button"
                      onClick={handleScheduleDecision}
                      className="inline-flex min-h-[34px] items-center gap-1 rounded-[var(--radius-ctrl)] bg-[var(--ember)] px-3 text-xs font-semibold text-[var(--on-ember)]"
                    >
                      <Clock className="h-3.5 w-3.5" /> Schedule
                    </button>
                    <button
                      type="button"
                      onClick={handleSaveDecision}
                      className="inline-flex min-h-[34px] items-center gap-1 rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface-sunken)] px-3 text-xs font-semibold text-[var(--text)] hover:border-[var(--ember)]"
                    >
                      <Check className="h-3.5 w-3.5 text-[var(--ok)]" /> Save to Reflect
                    </button>
                  </div>
                </div>
              </div>
            </div>
          )}

          {tab === 'playbook' && (
            <div className="space-y-3.5">
              <div className="flex flex-col gap-2 sm:flex-row sm:items-center">
                <div className="relative flex-1">
                  <Search className="pointer-events-none absolute left-3 top-1/2 h-3.5 w-3.5 -translate-y-1/2 text-[var(--text-3)]" />
                  <input
                    type="search"
                    value={pbQuery}
                    onChange={(e) => setPbQuery(e.target.value)}
                    placeholder="Search real-life guides & scripts (e.g., say no, sleep, money)..."
                    className="min-h-[38px] w-full rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface-sunken)]/60 pl-8 pr-3 text-xs"
                  />
                </div>
                <select
                  value={pbCategory}
                  onChange={(e) => setPbCategory(e.target.value as 'all' | PlaybookCategoryId)}
                  aria-label="Filter Playbook category"
                  className="min-h-[38px] rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface)] px-2.5 text-xs"
                >
                  <option value="all">All areas ({LIFE_SKILL_PLAYBOOKS.length})</option>
                  {PLAYBOOK_CATEGORIES.map((c) => (
                    <option key={c.id} value={c.id}>
                      {c.shortLabel}
                    </option>
                  ))}
                </select>
              </div>

              <div className="grid grid-cols-1 gap-3 md:grid-cols-[210px_minmax(0,1fr)]">
                <div className="max-h-[200px] space-y-1 overflow-y-auto pr-0.5 md:max-h-[380px]">
                  {filteredPlaybooks.length === 0 ? (
                    <p className="rounded-lg border border-dashed border-[var(--line)] p-3 text-xs text-[var(--text-2)]">
                      No guides matched. Try &ldquo;calm&rdquo;, &ldquo;focus&rdquo;, or &ldquo;warm&rdquo;.
                    </p>
                  ) : (
                    filteredPlaybooks.map((pb) => {
                      const active = activePlaybook.id === pb.id;
                      const catLabel =
                        PLAYBOOK_CATEGORIES.find((c) => c.id === pb.category)?.shortLabel ?? pb.category;
                      return (
                        <button
                          key={pb.id}
                          type="button"
                          onClick={() => setActivePlaybookId(pb.id)}
                          className={`w-full rounded-xl border px-3 py-2 text-left transition-colors ${
                            active
                              ? 'border-[var(--ember)]/55 bg-[var(--ember-soft)] text-[var(--text)]'
                              : 'border-[var(--line)] bg-[var(--surface-sunken)]/55 text-[var(--text-2)] hover:text-[var(--text)]'
                          }`}
                        >
                          <p className="text-xs font-semibold leading-snug text-[var(--text)]">
                            {pb.title}
                          </p>
                          <p className="font-mono-num mt-0.5 text-[10px] text-[var(--text-2)]">
                            {catLabel} · {pb.durationMinutes}m
                          </p>
                        </button>
                      );
                    })
                  )}
                </div>

                {activePlaybook && (
                  <div className="space-y-2.5 rounded-2xl border border-[var(--line)] bg-[var(--surface-sunken)]/45 p-3.5">
                    <div className="flex flex-wrap items-start justify-between gap-2">
                      <div className="min-w-0">
                        <h3 className="font-display text-base font-semibold text-[var(--text)]">
                          {activePlaybook.title}
                        </h3>
                        <p className="mt-0.5 text-xs leading-relaxed text-[var(--text-2)]">
                          {activePlaybook.whenToUse}
                        </p>
                      </div>
                      <span className="font-mono-num shrink-0 text-[11px] font-medium text-[var(--text-2)]">
                        {activePlaybook.durationMinutes}m
                      </span>
                    </div>

                    <div className="space-y-1.5">
                      <p className="text-[11px] font-semibold text-[var(--text-2)]">
                        Step-by-step checklist
                      </p>
                      {activePlaybook.steps.map((step, idx) => {
                        const key = `${activePlaybook.id}:${idx}`;
                        const checked = Boolean(pbChecks[key]);
                        return (
                          <button
                            key={key}
                            type="button"
                            onClick={() =>
                              setPbChecks((prev) => ({
                                ...prev,
                                [key]: !prev[key],
                              }))
                            }
                            className={`flex min-h-[38px] w-full items-start gap-2.5 rounded-xl border px-3 py-2 text-left text-xs transition-colors ${
                              checked
                                ? 'border-[var(--ok)]/35 bg-[var(--ok-soft)] text-[var(--text-2)] line-through'
                                : 'border-[var(--line)] bg-[var(--surface)] text-[var(--text)]'
                            }`}
                          >
                            <span
                              className={`mt-0.5 flex h-4 w-4 shrink-0 items-center justify-center rounded border ${
                                checked
                                  ? 'border-[var(--ok)] bg-[var(--ok)] text-white'
                                  : 'border-[var(--line-strong)] bg-[var(--surface-sunken)]'
                              }`}
                            >
                              {checked && <Check className="h-3 w-3" />}
                            </span>
                            <span className="leading-relaxed">{step}</span>
                          </button>
                        );
                      })}
                    </div>

                    {activePlaybook.scripts.length > 0 && (
                      <div className="space-y-1.5">
                        <p className="text-[11px] font-semibold text-[var(--text-2)]">
                          Ready-to-use wording
                        </p>
                        {activePlaybook.scripts.map((sc) => (
                          <div
                            key={sc.label}
                            className="space-y-1.5 rounded-xl border border-[var(--line)] bg-[var(--surface)] p-3"
                          >
                            <div className="flex items-center justify-between gap-2">
                              <span className="text-[11px] font-semibold text-[var(--ember-text)]">
                                {sc.label}
                              </span>
                              <button
                                type="button"
                                onClick={() => handleCopyScript(sc.text)}
                                className="inline-flex min-h-[28px] items-center gap-1 rounded-md border border-[var(--line)] bg-[var(--surface-sunken)] px-2 text-[11px] font-medium text-[var(--text)] hover:border-[var(--ember)]"
                              >
                                <Copy className="h-3 w-3" /> Copy
                              </button>
                            </div>
                            <p className="text-xs leading-relaxed text-[var(--text)]">
                              &ldquo;{sc.text}&rdquo;
                            </p>
                          </div>
                        ))}
                      </div>
                    )}

                    <div className="flex flex-wrap items-center gap-2 border-t border-[var(--line)] pt-3">
                      <button
                        type="button"
                        onClick={() => handleSchedulePlaybook(activePlaybook)}
                        className="inline-flex min-h-[38px] items-center gap-1.5 rounded-[var(--radius-ctrl)] bg-[var(--ember)] px-3.5 text-xs font-semibold text-[var(--on-ember)]"
                      >
                        <Clock className="h-3.5 w-3.5" /> Schedule today
                      </button>
                      <button
                        type="button"
                        onClick={() => handleSavePlaybookRecall(activePlaybook)}
                        className="inline-flex min-h-[38px] items-center gap-1.5 rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface)] px-3 text-xs font-semibold text-[var(--text)] hover:border-[var(--ember)]"
                      >
                        <Sparkles className="h-3.5 w-3.5 text-[var(--ember-text)]" /> Save to Recall
                      </button>
                    </div>
                  </div>
                )}
              </div>
            </div>
          )}
        </div>
      </div>
    </div>
  );
};
