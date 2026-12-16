import type { AppState, LayoutDensityId, ThemePresetId } from '../types';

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

  const nodes = pickObjectArray(parsed.nodes, seed.nodes);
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

  const sanitized: AppState = {
    ...seed,
    v: safeFiniteNonNeg(parsed.v, seed.v, 1000),
    nodes,
    ev: pickObjectArray(parsed.ev, seed.ev),
    jr: pickObjectArray(parsed.jr, seed.jr),
    urges: pickObjectArray(parsed.urges, seed.urges),
    roadmapGoals: pickObjectArray(parsed.roadmapGoals, seed.roadmapGoals),
    habitStacks: pickObjectArray(parsed.habitStacks, seed.habitStacks),
    screenTimeSessions: pickObjectArray(parsed.screenTimeSessions, seed.screenTimeSessions),
    measurableTargets: pickObjectArray(parsed.measurableTargets, seed.measurableTargets),
    goodDeeds: pickObjectArray(parsed.goodDeeds, seed.goodDeeds),
    relationshipContacts: pickObjectArray(parsed.relationshipContacts, seed.relationshipContacts),
    futureHorizonPlans: pickObjectArray(parsed.futureHorizonPlans, seed.futureHorizonPlans),
    systems: pickObjectArray(parsed.systems, seed.systems),
    timeBlocks: pickObjectArray(parsed.timeBlocks, seed.timeBlocks),
    unplannedTimeLogs: pickObjectArray(parsed.unplannedTimeLogs, seed.unplannedTimeLogs),
    learnedItems: pickObjectArray(parsed.learnedItems, seed.learnedItems),
    feynmanAttempts: pickObjectArray(parsed.feynmanAttempts, seed.feynmanAttempts),
    calisthenicsExercises: pickObjectArray(parsed.calisthenicsExercises, seed.calisthenicsExercises),
    workoutTemplates: pickNonEmptyObjectArray(parsed.workoutTemplates, seed.workoutTemplates),
    workoutSessions: pickObjectArray(parsed.workoutSessions, seed.workoutSessions),
    connectedDomains: pickObjectArray(parsed.connectedDomains, seed.connectedDomains),
    transformationCycles: pickObjectArray(parsed.transformationCycles, seed.transformationCycles),
    antiGoals: pickObjectArray(parsed.antiGoals, seed.antiGoals),
    bookResources: pickObjectArray(parsed.bookResources, seed.bookResources),
    videoResources: pickObjectArray(parsed.videoResources, seed.videoResources),
    explorationItems: pickObjectArray(parsed.explorationItems, seed.explorationItems),
    compoundingMetrics: pickObjectArray(parsed.compoundingMetrics, seed.compoundingMetrics),
    virtueRecords: pickObjectArray(parsed.virtueRecords, seed.virtueRecords),
    reminders: pickObjectArray(parsed.reminders, seed.reminders),
    plugins: pickObjectArray(parsed.plugins, seed.plugins),
    rewardCatalog: pickNonEmptyObjectArray(parsed.rewardCatalog, seed.rewardCatalog),
    rewardHistory: pickObjectArray(parsed.rewardHistory, seed.rewardHistory),
    weeklyQuests: pickNonEmptyObjectArray(parsed.weeklyQuests, seed.weeklyQuests),
    habitContracts: pickObjectArray(parsed.habitContracts, seed.habitContracts),
    ecosystemFeed: pickObjectArray(parsed.ecosystemFeed, seed.ecosystemFeed),
    xpLimiterLedger: isPlainRecord(parsed.xpLimiterLedger)
      ? (parsed.xpLimiterLedger as AppState['xpLimiterLedger'])
      : seed.xpLimiterLedger,
    morningRoutine: isPlainRecord(parsed.morningRoutine)
      ? { ...seed.morningRoutine, ...parsed.morningRoutine }
      : seed.morningRoutine,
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
    dayNotes: isPlainRecord(parsed.dayNotes)
      ? (parsed.dayNotes as Record<string, string>)
      : seed.dayNotes,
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
    activeTimer: isPlainRecord(parsed.activeTimer) ? (parsed.activeTimer as AppState['activeTimer']) : null,
  };

  return { ok: true, state: sanitized };
}
