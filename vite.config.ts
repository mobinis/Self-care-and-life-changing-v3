import crypto from 'node:crypto';
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';
import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';
import tailwindcss from '@tailwindcss/vite';

function sanitizeToken(raw: string | undefined, fallback: string): string {
  const cleaned = (raw ?? '').trim().replace(/[^A-Za-z0-9._:/+-]/g, '').slice(0, 64);
  return cleaned.length > 0 ? cleaned : fallback;
}

function computeWebSourceHash(srcDir: string): string {
  const hash = crypto.createHash('sha256');
  const exts = new Set(['.ts', '.tsx', '.css', '.html', '.json']);
  const walk = (dir: string): string[] => {
    const out: string[] = [];
    if (!fs.existsSync(dir)) return out;
    for (const entry of fs.readdirSync(dir, { withFileTypes: true })) {
      const full = path.join(dir, entry.name);
      if (entry.isDirectory()) {
        if (entry.name === 'node_modules' || entry.name === 'dist') continue;
        out.push(...walk(full));
      } else if (exts.has(path.extname(entry.name).toLowerCase())) {
        out.push(full);
      }
    }
    return out;
  };
  const files = walk(srcDir).sort();
  for (const file of files) {
    hash.update(path.relative(srcDir, file));
    hash.update('\0');
    hash.update(fs.readFileSync(file));
    hash.update('\0');
  }
  return hash.digest('hex').slice(0, 12);
}

const configDir = path.dirname(fileURLToPath(import.meta.url));
const pkg = JSON.parse(fs.readFileSync(path.resolve(configDir, 'package.json'), 'utf-8')) as {
  version?: string;
};

const cairnBuildIdentity = {
  appKind: 'Web Companion Preview (React — NOT Native Android Compose)',
  versionName: sanitizeToken(pkg.version, '3.6.0'),
  gitSha: sanitizeToken(
    process.env.VITE_CAIRN_GIT_COMMIT || process.env.GITHUB_SHA,
    'local-workspace'
  ),
  buildRunId: sanitizeToken(
    process.env.VITE_CAIRN_BUILD_RUN_ID || process.env.GITHUB_RUN_ID,
    'local-dev'
  ),
  debugMarker: sanitizeToken(process.env.VITE_CAIRN_DEBUG_MARKER, ''),
  sourceHash: computeWebSourceHash(path.resolve(configDir, 'src')),
  buildTimeUtc: new Date().toISOString().replace(/\.\d{3}Z$/, 'Z'),
};

export default defineConfig({
  plugins: [react(), tailwindcss()],
  define: {
    __CAIRN_BUILD_IDENTITY__: JSON.stringify(cairnBuildIdentity),
  },
  server: {
    port: 3000,
    host: '0.0.0.0',
    hmr: false,
  },
  preview: {
    port: 3000,
    host: '0.0.0.0',
  },
});
