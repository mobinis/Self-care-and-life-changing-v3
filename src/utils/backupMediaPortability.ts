import { openDB } from 'idb';
import type { AppState } from '../types';
import {
  getMediaAsset,
  isMediaRef,
  saveMediaAsset,
  type StoredMediaAsset,
} from '../services/mediaStore';

const MEDIA_DB_NAME = 'BloomQuestMediaDB';
const MEDIA_DB_VERSION = 1;
const MEDIA_STORE_NAME = 'media_assets';

function isValidMediaAssetRecord(record: unknown): record is StoredMediaAsset {
  if (!record || typeof record !== 'object') return false;
  const candidate = record as Partial<StoredMediaAsset>;
  if (!isMediaRef(candidate.id)) return false;
  if (typeof candidate.dataUri !== 'string') return false;
  if (
    !candidate.dataUri.startsWith('data:image/') &&
    !candidate.dataUri.startsWith('data:audio/')
  ) {
    return false;
  }
  return candidate.dataUri.length > 16;
}

/**
 * Recursively collects all unique `media://...` references inside an AppState tree.
 */
export function collectMediaRefsFromState(state: AppState): string[] {
  const refs = new Set<string>();
  const stack: unknown[] = [state];
  const seenObjects = new Set<object>();

  while (stack.length > 0) {
    const current = stack.pop();
    if (!current) continue;
    if (typeof current === 'string') {
      if (isMediaRef(current)) {
        refs.add(current);
      }
      continue;
    }
    if (typeof current !== 'object') continue;
    if (seenObjects.has(current)) continue;
    seenObjects.add(current);

    if (Array.isArray(current)) {
      for (const item of current) stack.push(item);
    } else {
      for (const val of Object.values(current as Record<string, unknown>)) {
        stack.push(val);
      }
    }
  }

  return Array.from(refs);
}

/**
 * Resolves all referenced `media://...` assets from BloomQuestMediaDB / memoryCache
 * for portable JSON backup export (kept outside AppState so Layer 2 stays compact).
 */
export async function collectReferencedMediaAssets(
  state: AppState
): Promise<Record<string, StoredMediaAsset>> {
  const refs = collectMediaRefsFromState(state);
  const bundle: Record<string, StoredMediaAsset> = {};

  for (const ref of refs) {
    try {
      const asset = await getMediaAsset(ref);
      if (asset && isValidMediaAssetRecord(asset)) {
        bundle[ref] = asset;
      }
    } catch {
      // Missing media asset never blocks backup export
    }
  }

  return bundle;
}

/**
 * Rewrites `media://...` references inside an AppState object when an ID remap is needed
 * (e.g. non-IndexedDB test environments where saveMediaAsset assigns a fresh ID).
 */
export function remapMediaRefsInState<T>(value: T, refMap: Record<string, string>): T {
  const keys = Object.keys(refMap);
  if (keys.length === 0) return value;

  const rewrite = (node: unknown): unknown => {
    if (typeof node === 'string') {
      return refMap[node] || node;
    }
    if (!node || typeof node !== 'object') {
      return node;
    }
    if (Array.isArray(node)) {
      return node.map(item => rewrite(item));
    }
    const obj = node as Record<string, unknown>;
    const next: Record<string, unknown> = {};
    for (const [k, v] of Object.entries(obj)) {
      next[k] = rewrite(v);
    }
    return next;
  };

  return rewrite(value) as T;
}

/**
 * Restores bundled media assets during backup import.
 * - In browsers/WebViews with IndexedDB: writes directly to BloomQuestMediaDB preserving exact original `media://` IDs
 *   without touching the protected `src/services/mediaStore.ts` file.
 * - In headless Node/test runtimes without IndexedDB: stores via `saveMediaAsset` and rewrites refs in `candidateState`.
 */
export async function restoreBundledMediaAssets(
  candidateState: AppState,
  mediaAssets?: Record<string, StoredMediaAsset>
): Promise<{
  state: AppState;
  restoredCount: number;
  skippedCount: number;
}> {
  if (!mediaAssets || typeof mediaAssets !== 'object') {
    return { state: candidateState, restoredCount: 0, skippedCount: 0 };
  }

  const entries = Object.entries(mediaAssets);
  if (entries.length === 0) {
    return { state: candidateState, restoredCount: 0, skippedCount: 0 };
  }

  let restoredCount = 0;
  let skippedCount = 0;

  if (typeof indexedDB !== 'undefined') {
    try {
      const db = await openDB(MEDIA_DB_NAME, MEDIA_DB_VERSION, {
        upgrade(database) {
          if (!database.objectStoreNames.contains(MEDIA_STORE_NAME)) {
            database.createObjectStore(MEDIA_STORE_NAME, { keyPath: 'id' });
          }
        },
      });

      for (const [key, asset] of entries) {
        const normalizedRecord: StoredMediaAsset = {
          ...(asset as StoredMediaAsset),
          id: isMediaRef(asset?.id) ? asset.id : key,
        };
        if (!isValidMediaAssetRecord(normalizedRecord)) {
          skippedCount++;
          continue;
        }
        await db.put(MEDIA_STORE_NAME, normalizedRecord);
        await getMediaAsset(normalizedRecord.id);
        restoredCount++;
      }

      return { state: candidateState, restoredCount, skippedCount };
    } catch {
      // Fall through to memory-cache / saveMediaAsset fallback if IDB write fails
    }
  }

  // Fallback for Node/test environments without IndexedDB
  const refMap: Record<string, string> = {};
  for (const [key, asset] of entries) {
    const normalizedRecord: StoredMediaAsset = {
      ...(asset as StoredMediaAsset),
      id: isMediaRef(asset?.id) ? asset.id : key,
    };
    if (!isValidMediaAssetRecord(normalizedRecord)) {
      skippedCount++;
      continue;
    }
    const kind: 'img' | 'aud' =
      normalizedRecord.dataUri.startsWith('data:audio/') || normalizedRecord.id.startsWith('media://aud_')
        ? 'aud'
        : 'img';
    const newRef = await saveMediaAsset(normalizedRecord.dataUri, normalizedRecord.fileName, kind);
    refMap[normalizedRecord.id] = newRef;
    restoredCount++;
  }

  const updatedState = remapMediaRefsInState(candidateState, refMap);
  return { state: updatedState, restoredCount, skippedCount };
}
