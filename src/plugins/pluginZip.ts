import {
  createHostCompatibilityProfile,
  FORBIDDEN_ARTIFACT_EXTENSIONS,
  FORBIDDEN_ARTIFACT_PATHS,
  FORBIDDEN_CONTENT_PATTERNS,
  type HostCompatibilityProfile,
  type PluginQuotas,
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

  return Array.from(H, (n) => n.toString(16).padStart(8, '0')).join('');
}

const DISALLOWED_UNICODE_RE = /[\p{Cc}\p{Cf}\p{Mn}\p{Mc}\p{Me}]/u;
const PLUGIN_ID_RE = /^[a-z][a-z0-9]*(\.[a-z0-9]+(-[a-z0-9]+)*)+$/;
const SEMVER_RE = /^\d+\.\d+\.\d+$/;
const VAR_KEY_RE = /^[a-z][a-z0-9_]{0,39}$/;
const SVG_EVENT_ATTR_RE = /\bon[a-z]+\s*=/i;

export function hasDisallowedUnicodeOrControl(value: string): boolean {
  if (value.normalize('NFC') !== value) return true;
  if (value.includes('\u0000')) return true;
  return DISALLOWED_UNICODE_RE.test(value);
}

export function isValidPluginId(id: string): boolean {
  if (!id || !id.trim() || id.length > 128) return false;
  if (hasDisallowedUnicodeOrControl(id)) return false;
  if (/\s/.test(id) || id.includes('/') || id.includes('\\') || id.includes('..')) return false;
  return PLUGIN_ID_RE.test(id);
}

export function isValidVersion(version: string): boolean {
  return SEMVER_RE.test(version);
}

export function isValidVarKey(key: string): boolean {
  return VAR_KEY_RE.test(key);
}

export function normalizePluginPath(raw: string): string | null {
  if (!raw || !raw.trim() || raw.includes('\\') || raw.includes('\u0000') || raw.includes(':')) {
    return null;
  }
  if (hasDisallowedUnicodeOrControl(raw)) {
    return null;
  }
  if (raw.startsWith('/')) {
    return null;
  }
  const parts = raw.split('/');
  if (
    parts.some(
      (seg) => seg.length === 0 || seg === '.' || seg === '..' || seg.startsWith('.') || seg !== seg.trim()
    )
  ) {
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

export function hasBinaryMagicHeader(bytes: Uint8Array): boolean {
  if (bytes.length < 4) return false;
  // ELF
  if (bytes[0] === 0x7f && bytes[1] === 0x45 && bytes[2] === 0x4c && bytes[3] === 0x46) return true;
  // DEX
  if (bytes[0] === 0x64 && bytes[1] === 0x65 && bytes[2] === 0x78 && bytes[3] === 0x0a) return true;
  // Embedded ZIP / JAR / APK / AAB
  if (bytes[0] === 0x50 && bytes[1] === 0x4b && bytes[2] === 0x03 && bytes[3] === 0x04) return true;
  return false;
}

export function hasForbiddenScriptOrNetworkContent(text: string): string | null {
  for (const pattern of FORBIDDEN_CONTENT_PATTERNS) {
    if (pattern.test(text)) {
      return pattern.source;
    }
  }
  return null;
}

export function isSafeSvgAsset(bytes: Uint8Array): boolean {
  const text = decodeUtf8Strict(bytes);
  if (!text) return false;
  const trimmed = text.trim();
  if (!/<svg/i.test(trimmed)) return false;
  const lower = trimmed
    .toLowerCase()
    .replace(/xmlns="http:\/\/www\.w3\.org\/2000\/svg"/g, '')
    .replace(/xmlns='http:\/\/www\.w3\.org\/2000\/svg'/g, '');
  if (!lower.includes('</svg>') && !lower.includes('/>')) return false;
  if (
    lower.includes('<script') ||
    lower.includes('<foreignobject') ||
    lower.includes('<iframe') ||
    lower.includes('<embed') ||
    lower.includes('<object') ||
    SVG_EVENT_ATTR_RE.test(lower) ||
    lower.includes('javascript:') ||
    lower.includes('vbscript:') ||
    lower.includes('data:text/html') ||
    lower.includes('data:image/svg') ||
    lower.includes('http://') ||
    lower.includes('https://') ||
    lower.includes('wss://') ||
    lower.includes('ws://') ||
    lower.includes('ftp://') ||
    lower.includes('file://')
  ) {
    return false;
  }
  return true;
}

export function findDuplicateJsonKey(jsonText: string): string | null {
  let idx = 0;
  const len = jsonText.length;

  const skipWs = () => {
    while (idx < len && /\s/.test(jsonText[idx])) idx++;
  };

  const readString = (): string | null => {
    if (idx >= len || jsonText[idx] !== '"') return null;
    idx++;
    let out = '';
    while (idx < len) {
      const ch = jsonText[idx++];
      if (ch === '"') return out;
      if (ch === '\\') {
        if (idx >= len) return null;
        const esc = jsonText[idx++];
        if (esc === '"' || esc === '\\' || esc === '/') out += esc;
        else if (esc === 'b') out += '\b';
        else if (esc === 'f') out += '\f';
        else if (esc === 'n') out += '\n';
        else if (esc === 'r') out += '\r';
        else if (esc === 't') out += '\t';
        else if (esc === 'u') {
          if (idx + 4 > len) return null;
          const hex = jsonText.slice(idx, idx + 4);
          idx += 4;
          const code = Number.parseInt(hex, 16);
          if (Number.isNaN(code)) return null;
          out += String.fromCharCode(code);
        } else {
          out += esc;
        }
      } else {
        out += ch;
      }
    }
    return null;
  };

  const scanValue = (): string | null => {
    skipWs();
    if (idx >= len) return null;
    const ch = jsonText[idx];
    if (ch === '{') {
      idx++;
      const keys = new Set<string>();
      skipWs();
      if (idx < len && jsonText[idx] === '}') {
        idx++;
        return null;
      }
      while (idx < len) {
        skipWs();
        const key = readString();
        if (key === null) return null;
        if (keys.has(key)) return key;
        keys.add(key);
        skipWs();
        if (idx >= len || jsonText[idx] !== ':') return null;
        idx++;
        const dup = scanValue();
        if (dup !== null) return dup;
        skipWs();
        if (idx >= len) return null;
        if (jsonText[idx] === ',') {
          idx++;
        } else if (jsonText[idx] === '}') {
          idx++;
          return null;
        } else {
          return null;
        }
      }
      return null;
    }
    if (ch === '[') {
      idx++;
      skipWs();
      if (idx < len && jsonText[idx] === ']') {
        idx++;
        return null;
      }
      while (idx < len) {
        const dup = scanValue();
        if (dup !== null) return dup;
        skipWs();
        if (idx >= len) return null;
        if (jsonText[idx] === ',') {
          idx++;
        } else if (jsonText[idx] === ']') {
          idx++;
          return null;
        } else {
          return null;
        }
      }
      return null;
    }
    if (ch === '"') {
      readString();
      return null;
    }
    if (ch === '-' || (ch >= '0' && ch <= '9') || ch === 't' || ch === 'f' || ch === 'n') {
      while (idx < len && !',}] \t\r\n'.includes(jsonText[idx])) idx++;
    } else {
      idx++;
    }
    return null;
  };

  return scanValue();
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

// =========================================================================
// Pure-TS RFC 1951 Synchronous Bounded Raw DEFLATE Inflator
// Enables synchronous reading of both STORED and DEFLATE .bloomplugin ZIPs
// in browsers AND Node tests with zero Node builtin bundling dependencies.
// =========================================================================
const LENGTH_BASE = [
  3, 4, 5, 6, 7, 8, 9, 10, 11, 13, 15, 17, 19, 23, 27, 31,
  35, 43, 51, 59, 67, 83, 99, 115, 131, 163, 195, 227, 258,
];
const LENGTH_EXTRA = [
  0, 0, 0, 0, 0, 0, 0, 0, 1, 1, 1, 1, 2, 2, 2, 2,
  3, 3, 3, 3, 4, 4, 4, 4, 5, 5, 5, 5, 0,
];
const DIST_BASE = [
  1, 2, 3, 4, 5, 7, 9, 13, 17, 25, 33, 49, 65, 97, 129, 193,
  257, 385, 513, 769, 1025, 1537, 2049, 3073, 4097, 6145, 8193, 12289, 16385, 24577,
];
const DIST_EXTRA = [
  0, 0, 0, 0, 1, 1, 2, 2, 3, 3, 4, 4, 5, 5, 6, 6,
  7, 7, 8, 8, 9, 9, 10, 10, 11, 11, 12, 12, 13, 13,
];
const CL_ORDER = [16, 17, 18, 0, 8, 7, 9, 6, 10, 5, 11, 4, 12, 3, 13, 2, 14, 1, 15];

interface HuffmanTable {
  counts: Int32Array;
  symbols: Int32Array;
  maxBits: number;
}

function buildHuffmanTable(lengths: number[]): HuffmanTable {
  let maxBits = 0;
  for (let i = 0; i < lengths.length; i++) {
    if (lengths[i] > maxBits) maxBits = lengths[i];
  }
  const counts = new Int32Array(Math.max(maxBits + 1, 16));
  for (let i = 0; i < lengths.length; i++) {
    if (lengths[i] > 0) counts[lengths[i]]++;
  }
  const offsets = new Int32Array(Math.max(maxBits + 1, 16));
  let total = 0;
  for (let bits = 1; bits <= maxBits; bits++) {
    offsets[bits] = total;
    total += counts[bits];
  }
  const symbols = new Int32Array(total);
  for (let sym = 0; sym < lengths.length; sym++) {
    const len = lengths[sym];
    if (len > 0) {
      symbols[offsets[len]++] = sym;
    }
  }
  return { counts, symbols, maxBits };
}

const FIXED_LIT_TABLE = (() => {
  const lens = new Array<number>(288);
  for (let i = 0; i <= 143; i++) lens[i] = 8;
  for (let i = 144; i <= 255; i++) lens[i] = 9;
  for (let i = 256; i <= 279; i++) lens[i] = 7;
  for (let i = 280; i <= 287; i++) lens[i] = 8;
  return buildHuffmanTable(lens);
})();

const FIXED_DIST_TABLE = (() => {
  const lens = new Array<number>(32).fill(5);
  return buildHuffmanTable(lens);
})();

export function inflateRawBounded(src: Uint8Array, maxOutputBytes: number): Uint8Array {
  let bytePos = 0;
  let bitBuf = 0;
  let bitCount = 0;
  const out: number[] = [];

  const ensureBits = (n: number) => {
    while (bitCount < n) {
      if (bytePos >= src.length) {
        throw new Error('MALFORMED_ZIP: Unexpected end of DEFLATE stream.');
      }
      bitBuf |= src[bytePos++] << bitCount;
      bitCount += 8;
    }
  };

  const readBits = (n: number): number => {
    if (n === 0) return 0;
    ensureBits(n);
    const val = bitBuf & ((1 << n) - 1);
    bitBuf >>>= n;
    bitCount -= n;
    return val;
  };

  const decodeSymbol = (table: HuffmanTable): number => {
    let code = 0;
    let first = 0;
    let index = 0;
    for (let len = 1; len <= table.maxBits; len++) {
      code |= readBits(1);
      const count = table.counts[len];
      if (code - count < first) {
        return table.symbols[index + (code - first)];
      }
      index += count;
      first += count;
      first <<= 1;
      code <<= 1;
    }
    throw new Error('MALFORMED_ZIP: Invalid Huffman symbol in DEFLATE stream.');
  };

  let isFinal = 0;
  do {
    isFinal = readBits(1);
    const btype = readBits(2);
    if (btype === 0) {
      // Align to byte boundary
      bitBuf = 0;
      bitCount = 0;
      if (bytePos + 4 > src.length) {
        throw new Error('MALFORMED_ZIP: Truncated stored DEFLATE block.');
      }
      const len = src[bytePos] | (src[bytePos + 1] << 8);
      const nlen = src[bytePos + 2] | (src[bytePos + 3] << 8);
      bytePos += 4;
      if ((len ^ 0xffff) !== nlen) {
        throw new Error('MALFORMED_ZIP: Stored block length check mismatch.');
      }
      if (bytePos + len > src.length) {
        throw new Error('MALFORMED_ZIP: Stored block extends past end of input.');
      }
      if (out.length + len > maxOutputBytes) {
        throw new Error(`ZIP_BOMB: Decompressed stream exceeds ${maxOutputBytes} bytes.`);
      }
      for (let i = 0; i < len; i++) {
        out.push(src[bytePos++]);
      }
    } else if (btype === 1 || btype === 2) {
      let litTable = FIXED_LIT_TABLE;
      let distTable = FIXED_DIST_TABLE;
      if (btype === 2) {
        const hlit = readBits(5) + 257;
        const hdist = readBits(5) + 1;
        const hclen = readBits(4) + 4;
        const clLens = new Array<number>(19).fill(0);
        for (let i = 0; i < hclen; i++) {
          clLens[CL_ORDER[i]] = readBits(3);
        }
        const clTable = buildHuffmanTable(clLens);
        const totalCodes = hlit + hdist;
        const allLens = new Array<number>(totalCodes).fill(0);
        let idx = 0;
        while (idx < totalCodes) {
          const sym = decodeSymbol(clTable);
          if (sym < 16) {
            allLens[idx++] = sym;
          } else {
            let repeat = 0;
            let fillVal = 0;
            if (sym === 16) {
              if (idx === 0) throw new Error('MALFORMED_ZIP: Invalid repeat code.');
              fillVal = allLens[idx - 1];
              repeat = 3 + readBits(2);
            } else if (sym === 17) {
              repeat = 3 + readBits(3);
            } else {
              repeat = 11 + readBits(7);
            }
            for (let r = 0; r < repeat; r++) {
              if (idx >= totalCodes) throw new Error('MALFORMED_ZIP: Code length overflow.');
              allLens[idx++] = fillVal;
            }
          }
        }
        litTable = buildHuffmanTable(allLens.slice(0, hlit));
        distTable = buildHuffmanTable(allLens.slice(hlit));
      }

      while (true) {
        const sym = decodeSymbol(litTable);
        if (sym < 256) {
          if (out.length + 1 > maxOutputBytes) {
            throw new Error(`ZIP_BOMB: Decompressed stream exceeds ${maxOutputBytes} bytes.`);
          }
          out.push(sym);
        } else if (sym === 256) {
          break;
        } else {
          const lenIdx = sym - 257;
          if (lenIdx < 0 || lenIdx >= LENGTH_BASE.length) {
            throw new Error('MALFORMED_ZIP: Invalid length symbol.');
          }
          const length = LENGTH_BASE[lenIdx] + readBits(LENGTH_EXTRA[lenIdx]);
          const distSym = decodeSymbol(distTable);
          if (distSym < 0 || distSym >= DIST_BASE.length) {
            throw new Error('MALFORMED_ZIP: Invalid distance symbol.');
          }
          const distance = DIST_BASE[distSym] + readBits(DIST_EXTRA[distSym]);
          if (distance > out.length) {
            throw new Error('MALFORMED_ZIP: Back-reference distance out of bounds.');
          }
          if (out.length + length > maxOutputBytes) {
            throw new Error(`ZIP_BOMB: Decompressed stream exceeds ${maxOutputBytes} bytes.`);
          }
          for (let i = 0; i < length; i++) {
            out.push(out[out.length - distance]);
          }
        }
      }
    } else {
      throw new Error('MALFORMED_ZIP: Reserved DEFLATE block type.');
    }
  } while (isFinal === 0);

  return new Uint8Array(out);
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
    lv.setUint16(6, 0x0800, true);
    lv.setUint16(8, 0, true);
    lv.setUint16(10, 0, true);
    lv.setUint16(12, 0x0021, true);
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

const S_IFMT = 0xf000;
const S_IFDIR = 0x4000;
const S_IFREG = 0x8000;
const S_IFLNK = 0xa000;

function transportQuotas(profile: HostCompatibilityProfile): PluginQuotas {
  const q = profile.quotas;
  return {
    ...q,
    maxPackageBytes: Math.max(q.maxPackageBytes, q.maxTier2PackageBytes),
    maxFileCount: Math.max(q.maxFileCount, q.maxTier2FileCount),
  };
}

interface ParsedZipMeta {
  name: string;
  method: number;
  crc32Expected: number;
  compressedBytes: Uint8Array;
  uncompressedSize: number;
  compressedSize: number;
}

function parseZipCentralDirectory(
  zipBytes: Uint8Array,
  profile: HostCompatibilityProfile
): ParsedZipMeta[] {
  const quotas = transportQuotas(profile);
  if (zipBytes.length < 22) {
    throw new Error('MALFORMED_ZIP: Archive is truncated or not a valid .bloomplugin ZIP.');
  }
  if (zipBytes.length > quotas.maxPackageBytes * 2) {
    throw new Error('ZIP_BOMB: ZIP archive exceeds maximum allowed byte budget.');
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
    throw new Error('MALFORMED_ZIP: Missing End-of-Central-Directory record.');
  }

  const totalEntries = view.getUint16(eocdOffset + 10, true);
  const cdSize = view.getUint32(eocdOffset + 12, true);
  const cdOffset = view.getUint32(eocdOffset + 16, true);
  if (totalEntries > quotas.maxFileCount * 3) {
    throw new Error(`TOO_MANY_FILES: ZIP entry count (${totalEntries}) exceeds limit.`);
  }
  if (cdOffset + cdSize > eocdOffset || cdOffset > eocdOffset) {
    throw new Error('MALFORMED_ZIP: Corrupt central directory offsets.');
  }

  const results: ParsedZipMeta[] = [];
  const seenRawNames = new Set<string>();
  const seenNormalized = new Set<string>();
  let declaredUncompressedSum = 0;
  let pos = cdOffset;
  const cdEnd = cdOffset + cdSize;

  while (pos <= cdEnd - 46) {
    if (view.getUint32(pos, true) !== 0x02014b50) {
      throw new Error('MALFORMED_ZIP: Corrupt central directory header.');
    }
    const versionMadeBy = view.getUint16(pos + 4, true);
    const hostOs = (versionMadeBy >>> 8) & 0xff;
    const method = view.getUint16(pos + 10, true);
    const expectedCrc = view.getUint32(pos + 16, true);
    const compSize = view.getUint32(pos + 20, true);
    const uncompSize = view.getUint32(pos + 24, true);
    const nameLen = view.getUint16(pos + 28, true);
    const extraLen = view.getUint16(pos + 30, true);
    const commentLen = view.getUint16(pos + 32, true);
    const extAttr = view.getUint32(pos + 38, true);
    const localHeaderOffset = view.getUint32(pos + 42, true);

    const unixMode = (extAttr >>> 16) & 0xffff;
    const fileTypeBits = unixMode & S_IFMT;
    if (unixMode !== 0 && fileTypeBits === S_IFLNK && (hostOs === 3 || hostOs === 19)) {
      throw new Error('SYMLINK_PROHIBITED: ZIP archive contains a symbolic link entry.');
    }
    if (fileTypeBits === S_IFLNK) {
      throw new Error('SYMLINK_PROHIBITED: ZIP archive contains a symbolic link attribute.');
    }
    if (fileTypeBits !== 0 && fileTypeBits !== S_IFREG && fileTypeBits !== S_IFDIR) {
      throw new Error(`SPECIAL_FILE_PROHIBITED: ZIP archive contains unsupported special file (mode 0x${fileTypeBits.toString(16)}).`);
    }

    const nameStart = pos + 46;
    const nameEnd = nameStart + nameLen;
    if (nameEnd > cdEnd) {
      throw new Error('MALFORMED_ZIP: Corrupt central directory header.');
    }

    const rawName = decodeUtf8Strict(zipBytes.slice(nameStart, nameEnd));
    if (rawName === null) {
      throw new Error('INVALID_UTF8: ZIP central directory entry name is not valid UTF-8.');
    }
    if (seenRawNames.has(rawName)) {
      throw new Error(`DUPLICATE_PATH: Duplicate ZIP central directory entry '${rawName}'.`);
    }
    seenRawNames.add(rawName);
    pos = nameEnd + extraLen + commentLen;

    if (rawName.endsWith('/')) continue;

    const cleanName = normalizePluginPath(rawName);
    if (!cleanName) {
      throw new Error(`PATH_TRAVERSAL: Unsafe or hidden ZIP path rejected: ${rawName}`);
    }
    if (seenNormalized.has(cleanName.toLowerCase())) {
      throw new Error(`DUPLICATE_PATH: Duplicate ZIP entry rejected: ${cleanName}`);
    }
    seenNormalized.add(cleanName.toLowerCase());

    if (isForbiddenArtifactPath(cleanName)) {
      throw new Error(`FORBIDDEN_ARTIFACT: Forbidden executable/binary artifact rejected: ${cleanName}`);
    }
    if (results.length >= quotas.maxFileCount) {
      throw new Error(`TOO_MANY_FILES: ZIP file count exceeds ${quotas.maxFileCount}.`);
    }
    declaredUncompressedSum += uncompSize;
    if (uncompSize > quotas.maxPackageBytes || declaredUncompressedSum > quotas.maxPackageBytes) {
      throw new Error(`ZIP_BOMB: Central directory uncompressed size exceeds ${quotas.maxPackageBytes} bytes.`);
    }
    if (compSize === 0 && uncompSize > 0) {
      throw new Error(`ZIP_BOMB: Spoofed zero compressedSize on non-empty entry ${cleanName}.`);
    }
    if (compSize > 0 && uncompSize > compSize * quotas.maxZipCompressionRatio) {
      throw new Error(`ZIP_BOMB: Compression ratio exceeds ${quotas.maxZipCompressionRatio}x on '${cleanName}'.`);
    }

    if (localHeaderOffset + 30 > zipBytes.length || view.getUint32(localHeaderOffset, true) !== 0x04034b50) {
      throw new Error(`MALFORMED_ZIP: Corrupt ZIP local file header for ${cleanName}.`);
    }
    const localNameLen = view.getUint16(localHeaderOffset + 26, true);
    const localExtraLen = view.getUint16(localHeaderOffset + 28, true);
    const dataStart = localHeaderOffset + 30 + localNameLen + localExtraLen;
    const dataEnd = dataStart + compSize;
    if (dataEnd > zipBytes.length) {
      throw new Error(`MALFORMED_ZIP: Truncated ZIP entry payload for ${cleanName}.`);
    }
    const compressedBytes = zipBytes.slice(dataStart, dataEnd);
    results.push({
      name: cleanName,
      method,
      crc32Expected: expectedCrc,
      compressedBytes,
      uncompressedSize: uncompSize,
      compressedSize: compSize,
    });
  }

  return results;
}

export function readPluginZipSync(
  zipBytes: Uint8Array,
  profile: HostCompatibilityProfile = createHostCompatibilityProfile()
): Record<string, Uint8Array> {
  const quotas = transportQuotas(profile);
  const metas = parseZipCentralDirectory(zipBytes, profile);
  const out: Record<string, Uint8Array> = {};
  let totalUncompressed = 0;

  for (const m of metas) {
    let raw: Uint8Array;
    if (m.method === 0) {
      raw = m.compressedBytes;
    } else if (m.method === 8) {
      raw = inflateRawBounded(m.compressedBytes, quotas.maxPackageBytes - totalUncompressed);
    } else {
      throw new Error(`MALFORMED_ZIP: Unsupported ZIP compression method ${m.method} on '${m.name}'.`);
    }
    if (raw.length !== m.uncompressedSize) {
      throw new Error(`ZIP_BOMB: Declared size mismatch on '${m.name}'.`);
    }
    totalUncompressed += raw.length;
    if (totalUncompressed > quotas.maxPackageBytes) {
      throw new Error(`ZIP_BOMB: Decompressed package exceeds ${quotas.maxPackageBytes} bytes.`);
    }
    if (m.compressedSize > 0 && raw.length > m.compressedSize * quotas.maxZipCompressionRatio) {
      throw new Error(`ZIP_BOMB: Suspicious compression ratio on '${m.name}'.`);
    }
    if (crc32(raw) !== m.crc32Expected) {
      throw new Error(`MALFORMED_ZIP: CRC-32 check failed for '${m.name}'.`);
    }
    if (hasBinaryMagicHeader(raw)) {
      throw new Error(`FORBIDDEN_BINARY_HEADER: Executable or nested archive signature rejected in ${m.name}`);
    }
    out[m.name] = raw;
  }
  return out;
}

export async function readPluginZipAsync(
  zipBytes: Uint8Array,
  profile: HostCompatibilityProfile = createHostCompatibilityProfile()
): Promise<Record<string, Uint8Array>> {
  const quotas = transportQuotas(profile);
  const metas = parseZipCentralDirectory(zipBytes, profile);
  const out: Record<string, Uint8Array> = {};
  let totalUncompressed = 0;

  for (const m of metas) {
    let raw: Uint8Array;
    if (m.method === 0) {
      raw = m.compressedBytes;
    } else if (m.method === 8) {
      if (typeof DecompressionStream !== 'undefined') {
        const stream = new Blob([m.compressedBytes as unknown as BlobPart]).stream().pipeThrough(
          new DecompressionStream('deflate-raw')
        );
        const buf = await new Response(stream).arrayBuffer();
        raw = new Uint8Array(buf);
      } else {
        raw = inflateRawBounded(m.compressedBytes, quotas.maxPackageBytes - totalUncompressed);
      }
    } else {
      throw new Error(`MALFORMED_ZIP: Unsupported ZIP compression method ${m.method} on '${m.name}'.`);
    }
    if (raw.length > quotas.maxPackageBytes || raw.length !== m.uncompressedSize) {
      throw new Error(`ZIP_BOMB: Decompressed size mismatch or bomb guard triggered on '${m.name}'.`);
    }
    totalUncompressed += raw.length;
    if (totalUncompressed > quotas.maxPackageBytes) {
      throw new Error(`ZIP_BOMB: Decompressed package exceeds ${quotas.maxPackageBytes} bytes.`);
    }
    if (crc32(raw) !== m.crc32Expected) {
      throw new Error(`MALFORMED_ZIP: CRC-32 check failed for '${m.name}'.`);
    }
    if (hasBinaryMagicHeader(raw)) {
      throw new Error(`FORBIDDEN_BINARY_HEADER: Executable or nested archive signature rejected in ${m.name}`);
    }
    out[m.name] = raw;
  }
  return out;
}
