package com.selfcarehero.nativeapp.ui

import com.selfcarehero.nativeapp.domain.DateTimeUtils
import com.selfcarehero.nativeapp.domain.FieldbookCollection
import com.selfcarehero.nativeapp.domain.FieldbookCreationDraft
import com.selfcarehero.nativeapp.domain.FieldbookDecisionBlock
import com.selfcarehero.nativeapp.domain.FieldbookEngine
import com.selfcarehero.nativeapp.domain.FieldbookGuide
import com.selfcarehero.nativeapp.domain.FieldbookLayoutModes
import com.selfcarehero.nativeapp.domain.FieldbookPreferences
import com.selfcarehero.nativeapp.domain.FieldbookSkillPathBlock
import com.selfcarehero.nativeapp.domain.FieldbookSortModes
import com.selfcarehero.nativeapp.domain.FieldbookUseLog
import com.selfcarehero.nativeapp.domain.JournalEntityLink
import com.selfcarehero.nativeapp.domain.JournalEntryType
import com.selfcarehero.nativeapp.domain.LearnedItem
import com.selfcarehero.nativeapp.domain.QuickCreateBlockInput
import com.selfcarehero.nativeapp.domain.QuickPlacement
import com.selfcarehero.nativeapp.domain.StudyTopic
import com.selfcarehero.nativeapp.domain.TimeBlockLifecycleEngine
import com.selfcarehero.nativeapp.domain.TimeBlockingEngine

fun SanctuaryViewModel.openFieldbook(guideId: String? = null) {
    ensureFieldbookInitializedIfNeeded()
    _activeFieldbookGuideId.value = guideId
    savedStateHandle["activeFieldbookGuideId"] = guideId
    _fieldbookOpen.value = true
    savedStateHandle["fieldbookOpen"] = true
}

fun SanctuaryViewModel.closeFieldbook() {
    _fieldbookStepSessionGuideId.value = null
    _fieldbookStepSessionTimeBlockId.value = null
    savedStateHandle["fieldbookStepSessionGuideId"] = null
    savedStateHandle["fieldbookStepSessionBlockId"] = null
    _activeFieldbookGuideId.value = null
    savedStateHandle["activeFieldbookGuideId"] = null
    _fieldbookOpen.value = false
    savedStateHandle["fieldbookOpen"] = false
}

fun SanctuaryViewModel.selectFieldbookGuide(guideId: String?) {
    _activeFieldbookGuideId.value = guideId
    savedStateHandle["activeFieldbookGuideId"] = guideId
    if (!guideId.isNullOrBlank()) {
        updateState(rescheduleAlarms = false) { s ->
            val prefs = s.fieldbookPreferences ?: FieldbookPreferences()
            val nextRecent = (listOf(guideId) + prefs.recentGuideIds.filterNot { it == guideId }).take(8)
            s.copy(fieldbookPreferences = prefs.copy(recentGuideIds = nextRecent))
        }
    }
}

fun SanctuaryViewModel.startFieldbookStepMode(
    guideId: String,
    linkedTimeBlockId: String? = null
) {
    ensureFieldbookInitializedIfNeeded()
    _fieldbookOpen.value = true
    savedStateHandle["fieldbookOpen"] = true
    _activeFieldbookGuideId.value = guideId
    savedStateHandle["activeFieldbookGuideId"] = guideId
    _fieldbookStepSessionGuideId.value = guideId
    savedStateHandle["fieldbookStepSessionGuideId"] = guideId
    _fieldbookStepSessionTimeBlockId.value = linkedTimeBlockId
    savedStateHandle["fieldbookStepSessionBlockId"] = linkedTimeBlockId

    val nowMs = System.currentTimeMillis()
    updateState(rescheduleAlarms = false) { s ->
        val nextGuides = s.fieldbookGuides.orEmpty().map { g ->
            if (g.id == guideId) g.copy(inProgressStepMode = true, updatedAtMs = nowMs) else g
        }
        val prefs = s.fieldbookPreferences ?: FieldbookPreferences()
        val nextRecent = (listOf(guideId) + prefs.recentGuideIds.filterNot { it == guideId }).take(8)
        s.copy(
            fieldbookGuides = nextGuides,
            fieldbookPreferences = prefs.copy(recentGuideIds = nextRecent)
        )
    }
}

fun SanctuaryViewModel.updateFieldbookStepProgress(guideId: String, stepIndex: Int, keepInProgress: Boolean = true) {
    updateState(rescheduleAlarms = false) { s ->
        val nextGuides = s.fieldbookGuides.orEmpty().map { g ->
            if (g.id == guideId) {
                g.copy(
                    lastStepIndex = stepIndex.coerceAtLeast(0),
                    inProgressStepMode = keepInProgress
                )
            } else g
        }
        s.copy(fieldbookGuides = nextGuides)
    }
}

fun SanctuaryViewModel.exitFieldbookStepMode(pauseForLater: Boolean = true) {
    val gId = _fieldbookStepSessionGuideId.value
    _fieldbookStepSessionGuideId.value = null
    _fieldbookStepSessionTimeBlockId.value = null
    savedStateHandle["fieldbookStepSessionGuideId"] = null
    savedStateHandle["fieldbookStepSessionBlockId"] = null
    if (!gId.isNullOrBlank() && !pauseForLater) {
        updateState(rescheduleAlarms = false) { s ->
            val nextGuides = s.fieldbookGuides.orEmpty().map { g ->
                if (g.id == gId) g.copy(inProgressStepMode = false, lastStepIndex = 0) else g
            }
            s.copy(fieldbookGuides = nextGuides)
        }
    }
}

fun SanctuaryViewModel.ensureFieldbookInitializedIfNeeded() {
    val cur = appState.value
    if (cur.fieldbookGuides != null) return
    val prefs = cur.fieldbookPreferences ?: FieldbookPreferences()
    if (prefs.starterDismissed) return
    val nowMs = System.currentTimeMillis()
    val today = DateTimeUtils.todayStr()
    updateState(rescheduleAlarms = false) { s ->
        if (s.fieldbookGuides != null) return@updateState s
        val existingCols = s.fieldbookCollections ?: FieldbookEngine.initialCollections(nowMs)
        s.copy(
            fieldbookCollections = existingCols,
            fieldbookGuides = FieldbookEngine.initialStarterGuides(today, nowMs)
        )
    }
}

fun SanctuaryViewModel.dismissFieldbookSampleGuides() {
    updateState(rescheduleAlarms = false, toast = "Starter guides cleared") { s ->
        val remaining = s.fieldbookGuides.orEmpty().filterNot { it.isSampleStarter }
        val prefs = (s.fieldbookPreferences ?: FieldbookPreferences()).copy(starterDismissed = true)
        s.copy(fieldbookGuides = remaining, fieldbookPreferences = prefs)
    }
}

fun SanctuaryViewModel.setFieldbookLayoutMode(mode: String) {
    val safeMode = when (mode) {
        FieldbookLayoutModes.COMPACT_GRID, FieldbookLayoutModes.VISUAL_SHELF -> mode
        else -> FieldbookLayoutModes.LIST
    }
    updateState(rescheduleAlarms = false) { s ->
        val prefs = s.fieldbookPreferences ?: FieldbookPreferences()
        s.copy(fieldbookPreferences = prefs.copy(layoutMode = safeMode))
    }
}

fun SanctuaryViewModel.setFieldbookSortBy(sortBy: String) {
    val safeSort = when (sortBy) {
        FieldbookSortModes.USED, FieldbookSortModes.CREATED, FieldbookSortModes.TITLE -> sortBy
        else -> FieldbookSortModes.EDITED
    }
    updateState(rescheduleAlarms = false) { s ->
        val prefs = s.fieldbookPreferences ?: FieldbookPreferences()
        s.copy(fieldbookPreferences = prefs.copy(sortBy = safeSort))
    }
}

fun SanctuaryViewModel.setFieldbookShowRecentShelf(show: Boolean) {
    updateState(rescheduleAlarms = false) { s ->
        val prefs = s.fieldbookPreferences ?: FieldbookPreferences()
        s.copy(fieldbookPreferences = prefs.copy(showRecentShelf = show))
    }
}

fun SanctuaryViewModel.setFieldbookShowLearningDigest(show: Boolean) {
    updateState(rescheduleAlarms = false) { s ->
        val prefs = s.fieldbookPreferences ?: FieldbookPreferences()
        s.copy(fieldbookPreferences = prefs.copy(showLearningDigest = show))
    }
}

fun SanctuaryViewModel.moveFieldbookPurposeOrder(purposeId: String, delta: Int) {
    updateState(rescheduleAlarms = false) { s ->
        val prefs = s.fieldbookPreferences ?: FieldbookPreferences()
        val ordered = FieldbookEngine.orderedPurposes(prefs).map { it.id }.toMutableList()
        val idx = ordered.indexOf(purposeId)
        val targetIdx = idx + delta
        if (idx in ordered.indices && targetIdx in ordered.indices) {
            val tmp = ordered[idx]
            ordered[idx] = ordered[targetIdx]
            ordered[targetIdx] = tmp
        }
        s.copy(fieldbookPreferences = prefs.copy(purposeOrder = ordered))
    }
}

fun SanctuaryViewModel.saveFieldbookCreationDraft(draft: FieldbookCreationDraft?) {
    updateState(rescheduleAlarms = false) { s ->
        val prefs = s.fieldbookPreferences ?: FieldbookPreferences()
        s.copy(fieldbookPreferences = prefs.copy(creationDraft = draft))
    }
}

fun SanctuaryViewModel.upsertFieldbookGuide(
    guide: FieldbookGuide,
    revisionNote: String = "Edited"
): String {
    val nowMs = System.currentTimeMillis()
    val today = DateTimeUtils.todayStr()
    val cleanId = guide.id.ifBlank { DateTimeUtils.nextUniqueId("fb", nowMs) }
    val normalizedDue = if (guide.reminder.mode == "none") {
        null
    } else {
        guide.reminder.nextDueDate ?: FieldbookEngine.computeNextDueDate(guide.reminder, today)
    }

    updateState(rescheduleAlarms = false, toast = "Saved '${guide.title.ifBlank { "Guide" }}'") { s ->
        val existingList = s.fieldbookGuides.orEmpty()
        val prev = existingList.firstOrNull { it.id == cleanId }

        val safeLinkedGuides = guide.linkedGuideIds.filter { childId ->
            FieldbookEngine.canLinkChildGuide(existingList, cleanId, childId)
        }
        val safeSteps = guide.steps.map { st ->
            val sid = st.subGuideId?.takeIf { FieldbookEngine.canLinkChildGuide(existingList, cleanId, it) }
            st.copy(subGuideId = sid)
        }

        val revisions = if (prev != null) {
            FieldbookEngine.recordRevision(prev, revisionNote, nowMs)
        } else {
            guide.revisions
        }

        val finalGuide = guide.copy(
            id = cleanId,
            title = guide.title.trim().ifBlank { "Untitled Guide" },
            linkedGuideIds = safeLinkedGuides,
            steps = safeSteps,
            isSampleStarter = false,
            reminder = guide.reminder.copy(nextDueDate = normalizedDue),
            revisions = revisions,
            createdAtMs = prev?.createdAtMs ?: guide.createdAtMs.takeIf { it > 0L } ?: nowMs,
            updatedAtMs = nowMs
        )

        val nextGuides = if (prev != null) {
            existingList.map { if (it.id == cleanId) finalGuide else it }
        } else {
            listOf(finalGuide) + existingList
        }
        val prefs = s.fieldbookPreferences ?: FieldbookPreferences()
        val nextRecent = (listOf(cleanId) + prefs.recentGuideIds.filterNot { it == cleanId }).take(8)
        s.copy(
            fieldbookGuides = nextGuides,
            fieldbookPreferences = prefs.copy(recentGuideIds = nextRecent, creationDraft = null)
        )
    }
    return cleanId
}

fun SanctuaryViewModel.assignFieldbookGuideCollection(guideId: String, collectionId: String?) {
    val cleanCol = collectionId?.takeIf { it.isNotBlank() }
    val nowMs = System.currentTimeMillis()
    updateState(rescheduleAlarms = false, toast = if (cleanCol == null) "Moved to No folder yet" else "Collection updated") { s ->
        val nextGuides = s.fieldbookGuides.orEmpty().map { g ->
            if (g.id == guideId) g.copy(collectionId = cleanCol, updatedAtMs = nowMs) else g
        }
        s.copy(fieldbookGuides = nextGuides)
    }
}

fun SanctuaryViewModel.toggleFieldbookChecklistKey(guideId: String, key: String) {
    updateState(rescheduleAlarms = false) { s ->
        val nextGuides = s.fieldbookGuides.orEmpty().map { g ->
            if (g.id == guideId) {
                val cur = g.checkedChecklistKeys
                val next = if (key in cur) cur - key else cur + key
                g.copy(checkedChecklistKeys = next)
            } else g
        }
        s.copy(fieldbookGuides = nextGuides)
    }
}

fun SanctuaryViewModel.resetFieldbookChecklistKeys(guideId: String) {
    updateState(rescheduleAlarms = false, toast = "Checklist cleared for fresh use") { s ->
        val nextGuides = s.fieldbookGuides.orEmpty().map { g ->
            if (g.id == guideId) g.copy(checkedChecklistKeys = emptyList()) else g
        }
        s.copy(fieldbookGuides = nextGuides)
    }
}

fun SanctuaryViewModel.toggleFieldbookSkillMilestone(guideId: String, milestoneIdx: Int) {
    val nowMs = System.currentTimeMillis()
    updateState(rescheduleAlarms = false) { s ->
        val nextGuides = s.fieldbookGuides.orEmpty().map { g ->
            if (g.id == guideId) {
                val sp = g.skillPath ?: FieldbookSkillPathBlock()
                val cur = sp.completedMilestoneIndices
                val next = if (milestoneIdx in cur) cur - milestoneIdx else (cur + milestoneIdx).sorted()
                g.copy(skillPath = sp.copy(completedMilestoneIndices = next), updatedAtMs = nowMs)
            } else g
        }
        s.copy(fieldbookGuides = nextGuides)
    }
}

fun SanctuaryViewModel.addFieldbookSkillEvidenceNote(guideId: String, note: String) {
    val clean = note.trim()
    if (clean.isBlank()) return
    val nowMs = System.currentTimeMillis()
    val today = DateTimeUtils.todayStr()
    updateState(rescheduleAlarms = false, toast = "Progress note saved") { s ->
        val nextGuides = s.fieldbookGuides.orEmpty().map { g ->
            if (g.id == guideId) {
                val sp = g.skillPath ?: FieldbookSkillPathBlock()
                val entry = "$today: $clean"
                g.copy(
                    skillPath = sp.copy(progressEvidenceNotes = listOf(entry) + sp.progressEvidenceNotes),
                    updatedAtMs = nowMs
                )
            } else g
        }
        s.copy(fieldbookGuides = nextGuides)
    }
}

fun SanctuaryViewModel.gradeFieldbookRememberCard(guideId: String, grade: String) {
    val nowMs = System.currentTimeMillis()
    val today = DateTimeUtils.todayStr()
    val msg = when (grade) {
        "again" -> "Will keep close at hand"
        "hard" -> "Scheduled sooner"
        "easy" -> "Scheduled further out"
        else -> "Refresh recorded"
    }
    updateState(rescheduleAlarms = false, toast = msg) { s ->
        val nextGuides = s.fieldbookGuides.orEmpty().map { g ->
            if (g.id == guideId) FieldbookEngine.gradeRememberCard(g, grade, today, nowMs) else g
        }
        s.copy(fieldbookGuides = nextGuides)
    }
}

fun SanctuaryViewModel.updateFieldbookDecisionOutcome(
    guideId: String,
    chosenBranchId: String?,
    chosenOutcome: String
) {
    val nowMs = System.currentTimeMillis()
    updateState(rescheduleAlarms = false, toast = "Decision noted") { s ->
        val nextGuides = s.fieldbookGuides.orEmpty().map { g ->
            if (g.id == guideId) {
                val dec = g.decision ?: FieldbookDecisionBlock()
                g.copy(
                    decision = dec.copy(
                        chosenBranchId = chosenBranchId,
                        chosenOutcome = chosenOutcome.trim()
                    ),
                    updatedAtMs = nowMs
                )
            } else g
        }
        s.copy(fieldbookGuides = nextGuides)
    }
}

fun SanctuaryViewModel.toggleFieldbookProjectCheckpoint(guideId: String, checkpointIdx: Int) {
    val nowMs = System.currentTimeMillis()
    updateState(rescheduleAlarms = false) { s ->
        val nextGuides = s.fieldbookGuides.orEmpty().map { g ->
            if (g.id == guideId) {
                val pg = g.projectGuide ?: return@map g
                val cur = pg.completedCheckpoints
                val next = if (checkpointIdx in cur) cur - checkpointIdx else (cur + checkpointIdx).sorted()
                g.copy(projectGuide = pg.copy(completedCheckpoints = next), updatedAtMs = nowMs)
            } else g
        }
        s.copy(fieldbookGuides = nextGuides)
    }
}

fun SanctuaryViewModel.toggleFieldbookProjectPhaseDone(guideId: String, phaseId: String) {
    val nowMs = System.currentTimeMillis()
    updateState(rescheduleAlarms = false) { s ->
        val nextGuides = s.fieldbookGuides.orEmpty().map { g ->
            if (g.id == guideId) {
                val pg = g.projectGuide ?: return@map g
                val nextPhases = pg.phases.map { ph ->
                    if (ph.id == phaseId) ph.copy(done = !ph.done) else ph
                }
                g.copy(projectGuide = pg.copy(phases = nextPhases), updatedAtMs = nowMs)
            } else g
        }
        s.copy(fieldbookGuides = nextGuides)
    }
}

fun SanctuaryViewModel.toggleFieldbookPinned(guideId: String) {
    updateState(rescheduleAlarms = false) { s ->
        val nextGuides = s.fieldbookGuides.orEmpty().map { g ->
            if (g.id == guideId) g.copy(pinned = !g.pinned) else g
        }
        s.copy(fieldbookGuides = nextGuides)
    }
}

fun SanctuaryViewModel.toggleFieldbookArchived(guideId: String) {
    updateState(rescheduleAlarms = false, toast = "Updated guide archive state") { s ->
        val nextGuides = s.fieldbookGuides.orEmpty().map { g ->
            if (g.id == guideId) g.copy(archived = !g.archived, pinned = if (!g.archived) false else g.pinned) else g
        }
        s.copy(fieldbookGuides = nextGuides)
    }
}

fun SanctuaryViewModel.duplicateFieldbookGuide(guideId: String): String? {
    val srcExists = appState.value.fieldbookGuides.orEmpty().any { it.id == guideId }
    if (!srcExists) return null
    val nowMs = System.currentTimeMillis()
    val today = DateTimeUtils.todayStr()
    val copyId = DateTimeUtils.nextUniqueId("fb_copy", nowMs)
    var toastTitle = "Guide"
    updateState(
        rescheduleAlarms = false,
        onCommitted = { _, _ -> showToast("Saved '$toastTitle'") }
    ) { s ->
        val existingList = s.fieldbookGuides.orEmpty()
        val src = existingList.firstOrNull { it.id == guideId } ?: return@updateState s
        val dupTitle = "${src.title} (Copy)"
        toastTitle = dupTitle.ifBlank { "Guide" }
        val normalizedDue = if (src.reminder.mode == "none") {
            null
        } else {
            src.reminder.nextDueDate ?: FieldbookEngine.computeNextDueDate(src.reminder, today)
        }
        val dup = src.copy(
            id = copyId,
            title = dupTitle.trim().ifBlank { "Untitled Guide" },
            pinned = false,
            archived = false,
            useCount = 0,
            lastUsedAtMs = null,
            lastUsedDate = null,
            lastStepIndex = 0,
            inProgressStepMode = false,
            isSampleStarter = false,
            reminder = src.reminder.copy(nextDueDate = normalizedDue),
            revisions = emptyList(),
            createdAtMs = nowMs,
            updatedAtMs = nowMs
        )
        val prefs = s.fieldbookPreferences ?: FieldbookPreferences()
        val nextRecent = (listOf(copyId) + prefs.recentGuideIds.filterNot { it == copyId }).take(8)
        s.copy(
            fieldbookGuides = listOf(dup) + existingList,
            fieldbookPreferences = prefs.copy(recentGuideIds = nextRecent, creationDraft = null)
        )
    }
    return copyId
}

fun SanctuaryViewModel.restoreFieldbookRevision(guideId: String, revisionId: String) {
    val nowMs = System.currentTimeMillis()
    updateState(rescheduleAlarms = false, toast = "Restored earlier version") { s ->
        val nextGuides = s.fieldbookGuides.orEmpty().map { g ->
            if (g.id == guideId) FieldbookEngine.restoreRevision(g, revisionId, nowMs) ?: g else g
        }
        s.copy(fieldbookGuides = nextGuides)
    }
}

fun SanctuaryViewModel.deleteFieldbookGuide(guideId: String) {
    val nowMs = System.currentTimeMillis()
    if (_activeFieldbookGuideId.value == guideId) {
        _activeFieldbookGuideId.value = null
        savedStateHandle["activeFieldbookGuideId"] = null
    }
    if (_fieldbookStepSessionGuideId.value == guideId) {
        exitFieldbookStepMode(pauseForLater = false)
    }
    updateState(rescheduleAlarms = false, toast = "Guide removed cleanly") { s ->
        FieldbookEngine.deleteGuideAndCascade(s, guideId, nowMs)
    }
}

data class FieldbookDeleteUndoSnapshot(
    val guide: FieldbookGuide,
    val logs: List<FieldbookUseLog> = emptyList(),
    val affectedParentLinks: Map<String, FieldbookGuide> = emptyMap(),
    val linkedTimeBlockIds: Set<String> = emptySet(),
    val linkedConnectedBlockIds: Set<String> = emptySet(),
    val wasInRecent: Boolean = false
)

fun SanctuaryViewModel.captureFieldbookDeleteSnapshot(guideId: String): FieldbookDeleteUndoSnapshot? {
    val s = appState.value
    val guide = s.fieldbookGuides.orEmpty().firstOrNull { it.id == guideId } ?: return null
    val logs = s.fieldbookUseLogs.orEmpty().filter { it.guideId == guideId }
    val parentLinks = s.fieldbookGuides.orEmpty()
        .filter { it.id != guideId && guideId in FieldbookEngine.collectChildGuideIds(it) }
        .associateBy { it.id }
    val tbIds = s.timeBlocks.orEmpty()
        .filter { it.linkedEntityType == "fieldbook" && it.linkedEntityId == guideId }
        .map { it.id }
        .toSet()
    val cbIds = s.connectedTimeBlocks.orEmpty()
        .filter { it.linkedEntityType == "fieldbook" && it.linkedEntityId == guideId }
        .map { it.id }
        .toSet()
    val wasRecent = guideId in s.fieldbookPreferences?.recentGuideIds.orEmpty()
    return FieldbookDeleteUndoSnapshot(
        guide = guide,
        logs = logs,
        affectedParentLinks = parentLinks,
        linkedTimeBlockIds = tbIds,
        linkedConnectedBlockIds = cbIds,
        wasInRecent = wasRecent
    )
}

fun SanctuaryViewModel.restoreDeletedFieldbookGuide(snapshot: FieldbookDeleteUndoSnapshot) {
    val guide = snapshot.guide
    val nowMs = System.currentTimeMillis()
    updateState(rescheduleAlarms = false, toast = "Restored '${guide.title}'") { s ->
        val currentGuides = s.fieldbookGuides.orEmpty()
        val withParentsRestored = currentGuides.map { g ->
            val before = snapshot.affectedParentLinks[g.id]
            if (before != null) {
                g.copy(
                    linkedGuideIds = before.linkedGuideIds,
                    steps = before.steps,
                    decision = before.decision,
                    troubleshoot = before.troubleshoot,
                    projectGuide = before.projectGuide
                )
            } else {
                g
            }
        }
        val nextGuides = if (withParentsRestored.any { it.id == guide.id }) {
            withParentsRestored
        } else {
            listOf(guide) + withParentsRestored
        }
        val existingLogIds = s.fieldbookUseLogs.orEmpty().map { it.id }.toSet()
        val restoredLogs = snapshot.logs.filterNot { it.id in existingLogIds }
        val nextTimeBlocks = if (snapshot.linkedTimeBlockIds.isEmpty()) {
            s.timeBlocks
        } else {
            s.timeBlocks?.map { tb ->
                if (tb.id in snapshot.linkedTimeBlockIds && tb.linkedEntityType == "standalone" && tb.linkedEntityId == null) {
                    tb.copy(linkedEntityType = "fieldbook", linkedEntityId = guide.id)
                } else {
                    tb
                }
            }
        }
        val nextConnectedBlocks = if (snapshot.linkedConnectedBlockIds.isEmpty()) {
            s.connectedTimeBlocks
        } else {
            s.connectedTimeBlocks?.map { cb ->
                if (cb.id in snapshot.linkedConnectedBlockIds && cb.linkedEntityType == "standalone" && cb.linkedEntityId == null) {
                    cb.copy(linkedEntityType = "fieldbook", linkedEntityId = guide.id, updatedAt = nowMs)
                } else {
                    cb
                }
            }
        }
        val nextPrefs = if (snapshot.wasInRecent) {
            val prefs = s.fieldbookPreferences ?: FieldbookPreferences()
            if (guide.id in prefs.recentGuideIds) prefs
            else prefs.copy(recentGuideIds = listOf(guide.id) + prefs.recentGuideIds)
        } else {
            s.fieldbookPreferences
        }
        s.copy(
            fieldbookGuides = nextGuides,
            fieldbookUseLogs = restoredLogs + s.fieldbookUseLogs.orEmpty(),
            timeBlocks = nextTimeBlocks,
            connectedTimeBlocks = nextConnectedBlocks,
            fieldbookPreferences = nextPrefs
        )
    }
}

fun SanctuaryViewModel.upsertFieldbookCollection(name: String, description: String = "", existingId: String? = null) {
    val cleanName = name.trim()
    if (cleanName.isBlank()) return
    val nowMs = System.currentTimeMillis()
    updateState(rescheduleAlarms = false, toast = "Collection saved") { s ->
        val currentCols = s.fieldbookCollections.orEmpty()
        val nextCols = if (!existingId.isNullOrBlank() && currentCols.any { it.id == existingId }) {
            currentCols.map {
                if (it.id == existingId) it.copy(name = cleanName, description = description.trim()) else it
            }
        } else {
            currentCols + FieldbookCollection(
                id = DateTimeUtils.nextUniqueId("fb_col", nowMs),
                name = cleanName,
                description = description.trim(),
                sortOrder = currentCols.size,
                createdAtMs = nowMs
            )
        }
        s.copy(fieldbookCollections = nextCols)
    }
}

fun SanctuaryViewModel.deleteFieldbookCollection(collectionId: String) {
    updateState(rescheduleAlarms = false, toast = "Collection removed; guides kept in No folder yet") { s ->
        val nextCols = s.fieldbookCollections.orEmpty().filterNot { it.id == collectionId }
        val nextGuides = s.fieldbookGuides.orEmpty().map { g ->
            if (g.collectionId == collectionId) g.copy(collectionId = null) else g
        }
        s.copy(fieldbookCollections = nextCols, fieldbookGuides = nextGuides)
    }
}

fun SanctuaryViewModel.recordFieldbookUse(
    guideId: String,
    outcome: String,
    whatWorked: String = "",
    whatToChangeNextTime: String = "",
    whatNoticed: String = "",
    linkedTimeBlockId: String? = null,
    linkedJournalEntryId: String? = null,
    durationMinutes: Int = 0
) {
    val nowMs = System.currentTimeMillis()
    val today = DateTimeUtils.todayStr()
    updateState(rescheduleAlarms = false, toast = "Practice & use logged") { s ->
        val guide = s.fieldbookGuides.orEmpty().firstOrNull { it.id == guideId } ?: return@updateState s
        val log = FieldbookUseLog(
            id = DateTimeUtils.nextUniqueId("fblog", nowMs),
            guideId = guide.id,
            guideTitleSnapshot = guide.title,
            dateStr = today,
            timestampMs = nowMs,
            outcome = outcome,
            whatWorked = whatWorked.trim(),
            whatToChangeNextTime = whatToChangeNextTime.trim(),
            whatNoticed = whatNoticed.trim(),
            linkedTimeBlockId = linkedTimeBlockId,
            linkedJournalEntryId = linkedJournalEntryId,
            durationMinutes = durationMinutes.coerceAtLeast(0)
        )
        val nextDue = if (guide.reminder.mode == "interval_days") {
            FieldbookEngine.computeNextDueDate(guide.reminder, today)
        } else {
            guide.reminder.nextDueDate
        }
        val nextGuides = s.fieldbookGuides.orEmpty().map { g ->
            if (g.id == guideId) {
                g.copy(
                    useCount = g.useCount + 1,
                    lastUsedAtMs = nowMs,
                    lastUsedDate = today,
                    inProgressStepMode = false,
                    lastStepIndex = 0,
                    reminder = g.reminder.copy(nextDueDate = nextDue, lastRemindedDate = today),
                    updatedAtMs = nowMs
                )
            } else g
        }
        val prefs = s.fieldbookPreferences ?: FieldbookPreferences()
        val nextRecent = (listOf(guideId) + prefs.recentGuideIds.filterNot { it == guideId }).take(8)
        s.copy(
            fieldbookGuides = nextGuides,
            fieldbookUseLogs = listOf(log) + s.fieldbookUseLogs.orEmpty(),
            fieldbookPreferences = prefs.copy(recentGuideIds = nextRecent)
        )
    }
}

fun SanctuaryViewModel.scheduleFieldbookTimeBlock(
    guideId: String,
    dateStr: String = DateTimeUtils.todayStr(),
    startTime: String = DateTimeUtils.nowTimeStr(),
    durationMinutes: Int? = null
) {
    val nowMs = System.currentTimeMillis()
    var toastText: String? = null
    updateState(
        rescheduleAlarms = true,
        onCommitted = { _, _ -> toastText?.let { showToast(it) } }
    ) { s ->
        val guide = s.fieldbookGuides.orEmpty().firstOrNull { it.id == guideId } ?: return@updateState s
        val dur = (durationMinutes ?: guide.estimatedMinutes).coerceIn(5, 180)
        toastText = "Scheduled '${guide.title}' (${dur}m)"
        val tbState = TimeBlockingEngine.syncTimeBlockingFromAppState(s)
        val createResult = TimeBlockLifecycleEngine.createTimeBlockTask(
            existingTasks = tbState.tasks,
            input = QuickCreateBlockInput(
                title = guide.title,
                date = dateStr,
                durationMinutes = dur,
                placement = QuickPlacement.SPECIFIC_TIME,
                startTime = startTime,
                category = "learning",
                energy = "medium",
                notes = guide.whenToUse.ifBlank { guide.summary },
                linkedEntityType = "fieldbook",
                linkedEntityId = guide.id
            ),
            todayStr = DateTimeUtils.todayStr(),
            nowMs = nowMs
        )
        TimeBlockingEngine.syncTimeBlockingToAppState(
            tbState.copy(tasks = createResult.tasks),
            s,
            nowMs
        )
    }
}

fun SanctuaryViewModel.openReflectForFieldbookGuide(
    guideId: String,
    noteContext: String = ""
) {
    val guide = appState.value.fieldbookGuides.orEmpty().firstOrNull { it.id == guideId } ?: return
    val promptBody = buildString {
        append("Fieldbook note for: ${guide.title}")
        if (noteContext.isNotBlank()) {
            append("\n\n").append(noteContext)
        } else {
            append("\n• What worked?\n• What would I change next time?\n• What did I notice?\n")
        }
    }
    openJournalWithLink(
        link = JournalEntityLink("fieldbook", guide.id, guide.title),
        entryType = JournalEntryType.STUDY_NOTE.id
    )
    saveJournalDraft(
        title = "Fieldbook: ${guide.title}",
        text = promptBody,
        mood = 3,
        entryType = JournalEntryType.STUDY_NOTE.id,
        tagsText = "#fieldbook",
        links = listOf(JournalEntityLink("fieldbook", guide.id, guide.title))
    )
}

fun SanctuaryViewModel.createLearnedCardFromFieldbookGuide(guideId: String) {
    val nowMs = System.currentTimeMillis()
    val today = DateTimeUtils.todayStr()
    val cardId = DateTimeUtils.nextUniqueId("learn_fb", nowMs)
    var created = false
    updateState(
        rescheduleAlarms = false,
        onCommitted = { _, _ -> if (created) showToast("Linked new Things I Learned card") }
    ) { s ->
        val guide = s.fieldbookGuides.orEmpty().firstOrNull { it.id == guideId } ?: return@updateState s
        val takeaway = guide.rememberCard?.whatToRemember?.ifBlank { guide.summary }
            ?: guide.summary.ifBlank { guide.referenceNotes }.ifBlank { guide.whenToUse }.ifBlank { guide.title }
        val item = LearnedItem(
            id = cardId,
            title = guide.title,
            pillarId = "learn",
            category = "Fieldbook",
            takeaway = takeaway,
            sourceTitle = guide.sourceAttribution.ifBlank { "Cairn Fieldbook" },
            sourceType = "fieldbook",
            tags = guide.tags.take(4),
            recallPrompt = guide.rememberCard?.recallCue?.ifBlank { guide.whenToUse }
                ?: guide.whenToUse.ifBlank { "When and how do you use '${guide.title}'?" },
            recallAnswer = takeaway,
            nextReviewDate = today,
            createdAt = nowMs,
            updatedAt = nowMs
        )
        created = true
        val nextGuides = s.fieldbookGuides.orEmpty().map { g ->
            if (g.id == guideId) g.copy(linkedLearnedItemIds = (g.linkedLearnedItemIds + cardId).distinct()) else g
        }
        s.copy(
            learnedItems = listOf(item) + s.learnedItems.orEmpty(),
            fieldbookGuides = nextGuides
        )
    }
}

fun SanctuaryViewModel.createFeynmanTopicFromFieldbookGuide(guideId: String) {
    val nowMs = System.currentTimeMillis()
    val topicId = DateTimeUtils.nextUniqueId("st_fb", nowMs)
    var created = false
    updateState(
        rescheduleAlarms = false,
        onCommitted = { _, _ -> if (created) showToast("Added to Feynman Recall deck") }
    ) { s ->
        val guide = s.fieldbookGuides.orEmpty().firstOrNull { it.id == guideId } ?: return@updateState s
        val topic = StudyTopic(
            id = topicId,
            n = guide.title,
            ph = 0,
            s = 0,
            due = nowMs
        )
        created = true
        val nextGuides = s.fieldbookGuides.orEmpty().map { g ->
            if (g.id == guideId) g.copy(linkedFeynmanTopicIds = (g.linkedFeynmanTopicIds + topicId).distinct()) else g
        }
        s.copy(
            st = listOf(topic) + s.st,
            fieldbookGuides = nextGuides
        )
    }
}
