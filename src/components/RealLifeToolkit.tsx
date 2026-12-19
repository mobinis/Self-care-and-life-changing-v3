import React, { useEffect, useMemo, useState } from 'react';
import {
  ArrowRight,
  Brain,
  Check,
  Clock,
  Compass,
  Grid2x2,
  Inbox,
  Pause,
  Play,
  RotateCcw,
  Scale,
  Sparkles,
  Wind,
  X,
} from 'lucide-react';
import { useAppStore } from '../store/AppStore';
import { findTimelineGaps, todayStr } from '../engines/scienceAndSky';
import { useDialogEscape } from './useDialogA11y';
import type { TimeBlockEnergy } from '../types';

export type ToolkitTabId = 'dump' | 'matrix' | 'reset' | 'decide';

interface MatrixItem {
  id: string;
  text: string;
  quadrant: 'do' | 'schedule' | 'batch' | 'drop';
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
  onClose: () => void;
  onJumpToTimeline?: () => void;
}> = ({ open, initialTab = 'dump', onClose, onJumpToTimeline }) => {
  const { state, createTimeBlock, saveJournalEntry, showToast } = useAppStore();
  useDialogEscape(open, onClose);
  const [tab, setTab] = useState<ToolkitTabId>(initialTab);
  const today = todayStr();

  useEffect(() => {
    if (open) setTab(initialTab);
  }, [open, initialTab]);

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

  // 2. Eisenhower 2×2 Matrix (local interactive session)
  const [matrixInput, setMatrixInput] = useState('');
  const [matrixQuad, setMatrixQuad] = useState<MatrixItem['quadrant']>('do');
  const [matrixItems, setMatrixItems] = useState<MatrixItem[]>(() => [
    { id: 'mx-1', text: 'Finish today’s single highest-leverage deliverable', quadrant: 'do' },
    { id: 'mx-2', text: 'Block 45m for strategic weekly planning', quadrant: 'schedule' },
    { id: 'mx-3', text: 'Batch quick messages after lunch dip', quadrant: 'batch' },
  ]);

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

  // 4. 5-Min Decision Matrix
  const [decTitle, setDecTitle] = useState('');
  const [optA, setOptA] = useState('Option A');
  const [optB, setOptB] = useState('Option B');
  const [scoresA, setScoresA] = useState<Record<string, number>>({ energy: 4, growth: 4, values: 4, reversible: 3 });
  const [scoresB, setScoresB] = useState<Record<string, number>>({ energy: 3, growth: 3, values: 4, reversible: 5 });

  const totalA = DECISION_CRITERIA.reduce((sum, c) => sum + (scoresA[c.id] ?? 3) * c.weight, 0);
  const totalB = DECISION_CRITERIA.reduce((sum, c) => sum + (scoresB[c.id] ?? 3) * c.weight, 0);
  const sumAB = Math.max(1, totalA + totalB);
  const pctA = Math.round((totalA / sumAB) * 100);
  const winnerLabel = Math.abs(totalA - totalB) < 0.5 ? 'Near tie — run a small 48h test' : totalA > totalB ? optA : optB;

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
    setMatrixItems((prev) => [{ id: `mx-${Date.now()}`, text: trimmed, quadrant: matrixQuad }, ...prev]);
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

  const tabs: Array<{ id: ToolkitTabId; label: string; icon: React.ComponentType<{ className?: string }> }> = [
    { id: 'dump', label: 'Brain Dump', icon: Brain },
    { id: 'matrix', label: '2×2 Sort', icon: Grid2x2 },
    { id: 'reset', label: 'State Reset', icon: Wind },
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
        className="flex max-h-[90vh] w-full max-w-2xl flex-col overflow-hidden rounded-t-[20px] border border-[var(--line-strong)] bg-[var(--surface)] shadow-2xl sm:rounded-[20px]"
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
        <div className="border-b border-[var(--line)] bg-[var(--surface-sunken)]/55 px-4 py-2.5">
          <div className="grid grid-cols-4 gap-1 rounded-[var(--radius-ctrl)] bg-[var(--surface-sunken)] p-1">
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
        <div className="flex-1 space-y-4 overflow-y-auto p-5">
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
          )}
        </div>
      </div>
    </div>
  );
};
