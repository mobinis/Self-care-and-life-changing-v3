/**
 * Network Time Synchronization Utility
 * Fetches network time when online to ensure precision timekeeping,
 * with seamless automatic fallback to local device clock when offline.
 */

let networkOffsetMs: number = 0;
let isNetworkSynced: boolean = false;
let lastSyncTimestamp: number = 0;
let isSyncing: boolean = false;

/**
 * Synchronize network time from a remote time provider or HTTP Date header.
 * Falls back safely to device system time if offline or unreachable.
 */
export async function syncNetworkTime(): Promise<boolean> {
  if (typeof window === 'undefined' || !navigator.onLine) {
    isNetworkSynced = false;
    return false;
  }

  if (isSyncing) return isNetworkSynced;
  isSyncing = true;

  try {
    const startTime = performance.now();
    // Use lightweight HEAD or GET with a 3-second timeout
    const controller = new AbortController();
    const timeoutId = setTimeout(() => controller.abort(), 3000);

    // Try worldtimeapi or current origin headers
    let serverTime: number | null = null;
    try {
      const res = await fetch('https://worldtimeapi.org/api/timezone/Etc/UTC', {
        method: 'GET',
        cache: 'no-store',
        signal: controller.signal
      });
      clearTimeout(timeoutId);
      if (res.ok) {
        const data = await res.json();
        if (data && data.datetime) {
          serverTime = new Date(data.datetime).getTime();
        }
      }
    } catch {
      // Fallback: check current host Date header
      try {
        const headRes = await fetch(window.location.href, {
          method: 'HEAD',
          cache: 'no-store',
          signal: controller.signal
        });
        const dateHeader = headRes.headers.get('date');
        if (dateHeader) {
          serverTime = new Date(dateHeader).getTime();
        }
      } catch {
        // Fallback to device clock
      }
    }

    const roundTripTime = performance.now() - startTime;

    if (serverTime) {
      // Account for half-roundtrip latency
      const adjustedServerTime = serverTime + Math.round(roundTripTime / 2);
      networkOffsetMs = adjustedServerTime - Date.now();
      isNetworkSynced = true;
      lastSyncTimestamp = Date.now();
      return true;
    }
  } catch (err) {
    // Graceful offline fallback
    console.debug('[NetworkTime] Network clock unreachable, falling back to device clock', err);
  } finally {
    isSyncing = false;
  }

  isNetworkSynced = false;
  return false;
}

/**
 * Returns current Date object adjusted by network time offset (or local device clock if offline).
 */
export function getReliableDate(): Date {
  return new Date(Date.now() + networkOffsetMs);
}

/**
 * Returns current Unix timestamp (ms) adjusted by network time offset.
 */
export function getReliableTimestamp(): number {
  return Date.now() + networkOffsetMs;
}

/**
 * Returns current date in YYYY-MM-DD format using reliable time.
 */
export function getReliableTodayStr(): string {
  const d = getReliableDate();
  const year = d.getFullYear();
  const month = String(d.getMonth() + 1).padStart(2, '0');
  const day = String(d.getDate()).padStart(2, '0');
  return `${year}-${month}-${day}`;
}

/**
 * Returns total minutes from midnight (0–1439) using reliable time.
 */
export function getReliableCurrentMinutes(): number {
  const d = getReliableDate();
  return d.getHours() * 60 + d.getMinutes();
}

/**
 * Checks if network time sync is currently active.
 */
export function isNetworkTimeActive(): boolean {
  return isNetworkSynced && (Date.now() - lastSyncTimestamp < 3600000); // valid for 1 hour
}

// Initial sync on module load if in browser
if (typeof window !== 'undefined') {
  syncNetworkTime();
  window.addEventListener('online', () => syncNetworkTime());
  // Resync every 15 minutes
  setInterval(() => syncNetworkTime(), 15 * 60 * 1000);
}
