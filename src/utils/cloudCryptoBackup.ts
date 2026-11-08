/**
 * Cloud Crypto Backup & Cross-Device Sync Service
 * 
 * Implements client-side Zero-Knowledge End-to-End Encryption using standard Web Crypto API:
 * - PBKDF2 Key Derivation (100,000 iterations, SHA-256)
 * - Authenticated AES-GCM 256-bit encryption with random 96-bit IV and 128-bit authentication tag
 * - Zero plaintext leakage to cloud or third-party servers
 * - Multi-slot encrypted cloud backups (Slot 1 & Slot 2)
 * - Safe cross-device export/import bundles and Firestore sync
 */

import { AppState } from '../types';
import { db, auth } from '../services/googleDriveService';
import { doc, getDoc, setDoc } from 'firebase/firestore';

export interface EncryptedCloudPayload {
  version: number;
  algorithm: 'AES-GCM-256';
  kdf: 'PBKDF2-SHA256';
  iterations: number;
  saltHex: string;
  ivHex: string;
  ciphertextHex: string;
  timestamp: number;
  label?: string;
  checksum: string;
  entityCount: {
    tasks: number;
    goals: number;
    skills: number;
    journal: number;
    timeBlocks: number;
  };
}

export interface CloudSlotMetadata {
  slot: 1 | 2;
  exists: boolean;
  timestamp?: number;
  label?: string;
  sizeBytes?: number;
  entitySummary?: string;
}

const LOCAL_CLOUD_SLOT_PREFIX = 'bloomquest_cloud_slot_';

// Helper: Convert ArrayBuffer or Uint8Array to Hex String
function buf2hex(buffer: ArrayBuffer | Uint8Array): string {
  const bytes = buffer instanceof Uint8Array ? buffer : new Uint8Array(buffer);
  return Array.from(bytes)
    .map(b => b.toString(16).padStart(2, '0'))
    .join('');
}

// Helper: Convert Hex String to Uint8Array
function hex2buf(hex: string): Uint8Array {
  const bytes = new Uint8Array(hex.length / 2);
  for (let i = 0; i < hex.length; i += 2) {
    bytes[i / 2] = parseInt(hex.substring(i, i + 2), 16);
  }
  return bytes;
}

// Helper: Fast SHA-256 Checksum calculation
async function calculateChecksum(text: string): Promise<string> {
  const encoder = new TextEncoder();
  const data = encoder.encode(text);
  const hash = await crypto.subtle.digest('SHA-256', data);
  return buf2hex(hash).substring(0, 16);
}

/**
 * Derives a 256-bit AES-GCM key from user passphrase using PBKDF2
 */
async function deriveEncryptionKey(passphrase: string, salt: Uint8Array): Promise<CryptoKey> {
  const encoder = new TextEncoder();
  const passphraseKey = await crypto.subtle.importKey(
    'raw',
    encoder.encode(passphrase),
    { name: 'PBKDF2' },
    false,
    ['deriveKey']
  );

  return crypto.subtle.deriveKey(
    {
      name: 'PBKDF2',
      salt: salt as unknown as BufferSource,
      iterations: 100000,
      hash: 'SHA-256'
    },
    passphraseKey,
    { name: 'AES-GCM', length: 256 },
    false,
    ['encrypt', 'decrypt']
  );
}

/**
 * Encrypts full AppState into an authenticated AES-GCM encrypted payload
 */
export async function encryptAppState(
  state: AppState,
  passphrase: string,
  label: string = 'Cloud Snapshot'
): Promise<EncryptedCloudPayload> {
  if (!passphrase || passphrase.length < 4) {
    throw new Error('Encryption passphrase must be at least 4 characters');
  }

  const rawJson = JSON.stringify(state);
  const encoder = new TextEncoder();
  const plaintextBytes = encoder.encode(rawJson);

  // Generate cryptographic random salt (16 bytes) and IV (12 bytes for AES-GCM)
  const salt = crypto.getRandomValues(new Uint8Array(16));
  const iv = crypto.getRandomValues(new Uint8Array(12));

  // Derive AES-GCM key
  const key = await deriveEncryptionKey(passphrase, salt);

  // Authenticated encryption
  const encryptedBuf = await crypto.subtle.encrypt(
    {
      name: 'AES-GCM',
      iv: iv as unknown as BufferSource
    },
    key,
    plaintextBytes as unknown as BufferSource
  );

  const checksum = await calculateChecksum(rawJson);

  return {
    version: 1,
    algorithm: 'AES-GCM-256',
    kdf: 'PBKDF2-SHA256',
    iterations: 100000,
    saltHex: buf2hex(salt),
    ivHex: buf2hex(iv),
    ciphertextHex: buf2hex(encryptedBuf),
    timestamp: Date.now(),
    label,
    checksum,
    entityCount: {
      tasks: state.connectedTasks?.length || 0,
      goals: state.connectedGoals?.length || 0,
      skills: state.nodes?.length || 0,
      journal: state.jr?.length || 0,
      timeBlocks: state.connectedTimeBlocks?.length || 0
    }
  };
}

/**
 * Decrypts an encrypted payload with user passphrase and verifies integrity
 */
export async function decryptAppState(
  payload: EncryptedCloudPayload,
  passphrase: string
): Promise<AppState> {
  if (!passphrase) {
    throw new Error('Passphrase is required to decrypt cloud backup');
  }

  const salt = hex2buf(payload.saltHex);
  const iv = hex2buf(payload.ivHex);
  const ciphertext = hex2buf(payload.ciphertextHex);

  const key = await deriveEncryptionKey(passphrase, salt);

  let decryptedBuf: ArrayBuffer;
  try {
    decryptedBuf = await crypto.subtle.decrypt(
      {
        name: 'AES-GCM',
        iv: iv as unknown as BufferSource
      },
      key,
      ciphertext as unknown as BufferSource
    );
  } catch {
    throw new Error('Decryption failed. Incorrect passphrase or corrupted cloud backup data.');
  }

  const decoder = new TextDecoder();
  const plaintext = decoder.decode(decryptedBuf);
  const state = JSON.parse(plaintext) as AppState;

  if (!state || typeof state !== 'object' || !Array.isArray(state.nodes)) {
    throw new Error('Decrypted content is not a valid BloomQuest AppState database');
  }

  return state;
}

/**
 * Saves encrypted cloud backup to Slot 1 or Slot 2
 * Persists to Firestore if authenticated, plus IndexedDB/localStorage backup cache
 */
export async function saveCloudBackupSlot(
  slot: 1 | 2,
  state: AppState,
  passphrase: string,
  label?: string
): Promise<{ success: boolean; payload: EncryptedCloudPayload; message: string }> {
  const customLabel = label?.trim() || `Slot ${slot} - ${new Date().toLocaleDateString()}`;
  const encrypted = await encryptAppState(state, passphrase, customLabel);
  const storageKey = `${LOCAL_CLOUD_SLOT_PREFIX}${slot}`;

  // Always save encrypted backup to local device storage mirror
  try {
    localStorage.setItem(storageKey, JSON.stringify(encrypted));
  } catch (err) {
    console.warn('[CloudBackup] Local mirror cache write warning:', err);
  }

  // Attempt Firestore persistent cloud storage if user is signed in
  const currentUser = auth.currentUser;
  let cloudSaved = false;

  if (currentUser && db) {
    try {
      const docRef = doc(db, 'users', currentUser.uid, 'cloud_backups', `slot_${slot}`);
      await setDoc(docRef, {
        ...encrypted,
        updatedAt: new Date().toISOString()
      });
      cloudSaved = true;
    } catch (err) {
      console.warn('[CloudBackup] Firestore cloud sync failed, cached locally:', err);
    }
  }

  return {
    success: true,
    payload: encrypted,
    message: cloudSaved
      ? `🔒 Encrypted backup saved to Cloud Slot ${slot} & synced to your account!`
      : `🔒 Encrypted backup saved to Slot ${slot} (Device Mirror ready for sync)`
  };
}

/**
 * Loads and decrypts cloud backup from Slot 1 or Slot 2
 */
export async function loadCloudBackupSlot(
  slot: 1 | 2,
  passphrase: string
): Promise<{ success: boolean; state?: AppState; payload?: EncryptedCloudPayload; error?: string }> {
  const currentUser = auth.currentUser;
  let rawPayload: EncryptedCloudPayload | null = null;

  // 1. Try Firestore first if available
  if (currentUser && db) {
    try {
      const docRef = doc(db, 'users', currentUser.uid, 'cloud_backups', `slot_${slot}`);
      const snap = await getDoc(docRef);
      if (snap.exists()) {
        rawPayload = snap.data() as EncryptedCloudPayload;
      }
    } catch (err) {
      console.warn('[CloudBackup] Firestore slot read error, falling back to local mirror:', err);
    }
  }

  // 2. Fall back to local slot storage
  if (!rawPayload) {
    const storageKey = `${LOCAL_CLOUD_SLOT_PREFIX}${slot}`;
    const cached = localStorage.getItem(storageKey);
    if (cached) {
      try {
        rawPayload = JSON.parse(cached) as EncryptedCloudPayload;
      } catch {
        // ignore
      }
    }
  }

  if (!rawPayload) {
    return {
      success: false,
      error: `Cloud Slot ${slot} is empty. No backup has been stored in this slot yet.`
    };
  }

  try {
    const decryptedState = await decryptAppState(rawPayload, passphrase);
    return {
      success: true,
      state: decryptedState,
      payload: rawPayload
    };
  } catch (err: unknown) {
    return {
      success: false,
      error: err instanceof Error ? err.message : 'Failed to decrypt cloud backup'
    };
  }
}

/**
 * Inspects slot metadata without needing to decrypt the payload
 */
export async function getCloudSlotMetadata(slot: 1 | 2): Promise<CloudSlotMetadata> {
  const currentUser = auth.currentUser;
  let rawPayload: EncryptedCloudPayload | null = null;

  if (currentUser && db) {
    try {
      const docRef = doc(db, 'users', currentUser.uid, 'cloud_backups', `slot_${slot}`);
      const snap = await getDoc(docRef);
      if (snap.exists()) {
        rawPayload = snap.data() as EncryptedCloudPayload;
      }
    } catch {
      // fallback
    }
  }

  if (!rawPayload) {
    const storageKey = `${LOCAL_CLOUD_SLOT_PREFIX}${slot}`;
    const cached = localStorage.getItem(storageKey);
    if (cached) {
      try {
        rawPayload = JSON.parse(cached) as EncryptedCloudPayload;
      } catch {
        // ignore
      }
    }
  }

  if (!rawPayload) {
    return { slot, exists: false };
  }

  const sizeBytes = rawPayload.ciphertextHex.length / 2;
  const count = rawPayload.entityCount || { tasks: 0, goals: 0, skills: 0, journal: 0, timeBlocks: 0 };
  const entitySummary = `${count.tasks} tasks • ${count.goals} goals • ${count.skills} skills • ${count.timeBlocks} time blocks`;

  return {
    slot,
    exists: true,
    timestamp: rawPayload.timestamp,
    label: rawPayload.label,
    sizeBytes,
    entitySummary
  };
}

// Aliases for compatibility
export const saveEncryptedCloudSlot = saveCloudBackupSlot;
export const loadEncryptedCloudSlot = loadCloudBackupSlot;

/**
 * Inspects all available cloud backup slots
 */
export async function inspectCloudSlots(): Promise<CloudSlotMetadata[]> {
  const slot1 = await getCloudSlotMetadata(1);
  const slot2 = await getCloudSlotMetadata(2);
  return [slot1, slot2];
}

/**
 * Encodes an encrypted cloud payload into an opaque base64 sync token
 */
export function exportCloudSyncToken(payload: EncryptedCloudPayload): string {
  try {
    return btoa(unescape(encodeURIComponent(JSON.stringify(payload))));
  } catch {
    return JSON.stringify(payload);
  }
}

/**
 * Parses a base64 sync token back into an EncryptedCloudPayload
 */
export function importCloudSyncToken(token: string): EncryptedCloudPayload {
  try {
    const jsonStr = decodeURIComponent(escape(atob(token.trim())));
    return JSON.parse(jsonStr) as EncryptedCloudPayload;
  } catch {
    return JSON.parse(token.trim()) as EncryptedCloudPayload;
  }
}

