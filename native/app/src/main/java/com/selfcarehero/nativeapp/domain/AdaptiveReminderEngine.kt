package com.selfcarehero.nativeapp.domain

import kotlinx.serialization.Serializable
import java.time.Instant
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import kotlin.math.abs
import kotlin.math.roundToInt

@Serializable
data class PendingSnoozeRecord(
    val uniqueKey: String,
    val sourceId: String,
    val sourceType: String,
    val title: String,
    val message: String,
    val triggerAtEpochMs: Long,
    val deliveryMode: String,
    val snoozeDurationMinutes: Int,
    val soundPreset: String = "chime",
    val customAudioUrl: String? = null,
    val vibrationPattern: String = "pulse"
)

data class MultiQuietHoursResult(
    val isQuiet: Boolean,
    val activeSchedule: QuietHourSchedule? = null
)

@Serializable
data class ScheduledAlarmInstance(
    val uniqueKey: String,
    val sourceId: String,
    val sourceType: String, // 'multi_day_alarm' | 'alert_item' | 'advanced_reminder' | 'horizon_offset' | 'time_block'
    val requestCode: Int,
    val title: String,
    val message: String,
    val triggerAtEpochMs: Long,
    val deliveryMode: String, // 'normal' | 'hard' | 'intrusive'
    val snoozeDurationMinutes: Int = 10,
    val category: String = "routine",
    val soundPreset: String = "chime",
    val customAudioUrl: String? = null,
    val vibrationPattern: String = "pulse",
    val ringTimeoutMs: Long? = null
)

object AdaptiveReminderEngine {
    val DEFAULT_SETTINGS = AdaptiveReminderSettings(
        enabled = true,
        webNotificationsEnabled = false,
        soundEnabled = true,
        defaultDeliveryMode = "normal",
        allowHardAlarms = true,
        quietHoursStart = "22:30",
        quietHoursEnd = "07:00",
        channels = AdaptiveReminderChannels(),
        snoozedUntil = emptyMap(),
        dismissedToday = emptyMap()
    )

    internal fun isMinutesInWindow(
        currentMinutes: Int,
        startTime: String,
        endTime: String
    ): Boolean {
        if (startTime.isBlank() || endTime.isBlank()) return false
        val startMinutes = DateTimeUtils.parseTimeMinutes(startTime)
        val endMinutes = DateTimeUtils.parseTimeMinutes(endTime)
        return if (startMinutes > endMinutes) {
            currentMinutes >= startMinutes || currentMinutes <= endMinutes
        } else {
            currentMinutes in startMinutes..endMinutes
        }
    }

    fun isWithinQuietHoursAtMinutes(
        settings: AdaptiveReminderSettings,
        currentMinutes: Int
    ): Boolean = isMinutesInWindow(currentMinutes, settings.quietHoursStart, settings.quietHoursEnd)

    fun isWithinQuietHours(
        settings: AdaptiveReminderSettings,
        nowEpochMs: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Boolean {
        val localTime = Instant.ofEpochMilli(nowEpochMs).atZone(zoneId).toLocalTime()
        return isWithinQuietHoursAtMinutes(settings, localTime.hour * 60 + localTime.minute)
    }

    fun isWithinMultiScheduleQuietHoursAtMinutes(
        schedules: List<QuietHourSchedule>,
        currentMinutes: Int,
        jsDayOfWeek: Int,
        alertLevel: String? = null,
        category: String? = null
    ): MultiQuietHoursResult {
        if (schedules.isEmpty()) return MultiQuietHoursResult(false)
        for (schedule in schedules) {
            if (!schedule.enabled) continue
            if (schedule.daysOfWeek.isNotEmpty() && jsDayOfWeek !in schedule.daysOfWeek) continue
            if (alertLevel != null && alertLevel in schedule.allowedAlertLevels) continue
            if (category != null && category in schedule.allowedCategories) continue

            if (isMinutesInWindow(currentMinutes, schedule.startTime, schedule.endTime)) {
                return MultiQuietHoursResult(isQuiet = true, activeSchedule = schedule)
            }
        }
        return MultiQuietHoursResult(isQuiet = false)
    }

    fun isWithinMultiScheduleQuietHours(
        schedules: List<QuietHourSchedule>,
        nowEpochMs: Long = System.currentTimeMillis(),
        alertLevel: String? = null,
        category: String? = null,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): MultiQuietHoursResult {
        if (schedules.isEmpty()) return MultiQuietHoursResult(false)
        val zdt = Instant.ofEpochMilli(nowEpochMs).atZone(zoneId)
        val jsDow = DateTimeUtils.toJsDayOfWeek(zdt.toLocalDate())
        return isWithinMultiScheduleQuietHoursAtMinutes(
            schedules = schedules,
            currentMinutes = zdt.hour * 60 + zdt.minute,
            jsDayOfWeek = jsDow,
            alertLevel = alertLevel,
            category = category
        )
    }

    private fun formatMinutesOffset(diffMinutes: Int): String {
        if (diffMinutes == 0) return "Right now"
        if (diffMinutes in 1 until 60) return "In ${diffMinutes}m"
        if (diffMinutes >= 60) return "In ${(diffMinutes / 60.0).roundToInt()}h"
        val a = abs(diffMinutes)
        return if (a < 60) "${a}m ago" else "${(a / 60.0).roundToInt()}h ago"
    }

    fun generateAdaptiveReminders(
        state: AppState,
        nowEpochMs: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): List<AdaptiveReminderItem> {
        val settings = state.adaptiveReminderSettings ?: DEFAULT_SETTINGS
        if (!settings.enabled) return emptyList()

        val reminders = mutableListOf<AdaptiveReminderItem>()
        val zdt = Instant.ofEpochMilli(nowEpochMs).atZone(zoneId)
        val today = DateTimeUtils.formatDateISO(zdt.toLocalDate())
        val currentMinutes = zdt.hour * 60 + zdt.minute

        fun isHabitDoneToday(habitId: String) = state.ev.any { it.n == habitId && it.d == today }
        fun isSnoozedOrDismissed(id: String): Boolean {
            val snoozedUntil = settings.snoozedUntil[id]
            if (snoozedUntil != null && snoozedUntil > nowEpochMs) return true
            if (settings.dismissedToday[id] == today) return true
            return false
        }

        // 1. Circadian wind-down & caffeine cutoff
        if (state.circadianConfig.enabled) {
            val bedMinutes = DateTimeUtils.parseTimeMinutes(state.circadianConfig.bedTimeStr.ifBlank { "23:00" })
            if (settings.channels.screenCurfew) {
                val curfewStartMinutes = (bedMinutes - state.circadianConfig.screenCurfewHoursBeforeSleep * 60 + 1440) % 1440
                val id = "circadian_screen_curfew"
                if (!isSnoozedOrDismissed(id)) {
                    val isCurfewActive =
                        (curfewStartMinutes < bedMinutes && currentMinutes in curfewStartMinutes..bedMinutes) ||
                            (curfewStartMinutes > bedMinutes && (currentMinutes >= curfewStartMinutes || currentMinutes <= bedMinutes))
                    if (isCurfewActive) {
                        val minutesToBed = (bedMinutes - currentMinutes + 1440) % 1440
                        reminders.add(
                            AdaptiveReminderItem(
                                id = id,
                                title = "Digital Wind-Down Curfew Active",
                                message = "Bedtime is scheduled in ~$minutesToBed mins. Dim blue light and prepare for rest.",
                                category = "screen_curfew",
                                urgency = if (minutesToBed <= 30) "critical" else "urgent",
                                icon = "🌙",
                                domainBadge = "Circadian Rest",
                                dueTimeLabel = "${state.circadianConfig.screenCurfewHoursBeforeSleep}h before sleep",
                                timestamp = nowEpochMs,
                                actionType = "wind_down",
                                actionLabel = "Bedtime Pacer"
                            )
                        )
                    }
                }
            }
            if (settings.channels.caffeineCutoff) {
                val cutoffMins = (bedMinutes - state.circadianConfig.caffeineCutoffHoursBeforeSleep * 60 + 1440) % 1440
                val id = "circadian_caffeine_cutoff"
                if (!isSnoozedOrDismissed(id)) {
                    val isPastCutoff = cutoffMins < bedMinutes && currentMinutes >= cutoffMins && currentMinutes < bedMinutes
                    if (isPastCutoff) {
                        reminders.add(
                            AdaptiveReminderItem(
                                id = id,
                                title = "Caffeine Cutoff Active",
                                message = "Adenosine sleep pressure is building. Switch to water or herbal tea.",
                                category = "caffeine_cutoff",
                                urgency = "gentle",
                                icon = "☕",
                                domainBadge = "Circadian Rhythm",
                                dueTimeLabel = "Cutoff passed",
                                timestamp = nowEpochMs,
                                actionType = "custom",
                                actionLabel = "Noted"
                            )
                        )
                    }
                }
            }
        }

        // 2. Relationship cadences
        if (settings.channels.relationships) {
            state.relationshipContacts.forEach { contact ->
                val id = "contact_cadence_${contact.id}"
                if (isSnoozedOrDismissed(id)) return@forEach
                val daysElapsed = if (contact.lastCheckInDate.isNotBlank()) {
                    DateTimeUtils.daysBetween(contact.lastCheckInDate, today)
                } else {
                    contact.targetCadenceDays
                }
                if (daysElapsed >= contact.targetCadenceDays) {
                    val overdue = daysElapsed - contact.targetCadenceDays
                    reminders.add(
                        AdaptiveReminderItem(
                            id = id,
                            title = "Connect with ${contact.name}",
                            message = "It has been $daysElapsed days since your last check-in (target: every ${contact.targetCadenceDays}d).",
                            category = "relationship",
                            urgency = if (overdue >= 5) "urgent" else "due_now",
                            icon = contact.avatarEmoji.ifBlank { "🤝" },
                            domainBadge = "Relationship Circle",
                            dueTimeLabel = if (overdue == 0) "Due today" else "${overdue}d overdue",
                            timestamp = nowEpochMs,
                            actionType = "log_deed",
                            actionPayload = contact.id,
                            actionLabel = "Check In (${contact.preferredChannel})"
                        )
                    )
                }
            }
        }

        // 3. Measurable targets
        if (settings.channels.targets) {
            state.measurableTargets.filter { it.status == "active" }.forEach { target ->
                val rTime = target.reminderTime
                if (target.reminderEnabled == true && !rTime.isNullOrBlank()) {
                    val id = "target_rem_${target.id}"
                    if (!isSnoozedOrDismissed(id)) {
                        val diff = DateTimeUtils.parseTimeMinutes(rTime) - currentMinutes
                        if (abs(diff) <= 45) {
                            reminders.add(
                                AdaptiveReminderItem(
                                    id = id,
                                    title = "Target: ${target.title}",
                                    message = "Daily check-in (${target.currentProgress}/${target.targetValue} ${target.unit}).",
                                    category = "target_milestone",
                                    urgency = "due_now",
                                    icon = target.icon.ifBlank { "🎯" },
                                    domainBadge = "Progression Target",
                                    dueTimeLabel = formatMinutesOffset(diff),
                                    timestamp = nowEpochMs,
                                    actionType = "open_target",
                                    actionPayload = target.id,
                                    actionLabel = "Log Progress"
                                )
                            )
                        }
                    }
                }
                target.milestones.forEach { m ->
                    val tDate = m.targetDate
                    if (m.isCompleted || tDate.isNullOrBlank()) return@forEach
                    val mId = "target_ms_${target.id}_${m.id}"
                    if (isSnoozedOrDismissed(mId)) return@forEach
                    val daysLeft = DateTimeUtils.daysBetween(today, tDate)
                    if (daysLeft <= 1) {
                        val isOverdue = daysLeft < 0
                        reminders.add(
                            AdaptiveReminderItem(
                                id = mId,
                                title = "Milestone: ${m.title}",
                                message = "Milestone for \"${target.title}\" is ${if (isOverdue) "overdue" else if (daysLeft == 0) "due today" else "due tomorrow"}.",
                                category = "target_milestone",
                                urgency = if (isOverdue) "critical" else "urgent",
                                icon = "🏁",
                                domainBadge = "Target Milestone",
                                dueTimeLabel = when {
                                    isOverdue -> "${abs(daysLeft)}d overdue"
                                    daysLeft == 0 -> "Due today"
                                    else -> "Tomorrow"
                                },
                                timestamp = nowEpochMs,
                                actionType = "open_target",
                                actionPayload = target.id,
                                actionLabel = "View Milestone"
                            )
                        )
                    }
                }
            }
        }

        // 4. Routines & AlertItems
        if (settings.channels.routines) {
            state.routines.forEach { routine ->
                val id = "routine_flow_${routine.id}"
                if (isSnoozedOrDismissed(id)) return@forEach
                if (routine.targetTime == "morning" && currentMinutes in 420..630) {
                    val incomplete = state.nodes.filter { it.p != "0" && it.routineTime == "morning" && !isHabitDoneToday(it.id) }
                    if (incomplete.isNotEmpty()) {
                        reminders.add(
                            AdaptiveReminderItem(
                                id = id,
                                title = "Morning Routine: ${routine.name}",
                                message = "${incomplete.size} morning keystone habits pending.",
                                category = "routine",
                                urgency = "due_now",
                                icon = routine.icon.ifBlank { "🌅" },
                                domainBadge = "Morning Ritual",
                                dueTimeLabel = "Morning Window",
                                timestamp = nowEpochMs,
                                actionType = "open_routine",
                                actionPayload = routine.id,
                                actionLabel = "Launch Routine"
                            )
                        )
                    }
                }
                if (routine.targetTime == "evening" && currentMinutes in 1200..1350) {
                    reminders.add(
                        AdaptiveReminderItem(
                            id = id,
                            title = "Evening Wind-Down: ${routine.name}",
                            message = "Transition gently into rest.",
                            category = "routine",
                            urgency = "due_now",
                            icon = routine.icon.ifBlank { "🌙" },
                            domainBadge = "Evening Ritual",
                            dueTimeLabel = "Evening Window",
                            timestamp = nowEpochMs,
                            actionType = "open_routine",
                            actionPayload = routine.id,
                            actionLabel = "Start Wind-Down"
                        )
                    )
                }
            }

            state.rm.filter { it.active == true }.forEach { alert ->
                val id = "alert_rm_${alert.id}"
                if (isSnoozedOrDismissed(id)) return@forEach
                val diff = DateTimeUtils.parseTimeMinutes(alert.tm) - currentMinutes
                if (diff in -60..30) {
                    val done = alert.skillId?.let { isHabitDoneToday(it) } ?: false
                    if (!done) {
                        reminders.add(
                            AdaptiveReminderItem(
                                id = id,
                                title = alert.n,
                                message = alert.medNote ?: alert.skillName?.let { "Habit cue: $it" } ?: "Scheduled reminder for ${alert.tm}",
                                category = "routine",
                                urgency = if (diff < 0) "urgent" else "due_now",
                                icon = alert.icon ?: "⏰",
                                domainBadge = "Scheduled Alarm",
                                dueTimeLabel = formatMinutesOffset(diff),
                                timestamp = nowEpochMs,
                                actionType = if (alert.skillId != null) "toggle_habit" else "custom",
                                actionPayload = alert.skillId,
                                actionLabel = if (alert.skillId != null) "Check In Habit" else "Dismiss"
                            )
                        )
                    }
                }
            }
        }

        // 5. Screen time ceiling
        if (settings.channels.screenCurfew) {
            state.screenTimeApps.filter { it.dailyCeilingMinutes > 0 }.forEach { app ->
                val id = "screentime_limit_${app.id}"
                if (isSnoozedOrDismissed(id)) return@forEach
                val minsToday = state.screenTimeSessions
                    .filter { it.date == today && (it.appId == app.id || it.appName == app.name) }
                    .sumOf { it.durationMinutes }
                if (minsToday >= app.dailyCeilingMinutes) {
                    reminders.add(
                        AdaptiveReminderItem(
                            id = id,
                            title = "Limit Reached: ${app.name}",
                            message = "Logged ${minsToday}m of ${app.dailyCeilingMinutes}m ceiling today.",
                            category = "screentime_limit",
                            urgency = "critical",
                            icon = app.icon.ifBlank { "📵" },
                            domainBadge = "Digital Wellbeing",
                            dueTimeLabel = "Ceiling reached",
                            timestamp = nowEpochMs,
                            actionType = "wind_down",
                            actionLabel = "Somatic Reset"
                        )
                    )
                }
            }
        }

        // 6. Roadmap learning sessions
        if (settings.channels.learning) {
            state.roadmapSteps.filter { !it.isCompleted && it.reminderEnabled == true && it.plannedDate == today }.forEach { step ->
                val id = "roadmap_step_${step.id}"
                if (isSnoozedOrDismissed(id)) return@forEach
                reminders.add(
                    AdaptiveReminderItem(
                        id = id,
                        title = "Learning Session: ${step.title}",
                        message = step.description ?: "Scheduled milestone for your learning roadmap.",
                        category = "roadmap_step",
                        urgency = "due_now",
                        icon = "📚",
                        domainBadge = "Learning Roadmap",
                        dueTimeLabel = step.sessionTime ?: "Today",
                        timestamp = nowEpochMs,
                        actionType = "open_routine",
                        actionPayload = step.id,
                        actionLabel = "Begin Session"
                    )
                )
            }
        }

        // 7. Calm Fieldbook freshness & scheduled practical guides (respects quiet hours)
        reminders.addAll(
            FieldbookEngine.evaluateFieldbookAdaptiveReminders(
                state = state,
                todayStr = today,
                nowMinutes = currentMinutes,
                nowEpochMs = nowEpochMs
            )
        )

        val urgencyWeight = mapOf(
            "critical" to 0,
            "urgent" to 1,
            "due_now" to 2,
            "upcoming" to 3,
            "gentle" to 4
        )
        return reminders.sortedBy { urgencyWeight[it.urgency] ?: 99 }
    }
}

/**
 * Pure Kotlin alarm trigger calculator for Chunk 2 native AlarmManager scheduling & BootReceiver reschedule.
 * Supports:
 * - Repeating daily & intervalDays (e.g. every 2 or 3 days anchored to startDate)
 * - Explicit weekdays (0=Sun..6=Sat) & presets ('daily', 'weekdays', 'weekends', 'custom')
 * - Multiple times per day (e.g. ["07:30", "14:00", "20:00"])
 * - Per-weekday time variation (perDayTimes[dow] overrides default times on that weekday)
 * - Targeted single-shot date (targetDate)
 * - FutureHorizonPlan advance offsets & TimeBlockTask reminders
 */
object AlarmNextTriggerCalculator {

    private fun parseLocalTimeSafe(timeStr: String): LocalTime {
        val parts = timeStr.trim().split(":")
        val h = (parts.getOrNull(0)?.toIntOrNull() ?: 9).coerceIn(0, 23)
        val m = (parts.getOrNull(1)?.toIntOrNull() ?: 0).coerceIn(0, 59)
        return LocalTime.of(h, m, 0, 0)
    }

    private fun resolveAllowedDays(alarm: MultiDayAlarm): Set<Int> {
        val explicit = alarm.daysOfWeek
        if (!explicit.isNullOrEmpty()) return explicit.toSet()
        return when (alarm.presetType) {
            "weekdays" -> setOf(1, 2, 3, 4, 5)
            "weekends" -> setOf(0, 6)
            else -> emptySet()
        }
    }

    private fun resolveTimesForDay(alarm: MultiDayAlarm, jsDow: Int): List<LocalTime> {
        val overrideTimes = alarm.perDayTimes?.get(jsDow)
        val rawList = when {
            !overrideTimes.isNullOrEmpty() -> overrideTimes
            alarm.times.isNotEmpty() -> alarm.times
            else -> listOf("09:00")
        }
        return rawList.map { parseLocalTimeSafe(it) }.distinct().sorted()
    }

    /**
     * Computes the exact next trigger epoch milliseconds strictly after `(nowEpochMs + minLeadMs)`.
     * [minLeadMs] prevents immediate re-fire loops if AlarmManager wakes up slightly early or on
     * the exact boundary minute. Returns null if disabled or targetDate has already passed.
     */
    fun computeNextTriggerMs(
        alarm: MultiDayAlarm,
        nowEpochMs: Long,
        zoneId: ZoneId = ZoneId.systemDefault(),
        minLeadMs: Long = 0L
    ): Long? {
        if (!alarm.enabled) return null

        val cutoffEpochMs = nowEpochMs + minLeadMs.coerceAtLeast(0L)
        val nowZdt = Instant.ofEpochMilli(cutoffEpochMs).atZone(zoneId)
        val today = nowZdt.toLocalDate()

        // 1. Fixed targetDate one-shot mode (when targetDate specified and no recurring interval/weekdays)
        val targetDateStr = alarm.targetDate?.takeIf { it.isNotBlank() }
        if (targetDateStr != null) {
            val tDate = DateTimeUtils.parseDateISO(targetDateStr)
            val jsDow = DateTimeUtils.toJsDayOfWeek(tDate)
            val candidateTimes = resolveTimesForDay(alarm, jsDow)
            val futureTrigger = candidateTimes
                .map { t -> LocalDateTime.of(tDate, t).atZone(zoneId).toInstant().toEpochMilli() }
                .firstOrNull { it > cutoffEpochMs }
            if (futureTrigger != null) return futureTrigger
            if (alarm.intervalDays <= 1 && alarm.daysOfWeek.isNullOrEmpty() && alarm.perDayTimes.isNullOrEmpty()) {
                return null
            }
        }

        val anchorDate = if (alarm.startDate.isNotBlank()) {
            DateTimeUtils.parseDateISO(alarm.startDate)
        } else {
            today
        }

        val interval = alarm.intervalDays.coerceAtLeast(1)
        val allowedDays = resolveAllowedDays(alarm)

        // Expanded search horizon handles sparse intervalDays + weekday intersections across year boundaries
        val searchDays = (interval * 7).coerceIn(400, 1460)
        val scanStartDate = if (anchorDate.isAfter(today)) anchorDate else today

        for (dayOffset in 0..searchDays) {
            val candidateDate = scanStartDate.plusDays(dayOffset.toLong())
            val jsDow = DateTimeUtils.toJsDayOfWeek(candidateDate)

            if (allowedDays.isNotEmpty() && jsDow !in allowedDays) continue

            if (interval > 1) {
                val daysFromAnchor = java.time.temporal.ChronoUnit.DAYS.between(anchorDate, candidateDate)
                if (daysFromAnchor < 0 || daysFromAnchor % interval != 0L) continue
            }

            val dayTimes = resolveTimesForDay(alarm, jsDow)
            val firstFuture = dayTimes
                .map { t -> LocalDateTime.of(candidateDate, t).atZone(zoneId).toInstant().toEpochMilli() }
                .firstOrNull { it > cutoffEpochMs }

            if (firstFuture != null) {
                return firstFuture
            }
        }
        return null
    }

    /**
     * Computes next trigger ms for legacy AlertItem (uses times[] or tm and optional days[]).
     */
    fun computeNextTriggerMs(
        alert: AlertItem,
        nowEpochMs: Long,
        zoneId: ZoneId = ZoneId.systemDefault(),
        minLeadMs: Long = 0L
    ): Long? {
        if (alert.active == false) return null
        val synthesized = MultiDayAlarm(
            id = alert.id,
            label = alert.n,
            times = alert.times?.takeIf { it.isNotEmpty() } ?: listOf(alert.tm.ifBlank { "09:00" }),
            intervalDays = 1,
            startDate = DateTimeUtils.formatEpochToLocalDate(nowEpochMs + minLeadMs.coerceAtLeast(0L), zoneId),
            enabled = true,
            daysOfWeek = alert.days
        )
        return computeNextTriggerMs(synthesized, nowEpochMs, zoneId, minLeadMs)
    }

    fun computeSnoozeTriggerMs(
        nowEpochMs: Long,
        snoozeMinutes: Int
    ): Long {
        val clampedMins = snoozeMinutes.coerceIn(1, 24 * 60)
        return nowEpochMs + clampedMins * 60_000L
    }

    /**
     * Builds full native AlarmManager reschedule plan across MultiDayAlarms, AlertItems,
     * TimeBlocks, and FutureHorizonPlans. Safe to run inside BootReceiver or after SAF import.
     */
    fun buildReschedulePlan(
        multiDayAlarms: List<MultiDayAlarm>,
        alerts: List<AlertItem> = emptyList(),
        timeBlocks: List<TimeBlockTask> = emptyList(),
        horizonPlans: List<FutureHorizonPlan> = emptyList(),
        defaultDeliveryMode: String = "normal",
        nowEpochMs: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault(),
        minLeadMs: Long = 0L,
        allowHardAlarms: Boolean = true,
        advancedReminders: List<AdvancedReminder> = emptyList()
    ): List<ScheduledAlarmInstance> {
        val scheduled = mutableListOf<ScheduledAlarmInstance>()
        fun resolveMode(requested: String?): String {
            val raw = requested ?: defaultDeliveryMode
            return if (!allowHardAlarms && (raw == "hard" || raw == "intrusive")) "normal" else raw
        }

        multiDayAlarms.forEach { alarm ->
            val nextMs = computeNextTriggerMs(alarm, nowEpochMs, zoneId, minLeadMs) ?: return@forEach
            val mode = resolveMode(alarm.deliveryMode)
            val key = "mda:${alarm.id}"
            scheduled.add(
                ScheduledAlarmInstance(
                    uniqueKey = key,
                    sourceId = alarm.id,
                    sourceType = "multi_day_alarm",
                    requestCode = stableRequestCode(key),
                    title = alarm.label.ifBlank { "Cairn" },
                    message = alarm.customMessage?.takeIf { it.isNotBlank() } ?: "Scheduled check-in (${alarm.category ?: "general"})",
                    triggerAtEpochMs = nextMs,
                    deliveryMode = mode,
                    snoozeDurationMinutes = (alarm.snoozeDurationMinutes ?: 10).coerceAtLeast(1),
                    category = alarm.category ?: "general",
                    soundPreset = alarm.soundPreset ?: "chime",
                    customAudioUrl = alarm.customAudioUrl,
                    vibrationPattern = alarm.vibrationPattern ?: "pulse"
                )
            )
        }

        advancedReminders.forEach { reminder ->
            if (reminder.status == "dismissed" || reminder.status == "completed" || reminder.scheduledTime <= 0L) return@forEach
            val nowCutoff = nowEpochMs + minLeadMs.coerceAtLeast(0L)
            if (reminder.scheduledTime <= nowCutoff) return@forEach
            val key = "adv:${reminder.id}"
            val mode = resolveMode(reminder.deliveryMode)
            val soundPreset = reminder.soundPreset.ifBlank { "chime" }
            val customAudioUrl = reminder.customAudioUrl ?: reminder.customAudioKey
            val vibrationPattern = reminder.vibrationPattern.ifBlank { if (mode == "hard" || mode == "intrusive") "continuous" else "pulse" }
            scheduled.add(
                ScheduledAlarmInstance(
                    uniqueKey = key,
                    sourceId = reminder.id,
                    sourceType = "advanced_reminder",
                    requestCode = stableRequestCode(key),
                    title = reminder.title.ifBlank { "Reminder" },
                    message = reminder.reason?.takeIf { it.isNotBlank() } ?: "Scheduled reminder",
                    triggerAtEpochMs = reminder.scheduledTime,
                    deliveryMode = mode,
                    snoozeDurationMinutes = (reminder.snoozeDurationMinutes ?: 10).coerceAtLeast(1),
                    category = reminder.linkedEntityType.ifBlank { "custom" },
                    soundPreset = soundPreset,
                    customAudioUrl = customAudioUrl,
                    vibrationPattern = vibrationPattern
                )
            )
        }

        alerts.forEach { alert ->
            val nextMs = computeNextTriggerMs(alert, nowEpochMs, zoneId, minLeadMs) ?: return@forEach
            val key = "rm:${alert.id}"
            val alertMode = resolveMode(alert.deliveryMode)
            scheduled.add(
                ScheduledAlarmInstance(
                    uniqueKey = key,
                    sourceId = alert.id,
                    sourceType = "alert_item",
                    requestCode = stableRequestCode(key),
                    title = alert.n,
                    message = alert.medNote ?: alert.skillName ?: "Scheduled ${alert.type ?: "custom"} reminder",
                    triggerAtEpochMs = nextMs,
                    deliveryMode = alertMode,
                    snoozeDurationMinutes = 10,
                    category = alert.type ?: "custom",
                    soundPreset = "chime",
                    customAudioUrl = null,
                    vibrationPattern = if (alertMode == "hard" || alertMode == "intrusive") "continuous" else "pulse"
                )
            )
        }

        val cutoffMs = nowEpochMs + minLeadMs.coerceAtLeast(0L)
        timeBlocks.forEach { tb ->
            if (tb.completed || !tb.inTimeline || tb.date.isBlank() || tb.scheduledTime.isBlank()) return@forEach
            val wantsAlarm = tb.hardAlarmEnabled == true || tb.reminderEnabled == true
            if (!wantsAlarm) return@forEach
            val triggerMs = DateTimeUtils.parseLocalDateTimeEpoch(tb.date, tb.scheduledTime, zoneId)
            if (triggerMs <= cutoffMs) return@forEach
            val key = "tb:${tb.id}"
            val mode = resolveMode(if (tb.hardAlarmEnabled == true) "hard" else "normal")
            scheduled.add(
                ScheduledAlarmInstance(
                    uniqueKey = key,
                    sourceId = tb.id,
                    sourceType = "time_block",
                    requestCode = stableRequestCode(key),
                    title = tb.title,
                    message = "Time Block starting at ${tb.scheduledTime} (${tb.estimatedDurationMinutes}m)",
                    triggerAtEpochMs = triggerMs,
                    deliveryMode = mode,
                    snoozeDurationMinutes = 5,
                    category = tb.category,
                    soundPreset = "chime",
                    customAudioUrl = null,
                    vibrationPattern = if (mode == "hard") "continuous" else "pulse"
                )
            )
        }

        horizonPlans.forEach { plan ->
            if (plan.status == "completed" || plan.status == "cancelled" || plan.startDate.isBlank()) return@forEach
            val eventEpochMs = DateTimeUtils.parseLocalDateTimeEpoch(
                dateStr = plan.startDate,
                timeStr = plan.startTime ?: "09:00",
                zoneId = zoneId
            )
            plan.advanceReminders.forEach { offset ->
                if (!offset.enabled || offset.triggered == true) return@forEach
                val triggerMs = DateTimeUtils.calculateAdvanceReminderTimestamp(
                    targetEpochMs = eventEpochMs,
                    offsetValue = offset.offsetValue,
                    offsetUnit = offset.offsetUnit,
                    zoneId = zoneId
                )
                if (triggerMs <= cutoffMs) return@forEach
                val key = "hz:${plan.id}:${offset.id}"
                val mode = resolveMode(offset.intensity)
                scheduled.add(
                    ScheduledAlarmInstance(
                        uniqueKey = key,
                        sourceId = plan.id,
                        sourceType = "horizon_offset",
                        requestCode = stableRequestCode(key),
                        title = "${plan.title} (${DateTimeUtils.formatOffsetLabel(offset.offsetValue, offset.offsetUnit)})",
                        message = plan.description.ifBlank { "Upcoming plan on ${plan.startDate}" },
                        triggerAtEpochMs = triggerMs,
                        deliveryMode = mode,
                        snoozeDurationMinutes = 15,
                        category = plan.category,
                        soundPreset = "chime",
                        customAudioUrl = offset.customSoundUri ?: plan.customAudioUrl,
                        vibrationPattern = if (mode == "hard") "continuous" else "pulse"
                    )
                )
            }
        }

        return scheduled.sortedBy { it.triggerAtEpochMs }
    }

    fun stableRequestCode(uniqueKey: String): Int {
        // Positive deterministic bounded hash so offsetRequestCode (+10k..+60k) can never overflow signed Int
        return ((uniqueKey.hashCode() and 0x7FFFFFFF) % 99_999_999) + 1
    }

    fun toScheduledInstance(
        record: PendingSnoozeRecord,
        allowHardAlarms: Boolean = true
    ): ScheduledAlarmInstance {
        val effectiveMode = if (!allowHardAlarms && (record.deliveryMode == "hard" || record.deliveryMode == "intrusive")) {
            "normal"
        } else {
            record.deliveryMode
        }
        return ScheduledAlarmInstance(
            uniqueKey = record.uniqueKey,
            sourceId = record.sourceId,
            sourceType = record.sourceType,
            requestCode = stableRequestCode(record.uniqueKey),
            title = record.title,
            message = record.message,
            triggerAtEpochMs = record.triggerAtEpochMs,
            deliveryMode = effectiveMode,
            snoozeDurationMinutes = record.snoozeDurationMinutes.coerceAtLeast(1),
            category = "snoozed",
            soundPreset = record.soundPreset,
            customAudioUrl = record.customAudioUrl,
            vibrationPattern = record.vibrationPattern
        )
    }

    fun pruneActiveSnoozes(
        records: List<PendingSnoozeRecord>,
        nowEpochMs: Long
    ): List<PendingSnoozeRecord> {
        return records
            .filter { it.triggerAtEpochMs > nowEpochMs && it.sourceId.isNotBlank() }
            .groupBy { it.uniqueKey }
            .values
            .map { group -> group.maxBy { it.triggerAtEpochMs } }
            .sortedBy { it.triggerAtEpochMs }
    }
}
