/**
 * Canonical QA verification taxonomy and route/hub contract registry for Cairn Web Companion.
 * Mirrors native `QaContractRegistry.kt` so coverage claims remain honest across platforms.
 */
import type { GrowthHubId, SanctuaryRouteId } from '../types';
import { GROWTH_HUB_OWNERS } from './navigationParityEngine';

export type QaVerificationLayerId =
  | 'unit_domain'
  | 'compose_robolectric'
  | 'android_instrumentation'
  | 'model_exploration'
  | 'visual_verification'
  | 'on_device_self_inspection';

export type QaFindingClass =
  | 'app_defect'
  | 'test_harness_defect'
  | 'infra_failure'
  | 'inconclusive';

export interface QaVerificationLayerMeta {
  id: QaVerificationLayerId;
  label: string;
  description: string;
  isRuntimeProof: boolean;
}

export const QA_VERIFICATION_LAYERS: readonly QaVerificationLayerMeta[] = [
  {
    id: 'unit_domain',
    label: 'A. Unit / Domain',
    description: 'Pure TS/JVM rules, reducers, validators, migrations, crypto, and time math.',
    isRuntimeProof: false,
  },
  {
    id: 'compose_robolectric',
    label: 'B. Compose / Robolectric',
    description: 'Component and state rendering in a controlled JVM host.',
    isRuntimeProof: false,
  },
  {
    id: 'android_instrumentation',
    label: 'C. Instrumentation / Emulator',
    description: 'Real ART navigation, input, OS permissions, persistence, and am kill process death.',
    isRuntimeProof: true,
  },
  {
    id: 'model_exploration',
    label: 'D. Model Exploration',
    description: 'UIAutomator hierarchy sweeps, adversarial deep links, and seeded Monkey.',
    isRuntimeProof: true,
  },
  {
    id: 'visual_verification',
    label: 'E. Visual Verification',
    description: 'Screenshots, clipping, overlap, font scale 2.0, dark mode, and 360px mobile checks.',
    isRuntimeProof: true,
  },
  {
    id: 'on_device_self_inspection',
    label: 'F. On-Device Self-Inspection',
    description: 'Safe diagnostics and guided checks; cannot automate full UI or OS permission revocation.',
    isRuntimeProof: true,
  },
] as const;

export interface QaLayerCounts {
  passed: number;
  failed: number;
  skipped: number;
  blocked: number;
  notRun: number;
  inconclusive: number;
}

export function classifyRunVerdict(
  counts: QaLayerCounts
): 'NOT_EXECUTED' | 'FAIL' | 'INCOMPLETE_BLOCKED' | 'INCONCLUSIVE' | 'PASS' {
  const executed = counts.passed + counts.failed + counts.inconclusive;
  if (executed === 0) return 'NOT_EXECUTED';
  if (counts.failed > 0) return 'FAIL';
  if (counts.blocked > 0 || counts.notRun > 0) return 'INCOMPLETE_BLOCKED';
  if (counts.inconclusive > 0) return 'INCONCLUSIVE';
  return 'PASS';
}

export interface QaRouteContract {
  id: SanctuaryRouteId | GrowthHubId;
  kind: 'route' | 'growth_hub';
  titleAnchor: string;
  requiredControls: readonly string[];
  expectedNavDestinations: readonly string[];
  persistenceExpectation: string;
  edgeStateBehavior: string;
  privacyGuard: string;
  owningLayers: readonly QaVerificationLayerId[];
}

export const WEB_ROUTE_CONTRACTS: readonly QaRouteContract[] = [
  {
    id: 'today',
    kind: 'route',
    titleAnchor: 'Cairn',
    requiredControls: ['Today', 'Plan', 'Learn', 'Vault', 'You'],
    expectedNavDestinations: ['plan', 'learn', 'vault', 'you', 'timeblocking', 'settings'],
    persistenceExpectation: 'Persists daily habit toggles and energy mode in browser localStorage.',
    edgeStateBehavior: 'Empty state shows daily focus prompt; low-energy mode reduces active cards.',
    privacyGuard: 'Local-only companion state; no hidden telemetry.',
    owningLayers: ['unit_domain', 'visual_verification'],
  },
  {
    id: 'plan',
    kind: 'route',
    titleAnchor: 'Plan',
    requiredControls: ['Plan', 'Time Blocking'],
    expectedNavDestinations: ['timeblocking', 'today', 'you'],
    persistenceExpectation: 'Goals, systems, roadmaps, and targets persist across reloads.',
    edgeStateBehavior: 'Empty planner sections show guided creation prompts.',
    privacyGuard: 'No silent cascading deletion of reflections.',
    owningLayers: ['unit_domain', 'visual_verification'],
  },
  {
    id: 'learn',
    kind: 'route',
    titleAnchor: 'Learn',
    requiredControls: ['Learn', 'Domains', 'Courses', 'Resources'],
    expectedNavDestinations: ['vault', 'plan', 'today'],
    persistenceExpectation: 'Saved research packs, study logs, and resources persist locally.',
    edgeStateBehavior: 'Offline curated library renders without external network failures.',
    privacyGuard: 'External links validated for http/https scheme only.',
    owningLayers: ['unit_domain', 'visual_verification'],
  },
  {
    id: 'vault',
    kind: 'route',
    titleAnchor: 'Vault',
    requiredControls: ['Vault', 'Journal', 'Knowledge', 'Resources'],
    expectedNavDestinations: ['learn', 'today', 'you'],
    persistenceExpectation: 'Journal entries, notes, and saved resources persist across reloads.',
    edgeStateBehavior: 'Empty vault renders constructive capture actions.',
    privacyGuard: 'Simulated web storage only; native Android uses Keystore encryption.',
    owningLayers: ['unit_domain', 'visual_verification'],
  },
  {
    id: 'you',
    kind: 'route',
    titleAnchor: 'You',
    requiredControls: ['You', 'Insights', 'Money', 'Body', 'Settings'],
    expectedNavDestinations: ['money', 'settings', 'reminders', 'ai_hub', 'plugins'],
    persistenceExpectation: 'Preferences, insights horizon, and body records survive reload.',
    edgeStateBehavior: 'Sparse data avoids NaN charts and displays honest zero baselines.',
    privacyGuard: 'Clear simulated-companion disclosure for native-only security features.',
    owningLayers: ['unit_domain', 'visual_verification'],
  },
  {
    id: 'timeblocking',
    kind: 'route',
    titleAnchor: 'Time Blocking',
    requiredControls: ['Today', 'Week', 'Month', 'Inbox', 'Review'],
    expectedNavDestinations: ['plan', 'today'],
    persistenceExpectation: 'Time blocks and inbox tasks persist across reloads.',
    edgeStateBehavior: 'Invalid time slots rejected cleanly.',
    privacyGuard: 'Local-only task data.',
    owningLayers: ['unit_domain', 'visual_verification'],
  },
  {
    id: 'growth',
    kind: 'route',
    titleAnchor: 'Plan',
    requiredControls: ['Plan', 'Learn', 'Vault', 'You'],
    expectedNavDestinations: ['plan', 'learn', 'vault', 'you'],
    persistenceExpectation: 'Legacy route redirects cleanly to canonical owning destination.',
    edgeStateBehavior: 'Unknown hub falls back safely to Plan / Life Systems.',
    privacyGuard: 'Preserves all user records during route migration.',
    owningLayers: ['unit_domain'],
  },
  {
    id: 'insights',
    kind: 'route',
    titleAnchor: 'You',
    requiredControls: ['Insights'],
    expectedNavDestinations: ['you', 'today'],
    persistenceExpectation: 'Legacy route resolves to You -> Insights preserving history.',
    edgeStateBehavior: 'Empty history displays baseline charts.',
    privacyGuard: 'No remote analytics export.',
    owningLayers: ['unit_domain'],
  },
  {
    id: 'reflect',
    kind: 'route',
    titleAnchor: 'Vault',
    requiredControls: ['Journal'],
    expectedNavDestinations: ['vault', 'today'],
    persistenceExpectation: 'Legacy route resolves to Vault -> Journal preserving entries.',
    edgeStateBehavior: 'Empty journal shows guided prompt.',
    privacyGuard: 'Journal content stays local.',
    owningLayers: ['unit_domain'],
  },
  {
    id: 'money',
    kind: 'route',
    titleAnchor: 'Money & Ventures',
    requiredControls: ['You'],
    expectedNavDestinations: ['you', 'learn', 'plan'],
    persistenceExpectation: 'Ledger entries, curricula progress, and ventures persist locally.',
    edgeStateBehavior: 'Zero-balance ledger renders safely without NaN totals.',
    privacyGuard: 'Simulated local financial workspace; no banking credentials requested.',
    owningLayers: ['unit_domain', 'visual_verification'],
  },
  {
    id: 'urge',
    kind: 'route',
    titleAnchor: 'Urge Surfing',
    requiredControls: ['Wave', 'Anti-Goals'],
    expectedNavDestinations: ['today', 'vault'],
    persistenceExpectation: 'Mindful logs and anti-goal updates survive reload.',
    edgeStateBehavior: 'Wave timer cleans up cleanly on route change.',
    privacyGuard: 'Sensitive recovery logs remain local only.',
    owningLayers: ['unit_domain', 'visual_verification'],
  },
  {
    id: 'ai_hub',
    kind: 'route',
    titleAnchor: 'AI Hub & Harness',
    requiredControls: ['You'],
    expectedNavDestinations: ['you', 'plugins', 'today'],
    persistenceExpectation: 'Drafts and gateway configuration preview persist locally.',
    edgeStateBehavior: 'Unconfigured provider displays honest offline guidance.',
    privacyGuard: 'Never stores secrets in source or exposes keys in exports.',
    owningLayers: ['unit_domain', 'visual_verification'],
  },
  {
    id: 'settings',
    kind: 'route',
    titleAnchor: 'Settings',
    requiredControls: ['You'],
    expectedNavDestinations: ['you', 'reminders', 'today'],
    persistenceExpectation: 'Theme, pace, and backup settings persist across reload.',
    edgeStateBehavior: 'Invalid backup imports fail safely with error feedback.',
    privacyGuard: 'Explicitly separates browser preview from Android Keystore/Direct Boot.',
    owningLayers: ['unit_domain', 'visual_verification'],
  },
  {
    id: 'reminders',
    kind: 'route',
    titleAnchor: 'Alarms & Reminders',
    requiredControls: ['You'],
    expectedNavDestinations: ['you', 'settings', 'timeblocking'],
    persistenceExpectation: 'Reminder schedules persist locally as preview records.',
    edgeStateBehavior: 'Explicitly notes native OS AlarmManager/Direct Boot requires Android app.',
    privacyGuard: 'No fake claim of background wake-up delivery in browser.',
    owningLayers: ['unit_domain', 'visual_verification'],
  },
  {
    id: 'plugins',
    kind: 'route',
    titleAnchor: 'Plugins & Add-ons',
    requiredControls: ['You'],
    expectedNavDestinations: ['plugin_editor', 'plugin_detail', 'you'],
    persistenceExpectation: 'Declarative plugin metadata persists locally.',
    edgeStateBehavior: 'Malformed bundle imports rejected safely.',
    privacyGuard: 'Offline declarative bundles only.',
    owningLayers: ['unit_domain', 'visual_verification'],
  },
  {
    id: 'plugin_editor',
    kind: 'route',
    titleAnchor: 'Plugins & Add-ons',
    requiredControls: ['Plugins'],
    expectedNavDestinations: ['plugins', 'plugin_detail'],
    persistenceExpectation: 'Draft declarative blueprint persists safely.',
    edgeStateBehavior: 'Invalid JSON schema reports error inline.',
    privacyGuard: 'No arbitrary JS eval.',
    owningLayers: ['unit_domain', 'visual_verification'],
  },
  {
    id: 'plugin_detail',
    kind: 'route',
    titleAnchor: 'Plugins & Add-ons',
    requiredControls: ['Plugins'],
    expectedNavDestinations: ['plugins', 'plugin_editor'],
    persistenceExpectation: 'Scoped plugin preview state stays isolated.',
    edgeStateBehavior: 'Missing plugin ID renders safe fallback card.',
    privacyGuard: 'Isolated offline runner.',
    owningLayers: ['unit_domain', 'visual_verification'],
  },
] as const;

export const WEB_GROWTH_HUB_CONTRACTS: readonly QaRouteContract[] = (
  Object.values(GROWTH_HUB_OWNERS)
).map((spec) => ({
  id: spec.hub,
  kind: 'growth_hub' as const,
  titleAnchor: spec.label,
  requiredControls: [spec.ownerLabel],
  expectedNavDestinations: [spec.owner, 'today'],
  persistenceExpectation: `Owned by ${spec.ownerLabel}; edits persist in browser localStorage.`,
  edgeStateBehavior: `Empty ${spec.label} state shows starter guidance.`,
  privacyGuard: 'Local-only companion state.',
  owningLayers: ['unit_domain', 'visual_verification'] as const,
}));

export const WEB_VALID_ROUTE_IDS: readonly SanctuaryRouteId[] = [
  'today',
  'plan',
  'learn',
  'vault',
  'you',
  'timeblocking',
  'growth',
  'insights',
  'reflect',
  'money',
  'urge',
  'ai_hub',
  'settings',
  'reminders',
  'plugins',
  'plugin_editor',
  'plugin_detail',
] as const;

export function validateWebContractCompleteness(): {
  isComplete: boolean;
  missingRoutes: string[];
  extraRoutes: string[];
  missingHubs: string[];
  extraHubs: string[];
  invalidContracts: string[];
} {
  const expectedRoutes = new Set<string>(WEB_VALID_ROUTE_IDS);
  const actualRoutes = new Set<string>(WEB_ROUTE_CONTRACTS.map((c) => c.id));
  const expectedHubs = new Set<string>(Object.keys(GROWTH_HUB_OWNERS));
  const actualHubs = new Set<string>(WEB_GROWTH_HUB_CONTRACTS.map((c) => c.id));

  const missingRoutes = [...expectedRoutes].filter((id) => !actualRoutes.has(id)).sort();
  const extraRoutes = [...actualRoutes].filter((id) => !expectedRoutes.has(id)).sort();
  const missingHubs = [...expectedHubs].filter((id) => !actualHubs.has(id)).sort();
  const extraHubs = [...actualHubs].filter((id) => !expectedHubs.has(id)).sort();

  const invalidContracts: string[] = [];
  for (const c of [...WEB_ROUTE_CONTRACTS, ...WEB_GROWTH_HUB_CONTRACTS]) {
    if (!c.titleAnchor.trim()) invalidContracts.push(`${c.id}:blank_titleAnchor`);
    if (c.requiredControls.length === 0) invalidContracts.push(`${c.id}:empty_controls`);
    if (!c.persistenceExpectation.trim()) invalidContracts.push(`${c.id}:blank_persistence`);
    if (!c.edgeStateBehavior.trim()) invalidContracts.push(`${c.id}:blank_edgeState`);
    if (!c.privacyGuard.trim()) invalidContracts.push(`${c.id}:blank_privacy`);
    if (c.owningLayers.length === 0) invalidContracts.push(`${c.id}:empty_layers`);
  }

  return {
    isComplete:
      missingRoutes.length === 0 &&
      extraRoutes.length === 0 &&
      missingHubs.length === 0 &&
      extraHubs.length === 0 &&
      invalidContracts.length === 0,
    missingRoutes,
    extraRoutes,
    missingHubs,
    extraHubs,
    invalidContracts,
  };
}
