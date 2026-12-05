import {
  createHostCompatibilityProfile,
  FORBIDDEN_ARTIFACT_EXTENSIONS,
  FORBIDDEN_ARTIFACT_PATHS,
  type HostCompatibilityProfile,
} from './pluginSchema';

// Precomputed IEEE 802.3 CRC-32 table
const CRC_TABLE = new Uint32Array(256);
for (let i = 0; i < 256; i++) {
  let c = i;
  for (let k = 0; k < 8; k++) {
    c = (c & 1) !== 0 ? 0xedb88320 ^ (c >>> 1) : c >>> 1;
  }
  CRC_TABLE[i] = c >>> 0;
}

export function crc32(bytes: Uint8Array): number {
  let crc = 0xffffffff;
  for (let i = 0; i < bytes.length; i++) {
    crc = CRC_TABLE[(crc ^ bytes[i]) & 0xff] ^ (crc >>> 8);
  }
  return (crc ^ 0xffffffff) >>> 0;
}

// Deterministic synchronous SHA-256 over bytes (works offline in browser + Node tests without async crypto issues)
const SHA_K = new Uint32Array([
  0x428a2f98, 0x71374491, 0xb5c0fbcf, 0xe9b5dba5, 0x3956c25b, 0x59f111f1, 0x923f82a4, 0xab1c5ed5,
  0xd807aa98, 0x12835b01, 0x243185be, 0x550c7dc3, 0x72be5d74, 0x80deb1fe, 0x9bdc06a7, 0xc19bf174,
  0xe49b69c1, 0xefbe4786, 0x0fc19dc6, 0x240ca1cc, 0x2de92c6f, 0x4a7484aa, 0x5cb0a9dc, 0x76f988da,
  0x983e5152, 0xa831c66d, 0xb00327c8, 0xbf597fc7, 0xc6e00bf3, 0xd5a79147, 0x06ca6351, 0x14292967,
  0x27b70a85, 0x2e1b2138, 0x4d2c6dfc, 0x53380d13, 0x650a7354, 0x766a0abb, 0x81c2c92e, 0x92722c85,
  0xa2bfe8a1, 0xa81a664b, 0xc24b8b70, 0xc76c51a3, 0xd192e819, 0xd6990624, 0xf40e3585, 0x106aa070,
  0x19a4c116, 0x1e376c08, 0x2748774c, 0x34b0bcb5, 0x391c0cb3, 0x4ed8aa4a, 0x5b9cca4f, 0x682e6ff3,
  0x748f82ee, 0x78a5636f, 0x84c87814, 0x8cc70208, 0x90befffa, 0xa4506ceb, 0xbef9a3f7, 0xc67178f2,
]);

const rrot = (x: number, n: number) => (x >>> n) | (x << (32 - n));

export function sha256Hex(data: Uint8Array): string {
  const bitLen = data.length * 8;
  const padLen = ((data.length + 9 + 63) >> 6) << 6;
  const padded = new Uint8Array(padLen);
  padded.set(data);
  padded[data.length] = 0x80;
  const view = new DataView(padded.buffer);
  view.setUint32(padLen - 8, Math.floor(bitLen / 0x100000000), false);
  view.setUint32(padLen - 4, bitLen >>> 0, false);

  const H = new Uint32Array([
    0x6a09e667, 0xbb67ae85, 0x3c6ef372, 0xa54ff53a,
    0x510e527f, 0x9b05688c, 0x1f83d9ab, 0x5be0cd19,
  ]);
  const w = new Uint32Array(64);

  for (let offset = 0; offset < padLen; offset += 64) {
    for (let i = 0; i < 16; i++) {
      w[i] = view.getUint32(offset + i * 4, false);
    }
    for (let i = 16; i < 64; i++) {
      const s0 = rrot(w[i - 15], 7) ^ rrot(w[i - 15], 18) ^ (w[i - 15] >>> 3);
      const s1 = rrot(w[i - 2], 17) ^ rrot(w[i - 2], 19) ^ (w[i - 2] >>> 10);
      w[i] = (w[i - 16] + s0 + w[i - 7] + s1) >>> 0;
    }

    let [a, b, c, d, e, f, g, h] = H;
    for (let i = 0; i < 64; i++) {
      const S1 = rrot(e, 6) ^ rrot(e, 11) ^ rrot(e, 25);
      const ch = (e & f) ^ (~e & g);
      const temp1 = (h + S1 + ch + SHA_K[i] + w[i]) >>> 0;
      const S0 = rrot(a, 2) ^ rrot(a, 13) ^ rrot(a, 22);
      const maj = (a & b) ^ (a & c) ^ (b & c);
      const temp2 = (S0 + maj) >>> 0;

      h = g;
      g = f;
      f = e;
      e = (d + temp1) >>> 0;
      d = c;
      c = b;
      b = a;
      a = (temp1 + temp2) >>> 0;
    }

    H[0] = (H[0] + a) >>> 0;
    H[1] = (H[1] + b) >>> 0;
    H[2] = (H[2] + c) >>> 0;
    H[3] = (H[3] + d) >>> 0;
    H[4] = (H[4] + e) >>> 0;
    H[5] = (H[5] + f) >>> 0;
    H[6] = (H[6] + g) >>> 0;
    H[7] = (H[7] + h) >>> 0;
  }

  return Array.from(H, n => n.toString(16).padStart(8, '0')).join('');
}

export function normalizePluginPath(raw: string): string | null {
  if (!raw || raw.includes('\\') || raw.includes('\u0000') || raw.startsWith('/')) {
    return null;
  }
  const parts = raw.split('/');
  if (parts.some(p => !p || p === '.' || p === '..')) {
    return null;
  }
  return parts.join('/');
}

export function isForbiddenArtifactPath(relPath: string): boolean {
  const lower = relPath.toLowerCase();
  if (FORBIDDEN_ARTIFACT_PATHS.has(lower)) return true;
  const dot = lower.lastIndexOf('.');
  if (dot < 0) return false;
  return FORBIDDEN_ARTIFACT_EXTENSIONS.has(lower.slice(dot + 1));
}

export function decodeUtf8Strict(bytes: Uint8Array): string | null {
  try {
    return new TextDecoder('utf-8', { fatal: true }).decode(bytes);
  } catch {
    return null;
  }
}

export function encodeUtf8(str: string): Uint8Array {
  return new TextEncoder().encode(str);
}

/**
 * Deterministic STORED (method 0) ZIP archive writer compatible with Java ZipInputStream, unzip, and browsers.
 */
export function writeDeterministicPluginZip(entries: Record<string, Uint8Array>): Uint8Array {
  const names = Object.keys(entries).sort();
  const localParts: Uint8Array[] = [];
  const centralParts: Uint8Array[] = [];
  let offset = 0;

  for (const name of names) {
    const data = entries[name];
    const nameBytes = encodeUtf8(name);
    const sum = crc32(data);

    const localHeader = new Uint8Array(30 + nameBytes.length);
    const lv = new DataView(localHeader.buffer);
    lv.setUint32(0, 0x04034b50, true);
    lv.setUint16(4, 20, true);
    lv.setUint16(6, 0x0800, true); // UTF-8
    lv.setUint16(8, 0, true); // STORED
    lv.setUint16(10, 0, true);
    lv.setUint16(12, 0x0021, true); // 1980-01-01
    lv.setUint32(14, sum, true);
    lv.setUint32(18, data.length, true);
    lv.setUint32(22, data.length, true);
    lv.setUint16(26, nameBytes.length, true);
    lv.setUint16(28, 0, true);
    localHeader.set(nameBytes, 30);

    localParts.push(localHeader, data);

    const centralHeader = new Uint8Array(46 + nameBytes.length);
    const cv = new DataView(centralHeader.buffer);
    cv.setUint32(0, 0x02014b50, true);
    cv.setUint16(4, 20, true);
    cv.setUint16(6, 20, true);
    cv.setUint16(8, 0x0800, true);
    cv.setUint16(10, 0, true);
    cv.setUint16(12, 0, true);
    cv.setUint16(14, 0x0021, true);
    cv.setUint32(16, sum, true);
    cv.setUint32(20, data.length, true);
    cv.setUint32(24, data.length, true);
    cv.setUint16(28, nameBytes.length, true);
    cv.setUint16(30, 0, true);
    cv.setUint16(32, 0, true);
    cv.setUint16(34, 0, true);
    cv.setUint16(36, 0, true);
    cv.setUint32(38, 0, true);
    cv.setUint32(42, offset, true);
    centralHeader.set(nameBytes, 46);
    centralParts.push(centralHeader);

    offset += localHeader.length + data.length;
  }

  const centralSize = centralParts.reduce((acc, p) => acc + p.length, 0);
  const eocd = new Uint8Array(22);
  const ev = new DataView(eocd.buffer);
  ev.setUint32(0, 0x06054b50, true);
  ev.setUint16(4, 0, true);
  ev.setUint16(6, 0, true);
  ev.setUint16(8, names.length, true);
  ev.setUint16(10, names.length, true);
  ev.setUint32(12, centralSize, true);
  ev.setUint32(16, offset, true);
  ev.setUint16(20, 0, true);

  const totalLen = offset + centralSize + eocd.length;
  const out = new Uint8Array(totalLen);
  let cursor = 0;
  for (const part of [...localParts, ...centralParts, eocd]) {
    out.set(part, cursor);
    cursor += part.length;
  }
  return out;
}

interface ParsedZipMeta {
  name: string;
  method: number;
  crc32Expected: number;
  compressedBytes: Uint8Array;
  uncompressedSize: number;
}

function parseZipCentralDirectory(
  zipBytes: Uint8Array,
  profile: HostCompatibilityProfile
): ParsedZipMeta[] {
  const { quotas } = profile;
  if (zipBytes.length < 22) {
    throw new Error('Archive is truncated or not a valid .bloomplugin ZIP.');
  }
  if (zipBytes.length > quotas.maxPackageBytes * 2) {
    throw new Error('ZIP archive exceeds maximum allowed byte budget.');
  }

  const view = new DataView(zipBytes.buffer, zipBytes.byteOffset, zipBytes.byteLength);
  let eocdOffset = -1;
  const minSearch = Math.max(0, zipBytes.length - 65557);
  for (let pos = zipBytes.length - 22; pos >= minSearch; pos--) {
    if (view.getUint32(pos, true) === 0x06054b50) {
      eocdOffset = pos;
      break;
    }
  }
  if (eocdOffset < 0) {
    throw new Error('Missing ZIP End of Central Directory signature.');
  }

  const totalEntries = view.getUint16(eocdOffset + 10, true);
  const cdSize = view.getUint32(eocdOffset + 12, true);
  const cdOffset = view.getUint32(eocdOffset + 16, true);
  if (totalEntries > quotas.maxFileCount * 2) {
    throw new Error(`ZIP entry count (${totalEntries}) exceeds limit.`);
  }
  if (cdOffset + cdSize > eocdOffset) {
    throw new Error('Malformed ZIP central directory bounds.');
  }

  const results: ParsedZipMeta[] = [];
  const seenNames = new Set<string>();
  let totalUncompressed = 0;
  let pos = cdOffset;

  for (let i = 0; i < totalEntries; i++) {
    if (pos + 46 > eocdOffset || view.getUint32(pos, true) !== 0x02014b50) {
      throw new Error('Malformed ZIP central directory header.');
    }
    const method = view.getUint16(pos + 10, true);
    const expectedCrc = view.getUint32(pos + 16, true);
    const compSize = view.getUint32(pos + 20, true);
    const uncompSize = view.getUint32(pos + 24, true);
    const nameLen = view.getUint16(pos + 28, true);
    const extraLen = view.getUint16(pos + 30, true);
    const commentLen = view.getUint16(pos + 32, true);
    const localHeaderOffset = view.getUint32(pos + 42, true);

    const rawName = decodeUtf8Strict(zipBytes.slice(pos + 46, pos + 46 + nameLen));
    if (!rawName) {
      throw new Error('ZIP entry filename is not valid UTF-8.');
    }
    pos += 46 + nameLen + extraLen + commentLen;

    if (rawName.endsWith('/')) continue; // skip directory markers

    const cleanName = normalizePluginPath(rawName);
    if (!cleanName) {
      throw new Error(`Unsafe ZIP path rejected: ${rawName}`);
    }
    if (seenNames.has(cleanName)) {
      throw new Error(`Duplicate ZIP entry rejected: ${cleanName}`);
    }
    seenNames.add(cleanName);

    if (isForbiddenArtifactPath(cleanName)) {
      throw new Error(`Forbidden executable/binary artifact rejected: ${cleanName}`);
    }
    if (results.length >= quotas.maxFileCount) {
      throw new Error(`ZIP file count exceeds ${quotas.maxFileCount}.`);
    }
    if (uncompSize > quotas.maxPackageBytes) {
      throw new Error('ZIP entry exceeds package size limit (zip bomb protection).');
    }
    if (compSize > 0 && uncompSize / compSize > quotas.maxZipCompressionRatio) {
      throw new Error('Suspicious compression ratio rejected (zip bomb protection).');
    }

    totalUncompressed += uncompSize;
    if (totalUncompressed > quotas.maxPackageBytes) {
      throw new Error(`Decompressed package exceeds ${quotas.maxPackageBytes} bytes.`);
    }

    if (localHeaderOffset + 30 > zipBytes.length || view.getUint32(localHeaderOffset, true) !== 0x04034b50) {
      throw new Error(`Corrupt ZIP local file header for ${cleanName}.`);
    }
    const localNameLen = view.getUint16(localHeaderOffset + 26, true);
    const localExtraLen = view.getUint16(localHeaderOffset + 28, true);
    const dataStart = localHeaderOffset + 30 + localNameLen + localExtraLen;
    const dataEnd = dataStart + compSize;
    if (dataEnd > zipBytes.length) {
      throw new Error(`Truncated ZIP entry payload for ${cleanName}.`);
    }
    const compressedBytes = zipBytes.slice(dataStart, dataEnd);
    results.push({
      name: cleanName,
      method,
      crc32Expected: expectedCrc,
      compressedBytes,
      uncompressedSize: uncompSize,
    });
  }

  return results;
}

export function readPluginZipSync(
  zipBytes: Uint8Array,
  profile: HostCompatibilityProfile = createHostCompatibilityProfile()
): Record<string, Uint8Array> {
  const metas = parseZipCentralDirectory(zipBytes, profile);
  const out: Record<string, Uint8Array> = {};
  for (const m of metas) {
    if (m.method !== 0) {
      throw new Error(`ZIP entry '${m.name}' uses compression method ${m.method}; use readPluginZipAsync.`);
    }
    if (m.compressedBytes.length !== m.uncompressedSize) {
      throw new Error(`Declared size mismatch on '${m.name}'.`);
    }
    if (crc32(m.compressedBytes) !== m.crc32Expected) {
      throw new Error(`CRC-32 check failed for '${m.name}'.`);
    }
    out[m.name] = m.compressedBytes;
  }
  return out;
}

export async function readPluginZipAsync(
  zipBytes: Uint8Array,
  profile: HostCompatibilityProfile = createHostCompatibilityProfile()
): Promise<Record<string, Uint8Array>> {
  const metas = parseZipCentralDirectory(zipBytes, profile);
  const out: Record<string, Uint8Array> = {};
  for (const m of metas) {
    let raw: Uint8Array;
    if (m.method === 0) {
      raw = m.compressedBytes;
    } else if (m.method === 8) {
      if (typeof DecompressionStream === 'undefined') {
        throw new Error('DEFLATE decompression stream unavailable in this runtime.');
      }
      const stream = new Blob([m.compressedBytes as unknown as BlobPart]).stream().pipeThrough(new DecompressionStream('deflate-raw'));
      const buf = await new Response(stream).arrayBuffer();
      raw = new Uint8Array(buf);
    } else {
      throw new Error(`Unsupported ZIP compression method ${m.method} on '${m.name}'.`);
    }
    if (raw.length > profile.quotas.maxPackageBytes || raw.length !== m.uncompressedSize) {
      throw new Error(`Decompressed size mismatch or bomb guard triggered on '${m.name}'.`);
    }
    if (crc32(raw) !== m.crc32Expected) {
      throw new Error(`CRC-32 check failed for '${m.name}'.`);
    }
    out[m.name] = raw;
  }
  return out;
}
