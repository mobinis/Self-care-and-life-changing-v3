package com.selfcarehero.nativeapp.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface SanctuaryDao {
    // === Reactive Flows ===
    @Query("SELECT * FROM state_vault WHERE singletonKey = 'primary' LIMIT 1")
    fun observePrimaryVault(): Flow<StateVaultEntity?>

    @Query("SELECT * FROM skill_nodes ORDER BY parentId, id")
    fun observeNodes(): Flow<List<SkillNodeEntity>>

    @Query("SELECT * FROM xp_events ORDER BY timestamp DESC")
    fun observeEvents(): Flow<List<XpEventEntity>>

    @Query("SELECT * FROM time_blocks ORDER BY dateStr, scheduledTime, id")
    fun observeTimeBlocks(): Flow<List<TimeBlockEntity>>

    @Query("SELECT * FROM alarm_reminders ORDER BY enabled DESC, label ASC")
    fun observeAlarms(): Flow<List<AlarmReminderEntity>>

    @Query("SELECT * FROM future_plans ORDER BY startDate ASC")
    fun observeFuturePlans(): Flow<List<FuturePlanEntity>>

    @Query("SELECT * FROM learned_items ORDER BY nextReviewDate ASC")
    fun observeLearnedItems(): Flow<List<LearnedItemEntity>>

    @Query("SELECT * FROM journal_entries ORDER BY dateStr DESC, id DESC")
    fun observeJournalEntries(): Flow<List<JournalEntryEntity>>

    @Query("SELECT * FROM friction_logs ORDER BY timestamp DESC")
    fun observeFrictionLogs(): Flow<List<FrictionLogEntity>>

    // === Synchronous / Suspend Queries (Alarms, BootReceiver, Repository) ===
    @Query("SELECT * FROM state_vault WHERE singletonKey = 'primary' LIMIT 1")
    suspend fun getPrimaryVaultSync(): StateVaultEntity?

    @Query("SELECT * FROM alarm_reminders WHERE enabled = 1")
    suspend fun getEnabledAlarmsSync(): List<AlarmReminderEntity>

    @Query("SELECT * FROM alarm_reminders")
    suspend fun getAllAlarmsSync(): List<AlarmReminderEntity>

    @Query("SELECT * FROM alarm_reminders WHERE id = :id LIMIT 1")
    suspend fun getAlarmByIdSync(id: String): AlarmReminderEntity?

    @Query("SELECT * FROM time_blocks")
    suspend fun getTimeBlocksSync(): List<TimeBlockEntity>

    @Query("SELECT * FROM future_plans")
    suspend fun getFuturePlansSync(): List<FuturePlanEntity>

    @Query("SELECT * FROM learned_items")
    suspend fun getLearnedItemsSync(): List<LearnedItemEntity>

    @Query("SELECT * FROM friction_logs ORDER BY timestamp DESC")
    suspend fun getFrictionLogsSync(): List<FrictionLogEntity>

    @Query("SELECT * FROM skill_nodes")
    suspend fun getSkillNodesSync(): List<SkillNodeEntity>

    @Query("SELECT * FROM xp_events")
    suspend fun getXpEventsSync(): List<XpEventEntity>

    @Query("SELECT * FROM journal_entries")
    suspend fun getJournalEntriesSync(): List<JournalEntryEntity>

    // === Mutations ===
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertVault(vault: StateVaultEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNodes(items: List<SkillNodeEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEvents(items: List<XpEventEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEvent(item: XpEventEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTimeBlocks(items: List<TimeBlockEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTimeBlock(item: TimeBlockEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAlarms(items: List<AlarmReminderEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAlarm(item: AlarmReminderEntity)

    @Query("DELETE FROM alarm_reminders WHERE id = :id")
    suspend fun deleteAlarmById(id: String)

    @Query("UPDATE alarm_reminders SET lastFiredEpochMs = :firedAt, lastTriggerStatus = :status, nextTriggerEpochMs = :nextTrigger WHERE id = :id")
    suspend fun updateAlarmTriggerAudit(id: String, firedAt: Long, status: String, nextTrigger: Long?)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFuturePlans(items: List<FuturePlanEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLearnedItems(items: List<LearnedItemEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLearnedItem(item: LearnedItemEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertJournalEntries(items: List<JournalEntryEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFrictionLogs(items: List<FrictionLogEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFrictionLog(item: FrictionLogEntity)

    // === Persisted Alarm Instances State Machine ===
    @Query("SELECT * FROM alarm_instances ORDER BY plannedTriggerMs ASC")
    fun observeAlarmInstances(): Flow<List<AlarmInstanceEntity>>

    @Query("SELECT * FROM alarm_instances ORDER BY plannedTriggerMs ASC")
    suspend fun getAlarmInstancesSync(): List<AlarmInstanceEntity>

    @Query("SELECT * FROM alarm_instances WHERE state IN ('SCHEDULED', 'SNOOZED', 'RINGING') ORDER BY plannedTriggerMs ASC")
    suspend fun getActiveAlarmInstancesSync(): List<AlarmInstanceEntity>

    @Query("SELECT * FROM alarm_instances WHERE uniqueKey = :uniqueKey LIMIT 1")
    suspend fun getAlarmInstanceByKeySync(uniqueKey: String): AlarmInstanceEntity?

    @Query("SELECT * FROM alarm_instances WHERE sourceId = :sourceId ORDER BY updatedAtMs DESC LIMIT 1")
    suspend fun getLatestInstanceForSourceSync(sourceId: String): AlarmInstanceEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAlarmInstance(instance: AlarmInstanceEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAlarmInstances(items: List<AlarmInstanceEntity>)

    @Query("UPDATE alarm_instances SET state = :state, snoozeUntilMs = :snoozeUntilMs, updatedAtMs = :updatedAtMs WHERE uniqueKey = :uniqueKey")
    suspend fun updateAlarmInstanceStateByKey(uniqueKey: String, state: String, snoozeUntilMs: Long?, updatedAtMs: Long)

    @Query("UPDATE alarm_instances SET state = :state, snoozeUntilMs = :snoozeUntilMs, updatedAtMs = :updatedAtMs WHERE sourceId = :sourceId AND state IN ('SCHEDULED', 'SNOOZED', 'RINGING')")
    suspend fun updateActiveInstanceStateForSource(sourceId: String, state: String, snoozeUntilMs: Long?, updatedAtMs: Long)

    @Query("DELETE FROM alarm_instances WHERE state IN ('DISMISSED', 'MISSED') AND updatedAtMs < :cutoffMs")
    suspend fun pruneOldAlarmInstances(cutoffMs: Long)

    // === Non-PII Alarm Diagnostic Event Log (max 2,000 rows) ===
    @Query("SELECT * FROM alarm_events ORDER BY timestampMs DESC, id DESC LIMIT :limit")
    fun observeAlarmEvents(limit: Int = 200): Flow<List<AlarmEventEntity>>

    @Query("SELECT * FROM alarm_events ORDER BY timestampMs DESC, id DESC LIMIT :limit")
    suspend fun getLatestAlarmEventsSync(limit: Int = 200): List<AlarmEventEntity>

    @Query("SELECT COUNT(*) FROM alarm_events")
    suspend fun getAlarmEventsCountSync(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAlarmEvent(event: AlarmEventEntity)

    @Query("DELETE FROM alarm_events WHERE id NOT IN (SELECT id FROM alarm_events ORDER BY timestampMs DESC, id DESC LIMIT :maxRows)")
    suspend fun pruneAlarmEventsToMax(maxRows: Int = 2000)

    @Transaction
    suspend fun recordAlarmEventAndPrune(event: AlarmEventEntity, maxRows: Int = 2000) {
        insertAlarmEvent(event)
        pruneAlarmEventsToMax(maxRows)
    }

    @Query("DELETE FROM alarm_events")
    suspend fun clearAlarmEvents()

    @Query("DELETE FROM alarm_instances WHERE instanceId = :instanceId")
    suspend fun deleteAlarmInstanceById(instanceId: String)

    @Query("DELETE FROM alarm_events WHERE alarmId = :alarmId")
    suspend fun deleteAlarmEventsByAlarmId(alarmId: String)

    // === Companion Stores (Encrypted at rest) ===
    @Query("SELECT * FROM companion_stores WHERE storeKey = :storeKey LIMIT 1")
    suspend fun getCompanionStoreSync(storeKey: String): CompanionStoreEntity?

    @Query("SELECT * FROM companion_stores")
    suspend fun getAllCompanionStoresSync(): List<CompanionStoreEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCompanionStore(item: CompanionStoreEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCompanionStores(items: List<CompanionStoreEntity>)

    @Query("DELETE FROM companion_stores WHERE storeKey = :storeKey")
    suspend fun deleteCompanionStore(storeKey: String)

    @Query("DELETE FROM companion_stores")
    suspend fun clearCompanionStores()

    // === Ecosystem Feed ===
    @Query("SELECT * FROM ecosystem_feed ORDER BY timestampMs DESC, id DESC LIMIT :limit")
    fun observeEcosystemFeed(limit: Int = 100): Flow<List<EcosystemFeedEntity>>

    @Query("SELECT * FROM ecosystem_feed ORDER BY timestampMs DESC, id DESC")
    suspend fun getAllEcosystemFeedSync(): List<EcosystemFeedEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEcosystemFeed(items: List<EcosystemFeedEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertEcosystemFeedItem(item: EcosystemFeedEntity)

    @Query("UPDATE ecosystem_feed SET isUndone = 1 WHERE id = :id")
    suspend fun markEcosystemFeedItemUndone(id: String)

    @Query("DELETE FROM ecosystem_feed WHERE id = :id")
    suspend fun deleteEcosystemFeedItem(id: String)

    @Query("DELETE FROM ecosystem_feed")
    suspend fun clearEcosystemFeed()

    // === Clear Helpers for Full Atomic Replace ===
    @Query("DELETE FROM skill_nodes")
    suspend fun clearNodes()

    @Query("DELETE FROM xp_events")
    suspend fun clearEvents()

    @Query("DELETE FROM time_blocks")
    suspend fun clearTimeBlocks()

    @Query("DELETE FROM alarm_reminders")
    suspend fun clearAlarms()

    @Query("DELETE FROM future_plans")
    suspend fun clearFuturePlans()

    @Query("DELETE FROM learned_items")
    suspend fun clearLearnedItems()

    @Query("DELETE FROM journal_entries")
    suspend fun clearJournalEntries()

    @Query("DELETE FROM friction_logs")
    suspend fun clearFrictionLogs()

    @Transaction
    suspend fun replaceAllAtomically(
        vault: StateVaultEntity,
        nodes: List<SkillNodeEntity>,
        events: List<XpEventEntity>,
        timeBlocks: List<TimeBlockEntity>,
        alarms: List<AlarmReminderEntity>,
        futurePlans: List<FuturePlanEntity>,
        learnedItems: List<LearnedItemEntity>,
        journalEntries: List<JournalEntryEntity>,
        frictionLogs: List<FrictionLogEntity>,
        companionStores: List<CompanionStoreEntity> = emptyList(),
        ecosystemFeed: List<EcosystemFeedEntity> = emptyList()
    ) {
        clearNodes()
        clearEvents()
        clearTimeBlocks()
        clearAlarms()
        clearFuturePlans()
        clearLearnedItems()
        clearJournalEntries()
        clearFrictionLogs()
        if (companionStores.isNotEmpty()) clearCompanionStores()
        clearEcosystemFeed()

        upsertVault(vault)
        if (nodes.isNotEmpty()) insertNodes(nodes)
        if (events.isNotEmpty()) insertEvents(events)
        if (timeBlocks.isNotEmpty()) insertTimeBlocks(timeBlocks)
        if (alarms.isNotEmpty()) insertAlarms(alarms)
        if (futurePlans.isNotEmpty()) insertFuturePlans(futurePlans)
        if (learnedItems.isNotEmpty()) insertLearnedItems(learnedItems)
        if (journalEntries.isNotEmpty()) insertJournalEntries(journalEntries)
        if (frictionLogs.isNotEmpty()) insertFrictionLogs(frictionLogs)
        if (companionStores.isNotEmpty()) insertCompanionStores(companionStores)
        if (ecosystemFeed.isNotEmpty()) insertEcosystemFeed(ecosystemFeed)
    }
}
