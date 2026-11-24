package com.selfcarehero.nativeapp.domain

import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.encodeToString

/**
 * Minimal, non-PII upcoming alarm snapshot stored in Android Device-Protected Storage
 * (`createDeviceProtectedStorageContext()`) so Direct Boot alarms ring after reboot
 * BEFORE the user unlocks Credential-Encrypted storage.
 */
@Serializable
data class DirectBootAlarmSnapshot(
    val uniqueKey: String,
    val sourceId: String,
    val sourceType: String,
    val title: String,
    val deliveryMode: String,
    val triggerAtEpochMs: Long,
    val snoozeDurationMinutes: Int,
    val soundPreset: String = "chime",
    val vibrationPattern: String = "pulse"
)

object DirectBootAlarmCodec {
    const val MAX_STORED_ITEMS = 24

    fun serialize(
        instances: List<ScheduledAlarmInstance>,
        nowMs: Long,
        maxItems: Int = MAX_STORED_ITEMS
    ): String {
        val snapshots = instances
            .filter { it.triggerAtEpochMs > nowMs && it.uniqueKey.isNotBlank() }
            .sortedBy { it.triggerAtEpochMs }
            .distinctBy { it.uniqueKey }
            .take(maxItems.coerceAtLeast(1))
            .map { inst ->
                DirectBootAlarmSnapshot(
                    uniqueKey = inst.uniqueKey,
                    sourceId = inst.sourceId,
                    sourceType = inst.sourceType,
                    title = inst.title.take(64).ifBlank { "Scheduled Alarm" },
                    deliveryMode = inst.deliveryMode,
                    triggerAtEpochMs = inst.triggerAtEpochMs,
                    snoozeDurationMinutes = inst.snoozeDurationMinutes.coerceAtLeast(1),
                    soundPreset = inst.soundPreset,
                    vibrationPattern = inst.vibrationPattern
                )
            }
        return SanctuaryJson.encodeToString(snapshots)
    }

    fun pruneExpired(
        items: List<DirectBootAlarmSnapshot>,
        nowMs: Long,
        maxItems: Int = MAX_STORED_ITEMS
    ): List<DirectBootAlarmSnapshot> {
        return items
            .filter { it.triggerAtEpochMs > nowMs && it.uniqueKey.isNotBlank() }
            .groupBy { it.uniqueKey }
            .values
            .map { group -> group.maxBy { it.triggerAtEpochMs } }
            .sortedBy { it.triggerAtEpochMs }
            .take(maxItems.coerceAtLeast(1))
    }

    fun deserializeSnapshots(
        rawJson: String?,
        nowMs: Long,
        maxItems: Int = MAX_STORED_ITEMS
    ): List<DirectBootAlarmSnapshot> {
        if (rawJson.isNullOrBlank()) return emptyList()
        val parsed = runCatching {
            SanctuaryJson.decodeFromString(ListSerializer(DirectBootAlarmSnapshot.serializer()), rawJson)
        }.getOrDefault(emptyList())
        return pruneExpired(parsed, nowMs = nowMs, maxItems = maxItems)
    }

    fun toScheduledInstances(
        rawJson: String?,
        nowMs: Long,
        allowHardAlarms: Boolean = true
    ): List<ScheduledAlarmInstance> {
        return deserializeSnapshots(rawJson, nowMs).map { snap ->
            val effectiveMode = AlarmDeliveryRouter.resolveEffectiveDeliveryMode(
                requestedMode = snap.deliveryMode,
                treatAsAlarm = null,
                defaultDeliveryMode = "normal",
                allowHardAlarms = allowHardAlarms
            )
            ScheduledAlarmInstance(
                uniqueKey = snap.uniqueKey,
                sourceId = snap.sourceId,
                sourceType = snap.sourceType,
                requestCode = AlarmNextTriggerCalculator.stableRequestCode(snap.uniqueKey),
                title = snap.title,
                message = if (effectiveMode == "hard") "Scheduled lock-screen alarm" else "Scheduled reminder",
                triggerAtEpochMs = snap.triggerAtEpochMs,
                deliveryMode = effectiveMode,
                snoozeDurationMinutes = snap.snoozeDurationMinutes.coerceAtLeast(1),
                category = "direct_boot",
                soundPreset = snap.soundPreset,
                customAudioUrl = null, // CE filesDir is locked before first unlock; klaxon uses alarm ringtone
                vibrationPattern = snap.vibrationPattern
            )
        }
    }
}

object AlarmDeliveryRouter {
    fun resolveEffectiveDeliveryMode(
        requestedMode: String,
        treatAsAlarm: Boolean?,
        defaultDeliveryMode: String,
        allowHardAlarms: Boolean
    ): String {
        if (!allowHardAlarms && (requestedMode == "hard" || requestedMode == "intrusive")) {
            return "normal"
        }
        return if (requestedMode.isBlank()) defaultDeliveryMode else requestedMode
    }
}
