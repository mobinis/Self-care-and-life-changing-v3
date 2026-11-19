package com.selfcarehero.nativeapp.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.selfcarehero.nativeapp.domain.AlarmInstanceRecord
import com.selfcarehero.nativeapp.domain.AlarmInstanceState

@Entity(
    tableName = "skill_nodes",
    indices = [Index("parentId"), Index("nature")]
)
data class SkillNodeEntity(
    @PrimaryKey val id: String,
    val parentId: String,
    val emoji: String,
    val name: String,
    val kind: String,
    val goal: Int,
    val nature: String,
    val importance: String,
    val routineTime: String?,
    val ifThenAnchor: String?,
    val jsonPayload: String
)

@Entity(
    tableName = "xp_events",
    indices = [Index("dateStr"), Index("nodeId")]
)
data class XpEventEntity(
    @PrimaryKey(autoGenerate = true) val rowId: Long = 0L,
    val timestamp: Long,
    val dateStr: String,
    val nodeId: String,
    val countDelta: Int,
    val xpDelta: Int
)

@Entity(
    tableName = "time_blocks",
    indices = [Index("dateStr"), Index("inTimeline"), Index("parentRangeId")]
)
data class TimeBlockEntity(
    @PrimaryKey val id: String,
    val dateStr: String,
    val scheduledTime: String,
    val plannedEndTime: String?,
    val title: String,
    val category: String,
    val estimatedMinutes: Int,
    val actualMinutes: Int,
    val completed: Boolean,
    val inTimeline: Boolean,
    val reminderEnabled: Boolean,
    val hardAlarmEnabled: Boolean,
    val parentRangeId: String?,
    val orderInSeries: Int,
    val jsonPayload: String
)

@Entity(
    tableName = "alarm_reminders",
    indices = [Index("enabled"), Index("sourceType"), Index("nextTriggerEpochMs")]
)
data class AlarmReminderEntity(
    @PrimaryKey val id: String,
    val sourceType: String, // 'multi_day_alarm' | 'alert_item' | 'advanced_reminder'
    val label: String,
    val enabled: Boolean,
    val deliveryMode: String, // 'normal' | 'hard' | 'intrusive'
    val timesCsv: String,
    val intervalDays: Int,
    val startDate: String,
    val targetDate: String?,
    val daysOfWeekCsv: String,
    val perDayTimesJson: String?,
    val snoozeMinutes: Int,
    val vibrationPattern: String,
    val customMessage: String?,
    val nextTriggerEpochMs: Long?,
    val lastFiredEpochMs: Long?,
    val lastTriggerStatus: String = "scheduled", // added in v2 schema migration
    val jsonPayload: String
)

@Entity(
    tableName = "future_plans",
    indices = [Index("startDate"), Index("status")]
)
data class FuturePlanEntity(
    @PrimaryKey val id: String,
    val title: String,
    val startDate: String,
    val startTime: String?,
    val status: String,
    val category: String,
    val priorityIndex: Int = 0, // added in v2 schema migration
    val jsonPayload: String
)

@Entity(
    tableName = "learned_items",
    indices = [Index("nextReviewDate"), Index("pillarId")]
)
data class LearnedItemEntity(
    @PrimaryKey val id: String,
    val title: String,
    val pillarId: String,
    val repetitions: Int,
    val easeFactor: Double,
    val intervalDays: Int,
    val nextReviewDate: String,
    val masteryLevel: String,
    val isFavorite: Boolean,
    val jsonPayload: String
)

@Entity(
    tableName = "journal_entries",
    indices = [Index("dateStr")]
)
data class JournalEntryEntity(
    @PrimaryKey val id: String,
    val dateStr: String,
    val mood: Int,
    val text: String,
    val tagsCsv: String,
    val sessionDate: String?,
    val jsonPayload: String
)

@Entity(
    tableName = "friction_logs",
    indices = [Index("timestamp"), Index("reason")]
)
data class FrictionLogEntity(
    @PrimaryKey val id: String,
    val taskId: String,
    val taskTitle: String?,
    val reason: String,
    val actionTaken: String?,
    val timestamp: Long,
    val note: String?
)

@Entity(tableName = "state_vault")
data class StateVaultEntity(
    @PrimaryKey val singletonKey: String = "primary",
    val schemaVersion: Int,
    val updatedAtEpochMs: Long,
    val fullStateJson: String
)

@Entity(
    tableName = "alarm_instances",
    indices = [
        Index(value = ["uniqueKey"], unique = true),
        Index(value = ["sourceId"]),
        Index(value = ["state"]),
        Index(value = ["plannedTriggerMs"])
    ]
)
data class AlarmInstanceEntity(
    @PrimaryKey val instanceId: String,
    val sourceId: String,
    val uniqueKey: String,
    val sourceType: String,
    val title: String,
    val message: String = "",
    val state: String, // SCHEDULED | RINGING | SNOOZED | DISMISSED | MISSED
    val deliveryMode: String,
    val plannedTriggerMs: Long,
    val snoozeUntilMs: Long?,
    val snoozeMinutes: Int = 10,
    val soundPreset: String = "chime",
    val customAudioUrl: String? = null,
    val vibrationPattern: String = "pulse",
    val createdAtMs: Long,
    val updatedAtMs: Long
)

fun AlarmInstanceEntity.toDomainRecord(): AlarmInstanceRecord = AlarmInstanceRecord(
    instanceId = instanceId,
    sourceId = sourceId,
    uniqueKey = uniqueKey,
    sourceType = sourceType,
    title = title,
    message = message,
    state = AlarmInstanceState.fromRaw(state),
    deliveryMode = deliveryMode,
    plannedTriggerMs = plannedTriggerMs,
    snoozeUntilMs = snoozeUntilMs,
    snoozeMinutes = snoozeMinutes,
    soundPreset = soundPreset,
    customAudioUrl = customAudioUrl,
    vibrationPattern = vibrationPattern,
    createdAtMs = createdAtMs,
    updatedAtMs = updatedAtMs
)

fun AlarmInstanceRecord.toEntity(): AlarmInstanceEntity = AlarmInstanceEntity(
    instanceId = instanceId,
    sourceId = sourceId,
    uniqueKey = uniqueKey,
    sourceType = sourceType,
    title = title,
    message = message,
    state = state.name,
    deliveryMode = deliveryMode,
    plannedTriggerMs = plannedTriggerMs,
    snoozeUntilMs = snoozeUntilMs,
    snoozeMinutes = snoozeMinutes,
    soundPreset = soundPreset,
    customAudioUrl = customAudioUrl,
    vibrationPattern = vibrationPattern,
    createdAtMs = createdAtMs,
    updatedAtMs = updatedAtMs
)

@Entity(
    tableName = "alarm_events",
    indices = [
        Index(value = ["timestampMs"]),
        Index(value = ["alarmId"]),
        Index(value = ["eventType"])
    ]
)
data class AlarmEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val timestampMs: Long,
    val alarmId: String,
    val eventType: String, // scheduled | rescheduled | fired | ringing_started | snoozed | dismissed | missed | error
    val detail: String = ""
)

