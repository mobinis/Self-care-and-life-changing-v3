import React, { useState, useEffect, useMemo } from 'react';
import { useApp } from '../../context/AppContext';
import {
  FutureHorizonPlan,
  AdvanceReminderOffset,
  AdvanceOffsetUnit
} from '../../types';
import {
  formatOffsetLabel,
  createDefaultAdvanceOffsets,
  formatLocalDateStr,
  buildWoopImplementationIntention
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
  Award,
  Compass,
  BookOpen,
  Footprints,
  Heart,
  ChevronDown,
  ChevronUp,
  ShieldAlert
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
  const [customLogoUrl, setCustomLogoUrl] = useState<string>('compass');
  const [customAudioUrl, setCustomAudioUrl] = useState<string>('zen_bell');
  const [advanceReminders, setAdvanceReminders] = useState<AdvanceReminderOffset[]>(createDefaultAdvanceOffsets());
  const [checklistItems, setChecklistItems] = useState<{ id: string; text: string; completed: boolean }[]>([]);
  const [newChecklistText, setNewChecklistText] = useState<string>('');
  const [showMediaPicker, setShowMediaPicker] = useState<boolean>(false);

  // WOOP (Oettingen 2014) optional obstacle & contingency fields
  const [showWoopSection, setShowWoopSection] = useState<boolean>(false);
  const [woopOutcome, setWoopOutcome] = useState<string>('');
  const [woopObstacle, setWoopObstacle] = useState<string>('');
  const [woopPlan, setWoopPlan] = useState<string>('');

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
      setCustomLogoUrl(planToEdit.customLogoUrl || 'compass');
      setCustomAudioUrl(planToEdit.customAudioUrl || 'zen_bell');
      setAdvanceReminders(
        Array.isArray(planToEdit.advanceReminders) && planToEdit.advanceReminders.length > 0
          ? planToEdit.advanceReminders
          : createDefaultAdvanceOffsets()
      );
      setChecklistItems(planToEdit.checklistItems || []);
      setWoopOutcome(planToEdit.woopOutcome || '');
      setWoopObstacle(planToEdit.woopObstacle || '');
      setWoopPlan(planToEdit.woopPlan || '');
      setShowWoopSection(Boolean(planToEdit.woopOutcome || planToEdit.woopObstacle || planToEdit.woopPlan));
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
      setCustomLogoUrl('compass');
      setCustomAudioUrl('zen_bell');
      setAdvanceReminders(createDefaultAdvanceOffsets());
      setChecklistItems([
        { id: '1', text: 'Prepare essentials & gear', completed: false },
        { id: '2', text: 'Confirm schedule & commitments', completed: false }
      ]);
      setWoopOutcome('');
      setWoopObstacle('');
      setWoopPlan('');
      setShowWoopSection(false);
    }
    setNewChecklistText('');
    setShowMediaPicker(false);
  }, [isOpen, planToEdit]);

  const woopPreview = useMemo(
    () => buildWoopImplementationIntention({ woopOutcome, woopObstacle, woopPlan }),
    [woopOutcome, woopObstacle, woopPlan]
  );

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
      woopOutcome: woopOutcome.trim() || undefined,
      woopObstacle: woopObstacle.trim() || undefined,
      woopPlan: woopPlan.trim() || undefined,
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
    { id: 'trip_travel', label: 'Trip & Travel', icon: Compass },
    { id: 'learning_skill', label: 'Learn Skill', icon: BookOpen },
    { id: 'wellness_walk', label: 'Walk / Routine', icon: Footprints },
    { id: 'event_milestone', label: 'Big Milestone', icon: Award },
    { id: 'habit_routine', label: 'Life Ritual', icon: Heart }
  ];

  return (
    <div className="fixed inset-0 z-[9990] flex items-end sm:items-center justify-center p-0 sm:p-4 bg-black/75 overflow-y-auto">
      <div className="relative w-full max-w-2xl max-h-[92vh] sm:my-auto rounded-t-[16px] sm:rounded-2xl bg-[var(--surface-raised)] border border-[var(--line)] overflow-hidden flex flex-col text-[var(--text)]">
        {/* Header Bar */}
        <div className="p-4 sm:p-5 border-b border-[var(--line)] flex items-center justify-between bg-[var(--surface)]">
          <div className="flex items-center gap-3 min-w-0">
            <div className="w-11 h-11 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] flex items-center justify-center overflow-hidden shrink-0">
              <EntityIcon icon={customLogoUrl} alt={title || 'Horizon Logo'} sizeClass="w-11 h-11" textClass="text-lg" />
            </div>
            <div className="min-w-0">
              <h2 className="text-base sm:text-lg font-semibold text-[var(--text)] tracking-tight truncate">
                {planToEdit ? 'Edit Horizon Plan' : 'Plan Future Horizon & Trip'}
              </h2>
              <p className="text-xs text-[var(--text-2)]">
                Schedule dates, spans, and advance reminder offsets
              </p>
            </div>
          </div>
          <button
            type="button"
            onClick={onClose}
            aria-label="Close horizon modal"
            className="min-h-[44px] min-w-[44px] flex items-center justify-center p-2 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-[var(--text-2)] hover:text-[var(--text)] transition-colors shrink-0"
          >
            <X className="w-5 h-5 stroke-[1.75]" />
          </button>
        </div>

        {/* Modal Body */}
        <div className="p-4 sm:p-5 overflow-y-auto flex flex-col gap-4 max-h-[calc(92vh-140px)]">
          {/* Title & Description */}
          <div className="flex flex-col gap-2.5">
            <label className="text-xs font-semibold text-[var(--text-2)] uppercase tracking-wider">
              Title & Description
            </label>
            <input
              type="text"
              value={title}
              onChange={(e) => setTitle(e.target.value)}
              placeholder="e.g., Trip to Kyoto (13th-18th), Learn Cooking Basics, Evening Walk"
              className="w-full min-h-[44px] px-3.5 py-2.5 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-sm font-medium text-[var(--text)] focus:border-[var(--primary)] focus:outline-hidden"
            />
            <textarea
              value={description}
              onChange={(e) => setDescription(e.target.value)}
              placeholder="Add key notes, purpose, or objectives..."
              rows={2}
              className="w-full px-3.5 py-2.5 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)] focus:border-[var(--primary)] focus:outline-hidden"
            />
          </div>

          {/* Category Selector */}
          <div className="flex flex-col gap-2">
            <label className="text-xs font-semibold text-[var(--text-2)] uppercase tracking-wider">
              Horizon Category
            </label>
            <div className="grid grid-cols-2 sm:grid-cols-3 gap-2">
              {categoryOptions.map((opt) => (
                <button
                  key={opt.id}
                  type="button"
                  onClick={() => setCategory(opt.id as FutureHorizonPlan['category'])}
                  className={`min-h-[44px] px-3 py-2 rounded-xl text-xs font-medium border flex items-center gap-2 transition-colors ${
                    category === opt.id
                      ? 'bg-[var(--primary)] border-[var(--primary)] text-[var(--on-primary)] font-semibold'
                      : 'bg-[var(--surface-sunken)] border-[var(--line)] text-[var(--text-2)] hover:text-[var(--text)]'
                  }`}
                >
                  <opt.icon className="w-3.5 h-3.5 stroke-[1.75] shrink-0" />
                  <span className="truncate">{opt.label}</span>
                </button>
              ))}
            </div>
          </div>

          {/* Date & Date Range Configuration */}
          <div className="flex flex-col gap-3 p-4 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)]">
            <div className="flex items-center justify-between gap-2 flex-wrap">
              <label className="text-xs font-semibold text-[var(--text)] flex items-center gap-1.5 uppercase tracking-wider">
                <Calendar className="w-3.5 h-3.5 stroke-[1.75] text-[var(--ember-text)]" />
                <span>Target Date or Date Span</span>
              </label>

              <button
                type="button"
                onClick={() => setIsRange(!isRange)}
                className={`min-h-[44px] px-3 py-1.5 rounded-lg text-xs font-medium border transition-colors ${
                  isRange
                    ? 'bg-[var(--primary)] border-[var(--primary)] text-[var(--on-primary)] font-semibold'
                    : 'bg-[var(--surface)] border-[var(--line)] text-[var(--text-2)]'
                }`}
              >
                {isRange ? 'Multi-Day Span Enabled' : 'Enable Date Span'}
              </button>
            </div>

            <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
              <div>
                <span className="text-[11px] font-medium text-[var(--text-2)] block mb-1">
                  {isRange ? 'Start Date' : 'Event / Horizon Date'}
                </span>
                <input
                  type="date"
                  value={startDate}
                  onChange={(e) => setStartDate(e.target.value)}
                  className="w-full min-h-[44px] px-3 py-2 rounded-xl bg-[var(--surface)] border border-[var(--line)] text-xs font-medium tabular-nums text-[var(--text)]"
                />
              </div>

              {isRange && (
                <div>
                  <span className="text-[11px] font-medium text-[var(--text-2)] block mb-1">
                    End Date
                  </span>
                  <input
                    type="date"
                    value={endDate}
                    min={startDate}
                    onChange={(e) => setEndDate(e.target.value)}
                    className="w-full min-h-[44px] px-3 py-2 rounded-xl bg-[var(--surface)] border border-[var(--line)] text-xs font-medium tabular-nums text-[var(--text)]"
                  />
                </div>
              )}
            </div>

            <div className="grid grid-cols-1 sm:grid-cols-2 gap-3 pt-2 border-t border-[var(--line)]">
              <div>
                <span className="text-[11px] font-medium text-[var(--text-2)] block mb-1">Target Time</span>
                <input
                  type="time"
                  value={startTime}
                  onChange={(e) => setStartTime(e.target.value)}
                  className="w-full min-h-[44px] px-3 py-2 rounded-xl bg-[var(--surface)] border border-[var(--line)] text-xs font-medium tabular-nums text-[var(--text)]"
                />
              </div>
              <div>
                <span className="text-[11px] font-medium text-[var(--text-2)] block mb-1">Location (optional)</span>
                <input
                  type="text"
                  value={location}
                  onChange={(e) => setLocation(e.target.value)}
                  placeholder="e.g., Kyoto, Kitchen, Park"
                  className="w-full min-h-[44px] px-3 py-2 rounded-xl bg-[var(--surface)] border border-[var(--line)] text-xs text-[var(--text)]"
                />
              </div>
            </div>
          </div>

          {/* WOOP Reality Check (Optional — Oettingen 2014) */}
          <div className="flex flex-col gap-2.5 p-4 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)]">
            <button
              type="button"
              onClick={() => setShowWoopSection(prev => !prev)}
              aria-expanded={showWoopSection}
              className="w-full min-h-[44px] flex items-center justify-between gap-2 text-left"
            >
              <div className="flex items-center gap-2 min-w-0">
                <ShieldAlert className="w-4 h-4 stroke-[1.75] text-[var(--ember-text)] shrink-0" />
                <div className="min-w-0">
                  <span className="text-xs font-semibold text-[var(--text)] block">
                    WOOP Reality Check (Optional)
                  </span>
                  <span className="text-[11px] text-[var(--text-2)] block truncate">
                    Pair best outcome with main obstacle and an If-Then plan (Oettingen 2014)
                  </span>
                </div>
              </div>
              {showWoopSection ? <ChevronUp className="w-4 h-4 text-[var(--text-2)] shrink-0" /> : <ChevronDown className="w-4 h-4 text-[var(--text-2)] shrink-0" />}
            </button>

            {showWoopSection && (
              <div className="flex flex-col gap-2.5 pt-2 border-t border-[var(--line)]">
                <div>
                  <label htmlFor="woop-outcome" className="text-[11px] font-medium text-[var(--text-2)] block mb-1">
                    Desired Outcome (Why this horizon matters)
                  </label>
                  <input
                    id="woop-outcome"
                    type="text"
                    value={woopOutcome}
                    onChange={(e) => setWoopOutcome(e.target.value)}
                    placeholder="e.g., Rested, unhurried mornings with daily walks preserved"
                    className="w-full min-h-[44px] px-3 py-2 rounded-xl bg-[var(--surface)] border border-[var(--line)] text-xs text-[var(--text)]"
                  />
                </div>
                <div>
                  <label htmlFor="woop-obstacle" className="text-[11px] font-medium text-[var(--text-2)] block mb-1">
                    Main Internal or Situational Obstacle
                  </label>
                  <input
                    id="woop-obstacle"
                    type="text"
                    value={woopObstacle}
                    onChange={(e) => setWoopObstacle(e.target.value)}
                    placeholder="e.g., Travel fatigue makes me skip evening packing or sleep"
                    className="w-full min-h-[44px] px-3 py-2 rounded-xl bg-[var(--surface)] border border-[var(--line)] text-xs text-[var(--text)]"
                  />
                </div>
                <div>
                  <label htmlFor="woop-plan" className="text-[11px] font-medium text-[var(--text-2)] block mb-1">
                    If-Obstacle-Then Fallback Plan
                  </label>
                  <input
                    id="woop-plan"
                    type="text"
                    value={woopPlan}
                    onChange={(e) => setWoopPlan(e.target.value)}
                    placeholder="e.g., Set 5-minute essentials pack before dinner"
                    className="w-full min-h-[44px] px-3 py-2 rounded-xl bg-[var(--surface)] border border-[var(--line)] text-xs text-[var(--text)]"
                  />
                </div>
                {woopPreview.ifThenStatement && (
                  <p className="text-[11px] text-[var(--ember-text)] bg-[var(--ember-soft)] border border-[var(--ember)]/25 rounded-lg px-3 py-2">
                    {woopPreview.ifThenStatement}
                  </p>
                )}
              </div>
            )}
          </div>

          {/* Advance Reminders Matrix */}
          <div className="flex flex-col gap-3 p-4 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)]">
            <div>
              <span className="text-xs font-semibold text-[var(--text)] uppercase tracking-wider flex items-center gap-1.5">
                <Bell className="w-3.5 h-3.5 stroke-[1.75] text-[var(--ember-text)]" />
                <span>Multi-Tiered Advance Reminders</span>
              </span>
              <span className="text-[11px] text-[var(--text-2)]">
                Toggle offsets on/off individually, choose Hard Takeover vs Normal, or add custom offsets
              </span>
            </div>

            <div className="flex flex-col gap-2">
              {advanceReminders.map((offset) => (
                <div
                  key={offset.id}
                  className={`flex items-center justify-between gap-2 p-3 rounded-xl border transition-colors ${
                    offset.enabled
                      ? 'bg-[var(--surface)] border-[var(--line-strong)] text-[var(--text)]'
                      : 'bg-[var(--surface)]/60 border-[var(--line)] text-[var(--text-2)] opacity-75'
                  }`}
                >
                  <div className="flex items-center gap-3 min-w-0">
                    <input
                      type="checkbox"
                      checked={offset.enabled}
                      aria-label={`Enable ${formatOffsetLabel(offset.offsetValue, offset.offsetUnit)} reminder`}
                      onChange={() => toggleAdvanceReminder(offset.id)}
                      className="w-5 h-5 rounded accent-[var(--primary)] cursor-pointer shrink-0"
                    />
                    <div className="min-w-0">
                      <span className="text-xs font-semibold block truncate tabular-nums">
                        {formatOffsetLabel(offset.offsetValue, offset.offsetUnit)}
                      </span>
                      <span className="text-[11px] block text-[var(--text-2)]">
                        {offset.intensity === 'hard' ? 'Full-Screen Takeover Alarm' : 'High-Priority Notification'}
                      </span>
                    </div>
                  </div>

                  <div className="flex items-center gap-1.5 shrink-0">
                    {offset.enabled && (
                      <button
                        type="button"
                        onClick={() => toggleReminderIntensity(offset.id)}
                        className={`min-h-[44px] px-2.5 py-1 rounded-lg text-[11px] font-semibold uppercase tracking-wider border ${
                          offset.intensity === 'hard'
                            ? 'bg-[var(--ember-soft)] text-[var(--danger)] border-[var(--danger)]/40'
                            : 'bg-[var(--surface-sunken)] text-[var(--text-2)] border-[var(--line)]'
                        }`}
                      >
                        {offset.intensity === 'hard' ? 'Hard Alarm' : 'Normal'}
                      </button>
                    )}
                    <button
                      type="button"
                      onClick={() => handleRemoveOffset(offset.id)}
                      aria-label={`Remove ${formatOffsetLabel(offset.offsetValue, offset.offsetUnit)} offset`}
                      className="min-h-[44px] min-w-[44px] flex items-center justify-center p-1.5 rounded-lg text-[var(--text-2)] hover:text-[var(--danger)] transition-colors"
                    >
                      <Trash2 className="w-4 h-4 stroke-[1.75]" />
                    </button>
                  </div>
                </div>
              ))}
            </div>

            {/* Add Custom Advance Offset */}
            <div className="flex flex-wrap items-center gap-2 pt-2 border-t border-[var(--line)]">
              <span className="text-[11px] font-medium text-[var(--text-2)]">Custom Offset:</span>
              <input
                type="number"
                min={1}
                max={365}
                value={customOffsetVal}
                onChange={(e) => setCustomOffsetVal(parseInt(e.target.value, 10) || 1)}
                className="w-16 min-h-[44px] px-2.5 py-1.5 rounded-lg bg-[var(--surface)] border border-[var(--line)] text-xs font-semibold tabular-nums text-[var(--text)]"
              />
              <select
                value={customOffsetUnit}
                onChange={(e) => setCustomOffsetUnit(e.target.value as AdvanceOffsetUnit)}
                className="min-h-[44px] px-2.5 py-1.5 rounded-lg bg-[var(--surface)] border border-[var(--line)] text-xs font-medium text-[var(--text)]"
              >
                <option value="hours">Hours before</option>
                <option value="days">Days before</option>
                <option value="weeks">Weeks before</option>
                <option value="months">Months before</option>
              </select>
              <select
                value={customOffsetIntensity}
                onChange={(e) => setCustomOffsetIntensity(e.target.value as 'normal' | 'hard')}
                className="min-h-[44px] px-2.5 py-1.5 rounded-lg bg-[var(--surface)] border border-[var(--line)] text-xs font-medium text-[var(--text)]"
              >
                <option value="normal">Normal</option>
                <option value="hard">Hard Alarm</option>
              </select>
              <button
                type="button"
                onClick={handleAddCustomOffset}
                className="min-h-[44px] px-3 py-1.5 rounded-lg bg-[var(--primary)] text-[var(--on-primary)] text-xs font-semibold flex items-center gap-1 transition-opacity hover:opacity-90"
              >
                <Plus className="w-3.5 h-3.5 stroke-[1.75]" />
                <span>Add Offset</span>
              </button>
            </div>
          </div>

          {/* Custom Visual Identity & Ringtone Selector */}
          <div className="flex flex-col gap-2">
            <div className="flex items-center justify-between">
              <label className="text-xs font-semibold text-[var(--text-2)] uppercase tracking-wider">
                Visual Identity & Ringtone
              </label>
              <button
                type="button"
                onClick={() => setShowMediaPicker(!showMediaPicker)}
                className="min-h-[44px] px-2 text-xs font-medium text-[var(--ember-text)] hover:underline"
              >
                {showMediaPicker ? 'Hide Customizer' : 'Customize Icon & Sound'}
              </button>
            </div>

            {showMediaPicker && (
              <CustomMediaPicker
                defaultIcon="compass"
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
          <div className="flex flex-col gap-2 p-4 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)]">
            <label className="text-xs font-semibold text-[var(--text)] uppercase tracking-wider flex items-center gap-1.5">
              <CheckCircle2 className="w-3.5 h-3.5 stroke-[1.75] text-[var(--ok)]" />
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
                placeholder="Add sub-task (e.g., pack bag, confirm schedule)..."
                className="flex-1 min-h-[44px] px-3 py-2 rounded-xl bg-[var(--surface)] border border-[var(--line)] text-xs text-[var(--text)]"
              />
              <button
                type="button"
                onClick={handleAddChecklistItem}
                aria-label="Add checklist item"
                className="min-h-[44px] min-w-[44px] flex items-center justify-center p-2 rounded-xl bg-[var(--primary)] text-[var(--on-primary)] font-semibold shrink-0"
              >
                <Plus className="w-4 h-4 stroke-[1.75]" />
              </button>
            </div>

            <div className="flex flex-col gap-1.5 mt-1">
              {checklistItems.map((item) => (
                <div
                  key={item.id}
                  className="flex items-center justify-between px-3 py-2 rounded-xl bg-[var(--surface)] border border-[var(--line)] text-xs"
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
                      className="w-4 h-4 rounded accent-[var(--primary)] shrink-0"
                    />
                    <span className={item.completed ? 'line-through text-[var(--text-2)]' : 'text-[var(--text)]'}>
                      {item.text}
                    </span>
                  </div>
                  <button
                    type="button"
                    onClick={() => handleRemoveChecklistItem(item.id)}
                    aria-label={`Remove checklist item ${item.text}`}
                    className="min-h-[44px] min-w-[44px] flex items-center justify-center text-[var(--text-2)] hover:text-[var(--danger)] p-1 shrink-0"
                  >
                    <Trash2 className="w-3.5 h-3.5 stroke-[1.75]" />
                  </button>
                </div>
              ))}
            </div>
          </div>
        </div>

        {/* Modal Footer */}
        <div className="p-4 border-t border-[var(--line)] bg-[var(--surface)] flex items-center justify-end gap-3">
          <button
            type="button"
            onClick={onClose}
            className="min-h-[44px] px-5 py-2.5 rounded-xl border border-[var(--line)] text-xs font-medium text-[var(--text-2)] hover:text-[var(--text)] transition-colors"
          >
            Cancel
          </button>
          <button
            type="button"
            onClick={handleSave}
            disabled={!title.trim()}
            className="min-h-[44px] px-5 py-2.5 rounded-xl bg-[var(--primary)] hover:opacity-90 disabled:opacity-40 text-[var(--on-primary)] text-xs font-semibold transition-opacity"
          >
            {planToEdit ? 'Save Changes' : 'Save Horizon Plan'}
          </button>
        </div>
      </div>
    </div>
  );
};
