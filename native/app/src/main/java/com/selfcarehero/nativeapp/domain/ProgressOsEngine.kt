package com.selfcarehero.nativeapp.domain

import kotlinx.serialization.Serializable
import java.time.Instant

// ============ PROGRESS OS: 6 PROGRESS TYPES ============

// 1. Activity Progress: What you did
@Serializable
data class ActivityEvent(
    val id: String = "",
    val occurredAt: Long = Instant.now().toEpochMilli(),
    val eventType: String = "general", // 'lesson_completed' | 'practice_done' | 'task_completed' | 'journal_entry' | 'milestone' | 'goal_progress' | 'general'
    val title: String = "",
    val description: String = "",
    val domain: String = DOMAIN_LEARNING,
    val relatedConceptId: String? = null,
    val relatedGoalId: String? = null,
    val relatedProjectId: String? = null,
    val relatedLessonId: String? = null,
    val artifactUri: String? = null, // URI to recording, file, note, etc.
    val durationMinutes: Int? = null,
    val tags: List<String> = emptyList()
)

// 2. Completion Progress: What you finished
@Serializable
data class CompletionRecord(
    val id: String = "",
    val completedAt: Long = Instant.now().toEpochMilli(),
    val title: String = "",
    val description: String = "",
    val domain: String = DOMAIN_LEARNING,
    val relatedConceptId: String? = null,
    val relatedGoalId: String? = null,
    val relatedProjectId: String? = null,
    val evidenceActivityId: String? = null, // Linked activity event
    val tags: List<String> = emptyList()
)

// 3. Knowledge Progress: What you understand and remember
@Serializable
data class KnowledgeRecord(
    val conceptId: String = "",
    val masteryLevel: Int = 0, // 0-6 mastery scale
    val learnedAt: Long = Instant.now().toEpochMilli(),
    val recallSuccessCount: Int = 0,
    val recallFailCount: Int = 0,
    val lastReviewed: Long = 0L,
    val nextReviewDue: Long = 0L,
    val reviewStrategy: String = "spaced_repetition", // 'spaced_repetition' | 'active_recall' | 'elaboration' | 'teach_back'
    val notes: String = ""
)

// 4. Skill Progress: What you can perform
@Serializable
data class SkillRecord(
    val skillId: String = "",
    val skillName: String = "",
    val competenceLevel: Int = 0, // 0=Not started, 1=Discovered, 2=Understood, 3=Practised, 4=Applied, 5=Demonstrated, 6=Maintained
    val lastPracticed: Long = 0L,
    val practiceCount: Int = 0,
    val demonstrationCount: Int = 0,
    val lastDemonstrated: Long = 0L,
    val evidenceActivityIds: List<String> = emptyList(),
    val assessmentDate: Long = 0L,
    val assessmentResult: String = "" // Description of assessment
)

// 5. Outcomes Progress: What changed in your life
@Serializable
data class OutcomeRecord(
    val id: String = "",
    val recordedAt: Long = Instant.now().toEpochMilli(),
    val title: String = "",
    val description: String = "",
    val domain: String = DOMAIN_LEARNING,
    val relatedGoalId: String? = null,
    val relatedProjectId: String? = null,
    val beforeState: String = "",
    val afterState: String = "",
    val evidence: String = "", // Description or URI
    val measuredOn: String = "", // e.g., "energy", "confidence", "productivity", "mood"
    val ratingBefore: Int = 0,
    val ratingAfter: Int = 0,
    val tags: List<String> = emptyList()
)

// 6. Consistency Progress: How regularly you engage
@Serializable
data class ConsistencyRecord(
    val skillOrConceptId: String = "",
    val consistencyType: String = "daily", // 'daily' | 'weekly' | 'monthly'
    val daysEngaged: Int = 0,
    val totalDaysTracked: Int = 0,
    val streakDays: Int = 0,
    val longestStreak: Int = 0,
    val firstEngaged: Long = 0L,
    val lastEngaged: Long = 0L,
    val engagementRate: Double = 0.0, // percentage
    val lastMissingDay: Long = 0L
)

// ============ PROGRESS OS ENGINE ============

object ProgressOsEngine {
    
    // Record a new activity event
    fun recordActivity(event: ActivityEvent): String {
        return event.id
    }
    
    // Record a completion
    fun recordCompletion(record: CompletionRecord): String {
        return record.id
    }
    
    // Update knowledge progress for a concept
    fun updateKnowledgeProgress(
        conceptId: String,
        masteryLevel: Int,
        notes: String = "",
        nowMs: Long = Instant.now().toEpochMilli()
    ): KnowledgeRecord {
        val level = masteryLevel.coerceIn(0, 6)
        val nextReviewDue = when (level) {
            in 0..1 -> nowMs + 24 * 60 * 60 * 1000L // review tomorrow
            in 2..3 -> nowMs + 3 * 24 * 60 * 60 * 1000L // review in 3 days
            in 4..5 -> nowMs + 7 * 24 * 60 * 60 * 1000L // review in 7 days
            else -> nowMs + 30 * 24 * 60 * 60 * 1000L // review in 30 days
        }
        return KnowledgeRecord(
            conceptId = conceptId,
            masteryLevel = level,
            learnedAt = nowMs,
            lastReviewed = nowMs,
            nextReviewDue = nextReviewDue,
            notes = notes
        )
    }
    
    // Update skill competence level
    fun updateSkillRecord(
        skillId: String,
        skillName: String,
        competenceLevel: Int,
        practiceCount: Int = 0,
        demonstrationCount: Int = 0,
        nowMs: Long = Instant.now().toEpochMilli()
    ): SkillRecord {
        return SkillRecord(
            skillId = skillId,
            skillName = skillName,
            competenceLevel = competenceLevel.coerceIn(0, 6),
            lastPracticed = nowMs,
            practiceCount = practiceCount,
            demonstrationCount = demonstrationCount,
            lastDemonstrated = if (demonstrationCount > 0) nowMs else 0L
        )
    }
    
    // Record an outcome change
    fun recordOutcome(
        title: String, 
        description: String, 
        domain: String, 
        relatedGoalId: String? = null,
        relatedProjectId: String? = null,
        beforeState: String = "",
        afterState: String = "",
        measuredOn: String = "general",
        ratingBefore: Int = 0,
        ratingAfter: Int = 0
    ): OutcomeRecord {
        return OutcomeRecord(
            id = java.util.UUID.randomUUID().toString(),
            title = title,
            description = description,
            domain = domain,
            relatedGoalId = relatedGoalId,
            relatedProjectId = relatedProjectId,
            beforeState = beforeState,
            afterState = afterState,
            measuredOn = measuredOn,
            ratingBefore = ratingBefore,
            ratingAfter = ratingAfter
        )
    }
    
    // Update consistency tracking
    fun updateConsistencyRecord(
        skillOrConceptId: String,
        consistencyType: String,
        lastEngaged: Long = Instant.now().toEpochMilli(),
        totalDaysTracked: Int = 1,
        daysEngaged: Int = 1,
        longestStreak: Int = 1,
        lastMissingDay: Long = 0L
    ): ConsistencyRecord {
        val engagedDays = daysEngaged.coerceAtMost(totalDaysTracked)
        val engagementRatio = if (totalDaysTracked > 0) engagedDays.toDouble() / totalDaysTracked else 0.0
        return ConsistencyRecord(
            skillOrConceptId = skillOrConceptId,
            consistencyType = consistencyType,
            daysEngaged = engagedDays,
            totalDaysTracked = totalDaysTracked,
            streakDays = longestStreak,
            longestStreak = longestStreak,
            firstEngaged = lastEngaged - totalDaysTracked * 24 * 60 * 60 * 1000L,
            lastEngaged = lastEngaged,
            engagementRate = engagementRatio * 100,
            lastMissingDay = lastMissingDay
        )
    }
    
    // Get the 6 progress types summary for a user
    fun getProgressSummary(
        activityCount: Int,
        completionCount: Int, 
        conceptsTracked: Int,
        skillsTracked: Int,
        outcomesRecorded: Int,
        consistencyDays: Int
    ): String {
        return """
            Activity events: $activityCount
            Completions: $completionCount
            Knowledge concepts: $conceptsTracked
            Skills developed: $skillsTracked
            Outcomes recorded: $outcomesRecorded
            Consistency streak: $consistencyDays days
            """.trimIndent()
    }
}
