/**
 * Actionable bug reporting, strict default redaction, line-number-independent
 * fingerprinting, cascading error grouping, local issue inbox, and regression
 * closure enforcement (Prompt 12).
 *
 * Security & privacy guarantees:
 * - Redacts PINs, API keys, Bearer/auth tokens, emails, phone numbers, URL query
 *   secrets, financial amounts, and private journal/notes markers by default.
 * - Never attaches raw databases or full AppState by default.
 * - Never silently sends reports to GitHub; stores locally with zero token needed.
 */

export type BugReportCategory =
  | 'visual_layout'
  | 'navigation'
  | 'data_loss'
  | 'broken_action'
  | 'performance'
  | 'accessibility'
  | 'other';

export type BugReportConfidence = 'confirmed' | 'suspected' | 'user_reported' | 'static_only' | 'blocked' | 'inconclusive';

export type BugReportStatus = 'open' | 'triaged' | 'fix_candidate' | 'verified_fixed' | 'wont_fix';

export const BUG_REPORT_CATEGORIES: ReadonlyArray<{ id: BugReportCategory; label: string }> = [
  { id: 'visual_layout', label: 'Visual / Layout' },
  { id: 'navigation', label: 'Navigation' },
  { id: 'data_loss', label: 'Data Loss' },
  { id: 'broken_action', label: 'Broken Action' },
  { id: 'performance', label: 'Performance' },
  { id: 'accessibility', label: 'Accessibility' },
  { id: 'other', label: 'Other' },
];

export const LOCAL_BUG_INBOX_KEY = 'cairn_local_bug_inbox_v1';

export interface BugAttachmentMeta {
  id: string;
  kind: 'screenshot_notice' | 'sanitized_log_excerpt' | 'screen_recording_opt_in';
  label: string;
  contentPreview: string;
  included: boolean;
}

export interface BugReportRecord {
  id: string;
  fingerprint: string;
  title: string;
  category: BugReportCategory;
  severity: 'critical' | 'high' | 'medium' | 'low';
  severityRationale: string;
  confidence: BugReportConfidence;
  status: BugReportStatus;
  route: string;
  subArea: string;
  appVersion: string;
  buildSha: string;
  platform: string;
  viewport: string;
  expectedBehavior: string;
  actualBehavior: string;
  reproSteps: string;
  attachments: BugAttachmentMeta[];
  rawDbAttached: false;
  fullStateAttached: false;
  recurrenceCount: number;
  firstSeenAt: string;
  lastSeenAt: string;
  affectedCommits: string[];
  verifiedFixedSha?: string;
  regressionTestName?: string;
  regressionTestPassed?: boolean;
  childEvidence?: Array<{ summary: string; location: string }>;
}

/**
 * Redacts sensitive payloads before preview, export, or local persistence.
 */
export function redactSensitiveText(input: string): string {
  if (!input) return '';
  let out = input;

  // API keys / tokens (Google, OpenAI, Anthropic, GitHub, Bearer)
  out = out.replace(/\bAIza[0-9A-Za-z_-]{20,}\b/g, '[REDACTED_API_KEY]');
  out = out.replace(/\bsk-[0-9A-Za-z_-]{16,}\b/g, '[REDACTED_API_KEY]');
  out = out.replace(/\bgh[pousr]_[0-9A-Za-z]{20,}\b/g, '[REDACTED_TOKEN]');
  out = out.replace(/(Bearer\s+)[A-Za-z0-9._~+/=-]{8,}/gi, '$1[REDACTED_TOKEN]');
  out = out.replace(
    /((?:x-goog-api-key|api[_-]?key|(?:access[_-]?|auth[_-]?|refresh[_-]?|id[_-]?)?token|secret|password)\s*[:=]\s*)["']?[^\s"',;}]+["']?/gi,
    '$1[REDACTED]'
  );

  // PIN codes in context (4-8 digits)
  out = out.replace(/(\bpin(?:\s+(?:code|lock|hash|is|was)){0,2}\s*[:=#]?\s*["']?)\d{4,8}\b/gi, '$1[REDACTED_PIN]');

  // Email addresses & phone numbers
  out = out.replace(/\b[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}\b/g, '[REDACTED_EMAIL]');
  out = out.replace(/\b(?:\+?\d{1,3}[-.\s]?)?\(?\d{3}\)?[-.\s]\d{3}[-.\s]\d{4}\b/g, '[REDACTED_PHONE]');

  // URL query secrets
  out = out.replace(/([?&](?:token|key|api_key|apikey|code|auth|session|sig)=)[^&\s]+/gi, '$1[REDACTED]');

  // Currency / financial figures
  out = out.replace(/([$€£৳¥]\s*)\d[\d,]*(?:\.\d{1,2})?/g, '$1[REDACTED_AMOUNT]');

  // Explicit private journal/note blocks
  out = out.replace(
    /((?:journal|private\s+note|userNotes|reflection|diary)\s*[:=]\s*)([^\n]{4,})/gi,
    '$1[REDACTED_PRIVATE_NOTE]'
  );

  return out;
}

/**
 * Normalizes signatures so line number shifts, timestamps, and hex addresses
 * do NOT generate duplicate fingerprints.
 */
export function normalizeSignatureForFingerprint(raw: string): string {
  return raw
    .trim()
    .toLowerCase()
    .replace(/\b\d{4}-\d{2}-\d{2}[t ]\d{2}:\d{2}:\d{2}(?:\.\d+)?z?\b/g, '<ts>')
    .replace(/:\d+:\d+/g, ':<loc>')
    .replace(/:\d+\b/g, ':<line>')
    .replace(/\bline\s+\d+\b/g, 'line <n>')
    .replace(/\b0x[0-9a-f]{4,}\b/g, '<hex>')
    .replace(/\s+/g, ' ')
    .slice(0, 160);
}

/** Pure deterministic 12-hex FNV-1a-derived fingerprint (browser + Node safe). */
export function computeStableFingerprint(parts: {
  source: string;
  category: string;
  route: string;
  signature: string;
}): string {
  const norm = [
    parts.source.trim().toLowerCase(),
    parts.category.trim().toLowerCase(),
    parts.route.trim().toLowerCase(),
    normalizeSignatureForFingerprint(parts.signature),
  ].join('|');
  let h1 = 0x811c9dc5;
  let h2 = 0x9e3779b1;
  for (let i = 0; i < norm.length; i += 1) {
    const ch = norm.charCodeAt(i);
    h1 ^= ch;
    h1 = Math.imul(h1, 0x01000193) >>> 0;
    h2 ^= ch + i;
    h2 = Math.imul(h2, 0x85ebca6b) >>> 0;
  }
  return `${h1.toString(16).padStart(8, '0')}${h2.toString(16).padStart(4, '0').slice(0, 4)}`;
}

/**
 * Assesses severity based on user impact & reachability rather than stamping
 * CRITICAL on every diagnostic line.
 */
export function inferSeverityFromCategory(
  category: BugReportCategory,
  actualBehavior: string
): { severity: BugReportRecord['severity']; rationale: string } {
  const low = actualBehavior.toLowerCase();
  if (category === 'data_loss' || low.includes('wipe') || low.includes('lost all') || low.includes('corrupt')) {
    return { severity: 'critical', rationale: 'Potential loss or corruption of user-owned records.' };
  }
  if (category === 'broken_action' || category === 'navigation' || low.includes('crash') || low.includes('stuck')) {
    return { severity: 'high', rationale: 'Blocks a user workflow or leaves the screen unusable.' };
  }
  if (category === 'accessibility' || category === 'performance') {
    return { severity: 'medium', rationale: 'Degrades usability or assistive-technology access without blocking all flows.' };
  }
  return { severity: 'low', rationale: 'Cosmetic or localized issue with an available workaround.' };
}

export function buildSanitizedBugReport(input: {
  title?: string;
  category: BugReportCategory;
  route: string;
  subArea?: string;
  appVersion: string;
  buildSha: string;
  platform: string;
  viewport: string;
  expectedBehavior: string;
  actualBehavior: string;
  reproSteps: string;
  sanitizedLogExcerpt?: string;
  includeScreenshotNotice?: boolean;
  includeRecordingOptIn?: boolean;
  nowIso?: string;
}): BugReportRecord {
  const nowIso = input.nowIso ?? new Date().toISOString();
  const expected = redactSensitiveText(input.expectedBehavior.trim());
  const actual = redactSensitiveText(input.actualBehavior.trim());
  const repro = redactSensitiveText(input.reproSteps.trim());
  const route = (input.route || 'unknown').trim();
  const subArea = (input.subArea || '').trim();
  const title = redactSensitiveText(
    (input.title?.trim() || `${input.category.replace('_', ' ')} on ${route}: ${actual.slice(0, 60)}`).trim()
  );

  const { severity, rationale } = inferSeverityFromCategory(input.category, actual);
  const fingerprint = computeStableFingerprint({
    source: 'user_report',
    category: input.category,
    route,
    signature: `${title} ${actual}`,
  });

  const attachments: BugAttachmentMeta[] = [];
  if (input.sanitizedLogExcerpt?.trim()) {
    const redactedLines = redactSensitiveText(input.sanitizedLogExcerpt.trim())
      .split(/\r?\n/)
      .slice(-20)
      .join('\n');
    attachments.push({
      id: `att_log_${fingerprint}`,
      kind: 'sanitized_log_excerpt',
      label: 'Sanitized recent log excerpt (max 20 lines)',
      contentPreview: redactedLines,
      included: true,
    });
  }
  if (input.includeScreenshotNotice) {
    attachments.push({
      id: `att_shot_${fingerprint}`,
      kind: 'screenshot_notice',
      label: 'Viewport screenshot metadata (no automatic background capture)',
      contentPreview: `Route=${route}, Viewport=${input.viewport}, Platform=${input.platform}`,
      included: true,
    });
  }
  if (input.includeRecordingOptIn) {
    attachments.push({
      id: `att_rec_${fingerprint}`,
      kind: 'screen_recording_opt_in',
      label: 'Opt-in screen recording consent noted (manual attach only)',
      contentPreview: 'User explicitly opted in; never recorded automatically in background.',
      included: true,
    });
  }

  return {
    id: `bug_${fingerprint}_${nowIso.replace(/[^0-9]/g, '').slice(0, 14)}`,
    fingerprint,
    title,
    category: input.category,
    severity,
    severityRationale: rationale,
    confidence: 'user_reported',
    status: 'open',
    route,
    subArea,
    appVersion: input.appVersion,
    buildSha: input.buildSha,
    platform: input.platform,
    viewport: input.viewport,
    expectedBehavior: expected,
    actualBehavior: actual,
    reproSteps: repro,
    attachments,
    rawDbAttached: false,
    fullStateAttached: false,
    recurrenceCount: 1,
    firstSeenAt: nowIso,
    lastSeenAt: nowIso,
    affectedCommits: input.buildSha ? [input.buildSha] : [],
  };
}

/**
 * Groups cascading compiler/runtime errors sharing the same root task/file
 * into one parent incident with child evidence.
 */
export function groupCascadingFindings(
  findings: ReadonlyArray<{ source: string; location: string; message: string; severity: BugReportRecord['severity'] }>
): Array<{
  parentLocation: string;
  source: string;
  summary: string;
  severity: BugReportRecord['severity'];
  childEvidence: Array<{ summary: string; location: string }>;
}> {
  const groups = new Map<
    string,
    {
      parentLocation: string;
      source: string;
      summary: string;
      severity: BugReportRecord['severity'];
      childEvidence: Array<{ summary: string; location: string }>;
    }
  >();
  const rank: Record<BugReportRecord['severity'], number> = { critical: 0, high: 1, medium: 2, low: 3 };

  for (const f of findings) {
    const baseFile = f.location.replace(/:\d+(?::\d+)?$/, '').trim() || f.source;
    const key = `${f.source}|${baseFile}`.toLowerCase();
    const existing = groups.get(key);
    if (!existing) {
      groups.set(key, {
        parentLocation: baseFile,
        source: f.source,
        summary: redactSensitiveText(f.message),
        severity: f.severity,
        childEvidence: [],
      });
    } else {
      existing.childEvidence.push({ summary: redactSensitiveText(f.message), location: f.location });
      if (rank[f.severity] < rank[existing.severity]) {
        existing.severity = f.severity;
      }
    }
  }
  return Array.from(groups.values());
}

/**
 * Regression closure rule: a defect can transition to `verified_fixed` ONLY when
 * a candidate SHA and passing regression test are both recorded.
 */
export function transitionBugStatus(
  report: BugReportRecord,
  nextStatus: BugReportStatus,
  evidence?: { verifiedFixedSha?: string; regressionTestName?: string; regressionTestPassed?: boolean }
): { ok: true; record: BugReportRecord } | { ok: false; error: string } {
  if (nextStatus === 'verified_fixed') {
    const sha = evidence?.verifiedFixedSha?.trim() || report.verifiedFixedSha?.trim() || '';
    const testName = evidence?.regressionTestName?.trim() || report.regressionTestName?.trim() || '';
    const passed = evidence?.regressionTestPassed ?? report.regressionTestPassed ?? false;
    if (!sha || !testName || !passed) {
      return {
        ok: false,
        error: 'Closing as Verified Fixed requires a fixed commit SHA, regression test name, and passing result.',
      };
    }
    return {
      ok: true,
      record: {
        ...report,
        status: 'verified_fixed',
        verifiedFixedSha: sha,
        regressionTestName: testName,
        regressionTestPassed: true,
      },
    };
  }
  return { ok: true, record: { ...report, status: nextStatus } };
}

export function computeEvidenceCompleteness(report: BugReportRecord): number {
  let score = 0;
  if (report.route) score += 20;
  if (report.expectedBehavior.trim()) score += 20;
  if (report.actualBehavior.trim()) score += 20;
  if (report.reproSteps.trim()) score += 20;
  if (report.attachments.some((a) => a.included)) score += 20;
  return score;
}

export function exportBugReportMarkdown(report: BugReportRecord): string {
  const includedAtts = report.attachments.filter((a) => a.included);
  const lines = [
    `# [Cairn Bug] ${report.title}`,
    '',
    `- **Fingerprint:** \`${report.fingerprint}\``,
    `- **Category:** \`${report.category}\` | **Severity:** \`${report.severity}\` (${report.severityRationale})`,
    `- **Confidence:** \`${report.confidence}\` | **Status:** \`${report.status}\``,
    `- **Route:** \`${report.route}\`${report.subArea ? ` (${report.subArea})` : ''}`,
    `- **Build:** \`v${report.appVersion}\` (\`${report.buildSha}\`) | **Platform:** \`${report.platform}\` | **Viewport:** \`${report.viewport}\``,
    `- **Recurrence:** ${report.recurrenceCount} (first: ${report.firstSeenAt}, last: ${report.lastSeenAt})`,
    `- **Raw DB attached:** \`false\` | **Full app state attached:** \`false\``,
    '',
    '## Expected Behavior',
    report.expectedBehavior || '_Not provided_',
    '',
    '## Actual Behavior',
    report.actualBehavior || '_Not provided_',
    '',
    '## Reproduction Steps',
    report.reproSteps || '_Not provided_',
  ];
  if (includedAtts.length > 0) {
    lines.push('', '## Included Sanitized Attachments');
    for (const att of includedAtts) {
      lines.push(`- **${att.label}**:\n\`\`\`\n${att.contentPreview}\n\`\`\``);
    }
  }
  return lines.join('\n');
}

export function loadLocalBugInbox(storage: Pick<Storage, 'getItem'> | null | undefined): BugReportRecord[] {
  if (!storage) return [];
  try {
    const raw = storage.getItem(LOCAL_BUG_INBOX_KEY);
    if (!raw) return [];
    const parsed = JSON.parse(raw);
    return Array.isArray(parsed) ? (parsed as BugReportRecord[]) : [];
  } catch {
    return [];
  }
}

export function saveReportToLocalInbox(
  inbox: ReadonlyArray<BugReportRecord>,
  incoming: BugReportRecord
): BugReportRecord[] {
  const existingIdx = inbox.findIndex((r) => r.fingerprint === incoming.fingerprint && r.status !== 'verified_fixed');
  if (existingIdx >= 0) {
    const prev = inbox[existingIdx];
    const commits = Array.from(new Set([...prev.affectedCommits, ...incoming.affectedCommits]));
    const updated: BugReportRecord = {
      ...prev,
      recurrenceCount: prev.recurrenceCount + 1,
      lastSeenAt: incoming.lastSeenAt,
      affectedCommits: commits,
      attachments: [...prev.attachments, ...incoming.attachments.filter((a) => !prev.attachments.some((pa) => pa.id === a.id))],
    };
    return inbox.map((item, idx) => (idx === existingIdx ? updated : item));
  }
  return [incoming, ...inbox];
}

export function persistLocalBugInbox(
  storage: Pick<Storage, 'setItem'> | null | undefined,
  inbox: ReadonlyArray<BugReportRecord>
): boolean {
  if (!storage) return false;
  try {
    storage.setItem(LOCAL_BUG_INBOX_KEY, JSON.stringify(inbox));
    return true;
  } catch {
    return false;
  }
}
