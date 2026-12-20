import type {
  AppState,
  DailyXpPaceDay,
  HabitContract,
  RewardRedemptionEntry,
  RewardStoreItem,
  WeeklyQuestItem,
} from '../types';
import { addDays, daysBetween, todayStr } from './scienceAndSky';

export interface DailyPaceStatus {
  dateStr: string;
  rawXpToday: number;
  awardedXpToday: number;
  softCap: number;
  hardCap: number;
  multiplierPercent: number;
  coinsToday: number;
  coinCap: number;
  tierLabel: 'Calm Pace' | 'Gentle Taper' | 'Deep Rest Wind-Down' | 'Daily Cap Reached';
  isCapReached: boolean;
}

export const DEFAULT_DAILY_COIN_HARD_CAP = 30;

export function computeDailyPaceStatus(
  state: AppState,
  today = todayStr()
): DailyPaceStatus {
  const rawSoft = Number.isFinite(state.dailyXpSoftCap) ? state.dailyXpSoftCap : 150;
  const rawHard = Number.isFinite(state.dailyXpHardCap) ? state.dailyXpHardCap : 300;
  const softCap = Math.max(60, Math.min(600, rawSoft || 150));
  const hardCap = Math.max(softCap + 50, Math.min(1200, rawHard || 300));
  const ledger: DailyXpPaceDay = state.xpLimiterLedger?.[today] ?? {
    dateStr: today,
    rawXpEarned: 0,
    awardedXp: 0,
    coinsEarned: 0,
    actionCounts: {},
  };
  const awarded = Math.max(0, Number.isFinite(ledger.awardedXp) ? ledger.awardedXp : 0);
  const rawToday = Math.max(0, Number.isFinite(ledger.rawXpEarned) ? ledger.rawXpEarned : 0);
  const coinsToday = Math.max(0, Number.isFinite(ledger.coinsEarned) ? ledger.coinsEarned : 0);
  const taperStart = softCap + Math.round((hardCap - softCap) * 0.6);

  let multiplierPercent = 100;
  let tierLabel: DailyPaceStatus['tierLabel'] = 'Calm Pace';
  if (awarded >= hardCap) {
    multiplierPercent = 0;
    tierLabel = 'Daily Cap Reached';
  } else if (awarded >= taperStart) {
    multiplierPercent = 25;
    tierLabel = 'Deep Rest Wind-Down';
  } else if (awarded >= softCap) {
    multiplierPercent = 50;
    tierLabel = 'Gentle Taper';
  }

  return {
    dateStr: today,
    rawXpToday: rawToday,
    awardedXpToday: awarded,
    softCap,
    hardCap,
    multiplierPercent,
    coinsToday,
    coinCap: DEFAULT_DAILY_COIN_HARD_CAP,
    tierLabel,
    isCapReached: awarded >= hardCap,
  };
}

export function applyPacedReward(
  state: AppState,
  opts: {
    actionKey: string;
    rawXp: number;
    rawCoins: number;
    entityId: string;
    today?: string;
    nowMs?: number;
    isMilestoneExempt?: boolean;
  }
): { nextState: AppState; awardedXp: number; awardedCoins: number; paceLabel: string } {
  const today = opts.today ?? todayStr();
  const nowMs = opts.nowMs ?? Date.now();
  const pace = computeDailyPaceStatus(state, today);

  const dayLedger: DailyXpPaceDay = state.xpLimiterLedger?.[today] ?? {
    dateStr: today,
    rawXpEarned: 0,
    awardedXp: 0,
    coinsEarned: 0,
    actionCounts: {},
  };
  const safeRawXp = Number.isFinite(opts.rawXp) ? Math.max(0, opts.rawXp) : 0;
  const safeRawCoins = Number.isFinite(opts.rawCoins) ? Math.max(0, opts.rawCoins) : 0;
  const currentRaw = Number.isFinite(dayLedger.rawXpEarned) ? Math.max(0, dayLedger.rawXpEarned) : 0;
  const currentAwarded = Number.isFinite(dayLedger.awardedXp) ? Math.max(0, dayLedger.awardedXp) : 0;
  const currentCoins = Number.isFinite(dayLedger.coinsEarned) ? Math.max(0, dayLedger.coinsEarned) : 0;
  const stateCoins = Number.isFinite(state.coins) ? Math.max(0, state.coins) : 0;

  let awardedXp: number;
  let awardedCoins: number;
  if (opts.isMilestoneExempt) {
    awardedXp = Math.round(safeRawXp);
    awardedCoins = Math.round(safeRawCoins);
  } else {
    const remainingXpBudget = Math.max(0, pace.hardCap - pace.awardedXpToday);
    const scaledXp = Math.round((safeRawXp * pace.multiplierPercent) / 100);
    awardedXp = Math.min(remainingXpBudget, scaledXp);
    const remainingCoinBudget = Math.max(0, pace.coinCap - pace.coinsToday);
    const scaledCoins =
      pace.multiplierPercent === 0
        ? 0
        : Math.max(safeRawCoins > 0 ? 1 : 0, Math.round((safeRawCoins * pace.multiplierPercent) / 100));
    awardedCoins = Math.min(remainingCoinBudget, scaledCoins);
  }

  const prevActionCount = Number.isFinite(dayLedger.actionCounts?.[opts.actionKey])
    ? dayLedger.actionCounts[opts.actionKey]
    : 0;
  const nextLedgerDay: DailyXpPaceDay = {
    dateStr: today,
    rawXpEarned: currentRaw + safeRawXp,
    awardedXp: currentAwarded + awardedXp,
    coinsEarned: currentCoins + awardedCoins,
    actionCounts: {
      ...(dayLedger.actionCounts ?? {}),
      [opts.actionKey]: prevActionCount + 1,
    },
  };

  const nextEv =
    awardedXp > 0
      ? [...state.ev, { t: nowMs, d: today, n: opts.entityId, c: 1, x: awardedXp }]
      : state.ev;

  return {
    nextState: {
      ...state,
      coins: stateCoins + awardedCoins,
      ev: nextEv,
      xpLimiterLedger: {
        ...(state.xpLimiterLedger ?? {}),
        [today]: nextLedgerDay,
      },
    },
    awardedXp,
    awardedCoins,
    paceLabel: pace.tierLabel,
  };
}

export function redeemRewardStoreItem(
  state: AppState,
  rewardId: string,
  today = todayStr(),
  nowMs = Date.now()
): { nextState: AppState; success: boolean; message: string } {
  const item = state.rewardCatalog.find((r) => r.id === rewardId);
  if (!item) return { nextState: state, success: false, message: 'Reward not found.' };
  if (state.coins < item.costCoins) {
    return {
      nextState: state,
      success: false,
      message: `Need ${item.costCoins - state.coins} more coins to redeem '${item.title}'.`,
    };
  }
  if (item.lastRedeemedAt && item.cooldownHours > 0) {
    const hoursSince = (nowMs - item.lastRedeemedAt) / 3_600_000;
    if (hoursSince < item.cooldownHours) {
      const waitHrs = Math.ceil(item.cooldownHours - hoursSince);
      return {
        nextState: state,
        success: false,
        message: `On gentle cooldown — available again in ${waitHrs}h.`,
      };
    }
  }

  const entry: RewardRedemptionEntry = {
    id: `red_${nowMs}`,
    rewardId: item.id,
    rewardTitle: item.title,
    costCoins: item.costCoins,
    date: today,
    timestamp: nowMs,
  };

  const nextShields = item.isShield ? state.restDayShields + 1 : state.restDayShields;
  const nextCatalog: RewardStoreItem[] = state.rewardCatalog.map((r) =>
    r.id === rewardId ? { ...r, lastRedeemedAt: nowMs } : r
  );

  return {
    nextState: {
      ...state,
      coins: Math.max(0, state.coins - item.costCoins),
      restDayShields: nextShields,
      rewardCatalog: nextCatalog,
      rewardHistory: [entry, ...state.rewardHistory].slice(0, 60),
    },
    success: true,
    message: item.isShield
      ? `Equipped Rest-Day Shield (you now hold ${nextShields})`
      : `Redeemed '${item.title}' (-${item.costCoins} coins)`,
  };
}

export function useRestDayShield(
  state: AppState,
  today = todayStr()
): { nextState: AppState; success: boolean; message: string } {
  if (state.restDayShields <= 0) {
    return { nextState: state, success: false, message: 'No Rest-Day Shields in vault — earn one in the Reward Shop.' };
  }
  const updatedContracts: HabitContract[] = state.habitContracts.map((c) => {
    if (c.status !== 'active' || c.protectedDates.includes(today)) return c;
    return {
      ...c,
      protectedDates: [...c.protectedDates, today],
    };
  });

  return {
    nextState: {
      ...state,
      restDayShields: state.restDayShields - 1,
      habitContracts: updatedContracts,
    },
    success: true,
    message: 'Applied Rest-Day Shield — streaks & active contracts stay protected today.',
  };
}

export function advanceWeeklyQuests(
  quests: WeeklyQuestItem[],
  category: WeeklyQuestItem['category'],
  delta = 1
): WeeklyQuestItem[] {
  const safeDelta = Number.isFinite(delta) ? Math.max(0, Math.round(delta)) : 0;
  if (safeDelta === 0) return quests;
  return quests.map((q) => {
    if (q.category !== category || q.isClaimed) return q;
    const baseProg = Number.isFinite(q.currentProgress) ? Math.max(0, q.currentProgress) : 0;
    const nextProg = Math.min(q.targetCount, baseProg + safeDelta);
    return {
      ...q,
      currentProgress: nextProg,
      isCompleted: nextProg >= q.targetCount,
    };
  });
}

export function claimWeeklyQuest(
  state: AppState,
  questId: string,
  today = todayStr(),
  nowMs = Date.now()
): { nextState: AppState; success: boolean; message: string } {
  const quest = state.weeklyQuests.find((q) => q.id === questId);
  if (!quest || !quest.isCompleted || quest.isClaimed) {
    return { nextState: state, success: false, message: 'Quest not ready to claim yet.' };
  }
  const rewarded = applyPacedReward(state, {
    actionKey: 'weekly_quest_claim',
    rawXp: quest.rewardXp,
    rawCoins: quest.rewardCoins,
    entityId: quest.id,
    today,
    nowMs,
    isMilestoneExempt: true,
  });
  return {
    nextState: {
      ...rewarded.nextState,
      weeklyQuests: rewarded.nextState.weeklyQuests.map((q) =>
        q.id === questId ? { ...q, isClaimed: true } : q
      ),
    },
    success: true,
    message: `Claimed '${quest.title}' (+${rewarded.awardedXp} XP · +${rewarded.awardedCoins} coins)`,
  };
}

export function evaluateHabitContractsForHabit(
  state: AppState,
  habitId: string,
  today = todayStr(),
  nowMs = Date.now()
): { nextState: AppState; payoutMessages: string[] } {
  let coinsBonus = 0;
  let xpBonus = 0;
  const payoutMessages: string[] = [];

  const nextContracts: HabitContract[] = state.habitContracts.map((c) => {
    if (c.status !== 'active' || c.targetHabitId !== habitId) return c;
    const nextCompletedDates = c.completedDates.includes(today)
      ? c.completedDates
      : [...c.completedDates, today];
    const totalDaysCovered = new Set([...nextCompletedDates, ...c.protectedDates]).size;
    if (totalDaysCovered >= c.targetDays) {
      const payout = Math.round(c.stakedCoins * c.multiplierReward);
      coinsBonus += payout;
      xpBonus += 30;
      payoutMessages.push(`Habit Contract won for '${c.targetHabitName}' (+${payout} coins!)`);
      return { ...c, completedDates: nextCompletedDates, status: 'won' };
    }
    return { ...c, completedDates: nextCompletedDates };
  });

  if (coinsBonus === 0 && xpBonus === 0) {
    return { nextState: { ...state, habitContracts: nextContracts }, payoutMessages };
  }

  return {
    nextState: {
      ...state,
      coins: state.coins + coinsBonus,
      ev: [...state.ev, { t: nowMs, d: today, n: `contract_win_${habitId}`, c: 1, x: xpBonus }],
      habitContracts: nextContracts,
    },
    payoutMessages,
  };
}

let contractIdSeq = 0;

export function createHabitContract(
  state: AppState,
  habitId: string,
  habitName: string,
  stakedCoins: number,
  targetDays: number,
  today = todayStr()
): { nextState: AppState; success: boolean; message: string } {
  const cleanHabitId = habitId.trim();
  if (!cleanHabitId) {
    return { nextState: state, success: false, message: 'Select an active habit before staking a commitment.' };
  }
  const safeStakeInput = Number.isFinite(stakedCoins) ? stakedCoins : 25;
  const safeDaysInput = Number.isFinite(targetDays) ? targetDays : 7;
  const stateCoins = Number.isFinite(state.coins) ? Math.max(0, state.coins) : 0;
  const stake = Math.max(5, Math.min(200, Math.round(safeStakeInput)));
  if (stateCoins < stake) {
    return { nextState: state, success: false, message: `Need ${stake} coins to stake this contract.` };
  }
  const days = Math.max(3, Math.min(30, Math.round(safeDaysInput)));
  const contract: HabitContract = {
    id: `ctr_${Date.now()}_${++contractIdSeq}`,
    targetHabitId: cleanHabitId,
    targetHabitName: habitName.trim() || 'Habit',
    stakedCoins: stake,
    startDate: today,
    targetDays: days,
    status: 'active',
    multiplierReward: 2.0,
    completedDates: [],
    protectedDates: [],
  };
  return {
    nextState: {
      ...state,
      coins: stateCoins - stake,
      habitContracts: [contract, ...state.habitContracts],
    },
    success: true,
    message: `Staked ${stake} coins on ${days}-day commitment for '${contract.targetHabitName}'`,
  };
}

export function getWeeklyFocusedVirtueKey(today = todayStr()): { index: number; virtueKey: string } {
  const keys = [
    'temperance',
    'silence',
    'order',
    'resolution',
    'frugality',
    'industry',
    'sincerity',
    'justice',
    'moderation',
    'cleanliness',
    'tranquility',
    'chastity',
    'humility',
  ];
  const yearStart = `${today.slice(0, 4)}-01-01`;
  const daysIntoYear = Math.max(0, daysBetween(yearStart, today));
  const weekIdx = Math.floor(daysIntoYear / 7) % 13;
  return { index: weekIdx, virtueKey: keys[weekIdx] };
}

export function nextMondayOfWeek(today = todayStr()): string {
  const [y, m, d] = today.split('-').map(Number);
  const dt = new Date(y, (m || 1) - 1, d || 1);
  const dow = (dt.getDay() + 6) % 7;
  return addDays(today, -dow);
}

export function applyVideoWatchProgress(
  state: AppState,
  opts: {
    videoId: string;
    watchedSeconds: number;
    today?: string;
    nowMs?: number;
  }
): {
  nextState: AppState;
  changed: boolean;
  forwardProgress: boolean;
  awardedXp: number;
  awardedCoins: number;
} {
  if (!Number.isFinite(opts.watchedSeconds) || opts.watchedSeconds < 0) {
    return { nextState: state, changed: false, forwardProgress: false, awardedXp: 0, awardedCoins: 0 };
  }
  const target = state.videoResources.find((v) => v.id === opts.videoId);
  if (!target) {
    return { nextState: state, changed: false, forwardProgress: false, awardedXp: 0, awardedCoins: 0 };
  }
  const clamped = Math.max(0, Math.min(target.durationSeconds, opts.watchedSeconds));
  const nextCompleted = target.completed || clamped >= target.durationSeconds * 0.95;
  const forwardProgress = clamped > target.watchedSeconds;
  const changed = clamped !== target.watchedSeconds || nextCompleted !== target.completed;

  const updatedVideos = state.videoResources.map((v) =>
    v.id === opts.videoId ? { ...v, watchedSeconds: clamped, completed: nextCompleted } : v
  );
  const baseState: AppState = changed ? { ...state, videoResources: updatedVideos } : state;

  if (!forwardProgress) {
    return { nextState: baseState, changed, forwardProgress: false, awardedXp: 0, awardedCoins: 0 };
  }

  const today = opts.today ?? todayStr();
  const nowMs = opts.nowMs ?? Date.now();
  const rewarded = applyPacedReward(baseState, {
    actionKey: 'video_progress',
    rawXp: 10,
    rawCoins: 1,
    entityId: opts.videoId,
    today,
    nowMs,
  });

  return {
    nextState: rewarded.nextState,
    changed: true,
    forwardProgress: true,
    awardedXp: rewarded.awardedXp,
    awardedCoins: rewarded.awardedCoins,
  };
}

