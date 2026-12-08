package com.selfcarehero.nativeapp.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.selfcarehero.nativeapp.domain.AnalyticsAndReviewEngine
import com.selfcarehero.nativeapp.domain.XpAndStreakEngine
import com.selfcarehero.nativeapp.ui.GrowthHub
import com.selfcarehero.nativeapp.ui.SanctuaryRoute
import com.selfcarehero.nativeapp.ui.SanctuaryViewModel
import com.selfcarehero.nativeapp.ui.components.CairnCard
import com.selfcarehero.nativeapp.ui.components.CairnIcons
import com.selfcarehero.nativeapp.ui.components.CairnSecondaryButton
import com.selfcarehero.nativeapp.ui.components.CairnSelectChip
import com.selfcarehero.nativeapp.ui.components.CairnSunkenBox
import com.selfcarehero.nativeapp.ui.components.CairnTagBadge
import com.selfcarehero.nativeapp.ui.theme.CairnMonoFamily
import com.selfcarehero.nativeapp.ui.theme.LocalSanctuaryStyle
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

@Composable
fun InsightsScreen(
    viewModel: SanctuaryViewModel,
    onNavigate: (SanctuaryRoute) -> Unit,
    modifier: Modifier = Modifier
) {
    val style = LocalSanctuaryStyle.current
    val appState by viewModel.appState.collectAsState()
    val progression = remember(appState.ev) { XpAndStreakEngine.computeProgression(appState.ev) }
    var horizonDays by rememberSaveable { mutableIntStateOf(30) }
    var subTab by rememberSaveable { mutableStateOf("radar") } // radar | matrix | deep | execution

    val radar = remember(appState, horizonDays) {
        AnalyticsAndReviewEngine.computeMultiAxisPillarRadar(appState, days = horizonDays)
    }
    val weeklyInsights = remember(appState) { AnalyticsAndReviewEngine.computeWeeklyInsights(appState) }
    val analytics = remember(appState) { AnalyticsAndReviewEngine.computeAnalytics(appState) }
    val heatmap = remember(appState) { AnalyticsAndReviewEngine.computeRollingStreakRecap(appState, daysCount = 28) }
    val execution = remember(appState, horizonDays) {
        AnalyticsAndReviewEngine.computePlannedVsActualExecution(
            timeBlocks = appState.connectedTimeBlocks.orEmpty(),
            days = min(14, horizonDays)
        )
    }
    val gauges = remember(appState, horizonDays) {
        AnalyticsAndReviewEngine.computeRadialGaugeMetrics(appState, days = horizonDays)
    }
    val friction = remember(appState.frictionLogs) {
        AnalyticsAndReviewEngine.analyzeFrictionPatterns(appState.frictionLogs.orEmpty())
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(style.bg),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(style.listSpacing)
    ) {
        // 1. Sub-tabs (Preview exact order & active soft-ember chip)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    "radar" to "Radar Balance",
                    "matrix" to "28-Day Matrix",
                    "deep" to "Mood & Skills",
                    "execution" to "Planned vs Actual"
                ).forEach { (id, label) ->
                    CairnSelectChip(
                        label = label,
                        selected = subTab == id,
                        onClick = { subTab = id },
                        isEmberHighlight = true,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .semantics {
                                role = Role.Tab
                                selected = subTab == id
                            }
                    )
                }
            }
        }

        // 2. Body by Sub-tab (Radar Balance card right near top like Preview screenshot)
        when (subTab) {
            "radar" -> item {
                val polyColor = style.primary
                val guideColor = style.line
                val weakestAxis = radar.dimensions.minByOrNull { it.score }
                val ringPath = remember { Path() }
                val dataPath = remember { Path() }
                val radarSummary = remember(radar) {
                    "5-axis pillar balance radar. Dominant: ${radar.dominantAxis}. Symmetry ${radar.overallSymmetryScore}%. " +
                        radar.dimensions.joinToString(", ") { "${it.label} ${it.score} out of 100" }
                }

                SanctuarySectionCard(title = "5-AXIS PILLAR BALANCE RADAR") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Dominant: ${radar.dominantAxis}",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = style.text
                        )
                        Text(
                            text = "Symmetry ${radar.overallSymmetryScore}%",
                            style = MaterialTheme.typography.titleSmall,
                            fontFamily = CairnMonoFamily,
                            fontWeight = FontWeight.Bold,
                            color = style.text
                        )
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(224.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(
                            modifier = Modifier
                                .size(204.dp)
                                .semantics { contentDescription = radarSummary }
                        ) {
                            val center = Offset(size.width / 2f, size.height / 2f)
                            val radius = min(size.width, size.height) * 0.44f
                            val count = radar.dimensions.size.coerceAtLeast(3)

                            listOf(0.25f, 0.5f, 0.75f, 1.0f).forEach { scale ->
                                ringPath.reset()
                                for (i in 0 until count) {
                                    val angle = (i * 2.0 * PI / count) - PI / 2.0
                                    val pt = Offset(
                                        center.x + (radius * scale * cos(angle)).toFloat(),
                                        center.y + (radius * scale * sin(angle)).toFloat()
                                    )
                                    if (i == 0) ringPath.moveTo(pt.x, pt.y) else ringPath.lineTo(pt.x, pt.y)
                                }
                                ringPath.close()
                                drawPath(ringPath, color = guideColor, style = Stroke(width = 1.5f))
                            }

                            for (i in 0 until count) {
                                val angle = (i * 2.0 * PI / count) - PI / 2.0
                                drawLine(
                                    color = guideColor,
                                    start = center,
                                    end = Offset(
                                        center.x + (radius * cos(angle)).toFloat(),
                                        center.y + (radius * sin(angle)).toFloat()
                                    ),
                                    strokeWidth = 1.5f
                                )
                            }

                            dataPath.reset()
                            radar.dimensions.forEachIndexed { idx, dim ->
                                val frac = (dim.score / 100f).coerceIn(0.03f, 1f)
                                val angle = (idx * 2.0 * PI / count) - PI / 2.0
                                val pt = Offset(
                                    center.x + (radius * frac * cos(angle)).toFloat(),
                                    center.y + (radius * frac * sin(angle)).toFloat()
                                )
                                if (idx == 0) dataPath.moveTo(pt.x, pt.y) else dataPath.lineTo(pt.x, pt.y)
                                drawCircle(color = polyColor, radius = 4.5f, center = pt)
                            }
                            dataPath.close()
                            drawPath(dataPath, color = polyColor.copy(alpha = 0.18f), style = Fill)
                            drawPath(dataPath, color = polyColor, style = Stroke(width = 2.5f))
                        }
                    }

                    radar.dimensions.forEach { dim ->
                        val frac = (dim.score / 100f).coerceIn(0f, 1f)
                        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${dim.icon} ${dim.label}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = style.text,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "${dim.score}/100 · ${dim.details}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = CairnMonoFamily,
                                    color = style.text2,
                                    maxLines = 1
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Canvas(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(4.dp)
                                ) {
                                    drawRoundRect(
                                        color = style.emberSoft,
                                        topLeft = Offset.Zero,
                                        size = Size(size.width, size.height),
                                        cornerRadius = CornerRadius(size.height / 2f, size.height / 2f)
                                    )
                                    if (frac > 0f) {
                                        drawRoundRect(
                                            color = style.primary,
                                            topLeft = Offset.Zero,
                                            size = Size(size.width * frac, size.height),
                                            cornerRadius = CornerRadius(size.height / 2f, size.height / 2f)
                                        )
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .size(4.dp)
                                        .clip(CircleShape)
                                        .background(style.primary)
                                )
                            }
                        }
                    }

                    if (weakestAxis != null) {
                        Surface(
                            shape = RoundedCornerShape(style.controlCorner),
                            color = style.emberSoft,
                            border = BorderStroke(1.dp, style.ember.copy(alpha = 0.22f)),
                            tonalElevation = 0.dp
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "Blind-spot focus: ${weakestAxis.icon} ${weakestAxis.label} (${weakestAxis.score}/100) offers the highest leverage for symmetry.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = style.emberText
                                )
                                CairnSecondaryButton(
                                    onClick = {
                                        viewModel.selectGrowthHub(GrowthHub.DOMAINS)
                                        onNavigate(SanctuaryRoute.GROWTH)
                                    },
                                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp)
                                ) {
                                    Text(
                                        text = "Rebalance Focus",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Medium,
                                        color = style.text
                                    )
                                }
                            }
                        }
                    }
                }
            }

            "matrix" -> item {
                SanctuarySectionCard(title = "28-DAY CONSISTENCY MATRIX & ADHERENCE") {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MetricMiniPill("Adherence", "${heatmap.adherencePercent}%", Modifier.weight(1f))
                        MetricMiniPill("Streak", "${heatmap.currentStreak}d", Modifier.weight(1f))
                        MetricMiniPill("Best", "${heatmap.bestStreak}d", Modifier.weight(1f))
                        MetricMiniPill("Active", "${heatmap.activeDaysCount}/28", Modifier.weight(1f))
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        heatmap.days.chunked(7).forEach { week ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                week.forEach { day ->
                                    val cellColor = style.heatColor(day.intensity)
                                    val cellTextColor = if (day.intensity >= 3) style.onEmber else style.text2
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(36.dp)
                                            .clip(RoundedCornerShape(style.smallCorner))
                                            .background(cellColor)
                                            .border(1.dp, style.line, RoundedCornerShape(style.smallCorner))
                                            .semantics(mergeDescendants = true) {
                                                contentDescription = "${day.date}, consistency intensity ${day.intensity} of 3"
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = day.date.takeLast(2),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontFamily = CairnMonoFamily,
                                            fontWeight = FontWeight.SemiBold,
                                            color = cellTextColor
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            "deep" -> {
                item {
                    SanctuarySectionCard(title = "7-DAY MOMENTUM & MOOD SNAPSHOT") {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            MetricMiniPill("Weekly XP", "+${weeklyInsights.totalXp}", Modifier.weight(1f))
                            MetricMiniPill("Completions", "${weeklyInsights.totalCompletions}", Modifier.weight(1f))
                            MetricMiniPill("Mood", "${weeklyInsights.dominantMoodEmoji} ${weeklyInsights.averageMood}", Modifier.weight(1f))
                        }
                        if (weeklyInsights.topSkills.isNotEmpty()) {
                            Text(
                                text = "TOP HYBRID-SCORE HABITS & SKILLS",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = style.text2
                            )
                            weeklyInsights.topSkills.forEach { sk ->
                                CairnSunkenBox(contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "${sk.emoji} ${sk.name} (${sk.activeDays}d)",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.Medium,
                                            color = style.text,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            text = "${sk.momentumTag} · +${sk.xpEarned} XP",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontFamily = CairnMonoFamily,
                                            color = style.emberText
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                item {
                    SanctuarySectionCard(title = "HABIT-TO-MOOD CORRELATIONS") {
                        if (analytics.correlations.isEmpty()) {
                            Text(
                                text = "Log habits and daily mood check-ins to uncover mood lift correlations.",
                                style = MaterialTheme.typography.bodySmall,
                                color = style.text2
                            )
                        }
                        analytics.correlations.take(8).forEach { cor ->
                            val sign = if (cor.deltaPercent >= 0) "+" else ""
                            CairnSunkenBox(contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${cor.habitEmoji} ${cor.habitName}",
                                            fontWeight = FontWeight.SemiBold,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = style.text
                                        )
                                        Text(
                                            text = "Avg mood done ${cor.avgMoodDone} vs missed ${cor.avgMoodNotDone} (${cor.totalDoneDays}d)",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = style.text2
                                        )
                                    }
                                    Text(
                                        text = "$sign${cor.deltaPercent}%",
                                        fontFamily = CairnMonoFamily,
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (cor.deltaPercent >= 0) style.ok else style.danger
                                    )
                                }
                            }
                        }
                    }
                }
            }

            "execution" -> {
                item {
                    SanctuarySectionCard(title = "PLANNED VS ACTUAL EXECUTION (${horizonDays}d)") {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            MetricMiniPill("Focus Goal", "${gauges.focusGoalPercent}%", Modifier.weight(1f))
                            MetricMiniPill("Consistency", "${gauges.habitConsistencyPercent}%", Modifier.weight(1f))
                            MetricMiniPill("Deep Work", "${gauges.deepWorkPercent}%", Modifier.weight(1f))
                            MetricMiniPill("Exec Rate", "${execution.completionRatePercent}%", Modifier.weight(1f))
                        }

                        Text(
                            text = "Total Planned: ${execution.totalPlannedMinutes}m · Actual Completed: ${execution.totalActualMinutes}m",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = CairnMonoFamily,
                            color = style.text2
                        )

                        val maxMins = max(60, execution.dailySeries.maxOfOrNull { max(it.plannedMinutes, it.actualMinutes) } ?: 60)
                        val plannedColor = style.lineStrong
                        val actualColor = style.ember
                        if (execution.totalPlannedMinutes == 0 && execution.totalActualMinutes == 0) {
                            CairnSunkenBox {
                                Text(
                                    text = "No time blocks logged in this window yet. Plan blocks in Time Blocking to compare planned vs actual execution.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = style.text2
                                )
                                CairnSecondaryButton(onClick = { onNavigate(SanctuaryRoute.TIME_BLOCK) }) {
                                    Text("Open Time Blocking")
                                }
                            }
                        } else {
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Box(modifier = Modifier.size(10.dp).background(plannedColor, RoundedCornerShape(2.dp)))
                                    Text("Planned", style = MaterialTheme.typography.labelSmall, color = style.text2)
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Box(modifier = Modifier.size(10.dp).background(actualColor, RoundedCornerShape(2.dp)))
                                    Text("Actual Completed", style = MaterialTheme.typography.labelSmall, color = style.text2)
                                }
                            }
                            Canvas(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(110.dp)
                                    .semantics {
                                        contentDescription = "Planned versus actual execution bar chart over $horizonDays days: ${execution.totalPlannedMinutes} minutes planned, ${execution.totalActualMinutes} minutes actual, ${execution.completionRatePercent}% completion."
                                    }
                            ) {
                                val cols = execution.dailySeries.size.coerceAtLeast(1)
                                val colW = size.width / cols
                                execution.dailySeries.forEachIndexed { idx, pt ->
                                    val x = idx * colW + colW * 0.15f
                                    val w = colW * 0.32f
                                    val pH = (pt.plannedMinutes.toFloat() / maxMins) * size.height * 0.9f
                                    val aH = (pt.actualMinutes.toFloat() / maxMins) * size.height * 0.9f
                                    drawRoundRect(
                                        color = plannedColor,
                                        topLeft = Offset(x, size.height - pH),
                                        size = Size(w, pH),
                                        cornerRadius = CornerRadius(4f, 4f)
                                    )
                                    drawRoundRect(
                                        color = actualColor,
                                        topLeft = Offset(x + w + 2f, size.height - aH),
                                        size = Size(w, aH),
                                        cornerRadius = CornerRadius(4f, 4f)
                                    )
                                }
                            }
                        }
                    }
                }
                item {
                    SanctuarySectionCard(title = "CATEGORY & FOCUS ALLOCATION") {
                        val totalHours = String.format(java.util.Locale.US, "%.1fh", execution.totalActualMinutes / 60f)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            val trackColor = style.surfaceSunken
                            val activeColor = style.ember
                            Canvas(modifier = Modifier.size(164.dp)) {
                                val strokeWidth = 14.dp.toPx()
                                val radius = (size.minDimension - strokeWidth) / 2f
                                drawCircle(
                                    color = trackColor,
                                    radius = radius,
                                    style = Stroke(width = strokeWidth)
                                )
                                val sweep = (execution.completionRatePercent.toFloat() / 100f).coerceIn(0f, 1f) * 360f
                                if (sweep > 0f) {
                                    drawArc(
                                        color = activeColor,
                                        startAngle = -90f,
                                        sweepAngle = sweep,
                                        useCenter = false,
                                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                                    )
                                }
                            }
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = "TOTAL FOCUS",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = style.text2,
                                    fontSize = 10.sp,
                                    letterSpacing = 0.5.sp
                                )
                                Text(
                                    text = totalHours,
                                    style = MaterialTheme.typography.headlineLarge,
                                    fontFamily = CairnMonoFamily,
                                    fontWeight = FontWeight.Bold,
                                    color = style.text
                                )
                                Text(
                                    text = "Logged",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = style.text2
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "CATEGORY ALLOCATION",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = style.text2
                            )
                            Text(
                                text = "$totalHours total",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = CairnMonoFamily,
                                fontWeight = FontWeight.SemiBold,
                                color = style.emberText
                            )
                        }
                    }
                }
                item {
                    SanctuarySectionCard(title = "FRICTION PATTERN DIAGNOSTICS") {
                        Text(
                            text = "Total: ${friction.totalLogs} (${friction.snoozeCount} snoozes · ${friction.missCount} misses · ${friction.pauseCount} pauses) · Peak: ${friction.peakWindowLabel}",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = CairnMonoFamily,
                            color = style.text2
                        )
                        friction.breakdown.take(5).forEach { st ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("${st.emoji} ${st.label}", style = MaterialTheme.typography.bodySmall, color = style.text)
                                Text(
                                    text = "${st.count} (${st.percentage}%)",
                                    fontFamily = CairnMonoFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = style.text
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(style.controlCorner),
                            color = style.emberSoft,
                            border = BorderStroke(1.dp, style.ember.copy(alpha = 0.25f))
                        ) {
                            Text(
                                text = friction.recommendation,
                                style = MaterialTheme.typography.bodySmall,
                                color = style.emberText,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp)
                            )
                        }
                    }
                }
            }
        }

        // 3. Practice Progression + Horizon Filter + Quick Navigation
        item {
            SanctuarySectionCard(title = "PRACTICE PROGRESSION") {
                val xpFrac = (progression.currentXp / progression.neededXp.toFloat()).coerceIn(0f, 1f)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = progression.rankTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = style.text
                        )
                        Text(
                            text = "Lv.${progression.level} · ${appState.dailyThreeStreak.cur}d streak · ${appState.coins} coins",
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = CairnMonoFamily,
                            color = style.text2
                        )
                    }
                    CairnTagBadge(
                        text = "${progression.currentXp}/${progression.neededXp} XP",
                        isEmber = true
                    )
                }
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                ) {
                    drawRoundRect(
                        color = style.surfaceSunken,
                        topLeft = Offset.Zero,
                        size = Size(size.width, size.height),
                        cornerRadius = CornerRadius(size.height / 2f, size.height / 2f)
                    )
                    if (xpFrac > 0f) {
                        drawRoundRect(
                            color = style.ember,
                            topLeft = Offset.Zero,
                            size = Size(size.width * xpFrac, size.height),
                            cornerRadius = CornerRadius(size.height / 2f, size.height / 2f)
                        )
                    }
                }
            }
        }

        item {
            CairnCard {
                Text(
                    text = "Horizon & Quick Navigation",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = style.text,
                    modifier = Modifier.semantics { heading() }
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(7 to "7d", 14 to "14d", 30 to "30d", 90 to "90d", 365 to "All").forEach { (d, label) ->
                        CairnSelectChip(
                            label = label,
                            selected = horizonDays == d,
                            onClick = { horizonDays = d },
                            isEmberHighlight = true
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    CairnSecondaryButton(
                        onClick = { onNavigate(SanctuaryRoute.REFLECT) },
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp)
                    ) {
                        Icon(CairnIcons.BookOpen, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Reflect", fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    CairnSecondaryButton(
                        onClick = { onNavigate(SanctuaryRoute.URGE) },
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp)
                    ) {
                        Icon(CairnIcons.Waves, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Urges", fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    CairnSecondaryButton(
                        onClick = { onNavigate(SanctuaryRoute.REMINDERS) },
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp)
                    ) {
                        Icon(CairnIcons.Bell, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Alarms", fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}
