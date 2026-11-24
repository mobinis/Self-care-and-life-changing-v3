import React, { useState } from 'react';
import { usePWAInstall } from './usePWAInstall';
import { Download, Smartphone, X } from 'lucide-react';

export const PWAInstallButton: React.FC<{ compact?: boolean }> = ({ compact = false }) => {
  const { isInstallable, isInstalled, isIOS, install } = usePWAInstall();
  const [showIOSGuide, setShowIOSGuide] = useState(false);

  // If already running inside standalone PWA mode, suppress install button
  if (isInstalled) {
    return null;
  }

  // Chromium / Android / Desktop flow
  if (isInstallable) {
    return (
      <button
        type="button"
        onClick={install}
        className={`min-h-[44px] flex items-center gap-1.5 rounded-xl bg-[var(--primary)] text-[var(--on-primary)] font-medium hover:opacity-90 transition-opacity ${
          compact ? 'px-3 py-1.5 text-xs' : 'px-4 py-2 text-xs'
        }`}
        title="Install Offline PWA App"
      >
        <Download className="w-3.5 h-3.5 shrink-0" />
        <span>Install App</span>
      </button>
    );
  }

  // iOS Safari flow
  if (isIOS) {
    return (
      <>
        <button
          type="button"
          onClick={() => setShowIOSGuide(true)}
          className={`min-h-[44px] flex items-center gap-1.5 rounded-xl border border-[var(--line)] bg-[var(--surface-sunken)] text-[var(--text)] font-medium hover:border-[var(--line-strong)] transition-colors ${
            compact ? 'px-3 py-1.5 text-xs' : 'px-3.5 py-2 text-xs'
          }`}
          title="Install on iOS Safari"
        >
          <Smartphone className="w-3.5 h-3.5 shrink-0" />
          <span>Add to Home</span>
        </button>

        {showIOSGuide && (
          <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/70 p-4">
            <div className="w-full max-w-sm rounded-2xl bg-[var(--surface-raised)] border border-[var(--line)] p-5 text-left text-[var(--text)]">
              <div className="flex items-center justify-between pb-3 border-b border-[var(--line)]">
                <h3 className="text-sm font-medium text-[var(--text)] flex items-center gap-2">
                  <Smartphone className="w-4 h-4 text-[var(--text)]" />
                  <span>Install on iPhone / iPad</span>
                </h3>
                <button
                  type="button"
                  onClick={() => setShowIOSGuide(false)}
                  aria-label="Close iOS install instructions"
                  className="min-h-[44px] min-w-[44px] flex items-center justify-center rounded-xl text-[var(--text-2)] hover:text-[var(--text)]"
                >
                  <X className="w-4 h-4" />
                </button>
              </div>
              <div className="mt-3 text-xs text-[var(--text-2)] space-y-2">
                <p>To run SelfCare Hero as an offline mobile app:</p>
                <ol className="list-decimal pl-4 space-y-1.5 text-[var(--text)]">
                  <li>Tap the <strong>Share</strong> icon (square with arrow) in Safari.</li>
                  <li>Scroll down and tap <strong>Add to Home Screen</strong>.</li>
                  <li>Tap <strong>Add</strong> in the top-right corner.</li>
                </ol>
                <p className="text-xs text-[var(--text-3)] pt-1">
                  All habit data and offline storage will remain cached on your device.
                </p>
              </div>
              <button
                type="button"
                onClick={() => setShowIOSGuide(false)}
                className="mt-4 min-h-[44px] w-full rounded-xl bg-[var(--primary)] py-2 text-xs font-medium text-[var(--on-primary)] hover:opacity-90"
              >
                Got It
              </button>
            </div>
          </div>
        )}
      </>
    );
  }

  return null;
};
