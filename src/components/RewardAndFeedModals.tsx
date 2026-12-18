import React, { useState } from 'react';
import {
  Activity,
  Award,
  Plus,
  RotateCcw,
  Shield,
  Trash2,
  X,
} from 'lucide-react';
import { computeDailyPaceStatus } from '../engines/gamificationEngine';
import { todayStr } from '../engines/scienceAndSky';
import { parseSafeNumberInput } from '../engines/stateSanitizer';
import { useAppStore } from '../store/AppStore';
import type { RewardStoreItem } from '../types';
import { useDialogEscape } from './useDialogA11y';

export const RewardStoreModal: React.FC<{
  open: boolean;
  onClose: () => void;
}> = ({ open, onClose }) => {
  const {
    state,
    redeemReward,
    addCustomReward,
    deleteCustomReward,
    activateRestDayShield,
    claimQuest,
    createContract,
    setDailyPaceCaps,
  } = useAppStore();

  const [tab, setTab] = useState<'shop' | 'quests' | 'contracts'>('shop');
  const [newTitle, setNewTitle] = useState('');
  const [newCost, setNewCost] = useState(35);
  const [newCat, setNewCat] = useState<RewardStoreItem['category']>('treat');
  const [contractHabitId, setContractHabitId] = useState(
    () => state.nodes.find((n) => n.nature === 'habit' && !n.archived)?.id ?? ''
  );
  const [contractStake, setContractStake] = useState(25);
  const [contractDays, setContractDays] = useState(7);

  useDialogEscape(open, onClose);
  if (!open) return null;

  const today = todayStr();
  const pace = computeDailyPaceStatus(state, today);
  const pacePct = Math.min(100, Math.round((pace.awardedXpToday / Math.max(1, pace.hardCap)) * 100));
  const activeHabits = state.nodes.filter((n) => n.nature === 'habit' && !n.archived);
  const effectiveContractHabitId =
    activeHabits.some((h) => h.id === contractHabitId) ? contractHabitId : activeHabits[0]?.id ?? '';

  return (
    <div
      role="dialog"
      aria-modal="true"
      aria-label="Reward Store and Weekly Commitments"
      onClick={(e) => {
        if (e.target === e.currentTarget) onClose();
      }}
      className="fixed inset-0 z-50 flex items-center justify-center bg-black/60 p-4"
    >
      <div className="cairn-card max-h-[88vh] w-full max-w-[680px] space-y-4 overflow-y-auto bg-[var(--surface-raised)]">
        {/* Header */}
        <div className="flex items-start justify-between gap-3 border-b border-[var(--line)] pb-3">
          <div>
            <h3 className="font-display text-lg font-bold text-[var(--text)]">
              Reward Store & Weekly Commitments
            </h3>
            <p className="font-mono-num text-xs text-[var(--text-2)]">
              {state.coins} Coins · {state.restDayShields}{' '}
              {state.restDayShields === 1 ? 'Rest-Day Shield' : 'Rest-Day Shields'} · {pace.tierLabel} ({pace.multiplierPercent}% rate)
            </p>
          </div>
          <button
            type="button"
            onClick={onClose}
            aria-label="Close reward store"
            className="flex h-10 w-10 items-center justify-center rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)]"
          >
            <X className="h-4 w-4" />
          </button>
        </div>

        {/* Daily XP Pace Limiter Bar */}
        <div className="cairn-sunken space-y-2 p-3">
          <div className="flex flex-wrap items-center justify-between gap-2 text-xs">
            <span className="font-semibold text-[var(--text)]">
              Daily Pace Guardrail · {pace.tierLabel}
            </span>
            <span className="font-mono-num text-[var(--ember-text)]">
              {pace.awardedXpToday}/{pace.hardCap} XP today · {pace.coinsToday}/{pace.coinCap} coins
            </span>
          </div>
          <div className="h-2 overflow-hidden rounded-full bg-[var(--surface)]">
            <div className="h-full bg-[var(--ember)]" style={{ width: `${pacePct}%` }} />
          </div>
          <div className="flex flex-wrap items-center justify-between gap-2 text-[11px] text-[var(--text-2)]">
            <span>Soft taper starts at {pace.softCap} XP to protect sustainable pacing.</span>
            <div className="flex items-center gap-1.5">
              <button
                type="button"
                onClick={() => setDailyPaceCaps(150, 300)}
                className="rounded border border-[var(--line)] bg-[var(--surface)] px-2 py-0.5 font-mono-num"
              >
                Calm 150/300
              </button>
              <button
                type="button"
                onClick={() => setDailyPaceCaps(220, 420)}
                className="rounded border border-[var(--line)] bg-[var(--surface)] px-2 py-0.5 font-mono-num"
              >
                Deep 220/420
              </button>
            </div>
          </div>
        </div>

        {/* Section Tabs */}
        <div className="grid grid-cols-3 gap-1 rounded-[var(--radius-ctrl)] bg-[var(--surface-sunken)] p-1">
          {[
            { id: 'shop' as const, label: `Rewards (${state.rewardCatalog.length})` },
            { id: 'quests' as const, label: `Weekly Quests (${state.weeklyQuests.length})` },
            { id: 'contracts' as const, label: `Contracts (${state.habitContracts.length})` },
          ].map((t) => (
            <button
              key={t.id}
              type="button"
              onClick={() => setTab(t.id)}
              className={`min-h-[38px] rounded-[calc(var(--radius-ctrl)-3px)] text-xs font-semibold ${
                tab === t.id ? 'bg-[var(--primary)] text-[var(--on-primary)]' : 'text-[var(--text-2)]'
              }`}
            >
              {t.label}
            </button>
          ))}
        </div>

        {/* TAB 1: REWARD STORE */}
        {tab === 'shop' && (
          <div className="space-y-3">
            <div className="flex items-center justify-between rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface)] px-3 py-2 text-xs">
              <div className="flex items-center gap-2">
                <Shield className="h-4 w-4 text-[var(--ok)]" />
                <span>
                  Rest-Day Shields: <strong className="font-mono-num">{state.restDayShields}</strong> held
                </span>
              </div>
              <button
                type="button"
                onClick={() => activateRestDayShield()}
                className="rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface-sunken)] px-2.5 py-1 text-xs font-semibold"
              >
                Use Shield Today
              </button>
            </div>

            <div className="grid grid-cols-1 gap-2 sm:grid-cols-2">
              {state.rewardCatalog.map((item) => {
                const canAfford = state.coins >= item.costCoins;
                return (
                  <div key={item.id} className="cairn-sunken flex flex-col justify-between gap-2.5 p-3">
                    <div className="flex items-start justify-between gap-2">
                      <div>
                        <p className="text-xs font-semibold text-[var(--text)]">{item.title}</p>
                        <p className="text-[11px] text-[var(--text-2)]">{item.description}</p>
                        <p className="mt-1 font-mono-num text-[11px] text-[var(--ember-text)]">
                          {item.costCoins} coins · {item.cooldownHours}h cooldown
                        </p>
                      </div>
                      {item.category === 'custom' && (
                        <button
                          type="button"
                          onClick={() => deleteCustomReward(item.id)}
                          aria-label={`Delete ${item.title}`}
                          className="text-[var(--text-3)] hover:text-[var(--danger)]"
                        >
                          <Trash2 className="h-3.5 w-3.5" />
                        </button>
                      )}
                    </div>
                    <button
                      type="button"
                      onClick={() => redeemReward(item.id)}
                      className={`min-h-[36px] w-full rounded-[var(--radius-ctrl)] text-xs font-semibold ${
                        canAfford
                          ? 'bg-[var(--ember)] text-[var(--on-ember)]'
                          : 'border border-[var(--line)] bg-[var(--surface)] text-[var(--text-3)]'
                      }`}
                    >
                      {canAfford ? `Redeem (${item.costCoins})` : `Need ${item.costCoins - state.coins} more`}
                    </button>
                  </div>
                );
              })}
            </div>

            {/* Add Custom Guilt-Free Reward */}
            <div className="cairn-sunken space-y-2 p-3">
              <p className="text-xs font-semibold text-[var(--text)]">Add Personal Reward</p>
              <div className="grid grid-cols-1 gap-2 sm:grid-cols-4">
                <input
                  type="text"
                  value={newTitle}
                  onChange={(e) => setNewTitle(e.target.value)}
                  placeholder="Reward name..."
                  className="sm:col-span-2 min-h-[36px] rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface)] px-2.5 text-xs"
                />
                <input
                  type="number"
                  min={5}
                  value={newCost}
                  onChange={(e) => setNewCost(parseSafeNumberInput(e.target.value, 5, 5, 100_000))}
                  aria-label="Coin cost"
                  className="min-h-[36px] rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface)] px-2 font-mono-num text-xs"
                />
                <select
                  value={newCat}
                  onChange={(e) => setNewCat(e.target.value as RewardStoreItem['category'])}
                  className="min-h-[36px] rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface)] px-2 text-xs"
                >
                  <option value="treat">Treat</option>
                  <option value="leisure">Leisure</option>
                  <option value="milestone">Milestone</option>
                </select>
              </div>
              <button
                type="button"
                onClick={() => {
                  addCustomReward(newTitle, 'Personal guilt-free break', newCost, newCat, 12);
                  setNewTitle('');
                }}
                className="flex min-h-[36px] w-full items-center justify-center gap-1 rounded-[var(--radius-ctrl)] bg-[var(--primary)] text-xs font-semibold text-[var(--on-primary)]"
              >
                <Plus className="h-3.5 w-3.5" /> Add Reward
              </button>
            </div>
          </div>
        )}

        {/* TAB 2: WEEKLY QUESTS */}
        {tab === 'quests' && (
          <div className="space-y-2.5">
            {state.weeklyQuests.map((q) => {
              const pct = Math.min(100, Math.round((q.currentProgress / Math.max(1, q.targetCount)) * 100));
              return (
                <div key={q.id} className="cairn-sunken space-y-2 p-3">
                  <div className="flex items-start justify-between gap-2">
                    <div>
                      <p className="text-xs font-semibold text-[var(--text)]">{q.title}</p>
                      <p className="text-[11px] text-[var(--text-2)]">{q.description}</p>
                    </div>
                    <span className="font-mono-num text-xs font-bold text-[var(--ember-text)]">
                      {q.currentProgress}/{q.targetCount}
                    </span>
                  </div>
                  <div className="h-1.5 overflow-hidden rounded-full bg-[var(--surface)]">
                    <div className="h-full bg-[var(--ok)]" style={{ width: `${pct}%` }} />
                  </div>
                  <div className="flex items-center justify-between text-[11px]">
                    <span className="font-mono-num text-[var(--text-2)]">
                      Reward: +{q.rewardXp} XP · +{q.rewardCoins} coins
                    </span>
                    <button
                      type="button"
                      disabled={!q.isCompleted || q.isClaimed}
                      onClick={() => claimQuest(q.id)}
                      className={`rounded-[var(--radius-ctrl)] px-3 py-1.5 text-xs font-semibold ${
                        q.isClaimed
                          ? 'bg-[var(--surface)] text-[var(--text-3)]'
                          : q.isCompleted
                          ? 'bg-[var(--ember)] text-[var(--on-ember)]'
                          : 'bg-[var(--surface)] text-[var(--text-3)]'
                      }`}
                    >
                      {q.isClaimed ? 'Claimed' : q.isCompleted ? 'Claim Bonus' : 'In Progress'}
                    </button>
                  </div>
                </div>
              );
            })}
          </div>
        )}

        {/* TAB 3: HABIT CONTRACTS */}
        {tab === 'contracts' && (
          <div className="space-y-3">
            {state.habitContracts.map((c) => {
              const covered = new Set([...c.completedDates, ...c.protectedDates]).size;
              return (
                <div key={c.id} className="cairn-sunken space-y-1.5 p-3">
                  <div className="flex items-center justify-between text-xs">
                    <span className="font-semibold text-[var(--text)]">{c.targetHabitName}</span>
                    <span className="font-mono-num font-bold text-[var(--ember-text)]">
                      {c.status.toUpperCase()} · {covered}/{c.targetDays}d
                    </span>
                  </div>
                  <p className="font-mono-num text-[11px] text-[var(--text-2)]">
                    Staked {c.stakedCoins} coins → {Math.round(c.stakedCoins * c.multiplierReward)} coins on completion
                  </p>
                </div>
              );
            })}

            <div className="cairn-sunken space-y-2 p-3">
              <p className="text-xs font-semibold text-[var(--text)]">Create Commitment Contract (2x Coins)</p>
              <div className="grid grid-cols-1 gap-2 sm:grid-cols-3">
                <select
                  value={effectiveContractHabitId}
                  onChange={(e) => setContractHabitId(e.target.value)}
                  className="min-h-[36px] rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface)] px-2 text-xs"
                >
                  {activeHabits.map((h) => (
                    <option key={h.id} value={h.id}>
                      {h.e} {h.n}
                    </option>
                  ))}
                </select>
                <input
                  type="number"
                  min={5}
                  value={contractStake}
                  onChange={(e) => setContractStake(parseSafeNumberInput(e.target.value, 5, 5, 100_000))}
                  aria-label="Stake coins"
                  className="min-h-[36px] rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface)] px-2 font-mono-num text-xs"
                />
                <input
                  type="number"
                  min={3}
                  max={30}
                  value={contractDays}
                  onChange={(e) => setContractDays(parseSafeNumberInput(e.target.value, 3, 3, 30))}
                  aria-label="Target days"
                  className="min-h-[36px] rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface)] px-2 font-mono-num text-xs"
                />
              </div>
              <button
                type="button"
                disabled={!effectiveContractHabitId}
                onClick={() => effectiveContractHabitId && createContract(effectiveContractHabitId, contractStake, contractDays)}
                className="flex min-h-[38px] w-full items-center justify-center gap-1.5 rounded-[var(--radius-ctrl)] bg-[var(--primary)] text-xs font-semibold text-[var(--on-primary)]"
              >
                <Award className="h-3.5 w-3.5" /> Stake {contractStake} Coins on {contractDays} Days
              </button>
            </div>
          </div>
        )}
      </div>
    </div>
  );
};

export const EcosystemFeedModal: React.FC<{
  open: boolean;
  onClose: () => void;
}> = ({ open, onClose }) => {
  const { state, canUndoEcosystem, undoEcosystemSnapshot } = useAppStore();
  useDialogEscape(open, onClose);
  if (!open) return null;

  return (
    <div
      role="dialog"
      aria-modal="true"
      aria-label="Ecosystem Ripple Log"
      onClick={(e) => {
        if (e.target === e.currentTarget) onClose();
      }}
      className="fixed inset-0 z-50 flex items-center justify-center bg-black/60 p-4"
    >
      <div className="cairn-card max-h-[85vh] w-full max-w-[520px] space-y-3 overflow-y-auto bg-[var(--surface-raised)]">
        <div className="flex items-center justify-between border-b border-[var(--line)] pb-2.5">
          <div className="flex items-center gap-2">
            <Activity className="h-4 w-4 text-[var(--ember-text)]" />
            <div>
              <h3 className="font-display text-base font-bold">Ecosystem Ripple Log</h3>
              <p className="text-[11px] text-[var(--text-2)]">Cross-hub cascades & quick state restore</p>
            </div>
          </div>
          <div className="flex items-center gap-1.5">
            {canUndoEcosystem && (
              <button
                type="button"
                onClick={undoEcosystemSnapshot}
                className="flex min-h-[34px] items-center gap-1 rounded-[var(--radius-ctrl)] border border-[var(--ember)] bg-[var(--ember-soft)] px-2.5 text-xs font-semibold text-[var(--ember-text)]"
              >
                <RotateCcw className="h-3.5 w-3.5" /> Undo Last
              </button>
            )}
            <button
              type="button"
              onClick={onClose}
              aria-label="Close ecosystem feed"
              className="flex h-9 w-9 items-center justify-center rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)]"
            >
              <X className="h-4 w-4" />
            </button>
          </div>
        </div>

        {state.ecosystemFeed.length === 0 ? (
          <p className="py-8 text-center text-xs text-[var(--text-2)]">
            Complete a habit, focus block, or training session to trace how hubs reinforce each other.
          </p>
        ) : (
          <div className="space-y-2">
            {state.ecosystemFeed.slice(0, 20).map((ev) => (
              <div key={ev.id} className="cairn-sunken space-y-1 p-3 text-xs">
                <div className="flex items-center justify-between gap-2">
                  <span className="font-semibold text-[var(--text)]">
                    {ev.sourceHub} · {ev.actionTitle}
                  </span>
                  <span className="font-mono-num text-[11px] text-[var(--ember-text)]">
                    +{ev.xpDelta} XP · +{ev.coinsDelta} coins
                  </span>
                </div>
                <p className="text-[11px] text-[var(--text-2)]">{ev.summary}</p>
                <p className="text-[11px] text-[var(--text-3)]">
                  Updated: {ev.affectedHubs.join(' · ')}
                </p>
              </div>
            ))}
          </div>
        )}
      </div>
    </div>
  );
};
