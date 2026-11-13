import { openDB, IDBPDatabase } from 'idb';

const MEDIA_DB_NAME = 'BloomQuestMediaDB';
const MEDIA_DB_VERSION = 1;
const MEDIA_STORE_NAME = 'media_assets';

export interface StoredMediaAsset {
  id: string;
  dataUri: string;
  fileName: string;
  mimeType: string;
  createdAt: number;
}

const memoryCache = new Map<string, StoredMediaAsset>();
let mediaDbPromise: Promise<IDBPDatabase> | null = null;

function canUseIndexedDb(): boolean {
  return typeof indexedDB !== 'undefined';
}

function getMediaDB(): Promise<IDBPDatabase> {
  if (!mediaDbPromise) {
    mediaDbPromise = openDB(MEDIA_DB_NAME, MEDIA_DB_VERSION, {
      upgrade(db: IDBPDatabase) {
        if (!db.objectStoreNames.contains(MEDIA_STORE_NAME)) {
          db.createObjectStore(MEDIA_STORE_NAME, { keyPath: 'id' });
        }
      }
    });
  }
  return mediaDbPromise;
}

export function isMediaRef(value?: string | null): boolean {
  return typeof value === 'string' && value.startsWith('media://');
}

export function getCachedMediaAssetSync(ref?: string | null): StoredMediaAsset | null {
  if (!ref || !isMediaRef(ref)) return null;
  return memoryCache.get(ref) || null;
}

export async function saveMediaAsset(
  dataUri: string,
  fileName: string,
  kind: 'img' | 'aud' = 'img'
): Promise<string> {
  const mimeMatch = dataUri.match(/^data:([^;]+);/);
  const mimeType = mimeMatch ? mimeMatch[1] : kind === 'img' ? 'image/webp' : 'audio/mpeg';
  const id = `media://${kind}_${Date.now()}_${Math.random().toString(36).slice(2, 8)}`;

  const record: StoredMediaAsset = {
    id,
    dataUri,
    fileName: fileName || (kind === 'img' ? 'Custom Icon' : 'Custom Audio'),
    mimeType,
    createdAt: Date.now()
  };

  memoryCache.set(id, record);

  if (canUseIndexedDb()) {
    try {
      const db = await getMediaDB();
      await db.put(MEDIA_STORE_NAME, record);
    } catch (err) {
      console.warn('[MediaStore] Failed saving to IndexedDB:', err);
    }
  }

  return id;
}

export async function getMediaAsset(ref?: string | null): Promise<StoredMediaAsset | null> {
  if (!ref || !isMediaRef(ref)) return null;

  const cached = memoryCache.get(ref);
  if (cached) return cached;

  if (canUseIndexedDb()) {
    try {
      const db = await getMediaDB();
      const record = (await db.get(MEDIA_STORE_NAME, ref)) as StoredMediaAsset | undefined;
      if (record && record.dataUri) {
        memoryCache.set(ref, record);
        return record;
      }
    } catch (err) {
      console.warn('[MediaStore] Failed reading from IndexedDB:', err);
    }
  }

  return null;
}

export async function resolveMediaUri(uriOrRef?: string | null): Promise<string | undefined> {
  if (!uriOrRef) return undefined;
  if (isMediaRef(uriOrRef)) {
    const asset = await getMediaAsset(uriOrRef);
    return asset?.dataUri;
  }
  return uriOrRef;
}

export async function deleteMediaAsset(ref?: string | null): Promise<void> {
  if (!ref || !isMediaRef(ref)) return;
  memoryCache.delete(ref);
  if (canUseIndexedDb()) {
    try {
      const db = await getMediaDB();
      await db.delete(MEDIA_STORE_NAME, ref);
    } catch {
      // ignore
    }
  }
}

export async function clearAllMediaAssets(): Promise<void> {
  memoryCache.clear();
  if (canUseIndexedDb()) {
    try {
      const db = await getMediaDB();
      await db.clear(MEDIA_STORE_NAME);
    } catch {
      // ignore
    }
  }
}
