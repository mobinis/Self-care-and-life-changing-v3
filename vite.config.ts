import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';
import tailwindcss from '@tailwindcss/vite';
import { VitePWA } from 'vite-plugin-pwa';
import fs from 'node:fs';
import path from 'node:path';
import crypto from 'node:crypto';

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
  const candidates = isApk
    ? [
        path.resolve(__dirname, 'android/app/build/outputs/apk/debug/app-debug.apk'),
        path.resolve(__dirname, 'public/downloads/BloomQuest-v5.apk'),
        path.resolve(__dirname, 'app/build/outputs/apk/release/app-release.apk'),
        path.resolve(__dirname, 'app/build/outputs/apk/debug/app-debug.apk'),
        path.resolve(__dirname, 'app/build/outputs/apk/debug', safeBase),
        path.resolve(__dirname, 'public/downloads/BloomQuest-Restored-Checkpoint.apk'),
        path.resolve(__dirname, 'public/downloads', safeBase)
      ]
    : [
        path.resolve(__dirname, 'public/downloads', safeBase),
        path.resolve(__dirname, 'app/build/outputs/apk/release', safeBase),
        path.resolve(__dirname, 'app/build/outputs/apk/debug', safeBase)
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
  'BloomQuest-v3.4.0-debug.apk',
  'BloomQuest-latest-debug.apk',
  'SelfCareHero-v3.0.0-rebootfix-b4-tester-debug.apk',
  'BloomQuest-v5.apk',
  'BloomQuest-Restored-Checkpoint.apk',
  'BloomQuest-v2.5.0.apk',
  'BloomQuest-Restored-Checkpoint-Android.zip',
  'bloomquest-release.zip',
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
        name: 'BloomQuest',
        short_name: 'BloomQuest',
        description: 'Offline mindful companion for habit mastery, deep focus, skill progression, and personal growth.',
        theme_color: '#87A96B',
        background_color: '#1E241B',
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
        globPatterns: ['**/*.{js,css,html,ico,png,svg,woff,woff2}'],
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
            lowerUrl.startsWith('/android/') ||
            lowerUrl === '/firestore.rules' ||
            lowerUrl.endsWith('.keystore') ||
            lowerUrl.endsWith('.jks')
          ) {
            res.writeHead(403, { 'Content-Type': 'application/json' });
            res.end(JSON.stringify({ status: 'forbidden', error: 'Access denied' }));
            return;
          }

          if (cleanUrl === '/api/apk-status') {
            const apkResolution = resolveDeliverable('BloomQuest-v5.apk');
            const zipResolution = resolveDeliverable('BloomQuest-Restored-Checkpoint-Android.zip');
            const mirrors = readMirrorsConfig();

            res.writeHead(200, {
              'Content-Type': 'application/json',
              'X-Content-Type-Options': 'nosniff',
              'Cache-Control': 'no-store'
            });
            res.end(JSON.stringify({
              apkAvailable: apkResolution.exists,
              apkFileName: 'BloomQuest-v5.apk',
              apkSize: apkResolution.fileSize,
              apkSha256: apkResolution.sha256,
              apkDownloadUrl: '/downloads/BloomQuest-v5.apk',
              legacyDownloadUrl: '/downloads/BloomQuest-Restored-Checkpoint.apk',
              zipAvailable: zipResolution.exists,
              zipSize: zipResolution.fileSize,
              mirrors,
              repoUrl: 'https://github.com/mobinis/Self-care-and-life-changing-v3',
              actionsUrl: 'https://github.com/mobinis/Self-care-and-life-changing-v3/actions/workflows/build-apk.yml',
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
                'Content-Disposition': ext === '.json' ? 'inline' : `attachment; filename="${requestedBase}"`,
                'X-Content-Type-Options': 'nosniff'
              });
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

