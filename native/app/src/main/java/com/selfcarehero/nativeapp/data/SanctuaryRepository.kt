package com.selfcarehero.nativeapp.data

import android.content.Context
import com.selfcarehero.nativeapp.domain.AlarmNextTriggerCalculator
import com.selfcarehero.nativeapp.domain.AlertItem
import com.selfcarehero.nativeapp.domain.AppState
import com.selfcarehero.nativeapp.domain.BackupEngine
import com.selfcarehero.nativeapp.domain.BackupValidationResult
import com.selfcarehero.nativeapp.domain.DateTimeUtils
import com.selfcarehero.nativeapp.domain.EncryptedBackupCodec
import com.selfcarehero.nativeapp.domain.FrictionLogEntry
import com.selfcarehero.nativeapp.domain.JournalTextCipher
import com.selfcarehero.nativeapp.domain.MultiDayAlarm
import com.selfcarehero.nativeapp.domain.SM2ReviewOutput
import com.selfcarehero.nativeapp.domain.SanctuaryJson
import com.selfcarehero.nativeapp.domain.SeedDataFactory
import com.selfcarehero.nativeapp.domain.SpacedRepetitionEngine
import com.selfcarehero.nativeapp.domain.XpAndStreakEngine
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.encodeToString

class SanctuaryRepository(
    context: Context,
    private val atRestCipher: JournalTextCipher = AndroidKeystoreJournalCipher.default(),
    customDb: AppDatabase? = null
) {
    private val appContext = context.applicationContext
    val db: AppDatabase = customDb ?: AppDatabase.getInstance(appContext)
    val dao: SanctuaryDao = db.sanctuaryDao()
    val settingsStore: SettingsDataStore = SettingsDataStore(appContext)

    @Volatile
    private var lastValidAppState: AppState? = null

    val appStateFlow: Flow<AppState> = dao.observePrimaryVault().map { vault ->
        if (vault == null) {
            SeedDataFactory.createInitialState().also { lastValidAppState = it }
        } else {
            try {
                val decodedJson = atRestCipher.decrypt(vault.fullStateJson)
                SanctuaryJson.decodeFromString(AppState.serializer(), decodedJson).also {
                    lastValidAppState = it
                }
            } catch (_: Exception) {
                lastValidAppState ?: SeedDataFactory.createInitialState()
            }
        }
    }

    val alarmsFlow: Flow<List<AlarmReminderEntity>> = dao.observeAlarms()
    val frictionLogsFlow: Flow<List<FrictionLogEntity>> = dao.observeFrictionLogs()
    val alarmEventsFlow: Flow<List<AlarmEventEntity>> = dao.observeAlarmEvents()

    suspend fun ensureInitialized(): AppState {
        val vault = dao.getPrimaryVaultSync()
        if (vault != null) {
            return try {
                val decodedJson = atRestCipher.decrypt(vault.fullStateJson)
                SanctuaryJson.decodeFromString(AppState.serializer(), decodedJson)
            } catch (e: Exception) {
                throw IllegalStateException(
                    "Unable to unlock local encrypted vault: ${e.message ?: "decryption or decode failed"}",
                    e
                )
            }
        }
        val seed = SeedDataFactory.createInitialState()
        persistFullState(seed)
        return seed
    }

    suspend fun getCurrentAppStateSync(): AppState = ensureInitialized()

    suspend fun persistFullState(
        state: AppState,
        importSource: String? = null,
        nowMs: Long = System.currentTimeMillis()
    ) {
        val migrated = BackupEngine.migrateToLatest(state, nowMs = nowMs)
        val fullJson = SanctuaryJson.encodeToString(migrated)
        val sealedVaultJson = atRestCipher.encrypt(fullJson)
        val vault = StateVaultEntity(
            singletonKey = "primary",
            schemaVersion = migrated.v,
            updatedAtEpochMs = nowMs,
            fullStateJson = sealedVaultJson
        )

        val nodes = migrated.nodes.map { n ->
            SkillNodeEntity(
                id = n.id,
                parentId = n.p,
                emoji = n.e,
                name = n.n,
                kind = n.k,
                goal = n.g,
                nature = n.nature,
                importance = n.importance,
                routineTime = n.routineTime,
                ifThenAnchor = n.ifThenAnchor,
                jsonPayload = SanctuaryJson.encodeToString(n)
            )
        }

        val events = migrated.ev.map { e ->
            XpEventEntity(
                timestamp = e.t,
                dateStr = e.d,
                nodeId = e.n,
                countDelta = e.c,
                xpDelta = e.x
            )
        }

        val tbTasks = migrated.timeBlocks.orEmpty().map { tb ->
            TimeBlockEntity(
                id = tb.id,
                dateStr = tb.date,
                scheduledTime = tb.scheduledTime,
                plannedEndTime = tb.plannedEndTime,
                title = tb.title,
                category = tb.category,
                estimatedMinutes = tb.estimatedDurationMinutes,
                actualMinutes = tb.actualDurationMinutes,
                completed = tb.completed,
                inTimeline = tb.inTimeline,
                reminderEnabled = tb.reminderEnabled == true,
                hardAlarmEnabled = tb.hardAlarmEnabled == true,
                parentRangeId = tb.parentRangeId,
                orderInSeries = tb.orderInSeries ?: 0,
                jsonPayload = SanctuaryJson.encodeToString(tb)
            )
        }

        val alarms = buildList {
            val defaultMode = migrated.adaptiveReminderSettings?.defaultDeliveryMode ?: "normal"
            migrated.multiDayAlarms.orEmpty().forEach { m ->
                add(
                    AlarmReminderEntity(
                        id = "mda:${m.id}",
                        sourceType = "multi_day_alarm",
                        label = m.label.ifBlank { "Multi-Day Alarm" },
                        enabled = m.enabled,
                        deliveryMode = m.deliveryMode ?: defaultMode,
                        timesCsv = m.times.joinToString(","),
                        intervalDays = m.intervalDays,
                        startDate = m.startDate,
                        targetDate = m.targetDate,
                        daysOfWeekCsv = m.daysOfWeek.orEmpty().joinToString(","),
                        perDayTimesJson = m.perDayTimes?.let { SanctuaryJson.encodeToString(it) },
                        snoozeMinutes = m.snoozeDurationMinutes ?: 10,
                        vibrationPattern = m.vibrationPattern ?: "pulse",
                        customMessage = m.customMessage,
                        nextTriggerEpochMs = AlarmNextTriggerCalculator.computeNextTriggerMs(m, nowMs),
                        lastFiredEpochMs = null,
                        jsonPayload = SanctuaryJson.encodeToString(m)
                    )
                )
            }
            migrated.rm.forEach { a ->
                add(
                    AlarmReminderEntity(
                        id = "rm:${a.id}",
                        sourceType = "alert_item",
                        label = a.n,
                        enabled = a.active != false,
                        deliveryMode = a.deliveryMode ?: defaultMode,
                        timesCsv = (a.times ?: listOf(a.tm)).joinToString(","),
                        intervalDays = 1,
                        startDate = DateTimeUtils.todayStr(),
                        targetDate = null,
                        daysOfWeekCsv = a.days.orEmpty().joinToString(","),
                        perDayTimesJson = null,
                        snoozeMinutes = 10,
                        vibrationPattern = "pulse",
                        customMessage = a.medNote ?: a.skillName,
                        nextTriggerEpochMs = AlarmNextTriggerCalculator.computeNextTriggerMs(a, nowMs),
                        lastFiredEpochMs = null,
                        jsonPayload = SanctuaryJson.encodeToString(a)
                    )
                )
            }
        }

        val horizonPlans = migrated.futureHorizonPlans.orEmpty().mapIndexed { idx, p ->
            FuturePlanEntity(
                id = p.id,
                title = p.title,
                startDate = p.startDate,
                startTime = p.startTime,
                status = p.status,
                category = p.category,
                priorityIndex = idx,
                jsonPayload = SanctuaryJson.encodeToString(p)
            )
        }

        val learned = migrated.learnedItems.orEmpty().map { l ->
            LearnedItemEntity(
                id = l.id,
                title = l.title,
                pillarId = l.pillarId,
                repetitions = l.repetitions,
                easeFactor = l.easeFactor,
                intervalDays = l.intervalDays,
                nextReviewDate = l.nextReviewDate,
                masteryLevel = l.masteryLevel,
                isFavorite = l.isFavorite,
                jsonPayload = SanctuaryJson.encodeToString(l)
            )
        }

        val journals = migrated.jr.map { j ->
            JournalEntryEntity(
                id = j.id,
                dateStr = j.d,
                mood = j.m,
                text = atRestCipher.encrypt(j.t),
                tagsCsv = j.g.joinToString(","),
                sessionDate = j.timeBlockingSessionDate,
                jsonPayload = atRestCipher.encrypt(SanctuaryJson.encodeToString(j))
            )
        }

        val frictions = migrated.frictionLogs.orEmpty().map { f ->
            FrictionLogEntity(
                id = f.id,
                taskId = f.taskId,
                taskTitle = f.taskTitle,
                reason = f.reason,
                actionTaken = f.actionTaken,
                timestamp = f.timestamp,
                note = f.note ?: f.customNote
            )
        }

        val feedEntities = migrated.ecosystemFeed.orEmpty().map { f ->
            EcosystemFeedEntity(
                id = f.id,
                dateStr = f.dateStr,
                timestampMs = f.timestampMs,
                sourceHub = f.sourceHub,
                actionTitle = f.actionTitle,
                summary = f.summary,
                affectedHubsCsv = f.affectedHubs.joinToString(","),
                xpDelta = f.xpDelta,
                coinsDelta = f.coinsDelta,
                isUndone = f.isUndone,
                jsonPayload = SanctuaryJson.encodeToString(f)
            )
        }

        dao.replaceAllAtomically(
            vault = vault,
            nodes = nodes,
            events = events,
            timeBlocks = tbTasks,
            alarms = alarms,
            futurePlans = horizonPlans,
            learnedItems = learned,
            journalEntries = journals,
            frictionLogs = frictions,
            ecosystemFeed = feedEntities
        )
        settingsStore.syncFromAppState(migrated, importSource = importSource, nowMs = nowMs)
    }

    suspend fun loadEncryptedCompanionStore(key: String): String? {
        val entity = dao.getCompanionStoreSync(key) ?: return null
        return try {
            atRestCipher.decrypt(entity.payloadJson)
        } catch (_: Exception) {
            if (entity.payloadJson.startsWith("enc_v1:")) null else entity.payloadJson
        }
    }

    suspend fun saveEncryptedCompanionStore(key: String, rawJson: String, nowMs: Long = System.currentTimeMillis()) {
        val encrypted = atRestCipher.encrypt(rawJson)
        dao.upsertCompanionStore(
            CompanionStoreEntity(
                storeKey = key,
                payloadJson = encrypted,
                updatedAtMs = nowMs
            )
        )
    }

    suspend fun deleteCompanionStore(key: String) {
        dao.deleteCompanionStore(key)
    }

    suspend fun toggleHabitById(habitId: String, customXp: Int = 15): AppState = writeMutex.withLock {
        val current = getCurrentAppStateSync()
        val updated = XpAndStreakEngine.toggleHabit(current, habitId, customXp = customXp)
        persistFullState(updated)
        updated
    }

    suspend fun togglePillarById(pillarId: String): AppState = writeMutex.withLock {
        val current = getCurrentAppStateSync()
        val updated = XpAndStreakEngine.togglePillar(current, pillarId)
        persistFullState(updated)
        updated
    }

    suspend fun reviewFirstDueLearnedItem(grade: Int): Pair<AppState, SM2ReviewOutput?> = writeMutex.withLock {
        val current = getCurrentAppStateSync()
        val items = current.learnedItems.orEmpty()
        val target = SpacedRepetitionEngine.getDueLearnedItems(items).firstOrNull() ?: items.firstOrNull()
        if (target == null) return@withLock current to null

        val out = SpacedRepetitionEngine.calculateSM2(
            com.selfcarehero.nativeapp.domain.SM2ReviewInput(
                grade = grade,
                repetitions = target.repetitions,
                easeFactor = target.easeFactor,
                intervalDays = target.intervalDays
            )
        )
        val now = System.currentTimeMillis()
        val updatedItems = items.map {
            if (it.id == target.id) {
                it.copy(
                    repetitions = out.repetitions,
                    easeFactor = out.easeFactor,
                    intervalDays = out.intervalDays,
                    nextReviewDate = out.nextReviewDate,
                    masteryLevel = out.masteryLevel,
                    lastReviewedAt = now,
                    reviewCount = (it.reviewCount ?: 0) + 1,
                    updatedAt = now
                )
            } else it
        }
        val nextState = current.copy(learnedItems = updatedItems)
        persistFullState(nextState)
        nextState to out
    }

    suspend fun upsertMultiDayAlarm(alarm: MultiDayAlarm): AppState = writeMutex.withLock {
        val current = getCurrentAppStateSync()
        val existing = current.multiDayAlarms.orEmpty()
        val replaced = if (existing.any { it.id == alarm.id }) {
            existing.map { if (it.id == alarm.id) alarm else it }
        } else {
            existing + alarm
        }
        val updated = current.copy(multiDayAlarms = replaced)
        persistFullState(updated)
        updated
    }

    suspend fun toggleAlarmByEntityId(entityId: String, enabled: Boolean): AppState = writeMutex.withLock {
        val current = getCurrentAppStateSync()
        val updated = when {
            entityId.startsWith("mda:") -> {
                val rawId = entityId.removePrefix("mda:")
                current.copy(
                    multiDayAlarms = current.multiDayAlarms.orEmpty().map {
                        if (it.id == rawId) it.copy(enabled = enabled) else it
                    }
                )
            }
            entityId.startsWith("rm:") -> {
                val rawId = entityId.removePrefix("rm:")
                current.copy(
                    rm = current.rm.map {
                        if (it.id == rawId) it.copy(active = enabled) else it
                    }
                )
            }
            else -> current
        }
        persistFullState(updated)
        updated
    }

    suspend fun deleteAlarmByEntityId(entityId: String): AppState = writeMutex.withLock {
        val current = getCurrentAppStateSync()
        val updated = when {
            entityId.startsWith("mda:") -> {
                val rawId = entityId.removePrefix("mda:")
                current.copy(multiDayAlarms = current.multiDayAlarms.orEmpty().filterNot { it.id == rawId })
            }
            entityId.startsWith("rm:") -> {
                val rawId = entityId.removePrefix("rm:")
                current.copy(rm = current.rm.filterNot { it.id == rawId })
            }
            else -> current
        }
        persistFullState(updated)
        updated
    }

    suspend fun addSampleAlertItem(alert: AlertItem): AppState = writeMutex.withLock {
        val current = getCurrentAppStateSync()
        val updated = current.copy(rm = current.rm + alert)
        persistFullState(updated)
        updated
    }

    suspend fun logAlarmActionAndFriction(
        taskId: String,
        taskTitle: String,
        actionTaken: String, // 'complete' | 'snooze' | 'dismiss'
        reason: String,
        snoozeMinutes: Int? = null,
        note: String? = null
    ) = writeMutex.withLock {
        val now = System.currentTimeMillis()
        val today = DateTimeUtils.todayStr()
        val current = getCurrentAppStateSync()

        if (actionTaken == "complete") {
            val safeTaskId = taskId.ifBlank { "alarm_checkin" }
            val outcome = com.selfcarehero.nativeapp.domain.GamificationAndRewardEngine.evaluateAndApplyReward(
                state = current,
                kind = com.selfcarehero.nativeapp.domain.RewardActionKind.ALARM_COMPLETE,
                rawXp = 20,
                rawCoins = 3,
                eventNodeId = safeTaskId,
                idempotencyKey = "alarm_complete_${safeTaskId}_$today",
                todayStr = today,
                nowMs = now,
                emitEventRecord = true
            )
            persistFullState(outcome.nextState)
        } else {
            val friction = FrictionLogEntry(
                id = DateTimeUtils.nextUniqueId("fric", now),
                taskId = taskId,
                taskTitle = taskTitle,
                reason = reason.ifBlank { "other" },
                customNote = note,
                note = note,
                timestamp = now,
                actionTaken = actionTaken,
                snoozeDurationMinutes = snoozeMinutes
            )
            val updated = current.copy(
                frictionLogs = listOf(friction) + current.frictionLogs.orEmpty()
            )
            persistFullState(updated)
        }
    }

    suspend fun previewImportJson(rawJson: String): BackupValidationResult {
        val current = getCurrentAppStateSync()
        return BackupEngine.validateAndPrepareImport(rawJson, current)
    }

    suspend fun previewEncryptedArchive(archiveBytes: ByteArray, passphrase: String): BackupValidationResult {
        val current = getCurrentAppStateSync()
        return EncryptedBackupCodec.decryptBackupArchive(archiveBytes, passphrase, currentState = current)
    }

    suspend fun buildEncryptedArchiveBytes(passphrase: String): ByteArray {
        val current = getCurrentAppStateSync()
        return EncryptedBackupCodec.encryptBackupArchive(current, passphrase)
    }

    suspend fun <T> withStateLock(block: suspend () -> T): T = writeMutex.withLock {
        block()
    }

    suspend fun commitValidatedImport(validation: BackupValidationResult): Result<AppState> = writeMutex.withLock {
        val parsed = validation.parsedState
            ?: return@withLock Result.failure(IllegalArgumentException(validation.error ?: "Invalid backup payload"))
        persistFullState(parsed, importSource = validation.sourceFormat)
        Result.success(parsed)
    }

    suspend fun buildNativeExportJson(): String {
        val current = getCurrentAppStateSync()
        val payload = BackupEngine.createExportPayload(current, variantId = "native")
        return SanctuaryJson.encodeToString(payload)
    }

    suspend fun recordAlarmEvent(
        alarmId: String,
        eventType: String,
        detail: String = "",
        timestampMs: Long = System.currentTimeMillis()
    ) {
        val normalizedType = com.selfcarehero.nativeapp.domain.AlarmEventDiagnosticPolicy.normalizeEventType(eventType)
        val safeId = com.selfcarehero.nativeapp.domain.AlarmEventDiagnosticPolicy.sanitizeAlarmId(alarmId)
        val safeDetail = com.selfcarehero.nativeapp.domain.AlarmEventDiagnosticPolicy.sanitizeTechnicalDetail(detail)
        dao.recordAlarmEventAndPrune(
            AlarmEventEntity(
                timestampMs = timestampMs,
                alarmId = safeId,
                eventType = normalizedType,
                detail = safeDetail
            ),
            maxRows = com.selfcarehero.nativeapp.domain.AlarmEventDiagnosticPolicy.MAX_EVENT_ROWS
        )
    }

    companion object {
        // Shared across all SanctuaryRepository instances so concurrent alarm/UI mutations never overwrite each other
        private val writeMutex = Mutex()
    }
}
