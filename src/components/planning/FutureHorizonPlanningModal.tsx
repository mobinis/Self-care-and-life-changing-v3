import React, { useState, useEffect } from 'react';
import { useApp } from '../../context/AppContext';
import {
  FutureHorizonPlan,
  AdvanceReminderOffset,
  AdvanceOffsetUnit
} from '../../types';
import {
  formatOffsetLabel,
  createDefaultAdvanceOffsets,
  formatLocalDateStr
} from '../../utils/horizonPlanningEngine';
import { CustomMediaPicker } from '../common/CustomMediaPicker';
import { EntityIcon } from '../common/EntityIcon';
import {
  Calendar,
  Bell,
  CheckCircle2,
  Plus,
  Trash2,
  X,
  Sparkles,
  Compass,
  BookOpen,
  Footprints,
  Heart
} from 'lucide-react';

interface Props {
  isOpen: boolean;
  onClose: () => void;
  planToEdit?: FutureHorizonPlan | null;
}

export const FutureHorizonPlanningModal: React.FC<Props> = ({
  isOpen,
  onClose,
  planToEdit
}) => {
  const { addFutureHorizonPlan, updateFutureHorizonPlan, awardXp } = useApp();

  const defaultFutureDate = () => formatLocalDateStr(new Date(Date.now() + 86400000 * 7));

  const [title, setTitle] = useState<string>('');
  const [description, setDescription] = useState<string>('');
  const [category, setCategory] = useState<FutureHorizonPlan['category']>('trip_travel');
  const [startDate, setStartDate] = useState<string>(defaultFutureDate);
  const [endDate, setEndDate] = useState<string>('');
  const [startTime, setStartTime] = useState<string>('09:00');
  const [endTime, setEndTime] = useState<string>('18:00');
  const [isRange, setIsRange] = useState<boolean>(false);
  const [location, setLocation] = useState<string>('');
  const [customLogoUrl, setCustomLogoUrl] = useState<string>('✈️');
  const [customAudioUrl, setCustomAudioUrl] = useState<string>('zen_bell');
  const [advanceReminders, setAdvanceReminders] = useState<AdvanceReminderOffset[]>(createDefaultAdvanceOffsets());
  const [checklistItems, setChecklistItems] = useState<{ id: string; text: string; completed: boolean }[]>([]);
  const [newChecklistText, setNewChecklistText] = useState<string>('');
  const [showMediaPicker, setShowMediaPicker] = useState<boolean>(false);

  // Custom offset builder state
  const [customOffsetVal, setCustomOffsetVal] = useState<number>(2);
  const [customOffsetUnit, setCustomOffsetUnit] = useState<AdvanceOffsetUnit>('weeks');
  const [customOffsetIntensity, setCustomOffsetIntensity] = useState<'normal' | 'hard'>('normal');

  useEffect(() => {
    if (!isOpen) return;
    if (planToEdit) {
      setTitle(planToEdit.title || '');
      setDescription(planToEdit.description || '');
      setCategory(planToEdit.category || 'trip_travel');
      setStartDate(planToEdit.startDate || defaultFutureDate());
      setEndDate(planToEdit.endDate || '');
      setStartTime(planToEdit.startTime || '09:00');
      setEndTime(planToEdit.endTime || '18:00');
      setIsRange(Boolean(planToEdit.isRange));
      setLocation(planToEdit.location || '');
      setCustomLogoUrl(planToEdit.customLogoUrl || '✈️');
      setCustomAudioUrl(planToEdit.customAudioUrl || 'zen_bell');
      setAdvanceReminders(
        Array.isArray(planToEdit.advanceReminders) && planToEdit.advanceReminders.length > 0
          ? planToEdit.advanceReminders
          : createDefaultAdvanceOffsets()
      );
      setChecklistItems(planToEdit.checklistItems || []);
    } else {
      setTitle('');
      setDescription('');
      setCategory('trip_travel');
      setStartDate(defaultFutureDate());
      setEndDate('');
      setStartTime('09:00');
      setEndTime('18:00');
      setIsRange(false);
      setLocation('');
      setCustomLogoUrl('✈️');
      setCustomAudioUrl('zen_bell');
      setAdvanceReminders(createDefaultAdvanceOffsets());
      setChecklistItems([
        { id: '1', text: 'Prepare essentials & gear', completed: false },
        { id: '2', text: 'Confirm schedule & commitments', completed: false }
      ]);
    }
    setNewChecklistText('');
    setShowMediaPicker(false);
  }, [isOpen, planToEdit]);

  if (!isOpen) return null;

  const toggleAdvanceReminder = (id: string) => {
    setAdvanceReminders((prev) =>
      prev.map((item) => (item.id === id ? { ...item, enabled: !item.enabled } : item))
    );
  };

  const toggleReminderIntensity = (id: string) => {
    setAdvanceReminders((prev) =>
      prev.map((item) =>
        item.id === id
          ? { ...item, intensity: item.intensity === 'hard' ? 'normal' : 'hard' }
          : item
      )
    );
  };

  const handleAddCustomOffset = () => {
    const val = Math.max(1, Math.min(365, Math.round(customOffsetVal || 1)));
    const newOffset: AdvanceReminderOffset = {
      id: `adv_custom_${Date.now()}_${Math.random().toString(36).slice(2, 6)}`,
      offsetValue: val,
      offsetUnit: customOffsetUnit,
      enabled: true,
      intensity: customOffsetIntensity
    };
    setAdvanceReminders((prev) => [...prev, newOffset]);
  };

  const handleRemoveOffset = (id: string) => {
    setAdvanceReminders((prev) => prev.filter((item) => item.id !== id));
  };

  const handleAddChecklistItem = () => {
    if (!newChecklistText.trim()) return;
    setChecklistItems((prev) => [
      ...prev,
      { id: Date.now().toString(), text: newChecklistText.trim(), completed: false }
    ]);
    setNewChecklistText('');
  };

  const handleRemoveChecklistItem = (id: string) => {
    setChecklistItems((prev) => prev.filter((item) => item.id !== id));
  };

  const handleSave = () => {
    if (!title.trim()) return;

    const planData: FutureHorizonPlan = {
      id: planToEdit ? planToEdit.id : `horizon_${Date.now()}`,
      title: title.trim(),
      description: description.trim(),
      category,
      startDate,
      endDate: isRange && endDate ? endDate : undefined,
      startTime,
      endTime,
      isRange,
      location: location.trim(),
      customLogoUrl,
      customAudioUrl,
      advanceReminders,
      checklistItems,
      status: planToEdit ? planToEdit.status : 'planned',
      createdAt: planToEdit ? planToEdit.createdAt : Date.now(),
      updatedAt: Date.now()
    };

    if (planToEdit) {
      updateFutureHorizonPlan(planData);
    } else {
      addFutureHorizonPlan(planData);
      awardXp(30, `Planned future horizon: ${planData.title}`);
    }

    onClose();
  };

  const categoryOptions = [
    { id: 'trip_travel', label: '✈️ Trip & Travel', icon: Compass },
    { id: 'learning_skill', label: '🍳 Learn Skill', icon: BookOpen },
    { id: 'wellness_walk', label: '🚶 Walk / Routine', icon: Footprints },
    { id: 'event_milestone', label: '🏆 Big Milestone', icon: Sparkles },
    { id: 'habit_routine', label: '🌱 Life Ritual', icon: Heart }
  ];

  return (
    <div className="fixed inset-0 z-[9990] flex items-center justify-center p-3 sm:p-4 bg-black/75 backdrop-blur-md animate-fade-in overflow-y-auto">
      <div className="relative w-full max-w-2xl max-h-[90vh] my-auto rounded-3xl bg-[var(--surface-card)] border border-[var(--border-subtle)] shadow-2xl overflow-hidden flex flex-col text-[var(--text-primary)] animate-scale-up">
        {/* Header Bar */}
        <div className="p-5 sm:p-6 border-b border-[var(--border-subtle)] flex items-center justify-between bg-[var(--surface-card-warm)]">
          <div className="flex items-center gap-3 min-w-0">
            <div className="w-11 h-11 rounded-2xl bg-[var(--surface-card)] border border-[var(--accent-sage)]/50 flex items-center justify-center text-xl overflow-hidden shadow-inner shrink-0">
              <EntityIcon icon={customLogoUrl} alt={title || 'Horizon Logo'} sizeClass="w-11 h-11" textClass="text-xl" />
            </div>
            <div className="min-w-0">
              <h2 className="text-lg font-black text-[var(--text-primary)] tracking-tight truncate">
                {planToEdit ? 'Edit Horizon Plan' : 'Plan Future Horizon & Trip'}
              </h2>
              <p className="text-xs text-[var(--text-muted)]">
                Schedule dates, spans, and multi-tiered advance popups (hours to months ahead)
              </p>
            </div>
          </div>
          <button
            type="button"
            onClick={onClose}
            aria-label="Close horizon modal"
            className="min-h-[44px] min-w-[44px] flex items-center justify-center p-2 rounded-xl bg-[var(--surface-card)] border border-[var(--border-subtle)] text-[var(--text-muted)] hover:text-[var(--text-primary)] transition-all shrink-0"
          >
            <X className="w-5 h-5" />
          </button>
        </div>

        {/* Modal Body */}
        <div className="p-5 sm:p-6 overflow-y-auto flex flex-col gap-5 max-h-[calc(90vh-140px)]">
          {/* Title & Description */}
          <div className="flex flex-col gap-2.5">
            <label className="text-xs font-bold text-[var(--text-muted)] uppercase tracking-wider">
              Title & Description
            </label>
            <input
              type="text"
              value={title}
              onChange={(e) => setTitle(e.target.value)}
              placeholder="e.g., Trip to Kyoto (13th-18th), Learn Cooking Basics, Evening Walk"
              className="w-full px-4 py-3 rounded-xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] text-sm font-semibold text-[var(--text-primary)] focus:border-[var(--accent-sage)] focus:outline-hidden transition-all"
            />
            <textarea
              value={description}
              onChange={(e) => setDescription(e.target.value)}
              placeholder="Add key notes, purpose, or objectives..."
              rows={2}
              className="w-full px-4 py-2.5 rounded-xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)] text-xs font-medium text-[var(--text-primary)] focus:border-[var(--accent-sage)] focus:outline-hidden transition-all"
            />
          </div>

          {/* Category Selector */}
          <div className="flex flex-col gap-2">
            <label className="text-xs font-bold text-[var(--text-muted)] uppercase tracking-wider">
              Horizon Category
            </label>
            <div className="grid grid-cols-2 sm:grid-cols-3 gap-2">
              {categoryOptions.map((opt) => (
                <button
                  key={opt.id}
                  type="button"
                  onClick={() => setCategory(opt.id as FutureHorizonPlan['category'])}
                  className={`px-3 py-2.5 rounded-xl text-xs font-bold border flex items-center gap-2 transition-all ${
                    category === opt.id
                      ? 'bg-[var(--accent-sage-light)] border-[var(--accent-sage)] text-[var(--text-primary)]'
                      : 'bg-[var(--surface-card-warm)] border-[var(--border-subtle)] text-[var(--text-muted)] hover:text-[var(--text-primary)]'
                  }`}
                >
                  <opt.icon className="w-3.5 h-3.5 shrink-0" />
                  <span className="truncate">{opt.label}</span>
                </button>
              ))}
            </div>
          </div>

          {/* Date & Date Range Configuration */}
          <div className="flex flex-col gap-3 p-4 rounded-2xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)]">
            <div className="flex items-center justify-between gap-2 flex-wrap">
              <label className="text-xs font-bold text-[var(--text-primary)] flex items-center gap-1.5 uppercase tracking-wider">
                <Calendar className="w-3.5 h-3.5 text-[var(--accent-sage)]" />
                <span>Target Date or Date Span</span>
              </label>

              <button
                type="button"
                onClick={() => setIsRange(!isRange)}
                className={`px-3 py-1 rounded-lg text-xs font-bold border transition-all ${
                  isRange
                    ? 'bg-[var(--accent-sage-light)] border-[var(--accent-sage)] text-[var(--text-primary)]'
                    : 'bg-[var(--surface-card)] border-[var(--border-subtle)] text-[var(--text-muted)]'
                }`}
              >
                {isRange ? '✓ Multi-Day Span' : '+ Enable Date Span (13th-18th)'}
              </button>
            </div>

            <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
              <div>
                <span className="text-[11px] font-semibold text-[var(--text-muted)] block mb-1">
                  {isRange ? 'Start Date' : 'Event / Horizon Date'}
                </span>
                <input
                  type="date"
                  value={startDate}
                  onChange={(e) => setStartDate(e.target.value)}
                  className="w-full px-3 py-2 rounded-xl bg-[var(--surface-card)] border border-[var(--border-subtle)] text-xs font-semibold text-[var(--text-primary)]"
                />
              </div>

              {isRange && (
                <div>
                  <span className="text-[11px] font-semibold text-[var(--text-muted)] block mb-1">
                    End Date (e.g., 18th of next month)
                  </span>
                  <input
                    type="date"
                    value={endDate}
                    min={startDate}
                    onChange={(e) => setEndDate(e.target.value)}
                    className="w-full px-3 py-2 rounded-xl bg-[var(--surface-card)] border border-[var(--border-subtle)] text-xs font-semibold text-[var(--text-primary)]"
                  />
                </div>
              )}
            </div>

            <div className="grid grid-cols-2 gap-3 pt-2 border-t border-[var(--border-subtle)]">
              <div>
                <span className="text-[11px] font-semibold text-[var(--text-muted)] block mb-1">Target Time</span>
                <input
                  type="time"
                  value={startTime}
                  onChange={(e) => setStartTime(e.target.value)}
                  className="w-full px-3 py-2 rounded-xl bg-[var(--surface-card)] border border-[var(--border-subtle)] text-xs font-semibold text-[var(--text-primary)]"
                />
              </div>
              <div>
                <span className="text-[11px] font-semibold text-[var(--text-muted)] block mb-1">Location (optional)</span>
                <input
                  type="text"
                  value={location}
                  onChange={(e) => setLocation(e.target.value)}
                  placeholder="e.g., Kyoto, Kitchen, Park"
                  className="w-full px-3 py-2 rounded-xl bg-[var(--surface-card)] border border-[var(--border-subtle)] text-xs font-semibold text-[var(--text-primary)]"
                />
              </div>
            </div>
          </div>

          {/* Advance Reminders Matrix */}
          <div className="flex flex-col gap-3 p-4 rounded-2xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)]">
            <div>
              <span className="text-xs font-bold text-[var(--text-primary)] uppercase tracking-wider flex items-center gap-1.5">
                <Bell className="w-3.5 h-3.5 text-[var(--accent-amber)]" />
                <span>Multi-Tiered Advance Reminders</span>
              </span>
              <span className="text-[11px] text-[var(--text-muted)]">
                Toggle offsets on/off individually, choose Hard Takeover vs Normal, or add custom offsets
              </span>
            </div>

            <div className="flex flex-col gap-2">
              {advanceReminders.map((offset) => (
                <div
                  key={offset.id}
                  className={`flex items-center justify-between gap-2 p-3 rounded-xl border transition-all ${
                    offset.enabled
                      ? 'bg-[var(--surface-card)] border-[var(--accent-sage)]/50 text-[var(--text-primary)]'
                      : 'bg-[var(--surface-card)]/40 border-[var(--border-subtle)] text-[var(--text-muted)] opacity-75'
                  }`}
                >
                  <div className="flex items-center gap-3 min-w-0">
                    <input
                      type="checkbox"
                      checked={offset.enabled}
                      aria-label={`Enable ${formatOffsetLabel(offset.offsetValue, offset.offsetUnit)} reminder`}
                      onChange={() => toggleAdvanceReminder(offset.id)}
                      className="w-4 h-4 rounded accent-[var(--accent-sage)] cursor-pointer shrink-0"
                    />
                    <div className="min-w-0">
                      <span className="text-xs font-bold block truncate">
                        {formatOffsetLabel(offset.offsetValue, offset.offsetUnit)}
                      </span>
                      <span className="text-[10px] block text-[var(--text-muted)]">
                        {offset.intensity === 'hard' ? '🚨 Full-Screen Takeover Alarm' : '🔔 High-Priority Notification'}
                      </span>
                    </div>
                  </div>

                  <div className="flex items-center gap-1.5 shrink-0">
                    {offset.enabled && (
                      <button
                        type="button"
                        onClick={() => toggleReminderIntensity(offset.id)}
                        className={`px-2 py-1 rounded-lg text-[10px] font-black uppercase tracking-wider border ${
                          offset.intensity === 'hard'
                            ? 'bg-rose-500/15 text-rose-500 border-rose-500/40'
                            : 'bg-[var(--accent-sage-light)] text-[var(--accent-sage)] border-[var(--accent-sage)]/40'
                        }`}
                      >
                        {offset.intensity === 'hard' ? '🚨 Hard Takeover' : '🔔 Normal'}
                      </button>
                    )}
                    <button
                      type="button"
                      onClick={() => handleRemoveOffset(offset.id)}
                      aria-label={`Remove ${formatOffsetLabel(offset.offsetValue, offset.offsetUnit)} offset`}
                      className="min-h-[44px] min-w-[44px] flex items-center justify-center p-1.5 rounded-lg text-[var(--text-muted)] hover:text-rose-500 transition-colors"
                    >
                      <Trash2 className="w-3.5 h-3.5" />
                    </button>
                  </div>
                </div>
              ))}
            </div>

            {/* Add Custom Advance Offset */}
            <div className="flex flex-wrap items-center gap-2 pt-2 border-t border-[var(--border-subtle)]">
              <span className="text-[11px] font-bold text-[var(--text-muted)]">Custom Offset:</span>
              <input
                type="number"
                min={1}
                max={365}
                value={customOffsetVal}
                onChange={(e) => setCustomOffsetVal(parseInt(e.target.value, 10) || 1)}
                className="w-16 px-2.5 py-1.5 rounded-lg bg-[var(--surface-card)] border border-[var(--border-subtle)] text-xs font-bold text-[var(--text-primary)]"
              />
              <select
                value={customOffsetUnit}
                onChange={(e) => setCustomOffsetUnit(e.target.value as AdvanceOffsetUnit)}
                className="px-2.5 py-1.5 rounded-lg bg-[var(--surface-card)] border border-[var(--border-subtle)] text-xs font-semibold text-[var(--text-primary)]"
              >
                <option value="hours">Hours before</option>
                <option value="days">Days before</option>
                <option value="weeks">Weeks before</option>
                <option value="months">Months before</option>
              </select>
              <select
                value={customOffsetIntensity}
                onChange={(e) => setCustomOffsetIntensity(e.target.value as 'normal' | 'hard')}
                className="px-2.5 py-1.5 rounded-lg bg-[var(--surface-card)] border border-[var(--border-subtle)] text-xs font-semibold text-[var(--text-primary)]"
              >
                <option value="normal">🔔 Normal</option>
                <option value="hard">🚨 Hard Alarm</option>
              </select>
              <button
                type="button"
                onClick={handleAddCustomOffset}
                className="px-3 py-1.5 rounded-lg bg-[var(--accent-sage)] text-white text-xs font-bold flex items-center gap-1 active:scale-95 transition-all"
              >
                <Plus className="w-3.5 h-3.5" />
                <span>Add Offset</span>
              </button>
            </div>
          </div>

          {/* Custom Visual Identity & Ringtone Selector */}
          <div className="flex flex-col gap-2">
            <div className="flex items-center justify-between">
              <label className="text-xs font-bold text-[var(--text-muted)] uppercase tracking-wider">
                Visual Identity & Ringtone
              </label>
              <button
                type="button"
                onClick={() => setShowMediaPicker(!showMediaPicker)}
                className="min-h-[44px] px-2 text-xs font-bold text-[var(--accent-sage)] hover:underline"
              >
                {showMediaPicker ? 'Hide Customizer' : 'Customize Logo & Device Audio'}
              </button>
            </div>

            {showMediaPicker && (
              <CustomMediaPicker
                defaultIcon="✈️"
                defaultSoundPreset="zen_bell"
                defaultExpanded={true}
                currentIconUrl={customLogoUrl}
                currentAudioUrl={customAudioUrl}
                onSelectIcon={(url) => setCustomLogoUrl(url)}
                onSelectAudio={(url) => setCustomAudioUrl(url)}
              />
            )}
          </div>

          {/* Preparation Checklist */}
          <div className="flex flex-col gap-2 p-4 rounded-2xl bg-[var(--surface-card-warm)] border border-[var(--border-subtle)]">
            <label className="text-xs font-bold text-[var(--text-primary)] uppercase tracking-wider flex items-center gap-1.5">
              <CheckCircle2 className="w-3.5 h-3.5 text-[var(--accent-sage)]" />
              <span>Horizon Preparation Checklist</span>
            </label>

            <div className="flex items-center gap-2">
              <input
                type="text"
                value={newChecklistText}
                onChange={(e) => setNewChecklistText(e.target.value)}
                onKeyDown={(e) => {
                  if (e.key === 'Enter') {
                    e.preventDefault();
                    handleAddChecklistItem();
                  }
                }}
                placeholder="Add sub-task (e.g., buy tickets, pack bag, practice recipe)..."
                className="flex-1 px-3 py-2 rounded-xl bg-[var(--surface-card)] border border-[var(--border-subtle)] text-xs font-medium text-[var(--text-primary)]"
              />
              <button
                type="button"
                onClick={handleAddChecklistItem}
                aria-label="Add checklist item"
                className="min-h-[44px] min-w-[44px] flex items-center justify-center p-2 rounded-xl bg-[var(--accent-sage)] text-white font-bold active:scale-95 transition-all shrink-0"
              >
                <Plus className="w-4 h-4" />
              </button>
            </div>

            <div className="flex flex-col gap-1.5 mt-1">
              {checklistItems.map((item) => (
                <div
                  key={item.id}
                  className="flex items-center justify-between px-3 py-2 rounded-xl bg-[var(--surface-card)] border border-[var(--border-subtle)] text-xs"
                >
                  <div className="flex items-center gap-2 min-w-0">
                    <input
                      type="checkbox"
                      checked={item.completed}
                      aria-label={`Mark ${item.text} complete`}
                      onChange={() => {
                        setChecklistItems((prev) =>
                          prev.map((i) => (i.id === item.id ? { ...i, completed: !i.completed } : i))
                        );
                      }}
                      className="w-4 h-4 rounded accent-[var(--accent-sage)] shrink-0"
                    />
                    <span className={item.completed ? 'line-through text-[var(--text-muted)]' : 'text-[var(--text-primary)]'}>
                      {item.text}
                    </span>
                  </div>
                  <button
                    type="button"
                    onClick={() => handleRemoveChecklistItem(item.id)}
                    aria-label={`Remove checklist item ${item.text}`}
                    className="min-h-[44px] min-w-[44px] flex items-center justify-center text-[var(--text-muted)] hover:text-rose-500 p-1 shrink-0"
                  >
                    <Trash2 className="w-3.5 h-3.5" />
                  </button>
                </div>
              ))}
            </div>
          </div>
        </div>

        {/* Modal Footer */}
        <div className="p-4 border-t border-[var(--border-subtle)] bg-[var(--surface-card-warm)] flex items-center justify-end gap-3">
          <button
            type="button"
            onClick={onClose}
            className="px-5 py-2.5 rounded-xl border border-[var(--border-subtle)] text-xs font-bold text-[var(--text-muted)] hover:text-[var(--text-primary)] transition-all"
          >
            Cancel
          </button>
          <button
            type="button"
            onClick={handleSave}
            disabled={!title.trim()}
            className="px-6 py-2.5 rounded-xl bg-[var(--accent-sage)] hover:opacity-95 disabled:opacity-50 text-white text-xs font-black uppercase tracking-wider shadow-lg active:scale-95 transition-all"
          >
            {planToEdit ? 'Save Changes' : 'Confirm & Schedule Horizon'}
          </button>
        </div>
      </div>
    </div>
  );
};
