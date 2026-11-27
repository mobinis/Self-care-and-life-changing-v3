export interface AffectLabelOption {
  id: string;
  label: string;
  regulationNote: string;
}

export interface CognitiveDistortionPattern {
  id: string;
  name: string;
  regex: RegExp;
  explanation: string;
  socraticQuestion: string;
  reframeTemplate: string;
}

export interface ThoughtPatternMatch {
  id: string;
  name: string;
  matchedPhrase: string;
  explanation: string;
  socraticQuestion: string;
  suggestedReframeSnippet: string;
}

/**
 * Lieberman et al. (2007, Psychological Science): Affect Labeling
 * Putting feelings into precise words dampens amygdala reactivity and activates
 * right ventrolateral prefrontal regulation within seconds.
 */
export const AFFECT_LABELS: AffectLabelOption[] = [
  { id: 'overwhelmed', label: 'Overwhelmed', regulationNote: 'Too many inputs competing for working memory right now.' },
  { id: 'anxious', label: 'Anxious', regulationNote: 'Threat-prediction system scanning for uncertainty.' },
  { id: 'frustrated', label: 'Frustrated', regulationNote: 'Goal progress hit unexpected friction or delay.' },
  { id: 'discouraged', label: 'Discouraged', regulationNote: 'Energy feels low after a gap between effort and outcome.' },
  { id: 'restless', label: 'Restless', regulationNote: 'Nervous system seeking stimulation or movement.' },
  { id: 'uncertain', label: 'Uncertain', regulationNote: 'Next step is ambiguous; shrinking scope can help.' },
  { id: 'steady', label: 'Steady', regulationNote: 'Grounded attention with manageable arousal.' },
  { id: 'relieved', label: 'Relieved', regulationNote: 'Tension eased after releasing pressure or finishing a step.' }
];

/**
 * Beck (1976) & Burns (1980) 8 Cognitive Distortion Pattern Classifiers.
 * Runs 100% locally offline in the browser for private journal awareness.
 */
export const COGNITIVE_DISTORTION_PATTERNS: CognitiveDistortionPattern[] = [
  {
    id: 'all-or-nothing',
    name: 'All-or-Nothing Thinking',
    regex: /\b(completely ruined|total failure|totally ruined|always fail|never works|ruined everything|either perfect or|all or nothing|zero progress)\b/i,
    explanation: 'Treats partial progress or a single rough day as total failure.',
    socraticQuestion: 'What part of today still held up cleanly, even at 30% capacity?',
    reframeTemplate: 'Reframe: One imperfect session does not erase prior momentum; partial effort still counts.'
  },
  {
    id: 'catastrophizing',
    name: 'Catastrophizing',
    regex: /\b(disaster|catastrophe|end of the world|everything will collapse|never recover|worst case|unfixable|irreversible)\b/i,
    explanation: 'Magnifies a setback into an irreversible disaster.',
    socraticQuestion: 'What is the most realistic, ordinary outcome 7 days from today?',
    reframeTemplate: 'Reframe: This feels heavy right now, and most setbacks are temporary and solvable one step at a time.'
  },
  {
    id: 'overgeneralization',
    name: 'Overgeneralization',
    regex: /\b(always happens|every single time|never get it right|nothing ever goes|i always mess up|never change)\b/i,
    explanation: 'Turns one isolated event into a permanent rule about yourself.',
    socraticQuestion: 'Can you recall one specific time this week or month when this did not happen?',
    reframeTemplate: 'Reframe: This happened in one context today — it is a data point, not a permanent pattern.'
  },
  {
    id: 'should-statements',
    name: 'Should / Must Rigidity',
    regex: /\b(i should have|i must be|i ought to|should never feel|must always|have to be perfect)\b/i,
    explanation: 'Rigid demands generate shame instead of practical next adjustments.',
    socraticQuestion: 'What would sound like a helpful preference rather than a harsh command?',
    reframeTemplate: 'Reframe: Instead of rigid "shoulds", what small realistic adjustment fits my current energy?'
  },
  {
    id: 'mind-reading-fortune',
    name: 'Mind Reading / Fortune Telling',
    regex: /\b(everyone thinks|they probably hate|people think i am|going to fail anyway|bound to fail|know it will go badly)\b/i,
    explanation: 'Assumes what others judge or predicts negative outcomes without direct evidence.',
    socraticQuestion: 'What observable facts support this guess vs. what remains unverified?',
    reframeTemplate: 'Reframe: I cannot verify others’ thoughts or future outcomes yet; I will test one grounded next step.'
  },
  {
    id: 'mental-filtering',
    name: 'Mental Filtering',
    regex: /\b(only notice what went wrong|doesn'?t count|only the mistake|can'?t see anything good|ignoring the rest)\b/i,
    explanation: 'Zooms exclusively onto a single flaw while filtering out completed wins.',
    socraticQuestion: 'If a friend had your exact day, what positive effort would you point out to them?',
    reframeTemplate: 'Reframe: One friction point sits alongside real effort I already put in today.'
  },
  {
    id: 'emotional-reasoning',
    name: 'Emotional Reasoning',
    regex: /\b(feel like a failure|feel useless therefore|because i feel anxious|feel behind so i am|since i feel exhausted)\b/i,
    explanation: 'Mistakes temporary mood signals (tiredness/anxiety) for objective facts.',
    socraticQuestion: 'My nervous system feels strained — what objective facts remain true separately from that feeling?',
    reframeTemplate: 'Reframe: Feeling drained or discouraged is an energy signal to recover, not proof about my capability.'
  },
  {
    id: 'personalization',
    name: 'Personalization / Self-Blame',
    regex: /\b(all my fault|blame myself entirely|i ruined it for everyone|my fault alone)\b/i,
    explanation: 'Takes 100% personal blame for outcomes influenced by external constraints or low energy.',
    socraticQuestion: 'Which external factors or constraints were also present outside my direct control?',
    reframeTemplate: 'Reframe: I own my next constructive step without carrying blame for every external variable.'
  }
];

/**
 * Analyzes private journal text locally against 8 CBT distortion patterns.
 * Returns matched patterns in appearance order with Socratic prompts & balanced reframes.
 */
export function analyzeJournalThoughtPatterns(text: string): ThoughtPatternMatch[] {
  const clean = (text || '').trim();
  if (!clean || clean.length < 6) return [];

  const matches: ThoughtPatternMatch[] = [];
  for (const pattern of COGNITIVE_DISTORTION_PATTERNS) {
    const m = clean.match(pattern.regex);
    if (m) {
      matches.push({
        id: pattern.id,
        name: pattern.name,
        matchedPhrase: m[0],
        explanation: pattern.explanation,
        socraticQuestion: pattern.socraticQuestion,
        suggestedReframeSnippet: pattern.reframeTemplate
      });
    }
  }
  return matches;
}

/**
 * Formats a concise Affect Labeling line (Lieberman et al. 2007) cleanly into a journal draft.
 */
export function appendAffectLabelPrefix(currentText: string, option: AffectLabelOption): string {
  const prefix = `Affect label: ${option.label} — `;
  const trimmed = currentText.trimStart();
  if (trimmed.startsWith('Affect label:')) {
    return trimmed.replace(/^Affect label:\s*[^—\n]+—\s*/, prefix);
  }
  return trimmed ? `${prefix}${trimmed}` : prefix;
}
