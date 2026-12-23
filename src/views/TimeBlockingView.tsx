import React, { useEffect, useMemo, useRef, useState } from 'react';
import {
  Calendar,
  ChevronLeft,
  ChevronRight,
  Clock,
  Inbox,
  LayoutGrid,
  Plus,
  SlidersHorizontal,
  Sparkles,
  BarChart3,
  Undo2,
} from 'lucide-react';
import {
  buildCopyDayBlocks,
  computeDayRhythm,
  formatShortDateHeading,
  normalizeAlmanacTab,
  type AlmanacTabId,
} from '../engines/almanacCalendar';
import {
  addDays,
  buildSkyHorizonBands,
  calculateEndTime,
  findTimelineGaps,
  formatMinutes,
  resolveCurrentSkyPhase,
  todayStr,
} from '../engines/scienceAndSky';
import { useAppStore } from '../store/AppStore';
import { playAlmanacCue } from '../utils/almanacAudio';
import {
  AlmanacBlockModal,
  AlmanacPreferencesDrawer,
  HorizonStrip,
  blockToDraft,
  emptyBlockDraft,
  type BlockDraft,
} from '../components/almanac/AlmanacPrimitives';
import { AlmanacTodayTab } from '../components/almanac/AlmanacTodayTab';
import {
  AlmanacInboxTab,
  AlmanacMonthTab,
  AlmanacReviewTab,
  AlmanacWeekTab,
} from '../components/almanac/AlmanacCalendars';
import type { TimeBlockEnergy, TimeBlockTask, TimeBlockingModeId } from '../types';

const SOUND_PREF_KEY = 'cairn_almanac_sound_v1';

const TABS: Array<{ id: AlmanacTabId; label: string; icon: React.ComponentType<{ className?: string }> }> = [
  { id: 'today', label: 'Today', icon: Clock },
  { id: 'week', label: 'Week', icon: Calendar },
  { id: 'month', label: 'Month', icon: LayoutGrid },
  { id: 'inbox', label: 'Inbox', icon: Inbox },
  { id: 'review', label: 'Review', icon: BarChart3 },
];

export const TimeBlockingView: React.FC<{
  mode: TimeBlockingModeId;
  onChangeMode: (m: TimeBlockingModeId) => void;
  onOpenPlan?: () => void;
}> = ({ mode, onChangeMode, onOpenPlan }) => {
  const {
    state,
    toggleLowEnergyMode,
    createTimeBlock,
    updateBlock,
    deleteBlock,
    switchBlockScope,
    splitBlock,
    toggleBlockComplete,
    startFocusTimer,
    pauseResumeFocusTimer,
    toggleTimerRestMode,
    stepDownActiveTimer,
    extendActiveTimer,
    finishActiveTimer,
    logUnplannedTime,
    performDailyShutdown,
    updateCircadianConfig,
    showToast,
  } = useAppStore();

  const today = todayStr();
  const activeTab = normalizeAlmanacTab(mode);
  const [selectedDate, setSelectedDate] = useState(today);
  const [categoryFilter, setCategoryFilter] = useState('all');
  const [modalDraft, setModalDraft] = useState<BlockDraft | null>(null);
  const [prefsOpen, setPrefsOpen] = useState(false);
  const [celebratingBlockId, setCelebratingBlockId] = useState<string | null>(null);
  const [undoDeleted, setUndoDeleted] = useState<TimeBlockTask | null>(null);
  const [soundEnabled, setSoundEnabled] = useState<boolean>(() => {
    try {
      const saved = localStorage.getItem(SOUND_PREF_KEY);
      return saved === null ? true : saved === '1';
    } catch {
      return true;
    }
  });

  const prevTimerPhaseRef = useRef<string | null>(null);
  useEffect(() => {
    const curPhase = state.activeTimer?.phase ?? null;
    if (prevTimerPhaseRef.current === 'running' && curPhase === null) {
      playAlmanacCue('complete', soundEnabled);
    }
    prevTimerPhaseRef.current = curPhase;
  }, [state.activeTimer?.phase, soundEnabled]);

  useEffect(() => {
    if (!celebratingBlockId) return;
    const t = setTimeout(() => setCelebratingBlockId(null), 500);
    return () => clearTimeout(t);
  }, [celebratingBlockId]);

  useEffect(() => {
    if (!undoDeleted) return;
    const t = setTimeout(() => setUndoDeleted(null), 8000);
    return () => clearTimeout(t);
  }, [undoDeleted]);

  const toggleSound = () => {
    setSoundEnabled((prev) => {
      const next = !prev;
      try {
        localStorage.setItem(SOUND_PREF_KEY, next ? '1' : '0');
      } catch {
        // Ignore storage errors
      }
      if (next) playAlmanacCue('start', true);
      return next;
    });
  };

  const now = new Date();
  const nowMinutes = now.getHours() * 60 + now.getMinutes();
  const skyBands = useMemo(() => buildSkyHorizonBands(state.circadianConfig), [state.circadianConfig]);
  const { band: liveBand } = resolveCurrentSkyPhase(nowMinutes, state.circadianConfig);
  const isToday = selectedDate === today;

  const timelineBlocks = useMemo(
    () =>
      state.timeBlocks
        .filter((b) => b.date === selectedDate && b.inTimeline && b.status !== 'skipped')
        .sort((a, b) => a.scheduledTime.localeCompare(b.scheduledTime)),
    [state.timeBlocks, selectedDate]
  );

  const inboxBlocks = useMemo(
    () => state.timeBlocks.filter((b) => !b.inTimeline && !b.completed),
    [state.timeBlocks]
  );

  const gaps = useMemo(
    () => findTimelineGaps(state.timeBlocks, selectedDate, state.circadianConfig, 20),
    [state.timeBlocks, selectedDate, state.circadianConfig]
  );

  const rhythm = useMemo(
    () => computeDayRhythm(state.timeBlocks, selectedDate, state.circadianConfig),
    [state.timeBlocks, selectedDate, state.circadianConfig]
  );

  const dateMeta = formatShortDateHeading(selectedDate, today);

  const handleToggleComplete = (blockId: string) => {
    const target = state.timeBlocks.find((b) => b.id === blockId);
    toggleBlockComplete(blockId);
    if (target && !target.completed) {
      setCelebratingBlockId(blockId);
      playAlmanacCue('complete', soundEnabled);
    }
  };

  const handleDeleteWithUndo = (blockId: string) => {
    const target = state.timeBlocks.find((b) => b.id === blockId);
    if (target) setUndoDeleted(target);
    deleteBlock(blockId);
    setModalDraft(null);
  };

  const handleRestoreDeleted = () => {
    if (!undoDeleted) return;
    createTimeBlock({
      title: undoDeleted.title,
      date: undoDeleted.date,
      scheduledTime: undoDeleted.scheduledTime || undefined,
      durationMinutes: undoDeleted.estimatedDurationMinutes,
      category: undoDeleted.category,
      energy: undoDeleted.energy,
      inTimeline: undoDeleted.inTimeline,
      woopObstacle: undoDeleted.woopObstacle,
      woopPlan: undoDeleted.woopPlan,
    });
    setUndoDeleted(null);
  };

  const handleSaveModal = (draft: BlockDraft) => {
    if (draft.id) {
      updateBlock(draft.id, {
        title: draft.title,
        date: draft.date,
        scheduledTime: draft.inTimeline ? draft.scheduledTime : '',
        plannedEndTime: draft.inTimeline ? calculateEndTime(draft.scheduledTime, draft.durationMinutes) : undefined,
        estimatedDurationMinutes: draft.durationMinutes,
        actualDurationMinutes: draft.durationMinutes,
        category: draft.category,
        energy: draft.energy,
        inTimeline: draft.inTimeline,
        isProtectedRecovery: draft.isProtectedRecovery,
        woopObstacle: draft.woopObstacle.trim() || undefined,
        woopPlan: draft.woopPlan.trim() || undefined,
        notes: draft.notes.trim() || undefined,
      });
      showToast(`Saved '${draft.title}'`);
    } else {
      createTimeBlock({
        title: draft.title,
        date: draft.date,
        scheduledTime: draft.inTimeline ? draft.scheduledTime : undefined,
        durationMinutes: draft.durationMinutes,
        category: draft.category,
        energy: draft.energy,
        inTimeline: draft.inTimeline,
        woopObstacle: draft.woopObstacle.trim() || undefined,
        woopPlan: draft.woopPlan.trim() || undefined,
      });
    }
    setModalDraft(null);
  };

  const handleScheduleInboxIntoSlot = (inboxBlockId: string, startTime: string, date: string) => {
    const item = state.timeBlocks.find((b) => b.id === inboxBlockId);
    if (!item) return;
    updateBlock(inboxBlockId, {
      date,
      inTimeline: true,
      scheduledTime: startTime,
      plannedEndTime: calculateEndTime(startTime, item.estimatedDurationMinutes),
    });
    playAlmanacCue('start', soundEnabled);
    showToast(`Scheduled '${item.title}' at ${startTime}`);
  };

  const handleCopyYesterday = (targetDate: string) => {
    const sourceDate = addDays(targetDate, -1);
    const clones = buildCopyDayBlocks(state.timeBlocks, sourceDate, targetDate);
    if (clones.length === 0) {
      showToast('No blocks on the previous day to copy');
      return;
    }
    for (const c of clones) {
      createTimeBlock({
        title: c.title,
        date: c.date,
        scheduledTime: c.scheduledTime,
        durationMinutes: c.estimatedDurationMinutes,
        category: c.category,
        energy: c.energy,
        inTimeline: true,
        woopObstacle: c.woopObstacle,
        woopPlan: c.woopPlan,
      });
    }
    showToast(`Copied ${clones.length} blocks from ${sourceDate}`);
  };

  return (
    <div className="space-y-4">
      {/* ==================== CAIRN ALMANAC COMMAND HEADER ==================== */}
      <section className="cairn-card space-y-3 !p-3.5 sm:!p-4">
        <div className="flex items-center justify-between gap-2">
          {/* Date Identity & Stepper */}
          <div className="flex min-w-0 items-center gap-1.5 sm:gap-2">
            <div className="flex items-center gap-1 shrink-0">
              <button
                type="button"
                aria-label="Previous day"
                onClick={() => setSelectedDate((d) => addDays(d, activeTab === 'week' ? -7 : -1))}
                className="flex h-9 w-9 sm:h-10 sm:w-10 items-center justify-center rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] text-[var(--text-2)] hover:text-[var(--text)]"
              >
                <ChevronLeft className="h-4 w-4" />
              </button>
              <button
                type="button"
                aria-label="Next day"
                onClick={() => setSelectedDate((d) => addDays(d, activeTab === 'week' ? 7 : 1))}
                className="flex h-9 w-9 sm:h-10 sm:w-10 items-center justify-center rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] text-[var(--text-2)] hover:text-[var(--text)]"
              >
                <ChevronRight className="h-4 w-4" />
              </button>
            </div>
            <div className="min-w-0">
              <h1 className="font-display truncate text-base font-semibold tracking-tight text-[var(--text)] sm:text-lg">
                {dateMeta.title}
                <span className="ml-1.5 hidden text-xs font-normal text-[var(--text-2)] sm:inline">
                  {dateMeta.relative ? `${dateMeta.relative} · ${dateMeta.weekday}` : dateMeta.weekday}
                </span>
              </h1>
              <p className="truncate text-[10px] text-[var(--text-2)] sm:hidden">
                {dateMeta.relative ? `${dateMeta.relative} · ${dateMeta.weekday}` : dateMeta.weekday}
              </p>
            </div>
            {!isToday && (
              <button
                type="button"
                onClick={() => setSelectedDate(today)}
                className="min-h-[34px] shrink-0 rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] px-2 text-xs font-semibold text-[var(--text)] hover:border-[var(--ember)]"
              >
                Today
              </button>
            )}
          </div>

          {/* Primary Action + Plan Link + Preferences */}
          <div className="flex items-center gap-1.5 sm:gap-2 shrink-0">
            {onOpenPlan && (
              <button
                type="button"
                onClick={onOpenPlan}
                className="hidden min-h-[40px] items-center gap-1 rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2.5 text-xs font-semibold text-[var(--text-2)] hover:text-[var(--text)] sm:inline-flex"
              >
                ← Plan
              </button>
            )}
            <button
              type="button"
              onClick={() => setPrefsOpen(true)}
              aria-label="Planner preferences"
              className="flex h-10 w-10 items-center justify-center rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] text-[var(--text-2)] hover:text-[var(--text)]"
            >
              <SlidersHorizontal className="h-4 w-4" />
            </button>
            <button
              type="button"
              onClick={() =>
                setModalDraft(emptyBlockDraft(selectedDate, '09:00', liveBand.recommendedEnergy, activeTab !== 'inbox'))
              }
              className="inline-flex min-h-[36px] sm:min-h-[40px] items-center gap-1 rounded-[var(--radius-ctrl)] bg-[var(--ember)] px-3 sm:px-4 text-xs font-semibold text-[var(--on-ember)] whitespace-nowrap shrink-0 hover:opacity-90"
            >
              <Plus className="h-4 w-4" />
              <span className="sm:hidden">Add</span>
              <span className="hidden sm:inline">Add block</span>
            </button>
          </div>
        </div>

        {/* 5-Tab Segmented Almanac Switcher */}
        <nav
          aria-label="Time blocking views"
          className="grid grid-cols-5 gap-1 rounded-[var(--radius-ctrl)] bg-[var(--surface-sunken)] p-1"
        >
          {TABS.map((tab) => {
            const Icon = tab.icon;
            const active = activeTab === tab.id;
            const badgeCount = tab.id === 'inbox' && inboxBlocks.length > 0 ? inboxBlocks.length : 0;
            return (
              <button
                key={tab.id}
                type="button"
                role="tab"
                aria-selected={active}
                onClick={() => onChangeMode(tab.id)}
                className={`flex min-h-[48px] sm:min-h-[42px] flex-col sm:flex-row items-center justify-center gap-0.5 sm:gap-1.5 rounded-[calc(var(--radius-ctrl)-3px)] px-1 sm:px-2 text-[10px] sm:text-xs font-semibold whitespace-nowrap transition-colors ${
                  active
                    ? 'bg-[var(--primary)] text-[var(--on-primary)]'
                    : 'text-[var(--text-2)] hover:text-[var(--text)]'
                }`}
              >
                <Icon className="h-3.5 w-3.5 shrink-0" />
                <span>{tab.label}</span>
                {badgeCount > 0 && (
                  <span className="font-mono-num hidden text-[10px] opacity-80 sm:inline">
                    {badgeCount}
                  </span>
                )}
              </button>
            );
          })}
        </nav>

        {/* Living Horizon Strip */}
        <HorizonStrip
          bands={skyBands}
          nowMinutes={nowMinutes}
          liveBand={liveBand}
          isToday={isToday}
        />
      </section>

      {/* Forgiving Undo Banner after Block Delete */}
      {undoDeleted && (
        <div
          role="status"
          className="flex items-center justify-between gap-3 rounded-[var(--radius-card)] border border-[var(--line-strong)] bg-[var(--surface-raised)] px-4 py-2.5 text-xs shadow-md"
        >
          <span className="truncate text-[var(--text)]">
            Removed <strong>{undoDeleted.title}</strong>
          </span>
          <button
            type="button"
            onClick={handleRestoreDeleted}
            className="inline-flex min-h-[44px] items-center gap-1.5 rounded-[var(--radius-ctrl)] bg-[var(--primary)] px-3 font-semibold text-[var(--on-primary)]"
          >
            <Undo2 className="h-3.5 w-3.5" /> Undo
          </button>
        </div>
      )}

      {/* ==================== ACTIVE TAB WORKSPACE ==================== */}
      {activeTab === 'today' && (
        <AlmanacTodayTab
          selectedDate={selectedDate}
          today={today}
          nowMinutes={nowMinutes}
          bands={skyBands}
          timelineBlocks={timelineBlocks}
          inboxBlocks={inboxBlocks}
          gaps={gaps}
          rhythm={rhythm}
          activeTimer={state.activeTimer}
          soundEnabled={soundEnabled}
          isLowEnergy={state.lowEnergyMode || state.mvdModeEnabled}
          celebratingBlockId={celebratingBlockId}
          circadianConfig={state.circadianConfig}
          onToggleSound={toggleSound}
          onToggleLowEnergy={toggleLowEnergyMode}
          onStartTimer={(id) => {
            startFocusTimer(id);
            playAlmanacCue('start', soundEnabled);
          }}
          onPauseResumeTimer={() => {
            pauseResumeFocusTimer();
            playAlmanacCue('pause', soundEnabled);
          }}
          onExtendTimer={extendActiveTimer}
          onToggleRestMode={() => {
            toggleTimerRestMode();
            playAlmanacCue('rest', soundEnabled);
          }}
          onStepDownTimer={stepDownActiveTimer}
          onFinishTimer={() => {
            finishActiveTimer('completed');
            playAlmanacCue('complete', soundEnabled);
          }}
          onToggleComplete={handleToggleComplete}
          onUpdateBlock={updateBlock}
          onSwitchScope={switchBlockScope}
          onSplitBlock={splitBlock}
          onDeleteBlock={handleDeleteWithUndo}
          onEditBlock={(blk) => setModalDraft(blockToDraft(blk))}
          onQuickCreateAtSlot={(startTime: string, energy: TimeBlockEnergy, dur = 45) => {
            const draft = emptyBlockDraft(selectedDate, startTime, energy, true);
            draft.durationMinutes = dur;
            setModalDraft(draft);
          }}
          onScheduleInboxIntoGap={handleScheduleInboxIntoSlot}
          onOpenInbox={() => onChangeMode('inbox')}
        />
      )}

      {activeTab === 'week' && (
        <AlmanacWeekTab
          selectedDate={selectedDate}
          today={today}
          blocks={state.timeBlocks}
          circadianConfig={state.circadianConfig}
          categoryFilter={categoryFilter}
          onChangeCategoryFilter={setCategoryFilter}
          onSelectDayAndOpenToday={(iso) => {
            setSelectedDate(iso);
            onChangeMode('today');
          }}
          onCreateAtCell={(date, startTime) =>
            setModalDraft(emptyBlockDraft(date, startTime, 'steady', true))
          }
          onMoveBlock={(id, newDate, newStartTime) => {
            const blk = state.timeBlocks.find((b) => b.id === id);
            if (!blk) return;
            updateBlock(id, {
              date: newDate,
              scheduledTime: newStartTime,
              plannedEndTime: calculateEndTime(newStartTime, blk.estimatedDurationMinutes),
            });
            showToast(`Moved '${blk.title}' to ${newDate} ${newStartTime}`);
          }}
          onEditBlock={(blk) => setModalDraft(blockToDraft(blk))}
          onCopyYesterday={handleCopyYesterday}
        />
      )}

      {activeTab === 'month' && (
        <AlmanacMonthTab
          selectedDate={selectedDate}
          today={today}
          blocks={state.timeBlocks}
          unplannedLogs={state.unplannedTimeLogs}
          onSelectDate={setSelectedDate}
          onJumpToToday={(iso) => {
            setSelectedDate(iso);
            onChangeMode('today');
          }}
          onJumpToWeek={(iso) => {
            setSelectedDate(iso);
            onChangeMode('week');
          }}
          onQuickCreateOnDate={(date) =>
            setModalDraft(emptyBlockDraft(date, '09:00', 'deep', true))
          }
          onToggleComplete={handleToggleComplete}
        />
      )}

      {activeTab === 'inbox' && (
        <AlmanacInboxTab
          inboxBlocks={inboxBlocks}
          allBlocks={state.timeBlocks}
          today={today}
          nowMinutes={nowMinutes}
          circadianConfig={state.circadianConfig}
          onQuickAddInbox={(title, durationMinutes, energy, category) =>
            createTimeBlock({
              title,
              date: selectedDate,
              durationMinutes,
              category,
              energy,
              inTimeline: false,
            })
          }
          onScheduleIntoSlot={handleScheduleInboxIntoSlot}
          onDeleteBlock={handleDeleteWithUndo}
          onEditBlock={(blk) => setModalDraft(blockToDraft(blk))}
        />
      )}

      {activeTab === 'review' && (
        <AlmanacReviewTab
          selectedDate={selectedDate}
          today={today}
          blocks={state.timeBlocks}
          unplannedLogs={state.unplannedTimeLogs}
          circadianConfig={state.circadianConfig}
          initialDayNote={state.dayNotes[selectedDate] ?? ''}
          onLogUnplanned={(title, mins, outcome) => {
            logUnplannedTime({
              title,
              durationMinutes: mins,
              outcome,
              date: selectedDate,
              startTime: formatMinutes(Math.max(0, nowMinutes - mins)),
              category: outcome === 'recovery' ? 'rest' : outcome === 'interruption' ? 'systems' : 'deep-work',
            });
            if (outcome === 'recovery') playAlmanacCue('rest', soundEnabled);
          }}
          onPerformShutdown={(dateStr, rollover, note) => {
            performDailyShutdown(dateStr, rollover, note);
            playAlmanacCue('complete', soundEnabled);
          }}
          onSelectDateAndJump={(iso) => {
            setSelectedDate(iso);
            onChangeMode('today');
          }}
        />
      )}

      {/* Subtle footer hint only on completion */}
      {celebratingBlockId && (
        <div
          role="status"
          aria-live="polite"
          className="almanac-stamp-pop fixed bottom-24 left-1/2 z-40 flex -translate-x-1/2 items-center gap-2 rounded-full border border-[var(--ember)]/50 bg-[var(--surface-raised)] px-4 py-2 text-xs font-semibold text-[var(--ember-text)] shadow-lg md:bottom-8"
        >
          <Sparkles className="h-3.5 w-3.5" /> Block stamped into today&apos;s rhythm
        </div>
      )}

      {modalDraft && (
        <AlmanacBlockModal
          initial={modalDraft}
          onSave={handleSaveModal}
          onDelete={handleDeleteWithUndo}
          onClose={() => setModalDraft(null)}
        />
      )}

      {prefsOpen && (
        <AlmanacPreferencesDrawer
          circadianConfig={state.circadianConfig}
          soundEnabled={soundEnabled}
          onUpdateCircadian={updateCircadianConfig}
          onToggleSound={toggleSound}
          onClose={() => setPrefsOpen(false)}
        />
      )}
    </div>
  );
};
