package com.selfcarehero.nativeapp.domain

import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import java.time.Clock
import java.time.LocalTime
import java.util.concurrent.atomic.AtomicLong
import kotlin.math.abs
import kotlin.math.roundToInt

data class DomainSeedConfig(
    val key: String,
    val name: String,
    val icon: String,
    val color: String,
    val accentHex: String,
    val vision: String,
    val desiredOutcome: String,
    val whyItMatters: String,
    val defaultMetricLabel: String
)

data class QuickAddTaskParams(
    val title: String = "",
    val description: String? = null,
    val pillar: String = "build",
    val priority: String = "medium",
    val energyLevel: String? = null,
    val estimatedDurationMinutes: Int? = 30,
    val scheduledDate: String? = null,
    val goalId: String? = null,
    val domainId: String? = null,
    val skillId: String? = null,
    val tags: List<String> = emptyList(),
    val notes: String? = null,
    val isBacklog: Boolean? = null,
    val scheduleTimeBlock: Boolean = false,
    val startTime: String? = null
)

data class QuickAddGoalParams(
    val title: String = "",
    val description: String = "",
    val domainId: String? = null,
    val pillar: String = "build",
    val priority: String = "medium",
    val targetDate: String? = null,
    val initialMilestones: List<String> = emptyList(),
    val tags: List<String> = emptyList(),
    val notes: String? = null
)

data class QuickAddTimeBlockParams(
    val title: String = "",
    val date: String = "",
    val startTime: String = "",
    val durationMinutes: Int = 30,
    val category: String = "deep-work",
    val priority: String = "medium",
    val designation: String = "flexible",
    val linkedEntityType: String = "standalone",
    val linkedEntityId: String? = null,
    val tags: List<String> = emptyList(),
    val notes: String? = null
)

data class PayloadValidation(
    val valid: Boolean,
    val error: String? = null
)

data class InterconnectedSchedulePrefill(
    val title: String,
    val category: String,
    val duration: Int,
    val date: String,
    val startTime: String,
    val notes: String,
    val sourceType: String,
    val sourceId: String,
    val linkedSkillId: String? = null,
    val linkedGoalId: String? = null,
    val linkedDomainId: String? = null
)

data class TodayFocusSummary(
    val todayDate: String,
    val activeBlock: ConnectedTimeBlock?,
    val nextUpcomingBlock: ConnectedTimeBlock?,
    val todayBlocks: List<ConnectedTimeBlock>,
    val totalBlocks: Int,
    val completedBlocks: Int,
    val completionPercent: Int,
    val totalHabitsCount: Int,
    val completedHabitsCount: Int,
    val habitsPercent: Int
)

object RelationshipEngine {
    private val progressEventSeq = AtomicLong(0L)
    val CANONICAL_DOMAIN_SEEDS = listOf(
        DomainSeedConfig(
            key = "appearance_grooming",
            name = "Appearance & Grooming",
            icon = "✨",
            color = "from-amber-500/20 to-orange-500/20 text-amber-300 border-amber-500/30",
            accentHex = "#f59e0b",
            vision = "Cultivate intentional personal presentation, hygiene, hair, skincare routines, and timeless style.",
            desiredOutcome = "Look and feel consistently put-together with effortless, disciplined daily grooming habits.",
            whyItMatters = "Self-respect begins with how we treat and present our physical vessel.",
            defaultMetricLabel = "Grooming Routine Consistency"
        ),
        DomainSeedConfig(
            key = "fitness_movement",
            name = "Fitness & Movement",
            icon = "💪",
            color = "from-emerald-500/20 to-teal-500/20 text-emerald-300 border-emerald-500/30",
            accentHex = "#10b981",
            vision = "Build functional strength, athletic mobility, cardiovascular endurance, and injury-resilient joint health.",
            desiredOutcome = "Execute calisthenics progressions, daily movement quotas, and consistent physical recovery.",
            whyItMatters = "Physical capability expands mental clarity, longevity, and everyday energy.",
            defaultMetricLabel = "Weekly Workout Sessions"
        ),
        DomainSeedConfig(
            key = "posture_body_language",
            name = "Posture & Body Language",
            icon = "🧍",
            color = "from-cyan-500/20 to-blue-500/20 text-cyan-300 border-cyan-500/30",
            accentHex = "#06b6d4",
            vision = "Develop open, upright spinal alignment, relaxed shoulders, ergonomic awareness, and confident non-verbal presence.",
            desiredOutcome = "Eliminate forward-head posture and present natural calm and poise across any environment.",
            whyItMatters = "Body language shapes internal neurochemistry and external interpersonal trust.",
            defaultMetricLabel = "Hourly Posture Resets"
        ),
        DomainSeedConfig(
            key = "nutrition_hydration",
            name = "Nutrition & Hydration",
            icon = "🥗",
            color = "from-green-500/20 to-emerald-500/20 text-green-300 border-green-500/30",
            accentHex = "#22c55e",
            vision = "Fuel the body with nutrient-dense whole foods, optimal hydration, and mindful eating habits.",
            desiredOutcome = "Maintain stable glycemic energy throughout the day with zero mid-afternoon brain fog.",
            whyItMatters = "Nutrition directly powers cellular recovery, cognitive speed, and emotional stability.",
            defaultMetricLabel = "Daily Water Intake (L)"
        ),
        DomainSeedConfig(
            key = "sleep_recovery",
            name = "Sleep & Recovery",
            icon = "🌙",
            color = "from-indigo-500/20 to-purple-500/20 text-indigo-300 border-indigo-500/30",
            accentHex = "#6366f1",
            vision = "Master circadian alignment, wind-down rituals, deep restorative sleep, and intentional active rest.",
            desiredOutcome = "Wake up naturally refreshed without grogginess or dependence on excessive stimulants.",
            whyItMatters = "Sleep is the master physiological reset for memory consolidation and cellular repair.",
            defaultMetricLabel = "Sleep Window Consistency"
        ),
        DomainSeedConfig(
            key = "communication",
            name = "Communication & Expression",
            icon = "🎙️",
            color = "from-sky-500/20 to-indigo-500/20 text-sky-300 border-sky-500/30",
            accentHex = "#0284c7",
            vision = "Articulate ideas with brevity, vocal warmth, empathetic active listening, and persuasive clarity.",
            desiredOutcome = "Speak with confidence in meetings, communicate boundaries clearly, and master storytelling.",
            whyItMatters = "The quality of your life is determined by the clarity of your communication.",
            defaultMetricLabel = "Active Listening Reps"
        ),
        DomainSeedConfig(
            key = "social_confidence",
            name = "Social Confidence & Relationships",
            icon = "🤝",
            color = "from-rose-500/20 to-pink-500/20 text-rose-300 border-rose-500/30",
            accentHex = "#f43f5e",
            vision = "Nurture deep authentic friendships, assert compassionate boundaries, and eliminate social avoidance.",
            desiredOutcome = "Initiate conversations comfortably and invest regularly in high-trust relationships.",
            whyItMatters = "Strong interpersonal relationships are the single greatest predictor of human fulfillment.",
            defaultMetricLabel = "Weekly Social Check-Ins"
        ),
        DomainSeedConfig(
            key = "emotional_wellbeing",
            name = "Emotional Wellbeing & Mental Health",
            icon = "🧠",
            color = "from-teal-500/20 to-cyan-500/20 text-teal-300 border-teal-500/30",
            accentHex = "#14b8a6",
            vision = "Cultivate stoic emotional resilience, cognitive restructuring (CBT), urge surfing, and self-compassion.",
            desiredOutcome = "Observe difficult emotional waves without impulsive reactions or destructive numbing behaviors.",
            whyItMatters = "Mastering the mind allows one to choose constructive responses amidst any adversity.",
            defaultMetricLabel = "Daily Reflection Completion"
        ),
        DomainSeedConfig(
            key = "knowledge_learning",
            name = "Knowledge & Deep Learning",
            icon = "📚",
            color = "from-violet-500/20 to-purple-500/20 text-violet-300 border-violet-500/30",
            accentHex = "#8b5cf6",
            vision = "Pursue lifelong active learning, spaced repetition recall (SM-2), deep reading, and mental models.",
            desiredOutcome = "Read books with high retention and explain complex ideas through the Feynman technique.",
            whyItMatters = "Compounded knowledge is the ultimate leverage in an evolving world.",
            defaultMetricLabel = "Pages Read / Flashcard Reps"
        ),
        DomainSeedConfig(
            key = "career_earning",
            name = "Career & Earning Capability",
            icon = "💼",
            color = "from-blue-500/20 to-cyan-500/20 text-blue-300 border-blue-500/30",
            accentHex = "#3b82f6",
            vision = "Build rare and valuable transferable skills, public portfolio assets, professional leverage, and career autonomy.",
            desiredOutcome = "Advance deliberately towards career milestones and high-value professional contributions.",
            whyItMatters = "Vocational mastery provides autonomy, economic security, and meaningful impact.",
            defaultMetricLabel = "Deep Work Sprint Hours"
        ),
        DomainSeedConfig(
            key = "financial_capability",
            name = "Financial Capability & Literacy",
            icon = "🪙",
            color = "from-emerald-500/20 to-green-500/20 text-emerald-300 border-emerald-500/30",
            accentHex = "#059669",
            vision = "Practice mindful budgeting, savings buffers, debt freedom, subscription mindfulness, and financial security.",
            desiredOutcome = "Maintain 6-month emergency cushion and eliminate impulsive, unaligned expenditures.",
            whyItMatters = "Financial clarity eliminates chronic survival anxiety and buys life freedom.",
            defaultMetricLabel = "Weekly Budget Review Done"
        ),
        DomainSeedConfig(
            key = "lifestyle_environment",
            name = "Lifestyle & Physical Environment",
            icon = "🌿",
            color = "from-lime-500/20 to-emerald-500/20 text-lime-300 border-lime-500/30",
            accentHex = "#84cc16",
            vision = "Curate a decluttered, tranquil living and working space that supports deep focus and restorative calm.",
            desiredOutcome = "Keep personal spaces orderly with minimal friction between intention and action.",
            whyItMatters = "Our external physical environment reflects and shapes our internal mental headspace.",
            defaultMetricLabel = "Daily Workspace Reset"
        ),
        DomainSeedConfig(
            key = "digital_presence",
            name = "Digital Presence & Wellbeing",
            icon = "📱",
            color = "from-fuchsia-500/20 to-pink-500/20 text-fuchsia-300 border-fuchsia-500/30",
            accentHex = "#d946ef",
            vision = "Reclaim attentional sovereignty from algorithmic doomscrolling and build a thoughtful digital portfolio.",
            desiredOutcome = "Zero mindless screen time, healthy digital curfews, and intentional online creation.",
            whyItMatters = "Attention is the raw currency of human consciousness and creative achievement.",
            defaultMetricLabel = "Screen Time Below Ceiling"
        ),
        DomainSeedConfig(
            key = "values_life_direction",
            name = "Values & Life Direction",
            icon = "🧭",
            color = "from-amber-500/20 to-yellow-500/20 text-amber-300 border-amber-500/30",
            accentHex = "#d97706",
            vision = "Anchor daily choices in core ethical virtues (Franklin 13-Virtues), long-term vision, and life harmony.",
            desiredOutcome = "Live with high integrity, where actions match personal beliefs and long-term purpose.",
            whyItMatters = "Without a compass of core values, speed and productivity are merely wasted motion.",
            defaultMetricLabel = "Evening Virtue Audit"
        )
    )

    fun createInitialTransformationDomains(nowMs: Long = System.currentTimeMillis()): List<TransformationDomain> {
        return CANONICAL_DOMAIN_SEEDS.map { seed ->
            TransformationDomain(
                id = "domain_${seed.key}",
                key = seed.key,
                name = seed.name,
                icon = seed.icon,
                color = seed.color,
                accentHex = seed.accentHex,
                vision = seed.vision,
                desiredOutcome = seed.desiredOutcome,
                whyItMatters = seed.whyItMatters,
                baseline = DomainBaseline(
                    status = "not_measured",
                    metricLabel = seed.defaultMetricLabel
                ),
                tags = listOf(seed.key),
                notes = "",
                isCustom = false,
                isArchived = false,
                isActive = true,
                createdAt = nowMs,
                updatedAt = nowMs
            )
        }
    }

    fun normalizeDomainKey(rawId: String?): String {
        val clean = rawId.orEmpty().trim()
        return clean.removePrefix("domain_").removePrefix("dom_")
    }

    fun domainsMatch(leftId: String?, rightId: String?): Boolean {
        val a = normalizeDomainKey(leftId)
        val b = normalizeDomainKey(rightId)
        return a.isNotEmpty() && a == b
    }

    fun detachTaskFromGoal(task: ConnectedTask, nowMs: Long = System.currentTimeMillis()): ConnectedTask {
        return task.copy(
            goalId = null,
            isBacklog = task.timeBlockId == null,
            updatedAt = nowMs
        )
    }

    fun detachGoalFromDomain(goal: ConnectedGoal, nowMs: Long = System.currentTimeMillis()): ConnectedGoal {
        return goal.copy(domainId = null, updatedAt = nowMs)
    }

    fun calculateGoalProgress(goal: ConnectedGoal, linkedTasks: List<ConnectedTask> = emptyList()): Int {
        val milestoneTotal = goal.milestones.size
        val milestoneDone = goal.milestones.count { it.isCompleted }
        val taskTotal = linkedTasks.size
        val taskDone = linkedTasks.count { it.status == "done" }
        val totalUnits = milestoneTotal + taskTotal
        if (totalUnits == 0) {
            return if (goal.status == "completed") 100 else 0
        }
        return (((milestoneDone + taskDone).toDouble() / totalUnits.toDouble()) * 100.0).roundToInt()
    }

    fun createProgressEvent(
        sourceEntityType: String,
        sourceEntityId: String,
        pillar: String,
        xpEarned: Int,
        coinsEarned: Int = 0,
        dateStr: String = DateTimeUtils.todayStr(),
        metadata: JsonObject? = null,
        nowMs: Long = System.currentTimeMillis()
    ): ProgressEventRecord {
        val seq = progressEventSeq.incrementAndGet() % 10000L
        return ProgressEventRecord(
            id = "pe_${nowMs}_${abs(sourceEntityId.hashCode()) % 10000}_$seq",
            timestamp = nowMs,
            date = dateStr,
            sourceEntityType = sourceEntityType,
            sourceEntityId = sourceEntityId,
            pillar = pillar,
            xpEarned = xpEarned,
            coinsEarned = coinsEarned,
            metadata = metadata
        )
    }

    fun timeBlockTaskToConnectedTimeBlock(task: TimeBlockTask, nowMs: Long = System.currentTimeMillis()): ConnectedTimeBlock {
        val startTime = task.scheduledTime.ifBlank { "09:00" }
        val dur = when {
            task.actualDurationMinutes > 0 -> task.actualDurationMinutes
            task.estimatedDurationMinutes > 0 -> task.estimatedDurationMinutes
            else -> 30
        }
        val endTime = task.plannedEndTime?.takeIf { it.isNotBlank() } ?: DateTimeUtils.calculateEndTime(startTime, dur)
        val outcome = if (task.completed) "completed" else "scheduled"
        return ConnectedTimeBlock(
            id = task.id,
            date = task.date,
            startTime = startTime,
            endTime = endTime,
            estimatedDurationMinutes = task.estimatedDurationMinutes,
            actualDurationMinutes = task.actualDurationMinutes,
            linkedEntityType = task.linkedEntityType?.takeIf { it.isNotBlank() } ?: "standalone",
            linkedEntityId = task.linkedEntityId?.takeIf { it.isNotBlank() },
            title = task.title,
            category = task.category.ifBlank { "deep-work" },
            tags = if (task.category.isNotBlank()) listOf(task.category) else emptyList(),
            priority = "medium",
            designation = if (task.isBuffer == true) "flexible" else "fixed",
            bufferMinutes = if (task.isBuffer == true) 15 else 0,
            outcome = outcome,
            checklist = emptyList(),
            reminderEnabled = task.reminderEnabled,
            hardAlarmEnabled = task.hardAlarmEnabled,
            notes = task.notes ?: "",
            createdAt = nowMs,
            updatedAt = nowMs
        )
    }

    fun connectedTimeBlockToTimeBlockTask(block: ConnectedTimeBlock): TimeBlockTask {
        return TimeBlockTask(
            id = block.id,
            title = block.title,
            category = block.category,
            estimatedDurationMinutes = block.estimatedDurationMinutes,
            actualDurationMinutes = block.actualDurationMinutes ?: block.estimatedDurationMinutes,
            scheduledTime = block.startTime,
            plannedEndTime = block.endTime,
            date = block.date,
            completed = block.outcome == "completed",
            completedAt = if (block.outcome == "completed") "${block.date}T${block.endTime.ifBlank { "10:00" }}:00Z" else null,
            inTimeline = block.startTime.isNotBlank(),
            reminderEnabled = block.reminderEnabled,
            hardAlarmEnabled = block.hardAlarmEnabled,
            notes = block.notes ?: "",
            actualNotes = block.outcomeReflection ?: "",
            outcome = block.outcome,
            linkedEntityType = block.linkedEntityType.takeIf { it.isNotBlank() && it != "standalone" },
            linkedEntityId = block.linkedEntityId?.takeIf { it.isNotBlank() },
            isBuffer = block.designation == "flexible" && (block.bufferMinutes ?: 0) > 0
        )
    }

    fun connectedTaskToTimeBlockTask(
        task: ConnectedTask,
        linkedBlock: ConnectedTimeBlock? = null,
        clock: Clock = Clock.systemDefaultZone()
    ): TimeBlockTask {
        val isScheduled = linkedBlock != null || (!task.isBacklog && !task.scheduledDate.isNullOrBlank())
        val scheduledTime = linkedBlock?.startTime ?: ""
        val date = linkedBlock?.date ?: task.scheduledDate ?: DateTimeUtils.todayStr(clock)
        val category = linkedBlock?.category
            ?: task.tags.firstOrNull()
            ?: when (task.pillar) {
                "body" -> "fitness"
                "build" -> "creative"
                else -> "deep-work"
            }
        val completed = task.status == "done" || linkedBlock?.outcome == "completed"
        return TimeBlockTask(
            id = task.id,
            title = task.title,
            category = category,
            estimatedDurationMinutes = task.estimatedDurationMinutes,
            actualDurationMinutes = task.actualDurationMinutes ?: linkedBlock?.actualDurationMinutes ?: task.estimatedDurationMinutes,
            scheduledTime = scheduledTime,
            plannedEndTime = linkedBlock?.endTime,
            date = date,
            completed = completed,
            inTimeline = isScheduled && scheduledTime.isNotBlank(),
            reminderEnabled = linkedBlock?.reminderEnabled,
            hardAlarmEnabled = linkedBlock?.hardAlarmEnabled,
            notes = task.notes ?: task.description ?: "",
            isBuffer = linkedBlock?.designation == "flexible" && (linkedBlock.bufferMinutes ?: 0) > 0
        )
    }

    fun timeBlockTaskToConnectedTask(tbTask: TimeBlockTask, nowMs: Long = System.currentTimeMillis()): ConnectedTask {
        val (pillar, domainId) = when (tbTask.category) {
            "fitness" -> "body" to "domain_fitness_movement"
            "recovery" -> "body" to "domain_sleep_recovery"
            "social" -> "learn" to "domain_social_confidence"
            "deep-work" -> "learn" to "domain_knowledge_learning"
            else -> "build" to "domain_lifestyle_environment"
        }
        return ConnectedTask(
            id = tbTask.id,
            title = tbTask.title.ifBlank { "Untitled Task" },
            description = tbTask.notes ?: "",
            domainId = domainId,
            goalId = null,
            skillId = null,
            pillar = pillar,
            priority = "medium",
            status = if (tbTask.completed) "done" else "todo",
            checklist = emptyList(),
            estimatedDurationMinutes = if (tbTask.estimatedDurationMinutes > 0) tbTask.estimatedDurationMinutes else 30,
            actualDurationMinutes = tbTask.actualDurationMinutes,
            scheduledDate = tbTask.date,
            timeBlockId = if (tbTask.inTimeline) tbTask.id else null,
            tags = if (tbTask.category.isNotBlank()) listOf(tbTask.category) else emptyList(),
            notes = tbTask.notes ?: "",
            isBacklog = !tbTask.inTimeline,
            createdAt = nowMs,
            updatedAt = nowMs,
            completedAt = if (tbTask.completed) nowMs else null
        )
    }

    fun getDomainGroupCategory(key: String): String {
        return when (key) {
            "appearance_grooming", "fitness_movement", "posture_body_language", "nutrition_hydration", "sleep_recovery" -> "vitality"
            "knowledge_learning", "career_earning", "financial_capability", "values_life_direction" -> "capability"
            else -> "interpersonal"
        }
    }

    fun createTransformationCycle(
        domainIds: List<String>,
        priorityGoalIds: List<String> = emptyList(),
        durationDays: Int = 30,
        isCustom: Boolean = false,
        startDate: String = DateTimeUtils.todayStr(),
        reflectionNotes: String = "",
        nowMs: Long = System.currentTimeMillis()
    ): TransformationCycle {
        val endDate = DateTimeUtils.addDays(startDate, durationDays)
        return TransformationCycle(
            id = "tc_${nowMs}",
            domainIds = domainIds,
            priorityGoalIds = priorityGoalIds,
            cycleDuration = if (isCustom) JsonPrimitive("custom") else JsonPrimitive(durationDays),
            customDays = if (isCustom) durationDays else null,
            startDate = startDate,
            endDate = endDate,
            status = "active",
            weeklyActionIds = emptyList(),
            reflectionNotes = reflectionNotes,
            createdAt = nowMs,
            updatedAt = nowMs
        )
    }

    fun createDomainActionTimeBlock(
        domain: TransformationDomain,
        actionTitle: String,
        durationMinutes: Int,
        dateStr: String = DateTimeUtils.todayStr(),
        startTime: String = "10:00",
        notes: String? = null,
        nowMs: Long = System.currentTimeMillis()
    ): ConnectedTimeBlock {
        val id = "tb_${nowMs}_${abs(actionTitle.hashCode()) % 10000}"
        val endTime = DateTimeUtils.calculateEndTime(startTime, durationMinutes)
        val category = when (domain.key) {
            "appearance_grooming", "nutrition_hydration" -> "personal"
            "fitness_movement", "posture_body_language" -> "fitness"
            "sleep_recovery", "emotional_wellbeing", "values_life_direction" -> "recovery"
            "communication" -> "creative"
            "social_confidence" -> "social"
            "financial_capability", "lifestyle_environment" -> "admin"
            else -> "deep-work"
        }
        return ConnectedTimeBlock(
            id = id,
            date = dateStr,
            startTime = startTime,
            endTime = endTime,
            estimatedDurationMinutes = durationMinutes,
            actualDurationMinutes = durationMinutes,
            durationMinutes = durationMinutes,
            linkedEntityType = "domain",
            linkedEntityId = domain.id,
            linkedDomainId = domain.id,
            domainId = domain.id,
            title = actionTitle.trim().ifBlank { domain.name },
            category = category,
            tags = listOf(domain.key, category),
            priority = "medium",
            designation = "flexible",
            outcome = "scheduled",
            checklist = emptyList(),
            notes = notes ?: "Transformation Action for ${domain.name}",
            createdAt = nowMs,
            updatedAt = nowMs
        )
    }

    // === QuickAddHelpers (quickAddHelpers.ts) ===

    fun validateTaskPayload(params: QuickAddTaskParams): PayloadValidation {
        if (params.title.isBlank()) return PayloadValidation(false, "Task title is required.")
        if (params.estimatedDurationMinutes != null && params.estimatedDurationMinutes < 5) {
            return PayloadValidation(false, "Estimated duration must be at least 5 minutes.")
        }
        if (params.scheduleTimeBlock && params.startTime.isNullOrBlank()) {
            return PayloadValidation(false, "Start time is required when scheduling directly as a time block.")
        }
        return PayloadValidation(true)
    }

    fun validateGoalPayload(params: QuickAddGoalParams): PayloadValidation {
        if (params.title.isBlank()) return PayloadValidation(false, "Goal title is required.")
        return PayloadValidation(true)
    }

    fun validateTimeBlockPayload(params: QuickAddTimeBlockParams): PayloadValidation {
        if (params.title.isBlank()) return PayloadValidation(false, "Time block title is required.")
        if (params.date.isBlank()) return PayloadValidation(false, "Date is required for time block.")
        if (!Regex("""^\d{1,2}:\d{2}$""").matches(params.startTime)) {
            return PayloadValidation(false, "Valid start time (HH:MM) is required.")
        }
        if (params.durationMinutes < 5) return PayloadValidation(false, "Duration must be at least 5 minutes.")
        return PayloadValidation(true)
    }

    fun createQuickAddTask(
        params: QuickAddTaskParams,
        nowMs: Long = System.currentTimeMillis(),
        clock: Clock = Clock.systemDefaultZone()
    ): Pair<ConnectedTask, ConnectedTimeBlock?> {
        val taskId = "task_${nowMs}_${abs(params.title.hashCode()) % 10000}"
        val duration = params.estimatedDurationMinutes ?: 30
        val date = params.scheduledDate ?: DateTimeUtils.todayStr(clock)
        var blockId: String? = null
        var timeBlock: ConnectedTimeBlock? = null

        if (params.scheduleTimeBlock && !params.startTime.isNullOrBlank()) {
            blockId = "block_${nowMs}_${abs(params.title.hashCode()) % 10000}"
            val endTime = DateTimeUtils.calculateEndTime(params.startTime, duration)
            timeBlock = ConnectedTimeBlock(
                id = blockId,
                date = date,
                startTime = params.startTime,
                endTime = endTime,
                estimatedDurationMinutes = duration,
                actualDurationMinutes = duration,
                linkedEntityType = "task",
                linkedEntityId = taskId,
                title = params.title.trim(),
                category = params.tags.firstOrNull() ?: "deep-work",
                tags = params.tags.ifEmpty { listOf("task") },
                priority = params.priority,
                designation = "flexible",
                outcome = "scheduled",
                notes = params.notes,
                createdAt = nowMs,
                updatedAt = nowMs
            )
        }

        val combinedTags = buildList {
            addAll(params.tags)
            if (!params.energyLevel.isNullOrBlank()) add("energy:${params.energyLevel}")
        }
        val task = ConnectedTask(
            id = taskId,
            title = params.title.trim(),
            description = params.description?.trim(),
            goalId = params.goalId,
            skillId = params.skillId,
            domainId = params.domainId,
            pillar = params.pillar,
            priority = params.priority,
            status = "todo",
            estimatedDurationMinutes = duration,
            actualDurationMinutes = duration,
            scheduledDate = date,
            timeBlockId = blockId,
            tags = combinedTags,
            notes = params.notes?.trim(),
            isBacklog = params.isBacklog ?: !params.scheduleTimeBlock,
            createdAt = nowMs,
            updatedAt = nowMs
        )
        return task to timeBlock
    }

    fun createQuickAddGoal(params: QuickAddGoalParams, nowMs: Long = System.currentTimeMillis()): ConnectedGoal {
        val goalId = "goal_${nowMs}_${abs(params.title.hashCode()) % 10000}"
        val milestones = params.initialMilestones
            .filter { it.isNotBlank() }
            .mapIndexed { idx, m ->
                GoalMilestone(id = "ms_${goalId}_${idx + 1}", title = m.trim(), isCompleted = false)
            }
        return ConnectedGoal(
            id = goalId,
            domainId = params.domainId,
            title = params.title.trim(),
            description = params.description.trim(),
            priority = params.priority,
            status = "active",
            milestones = milestones,
            targetDate = params.targetDate,
            progressPercent = 0,
            tags = params.tags,
            notes = params.notes?.trim(),
            createdAt = nowMs,
            updatedAt = nowMs
        )
    }

    // === RecordInterconnectionHelpers (recordInterconnectionHelpers.ts) ===

    fun parseDurationLabelToMinutes(label: String?, fallback: Int = 30): Int {
        if (label.isNullOrBlank()) return fallback
        val cleaned = label.lowercase().trim()
        val hrMatch = Regex("""(\d+)\s*(?:h|hr|hour|hours)""").find(cleaned)
        val minMatch = Regex("""(\d+)\s*(?:m|min|minute|minutes)""").find(cleaned)
        var total = 0
        if (hrMatch != null) total += (hrMatch.groupValues[1].toIntOrNull() ?: 0) * 60
        if (minMatch != null) total += (minMatch.groupValues[1].toIntOrNull() ?: 0)
        if (total > 0) return total
        val pure = cleaned.toIntOrNull()
        return if (pure != null && pure > 0) pure else fallback
    }

    fun createSchedulePrefillFromSkill(
        node: NodeItem,
        targetDate: String? = null,
        targetStartTime: String? = null
    ): InterconnectedSchedulePrefill {
        val isHabit = node.nature == "habit" || node.k == "check"
        val prefix = if (isHabit) "Habit:" else "Skill:"
        val duration = when (node.importance) {
            "critical" -> 45
            "high" -> 30
            "medium" -> 25
            "low" -> 15
            else -> 25
        }
        val category = when {
            node.p == "vitality" || node.p == "body" -> "fitness"
            node.p == "mindfulness" -> "mindfulness"
            isHabit -> "habits"
            else -> "deep-work"
        }
        val notesParts = buildList {
            if (!node.ifThenAnchor.isNullOrBlank()) add("Anchor: ${node.ifThenAnchor}")
            if (!node.routineTime.isNullOrBlank()) add("Preferred Routine: ${node.routineTime}")
            if (!node.note.isNullOrBlank()) add("Note: ${node.note}")
        }
        return InterconnectedSchedulePrefill(
            title = "$prefix ${node.n}",
            category = category,
            duration = duration,
            date = targetDate ?: DateTimeUtils.todayStr(),
            startTime = targetStartTime ?: "09:00",
            notes = notesParts.joinToString(" | ").ifBlank { "Practicing ${node.n}" },
            sourceType = if (isHabit) "habit" else "skill",
            sourceId = node.id,
            linkedSkillId = node.id
        )
    }

    // === CrossScreenSyncEngine (crossScreenSyncEngine.ts) ===

    fun getTodayFocusSummary(
        state: AppState,
        todayDate: String = DateTimeUtils.todayStr(),
        currentMinutes: Int = LocalTime.now().let { it.hour * 60 + it.minute }
    ): TodayFocusSummary {
        val todayBlocks = state.connectedTimeBlocks.orEmpty()
            .filter { it.date == todayDate }
            .sortedBy { DateTimeUtils.parseTimeMinutes(it.startTime) }

        fun isFinished(b: ConnectedTimeBlock) = b.isCompleted == true || b.outcome == "completed"
        val totalBlocks = todayBlocks.size
        val completedBlocks = todayBlocks.count(::isFinished)
        val completionPercent = if (totalBlocks > 0) ((completedBlocks.toDouble() / totalBlocks) * 100.0).roundToInt() else 0

        val activeBlock = todayBlocks.firstOrNull { b ->
            !isFinished(b) && currentMinutes >= DateTimeUtils.parseTimeMinutes(b.startTime) &&
                currentMinutes < DateTimeUtils.parseTimeMinutes(b.endTime)
        }
        val nextUpcomingBlock = todayBlocks.firstOrNull { b ->
            !isFinished(b) && DateTimeUtils.parseTimeMinutes(b.startTime) > currentMinutes
        }

        val activeHabits = state.nodes.filter { it.p != "0" && it.isArchived != true }
        val completedHabits = activeHabits.filter { h ->
            state.ev.any { it.n == h.id && it.d == todayDate && it.c > 0 }
        }
        val totalHabits = activeHabits.size
        val completedCount = completedHabits.size
        val habitsPercent = if (totalHabits > 0) ((completedCount.toDouble() / totalHabits) * 100.0).roundToInt() else 0

        return TodayFocusSummary(
            todayDate = todayDate,
            activeBlock = activeBlock,
            nextUpcomingBlock = nextUpcomingBlock,
            todayBlocks = todayBlocks,
            totalBlocks = totalBlocks,
            completedBlocks = completedBlocks,
            completionPercent = completionPercent,
            totalHabitsCount = totalHabits,
            completedHabitsCount = completedCount,
            habitsPercent = habitsPercent
        )
    }

    fun handleCrossEntityCompletion(
        state: AppState,
        entityType: String, // 'task' | 'habit' | 'goal' | 'step'
        entityId: String,
        todayDate: String = DateTimeUtils.todayStr(),
        nowMs: Long = System.currentTimeMillis()
    ): Triple<AppState, Int, Int> {
        var xpEarned = 15
        var coinsEarned = 3
        var pillar = "build"
        var nextBlocks = state.connectedTimeBlocks.orEmpty()
        var nextTimeBlocks = state.timeBlocks.orEmpty()
        var nextTasks = state.connectedTasks.orEmpty()
        var nextSteps = state.roadmapSteps
        var nextGoals = state.roadmapGoals

        when (entityType) {
            "task" -> {
                nextTasks = nextTasks.map { t ->
                    if (t.id == entityId || t.timeBlockId == entityId) {
                        t.copy(status = "done", completedAt = nowMs, updatedAt = nowMs)
                    } else t
                }
                nextBlocks = nextBlocks.map { b ->
                    if (b.id == entityId || b.linkedEntityId == entityId) {
                        b.copy(isCompleted = true, outcome = "completed", updatedAt = nowMs)
                    } else b
                }
                nextTimeBlocks = nextTimeBlocks.map { tb ->
                    if (tb.id == entityId || tb.linkedEntityId == entityId) {
                        tb.copy(completed = true, outcome = "completed")
                    } else tb
                }
                xpEarned = 20
                coinsEarned = 5
            }
            "step" -> {
                nextSteps = nextSteps.map { if (it.id == entityId) it.copy(isCompleted = true, updatedAt = nowMs) else it }
                xpEarned = 25
                coinsEarned = 5
                pillar = "learn"
            }
            "goal" -> {
                nextGoals = nextGoals.map { if (it.id == entityId) it.copy(status = "completed", updatedAt = nowMs) else it }
                xpEarned = 100
                coinsEarned = 25
            }
            "habit" -> {
                xpEarned = 10
                coinsEarned = 2
                pillar = "body"
            }
        }

        val pe = createProgressEvent(
            sourceEntityType = entityType,
            sourceEntityId = entityId,
            pillar = pillar,
            xpEarned = xpEarned,
            coinsEarned = coinsEarned,
            dateStr = todayDate,
            nowMs = nowMs
        )
        val nextState = state.copy(
            connectedTasks = nextTasks,
            connectedTimeBlocks = nextBlocks,
            timeBlocks = nextTimeBlocks,
            roadmapSteps = nextSteps,
            roadmapGoals = nextGoals,
            progressEvents = state.progressEvents.orEmpty() + pe,
            coins = state.coins + coinsEarned
        )
        return Triple(nextState, xpEarned, coinsEarned)
    }
}
