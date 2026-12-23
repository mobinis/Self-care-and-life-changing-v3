import type { AppState, LayoutDensityId, ThemePresetId } from '../types';
import {
  repairMoneyReferentialIntegrity,
  sanitizeMoneyPillarState,
} from './moneyPillarEngine';
import { sanitizeWholeLifeProgressState } from './wholeLifeEngine';
import { sanitizeClxLibraryState } from './clxLearningEngine';
import { sanitizeCxextPlatformState } from './cxextPlatformEngine';
import { sanitizeCuratedLibraryState } from './curatedResourceEngine';

const DANGEROUS_KEYS = new Set(['__proto__', 'constructor', 'prototype']);
const MAX_JSON_BYTES = 5 * 1024 * 1024;
const MAX_DEPTH = 24;

const VALID_THEME_PRESETS = new Set<ThemePresetId>([
  'ink_ember_default',
  'editorial_paper',
  'nordic_slate',
  'solaris_warmth',
  'compact_grid',
]);

const VALID_DENSITIES = new Set<LayoutDensityId>(['compact', 'comfortable', 'spacious']);

/**
 * Safely parses numeric text input without letting NaN or Infinity leak into React state.
 */
export function parseSafeNumberInput(
  rawValue: string | number,
  fallback: number,
  min = Number.NEGATIVE_INFINITY,
  max = Number.POSITIVE_INFINITY
): number {
  if (typeof rawValue === 'string' && rawValue.trim() === '') return fallback;
  const num = typeof rawValue === 'number' ? rawValue : Number(rawValue);
  if (!Number.isFinite(num)) return fallback;
  return Math.max(min, Math.min(max, num));
}

function isPlainRecord(val: unknown): val is Record<string, unknown> {
  return typeof val === 'object' && val !== null && !Array.isArray(val);
}

/**
 * Recursively strips prototype-pollution keys (__proto__, constructor, prototype)
 * and caps object depth to prevent deeply nested JSON DoS.
 */
export function stripDangerousKeys<T>(input: T, depth = 0): T {
  if (depth > MAX_DEPTH || input === null || typeof input !== 'object') {
    return input;
  }
  if (Array.isArray(input)) {
    return input.map((item) => stripDangerousKeys(item, depth + 1)) as unknown as T;
  }
  const clean: Record<string, unknown> = Object.create(null);
  for (const [key, value] of Object.entries(input as Record<string, unknown>)) {
    if (DANGEROUS_KEYS.has(key)) continue;
    clean[key] = stripDangerousKeys(value, depth + 1);
  }
  return Object.assign({}, clean) as T;
}

function pickObjectArray<T>(candidate: unknown, fallback: T[]): T[] {
  if (!Array.isArray(candidate)) return fallback;
  return candidate.filter((item): item is T => isPlainRecord(item));
}

function pickNonEmptyObjectArray<T>(candidate: unknown, fallback: T[]): T[] {
  const clean = pickObjectArray<T>(candidate, fallback);
  return clean.length > 0 ? clean : fallback;
}

function safeFiniteNonNeg(candidate: unknown, fallback: number, max = 1_000_000): number {
  return typeof candidate === 'number' && Number.isFinite(candidate)
    ? Math.max(0, Math.min(max, Math.round(candidate)))
    : fallback;
}

function safeString(candidate: unknown, fallback: string, maxLen = 500): string {
  return typeof candidate === 'string' ? candidate.slice(0, maxLen) : fallback;
}

function safeBool(candidate: unknown, fallback: boolean): boolean {
  return typeof candidate === 'boolean' ? candidate : fallback;
}

function sanitizeXpLedger(
  candidate: unknown,
  fallback: AppState['xpLimiterLedger']
): AppState['xpLimiterLedger'] {
  if (!isPlainRecord(candidate)) return fallback;
  const out: AppState['xpLimiterLedger'] = {};
  for (const [dateKey, rawDay] of Object.entries(candidate)) {
    if (!/^\d{4}-\d{2}-\d{2}$/.test(dateKey) || !isPlainRecord(rawDay)) continue;
    const actionCounts: Record<string, number> = {};
    if (isPlainRecord(rawDay.actionCounts)) {
      for (const [ak, av] of Object.entries(rawDay.actionCounts)) {
        actionCounts[ak] = safeFiniteNonNeg(av, 0, 100_000);
      }
    }
    out[dateKey] = {
      dateStr: safeString(rawDay.dateStr, dateKey, 12),
      rawXpEarned: safeFiniteNonNeg(rawDay.rawXpEarned, 0, 1_000_000),
      awardedXp: safeFiniteNonNeg(rawDay.awardedXp, 0, 1_000_000),
      coinsEarned: safeFiniteNonNeg(rawDay.coinsEarned, 0, 100_000),
      actionCounts,
    };
  }
  return out;
}

function sanitizeDayNotes(candidate: unknown, fallback: Record<string, string>): Record<string, string> {
  if (!isPlainRecord(candidate)) return fallback;
  const out: Record<string, string> = {};
  for (const [k, v] of Object.entries(candidate)) {
    if (/^\d{4}-\d{2}-\d{2}$/.test(k) && typeof v === 'string') {
      out[k] = v.slice(0, 4000);
    }
  }
  return out;
}

function sanitizeMorningRoutine(
  candidate: unknown,
  fallback: AppState['morningRoutine']
): AppState['morningRoutine'] {
  if (!isPlainRecord(candidate)) return fallback;
  const rawSteps = Array.isArray(candidate.steps) ? candidate.steps : [];
  const cleanSteps = rawSteps
    .filter((s): s is Record<string, unknown> => isPlainRecord(s))
    .map((s, idx) => ({
      id: safeString(s.id, `mr_s_${idx}`, 60),
      name: safeString(s.name, 'Routine step', 160),
      durationSeconds: Math.max(15, safeFiniteNonNeg(s.durationSeconds, 120, 7200)),
      linkedHabitId: typeof s.linkedHabitId === 'string' ? s.linkedHabitId.slice(0, 80) : undefined,
    }));
  return {
    id: safeString(candidate.id, fallback.id, 60),
    name: safeString(candidate.name, fallback.name, 120),
    lastCompletedDate:
      typeof candidate.lastCompletedDate === 'string' ? candidate.lastCompletedDate.slice(0, 12) : fallback.lastCompletedDate,
    steps: cleanSteps.length > 0 ? cleanSteps : fallback.steps,
  };
}

function sanitizeActiveTimer(candidate: unknown): AppState['activeTimer'] {
  if (!isPlainRecord(candidate)) return null;
  if (typeof candidate.sessionId !== 'string' || typeof candidate.blockId !== 'string') return null;
  const phase =
    candidate.phase === 'work' || candidate.phase === 'rest' || candidate.phase === 'paused'
      ? candidate.phase
      : 'paused';
  return {
    sessionId: candidate.sessionId.slice(0, 80),
    blockId: candidate.blockId.slice(0, 80),
    title: safeString(candidate.title, 'Focus Block', 160),
    category: safeString(candidate.category, 'deep-work', 60),
    plannedMinutes: Math.max(1, safeFiniteNonNeg(candidate.plannedMinutes, 25, 480)),
    remainingSeconds: safeFiniteNonNeg(candidate.remainingSeconds, 0, 86_400),
    elapsedSeconds: safeFiniteNonNeg(candidate.elapsedSeconds, 0, 86_400),
    phase,
    startedAtMs: safeFiniteNonNeg(candidate.startedAtMs, Date.now(), Number.MAX_SAFE_INTEGER),
    woopObstacle: typeof candidate.woopObstacle === 'string' ? candidate.woopObstacle.slice(0, 300) : undefined,
    woopPlan: typeof candidate.woopPlan === 'string' ? candidate.woopPlan.slice(0, 300) : undefined,
  };
}

/**
 * Validates and merges an untrusted snapshot (localStorage or imported backup JSON)
 * into a seeded AppState with prototype-pollution removal and structural type checks.
 */
export function sanitizeImportedSnapshot(
  rawJson: string,
  seed: AppState
): { ok: true; state: AppState } | { ok: false; error: string } {
  if (typeof rawJson !== 'string' || !rawJson.trim()) {
    return { ok: false, error: 'Backup input is empty.' };
  }
  if (rawJson.length > MAX_JSON_BYTES) {
    return { ok: false, error: 'Backup JSON exceeds maximum safe size (5 MB).' };
  }

  let parsedRaw: unknown;
  try {
    parsedRaw = JSON.parse(rawJson);
  } catch {
    return { ok: false, error: 'Invalid JSON format.' };
  }

  if (!isPlainRecord(parsedRaw)) {
    return { ok: false, error: 'Backup JSON must be an object snapshot.' };
  }

  const parsed = stripDangerousKeys(parsedRaw) as Partial<AppState>;
  if (!Array.isArray(parsed.nodes)) {
    return { ok: false, error: 'Backup JSON must contain a valid Cairn state snapshot.' };
  }

  const nodes = pickObjectArray(parsed.nodes, seed.nodes).filter(
    (n) => typeof n.id === 'string' && typeof n.n === 'string' && typeof n.p === 'string'
  );
  const ev = pickObjectArray(parsed.ev, seed.ev)
    .filter((e) => typeof e.d === 'string' && /^\d{4}-\d{2}-\d{2}$/.test(e.d) && Number.isFinite(e.t))
    .map((e) => ({
      ...e,
      t: safeFiniteNonNeg(e.t, 0, Number.MAX_SAFE_INTEGER),
      d: safeString(e.d, '', 16),
      n: safeString(e.n, '', 80),
      c: safeFiniteNonNeg(e.c, 0, 10_000),
      x: safeFiniteNonNeg(e.x, 0, 100_000),
    }));
  const timeBlocks = pickObjectArray(parsed.timeBlocks, seed.timeBlocks).map((b) => {
    const est = Math.max(5, safeFiniteNonNeg(b.estimatedDurationMinutes, 30, 720));
    return {
      ...b,
      estimatedDurationMinutes: est,
      actualDurationMinutes:
        b.actualDurationMinutes !== undefined
          ? Math.max(1, safeFiniteNonNeg(b.actualDurationMinutes, est, 720))
          : est,
    };
  });
  const measurableTargets = pickObjectArray(parsed.measurableTargets, seed.measurableTargets).map((t) => ({
    ...t,
    currentValue: Number.isFinite(t.currentValue) ? Math.max(0, t.currentValue) : 0,
    targetValue: Number.isFinite(t.targetValue) ? Math.max(1, t.targetValue) : 1,
    milestones: Array.isArray(t.milestones) ? t.milestones.filter((m) => isPlainRecord(m)) : [],
  }));
  const compoundingMetrics = pickObjectArray(parsed.compoundingMetrics, seed.compoundingMetrics).map((m) => ({
    ...m,
    currentValue: Number.isFinite(m.currentValue) ? Math.max(0, m.currentValue) : 0,
    targetValue: Number.isFinite(m.targetValue) ? Math.max(1, m.targetValue) : 1,
    cumulativeHistory: Array.isArray(m.cumulativeHistory)
      ? m.cumulativeHistory.filter((h) => isPlainRecord(h) && Number.isFinite(h.value)).slice(-365)
      : [],
  }));

  const rawTheme: Record<string, unknown> = isPlainRecord(parsed.themePersonalization)
    ? (parsed.themePersonalization as unknown as Record<string, unknown>)
    : {};
  const rawCircadian: Record<string, unknown> = isPlainRecord(parsed.circadianConfig)
    ? (parsed.circadianConfig as unknown as Record<string, unknown>)
    : {};
  const rawQuiet: Record<string, unknown> = isPlainRecord(parsed.quietHours)
    ? (parsed.quietHours as unknown as Record<string, unknown>)
    : {};
  const rawChannels: Record<string, unknown> = isPlainRecord(rawQuiet.channels)
    ? (rawQuiet.channels as Record<string, unknown>)
    : {};

  const presetCandidate = rawTheme.presetId as ThemePresetId;
  const densityCandidate = rawTheme.density as LayoutDensityId;

  const softCap = Math.max(60, Math.min(600, safeFiniteNonNeg(parsed.dailyXpSoftCap, seed.dailyXpSoftCap, 600)));
  const hardCap = Math.max(
    softCap + 50,
    Math.min(1200, safeFiniteNonNeg(parsed.dailyXpHardCap, seed.dailyXpHardCap, 1200))
  );

  const roadmapGoals = pickObjectArray(parsed.roadmapGoals, seed.roadmapGoals).map((g) => ({
    ...g,
    milestones: Array.isArray(g.milestones) ? g.milestones.filter((m) => isPlainRecord(m)) : [],
    ...(Array.isArray(g.notes) ? { notes: g.notes.filter((n) => isPlainRecord(n)) } : {}),
  }));
  const calisthenicsExercises = pickObjectArray(
    parsed.calisthenicsExercises,
    seed.calisthenicsExercises
  ).map((ex) => ({
    ...ex,
    formCues: Array.isArray(ex.formCues)
      ? ex.formCues.filter((c): c is string => typeof c === 'string')
      : [],
  }));
  const workoutTemplates = pickNonEmptyObjectArray(
    parsed.workoutTemplates,
    seed.workoutTemplates
  ).map((t) => ({
    ...t,
    movementPatterns: Array.isArray(t.movementPatterns)
      ? t.movementPatterns.filter((p) => typeof p === 'string')
      : [],
    exercises: Array.isArray(t.exercises) ? t.exercises.filter((e) => isPlainRecord(e)) : [],
  }));
  const workoutSessions = pickObjectArray(parsed.workoutSessions, seed.workoutSessions).map((s) => ({
    ...s,
    exercises: Array.isArray(s.exercises) ? s.exercises.filter((e) => isPlainRecord(e)) : [],
    newPersonalBests: Array.isArray(s.newPersonalBests)
      ? s.newPersonalBests.filter((p): p is string => typeof p === 'string')
      : [],
  }));
  const transformationCycles = pickObjectArray(
    parsed.transformationCycles,
    seed.transformationCycles
  ).map((c) => ({
    ...c,
    domainIds: Array.isArray(c.domainIds)
      ? c.domainIds.filter((d): d is string => typeof d === 'string')
      : [],
  }));
  const bookResources = pickObjectArray(parsed.bookResources, seed.bookResources).map((b) => ({
    ...b,
    chapters: Array.isArray(b.chapters) ? b.chapters.filter((ch) => isPlainRecord(ch)) : [],
    quotes: Array.isArray(b.quotes) ? b.quotes.filter((q): q is string => typeof q === 'string') : [],
  }));
  const explorationItems = pickObjectArray(parsed.explorationItems, seed.explorationItems).map((e) => ({
    ...e,
    researchQuestions: Array.isArray(e.researchQuestions)
      ? e.researchQuestions.filter((q) => isPlainRecord(q))
      : [],
    ...(Array.isArray(e.subtasks) ? { subtasks: e.subtasks.filter((st) => isPlainRecord(st)) } : {}),
  }));

  const sanitized: AppState = {
    ...seed,
    v: safeFiniteNonNeg(parsed.v, seed.v, 1000),
    nodes: nodes.length > 0 ? nodes : seed.nodes,
    ev,
    jr: pickObjectArray(parsed.jr, seed.jr),
    urges: pickObjectArray(parsed.urges, seed.urges),
    roadmapGoals,
    habitStacks: pickObjectArray(parsed.habitStacks, seed.habitStacks),
    screenTimeSessions: pickObjectArray(parsed.screenTimeSessions, seed.screenTimeSessions),
    measurableTargets,
    goodDeeds: pickObjectArray(parsed.goodDeeds, seed.goodDeeds),
    relationshipContacts: pickObjectArray(parsed.relationshipContacts, seed.relationshipContacts),
    futureHorizonPlans: pickObjectArray(parsed.futureHorizonPlans, seed.futureHorizonPlans),
    systems: pickObjectArray(parsed.systems, seed.systems),
    timeBlocks,
    unplannedTimeLogs: pickObjectArray(parsed.unplannedTimeLogs, seed.unplannedTimeLogs),
    learnedItems: pickObjectArray(parsed.learnedItems, seed.learnedItems),
    feynmanAttempts: pickObjectArray(parsed.feynmanAttempts, seed.feynmanAttempts).slice(0, 200),
    calisthenicsExercises,
    workoutTemplates,
    workoutSessions,
    connectedDomains: pickObjectArray(parsed.connectedDomains, seed.connectedDomains),
    transformationCycles,
    antiGoals: pickObjectArray(parsed.antiGoals, seed.antiGoals),
    bookResources,
    videoResources: pickObjectArray(parsed.videoResources, seed.videoResources),
    explorationItems,
    compoundingMetrics,
    virtueRecords: pickObjectArray(parsed.virtueRecords, seed.virtueRecords),
    reminders: pickObjectArray(parsed.reminders, seed.reminders),
    plugins: pickObjectArray(parsed.plugins, seed.plugins),
    rewardCatalog: pickNonEmptyObjectArray(parsed.rewardCatalog, seed.rewardCatalog),
    rewardHistory: pickObjectArray(parsed.rewardHistory, seed.rewardHistory),
    weeklyQuests: pickNonEmptyObjectArray(parsed.weeklyQuests, seed.weeklyQuests),
    habitContracts: pickObjectArray(parsed.habitContracts, seed.habitContracts),
    ecosystemFeed: pickObjectArray(parsed.ecosystemFeed, seed.ecosystemFeed).slice(0, 40),
    xpLimiterLedger: sanitizeXpLedger(parsed.xpLimiterLedger, seed.xpLimiterLedger),
    morningRoutine: sanitizeMorningRoutine(parsed.morningRoutine, seed.morningRoutine),
    circadianConfig: {
      enabled: safeBool(rawCircadian.enabled, seed.circadianConfig.enabled),
      wakeTimeStr: safeString(rawCircadian.wakeTimeStr, seed.circadianConfig.wakeTimeStr, 10),
      bedTimeStr: safeString(rawCircadian.bedTimeStr, seed.circadianConfig.bedTimeStr, 10),
      caffeineCutoffHoursBeforeSleep: safeFiniteNonNeg(
        rawCircadian.caffeineCutoffHoursBeforeSleep,
        seed.circadianConfig.caffeineCutoffHoursBeforeSleep,
        16
      ),
      screenCurfewHoursBeforeSleep: safeFiniteNonNeg(
        rawCircadian.screenCurfewHoursBeforeSleep,
        seed.circadianConfig.screenCurfewHoursBeforeSleep,
        8
      ),
    },
    themePersonalization: {
      presetId: VALID_THEME_PRESETS.has(presetCandidate) ? presetCandidate : seed.themePersonalization.presetId,
      density: VALID_DENSITIES.has(densityCandidate) ? densityCandidate : seed.themePersonalization.density,
      isDarkMode: safeBool(rawTheme.isDarkMode, seed.themePersonalization.isDarkMode),
    },
    quietHours: {
      enabled: safeBool(rawQuiet.enabled, seed.quietHours.enabled),
      startTime: safeString(rawQuiet.startTime, seed.quietHours.startTime, 10),
      endTime: safeString(rawQuiet.endTime, seed.quietHours.endTime, 10),
      channels: {
        routines: safeBool(rawChannels.routines, seed.quietHours.channels.routines),
        targets: safeBool(rawChannels.targets, seed.quietHours.channels.targets),
        relationships: safeBool(rawChannels.relationships, seed.quietHours.channels.relationships),
        screenCurfew: safeBool(rawChannels.screenCurfew, seed.quietHours.channels.screenCurfew),
        caffeineCutoff: safeBool(rawChannels.caffeineCutoff, seed.quietHours.channels.caffeineCutoff),
        learning: safeBool(rawChannels.learning, seed.quietHours.channels.learning),
      },
    },
    dayNotes: sanitizeDayNotes(parsed.dayNotes, seed.dayNotes),
    coins: safeFiniteNonNeg(parsed.coins, seed.coins),
    restDayShields: safeFiniteNonNeg(parsed.restDayShields, seed.restDayShields, 100),
    dailyXpSoftCap: softCap,
    dailyXpHardCap: hardCap,
    profileName: safeString(parsed.profileName, seed.profileName, 80),
    coreStatement: safeString(parsed.coreStatement, seed.coreStatement, 280),
    sprintTitle: safeString(parsed.sprintTitle, seed.sprintTitle, 120),
    lowEnergyMode: safeBool(parsed.lowEnergyMode, seed.lowEnergyMode),
    mvdModeEnabled: safeBool(parsed.mvdModeEnabled, seed.mvdModeEnabled),
    pinLockEnabled: safeBool(parsed.pinLockEnabled, seed.pinLockEnabled),
    lockReviews: safeBool(parsed.lockReviews, seed.lockReviews ?? false),
    activeTimer: sanitizeActiveTimer(parsed.activeTimer),
    ...(isPlainRecord(parsed.moneyPillar)
      ? { moneyPillar: sanitizeMoneyPillarState(parsed.moneyPillar) }
      : seed.moneyPillar
        ? { moneyPillar: sanitizeMoneyPillarState(seed.moneyPillar) }
        : {}),
    ...(isPlainRecord(parsed.wholeLifeProgress)
      ? { wholeLifeProgress: sanitizeWholeLifeProgressState(parsed.wholeLifeProgress) }
      : seed.wholeLifeProgress
        ? { wholeLifeProgress: sanitizeWholeLifeProgressState(seed.wholeLifeProgress) }
        : {}),
    ...(isPlainRecord(parsed.clxLibrary)
      ? { clxLibrary: sanitizeClxLibraryState(parsed.clxLibrary) }
      : seed.clxLibrary
        ? { clxLibrary: sanitizeClxLibraryState(seed.clxLibrary) }
        : {}),
    ...(isPlainRecord(parsed.cxextState)
      ? { cxextState: sanitizeCxextPlatformState(parsed.cxextState) }
      : seed.cxextState
        ? { cxextState: sanitizeCxextPlatformState(seed.cxextState) }
        : {}),
    ...(isPlainRecord(parsed.curatedLibrary)
      ? { curatedLibrary: sanitizeCuratedLibraryState(parsed.curatedLibrary) }
      : seed.curatedLibrary
        ? { curatedLibrary: sanitizeCuratedLibraryState(seed.curatedLibrary) }
        : {}),
  };

  return { ok: true, state: repairMoneyReferentialIntegrity(sanitized) };
}

export interface PersistedLoadResult {
  state: AppState;
  corruptedRawToPreserve: string | null;
  warning: string | null;
}

/**
 * Loads raw persisted workspace JSON without silently discarding unreadable user data.
 * If primary or legacy storage contains unreadable data, returns seed state alongside the
 * raw payload so the caller can preserve it before allowing any future overwrite.
 */
export function loadPersistedSnapshotWithGuard(
  rawPrimary: string | null,
  rawLegacy: string | null,
  seed: AppState
): PersistedLoadResult {
  const candidate = rawPrimary ?? rawLegacy;
  if (!candidate) {
    return { state: seed, corruptedRawToPreserve: null, warning: null };
  }
  const res = sanitizeImportedSnapshot(candidate, seed);
  if (res.ok) {
    return { state: res.state, corruptedRawToPreserve: null, warning: null };
  }
  return {
    state: seed,
    corruptedRawToPreserve: candidate,
    warning: `Saved workspace could not be read (${res.error}). Original data was preserved instead of overwriting it.`,
  };
}

export interface StorageLike {
  getItem(key: string): string | null;
  setItem(key: string, value: string): void;
}

export interface GuardedJsonLoadResult {
  value: unknown;
  corrupt: boolean;
  backupKey: string | null;
}

/**
 * Parses a JSON localStorage entry, strips prototype-polluting keys, and quarantines
 * corrupt payloads under `<key>_corrupt_backup_<ts>` instead of silently overwriting them.
 */
export function readGuardedLocalStorageJson(
  key: string,
  storage: StorageLike | null = typeof window !== 'undefined' ? window.localStorage : null,
  expectPlainObject = false,
  nowMs = Date.now()
): GuardedJsonLoadResult {
  if (!storage) return { value: null, corrupt: false, backupKey: null };
  let raw: string | null = null;
  try {
    raw = storage.getItem(key);
  } catch {
    return { value: null, corrupt: false, backupKey: null };
  }
  if (raw === null || raw.trim() === '') {
    return { value: null, corrupt: false, backupKey: null };
  }
  try {
    const parsed: unknown = JSON.parse(raw);
    if (expectPlainObject && !isPlainRecord(parsed)) {
      throw new Error('Expected JSON object');
    }
    return { value: stripDangerousKeys(parsed), corrupt: false, backupKey: null };
  } catch {
    const backupKey = `${key}_corrupt_backup_${nowMs}`;
    let storedBackup: string | null = null;
    try {
      storage.setItem(backupKey, raw);
      storedBackup = backupKey;
    } catch {
      storedBackup = null;
    }
    return { value: null, corrupt: true, backupKey: storedBackup };
  }
}
