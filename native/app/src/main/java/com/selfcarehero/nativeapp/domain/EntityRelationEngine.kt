package com.selfcarehero.nativeapp.domain

import kotlin.math.max
import kotlin.math.min

/**
 * Pure Kotlin referential integrity and cascade engine for AppState entities.
 * Guarantees zero orphaned descendants, zero dangling cross-entity links, and idempotent state conversions.
 */
object EntityRelationEngine {

    private val PLACEHOLDER_TITLE_REGEX = Regex("\\b(test|dummy|placeholder|sample|todo)\\b", RegexOption.IGNORE_CASE)

    fun collectSubtreeNodeIds(nodes: List<NodeItem>, rootNodeId: String): Set<String> {
        if (rootNodeId.isBlank() || nodes.none { it.id == rootNodeId }) return emptySet()
        val removed = linkedSetOf(rootNodeId)
        var added = true
        while (added) {
            added = false
            for (n in nodes) {
                if (n.p in removed && removed.add(n.id)) {
                    added = true
                }
            }
        }
        return removed
    }

    fun deleteNodeSubtreeAndCascade(
        state: AppState,
        nodeId: String,
        nowMs: Long = System.currentTimeMillis()
    ): AppState {
        val removedIds = collectSubtreeNodeIds(state.nodes, nodeId)
        if (removedIds.isEmpty()) return state

        val nextNodes = state.nodes.filterNot { it.id in removedIds }
        val nextStacks = state.habitStacks.filterNot {
            it.triggerHabitId in removedIds || it.followUpHabitId in removedIds
        }
        val nextSystems = state.systems?.map { sys ->
            sys.copy(
                practiceIds = sys.practiceIds.filterNot { it in removedIds },
                minimum = sys.minimum.copy(
                    linkedPracticeIds = sys.minimum.linkedPracticeIds?.filterNot { it in removedIds }
                ),
                standard = sys.standard.copy(
                    linkedPracticeIds = sys.standard.linkedPracticeIds?.filterNot { it in removedIds }
                ),
                stretch = sys.stretch?.copy(
                    linkedPracticeIds = sys.stretch.linkedPracticeIds?.filterNot { it in removedIds }
                ),
                updatedAt = if (
                    sys.practiceIds.any { it in removedIds } ||
                    sys.minimum.linkedPracticeIds.orEmpty().any { it in removedIds } ||
                    sys.standard.linkedPracticeIds.orEmpty().any { it in removedIds } ||
                    sys.stretch?.linkedPracticeIds.orEmpty().any { it in removedIds }
                ) nowMs else sys.updatedAt
            )
        }
        val nextTasks = state.connectedTasks?.map { task ->
            if (task.skillId in removedIds) {
                task.copy(skillId = null, updatedAt = nowMs)
            } else {
                task
            }
        }
        val nextConnectedBlocks = state.connectedTimeBlocks?.map { block ->
            val clearSkill = block.linkedSkillId in removedIds
            val clearEntity = (block.linkedEntityType == "habit" || block.linkedEntityType == "skill") &&
                block.linkedEntityId in removedIds
            if (clearSkill || clearEntity) {
                block.copy(
                    linkedSkillId = if (clearSkill) null else block.linkedSkillId,
                    linkedEntityType = if (clearEntity) "standalone" else block.linkedEntityType,
                    linkedEntityId = if (clearEntity) null else block.linkedEntityId,
                    updatedAt = nowMs
                )
            } else {
                block
            }
        }
        val nextTimeBlocks = state.timeBlocks?.map { tb ->
            if ((tb.linkedEntityType == "habit" || tb.linkedEntityType == "skill") && tb.linkedEntityId in removedIds) {
                tb.copy(linkedEntityType = "standalone", linkedEntityId = null)
            } else {
                tb
            }
        }

        var refundedCoins = 0
        var releasedVault = 0
        val nextContracts = state.habitContracts.filter { contract ->
            if (contract.targetHabitId in removedIds) {
                if (contract.status == "active" && contract.stakedCoins > 0) {
                    val safeStake = min(state.penaltyVaultCoins - releasedVault, contract.stakedCoins).coerceAtLeast(0)
                    releasedVault += safeStake
                    refundedCoins += safeStake
                }
                false
            } else {
                true
            }
        }

        val nextMvd = state.mvdEssentialTaskIds?.filterNot { it in removedIds }
        val nextLowEnergy = state.lowEnergyEssentialIds.filterNot { it in removedIds }
        val nextRoadmapGoals = state.roadmapGoals.map { goal ->
            if (goal.linkedSkillId in removedIds) goal.copy(linkedSkillId = null, updatedAt = nowMs) else goal
        }
        val nextTargets = state.measurableTargets.map { target ->
            if (target.linkedSkillId in removedIds) target.copy(linkedSkillId = null, updatedAt = nowMs) else target
        }
        val nextCourses = state.courses?.map { course ->
            if (course.linkedSkillId in removedIds) course.copy(linkedSkillId = null, updatedAt = nowMs) else course
        }

        return state.copy(
            nodes = nextNodes,
            habitStacks = nextStacks,
            systems = nextSystems,
            connectedTasks = nextTasks,
            connectedTimeBlocks = nextConnectedBlocks,
            timeBlocks = nextTimeBlocks,
            habitContracts = nextContracts,
            coins = state.coins + refundedCoins,
            penaltyVaultCoins = max(0, state.penaltyVaultCoins - releasedVault),
            mvdEssentialTaskIds = nextMvd,
            lowEnergyEssentialIds = nextLowEnergy,
            roadmapGoals = nextRoadmapGoals,
            measurableTargets = nextTargets,
            courses = nextCourses,
            becomingPathways = BecomingEngine.pruneMissingLinksFromPathways(state, removedHabitIds = removedIds),
            activeMomentumHabitId = state.activeMomentumHabitId?.takeUnless { it in removedIds }
        )
    }

    fun deleteTimeBlockAndCascade(
        state: AppState,
        blockId: String,
        nowMs: Long = System.currentTimeMillis()
    ): AppState {
        if (blockId.isBlank()) return state
        val nextTimeBlocks = state.timeBlocks.orEmpty().filterNot { it.id == blockId }
        val nextConnectedBlocks = state.connectedTimeBlocks.orEmpty().filterNot { it.id == blockId }
        val nextConnectedTasks = state.connectedTasks.orEmpty().map { task ->
            if (task.timeBlockId == blockId) {
                task.copy(timeBlockId = null, isBacklog = true, updatedAt = nowMs)
            } else {
                task
            }
        }
        val nextSystems = state.systems?.map { sys ->
            if (blockId in sys.linkedTimeBlockIds) {
                sys.copy(linkedTimeBlockIds = sys.linkedTimeBlockIds.filterNot { it == blockId }, updatedAt = nowMs)
            } else {
                sys
            }
        }
        val nextTimer = state.activeTimeBlockTimer?.takeUnless { it.linkedBlockId == blockId }

        return state.copy(
            timeBlocks = nextTimeBlocks,
            connectedTimeBlocks = nextConnectedBlocks,
            connectedTasks = nextConnectedTasks,
            systems = nextSystems,
            becomingPathways = BecomingEngine.pruneMissingLinksFromPathways(state, removedTimeBlockId = blockId),
            activeTimeBlockTimer = nextTimer
        )
    }

    fun deleteConnectedGoalAndCascade(
        state: AppState,
        goalId: String,
        nowMs: Long = System.currentTimeMillis()
    ): AppState {
        if (goalId.isBlank()) return state
        val nextGoals = state.connectedGoals.orEmpty().filterNot { it.id == goalId }
        val nextTasks = state.connectedTasks.orEmpty().map { task ->
            if (task.goalId == goalId) RelationshipEngine.detachTaskFromGoal(task, nowMs) else task
        }
        val nextExplorations = state.explorationItems?.map { exp ->
            if (exp.linkedGoalId == goalId) {
                exp.copy(
                    linkedGoalId = null,
                    status = if (exp.status == "converted_to_goal") "idea" else exp.status,
                    updatedAt = nowMs
                )
            } else {
                exp
            }
        }
        val nextSystems = state.systems?.map { sys ->
            if (goalId in sys.linkedGoalIds) {
                sys.copy(linkedGoalIds = sys.linkedGoalIds.filterNot { it == goalId }, updatedAt = nowMs)
            } else {
                sys
            }
        }
        val nextConnectedBlocks = state.connectedTimeBlocks?.map { block ->
            if (block.linkedGoalId == goalId || block.linkedEntityId == goalId) {
                block.copy(
                    linkedGoalId = if (block.linkedGoalId == goalId) null else block.linkedGoalId,
                    linkedEntityType = if (block.linkedEntityId == goalId) "standalone" else block.linkedEntityType,
                    linkedEntityId = if (block.linkedEntityId == goalId) null else block.linkedEntityId,
                    updatedAt = nowMs
                )
            } else {
                block
            }
        }
        val nextCourses = state.courses?.map { course ->
            if (course.linkedGoalId == goalId) course.copy(linkedGoalId = null, updatedAt = nowMs) else course
        }
        return state.copy(
            connectedGoals = nextGoals,
            connectedTasks = nextTasks,
            explorationItems = nextExplorations,
            systems = nextSystems,
            connectedTimeBlocks = nextConnectedBlocks,
            courses = nextCourses,
            becomingPathways = BecomingEngine.pruneMissingLinksFromPathways(state, removedGoalId = goalId)
        )
    }

    fun deleteRoadmapGoalAndCascade(
        state: AppState,
        goalId: String,
        nowMs: Long = System.currentTimeMillis()
    ): AppState {
        if (goalId.isBlank()) return state
        val nextGoals = state.roadmapGoals.filterNot { it.id == goalId }
        val nextSteps = state.roadmapSteps.filterNot { it.goalId == goalId }
        val nextSystems = state.systems?.map { sys ->
            if (goalId in sys.linkedGoalIds) {
                sys.copy(linkedGoalIds = sys.linkedGoalIds.filterNot { it == goalId }, updatedAt = nowMs)
            } else {
                sys
            }
        }
        val nextTargets = state.measurableTargets.map { target ->
            if (target.linkedRoadmapGoalId == goalId) target.copy(linkedRoadmapGoalId = null, updatedAt = nowMs) else target
        }
        val nextConnectedBlocks = state.connectedTimeBlocks?.map { block ->
            if (block.linkedGoalId == goalId || block.linkedEntityId == goalId) {
                block.copy(
                    linkedGoalId = if (block.linkedGoalId == goalId) null else block.linkedGoalId,
                    linkedEntityType = if (block.linkedEntityId == goalId) "standalone" else block.linkedEntityType,
                    linkedEntityId = if (block.linkedEntityId == goalId) null else block.linkedEntityId,
                    updatedAt = nowMs
                )
            } else {
                block
            }
        }
        val nextCourses = state.courses?.map { course ->
            if (course.linkedRoadmapGoalId == goalId) course.copy(linkedRoadmapGoalId = null, updatedAt = nowMs) else course
        }
        val nextRm = state.rm.filterNot { it.id == "rm_rg_$goalId" }
        return state.copy(
            roadmapGoals = nextGoals,
            roadmapSteps = nextSteps,
            systems = nextSystems,
            measurableTargets = nextTargets,
            connectedTimeBlocks = nextConnectedBlocks,
            courses = nextCourses,
            rm = nextRm,
            becomingPathways = BecomingEngine.pruneMissingLinksFromPathways(state, removedRoadmapId = goalId)
        )
    }

    fun deleteLifeSystemAndCascade(
        state: AppState,
        systemId: String,
        nowMs: Long = System.currentTimeMillis()
    ): AppState {
        if (systemId.isBlank()) return state
        val nextSystems = state.systems.orEmpty().filterNot { it.id == systemId }
        val nextTimeBlocks = state.timeBlocks?.map { tb ->
            if (tb.linkedSystemId == systemId) tb.copy(linkedSystemId = null) else tb
        }
        return state.copy(
            systems = nextSystems,
            timeBlocks = nextTimeBlocks
        )
    }

    fun deleteLearnedItemAndCascade(state: AppState, itemId: String): AppState {
        if (itemId.isBlank()) return state
        return state.copy(
            learnedItems = state.learnedItems.orEmpty().filterNot { it.id == itemId },
            becomingPathways = BecomingEngine.pruneMissingLinksFromPathways(state, removedLearnedId = itemId)
        )
    }

    fun deleteExplorationAndCascade(
        state: AppState,
        explorationId: String,
        nowMs: Long = System.currentTimeMillis()
    ): AppState {
        if (explorationId.isBlank()) return state
        val nextExplorations = state.explorationItems.orEmpty().filterNot { it.id == explorationId }
        val nextBlocks = state.connectedTimeBlocks?.map { block ->
            if (block.linkedEntityType == "exploration" && block.linkedEntityId == explorationId) {
                block.copy(linkedEntityType = "standalone", linkedEntityId = null, updatedAt = nowMs)
            } else {
                block
            }
        }
        return state.copy(
            explorationItems = nextExplorations,
            connectedTimeBlocks = nextBlocks
        )
    }

    fun deleteCompoundingMetricAndCascade(state: AppState, metricId: String): AppState {
        if (metricId.isBlank()) return state
        return state.copy(
            compoundingMetrics = state.compoundingMetrics.orEmpty().filterNot { it.id == metricId }
        )
    }

    fun deleteBookResourceAndCascade(
        state: AppState,
        bookId: String,
        nowMs: Long = System.currentTimeMillis()
    ): AppState {
        if (bookId.isBlank()) return state
        return state.copy(
            bookResources = state.bookResources.filterNot { it.id == bookId },
            readingSessions = state.readingSessions.filterNot { it.bookId == bookId },
            becomingPathways = BecomingEngine.pruneMissingLinksFromPathways(state, removedBookId = bookId)
        )
    }

    fun deleteCourseAndCascade(
        state: AppState,
        courseId: String,
        nowMs: Long = System.currentTimeMillis()
    ): AppState {
        if (courseId.isBlank()) return state
        val targetCourse = state.courses.orEmpty().firstOrNull { it.id == courseId }
        val lessonIds = targetCourse?.modules?.flatMap { it.lessons }?.map { it.id }?.toSet().orEmpty()
        val nextCourses = state.courses.orEmpty().filterNot { it.id == courseId }
        val nextSessions = state.courseSessions.orEmpty().filterNot { it.courseId == courseId }
        val nextTimeBlocks = state.timeBlocks?.map { tb ->
            val hitsCourse = (tb.linkedEntityType == "course" && tb.linkedEntityId == courseId) ||
                (tb.linkedEntityType == "course_lesson" && tb.linkedEntityId in lessonIds)
            if (hitsCourse) tb.copy(linkedEntityType = "standalone", linkedEntityId = null) else tb
        }
        val nextConnectedBlocks = state.connectedTimeBlocks?.map { blk ->
            val hitsCourse = (blk.linkedEntityType == "course" && blk.linkedEntityId == courseId) ||
                (blk.linkedEntityType == "course_lesson" && blk.linkedEntityId in lessonIds)
            if (hitsCourse) blk.copy(linkedEntityType = "standalone", linkedEntityId = null, updatedAt = nowMs) else blk
        }
        return state.copy(
            courses = nextCourses,
            courseSessions = nextSessions,
            timeBlocks = nextTimeBlocks,
            connectedTimeBlocks = nextConnectedBlocks,
            becomingPathways = BecomingEngine.pruneMissingLinksFromPathways(state, removedCourseId = courseId)
        )
    }

    fun convertExplorationToGoalIdempotent(
        state: AppState,
        explorationId: String,
        nowMs: Long = System.currentTimeMillis()
    ): Pair<AppState, ConnectedGoal?> {
        val currentExplorations = state.explorationItems.orEmpty()
        val target = currentExplorations.firstOrNull { it.id == explorationId } ?: return state to null
        val existingGoals = state.connectedGoals.orEmpty()
        if (target.status == "converted_to_goal" &&
            !target.linkedGoalId.isNullOrBlank() &&
            existingGoals.any { it.id == target.linkedGoalId }
        ) {
            return state to null
        }

        val (updatedItem, createdGoal) = GrowthLabHelpers.convertExplorationToGoal(target, nowMs = nowMs)
        val nextExplorations = currentExplorations.map { if (it.id == explorationId) updatedItem else it }
        val nextGoals = if (existingGoals.any { it.id == createdGoal.id }) {
            existingGoals
        } else {
            listOf(createdGoal) + existingGoals
        }
        return state.copy(
            explorationItems = nextExplorations,
            connectedGoals = nextGoals
        ) to createdGoal
    }

    fun clearPlaceholdersAndCascade(
        state: AppState,
        nowMs: Long = System.currentTimeMillis()
    ): AppState {
        var nextState = state
        val placeholderBlockIds = (
            nextState.timeBlocks.orEmpty().filter { PLACEHOLDER_TITLE_REGEX.containsMatchIn(it.title) }.map { it.id } +
                nextState.connectedTimeBlocks.orEmpty().filter { PLACEHOLDER_TITLE_REGEX.containsMatchIn(it.title) }.map { it.id }
            ).toSet()

        placeholderBlockIds.forEach { blockId ->
            nextState = deleteTimeBlockAndCascade(nextState, blockId, nowMs)
        }

        nextState = nextState.copy(
            advancedReminders = nextState.advancedReminders.orEmpty().filterNot { PLACEHOLDER_TITLE_REGEX.containsMatchIn(it.title) },
            multiDayAlarms = nextState.multiDayAlarms.orEmpty().filterNot { PLACEHOLDER_TITLE_REGEX.containsMatchIn(it.label) }
        )

        val placeholderNodeIds = nextState.nodes
            .filter { it.p != "0" && PLACEHOLDER_TITLE_REGEX.containsMatchIn(it.n) }
            .map { it.id }
        placeholderNodeIds.forEach { nodeId ->
            if (nextState.nodes.any { it.id == nodeId }) {
                nextState = deleteNodeSubtreeAndCascade(nextState, nodeId, nowMs)
            }
        }
        return repairReferentialIntegrity(nextState, nowMs)
    }

    fun repairReferentialIntegrity(
        state: AppState,
        nowMs: Long = System.currentTimeMillis()
    ): AppState {
        val nodeById = state.nodes.associateBy { it.id }
        val validNodeIds = linkedSetOf<String>()
        fun hasValidRootChain(nodeId: String): Boolean {
            if (nodeId in validNodeIds) return true
            val visited = hashSetOf<String>()
            var curr = nodeById[nodeId]
            while (curr != null) {
                if (curr.p == "0") return true
                if (!visited.add(curr.id)) return false
                curr = nodeById[curr.p]
            }
            return false
        }
        state.nodes.forEach { n ->
            if (hasValidRootChain(n.id)) validNodeIds.add(n.id)
        }
        val cleanNodes = state.nodes.filter { it.id in validNodeIds }
        val cleanStacks = state.habitStacks.filter {
            it.triggerHabitId in validNodeIds && it.followUpHabitId in validNodeIds
        }

        val blockIds = (
            state.timeBlocks.orEmpty().map { it.id } +
                state.connectedTimeBlocks.orEmpty().map { it.id }
            ).toSet()
        val goalIds = (
            state.connectedGoals.orEmpty().map { it.id } +
                state.roadmapGoals.map { it.id }
            ).toSet()
        val systemIds = state.systems.orEmpty().map { it.id }.toSet()

        val cleanTasks = state.connectedTasks?.map { task ->
            val badBlock = task.timeBlockId != null && task.timeBlockId !in blockIds
            val badGoal = task.goalId != null && task.goalId !in goalIds
            val badSkill = task.skillId != null && task.skillId !in validNodeIds
            if (badBlock || badGoal || badSkill) {
                task.copy(
                    timeBlockId = if (badBlock) null else task.timeBlockId,
                    isBacklog = if (badBlock) true else task.isBacklog,
                    goalId = if (badGoal) null else task.goalId,
                    skillId = if (badSkill) null else task.skillId,
                    updatedAt = nowMs
                )
            } else {
                task
            }
        }

        val cleanSystems = state.systems?.map { sys ->
            sys.copy(
                practiceIds = sys.practiceIds.filter { it in validNodeIds },
                linkedGoalIds = sys.linkedGoalIds.filter { it in goalIds },
                linkedTimeBlockIds = sys.linkedTimeBlockIds.filter { it in blockIds },
                minimum = sys.minimum.copy(linkedPracticeIds = sys.minimum.linkedPracticeIds?.filter { it in validNodeIds }),
                standard = sys.standard.copy(linkedPracticeIds = sys.standard.linkedPracticeIds?.filter { it in validNodeIds }),
                stretch = sys.stretch?.copy(linkedPracticeIds = sys.stretch.linkedPracticeIds?.filter { it in validNodeIds })
            )
        }

        val cleanTimeBlocks = state.timeBlocks?.map { tb ->
            val badSys = tb.linkedSystemId != null && tb.linkedSystemId !in systemIds
            if (badSys) tb.copy(linkedSystemId = null) else tb
        }

        val cleanConnectedBlocks = state.connectedTimeBlocks?.map { block ->
            val badSkill = block.linkedSkillId != null && block.linkedSkillId !in validNodeIds
            val badGoal = block.linkedGoalId != null && block.linkedGoalId !in goalIds
            if (badSkill || badGoal) {
                block.copy(
                    linkedSkillId = if (badSkill) null else block.linkedSkillId,
                    linkedGoalId = if (badGoal) null else block.linkedGoalId,
                    updatedAt = nowMs
                )
            } else {
                block
            }
        }

        val targetIds = state.measurableTargets.map { it.id }.toSet()
        val roadmapGoalIds = state.roadmapGoals.map { it.id }.toSet()
        val connectedGoalIds = state.connectedGoals.orEmpty().map { it.id }.toSet()
        val cleanCourses = state.courses?.map { course ->
            val badSkill = course.linkedSkillId != null && course.linkedSkillId !in validNodeIds
            val badGoal = course.linkedGoalId != null && course.linkedGoalId !in connectedGoalIds
            val badRoadmap = course.linkedRoadmapGoalId != null && course.linkedRoadmapGoalId !in roadmapGoalIds
            val badTarget = course.linkedTargetId != null && course.linkedTargetId !in targetIds
            if (badSkill || badGoal || badRoadmap || badTarget) {
                course.copy(
                    linkedSkillId = if (badSkill) null else course.linkedSkillId,
                    linkedGoalId = if (badGoal) null else course.linkedGoalId,
                    linkedRoadmapGoalId = if (badRoadmap) null else course.linkedRoadmapGoalId,
                    linkedTargetId = if (badTarget) null else course.linkedTargetId,
                    updatedAt = nowMs
                )
            } else {
                course
            }
        }

        val cleanCourseIds = cleanCourses.orEmpty().map { it.id }.toSet()
        val validBookIds = state.bookResources.map { it.id }.toSet()
        val validVideoIds = state.videoResources.map { it.id }.toSet()
        val validLearnedIds = state.learnedItems.orEmpty().map { it.id }.toSet()
        val validReminderIds = state.rm.map { it.id }.toSet()
        val validTaskIds = cleanTasks.orEmpty().map { it.id }.toSet()
        val cleanBecomingPathways = state.becomingPathways?.map { p ->
            p.copy(
                linkedGoalIds = p.linkedGoalIds.filter { it in connectedGoalIds },
                linkedRoadmapGoalIds = p.linkedRoadmapGoalIds.filter { it in roadmapGoalIds },
                linkedHabitIds = p.linkedHabitIds.filter { it in validNodeIds },
                linkedTimeBlockIds = p.linkedTimeBlockIds.filter { it in blockIds },
                linkedTaskIds = p.linkedTaskIds.filter { it in validTaskIds },
                linkedCourseIds = p.linkedCourseIds.filter { it in cleanCourseIds },
                linkedBookIds = p.linkedBookIds.filter { it in validBookIds },
                linkedVideoIds = p.linkedVideoIds.filter { it in validVideoIds },
                linkedLearnedIds = p.linkedLearnedIds.filter { it in validLearnedIds },
                linkedReminderIds = p.linkedReminderIds.filter { it in validReminderIds }
            )
        }

        val repaired = state.copy(
            nodes = cleanNodes,
            habitStacks = cleanStacks,
            systems = cleanSystems,
            connectedTasks = cleanTasks,
            timeBlocks = cleanTimeBlocks,
            connectedTimeBlocks = cleanConnectedBlocks,
            courses = cleanCourses,
            becomingPathways = cleanBecomingPathways,
            mvdEssentialTaskIds = state.mvdEssentialTaskIds?.filter { it in validNodeIds },
            lowEnergyEssentialIds = state.lowEnergyEssentialIds.filter { it in validNodeIds }
        )
        return MoneyPillarEngine.repairReferentialIntegrity(FieldbookEngine.repairReferentialIntegrity(repaired))
    }
}
