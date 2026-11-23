import test from 'node:test';
import assert from 'node:assert/strict';
import fs from 'node:fs';
import path from 'node:path';

const readSrc = (relPath: string) => fs.readFileSync(path.resolve(relPath), 'utf8');

const CHUNK3_FILES = [
  'src/screens/TodayScreen.tsx',
  'src/screens/GrowthScreen.tsx',
  'src/screens/LearnScreen.tsx',
  'src/screens/JournalScreen.tsx',
  'src/screens/ReflectScreen.tsx',
  'src/screens/SettingsScreen.tsx',
  'src/screens/BookLibraryScreen.tsx',
  'src/screens/VideoLibraryScreen.tsx',
  'src/screens/SkillsScreen.tsx',
  'src/screens/UrgeSurfingScreen.tsx',
  'src/components/timeblocking/TimeBlockingView.tsx',
] as const;

test('Chunk 3: All 11 primary screen modules follow flat Ink & Ember styling with zero forbidden classes or native dialogs', () => {
  for (const relPath of CHUNK3_FILES) {
    const src = readSrc(relPath);
    assert.equal(/bg-gradient-/.test(src), false, `${relPath} must not contain bg-gradient-`);
    assert.equal(/backdrop-blur/.test(src), false, `${relPath} must not contain backdrop-blur`);
    assert.equal(/animate-(pulse|bounce|ping)/.test(src), false, `${relPath} must not contain pulse/bounce/ping animations`);
    assert.equal(/\bfont-black\b/.test(src), false, `${relPath} must not contain font-black`);
    assert.equal(/\bborder-l-[24]\b/.test(src), false, `${relPath} must not contain left accent stripe border-l-2/4`);
    assert.equal(/\bshadow-/.test(src), false, `${relPath} must not contain shadow-* utilities`);
    const codeOnly = src.replace(/\/\/.*$/gm, '');
    assert.equal(/\b(window\.)?(alert|confirm)\s*\(/.test(codeOnly), false, `${relPath} must not call alert() or confirm()`);
    assert.equal(
      /(#1B211E|#242D29|#384A41|#2D6A4F|#3D7D62|#FAF6EF|#E5A93C)/i.test(src),
      false,
      `${relPath} must not contain legacy hardcoded theme hexes`
    );
  }
});

test('Chunk 3: TodayScreen and GrowthScreen preserve structural contracts and disclosure layout', () => {
  const todaySrc = readSrc('src/screens/TodayScreen.tsx');
  const growthSrc = readSrc('src/screens/GrowthScreen.tsx');

  assert.ok(todaySrc.includes('showMoreToday'), 'TodayScreen must preserve showMoreToday disclosure');
  assert.ok(todaySrc.includes('confirmDeleteHorizonId'), 'TodayScreen must preserve inline horizon delete confirmation');
  assert.ok(todaySrc.includes('todayLayers.stateHeadline'), 'TodayScreen must preserve todayLayers headline');
  assert.ok(todaySrc.includes('Set up first system'), 'TodayScreen must preserve Life Systems onboarding CTA');
  assert.ok(todaySrc.includes("Today's Practices"), 'TodayScreen must keep Today\'s Practices label');
  assert.ok(todaySrc.includes('glass-card'), 'TodayScreen keeps flat glass-card selector compatibility');

  assert.ok(growthSrc.includes('glass-card'), 'GrowthScreen keeps flat glass-card selector compatibility');
  assert.ok(growthSrc.includes('items-end sm:items-center'), 'GrowthScreen keeps mobile-friendly bottom-sheet modal alignment');
  assert.ok(/min-h-\[44px\]/.test(growthSrc));
});

test('Chunk 3: ReflectScreen and SettingsScreen preserve accessibility targets and audit contracts', () => {
  const reflectSrc = readSrc('src/screens/ReflectScreen.tsx');
  const settingsSrc = readSrc('src/screens/SettingsScreen.tsx');

  assert.equal(reflectSrc.includes('min-h-[36px]'), false);
  assert.equal(reflectSrc.includes('min-h-[38px]'), false);
  assert.ok(reflectSrc.includes('<button'));
  assert.ok(reflectSrc.includes('Box Breathing'));
  assert.ok(reflectSrc.includes('Urge Surfing'));
  assert.ok(/min-h-\[44px\]/.test(reflectSrc));

  assert.ok(settingsSrc.includes('items-end sm:items-center'));
  assert.ok(settingsSrc.includes('frictionLogs.slice(0, 5)'));
  assert.ok(settingsSrc.includes('/life-systems-guide.html'));
  assert.equal(settingsSrc.includes('registerPlugin("AlarmScheduler")'), false);
});

test('Chunk 3: Specialist primary screens use EntityIcon, tabular-nums, local dates, and >=44px targets', () => {
  const booksSrc = readSrc('src/screens/BookLibraryScreen.tsx');
  const videosSrc = readSrc('src/screens/VideoLibraryScreen.tsx');
  const skillsSrc = readSrc('src/screens/SkillsScreen.tsx');
  const urgeSrc = readSrc('src/screens/UrgeSurfingScreen.tsx');
  const learnSrc = readSrc('src/screens/LearnScreen.tsx');
  const journalSrc = readSrc('src/screens/JournalScreen.tsx');

  for (const s of [booksSrc, videosSrc, skillsSrc, urgeSrc, learnSrc, journalSrc]) {
    assert.ok(/min-h-\[44px\]/.test(s), 'Screen must enforce >=44px touch targets');
  }

  assert.ok(booksSrc.includes('EntityIcon'));
  assert.ok(booksSrc.includes('tabular-nums'));
  assert.ok(videosSrc.includes('EntityIcon'));
  assert.ok(videosSrc.includes('tabular-nums'));
  assert.ok(skillsSrc.includes('DateUtils.todayStr()'));
  assert.ok(skillsSrc.includes('confirmDeleteSkillId'));
  assert.ok(skillsSrc.includes('tabular-nums'));
  assert.ok(urgeSrc.includes('tabular-nums'));
  assert.ok(urgeSrc.includes("--ember"));
  assert.equal(urgeSrc.includes('font-serif'), false);
});

test('Chunk 3: TimeBlockingView uses Ink & Ember CSS tokens, semantic buttons, and tabular numerals', () => {
  const tbSrc = readSrc('src/components/timeblocking/TimeBlockingView.tsx');
  assert.ok(tbSrc.includes('bg-[var(--surface)]'));
  assert.ok(tbSrc.includes('border-[var(--line)]'));
  assert.ok(tbSrc.includes('bg-[var(--primary)]'));
  assert.ok(tbSrc.includes('tabular-nums'));
  assert.ok(/min-h-\[44px\]/.test(tbSrc));
  assert.equal(tbSrc.includes('animate-scale-up'), false);
  assert.equal(tbSrc.includes('--surface-card'), false);
  assert.equal(tbSrc.includes('--border-subtle'), false);
});
