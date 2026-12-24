'use strict';

/**
 * Syncs deduplicated findings from bug-log.json (Bug Radar v2/v3) into GitHub Issues
 * without creating duplicates across repeated CI runs. Also leaves an honest
 * "Not reproduced" comment on open auto-QA issues when a job returns CLEAN,
 * preserving full history instead of silently closing/deleting records.
 *
 * Opt-in clean-streak reconciliation (P3-QA-01):
 * `autoCloseResolved` defaults to `false`. Even after multiple consecutive CLEAN
 * runs, issues remain open unless a caller explicitly passes `autoCloseResolved: true`
 * and every owning/required lane has >= `minConsecutiveCleanRuns` consecutive CLEAN runs
 * after its latest reproduction.
 *
 * Designed to run inside actions/github-script@v8 in .github/workflows/cairn-qa-emulator.yml.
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

function extractReproLanes(issueBody, comments, fallbackLaneSlug) {
  const lanes = new Set();
  const bodyRe = /<!--\s*cairn-job-repro:([a-z0-9-]+)\s*-->/g;
  const bodyStr = String(issueBody || '');
  let match;
  while ((match = bodyRe.exec(bodyStr)) !== null) {
    lanes.add(match[1]);
  }
  for (const comment of Array.isArray(comments) ? comments : []) {
    const cb = String(comment && comment.body ? comment.body : '');
    const cRe = /<!--\s*cairn-job-repro:([a-z0-9-]+)\s*-->/g;
    let cMatch;
    while ((cMatch = cRe.exec(cb)) !== null) {
      lanes.add(cMatch[1]);
    }
  }
  if (lanes.size === 0 && fallbackLaneSlug) {
    lanes.add(fallbackLaneSlug);
  }
  return Array.from(lanes);
}

function computeLaneCleanStreaks(comments, currentJobSlug, addingCleanNow) {
  const streaks = {};
  const lastStates = {};
  for (const comment of Array.isArray(comments) ? comments : []) {
    const cb = String(comment && comment.body ? comment.body : '');
    const reproMatches = cb.matchAll(/<!--\s*cairn-job-repro:([a-z0-9-]+)\s*-->/g);
    for (const rm of reproMatches) {
      const slug = rm[1];
      streaks[slug] = 0;
      lastStates[slug] = 'repro';
    }
    const stillRepro = cb.match(/Still reproduced in \*\*([^*]+)\*\*/);
    if (stillRepro) {
      const slug = slugifyJobLabel(stillRepro[1]);
      streaks[slug] = 0;
      lastStates[slug] = 'repro';
    }
    const countMatch = cb.match(/<!--\s*cairn-clean-count:([a-z0-9-]+):(\d+)\s*-->/);
    if (countMatch) {
      const slug = countMatch[1];
      const count = Number.parseInt(countMatch[2], 10);
      streaks[slug] = Number.isFinite(count) ? count : 1;
      lastStates[slug] = 'clean';
      continue;
    }
    const cleanMatches = cb.matchAll(/<!--\s*cairn-job-clean:([a-z0-9-]+)\s*-->/g);
    for (const cm of cleanMatches) {
      const slug = cm[1];
      streaks[slug] = (streaks[slug] || 0) + 1;
      lastStates[slug] = 'clean';
    }
  }
  if (addingCleanNow && currentJobSlug) {
    streaks[currentJobSlug] = (streaks[currentJobSlug] || 0) + 1;
    lastStates[currentJobSlug] = 'clean';
  }
  return { streaks, lastStates };
}

function evaluateIssueCleanReconciliation({
  issue,
  comments = [],
  jobSlug,
  addingCleanNow = false,
  requiredCleanLanes = null,
  minConsecutiveCleanRuns = 2,
}) {
  const safeMinRuns = Math.max(1, Number.isFinite(minConsecutiveCleanRuns) ? minConsecutiveCleanRuns : 2);
  const owningLanes = extractReproLanes(issue && issue.body, comments, jobSlug);
  const effectiveRequiredLanes = Array.isArray(requiredCleanLanes) && requiredCleanLanes.length > 0
    ? Array.from(new Set([...owningLanes, ...requiredCleanLanes.map(slugifyJobLabel).filter(Boolean)]))
    : owningLanes;

  const { streaks, lastStates } = computeLaneCleanStreaks(comments, jobSlug, addingCleanNow);
  const missingOrInsufficientLanes = effectiveRequiredLanes.filter(
    (lane) => (streaks[lane] || 0) < safeMinRuns || lastStates[lane] !== 'clean'
  );

  return {
    issueNumber: issue && issue.number ? issue.number : null,
    owningLanes,
    requiredLanes: effectiveRequiredLanes,
    streaks,
    lastStates,
    minConsecutiveCleanRuns: safeMinRuns,
    eligibleForClose: effectiveRequiredLanes.length > 0 && missingOrInsufficientLanes.length === 0,
    missingOrInsufficientLanes,
  };
}

function isGenericGradleSummaryBug(bug) {
  if (!bug || bug.source !== 'gradle_build') return false;
  const blob = `${bug.signature || ''} ${bug.message || ''}`;
  return (
    /^> Task\s+:[\w:.-]+\s+FAILED\b/i.test(blob) ||
    /Execution failed for task\s+/i.test(blob) ||
    /FAILURE:\s+Build failed/i.test(blob) ||
    /^GRADLE_EXIT_\d+$/i.test(String(bug.signature || '').trim())
  );
}

function filterRedundantGradleSummaryBugs(bugs) {
  const list = Array.isArray(bugs) ? bugs : [];
  const hasPrimaryDefect = list.some((b) =>
    b && ['gradle_compile', 'jvm_unit', 'android_emulator', 'android_lint'].includes(b.source)
  );
  if (!hasPrimaryDefect) {
    return { bugs: list, suppressedCount: 0 };
  }
  const kept = [];
  let suppressedCount = 0;
  for (const bug of list) {
    if (isGenericGradleSummaryBug(bug)) {
      suppressedCount += 1;
    } else {
      kept.push(bug);
    }
  }
  return { bugs: kept, suppressedCount };
}

function evaluateHistoricalIssuePreservation({
  issue,
  comments = [],
  currentJobSlug,
  addingCleanNow = false,
  minConsecutiveCleanRuns = 2,
}) {
  const reconciliation = evaluateIssueCleanReconciliation({
    issue,
    comments,
    jobSlug: currentJobSlug,
    addingCleanNow,
    minConsecutiveCleanRuns,
  });
  const unmatchedOwningLanes = reconciliation.owningLanes.filter((lane) => lane !== currentJobSlug);
  const preserveOpen = !reconciliation.eligibleForClose || unmatchedOwningLanes.length > 0;
  return {
    ...reconciliation,
    unmatchedOwningLanes,
    preserveOpen,
    reason: unmatchedOwningLanes.length > 0
      ? `Owning lane(s) [${unmatchedOwningLanes.join(', ')}] not covered by '${currentJobSlug}'; preserving historical issue open.`
      : reconciliation.eligibleForClose
        ? 'All owning lanes reached clean threshold.'
        : `Owning lane(s) [${reconciliation.missingOrInsufficientLanes.join(', ')}] below clean threshold.`,
  };
}

function extractHistoryMetadata(issueBody, comments, currentSha, nowIso) {
  const texts = [String(issueBody || ''), ...(Array.isArray(comments) ? comments.map((c) => String((c && c.body) || '')) : [])];
  let recurrence = 0;
  let firstSeen = null;
  let lastSeen = `${currentSha}|${nowIso}`;
  const commits = [];
  const seenCommits = new Set();

  for (const txt of texts) {
    const recMatches = txt.matchAll(/<!--\s*cairn-recurrence:(\d+)\s*-->/g);
    for (const m of recMatches) {
      const val = Number.parseInt(m[1], 10);
      if (Number.isFinite(val) && val > recurrence) recurrence = val;
    }
    if (!firstSeen) {
      const fsMatch = txt.match(/<!--\s*cairn-first-seen:([^>]+?)\s*-->/);
      if (fsMatch) firstSeen = fsMatch[1].trim();
    }
    const acMatch = txt.match(/<!--\s*cairn-affected-commits:([^>]+?)\s*-->/g);
    if (acMatch) {
      for (const tag of acMatch) {
        const inner = tag.replace(/<!--\s*cairn-affected-commits:|\s*-->/g, '').trim();
        for (const c of inner.split(',').map((s) => s.trim()).filter(Boolean)) {
          if (!seenCommits.has(c)) {
            seenCommits.add(c);
            commits.push(c);
          }
        }
      }
    }
  }
  if (!firstSeen) firstSeen = `${currentSha}|${nowIso}`;
  if (recurrence <= 0) recurrence = 1;
  if (currentSha && !seenCommits.has(currentSha)) {
    seenCommits.add(currentSha);
    commits.push(currentSha);
  }
  return {
    nextRecurrence: recurrence + 1,
    firstSeen,
    lastSeen,
    affectedCommits: commits.slice(-20),
  };
}

async function syncBugsToGitHubIssues({
  github,
  context,
  core,
  bugJsonPath,
  jobLabel,
  autoCloseResolved = false,
  requiredCleanLanes = null,
  minConsecutiveCleanRuns = 2,
  requireVerifiedRegressionTest = false,
  verifiedFixedSha = null,
  regressionTestName = null,
  regressionTestPassed = false,
  onlyUmbrellaInfra = false,
  maxNewIssuesPerRun = 20,
}) {
  if (!fs.existsSync(bugJsonPath)) {
    core.info(`No bug-log.json found at ${bugJsonPath}; skipping GitHub Issue sync.`);
    return { created: 0, commented: 0, cleanNoted: 0, closed: 0, candidateClosures: [], skipped: 0 };
  }

  let report;
  try {
    report = JSON.parse(fs.readFileSync(bugJsonPath, 'utf8'));
  } catch (err) {
    const msg = err && err.message ? err.message : String(err);
    core.warning(`Could not parse ${bugJsonPath}; skipping GitHub Issue sync: ${msg}`);
    return { created: 0, commented: 0, cleanNoted: 0, closed: 0, candidateClosures: [], skipped: 0 };
  }
  const rawBugs = report && Array.isArray(report.bugs) ? report.bugs : [];
  const { bugs, suppressedCount: suppressedSummaryBugs } = filterRedundantGradleSummaryBugs(rawBugs);
  if (suppressedSummaryBugs > 0) {
    core.info(`Suppressed ${suppressedSummaryBugs} redundant gradle_build summary bug(s) covered by primary defects.`);
  }
  const { owner, repo } = context.repo;
  const runUrl = `${process.env.GITHUB_SERVER_URL || 'https://github.com'}/${owner}/${repo}/actions/runs/${context.runId}`;
  const commitSha = context.sha ? String(context.sha).slice(0, 12) : 'unknown';
  const jobSlug = slugifyJobLabel(jobLabel);

  // Fetch existing open auto-QA issues for deduplication and clean-run notes
  const existingIssues = await github.paginate(github.rest.issues.listForRepo, {
    owner,
    repo,
    state: 'open',
    labels: 'cairn-auto-qa',
    per_page: 100,
  });

  const counts = report && typeof report.counts === 'object' && report.counts ? report.counts : null;
  const hasBlockedOrNotRun = Boolean(
    counts && ((Number(counts.blocked) || 0) > 0 || (Number(counts.not_run) || 0) > 0 || (Number(counts.inconclusive) || 0) > 0)
  );
  if (bugs.length === 0 && report.status === 'CLEAN' && !hasBlockedOrNotRun) {
    let cleanNoted = 0;
    let closed = 0;
    const candidateClosures = [];
    const cleanMarker = `<!-- cairn-job-clean:${jobSlug} -->`;
    const reproMarker = `<!-- cairn-job-repro:${jobSlug} -->`;
    const maxNotes = 15;
    const safeMinRuns = Math.max(1, Number.isFinite(minConsecutiveCleanRuns) ? minConsecutiveCleanRuns : 2);

    for (const issue of existingIssues) {
      const bodyText = issue.body || '';
      const belongsToJob = bodyText.includes(`**${jobLabel}**`) || bodyText.includes(reproMarker);
      if (typeof github.rest.issues.listComments === 'function') {
        const comments = await github.paginate(github.rest.issues.listComments, {
          owner,
          repo,
          issue_number: issue.number,
          per_page: 100,
        });
        const preEval = evaluateIssueCleanReconciliation({
          issue,
          comments,
          jobSlug,
          addingCleanNow: false,
          requiredCleanLanes,
          minConsecutiveCleanRuns: safeMinRuns,
        });
        const currentCount = preEval.streaks[jobSlug] || 0;
        const lastState = preEval.lastStates[jobSlug] || null;
        const shouldRecordClean =
          cleanNoted < maxNotes &&
          (belongsToJob || lastState === 'repro' || (autoCloseResolved && preEval.owningLanes.includes(jobSlug))) &&
          (lastState !== 'clean' || (autoCloseResolved && currentCount < safeMinRuns));

        let postedComments = comments;
        if (shouldRecordClean) {
          const nextCount = currentCount + 1;
          const cleanBody = [
            cleanMarker,
            `<!-- cairn-clean-count:${jobSlug}:${nextCount} -->`,
            `Not reproduced in latest **${jobLabel}** run (${nextCount}/${safeMinRuns} consecutive \`CLEAN\`, commit \`${commitSha}\`, CI run [#${context.runId}](${runUrl})).`,
            autoCloseResolved
              ? 'Tracking consecutive CLEAN streak across owning lanes.'
              : 'Keeping this issue open until a human confirms the root cause is resolved.',
          ].join('\n');
          await github.rest.issues.createComment({
            owner,
            repo,
            issue_number: issue.number,
            body: cleanBody,
          });
          postedComments = [...comments, { body: cleanBody }];
          cleanNoted += 1;
        }

        const postEval = evaluateIssueCleanReconciliation({
          issue,
          comments: postedComments,
          jobSlug,
          addingCleanNow: !shouldRecordClean && belongsToJob && lastState === 'clean',
          requiredCleanLanes,
          minConsecutiveCleanRuns: safeMinRuns,
        });

        const verifiedFixSatisfied = !requireVerifiedRegressionTest || (
          Boolean(verifiedFixedSha && String(verifiedFixedSha).trim()) &&
          Boolean(regressionTestName && String(regressionTestName).trim()) &&
          regressionTestPassed === true
        );
        if (postEval.eligibleForClose && verifiedFixSatisfied) {
          candidateClosures.push({
            issueNumber: issue.number,
            requiredLanes: postEval.requiredLanes,
            streaks: postEval.streaks,
          });
          if (autoCloseResolved === true && typeof github.rest.issues.update === 'function') {
            await github.rest.issues.createComment({
              owner,
              repo,
              issue_number: issue.number,
              body: [
                `<!-- cairn-auto-closed:${commitSha} -->`,
                `Auto-closing verified resolved QA issue after >= ${safeMinRuns} consecutive \`CLEAN\` runs across all required lanes (\`${postEval.requiredLanes.join('`, `')}\`).`,
                `- **Commit:** \`${commitSha}\``,
                ...(verifiedFixedSha ? [`- **Verified Fixed SHA:** \`${verifiedFixedSha}\` (\`${regressionTestName || 'regression-test'}\`)`] : []),
                `- **CI Run:** [#${context.runId}](${runUrl})`,
              ].join('\n'),
            });
            await github.rest.issues.update({
              owner,
              repo,
              issue_number: issue.number,
              state: 'closed',
            });
            closed += 1;
          }
        }
      }
    }
    core.info(`bug-log.json (${jobLabel}) is CLEAN; cleanNoted=${cleanNoted}, candidateClosures=${candidateClosures.length}, closed=${closed}.`);
    return { created: 0, commented: 0, cleanNoted, closed, candidateClosures, skipped: 0 };
  }

  if (bugs.length === 0) {
    core.info(`bug-log.json (${jobLabel}) has 0 bugs (status=${report.status}); no GitHub Issues to file.`);
    return { created: 0, commented: 0, cleanNoted: 0, closed: 0, candidateClosures: [], skipped: 0 };
  }

  // Ensure labels exist (ignore 422 if already created)
  for (const label of [
    { name: 'cairn-auto-qa', color: 'D93F0B', description: 'Automatically logged by Cairn QA / Emulator Chaos Lab' },
    { name: 'bug', color: 'd73a4a', description: 'Something is not working' },
  ]) {
    try {
      await github.rest.issues.createLabel({ owner, repo, ...label });
    } catch (err) {
      const status = err && err.status;
      const msg = err && err.message ? err.message : String(err);
      if (status !== 422) core.warning(`Could not create label ${label.name}: ${msg}`);
    }
  }

  const existingByHash = new Map();
  for (const issue of existingIssues) {
    const match = (issue.body || '').match(/<!--\s*cairn-bug-sig:([a-f0-9]{12})\s*-->/);
    if (match) existingByHash.set(match[1], issue);
  }

  let created = 0;
  let commented = 0;
  let candidateBugs = bugs;
  if (onlyUmbrellaInfra) {
    const infraBugs = bugs.filter((b) => b && (b.finding_class === 'infra_failure' || b.category === 'INFRA'));
    if (infraBugs.length === 0) {
      core.info(`onlyUmbrellaInfra=true (${jobLabel}): 0 infra failures (${bugs.length} app defect(s) reported via sticky PR comment / HTML QA Lab).`);
      return { created: 0, commented: 0, cleanNoted: 0, closed: 0, candidateClosures: [], skipped: bugs.length };
    }
    candidateBugs = [{
      fingerprint: getBugFingerprint({ source: 'ci_umbrella', signature: `infra-umbrella:${jobSlug}` }),
      category: 'INFRA',
      finding_class: 'infra_failure',
      severity: 'HIGH',
      source: 'ci_umbrella',
      signature: `CI Infra Umbrella (${jobLabel})`,
      location: jobSlug,
      message: infraBugs.map((b) => `[${b.category}] ${b.signature}: ${String(b.message || '').slice(0, 220)}`).join('\n'),
      child_evidence: infraBugs.slice(0, 20),
    }];
  }
  const cap = Number.isFinite(maxNewIssuesPerRun) && maxNewIssuesPerRun > 0 ? Math.floor(maxNewIssuesPerRun) : 20;
  const toProcess = candidateBugs.slice(0, cap);
  const reproMarker = `<!-- cairn-job-repro:${jobSlug} -->`;

  const nowIso = report.generated_at_utc || new Date().toISOString();

  for (const bug of toProcess) {
    const sigHash = getBugFingerprint(bug);
    const marker = `<!-- cairn-bug-sig:${sigHash} -->`;
    const shortSig = String(bug.signature || 'unknown').slice(0, 90);
    const severity = String(bug.severity || 'HIGH');
    const category = String(bug.category || 'GENERAL');
    const findingClass = String(bug.finding_class || 'inconclusive');
    const childEvidence = Array.isArray(bug.child_evidence) ? bug.child_evidence : [];

    if (existingByHash.has(sigHash)) {
      const existing = existingByHash.get(sigHash);
      const existingComments = typeof github.rest.issues.listComments === 'function'
        ? await github.paginate(github.rest.issues.listComments, {
            owner,
            repo,
            issue_number: existing.number,
            per_page: 100,
          })
        : [];
      const history = extractHistoryMetadata(existing.body, existingComments, commitSha, nowIso);
      await github.rest.issues.createComment({
        owner,
        repo,
        issue_number: existing.number,
        body: [
          reproMarker,
          `<!-- cairn-recurrence:${history.nextRecurrence} -->`,
          `<!-- cairn-last-seen:${history.lastSeen} -->`,
          `<!-- cairn-affected-commits:${history.affectedCommits.join(',')} -->`,
          `Still reproduced in **${jobLabel}** (commit \`${commitSha}\`, CI run [#${context.runId}](${runUrl})).`,
          `- **Recurrence:** \`${history.nextRecurrence}\` | **First Seen:** \`${history.firstSeen}\` | **Last Seen:** \`${history.lastSeen}\``,
          `- **Affected Commits:** \`${history.affectedCommits.join('`, `')}\``,
          `- **Class:** \`${findingClass}\``,
          `- **Category:** \`${category}\``,
          `- **Location:** \`${bug.location || 'unknown'}\``,
          ...(childEvidence.length > 0 ? [`- **Grouped Child Evidence:** \`${childEvidence.length}\` cascading error(s)`] : []),
          `- **Details:** ${String(bug.message || '').slice(0, 1500)}`,
        ].join('\n'),
      });
      commented += 1;
      continue;
    }

    const title = `[QA Bug][${severity}][${category}] ${shortSig}`.slice(0, 120);
    const childSection = childEvidence.length > 0
      ? [
          '',
          `### Grouped Child Evidence (${childEvidence.length})`,
          ...childEvidence.slice(0, 10).map((c) => (
            typeof c === 'string'
              ? `- \`${c.slice(0, 200)}\``
              : `- \`${c && c.location ? c.location : 'unknown'}\`: ${String((c && (c.message || c.signature)) || '').slice(0, 200)}`
          )),
        ]
      : [];
    const body = [
      marker,
      reproMarker,
      '<!-- cairn-recurrence:1 -->',
      `<!-- cairn-first-seen:${commitSha}|${nowIso} -->`,
      `<!-- cairn-last-seen:${commitSha}|${nowIso} -->`,
      `<!-- cairn-affected-commits:${commitSha} -->`,
      `Automatically discovered by **${jobLabel}** (commit \`${commitSha}\`) in CI run [#${context.runId}](${runUrl}).`,
      '',
      '| Field | Value |',
      '|---|---|',
      `| **Severity** | \`${severity}\` |`,
      `| **Class** | \`${findingClass}\` |`,
      `| **Category** | \`${category}\` |`,
      `| **Source** | \`${bug.source}\` |`,
      `| **Fingerprint** | \`${sigHash}\` |`,
      `| **Recurrence** | \`1\` |`,
      `| **First Seen** | \`${commitSha} (${nowIso})\` |`,
      `| **Last Seen** | \`${commitSha} (${nowIso})\` |`,
      `| **Affected Commits** | \`${commitSha}\` |`,
      `| **Signature** | \`${String(bug.signature || '').replace(/\|/g, '\\|')}\` |`,
      `| **Location** | \`${bug.location || 'unknown'}\` |`,
      '',
      '### Details',
      '```',
      String(bug.message || '').slice(0, 1500),
      '```',
      ...childSection,
      '',
      '### Fix-One-By-One Checklist',
      '- [ ] Inspect artifact `BUG_LOG.md`, `test-timings.md`, `monkey.txt`, `logcat.txt`, and screenshots from the linked run',
      '- [ ] Fix root cause cleanly (no bypasses)',
      '- [ ] Add a regression test (`verified_fixed` requires candidate SHA + passing regression test)',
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

  const skipped = Math.max(0, candidateBugs.length - toProcess.length);
  core.info(`GitHub Issue sync (${jobLabel}): created=${created}, commented=${commented}, capped_skipped=${skipped}`);
  return { created, commented, cleanNoted: 0, closed: 0, candidateClosures: [], skipped };
}

module.exports = {
  syncBugsToGitHubIssues,
  getBugFingerprint,
  slugifyJobLabel,
  extractReproLanes,
  extractHistoryMetadata,
  computeLaneCleanStreaks,
  evaluateIssueCleanReconciliation,
  evaluateHistoricalIssuePreservation,
  filterRedundantGradleSummaryBugs,
  isGenericGradleSummaryBug,
};
