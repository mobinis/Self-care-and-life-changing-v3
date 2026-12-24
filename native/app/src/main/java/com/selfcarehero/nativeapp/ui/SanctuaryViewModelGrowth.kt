package com.selfcarehero.nativeapp.ui

import androidx.lifecycle.viewModelScope
import com.selfcarehero.nativeapp.domain.AlertItem
import com.selfcarehero.nativeapp.domain.AppState
import com.selfcarehero.nativeapp.domain.BookChapter
import com.selfcarehero.nativeapp.domain.BookResourceItem
import com.selfcarehero.nativeapp.domain.CompoundingMetric
import com.selfcarehero.nativeapp.domain.ConnectedTask
import com.selfcarehero.nativeapp.domain.DateTimeUtils
import com.selfcarehero.nativeapp.domain.EcosystemCascadeAndUndoEngine
import com.selfcarehero.nativeapp.domain.EntityRelationEngine
import com.selfcarehero.nativeapp.domain.ExerciseItem
import com.selfcarehero.nativeapp.domain.ExplorationItem
import com.selfcarehero.nativeapp.domain.LibraryResourceEngine
import com.selfcarehero.nativeapp.domain.MindMapEngine
import com.selfcarehero.nativeapp.domain.VideoPlaybackProgress
import com.selfcarehero.nativeapp.domain.MeasurableTarget
import com.selfcarehero.nativeapp.domain.QuickPlacement
import com.selfcarehero.nativeapp.domain.RelationshipContact
import com.selfcarehero.nativeapp.domain.CrossHubSynergyEngine
import com.selfcarehero.nativeapp.domain.GamificationAndRewardEngine
import com.selfcarehero.nativeapp.domain.RewardActionKind
import com.selfcarehero.nativeapp.domain.RewardGrantOutcome
import com.selfcarehero.nativeapp.domain.RoadmapGoal
import com.selfcarehero.nativeapp.domain.RoadmapStep
import com.selfcarehero.nativeapp.domain.RoadmapTag
import com.selfcarehero.nativeapp.domain.ScreenTimeAppUsage
import com.selfcarehero.nativeapp.domain.TimeBlockLifecycleEngine
import com.selfcarehero.nativeapp.domain.QuickCreateBlockInput
import com.selfcarehero.nativeapp.domain.TimeBlockingEngine
import com.selfcarehero.nativeapp.domain.TransformationCycle
import com.selfcarehero.nativeapp.domain.TransformationDomain
import com.selfcarehero.nativeapp.domain.VideoResourceItem
import com.selfcarehero.nativeapp.domain.WorkoutExerciseLog
import com.selfcarehero.nativeapp.domain.WorkoutRoutineExercise
import com.selfcarehero.nativeapp.domain.WorkoutRoutineTemplate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonPrimitive
import kotlin.math.max

// === GROWTH LAB (ROADMAP, MINDMAP, WORKOUTS, STUDIO, LAB, LIBRARY, EXPLORATION, COMPOUNDING, WELLBEING, IMPACT) ===
fun SanctuaryViewModel.saveRoadmapGoal(goal: RoadmapGoal) {
    updateState(rescheduleAlarms = true, toast = "Saved roadmap goal '${goal.title}'") { s ->
        val exists = s.roadmapGoals.any { it.id == goal.id }
        val next = if (exists) s.roadmapGoals.map { if (it.id == goal.id) goal else it } else listOf(goal) + s.roadmapGoals
        val remId = "rm_rg_${goal.id}"
        val nextRm = if (goal.reminderEnabled == true && !goal.sessionTime.isNullOrBlank()) {
            val newAlert = AlertItem(
                id = remId,
                n = "Roadmap: ${goal.title}",
                icon = "🗺️",
                type = "routine",
                active = true,
                tm = goal.sessionTime,
                deliveryMode = "normal"
            )
            if (s.rm.any { it.id == remId }) s.rm.map { if (it.id == remId) newAlert else it } else listOf(newAlert) + s.rm
        } else {
            s.rm.filterNot { it.id == remId }
        }
        s.copy(roadmapGoals = next, rm = nextRm)
    }
}

fun SanctuaryViewModel.saveRoadmapTag(tag: RoadmapTag) {
    updateState(toast = "Saved tag #${tag.name}") { s ->
        val exists = s.roadmapTags.any { it.id == tag.id }
        val next = if (exists) s.roadmapTags.map { if (it.id == tag.id) tag else it } else s.roadmapTags + tag
        s.copy(roadmapTags = next)
    }
}

fun SanctuaryViewModel.deleteRoadmapTag(tagId: String) {
    updateState(toast = "Removed tag") { s ->
        s.copy(
            roadmapTags = s.roadmapTags.filterNot { it.id == tagId },
            roadmapGoals = s.roadmapGoals.map { g -> g.copy(tagIds = g.tagIds.filterNot { it == tagId }) },
            roadmapSteps = s.roadmapSteps.map { st -> st.copy(tagIds = st.tagIds.filterNot { it == tagId }) },
            measurableTargets = s.measurableTargets.map { t -> t.copy(tagIds = t.tagIds.filterNot { it == tagId }) }
        )
    }
}

fun SanctuaryViewModel.addRoadmapStep(
    goalId: String,
    title: String,
    plannedDate: String?,
    parentId: String? = null,
    description: String? = null,
    sessionTime: String? = null,
    durationMinutes: Int? = null,
    tagIds: List<String> = emptyList()
) {
    val now = System.currentTimeMillis()
    updateState(toast = if (parentId != null) "Added sub-step" else "Added roadmap step") { s ->
        val step = RoadmapStep(
            id = DateTimeUtils.nextUniqueId("rstep", now),
            parentId = parentId,
            goalId = goalId,
            title = title.trim(),
            description = description?.trim()?.takeIf { it.isNotBlank() },
            plannedDate = plannedDate?.takeIf { it.isNotBlank() },
            sessionTime = sessionTime?.takeIf { it.isNotBlank() },
            durationMinutes = durationMinutes,
            tagIds = tagIds,
            order = s.roadmapSteps.count { it.goalId == goalId },
            createdAt = now,
            updatedAt = now
        )
        s.copy(roadmapSteps = s.roadmapSteps + step)
    }
}

fun SanctuaryViewModel.saveRoadmapStep(step: RoadmapStep) {
    val now = System.currentTimeMillis()
    updateState(toast = "Saved step '${step.title}'") { s ->
        val exists = s.roadmapSteps.any { it.id == step.id }
        val next = if (exists) {
            s.roadmapSteps.map { if (it.id == step.id) step.copy(updatedAt = now) else it }
        } else {
            s.roadmapSteps + step.copy(createdAt = now, updatedAt = now)
        }
        s.copy(roadmapSteps = next)
    }
}

fun SanctuaryViewModel.toggleRoadmapStep(stepId: String) {
    val today = DateTimeUtils.todayStr()
    val now = System.currentTimeMillis()
    updateStateWithRipple(nowMs = now) { s ->
        val step = s.roadmapSteps.firstOrNull { it.id == stepId } ?: return@updateStateWithRipple null
        val cascade = CrossHubSynergyEngine.applyRoadmapStepToggleCascade(s, stepId, today, now)
        EcosystemCascadeAndUndoEngine.wrapExistingCascadeWithRipple(
            state = s,
            sourceHub = "roadmap",
            actionTitle = "Roadmap: ${step.title}",
            summary = cascade.summaryToast,
            affectedHubs = listOf("roadmap", "targets", "progression") + if (cascade.triggeredLinks.any { it.contains("Block", true) }) listOf("time_blocking") else emptyList(),
            xpDelta = cascade.xpDelta,
            coinsDelta = cascade.coinsDelta,
            nowMs = now,
            todayStr = today
        ) { cascade.nextState }
    }
}

fun SanctuaryViewModel.appendRoadmapGoalTimestampNote(goalId: String, noteAddition: String) {
    val now = System.currentTimeMillis()
    updateState(toast = "Timestamped note saved") { s ->
        s.copy(
            roadmapGoals = s.roadmapGoals.map { g ->
                if (g.id == goalId) {
                    g.copy(notes = CrossHubSynergyEngine.appendTimestampedNote(g.notes, noteAddition, now), updatedAt = now)
                } else g
            }
        )
    }
}

fun SanctuaryViewModel.appendRoadmapStepTimestampNote(stepId: String, noteAddition: String) {
    val now = System.currentTimeMillis()
    updateState(toast = "Timestamped step note saved") { s ->
        s.copy(
            roadmapSteps = s.roadmapSteps.map { st ->
                if (st.id == stepId) {
                    st.copy(notes = CrossHubSynergyEngine.appendTimestampedNote(st.notes, noteAddition, now), updatedAt = now)
                } else st
            }
        )
    }
}

fun SanctuaryViewModel.applyRoadmapTemplate(
    templateKey: String,
    customTitle: String? = null,
    customDescription: String? = null,
    customSteps: List<String>? = null
) {
    val today = DateTimeUtils.todayStr()
    val now = System.currentTimeMillis()
    val (goal, steps) = CrossHubSynergyEngine.buildRoadmapTemplate(
        templateKey = templateKey,
        nowMs = now,
        todayStr = today,
        customTitle = customTitle,
        customDescription = customDescription,
        customStepTitles = customSteps
    )
    updateState(toast = "Added template '${goal.title}'") { s ->
        s.copy(
            roadmapGoals = listOf(goal) + s.roadmapGoals,
            roadmapSteps = s.roadmapSteps + steps
        )
    }
}

fun SanctuaryViewModel.sendRoadmapStepToTodayAgenda(stepId: String) {
    val today = DateTimeUtils.todayStr()
    val now = System.currentTimeMillis()
    viewModelScope.launch(Dispatchers.IO) {
        var alreadyOnAgenda = false
        var stepTitle = ""
        val committed = updateStateLocked(rescheduleAlarms = false) { s ->
            val step = s.roadmapSteps.firstOrNull { it.id == stepId } ?: return@updateStateLocked s
            stepTitle = step.title
            val existing = s.connectedTasks.orEmpty().any { it.title.equals(step.title, true) && it.scheduledDate == today }
            if (existing) {
                alreadyOnAgenda = true
                s
            } else {
                alreadyOnAgenda = false
                val task = ConnectedTask(
                    id = DateTimeUtils.nextUniqueId("ct_rm", now),
                    title = step.title,
                    description = step.description,
                    goalId = step.goalId,
                    pillar = "learn",
                    priority = "high",
                    status = "todo",
                    estimatedDurationMinutes = step.durationMinutes ?: 30,
                    scheduledDate = today,
                    isBacklog = false,
                    createdAt = now,
                    updatedAt = now
                )
                s.copy(connectedTasks = listOf(task) + s.connectedTasks.orEmpty())
            }
        }
        if (alreadyOnAgenda) {
            showToast("📌 '$stepTitle' is already on Today Agenda")
        } else if (committed != null && committed.first != committed.second) {
            showToast("📌 Sent '$stepTitle' to Today Agenda")
        }
    }
}

fun SanctuaryViewModel.scheduleEntityTimeBlockAndReminder(
    title: String,
    category: String,
    dateStr: String,
    startTime: String,
    durationMinutes: Int,
    linkedEntityType: String,
    linkedEntityId: String?,
    createReminder: Boolean
) {
    val today = DateTimeUtils.todayStr()
    val nowMs = System.currentTimeMillis()
    val cleanDate = dateStr.ifBlank { today }
    val cleanTime = startTime.ifBlank { "09:00" }
    val dur = durationMinutes.coerceIn(10, 360)
    updateState(rescheduleAlarms = createReminder, toast = "📅 Scheduled '$title' at $cleanTime ($cleanDate)") { s ->
        val tbState = TimeBlockingEngine.syncTimeBlockingFromAppState(s)
        val createdRes = TimeBlockLifecycleEngine.createTimeBlockTask(
            existingTasks = tbState.tasks,
            input = QuickCreateBlockInput(
                title = title.trim(),
                date = cleanDate,
                durationMinutes = dur,
                placement = QuickPlacement.SPECIFIC_TIME,
                startTime = cleanTime,
                category = category,
                linkedEntityType = linkedEntityType,
                linkedEntityId = linkedEntityId
            ),
            todayStr = today,
            nowMinutes = DateTimeUtils.parseTimeMinutes(DateTimeUtils.nowTimeStr()),
            nowMs = nowMs
        )
        val synced = TimeBlockingEngine.syncTimeBlockingToAppState(tbState.copy(tasks = createdRes.tasks), s, nowMs)
        val nextRm = if (createReminder) {
            val alert = AlertItem(
                id = DateTimeUtils.nextUniqueId("rm_sched", nowMs),
                n = title.trim(),
                icon = "📅",
                type = "routine",
                active = true,
                tm = cleanTime,
                deliveryMode = "normal"
            )
            listOf(alert) + synced.rm
        } else synced.rm
        synced.copy(rm = nextRm)
    }
}

fun SanctuaryViewModel.updateRoadmapGoalStatus(goalId: String, status: String) {
    val now = System.currentTimeMillis()
    updateState(toast = "Roadmap goal marked $status") { s ->
        s.copy(roadmapGoals = s.roadmapGoals.map {
            if (it.id == goalId) it.copy(status = status, updatedAt = now) else it
        })
    }
}

fun SanctuaryViewModel.deleteRoadmapGoal(goalId: String) {
    val now = System.currentTimeMillis()
    updateState(rescheduleAlarms = true, toast = "Removed roadmap goal") { s ->
        EntityRelationEngine.deleteRoadmapGoalAndCascade(s, goalId, now)
    }
}

fun SanctuaryViewModel.deleteConnectedGoal(goalId: String) {
    val now = System.currentTimeMillis()
    updateState(toast = "Removed goal and detached links") { s ->
        EntityRelationEngine.deleteConnectedGoalAndCascade(s, goalId, now)
    }
}

fun SanctuaryViewModel.deleteRoadmapStep(stepId: String) {
    updateState { s ->
        s.copy(roadmapSteps = s.roadmapSteps.filterNot { it.id == stepId || it.parentId == stepId })
    }
}

fun SanctuaryViewModel.saveWorkoutSession(
    routineName: String,
    durationMinutes: Int,
    exercises: List<WorkoutExerciseLog>,
    notes: String?,
    overallRpe: Double? = null,
    routineId: String? = null
) {
    val today = DateTimeUtils.todayStr()
    val now = System.currentTimeMillis()
    updateStateWithRipple(nowMs = now) { s ->
        val cascade = CrossHubSynergyEngine.applyWorkoutCompletedCascade(
            state = s,
            routineName = routineName,
            routineId = routineId,
            durationMinutes = durationMinutes,
            exercises = exercises,
            notes = notes,
            overallRpe = overallRpe,
            todayStr = today,
            nowMs = now
        )
        val session = cascade.nextState.workoutSessions.firstOrNull()
        EcosystemCascadeAndUndoEngine.wrapExistingCascadeWithRipple(
            state = s,
            sourceHub = "workout",
            actionTitle = "Workout: ${session?.routineName ?: routineName.ifBlank { "Strength Session" }}",
            summary = cascade.summaryToast,
            affectedHubs = listOf("workout", "targets", "compounding", "progression"),
            xpDelta = cascade.xpDelta,
            coinsDelta = cascade.coinsDelta,
            nowMs = now,
            todayStr = today
        ) { cascade.nextState }
    }
}

fun SanctuaryViewModel.addCustomExercise(
    name: String,
    pattern: String,
    primaryMuscle: String,
    equipment: String,
    sets: Int,
    reps: Int,
    formCues: List<String> = emptyList(),
    defaultWeightKg: Double? = null
) {
    updateState(toast = "Added exercise '$name'") { s ->
        val item = ExerciseItem(
            id = DateTimeUtils.nextUniqueId("ex", System.currentTimeMillis()),
            name = name.trim(),
            pattern = pattern,
            primaryMuscle = primaryMuscle,
            equipment = equipment,
            formCues = formCues,
            defaultSets = sets.coerceAtLeast(1),
            defaultReps = reps.coerceAtLeast(1),
            defaultWeightKg = defaultWeightKg,
            isCustom = true
        )
        s.copy(exerciseLibrary = listOf(item) + s.exerciseLibrary)
    }
}

fun SanctuaryViewModel.updateExerciseItem(exercise: ExerciseItem) {
    updateState(toast = "Updated exercise '${exercise.name}'") { s ->
        s.copy(exerciseLibrary = s.exerciseLibrary.map { if (it.id == exercise.id) exercise else it })
    }
}

fun SanctuaryViewModel.addWorkoutTemplate(
    name: String,
    description: String,
    estimatedMinutes: Int,
    exercises: List<WorkoutRoutineExercise>,
    linkedTargetId: String? = null,
    linkedSkillId: String? = null,
    warmupNotes: String? = null,
    cooldownNotes: String? = null
) {
    val now = System.currentTimeMillis()
    updateState(toast = "Saved routine '$name'") { s ->
        val tpl = WorkoutRoutineTemplate(
            id = DateTimeUtils.nextUniqueId("wt", now),
            name = name.trim(),
            description = description.trim(),
            estimatedMinutes = estimatedMinutes.coerceIn(5, 180),
            exercises = exercises,
            linkedTargetId = linkedTargetId,
            linkedSkillId = linkedSkillId,
            warmupNotes = warmupNotes?.takeIf { it.isNotBlank() },
            cooldownNotes = cooldownNotes?.takeIf { it.isNotBlank() },
            isCustom = true,
            createdAt = now
        )
        s.copy(workoutTemplates = listOf(tpl) + s.workoutTemplates)
    }
}

fun SanctuaryViewModel.updateWorkoutTemplate(template: WorkoutRoutineTemplate) {
    updateState(toast = "Updated routine '${template.name}'") { s ->
        val exists = s.workoutTemplates.any { it.id == template.id }
        val next = if (exists) s.workoutTemplates.map { if (it.id == template.id) template else it } else listOf(template) + s.workoutTemplates
        s.copy(workoutTemplates = next)
    }
}

fun SanctuaryViewModel.deleteWorkoutTemplate(templateId: String) {
    updateState(toast = "Deleted routine template") { s ->
        s.copy(workoutTemplates = s.workoutTemplates.filterNot { it.id == templateId })
    }
}

fun SanctuaryViewModel.updateTransformationDomain(domain: TransformationDomain) {
    updateState(toast = "Updated domain '${domain.name}'") { s ->
        val curr = s.connectedDomains.orEmpty()
        val existing = curr.firstOrNull { it.id == domain.id }
        val newStatus = domain.baseline.status.trim().lowercase()
        val isNowMeasured = newStatus == "measured" || newStatus == "reassessed"
        val updatedDomain = if (isNowMeasured) {
            val prevStatus = existing?.baseline?.status?.trim()?.lowercase().orEmpty()
            val wasMeasured = prevStatus == "measured" || prevStatus == "reassessed"
            val nextCount = if (wasMeasured) {
                maxOf(existing?.baseline?.assessmentCount ?: 1, 1) + 1
            } else {
                maxOf(existing?.baseline?.assessmentCount ?: 0, 1)
            }
            val prevScore = if (wasMeasured) {
                existing?.baseline?.currentScore
            } else {
                existing?.baseline?.previousScore
            }
            val prevDate = if (wasMeasured) {
                existing?.baseline?.lastAssessedDate ?: existing?.baseline?.previousAssessedDate
            } else {
                existing?.baseline?.previousAssessedDate
            }
            domain.copy(
                baseline = domain.baseline.copy(
                    status = "measured",
                    assessmentCount = nextCount,
                    previousScore = prevScore,
                    previousAssessedDate = prevDate
                )
            )
        } else {
            domain
        }
        val next = if (existing != null) curr.map { if (it.id == domain.id) updatedDomain else it } else curr + updatedDomain
        s.copy(connectedDomains = next)
    }
}

fun SanctuaryViewModel.startTransformationCycle(domainIds: List<String>, days: Int) {
    val today = DateTimeUtils.todayStr()
    val end = DateTimeUtils.addDays(today, days.coerceAtLeast(1))
    val now = System.currentTimeMillis()
    updateState(toast = "Started ${days}-day Transformation Cycle!") { s ->
        val cycle = TransformationCycle(
            id = DateTimeUtils.nextUniqueId("cyc", now),
            domainIds = domainIds,
            cycleDuration = JsonPrimitive(days),
            customDays = days,
            startDate = today,
            endDate = end,
            status = "active",
            createdAt = now,
            updatedAt = now
        )
        s.copy(transformationCycles = listOf(cycle) + s.transformationCycles.orEmpty())
    }
}

fun SanctuaryViewModel.completeTransformationCycle(cycleId: String, notes: String?) {
    val now = System.currentTimeMillis()
    val today = DateTimeUtils.todayStr()
    var toastText: String? = null
    updateState(onCommitted = { _, _ -> toastText?.let { showToast(it) } }) { s ->
        val updated = s.copy(
            transformationCycles = s.transformationCycles.orEmpty().map { c ->
                if (c.id == cycleId) c.copy(status = "completed", reflectionNotes = notes?.takeIf { it.isNotBlank() }, updatedAt = now) else c
            }
        )
        val reward = GamificationAndRewardEngine.evaluateAndApplyReward(
            state = updated,
            kind = RewardActionKind.TRANSFORMATION_CYCLE,
            rawXp = 50,
            rawCoins = 10,
            eventNodeId = "cycle_$cycleId",
            idempotencyKey = "cycle_$cycleId",
            todayStr = today,
            nowMs = now
        )
        toastText = "✨ Transformation cycle completed ${GamificationAndRewardEngine.formatRewardSuffix(reward)}"
        reward.nextState
    }
}

fun SanctuaryViewModel.generateTransformationCycleBundle(cycleId: String) {
    val today = DateTimeUtils.todayStr()
    val now = System.currentTimeMillis()
    var toastText: String? = null
    updateState(
        rescheduleAlarms = true,
        onCommitted = { _, _ -> toastText?.let { showToast(it) } }
    ) { s ->
        val cycle = s.transformationCycles.orEmpty().firstOrNull { it.id == cycleId } ?: return@updateState s
        val focusDom = s.connectedDomains.orEmpty().firstOrNull { it.id in cycle.domainIds || it.key in cycle.domainIds }
        val domName = focusDom?.name ?: "Core Focus"
        val targetDays = (cycle.customDays ?: 30).coerceIn(7, 90)

        val newTarget = MeasurableTarget(
            id = DateTimeUtils.nextUniqueId("tgt_cyc", now),
            title = "$domName: Cycle Anchor",
            description = focusDom?.desiredOutcome?.ifBlank { "Build daily momentum for $domName." }
                ?: "Consistent sessions across this ${targetDays}-day cycle.",
            category = focusDom?.key ?: "general",
            icon = focusDom?.icon ?: "🎯",
            status = "active",
            unit = "sessions",
            targetValue = targetDays.toDouble(),
            startDate = today,
            targetDate = cycle.endDate,
            createdAt = now,
            updatedAt = now
        )

        val tbState = TimeBlockingEngine.syncTimeBlockingFromAppState(s)
        val (slotTime, bandLabel) = TimeBlockingEngine.autoSlotBestSkyWindow(
            tasks = tbState.tasks,
            dateStr = today,
            durationMinutes = 30,
            category = "deep-work",
            config = s.circadianConfig ?: com.selfcarehero.nativeapp.domain.CircadianConfig()
        )
        val newBlock = com.selfcarehero.nativeapp.domain.TimeBlockTask(
            id = DateTimeUtils.nextUniqueId("tb_cyc", now),
            title = "Cycle Focus: $domName",
            category = "deep-work",
            estimatedDurationMinutes = 30,
            actualDurationMinutes = 30,
            scheduledTime = slotTime,
            plannedEndTime = DateTimeUtils.calculateEndTime(slotTime, 30),
            date = today,
            inTimeline = true,
            notes = focusDom?.baseline?.ifThenCue?.takeIf { it.isNotBlank() } ?: "30m daily cycle sprint"
        )
        toastText = "Created Target + slotted $domName at $slotTime ($bandLabel)"
        val synced = TimeBlockingEngine.syncTimeBlockingToAppState(tbState.copy(tasks = tbState.tasks + newBlock), s, now)
        synced.copy(measurableTargets = listOf(newTarget) + synced.measurableTargets)
    }
}

fun SanctuaryViewModel.addMeasurableTarget(title: String, category: String, unit: String, targetValue: Double) {
    if (title.trim().isEmpty()) {
        showToast("Enter a target title first")
        return
    }
    val safeTarget = if (targetValue.isFinite()) targetValue.coerceAtLeast(1.0) else 1.0
    val today = DateTimeUtils.todayStr()
    val now = System.currentTimeMillis()
    val target = MeasurableTarget(
        id = DateTimeUtils.nextUniqueId("tgt", now),
        title = title.trim(),
        category = category,
        unit = unit.trim(),
        targetValue = safeTarget,
        startDate = today,
        createdAt = now,
        updatedAt = now
    )
    saveMeasurableTarget(target)
}

fun SanctuaryViewModel.saveMeasurableTarget(target: MeasurableTarget) {
    val now = System.currentTimeMillis()
    updateState(
        rescheduleAlarms = true,
        toast = "Saved target '${target.title}'"
    ) { s ->
        val exists = s.measurableTargets.any { it.id == target.id }
        val clean = target.copy(updatedAt = now)
        val nextTargets = if (exists) s.measurableTargets.map { if (it.id == target.id) clean else it } else listOf(clean) + s.measurableTargets
        val remId = "rm_tgt_${clean.id}"
        val nextRm = if (clean.reminderEnabled == true && !clean.reminderTime.isNullOrBlank()) {
            val alert = AlertItem(
                id = remId,
                n = "Target: ${clean.title}",
                icon = clean.icon,
                type = "routine",
                active = true,
                tm = clean.reminderTime,
                deliveryMode = "normal"
            )
            if (s.rm.any { it.id == remId }) s.rm.map { if (it.id == remId) alert else it } else listOf(alert) + s.rm
        } else {
            s.rm.filterNot { it.id == remId }
        }
        s.copy(measurableTargets = nextTargets, rm = nextRm)
    }
}

fun SanctuaryViewModel.toggleMeasurableTargetStatus(targetId: String, status: String) {
    val now = System.currentTimeMillis()
    updateState(toast = "Target marked $status") { s ->
        s.copy(measurableTargets = s.measurableTargets.map {
            if (it.id == targetId) it.copy(status = status, updatedAt = now) else it
        })
    }
}

fun SanctuaryViewModel.toggleTargetMilestone(targetId: String, milestoneId: String) {
    val now = System.currentTimeMillis()
    updateState { s ->
        s.copy(
            measurableTargets = s.measurableTargets.map { t ->
                if (t.id == targetId) {
                    val nextMs = t.milestones.map { ms ->
                        if (ms.id == milestoneId) {
                            val nextDone = !ms.isCompleted
                            ms.copy(isCompleted = nextDone, completedAt = if (nextDone) now else null)
                        } else ms
                    }
                    t.copy(milestones = nextMs, updatedAt = now)
                } else t
            }
        )
    }
}

fun SanctuaryViewModel.deleteMeasurableTarget(targetId: String) {
    updateState(rescheduleAlarms = true, toast = "Removed target") { s ->
        s.copy(
            measurableTargets = s.measurableTargets.filterNot { it.id == targetId },
            rm = s.rm.filterNot { it.id == "rm_tgt_$targetId" }
        )
    }
}

fun SanctuaryViewModel.applyTargetPreset(presetKey: String) {
    val today = DateTimeUtils.todayStr()
    val now = System.currentTimeMillis()
    val target = CrossHubSynergyEngine.buildTargetPreset(presetKey, today, now)
    saveMeasurableTarget(target)
}

fun SanctuaryViewModel.deleteActivityRecord(activityId: String) {
    updateState(toast = "Removed activity log entry") { s ->
        s.copy(activityRecords = s.activityRecords.filterNot { it.id == activityId })
    }
}

fun SanctuaryViewModel.logMeasurableTargetProgress(targetId: String, deltaValue: Double, notes: String?) {
    if (!deltaValue.isFinite()) {
        showToast("Enter a valid numeric progress value")
        return
    }
    val today = DateTimeUtils.todayStr()
    val now = System.currentTimeMillis()
    updateStateWithRipple(nowMs = now) { s ->
        val tgt = s.measurableTargets.firstOrNull { it.id == targetId } ?: return@updateStateWithRipple null
        val cascade = CrossHubSynergyEngine.applyTargetProgressCascade(s, targetId, deltaValue, notes, today, now)
        EcosystemCascadeAndUndoEngine.wrapExistingCascadeWithRipple(
            state = s,
            sourceHub = "targets",
            actionTitle = "Target: ${tgt.title}",
            summary = cascade.summaryToast,
            affectedHubs = listOf("targets", "compounding", "progression"),
            xpDelta = cascade.xpDelta,
            coinsDelta = cascade.coinsDelta,
            nowMs = now,
            todayStr = today
        ) { cascade.nextState }
    }
}

fun SanctuaryViewModel.logBookReadingSession(bookId: String, pagesRead: Int, durationMinutes: Int, quote: String? = null) {
    val today = DateTimeUtils.todayStr()
    val now = System.currentTimeMillis()
    viewModelScope.launch(Dispatchers.IO) {
        var validationError: String? = null
        var pendingCascade: EcosystemCascadeAndUndoEngine.CascadeResult? = null
        var preState: AppState? = null
        val committed = updateStateLocked(rescheduleAlarms = false) { s ->
            val target = s.bookResources.firstOrNull { it.id == bookId } ?: return@updateStateLocked null
            val startPage = target.pagesRead
            val clampedEnd = if (target.totalPages > 0) (startPage + max(0, pagesRead)).coerceAtMost(target.totalPages) else startPage + max(0, pagesRead)
            val validation = LibraryResourceEngine.validateReadingSessionInput(startPage, clampedEnd, target.totalPages, max(1, durationMinutes))
            if (!validation.ok) {
                validationError = validation.error ?: "Invalid reading session."
                return@updateStateLocked null
            }
            val cascade = CrossHubSynergyEngine.applyReadingLoggedCascade(s, bookId, pagesRead, durationMinutes, quote, today, now)
            val wrapped = EcosystemCascadeAndUndoEngine.wrapExistingCascadeWithRipple(
                state = s,
                sourceHub = "reading",
                actionTitle = "Reading: ${target.title}",
                summary = cascade.summaryToast,
                affectedHubs = listOf("reading", "targets", "compounding", "progression"),
                xpDelta = cascade.xpDelta,
                coinsDelta = cascade.coinsDelta,
                nowMs = now,
                todayStr = today
            ) { cascade.nextState }
            preState = s
            pendingCascade = wrapped
            wrapped.nextState
        }
        validationError?.let {
            showToast(it)
            return@launch
        }
        val cascade = pendingCascade
        val before = preState
        if (committed != null && committed.first != committed.second && cascade != null && before != null) {
            recordUndoSnapshot(
                EcosystemCascadeAndUndoEngine.capturePreRippleSnapshot(
                    state = before,
                    rippleId = cascade.ripple.id,
                    nowMs = now
                )
            )
            showUndoableRippleToast(cascade.ripple.summary, cascade.ripple.id)
        }
    }
}

fun SanctuaryViewModel.toggleBookChapter(bookId: String, chapterId: String) {
    updateState { s ->
        s.copy(bookResources = s.bookResources.map { b ->
            if (b.id == bookId) {
                val nextChapters = b.chapters.map { ch ->
                    if (ch.id == chapterId) ch.copy(read = !ch.read) else ch
                }
                val nextPct = LibraryResourceEngine.calcReadingPercent(b.pagesRead, b.totalPages, nextChapters)
                b.copy(chapters = nextChapters, readingProgressPercent = nextPct)
            } else b
        })
    }
}

fun SanctuaryViewModel.updateBookStatusAndRating(bookId: String, status: String, rating: Int?) {
    updateState(toast = "Updated book status") { s ->
        s.copy(bookResources = s.bookResources.map { b ->
            if (b.id == bookId) b.copy(status = status, userRating = rating ?: b.userRating) else b
        })
    }
}

fun SanctuaryViewModel.addCustomBook(
    title: String,
    author: String,
    totalPages: Int,
    category: String,
    initialPagesRead: Int = 0,
    externalUrl: String = "",
    chapters: List<BookChapter> = emptyList()
) {
    val validation = LibraryResourceEngine.validateCustomBookInput(title, totalPages, initialPagesRead, externalUrl)
    if (!validation.ok) {
        showToast(validation.error ?: "Invalid book entry.")
        return
    }
    val cleanChapters = chapters
        .filter { LibraryResourceEngine.validateBookChapterInput(it.title, it.summary, it.practicalExercise).ok }
        .mapIndexed { idx, ch ->
            LibraryResourceEngine.buildBookChapter(
                index = idx + 1,
                title = ch.title,
                summary = ch.summary,
                practicalExercise = ch.practicalExercise,
                keyTakeaways = ch.keyTakeaways,
                read = ch.read
            )
        }
    val pct = LibraryResourceEngine.calcReadingPercent(initialPagesRead, totalPages, cleanChapters)
    updateState(toast = "Added '${title.trim()}' to Library") { s ->
        val book = BookResourceItem(
            id = DateTimeUtils.nextUniqueId("bk", System.currentTimeMillis()),
            title = title.trim(),
            author = author.trim().ifBlank { "Self-Study" },
            totalPages = totalPages,
            pagesRead = initialPagesRead,
            readingProgressPercent = pct,
            status = if (initialPagesRead >= totalPages && totalPages > 0) "completed" else if (initialPagesRead > 0) "reading" else "want_to_read",
            externalUrl = validation.normalizedUrl,
            category = category,
            chapters = cleanChapters,
            isCustom = true
        )
        s.copy(bookResources = listOf(book) + s.bookResources)
    }
}

fun SanctuaryViewModel.addBookChapter(
    bookId: String,
    title: String,
    summary: String = "",
    practicalExercise: String = "",
    keyTakeaways: List<String> = emptyList()
) {
    val check = LibraryResourceEngine.validateBookChapterInput(title, summary, practicalExercise)
    if (!check.ok) {
        showToast(check.error ?: "Invalid chapter.")
        return
    }
    updateState(toast = "Added chapter '${title.trim()}'") { s ->
        s.copy(bookResources = s.bookResources.map { b ->
            if (b.id == bookId) {
                val newChapter = LibraryResourceEngine.buildBookChapter(
                    index = b.chapters.size + 1,
                    title = title,
                    summary = summary,
                    practicalExercise = practicalExercise,
                    keyTakeaways = keyTakeaways
                )
                val nextChapters = b.chapters + newChapter
                val nextPct = LibraryResourceEngine.calcReadingPercent(b.pagesRead, b.totalPages, nextChapters)
                b.copy(chapters = nextChapters, readingProgressPercent = nextPct)
            } else b
        })
    }
}

fun SanctuaryViewModel.removeBookChapter(bookId: String, chapterId: String) {
    updateState(toast = "Removed chapter") { s ->
        s.copy(bookResources = s.bookResources.map { b ->
            if (b.id == bookId) {
                val nextChapters = b.chapters.filterNot { it.id == chapterId }
                val nextPct = LibraryResourceEngine.calcReadingPercent(b.pagesRead, b.totalPages, nextChapters)
                b.copy(chapters = nextChapters, readingProgressPercent = nextPct)
            } else b
        })
    }
}

fun SanctuaryViewModel.deleteCustomBook(bookId: String) {
    updateState(toast = "Removed custom book") { s ->
        EntityRelationEngine.deleteBookResourceAndCascade(s, bookId)
    }
}

fun SanctuaryViewModel.addMasterclassVideo(title: String, instructor: String, url: String, category: String) {
    val validation = LibraryResourceEngine.validateMasterclassInput(title, url)
    if (!validation.ok) {
        showToast(validation.error ?: "Invalid video URL.")
        return
    }
    updateState(toast = "Added masterclass '${title.trim()}'") { s ->
        val vid = VideoResourceItem(
            id = DateTimeUtils.nextUniqueId("vid", System.currentTimeMillis()),
            title = title.trim(),
            instructor = instructor.trim(),
            url = validation.normalizedUrl,
            category = category,
            isCustom = true
        )
        s.copy(videoResources = listOf(vid) + s.videoResources)
    }
}

fun SanctuaryViewModel.updateVideoResource(
    videoId: String,
    title: String,
    instructor: String,
    url: String,
    category: String,
    durationLabel: String = "",
    notes: String = ""
) {
    val existing = appState.value.videoResources.firstOrNull { it.id == videoId } ?: return
    val (updated, check) = LibraryResourceEngine.updateVideoResource(
        existing = existing,
        title = title,
        instructor = instructor,
        url = url,
        category = category,
        durationLabel = durationLabel.ifBlank { existing.durationLabel },
        description = notes.ifBlank { existing.description }
    )
    if (!check.ok || updated == null) {
        showToast(check.error ?: "Invalid video URL.")
        return
    }
    updateState(toast = "Updated video '${updated.title}'") { s ->
        s.copy(
            videoResources = s.videoResources.map { if (it.id == videoId) updated else it }
        )
    }
}

fun SanctuaryViewModel.toggleVideoFavorite(videoId: String) {
    updateState { s ->
        s.copy(videoResources = s.videoResources.map {
            if (it.id == videoId) it.copy(isFavorite = !it.isFavorite) else it
        })
    }
}

fun SanctuaryViewModel.deleteCustomVideo(videoId: String) {
    val target = appState.value.videoResources.firstOrNull { it.id == videoId } ?: return
    if (LibraryResourceEngine.isSeededSampleVideo(target)) {
        showToast("Starter sample videos can be removed via 'Remove Samples'.")
        return
    }
    updateState(
        toast = "Removed custom video '${target.title}'",
        onCommitted = { _, _ ->
            val currentMap = _videoProgressMap.value
            if (currentMap.containsKey(videoId)) {
                persistVideoProgressMap(currentMap - videoId)
            }
        }
    ) { s ->
        s.copy(videoResources = s.videoResources.filterNot { it.id == videoId })
    }
}

fun SanctuaryViewModel.updateVideoPlaybackProgress(videoId: String, watchedSeconds: Int, durationSeconds: Int, completed: Boolean? = null) {
    val currentMap = _videoProgressMap.value
    val prev = currentMap[videoId]
    val safeDur = max(durationSeconds, prev?.durationSeconds ?: 0)
    val safeWatched = max(0, watchedSeconds)
    val nextDone = completed ?: (prev?.completed == true || (safeDur > 0 && safeWatched >= safeDur))
    val nextItem = VideoPlaybackProgress(
        videoId = videoId,
        watchedSeconds = safeWatched,
        durationSeconds = safeDur,
        completed = nextDone,
        updatedAtMs = System.currentTimeMillis()
    )
    persistVideoProgressMap(currentMap + (videoId to nextItem))
}

fun SanctuaryViewModel.toggleVideoCompleted(videoId: String) {
    val video = appState.value.videoResources.firstOrNull { it.id == videoId } ?: return
    val currentMap = _videoProgressMap.value
    val prev = currentMap[videoId]
    val nextDone = !(prev?.completed ?: false)
    val dur = max(prev?.durationSeconds ?: 0, LibraryResourceEngine.parseDurationLabelToSeconds(video.durationLabel))
    val nextItem = VideoPlaybackProgress(
        videoId = videoId,
        watchedSeconds = if (nextDone && dur > 0) dur else (prev?.watchedSeconds ?: 0),
        durationSeconds = dur,
        completed = nextDone,
        updatedAtMs = System.currentTimeMillis()
    )
    persistVideoProgressMap(currentMap + (videoId to nextItem))
    showToast(if (nextDone) "Marked lecture completed" else "Marked lecture unwatched")
}

fun SanctuaryViewModel.resetVideoProgress(videoId: String) {
    val currentMap = _videoProgressMap.value
    if (currentMap.containsKey(videoId)) {
        persistVideoProgressMap(currentMap - videoId)
    }
    showToast("Reset video watch progress")
}

fun SanctuaryViewModel.saveVideoStudyNote(videoId: String, notes: String) {
    val now = System.currentTimeMillis()
    updateState(toast = "Saved video study notes") { s ->
        s.copy(
            videoResources = s.videoResources.map { v ->
                if (v.id == videoId) {
                    v.copy(
                        userNotes = notes.trim().takeIf { it.isNotBlank() },
                        lastNotesTimestamp = now
                    )
                } else v
            }
        )
    }
}

fun SanctuaryViewModel.removeSampleBooks() {
    updateState(toast = "Removed starter sample books") { s ->
        s.copy(bookResources = LibraryResourceEngine.removeSeededSampleBooks(s.bookResources))
    }
}

fun SanctuaryViewModel.removeSampleVideos() {
    updateState(toast = "Removed starter sample videos") { s ->
        s.copy(videoResources = LibraryResourceEngine.removeSeededSampleVideos(s.videoResources))
    }
}

fun SanctuaryViewModel.addExploration(
    title: String,
    description: String,
    motivation: String,
    location: String? = null,
    estimatedCost: Double? = null,
    timeEstimateMinutes: Int? = null
) {
    val now = System.currentTimeMillis()
    updateState(toast = "Added exploration '$title'") { s ->
        val item = ExplorationItem(
            id = DateTimeUtils.nextUniqueId("exp", now),
            title = title.trim(),
            description = description.trim(),
            motivation = motivation.trim(),
            location = location?.trim()?.takeIf { it.isNotBlank() },
            estimatedCost = estimatedCost,
            timeEstimateMinutes = timeEstimateMinutes,
            createdAt = now,
            updatedAt = now
        )
        s.copy(explorationItems = listOf(item) + s.explorationItems.orEmpty())
    }
}

fun SanctuaryViewModel.updateExplorationItem(updated: ExplorationItem) {
    val now = System.currentTimeMillis()
    updateState(toast = "Updated exploration '${updated.title}'") { s ->
        s.copy(
            explorationItems = s.explorationItems.orEmpty().map {
                if (it.id == updated.id) updated.copy(updatedAt = now) else it
            }
        )
    }
}

fun SanctuaryViewModel.convertExplorationToGoal(explorationId: String) {
    convertExplorationToKind(explorationId, "connected_goal")
}

fun SanctuaryViewModel.convertExplorationToKind(explorationId: String, kind: String) {
    val now = System.currentTimeMillis()
    val today = DateTimeUtils.todayStr()
    var toastText: String? = null
    updateState(onCommitted = { _, _ -> toastText?.let { showToast(it) } }) { s ->
        val cascade = CrossHubSynergyEngine.applyExplorationMultiConvert(s, explorationId, kind, now, today)
        toastText = cascade.summaryToast
        cascade.nextState
    }
}

fun SanctuaryViewModel.deleteExploration(explorationId: String) {
    val now = System.currentTimeMillis()
    updateState(toast = "Removed exploration item") { s ->
        EntityRelationEngine.deleteExplorationAndCascade(s, explorationId, now)
    }
}

fun SanctuaryViewModel.launchExplorationMicroPilot(explorationId: String) {
    val today = DateTimeUtils.todayStr()
    val now = System.currentTimeMillis()
    var toastText: String? = null
    updateState(
        rescheduleAlarms = true,
        onCommitted = { _, _ -> toastText?.let { showToast(it) } }
    ) { s ->
        val item = s.explorationItems.orEmpty().firstOrNull { it.id == explorationId } ?: return@updateState s
        val dur = (item.timeEstimateMinutes ?: 30).coerceIn(15, 90)
        val tbState = TimeBlockingEngine.syncTimeBlockingFromAppState(s)
        val (slotTime, bandLabel) = TimeBlockingEngine.autoSlotBestSkyWindow(
            tasks = tbState.tasks,
            dateStr = today,
            durationMinutes = dur,
            category = "creative",
            config = s.circadianConfig ?: com.selfcarehero.nativeapp.domain.CircadianConfig()
        )
        val pilotBlock = com.selfcarehero.nativeapp.domain.TimeBlockTask(
            id = DateTimeUtils.nextUniqueId("tb_pilot", now),
            title = "7d Pilot: ${item.title}",
            category = "creative",
            estimatedDurationMinutes = dur,
            actualDurationMinutes = dur,
            scheduledTime = slotTime,
            plannedEndTime = DateTimeUtils.calculateEndTime(slotTime, dur),
            date = today,
            inTimeline = true,
            linkedEntityType = "exploration",
            linkedEntityId = item.id,
            notes = item.motivation
        )
        toastText = "Scheduled '${item.title}' 7d pilot at $slotTime ($bandLabel)"
        val nextExp = s.explorationItems.orEmpty().map {
            if (it.id == explorationId) it.copy(status = "testing", updatedAt = now) else it
        }
        val synced = TimeBlockingEngine.syncTimeBlockingToAppState(tbState.copy(tasks = tbState.tasks + pilotBlock), s, now)
        synced.copy(explorationItems = nextExp)
    }
}

fun SanctuaryViewModel.addCompoundingMetric(goalTitle: String, unit: String, targetValue: Double) {
    val cleanTitle = goalTitle.trim()
    if (cleanTitle.isEmpty()) {
        showToast("Enter a goal title first")
        return
    }
    val safeTarget = if (targetValue.isFinite()) targetValue.coerceAtLeast(1.0) else 1.0
    val now = System.currentTimeMillis()
    updateState(toast = "Added compounding metric '$cleanTitle'") { s ->
        val metric = CompoundingMetric(
            id = DateTimeUtils.nextUniqueId("cmp", now),
            goalId = cleanTitle,
            unit = unit.trim(),
            targetValue = safeTarget
        )
        s.copy(compoundingMetrics = listOf(metric) + s.compoundingMetrics.orEmpty())
    }
}

fun SanctuaryViewModel.deleteCompoundingMetric(metricId: String) {
    updateState(toast = "Removed compounding metric") { s ->
        EntityRelationEngine.deleteCompoundingMetricAndCascade(s, metricId)
    }
}

fun SanctuaryViewModel.linkCompoundingMetricToHabit(metricId: String, habitId: String?) {
    updateState(toast = if (habitId == null) "Unlinked habit" else "Linked metric to daily habit") { s ->
        s.copy(
            compoundingMetrics = s.compoundingMetrics.orEmpty().map { m ->
                if (m.id == metricId) m.copy(linkedHabitId = habitId) else m
            }
        )
    }
}

fun SanctuaryViewModel.logCompoundingDelta(metricId: String, delta: Double, dateOverride: String? = null) {
    if (!delta.isFinite()) {
        showToast("Enter a valid numeric delta")
        return
    }
    val dateStr = dateOverride?.takeIf { it.isNotBlank() } ?: DateTimeUtils.todayStr()
    val now = System.currentTimeMillis()
    updateStateWithRipple(nowMs = now) { s ->
        val metric = s.compoundingMetrics.orEmpty().firstOrNull { it.id == metricId }
            ?: return@updateStateWithRipple null
        val next = s.compoundingMetrics.orEmpty().map { m ->
            if (m.id == metricId) {
                val curVal = if (m.currentValue.isFinite()) m.currentValue else 0.0
                val nextVal = (curVal + delta).coerceAtLeast(0.0)
                val pt = com.selfcarehero.nativeapp.domain.CumulativeHistoryPoint(dateStr, delta, nextVal)
                m.copy(currentValue = nextVal, cumulativeHistory = (m.cumulativeHistory + pt).takeLast(365))
            } else m
        }
        val reward = if (delta > 0.0) {
            GamificationAndRewardEngine.evaluateAndApplyReward(
                state = s.copy(compoundingMetrics = next),
                kind = RewardActionKind.COMPOUNDING_DELTA,
                rawXp = 15,
                rawCoins = 0,
                eventNodeId = metricId,
                idempotencyKey = null,
                todayStr = dateStr,
                nowMs = now
            )
        } else {
            RewardGrantOutcome(s.copy(compoundingMetrics = next), 0, 0, 0, 0, 100, "Calm Pace")
        }
        val summary = if (delta > 0.0) {
            "Logged +$delta ${metric.unit} for '${metric.goalId}' ${GamificationAndRewardEngine.formatRewardSuffix(reward)}"
        } else {
            "Adjusted ${metric.goalId} by $delta ${metric.unit}"
        }
        EcosystemCascadeAndUndoEngine.wrapExistingCascadeWithRipple(
            state = s,
            sourceHub = "compounding",
            actionTitle = "Compounding: ${metric.goalId}",
            summary = summary,
            affectedHubs = listOf("compounding", "progression"),
            xpDelta = reward.xpAwarded,
            coinsDelta = 0,
            nowMs = now,
            todayStr = dateStr
        ) { reward.nextState }
    }
}

fun SanctuaryViewModel.logScreenTimeSession(
    appName: String,
    durationMinutes: Int,
    isIntentional: Boolean,
    triggerCue: String? = null,
    notes: String? = null
) {
    val today = DateTimeUtils.todayStr()
    val now = System.currentTimeMillis()
    updateStateWithRipple(nowMs = now) { s ->
        val cascade = CrossHubSynergyEngine.applyDigitalSessionCascade(
            state = s,
            appName = appName,
            durationMinutes = durationMinutes,
            isIntentional = isIntentional,
            triggerCue = triggerCue,
            notes = notes,
            todayStr = today,
            nowMs = now
        )
        EcosystemCascadeAndUndoEngine.wrapExistingCascadeWithRipple(
            state = s,
            sourceHub = "wellbeing",
            actionTitle = "Digital: ${appName.trim()}",
            summary = cascade.summaryToast,
            affectedHubs = listOf("wellbeing", "targets"),
            xpDelta = 0,
            coinsDelta = 0,
            nowMs = now,
            todayStr = today
        ) { cascade.nextState }
    }
}

fun SanctuaryViewModel.addScreenTimeApp(name: String, ceilingMinutes: Int, isRisk: Boolean) {
    updateState(toast = "Monitored app '$name' added") { s ->
        val clean = name.trim()
        val exists = s.screenTimeApps.any { it.name.equals(clean, true) }
        val next = if (exists) {
            s.screenTimeApps.map {
                if (it.name.equals(clean, true)) it.copy(dailyCeilingMinutes = ceilingMinutes.coerceAtLeast(5), isDoomscrollRisk = isRisk) else it
            }
        } else {
            val app = ScreenTimeAppUsage(
                id = DateTimeUtils.nextUniqueId("sta", System.currentTimeMillis()),
                name = clean,
                dailyCeilingMinutes = ceilingMinutes.coerceAtLeast(5),
                isDoomscrollRisk = isRisk
            )
            listOf(app) + s.screenTimeApps
        }
        s.copy(screenTimeApps = next)
    }
}

fun SanctuaryViewModel.deleteScreenTimeApp(appId: String) {
    updateState(toast = "Removed monitored app") { s ->
        s.copy(screenTimeApps = s.screenTimeApps.filterNot { it.id == appId })
    }
}

fun SanctuaryViewModel.deleteScreenTimeSession(sessionId: String) {
    updateState(toast = "Removed screen-time session") { s ->
        s.copy(screenTimeSessions = s.screenTimeSessions.filterNot { it.id == sessionId })
    }
}

fun SanctuaryViewModel.addRelationshipContact(name: String, relType: String, cadenceDays: Int, channel: String) {
    updateState(toast = "Added '$name' to Relationship Circle") { s ->
        val c = RelationshipContact(
            id = DateTimeUtils.nextUniqueId("rel", System.currentTimeMillis()),
            name = name.trim(),
            relationshipType = relType,
            targetCadenceDays = cadenceDays.coerceAtLeast(1),
            preferredChannel = channel
        )
        s.copy(relationshipContacts = listOf(c) + s.relationshipContacts)
    }
}

fun SanctuaryViewModel.setRelationshipFavorite(contactId: String, favorite: Boolean) {
    updateState { s ->
        s.copy(relationshipContacts = s.relationshipContacts.map {
            if (it.id == contactId) it.copy(isFavorite = favorite) else it
        })
    }
}

fun SanctuaryViewModel.checkInRelationshipContact(contactId: String, channelUsed: String? = null, note: String? = null) {
    val today = DateTimeUtils.todayStr()
    val now = System.currentTimeMillis()
    updateStateWithRipple(nowMs = now) { s ->
        val contact = s.relationshipContacts.firstOrNull { it.id == contactId } ?: return@updateStateWithRipple null
        val cascade = CrossHubSynergyEngine.applyRelationshipCheckInCascade(s, contactId, channelUsed, note, today, now)
        EcosystemCascadeAndUndoEngine.wrapExistingCascadeWithRipple(
            state = s,
            sourceHub = "impact",
            actionTitle = "Check-In: ${contact.name}",
            summary = cascade.summaryToast,
            affectedHubs = listOf("impact", "targets", "progression"),
            xpDelta = cascade.xpDelta,
            coinsDelta = cascade.coinsDelta,
            nowMs = now,
            todayStr = today
        ) { cascade.nextState }
    }
}

fun SanctuaryViewModel.logImpactOrGoodDeed(
    title: String,
    target: String,
    recipientName: String? = null,
    notes: String? = null,
    impactRating: Int = 3
) {
    val today = DateTimeUtils.todayStr()
    val now = System.currentTimeMillis()
    updateStateWithRipple(nowMs = now) { s ->
        val cascade = CrossHubSynergyEngine.applyGoodDeedCascade(s, title, target, recipientName, notes, impactRating, today, now)
        EcosystemCascadeAndUndoEngine.wrapExistingCascadeWithRipple(
            state = s,
            sourceHub = "impact",
            actionTitle = "Impact: ${title.trim()}",
            summary = cascade.summaryToast,
            affectedHubs = listOf("impact", "targets", "progression"),
            xpDelta = cascade.xpDelta,
            coinsDelta = cascade.coinsDelta,
            nowMs = now,
            todayStr = today
        ) { cascade.nextState }
    }
}

// === SKILL & SUB-SKILL MASTERY LEDGER & WORKSPACE ACTIONS ===

fun SanctuaryViewModel.logSkillPracticeSession(
    nodeId: String,
    minutes: Int,
    drillNote: String? = null
) {
    val today = DateTimeUtils.todayStr()
    val now = System.currentTimeMillis()
    updateStateWithRipple(nowMs = now) { s ->
        val result = com.selfcarehero.nativeapp.domain.SkillMasteryLedgerEngine.applyPracticeLog(
            state = s,
            nodeId = nodeId,
            minutes = minutes,
            todayStr = today,
            nowMs = now,
            drillNote = drillNote
        ) ?: return@updateStateWithRipple null

        EcosystemCascadeAndUndoEngine.wrapExistingCascadeWithRipple(
            state = s,
            sourceHub = "mindmap",
            actionTitle = "Skill Practice: ${result.updatedNode.n}",
            summary = result.summaryToast,
            affectedHubs = listOf("mindmap", "progression"),
            xpDelta = result.xpAwarded,
            coinsDelta = 0,
            nowMs = now,
            todayStr = today
        ) { result.nextState }
    }
}

fun SanctuaryViewModel.updateSkillWorkspaceFields(
    nodeId: String,
    stage: String? = null,
    masteryLevel: Int? = null,
    microDrillPrompt: String? = null,
    microDrillMinutes: Int? = null,
    linkedGoalId: String? = null
) {
    updateState(toast = "Updated skill details") { s ->
        val updated = s.nodes.map { n ->
            if (n.id == nodeId) {
                n.copy(
                    skillStage = stage ?: n.skillStage,
                    masteryLevel = masteryLevel?.coerceIn(0, 10) ?: n.masteryLevel,
                    microDrillPrompt = microDrillPrompt?.trim()?.takeIf { it.isNotBlank() } ?: n.microDrillPrompt,
                    microDrillMinutes = microDrillMinutes?.coerceIn(5, 120) ?: n.microDrillMinutes,
                    linkedGoalId = linkedGoalId ?: n.linkedGoalId
                )
            } else {
                n
            }
        }
        s.copy(
            nodes = com.selfcarehero.nativeapp.domain.SkillMasteryLedgerEngine.recomputeParentMasteryRollups(updated)
        )
    }
}

fun SanctuaryViewModel.linkSkillToRoadmapGoal(nodeId: String, goalId: String?) {
    val now = System.currentTimeMillis()
    updateState(toast = if (goalId == null) "Unlinked roadmap goal" else "Linked skill to roadmap goal") { s ->
        val nextNodes = s.nodes.map { n ->
            if (n.id == nodeId) n.copy(linkedGoalId = goalId) else n
        }
        val nextGoals = if (goalId != null) {
            s.roadmapGoals.map { g ->
                if (g.id == goalId && g.linkedSkillId.isNullOrBlank()) {
                    g.copy(linkedSkillId = nodeId, updatedAt = now)
                } else {
                    g
                }
            }
        } else {
            s.roadmapGoals
        }
        s.copy(nodes = nextNodes, roadmapGoals = nextGoals)
    }
}

fun SanctuaryViewModel.scheduleSkillPracticeBlock(
    nodeId: String,
    title: String,
    durationMinutes: Int,
    startTime: String,
    dateStr: String
) {
    val cleanTitle = title.trim().ifBlank { "Skill Practice" }
    val cleanDate = dateStr.ifBlank { DateTimeUtils.todayStr() }
    val cleanTime = startTime.ifBlank { "09:00" }
    val dur = durationMinutes.coerceIn(10, 180)
    scheduleEntityTimeBlockAndReminder(
        title = cleanTitle,
        category = "learning",
        dateStr = cleanDate,
        startTime = cleanTime,
        durationMinutes = dur,
        linkedEntityType = "skill",
        linkedEntityId = nodeId,
        createReminder = false
    )
}

fun SanctuaryViewModel.startSkillFocusPractice(
    nodeId: String,
    title: String,
    durationMinutes: Int
) {
    val cleanTitle = title.trim().ifBlank { "Skill Practice" }
    val dur = durationMinutes.coerceIn(5, 120)
    startPersistedTimer(
        blockId = null,
        title = cleanTitle,
        targetMinutes = dur,
        variant = "standard"
    )
    openFocusSession(null)
    showToast("Started ${dur}m focus session for '$cleanTitle'")
}

fun SanctuaryViewModel.quickAddSkillOrSubSkill(
    parentId: String,
    title: String,
    nature: String = "skill",
    importance: String = "medium",
    microDrillPrompt: String? = null,
    microDrillMinutes: Int? = null
): String? {
    val current = appState.value
    val now = System.currentTimeMillis()
    val (_, created) = MindMapEngine.addChildNode(
        nodes = current.nodes,
        parentId = parentId,
        title = title,
        emoji = if (nature == "habit") "🔁" else "🌱",
        nature = nature,
        importance = importance,
        routineTime = "anytime",
        masteryLevel = 3,
        nowMs = now
    )
    if (created == null) {
        showToast(MindMapEngine.validateNodeTitle(title).error ?: "Could not add child node")
        return null
    }
    val enriched = created.copy(
        skillStage = "learning",
        microDrillPrompt = microDrillPrompt?.trim()?.takeIf { it.isNotBlank() },
        microDrillMinutes = microDrillMinutes?.coerceIn(5, 120)
    )
    updateState(
        toast = "Added '${enriched.n}' to Mind Map",
        onCommitted = { before, _ -> pushMindMapUndo("Add '${enriched.n}'", before) }
    ) { s ->
        if (s.nodes.any { it.id == enriched.id }) {
            s
        } else {
            val nextNodes = s.nodes + enriched
            s.copy(
                nodes = com.selfcarehero.nativeapp.domain.SkillMasteryLedgerEngine.recomputeParentMasteryRollups(nextNodes)
            )
        }
    }
    return enriched.id
}


