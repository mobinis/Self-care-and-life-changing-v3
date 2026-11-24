package com.selfcarehero.nativeapp.data

import com.selfcarehero.nativeapp.domain.AlarmInstanceRecord
import com.selfcarehero.nativeapp.domain.AlarmInstanceState

fun AlarmInstanceEntity.toRecord(): AlarmInstanceRecord {
    val parsedState = AlarmInstanceState.fromRaw(state)
    return AlarmInstanceRecord(
        instanceId = instanceId,
        sourceId = sourceId,
        uniqueKey = uniqueKey,
        sourceType = sourceType,
        title = title,
        message = message,
        state = parsedState,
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
}

fun AlarmInstanceRecord.toEntity(): AlarmInstanceEntity {
    return AlarmInstanceEntity(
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
}

fun AlarmInstanceEntity.toDomainRecord(): AlarmInstanceRecord = toRecord()
