package com.selfcarehero.nativeapp.domain

/**
 * Pure Kotlin owner for Cairn's durable Global Capture Inbox.
 *
 * Canonical data rules:
 * - Captures are persisted inside `AppState.captureInbox` (Room stays v5; backward-compatible optional field).
 * - Original capture text is preserved across classification, archiving, conversion, and Trash.
 * - Conversions write to the existing canonical owners (`connectedTasks`, `connectedGoals`, `learnedItems`)
 *   instead of creating a parallel task/goal/note model.
 * - Converted captures keep a permanent link to the created record ID and cannot be permanently deleted,
 *   preserving transformation history.
 * - Every mutation is a pure state transition returning `nextState = null` on validation/no-op errors.
 */
enum class CaptureClass(val id: String, val label: String) {
    UNSORTED("unsorted", "Unsorted"),
    TASK("task", "Task"),
    NOTE("note", "Note"),
    GOAL("goal", "Goal"),
    LEARNING("learning", "Learning"),
    RESOURCE("resource", "Resource"),
    IDEA("idea", "Idea");

    companion object {
        fun fromId(raw: String?): CaptureClass =
            entries.firstOrNull { it.id.equals(raw?.trim(), ignoreCase = true) } ?: UNSORTED
    }
}

enum class CaptureStatus(val id: String, val label: String) {
    INBOX("inbox", "Inbox"),
    ARCHIVED("archived", "Archive"),
    CONVERTED("converted", "Converted"),
    TRASHED("trashed", "Trash");

    companion object {
        fun fromId(raw: String?): CaptureStatus =
            entries.firstOrNull { it.id.equals(raw?.trim(), ignoreCase = true) } ?: INBOX
    }
}

data class CaptureInboxCounts(
    val inbox: Int = 0,
    val archived: Int = 0,
    val converted: Int = 0,
    val trashed: Int = 0
) {
    val total: Int get() = inbox + archived + converted + trashed
}

data class CaptureInboxMutation(
    val nextState: AppState?,
    val message: String,
    val captureId: String? = null,
    val createdRecordId: String? = null
) {
    val succeeded: Boolean get() = nextState != null
}

object CaptureInboxEngine {
    const val KIND_UNSORTED = "unsorted"
    const val MAX_CAPTURE_LENGTH = 4000
    const val CREATED_RECORD_TITLE_LIMIT = 120
    const val MIN_TASK_DURATION_MINUTES = 30

    fun captures(state: AppState): List<CaptureRecord> = state.captureInbox.orEmpty()

    fun itemsByStatus(state: AppState, status: CaptureStatus): List<CaptureRecord> =
        captures(state)
            .filter { CaptureStatus.fromId(it.status) == status }
            .sortedWith(compareByDescending<CaptureRecord> { it.updatedAtMs }.thenByDescending { it.createdAtMs })

    fun counts(state: AppState): CaptureInboxCounts {
        val all = captures(state)
        return CaptureInboxCounts(
            inbox = all.count { CaptureStatus.fromId(it.status) == CaptureStatus.INBOX },
            archived = all.count { CaptureStatus.fromId(it.status) == CaptureStatus.ARCHIVED },
            converted = all.count { CaptureStatus.fromId(it.status) == CaptureStatus.CONVERTED },
            trashed = all.count { CaptureStatus.fromId(it.status) == CaptureStatus.TRASHED }
        )
    }

    fun addCapture(
        state: AppState,
        text: String,
        kindHint: String = KIND_UNSORTED,
        sourceSurface: String = "quick_add",
        dateStr: String = DateTimeUtils.todayStr(),
        nowMs: Long = System.currentTimeMillis()
    ): CaptureInboxMutation {
        val clean = text.trim()
        if (clean.isEmpty()) {
            return CaptureInboxMutation(null, "Write a few words before saving to Inbox.")
        }
        if (clean.length > MAX_CAPTURE_LENGTH) {
            return CaptureInboxMutation(
                null,
                "Capture is too long (${clean.length}/$MAX_CAPTURE_LENGTH characters)."
            )
        }
        val record = CaptureRecord(
            id = DateTimeUtils.nextUniqueId("cap", nowMs),
            text = clean,
            kindHint = CaptureClass.fromId(kindHint).id,
            status = CaptureStatus.INBOX.id,
            sourceSurface = sourceSurface.trim().ifBlank { "quick_add" },
            createdDateStr = dateStr,
            createdAtMs = nowMs,
            updatedAtMs = nowMs
        )
        val next = state.copy(captureInbox = listOf(record) + captures(state))
        return CaptureInboxMutation(next, "Saved to Inbox", record.id)
    }

    fun reclassify(
        state: AppState,
        captureId: String,
        kindHint: String,
        nowMs: Long = System.currentTimeMillis()
    ): CaptureInboxMutation {
        val capture = findCapture(state, captureId)
            ?: return CaptureInboxMutation(null, "Capture not found.")
        val status = CaptureStatus.fromId(capture.status)
        if (status == CaptureStatus.TRASHED || status == CaptureStatus.CONVERTED) {
            return CaptureInboxMutation(null, "Only open or archived captures can be reclassified.")
        }
        val nextKind = CaptureClass.fromId(kindHint)
        if (capture.kindHint == nextKind.id) {
            return CaptureInboxMutation(null, "Already classified as ${nextKind.label}.")
        }
        val updated = capture.copy(kindHint = nextKind.id, updatedAtMs = nowMs)
        return CaptureInboxMutation(
            nextState = state.copy(captureInbox = replaceCapture(captures(state), updated)),
            message = "Classified as ${nextKind.label}",
            captureId = capture.id
        )
    }

    fun archive(
        state: AppState,
        captureId: String,
        nowMs: Long = System.currentTimeMillis()
    ): CaptureInboxMutation {
        val capture = findCapture(state, captureId)
            ?: return CaptureInboxMutation(null, "Capture not found.")
        val status = CaptureStatus.fromId(capture.status)
        if (status == CaptureStatus.TRASHED) {
            return CaptureInboxMutation(null, "Restore this capture from Trash before archiving it.")
        }
        if (status == CaptureStatus.CONVERTED) {
            return CaptureInboxMutation(null, "Converted captures already belong to your history.")
        }
        if (status == CaptureStatus.ARCHIVED) {
            return CaptureInboxMutation(null, "Capture is already archived.")
        }
        val updated = capture.copy(
            status = CaptureStatus.ARCHIVED.id,
            archivedAtMs = nowMs,
            updatedAtMs = nowMs
        )
        return CaptureInboxMutation(
            nextState = state.copy(captureInbox = replaceCapture(captures(state), updated)),
            message = "Capture archived",
            captureId = capture.id
        )
    }

    fun trash(
        state: AppState,
        captureId: String,
        nowMs: Long = System.currentTimeMillis()
    ): CaptureInboxMutation {
        val capture = findCapture(state, captureId)
            ?: return CaptureInboxMutation(null, "Capture not found.")
        val status = CaptureStatus.fromId(capture.status)
        if (status == CaptureStatus.TRASHED) {
            return CaptureInboxMutation(null, "Capture is already in Trash.")
        }
        if (status == CaptureStatus.CONVERTED) {
            return CaptureInboxMutation(
                null,
                "Converted captures keep their original text and linked record, so they stay as history."
            )
        }
        val updated = capture.copy(
            status = CaptureStatus.TRASHED.id,
            trashedAtMs = nowMs,
            updatedAtMs = nowMs
        )
        return CaptureInboxMutation(
            nextState = state.copy(captureInbox = replaceCapture(captures(state), updated)),
            message = "Capture moved to Trash",
            captureId = capture.id
        )
    }

    fun restore(
        state: AppState,
        captureId: String,
        nowMs: Long = System.currentTimeMillis()
    ): CaptureInboxMutation {
        val capture = findCapture(state, captureId)
            ?: return CaptureInboxMutation(null, "Capture not found.")
        val status = CaptureStatus.fromId(capture.status)
        if (status == CaptureStatus.INBOX) {
            return CaptureInboxMutation(null, "Capture is already in Inbox.")
        }
        if (status == CaptureStatus.CONVERTED) {
            return CaptureInboxMutation(null, "Converted captures are linked to their created record and cannot return to Inbox.")
        }
        val updated = capture.copy(
            status = CaptureStatus.INBOX.id,
            archivedAtMs = null,
            trashedAtMs = null,
            updatedAtMs = nowMs
        )
        return CaptureInboxMutation(
            nextState = state.copy(captureInbox = replaceCapture(captures(state), updated)),
            message = "Capture restored to Inbox",
            captureId = capture.id
        )
    }

    fun deletePermanently(state: AppState, captureId: String): CaptureInboxMutation {
        val capture = findCapture(state, captureId)
            ?: return CaptureInboxMutation(null, "Capture not found.")
        if (CaptureStatus.fromId(capture.status) != CaptureStatus.TRASHED) {
            return CaptureInboxMutation(null, "Move this capture to Trash before deleting it permanently.")
        }
        return CaptureInboxMutation(
            nextState = state.copy(captureInbox = captures(state).filterNot { it.id == capture.id }),
            message = "Capture deleted permanently",
            captureId = capture.id
        )
    }

    fun convertToTask(
        state: AppState,
        captureId: String,
        pillar: String? = null,
        dateStr: String = DateTimeUtils.todayStr(),
        nowMs: Long = System.currentTimeMillis()
    ): CaptureInboxMutation {
        val capture = requireConvertible(state, captureId)
        if (capture is CaptureCheck.Rejected) {
            return CaptureInboxMutation(null, capture.message)
        }
        val record = (capture as CaptureCheck.Ready).record
        val summary = summaryTitle(record.text)
        val (rawTask, linkedBlock) = RelationshipEngine.createQuickAddTask(
            params = QuickAddTaskParams(
                title = summary,
                description = record.text.takeIf { it.isNotBlank() && it != summary },
                pillar = pillar?.takeIf { it.isNotBlank() } ?: pillarForCapture(record),
                estimatedDurationMinutes = MIN_TASK_DURATION_MINUTES,
                scheduledDate = dateStr,
                tags = listOf("inbox"),
                notes = fullCaptureNote(record)
            ),
            nowMs = nowMs
        )
        val existingIds = state.connectedTasks.orEmpty().map { it.id }.toSet()
        val taskId = if (rawTask.id in existingIds) uniqueId("task", existingIds, nowMs) else rawTask.id
        val task = rawTask.copy(id = taskId)
        val existingBlockIds = state.connectedTimeBlocks.orEmpty().map { it.id }.toSet()
        val targetBlock = if (linkedBlock != null) {
            val blockId = if (linkedBlock.id in existingBlockIds) uniqueId("block", existingBlockIds, nowMs) else linkedBlock.id
            linkedBlock.copy(id = blockId)
        } else {
            null
        }
        val updatedCapture = record.copy(
            status = CaptureStatus.CONVERTED.id,
            convertedKind = "task",
            convertedRecordId = task.id,
            updatedAtMs = nowMs
        )
        val next = state.copy(
            connectedTasks = state.connectedTasks.orEmpty() + task,
            connectedTimeBlocks = if (targetBlock != null) state.connectedTimeBlocks.orEmpty() + targetBlock else state.connectedTimeBlocks.orEmpty(),
            captureInbox = replaceCapture(captures(state), updatedCapture)
        )
        return CaptureInboxMutation(next, "Capture converted to a task", record.id, task.id)
    }

    fun convertToGoal(
        state: AppState,
        captureId: String,
        pillar: String? = null,
        nowMs: Long = System.currentTimeMillis()
    ): CaptureInboxMutation {
        val capture = requireConvertible(state, captureId)
        if (capture is CaptureCheck.Rejected) {
            return CaptureInboxMutation(null, capture.message)
        }
        val record = (capture as CaptureCheck.Ready).record
        val summary = summaryTitle(record.text)
        val raw = RelationshipEngine.createQuickAddGoal(
            params = QuickAddGoalParams(
                title = summary,
                description = record.text,
                pillar = pillar?.takeIf { it.isNotBlank() } ?: pillarForCapture(record),
                tags = listOf("inbox"),
                notes = "Created from Inbox capture"
            ),
            nowMs = nowMs
        )
        val existingIds = state.connectedGoals.orEmpty().map { it.id }.toSet()
        val goalId = if (raw.id in existingIds) uniqueId("goal", existingIds, nowMs) else raw.id
        val goal = raw.copy(id = goalId)
        val updatedCapture = record.copy(
            status = CaptureStatus.CONVERTED.id,
            convertedKind = "goal",
            convertedRecordId = goal.id,
            updatedAtMs = nowMs
        )
        val next = state.copy(
            connectedGoals = state.connectedGoals.orEmpty() + goal,
            captureInbox = replaceCapture(captures(state), updatedCapture)
        )
        return CaptureInboxMutation(next, "Capture converted to a goal", record.id, goal.id)
    }

    fun convertToNote(
        state: AppState,
        captureId: String,
        dateStr: String = DateTimeUtils.todayStr(),
        nowMs: Long = System.currentTimeMillis()
    ): CaptureInboxMutation {
        val capture = requireConvertible(state, captureId)
        if (capture is CaptureCheck.Rejected) {
            return CaptureInboxMutation(null, capture.message)
        }
        val record = (capture as CaptureCheck.Ready).record
        val summary = summaryTitle(record.text)
        val existingIds = state.learnedItems.orEmpty().map { it.id }.toSet()
        val note = LearnedItem(
            id = uniqueId("li", existingIds, nowMs),
            title = summary,
            pillarId = "learn",
            category = "Inbox",
            domain = CaptureClass.fromId(record.kindHint).label,
            takeaway = record.text,
            sourceType = "capture_inbox",
            tags = listOf("inbox"),
            nextReviewDate = dateStr,
            createdAt = nowMs,
            updatedAt = nowMs
        )
        val updatedCapture = record.copy(
            status = CaptureStatus.CONVERTED.id,
            convertedKind = "note",
            convertedRecordId = note.id,
            updatedAtMs = nowMs
        )
        val next = state.copy(
            learnedItems = listOf(note) + state.learnedItems.orEmpty(),
            captureInbox = replaceCapture(captures(state), updatedCapture)
        )
        return CaptureInboxMutation(next, "Capture saved as a note", record.id, note.id)
    }

    fun summaryTitle(text: String): String {
        val firstLine = text.lineSequence()
            .map { it.trim() }
            .firstOrNull { it.isNotEmpty() }
            ?: text.trim()
        return if (firstLine.length <= CREATED_RECORD_TITLE_LIMIT) {
            firstLine
        } else {
            firstLine.take(CREATED_RECORD_TITLE_LIMIT - 1).trimEnd() + "…"
        }
    }

    private sealed class CaptureCheck {
        data class Ready(val record: CaptureRecord) : CaptureCheck()
        data class Rejected(val message: String) : CaptureCheck()
    }

    private fun requireConvertible(state: AppState, captureId: String): CaptureCheck {
        val record = findCapture(state, captureId)
            ?: return CaptureCheck.Rejected("Capture not found.")
        return when (CaptureStatus.fromId(record.status)) {
            CaptureStatus.INBOX -> CaptureCheck.Ready(record)
            CaptureStatus.CONVERTED -> CaptureCheck.Rejected("This capture was already converted.")
            CaptureStatus.ARCHIVED -> CaptureCheck.Rejected("Restore this capture to Inbox before converting it.")
            CaptureStatus.TRASHED -> CaptureCheck.Rejected("Restore this capture from Trash before converting it.")
        }
    }

    private fun findCapture(state: AppState, captureId: String): CaptureRecord? =
        captures(state).firstOrNull { it.id == captureId }

    private fun replaceCapture(list: List<CaptureRecord>, updated: CaptureRecord): List<CaptureRecord> =
        list.map { if (it.id == updated.id) updated else it }

    private fun pillarForCapture(record: CaptureRecord): String = when (CaptureClass.fromId(record.kindHint)) {
        CaptureClass.LEARNING, CaptureClass.RESOURCE -> "learn"
        CaptureClass.NOTE, CaptureClass.IDEA -> "mind"
        else -> "build"
    }

    private fun fullCaptureNote(record: CaptureRecord): String {
        val header = "Captured from Inbox (${CaptureClass.fromId(record.kindHint).label})"
        return if (record.text.isNotBlank()) "$header\n${record.text}" else header
    }

    private fun uniqueId(prefix: String, existingIds: Set<String>, nowMs: Long): String {
        var candidate = DateTimeUtils.nextUniqueId(prefix, nowMs)
        while (candidate in existingIds) {
            candidate = DateTimeUtils.nextUniqueId(prefix, nowMs)
        }
        return candidate
    }
}
