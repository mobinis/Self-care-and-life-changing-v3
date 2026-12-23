/**
 * Pure state-invariant checks, deterministic seeded PRNG, QA action safety guard,
 * and Gradle-derived device/viewport matrix definitions for Prompt 11.
 */

import type { AppState } from '../types';

export const QA_FIXTURE_PREFIX = 'QA_FX_';

export const DESTRUCTIVE_ACTION_VERBS = [
  'delete',
  'remove',
  'wipe',
  'factory reset',
  'reset all',
  'clear all',
  'erase',
  'uninstall',
  'revoke',
  'purge',
] as const;

export interface QaInvariantViolation {
  code: string;
  severity: 'high' | 'medium';
  entityKind: string;
  entityId: string;
  detail: string;
}

export interface QaDeviceProfile {
  id: string;
  label: string;
  widthDp: number;
  heightDp: number;
  densityDpi: number;
  category: 'narrow_phone' | 'common_phone' | 'large_phone' | 'tablet_expanded';
  supportedInCi: boolean;
  notes: string;
}

/** Derived from real Gradle (`minSdk = 26`, `targetSdk = 36`, `versionName = 3.6.0`). */
export const GRADLE_MATRIX_INFO = {
  appId: 'io.github.mobinis.cairn',
  minSdk: 26,
  targetSdk: 36,
  compileSdk: 36,
  versionName: '3.6.0',
  versionCode: 37,
  ciApiLevels: [26, 34, 35] as const,
  unsupportedApiLevels: [36] as const,
} as const;

export const REQUIRED_VIEWPORT_PROFILES: readonly QaDeviceProfile[] = [
  {
    id: 'phone_narrow_360',
    label: 'Narrow Phone (360dp)',
    widthDp: 360,
    heightDp: 800,
    densityDpi: 320,
    category: 'narrow_phone',
    supportedInCi: true,
    notes: 'Executed via wm size sweep on emulator + Playwright 360x800.',
  },
  {
    id: 'phone_common_390',
    label: 'Common Phone (390dp)',
    widthDp: 390,
    heightDp: 844,
    densityDpi: 420,
    category: 'common_phone',
    supportedInCi: true,
    notes: 'Executed via wm size sweep on emulator + Playwright 390x844.',
  },
  {
    id: 'phone_large_412',
    label: 'Large Phone (412dp)',
    widthDp: 412,
    heightDp: 915,
    densityDpi: 420,
    category: 'large_phone',
    supportedInCi: true,
    notes: 'Matches CI pixel_6 AVD profile + Playwright 430x932.',
  },
  {
    id: 'tablet_expanded_840',
    label: 'Tablet / Expanded (840dp)',
    widthDp: 840,
    heightDp: 1280,
    densityDpi: 240,
    category: 'tablet_expanded',
    supportedInCi: true,
    notes: 'Executed via wm size sweep on emulator + Playwright 1280x800.',
  },
];

/** Deterministic Mulberry32 PRNG for replayable exploratory sequences. */
export function createSeededRng(seed: number): () => number {
  let a = seed >>> 0;
  return () => {
    a = (a + 0x6d2b79f5) >>> 0;
    let t = Math.imul(a ^ (a >>> 15), 1 | a);
    t = (t + Math.imul(t ^ (t >>> 7), 61 | t)) ^ t;
    return ((t ^ (t >>> 14)) >>> 0) / 4294967296;
  };
}

/**
 * QA action safety guard: destructive actions are permitted ONLY on records
 * created by the test (carrying the `QA_FX_` prefix). Real user data is protected.
 */
export function isDestructiveActionAllowed(
  actionLabel: string,
  targetLabel: string,
  targetIsQaOwned?: boolean
): boolean {
  const normAction = actionLabel.trim().toLowerCase();
  const isDestructive = DESTRUCTIVE_ACTION_VERBS.some((verb) => normAction.includes(verb));
  if (!isDestructive) return true;
  if (targetIsQaOwned === true) return true;
  return targetLabel.trim().startsWith(QA_FIXTURE_PREFIX);
}

const HH_MM_RE = /^([01]\d|2[0-3]):([0-5]\d)$/;

function parseMinutes(hhmm: string | undefined): number | null {
  if (!hhmm) return null;
  const m = HH_MM_RE.exec(hhmm.trim());
  if (!m) return null;
  return Number(m[1]) * 60 + Number(m[2]);
}

function collectDuplicateIds(
  items: ReadonlyArray<{ id?: string }> | undefined,
  entityKind: string,
  out: QaInvariantViolation[]
): Set<string> {
  const seen = new Set<string>();
  const reported = new Set<string>();
  for (const item of items ?? []) {
    const id = (item.id ?? '').trim();
    if (!id) {
      out.push({
        code: 'blank_id',
        severity: 'high',
        entityKind,
        entityId: '',
        detail: `${entityKind} record has blank ID.`,
      });
      continue;
    }
    if (seen.has(id) && !reported.has(id)) {
      reported.add(id);
      out.push({
        code: 'duplicate_id',
        severity: 'high',
        entityKind,
        entityId: id,
        detail: `Duplicate ${entityKind} ID '${id}'.`,
      });
    }
    seen.add(id);
  }
  return seen;
}

/**
 * Checks core AppState invariants after exploratory actions:
 * - Unique IDs across nodes, timeBlocks, roadmapGoals, systems, curated resources & research packs
 * - Valid references (linkedGoalId on nodes, researchPack resourceIds)
 * - Valid time block durations and HH:mm ranges (allows valid overnight spans where duration > 0)
 * - Safe numeric fields (coins, XP caps non-negative & finite)
 * - Safe lock configuration (no NaN/undefined corruption)
 */
export function checkWebAppStateInvariants(state: AppState): QaInvariantViolation[] {
  const violations: QaInvariantViolation[] = [];

  const nodeIds = collectDuplicateIds(state.nodes, 'node', violations);
  collectDuplicateIds(state.timeBlocks, 'time_block', violations);
  const goalIds = collectDuplicateIds(state.roadmapGoals, 'roadmap_goal', violations);
  collectDuplicateIds(state.systems, 'system', violations);

  const curatedResources = state.curatedLibrary?.resources ?? [];
  const curatedResourceIds = collectDuplicateIds(curatedResources, 'curated_resource', violations);
  const packs = state.curatedLibrary?.researchPacks ?? [];
  collectDuplicateIds(packs, 'research_pack', violations);

  // Valid references on roadmap goals / nodes
  for (const node of state.nodes ?? []) {
    const linked = (node as { linkedGoalId?: string }).linkedGoalId?.trim();
    if (linked && goalIds.size > 0 && !goalIds.has(linked)) {
      violations.push({
        code: 'dangling_goal_ref',
        severity: 'medium',
        entityKind: 'node',
        entityId: node.id,
        detail: `Node '${node.id}' references missing goal '${linked}'.`,
      });
    }
  }

  // Valid time ranges & durations
  for (const block of state.timeBlocks ?? []) {
    if (!Number.isFinite(block.estimatedDurationMinutes) || block.estimatedDurationMinutes <= 0) {
      violations.push({
        code: 'invalid_duration',
        severity: 'high',
        entityKind: 'time_block',
        entityId: block.id,
        detail: `Time block '${block.id}' has invalid estimatedDurationMinutes=${String(block.estimatedDurationMinutes)}.`,
      });
    }
    if (!Number.isFinite(block.actualDurationMinutes) || block.actualDurationMinutes < 0) {
      violations.push({
        code: 'invalid_actual_duration',
        severity: 'high',
        entityKind: 'time_block',
        entityId: block.id,
        detail: `Time block '${block.id}' has negative/NaN actualDurationMinutes=${String(block.actualDurationMinutes)}.`,
      });
    }
    const start = parseMinutes(block.scheduledTime);
    if (block.scheduledTime && start === null) {
      violations.push({
        code: 'invalid_time_format',
        severity: 'medium',
        entityKind: 'time_block',
        entityId: block.id,
        detail: `Time block '${block.id}' has invalid scheduledTime '${block.scheduledTime}'.`,
      });
    }
    const end = parseMinutes(block.plannedEndTime);
    if (block.plannedEndTime && end === null) {
      violations.push({
        code: 'invalid_end_time_format',
        severity: 'medium',
        entityKind: 'time_block',
        entityId: block.id,
        detail: `Time block '${block.id}' has invalid plannedEndTime '${block.plannedEndTime}'.`,
      });
    }
    if (start !== null && end !== null && start === end) {
      violations.push({
        code: 'zero_length_time_range',
        severity: 'medium',
        entityKind: 'time_block',
        entityId: block.id,
        detail: `Time block '${block.id}' has identical start and end time '${block.scheduledTime}'.`,
      });
    }
  }

  // Pack reference integrity against canonical resources (skipping deleted archive refs)
  const deletedIds = new Set((state.curatedLibrary?.deletedArchive ?? []).map((r) => r.id));
  for (const pack of packs) {
    for (const ref of pack.references ?? []) {
      const rid = ref.resourceId?.trim();
      if (rid && !curatedResourceIds.has(rid) && !deletedIds.has(rid)) {
        violations.push({
          code: 'dangling_resource_ref',
          severity: 'medium',
          entityKind: 'research_pack',
          entityId: pack.id,
          detail: `Research pack '${pack.id}' references missing resource '${rid}'.`,
        });
      }
    }
  }

  // Safe numeric bounds & lock state sanity
  if (!Number.isFinite(state.coins) || state.coins < 0) {
    violations.push({
      code: 'negative_coins',
      severity: 'high',
      entityKind: 'app_state',
      entityId: 'coins',
      detail: `Invalid coin balance: ${String(state.coins)}.`,
    });
  }
  if (typeof state.pinLockEnabled !== 'boolean') {
    violations.push({
      code: 'invalid_lock_state',
      severity: 'high',
      entityKind: 'app_state',
      entityId: 'pinLockEnabled',
      detail: `pinLockEnabled is not a boolean: ${String(state.pinLockEnabled)}.`,
    });
  }
  if (state.dailyXpSoftCap > state.dailyXpHardCap) {
    violations.push({
      code: 'inverted_xp_caps',
      severity: 'medium',
      entityKind: 'app_state',
      entityId: 'xp_caps',
      detail: `dailyXpSoftCap (${state.dailyXpSoftCap}) exceeds dailyXpHardCap (${state.dailyXpHardCap}).`,
    });
  }

  // Ensure habit stacks reference valid nodes when nodes exist
  if (nodeIds.size > 0) {
    for (const stack of state.habitStacks ?? []) {
      if (stack.triggerHabitId && !nodeIds.has(stack.triggerHabitId)) {
        violations.push({
          code: 'dangling_habit_stack_ref',
          severity: 'medium',
          entityKind: 'habit_stack',
          entityId: stack.id,
          detail: `Habit stack '${stack.id}' references missing trigger node '${stack.triggerHabitId}'.`,
        });
      }
      if (stack.followUpHabitId && !nodeIds.has(stack.followUpHabitId)) {
        violations.push({
          code: 'dangling_habit_stack_ref',
          severity: 'medium',
          entityKind: 'habit_stack',
          entityId: stack.id,
          detail: `Habit stack '${stack.id}' references missing follow-up node '${stack.followUpHabitId}'.`,
        });
      }
    }
  }

  return violations;
}
