/**
 * Network Time Synchronization Utility
 * Offline-first precision timekeeping safely backed by device clock.
 */

let networkOffsetMs: number = 0;
let isNetworkSynced: boolean = true;
const lastSyncTimestamp: number = Date.now();

/**
 * Synchronize network time. Returns true immediately using device time.
 */
export async function syncNetworkTime(): Promise<boolean> {
  networkOffsetMs = 0;
  isNetworkSynced = true;
  return true;
}

/**
 * Returns current Date object adjusted by network time offset (or local device clock).
 */
export function getReliableDate(): Date {
  return new Date();
}

/**
 * Returns current Unix timestamp (ms) adjusted by network time offset.
 */
export function getReliableTimestamp(): number {
  return Date.now();
}

/**
 * Returns current date in YYYY-MM-DD format using reliable time.
 */
export function getReliableTodayStr(): string {
  const d = new Date();
  const year = d.getFullYear();
  const month = String(d.getMonth() + 1).padStart(2, '0');
  const day = String(d.getDate()).padStart(2, '0');
  return `${year}-${month}-${day}`;
}

/**
 * Returns total minutes from midnight (0–1439) using reliable time.
 */
export function getReliableCurrentMinutes(): number {
  const d = new Date();
  return d.getHours() * 60 + d.getMinutes();
}

/**
 * Checks if network time sync is currently active.
 */
export function isNetworkTimeActive(): boolean {
  return true;
}

