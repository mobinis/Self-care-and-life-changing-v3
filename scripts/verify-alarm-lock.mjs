import fs from 'node:fs';
import path from 'node:path';
import crypto from 'node:crypto';
import { fileURLToPath } from 'node:url';

const __filename = fileURLToPath(import.meta.url);
const __dirname = path.dirname(__filename);
const ROOT = path.resolve(__dirname, '..');

/**
 * Canonical SHA-256 baseline recorded in BETA_AUDIT.md before Beta Redesign edits.
 * Any modification to these protected alarm / reminder / native bridge files
 * must fail `npm run verify:alarm-lock` unless explicitly authorized in a dedicated alarm task.
 */
const PROTECTED_ALARM_BASELINES = {
  'src/services/nativeReminderBridge.ts':
    'a2793791051c2ce1ab0b3776e4dc113daefb3286cafdc2696dd5852039b2c5d3',
  'src/services/NativeAlarmBridge.ts':
    'e703634490d6712329a9018cebde068219f0d24cb37770659e2c68432897397f',
  'src/utils/adaptiveReminderEngine.ts':
    'fa8f073a3d7cc39fd82ddb520e7991d3ab4baba56cbdbc959708be080bf38be7',
  'src/services/mediaStore.ts':
    '1b58c1ab579a4ffe9afdc14d31c06955d0b2f51d5aff3175a751e45af102ba78',
  'src/components/reminders/AdaptiveReminderCenterModal.tsx':
    '7b35affb09c6fc5a51185e265588f0a9d0f6282bc2f6d093724af8130f4752b7',
  'src/components/reminders/HighPriorityAlarmModal.tsx':
    '37f07bee3d187e04b69d4502ff7a3a0c12c625eb23fece5c4c5f53417cf85ee0',
  'src/components/reminders/MultiDayAlarmManager.tsx':
    '969aba5bec0b0aa7d68068c9b249437ed05a19ee102d74a85b9fd26aaf1e9bba',
};

let failures = 0;

for (const [relPath, expectedHash] of Object.entries(PROTECTED_ALARM_BASELINES)) {
  const fullPath = path.join(ROOT, relPath);
  if (!fs.existsSync(fullPath)) {
    console.error(`[ALARM-LOCK FAIL] Missing protected file: ${relPath}`);
    failures++;
    continue;
  }
  const content = fs.readFileSync(fullPath);
  const actualHash = crypto.createHash('sha256').update(content).digest('hex');
  if (actualHash !== expectedHash) {
    console.error(
      `[ALARM-LOCK FAIL] Checksum mismatch for ${relPath}\n  expected: ${expectedHash}\n  actual:   ${actualHash}`
    );
    failures++;
  }
}

if (failures > 0) {
  console.error(`\nAlarm/Native lock check failed (${failures} violation(s)).`);
  process.exit(1);
}

console.log(
  `[ALARM-LOCK OK] All ${Object.keys(PROTECTED_ALARM_BASELINES).length} protected alarm/native files match baseline SHA-256 checksums.`
);
