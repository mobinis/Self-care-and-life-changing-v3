package com.selfcarehero.nativeapp.domain

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

enum class UnifiedNextStepActionKind {
    START_BLOCK,
    RESUME_TIMER,
    START_LOW_ENERGY_RESET,
    SCHEDULE_UNSCHEDULED,
    OPEN_QUICK_ADD
}

data class UnifiedNextBestStep(
    val title: String,
    val durationMinutes: Int,
    val reasonLine: String,
    val actionKind: UnifiedNextStepActionKind,
    val targetBlock: TimeBlockTask? = null,
    val canMove: Boolean = false,
    val primaryLabel: String = "Start",
    val secondaryLabel: String = "Move"
)

data class UnifiedInProgressBanner(
    val title: String,
    val blockId: String?,
    val durationSummary: String,
    val isPaused: Boolean,
    val isTimerBacked: Boolean
)

data class UnifiedAgendaRow(
    val block: TimeBlockTask,
    val derived: DerivedBlockStateInfo,
    val period: DayPeriodKey,
    val displayTime: String,
    val durationLabel: String,
    val isDone: Boolean,
    val isNow: Boolean,
    val isPaused: Boolean,
    val isMissedCalm: Boolean
)

data class UnifiedAgendaPeriodSection(
    val period: DayPeriodKey,
    val label: String,
    val rows: List<UnifiedAgendaRow>,
    val blockCount: Int,
    val totalMinutes: Int,
    val summaryLabel: String
)

data class UnifiedAgendaState(
    val dateStr: String,
    val formattedDate: String,
    val isToday: Boolean,
    val lowEnergyMode: Boolean,
    val nextBestStep: UnifiedNextBestStep,
    val inProgress: UnifiedInProgressBanner?,
    val sections: List<UnifiedAgendaPeriodSection>,
    val unscheduledBlocks: List<TimeBlockTask>,
    val completedCount: Int,
    val totalScheduledCount: Int
)

enum class HorizonRowKind {
    FOCUS_BLOCK,
    BREAK_BUFFER,
    OPEN_TIME
}

data class HorizonCurvePoint(
    val minuteOfDay: Int,
    val normalizedX: Float,
    val energyLevel: Float,
    val label: String
)

data class HorizonTimelineRow(
    val id: String,
    val kind: HorizonRowKind,
    val startMinute: Int,
    val endMinute: Int,
    val startLabel: String,
    val untilLabel: String,
    val title: String,
    val subtitle: String,
    val durationMinutes: Int,
    val isNow: Boolean,
    val isCompleted: Boolean,
    val isPaused: Boolean,
    val block: TimeBlockTask? = null,
    val openStartTime24h: String? = null
)

data class HorizonPlanState(
    val selectedDate: String,
    val formattedDate: String,
    val isToday: Boolean,
    val isTomorrow: Boolean,
    val startHour: Int,
    val endHour: Int,
    val currentMinuteNormalized: Float?,
    val currentEnergyNormalized: Float?,
    val curvePoints: List<HorizonCurvePoint>,
    val activePhaseLabel: String,
    val circadianFitPercent: Int,
    val rows: List<HorizonTimelineRow>,
    val openSlotCount: Int,
    val totalOpenMinutes: Int,
    val flexibleTasks: List<TimeBlockTask>,
    val nextRecommendedOpenSlot: FreeTimeSlot?
)

/**
 * Pure Kotlin derivation engine for:
 * - Option D ("Unified Agenda") in Time Blocking Now
 * - Option B ("Horizon") in Time Blocking Plan
 *
 * Reads strictly from Cairn's existing AppState / HierarchicalDayTimeline / CircadianConfig
 * without duplicating progress state or introducing any Android framework dependency.
 */
object UnifiedAgendaAndHorizonEngine {

    private val DISPLAY_DATE_FMT: DateTimeFormatter =
        DateTimeFormatter.ofPattern("EEE, MMM d, yyyy", Locale.US)

    private val BREAK_KEYWORDS = listOf(
        "break", "rest", "walk", "hydrate", "stretch", "lunch", "dinner",
        "breakfast", "buffer", "recovery", "pause", "nap", "breathe", "breath"
    )

    fun formatFriendlyDate(dateStr: String): String {
        return try {
            LocalDate.parse(dateStr).format(DISPLAY_DATE_FMT)
        } catch (_: Exception) {
            dateStr
        }
    }

    fun formatCompactClock(totalMinutes: Int): String {
        val norm = ((totalMinutes % 1440) + 1440) % 1440
        val h24 = norm / 60
        val m = norm % 60
        val h12 = when {
            h24 == 0 -> 12
            h24 > 12 -> h24 - 12
            else -> h24
        }
        return "$h12:%02d".format(Locale.US, m)
    }

    fun isBreakOrRecoveryBlock(block: TimeBlockTask, categoryName: String? = null): Boolean {
        val cat = block.category.lowercase()
        val catLabel = categoryName.orEmpty().lowercase()
        val title = block.title.lowercase()
        if (cat.contains("recovery") || cat.contains("rest") || cat.contains("break") || cat.contains("health")) {
            return true
        }
        if (catLabel.contains("recovery") || catLabel.contains("rest") || catLabel.contains("break")) {
            return true
        }
        return BREAK_KEYWORDS.any { kw -> title.contains(kw) }
    }

    fun buildUnifiedAgendaState(
        timeline: HierarchicalDayTimeline,
        activeTimer: ActiveTimeBlockTimerSession?,
        nowMinutes: Int,
        nowEpochMs: Long,
        categoryMap: Map<String, CategoryTag> = emptyMap()
    ): UnifiedAgendaState {
        val lowEnergy = timeline.lowEnergyMode
        val activeEntry = timeline.timelineEntries.firstOrNull {
            it.derived.canonicalState == CanonicalBlockState.ACTIVE
        }
        val inProgress = buildInProgressBanner(activeTimer, activeEntry, nowEpochMs)

        val sections = listOf(
            DayPeriodKey.MORNING,
            DayPeriodKey.AFTERNOON,
            DayPeriodKey.EVENING
        ).mapNotNull { periodKey ->
            val periodEntries = timeline.timelinePeriods
                .firstOrNull { it.key == periodKey }
                ?.entries
                .orEmpty()
                .filter { it.derived.canonicalState != CanonicalBlockState.SKIPPED }
                .sortedBy { it.derived.startMinute }

            if (periodEntries.isEmpty()) return@mapNotNull null

            val rows = periodEntries.map { entry ->
                val effectiveDur = TimeBlockLifecycleEngine.resolveEffectiveBlockDuration(entry.block)
                val isDone = entry.derived.canonicalState == CanonicalBlockState.COMPLETED
                val isNow = entry.derived.canonicalState == CanonicalBlockState.ACTIVE ||
                    (timeline.isToday && !isDone && entry.derived.isCurrentWindow)
                val isMissedCalm = entry.derived.canonicalState == CanonicalBlockState.MISSED
                UnifiedAgendaRow(
                    block = entry.block,
                    derived = entry.derived,
                    period = periodKey,
                    displayTime = formatCompactClock(entry.derived.startMinute),
                    durationLabel = "$effectiveDur min",
                    isDone = isDone,
                    isNow = isNow,
                    isPaused = entry.derived.isPaused,
                    isMissedCalm = isMissedCalm
                )
            }
            val totalMins = rows.sumOf {
                TimeBlockLifecycleEngine.resolveEffectiveBlockDuration(it.block)
            }
            val blockWord = if (rows.size == 1) "block" else "blocks"
            UnifiedAgendaPeriodSection(
                period = periodKey,
                label = periodKey.label,
                rows = rows,
                blockCount = rows.size,
                totalMinutes = totalMins,
                summaryLabel = "${rows.size} $blockWord · $totalMins min"
            )
        }

        val nextBestStep = deriveNextBestStep(
            timeline = timeline,
            activeTimer = activeTimer,
            inProgress = inProgress,
            nowMinutes = nowMinutes,
            categoryMap = categoryMap
        )

        val completedCount = timeline.timelineEntries.count {
            it.derived.canonicalState == CanonicalBlockState.COMPLETED
        }

        return UnifiedAgendaState(
            dateStr = timeline.selectedDate,
            formattedDate = formatFriendlyDate(timeline.selectedDate),
            isToday = timeline.isToday,
            lowEnergyMode = lowEnergy,
            nextBestStep = nextBestStep,
            inProgress = inProgress,
            sections = sections,
            unscheduledBlocks = timeline.unscheduledBlocks.map { it.block },
            completedCount = completedCount,
            totalScheduledCount = timeline.timelineEntries.size
        )
    }

    private fun buildInProgressBanner(
        activeTimer: ActiveTimeBlockTimerSession?,
        activeEntry: TimelineAgendaEntry?,
        nowEpochMs: Long
    ): UnifiedInProgressBanner? {
        if (activeTimer != null && activeTimer.phase != "ended") {
            val isPaused = activeTimer.phase == "paused"
            val liveDeltaSec = if (!isPaused && activeTimer.phaseStartedAtEpochMs > 0L && nowEpochMs > activeTimer.phaseStartedAtEpochMs) {
                ((nowEpochMs - activeTimer.phaseStartedAtEpochMs) / 1000L).coerceIn(0L, 24L * 3600L).toInt()
            } else {
                0
            }
            val elapsedSec = activeTimer.accumulatedWorkSeconds + if (activeTimer.phase == "work") liveDeltaSec else 0
            val remainingSec = (activeTimer.targetWorkSeconds - elapsedSec).coerceAtLeast(0)
            val minsLabel = if (remainingSec > 0) {
                "${max(1, (remainingSec + 59) / 60)} min"
            } else {
                "${max(1, elapsedSec / 60)} min"
            }
            return UnifiedInProgressBanner(
                title = activeTimer.title.ifBlank { "In progress" },
                blockId = activeTimer.linkedBlockId,
                durationSummary = if (isPaused) "$minsLabel · paused" else minsLabel,
                isPaused = isPaused,
                isTimerBacked = true
            )
        }

        if (activeEntry != null) {
            val dur = TimeBlockLifecycleEngine.resolveEffectiveBlockDuration(activeEntry.block)
            return UnifiedInProgressBanner(
                title = TimeBlockLifecycleEngine.resolveEffectiveBlockTitle(activeEntry.block),
                blockId = activeEntry.block.id,
                durationSummary = if (activeEntry.derived.isPaused) "$dur min · paused" else "$dur min",
                isPaused = activeEntry.derived.isPaused,
                isTimerBacked = false
            )
        }

        return null
    }

    private fun deriveNextBestStep(
        timeline: HierarchicalDayTimeline,
        activeTimer: ActiveTimeBlockTimerSession?,
        inProgress: UnifiedInProgressBanner?,
        nowMinutes: Int,
        categoryMap: Map<String, CategoryTag>
    ): UnifiedNextBestStep {
        val lowEnergy = timeline.lowEnergyMode
        val activeBlockId = inProgress?.blockId

        val remainingEntries = timeline.timelineEntries.filter {
            it.derived.canonicalState != CanonicalBlockState.COMPLETED &&
                it.derived.canonicalState != CanonicalBlockState.SKIPPED
        }.sortedBy { it.derived.startMinute }

        val candidatesExcludingActive = remainingEntries.filter { it.block.id != activeBlockId }

        if (lowEnergy) {
            // Non-punitive, gentle low-energy selector:
            // Prefer a short/gentle/break block first; otherwise suggest a calm 15-min reset or micro-step.
            val gentleCandidate = candidatesExcludingActive.firstOrNull { entry ->
                val dur = TimeBlockLifecycleEngine.resolveEffectiveBlockDuration(entry.block)
                val catName = categoryMap[entry.block.category]?.name
                dur <= 25 ||
                    entry.block.activeScopeVariant.equals("minimum", ignoreCase = true) ||
                    entry.block.isProtectedRecovery == true ||
                    entry.block.tags.orEmpty().any {
                        it.equals("low-energy", ignoreCase = true) ||
                            it.equals("gentle", ignoreCase = true) ||
                            it.equals("low", ignoreCase = true)
                    } ||
                    isBreakOrRecoveryBlock(entry.block, catName)
            }
            if (gentleCandidate != null) {
                val dur = TimeBlockLifecycleEngine.resolveEffectiveBlockDuration(gentleCandidate.block)
                val title = TimeBlockLifecycleEngine.resolveEffectiveBlockTitle(gentleCandidate.block)
                return UnifiedNextBestStep(
                    title = title,
                    durationMinutes = dur,
                    reasonLine = "$dur minutes · fits your energy",
                    actionKind = UnifiedNextStepActionKind.START_BLOCK,
                    targetBlock = gentleCandidate.block,
                    canMove = true,
                    primaryLabel = "Start",
                    secondaryLabel = "Move"
                )
            }

            val nextAny = candidatesExcludingActive.firstOrNull() ?: remainingEntries.firstOrNull()
            return UnifiedNextBestStep(
                title = "Take a short walk",
                durationMinutes = 15,
                reasonLine = "15 minutes · fits your energy",
                actionKind = UnifiedNextStepActionKind.START_LOW_ENERGY_RESET,
                targetBlock = nextAny?.block,
                canMove = nextAny != null,
                primaryLabel = "Start",
                secondaryLabel = "Move"
            )
        }

        // Standard mode: if timer is paused, offer calm Resume first.
        if (activeTimer != null && activeTimer.phase == "paused") {
            val targetBlock = timeline.timelineEntries.firstOrNull { it.block.id == activeTimer.linkedBlockId }?.block
            val targetMins = max(5, activeTimer.targetWorkSeconds / 60)
            return UnifiedNextBestStep(
                title = activeTimer.title.ifBlank { "Resume current block" },
                durationMinutes = targetMins,
                reasonLine = "$targetMins minutes · paused · ready when you are",
                actionKind = UnifiedNextStepActionKind.RESUME_TIMER,
                targetBlock = targetBlock,
                canMove = targetBlock != null,
                primaryLabel = "Resume",
                secondaryLabel = "Move"
            )
        }

        val preferredEntry = when {
            activeBlockId != null -> candidatesExcludingActive.firstOrNull { it.derived.startMinute >= nowMinutes - 15 }
                ?: candidatesExcludingActive.firstOrNull()
                ?: timeline.focalBlock
            else -> timeline.focalBlock ?: remainingEntries.firstOrNull()
        }

        if (preferredEntry != null) {
            val dur = TimeBlockLifecycleEngine.resolveEffectiveBlockDuration(preferredEntry.block)
            val title = TimeBlockLifecycleEngine.resolveEffectiveBlockTitle(preferredEntry.block)
            val reason = when {
                preferredEntry.derived.isCurrentWindow -> "$dur minutes · scheduled now"
                preferredEntry.derived.canonicalState == CanonicalBlockState.MISSED ->
                    "$dur minutes · open to pick up or move"
                else -> "$dur minutes · scheduled at ${formatCompactClock(preferredEntry.derived.startMinute)}"
            }
            return UnifiedNextBestStep(
                title = title,
                durationMinutes = dur,
                reasonLine = reason,
                actionKind = UnifiedNextStepActionKind.START_BLOCK,
                targetBlock = preferredEntry.block,
                canMove = true,
                primaryLabel = "Start",
                secondaryLabel = "Move"
            )
        }

        val firstFlexible = timeline.unscheduledBlocks.firstOrNull()?.block
        if (firstFlexible != null) {
            val dur = TimeBlockLifecycleEngine.resolveEffectiveBlockDuration(firstFlexible)
            return UnifiedNextBestStep(
                title = firstFlexible.title,
                durationMinutes = dur,
                reasonLine = "$dur minutes · flexible task ready to schedule",
                actionKind = UnifiedNextStepActionKind.SCHEDULE_UNSCHEDULED,
                targetBlock = firstFlexible,
                canMove = true,
                primaryLabel = "Start",
                secondaryLabel = "Move"
            )
        }

        if (timeline.timelineEntries.isNotEmpty() && remainingEntries.isEmpty()) {
            return UnifiedNextBestStep(
                title = "All planned blocks complete",
                durationMinutes = 15,
                reasonLine = "Rest or add a light block whenever you wish",
                actionKind = UnifiedNextStepActionKind.OPEN_QUICK_ADD,
                targetBlock = null,
                canMove = false,
                primaryLabel = "Quick add",
                secondaryLabel = "Plan"
            )
        }

        return UnifiedNextBestStep(
            title = "Start with one calm block",
            durationMinutes = 25,
            reasonLine = "25 minutes · clear schedule ahead",
            actionKind = UnifiedNextStepActionKind.OPEN_QUICK_ADD,
            targetBlock = null,
            canMove = false,
            primaryLabel = "Quick add",
            secondaryLabel = "Plan"
        )
    }

    fun evaluateCircadianEnergyAtMinute(
        minuteOfDay: Int,
        config: CircadianConfig
    ): Float {
        val w = CircadianSleepEngine.computeCircadianWindows(
            wakeTime = config.wakeTimeStr,
            bedTime = config.bedTimeStr,
            caffeineCutoffHoursBeforeSleep = config.caffeineCutoffHoursBeforeSleep,
            screenCurfewHoursBeforeSleep = config.screenCurfewHoursBeforeSleep
        )
        fun unwrap(base: Int, raw: Int): Int {
            val norm = ((raw % 1440) + 1440) % 1440
            return if (norm < base) norm + 1440 else norm
        }
        val base = w.wakeMins
        val pStart = unwrap(base, w.cortisolPeakStart)
        val pEnd = max(pStart + 30, unwrap(base, w.cortisolPeakEnd))
        val dStart = max(pEnd + 15, unwrap(base, w.postPrandialDipStart))
        val dEnd = max(dStart + 30, unwrap(base, w.postPrandialDipEnd))
        val mStart = max(dEnd + 30, unwrap(base, w.melatoninStartMins))

        val peakCenter = (pStart + pEnd) / 2.0
        val dipCenter = (dStart + dEnd) / 2.0
        val afternoonPeak = (dEnd + mStart) / 2.0
        val m = unwrap(base, minuteOfDay).toDouble()

        val morningBump = 0.42 * exp(-((m - peakCenter) * (m - peakCenter)) / (2.0 * 140.0 * 140.0))
        val afternoonBump = 0.28 * exp(-((m - afternoonPeak) * (m - afternoonPeak)) / (2.0 * 135.0 * 135.0))
        val dipValley = -0.22 * exp(-((m - dipCenter) * (m - dipCenter)) / (2.0 * 80.0 * 80.0))
        val eveningSlope = if (m > mStart) {
            -0.25 * ((m - mStart) / 120.0).coerceIn(0.0, 1.0)
        } else {
            0.0
        }

        val raw = (0.48 + morningBump + afternoonBump + dipValley + eveningSlope).toFloat()
        return if (raw.isFinite()) raw.coerceIn(0.16f, 0.96f) else 0.52f
    }

    fun buildHorizonPlanState(
        allTasks: List<TimeBlockTask>,
        selectedDate: String,
        todayStr: String,
        nowMinutes: Int,
        settings: TimeBlockingSettings,
        circadianConfig: CircadianConfig,
        categoryMap: Map<String, CategoryTag> = emptyMap()
    ): HorizonPlanState {
        val startHour = settings.startHour.coerceIn(5, 11)
        val endHour = settings.endHour.coerceIn(startHour + 6, 23)
        val dayStartMin = startHour * 60
        val dayEndMin = endHour * 60
        val totalSpan = max(60, dayEndMin - dayStartMin)

        val isToday = selectedDate == todayStr
        val tomorrowStr = DateTimeUtils.getTomorrowStr(todayStr)
        val isTomorrow = selectedDate == tomorrowStr

        // Build 9 smooth circadian curve sample points across Morning -> Afternoon -> Evening
        val sampleCount = 9
        val curvePoints = (0 until sampleCount).map { idx ->
            val frac = idx.toFloat() / (sampleCount - 1).toFloat()
            val minute = (dayStartMin + frac * totalSpan).roundToInt()
            val label = when {
                minute < 12 * 60 -> "Morning"
                minute < 17 * 60 -> "Afternoon"
                else -> "Evening"
            }
            HorizonCurvePoint(
                minuteOfDay = minute,
                normalizedX = frac,
                energyLevel = evaluateCircadianEnergyAtMinute(minute, circadianConfig),
                label = label
            )
        }

        val currentNorm = if (isToday) {
            ((nowMinutes - dayStartMin).toFloat() / totalSpan.toFloat()).coerceIn(0f, 1f)
        } else {
            null
        }
        val currentEnergy = if (isToday) {
            evaluateCircadianEnergyAtMinute(nowMinutes, circadianConfig)
        } else {
            null
        }
        val activePhaseLabel = when {
            !isToday -> "Afternoon"
            nowMinutes < 12 * 60 -> "Morning"
            nowMinutes < 17 * 60 -> "Afternoon"
            else -> "Evening"
        }

        val dayTasks = allTasks.filter { it.date == selectedDate }
        val scheduled = TimeBlockingEngine.sortTimeBlockTasksChronologically(
            dayTasks.filter {
                it.inTimeline && it.scheduledTime.isNotBlank() &&
                    it.status != "skipped" && it.status != "cancelled" && it.status != "retired"
            }
        )
        val flexible = allTasks.filter {
            !it.inTimeline && !it.completed &&
                it.status != "skipped" && it.status != "cancelled" && it.status != "retired" &&
                (it.date == selectedDate || it.date.isBlank() || it.date == todayStr)
        }

        val rows = mutableListOf<HorizonTimelineRow>()
        var cursorMin = dayStartMin
        var openSlotCount = 0
        var totalOpenMinutes = 0

        fun addOpenRow(gapStart: Int, gapEnd: Int) {
            val dur = gapEnd - gapStart
            if (dur < 15) return
            openSlotCount += 1
            totalOpenMinutes += dur
            val start24 = DateTimeUtils.formatMinutesToTime(gapStart)
            rows.add(
                HorizonTimelineRow(
                    id = "open_${selectedDate}_${gapStart}_$gapEnd",
                    kind = HorizonRowKind.OPEN_TIME,
                    startMinute = gapStart,
                    endMinute = gapEnd,
                    startLabel = formatCompactClock(gapStart),
                    untilLabel = "Until ${formatCompactClock(gapEnd)}",
                    title = "Open time",
                    subtitle = "Available slot · ${dur}m",
                    durationMinutes = dur,
                    isNow = isToday && nowMinutes in gapStart until gapEnd,
                    isCompleted = false,
                    isPaused = false,
                    block = null,
                    openStartTime24h = start24
                )
            )
        }

        scheduled.forEach { block ->
            val startMin = DateTimeUtils.parseTimeMinutes(block.scheduledTime)
            val dur = TimeBlockLifecycleEngine.resolveEffectiveBlockDuration(block)
            val endMin = block.plannedEndTime?.takeIf { it.isNotBlank() }
                ?.let { DateTimeUtils.parseTimeMinutes(it) }
                ?.takeIf { it > startMin }
                ?: (startMin + dur)

            if (startMin > cursorMin && rows.isNotEmpty()) {
                addOpenRow(cursorMin, startMin)
            } else if (rows.isEmpty() && startMin >= dayStartMin + 30 && (!isToday || startMin > nowMinutes + 15)) {
                val leadStart = if (isToday) max(dayStartMin, ((nowMinutes + 14) / 15) * 15) else dayStartMin
                if (startMin - leadStart >= 30) {
                    addOpenRow(leadStart, startMin)
                }
            }

            val catName = categoryMap[block.category]?.name
            val isBreak = isBreakOrRecoveryBlock(block, catName)
            val isNow = isToday && !block.completed &&
                (block.status == "in_progress" || block.status == "inProgress" || nowMinutes in startMin until endMin)
            val subtitlePrefix = when {
                isBreak -> catName?.takeIf { it.isNotBlank() } ?: "Recovery buffer"
                !catName.isNullOrBlank() -> catName
                else -> "Deep work"
            }

            rows.add(
                HorizonTimelineRow(
                    id = block.id,
                    kind = if (isBreak) HorizonRowKind.BREAK_BUFFER else HorizonRowKind.FOCUS_BLOCK,
                    startMinute = startMin,
                    endMinute = endMin,
                    startLabel = formatCompactClock(startMin),
                    untilLabel = "Until ${formatCompactClock(endMin)}",
                    title = TimeBlockLifecycleEngine.resolveEffectiveBlockTitle(block),
                    subtitle = "$subtitlePrefix · ${dur}m",
                    durationMinutes = dur,
                    isNow = isNow,
                    isCompleted = block.completed,
                    isPaused = block.status == "paused",
                    block = block,
                    openStartTime24h = null
                )
            )

            cursorMin = max(cursorMin, endMin)

            val bufferMins = block.bufferMinutes ?: 0
            if (bufferMins >= 5 && !isBreak) {
                val bufStart = endMin
                val bufEnd = endMin + bufferMins
                rows.add(
                    HorizonTimelineRow(
                        id = "buf_${block.id}",
                        kind = HorizonRowKind.BREAK_BUFFER,
                        startMinute = bufStart,
                        endMinute = bufEnd,
                        startLabel = formatCompactClock(bufStart),
                        untilLabel = "Until ${formatCompactClock(bufEnd)}",
                        title = "Break",
                        subtitle = "Recovery buffer · ${bufferMins}m",
                        durationMinutes = bufferMins,
                        isNow = isToday && nowMinutes in bufStart until bufEnd,
                        isCompleted = block.completed,
                        isPaused = false,
                        block = null,
                        openStartTime24h = DateTimeUtils.formatMinutesToTime(bufStart)
                    )
                )
                cursorMin = max(cursorMin, bufEnd)
            }
        }

        if (scheduled.isEmpty()) {
            // Present clean morning/afternoon/evening open windows when day has no blocks yet
            val morningStart = max(dayStartMin, 8 * 60)
            addOpenRow(morningStart, min(dayEndMin, morningStart + 90))
            addOpenRow(13 * 60, min(dayEndMin, 14 * 60 + 30))
            addOpenRow(17 * 60, min(dayEndMin, 18 * 60))
        } else if (dayEndMin - cursorMin >= 30) {
            addOpenRow(cursorMin, min(dayEndMin, cursorMin + 60))
        }

        val circadianFit = CircadianSleepEngine.computeCircadianFitPercent(scheduled, circadianConfig)
        val nextFree = TimeBlockLifecycleEngine.findNextFreeTimeSlot(
            tasks = allTasks,
            selectedDate = selectedDate,
            durationMinutes = 30,
            todayStr = todayStr,
            nowMinutes = if (isToday) nowMinutes else dayStartMin,
            startHour = startHour,
            endHour = endHour
        )

        return HorizonPlanState(
            selectedDate = selectedDate,
            formattedDate = formatFriendlyDate(selectedDate),
            isToday = isToday,
            isTomorrow = isTomorrow,
            startHour = startHour,
            endHour = endHour,
            currentMinuteNormalized = currentNorm,
            currentEnergyNormalized = currentEnergy,
            curvePoints = curvePoints,
            activePhaseLabel = activePhaseLabel,
            circadianFitPercent = circadianFit,
            rows = rows,
            openSlotCount = openSlotCount,
            totalOpenMinutes = totalOpenMinutes,
            flexibleTasks = flexible,
            nextRecommendedOpenSlot = nextFree
        )
    }
}
