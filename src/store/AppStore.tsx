import React, { createContext, useCallback, useContext, useEffect, useRef, useState } from 'react';
import { createSeedState } from '../data/seedState';
import {
  normalizeReminderTime,
  splitTimeBlockPure,
} from '../engines/actionValidationEngine';
import {
  applyHabitLoggedCascade,
  applyLifeSystemLoggedCascade,
  applyTimeBlockCompletedCascade,
  appendEcosystemRipple,
  evaluateAndSaveWorkoutSession,
} from '../engines/ecosystemCascadeEngine';
import {
  evaluateFeynmanCalibration,
} from '../engines/feynmanAndSm2Engine';
import {
  advanceWeeklyQuests,
  applyPacedReward,
  applyVideoWatchProgress,
  claimWeeklyQuest,
  createHabitContract,
  redeemRewardStoreItem,
  useRestDayShield,
} from '../engines/gamificationEngine';
import {
  addChildNode as mmAddChildNode,
  archiveNodeSubtree as mmArchiveNodeSubtree,
  createMindMapRelationship as mmCreateRel,
  createRootPillar as mmCreateRootPillar,
  deleteNodeSubtree as mmDeleteSubtree,
  moveNodeToParent as mmMoveNode,
  reorderSibling as mmReorderSibling,
} from '../engines/mindMapEngine';
import {
  addDays,
  applySm2Review,
  autoSlotBestWindow,
  calculateEndTime,
  resolveDurationForScope,
  todayStr,
} from '../engines/scienceAndSky';
import {
  loadPersistedSnapshotWithGuard,
  parseSafeNumberInput,
  sanitizeImportedSnapshot,
} from '../engines/stateSanitizer';
import {
  addOpportunityEvidence,
  attemptSetVentureStatus,
  convertWonLeadToDelivery,
  createLinkedMoneyRoadmapGoal,
  deleteDeliveryPreservingLedger,
  deleteOpportunityEvidence,
  deleteVenturePreservingLedger,
  evaluateMoneyExercise,
  logCommitmentAsTransaction,
  logDeliveryFeeToLedger,
  normalizeCurrencyCode,
  sanitizeMoneyPillarState,
  sanitizeOpportunityEvidence,
  saveMoneyConceptToRecall,
  saveProgrammeRetro,
  scheduleMoneyTimeBlockInAppState,
  toggleProgrammeMilestone,
  updateOpportunityEvidence,
  validateOpportunityEvidenceRecord,
  type MoneyWipTransitionResult,
} from '../engines/moneyPillarEngine';
import {
  findWholeLifeDomain,
  findWholeLifeLesson,
} from '../engines/wholeLifeCatalog';
import {
  evaluateWholeLifeExercise,
  incrementWholeLifePracticalAction,
  sanitizeWholeLifeProgressState,
  toggleWholeLifeLessonCompletion,
} from '../engines/wholeLifeEngine';
import {
  acceptClassificationSuggestion,
  confirmUserClassification,
  markSourceAvailability,
  reclassifyPendingResources,
  rejectClassificationSuggestion,
  unlinkEntityFromResource,
} from '../engines/curatedResourceClassifier';
import {
  addOpenQuestionToPack,
  addResourceToPack,
  linkEntityToResource,
  removeResourceFromPack,
  updatePackClaimStatus,
  updateResourceMetadata,
  type ResourceMetadataPatch,
} from '../engines/researchDiscoveryEngine';
import {
  addTimestampNoteToProgress,
  applyNonDestructiveClxImport,
  createDefaultClxLibraryState,
  exportClxPackageJson,
  getEmptyPackageProgress,
  sanitizeClxLibraryState,
  validateClxPackageJson,
} from '../engines/clxLearningEngine';
import {
  CXEXT_STUDIO_TEMPLATES,
  createDefaultCxextPlatformState,
  evaluateCxextAction,
  instantiateExtensionFromManifest,
  sanitizeCxextPlatformState,
  validateCxextManifest,
  type CxextEvalResult,
} from '../engines/cxextPlatformEngine';
import {
  archiveResource,
  createDefaultCuratedLibraryState,
  mergeResources,
  restoreDeletedResource,
  sanitizeCuratedLibraryState,
  softDeleteResource,
} from '../engines/curatedResourceEngine';
import {
  commitStagedImport,
  type CommitImportOptions,
  type CommitImportResult,
  type ImportStagePreview,
} from '../engines/curatedResourceImportEngine';
import type { ClxImportDiff } from '../types';
import type {
  AntiGoalItem,
  AppState,
  BlockScopeVariant,
  BookResource,
  CalisthenicsExercise,
  FeynmanAttempt,
  JournalEntry,
  LayoutDensityId,
  LifeSystem,
  MeasurableTarget,
  MoneyAccountKind,
  MoneyContentStage,
  MoneyDeliveryStatus,
  MoneyFinanceScope,
  MoneyForecastInputs,
  MoneyLeadStage,
  MoneyMilestone,
  MoneyOpportunityEvidence,
  MoneyOpportunityScorecard,
  MoneyPillarState,
  MoneyTabId,
  MoneyTxDirection,
  MoneyTxStatus,
  MoneyUnitEconomicsInputs,
  MoneyVentureModelKind,
  MoneyVentureStatus,
  NodeItem,
  OfflinePluginItem,
  QuietHoursConfig,
  RewardStoreItem,
  RoadmapGoal,
  ThemePresetId,
  TimeBlockEnergy,
  TimeBlockTask,
  TransformationCycle,
  UnplannedTimeLog,
  VideoCourseItem,
  WorkoutExerciseLog,
  WorkoutRoutineTemplate,
} from '../types';

const STORAGE_KEY = 'cairn_unified_state_v28';

interface MindMapSnapshot {
  nodes: NodeItem[];
  habitStacks: AppState['habitStacks'];
  label: string;
}

interface AppContextValue {
  state: AppState;
  toast: string | null;
  dismissToast: () => void;
  showToast: (msg: string) => void;
  mindMapUndoCount: number;
  canUndoEcosystem: boolean;
  undoEcosystemSnapshot: () => void;
  setThemePersonalization: (patch: Partial<AppState['themePersonalization']>) => void;
  updateCircadianConfig: (patch: Partial<AppState['circadianConfig']>) => void;
  toggleLowEnergyMode: () => void;
  toggleMvdMode: () => void;
  updateProfileSettings: (patch: {
    profileName?: string;
    coreStatement?: string;
    sprintTitle?: string;
    pinLockEnabled?: boolean;
    lockReviews?: boolean;
  }) => void;

  // Habits & Practices
  logHabit: (habitId: string) => void;
  addHabit: (name: string, pillar: string, anchorCue?: string, isEssentialMvd?: boolean) => void;

  // Mind Map Studio (Native-parity CRUD + Hierarchy + Cross-links + Undo)
  addMindMapNode: (name: string, parentId: string, nature: NodeItem['nature'], emoji?: string) => void;
  createMindMapRootPillar: (title: string, emoji: string, colorHex: string, whyLearn?: string) => { ok: boolean; error?: string };
  addMindMapChildNode: (
    parentId: string,
    title: string,
    nature: NodeItem['nature'],
    emoji: string,
    opts?: { whyLearn?: string; ifThenAnchor?: string; importance?: NodeItem['importance']; dailyGoal?: number }
  ) => { ok: boolean; error?: string };
  updateMindMapNodeDetails: (
    nodeId: string,
    patch: Partial<Pick<NodeItem, 'n' | 'e' | 'nature' | 'masteryStage' | 'masteryLevel' | 'importance' | 'routineTime' | 'anchorCue' | 'ifThenAnchor' | 'whyLearn' | 'lifeBenefits' | 'note' | 'color' | 'g'>>
  ) => void;
  moveMindMapNode: (nodeId: string, newParentId: string) => { ok: boolean; error?: string };
  reorderMindMapSibling: (nodeId: string, direction: 'up' | 'down') => void;
  createMindMapRelationship: (sourceId: string, targetId: string, label: string) => { ok: boolean; error?: string };
  removeMindMapRelationship: (linkId: string) => void;
  archiveMindMapSubtree: (nodeId: string, archived: boolean) => void;
  deleteMindMapSubtree: (nodeId: string) => void;
  undoLastMindMapChange: () => void;
  promoteNodeToHabit: (nodeId: string) => void;
  addHabitStack: (anchorLabel: string, newBehavior: string, cueTime?: string, domainId?: string) => void;
  deleteHabitStack: (id: string) => void;

  // Time Blocking & Focus Timer
  createTimeBlock: (input: {
    title: string;
    date: string;
    scheduledTime?: string;
    durationMinutes: number;
    category: string;
    energy: TimeBlockEnergy;
    inTimeline: boolean;
    woopObstacle?: string;
    woopPlan?: string;
    linkedEntityType?: TimeBlockTask['linkedEntityType'];
    linkedEntityId?: string;
    linkedSystemId?: string;
  }) => string | null;
  autoSlotBlock: (blockId: string, targetDate?: string) => void;
  updateBlock: (blockId: string, patch: Partial<TimeBlockTask>) => void;
  deleteBlock: (blockId: string) => void;
  switchBlockScope: (blockId: string, scope: BlockScopeVariant) => void;
  splitBlock: (blockId: string) => void;
  shiftBlockDate: (blockId: string, targetDate: string) => void;
  toggleBlockComplete: (blockId: string) => void;
  startFocusTimer: (blockId: string) => void;
  pauseResumeFocusTimer: () => void;
  toggleTimerRestMode: () => void;
  stepDownActiveTimer: () => void;
  extendActiveTimer: (extraMinutes: number) => void;
  finishActiveTimer: (outcome: 'completed' | 'partly_done' | 'interrupted', notes?: string) => void;
  cancelActiveTimer: () => void;
  logUnplannedTime: (log: Omit<UnplannedTimeLog, 'id'>) => void;
  performDailyShutdown: (dateStr: string, rolloverToTomorrow: boolean, noteText: string) => void;
  addFutureHorizonPlan: (title: string, startDate: string, startTime?: string, location?: string) => void;
  toggleFutureHorizonPlan: (id: string) => void;

  // Growth & Transformation Hubs
  updateDomainScorecard: (
    domainId: string,
    patch: {
      currentScore: number;
      targetScore: number;
      ifThenCue: string;
      woopObstacle: string;
      vision: string;
      desiredOutcome: string;
    }
  ) => void;
  startTransformationCycle: (domainIds: string[], durationDays: 7 | 30 | 60 | 90, focusCue: string) => void;
  generateCycleActionBundle: (cycleId: string) => void;
  completeTransformationCycle: (cycleId: string, notes: string) => void;
  addCompoundingMetric: (
    title: string,
    unit: string,
    targetValue: number,
    linkedHabitId?: string,
    linkedCategory?: string
  ) => void;
  linkCompoundingHabit: (metricId: string, habitId: string | undefined) => void;
  logCompoundingDelta: (metricId: string, delta: number) => void;
  addExploration: (title: string, description: string, domainKey: string, minutes: number) => void;
  answerExplorationQuestion: (expId: string, qId: string, answer: string) => void;
  launchExplorationMicroPilot: (expId: string) => void;
  commitExplorationToTarget: (expId: string) => void;
  addMeasurableTarget: (
    title: string,
    domainKey: string,
    unit: string,
    targetValue: number,
    direction?: 'increase' | 'decrease'
  ) => void;
  logTargetProgress: (targetId: string, delta: number) => void;
  toggleTargetMilestone: (targetId: string, milestoneId: string) => void;
  addRoadmapGoal: (title: string, domainId: string, horizon: RoadmapGoal['horizon'], why: string) => void;
  toggleRoadmapMilestone: (goalId: string, milestoneId: string) => void;

  // Library (Books & Video Courses)
  logBookPages: (bookId: string, pagesReadDelta: number) => void;
  addBookResource: (title: string, author: string, totalPages: number, domainKey: string, takeaway?: string) => void;
  toggleBookChapter: (bookId: string, chapterId: string) => void;
  addBookChapter: (bookId: string, title: string, summary: string) => void;
  toggleBookFavorite: (bookId: string) => void;
  addBookQuote: (bookId: string, quote: string) => void;
  updateVideoProgress: (videoId: string, watchedSeconds: number) => void;
  addVideoCourse: (title: string, instructor: string, platform: string, durationMinutes: number, domainKey: string) => void;

  // Body & Calisthenics Workout Hub
  logCalisthenicsSet: (exerciseId: string) => void;
  completeWorkoutSession: (input: {
    routineName: string;
    routineId?: string;
    durationMinutes: number;
    overallRpe: number;
    exercises: WorkoutExerciseLog[];
    notes?: string;
  }) => { prs: string[]; summary: string; saved: boolean };
  addExerciseItem: (input: {
    name: string;
    pattern: CalisthenicsExercise['pattern'];
    equipment: string;
    defaultSets: number;
    defaultReps: number;
    defaultWeightKg?: number;
  }) => void;
  addWorkoutTemplate: (input: Omit<WorkoutRoutineTemplate, 'id'>) => void;

  // Digital Wellbeing & Relationships & Impact
  logScreenSession: (appCategory: string, minutes: number, intentional: boolean) => void;
  logRelationshipTouchpoint: (contactId: string, channelUsed?: string, note?: string) => void;
  addRelationshipContact: (name: string, circle: 'family' | 'close_friend' | 'mentor' | 'community', cadenceDays: number, note?: string) => void;
  addGoodDeed: (title: string, recipient: string, notes?: string) => void;

  // Recall & Feynman Studio
  reviewLearnedItem: (itemId: string, quality: number) => void;
  addLearnedItem: (title: string, takeaway: string, prompt: string, answer: string, pillarId: string, category?: string) => void;
  recordFeynmanAttempt: (input: {
    topicId: string;
    modeId: string;
    explanationText: string;
    confidence1to5: number;
    difficulty: FeynmanAttempt['difficulty'];
    missingPieceNote: string;
  }) => ReturnType<typeof evaluateFeynmanCalibration>;

  // Life Systems & Virtues
  logLifeSystemAction: (systemId: string, level: BlockScopeVariant) => void;
  updateSystemStatus: (systemId: string, status: LifeSystem['status'], pausedReason?: string) => void;
  reviewLifeSystem: (systemId: string, effectiveness1to5: number, note: string) => void;
  toggleVirtue: (key: string, date?: string) => void;
  saveVirtueEveningReflection: (reflection: string, date?: string) => void;

  // Journal, Urge Surfing, Anti-Goals, Reminders & Quiet Hours
  saveJournalEntry: (entry: Omit<JournalEntry, 'id' | 'timestamp'>) => void;
  updateJournalEntryFolder: (entryId: string, folder: 'active' | 'archived' | 'trash') => void;
  logUrgeWave: (trigger: string, pre: number, post: number, strategy: string, sensations?: string[]) => void;
  addAntiGoal: (input: Omit<AntiGoalItem, 'id' | 'cleanStreakDays' | 'lastCleanDate' | 'slipsToday'>) => void;
  logAntiGoalCleanDay: (id: string) => void;
  logAntiGoalSlip: (id: string) => void;
  toggleReminder: (id: string) => void;
  addReminder: (title: string, time: string, category: string, hardAlarm: boolean) => boolean;
  updateQuietHours: (patch: Partial<QuietHoursConfig>) => void;

  // Gamification, Reward Store, Quests, Contracts, Routines
  redeemReward: (rewardId: string) => boolean;
  addCustomReward: (title: string, description: string, costCoins: number, category: RewardStoreItem['category'], cooldownHours: number) => void;
  deleteCustomReward: (rewardId: string) => void;
  activateRestDayShield: () => boolean;
  claimQuest: (questId: string) => boolean;
  createContract: (habitId: string, stakedCoins: number, targetDays: number) => boolean;
  setDailyPaceCaps: (softCap: number, hardCap: number) => void;
  completeMorningRoutine: () => void;

  // Plugins & Backups
  togglePluginEnabled: (pluginId: string) => void;
  runOfflinePlugin: (pluginId: string) => void;
  addOfflinePlugin: (name: string, summary: string, slot: OfflinePluginItem['slot'], steps: string[]) => void;
  exportBackupJson: () => string;
  importBackupJson: (raw: string) => { ok: boolean; error?: string };
  resetDemoState: () => void;

  // Money & Venture Pillar
  selectMoneyTab: (tab: MoneyTabId) => void;
  toggleMoneyPrivacyMask: () => void;
  setMoneyPrimaryCurrency: (currencyCode: string) => void;
  setMoneyMaxActiveVentures: (maxActive: number) => void;
  selectMoneyProgramme: (programmeId: string) => void;
  selectMoneyTrackAndLesson: (trackId: string, lessonId?: string) => void;
  selectMoneyVenture: (ventureId: string | null) => void;
  addMoneyAccount: (input: {
    name: string;
    scope: MoneyFinanceScope;
    kind: MoneyAccountKind;
    currencyCode: string;
    openingBalanceMinor: number;
    notes?: string;
  }) => void;
  archiveMoneyAccount: (accountId: string) => void;
  addMoneyTransaction: (input: {
    dateStr: string;
    scope: MoneyFinanceScope;
    direction: MoneyTxDirection;
    status: MoneyTxStatus;
    amountMinor: number;
    currencyCode: string;
    category: string;
    accountId: string | null;
    toAccountId?: string | null;
    ventureId?: string | null;
    deliveryId?: string | null;
    counterparty?: string;
    note?: string;
    isEssential?: boolean;
  }) => void;
  updateMoneyTransaction: (txId: string, patch: {
    dateStr?: string;
    scope: MoneyFinanceScope;
    direction: MoneyTxDirection;
    status: MoneyTxStatus;
    amountMinor: number;
    currencyCode: string;
    category: string;
    accountId: string | null;
    toAccountId?: string | null;
    note?: string;
    isEssential?: boolean;
  }) => void;
  updateMoneyTransactionStatus: (txId: string, status: MoneyTxStatus) => void;
  deleteMoneyTransaction: (txId: string) => void;
  addMoneyCommitment: (input: {
    title: string;
    scope: MoneyFinanceScope;
    direction: MoneyTxDirection;
    amountMinor: number;
    currencyCode: string;
    cadenceDays: number;
    nextDueDateStr: string;
    category: string;
    isEssential: boolean;
    ventureId?: string | null;
    note?: string;
  }) => void;
  logMoneyCommitmentNow: (commitmentId: string, accountId?: string | null) => void;
  deactivateMoneyCommitment: (commitmentId: string) => void;
  addMoneyBudgetCap: (input: {
    scope: MoneyFinanceScope;
    category: string;
    currencyCode: string;
    monthlyCapMinor: number;
    note?: string;
  }) => void;
  deleteMoneyBudgetCap: (capId: string) => void;
  saveMoneyFxRate: (input: {
    fromCurrency: string;
    toCurrency: string;
    rate: number;
    asOfDate: string;
    note?: string;
  }) => void;
  createMoneyVenture: (input: {
    name: string;
    modelKind: MoneyVentureModelKind;
    currencyCode: string;
    problemStatement: string;
    targetAudience?: string;
    distributionChannel?: string;
    weeklyHoursBudget?: number;
    monthlyBudgetMinor?: number;
  }) => string | null;
  trySetMoneyVentureStatus: (
    ventureId: string,
    targetStatus: MoneyVentureStatus,
    overrideWipWithReason?: string | null
  ) => MoneyWipTransitionResult;
  updateMoneyVentureScorecard: (ventureId: string, patch: Partial<MoneyOpportunityScorecard>) => void;
  addMoneyOpportunityEvidence: (
    evidence: Omit<MoneyOpportunityEvidence, 'id' | 'strength' | 'createdAtMs' | 'updatedAtMs'>
  ) => string[];
  updateMoneyOpportunityEvidence: (evidence: MoneyOpportunityEvidence) => string[];
  deleteMoneyOpportunityEvidence: (evidenceId: string) => void;
  updateMoneyVentureOperations: (
    ventureId: string,
    patch: { systemsAndSopNote?: string; delegationNote?: string; weeklyHoursBudget?: number }
  ) => void;
  deleteMoneyVenturePreservingLedger: (ventureId: string) => void;
  addMoneyOffer: (input: {
    ventureId: string;
    title: string;
    targetCustomer: string;
    deliverables: string;
    turnaroundDays: number;
    revisionLimit: number;
    priceMinor: number;
    currencyCode: string;
    estimatedCostMinor: number;
  }) => void;
  addMoneyLead: (input: {
    ventureId: string;
    name: string;
    channel: string;
    estimatedValueMinor: number;
    currencyCode: string;
    nextFollowUpDateStr?: string;
    note?: string;
  }) => void;
  advanceMoneyLeadStage: (leadId: string, stage: MoneyLeadStage) => void;
  convertMoneyWonLeadToDelivery: (leadId: string, projectTitleOverride?: string | null) => void;
  addMoneyClientDelivery: (input: {
    ventureId: string;
    clientName: string;
    projectTitle: string;
    agreedFeeMinor: number;
    currencyCode: string;
    deadlineDateStr: string;
    deliverablesSummary?: string;
  }) => void;
  updateMoneyDeliveryStatus: (deliveryId: string, status: MoneyDeliveryStatus) => void;
  logMoneyDeliveryToLedger: (deliveryId: string, status: MoneyTxStatus) => void;
  deleteMoneyDeliveryPreservingLedger: (deliveryId: string) => void;
  addMoneyPortfolioItem: (input: {
    ventureId: string | null;
    title: string;
    kind: 'sample' | 'case_study' | 'prototype' | 'template';
    formatOrStack: string;
    urlOrRef: string;
    outcomeNote?: string;
  }) => void;
  addMoneyContentItem: (input: {
    ventureId: string | null;
    title: string;
    platform: string;
    hookOrAngle?: string;
    ctaGoal?: string;
    targetDateStr?: string;
  }) => void;
  updateMoneyContentStage: (contentId: string, stage: MoneyContentStage) => void;
  addMoneyMilestone: (input: {
    title: string;
    category: MoneyMilestone['category'];
    targetAmountMinor: number | null;
    currencyCode: string;
    targetDateStr: string;
    ventureId?: string | null;
    linkToRoadmap?: boolean;
  }) => void;
  toggleMoneyMilestoneAchieved: (milestoneId: string) => void;
  submitMoneyExercise: (
    lessonId: string,
    input: { selectedOptionIndex?: number | null; numericRaw?: string; reflectionText?: string }
  ) => ReturnType<typeof evaluateMoneyExercise>;
  saveMoneyLessonToRecall: (lessonId: string) => boolean;
  toggleMoneyProgrammeMilestone: (programmeId: string, milestoneId: string, note?: string | null) => void;
  saveMoneyProgrammeRetro: (input: {
    programmeId: string;
    clientsWon: number;
    revenueMinor: number;
    currencyCode: string;
    lessonsLearned: string;
    nextDecision: string;
  }) => void;
  saveMoneySelfAssessment: (patch: Partial<MoneyPillarState['selfAssessment']>) => void;
  toggleMoneyBiasCheck: (biasId: string) => void;
  updateMoneyUnitEconomicsInputs: (patch: Partial<MoneyUnitEconomicsInputs>) => void;
  updateMoneyForecastInputs: (patch: Partial<MoneyForecastInputs>) => void;
  scheduleMoneyFocusBlock: (title: string, durationMinutes: number, linkedEntityId?: string) => void;

  // Whole-Life 16-Domain Development System
  selectWholeLifeDomain: (domainId: string) => void;
  toggleWholeLifeLesson: (lessonId: string) => void;
  submitWholeLifeExercise: (domainId: string, chosenIndex: number) => { isCorrect: boolean; explanation: string };
  saveWholeLifeLessonToRecall: (lessonId: string) => boolean;
  logWholeLifePracticalAction: (domainId: string) => void;

  // G4: Universal .clx Learning Packs
  selectClxPackage: (packageId: string) => void;
  importClxPackageJson: (rawJson: string) => { ok: true; diff: ClxImportDiff } | { ok: false; error: string };
  toggleClxUnitComplete: (packageId: string, unitId: string) => void;
  addClxTimestampNote: (packageId: string, unitId: string, seconds: number, text: string) => void;
  promoteClxNoteToRecall: (packageId: string, noteId: string) => boolean;
  submitClxExercise: (packageId: string, exerciseId: string, chosenIndex?: number, rubricLevel?: number, note?: string) => void;
  overrideClxPrereq: (packageId: string, unitId: string) => void;
  exportClxPackage: (packageId: string, mode: 'clean_author' | 'personal_archive') => string;

  // G6: Declarative .cxext Extensions
  selectCxextExtension: (extensionId: string) => void;
  installCxextFromTemplate: (templateId: string) => void;
  installCxextFromJson: (rawJson: string) => { ok: true; id: string } | { ok: false; error: string };
  runCxextRule: (extensionId: string, ruleId: string) => CxextEvalResult | null;
  toggleCxextStatus: (extensionId: string) => void;
  resetCxextExtension: (extensionId: string) => void;

  // Curated Library Capture & Import (Prompt 6 / Prompt 7)
  commitCuratedResourceImport: (preview: ImportStagePreview, options: CommitImportOptions) => CommitImportResult;
  archiveCuratedResource: (resourceId: string, archived: boolean) => void;
  softDeleteCuratedResource: (resourceId: string) => void;
  restoreDeletedCuratedResource: (resourceId: string) => void;
  mergeCuratedResources: (primaryId: string, secondaryId: string) => boolean;
  acceptCuratedClassification: (resourceId: string) => void;
  rejectCuratedClassification: (resourceId: string, rejectedDomainIds?: string[]) => void;
  updateCuratedClassification: (resourceId: string, domainIds: string[], kind?: string | null, tags?: string[]) => void;
  unlinkCuratedEntity: (resourceId: string, entityType: string, entityId: string) => void;
  markCuratedSourceStatus: (resourceId: string, status: 'unverified' | 'verified_by_user' | 'metadata_fetched' | 'broken_link') => void;
  reclassifyPendingCuratedResources: () => void;
  updateCuratedResourceMetadata: (resourceId: string, patch: ResourceMetadataPatch) => void;
  addCuratedResourceToPack: (packId: string, resourceId: string, role?: 'primary' | 'secondary' | 'review' | 'opinion' | 'documentation' | 'data') => void;
  removeCuratedResourceFromPack: (packId: string, resourceId: string) => void;
  linkCuratedEntityToResource: (resourceId: string, link: { type: string; id: string; label?: string }) => void;
  addCuratedPackOpenQuestion: (packId: string, question: string) => void;
  updateCuratedPackClaimStatus: (packId: string, claimId: string, status: 'supported' | 'uncertain' | 'contradictory' | 'open_question', confidenceNote?: string | null) => void;
}

const AppContext = createContext<AppContextValue | null>(null);

interface InitialLoadMeta {
  state: AppState;
  corruptedRawToPreserve: string | null;
  warning: string | null;
}

function loadPersistedStateWithMeta(): InitialLoadMeta {
  const seed = createSeedState();
  try {
    const rawPrimary = localStorage.getItem(STORAGE_KEY);
    const rawLegacy = rawPrimary ? null : localStorage.getItem('cairn_unified_state_v27');
    const loaded = loadPersistedSnapshotWithGuard(rawPrimary, rawLegacy, seed);
    if (!loaded.corruptedRawToPreserve && (rawPrimary || rawLegacy)) {
      const s = loaded.state;
      return {
        corruptedRawToPreserve: null,
        warning: null,
        state: {
          ...seed,
          ...s,
          nodes: Array.isArray(s.nodes) ? s.nodes : seed.nodes,
          ev: Array.isArray(s.ev) ? s.ev : seed.ev,
          jr: Array.isArray(s.jr) ? s.jr : seed.jr,
          urges: Array.isArray(s.urges) ? s.urges : seed.urges,
          roadmapGoals: Array.isArray(s.roadmapGoals) ? s.roadmapGoals : seed.roadmapGoals,
          habitStacks: Array.isArray(s.habitStacks) ? s.habitStacks : seed.habitStacks,
          screenTimeSessions: Array.isArray(s.screenTimeSessions) ? s.screenTimeSessions : seed.screenTimeSessions,
          measurableTargets: Array.isArray(s.measurableTargets) ? s.measurableTargets : seed.measurableTargets,
          goodDeeds: Array.isArray(s.goodDeeds) ? s.goodDeeds : seed.goodDeeds,
          relationshipContacts: Array.isArray(s.relationshipContacts) ? s.relationshipContacts : seed.relationshipContacts,
          futureHorizonPlans: Array.isArray(s.futureHorizonPlans) ? s.futureHorizonPlans : seed.futureHorizonPlans,
          systems: Array.isArray(s.systems) ? s.systems : seed.systems,
          timeBlocks: Array.isArray(s.timeBlocks) ? s.timeBlocks : seed.timeBlocks,
          unplannedTimeLogs: Array.isArray(s.unplannedTimeLogs) ? s.unplannedTimeLogs : seed.unplannedTimeLogs,
          learnedItems: Array.isArray(s.learnedItems) ? s.learnedItems : seed.learnedItems,
          feynmanAttempts: Array.isArray(s.feynmanAttempts) ? s.feynmanAttempts : seed.feynmanAttempts,
          calisthenicsExercises: Array.isArray(s.calisthenicsExercises) ? s.calisthenicsExercises : seed.calisthenicsExercises,
          workoutTemplates: Array.isArray(s.workoutTemplates) ? s.workoutTemplates : seed.workoutTemplates,
          workoutSessions: Array.isArray(s.workoutSessions) ? s.workoutSessions : seed.workoutSessions,
          connectedDomains: Array.isArray(s.connectedDomains) ? s.connectedDomains : seed.connectedDomains,
          transformationCycles: Array.isArray(s.transformationCycles) ? s.transformationCycles : seed.transformationCycles,
          antiGoals: Array.isArray(s.antiGoals) ? s.antiGoals : seed.antiGoals,
          bookResources: Array.isArray(s.bookResources) ? s.bookResources : seed.bookResources,
          videoResources: Array.isArray(s.videoResources) ? s.videoResources : seed.videoResources,
          explorationItems: Array.isArray(s.explorationItems) ? s.explorationItems : seed.explorationItems,
          compoundingMetrics: Array.isArray(s.compoundingMetrics) ? s.compoundingMetrics : seed.compoundingMetrics,
          virtueRecords: Array.isArray(s.virtueRecords) ? s.virtueRecords : seed.virtueRecords,
          reminders: Array.isArray(s.reminders) ? s.reminders : seed.reminders,
          plugins: Array.isArray(s.plugins) ? s.plugins : seed.plugins,
          rewardCatalog: Array.isArray(s.rewardCatalog) ? s.rewardCatalog : seed.rewardCatalog,
          rewardHistory: Array.isArray(s.rewardHistory) ? s.rewardHistory : seed.rewardHistory,
          weeklyQuests: Array.isArray(s.weeklyQuests) ? s.weeklyQuests : seed.weeklyQuests,
          habitContracts: Array.isArray(s.habitContracts) ? s.habitContracts : seed.habitContracts,
          ecosystemFeed: Array.isArray(s.ecosystemFeed) ? s.ecosystemFeed : seed.ecosystemFeed,
        },
      };
    }
    return loaded;
  } catch {
    return { state: seed, corruptedRawToPreserve: null, warning: null };
  }
}

export const AppProvider: React.FC<{ children: React.ReactNode }> = ({ children }) => {
  const initialLoadRef = useRef<InitialLoadMeta | null>(null);
  if (initialLoadRef.current === null) {
    initialLoadRef.current = loadPersistedStateWithMeta();
  }
  const [state, setState] = useState<AppState>(() => initialLoadRef.current!.state);
  const blockOverwriteUntilMutatedRef = useRef<boolean>(Boolean(initialLoadRef.current!.corruptedRawToPreserve));
  const quotaWarningShownRef = useRef<boolean>(false);
  const stateRef = useRef<AppState>(state);
  stateRef.current = state;
  const idSeqRef = useRef(0);
  const nextId = useCallback((prefix: string) => `${prefix}_${Date.now()}_${++idSeqRef.current}`, []);

  const commitState = useCallback((next: AppState) => {
    blockOverwriteUntilMutatedRef.current = false;
    stateRef.current = next;
    setState(next);
  }, []);

  const [toast, setToast] = useState<string | null>(null);
  const [mindMapUndoStack, setMindMapUndoStack] = useState<MindMapSnapshot[]>([]);
  const mindMapUndoRef = useRef<MindMapSnapshot[]>([]);
  mindMapUndoRef.current = mindMapUndoStack;
  const ecosystemUndoRef = useRef<AppState[]>([]);
  const [canUndoEcosystem, setCanUndoEcosystem] = useState(false);

  const showToast = useCallback((msg: string) => {
    setToast(msg);
  }, []);

  const dismissToast = useCallback(() => setToast(null), []);

  const pushEcoSnapshot = useCallback((snapshot: AppState) => {
    ecosystemUndoRef.current = [snapshot, ...ecosystemUndoRef.current].slice(0, 10);
    setCanUndoEcosystem(true);
  }, []);

  const undoEcosystemSnapshot = useCallback(() => {
    const [prevSnapshot, ...rest] = ecosystemUndoRef.current;
    if (!prevSnapshot) {
      showToast('Nothing recent to undo');
      return;
    }
    ecosystemUndoRef.current = rest;
    setCanUndoEcosystem(rest.length > 0);
    commitState(prevSnapshot);
    showToast('Restored workspace before last cascade action');
  }, [commitState, showToast]);

  useEffect(() => {
    if (!toast) return;
    const t = setTimeout(() => setToast(null), 3400);
    return () => clearTimeout(t);
  }, [toast]);

  const lastPersistMetaRef = useRef<{
    savedAtMs: number;
    timerSessionId: string | null;
    timerPhase: string | null;
    hadTimer: boolean;
  }>({
    savedAtMs: 0,
    timerSessionId: state.activeTimer?.sessionId ?? null,
    timerPhase: state.activeTimer?.phase ?? null,
    hadTimer: Boolean(state.activeTimer),
  });

  // Preserve unreadable raw workspace snapshots once on mount and surface warning
  useEffect(() => {
    const loadMeta = initialLoadRef.current;
    if (!loadMeta?.corruptedRawToPreserve) return;
    try {
      const backupKey = `${STORAGE_KEY}_corrupt_backup_${Date.now()}`;
      localStorage.setItem(backupKey, loadMeta.corruptedRawToPreserve);
    } catch {
      // Storage may be full; blockOverwriteUntilMutatedRef keeps the original key untouched.
    }
    if (loadMeta.warning) {
      setToast(loadMeta.warning);
    }
  }, []);

  // Persist to localStorage (throttling 1s timer ticks to 15s) & sync theme/density attributes
  useEffect(() => {
    const root = document.documentElement;
    root.dataset.theme = state.themePersonalization.presetId;
    root.dataset.density = state.themePersonalization.density;
    if (state.themePersonalization.isDarkMode) {
      root.classList.add('dark');
    } else {
      root.classList.remove('dark');
    }

    if (blockOverwriteUntilMutatedRef.current) return;

    const now = Date.now();
    const tId = state.activeTimer?.sessionId ?? null;
    const tPhase = state.activeTimer?.phase ?? null;
    const hasTimer = Boolean(state.activeTimer);
    const meta = lastPersistMetaRef.current;
    const isRunningTimerTickOnly =
      hasTimer &&
      meta.hadTimer &&
      tPhase !== 'paused' &&
      meta.timerSessionId === tId &&
      meta.timerPhase === tPhase &&
      now - meta.savedAtMs < 15_000 &&
      state.activeTimer!.remainingSeconds > 0;

    if (isRunningTimerTickOnly) return;

    try {
      localStorage.setItem(STORAGE_KEY, JSON.stringify(state));
      quotaWarningShownRef.current = false;
      lastPersistMetaRef.current = {
        savedAtMs: now,
        timerSessionId: tId,
        timerPhase: tPhase,
        hadTimer: hasTimer,
      };
    } catch {
      if (!quotaWarningShownRef.current) {
        quotaWarningShownRef.current = true;
        setToast('Could not save workspace locally (storage limit reached). Export a backup JSON.');
      }
    }
  }, [state]);

  // Flush latest timer & state on tab hide / page unload
  useEffect(() => {
    const flush = () => {
      if (blockOverwriteUntilMutatedRef.current) return;
      try {
        localStorage.setItem(STORAGE_KEY, JSON.stringify(stateRef.current));
      } catch {
        // Storage quota warning is already surfaced by the persistence effect.
      }
    };
    const onVisibility = () => {
      if (document.visibilityState === 'hidden') flush();
    };
    window.addEventListener('pagehide', flush);
    document.addEventListener('visibilitychange', onVisibility);
    return () => {
      window.removeEventListener('pagehide', flush);
      document.removeEventListener('visibilitychange', onVisibility);
    };
  }, []);

  // Wall-clock accurate 1-second tick for persisted Active Focus Timer
  useEffect(() => {
    if (!state.activeTimer || state.activeTimer.phase === 'paused') return;
    let lastTickMs = Date.now();
    const interval = setInterval(() => {
      const now = Date.now();
      const deltaSec = Math.max(1, Math.min(3600, Math.round((now - lastTickMs) / 1000)));
      lastTickMs = now;
      setState((prev) => {
        if (!prev.activeTimer || prev.activeTimer.phase === 'paused') return prev;
        const nextRemaining = Math.max(0, prev.activeTimer.remainingSeconds - deltaSec);
        const nextState: AppState = {
          ...prev,
          activeTimer: {
            ...prev.activeTimer,
            remainingSeconds: nextRemaining,
            elapsedSeconds: prev.activeTimer.elapsedSeconds + deltaSec,
          },
        };
        stateRef.current = nextState;
        return nextState;
      });
    }, 1000);
    return () => clearInterval(interval);
  }, [state.activeTimer?.sessionId, state.activeTimer?.phase]);

  const setThemePersonalization = useCallback(
    (patch: Partial<{ presetId: ThemePresetId; density: LayoutDensityId; isDarkMode: boolean }>) => {
      const curr = stateRef.current;
      commitState({
        ...curr,
        themePersonalization: { ...curr.themePersonalization, ...patch },
      });
    },
    [commitState]
  );

  const updateCircadianConfig = useCallback(
    (patch: Partial<AppState['circadianConfig']>) => {
      const curr = stateRef.current;
      commitState({
        ...curr,
        circadianConfig: { ...curr.circadianConfig, ...patch },
      });
      showToast('Updated circadian sky windows');
    },
    [commitState, showToast]
  );

  const toggleLowEnergyMode = useCallback(() => {
    const curr = stateRef.current;
    const next = !curr.lowEnergyMode;
    commitState({ ...curr, lowEnergyMode: next });
    showToast(next ? 'Low-Energy mode enabled — keeping scope essential' : 'Standard capacity mode restored');
  }, [commitState, showToast]);

  const toggleMvdMode = useCallback(() => {
    const curr = stateRef.current;
    const next = !curr.mvdModeEnabled;
    commitState({ ...curr, mvdModeEnabled: next, lowEnergyMode: next });
    showToast(next ? 'Minimum Viable Day active — showing essentials only' : 'Full daily scope restored');
  }, [commitState, showToast]);

  const updateProfileSettings = useCallback(
    (patch: { profileName?: string; coreStatement?: string; sprintTitle?: string; pinLockEnabled?: boolean; lockReviews?: boolean }) => {
      const curr = stateRef.current;
      commitState({ ...curr, ...patch });
      showToast('Saved workspace profile settings');
    },
    [commitState, showToast]
  );

  const logHabit = useCallback(
    (habitId: string) => {
      const today = todayStr();
      const now = Date.now();
      const curr = stateRef.current;
      pushEcoSnapshot(curr);
      const res = applyHabitLoggedCascade(curr, habitId, today, now);
      commitState(res.nextState);
      showToast(res.summary);
    },
    [commitState, pushEcoSnapshot, showToast]
  );

  const addHabit = useCallback(
    (name: string, pillar: string, anchorCue?: string, isEssentialMvd = false) => {
      const clean = name.trim();
      if (!clean) return;
      const curr = stateRef.current;
      const id = nextId('h');
      commitState({
        ...curr,
        nodes: [
          ...curr.nodes,
          {
            id,
            n: clean,
            e: '🌿',
            p: pillar,
            g: 1,
            nature: 'habit',
            masteryStage: 'novice',
            masteryLevel: 2,
            anchorCue: anchorCue?.trim() || undefined,
            isEssentialMvd,
            order: curr.nodes.filter((n) => n.p === pillar).length,
          },
        ],
      });
      showToast(`Added practice '${clean}'`);
    },
    [commitState, nextId, showToast]
  );

  // === MIND MAP STUDIO ACTIONS ===
  const addMindMapNode = useCallback(
    (name: string, parentId: string, nature: NodeItem['nature'], emoji = '✨') => {
      const clean = name.trim();
      if (!clean) return;
      const curr = stateRef.current;
      const nextStack = [{ nodes: curr.nodes, habitStacks: curr.habitStacks, label: `Add ${clean}` }, ...mindMapUndoRef.current].slice(0, 12);
      setMindMapUndoStack(nextStack);
      commitState({
        ...curr,
        nodes: [
          ...curr.nodes,
          {
            id: nextId('node'),
            n: clean,
            e: emoji,
            p: parentId,
            g: 1,
            nature,
            masteryStage: 'novice',
            masteryLevel: 1,
            order: curr.nodes.filter((n) => n.p === parentId).length,
          },
        ],
      });
      showToast(`Added '${clean}' to Mind Map`);
    },
    [commitState, nextId, showToast]
  );

  const createMindMapRootPillar = useCallback(
    (title: string, emoji: string, colorHex: string, whyLearn?: string): { ok: boolean; error?: string } => {
      const curr = stateRef.current;
      const res = mmCreateRootPillar(curr.nodes, title, emoji, colorHex);
      if (!res.validation.valid) {
        return { ok: false, error: res.validation.error };
      }
      const nextNodes =
        res.created && whyLearn?.trim()
          ? res.nodes.map((n) => (n.id === res.created!.id ? { ...n, whyLearn: whyLearn.trim() } : n))
          : res.nodes;
      setMindMapUndoStack(
        [{ nodes: curr.nodes, habitStacks: curr.habitStacks, label: `Create pillar ${title}` }, ...mindMapUndoRef.current].slice(0, 12)
      );
      commitState({ ...curr, nodes: nextNodes });
      showToast(`Created root pillar '${title.trim()}'`);
      return { ok: true };
    },
    [commitState, showToast]
  );

  const addMindMapChildNode = useCallback(
    (
      parentId: string,
      title: string,
      nature: NodeItem['nature'],
      emoji: string,
      opts?: { whyLearn?: string; ifThenAnchor?: string; importance?: NodeItem['importance']; dailyGoal?: number }
    ): { ok: boolean; error?: string } => {
      const curr = stateRef.current;
      const res = mmAddChildNode(curr.nodes, {
        parentId,
        title,
        nature,
        emoji,
        whyLearn: opts?.whyLearn,
        ifThenAnchor: opts?.ifThenAnchor,
        importance: opts?.importance,
      });
      if (!res.validation.valid) {
        return { ok: false, error: res.validation.error };
      }
      setMindMapUndoStack(
        [{ nodes: curr.nodes, habitStacks: curr.habitStacks, label: `Add child ${title}` }, ...mindMapUndoRef.current].slice(0, 12)
      );
      commitState({ ...curr, nodes: res.nodes });
      showToast(`Added '${title.trim()}'`);
      return { ok: true };
    },
    [commitState, showToast]
  );

  const updateMindMapNodeDetails = useCallback(
    (
      nodeId: string,
      patch: Partial<
        Pick<
          NodeItem,
          'n' | 'e' | 'nature' | 'masteryStage' | 'masteryLevel' | 'importance' | 'routineTime' | 'anchorCue' | 'ifThenAnchor' | 'whyLearn' | 'lifeBenefits' | 'note' | 'color' | 'g'
        >
      >
    ) => {
      const curr = stateRef.current;
      setMindMapUndoStack(
        [{ nodes: curr.nodes, habitStacks: curr.habitStacks, label: 'Edit concept' }, ...mindMapUndoRef.current].slice(0, 12)
      );
      commitState({
        ...curr,
        nodes: curr.nodes.map((n) => (n.id === nodeId ? { ...n, ...patch } : n)),
      });
      showToast('Updated concept details');
    },
    [commitState, showToast]
  );

  const moveMindMapNode = useCallback(
    (nodeId: string, newParentId: string): { ok: boolean; error?: string } => {
      const curr = stateRef.current;
      const res = mmMoveNode(curr.nodes, nodeId, newParentId);
      if (!res.validation.valid) {
        return { ok: false, error: res.validation.error };
      }
      setMindMapUndoStack(
        [{ nodes: curr.nodes, habitStacks: curr.habitStacks, label: 'Reparent branch' }, ...mindMapUndoRef.current].slice(0, 12)
      );
      commitState({ ...curr, nodes: res.nodes });
      showToast('Reparented branch cleanly');
      return { ok: true };
    },
    [commitState, showToast]
  );

  const reorderMindMapSibling = useCallback((nodeId: string, direction: 'up' | 'down') => {
    const curr = stateRef.current;
    setMindMapUndoStack(
      [{ nodes: curr.nodes, habitStacks: curr.habitStacks, label: 'Reorder sibling' }, ...mindMapUndoRef.current].slice(0, 12)
    );
    commitState({ ...curr, nodes: mmReorderSibling(curr.nodes, nodeId, direction) });
  }, [commitState]);

  const createMindMapRelationship = useCallback(
    (sourceId: string, targetId: string, label: string): { ok: boolean; error?: string } => {
      const curr = stateRef.current;
      const res = mmCreateRel(curr.nodes, curr.habitStacks, sourceId, targetId, label);
      if (!res.validation.valid) {
        return { ok: false, error: res.validation.error };
      }
      setMindMapUndoStack(
        [{ nodes: curr.nodes, habitStacks: curr.habitStacks, label: 'Add cross-link' }, ...mindMapUndoRef.current].slice(0, 12)
      );
      commitState({ ...curr, habitStacks: res.habitStacks });
      showToast('Connected concepts with cross-link');
      return { ok: true };
    },
    [commitState, showToast]
  );

  const removeMindMapRelationship = useCallback(
    (linkId: string) => {
      const curr = stateRef.current;
      setMindMapUndoStack(
        [{ nodes: curr.nodes, habitStacks: curr.habitStacks, label: 'Remove cross-link' }, ...mindMapUndoRef.current].slice(0, 12)
      );
      commitState({ ...curr, habitStacks: curr.habitStacks.filter((l) => l.id !== linkId) });
      showToast('Removed cross-link');
    },
    [commitState, showToast]
  );

  const archiveMindMapSubtree = useCallback(
    (nodeId: string, archived: boolean) => {
      const curr = stateRef.current;
      setMindMapUndoStack(
        [{ nodes: curr.nodes, habitStacks: curr.habitStacks, label: archived ? 'Archive branch' : 'Restore branch' }, ...mindMapUndoRef.current].slice(0, 12)
      );
      commitState({ ...curr, nodes: mmArchiveNodeSubtree(curr.nodes, nodeId, archived).nodes });
      showToast(archived ? 'Archived branch subtree' : 'Restored branch');
    },
    [commitState, showToast]
  );

  const deleteMindMapSubtree = useCallback(
    (nodeId: string) => {
      const curr = stateRef.current;
      setMindMapUndoStack(
        [{ nodes: curr.nodes, habitStacks: curr.habitStacks, label: 'Delete branch' }, ...mindMapUndoRef.current].slice(0, 12)
      );
      const res = mmDeleteSubtree(curr.nodes, curr.habitStacks, nodeId);
      commitState({ ...curr, nodes: res.nodes, habitStacks: res.habitStacks });
      showToast('Removed concept branch (Undo available)');
    },
    [commitState, showToast]
  );

  const undoLastMindMapChange = useCallback(() => {
    const u = mindMapUndoRef.current;
    if (u.length === 0) return;
    const [latest, ...rest] = u;
    setMindMapUndoStack(rest);
    commitState({ ...stateRef.current, nodes: latest.nodes, habitStacks: latest.habitStacks });
    showToast(`Undid: ${latest.label}`);
  }, [commitState, showToast]);

  const promoteNodeToHabit = useCallback(
    (nodeId: string) => {
      const curr = stateRef.current;
      commitState({
        ...curr,
        nodes: curr.nodes.map((n) => (n.id === nodeId ? { ...n, nature: 'habit', isEssentialMvd: true } : n)),
      });
      showToast('Promoted node to daily Practice on Today screen');
    },
    [commitState, showToast]
  );

  const addHabitStack = useCallback(
    (anchorLabel: string, newBehavior: string, cueTime?: string, domainId?: string) => {
      if (!anchorLabel.trim() || !newBehavior.trim()) return;
      const curr = stateRef.current;
      commitState({
        ...curr,
        habitStacks: [
          {
            id: nextId('hs'),
            anchorLabel: anchorLabel.trim(),
            newBehavior: newBehavior.trim(),
            cueTime,
            domainId,
            createdAt: Date.now(),
          },
          ...curr.habitStacks,
        ],
      });
      showToast('Saved habit stack link');
    },
    [commitState, nextId, showToast]
  );

  const deleteHabitStack = useCallback((id: string) => {
    const curr = stateRef.current;
    commitState({ ...curr, habitStacks: curr.habitStacks.filter((s) => s.id !== id) });
  }, [commitState]);

  // === TIME BLOCKING ===
  const createTimeBlock = useCallback(
    (input: {
      title: string;
      date: string;
      scheduledTime?: string;
      durationMinutes: number;
      category: string;
      energy: TimeBlockEnergy;
      inTimeline: boolean;
      woopObstacle?: string;
      woopPlan?: string;
      linkedEntityType?: TimeBlockTask['linkedEntityType'];
      linkedEntityId?: string;
      linkedSystemId?: string;
    }) => {
      const cleanTitle = input.title.trim();
      if (!cleanTitle) return null;
      const curr = stateRef.current;
      const safeDur = Math.max(5, Math.round(Number.isFinite(input.durationMinutes) ? input.durationMinutes : 30));
      let start = input.scheduledTime?.trim() ?? '';
      if (input.inTimeline && !start) {
        start = autoSlotBestWindow(
          curr.timeBlocks,
          input.date,
          safeDur,
          input.energy,
          curr.circadianConfig
        ).startTime;
      }
      const task: TimeBlockTask = {
        id: nextId('tb'),
        title: cleanTitle,
        category: input.category,
        estimatedDurationMinutes: safeDur,
        actualDurationMinutes: safeDur,
        scheduledTime: input.inTimeline ? start : '',
        plannedEndTime: input.inTimeline ? calculateEndTime(start, safeDur) : undefined,
        date: input.date,
        completed: false,
        status: 'planned',
        inTimeline: input.inTimeline,
        energy: input.energy,
        scopeVariant: 'standard',
        minimumMinutes: Math.max(10, Math.round(safeDur * 0.5)),
        standardMinutes: safeDur,
        stretchMinutes: Math.round(safeDur * 1.4),
        checklist: [],
        woopObstacle: input.woopObstacle?.trim() || undefined,
        woopPlan: input.woopPlan?.trim() || undefined,
        linkedEntityType: input.linkedEntityType,
        linkedEntityId: input.linkedEntityId,
        linkedSystemId: input.linkedSystemId,
        updatedAt: Date.now(),
      };
      commitState({ ...curr, timeBlocks: [...curr.timeBlocks, task] });
      showToast(input.inTimeline ? `Scheduled '${cleanTitle}' on Sky Calendar` : `Added '${cleanTitle}' to Inbox Pool`);
      return task.id;
    },
    [commitState, nextId, showToast]
  );

  const autoSlotBlock = useCallback(
    (blockId: string, targetDate = todayStr()) => {
      const curr = stateRef.current;
      const blk = curr.timeBlocks.find((b) => b.id === blockId);
      if (!blk) return;
      const slot = autoSlotBestWindow(
        curr.timeBlocks,
        targetDate,
        blk.estimatedDurationMinutes,
        blk.energy,
        curr.circadianConfig
      );
      commitState({
        ...curr,
        timeBlocks: curr.timeBlocks.map((b) =>
          b.id === blockId
            ? {
                ...b,
                date: targetDate,
                inTimeline: true,
                scheduledTime: slot.startTime,
                plannedEndTime: calculateEndTime(slot.startTime, b.estimatedDurationMinutes),
                updatedAt: Date.now(),
              }
            : b
        ),
      });
      showToast(`Auto-slotted '${blk.title}' at ${slot.startTime} (${slot.bandLabel})`);
    },
    [commitState, showToast]
  );

  const updateBlock = useCallback((blockId: string, patch: Partial<TimeBlockTask>) => {
    const curr = stateRef.current;
    commitState({
      ...curr,
      timeBlocks: curr.timeBlocks.map((b) => {
        if (b.id !== blockId) return b;
        const merged = { ...b, ...patch, updatedAt: Date.now() };
        if (merged.inTimeline && merged.scheduledTime) {
          merged.plannedEndTime = calculateEndTime(merged.scheduledTime, merged.estimatedDurationMinutes);
        }
        return merged;
      }),
    });
  }, [commitState]);

  const deleteBlock = useCallback(
    (blockId: string) => {
      const curr = stateRef.current;
      commitState({
        ...curr,
        timeBlocks: curr.timeBlocks.filter((b) => b.id !== blockId),
        activeTimer: curr.activeTimer?.blockId === blockId ? null : curr.activeTimer,
      });
      showToast('Removed block');
    },
    [commitState, showToast]
  );

  const switchBlockScope = useCallback(
    (blockId: string, scope: BlockScopeVariant) => {
      const curr = stateRef.current;
      const now = Date.now();
      commitState({
        ...curr,
        timeBlocks: curr.timeBlocks.map((b) => {
          if (b.id !== blockId) return b;
          const nextDur = resolveDurationForScope(b, scope);
          return {
            ...b,
            scopeVariant: scope,
            estimatedDurationMinutes: nextDur,
            actualDurationMinutes: nextDur,
            plannedEndTime: b.inTimeline && b.scheduledTime ? calculateEndTime(b.scheduledTime, nextDur) : b.plannedEndTime,
            updatedAt: now,
          };
        }),
      });
      showToast(`Switched block to ${scope} scope`);
    },
    [commitState, showToast]
  );

  const splitBlock = useCallback(
    (blockId: string) => {
      const curr = stateRef.current;
      const res = splitTimeBlockPure(curr.timeBlocks, blockId, nextId(`${blockId}_p2`), Date.now());
      if (!res.changed) {
        if (res.error) showToast(res.error);
        return;
      }
      commitState({
        ...curr,
        timeBlocks: res.blocks,
      });
      showToast('Split block into two manageable segments');
    },
    [commitState, nextId, showToast]
  );

  const shiftBlockDate = useCallback(
    (blockId: string, targetDate: string) => {
      const curr = stateRef.current;
      commitState({
        ...curr,
        timeBlocks: curr.timeBlocks.map((b) =>
          b.id === blockId ? { ...b, date: targetDate, updatedAt: Date.now() } : b
        ),
      });
      showToast(`Moved block to ${targetDate}`);
    },
    [commitState, showToast]
  );

  const toggleBlockComplete = useCallback(
    (blockId: string) => {
      const today = todayStr();
      const now = Date.now();
      const curr = stateRef.current;
      const blk = curr.timeBlocks.find((b) => b.id === blockId);
      if (!blk) return;
      if (blk.completed) {
        commitState({
          ...curr,
          timeBlocks: curr.timeBlocks.map((b) =>
            b.id === blockId
              ? { ...b, completed: false, status: 'planned', outcome: undefined, updatedAt: now }
              : b
          ),
        });
        showToast(`Reopened '${blk.title}'`);
        return;
      }
      pushEcoSnapshot(curr);
      const res = applyTimeBlockCompletedCascade(curr, blockId, { outcome: 'completed', today, nowMs: now });
      commitState(res.nextState);
      showToast(res.summary);
    },
    [commitState, pushEcoSnapshot, showToast]
  );

  const startFocusTimer = useCallback(
    (blockId: string) => {
      const curr = stateRef.current;
      const blk = curr.timeBlocks.find((b) => b.id === blockId);
      if (!blk) return;
      const now = Date.now();
      commitState({
        ...curr,
        timeBlocks: curr.timeBlocks.map((b) =>
          b.id === blockId ? { ...b, status: 'inProgress', inTimeline: true, updatedAt: now } : b
        ),
        activeTimer: {
          sessionId: nextId('tm'),
          blockId: blk.id,
          title: blk.title,
          category: blk.category,
          plannedMinutes: blk.estimatedDurationMinutes,
          remainingSeconds: blk.estimatedDurationMinutes * 60,
          elapsedSeconds: 0,
          phase: 'work',
          startedAtMs: now,
          woopObstacle: blk.woopObstacle,
          woopPlan: blk.woopPlan,
        },
      });
      showToast('Live focus session active');
    },
    [commitState, nextId, showToast]
  );

  const pauseResumeFocusTimer = useCallback(() => {
    const curr = stateRef.current;
    if (!curr.activeTimer) return;
    commitState({
      ...curr,
      activeTimer: {
        ...curr.activeTimer,
        phase: curr.activeTimer.phase === 'paused' ? 'work' : 'paused',
      },
    });
  }, [commitState]);

  const toggleTimerRestMode = useCallback(() => {
    const curr = stateRef.current;
    if (!curr.activeTimer) return;
    const enteringRest = curr.activeTimer.phase !== 'rest';
    commitState({
      ...curr,
      activeTimer: {
        ...curr.activeTimer,
        phase: enteringRest ? 'rest' : 'work',
      },
    });
  }, [commitState]);

  const stepDownActiveTimer = useCallback(() => {
    const curr = stateRef.current;
    if (!curr.activeTimer) return;
    const minMins = Math.max(10, Math.round(curr.activeTimer.plannedMinutes * 0.5));
    commitState({
      ...curr,
      activeTimer: {
        ...curr.activeTimer,
        plannedMinutes: minMins,
        remainingSeconds: Math.min(curr.activeTimer.remainingSeconds, minMins * 60),
      },
      timeBlocks: curr.timeBlocks.map((b) =>
        b.id === curr.activeTimer?.blockId
          ? { ...b, scopeVariant: 'minimum', estimatedDurationMinutes: minMins, actualDurationMinutes: minMins, updatedAt: Date.now() }
          : b
      ),
    });
    showToast('Scaled active sprint calmly to Minimum Scope');
  }, [commitState, showToast]);

  const extendActiveTimer = useCallback((extraMinutes: number) => {
    if (!Number.isFinite(extraMinutes) || extraMinutes <= 0) return;
    const safeExtra = Math.round(extraMinutes);
    const curr = stateRef.current;
    if (!curr.activeTimer) return;
    commitState({
      ...curr,
      activeTimer: {
        ...curr.activeTimer,
        plannedMinutes: curr.activeTimer.plannedMinutes + safeExtra,
        remainingSeconds: curr.activeTimer.remainingSeconds + safeExtra * 60,
      },
    });
  }, [commitState]);

  const finishActiveTimer = useCallback(
    (outcome: 'completed' | 'partly_done' | 'interrupted', notes?: string) => {
      const today = todayStr();
      const now = Date.now();
      const curr = stateRef.current;
      const timer = curr.activeTimer;
      if (!timer) return;
      pushEcoSnapshot(curr);
      const actualMins = Math.max(1, Math.round(timer.elapsedSeconds / 60) || timer.plannedMinutes);
      const res = applyTimeBlockCompletedCascade(curr, timer.blockId, {
        outcome,
        actualMinutes: actualMins,
        notes,
        today,
        nowMs: now,
      });
      const nextJournal =
        notes?.trim()
          ? [
              {
                id: nextId('jr'),
                d: today,
                m: 4,
                type: 'daily_reflection' as const,
                t: `[Focus Check-In · ${timer.title} (${actualMins}m, ${outcome})]: ${notes.trim()}`,
                tags: [timer.category, 'focus'],
                linkedEntityLabels: [timer.title],
                folder: 'active' as const,
                timestamp: now,
              },
              ...res.nextState.jr,
            ]
          : res.nextState.jr;
      commitState({
        ...res.nextState,
        activeTimer: null,
        jr: nextJournal,
      });
      showToast(res.summary);
    },
    [commitState, nextId, pushEcoSnapshot, showToast]
  );

  const cancelActiveTimer = useCallback(() => {
    const curr = stateRef.current;
    commitState({
      ...curr,
      timeBlocks: curr.timeBlocks.map((b) =>
        b.id === curr.activeTimer?.blockId && b.status === 'inProgress' ? { ...b, status: 'planned' } : b
      ),
      activeTimer: null,
    });
    showToast('Timer stopped — block returned to schedule');
  }, [commitState, showToast]);

  const logUnplannedTime = useCallback(
    (log: Omit<UnplannedTimeLog, 'id'>) => {
      const now = Date.now();
      const curr = stateRef.current;
      const rewarded = applyPacedReward(curr, {
        actionKey: 'unplanned_time',
        rawXp: 5,
        rawCoins: 0,
        entityId: `upl_${log.title}`,
        today: log.date,
        nowMs: now,
      });
      commitState({
        ...rewarded.nextState,
        unplannedTimeLogs: [{ ...log, id: nextId('upl') }, ...rewarded.nextState.unplannedTimeLogs],
      });
      showToast(
        rewarded.awardedXp > 0
          ? `Logged retroactive time record (+${rewarded.awardedXp} XP)`
          : 'Logged retroactive time record (daily XP pace cap reached)'
      );
    },
    [commitState, nextId, showToast]
  );

  const performDailyShutdown = useCallback(
    (dateStr: string, rolloverToTomorrow: boolean, noteText: string) => {
      const tomorrow = addDays(dateStr, 1);
      const now = Date.now();
      const curr = stateRef.current;
      const rewarded = applyPacedReward(curr, {
        actionKey: 'daily_shutdown',
        rawXp: 15,
        rawCoins: 3,
        entityId: 'shutdown_ritual',
        today: dateStr,
        nowMs: now,
      });
      const rolled = rewarded.nextState.timeBlocks.map((b) => {
        if (b.date === dateStr && b.inTimeline && !b.completed && b.status !== 'skipped') {
          return rolloverToTomorrow ? { ...b, date: tomorrow, updatedAt: now } : { ...b, inTimeline: false, scheduledTime: '', updatedAt: now };
        }
        return b;
      });
      const nextJr = noteText.trim()
        ? [
            {
              id: nextId('jr'),
              d: dateStr,
              m: 4,
              type: 'stoic_evening' as const,
              t: noteText.trim(),
              tags: ['shutdown', 'review'],
              linkedEntityLabels: ['Daily Shutdown'],
              folder: 'active' as const,
              timestamp: now,
            },
            ...rewarded.nextState.jr,
          ]
        : rewarded.nextState.jr;
      commitState({
        ...rewarded.nextState,
        timeBlocks: rolled,
        dayNotes: { ...rewarded.nextState.dayNotes, [dateStr]: noteText.trim() || rewarded.nextState.dayNotes[dateStr] || '' },
        jr: nextJr,
      });
      showToast(
        rewarded.awardedXp > 0
          ? `Daily shutdown complete — carryover & reflection saved (+${rewarded.awardedXp} XP)`
          : 'Daily shutdown complete — carryover & reflection saved'
      );
    },
    [commitState, nextId, showToast]
  );

  const addFutureHorizonPlan = useCallback(
    (title: string, startDate: string, startTime?: string, location?: string) => {
      if (!title.trim()) return;
      const curr = stateRef.current;
      commitState({
        ...curr,
        futureHorizonPlans: [
          ...curr.futureHorizonPlans,
          {
            id: nextId('fhp'),
            title: title.trim(),
            startDate,
            startTime: startTime?.trim() || undefined,
            location: location?.trim() || undefined,
            done: false,
          },
        ],
      });
      showToast('Added future horizon plan');
    },
    [commitState, nextId, showToast]
  );

  const toggleFutureHorizonPlan = useCallback((id: string) => {
    const curr = stateRef.current;
    commitState({
      ...curr,
      futureHorizonPlans: curr.futureHorizonPlans.map((p) => (p.id === id ? { ...p, done: !p.done } : p)),
    });
  }, [commitState]);

  // === GROWTH HUBS ===
  const updateDomainScorecard = useCallback(
    (
      domainId: string,
      patch: {
        currentScore: number;
        targetScore: number;
        ifThenCue: string;
        woopObstacle: string;
        vision: string;
        desiredOutcome: string;
      }
    ) => {
      const today = todayStr();
      const curr = stateRef.current;
      commitState({
        ...curr,
        connectedDomains: curr.connectedDomains.map((d) => {
          if (d.id !== domainId) return d;
          const prevStatus = d.baseline.status;
          const wasMeasured = prevStatus === 'measured' || prevStatus === 'reassessed';
          const nextCount = wasMeasured
            ? Math.max(d.baseline.assessmentCount ?? 1, 1) + 1
            : Math.max(d.baseline.assessmentCount ?? 0, 1);
          return {
            ...d,
            vision: patch.vision,
            desiredOutcome: patch.desiredOutcome,
            baseline: {
              ...d.baseline,
              status: 'measured',
              currentScore: Number.isFinite(patch.currentScore)
                ? Math.max(0, Math.min(10, patch.currentScore))
                : d.baseline.currentScore,
              targetScore: Number.isFinite(patch.targetScore)
                ? Math.max(1, Math.min(10, patch.targetScore))
                : d.baseline.targetScore,
              ifThenCue: patch.ifThenCue,
              woopObstacle: patch.woopObstacle,
              lastAssessedDate: today,
              assessmentCount: nextCount,
              previousScore: wasMeasured ? d.baseline.currentScore : d.baseline.previousScore,
              previousAssessedDate: wasMeasured
                ? d.baseline.lastAssessedDate ?? d.baseline.previousAssessedDate
                : d.baseline.previousAssessedDate,
            },
            updatedAt: Date.now(),
          };
        }),
      });
      showToast('Updated Transformation domain scorecard & WOOP cue');
    },
    [commitState, showToast]
  );

  const startTransformationCycle = useCallback(
    (domainIds: string[], durationDays: 7 | 30 | 60 | 90, focusCue: string) => {
      if (domainIds.length === 0) return;
      const start = todayStr();
      const end = addDays(start, durationDays);
      const curr = stateRef.current;
      const cyc: TransformationCycle = {
        id: nextId('cyc'),
        title: `${durationDays}-Day Focus Cycle`,
        domainIds,
        durationDays,
        startDate: start,
        endDate: end,
        status: 'active',
        weeklyFocusCue: focusCue.trim() || 'Protect your priority circadian focus window.',
        createdAt: Date.now(),
      };
      commitState({
        ...curr,
        transformationCycles: [cyc, ...curr.transformationCycles],
      });
      showToast(`Started ${durationDays}-day Transformation Cycle`);
    },
    [commitState, nextId, showToast]
  );

  const generateCycleActionBundle = useCallback(
    (cycleId: string) => {
      const today = todayStr();
      const curr = stateRef.current;
      const cyc = curr.transformationCycles.find((c) => c.id === cycleId);
      if (!cyc) return;
      const primaryDomain = curr.connectedDomains.find((d) => d.id === cyc.domainIds[0]) ?? curr.connectedDomains[0];
      if (!primaryDomain) return;

      const targetId = nextId('tgt_cyc');
      const newTarget: MeasurableTarget = {
        id: targetId,
        title: `${primaryDomain.name}: ${cyc.durationDays}d Cycle Actions`,
        domainKey: primaryDomain.key,
        unit: 'sessions',
        currentValue: 0,
        targetValue: Math.max(4, Math.round(cyc.durationDays / 3)),
        status: 'active',
        milestones: [
          { id: nextId('ms_1'), title: 'First 3 sessions scheduled & done', completed: false },
          { id: nextId('ms_2'), title: 'Mid-cycle score re-check (+1 pt)', completed: false },
        ],
      };

      const energy: TimeBlockEnergy = primaryDomain.category === 'competence' ? 'deep' : 'calm';
      const slot = autoSlotBestWindow(curr.timeBlocks, today, 45, energy, curr.circadianConfig);
      const blockId = nextId('tb_cyc');
      const newBlock: TimeBlockTask = {
        id: blockId,
        title: `${primaryDomain.name} Cycle Sprint`,
        category: primaryDomain.category === 'competence' ? 'deep-work' : 'health',
        estimatedDurationMinutes: 45,
        actualDurationMinutes: 45,
        scheduledTime: slot.startTime,
        plannedEndTime: calculateEndTime(slot.startTime, 45),
        date: today,
        completed: false,
        status: 'planned',
        inTimeline: true,
        energy,
        scopeVariant: 'standard',
        minimumMinutes: 20,
        standardMinutes: 45,
        stretchMinutes: 60,
        checklist: [],
        woopObstacle: primaryDomain.baseline.woopObstacle,
        woopPlan: primaryDomain.baseline.ifThenCue,
        linkedEntityType: 'target',
        linkedEntityId: targetId,
        updatedAt: Date.now(),
      };

      commitState({
        ...curr,
        measurableTargets: [newTarget, ...curr.measurableTargets],
        timeBlocks: [...curr.timeBlocks, newBlock],
        connectedDomains: curr.connectedDomains.map((d) =>
          d.id === primaryDomain.id
            ? { ...d, linkedTargetIds: [...d.linkedTargetIds, targetId], linkedBlockIds: [...d.linkedBlockIds, blockId] }
            : d
        ),
      });
      showToast(`Spawned linked Target + ${slot.startTime} Sky Calendar block for ${primaryDomain.name}`);
    },
    [commitState, nextId, showToast]
  );

  const completeTransformationCycle = useCallback(
    (cycleId: string, notes: string) => {
      const today = todayStr();
      const now = Date.now();
      const curr = stateRef.current;
      const rewarded = applyPacedReward(curr, {
        actionKey: 'transformation_cycle',
        rawXp: 40,
        rawCoins: 15,
        entityId: cycleId,
        today,
        nowMs: now,
        isMilestoneExempt: true,
      });
      commitState({
        ...rewarded.nextState,
        transformationCycles: rewarded.nextState.transformationCycles.map((c) =>
          c.id === cycleId ? { ...c, status: 'completed', reflectionNotes: notes.trim() } : c
        ),
        jr: [
          {
            id: nextId('jr_cyc'),
            d: today,
            m: 5,
            type: 'daily_reflection',
            t: `Cycle Retrospective: ${notes.trim() || 'Completed focus cycle with steady execution.'}`,
            tags: ['transformation', 'retrospective'],
            linkedEntityLabels: ['Transformation Cycle'],
            folder: 'active',
            timestamp: now,
          },
          ...rewarded.nextState.jr,
        ],
      });
      showToast('Cycle completed & saved to Journal (+40 XP · +15 coins)');
    },
    [commitState, nextId, showToast]
  );

  const addCompoundingMetric = useCallback(
    (
      title: string,
      unit: string,
      targetValue: number,
      linkedHabitId?: string,
      linkedCategory?: string
    ) => {
      if (!title.trim()) return;
      const curr = stateRef.current;
      const safeTarget = Number.isFinite(targetValue) ? Math.max(1, targetValue) : 30;
      commitState({
        ...curr,
        compoundingMetrics: [
          ...curr.compoundingMetrics,
          {
            id: nextId('cmp'),
            title: title.trim(),
            unit: unit.trim() || 'reps',
            baselineValue: 0,
            targetValue: safeTarget,
            currentValue: 0,
            linkedHabitId,
            linkedCategory,
            autoCreditEnabled: Boolean(linkedHabitId || linkedCategory),
            cumulativeHistory: [],
          },
        ],
      });
      showToast(`Created compounding curve '${title.trim()}'`);
    },
    [commitState, nextId, showToast]
  );

  const linkCompoundingHabit = useCallback(
    (metricId: string, habitId: string | undefined) => {
      const curr = stateRef.current;
      commitState({
        ...curr,
        compoundingMetrics: curr.compoundingMetrics.map((m) =>
          m.id === metricId ? { ...m, linkedHabitId: habitId || undefined, autoCreditEnabled: Boolean(habitId || m.linkedCategory) } : m
        ),
      });
      showToast(habitId ? 'Linked compounding metric to habit auto-credit' : 'Unlinked habit');
    },
    [commitState, showToast]
  );

  const logCompoundingDelta = useCallback(
    (metricId: string, delta: number) => {
      if (!Number.isFinite(delta) || delta === 0) return;
      const today = todayStr();
      const curr = stateRef.current;
      const rewarded = applyPacedReward(curr, {
        actionKey: 'compounding_delta',
        rawXp: 10,
        rawCoins: 1,
        entityId: metricId,
        today,
      });
      commitState({
        ...rewarded.nextState,
        compoundingMetrics: rewarded.nextState.compoundingMetrics.map((m) => {
          if (m.id !== metricId) return m;
          const baseVal = Number.isFinite(m.currentValue) ? m.currentValue : 0;
          const next = Math.max(0, Math.round((baseVal + delta) * 10) / 10);
          return {
            ...m,
            currentValue: next,
            cumulativeHistory: [...m.cumulativeHistory, { date: today, delta, value: next }].slice(-365),
          };
        }),
      });
      showToast(`Logged compounding increment (+${rewarded.awardedXp} XP)`);
    },
    [commitState, showToast]
  );

  const addExploration = useCallback(
    (title: string, description: string, domainKey: string, minutes: number) => {
      if (!title.trim()) return;
      const curr = stateRef.current;
      const safeMins = Number.isFinite(minutes) ? Math.max(10, Math.min(480, Math.round(minutes))) : 25;
      commitState({
        ...curr,
        explorationItems: [
          {
            id: nextId('exp'),
            title: title.trim(),
            description: description.trim(),
            domainKey,
            status: 'idea',
            priority: 'medium',
            estimatedMinutes: safeMins,
            researchQuestions: [],
          },
          ...curr.explorationItems,
        ],
      });
      showToast(`Added exploration '${title.trim()}'`);
    },
    [commitState, nextId, showToast]
  );

  const answerExplorationQuestion = useCallback((expId: string, qId: string, answer: string) => {
    const curr = stateRef.current;
    commitState({
      ...curr,
      explorationItems: curr.explorationItems.map((e) =>
        e.id === expId
          ? {
              ...e,
              status: e.status === 'idea' ? 'researching' : e.status,
              researchQuestions: e.researchQuestions.map((q) =>
                q.id === qId ? { ...q, answer, resolved: answer.trim().length > 0 } : q
              ),
            }
          : e
      ),
    });
  }, [commitState]);

  const launchExplorationMicroPilot = useCallback(
    (expId: string) => {
      const today = todayStr();
      const curr = stateRef.current;
      const exp = curr.explorationItems.find((e) => e.id === expId);
      if (!exp) return;
      const dur = Math.max(15, Math.min(45, exp.estimatedMinutes || 25));
      const slot = autoSlotBestWindow(curr.timeBlocks, today, dur, 'steady', curr.circadianConfig);
      const blockId = nextId('tb_exp');
      const pilotBlock: TimeBlockTask = {
        id: blockId,
        title: `7d Micro-Pilot: ${exp.title}`,
        category: 'learning',
        estimatedDurationMinutes: dur,
        actualDurationMinutes: dur,
        scheduledTime: slot.startTime,
        plannedEndTime: calculateEndTime(slot.startTime, dur),
        date: today,
        completed: false,
        status: 'planned',
        inTimeline: true,
        energy: 'steady',
        scopeVariant: 'minimum',
        minimumMinutes: 15,
        standardMinutes: dur,
        stretchMinutes: dur + 15,
        checklist: [{ id: nextId('pilot'), text: 'Run low-friction first trial', done: false }],
        linkedEntityType: 'exploration',
        linkedEntityId: exp.id,
        updatedAt: Date.now(),
      };
      commitState({
        ...curr,
        explorationItems: curr.explorationItems.map((e) =>
          e.id === expId ? { ...e, status: 'testing', microPilotStartDate: today, linkedBlockId: blockId } : e
        ),
        timeBlocks: [...curr.timeBlocks, pilotBlock],
      });
      showToast(`Scheduled 7-day Micro-Pilot on Sky Calendar at ${slot.startTime}`);
    },
    [commitState, nextId, showToast]
  );

  const commitExplorationToTarget = useCallback(
    (expId: string) => {
      const curr = stateRef.current;
      const exp = curr.explorationItems.find((e) => e.id === expId);
      if (!exp) return;
      const tgtId = nextId('tgt_exp');
      const nextTarget: MeasurableTarget = {
        id: tgtId,
        title: exp.title,
        domainKey: exp.domainKey,
        unit: 'sessions',
        currentValue: 0,
        targetValue: 10,
        direction: 'increase',
        status: 'active',
        milestones: [{ id: nextId('ms'), title: 'Complete first 3 committed sessions', completed: false }],
      };
      commitState({
        ...curr,
        explorationItems: curr.explorationItems.map((e) =>
          e.id === expId ? { ...e, status: 'committed', linkedGoalId: tgtId } : e
        ),
        measurableTargets: [nextTarget, ...curr.measurableTargets],
      });
      showToast('Promoted Exploration into active Progression Target');
    },
    [commitState, nextId, showToast]
  );

  const addMeasurableTarget = useCallback(
    (title: string, domainKey: string, unit: string, targetValue: number, direction: 'increase' | 'decrease' = 'increase') => {
      if (!title.trim()) return;
      const curr = stateRef.current;
      const safeGoal = Number.isFinite(targetValue) ? Math.max(1, targetValue) : 10;
      commitState({
        ...curr,
        measurableTargets: [
          {
            id: nextId('tgt'),
            title: title.trim(),
            domainKey,
            unit: unit.trim() || 'units',
            currentValue: 0,
            targetValue: safeGoal,
            direction,
            status: 'active',
            milestones: [],
          },
          ...curr.measurableTargets,
        ],
      });
      showToast('Added progression target');
    },
    [commitState, nextId, showToast]
  );

  const logTargetProgress = useCallback(
    (targetId: string, delta: number) => {
      if (!Number.isFinite(delta) || delta === 0) return;
      const today = todayStr();
      const curr = stateRef.current;
      const rewarded = applyPacedReward(curr, {
        actionKey: 'target_progress',
        rawXp: 15,
        rawCoins: 2,
        entityId: targetId,
        today,
      });
      commitState({
        ...rewarded.nextState,
        measurableTargets: rewarded.nextState.measurableTargets.map((t) => {
          if (t.id !== targetId) return t;
          const base = Number.isFinite(t.currentValue) ? t.currentValue : 0;
          const next = Math.max(0, Math.round((base + delta) * 100) / 100);
          const reached = t.direction === 'decrease' ? next <= t.targetValue : next >= t.targetValue;
          return { ...t, currentValue: next, status: reached ? 'completed' : 'active' };
        }),
      });
      showToast(`Target progress updated (+${rewarded.awardedXp} XP)`);
    },
    [commitState, showToast]
  );

  const toggleTargetMilestone = useCallback((targetId: string, milestoneId: string) => {
    const curr = stateRef.current;
    commitState({
      ...curr,
      measurableTargets: curr.measurableTargets.map((t) =>
        t.id === targetId
          ? {
              ...t,
              milestones: t.milestones.map((m) => (m.id === milestoneId ? { ...m, completed: !m.completed } : m)),
            }
          : t
      ),
    });
  }, [commitState]);

  const addRoadmapGoal = useCallback(
    (title: string, domainId: string, horizon: RoadmapGoal['horizon'], why: string) => {
      if (!title.trim()) return;
      const curr = stateRef.current;
      const goal: RoadmapGoal = {
        id: nextId('rm'),
        title: title.trim(),
        domainId,
        horizon,
        why: why.trim() || 'Build steady long-term momentum.',
        status: 'active',
        milestones: [
          { id: nextId('rm_m1'), title: 'Complete first 7-day starter block', done: false },
          { id: nextId('rm_m2'), title: 'Review midpoint friction', done: false },
        ],
        notes: [],
      };
      commitState({ ...curr, roadmapGoals: [goal, ...curr.roadmapGoals] });
      showToast(`Added Roadmap goal '${goal.title}'`);
    },
    [commitState, nextId, showToast]
  );

  const toggleRoadmapMilestone = useCallback(
    (goalId: string, milestoneId: string) => {
      const curr = stateRef.current;
      commitState({
        ...curr,
        roadmapGoals: curr.roadmapGoals.map((g) => {
          if (g.id !== goalId) return g;
          const nextMs = g.milestones.map((m) => (m.id === milestoneId ? { ...m, done: !m.done } : m));
          const allDone = nextMs.length > 0 && nextMs.every((m) => m.done);
          return { ...g, milestones: nextMs, status: allDone ? 'completed' : 'active' };
        }),
      });
      showToast('Updated roadmap milestone');
    },
    [commitState, showToast]
  );

  // === LIBRARY (BOOKS & VIDEOS) ===
  const logBookPages = useCallback(
    (bookId: string, pagesReadDelta: number) => {
      if (!Number.isFinite(pagesReadDelta) || pagesReadDelta <= 0) return;
      const safeDelta = Math.round(pagesReadDelta);
      const today = todayStr();
      const curr = stateRef.current;
      const rewarded = applyPacedReward(curr, {
        actionKey: 'reading_log',
        rawXp: 15,
        rawCoins: 2,
        entityId: bookId,
        today,
      });
      commitState({
        ...rewarded.nextState,
        bookResources: rewarded.nextState.bookResources.map((b) => {
          if (b.id !== bookId) return b;
          const nextPage = Math.min(b.totalPages, Math.max(0, b.currentPage + safeDelta));
          return { ...b, currentPage: nextPage, status: nextPage >= b.totalPages ? 'finished' : 'reading' };
        }),
        weeklyQuests: advanceWeeklyQuests(rewarded.nextState.weeklyQuests, 'learning', 1),
      });
      showToast(`Logged +${safeDelta} pages (+${rewarded.awardedXp} XP)`);
    },
    [commitState, showToast]
  );

  const addBookResource = useCallback(
    (title: string, author: string, totalPages: number, domainKey: string, takeaway = '') => {
      if (!title.trim()) return;
      const safePages = Math.round(parseSafeNumberInput(totalPages, 200, 1, 20_000));
      const curr = stateRef.current;
      const book: BookResource = {
        id: nextId('bk'),
        title: title.trim(),
        author: author.trim() || 'Independent',
        totalPages: safePages,
        currentPage: 0,
        domainKey,
        status: 'reading',
        keyTakeaway: takeaway.trim(),
        chapters: [],
        quotes: [],
      };
      commitState({ ...curr, bookResources: [book, ...curr.bookResources] });
      showToast(`Added '${book.title}' to Library`);
    },
    [commitState, nextId, showToast]
  );

  const toggleBookChapter = useCallback(
    (bookId: string, chapterId: string) => {
      const curr = stateRef.current;
      commitState({
        ...curr,
        bookResources: curr.bookResources.map((b) =>
          b.id === bookId
            ? { ...b, chapters: b.chapters.map((c) => (c.id === chapterId ? { ...c, read: !c.read } : c)) }
            : b
        ),
      });
    },
    [commitState]
  );

  const addBookChapter = useCallback(
    (bookId: string, title: string, summary: string) => {
      if (!title.trim()) return;
      const curr = stateRef.current;
      commitState({
        ...curr,
        bookResources: curr.bookResources.map((b) =>
          b.id === bookId
            ? {
                ...b,
                chapters: [
                  ...b.chapters,
                  { id: nextId('ch'), title: title.trim(), summary: summary.trim(), read: false },
                ],
              }
            : b
        ),
      });
      showToast('Added book chapter note');
    },
    [commitState, nextId, showToast]
  );

  const toggleBookFavorite = useCallback(
    (bookId: string) => {
      const curr = stateRef.current;
      commitState({
        ...curr,
        bookResources: curr.bookResources.map((b) => (b.id === bookId ? { ...b, favorite: !b.favorite } : b)),
      });
    },
    [commitState]
  );

  const addBookQuote = useCallback(
    (bookId: string, quote: string) => {
      if (!quote.trim()) return;
      const curr = stateRef.current;
      commitState({
        ...curr,
        bookResources: curr.bookResources.map((b) =>
          b.id === bookId ? { ...b, quotes: [...(b.quotes ?? []), quote.trim()] } : b
        ),
      });
      showToast('Saved highlight quote');
    },
    [commitState, showToast]
  );

  const updateVideoProgress = useCallback(
    (videoId: string, watchedSeconds: number) => {
      const curr = stateRef.current;
      const res = applyVideoWatchProgress(curr, {
        videoId,
        watchedSeconds,
        today: todayStr(),
        nowMs: Date.now(),
      });
      if (!res.changed) return;
      commitState(res.nextState);
      showToast(
        res.awardedXp > 0
          ? `Updated course watch progress (+${res.awardedXp} XP)`
          : 'Updated course watch progress'
      );
    },
    [commitState, showToast]
  );

  const addVideoCourse = useCallback(
    (title: string, instructor: string, platform: string, durationMinutes: number, domainKey: string) => {
      if (!title.trim()) return;
      const safeMins = Math.round(parseSafeNumberInput(durationMinutes, 30, 1, 2400));
      const curr = stateRef.current;
      const vid: VideoCourseItem = {
        id: nextId('vid'),
        title: title.trim(),
        instructor: instructor.trim() || 'Independent',
        platform: platform.trim() || 'Course',
        durationSeconds: Math.max(60, safeMins * 60),
        watchedSeconds: 0,
        completed: false,
        domainKey,
      };
      commitState({ ...curr, videoResources: [vid, ...curr.videoResources] });
      showToast(`Added '${vid.title}' to Video Vault`);
    },
    [commitState, nextId, showToast]
  );

  // === BODY & CALISTHENICS ===
  const logCalisthenicsSet = useCallback(
    (exerciseId: string) => {
      const today = todayStr();
      const now = Date.now();
      const curr = stateRef.current;
      const rewarded = applyPacedReward(curr, {
        actionKey: 'calisthenics_set',
        rawXp: 15,
        rawCoins: 2,
        entityId: exerciseId,
        today,
        nowMs: now,
      });
      commitState({
        ...rewarded.nextState,
        calisthenicsExercises: rewarded.nextState.calisthenicsExercises.map((ex) =>
          ex.id === exerciseId ? { ...ex, sessionsCompleted: ex.sessionsCompleted + 1, lastLoggedDate: today } : ex
        ),
        weeklyQuests: advanceWeeklyQuests(rewarded.nextState.weeklyQuests, 'vitality', 1),
      });
      showToast(
        rewarded.awardedXp > 0
          ? `Logged workout set (+${rewarded.awardedXp} XP)`
          : 'Logged workout set (daily XP pace cap reached)'
      );
    },
    [commitState, showToast]
  );

  const completeWorkoutSession = useCallback(
    (input: {
      routineName: string;
      routineId?: string;
      durationMinutes: number;
      overallRpe: number;
      exercises: WorkoutExerciseLog[];
      notes?: string;
    }) => {
      const today = todayStr();
      const now = Date.now();
      const curr = stateRef.current;
      const res = evaluateAndSaveWorkoutSession(curr, { ...input, today, nowMs: now });
      if (!res.saved) {
        showToast(res.summary);
        return { prs: [], summary: res.summary, saved: false };
      }
      pushEcoSnapshot(curr);
      commitState(res.nextState);
      showToast(res.summary);
      return { prs: res.prs, summary: res.summary, saved: true };
    },
    [commitState, pushEcoSnapshot, showToast]
  );

  const addExerciseItem = useCallback(
    (input: {
      name: string;
      pattern: CalisthenicsExercise['pattern'];
      equipment: string;
      defaultSets: number;
      defaultReps: number;
      defaultWeightKg?: number;
    }) => {
      if (!input.name.trim()) return;
      const curr = stateRef.current;
      const ex: CalisthenicsExercise = {
        id: nextId('cal'),
        name: input.name.trim(),
        pattern: input.pattern,
        equipment: input.equipment.trim() || 'Bodyweight',
        currentLevel: 1,
        targetReps: `${input.defaultSets} x ${input.defaultReps}`,
        defaultSets: input.defaultSets,
        defaultReps: input.defaultReps,
        defaultWeightKg: input.defaultWeightKg,
        defaultRestSeconds: 75,
        formCues: ['Control full range cleanly'],
        sessionsCompleted: 0,
      };
      commitState({ ...curr, calisthenicsExercises: [...curr.calisthenicsExercises, ex] });
      showToast(`Added '${ex.name}' to exercise library`);
    },
    [commitState, nextId, showToast]
  );

  const addWorkoutTemplate = useCallback(
    (input: Omit<WorkoutRoutineTemplate, 'id'>) => {
      const curr = stateRef.current;
      commitState({
        ...curr,
        workoutTemplates: [{ ...input, id: nextId('tpl') }, ...curr.workoutTemplates],
      });
      showToast(`Saved routine '${input.name}'`);
    },
    [commitState, nextId, showToast]
  );

  // === DIGITAL & RELATIONSHIPS & IMPACT ===
  const logScreenSession = useCallback(
    (appCategory: string, minutes: number, intentional: boolean) => {
      if (!Number.isFinite(minutes) || minutes <= 0) return;
      const safeMins = Math.round(minutes);
      const today = todayStr();
      const curr = stateRef.current;
      commitState({
        ...curr,
        screenTimeSessions: [
          { id: nextId('st'), date: today, appCategory: appCategory.trim() || 'Phone Use', minutes: safeMins, intentional },
          ...curr.screenTimeSessions,
        ],
      });
      showToast(`Logged ${safeMins}m digital wellbeing session`);
    },
    [commitState, nextId, showToast]
  );

  const logRelationshipTouchpoint = useCallback(
    (contactId: string, channelUsed?: string, note?: string) => {
      const today = todayStr();
      const curr = stateRef.current;
      const contact = curr.relationshipContacts.find((c) => c.id === contactId);
      const rewarded = applyPacedReward(curr, {
        actionKey: 'relationship_checkin',
        rawXp: 15,
        rawCoins: 2,
        entityId: contactId,
        today,
      });
      commitState({
        ...rewarded.nextState,
        relationshipContacts: rewarded.nextState.relationshipContacts.map((c) =>
          c.id === contactId
            ? {
                ...c,
                lastContactDate: today,
                totalCheckIns: (c.totalCheckIns ?? 0) + 1,
                note: note?.trim() ? note.trim() : c.note,
              }
            : c
        ),
        goodDeeds: contact
          ? [
              {
                id: nextId('gd_rel'),
                date: today,
                title: `Connected with ${contact.name}${channelUsed ? ` via ${channelUsed}` : ''}`,
                recipient: contact.name,
                notes: note?.trim(),
              },
              ...rewarded.nextState.goodDeeds,
            ]
          : rewarded.nextState.goodDeeds,
      });
      showToast('Logged relationship check-in (+15 XP · synced to Impact log)');
    },
    [commitState, nextId, showToast]
  );

  const addRelationshipContact = useCallback(
    (name: string, circle: 'family' | 'close_friend' | 'mentor' | 'community', cadenceDays: number, note = '') => {
      if (!name.trim()) return;
      const curr = stateRef.current;
      commitState({
        ...curr,
        relationshipContacts: [
          {
            id: nextId('rel'),
            name: name.trim(),
            circle,
            cadenceDays: Math.max(1, Number.isFinite(cadenceDays) ? Math.round(cadenceDays) : 14),
            lastContactDate: todayStr(),
            preferredChannel: 'message',
            note: note.trim(),
            totalCheckIns: 0,
          },
          ...curr.relationshipContacts,
        ],
      });
      showToast(`Added '${name.trim()}' to Relationship Pulse`);
    },
    [commitState, nextId, showToast]
  );

  const addGoodDeed = useCallback(
    (title: string, recipient: string, notes?: string) => {
      if (!title.trim()) return;
      const today = todayStr();
      const curr = stateRef.current;
      const deedId = nextId('gd');
      const rewarded = applyPacedReward(curr, {
        actionKey: 'good_deed',
        rawXp: 15,
        rawCoins: 3,
        entityId: deedId,
        today,
      });
      commitState({
        ...rewarded.nextState,
        goodDeeds: [
          { id: deedId, date: today, title: title.trim(), recipient: recipient.trim() || 'Someone', notes: notes?.trim() },
          ...rewarded.nextState.goodDeeds,
        ],
        weeklyQuests: advanceWeeklyQuests(rewarded.nextState.weeklyQuests, 'resilience', 1),
      });
      showToast('Kindness deed logged (+15 XP)');
    },
    [commitState, nextId, showToast]
  );

  // === RECALL & FEYNMAN STUDIO ===
  const reviewLearnedItem = useCallback(
    (itemId: string, quality: number) => {
      const today = todayStr();
      const curr = stateRef.current;
      const rewarded = applyPacedReward(curr, {
        actionKey: 'recall_review',
        rawXp: 12,
        rawCoins: 2,
        entityId: itemId,
        today,
      });
      commitState({
        ...rewarded.nextState,
        learnedItems: rewarded.nextState.learnedItems.map((i) => (i.id === itemId ? applySm2Review(i, quality, today) : i)),
        weeklyQuests: advanceWeeklyQuests(rewarded.nextState.weeklyQuests, 'learning', 1),
      });
      showToast('Recall graded & next SM-2 interval scheduled (+12 XP)');
    },
    [commitState, showToast]
  );

  const addLearnedItem = useCallback(
    (title: string, takeaway: string, prompt: string, answer: string, pillarId: string, category = 'General') => {
      if (!title.trim()) return;
      const curr = stateRef.current;
      commitState({
        ...curr,
        learnedItems: [
          {
            id: nextId('lrn'),
            title: title.trim(),
            takeaway: takeaway.trim(),
            prompt: prompt.trim() || `Explain ${title.trim()} simply`,
            answer: answer.trim(),
            pillarId,
            category,
            easeFactor: 2.5,
            intervalDays: 1,
            repetitions: 0,
            nextReviewDate: todayStr(),
          },
          ...curr.learnedItems,
        ],
      });
      showToast('Added concept to Recall & Feynman vault');
    },
    [commitState, nextId, showToast]
  );

  const recordFeynmanAttempt = useCallback(
    (input: {
      topicId: string;
      modeId: string;
      explanationText: string;
      confidence1to5: number;
      difficulty: FeynmanAttempt['difficulty'];
      missingPieceNote: string;
    }) => {
      const today = todayStr();
      const now = Date.now();
      const curr = stateRef.current;
      const cal = evaluateFeynmanCalibration(input.confidence1to5, input.difficulty, input.explanationText);
      const nextReview = addDays(today, cal.intervalDays);

      const topic = curr.learnedItems.find((i) => i.id === input.topicId);
      const sm2Qual = input.difficulty === 'hard' ? 2 : input.difficulty === 'fuzzy' ? 3 : input.difficulty === 'good' ? 4 : 5;
      const rewarded = applyPacedReward(curr, {
        actionKey: 'feynman_capture',
        rawXp: 20,
        rawCoins: 3,
        entityId: input.topicId,
        today,
        nowMs: now,
      });
      const attempt: FeynmanAttempt = {
        id: nextId('fey'),
        topicId: input.topicId,
        topicTitle: topic?.title ?? 'Concept',
        modeId: input.modeId,
        explanationText: input.explanationText.trim(),
        confidence1to5: input.confidence1to5,
        difficulty: input.difficulty,
        missingPieceNote: input.missingPieceNote.trim(),
        date: today,
        nextReviewDate: nextReview,
        timestamp: now,
      };
      commitState({
        ...rewarded.nextState,
        feynmanAttempts: [attempt, ...rewarded.nextState.feynmanAttempts].slice(0, 200),
        learnedItems: rewarded.nextState.learnedItems.map((i) =>
          i.id === input.topicId ? applySm2Review(i, sm2Qual, today) : i
        ),
        weeklyQuests: advanceWeeklyQuests(rewarded.nextState.weeklyQuests, 'learning', 1),
        ecosystemFeed: appendEcosystemRipple(rewarded.nextState.ecosystemFeed, {
          dateStr: today,
          sourceHub: 'Feynman Studio',
          actionTitle: topic?.title ?? 'Feynman Explanation',
          summary: `${cal.label} · Next review ${nextReview} (+${rewarded.awardedXp} XP)`,
          affectedHubs: ['Feynman Studio', 'SM-2 Deck', 'Weekly Quests'],
          xpDelta: rewarded.awardedXp,
          coinsDelta: rewarded.awardedCoins,
        }),
      });
      showToast(`${cal.label} — scheduled next recall for ${nextReview}`);
      return cal;
    },
    [commitState, nextId, showToast]
  );

  // === LIFE SYSTEMS & VIRTUES ===
  const logLifeSystemAction = useCallback(
    (systemId: string, level: BlockScopeVariant) => {
      const today = todayStr();
      const now = Date.now();
      const curr = stateRef.current;
      pushEcoSnapshot(curr);
      const res = applyLifeSystemLoggedCascade(curr, systemId, level, today, now);
      commitState(res.nextState);
      showToast(res.summary);
    },
    [commitState, pushEcoSnapshot, showToast]
  );

  const updateSystemStatus = useCallback(
    (systemId: string, status: LifeSystem['status'], pausedReason?: string) => {
      const curr = stateRef.current;
      commitState({
        ...curr,
        systems: curr.systems.map((s) =>
          s.id === systemId ? { ...s, status, pausedReason: pausedReason ?? s.pausedReason } : s
        ),
      });
      showToast(`System marked ${status}`);
    },
    [commitState, showToast]
  );

  const reviewLifeSystem = useCallback(
    (systemId: string, effectiveness1to5: number, note: string) => {
      const today = todayStr();
      const curr = stateRef.current;
      commitState({
        ...curr,
        systems: curr.systems.map((s) =>
          s.id === systemId
            ? {
                ...s,
                reviewLogs: [
                  { date: today, effectiveness1to5, note: note.trim() },
                  ...(s.reviewLogs ?? []),
                ],
              }
            : s
        ),
      });
      showToast('Saved weekly effectiveness review');
    },
    [commitState, showToast]
  );

  const toggleVirtue = useCallback((key: string, date = todayStr()) => {
    const curr = stateRef.current;
    const exists = curr.virtueRecords.find((r) => r.date === date);
    const nextMap = { ...(exists?.virtues ?? {}), [key]: !(exists?.virtues?.[key] ?? false) };
    const updated = exists
      ? curr.virtueRecords.map((r) => (r.date === date ? { ...r, virtues: nextMap } : r))
      : [{ date, virtues: nextMap, eveningReflection: '' }, ...curr.virtueRecords];
    commitState({ ...curr, virtueRecords: updated });
  }, [commitState]);

  const saveVirtueEveningReflection = useCallback(
    (reflection: string, date = todayStr()) => {
      const curr = stateRef.current;
      const exists = curr.virtueRecords.find((r) => r.date === date);
      const updated = exists
        ? curr.virtueRecords.map((r) => (r.date === date ? { ...r, eveningReflection: reflection.trim() } : r))
        : [{ date, virtues: {}, eveningReflection: reflection.trim() }, ...curr.virtueRecords];
      commitState({
        ...curr,
        virtueRecords: updated,
        weeklyQuests: advanceWeeklyQuests(curr.weeklyQuests, 'resilience', 1),
      });
      showToast('Saved evening virtue reflection');
    },
    [commitState, showToast]
  );

  // === JOURNAL, URGE, ANTI-GOALS, REMINDERS ===
  const saveJournalEntry = useCallback(
    (entry: Omit<JournalEntry, 'id' | 'timestamp'>) => {
      if (!entry.t.trim()) return;
      const now = Date.now();
      const curr = stateRef.current;
      const rewarded = applyPacedReward(curr, {
        actionKey: 'journal_entry',
        rawXp: 15,
        rawCoins: 2,
        entityId: 'journal_entry',
        today: entry.d,
        nowMs: now,
      });
      commitState({
        ...rewarded.nextState,
        jr: [{ ...entry, id: nextId('jr'), folder: entry.folder ?? 'active', timestamp: now }, ...rewarded.nextState.jr],
        weeklyQuests: advanceWeeklyQuests(rewarded.nextState.weeklyQuests, 'resilience', 1),
      });
      showToast('Saved reflection entry (+15 XP)');
    },
    [commitState, nextId, showToast]
  );

  const updateJournalEntryFolder = useCallback((entryId: string, folder: 'active' | 'archived' | 'trash') => {
    const curr = stateRef.current;
    commitState({
      ...curr,
      jr: curr.jr.map((e) => (e.id === entryId ? { ...e, folder } : e)),
    });
  }, [commitState]);

  const logUrgeWave = useCallback(
    (trigger: string, pre: number, post: number, strategy: string, sensations: string[] = []) => {
      const today = todayStr();
      const now = Date.now();
      const curr = stateRef.current;
      const rewarded = applyPacedReward(curr, {
        actionKey: 'urge_surf',
        rawXp: 15,
        rawCoins: 2,
        entityId: 'urge_surf',
        today,
        nowMs: now,
      });
      commitState({
        ...rewarded.nextState,
        urges: [
          {
            id: nextId('u'),
            d: today,
            trigger: trigger || 'Stress wave',
            preIntensity: pre,
            postIntensity: post,
            sensations,
            strategy,
            timestamp: now,
          },
          ...rewarded.nextState.urges,
        ],
        weeklyQuests: advanceWeeklyQuests(rewarded.nextState.weeklyQuests, 'resilience', 1),
      });
      showToast('Urge wave surfed & logged (+15 XP)');
    },
    [commitState, nextId, showToast]
  );

  const addAntiGoal = useCallback(
    (input: Omit<AntiGoalItem, 'id' | 'cleanStreakDays' | 'lastCleanDate' | 'slipsToday'>) => {
      if (!input.name.trim()) return;
      const curr = stateRef.current;
      commitState({
        ...curr,
        antiGoals: [
          ...curr.antiGoals,
          {
            ...input,
            id: nextId('ag'),
            cleanStreakDays: 0,
            lastCleanDate: todayStr(),
            slipsToday: 0,
          },
        ],
      });
      showToast(`Added boundary '${input.name.trim()}'`);
    },
    [commitState, nextId, showToast]
  );

  const logAntiGoalCleanDay = useCallback(
    (id: string) => {
      const today = todayStr();
      const curr = stateRef.current;
      const rewarded = applyPacedReward(curr, {
        actionKey: 'antigoal_clean_day',
        rawXp: 15,
        rawCoins: 2,
        entityId: id,
        today,
      });
      commitState({
        ...rewarded.nextState,
        antiGoals: rewarded.nextState.antiGoals.map((a) =>
          a.id === id
            ? {
                ...a,
                cleanStreakDays: a.lastCleanDate === today ? a.cleanStreakDays : a.cleanStreakDays + 1,
                lastCleanDate: today,
              }
            : a
        ),
      });
      showToast('Clean day protected (+15 XP)');
    },
    [commitState, showToast]
  );

  const logAntiGoalSlip = useCallback(
    (id: string) => {
      const curr = stateRef.current;
      commitState({
        ...curr,
        antiGoals: curr.antiGoals.map((a) =>
          a.id === id ? { ...a, cleanStreakDays: 0, slipsToday: a.slipsToday + 1 } : a
        ),
      });
      showToast('Reset cleanly without self-judgment — trigger noted');
    },
    [commitState, showToast]
  );

  const toggleReminder = useCallback((id: string) => {
    const curr = stateRef.current;
    commitState({
      ...curr,
      reminders: curr.reminders.map((r) => (r.id === id ? { ...r, enabled: !r.enabled } : r)),
    });
  }, [commitState]);

  const addReminder = useCallback(
    (title: string, time: string, category: string, hardAlarm: boolean): boolean => {
      if (!title.trim()) {
        showToast('Enter a reminder label first');
        return false;
      }
      const checkedTime = normalizeReminderTime(time || '09:00');
      if (!checkedTime.ok) {
        showToast(checkedTime.error);
        return false;
      }
      const curr = stateRef.current;
      commitState({
        ...curr,
        reminders: [
          ...curr.reminders,
          {
            id: nextId('rem'),
            title: title.trim(),
            time: checkedTime.time,
            days: [0, 1, 2, 3, 4, 5, 6],
            enabled: true,
            hardAlarm,
            category: category || 'general',
            deliveryMode: hardAlarm ? 'hard' : 'normal',
            snoozeMinutes: 5,
          },
        ],
      });
      showToast(`Added reminder '${title.trim()}' at ${checkedTime.time}`);
      return true;
    },
    [commitState, nextId, showToast]
  );

  const updateQuietHours = useCallback(
    (patch: Partial<QuietHoursConfig>) => {
      const curr = stateRef.current;
      commitState({
        ...curr,
        quietHours: {
          ...curr.quietHours,
          ...patch,
          channels: { ...curr.quietHours.channels, ...(patch.channels ?? {}) },
        },
      });
      showToast('Updated quiet hours settings');
    },
    [commitState, showToast]
  );

  // === GAMIFICATION, REWARD STORE, QUESTS, CONTRACTS ===
  const redeemReward = useCallback(
    (rewardId: string): boolean => {
      const res = redeemRewardStoreItem(stateRef.current, rewardId);
      commitState(res.nextState);
      showToast(res.message);
      return res.success;
    },
    [commitState, showToast]
  );

  const addCustomReward = useCallback(
    (title: string, description: string, costCoins: number, category: RewardStoreItem['category'], cooldownHours: number) => {
      if (!title.trim()) return;
      const safeCost = Math.round(parseSafeNumberInput(costCoins, 25, 1, 100_000));
      const safeCooldown = Math.round(parseSafeNumberInput(cooldownHours, 12, 0, 720));
      const curr = stateRef.current;
      commitState({
        ...curr,
        rewardCatalog: [
          ...curr.rewardCatalog,
          {
            id: nextId('rw'),
            title: title.trim(),
            description: description.trim() || 'Personal guilt-free reward',
            costCoins: safeCost,
            category,
            cooldownHours: safeCooldown,
          },
        ],
      });
      showToast(`Added '${title.trim()}' to Reward Store`);
    },
    [commitState, nextId, showToast]
  );

  const deleteCustomReward = useCallback(
    (rewardId: string) => {
      const curr = stateRef.current;
      commitState({
        ...curr,
        rewardCatalog: curr.rewardCatalog.filter((r) => r.id !== rewardId),
      });
      showToast('Removed reward item');
    },
    [commitState, showToast]
  );

  const activateRestDayShield = useCallback((): boolean => {
    const res = useRestDayShield(stateRef.current);
    commitState(res.nextState);
    showToast(res.message);
    return res.success;
  }, [commitState, showToast]);

  const claimQuest = useCallback(
    (questId: string): boolean => {
      const res = claimWeeklyQuest(stateRef.current, questId);
      commitState(res.nextState);
      showToast(res.message);
      return res.success;
    },
    [commitState, showToast]
  );

  const createContract = useCallback(
    (habitId: string, stakedCoins: number, targetDays: number): boolean => {
      const curr = stateRef.current;
      const habit = curr.nodes.find((n) => n.id === habitId);
      const res = createHabitContract(curr, habitId, habit?.n ?? 'Habit', stakedCoins, targetDays);
      commitState(res.nextState);
      showToast(res.message);
      return res.success;
    },
    [commitState, showToast]
  );

  const setDailyPaceCaps = useCallback(
    (softCap: number, hardCap: number) => {
      const safeSoft = Math.round(parseSafeNumberInput(softCap, 150, 60, 600));
      const safeHard = Math.round(parseSafeNumberInput(hardCap, 300, safeSoft + 50, 1200));
      commitState({ ...stateRef.current, dailyXpSoftCap: safeSoft, dailyXpHardCap: safeHard });
      showToast(`Pace caps updated: Soft ${safeSoft} XP / Hard ${safeHard} XP`);
    },
    [commitState, showToast]
  );

  const completeMorningRoutine = useCallback(() => {
    const today = todayStr();
    const curr = stateRef.current;
    const rewarded = applyPacedReward(curr, {
      actionKey: 'routine_complete',
      rawXp: 20,
      rawCoins: 4,
      entityId: curr.morningRoutine.id,
      today,
    });
    commitState({
      ...rewarded.nextState,
      morningRoutine: {
        ...rewarded.nextState.morningRoutine,
        lastCompletedDate: today,
      },
      weeklyQuests: advanceWeeklyQuests(rewarded.nextState.weeklyQuests, 'vitality', 1),
      ecosystemFeed: appendEcosystemRipple(rewarded.nextState.ecosystemFeed, {
        dateStr: today,
        sourceHub: 'Morning Routine',
        actionTitle: curr.morningRoutine.name,
        summary: `Completed guided start (+${rewarded.awardedXp} XP, +${rewarded.awardedCoins} coins)`,
        affectedHubs: ['Today', 'Weekly Quests'],
        xpDelta: rewarded.awardedXp,
        coinsDelta: rewarded.awardedCoins,
      }),
    });
    showToast(`Morning Grounding Flow complete (+${rewarded.awardedXp} XP)`);
  }, [commitState, showToast]);

  // === PLUGINS & BACKUPS ===
  const togglePluginEnabled = useCallback((pluginId: string) => {
    const curr = stateRef.current;
    commitState({
      ...curr,
      plugins: curr.plugins.map((p) => (p.id === pluginId ? { ...p, enabled: !p.enabled } : p)),
    });
  }, [commitState]);

  const runOfflinePlugin = useCallback(
    (pluginId: string) => {
      const today = todayStr();
      const curr = stateRef.current;
      const rewarded = applyPacedReward(curr, {
        actionKey: 'offline_plugin',
        rawXp: 10,
        rawCoins: 1,
        entityId: pluginId,
        today,
        nowMs: Date.now(),
      });
      commitState({
        ...rewarded.nextState,
        plugins: rewarded.nextState.plugins.map((p) => (p.id === pluginId ? { ...p, runsCount: p.runsCount + 1 } : p)),
      });
      showToast(
        rewarded.awardedXp > 0
          ? `Plugin routine completed (+${rewarded.awardedXp} XP)`
          : 'Plugin routine completed'
      );
    },
    [commitState, showToast]
  );

  const addOfflinePlugin = useCallback(
    (name: string, summary: string, slot: OfflinePluginItem['slot'], steps: string[]) => {
      if (!name.trim()) return;
      const curr = stateRef.current;
      commitState({
        ...curr,
        plugins: [
          {
            id: nextId('plg'),
            name: name.trim(),
            summary: summary.trim() || 'Custom offline routine bundle',
            slot,
            enabled: true,
            steps: steps.filter((s) => s.trim().length > 0),
            runsCount: 0,
          },
          ...curr.plugins,
        ],
      });
      showToast(`Created offline plugin '${name.trim()}'`);
    },
    [commitState, nextId, showToast]
  );

  const exportBackupJson = useCallback(() => JSON.stringify(stateRef.current, null, 2), []);

  const importBackupJson = useCallback(
    (raw: string): { ok: boolean; error?: string } => {
      const seed = createSeedState();
      const res = sanitizeImportedSnapshot(raw, seed);
      if (!res.ok) {
        return { ok: false, error: res.error };
      }
      ecosystemUndoRef.current = [];
      setCanUndoEcosystem(false);
      setMindMapUndoStack([]);
      commitState(res.state);
      showToast('Imported workspace backup cleanly');
      return { ok: true };
    },
    [commitState, showToast]
  );

  const resetDemoState = useCallback(() => {
    ecosystemUndoRef.current = [];
    setCanUndoEcosystem(false);
    setMindMapUndoStack([]);
    commitState(createSeedState());
    showToast('Reset workspace to clean initial seed');
  }, [commitState, showToast]);

  // ============================================================================
  // Money & Venture Pillar Actions
  // ============================================================================

  const mutateMoney = useCallback(
    (updater: (mp: MoneyPillarState, app: AppState) => MoneyPillarState) => {
      const curr = stateRef.current;
      const mp = sanitizeMoneyPillarState(curr.moneyPillar);
      const updated = updater(mp, curr);
      commitState({ ...curr, moneyPillar: { ...updated, lastUpdatedMs: Date.now() } });
    },
    [commitState]
  );

  const selectMoneyTab = useCallback(
    (tab: MoneyTabId) => mutateMoney((mp) => ({ ...mp, activeTab: tab })),
    [mutateMoney]
  );

  const toggleMoneyPrivacyMask = useCallback(
    () => mutateMoney((mp) => ({ ...mp, privacyMasked: !mp.privacyMasked })),
    [mutateMoney]
  );

  const setMoneyPrimaryCurrency = useCallback(
    (currencyCode: string) => {
      const norm = normalizeCurrencyCode(currencyCode);
      mutateMoney((mp) => ({
        ...mp,
        primaryCurrencyCode: norm,
        selfAssessment: { ...mp.selfAssessment, currencyCode: norm },
      }));
    },
    [mutateMoney]
  );

  const setMoneyMaxActiveVentures = useCallback(
    (maxActive: number) => {
      const clamped = Math.max(1, Math.min(5, Math.round(maxActive)));
      mutateMoney((mp) => ({ ...mp, maxActiveVentures: clamped }));
      showToast(`WIP ceiling set to ${clamped} active venture(s)`);
    },
    [mutateMoney, showToast]
  );

  const selectMoneyProgramme = useCallback(
    (programmeId: string) => mutateMoney((mp) => ({ ...mp, activePathwayId: programmeId })),
    [mutateMoney]
  );

  const selectMoneyTrackAndLesson = useCallback(
    (trackId: string, lessonId?: string) =>
      mutateMoney((mp) => ({
        ...mp,
        selectedTrackId: trackId,
        ...(lessonId ? { selectedLessonId: lessonId } : {}),
      })),
    [mutateMoney]
  );

  const selectMoneyVenture = useCallback(
    (ventureId: string | null) => mutateMoney((mp) => ({ ...mp, selectedVentureId: ventureId })),
    [mutateMoney]
  );

  const addMoneyAccount: AppContextValue['addMoneyAccount'] = useCallback(
    (input) => {
      const name = input.name.trim();
      if (!name) return;
      const nowMs = Date.now();
      mutateMoney((mp) => ({
        ...mp,
        accounts: [
          {
            id: nextId('macct'),
            name,
            scope: input.scope,
            kind: input.kind,
            currencyCode: normalizeCurrencyCode(input.currencyCode),
            openingBalanceMinor: Math.trunc(input.openingBalanceMinor || 0),
            notes: input.notes?.trim() ?? '',
            archived: false,
            createdAtMs: nowMs,
            updatedAtMs: nowMs,
          },
          ...mp.accounts,
        ],
      }));
      showToast(`Added account '${name}'`);
    },
    [mutateMoney, nextId, showToast]
  );

  const archiveMoneyAccount = useCallback(
    (accountId: string) => {
      mutateMoney((mp) => ({
        ...mp,
        accounts: mp.accounts.map((a) =>
          a.id === accountId ? { ...a, archived: !a.archived, updatedAtMs: Date.now() } : a
        ),
      }));
    },
    [mutateMoney]
  );

  const addMoneyTransaction: AppContextValue['addMoneyTransaction'] = useCallback(
    (input) => {
      const amt = Math.max(0, Math.trunc(input.amountMinor || 0));
      if (amt <= 0) return;
      const nowMs = Date.now();
      mutateMoney((mp) => ({
        ...mp,
        transactions: [
          {
            id: nextId('mtx'),
            dateStr: input.dateStr || todayStr(),
            scope: input.scope,
            direction: input.direction,
            status: input.status,
            amountMinor: amt,
            currencyCode: normalizeCurrencyCode(input.currencyCode),
            category: input.category.trim() || 'General',
            accountId: input.accountId,
            toAccountId: input.toAccountId ?? null,
            ventureId: input.ventureId ?? null,
            deliveryId: input.deliveryId ?? null,
            counterparty: input.counterparty?.trim() ?? '',
            note: input.note?.trim() ?? '',
            isEssential: Boolean(input.isEssential),
            createdAtMs: nowMs,
            updatedAtMs: nowMs,
          },
          ...mp.transactions,
        ],
      }));
      showToast('Transaction recorded');
    },
    [mutateMoney, nextId, showToast]
  );

  const updateMoneyTransaction: AppContextValue['updateMoneyTransaction'] = useCallback(
    (txId, patch) => {
      const amt = Math.max(0, Math.trunc(patch.amountMinor || 0));
      if (amt <= 0) return;
      const nowMs = Date.now();
      mutateMoney((mp) => ({
        ...mp,
        transactions: mp.transactions.map((tx) =>
          tx.id === txId
            ? {
                ...tx,
                dateStr: patch.dateStr || tx.dateStr,
                scope: patch.scope,
                direction: patch.direction,
                status: patch.status,
                amountMinor: amt,
                currencyCode: normalizeCurrencyCode(patch.currencyCode),
                category: patch.category.trim() || 'General',
                accountId: patch.accountId,
                toAccountId: patch.toAccountId ?? null,
                note: patch.note?.trim() ?? '',
                isEssential: Boolean(patch.isEssential),
                updatedAtMs: nowMs,
              }
            : tx
        ),
      }));
      showToast('Transaction updated');
    },
    [mutateMoney, showToast]
  );

  const updateMoneyTransactionStatus = useCallback(
    (txId: string, status: MoneyTxStatus) => {
      mutateMoney((mp) => ({
        ...mp,
        transactions: mp.transactions.map((tx) =>
          tx.id === txId ? { ...tx, status, updatedAtMs: Date.now() } : tx
        ),
      }));
    },
    [mutateMoney]
  );

  const deleteMoneyTransaction = useCallback(
    (txId: string) => {
      mutateMoney((mp) => ({
        ...mp,
        transactions: mp.transactions.filter((tx) => tx.id !== txId),
      }));
      showToast('Removed transaction');
    },
    [mutateMoney, showToast]
  );

  const addMoneyCommitment: AppContextValue['addMoneyCommitment'] = useCallback(
    (input) => {
      const title = input.title.trim();
      if (!title) return;
      mutateMoney((mp) => ({
        ...mp,
        commitments: [
          {
            id: nextId('mcm'),
            title,
            scope: input.scope,
            direction: input.direction,
            amountMinor: Math.max(0, Math.trunc(input.amountMinor || 0)),
            currencyCode: normalizeCurrencyCode(input.currencyCode),
            cadenceDays: Math.max(1, Math.min(365, Math.round(input.cadenceDays || 30))),
            nextDueDateStr: input.nextDueDateStr || todayStr(),
            category: input.category.trim() || 'Bills',
            isEssential: Boolean(input.isEssential),
            active: true,
            ventureId: input.ventureId ?? null,
            note: input.note?.trim() ?? '',
            createdAtMs: Date.now(),
          },
          ...mp.commitments,
        ],
      }));
      showToast(`Added commitment '${title}'`);
    },
    [mutateMoney, nextId, showToast]
  );

  const logMoneyCommitmentNow = useCallback(
    (commitmentId: string, accountId: string | null = null) => {
      mutateMoney((mp) => logCommitmentAsTransaction(mp, commitmentId, accountId, todayStr()));
      showToast('Logged recurring commitment to ledger');
    },
    [mutateMoney, showToast]
  );

  const deactivateMoneyCommitment = useCallback(
    (commitmentId: string) => {
      mutateMoney((mp) => ({
        ...mp,
        commitments: mp.commitments.map((c) =>
          c.id === commitmentId ? { ...c, active: !c.active } : c
        ),
      }));
    },
    [mutateMoney]
  );

  const addMoneyBudgetCap: AppContextValue['addMoneyBudgetCap'] = useCallback(
    (input) => {
      const category = input.category.trim();
      if (!category) return;
      mutateMoney((mp) => ({
        ...mp,
        budgetCaps: [
          {
            id: nextId('mbc'),
            scope: input.scope,
            category,
            currencyCode: normalizeCurrencyCode(input.currencyCode),
            monthlyCapMinor: Math.max(0, Math.trunc(input.monthlyCapMinor || 0)),
            note: input.note?.trim() ?? '',
          },
          ...mp.budgetCaps,
        ],
      }));
      showToast(`Added monthly cap for ${category}`);
    },
    [mutateMoney, nextId, showToast]
  );

  const deleteMoneyBudgetCap = useCallback(
    (capId: string) => {
      mutateMoney((mp) => ({
        ...mp,
        budgetCaps: mp.budgetCaps.filter((b) => b.id !== capId),
      }));
    },
    [mutateMoney]
  );

  const saveMoneyFxRate: AppContextValue['saveMoneyFxRate'] = useCallback(
    (input) => {
      if (!Number.isFinite(input.rate) || input.rate <= 0) return;
      const from = normalizeCurrencyCode(input.fromCurrency);
      const to = normalizeCurrencyCode(input.toCurrency);
      if (from === to) return;
      mutateMoney((mp) => ({
        ...mp,
        optInFxRates: [
          {
            id: nextId('mfx'),
            fromCurrency: from,
            toCurrency: to,
            rate: input.rate,
            asOfDate: input.asOfDate || todayStr(),
            note: input.note?.trim() ?? 'Manual reference rate',
          },
          ...mp.optInFxRates.filter((r) => !(r.fromCurrency === from && r.toCurrency === to)),
        ],
      }));
      showToast(`Saved dated FX reference ${from} -> ${to}`);
    },
    [mutateMoney, nextId, showToast]
  );

  const createMoneyVenture: AppContextValue['createMoneyVenture'] = useCallback(
    (input) => {
      const name = input.name.trim();
      if (!name) return null;
      const id = nextId('mvnt');
      const nowMs = Date.now();
      mutateMoney((mp) => ({
        ...mp,
        selectedVentureId: id,
        activeTab: 'ventures',
        ventures: [
          {
            id,
            name,
            modelKind: input.modelKind,
            status: 'evaluating',
            currencyCode: normalizeCurrencyCode(input.currencyCode),
            problemStatement: input.problemStatement.trim(),
            targetAudience: input.targetAudience?.trim() ?? '',
            distributionChannel: input.distributionChannel?.trim() ?? '',
            weeklyHoursBudget: Math.max(1, Math.min(80, Math.round(input.weeklyHoursBudget ?? 6))),
            monthlyBudgetMinor: Math.max(0, Math.trunc(input.monthlyBudgetMinor ?? 0)),
            systemsAndSopNote: '',
            delegationNote: '',
            pauseOrOverrideReason: '',
            scorecard: {
              problemClarity: 3,
              demandEvidence: 2,
              skillFit: 3,
              timeFeasibility: 3,
              capitalRiskSafety: 4,
              marginPotential: 3,
              evidenceNote: '',
              biggestRisk: '',
              nextValidationTest: '',
              evaluatedDateStr: todayStr(),
            },
            linkedGoalId: null,
            linkedRoadmapGoalId: null,
            linkedSkillId: null,
            createdAtMs: nowMs,
            updatedAtMs: nowMs,
          },
          ...mp.ventures,
        ],
      }));
      showToast(`Created '${name}' in Evaluating stage`);
      return id;
    },
    [mutateMoney, nextId, showToast]
  );

  const trySetMoneyVentureStatus: AppContextValue['trySetMoneyVentureStatus'] = useCallback(
    (ventureId, targetStatus, overrideWipWithReason = null) => {
      const curr = stateRef.current;
      const mp = sanitizeMoneyPillarState(curr.moneyPillar);
      const res = attemptSetVentureStatus(mp, ventureId, targetStatus, overrideWipWithReason);
      if (res.allowed) {
        commitState({ ...curr, moneyPillar: res.updatedState });
        showToast(`Venture moved to ${targetStatus}`);
      }
      return res;
    },
    [commitState, showToast]
  );

  const updateMoneyVentureScorecard: AppContextValue['updateMoneyVentureScorecard'] = useCallback(
    (ventureId, patch) => {
      mutateMoney((mp) => ({
        ...mp,
        ventures: mp.ventures.map((v) =>
          v.id === ventureId
            ? {
                ...v,
                scorecard: { ...v.scorecard, ...patch, evaluatedDateStr: todayStr() },
                updatedAtMs: Date.now(),
              }
            : v
        ),
      }));
    },
    [mutateMoney]
  );

  const addMoneyOpportunityEvidence: AppContextValue['addMoneyOpportunityEvidence'] = useCallback(
    (evidence) => {
      const normalized = sanitizeOpportunityEvidence({
        ...evidence,
        id: nextId('mev'),
      });
      const issues = validateOpportunityEvidenceRecord(normalized, todayStr());
      mutateMoney((mp) => addOpportunityEvidence(mp, normalized));
      showToast(
        issues.length === 0
          ? 'Evidence recorded'
          : 'Saved with issues — excluded from stage advancement'
      );
      return issues;
    },
    [mutateMoney, nextId, showToast]
  );

  const updateMoneyOpportunityEvidence: AppContextValue['updateMoneyOpportunityEvidence'] =
    useCallback(
      (evidence) => {
        const normalized = sanitizeOpportunityEvidence(evidence);
        const issues = validateOpportunityEvidenceRecord(normalized, todayStr());
        mutateMoney((mp) => updateOpportunityEvidence(mp, normalized));
        showToast(
          issues.length === 0
            ? 'Evidence updated'
            : 'Updated with issues — excluded from stage advancement'
        );
        return issues;
      },
      [mutateMoney, showToast]
    );

  const deleteMoneyOpportunityEvidence: AppContextValue['deleteMoneyOpportunityEvidence'] =
    useCallback(
      (evidenceId) => {
        mutateMoney((mp) => deleteOpportunityEvidence(mp, evidenceId));
        showToast('Evidence record removed');
      },
      [mutateMoney, showToast]
    );

  const updateMoneyVentureOperations: AppContextValue['updateMoneyVentureOperations'] = useCallback(
    (ventureId, patch) => {
      mutateMoney((mp) => ({
        ...mp,
        ventures: mp.ventures.map((v) =>
          v.id === ventureId
            ? {
                ...v,
                ...(patch.systemsAndSopNote !== undefined ? { systemsAndSopNote: patch.systemsAndSopNote } : {}),
                ...(patch.delegationNote !== undefined ? { delegationNote: patch.delegationNote } : {}),
                ...(patch.weeklyHoursBudget !== undefined
                  ? { weeklyHoursBudget: Math.max(1, Math.min(80, Math.round(patch.weeklyHoursBudget))) }
                  : {}),
                updatedAtMs: Date.now(),
              }
            : v
        ),
      }));
      showToast('Updated venture operations plan');
    },
    [mutateMoney, showToast]
  );

  const deleteMoneyVenturePreservingLedger = useCallback(
    (ventureId: string) => {
      mutateMoney((mp) => deleteVenturePreservingLedger(mp, ventureId));
      showToast('Removed venture (ledger history preserved)');
    },
    [mutateMoney, showToast]
  );

  const addMoneyOffer: AppContextValue['addMoneyOffer'] = useCallback(
    (input) => {
      const title = input.title.trim();
      if (!title) return;
      mutateMoney((mp) => ({
        ...mp,
        offers: [
          {
            id: nextId('moff'),
            ventureId: input.ventureId,
            title,
            targetCustomer: input.targetCustomer.trim(),
            deliverables: input.deliverables.trim(),
            turnaroundDays: Math.max(1, Math.min(365, Math.round(input.turnaroundDays || 7))),
            revisionLimit: Math.max(0, Math.min(20, Math.round(input.revisionLimit || 2))),
            priceMinor: Math.max(0, Math.trunc(input.priceMinor || 0)),
            currencyCode: normalizeCurrencyCode(input.currencyCode),
            estimatedCostMinor: Math.max(0, Math.trunc(input.estimatedCostMinor || 0)),
            active: true,
            note: '',
            createdAtMs: Date.now(),
          },
          ...mp.offers,
        ],
      }));
      showToast(`Added offer '${title}'`);
    },
    [mutateMoney, nextId, showToast]
  );

  const addMoneyLead: AppContextValue['addMoneyLead'] = useCallback(
    (input) => {
      const name = input.name.trim();
      if (!name) return;
      const nowMs = Date.now();
      mutateMoney((mp) => ({
        ...mp,
        leads: [
          {
            id: nextId('mld'),
            ventureId: input.ventureId,
            name,
            channel: input.channel.trim() || 'Direct',
            stage: 'discovered',
            offerId: null,
            estimatedValueMinor: Math.max(0, Math.trunc(input.estimatedValueMinor || 0)),
            currencyCode: normalizeCurrencyCode(input.currencyCode),
            nextFollowUpDateStr: input.nextFollowUpDateStr || todayStr(),
            lastContactDateStr: todayStr(),
            note: input.note?.trim() ?? '',
            linkedContactId: null,
            createdAtMs: nowMs,
            updatedAtMs: nowMs,
          },
          ...mp.leads,
        ],
      }));
      showToast(`Added lead '${name}'`);
    },
    [mutateMoney, nextId, showToast]
  );

  const advanceMoneyLeadStage = useCallback(
    (leadId: string, stage: MoneyLeadStage) => {
      mutateMoney((mp) => ({
        ...mp,
        leads: mp.leads.map((l) =>
          l.id === leadId ? { ...l, stage, lastContactDateStr: todayStr(), updatedAtMs: Date.now() } : l
        ),
      }));
    },
    [mutateMoney]
  );

  const convertMoneyWonLeadToDelivery = useCallback(
    (leadId: string, projectTitleOverride: string | null = null) => {
      mutateMoney((mp) => convertWonLeadToDelivery(mp, leadId, projectTitleOverride, todayStr()).updatedState);
      showToast('Lead converted to scoped delivery');
    },
    [mutateMoney, showToast]
  );

  const addMoneyClientDelivery: AppContextValue['addMoneyClientDelivery'] = useCallback(
    (input) => {
      const clientName = input.clientName.trim();
      const projectTitle = input.projectTitle.trim();
      if (!clientName || !projectTitle) return;
      const nowMs = Date.now();
      mutateMoney((mp) => ({
        ...mp,
        deliveries: [
          {
            id: nextId('mdel'),
            ventureId: input.ventureId,
            clientName,
            projectTitle,
            status: 'scoped',
            agreedFeeMinor: Math.max(0, Math.trunc(input.agreedFeeMinor || 0)),
            currencyCode: normalizeCurrencyCode(input.currencyCode),
            deadlineDateStr: input.deadlineDateStr || todayStr(),
            deliverablesSummary: input.deliverablesSummary?.trim() ?? '',
            revisionNotes: '',
            leadId: null,
            linkedTimeBlockId: null,
            completedDateStr: '',
            createdAtMs: nowMs,
            updatedAtMs: nowMs,
          },
          ...mp.deliveries,
        ],
      }));
      showToast(`Added delivery '${projectTitle}'`);
    },
    [mutateMoney, nextId, showToast]
  );

  const updateMoneyDeliveryStatus = useCallback(
    (deliveryId: string, status: MoneyDeliveryStatus) => {
      mutateMoney((mp) => ({
        ...mp,
        deliveries: mp.deliveries.map((d) =>
          d.id === deliveryId
            ? {
                ...d,
                status,
                completedDateStr: status === 'completed' ? todayStr() : d.completedDateStr,
                updatedAtMs: Date.now(),
              }
            : d
        ),
      }));
    },
    [mutateMoney]
  );

  const logMoneyDeliveryToLedger = useCallback(
    (deliveryId: string, status: MoneyTxStatus) => {
      mutateMoney((mp) => logDeliveryFeeToLedger(mp, deliveryId, status, null, todayStr()).updatedState);
      showToast(`Logged delivery fee as ${status}`);
    },
    [mutateMoney, showToast]
  );

  const deleteMoneyDeliveryPreservingLedger = useCallback(
    (deliveryId: string) => {
      mutateMoney((mp) => deleteDeliveryPreservingLedger(mp, deliveryId));
      showToast('Removed delivery (ledger history preserved)');
    },
    [mutateMoney, showToast]
  );

  const addMoneyPortfolioItem: AppContextValue['addMoneyPortfolioItem'] = useCallback(
    (input) => {
      const title = input.title.trim();
      if (!title) return;
      mutateMoney((mp) => ({
        ...mp,
        portfolioItems: [
          {
            id: nextId('mpf'),
            ventureId: input.ventureId,
            title,
            kind: input.kind,
            formatOrStack: input.formatOrStack.trim(),
            urlOrRef: input.urlOrRef.trim(),
            outcomeNote: input.outcomeNote?.trim() ?? '',
            createdDateStr: todayStr(),
          },
          ...mp.portfolioItems,
        ],
      }));
      showToast(`Added proof asset '${title}'`);
    },
    [mutateMoney, nextId, showToast]
  );

  const addMoneyContentItem: AppContextValue['addMoneyContentItem'] = useCallback(
    (input) => {
      const title = input.title.trim();
      if (!title) return;
      const nowMs = Date.now();
      mutateMoney((mp) => ({
        ...mp,
        contentItems: [
          {
            id: nextId('mcnt'),
            ventureId: input.ventureId,
            title,
            platform: input.platform.trim() || 'Short-form Video',
            stage: 'idea',
            hookOrAngle: input.hookOrAngle?.trim() ?? '',
            ctaGoal: input.ctaGoal?.trim() ?? '',
            targetDateStr: input.targetDateStr || todayStr(),
            metricNote: '',
            linkedTimeBlockId: null,
            createdAtMs: nowMs,
            updatedAtMs: nowMs,
          },
          ...mp.contentItems,
        ],
      }));
      showToast(`Added content item '${title}'`);
    },
    [mutateMoney, nextId, showToast]
  );

  const updateMoneyContentStage = useCallback(
    (contentId: string, stage: MoneyContentStage) => {
      mutateMoney((mp) => ({
        ...mp,
        contentItems: mp.contentItems.map((c) =>
          c.id === contentId ? { ...c, stage, updatedAtMs: Date.now() } : c
        ),
      }));
    },
    [mutateMoney]
  );

  const addMoneyMilestone: AppContextValue['addMoneyMilestone'] = useCallback(
    (input) => {
      const title = input.title.trim();
      if (!title) return;
      const curr = stateRef.current;
      let updatedApp = curr;
      let linkedRoadmapGoalId: string | null = null;
      if (input.linkToRoadmap) {
        const linked = createLinkedMoneyRoadmapGoal(curr, title, `Money milestone (${input.category})`);
        updatedApp = linked.updatedAppState;
        linkedRoadmapGoalId = linked.goal.id;
      }
      const mp = sanitizeMoneyPillarState(updatedApp.moneyPillar);
      commitState({
        ...updatedApp,
        moneyPillar: {
          ...mp,
          milestones: [
            {
              id: nextId('mms'),
              title,
              category: input.category,
              targetAmountMinor: input.targetAmountMinor,
              currentAmountMinor: null,
              currencyCode: normalizeCurrencyCode(input.currencyCode),
              targetDateStr: input.targetDateStr || todayStr(),
              achieved: false,
              achievedDateStr: '',
              note: '',
              ventureId: input.ventureId ?? null,
              linkedGoalId: null,
              linkedRoadmapGoalId,
              createdAtMs: Date.now(),
            },
            ...mp.milestones,
          ],
          lastUpdatedMs: Date.now(),
        },
      });
      showToast(linkedRoadmapGoalId ? `Added milestone & linked Roadmap goal` : `Added milestone '${title}'`);
    },
    [commitState, nextId, showToast]
  );

  const toggleMoneyMilestoneAchieved = useCallback(
    (milestoneId: string) => {
      mutateMoney((mp) => ({
        ...mp,
        milestones: mp.milestones.map((m) =>
          m.id === milestoneId
            ? { ...m, achieved: !m.achieved, achievedDateStr: !m.achieved ? todayStr() : '' }
            : m
        ),
      }));
    },
    [mutateMoney]
  );

  const submitMoneyExercise: AppContextValue['submitMoneyExercise'] = useCallback(
    (lessonId, input) => {
      const curr = stateRef.current;
      const mp = sanitizeMoneyPillarState(curr.moneyPillar);
      const result = evaluateMoneyExercise(mp, lessonId, input, todayStr());
      if (!result) return null;
      commitState({ ...curr, moneyPillar: result.updatedState });
      if (result.attempt.passed) {
        showToast(result.competencyAdvanced ? 'Exercise passed — competency advanced!' : 'Exercise passed!');
      }
      return result;
    },
    [commitState, showToast]
  );

  const saveMoneyLessonToRecall = useCallback(
    (lessonId: string) => {
      const curr = stateRef.current;
      const res = saveMoneyConceptToRecall(curr, lessonId, todayStr());
      if (!res.item) {
        showToast('Concept is already saved in Active Recall');
        return false;
      }
      commitState(res.updatedAppState);
      showToast(`Saved '${res.item.title}' to SM-2 Active Recall`);
      return true;
    },
    [commitState, showToast]
  );

  const toggleMoneyProgrammeMilestone = useCallback(
    (programmeId: string, milestoneId: string, note: string | null = null) => {
      mutateMoney((mp) => toggleProgrammeMilestone(mp, programmeId, milestoneId, note, todayStr()));
    },
    [mutateMoney]
  );

  const saveMoneyProgrammeRetro: AppContextValue['saveMoneyProgrammeRetro'] = useCallback(
    (input) => {
      mutateMoney((mp) =>
        saveProgrammeRetro(
          mp,
          input.programmeId,
          input.clientsWon,
          input.revenueMinor,
          input.currencyCode,
          input.lessonsLearned,
          input.nextDecision,
          todayStr()
        )
      );
      showToast('Saved programme retrospective');
    },
    [mutateMoney, showToast]
  );

  const saveMoneySelfAssessment = useCallback(
    (patch: Partial<MoneyPillarState['selfAssessment']>) => {
      mutateMoney((mp) => ({
        ...mp,
        selfAssessment: {
          ...mp.selfAssessment,
          ...patch,
          updatedDateStr: todayStr(),
        },
      }));
      showToast('Updated Money self-assessment & baseline');
    },
    [mutateMoney, showToast]
  );

  const toggleMoneyBiasCheck = useCallback(
    (biasId: string) => {
      mutateMoney((mp) => {
        const exists = mp.selfAssessment.checkedBiases.includes(biasId);
        return {
          ...mp,
          selfAssessment: {
            ...mp.selfAssessment,
            checkedBiases: exists
              ? mp.selfAssessment.checkedBiases.filter((b) => b !== biasId)
              : [...mp.selfAssessment.checkedBiases, biasId],
          },
        };
      });
    },
    [mutateMoney]
  );

  const updateMoneyUnitEconomicsInputs = useCallback(
    (patch: Partial<MoneyUnitEconomicsInputs>) => {
      mutateMoney((mp) => ({
        ...mp,
        unitEconomicsInputs: { ...mp.unitEconomicsInputs, ...patch },
      }));
    },
    [mutateMoney]
  );

  const updateMoneyForecastInputs = useCallback(
    (patch: Partial<MoneyForecastInputs>) => {
      mutateMoney((mp) => ({
        ...mp,
        forecastInputs: { ...mp.forecastInputs, ...patch },
      }));
    },
    [mutateMoney]
  );

  const scheduleMoneyFocusBlock = useCallback(
    (title: string, durationMinutes: number, linkedEntityId?: string) => {
      const curr = stateRef.current;
      const res = scheduleMoneyTimeBlockInAppState(
        curr,
        title,
        durationMinutes,
        linkedEntityId,
        todayStr()
      );
      commitState(res.updatedAppState);
      showToast(`Scheduled '${res.block.title}' (${res.block.estimatedDurationMinutes}m) into Today`);
    },
    [commitState, showToast]
  );

  // === WHOLE-LIFE 16-DOMAIN DEVELOPMENT SYSTEM ===
  const selectWholeLifeDomain = useCallback(
    (domainId: string) => {
      if (!findWholeLifeDomain(domainId)) return;
      const curr = stateRef.current;
      const wl = sanitizeWholeLifeProgressState(curr.wholeLifeProgress);
      commitState({
        ...curr,
        wholeLifeProgress: {
          ...wl,
          activeDomainId: domainId,
          updatedAtMs: Date.now(),
        },
      });
    },
    [commitState]
  );

  const toggleWholeLifeLesson = useCallback(
    (lessonId: string) => {
      const curr = stateRef.current;
      const wl = sanitizeWholeLifeProgressState(curr.wholeLifeProgress);
      const nextWl = toggleWholeLifeLessonCompletion(wl, lessonId);
      const completed = nextWl.completedLessonIds.includes(lessonId);
      commitState({ ...curr, wholeLifeProgress: nextWl });
      if (completed) {
        showToast('Marked Whole-Life lesson completed');
      }
    },
    [commitState, showToast]
  );

  const submitWholeLifeExercise = useCallback(
    (domainId: string, chosenIndex: number) => {
      const curr = stateRef.current;
      const wl = sanitizeWholeLifeProgressState(curr.wholeLifeProgress);
      const res = evaluateWholeLifeExercise(wl, domainId, chosenIndex);
      commitState({ ...curr, wholeLifeProgress: res.nextProgress });
      showToast(res.isCorrect ? 'Self-check passed!' : 'Review explanation and try again');
      return { isCorrect: res.isCorrect, explanation: res.explanation };
    },
    [commitState, showToast]
  );

  const saveWholeLifeLessonToRecall = useCallback(
    (lessonId: string) => {
      const lesson = findWholeLifeLesson(lessonId);
      if (!lesson) return false;
      const curr = stateRef.current;
      const dup = curr.learnedItems.some(
        (i) => i.title.trim().toLowerCase() === lesson.title.trim().toLowerCase()
      );
      if (dup) {
        showToast('Concept already in Feynman & SM-2 Recall vault');
        return false;
      }
      const dom = findWholeLifeDomain(lesson.domainId);
      addLearnedItem(
        lesson.title,
        lesson.summary,
        lesson.recallPrompt,
        lesson.recallAnswer,
        dom?.pillarGroup === 'body' ? 'body' : dom?.pillarGroup === 'craft' ? 'work' : 'learn',
        dom?.shortTitle ?? 'Whole-Life'
      );
      return true;
    },
    [addLearnedItem, showToast]
  );

  const logWholeLifePracticalAction = useCallback(
    (domainId: string) => {
      const dom = findWholeLifeDomain(domainId);
      if (!dom) return;
      const curr = stateRef.current;
      const wl = sanitizeWholeLifeProgressState(curr.wholeLifeProgress);
      const nextWl = incrementWholeLifePracticalAction(wl, domainId);
      commitState({ ...curr, wholeLifeProgress: nextWl });
      showToast(`Logged applied rep for ${dom.shortTitle}`);
    },
    [commitState, showToast]
  );

  // === G4: UNIVERSAL .CLX LEARNING PACKS ===
  const selectClxPackage = useCallback(
    (packageId: string) => {
      const curr = stateRef.current;
      const lib = curr.clxLibrary ? sanitizeClxLibraryState(curr.clxLibrary) : createDefaultClxLibraryState();
      if (!lib.packages[packageId]) return;
      commitState({ ...curr, clxLibrary: { ...lib, activePackageId: packageId, updatedAtMs: Date.now() } });
    },
    [commitState]
  );

  const importClxPackageJson = useCallback(
    (rawJson: string): { ok: true; diff: ClxImportDiff } | { ok: false; error: string } => {
      const validated = validateClxPackageJson(rawJson);
      if (!validated.ok) {
        showToast(validated.error);
        return validated;
      }
      const curr = stateRef.current;
      const lib = curr.clxLibrary ? sanitizeClxLibraryState(curr.clxLibrary) : createDefaultClxLibraryState();
      const { nextLibrary, diff } = applyNonDestructiveClxImport(lib, validated.pkg, Date.now());
      commitState({ ...curr, clxLibrary: nextLibrary });
      showToast(
        diff.previousVersion
          ? `Updated ${validated.pkg.manifest.title} (+${diff.addedUnitIds.length} new, ${diff.preservedProgressCount} completed preserved)`
          : `Imported ${validated.pkg.manifest.title}`
      );
      return { ok: true, diff };
    },
    [commitState, showToast]
  );

  const toggleClxUnitComplete = useCallback(
    (packageId: string, unitId: string) => {
      const curr = stateRef.current;
      const lib = curr.clxLibrary ? sanitizeClxLibraryState(curr.clxLibrary) : createDefaultClxLibraryState();
      if (!lib.packages[packageId]) return;
      const prog = lib.progressByPackage[packageId] ?? getEmptyPackageProgress();
      const exists = prog.completedUnitIds.includes(unitId);
      const nextCompleted = exists
        ? prog.completedUnitIds.filter((id) => id !== unitId)
        : [...prog.completedUnitIds, unitId];
      commitState({
        ...curr,
        clxLibrary: {
          ...lib,
          progressByPackage: {
            ...lib.progressByPackage,
            [packageId]: { ...prog, completedUnitIds: nextCompleted, lastUnitId: unitId, updatedAtMs: Date.now() },
          },
          updatedAtMs: Date.now(),
        },
      });
    },
    [commitState]
  );

  const addClxTimestampNote = useCallback(
    (packageId: string, unitId: string, seconds: number, text: string) => {
      if (!text.trim()) return;
      const curr = stateRef.current;
      const lib = curr.clxLibrary ? sanitizeClxLibraryState(curr.clxLibrary) : createDefaultClxLibraryState();
      if (!lib.packages[packageId]) return;
      const prog = lib.progressByPackage[packageId] ?? getEmptyPackageProgress();
      const { nextProgress } = addTimestampNoteToProgress(prog, packageId, unitId, seconds, text, Date.now());
      commitState({
        ...curr,
        clxLibrary: {
          ...lib,
          progressByPackage: { ...lib.progressByPackage, [packageId]: nextProgress },
          updatedAtMs: Date.now(),
        },
      });
      showToast('Saved timestamped note');
    },
    [commitState, showToast]
  );

  const promoteClxNoteToRecall = useCallback(
    (packageId: string, noteId: string) => {
      const curr = stateRef.current;
      const lib = curr.clxLibrary ? sanitizeClxLibraryState(curr.clxLibrary) : createDefaultClxLibraryState();
      const pkg = lib.packages[packageId];
      const prog = lib.progressByPackage[packageId];
      const note = prog?.timestampNotes.find((n) => n.id === noteId);
      if (!pkg || !prog || !note) return false;
      const title = `${pkg.manifest.title} @ ${Math.floor(note.seconds / 60)}:${String(note.seconds % 60).padStart(2, '0')}`;
      addLearnedItem(title, note.text, `Recall the cue at ${title}`, note.text, 'learn', pkg.manifest.domainTags[0] ?? 'clx');
      commitState({
        ...curr,
        clxLibrary: {
          ...lib,
          progressByPackage: {
            ...lib.progressByPackage,
            [packageId]: {
              ...prog,
              timestampNotes: prog.timestampNotes.map((n) =>
                n.id === noteId ? { ...n, promotedToRecallId: title } : n
              ),
              updatedAtMs: Date.now(),
            },
          },
          updatedAtMs: Date.now(),
        },
      });
      return true;
    },
    [addLearnedItem, commitState]
  );

  const submitClxExercise = useCallback(
    (packageId: string, exerciseId: string, chosenIndex?: number, rubricLevel?: number, note?: string) => {
      const curr = stateRef.current;
      const lib = curr.clxLibrary ? sanitizeClxLibraryState(curr.clxLibrary) : createDefaultClxLibraryState();
      const pkg = lib.packages[packageId];
      if (!pkg) return;
      const unit = pkg.modules.flatMap((m) => m.units).find((u) => u.exercise.id === exerciseId);
      const passed =
        unit?.exercise.correctIndex !== undefined
          ? chosenIndex === unit.exercise.correctIndex
          : (rubricLevel ?? 2) >= 2;
      const prog = lib.progressByPackage[packageId] ?? getEmptyPackageProgress();
      commitState({
        ...curr,
        clxLibrary: {
          ...lib,
          progressByPackage: {
            ...lib.progressByPackage,
            [packageId]: {
              ...prog,
              exerciseResults: {
                ...prog.exerciseResults,
                [exerciseId]: { passed, chosenIndex, rubricLevel, note, updatedAtMs: Date.now() },
              },
              updatedAtMs: Date.now(),
            },
          },
          updatedAtMs: Date.now(),
        },
      });
      showToast(passed ? 'Exercise check recorded' : 'Saved attempt — review explanation');
    },
    [commitState, showToast]
  );

  const overrideClxPrereq = useCallback(
    (packageId: string, unitId: string) => {
      const curr = stateRef.current;
      const lib = curr.clxLibrary ? sanitizeClxLibraryState(curr.clxLibrary) : createDefaultClxLibraryState();
      const prog = lib.progressByPackage[packageId] ?? getEmptyPackageProgress();
      if (prog.prereqOverrides.includes(unitId)) return;
      commitState({
        ...curr,
        clxLibrary: {
          ...lib,
          progressByPackage: {
            ...lib.progressByPackage,
            [packageId]: { ...prog, prereqOverrides: [...prog.prereqOverrides, unitId], updatedAtMs: Date.now() },
          },
          updatedAtMs: Date.now(),
        },
      });
    },
    [commitState]
  );

  const exportClxPackage = useCallback(
    (packageId: string, mode: 'clean_author' | 'personal_archive') => {
      const curr = stateRef.current;
      const lib = curr.clxLibrary ? sanitizeClxLibraryState(curr.clxLibrary) : createDefaultClxLibraryState();
      const pkg = lib.packages[packageId];
      if (!pkg) return '';
      return exportClxPackageJson(pkg, lib.progressByPackage[packageId], mode);
    },
    []
  );

  // === G6: DECLARATIVE .CXEXT EXTENSION PLATFORM ===
  const selectCxextExtension = useCallback(
    (extensionId: string) => {
      const curr = stateRef.current;
      const plat = curr.cxextState ? sanitizeCxextPlatformState(curr.cxextState) : createDefaultCxextPlatformState();
      if (!plat.extensions[extensionId]) return;
      commitState({ ...curr, cxextState: { ...plat, activeExtensionId: extensionId, updatedAtMs: Date.now() } });
    },
    [commitState]
  );

  const installCxextFromTemplate = useCallback(
    (templateId: string) => {
      const tpl = CXEXT_STUDIO_TEMPLATES.find((t) => t.id === templateId);
      if (!tpl) return;
      const curr = stateRef.current;
      const plat = curr.cxextState ? sanitizeCxextPlatformState(curr.cxextState) : createDefaultCxextPlatformState();
      const customId = `${tpl.id}.${Object.keys(plat.extensions).length + 1}`;
      const manifest = { ...tpl, id: customId, provenance: 'USER_CREATED' as const };
      const installed = instantiateExtensionFromManifest(manifest, manifest.capabilities, Date.now(), todayStr());
      commitState({
        ...curr,
        cxextState: {
          extensions: { ...plat.extensions, [customId]: installed },
          activeExtensionId: customId,
          updatedAtMs: Date.now(),
        },
      });
      showToast(`Installed '${manifest.name}' extension`);
    },
    [commitState, showToast]
  );

  const installCxextFromJson = useCallback(
    (rawJson: string): { ok: true; id: string } | { ok: false; error: string } => {
      let parsed: unknown;
      try {
        parsed = JSON.parse(rawJson);
      } catch {
        const msg = 'Invalid JSON syntax.';
        showToast(msg);
        return { ok: false, error: msg };
      }
      const validated = validateCxextManifest(parsed);
      if (!validated.ok) {
        showToast(validated.error);
        return { ok: false, error: validated.error };
      }
      const curr = stateRef.current;
      const plat = curr.cxextState ? sanitizeCxextPlatformState(curr.cxextState) : createDefaultCxextPlatformState();
      const installed = instantiateExtensionFromManifest(
        validated.manifest,
        validated.manifest.capabilities,
        Date.now(),
        todayStr()
      );
      commitState({
        ...curr,
        cxextState: {
          extensions: { ...plat.extensions, [validated.manifest.id]: installed },
          activeExtensionId: validated.manifest.id,
          updatedAtMs: Date.now(),
        },
      });
      showToast(`Installed '${validated.manifest.name}'`);
      return { ok: true, id: validated.manifest.id };
    },
    [commitState, showToast]
  );

  const runCxextRule = useCallback(
    (extensionId: string, ruleId: string) => {
      const curr = stateRef.current;
      const plat = curr.cxextState ? sanitizeCxextPlatformState(curr.cxextState) : createDefaultCxextPlatformState();
      const ext = plat.extensions[extensionId];
      if (!ext) return null;
      const res = evaluateCxextAction(ext, ruleId, Date.now());
      commitState({
        ...curr,
        cxextState: {
          ...plat,
          extensions: { ...plat.extensions, [extensionId]: res.nextExtension },
          updatedAtMs: Date.now(),
        },
      });
      if (!res.ok) {
        showToast(res.error ?? 'Extension rule failed');
      } else if (res.emittedEvidence) {
        showToast(`Evidence emitted: ${res.emittedEvidence}`);
      } else if (res.proposedPlanTitle) {
        showToast(`Plan block proposed: ${res.proposedPlanTitle}`);
      }
      return res;
    },
    [commitState, showToast]
  );

  const toggleCxextStatus = useCallback(
    (extensionId: string) => {
      const curr = stateRef.current;
      const plat = curr.cxextState ? sanitizeCxextPlatformState(curr.cxextState) : createDefaultCxextPlatformState();
      const ext = plat.extensions[extensionId];
      if (!ext) return;
      const nextStatus = ext.status === 'ACTIVE' ? 'PAUSED' : 'ACTIVE';
      commitState({
        ...curr,
        cxextState: {
          ...plat,
          extensions: {
            ...plat.extensions,
            [extensionId]: { ...ext, status: nextStatus, errorCount: 0, lastError: undefined, updatedAtMs: Date.now() },
          },
          updatedAtMs: Date.now(),
        },
      });
    },
    [commitState]
  );

  const resetCxextExtension = useCallback(
    (extensionId: string) => {
      const curr = stateRef.current;
      const plat = curr.cxextState ? sanitizeCxextPlatformState(curr.cxextState) : createDefaultCxextPlatformState();
      const ext = plat.extensions[extensionId];
      if (!ext) return;
      const reset = instantiateExtensionFromManifest(ext.manifest, ext.grantedCapabilities, Date.now(), todayStr());
      commitState({
        ...curr,
        cxextState: {
          ...plat,
          extensions: { ...plat.extensions, [extensionId]: reset },
          updatedAtMs: Date.now(),
        },
      });
      showToast(`Reset '${ext.manifest.name}' and cleared quarantine`);
    },
    [commitState, showToast]
  );

  const commitCuratedResourceImport = useCallback(
    (preview: ImportStagePreview, options: CommitImportOptions): CommitImportResult => {
      const curr = stateRef.current;
      const sanitized = curr.curatedLibrary
        ? sanitizeCuratedLibraryState(curr.curatedLibrary)
        : createDefaultCuratedLibraryState();
      const result = commitStagedImport(
        {
          curatedLibrary: sanitized,
          roadmapGoals: curr.roadmapGoals,
          explorationItems: curr.explorationItems,
          moneyPillar: curr.moneyPillar,
        },
        preview,
        options
      );
      const nextSanitized = sanitizeCuratedLibraryState(result.nextLibrary);
      commitState({
        ...curr,
        curatedLibrary: nextSanitized,
      });
      const parts: string[] = [];
      if (result.addedCount > 0) parts.push(`${result.addedCount} added`);
      if (result.mergedCount > 0) parts.push(`${result.mergedCount} merged`);
      if (result.skippedCount > 0) parts.push(`${result.skippedCount} skipped`);
      if (result.committedPackId) parts.push('Research Pack saved');
      if (parts.length > 0) {
        showToast(`Import complete: ${parts.join(' · ')}`);
      } else if (result.failedCount > 0) {
        showToast(`Import had ${result.failedCount} rejected item(s)`);
      }
      return result;
    },
    [commitState, showToast]
  );

  const archiveCuratedResource = useCallback(
    (resourceId: string, archived: boolean) => {
      const curr = stateRef.current;
      const lib = curr.curatedLibrary
        ? sanitizeCuratedLibraryState(curr.curatedLibrary)
        : createDefaultCuratedLibraryState();
      commitState({
        ...curr,
        curatedLibrary: archiveResource(lib, resourceId, archived),
      });
      showToast(archived ? 'Archived resource' : 'Unarchived resource');
    },
    [commitState, showToast]
  );

  const softDeleteCuratedResource = useCallback(
    (resourceId: string) => {
      const curr = stateRef.current;
      const lib = curr.curatedLibrary
        ? sanitizeCuratedLibraryState(curr.curatedLibrary)
        : createDefaultCuratedLibraryState();
      commitState({
        ...curr,
        curatedLibrary: softDeleteResource(lib, resourceId),
      });
      showToast('Moved resource to deleted archive (recoverable)');
    },
    [commitState, showToast]
  );

  const restoreDeletedCuratedResource = useCallback(
    (resourceId: string) => {
      const curr = stateRef.current;
      const lib = curr.curatedLibrary
        ? sanitizeCuratedLibraryState(curr.curatedLibrary)
        : createDefaultCuratedLibraryState();
      commitState({
        ...curr,
        curatedLibrary: restoreDeletedResource(lib, resourceId),
      });
      showToast('Restored deleted resource');
    },
    [commitState, showToast]
  );

  const mergeCuratedResources = useCallback(
    (primaryId: string, secondaryId: string): boolean => {
      const curr = stateRef.current;
      const lib = curr.curatedLibrary
        ? sanitizeCuratedLibraryState(curr.curatedLibrary)
        : createDefaultCuratedLibraryState();
      const merged = mergeResources(lib, primaryId, secondaryId);
      if (!merged) return false;
      commitState({
        ...curr,
        curatedLibrary: merged.state,
      });
      showToast('Merged duplicate resources cleanly');
      return true;
    },
    [commitState, showToast]
  );

  const acceptCuratedClassification = useCallback(
    (resourceId: string) => {
      const curr = stateRef.current;
      const lib = curr.curatedLibrary
        ? sanitizeCuratedLibraryState(curr.curatedLibrary)
        : createDefaultCuratedLibraryState();
      commitState({
        ...curr,
        curatedLibrary: acceptClassificationSuggestion(lib, resourceId),
      });
      showToast('Classification confirmed');
    },
    [commitState, showToast]
  );

  const rejectCuratedClassification = useCallback(
    (resourceId: string, rejectedDomainIds?: string[]) => {
      const curr = stateRef.current;
      const lib = curr.curatedLibrary
        ? sanitizeCuratedLibraryState(curr.curatedLibrary)
        : createDefaultCuratedLibraryState();
      commitState({
        ...curr,
        curatedLibrary: rejectClassificationSuggestion(lib, resourceId, rejectedDomainIds),
      });
      showToast('Suggestion dismissed and remembered');
    },
    [commitState, showToast]
  );

  const updateCuratedClassification = useCallback(
    (resourceId: string, domainIds: string[], kind?: string | null, tags?: string[]) => {
      const curr = stateRef.current;
      const lib = curr.curatedLibrary
        ? sanitizeCuratedLibraryState(curr.curatedLibrary)
        : createDefaultCuratedLibraryState();
      commitState({
        ...curr,
        curatedLibrary: confirmUserClassification(lib, resourceId, domainIds, kind ?? null, tags),
      });
      showToast('Updated resource classification');
    },
    [commitState, showToast]
  );

  const unlinkCuratedEntity = useCallback(
    (resourceId: string, entityType: string, entityId: string) => {
      const curr = stateRef.current;
      const lib = curr.curatedLibrary
        ? sanitizeCuratedLibraryState(curr.curatedLibrary)
        : createDefaultCuratedLibraryState();
      commitState({
        ...curr,
        curatedLibrary: unlinkEntityFromResource(lib, resourceId, entityType, entityId),
      });
      showToast('Removed link from resource');
    },
    [commitState, showToast]
  );

  const markCuratedSourceStatus = useCallback(
    (resourceId: string, status: 'unverified' | 'verified_by_user' | 'metadata_fetched' | 'broken_link') => {
      const curr = stateRef.current;
      const lib = curr.curatedLibrary
        ? sanitizeCuratedLibraryState(curr.curatedLibrary)
        : createDefaultCuratedLibraryState();
      commitState({
        ...curr,
        curatedLibrary: markSourceAvailability(lib, resourceId, status),
      });
      showToast(status === 'broken_link' ? 'Marked source as broken link (kept)' : 'Updated source status');
    },
    [commitState, showToast]
  );

  const reclassifyPendingCuratedResources = useCallback(() => {
    const curr = stateRef.current;
    const lib = curr.curatedLibrary
      ? sanitizeCuratedLibraryState(curr.curatedLibrary)
      : createDefaultCuratedLibraryState();
    commitState({
      ...curr,
      curatedLibrary: reclassifyPendingResources(lib, {
        curatedLibrary: lib,
        roadmapGoals: curr.roadmapGoals,
        explorationItems: curr.explorationItems,
        moneyPillar: curr.moneyPillar,
      }),
    });
    showToast('Reclassified pending resources safely');
  }, [commitState, showToast]);

  const updateCuratedResourceMetadata = useCallback(
    (resourceId: string, patch: ResourceMetadataPatch) => {
      const curr = stateRef.current;
      const lib = curr.curatedLibrary
        ? sanitizeCuratedLibraryState(curr.curatedLibrary)
        : createDefaultCuratedLibraryState();
      commitState({
        ...curr,
        curatedLibrary: updateResourceMetadata(lib, resourceId, patch),
      });
      showToast('Resource details saved');
    },
    [commitState, showToast]
  );

  const addCuratedResourceToPack = useCallback(
    (
      packId: string,
      resourceId: string,
      role: 'primary' | 'secondary' | 'review' | 'opinion' | 'documentation' | 'data' = 'secondary'
    ) => {
      const curr = stateRef.current;
      const lib = curr.curatedLibrary
        ? sanitizeCuratedLibraryState(curr.curatedLibrary)
        : createDefaultCuratedLibraryState();
      commitState({
        ...curr,
        curatedLibrary: addResourceToPack(lib, packId, resourceId, role),
      });
      showToast('Added resource to research pack');
    },
    [commitState, showToast]
  );

  const removeCuratedResourceFromPack = useCallback(
    (packId: string, resourceId: string) => {
      const curr = stateRef.current;
      const lib = curr.curatedLibrary
        ? sanitizeCuratedLibraryState(curr.curatedLibrary)
        : createDefaultCuratedLibraryState();
      commitState({
        ...curr,
        curatedLibrary: removeResourceFromPack(lib, packId, resourceId),
      });
      showToast('Removed resource from pack');
    },
    [commitState, showToast]
  );

  const linkCuratedEntityToResource = useCallback(
    (resourceId: string, link: { type: string; id: string; label?: string }) => {
      const curr = stateRef.current;
      const lib = curr.curatedLibrary
        ? sanitizeCuratedLibraryState(curr.curatedLibrary)
        : createDefaultCuratedLibraryState();
      commitState({
        ...curr,
        curatedLibrary: linkEntityToResource(lib, resourceId, link),
      });
      showToast(`Linked ${link.label ?? link.id}`);
    },
    [commitState, showToast]
  );

  const addCuratedPackOpenQuestion = useCallback(
    (packId: string, question: string) => {
      const curr = stateRef.current;
      const lib = curr.curatedLibrary
        ? sanitizeCuratedLibraryState(curr.curatedLibrary)
        : createDefaultCuratedLibraryState();
      commitState({
        ...curr,
        curatedLibrary: addOpenQuestionToPack(lib, packId, question),
      });
      showToast('Added open question');
    },
    [commitState, showToast]
  );

  const updateCuratedPackClaimStatus = useCallback(
    (
      packId: string,
      claimId: string,
      status: 'supported' | 'uncertain' | 'contradictory' | 'open_question',
      confidenceNote?: string | null
    ) => {
      const curr = stateRef.current;
      const lib = curr.curatedLibrary
        ? sanitizeCuratedLibraryState(curr.curatedLibrary)
        : createDefaultCuratedLibraryState();
      commitState({
        ...curr,
        curatedLibrary: updatePackClaimStatus(lib, packId, claimId, status, confidenceNote),
      });
      showToast('Claim review status updated');
    },
    [commitState, showToast]
  );

  return (
    <AppContext.Provider
      value={{
        state,
        toast,
        dismissToast,
        showToast,
        mindMapUndoCount: mindMapUndoStack.length,
        canUndoEcosystem,
        undoEcosystemSnapshot,
        setThemePersonalization,
        updateCircadianConfig,
        toggleLowEnergyMode,
        toggleMvdMode,
        updateProfileSettings,
        logHabit,
        addHabit,
        addMindMapNode,
        createMindMapRootPillar,
        addMindMapChildNode,
        updateMindMapNodeDetails,
        moveMindMapNode,
        reorderMindMapSibling,
        createMindMapRelationship,
        removeMindMapRelationship,
        archiveMindMapSubtree,
        deleteMindMapSubtree,
        undoLastMindMapChange,
        promoteNodeToHabit,
        addHabitStack,
        deleteHabitStack,
        createTimeBlock,
        autoSlotBlock,
        updateBlock,
        deleteBlock,
        switchBlockScope,
        splitBlock,
        shiftBlockDate,
        toggleBlockComplete,
        startFocusTimer,
        pauseResumeFocusTimer,
        toggleTimerRestMode,
        stepDownActiveTimer,
        extendActiveTimer,
        finishActiveTimer,
        cancelActiveTimer,
        logUnplannedTime,
        performDailyShutdown,
        addFutureHorizonPlan,
        toggleFutureHorizonPlan,
        updateDomainScorecard,
        startTransformationCycle,
        generateCycleActionBundle,
        completeTransformationCycle,
        addCompoundingMetric,
        linkCompoundingHabit,
        logCompoundingDelta,
        addExploration,
        answerExplorationQuestion,
        launchExplorationMicroPilot,
        commitExplorationToTarget,
        addMeasurableTarget,
        logTargetProgress,
        toggleTargetMilestone,
        addRoadmapGoal,
        toggleRoadmapMilestone,
        logBookPages,
        addBookResource,
        toggleBookChapter,
        addBookChapter,
        toggleBookFavorite,
        addBookQuote,
        updateVideoProgress,
        addVideoCourse,
        logCalisthenicsSet,
        completeWorkoutSession,
        addExerciseItem,
        addWorkoutTemplate,
        logScreenSession,
        logRelationshipTouchpoint,
        addRelationshipContact,
        addGoodDeed,
        reviewLearnedItem,
        addLearnedItem,
        recordFeynmanAttempt,
        logLifeSystemAction,
        updateSystemStatus,
        reviewLifeSystem,
        toggleVirtue,
        saveVirtueEveningReflection,
        saveJournalEntry,
        updateJournalEntryFolder,
        logUrgeWave,
        addAntiGoal,
        logAntiGoalCleanDay,
        logAntiGoalSlip,
        toggleReminder,
        addReminder,
        updateQuietHours,
        redeemReward,
        addCustomReward,
        deleteCustomReward,
        activateRestDayShield,
        claimQuest,
        createContract,
        setDailyPaceCaps,
        completeMorningRoutine,
        togglePluginEnabled,
        runOfflinePlugin,
        addOfflinePlugin,
        exportBackupJson,
        importBackupJson,
        resetDemoState,
        selectMoneyTab,
        toggleMoneyPrivacyMask,
        setMoneyPrimaryCurrency,
        setMoneyMaxActiveVentures,
        selectMoneyProgramme,
        selectMoneyTrackAndLesson,
        selectMoneyVenture,
        addMoneyAccount,
        archiveMoneyAccount,
        addMoneyTransaction,
        updateMoneyTransaction,
        updateMoneyTransactionStatus,
        deleteMoneyTransaction,
        addMoneyCommitment,
        logMoneyCommitmentNow,
        deactivateMoneyCommitment,
        addMoneyBudgetCap,
        deleteMoneyBudgetCap,
        saveMoneyFxRate,
        createMoneyVenture,
        trySetMoneyVentureStatus,
        updateMoneyVentureScorecard,
        addMoneyOpportunityEvidence,
        updateMoneyOpportunityEvidence,
        deleteMoneyOpportunityEvidence,
        updateMoneyVentureOperations,
        deleteMoneyVenturePreservingLedger,
        addMoneyOffer,
        addMoneyLead,
        advanceMoneyLeadStage,
        convertMoneyWonLeadToDelivery,
        addMoneyClientDelivery,
        updateMoneyDeliveryStatus,
        logMoneyDeliveryToLedger,
        deleteMoneyDeliveryPreservingLedger,
        addMoneyPortfolioItem,
        addMoneyContentItem,
        updateMoneyContentStage,
        addMoneyMilestone,
        toggleMoneyMilestoneAchieved,
        submitMoneyExercise,
        saveMoneyLessonToRecall,
        toggleMoneyProgrammeMilestone,
        saveMoneyProgrammeRetro,
        saveMoneySelfAssessment,
        toggleMoneyBiasCheck,
        updateMoneyUnitEconomicsInputs,
        updateMoneyForecastInputs,
        scheduleMoneyFocusBlock,
        selectWholeLifeDomain,
        toggleWholeLifeLesson,
        submitWholeLifeExercise,
        saveWholeLifeLessonToRecall,
        logWholeLifePracticalAction,
        selectClxPackage,
        importClxPackageJson,
        toggleClxUnitComplete,
        addClxTimestampNote,
        promoteClxNoteToRecall,
        submitClxExercise,
        overrideClxPrereq,
        exportClxPackage,
        selectCxextExtension,
        installCxextFromTemplate,
        installCxextFromJson,
        runCxextRule,
        toggleCxextStatus,
        resetCxextExtension,
        commitCuratedResourceImport,
        archiveCuratedResource,
        softDeleteCuratedResource,
        restoreDeletedCuratedResource,
        mergeCuratedResources,
        acceptCuratedClassification,
        rejectCuratedClassification,
        updateCuratedClassification,
        unlinkCuratedEntity,
        markCuratedSourceStatus,
        reclassifyPendingCuratedResources,
        updateCuratedResourceMetadata,
        addCuratedResourceToPack,
        removeCuratedResourceFromPack,
        linkCuratedEntityToResource,
        addCuratedPackOpenQuestion,
        updateCuratedPackClaimStatus,
      }}
    >
      {children}
    </AppContext.Provider>
  );
};

export function useAppStore(): AppContextValue {
  const ctx = useContext(AppContext);
  if (!ctx) throw new Error('useAppStore must be used inside AppProvider');
  return ctx;
}
