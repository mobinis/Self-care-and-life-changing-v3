'use strict';

/**
 * Syncs deduplicated findings from bug-log.json (produced by generate-bug-report.py)
 * into GitHub Issues without creating duplicates across repeated CI runs.
 * Designed to run inside actions/github-script@v7 in .github/workflows/cairn-qa-emulator.yml.
 */
const crypto = require('node:crypto');
const fs = require('node:fs');

async function syncBugsToGitHubIssues({ github, context, core, bugJsonPath, jobLabel }) {
  if (!fs.existsSync(bugJsonPath)) {
    core.info(`No bug-log.json found at ${bugJsonPath}; skipping GitHub Issue sync.`);
    return { created: 0, commented: 0, skipped: 0 };
  }

  const report = JSON.parse(fs.readFileSync(bugJsonPath, 'utf8'));
  const bugs = Array.isArray(report.bugs) ? report.bugs : [];
  if (bugs.length === 0) {
    core.info(`bug-log.json (${jobLabel}) is CLEAN; no GitHub Issues to file.`);
    return { created: 0, commented: 0, skipped: 0 };
  }

  const { owner, repo } = context.repo;
  const runUrl = `${process.env.GITHUB_SERVER_URL || 'https://github.com'}/${owner}/${repo}/actions/runs/${context.runId}`;

  // Ensure label exists (ignore 422 if already created)
  for (const label of [
    { name: 'cairn-auto-qa', color: 'D93F0B', description: 'Automatically logged by Cairn QA / Emulator Chaos Lab' },
    { name: 'bug', color: 'd73a4a', description: 'Something is not working' },
  ]) {
    try {
      await github.rest.issues.createLabel({ owner, repo, ...label });
    } catch (err) {
      if (err.status !== 422) core.warning(`Could not create label ${label.name}: ${err.message}`);
    }
  }

  // Fetch existing open auto-QA issues for deduplication
  const existingIssues = await github.paginate(github.rest.issues.listForRepo, {
    owner,
    repo,
    state: 'open',
    labels: 'cairn-auto-qa',
    per_page: 100,
  });

  const existingByHash = new Map();
  for (const issue of existingIssues) {
    const match = (issue.body || '').match(/<!--\s*cairn-bug-sig:([a-f0-9]{12})\s*-->/);
    if (match) existingByHash.set(match[1], issue);
  }

  let created = 0;
  let commented = 0;
  const cap = 20; // Safety cap per CI run to prevent flooding on cascading errors
  const toProcess = bugs.slice(0, cap);

  for (const bug of toProcess) {
    const sigRaw = `${bug.source}|${bug.signature}`;
    const sigHash = crypto.createHash('sha256').update(sigRaw).digest('hex').slice(0, 12);
    const marker = `<!-- cairn-bug-sig:${sigHash} -->`;
    const shortSig = String(bug.signature || 'unknown').slice(0, 90);
    const severity = String(bug.severity || 'HIGH');

    if (existingByHash.has(sigHash)) {
      const existing = existingByHash.get(sigHash);
      await github.rest.issues.createComment({
        owner,
        repo,
        issue_number: existing.number,
        body: [
          `Still reproduced in **${jobLabel}** (CI run [#${context.runId}](${runUrl})).`,
          `- **Location:** \`${bug.location || 'unknown'}\``,
          `- **Details:** ${String(bug.message || '').slice(0, 400)}`,
        ].join('\n'),
      });
      commented += 1;
      continue;
    }

    const title = `[QA Bug][${severity}] ${shortSig}`.slice(0, 120);
    const body = [
      marker,
      `Automatically discovered by **${jobLabel}** in CI run [#${context.runId}](${runUrl}).`,
      '',
      '| Field | Value |',
      '|---|---|',
      `| **Severity** | \`${severity}\` |`,
      `| **Source** | \`${bug.source}\` |`,
      `| **Signature** | \`${String(bug.signature || '').replace(/\|/g, '\\|')}\` |`,
      `| **Location** | \`${bug.location || 'unknown'}\` |`,
      '',
      '### Details',
      '```',
      String(bug.message || '').slice(0, 1500),
      '```',
      '',
      '### Fix-One-By-One Checklist',
      '- [ ] Inspect artifact `BUG_LOG.md`, `monkey.txt`, `logcat.txt`, and screenshots from the linked run',
      '- [ ] Fix root cause cleanly (no bypasses)',
      '- [ ] Add a regression test',
      '- [ ] Re-run **Cairn Android Emulator QA Lab** and verify this signature disappears',
    ].join('\n');

    await github.rest.issues.create({
      owner,
      repo,
      title,
      body,
      labels: ['bug', 'cairn-auto-qa'],
    });
    created += 1;
  }

  const skipped = Math.max(0, bugs.length - toProcess.length);
  core.info(`GitHub Issue sync (${jobLabel}): created=${created}, commented=${commented}, capped_skipped=${skipped}`);
  return { created, commented, skipped };
}

module.exports = { syncBugsToGitHubIssues };
