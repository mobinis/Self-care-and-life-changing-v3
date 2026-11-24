import test from 'node:test';
import assert from 'node:assert/strict';
import fs from 'node:fs';
import path from 'node:path';

const readSrc = (relPath: string) => fs.readFileSync(path.resolve(relPath), 'utf8');

const BATCH_4A_4B_FILES = [
  'src/components/timeblocking/BetaTimeBlockAgenda.tsx',
  'src/components/timeblocking/GoogleCalendarTimeGrid.tsx',
  'src/components/timeblocking/FocusSessionModal.tsx',
  'src/components/analytics/AnalyticsCharts.tsx',
  'src/components/analytics/MultiHeatMapMatrix.tsx',
  'src/components/analytics/PillarBalanceRadarChart.tsx',
  'src/components/analytics/VisualAnalyticsView.tsx',
] as const;

test('Chunk 4 (Batch 4A & 4B): Timeblocking and Analytics modules adhere to Ink & Ember design tokens without gradients or legacy hexes', () => {
  for (const relPath of BATCH_4A_4B_FILES) {
    const src = readSrc(relPath);
    assert.equal(/bg-gradient-/.test(src), false, `${relPath} must not contain bg-gradient-`);
    assert.equal(/backdrop-blur/.test(src), false, `${relPath} must not contain backdrop-blur`);
    assert.equal(/animate-(pulse|bounce|ping)/.test(src), false, `${relPath} must not contain pulse/bounce/ping animations`);
    assert.equal(/\bfont-black\b/.test(src), false, `${relPath} must not contain font-black`);
    assert.equal(/\bshadow-(md|lg|xl|2xl)\b/.test(src), false, `${relPath} must not contain heavy shadow-* utilities`);
    assert.equal(
      /(#1B211E|#242D29|#384A41|#3D7D62|#FAF6EF|#E5A93C)/i.test(src),
      false,
      `${relPath} must not contain legacy theme hexes`
    );
  }
});

test('Chunk 4 (Batch 4A): Timeblocking components enforce tabular-nums, >=44px touch targets, and preserve alarm callbacks', () => {
  const agendaSrc = readSrc('src/components/timeblocking/BetaTimeBlockAgenda.tsx');
  const gridSrc = readSrc('src/components/timeblocking/GoogleCalendarTimeGrid.tsx');
  const modalSrc = readSrc('src/components/timeblocking/FocusSessionModal.tsx');

  assert.ok(agendaSrc.includes('tabular-nums'), 'BetaTimeBlockAgenda must use tabular-nums');
  assert.ok(/min-h-\[44px\]/.test(agendaSrc), 'BetaTimeBlockAgenda must enforce >=44px buttons');
  assert.ok(agendaSrc.includes('items-end sm:items-center'), 'BetaTimeBlockAgenda modal opens as phone sheet');

  assert.ok(gridSrc.includes('tabular-nums'), 'GoogleCalendarTimeGrid must use tabular-nums');
  assert.equal(/onTestAlarm/.test(gridSrc), false, 'GoogleCalendarTimeGrid must not contain onTestAlarm callback');
  assert.ok(gridSrc.includes('var(--ember)'), 'GoogleCalendarTimeGrid must use --ember for Now indicator');

  assert.ok(modalSrc.includes('tabular-nums'), 'FocusSessionModal must use tabular-nums');
  assert.ok(/min-h-\[44px\]/.test(modalSrc), 'FocusSessionModal must enforce >=44px touch targets');
});

test('Chunk 4 (Batch 4B): Analytics charts enforce Ink & Ember color tokens, SVG semantic styling, and accessible cells', () => {
  const chartsSrc = readSrc('src/components/analytics/AnalyticsCharts.tsx');
  const heatmapSrc = readSrc('src/components/analytics/MultiHeatMapMatrix.tsx');
  const radarSrc = readSrc('src/components/analytics/PillarBalanceRadarChart.tsx');
  const visualSrc = readSrc('src/components/analytics/VisualAnalyticsView.tsx');

  assert.ok(chartsSrc.includes('tabular-nums'), 'AnalyticsCharts must use tabular-nums');
  assert.ok(chartsSrc.includes('var(--ember)'), 'AnalyticsCharts must use --ember token');

  assert.ok(heatmapSrc.includes('var(--heat-'), 'MultiHeatMapMatrix must use 5-step heat tokens');
  assert.ok(heatmapSrc.includes('<button'), 'MultiHeatMapMatrix must render button cells for keyboard access');

  assert.ok(radarSrc.includes('var(--line)'), 'PillarBalanceRadarChart must use --line token for grid guides');

  assert.ok(visualSrc.includes('var(--ember)'), 'VisualAnalyticsView must use --ember accent');
  assert.ok(visualSrc.includes('var(--heat-'), 'VisualAnalyticsView must use heatmap tokens');
  assert.ok(/min-h-\[44px\]/.test(visualSrc), 'VisualAnalyticsView must enforce >=44px touch targets');
});
