import type { GrowthHubId, SanctuaryRouteId } from '../types';

export type FidelityTier = 'native' | 'shared-code' | 'simulated' | 'unavailable';

export interface PreviewBuildIdentity {
  appKind: string;
  versionName: string;
  gitSha: string;
  buildRunId: string;
  debugMarker: string;
  sourceHash: string;
  buildTimeUtc: string;
}

export interface ViewportPreset {
  id: 'full' | 'compact_360' | 'pixel_6' | 'large_430' | 'custom';
  label: string;
  width: number;
  height: number;
  note: string;
}

export const ANDROID_VIEWPORT_PRESETS: ViewportPreset[] = [
  { id: 'full', label: 'Full Web', width: 0, height: 0, note: 'Unframed browser viewport' },
  { id: 'compact_360', label: 'Compact 360×800', width: 360, height: 800, note: 'Small Android phone (min-width check)' },
  { id: 'pixel_6', label: 'Pixel 6 412×915', width: 412, height: 915, note: 'CI emulator reference profile' },
  { id: 'large_430', label: 'Large 430×932', width: 430, height: 932, note: 'Large flagship viewport' },
  { id: 'custom', label: 'Custom', width: 390, height: 844, note: 'Adjustable W × H dimensions' },
];

export interface FidelityEntry {
  key: string;
  label: string;
  tier: FidelityTier;
  summary: string;
  androidDifference: string;
}

export const ROUTE_FIDELITY_MAP: Record<SanctuaryRouteId, FidelityEntry> = {
  today: {
    key: 'today',
    label: 'Today',
    tier: 'simulated',
    summary: 'React UI mirroring Android Today tabs (Now / Agenda / Pulse / Hubs) with exact Color.kt tokens.',
    androidDifference: 'Android uses Jetpack Compose LazyColumn, WindowInsets, and Room v5 StateFlow.',
  },
  plan: {
    key: 'plan',
    label: 'Plan',
    tier: 'simulated',
    summary: 'Unified Web planning workspace coordinating goals, roadmaps, horizons, systems, habits & time blocks.',
    androidDifference: 'Android includes standalone ConnectedGoal/ConnectedTask tables and native routine queues.',
  },
  learn: {
    key: 'learn',
    label: 'Learn',
    tier: 'simulated',
    summary: 'Structured Web learning hub unifying 16 Whole-Life domains, courses, .clx packs, voice practice, finance literacy & recall.',
    androidDifference: 'Android adds native MediaPlayer speech pipelines and Room-backed offline media caching.',
  },
  vault: {
    key: 'vault',
    label: 'Vault',
    tier: 'simulated',
    summary: 'Personal records space for journal reflections, Things Learned, saved resources & Mind Map in browser localStorage.',
    androidDifference: 'Android encrypts journal records with Keystore AES-256-GCM and adds Fieldbook & Life Atlas databases.',
  },
  you: {
    key: 'you',
    label: 'You',
    tier: 'simulated',
    summary: 'Personal profile, whole-life overview, Insights, Money, Body & Virtues, plus Web Settings, AI Hub, Plugins & Backups.',
    androidDifference: 'Android enforces Biometric/PIN locks, WorkManager alarms, and SAF DocumentsUI backups.',
  },
  timeblocking: {
    key: 'timeblocking',
    label: 'Time Blocking',
    tier: 'simulated',
    summary: 'Interactive day/week/month blocks and circadian sky canvas using localStorage state.',
    androidDifference: 'Android wires real AlarmManager exact triggers, ForegroundService timers, and Compose drag gestures.',
  },
  growth: {
    key: 'growth',
    label: 'Legacy Growth Alias',
    tier: 'simulated',
    summary: 'Redirects cleanly into canonical Plan, Learn, Vault, or You sub-sections.',
    androidDifference: 'Retained on Web only as a backward-compatible route alias.',
  },
  insights: {
    key: 'insights',
    label: 'Insights & Analytics',
    tier: 'simulated',
    summary: 'Interactive charts and adherence views inside You.',
    androidDifference: 'Android reads mirrored Room v5 entities and renders native Compose Canvas charts.',
  },
  reflect: {
    key: 'reflect',
    label: 'Reflect & Journal',
    tier: 'simulated',
    summary: 'Interactive journaling, CBT reframe, and folders inside Vault (browser localStorage only).',
    androidDifference: 'Android encrypts journal state inside Room v5 + AES-256-GCM Keystore backups.',
  },
  urge: {
    key: 'urge',
    label: 'Urge Surfing',
    tier: 'simulated',
    summary: 'Web wave timer and anti-goal protection flow using Web Audio cue fallback.',
    androidDifference: 'Android uses wake-safe timers, haptics, and Do-Not-Disturb-aware channels.',
  },
  ai_hub: {
    key: 'ai_hub',
    label: 'AI Hub & Harness V3',
    tier: 'simulated',
    summary: 'Interactive harness preview with local synthetic state; no server API keys stored in UI.',
    androidDifference: 'Android stores BYOK keys in encrypted Android Keystore vault.',
  },
  reminders: {
    key: 'reminders',
    label: 'Alarms & Reminders',
    tier: 'simulated',
    summary: 'UI schedule editor and quiet-hours preview only; OS alarms do NOT fire from the browser.',
    androidDifference: 'Android uses AlarmManager exact alarms, AlarmRingingService, WakeLocks, and Direct Boot.',
  },
  settings: {
    key: 'settings',
    label: 'Settings & About',
    tier: 'simulated',
    summary: 'Live theme preset, dark/light charcoal, density, and backup export preview controls.',
    androidDifference: 'Android adds real PIN/BiometricPrompt lock, SAF DocumentsUI backups, and Device Self-Test.',
  },
  plugins: {
    key: 'plugins',
    label: 'Plugins & Add-ons',
    tier: 'simulated',
    summary: 'Declarative plugin registry preview inside browser memory/localStorage.',
    androidDifference: 'Android manages isolated files under app-private storage with strict manifest audit.',
  },
  plugin_editor: {
    key: 'plugin_editor',
    label: 'Plugin Editor',
    tier: 'simulated',
    summary: 'Web bundle editor preview for declarative plugin specs.',
    androidDifference: 'Android validates and writes bundles to private filesystem storage.',
  },
  plugin_detail: {
    key: 'plugin_detail',
    label: 'Plugin Detail',
    tier: 'simulated',
    summary: 'Preview of plugin manifest metadata and permissions.',
    androidDifference: 'Android enforces runtime isolation against native host contributions.',
  },
  money: {
    key: 'money',
    label: 'Money & Ventures',
    tier: 'simulated',
    summary: 'Multi-currency integer minor-unit ledger, 7-track curriculum, programmes, and venture CRM in browser storage.',
    androidDifference: 'Android encrypts financial records inside Room v5 + Android Keystore biometric/PIN lock.',
  },
};

export const GROWTH_HUB_FIDELITY_MAP: Record<GrowthHubId, FidelityTier> = {
  systems: 'simulated',
  domains: 'simulated',
  things_learned: 'simulated',
  roadmap: 'simulated',
  mindmap: 'simulated',
  body: 'simulated',
  studio: 'simulated',
  lab: 'simulated',
  recall: 'simulated',
  library: 'simulated',
  exploration: 'simulated',
  compounding: 'simulated',
  virtues: 'simulated',
};

export const PLATFORM_CAPABILITY_MATRIX: FidelityEntry[] = [
  {
    key: 'design_tokens',
    label: 'Colors, Themes & Radii (Color.kt / ThemePresets.kt)',
    tier: 'shared-code',
    summary: 'Exact hex values mirrored from native Color.kt (#F7F4EC cream, #FCFBF7 linen, #1D1B18 charcoal, #A5583E/#D9947A terracotta, sage & butter yellow).',
    androidDifference: 'CSS variables approximate Material 3 surface tint & Compose dp scaling; font metrics vary slightly by OS.',
  },
  {
    key: 'nav_shell',
    label: '5-Destination Navigation (Today · Plan · Learn · Vault · You)',
    tier: 'shared-code',
    summary: 'Matches Android 5-destination architecture (Today, Plan, Learn, Vault, You) with Quick Add kept outside primary nav tabs.',
    androidDifference: 'Android uses Navigation Compose back stack, edge-to-edge WindowInsets, and predictive back gestures.',
  },
  {
    key: 'direct_boot_alarms',
    label: 'Direct Boot Alarms, Klaxon & Reboot Recovery',
    tier: 'unavailable',
    summary: 'Cannot execute in a browser sandbox.',
    androidDifference: 'Requires real Android device/emulator with AlarmManager, BootReceiver, WakeLock, and Direct Boot CE/DE storage.',
  },
  {
    key: 'biometrics_pin',
    label: 'Hardware BiometricPrompt & Keystore PIN Vault',
    tier: 'unavailable',
    summary: 'Cannot execute hardware-backed Keystore or fingerprint/face auth in a browser.',
    androidDifference: 'Verified on Android via PIN unit/instrumentation tests; OEM BiometricPrompt requires physical hardware.',
  },
  {
    key: 'saf_backups',
    label: 'SAF DocumentsUI & Encrypted .scb Backup Picker',
    tier: 'unavailable',
    summary: 'Web exports plain JSON archive in browser download; Android SAF picker & encrypted .scb require OS integration.',
    androidDifference: 'Verify real DocumentsUI round-trip on Android device/emulator.',
  },
  {
    key: 'talkback_atf',
    label: 'Android TalkBack & API 34+ Accessibility Test Framework',
    tier: 'unavailable',
    summary: 'Browser ARIA/keyboard checks are helpful but do not replace native Android TalkBack / ATF scans.',
    androidDifference: 'Requires API 34+ Android device or emulator with Accessibility Test Framework.',
  },
  {
    key: 'home_widget',
    label: 'Android Home Screen AppWidget',
    tier: 'unavailable',
    summary: 'RemoteViews widgets cannot run inside a browser.',
    androidDifference: 'Verified via SelfCareHeroWidgetProvider on Android launcher.',
  },
];

export function sanitizePreviewToken(raw: string | undefined | null, fallback = ''): string {
  const cleaned = String(raw ?? '')
    .trim()
    .replace(/[^A-Za-z0-9._:/+-]/g, '')
    .slice(0, 64);
  return cleaned.length > 0 ? cleaned : fallback;
}

export function formatPreviewBuildIdentity(id: PreviewBuildIdentity): string {
  const shortSha = sanitizePreviewToken(id.gitSha, 'local').slice(0, 10);
  const hash = sanitizePreviewToken(id.sourceHash, 'unknown');
  const run = sanitizePreviewToken(id.buildRunId, 'local-dev');
  const marker = sanitizePreviewToken(id.debugMarker, '');
  const ver = sanitizePreviewToken(id.versionName, '3.6.0');
  const base = `Web v${ver} · rev ${shortSha} · hash ${hash} · run ${run}`;
  return marker ? `${base} · marker=${marker}` : base;
}

export function isEmbeddedPreviewMode(search: string): boolean {
  try {
    const params = new URLSearchParams(search || '');
    return params.get('embed') === '1';
  } catch {
    return false;
  }
}

export function resolveFidelityBadgeLabel(tier: FidelityTier): string {
  switch (tier) {
    case 'native':
      return 'Native';
    case 'shared-code':
      return 'Shared-code';
    case 'simulated':
      return 'Simulated';
    case 'unavailable':
      return 'Unavailable';
  }
}
