import React, { useState } from 'react';
import { useApp } from '../context/AppContext';
import { Plus, Check, ChevronDown, ChevronRight, Trash2, Clock, Target, Anchor, Layers } from 'lucide-react';
import { createSchedulePrefillFromSkill } from '../utils/recordInterconnectionHelpers';
import { DateUtils } from '../utils/dateUtils';
import { EntityIcon } from '../components/common/EntityIcon';

export const SkillsScreen: React.FC = () => {
  const {
    state,
    toggleHabit,
    incrementCountHabit,
    addSkillNode,
    deleteSkillNode,
    openQuickAdd
  } = useApp();

  const [expandedPillars, setExpandedPillars] = useState<Record<string, boolean>>({
    learn: true,
    build: true,
    body: true,
    mind: true,
    care: true,
    faith: true
  });

  const [confirmDeleteSkillId, setConfirmDeleteSkillId] = useState<string | null>(null);
  const [isAddOpen, setIsAddOpen] = useState<boolean>(false);
  const [newSkill, setNewSkill] = useState<{
    name: string;
    emoji: string;
    parent: string;
    kind: 'check' | 'count' | 'quit' | 'step';
    nature: 'skill' | 'technique' | 'concept' | 'course' | 'habit';
    importance: 'critical' | 'high' | 'medium' | 'low';
    anchor: string;
    routineTime: 'morning' | 'afternoon' | 'evening' | 'anytime';
    unit: string;
    goal: number;
  }>({
    name: '',
    emoji: '',
    parent: 'learn',
    kind: 'check',
    nature: 'skill',
    importance: 'medium',
    anchor: '',
    routineTime: 'morning',
    unit: '',
    goal: 1
  });

  const rootPillars = state.nodes.filter(n => n.p === '0');

  const toggleExpand = (id: string) => {
    setExpandedPillars(prev => ({ ...prev, [id]: !prev[id] }));
  };

  const isCheckedToday = (id: string) => {
    const today = DateUtils.todayStr();
    return state.ev.some(e => e.n === id && e.d === today);
  };

  const getCountToday = (id: string) => {
    const today = DateUtils.todayStr();
    const ev = state.ev.find(e => e.n === id && e.d === today);
    return ev ? ev.c : 0;
  };

  const handleCreateSkill = (e: React.FormEvent) => {
    e.preventDefault();
    if (!newSkill.name.trim()) return;

    addSkillNode({
      p: newSkill.parent,
      e: newSkill.emoji.trim() || '🎯',
      n: newSkill.name.trim(),
      k: newSkill.kind,
      g: newSkill.goal,
      u: newSkill.unit,
      nature: newSkill.nature,
      importance: newSkill.importance,
      ifThenAnchor: newSkill.anchor || null,
      routineTime: newSkill.routineTime
    });

    setIsAddOpen(false);
    setNewSkill({
      name: '',
      emoji: '',
      parent: 'learn',
      kind: 'check',
      nature: 'skill',
      importance: 'medium',
      anchor: '',
      routineTime: 'morning',
      unit: '',
      goal: 1
    });
  };

  return (
    <div className="flex flex-col gap-4">
      <div className="flex items-center justify-between px-1 gap-3">
        <div>
          <h2 className="text-xl font-semibold text-[var(--text)] flex items-center gap-2 tracking-tight">
            <Target className="w-5 h-5 stroke-[1.75] text-[var(--ember-text)]" />
            <span>Hierarchical Skill Tree</span>
          </h2>
          <p className="text-xs text-[var(--text-2)] mt-0.5">
            Structured curriculum across Mind, Body, Craft, and Faith
          </p>
        </div>

        <button
          type="button"
          onClick={() => setIsAddOpen(true)}
          className="min-h-[44px] flex items-center gap-1.5 px-3.5 py-2 rounded-xl bg-[var(--primary)] text-[var(--on-primary)] text-xs font-semibold hover:opacity-90 transition-opacity shrink-0"
        >
          <Plus className="w-4 h-4 stroke-[1.75]" />
          <span>New Skill</span>
        </button>
      </div>

      {/* Pillars Tree */}
      <div className="flex flex-col gap-3">
        {rootPillars.map(pillar => {
          const children = state.nodes.filter(n => n.p === pillar.id);
          const isExpanded = expandedPillars[pillar.id] ?? true;

          return (
            <div
              key={pillar.id}
              className="rounded-xl bg-[var(--surface)] border border-[var(--line)] overflow-hidden"
            >
              {/* Pillar Header */}
              <button
                type="button"
                onClick={() => toggleExpand(pillar.id)}
                className="w-full min-h-[44px] p-4 flex items-center justify-between bg-[var(--surface-raised)] hover:bg-[var(--surface-sunken)] transition-colors"
              >
                <div className="flex items-center gap-3 min-w-0">
                  <div className="w-9 h-9 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] flex items-center justify-center shrink-0">
                    {pillar.e ? (
                      <EntityIcon
                        icon={pillar.e}
                        alt={pillar.n}
                        className="w-6 h-6 rounded-md object-cover"
                        emojiClassName="text-xl leading-none"
                      />
                    ) : (
                      <Layers className="w-4 h-4 stroke-[1.75] text-[var(--text-2)]" />
                    )}
                  </div>
                  <div className="text-left min-w-0">
                    <h3 className="text-sm font-semibold text-[var(--text)] truncate">
                      {pillar.n}
                    </h3>
                    <p className="text-[11px] text-[var(--text-2)] tabular-nums">
                      {children.length} sub-skills & practices
                    </p>
                  </div>
                </div>

                <div className="flex items-center gap-2 shrink-0">
                  <span className="text-[11px] font-medium px-2 py-0.5 rounded-md bg-[var(--surface-sunken)] text-[var(--text-2)] border border-[var(--line)] uppercase">
                    {pillar.importance}
                  </span>
                  {isExpanded ? (
                    <ChevronDown className="w-4 h-4 stroke-[1.75] text-[var(--text-2)]" />
                  ) : (
                    <ChevronRight className="w-4 h-4 stroke-[1.75] text-[var(--text-2)]" />
                  )}
                </div>
              </button>

              {/* Children Nodes */}
              {isExpanded && (
                <div className="p-3 flex flex-col gap-2 border-t border-[var(--line)]">
                  {children.length === 0 ? (
                    <p className="text-xs text-center py-3 text-[var(--text-2)]">
                      No sub-skills yet. Select New Skill to add one.
                    </p>
                  ) : (
                    children.map(sub => {
                      const checked = isCheckedToday(sub.id);
                      const count = getCountToday(sub.id);

                      return (
                        <div
                          key={sub.id}
                          className={`p-3 rounded-lg border flex flex-col sm:flex-row sm:items-center justify-between gap-3 ${
                            checked
                              ? 'bg-[var(--surface-raised)] border-[var(--ok)]'
                              : 'bg-[var(--surface-sunken)] border-[var(--line)]'
                          }`}
                        >
                          <div className="flex items-center gap-2.5 min-w-0">
                            <div className="w-8 h-8 rounded-lg bg-[var(--surface)] border border-[var(--line)] flex items-center justify-center shrink-0">
                              <EntityIcon
                                icon={sub.e}
                                alt={sub.n}
                                className="w-5 h-5 rounded-sm object-cover"
                                emojiClassName="text-lg leading-none"
                              />
                            </div>
                            <div className="min-w-0">
                              <div className="flex items-center gap-2 flex-wrap">
                                <h4 className="text-xs font-semibold text-[var(--text)]">
                                  {sub.n}
                                </h4>
                                <span className="text-[10px] font-medium px-1.5 py-0.5 rounded-md bg-[var(--surface)] text-[var(--text-2)] border border-[var(--line)]">
                                  {sub.nature}
                                </span>
                              </div>
                              {sub.ifThenAnchor && (
                                <p className="text-[11px] text-[var(--ember-text)] flex items-center gap-1 mt-0.5">
                                  <Anchor className="w-3 h-3 stroke-[1.75] shrink-0" />
                                  <span className="truncate">Cue: {sub.ifThenAnchor}</span>
                                </p>
                              )}
                            </div>
                          </div>

                          <div className="flex items-center gap-1.5 self-end sm:self-auto shrink-0">
                            {sub.k === 'count' ? (
                              <div className="flex items-center gap-1 bg-[var(--surface)] border border-[var(--line)] rounded-lg p-1 text-xs">
                                <button
                                  type="button"
                                  onClick={() => incrementCountHabit(sub.id, -1)}
                                  aria-label={`Decrease ${sub.n} count`}
                                  className="min-w-[44px] min-h-[44px] rounded-md text-[var(--text-2)] hover:text-[var(--text)] flex items-center justify-center font-semibold"
                                >
                                  -
                                </button>
                                <span className="font-mono tabular-nums text-[var(--text)] font-semibold px-1.5">
                                  {count}/{sub.g}
                                </span>
                                <button
                                  type="button"
                                  onClick={() => incrementCountHabit(sub.id, 1)}
                                  aria-label={`Increase ${sub.n} count`}
                                  className="min-w-[44px] min-h-[44px] bg-[var(--primary)] text-[var(--on-primary)] rounded-md flex items-center justify-center font-semibold"
                                >
                                  +
                                </button>
                              </div>
                            ) : (
                              <button
                                type="button"
                                onClick={() => toggleHabit(sub.id)}
                                aria-label={checked ? `Mark ${sub.n} incomplete` : `Mark ${sub.n} complete`}
                                className={`min-w-[44px] min-h-[44px] rounded-lg border flex items-center justify-center transition-colors ${
                                  checked
                                    ? 'bg-[var(--primary)] border-[var(--primary)] text-[var(--on-primary)]'
                                    : 'bg-[var(--surface)] border-[var(--line)] text-[var(--text-2)] hover:border-[var(--line-strong)]'
                                }`}
                              >
                                {checked && <Check className="w-4 h-4 stroke-[2]" />}
                              </button>
                            )}

                            <button
                              type="button"
                              onClick={() => {
                                const prefill = createSchedulePrefillFromSkill(sub);
                                openQuickAdd('timeblock', {
                                  title: prefill.title,
                                  duration: prefill.duration,
                                  date: prefill.date,
                                  startTime: prefill.startTime
                                });
                              }}
                              aria-label={`Schedule focus block for ${sub.n}`}
                              className="min-w-[44px] min-h-[44px] rounded-lg text-[var(--text-2)] hover:text-[var(--ember-text)] flex items-center justify-center transition-colors"
                              title="Schedule Focus Block"
                            >
                              <Clock className="w-4 h-4 stroke-[1.75]" />
                            </button>

                            {confirmDeleteSkillId === sub.id ? (
                              <div className="flex items-center gap-1">
                                <button
                                  type="button"
                                  onClick={() => {
                                    deleteSkillNode(sub.id);
                                    setConfirmDeleteSkillId(null);
                                  }}
                                  className="min-h-[44px] px-2.5 py-1 rounded-lg bg-[var(--surface)] border border-[var(--danger)] text-xs font-semibold text-[var(--danger)]"
                                >
                                  Confirm
                                </button>
                                <button
                                  type="button"
                                  onClick={() => setConfirmDeleteSkillId(null)}
                                  className="min-h-[44px] px-2 py-1 rounded-lg text-xs text-[var(--text-2)] hover:text-[var(--text)]"
                                >
                                  Cancel
                                </button>
                              </div>
                            ) : (
                              <button
                                type="button"
                                onClick={() => setConfirmDeleteSkillId(sub.id)}
                                aria-label={`Delete ${sub.n}`}
                                className="min-w-[44px] min-h-[44px] rounded-lg text-[var(--text-2)] hover:text-[var(--danger)] flex items-center justify-center transition-colors"
                                title="Delete"
                              >
                                <Trash2 className="w-4 h-4 stroke-[1.75]" />
                              </button>
                            )}
                          </div>
                        </div>
                      );
                    })
                  )}
                </div>
              )}
            </div>
          );
        })}
      </div>

      {/* Add Skill Modal */}
      {isAddOpen && (
        <div className="fixed inset-0 z-50 bg-black/70 flex items-center justify-center p-4">
          <form
            onSubmit={handleCreateSkill}
            className="w-full max-w-md rounded-xl bg-[var(--surface)] border border-[var(--line)] p-6 flex flex-col gap-4"
          >
            <h3 className="text-base font-semibold text-[var(--text)]">
              Add New Skill or Practice
            </h3>

            <div className="flex gap-2">
              <input
                type="text"
                placeholder="Icon"
                aria-label="Optional icon"
                value={newSkill.emoji}
                onChange={e => setNewSkill({ ...newSkill, emoji: e.target.value })}
                className="w-16 min-h-[44px] p-2.5 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-center text-sm text-[var(--text)]"
              />
              <input
                type="text"
                placeholder="Skill or Practice Name"
                required
                value={newSkill.name}
                onChange={e => setNewSkill({ ...newSkill, name: e.target.value })}
                className="flex-1 min-h-[44px] p-2.5 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)]"
              />
            </div>

            <div className="grid grid-cols-2 gap-2">
              <div>
                <label className="text-[10px] font-semibold text-[var(--text-2)] uppercase tracking-wider">Parent Pillar</label>
                <select
                  value={newSkill.parent}
                  onChange={e => setNewSkill({ ...newSkill, parent: e.target.value })}
                  className="w-full min-h-[44px] mt-1 p-2 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)]"
                >
                  {rootPillars.map(p => (
                    <option key={p.id} value={p.id}>{p.n}</option>
                  ))}
                </select>
              </div>

              <div>
                <label className="text-[10px] font-semibold text-[var(--text-2)] uppercase tracking-wider">Nature</label>
                <select
                  value={newSkill.nature}
                  onChange={e => setNewSkill({ ...newSkill, nature: e.target.value as 'skill' | 'technique' | 'concept' | 'course' | 'habit' })}
                  className="w-full min-h-[44px] mt-1 p-2 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)]"
                >
                  <option value="habit">Habit</option>
                  <option value="skill">Skill</option>
                  <option value="technique">Technique</option>
                  <option value="concept">Concept</option>
                  <option value="course">Course</option>
                </select>
              </div>
            </div>

            <div className="grid grid-cols-2 gap-2">
              <div>
                <label className="text-[10px] font-semibold text-[var(--text-2)] uppercase tracking-wider">Interaction Type</label>
                <select
                  value={newSkill.kind}
                  onChange={e => setNewSkill({ ...newSkill, kind: e.target.value as 'check' | 'count' | 'quit' | 'step' })}
                  className="w-full min-h-[44px] mt-1 p-2 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)]"
                >
                  <option value="check">Checkmark</option>
                  <option value="count">Counter</option>
                  <option value="quit">Quit (Negative)</option>
                </select>
              </div>

              <div>
                <label className="text-[10px] font-semibold text-[var(--text-2)] uppercase tracking-wider">Routine Window</label>
                <select
                  value={newSkill.routineTime}
                  onChange={e => setNewSkill({ ...newSkill, routineTime: e.target.value as 'morning' | 'afternoon' | 'evening' | 'anytime' })}
                  className="w-full min-h-[44px] mt-1 p-2 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)]"
                >
                  <option value="morning">Morning</option>
                  <option value="afternoon">Afternoon</option>
                  <option value="evening">Evening</option>
                  <option value="anytime">Anytime</option>
                </select>
              </div>
            </div>

            <div>
              <label className="text-[10px] font-semibold text-[var(--text-2)] uppercase tracking-wider">Anchor Cue (Implementation Intention)</label>
              <input
                type="text"
                placeholder="e.g. Right after pouring morning tea"
                value={newSkill.anchor}
                onChange={e => setNewSkill({ ...newSkill, anchor: e.target.value })}
                className="w-full min-h-[44px] mt-1 p-2.5 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)]"
              />
            </div>

            <div className="flex gap-2 justify-end mt-2">
              <button
                type="button"
                onClick={() => setIsAddOpen(false)}
                className="min-h-[44px] px-4 py-2 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs font-medium text-[var(--text-2)] hover:text-[var(--text)]"
              >
                Cancel
              </button>
              <button
                type="submit"
                className="min-h-[44px] px-5 py-2 rounded-lg bg-[var(--primary)] text-[var(--on-primary)] text-xs font-semibold hover:opacity-90"
              >
                Create Skill
              </button>
            </div>
          </form>
        </div>
      )}
    </div>
  );
};
