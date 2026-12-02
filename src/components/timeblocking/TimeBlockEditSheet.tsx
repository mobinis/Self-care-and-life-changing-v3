import React, { useState, useEffect } from 'react';
import {
  Clock,
  X,
  Play,
  Pause,
  Check,
  SkipForward,
  Calendar,
  Inbox,
  Trash2,
  RotateCcw,
} from 'lucide-react';
import type { CategoryTag, TimeBlockTask } from '../../types';
import { calculateEndTime } from '../../utils/timeBlockingEngine';
import type { CanonicalBlockState, RescheduleTarget } from '../../utils/timeBlockLifecycle';

const DURATION_PRESETS = [5, 15, 25, 45, 60];

export interface TimeBlockEditSheetProps {
  isOpen: boolean;
  editingBlock: TimeBlockTask | null;
  canonicalState?: CanonicalBlockState;
  isPaused?: boolean;
  selectedDate: string;
  presetStartTime?: string;
  presetDuration?: number;
  presetUnscheduled?: boolean;
  categories: CategoryTag[];
  activeSystems: Array<{ id: string; name: string }>;
  practiceOptions: Array<{ id: string; n: string }>;
  readOnlyReminderOptions: Array<{ id: string; label: string }>;
  onClose: () => void;
  onSave: (payload: {
    title: string;
    date: string;
    scheduledTime: string;
    inTimeline: boolean;
    durationMinutes: number;
    category: string;
    energy: 'low' | 'medium' | 'high';
    notes: string;
    linkedSystemId: string;
    linkedEntityId: string;
    linkedReminderId: string;
  }) => void;
  onLifecycleAction?: (
    block: TimeBlockTask,
    action: 'start' | 'pause' | 'resume' | 'complete' | 'skip' | 'delete'
  ) => void;
  onQuickReschedule?: (block: TimeBlockTask, target: RescheduleTarget) => void;
}

export const TimeBlockEditSheet: React.FC<TimeBlockEditSheetProps> = ({
  isOpen,
  editingBlock,
  canonicalState = 'scheduled',
  isPaused = false,
  selectedDate,
  presetStartTime = '09:00',
  presetDuration = 25,
  presetUnscheduled = false,
  categories,
  activeSystems,
  practiceOptions,
  readOnlyReminderOptions,
  onClose,
  onSave,
  onLifecycleAction,
  onQuickReschedule,
}) => {
  const [title, setTitle] = useState('');
  const [blockDate, setBlockDate] = useState(selectedDate);
  const [inTimeline, setInTimeline] = useState(true);
  const [startTime, setStartTime] = useState(presetStartTime);
  const [duration, setDuration] = useState(presetDuration);
  const [isCustomDuration, setIsCustomDuration] = useState(false);
  const [category, setCategory] = useState('deep-work');
  const [energy, setEnergy] = useState<'low' | 'medium' | 'high'>('medium');
  const [notes, setNotes] = useState('');
  const [linkedSystemId, setLinkedSystemId] = useState('');
  const [linkedEntityId, setLinkedEntityId] = useState('');
  const [linkedReminderId, setLinkedReminderId] = useState('');
  const [showAdvancedFields, setShowAdvancedFields] = useState(false);
  const [confirmDelete, setConfirmDelete] = useState(false);

  useEffect(() => {
    if (!isOpen) return;
    setConfirmDelete(false);
    if (editingBlock) {
      const dur = Math.max(
        5,
        editingBlock.actualDurationMinutes || editingBlock.estimatedDurationMinutes || 25
      );
      setTitle(editingBlock.title);
      setBlockDate(editingBlock.date || selectedDate);
      setInTimeline(Boolean(editingBlock.inTimeline && editingBlock.scheduledTime));
      setStartTime(editingBlock.scheduledTime || presetStartTime || '09:00');
      setDuration(dur);
      setIsCustomDuration(!DURATION_PRESETS.includes(dur));
      setCategory(editingBlock.category || 'deep-work');
      setEnergy((editingBlock.energy as 'low' | 'medium' | 'high') || 'medium');
      setNotes(editingBlock.notes || '');
      setLinkedSystemId(editingBlock.linkedSystemId || '');
      setLinkedEntityId(editingBlock.linkedEntityId || '');
      setLinkedReminderId(editingBlock.linkedReminderId || '');
      setShowAdvancedFields(
        Boolean(
          editingBlock.notes ||
            editingBlock.linkedSystemId ||
            editingBlock.linkedEntityId ||
            editingBlock.linkedReminderId ||
            (editingBlock.energy && editingBlock.energy !== 'medium')
        )
      );
    } else {
      setTitle('');
      setBlockDate(selectedDate);
      setInTimeline(!presetUnscheduled);
      setStartTime(presetStartTime || '09:00');
      setDuration(presetDuration || 25);
      setIsCustomDuration(!DURATION_PRESETS.includes(presetDuration || 25));
      setCategory('deep-work');
      setEnergy('medium');
      setNotes('');
      setLinkedSystemId('');
      setLinkedEntityId('');
      setLinkedReminderId('');
      setShowAdvancedFields(false);
    }
  }, [isOpen, editingBlock, selectedDate, presetStartTime, presetDuration, presetUnscheduled]);

  if (!isOpen) return null;

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    if (!title.trim()) return;
    onSave({
      title: title.trim(),
      date: blockDate || selectedDate,
      scheduledTime: inTimeline ? startTime : '',
      inTimeline,
      durationMinutes: Math.max(5, duration),
      category,
      energy,
      notes,
      linkedSystemId,
      linkedEntityId,
      linkedReminderId,
    });
  };

  return (
    <div
      className="fixed inset-0 z-50 flex items-end sm:items-center justify-center p-0 sm:p-4 bg-black/55"
      role="dialog"
      aria-modal="true"
      aria-label={editingBlock ? `Edit ${editingBlock.title}` : 'Create time block'}
    >
      <div className="relative w-full max-w-md bg-[var(--surface-raised)] border border-[var(--line-strong)] rounded-t-2xl sm:rounded-xl p-5 flex flex-col gap-4 max-h-[92vh] overflow-y-auto">
        <div className="w-10 h-1 bg-[var(--line-strong)] rounded-full mx-auto sm:hidden shrink-0" />

        <div className="flex items-center justify-between pb-2.5 border-b border-[var(--line)]">
          <div className="flex items-center gap-2.5 min-w-0">
            <div className="w-9 h-9 rounded-lg bg-[var(--ember-soft)] text-[var(--ember-text)] flex items-center justify-center shrink-0">
              <Clock className="w-4 h-4" />
            </div>
            <div className="min-w-0">
              <h3 className="text-sm font-semibold text-[var(--text)] truncate">
                {editingBlock ? 'Edit Time Block' : 'Schedule Time Block'}
              </h3>
              <p className="text-[11px] text-[var(--text-2)]">
                {editingBlock
                  ? 'Update timing, move slot, or switch status cleanly'
                  : 'Place on timeline or hold in unscheduled pool'}
              </p>
            </div>
          </div>

          <button
            type="button"
            onClick={onClose}
            aria-label="Close block editor"
            className="min-w-[44px] min-h-[44px] rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] flex items-center justify-center text-[var(--text-2)] hover:text-[var(--text)] shrink-0"
          >
            <X className="w-4 h-4" />
          </button>
        </div>

        {/* Direct Lifecycle & Reschedule Bar when editing an existing block */}
        {editingBlock && onLifecycleAction && (
          <div className="flex flex-col gap-2 p-3 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)]">
            <div className="flex items-center justify-between gap-2 text-[11px] text-[var(--text-2)]">
              <span className="font-medium">Block Actions</span>
              <span className="capitalize font-medium text-[var(--text)]">
                {canonicalState}
                {isPaused ? ' · Paused' : ''}
              </span>
            </div>

            <div className="grid grid-cols-2 sm:grid-cols-4 gap-1.5">
              {canonicalState !== 'completed' && (
                isPaused ? (
                  <button
                    type="button"
                    onClick={() => onLifecycleAction(editingBlock, 'resume')}
                    className="min-h-[44px] px-2.5 py-2 rounded-lg bg-[var(--ember)] text-white text-xs font-medium flex items-center justify-center gap-1.5"
                  >
                    <Play className="w-3.5 h-3.5 fill-current" />
                    <span>Resume</span>
                  </button>
                ) : canonicalState === 'active' ? (
                  <button
                    type="button"
                    onClick={() => onLifecycleAction(editingBlock, 'pause')}
                    className="min-h-[44px] px-2.5 py-2 rounded-lg bg-[var(--surface)] border border-[var(--warn)]/40 text-[var(--warn)] text-xs font-medium flex items-center justify-center gap-1.5"
                  >
                    <Pause className="w-3.5 h-3.5" />
                    <span>Pause</span>
                  </button>
                ) : (
                  <button
                    type="button"
                    onClick={() => onLifecycleAction(editingBlock, 'start')}
                    className="min-h-[44px] px-2.5 py-2 rounded-lg bg-[var(--ember)] text-white text-xs font-medium flex items-center justify-center gap-1.5"
                  >
                    <Play className="w-3.5 h-3.5 fill-current" />
                    <span>Start</span>
                  </button>
                )
              )}

              <button
                type="button"
                onClick={() => onLifecycleAction(editingBlock, 'complete')}
                className="min-h-[44px] px-2.5 py-2 rounded-lg bg-[var(--surface)] border border-[var(--line)] text-xs font-medium text-[var(--ok)] hover:border-[var(--ok)] flex items-center justify-center gap-1.5"
              >
                {canonicalState === 'completed' ? (
                  <>
                    <RotateCcw className="w-3.5 h-3.5" />
                    <span>Reopen</span>
                  </>
                ) : (
                  <>
                    <Check className="w-3.5 h-3.5" />
                    <span>Complete</span>
                  </>
                )}
              </button>

              {canonicalState !== 'skipped' && canonicalState !== 'completed' && (
                <button
                  type="button"
                  onClick={() => onLifecycleAction(editingBlock, 'skip')}
                  className="min-h-[44px] px-2.5 py-2 rounded-lg bg-[var(--surface)] border border-[var(--line)] text-xs font-medium text-[var(--text-2)] hover:text-[var(--text)] flex items-center justify-center gap-1.5"
                >
                  <SkipForward className="w-3.5 h-3.5" />
                  <span>Skip</span>
                </button>
              )}

              {onQuickReschedule && (
                <button
                  type="button"
                  onClick={() =>
                    onQuickReschedule(editingBlock, {
                      mode: 'next_free',
                      dateStr: blockDate || selectedDate,
                    })
                  }
                  className="min-h-[44px] px-2.5 py-2 rounded-lg bg-[var(--surface)] border border-[var(--line)] text-xs font-medium text-[var(--text)] hover:border-[var(--line-strong)] flex items-center justify-center gap-1.5"
                >
                  <Calendar className="w-3.5 h-3.5 text-[var(--ember-text)]" />
                  <span>Next Free</span>
                </button>
              )}
            </div>

            {onQuickReschedule && (
              <div className="flex flex-wrap items-center gap-1.5 pt-1">
                <button
                  type="button"
                  onClick={() =>
                    onQuickReschedule(editingBlock, {
                      mode: 'offset_minutes',
                      offsetMinutes: 30,
                    })
                  }
                  className="min-h-[44px] px-3 py-1.5 rounded-lg bg-[var(--surface)] border border-[var(--line)] text-xs font-medium text-[var(--text-2)] hover:text-[var(--text)] tabular-nums"
                >
                  +30m later
                </button>
                <button
                  type="button"
                  onClick={() =>
                    onQuickReschedule(editingBlock, {
                      mode: 'tomorrow',
                    })
                  }
                  className="min-h-[44px] px-3 py-1.5 rounded-lg bg-[var(--surface)] border border-[var(--line)] text-xs font-medium text-[var(--text-2)] hover:text-[var(--text)]"
                >
                  Move to tomorrow
                </button>
                {inTimeline && (
                  <button
                    type="button"
                    onClick={() =>
                      onQuickReschedule(editingBlock, { mode: 'unscheduled' })
                    }
                    className="min-h-[44px] px-3 py-1.5 rounded-lg bg-[var(--surface)] border border-[var(--line)] text-xs font-medium text-[var(--text-2)] hover:text-[var(--text)] flex items-center gap-1"
                  >
                    <Inbox className="w-3.5 h-3.5" />
                    <span>Unschedule</span>
                  </button>
                )}
              </div>
            )}
          </div>
        )}

        <form onSubmit={handleSubmit} className="flex flex-col gap-3.5">
          {/* Title */}
          <div>
            <label
              htmlFor="sheet-block-title"
              className="text-xs font-semibold text-[var(--text-2)] block mb-1"
            >
              Block Title *
            </label>
            <input
              id="sheet-block-title"
              type="text"
              required
              autoFocus
              value={title}
              onChange={e => setTitle(e.target.value)}
              placeholder="e.g. Draft project brief, Walk outside"
              className="w-full min-h-[44px] px-3 py-2.5 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-sm text-[var(--text)] focus:outline-hidden focus:border-[var(--ember)]"
            />
          </div>

          {/* Placement Switch: Scheduled vs Unscheduled */}
          <div>
            <span className="text-xs font-semibold text-[var(--text-2)] block mb-1.5">
              Placement
            </span>
            <div className="grid grid-cols-2 gap-1.5 p-1 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)]">
              <button
                type="button"
                onClick={() => setInTimeline(true)}
                className={`min-h-[44px] px-3 py-1.5 rounded-md text-xs font-medium transition-colors ${
                  inTimeline
                    ? 'bg-[var(--primary)] text-[var(--on-primary)] font-semibold'
                    : 'text-[var(--text-2)] hover:text-[var(--text)]'
                }`}
              >
                On Timeline
              </button>
              <button
                type="button"
                onClick={() => setInTimeline(false)}
                className={`min-h-[44px] px-3 py-1.5 rounded-md text-xs font-medium transition-colors ${
                  !inTimeline
                    ? 'bg-[var(--primary)] text-[var(--on-primary)] font-semibold'
                    : 'text-[var(--text-2)] hover:text-[var(--text)]'
                }`}
              >
                Unscheduled Pool
              </button>
            </div>
          </div>

          {/* Date & Time */}
          <div className={`grid ${inTimeline ? 'grid-cols-3' : 'grid-cols-1'} gap-2`}>
            <div>
              <label
                htmlFor="sheet-block-date"
                className="text-xs font-semibold text-[var(--text-2)] block mb-1"
              >
                Date
              </label>
              <input
                id="sheet-block-date"
                type="date"
                value={blockDate}
                onChange={e => setBlockDate(e.target.value)}
                className="w-full min-h-[44px] px-2.5 py-2 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)] tabular-nums"
              />
            </div>

            {inTimeline && (
              <>
                <div>
                  <label
                    htmlFor="sheet-block-start"
                    className="text-xs font-semibold text-[var(--text-2)] block mb-1"
                  >
                    Start Time
                  </label>
                  <input
                    id="sheet-block-start"
                    type="time"
                    value={startTime}
                    onChange={e => setStartTime(e.target.value)}
                    className="w-full min-h-[44px] px-2.5 py-2 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)] font-mono tabular-nums"
                  />
                </div>

                <div>
                  <span className="text-xs font-semibold text-[var(--text-2)] block mb-1">
                    Ends At
                  </span>
                  <div className="min-h-[44px] flex items-center px-3 py-2 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs font-mono tabular-nums text-[var(--text-2)]">
                    {calculateEndTime(startTime, duration)}
                  </div>
                </div>
              </>
            )}
          </div>

          {/* Duration Presets */}
          <div>
            <span className="text-xs font-semibold text-[var(--text-2)] block mb-1.5">
              Duration
            </span>
            <div className="grid grid-cols-3 sm:grid-cols-6 gap-1.5">
              {DURATION_PRESETS.map(mins => (
                <button
                  key={mins}
                  type="button"
                  onClick={() => {
                    setDuration(mins);
                    setIsCustomDuration(false);
                  }}
                  className={`min-h-[44px] px-2 py-1.5 rounded-lg text-xs font-semibold font-mono tabular-nums transition-colors flex items-center justify-center ${
                    duration === mins && !isCustomDuration
                      ? 'bg-[var(--primary)] text-[var(--on-primary)]'
                      : 'bg-[var(--surface-sunken)] border border-[var(--line)] text-[var(--text-2)] hover:text-[var(--text)]'
                  }`}
                >
                  {mins}m
                </button>
              ))}
              <button
                type="button"
                onClick={() => setIsCustomDuration(true)}
                className={`min-h-[44px] px-2 py-1.5 rounded-lg text-xs font-semibold transition-colors flex items-center justify-center ${
                  isCustomDuration
                    ? 'bg-[var(--primary)] text-[var(--on-primary)]'
                    : 'bg-[var(--surface-sunken)] border border-[var(--line)] text-[var(--text-2)]'
                }`}
              >
                Custom
              </button>
            </div>

            {isCustomDuration && (
              <input
                type="number"
                min={5}
                max={480}
                step={5}
                aria-label="Custom duration in minutes"
                value={duration}
                onChange={e => setDuration(parseInt(e.target.value, 10) || 25)}
                className="w-full min-h-[44px] mt-2 px-3 py-2 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)] font-mono tabular-nums"
                placeholder="Duration in minutes"
              />
            )}
          </div>

          {/* Optional Links & Advanced Fields */}
          <div>
            <button
              type="button"
              onClick={() => setShowAdvancedFields(prev => !prev)}
              className="min-h-[44px] text-xs text-[var(--ember-text)] hover:underline font-semibold flex items-center gap-1"
            >
              <span>
                {showAdvancedFields
                  ? 'Hide category, links & notes'
                  : '+ Category, link system, cue, energy & notes'}
              </span>
            </button>

            {showAdvancedFields && (
              <div className="flex flex-col gap-3 mt-1 p-3 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)]">
                <div>
                  <label
                    htmlFor="tb-category-select"
                    className="text-[11px] font-semibold text-[var(--text-2)] block mb-1"
                  >
                    Category
                  </label>
                  <select
                    id="tb-category-select"
                    value={category}
                    onChange={e => setCategory(e.target.value)}
                    className="w-full min-h-[44px] px-3 py-2 rounded-lg bg-[var(--surface)] border border-[var(--line)] text-xs text-[var(--text)]"
                  >
                    {categories.map(c => (
                      <option key={c.id} value={c.id}>
                        {c.name}
                      </option>
                    ))}
                  </select>
                </div>

                <div>
                  <span className="text-[11px] font-semibold text-[var(--text-2)] block mb-1">
                    Energy Level
                  </span>
                  <div className="grid grid-cols-3 gap-1.5">
                    {(['low', 'medium', 'high'] as const).map(lvl => (
                      <button
                        key={lvl}
                        type="button"
                        onClick={() => setEnergy(lvl)}
                        className={`min-h-[44px] py-2 rounded-lg text-xs font-semibold capitalize transition-colors ${
                          energy === lvl
                            ? 'bg-[var(--primary)] text-[var(--on-primary)]'
                            : 'bg-[var(--surface)] text-[var(--text-2)] border border-[var(--line)]'
                        }`}
                      >
                        {lvl}
                      </button>
                    ))}
                  </div>
                </div>

                {activeSystems.length > 0 && (
                  <div>
                    <label
                      htmlFor="tb-link-system"
                      className="text-[11px] font-semibold text-[var(--text-2)] block mb-1"
                    >
                      Link Life System (optional)
                    </label>
                    <select
                      id="tb-link-system"
                      value={linkedSystemId}
                      onChange={e => setLinkedSystemId(e.target.value)}
                      className="w-full min-h-[44px] px-3 py-2 rounded-lg bg-[var(--surface)] border border-[var(--line)] text-xs text-[var(--text)]"
                    >
                      <option value="">None</option>
                      {activeSystems.map(sys => (
                        <option key={sys.id} value={sys.id}>
                          {sys.name}
                        </option>
                      ))}
                    </select>
                  </div>
                )}

                {!linkedSystemId && practiceOptions.length > 0 && (
                  <div>
                    <label
                      htmlFor="tb-link-practice"
                      className="text-[11px] font-semibold text-[var(--text-2)] block mb-1"
                    >
                      Link Practice (optional)
                    </label>
                    <select
                      id="tb-link-practice"
                      value={linkedEntityId}
                      onChange={e => setLinkedEntityId(e.target.value)}
                      className="w-full min-h-[44px] px-3 py-2 rounded-lg bg-[var(--surface)] border border-[var(--line)] text-xs text-[var(--text)]"
                    >
                      <option value="">None</option>
                      {practiceOptions.map(node => (
                        <option key={node.id} value={node.id}>
                          {node.n}
                        </option>
                      ))}
                    </select>
                  </div>
                )}

                {readOnlyReminderOptions.length > 0 && (
                  <div>
                    <label
                      htmlFor="tb-link-reminder"
                      className="text-[11px] font-semibold text-[var(--text-2)] block mb-1"
                    >
                      Reference Existing Cue (read-only)
                    </label>
                    <select
                      id="tb-link-reminder"
                      value={linkedReminderId}
                      onChange={e => setLinkedReminderId(e.target.value)}
                      className="w-full min-h-[44px] px-3 py-2 rounded-lg bg-[var(--surface)] border border-[var(--line)] text-xs text-[var(--text)]"
                    >
                      <option value="">None</option>
                      {readOnlyReminderOptions.map(rem => (
                        <option key={rem.id} value={rem.id}>
                          {rem.label}
                        </option>
                      ))}
                    </select>
                  </div>
                )}

                <div>
                  <label
                    htmlFor="tb-notes-input"
                    className="text-[11px] font-semibold text-[var(--text-2)] block mb-1"
                  >
                    Notes / Context
                  </label>
                  <input
                    id="tb-notes-input"
                    type="text"
                    value={notes}
                    onChange={e => setNotes(e.target.value)}
                    placeholder="Context or prep needed"
                    className="w-full min-h-[44px] px-3 py-2 rounded-lg bg-[var(--surface)] border border-[var(--line)] text-xs text-[var(--text)]"
                  />
                </div>
              </div>
            )}
          </div>

          {/* Form Footer */}
          <div className="flex items-center justify-between gap-2 pt-2 border-t border-[var(--line)]">
            <div>
              {editingBlock && onLifecycleAction && (
                confirmDelete ? (
                  <button
                    type="button"
                    onClick={() => onLifecycleAction(editingBlock, 'delete')}
                    className="min-h-[44px] px-3 py-2 rounded-lg bg-[var(--danger)] text-white text-xs font-semibold flex items-center gap-1"
                  >
                    <Trash2 className="w-3.5 h-3.5" />
                    <span>Confirm Remove</span>
                  </button>
                ) : (
                  <button
                    type="button"
                    onClick={() => setConfirmDelete(true)}
                    className="min-h-[44px] px-3 py-2 rounded-lg text-xs font-medium text-[var(--text-2)] hover:text-[var(--danger)] flex items-center gap-1"
                  >
                    <Trash2 className="w-3.5 h-3.5" />
                    <span>Remove</span>
                  </button>
                )
              )}
            </div>

            <div className="flex items-center gap-2">
              <button
                type="button"
                onClick={onClose}
                className="min-h-[44px] px-4 py-2 rounded-lg text-xs font-semibold text-[var(--text-2)] hover:text-[var(--text)]"
              >
                Cancel
              </button>
              <button
                type="submit"
                className="min-h-[44px] px-5 py-2 rounded-lg bg-[var(--primary)] text-[var(--on-primary)] hover:opacity-90 text-xs font-semibold transition-opacity"
              >
                {editingBlock ? 'Save Changes' : 'Save Block'}
              </button>
            </div>
          </div>
        </form>
      </div>
    </div>
  );
};
