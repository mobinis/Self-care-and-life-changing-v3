package com.selfcarehero.nativeapp.ui

import com.selfcarehero.nativeapp.domain.DateTimeUtils
import com.selfcarehero.nativeapp.domain.DietaryPreference
import com.selfcarehero.nativeapp.domain.GamificationAndRewardEngine
import com.selfcarehero.nativeapp.domain.JournalEntityLink
import com.selfcarehero.nativeapp.domain.JournalEntryType
import com.selfcarehero.nativeapp.domain.LifeAtlasCatalog
import com.selfcarehero.nativeapp.domain.LifeAtlasEngine
import com.selfcarehero.nativeapp.domain.LifeAtlasItem
import com.selfcarehero.nativeapp.domain.LifeCadence
import com.selfcarehero.nativeapp.domain.LifeDirection
import com.selfcarehero.nativeapp.domain.LifePriority
import com.selfcarehero.nativeapp.domain.LifeRealm
import com.selfcarehero.nativeapp.domain.LifeTrackerType
import com.selfcarehero.nativeapp.domain.MealRecommendation
import com.selfcarehero.nativeapp.domain.QuickCreateBlockInput
import com.selfcarehero.nativeapp.domain.QuickPlacement
import com.selfcarehero.nativeapp.domain.RewardActionKind
import com.selfcarehero.nativeapp.domain.WellnessAndNutritionEngine
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject

/**
 * ViewModel actions for Cairn's Unified Life Atlas hub.
 * All mutations flow through SanctuaryViewModel.updateState into AppState (Room v5 JSON blob),
 * preserving existing backup/restore, XP daily pacing, and cross-hub synergy.
 */
fun SanctuaryViewModel.saveLifeAtlasItem(
    existingId: String? = null,
    title: String,
    realm: LifeRealm,
    trackerType: LifeTrackerType,
    cadence: LifeCadence,
    cadenceDays: Int = cadence.defaultDays,
    unit: String = "",
    step: Double = 1.0,
    targetValue: Double? = null,
    direction: LifeDirection = LifeDirection.HIGHER_BETTER,
    priority: LifePriority = LifePriority.ACTIVE,
    tags: List<String> = emptyList(),
    note: String = "",
    pinned: Boolean = false,
    linkedNodeId: String? = null,
    linkedGoalId: String? = null,
    linkedResourceId: String? = null
) {
    val cleanTitle = LifeAtlasEngine.sanitizeTitle(title)
    if (cleanTitle.isBlank()) {
        showToast("Give this tracker a title first")
        return
    }
    val today = DateTimeUtils.todayStr()
    val nowMs = System.currentTimeMillis()
    updateState(
        toast = if (existingId == null) "Added '$cleanTitle' to Life Atlas" else "Updated '$cleanTitle'"
    ) { state ->
        val existingList = state.lifeAtlasItems.orEmpty()
        val existing = existingId?.let { id -> existingList.firstOrNull { it.id == id } }
        val nextList = if (existing != null) {
            val cleanDays = when (cadence) {
                LifeCadence.ANYTIME -> 0
                LifeCadence.CUSTOM_DAYS -> cadenceDays.coerceIn(1, 3650)
                else -> cadence.defaultDays
            }
            val updated = existing.copy(
                title = cleanTitle,
                realm = realm.id,
                trackerType = trackerType.id,
                cadence = cadence.id,
                cadenceDays = cleanDays,
                unit = LifeAtlasEngine.sanitizeUnit(unit),
                step = LifeAtlasEngine.safeFinite(step, 1.0).let { if (it <= 0.0) 1.0 else it },
                targetValue = targetValue?.takeIf { it.isFinite() },
                direction = direction.id,
                priority = priority.id,
                tags = LifeAtlasEngine.sanitizeTags(tags),
                note = LifeAtlasEngine.sanitizeNote(note),
                pinned = pinned,
                linkedNodeId = linkedNodeId?.takeIf { it.isNotBlank() },
                linkedGoalId = linkedGoalId?.takeIf { it.isNotBlank() },
                linkedResourceId = linkedResourceId?.takeIf { it.isNotBlank() },
                updatedAtMs = nowMs
            )
            existingList.map { if (it.id == existing.id) updated else it }
        } else {
            val created = LifeAtlasEngine.createItem(
                id = DateTimeUtils.nextUniqueId("atlas_custom", nowMs),
                title = cleanTitle,
                realm = realm,
                trackerType = trackerType,
                cadence = cadence,
                cadenceDays = cadenceDays,
                unit = unit,
                step = step,
                targetValue = targetValue,
                direction = direction,
                priority = priority,
                tags = tags,
                note = note,
                pinned = pinned,
                linkedNodeId = linkedNodeId,
                linkedGoalId = linkedGoalId,
                linkedResourceId = linkedResourceId,
                todayStr = today,
                nowMs = nowMs
            )
            listOf(created) + existingList
        }
        state.copy(lifeAtlasItems = nextList)
    }
}

fun SanctuaryViewModel.installLifeAtlasBlueprint(blueprintId: String) {
    val bp = LifeAtlasCatalog.blueprintById(blueprintId) ?: return
    val today = DateTimeUtils.todayStr()
    val nowMs = System.currentTimeMillis()
    updateState(toast = "Added '${bp.title}' to Life Atlas") { state ->
        val existing = state.lifeAtlasItems.orEmpty()
        val created = LifeAtlasEngine.instantiateBlueprint(bp, existing, today, nowMs)
            ?: return@updateState state
        state.copy(lifeAtlasItems = listOf(created) + existing)
    }
}

fun SanctuaryViewModel.installLifeAtlasStarterPack(packId: String) {
    val pack = LifeAtlasCatalog.starterPacks.firstOrNull { it.id == packId } ?: return
    val today = DateTimeUtils.todayStr()
    val nowMs = System.currentTimeMillis()
    updateState(toast = "Installed '${pack.title}' pack") { state ->
        val existing = state.lifeAtlasItems.orEmpty()
        val added = LifeAtlasEngine.installStarterPack(pack, existing, today, nowMs)
        if (added.isEmpty()) state else state.copy(lifeAtlasItems = added + existing)
    }
}

fun SanctuaryViewModel.logLifeAtlasProgress(
    itemId: String,
    delta: Double? = null,
    exactValue: Double? = null,
    rating: Int? = null,
    note: String = ""
) {
    val today = DateTimeUtils.todayStr()
    val nowMs = System.currentTimeMillis()
    var toastText: String? = null
    updateState(
        onCommitted = { _, _ -> toastText?.let { showToast(it) } }
    ) { state ->
        val items = state.lifeAtlasItems.orEmpty()
        val logs = state.lifeAtlasLogs.orEmpty()
        val target = items.firstOrNull { it.id == itemId } ?: return@updateState state
        val outcome = LifeAtlasEngine.logProgress(
            items = items,
            logs = logs,
            itemId = itemId,
            todayStr = today,
            nowMs = nowMs,
            delta = delta,
            exactValue = exactValue,
            rating = rating,
            note = note
        ) ?: return@updateState state

        val updatedBase = state.copy(
            lifeAtlasItems = outcome.updatedItems,
            lifeAtlasLogs = outcome.updatedLogs
        )
        val reward = GamificationAndRewardEngine.evaluateAndApplyReward(
            state = updatedBase,
            kind = RewardActionKind.TARGET_PROGRESS,
            rawXp = 10,
            rawCoins = 1,
            eventNodeId = "life_atlas_$itemId",
            idempotencyKey = "life_atlas_${itemId}_$today",
            todayStr = today,
            nowMs = nowMs
        )
        val xpSuffix = if (reward.xpAwarded > 0) " (+${reward.xpAwarded} XP)" else ""
        toastText = "Logged '${target.title}'$xpSuffix"
        reward.nextState
    }
}

fun SanctuaryViewModel.quickLogAtlasBlueprint(
    blueprintId: String,
    delta: Double? = null,
    exactValue: Double? = null,
    note: String = ""
) {
    val bp = LifeAtlasCatalog.blueprintById(blueprintId) ?: return
    val today = DateTimeUtils.todayStr()
    val nowMs = System.currentTimeMillis()
    updateState(toast = "Logged ${bp.title}") { state ->
        val existing = state.lifeAtlasItems.orEmpty()
        val targetItem = existing.firstOrNull { !it.archived && it.blueprintId == blueprintId }
            ?: LifeAtlasEngine.instantiateBlueprint(bp, existing, today, nowMs)
            ?: existing.firstOrNull { !it.archived && it.title.equals(bp.title, ignoreCase = true) }
        val itemsWithTarget = if (targetItem == null) {
            existing
        } else if (existing.any { it.id == targetItem.id }) {
            existing
        } else {
            listOf(targetItem) + existing
        }
        val itemId = targetItem?.id ?: return@updateState state
        val outcome = LifeAtlasEngine.logProgress(
            items = itemsWithTarget,
            logs = state.lifeAtlasLogs.orEmpty(),
            itemId = itemId,
            todayStr = today,
            nowMs = nowMs,
            delta = delta,
            exactValue = exactValue,
            note = note
        ) ?: return@updateState state.copy(lifeAtlasItems = itemsWithTarget)

        val updatedBase = state.copy(
            lifeAtlasItems = outcome.updatedItems,
            lifeAtlasLogs = outcome.updatedLogs
        )
        GamificationAndRewardEngine.evaluateAndApplyReward(
            state = updatedBase,
            kind = RewardActionKind.TARGET_PROGRESS,
            rawXp = 8,
            rawCoins = 1,
            eventNodeId = "life_atlas_$itemId",
            idempotencyKey = "life_atlas_${itemId}_$today",
            todayStr = today,
            nowMs = nowMs
        ).nextState
    }
}

fun SanctuaryViewModel.setDietaryPreference(prefId: String) {
    val pref = DietaryPreference.fromId(prefId)
    updateState(toast = "Nutrition focus set to ${pref.label}") { state ->
        val nextSettings = buildJsonObject {
            state.userSettings?.forEach { (k, v) ->
                if (k != "dietaryPreference") put(k, v)
            }
            put("dietaryPreference", JsonPrimitive(pref.id))
        }
        state.copy(userSettings = nextSettings)
    }
}

fun SanctuaryViewModel.logMealFuelBoost(meal: MealRecommendation) {
    val today = DateTimeUtils.todayStr()
    val nowMs = System.currentTimeMillis()
    updateState(toast = "Logged '${meal.title}' to Daily Fuel") { state ->
        var workingItems = state.lifeAtlasItems.orEmpty()
        var workingLogs = state.lifeAtlasLogs.orEmpty()

        fun applyBlueprintDelta(bpId: String, amount: Double, suffix: Int) {
            if (amount <= 0.0) return
            val bp = LifeAtlasCatalog.blueprintById(bpId) ?: return
            val existingItem = workingItems.firstOrNull { !it.archived && it.blueprintId == bpId }
                ?: LifeAtlasEngine.instantiateBlueprint(bp, workingItems, today, nowMs + suffix, idSuffix = suffix)
                ?: workingItems.firstOrNull { !it.archived && it.title.equals(bp.title, ignoreCase = true) }
                ?: return
            val itemList = if (workingItems.any { it.id == existingItem.id }) {
                workingItems
            } else {
                listOf(existingItem) + workingItems
            }
            val outcome = LifeAtlasEngine.logProgress(
                items = itemList,
                logs = workingLogs,
                itemId = existingItem.id,
                todayStr = today,
                nowMs = nowMs + suffix,
                delta = amount,
                note = meal.title
            )
            if (outcome != null) {
                workingItems = outcome.updatedItems
                workingLogs = outcome.updatedLogs
            } else {
                workingItems = itemList
            }
        }

        applyBlueprintDelta(WellnessAndNutritionEngine.BP_PROTEIN, meal.proteinG, 1)
        applyBlueprintDelta(WellnessAndNutritionEngine.BP_PRODUCE, meal.produceServings, 2)
        applyBlueprintDelta(WellnessAndNutritionEngine.BP_WATER, meal.waterGlasses, 3)

        val updatedBase = state.copy(
            lifeAtlasItems = workingItems,
            lifeAtlasLogs = workingLogs
        )
        GamificationAndRewardEngine.evaluateAndApplyReward(
            state = updatedBase,
            kind = RewardActionKind.TARGET_PROGRESS,
            rawXp = 12,
            rawCoins = 1,
            eventNodeId = "meal_${meal.id}",
            idempotencyKey = "meal_${meal.id}_$today",
            todayStr = today,
            nowMs = nowMs
        ).nextState
    }
}

fun SanctuaryViewModel.deleteLifeAtlasEntry(entryId: String) {
    updateState(toast = "Removed log entry") { state ->
        state.copy(lifeAtlasLogs = state.lifeAtlasLogs.orEmpty().filterNot { it.id == entryId })
    }
}

fun SanctuaryViewModel.toggleLifeAtlasPinned(itemId: String) {
    val nowMs = System.currentTimeMillis()
    var toastText: String? = null
    updateState(
        onCommitted = { _, _ -> toastText?.let { showToast(it) } }
    ) { state ->
        val items = state.lifeAtlasItems.orEmpty()
        val target = items.firstOrNull { it.id == itemId } ?: return@updateState state
        val nextPinned = !target.pinned
        toastText = if (nextPinned) "Pinned '${target.title}'" else "Unpinned '${target.title}'"
        state.copy(
            lifeAtlasItems = items.map {
                if (it.id == itemId) it.copy(pinned = nextPinned, updatedAtMs = nowMs) else it
            }
        )
    }
}

fun SanctuaryViewModel.setLifeAtlasArchived(itemId: String, archived: Boolean) {
    val nowMs = System.currentTimeMillis()
    updateState(toast = if (archived) "Archived tracker" else "Restored tracker") { state ->
        state.copy(
            lifeAtlasItems = state.lifeAtlasItems.orEmpty().map {
                if (it.id == itemId) it.copy(archived = archived, updatedAtMs = nowMs) else it
            }
        )
    }
}

fun SanctuaryViewModel.deleteLifeAtlasItem(itemId: String) {
    updateState(toast = "Deleted tracker and its log history") { state ->
        state.copy(
            lifeAtlasItems = state.lifeAtlasItems.orEmpty().filterNot { it.id == itemId },
            lifeAtlasLogs = state.lifeAtlasLogs.orEmpty().filterNot { it.itemId == itemId }
        )
    }
}

fun SanctuaryViewModel.scheduleLifeAtlasTimeBlock(
    item: LifeAtlasItem,
    durationMinutes: Int = 30
) {
    val realm = LifeAtlasEngine.resolveRealm(item.realm)
    val linkedType = when {
        !item.linkedGoalId.isNullOrBlank() -> "goal"
        !item.linkedNodeId.isNullOrBlank() -> "skill"
        else -> "life_atlas"
    }
    val linkedId = item.linkedGoalId ?: item.linkedNodeId ?: item.id
    quickCreateTimeBlock(
        QuickCreateBlockInput(
            title = item.title,
            date = DateTimeUtils.todayStr(),
            durationMinutes = durationMinutes.coerceIn(10, 240),
            placement = QuickPlacement.UNSCHEDULED,
            category = realm.shortLabel.lowercase(),
            notes = item.note.ifBlank { "Scheduled from Life Atlas (${realm.label})" },
            linkedEntityType = linkedType,
            linkedEntityId = linkedId
        )
    )
}

fun SanctuaryViewModel.openJournalForLifeAtlasItem(item: LifeAtlasItem) {
    val realm = LifeAtlasEngine.resolveRealm(item.realm)
    openJournalWithLink(
        link = JournalEntityLink(
            targetType = if (!item.linkedGoalId.isNullOrBlank()) "goal" else "domain",
            targetId = item.linkedGoalId ?: item.linkedNodeId ?: item.id,
            labelSnapshot = "${item.title} (${realm.shortLabel})"
        ),
        entryType = if (realm == LifeRealm.KNOWLEDGE_IDEAS || realm == LifeRealm.SKILLS_MASTERY) {
            JournalEntryType.STUDY_NOTE.id
        } else {
            JournalEntryType.DAILY_REFLECTION.id
        }
    )
}
