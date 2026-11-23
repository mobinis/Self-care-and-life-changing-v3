import type {
  CanonicalStylePresetId,
  InterfaceStylePreset,
  LayoutDensity,
  ThemePersonalizationSettings
} from '../types';

export interface StylePresetDefinition {
  id: CanonicalStylePresetId;
  name: string;
  description: string;
  cardBg: string;
  cardBorder: string;
  cardShadow: string;
  accentColor: string;
  accentText: string;
  accentBorder: string;
  canvasBg: string;
  primaryButton: string;
  secondaryButton: string;
  headerStyle: string;
  fontDisplay: string;
  fontBody: string;
}

export const STYLE_PRESETS: Record<CanonicalStylePresetId, StylePresetDefinition> = {
  ink_ember_default: {
    id: 'ink_ember_default',
    name: 'Ink & Ember Default',
    description: 'Warm stone paper in light mode, true charcoal ink in dark mode, with a single Ember marker.',
    cardBg: 'bg-surface',
    cardBorder: 'border border-line',
    cardShadow: 'shadow-none',
    accentColor: '#E4572E',
    accentText: 'text-ember-text',
    accentBorder: 'border-ember',
    canvasBg: 'bg-bg',
    primaryButton: 'bg-primary text-on-primary font-medium hover:opacity-90',
    secondaryButton: 'bg-surface border border-line text-text hover:border-line-strong',
    headerStyle: 'bg-surface border-b border-line',
    fontDisplay: 'font-medium tracking-tight',
    fontBody: 'font-normal'
  },
  editorial_paper: {
    id: 'editorial_paper',
    name: 'Editorial Paper',
    description: 'Quieter hairline surfaces, relaxed reading spacing, and restrained Ember emphasis.',
    cardBg: 'bg-surface',
    cardBorder: 'border border-line',
    cardShadow: 'shadow-none',
    accentColor: '#151515',
    accentText: 'text-text',
    accentBorder: 'border-line-strong',
    canvasBg: 'bg-bg',
    primaryButton: 'bg-primary text-on-primary font-medium hover:opacity-90',
    secondaryButton: 'bg-surface-sunken border border-line text-text hover:border-line-strong',
    headerStyle: 'bg-bg border-b border-line',
    fontDisplay: 'font-medium tracking-tight',
    fontBody: 'font-normal'
  },
  compact_grid: {
    id: 'compact_grid',
    name: 'Compact Grid',
    description: 'Tighter 4/8/12px vertical rhythm and crisp 8–10px corners for structured planning.',
    cardBg: 'bg-surface',
    cardBorder: 'border border-line-strong',
    cardShadow: 'shadow-none',
    accentColor: '#B33F1C',
    accentText: 'text-ember-text',
    accentBorder: 'border-ember',
    canvasBg: 'bg-bg',
    primaryButton: 'bg-primary text-on-primary font-medium text-xs py-2 px-3 hover:opacity-90',
    secondaryButton: 'bg-surface border border-line-strong text-text text-xs py-2 px-3 hover:border-outline',
    headerStyle: 'bg-surface border-b border-line-strong',
    fontDisplay: 'font-medium tracking-normal',
    fontBody: 'font-normal'
  }
};

export const LEGACY_PRESET_MAP: Record<string, CanonicalStylePresetId> = {
  ink_ember_default: 'ink_ember_default',
  editorial_paper: 'editorial_paper',
  compact_grid: 'compact_grid',
  modern_glass: 'ink_ember_default',
  material_sanctuary: 'ink_ember_default',
  clean_minimal: 'editorial_paper',
  deep_editorial: 'editorial_paper',
  compact_productivity: 'compact_grid'
};

export function normalizeStylePresetId(preset?: string | null): CanonicalStylePresetId {
  if (!preset || typeof preset !== 'string') return 'ink_ember_default';
  return LEGACY_PRESET_MAP[preset] || 'ink_ember_default';
}

export function normalizeThemePersonalization(
  settings?: Partial<ThemePersonalizationSettings> | null
): ThemePersonalizationSettings {
  const rawPreset = settings?.preset || settings?.activePreset;
  const canonicalPreset = normalizeStylePresetId(rawPreset);
  const rawDensity = settings?.density || settings?.layoutDensity;
  const canonicalDensity: LayoutDensity =
    rawDensity === 'spacious' || rawDensity === 'compact' || rawDensity === 'comfortable'
      ? rawDensity
      : 'comfortable';

  const normalizedOverrides: Record<string, { preset?: CanonicalStylePresetId; density?: LayoutDensity }> = {};
  if (settings?.screenOverrides && typeof settings.screenOverrides === 'object') {
    for (const [screenId, override] of Object.entries(settings.screenOverrides)) {
      if (!override || typeof override !== 'object') continue;
      normalizedOverrides[screenId] = {
        ...(override.preset ? { preset: normalizeStylePresetId(override.preset) } : {}),
        ...(override.density ? { density: override.density } : {})
      };
    }
  }

  const rawAccent = settings?.accentColor;
  const accentColor =
    !rawAccent || rawAccent === '#87A96B' || rawAccent === '#4A6B53'
      ? STYLE_PRESETS[canonicalPreset].accentColor
      : rawAccent;

  return {
    activePreset: canonicalPreset,
    preset: canonicalPreset,
    layoutDensity: canonicalDensity,
    density: canonicalDensity,
    desktopLayoutMode: settings?.desktopLayoutMode === 'wide' ? 'wide' : 'phone',
    accentColor,
    customAccentColor: settings?.customAccentColor ?? null,
    borderRadiusFactor: typeof settings?.borderRadiusFactor === 'number' ? settings.borderRadiusFactor : 1.0,
    reducedMotion: Boolean(settings?.reducedMotion),
    soundTunePreference: settings?.soundTunePreference || 'calm_bell',
    enableHaptics: settings?.enableHaptics ?? true,
    enablePersistentAlarmOverlay: settings?.enablePersistentAlarmOverlay ?? true,
    screenOverrides: normalizedOverrides
  };
}

export const DENSITY_SETTINGS: Record<LayoutDensity, {
  id: LayoutDensity;
  name: string;
  cardPadding: string;
  itemSpacing: string;
  minTouchSize: string;
}> = {
  spacious: {
    id: 'spacious',
    name: 'Spacious & Relaxed',
    cardPadding: 'p-6',
    itemSpacing: 'gap-4',
    minTouchSize: 'min-h-[48px] min-w-[48px]'
  },
  comfortable: {
    id: 'comfortable',
    name: 'Balanced Default',
    cardPadding: 'p-4',
    itemSpacing: 'gap-3',
    minTouchSize: 'min-h-[44px] min-w-[44px]'
  },
  compact: {
    id: 'compact',
    name: 'Compact High-Density',
    cardPadding: 'p-3',
    itemSpacing: 'gap-2',
    minTouchSize: 'min-h-[44px] min-w-[44px]'
  }
};

/**
 * Resolves active design styling classes for any screen, honoring global presets
 * and optional per-screen overrides while seamlessly migrating legacy preset IDs.
 */
export function resolveScreenStyle(
  first?: ThemePersonalizationSettings | string,
  second?: ThemePersonalizationSettings | string
): {
  preset: StylePresetDefinition;
  density: { id: LayoutDensity; name: string; cardPadding: string; itemSpacing: string; minTouchSize: string };
  radiusClass: string;
} {
  let settings: ThemePersonalizationSettings | undefined;
  let screenKey: string | undefined;

  if (typeof first === 'string') {
    screenKey = first;
    settings = typeof second === 'object' ? second : undefined;
  } else {
    settings = typeof first === 'object' ? first : undefined;
    screenKey = typeof second === 'string' ? second : undefined;
  }

  const rawPresetKey: InterfaceStylePreset | undefined =
    (screenKey && settings?.screenOverrides?.[screenKey]?.preset) ||
    settings?.activePreset ||
    settings?.preset;

  const activePresetKey = normalizeStylePresetId(rawPresetKey);

  const activeDensityKey =
    (screenKey && settings?.screenOverrides?.[screenKey]?.density) ||
    settings?.layoutDensity ||
    settings?.density ||
    'comfortable';

  const preset = STYLE_PRESETS[activePresetKey] || STYLE_PRESETS.ink_ember_default;
  const density = DENSITY_SETTINGS[activeDensityKey as LayoutDensity] || DENSITY_SETTINGS.comfortable;

  let radiusClass = activePresetKey === 'compact_grid' ? 'rounded-[10px]' : 'rounded-xl';
  if (settings?.borderRadiusFactor !== undefined) {
    if (settings.borderRadiusFactor === 0) radiusClass = 'rounded-none';
    else if (settings.borderRadiusFactor < 0.6) radiusClass = 'rounded-lg';
    else if (settings.borderRadiusFactor > 1.2) radiusClass = 'rounded-2xl';
  }

  return {
    preset,
    density,
    radiusClass
  };
}
