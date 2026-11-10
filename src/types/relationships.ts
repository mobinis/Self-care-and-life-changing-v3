/**
 * BloomQuest — Canonical Interconnected Relational Schema
 * 
 * Defines the shared entity graph connecting:
 * - 14 Transformation Domains (Looks & Life Maxing)
 * - Goals & Projects
 * - Skills & Sub-skills (Radial Tree & Active Recall)
 * - Habits & Routines (Implementation Anchors)
 * - Tasks & Actions (Checklists & Schedulable Items)
 * - Time Blocks & Focus Sessions
 * - Progress Events (Heatmaps, Analytics & XP)
 * 
 * Authority: BloomQuest Canonical Specification Sections 3, 4, 5
 * Milestone 2 — Task BQ-005
 */

// ==========================================
// 1. TRANSFORMATION DOMAINS (14 CANONICAL DOMAINS)
// ==========================================

export type TransformationDomainKey =
  | 'appearance_grooming'        // 1. Appearance and grooming
  | 'fitness_movement'           // 2. Fitness and movement
  | 'posture_body_language'      // 3. Posture and body language
  | 'nutrition_hydration'        // 4. Nutrition and hydration
  | 'sleep_recovery'             // 5. Sleep and recovery
  | 'communication'              // 6. Communication
  | 'social_confidence'          // 7. Social confidence and relationships
  | 'emotional_wellbeing'        // 8. Emotional wellbeing
  | 'knowledge_learning'         // 9. Knowledge and learning
  | 'career_earning'             // 10. Career and earning capability
  | 'financial_capability'       // 11. Financial capability
  | 'lifestyle_environment'      // 12. Lifestyle and environment
  | 'digital_presence'           // 13. Digital presence and reputation
  | 'values_life_direction';     // 14. Values and life direction

export type BaselineStatus = 'measured' | 'not_measured' | 'prefer_not_to_say';

export interface DomainBaseline {
  status: BaselineStatus;
  metricLabel?: string;
  currentValue?: string | number;
  targetValue?: string | number;
  qualitativeNotes?: string;
  lastAssessedDate?: string; // YYYY-MM-DD
}

export interface TransformationDomain {
  id: string; // e.g. "domain_sleep_recovery"
  key: TransformationDomainKey;
  name: string;
  icon: string;
  color: string;
  accentHex: string;
  vision: string;
  desiredOutcome: string;
  whyItMatters: string;
  baseline: DomainBaseline;
  goalIds: string[];
  habitIds: string[];
  skillIds: string[];
  taskIds: string[];
  timeBlockIds?: string[];
  tags: string[];
  notes?: string;
  isCustom?: boolean;
  isArchived?: boolean;
  isActive?: boolean;
  createdAt: number;
  updatedAt: number;
}

// ==========================================
// 2. CONNECTED GOALS & MILESTONES
// ==========================================

export type GoalPriority = 'low' | 'medium' | 'high' | 'critical';
export type GoalStatus = 'active' | 'in_progress' | 'paused' | 'completed' | 'archived';

export interface GoalMilestone {
  id: string;
  title: string;
  isCompleted: boolean;
  targetDate?: string | null; // YYYY-MM-DD
  completedAt?: number | null;
  notes?: string;
}

export interface ConnectedGoal {
  id: string;
  domainId?: string | null;     // Optional parent TransformationDomain ID
  parentGoalId?: string | null; // For hierarchical sub-goals
  title: string;
  description: string;
  priority: GoalPriority;
  status: GoalStatus;
  skillIds: string[];           // Linked skill nodes
  taskIds: string[];            // Linked executable tasks
  habitIds: string[];           // Linked repeating habits
  subGoalIds?: string[];        // Nested child goals
  milestones: GoalMilestone[];
  targetDate?: string | null;   // YYYY-MM-DD
  completedAt?: number | null;
  progressPercent: number;      // 0 to 100 calculated from milestones/tasks/habits
  tags: string[];
  notes?: string;
  createdAt: number;
  updatedAt: number;
}

// ==========================================
// 3. CONNECTED TASKS & ACTIONS
// ==========================================

export type TaskPillar = 'learn' | 'build' | 'body';
export type TaskPriority = 'low' | 'medium' | 'high' | 'critical';
export type TaskStatus = 'todo' | 'in_progress' | 'done' | 'archived';

export interface TaskChecklistItem {
  id: string;
  text: string;
  completed: boolean;
  completedAt?: number | null;
}

export interface ConnectedTask {
  id: string;
  title: string;
  description?: string;
  goalId?: string | null;       // Linked parent goal
  skillId?: string | null;      // Linked skill node
  domainId?: string | null;     // Linked transformation domain
  pillar: TaskPillar;
  priority: TaskPriority;
  status: TaskStatus;
  checklist: TaskChecklistItem[];
  estimatedDurationMinutes: number;
  actualDurationMinutes?: number;
  scheduledDate?: string | null; // YYYY-MM-DD
  timeBlockId?: string | null;   // Linked time block (reference only)
  tags: string[];
  notes?: string;
  isBacklog: boolean;           // True if unscheduled in backlog pool
  createdAt: number;
  updatedAt: number;
  completedAt?: number | null;
}

// ==========================================
// 4. CONNECTED TIME BLOCKS & FOCUS SESSIONS
// ==========================================

export type LinkedEntityType =
  | 'task'
  | 'habit'
  | 'skill'
  | 'domain'
  | 'workout'
  | 'reading'
  | 'standalone'
  | 'goal'
  | 'step';

export type TimeBlockDesignation = 'fixed' | 'flexible' | 'protected';

export type TimeBlockOutcome =
  | 'scheduled'
  | 'in_progress'
  | 'completed'
  | 'partly_done'
  | 'interrupted'
  | 'skipped'
  | 'rescheduled';

export interface ConnectedTimeBlock {
  id: string;
  date: string;                  // YYYY-MM-DD
  startTime: string;             // e.g. "09:00"
  endTime: string;               // e.g. "10:30"
  estimatedDurationMinutes: number;
  actualDurationMinutes?: number;
  durationMinutes?: number;
  isCompleted?: boolean;
  linkedEntityType: LinkedEntityType;
  linkedEntityId?: string | null; // ID of linked Task, Habit, Skill, etc.
  linkedSkillId?: string;
  linkedGoalId?: string;
  linkedDomainId?: string;
  domainId?: string;
  title: string;
  category: string;              // e.g. "deep-work", "admin", "fitness", "recovery"
  tags: string[];
  priority: TaskPriority;
  designation: TimeBlockDesignation;
  bufferMinutes?: number;        // Optional transition buffer after block (e.g. 10m)
  outcome: TimeBlockOutcome;
  outcomeReflection?: string;
  nextAction?: string;
  checklist: TaskChecklistItem[];
  allocatedTaskIds?: string[];   // Milestone 13: Nested tasks allocated within block
  reminderEnabled?: boolean;
  hardAlarmEnabled?: boolean;
  notes?: string;
  createdAt: number;
  updatedAt: number;
}

// ==========================================
// 5. TRANSFORMATION CYCLES
// ==========================================

export type TransformationCycleDuration = 7 | 30 | 60 | 90 | 'custom';
export type CycleStatus = 'active' | 'paused' | 'completed' | 'abandoned';
export type CycleCompletionChoice = 'continue' | 'change' | 'pause' | 'finish';

export interface TransformationCycle {
  id: string;
  domainIds: string[];           // Chosen focus domains (typically 1 to 3)
  priorityGoalIds: string[];     // Targeted goals for this cycle
  cycleDuration: TransformationCycleDuration;
  customDays?: number;
  startDate: string;             // YYYY-MM-DD
  endDate: string;               // YYYY-MM-DD
  status: CycleStatus;
  weeklyActionIds: string[];
  reflectionNotes?: string;
  completionChoice?: CycleCompletionChoice;
  createdAt: number;
  updatedAt: number;
}

// ==========================================
// 6. STANDARDIZED PROGRESS EVENTS
// ==========================================

export interface ProgressEventRecord {
  id: string;
  timestamp: number;
  date: string;                  // YYYY-MM-DD
  sourceEntityType: LinkedEntityType;
  sourceEntityId: string;
  pillar: TaskPillar;
  xpEarned: number;
  coinsEarned?: number;
  metadata?: Record<string, unknown>;
}

// ==========================================
// 7. ENTITY LINKAGE REFERENCE HELPER
// ==========================================

export interface EntityLinkReference {
  entityType: LinkedEntityType;
  entityId: string;
  entityTitle: string;
  domainId?: string | null;
  goalId?: string | null;
}
