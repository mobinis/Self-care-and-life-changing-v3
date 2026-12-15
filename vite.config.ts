import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';
import tailwindcss from '@tailwindcss/vite';
import { VitePWA } from 'vite-plugin-pwa';
import fs from 'node:fs';
import path from 'node:path';
import crypto from 'node:crypto';
import { handleAiGatewayRequest } from './server/aiGatewayHandler.js';

function computeFileSha256(filePath: string): string {
  const hash = crypto.createHash('sha256');
  hash.update(fs.readFileSync(filePath));
  return hash.digest('hex');
}

function readMirrorsConfig(): Array<{ name: string; url: string; sha256?: string; verified?: boolean }> {
  try {
    const mirrorsPath = path.resolve(__dirname, 'public/downloads/mirrors.json');
    if (fs.existsSync(mirrorsPath)) {
      const parsed = JSON.parse(fs.readFileSync(mirrorsPath, 'utf8'));
      if (Array.isArray(parsed)) return parsed;
      if (parsed && Array.isArray(parsed.mirrors)) return parsed.mirrors;
    }
  } catch {
    // ignore invalid mirrors.json
  }
  return [];
}

function resolveDeliverable(fileName: string): {
  resolvedPath: string | null;
  exists: boolean;
  fileSize: number;
  sha256: string | null;
} {
  const safeBase = path.basename(fileName);
  const isApk = safeBase.endsWith('.apk');
  const isDebugApk = isApk && safeBase.toLowerCase().includes('debug');
  const candidates = isApk
    ? [
        path.resolve(__dirname, 'public/downloads', safeBase),
        isDebugApk
          ? path.resolve(__dirname, 'native/app/build/outputs/apk/debug/app-debug.apk')
          : path.resolve(__dirname, 'native/app/build/outputs/apk/release/app-release.apk')
      ]
    : [
        path.resolve(__dirname, 'public/downloads', safeBase)
      ];

  for (const candidatePath of candidates) {
    if (fs.existsSync(candidatePath) && fs.statSync(candidatePath).isFile()) {
      const stat = fs.statSync(candidatePath);
      return {
        resolvedPath: candidatePath,
        exists: true,
        fileSize: stat.size,
        sha256: isApk ? computeFileSha256(candidatePath) : null
      };
    }
  }

  return {
    resolvedPath: null,
    exists: false,
    fileSize: 0,
    sha256: null
  };
}

const ALLOWED_DOWNLOAD_FILES = new Set([
  'BloomQuest-v3.5.0-Web-and-Docs.zip',
  'BloomQuest-v3.5.0-Web-and-Docs.zip.sha256',
  'BloomQuest-v3.5.0-Source-and-AndroidCI.zip',
  'BloomQuest-v3.5.0-Source-and-AndroidCI.zip.sha256',
  'BloomQuest-v3.5.0-debug.apk',
  'BloomQuest-v3.5.0-debug.apk.sha256',
  'BloomQuest-v3.5.0-release.apk',
  'BloomQuest-v3.5.0-release.apk.sha256',
  'Cairn-v3.5.0-Offline-Web.zip',
  'Cairn-v3.5.0-Complete-Release.zip',
  'Cairn-v3.5.0-debug.apk',
  'Cairn-v3.5.0-debug.apk.sha256',
  'Cairn-v3.6.0-debug.apk',
  'Cairn-v3.6.0-debug.apk.sha256',
  'Cairn-v3.5.0-release.apk',
  'Cairn-v3.5.0-release.apk.sha256',
  'mirrors.json',
  'README.txt'
]);

export default defineConfig({
  base: './',
  plugins: [
    react(),
    tailwindcss(),
    VitePWA({
      registerType: 'autoUpdate',
      includeAssets: ['icon.svg', 'apple-touch-icon.png', 'pwa-192x192.png', 'pwa-512x512.png', 'pwa-maskable-512x512.png', 'favicon.png'],
      manifest: {
        id: '/',
        name: 'Cairn',
        short_name: 'Cairn',
        description: 'Small stones, steady days. Offline behavioral companion for repeatable life systems, time blocking, active recall, and daily reflection.',
        theme_color: '#E4572E',
        background_color: '#0C0C0C',
        display: 'standalone',
        start_url: '/',
        scope: '/',
        icons: [
          {
            src: '/pwa-192x192.png',
            sizes: '192x192',
            type: 'image/png',
            purpose: 'any'
          },
          {
            src: '/pwa-512x512.png',
            sizes: '512x512',
            type: 'image/png',
            purpose: 'any'
          },
          {
            src: '/pwa-maskable-512x512.png',
            sizes: '512x512',
            type: 'image/png',
            purpose: 'maskable'
          }
        ]
      },
      workbox: {
        globPatterns: ['**/*.{js,css,html,ico,png,svg,woff,woff2,bloomplugin}'],
        globIgnores: ['**/downloads/*.apk', '**/downloads/*.zip', '**/assets/aistudio/**', '**/*.zip', '**/*.apk'],
        maximumFileSizeToCacheInBytes: 8 * 1024 * 1024
      },
      devOptions: {
        enabled: false,
        type: 'module'
      }
    }),
    {
      name: 'apk-downloads-server',
      configureServer(server) {
        server.middlewares.use((req, res, next) => {
          if (!req.url) return next();
          const cleanUrl = req.url.split('?')[0];
          const lowerUrl = cleanUrl.toLowerCase();

          // Block accidental exposure of secrets/keystores/android internals
          if (
            lowerUrl.startsWith('/.env') ||
            lowerUrl.startsWith('/.git') ||
            lowerUrl.startsWith('/app/') ||
            lowerUrl.startsWith('/native/') ||
            lowerUrl.startsWith('/android/') ||
            lowerUrl.startsWith('/server/') ||
            lowerUrl === '/firestore.rules' ||
            lowerUrl.endsWith('.keystore') ||
            lowerUrl.endsWith('.jks')
          ) {
            res.writeHead(403, { 'Content-Type': 'application/json' });
            res.end(JSON.stringify({ status: 'forbidden', error: 'Access denied' }));
            return;
          }

          if (cleanUrl.startsWith('/api/ai/')) {
            void handleAiGatewayRequest(req, res).catch((err) => {
              if (!res.writableEnded) {
                res.writeHead(500, { 'Content-Type': 'application/json' });
                res.end(JSON.stringify({ ok: false, error: err?.message || 'AI gateway failure' }));
              }
            });
            return;
          }

          if (cleanUrl === '/api/apk-status') {
            const apkResolution = resolveDeliverable('Cairn-v3.5.0-release.apk');
            const debugApkResolution = resolveDeliverable('Cairn-v3.6.0-debug.apk');
            const zipResolution = resolveDeliverable('BloomQuest-v3.5.0-Source-and-AndroidCI.zip');
            const webZipResolution = resolveDeliverable('BloomQuest-v3.5.0-Web-and-Docs.zip');
            const mirrors = readMirrorsConfig();

            res.writeHead(200, {
              'Content-Type': 'application/json',
              'X-Content-Type-Options': 'nosniff',
              'Cache-Control': 'no-store'
            });
            res.end(JSON.stringify({
              app: 'Cairn',
              version: '3.6.0',
              apkAvailable: apkResolution.exists,
              apkFileName: 'Cairn-v3.5.0-release.apk',
              apkVariant: 'Signed Release APK',
              apkSize: apkResolution.fileSize,
              apkSha256: apkResolution.sha256,
              apkDownloadUrl: '/downloads/Cairn-v3.5.0-release.apk',
              debugApkAvailable: debugApkResolution.exists,
              debugApkFileName: 'Cairn-v3.6.0-debug.apk',
              debugApkSize: debugApkResolution.fileSize,
              debugApkSha256: debugApkResolution.sha256,
              debugApkDownloadUrl: '/downloads/Cairn-v3.6.0-debug.apk',
              zipAvailable: zipResolution.exists,
              zipFileName: 'BloomQuest-v3.5.0-Source-and-AndroidCI.zip',
              zipSize: zipResolution.fileSize,
              zipDownloadUrl: '/downloads/BloomQuest-v3.5.0-Source-and-AndroidCI.zip',
              webBundleAvailable: webZipResolution.exists,
              webBundleFileName: 'BloomQuest-v3.5.0-Web-and-Docs.zip',
              webBundleSize: webZipResolution.fileSize,
              webBundleDownloadUrl: '/downloads/BloomQuest-v3.5.0-Web-and-Docs.zip',
              webZipAvailable: webZipResolution.exists,
              webZipFileName: 'BloomQuest-v3.5.0-Web-and-Docs.zip',
              webZipSize: webZipResolution.fileSize,
              webZipDownloadUrl: '/downloads/BloomQuest-v3.5.0-Web-and-Docs.zip',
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

            const resolution = resolveDeliverable(requestedBase);
            if (resolution.exists && resolution.resolvedPath) {
              const ext = path.extname(requestedBase).toLowerCase();
              const contentType = ext === '.apk'
                ? 'application/vnd.android.package-archive'
                : ext === '.zip'
                  ? 'application/zip'
                  : ext === '.json'
                    ? 'application/json'
                    : 'text/plain; charset=utf-8';
              res.writeHead(200, {
                'Content-Type': contentType,
                'Content-Length': resolution.fileSize,
                'Content-Disposition': ext === '.json' || ext === '.txt' ? 'inline' : `attachment; filename="${requestedBase}"`,
                'X-Content-Type-Options': 'nosniff'
              });
              if (req.method === 'HEAD') {
                res.end();
                return;
              }
              fs.createReadStream(resolution.resolvedPath).pipe(res);
              return;
            }

            res.writeHead(404, { 'Content-Type': 'application/json' });
            res.end(JSON.stringify({
              status: 'error',
              error: 'Deliverable not found',
              requestedFile: requestedBase
            }));
            return;
          }

          next();
        });
      }
    }
  ],
  server: {
    host: '0.0.0.0',
    port: 3000,
    allowedHosts: true,
  },
});

