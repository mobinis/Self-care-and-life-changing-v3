import type { LearnedItem } from '../types';
import { addDays, todayStr } from './scienceAndSky';

export interface FeynmanPromptMode {
  id: string;
  label: string;
  shortLabel: string;
  isRecommended: boolean;
  hint: string;
  buildPrompt: (topic: string) => string;
}

export const FEYNMAN_PROMPT_MODES: FeynmanPromptMode[] = [
  {
    id: 'explain_simply',
    label: 'Explain to a 12-Year-Old',
    shortLabel: 'Explain Simply',
    isRecommended: true,
    hint: 'Strip jargon. If you rely on technical buzzwords, unpack them plainly.',
    buildPrompt: (t) => `Explain "${t}" using simple everyday words — no technical jargon.`,
  },
  {
    id: 'definition',
    label: 'Core Principle First',
    shortLabel: 'Core Idea',
    isRecommended: false,
    hint: 'State the irreducible essence of the concept in 2–3 tight sentences.',
    buildPrompt: (t) => `What is the core mechanism or essence of "${t}"?`,
  },
  {
    id: 'why',
    label: 'Why It Matters',
    shortLabel: 'Why',
    isRecommended: true,
    hint: 'Connect the concept to its first-principles reason and real-world stakes.',
    buildPrompt: (t) => `Why does "${t}" work or matter in real decisions?`,
  },
  {
    id: 'how',
    label: 'Step-by-Step Mechanism',
    shortLabel: 'Mechanism',
    isRecommended: false,
    hint: 'Walk through the sequence from trigger to outcome.',
    buildPrompt: (t) => `Walk through step-by-step how "${t}" works from start to finish.`,
  },
  {
    id: 'example',
    label: 'Concrete Real-World Example',
    shortLabel: 'Example',
    isRecommended: true,
    hint: 'Ground abstract theory in one specific, vivid scenario.',
    buildPrompt: (t) => `Give a concrete everyday example where "${t}" clearly applies.`,
  },
  {
    id: 'non_example',
    label: 'Non-Example / Contrast',
    shortLabel: 'Contrast',
    isRecommended: false,
    hint: 'What looks similar on the surface but is NOT this concept?',
    buildPrompt: (t) => `What looks similar to "${t}" but is actually a different or false version?`,
  },
  {
    id: 'compare',
    label: 'Compare With Alternative',
    shortLabel: 'Compare',
    isRecommended: false,
    hint: 'Contrast strengths and trade-offs with a competing idea.',
    buildPrompt: (t) => `How does "${t}" differ from its closest alternative, and when does each win?`,
  },
  {
    id: 'cause_effect',
    label: 'Cause → Effect Chain',
    shortLabel: 'Cause/Effect',
    isRecommended: false,
    hint: 'Trace what changes upstream when you pull this lever.',
    buildPrompt: (t) => `Trace the cause-and-effect chain behind "${t}".`,
  },
  {
    id: 'misconception',
    label: 'Spot Common Misconception',
    shortLabel: 'Myth Bust',
    isRecommended: true,
    hint: 'Identify the #1 misunderstanding beginners have here.',
    buildPrompt: (t) => `What common mistake or myth do people make about "${t}"?`,
  },
  {
    id: 'apply',
    label: 'Apply to Today',
    shortLabel: 'Apply Now',
    isRecommended: false,
    hint: 'Turn understanding into a single concrete habit or test this week.',
    buildPrompt: (t) => `How will you apply "${t}" in your own schedule or work this week?`,
  },
  {
    id: 'predict_change',
    label: 'What Breaks If Removed?',
    shortLabel: 'Edge Case',
    isRecommended: false,
    hint: 'Test causal understanding by altering a boundary condition.',
    buildPrompt: (t) => `If a key constraint around "${t}" changes sharply, what breaks first?`,
  },
  {
    id: 'correct_error',
    label: 'Debug a Weak Version',
    shortLabel: 'Debug',
    isRecommended: false,
    hint: 'Spot where an oversimplified explanation fails.',
    buildPrompt: (t) => `Where do textbook summaries of "${t}" usually leave out critical nuance?`,
  },
  {
    id: 'evidence',
    label: 'Evidence & Proof',
    shortLabel: 'Evidence',
    isRecommended: false,
    hint: 'Summarize what observable evidence supports the idea.',
    buildPrompt: (t) => `What real evidence or feedback proves "${t}" works?`,
  },
  {
    id: 'teach_back',
    label: 'Teach-Back Simulation',
    shortLabel: 'Teach Back',
    isRecommended: true,
    hint: 'Write as if coaching a sharp colleague who asked you to explain it over coffee.',
    buildPrompt: (t) => `Coach a teammate on "${t}" in under 4 clear sentences.`,
  },
  {
    id: 'one_minute',
    label: '60-Second Elevator Pitch',
    shortLabel: '60s Summary',
    isRecommended: false,
    hint: 'High signal, minimum words.',
    buildPrompt: (t) => `Summarize "${t}" clearly in under 50 words.`,
  },
  {
    id: 'free_recall',
    label: 'Blank Page Free Recall',
    shortLabel: 'Free Recall',
    isRecommended: false,
    hint: 'Dump everything you remember before peeking.',
    buildPrompt: (t) => `Write everything you know about "${t}" from memory without hints.`,
  },
  {
    id: 'short_answer',
    label: 'Precision Check',
    shortLabel: 'Short Check',
    isRecommended: false,
    hint: 'Name the two decisive details.',
    buildPrompt: (t) => `What are the 2 essential facts or steps inside "${t}"?`,
  },
  {
    id: 'transfer',
    label: 'Cross-Domain Transfer',
    shortLabel: 'Transfer',
    isRecommended: false,
    hint: 'Connect this idea to a completely different life pillar.',
    buildPrompt: (t) => `How does the logic of "${t}" transfer into another domain (health, craft, relationships)?`,
  },
];

export interface ConfidenceCalibrationResult {
  miscalibrated: boolean;
  label: string;
  guidance: string;
  intervalDays: number;
}

/**
 * Koriat metacognitive calibration check:
 * Compares pre-reveal confidence (1..5) against post-reveal honesty difficulty ('hard'|'fuzzy'|'good'|'easy').
 */
export function evaluateFeynmanCalibration(
  confidence1to5: number,
  difficulty: 'hard' | 'fuzzy' | 'good' | 'easy',
  explanationText: string
): ConfidenceCalibrationResult {
  const words = explanationText.trim().split(/\s+/).filter(Boolean).length;
  const intervalMap: Record<'hard' | 'fuzzy' | 'good' | 'easy', number> = {
    hard: 1,
    fuzzy: 2,
    good: 5,
    easy: 12,
  };
  const intervalDays = intervalMap[difficulty];

  // Illusion of competence: rated >= 4 confidence before reveal, yet rated 'hard' or 'fuzzy' after checking
  if (confidence1to5 >= 4 && (difficulty === 'hard' || difficulty === 'fuzzy')) {
    return {
      miscalibrated: true,
      label: 'Confidence Gap Caught',
      guidance:
        'You felt confident beforehand, yet gaps appeared on reveal — the most valuable catch in recall practice. Name the exact missing piece below so it locks in.',
      intervalDays,
    };
  }
  if (confidence1to5 <= 2 && (difficulty === 'good' || difficulty === 'easy')) {
    return {
      miscalibrated: false,
      label: 'Stronger Than Expected',
      guidance: 'You remembered cleanly despite low initial confidence — trust this retrieved trace.',
      intervalDays,
    };
  }
  if (words < 8 && difficulty !== 'hard') {
    return {
      miscalibrated: true,
      label: 'Brief Trace — Deepen Example',
      guidance: 'Try adding one concrete real-world example next time to strengthen retrieval pathways.',
      intervalDays: Math.min(intervalDays, 3),
    };
  }
  return {
    miscalibrated: false,
    label: 'Well-Calibrated Recall',
    guidance: `Next active retrieval scheduled in ${intervalDays} day${intervalDays === 1 ? '' : 's'}.`,
    intervalDays,
  };
}

export function applySm2Review(
  item: LearnedItem,
  quality0to5: number,
  today = todayStr()
): LearnedItem {
  const safeQuality = Number.isFinite(quality0to5) ? Math.round(quality0to5) : 0;
  const q = Math.max(0, Math.min(5, safeQuality));
  const baseEf =
    Number.isFinite(item.easeFactor) && item.easeFactor > 0
      ? Math.max(1.3, Math.min(5.0, item.easeFactor))
      : 2.5;
  const rawEf = baseEf + (0.1 - (5 - q) * (0.08 + (5 - q) * 0.02));
  const nextEf = Number.isFinite(rawEf) ? Math.max(1.3, Math.min(5.0, rawEf)) : 2.5;
  let reps = Number.isFinite(item.repetitions) ? Math.max(0, Math.floor(item.repetitions)) : 0;
  let interval = Number.isFinite(item.intervalDays)
    ? Math.max(1, Math.min(3650, Math.floor(item.intervalDays)))
    : 1;
  if (q < 3) {
    reps = 0;
    interval = 1;
  } else {
    if (reps === 0) interval = 1;
    else if (reps === 1) interval = 6;
    else {
      const scaled = interval * nextEf;
      interval = Number.isFinite(scaled) ? Math.max(1, Math.min(3650, Math.round(scaled))) : 3650;
    }
    reps += 1;
  }
  const safeToday = /^\d{4}-\d{2}-\d{2}$/.test(today) ? today : todayStr();
  return {
    ...item,
    easeFactor: Math.round(nextEf * 100) / 100,
    repetitions: reps,
    intervalDays: interval,
    nextReviewDate: addDays(safeToday, interval),
  };
}

// === BECK CBT 8 COGNITIVE DISTORTION ANALYZER & AFFECT LABELING ===

export const LIEBERMAN_AFFECT_EMOTIONS = [
  'Calm',
  'Focused',
  'Grateful',
  'Hopeful',
  'Restless',
  'Anxious',
  'Frustrated',
  'Drained',
  'Overwhelmed',
  'Pressured',
] as const;

export interface CognitiveDistortionMatch {
  id: string;
  name: string;
  matchedPhrase: string;
  socraticReframe: string;
}

const CBT_PATTERNS: Array<{
  id: string;
  name: string;
  regex: RegExp;
  reframe: string;
}> = [
  {
    id: 'all_or_nothing',
    name: 'All-or-Nothing Thinking',
    regex: /\b(always|never|completely|totally ruined|total failure|every single time|100%)\b/i,
    reframe: 'What partial progress or gray area actually exists today alongside this setback?',
  },
  {
    id: 'catastrophizing',
    name: 'Catastrophizing',
    regex: /\b(disaster|ruined everything|worst case|can'?t recover|hopeless|doomed|terrible)\b/i,
    reframe: 'If a friend faced this exact day, what realistic outcome is most likely by next week?',
  },
  {
    id: 'should_statements',
    name: 'Rigid "Should" Rules',
    regex: /\b(should have|must always|ought to have|supposed to be perfect)\b/i,
    reframe: 'Replacing "I should" with "Next time I choose to..." shifts guilt into an adjustable design lever.',
  },
  {
    id: 'labeling',
    name: 'Self-Labeling',
    regex: /\b(i am lazy|i'?m useless|i'?m broken|i'?m a failure|i'?m pathetic|i suck)\b/i,
    reframe: 'One rough day describes energy or friction in a system — not your character.',
  },
  {
    id: 'mind_reading',
    name: 'Mind Reading',
    regex: /\b(they think|everyone thinks|they probably hate|judging me|disappointed in me)\b/i,
    reframe: 'What direct observable facts do you have versus assumptions about another person’s thoughts?',
  },
  {
    id: 'fortune_telling',
    name: 'Negative Fortune Telling',
    regex: /\b(will never work|won'?t ever change|going to fail|no point trying)\b/i,
    reframe: 'What smallest 10-minute test could gather fresh evidence before deciding how next week unfolds?',
  },
  {
    id: 'emotional_reasoning',
    name: 'Emotional Reasoning',
    regex: /\b(feel like a loser|feels impossible|since i feel|because i feel overwhelmed)\b/i,
    reframe: 'Feeling drained is a real physiological signal to scale down scope — not proof the goal is impossible.',
  },
  {
    id: 'discounting_positives',
    name: 'Discounting Positives',
    regex: /\b(doesn'?t count|only because|barely did|just got lucky|wasn'?t enough)\b/i,
    reframe: 'Small minimums still keep neural pathways warm and count toward steady compounding.',
  },
];

export function detectCognitiveDistortions(text: string): CognitiveDistortionMatch[] {
  if (!text || text.trim().length < 8) return [];
  const matches: CognitiveDistortionMatch[] = [];
  for (const pat of CBT_PATTERNS) {
    const m = text.match(pat.regex);
    if (m) {
      matches.push({
        id: pat.id,
        name: pat.name,
        matchedPhrase: m[0],
        socraticReframe: pat.reframe,
      });
    }
  }
  return matches.slice(0, 3);
}
