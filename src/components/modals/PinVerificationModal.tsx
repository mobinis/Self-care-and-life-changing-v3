import React, { useState } from 'react';
import { X, Lock, Delete } from 'lucide-react';
import { useApp } from '../../context/AppContext';
import { soundManager } from '../../utils/soundHaptics';

interface PinVerificationModalProps {
  isOpen: boolean;
  onClose: () => void;
  onSuccess: () => void;
  title?: string;
  description?: string;
}

export const PinVerificationModal: React.FC<PinVerificationModalProps> = ({
  isOpen,
  onClose,
  onSuccess,
  title = 'Confidential Privacy Lock',
  description = 'Enter your 4-digit PIN to access protected data'
}) => {
  const { unlockWithPin } = useApp();
  const [pin, setPin] = useState<string>('');
  const [isError, setIsError] = useState<boolean>(false);

  if (!isOpen) return null;

  const handleDigit = async (d: string) => {
    if (pin.length >= 4) return;
    const nextPin = pin + d;
    setPin(nextPin);
    soundManager.playChime('click');

    if (nextPin.length === 4) {
      const ok = await unlockWithPin(nextPin);
      if (ok) {
        setPin('');
        setIsError(false);
        onSuccess();
        onClose();
      } else {
        setIsError(true);
        soundManager.vibrate([40, 60, 40]);
        setTimeout(() => {
          setPin('');
          setIsError(false);
        }, 800);
      }
    }
  };

  const handleDelete = () => {
    setPin(prev => prev.slice(0, -1));
    soundManager.playChime('click');
  };

  return (
    <div className="fixed inset-0 z-50 bg-black/75 flex items-center justify-center p-4">
      <div className="w-full max-w-sm rounded-2xl bg-[var(--surface-raised)] border border-[var(--line)] p-6 flex flex-col items-center gap-6 text-[var(--text)]">
        <div className="w-full flex justify-between items-center">
          <div className="w-11" />
          <div className="w-12 h-12 rounded-2xl bg-[var(--ember-soft)] border border-[var(--ember)] text-[var(--ember)] flex items-center justify-center">
            <Lock className="w-6 h-6" />
          </div>
          <button
            type="button"
            onClick={onClose}
            aria-label="Close PIN lock"
            className="min-h-[44px] min-w-[44px] flex items-center justify-center rounded-xl text-[var(--text-2)] hover:text-[var(--text)] hover:bg-[var(--surface-sunken)]"
          >
            <X className="w-5 h-5" />
          </button>
        </div>

        <div className="text-center">
          <h3 className="text-base font-medium text-[var(--text)]">
            {title}
          </h3>
          <p className="text-xs text-[var(--text-2)] mt-1">
            {description}
          </p>
        </div>

        {/* 4 Dot Indicators */}
        <div className="flex gap-4">
          {[0, 1, 2, 3].map(idx => (
            <div
              key={idx}
              className={`w-4 h-4 rounded-full border-2 transition-colors ${
                pin.length > idx
                  ? isError
                    ? 'bg-[var(--danger)] border-[var(--danger)]'
                    : 'bg-[var(--ember)] border-[var(--ember)]'
                  : 'bg-transparent border-[var(--line-strong)]'
              }`}
            />
          ))}
        </div>

        {isError && (
          <p className="text-xs font-medium text-[var(--danger)]">
            Incorrect PIN. Please try again.
          </p>
        )}

        {/* 3x4 Numeric Keypad */}
        <div className="grid grid-cols-3 gap-3 w-full tabular-nums">
          {['1', '2', '3', '4', '5', '6', '7', '8', '9'].map(d => (
            <button
              key={d}
              type="button"
              onClick={() => handleDigit(d)}
              className="h-14 min-h-[44px] rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-lg font-medium text-[var(--text)] hover:border-[var(--line-strong)] flex items-center justify-center"
            >
              {d}
            </button>
          ))}
          <div />
          <button
            type="button"
            onClick={() => handleDigit('0')}
            className="h-14 min-h-[44px] rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-lg font-medium text-[var(--text)] hover:border-[var(--line-strong)] flex items-center justify-center"
          >
            0
          </button>
          <button
            type="button"
            onClick={handleDelete}
            aria-label="Delete digit"
            className="h-14 min-h-[44px] rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-[var(--text-2)] hover:text-[var(--text)] flex items-center justify-center"
            title="Delete"
          >
            <Delete className="w-5 h-5" />
          </button>
        </div>
      </div>
    </div>
  );
};
