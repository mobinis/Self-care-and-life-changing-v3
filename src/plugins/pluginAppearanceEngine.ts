import type {
  PluginAppearancePackBundle,
  PluginAudioPack,
  PluginAudioToneSpec,
  PluginFontPack,
  PluginMotionPack,
  PluginThemePack,
  ThemeVariantPalette,
  TimeBlockSummaryProjection,
  TodaySummaryProjection,
  WatchDialPreset,
} from './pluginSchema';
import type { IsolatedPluginStore } from './pluginStorage';

/**
 * Phase 7 — Declarative Appearance, Audio Packs, Guarded Ringtone API & Watch/Dial Catalog Engine.
 *
 * - Real WCAG AA luminance & contrast calculator with automatic rollback to Ink & Ember defaults.
 * - Strictly allowlisted local font pairings & accessibility scaling (0.9x..2.0x), zero remote URLs.
 * - Bounded motion presets (<= 350ms) that collapse to 0ms under reduced motion.
 * - Non-alarm procedural Web Audio tone synthesis + guarded Ringtone catalog API isolated from AlarmManager.
 * - Offline preview-only Watch / Dial layout catalog.
 */

export const INK_EMBER_LIGHT_PALETTE: ThemeVariantPalette = {
  bg: '#F6F5F2',
  surface: '#FFFFFF',
  surfaceSunken: '#EFEDE8',
  text: '#111111',
  text2: '#605E59',
  primary: '#151515',
  onPrimary: '#FFFFFF',
  ember: '#E4572E',
  emberText: '#B33F1C',
  line: '#E2E0DA',
};

export const INK_EMBER_DARK_PALETTE: ThemeVariantPalette = {
  bg: '#0C0C0C',
  surface: '#161616',
  surfaceSunken: '#111111',
  text: '#F1F0EC',
  text2: '#9A9893',
  primary: '#F1F0EC',
  onPrimary: '#111111',
  ember: '#FF7A45',
  emberText: '#FF9468',
  line: '#262626',
};

export const BUILTIN_THEME_PACKS: PluginThemePack[] = [
  {
    packId: 'ink_ember_classic',
    name: 'Ink & Ember Classic',
    description: 'High-contrast archival warm paper & charcoal soot with verified AA contrast.',
    light: INK_EMBER_LIGHT_PALETTE,
    dark: INK_EMBER_DARK_PALETTE,
  },
  {
    packId: 'cedar_stone_paper',
    name: 'Cedar & Stone Paper',
    description: 'Calm botanical slate primary ink paired with warm sandstone paper.',
    light: {
      bg: '#F4F3EE',
      surface: '#FCFBF8',
      surfaceSunken: '#EAE7DF',
      text: '#141715',
      text2: '#505651',
      primary: '#1F3A2E',
      onPrimary: '#FFFFFF',
      ember: '#C2542D',
      emberText: '#9C3E1C',
      line: '#DDD8CE',
    },
    dark: {
      bg: '#0F1210',
      surface: '#171C19',
      surfaceSunken: '#121614',
      text: '#EDF0EC',
      text2: '#9CA69E',
      primary: '#D9E4DC',
      onPrimary: '#101914',
      ember: '#F2865E',
      emberText: '#FFA685',
      line: '#28302B',
    },
  },
  {
    packId: 'archival_high_contrast',
    name: 'Archival Mono Contrast',
    description: 'Maximum legibility AAA-leaning ink pairs designed for low-vision clarity.',
    light: {
      bg: '#F8F8F6',
      surface: '#FFFFFF',
      surfaceSunken: '#ECECE8',
      text: '#080808',
      text2: '#3B3B38',
      primary: '#080808',
      onPrimary: '#FFFFFF',
      ember: '#B8360F',
      emberText: '#8E280A',
      line: '#C8C8C2',
    },
    dark: {
      bg: '#050505',
      surface: '#121212',
      surfaceSunken: '#0B0B0B',
      text: '#FAFAF7',
      text2: '#C7C7C0',
      primary: '#FAFAF7',
      onPrimary: '#080808',
      ember: '#FF8A5C',
      emberText: '#FFA985',
      line: '#333330',
    },
  },
];

export const ALLOWLISTED_FONT_STACKS: Record<
  PluginFontPack['displayFont'] | PluginFontPack['monoFont'],
  { label: string; cssFamily: string }
> = {
  'system-sans': {
    label: 'System Clean Sans',
    cssFamily: '-apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, sans-serif',
  },
  inter: {
    label: 'Inter Geometric',
    cssFamily: '"Inter", -apple-system, BlinkMacSystemFont, sans-serif',
  },
  'serif-editorial': {
    label: 'Editorial Serif',
    cssFamily: 'Georgia, "Times New Roman", Cambria, serif',
  },
  'mono-tabular': {
    label: 'Tabular Monospace',
    cssFamily: 'ui-monospace, SFMono-Regular, Menlo, Monaco, Consolas, monospace',
  },
  'rounded-humanist': {
    label: 'Calm Humanist Sans',
    cssFamily: '"Trebuchet MS", "Segoe UI", Roboto, sans-serif',
  },
  'system-mono': {
    label: 'System Monospace',
    cssFamily: 'ui-monospace, SFMono-Regular, Menlo, monospace',
  },
};

export const BUILTIN_FONT_PACKS: PluginFontPack[] = [
  {
    packId: 'cairn_default_sans',
    name: 'Cairn System Sans (1.0x)',
    displayFont: 'inter',
    bodyFont: 'system-sans',
    monoFont: 'mono-tabular',
    scaleFactor: 1.0,
  },
  {
    packId: 'editorial_journal_serif',
    name: 'Journal Editorial Serif',
    displayFont: 'serif-editorial',
    bodyFont: 'system-sans',
    monoFont: 'mono-tabular',
    scaleFactor: 1.05,
  },
  {
    packId: 'large_clarity_print',
    name: 'Large Clarity (1.2x)',
    displayFont: 'rounded-humanist',
    bodyFont: 'rounded-humanist',
    monoFont: 'mono-tabular',
    scaleFactor: 1.2,
  },
];

export const BUILTIN_MOTION_PACKS: PluginMotionPack[] = [
  {
    packId: 'calm_instant',
    name: 'Zero Motion (Instant)',
    durationMs: 0,
    easing: 'linear',
    obeysReducedMotion: true,
  },
  {
    packId: 'ink_crisp',
    name: 'Ink Crisp (120ms)',
    durationMs: 120,
    easing: 'ease-out',
    obeysReducedMotion: true,
  },
  {
    packId: 'gentle_ease',
    name: 'Gentle Paper Ease (220ms)',
    durationMs: 220,
    easing: 'cubic-bezier(0.2, 0.8, 0.2, 1)',
    obeysReducedMotion: true,
  },
];

export const BUILTIN_AUDIO_PACK: PluginAudioPack = {
  packId: 'cairn_mindfulness_chimes',
  name: 'Mindfulness Bells & Focus Chimes',
  description: 'Bounded procedural non-alarm audio tones for meditation, breathing, and timer end cues.',
  alarmChannelTouched: false,
  tones: [
    {
      toneId: 'tone_tibetan_bowl',
      label: 'Warm Singing Bowl',
      category: 'mindfulness_bell',
      waveform: 'sine',
      frequenciesHz: [432, 648],
      durationMs: 1200,
      gainCap: 0.35,
      channelIsolation: 'NON_ALARM_MEDIA_ONLY',
    },
    {
      toneId: 'tone_ember_chime',
      label: 'Clear Focus Chime',
      category: 'focus_chime',
      waveform: 'triangle',
      frequenciesHz: [528, 792],
      durationMs: 750,
      gainCap: 0.3,
      channelIsolation: 'NON_ALARM_MEDIA_ONLY',
    },
    {
      toneId: 'tone_breath_bell',
      label: 'Soft Breath Pacer Cue',
      category: 'breath_cue',
      waveform: 'sine',
      frequenciesHz: [396],
      durationMs: 600,
      gainCap: 0.28,
      channelIsolation: 'NON_ALARM_MEDIA_ONLY',
    },
  ],
};

export const BUILTIN_WATCH_DIAL_CATALOG: WatchDialPreset[] = [
  {
    dialId: 'dial_minimal_ring',
    name: 'Ink Minimal Habit Ring',
    layout: 'minimal_ring',
    accentToken: 'primary',
    showsNextBlockWindow: false,
    showsHabitRatio: true,
    syncStatus: 'PREVIEW_ONLY_NO_WEARABLE_SDK',
  },
  {
    dialId: 'dial_ember_focus_arc',
    name: 'Ember Focus Window Arc',
    layout: 'focus_arc',
    accentToken: 'secondary',
    showsNextBlockWindow: true,
    showsHabitRatio: true,
    syncStatus: 'PREVIEW_ONLY_NO_WEARABLE_SDK',
  },
  {
    dialId: 'dial_circadian_quadrant',
    name: 'Circadian 4-Quadrant Day',
    layout: 'circadian_quadrant',
    accentToken: 'primary',
    showsNextBlockWindow: true,
    showsHabitRatio: false,
    syncStatus: 'PREVIEW_ONLY_NO_WEARABLE_SDK',
  },
  {
    dialId: 'dial_breath_cadence',
    name: 'Breath Pacer Radial',
    layout: 'breath_cadence',
    accentToken: 'surfaceVariant',
    showsNextBlockWindow: false,
    showsHabitRatio: false,
    syncStatus: 'PREVIEW_ONLY_NO_WEARABLE_SDK',
  },
];

const HEX_COLOR_RE = /^#[0-9a-fA-F]{6}$/;

export function parseHexRgb(hex: string): [number, number, number] | null {
  const clean = hex.trim();
  if (!HEX_COLOR_RE.test(clean)) return null;
  const r = parseInt(clean.slice(1, 3), 16);
  const g = parseInt(clean.slice(3, 5), 16);
  const b = parseInt(clean.slice(5, 7), 16);
  return [r, g, b];
}

export function relativeLuminance(hex: string): number | null {
  const rgb = parseHexRgb(hex);
  if (!rgb) return null;
  const toLinear = (c: number): number => {
    const s = c / 255;
    return s <= 0.03928 ? s / 12.92 : Math.pow((s + 0.055) / 1.055, 2.4);
  };
  return 0.2126 * toLinear(rgb[0]) + 0.7152 * toLinear(rgb[1]) + 0.0722 * toLinear(rgb[2]);
}

export function computeWcagContrastRatio(fgHex: string, bgHex: string): number {
  const l1 = relativeLuminance(fgHex);
  const l2 = relativeLuminance(bgHex);
  if (l1 === null || l2 === null) return 0;
  const hi = Math.max(l1, l2);
  const lo = Math.min(l1, l2);
  return Number(((hi + 0.05) / (lo + 0.05)).toFixed(2));
}

export interface ContrastPairCheck {
  mode: 'light' | 'dark';
  pairLabel: string;
  fgHex: string;
  bgHex: string;
  ratio: number;
  minRequired: number;
  passed: boolean;
}

export interface ThemePackAuditReport {
  valid: boolean;
  passedWcagAa: boolean;
  rolledBackToDefault: boolean;
  effectivePack: PluginThemePack;
  checks: ContrastPairCheck[];
  failingReasons: string[];
}

export function auditAndApplyThemePack(candidate: PluginThemePack): ThemePackAuditReport {
  const checks: ContrastPairCheck[] = [];
  const failingReasons: string[] = [];

  const checkPalette = (mode: 'light' | 'dark', p: ThemeVariantPalette) => {
    const pairs: Array<{ label: string; fg: string; bg: string; min: number }> = [
      { label: 'text on bg', fg: p.text, bg: p.bg, min: 4.5 },
      { label: 'text on surface', fg: p.text, bg: p.surface, min: 4.5 },
      { label: 'text2 on surface', fg: p.text2, bg: p.surface, min: 4.5 },
      { label: 'onPrimary on primary', fg: p.onPrimary, bg: p.primary, min: 4.5 },
      { label: 'emberText on surface', fg: p.emberText, bg: p.surface, min: 3.0 },
    ];
    for (const pair of pairs) {
      const ratio = computeWcagContrastRatio(pair.fg, pair.bg);
      const passed = ratio >= pair.min;
      checks.push({
        mode,
        pairLabel: pair.label,
        fgHex: pair.fg,
        bgHex: pair.bg,
        ratio,
        minRequired: pair.min,
        passed,
      });
      if (!passed) {
        failingReasons.push(
          `${mode} ${pair.label} (${pair.fg} on ${pair.bg}) = ${ratio}:1 < ${pair.min}:1 minimum`
        );
      }
    }
  };

  checkPalette('light', candidate.light);
  checkPalette('dark', candidate.dark);

  const valid = failingReasons.length === 0;
  return {
    valid,
    passedWcagAa: valid,
    rolledBackToDefault: !valid,
    effectivePack: valid ? candidate : BUILTIN_THEME_PACKS[0],
    checks,
    failingReasons,
  };
}

export interface FontPackValidationResult {
  valid: boolean;
  issues: string[];
  normalizedPack: PluginFontPack;
}

export function validateFontPack(pack: PluginFontPack): FontPackValidationResult {
  const issues: string[] = [];
  if (!Object.prototype.hasOwnProperty.call(ALLOWLISTED_FONT_STACKS, pack.displayFont)) {
    issues.push(`Display font '${pack.displayFont}' is outside local allowlist.`);
  }
  if (!Object.prototype.hasOwnProperty.call(ALLOWLISTED_FONT_STACKS, pack.bodyFont)) {
    issues.push(`Body font '${pack.bodyFont}' is outside local allowlist.`);
  }
  if (pack.monoFont !== 'mono-tabular' && pack.monoFont !== 'system-mono') {
    issues.push(`Mono font '${pack.monoFont}' is outside local allowlist.`);
  }
  if (typeof pack.scaleFactor !== 'number' || pack.scaleFactor < 0.9 || pack.scaleFactor > 2.0) {
    issues.push(`Font scaleFactor ${pack.scaleFactor} must stay within 0.9x..2.0x accessibility bounds.`);
  }
  return {
    valid: issues.length === 0,
    issues,
    normalizedPack:
      issues.length === 0
        ? { ...pack, scaleFactor: Number(pack.scaleFactor.toFixed(2)) }
        : BUILTIN_FONT_PACKS[0],
  };
}

export interface ResolvedMotionRuntime {
  effectiveDurationMs: number;
  easing: string;
  motionMode: 'reduced_static' | 'bounded_compositor';
  validationIssues: string[];
}

export function resolveEffectiveMotion(
  pack: PluginMotionPack,
  hostReducedMotion: boolean
): ResolvedMotionRuntime {
  const issues: string[] = [];
  if (pack.durationMs < 0 || pack.durationMs > 350) {
    issues.push(`Animation duration ${pack.durationMs}ms exceeds 350ms safety cap.`);
  }
  if (!pack.obeysReducedMotion) {
    issues.push('Motion pack must declare obeysReducedMotion = true.');
  }
  if (hostReducedMotion || issues.length > 0 || pack.durationMs === 0) {
    return {
      effectiveDurationMs: 0,
      easing: 'linear',
      motionMode: 'reduced_static',
      validationIssues: issues,
    };
  }
  return {
    effectiveDurationMs: pack.durationMs,
    easing: pack.easing,
    motionMode: 'bounded_compositor',
    validationIssues: [],
  };
}

export function validateAudioPack(pack: PluginAudioPack): { valid: boolean; issues: string[] } {
  const issues: string[] = [];
  if (pack.alarmChannelTouched !== false) {
    issues.push('Audio pack must set alarmChannelTouched = false (strict AlarmManager isolation).');
  }
  if (!Array.isArray(pack.tones) || pack.tones.length === 0 || pack.tones.length > 12) {
    issues.push('Audio pack must contain 1..12 bounded procedural tones.');
  }
  for (const t of pack.tones || []) {
    if (t.channelIsolation !== 'NON_ALARM_MEDIA_ONLY') {
      issues.push(`Tone '${t.toneId}' must declare channelIsolation = NON_ALARM_MEDIA_ONLY.`);
    }
    if (t.durationMs < 80 || t.durationMs > 2500) {
      issues.push(`Tone '${t.toneId}' duration ${t.durationMs}ms outside 80..2500ms cap.`);
    }
    if (t.gainCap <= 0 || t.gainCap > 0.45) {
      issues.push(`Tone '${t.toneId}' gainCap ${t.gainCap} outside 0.01..0.45 cap.`);
    }
    if (!Array.isArray(t.frequenciesHz) || t.frequenciesHz.some((f) => f < 110 || f > 1760)) {
      issues.push(`Tone '${t.toneId}' frequencies must stay in 110..1760 Hz.`);
    }
  }
  return { valid: issues.length === 0, issues };
}

export interface RingtoneCatalogAssignmentResult {
  ok: boolean;
  status: 'assigned_preview_cue' | 'rejected' | 'cancelled';
  message: string;
  assignedToneId?: string;
}

export function requestGuardedRingtoneAssignment(
  tone: PluginAudioToneSpec,
  options: { userConfirmed: boolean; isAlarmChannelTarget: boolean }
): RingtoneCatalogAssignmentResult {
  if (options.isAlarmChannelTarget) {
    return {
      ok: false,
      status: 'rejected',
      message: 'Blocked: Protected AlarmChannelManager & Direct Boot alarm channels cannot be overridden by plugins.',
    };
  }
  if (tone.channelIsolation !== 'NON_ALARM_MEDIA_ONLY') {
    return {
      ok: false,
      status: 'rejected',
      message: 'Tone does not enforce NON_ALARM_MEDIA_ONLY channel isolation.',
    };
  }
  if (!options.userConfirmed) {
    return {
      ok: false,
      status: 'cancelled',
      message: 'Explicit user confirmation required before changing mindfulness cue tone.',
    };
  }
  return {
    ok: true,
    status: 'assigned_preview_cue',
    message: `Assigned '${tone.label}' as optional mindfulness/timer cue (non-alarm media channel).`,
    assignedToneId: tone.toneId,
  };
}

export function previewAudioToneSafe(tone: PluginAudioToneSpec): boolean {
  if (typeof window === 'undefined') return false;
  const AudioCtx =
    window.AudioContext ||
    (window as unknown as { webkitAudioContext?: typeof AudioContext }).webkitAudioContext;
  if (!AudioCtx) return false;
  try {
    const ctx = new AudioCtx();
    const now = ctx.currentTime;
    const stepDur = Math.max(0.15, Math.min(0.8, tone.durationMs / 1000 / Math.max(1, tone.frequenciesHz.length)));
    tone.frequenciesHz.forEach((freq, idx) => {
      const osc = ctx.createOscillator();
      const gain = ctx.createGain();
      osc.type = tone.waveform;
      osc.frequency.setValueAtTime(Math.max(110, Math.min(1760, freq)), now + idx * stepDur * 0.7);
      gain.gain.setValueAtTime(0.001, now + idx * stepDur * 0.7);
      gain.gain.exponentialRampToValueAtTime(Math.min(0.35, tone.gainCap), now + idx * stepDur * 0.7 + 0.04);
      gain.gain.exponentialRampToValueAtTime(0.001, now + idx * stepDur * 0.7 + stepDur);
      osc.connect(gain);
      gain.connect(ctx.destination);
      osc.start(now + idx * stepDur * 0.7);
      osc.stop(now + idx * stepDur * 0.7 + stepDur + 0.02);
    });
    return true;
  } catch {
    return false;
  }
}

export function validateAppearancePackBundle(
  bundle: PluginAppearancePackBundle | undefined
): { valid: boolean; issues: string[] } {
  if (!bundle) return { valid: true, issues: [] };
  const issues: string[] = [];
  if (bundle.themePack) {
    const audit = auditAndApplyThemePack(bundle.themePack);
    if (!audit.valid) {
      issues.push(...audit.failingReasons);
    }
  }
  if (bundle.fontPack) {
    const f = validateFontPack(bundle.fontPack);
    if (!f.valid) issues.push(...f.issues);
  }
  if (bundle.motionPack) {
    const m = resolveEffectiveMotion(bundle.motionPack, false);
    if (m.validationIssues.length > 0) issues.push(...m.validationIssues);
  }
  if (bundle.audioPack) {
    const a = validateAudioPack(bundle.audioPack);
    if (!a.valid) issues.push(...a.issues);
  }
  for (const w of bundle.watchCatalog || []) {
    if (w.syncStatus !== 'PREVIEW_ONLY_NO_WEARABLE_SDK') {
      issues.push(`Watch preset '${w.dialId}' must declare syncStatus = PREVIEW_ONLY_NO_WEARABLE_SDK.`);
    }
  }
  return { valid: issues.length === 0, issues };
}

export function applyAppearancePackCssVariables(params: {
  themePack?: PluginThemePack | null;
  fontPack?: PluginFontPack | null;
  motionPack?: PluginMotionPack | null;
  isDarkTheme: boolean;
  hostReducedMotion: boolean;
}): { themeAudit?: ThemePackAuditReport; appliedMotionMs: number } {
  if (typeof document === 'undefined') {
    return { appliedMotionMs: 0 };
  }
  const root = document.documentElement;
  const body = document.body;
  const themeKeys = [
    '--bg',
    '--surface',
    '--surface-raised',
    '--surface-sunken',
    '--text',
    '--text-2',
    '--primary',
    '--on-primary',
    '--ember',
    '--ember-text',
    '--line',
    '--bg-canvas',
    '--surface-card',
    '--surface-card-warm',
    '--text-primary',
    '--text-secondary',
    '--accent-primary',
    '--accent-amber',
  ] as const;

  let themeAudit: ThemePackAuditReport | undefined;
  if (params.themePack) {
    themeAudit = auditAndApplyThemePack(params.themePack);
    const palette = params.isDarkTheme
      ? themeAudit.effectivePack.dark
      : themeAudit.effectivePack.light;
    const entries: Array<[string, string]> = [
      ['--bg', palette.bg],
      ['--surface', palette.surface],
      ['--surface-raised', palette.surface],
      ['--surface-sunken', palette.surfaceSunken],
      ['--text', palette.text],
      ['--text-2', palette.text2],
      ['--primary', palette.primary],
      ['--on-primary', palette.onPrimary],
      ['--ember', palette.ember],
      ['--ember-text', palette.emberText],
      ['--line', palette.line],
      ['--bg-canvas', palette.bg],
      ['--surface-card', palette.surface],
      ['--surface-card-warm', palette.surfaceSunken],
      ['--text-primary', palette.text],
      ['--text-secondary', palette.text2],
      ['--accent-primary', palette.primary],
      ['--accent-amber', palette.emberText],
    ];
    for (const [k, v] of entries) {
      root.style.setProperty(k, v);
      body.style.setProperty(k, v);
    }
  } else if (params.themePack === null) {
    for (const k of themeKeys) {
      root.style.removeProperty(k);
      body.style.removeProperty(k);
    }
  }

  if (params.fontPack) {
    const checked = validateFontPack(params.fontPack).normalizedPack;
    const bodyStack = ALLOWLISTED_FONT_STACKS[checked.bodyFont].cssFamily;
    root.style.setProperty('--plugin-body-font', bodyStack);
    body.style.fontFamily = bodyStack;
    root.style.fontSize = `${Math.round(checked.scaleFactor * 16)}px`;
  } else {
    root.style.removeProperty('--plugin-body-font');
    body.style.fontFamily = '';
    root.style.fontSize = '';
  }

  const resolvedMotion = params.motionPack
    ? resolveEffectiveMotion(params.motionPack, params.hostReducedMotion)
    : {
        effectiveDurationMs: params.hostReducedMotion ? 0 : 150,
        easing: 'ease-out',
        motionMode: 'bounded_compositor' as const,
        validationIssues: [],
      };
  root.style.setProperty('--plugin-motion-ms', `${resolvedMotion.effectiveDurationMs}ms`);
  body.dataset.reducedMotion = String(
    params.hostReducedMotion || resolvedMotion.effectiveDurationMs === 0
  );
  return { themeAudit, appliedMotionMs: resolvedMotion.effectiveDurationMs };
}

export interface DiscoveredAppearanceEntry<T> {
  item: T;
  sourcePluginId: string;
  sourceDisplayName: string;
  passedWcagAa?: boolean;
}

export interface DiscoveredAppearanceCatalog {
  themePacks: DiscoveredAppearanceEntry<PluginThemePack>[];
  fontPacks: DiscoveredAppearanceEntry<PluginFontPack>[];
  motionPacks: DiscoveredAppearanceEntry<PluginMotionPack>[];
  audioPacks: DiscoveredAppearanceEntry<PluginAudioPack>[];
  watchDials: DiscoveredAppearanceEntry<WatchDialPreset>[];
}

export function discoverInstalledAppearanceCatalog(
  store: IsolatedPluginStore
): DiscoveredAppearanceCatalog {
  const themePacks: DiscoveredAppearanceEntry<PluginThemePack>[] = BUILTIN_THEME_PACKS.map((p) => ({
    item: p,
    sourcePluginId: 'host.builtin',
    sourceDisplayName: 'Cairn Built-In',
    passedWcagAa: true,
  }));
  const fontPacks: DiscoveredAppearanceEntry<PluginFontPack>[] = BUILTIN_FONT_PACKS.map((p) => ({
    item: p,
    sourcePluginId: 'host.builtin',
    sourceDisplayName: 'Cairn Built-In',
  }));
  const motionPacks: DiscoveredAppearanceEntry<PluginMotionPack>[] = BUILTIN_MOTION_PACKS.map((p) => ({
    item: p,
    sourcePluginId: 'host.builtin',
    sourceDisplayName: 'Cairn Built-In',
  }));
  const audioPacks: DiscoveredAppearanceEntry<PluginAudioPack>[] = [
    {
      item: BUILTIN_AUDIO_PACK,
      sourcePluginId: 'host.builtin',
      sourceDisplayName: 'Cairn Built-In',
    },
  ];
  const watchDials: DiscoveredAppearanceEntry<WatchDialPreset>[] = BUILTIN_WATCH_DIAL_CATALOG.map((d) => ({
    item: d,
    sourcePluginId: 'host.builtin',
    sourceDisplayName: 'Cairn Built-In',
  }));

  const registry = store.loadRegistrySafe();
  for (const rec of registry.plugins) {
    if (rec.lifecycleState !== 'enabled') continue;
    const loaded = store.loadActivePackage(rec.pluginId);
    if (!loaded.ok) continue;
    const pack = loaded.bundle.document.appearancePack;
    if (!pack) continue;
    const caps = new Set(rec.approvedCapabilities);

    if (pack.themePack && caps.has('plugin.appearance.themePack')) {
      const audit = auditAndApplyThemePack(pack.themePack);
      if (audit.valid) {
        const idx = themePacks.findIndex((e) => e.item.packId === pack.themePack!.packId);
        const entry: DiscoveredAppearanceEntry<PluginThemePack> = {
          item: pack.themePack,
          sourcePluginId: rec.pluginId,
          sourceDisplayName: rec.displayName,
          passedWcagAa: true,
        };
        if (idx >= 0) themePacks[idx] = entry;
        else themePacks.push(entry);
      }
    }

    if (pack.fontPack && caps.has('plugin.appearance.fontPack')) {
      const fontCheck = validateFontPack(pack.fontPack);
      if (fontCheck.valid) {
        const idx = fontPacks.findIndex((e) => e.item.packId === fontCheck.normalizedPack.packId);
        const entry: DiscoveredAppearanceEntry<PluginFontPack> = {
          item: fontCheck.normalizedPack,
          sourcePluginId: rec.pluginId,
          sourceDisplayName: rec.displayName,
        };
        if (idx >= 0) fontPacks[idx] = entry;
        else fontPacks.push(entry);
      }
    }

    if (pack.motionPack && caps.has('plugin.appearance.motionPack')) {
      const motionCheck = resolveEffectiveMotion(pack.motionPack, false);
      if (motionCheck.validationIssues.length === 0) {
        const idx = motionPacks.findIndex((e) => e.item.packId === pack.motionPack!.packId);
        const entry: DiscoveredAppearanceEntry<PluginMotionPack> = {
          item: pack.motionPack,
          sourcePluginId: rec.pluginId,
          sourceDisplayName: rec.displayName,
        };
        if (idx >= 0) motionPacks[idx] = entry;
        else motionPacks.push(entry);
      }
    }

    if (pack.audioPack && (caps.has('plugin.media.audioPack') || caps.has('plugin.media.ringtoneCatalog'))) {
      const audioCheck = validateAudioPack(pack.audioPack);
      if (audioCheck.valid) {
        const idx = audioPacks.findIndex((e) => e.item.packId === pack.audioPack!.packId);
        const entry: DiscoveredAppearanceEntry<PluginAudioPack> = {
          item: pack.audioPack,
          sourcePluginId: rec.pluginId,
          sourceDisplayName: rec.displayName,
        };
        if (idx >= 0) audioPacks[idx] = entry;
        else audioPacks.push(entry);
      }
    }

    if (
      Array.isArray(pack.watchCatalog) &&
      (caps.has('plugin.appearance.watchCatalog') || caps.has('plugin.watch.companionPreview'))
    ) {
      for (const dial of pack.watchCatalog) {
        if (dial.syncStatus !== 'PREVIEW_ONLY_NO_WEARABLE_SDK') continue;
        const idx = watchDials.findIndex((e) => e.item.dialId === dial.dialId);
        const entry: DiscoveredAppearanceEntry<WatchDialPreset> = {
          item: dial,
          sourcePluginId: rec.pluginId,
          sourceDisplayName: rec.displayName,
        };
        if (idx >= 0) watchDials[idx] = entry;
        else watchDials.push(entry);
      }
    }
  }

  return {
    themePacks,
    fontPacks,
    motionPacks,
    audioPacks,
    watchDials,
  };
}

export interface WatchDialProjectionSummary {
  dialId: string;
  dialName: string;
  primaryMetric: string;
  progressPercent: number;
  nextWindowText: string;
  energyModeLabel: string;
  showsHabitRatio: boolean;
  showsNextBlockWindow: boolean;
  syncStatus: WatchDialPreset['syncStatus'];
}

export function formatWatchDialProjectionSummary(
  dial: WatchDialPreset,
  todayProj: TodaySummaryProjection,
  timeBlockProj: TimeBlockSummaryProjection
): WatchDialProjectionSummary {
  const total = Math.max(0, todayProj.totalHabitsCount);
  const completed = Math.max(0, Math.min(total, todayProj.completedHabitsCount));
  const progressPercent = total > 0 ? Math.round((completed / total) * 100) : 0;
  const primaryMetric = dial.showsHabitRatio
    ? `${completed}/${total} habits`
    : `${timeBlockProj.completedMinutesTotal}/${timeBlockProj.plannedMinutesTotal} min`;
  return {
    dialId: dial.dialId,
    dialName: dial.name,
    primaryMetric,
    progressPercent,
    nextWindowText: dial.showsNextBlockWindow
      ? timeBlockProj.nextWindowLabel
      : 'Preview dial focus only',
    energyModeLabel: todayProj.energyMode === 'low_energy' ? 'Low-Energy' : 'Standard',
    showsHabitRatio: dial.showsHabitRatio,
    showsNextBlockWindow: dial.showsNextBlockWindow,
    syncStatus: dial.syncStatus,
  };
}
