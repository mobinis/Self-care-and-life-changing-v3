'use strict';

/**
 * Syncs deduplicated findings from bug-log.json (Bug Radar v2/v3) into GitHub Issues
 * without creating duplicates across repeated CI runs. Also leaves an honest
 * "Not reproduced" comment on open auto-QA issues when a job returns CLEAN,
 * preserving full history instead of silently closing/deleting records.
 *
 * Designed to run inside actions/github-script@v7 in .github/workflows/cairn-qa-emulator.yml.
 */
const crypto = require('node:crypto');
const fs = require('node:fs');

function getBugFingerprint(bug) {
  if (typeof bug.fingerprint === 'string' && /^[a-f0-9]{12}$/.test(bug.fingerprint)) {
    return bug.fingerprint;
  }
  const sigRaw = `${bug.source}|${bug.signature}`;
  return crypto.createHash('sha256').update(sigRaw).digest('hex').slice(0, 12);
}

function slugifyJobLabel(label) {
  return String(label || 'job').toLowerCase().replace(/[^a-z0-9]+/g, '-').replace(/^-|-$/g, '').slice(0, 40);
}

async function syncBugsToGitHubIssues({ github, context, core, bugJsonPath, jobLabel }) {
  if (!fs.existsSync(bugJsonPath)) {
    core.info(`No bug-log.json found at ${bugJsonPath}; skipping GitHub Issue sync.`);
    return { created: 0, commented: 0, cleanNoted: 0, skipped: 0 };
  }

  const report = JSON.parse(fs.readFileSync(bugJsonPath, 'utf8'));
  const bugs = Array.isArray(report.bugs) ? report.bugs : [];
  const { owner, repo } = context.repo;
  const runUrl = `${process.env.GITHUB_SERVER_URL || 'https://github.com'}/${owner}/${repo}/actions/runs/${context.runId}`;
  const jobSlug = slugifyJobLabel(jobLabel);

  // Fetch existing open auto-QA issues for deduplication and clean-run notes
  const existingIssues = await github.paginate(github.rest.issues.listForRepo, {
    owner,
    repo,
    state: 'open',
    labels: 'cairn-auto-qa',
    per_page: 100,
  });

  if (bugs.length === 0 && report.status === 'CLEAN') {
    let cleanNoted = 0;
    const cleanMarker = `<!-- cairn-job-clean:${jobSlug} -->`;
    const reproMarker = `<!-- cairn-job-repro:${jobSlug} -->`;
    const maxNotes = 15;
    for (const issue of existingIssues) {
      if (cleanNoted >= maxNotes) break;
      const bodyText = issue.body || '';
      const belongsToJob = bodyText.includes(`**${jobLabel}**`);
      let lastState = null;
      if (typeof github.rest.issues.listComments === 'function') {
        const comments = await github.paginate(github.rest.issues.listComments, {
          owner,
          repo,
          issue_number: issue.number,
          per_page: 100,
        });
        for (const c of comments) {
          const cb = c.body || '';
          if (cb.includes(cleanMarker)) lastState = 'clean';
          else if (cb.includes(reproMarker) || cb.includes(`Still reproduced in **${jobLabel}**`)) lastState = 'repro';
        }
        if ((belongsToJob || lastState === 'repro') && lastState !== 'clean') {
          await github.rest.issues.createComment({
            owner,
            repo,
            issue_number: issue.number,
            body: [
              cleanMarker,
              `Not reproduced in latest **${jobLabel}** run (status \`CLEAN\`, CI run [#${context.runId}](${runUrl})).`,
              'Keeping this issue open until a human confirms the root cause is resolved.',
            ].join('\n'),
          });
          cleanNoted += 1;
        }
      }
    }
    core.info(`bug-log.json (${jobLabel}) is CLEAN; cleanNoted=${cleanNoted}.`);
    return { created: 0, commented: 0, cleanNoted, skipped: 0 };
  }

  if (bugs.length === 0) {
    core.info(`bug-log.json (${jobLabel}) has 0 bugs (status=${report.status}); no GitHub Issues to file.`);
    return { created: 0, commented: 0, cleanNoted: 0, skipped: 0 };
  }

  // Ensure labels exist (ignore 422 if already created)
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

  const existingByHash = new Map();
  for (const issue of existingIssues) {
    const match = (issue.body || '').match(/<!--\s*cairn-bug-sig:([a-f0-9]{12})\s*-->/);
    if (match) existingByHash.set(match[1], issue);
  }

  let created = 0;
  let commented = 0;
  const cap = 20; // Safety cap per CI run to prevent flooding on cascading errors
  const toProcess = bugs.slice(0, cap);
  const reproMarker = `<!-- cairn-job-repro:${jobSlug} -->`;

  for (const bug of toProcess) {
    const sigHash = getBugFingerprint(bug);
    const marker = `<!-- cairn-bug-sig:${sigHash} -->`;
    const shortSig = String(bug.signature || 'unknown').slice(0, 90);
    const severity = String(bug.severity || 'HIGH');
    const category = String(bug.category || 'GENERAL');

    if (existingByHash.has(sigHash)) {
      const existing = existingByHash.get(sigHash);
      await github.rest.issues.createComment({
        owner,
        repo,
        issue_number: existing.number,
        body: [
          reproMarker,
          `Still reproduced in **${jobLabel}** (CI run [#${context.runId}](${runUrl})).`,
          `- **Category:** \`${category}\``,
          `- **Location:** \`${bug.location || 'unknown'}\``,
          `- **Details:** ${String(bug.message || '').slice(0, 1500)}`,
        ].join('\n'),
      });
      commented += 1;
      continue;
    }

    const title = `[QA Bug][${severity}][${category}] ${shortSig}`.slice(0, 120);
    const body = [
      marker,
      reproMarker,
      `Automatically discovered by **${jobLabel}** in CI run [#${context.runId}](${runUrl}).`,
      '',
      '| Field | Value |',
      '|---|---|',
      `| **Severity** | \`${severity}\` |`,
      `| **Category** | \`${category}\` |`,
      `| **Source** | \`${bug.source}\` |`,
      `| **Fingerprint** | \`${sigHash}\` |`,
      `| **Signature** | \`${String(bug.signature || '').replace(/\|/g, '\\|')}\` |`,
      `| **Location** | \`${bug.location || 'unknown'}\` |`,
      '',
      '### Details',
      '```',
      String(bug.message || '').slice(0, 1500),
      '```',
      '',
      '### Fix-One-By-One Checklist',
      '- [ ] Inspect artifact `BUG_LOG.md`, `test-timings.md`, `monkey.txt`, `logcat.txt`, and screenshots from the linked run',
      '- [ ] Fix root cause cleanly (no bypasses)',
      '- [ ] Add a regression test',
      '- [ ] Re-run **Cairn Android Emulator QA Lab** and verify this fingerprint disappears',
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
  return { created, commented, cleanNoted: 0, skipped };
}

module.exports = { syncBugsToGitHubIssues, getBugFingerprint, slugifyJobLabel };
