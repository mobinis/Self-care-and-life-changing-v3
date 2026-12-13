import React, { useEffect, useMemo, useState } from 'react';
import { useApp } from '../../context/AppContext';
import {
  Check,
  ChevronDown,
  ChevronUp,
  Coins,
  Compass,
  Gauge,
  Gem,
  Hammer,
  HeartHandshake,
  HelpCircle,
  LayoutGrid,
  PenLine,
  Scale,
  Send,
  ShieldCheck,
  Sparkles,
  Target,
  Utensils,
  VolumeX,
  Waves,
} from 'lucide-react';
import { soundManager } from '../../utils/soundHaptics';
import { DateUtils } from '../../utils/dateUtils';
import {
  FRANKLIN_VIRTUES,
  buildFranklinWeeklyMatrix,
  saveVirtueReflectionInRecords,
  toggleVirtueInRecords,
  type FranklinVirtueSpec,
  type VirtueIconKey,
} from '../../utils/virtueEngine';

export type { VirtueIconKey, FranklinVirtueSpec };
export { FRANKLIN_VIRTUES };

const VIRTUE_ICON_MAP: Record<VirtueIconKey, React.ComponentType<{ className?: string }>> = {
  utensils: Utensils,
  volume_x: VolumeX,
  layout_grid: LayoutGrid,
  target: Target,
  coins: Coins,
  hammer: Hammer,
  shield_check: ShieldCheck,
  scale: Scale,
  gauge: Gauge,
  sparkles: Sparkles,
  waves: Waves,
  heart_handshake: HeartHandshake,
  compass: Compass,
};

export const VirtueLedgerCard: React.FC = () => {
  const {
    state,
    setState,
    awardXp,
    addLearnedItem,
    openJournalWithLink,
    showToast,
  } = useApp();
  const today = DateUtils.todayStr();

  const currentRecord = useMemo(
    () =>
      (state.virtueRecords || []).find(r => r.date === today) || {
        date: today,
        virtues: {},
        eveningReflection: '',
        timestamp: Date.now(),
      },
    [state.virtueRecords, today]
  );

  const [viewMode, setViewMode] = useState<'today' | 'matrix'>('today');
  const [expandedVirtueKey, setExpandedVirtueKey] = useState<string | null>(null);
  const [eveningText, setEveningText] = useState(currentRecord.eveningReflection || '');

  useEffect(() => {
    setEveningText(currentRecord.eveningReflection || '');
  }, [currentRecord.eveningReflection]);

  const weeklyMatrix = useMemo(
    () => buildFranklinWeeklyMatrix(state.virtueRecords, today),
    [state.virtueRecords, today]
  );

  const focusSpec = weeklyMatrix.focusVirtue.virtue;
  const FocusIcon = VIRTUE_ICON_MAP[focusSpec.iconKey] || Scale;
  const strongestSpec = weeklyMatrix.strongestVirtueKey
    ? FRANKLIN_VIRTUES.find(v => v.key === weeklyMatrix.strongestVirtueKey) || null
    : null;
  const growthEdgeSpec = weeklyMatrix.growthEdgeVirtueKey
    ? FRANKLIN_VIRTUES.find(v => v.key === weeklyMatrix.growthEdgeVirtueKey) || null
    : null;

  const handleToggleVirtue = (virtueKey: string) => {
    soundManager.playChime('click');
    const { nextRecords, newlyUpheld } = toggleVirtueInRecords(
      state.virtueRecords,
      today,
      virtueKey
    );

    setState(prev => ({
      ...prev,
      virtueRecords: nextRecords,
    }));

    const spec = FRANKLIN_VIRTUES.find(v => v.key === virtueKey);
    if (newlyUpheld && spec) {
      awardXp(5, `Upheld virtue: ${spec.name}`);
      showToast(`Virtue upheld: ${spec.name} (+5 XP)`);
    }
  };

  const handleSaveReflection = (e: React.FormEvent) => {
    e.preventDefault();
    if (!eveningText.trim()) return;

    soundManager.playChime('success');
    const nextRecords = saveVirtueReflectionInRecords(
      state.virtueRecords,
      today,
      eveningText
    );

    setState(prev => ({
      ...prev,
      virtueRecords: nextRecords,
    }));

    awardXp(15, 'Franklin evening examination completed');
    showToast('Evening virtue examination saved (+15 XP)');
  };

  const handleJournalVirtue = (spec: FranklinVirtueSpec) => {
    soundManager.playChime('click');
    openJournalWithLink(
      {
        targetType: 'virtue',
        targetId: spec.key,
        labelSnapshot: spec.name,
      },
      'freewrite'
    );
  };

  const handleSavePrincipleLesson = (spec: FranklinVirtueSpec) => {
    addLearnedItem({
      title: `${spec.name} — Golden Mean Principle`,
      takeaway: `${spec.motto} ${spec.psychologicalMechanism} Practice cue: ${spec.implementationCue}`,
      pillarId: 'mind',
      category: 'Character & Stoic Craft',
      sourceType: 'experience',
      sourceTitle: 'Franklin 13 Virtues',
      recallPrompt: `What is your if-then implementation cue for practicing ${spec.name}?`,
      recallAnswer: spec.implementationCue,
    });
  };

  const markedCount = Object.values(currentRecord.virtues).filter(Boolean).length;

  return (
    <div className="flex flex-col gap-4 p-4 sm:p-5 rounded-xl bg-[var(--surface)] border border-[var(--line)]">
      {/* Header */}
      <div className="flex items-start sm:items-center justify-between gap-3 pb-3 border-b border-[var(--line)] flex-wrap">
        <div className="flex items-center gap-2.5 min-w-0">
          <div className="w-10 h-10 rounded-xl bg-[var(--surface-sunken)] text-[var(--ember-text)] border border-[var(--line)] flex items-center justify-center shrink-0">
            <Scale className="w-5 h-5 stroke-[1.75]" />
          </div>
          <div className="min-w-0">
            <h3 className="text-base font-semibold text-[var(--text)] leading-tight">
              Franklin Virtue &amp; Character Ledger
            </h3>
            <p className="text-xs text-[var(--text-2)] tabular-nums mt-0.5">
              13 Virtues · Week {weeklyMatrix.focusVirtue.cycleWeek}/13 (Cycle {weeklyMatrix.focusVirtue.quarterCycle}/4) · {weeklyMatrix.adherencePct}% 7-day adherence
            </p>
          </div>
        </div>

        <div className="flex items-center gap-3 shrink-0">
          <div className="text-right tabular-nums">
            <span className="text-sm font-mono font-semibold text-[var(--ember-text)]">
              {markedCount} / 13
            </span>
            <div className="text-[11px] text-[var(--text-2)]">upheld today</div>
          </div>
        </div>
      </div>

      {/* 13-Week Cyclical Focus Virtue Spotlight (Authentic Franklin Method + Aristotle's Golden Mean + Gollwitzer Cue) */}
      <div className="p-3.5 sm:p-4 rounded-xl bg-[var(--surface-sunken)] border border-[var(--ember)]/40 flex flex-col gap-2.5">
        <div className="flex items-start justify-between gap-3 flex-wrap">
          <div className="flex items-start gap-2.5 min-w-0 flex-1">
            <div className="w-9 h-9 rounded-lg bg-[var(--ember-soft)] border border-[var(--ember)]/30 text-[var(--ember-text)] flex items-center justify-center shrink-0">
              <FocusIcon className="w-4 h-4 stroke-[1.75]" />
            </div>
            <div className="min-w-0">
              <div className="text-[11px] font-medium text-[var(--ember-text)] tabular-nums">
                Week {weeklyMatrix.focusVirtue.cycleWeek} Focus Virtue · #{focusSpec.order} of 13
              </div>
              <h4 className="text-sm font-semibold text-[var(--text)] mt-0.5">
                {focusSpec.name} — &ldquo;{focusSpec.motto}&rdquo;
              </h4>
            </div>
          </div>

          <button
            type="button"
            onClick={() => handleToggleVirtue(focusSpec.key)}
            aria-pressed={!!currentRecord.virtues[focusSpec.key]}
            className={`min-h-[44px] px-3.5 py-2 rounded-lg text-xs font-semibold flex items-center gap-1.5 border transition-colors shrink-0 ${
              currentRecord.virtues[focusSpec.key]
                ? 'bg-[var(--primary)] border-[var(--primary)] text-[var(--on-primary)]'
                : 'bg-[var(--surface)] border-[var(--line)] text-[var(--text)] hover:border-[var(--line-strong)]'
            }`}
          >
            <Check className="w-3.5 h-3.5 stroke-[2.25]" />
            <span>{currentRecord.virtues[focusSpec.key] ? 'Upheld Today' : 'Mark Upheld'}</span>
          </button>
        </div>

        <div className="grid grid-cols-1 md:grid-cols-2 gap-2.5 text-xs pt-1 border-t border-[var(--line)]">
          <div>
            <span className="text-[11px] font-semibold text-[var(--text-2)] block">
              Aristotle&apos;s Golden Mean &amp; Mechanism
            </span>
            <p className="text-[11px] text-[var(--text)] mt-0.5 leading-relaxed">
              {focusSpec.goldenMean} — {focusSpec.psychologicalMechanism}
            </p>
          </div>
          <div>
            <span className="text-[11px] font-semibold text-[var(--ok)] block">
              Implementation Intention (If-Then Cue)
            </span>
            <p className="text-[11px] text-[var(--text)] mt-0.5 leading-relaxed">
              {focusSpec.implementationCue}
            </p>
          </div>
        </div>

        <div className="flex items-center gap-2 flex-wrap pt-1">
          <button
            type="button"
            onClick={() => handleJournalVirtue(focusSpec)}
            className="min-h-[44px] px-3 py-1.5 rounded-lg bg-[var(--surface)] border border-[var(--line)] hover:border-[var(--line-strong)] text-xs font-medium text-[var(--ember-text)] flex items-center gap-1.5"
          >
            <PenLine className="w-3.5 h-3.5 stroke-[1.75]" />
            <span>Reflect on {focusSpec.name} in Journal</span>
          </button>
          <button
            type="button"
            onClick={() => handleSavePrincipleLesson(focusSpec)}
            className="min-h-[44px] px-3 py-1.5 rounded-lg bg-[var(--surface)] border border-[var(--line)] hover:border-[var(--line-strong)] text-xs font-medium text-[var(--text)] flex items-center gap-1.5"
          >
            <Gem className="w-3.5 h-3.5 stroke-[1.75] text-[var(--ok)]" />
            <span>Save Principle to Things I Learned</span>
          </button>
        </div>
      </div>

      {/* Mode Switcher: Daily Examination vs Weekly 7-Day Matrix */}
      <div className="grid grid-cols-2 gap-1.5 p-1 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)]">
        <button
          type="button"
          onClick={() => {
            soundManager.playChime('click');
            setViewMode('today');
          }}
          aria-pressed={viewMode === 'today'}
          className={`min-h-[44px] px-3 py-2 rounded-lg text-xs font-medium transition-colors ${
            viewMode === 'today'
              ? 'bg-[var(--primary)] text-[var(--on-primary)] font-semibold'
              : 'text-[var(--text-2)] hover:text-[var(--text)]'
          }`}
        >
          Daily Examination ({markedCount}/13)
        </button>
        <button
          type="button"
          onClick={() => {
            soundManager.playChime('click');
            setViewMode('matrix');
          }}
          aria-pressed={viewMode === 'matrix'}
          className={`min-h-[44px] px-3 py-2 rounded-lg text-xs font-medium transition-colors ${
            viewMode === 'matrix'
              ? 'bg-[var(--primary)] text-[var(--on-primary)] font-semibold'
              : 'text-[var(--text-2)] hover:text-[var(--text)]'
          }`}
        >
          Weekly 7-Day Matrix ({weeklyMatrix.adherencePct}%)
        </button>
      </div>

      {/* VIEW A: 13 Virtues Interactive Cards + Mechanism Disclosure */}
      {viewMode === 'today' && (
        <div className="grid grid-cols-1 sm:grid-cols-2 gap-2.5">
          {FRANKLIN_VIRTUES.map(v => {
            const isUpheld = !!currentRecord.virtues[v.key];
            const isExpanded = expandedVirtueKey === v.key;
            const isFocus = v.key === focusSpec.key;
            const VIcon = VIRTUE_ICON_MAP[v.iconKey] || Scale;
            const rowStat = weeklyMatrix.rows.find(r => r.virtue.key === v.key);

            return (
              <div
                key={v.key}
                className={`p-3 rounded-xl border transition-colors flex flex-col gap-2 ${
                  isUpheld
                    ? 'bg-[var(--ember-soft)] border-[var(--ember)] text-[var(--text)]'
                    : isFocus
                      ? 'bg-[var(--surface-sunken)] border-[var(--ember)]/45 text-[var(--text)]'
                      : 'bg-[var(--surface-sunken)] border-[var(--line)] text-[var(--text-2)]'
                }`}
              >
                <div className="flex items-start gap-2.5">
                  <button
                    type="button"
                    onClick={() => handleToggleVirtue(v.key)}
                    aria-pressed={isUpheld}
                    aria-label={isUpheld ? `Unmark ${v.name}` : `Mark ${v.name} upheld today`}
                    className={`min-w-[44px] min-h-[44px] rounded-xl flex items-center justify-center shrink-0 border transition-colors ${
                      isUpheld
                        ? 'bg-[var(--primary)] border-[var(--primary)] text-[var(--on-primary)]'
                        : 'bg-[var(--surface)] border-[var(--line)] text-[var(--text-2)] hover:border-[var(--line-strong)]'
                    }`}
                  >
                    {isUpheld ? (
                      <Check className="w-4 h-4 stroke-[2.5]" />
                    ) : (
                      <VIcon className="w-4 h-4 stroke-[1.75]" />
                    )}
                  </button>

                  <div className="min-w-0 flex-1">
                    <div className="flex items-center justify-between gap-2">
                      <span className="text-xs font-semibold text-[var(--text)]">
                        {v.order}. {v.name}
                      </span>
                      <span className="text-[11px] font-mono tabular-nums text-[var(--text-2)]">
                        {rowStat ? `${rowStat.daysUpheld}/7d` : '0/7d'}
                      </span>
                    </div>
                    <p className="text-[11px] text-[var(--text-2)] mt-0.5 leading-snug">
                      {v.motto}
                    </p>
                  </div>

                  <button
                    type="button"
                    onClick={() => setExpandedVirtueKey(isExpanded ? null : v.key)}
                    aria-expanded={isExpanded}
                    aria-label={isExpanded ? `Hide ${v.name} science` : `Show ${v.name} science`}
                    className="min-w-[44px] min-h-[44px] rounded-lg text-[var(--text-2)] hover:text-[var(--text)] flex items-center justify-center shrink-0"
                  >
                    {isExpanded ? <ChevronUp className="w-4 h-4" /> : <ChevronDown className="w-4 h-4" />}
                  </button>
                </div>

                {isExpanded && (
                  <div className="pt-2 border-t border-[var(--line)] flex flex-col gap-2 text-[11px] text-[var(--text-2)]">
                    <div>
                      <span className="font-semibold text-[var(--text)]">Golden Mean: </span>
                      <span>{v.goldenMean}</span>
                    </div>
                    <div>
                      <span className="font-semibold text-[var(--text)]">Why it works: </span>
                      <span>{v.psychologicalMechanism}</span>
                    </div>
                    <div>
                      <span className="font-semibold text-[var(--ok)]">If-Then Cue: </span>
                      <span>{v.implementationCue}</span>
                    </div>
                    <div className="flex items-center gap-2 flex-wrap pt-1">
                      <button
                        type="button"
                        onClick={() => handleJournalVirtue(v)}
                        className="min-h-[44px] px-3 py-1.5 rounded-lg bg-[var(--surface)] border border-[var(--line)] text-xs font-medium text-[var(--ember-text)] flex items-center gap-1"
                      >
                        <PenLine className="w-3.5 h-3.5" />
                        <span>Journal</span>
                      </button>
                      <button
                        type="button"
                        onClick={() => handleSavePrincipleLesson(v)}
                        className="min-h-[44px] px-3 py-1.5 rounded-lg bg-[var(--surface)] border border-[var(--line)] text-xs font-medium text-[var(--text)] flex items-center gap-1"
                      >
                        <Gem className="w-3.5 h-3.5 text-[var(--ok)]" />
                        <span>Extract Lesson</span>
                      </button>
                    </div>
                  </div>
                )}
              </div>
            );
          })}
        </div>
      )}

      {/* VIEW B: Benjamin Franklin's Authentic 7-Day Grid Matrix */}
      {viewMode === 'matrix' && (
        <div className="flex flex-col gap-3">
          <div className="flex items-center justify-between gap-2 text-xs text-[var(--text-2)] flex-wrap tabular-nums">
            <span>
              Total marks: <strong className="text-[var(--text)]">{weeklyMatrix.totalMarks}/{weeklyMatrix.possibleMarks}</strong> ({weeklyMatrix.adherencePct}%)
            </span>
            <span>
              {strongestSpec ? `Strongest: ${strongestSpec.name}` : 'Mark any virtue to track trends'}
              {growthEdgeSpec ? ` · Growth edge: ${growthEdgeSpec.name}` : ''}
            </span>
          </div>

          <div className="overflow-x-auto rounded-xl border border-[var(--line)] bg-[var(--surface-sunken)]">
            <table className="w-full text-left border-collapse text-xs tabular-nums">
              <thead>
                <tr className="border-b border-[var(--line)] text-[var(--text-2)]">
                  <th className="py-2.5 px-3 font-medium">Virtue</th>
                  {weeklyMatrix.weekDates.map(d => (
                    <th key={d} className="py-2.5 px-1.5 text-center font-mono text-[11px]">
                      {d.slice(5)}
                    </th>
                  ))}
                  <th className="py-2.5 px-3 text-right font-medium">7d</th>
                </tr>
              </thead>
              <tbody>
                {weeklyMatrix.rows.map(row => (
                  <tr
                    key={row.virtue.key}
                    className={`border-b last:border-b-0 border-[var(--line)] ${
                      row.isFocusVirtue ? 'bg-[var(--ember-soft)]/50' : ''
                    }`}
                  >
                    <td className="py-2 px-3 font-medium text-[var(--text)] whitespace-nowrap">
                      {row.virtue.order}. {row.virtue.name}
                      {row.isFocusVirtue ? ' *' : ''}
                    </td>
                    {row.dayMarks.map((upheld, idx) => (
                      <td key={weeklyMatrix.weekDates[idx]} className="py-2 px-1.5 text-center">
                        <span
                          aria-label={`${row.virtue.name} ${weeklyMatrix.weekDates[idx]} ${upheld ? 'upheld' : 'unmarked'}`}
                          className={`inline-flex items-center justify-center w-6 h-6 rounded-md border text-[11px] font-semibold ${
                            upheld
                              ? 'bg-[var(--ok)] border-[var(--ok)] text-[var(--on-primary)]'
                              : 'bg-[var(--surface)] border-[var(--line)] text-[var(--text-3)]'
                          }`}
                        >
                          {upheld ? '✓' : '·'}
                        </span>
                      </td>
                    ))}
                    <td className="py-2 px-3 text-right font-mono text-[var(--ember-text)]">
                      {row.daysUpheld}/7
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      )}

      {/* Evening Self-Examination Prompt */}
      <form
        onSubmit={handleSaveReflection}
        className="p-3.5 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] flex flex-col gap-2.5 mt-1"
      >
        <div className="flex items-center justify-between gap-2 flex-wrap">
          <label
            htmlFor="franklin-evening-reflection"
            className="text-xs font-medium text-[var(--warn)] uppercase tracking-wider flex items-center gap-1.5"
          >
            <HelpCircle className="w-3.5 h-3.5" />
            <span>Evening Self-Examination Prompt</span>
          </label>
          <span className="text-[11px] text-[var(--text-2)]">&ldquo;What good have I done today?&rdquo;</span>
        </div>

        <textarea
          id="franklin-evening-reflection"
          value={eveningText}
          onChange={e => setEveningText(e.target.value)}
          rows={3}
          placeholder="Where did I uphold my principles? Where did I falter or experience friction? What will I adjust tomorrow?"
          className="w-full p-2.5 rounded-[10px] bg-[var(--surface)] border border-[var(--line)] text-xs text-[var(--text)] placeholder-[var(--text-3)] outline-hidden focus:border-[var(--line-strong)] resize-none leading-relaxed"
        />

        <div className="flex items-center justify-between gap-2 flex-wrap">
          <button
            type="button"
            onClick={() => handleJournalVirtue(focusSpec)}
            className="min-h-[44px] py-2 px-3 rounded-[10px] bg-[var(--surface)] border border-[var(--line)] hover:border-[var(--line-strong)] text-xs font-medium text-[var(--ember-text)] flex items-center gap-1.5"
          >
            <PenLine className="w-3.5 h-3.5" />
            <span>Send to Journal Hub</span>
          </button>

          <button
            type="submit"
            disabled={!eveningText.trim()}
            className="min-h-[44px] py-2 px-4 rounded-[10px] bg-[var(--primary)] hover:opacity-90 text-[var(--on-primary)] text-xs font-semibold disabled:opacity-40 transition-opacity flex items-center gap-1.5"
          >
            <Send className="w-3.5 h-3.5" />
            <span>Save Examination (+15 XP)</span>
          </button>
        </div>
      </form>
    </div>
  );
};
