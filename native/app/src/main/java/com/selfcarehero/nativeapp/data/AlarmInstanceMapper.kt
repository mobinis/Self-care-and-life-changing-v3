package com.selfcarehero.nativeapp.data

import com.selfcarehero.nativeapp.domain.AlarmInstanceRecord
import com.selfcarehero.nativeapp.domain.AlarmInstanceState

fun AlarmInstanceEntity.toRecord(): AlarmInstanceRecord {
    val parsedState = runCatching { AlarmInstanceState.valueOf(state) }
        .getOrDefault(AlarmInstanceState.SCHEDULED)
    return AlarmInstanceRecord(
        instanceKey = instanceKey,
        sourceId = sourceId,
        sourceType = sourceType,
        title = title,
        deliveryMode = deliveryMode,
        state = parsedState,
        plannedTimeMs = plannedTimeMs,
        triggerTimeMs = triggerTimeMs,
        snoozeUntilMs = snoozeUntilMs,
        createdAtMs = createdAtMs,
        updatedAtMs = updatedAtMs
    )
}

fun AlarmInstanceRecord.toEntity(): AlarmInstanceEntity {
    return AlarmInstanceEntity(
        instanceKey = instanceKey,
        sourceId = sourceId,
        sourceType = sourceType,
        title = title,
        deliveryMode = deliveryMode,
        state = state.name,
        plannedTimeMs = plannedTimeMs,
        triggerTimeMs = triggerTimeMs,
        snoozeUntilMs = snoozeUntilMs,
        createdAtMs = createdAtMs,
        updatedAtMs = updatedAtMs
    )
}
