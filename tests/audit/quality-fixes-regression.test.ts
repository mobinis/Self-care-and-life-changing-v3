import test from 'node:test';
import assert from 'node:assert/strict';
import http from 'node:http';
import { handleAiGatewayRequest, isSafeServerBaseUrl } from '../../server/aiGatewayHandler.js';
import { isSafeCustomPlatformBaseUrl, createFallbackProvidersCatalog } from '../../src/utils/cloudAiHubEngine';
import { DeterministicRuleDistiller, NON_AI_NOTICE } from '../../src/plugins/pluginTier2Engine';
import { validateHttpUrl } from '../../src/utils/libraryResourceEngine';

function startTestServer(): Promise<{ server: http.Server; url: string }> {
  return new Promise((resolve) => {
    const server = http.createServer((req, res) => {
      const handled = handleAiGatewayRequest(req, res, {
        env: { GEMINI_API_KEY: '' },
        probeOllama: false,
      });
      if (!handled) {
        res.statusCode = 404;
        res.end('Not Found');
      }
    });
    server.listen(0, '127.0.0.1', () => {
      const addr = server.address();
      const port = typeof addr === 'object' && addr ? addr.port : 0;
      resolve({ server, url: `http://127.0.0.1:${port}` });
    });
  });
}

test('HTTP AI Gateway live server handles /api/ai/providers and rejects unsupported methods', async () => {
  const { server, url } = await startTestServer();
  try {
    const resGet = await fetch(`${url}/api/ai/providers`);
    assert.equal(resGet.status, 200);
    const data = await resGet.json();
    assert.equal(typeof data, 'object');
    assert.ok(Array.isArray(data.providers));
    assert.equal(data.providers.length >= 11, true);

    const resPost = await fetch(`${url}/api/ai/providers`, { method: 'POST' });
    assert.equal(resPost.status, 405);
    const errData = await resPost.json();
    assert.equal(errData.code, 'METHOD_NOT_ALLOWED');
  } finally {
    server.close();
  }
});

test('HTTP AI Gateway chat endpoint rejects malformed JSON and oversized payloads', async () => {
  const { server, url } = await startTestServer();
  try {
    const resBadJson = await fetch(`${url}/api/ai/chat`, {
      method: 'POST',
      headers: { 'content-type': 'application/json' },
      body: '{"invalid": json',
    });
    assert.equal(resBadJson.status, 400);
    const badJsonData = await resBadJson.json();
    assert.equal(badJsonData.code, 'BAD_REQUEST');

    // Oversized body (> 256 KB MAX_BODY_BYTES)
    const bigString = 'x'.repeat(300 * 1024);
    const resBig = await fetch(`${url}/api/ai/chat`, {
      method: 'POST',
      headers: { 'content-type': 'application/json' },
      body: JSON.stringify({ huge: bigString }),
    });
    assert.equal(resBig.status, 413);
    const bigData = await resBig.json();
    assert.equal(bigData.code, 'PAYLOAD_TOO_LARGE');
  } finally {
    server.close();
  }
});

test('SSRF filtering rejects private, loopback, and metadata hosts across server and client', () => {
  const forbiddenTargets = [
    'https://10.0.0.1',
    'https://192.168.1.1',
    'https://172.16.0.1',
    'https://127.0.0.1',
    'https://localhost',
    'https://[::1]',
    'https://metadata.google.internal',
    'https://169.254.169.254',
    'https://cluster.local',
    'https://app.internal',
  ];

  for (const target of forbiddenTargets) {
    assert.equal(isSafeServerBaseUrl(target), false, `Server allowed unsafe target: ${target}`);
    assert.equal(isSafeCustomPlatformBaseUrl(target), false, `Client allowed unsafe target: ${target}`);
  }

  // Allowed public or explicit local dev presets
  assert.equal(isSafeServerBaseUrl('https://api.openai.com/v1'), true);
  assert.equal(isSafeServerBaseUrl('https://generativelanguage.googleapis.com'), true);
  assert.equal(isSafeServerBaseUrl('http://127.0.0.1:11434'), true);
  assert.equal(isSafeServerBaseUrl('http://localhost:3000'), true);
  assert.equal(isSafeServerBaseUrl('http://10.0.2.2:3000'), true);

  assert.equal(isSafeCustomPlatformBaseUrl('https://api.anthropic.com/v1'), true);
  assert.equal(isSafeCustomPlatformBaseUrl('http://127.0.0.1:11434/v1'), true);
});

test('Video and Book library URL validation prevents javascript: and data: link injection', () => {
  assert.equal(validateHttpUrl('javascript:alert(1)').ok, false);
  assert.equal(validateHttpUrl('data:text/html,<script>alert(1)</script>').ok, false);
  assert.equal(validateHttpUrl('file:///etc/hosts').ok, false);
  assert.equal(validateHttpUrl('https://www.youtube.com/watch?v=dQw4w9WgXcQ').ok, true);
  assert.equal(validateHttpUrl('http://example.com/lecture.mp4').ok, true);
});

test('Fallback catalog exports all 11 providers with unconfigured default status', () => {
  const catalog = createFallbackProvidersCatalog();
  assert.equal(catalog.providers.length, 11);
  for (const prov of catalog.providers) {
    assert.equal(prov.configured, false);
    assert.equal(prov.status, 'not_configured');
    assert.ok(prov.models.length > 0);
  }
});

test('DeterministicRuleDistiller operates 100% offline with zero AI invocation', () => {
  const sampleNote = `
# Weekly Review
Goal: Complete project roadmap.
TODO: Review pull requests and schedule alarm.
Learned that consistency compounds daily.
  `;
  const result = DeterministicRuleDistiller.distill(sampleNote);
  assert.equal(result.noticeBanner, NON_AI_NOTICE);
  assert.ok(result.structuredMarkdown.includes(NON_AI_NOTICE));
  assert.ok(Array.isArray(result.nextActions));
  assert.ok(result.nextActions.length > 0);
  assert.ok(Array.isArray(result.headings));
  assert.equal(result.headings[0], 'Weekly Review');
});
