import type { InterfaceStylePreset, LayoutDensity, ThemePersonalizationSettings } from '../types';

export interface StylePresetDefinition {
  id: InterfaceStylePreset;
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

export const STYLE_PRESETS: Record<InterfaceStylePreset, StylePresetDefinition> = {
  modern_glass: {
    id: 'modern_glass',
    name: 'Modern Glass OS',
    description: 'Translucent layers, slate canvas, subtle neon glows, and backdrop blurs.',
    cardBg: 'bg-[#1B221C]/90 backdrop-blur-md light:bg-white/90 light:shadow-md',
    cardBorder: 'border border-[#283329] light:border-[#E2E8DF]',
    cardShadow: 'shadow-xl shadow-black/20 light:shadow-slate-200/50',
    accentColor: '#87A96B',
    accentText: 'text-[#87A96B] light:text-[#3D7D62]',
    accentBorder: 'border-[#87A96B] light:border-[#3D7D62]',
    canvasBg: 'bg-[#121513] light:bg-[#F6F8F5]',
    primaryButton: 'bg-[#87A96B] hover:bg-[#76975A] text-[#121413] font-bold shadow-lg shadow-[#87A96B]/20 light:bg-[#3D7D62] light:hover:bg-[#2D6A4F] light:text-white',
    secondaryButton: 'bg-[#1B221C] border border-[#283329] text-[#F4F7F2] hover:border-[#87A96B] light:bg-[#F0F4ED] light:border-[#E2E8DF] light:text-[#171D18]',
    headerStyle: 'bg-[#121513]/90 backdrop-blur-lg border-b border-[#283329] light:bg-[#F6F8F5]/90 light:border-[#E2E8DF]',
    fontDisplay: 'font-black tracking-tight',
    fontBody: 'font-normal'
  },
  clean_minimal: {
    id: 'clean_minimal',
    name: 'Clean Minimalist',
    description: 'High contrast, pure dark slate surfaces, razor-thin borders, and zero clutter.',
    cardBg: 'bg-[#161B14]',
    cardBorder: 'border border-[#232B20]',
    cardShadow: 'shadow-none',
    accentColor: '#A3C287',
    accentText: 'text-[#A3C287]',
    accentBorder: 'border-[#A3C287]',
    canvasBg: 'bg-[#0E120D]',
    primaryButton: 'bg-[#A3C287] hover:bg-[#8FAE73] text-[#0E120D] font-bold',
    secondaryButton: 'bg-[#161B14] border border-[#232B20] text-[#E0E6DC] hover:border-[#A3C287]',
    headerStyle: 'bg-[#0E120D] border-b border-[#232B20]',
    fontDisplay: 'font-bold tracking-normal',
    fontBody: 'font-normal'
  },
  material_sanctuary: {
    id: 'material_sanctuary',
    name: 'Material Sanctuary',
    description: 'Warm organic tones, soft elevation shadows, and calming tactile depth.',
    cardBg: 'bg-[#22291E]',
    cardBorder: 'border border-[#384333]',
    cardShadow: 'shadow-lg shadow-black/30',
    accentColor: '#95B878',
    accentText: 'text-[#95B878]',
    accentBorder: 'border-[#95B878]',
    canvasBg: 'bg-[#191F16]',
    primaryButton: 'bg-[#95B878] hover:bg-[#83A666] text-[#121413] font-bold rounded-2xl shadow-md',
    secondaryButton: 'bg-[#22291E] border border-[#384333] text-[#F4F7F2] rounded-2xl hover:border-[#95B878]',
    headerStyle: 'bg-[#191F16] border-b border-[#384333] shadow-sm',
    fontDisplay: 'font-black tracking-tight',
    fontBody: 'font-medium'
  },
  deep_editorial: {
    id: 'deep_editorial',
    name: 'Deep Editorial',
    description: 'Rich espresso undertones, elegant serif headings, and warm parchment accents.',
    cardBg: 'bg-[#24221C]',
    cardBorder: 'border border-[#38342C]',
    cardShadow: 'shadow-md shadow-black/25',
    accentColor: '#D4A373',
    accentText: 'text-[#D4A373]',
    accentBorder: 'border-[#D4A373]',
    canvasBg: 'bg-[#1A1814]',
    primaryButton: 'bg-[#D4A373] hover:bg-[#C29161] text-[#1A1814] font-bold shadow-md',
    secondaryButton: 'bg-[#24221C] border border-[#38342C] text-[#F3EFE6] hover:border-[#D4A373]',
    headerStyle: 'bg-[#1A1814] border-b border-[#38342C]',
    fontDisplay: 'font-black tracking-tight',
    fontBody: 'font-serif'
  },
  compact_productivity: {
    id: 'compact_productivity',
    name: 'Compact Productivity',
    description: 'High information density, condensed vertical rhythm, and sharp borders.',
    cardBg: 'bg-[#1C2219]',
    cardBorder: 'border border-[#2C3627]',
    cardShadow: 'shadow-sm',
    accentColor: '#7AA35E',
    accentText: 'text-[#7AA35E]',
    accentBorder: 'border-[#7AA35E]',
    canvasBg: 'bg-[#141A12]',
    primaryButton: 'bg-[#7AA35E] hover:bg-[#68914C] text-[#121413] font-bold text-xs py-1.5 px-3',
    secondaryButton: 'bg-[#1C2219] border border-[#2C3627] text-[#E4EDE0] text-xs py-1.5 px-3 hover:border-[#7AA35E]',
    headerStyle: 'bg-[#141A12] border-b border-[#2C3627]',
    fontDisplay: 'font-black tracking-tight',
    fontBody: 'font-mono text-xs'
  }
};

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
    itemSpacing: 'gap-5',
    minTouchSize: 'min-h-[48px] min-w-[48px]'
  },
  comfortable: {
    id: 'comfortable',
    name: 'Comfortable Balanced',
    cardPadding: 'p-4',
    itemSpacing: 'gap-3.5',
    minTouchSize: 'min-h-[44px] min-w-[44px]'
  },
  compact: {
    id: 'compact',
    name: 'Compact High-Density',
    cardPadding: 'p-3',
    itemSpacing: 'gap-2',
    minTouchSize: 'min-h-[40px] min-w-[40px]'
  }
};

/**
 * Resolves active design styling classes for any screen, honoring global presets
 * and optional per-screen overrides without duplicating view code.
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

  const activePresetKey =
    (screenKey && settings?.screenOverrides?.[screenKey]?.preset) ||
    settings?.activePreset ||
    (settings as any)?.preset ||
    'modern_glass';

  const activeDensityKey =
    (screenKey && settings?.screenOverrides?.[screenKey]?.density) ||
    settings?.layoutDensity ||
    (settings as any)?.density ||
    'comfortable';

  const preset = STYLE_PRESETS[activePresetKey as InterfaceStylePreset] || STYLE_PRESETS.modern_glass;
  const density = DENSITY_SETTINGS[activeDensityKey as LayoutDensity] || DENSITY_SETTINGS.comfortable;

  let radiusClass = 'rounded-2xl';
  if (settings?.borderRadiusFactor !== undefined) {
    if (settings.borderRadiusFactor === 0) radiusClass = 'rounded-none';
    else if (settings.borderRadiusFactor < 0.6) radiusClass = 'rounded-md';
    else if (settings.borderRadiusFactor > 1.2) radiusClass = 'rounded-3xl';
  }

  return {
    preset,
    density,
    radiusClass
  };
}
