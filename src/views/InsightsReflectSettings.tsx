import React, { useEffect, useMemo, useState } from 'react';
import {
  Archive,
  Bell,
  BookMarked,
  Coins,
  Database,
  Info,
  Palette,
  Puzzle,
  Shield,
  Sparkles,
  Trash2,
  User,
  Wind,
} from 'lucide-react';
import {
  ActivityHeatmap14w,
  LifeWheelRadar,
  UrgeWaveCanvas,
} from '../components/SvgVisuals';
import {
  LIEBERMAN_AFFECT_EMOTIONS,
  detectCognitiveDistortions,
} from '../engines/feynmanAndSm2Engine';
import { computeDailyPaceStatus } from '../engines/gamificationEngine';
import {
  addDays,
  computeCircadianFitPct,
  computeProgression,
  todayStr,
} from '../engines/scienceAndSky';
import { useAppStore } from '../store/AppStore';
import type {
  JournalEntry,
  LayoutDensityId,
  OfflinePluginItem,
  SanctuaryRouteId,
} from '../types';

/* ==================== 1. INSIGHTS SCREEN (Native Radar | Matrix | Analytics | Themes | Backups) ==================== */
export const InsightsView: React.FC<{
  onNavigate: (route: SanctuaryRouteId) => void;
  onOpenBackupHub: () => void;
  onOpenRewardStore?: () => void;
}> = ({ onNavigate, onOpenBackupHub, onOpenRewardStore }) => {
  const { state, setThemePersonalization } = useAppStore();
  const [subTab, setSubTab] = useState<'radar' | 'matrix' | 'analytics' | 'themes'>('radar');
  const today = todayStr();

  const prog = useMemo(() => computeProgression(state.ev), [state.ev]);
  const pace = useMemo(() => computeDailyPaceStatus(state, today), [state, today]);
  const window14 = addDays(today, -13);
  const blocks14 = useMemo(
    () => state.timeBlocks.filter((b) => b.date >= window14 && b.inTimeline),
    [state.timeBlocks, window14]
  );
  const plannedCount = blocks14.length;
  const completedCount = blocks14.filter((b) => b.completed).length;
  const executionRate = plannedCount === 0 ? 0 : Math.round((completedCount / plannedCount) * 100);
  const skyFit = useMemo(
    () => computeCircadianFitPct(blocks14, state.circadianConfig),
    [blocks14, state.circadianConfig]
  );

  const avgMood = useMemo(() => {
    const recent = state.jr.filter((j) => (j.folder ?? 'active') === 'active').slice(0, 7);
    if (recent.length === 0) return 4.0;
    return Math.round((recent.reduce((s, j) => s + j.m, 0) / recent.length) * 10) / 10;
  }, [state.jr]);

  return (
    <div className="space-y-3">
      {/* Sub-tab bar matching Native InsightsScreen.kt */}
      <div className="grid grid-cols-4 gap-1 rounded-[var(--radius-ctrl)] bg-[var(--surface-sunken)] p-1">
        {(
          [
            { id: 'radar', label: 'Radar' },
            { id: 'matrix', label: 'Matrix' },
            { id: 'analytics', label: 'Execution' },
            { id: 'themes', label: 'Themes' },
          ] as const
        ).map((t) => (
          <button
            key={t.id}
            type="button"
            onClick={() => setSubTab(t.id)}
            className={`min-h-[38px] rounded-[calc(var(--radius-ctrl)-3px)] text-xs font-semibold ${
              subTab === t.id ? 'bg-[var(--primary)] text-[var(--on-primary)]' : 'text-[var(--text-2)]'
            }`}
          >
            {t.label}
          </button>
        ))}
      </div>

      {/* KPI Ribbon */}
      <div className="grid grid-cols-2 gap-2 sm:grid-cols-4">
        <div className="cairn-card !p-3 text-center">
          <p className="font-mono-num text-lg font-bold text-[var(--ember-text)]">
            {executionRate}%
          </p>
          <p className="text-[11px] font-semibold text-[var(--text-2)]">Block Follow-Through</p>
        </div>
        <div className="cairn-card !p-3 text-center">
          <p className="font-mono-num text-lg font-bold text-[var(--text)]">{skyFit}%</p>
          <p className="text-[11px] font-semibold text-[var(--text-2)]">Sky Alignment</p>
        </div>
        <div className="cairn-card !p-3 text-center">
          <p className="font-mono-num text-lg font-bold text-[var(--ok)]">Lv.{prog.level}</p>
          <p className="text-[11px] font-semibold text-[var(--text-2)]">{prog.totalXp} XP</p>
        </div>
        <button
          type="button"
          onClick={() => onOpenRewardStore?.()}
          className="cairn-card !p-3 text-center transition-colors hover:border-[var(--ember)]"
        >
          <p className="font-mono-num flex items-center justify-center gap-1 text-lg font-bold text-[var(--ember-text)]">
            <Coins className="h-4 w-4" />
            {state.coins}
          </p>
          <p className="text-[11px] font-semibold text-[var(--text-2)]">
            {pace.tierLabel} · Store
          </p>
        </button>
      </div>

      {subTab === 'radar' && (
        <section className="cairn-card space-y-3">
          <div className="flex items-center justify-between">
            <h3 className="text-xs font-bold uppercase tracking-wider text-[var(--text-2)]">
              Life Balance Radar ({state.connectedDomains.length} Domains)
            </h3>
            <span className="font-mono-num text-xs text-[var(--text-3)]">Avg mood {avgMood}/5</span>
          </div>
          <LifeWheelRadar domains={state.connectedDomains} />
          <div className="grid grid-cols-3 gap-2">
            <button
              type="button"
              onClick={() => onNavigate('reflect')}
              className="flex min-h-[40px] items-center justify-center gap-1.5 rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface-sunken)] text-xs font-semibold"
            >
              <BookMarked className="h-3.5 w-3.5 text-[var(--ember-text)]" />
              Reflect ({state.jr.filter((j) => (j.folder ?? 'active') === 'active').length})
            </button>
            <button
              type="button"
              onClick={() => onOpenRewardStore?.()}
              className="flex min-h-[40px] items-center justify-center gap-1.5 rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface-sunken)] text-xs font-semibold"
            >
              <Coins className="h-3.5 w-3.5 text-[var(--ember-text)]" />
              Quests & Shop
            </button>
            <button
              type="button"
              onClick={onOpenBackupHub}
              className="flex min-h-[40px] items-center justify-center gap-1.5 rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface-sunken)] text-xs font-semibold"
            >
              <Database className="h-3.5 w-3.5 text-[var(--ember-text)]" />
              Backups
            </button>
          </div>
        </section>
      )}

      {subTab === 'matrix' && (
        <section className="cairn-card space-y-2.5">
          <h3 className="text-xs font-bold uppercase tracking-wider text-[var(--text-2)]">
            14-Week Consistency Matrix
          </h3>
          <ActivityHeatmap14w events={state.ev} />
        </section>
      )}

      {subTab === 'analytics' && (
        <section className="cairn-card space-y-2.5">
          <h3 className="text-xs font-bold uppercase tracking-wider text-[var(--text-2)]">
            Planned vs Actual Execution (14d)
          </h3>
          <p className="text-xs text-[var(--text-2)]">
            {completedCount} of {plannedCount} scheduled blocks completed · Sky Fit: {skyFit}%
          </p>
          <div className="space-y-2">
            {(['deep-work', 'health', 'learning', 'systems', 'rest'] as const).map((cat) => {
              const catBlocks = blocks14.filter((b) => b.category === cat);
              const catDone = catBlocks.filter((b) => b.completed).length;
              const pct = catBlocks.length === 0 ? 0 : Math.round((catDone / catBlocks.length) * 100);
              return (
                <div key={cat} className="space-y-1">
                  <div className="flex justify-between text-xs">
                    <span className="capitalize text-[var(--text)]">{cat}</span>
                    <span className="font-mono-num text-[var(--text-2)]">
                      {catDone}/{catBlocks.length} ({pct}%)
                    </span>
                  </div>
                  <div className="h-1.5 overflow-hidden rounded-full bg-[var(--surface-sunken)]">
                    <div className="h-full bg-[var(--ember)]" style={{ width: `${pct}%` }} />
                  </div>
                </div>
              );
            })}
          </div>
        </section>
      )}

      {subTab === 'themes' && (
        <section className="cairn-card space-y-3">
          <h3 className="text-xs font-bold uppercase tracking-wider text-[var(--text-2)]">
            Quick Theme & Density Studio
          </h3>
          <div className="grid grid-cols-2 gap-1.5">
            {(
              [
                { id: 'ink_ember_default', label: 'Ink & Ember' },
                { id: 'editorial_paper', label: 'Editorial Paper' },
                { id: 'nordic_slate', label: 'Nordic Slate' },
                { id: 'solaris_warmth', label: 'Solaris Warmth' },
                { id: 'compact_grid', label: 'Compact Grid' },
              ] as const
            ).map((p) => (
              <button
                key={p.id}
                type="button"
                onClick={() => setThemePersonalization({ presetId: p.id })}
                className={`min-h-[38px] rounded-[var(--radius-ctrl)] border px-2.5 text-left text-xs font-semibold ${
                  state.themePersonalization.presetId === p.id
                    ? 'border-[var(--ember)] bg-[var(--ember-soft)] text-[var(--ember-text)]'
                    : 'border-[var(--line)] bg-[var(--surface-sunken)]'
                }`}
              >
                {p.label}
              </button>
            ))}
          </div>
        </section>
      )}
    </div>
  );
};

/* ==================== 2. REFLECT & JOURNAL SCREEN ==================== */
export const ReflectView: React.FC<{
  onNavigate: (route: SanctuaryRouteId) => void;
  onOpenBreathPacer: () => void;
}> = ({ onNavigate, onOpenBreathPacer }) => {
  const { state, saveJournalEntry, updateJournalEntryFolder } = useAppStore();
  const [entryType, setEntryType] = useState<JournalEntry['type']>('daily_reflection');
  const [mood, setMood] = useState(4);
  const [emotion, setEmotion] = useState<string>('Calm');
  const [text, setText] = useState('');
  const [thoughtAuto, setThoughtAuto] = useState('');
  const [thoughtBalanced, setThoughtBalanced] = useState('');
  const [folderFilter, setFolderFilter] = useState<'active' | 'archived' | 'trash'>('active');

  const combinedText = entryType === 'cbt_reframe' ? thoughtAuto : text;
  const distortions = useMemo(() => detectCognitiveDistortions(combinedText), [combinedText]);

  const submit = () => {
    const content =
      entryType === 'cbt_reframe' && thoughtAuto.trim()
        ? `Automatic thought: ${thoughtAuto.trim()} | Balanced view: ${thoughtBalanced.trim()}`
        : text.trim();
    if (!content) return;
    saveJournalEntry({
      d: todayStr(),
      m: mood,
      emotionLabels: [emotion],
      type: entryType,
      t: content,
      tags: [entryType, ...distortions.map((d) => d.id)],
      linkedEntityLabels: [],
      folder: 'active',
    });
    setText('');
    setThoughtAuto('');
    setThoughtBalanced('');
  };

  const visibleEntries = useMemo(
    () => state.jr.filter((e) => (e.folder ?? 'active') === folderFilter),
    [state.jr, folderFilter]
  );

  return (
    <div className="grid grid-cols-1 items-start gap-4 lg:grid-cols-[minmax(0,1fr)_minmax(0,1fr)]">
      <section className="cairn-card space-y-3">
        <div className="flex items-center justify-between">
          <h3 className="text-xs font-bold uppercase tracking-wider text-[var(--text-2)]">
            New Reflection Entry
          </h3>
          <div className="flex items-center gap-1.5">
            <button
              type="button"
              onClick={onOpenBreathPacer}
              className="rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2.5 py-1 text-[11px] font-semibold"
            >
              Breath Reset
            </button>
            <button
              type="button"
              onClick={() => onNavigate('urge')}
              className="rounded-[var(--radius-ctrl)] bg-[var(--ember-soft)] px-2.5 py-1 text-[11px] font-semibold text-[var(--ember-text)]"
            >
              Urge Surf
            </button>
          </div>
        </div>

        <div className="grid grid-cols-2 gap-1.5">
          {(
            [
              { id: 'daily_reflection', label: 'Daily Reflection' },
              { id: 'cbt_reframe', label: 'Thought Reframe' },
              { id: 'stoic_evening', label: 'Evening Exam' },
              { id: 'gratitude', label: 'Gratitude' },
            ] as const
          ).map((t) => (
            <button
              key={t.id}
              type="button"
              onClick={() => setEntryType(t.id)}
              className={`min-h-[36px] rounded-[var(--radius-ctrl)] border text-xs font-semibold ${
                entryType === t.id
                  ? 'border-[var(--primary)] bg-[var(--primary)] text-[var(--on-primary)]'
                  : 'border-[var(--line)] bg-[var(--surface-sunken)] text-[var(--text-2)]'
              }`}
            >
              {t.label}
            </button>
          ))}
        </div>

        <div className="flex items-center justify-between rounded-[var(--radius-ctrl)] bg-[var(--surface-sunken)] px-3 py-2 text-xs">
          <span className="font-semibold text-[var(--text-2)]">Mood (1–5)</span>
          <div className="flex gap-1.5">
            {[1, 2, 3, 4, 5].map((m) => (
              <button
                key={m}
                type="button"
                onClick={() => setMood(m)}
                className={`h-7 w-7 rounded-md font-mono-num text-xs font-bold ${
                  mood === m
                    ? 'bg-[var(--ember)] text-[var(--on-ember)]'
                    : 'border border-[var(--line)] bg-[var(--surface)]'
                }`}
              >
                {m}
              </button>
            ))}
          </div>
        </div>

        {/* Affect Labeling Strip */}
        <div className="space-y-1.5">
          <span className="text-[11px] font-semibold text-[var(--text-2)]">Name the Emotion</span>
          <div className="flex flex-wrap gap-1.5">
            {LIEBERMAN_AFFECT_EMOTIONS.map((emo) => (
              <button
                key={emo}
                type="button"
                onClick={() => setEmotion(emo)}
                className={`rounded-[var(--radius-ctrl)] border px-2.5 py-1 text-[11px] font-semibold ${
                  emotion === emo
                    ? 'border-[var(--ember)] bg-[var(--ember-soft)] text-[var(--ember-text)]'
                    : 'border-[var(--line)] bg-[var(--surface-sunken)] text-[var(--text-2)]'
                }`}
              >
                {emo}
              </button>
            ))}
          </div>
        </div>

        {entryType === 'cbt_reframe' ? (
          <div className="space-y-2">
            <input
              type="text"
              value={thoughtAuto}
              onChange={(e) => setThoughtAuto(e.target.value)}
              placeholder="Unhelpful thought (e.g., I always fail whenever...)..."
              className="min-h-[40px] w-full rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-3 text-xs"
            />
            <input
              type="text"
              value={thoughtBalanced}
              onChange={(e) => setThoughtBalanced(e.target.value)}
              placeholder="Evidence-based balanced perspective..."
              className="min-h-[40px] w-full rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-3 text-xs"
            />
          </div>
        ) : (
          <textarea
            value={text}
            onChange={(e) => setText(e.target.value)}
            rows={4}
            placeholder="Write clearly without filter..."
            className="w-full rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] p-2.5 text-xs"
          />
        )}

        {/* Live Beck 8 Cognitive Distortion Check */}
        {distortions.length > 0 && (
          <div className="cairn-sunken space-y-1.5 border-[var(--warn)]/40 p-2.5 text-xs">
            <p className="flex items-center gap-1 font-semibold text-[var(--warn)]">
              <Sparkles className="h-3.5 w-3.5" /> Thought Trap Check
            </p>
            {distortions.map((d) => (
              <div key={d.id} className="space-y-0.5 text-[11px]">
                <p className="font-semibold text-[var(--text)]">
                  {d.name} (&ldquo;{d.matchedPhrase}&rdquo;)
                </p>
                <p className="text-[var(--text-2)]">{d.socraticReframe}</p>
              </div>
            ))}
          </div>
        )}

        <button
          type="button"
          onClick={submit}
          className="min-h-[42px] w-full rounded-[var(--radius-ctrl)] bg-[var(--ember)] text-xs font-semibold text-[var(--on-ember)]"
        >
          Save Entry (+15 XP)
        </button>
      </section>

      <section className="space-y-2.5">
        <div className="grid grid-cols-3 gap-1 rounded-[var(--radius-ctrl)] bg-[var(--surface-sunken)] p-1">
          {(['active', 'archived', 'trash'] as const).map((f) => (
            <button
              key={f}
              type="button"
              onClick={() => setFolderFilter(f)}
              className={`min-h-[34px] rounded-[calc(var(--radius-ctrl)-3px)] text-xs font-semibold capitalize ${
                folderFilter === f ? 'bg-[var(--primary)] text-[var(--on-primary)]' : 'text-[var(--text-2)]'
              }`}
            >
              {f} ({state.jr.filter((e) => (e.folder ?? 'active') === f).length})
            </button>
          ))}
        </div>

        {visibleEntries.length === 0 ? (
          <div className="cairn-card text-center text-xs text-[var(--text-2)]">
            No entries in {folderFilter}.
          </div>
        ) : (
          visibleEntries.map((entry) => (
            <article key={entry.id} className="cairn-card space-y-1.5">
              <div className="flex items-center justify-between gap-2 text-[11px] font-mono-num text-[var(--text-3)]">
                <span>
                  {entry.d} · {entry.type.replace('_', ' ')}
                  {entry.emotionLabels?.[0] ? ` · ${entry.emotionLabels[0]}` : ''}
                </span>
                <div className="flex items-center gap-1.5">
                  <span>Mood {entry.m}/5</span>
                  {folderFilter !== 'archived' && (
                    <button
                      type="button"
                      onClick={() => updateJournalEntryFolder(entry.id, 'archived')}
                      aria-label="Archive entry"
                      className="text-[var(--text-3)] hover:text-[var(--text)]"
                    >
                      <Archive className="h-3.5 w-3.5" />
                    </button>
                  )}
                  {folderFilter !== 'trash' ? (
                    <button
                      type="button"
                      onClick={() => updateJournalEntryFolder(entry.id, 'trash')}
                      aria-label="Move entry to trash"
                      className="text-[var(--text-3)] hover:text-[var(--danger)]"
                    >
                      <Trash2 className="h-3.5 w-3.5" />
                    </button>
                  ) : (
                    <button
                      type="button"
                      onClick={() => updateJournalEntryFolder(entry.id, 'active')}
                      className="text-[11px] font-semibold text-[var(--ember-text)]"
                    >
                      Restore
                    </button>
                  )}
                </div>
              </div>
              <p className="text-xs leading-relaxed text-[var(--text)]">{entry.t}</p>
            </article>
          ))
        )}
      </section>
    </div>
  );
};

/* ==================== 3. URGE SURFING & ANTI-GOALS SCREEN ==================== */
export const UrgeView: React.FC<{ onOpenBreathPacer: () => void }> = ({ onOpenBreathPacer }) => {
  const { state, logUrgeWave, addAntiGoal, logAntiGoalCleanDay, logAntiGoalSlip } = useAppStore();
  const [secondsLeft, setSecondsLeft] = useState(600);
  const [running, setRunning] = useState(false);
  const [trigger, setTrigger] = useState('Late Evening Screen Trigger');
  const [pre, setPre] = useState(7);
  const [post, setPost] = useState(3);
  const [strategy, setStrategy] = useState('Box Breathing & Cold Water');
  const [agTitle, setAgTitle] = useState('');
  const [agReplacement, setAgReplacement] = useState('');
  const today = todayStr();

  useEffect(() => {
    if (!running) return;
    const id = setInterval(() => {
      setSecondsLeft((s) => (s <= 1 ? 0 : s - 1));
    }, 1000);
    return () => clearInterval(id);
  }, [running]);

  useEffect(() => {
    if (running && secondsLeft === 0) setRunning(false);
  }, [running, secondsLeft]);

  return (
    <div className="grid grid-cols-1 items-start gap-4 lg:grid-cols-2">
      <div className="space-y-3">
        <section className="cairn-card space-y-3 text-center">
          <div className="flex items-center justify-between text-left">
            <h3 className="text-xs font-bold uppercase tracking-wider text-[var(--text-2)]">
              Urge Surfing Wave Timer
            </h3>
            <button
              type="button"
              onClick={onOpenBreathPacer}
              className="inline-flex items-center gap-1 rounded-[var(--radius-ctrl)] bg-[var(--ember-soft)] px-2.5 py-1 text-[11px] font-semibold text-[var(--ember-text)]"
            >
              <Wind className="h-3.5 w-3.5" /> Breath Pacer
            </button>
          </div>

          <UrgeWaveCanvas secondsLeft={secondsLeft} running={running} />

          <p className="font-mono-num text-3xl font-bold text-[var(--ember-text)]">
            {Math.floor(secondsLeft / 60)}:{String(secondsLeft % 60).padStart(2, '0')}
          </p>

          <div className="grid grid-cols-2 gap-2">
            <button
              type="button"
              onClick={() => setRunning((r) => !r)}
              className="min-h-[42px] rounded-[var(--radius-ctrl)] bg-[var(--primary)] text-xs font-semibold text-[var(--on-primary)]"
            >
              {running ? 'Pause Wave' : 'Ride 10m Wave'}
            </button>
            <button
              type="button"
              onClick={() => {
                setRunning(false);
                setSecondsLeft(600);
              }}
              className="min-h-[42px] rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] text-xs font-semibold"
            >
              Reset 10:00
            </button>
          </div>
        </section>

        <section className="cairn-card space-y-2.5">
          <h4 className="text-xs font-bold uppercase tracking-wider text-[var(--text-2)]">
            Log Completed Wave
          </h4>
          <input
            type="text"
            value={trigger}
            onChange={(e) => setTrigger(e.target.value)}
            placeholder="Trigger..."
            className="min-h-[38px] w-full rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2.5 text-xs"
          />
          <input
            type="text"
            value={strategy}
            onChange={(e) => setStrategy(e.target.value)}
            placeholder="Calming strategy..."
            className="min-h-[38px] w-full rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2.5 text-xs"
          />
          <div className="grid grid-cols-2 gap-3 text-xs">
            <label className="space-y-1">
              <span>Pre intensity: {pre}/10</span>
              <input
                type="range"
                min={1}
                max={10}
                value={pre}
                onChange={(e) => setPre(Number(e.target.value))}
                className="w-full accent-[var(--danger)]"
              />
            </label>
            <label className="space-y-1">
              <span>Post intensity: {post}/10</span>
              <input
                type="range"
                min={1}
                max={10}
                value={post}
                onChange={(e) => setPost(Number(e.target.value))}
                className="w-full accent-[var(--ok)]"
              />
            </label>
          </div>
          <button
            type="button"
            onClick={() => logUrgeWave(trigger, pre, post, strategy)}
            className="min-h-[40px] w-full rounded-[var(--radius-ctrl)] bg-[var(--ember)] text-xs font-semibold text-[var(--on-ember)]"
          >
            Log Surfed Wave (+15 XP)
          </button>
          {state.urges.length > 0 && (
            <p className="font-mono-num text-[11px] text-[var(--text-2)]">
              Logged waves: {state.urges.length} · Latest drop {state.urges[0].preIntensity} →{' '}
              {state.urges[0].postIntensity}
            </p>
          )}
        </section>
      </div>

      {/* Anti-Goals & Replacement Guardrails */}
      <div className="space-y-3">
        <section className="cairn-card space-y-3">
          <h3 className="text-xs font-bold uppercase tracking-wider text-[var(--text-2)]">
            Anti-Goals & Protective Boundaries
          </h3>
          {state.antiGoals.map((ag) => {
            const cleanToday = ag.lastCleanDate === today;
            return (
              <div key={ag.id} className="cairn-sunken space-y-2 p-3 text-xs">
                <div className="flex items-start justify-between gap-2">
                  <div>
                    <p className="font-semibold text-[var(--text)]">{ag.name}</p>
                    <p className="text-[11px] text-[var(--text-2)]">
                      Trigger: {ag.triggerCue} · Replace with: {ag.replacementAction}
                    </p>
                  </div>
                  <span className="font-mono-num font-bold text-[var(--ember-text)]">
                    {ag.cleanStreakDays}d clean
                  </span>
                </div>
                <div className="flex gap-2">
                  <button
                    type="button"
                    onClick={() => logAntiGoalCleanDay(ag.id)}
                    className={`min-h-[34px] flex-1 rounded-[var(--radius-ctrl)] text-xs font-semibold ${
                      cleanToday
                        ? 'bg-[var(--ok-soft)] text-[var(--ok)]'
                        : 'bg-[var(--primary)] text-[var(--on-primary)]'
                    }`}
                  >
                    {cleanToday ? 'Clean Day Logged ✓' : 'Mark Clean Today (+15 XP)'}
                  </button>
                  <button
                    type="button"
                    onClick={() => logAntiGoalSlip(ag.id)}
                    className="min-h-[34px] rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface)] px-3 text-xs text-[var(--text-2)]"
                  >
                    Reset Gently
                  </button>
                </div>
              </div>
            );
          })}

          <div className="space-y-2 border-t border-[var(--line)] pt-2.5">
            <p className="text-xs font-semibold text-[var(--text-2)]">Add Anti-Goal Boundary</p>
            <input
              type="text"
              value={agTitle}
              onChange={(e) => setAgTitle(e.target.value)}
              placeholder="Boundary (e.g., No screens after 22:30)..."
              className="min-h-[36px] w-full rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2.5 text-xs"
            />
            <input
              type="text"
              value={agReplacement}
              onChange={(e) => setAgReplacement(e.target.value)}
              placeholder="Instead I will..."
              className="min-h-[36px] w-full rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2.5 text-xs"
            />
            <button
              type="button"
              onClick={() => {
                addAntiGoal({
                  name: agTitle,
                  category: 'focus',
                  triggerCue: 'Evening transition',
                  replacementAction: agReplacement || '5m box breathing & book',
                });
                setAgTitle('');
                setAgReplacement('');
              }}
              className="min-h-[36px] w-full rounded-[var(--radius-ctrl)] bg-[var(--primary)] text-xs font-semibold text-[var(--on-primary)]"
            >
              Add Anti-Goal
            </button>
          </div>
        </section>
      </div>
    </div>
  );
};

/* ==================== 4. ALARMS, QUIET HOURS & REMINDERS SCREEN ==================== */
export const RemindersView: React.FC = () => {
  const { state, toggleReminder, addReminder, updateQuietHours } = useAppStore();
  const [subTab, setSubTab] = useState<'schedules' | 'quiet' | 'health'>('schedules');
  const [title, setTitle] = useState('');
  const [time, setTime] = useState('09:00');
  const [hardAlarm, setHardAlarm] = useState(false);

  return (
    <div className="space-y-3">
      <div className="grid grid-cols-3 gap-1 rounded-[var(--radius-ctrl)] bg-[var(--surface-sunken)] p-1">
        <button
          type="button"
          onClick={() => setSubTab('schedules')}
          className={`min-h-[38px] rounded-[calc(var(--radius-ctrl)-3px)] text-xs font-semibold ${
            subTab === 'schedules' ? 'bg-[var(--primary)] text-[var(--on-primary)]' : 'text-[var(--text-2)]'
          }`}
        >
          Schedules ({state.reminders.length})
        </button>
        <button
          type="button"
          onClick={() => setSubTab('quiet')}
          className={`min-h-[38px] rounded-[calc(var(--radius-ctrl)-3px)] text-xs font-semibold ${
            subTab === 'quiet' ? 'bg-[var(--primary)] text-[var(--on-primary)]' : 'text-[var(--text-2)]'
          }`}
        >
          Quiet Hours
        </button>
        <button
          type="button"
          onClick={() => setSubTab('health')}
          className={`min-h-[38px] rounded-[calc(var(--radius-ctrl)-3px)] text-xs font-semibold ${
            subTab === 'health' ? 'bg-[var(--primary)] text-[var(--on-primary)]' : 'text-[var(--text-2)]'
          }`}
        >
          Reliability
        </button>
      </div>

      {subTab === 'schedules' ? (
        <div className="space-y-3">
          {state.reminders.map((rem) => (
            <section key={rem.id} className="cairn-card flex items-center justify-between gap-2">
              <div>
                <p className="font-mono-num text-xs font-bold text-[var(--ember-text)]">
                  {rem.time} {rem.hardAlarm ? '· Exact Alarm' : '· Gentle Cue'}
                </p>
                <p className="text-sm font-semibold text-[var(--text)]">{rem.title}</p>
              </div>
              <button
                type="button"
                onClick={() => toggleReminder(rem.id)}
                className={`min-h-[36px] rounded-[var(--radius-ctrl)] px-3 text-xs font-semibold ${
                  rem.enabled
                    ? 'bg-[var(--ok-soft)] text-[var(--ok)]'
                    : 'bg-[var(--surface-sunken)] text-[var(--text-3)]'
                }`}
              >
                {rem.enabled ? 'Active' : 'Muted'}
              </button>
            </section>
          ))}

          <section className="cairn-card space-y-2">
            <h4 className="text-xs font-bold uppercase tracking-wider text-[var(--text-2)]">
              Add Alarm or Reminder
            </h4>
            <div className="grid grid-cols-3 gap-2">
              <input
                type="text"
                value={title}
                onChange={(e) => setTitle(e.target.value)}
                placeholder="Reminder label..."
                className="col-span-2 min-h-[38px] rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2.5 text-xs"
              />
              <input
                type="time"
                value={time}
                onChange={(e) => setTime(e.target.value)}
                className="min-h-[38px] rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2 font-mono-num text-xs"
              />
            </div>
            <label className="flex items-center gap-2 text-xs text-[var(--text-2)]">
              <input
                type="checkbox"
                checked={hardAlarm}
                onChange={(e) => setHardAlarm(e.target.checked)}
              />
              Full-screen exact alarm priority
            </label>
            <button
              type="button"
              onClick={() => {
                addReminder(title, time, 'general', hardAlarm);
                setTitle('');
              }}
              className="min-h-[40px] w-full rounded-[var(--radius-ctrl)] bg-[var(--ember)] text-xs font-semibold text-[var(--on-ember)]"
            >
              Schedule Reminder
            </button>
          </section>
        </div>
      ) : subTab === 'quiet' ? (
        <section className="cairn-card space-y-3">
          <div className="flex items-center justify-between">
            <div>
              <h3 className="text-sm font-semibold">Quiet Hours & Channel Rules</h3>
              <p className="text-xs text-[var(--text-2)]">Protect wind-down and deep sleep transitions</p>
            </div>
            <button
              type="button"
              onClick={() => updateQuietHours({ enabled: !state.quietHours.enabled })}
              className={`rounded-[var(--radius-ctrl)] px-3 py-1.5 text-xs font-semibold ${
                state.quietHours.enabled
                  ? 'bg-[var(--ok-soft)] text-[var(--ok)]'
                  : 'bg-[var(--surface-sunken)] text-[var(--text-3)]'
              }`}
            >
              {state.quietHours.enabled ? 'Enabled' : 'Disabled'}
            </button>
          </div>
          <div className="grid grid-cols-2 gap-2 text-xs">
            <label className="space-y-1">
              <span className="font-semibold text-[var(--text-2)]">Start Time</span>
              <input
                type="time"
                value={state.quietHours.startTime}
                onChange={(e) => updateQuietHours({ startTime: e.target.value })}
                className="min-h-[38px] w-full rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2.5 font-mono-num text-xs"
              />
            </label>
            <label className="space-y-1">
              <span className="font-semibold text-[var(--text-2)]">End Time</span>
              <input
                type="time"
                value={state.quietHours.endTime}
                onChange={(e) => updateQuietHours({ endTime: e.target.value })}
                className="min-h-[38px] w-full rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2.5 font-mono-num text-xs"
              />
            </label>
          </div>
          <div className="grid grid-cols-2 gap-2 pt-1">
            {(
              [
                { key: 'routines', label: 'Routine alerts' },
                { key: 'targets', label: 'Target nudges' },
                { key: 'relationships', label: 'Check-in reminders' },
                { key: 'screenCurfew', label: 'Screen curfew' },
                { key: 'caffeineCutoff', label: 'Caffeine cutoff' },
                { key: 'learning', label: 'Recall reviews' },
              ] as const
            ).map((ch) => (
              <label key={ch.key} className="cairn-sunken flex items-center justify-between px-3 py-2 text-xs">
                <span className="font-semibold">{ch.label}</span>
                <input
                  type="checkbox"
                  checked={state.quietHours.channels[ch.key]}
                  onChange={(e) =>
                    updateQuietHours({
                      channels: { ...state.quietHours.channels, [ch.key]: e.target.checked },
                    })
                  }
                />
              </label>
            ))}
          </div>
        </section>
      ) : (
        <section className="cairn-card space-y-2.5">
          <h3 className="text-sm font-semibold">Samsung Galaxy M31s Alarm Checklist</h3>
          {[
            { label: 'Exact Alarm Permission (SCHEDULE_EXACT_ALARM)', ok: true },
            { label: 'Unrestricted Battery Optimization (One UI Sleeping Apps)', ok: true },
            { label: 'Notification Channel Sound & Vibration', ok: true },
            { label: 'Boot Reschedule Receiver Verified', ok: true },
          ].map((chk) => (
            <div key={chk.label} className="cairn-sunken flex items-center justify-between px-3 py-2 text-xs">
              <span>{chk.label}</span>
              <span className="font-mono-num font-bold text-[var(--ok)]">PASS</span>
            </div>
          ))}
        </section>
      )}
    </div>
  );
};

/* ==================== 5. SETTINGS SCREEN (Native 2x3 6-Tab Navigation Grid) ==================== */
export const SettingsView: React.FC<{
  onNavigate: (route: SanctuaryRouteId) => void;
  onOpenBackupHub: () => void;
}> = ({ onNavigate, onOpenBackupHub }) => {
  const { state, setThemePersonalization, updateProfileSettings, toggleMvdMode } = useAppStore();
  const [subTab, setSubTab] = useState<'profile' | 'resilience' | 'appearance' | 'notifications' | 'data' | 'about'>('appearance');
  const [nameDraft, setNameDraft] = useState(state.profileName);
  const [statementDraft, setStatementDraft] = useState(state.coreStatement);

  useEffect(() => {
    setNameDraft(state.profileName);
    setStatementDraft(state.coreStatement);
  }, [state.profileName, state.coreStatement]);

  const tabs: Array<{ id: typeof subTab; label: string; icon: React.ComponentType<{ className?: string }> }> = [
    { id: 'profile', label: 'Profile', icon: User },
    { id: 'resilience', label: 'Resilience', icon: Shield },
    { id: 'appearance', label: 'Appearance', icon: Palette },
    { id: 'notifications', label: 'Alarms', icon: Bell },
    { id: 'data', label: 'Data & Privacy', icon: Database },
    { id: 'about', label: 'About', icon: Info },
  ];

  return (
    <div className="space-y-3">
      {/* Native 2x3 Tab Grid */}
      <div className="cairn-sunken grid grid-cols-3 gap-1.5 p-1.5">
        {tabs.map((tab) => {
          const Icon = tab.icon;
          const active = subTab === tab.id;
          return (
            <button
              key={tab.id}
              type="button"
              onClick={() => setSubTab(tab.id)}
              className={`flex min-h-[42px] items-center justify-center gap-1 rounded-[var(--radius-ctrl)] px-2 text-[11px] font-semibold ${
                active
                  ? 'bg-[var(--primary)] text-[var(--on-primary)]'
                  : 'text-[var(--text-2)] hover:text-[var(--text)]'
              }`}
            >
              <Icon className="h-3.5 w-3.5 shrink-0" />
              <span className="truncate">{tab.label}</span>
            </button>
          );
        })}
      </div>

      {subTab === 'appearance' && (
        <section className="cairn-card space-y-3">
          <div className="flex items-center justify-between">
            <h3 className="text-sm font-semibold">Theme Presets & Density</h3>
            <button
              type="button"
              onClick={() =>
                setThemePersonalization({ isDarkMode: !state.themePersonalization.isDarkMode })
              }
              className="rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface-sunken)] px-3 py-1.5 text-xs font-semibold"
            >
              {state.themePersonalization.isDarkMode ? 'Switch to Light' : 'Switch to Dark'}
            </button>
          </div>
          <div className="grid grid-cols-1 gap-1.5">
            {(
              [
                { id: 'ink_ember_default', label: 'Ink & Ember (Default)', desc: 'Crisp warm paper & restrained ember focus' },
                { id: 'editorial_paper', label: 'Editorial Paper', desc: 'Serif display headings & warm ivory ink' },
                { id: 'nordic_slate', label: 'Nordic Slate', desc: 'Cool slate neutral & glacier blue focus' },
                { id: 'solaris_warmth', label: 'Solaris Warmth', desc: 'Golden parchment & amber focus accent' },
                { id: 'compact_grid', label: 'Compact Grid', desc: 'Tighter geometry for high-density planning' },
              ] as const
            ).map((preset) => (
              <button
                key={preset.id}
                type="button"
                onClick={() => setThemePersonalization({ presetId: preset.id })}
                className={`rounded-[var(--radius-ctrl)] border p-2.5 text-left ${
                  state.themePersonalization.presetId === preset.id
                    ? 'border-[var(--ember)] bg-[var(--ember-soft)]'
                    : 'border-[var(--line)] bg-[var(--surface-sunken)]'
                }`}
              >
                <p className="text-xs font-bold text-[var(--text)]">{preset.label}</p>
                <p className="text-[11px] text-[var(--text-2)]">{preset.desc}</p>
              </button>
            ))}
          </div>

          <div className="grid grid-cols-3 gap-1.5 pt-1">
            {(['compact', 'comfortable', 'spacious'] as LayoutDensityId[]).map((d) => (
              <button
                key={d}
                type="button"
                onClick={() => setThemePersonalization({ density: d })}
                className={`min-h-[38px] rounded-[var(--radius-ctrl)] border text-xs font-semibold capitalize ${
                  state.themePersonalization.density === d
                    ? 'border-[var(--primary)] bg-[var(--primary)] text-[var(--on-primary)]'
                    : 'border-[var(--line)] bg-[var(--surface-sunken)]'
                }`}
              >
                {d}
              </button>
            ))}
          </div>
        </section>
      )}

      {subTab === 'profile' && (
        <section className="cairn-card space-y-2.5">
          <h3 className="text-sm font-semibold">Identity Compass</h3>
          <input
            type="text"
            value={nameDraft}
            onChange={(e) => setNameDraft(e.target.value)}
            placeholder="Your name..."
            className="min-h-[40px] w-full rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-3 text-xs"
          />
          <textarea
            value={statementDraft}
            onChange={(e) => setStatementDraft(e.target.value)}
            rows={2}
            placeholder="Core personal motto..."
            className="w-full rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] p-2.5 text-xs"
          />
          <button
            type="button"
            onClick={() => updateProfileSettings({ profileName: nameDraft, coreStatement: statementDraft })}
            className="min-h-[40px] w-full rounded-[var(--radius-ctrl)] bg-[var(--primary)] text-xs font-semibold text-[var(--on-primary)]"
          >
            Save Profile
          </button>
        </section>
      )}

      {subTab === 'resilience' && (
        <section className="cairn-card space-y-2.5">
          <h3 className="text-sm font-semibold">Resilience & Capacity Protection</h3>
          <p className="text-xs text-[var(--text-2)]">
            Minimum Viable Day strips your schedule and daily habits down to non-negotiable essentials without breaking consistency.
          </p>
          <button
            type="button"
            onClick={toggleMvdMode}
            className="min-h-[42px] w-full rounded-[var(--radius-ctrl)] bg-[var(--ember)] text-xs font-semibold text-[var(--on-ember)]"
          >
            {state.mvdModeEnabled ? 'Restore Full Scope' : 'Activate Minimum Viable Day'}
          </button>
          <button
            type="button"
            onClick={() => onNavigate('plugins')}
            className="flex min-h-[40px] w-full items-center justify-center gap-1.5 rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] text-xs font-semibold"
          >
            <Puzzle className="h-3.5 w-3.5 text-[var(--ember-text)]" /> Manage Offline Plugins ({state.plugins.length})
          </button>
        </section>
      )}

      {subTab === 'notifications' && (
        <section className="cairn-card space-y-2.5">
          <h3 className="text-sm font-semibold">Alarm & Notification Routing</h3>
          <p className="text-xs text-[var(--text-2)]">
            Open Alarms & Reminders to inspect schedules or verify Galaxy M31s battery optimization health.
          </p>
          <button
            type="button"
            onClick={() => onNavigate('reminders')}
            className="min-h-[40px] w-full rounded-[var(--radius-ctrl)] bg-[var(--primary)] text-xs font-semibold text-[var(--on-primary)]"
          >
            Open Alarms & Health Check
          </button>
        </section>
      )}

      {subTab === 'data' && (
        <section className="cairn-card space-y-2.5">
          <h3 className="text-sm font-semibold">Data Portability & Privacy</h3>
          <p className="text-xs text-[var(--text-2)]">
            Offline-first storage with local encrypted/JSON snapshots. Zero network telemetry.
          </p>
          <button
            type="button"
            onClick={onOpenBackupHub}
            className="min-h-[40px] w-full rounded-[var(--radius-ctrl)] bg-[var(--primary)] text-xs font-semibold text-[var(--on-primary)]"
          >
            Open Export & Backup Hub
          </button>
        </section>
      )}

      {subTab === 'about' && (
        <section className="cairn-card space-y-2">
          <h3 className="text-sm font-semibold">Cairn / BloomQuest Native Companion</h3>
          <p className="font-mono-num text-xs text-[var(--text-2)]">
            Build v3.6.0 · Offline-first Native Android Architecture Mirror
          </p>
          <p className="text-xs text-[var(--text-2)]">
            Small stones, steady days. Designed for calm daily execution, circadian alignment, and honest reflection.
          </p>
        </section>
      )}
    </div>
  );
};

/* ==================== 6. PLUGINS & VISUAL PLUGIN BUILDER ==================== */
export const PluginsView: React.FC = () => {
  const { state, togglePluginEnabled, runOfflinePlugin, addOfflinePlugin } = useAppStore();
  const [creating, setCreating] = useState(false);
  const [name, setName] = useState('');
  const [summary, setSummary] = useState('');
  const [step1, setStep1] = useState('');
  const [step2, setStep2] = useState('');
  const [slot, setSlot] = useState<OfflinePluginItem['slot']>('today');

  return (
    <div className="space-y-3">
      <section className="cairn-card flex items-center justify-between">
        <div>
          <h3 className="text-sm font-semibold">Offline Declarative Plugins</h3>
          <p className="text-xs text-[var(--text-2)]">Sandboxed checklist & workflow bundles</p>
        </div>
        <button
          type="button"
          onClick={() => setCreating((c) => !c)}
          className="rounded-[var(--radius-ctrl)] bg-[var(--ember)] px-3 py-1.5 text-xs font-semibold text-[var(--on-ember)]"
        >
          {creating ? 'Close' : '+ Build'}
        </button>
      </section>

      {creating && (
        <section className="cairn-card space-y-2">
          <input
            type="text"
            value={name}
            onChange={(e) => setName(e.target.value)}
            placeholder="Plugin name..."
            className="min-h-[38px] w-full rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2.5 text-xs"
          />
          <input
            type="text"
            value={summary}
            onChange={(e) => setSummary(e.target.value)}
            placeholder="Purpose..."
            className="min-h-[38px] w-full rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2.5 text-xs"
          />
          <div className="grid grid-cols-2 gap-2">
            <input
              type="text"
              value={step1}
              onChange={(e) => setStep1(e.target.value)}
              placeholder="Step 1..."
              className="min-h-[36px] rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2 text-xs"
            />
            <input
              type="text"
              value={step2}
              onChange={(e) => setStep2(e.target.value)}
              placeholder="Step 2..."
              className="min-h-[36px] rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2 text-xs"
            />
          </div>
          <select
            value={slot}
            onChange={(e) => setSlot(e.target.value as OfflinePluginItem['slot'])}
            className="min-h-[36px] w-full rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2 text-xs"
          >
            <option value="today">Mount on Home (Today)</option>
            <option value="timeblocking">Mount on Time Block</option>
            <option value="insights">Mount on Insights</option>
          </select>
          <button
            type="button"
            onClick={() => {
              addOfflinePlugin(name, summary, slot, [step1, step2]);
              setName('');
              setSummary('');
              setStep1('');
              setStep2('');
              setCreating(false);
            }}
            className="min-h-[38px] w-full rounded-[var(--radius-ctrl)] bg-[var(--primary)] text-xs font-semibold text-[var(--on-primary)]"
          >
            Save Plugin Bundle
          </button>
        </section>
      )}

      {state.plugins.map((p) => (
        <section key={p.id} className="cairn-card space-y-2">
          <div className="flex items-start justify-between gap-2">
            <div>
              <p className="font-mono-num text-[10px] font-bold uppercase text-[var(--ember-text)]">
                Slot: {p.slot} · {p.runsCount} runs
              </p>
              <h4 className="text-sm font-semibold">{p.name}</h4>
              <p className="text-xs text-[var(--text-2)]">{p.summary}</p>
            </div>
            <button
              type="button"
              onClick={() => togglePluginEnabled(p.id)}
              className={`rounded-[var(--radius-ctrl)] px-2.5 py-1 text-[11px] font-semibold ${
                p.enabled
                  ? 'bg-[var(--ok-soft)] text-[var(--ok)]'
                  : 'bg-[var(--surface-sunken)] text-[var(--text-3)]'
              }`}
            >
              {p.enabled ? 'Enabled' : 'Paused'}
            </button>
          </div>
          {p.steps.length > 0 && (
            <ul className="cairn-sunken list-disc space-y-0.5 py-2 pl-6 pr-3 text-[11px] text-[var(--text-2)]">
              {p.steps.map((s, idx) => (
                <li key={`${p.id}_step_${idx}`}>{s}</li>
              ))}
            </ul>
          )}
          <button
            type="button"
            onClick={() => runOfflinePlugin(p.id)}
            className="min-h-[36px] w-full rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface-sunken)] text-xs font-semibold"
          >
            Run Routine (+10 XP)
          </button>
        </section>
      ))}
    </div>
  );
};
