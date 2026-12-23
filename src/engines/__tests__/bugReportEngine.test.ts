import assert from 'node:assert/strict';
import test from 'node:test';
import {
  buildSanitizedBugReport,
  computeStableFingerprint,
  exportBugReportMarkdown,
  groupCascadingFindings,
  redactSensitiveText,
  saveReportToLocalInbox,
  transitionBugStatus,
} from '../bugReportEngine.ts';

test('redactSensitiveText removes PINs, API keys, tokens, emails, phones, currency, and private notes', () => {
  const dirty = [
    'My PIN is 4821 and pin code=990011',
    'API key: AIzaSyABCDEF12345678901234567890',
    'OpenAI sk-1234567890abcdefghijklmnop',
    'Authorization: Bearer eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9',
    'Contact me at user@example.com or 415-555-0199',
    'Balance $1,250.50 in account',
    'journal: deeply private personal entry here',
    'https://example.com/cb?token=secret999&ok=1',
  ].join('\n');

  const clean = redactSensitiveText(dirty);
  assert.ok(!clean.includes('4821'));
  assert.ok(!clean.includes('990011'));
  assert.ok(!clean.includes('AIzaSyABCDEF12345678901234567890'));
  assert.ok(!clean.includes('sk-1234567890abcdefghijklmnop'));
  assert.ok(!clean.includes('eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9'));
  assert.ok(!clean.includes('user@example.com'));
  assert.ok(!clean.includes('415-555-0199'));
  assert.ok(!clean.includes('1,250.50'));
  assert.ok(!clean.includes('deeply private personal entry'));
  assert.ok(!clean.includes('secret999'));
});

test('computeStableFingerprint ignores line number and timestamp shifts', () => {
  const a = computeStableFingerprint({
    source: 'gradle_compile',
    category: 'compile',
    route: 'settings',
    signature: 'Foo.kt:12:4 Unresolved reference at 2026-12-23T10:00:00Z',
  });
  const b = computeStableFingerprint({
    source: 'gradle_compile',
    category: 'compile',
    route: 'settings',
    signature: 'Foo.kt:48:9 Unresolved reference at 2026-12-24T12:30:00Z',
  });
  assert.equal(a, b);
});

test('groupCascadingFindings collapses same-file errors into parent with child evidence', () => {
  const grouped = groupCascadingFindings([
    { source: 'gradle_compile', location: 'Settings.kt:10:5', message: 'Root missing type', severity: 'high' },
    { source: 'gradle_compile', location: 'Settings.kt:18:3', message: 'Cascading mismatch', severity: 'medium' },
    { source: 'gradle_compile', location: 'Other.kt:4:1', message: 'Separate issue', severity: 'medium' },
  ]);
  assert.equal(grouped.length, 2);
  const settingsGroup = grouped.find((g) => g.parentLocation === 'Settings.kt');
  assert.ok(settingsGroup);
  assert.equal(settingsGroup.childEvidence.length, 1);
});

test('buildSanitizedBugReport enforces privacy defaults, deduplicates inbox, and gates verified_fixed closure', () => {
  const r1 = buildSanitizedBugReport({
    category: 'broken_action',
    route: 'plan',
    appVersion: '3.6.0',
    buildSha: 'abc123',
    platform: 'Web',
    viewport: '360x800',
    expectedBehavior: 'Button saves task',
    actualBehavior: 'Save failed with pin 1234',
    reproSteps: '1. Tap Save',
    sanitizedLogExcerpt: 'token=supersecret123',
    nowIso: '2026-12-23T10:00:00.000Z',
  });
  assert.equal(r1.rawDbAttached, false);
  assert.equal(r1.fullStateAttached, false);
  assert.ok(!exportBugReportMarkdown(r1).includes('1234'));
  assert.ok(!exportBugReportMarkdown(r1).includes('supersecret123'));

  // Recurrence deduplicates into 1 inbox row
  const r2 = buildSanitizedBugReport({
    category: 'broken_action',
    route: 'plan',
    appVersion: '3.6.0',
    buildSha: 'def456',
    platform: 'Web',
    viewport: '360x800',
    expectedBehavior: 'Button saves task',
    actualBehavior: 'Save failed with pin 1234',
    reproSteps: '1. Tap Save',
    nowIso: '2026-12-23T11:00:00.000Z',
  });
  const inbox = saveReportToLocalInbox(saveReportToLocalInbox([], r1), r2);
  assert.equal(inbox.length, 1);
  assert.equal(inbox[0].recurrenceCount, 2);

  // Closure gate rejects marking verified_fixed without SHA + passing regression test
  const badClose = transitionBugStatus(inbox[0], 'verified_fixed', { verifiedFixedSha: '', regressionTestName: '' });
  assert.equal(badClose.ok, false);
  const okClose = transitionBugStatus(inbox[0], 'verified_fixed', {
    verifiedFixedSha: 'fix999',
    regressionTestName: 'planSaveButtonTest',
    regressionTestPassed: true,
  });
  assert.equal(okClose.ok, true);
  if (okClose.ok) assert.equal(okClose.record.status, 'verified_fixed');
});
