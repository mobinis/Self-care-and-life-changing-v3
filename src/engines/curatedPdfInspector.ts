export type PdfExtractionStatus =
  | 'full_text'
  | 'partial_text'
  | 'metadata_only'
  | 'encrypted_or_unsupported'
  | 'invalid_pdf';

export interface PdfInspectionResult {
  ok: boolean;
  fileName: string;
  byteLength: number;
  title: string | null;
  author: string | null;
  subject: string | null;
  publishedDate: string | null;
  extractedText: string;
  extractionStatus: PdfExtractionStatus;
  extractionNote: string;
}

export const MAX_PDF_BYTES = 10 * 1024 * 1024; // 10 MB safe ceiling
const MAX_EXTRACTED_TEXT_CHARS = 24000;
const MAX_STREAMS_TO_SCAN = 24;

function decodePdfLiteralString(raw: string): string {
  // Handle PDF escape sequences like \( \) \\ \n \r \t and octal \ddd cleanly
  let out = '';
  for (let i = 0; i < raw.length; i++) {
    const ch = raw[i];
    if (ch !== '\\') {
      out += ch;
      continue;
    }
    const next = raw[i + 1];
    if (next === undefined) break;
    i++;
    if (next === 'n') out += '\n';
    else if (next === 'r') out += '\r';
    else if (next === 't') out += '\t';
    else if (next === 'b') out += '\b';
    else if (next === 'f') out += '\f';
    else if (next === '(' || next === ')' || next === '\\') out += next;
    else if (next >= '0' && next <= '7') {
      const octMatch = raw.slice(i, i + 3).match(/^[0-7]{1,3}/);
      if (octMatch) {
        out += String.fromCharCode(parseInt(octMatch[0], 8));
        i += octMatch[0].length - 1;
      }
    } else if (next === '\r' || next === '\n') {
      if (next === '\r' && raw[i + 1] === '\n') i++;
    } else {
      out += next;
    }
  }
  // Strip UTF-16BE BOM (\xfe\xff) if present
  if (out.startsWith('\u00fe\u00ff')) {
    let utf16 = '';
    for (let i = 2; i + 1 < out.length; i += 2) {
      const code = (out.charCodeAt(i) << 8) | out.charCodeAt(i + 1);
      if (code >= 32 || code === 9 || code === 10) utf16 += String.fromCharCode(code);
    }
    return utf16.trim();
  }
  return out.replace(/[\u0000-\u0008\u000B-\u001F\u007F]/g, ' ').replace(/\s+/g, ' ').trim();
}

function extractPdfInfoField(rawAscii: string, key: 'Title' | 'Author' | 'Subject' | 'CreationDate'): string | null {
  const regex = new RegExp(`/${key}\\s*\\(([^)]{1,600})\\)`);
  const match = rawAscii.match(regex);
  if (!match?.[1]) return null;
  const decoded = decodePdfLiteralString(match[1]);
  return decoded || null;
}

function normalizePdfDate(raw: string | null): string | null {
  if (!raw) return null;
  const clean = raw.replace(/^D:/i, '').trim();
  const m = clean.match(/^(\d{4})(\d{2})?(\d{2})?/);
  if (!m) return null;
  if (m[1] && m[2] && m[3]) return `${m[1]}-${m[2]}-${m[3]}`;
  if (m[1] && m[2]) return `${m[1]}-${m[2]}`;
  return m[1];
}

function extractTextObjectsFromStreamText(streamText: string): string[] {
  const chunks: string[] = [];
  const btEtRegex = /BT([\s\S]{1,12000}?)ET/g;
  let block: RegExpExecArray | null;
  while ((block = btEtRegex.exec(streamText)) !== null) {
    const body = block[1];
    // Literal strings followed by Tj or ' or "
    const litRegex = /\(([^()]*(?:\\.[^()]*)*)\)\s*(?:Tj|'|")/g;
    let m: RegExpExecArray | null;
    while ((m = litRegex.exec(body)) !== null) {
      const txt = decodePdfLiteralString(m[1]);
      if (txt) chunks.push(txt);
    }
    // Array strings [...] TJ
    const arrRegex = /\[([^\]]{1,8000})\]\s*TJ/g;
    let a: RegExpExecArray | null;
    while ((a = arrRegex.exec(body)) !== null) {
      const innerParts: string[] = [];
      const partRegex = /\(([^()]*(?:\\.[^()]*)*)\)/g;
      let p: RegExpExecArray | null;
      while ((p = partRegex.exec(a[1])) !== null) {
        const txt = decodePdfLiteralString(p[1]);
        if (txt) innerParts.push(txt);
      }
      if (innerParts.length > 0) chunks.push(innerParts.join(''));
    }
  }
  return chunks;
}

async function tryInflateBytes(compressed: Uint8Array): Promise<Uint8Array | null> {
  if (typeof DecompressionStream === 'undefined') return null;
  for (const format of ['deflate', 'deflate-raw'] as const) {
    try {
      const ds = new DecompressionStream(format);
      const writer = ds.writable.getWriter();
      const copy = new Uint8Array(compressed.byteLength);
      copy.set(compressed);
      await writer.write(copy);
      await writer.close();
      const reader = ds.readable.getReader();
      const parts: Uint8Array[] = [];
      let total = 0;
      while (true) {
        const { done, value } = await reader.read();
        if (done) break;
        if (value) {
          total += value.byteLength;
          if (total > 512 * 1024) {
            await reader.cancel();
            break;
          }
          parts.push(value);
        }
      }
      const out = new Uint8Array(total);
      let offset = 0;
      for (const part of parts) {
        out.set(part, offset);
        offset += part.byteLength;
      }
      return out;
    } catch {
      // Try next zlib framing format
    }
  }
  return null;
}

function bytesToLatin1(bytes: Uint8Array): string {
  // Chunked conversion avoids call-stack limits on large buffers
  const chunkSize = 32768;
  let out = '';
  for (let i = 0; i < bytes.length; i += chunkSize) {
    const slice = bytes.subarray(i, Math.min(bytes.length, i + chunkSize));
    out += String.fromCharCode(...slice);
  }
  return out;
}

export async function inspectPdfBytes(bytes: Uint8Array, fileName: string): Promise<PdfInspectionResult> {
  const cleanName = fileName.trim() || 'document.pdf';
  if (bytes.byteLength === 0) {
    return {
      ok: false,
      fileName: cleanName,
      byteLength: 0,
      title: null,
      author: null,
      subject: null,
      publishedDate: null,
      extractedText: '',
      extractionStatus: 'invalid_pdf',
      extractionNote: 'PDF file is empty.',
    };
  }
  if (bytes.byteLength > MAX_PDF_BYTES) {
    return {
      ok: false,
      fileName: cleanName,
      byteLength: bytes.byteLength,
      title: null,
      author: null,
      subject: null,
      publishedDate: null,
      extractedText: '',
      extractionStatus: 'invalid_pdf',
      extractionNote: `PDF exceeds the 10 MB local safety cap (${(bytes.byteLength / (1024 * 1024)).toFixed(1)} MB).`,
    };
  }

  const headerSlice = bytesToLatin1(bytes.subarray(0, Math.min(16, bytes.length)));
  if (!headerSlice.startsWith('%PDF-')) {
    return {
      ok: false,
      fileName: cleanName,
      byteLength: bytes.byteLength,
      title: null,
      author: null,
      subject: null,
      publishedDate: null,
      extractedText: '',
      extractionStatus: 'invalid_pdf',
      extractionNote: 'File does not start with a valid %PDF- header.',
    };
  }

  const rawLatin1 = bytesToLatin1(bytes);
  const isEncrypted = /\/Encrypt\s+\d+\s+\d+\s+R/.test(rawLatin1) || /\/Filter\s*\/Standard/.test(rawLatin1);

  const titleFromInfo = extractPdfInfoField(rawLatin1, 'Title');
  const titleFromXmp = rawLatin1.match(/<dc:title>\s*<rdf:Alt>\s*<rdf:li[^>]*>([^<]{1,400})<\/rdf:li>/i)?.[1]?.trim() || null;
  const authorFromInfo = extractPdfInfoField(rawLatin1, 'Author');
  const authorFromXmp = rawLatin1.match(/<dc:creator>\s*<rdf:Seq>\s*<rdf:li[^>]*>([^<]{1,300})<\/rdf:li>/i)?.[1]?.trim() || null;
  const subject = extractPdfInfoField(rawLatin1, 'Subject');
  const publishedDate = normalizePdfDate(extractPdfInfoField(rawLatin1, 'CreationDate'));

  const title = titleFromInfo ?? titleFromXmp;
  const author = authorFromInfo ?? authorFromXmp;

  if (isEncrypted) {
    return {
      ok: true,
      fileName: cleanName,
      byteLength: bytes.byteLength,
      title,
      author,
      subject,
      publishedDate,
      extractedText: '',
      extractionStatus: 'encrypted_or_unsupported',
      extractionNote: 'Encrypted PDF streams cannot be decoded locally; only unencrypted metadata and attachment reference were preserved.',
    };
  }

  const collectedText: string[] = [];
  let totalStreams = 0;
  let unreadableCompressedStreams = 0;

  // Inspect uncompressed BT..ET first
  const directChunks = extractTextObjectsFromStreamText(rawLatin1);
  collectedText.push(...directChunks);

  // Scan bounded stream..endstream blocks (including FlateDecode when DecompressionStream is available)
  let searchPos = 0;
  let scannedStreams = 0;
  while (scannedStreams < MAX_STREAMS_TO_SCAN) {
    const streamToken = rawLatin1.indexOf('stream', searchPos);
    if (streamToken === -1) break;
    const dictStart = Math.max(0, streamToken - 400);
    const dictHeader = rawLatin1.slice(dictStart, streamToken);
    let dataStart = streamToken + 6;
    if (rawLatin1[dataStart] === '\r' && rawLatin1[dataStart + 1] === '\n') dataStart += 2;
    else if (rawLatin1[dataStart] === '\n' || rawLatin1[dataStart] === '\r') dataStart += 1;

    const endStream = rawLatin1.indexOf('endstream', dataStart);
    if (endStream === -1) break;
    searchPos = endStream + 9;
    totalStreams++;

    if (!dictHeader.includes('/FlateDecode')) {
      continue;
    }
    scannedStreams++;
    let dataEnd = endStream;
    if (rawLatin1[dataEnd - 1] === '\n') dataEnd--;
    if (rawLatin1[dataEnd - 1] === '\r') dataEnd--;
    if (dataEnd <= dataStart || dataEnd - dataStart > 512 * 1024) {
      unreadableCompressedStreams++;
      continue;
    }

    const inflated = await tryInflateBytes(bytes.subarray(dataStart, dataEnd));
    if (!inflated) {
      unreadableCompressedStreams++;
      continue;
    }
    const inflatedText = bytesToLatin1(inflated);
    if (inflatedText.includes('BT')) {
      collectedText.push(...extractTextObjectsFromStreamText(inflatedText));
    }
  }

  const joinedText = collectedText
    .join(' ')
    .replace(/\s+/g, ' ')
    .trim()
    .slice(0, MAX_EXTRACTED_TEXT_CHARS);

  let extractionStatus: PdfExtractionStatus;
  let extractionNote: string;
  if (!joinedText) {
    extractionStatus = 'metadata_only';
    extractionNote =
      unreadableCompressedStreams > 0
        ? 'PDF text streams use compressed/custom encoding that could not be decoded in browser; kept attachment reference and metadata only.'
        : 'No extractable text objects found (likely scanned/image PDF); kept attachment reference and metadata only.';
  } else if (unreadableCompressedStreams > 0 || totalStreams > MAX_STREAMS_TO_SCAN || joinedText.length >= MAX_EXTRACTED_TEXT_CHARS) {
    extractionStatus = 'partial_text';
    extractionNote = `Extracted partial local PDF text (${joinedText.length} chars); remaining streams or images require external PDF reader.`;
  } else {
    extractionStatus = 'full_text';
    extractionNote = `Extracted local PDF text (${joinedText.length} chars) from document streams.`;
  }

  return {
    ok: true,
    fileName: cleanName,
    byteLength: bytes.byteLength,
    title,
    author,
    subject,
    publishedDate,
    extractedText: joinedText,
    extractionStatus,
    extractionNote,
  };
}
