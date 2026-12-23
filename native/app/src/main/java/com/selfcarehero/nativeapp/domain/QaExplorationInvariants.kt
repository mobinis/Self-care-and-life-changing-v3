package com.selfcarehero.nativeapp.domain

import kotlinx.serialization.Serializable

/**
 * Pure state-invariant checks, deterministic PRNG, QA action safety guard, and
 * Gradle-derived device/viewport matrix definitions for Prompt 11.
 */
@Serializable
data class QaInvariantViolation(
    val code: String,
    val severity: String,
    val entityKind: String,
    val entityId: String,
    val detail: String
)

@Serializable
data class QaDeviceProfile(
    val id: String,
    val label: String,
    val widthDp: Int,
    val heightDp: Int,
    val densityDpi: Int,
    val category: String,
    val supportedInCi: Boolean,
    val notes: String
)

object QaExplorationInvariants {

    const val QA_FIXTURE_PREFIX = "QA_FX_"

    // Derived directly from native/app/build.gradle.kts
    const val APP_ID = "io.github.mobinis.cairn"
    const val MIN_SDK = 26
    const val TARGET_SDK = 36
    const val COMPILE_SDK = 36
    const val VERSION_NAME = "3.6.0"
    const val VERSION_CODE = 37
    val CI_API_LEVELS: List<Int> = listOf(26, 34, 35)
    val UNSUPPORTED_CI_API_LEVELS: List<Int> = listOf(36)

    val DESTRUCTIVE_ACTION_VERBS: List<String> = listOf(
        "delete",
        "remove",
        "wipe",
        "factory reset",
        "reset all",
        "clear all",
        "erase",
        "uninstall",
        "revoke",
        "purge"
    )

    val REQUIRED_VIEWPORT_PROFILES: List<QaDeviceProfile> = listOf(
        QaDeviceProfile(
            id = "phone_narrow_360",
            label = "Narrow Phone (360dp)",
            widthDp = 360,
            heightDp = 800,
            densityDpi = 320,
            category = "narrow_phone",
            supportedInCi = true,
            notes = "Executed via wm size sweep inside emulator-app-exploration."
        ),
        QaDeviceProfile(
            id = "phone_common_390",
            label = "Common Phone (390dp)",
            widthDp = 390,
            heightDp = 844,
            densityDpi = 420,
            category = "common_phone",
            supportedInCi = true,
            notes = "Executed via wm size sweep inside emulator-app-exploration."
        ),
        QaDeviceProfile(
            id = "phone_large_412",
            label = "Large Phone (412dp)",
            widthDp = 412,
            heightDp = 915,
            densityDpi = 420,
            category = "large_phone",
            supportedInCi = true,
            notes = "Native CI pixel_6 AVD profile."
        ),
        QaDeviceProfile(
            id = "tablet_expanded_840",
            label = "Tablet / Expanded (840dp)",
            widthDp = 840,
            heightDp = 1280,
            densityDpi = 240,
            category = "tablet_expanded",
            supportedInCi = true,
            notes = "Executed via wm size sweep inside emulator-app-exploration."
        )
    )

    private val HH_MM_REGEX = Regex("^([01]\\d|2[0-3]):([0-5]\\d)$")

    /**
     * QA action safety guard: destructive actions are permitted ONLY on records
     * created by the test (carrying the `QA_FX_` prefix). Real user data is protected.
     */
    fun isDestructiveActionAllowed(
        actionLabel: String,
        targetLabel: String,
        targetIsQaOwned: Boolean = false
    ): Boolean {
        val normAction = actionLabel.trim().lowercase()
        val isDestructive = DESTRUCTIVE_ACTION_VERBS.any { verb -> normAction.contains(verb) }
        if (!isDestructive) return true
        if (targetIsQaOwned) return true
        return targetLabel.trim().startsWith(QA_FIXTURE_PREFIX)
    }

    /**
     * Checks real AppState invariants after exploratory actions:
     * - Unique non-blank IDs across timeBlocks, roadmapGoals, courses, curated resources & packs
     * - Valid references (researchPack -> resourceId, connectedTimeBlock -> goalId/taskId)
     * - Valid time ranges & positive durations
     * - Safe lock state (enabled PIN lock must carry a non-blank pinHash)
     * - Safe coin & XP pacing caps
     */
    fun checkAppStateInvariants(state: AppState): List<QaInvariantViolation> {
        val violations = mutableListOf<QaInvariantViolation>()

        collectUniqueIds(state.timeBlocks.orEmpty().map { it.id }, "time_block", violations)
        val goalIds = collectUniqueIds(state.roadmapGoals.map { it.id }, "roadmap_goal", violations)
        collectUniqueIds(state.courses.orEmpty().map { it.id }, "course", violations)
        val connectedGoalIds = collectUniqueIds(state.connectedGoals.orEmpty().map { it.id }, "connected_goal", violations)
        val connectedTaskIds = collectUniqueIds(state.connectedTasks.orEmpty().map { it.id }, "connected_task", violations)
        collectUniqueIds(state.connectedTimeBlocks.orEmpty().map { it.id }, "connected_time_block", violations)

        val curatedResources = state.curatedLibrary?.resources.orEmpty()
        val curatedResourceIds = collectUniqueIds(curatedResources.map { it.id }, "curated_resource", violations)
        val deletedIds = state.curatedLibrary?.deletedArchive.orEmpty().map { it.id }.toSet()
        val packs = state.curatedLibrary?.researchPacks.orEmpty()
        collectUniqueIds(packs.map { it.id }, "research_pack", violations)

        // Valid time ranges & durations on TimeBlockTask
        for (block in state.timeBlocks.orEmpty()) {
            if (block.estimatedDurationMinutes <= 0) {
                violations += QaInvariantViolation(
                    code = "invalid_duration",
                    severity = "high",
                    entityKind = "time_block",
                    entityId = block.id,
                    detail = "estimatedDurationMinutes=${block.estimatedDurationMinutes} must be > 0."
                )
            }
            if (block.actualDurationMinutes < 0) {
                violations += QaInvariantViolation(
                    code = "invalid_actual_duration",
                    severity = "high",
                    entityKind = "time_block",
                    entityId = block.id,
                    detail = "actualDurationMinutes=${block.actualDurationMinutes} must be >= 0."
                )
            }
            val startMin = parseMinutes(block.scheduledTime)
            if (block.scheduledTime.isNotBlank() && startMin == null) {
                violations += QaInvariantViolation(
                    code = "invalid_time_format",
                    severity = "medium",
                    entityKind = "time_block",
                    entityId = block.id,
                    detail = "Invalid scheduledTime '${block.scheduledTime}'."
                )
            }
            val endMin = parseMinutes(block.plannedEndTime)
            if (!block.plannedEndTime.isNullOrBlank() && endMin == null) {
                violations += QaInvariantViolation(
                    code = "invalid_end_time_format",
                    severity = "medium",
                    entityKind = "time_block",
                    entityId = block.id,
                    detail = "Invalid plannedEndTime '${block.plannedEndTime}'."
                )
            }
            if (startMin != null && endMin != null && startMin == endMin) {
                violations += QaInvariantViolation(
                    code = "zero_length_time_range",
                    severity = "medium",
                    entityKind = "time_block",
                    entityId = block.id,
                    detail = "Identical start and end time '${block.scheduledTime}'."
                )
            }
        }

        // Consistent task/goal links on ConnectedTimeBlock
        for (cb in state.connectedTimeBlocks.orEmpty()) {
            val linkedGoal = cb.linkedGoalId?.trim().orEmpty()
            if (linkedGoal.isNotEmpty() && (goalIds.isNotEmpty() || connectedGoalIds.isNotEmpty())) {
                if (linkedGoal !in goalIds && linkedGoal !in connectedGoalIds) {
                    violations += QaInvariantViolation(
                        code = "dangling_goal_ref",
                        severity = "medium",
                        entityKind = "connected_time_block",
                        entityId = cb.id,
                        detail = "References missing goal '$linkedGoal'."
                    )
                }
            }
            val linkedEntity = cb.linkedEntityId?.trim().orEmpty()
            if (cb.linkedEntityType == "task" && linkedEntity.isNotEmpty() && connectedTaskIds.isNotEmpty() && linkedEntity !in connectedTaskIds) {
                violations += QaInvariantViolation(
                    code = "dangling_task_ref",
                    severity = "medium",
                    entityKind = "connected_time_block",
                    entityId = cb.id,
                    detail = "References missing task '$linkedEntity'."
                )
            }
        }

        // Research pack reference integrity
        for (pack in packs) {
            for (ref in pack.references) {
                val rid = ref.resourceId.trim()
                if (rid.isNotEmpty() && rid !in curatedResourceIds && rid !in deletedIds) {
                    violations += QaInvariantViolation(
                        code = "dangling_resource_ref",
                        severity = "medium",
                        entityKind = "research_pack",
                        entityId = pack.id,
                        detail = "Pack '${pack.id}' references missing resource '$rid'."
                    )
                }
            }
        }

        // Safe lock state (enabled PIN lock without hash is a fail-open defect)
        if (state.pinLockEnabled && state.pinHash.isBlank()) {
            violations += QaInvariantViolation(
                code = "pin_enabled_without_hash",
                severity = "high",
                entityKind = "app_state",
                entityId = "pinLockEnabled",
                detail = "pinLockEnabled is true while pinHash is blank."
            )
        }

        if (state.coins < 0) {
            violations += QaInvariantViolation(
                code = "negative_coins",
                severity = "high",
                entityKind = "app_state",
                entityId = "coins",
                detail = "Negative coin balance: ${state.coins}."
            )
        }

        val softCap = state.dailyXpSoftCap
        val hardCap = state.dailyXpHardCap
        if (softCap != null && hardCap != null && softCap > hardCap) {
            violations += QaInvariantViolation(
                code = "inverted_xp_caps",
                severity = "medium",
                entityKind = "app_state",
                entityId = "xp_caps",
                detail = "dailyXpSoftCap ($softCap) exceeds dailyXpHardCap ($hardCap)."
            )
        }

        return violations
    }

    private fun parseMinutes(raw: String?): Int? {
        if (raw.isNullOrBlank()) return null
        val match = HH_MM_REGEX.matchEntire(raw.trim()) ?: return null
        return match.groupValues[1].toInt() * 60 + match.groupValues[2].toInt()
    }

    private fun collectUniqueIds(
        ids: List<String>,
        entityKind: String,
        out: MutableList<QaInvariantViolation>
    ): Set<String> {
        val seen = mutableSetOf<String>()
        val reported = mutableSetOf<String>()
        for (raw in ids) {
            val id = raw.trim()
            if (id.isEmpty()) {
                out += QaInvariantViolation(
                    code = "blank_id",
                    severity = "high",
                    entityKind = entityKind,
                    entityId = "",
                    detail = "$entityKind record has blank ID."
                )
                continue
            }
            if (!seen.add(id) && reported.add(id)) {
                out += QaInvariantViolation(
                    code = "duplicate_id",
                    severity = "high",
                    entityKind = entityKind,
                    entityId = id,
                    detail = "Duplicate $entityKind ID '$id'."
                )
            }
        }
        return seen
    }
}
