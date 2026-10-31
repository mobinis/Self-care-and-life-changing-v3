import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';
import tailwindcss from '@tailwindcss/vite';
import fs from 'node:fs';
import path from 'node:path';

// https://vite.dev/config/
export default defineConfig({
  plugins: [
    react(),
    tailwindcss(),
    {
      name: 'apk-downloads-server',
      configureServer(server) {
        server.middlewares.use((req, res, next) => {
          if (!req.url) return next();
          const cleanUrl = req.url.split('?')[0];

          if (cleanUrl === '/downloads/BloomQuest-Restored-Checkpoint.apk') {
            const filePath = path.resolve(__dirname, 'app/build/outputs/apk/debug/app-debug.apk');
            if (fs.existsSync(filePath)) {
              const stat = fs.statSync(filePath);
              res.writeHead(200, {
                'Content-Type': 'application/vnd.android.package-archive',
                'Content-Length': stat.size,
                'Content-Disposition': 'attachment; filename="BloomQuest-Restored-Checkpoint.apk"'
              });
              fs.createReadStream(filePath).pipe(res);
              return;
            } else {
              res.writeHead(404, { 'Content-Type': 'application/json' });
              res.end(JSON.stringify({
                error: 'APK deliverable not found on disk. Build with GitHub Actions (.github/workflows/build-apk.yml) or download from Releases.'
              }));
              return;
            }
          }

          if (cleanUrl === '/downloads/BloomQuest-Restored-Checkpoint-Android.zip') {
            const filePath = path.resolve(__dirname, 'app/build/outputs/apk/debug/BloomQuest-Restored-Checkpoint-Android.zip');
            if (fs.existsSync(filePath)) {
              const stat = fs.statSync(filePath);
              res.writeHead(200, {
                'Content-Type': 'application/zip',
                'Content-Length': stat.size,
                'Content-Disposition': 'attachment; filename="BloomQuest-Restored-Checkpoint-Android.zip"'
              });
              fs.createReadStream(filePath).pipe(res);
              return;
            } else {
              res.writeHead(404, { 'Content-Type': 'application/json' });
              res.end(JSON.stringify({
                error: 'ZIP deliverable not found on disk. Build with GitHub Actions (.github/workflows/build-apk.yml) or download from Releases.'
              }));
              return;
            }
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
