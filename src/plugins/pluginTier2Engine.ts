import {
  containsUnsafeMarkupOrUri,
  sanitizeUserText,
  type BacklinkReference,
  type DanglingWikiLink,
  type PluginRecordItem,
  type RuleDistillationResult,
  type SearchQueryOptions,
  type SearchResultItem,
  type WikiLinkIndexReport,
  type WikiLinkToken,
} from './pluginSchema';
import { sha256Hex } from './pluginZip';

const WIKILINK_RE = /\[\[([^\]\r\n]{1,120})\]\]/g;
const BULLET_PREFIX_RE = /^([-*+•]|\d+[.)])\s+(.+)$/;
const ACTION_PREFIXES = [
  'todo:',
  'action:',
  'next:',
  'follow up:',
  'followup:',
  'review:',
  'practice:',
  'schedule:',
  'try:',
  'decide:',
  'write:',
  'check:',
] as const;

export const NON_AI_NOTICE = 'Deterministic rule-based local extraction — no AI used';

export function collectEffectiveTags(record: PluginRecordItem): string[] {
  const fromField = (record.fields['tags'] ?? '')
    .split(/[,;\s]+/)
    .map((t) => t.trim().replace(/^#/, ''))
    .filter((t) => t.length > 0);
  const combined: string[] = [];
  const seen = new Set<string>();
  for (const t of [...(record.tags || []), ...fromField]) {
    if (!seen.has(t)) {
      seen.add(t);
      combined.push(t);
    }
  }
  return combined;
}

export const PluginTier2SearchEngine = {
  collectEffectiveTags,

  searchRecords(
    recordsByCollection: Record<string, PluginRecordItem[]>,
    options: SearchQueryOptions = {}
  ): SearchResultItem[] {
    const cleanQuery = sanitizeUserText(options.queryText ?? '', 200, false).toLowerCase();
    const cleanTag = options.tagFilter?.trim().toLowerCase() || null;
    const cleanPara = options.paraFilter?.trim().toLowerCase() || null;

    const targetCollections: Array<[string, PluginRecordItem[]]> =
      options.collectionId && options.collectionId.trim().length > 0
        ? [[options.collectionId, recordsByCollection[options.collectionId] ?? []]]
        : Object.entries(recordsByCollection);

    const matches: SearchResultItem[] = [];

    for (const [colId, list] of targetCollections) {
      for (const rec of list) {
        if (!options.includeArchived && rec.isArchived) continue;
        if (options.favoritesOnly && !rec.isFavorite) continue;
        if (options.draftsOnly && !rec.isDraft) continue;

        const recordTags = collectEffectiveTags(rec);
        if (cleanTag && !recordTags.some((t) => t.toLowerCase() === cleanTag)) continue;

        const paraVal = (rec.fields['para_category'] ?? '').trim().toLowerCase();
        if (cleanPara && paraVal !== cleanPara) continue;

        if (!cleanQuery) {
          matches.push({
            collectionId: colId,
            record: rec,
            matchSnippet: sanitizeUserText(rec.summary, 160, false),
            relevanceScore: rec.isFavorite ? 2 : 1,
          });
        } else {
          let score = 0;
          const titleVal = (rec.fields['title'] ?? '').toLowerCase();
          const summaryLower = rec.summary.toLowerCase();
          if (titleVal.includes(cleanQuery)) score += 10;
          if (summaryLower.includes(cleanQuery)) score += 6;
          if (recordTags.some((t) => t.toLowerCase().includes(cleanQuery))) score += 5;
          const matchedFieldText = Object.values(rec.fields).find((v) =>
            v.toLowerCase().includes(cleanQuery)
          );
          if (matchedFieldText !== undefined) score += 4;

          if (score > 0) {
            const rawSnippet = matchedFieldText ?? rec.summary;
            matches.push({
              collectionId: colId,
              record: rec,
              matchSnippet: sanitizeUserText(rawSnippet, 180, false),
              relevanceScore: score,
            });
          }
        }
      }
    }

    const limit = Math.min(Math.max(1, options.limit ?? 100), 500);
    matches.sort((a, b) => {
      if (b.relevanceScore !== a.relevanceScore) return b.relevanceScore - a.relevanceScore;
      return b.record.updatedAt.localeCompare(a.record.updatedAt);
    });
    return matches.slice(0, limit);
  },
};

export const PluginWikiLinkEngine = {
  normalizeTargetKey(title: string): string {
    return title.normalize('NFC').trim().replace(/\s+/g, ' ').toLowerCase();
  },

  extractTokens(text: string): WikiLinkToken[] {
    if (!text.includes('[[')) return [];
    const out: WikiLinkToken[] = [];
    const seenKeys = new Set<string>();
    WIKILINK_RE.lastIndex = 0;
    let m: RegExpExecArray | null;
    while ((m = WIKILINK_RE.exec(text)) !== null) {
      const inner = m[1].trim();
      if (!inner) continue;
      const pipeIdx = inner.indexOf('|');
      const targetPart = pipeIdx >= 0 ? inner.slice(0, pipeIdx) : inner;
      const aliasPart = pipeIdx >= 0 ? inner.slice(pipeIdx + 1) : null;
      const rawTarget = sanitizeUserText(targetPart, 100, false);
      if (!rawTarget || containsUnsafeMarkupOrUri(rawTarget)) continue;
      const alias =
        aliasPart !== null ? sanitizeUserText(aliasPart, 80, false) || null : null;
      const key = PluginWikiLinkEngine.normalizeTargetKey(rawTarget);
      if (key && !seenKeys.has(key)) {
        seenKeys.add(key);
        out.push({
          raw: m[0],
          targetTitle: rawTarget,
          alias,
          normalizedKey: key,
        });
      }
    }
    return out;
  },

  extractTargetTitles(text: string): string[] {
    return PluginWikiLinkEngine.extractTokens(text).map((t) => t.targetTitle);
  },

  resolveNoteTitle(record: PluginRecordItem): string {
    const title = record.fields['title'];
    if (title && title.trim().length > 0) return title;
    const beforeBullet = record.summary.split(' • ')[0];
    return beforeBullet && beforeBullet.trim().length > 0 ? beforeBullet : record.id;
  },

  buildIndex(notes: PluginRecordItem[]): WikiLinkIndexReport {
    const activeNotes = notes.filter((n) => !n.isArchived);
    const keyToRecord = new Map<string, PluginRecordItem>();
    const titlesByKey: Record<string, string> = {};

    for (const note of activeNotes) {
      const title = PluginWikiLinkEngine.resolveNoteTitle(note);
      const key = PluginWikiLinkEngine.normalizeTargetKey(title);
      if (key && !keyToRecord.has(key)) {
        keyToRecord.set(key, note);
        titlesByKey[key] = title;
      }
    }

    const outgoing: Record<string, WikiLinkToken[]> = {};
    const backlinksMap = new Map<string, BacklinkReference[]>();
    const danglingCollectors = new Map<string, string[]>();
    const danglingDisplay = new Map<string, string>();

    for (const note of activeNotes) {
      const sourceTitle = PluginWikiLinkEngine.resolveNoteTitle(note);
      const bodyText = note.fields['body'] ?? '';
      const noteText = note.fields['note'] ?? '';
      let combinedText = '';
      if (bodyText.trim()) combinedText += bodyText;
      if (noteText.trim()) {
        if (combinedText.length > 0) combinedText += '\n';
        combinedText += noteText;
      }
      if (!bodyText.trim() && !noteText.trim() && note.summary.trim()) {
        combinedText = note.summary;
      }

      const parsed = PluginWikiLinkEngine.extractTokens(combinedText);
      const fromFieldLinks: WikiLinkToken[] = [];
      for (const title of note.wikiLinks || []) {
        const clean = sanitizeUserText(title, 100, false);
        const key = PluginWikiLinkEngine.normalizeTargetKey(clean);
        if (clean && key) {
          fromFieldLinks.push({
            raw: `[[${clean}]]`,
            targetTitle: clean,
            alias: null,
            normalizedKey: key,
          });
        }
      }

      const mergedTokens: WikiLinkToken[] = [];
      const mergedKeys = new Set<string>();
      for (const tok of [...parsed, ...fromFieldLinks]) {
        if (!mergedKeys.has(tok.normalizedKey)) {
          mergedKeys.add(tok.normalizedKey);
          mergedTokens.push(tok);
        }
      }

      outgoing[note.id] = mergedTokens;
      for (const tok of mergedTokens) {
        const targetRec = keyToRecord.get(tok.normalizedKey);
        if (targetRec) {
          if (targetRec.id !== note.id) {
            const arr = backlinksMap.get(targetRec.id) ?? [];
            arr.push({
              sourceRecordId: note.id,
              sourceTitle,
              targetTitle: PluginWikiLinkEngine.resolveNoteTitle(targetRec),
            });
            backlinksMap.set(targetRec.id, arr);
          }
        } else {
          if (!danglingDisplay.has(tok.normalizedKey)) {
            danglingDisplay.set(tok.normalizedKey, tok.targetTitle);
          }
          const refs = danglingCollectors.get(tok.normalizedKey) ?? [];
          refs.push(note.id);
          danglingCollectors.set(tok.normalizedKey, refs);
        }
      }
    }

    const backlinksByRecordId: Record<string, BacklinkReference[]> = {};
    for (const [recId, refs] of backlinksMap.entries()) {
      const deduped: BacklinkReference[] = [];
      const seenSrc = new Set<string>();
      for (const r of refs) {
        if (!seenSrc.has(r.sourceRecordId)) {
          seenSrc.add(r.sourceRecordId);
          deduped.push(r);
        }
      }
      backlinksByRecordId[recId] = deduped;
    }

    const danglingLinks: DanglingWikiLink[] = [];
    for (const [key, refs] of danglingCollectors.entries()) {
      danglingLinks.push({
        targetTitle: danglingDisplay.get(key) ?? key,
        normalizedKey: key,
        referencedByIds: Array.from(new Set(refs)),
      });
    }

    return {
      totalNotes: activeNotes.length,
      noteTitlesByKey: titlesByKey,
      outgoingByRecordId: outgoing,
      backlinksByRecordId,
      danglingLinks,
    };
  },

  createNoteRecordForDanglingTarget(params: {
    pluginId: string;
    schemaVersion: number;
    targetTitle: string;
    paraCategory?: string;
    nowEpochMs: number;
    correlationId: string;
  }): PluginRecordItem {
    const {
      pluginId,
      schemaVersion,
      targetTitle,
      paraCategory = 'Resource',
      nowEpochMs,
      correlationId,
    } = params;
    const cleanTitle = sanitizeUserText(targetTitle, 100, false);
    const nowIso = new Date(nowEpochMs).toISOString();
    const hash = sha256Hex(new TextEncoder().encode(`${correlationId}:${cleanTitle}`)).slice(0, 8);
    const recId = `rec_${nowEpochMs}_${hash}`;
    return {
      id: recId,
      pluginId,
      schemaVersion,
      fields: {
        title: cleanTitle,
        para_category: paraCategory,
        body: `Created from dangling [[${cleanTitle}]] link.`,
        tags: 'wikilink',
      },
      summary: `Title: ${cleanTitle} • PARA: ${paraCategory}`,
      createdAt: nowIso,
      updatedAt: nowIso,
      idempotencyKey: correlationId,
      tags: ['wikilink'],
      isDraft: false,
      isFavorite: false,
      isArchived: false,
      wikiLinks: [cleanTitle],
      editHistoryCount: 1,
    };
  },
};

export const DeterministicRuleDistiller = {
  NON_AI_NOTICE,

  distill(rawInput: string, maxChars: number = 8_000): RuleDistillationResult {
    const rawCodePoints = Array.from(rawInput).length;
    const normalized = sanitizeUserText(rawInput, maxChars, true);
    const wasTruncated = rawCodePoints > maxChars;

    if (!normalized) {
      return {
        noticeBanner: NON_AI_NOTICE,
        normalizedInputLength: 0,
        wasTruncated: false,
        headings: [],
        bullets: [],
        openQuestions: [],
        nextActions: [],
        wikiLinks: [],
        preservedSourceLines: [],
        structuredMarkdown: `[${NON_AI_NOTICE}]\nNo source text provided.`,
      };
    }

    const rawLines = normalized
      .split('\n')
      .map((l) => l.trim())
      .filter((l) => l.length > 0);

    const headings: string[] = [];
    const bullets: string[] = [];
    const openQuestions: string[] = [];
    const nextActions: string[] = [];
    const preservedSourceLines: string[] = [];

    for (const line of rawLines) {
      if (line.startsWith('#')) {
        const cleanHeading = line.replace(/^#+/, '').trim();
        if (cleanHeading) headings.push(cleanHeading);
        continue;
      }

      let matchedStructure = false;
      const bulletMatch = BULLET_PREFIX_RE.exec(line);
      const contentText = bulletMatch
        ? (() => {
            const b = bulletMatch[2].trim();
            if (b) {
              bullets.push(b);
              matchedStructure = true;
            }
            return b;
          })()
        : line;

      const sentences = contentText
        .split(/(?<=[.!?])\s+/)
        .map((s) => s.trim())
        .filter((s) => s.length > 0);
      for (const sentence of sentences) {
        if (sentence.endsWith('?')) {
          openQuestions.push(sentence);
          matchedStructure = true;
        }
      }

      const lowerLine = contentText.toLowerCase();
      if (ACTION_PREFIXES.some((prefix) => lowerLine.startsWith(prefix))) {
        nextActions.push(contentText);
        matchedStructure = true;
      }

      if (!matchedStructure) {
        preservedSourceLines.push(line);
      }
    }

    const wikiLinks = Array.from(new Set(PluginWikiLinkEngine.extractTargetTitles(normalized)));
    const distinctHeadings = Array.from(new Set(headings));
    const distinctBullets = Array.from(new Set(bullets));
    const distinctQuestions = Array.from(new Set(openQuestions));
    const distinctActions = Array.from(new Set(nextActions));

    const lines: string[] = [`Notice: ${NON_AI_NOTICE}`];
    if (wasTruncated) {
      lines.push(`(Input capped cleanly at ${maxChars} Unicode characters.)`);
    }
    if (distinctHeadings.length > 0) {
      lines.push('', 'Headings:');
      for (const h of distinctHeadings) lines.push(`- ${h}`);
    }
    if (distinctBullets.length > 0) {
      lines.push('', 'Key Points:');
      for (const b of distinctBullets) lines.push(`- ${b}`);
    }
    if (distinctActions.length > 0) {
      lines.push('', 'Next Actions (Rule Prefix Match):');
      for (const a of distinctActions) lines.push(`- ${a}`);
    }
    if (distinctQuestions.length > 0) {
      lines.push('', 'Open Questions:');
      for (const q of distinctQuestions) lines.push(`- ${q}`);
    }
    if (wikiLinks.length > 0) {
      lines.push('', 'Linked Notes Index:');
      for (const w of wikiLinks) lines.push(`- [[${w}]]`);
    }
    if (preservedSourceLines.length > 0) {
      lines.push('', 'Preserved Source Material:');
      for (const p of preservedSourceLines) lines.push(p);
    }

    return {
      noticeBanner: NON_AI_NOTICE,
      normalizedInputLength: normalized.length,
      wasTruncated,
      headings: distinctHeadings,
      bullets: distinctBullets,
      openQuestions: distinctQuestions,
      nextActions: distinctActions,
      wikiLinks,
      preservedSourceLines,
      structuredMarkdown: lines.join('\n').trim(),
    };
  },
};
