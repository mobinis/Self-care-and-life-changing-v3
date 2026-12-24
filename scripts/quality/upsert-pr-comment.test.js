'use strict';

const assert = require('node:assert/strict');
const fs = require('node:fs');
const os = require('node:os');
const path = require('node:path');
const test = require('node:test');

const { STICKY_MARKER, upsertStickyPrComment } = require('./upsert-pr-comment.js');

function makeMockCore() {
  const logs = [];
  return { logs, info: (m) => logs.push(m), warning: (m) => logs.push(m) };
}

test('creates sticky PR comment when none exists', async () => {
  const dir = fs.mkdtempSync(path.join(os.tmpdir(), 'cairn-sticky-'));
  const file = path.join(dir, 'pr.md');
  fs.writeFileSync(file, '## QA Summary\nAll good.', 'utf8');
  let createdBody = null;
  const github = {
    paginate: async () => [],
    rest: {
      issues: {
        listComments: {},
        createComment: async (args) => {
          createdBody = args.body;
          return { data: { id: 42 } };
        },
        updateComment: async () => {
          throw new Error('should not update');
        },
      },
    },
  };
  const res = await upsertStickyPrComment({
    github,
    context: { repo: { owner: 'o', repo: 'r' }, payload: { pull_request: { number: 7 } } },
    core: makeMockCore(),
    commentPath: file,
  });
  assert.equal(res.action, 'created');
  assert.equal(res.commentId, 42);
  assert.ok(createdBody.includes(STICKY_MARKER));
  fs.rmSync(dir, { recursive: true, force: true });
});

test('updates existing sticky PR comment instead of duplicating', async () => {
  const dir = fs.mkdtempSync(path.join(os.tmpdir(), 'cairn-sticky-'));
  const file = path.join(dir, 'pr.md');
  fs.writeFileSync(file, `${STICKY_MARKER}\nUpdated report`, 'utf8');
  let updatedId = null;
  const github = {
    paginate: async () => [{ id: 99, body: `${STICKY_MARKER}\nOld report` }],
    rest: {
      issues: {
        listComments: {},
        createComment: async () => {
          throw new Error('should not create');
        },
        updateComment: async (args) => {
          updatedId = args.comment_id;
          return { data: { id: args.comment_id } };
        },
      },
    },
  };
  const res = await upsertStickyPrComment({
    github,
    context: { repo: { owner: 'o', repo: 'r' }, payload: { pull_request: { number: 7 } } },
    core: makeMockCore(),
    commentPath: file,
  });
  assert.equal(res.action, 'updated');
  assert.equal(updatedId, 99);
  fs.rmSync(dir, { recursive: true, force: true });
});

test('skips cleanly on non-PR events', async () => {
  const dir = fs.mkdtempSync(path.join(os.tmpdir(), 'cairn-sticky-'));
  const file = path.join(dir, 'pr.md');
  fs.writeFileSync(file, 'hi', 'utf8');
  const res = await upsertStickyPrComment({
    github: {},
    context: { repo: { owner: 'o', repo: 'r' }, payload: {} },
    core: makeMockCore(),
    commentPath: file,
  });
  assert.equal(res.action, 'skipped');
  assert.equal(res.reason, 'not_pr');
  fs.rmSync(dir, { recursive: true, force: true });
});
