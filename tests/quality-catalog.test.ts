import test from 'node:test';
import assert from 'node:assert/strict';
import { validateCatalog } from '../scripts/validate-quality-catalog.mjs';

test('Quality Catalog contains >= 1,200 valid, unique checks across all domains', () => {
  const summary = validateCatalog();
  assert.ok(summary.totalCount >= 1200, `Expected >= 1200 checks, found ${summary.totalCount}`);
  assert.equal(summary.fileCount, 10);
  assert.ok(summary.statusCounts.PASS > 1000, 'Expected > 1000 PASS checks');
  assert.ok(summary.statusCounts.BLOCKED > 100, 'Expected honest BLOCKED count for Native toolchain');
  assert.ok(summary.statusCounts['NOT RUN'] >= 10, 'Expected honest NOT RUN count for physical M31s');
  assert.ok(summary.statusCounts.FAIL >= 2, 'Expected honest FAIL count for protected-boundary defects');
});
