package com.selfcarehero.nativeapp.domain

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

val SanctuaryJson: Json = Json {
    ignoreUnknownKeys = true
    encodeDefaults = true
    isLenient = true
    coerceInputValues = true
    explicitNulls = false
}

@Serializable
data class RememorizeConfig(
    val enabled: Boolean = false,
    val intervalDays: Int = 1,
    val lastReviewed: Long = 0L,
    val nextDue: Long = 0L,
    val reviewCount: Int = 0
)

@Serializable
data class NodeItem(
    val id: String = "",
    val p: String = "0",
    val e: String = "✨",
    val n: String = "",
    val k: String = "check", // 'check' | 'count' | 'quit' | 'step'
    val g: Int = 1,
    val weekdayGoals: List<Int>? = null,
    val u: String? = null,
    val sliderSteps: List<String>? = null,
    val sliderLevel: Int? = null,
    val nature: String = "habit", // 'skill' | 'technique' | 'concept' | 'course' | 'habit'
    val importance: String = "medium", // 'critical' | 'high' | 'medium' | 'low'
    val rememorize: RememorizeConfig? = null,
    val ifThenAnchor: String? = null,
    val routineTime: String? = null, // 'morning' | 'afternoon' | 'evening' | 'anytime'
    val note: String? = null,
    val lock: Boolean? = null,
    val isOpen: Boolean? = null,
    val color: String? = null,
    val description: String? = null,
    val isCustom: Boolean? = null,
    val isArchived: Boolean? = null,
    val order: Int? = null,
    val priority: String? = null,
    val masteryLevel: Int? = null,
    val targetDeadline: String? = null,
    val whyLearn: String? = null,
    val lifeBenefits: String? = null,
    val linkedTimeBlockId: String? = null,
    // Skill Mastery Ledger & Workspace backward-compatible extensions
    val skillStage: String? = null, // 'learning' | 'practicing' | 'mastered'
    val practiceMinutesTotal: Int? = null,
    val lastPracticedDate: String? = null,
    val microDrillPrompt: String? = null,
    val microDrillMinutes: Int? = null,
    val linkedGoalId: String? = null,
    val linkedResourceIds: List<String>? = null
)

@Serializable
data class EventRecord(
    val t: Long = 0L,
    val d: String = "",
    val n: String = "",
    val c: Int = 0,
    val x: Int = 0
)

@Serializable
data class LearnItem(
    val id: String = "",
    val title: String = "",
    val category: String = "selfhelp",
    val summary: String = "",
    val whyNote: String = "",
    val learnedDate: String = "",
    val favorite: Boolean? = null,
    val teachBackNote: String? = null,
    val reviewCount: Int? = null,
    val lastReviewed: Long? = null,
    val userExplanation: String? = null,
    val masteryRating: Int? = null,
    val teachBackCount: Int? = null,
    val lastTeachBackDate: String? = null,
    val nextReviewDue: String? = null
)

@Serializable
data class GoodDeedEntry(
    val id: String = "",
    val d: String = "",
    val tm: String = "",
    val target: String = "others",
    val text: String = ""
)

@Serializable
data class RewardItem(
    val id: String = "",
    val title: String = "",
    val cost: Int = 0,
    val icon: String = "🎁",
    val redeemedCount: Int? = null,
    val description: String? = null,
    val category: String? = "treat", // 'utility' | 'treat' | 'ritual' | 'milestone'
    val effectKey: String? = null, // 'rest_shield' | null
    val cooldownHours: Int? = null,
    val lastRedeemedAtMs: Long? = null,
    val isStarter: Boolean? = null
)

@Serializable
data class RewardRedemptionEntry(
    val id: String = "",
    val rewardId: String = "",
    val title: String = "",
    val icon: String = "🎁",
    val cost: Int = 0,
    val category: String = "treat",
    val redeemedAtMs: Long = 0L,
    val dateStr: String = "",
    val note: String? = null
)

@Serializable
data class XpLimiterLedgerDay(
    val dateStr: String = "",
    val rawXpEarned: Int = 0,
    val awardedXp: Int = 0,
    val coinsEarned: Int = 0,
    val actionCounts: Map<String, Int> = emptyMap(),
    val awardedKeys: List<String> = emptyList(),
    val awardedXpByKey: Map<String, Int> = emptyMap(),
    val awardedCoinsByKey: Map<String, Int> = emptyMap()
)

@Serializable
data class JournalEntry(
    val id: String = "",
    val d: String = "",
    val m: Int = 3,
    val t: String = "",
    val g: List<String> = emptyList(),
    val timeBlockingSessionDate: String? = null
)

@Serializable
data class StudyTopic(
    val id: String = "",
    val n: String = "",
    val ph: Int = 0,
    val s: Int = 0,
    val due: Long = 0L
)

@Serializable
data class UrgeItem(
    val id: String = "",
    val d: String = "",
    val tm: String = "",
    val trigger: String = "",
    val level: Int = 5,
    val want: String = "",
    val choice: String = "",
    val note: String = "",
    val preIntensity: Int = 5,
    val postIntensity: Int? = null,
    val somaticSensations: List<String> = emptyList(),
    val contextTags: List<String> = emptyList(),
    val outcomeStatus: String = "SURFED", // 'SURFED' | 'RESISTED' | 'PARTIAL_LAPSE' | 'FULL_LAPSE'
    val durationSeconds: Int = 0,
    val coinsEarned: Int = 0,
    val xpEarned: Int = 0
)

@Serializable
data class AlertItem(
    val id: String = "",
    val n: String = "",
    val icon: String? = null,
    val type: String? = null,
    val active: Boolean? = true,
    val tm: String = "09:00",
    val times: List<String>? = null,
    val chainedOffsetMinutes: Int? = null,
    val skillId: String? = null,
    val skillName: String? = null,
    val days: List<Int>? = null,
    val repeatRule: String? = null,
    val pillsCount: Int? = null,
    val pillsLowThreshold: Int? = null,
    val medNote: String? = null,
    val deliveryMode: String? = null // 'normal' | 'hard'
)

@Serializable
data class DailyThreeStreakInfo(
    val cur: Int = 0,
    val best: Int = 0,
    val lastCompletedDate: String = ""
)

@Serializable
data class BackupSnapshot(
    val id: String = "",
    val timestamp: Long = 0L,
    val label: String = "",
    val level: Int = 1,
    val xp: Int = 0,
    val skillsCount: Int = 0,
    val stateJson: String = ""
)

@Serializable
data class DomainMilestoneHit(
    val domainKey: String = "",
    val domainName: String = "",
    val count: Int = 0
)

@Serializable
data class ReviewPeriodSummary(
    val periodType: String = "weekly", // 'weekly' | 'monthly'
    val startDate: String = "",
    val endDate: String = "",
    val focusMinutesPlanned: Int = 0,
    val focusMinutesCompleted: Int = 0,
    val focusCompletionRate: Int = 0,
    val tasksCompletedCount: Int = 0,
    val goalsCompletedCount: Int = 0,
    val domainMilestonesHit: List<DomainMilestoneHit> = emptyList(),
    val habitsTrackedDays: Int = 0,
    val habitConsistencyPercent: Int = 0,
    val bestHabitStreak: Int = 0,
    val workoutSessionsCount: Int = 0,
    val workoutVolumeKg: Int? = null,
    val readingPagesCount: Int = 0,
    val screenTimeMinutesTotal: Int = 0,
    val intentionalScreenTimePercent: Int = 100,
    val averageMoodScore: Double = 3.0
)

@Serializable
data class WeeklyReviewEntry(
    val id: String = "",
    val periodType: String? = "weekly",
    val weekStartDate: String = "",
    val weekEndDate: String = "",
    val completedAt: Long = 0L,
    val winsText: String = "",
    val frictionTags: List<String> = emptyList(),
    val frictionNotes: String = "",
    val focusSkillId: String? = null,
    val focusSkillName: String? = null,
    val xpAwarded: Int = 0,
    val summary: ReviewPeriodSummary? = null,
    val nextPeriodCommitments: String? = null,
    val vitalityRating: Int? = null,
    val focusDomainId: String? = null,
    val focusDomainName: String? = null,
    val coinsAwarded: Int? = null
)

@Serializable
data class ComebackBonusInfo(
    val pending: Boolean = false,
    val missedDays: Int = 0,
    val bonusXp: Int = 0,
    val bonusCoins: Int = 0,
    val welcomeMessage: String = ""
)

@Serializable
data class HabitStackLink(
    val triggerHabitId: String = "",
    val followUpHabitId: String = "",
    val momentumBonusXp: Int = 10,
    val promptMessage: String = ""
)

@Serializable
data class AntiGoalItem(
    val id: String = "",
    val name: String = "",
    val icon: String = "🛡️",
    val category: String = "digital",
    val triggerCue: String = "",
    val replacementAction: String = "",
    val cleanStreakDays: Int = 0,
    val lastCleanDate: String = "",
    val slipsCountToday: Int = 0
)

@Serializable
data class LifeSprintGoal(
    val id: String = "",
    val title: String = "",
    val identityStatement: String = "",
    val startDateStr: String = "",
    val totalDays: Int = 90,
    val keyMilestones: List<String> = emptyList(),
    val currentMilestoneIdx: Int = 0
)

@Serializable
data class CircadianConfig(
    val wakeTimeStr: String = "07:00",
    val bedTimeStr: String = "23:00",
    val caffeineCutoffHoursBeforeSleep: Int = 10,
    val screenCurfewHoursBeforeSleep: Int = 2,
    val enabled: Boolean = true
)

@Serializable
data class HabitContract(
    val id: String = "",
    val targetHabitId: String = "",
    val targetHabitName: String = "",
    val stakedCoins: Int = 0,
    val startDateStr: String = "",
    val targetDays: Int = 7,
    val status: String = "active", // 'active' | 'won' | 'forfeited'
    val multiplierReward: Double = 2.0,
    val daysCompleted: Int = 0,
    val lastLoggedDate: String = "",
    val protectedDates: List<String> = emptyList(),
    val completedDates: List<String> = emptyList()
)

@Serializable
data class RoutineStep(
    val id: String = "",
    val name: String = "",
    val durationSeconds: Int = 60,
    val linkedHabitId: String? = null,
    val icon: String = "✨",
    val guidanceNote: String = ""
)

@Serializable
data class RoutineFlow(
    val id: String = "",
    val name: String = "",
    val icon: String = "🌅",
    val targetTime: String = "morning", // 'morning' | 'focus' | 'evening'
    val description: String = "",
    val steps: List<RoutineStep> = emptyList()
)

@Serializable
data class WeeklyQuest(
    val id: String = "",
    val title: String = "",
    val description: String = "",
    val icon: String = "⚡",
    val category: String = "vitality",
    val targetCount: Int = 1,
    val currentProgress: Int = 0,
    val rewardCoins: Int = 10,
    val rewardXp: Int = 45,
    val isCompleted: Boolean = false,
    val isClaimed: Boolean = false,
    val weekStartDate: String = "",
    val questType: String = "consistency",
    val linkedSkillIds: List<String>? = null
)

@Serializable
data class VideoResourceItem(
    val id: String = "",
    val title: String = "",
    val url: String = "",
    val category: String = "",
    val durationLabel: String = "",
    val description: String = "",
    val thumbnailEmoji: String = "🎥",
    val tags: List<String> = emptyList(),
    val isFavorite: Boolean = false,
    val lastPlayedTimestamp: Long? = null,
    val playCount: Int? = null,
    val userNotes: String? = null,
    val lastNotesTimestamp: Long? = null,
    val isCustom: Boolean? = null,
    val platform: String? = null,
    val instructor: String? = null,
    val embedUrl: String? = null,
    val linkedDomainId: String? = null,
    val linkedSkillId: String? = null,
    val inStudyQueue: Boolean = false,
    val linkedTargetId: String? = null
)

@Serializable
data class BookChapter(
    val id: String = "",
    val title: String = "",
    val summary: String = "",
    val keyTakeaways: List<String> = emptyList(),
    val practicalExercise: String = "",
    val read: Boolean = false
)

@Serializable
data class BookResourceItem(
    val id: String = "",
    val title: String = "",
    val author: String = "",
    val category: String = "",
    val coverEmoji: String = "📖",
    val subtitle: String = "",
    val description: String = "",
    val keyConcepts: List<String> = emptyList(),
    val coreFramework: String = "",
    val fullGuideContent: String = "",
    val chapters: List<BookChapter> = emptyList(),
    val readingProgressPercent: Int = 0,
    val status: String = "want_to_read",
    val format: String? = null,
    val userNotes: String = "",
    val externalUrl: String = "",
    val videoLinks: List<String>? = null,
    val isFavorite: Boolean = false,
    val lastReadTimestamp: Long? = null,
    val pagesRead: Int = 0,
    val totalPages: Int = 0,
    val startDate: String? = null,
    val completedDate: String? = null,
    val userRating: Int? = null,
    val favoriteQuotes: List<String>? = null,
    val keyTakeawaysReflections: String? = null,
    val isCustom: Boolean? = null,
    val linkedDomainId: String? = null,
    val linkedSkillId: String? = null,
    val inStudyQueue: Boolean = false,
    val linkedTargetId: String? = null
)

@Serializable
data class CourseLesson(
    val id: String = "",
    val moduleId: String = "",
    val title: String = "",
    val summary: String = "",
    val durationMinutes: Int = 20,
    val lessonType: String = "video", // 'video' | 'reading' | 'practice' | 'project' | 'quiz'
    val resourceUrl: String = "",
    val keyConcept: String = "",
    val practicalExercise: String = "",
    val quizQuestion: String = "",
    val quizAnswer: String = "",
    val completed: Boolean = false,
    val completedAtMs: Long? = null,
    val notes: String = "",
    val recallCardCreated: Boolean = false,
    val order: Int = 0
)

@Serializable
data class CourseModule(
    val id: String = "",
    val title: String = "",
    val summary: String = "",
    val order: Int = 0,
    val lessons: List<CourseLesson> = emptyList()
)

@Serializable
data class CourseItem(
    val id: String = "",
    val title: String = "",
    val subtitle: String = "",
    val providerOrInstructor: String = "",
    val category: String = "Personal Growth",
    val icon: String = "🎓",
    val description: String = "",
    val status: String = "planned", // 'planned' | 'active' | 'paused' | 'completed'
    val difficulty: String = "foundations", // 'foundations' | 'intermediate' | 'advanced'
    val targetCompletionDate: String? = null,
    val externalUrl: String = "",
    val linkedSkillId: String? = null,
    val linkedGoalId: String? = null,
    val linkedRoadmapGoalId: String? = null,
    val linkedTargetId: String? = null,
    val linkedDomainId: String? = null,
    val tags: List<String> = emptyList(),
    val modules: List<CourseModule> = emptyList(),
    val totalHoursEstimate: Double = 0.0,
    val studyMinutesLogged: Int = 0,
    val currentStreakDays: Int = 0,
    val lastStudiedDate: String = "",
    val isFavorite: Boolean = false,
    val inStudyQueue: Boolean = false,
    val userRating: Int? = null,
    val notes: String = "",
    val isCustom: Boolean = false,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L
)

@Serializable
data class CourseStudySession(
    val id: String = "",
    val courseId: String = "",
    val courseTitle: String = "",
    val lessonId: String? = null,
    val lessonTitle: String? = null,
    val date: String = "",
    val timestamp: Long = 0L,
    val durationMinutes: Int = 20,
    val notes: String? = null,
    val recallSummary: String? = null,
    val confidenceRating: Int? = null,
    val xpEarned: Int = 0,
    val coinsEarned: Int = 0
)

@Serializable
data class RoadmapTag(
    val id: String = "",
    val name: String = "",
    val color: String = "#3B82F6"
)

@Serializable
data class ResourceLink(
    val title: String = "",
    val url: String = ""
)

@Serializable
data class RoadmapStep(
    val id: String = "",
    val parentId: String? = null,
    val goalId: String = "",
    val title: String = "",
    val description: String? = null,
    val plannedDate: String? = null,
    val sessionTime: String? = null,
    val durationMinutes: Int? = null,
    val tagIds: List<String> = emptyList(),
    val notes: String = "",
    val isCompleted: Boolean = false,
    val isArchived: Boolean? = null,
    val order: Int = 0,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L,
    val reminderEnabled: Boolean? = null,
    val resourceLinks: List<ResourceLink>? = null
)

@Serializable
data class RoadmapGoal(
    val id: String = "",
    val title: String = "",
    val description: String = "",
    val plannedStartDate: String? = null,
    val targetCompletionDate: String? = null,
    val sessionTime: String? = null,
    val estimatedDurationMinutes: Int? = null,
    val priority: String = "medium",
    val status: String = "planned",
    val tagIds: List<String> = emptyList(),
    val notes: String = "",
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L,
    val linkedSkillId: String? = null,
    val domainId: String? = null,
    val reminderEnabled: Boolean? = null,
    val resourceLinks: List<ResourceLink>? = null
)

@Serializable
data class SharedTag(
    val id: String = "",
    val name: String = "",
    val color: String = "#10B981",
    val scope: String? = "universal",
    val category: String? = null,
    val icon: String? = null,
    val usageCount: Int? = null,
    val description: String? = null,
    val createdAt: Long? = null
)

@Serializable
data class TargetMilestone(
    val id: String = "",
    val title: String = "",
    val targetValue: Double? = null,
    val targetDate: String? = null,
    val isCompleted: Boolean = false,
    val completedAt: Long? = null
)

@Serializable
data class MeasurableTarget(
    val id: String = "",
    val title: String = "",
    val description: String = "",
    val category: String = "general",
    val icon: String = "🎯",
    val type: String = "quantity",
    val status: String = "active",
    val unit: String = "",
    val baselineValue: Double = 0.0,
    val targetValue: Double = 1.0,
    val currentProgress: Double = 0.0,
    val isReductionTarget: Boolean? = null,
    val trackingPeriod: String = "weekly",
    val customPeriodDays: Int? = null,
    val startDate: String = "",
    val targetDate: String? = null,
    val recurrence: String? = null,
    val linkedSkillId: String? = null,
    val linkedRoadmapGoalId: String? = null,
    val tagIds: List<String> = emptyList(),
    val milestones: List<TargetMilestone> = emptyList(),
    val reminderEnabled: Boolean? = null,
    val reminderTime: String? = null,
    val completionAction: String? = null,
    val notes: String = "",
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L,
    val lastLoggedAt: Long? = null,
    val isFavorite: Boolean? = null
)

@Serializable
data class ActivityRecord(
    val id: String = "",
    val date: String = "",
    val timestamp: Long = 0L,
    val title: String = "",
    val domain: String = "learning",
    val targetId: String? = null,
    val skillId: String? = null,
    val roadmapGoalId: String? = null,
    val value: Double = 0.0,
    val unit: String = "",
    val durationMinutes: Int? = null,
    val notes: String? = null,
    val tagIds: List<String> = emptyList(),
    val isPlanned: Boolean? = null,
    val metadata: JsonObject? = null,
    val xpEarned: Int? = null,
    val coinsEarned: Int? = null
)

@Serializable
data class LearnedItem(
    val id: String = "",
    val title: String = "",
    val pillarId: String = "learn",
    val category: String? = "General",
    val domain: String? = null,
    val takeaway: String = "",
    val keyTakeaway: String? = null,
    val sourceTitle: String? = null,
    val sourceContext: String? = null,
    val sourceType: String? = "experience",
    val tags: List<String> = emptyList(),
    val emoji: String? = null,
    val recallPrompt: String? = null,
    val recallAnswer: String? = null,
    val repetitions: Int = 0,
    val easeFactor: Double = 2.5,
    val intervalDays: Int = 1,
    val nextReviewDate: String = "",
    val lastReviewedAt: Long? = null,
    val lastReviewedDate: String? = null,
    val reviewCount: Int? = null,
    val masteryLevel: String = "seedling", // 'seedling' | 'familiar' | 'retained' | 'deep' | 'mastered'
    val isFavorite: Boolean = false,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L
)

@Serializable
data class QuietHourSchedule(
    val id: String = "",
    val name: String = "",
    val daysOfWeek: List<Int> = listOf(0, 1, 2, 3, 4, 5, 6), // 0=Sun..6=Sat
    val startTime: String = "23:00",
    val endTime: String = "07:00",
    val enabled: Boolean = true,
    val allowedAlertLevels: List<String> = emptyList(),
    val allowedCategories: List<String> = emptyList()
)

@Serializable
data class AdvancedReminder(
    val id: String = "",
    val linkedEntityId: String = "",
    val linkedEntityType: String = "custom",
    val title: String = "",
    val reason: String? = null,
    val scheduledTime: Long = 0L,
    val alertLevel: String = "normal",
    val deliveryMode: String? = "normal", // 'normal' | 'hard' | 'intrusive'
    val soundPreset: String = "chime",
    val customAudioKey: String? = null,
    val customAudioUrl: String? = null,
    val vibrationPattern: String = "pulse",
    val repeatIntervalMinutes: Int? = null,
    val maxRepetitions: Int? = null,
    val escalateLevel: Boolean? = null,
    val snoozeCount: Int = 0,
    val snoozeDurationMinutes: Int? = 10,
    val status: String = "pending",
    val dismissedAt: Long? = null,
    val isAcknowledged: Boolean? = null,
    val acknowledgedAt: Long? = null,
    val snoozedUntil: Long? = null,
    val createdAt: Long? = null,
    val updatedAt: Long? = null
)

@Serializable
data class ResearchQuestion(
    val id: String = "",
    val question: String = "",
    val answer: String? = null,
    val resolved: Boolean = false
)

@Serializable
data class SavedResource(
    val title: String = "",
    val url: String? = null,
    val notes: String? = null
)

@Serializable
data class ExplorationSubtask(
    val id: String = "",
    val title: String = "",
    val completed: Boolean = false
)

@Serializable
data class ExplorationChecklistItem(
    val id: String = "",
    val title: String = "",
    val isCompleted: Boolean = false
)

@Serializable
data class ExplorationItem(
    val id: String = "",
    val title: String = "",
    val description: String = "",
    val type: String = "idea",
    val tagIds: List<String> = emptyList(),
    val motivation: String = "",
    val notes: String = "",
    val researchNotes: String? = null,
    val pillar: String? = null,
    val researchQuestions: List<ResearchQuestion> = emptyList(),
    val savedResources: List<SavedResource> = emptyList(),
    val location: String? = null,
    val estimatedCost: Double? = null,
    val budgetCurrency: String? = null,
    val timeEstimateMinutes: Int? = null,
    val preparationNotes: String? = null,
    val desiredDate: String? = null,
    val deadline: String? = null,
    val priority: String = "medium",
    val status: String = "idea",
    val linkedGoalId: String? = null,
    val createdTaskIds: List<String> = emptyList(),
    val subtasks: List<ExplorationSubtask> = emptyList(),
    val checklist: List<ExplorationChecklistItem>? = null,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L
)

@Serializable
data class ScreenThemeOverride(
    val preset: String? = null,
    val density: String? = null
)

@Serializable
data class ThemePersonalizationSettings(
    val activePreset: String? = "ink_ember_default",
    val preset: String? = null,
    val layoutDensity: String? = "comfortable",
    val density: String? = null,
    val desktopLayoutMode: String? = null,
    val accentColor: String? = "#E4572E",
    val customAccentColor: String? = null,
    val borderRadiusFactor: Double? = 1.0,
    val reducedMotion: Boolean? = false,
    val soundTunePreference: String? = null,
    val enableHaptics: Boolean? = null,
    val enablePersistentAlarmOverlay: Boolean? = null,
    val screenOverrides: Map<String, ScreenThemeOverride>? = null,
    val fontFamilyPreset: String? = "inter",
    val fontScaleFactor: Double? = 1.0
)

@Serializable
data class WorkoutAudioCues(
    val prepStart: String = "chime",
    val prepEnd: String = "whistle",
    val countdownThreeTwoOne: Boolean = true,
    val workStartWhistle: Boolean = true,
    val restChime: Boolean = true
)

@Serializable
data class WorkoutTimerConfig(
    val preparationSeconds: Int = 15,
    val warmupSeconds: Int? = null,
    val workSeconds: Int? = null,
    val restSeconds: Int = 60,
    val setsCount: Int? = null,
    val roundsCount: Int? = null,
    val cooldownSeconds: Int? = null,
    val defaultPrepSeconds: Int? = null,
    val defaultRestSeconds: Int? = null,
    val chimeOnCountdown: Boolean? = null,
    val vibrateOnTransition: Boolean? = null,
    val soundTune: String? = null,
    val voicePromptEnabled: Boolean? = null,
    val audioCues: WorkoutAudioCues? = null
)

@Serializable
data class CumulativeHistoryPoint(
    val date: String = "",
    val delta: Double = 0.0,
    val value: Double = 0.0
)

@Serializable
data class CompoundingMetric(
    val id: String = "",
    val goalId: String = "",
    val unit: String = "",
    val baselineValue: Double = 0.0,
    val targetValue: Double = 0.0,
    val currentValue: Double = 0.0,
    val cumulativeHistory: List<CumulativeHistoryPoint> = emptyList(),
    val linkedHabitId: String? = null
)

@Serializable
data class HierarchicalMilestone(
    val id: String = "",
    val goalId: String = "",
    val phaseId: String? = null,
    val title: String = "",
    val targetDate: String = "",
    val completed: Boolean = false,
    val childTaskIds: List<String> = emptyList(),
    val order: Int = 0
)

@Serializable
data class VirtueRecord(
    val date: String = "",
    val virtues: Map<String, Boolean> = emptyMap(),
    val eveningReflection: String? = null,
    val timestamp: Long = 0L
)

@Serializable
data class MultiDayAlarm(
    val id: String = "",
    val label: String = "",
    val times: List<String> = listOf("09:00"),
    val perDayTimes: Map<Int, List<String>>? = null, // 0=Sun..6=Sat -> per-day variation
    val intervalDays: Int = 1,
    val startDate: String = "",
    val targetDate: String? = null,
    val enabled: Boolean = true,
    val soundChime: Boolean? = true,
    val vibrate: Boolean? = true,
    val customMessage: String? = null,
    val category: String? = "general",
    val daysOfWeek: List<Int>? = null, // 0=Sun..6=Sat
    val presetType: String? = null, // 'weekdays' | 'weekends' | 'daily' | 'custom'
    val deliveryMode: String? = "normal", // 'normal' | 'hard' | 'intrusive'
    val snoozeDurationMinutes: Int? = 10,
    val soundPreset: String? = null,
    val customAudioUrl: String? = null,
    val vibrationPattern: String? = "pulse"
)

@Serializable
data class ActiveRecallPrompt(
    val id: String = "",
    val question: String = "",
    val category: String? = null,
    val isPreset: Boolean? = null
)

@Serializable
data class AutoBackupLogEntry(
    val id: String = "",
    val date: String = "",
    val timestamp: Long = 0L,
    val sizeBytes: Long = 0L,
    val status: String = "success"
)

@Serializable
data class ImpactDeedRecord(
    val id: String = "",
    val title: String = "",
    val category: String = "kindness_other",
    val recipientType: String = "friend",
    val recipientName: String? = null,
    val linkedContactId: String? = null,
    val date: String = "",
    val timestamp: Long = 0L,
    val notes: String? = null,
    val impactRating: Int = 3,
    val activityRecordId: String? = null,
    val xpEarned: Int = 0,
    val coinsEarned: Int = 0
)

@Serializable
data class RelationshipContact(
    val id: String = "",
    val name: String = "",
    val relationshipType: String = "friend",
    val avatarEmoji: String = "🤝",
    val targetCadenceDays: Int = 7,
    val lastCheckInDate: String = "",
    val preferredChannel: String = "call",
    val notes: String? = null,
    val totalCheckIns: Int = 0,
    val isFavorite: Boolean? = null
)

@Serializable
data class TimeBlockTask(
    val id: String = "",
    val title: String = "",
    val category: String = "deep-work",
    val estimatedDurationMinutes: Int = 30,
    val actualDurationMinutes: Int = 30,
    val scheduledTime: String = "",
    val plannedEndTime: String? = null,
    val actualStartTime: String? = null,
    val actualEndTime: String? = null,
    val date: String = "",
    val completed: Boolean = false,
    val completedAt: String? = null,
    val inTimeline: Boolean = true,
    val notes: String? = null,
    val actualNotes: String? = null,
    val outcome: String? = null,
    val replacedByActivity: String? = null,
    val blockedBy: String? = null,
    val contextReason: String? = null,
    val isBuffer: Boolean? = null,
    val linkedEntityType: String? = null,
    val linkedEntityId: String? = null,
    val parentRangeId: String? = null,
    val orderInSeries: Int? = null,
    val seriesTotalBlocks: Int? = null,
    val reminderEnabled: Boolean? = null,
    val normalCheckInRequired: Boolean? = null,
    val hardAlarmEnabled: Boolean? = null,
    val actualActivity: String? = null,
    val actualCategory: String? = null,
    val timezone: String? = null,
    val checkInStatus: String? = null,
    val checkInCompletedAt: String? = null,
    val status: String? = null, // 'scheduled' | 'completed' | 'paused' | 'skipped' | 'later' | 'tomorrow' | 'cancelled' | 'retired'
    val linkedSystemId: String? = null,
    val linkedReminderId: String? = null,
    val tags: List<String>? = null,
    val color: String? = null,
    // Complete Time Blocking extensions (backward-compatible optional fields)
    val isFlexible: Boolean? = null,
    val windowStart: String? = null,
    val windowEnd: String? = null,
    val origin: String? = null, // 'scheduled' | 'unscheduled' | 'recovery' | 'spontaneous'
    val bufferMinutes: Int? = null,
    val minimumTitle: String? = null,
    val minimumDurationMinutes: Int? = null,
    val standardTitle: String? = null,
    val standardDurationMinutes: Int? = null,
    val stretchTitle: String? = null,
    val stretchDurationMinutes: Int? = null,
    val activeScopeVariant: String? = null, // 'minimum' | 'standard' | 'stretch'
    val isProtectedRecovery: Boolean? = null,
    val pausedReason: String? = null,
    val retiredAt: String? = null,
    val adaptedFromBlockId: String? = null
)

@Serializable
data class PastTimeEditEntry(
    val editedAt: String = "",
    val summary: String = "",
    val previousDurationMinutes: Int? = null,
    val previousOutcome: String? = null
)

@Serializable
data class UnplannedTimeLog(
    val id: String = "",
    val date: String = "",
    val startTime: String = "",
    val endTime: String = "",
    val durationMinutes: Int = 0,
    val title: String = "",
    val category: String = "admin",
    val notes: String? = null,
    val createdAt: String = "",
    val hasConflictWithPlanned: Boolean? = null,
    val conflictDetails: String? = null,
    val timePrecision: String? = null, // "exact" | "approximate"
    val timePeriod: String? = null, // "morning" | "afternoon" | "evening" | "night" | "anytime"
    val origin: String? = null, // "planned" | "unscheduled" | "existing_task"
    val linkedBlockId: String? = null,
    val linkedTaskId: String? = null,
    val whatWasDone: String? = null,
    val outcome: String? = null, // "completed" | "partly_done" | "interrupted" | "overran" | "blocked" | "replaced" | "abandoned"
    val partialCompletionPercent: Int? = null,
    val interrupted: Boolean? = null,
    val frictionTags: List<String>? = null,
    val frictionReason: String? = null,
    val nextAdjustment: String? = null,
    val updatedAt: String? = null,
    val editHistory: List<PastTimeEditEntry>? = null,
    val energyBefore: String? = null, // 'low' | 'steady' | 'high' | 'prefer_not_to_say'
    val energyAfter: String? = null // 'low' | 'steady' | 'high' | 'prefer_not_to_say'
)

@Serializable
data class TimeBlockingDaySession(
    val date: String = "",
    val wholeSessionNote: String? = null,
    val linkedJournalEntryId: String? = null,
    val updatedAt: String = ""
)

@Serializable
data class CategoryTag(
    val id: String = "",
    val name: String = "",
    val colorClass: String = "",
    val icon: String = "🏷️",
    val isCustom: Boolean? = null,
    val isArchived: Boolean? = null,
    val hexColor: String? = null
)

@Serializable
data class DayShutdownReport(
    val date: String = "",
    val completedHours: Double = 0.0,
    val estimatedHours: Double = 0.0,
    val focusScore: Int = 0,
    val completedTaskCount: Int = 0,
    val totalTaskCount: Int = 0,
    val rolledOverCount: Int = 0,
    val notes: String? = null,
    val completedAt: String = ""
)

@Serializable
data class TimeBlockingSettings(
    val startHour: Int = 6,
    val endHour: Int = 23,
    val slotInterval: Int = 60,
    val trackingPreference: String = "ask_minutes", // 'ask_minutes' | 'auto_planned' | 'timer'
    val chapterLabels: Map<String, String>? = null, // morning | afternoon | evening custom labels
    val preferredCanvasMode: String? = null, // 'wave' | 'dial'
    val ambientGradientEnabled: Boolean? = null,
    val shortRestMinutes: Int? = null,
    val longRestMinutes: Int? = null
)

@Serializable
data class ActiveTimeBlockTimerSession(
    val sessionId: String = "",
    val linkedBlockId: String? = null,
    val title: String = "Deep Focus Sprint",
    val category: String = "deep-work",
    val phase: String = "work", // 'work' | 'short_rest' | 'long_rest' | 'custom_rest' | 'paused' | 'ended'
    val prePausePhase: String = "work", // 'work' | 'short_rest' | 'long_rest' | 'custom_rest'
    val targetWorkSeconds: Int = 25 * 60,
    val targetRestSeconds: Int = 5 * 60,
    val accumulatedWorkSeconds: Int = 0,
    val accumulatedPausedSeconds: Int = 0,
    val accumulatedRestSeconds: Int = 0,
    val phaseStartedAtEpochMs: Long = 0L,
    val startedAtEpochMs: Long = 0L,
    val extensionMinutesTotal: Int = 0,
    val interruptionsCount: Int = 0,
    val interruptionLog: List<String> = emptyList(),
    val activeVariant: String = "standard", // 'minimum' | 'standard' | 'stretch'
    val notes: String? = null,
    val recoveredFromRestart: Boolean = false
)

@Serializable
data class TimeBlockingState(
    val tasks: List<TimeBlockTask> = emptyList(),
    val categories: List<CategoryTag> = emptyList(),
    val shutdownReports: List<DayShutdownReport> = emptyList(),
    val autoBufferEnabled: Boolean = true,
    val checkpointAlertsEnabled: Boolean = true,
    val settings: TimeBlockingSettings = TimeBlockingSettings(),
    val unplannedTimeLogs: List<UnplannedTimeLog> = emptyList(),
    val daySessions: Map<String, TimeBlockingDaySession> = emptyMap()
)

@Serializable
data class ScreenTimeAppUsage(
    val id: String = "",
    val name: String = "",
    val category: String = "entertainment",
    val icon: String = "📱",
    val dailyCeilingMinutes: Int = 30,
    val isDoomscrollRisk: Boolean = false
)

@Serializable
data class ScreenTimeSessionRecord(
    val id: String = "",
    val appId: String? = null,
    val appName: String = "",
    val category: String = "entertainment",
    val date: String = "",
    val timestamp: Long = 0L,
    val durationMinutes: Int = 0,
    val isIntentional: Boolean = true,
    val notes: String? = null,
    val triggerCue: String? = null,
    val activityRecordId: String? = null
)

@Serializable
data class ReadingSessionRecord(
    val id: String = "",
    val bookId: String? = null,
    val bookTitle: String = "",
    val author: String? = null,
    val date: String = "",
    val timestamp: Long = 0L,
    val startPage: Int = 0,
    val endPage: Int = 0,
    val pagesRead: Int = 0,
    val durationMinutes: Int = 0,
    val notes: String? = null,
    val favoriteQuote: String? = null,
    val readingSpeedPpm: Double? = null,
    val activityRecordId: String? = null,
    val xpEarned: Int = 0,
    val coinsEarned: Int = 0
)

@Serializable
data class ExercisePersonalBest(
    val maxReps: Int? = null,
    val maxWeightKg: Double? = null,
    val bestVolumeKg: Double? = null,
    val lastPerformedDate: String? = null
)

@Serializable
data class ExerciseItem(
    val id: String = "",
    val name: String = "",
    val pattern: String = "push",
    val category: String = "calisthenics",
    val primaryMuscle: String = "",
    val secondaryMuscles: List<String>? = null,
    val equipment: String = "bodyweight",
    val icon: String = "💪",
    val formCues: List<String> = emptyList(),
    val defaultSets: Int = 3,
    val defaultReps: Int = 10,
    val defaultWeightKg: Double? = null,
    val defaultRestSeconds: Int = 60,
    val personalBest: ExercisePersonalBest? = null,
    val isCustom: Boolean? = null
)

@Serializable
data class WorkoutSet(
    val setNumber: Int = 1,
    val reps: Int = 0,
    val weightKg: Double = 0.0,
    val isCompleted: Boolean = false,
    val rpe: Double? = null,
    val completedAt: Long? = null
)

@Serializable
data class WorkoutExerciseLog(
    val exerciseId: String = "",
    val exerciseName: String = "",
    val pattern: String = "push",
    val icon: String = "💪",
    val sets: List<WorkoutSet> = emptyList(),
    val notes: String? = null
)

@Serializable
data class WorkoutRoutineExercise(
    val exerciseId: String = "",
    val sets: Int = 3,
    val targetReps: Int = 10,
    val targetWeightKg: Double? = null,
    val restSeconds: Int = 60,
    val notes: String? = null
)

@Serializable
data class WorkoutRoutineTemplate(
    val id: String = "",
    val name: String = "",
    val description: String = "",
    val icon: String = "💪",
    val movementPatterns: List<String> = emptyList(),
    val estimatedMinutes: Int = 30,
    val exercises: List<WorkoutRoutineExercise> = emptyList(),
    val linkedSkillId: String? = null,
    val linkedTargetId: String? = null,
    val warmupNotes: String? = null,
    val cooldownNotes: String? = null,
    val isCustom: Boolean? = null,
    val createdAt: Long? = null
)

@Serializable
data class WorkoutSessionRecord(
    val id: String = "",
    val date: String = "",
    val timestamp: Long = 0L,
    val routineName: String = "",
    val routineId: String? = null,
    val durationMinutes: Int = 0,
    val totalVolumeReps: Int = 0,
    val totalVolumeKg: Double = 0.0,
    val exercises: List<WorkoutExerciseLog> = emptyList(),
    val overallRpe: Double? = null,
    val notes: String? = null,
    val activityRecordId: String? = null,
    val xpEarned: Int = 0,
    val coinsEarned: Int = 0,
    val newPersonalBests: List<String>? = null
)

@Serializable
data class AdaptiveReminderChannels(
    val routines: Boolean = true,
    val targets: Boolean = true,
    val relationships: Boolean = true,
    val screenCurfew: Boolean = true,
    val caffeineCutoff: Boolean = true,
    val learning: Boolean = true
)

@Serializable
data class AdaptiveReminderSettings(
    val enabled: Boolean = true,
    val webNotificationsEnabled: Boolean = false,
    val soundEnabled: Boolean = true,
    val defaultDeliveryMode: String? = "normal",
    val allowHardAlarms: Boolean? = true,
    val quietHoursStart: String = "22:30",
    val quietHoursEnd: String = "07:00",
    val channels: AdaptiveReminderChannels = AdaptiveReminderChannels(),
    val snoozedUntil: Map<String, Long> = emptyMap(),
    val dismissedToday: Map<String, String> = emptyMap()
)

@Serializable
data class AdaptiveReminderItem(
    val id: String = "",
    val title: String = "",
    val message: String = "",
    val category: String = "routine",
    val urgency: String = "due_now", // 'critical' | 'urgent' | 'due_now' | 'upcoming' | 'gentle'
    val deliveryMode: String? = "normal",
    val icon: String = "⏰",
    val domainBadge: String = "",
    val dueTimeLabel: String = "",
    val timestamp: Long = 0L,
    val actionType: String? = null,
    val actionPayload: String? = null,
    val actionLabel: String? = null
)

@Serializable
data class FrictionLogEntry(
    val id: String = "",
    val taskId: String = "",
    val taskTitle: String? = null,
    val timeBlockId: String? = null,
    val reason: String = "other",
    val customNote: String? = null,
    val note: String? = null,
    val scheduledTime: String? = null,
    val timestamp: Long = 0L,
    val actionTaken: String? = null, // 'snooze' | 'miss' | 'dismiss'
    val snoozeDurationMinutes: Int? = null
)

@Serializable
data class AdvanceReminderOffset(
    val id: String = "",
    val offsetUnit: String = "days", // 'months' | 'weeks' | 'days' | 'hours'
    val offsetValue: Int = 1,
    val enabled: Boolean = true,
    val intensity: String = "normal", // 'normal' | 'hard'
    val customSoundUri: String? = null,
    val triggered: Boolean? = null
)

@Serializable
data class FutureChecklistItem(
    val id: String = "",
    val text: String = "",
    val completed: Boolean = false
)

@Serializable
data class FutureHorizonPlan(
    val id: String = "",
    val title: String = "",
    val description: String = "",
    val category: String = "other",
    val startDate: String = "",
    val endDate: String? = null,
    val startTime: String? = null,
    val endTime: String? = null,
    val isRange: Boolean = false,
    val status: String = "planned",
    val customLogoUrl: String? = null,
    val customAudioUrl: String? = null,
    val advanceReminders: List<AdvanceReminderOffset> = emptyList(),
    val checklistItems: List<FutureChecklistItem> = emptyList(),
    val location: String? = null,
    val notes: String? = null,
    val woopOutcome: String? = null,
    val woopObstacle: String? = null,
    val woopPlan: String? = null,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L
)

@Serializable
data class RecallAttempt(
    val id: String = "",
    val topicId: String = "",
    val topicTitle: String = "",
    val modeId: String = "definition",
    val prompt: String = "",
    val userAnswer: String = "",
    val confidence: Int? = null,
    val difficulty: String? = null, // "hard" | "ok" | "easy"
    val createdAt: String = "",
    val nextReviewDate: String? = null
)

// === RELATIONSHIP GRAPH TYPES (src/types/relationships.ts) ===

@Serializable
data class DomainBaseline(
    val status: String = "not_measured",
    val metricLabel: String? = null,
    val currentValue: JsonElement? = null,
    val targetValue: JsonElement? = null,
    val qualitativeNotes: String? = null,
    val lastAssessedDate: String? = null,
    val currentScore: Int = 5,
    val targetScore: Int = 8,
    val ifThenCue: String? = null,
    val woopObstacle: String? = null,
    val assessmentCount: Int = 0,
    val previousScore: Int? = null,
    val previousAssessedDate: String? = null
)

@Serializable
data class TransformationDomain(
    val id: String = "",
    val key: String = "",
    val name: String = "",
    val icon: String = "✨",
    val color: String = "",
    val accentHex: String = "#10b981",
    val vision: String = "",
    val desiredOutcome: String = "",
    val whyItMatters: String = "",
    val baseline: DomainBaseline = DomainBaseline(),
    val goalIds: List<String> = emptyList(),
    val habitIds: List<String> = emptyList(),
    val skillIds: List<String> = emptyList(),
    val taskIds: List<String> = emptyList(),
    val timeBlockIds: List<String>? = emptyList(),
    val tags: List<String> = emptyList(),
    val notes: String? = null,
    val isCustom: Boolean? = null,
    val isArchived: Boolean? = null,
    val isActive: Boolean? = true,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L
)

@Serializable
data class GoalMilestone(
    val id: String = "",
    val title: String = "",
    val isCompleted: Boolean = false,
    val targetDate: String? = null,
    val completedAt: Long? = null,
    val notes: String? = null
)

@Serializable
data class ConnectedGoal(
    val id: String = "",
    val domainId: String? = null,
    val parentGoalId: String? = null,
    val title: String = "",
    val description: String = "",
    val priority: String = "medium",
    val status: String = "active",
    val skillIds: List<String> = emptyList(),
    val taskIds: List<String> = emptyList(),
    val habitIds: List<String> = emptyList(),
    val subGoalIds: List<String>? = null,
    val milestones: List<GoalMilestone> = emptyList(),
    val targetDate: String? = null,
    val completedAt: Long? = null,
    val progressPercent: Int = 0,
    val tags: List<String> = emptyList(),
    val notes: String? = null,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L
)

@Serializable
data class TaskChecklistItem(
    val id: String = "",
    val text: String = "",
    val completed: Boolean = false,
    val completedAt: Long? = null
)

@Serializable
data class ConnectedTask(
    val id: String = "",
    val title: String = "",
    val description: String? = null,
    val goalId: String? = null,
    val skillId: String? = null,
    val domainId: String? = null,
    val pillar: String = "build",
    val priority: String = "medium",
    val status: String = "todo",
    val checklist: List<TaskChecklistItem> = emptyList(),
    val estimatedDurationMinutes: Int = 30,
    val actualDurationMinutes: Int? = null,
    val scheduledDate: String? = null,
    val timeBlockId: String? = null,
    val tags: List<String> = emptyList(),
    val notes: String? = null,
    val isBacklog: Boolean = true,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L,
    val completedAt: Long? = null
)

@Serializable
data class ConnectedTimeBlock(
    val id: String = "",
    val date: String = "",
    val startTime: String = "",
    val endTime: String = "",
    val estimatedDurationMinutes: Int = 30,
    val actualDurationMinutes: Int? = null,
    val durationMinutes: Int? = null,
    val isCompleted: Boolean? = null,
    val linkedEntityType: String = "standalone",
    val linkedEntityId: String? = null,
    val linkedSkillId: String? = null,
    val linkedGoalId: String? = null,
    val linkedDomainId: String? = null,
    val domainId: String? = null,
    val title: String = "",
    val category: String = "deep-work",
    val tags: List<String> = emptyList(),
    val priority: String = "medium",
    val designation: String = "flexible",
    val bufferMinutes: Int? = null,
    val outcome: String = "scheduled",
    val outcomeReflection: String? = null,
    val nextAction: String? = null,
    val checklist: List<TaskChecklistItem> = emptyList(),
    val allocatedTaskIds: List<String>? = null,
    val reminderEnabled: Boolean? = null,
    val hardAlarmEnabled: Boolean? = null,
    val notes: String? = null,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L
)

@Serializable
data class TransformationCycle(
    val id: String = "",
    val domainIds: List<String> = emptyList(),
    val priorityGoalIds: List<String> = emptyList(),
    val cycleDuration: JsonElement = JsonPrimitive(30), // 7 | 30 | 60 | 90 | 'custom'
    val customDays: Int? = null,
    val startDate: String = "",
    val endDate: String = "",
    val status: String = "active",
    val weeklyActionIds: List<String> = emptyList(),
    val reflectionNotes: String? = null,
    val completionChoice: String? = null,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L
)

@Serializable
data class ProgressEventRecord(
    val id: String = "",
    val timestamp: Long = 0L,
    val date: String = "",
    val sourceEntityType: String = "task",
    val sourceEntityId: String = "",
    val pillar: String = "build",
    val xpEarned: Int = 0,
    val coinsEarned: Int? = 0,
    val metadata: JsonObject? = null
)

@Serializable
data class AppState(
    val v: Int = 23,
    val nodes: List<NodeItem> = emptyList(),
    val ev: List<EventRecord> = emptyList(),
    val jr: List<JournalEntry> = emptyList(),
    val rm: List<AlertItem> = emptyList(),
    val st: List<StudyTopic> = emptyList(),
    val urges: List<UrgeItem> = emptyList(),
    val learnStack: List<LearnItem> = emptyList(),
    val goodDeeds: List<GoodDeedEntry> = emptyList(),
    val rewardShop: List<RewardItem> = emptyList(),
    val weeklyReviews: List<WeeklyReviewEntry> = emptyList(),
    val dailyThreeStreak: DailyThreeStreakInfo = DailyThreeStreakInfo(),
    val snapshots: List<BackupSnapshot> = emptyList(),
    val lowEnergyMode: Boolean = false,
    val lowEnergyEssentialIds: List<String> = listOf("w", "m1", "j"),
    val restDayTokens: Int = 0,
    val usedRestDays: List<String> = emptyList(),
    val lastVisitDate: String = "",
    val comebackBonus: ComebackBonusInfo? = null,
    val coins: Int = 0,
    val routines: List<RoutineFlow> = emptyList(),
    val habitStacks: List<HabitStackLink> = emptyList(),
    val activeMomentumHabitId: String? = null,
    val antiGoals: List<AntiGoalItem> = emptyList(),
    val activeSprint: LifeSprintGoal? = null,
    val circadianConfig: CircadianConfig = CircadianConfig(),
    val habitContracts: List<HabitContract> = emptyList(),
    val penaltyVaultCoins: Int = 0,
    val weeklyQuests: List<WeeklyQuest> = emptyList(),
    val isDarkMode: Boolean = false,
    val videoResources: List<VideoResourceItem> = emptyList(),
    val bookResources: List<BookResourceItem> = emptyList(),
    val pinLockEnabled: Boolean = false,
    val pinHash: String = "",
    val lockJournal: Boolean = true,
    val lockUrges: Boolean = true,
    val lockAppLaunch: Boolean = false,
    val lockReviews: Boolean? = null,
    val biometricUnlockEnabled: Boolean? = null,
    val roadmapGoals: List<RoadmapGoal> = emptyList(),
    val roadmapSteps: List<RoadmapStep> = emptyList(),
    val roadmapTags: List<RoadmapTag> = emptyList(),
    val measurableTargets: List<MeasurableTarget> = emptyList(),
    val activityRecords: List<ActivityRecord> = emptyList(),
    val sharedTags: List<SharedTag> = emptyList(),
    val exerciseLibrary: List<ExerciseItem> = emptyList(),
    val workoutTemplates: List<WorkoutRoutineTemplate> = emptyList(),
    val workoutSessions: List<WorkoutSessionRecord> = emptyList(),
    val readingSessions: List<ReadingSessionRecord> = emptyList(),
    val screenTimeSessions: List<ScreenTimeSessionRecord> = emptyList(),
    val screenTimeApps: List<ScreenTimeAppUsage> = emptyList(),
    val impactDeeds: List<ImpactDeedRecord> = emptyList(),
    val relationshipContacts: List<RelationshipContact> = emptyList(),
    val adaptiveReminderSettings: AdaptiveReminderSettings? = null,
    val virtueRecords: List<VirtueRecord>? = null,
    val multiDayAlarms: List<MultiDayAlarm>? = null,
    val activeRecallPrompts: List<ActiveRecallPrompt>? = null,
    val autoBackupLogs: List<AutoBackupLogEntry>? = null,
    val lastAutoBackupCheck: Long? = null,
    // BQ-005 Interconnected Entities & Transformation Studio
    val connectedDomains: List<TransformationDomain>? = null,
    val connectedGoals: List<ConnectedGoal>? = null,
    val connectedTasks: List<ConnectedTask>? = null,
    val connectedTimeBlocks: List<ConnectedTimeBlock>? = null,
    val transformationCycles: List<TransformationCycle>? = null,
    val progressEvents: List<ProgressEventRecord>? = null,
    // Schema v21 extensions
    val quietHourSchedules: List<QuietHourSchedule>? = null,
    val advancedReminders: List<AdvancedReminder>? = null,
    val explorationItems: List<ExplorationItem>? = null,
    val explorations: List<ExplorationItem>? = null, // legacy alias tolerated during import
    val themePersonalization: ThemePersonalizationSettings? = null,
    val workoutTimerConfig: WorkoutTimerConfig? = null,
    val compoundingMetrics: List<CompoundingMetric>? = null,
    val hierarchicalMilestones: List<HierarchicalMilestone>? = null,
    val unplannedTimeLogs: List<UnplannedTimeLog>? = null,
    val timeBlockingDaySessions: Map<String, TimeBlockingDaySession>? = null,
    val customCategories: List<CategoryTag>? = null,
    val activeTimeBlockingViewStyle: String? = null,
    // Schema v22 extensions
    val timeBlocks: List<TimeBlockTask>? = null,
    val frictionLogs: List<FrictionLogEntry>? = null,
    val mvdModeEnabled: Boolean? = null,
    val mvdEssentialTaskIds: List<String>? = null,
    val userSettings: JsonObject? = null,
    val identityCompass: JsonObject? = null,
    val sprintGoal: JsonObject? = null,
    // Schema v23 extensions
    val learnedItems: List<LearnedItem>? = null,
    // Schema v24 extensions
    val futureHorizonPlans: List<FutureHorizonPlan>? = null,
    // Life Systems extensions (backward-compatible optional field)
    val systems: List<LifeSystem>? = null,
    // Time Blocking Overhaul persisted preferences (backward-compatible optional fields)
    val timeBlockingSettings: TimeBlockingSettings? = null,
    val timeBlockingAutoBufferEnabled: Boolean? = null,
    val activeTimeBlockTimer: ActiveTimeBlockTimerSession? = null,
    // Feynman Active Retrieval Studio attempts (backward-compatible optional field)
    val recallAttempts: List<RecallAttempt>? = null,
    // Unified companion stores (backward-compatible optional fields; Room stays v4)
    val journalCompanionStore: JournalCompanionStoreSnapshot? = null,
    val videoProgressStore: VideoProgressStoreSnapshot? = null,
    // Ecosystem activity feed & ripple history
    val ecosystemFeed: List<EcosystemRippleEvent>? = null,
    // Subtle gamification: XP/coin daily limiter ledger, store history & pacing settings
    val rewardHistory: List<RewardRedemptionEntry>? = null,
    val xpLimiterLedger: Map<String, XpLimiterLedgerDay>? = null,
    val dailyXpSoftCap: Int? = null,
    val dailyXpHardCap: Int? = null,
    val starterRewardsInitialized: Boolean? = null,
    // Unified Life Atlas (backward-compatible optional fields; Room stays v5)
    val lifeAtlasItems: List<LifeAtlasItem>? = null,
    val lifeAtlasLogs: List<LifeAtlasEntry>? = null,
    // Courses & Learning Progression (backward-compatible optional fields; Room stays v5)
    val courses: List<CourseItem>? = null,
    val courseSessions: List<CourseStudySession>? = null,
    // Cairn Becoming Studio (backward-compatible optional fields; Room stays v5)
    val becomingPathways: List<BecomingPathway>? = null,
    val becomingLogs: List<BecomingReviewEntry>? = null,
    val becomingPreferences: BecomingPreferences? = null,
    // Cairn Fieldbook (backward-compatible optional fields; Room stays v5)
    val fieldbookGuides: List<FieldbookGuide>? = null,
    val fieldbookCollections: List<FieldbookCollection>? = null,
    val fieldbookUseLogs: List<FieldbookUseLog>? = null,
    val fieldbookPreferences: FieldbookPreferences? = null,
    // Cairn Flagship Everyday English Speaking & Conversation Studio (backward-compatible optional field; Room stays v5)
    val englishPracticeStudio: EnglishPracticeStudioState? = null,
    // Cairn Phase 5 Personal Development Learning Ecosystem (backward-compatible optional field; Room stays v5)
    val learningEcosystem: LearningEcosystemState? = null,
    // Cairn Stage 1 Money & Venture Pillar (backward-compatible optional field; Room stays v5)
    val moneyPillar: MoneyPillarState? = null,
    // Cairn Stage 2 Whole-Life 16-Domain Development System (backward-compatible optional field; Room stays v5)
    val wholeLifeProgress: WholeLifeProgressState? = null,
    // Cairn G4 Universal .clx Learning Packs (backward-compatible optional field; Room stays v5)
    val clxLibrary: ClxLibraryState? = null,
    // Cairn G6 Declarative .cxext Extension Platform (backward-compatible optional field; Room stays v5)
    val cxextState: CxextPlatformState? = null,
    // Cairn Prompt 6 Canonical Curated Resources & Research Packs (backward-compatible optional field; Room stays v5)
    val curatedLibrary: CuratedLibraryState? = null,
    // Cairn Life OS Global Capture Inbox (backward-compatible optional field; Room stays v5)
    val captureInbox: List<CaptureRecord>? = null,
    // Cairn 12 Life Domain confidence tracking (domain overview chips)
    val psychDomainConfidence: Int = 0,
    val commDomainConfidence: Int = 0,
    val englishDomainConfidence: Int = 0,
    val fitnessDomainConfidence: Int = 0,
    val appearanceDomainConfidence: Int = 0,
    val creativityDomainConfidence: Int = 0,
    val safetyDomainConfidence: Int = 0,
    val identityDomainConfidence: Int = 0,
    val moneyDomainConfidence: Int = 0,
    val learningDomainConfidence: Int = 0,
    val careerDomainConfidence: Int = 0,
    val relationshipsDomainConfidence: Int = 0,
)

@Serializable
data class WholeLifeActionRecord(
    val id: String = "",
    val domainId: String = "",
    val loggedAtMs: Long = 0L,
    val dateStr: String = "",
    val note: String = ""
)

@Serializable
data class WholeLifeProgressState(
    val activeDomainId: String = "wl_physical_vitality",
    val completedLessonIds: List<String> = emptyList(),
    val completedExerciseIds: List<String> = emptyList(),
    val practicalActionCounts: Map<String, Int> = emptyMap(),
    val practicalActionLogs: List<WholeLifeActionRecord> = emptyList(),
    val updatedAtMs: Long = 0L
)

@Serializable
data class BecomingTurningPoint(
    val id: String = "",
    val dateStr: String = "",
    val title: String = "",
    val note: String = "",
    val kind: String = "learning", // "shift" | "boundary" | "return" | "learning"
    val createdAtMs: Long = 0L
)

@Serializable
data class BecomingRevision(
    val id: String = "",
    val directionStatement: String = "",
    val valuesWhy: String = "",
    val boundaryNote: String = "",
    val editedAtMs: Long = 0L,
    val note: String = ""
)

@Serializable
data class BecomingPractice(
    val id: String = "",
    val title: String = "",
    val minimumAction: String = "",
    val standardAction: String = "",
    val stretchAction: String = "",
    val cueText: String = "",
    val frequencyLabel: String = "3x/week · flexible",
    val weeklyTargetCount: Int = 3,
    val durationMinutes: Int = 10,
    val woopWish: String = "",
    val woopOutcome: String = "",
    val woopObstacle: String = "",
    val woopPlan: String = "",
    val comBBarrier: String = "none", // "none" | "capability" | "opportunity" | "motivation"
    val suggestedAdjustment: String = "",
    val planBAction: String = "",
    val linkedSkillId: String? = null,
    val linkedResourceType: String? = null, // "course" | "book" | "video" | "learned"
    val linkedResourceId: String? = null,
    val linkedResourceTitle: String? = null,
    val goodEnoughDefinition: String = "",
    val isArchived: Boolean = false,
    val updatedAtMs: Long = 0L
)

@Serializable
data class BecomingRehearsalScript(
    val situation: String = "",
    val realisticScene: String = "",
    val chosenResponse: String = "",
    val likelyDifficulty: String = "",
    val flexibleResponse: String = "",
    val takeaway: String = "",
    val includeGrounding: Boolean = false,
    val durationMinutes: Int = 3,
    val updatedAtMs: Long = 0L
)

@Serializable
data class BecomingPathway(
    val id: String = "",
    val domainKey: String = "self_mastery",
    val domainName: String = "Personal Mastery",
    val icon: String = "sparkles",
    val meaningFocus: String = "habits", // "habits" | "goals" | "roles" | "actions" | "values" | "relationships" | "future_self"
    val valuesWhy: String = "",
    val directionStatement: String = "",
    val boundaryNote: String = "",
    val futureSelfNote: String = "",
    val futureSelfSnapshot: String = "",
    val futureSelfLetter: String = "",
    val futureSelfLetterReviewDate: String? = null,
    val strengthsNote: String = "",
    val personalExamples: String = "",
    val notThisDistinction: String = "",
    val roleContexts: List<String> = emptyList(),
    val contextCues: List<String> = emptyList(),
    val identityTensionNote: String = "",
    val socialSupportNote: String = "",
    val relationshipValues: List<String> = emptyList(),
    val rehearsalDraft: String = "",
    val rehearsalScript: BecomingRehearsalScript? = null,
    val userOutcomeLabel: String = "",
    val userOutcomeTargetPerWeek: Int = 3,
    val reviewCadenceDays: Int = 7,
    val nextReviewDate: String? = null,
    val experimentHypothesis: String = "",
    val experimentStartDate: String? = null,
    val experimentObservation: String = "",
    val turningPoints: List<BecomingTurningPoint> = emptyList(),
    val compassionateResetAtMs: Long? = null,
    val stopReasonNote: String = "",
    val status: String = "active", // "active" | "paused" | "archived"
    val isRelationshipDomain: Boolean = false,
    val linkedGoalIds: List<String> = emptyList(),
    val linkedHabitIds: List<String> = emptyList(),
    val linkedTaskIds: List<String> = emptyList(),
    val linkedRoadmapGoalIds: List<String> = emptyList(),
    val linkedTimeBlockIds: List<String> = emptyList(),
    val linkedReminderIds: List<String> = emptyList(),
    val linkedLearnedIds: List<String> = emptyList(),
    val linkedCourseIds: List<String> = emptyList(),
    val linkedBookIds: List<String> = emptyList(),
    val linkedVideoIds: List<String> = emptyList(),
    val practices: List<BecomingPractice> = emptyList(),
    val revisions: List<BecomingRevision> = emptyList(),
    val hiddenOnTodayUntilDate: String? = null,
    val pinnedOnToday: Boolean = false,
    val createdAtMs: Long = 0L,
    val updatedAtMs: Long = 0L
)

@Serializable
data class BecomingReviewEntry(
    val id: String = "",
    val pathwayId: String = "",
    val practiceId: String? = null,
    val dateStr: String = "",
    val timestampMs: Long = 0L,
    val entryKind: String = "practice_log", // "practice_log" | "review" | "evidence_for" | "evidence_against" | "positive_moment" | "setback" | "urge_followup" | "repair" | "reciprocity"
    val outcome: String = "done", // "done" | "adapted" | "not_today" | "skipped_review"
    val sizeUsed: String = "standard", // "minimum" | "standard" | "stretch" | "plan_b"
    val timeOfDayBucket: String = "", // "morning" | "afternoon" | "evening" | ""
    val contextLabel: String = "",
    val difficultyInterpretation: String = "", // "too_hard" | "wrong_cue" | "low_energy" | "meaningful_stretch" | ""
    val stillWantedCheck: String = "", // "yes" | "unsure" | "needs_shrink" | "no" | ""
    val frictionTags: List<String> = emptyList(),
    val whatMadeEasier: String = "",
    val whatGotInTheWay: String = "",
    val whatLearned: String = "",
    val whatToChange: String = "",
    val gratitudeNote: String = "",
    val fitRating: String = "unsure", // "useful" | "neutral" | "unhelpful" | "unsure"
    val safetyFlagTriggered: Boolean = false,
    val reflectionLinkedOnly: Boolean = false
)

@Serializable
data class BecomingPreferences(
    val introDismissed: Boolean = false,
    val hideTodaySurface: Boolean = false,
    val allPromptsPaused: Boolean = false,
    val todaySnoozedDate: String? = null,
    val preferredTodayPathwayId: String? = null,
    val preferredTodayPracticeId: String? = null,
    val meaningChooserSelection: String = "habits",
    val lastPostUrgePromptDismissedDate: String? = null,
    val savedObstaclePatterns: List<String> = emptyList(),
    val showEvidenceCards: Boolean = true,
    val hideProgressSummaries: Boolean = false,
    val progressSummaryResetAtMs: Long? = null
)

@Serializable
data class EcosystemRippleEvent(
    val id: String = "",
    val dateStr: String = "",
    val timestampMs: Long = 0L,
    val sourceHub: String = "",
    val actionTitle: String = "",
    val summary: String = "",
    val affectedHubs: List<String> = emptyList(),
    val xpDelta: Int = 0,
    val coinsDelta: Int = 0,
    val isUndone: Boolean = false,
    val metadata: Map<String, String> = emptyMap()
)

@Serializable
data class SystemActionLevel(
    val level: String = "minimum", // 'minimum' | 'standard' | 'stretch'
    val title: String = "Smallest useful action",
    val description: String = "",
    val kind: String = "check", // 'check' | 'count' | 'duration' | 'step' | 'existing_practice'
    val targetValue: Int? = null,
    val unit: String? = null,
    val linkedPracticeIds: List<String>? = null
)

@Serializable
data class LifeSystem(
    val id: String = "",
    val name: String = "Untitled system",
    val area: String? = null,
    val icon: String = "⚙️",
    val purpose: String = "",
    val whyItMatters: String? = null,
    val domainId: String? = null,
    val pillarId: String? = null,
    val practiceIds: List<String> = emptyList(),
    val linkedGoalIds: List<String> = emptyList(),
    val linkedTargetIds: List<String> = emptyList(),
    val linkedRoutineIds: List<String> = emptyList(),
    val linkedReminderIds: List<String> = emptyList(),
    val linkedTimeBlockIds: List<String> = emptyList(),
    val minimum: SystemActionLevel = SystemActionLevel(
        level = "minimum",
        title = "Smallest useful action",
        description = "",
        kind = "check"
    ),
    val standard: SystemActionLevel = SystemActionLevel(
        level = "standard",
        title = "Normal practice",
        description = "",
        kind = "check"
    ),
    val stretch: SystemActionLevel? = null,
    val trigger: String? = null,
    val preferredTime: String = "anytime", // 'morning' | 'afternoon' | 'evening' | 'anytime'
    val activeWeekdays: List<Int>? = null,
    val recoveryAction: String? = null,
    val recoveryWindowMinutes: Int? = null,
    val lowEnergyPlan: String? = null,
    val badMoodPlan: String? = null,
    val timePressurePlan: String? = null,
    val travelFallback: String? = null,
    val interruptionPlan: String? = null,
    val emergencyPlan: String? = null,
    val illnessOrPainPause: String? = null,
    val pausedReason: String? = null, // 'illness' | 'emergency' | 'travel' | 'rest' | 'custom'
    val pausedNote: String? = null,
    val weeklyReviewPrompt: String? = null,
    val reviewCadence: String = "weekly", // 'weekly' | 'monthly'
    val lastReviewedAt: Long? = null,
    val nextReviewDate: String? = null,
    val priority: String = "normal", // 'essential' | 'high' | 'normal' | 'low'
    val status: String = "active", // 'active' | 'paused' | 'archived'
    val isVisibleToday: Boolean = true,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L
)

@Serializable
data class EnglishStudioLessonProgress(
    val lessonId: String = "",
    val completed: Boolean = false,
    val completedAtMs: Long? = null,
    val lastPracticedDate: String? = null,
    val exerciseAnswers: Map<String, String> = emptyMap(),
    val exerciseCorrect: Map<String, Boolean> = emptyMap(),
    val exerciseBestScore: Map<String, Int> = emptyMap(),
    val attemptsCount: Int = 0,
    val passedExerciseCount: Int = 0,
    val notes: String = "",
    val realWorldAppliedNote: String = "",
    val realWorldAppliedCount: Int = 0,
    val confidenceRating: Int? = null,
    val lowEnergyCompleted: Boolean = false,
    val skippedViaPlacement: Boolean = false,
    val masteryStatus: String = "unstarted" // "unstarted" | "explored" | "practised" | "applied" | "consistent"
)

@Serializable
data class EnglishSpeakingPracticeRecord(
    val id: String = "",
    val clientSubmissionId: String = "",
    val dateStr: String = "",
    val timestampMs: Long = 0L,
    val lessonId: String = "",
    val promptTitle: String = "",
    val durationSeconds: Int = 60,
    val lowEnergyAdapted: Boolean = false,
    val usedModelAudio: Boolean = false,
    val micCapabilityStatus: String = "manifest_gated", // "manifest_gated" | "permission_denied" | "ready" | "unavailable"
    val spokenDraftText: String = "",
    val draftFeedbackSummary: String = "",
    val selfCheckPacing: Int = 3,
    val selfCheckClarity: Int = 3,
    val selfCheckPauseControl: Int = 3,
    val difficultyFlagged: Boolean = false,
    val dimensionId: String = "clarity_pacing"
)

@Serializable
data class EnglishConversationProgress(
    val scenarioId: String = "",
    val currentTurnIndex: Int = 0,
    val selectedChoiceIds: List<String> = emptyList(),
    val customDraftsByTurn: Map<Int, String> = emptyMap(),
    val turnStrongFlags: Map<Int, Boolean> = emptyMap(),
    val completedCount: Int = 0,
    val lastOutcomeTag: String = "",
    val lastCompletedDate: String? = null,
    val updatedAtMs: Long = 0L
)

@Serializable
data class EnglishReviewMistakeEntry(
    val id: String = "",
    val itemType: String = "exercise", // "exercise" | "speaking_phrase" | "playbook_script" | "scenario_turn"
    val sourceId: String = "",
    val dimensionId: String = "clarity_pacing",
    val title: String = "",
    val promptText: String = "",
    val userAttempt: String = "",
    val expectedGuidance: String = "",
    val dueDateStr: String = "",
    val repetitions: Int = 0,
    val intervalDays: Int = 1,
    val easeFactor: Double = 2.5,
    val resolved: Boolean = false,
    val attemptsCount: Int = 1,
    val lastReviewedDate: String? = null
)

@Serializable
data class EnglishRealWorldApplicationRecord(
    val id: String = "",
    val dateStr: String = "",
    val timestampMs: Long = 0L,
    val lessonId: String = "",
    val dimensionId: String = "clarity_pacing",
    val contextLabel: String = "",
    val outcomeNote: String = "",
    val confidenceRating: Int = 3
)

@Serializable
data class EnglishPracticeStudioState(
    val selectedLevelId: String = "level_1_foundations",
    val activeLessonId: String? = null,
    val activeScenarioId: String? = null,
    val activeStudioMode: String = "path", // "path" | "lesson" | "speaking" | "scenarios" | "review"
    val lessonProgressById: Map<String, EnglishStudioLessonProgress> = emptyMap(),
    val speakingHistory: List<EnglishSpeakingPracticeRecord> = emptyList(),
    val scenarioProgressById: Map<String, EnglishConversationProgress> = emptyMap(),
    val reviewQueue: List<EnglishReviewMistakeEntry> = emptyList(),
    val completedPlaybookIds: List<String> = emptyList(),
    val realWorldApplications: List<EnglishRealWorldApplicationRecord> = emptyList(),
    val processedSubmissionKeys: List<String> = emptyList(),
    val placementCompleted: Boolean = false,
    val placementBaselineLevelId: String? = null,
    val selfBaselineConfidence: String = "",
    val selfBaselineGoalContext: String = "",
    val weeklyTargetMinutes: Int = 60,
    val dailyGoalMinutes: Int = 10,
    val lastPracticedDate: String? = null,
    val streakDays: Int = 0,
    val preferredSpeechRate: Float = 1.0f
)

// =========================================================================
// Phase 5 — Personal Development Learning Ecosystem (Shared Multi-Domain Model)
// =========================================================================

@Serializable
data class LearningCrossDomainLink(
    val targetDomainId: String = "",
    val targetLessonId: String? = null,
    val conceptBridge: String = "",
    val educationalReason: String = ""
)

@Serializable
data class LearningCompetencySpec(
    val id: String = "",
    val domainId: String = "",
    val title: String = "",
    val description: String = "",
    val observableIndicator: String = ""
)

@Serializable
data class LearningDomainSpec(
    val id: String = "",
    val code: String = "", // "A".."F"
    val title: String = "",
    val shortTitle: String = "",
    val subtitle: String = "",
    val whyItMatters: String = "",
    val categoryKey: String = "learning", // matches LocalSanctuaryStyle categoryPalette keys
    val difficultyBand: String = "Foundations -> Applied",
    val nonClinicalDisclaimer: String? = null,
    val ethicalNote: String? = null,
    val relatedDomainIds: List<String> = emptyList(),
    val crossDomainLinks: List<LearningCrossDomainLink> = emptyList(),
    val linksToEnglishStudio: Boolean = false,
    val competencies: List<LearningCompetencySpec> = emptyList()
)

@Serializable
data class LearningStageSpec(
    val id: String = "",
    val index: Int = 1,
    val title: String = "",
    val levelLabel: String = "Foundations", // "Foundations" | "Developing" | "Applied"
    val subtitle: String = "",
    val moduleIds: List<String> = emptyList()
)

@Serializable
data class LearningModuleSpec(
    val id: String = "",
    val pathwayId: String = "",
    val stageId: String = "",
    val title: String = "",
    val summary: String = "",
    val prerequisiteModuleIds: List<String> = emptyList(),
    val lessonIds: List<String> = emptyList()
)

@Serializable
data class LearningPathwaySpec(
    val id: String = "",
    val domainId: String = "",
    val title: String = "",
    val summary: String = "",
    val targetOutcome: String = "",
    val estimatedMinutesPerSession: Int = 8,
    val stages: List<LearningStageSpec> = emptyList()
)

@Serializable
data class LearningExerciseSpec(
    val id: String = "",
    val kind: String = "choice", // "choice" | "scenario_analysis" | "evidence_check" | "fallacy_spot" | "argument_evaluation" | "multi_step" | "error_correction" | "rewrite_prompt" | "open_reflection"
    val prompt: String = "",
    val contextHint: String = "",
    val options: List<String> = emptyList(),
    val correctOptionIndex: Int = 0,
    val acceptedAlternativeIndices: List<Int> = emptyList(),
    val requiredSignals: List<String> = emptyList(),
    val rubricCriteria: List<String> = emptyList(),
    val argumentPremises: List<String> = emptyList(),
    val multiStepPrompts: List<String> = emptyList(),
    val whyItMattersHint: String = "",
    val alternativeReasoningHint: String = "",
    val explanation: String = "",
    val researchTag: String = "practical_framework", // "established_finding" | "scientific_theory" | "ongoing_debate" | "practical_framework" | "illustrative_example" | "needs_sourcing" | "personal_exercise"
    val isNonGradedReflection: Boolean = false
)

@Serializable
data class LearningLessonSpec(
    val id: String = "",
    val domainId: String = "",
    val pathwayId: String = "",
    val stageId: String = "",
    val moduleId: String = "",
    val orderIndex: Int = 1,
    val title: String = "",
    val summary: String = "",
    val estimatedMinutes: Int = 7,
    val difficultyRank: Int = 1, // 1..8 non-decreasing within pathway
    val isOptional: Boolean = false,
    val sourceValidationStatus: String = "framework", // "validated_concept" | "framework" | "needs_research_validation"
    val prerequisiteLessonIds: List<String> = emptyList(),
    val competencyIds: List<String> = emptyList(),
    val learningObjectives: List<String> = emptyList(),
    val whyItMatters: String = "",
    val coreExplanation: String = "",
    val concreteExamples: List<String> = emptyList(),
    val commonMisconceptions: List<String> = emptyList(),
    val researchTag: String = "practical_framework",
    val researchNote: String = "",
    val appliedChallengePrompt: String = "",
    val recallQuestion: String = "",
    val recallAnswer: String = "",
    val exercises: List<LearningExerciseSpec> = emptyList(),
    val relatedLessonIds: List<String> = emptyList(),
    val crossDomainNote: String = "",
    val englishStudioScenarioId: String? = null,
    val contentVersion: Int = 1
)

@Serializable
data class LearningScenarioOptionSpec(
    val id: String = "",
    val label: String = "",
    val responseMove: String = "",
    val quality: String = "strong", // "strong" | "valid_alternative" | "risky" | "weak"
    val rationale: String = "",
    val nextTurnId: String? = null,
    val isValidAlternative: Boolean = false
)

@Serializable
data class LearningScenarioTurnSpec(
    val id: String = "",
    val prompt: String = "",
    val contextNote: String = "",
    val options: List<LearningScenarioOptionSpec> = emptyList()
)

@Serializable
data class LearningScenarioSpec(
    val id: String = "",
    val domainId: String = "",
    val pathwayId: String = "",
    val title: String = "",
    val subtitle: String = "",
    val difficultyRank: Int = 1,
    val learningObjective: String = "",
    val relevantInformation: String = "",
    val decisionOpportunity: String = "",
    val evaluationCriteria: List<String> = emptyList(),
    val transferableLesson: String = "",
    val ethicalFraming: String = "",
    val competencyIds: List<String> = emptyList(),
    val linkedLessonIds: List<String> = emptyList(),
    val researchTag: String = "illustrative_example",
    val turns: List<LearningScenarioTurnSpec> = emptyList()
)

@Serializable
data class LearningCompletionSnapshot(
    val contentVersion: Int = 1,
    val completedDateStr: String = "",
    val lowEnergyAdapted: Boolean = false,
    val timestampMs: Long = 0L
)

@Serializable
data class LearningAssessmentAttempt(
    val id: String = "",
    val exerciseId: String = "",
    val exerciseKind: String = "",
    val submittedSummary: String = "",
    val isCorrect: Boolean = false,
    val isNonGradedReflection: Boolean = false,
    val contentVersion: Int = 1,
    val dateStr: String = "",
    val timestampMs: Long = 0L
)

@Serializable
data class LearningLessonProgress(
    val lessonId: String = "",
    val explored: Boolean = false,
    val completed: Boolean = false,
    val lowEnergyAdapted: Boolean = false,
    val attemptsCount: Int = 0,
    val exerciseSubmitted: Map<String, Boolean> = emptyMap(),
    val exerciseCorrect: Map<String, Boolean> = emptyMap(),
    val exerciseSelectedText: Map<String, String> = emptyMap(),
    // Privacy boundary: stored locally only; never scored, ranked, or leaked into progress metrics.
    val privateReflectionNote: String = "",
    val confidenceRating: Int? = null,
    val appliedCount: Int = 0,
    val completedDateStr: String? = null,
    val completedContentVersion: Int? = null,
    val archivedCompletionHistory: List<LearningCompletionSnapshot> = emptyList(),
    val assessmentHistory: List<LearningAssessmentAttempt> = emptyList(),
    val lastTouchedAtMs: Long = 0L,
    val contentVersion: Int = 1
)

@Serializable
data class LearningScenarioProgress(
    val scenarioId: String = "",
    val currentTurnId: String? = null,
    val completed: Boolean = false,
    val strongMovesCount: Int = 0,
    val alternativeMovesCount: Int = 0,
    val totalMovesCount: Int = 0,
    val lastMoveFeedback: String = "",
    val completedDateStr: String? = null,
    val lastUpdatedAtMs: Long = 0L
)

@Serializable
data class LearningAppliedChallengeRecord(
    val id: String = "",
    val domainId: String = "",
    val lessonId: String = "",
    val competencyId: String = "",
    val contextLabel: String = "",
    val outcomeNote: String = "",
    val confidenceRating: Int = 3,
    val dateStr: String = "",
    val createdAtMs: Long = 0L
)

@Serializable
data class LearningReviewItem(
    val id: String = "",
    val domainId: String = "",
    val lessonId: String = "",
    val competencyId: String = "",
    val title: String = "",
    val prompt: String = "",
    val answer: String = "",
    val sourceKind: String = "lesson_recall", // "lesson_recall" | "exercise_miss" | "scenario_review"
    val repetitions: Int = 0,
    val easeFactor: Double = 2.5,
    val intervalDays: Int = 1,
    val dueDateStr: String = "",
    val lastReviewedDateStr: String? = null,
    val resolved: Boolean = false
)

@Serializable
data class CaptureRecord(
    val id: String = "",
    val text: String = "",
    val kindHint: String = "unsorted",
    val status: String = "inbox",
    val sourceSurface: String = "global_capture",
    val createdDateStr: String = "",
    val createdAtMs: Long = 0L,
    val updatedAtMs: Long = 0L,
    val archivedAtMs: Long? = null,
    val trashedAtMs: Long? = null,
    val convertedKind: String? = null,
    val convertedRecordId: String? = null

// ============ 12 LIFE DOMAIN IDENTIFIERS ============
val DOMAIN_PSYCHOLOGY = "dom_psych"
val DOMAIN_COMMUNICATION = "dom_comm"
val DOMAIN_ENGLISH = "dom_english"
val DOMAIN_FITNESS = "dom_fitness"
val DOMAIN_APPEARANCE = "dom_appearance"
val DOMAIN_CREATIVITY = "dom_creativity"
val DOMAIN_SAFETY = "dom_safety"
val DOMAIN_IDENTITY = "dom_identity"
val DOMAIN_MONEY = "dom_money"
val DOMAIN_LEARNING = "dom_learning"
val DOMAIN_CAREER = "dom_career"
val DOMAIN_RELATIONSHIPS = "dom_relationships"

@Serializable
data class DomainPsychology(
    val id: String = DOMAIN_PSYCHOLOGY,
    val name: String = "Psychology",
    val description: String = "Mind, emotions, behavior and self-understanding",
    val strengths: List<String> = emptyList(),
    val interests: List<String> = emptyList(),
    val assessment: String = "not_assessed", // 'not_assessed' | 'estimated' | 'known' | 'uncertain'
    val confidence: Int = 0,
    val lastAssessed: Long = 0L
)

@Serializable
data class DomainCommunication(
    val id: String = DOMAIN_COMMUNICATION,
    val name: String = "Communication",
    val description: String = "Understanding people, clear expression, relationships",
    val strengths: List<String> = emptyList(),
    val interests: List<String> = emptyList(),
    val assessment: String = "not_assessed",
    val confidence: Int = 0,
    val lastAssessed: Long = 0L
)

@Serializable
data class DomainEnglish(
    val id: String = DOMAIN_ENGLISH,
    val name: String = "English",
    val description: String = "Language development and practical usage",
    val strengths: List<String> = emptyList(),
    val interests: List<String> = emptyList(),
    val assessment: String = "not_assessed",
    val confidence: Int = 0,
    val lastAssessed: Long = 0L
)

@Serializable
data class DomainFitness(
    val id: String = DOMAIN_FITNESS,
    val name: String = "Fitness",
    val description: String = "Physical health, strength, mobility and wellbeing",
    val strengths: List<String> = emptyList(),
    val interests: List<String> = emptyList(),
    val assessment: String = "not_assessed",
    val confidence: Int = 0,
    val lastAssessed: Long = 0L
)

@Serializable
data class DomainAppearance(
    val id: String = DOMAIN_APPEARANCE,
    val name: String = "Appearance",
    val description: String = "Grooming, personal style and presentation",
    val strengths: List<String> = emptyList(),
    val interests: List<String> = emptyList(),
    val assessment: String = "not_assessed",
    val confidence: Int = 0,
    val lastAssessed: Long = 0L
)

@Serializable
data class DomainCreativity(
    val id: String = DOMAIN_CREATIVITY,
    val name: String = "Creativity",
    val description: String = "Creative projects, arts, hobbies and exploration",
    val strengths: List<String> = emptyList(),
    val interests: List<String> = emptyList(),
    val assessment: String = "not_assessed",
    val confidence: Int = 0,
    val lastAssessed: Long = 0L
)

@Serializable
data class DomainSafety(
    val id: String = DOMAIN_SAFETY,
    val name: String = "Safety",
    val description: String = "Resilience, personal infrastructure and risk management",
    val strengths: List<String> = emptyList(),
    val interests: List<String> = emptyList(),
    val assessment: String = "not_assessed",
    val confidence: Int = 0,
    val lastAssessed: Long = 0L
)

@Serializable
data class DomainIdentity(
    val id: String = DOMAIN_IDENTITY,
    val name: String = "Identity",
    val description: String = "Self-understanding, values and direction",
    val strengths: List<String> = emptyList(),
    val interests: List<String> = emptyList(),
    val assessment: String = "not_assessed",
    val confidence: Int = 0,
    val lastAssessed: Long = 0L
)

@Serializable
data class DomainMoney(
    val id: String = DOMAIN_MONEY,
    val name: String = "Money",
    val description: String = "Financial literacy and money management",
    val strengths: List<String> = emptyList(),
    val interests: List<String> = emptyList(),
    val assessment: String = "not_assessed",
    val confidence: Int = 0,
    val lastAssessed: Long = 0L
)

@Serializable
data class DomainLearning(
    val id: String = DOMAIN_LEARNING,
    val name: String = "Learning",
    val description: String = "Knowledge, skills and intellectual development",
    val strengths: List<String> = emptyList(),
    val interests: List<String> = emptyList(),
    val assessment: String = "not_assessed",
    val confidence: Int = 0,
    val lastAssessed: Long = 0L
)

@Serializable
data class DomainCareer(
    val id: String = DOMAIN_CAREER,
    val name: String = "Career",
    val description: String = "Professional development and economic opportunities",
    val strengths: List<String> = emptyList(),
    val interests: List<String> = emptyList(),
    val assessment: String = "not_assessed",
    val confidence: Int = 0,
    val lastAssessed: Long = 0L
)

@Serializable
data class DomainRelationships(
    val id: String = DOMAIN_RELATIONSHIPS,
    val name: String = "Relationships",
    val description: String = "Social intelligence, connections and interpersonal skills",
    val strengths: List<String> = emptyList(),
    val interests: List<String> = emptyList(),
    val assessment: String = "not_assessed",
    val confidence: Int = 0,
    val lastAssessed: Long = 0L
)

@Serializable
data class LearningEcosystemState(
    val schemaVersion: Int = 1,
    val activeDomainId: String = DOMAIN_PSYCHOLOGY,
    val activePathwayId: String = "path_psych",
    val activeLessonId: String? = null,
    val activeScenarioId: String? = null,
    val activeStudioMode: String = "domains", // "domains" | "path" | "lesson" | "scenarios" | "review"
    val preferredDomainIds: List<String> = emptyList(),
    val dismissedJournalSuggestionIds: List<String> = emptyList(),
    val dismissedRecommendationIds: List<String> = emptyList(),
    val lastContentVersionSeen: Int = 1,
    val dailyReviewCap: Int = 4,
    val lessonProgressById: Map<String, LearningLessonProgress> = emptyMap(),
    val scenarioProgressById: Map<String, LearningScenarioProgress> = emptyMap(),
    val appliedChallenges: List<LearningAppliedChallengeRecord> = emptyList(),
    val reviewQueue: List<LearningReviewItem> = emptyList(),
    val processedSubmissionKeys: List<String> = emptyList(),
    val lastPracticedDate: String? = null,
    val streakDays: Int = 0
)
    val schemaVersion: Int = 1,
    val activeDomainId: String = "dom_psych",
    val activePathwayId: String = "path_psych",
    val activeLessonId: String? = null,
    val activeScenarioId: String? = null,
    val activeStudioMode: String = "domains", // "domains" | "path" | "lesson" | "scenarios" | "review"
    val preferredDomainIds: List<String> = emptyList(),
    val dismissedJournalSuggestionIds: List<String> = emptyList(),
    val dismissedRecommendationIds: List<String> = emptyList(),
    val lastContentVersionSeen: Int = 1,
    val dailyReviewCap: Int = 4,
    val lessonProgressById: Map<String, LearningLessonProgress> = emptyMap(),
    val scenarioProgressById: Map<String, LearningScenarioProgress> = emptyMap(),
    val appliedChallenges: List<LearningAppliedChallengeRecord> = emptyList(),
    val reviewQueue: List<LearningReviewItem> = emptyList(),
    val processedSubmissionKeys: List<String> = emptyList(),
    val lastPracticedDate: String? = null,
    val streakDays: Int = 0
)
