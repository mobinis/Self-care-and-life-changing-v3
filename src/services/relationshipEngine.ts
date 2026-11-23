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
import { DateUtils } from '../utils/dateUtils';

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
    color: 'bg-[var(--surface-sunken)] text-[var(--cat-work)] border-[var(--line)]',
    accentHex: 'var(--cat-work)',
    vision: 'Cultivate intentional personal presentation, hygiene, hair, skincare routines, and timeless style.',
    desiredOutcome: 'Look and feel consistently put-together with effortless, disciplined daily grooming habits.',
    whyItMatters: 'Self-respect begins with how we treat and present our physical vessel.',
    defaultMetricLabel: 'Grooming Routine Consistency',
  },
  {
    key: 'fitness_movement',
    name: 'Fitness & Movement',
    icon: '💪',
    color: 'bg-[var(--surface-sunken)] text-[var(--cat-body)] border-[var(--line)]',
    accentHex: 'var(--cat-body)',
    vision: 'Build functional strength, athletic mobility, cardiovascular endurance, and injury-resilient joint health.',
    desiredOutcome: 'Execute calisthenics progressions, daily movement quotas, and consistent physical recovery.',
    whyItMatters: 'Physical capability expands mental clarity, longevity, and everyday energy.',
    defaultMetricLabel: 'Weekly Workout Sessions',
  },
  {
    key: 'posture_body_language',
    name: 'Posture & Body Language',
    icon: '🧍',
    color: 'bg-[var(--surface-sunken)] text-[var(--cat-mind)] border-[var(--line)]',
    accentHex: 'var(--cat-mind)',
    vision: 'Develop open, upright spinal alignment, relaxed shoulders, ergonomic awareness, and confident non-verbal presence.',
    desiredOutcome: 'Eliminate forward-head posture and present natural calm and poise across any environment.',
    whyItMatters: 'Body language shapes internal neurochemistry and external interpersonal trust.',
    defaultMetricLabel: 'Hourly Posture Resets',
  },
  {
    key: 'nutrition_hydration',
    name: 'Nutrition & Hydration',
    icon: '🥗',
    color: 'bg-[var(--surface-sunken)] text-[var(--cat-body)] border-[var(--line)]',
    accentHex: 'var(--cat-body)',
    vision: 'Fuel the body with nutrient-dense whole foods, optimal hydration, and mindful eating habits.',
    desiredOutcome: 'Maintain stable glycemic energy throughout the day with zero mid-afternoon brain fog.',
    whyItMatters: 'Nutrition directly powers cellular recovery, cognitive speed, and emotional stability.',
    defaultMetricLabel: 'Daily Water Intake (L)',
  },
  {
    key: 'sleep_recovery',
    name: 'Sleep & Recovery',
    icon: '🌙',
    color: 'bg-[var(--surface-sunken)] text-[var(--cat-rest)] border-[var(--line)]',
    accentHex: 'var(--cat-rest)',
    vision: 'Master circadian alignment, wind-down rituals, deep restorative sleep, and intentional active rest.',
    desiredOutcome: 'Wake up naturally refreshed without grogginess or dependence on excessive stimulants.',
    whyItMatters: 'Sleep is the master physiological reset for memory consolidation and cellular repair.',
    defaultMetricLabel: 'Sleep Window Consistency',
  },
  {
    key: 'communication',
    name: 'Communication & Expression',
    icon: '🎙️',
    color: 'bg-[var(--surface-sunken)] text-[var(--cat-mind)] border-[var(--line)]',
    accentHex: 'var(--cat-mind)',
    vision: 'Articulate ideas with brevity, vocal warmth, empathetic active listening, and persuasive clarity.',
    desiredOutcome: 'Speak with confidence in meetings, communicate boundaries clearly, and master storytelling.',
    whyItMatters: 'The quality of your life is determined by the clarity of your communication.',
    defaultMetricLabel: 'Active Listening Reps',
  },
  {
    key: 'social_confidence',
    name: 'Social Confidence & Relationships',
    icon: '🤝',
    color: 'bg-[var(--surface-sunken)] text-[var(--cat-people)] border-[var(--line)]',
    accentHex: 'var(--cat-people)',
    vision: 'Nurture deep authentic friendships, assert compassionate boundaries, and eliminate social avoidance.',
    desiredOutcome: 'Initiate conversations comfortably and invest regularly in high-trust relationships.',
    whyItMatters: 'Strong interpersonal relationships are the single greatest predictor of human fulfillment.',
    defaultMetricLabel: 'Weekly Social Check-Ins',
  },
  {
    key: 'emotional_wellbeing',
    name: 'Emotional Wellbeing & Mental Health',
    icon: '🧠',
    color: 'bg-[var(--surface-sunken)] text-[var(--cat-mind)] border-[var(--line)]',
    accentHex: 'var(--cat-mind)',
    vision: 'Cultivate stoic emotional resilience, cognitive restructuring (CBT), urge surfing, and self-compassion.',
    desiredOutcome: 'Observe difficult emotional waves without impulsive reactions or destructive numbing behaviors.',
    whyItMatters: 'Mastering the mind allows one to choose constructive responses amidst any adversity.',
    defaultMetricLabel: 'Daily Reflection Completion',
  },
  {
    key: 'knowledge_learning',
    name: 'Knowledge & Deep Learning',
    icon: '📚',
    color: 'bg-[var(--surface-sunken)] text-[var(--cat-learn)] border-[var(--line)]',
    accentHex: 'var(--cat-learn)',
    vision: 'Pursue lifelong active learning, spaced repetition recall (SM-2), deep reading, and mental models.',
    desiredOutcome: 'Read books with high retention and explain complex ideas through the Feynman technique.',
    whyItMatters: 'Compounded knowledge is the ultimate leverage in an evolving world.',
    defaultMetricLabel: 'Pages Read / Flashcard Reps',
  },
  {
    key: 'career_earning',
    name: 'Career & Earning Capability',
    icon: '💼',
    color: 'bg-[var(--surface-sunken)] text-[var(--cat-work)] border-[var(--line)]',
    accentHex: 'var(--cat-work)',
    vision: 'Build rare and valuable transferable skills, public portfolio assets, professional leverage, and career autonomy.',
    desiredOutcome: 'Advance deliberately towards career milestones and high-value professional contributions.',
    whyItMatters: 'Vocational mastery provides autonomy, economic security, and meaningful impact.',
    defaultMetricLabel: 'Deep Work Sprint Hours',
  },
  {
    key: 'financial_capability',
    name: 'Financial Capability & Literacy',
    icon: '🪙',
    color: 'bg-[var(--surface-sunken)] text-[var(--cat-work)] border-[var(--line)]',
    accentHex: 'var(--cat-work)',
    vision: 'Practice mindful budgeting, savings buffers, debt freedom, subscription mindfulness, and financial security.',
    desiredOutcome: 'Maintain 6-month emergency cushion and eliminate impulsive, unaligned expenditures.',
    whyItMatters: 'Financial clarity eliminates chronic survival anxiety and buys life freedom.',
    defaultMetricLabel: 'Weekly Budget Review Done',
  },
  {
    key: 'lifestyle_environment',
    name: 'Lifestyle & Physical Environment',
    icon: '🌿',
    color: 'bg-[var(--surface-sunken)] text-[var(--cat-body)] border-[var(--line)]',
    accentHex: 'var(--cat-body)',
    vision: 'Curate a decluttered, tranquil living and working space that supports deep focus and restorative calm.',
    desiredOutcome: 'Keep personal spaces orderly with minimal friction between intention and action.',
    whyItMatters: 'Our external physical environment reflects and shapes our internal mental headspace.',
    defaultMetricLabel: 'Daily Workspace Reset',
  },
  {
    key: 'digital_presence',
    name: 'Digital Presence & Wellbeing',
    icon: '📱',
    color: 'bg-[var(--surface-sunken)] text-[var(--cat-learn)] border-[var(--line)]',
    accentHex: 'var(--cat-learn)',
    vision: 'Reclaim attentional sovereignty from algorithmic doomscrolling and build a thoughtful digital portfolio.',
    desiredOutcome: 'Zero mindless screen time, healthy digital curfews, and intentional online creation.',
    whyItMatters: 'Attention is the raw currency of human consciousness and creative achievement.',
    defaultMetricLabel: 'Screen Time Below Ceiling',
  },
  {
    key: 'values_life_direction',
    name: 'Values & Life Direction',
    icon: '🧭',
    color: 'bg-[var(--surface-sunken)] text-[var(--ember-text)] border-[var(--line)]',
    accentHex: 'var(--ember-text)',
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
  const dateStr = params.dateStr ?? DateUtils.todayStr();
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
  const endTime = task.plannedEndTime || `${String(endHour).padStart(2, '0')}:${String(endMin).padStart(2, '0')}`;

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
    reminderEnabled: task.reminderEnabled,
    hardAlarmEnabled: task.hardAlarmEnabled,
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
    actualDurationMinutes: block.actualDurationMinutes !== undefined ? block.actualDurationMinutes : block.estimatedDurationMinutes,
    scheduledTime: block.startTime,
    plannedEndTime: block.endTime,
    date: block.date,
    completed: block.outcome === 'completed',
    completedAt: block.outcome === 'completed' ? new Date().toISOString() : null,
    inTimeline: block.startTime.length > 0,
    reminderEnabled: block.reminderEnabled,
    hardAlarmEnabled: block.hardAlarmEnabled,
    notes: block.notes || '',
    actualNotes: block.outcomeReflection || '',
    outcome: (block.outcome === 'partly_done' ? 'partly_done' : block.outcome) as any,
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
  const date = linkedBlock?.date || task.scheduledDate || DateUtils.todayStr();
  const category = linkedBlock?.category || task.tags[0] || (task.pillar === 'body' ? 'fitness' : task.pillar === 'build' ? 'creative' : 'deep-work');
  const completed = task.status === 'done' || linkedBlock?.outcome === 'completed';

  return {
    id: task.id,
    title: task.title,
    category,
    estimatedDurationMinutes: task.estimatedDurationMinutes,
    actualDurationMinutes: task.actualDurationMinutes || linkedBlock?.actualDurationMinutes || task.estimatedDurationMinutes,
    scheduledTime,
    plannedEndTime: linkedBlock?.endTime,
    date,
    completed,
    completedAt: task.completedAt ? new Date(task.completedAt).toISOString() : (completed ? new Date().toISOString() : null),
    inTimeline: isScheduled && scheduledTime.length > 0,
    reminderEnabled: linkedBlock?.reminderEnabled,
    hardAlarmEnabled: linkedBlock?.hardAlarmEnabled,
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

// ==========================================
// 5. TRANSFORMATION STUDIO & CYCLE HELPERS
// ==========================================

export type DomainGroupCategory = 'vitality' | 'capability' | 'interpersonal';

export function getDomainGroupCategory(key: TransformationDomainKey): DomainGroupCategory {
  switch (key) {
    case 'appearance_grooming':
    case 'fitness_movement':
    case 'posture_body_language':
    case 'nutrition_hydration':
    case 'sleep_recovery':
      return 'vitality';

    case 'knowledge_learning':
    case 'career_earning':
    case 'financial_capability':
    case 'values_life_direction':
      return 'capability';

    case 'communication':
    case 'social_confidence':
    case 'emotional_wellbeing':
    case 'lifestyle_environment':
    case 'digital_presence':
    default:
      return 'interpersonal';
  }
}

export function createTransformationCycle(params: {
  domainIds: string[];
  priorityGoalIds?: string[];
  durationDays: 7 | 30 | 60 | 90 | 'custom';
  customDays?: number;
  startDate?: string;
  reflectionNotes?: string;
}): TransformationCycle {
  const startDateStr = params.startDate || DateUtils.todayStr();
  const days = params.durationDays === 'custom' ? (params.customDays || 30) : params.durationDays;

  const [sy, sm, sd] = startDateStr.split('-').map(Number);
  const endDate = new Date(sy || 1970, (sm || 1) - 1, sd || 1);
  endDate.setDate(endDate.getDate() + days);
  const endDateStr = `${endDate.getFullYear()}-${String(endDate.getMonth() + 1).padStart(2, '0')}-${String(endDate.getDate()).padStart(2, '0')}`;

  return {
    id: `tc_${Date.now()}_${Math.random().toString(36).slice(2, 7)}`,
    domainIds: params.domainIds,
    priorityGoalIds: params.priorityGoalIds || [],
    cycleDuration: params.durationDays,
    customDays: params.durationDays === 'custom' ? days : undefined,
    startDate: startDateStr,
    endDate: endDateStr,
    status: 'active',
    weeklyActionIds: [],
    reflectionNotes: params.reflectionNotes || '',
    createdAt: Date.now(),
    updatedAt: Date.now(),
  };
}

export function createDomainActionTimeBlock(params: {
  domain: TransformationDomain;
  actionTitle: string;
  durationMinutes: number;
  dateStr?: string;
  startTime?: string;
  notes?: string;
}): ConnectedTimeBlock {
  const id = `tb_${Date.now()}_${Math.random().toString(36).slice(2, 7)}`;
  const dateStr = params.dateStr || DateUtils.todayStr();
  const startTime = params.startTime || '10:00';

  const [startH, startM] = startTime.split(':').map((v) => parseInt(v, 10) || 0);
  const totalM = startH * 60 + startM + params.durationMinutes;
  const endH = Math.floor(totalM / 60) % 24;
  const endMin = totalM % 60;
  const endTime = `${String(endH).padStart(2, '0')}:${String(endMin).padStart(2, '0')}`;

  const categoryMap: Record<TransformationDomainKey, string> = {
    appearance_grooming: 'personal',
    fitness_movement: 'fitness',
    posture_body_language: 'fitness',
    nutrition_hydration: 'personal',
    sleep_recovery: 'recovery',
    communication: 'creative',
    social_confidence: 'social',
    emotional_wellbeing: 'recovery',
    knowledge_learning: 'deep-work',
    career_earning: 'deep-work',
    financial_capability: 'admin',
    lifestyle_environment: 'admin',
    digital_presence: 'deep-work',
    values_life_direction: 'recovery',
  };

  const category = categoryMap[params.domain.key] || 'deep-work';

  return {
    id,
    date: dateStr,
    startTime,
    endTime,
    estimatedDurationMinutes: params.durationMinutes,
    actualDurationMinutes: params.durationMinutes,
    durationMinutes: params.durationMinutes,
    linkedEntityType: 'domain',
    linkedEntityId: params.domain.id,
    linkedDomainId: params.domain.id,
    domainId: params.domain.id,
    title: `${params.domain.icon} ${params.actionTitle}`,
    category,
    tags: [params.domain.key, category],
    priority: 'medium',
    designation: 'flexible',
    outcome: 'scheduled',
    checklist: [],
    notes: params.notes || `Transformation Action for ${params.domain.name}`,
    createdAt: Date.now(),
    updatedAt: Date.now(),
  };
}

// ==========================================
// 8. 14-DOMAIN CURATED PROTOCOLS & PRESETS (BQ-014 / BQ-017)
// ==========================================

export interface DomainActionPreset {
  id: string;
  domainKey: TransformationDomainKey;
  title: string;
  durationMinutes: number;
  description: string;
  defaultStartTime: string;
  category: 'vitality' | 'capability' | 'interpersonal';
  tags: string[];
}

export const DOMAIN_ACTION_PRESETS: DomainActionPreset[] = [
  // 1. Appearance & Grooming
  {
    id: 'preset_grooming_1',
    domainKey: 'appearance_grooming',
    title: 'Morning Skincare & Hydration Ritual',
    durationMinutes: 15,
    description: 'Gentle cleanser, antioxidant serum, SPF 50 moisturizer and dental care reset.',
    defaultStartTime: '07:30',
    category: 'vitality',
    tags: ['skincare', 'morning', 'grooming']
  },
  {
    id: 'preset_grooming_2',
    domainKey: 'appearance_grooming',
    title: 'Wardrobe Audit & Intentional Styling',
    durationMinutes: 30,
    description: 'Steam clothing, plan weekly color palettes, and curate clean, well-fitted silhouettes.',
    defaultStartTime: '19:00',
    category: 'vitality',
    tags: ['wardrobe', 'style', 'order']
  },
  {
    id: 'preset_grooming_3',
    domainKey: 'appearance_grooming',
    title: 'Evening Skin & Cellular Recovery Protocol',
    durationMinutes: 15,
    description: 'Double cleanse, hydrating barrier cream, cuticle care, and lip treatment.',
    defaultStartTime: '21:30',
    category: 'vitality',
    tags: ['skincare', 'evening', 'recovery']
  },
  {
    id: 'preset_grooming_4',
    domainKey: 'appearance_grooming',
    title: 'Haircare & Precision Grooming Maintenance',
    durationMinutes: 25,
    description: 'Beard trim, hairline precision touch-up, nail care, and personal fragrance curation.',
    defaultStartTime: '10:00',
    category: 'vitality',
    tags: ['haircare', 'grooming', 'precision']
  },

  // 2. Fitness & Movement
  {
    id: 'preset_fitness_1',
    domainKey: 'fitness_movement',
    title: 'Zone-2 Aerobic Cardiovascular Base',
    durationMinutes: 40,
    description: 'Steady nasal-breathing jog, rucking, or cycle to optimize mitochondrial density.',
    defaultStartTime: '07:00',
    category: 'vitality',
    tags: ['cardio', 'zone2', 'endurance']
  },
  {
    id: 'preset_fitness_2',
    domainKey: 'fitness_movement',
    title: 'Calisthenics & Strength Progression',
    durationMinutes: 35,
    description: 'Pull-ups, dips, push-ups, pistol squats, and core hollow holds.',
    defaultStartTime: '17:30',
    category: 'vitality',
    tags: ['strength', 'calisthenics', 'hypertrophy']
  },
  {
    id: 'preset_fitness_3',
    domainKey: 'fitness_movement',
    title: 'Hip, Thoracic & Ankle Mobility Flow',
    durationMinutes: 20,
    description: 'Deep 90/90 hip switches, couch stretch, thoracic rotations, and cat-cow psoas releases.',
    defaultStartTime: '08:00',
    category: 'vitality',
    tags: ['mobility', 'joints', 'flexibility']
  },
  {
    id: 'preset_fitness_4',
    domainKey: 'fitness_movement',
    title: 'Post-Meal Glycemic Walking Sprint',
    durationMinutes: 15,
    description: 'Brisk 15-minute outdoor walk to blunted postprandial glucose spike and clear brain fog.',
    defaultStartTime: '13:00',
    category: 'vitality',
    tags: ['walking', 'glucose', 'metabolism']
  },

  // 3. Posture & Body Language
  {
    id: 'preset_posture_1',
    domainKey: 'posture_body_language',
    title: 'Spinal Decompression & Wall Angels',
    durationMinutes: 15,
    description: 'Scapular retraction, chin tucks, and wall slides to reverse forward-head screen posture.',
    defaultStartTime: '11:00',
    category: 'vitality',
    tags: ['posture', 'spine', 'ergonomics']
  },
  {
    id: 'preset_posture_2',
    domainKey: 'posture_body_language',
    title: 'Workstation Ergonomics & Eye-Level Reset',
    durationMinutes: 15,
    description: 'Align display height with top third of eye line, 90-degree elbow rest, lumbar support check.',
    defaultStartTime: '09:00',
    category: 'vitality',
    tags: ['ergonomics', 'desk', 'alignment']
  },
  {
    id: 'preset_posture_3',
    domainKey: 'posture_body_language',
    title: 'Open Body Language & Grounded Presence',
    durationMinutes: 20,
    description: 'Practice relaxed shoulder descent, broad chest stance, and stable eye-contact presence.',
    defaultStartTime: '14:00',
    category: 'vitality',
    tags: ['presence', 'confidence', 'poise']
  },
  {
    id: 'preset_posture_4',
    domainKey: 'posture_body_language',
    title: 'Dead Hang & Pectoral Doorway Stretch',
    durationMinutes: 10,
    description: '1-minute dead hang x 3 sets to decompress intervertebral discs and open chest cavity.',
    defaultStartTime: '16:00',
    category: 'vitality',
    tags: ['deadhang', 'shoulders', 'relief']
  },

  // 4. Nutrition & Hydration
  {
    id: 'preset_nutrition_1',
    domainKey: 'nutrition_hydration',
    title: 'Morning 1L Electrolyte & Mineral Pacing',
    durationMinutes: 10,
    description: 'Filtered water, pinch of sea salt, lemon, and hydration tracking setup.',
    defaultStartTime: '07:15',
    category: 'vitality',
    tags: ['hydration', 'electrolytes', 'morning']
  },
  {
    id: 'preset_nutrition_2',
    domainKey: 'nutrition_hydration',
    title: 'High-Protein Whole Food Meal Prep',
    durationMinutes: 30,
    description: 'Prep clean protein sources, leafy greens, complex carbohydrates, and olive oil portions.',
    defaultStartTime: '18:30',
    category: 'vitality',
    tags: ['nutrition', 'protein', 'mealprep']
  },
  {
    id: 'preset_nutrition_3',
    domainKey: 'nutrition_hydration',
    title: 'Mindful Eating & Screen-Free Digestion',
    durationMinutes: 20,
    description: 'Eat meal away from monitors or phones, chew thoroughly, activate parasympathetic digest mode.',
    defaultStartTime: '12:30',
    category: 'vitality',
    tags: ['mindfuleating', 'digestion', 'calm']
  },
  {
    id: 'preset_nutrition_4',
    domainKey: 'nutrition_hydration',
    title: 'Micronutrient & Weekly Grocery Planning',
    durationMinutes: 25,
    description: 'Audit whole food variety: berries, cruciferous vegetables, nuts, and omega-3 sources.',
    defaultStartTime: '10:00',
    category: 'vitality',
    tags: ['planning', 'groceries', 'micronutrients']
  },

  // 5. Sleep & Recovery
  {
    id: 'preset_sleep_1',
    domainKey: 'sleep_recovery',
    title: '10-3-2-1-0 Sleep Winddown Protocol',
    durationMinutes: 30,
    description: 'Zero caffeine (10h), food (3h), liquid (2h), screens (1h), snoozing (0).',
    defaultStartTime: '21:30',
    category: 'vitality',
    tags: ['sleep', 'circadian', 'winddown']
  },
  {
    id: 'preset_sleep_2',
    domainKey: 'sleep_recovery',
    title: 'Morning Sunlight Lux Circadian Reset',
    durationMinutes: 15,
    description: 'Get direct outdoor sunlight in the eyes within 30m of waking to anchor cortisol peak.',
    defaultStartTime: '07:00',
    category: 'vitality',
    tags: ['circadian', 'sunlight', 'energy']
  },
  {
    id: 'preset_sleep_3',
    domainKey: 'sleep_recovery',
    title: 'Bedroom Sleep Sanctuary Optimization',
    durationMinutes: 15,
    description: 'Drop room temp to 65-68°F (19°C), blackout blinds, white noise check, phone parked outside.',
    defaultStartTime: '21:00',
    category: 'vitality',
    tags: ['sanctuary', 'cooltemp', 'blackout']
  },
  {
    id: 'preset_sleep_4',
    domainKey: 'sleep_recovery',
    title: 'Non-Sleep Deep Rest (NSDR) or Yoga Nidra',
    durationMinutes: 20,
    description: '20-minute guided somatic body scan to restore dopamine pools and recover mental acuity.',
    defaultStartTime: '14:30',
    category: 'vitality',
    tags: ['nsdr', 'dopamine', 'recovery']
  },

  // 6. Communication & Expression
  {
    id: 'preset_comm_1',
    domainKey: 'communication',
    title: 'Vocal Warmup & Articulation Drill',
    durationMinutes: 15,
    description: 'Diaphragmatic breathing, resonance hums, tongue twisters, and chest-voice projection.',
    defaultStartTime: '08:45',
    category: 'interpersonal',
    tags: ['voice', 'articulation', 'speech']
  },
  {
    id: 'preset_comm_2',
    domainKey: 'communication',
    title: 'Active Listening & Nonviolent Check-In',
    durationMinutes: 20,
    description: 'Reflect on recent interactions: observe without judging, identify underlying needs, practice validation.',
    defaultStartTime: '16:30',
    category: 'interpersonal',
    tags: ['nvc', 'listening', 'empathy']
  },
  {
    id: 'preset_comm_3',
    domainKey: 'communication',
    title: 'Concise Thought & Message Distillation',
    durationMinutes: 20,
    description: 'Edit a lengthy proposal or email down by 40% to communicate maximum value in minimal words.',
    defaultStartTime: '11:30',
    category: 'interpersonal',
    tags: ['clarity', 'brevity', 'writing']
  },
  {
    id: 'preset_comm_4',
    domainKey: 'communication',
    title: 'Public Speaking / Impromptu Thought Sprint',
    durationMinutes: 25,
    description: 'Pick an unexpected topic, organize into 3 points (PREP method), speak aloud for 3 minutes.',
    defaultStartTime: '15:00',
    category: 'interpersonal',
    tags: ['speaking', 'prep', 'presentation']
  },

  // 7. Social Confidence & Relationships
  {
    id: 'preset_social_1',
    domainKey: 'social_confidence',
    title: 'Micro Social Exposure & Warmth Drill',
    durationMinutes: 15,
    description: 'Give a genuine compliment to a stranger or barista; hold eye contact with a warm smile.',
    defaultStartTime: '12:00',
    category: 'interpersonal',
    tags: ['exposure', 'warmth', 'connection']
  },
  {
    id: 'preset_social_2',
    domainKey: 'social_confidence',
    title: 'Proactive Friend / Mentor Connection',
    durationMinutes: 25,
    description: 'Reach out to 2 meaningful contacts with a thoughtful message or schedule a coffee catch-up.',
    defaultStartTime: '17:00',
    category: 'interpersonal',
    tags: ['friendship', 'outreach', 'loyalty']
  },
  {
    id: 'preset_social_3',
    domainKey: 'social_confidence',
    title: 'Compassionate Boundary Rehearsal',
    durationMinutes: 20,
    description: 'Clarify what you need to say "no" to this week without over-apologizing or people-pleasing guilt.',
    defaultStartTime: '18:00',
    category: 'interpersonal',
    tags: ['boundaries', 'selfrespect', 'clarity']
  },
  {
    id: 'preset_social_4',
    domainKey: 'social_confidence',
    title: 'Group Social Gathering / Community Event',
    durationMinutes: 60,
    description: 'Engage actively in a community group, sports club, or networking meetup.',
    defaultStartTime: '19:00',
    category: 'interpersonal',
    tags: ['community', 'network', 'gather']
  },

  // 8. Emotional Wellbeing & Mental Health
  {
    id: 'preset_emotional_1',
    domainKey: 'emotional_wellbeing',
    title: 'Somatic Paced Breathwork (Box / 4-7-8)',
    durationMinutes: 15,
    description: 'Downregulate amygdala arousal with structured breathing cycles and physiological sighs.',
    defaultStartTime: '08:15',
    category: 'interpersonal',
    tags: ['breathwork', 'calm', 'vagus']
  },
  {
    id: 'preset_emotional_2',
    domainKey: 'emotional_wellbeing',
    title: 'CBT Cognitive Thought Record & Reframe',
    durationMinutes: 20,
    description: 'Identify automatic negative thought, detect cognitive distortions, generate balanced truth.',
    defaultStartTime: '16:00',
    category: 'interpersonal',
    tags: ['cbt', 'reframing', 'clarity']
  },
  {
    id: 'preset_emotional_3',
    domainKey: 'emotional_wellbeing',
    title: 'Urge Surfing & Somatic Body Scan',
    durationMinutes: 15,
    description: 'Ride discomfort or impulse wave for 15 minutes as physical sensations without giving in.',
    defaultStartTime: '15:30',
    category: 'interpersonal',
    tags: ['urgesurfing', 'mindfulness', 'mastery']
  },
  {
    id: 'preset_emotional_4',
    domainKey: 'emotional_wellbeing',
    title: 'Self-Compassion & Unconditional Worth Journal',
    durationMinutes: 15,
    description: 'Write yourself the same encouraging letter you would write to a beloved friend facing difficulty.',
    defaultStartTime: '21:00',
    category: 'interpersonal',
    tags: ['compassion', 'journal', 'worth']
  },

  // 9. Knowledge & Deep Learning
  {
    id: 'preset_knowledge_1',
    domainKey: 'knowledge_learning',
    title: 'Feynman Technique Explainer Sprint',
    durationMinutes: 30,
    description: 'Explain a complex concept on paper as if teaching a 12-year-old; identify knowledge gaps.',
    defaultStartTime: '10:30',
    category: 'capability',
    tags: ['feynman', 'mastery', 'mentalmodels']
  },
  {
    id: 'preset_knowledge_2',
    domainKey: 'knowledge_learning',
    title: 'Spaced Repetition Flashcard Deck Review (SM-2)',
    durationMinutes: 20,
    description: 'Complete due active recall card reviews; test memory before checking definitions.',
    defaultStartTime: '08:30',
    category: 'capability',
    tags: ['sm2', 'flashcards', 'recall']
  },
  {
    id: 'preset_knowledge_3',
    domainKey: 'knowledge_learning',
    title: 'Deep Reading & Marginalia Synthesis',
    durationMinutes: 45,
    description: 'Read 25 pages of non-fiction, highlight primary theses, write paragraph summary in own words.',
    defaultStartTime: '20:00',
    category: 'capability',
    tags: ['reading', 'books', 'synthesis']
  },
  {
    id: 'preset_knowledge_4',
    domainKey: 'knowledge_learning',
    title: 'Mental Model Mapping & Cross-Pollination',
    durationMinutes: 25,
    description: 'Connect ideas across disciplines (first principles, inversion, compounding, pareto distribution).',
    defaultStartTime: '14:00',
    category: 'capability',
    tags: ['mentalmodels', 'inversion', 'leverage']
  },

  // 10. Career & Earning Capability
  {
    id: 'preset_career_1',
    domainKey: 'career_earning',
    title: 'High-Leverage Deep Work Sprint',
    durationMinutes: 60,
    description: 'Work completely uninterrupted on the #1 most consequential project deliverable.',
    defaultStartTime: '09:30',
    category: 'capability',
    tags: ['deepwork', 'flow', 'output']
  },
  {
    id: 'preset_career_2',
    domainKey: 'career_earning',
    title: 'Portfolio & Artifact Refinement',
    durationMinutes: 45,
    description: 'Polish code, write documentation, publish case study, or update demonstrable proof of work.',
    defaultStartTime: '15:00',
    category: 'capability',
    tags: ['portfolio', 'proofofwork', 'showcase']
  },
  {
    id: 'preset_career_3',
    domainKey: 'career_earning',
    title: 'High-Value Professional Skill Acquisition',
    durationMinutes: 45,
    description: 'Practice a difficult, high-leverage technical competency (architecture, design, system thinking).',
    defaultStartTime: '11:00',
    category: 'capability',
    tags: ['skills', 'upskilling', 'career']
  },
  {
    id: 'preset_career_4',
    domainKey: 'career_earning',
    title: 'Strategic Career Compass & Roadmap Audit',
    durationMinutes: 30,
    description: 'Evaluate leverage, positioning, industry trends, and career goals for the upcoming quarter.',
    defaultStartTime: '17:30',
    category: 'capability',
    tags: ['strategy', 'roadmap', 'growth']
  },

  // 11. Financial Capability & Literacy
  {
    id: 'preset_finance_1',
    domainKey: 'financial_capability',
    title: 'Zero-Based Weekly Budget Audit',
    durationMinutes: 25,
    description: 'Log every transaction for the week, assign every dollar a mission, review runway.',
    defaultStartTime: '18:00',
    category: 'capability',
    tags: ['budget', 'runway', 'stewardship']
  },
  {
    id: 'preset_finance_2',
    domainKey: 'financial_capability',
    title: 'Recurring Subscription & Friction Cull',
    durationMinutes: 20,
    description: 'Inspect bank statements, cancel unused subscriptions, renegotiate utility or service bills.',
    defaultStartTime: '16:00',
    category: 'capability',
    tags: ['subscriptions', 'savings', 'cull']
  },
  {
    id: 'preset_finance_3',
    domainKey: 'financial_capability',
    title: 'Automated Savings & Investment Deposit Check',
    durationMinutes: 20,
    description: 'Confirm automated index fund dollar-cost-averaging and high-yield emergency buffer.',
    defaultStartTime: '12:00',
    category: 'capability',
    tags: ['investing', 'dca', 'security']
  },
  {
    id: 'preset_finance_4',
    domainKey: 'financial_capability',
    title: 'Financial Literacy & Wealth Framework Study',
    durationMinutes: 30,
    description: 'Study tax advantaged accounts, asset allocation, compound interest, or real estate fundamentals.',
    defaultStartTime: '19:30',
    category: 'capability',
    tags: ['literacy', 'wealth', 'principles']
  },

  // 12. Lifestyle & Physical Environment
  {
    id: 'preset_lifestyle_1',
    domainKey: 'lifestyle_environment',
    title: 'Desk Sanctuary & Cable Cleanliness Reset',
    durationMinutes: 20,
    description: 'Wipe down surfaces, tuck loose cables, discard clutter, light a candle or natural incense.',
    defaultStartTime: '08:50',
    category: 'interpersonal',
    tags: ['workspace', 'minimalism', 'order']
  },
  {
    id: 'preset_lifestyle_2',
    domainKey: 'lifestyle_environment',
    title: 'Living Sanctuary Deep Clean & Air Flow',
    durationMinutes: 30,
    description: 'Open windows for fresh air cross-ventilation, vacuum, wash bedding, and tidy room.',
    defaultStartTime: '10:00',
    category: 'interpersonal',
    tags: ['cleanliness', 'freshair', 'sanctuary']
  },
  {
    id: 'preset_lifestyle_3',
    domainKey: 'lifestyle_environment',
    title: 'Minimalist Wardrobe & Belongings Purge',
    durationMinutes: 40,
    description: 'Donate or recycle items unused in 6 months; reduce cognitive visual clutter.',
    defaultStartTime: '14:00',
    category: 'interpersonal',
    tags: ['declutter', 'minimalism', 'spacious']
  },
  {
    id: 'preset_lifestyle_4',
    domainKey: 'lifestyle_environment',
    title: 'Ambient Lighting & Circadian Atmosphere Shift',
    durationMinutes: 15,
    description: 'Turn off harsh overhead ceiling lights; switch to warm low-lux amber lamps below eye level.',
    defaultStartTime: '20:00',
    category: 'interpersonal',
    tags: ['lighting', 'warmth', 'evening']
  },

  // 13. Digital Presence & Wellbeing
  {
    id: 'preset_digital_1',
    domainKey: 'digital_presence',
    title: 'Notification Cull & Focus Mode Setup',
    durationMinutes: 20,
    description: 'Silence all non-human notifications, remove badge icons, configure strict DND schedules.',
    defaultStartTime: '09:00',
    category: 'interpersonal',
    tags: ['dnd', 'focus', 'attention']
  },
  {
    id: 'preset_digital_2',
    domainKey: 'digital_presence',
    title: 'Screen Time Boundary & Friction Audit',
    durationMinutes: 15,
    description: 'Review weekly pickup count, set app time limits, make addictive apps grayscale.',
    defaultStartTime: '20:30',
    category: 'interpersonal',
    tags: ['screentime', 'boundaries', 'discipline']
  },
  {
    id: 'preset_digital_3',
    domainKey: 'digital_presence',
    title: 'Intentional Writing / Public Thought',
    durationMinutes: 35,
    description: 'Author an original article, essay, or constructive thought instead of passive consumption.',
    defaultStartTime: '16:00',
    category: 'interpersonal',
    tags: ['creation', 'writing', 'value']
  },
  {
    id: 'preset_digital_4',
    domainKey: 'digital_presence',
    title: 'Tech-Free Nature / Sunset Disconnect',
    durationMinutes: 45,
    description: 'Leave phone in airplane mode; walk outdoors without earbuds or screens.',
    defaultStartTime: '18:00',
    category: 'interpersonal',
    tags: ['disconnect', 'nature', 'presence']
  },

  // 14. Values & Life Direction
  {
    id: 'preset_values_1',
    domainKey: 'values_life_direction',
    title: 'Franklin 13-Virtues Evening Ledger',
    durationMinutes: 15,
    description: 'Review Temperance, Silence, Order, Resolution, Frugality, Industry, Sincerity, Justice.',
    defaultStartTime: '21:15',
    category: 'capability',
    tags: ['virtues', 'franklin', 'ethics']
  },
  {
    id: 'preset_values_2',
    domainKey: 'values_life_direction',
    title: 'Quarterly North Star & Core Vision Alignment',
    durationMinutes: 35,
    description: 'Revisit your personal manifesto; ensure daily schedules reflect long-term legacy priorities.',
    defaultStartTime: '10:00',
    category: 'capability',
    tags: ['northstar', 'vision', 'integrity']
  },
  {
    id: 'preset_values_3',
    domainKey: 'values_life_direction',
    title: 'Eulogy Exercise & Legacy Perspective',
    durationMinutes: 30,
    description: 'Write about the character and impact you wish to be remembered for; recalibrate current stresses.',
    defaultStartTime: '17:00',
    category: 'capability',
    tags: ['legacy', 'perspective', 'stoic']
  },
  {
    id: 'preset_values_4',
    domainKey: 'values_life_direction',
    title: 'Weekly Integrity & Values Audit',
    durationMinutes: 20,
    description: 'Did my actions this week match my stated principles? Where can I show more courage or humility?',
    defaultStartTime: '19:00',
    category: 'capability',
    tags: ['integrity', 'audit', 'alignment']
  }
];

export function getDomainPresets(domainKey: TransformationDomainKey): DomainActionPreset[] {
  return DOMAIN_ACTION_PRESETS.filter(p => p.domainKey === domainKey);
}

// ==========================================
// 9. DYNAMIC DOMAIN VITALITY ENGINE (Milestone 5)
// ==========================================

export interface DomainVitalityResult {
  score: number; // 0 to 100
  momentumLabel: 'Resting' | 'Sparking' | 'Building Cadence' | 'Active Cadence' | 'Flow State';
  completedBlocksCount: number;
  linkedHabitsCount: number;
  completedHabitsTodayCount: number;
  hasMeasuredBaseline: boolean;
}

export function calculateDomainVitality(
  domain: TransformationDomain,
  state: {
    connectedTimeBlocks?: ConnectedTimeBlock[];
    nodes?: Array<{ id: string; p?: string; nature?: string }>;
    ev?: Array<{ n: string; d: string; c: number }>;
  },
  todayStr: string = DateUtils.todayStr()
): DomainVitalityResult {
  const isBlockFinished = (b: ConnectedTimeBlock) => Boolean(b.isCompleted || b.outcome === 'completed');

  // Find blocks for this domain
  const domainBlocks = (state.connectedTimeBlocks || []).filter(
    b => b.domainId === domain.id || b.linkedDomainId === domain.id || b.linkedEntityId === domain.id
  );
  const completedBlocks = domainBlocks.filter(isBlockFinished);
  const completedBlocksCount = completedBlocks.length;

  // Linked habits
  const linkedHabitIds = domain.habitIds || [];
  const linkedHabitsCount = linkedHabitIds.length;

  // Completed habits today
  const completedHabitsToday = (state.ev || []).filter(
    e => e.d === todayStr && linkedHabitIds.includes(e.n) && e.c > 0
  );
  const completedHabitsTodayCount = completedHabitsToday.length;

  // Baseline status factor
  const hasMeasuredBaseline = domain.baseline.status === 'measured';

  // Base score calculation (positive, encouraging, never punitive)
  let rawScore = 20; // Base score for having the domain defined

  if (hasMeasuredBaseline) rawScore += 20;
  if (linkedHabitsCount > 0) rawScore += 15;
  if (completedHabitsTodayCount > 0) rawScore += Math.min(25, completedHabitsTodayCount * 15);
  if (completedBlocksCount > 0) rawScore += Math.min(25, completedBlocksCount * 10);

  const score = Math.min(100, rawScore);

  let momentumLabel: DomainVitalityResult['momentumLabel'] = 'Resting';
  if (score >= 85) momentumLabel = 'Flow State';
  else if (score >= 65) momentumLabel = 'Active Cadence';
  else if (score >= 45) momentumLabel = 'Building Cadence';
  else if (score >= 30) momentumLabel = 'Sparking';

  return {
    score,
    momentumLabel,
    completedBlocksCount,
    linkedHabitsCount,
    completedHabitsTodayCount,
    hasMeasuredBaseline
  };
}

/**
 * Associates an existing habit node with a transformation domain.
 */
export function linkHabitToDomain(
  domain: TransformationDomain,
  habitId: string
): TransformationDomain {
  const currentHabits = domain.habitIds || [];
  if (currentHabits.includes(habitId)) return domain;
  return {
    ...domain,
    habitIds: [...currentHabits, habitId],
    updatedAt: Date.now()
  };
}

/**
 * Removes a habit node association from a transformation domain.
 */
export function unlinkHabitFromDomain(
  domain: TransformationDomain,
  habitId: string
): TransformationDomain {
  return {
    ...domain,
    habitIds: (domain.habitIds || []).filter(id => id !== habitId),
    updatedAt: Date.now()
  };
}

/**
 * Associates a skill node with a transformation domain.
 */
export function linkSkillToDomain(
  domain: TransformationDomain,
  skillId: string
): TransformationDomain {
  const currentSkills = domain.skillIds || [];
  if (currentSkills.includes(skillId)) return domain;
  return {
    ...domain,
    skillIds: [...currentSkills, skillId],
    updatedAt: Date.now()
  };
}

/**
 * Removes a skill node association from a transformation domain.
 */
export function unlinkSkillFromDomain(
  domain: TransformationDomain,
  skillId: string
): TransformationDomain {
  return {
    ...domain,
    skillIds: (domain.skillIds || []).filter(id => id !== skillId),
    updatedAt: Date.now()
  };
}



