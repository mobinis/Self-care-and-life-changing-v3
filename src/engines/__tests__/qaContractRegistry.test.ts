import test from 'node:test';
import assert from 'node:assert/strict';
import {
  QA_VERIFICATION_LAYERS,
  WEB_GROWTH_HUB_CONTRACTS,
  WEB_ROUTE_CONTRACTS,
  classifyRunVerdict,
  validateWebContractCompleteness,
} from '../qaContractRegistry';

test('Web QA contract registry covers all 17 routes and 13 GrowthHub owners completely', () => {
  const result = validateWebContractCompleteness();
  assert.equal(WEB_ROUTE_CONTRACTS.length, 17);
  assert.equal(WEB_GROWTH_HUB_CONTRACTS.length, 13);
  assert.deepEqual(result, {
    isComplete: true,
    missingRoutes: [],
    extraRoutes: [],
    missingHubs: [],
    extraHubs: [],
    invalidContracts: [],
  });
});

test('classifyRunVerdict refuses PASS when zero checks executed or blocked/notRun/inconclusive exist', () => {
  assert.equal(
    classifyRunVerdict({ passed: 0, failed: 0, skipped: 0, blocked: 0, notRun: 0, inconclusive: 0 }),
    'NOT_EXECUTED'
  );
  assert.equal(
    classifyRunVerdict({ passed: 10, failed: 0, skipped: 0, blocked: 1, notRun: 0, inconclusive: 0 }),
    'INCOMPLETE_BLOCKED'
  );
  assert.equal(
    classifyRunVerdict({ passed: 10, failed: 0, skipped: 0, blocked: 0, notRun: 2, inconclusive: 0 }),
    'INCOMPLETE_BLOCKED'
  );
  assert.equal(
    classifyRunVerdict({ passed: 10, failed: 0, skipped: 0, blocked: 0, notRun: 0, inconclusive: 1 }),
    'INCONCLUSIVE'
  );
  assert.equal(
    classifyRunVerdict({ passed: 10, failed: 1, skipped: 0, blocked: 0, notRun: 0, inconclusive: 0 }),
    'FAIL'
  );
  assert.equal(
    classifyRunVerdict({ passed: 10, failed: 0, skipped: 0, blocked: 0, notRun: 0, inconclusive: 0 }),
    'PASS'
  );
});

test('verification layers define all 6 distinct layers with honest runtime proof flags', () => {
  assert.equal(QA_VERIFICATION_LAYERS.length, 6);
  assert.equal(new Set(QA_VERIFICATION_LAYERS.map((l) => l.id)).size, 6);
  const byId = Object.fromEntries(QA_VERIFICATION_LAYERS.map((l) => [l.id, l]));
  assert.equal(byId.unit_domain.isRuntimeProof, false);
  assert.equal(byId.compose_robolectric.isRuntimeProof, false);
  assert.equal(byId.android_instrumentation.isRuntimeProof, true);
  assert.equal(byId.model_exploration.isRuntimeProof, true);
});
