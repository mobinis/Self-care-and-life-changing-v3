/**
 * BloomQuest — Interconnected Relationship Engine
 * 
 * Provides pure-logic services for:
 * 1. Factory initialization of the 14 Canonical Transformation Domains
 * 2. Entity link validation & relationship consistency
 * 3. Safe lifecycle operations (non-destructive detach on archive/deletion)
 * 4. Canonical progress event generation (idempotent, single-emission)
 * 5. Bidirectional adapters between legacy TimeBlockTask and ConnectedTimeBlock
 * 
 * Authority: BloomQuest Canonical Specification Sections 3, 4, 5
 * Milestone 2 — Task BQ-005
 */

import type {
  TransformationDomain,
  TransformationDomainKey,
  ConnectedGoal,
  ConnectedTask,
  ConnectedTimeBlock,
  TransformationCycle,
  ProgressEventRecord,
  LinkedEntityType,
  TaskChecklistItem,
  TimeBlockOutcome,
  TaskPillar,
} from '../types/relationships';
import type { TimeBlockTask } from '../types';

// ==========================================
// 1. 14 CANONICAL TRANSFORMATION DOMAINS FACTORY
// ==========================================

export interface DomainSeedConfig {
  key: TransformationDomainKey;
  name: string;
  icon: string;
  color: string;
  accentHex: string;
  vision: string;
  desiredOutcome: string;
  whyItMatters: string;
  defaultMetricLabel?: string;
}

export const CANONICAL_DOMAIN_SEEDS: DomainSeedConfig[] = [
  {
    key: 'appearance_grooming',
    name: 'Appearance & Grooming',
    icon: '✨',
    color: 'from-amber-500/20 to-orange-500/20 text-amber-300 border-amber-500/30',
    accentHex: '#f59e0b',
    vision: 'Cultivate intentional personal presentation, hygiene, hair, skincare routines, and timeless style.',
    desiredOutcome: 'Look and feel consistently put-together with effortless, disciplined daily grooming habits.',
    whyItMatters: 'Self-respect begins with how we treat and present our physical vessel.',
    defaultMetricLabel: 'Grooming Routine Consistency',
  },
  {
    key: 'fitness_movement',
    name: 'Fitness & Movement',
    icon: '💪',
    color: 'from-emerald-500/20 to-teal-500/20 text-emerald-300 border-emerald-500/30',
    accentHex: '#10b981',
    vision: 'Build functional strength, athletic mobility, cardiovascular endurance, and injury-resilient joint health.',
    desiredOutcome: 'Execute calisthenics progressions, daily movement quotas, and consistent physical recovery.',
    whyItMatters: 'Physical capability expands mental clarity, longevity, and everyday energy.',
    defaultMetricLabel: 'Weekly Workout Sessions',
  },
  {
    key: 'posture_body_language',
    name: 'Posture & Body Language',
    icon: '🧍',
    color: 'from-cyan-500/20 to-blue-500/20 text-cyan-300 border-cyan-500/30',
    accentHex: '#06b6d4',
    vision: 'Develop open, upright spinal alignment, relaxed shoulders, ergonomic awareness, and confident non-verbal presence.',
    desiredOutcome: 'Eliminate forward-head posture and present natural calm and poise across any environment.',
    whyItMatters: 'Body language shapes internal neurochemistry and external interpersonal trust.',
    defaultMetricLabel: 'Hourly Posture Resets',
  },
  {
    key: 'nutrition_hydration',
    name: 'Nutrition & Hydration',
    icon: '🥗',
    color: 'from-green-500/20 to-emerald-500/20 text-green-300 border-green-500/30',
    accentHex: '#22c55e',
    vision: 'Fuel the body with nutrient-dense whole foods, optimal hydration, and mindful eating habits.',
    desiredOutcome: 'Maintain stable glycemic energy throughout the day with zero mid-afternoon brain fog.',
    whyItMatters: 'Nutrition directly powers cellular recovery, cognitive speed, and emotional stability.',
    defaultMetricLabel: 'Daily Water Intake (L)',
  },
  {
    key: 'sleep_recovery',
    name: 'Sleep & Recovery',
    icon: '🌙',
    color: 'from-indigo-500/20 to-purple-500/20 text-indigo-300 border-indigo-500/30',
    accentHex: '#6366f1',
    vision: 'Master circadian alignment, wind-down rituals, deep restorative sleep, and intentional active rest.',
    desiredOutcome: 'Wake up naturally refreshed without grogginess or dependence on excessive stimulants.',
    whyItMatters: 'Sleep is the master physiological reset for memory consolidation and cellular repair.',
    defaultMetricLabel: 'Sleep Window Consistency',
  },
  {
    key: 'communication',
    name: 'Communication & Expression',
    icon: '🎙️',
    color: 'from-sky-500/20 to-indigo-500/20 text-sky-300 border-sky-500/30',
    accentHex: '#0284c7',
    vision: 'Articulate ideas with brevity, vocal warmth, empathetic active listening, and persuasive clarity.',
    desiredOutcome: 'Speak with confidence in meetings, communicate boundaries clearly, and master storytelling.',
    whyItMatters: 'The quality of your life is determined by the clarity of your communication.',
    defaultMetricLabel: 'Active Listening Reps',
  },
  {
    key: 'social_confidence',
    name: 'Social Confidence & Relationships',
    icon: '🤝',
    color: 'from-rose-500/20 to-pink-500/20 text-rose-300 border-rose-500/30',
    accentHex: '#f43f5e',
    vision: 'Nurture deep authentic friendships, assert compassionate boundaries, and eliminate social avoidance.',
    desiredOutcome: 'Initiate conversations comfortably and invest regularly in high-trust relationships.',
    whyItMatters: 'Strong interpersonal relationships are the single greatest predictor of human fulfillment.',
    defaultMetricLabel: 'Weekly Social Check-Ins',
  },
  {
    key: 'emotional_wellbeing',
    name: 'Emotional Wellbeing & Mental Health',
    icon: '🧠',
    color: 'from-teal-500/20 to-cyan-500/20 text-teal-300 border-teal-500/30',
    accentHex: '#14b8a6',
    vision: 'Cultivate stoic emotional resilience, cognitive restructuring (CBT), urge surfing, and self-compassion.',
    desiredOutcome: 'Observe difficult emotional waves without impulsive reactions or destructive numbing behaviors.',
    whyItMatters: 'Mastering the mind allows one to choose constructive responses amidst any adversity.',
    defaultMetricLabel: 'Daily Reflection Completion',
  },
  {
    key: 'knowledge_learning',
    name: 'Knowledge & Deep Learning',
    icon: '📚',
    color: 'from-violet-500/20 to-purple-500/20 text-violet-300 border-violet-500/30',
    accentHex: '#8b5cf6',
    vision: 'Pursue lifelong active learning, spaced repetition recall (SM-2), deep reading, and mental models.',
    desiredOutcome: 'Read books with high retention and explain complex ideas through the Feynman technique.',
    whyItMatters: 'Compounded knowledge is the ultimate leverage in an evolving world.',
    defaultMetricLabel: 'Pages Read / Flashcard Reps',
  },
  {
    key: 'career_earning',
    name: 'Career & Earning Capability',
    icon: '💼',
    color: 'from-blue-500/20 to-cyan-500/20 text-blue-300 border-blue-500/30',
    accentHex: '#3b82f6',
    vision: 'Build rare and valuable transferable skills, public portfolio assets, professional leverage, and career autonomy.',
    desiredOutcome: 'Advance deliberately towards career milestones and high-value professional contributions.',
    whyItMatters: 'Vocational mastery provides autonomy, economic security, and meaningful impact.',
    defaultMetricLabel: 'Deep Work Sprint Hours',
  },
  {
    key: 'financial_capability',
    name: 'Financial Capability & Literacy',
    icon: '🪙',
    color: 'from-emerald-500/20 to-green-500/20 text-emerald-300 border-emerald-500/30',
    accentHex: '#059669',
    vision: 'Practice mindful budgeting, savings buffers, debt freedom, subscription mindfulness, and financial security.',
    desiredOutcome: 'Maintain 6-month emergency cushion and eliminate impulsive, unaligned expenditures.',
    whyItMatters: 'Financial clarity eliminates chronic survival anxiety and buys life freedom.',
    defaultMetricLabel: 'Weekly Budget Review Done',
  },
  {
    key: 'lifestyle_environment',
    name: 'Lifestyle & Physical Environment',
    icon: '🌿',
    color: 'from-lime-500/20 to-emerald-500/20 text-lime-300 border-lime-500/30',
    accentHex: '#84cc16',
    vision: 'Curate a decluttered, tranquil living and working space that supports deep focus and restorative calm.',
    desiredOutcome: 'Keep personal spaces orderly with minimal friction between intention and action.',
    whyItMatters: 'Our external physical environment reflects and shapes our internal mental headspace.',
    defaultMetricLabel: 'Daily Workspace Reset',
  },
  {
    key: 'digital_presence',
    name: 'Digital Presence & Wellbeing',
    icon: '📱',
    color: 'from-fuchsia-500/20 to-pink-500/20 text-fuchsia-300 border-fuchsia-500/30',
    accentHex: '#d946ef',
    vision: 'Reclaim attentional sovereignty from algorithmic doomscrolling and build a thoughtful digital portfolio.',
    desiredOutcome: 'Zero mindless screen time, healthy digital curfews, and intentional online creation.',
    whyItMatters: 'Attention is the raw currency of human consciousness and creative achievement.',
    defaultMetricLabel: 'Screen Time Below Ceiling',
  },
  {
    key: 'values_life_direction',
    name: 'Values & Life Direction',
    icon: '🧭',
    color: 'from-amber-500/20 to-yellow-500/20 text-amber-300 border-amber-500/30',
    accentHex: '#d97706',
    vision: 'Anchor daily choices in core ethical virtues (Franklin 13-Virtues), long-term vision, and life harmony.',
    desiredOutcome: 'Live with high integrity, where actions match personal beliefs and long-term purpose.',
    whyItMatters: 'Without a compass of core values, speed and productivity are merely wasted motion.',
    defaultMetricLabel: 'Evening Virtue Audit',
  },
];

export function createInitialTransformationDomains(now: number = Date.now()): TransformationDomain[] {
  return CANONICAL_DOMAIN_SEEDS.map((seed) => ({
    id: `domain_${seed.key}`,
    key: seed.key,
    name: seed.name,
    icon: seed.icon,
    color: seed.color,
    accentHex: seed.accentHex,
    vision: seed.vision,
    desiredOutcome: seed.desiredOutcome,
    whyItMatters: seed.whyItMatters,
    baseline: {
      status: 'not_measured',
      metricLabel: seed.defaultMetricLabel,
    },
    goalIds: [],
    habitIds: [],
    skillIds: [],
    taskIds: [],
    timeBlockIds: [],
    tags: [seed.key],
    notes: '',
    isCustom: false,
    isArchived: false,
    isActive: true,
    createdAt: now,
    updatedAt: now,
  }));
}

// ==========================================
// 2. ENTITY LINKAGE & DETACHMENT HELPERS
// ==========================================

/**
 * Safely detaches a task from a goal without deleting the task.
 * The task is returned with goalId set to null, placing it in the general backlog pool.
 */
export function detachTaskFromGoal(task: ConnectedTask): ConnectedTask {
  return {
    ...task,
    goalId: null,
    isBacklog: task.timeBlockId == null,
    updatedAt: Date.now(),
  };
}

/**
 * Safely detaches a goal from a domain without deleting the goal.
 */
export function detachGoalFromDomain(goal: ConnectedGoal): ConnectedGoal {
  return {
    ...goal,
    domainId: null,
    updatedAt: Date.now(),
  };
}

/**
 * Calculates current progress percentage of a connected goal from its milestones and tasks.
 */
export function calculateGoalProgress(goal: ConnectedGoal, linkedTasks: ConnectedTask[] = []): number {
  const milestoneTotal = goal.milestones.length;
  const milestoneDone = goal.milestones.filter((m) => m.isCompleted).length;

  const taskTotal = linkedTasks.length;
  const taskDone = linkedTasks.filter((t) => t.status === 'done').length;

  const totalUnits = milestoneTotal + taskTotal;
  if (totalUnits === 0) {
    return goal.status === 'completed' ? 100 : 0;
  }

  const completedUnits = milestoneDone + taskDone;
  return Math.round((completedUnits / totalUnits) * 100);
}

// ==========================================
// 3. PROGRESS EVENT EMISSION HELPER
// ==========================================

export function createProgressEvent(params: {
  sourceEntityType: LinkedEntityType;
  sourceEntityId: string;
  pillar: 'learn' | 'build' | 'body';
  xpEarned: number;
  coinsEarned?: number;
  dateStr?: string;
  metadata?: Record<string, unknown>;
}): ProgressEventRecord {
  const now = new Date();
  const dateStr = params.dateStr ?? now.toISOString().split('T')[0];
  return {
    id: `pe_${Date.now()}_${Math.random().toString(36).slice(2, 7)}`,
    timestamp: Date.now(),
    date: dateStr,
    sourceEntityType: params.sourceEntityType,
    sourceEntityId: params.sourceEntityId,
    pillar: params.pillar,
    xpEarned: params.xpEarned,
    coinsEarned: params.coinsEarned ?? 0,
    metadata: params.metadata,
  };
}

// ==========================================
// 4. BIDIRECTIONAL TIME BLOCK ADAPTERS
// ==========================================

/**
 * Converts a legacy TimeBlockTask into a modern ConnectedTimeBlock.
 * Preserves all timing, status, notes, and duration information.
 */
export function timeBlockTaskToConnectedTimeBlock(task: TimeBlockTask): ConnectedTimeBlock {
  const startTime = task.scheduledTime || '09:00';
  const duration = task.actualDurationMinutes || task.estimatedDurationMinutes || 30;
  
  // Calculate end time
  const [startHour, startMin] = startTime.split(':').map((n) => parseInt(n, 10) || 0);
  const totalMinutes = startHour * 60 + startMin + duration;
  const endHour = Math.floor(totalMinutes / 60) % 24;
  const endMin = totalMinutes % 60;
  const endTime = `${String(endHour).padStart(2, '0')}:${String(endMin).padStart(2, '0')}`;

  let outcome: TimeBlockOutcome = 'scheduled';
  if (task.completed) {
    outcome = 'completed';
  }

  return {
    id: task.id,
    date: task.date,
    startTime,
    endTime,
    estimatedDurationMinutes: task.estimatedDurationMinutes,
    actualDurationMinutes: task.actualDurationMinutes,
    linkedEntityType: 'standalone',
    linkedEntityId: null,
    title: task.title,
    category: task.category || 'deep-work',
    tags: task.category ? [task.category] : [],
    priority: 'medium',
    designation: task.isBuffer ? 'flexible' : 'fixed',
    bufferMinutes: task.isBuffer ? 15 : 0,
    outcome,
    checklist: [],
    notes: task.notes || '',
    createdAt: Date.now(),
    updatedAt: Date.now(),
  };
}

/**
 * Converts a modern ConnectedTimeBlock into a legacy TimeBlockTask
 * for backward-compatibility with older rendering engines.
 */
export function connectedTimeBlockToTimeBlockTask(block: ConnectedTimeBlock): TimeBlockTask {
  return {
    id: block.id,
    title: block.title,
    category: block.category,
    estimatedDurationMinutes: block.estimatedDurationMinutes,
    actualDurationMinutes: block.actualDurationMinutes || block.estimatedDurationMinutes,
    scheduledTime: block.startTime,
    date: block.date,
    completed: block.outcome === 'completed',
    completedAt: block.outcome === 'completed' ? new Date().toISOString() : null,
    inTimeline: block.startTime.length > 0,
    notes: block.notes || '',
    isBuffer: block.designation === 'flexible' && (block.bufferMinutes || 0) > 0,
  };
}

/**
 * Converts a ConnectedTask into a TimeBlockTask (e.g. for unscheduled backlog tasks or schedule items).
 */
export function connectedTaskToTimeBlockTask(
  task: ConnectedTask,
  linkedBlock?: ConnectedTimeBlock
): TimeBlockTask {
  const isScheduled = !!linkedBlock || (!task.isBacklog && !!task.scheduledDate);
  const scheduledTime = linkedBlock?.startTime || '';
  const date = linkedBlock?.date || task.scheduledDate || new Date().toISOString().split('T')[0];
  const category = linkedBlock?.category || task.tags[0] || (task.pillar === 'body' ? 'fitness' : task.pillar === 'build' ? 'creative' : 'deep-work');
  const completed = task.status === 'done' || linkedBlock?.outcome === 'completed';

  return {
    id: task.id,
    title: task.title,
    category,
    estimatedDurationMinutes: task.estimatedDurationMinutes,
    actualDurationMinutes: task.actualDurationMinutes || linkedBlock?.actualDurationMinutes || task.estimatedDurationMinutes,
    scheduledTime,
    date,
    completed,
    completedAt: task.completedAt ? new Date(task.completedAt).toISOString() : (completed ? new Date().toISOString() : null),
    inTimeline: isScheduled && scheduledTime.length > 0,
    notes: task.notes || task.description || '',
    isBuffer: linkedBlock?.designation === 'flexible' && (linkedBlock?.bufferMinutes || 0) > 0,
  };
}

/**
 * Converts a legacy TimeBlockTask into a modern ConnectedTask.
 */
export function timeBlockTaskToConnectedTask(tbTask: TimeBlockTask): ConnectedTask {
  let pillar: TaskPillar = 'build';
  let domainId: string | null = 'domain_lifestyle_environment';
  if (tbTask.category === 'fitness') {
    pillar = 'body';
    domainId = 'domain_fitness_movement';
  } else if (tbTask.category === 'recovery') {
    pillar = 'body';
    domainId = 'domain_sleep_recovery';
  } else if (tbTask.category === 'social') {
    pillar = 'learn';
    domainId = 'domain_social_confidence';
  } else if (tbTask.category === 'deep-work') {
    pillar = 'learn';
    domainId = 'domain_knowledge_learning';
  }

  return {
    id: tbTask.id,
    title: tbTask.title || 'Untitled Task',
    description: tbTask.notes || '',
    domainId,
    goalId: null,
    skillId: null,
    pillar,
    priority: 'medium',
    status: tbTask.completed ? 'done' : 'todo',
    checklist: [],
    estimatedDurationMinutes: tbTask.estimatedDurationMinutes || 30,
    actualDurationMinutes: tbTask.actualDurationMinutes,
    scheduledDate: tbTask.date,
    timeBlockId: tbTask.inTimeline ? tbTask.id : null,
    tags: tbTask.category ? [tbTask.category] : [],
    notes: tbTask.notes || '',
    isBacklog: !tbTask.inTimeline,
    createdAt: Date.now(),
    updatedAt: Date.now(),
    completedAt: tbTask.completed ? Date.now() : null,
  };
}

