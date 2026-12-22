package com.selfcarehero.nativeapp.data

import androidx.room.withTransaction
import com.selfcarehero.nativeapp.domain.AlarmEventDiagnosticPolicy
import com.selfcarehero.nativeapp.domain.AlarmInstanceState
import com.selfcarehero.nativeapp.domain.AlertItem
import com.selfcarehero.nativeapp.domain.AppState
import com.selfcarehero.nativeapp.domain.BackupEngine
import com.selfcarehero.nativeapp.domain.EcosystemRippleEvent
import com.selfcarehero.nativeapp.domain.FutureHorizonPlan
import com.selfcarehero.nativeapp.domain.JournalEntry
import com.selfcarehero.nativeapp.domain.JournalTextCipher
import com.selfcarehero.nativeapp.domain.LearnedItem
import com.selfcarehero.nativeapp.domain.MultiDayAlarm
import com.selfcarehero.nativeapp.domain.NodeItem
import com.selfcarehero.nativeapp.domain.SanctuaryJson
import com.selfcarehero.nativeapp.domain.TimeBlockTask
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.serializer
import kotlin.math.abs

enum class VaultDriftStatus {
    CONSISTENT,
    DRIFT_DETECTED,
    INCOMPLETE_COMPARISON,
    DIAGNOSTIC_ERROR
}

enum class DriftDomainRole {
    MIRRORED_FROM_VAULT,
    COMPANION_ENCRYPTED_STORE,
    OPERATIONAL_DERIVED,
    OPERATIONAL_EVENT_LOG
}

enum class DriftProblemCode {
    VAULT_MISSING,
    VAULT_DECRYPT_FAILED,
    VAULT_EMPTY_OR_MALFORMED_JSON,
    UNSUPPORTED_SCHEMA_VERSION,
    MISSING_IN_TABLE,
    EXTRA_IN_TABLE,
    FIELD_MISMATCH,
    PAYLOAD_MISMATCH,
    PAYLOAD_MALFORMED,
    DUPLICATE_ID_IN_VAULT,
    DUPLICATE_KEY_IN_TABLE,
    INVALID_RELATIONSHIP,
    DECRYPT_FAILED,
    INVALID_OPERATIONAL_ROW,
    RETENTION_CAP_EXCEEDED
}

/**
 * Strictly non-PII aggregate finding for a single domain table.
 * Never carries titles, journal text, notes, URLs, emails, PINs, hashes, or raw JSON.
 */
data class DomainDriftFinding(
    val tableName: String,
    val role: DriftDomainRole,
    val status: VaultDriftStatus,
    val expectedCount: Int?,
    val actualCount: Int,
    val missingCount: Int = 0,
    val extraCount: Int = 0,
    val fieldMismatchCount: Int = 0,
    val payloadMismatchCount: Int = 0,
    val malformedCount: Int = 0,
    val duplicateCount: Int = 0,
    val relationshipWarningCount: Int = 0,
    val problemCodes: Set<DriftProblemCode> = emptySet()
)

data class VaultDriftReport(
    val status: VaultDriftStatus,
    val vaultSchemaVersion: Int? = null,
    val appStateVersion: Int? = null,
    val findings: List<DomainDriftFinding> = emptyList(),
    val problemCodes: Set<DriftProblemCode> = emptySet(),
    val errorClassName: String? = null
) {
    fun toSafeSummaryLine(): String {
        val drifted = findings.filter { it.status == VaultDriftStatus.DRIFT_DETECTED }.map { it.tableName }
        val incomplete = findings.filter { it.status == VaultDriftStatus.INCOMPLETE_COMPARISON }.map { it.tableName }
        return buildString {
            append("status=${status.name}")
            if (appStateVersion != null) append(" stateV=$appStateVersion")
            if (vaultSchemaVersion != null) append(" vaultSchema=$vaultSchemaVersion")
            append(" domainsChecked=${findings.size}")
            if (drifted.isNotEmpty()) append(" drifted=${drifted.joinToString(",")}")
            if (incomplete.isNotEmpty()) append(" incomplete=${incomplete.joinToString(",")}")
            if (problemCodes.isNotEmpty()) append(" codes=${problemCodes.joinToString(",") { it.name }}")
            if (errorClassName != null) append(" error=$errorClassName")
        }
    }
}

/**
 * Strictly read-only Room v5 dual-truth drift diagnostic comparing `state_vault.fullStateJson`
 * against all 12 non-vault Room tables semantically (never raw JSON string equality).
 *
 * Zero writes, zero auto-reconciliation, zero PII/secrets in output.
 */
object VaultDriftDiagnostics {
    private const val DOUBLE_TOLERANCE = 1e-6
    private val VALID_ALARM_STATES = AlarmInstanceState.entries.map { it.name }.toSet()
    private val perDayTimesSerializer = MapSerializer(Int.serializer(), ListSerializer(String.serializer()))

    suspend fun inspectReadOnly(
        db: AppDatabase,
        atRestCipher: JournalTextCipher
    ): VaultDriftReport {
        return try {
            db.withTransaction {
                val dao = db.sanctuaryDao()
                val vault = dao.getPrimaryVaultSync()
                    ?: return@withTransaction VaultDriftReport(
                        status = VaultDriftStatus.INCOMPLETE_COMPARISON,
                        problemCodes = setOf(DriftProblemCode.VAULT_MISSING)
                    )

                val decodedJson = try {
                    atRestCipher.decrypt(vault.fullStateJson)
                } catch (ce: CancellationException) {
                    throw ce
                } catch (_: Exception) {
                    return@withTransaction VaultDriftReport(
                        status = VaultDriftStatus.INCOMPLETE_COMPARISON,
                        vaultSchemaVersion = vault.schemaVersion,
                        problemCodes = setOf(DriftProblemCode.VAULT_DECRYPT_FAILED)
                    )
                }

                if (decodedJson.isBlank()) {
                    return@withTransaction VaultDriftReport(
                        status = VaultDriftStatus.INCOMPLETE_COMPARISON,
                        vaultSchemaVersion = vault.schemaVersion,
                        problemCodes = setOf(DriftProblemCode.VAULT_EMPTY_OR_MALFORMED_JSON)
                    )
                }

                val state = try {
                    SanctuaryJson.decodeFromString(AppState.serializer(), decodedJson)
                } catch (ce: CancellationException) {
                    throw ce
                } catch (_: Exception) {
                    return@withTransaction VaultDriftReport(
                        status = VaultDriftStatus.INCOMPLETE_COMPARISON,
                        vaultSchemaVersion = vault.schemaVersion,
                        problemCodes = setOf(DriftProblemCode.VAULT_EMPTY_OR_MALFORMED_JSON)
                    )
                }

                if (state.v <= 0 || state.v > BackupEngine.STORAGE_VERSION) {
                    return@withTransaction VaultDriftReport(
                        status = VaultDriftStatus.INCOMPLETE_COMPARISON,
                        vaultSchemaVersion = vault.schemaVersion,
                        appStateVersion = state.v,
                        problemCodes = setOf(DriftProblemCode.UNSUPPORTED_SCHEMA_VERSION)
                    )
                }

                val findings = listOf(
                    compareSkillNodes(state, dao.getSkillNodesSync()),
                    compareXpEvents(state, dao.getXpEventsSync()),
                    compareTimeBlocks(state, dao.getTimeBlocksSync()),
                    compareAlarmReminders(state, dao.getAllAlarmsSync()),
                    compareFuturePlans(state, dao.getFuturePlansSync()),
                    compareLearnedItems(state, dao.getLearnedItemsSync()),
                    compareJournalEntries(state, dao.getJournalEntriesSync(), atRestCipher),
                    compareFrictionLogs(state, dao.getFrictionLogsSync()),
                    compareEcosystemFeed(state, dao.getAllEcosystemFeedSync()),
                    inspectCompanionStores(dao.getAllCompanionStoresSync(), atRestCipher),
                    inspectAlarmInstances(state, dao.getAlarmInstancesSync()),
                    inspectAlarmEvents(dao.getLatestAlarmEventsSync(limit = AlarmEventDiagnosticPolicy.MAX_EVENT_ROWS + 50), dao.getAlarmEventsCountSync())
                )

                val allCodes = findings.flatMapTo(linkedSetOf()) { it.problemCodes }
                val overallStatus = when {
                    findings.any { it.status == VaultDriftStatus.DIAGNOSTIC_ERROR } -> VaultDriftStatus.DIAGNOSTIC_ERROR
                    findings.any { it.status == VaultDriftStatus.DRIFT_DETECTED } -> VaultDriftStatus.DRIFT_DETECTED
                    findings.any { it.status == VaultDriftStatus.INCOMPLETE_COMPARISON } -> VaultDriftStatus.INCOMPLETE_COMPARISON
                    else -> VaultDriftStatus.CONSISTENT
                }
                VaultDriftReport(
                    status = overallStatus,
                    vaultSchemaVersion = vault.schemaVersion,
                    appStateVersion = state.v,
                    findings = findings,
                    problemCodes = allCodes
                )
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (err: Throwable) {
            VaultDriftReport(
                status = VaultDriftStatus.DIAGNOSTIC_ERROR,
                errorClassName = err::class.java.simpleName
            )
        }
    }

    private fun compareSkillNodes(state: AppState, rows: List<SkillNodeEntity>): DomainDriftFinding {
        val codes = linkedSetOf<DriftProblemCode>()
        val expectedList = state.nodes
        val expectedById = linkedMapOf<String, NodeItem>()
        var dupCount = 0
        for (n in expectedList) {
            if (expectedById.containsKey(n.id)) dupCount++
            expectedById[n.id] = n
        }
        if (dupCount > 0) codes += DriftProblemCode.DUPLICATE_ID_IN_VAULT

        val actualById = rows.associateBy { it.id }
        val missing = expectedById.keys.count { it !in actualById }
        val extra = actualById.keys.count { it !in expectedById }
        if (missing > 0) codes += DriftProblemCode.MISSING_IN_TABLE
        if (extra > 0) codes += DriftProblemCode.EXTRA_IN_TABLE

        var fieldMismatch = 0
        var payloadMismatch = 0
        var malformed = 0
        for ((id, exp) in expectedById) {
            val row = actualById[id] ?: continue
            val colsMatch = row.parentId == exp.p &&
                row.emoji == exp.e &&
                row.name == exp.n &&
                row.kind == exp.k &&
                row.goal == exp.g &&
                row.nature == exp.nature &&
                row.importance == exp.importance &&
                row.routineTime == exp.routineTime &&
                row.ifThenAnchor == exp.ifThenAnchor
            if (!colsMatch) {
                fieldMismatch++
                codes += DriftProblemCode.FIELD_MISMATCH
            }
            val decoded = decodeOrNull(row.jsonPayload, NodeItem.serializer())
            if (decoded == null) {
                malformed++
                codes += DriftProblemCode.PAYLOAD_MALFORMED
            } else if (decoded != exp) {
                payloadMismatch++
                codes += DriftProblemCode.PAYLOAD_MISMATCH
            }
        }

        val validParents = expectedById.keys + setOf("0", "pillars_root", "")
        val orphanCount = expectedById.values.count { it.p !in validParents }

        return buildMirroredFinding(
            tableName = "skill_nodes",
            expectedCount = expectedList.size,
            actualCount = rows.size,
            missing = missing,
            extra = extra,
            fieldMismatch = fieldMismatch,
            payloadMismatch = payloadMismatch,
            malformed = malformed,
            duplicates = dupCount,
            relationshipWarnings = orphanCount,
            codes = codes
        )
    }

    private data class XpEventKey(
        val timestamp: Long,
        val dateStr: String,
        val nodeId: String,
        val countDelta: Int,
        val xpDelta: Int
    )

    private fun compareXpEvents(state: AppState, rows: List<XpEventEntity>): DomainDriftFinding {
        val codes = linkedSetOf<DriftProblemCode>()
        val expectedCounts = mutableMapOf<XpEventKey, Int>()
        for (e in state.ev) {
            val key = XpEventKey(e.t, e.d, e.n, e.c, e.x)
            expectedCounts[key] = (expectedCounts[key] ?: 0) + 1
        }
        val actualCounts = mutableMapOf<XpEventKey, Int>()
        for (r in rows) {
            val key = XpEventKey(r.timestamp, r.dateStr, r.nodeId, r.countDelta, r.xpDelta)
            actualCounts[key] = (actualCounts[key] ?: 0) + 1
        }
        var missing = 0
        var extra = 0
        val allKeys = expectedCounts.keys + actualCounts.keys
        for (k in allKeys) {
            val exp = expectedCounts[k] ?: 0
            val act = actualCounts[k] ?: 0
            if (exp > act) missing += (exp - act)
            if (act > exp) extra += (act - exp)
        }
        if (missing > 0) codes += DriftProblemCode.MISSING_IN_TABLE
        if (extra > 0) codes += DriftProblemCode.EXTRA_IN_TABLE

        val knownNodeIds = state.nodes.mapTo(mutableSetOf()) { it.id }
        val nonNodeEventCount = state.ev.count { it.n !in knownNodeIds }

        return buildMirroredFinding(
            tableName = "xp_events",
            expectedCount = state.ev.size,
            actualCount = rows.size,
            missing = missing,
            extra = extra,
            relationshipWarnings = nonNodeEventCount,
            codes = codes
        )
    }

    private fun compareTimeBlocks(state: AppState, rows: List<TimeBlockEntity>): DomainDriftFinding {
        val codes = linkedSetOf<DriftProblemCode>()
        val expectedList = state.timeBlocks.orEmpty()
        val expectedById = linkedMapOf<String, TimeBlockTask>()
        var dupCount = 0
        for (tb in expectedList) {
            if (expectedById.containsKey(tb.id)) dupCount++
            expectedById[tb.id] = tb
        }
        if (dupCount > 0) codes += DriftProblemCode.DUPLICATE_ID_IN_VAULT

        val actualById = rows.associateBy { it.id }
        val missing = expectedById.keys.count { it !in actualById }
        val extra = actualById.keys.count { it !in expectedById }
        if (missing > 0) codes += DriftProblemCode.MISSING_IN_TABLE
        if (extra > 0) codes += DriftProblemCode.EXTRA_IN_TABLE

        var fieldMismatch = 0
        var payloadMismatch = 0
        var malformed = 0
        for ((id, exp) in expectedById) {
            val row = actualById[id] ?: continue
            val colsMatch = row.dateStr == exp.date &&
                row.scheduledTime == exp.scheduledTime &&
                row.plannedEndTime == exp.plannedEndTime &&
                row.title == exp.title &&
                row.category == exp.category &&
                row.estimatedMinutes == exp.estimatedDurationMinutes &&
                row.actualMinutes == exp.actualDurationMinutes &&
                row.completed == exp.completed &&
                row.inTimeline == exp.inTimeline &&
                row.reminderEnabled == (exp.reminderEnabled == true) &&
                row.hardAlarmEnabled == (exp.hardAlarmEnabled == true) &&
                row.parentRangeId == exp.parentRangeId &&
                row.orderInSeries == (exp.orderInSeries ?: 0)
            if (!colsMatch) {
                fieldMismatch++
                codes += DriftProblemCode.FIELD_MISMATCH
            }
            val decoded = decodeOrNull(row.jsonPayload, TimeBlockTask.serializer())
            if (decoded == null) {
                malformed++
                codes += DriftProblemCode.PAYLOAD_MALFORMED
            } else if (decoded != exp) {
                payloadMismatch++
                codes += DriftProblemCode.PAYLOAD_MISMATCH
            }
        }

        return buildMirroredFinding(
            tableName = "time_blocks",
            expectedCount = expectedList.size,
            actualCount = rows.size,
            missing = missing,
            extra = extra,
            fieldMismatch = fieldMismatch,
            payloadMismatch = payloadMismatch,
            malformed = malformed,
            duplicates = dupCount,
            codes = codes
        )
    }

    private fun compareAlarmReminders(state: AppState, rows: List<AlarmReminderEntity>): DomainDriftFinding {
        val codes = linkedSetOf<DriftProblemCode>()
        val defaultMode = state.adaptiveReminderSettings?.defaultDeliveryMode ?: "normal"
        val expectedMda = linkedMapOf<String, MultiDayAlarm>()
        val expectedRm = linkedMapOf<String, AlertItem>()
        var dupCount = 0

        for (m in state.multiDayAlarms.orEmpty()) {
            val entityId = "mda:${m.id}"
            if (expectedMda.containsKey(entityId)) dupCount++
            expectedMda[entityId] = m
        }
        for (a in state.rm) {
            val entityId = "rm:${a.id}"
            if (expectedRm.containsKey(entityId)) dupCount++
            expectedRm[entityId] = a
        }
        if (dupCount > 0) codes += DriftProblemCode.DUPLICATE_ID_IN_VAULT

        val expectedIds = expectedMda.keys + expectedRm.keys
        val actualById = rows.associateBy { it.id }
        val missing = expectedIds.count { it !in actualById }
        val extra = actualById.keys.count { it !in expectedIds }
        if (missing > 0) codes += DriftProblemCode.MISSING_IN_TABLE
        if (extra > 0) codes += DriftProblemCode.EXTRA_IN_TABLE

        var fieldMismatch = 0
        var payloadMismatch = 0
        var malformed = 0

        for ((id, m) in expectedMda) {
            val row = actualById[id] ?: continue
            val decodedPerDay = row.perDayTimesJson?.let { decodeOrNull(it, perDayTimesSerializer) }
            val perDayMatches = (m.perDayTimes == null && row.perDayTimesJson == null) ||
                (m.perDayTimes != null && decodedPerDay == m.perDayTimes)
            val colsMatch = row.sourceType == "multi_day_alarm" &&
                row.label == m.label.ifBlank { "Multi-Day Alarm" } &&
                row.enabled == m.enabled &&
                row.deliveryMode == (m.deliveryMode ?: defaultMode) &&
                row.timesCsv == m.times.joinToString(",") &&
                row.intervalDays == m.intervalDays &&
                row.startDate == m.startDate &&
                row.targetDate == m.targetDate &&
                row.daysOfWeekCsv == m.daysOfWeek.orEmpty().joinToString(",") &&
                perDayMatches &&
                row.snoozeMinutes == (m.snoozeDurationMinutes ?: 10) &&
                row.vibrationPattern == (m.vibrationPattern ?: "pulse") &&
                row.customMessage == m.customMessage
            if (!colsMatch) {
                fieldMismatch++
                codes += DriftProblemCode.FIELD_MISMATCH
            }
            val decoded = decodeOrNull(row.jsonPayload, MultiDayAlarm.serializer())
            if (decoded == null) {
                malformed++
                codes += DriftProblemCode.PAYLOAD_MALFORMED
            } else if (decoded != m) {
                payloadMismatch++
                codes += DriftProblemCode.PAYLOAD_MISMATCH
            }
        }

        for ((id, a) in expectedRm) {
            val row = actualById[id] ?: continue
            val colsMatch = row.sourceType == "alert_item" &&
                row.label == a.n &&
                row.enabled == (a.active != false) &&
                row.deliveryMode == (a.deliveryMode ?: defaultMode) &&
                row.timesCsv == (a.times ?: listOf(a.tm)).joinToString(",") &&
                row.intervalDays == 1 &&
                row.startDate.isNotBlank() &&
                row.targetDate == null &&
                row.daysOfWeekCsv == a.days.orEmpty().joinToString(",") &&
                row.perDayTimesJson == null &&
                row.snoozeMinutes == 10 &&
                row.vibrationPattern == "pulse" &&
                row.customMessage == (a.medNote ?: a.skillName)
            if (!colsMatch) {
                fieldMismatch++
                codes += DriftProblemCode.FIELD_MISMATCH
            }
            val decoded = decodeOrNull(row.jsonPayload, AlertItem.serializer())
            if (decoded == null) {
                malformed++
                codes += DriftProblemCode.PAYLOAD_MALFORMED
            } else if (decoded != a) {
                payloadMismatch++
                codes += DriftProblemCode.PAYLOAD_MISMATCH
            }
        }

        return buildMirroredFinding(
            tableName = "alarm_reminders",
            expectedCount = state.multiDayAlarms.orEmpty().size + state.rm.size,
            actualCount = rows.size,
            missing = missing,
            extra = extra,
            fieldMismatch = fieldMismatch,
            payloadMismatch = payloadMismatch,
            malformed = malformed,
            duplicates = dupCount,
            codes = codes
        )
    }

    private fun compareFuturePlans(state: AppState, rows: List<FuturePlanEntity>): DomainDriftFinding {
        val codes = linkedSetOf<DriftProblemCode>()
        val expectedList = state.futureHorizonPlans.orEmpty()
        val expectedById = linkedMapOf<String, Pair<Int, FutureHorizonPlan>>()
        var dupCount = 0
        expectedList.forEachIndexed { idx, p ->
            if (expectedById.containsKey(p.id)) dupCount++
            expectedById[p.id] = idx to p
        }
        if (dupCount > 0) codes += DriftProblemCode.DUPLICATE_ID_IN_VAULT

        val actualById = rows.associateBy { it.id }
        val missing = expectedById.keys.count { it !in actualById }
        val extra = actualById.keys.count { it !in expectedById }
        if (missing > 0) codes += DriftProblemCode.MISSING_IN_TABLE
        if (extra > 0) codes += DriftProblemCode.EXTRA_IN_TABLE

        var fieldMismatch = 0
        var payloadMismatch = 0
        var malformed = 0
        for ((id, pair) in expectedById) {
            val (idx, exp) = pair
            val row = actualById[id] ?: continue
            val colsMatch = row.title == exp.title &&
                row.startDate == exp.startDate &&
                row.startTime == exp.startTime &&
                row.status == exp.status &&
                row.category == exp.category &&
                row.priorityIndex == idx
            if (!colsMatch) {
                fieldMismatch++
                codes += DriftProblemCode.FIELD_MISMATCH
            }
            val decoded = decodeOrNull(row.jsonPayload, FutureHorizonPlan.serializer())
            if (decoded == null) {
                malformed++
                codes += DriftProblemCode.PAYLOAD_MALFORMED
            } else if (decoded != exp) {
                payloadMismatch++
                codes += DriftProblemCode.PAYLOAD_MISMATCH
            }
        }

        return buildMirroredFinding(
            tableName = "future_plans",
            expectedCount = expectedList.size,
            actualCount = rows.size,
            missing = missing,
            extra = extra,
            fieldMismatch = fieldMismatch,
            payloadMismatch = payloadMismatch,
            malformed = malformed,
            duplicates = dupCount,
            codes = codes
        )
    }

    private fun compareLearnedItems(state: AppState, rows: List<LearnedItemEntity>): DomainDriftFinding {
        val codes = linkedSetOf<DriftProblemCode>()
        val expectedList = state.learnedItems.orEmpty()
        val expectedById = linkedMapOf<String, LearnedItem>()
        var dupCount = 0
        for (l in expectedList) {
            if (expectedById.containsKey(l.id)) dupCount++
            expectedById[l.id] = l
        }
        if (dupCount > 0) codes += DriftProblemCode.DUPLICATE_ID_IN_VAULT

        val actualById = rows.associateBy { it.id }
        val missing = expectedById.keys.count { it !in actualById }
        val extra = actualById.keys.count { it !in expectedById }
        if (missing > 0) codes += DriftProblemCode.MISSING_IN_TABLE
        if (extra > 0) codes += DriftProblemCode.EXTRA_IN_TABLE

        var fieldMismatch = 0
        var payloadMismatch = 0
        var malformed = 0
        for ((id, exp) in expectedById) {
            val row = actualById[id] ?: continue
            val easeOk = row.easeFactor.isFinite() && exp.easeFactor.isFinite() &&
                abs(row.easeFactor - exp.easeFactor) <= DOUBLE_TOLERANCE
            val colsMatch = row.title == exp.title &&
                row.pillarId == exp.pillarId &&
                row.repetitions == exp.repetitions &&
                easeOk &&
                row.intervalDays == exp.intervalDays &&
                row.nextReviewDate == exp.nextReviewDate &&
                row.masteryLevel == exp.masteryLevel &&
                row.isFavorite == exp.isFavorite
            if (!colsMatch) {
                fieldMismatch++
                codes += DriftProblemCode.FIELD_MISMATCH
            }
            val decoded = decodeOrNull(row.jsonPayload, LearnedItem.serializer())
            if (decoded == null) {
                malformed++
                codes += DriftProblemCode.PAYLOAD_MALFORMED
            } else if (decoded != exp) {
                payloadMismatch++
                codes += DriftProblemCode.PAYLOAD_MISMATCH
            }
        }

        return buildMirroredFinding(
            tableName = "learned_items",
            expectedCount = expectedList.size,
            actualCount = rows.size,
            missing = missing,
            extra = extra,
            fieldMismatch = fieldMismatch,
            payloadMismatch = payloadMismatch,
            malformed = malformed,
            duplicates = dupCount,
            codes = codes
        )
    }

    private fun compareJournalEntries(
        state: AppState,
        rows: List<JournalEntryEntity>,
        atRestCipher: JournalTextCipher
    ): DomainDriftFinding {
        val codes = linkedSetOf<DriftProblemCode>()
        val expectedList = state.jr
        val expectedById = linkedMapOf<String, JournalEntry>()
        var dupCount = 0
        for (j in expectedList) {
            if (expectedById.containsKey(j.id)) dupCount++
            expectedById[j.id] = j
        }
        if (dupCount > 0) codes += DriftProblemCode.DUPLICATE_ID_IN_VAULT

        val actualById = rows.associateBy { it.id }
        val missing = expectedById.keys.count { it !in actualById }
        val extra = actualById.keys.count { it !in expectedById }
        if (missing > 0) codes += DriftProblemCode.MISSING_IN_TABLE
        if (extra > 0) codes += DriftProblemCode.EXTRA_IN_TABLE

        var fieldMismatch = 0
        var payloadMismatch = 0
        var malformed = 0
        var decryptFailed = 0
        for ((id, exp) in expectedById) {
            val row = actualById[id] ?: continue
            val decryptedText = try {
                atRestCipher.decrypt(row.text)
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Exception) {
                decryptFailed++
                codes += DriftProblemCode.DECRYPT_FAILED
                continue
            }
            val colsMatch = row.dateStr == exp.d &&
                row.mood == exp.m &&
                decryptedText == exp.t &&
                row.tagsCsv == exp.g.joinToString(",") &&
                row.sessionDate == exp.timeBlockingSessionDate
            if (!colsMatch) {
                fieldMismatch++
                codes += DriftProblemCode.FIELD_MISMATCH
            }
            val decryptedPayload = try {
                atRestCipher.decrypt(row.jsonPayload)
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Exception) {
                decryptFailed++
                codes += DriftProblemCode.DECRYPT_FAILED
                continue
            }
            val decoded = decodeOrNull(decryptedPayload, JournalEntry.serializer())
            if (decoded == null) {
                malformed++
                codes += DriftProblemCode.PAYLOAD_MALFORMED
            } else if (decoded != exp) {
                payloadMismatch++
                codes += DriftProblemCode.PAYLOAD_MISMATCH
            }
        }

        val status = when {
            missing > 0 || extra > 0 || fieldMismatch > 0 || payloadMismatch > 0 || malformed > 0 || dupCount > 0 ->
                VaultDriftStatus.DRIFT_DETECTED
            decryptFailed > 0 ->
                VaultDriftStatus.INCOMPLETE_COMPARISON
            else -> VaultDriftStatus.CONSISTENT
        }

        return DomainDriftFinding(
            tableName = "journal_entries",
            role = DriftDomainRole.MIRRORED_FROM_VAULT,
            status = status,
            expectedCount = expectedList.size,
            actualCount = rows.size,
            missingCount = missing,
            extraCount = extra,
            fieldMismatchCount = fieldMismatch,
            payloadMismatchCount = payloadMismatch,
            malformedCount = malformed + decryptFailed,
            duplicateCount = dupCount,
            problemCodes = codes
        )
    }

    private fun compareFrictionLogs(state: AppState, rows: List<FrictionLogEntity>): DomainDriftFinding {
        val codes = linkedSetOf<DriftProblemCode>()
        val expectedList = state.frictionLogs.orEmpty()
        val expectedById = linkedMapOf<String, com.selfcarehero.nativeapp.domain.FrictionLogEntry>()
        var dupCount = 0
        for (f in expectedList) {
            if (expectedById.containsKey(f.id)) dupCount++
            expectedById[f.id] = f
        }
        if (dupCount > 0) codes += DriftProblemCode.DUPLICATE_ID_IN_VAULT

        val actualById = rows.associateBy { it.id }
        val missing = expectedById.keys.count { it !in actualById }
        val extra = actualById.keys.count { it !in expectedById }
        if (missing > 0) codes += DriftProblemCode.MISSING_IN_TABLE
        if (extra > 0) codes += DriftProblemCode.EXTRA_IN_TABLE

        var fieldMismatch = 0
        for ((id, exp) in expectedById) {
            val row = actualById[id] ?: continue
            val colsMatch = row.taskId == exp.taskId &&
                row.taskTitle == exp.taskTitle &&
                row.reason == exp.reason &&
                row.actionTaken == exp.actionTaken &&
                row.timestamp == exp.timestamp &&
                row.note == (exp.note ?: exp.customNote)
            if (!colsMatch) {
                fieldMismatch++
                codes += DriftProblemCode.FIELD_MISMATCH
            }
        }

        return buildMirroredFinding(
            tableName = "friction_logs",
            expectedCount = expectedList.size,
            actualCount = rows.size,
            missing = missing,
            extra = extra,
            fieldMismatch = fieldMismatch,
            duplicates = dupCount,
            codes = codes
        )
    }

    private fun compareEcosystemFeed(state: AppState, rows: List<EcosystemFeedEntity>): DomainDriftFinding {
        val codes = linkedSetOf<DriftProblemCode>()
        val expectedList = state.ecosystemFeed.orEmpty()
        val expectedById = linkedMapOf<String, EcosystemRippleEvent>()
        var dupCount = 0
        for (f in expectedList) {
            if (expectedById.containsKey(f.id)) dupCount++
            expectedById[f.id] = f
        }
        if (dupCount > 0) codes += DriftProblemCode.DUPLICATE_ID_IN_VAULT

        val actualById = rows.associateBy { it.id }
        val missing = expectedById.keys.count { it !in actualById }
        val extra = actualById.keys.count { it !in expectedById }
        if (missing > 0) codes += DriftProblemCode.MISSING_IN_TABLE
        if (extra > 0) codes += DriftProblemCode.EXTRA_IN_TABLE

        var fieldMismatch = 0
        var payloadMismatch = 0
        var malformed = 0
        for ((id, exp) in expectedById) {
            val row = actualById[id] ?: continue
            val colsMatch = row.dateStr == exp.dateStr &&
                row.timestampMs == exp.timestampMs &&
                row.sourceHub == exp.sourceHub &&
                row.actionTitle == exp.actionTitle &&
                row.summary == exp.summary &&
                row.affectedHubsCsv == exp.affectedHubs.joinToString(",") &&
                row.xpDelta == exp.xpDelta &&
                row.coinsDelta == exp.coinsDelta &&
                row.isUndone == exp.isUndone
            if (!colsMatch) {
                fieldMismatch++
                codes += DriftProblemCode.FIELD_MISMATCH
            }
            val decoded = decodeOrNull(row.jsonPayload, EcosystemRippleEvent.serializer())
            if (decoded == null) {
                malformed++
                codes += DriftProblemCode.PAYLOAD_MALFORMED
            } else if (decoded != exp) {
                payloadMismatch++
                codes += DriftProblemCode.PAYLOAD_MISMATCH
            }
        }

        return buildMirroredFinding(
            tableName = "ecosystem_feed",
            expectedCount = expectedList.size,
            actualCount = rows.size,
            missing = missing,
            extra = extra,
            fieldMismatch = fieldMismatch,
            payloadMismatch = payloadMismatch,
            malformed = malformed,
            duplicates = dupCount,
            codes = codes
        )
    }

    private fun inspectCompanionStores(
        rows: List<CompanionStoreEntity>,
        atRestCipher: JournalTextCipher
    ): DomainDriftFinding {
        val codes = linkedSetOf<DriftProblemCode>()
        var decryptFailed = 0
        var malformed = 0
        for (row in rows) {
            val decrypted = try {
                atRestCipher.decrypt(row.payloadJson)
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Exception) {
                decryptFailed++
                codes += DriftProblemCode.DECRYPT_FAILED
                continue
            }
            if (decrypted.isBlank() || row.updatedAtMs < 0L) {
                malformed++
                codes += DriftProblemCode.PAYLOAD_MALFORMED
                continue
            }
            val parseOk = runCatching { SanctuaryJson.parseToJsonElement(decrypted) }.isSuccess
            if (!parseOk) {
                malformed++
                codes += DriftProblemCode.PAYLOAD_MALFORMED
            }
        }
        val status = when {
            malformed > 0 -> VaultDriftStatus.DRIFT_DETECTED
            decryptFailed > 0 -> VaultDriftStatus.INCOMPLETE_COMPARISON
            else -> VaultDriftStatus.CONSISTENT
        }
        return DomainDriftFinding(
            tableName = "companion_stores",
            role = DriftDomainRole.COMPANION_ENCRYPTED_STORE,
            status = status,
            expectedCount = null,
            actualCount = rows.size,
            malformedCount = malformed + decryptFailed,
            problemCodes = codes
        )
    }

    private fun inspectAlarmInstances(state: AppState, rows: List<AlarmInstanceEntity>): DomainDriftFinding {
        val codes = linkedSetOf<DriftProblemCode>()
        val knownSourceIds = buildSet {
            state.multiDayAlarms.orEmpty().forEach { add(it.id); add("mda:${it.id}") }
            state.rm.forEach { add(it.id); add("rm:${it.id}") }
            state.timeBlocks.orEmpty().forEach { add(it.id); add("tb:${it.id}") }
        }
        val seenKeys = mutableSetOf<String>()
        var dupKeys = 0
        var invalidRows = 0
        var orphanActive = 0

        for (row in rows) {
            if (!seenKeys.add(row.uniqueKey)) {
                dupKeys++
                codes += DriftProblemCode.DUPLICATE_KEY_IN_TABLE
            }
            if (row.uniqueKey.isBlank() || row.sourceId.isBlank() || row.state !in VALID_ALARM_STATES) {
                invalidRows++
                codes += DriftProblemCode.INVALID_OPERATIONAL_ROW
            }
            val isActive = row.state == AlarmInstanceState.SCHEDULED.name ||
                row.state == AlarmInstanceState.SNOOZED.name ||
                row.state == AlarmInstanceState.RINGING.name
            val isProbe = row.sourceType == "test" || row.sourceId.startsWith("__selftest_")
            if (isActive && !isProbe && row.sourceId !in knownSourceIds) {
                orphanActive++
                codes += DriftProblemCode.INVALID_RELATIONSHIP
            }
        }

        val status = if (codes.isEmpty()) VaultDriftStatus.CONSISTENT else VaultDriftStatus.DRIFT_DETECTED
        return DomainDriftFinding(
            tableName = "alarm_instances",
            role = DriftDomainRole.OPERATIONAL_DERIVED,
            status = status,
            expectedCount = null,
            actualCount = rows.size,
            malformedCount = invalidRows,
            duplicateCount = dupKeys,
            relationshipWarningCount = orphanActive,
            problemCodes = codes
        )
    }

    private fun inspectAlarmEvents(rows: List<AlarmEventEntity>, totalCount: Int): DomainDriftFinding {
        val codes = linkedSetOf<DriftProblemCode>()
        var invalidRows = 0
        for (row in rows) {
            if (row.eventType.isBlank() || row.timestampMs < 0L) {
                invalidRows++
                codes += DriftProblemCode.INVALID_OPERATIONAL_ROW
            }
        }
        if (totalCount > AlarmEventDiagnosticPolicy.MAX_EVENT_ROWS) {
            codes += DriftProblemCode.RETENTION_CAP_EXCEEDED
        }
        val status = if (codes.isEmpty()) VaultDriftStatus.CONSISTENT else VaultDriftStatus.DRIFT_DETECTED
        return DomainDriftFinding(
            tableName = "alarm_events",
            role = DriftDomainRole.OPERATIONAL_EVENT_LOG,
            status = status,
            expectedCount = null,
            actualCount = totalCount,
            malformedCount = invalidRows,
            problemCodes = codes
        )
    }

    private fun buildMirroredFinding(
        tableName: String,
        expectedCount: Int,
        actualCount: Int,
        missing: Int = 0,
        extra: Int = 0,
        fieldMismatch: Int = 0,
        payloadMismatch: Int = 0,
        malformed: Int = 0,
        duplicates: Int = 0,
        relationshipWarnings: Int = 0,
        codes: Set<DriftProblemCode>
    ): DomainDriftFinding {
        val status = if (codes.isEmpty()) VaultDriftStatus.CONSISTENT else VaultDriftStatus.DRIFT_DETECTED
        return DomainDriftFinding(
            tableName = tableName,
            role = DriftDomainRole.MIRRORED_FROM_VAULT,
            status = status,
            expectedCount = expectedCount,
            actualCount = actualCount,
            missingCount = missing,
            extraCount = extra,
            fieldMismatchCount = fieldMismatch,
            payloadMismatchCount = payloadMismatch,
            malformedCount = malformed,
            duplicateCount = duplicates,
            relationshipWarningCount = relationshipWarnings,
            problemCodes = codes
        )
    }

    private fun <T> decodeOrNull(rawJson: String, serializer: kotlinx.serialization.KSerializer<T>): T? {
        if (rawJson.isBlank()) return null
        return try {
            SanctuaryJson.decodeFromString(serializer, rawJson)
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Exception) {
            null
        }
    }
}
