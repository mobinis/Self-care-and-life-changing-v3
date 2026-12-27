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
import com.selfcarehero.nativeapp.domain.PinSecurity
import com.selfcarehero.nativeapp.domain.SM2ReviewOutput
import com.selfcarehero.nativeapp.domain.SanctuaryJson
import com.selfcarehero.nativeapp.domain.SeedDataFactory
import com.selfcarehero.nativeapp.domain.SpacedRepetitionEngine
import com.selfcarehero.nativeapp.domain.XpAndStreakEngine
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.encodeToString
import java.io.File
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.util.Locale

sealed class VaultSafeguardStatus {
    data object NoPriorVault : VaultSafeguardStatus()
    data class ExportSnapshotSaved(val timestampMs: Long) : VaultSafeguardStatus()
    data class RawVaultPreserved(
        val fileName: String,
        val filePath: String,
        val timestampMs: Long,
        val byteCount: Int,
        val sha256Hex: String
    ) : VaultSafeguardStatus()
}

data class GuardedReplaceResult(
    val restoredState: AppState,
    val safeguard: VaultSafeguardStatus
)

class VaultReplacementBlockedException(
    message: String,
    cause: Throwable? = null
) : IllegalStateException(message, cause)

sealed class CompanionStoreLoadResult {
    data object Missing : CompanionStoreLoadResult()
    data class Loaded(val json: String) : CompanionStoreLoadResult()
    data class DecryptFailed(val cause: Throwable) : CompanionStoreLoadResult()
}

sealed class VaultLoadState {
    data object Loading : VaultLoadState()
    data object Missing : VaultLoadState()
    data class Ready(val state: AppState) : VaultLoadState()
    data class LockedOrCorrupt(val cause: Throwable) : VaultLoadState()
}

class SanctuaryRepository(
    context: Context,
    private val atRestCipher: JournalTextCipher = AndroidKeystoreJournalCipher.default(),
    customDb: AppDatabase? = null,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) {
    private val appContext = context.applicationContext
    val db: AppDatabase = customDb ?: AppDatabase.getInstance(appContext)
    val dao: SanctuaryDao = db.sanctuaryDao()
    val settingsStore: SettingsDataStore = SettingsDataStore(appContext)

    @Volatile
    private var lastValidAppState: AppState? = null

    private data class CachedEncryptedJournal(
        val contentDigestHex: String,
        val encryptedText: String,
        val encryptedJson: String
    )

    private val journalCacheLock = Any()
    private val encryptedJournalCache = object : LinkedHashMap<String, CachedEncryptedJournal>(
        128,
        0.75f,
        true
    ) {
        override fun removeEldestEntry(
            eldest: MutableMap.MutableEntry<String, CachedEncryptedJournal>?
        ): Boolean = size > MAX_ENCRYPTED_JOURNAL_CACHE
    }

    internal fun journalEncryptionCacheSize(): Int = synchronized(journalCacheLock) {
        encryptedJournalCache.size
    }

    private fun encryptJournalEntityWithCache(entry: com.selfcarehero.nativeapp.domain.JournalEntry): JournalEntryEntity {
        val rawJson = SanctuaryJson.encodeToString(entry)
        val digestHex = sha256Hex("${entry.t}\u0000$rawJson".toByteArray(StandardCharsets.UTF_8))
        val cached = synchronized(journalCacheLock) {
            encryptedJournalCache[entry.id]?.takeIf { it.contentDigestHex == digestHex }
        }
        val encryptedText: String
        val encryptedJson: String
        if (cached != null) {
            encryptedText = cached.encryptedText
            encryptedJson = cached.encryptedJson
        } else {
            encryptedText = atRestCipher.encrypt(entry.t)
            encryptedJson = atRestCipher.encrypt(rawJson)
            synchronized(journalCacheLock) {
                encryptedJournalCache[entry.id] = CachedEncryptedJournal(
                    contentDigestHex = digestHex,
                    encryptedText = encryptedText,
                    encryptedJson = encryptedJson
                )
            }
        }
        return JournalEntryEntity(
            id = entry.id,
            dateStr = entry.d,
            mood = entry.m,
            text = encryptedText,
            tagsCsv = entry.g.joinToString(","),
            sessionDate = entry.timeBlockingSessionDate,
            jsonPayload = encryptedJson
        )
    }

    /**
     * Explicit typed observation contract distinguishing Loading, Missing (fresh install),
     * Ready (decrypted user vault), and LockedOrCorrupt (decrypt/decode failure).
     */
    val vaultLoadStateFlow: Flow<VaultLoadState> = dao.observePrimaryVault()
        .map { vault ->
            if (vault == null) {
                VaultLoadState.Missing
            } else {
                try {
                    val decodedJson = atRestCipher.decrypt(vault.fullStateJson)
                    val decoded = SanctuaryJson.decodeFromString(AppState.serializer(), decodedJson)
                    lastValidAppState = decoded
                    VaultLoadState.Ready(decoded)
                } catch (ce: kotlinx.coroutines.CancellationException) {
                    throw ce
                } catch (err: Exception) {
                    VaultLoadState.LockedOrCorrupt(err)
                }
            }
        }
        .flowOn(ioDispatcher)

    internal fun mapVaultLoadStateToAppState(loadState: VaultLoadState): AppState = when (loadState) {
        is VaultLoadState.Ready -> loadState.state
        is VaultLoadState.Missing -> SeedDataFactory.createInitialState().also { lastValidAppState = it }
        // Fail closed: never present synthetic seed progress or stale cached data when the encrypted
        // vault is unreadable; UI recovery screens key off VaultLoadState.LockedOrCorrupt + stateLoadError.
        is VaultLoadState.LockedOrCorrupt -> AppState()
        is VaultLoadState.Loading -> lastValidAppState ?: AppState()
    }

    val appStateFlow: Flow<AppState> = vaultLoadStateFlow.map(::mapVaultLoadStateToAppState)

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
        val existingPrefs = settingsStore.getSnapshot()
        val initial = if (
            existingPrefs.pinLockEnabled &&
            existingPrefs.pinHash.isNotBlank() &&
            PinSecurity.isValidStoredHashFormat(existingPrefs.pinHash)
        ) {
            seed.copy(
                pinLockEnabled = true,
                pinHash = existingPrefs.pinHash,
                lockAppLaunch = existingPrefs.lockAppLaunch,
                lockJournal = existingPrefs.lockJournal,
                lockUrges = existingPrefs.lockUrges,
                lockReviews = existingPrefs.lockReviews,
                biometricUnlockEnabled = existingPrefs.biometricUnlockEnabled
            )
        } else {
            seed
        }
        persistFullState(initial)
        return initial
    }

    suspend fun getCurrentAppStateSync(): AppState = ensureInitialized()

    suspend fun persistFullState(
        state: AppState,
        importSource: String? = null,
        nowMs: Long = System.currentTimeMillis(),
        syncSettings: Boolean = true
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

        val existingAlarmsById = dao.getAllAlarmsSync().associateBy { it.id }
        val alarms = buildList {
            val defaultMode = migrated.adaptiveReminderSettings?.defaultDeliveryMode ?: "normal"
            migrated.multiDayAlarms.orEmpty().forEach { m ->
                val entityId = "mda:${m.id}"
                val prev = existingAlarmsById[entityId]
                add(
                    AlarmReminderEntity(
                        id = entityId,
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
                        lastFiredEpochMs = prev?.lastFiredEpochMs,
                        lastTriggerStatus = prev?.lastTriggerStatus ?: "scheduled",
                        jsonPayload = SanctuaryJson.encodeToString(m)
                    )
                )
            }
            migrated.rm.forEach { a ->
                val entityId = "rm:${a.id}"
                val prev = existingAlarmsById[entityId]
                add(
                    AlarmReminderEntity(
                        id = entityId,
                        sourceType = "alert_item",
                        label = a.n,
                        enabled = a.active != false,
                        deliveryMode = a.deliveryMode ?: defaultMode,
                        timesCsv = (a.times ?: listOf(a.tm)).joinToString(","),
                        intervalDays = 1,
                        startDate = prev?.startDate?.takeIf { it.isNotBlank() } ?: DateTimeUtils.todayStr(),
                        targetDate = null,
                        daysOfWeekCsv = a.days.orEmpty().joinToString(","),
                        perDayTimesJson = null,
                        snoozeMinutes = 10,
                        vibrationPattern = "pulse",
                        customMessage = a.medNote ?: a.skillName,
                        nextTriggerEpochMs = AlarmNextTriggerCalculator.computeNextTriggerMs(a, nowMs),
                        lastFiredEpochMs = prev?.lastFiredEpochMs,
                        lastTriggerStatus = prev?.lastTriggerStatus ?: "scheduled",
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
            encryptJournalEntityWithCache(j)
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
        if (syncSettings) {
            settingsStore.syncFromAppState(migrated, importSource = importSource, nowMs = nowMs)
        }
    }

    suspend fun loadEncryptedCompanionStoreChecked(key: String): CompanionStoreLoadResult {
        val entity = dao.getCompanionStoreSync(key) ?: return CompanionStoreLoadResult.Missing
        return try {
            CompanionStoreLoadResult.Loaded(atRestCipher.decrypt(entity.payloadJson))
        } catch (err: Exception) {
            if (entity.payloadJson.startsWith("enc_v1:")) {
                CompanionStoreLoadResult.DecryptFailed(err)
            } else {
                CompanionStoreLoadResult.Loaded(entity.payloadJson)
            }
        }
    }

    suspend fun loadEncryptedCompanionStore(key: String): String? {
        return when (val result = loadEncryptedCompanionStoreChecked(key)) {
            is CompanionStoreLoadResult.Loaded -> result.json
            is CompanionStoreLoadResult.Missing,
            is CompanionStoreLoadResult.DecryptFailed -> null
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

    private suspend fun getReadableStateForDiffOrNull(): AppState? {
        return try {
            getCurrentAppStateSync()
        } catch (ce: kotlinx.coroutines.CancellationException) {
            throw ce
        } catch (_: Exception) {
            null
        }
    }

    suspend fun previewImportJson(rawJson: String): BackupValidationResult {
        val current = getReadableStateForDiffOrNull()
        return BackupEngine.validateAndPrepareImport(rawJson, current)
    }

    suspend fun previewEncryptedArchive(archiveBytes: ByteArray, passphrase: String): BackupValidationResult {
        val current = getReadableStateForDiffOrNull()
        return EncryptedBackupCodec.decryptBackupArchive(archiveBytes, passphrase, currentState = current)
    }

    suspend fun inspectVaultDriftReadOnly(): VaultDriftReport {
        return VaultDriftDiagnostics.inspectReadOnly(db = db, atRestCipher = atRestCipher)
    }

    suspend fun buildEncryptedArchiveBytes(passphrase: String): ByteArray {
        val current = getCurrentAppStateSync()
        return EncryptedBackupCodec.encryptBackupArchive(current, passphrase)
    }

    suspend fun <T> withStateLock(block: suspend () -> T): T = writeMutex.withLock {
        block()
    }

    /**
     * Replaces the primary vault only after a durable safeguard succeeds under writeMutex:
     * - If no vault row exists yet, proceeds with [VaultSafeguardStatus.NoPriorVault].
     * - If the existing vault decrypts cleanly, requires [saveHealthySnapshot] to succeed.
     * - If the existing vault is unreadable, requires [preserveUnreadableVault] to succeed AND
     *   independently verifies the preserved file on disk matches the exact original bytes & SHA-256.
     */
    suspend fun replaceVaultWithSafeguard(
        nextState: AppState,
        importSource: String,
        saveHealthySnapshot: (suspend (AppState) -> Result<Long>)? = null,
        preserveUnreadableVault: (suspend (StateVaultEntity) -> Result<VaultSafeguardStatus.RawVaultPreserved>)? = null,
        checksumVerified: Boolean? = null,
        nowMs: Long = System.currentTimeMillis()
    ): Result<GuardedReplaceResult> = writeMutex.withLock {
        if (checksumVerified == false) {
            return@withLock Result.failure(
                IllegalArgumentException("Backup integrity checksum mismatch. Import rejected to protect your vault.")
            )
        }
        val existingVault = dao.getPrimaryVaultSync()
        var existingHealthyState: AppState? = null
        val safeguard: VaultSafeguardStatus = if (existingVault == null) {
            VaultSafeguardStatus.NoPriorVault
        } else {
            var healthyState: AppState? = null
            var readFailure: Exception? = null
            try {
                val decodedJson = atRestCipher.decrypt(existingVault.fullStateJson)
                healthyState = SanctuaryJson.decodeFromString(AppState.serializer(), decodedJson)
                existingHealthyState = healthyState
            } catch (ce: kotlinx.coroutines.CancellationException) {
                throw ce
            } catch (err: Exception) {
                readFailure = err
            }

            if (healthyState != null) {
                val saver = saveHealthySnapshot
                    ?: return@withLock Result.failure(
                        VaultReplacementBlockedException(
                            "Replacement blocked: pre-import backup safeguard is unavailable."
                        )
                    )
                val ts = saver(healthyState).getOrElse { err ->
                    return@withLock Result.failure(
                        VaultReplacementBlockedException(
                            "Could not save and verify a pre-import restore point (${err.message ?: "storage error"}). Your existing vault was not changed.",
                            err
                        )
                    )
                }
                VaultSafeguardStatus.ExportSnapshotSaved(ts)
            } else {
                val preserver = preserveUnreadableVault
                    ?: return@withLock Result.failure(
                        VaultReplacementBlockedException(
                            "Existing encrypted vault is unreadable and no verified raw-payload preservation safeguard is configured. Your original vault data was left untouched.",
                            readFailure
                        )
                    )
                val preserved = preserver(existingVault).getOrElse { err ->
                    return@withLock Result.failure(
                        VaultReplacementBlockedException(
                            "Existing encrypted vault is unreadable and preserving the original encrypted payload failed (${err.message ?: "storage error"}). Your original vault data was left untouched.",
                            err
                        )
                    )
                }
                val expectedBytes = existingVault.fullStateJson.toByteArray(StandardCharsets.UTF_8)
                val expectedSha = sha256Hex(expectedBytes)
                val expectedDir = runCatching { File(appContext.filesDir, RESTORE_POINTS_DIR).canonicalFile }.getOrNull()
                val preservedCanonical = if (preserved.filePath.isNotBlank()) {
                    runCatching { File(preserved.filePath).canonicalFile }.getOrNull()
                } else {
                    null
                }
                val inAllowedDir = expectedDir != null &&
                    expectedDir.exists() &&
                    expectedDir.isDirectory &&
                    preservedCanonical != null &&
                    preservedCanonical.parentFile == expectedDir
                val verified = inAllowedDir &&
                    preservedCanonical != null &&
                    preservedCanonical.exists() &&
                    preservedCanonical.isFile &&
                    preservedCanonical.canRead() &&
                    preserved.byteCount == expectedBytes.size &&
                    preserved.sha256Hex == expectedSha &&
                    verifyPreservedFileMatchesBytes(preservedCanonical, expectedBytes, expectedSha)
                if (!verified) {
                    return@withLock Result.failure(
                        VaultReplacementBlockedException(
                            "Existing encrypted vault is unreadable and the preserved copy could not be verified on disk. Your original vault data was left untouched.",
                            readFailure
                        )
                    )
                }
                preserved
            }
        }
        val settings = settingsStore.getSnapshot()
        val securityTemplate = existingHealthyState?.let { healthy ->
            healthy
        } ?: AppState(
            pinLockEnabled = settings.pinLockEnabled,
            pinHash = settings.pinHash,
            lockAppLaunch = settings.lockAppLaunch,
            lockJournal = settings.lockJournal,
            lockUrges = settings.lockUrges,
            lockReviews = settings.lockReviews,
            biometricUnlockEnabled = settings.biometricUnlockEnabled
        )
        val portableNext = BackupEngine.sanitizePortableState(nextState)
        val securedNext = BackupEngine.withDeviceSecurity(portableNext, securityTemplate)
        persistFullState(securedNext, importSource = importSource, nowMs = nowMs)
        Result.success(GuardedReplaceResult(restoredState = securedNext, safeguard = safeguard))
    }

    suspend fun commitValidatedImport(
        validation: BackupValidationResult,
        saveHealthySnapshot: (suspend (AppState) -> Result<Long>)? = null,
        preserveUnreadableVault: (suspend (StateVaultEntity) -> Result<VaultSafeguardStatus.RawVaultPreserved>)? = null
    ): Result<AppState> {
        val parsed = validation.parsedState
        if (!validation.valid || parsed == null) {
            return Result.failure(IllegalArgumentException(validation.error ?: "Invalid backup payload"))
        }
        if (validation.checksumVerified == false) {
            return Result.failure(
                IllegalArgumentException("Backup integrity checksum mismatch. Import rejected to protect your vault.")
            )
        }
        return if (saveHealthySnapshot != null || preserveUnreadableVault != null) {
            replaceVaultWithSafeguard(
                nextState = parsed,
                importSource = validation.sourceFormat,
                saveHealthySnapshot = saveHealthySnapshot,
                preserveUnreadableVault = preserveUnreadableVault,
                checksumVerified = validation.checksumVerified
            ).map { it.restoredState }
        } else {
            writeMutex.withLock {
                val existingVault = dao.getPrimaryVaultSync()
                var healthyExisting: AppState? = null
                if (existingVault != null) {
                    try {
                        val decodedJson = atRestCipher.decrypt(existingVault.fullStateJson)
                        healthyExisting = SanctuaryJson.decodeFromString(AppState.serializer(), decodedJson)
                    } catch (ce: kotlinx.coroutines.CancellationException) {
                        throw ce
                    } catch (err: Exception) {
                        return@withLock Result.failure(
                            VaultReplacementBlockedException(
                                "Existing encrypted vault is unreadable and no verified raw-payload preservation safeguard was supplied. Your original vault data was left untouched.",
                                err
                            )
                        )
                    }
                }
                val settings = settingsStore.getSnapshot()
                val securityTemplate = healthyExisting ?: AppState(
                    pinLockEnabled = settings.pinLockEnabled,
                    pinHash = settings.pinHash,
                    lockAppLaunch = settings.lockAppLaunch,
                    lockJournal = settings.lockJournal,
                    lockUrges = settings.lockUrges,
                    lockReviews = settings.lockReviews,
                    biometricUnlockEnabled = settings.biometricUnlockEnabled
                )
                val secured = BackupEngine.withDeviceSecurity(BackupEngine.sanitizePortableState(parsed), securityTemplate)
                persistFullState(secured, importSource = validation.sourceFormat)
                Result.success(secured)
            }
        }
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
        private const val RESTORE_POINTS_DIR = "restore_points"
        internal const val MAX_ENCRYPTED_JOURNAL_CACHE = 1024

        internal fun verifyPreservedFileMatchesBytes(
            file: File,
            expectedBytes: ByteArray,
            expectedShaHex: String
        ): Boolean = runCatching {
            val digest = MessageDigest.getInstance("SHA-256")
            val buffer = ByteArray(8192)
            var offset = 0
            var matches = true
            file.inputStream().use { input ->
                while (true) {
                    val read = input.read(buffer)
                    if (read <= 0) break
                    if (offset + read > expectedBytes.size) {
                        matches = false
                        break
                    }
                    for (i in 0 until read) {
                        if (buffer[i] != expectedBytes[offset + i]) {
                            matches = false
                            break
                        }
                    }
                    if (!matches) break
                    digest.update(buffer, 0, read)
                    offset += read
                }
            }
            if (!matches || offset != expectedBytes.size) {
                return@runCatching false
            }
            val computedSha = digest.digest().joinToString("") { "%02x".format(Locale.ROOT, it) }
            computedSha == expectedShaHex
        }.getOrDefault(false)

        private fun sha256Hex(bytes: ByteArray): String {
            val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
            val sb = StringBuilder(digest.size * 2)
            for (b in digest) {
                sb.append(String.format(Locale.ROOT, "%02x", b))
            }
            return sb.toString()
        }
    }
}
