package com.selfcarehero.nativeapp.domain

data class CircadianWindows(
    val wakeMins: Int,
    val bedMins: Int,
    val cortisolPeakStart: Int,
    val cortisolPeakEnd: Int,
    val postPrandialDipStart: Int,
    val postPrandialDipEnd: Int,
    val caffeineCutoffMins: Int,
    val melatoninStartMins: Int
)

enum class CircadianPhase {
    PEAK_CORTISOL,
    FLOW_BAND,
    THERMAL_DIP,
    CAFFEINE_CUTOFF,
    MELATONIN_GATE,
    SLEEP_REST
}

data class CircadianStatus(
    val phase: CircadianPhase,
    val label: String,
    val recommendation: String,
    val windows: CircadianWindows,
    val currentTimeStr: String
)

/**
 * Pure Circadian & Sleep Architecture engine matching src/utils/circadianSleep.ts.
 * Zero mutation, zero alarm side effects.
 */
object CircadianSleepEngine {

    fun parseTimeToMinutes(timeStr: String?): Int {
        if (timeStr.isNullOrBlank()) return 0
        val parts = timeStr.trim().split(":")
        val h = parts.getOrNull(0)?.toIntOrNull() ?: 0
        val m = parts.getOrNull(1)?.toIntOrNull() ?: 0
        return ((h % 24) + 24) % 24 * 60 + m.coerceIn(0, 59)
    }

    fun formatMinutes(totalMins: Int): String {
        val norm = ((totalMins % 1440) + 1440) % 1440
        val h = norm / 60
        val m = norm % 60
        return "%02d:%02d".format(java.util.Locale.US, h, m)
    }

    fun computeCircadianWindows(
        wakeTime: String = "07:00",
        bedTime: String = "23:00",
        caffeineCutoffHoursBeforeSleep: Int = 10,
        screenCurfewHoursBeforeSleep: Int = 2
    ): CircadianWindows {
        val wakeMins = parseTimeToMinutes(wakeTime.ifBlank { "07:00" })
        val bedMins = parseTimeToMinutes(bedTime.ifBlank { "23:00" })

        val cortisolPeakStart = (wakeMins + 45) % 1440
        val cortisolPeakEnd = (wakeMins + 210) % 1440
        val postPrandialDipStart = (wakeMins + 390) % 1440
        val postPrandialDipEnd = (wakeMins + 510) % 1440

        // Matches circadianSleep.ts: default -570m (9.5h) or user-configured cutoff hours if custom
        val cutoffOffsetMins = if (caffeineCutoffHoursBeforeSleep == 10) {
            570
        } else {
            caffeineCutoffHoursBeforeSleep.coerceIn(4, 14) * 60
        }
        val caffeineCutoffMins = ((bedMins - cutoffOffsetMins) % 1440 + 1440) % 1440

        val windDownOffsetMins = if (screenCurfewHoursBeforeSleep == 2) {
            75
        } else {
            screenCurfewHoursBeforeSleep.coerceIn(1, 4) * 60
        }
        val melatoninStartMins = ((bedMins - windDownOffsetMins) % 1440 + 1440) % 1440

        return CircadianWindows(
            wakeMins = wakeMins,
            bedMins = bedMins,
            cortisolPeakStart = cortisolPeakStart,
            cortisolPeakEnd = cortisolPeakEnd,
            postPrandialDipStart = postPrandialDipStart,
            postPrandialDipEnd = postPrandialDipEnd,
            caffeineCutoffMins = caffeineCutoffMins,
            melatoninStartMins = melatoninStartMins
        )
    }

    private fun isTimeInWindow(targetMins: Int, startMins: Int, endMins: Int): Boolean {
        return if (startMins <= endMins) {
            targetMins in startMins..endMins
        } else {
            targetMins >= startMins || targetMins <= endMins
        }
    }

    fun evaluateCircadianStatus(
        currentMins: Int,
        config: CircadianConfig = CircadianConfig()
    ): CircadianStatus {
        val normMins = ((currentMins % 1440) + 1440) % 1440
        val windows = computeCircadianWindows(
            wakeTime = config.wakeTimeStr,
            bedTime = config.bedTimeStr,
            caffeineCutoffHoursBeforeSleep = config.caffeineCutoffHoursBeforeSleep,
            screenCurfewHoursBeforeSleep = config.screenCurfewHoursBeforeSleep
        )

        val isSleeping = isTimeInWindow(normMins, windows.bedMins, (windows.wakeMins - 1 + 1440) % 1440)
        val isWindingDown = !isSleeping && isTimeInWindow(normMins, windows.melatoninStartMins, windows.bedMins)
        val isCortisolPeak = !isSleeping && isTimeInWindow(normMins, windows.cortisolPeakStart, windows.cortisolPeakEnd)
        val isThermalDip = !isSleeping && isTimeInWindow(normMins, windows.postPrandialDipStart, windows.postPrandialDipEnd)
        val isPostCaffeineCutoff = !isSleeping && !isWindingDown &&
            isTimeInWindow(normMins, windows.caffeineCutoffMins, windows.melatoninStartMins)

        return when {
            isSleeping -> CircadianStatus(
                phase = CircadianPhase.SLEEP_REST,
                label = "Rest & Neural Consolidation",
                recommendation = "Protect deep slow-wave and REM cycles. Avoid bright screen light and cognitive strain.",
                windows = windows,
                currentTimeStr = formatMinutes(normMins)
            )
            isWindingDown -> CircadianStatus(
                phase = CircadianPhase.MELATONIN_GATE,
                label = "Circadian Melatonin Gate",
                recommendation = "Dim warm ambient lighting. Transition from effort to calm somatic reading or breathing.",
                windows = windows,
                currentTimeStr = formatMinutes(normMins)
            )
            isCortisolPeak -> CircadianStatus(
                phase = CircadianPhase.PEAK_CORTISOL,
                label = "Peak Cortisol & Executive Focus",
                recommendation = "Optimal deep-work block for analytical output, writing, and hard problem-solving.",
                windows = windows,
                currentTimeStr = formatMinutes(normMins)
            )
            isThermalDip -> CircadianStatus(
                phase = CircadianPhase.THERMAL_DIP,
                label = "Circadian Thermal Dip",
                recommendation = "Natural alertness lull. Favor light admin, walking, or a 10–20 minute restorative pause.",
                windows = windows,
                currentTimeStr = formatMinutes(normMins)
            )
            isPostCaffeineCutoff -> CircadianStatus(
                phase = CircadianPhase.CAFFEINE_CUTOFF,
                label = "Adenosine Clearance Window",
                recommendation = "Hold steady without late stimulants (${formatMinutes(windows.caffeineCutoffMins)} cutoff active) so evening sleep pressure builds cleanly.",
                windows = windows,
                currentTimeStr = formatMinutes(normMins)
            )
            else -> CircadianStatus(
                phase = CircadianPhase.FLOW_BAND,
                label = "Sustained Flow Band",
                recommendation = "Balanced executive alertness for focused skill practice or steady project milestones.",
                windows = windows,
                currentTimeStr = formatMinutes(normMins)
            )
        }
    }

    data class SkyHorizonBand(
        val id: String,
        val label: String,
        val shortLabel: String,
        val startMinute: Int,
        val endMinute: Int,
        val startTime: String,
        val endTime: String,
        val recommendedEnergy: String, // "high" | "medium" | "low" | "recovery"
        val scienceCue: String
    )

    fun buildSkyHorizonBands(config: CircadianConfig = CircadianConfig()): List<SkyHorizonBand> {
        val w = computeCircadianWindows(
            wakeTime = config.wakeTimeStr,
            bedTime = config.bedTimeStr,
            caffeineCutoffHoursBeforeSleep = config.caffeineCutoffHoursBeforeSleep,
            screenCurfewHoursBeforeSleep = config.screenCurfewHoursBeforeSleep
        )
        val startDay = w.wakeMins.coerceIn(240, 720)
        fun unwrapAfter(base: Int, rawMod: Int): Int {
            val norm = ((rawMod % 1440) + 1440) % 1440
            return if (norm < base) norm + 1440 else norm
        }
        val peakStart = maxOf(startDay + 15, unwrapAfter(startDay, w.cortisolPeakStart))
        val peakEnd = maxOf(peakStart + 60, unwrapAfter(startDay, w.cortisolPeakEnd))
        val dipStart = maxOf(peakEnd + 30, unwrapAfter(startDay, w.postPrandialDipStart))
        val dipEnd = maxOf(dipStart + 45, unwrapAfter(startDay, w.postPrandialDipEnd))
        val windDown = maxOf(dipEnd + 60, unwrapAfter(startDay, w.melatoninStartMins))
        val rawBed = unwrapAfter(startDay, w.bedMins)
        val bedEnd = if (rawBed > windDown + 15) rawBed else windDown + 60

        return listOf(
            SkyHorizonBand(
                id = "dawn",
                label = "Dawn Ramp & Morning Light",
                shortLabel = "Dawn",
                startMinute = startDay,
                endMinute = peakStart,
                startTime = formatMinutes(startDay),
                endTime = formatMinutes(peakStart),
                recommendedEnergy = "recovery",
                scienceCue = "Outdoor sunlight and hydration anchor circadian phase clarity."
            ),
            SkyHorizonBand(
                id = "peak",
                label = "Peak Cortisol & Analytical Window",
                shortLabel = "Peak",
                startMinute = peakStart,
                endMinute = peakEnd,
                startTime = formatMinutes(peakStart),
                endTime = formatMinutes(peakEnd),
                recommendedEnergy = "high",
                scienceCue = "Best biological window for hard analytical work and complex creation."
            ),
            SkyHorizonBand(
                id = "flow",
                label = "Solar Flow & Collaboration",
                shortLabel = "Flow",
                startMinute = peakEnd,
                endMinute = dipStart,
                startTime = formatMinutes(peakEnd),
                endTime = formatMinutes(dipStart),
                recommendedEnergy = "medium",
                scienceCue = "Steady alertness ideal for skill drills, coding, or teamwork."
            ),
            SkyHorizonBand(
                id = "dip",
                label = "Afternoon Thermal Dip",
                shortLabel = "Dip",
                startMinute = dipStart,
                endMinute = dipEnd,
                startTime = formatMinutes(dipStart),
                endTime = formatMinutes(dipEnd),
                recommendedEnergy = "low",
                scienceCue = "Natural core alertness dip — ideal for light admin, walks, or rest."
            ),
            SkyHorizonBand(
                id = "dusk",
                label = "Evening Steady & Adenosine Gate",
                shortLabel = "Dusk",
                startMinute = dipEnd,
                endMinute = windDown,
                startTime = formatMinutes(dipEnd),
                endTime = formatMinutes(windDown),
                recommendedEnergy = "medium",
                scienceCue = "Secondary alertness wave; finish deliberate work before wind-down."
            ),
            SkyHorizonBand(
                id = "night",
                label = "Melatonin Gate & Shutdown",
                shortLabel = "Night",
                startMinute = windDown,
                endMinute = bedEnd,
                startTime = formatMinutes(windDown),
                endTime = formatMinutes(bedEnd),
                recommendedEnergy = "recovery",
                scienceCue = "Dim light, shutdown review, and gentle reading prepare deep sleep."
            )
        )
    }

    fun computeCircadianFitPercent(
        tasks: List<TimeBlockTask>,
        config: CircadianConfig = CircadianConfig()
    ): Int {
        val scheduled = tasks.filter {
            it.inTimeline &&
                it.scheduledTime.isNotBlank() &&
                it.status !in setOf("skipped", "cancelled", "retired") &&
                it.outcome !in setOf("skipped", "cancelled", "abandoned")
        }
        if (scheduled.isEmpty()) return 100
        val bands = buildSkyHorizonBands(config)
        var aligned = 0
        for (tb in scheduled) {
            val mins = ((parseTimeToMinutes(tb.scheduledTime) % 1440) + 1440) % 1440
            val band = bands.firstOrNull {
                mins in it.startMinute until it.endMinute ||
                    (mins + 1440) in it.startMinute until it.endMinute
            }
            val desired = when {
                tb.category in setOf("deep-work", "creative", "urgent", "work") -> "high"
                tb.category in setOf("recovery", "buffer", "mindfulness", "rest") -> "recovery"
                tb.category in setOf("admin", "shallow-work") -> "low"
                else -> "medium"
            }
            val fits = band == null ||
                band.recommendedEnergy == desired ||
                (desired == "high" && band.recommendedEnergy == "medium") ||
                (desired == "medium" && band.recommendedEnergy in setOf("high", "medium", "low")) ||
                (desired == "low" && band.recommendedEnergy in setOf("low", "recovery", "medium")) ||
                (desired == "recovery" && band.recommendedEnergy in setOf("recovery", "low"))
            if (fits) aligned++
        }
        return ((aligned.toDouble() / scheduled.size.toDouble()) * 100.0).toInt().coerceIn(0, 100)
    }
}

