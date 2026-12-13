import http from 'node:http';
import fs from 'node:fs';
import path from 'node:path';
import crypto from 'node:crypto';
import { fileURLToPath } from 'node:url';
import { handleAiGatewayRequest } from './server/aiGatewayHandler.js';

const __filename = fileURLToPath(import.meta.url);
const __dirname = path.dirname(__filename);

const PORT = Number(process.env.PORT) || 3000;
const HOST = '0.0.0.0';

const MIME_TYPES = {
  '.html': 'text/html; charset=utf-8',
  '.css': 'text/css; charset=utf-8',
  '.js': 'application/javascript; charset=utf-8',
  '.mjs': 'application/javascript; charset=utf-8',
  '.json': 'application/json; charset=utf-8',
  '.webmanifest': 'application/manifest+json; charset=utf-8',
  '.png': 'image/png',
  '.jpg': 'image/jpeg',
  '.jpeg': 'image/jpeg',
  '.gif': 'image/gif',
  '.svg': 'image/svg+xml',
  '.ico': 'image/x-icon',
  '.woff': 'font/woff',
  '.woff2': 'font/woff2',
  '.ttf': 'font/ttf',
  '.mp4': 'video/mp4',
  '.apk': 'application/vnd.android.package-archive',
  '.zip': 'application/zip',
  '.txt': 'text/plain; charset=utf-8',
  '.sha256': 'text/plain; charset=utf-8'
};

export const FORBIDDEN_PREFIXES = [
  '/src',
  '/app',
  '/native',
  '/android',
  '/gradle',
  '/.gradle',
  '/.git',
  '/tasks',
  '/docs',
  '/tests',
  '/node_modules',
  '/scripts',
  '/package.json',
  '/package-lock.json',
  '/tsconfig.json',
  '/vite.config',
  '/server.js',
  '/server',
  '/firebase',
  '/firestore',
  '/.env',
  '/gradlew'
];

export const FORBIDDEN_EXTENSIONS = ['.keystore', '.jks', '.pem', '.p12', '.kt', '.java', '.kts'];

export const ALLOWED_DOWNLOAD_FILES = new Set([
  'BloomQuest-v3.5.0-debug.apk',
  'BloomQuest-v3.5.0-debug.apk.sha256',
  'BloomQuest-v3.5.0-release.apk',
  'BloomQuest-v3.5.0-release.apk.sha256',
  'Cairn-v3.5.0-debug.apk',
  'Cairn-v3.5.0-debug.apk.sha256',
  'Cairn-v3.5.0-release.apk',
  'Cairn-v3.5.0-release.apk.sha256',
  'BloomQuest-v3.5.0-Web-and-Docs.zip',
  'BloomQuest-v3.5.0-Web-and-Docs.zip.sha256',
  'BloomQuest-v3.5.0-Source-and-AndroidCI.zip',
  'BloomQuest-v3.5.0-Source-and-AndroidCI.zip.sha256',
  'Cairn-v3.5.0-Offline-Web.zip',
  'Cairn-v3.5.0-Complete-Release.zip',
  'mirrors.json',
  'README.txt'
]);

export function isForbiddenRequestPath(rawPath) {
  if (!rawPath || typeof rawPath !== 'string') return true;
  let decoded;
  try {
    decoded = decodeURIComponent(rawPath.split('?')[0]);
  } catch {
    return true;
  }
  const normalized = path.posix.normalize(decoded.replace(/\\/g, '/'));
  const lower = normalized.toLowerCase();

  if (normalized.includes('..') || lower.includes('\0')) {
    return true;
  }

  for (const prefix of FORBIDDEN_PREFIXES) {
    if (lower === prefix || lower.startsWith(`${prefix}/`) || lower.startsWith(`${prefix}.`)) {
      return true;
    }
  }

  for (const ext of FORBIDDEN_EXTENSIONS) {
    if (lower.endsWith(ext)) {
      return true;
    }
  }

  return false;
}

export function resolveSafeStaticFile(reqPath, rootDir = __dirname) {
  let decoded;
  try {
    decoded = decodeURIComponent((reqPath || '/').split('?')[0]);
  } catch {
    return null;
  }

  const normalized = path.posix.normalize(decoded.replace(/\\/g, '/')).replace(/^\/+/, '');
  const relative = normalized === '' || normalized === '.' ? 'index.html' : normalized;

  const distRoot = path.resolve(rootDir, 'dist');
  const publicRoot = path.resolve(rootDir, 'public');
  const candidates = [distRoot, publicRoot];

  for (const baseDir of candidates) {
    if (!fs.existsSync(baseDir)) continue;
    const candidate = path.resolve(baseDir, relative);
    if (candidate !== baseDir && !candidate.startsWith(baseDir + path.sep)) {
      return null;
    }
    try {
      const stat = fs.statSync(candidate);
      if (stat.isFile()) {
        return candidate;
      }
      if (stat.isDirectory()) {
        const indexInDir = path.join(candidate, 'index.html');
        if (fs.existsSync(indexInDir) && fs.statSync(indexInDir).isFile()) {
          return indexInDir;
        }
      }
    } catch {
      // check next baseDir
    }
  }

  // SPA fallback only from dist/index.html or root index.html for extension-less routes
  if (!path.extname(relative)) {
    const distIndex = path.join(distRoot, 'index.html');
    if (fs.existsSync(distIndex)) return distIndex;
    const rootIndex = path.join(rootDir, 'index.html');
    if (fs.existsSync(rootIndex)) return rootIndex;
  }

  return null;
}

function computeFileSha256(filePath) {
  const hash = crypto.createHash('sha256');
  hash.update(fs.readFileSync(filePath));
  return hash.digest('hex');
}

function readMirrorsConfig(rootDir = __dirname) {
  try {
    const mirrorsPath = path.join(rootDir, 'public/downloads/mirrors.json');
    if (fs.existsSync(mirrorsPath)) {
      const parsed = JSON.parse(fs.readFileSync(mirrorsPath, 'utf8'));
      if (Array.isArray(parsed)) return parsed;
      if (parsed && Array.isArray(parsed.mirrors)) return parsed.mirrors;
    }
  } catch {
    // ignore malformed json
  }
  return [];
}

function resolveApkDeliverable(fileName = 'Cairn-v3.5.0-release.apk', rootDir = __dirname) {
  const safeName = path.basename(fileName);
  const isApk = safeName.endsWith('.apk');
  const isDebugApk = isApk && safeName.toLowerCase().includes('debug');
  const candidates = isApk
    ? [
        path.join(rootDir, 'public/downloads', safeName),
        isDebugApk
          ? path.join(rootDir, 'native/app/build/outputs/apk/debug/app-debug.apk')
          : path.join(rootDir, 'native/app/build/outputs/apk/release/app-release.apk')
      ]
    : [
        path.join(rootDir, 'public/downloads', safeName)
      ];

  for (const candidate of candidates) {
    if (fs.existsSync(candidate) && fs.statSync(candidate).isFile()) {
      const stat = fs.statSync(candidate);
      return {
        exists: true,
        path: candidate,
        size: stat.size,
        sha256: isApk ? computeFileSha256(candidate) : null
      };
    }
  }
  return { exists: false, path: null, size: 0, sha256: null };
}

function getCorsOriginHeader(req) {
  const origin = req.headers?.origin;
  if (!origin) return null;
  if (
    origin === 'http://localhost:3000' ||
    origin === 'http://127.0.0.1:3000' ||
    origin === 'https://appassets.androidplatform.net' ||
    /^https:\/\/[a-z0-9-]+\.(aistudio\.google\.com|usercontent\.goog)$/i.test(origin)
  ) {
    return origin;
  }
  return null;
}

export function createAppServer(rootDir = __dirname) {
  return http.createServer((req, res) => {
    const allowedOrigin = getCorsOriginHeader(req);
    if (allowedOrigin) {
      res.setHeader('Access-Control-Allow-Origin', allowedOrigin);
      res.setHeader('Vary', 'Origin');
    }
    res.setHeader('Access-Control-Allow-Methods', 'GET, POST, OPTIONS');
    res.setHeader('Access-Control-Allow-Headers', 'Content-Type');
    res.setHeader('X-Content-Type-Options', 'nosniff');
    res.setHeader('Referrer-Policy', 'no-referrer');

    if (req.method === 'OPTIONS') {
      res.writeHead(204);
      res.end();
      return;
    }

    const reqUrl = req.url || '/';
    const cleanUrl = reqUrl.split('?')[0];

    if (cleanUrl.startsWith('/api/ai/')) {
      void handleAiGatewayRequest(req, res).catch((err) => {
        if (!res.writableEnded) {
          res.writeHead(500, { 'Content-Type': 'application/json' });
          res.end(JSON.stringify({ ok: false, error: err?.message || 'AI gateway failure' }));
        }
      });
      return;
    }

    if (req.method !== 'GET' && req.method !== 'HEAD') {
      res.writeHead(405, { 'Content-Type': 'application/json' });
      res.end(JSON.stringify({ status: 'error', error: 'Method not allowed' }));
      return;
    }

    if (cleanUrl === '/healthz' || cleanUrl === '/api/health') {
      res.writeHead(200, { 'Content-Type': 'application/json' });
      res.end(JSON.stringify({ status: 'ok', app: 'BloomQuest / Cairn', version: '3.5.0', port: PORT }));
      return;
    }

    if (isForbiddenRequestPath(reqUrl)) {
      res.writeHead(403, { 'Content-Type': 'application/json' });
      res.end(JSON.stringify({ status: 'forbidden', error: 'Access denied' }));
      return;
    }

    if (cleanUrl === '/api/apk-status') {
      const apk = resolveApkDeliverable('Cairn-v3.5.0-release.apk', rootDir);
      const debugApk = resolveApkDeliverable('Cairn-v3.5.0-debug.apk', rootDir);
      const sourceZip = resolveApkDeliverable('BloomQuest-v3.5.0-Source-and-AndroidCI.zip', rootDir);
      const webZip = resolveApkDeliverable('BloomQuest-v3.5.0-Web-and-Docs.zip', rootDir);
      const mirrors = readMirrorsConfig(rootDir);

      res.writeHead(200, {
        'Content-Type': 'application/json',
        'Cache-Control': 'no-store'
      });
      res.end(JSON.stringify({
        app: 'Cairn',
        version: '3.5.0',
        apkAvailable: apk.exists,
        apkFileName: 'Cairn-v3.5.0-release.apk',
        apkVariant: 'Signed Release APK',
        apkSize: apk.size,
        apkSha256: apk.sha256,
        apkDownloadUrl: '/downloads/Cairn-v3.5.0-release.apk',
        debugApkAvailable: debugApk.exists,
        debugApkFileName: 'Cairn-v3.5.0-debug.apk',
        debugApkSize: debugApk.size,
        debugApkSha256: debugApk.sha256,
        debugApkDownloadUrl: '/downloads/Cairn-v3.5.0-debug.apk',
        zipAvailable: sourceZip.exists,
        zipFileName: 'BloomQuest-v3.5.0-Source-and-AndroidCI.zip',
        zipDownloadUrl: '/downloads/BloomQuest-v3.5.0-Source-and-AndroidCI.zip',
        zipSize: sourceZip.size,
        webBundleAvailable: webZip.exists,
        webBundleFileName: 'BloomQuest-v3.5.0-Web-and-Docs.zip',
        webBundleDownloadUrl: '/downloads/BloomQuest-v3.5.0-Web-and-Docs.zip',
        webBundleSize: webZip.size,
        webZipAvailable: webZip.exists,
        webZipFileName: 'BloomQuest-v3.5.0-Web-and-Docs.zip',
        webZipDownloadUrl: '/downloads/BloomQuest-v3.5.0-Web-and-Docs.zip',
        webZipSize: webZip.size,
        mirrors,
        repoUrl: 'https://github.com/mobinis/Self-care-and-life-changing-v3',
        actionsUrl: 'https://github.com/mobinis/Self-care-and-life-changing-v3/actions/workflows/native.yml',
        releasesUrl: 'https://github.com/mobinis/Self-care-and-life-changing-v3/releases'
      }));
      return;
    }

    if (cleanUrl.startsWith('/downloads/')) {
      const requestedBase = path.basename(cleanUrl);
      if (!ALLOWED_DOWNLOAD_FILES.has(requestedBase)) {
        res.writeHead(404, { 'Content-Type': 'application/json' });
        res.end(JSON.stringify({ status: 'error', error: 'Requested deliverable not found' }));
        return;
      }

      const deliverable = resolveApkDeliverable(requestedBase, rootDir);
      if (!deliverable.exists || !deliverable.path) {
        res.writeHead(404, { 'Content-Type': 'application/json' });
        res.end(JSON.stringify({
          status: 'error',
          error: 'Deliverable not found on disk',
          requestedFile: requestedBase
        }));
        return;
      }

      const ext = path.extname(requestedBase).toLowerCase();
      const contentType = MIME_TYPES[ext] || 'application/octet-stream';
      res.writeHead(200, {
        'Content-Type': contentType,
        'Content-Length': deliverable.size,
        'Content-Disposition': ext === '.json' || ext === '.txt' ? 'inline' : `attachment; filename="${requestedBase}"`
      });
      if (req.method === 'HEAD') {
        res.end();
        return;
      }
      fs.createReadStream(deliverable.path).pipe(res);
      return;
    }

    const staticFile = resolveSafeStaticFile(reqUrl, rootDir);
    if (!staticFile) {
      res.writeHead(404, { 'Content-Type': 'text/plain; charset=utf-8' });
      res.end('404 Not Found');
      return;
    }

    const ext = path.extname(staticFile).toLowerCase();
    const contentType = MIME_TYPES[ext] || 'application/octet-stream';
    fs.readFile(staticFile, (err, content) => {
      if (err) {
        res.writeHead(500, { 'Content-Type': 'text/plain; charset=utf-8' });
        res.end('500 Internal Server Error');
        return;
      }
      res.writeHead(200, { 'Content-Type': contentType });
      if (req.method === 'HEAD') {
        res.end();
      } else {
        res.end(content);
      }
    });
  });
}

if (process.argv[1] && path.resolve(process.argv[1]) === path.resolve(__filename)) {
  const server = createAppServer();
  server.on('error', (err) => {
    if (err.code === 'EADDRINUSE') {
      console.log(`[BloomQuest Server] Port ${PORT} already in use and active.`);
      process.exit(0);
    } else {
      console.error('[BloomQuest Server Error]', err);
      process.exit(1);
    }
  });
  server.listen(PORT, HOST, () => {
    console.log(`[BloomQuest Server] Running at http://${HOST}:${PORT}`);
  });
}


