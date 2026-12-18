package com.selfcarehero.nativeapp.domain

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Pure-Kotlin diagnostic event sanitization and clipboard report formatter for Step 2.8.
 * Strictly strips personal text (user alarm titles, journal notes, free-form messages) so only
 * technical IDs, event states, and OS reliability flags are stored or copied.
 */
object AlarmEventDiagnosticPolicy {
    const val MAX_EVENT_ROWS = 2000
    const val EVENT_SCHEDULED = "scheduled"
    const val EVENT_RESCHEDULED = "rescheduled"
    const val EVENT_FIRED = "fired"
    const val EVENT_RINGING_STARTED = "ringing_started"
    const val EVENT_SNOOZED = "snoozed"
    const val EVENT_DISMISSED = "dismissed"
    const val EVENT_MISSED = "missed"
    const val EVENT_ERROR = "error"

    val VALID_EVENT_TYPES = setOf(
        EVENT_SCHEDULED,
        EVENT_RESCHEDULED,
        EVENT_FIRED,
        EVENT_RINGING_STARTED,
        EVENT_SNOOZED,
        EVENT_DISMISSED,
        EVENT_MISSED,
        EVENT_ERROR
    )

    data class DiagnosticEventRow(
        val timestampMs: Long,
        val alarmId: String,
        val eventType: String,
        val detail: String
    )

    data class HealthSummarySnapshot(
        val sdkInt: Int,
        val manufacturer: String,
        val model: String,
        val appVersion: String,
        val notificationsGranted: Boolean,
        val notificationsEnabledInSystem: Boolean,
        val exactAlarmGranted: Boolean,
        val fullScreenIntentGranted: Boolean,
        val batteryExempt: Boolean,
        val backgroundRestricted: Boolean,
        val powerSaveActive: Boolean,
        val dndActive: Boolean,
        val hardChannelUsable: Boolean,
        val hardChannelBypassDnd: Boolean,
        val normalChannelUsable: Boolean,
        val alarmVolume: Int,
        val alarmVolumeMax: Int,
        val scheduledCount: Int,
        val nextAlarmAtMs: Long?,
        val lastScheduleMode: String,
        val lastFiredAtMs: Long,
        val lastResultSummary: String
    )

    fun normalizeEventType(raw: String): String {
        val clean = raw.trim().lowercase().replace(' ', '_')
        return if (clean in VALID_EVENT_TYPES) clean else EVENT_ERROR
    }

    fun sanitizeAlarmId(rawId: String?): String {
        val candidate = rawId.orEmpty()
            .trim()
            .replace(Regex("[^A-Za-z0-9:_.-]"), "_")
            .take(64)
        return candidate.ifBlank { "system" }
    }

    fun sanitizeTechnicalDetail(rawDetail: String?): String {
        return rawDetail.orEmpty()
            .replace('\n', ' ')
            .replace('\r', ' ')
            .replace(Regex("\\s+"), " ")
            .trim()
            .take(180)
    }

    fun summarizeLastResult(
        events: List<DiagnosticEventRow>,
        lastFiredAtMs: Long,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): String {
        val latestSignificant = events.firstOrNull {
            it.eventType in setOf(
                EVENT_DISMISSED,
                EVENT_MISSED,
                EVENT_ERROR,
                EVENT_SNOOZED,
                EVENT_RINGING_STARTED,
                EVENT_FIRED
            )
        } ?: events.firstOrNull()

        return when {
            latestSignificant != null -> {
                val ts = formatUtcOrLocal(latestSignificant.timestampMs, zoneId)
                val suffix = latestSignificant.detail.takeIf { it.isNotBlank() }?.let { " ($it)" } ?: ""
                "${latestSignificant.eventType} [${latestSignificant.alarmId}] at $ts$suffix"
            }
            lastFiredAtMs > 0L -> "fired at ${formatUtcOrLocal(lastFiredAtMs, zoneId)}"
            else -> "No alarm events recorded yet"
        }
    }

    fun formatDiagnosticClipboardReport(
        summary: HealthSummarySnapshot,
        events: List<DiagnosticEventRow>,
        zoneId: ZoneId = ZoneId.systemDefault(),
        maxEventsInReport: Int = 60
    ): String {
        val sb = StringBuilder()
        sb.appendLine("=== Cairn Native Alarm Diagnostic Log (Zero Personal Data) ===")
        sb.appendLine("Device: ${summary.manufacturer} ${summary.model} | Android API ${summary.sdkInt} | App ${summary.appVersion}")
        sb.appendLine("Health Checks:")
        sb.appendLine("  notificationsPermission=${summary.notificationsGranted}, osNotifications=${summary.notificationsEnabledInSystem}")
        sb.appendLine("  exactAlarms=${summary.exactAlarmGranted}, fullScreenIntent=${summary.fullScreenIntentGranted}")
        sb.appendLine("  batteryUnrestricted=${summary.batteryExempt}, bgRestricted=${summary.backgroundRestricted}, powerSave=${summary.powerSaveActive}")
        sb.appendLine("  dndActive=${summary.dndActive}, hardChannelUsable=${summary.hardChannelUsable}, hardBypassDnd=${summary.hardChannelBypassDnd}, normalChannelUsable=${summary.normalChannelUsable}")
        sb.appendLine("  alarmVolume=${summary.alarmVolume}/${summary.alarmVolumeMax}")
        sb.appendLine("Schedule State:")
        sb.appendLine("  activeQueued=${summary.scheduledCount}, lastDispatch=${summary.lastScheduleMode}")
        sb.appendLine("  nextAlarmClock=${summary.nextAlarmAtMs?.let { formatUtcOrLocal(it, zoneId) } ?: "none"}")
        sb.appendLine("  lastResult=${summary.lastResultSummary}")
        sb.appendLine("Recent Alarm Events (latest ${events.take(maxEventsInReport).size}, retention max $MAX_EVENT_ROWS):")
        if (events.isEmpty()) {
            sb.appendLine("  (none)")
        } else {
            events.take(maxEventsInReport).forEach { ev ->
                val ts = formatUtcOrLocal(ev.timestampMs, zoneId)
                val det = ev.detail.takeIf { it.isNotBlank() }?.let { " | $it" } ?: ""
                sb.appendLine("  [$ts] ${ev.eventType} (${ev.alarmId})$det")
            }
        }
        return sb.toString().trimEnd()
    }

    private fun formatUtcOrLocal(epochMs: Long, zoneId: ZoneId): String {
        return runCatching {
            Instant.ofEpochMilli(epochMs).atZone(zoneId).format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss z", Locale.US))
        }.getOrDefault(epochMs.toString())
    }
}
