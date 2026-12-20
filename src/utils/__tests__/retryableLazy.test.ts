import assert from 'node:assert/strict';
import test from 'node:test';
import React from 'react';
import { createRetryableLazy, resetFailedLazyModules } from '../retryableLazy';

function invokeLazyPayload(component: React.LazyExoticComponent<React.ComponentType<Record<string, unknown>>>) {
  const payload = (component as unknown as { _payload: { _result: () => Promise<{ default: React.ComponentType }> } })._payload;
  return payload._result();
}

test('createRetryableLazy invokes a fresh dynamic import after failure when retried or reset', async () => {
  let calls = 0;
  const Stub: React.FC = () => React.createElement('div', null, 'loaded');
  const handle = createRetryableLazy(async () => {
    calls += 1;
    if (calls === 1) {
      throw new Error('transient chunk failure');
    }
    return { default: Stub };
  });

  const first = handle.getComponent();
  await assert.rejects(() => invokeLazyPayload(first), /transient chunk failure/);
  assert.equal(handle.failed, true);
  assert.equal(calls, 1);

  // resetFailedLazyModules should reset the failed handle and give a brand-new lazy wrapper
  const resetCount = resetFailedLazyModules();
  assert.ok(resetCount >= 1);
  assert.equal(handle.failed, false);
  assert.equal(handle.attempt, 1);

  const second = handle.getComponent();
  assert.notEqual(second, first);

  const mod = await invokeLazyPayload(second);
  assert.equal(mod.default, Stub);
  assert.equal(handle.failed, false);
  assert.equal(calls, 2);

  // Once recovered, resetFailedLazyModules should no longer touch it
  assert.equal(resetFailedLazyModules(), 0);
});

test('retry() manually replaces the cached React.lazy reference even without global registry failure', async () => {
  let calls = 0;
  const Stub: React.FC = () => React.createElement('span', null, 'ok');
  const handle = createRetryableLazy(async () => {
    calls += 1;
    return { default: Stub };
  });

  const first = handle.Component;
  await invokeLazyPayload(first);
  assert.equal(calls, 1);

  handle.retry();
  const second = handle.Component;
  assert.notEqual(second, first);
  await invokeLazyPayload(second);
  assert.equal(calls, 2);
});
