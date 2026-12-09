import { openDB, IDBPDatabase } from 'idb';
import { Preferences } from '@capacitor/preferences';
import { AppState, normalizeLifeSystem } from '../types';
import { SeedData } from '../data/seedData';
import { AppVariantId } from '../config';
import {
  createInitialTransformationDomains,
  timeBlockTaskToConnectedTimeBlock,
  connectedTimeBlockToTimeBlockTask,
  connectedTaskToTimeBlockTask,
} from './relationshipEngine';
import type { ConnectedTask } from '../types/relationships';
import {
  collectReferencedMediaAssets,
  restoreBundledMediaAssets,
} from '../utils/backupMediaPortability';
import { normalizeThemePersonalization } from '../styles/designTokens';
import { DateUtils } from '../utils/dateUtils';
import { normalizePastTimeLogs } from '../utils/timeBlockingEngine';

export const STORAGE_VERSION = 25;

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
      if (typeof window !== 'undefined' && window.localStorage) {
        const raw = window.localStorage.getItem(key) ||
                    window.localStorage.getItem('bloomquest_state_v22') ||
                    window.localStorage.getItem('bloomquest_state_v21') ||
                    window.localStorage.getItem('bloomquest_state_v20') ||
                    window.localStorage.getItem('bloomquest_state_v19');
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
   * Stores a single canonical key per variant and guards against 5MB quota overflow.
   */
  async saveToLayer2(variantId: AppVariantId, state: AppState): Promise<void> {
    const key = this.getStorageKey(variantId);
    const payload: StoredPayload = {
      variantId,
      timestamp: Date.now(),
      version: state.v || STORAGE_VERSION,
      data: state
    };

    let jsonStr = JSON.stringify(payload);
    if (jsonStr.length > 3_500_000) {
      // Strip inline base64 data:image / data:audio payloads in Layer 2 mirror (Layer 1 IndexedDB & mediaStore retain full assets)
      const lightweightJson = JSON.stringify(payload, (_k, val) => {
        if (typeof val === 'string' && val.startsWith('data:') && val.length > 2048) {
          return undefined;
        }
        return val;
      });
      jsonStr = lightweightJson;
    }

    try {
      await Preferences.set({ key, value: jsonStr });
    } catch {
      // ignore
    }

    try {
      if (typeof window !== 'undefined' && window.localStorage) {
        // Purge legacy duplicate mirrors to reclaim quota once migrated
        window.localStorage.removeItem('bloomquest_state_v22');
        window.localStorage.removeItem('bloomquest_state_v20');
        window.localStorage.removeItem('bloomquest_state_v19');
        window.localStorage.removeItem('bloomquest_pre_v22_migration_backup');
        window.localStorage.setItem(key, jsonStr);
      }
    } catch {
      // Quota exhausted on Layer 2 mirror; Layer 1 IndexedDB retains full state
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
   * Export Full Hardware Snapshot for JSON Backup (synchronous AppState snapshot)
   */
  exportBackup(variantId: AppVariantId, state: AppState): string {
    const backup = {
      app: 'SelfCare Hero',
      variantId,
      exportedAt: new Date().toISOString(),
      timestamp: Date.now(),
      version: state.v || STORAGE_VERSION,
      integrityChecksum: this.computeContentChecksum(state),
      state
    };
    return JSON.stringify(backup, null, 2);
  }

  /**
   * Export Full Hardware Snapshot including referenced `media://` icons & sounds
   */
  async exportBackupWithMedia(variantId: AppVariantId, state: AppState): Promise<string> {
    const mediaAssets = await collectReferencedMediaAssets(state);
    const hasMedia = Object.keys(mediaAssets).length > 0;
    const backup = {
      app: 'SelfCare Hero',
      variantId,
      exportedAt: new Date().toISOString(),
      timestamp: Date.now(),
      version: state.v || STORAGE_VERSION,
      integrityChecksum: this.computeContentChecksum(state),
      state,
      ...(hasMedia ? { mediaAssets } : {}),
    };
    return JSON.stringify(backup, null, 2);
  }

  /**
   * Import Full Hardware Snapshot from JSON (with checksum check + media restoration)
   */
  async importBackup(variantId: AppVariantId, jsonStr: string): Promise<AppState> {
    const parsed = JSON.parse(jsonStr);
    let candidateState: AppState = parsed.state || parsed;

    if (!candidateState || !candidateState.v) {
      throw new Error('Invalid backup file: Missing valid AppState signature');
    }

    if (typeof parsed.integrityChecksum === 'string' && parsed.integrityChecksum.trim()) {
      const contentMatch = parsed.integrityChecksum === this.computeContentChecksum(candidateState);
      const legacyMatch = parsed.integrityChecksum === this.computeChecksum(candidateState);
      if (!contentMatch && !legacyMatch) {
        throw new Error('Backup integrity checksum mismatch: file may be corrupted or modified');
      }
    } else if (typeof parsed.checksum === 'string' && parsed.checksum.startsWith('chk_')) {
      const contentMatch = parsed.checksum === this.computeContentChecksum(candidateState);
      if (!contentMatch) {
        throw new Error('Backup integrity checksum mismatch: file may be corrupted or modified');
      }
    }

    if (parsed.mediaAssets && typeof parsed.mediaAssets === 'object') {
      const restoredMedia = await restoreBundledMediaAssets(candidateState, parsed.mediaAssets);
      candidateState = restoredMedia.state;
    }

    this.ensureCompleteSchema(candidateState);

    await Promise.all([
      this.saveToLayer1(variantId, candidateState),
      this.saveToLayer2(variantId, candidateState)
    ]);

    return candidateState;
  }

  private computeContentChecksum(state: AppState): string {
    const str = JSON.stringify(state);
    let hash = 0x811c9dc5;
    for (let i = 0; i < str.length; i++) {
      hash ^= str.charCodeAt(i);
      hash += (hash << 1) + (hash << 4) + (hash << 7) + (hash << 8) + (hash << 24);
    }
    return 'chk_' + (hash >>> 0).toString(16);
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
        state.themePersonalization = normalizeThemePersonalization(undefined);
      } else {
        state.themePersonalization = normalizeThemePersonalization(state.themePersonalization);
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
   * - Backs up pre-v22 snapshot safely in localStorage('bloomquest_pre_v22_migration_backup')
   * - Unifies legacy sch_timeblocking_v1 (array OR { tasks: [...] }) into state.timeBlocks + connectedTimeBlocks/connectedTasks
   * - Removes obsolete sch_timeblocking_v1 key after successful import
   * - Initializes resilience/MVD/frictionLogs & profile fields safely
   * - Ensures multiDayAlarms & advancedReminders have safe deliveryMode defaults
   */
  public migrateToV22(state: AppState): AppState {
    if (!state.v || state.v < 22) {
      const priorVersion = state.v || 0;

      // Save pre-v22 backup snapshot before mutating schema if window.localStorage is available
      try {
        if (typeof window !== 'undefined' && window.localStorage) {
          const snapshotPayload = {
            version: priorVersion,
            timestamp: Date.now(),
            state: JSON.parse(JSON.stringify(state))
          };
          window.localStorage.setItem('bloomquest_pre_v22_migration_backup', JSON.stringify(snapshotPayload));
        }
      } catch (err) {
        console.warn('[Migration v22] Unable to write pre-v22 backup snapshot:', err);
      }

      // Ensure prerequisite v20 & v21 migrations have run
      this.migrateToV21(state);

      if (!Array.isArray(state.timeBlocks)) {
        state.timeBlocks = [];
      }

      // Hydrate timeBlocks from connectedTimeBlocks/connectedTasks if timeBlocks is empty
      const existingBlockMap = new Map(state.timeBlocks.map(tb => [tb.id, tb]));
      for (const cb of state.connectedTimeBlocks || []) {
        if (!existingBlockMap.has(cb.id)) {
          const tb = connectedTimeBlockToTimeBlockTask(cb);
          state.timeBlocks.push(tb);
          existingBlockMap.set(tb.id, tb);
        }
      }
      for (const ct of state.connectedTasks || []) {
        if (ct.isBacklog && !existingBlockMap.has(ct.id)) {
          const tb = connectedTaskToTimeBlockTask(ct);
          state.timeBlocks.push(tb);
          existingBlockMap.set(tb.id, tb);
        }
      }

      // Import and clean up legacy sch_timeblocking_v1 (both array and { tasks: [...] } shapes)
      try {
        if (typeof window !== 'undefined' && window.localStorage) {
          const rawLegacyTb = window.localStorage.getItem('sch_timeblocking_v1');
          if (rawLegacyTb) {
            const parsedLegacy = JSON.parse(rawLegacyTb);
            const legacyList: any[] = Array.isArray(parsedLegacy)
              ? parsedLegacy
              : (parsedLegacy && Array.isArray(parsedLegacy.tasks) ? parsedLegacy.tasks : []);

            for (const item of legacyList) {
              if (!item || !item.id) continue;
              if (!existingBlockMap.has(item.id)) {
                const normalizedTb = {
                  id: item.id,
                  title: item.title || 'Untitled Block',
                  category: item.category || 'deep-work',
                  estimatedDurationMinutes: item.estimatedDurationMinutes || 30,
                  actualDurationMinutes: item.actualDurationMinutes ?? item.estimatedDurationMinutes ?? 30,
                  scheduledTime: item.scheduledTime || '',
                  plannedEndTime: item.plannedEndTime,
                  actualStartTime: item.actualStartTime,
                  actualEndTime: item.actualEndTime,
                  date: item.date || DateUtils.todayStr(),
                  completed: !!item.completed,
                  completedAt: item.completedAt || null,
                  inTimeline: item.inTimeline ?? Boolean(item.scheduledTime),
                  notes: item.notes || '',
                  actualNotes: item.actualNotes || '',
                  outcome: item.outcome,
                  hardAlarmEnabled: Boolean(item.hardAlarmEnabled),
                  reminderEnabled: item.reminderEnabled ?? true,
                  isBuffer: Boolean(item.isBuffer)
                };
                state.timeBlocks.push(normalizedTb);
                existingBlockMap.set(normalizedTb.id, normalizedTb);

                if (normalizedTb.inTimeline && !(state.connectedTimeBlocks || []).some(b => b.id === normalizedTb.id)) {
                  state.connectedTimeBlocks = state.connectedTimeBlocks || [];
                  state.connectedTimeBlocks.push(timeBlockTaskToConnectedTimeBlock(normalizedTb));
                }
              }
            }

            if (parsedLegacy && !Array.isArray(parsedLegacy)) {
              if (Array.isArray(parsedLegacy.unplannedTimeLogs) && (!state.unplannedTimeLogs || state.unplannedTimeLogs.length === 0)) {
                state.unplannedTimeLogs = parsedLegacy.unplannedTimeLogs;
              }
              if (parsedLegacy.daySessions && (!state.timeBlockingDaySessions || Object.keys(state.timeBlockingDaySessions).length === 0)) {
                state.timeBlockingDaySessions = parsedLegacy.daySessions;
              }
            }

            window.localStorage.removeItem('sch_timeblocking_v1');
          }
        }
      } catch (legacyErr) {
        console.warn('[Migration v22] Failed migrating sch_timeblocking_v1:', legacyErr);
      }

      // Initialize v22 Resilience, MVD, Reminder & Profile collections
      if (!Array.isArray(state.frictionLogs)) {
        state.frictionLogs = [];
      }
      if (typeof state.mvdModeEnabled !== 'boolean') {
        state.mvdModeEnabled = Boolean(state.lowEnergyMode);
      }
      if (!Array.isArray(state.mvdEssentialTaskIds) || state.mvdEssentialTaskIds.length === 0) {
        state.mvdEssentialTaskIds = Array.isArray(state.lowEnergyEssentialIds) && state.lowEnergyEssentialIds.length > 0
          ? [...state.lowEnergyEssentialIds]
          : ['w', 'm1', 'j'];
      }
      if (!state.userSettings) {
        state.userSettings = { name: 'Cairn Traveler' };
      }
      if (!state.identityCompass) {
        state.identityCompass = {
          coreStatement: 'I build disciplined, mindful momentum one small win at a time.'
        };
      }
      if (!state.sprintGoal) {
        state.sprintGoal = {
          title: state.activeSprint?.title || '90-Day Mindful Health & Consistency Sprint'
        };
      }
      if (!state.adaptiveReminderSettings) {
        const defaultSettings = SeedData.createInitialState().adaptiveReminderSettings!;
        state.adaptiveReminderSettings = { ...defaultSettings };
      } else {
        if (!state.adaptiveReminderSettings.defaultDeliveryMode) {
          state.adaptiveReminderSettings.defaultDeliveryMode = 'normal';
        }
        if (typeof state.adaptiveReminderSettings.allowHardAlarms !== 'boolean') {
          state.adaptiveReminderSettings.allowHardAlarms = true;
        }
      }
      if (Array.isArray(state.multiDayAlarms)) {
        state.multiDayAlarms.forEach(a => {
          if (!a.deliveryMode) a.deliveryMode = 'normal';
          if (!a.snoozeDurationMinutes) a.snoozeDurationMinutes = 10;
        });
      }

      state.v = 22;
    }

    return state;
  }

  /**
   * Safe, non-destructive migration pipeline to Schema v23 (Things I Learned Knowledge Archive):
   * - Ensures state.learnedItems exists and is populated with SeedData if empty
   * - Preserves all existing user learned items and study topics
   * - Ensures v22 prerequisites are satisfied
   */
  public migrateToV23(state: AppState): AppState {
    if (!state.v || state.v < 23) {
      // 1. Ensure prerequisite v22 migrations have executed
      this.migrateToV22(state);

      // 2. Ensure learnedItems array exists
      if (!state.learnedItems || !Array.isArray(state.learnedItems) || state.learnedItems.length === 0) {
        state.learnedItems = SeedData.getInitialLearnedItems();
      }

      // 3. Update Schema Version
      state.v = 23;
    }

    return state;
  }

  public migrateToV25(state: AppState): AppState {
    if (!state.v || state.v < 23) {
      this.migrateToV23(state);
    }
    const today = DateUtils.todayStr();
    state.unplannedTimeLogs = normalizePastTimeLogs(
      Array.isArray(state.unplannedTimeLogs) ? state.unplannedTimeLogs : [],
      today
    );
    if (!Array.isArray(state.futureHorizonPlans)) {
      state.futureHorizonPlans = state.futureHorizonPlans || [];
    }
    if (state.activeTimeBlockTimer && state.activeTimeBlockTimer.phase === 'ended') {
      state.activeTimeBlockTimer = null;
    }
    state.v = Math.max(state.v || 0, STORAGE_VERSION);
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

    // Run sequential version migrations
    this.migrateToV20(state);
    this.migrateToV21(state);
    this.migrateToV22(state);
    this.migrateToV23(state);
    this.migrateToV25(state);

    // Life Systems extension normalization
    if (!state.systems || !Array.isArray(state.systems)) {
      state.systems = [];
    } else {
      state.systems = state.systems.map(normalizeLifeSystem);
    }

    // Beta Redesign: Feynman Recall attempts array normalization
    if (!state.recallAttempts || !Array.isArray(state.recallAttempts)) {
      state.recallAttempts = [];
    }

    // Ink & Ember preset normalization (preserves user settings & migrates legacy preset IDs idempotently)
    state.themePersonalization = normalizeThemePersonalization(state.themePersonalization);

    return state;
  }
}

export const storagePersistence = new StoragePersistenceService();

export function migrateToV23(state: AppState): AppState {
  return storagePersistence.migrateToV23(state);
}

export async function migrateState(state: AppState): Promise<AppState> {
  return storagePersistence.ensureCompleteSchema(state);
}

