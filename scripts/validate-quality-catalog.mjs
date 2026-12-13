/**
 * scripts/validate-quality-catalog.mjs
 * Validates schema, completeness, uniqueness, and enum integrity for all quality checks
 * in docs/quality/catalog/. Fails process if count < 1,200 or any record is invalid.
 */

import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const __filename = fileURLToPath(import.meta.url);
const __dirname = path.dirname(__filename);
const catalogDir = path.resolve(__dirname, '../docs/quality/catalog');

const REQUIRED_FIELDS = [
  'id', 'domain', 'subdomain', 'platform', 'module', 'feature', 'title',
  'preconditions', 'steps', 'expected_result', 'actual_result', 'status',
  'evidence_ref', 'severity', 'test_layer', 'automated', 'owner_file'
];

const ALLOWED_STATUSES = new Set(['PASS', 'FAIL', 'BLOCKED', 'NOT RUN']);
const ALLOWED_SEVERITIES = new Set(['CRITICAL', 'HIGH', 'MEDIUM', 'LOW']);
const ALLOWED_TEST_LAYERS = new Set(['unit_contract', 'ui_integration', 'emulator', 'physical_device', 'web_preview']);
const ALLOWED_PLATFORMS = new Set(['native_android', 'web_preview', 'cross_platform', 'server_gateway']);

export function validateCatalog(dir = catalogDir) {
  if (!fs.existsSync(dir)) {
    throw new Error(`Catalog directory does not exist: ${dir}`);
  }

  const files = fs.readdirSync(dir).filter(f => f.endsWith('.jsonl'));
  if (files.length === 0) {
    throw new Error(`No .jsonl files found in ${dir}`);
  }

  let totalCount = 0;
  const seenIds = new Set();
  const domainCounts = {};
  const platformCounts = {};
  const statusCounts = {};
  const layerCounts = {};
  const severityCounts = {};

  for (const file of files) {
    const fullPath = path.join(dir, file);
    const content = fs.readFileSync(fullPath, 'utf8');
    const lines = content.split('\n').filter(line => line.trim().length > 0);

    for (let lineNum = 1; lineNum <= lines.length; lineNum++) {
      const line = lines[lineNum - 1];
      let record;
      try {
        record = JSON.parse(line);
      } catch (err) {
        throw new Error(`Invalid JSON at ${file}:${lineNum}: ${err.message}`);
      }

      totalCount++;

      // Check required fields
      for (const field of REQUIRED_FIELDS) {
        if (record[field] === undefined || record[field] === null || record[field] === '') {
          throw new Error(`Missing or empty required field '${field}' at ${file}:${lineNum} (id: ${record.id})`);
        }
      }

      // Check ID uniqueness
      if (seenIds.has(record.id)) {
        throw new Error(`Duplicate check ID '${record.id}' found at ${file}:${lineNum}`);
      }
      seenIds.add(record.id);

      // Validate enums
      if (!ALLOWED_STATUSES.has(record.status)) {
        throw new Error(`Invalid status '${record.status}' at ${record.id}`);
      }
      if (!ALLOWED_SEVERITIES.has(record.severity)) {
        throw new Error(`Invalid severity '${record.severity}' at ${record.id}`);
      }
      if (!ALLOWED_TEST_LAYERS.has(record.test_layer)) {
        throw new Error(`Invalid test_layer '${record.test_layer}' at ${record.id}`);
      }
      if (!ALLOWED_PLATFORMS.has(record.platform)) {
        throw new Error(`Invalid platform '${record.platform}' at ${record.id}`);
      }
      if (typeof record.automated !== 'boolean') {
        throw new Error(`Field 'automated' must be a boolean at ${record.id}`);
      }

      // Aggregations
      domainCounts[record.domain] = (domainCounts[record.domain] || 0) + 1;
      platformCounts[record.platform] = (platformCounts[record.platform] || 0) + 1;
      statusCounts[record.status] = (statusCounts[record.status] || 0) + 1;
      layerCounts[record.test_layer] = (layerCounts[record.test_layer] || 0) + 1;
      severityCounts[record.severity] = (severityCounts[record.severity] || 0) + 1;
    }
  }

  if (totalCount < 1200) {
    throw new Error(`Quality check catalog count is ${totalCount}, which is less than the required 1,200 checks.`);
  }

  return {
    totalCount,
    fileCount: files.length,
    domainCounts,
    platformCounts,
    statusCounts,
    layerCounts,
    severityCounts
  };
}

if (process.argv[1] === fileURLToPath(import.meta.url)) {
  try {
    const summary = validateCatalog();
    console.log('=== QUALITY CATALOG VALIDATION REPORT ===');
    console.log(`Total Checks: ${summary.totalCount} across ${summary.fileCount} files`);
    console.log('\n--- By Domain ---');
    for (const [k, v] of Object.entries(summary.domainCounts)) {
      console.log(`  ${k.padEnd(25)}: ${v}`);
    }
    console.log('\n--- By Status ---');
    for (const [k, v] of Object.entries(summary.statusCounts)) {
      console.log(`  ${k.padEnd(25)}: ${v}`);
    }
    console.log('\n--- By Platform ---');
    for (const [k, v] of Object.entries(summary.platformCounts)) {
      console.log(`  ${k.padEnd(25)}: ${v}`);
    }
    console.log('\n--- By Test Layer ---');
    for (const [k, v] of Object.entries(summary.layerCounts)) {
      console.log(`  ${k.padEnd(25)}: ${v}`);
    }
    console.log('\n--- By Severity ---');
    for (const [k, v] of Object.entries(summary.severityCounts)) {
      console.log(`  ${k.padEnd(25)}: ${v}`);
    }
    console.log('\n[CATALOG OK] All schema, uniqueness, and >= 1,200 count constraints satisfied.');
  } catch (err) {
    console.error(`\n[CATALOG VALIDATION FAILED] ${err.message}`);
    process.exit(1);
  }
}
