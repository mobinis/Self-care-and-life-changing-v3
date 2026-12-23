import type {
  AppState,
  ClassificationConfidenceTier,
  ClassificationCorrectionRecord,
  ClassificationEvidence,
  CuratedLibraryState,
  CuratedResourceKind,
  CuratedResourceRecord,
  ResourceClassificationState,
  ResourceDifficulty,
  ResourceEntityLink,
  ResourceVerificationStatus,
} from '../types';
import {
  createDefaultCuratedLibraryState,
  normalizeCanonicalUrl,
  normalizeResourceKind,
} from './curatedResourceEngine';
import { MONEY_TRACKS } from './moneyCurriculumData';
import { WHOLE_LIFE_DOMAINS } from './wholeLifeCatalog';

export const CLASSIFIER_VERSION = 'det_v1';
export const HIGH_CONFIDENCE_THRESHOLD = 0.78;
export const MEDIUM_CONFIDENCE_THRESHOLD = 0.45;
const MAX_CORRECTION_HISTORY = 500;

export const CANONICAL_PD_DOMAINS: ReadonlyArray<{ id: string; title: string }> = [
  { id: 'dom_psych', title: 'Psychology & Self-Understanding' },
  { id: 'dom_social', title: 'Social Dynamics & Relationships' },
  { id: 'dom_comm', title: 'Communication & Persuasion' },
  { id: 'dom_habits', title: 'Habits & Behaviour Change' },
  { id: 'dom_critical', title: 'Critical Thinking & Reasoning' },
  { id: 'dom_emotion', title: 'Emotional Regulation & Resilience' },
];

export const CANONICAL_WL_DOMAIN_IDS = new Set<string>(WHOLE_LIFE_DOMAINS.map((d) => d.id));
export const CANONICAL_PD_DOMAIN_IDS = new Set<string>(CANONICAL_PD_DOMAINS.map((d) => d.id));
export const CANONICAL_MONEY_TRACK_IDS = new Set<string>(MONEY_TRACKS.map((t) => t.id));

const WL_DOMAIN_KEYWORDS: Record<string, string[]> = {
  wl_physical_vitality: ['workout', 'strength', 'cardio', 'zone 2', 'fitness', 'exercise', 'mobility', 'hypertrophy', 'running', 'aerobic', 'training'],
  wl_sleep_recovery: ['sleep', 'circadian', 'insomnia', 'melatonin', 'rem', 'deep sleep', 'wake time', 'recovery', 'nap'],
  wl_nutrition_hydration: ['nutrition', 'protein', 'diet', 'hydration', 'electrolytes', 'micronutrient', 'calories', 'fasting', 'gut health', 'meal prep'],
  wl_appearance_environment: ['grooming', 'wardrobe', 'declutter', 'minimalism', 'workspace', 'interior', 'home organization', 'cleaning'],
  wl_posture_ergonomics: ['posture', 'ergonomic', 'spine', 'lumbar', 'desk setup', 'stretch', 'back pain', 'neck pain', 'wrist'],
  wl_emotional_wellbeing: ['emotion', 'anxiety', 'stress', 'burnout', 'mindfulness', 'meditation', 'cbt', 'regulation', 'resilience', 'grief', 'therapy'],
  wl_communication: ['communication', 'listening', 'negotiation', 'public speaking', 'persuasion', 'feedback', 'conflict resolution', 'assertive', 'writing'],
  wl_relationships_family: ['relationship', 'marriage', 'parenting', 'friendship', 'family', 'attachment', 'empathy', 'intimacy', 'social dynamics'],
  wl_career_craft: ['career', 'resume', 'interview', 'promotion', 'leadership', 'management', 'mentorship', 'deep work', 'portfolio', 'craftsmanship'],
  wl_money_ventures: ['finance', 'investing', 'budget', 'cashflow', 'savings', 'startup', 'saas', 'freelance', 'revenue', 'pricing', 'venture', 'tax', 'wealth', 'money'],
  wl_knowledge_stem: ['mathematics', 'physics', 'biology', 'chemistry', 'statistics', 'calculus', 'science', 'research paper', 'epidemiology', 'algorithm', 'neuroscience'],
  wl_digital_ai: ['ai', 'llm', 'machine learning', 'python', 'typescript', 'kotlin', 'software', 'programming', 'api', 'github', 'documentation', 'neural', 'agent', 'transformer'],
  wl_habits_systems: ['habit', 'routine', 'time blocking', 'productivity', 'atomic habits', 'kanban', 'notion', 'pkm', 'second brain', 'systems thinking', 'focus'],
  wl_creativity_content: ['design', 'typography', 'filmmaking', 'music', 'storytelling', 'content creation', 'youtube', 'illustration', 'creative writing', 'photography'],
  wl_practical_admin: ['insurance', 'legal', 'contract', 'passport', 'visa', 'estate', 'admin', 'maintenance', 'household', 'emergency fund'],
  wl_values_purpose: ['philosophy', 'ethics', 'stoicism', 'meaning', 'purpose', 'values', 'reflection', 'journaling', 'virtue', 'life vision'],
};

const PD_DOMAIN_KEYWORDS: Record<string, string[]> = {
  dom_psych: ['psychology', 'cognitive bias', 'personality', 'self-awareness', 'attachment', 'psyche', 'metacognition'],
  dom_social: ['social dynamics', 'friendship', 'networking', 'empathy', 'relationship', 'charisma', 'rapport'],
  dom_comm: ['communication', 'persuasion', 'rhetoric', 'negotiation', 'listening', 'public speaking', 'storytelling'],
  dom_habits: ['habit', 'behaviour change', 'behavior change', 'cue', 'routine', 'dopamine', 'procrastination', 'discipline'],
  dom_critical: ['critical thinking', 'reasoning', 'logic', 'bayesian', 'first principles', 'fallacy', 'decision making', 'epistemology'],
  dom_emotion: ['emotional regulation', 'resilience', 'stress', 'anxiety', 'mindfulness', 'stoicism', 'burnout'],
};

const MONEY_TRACK_KEYWORDS: Record<string, string[]> = {
  trk_awareness: ['money mindset', 'financial anxiety', 'spending habits', 'values spending', 'scarcity'],
  trk_literacy: ['financial literacy', 'compound interest', 'inflation', 'balance sheet', 'accounting', 'apr', 'index fund'],
  trk_cashflow: ['budget', 'cashflow', 'cash flow', 'savings rate', 'emergency fund', 'expense tracking', 'runway'],
  trk_earning: ['freelancing', 'salary', 'consulting', 'career income', 'raise', 'client work', 'skill stack'],
  trk_distribution: ['marketing', 'seo', 'copywriting', 'audience', 'affiliate', 'sales funnel', 'distribution', 'conversion'],
  trk_business: ['saas', 'startup', 'unit economics', 'cac', 'ltv', 'pricing', 'agency', 'ecommerce', 'business model'],
  trk_wealth: ['investing', 'portfolio', 'etf', 'asset allocation', 'diversification', 'retirement', 'dividend', 'wealth'],
};

const STOP_WORDS = new Set([
  'the', 'and', 'for', 'with', 'that', 'this', 'from', 'into', 'your', 'about', 'guide',
  'how', 'what', 'when', 'where', 'why', 'using', 'learn', 'introduction', 'complete',
  'course', 'book', 'article', 'video', 'paper', 'notes', 'study', 'plan', 'my', 'our',
]);

export interface MinimalClassificationPayload {
  id: string;
  title: string;
  subtitle?: string | null;
  description?: string | null;
  canonicalUrl?: string | null;
  author?: string | null;
  publisher?: string | null;
  kind: CuratedResourceKind;
  tags: string[];
  identifiers: CuratedResourceRecord['identifiers'];
  userNotes?: string;
  highlights?: string[];
}

export interface ClassificationStateInput {
  roadmapGoals?: AppState['roadmapGoals'];
  explorationItems?: AppState['explorationItems'];
  moneyPillar?: AppState['moneyPillar'];
  curatedLibrary?: AppState['curatedLibrary'];
  courses?: Array<{ id: string; title: string }>;
  nodes?: Array<{ id: string; n?: string; name?: string }>;
  connectedGoals?: Array<{ id: string; title: string }>;
}

function getHostFromUrl(url: string | null | undefined): string | null {
  if (!url) return null;
  try {
    return new URL(url).hostname.toLowerCase().replace(/^www\./, '');
  } catch {
    return null;
  }
}

export function getCanonicalCorrectionKey(record: Pick<CuratedResourceRecord, 'id' | 'canonicalUrl' | 'sourceUrl' | 'identifiers' | 'title'>): string {
  if (record.identifiers.doi) return `doi:${record.identifiers.doi.toLowerCase()}`;
  if (record.identifiers.isbn) return `isbn:${record.identifiers.isbn.toUpperCase()}`;
  if (record.identifiers.arxivId) return `arxiv:${record.identifiers.arxivId.toLowerCase()}`;
  const norm = normalizeCanonicalUrl(record.canonicalUrl ?? record.sourceUrl);
  if (norm) return `url:${norm}`;
  return `id:${record.id}`;
}

export function computeConfidenceTier(confidence: number): ClassificationConfidenceTier {
  if (confidence >= HIGH_CONFIDENCE_THRESHOLD) return 'high';
  if (confidence >= MEDIUM_CONFIDENCE_THRESHOLD) return 'medium';
  return 'low';
}

function tokenizeSignificant(text: string): string[] {
  return text
    .toLowerCase()
    .replace(/[^a-z0-9\s]+/g, ' ')
    .split(/\s+/)
    .filter((tok) => tok.length >= 4 && !STOP_WORDS.has(tok));
}

function countKeywordHit(haystack: string, keyword: string): boolean {
  if (!haystack) return false;
  if (keyword.includes(' ')) return haystack.includes(keyword);
  const escaped = keyword.replace(/[.*+?^${}()|[\]\\]/g, '\\$&');
  return new RegExp(`\\b${escaped}\\b`, 'i').test(haystack);
}

function detectSuggestedKind(record: CuratedResourceRecord, host: string | null, urlLower: string): { kind: CuratedResourceKind | null; evidence: ClassificationEvidence[] } {
  const evidence: ClassificationEvidence[] = [];
  if (record.identifiers.arxivId) {
    evidence.push({ field: 'identifiers', signal: record.identifiers.arxivId, target: 'kind:academic_paper', weight: 0.9, reason: 'arXiv identifier present' });
    return { kind: 'academic_paper', evidence };
  }
  if (record.identifiers.doi) {
    evidence.push({ field: 'identifiers', signal: record.identifiers.doi, target: 'kind:academic_paper', weight: 0.85, reason: 'DOI identifier present' });
    return { kind: 'academic_paper', evidence };
  }
  if (record.identifiers.isbn) {
    evidence.push({ field: 'identifiers', signal: record.identifiers.isbn, target: 'kind:book', weight: 0.85, reason: 'ISBN identifier present' });
    return { kind: 'book', evidence };
  }
  if (host) {
    if (host.includes('arxiv.org') || host.includes('pubmed.ncbi.nlm.nih.gov') || host.includes('scholar.google.')) {
      evidence.push({ field: 'url_host', signal: host, target: 'kind:academic_paper', weight: 0.8, reason: `Academic repository host (${host})` });
      return { kind: 'academic_paper', evidence };
    }
    if (host.startsWith('docs.') || host.includes('developer.mozilla.org') || host.includes('developer.android.com') || urlLower.includes('/docs/')) {
      evidence.push({ field: 'url_host', signal: host, target: 'kind:official_docs', weight: 0.78, reason: `Documentation host/path (${host})` });
      return { kind: 'official_docs', evidence };
    }
    if (host.includes('youtube.com') || host === 'youtu.be' || host.includes('vimeo.com')) {
      evidence.push({ field: 'url_host', signal: host, target: 'kind:video', weight: 0.85, reason: `Video platform host (${host})` });
      return { kind: 'video', evidence };
    }
    if (host.includes('github.com') || host.includes('gitlab.com')) {
      evidence.push({ field: 'url_host', signal: host, target: 'kind:tool', weight: 0.58, reason: `Code repository host (${host})` });
      return { kind: 'tool', evidence };
    }
    if (host.includes('spotify.com') || host.includes('podcasts.apple.com') || urlLower.includes('/podcast')) {
      evidence.push({ field: 'url_host', signal: host, target: 'kind:podcast', weight: 0.75, reason: `Podcast host/path (${host})` });
      return { kind: 'podcast', evidence };
    }
  }
  if (urlLower.endsWith('.pdf')) {
    evidence.push({ field: 'url_path', signal: '.pdf', target: 'kind:pdf', weight: 0.78, reason: 'PDF file extension in URL' });
    return { kind: 'pdf', evidence };
  }
  return { kind: null, evidence };
}

function detectExplicitDifficulty(text: string): { difficulty: ResourceDifficulty | null; evidence: ClassificationEvidence | null } {
  if (/\b(beginner|beginners|introductory|introduction to|for starters|fundamentals|foundational|101|crash course)\b/i.test(text)) {
    return {
      difficulty: 'foundations',
      evidence: { field: 'text', signal: 'explicit foundations signal', target: 'difficulty:foundations', weight: 0.65, reason: 'Explicit introductory/beginner phrasing' },
    };
  }
  if (/\b(intermediate|practitioner|applied guide|beyond the basics)\b/i.test(text)) {
    return {
      difficulty: 'intermediate',
      evidence: { field: 'text', signal: 'explicit intermediate signal', target: 'difficulty:intermediate', weight: 0.62, reason: 'Explicit intermediate phrasing' },
    };
  }
  if (/\b(advanced|graduate-level|deep dive|formal proof|rigorous treatment)\b/i.test(text)) {
    return {
      difficulty: 'advanced',
      evidence: { field: 'text', signal: 'explicit advanced signal', target: 'difficulty:advanced', weight: 0.65, reason: 'Explicit advanced phrasing' },
    };
  }
  return { difficulty: null, evidence: null };
}

function detectExplicitAudience(text: string): string | null {
  const match = text.match(/\bfor\s+(beginners|engineers|developers|founders|designers|students|parents|clinicians|managers|researchers|writers|teams)\b/i);
  return match ? match[0].toLowerCase() : null;
}

function matchUserEntities(
  recordText: string,
  state?: ClassificationStateInput | null
): { links: ResourceEntityLink[]; evidence: ClassificationEvidence[] } {
  if (!state) return { links: [], evidence: [] };
  const recordTokens = new Set(tokenizeSignificant(recordText));
  if (recordTokens.size === 0) return { links: [], evidence: [] };

  const candidates: Array<{ type: string; id: string; label: string }> = [];
  for (const g of state.roadmapGoals ?? []) {
    if (g.id && g.title) candidates.push({ type: 'roadmap_goal', id: g.id, label: g.title });
  }
  for (const g of state.connectedGoals ?? []) {
    if (g.id && g.title) candidates.push({ type: 'connected_goal', id: g.id, label: g.title });
  }
  for (const c of state.courses ?? []) {
    if (c.id && c.title) candidates.push({ type: 'course', id: c.id, label: c.title });
  }
  for (const e of state.explorationItems ?? []) {
    if (e.id && e.title) candidates.push({ type: 'exploration', id: e.id, label: e.title });
  }
  for (const n of state.nodes ?? []) {
    const label = n.n ?? n.name ?? '';
    if (n.id && label) candidates.push({ type: 'node', id: n.id, label });
  }
  for (const v of state.moneyPillar?.ventures ?? []) {
    if (v.id && v.name) candidates.push({ type: 'venture', id: v.id, label: v.name });
  }

  const links: ResourceEntityLink[] = [];
  const evidence: ClassificationEvidence[] = [];
  const lowerText = recordText.toLowerCase();

  for (const cand of candidates) {
    const normLabel = cand.label.trim().toLowerCase();
    const tokens = tokenizeSignificant(cand.label);
    const exactPhraseHit = normLabel.length >= 6 && lowerText.includes(normLabel);
    const sharedTokens = tokens.filter((t) => recordTokens.has(t));
    if (exactPhraseHit || sharedTokens.length >= 2) {
      links.push({ type: cand.type, id: cand.id, label: cand.label });
      evidence.push({
        field: 'user_entity',
        signal: exactPhraseHit ? cand.label : sharedTokens.slice(0, 3).join(', '),
        target: `${cand.type}:${cand.id}`,
        weight: exactPhraseHit ? 0.55 : 0.42,
        reason: exactPhraseHit
          ? `Exact match with existing ${cand.type.replace(/_/g, ' ')} "${cand.label}"`
          : `Shares ${sharedTokens.length} key terms with "${cand.label}"`,
      });
    }
    if (links.length >= 5) break;
  }
  return { links, evidence };
}

export function classifyCuratedResource(
  record: CuratedResourceRecord,
  state?: ClassificationStateInput | null,
  corrections: ClassificationCorrectionRecord[] = state?.curatedLibrary?.classificationCorrections ?? [],
  nowMs: number = Date.now()
): ResourceClassificationState {
  const canonicalKey = getCanonicalCorrectionKey(record);
  const urlLower = (record.canonicalUrl ?? record.sourceUrl ?? '').toLowerCase();
  const host = getHostFromUrl(record.canonicalUrl ?? record.sourceUrl);
  const titleLower = record.title.toLowerCase();
  const descLower = (record.description ?? '').toLowerCase();
  const tagsLower = record.tags.map((t) => t.toLowerCase()).join(' ');
  const pubLower = `${record.publisher ?? ''} ${record.author ?? ''}`.toLowerCase();
  const fullText = `${record.title} ${record.subtitle ?? ''} ${record.description ?? ''} ${tagsLower} ${pubLower}`;

  const matchingCorrections = corrections.filter(
    (c) => c.canonicalKey === canonicalKey || c.resourceId === record.id || (host && c.hostKey === host)
  );
  const rejectedDomains = new Set<string>();
  const acceptedBoostByDomain = new Map<string, { boost: number; reason: string }>();
  let confirmedKindHint: CuratedResourceKind | null = null;

  for (const corr of matchingCorrections) {
    const isExact = corr.canonicalKey === canonicalKey || corr.resourceId === record.id;
    for (const d of corr.rejectedDomainIds) {
      if (isExact) rejectedDomains.add(d);
    }
    for (const d of corr.acceptedDomainIds) {
      const prev = acceptedBoostByDomain.get(d)?.boost ?? 0;
      const next = isExact ? 0.45 : 0.14;
      if (next > prev) {
        acceptedBoostByDomain.set(d, {
          boost: next,
          reason: isExact ? 'Prior user confirmation for this resource' : `Prior user preference for host ${host}`,
        });
      }
    }
    if (isExact && corr.confirmedKind) confirmedKindHint = corr.confirmedKind;
  }

  const evidence: ClassificationEvidence[] = [];
  const kindDet = confirmedKindHint
    ? {
        kind: confirmedKindHint,
        evidence: [{ field: 'correction_history', signal: confirmedKindHint, target: `kind:${confirmedKindHint}`, weight: 0.9, reason: 'User previously confirmed kind' }],
      }
    : detectSuggestedKind(record, host, urlLower);
  evidence.push(...kindDet.evidence);

  // Score canonical Whole-Life Domains
  const wlScores = new Map<string, number>();
  for (const domain of WHOLE_LIFE_DOMAINS) {
    if (rejectedDomains.has(domain.id)) continue;
    const keywords = WL_DOMAIN_KEYWORDS[domain.id] ?? [];
    let score = 0;
    let hitCount = 0;
    for (const kw of keywords) {
      if (countKeywordHit(titleLower, kw)) {
        score += 0.36;
        hitCount++;
        evidence.push({ field: 'title', signal: kw, target: domain.id, weight: 0.36, reason: `Title matched "${kw}"` });
      } else if (countKeywordHit(tagsLower, kw)) {
        score += 0.34;
        hitCount++;
        evidence.push({ field: 'tags', signal: kw, target: domain.id, weight: 0.34, reason: `Tag matched "${kw}"` });
      } else if (countKeywordHit(urlLower, kw)) {
        score += 0.26;
        hitCount++;
        evidence.push({ field: 'url', signal: kw, target: domain.id, weight: 0.26, reason: `URL matched "${kw}"` });
      } else if (countKeywordHit(descLower, kw)) {
        score += 0.2;
        hitCount++;
        evidence.push({ field: 'description', signal: kw, target: domain.id, weight: 0.2, reason: `Description matched "${kw}"` });
      } else if (countKeywordHit(pubLower, kw)) {
        score += 0.14;
        hitCount++;
        evidence.push({ field: 'publisher', signal: kw, target: domain.id, weight: 0.14, reason: `Author/publisher matched "${kw}"` });
      }
      if (hitCount >= 3) break;
    }
    const corrBoost = acceptedBoostByDomain.get(domain.id);
    if (corrBoost) {
      score += corrBoost.boost;
      evidence.push({ field: 'correction_history', signal: domain.id, target: domain.id, weight: corrBoost.boost, reason: corrBoost.reason });
    }
    if (score > 0) wlScores.set(domain.id, Math.min(1, Number(score.toFixed(3))));
  }

  // Score canonical Personal Development Domains
  const pdScores = new Map<string, number>();
  for (const pd of CANONICAL_PD_DOMAINS) {
    if (rejectedDomains.has(pd.id)) continue;
    const keywords = PD_DOMAIN_KEYWORDS[pd.id] ?? [];
    let score = 0;
    for (const kw of keywords) {
      if (countKeywordHit(titleLower, kw) || countKeywordHit(tagsLower, kw)) {
        score += 0.34;
        evidence.push({ field: 'title_or_tags', signal: kw, target: pd.id, weight: 0.34, reason: `Matched PD domain term "${kw}"` });
      } else if (countKeywordHit(descLower, kw)) {
        score += 0.2;
      }
    }
    if (score > 0) pdScores.set(pd.id, Math.min(1, Number(score.toFixed(3))));
  }

  // Score canonical Money Tracks
  const moneyScores = new Map<string, number>();
  for (const trk of MONEY_TRACKS) {
    if (rejectedDomains.has(trk.id)) continue;
    const keywords = MONEY_TRACK_KEYWORDS[trk.id] ?? [];
    let score = 0;
    for (const kw of keywords) {
      if (countKeywordHit(titleLower, kw) || countKeywordHit(tagsLower, kw)) {
        score += 0.38;
        evidence.push({ field: 'title_or_tags', signal: kw, target: trk.id, weight: 0.38, reason: `Matched Money track term "${kw}"` });
      } else if (countKeywordHit(descLower, kw)) {
        score += 0.22;
      }
    }
    if (score > 0) moneyScores.set(trk.id, Math.min(1, Number(score.toFixed(3))));
  }

  const suggestedDomainIds = Array.from(wlScores.entries())
    .filter(([, s]) => s >= 0.3)
    .sort((a, b) => b[1] - a[1])
    .slice(0, 3)
    .map(([id]) => id);

  const suggestedPdDomainIds = Array.from(pdScores.entries())
    .filter(([, s]) => s >= 0.34)
    .sort((a, b) => b[1] - a[1])
    .slice(0, 2)
    .map(([id]) => id);

  const suggestedMoneyTrackIds = Array.from(moneyScores.entries())
    .filter(([, s]) => s >= 0.36)
    .sort((a, b) => b[1] - a[1])
    .slice(0, 2)
    .map(([id]) => id);

  const diffDet = detectExplicitDifficulty(fullText);
  if (diffDet.evidence) evidence.push(diffDet.evidence);
  const suggestedAudience = detectExplicitAudience(fullText);
  const entityMatch = matchUserEntities(fullText, state);
  evidence.push(...entityMatch.evidence);

  // Suggested reversible tags derived from real taxonomy short titles + matched keywords
  const suggestedTags = Array.from(
    new Set([
      ...suggestedDomainIds
        .map((id) => WHOLE_LIFE_DOMAINS.find((d) => d.id === id)?.shortTitle.toLowerCase())
        .filter((t): t is string => Boolean(t)),
      ...suggestedMoneyTrackIds
        .map((id) => MONEY_TRACKS.find((t) => t.id === id)?.domainTag.toLowerCase())
        .filter((t): t is string => Boolean(t)),
    ])
  ).slice(0, 6);

  const topWlScore = suggestedDomainIds.length > 0 ? wlScores.get(suggestedDomainIds[0]) ?? 0 : 0;
  const topPdScore = suggestedPdDomainIds.length > 0 ? pdScores.get(suggestedPdDomainIds[0]) ?? 0 : 0;
  const topMoneyScore = suggestedMoneyTrackIds.length > 0 ? moneyScores.get(suggestedMoneyTrackIds[0]) ?? 0 : 0;
  const hasStrongKindEvidence = kindDet.evidence.some((e) => e.weight >= 0.78);

  let confidence = Math.max(topWlScore, topPdScore, topMoneyScore);
  if (confidence === 0 && hasStrongKindEvidence) {
    // Strong format signal alone without domain stays medium so we don't force an arbitrary domain.
    confidence = 0.52;
  } else if (confidence > 0 && hasStrongKindEvidence && confidence < 0.92) {
    confidence = Math.min(1, Number((confidence + 0.08).toFixed(3)));
  }
  confidence = Math.max(0, Math.min(1, Number(confidence.toFixed(3))));
  const confidenceTier = computeConfidenceTier(confidence);
  const status =
    confidenceTier === 'high' && suggestedDomainIds.length > 0
      ? 'auto_applied'
      : confidenceTier === 'medium'
        ? 'needs_review'
        : 'unclassified';

  const topDomainTitle = suggestedDomainIds.length > 0
    ? WHOLE_LIFE_DOMAINS.find((d) => d.id === suggestedDomainIds[0])?.title ?? suggestedDomainIds[0]
    : null;
  const rationale = topDomainTitle
    ? `Suggested ${topDomainTitle}${suggestedDomainIds.length > 1 ? ` (+${suggestedDomainIds.length - 1} more)` : ''} at ${Math.round(confidence * 100)}% deterministic confidence based on ${evidence.length} signal(s).`
    : kindDet.kind
      ? `Detected format "${kindDet.kind.replace(/_/g, ' ')}" without strong domain signals; kept conservative.`
      : 'Insufficient explicit metadata signals for automatic categorization.';

  return {
    status,
    classifierVersion: CLASSIFIER_VERSION,
    origin: 'deterministic',
    suggestedKind: kindDet.kind,
    suggestedDomainIds,
    suggestedPdDomainIds,
    suggestedMoneyTrackIds,
    suggestedDifficulty: diffDet.difficulty,
    suggestedAudience,
    suggestedTags,
    suggestedEntityLinks: entityMatch.links,
    confidence,
    confidenceTier,
    evidence: evidence.slice(0, 20),
    rationale,
    evaluatedAtMs: nowMs,
  };
}

/**
 * Privacy-first AI classifier payload builder.
 * Excludes private userNotes and highlights unless explicitly opted in.
 */
export function buildMinimalClassificationPayload(
  record: CuratedResourceRecord,
  includeNotes: boolean = false
): MinimalClassificationPayload {
  const payload: MinimalClassificationPayload = {
    id: record.id,
    title: record.title,
    subtitle: record.subtitle ?? null,
    description: record.description ?? null,
    canonicalUrl: record.canonicalUrl ?? record.sourceUrl ?? null,
    author: record.author ?? null,
    publisher: record.publisher ?? null,
    kind: record.kind,
    tags: record.tags,
    identifiers: record.identifiers,
  };
  if (includeNotes) {
    payload.userNotes = record.userNotes;
    payload.highlights = record.highlights.map((h) => h.text);
  }
  return payload;
}

/**
 * Validates structured AI classifier JSON strictly against real canonical taxonomy IDs.
 * Falls back cleanly to the deterministic classification on malformed/empty JSON or invalid outputs.
 */
export function parseAndValidateAiClassificationResponse(
  rawJson: string,
  providerLabel: string,
  fallback: ResourceClassificationState,
  nowMs: number = Date.now()
): ResourceClassificationState {
  if (!rawJson || !rawJson.trim()) return fallback;
  let parsed: unknown;
  try {
    parsed = JSON.parse(rawJson);
  } catch {
    return fallback;
  }
  if (!parsed || typeof parsed !== 'object' || Array.isArray(parsed)) return fallback;
  const obj = parsed as Record<string, unknown>;

  const filterIds = (raw: unknown, allowSet: Set<string>): string[] => {
    if (!Array.isArray(raw)) return [];
    return Array.from(
      new Set(
        raw
          .filter((v): v is string => typeof v === 'string')
          .map((v) => v.trim())
          .filter((v) => allowSet.has(v))
      )
    );
  };

  const suggestedDomainIds = filterIds(obj.suggestedDomainIds, CANONICAL_WL_DOMAIN_IDS).slice(0, 3);
  const suggestedPdDomainIds = filterIds(obj.suggestedPdDomainIds, CANONICAL_PD_DOMAIN_IDS).slice(0, 2);
  const suggestedMoneyTrackIds = filterIds(obj.suggestedMoneyTrackIds, CANONICAL_MONEY_TRACK_IDS).slice(0, 2);
  const rawConf = typeof obj.confidence === 'number' && Number.isFinite(obj.confidence) ? obj.confidence : 0;
  const confidence = Math.max(0, Math.min(1, Number(rawConf.toFixed(3))));
  const suggestedKind =
    typeof obj.suggestedKind === 'string' && obj.suggestedKind.trim()
      ? normalizeResourceKind(obj.suggestedKind)
      : fallback.suggestedKind ?? null;

  if (suggestedDomainIds.length === 0 && suggestedPdDomainIds.length === 0 && suggestedMoneyTrackIds.length === 0) {
    return fallback;
  }

  const validDiffs = new Set<ResourceDifficulty>(['foundations', 'intermediate', 'advanced']);
  const suggestedDifficulty =
    typeof obj.suggestedDifficulty === 'string' && validDiffs.has(obj.suggestedDifficulty as ResourceDifficulty)
      ? (obj.suggestedDifficulty as ResourceDifficulty)
      : fallback.suggestedDifficulty ?? null;

  const suggestedTags = Array.isArray(obj.suggestedTags)
    ? Array.from(new Set(obj.suggestedTags.filter((t): t is string => typeof t === 'string').map((t) => t.trim().toLowerCase()).filter(Boolean))).slice(0, 8)
    : fallback.suggestedTags;

  const confidenceTier = computeConfidenceTier(confidence);
  const status =
    confidenceTier === 'high' && suggestedDomainIds.length > 0
      ? 'auto_applied'
      : confidenceTier === 'medium'
        ? 'needs_review'
        : 'unclassified';

  return {
    status,
    classifierVersion: CLASSIFIER_VERSION,
    origin: `ai:${providerLabel.trim() || 'provider'}`,
    suggestedKind,
    suggestedDomainIds,
    suggestedPdDomainIds,
    suggestedMoneyTrackIds,
    suggestedDifficulty,
    suggestedAudience: typeof obj.suggestedAudience === 'string' ? obj.suggestedAudience.trim().slice(0, 120) || null : fallback.suggestedAudience ?? null,
    suggestedTags,
    suggestedEntityLinks: fallback.suggestedEntityLinks,
    confidence,
    confidenceTier,
    evidence: [
      {
        field: 'ai_provider',
        signal: providerLabel,
        target: suggestedDomainIds[0] ?? suggestedMoneyTrackIds[0] ?? suggestedPdDomainIds[0] ?? 'none',
        weight: confidence,
        reason: typeof obj.rationale === 'string' && obj.rationale.trim() ? obj.rationale.trim().slice(0, 220) : 'Validated structured AI classification',
      },
    ],
    rationale: typeof obj.rationale === 'string' && obj.rationale.trim() ? obj.rationale.trim().slice(0, 400) : fallback.rationale,
    evaluatedAtMs: nowMs,
  };
}

function mergeDomainLinkEdges(existing: ResourceEntityLink[], domainIds: string[], pdIds: string[], trackIds: string[], entityLinks: ResourceEntityLink[]): ResourceEntityLink[] {
  const seen = new Set(existing.map((l) => `${l.type}:${l.id}`));
  const next = [...existing];
  const push = (type: string, id: string, label?: string) => {
    const key = `${type}:${id}`;
    if (!id || seen.has(key)) return;
    seen.add(key);
    next.push(label ? { type, id, label } : { type, id });
  };
  for (const id of domainIds) {
    const spec = WHOLE_LIFE_DOMAINS.find((d) => d.id === id);
    push('domain', id, spec?.shortTitle ?? id);
  }
  for (const id of pdIds) {
    const spec = CANONICAL_PD_DOMAINS.find((d) => d.id === id);
    push('pd_domain', id, spec?.title ?? id);
  }
  for (const id of trackIds) {
    const spec = MONEY_TRACKS.find((t) => t.id === id);
    push('money_track', id, spec?.title ?? id);
  }
  for (const l of entityLinks) {
    push(l.type, l.id, l.label);
  }
  return next;
}

/**
 * High confidence (>= 0.78): auto-applies ONLY reversible tags/domain/link edges.
 * Medium (0.45..0.7799): routes to review queue without forcing domainId.
 * Low (< 0.45): keeps unclassified.
 * Never auto-creates goals, tasks, assessments, or financial opportunities.
 */
export function applyAutoClassificationOnImport(
  record: CuratedResourceRecord,
  state?: ClassificationStateInput | null,
  corrections: ClassificationCorrectionRecord[] = state?.curatedLibrary?.classificationCorrections ?? [],
  nowMs: number = Date.now()
): CuratedResourceRecord {
  const cls = classifyCuratedResource(record, state, corrections, nowMs);
  if (cls.status === 'auto_applied' && cls.suggestedDomainIds.length > 0) {
    const mergedTags = Array.from(new Set([...record.tags, ...cls.suggestedTags]));
    const mergedLinks = mergeDomainLinkEdges(
      record.linkedEntities,
      cls.suggestedDomainIds,
      cls.suggestedPdDomainIds,
      cls.suggestedMoneyTrackIds,
      cls.suggestedEntityLinks
    );
    return {
      ...record,
      domainId: record.domainId ?? cls.suggestedDomainIds[0] ?? null,
      tags: mergedTags,
      linkedEntities: mergedLinks,
      difficulty: record.difficulty ?? cls.suggestedDifficulty ?? null,
      intendedAudience: record.intendedAudience ?? cls.suggestedAudience ?? null,
      classification: cls,
      updatedAtMs: nowMs,
    };
  }
  return {
    ...record,
    classification: cls,
  };
}

function upsertCorrection(
  corrections: ClassificationCorrectionRecord[] | undefined,
  entry: ClassificationCorrectionRecord
): ClassificationCorrectionRecord[] {
  const list = [...(corrections ?? [])];
  const idx = list.findIndex((c) => c.resourceId === entry.resourceId && c.canonicalKey === entry.canonicalKey);
  if (idx >= 0) {
    const prev = list[idx];
    list[idx] = {
      ...prev,
      ...entry,
      acceptedDomainIds: Array.from(new Set(entry.acceptedDomainIds)),
      rejectedDomainIds: Array.from(new Set([...prev.rejectedDomainIds.filter((d) => !entry.acceptedDomainIds.includes(d)), ...entry.rejectedDomainIds])),
      userTags: Array.from(new Set(entry.userTags)),
    };
  } else {
    list.push(entry);
  }
  return list.slice(-MAX_CORRECTION_HISTORY);
}

export function acceptClassificationSuggestion(
  library: CuratedLibraryState | null | undefined,
  resourceId: string,
  nowMs: number = Date.now()
): CuratedLibraryState {
  const base = library ?? createDefaultCuratedLibraryState();
  const target = base.resources.find((r) => r.id === resourceId);
  if (!target || !target.classification) return base;
  const cls = target.classification;
  const primaryDomain = target.domainId ?? cls.suggestedDomainIds[0] ?? null;
  const nextLinks = mergeDomainLinkEdges(
    target.linkedEntities,
    cls.suggestedDomainIds,
    cls.suggestedPdDomainIds,
    cls.suggestedMoneyTrackIds,
    cls.suggestedEntityLinks
  );
  const nextTags = Array.from(new Set([...target.tags, ...cls.suggestedTags]));
  const updatedRecord: CuratedResourceRecord = {
    ...target,
    domainId: primaryDomain,
    difficulty: target.difficulty ?? cls.suggestedDifficulty ?? null,
    intendedAudience: target.intendedAudience ?? cls.suggestedAudience ?? null,
    tags: nextTags,
    linkedEntities: nextLinks,
    classification: {
      ...cls,
      status: 'confirmed',
      origin: 'user',
      evaluatedAtMs: nowMs,
    },
    updatedAtMs: nowMs,
  };
  const nextCorrections = upsertCorrection(base.classificationCorrections, {
    resourceId: target.id,
    canonicalKey: getCanonicalCorrectionKey(target),
    hostKey: getHostFromUrl(target.canonicalUrl ?? target.sourceUrl),
    acceptedDomainIds: Array.from(new Set([...(primaryDomain ? [primaryDomain] : []), ...cls.suggestedDomainIds])),
    rejectedDomainIds: [],
    confirmedKind: updatedRecord.kind,
    userTags: nextTags,
    correctedAtMs: nowMs,
  });
  return {
    ...base,
    resources: base.resources.map((r) => (r.id === resourceId ? updatedRecord : r)),
    classificationCorrections: nextCorrections,
  };
}

export function rejectClassificationSuggestion(
  library: CuratedLibraryState | null | undefined,
  resourceId: string,
  rejectedDomainIds?: string[],
  nowMs: number = Date.now()
): CuratedLibraryState {
  const base = library ?? createDefaultCuratedLibraryState();
  const target = base.resources.find((r) => r.id === resourceId);
  if (!target) return base;
  const prevCls = target.classification;
  const domainsToReject =
    rejectedDomainIds && rejectedDomainIds.length > 0
      ? rejectedDomainIds
      : prevCls?.suggestedDomainIds ?? [];
  const wasAutoApplied = prevCls?.status === 'auto_applied';
  const nextDomainId =
    wasAutoApplied && target.domainId && domainsToReject.includes(target.domainId)
      ? null
      : target.domainId ?? null;
  const nextLinks = wasAutoApplied
    ? target.linkedEntities.filter((l) => !(l.type === 'domain' && domainsToReject.includes(l.id)))
    : target.linkedEntities;
  const updatedRecord: CuratedResourceRecord = {
    ...target,
    domainId: nextDomainId,
    linkedEntities: nextLinks,
    classification: prevCls
      ? {
          ...prevCls,
          status: 'rejected',
          origin: 'user',
          evaluatedAtMs: nowMs,
        }
      : {
          status: 'rejected',
          classifierVersion: CLASSIFIER_VERSION,
          origin: 'user',
          suggestedDomainIds: [],
          suggestedPdDomainIds: [],
          suggestedMoneyTrackIds: [],
          suggestedTags: [],
          suggestedEntityLinks: [],
          confidence: 0,
          confidenceTier: 'low',
          evidence: [],
          rationale: 'Rejected by user',
          evaluatedAtMs: nowMs,
        },
    updatedAtMs: nowMs,
  };
  const nextCorrections = upsertCorrection(base.classificationCorrections, {
    resourceId: target.id,
    canonicalKey: getCanonicalCorrectionKey(target),
    hostKey: getHostFromUrl(target.canonicalUrl ?? target.sourceUrl),
    acceptedDomainIds: [],
    rejectedDomainIds: domainsToReject,
    confirmedKind: null,
    userTags: target.tags,
    correctedAtMs: nowMs,
  });
  return {
    ...base,
    resources: base.resources.map((r) => (r.id === resourceId ? updatedRecord : r)),
    classificationCorrections: nextCorrections,
  };
}

export function confirmUserClassification(
  library: CuratedLibraryState | null | undefined,
  resourceId: string,
  confirmedDomainIds: string[],
  confirmedKind?: CuratedResourceKind | null,
  userTags?: string[],
  nowMs: number = Date.now()
): CuratedLibraryState {
  const base = library ?? createDefaultCuratedLibraryState();
  const target = base.resources.find((r) => r.id === resourceId);
  if (!target) return base;
  const validDomains = confirmedDomainIds.filter((d) => CANONICAL_WL_DOMAIN_IDS.has(d));
  const previousSuggested = target.classification?.suggestedDomainIds ?? [];
  const rejectedDomains = previousSuggested.filter((d) => !validDomains.includes(d));
  const nextKind = confirmedKind ? normalizeResourceKind(confirmedKind) : target.kind;
  const nextTags = userTags ? Array.from(new Set(userTags.map((t) => t.trim()).filter(Boolean))) : target.tags;
  const nonDomainLinks = target.linkedEntities.filter((l) => l.type !== 'domain');
  const nextLinks = mergeDomainLinkEdges(nonDomainLinks, validDomains, [], [], []);
  const updatedRecord: CuratedResourceRecord = {
    ...target,
    kind: nextKind,
    domainId: validDomains[0] ?? null,
    tags: nextTags,
    linkedEntities: nextLinks,
    classification: {
      status: 'confirmed',
      classifierVersion: CLASSIFIER_VERSION,
      origin: 'user',
      suggestedKind: nextKind,
      suggestedDomainIds: validDomains,
      suggestedPdDomainIds: target.classification?.suggestedPdDomainIds ?? [],
      suggestedMoneyTrackIds: target.classification?.suggestedMoneyTrackIds ?? [],
      suggestedDifficulty: target.difficulty ?? target.classification?.suggestedDifficulty ?? null,
      suggestedAudience: target.intendedAudience ?? target.classification?.suggestedAudience ?? null,
      suggestedTags: nextTags,
      suggestedEntityLinks: nextLinks,
      confidence: 1,
      confidenceTier: 'high',
      evidence: [
        {
          field: 'user_override',
          signal: validDomains.join(', ') || 'none',
          target: validDomains[0] ?? 'unassigned',
          weight: 1,
          reason: 'Confirmed explicitly by user',
        },
      ],
      rationale: validDomains.length > 0 ? 'Confirmed explicitly by user.' : 'User cleared domain assignment.',
      evaluatedAtMs: nowMs,
    },
    updatedAtMs: nowMs,
  };
  const nextCorrections = upsertCorrection(base.classificationCorrections, {
    resourceId: target.id,
    canonicalKey: getCanonicalCorrectionKey(target),
    hostKey: getHostFromUrl(target.canonicalUrl ?? target.sourceUrl),
    acceptedDomainIds: validDomains,
    rejectedDomainIds: rejectedDomains,
    confirmedKind: nextKind,
    userTags: nextTags,
    correctedAtMs: nowMs,
  });
  return {
    ...base,
    resources: base.resources.map((r) => (r.id === resourceId ? updatedRecord : r)),
    classificationCorrections: nextCorrections,
  };
}

export function unlinkEntityFromResource(
  library: CuratedLibraryState | null | undefined,
  resourceId: string,
  entityType: string,
  entityId: string,
  nowMs: number = Date.now()
): CuratedLibraryState {
  const base = library ?? createDefaultCuratedLibraryState();
  return {
    ...base,
    resources: base.resources.map((r) => {
      if (r.id !== resourceId) return r;
      const nextLinks = r.linkedEntities.filter((l) => !(l.type === entityType && l.id === entityId));
      const nextDomainId = entityType === 'domain' && r.domainId === entityId
        ? nextLinks.find((l) => l.type === 'domain')?.id ?? null
        : r.domainId ?? null;
      return { ...r, domainId: nextDomainId, linkedEntities: nextLinks, updatedAtMs: nowMs };
    }),
  };
}

export function markSourceAvailability(
  library: CuratedLibraryState | null | undefined,
  resourceId: string,
  verificationStatus: ResourceVerificationStatus,
  nowMs: number = Date.now()
): CuratedLibraryState {
  const base = library ?? createDefaultCuratedLibraryState();
  return {
    ...base,
    resources: base.resources.map((r) =>
      r.id === resourceId ? { ...r, verificationStatus, updatedAtMs: nowMs } : r
    ),
  };
}

/**
 * Re-runs deterministic classification ONLY on pending/unclassified resources.
 * Never alters confirmed or rejected resources or resources with an explicit user domain.
 */
export function reclassifyPendingResources(
  library: CuratedLibraryState | null | undefined,
  state?: ClassificationStateInput | null,
  nowMs: number = Date.now()
): CuratedLibraryState {
  const base = library ?? createDefaultCuratedLibraryState();
  const corrections = base.classificationCorrections ?? [];
  return {
    ...base,
    resources: base.resources.map((r) => {
      const st = r.classification?.status;
      if (r.archived || st === 'confirmed' || st === 'rejected') return r;
      if (r.domainId && st !== 'auto_applied') return r;
      return applyAutoClassificationOnImport(r, state, corrections, nowMs);
    }),
  };
}
