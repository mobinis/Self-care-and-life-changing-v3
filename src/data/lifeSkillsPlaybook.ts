export type PlaybookCategoryId =
  | 'communication'
  | 'focus'
  | 'money_admin'
  | 'energy_sleep'
  | 'home_errands'
  | 'emotional'
  | 'learning'
  | 'relationships';

export interface PlaybookCategoryMeta {
  id: PlaybookCategoryId;
  label: string;
  shortLabel: string;
  categoryKey: 'deep-work' | 'health' | 'learning' | 'relationships' | 'rest' | 'systems';
}

export interface LifeSkillScript {
  label: string;
  text: string;
}

export interface LifeSkillPlaybook {
  id: string;
  title: string;
  category: PlaybookCategoryId;
  durationMinutes: number;
  pillarId: 'work' | 'body' | 'learn' | 'mind' | 'rest' | 'people';
  blockCategory: 'deep-work' | 'health' | 'learning' | 'relationships' | 'rest' | 'systems';
  whenToUse: string;
  steps: string[];
  scripts: LifeSkillScript[];
  recallPrompt: string;
  recallAnswer: string;
}

export interface PersistedMatrixItem {
  id: string;
  text: string;
  quadrant: 'do' | 'schedule' | 'batch' | 'drop';
}

export interface PersistedDecisionDraft {
  decTitle: string;
  optA: string;
  optB: string;
  scoresA: Record<string, number>;
  scoresB: Record<string, number>;
}

export const PLAYBOOK_CATEGORIES: PlaybookCategoryMeta[] = [
  { id: 'communication', label: 'Communication & Boundaries', shortLabel: 'Boundaries', categoryKey: 'relationships' },
  { id: 'focus', label: 'Focus & Deep Work', shortLabel: 'Focus', categoryKey: 'deep-work' },
  { id: 'money_admin', label: 'Money & Admin Calm', shortLabel: 'Money & Admin', categoryKey: 'systems' },
  { id: 'energy_sleep', label: 'Sleep & Energy Reset', shortLabel: 'Sleep & Energy', categoryKey: 'health' },
  { id: 'home_errands', label: 'Home & Errands', shortLabel: 'Home', categoryKey: 'systems' },
  { id: 'emotional', label: 'Emotional Regulation', shortLabel: 'Calm Mind', categoryKey: 'rest' },
  { id: 'learning', label: 'Learning & Memory', shortLabel: 'Learning', categoryKey: 'learning' },
  { id: 'relationships', label: 'Social Warmth & Care', shortLabel: 'Relationships', categoryKey: 'relationships' },
];

export const LIFE_SKILL_PLAYBOOKS: LifeSkillPlaybook[] = [
  {
    id: 'pb-say-no-warmly',
    title: 'Decline a Request Warmly',
    category: 'communication',
    durationMinutes: 5,
    pillarId: 'people',
    blockCategory: 'relationships',
    whenToUse: 'When your calendar or energy is full and saying yes would quietly build resentment.',
    steps: [
      'Acknowledge the person or request sincerely in one short sentence.',
      'State your boundary plainly without inventing excuses or over-explaining.',
      'Offer a lighter alternative only if you genuinely want to.',
    ],
    scripts: [
      {
        label: 'Clean & kind no',
        text: "Thank you for thinking of me for this. My plate is full this week, so I won't be able to take it on.",
      },
      {
        label: 'Later alternative',
        text: "I can't join on Thursday, though I'd love to catch up for 20 minutes next Tuesday afternoon if that works.",
      },
    ],
    recallPrompt: 'What weakens a clear boundary most often?',
    recallAnswer: 'Over-explaining or inventing fragile excuses invites negotiation; brief warmth plus a plain no protects trust.',
  },
  {
    id: 'pb-hard-conversation',
    title: 'Start a Tricky Conversation',
    category: 'communication',
    durationMinutes: 15,
    pillarId: 'people',
    blockCategory: 'relationships',
    whenToUse: 'When something small has been bugging you for days and needs gentle honesty.',
    steps: [
      'Ask for a calm 10-minute moment rather than dropping it mid-rush.',
      'Describe one observable fact without blaming ("When X happened...").',
      'Name what you felt or needed and end with one concrete next step.',
    ],
    scripts: [
      {
        label: 'Low-friction opener',
        text: "Hey, do you have ten quiet minutes? I care about how we work together and want to clear up one small thing early.",
      },
      {
        label: 'Observation + need',
        text: "When plans change last minute, I feel a bit scrambled. Could we send a quick heads-up by noon when possible?",
      },
    ],
    recallPrompt: 'What are the 3 parts of a calm repair statement?',
    recallAnswer: '1) Neutral observation, 2) Honesty about your feeling/impact, 3) One specific, doable request.',
  },
  {
    id: 'pb-unblock-procrastination',
    title: 'Break Through Starting Friction',
    category: 'focus',
    durationMinutes: 15,
    pillarId: 'work',
    blockCategory: 'deep-work',
    whenToUse: 'When a task keeps sliding forward because it feels vague or too big.',
    steps: [
      'Write the ugliest possible first physical action (e.g., "open doc, type 3 bullets").',
      'Silence phone in another room and close unrelated tabs.',
      'Set a 12-minute permission-to-stop timer — you only have to begin.',
    ],
    scripts: [
      {
        label: 'Self-talk reset',
        text: 'I am not finishing the whole project right now. I am only writing one rough paragraph for 12 minutes.',
      },
    ],
    recallPrompt: 'Why does a 12-minute timer reduce procrastination?',
    recallAnswer: 'It shrinks perceived threat and lowers activation energy; once motion begins, focus usually carries itself.',
  },
  {
    id: 'pb-shutdown-ritual',
    title: 'End-of-Day Work Shutdown',
    category: 'focus',
    durationMinutes: 10,
    pillarId: 'work',
    blockCategory: 'systems',
    whenToUse: 'At the close of work so open loops stop humming through your evening.',
    steps: [
      'Check tomorrow’s calendar for hard appointments and energy peaks.',
      'Write tomorrow’s single first morning task on one line.',
      'Close tabs, tidy desk surface for 60 seconds, and say a physical closing cue.',
    ],
    scripts: [
      {
        label: 'Closing note',
        text: 'First brick tomorrow: [one 20-minute task]. Everything else is safely parked.',
      },
    ],
    recallPrompt: 'What is the main job of a work shutdown ritual?',
    recallAnswer: 'It offloads unfinished tasks to a trusted place so your brain stops rehearsing them during rest (closing the Zeigarnik loop).',
  },
  {
    id: 'pb-weekly-money-calm',
    title: '15-Minute Sunday Money Check',
    category: 'money_admin',
    durationMinutes: 15,
    pillarId: 'mind',
    blockCategory: 'systems',
    whenToUse: 'Once a week with tea or coffee so finances stay boring and calm.',
    steps: [
      'Check checking balance and any bills due in the next 14 days.',
      'Scan recent transactions for one forgotten subscription or impulse leak.',
      'Move a small planned amount to savings or buffer before spending week starts.',
    ],
    scripts: [
      {
        label: 'Subscription cancel note',
        text: 'Hi, I would like to cancel my subscription effective at the end of the current billing period. Please confirm by email.',
      },
    ],
    recallPrompt: 'Why review money weekly for 15 minutes instead of once a month?',
    recallAnswer: 'Short weekly reviews catch leaks early and replace avoidance anxiety with quiet familiarity.',
  },
  {
    id: 'pb-admin-batch',
    title: 'Clear Dreaded Admin Paperwork',
    category: 'money_admin',
    durationMinutes: 25,
    pillarId: 'mind',
    blockCategory: 'systems',
    whenToUse: 'When emails, forms, appointments, or receipts pile up quietly.',
    steps: [
      'Put on instrumental music and gather the 3 oldest micro-errands.',
      'Handle the quickest 2-minute reply first to earn momentum.',
      'Stop cleanly at 25 minutes and schedule anything waiting on a reply.',
    ],
    scripts: [
      {
        label: 'Polite follow-up',
        text: 'Hi [Name], bubbling this back up gently whenever you have a moment. No rush — happy to adjust the timing if needed.',
      },
    ],
    recallPrompt: 'What makes admin errands feel heavier than they are?',
    recallAnswer: 'Task switching and vague first steps; batching them in a single 25-minute container protects deep work.',
  },
  {
    id: 'pb-midday-energy-dip',
    title: 'Recover From the Afternoon Dip',
    category: 'energy_sleep',
    durationMinutes: 15,
    pillarId: 'body',
    blockCategory: 'health',
    whenToUse: 'Between 13:30 and 16:00 when focus blurs and scrolling starts calling.',
    steps: [
      'Drink a tall glass of cool water before reaching for extra caffeine.',
      'Step outside or near bright natural daylight for 5–10 minutes.',
      'Switch to low-friction tasks or take a 10-minute eyes-closed rest.',
    ],
    scripts: [
      {
        label: 'NSDR cue',
        text: 'I will rest my eyes for 10 quiet minutes with a timer instead of forcing another foggy hour of output.',
      },
    ],
    recallPrompt: 'Why avoid caffeine late in the afternoon dip?',
    recallAnswer: 'Caffeine’s long half-life delays deep sleep onset hours later, compounding tomorrow’s dip.',
  },
  {
    id: 'pb-evening-wind-down',
    title: 'Gentle 30-Minute Sleep Runway',
    category: 'energy_sleep',
    durationMinutes: 30,
    pillarId: 'rest',
    blockCategory: 'rest',
    whenToUse: 'About 45 minutes before target sleep to cue calm parasympathetic tone.',
    steps: [
      'Dim overhead lights and switch to warm lamps or lower screen brightness.',
      'Plug your phone outside arm’s reach and park stray thoughts on paper.',
      'Do 10 slow exhales longer than inhales, then read a calm physical page.',
    ],
    scripts: [
      {
        label: 'Night parking note',
        text: 'Tonight is for repair. I can revisit [thought] at 09:00 tomorrow with a rested mind.',
      },
    ],
    recallPrompt: 'Which breath pattern cues relaxation fastest before sleep?',
    recallAnswer: 'Extending the exhale longer than the inhale (such as 4s in, 6–8s out) slows heart rate gently.',
  },
  {
    id: 'pb-10-min-room-reset',
    title: '10-Minute Room & Surface Reset',
    category: 'home_errands',
    durationMinutes: 10,
    pillarId: 'body',
    blockCategory: 'systems',
    whenToUse: 'When visual clutter quietly raises tension before work or rest.',
    steps: [
      'Clear trash and cups to kitchen first — instant contrast.',
      'Gather laundry or misplaced objects into one basket without perfecting closets.',
      'Wipe one primary surface (desk or counter) and open a window briefly.',
    ],
    scripts: [
      {
        label: 'Tidy rule',
        text: 'Progress over perfection: reset the space for how I want to feel tonight in 10 minutes flat.',
      },
    ],
    recallPrompt: 'Why clear surfaces in a single room pass before sorting drawers?',
    recallAnswer: 'Open horizontal surfaces reduce visual load immediately, creating calm momentum without getting stuck organizing.',
  },
  {
    id: 'pb-errand-packing',
    title: 'Friction-Free Errand & Prep Loop',
    category: 'home_errands',
    durationMinutes: 20,
    pillarId: 'body',
    blockCategory: 'systems',
    whenToUse: 'Before groceries, appointments, or leaving the house for a busy day.',
    steps: [
      'Group stops by neighborhood rather than priority order.',
      'Pack keys, water, charger, and one snack at the door the night before.',
      'Add one 10-minute return buffer so you never re-enter rushed.',
    ],
    scripts: [
      {
        label: 'Quick door checklist',
        text: 'Keys · Water · List · Charger · Buffer back home.',
      },
    ],
    recallPrompt: 'What is the easiest way to cut errand stress in half?',
    recallAnswer: 'Stage the essentials at the door the night before and add a short decompression buffer on return.',
  },
  {
    id: 'pb-overwhelm-triage',
    title: 'Calm an Overwhelmed Moment',
    category: 'emotional',
    durationMinutes: 5,
    pillarId: 'mind',
    blockCategory: 'rest',
    whenToUse: 'When chest feels tight, thoughts race, or everything feels urgent at once.',
    steps: [
      'Name 3 physical objects you see and feel both feet on the floor.',
      'Take 3 physiological sighs (double inhale through nose, long sigh out).',
      'Ask: "What actually breaks if it waits until tomorrow?" — then park the rest.',
    ],
    scripts: [
      {
        label: 'Grounding anchor',
        text: 'Not everything loud is urgent. I can handle the next single honest step and set the rest down for an hour.',
      },
    ],
    recallPrompt: 'Why does naming a feeling reduce its intensity?',
    recallAnswer: 'Affect labeling shifts activity toward reflective prefrontal circuits and lowers limbic alarm reactivity.',
  },
  {
    id: 'pb-self-compassion-after-slip',
    title: 'Reset Kindly After a Bad Day',
    category: 'emotional',
    durationMinutes: 5,
    pillarId: 'mind',
    blockCategory: 'rest',
    whenToUse: 'After missing habits, breaking a boundary, or losing an afternoon.',
    steps: [
      'Pause harsh self-criticism — guilt spirals cost tomorrow too.',
      'Note one practical friction factor ("I was tired and phone was next to bed").',
      'Choose one tiny 2-minute comeback stone so the chain restarts immediately.',
    ],
    scripts: [
      {
        label: 'Kind comeback script',
        text: 'Yesterday was noisy, not permanent. My only job today is one small steady step.',
      },
    ],
    recallPrompt: 'Why does "never miss twice" beat perfectionism?',
    recallAnswer: 'A single slip is noise; self-kindness plus one small restart prevents turning a detour into a dropped habit.',
  },
  {
    id: 'pb-feynman-study-loop',
    title: 'Learn Anything in 20 Minutes',
    category: 'learning',
    durationMinutes: 20,
    pillarId: 'learn',
    blockCategory: 'learning',
    whenToUse: 'When reading feels passive and ideas slip away by the next morning.',
    steps: [
      'Read or watch one small chunk without highlighting everything.',
      'Close the source and explain the idea in 3 plain sentences as if to a friend.',
      'Check what got blurry, re-read just that part, and turn it into one recall card.',
    ],
    scripts: [
      {
        label: 'Teach-back opener',
        text: 'In plain words, the core idea is ___, it matters because ___, and the part I still confuse is ___.',
      },
    ],
    recallPrompt: 'What reveals true understanding faster than re-reading?',
    recallAnswer: 'Closed-book plain-language recall immediately exposes fuzzy gaps so study stays targeted.',
  },
  {
    id: 'pb-meaningful-reading',
    title: 'Turn Reading Into Lived Notes',
    category: 'learning',
    durationMinutes: 15,
    pillarId: 'learn',
    blockCategory: 'learning',
    whenToUse: 'After finishing a book chapter, essay, or useful video.',
    steps: [
      'Pick only ONE idea worth testing in real life this week.',
      'Write a short IF-THEN cue ("If I notice X, I will try Y").',
      'Save one question-answer card to Feynman Recall so it stays fresh.',
    ],
    scripts: [
      {
        label: 'Applied note template',
        text: 'Idea: ___\nWhere it shows up in my week: ___\nTiny test this week: ___',
      },
    ],
    recallPrompt: 'How many actionable takeaways per chapter actually stick?',
    recallAnswer: 'One tested idea practiced inside a real-life situation outperforms twenty highlighted quotes.',
  },
  {
    id: 'pb-warm-checkin',
    title: 'Reconnect With Someone You Miss',
    category: 'relationships',
    durationMinutes: 5,
    pillarId: 'people',
    blockCategory: 'relationships',
    whenToUse: 'When it has been weeks since checking in on a friend or family member.',
    steps: [
      'Skip apologizing profusely for being busy — warmth matters more than guilt.',
      'Share one tiny honest memory or detail that reminded you of them.',
      'Leave zero pressure to write a long reply.',
    ],
    scripts: [
      {
        label: 'Low-pressure check-in',
        text: 'Hey! Just saw something that made me think of you and smiled. Hope your week has been gentle — no rush to reply.',
      },
      {
        label: 'Small invite',
        text: "Would love to hear how life's been treating you lately. Free for a quick walk or voice note sometime this week?",
      },
    ],
    recallPrompt: 'What keeps friendships warm across busy seasons?',
    recallAnswer: 'Short, no-pressure sparks of genuine attention sent consistently beat waiting for a perfect long catch-up.',
  },
  {
    id: 'pb-active-listening',
    title: 'Be a Calming Listener',
    category: 'relationships',
    durationMinutes: 10,
    pillarId: 'people',
    blockCategory: 'relationships',
    whenToUse: 'When someone you care about is stressed or venting.',
    steps: [
      'Put phone face down and hold back quick advice for the first 3 minutes.',
      'Reflect back the feeling briefly ("That sounds genuinely exhausting").',
      'Ask before fixing: "Do you want to vent, brainstorm, or just hang out?"',
    ],
    scripts: [
      {
        label: 'Support check question',
        text: 'That sounds like a lot to carry. Right now, would it feel better to vent it out or brainstorm options together?',
      },
    ],
    recallPrompt: 'What single question prevents unwanted advice?',
    recallAnswer: 'Asking "Do you want comfort/listening or problem-solving right now?" respects what they actually need.',
  },
];

const FORBIDDEN_KEYS = new Set(['__proto__', 'constructor', 'prototype']);
const VALID_QUADRANTS = new Set<PersistedMatrixItem['quadrant']>(['do', 'schedule', 'batch', 'drop']);

export const DEFAULT_MATRIX_ITEMS: PersistedMatrixItem[] = [
  { id: 'mx-1', text: 'Finish today’s single highest-leverage deliverable', quadrant: 'do' },
  { id: 'mx-2', text: 'Block 45m for strategic weekly planning', quadrant: 'schedule' },
  { id: 'mx-3', text: 'Batch quick messages after lunch dip', quadrant: 'batch' },
];

export const DEFAULT_DECISION_DRAFT: PersistedDecisionDraft = {
  decTitle: '',
  optA: 'Option A',
  optB: 'Option B',
  scoresA: { energy: 4, growth: 4, values: 4, reversible: 3 },
  scoresB: { energy: 3, growth: 3, values: 4, reversible: 5 },
};

function sanitizeString(value: unknown, fallback: string, maxLen: number): string {
  if (typeof value !== 'string') return fallback;
  const cleaned = value.replace(/[\u0000-\u001F\u007F]/g, '').trim();
  return cleaned.slice(0, maxLen);
}

export function sanitizeMatrixItems(raw: unknown): PersistedMatrixItem[] {
  if (!Array.isArray(raw)) return DEFAULT_MATRIX_ITEMS;
  const seen = new Set<string>();
  const out: PersistedMatrixItem[] = [];
  for (const entry of raw) {
    if (!entry || typeof entry !== 'object') continue;
    const obj = entry as Record<string, unknown>;
    const id = sanitizeString(obj.id, '', 64);
    const text = sanitizeString(obj.text, '', 240);
    const q = obj.quadrant;
    if (!id || !text || FORBIDDEN_KEYS.has(id) || seen.has(id)) continue;
    if (typeof q !== 'string' || !VALID_QUADRANTS.has(q as PersistedMatrixItem['quadrant'])) continue;
    seen.add(id);
    out.push({ id, text, quadrant: q as PersistedMatrixItem['quadrant'] });
    if (out.length >= 60) break;
  }
  return out;
}

export function sanitizePlaybookChecks(raw: unknown): Record<string, boolean> {
  if (!raw || typeof raw !== 'object' || Array.isArray(raw)) return {};
  const out: Record<string, boolean> = Object.create(null);
  const src = raw as Record<string, unknown>;
  let count = 0;
  for (const key of Object.keys(src)) {
    if (FORBIDDEN_KEYS.has(key)) continue;
    if (key.length > 96 || !/^[a-zA-Z0-9_:-]+$/.test(key)) continue;
    if (src[key] === true) {
      out[key] = true;
      count++;
      if (count >= 400) break;
    }
  }
  return { ...out };
}

function sanitizeScoreMap(raw: unknown, fallback: Record<string, number>): Record<string, number> {
  const keys = ['energy', 'growth', 'values', 'reversible'];
  const out: Record<string, number> = { ...fallback };
  if (!raw || typeof raw !== 'object' || Array.isArray(raw)) return out;
  const src = raw as Record<string, unknown>;
  for (const k of keys) {
    const val = Number(src[k]);
    if (Number.isFinite(val)) {
      out[k] = Math.max(1, Math.min(5, Math.round(val)));
    }
  }
  return out;
}

export function sanitizeDecisionDraft(raw: unknown): PersistedDecisionDraft {
  if (!raw || typeof raw !== 'object' || Array.isArray(raw)) {
    return DEFAULT_DECISION_DRAFT;
  }
  const obj = raw as Record<string, unknown>;
  return {
    decTitle: sanitizeString(obj.decTitle, '', 160),
    optA: sanitizeString(obj.optA, 'Option A', 60) || 'Option A',
    optB: sanitizeString(obj.optB, 'Option B', 60) || 'Option B',
    scoresA: sanitizeScoreMap(obj.scoresA, DEFAULT_DECISION_DRAFT.scoresA),
    scoresB: sanitizeScoreMap(obj.scoresB, DEFAULT_DECISION_DRAFT.scoresB),
  };
}
