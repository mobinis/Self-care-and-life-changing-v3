import test from 'node:test';
import assert from 'node:assert/strict';
import fs from 'node:fs';
import path from 'node:path';

function parseBlockVars(css: string, selector: string): Record<string, string> {
  const escaped = selector.replace(/[.*+?^${}()|[\]\\]/g, '\\$&');
  const match = css.match(new RegExp(`${escaped}\\s*\\{([\\s\\S]*?)\\}`));
  assert.ok(match, `Expected CSS block for ${selector}`);
  const vars: Record<string, string> = {};
  for (const m of match[1].matchAll(/(--[a-z0-9-]+)\s*:\s*([^;]+);/gi)) {
    vars[m[1]] = m[2].trim();
  }
  return vars;
}

function relativeLuminance(hex: string): number {
  const clean = hex.replace('#', '');
  const full = clean.length === 3 ? clean.split('').map((c) => c + c).join('') : clean;
  const r = parseInt(full.slice(0, 2), 16) / 255;
  const g = parseInt(full.slice(2, 4), 16) / 255;
  const b = parseInt(full.slice(4, 6), 16) / 255;
  const toLinear = (c: number) => (c <= 0.03928 ? c / 12.92 : Math.pow((c + 0.055) / 1.055, 2.4));
  return 0.2126 * toLinear(r) + 0.7152 * toLinear(g) + 0.0722 * toLinear(b);
}

function contrastRatio(fg: string, bg: string): number {
  const l1 = relativeLuminance(fg);
  const l2 = relativeLuminance(bg);
  return (Math.max(l1, l2) + 0.05) / (Math.min(l1, l2) + 0.05);
}

const cssPath = path.resolve(process.cwd(), 'src/index.css');
const css = fs.readFileSync(cssPath, 'utf8');
const light = parseBlockVars(css, ':root');
const dark = parseBlockVars(css, '.dark');

const REQUIRED_TOKENS = [
  '--bg',
  '--surface',
  '--surface-raised',
  '--surface-sunken',
  '--line',
  '--line-strong',
  '--text',
  '--text-2',
  '--text-3',
  '--primary',
  '--on-primary',
  '--ember',
  '--on-ember',
  '--ember-text',
  '--ember-soft',
  '--ok',
  '--ok-soft',
  '--warn',
  '--warn-soft',
  '--danger',
  '--danger-soft',
  '--info',
  '--info-soft',
  '--focus',
  '--selection',
  '--selection-soft',
  '--canopy',
  '--canopy-soft',
];

test('design tokens: light and dark define full canonical semantic set', () => {
  for (const token of REQUIRED_TOKENS) {
    assert.ok(light[token], `Missing light token ${token}`);
    assert.ok(dark[token], `Missing dark token ${token}`);
  }
});

test('design tokens: light theme meets WCAG AA contrast ratios', () => {
  const pairs: Array<[string, string, string, number]> = [
    ['text/bg', light['--text'], light['--bg'], 4.5],
    ['text/surface', light['--text'], light['--surface'], 4.5],
    ['text-2/surface', light['--text-2'], light['--surface'], 4.5],
    ['text-3/surface', light['--text-3'], light['--surface'], 4.5],
    ['on-primary/primary', light['--on-primary'], light['--primary'], 4.5],
    ['on-ember/ember', light['--on-ember'], light['--ember'], 4.5],
    ['ember-text/surface', light['--ember-text'], light['--surface'], 4.5],
    ['ok/ok-soft', light['--ok'], light['--ok-soft'], 4.5],
    ['warn/warn-soft', light['--warn'], light['--warn-soft'], 4.5],
    ['danger/danger-soft', light['--danger'], light['--danger-soft'], 4.5],
    ['info/info-soft', light['--info'], light['--info-soft'], 4.5],
    ['selection/selection-soft', light['--selection'], light['--selection-soft'], 4.5],
    ['canopy/canopy-soft', light['--canopy'], light['--canopy-soft'], 4.5],
    ['focus/surface UI', light['--focus'], light['--surface'], 3.0],
  ];
  for (const [label, fg, bg, min] of pairs) {
    const ratio = contrastRatio(fg, bg);
    assert.ok(ratio >= min, `Light ${label}: ${ratio.toFixed(2)} < ${min}`);
  }
});

test('design tokens: dark theme meets WCAG AA contrast ratios', () => {
  const pairs: Array<[string, string, string, number]> = [
    ['text/bg', dark['--text'], dark['--bg'], 4.5],
    ['text/surface', dark['--text'], dark['--surface'], 4.5],
    ['text-2/surface', dark['--text-2'], dark['--surface'], 4.5],
    ['text-3/surface', dark['--text-3'], dark['--surface'], 4.5],
    ['on-primary/primary', dark['--on-primary'], dark['--primary'], 4.5],
    ['on-ember/ember', dark['--on-ember'], dark['--ember'], 4.5],
    ['ember-text/surface', dark['--ember-text'], dark['--surface'], 4.5],
    ['ok/ok-soft', dark['--ok'], dark['--ok-soft'], 4.5],
    ['warn/warn-soft', dark['--warn'], dark['--warn-soft'], 4.5],
    ['danger/danger-soft', dark['--danger'], dark['--danger-soft'], 4.5],
    ['info/info-soft', dark['--info'], dark['--info-soft'], 4.5],
    ['selection/selection-soft', dark['--selection'], dark['--selection-soft'], 4.5],
    ['canopy/canopy-soft', dark['--canopy'], dark['--canopy-soft'], 4.5],
    ['focus/surface UI', dark['--focus'], dark['--surface'], 3.0],
  ];
  for (const [label, fg, bg, min] of pairs) {
    const ratio = contrastRatio(fg, bg);
    assert.ok(ratio >= min, `Dark ${label}: ${ratio.toFixed(2)} < ${min}`);
  }
});

test('shell and primitives: 48px mobile touch target and focus-visible token wired', () => {
  const appSrc = fs.readFileSync(path.resolve(process.cwd(), 'src/App.tsx'), 'utf8');
  assert.ok(appSrc.includes('min-h-[48px]'), 'Mobile bottom nav should use min-h-[48px]');
  assert.ok(css.includes('outline: 2px solid var(--focus);'), 'focus-visible must use var(--focus)');
  const youSrc = fs.readFileSync(path.resolve(process.cwd(), 'src/views/YouView.tsx'), 'utf8');
  assert.ok(youSrc.includes('CairnTextArea'), 'YouView Profile should use multiline CairnTextArea');
});
