import React from 'react';
import { useOnlineStatus } from './useOnlineStatus';
import { WifiOff, Database } from 'lucide-react';

export const OfflineIndicator: React.FC = () => {
  const isOnline = useOnlineStatus();

  if (isOnline) return null;

  return (
    <div
      role="status"
      className="fixed bottom-20 left-4 z-40 flex items-center gap-2 rounded-xl bg-[var(--surface-raised)] border border-[var(--warn)] px-3 py-2 text-xs font-medium text-[var(--text)]"
    >
      <WifiOff className="w-3.5 h-3.5 text-[var(--warn)] shrink-0" />
      <span>Offline Mode — Local storage active</span>
      <Database className="w-3.5 h-3.5 text-[var(--ok)] shrink-0" />
    </div>
  );
};
