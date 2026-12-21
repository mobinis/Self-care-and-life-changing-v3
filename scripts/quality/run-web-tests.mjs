#!/usr/bin/env node
import { globSync, existsSync } from 'node:fs';
import { spawnSync } from 'node:child_process';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const __filename = fileURLToPath(import.meta.url);
const __dirname = path.dirname(__filename);
const repoRoot = path.resolve(__dirname, '..', '..');

const testFiles = [
  ...globSync('src/**/*.test.ts', { cwd: repoRoot }),
  ...globSync('src/**/*.test.tsx', { cwd: repoRoot }),
].sort();

if (testFiles.length === 0) {
  console.error('ERROR: No web unit test files found matching src/**/*.test.{ts,tsx}');
  process.exit(1);
}

const localTsx = path.join(
  repoRoot,
  'node_modules',
  '.bin',
  process.platform === 'win32' ? 'tsx.cmd' : 'tsx'
);

let cmd;
let args;
if (existsSync(localTsx)) {
  cmd = localTsx;
  args = ['--test', ...testFiles];
} else {
  cmd = process.platform === 'win32' ? 'npx.cmd' : 'npx';
  args = ['--yes', 'tsx', '--test', ...testFiles];
}

console.log(`Running ${testFiles.length} web test files via ${path.basename(cmd)}...`);
const result = spawnSync(cmd, args, {
  cwd: repoRoot,
  stdio: 'inherit',
  shell: process.platform === 'win32',
});

if (result.error) {
  console.error(result.error);
  process.exit(1);
}

process.exit(result.status ?? 1);
