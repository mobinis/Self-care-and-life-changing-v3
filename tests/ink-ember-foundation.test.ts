import { describe, it } from 'node:test';
import assert from 'node:assert/strict';
import fs from 'node:fs';
import path from 'node:path';

import {
  STYLE_PRESETS,
  normalizeStylePresetId,
  normalizeThemePersonalization,
} from '../src/styles/designTokens';
import { storagePersistence, STORAGE_VERSION } from '../src/services/storagePersistence';
import { SeedData } from '../src/data/seedData';

const ROOT = path.resolve(import.meta.dirname, '..');
const readFile = (rel: string) => fs.readFileSync(path.join(ROOT, rel), 'utf8');

describe('Chunk 0: Defect Cleanup Verification', () => {
  it('Orphaned FeynmanGuidedLoop.tsx stays deleted and unreferenced', () => {
    assert.equal(
      fs.existsSync(path.join(ROOT, 'src/components/knowledge/FeynmanGuidedLoop.tsx')),
      false,
      'FeynmanGuidedLoop.tsx must stay deleted'
    );
  });

  it('TodayScreen and ThingsILearnedView use inline two-step delete confirmation and never native confirm()', () => {
    const todaySrc = readFile('src/screens/TodayScreen.tsx');
    const learnedSrc = readFile('src/components/knowledge/ThingsILearnedView.tsx');

    assert.ok(todaySrc.includes('confirmDeleteHorizonId'), 'TodayScreen must use inline Horizon delete confirmation');
    assert.ok(learnedSrc.includes('confirmDeleteItemId'), 'ThingsILearnedView must use inline LearnedItem delete confirmation');
    assert.equal(/\bconfirm\s*\(/.test(todaySrc), false);
    assert.equal(/\bconfirm\s*\(/.test(learnedSrc), false);
    assert.equal(todaySrc.includes("Today's Practices"), true, 'Daily Habits should be unified under Today\'s Practices');
    assert.equal(todaySrc.includes('subGreeting'), false, 'Unused subGreeting should be removed');
  });

  it('Updated components maintain >=44px interactive touch targets', () => {
    const reflectSrc = readFile('src/screens/ReflectScreen.tsx');
    const learnedSrc = readFile('src/components/knowledge/ThingsILearnedView.tsx');
    const mindMapSrc = readFile('src/components/pillars/GlobalMindMapTree.tsx');
    const growthSrc = readFile('src/screens/GrowthScreen.tsx');

    assert.equal(reflectSrc.includes('min-h-[36px]'), false, 'ReflectScreen must not leave 36px sub-tabs/actions');
    assert.equal(reflectSrc.includes('min-h-[38px]'), false, 'ReflectScreen must not leave 38px submit buttons');
    assert.equal(/w-7 h-7 rounded-full border-2/.test(mindMapSrc), false, 'GlobalMindMapTree root swatches must use 44px wrapper');
    assert.equal(mindMapSrc.includes('min-h-[36px]'), false, 'GlobalMindMapTree must not leave 36px buttons');
    assert.equal(mindMapSrc.includes('min-h-[32px]'), false, 'GlobalMindMapTree must not leave 32px Details buttons');
    assert.equal(mindMapSrc.includes('w-8 h-8 rounded-full'), false, 'GlobalMindMapTree Close inspector must be >=44px');
    assert.ok(/min-h-\[44px\]/.test(learnedSrc));
    assert.ok(/min-h-\[44px\]/.test(growthSrc));
  });
});

describe('Chunk 1: Ink & Ember Token Foundation & Legacy Preset Migration', () => {
  it('Canonical DESIGN_TOKENS.md and index.html metadata align with Ink & Ember', () => {
    const docsPath = path.join(ROOT, 'docs/DESIGN_TOKENS.md');
    assert.equal(fs.existsSync(docsPath), true, 'docs/DESIGN_TOKENS.md must exist');
    const tokensDoc = fs.readFileSync(docsPath, 'utf8');
    assert.ok(tokensDoc.includes('#F6F5F2') && tokensDoc.includes('#0C0C0C') && tokensDoc.includes('#E4572E'));

    const indexHtml = readFile('index.html');
    assert.equal(indexHtml.includes('Plus Jakarta Sans'), false, 'External Google font bloat must be removed');
    assert.equal(indexHtml.includes('#FF7A30'), false, 'Legacy orange theme-color/selection must be removed');
    assert.equal(indexHtml.includes('habit mastery'), false, 'Hype meta description copy must be removed');
    assert.ok(indexHtml.includes('#F6F5F2'));
  });

  it('index.css and designTokens.ts define flat Ink & Ember surfaces with zero blur, gradients, or Georgia serif overrides', () => {
    const css = readFile('src/index.css');
    const tokensSrc = readFile('src/styles/designTokens.ts');

    assert.equal(css.includes('backdrop-filter'), false, 'index.css must remove backdrop-filter blur');
    assert.equal(css.includes('scale(1.012)'), false, 'index.css must remove hover scale bounce');
    assert.equal(css.includes('Georgia'), false, 'index.css must remove Georgia serif override');
    assert.equal(css.includes('#87A96B'), false, 'index.css must remove legacy sage green override');
    assert.ok(css.includes('--heat-0') && css.includes('--heat-4'));
    assert.ok(css.includes('--cat-body') && css.includes('--cat-people'));
    assert.ok(css.includes('tabular-nums'));

    assert.equal(Object.keys(STYLE_PRESETS).length, 3);
    assert.equal(/backdrop-blur|font-black|bg-gradient/.test(tokensSrc), false);
  });

  it('normalizeStylePresetId maps all 5 legacy presets to the 3 Ink & Ember presets', () => {
    assert.equal(normalizeStylePresetId('modern_glass'), 'ink_ember_default');
    assert.equal(normalizeStylePresetId('material_sanctuary'), 'ink_ember_default');
    assert.equal(normalizeStylePresetId('clean_minimal'), 'editorial_paper');
    assert.equal(normalizeStylePresetId('deep_editorial'), 'editorial_paper');
    assert.equal(normalizeStylePresetId('compact_productivity'), 'compact_grid');
    assert.equal(normalizeStylePresetId('ink_ember_default'), 'ink_ember_default');
    assert.equal(normalizeStylePresetId('editorial_paper'), 'editorial_paper');
    assert.equal(normalizeStylePresetId('compact_grid'), 'compact_grid');
    assert.equal(normalizeStylePresetId(undefined), 'ink_ember_default');
  });

  it('storagePersistence.ensureCompleteSchema and export/import migrate legacy presets idempotently without modifying state.ev', async () => {
    const legacyState = SeedData.createInitialState() as any;
    legacyState.v = 21;
    legacyState.ev = [{ t: 1700000000000, d: '2026-11-10', n: 'w', c: 1, x: 10 }];
    legacyState.themePersonalization = {
      activePreset: 'deep_editorial',
      preset: 'deep_editorial',
      layoutDensity: 'compact',
      accentColor: '#87A96B',
      screenOverrides: {
        workout: { preset: 'compact_productivity', density: 'compact' },
      },
    };

    const once = storagePersistence.ensureCompleteSchema(structuredClone(legacyState));
    const twice = storagePersistence.ensureCompleteSchema(structuredClone(once));

    assert.equal(once.v, STORAGE_VERSION);
    assert.deepEqual(once.themePersonalization, twice.themePersonalization);
    assert.equal(once.themePersonalization?.activePreset, 'editorial_paper');
    assert.equal(once.themePersonalization?.preset, 'editorial_paper');
    assert.equal(once.themePersonalization?.desktopLayoutMode, 'phone');
    assert.equal(once.themePersonalization?.screenOverrides?.workout?.preset, 'compact_grid');
    assert.deepEqual(once.ev, legacyState.ev, 'Existing completion history must remain untouched');

    const normalizedDirect = normalizeThemePersonalization({
      preset: 'material_sanctuary',
      desktopLayoutMode: 'wide',
      customAccentColor: '#D95D39',
    });
    assert.equal(normalizedDirect.preset, 'ink_ember_default');
    assert.equal(normalizedDirect.desktopLayoutMode, 'wide');
    assert.equal(normalizedDirect.customAccentColor, '#D95D39');
  });
});
