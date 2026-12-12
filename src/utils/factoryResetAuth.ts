import { verifyPin } from './pinSecurity';

export interface FactoryResetAuthInput {
  confirmText: string;
  pinLockEnabled: boolean;
  inputPin: string;
  storedHash: string;
}

export interface FactoryResetAuthResult {
  ok: boolean;
  error?: string;
}

export async function validateFactoryResetAuth(
  input: FactoryResetAuthInput
): Promise<FactoryResetAuthResult> {
  if (input.confirmText.trim().toUpperCase() !== 'RESET') {
    return {
      ok: false,
      error: 'Type "RESET" in uppercase to confirm.',
    };
  }

  if (input.pinLockEnabled) {
    const trimmedPin = (input.inputPin || '').trim();
    if (!trimmedPin) {
      return {
        ok: false,
        error: 'Incorrect PIN. Factory reset cancelled.',
      };
    }
    const isPinValid = await verifyPin(trimmedPin, input.storedHash || '');
    if (!isPinValid) {
      return {
        ok: false,
        error: 'Incorrect PIN. Factory reset cancelled.',
      };
    }
  }

  return { ok: true };
}
