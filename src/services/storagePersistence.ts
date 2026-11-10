import { openDB, IDBPDatabase } from 'idb';
import { Preferences } from '@capacitor/preferences';
import { AppState } from '../types';
import { SeedData } from '../data/seedData';
import { AppVariantId } from '../config';
import {
  createInitialTransformationDomains,
  timeBlockTaskToConnectedTimeBlock,
  connectedTimeBlockToTimeBlockTask,
  connectedTaskToTimeBlockTask,
} from './relationshipEngine';
import type { ConnectedTask } from '../types/relationships';

export const STORAGE_VERSION = 22;
export const CURRENT_SCHEMA_VERSION = 22;

const DB_NAME = 'SelfCareHeroHardwareDB';
const DB_VERSION = 1;
const STORE_NAME = 'hardware_persistence';

interface StoredPayload {
  variantId: string;
  timestamp: number;
  version: number;
  data: AppState;
}

class StoragePersistenceService {
  private dbPromise: Promise<IDBPDatabase> | null = null;
  private saveTimeout: ReturnType<typeof setTimeout> | null = null;

  private getDB(): Promise<IDBPDatabase> {
    if (!this.dbPromise) {
      this.dbPromise = openDB(DB_NAME, DB_VERSION, {
        upgrade(db: IDBPDatabase) {
          if (!db.objectStoreNames.contains(STORE_NAME)) {
            db.createObjectStore(STORE_NAME, { keyPath: 'variantId' });
          }
        }
      });
    }
    return this.dbPromise;
  }

  private getStorageKey(variantId: AppVariantId): string {
    return `selfcare_hero_${variantId}_hardware_state`;
  }

  /**
   * Layer 1: Hardware-backed IndexedDB load
   */
  async loadFromLayer1(variantId: AppVariantId): Promise<AppState | null> {
    try {
      const db = await this.getDB();
      const record = await db.get(STORE_NAME, variantId) as StoredPayload | undefined;
      if (record && record.data && record.data.v) {
        return record.data;
      }
    } catch (err) {
      console.warn('[Persistence Layer 1] IndexedDB read error:', err);
    }
    return null;
  }

  /**
   * Layer 2: SharedPreferences (Capacitor) & LocalStorage mirror
   */
  async loadFromLayer2(variantId: AppVariantId): Promise<AppState | null> {
    const key = this.getStorageKey(variantId);

    // 1. Check Capacitor Preferences (Native SharedPreferences on Android)
    try {
      const { value } = await Preferences.get({ key });
      if (value) {
        const parsed = JSON.parse(value);
        if (parsed && (parsed.data?.v || parsed.v)) {
          return parsed.data || parsed;
        }
      }
    } catch {
      // ignore
    }

    // 2. Check Web LocalStorage (both variant key and canonical keys)
    try {
      if (typeof window !== 'undefined') {
        const raw = localStorage.getItem(key) ||
                    localStorage.getItem('bloomquest_state_v20') ||
                    localStorage.getItem('bloomquest_state_v19');
        if (raw) {
          const parsed = JSON.parse(raw);
          if (parsed && (parsed.data?.v || parsed.v)) {
            return parsed.data || parsed;
          }
        }
      }
    } catch {
      // ignore
    }

    return null;
  }

  /**
   * Dual-Layer Hardware Load with Self-Healing Cross-Synchronization
   */
  async loadState(variantId: AppVariantId): Promise<AppState> {
    const [layer1State, layer2State] = await Promise.all([
      this.loadFromLayer1(variantId),
      this.loadFromLayer2(variantId)
    ]);

    let resolvedState: AppState | null = null;

    if (layer1State && layer2State) {
      // Both layers intact: Layer 1 (IndexedDB) is primary authority
      resolvedState = layer1State;
    } else if (layer1State && !layer2State) {
      // Layer 2 missing or purged during APK upgrade: Self-heal Layer 2 from Layer 1!
      console.info('[Persistence Self-Heal] Layer 2 missing. Restoring Layer 2 from Layer 1 (IndexedDB)...');
      resolvedState = layer1State;
      await this.saveToLayer2(variantId, layer1State);
    } else if (!layer1State && layer2State) {
      // Layer 1 missing: Self-heal Layer 1 from Layer 2 (Capacitor SharedPreferences / LocalStorage)!
      console.info('[Persistence Self-Heal] Layer 1 missing. Restoring Layer 1 from Layer 2...');
      resolvedState = layer2State;
      await this.saveToLayer1(variantId, layer2State);
    } else {
      // Fresh install: Initialize and seed to both layers
      console.info('[Persistence Init] Initializing fresh state across both persistence layers...');
      const fresh = SeedData.createInitialState();
      resolvedState = fresh;
      await Promise.all([
        this.saveToLayer1(variantId, fresh),
        this.saveToLayer2(variantId, fresh)
      ]);
    }

    // Ensure all seed fields exist and migrate to v20
    const originalVersion = resolvedState.v || 0;
    this.ensureCompleteSchema(resolvedState);

    // If upgraded to v20, auto-persist to both layers immediately
    if (originalVersion < STORAGE_VERSION) {
      console.info(`[Persistence Migration] Auto-persisting upgraded v${STORAGE_VERSION} state...`);
      await Promise.all([
        this.saveToLayer1(variantId, resolvedState),
        this.saveToLayer2(variantId, resolvedState)
      ]);
    }

    return resolvedState;
  }

  /**
   * Save payload to Layer 1 (IndexedDB)
   */
  async saveToLayer1(variantId: AppVariantId, state: AppState): Promise<void> {
    try {
      const db = await this.getDB();
      const payload: StoredPayload = {
        variantId,
        timestamp: Date.now(),
        version: state.v || STORAGE_VERSION,
        data: state
      };
      await db.put(STORE_NAME, payload);
    } catch (err) {
      console.warn('[Persistence Layer 1] IndexedDB write error:', err);
    }
  }

  /**
   * Save payload to Layer 2 (Capacitor Preferences & LocalStorage)
   */
  async saveToLayer2(variantId: AppVariantId, state: AppState): Promise<void> {
    const key = this.getStorageKey(variantId);
    const payload: StoredPayload = {
      variantId,
      timestamp: Date.now(),
      version: state.v || STORAGE_VERSION,
      data: state
    };
    const jsonStr = JSON.stringify(payload);

    try {
      await Preferences.set({ key, value: jsonStr });
    } catch {
      // ignore
    }

    try {
      if (typeof window !== 'undefined') {
        localStorage.setItem(key, jsonStr);
        // Sync canonical storage keys for maximum forward and backward compatibility
        localStorage.setItem('bloomquest_state_v22', JSON.stringify(state));
        localStorage.setItem('bloomquest_state_v20', JSON.stringify(state));
        localStorage.setItem('bloomquest_state_v19', JSON.stringify(state));
      }
    } catch {
      // ignore
    }
  }

  /**
   * Debounced Dual-Layer Hardware Write
   */
  persistState(variantId: AppVariantId, state: AppState): void {
    if (this.saveTimeout) {
      clearTimeout(this.saveTimeout);
    }

    this.saveTimeout = setTimeout(async () => {
      await Promise.all([
        this.saveToLayer1(variantId, state),
        this.saveToLayer2(variantId, state)
      ]);
    }, 120);
  }

  /**
   * Export Full Hardware Snapshot for JSON Backup
   */
  exportBackup(variantId: AppVariantId, state: AppState): string {
    const backup = {
      app: 'SelfCare Hero',
      variantId,
      exportedAt: new Date().toISOString(),
      timestamp: Date.now(),
      version: state.v || STORAGE_VERSION,
      integrityChecksum: this.computeChecksum(state),
      state
    };
    return JSON.stringify(backup, null, 2);
  }

  /**
   * Import Full Hardware Snapshot from JSON
   */
  async importBackup(variantId: AppVariantId, jsonStr: string): Promise<AppState> {
    const parsed = JSON.parse(jsonStr);
    const candidateState: AppState = parsed.state || parsed;

    if (!candidateState || !candidateState.v) {
      throw new Error('Invalid backup file: Missing valid AppState signature');
    }

    this.ensureCompleteSchema(candidateState);

    await Promise.all([
      this.saveToLayer1(variantId, candidateState),
      this.saveToLayer2(variantId, candidateState)
    ]);

    return candidateState;
  }

  private computeChecksum(state: AppState): string {
    const sample = `${state.v}_${(state.nodes || []).length}_${(state.ev || []).length}_${(state.urges || []).length}_${(state.jr || []).length}_${(state.connectedDomains || []).length}_${(state.connectedTasks || []).length}`;
    let hash = 0;
    for (let i = 0; i < sample.length; i++) {
      hash = ((hash << 5) - hash) + sample.charCodeAt(i);
      hash |= 0;
    }
    return Math.abs(hash).toString(16);
  }

  /**
   * Safe, non-destructive migration to Schema Version 20
   * - Populates 14 Canonical Transformation Domains if missing or empty
   * - Safely initializes connectedGoals, connectedTasks, connectedTimeBlocks, transformationCycles, progressEvents
   * - Unifies isolated timeblocking tasks from localStorage('sch_timeblocking_v1')
   * - Preserves all legacy user data (habits, journal, calisthenics, urges, tags) with zero loss
   */
  migrateToV20(state: AppState): AppState {
    if (!state.v || state.v < 20) {
      console.info(`[Migration v20] Upgrading state schema from v${state.v || 0} to v20...`);

      // 1. Ensure 14 Canonical Transformation Domains
      if (!state.connectedDomains || !Array.isArray(state.connectedDomains) || state.connectedDomains.length === 0) {
        state.connectedDomains = createInitialTransformationDomains();
      }

      // 2. Ensure Connected Entity Arrays
      if (!state.connectedGoals || !Array.isArray(state.connectedGoals)) {
        state.connectedGoals = [];
      }
      if (!state.connectedTasks || !Array.isArray(state.connectedTasks)) {
        state.connectedTasks = [];
      }
      if (!state.connectedTimeBlocks || !Array.isArray(state.connectedTimeBlocks)) {
        state.connectedTimeBlocks = [];
      }
      if (!state.transformationCycles || !Array.isArray(state.transformationCycles)) {
        state.transformationCycles = [];
      }
      if (!state.progressEvents || !Array.isArray(state.progressEvents)) {
        state.progressEvents = [];
      }

      // 3. Unify isolated time-blocking data from localStorage
      try {
        if (typeof window !== 'undefined' && window.localStorage) {
          const rawTB = localStorage.getItem('sch_timeblocking_v1');
          if (rawTB) {
            const parsedTB = JSON.parse(rawTB);
            if (parsedTB && Array.isArray(parsedTB.tasks)) {
              const existingBlockIds = new Set(state.connectedTimeBlocks.map(b => b.id));
              const existingTaskIds = new Set(state.connectedTasks.map(t => t.id));

              for (const tbTask of parsedTB.tasks) {
                if (!tbTask || !tbTask.id) continue;

                if (!existingBlockIds.has(tbTask.id)) {
                  const connectedBlock = timeBlockTaskToConnectedTimeBlock(tbTask);
                  state.connectedTimeBlocks.push(connectedBlock);
                  existingBlockIds.add(tbTask.id);
                }

                if (!existingTaskIds.has(tbTask.id)) {
                  let pillar: import('../types/relationships').TaskPillar = 'build';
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

                  const connectedTask: ConnectedTask = {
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
                    actualDurationMinutes: tbTask.actualDurationMinutes || tbTask.estimatedDurationMinutes || 30,
                    scheduledDate: tbTask.date || null,
                    timeBlockId: tbTask.inTimeline ? tbTask.id : null,
                    tags: tbTask.category ? [tbTask.category] : [],
                    notes: tbTask.notes || '',
                    isBacklog: !tbTask.inTimeline,
                    createdAt: Date.now(),
                    updatedAt: Date.now(),
                    completedAt: tbTask.completed ? (tbTask.completedAt ? new Date(tbTask.completedAt).getTime() : Date.now()) : null,
                  };
                  state.connectedTasks.push(connectedTask);
                  existingTaskIds.add(tbTask.id);
                }
              }
            }
          }
        }
      } catch (tbErr) {
        console.warn('[Migration v20] Failed to import isolated timeblocking tasks:', tbErr);
      }

      // 4. Update Schema Version
      state.v = 20;
    }

    return state;
  }

  /**
   * Safe, non-destructive migration pipeline to Schema v21 (Next-Phase Master Extensions):
   * - Universal quiet hour schedules (night sleep, afternoon rest, work focus)
   * - Advanced multi-level reminder queue
   * - Things I Want To Do & Research exploration items
   * - Centralized theme personalization settings
   * - Workout preparation & interval timer config
   * - Hierarchical goal milestones & compounding metrics
   */
  public migrateToV21(state: AppState): AppState {
    if (!state.v || state.v < 21) {
      console.log('[Migration v21] Upgrading state schema to v21 (Next-Phase Master Architecture)...');

      // 1. Ensure v20 prerequisite collections
      this.migrateToV20(state);

      // 2. Default Quiet-Hour Schedules (Overnight Sleep & Afternoon Rest)
      if (!state.quietHourSchedules || !Array.isArray(state.quietHourSchedules) || state.quietHourSchedules.length === 0) {
        state.quietHourSchedules = [
          {
            id: 'quiet_overnight',
            name: 'Overnight Sleep',
            daysOfWeek: [0, 1, 2, 3, 4, 5, 6],
            startTime: '23:00',
            endTime: '07:00',
            enabled: true,
            allowedAlertLevels: ['high_priority'],
            allowedCategories: ['emergency']
          },
          {
            id: 'quiet_afternoon_rest',
            name: 'Afternoon Recharge',
            daysOfWeek: [1, 2, 3, 4, 5],
            startTime: '14:00',
            endTime: '15:00',
            enabled: false,
            allowedAlertLevels: ['strong', 'persistent', 'high_priority'],
            allowedCategories: ['workout', 'emergency']
          }
        ];
      }

      // 3. Advanced Reminders
      if (!state.advancedReminders || !Array.isArray(state.advancedReminders)) {
        state.advancedReminders = [];
      } else {
        // Safe migration: default existing reminders without deliveryMode to 'normal'
        state.advancedReminders.forEach(r => {
          if (!r.deliveryMode) {
            r.deliveryMode = 'normal';
          }
          if (!r.snoozeDurationMinutes) {
            r.snoozeDurationMinutes = 10;
          }
        });
      }

      // 4. Things I Want To Do & Research Items
      if (!state.explorationItems || !Array.isArray(state.explorationItems)) {
        state.explorationItems = [
          {
            id: 'expl_1',
            title: 'Hike Pacific Crest Trail Section',
            description: 'Backpack a 3-day scenic section with lightweight gear.',
            type: 'activity',
            tagIds: [],
            motivation: 'Build outdoor resilience, disconnect from screens, and test trail endurance.',
            notes: 'Research permit requirements and water sources along the trail.',
            researchQuestions: [
              { id: 'rq_1', question: 'Which wilderness permits are required for the Northern section?', answer: 'Permit application opens in early spring via PCTA.', resolved: true },
              { id: 'rq_2', question: 'What is the ideal base pack weight for a 3-day window?', answer: 'Under 14 lbs base weight excluding food/water.', resolved: true }
            ],
            savedResources: [
              { title: 'PCTA Official Trail Guide', url: 'https://www.pcta.org' }
            ],
            estimatedCost: 180,
            budgetCurrency: 'USD',
            timeEstimateMinutes: 4320,
            priority: 'high',
            status: 'researching',
            createdTaskIds: [],
            subtasks: [
              { id: 'st_1', title: 'Pack ultralight shelter and sleeping quilt', completed: false },
              { id: 'st_2', title: 'Calculate daily caloric and hydration needs', completed: false }
            ],
            createdAt: Date.now(),
            updatedAt: Date.now()
          }
        ];
      }

      // 5. Theme Personalization & Interface Style Settings
      if (!state.themePersonalization) {
        state.themePersonalization = {
          activePreset: 'modern_glass',
          layoutDensity: 'comfortable',
          accentColor: '#87A96B',
          borderRadiusFactor: 1.0,
          reducedMotion: false,
          screenOverrides: {}
        };
      }

      // 6. Workout Preparation & Interval Timer Config
      if (!state.workoutTimerConfig) {
        state.workoutTimerConfig = {
          preparationSeconds: 15,
          warmupSeconds: 180,
          workSeconds: 45,
          restSeconds: 60,
          setsCount: 3,
          roundsCount: 3,
          cooldownSeconds: 120,
          audioCues: {
            prepStart: 'chime',
            prepEnd: 'whistle',
            countdownThreeTwoOne: true,
            workStartWhistle: true,
            restChime: true
          }
        };
      }

      // 7. Compounding Metrics & Hierarchical Milestones
      if (!state.compoundingMetrics || !Array.isArray(state.compoundingMetrics)) {
        state.compoundingMetrics = [];
      }
      if (!state.hierarchicalMilestones || !Array.isArray(state.hierarchicalMilestones)) {
        state.hierarchicalMilestones = [];
      }

      // 8. Update Schema Version
      state.v = 21;
    }

    return state;
  }

  /**
   * Safe, non-destructive migration pipeline to Schema v22:
   * - Unified Time Block Storage: migrates isolated localStorage('sch_timeblocking_v1') into state.timeBlocks
   * - Automatic pre-migration backup snapshot saved to localStorage('bloomquest_pre_v22_migration_backup')
   * - Resilience & Friction fields initialization (frictionLogs, mvdModeEnabled, mvdEssentialTaskIds)
   */
  public migrateToV22(state: AppState): AppState {
    if (!state.v || state.v < 22) {
      console.log('[Migration v22] Migrating Time Blocks from LocalStorage to AppState...');

      // 1. Ensure v21 prerequisite collections
      this.migrateToV21(state);

      const getStorage = () => {
        if (typeof window !== 'undefined' && window.localStorage) return window.localStorage;
        if (typeof localStorage !== 'undefined') return localStorage;
        return null;
      };
      const storage = getStorage();

      // 2. Create automatic backup snapshot before migration
      try {
        if (storage) {
          const backupPayload = {
            version: 21,
            timestamp: Date.now(),
            state: JSON.parse(JSON.stringify(state)),
            migrationNote: 'Auto-backup before v22 time block migration'
          };
          storage.setItem('bloomquest_pre_v22_migration_backup', JSON.stringify(backupPayload));
          console.log('[Migration v22] Created pre-migration backup snapshot');
        }
      } catch (backupError) {
        console.warn('[Migration v22] Failed to create backup snapshot:', backupError);
      }

      // 3. Migrate legacy localStorage sch_timeblocking_v1
      try {
        if (storage) {
          const legacyTB = storage.getItem('sch_timeblocking_v1');

          if (legacyTB) {
            const parsedTB = JSON.parse(legacyTB);
            const blocksList = Array.isArray(parsedTB)
              ? parsedTB
              : (parsedTB && Array.isArray(parsedTB.tasks) ? parsedTB.tasks : null);

            if (blocksList) {
              const existingIds = new Set((state.timeBlocks || []).map(b => b.id));
              const newBlocks = blocksList.map((block: any) => ({
                id: block.id || (typeof crypto !== 'undefined' && crypto.randomUUID ? crypto.randomUUID() : `tb_${Date.now()}_${Math.random().toString(36).substring(2, 7)}`),
                title: block.title || 'Untitled Block',
                category: block.category || 'general',
                scheduledTime: block.scheduledTime || '00:00',
                plannedEndTime: block.plannedEndTime || '00:00',
                estimatedDurationMinutes: block.estimatedDurationMinutes || 30,
                actualDurationMinutes: block.actualDurationMinutes || 0,
                actualStartTime: block.actualStartTime,
                actualEndTime: block.actualEndTime,
                date: block.date || new Date().toISOString().split('T')[0],
                completed: !!block.completed,
                completedAt: block.completedAt,
                inTimeline: block.inTimeline !== undefined ? block.inTimeline : true,
                outcome: block.outcome,
                notes: block.notes || '',
                actualNotes: block.actualNotes,
                hardAlarmEnabled: block.hardAlarmEnabled || false,
                reminderEnabled: block.reminderEnabled !== undefined ? block.reminderEnabled : true,
                orderInSeries: block.orderInSeries,
                seriesTotalBlocks: block.seriesTotalBlocks,
                parentId: block.parentId || null,
                createdAt: block.createdAt || Date.now(),
                updatedAt: block.updatedAt || Date.now(),
                tags: Array.isArray(block.tags) ? block.tags : (block.category ? [block.category] : [])
              }));

              state.timeBlocks = state.timeBlocks || [];
              for (const b of newBlocks) {
                if (!existingIds.has(b.id)) {
                  state.timeBlocks.push(b);
                  existingIds.add(b.id);
                }
              }

              console.log(`[Migration v22] Migrated ${state.timeBlocks.length} time blocks`);

              // Safely remove old key after successful parse
              storage.removeItem('sch_timeblocking_v1');
              console.log('[Migration v22] Removed legacy localStorage key');
            } else {
              console.warn('[Migration v22] Legacy time block data is not an array, skipping migration');
              state.timeBlocks = state.timeBlocks || [];
            }
          } else {
            console.log('[Migration v22] No legacy time block data found, initializing empty array');
            state.timeBlocks = state.timeBlocks || [];
          }
        } else {
          state.timeBlocks = state.timeBlocks || [];
        }

        // Initialize new resilience fields
        state.frictionLogs = state.frictionLogs || [];
        state.mvdModeEnabled = state.mvdModeEnabled || false;
        state.mvdEssentialTaskIds = state.mvdEssentialTaskIds || ['w', 'm1', 'j'];

        state.v = 22;
        console.log('[Migration v22] Migration successful');

      } catch (e) {
        console.error('[Migration v22] Time Block migration failed:', e);
        state.timeBlocks = state.timeBlocks || []; // Fallback to empty array
        state.frictionLogs = state.frictionLogs || [];
        state.mvdModeEnabled = state.mvdModeEnabled || false;
        state.mvdEssentialTaskIds = state.mvdEssentialTaskIds || ['w', 'm1', 'j'];
        state.v = 22; // Bump version anyway to prevent infinite migration loop
      }
    }

    return state;
  }

  public ensureCompleteSchema(state: AppState): AppState {
    if (!state.roadmapGoals) state.roadmapGoals = SeedData.getInitialRoadmapGoals();
    if (!state.roadmapSteps) state.roadmapSteps = SeedData.getInitialRoadmapSteps();
    if (!state.roadmapTags) state.roadmapTags = SeedData.getInitialRoadmapTags();
    if (!state.measurableTargets) state.measurableTargets = SeedData.getInitialMeasurableTargets();
    if (!state.activityRecords) state.activityRecords = SeedData.getInitialActivityRecords();
    if (!state.sharedTags) state.sharedTags = SeedData.getInitialSharedTags();
    if (!state.exerciseLibrary) state.exerciseLibrary = SeedData.getInitialExerciseLibrary();
    if (!state.workoutTemplates) state.workoutTemplates = SeedData.getInitialWorkoutTemplates();
    if (!state.workoutSessions) state.workoutSessions = SeedData.getInitialWorkoutSessions();
    if (!state.readingSessions) state.readingSessions = SeedData.getInitialReadingSessions();
    if (!state.screenTimeApps) state.screenTimeApps = SeedData.getInitialScreenTimeApps();
    if (!state.screenTimeSessions) state.screenTimeSessions = SeedData.getInitialScreenTimeSessions();
    if (!state.impactDeeds) state.impactDeeds = SeedData.getInitialImpactDeeds();
    if (!state.relationshipContacts) state.relationshipContacts = SeedData.getInitialRelationshipContacts();

    // Run version migrations
    this.migrateToV20(state);
    this.migrateToV21(state);
    this.migrateToV22(state);

    return state;
  }
}

export const storagePersistence = new StoragePersistenceService();

export const migrateState = async (rawState: any): Promise<AppState> => {
  const service = new StoragePersistenceService();
  return service.migrateToV22(service.ensureCompleteSchema(rawState as AppState));
};
