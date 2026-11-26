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
        return "%02d:%02d".format(h, m)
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
}
