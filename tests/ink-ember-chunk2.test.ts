import test from 'node:test';
import assert from 'node:assert/strict';
import fs from 'node:fs';
import path from 'node:path';

const readSrc = (relPath: string) => fs.readFileSync(path.resolve(relPath), 'utf8');

test('Chunk 2: HeaderBar uses calm 3-zone Ink & Ember layout without XP bar, rank, coins, streak, or UI emojis', () => {
  const src = readSrc('src/components/HeaderBar.tsx');
  assert.equal(src.includes('🪷'), false);
  assert.equal(src.includes('bg-gradient-'), false);
  assert.equal(src.includes('neededXp'), false);
  assert.equal(src.includes('dailyThreeStreak'), false);
  assert.equal(src.includes('coins'), false);
  assert.equal(src.includes('font-black'), false);
  assert.ok(/min-w-\[44px\] min-h-\[44px\]/.test(src));
});

test('Chunk 2: BottomNav uses flat surface, Ember active marker, and 56dp flat ink center + CTA', () => {
  const src = readSrc('src/components/BottomNav.tsx');
  assert.equal(src.includes('bg-gradient-'), false);
  assert.equal(src.includes('backdrop-blur'), false);
  assert.equal(src.includes('shadow-orange-'), false);
  assert.equal(src.includes('font-black'), false);
  assert.ok(src.includes('bg-[var(--primary)] text-[var(--on-primary)]'));
  assert.ok(src.includes('text-[var(--ember)]'));
  assert.ok(src.includes('w-14 h-14'));
});

test('Chunk 2: ActionSheet removes orange gradient, animate-pulse, Fast pill, and pastel icon boxes', () => {
  const src = readSrc('src/components/ActionSheet.tsx');
  assert.equal(src.includes('bg-gradient-'), false);
  assert.equal(src.includes('animate-pulse'), false);
  assert.equal(src.includes('shadow-orange-'), false);
  assert.equal(src.includes('backdrop-blur'), false);
  assert.equal(src.includes('font-black'), false);
  assert.ok(src.includes('bg-[var(--surface-raised)]'));
  assert.ok(src.includes('bg-[var(--primary)] text-[var(--on-primary)]'));
});

test('Chunk 2: StatsScreen renders Progression Card and flat Lucide segmented tabs without emojis', () => {
  const src = readSrc('src/screens/StatsScreen.tsx');
  assert.equal(/[🧭📊⏰]/.test(src), false);
  assert.equal(src.includes('font-black'), false);
  assert.ok(src.includes('Progression'));
  assert.ok(src.includes('tabular-nums'));
  assert.ok(src.includes('role="tab"'));
  assert.ok(src.includes('min-h-[44px]'));
});

test('Chunk 2: App.tsx & ThemePersonalizationManager wire phone/wide layout mode cleanly', () => {
  const appSrc = readSrc('src/App.tsx');
  const themeSrc = readSrc('src/components/settings/ThemePersonalizationManager.tsx');
  assert.ok(appSrc.includes('data-layout-mode={desktopLayoutMode}'));
  assert.ok(appSrc.includes('bg-[var(--surface-raised)]'));
  assert.equal(appSrc.includes('#B91C1C'), false);
  assert.ok(themeSrc.includes('Desktop Container Width'));
  assert.ok(themeSrc.includes("updateThemePersonalization({ desktopLayoutMode: opt.id })"));
  assert.equal(/[☀️🌱🚀⚡👑🪞]/.test(themeSrc), false);
});

test('Chunk 2: Common media pickers preserve >=44px targets and use Ink & Ember tokens without IndexedDB jargon', () => {
  const entitySrc = readSrc('src/components/common/EntityIcon.tsx');
  const iconSrc = readSrc('src/components/common/CustomIconField.tsx');
  const soundSrc = readSrc('src/components/common/CustomSoundField.tsx');
  const pickerSrc = readSrc('src/components/common/CustomMediaPicker.tsx');

  assert.ok(entitySrc.includes("from 'lucide-react'"));
  assert.ok(iconSrc.includes('Upload image'));
  assert.ok(soundSrc.includes('Upload audio'));
  assert.ok(soundSrc.includes('Remove custom sound'));
  assert.equal(/IndexedDB/.test(iconSrc), false);
  assert.equal(/IndexedDB/.test(soundSrc), false);
  assert.equal(/IndexedDB/.test(pickerSrc), false);
  assert.equal(/rose-500|amber-500/.test(iconSrc + soundSrc), false);
  assert.ok(/min-h-\[44px\]/.test(iconSrc));
  assert.ok(/min-h-\[44px\]/.test(soundSrc));
});
