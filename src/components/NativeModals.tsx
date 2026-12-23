import React, { useEffect, useState } from 'react';
import {
  BookMarked,
  Bot,
  CalendarClock,
  Check,
  Compass,
  Download,
  Flame,
  Shield,
  Sparkles,
  Upload,
  Wind,
  X,
} from 'lucide-react';
import {
  computeCircadianFitPct,
  findTimelineGaps,
  resolveCurrentSkyPhase,
  todayStr,
} from '../engines/scienceAndSky';
import { useAppStore } from '../store/AppStore';
import type { GrowthHubId, SanctuaryRouteId, TimeBlockEnergy } from '../types';
import { useDialogEscape } from './useDialogA11y';

export const SpeedDialAndCaptureModal: React.FC<{
  open: boolean;
  onClose: () => void;
  onNavigate: (route: SanctuaryRouteId, hub?: GrowthHubId) => void;
  onOpenBreathPacer: () => void;
  onOpenResourceCapture?: () => void;
}> = ({ open, onClose, onNavigate, onOpenBreathPacer, onOpenResourceCapture }) => {
  const { addHabit, createTimeBlock, addFutureHorizonPlan, saveJournalEntry } = useAppStore();
  const [tab, setTab] = useState<'practice' | 'task' | 'horizon' | 'note'>('task');
  const [title, setTitle] = useState('');
  const [anchor, setAnchor] = useState('');
  const [pillar, setPillar] = useState('work');
  const [essential, setEssential] = useState(false);
  const [duration, setDuration] = useState(30);
  const [energy, setEnergy] = useState<TimeBlockEnergy>('steady');
  const [placeOnSky, setPlaceOnSky] = useState(true);
  const [horizonDate, setHorizonDate] = useState(todayStr());

  useDialogEscape(open, onClose);
  if (!open) return null;
  const today = todayStr();

  const submit = () => {
    if (!title.trim()) return;
    if (tab === 'practice') {
      addHabit(title, pillar, anchor, essential);
    } else if (tab === 'task') {
      createTimeBlock({
        title,
        date: today,
        durationMinutes: duration,
        category: energy === 'deep' ? 'deep-work' : energy === 'calm' ? 'health' : 'systems',
        energy,
        inTimeline: placeOnSky,
      });
    } else if (tab === 'horizon') {
      addFutureHorizonPlan(title, horizonDate);
    } else {
      saveJournalEntry({
        d: today,
        m: 4,
        type: 'daily_reflection',
        t: title,
        tags: ['quick-note'],
        linkedEntityLabels: [],
      });
    }
    setTitle('');
    setAnchor('');
    onClose();
  };

  return (
    <div
      role="dialog"
      aria-modal="true"
      aria-label="Quick Capture and Shortcuts"
      onClick={(e) => {
        if (e.target === e.currentTarget) onClose();
      }}
      className="fixed inset-0 z-50 flex items-end justify-center bg-black/55 p-3 sm:items-center"
    >
      <div className="cairn-card max-h-[88vh] w-full max-w-[400px] space-y-3.5 overflow-y-auto bg-[var(--surface-raised)] shadow-2xl">
        <div className="flex items-center justify-between">
          <div>
            <h3 className="font-display text-base font-bold text-[var(--text)]">Quick Capture & Shortcuts</h3>
            <p className="text-[11px] text-[var(--text-2)]">Create or jump anywhere cleanly</p>
          </div>
          <button
            type="button"
            onClick={onClose}
            aria-label="Close quick capture"
            className="flex h-10 w-10 items-center justify-center rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] text-[var(--text)]"
          >
            <X className="h-4 w-4" />
          </button>
        </div>

        {/* Native Quick Launch Strip */}
        <div className="grid grid-cols-3 gap-2">
          <button
            type="button"
            onClick={() => {
              onClose();
              onOpenBreathPacer();
            }}
            className="flex min-h-[46px] flex-col items-center justify-center gap-1 rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2 py-1.5 text-[11px] font-semibold text-[var(--text)]"
          >
            <Wind className="h-4 w-4 text-[var(--ember-text)]" />
            Breath Pacer
          </button>
          <button
            type="button"
            onClick={() => {
              onClose();
              onNavigate('vault');
            }}
            className="flex min-h-[46px] flex-col items-center justify-center gap-1 rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2 py-1.5 text-[11px] font-semibold text-[var(--text)]"
          >
            <BookMarked className="h-4 w-4 text-[var(--ember-text)]" />
            Journal Hub
          </button>
          <button
            type="button"
            onClick={() => {
              onClose();
              onNavigate('urge');
            }}
            className="flex min-h-[46px] flex-col items-center justify-center gap-1 rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2 py-1.5 text-[11px] font-semibold text-[var(--text)]"
          >
            <Shield className="h-4 w-4 text-[var(--ember-text)]" />
            Urge Surf
          </button>
        </div>

        {onOpenResourceCapture && (
          <button
            type="button"
            onClick={() => {
              onClose();
              onOpenResourceCapture();
            }}
            className="flex min-h-[42px] w-full items-center justify-center gap-2 rounded-[var(--radius-ctrl)] border border-[var(--ember)]/45 bg-[var(--ember-soft)] px-3 text-xs font-semibold text-[var(--text)] hover:border-[var(--ember)]"
          >
            <Upload className="h-3.5 w-3.5 text-[var(--ember-text)]" />
            Import URL, File or Research Pack
          </button>
        )}

        {/* Mode Segmented Bar matching Native TodayQuickAddDialog */}
        <div className="grid grid-cols-4 gap-1 rounded-[var(--radius-ctrl)] bg-[var(--surface-sunken)] p-1">
          {(
            [
              { id: 'task', label: 'Block' },
              { id: 'practice', label: 'Practice' },
              { id: 'note', label: 'Note' },
              { id: 'horizon', label: 'Horizon' },
            ] as const
          ).map((item) => (
            <button
              key={item.id}
              type="button"
              onClick={() => setTab(item.id)}
              className={`min-h-[36px] rounded-[calc(var(--radius-ctrl)-3px)] text-xs font-semibold ${
                tab === item.id
                  ? 'bg-[var(--primary)] text-[var(--on-primary)]'
                  : 'text-[var(--text-2)]'
              }`}
            >
              {item.label}
            </button>
          ))}
        </div>

        <div className="space-y-2.5">
          <input
            type="text"
            value={title}
            onChange={(e) => setTitle(e.target.value)}
            placeholder={
              tab === 'practice'
                ? 'Daily practice name'
                : tab === 'task'
                ? 'Block or task title'
                : tab === 'note'
                ? 'Write a quick reflection note...'
                : 'Future event or plan title'
            }
            className="min-h-[44px] w-full rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-3 text-sm text-[var(--text)]"
          />

          {tab === 'task' && (
            <>
              <div className="grid grid-cols-2 gap-2">
                <select
                  value={duration}
                  onChange={(e) => setDuration(Number(e.target.value))}
                  className="min-h-[40px] rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2.5 text-xs"
                >
                  {[15, 25, 30, 45, 60, 90].map((m) => (
                    <option key={m} value={m}>
                      {m} min
                    </option>
                  ))}
                </select>
                <select
                  value={energy}
                  onChange={(e) => setEnergy(e.target.value as TimeBlockEnergy)}
                  className="min-h-[40px] rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2.5 text-xs"
                >
                  <option value="deep">Deep Focus</option>
                  <option value="steady">Steady Work</option>
                  <option value="calm">Calm / Rest</option>
                </select>
              </div>
              <label className="flex items-center gap-2 text-xs text-[var(--text-2)]">
                <input
                  type="checkbox"
                  checked={placeOnSky}
                  onChange={(e) => setPlaceOnSky(e.target.checked)}
                />
                Auto-place in best matching Sky Calendar window
              </label>
            </>
          )}

          {tab === 'practice' && (
            <>
              <div className="grid grid-cols-2 gap-2">
                <select
                  value={pillar}
                  onChange={(e) => setPillar(e.target.value)}
                  className="min-h-[40px] rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2.5 text-xs"
                >
                  <option value="body">Body & Vitality</option>
                  <option value="work">Craft & Focus</option>
                  <option value="learn">Study & Recall</option>
                  <option value="mind">Calm & Mind</option>
                  <option value="rest">Rest & Order</option>
                </select>
                <input
                  type="text"
                  value={anchor}
                  onChange={(e) => setAnchor(e.target.value)}
                  placeholder="After I... cue"
                  className="min-h-[40px] rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2.5 text-xs"
                />
              </div>
              <label className="flex items-center gap-2 text-xs text-[var(--text-2)]">
                <input
                  type="checkbox"
                  checked={essential}
                  onChange={(e) => setEssential(e.target.checked)}
                />
                Essential on Minimum Viable Day (MVD)
              </label>
            </>
          )}

          {tab === 'horizon' && (
            <input
              type="date"
              value={horizonDate}
              onChange={(e) => setHorizonDate(e.target.value)}
              className="min-h-[40px] w-full rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2.5 text-xs font-mono-num"
            />
          )}
        </div>

        <button
          type="button"
          onClick={submit}
          className="flex min-h-[46px] w-full items-center justify-center gap-2 rounded-[var(--radius-ctrl)] bg-[var(--ember)] text-sm font-semibold text-[var(--on-ember)]"
        >
          <Check className="h-4 w-4" />
          Save {tab === 'task' ? (placeOnSky ? 'to Sky Calendar' : 'to Pool') : tab}
        </button>
      </div>
    </div>
  );
};

export const BreathPacerModal: React.FC<{ open: boolean; onClose: () => void }> = ({ open, onClose }) => {
  const [pattern, setPattern] = useState<'box' | 'sigh' | 'resonance'>('box');
  const [running, setRunning] = useState(true);
  const [tick, setTick] = useState(0);

  useEffect(() => {
    if (!open || !running) return;
    const id = setInterval(() => setTick((t) => t + 1), 1000);
    return () => clearInterval(id);
  }, [open, running]);

  useDialogEscape(open, onClose);

  if (!open) return null;

  const phases =
    pattern === 'box'
      ? [
          { name: 'Inhale', secs: 4, scale: 1.25 },
          { name: 'Hold', secs: 4, scale: 1.25 },
          { name: 'Exhale', secs: 4, scale: 0.78 },
          { name: 'Rest', secs: 4, scale: 0.78 },
        ]
      : pattern === 'sigh'
      ? [
          { name: 'Deep Inhale', secs: 2, scale: 1.18 },
          { name: 'Top-up Sip', secs: 1, scale: 1.32 },
          { name: 'Long Exhale', secs: 6, scale: 0.76 },
        ]
      : [
          { name: 'Slow Inhale', secs: 5, scale: 1.26 },
          { name: 'Smooth Exhale', secs: 5, scale: 0.78 },
        ];

  const cycleLen = phases.reduce((s, p) => s + p.secs, 0);
  let rem = tick % cycleLen;
  let current = phases[0];
  let phaseSecLeft = phases[0].secs;
  for (const p of phases) {
    if (rem < p.secs) {
      current = p;
      phaseSecLeft = p.secs - rem;
      break;
    }
    rem -= p.secs;
  }

  return (
    <div
      role="dialog"
      aria-modal="true"
      aria-label="Breath Pacer"
      onClick={(e) => {
        if (e.target === e.currentTarget) onClose();
      }}
      className="fixed inset-0 z-50 flex items-center justify-center bg-black/60 p-4"
    >
      <div className="cairn-card w-full max-w-[360px] space-y-4 bg-[var(--surface-raised)] text-center">
        <div className="flex items-center justify-between text-left">
          <div>
            <h3 className="font-display text-base font-bold">Breath Pacer</h3>
            <p className="text-[11px] text-[var(--text-2)]">Guided autonomic down-regulation</p>
          </div>
          <button
            type="button"
            onClick={onClose}
            aria-label="Close breath pacer"
            className="flex h-10 w-10 items-center justify-center rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)]"
          >
            <X className="h-4 w-4" />
          </button>
        </div>

        <div className="grid grid-cols-3 gap-1 rounded-[var(--radius-ctrl)] bg-[var(--surface-sunken)] p-1">
          {(
            [
              { id: 'box', label: 'Box 4-4' },
              { id: 'sigh', label: 'Sigh 2-1-6' },
              { id: 'resonance', label: 'Resonance 5-5' },
            ] as const
          ).map((p) => (
            <button
              key={p.id}
              type="button"
              onClick={() => {
                setPattern(p.id);
                setTick(0);
              }}
              className={`min-h-[34px] rounded-[calc(var(--radius-ctrl)-3px)] text-[11px] font-semibold ${
                pattern === p.id ? 'bg-[var(--primary)] text-[var(--on-primary)]' : 'text-[var(--text-2)]'
              }`}
            >
              {p.label}
            </button>
          ))}
        </div>

        <div className="flex h-44 flex-col items-center justify-center">
          <div
            style={{ transform: `scale(${current.scale})` }}
            className="flex h-28 w-28 flex-col items-center justify-center rounded-full border-2 border-[var(--ember)] bg-[var(--ember-soft)] transition-transform duration-700"
          >
            <span className="font-mono-num text-2xl font-bold text-[var(--ember-text)]">{phaseSecLeft}s</span>
            <span className="text-xs font-semibold text-[var(--text)]">{current.name}</span>
          </div>
        </div>

        <button
          type="button"
          onClick={() => setRunning((r) => !r)}
          className="min-h-[44px] w-full rounded-[var(--radius-ctrl)] bg-[var(--primary)] text-xs font-semibold text-[var(--on-primary)]"
        >
          {running ? 'Pause Pacer' : 'Resume Pacer'}
        </button>
      </div>
    </div>
  );
};

export const OfflineAssistantModal: React.FC<{
  open: boolean;
  onClose: () => void;
  onNavigate: (route: SanctuaryRouteId, hub?: GrowthHubId) => void;
}> = ({ open, onClose, onNavigate }) => {
  const { state, autoSlotBlock, toggleMvdMode } = useAppStore();
  useDialogEscape(open, onClose);
  if (!open) return null;

  const today = todayStr();
  const now = new Date();
  const nowMins = now.getHours() * 60 + now.getMinutes();
  const { band } = resolveCurrentSkyPhase(nowMins, state.circadianConfig);
  const todayBlocks = state.timeBlocks.filter((b) => b.date === today && b.inTimeline);
  const poolBlocks = state.timeBlocks.filter((b) => !b.inTimeline && !b.completed);
  const gaps = findTimelineGaps(state.timeBlocks, today, state.circadianConfig, 20);
  const skyFit = computeCircadianFitPct(todayBlocks, state.circadianConfig);
  const dueRecall = state.learnedItems.filter((l) => l.nextReviewDate <= today).length;
  const lowestDomain = [...state.connectedDomains].sort(
    (a, b) => (b.baseline.targetScore - b.baseline.currentScore) - (a.baseline.targetScore - a.baseline.currentScore)
  )[0];

  return (
    <div
      role="dialog"
      aria-modal="true"
      aria-label="Offline Assistant"
      onClick={(e) => {
        if (e.target === e.currentTarget) onClose();
      }}
      className="fixed inset-0 z-50 flex items-center justify-center bg-black/55 p-4"
    >
      <div className="cairn-card max-h-[85vh] w-full max-w-[390px] space-y-3.5 overflow-y-auto bg-[var(--surface-raised)]">
        <div className="flex items-center justify-between">
          <div className="flex items-center gap-2">
            <Bot className="h-4 w-4 text-[var(--ember-text)]" />
            <h3 className="font-display text-base font-bold">Offline Assistant</h3>
          </div>
          <button
            type="button"
            onClick={onClose}
            aria-label="Close offline assistant"
            className="flex h-10 w-10 items-center justify-center rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)]"
          >
            <X className="h-4 w-4" />
          </button>
        </div>

        <div className="cairn-sunken space-y-1 p-3 text-xs">
          <p className="font-semibold text-[var(--text)]">
            Right now: {band.label} ({band.startTime}–{band.endTime})
          </p>
          <p className="text-[var(--text-2)]">{band.scienceCue}</p>
          <p className="font-mono-num pt-1 text-[11px] text-[var(--ember-text)]">
            Today Sky Fit {skyFit}% · {gaps.length} open windows · {dueRecall} due recall cards
          </p>
        </div>

        {poolBlocks.length > 0 && (
          <div className="space-y-1.5 rounded-[var(--radius-ctrl)] border border-[var(--line)] p-3">
            <p className="text-xs font-semibold text-[var(--text)]">Inbox Pool Ready to Place</p>
            <p className="text-[11px] text-[var(--text-2)]">{poolBlocks[0].title}</p>
            <button
              type="button"
              onClick={() => {
                autoSlotBlock(poolBlocks[0].id, today);
                onClose();
                onNavigate('timeblocking');
              }}
              className="mt-1 flex min-h-[38px] w-full items-center justify-center gap-1.5 rounded-[var(--radius-ctrl)] bg-[var(--ember)] text-xs font-semibold text-[var(--on-ember)]"
            >
              <Sparkles className="h-3.5 w-3.5" /> Auto-Slot into Best Sky Window
            </button>
          </div>
        )}

        {lowestDomain && (
          <div className="space-y-1.5 rounded-[var(--radius-ctrl)] border border-[var(--line)] p-3">
            <p className="text-xs font-semibold text-[var(--text)]">
              Largest Life Domain Gap: {lowestDomain.name} ({lowestDomain.baseline.currentScore}/10 → {lowestDomain.baseline.targetScore}/10)
            </p>
            <button
              type="button"
              onClick={() => {
                onClose();
                onNavigate('plan', 'studio');
              }}
              className="flex min-h-[36px] items-center gap-1.5 rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] px-3 text-xs font-semibold"
            >
              <Compass className="h-3.5 w-3.5" /> Open Transformation Studio
            </button>
          </div>
        )}

        <div className="grid grid-cols-2 gap-2">
          <button
            type="button"
            onClick={() => {
              onClose();
              onNavigate('vault', 'recall');
            }}
            className="flex min-h-[40px] items-center justify-center gap-1.5 rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] text-xs font-semibold"
          >
            <Flame className="h-3.5 w-3.5 text-[var(--ember-text)]" /> Clear Recall ({dueRecall})
          </button>
          <button
            type="button"
            onClick={() => {
              toggleMvdMode();
              onClose();
            }}
            className="flex min-h-[40px] items-center justify-center gap-1.5 rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] text-xs font-semibold"
          >
            <Shield className="h-3.5 w-3.5 text-[var(--ember-text)]" />
            {state.mvdModeEnabled ? 'Exit MVD' : 'Low-Energy MVD'}
          </button>
        </div>
      </div>
    </div>
  );
};

export const BackupHubModal: React.FC<{ open: boolean; onClose: () => void }> = ({ open, onClose }) => {
  const { exportBackupJson, importBackupJson, resetDemoState, showToast } = useAppStore();
  const [importDraft, setImportDraft] = useState('');
  const [error, setError] = useState<string | null>(null);
  const [confirmReset, setConfirmReset] = useState(false);

  useDialogEscape(open, onClose);
  if (!open) return null;

  const handleDownload = () => {
    const raw = exportBackupJson();
    const blob = new Blob([raw], { type: 'application/json' });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = `cairn-backup-${todayStr()}.json`;
    a.click();
    setTimeout(() => URL.revokeObjectURL(url), 1000);
    showToast('Downloaded plain JSON backup snapshot (unencrypted)');
  };

  return (
    <div
      role="dialog"
      aria-modal="true"
      aria-label="Export and Local Backups"
      onClick={(e) => {
        if (e.target === e.currentTarget) onClose();
      }}
      className="fixed inset-0 z-50 flex items-center justify-center bg-black/55 p-4"
    >
      <div className="cairn-card w-full max-w-[390px] space-y-3 bg-[var(--surface-raised)]">
        <div className="flex items-center justify-between">
          <h3 className="font-display text-base font-bold">Export & Local Backups</h3>
          <button
            type="button"
            onClick={onClose}
            aria-label="Close backup hub"
            className="flex h-10 w-10 items-center justify-center rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)]"
          >
            <X className="h-4 w-4" />
          </button>
        </div>
        <p className="text-xs text-[var(--text-2)]">
          All habits, Sky Calendar blocks, journals, and domain scorecards live offline. Export anytime before app updates.
        </p>

        <div className="grid grid-cols-2 gap-2">
          <button
            type="button"
            onClick={handleDownload}
            className="flex min-h-[42px] items-center justify-center gap-1.5 rounded-[var(--radius-ctrl)] bg-[var(--primary)] text-xs font-semibold text-[var(--on-primary)]"
          >
            <Download className="h-3.5 w-3.5" /> Export JSON
          </button>
          <button
            type="button"
            onClick={() => {
              const clip = navigator.clipboard;
              if (!clip) {
                showToast('Clipboard unavailable — use Export JSON instead');
                return;
              }
              clip
                .writeText(exportBackupJson())
                .then(() => showToast('Copied JSON backup to clipboard'))
                .catch(() => showToast('Clipboard permission denied — use Export JSON instead'));
            }}
            className="flex min-h-[42px] items-center justify-center gap-1.5 rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] text-xs font-semibold"
          >
            <CalendarClock className="h-3.5 w-3.5" /> Copy Snapshot
          </button>
        </div>

        <textarea
          value={importDraft}
          onChange={(e) => {
            setImportDraft(e.target.value);
            setError(null);
          }}
          rows={3}
          placeholder="Paste backup JSON here to restore..."
          className="w-full rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] p-2.5 text-xs font-mono-num"
        />
        {error && <p role="alert" className="text-xs font-medium text-[var(--danger)]">{error}</p>}

        {confirmReset && (
          <div
            role="alert"
            className="space-y-2 rounded-[var(--radius-ctrl)] border border-[var(--danger)]/40 bg-[var(--danger-soft)] p-2.5 text-xs"
          >
            <p className="font-semibold text-[var(--danger)]">
              Replace all browser data with sample seed?
            </p>
            <p className="text-[var(--text-2)]">
              Export a JSON backup first if you want to keep current changes.
            </p>
            <div className="flex gap-2">
              <button
                type="button"
                onClick={() => {
                  setConfirmReset(false);
                  resetDemoState();
                  onClose();
                }}
                className="min-h-[40px] flex-1 rounded-[var(--radius-ctrl)] bg-[var(--danger)] px-3 text-xs font-semibold text-white"
              >
                Confirm Reset
              </button>
              <button
                type="button"
                onClick={() => setConfirmReset(false)}
                className="min-h-[40px] rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface)] px-3 text-xs font-semibold text-[var(--text)]"
              >
                Cancel
              </button>
            </div>
          </div>
        )}

        <div className="flex items-center justify-between gap-2">
          <button
            type="button"
            onClick={() => {
              if (!importDraft.trim()) {
                setError('Paste a backup JSON snapshot before restoring.');
                return;
              }
              const res = importBackupJson(importDraft);
              if (!res.ok) setError(res.error ?? 'Import failed');
              else {
                setImportDraft('');
                setConfirmReset(false);
                onClose();
              }
            }}
            className="flex min-h-[44px] flex-1 items-center justify-center gap-1.5 rounded-[var(--radius-ctrl)] bg-[var(--ember)] text-xs font-semibold text-[var(--on-ember)]"
          >
            <Upload className="h-3.5 w-3.5" /> Restore JSON
          </button>
          <button
            type="button"
            onClick={() => setConfirmReset((v) => !v)}
            className="min-h-[44px] rounded-[var(--radius-ctrl)] border border-[var(--danger)]/40 px-3 text-xs font-semibold text-[var(--danger)]"
          >
            Reset Seed
          </button>
        </div>
      </div>
    </div>
  );
};
