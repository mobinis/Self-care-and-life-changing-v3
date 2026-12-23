import assert from 'node:assert/strict';
import test from 'node:test';
import { createSeedState } from '../../data/seedState';
import { inspectPdfBytes } from '../curatedPdfInspector';
import {
  checkSsrfSafeHttpUrl,
  commitStagedImport,
  stageBibtexImport,
  stageCsvImport,
  stageJsonResearchPack,
  stageMarkdownResearchPack,
  stageMultiUrlLines,
  stagePdfFileImport,
  stageTextFileImport,
  stageUrlInput,
} from '../curatedResourceImportEngine';

test('checkSsrfSafeHttpUrl rejects loopback, RFC1918 private IPs, credentials, and unsafe schemes', () => {
  assert.equal(checkSsrfSafeHttpUrl('https://developer.android.com/guide?utm_source=x').ok, true);
  assert.equal(checkSsrfSafeHttpUrl('http://localhost:3000/test').ok, false);
  assert.equal(checkSsrfSafeHttpUrl('http://127.0.0.1/admin').ok, false);
  assert.equal(checkSsrfSafeHttpUrl('http://192.168.1.50/router').ok, false);
  assert.equal(checkSsrfSafeHttpUrl('http://10.0.0.1/internal').ok, false);
  assert.equal(checkSsrfSafeHttpUrl('http://169.254.169.254/latest/meta-data/').ok, false);
  assert.equal(checkSsrfSafeHttpUrl('http://[::1]/local').ok, false);
  assert.equal(checkSsrfSafeHttpUrl('https://user:pass@example.com').ok, false);
  assert.equal(checkSsrfSafeHttpUrl('javascript:alert(1)').ok, false);
});

test('multi-URL batch staging preserves valid items when one URL is invalid (partial batch isolation)', () => {
  const seed = createSeedState();
  const staged = stageMultiUrlLines(
    [
      '- [Android Share Docs](https://developer.android.com/training/sharing/receive)',
      'http://127.0.0.1:8080/internal-ssrf',
      'javascript:alert(1)',
      'Attention Paper https://arxiv.org/abs/1706.03762',
    ].join('\n'),
    seed
  );

  assert.equal(staged.items.filter((i) => i.valid).length, 2);
  assert.equal(staged.items.filter((i) => !i.valid).length, 2);
  assert.equal(staged.errors.length, 2);
  assert.equal(staged.hasAnyValid, true);
});

test('CSV and BibTeX parsers stage valid metadata and surface per-entry errors cleanly', () => {
  const seed = createSeedState();
  const csv = [
    'title,url,kind,author,doi,tags',
    '"Spaced Repetition Study","https://example.org/sr","academic_paper","Wozniak","10.1000/sr1","memory;learning"',
    '"Bad Row","http://192.168.0.1/secret","web_article","X","",""',
  ].join('\n');
  const csvStage = stageCsvImport(csv, seed);
  assert.equal(csvStage.items.length, 2);
  assert.equal(csvStage.items[0].valid, true);
  assert.deepEqual(csvStage.items[0].tags, ['memory', 'learning']);
  assert.equal(csvStage.items[1].valid, false);

  const bib = `
@article{vaswani2017attention,
  title = {Attention Is All You Need},
  author = {Vaswani, Ashish},
  year = {2017},
  url = {https://arxiv.org/abs/1706.03762},
  doi = {10.48550/arXiv.1706.03762}
}
`;
  const bibStage = stageBibtexImport(bib, seed);
  assert.equal(bibStage.items.length, 1);
  assert.equal(bibStage.items[0].valid, true);
  assert.equal(bibStage.items[0].arxivId, '1706.03762');
});

test('Markdown deep-research pack preserves claims and flags unresolved citations for review', () => {
  const seed = createSeedState();
  const md = `
# Sleep Deprivation & Executive Function
Question: How does 24h sleep loss affect prefrontal inhibitory control?
Scope: Controlled adult lab studies

## Sources
- [1] [PMC Review](https://example.org/sleep-review) — Controlled meta-analysis
- [2] [Protocol Guide](https://docs.example.org/sleep-protocol)

## Claims
- Working memory accuracy drops significantly after 20+ hours awake [1].
- Hormonal cortisol rebounds within 48 hours of recovery sleep [99].

## Open Questions
- How strongly does caffeine mask self-reported impairment vs objective stroop error?
`;
  const preview = stageMarkdownResearchPack(md, seed);
  assert.equal(preview.items.filter((i) => i.valid).length, 2);
  assert.ok(preview.packDraft);
  assert.equal(preview.packDraft.title, 'Sleep Deprivation & Executive Function');
  assert.equal(preview.packDraft.claims.length, 2);
  assert.equal(preview.packDraft.claims[0].referenceIds.length, 1);
  assert.equal(preview.packDraft.claims[0].status, 'supported');
  assert.equal(preview.packDraft.claims[1].status, 'uncertain');
  assert.equal(preview.packDraft.hasUnresolvedCitations, true);
  assert.equal(preview.warnings.length, 1);
});

test('JSON research pack staging + idempotent commit skips duplicates on retry', () => {
  const seed = createSeedState();
  const payload = JSON.stringify({
    schema: 'cairn_research_pack_v1',
    title: 'Deliberate Practice Evidence Pack',
    researchQuestion: 'What separates deliberate practice from repetition?',
    references: [
      { id: 'r_eric', title: 'Role of Deliberate Practice', url: 'https://example.org/ericsson?utm_source=test', author: 'Ericsson', role: 'primary' },
    ],
    claims: [
      { statement: 'Feedback latency drives skill slope.', referenceIds: ['r_eric'], evidenceStrength: 'moderate', status: 'supported' },
    ],
  });

  const firstPreview = stageJsonResearchPack(payload, seed);
  const firstCommit = commitStagedImport(seed, firstPreview, { targetPackMode: 'new_pack', nowMs: 10000 });
  assert.equal(firstCommit.addedCount, 1);
  assert.equal(firstCommit.skippedCount, 0);
  assert.ok(firstCommit.committedPackId);
  assert.equal(firstCommit.nextLibrary.researchPacks[0].claims.length, 1);
  assert.equal(firstCommit.nextLibrary.researchPacks[0].references[0].resourceId, firstCommit.nextLibrary.resources[0].id);

  // Retry exact same import -> idempotent!
  const updatedSeed = { ...seed, curatedLibrary: firstCommit.nextLibrary };
  const retryPreview = stageJsonResearchPack(payload, updatedSeed);
  assert.ok(retryPreview.items[0].duplicateMatch);
  assert.equal(retryPreview.items[0].duplicateAction, 'skip_duplicate');

  const retryCommit = commitStagedImport(updatedSeed, retryPreview, { targetPackMode: 'resources_only', nowMs: 20000 });
  assert.equal(retryCommit.addedCount, 0);
  assert.equal(retryCommit.skippedCount, 1);
  assert.equal(retryCommit.nextLibrary.resources.length, 1);
});

test('commitStagedImport supports attaching new resources to an existing Research Pack and local PDF inspection reports honestly', async () => {
  const seed = createSeedState();
  const packStage = stageUrlInput('https://example.org/source-one', seed, { title: 'Source One' });
  const c1 = commitStagedImport(seed, packStage, { targetPackMode: 'new_pack', newPackTitle: 'Topic Pack', nowMs: 1000 });
  assert.ok(c1.committedPackId);

  const stateWithPack = { ...seed, curatedLibrary: c1.nextLibrary };
  const secondUrl = stageUrlInput('https://example.org/source-two', stateWithPack, { title: 'Source Two' });
  const c2 = commitStagedImport(stateWithPack, secondUrl, {
    targetPackMode: 'existing_pack',
    existingPackId: c1.committedPackId,
    nowMs: 2000,
  });
  assert.equal(c2.nextLibrary.researchPacks[0].references.length, 2);

  // Minimal valid uncompressed PDF with /Info and BT..ET literal text
  const rawPdf = [
    '%PDF-1.4',
    '1 0 obj << /Title (Offline Guide) /Author (Ada Lovelace) >> endobj',
    '2 0 obj << /Length 44 >> stream',
    'BT (Hello Cairn Reader) Tj ET',
    'endstream endobj',
    '%%EOF',
  ].join('\n');
  const pdfResult = await inspectPdfBytes(new TextEncoder().encode(rawPdf), 'offline_guide.pdf');
  assert.equal(pdfResult.ok, true);
  assert.equal(pdfResult.title, 'Offline Guide');
  assert.equal(pdfResult.author, 'Ada Lovelace');
  assert.equal(pdfResult.extractionStatus, 'full_text');
  assert.match(pdfResult.extractedText, /Hello Cairn Reader/);

  // Encrypted PDF should fail-closed on text extraction and report encrypted_or_unsupported honestly
  const encPdf = '%PDF-1.4\n1 0 obj << /Title (Locked) /Encrypt 2 0 R >> endobj';
  const encResult = await inspectPdfBytes(new TextEncoder().encode(encPdf), 'locked.pdf');
  assert.equal(encResult.extractionStatus, 'encrypted_or_unsupported');
  assert.equal(encResult.extractedText, '');
});

test('stagePdfFileImport and stageTextFileImport preserve honest extraction status and dispatch formats', async () => {
  const seed = createSeedState();
  const emptyPdf = await stagePdfFileImport(new Uint8Array(0), 'empty.pdf', seed);
  assert.equal(emptyPdf.hasAnyValid, false);
  assert.equal(emptyPdf.items[0].extractionStatus, 'invalid_pdf');

  const txtRes = stageTextFileImport('Deliberate study notes line 1\nLine 2', 'study-notes.txt', seed);
  assert.equal(txtRes.hasAnyValid, true);
  assert.equal(txtRes.items[0].kind, 'research_note');
  assert.equal(txtRes.items[0].attachmentRef, 'study-notes.txt');
  assert.equal(txtRes.items[0].extractionStatus, 'text_file');

  const mdHeadingQ = stageMarkdownResearchPack(
    '# Memory Lab\n## Research Question\nHow do numbered sources link automatically?\n\n## Sources\n1. [Paper One](https://example.org/one)\n\n## Claims\n- Numbered citation resolves cleanly [1]',
    seed
  );
  assert.equal(mdHeadingQ.packDraft?.researchQuestion, 'How do numbered sources link automatically?');
  assert.equal(mdHeadingQ.packDraft?.claims[0].status, 'supported');
  assert.equal(mdHeadingQ.packDraft?.claims[0].referenceIds.length, 1);

  const nestedJson = stageJsonResearchPack(
    JSON.stringify({
      schema: 'cairn_research_pack_v1',
      pack: {
        title: 'Nested Pack',
        researchQuestion: 'Does nested wrapper unwrap cleanly?',
        resources: [{ id: 'n1', title: 'Nested Source', url: 'https://example.org/nested' }],
        claims: [{ statement: 'Nested claim works.', referenceIds: ['n1'], status: 'supported' }],
      },
    }),
    seed
  );
  assert.equal(nestedJson.hasAnyValid, true);
  assert.equal(nestedJson.packDraft?.title, 'Nested Pack');
  assert.equal(nestedJson.packDraft?.claims[0].referenceIds.length, 1);
});
