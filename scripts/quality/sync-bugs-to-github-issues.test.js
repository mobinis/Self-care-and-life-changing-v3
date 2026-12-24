'use strict';

const test = require('node:test');
const assert = require('node:assert/strict');
const fs = require('node:fs');
const os = require('node:os');
const path = require('node:path');

const {
  syncBugsToGitHubIssues,
  slugifyJobLabel,
  evaluateIssueCleanReconciliation,
  evaluateHistoricalIssuePreservation,
  filterRedundantGradleSummaryBugs,
} = require('./sync-bugs-to-github-issues.js');

function writeTempBugReport(dir, payload) {
  const filePath = path.join(dir, 'bug-log.json');
  fs.writeFileSync(filePath, JSON.stringify(payload), 'utf8');
  return filePath;
}

function createMockGitHub({ issues = [], commentsByIssue = {} }) {
  const createdComments = [];
  const createdIssues = [];
  const updatedIssues = [];

  const github = {
    paginate: async (fn, params) => fn(params),
    rest: {
      issues: {
        listForRepo: async () => issues,
        listComments: async ({ issue_number }) => commentsByIssue[issue_number] || [],
        createComment: async ({ issue_number, body }) => {
          createdComments.push({ issue_number, body });
          if (!commentsByIssue[issue_number]) commentsByIssue[issue_number] = [];
          commentsByIssue[issue_number].push({ body });
        },
        create: async (payload) => {
          createdIssues.push(payload);
        },
        createLabel: async () => {},
        update: async (payload) => {
          updatedIssues.push(payload);
        },
      },
    },
  };

  const context = {
    repo: { owner: 'mobinis', repo: 'Self-care-and-life-changing-v3' },
    runId: 9001,
    sha: 'abc123def4567890',
  };
  const core = {
    info: () => {},
    warning: () => {},
  };

  return { github, context, core, createdComments, createdIssues, updatedIssues };
}

test('default autoCloseResolved=false never closes issues even across consecutive CLEAN runs', async () => {
  const tmpDir = fs.mkdtempSync(path.join(os.tmpdir(), 'cairn-sync-test-'));
  try {
    const jobLabel = 'Android Instrumentation QA (API 35)';
    const slug = slugifyJobLabel(jobLabel);
    const bugJsonPath = writeTempBugReport(tmpDir, { status: 'CLEAN', bugs: [] });

    const issue = {
      number: 74,
      body: `<!-- cairn-bug-sig:deadbeef1234 -->\n<!-- cairn-job-repro:${slug} -->\nDiscovered by **${jobLabel}**`,
    };
    const commentsByIssue = {
      74: [
        { body: `<!-- cairn-job-clean:${slug} -->\n<!-- cairn-clean-count:${slug}:1 -->` },
        { body: `<!-- cairn-job-clean:${slug} -->\n<!-- cairn-clean-count:${slug}:2 -->` },
      ],
    };

    const mock = createMockGitHub({ issues: [issue], commentsByIssue });
    const result = await syncBugsToGitHubIssues({
      ...mock,
      bugJsonPath,
      jobLabel,
    });

    assert.equal(result.closed, 0);
    assert.equal(mock.updatedIssues.length, 0);
    assert.equal(result.candidateClosures.length, 1);
    assert.equal(result.candidateClosures[0].issueNumber, 74);
  } finally {
    fs.rmSync(tmpDir, { recursive: true, force: true });
  }
});

test('missing owning lane CLEAN blocks auto-close even when autoCloseResolved=true', async () => {
  const tmpDir = fs.mkdtempSync(path.join(os.tmpdir(), 'cairn-sync-test-'));
  try {
    const api35Label = 'Android Instrumentation QA (API 35)';
    const api34Label = 'Android Instrumentation Matrix (API 34)';
    const slug35 = slugifyJobLabel(api35Label);
    const slug34 = slugifyJobLabel(api34Label);
    const bugJsonPath = writeTempBugReport(tmpDir, { status: 'CLEAN', bugs: [] });

    const issue = {
      number: 74,
      body: `<!-- cairn-job-repro:${slug35} -->\nDiscovered by **${api35Label}**`,
    };
    const commentsByIssue = {
      74: [
        { body: `<!-- cairn-job-repro:${slug34} -->\nStill reproduced in **${api34Label}**` },
        { body: `<!-- cairn-job-clean:${slug35} -->\n<!-- cairn-clean-count:${slug35}:1 -->` },
        { body: `<!-- cairn-job-clean:${slug35} -->\n<!-- cairn-clean-count:${slug35}:2 -->` },
      ],
    };

    const mock = createMockGitHub({ issues: [issue], commentsByIssue });
    const result = await syncBugsToGitHubIssues({
      ...mock,
      bugJsonPath,
      jobLabel: api35Label,
      autoCloseResolved: true,
      requiredCleanLanes: [slug35, slug34],
      minConsecutiveCleanRuns: 2,
    });

    assert.equal(result.closed, 0);
    assert.equal(result.candidateClosures.length, 0);
    assert.equal(mock.updatedIssues.length, 0);
  } finally {
    fs.rmSync(tmpDir, { recursive: true, force: true });
  }
});

test('opt-in autoCloseResolved=true closes issue once all owning lanes hit minConsecutiveCleanRuns and preserves commit/run link', async () => {
  const tmpDir = fs.mkdtempSync(path.join(os.tmpdir(), 'cairn-sync-test-'));
  try {
    const api35Label = 'Android Instrumentation QA (API 35)';
    const api34Label = 'Android Instrumentation Matrix (API 34)';
    const slug35 = slugifyJobLabel(api35Label);
    const slug34 = slugifyJobLabel(api34Label);
    const bugJsonPath = writeTempBugReport(tmpDir, { status: 'CLEAN', bugs: [] });

    const issue = {
      number: 101,
      body: `<!-- cairn-job-repro:${slug35} -->\n<!-- cairn-job-repro:${slug34} -->\nDiscovered by **${api35Label}**`,
    };
    const commentsByIssue = {
      101: [
        { body: `<!-- cairn-job-clean:${slug34} -->\n<!-- cairn-clean-count:${slug34}:2 -->` },
        { body: `<!-- cairn-job-clean:${slug35} -->\n<!-- cairn-clean-count:${slug35}:1 -->` },
      ],
    };

    const mock = createMockGitHub({ issues: [issue], commentsByIssue });
    const result = await syncBugsToGitHubIssues({
      ...mock,
      bugJsonPath,
      jobLabel: api35Label,
      autoCloseResolved: true,
      minConsecutiveCleanRuns: 2,
    });

    assert.equal(result.closed, 1);
    assert.equal(result.cleanNoted, 1);
    assert.equal(mock.updatedIssues.length, 1);
    assert.deepEqual(mock.updatedIssues[0], {
      owner: 'mobinis',
      repo: 'Self-care-and-life-changing-v3',
      issue_number: 101,
      state: 'closed',
    });
    const closureComment = mock.createdComments[mock.createdComments.length - 1];
    assert.ok(closureComment.body.includes('abc123def456'));
    assert.ok(closureComment.body.includes('actions/runs/9001'));
  } finally {
    fs.rmSync(tmpDir, { recursive: true, force: true });
  }
});

test('intervening repro resets consecutive clean count in reconciliation evaluation', () => {
  const slug = slugifyJobLabel('Android Instrumentation QA (API 35)');
  const evalResult = evaluateIssueCleanReconciliation({
    issue: { number: 88, body: `<!-- cairn-job-repro:${slug} -->` },
    comments: [
      { body: `<!-- cairn-job-clean:${slug} -->\n<!-- cairn-clean-count:${slug}:2 -->` },
      { body: `<!-- cairn-job-repro:${slug} -->\nStill reproduced` },
      { body: `<!-- cairn-job-clean:${slug} -->\n<!-- cairn-clean-count:${slug}:1 -->` },
    ],
    jobSlug: slug,
    minConsecutiveCleanRuns: 2,
  });

  assert.equal(evalResult.eligibleForClose, false);
  assert.equal(evalResult.streaks[slug], 1);
  assert.deepEqual(evalResult.missingOrInsufficientLanes, [slug]);
});

test('bug fingerprint deduplication comments instead of creating duplicate issue', async () => {
  const tmpDir = fs.mkdtempSync(path.join(os.tmpdir(), 'cairn-sync-test-'));
  try {
    const bugJsonPath = writeTempBugReport(tmpDir, {
      status: 'FAILED',
      bugs: [
        {
          fingerprint: '123456abcdef',
          source: 'junit',
          signature: 'PinTest#unlockFails',
          severity: 'HIGH',
          category: 'ASSERTION',
          location: 'PinTest.kt:42',
          message: 'Expected home screen',
        },
      ],
    });
    const existing = {
      number: 99,
      body: '<!-- cairn-bug-sig:123456abcdef -->',
    };
    const mock = createMockGitHub({ issues: [existing] });
    const result = await syncBugsToGitHubIssues({
      ...mock,
      bugJsonPath,
      jobLabel: 'Android Instrumentation QA (API 35)',
    });

    assert.equal(result.created, 0);
    assert.equal(result.commented, 1);
    assert.equal(mock.createdIssues.length, 0);
    assert.equal(mock.createdComments.length, 1);
    assert.ok(mock.createdComments[0].body.includes('abc123def456'));
  } finally {
    fs.rmSync(tmpDir, { recursive: true, force: true });
  }
});

test('CLEAN status with blocked or not_run counts refuses clean-streak credit', async () => {
  const tmpDir = fs.mkdtempSync(path.join(os.tmpdir(), 'cairn-sync-test-'));
  try {
    const jobLabel = 'Android App Exploration & Chaos (API 35)';
    const slug = slugifyJobLabel(jobLabel);
    const bugJsonPath = writeTempBugReport(tmpDir, {
      status: 'CLEAN',
      counts: { passed: 10, failed: 0, skipped: 0, blocked: 4, not_run: 0, inconclusive: 0 },
      bugs: [],
    });
    const issue = {
      number: 120,
      body: `<!-- cairn-job-repro:${slug} -->\nDiscovered by **${jobLabel}**`,
    };
    const mock = createMockGitHub({ issues: [issue], commentsByIssue: { 120: [] } });
    const result = await syncBugsToGitHubIssues({
      ...mock,
      bugJsonPath,
      jobLabel,
      autoCloseResolved: true,
      minConsecutiveCleanRuns: 1,
    });
    assert.equal(result.cleanNoted, 0);
    assert.equal(result.closed, 0);
    assert.equal(mock.createdComments.length, 0);
  } finally {
    fs.rmSync(tmpDir, { recursive: true, force: true });
  }
});

test('newly created issue includes finding_class field', async () => {
  const tmpDir = fs.mkdtempSync(path.join(os.tmpdir(), 'cairn-sync-test-'));
  try {
    const bugJsonPath = writeTempBugReport(tmpDir, {
      status: 'BUGS_FOUND',
      bugs: [
        {
          fingerprint: 'abcdef123456',
          source: 'chaos_harness',
          signature: 'CHAOS:route:plan',
          severity: 'HIGH',
          category: 'CHAOS',
          finding_class: 'app_defect',
          location: 'chaos-failures.txt:1',
          message: 'Wrong destination on plan route',
        },
      ],
    });
    const mock = createMockGitHub({ issues: [] });
    const result = await syncBugsToGitHubIssues({
      ...mock,
      bugJsonPath,
      jobLabel: 'Android App Exploration & Chaos (API 35)',
    });
    assert.equal(result.created, 1);
    assert.ok(mock.createdIssues[0].body.includes('`app_defect`'));
  } finally {
    fs.rmSync(tmpDir, { recursive: true, force: true });
  }
});

test('recurrence, first_seen, last_seen, affected_commits, and grouped child_evidence are tracked across runs', async () => {
  const tmpDir = fs.mkdtempSync(path.join(os.tmpdir(), 'cairn-sync-test-'));
  try {
    const bugJson1 = writeTempBugReport(tmpDir, {
      status: 'BUGS_FOUND',
      generated_at_utc: '2026-12-23T01:00:00Z',
      bugs: [
        {
          fingerprint: 'feedbeef1111',
          source: 'gradle_compile',
          signature: 'e: native/Foo.kt:<loc> Unresolved reference',
          severity: 'HIGH',
          category: 'COMPILE',
          finding_class: 'app_defect',
          location: 'gradle.log:10',
          message: 'Unresolved reference foo',
          child_evidence: [
            { location: 'gradle.log:14', message: 'Type mismatch on bar' },
          ],
        },
      ],
    });
    const mock1 = createMockGitHub({ issues: [] });
    mock1.context.sha = '111111aaaaaa';
    await syncBugsToGitHubIssues({
      ...mock1,
      bugJsonPath: bugJson1,
      jobLabel: 'Native Build QA',
    });
    assert.equal(mock1.createdIssues.length, 1);
    const createdBody = mock1.createdIssues[0].body;
    assert.ok(createdBody.includes('<!-- cairn-recurrence:1 -->'));
    assert.ok(createdBody.includes('<!-- cairn-first-seen:111111aaaaaa|2026-12-23T01:00:00Z -->'));
    assert.ok(createdBody.includes('Grouped Child Evidence (1)'));

    const bugJson2 = writeTempBugReport(tmpDir, {
      status: 'BUGS_FOUND',
      generated_at_utc: '2026-12-23T02:00:00Z',
      bugs: [
        {
          fingerprint: 'feedbeef1111',
          source: 'gradle_compile',
          signature: 'e: native/Foo.kt:<loc> Unresolved reference',
          severity: 'HIGH',
          category: 'COMPILE',
          finding_class: 'app_defect',
          location: 'gradle.log:22',
          message: 'Unresolved reference foo',
          child_evidence: [
            { location: 'gradle.log:28', message: 'Type mismatch on bar' },
          ],
        },
      ],
    });
    const mock2 = createMockGitHub({
      issues: [{ number: 301, body: createdBody }],
      commentsByIssue: { 301: [] },
    });
    mock2.context.sha = '222222bbbbbb';
    await syncBugsToGitHubIssues({
      ...mock2,
      bugJsonPath: bugJson2,
      jobLabel: 'Native Build QA',
    });
    assert.equal(mock2.createdComments.length, 1);
    const commentBody = mock2.createdComments[0].body;
    assert.ok(commentBody.includes('<!-- cairn-recurrence:2 -->'));
    assert.ok(commentBody.includes('<!-- cairn-affected-commits:111111aaaaaa,222222bbbbbb -->'));
    assert.ok(commentBody.includes('**Recurrence:** `2`'));
    assert.ok(commentBody.includes('Grouped Child Evidence:** `1`'));
  } finally {
    fs.rmSync(tmpDir, { recursive: true, force: true });
  }
});

test('requireVerifiedRegressionTest blocks closure even with CLEAN runs unless verifiedFixedSha and passing test exist', async () => {
  const tmpDir = fs.mkdtempSync(path.join(os.tmpdir(), 'cairn-sync-test-'));
  try {
    const jobLabel = 'Android Instrumentation QA (API 35)';
    const slug = slugifyJobLabel(jobLabel);
    const bugJsonPath = writeTempBugReport(tmpDir, { status: 'CLEAN', bugs: [] });
    const issue = {
      number: 404,
      body: `<!-- cairn-job-repro:${slug} -->\nDiscovered by **${jobLabel}**`,
    };
    const commentsByIssue = {
      404: [{ body: `<!-- cairn-job-clean:${slug} -->\n<!-- cairn-clean-count:${slug}:2 -->` }],
    };

    const blockedMock = createMockGitHub({ issues: [issue], commentsByIssue });
    const blockedRes = await syncBugsToGitHubIssues({
      ...blockedMock,
      bugJsonPath,
      jobLabel,
      autoCloseResolved: true,
      minConsecutiveCleanRuns: 2,
      requireVerifiedRegressionTest: true,
      verifiedFixedSha: '',
      regressionTestName: 'PinTest#unlock',
      regressionTestPassed: true,
    });
    assert.equal(blockedRes.closed, 0);
    assert.equal(blockedMock.updatedIssues.length, 0);

    const allowedMock = createMockGitHub({ issues: [issue], commentsByIssue });
    const allowedRes = await syncBugsToGitHubIssues({
      ...allowedMock,
      bugJsonPath,
      jobLabel,
      autoCloseResolved: true,
      minConsecutiveCleanRuns: 2,
      requireVerifiedRegressionTest: true,
      verifiedFixedSha: 'deadbeef9999',
      regressionTestName: 'PinTest#unlock',
      regressionTestPassed: true,
    });
    assert.equal(allowedRes.closed, 1);
    assert.equal(allowedMock.updatedIssues.length, 1);
    assert.ok(allowedMock.createdComments[allowedMock.createdComments.length - 1].body.includes('deadbeef9999'));
  } finally {
    fs.rmSync(tmpDir, { recursive: true, force: true });
  }
});

test('redundant gradle_build summary bugs are suppressed when primary compile/test defects exist', async () => {
  const tmpDir = fs.mkdtempSync(path.join(os.tmpdir(), 'cairn-sync-test-'));
  try {
    const rawBugs = [
      {
        fingerprint: 'aaaa11112222',
        source: 'gradle_compile',
        signature: 'e: native/X.kt:12:4 Unresolved reference foo',
        severity: 'HIGH',
        category: 'COMPILE',
        finding_class: 'app_defect',
        location: 'gradle.log:1',
        message: 'Unresolved reference foo',
      },
      {
        fingerprint: 'bbbb33334444',
        source: 'gradle_build',
        signature: '> Task :app:compileDebugKotlin FAILED',
        severity: 'CRITICAL',
        category: 'INFRA',
        finding_class: 'infra_failure',
        location: 'gradle.log:2',
        message: '> Task :app:compileDebugKotlin FAILED',
      },
      {
        fingerprint: 'cccc55556666',
        source: 'gradle_build',
        signature: 'FAILURE: Build failed with an exception.',
        severity: 'CRITICAL',
        category: 'INFRA',
        finding_class: 'infra_failure',
        location: 'gradle.log:3',
        message: 'FAILURE: Build failed with an exception.',
      },
      {
        fingerprint: 'dddd77778888',
        source: 'gradle_build',
        signature: 'GRADLE_INFRA_NETWORK:UnknownHostException',
        severity: 'CRITICAL',
        category: 'INFRA',
        finding_class: 'infra_failure',
        location: 'gradle.log:4',
        message: 'Could not resolve dependency: UnknownHostException',
      },
    ];
    const filtered = filterRedundantGradleSummaryBugs(rawBugs);
    assert.equal(filtered.suppressedCount, 2);
    assert.equal(filtered.bugs.length, 2);

    const bugJsonPath = writeTempBugReport(tmpDir, { status: 'BUILD_OR_INFRA_FAILED', bugs: rawBugs });
    const mock = createMockGitHub({ issues: [] });
    const res = await syncBugsToGitHubIssues({
      ...mock,
      bugJsonPath,
      jobLabel: 'Android App Debug APK Build',
    });
    assert.equal(res.created, 2);
    assert.ok(mock.createdIssues.some((i) => i.body.includes('aaaa11112222')));
    assert.ok(mock.createdIssues.some((i) => i.body.includes('dddd77778888')));
    assert.ok(!mock.createdIssues.some((i) => i.body.includes('bbbb33334444')));
    assert.ok(!mock.createdIssues.some((i) => i.body.includes('cccc55556666')));
  } finally {
    fs.rmSync(tmpDir, { recursive: true, force: true });
  }
});

test('historical open Issue #74 (API 26 run #50816074584, fingerprint 835dc367dd34) stays preserved against newer API 31/35 runs', async () => {
  const tmpDir = fs.mkdtempSync(path.join(os.tmpdir(), 'cairn-sync-test-'));
  try {
    const issue74 = {
      number: 74,
      body: [
        '<!-- cairn-bug-sig:835dc367dd34 -->',
        '<!-- cairn-job-repro:android-matrix-api-26 -->',
        '<!-- cairn-first-seen:historical|2026-12-21T14:05:38Z -->',
        'Discovered by **Android Matrix (API 26)** in CI run [#50816074584](https://github.com/mobinis/Self-care-and-life-changing-v3/actions/runs/50816074584).',
      ].join('\n'),
    };
    const api31Slug = slugifyJobLabel('Android 12 Instrumentation Suite (API 31 Standard)');
    const preservation = evaluateHistoricalIssuePreservation({
      issue: issue74,
      comments: [
        { body: `<!-- cairn-job-clean:${api31Slug} -->\n<!-- cairn-clean-count:${api31Slug}:5 -->` },
      ],
      currentJobSlug: api31Slug,
      addingCleanNow: true,
      minConsecutiveCleanRuns: 2,
    });
    assert.equal(preservation.preserveOpen, true);
    assert.equal(preservation.eligibleForClose, false);
    assert.deepEqual(preservation.unmatchedOwningLanes, ['android-matrix-api-26']);

    const bugJsonPath = writeTempBugReport(tmpDir, { status: 'CLEAN', bugs: [] });
    const mock = createMockGitHub({ issues: [issue74], commentsByIssue: { 74: [] } });
    const syncRes = await syncBugsToGitHubIssues({
      ...mock,
      bugJsonPath,
      jobLabel: 'Android 12 Instrumentation Suite (API 31 Standard)',
      autoCloseResolved: true,
      minConsecutiveCleanRuns: 1,
    });
    assert.equal(syncRes.closed, 0);
    assert.equal(mock.updatedIssues.length, 0);
  } finally {
    fs.rmSync(tmpDir, { recursive: true, force: true });
  }
});

test('malformed bug-log.json warns and returns zero counts instead of crashing the CI step', async () => {
  const tmpDir = fs.mkdtempSync(path.join(os.tmpdir(), 'cairn-sync-badjson-'));
  try {
    const bugJsonPath = path.join(tmpDir, 'bug-log.json');
    fs.writeFileSync(bugJsonPath, '{truncated', 'utf8');
    const warnings = [];
    const mock = createMockGitHub({});
    mock.core.warning = (msg) => warnings.push(msg);

    const result = await syncBugsToGitHubIssues({
      ...mock,
      bugJsonPath,
      jobLabel: 'Malformed JSON Test',
    });

    assert.deepEqual(result, {
      created: 0,
      commented: 0,
      cleanNoted: 0,
      closed: 0,
      candidateClosures: [],
      skipped: 0,
    });
    assert.equal(warnings.length, 1);
    assert.match(warnings[0], /Could not parse/);
  } finally {
    fs.rmSync(tmpDir, { recursive: true, force: true });
  }
});

test('null/non-Error rejection in createLabel warns safely without throwing TypeError', async () => {
  const tmpDir = fs.mkdtempSync(path.join(os.tmpdir(), 'cairn-sync-nullerr-'));
  try {
    const bugJsonPath = writeTempBugReport(tmpDir, {
      status: 'BUGS_FOUND',
      bugs: [
        {
          severity: 'HIGH',
          category: 'TEST_FAILURE',
          source: 'android_emulator',
          signature: 'SampleFailure',
          location: 'SampleTest.kt:1',
          message: 'Sample failure detail',
        },
      ],
    });
    const warnings = [];
    const mock = createMockGitHub({});
    mock.core.warning = (msg) => warnings.push(msg);
    mock.github.rest.issues.createLabel = async () => {
      throw null;
    };

    const result = await syncBugsToGitHubIssues({
      ...mock,
      bugJsonPath,
      jobLabel: 'Null Error Label Test',
    });

    assert.equal(result.created, 1);
    assert.equal(warnings.length, 2);
  } finally {
    fs.rmSync(tmpDir, { recursive: true, force: true });
  }
});

test('onlyUmbrellaInfra collapses multiple infra failures into max 1 umbrella issue and ignores app defects', async () => {
  const tmpDir = fs.mkdtempSync(path.join(os.tmpdir(), 'cairn-sync-umbrella-'));
  try {
    const bugJsonPath = writeTempBugReport(tmpDir, {
      status: 'BUILD_OR_INFRA_FAILED',
      bugs: [
        { severity: 'HIGH', category: 'INFRA', finding_class: 'infra_failure', source: 'jvm_unit', signature: 'JUNIT_INFRA:maven1', location: 'A.xml', message: 'maven fail 1', child_evidence: ['A#t1', 'A#t2'] },
        { severity: 'HIGH', category: 'INFRA', finding_class: 'infra_failure', source: 'gradle_build', signature: 'SDK_MISSING', location: 'gradle.log', message: 'sdk missing' },
        { severity: 'MEDIUM', category: 'TEST_FAILURE', finding_class: 'app_defect', source: 'android_emulator', signature: 'AppBug#x', location: 'X.xml', message: 'button hidden' },
      ],
    });
    const mock = createMockGitHub({ issues: [] });
    const res = await syncBugsToGitHubIssues({
      ...mock,
      bugJsonPath,
      jobLabel: 'API 31 Lab',
      onlyUmbrellaInfra: true,
      maxNewIssuesPerRun: 1,
    });
    assert.equal(res.created, 1);
    assert.equal(mock.createdIssues.length, 1);
    assert.match(mock.createdIssues[0].title, /CI Infra Umbrella/);
    assert.ok(!mock.createdIssues[0].body.includes('button hidden'));

    // App defects only -> 0 issues opened
    const appOnlyPath = writeTempBugReport(tmpDir, {
      status: 'BUGS_FOUND',
      bugs: [
        { severity: 'HIGH', category: 'TEST_FAILURE', finding_class: 'app_defect', source: 'android_emulator', signature: 'AppBug#y', location: 'Y.xml', message: 'visual overlap' },
      ],
    });
    const mock2 = createMockGitHub({ issues: [] });
    const res2 = await syncBugsToGitHubIssues({
      ...mock2,
      bugJsonPath: appOnlyPath,
      jobLabel: 'API 31 Lab',
      onlyUmbrellaInfra: true,
      maxNewIssuesPerRun: 1,
    });
    assert.equal(res2.created, 0);
    assert.equal(mock2.createdIssues.length, 0);
  } finally {
    fs.rmSync(tmpDir, { recursive: true, force: true });
  }
});

