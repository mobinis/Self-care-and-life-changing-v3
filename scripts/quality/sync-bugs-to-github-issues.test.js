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
