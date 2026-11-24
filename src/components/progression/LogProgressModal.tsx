import React, { useState } from 'react';
import { useApp } from '../../context/AppContext';
import { MeasurableTarget, ActivityDomain } from '../../types';
import { X, Clock, Plus, Zap, Check, Tag as TagIcon } from 'lucide-react';
import { soundManager } from '../../utils/soundHaptics';
import { DateUtils } from '../../utils/dateUtils';

interface LogProgressModalProps {
  isOpen: boolean;
  onClose: () => void;
  target?: MeasurableTarget | null;
}

const DOMAIN_OPTIONS: { id: ActivityDomain; label: string; icon: string }[] = [
  { id: 'workout', label: 'Workout / Training', icon: '💪' },
  { id: 'reading', label: 'Reading Session', icon: '📖' },
  { id: 'learning', label: 'Deep Focus / Learning', icon: '🧠' },
  { id: 'screentime', label: 'Digital / Screen Time', icon: '📵' },
  { id: 'impact', label: 'Good Deed / Impact', icon: '🌱' },
  { id: 'target', label: 'Target Session', icon: '🎯' },
  { id: 'skill', label: 'General Skill Practice', icon: '⭐' }
];

export const LogProgressModal: React.FC<LogProgressModalProps> = ({
  isOpen,
  onClose,
  target
}) => {
  const { state, logActivityRecord, showToast } = useApp();

  const activeTargets = state.measurableTargets.filter(t => t.status === 'active');
  const [selectedTargetId, setSelectedTargetId] = useState<string>(target?.id || (activeTargets[0]?.id || ''));

  // Get active target object
  const currentTarget = state.measurableTargets.find(t => t.id === selectedTargetId) || target || null;

  // Domain derived from target or chosen standalone
  const getDomainFromCategory = (cat?: string): ActivityDomain => {
    if (cat === 'fitness') return 'workout';
    if (cat === 'reading') return 'reading';
    if (cat === 'learning' || cat === 'work') return 'learning';
    if (cat === 'digital') return 'screentime';
    if (cat === 'impact') return 'impact';
    return 'target';
  };

  const [domain, setDomain] = useState<ActivityDomain>(
    currentTarget ? getDomainFromCategory(currentTarget.category) : 'target'
  );

  const [title, setTitle] = useState(
    currentTarget ? `${currentTarget.title} Session` : 'Focused Activity Session'
  );
  const [valueDelta, setValueDelta] = useState<string>('1');
  const [durationMinutes, setDurationMinutes] = useState<string>('15');
  const [isPlanned, setIsPlanned] = useState<boolean>(true);
  const [selectedTagIds, setSelectedTagIds] = useState<string[]>(currentTarget?.tagIds || []);
  const [notes, setNotes] = useState<string>('');

  if (!isOpen) return null;

  const currentUnit = currentTarget?.unit || (domain === 'reading' ? 'pages' : domain === 'workout' ? 'reps' : 'min');

  const handleTargetChange = (tId: string) => {
    setSelectedTargetId(tId);
    const found = state.measurableTargets.find(t => t.id === tId);
    if (found) {
      setTitle(`${found.title} Session`);
      setDomain(getDomainFromCategory(found.category));
      setSelectedTagIds(found.tagIds);
      if (found.type === 'quantity' && found.category === 'fitness') setValueDelta('15');
      else if (found.type === 'quantity' && found.category === 'reading') setValueDelta('10');
      else if (found.type === 'duration') setValueDelta('30');
      else setValueDelta('1');
    }
  };

  const handleInsertTimestamp = () => {
    const stamp = `[${DateUtils.todayStr()} ${DateUtils.nowTimeStr()}] `;
    setNotes(prev => (prev ? `${prev}\n${stamp}` : stamp));
    soundManager.playChime('click');
  };

  const handleQuickAdd = (amount: number) => {
    soundManager.playChime('click');
    const currentVal = parseFloat(valueDelta) || 0;
    setValueDelta((currentVal + amount).toString());
  };

  const handleToggleTag = (tagId: string) => {
    setSelectedTagIds(prev =>
      prev.includes(tagId) ? prev.filter(id => id !== tagId) : [...prev, tagId]
    );
  };

  const handleSave = () => {
    const val = parseFloat(valueDelta) || 0;
    if (val <= 0) {
      showToast('Please enter a positive value to log');
      return;
    }

    const dur = parseInt(durationMinutes, 10);

    logActivityRecord({
      title: title.trim() || 'Activity Session',
      domain,
      value: val,
      unit: currentUnit,
      durationMinutes: isNaN(dur) ? undefined : dur,
      targetId: currentTarget ? currentTarget.id : null,
      skillId: currentTarget?.linkedSkillId || null,
      roadmapGoalId: currentTarget?.linkedRoadmapGoalId || null,
      notes: notes.trim(),
      tagIds: selectedTagIds,
      isPlanned
    });

    onClose();
  };

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center p-3 bg-black/70 overflow-y-auto">
      <div className="relative w-full max-w-lg my-6 rounded-2xl bg-[var(--surface-raised)] border border-[var(--line)] p-5 text-[var(--text)] flex flex-col gap-4 max-h-[90vh] overflow-y-auto">
        {/* Header */}
        <div className="flex items-center justify-between border-b border-[var(--line)] pb-3">
          <div className="flex items-center gap-2.5">
            {currentTarget?.icon ? (
              <span className="text-2xl">{currentTarget.icon}</span>
            ) : (
              <Clock className="w-5 h-5 text-[var(--ember)]" />
            )}
            <div>
              <h3 className="text-base font-semibold tracking-tight text-[var(--text)]">
                Log Activity & Progress
              </h3>
              <p className="text-xs text-[var(--text-2)]">
                Add to your Unified Daily Activity Log and earn XP
              </p>
            </div>
          </div>
          <button
            type="button"
            onClick={onClose}
            aria-label="Close log progress modal"
            className="min-h-[44px] min-w-[44px] rounded-[10px] flex items-center justify-center bg-[var(--surface-sunken)] border border-[var(--line)] text-[var(--text-2)] hover:text-[var(--text)]"
          >
            <X className="w-4 h-4" />
          </button>
        </div>

        {/* Target Selector */}
        <div className="flex flex-col gap-1">
          <label className="text-[11px] font-medium uppercase tracking-wider text-[var(--text-2)]">
            Progression Target
          </label>
          <select
            value={selectedTargetId}
            onChange={e => handleTargetChange(e.target.value)}
            className="w-full min-h-[44px] px-3 rounded-[10px] bg-[var(--surface-sunken)] border border-[var(--line)] text-xs font-medium text-[var(--text)] focus:border-[var(--line-strong)] focus:outline-hidden"
          >
            <option value="">Standalone / No linked target</option>
            {activeTargets.map(t => (
              <option key={t.id} value={t.id}>
                {t.title} ({t.currentProgress}/{t.targetValue} {t.unit})
              </option>
            ))}
          </select>
        </div>

        {/* Session Title */}
        <div className="flex flex-col gap-1">
          <label className="text-[11px] font-medium uppercase tracking-wider text-[var(--text-2)]">
            Session Title
          </label>
          <input
            type="text"
            value={title}
            onChange={e => setTitle(e.target.value)}
            placeholder="e.g. Afternoon push-up set, Chapter 3 deep read..."
            className="w-full min-h-[44px] px-3 rounded-[10px] bg-[var(--surface-sunken)] border border-[var(--line)] text-xs font-medium text-[var(--text)] focus:border-[var(--line-strong)] focus:outline-hidden"
          />
        </div>

        {/* Value Delta & Quick Buttons */}
        <div className="p-3.5 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] flex flex-col gap-2.5">
          <div className="flex items-center justify-between">
            <span className="text-xs font-medium text-[var(--text)]">
              Progress Amount ({currentUnit})
            </span>
            {currentTarget?.isReductionTarget && (
              <span className="text-[11px] font-medium text-[var(--danger)]">
                Ceiling: {currentTarget.targetValue} {currentTarget.unit}
              </span>
            )}
          </div>

          <div className="flex items-center gap-2">
            <input
              type="number"
              step="any"
              value={valueDelta}
              onChange={e => setValueDelta(e.target.value)}
              className="flex-1 min-h-[44px] px-3 rounded-[10px] bg-[var(--surface)] border border-[var(--line)] font-mono tabular-nums text-base font-semibold text-center text-[var(--text)] focus:border-[var(--line-strong)] focus:outline-hidden"
            />
            <span className="text-xs font-medium text-[var(--text-2)] min-w-10">
              {currentUnit}
            </span>
          </div>

          {/* Quick Increment Row */}
          <div className="flex items-center gap-1.5 justify-center pt-1 flex-wrap">
            {[1, 5, 10, 15, 25].map(amt => (
              <button
                key={amt}
                type="button"
                onClick={() => handleQuickAdd(amt)}
                className="min-h-[44px] min-w-[44px] px-3 py-1.5 rounded-lg bg-[var(--surface)] hover:bg-[var(--surface-raised)] border border-[var(--line)] text-xs font-medium font-mono tabular-nums text-[var(--text)] transition-colors"
              >
                +{amt}
              </button>
            ))}
          </div>
        </div>

        {/* Duration & Planned/Spontaneous Toggle */}
        <div className="grid grid-cols-2 gap-2.5 text-xs">
          <div className="flex flex-col gap-1">
            <label className="text-[11px] font-medium uppercase tracking-wider text-[var(--text-2)]">
              Duration (Minutes)
            </label>
            <div className="relative flex items-center">
              <input
                type="number"
                value={durationMinutes}
                onChange={e => setDurationMinutes(e.target.value)}
                placeholder="15"
                className="w-full min-h-[44px] px-3 rounded-[10px] bg-[var(--surface-sunken)] border border-[var(--line)] font-mono tabular-nums text-xs text-[var(--text)]"
              />
              <span className="absolute right-3 text-[11px] text-[var(--text-2)]">min</span>
            </div>
          </div>

          <div className="flex flex-col gap-1">
            <label className="text-[11px] font-medium uppercase tracking-wider text-[var(--text-2)]">
              Session Type
            </label>
            <div className="grid grid-cols-2 gap-1 p-1 rounded-[10px] bg-[var(--surface-sunken)] border border-[var(--line)]">
              <button
                type="button"
                onClick={() => setIsPlanned(true)}
                className={`min-h-[44px] py-1.5 rounded-lg text-xs font-medium transition-colors ${
                  isPlanned ? 'bg-[var(--primary)] text-[var(--on-primary)]' : 'text-[var(--text-2)] hover:text-[var(--text)]'
                }`}
              >
                Planned
              </button>
              <button
                type="button"
                onClick={() => setIsPlanned(false)}
                className={`min-h-[44px] py-1.5 rounded-lg text-xs font-medium transition-colors ${
                  !isPlanned ? 'bg-[var(--primary)] text-[var(--on-primary)]' : 'text-[var(--text-2)] hover:text-[var(--text)]'
                }`}
              >
                Spontaneous
              </button>
            </div>
          </div>
        </div>

        {/* Tags Selection */}
        <div className="flex flex-col gap-1.5">
          <label className="text-[11px] font-medium uppercase tracking-wider text-[var(--text-2)]">
            Session Tags
          </label>
          <div className="flex flex-wrap gap-1.5 max-h-24 overflow-y-auto">
            {state.sharedTags.map(tag => {
              const isSelected = selectedTagIds.includes(tag.id);
              return (
                <button
                  key={tag.id}
                  type="button"
                  onClick={() => handleToggleTag(tag.id)}
                  className={`min-h-[44px] px-2.5 py-1 rounded-lg text-xs font-medium border flex items-center gap-1 transition-colors ${
                    isSelected
                      ? 'border-[var(--primary)] bg-[var(--primary)] text-[var(--on-primary)] font-semibold'
                      : 'border-[var(--line)] bg-[var(--surface-sunken)] text-[var(--text-2)] hover:text-[var(--text)]'
                  }`}
                >
                  <span>{tag.name}</span>
                </button>
              );
            })}
          </div>
        </div>

        {/* Notes with Timestamp Button */}
        <div className="flex flex-col gap-1">
          <div className="flex items-center justify-between">
            <label className="text-[11px] font-medium uppercase tracking-wider text-[var(--text-2)]">
              Session Reflection & Notes
            </label>
            <button
              type="button"
              onClick={handleInsertTimestamp}
              className="text-xs text-[var(--ember-text)] hover:underline font-medium flex items-center gap-1 min-h-[44px] px-2"
            >
              <Clock className="w-3.5 h-3.5" />
              <span>+ Insert Stamp</span>
            </button>
          </div>
          <textarea
            rows={2}
            value={notes}
            onChange={e => setNotes(e.target.value)}
            placeholder="Form feedback, obstacles encountered, energetic feeling..."
            className="w-full p-2.5 rounded-[10px] bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)] placeholder-[var(--text-3)] focus:border-[var(--line-strong)] focus:outline-hidden resize-none"
          />
        </div>

        {/* Footer */}
        <div className="flex items-center justify-between pt-2 border-t border-[var(--line)]">
          <div className="flex items-center gap-1.5 text-xs text-[var(--text-2)]">
            <Zap className="w-3.5 h-3.5 text-[var(--warn)]" />
            <span className="font-mono tabular-nums">Awards ~{Math.min(50, Math.max(10, Math.round((parseInt(durationMinutes, 10) || 15) * 0.5)))} XP</span>
          </div>

          <div className="flex items-center gap-2">
            <button
              type="button"
              onClick={onClose}
              className="min-h-[44px] px-3.5 py-2 rounded-[10px] text-xs font-medium text-[var(--text-2)] hover:text-[var(--text)] bg-[var(--surface-sunken)] border border-[var(--line)] transition-colors"
            >
              Cancel
            </button>
            <button
              type="submit"
              onClick={handleSave}
              className="min-h-[44px] px-4 py-2.5 rounded-[10px] bg-[var(--primary)] hover:opacity-90 text-[var(--on-primary)] text-xs font-semibold transition-opacity flex items-center gap-1.5"
            >
              <Check className="w-4 h-4" />
              <span>Log Activity Record</span>
            </button>
          </div>
        </div>
      </div>
    </div>
  );
};
