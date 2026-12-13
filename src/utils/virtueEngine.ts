import type { VirtueRecord } from '../types';
import { DateUtils } from './dateUtils';

export type VirtueIconKey =
  | 'utensils'
  | 'volume_x'
  | 'layout_grid'
  | 'target'
  | 'coins'
  | 'hammer'
  | 'shield_check'
  | 'scale'
  | 'gauge'
  | 'sparkles'
  | 'waves'
  | 'heart_handshake'
  | 'compass';

export interface FranklinVirtueSpec {
  key: string;
  order: number;
  name: string;
  motto: string;
  iconKey: VirtueIconKey;
  goldenMean: string;
  psychologicalMechanism: string;
  implementationCue: string;
}

export interface WeeklyFocusVirtue {
  virtue: FranklinVirtueSpec;
  cycleWeek: number; // 1..13
  quarterCycle: number; // 1..4 per 52-week year
}

export interface VirtueWeeklyRow {
  virtue: FranklinVirtueSpec;
  isFocusVirtue: boolean;
  dayMarks: boolean[]; // 7 booleans aligned to datesMonToSun
  daysUpheld: number;
  slips: number;
  adherencePct: number;
}

export interface FranklinWeeklyMatrix {
  weekDates: string[]; // 7 YYYY-MM-DD dates (Mon..Sun or trailing 7)
  focusVirtue: WeeklyFocusVirtue;
  rows: VirtueWeeklyRow[];
  totalMarks: number;
  possibleMarks: number;
  adherencePct: number;
  strongestVirtueKey: string | null;
  growthEdgeVirtueKey: string | null;
}

export const FRANKLIN_VIRTUES: FranklinVirtueSpec[] = [
  {
    key: 'temperance',
    order: 1,
    name: 'Temperance',
    motto: 'Eat not to dullness; drink not to elevation.',
    iconKey: 'utensils',
    goldenMean: 'Indulgence ↔ Embodied Moderation ↔ Ascetic Deprivation',
    psychologicalMechanism:
      'Preserves prefrontal executive clarity and interoceptive satiety awareness by preventing post-consumption sluggishness.',
    implementationCue:
      'If I reach 80% fullness at a meal or pour a late-day drink, then I pause 5 minutes with water first.',
  },
  {
    key: 'silence',
    order: 2,
    name: 'Silence',
    motto: 'Speak not but what may benefit others or yourself; avoid trifling conversation.',
    iconKey: 'volume_x',
    goldenMean: 'Compulsive chatter ↔ Deliberate Speech ↔ Cold withdrawal',
    psychologicalMechanism:
      'Reduces verbal impulsivity and reactive gossip through a brief affect-to-speech latency buffer (active listening).',
    implementationCue:
      'If I feel urged to interrupt or vent idly, then I take one slow exhale and ask one clarifying question instead.',
  },
  {
    key: 'order',
    order: 3,
    name: 'Order',
    motto: 'Let all your things have their places; let each part of your business have its time.',
    iconKey: 'layout_grid',
    goldenMean: 'Chaotic sprawl ↔ Structured Flow ↔ Rigid perfectionism',
    psychologicalMechanism:
      'Lowers extraneous cognitive load and decision fatigue by pairing spatial reset cues with dedicated time blocks.',
    implementationCue:
      'If I finish a focused block, then I return tools to their home spot in 60 seconds before switching context.',
  },
  {
    key: 'resolution',
    order: 4,
    name: 'Resolution',
    motto: 'Resolve to perform what you ought; perform without fail what you resolve.',
    iconKey: 'target',
    goldenMean: 'Vacillation ↔ Steadfast Follow-Through ↔ Blind obstinacy',
    psychologicalMechanism:
      'Bridges the intention-behavior gap (Gollwitzer) by closing open loops and honoring commitments sized for real capacity.',
    implementationCue:
      'If friction rises on a scheduled commitment, then I execute at least its 2-minute minimum without renegotiating.',
  },
  {
    key: 'frugality',
    order: 5,
    name: 'Frugality',
    motto: 'Make no expense but to do good to others or yourself; i.e., waste nothing.',
    iconKey: 'coins',
    goldenMean: 'Wasteful impulse ↔ Intentional Stewardship ↔ Joyless hoarding',
    psychologicalMechanism:
      'Counters hedonic adaptation and temporal discounting by auditing whether time, attention, or money serves core values.',
    implementationCue:
      'If an unplanned purchase or distraction tempts me, then I log it and wait 24 hours before acting.',
  },
  {
    key: 'industry',
    order: 6,
    name: 'Industry',
    motto: 'Lose no time; be always employed in something useful; cut off all unnecessary actions.',
    iconKey: 'hammer',
    goldenMean: 'Drifting apathy ↔ Absorbed Craft ↔ Exhausted overwork',
    psychologicalMechanism:
      'Supports self-efficacious flow (Csikszentmihalyi) through purposeful engagement and elimination of low-value busywork.',
    implementationCue:
      'If I enter a drift window between tasks, then I open my next priority stone or intentionally rest.',
  },
  {
    key: 'sincerity',
    order: 7,
    name: 'Sincerity',
    motto: 'Use no hurtful deceit; think innocently and justly, and, if you speak, speak accordingly.',
    iconKey: 'shield_check',
    goldenMean: 'People-pleasing spin ↔ Candor with Care ↔ Blunt cruelty',
    psychologicalMechanism:
      'Eliminates cognitive dissonance and defensive impression management by aligning private intent with spoken truth.',
    implementationCue:
      'If I catch myself softening truth out of fear, then I state the honest observation calmly and kindly.',
  },
  {
    key: 'justice',
    order: 8,
    name: 'Justice',
    motto: 'Wrong none by doing injuries, or omitting the benefits that are your duty.',
    iconKey: 'scale',
    goldenMean: 'Self-serving bias ↔ Fair Reciprocity ↔ Martyrdom',
    psychologicalMechanism:
      'Activates perspective-taking and prosocial responsibility, guarding against neglect of obligations owed to others.',
    implementationCue:
      'If a choice affects someone else today, then I verify both what I owe and whether I kept my word.',
  },
  {
    key: 'moderation',
    order: 9,
    name: 'Moderation',
    motto: 'Avoid extremes; forbear resenting injuries so much as you think they deserve.',
    iconKey: 'gauge',
    goldenMean: 'Volatile swings ↔ Emotional Equanimity ↔ Flat suppression',
    psychologicalMechanism:
      'Strengthens Stoic cognitive reappraisal and vagal recovery instead of ruminating or escalating proportional retaliation.',
    implementationCue:
      'If frustration spikes above 6/10, then I delay responding until heart rate and tone settle to baseline.',
  },
  {
    key: 'cleanliness',
    order: 10,
    name: 'Cleanliness',
    motto: 'Tolerate no uncleanliness in body, clothes, or habitation.',
    iconKey: 'sparkles',
    goldenMean: 'Neglect ↔ Clear Sanctuary ↔ Compulsive sanitizing',
    psychologicalMechanism:
      'Clean visual surroundings reduce amygdala background stress and anchor self-respect through embodied hygiene.',
    implementationCue:
      'If I wake up or conclude work, then I clear surfaces, hydrate, and reset my immediate space.',
  },
  {
    key: 'tranquility',
    order: 11,
    name: 'Tranquility',
    motto: 'Be not disturbed at trifles, or at accidents common or unavoidable.',
    iconKey: 'waves',
    goldenMean: 'Catastrophizing ↔ Non-Reactive Calm ↔ Passive indifference',
    psychologicalMechanism:
      'Applies Marcus Aurelius & Epictetus dichotomy of control alongside ACT cognitive defusion for minor disruptions.',
    implementationCue:
      'If an unavoidable delay occurs, then I label it "common accident" and ask what helpful step remains in my control.',
  },
  {
    key: 'chastity',
    order: 12,
    name: 'Chastity',
    motto: 'Honor bodily integrity, focused vitality, and self-restraint over impulse.',
    iconKey: 'heart_handshake',
    goldenMean: 'Compulsive craving ↔ Directed Vitality ↔ Repressive shame',
    psychologicalMechanism:
      'Channels dopaminergic drive toward deeply valued intimacy, health, and creative vitality via urge-surfing.',
    implementationCue:
      'If a compulsive craving rises, then I surf the 90-second somatic wave without judging or feeding the loop.',
  },
  {
    key: 'humility',
    order: 13,
    name: 'Humility',
    motto: 'Imitate Socrates; keep the ego quiet and stay fiercely teachable.',
    iconKey: 'compass',
    goldenMean: 'Grandiose defensiveness ↔ Intellectual Humility ↔ Self-erasure',
    psychologicalMechanism:
      'Replaces ego-protection with growth mindset (Dweck), welcoming error correction and curiosity over status defense.',
    implementationCue:
      'If someone challenges my view or I make an error, then I ask "What might I be missing?" before defending.',
  },
];

export function findFranklinVirtue(key: string): FranklinVirtueSpec {
  return FRANKLIN_VIRTUES.find(v => v.key === key) || FRANKLIN_VIRTUES[0];
}

function parseDateParts(dateStr: string): Date {
  const m = /^(\d{4})-(\d{2})-(\d{2})$/.exec(dateStr || '');
  if (m) {
    return new Date(Date.UTC(Number(m[1]), Number(m[2]) - 1, Number(m[3])));
  }
  const now = new Date();
  return new Date(Date.UTC(now.getUTCFullYear(), now.getUTCMonth(), now.getUTCDate()));
}

/**
 * Computes Benjamin Franklin's authentic 13-week cyclical focus virtue.
 * Deterministic for any YYYY-MM-DD across a 52-week year (4 complete cycles/year).
 */
export function getWeeklyFocusVirtue(dateStr: string, weekOffset = 0): WeeklyFocusVirtue {
  const d = parseDateParts(dateStr);
  const yearStart = Date.UTC(d.getUTCFullYear(), 0, 1);
  const diffDays = Math.max(0, Math.floor((d.getTime() - yearStart) / 86_400_000));
  const rawWeekIdx = Math.floor(diffDays / 7) + weekOffset;
  const wrapped = ((rawWeekIdx % 13) + 13) % 13;
  const quarterCycle = Math.min(4, Math.floor((diffDays / 7) / 13) + 1);
  return {
    virtue: FRANKLIN_VIRTUES[wrapped],
    cycleWeek: wrapped + 1,
    quarterCycle,
  };
}

/**
 * Returns the 7 trailing dates ending at `todayStr` in chronological order (oldest -> today).
 */
export function buildTrailingWeekDates(todayStr: string): string[] {
  const dates: string[] = [];
  for (let offset = -6; offset <= 0; offset++) {
    dates.push(DateUtils.addDays(todayStr, offset));
  }
  return dates;
}

export function buildFranklinWeeklyMatrix(
  records: VirtueRecord[] | undefined,
  todayStr: string
): FranklinWeeklyMatrix {
  const weekDates = buildTrailingWeekDates(todayStr);
  const focusVirtue = getWeeklyFocusVirtue(todayStr);
  const recordByDate = new Map<string, VirtueRecord>();
  for (const r of records || []) {
    if (r?.date) recordByDate.set(r.date, r);
  }

  let totalMarks = 0;
  const rows: VirtueWeeklyRow[] = FRANKLIN_VIRTUES.map(virtue => {
    const dayMarks = weekDates.map(d => Boolean(recordByDate.get(d)?.virtues?.[virtue.key]));
    const daysUpheld = dayMarks.filter(Boolean).length;
    totalMarks += daysUpheld;
    return {
      virtue,
      isFocusVirtue: virtue.key === focusVirtue.virtue.key,
      dayMarks,
      daysUpheld,
      slips: 7 - daysUpheld,
      adherencePct: Math.round((daysUpheld / 7) * 100),
    };
  });

  const possibleMarks = FRANKLIN_VIRTUES.length * 7;
  const adherencePct = Math.round((totalMarks / possibleMarks) * 100);

  const sortedByStrength = [...rows].sort((a, b) => {
    if (b.daysUpheld !== a.daysUpheld) return b.daysUpheld - a.daysUpheld;
    return a.virtue.order - b.virtue.order;
  });

  const strongest = sortedByStrength[0] && sortedByStrength[0].daysUpheld > 0
    ? sortedByStrength[0].virtue.key
    : null;

  const sortedByGrowthEdge = [...rows].sort((a, b) => {
    if (a.daysUpheld !== b.daysUpheld) return a.daysUpheld - b.daysUpheld;
    if (a.isFocusVirtue !== b.isFocusVirtue) return a.isFocusVirtue ? -1 : 1;
    return a.virtue.order - b.virtue.order;
  });
  const growthEdge = sortedByGrowthEdge[0]?.virtue.key || focusVirtue.virtue.key;

  return {
    weekDates,
    focusVirtue,
    rows,
    totalMarks,
    possibleMarks,
    adherencePct,
    strongestVirtueKey: strongest,
    growthEdgeVirtueKey: growthEdge,
  };
}

export function toggleVirtueInRecords(
  records: VirtueRecord[] | undefined,
  todayStr: string,
  virtueKey: string,
  nowMs: number = Date.now()
): { nextRecords: VirtueRecord[]; newlyUpheld: boolean } {
  const existingList = Array.isArray(records) ? records : [];
  const existing = existingList.find(r => r.date === todayStr);
  const currentMap = existing?.virtues || {};
  const nextVal = !currentMap[virtueKey];
  const nextRecord: VirtueRecord = {
    date: todayStr,
    virtues: {
      ...currentMap,
      [virtueKey]: nextVal,
    },
    eveningReflection: existing?.eveningReflection || '',
    timestamp: nowMs,
  };
  const nextRecords = existing
    ? existingList.map(r => (r.date === todayStr ? nextRecord : r))
    : [...existingList, nextRecord];
  return { nextRecords, newlyUpheld: nextVal };
}

export function saveVirtueReflectionInRecords(
  records: VirtueRecord[] | undefined,
  todayStr: string,
  eveningReflection: string,
  nowMs: number = Date.now()
): VirtueRecord[] {
  const trimmed = eveningReflection.trim();
  const existingList = Array.isArray(records) ? records : [];
  const existing = existingList.find(r => r.date === todayStr);
  const nextRecord: VirtueRecord = {
    date: todayStr,
    virtues: existing?.virtues || {},
    eveningReflection: trimmed,
    timestamp: nowMs,
  };
  return existing
    ? existingList.map(r => (r.date === todayStr ? nextRecord : r))
    : [...existingList, nextRecord];
}
