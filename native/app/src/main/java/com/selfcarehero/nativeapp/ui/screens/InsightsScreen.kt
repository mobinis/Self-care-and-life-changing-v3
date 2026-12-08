package com.selfcarehero.nativeapp.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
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
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun InsightsScreen(
    viewModel: SanctuaryViewModel,
    onNavigate: (SanctuaryRoute) -> Unit,
    modifier: Modifier = Modifier
) {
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
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Header + Horizon Filter + Quick Screen Jumps
        item {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Insights & Resilience Analytics",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.semantics { heading() }
                    )
                    Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(7 to "7d", 14 to "14d", 30 to "30d", 90 to "90d", 365 to "All").forEach { (d, label) ->
                            val active = horizonDays == d
                            FilterChip(
                                selected = active,
                                onClick = { horizonDays = d },
                                label = { Text(label, fontSize = 11.sp, maxLines = 1) },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .semantics {
                                        role = Role.Tab
                                        selected = active
                                    }
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { onNavigate(SanctuaryRoute.REFLECT) },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp)
                        ) {
                            Text("Reflect", fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        OutlinedButton(
                            onClick = { onNavigate(SanctuaryRoute.URGE) },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp)
                        ) {
                            Text("Urges", fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        OutlinedButton(
                            onClick = { onNavigate(SanctuaryRoute.REMINDERS) },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp)
                        ) {
                            Text("Alarms", fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }

        // 1b. Practice Progression Card (moved out of calm top header)
        item {
            SanctuarySectionCard(title = "PRACTICE PROGRESSION") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = progression.rankTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Lv.${progression.level} • ${appState.dailyThreeStreak.cur}d streak • ${appState.coins} coins",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer
                    ) {
                        Text(
                            text = "${progression.currentXp}/${progression.neededXp} XP",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
                LinearProgressIndicator(
                    progress = { (progression.currentXp / progression.neededXp.toFloat()).coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp)),
                    color = MaterialTheme.colorScheme.secondary,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )
            }
        }

        // 2. Sub-tabs
        item {
            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(
                    "radar" to "Radar Balance",
                    "matrix" to "28-Day Matrix",
                    "deep" to "Mood & Skills",
                    "execution" to "Planned vs Actual"
                ).forEach { (id, label) ->
                    val active = subTab == id
                    FilterChip(
                        selected = active,
                        onClick = { subTab = id },
                        label = { Text(label, fontSize = 11.sp, maxLines = 1) },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .semantics {
                                role = Role.Tab
                                selected = active
                            }
                    )
                }
            }
        }

        // 3. Body by Sub-tab
        when (subTab) {
            "radar" -> item {
                val primaryColor = MaterialTheme.colorScheme.primary
                val guideColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                val weakestAxis = radar.dimensions.minByOrNull { it.score }
                val ringPath = remember { Path() }
                val dataPath = remember { Path() }
                val radarSummary = remember(radar) {
                    "5-axis pillar balance radar. Dominant: ${radar.dominantAxis}. Symmetry ${radar.overallSymmetryScore}%. " +
                        radar.dimensions.joinToString(", ") { "${it.label} ${it.score} out of 100" }
                }

                SanctuarySectionCard(title = "5-AXIS PILLAR BALANCE RADAR") {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Dominant: ${radar.dominantAxis}", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall)
                        Text("Symmetry ${radar.overallSymmetryScore}%", fontWeight = FontWeight.Bold, color = primaryColor)
                    }

                    Box(modifier = Modifier.fillMaxWidth().height(230.dp), contentAlignment = Alignment.Center) {
                        Canvas(
                            modifier = Modifier
                                .size(210.dp)
                                .semantics { contentDescription = radarSummary }
                        ) {
                            val center = Offset(size.width / 2f, size.height / 2f)
                            val radius = min(size.width, size.height) * 0.42f
                            val count = radar.dimensions.size.coerceAtLeast(3)

                            // Concentric pentagon rings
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

                            // Axis spokes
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

                            // Data polygon (zero-baseline floor 0.03f so unlogged axes stay near origin)
                            dataPath.reset()
                            radar.dimensions.forEachIndexed { idx, dim ->
                                val frac = (dim.score / 100f).coerceIn(0.03f, 1f)
                                val angle = (idx * 2.0 * PI / count) - PI / 2.0
                                val pt = Offset(
                                    center.x + (radius * frac * cos(angle)).toFloat(),
                                    center.y + (radius * frac * sin(angle)).toFloat()
                                )
                                if (idx == 0) dataPath.moveTo(pt.x, pt.y) else dataPath.lineTo(pt.x, pt.y)
                                drawCircle(color = primaryColor, radius = 5f, center = pt)
                            }
                            dataPath.close()
                            drawPath(dataPath, color = primaryColor.copy(alpha = 0.28f), style = Fill)
                            drawPath(dataPath, color = primaryColor, style = Stroke(width = 3f))
                        }
                    }

                    radar.dimensions.forEach { dim ->
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("${dim.icon} ${dim.label}", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                Text("${dim.score}/100 • ${dim.details}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            LinearProgressIndicator(progress = { (dim.score / 100f).coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth().height(6.dp))
                        }
                    }

                    if (weakestAxis != null) {
                        Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.secondaryContainer) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    "Blind-spot focus: ${weakestAxis.icon} ${weakestAxis.label} (${weakestAxis.score}/100) offers the highest leverage for symmetry.",
                                    style = MaterialTheme.typography.labelSmall
                                )
                                OutlinedButton(
                                    onClick = {
                                        viewModel.selectGrowthHub(GrowthHub.DOMAINS)
                                        onNavigate(SanctuaryRoute.GROWTH)
                                    },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text("Rebalance Focus", fontSize = 11.sp)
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
                                    val cellColor = when (day.intensity) {
                                        3 -> MaterialTheme.colorScheme.primary
                                        2 -> MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
                                        1 -> MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                                        else -> MaterialTheme.colorScheme.surfaceVariant
                                    }
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(34.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(cellColor)
                                            .semantics(mergeDescendants = true) {
                                                contentDescription = "${day.date}, consistency intensity ${day.intensity} of 3"
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            day.date.takeLast(2),
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (day.intensity >= 2) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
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
                            Text("TOP HYBRID-SCORE HABITS & SKILLS", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                            weeklyInsights.topSkills.forEach { sk ->
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("${sk.emoji} ${sk.name} (${sk.activeDays}d)", style = MaterialTheme.typography.bodySmall)
                                    Text("${sk.momentumTag} • +${sk.xpEarned} XP", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }
                }
                item {
                    SanctuarySectionCard(title = "HABIT-TO-MOOD CORRELATIONS") {
                        if (analytics.correlations.isEmpty()) {
                            Text("Log habits and daily mood check-ins to uncover mood lift correlations.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        analytics.correlations.take(8).forEach { cor ->
                            val sign = if (cor.deltaPercent >= 0) "+" else ""
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${cor.habitEmoji} ${cor.habitName}", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall)
                                    Text("Avg mood done ${cor.avgMoodDone} vs missed ${cor.avgMoodNotDone} (${cor.totalDoneDays}d)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text(
                                    "$sign${cor.deltaPercent}%",
                                    fontWeight = FontWeight.Bold,
                                    color = if (cor.deltaPercent >= 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                                )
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
                            "Total Planned: ${execution.totalPlannedMinutes}m • Actual Completed: ${execution.totalActualMinutes}m",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        val maxMins = max(60, execution.dailySeries.maxOfOrNull { max(it.plannedMinutes, it.actualMinutes) } ?: 60)
                        val primaryColor = MaterialTheme.colorScheme.primary
                        val outlineColor = MaterialTheme.colorScheme.outline
                        if (execution.totalPlannedMinutes == 0 && execution.totalActualMinutes == 0) {
                            Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                                Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        "No time blocks logged in this window yet. Plan blocks in Time Blocking to compare planned vs actual execution.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    OutlinedButton(
                                        onClick = { onNavigate(SanctuaryRoute.TIME_BLOCK) },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Text("Open Time Blocking")
                                    }
                                }
                            }
                        } else {
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Box(modifier = Modifier.size(10.dp).background(outlineColor, RoundedCornerShape(2.dp)))
                                    Text("Planned", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Box(modifier = Modifier.size(10.dp).background(primaryColor, RoundedCornerShape(2.dp)))
                                    Text("Actual Completed", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
                                    drawRect(
                                        color = outlineColor,
                                        topLeft = Offset(x, size.height - pH),
                                        size = androidx.compose.ui.geometry.Size(w, pH)
                                    )
                                    drawRect(
                                        color = primaryColor,
                                        topLeft = Offset(x + w + 2f, size.height - aH),
                                        size = androidx.compose.ui.geometry.Size(w, aH)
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
                                .padding(vertical = 16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            val trackColor = MaterialTheme.colorScheme.surfaceVariant
                            val activeColor = MaterialTheme.colorScheme.secondary
                            Canvas(modifier = Modifier.size(170.dp)) {
                                val strokeWidth = 18.dp.toPx()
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
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontSize = 10.sp,
                                    letterSpacing = 0.5.sp
                                )
                                Text(
                                    text = totalHours,
                                    style = MaterialTheme.typography.headlineLarge,
                                    fontFamily = androidx.compose.ui.text.font.FontFamily.SansSerif,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Logged",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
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
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "$totalHours total",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                }
                item {
                    SanctuarySectionCard(title = "FRICTION PATTERN DIAGNOSTICS") {
                        Text(
                            "Total: ${friction.totalLogs} (${friction.snoozeCount} snoozes • ${friction.missCount} misses • ${friction.pauseCount} pauses) • Peak: ${friction.peakWindowLabel}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        friction.breakdown.take(5).forEach { st ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("${st.emoji} ${st.label}", style = MaterialTheme.typography.bodySmall)
                                Text("${st.count} (${st.percentage}%)", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                        Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.secondaryContainer) {
                            Text(friction.recommendation, style = MaterialTheme.typography.labelSmall, modifier = Modifier.fillMaxWidth().padding(10.dp))
                        }
                    }
                }
            }
        }
    }
}
