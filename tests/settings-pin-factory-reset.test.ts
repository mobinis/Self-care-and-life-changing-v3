import test from 'node:test';
import assert from 'node:assert/strict';
import { hashPin } from '../src/utils/pinSecurity';
import { validateFactoryResetAuth } from '../src/utils/factoryResetAuth';

test('BUG-002: Factory Reset rejects wrong or empty PIN when PIN lock is enabled', async () => {
  const storedHash = await hashPin('2468');

  const wrongPinResult = await validateFactoryResetAuth({
    confirmText: 'RESET',
    pinLockEnabled: true,
    inputPin: '0000',
    storedHash,
  });
  assert.equal(wrongPinResult.ok, false);
  assert.match(wrongPinResult.error || '', /Incorrect PIN/i);

  const emptyPinResult = await validateFactoryResetAuth({
    confirmText: 'RESET',
    pinLockEnabled: true,
    inputPin: '',
    storedHash,
  });
  assert.equal(emptyPinResult.ok, false);
  assert.match(emptyPinResult.error || '', /Incorrect PIN/i);

  const rightPinResult = await validateFactoryResetAuth({
    confirmText: 'RESET',
    pinLockEnabled: true,
    inputPin: '2468',
    storedHash,
  });
  assert.equal(rightPinResult.ok, true);
});

test('BUG-002: Factory Reset requires exact RESET confirmation word regardless of PIN lock state', async () => {
  const badConfirm = await validateFactoryResetAuth({
    confirmText: 'clear',
    pinLockEnabled: false,
    inputPin: '',
    storedHash: '',
  });
  assert.equal(badConfirm.ok, false);
  assert.match(badConfirm.error || '', /RESET/);

  const okUnlocked = await validateFactoryResetAuth({
    confirmText: 'reset',
    pinLockEnabled: false,
    inputPin: '',
    storedHash: '',
  });
  assert.equal(okUnlocked.ok, true);
});
