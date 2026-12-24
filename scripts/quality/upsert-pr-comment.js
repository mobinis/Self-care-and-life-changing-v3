'use strict';

/**
 * Updates a single sticky PR comment (marker: <!-- cairn-qa-lab-sticky-comment -->)
 * instead of flooding GitHub Issues with dozens of duplicate comments/issues per run.
 * Safe to invoke from actions/github-script@v8.
 */
const fs = require('node:fs');

const STICKY_MARKER = '<!-- cairn-qa-lab-sticky-comment -->';

async function upsertStickyPrComment({ github, context, core, commentPath }) {
  if (!commentPath || !fs.existsSync(commentPath)) {
    core.info(`Sticky PR comment skipped: missing ${commentPath}`);
    return { action: 'skipped', reason: 'missing_file' };
  }
  const prNumber = context.payload && context.payload.pull_request ? context.payload.pull_request.number : null;
  if (!prNumber) {
    core.info('Sticky PR comment skipped: event is not a pull_request.');
    return { action: 'skipped', reason: 'not_pr' };
  }
  const rawBody = fs.readFileSync(commentPath, 'utf8').trim();
  if (!rawBody) {
    return { action: 'skipped', reason: 'empty_body' };
  }
  const body = rawBody.includes(STICKY_MARKER) ? rawBody : `${STICKY_MARKER}\n${rawBody}`;

  const { owner, repo } = context.repo;
  const existing = await github.paginate(github.rest.issues.listComments, {
    owner,
    repo,
    issue_number: prNumber,
    per_page: 100,
  });
  const match = existing.find((c) => c && typeof c.body === 'string' && c.body.includes(STICKY_MARKER));
  if (match) {
    await github.rest.issues.updateComment({
      owner,
      repo,
      comment_id: match.id,
      body,
    });
    return { action: 'updated', commentId: match.id };
  }
  const created = await github.rest.issues.createComment({
    owner,
    repo,
    issue_number: prNumber,
    body,
  });
  return { action: 'created', commentId: created && created.data ? created.data.id : null };
}

module.exports = { STICKY_MARKER, upsertStickyPrComment };
