package com.selfcarehero.nativeapp.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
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
import com.selfcarehero.nativeapp.domain.BuiltInSoundPreset
import com.selfcarehero.nativeapp.domain.DateTimeUtils
import com.selfcarehero.nativeapp.domain.LifeSystemEngine
import com.selfcarehero.nativeapp.domain.XpAndStreakEngine
import com.selfcarehero.nativeapp.ui.GrowthHub
import com.selfcarehero.nativeapp.ui.SanctuaryRoute
import com.selfcarehero.nativeapp.ui.SanctuaryViewModel
import com.selfcarehero.nativeapp.ui.components.CairnCard
import com.selfcarehero.nativeapp.ui.components.CairnIcons
import com.selfcarehero.nativeapp.ui.components.CairnPrimaryButton
import com.selfcarehero.nativeapp.ui.components.CairnSecondaryButton
import com.selfcarehero.nativeapp.ui.components.CairnSelectChip
import com.selfcarehero.nativeapp.ui.components.CairnSunkenBox
import com.selfcarehero.nativeapp.ui.components.CairnSwitch
import com.selfcarehero.nativeapp.ui.components.CairnTagBadge
import com.selfcarehero.nativeapp.ui.components.DataSafeguardsPanel
import com.selfcarehero.nativeapp.ui.components.ThemePersonalizationPanel
import com.selfcarehero.nativeapp.ui.theme.CairnMonoFamily
import com.selfcarehero.nativeapp.ui.theme.CairnSectionKicker
import com.selfcarehero.nativeapp.ui.theme.LocalSanctuaryStyle
import com.selfcarehero.nativeapp.ui.theme.parseHexColorOrNull
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

private data class InsightsTabDef(
    val id: String,
    val label: String,
    val icon: ImageVector
)

private data class PolarAxisDisplay(
    val key: String,
    val label: String,
    val score: Int,
    val breakdown: String,
    val dotColor: Color
)

@Composable
fun InsightsScreen(
    viewModel: SanctuaryViewModel,
    onNavigate: (SanctuaryRoute) -> Unit,
    modifier: Modifier = Modifier
) {
    val style = LocalSanctuaryStyle.current
    val appState by viewModel.appState.collectAsState()
    val alarmsInRoom by viewModel.alarms.collectAsState()
    val progression = remember(appState.ev) { XpAndStreakEngine.computeProgression(appState.ev) }

    var subTab by rememberSaveable { mutableStateOf("radar") } // radar | matrix | analytics | alarms | themes | backups
    var horizonDays by rememberSaveable { mutableIntStateOf(30) }
    var matrixDaysCount by rememberSaveable { mutableIntStateOf(28) }
    var chartPresentation by rememberSaveable { mutableStateOf("minimalist") } // minimalist | density
    var selectedMatrixDate by rememberSaveable { mutableStateOf<String?>(null) }

    val today = remember { DateTimeUtils.todayStr() }
    val activeSystems = remember(appState.systems) {
        appState.systems.orEmpty().filter { it.status != "archived" }
    }
    val systemsAliveToday = remember(activeSystems, appState, today) {
        LifeSystemEngine.computeDailySystemsCheckIn(
            systems = activeSystems,
            state = appState,
            todayStr = today
        ).keptAliveToday
    }

    val radar5 = remember(appState, horizonDays) {
        AnalyticsAndReviewEngine.computeMultiAxisPillarRadar(appState, days = horizonDays)
    }
    val weeklyInsights = remember(appState) { AnalyticsAndReviewEngine.computeWeeklyInsights(appState) }
    val analytics = remember(appState) { AnalyticsAndReviewEngine.computeAnalytics(appState) }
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

    // 7-day Polar Balance (Learn / Build / Body / Mind) matching Web Preview PillarBalanceRadarChart
    val polar7Report = remember(appState) {
        val start7 = DateTimeUtils.daysAgoStr(7)
        val nodeById = appState.nodes.associateBy { it.id }
        val learnCount = appState.ev.count { it.d >= start7 && (nodeById[it.n]?.p == "learn" || nodeById[it.n]?.id == "learn") } +
            (appState.recallAttempts.orEmpty().count { it.timestamp >= 0L })
        val learnScore = (learnCount * 14 + appState.readingSessions.count { it.date >= start7 } * 16).coerceIn(0, 100)

        val buildCount = appState.ev.count { it.d >= start7 && (nodeById[it.n]?.p == "build" || nodeById[it.n]?.id == "build") }
        val completedBlocks7 = appState.timeBlocks.orEmpty().count { it.date >= start7 && (it.completed || it.outcome == "completed") }
        val buildScore = (buildCount * 14 + completedBlocks7 * 15).coerceIn(0, 100)

        val bodyEvents7 = appState.ev.count { it.d >= start7 && (nodeById[it.n]?.p == "body" || nodeById[it.n]?.id == "body") }
        val workouts7 = appState.workoutSessions.count { it.date >= start7 }
        val bodyScore = (bodyEvents7 * 14 + workouts7 * 22).coerceIn(0, 100)

        val mindEvents7 = appState.ev.count { it.d >= start7 && (nodeById[it.n]?.p == "mind" || nodeById[it.n]?.id == "mind") }
        val urges7 = appState.urges.count { it.d >= start7 && it.outcomeStatus == "SURFED" }
        val jr7 = appState.jr.count { it.d >= start7 }
        val mindScore = (mindEvents7 * 12 + urges7 * 16 + jr7 * 12).coerceIn(0, 100)

        val scores = listOf(learnScore, buildScore, bodyScore, mindScore)
        val mean = scores.average()
        val stdDev = sqrt(scores.map { (it - mean).pow(2.0) }.average())
        val cv = if (mean > 0.0) stdDev / mean else 1.0
        val eq = if (mean == 0.0) 0 else (100.0 * (1.0 - min(1.0, cv * 0.8))).roundToInt().coerceIn(0, 100)

        listOf(
            PolarAxisDisplay("learn", "Learn", learnScore, "$learnCount study acts", style.catLearn),
            PolarAxisDisplay("build", "Build", buildScore, "$completedBlocks7 blocks shipped", style.ember),
            PolarAxisDisplay("body", "Body", bodyScore, "$workouts7 sessions · $bodyEvents7 habits", style.ok),
            PolarAxisDisplay("mind", "Mind", mindScore, "$jr7 reflections · $urges7 surfed", style.primary)
        ) to eq
    }

    val tabs = remember {
        listOf(
            InsightsTabDef("radar", "Radar Balance", CairnIcons.Compass),
            InsightsTabDef("matrix", "28-Day Matrix", CairnIcons.Calendar),
            InsightsTabDef("analytics", "Deep Analytics", CairnIcons.BarChart3),
            InsightsTabDef("alarms", "Multi-Day Alarms", CairnIcons.Bell),
            InsightsTabDef("themes", "Themes & UI", CairnIcons.Palette),
            InsightsTabDef("backups", "Backups", CairnIcons.Database)
        )
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(style.bg),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(style.listSpacing)
    ) {
        // 1. Progression Banner (matching Preview StatsScreen.tsx top card)
        item(key = "insights_progression") {
            val xpFrac = (progression.currentXp / progression.neededXp.toFloat()).coerceIn(0f, 1f)
            CairnCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Progression",
                            style = MaterialTheme.typography.labelSmall,
                            color = style.text2
                        )
                        Text(
                            text = progression.rankTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Medium,
                            color = style.text,
                            modifier = Modifier.semantics { heading() }
                        )
                    }
                    Text(
                        text = "Level ${progression.level} · ${appState.dailyThreeStreak.cur}d rhythm · ${appState.coins} coins",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily),
                        color = style.text2
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Canvas(
                        modifier = Modifier
                            .weight(1f)
                            .height(6.dp)
                    ) {
                        drawRoundRect(
                            color = style.surfaceSunken,
                            topLeft = Offset.Zero,
                            size = Size(size.width, size.height),
                            cornerRadius = CornerRadius(size.height / 2f, size.height / 2f)
                        )
                        if (xpFrac > 0f) {
                            drawRoundRect(
                                color = style.primary,
                                topLeft = Offset.Zero,
                                size = Size(size.width * xpFrac, size.height),
                                cornerRadius = CornerRadius(size.height / 2f, size.height / 2f)
                            )
                        }
                    }
                    Text(
                        text = "${progression.currentXp}/${progression.neededXp} XP",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily),
                        fontWeight = FontWeight.Medium,
                        color = style.text2
                    )
                }
            }
        }

        // 2. Preview 2x3 6-Tab Navigation Grid
        item(key = "insights_subtabs") {
            CairnSunkenBox(contentPadding = PaddingValues(6.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    tabs.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            pair.forEach { tab ->
                                val active = subTab == tab.id
                                Surface(
                                    shape = RoundedCornerShape(style.controlCorner),
                                    color = if (active) style.primary else Color.Transparent,
                                    tonalElevation = 0.dp,
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(style.controlCorner))
                                        .clickable { subTab = tab.id }
                                        .semantics {
                                            role = Role.Tab
                                            selected = active
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            tab.icon,
                                            contentDescription = null,
                                            tint = if (active) style.onPrimary else style.text2,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = tab.label,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                                            color = if (active) style.onPrimary else style.text2,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        when (subTab) {
            // TAB 1: RADAR BALANCE (4-Axis Polar + Weekly Systems Summary)
            "radar" -> {
                item(key = "insights_radar_balance") {
                    val (axes, eqIndex) = polar7Report
                    val weakest = axes.minByOrNull { it.score }
                    val guideColor = style.line
                    val polyColor = style.ember
                    val diamondPath = remember { Path() }
                    val dataPath = remember { Path() }
                    val radarSummary = remember(axes, eqIndex) {
                        "7-day pillar balance radar. Equilibrium $eqIndex%. " +
                            axes.joinToString(", ") { "${it.label} ${it.score}%" }
                    }

                    SanctuarySectionCard(title = "PILLAR BALANCE RADAR · 7D EQUILIBRIUM $eqIndex%") {
                        Text(
                            text = "Rolling 7-day behavioral evidence across Learn, Build, Body, and Mind (zero synthetic floor)",
                            style = MaterialTheme.typography.bodySmall,
                            color = style.text2
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(220.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(
                                modifier = Modifier
                                    .size(200.dp)
                                    .semantics { contentDescription = radarSummary }
                            ) {
                                val c = Offset(size.width / 2f, size.height / 2f)
                                val r = min(size.width, size.height) * 0.43f

                                listOf(0.25f, 0.5f, 0.75f, 1.0f).forEach { sc ->
                                    diamondPath.reset()
                                    diamondPath.moveTo(c.x, c.y - r * sc)
                                    diamondPath.lineTo(c.x + r * sc, c.y)
                                    diamondPath.lineTo(c.x, c.y + r * sc)
                                    diamondPath.lineTo(c.x - r * sc, c.y)
                                    diamondPath.close()
                                    drawPath(diamondPath, color = guideColor, style = Stroke(width = 1.4f))
                                }
                                drawLine(guideColor, Offset(c.x, c.y - r), Offset(c.x, c.y + r), strokeWidth = 1.2f)
                                drawLine(guideColor, Offset(c.x - r, c.y), Offset(c.x + r, c.y), strokeWidth = 1.2f)

                                val pts = listOf(
                                    Offset(c.x, c.y - r * (axes[0].score / 100f).coerceIn(0.03f, 1f)),
                                    Offset(c.x + r * (axes[1].score / 100f).coerceIn(0.03f, 1f), c.y),
                                    Offset(c.x, c.y + r * (axes[2].score / 100f).coerceIn(0.03f, 1f)),
                                    Offset(c.x - r * (axes[3].score / 100f).coerceIn(0.03f, 1f), c.y)
                                )
                                dataPath.reset()
                                pts.forEachIndexed { idx, p ->
                                    if (idx == 0) dataPath.moveTo(p.x, p.y) else dataPath.lineTo(p.x, p.y)
                                }
                                dataPath.close()
                                drawPath(dataPath, color = polyColor.copy(alpha = 0.24f), style = Fill)
                                drawPath(dataPath, color = polyColor, style = Stroke(width = 2.5f))
                                pts.forEachIndexed { idx, p ->
                                    drawCircle(color = axes[idx].dotColor, radius = 5.5f, center = p)
                                }
                            }
                        }

                        axes.forEach { ax ->
                            CairnSunkenBox(contentPadding = PaddingValues(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(ax.dotColor))
                                        Column {
                                            Text(ax.label, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = style.text)
                                            Text(ax.breakdown, style = MaterialTheme.typography.labelSmall, color = style.text2)
                                        }
                                    }
                                    Text(
                                        "${ax.score}%",
                                        style = MaterialTheme.typography.titleSmall.copy(fontFamily = CairnMonoFamily),
                                        fontWeight = FontWeight.Bold,
                                        color = style.text
                                    )
                                }
                            }
                        }

                        if (weakest != null) {
                            Surface(
                                shape = RoundedCornerShape(style.controlCorner),
                                color = style.emberSoft,
                                border = BorderStroke(1.dp, style.ember.copy(alpha = 0.25f)),
                                tonalElevation = 0.dp,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        "SDT Pillar Guidance: ${weakest.label} (${weakest.score}%) is currently your lowest-coverage pillar. A small 10-minute session restores balance.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = style.emberText
                                    )
                                    CairnPrimaryButton(
                                        onClick = {
                                            viewModel.selectGrowthHub(GrowthHub.DOMAINS)
                                            onNavigate(SanctuaryRoute.GROWTH)
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    ) { Text("Rebalance Focus") }
                                }
                            }
                        }
                    }
                }

                item(key = "insights_weekly_systems_review") {
                    SanctuarySectionCard(title = "WEEKLY SYSTEMS RHYTHM") {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            MetricMiniPill("Active Systems", "${activeSystems.size}", Modifier.weight(1f))
                            MetricMiniPill("Kept Alive Today", "$systemsAliveToday", Modifier.weight(1f))
                            MetricMiniPill("Streak", "${appState.dailyThreeStreak.cur}d", Modifier.weight(1f))
                        }
                        if (activeSystems.isEmpty()) {
                            Text("Create repeatable Life Systems in Systems to track weekly adherence.", style = MaterialTheme.typography.bodySmall, color = style.text2)
                        } else {
                            activeSystems.take(4).forEach { sys ->
                                CairnSunkenBox(contentPadding = PaddingValues(10.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("${sys.icon.ifBlank { "🪨" }} ${sys.name}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = style.text)
                                        Text(sys.status.uppercase(), style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily), color = style.emberText)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // TAB 2: 28-DAY MATRIX (Matching Screenshot_20261209-061244_Chrome.png)
            "matrix" -> {
                item(key = "insights_matrix_header") {
                    val matrixDates = remember(matrixDaysCount) {
                        (matrixDaysCount - 1 downTo 0).map { DateTimeUtils.daysAgoStr(it) }
                    }
                    val dailyRows = remember(matrixDates, appState) {
                        val blocks = appState.timeBlocks.orEmpty()
                        val connected = appState.connectedTimeBlocks.orEmpty()
                        matrixDates.map { d ->
                            val focusMins = if (connected.isNotEmpty()) {
                                connected.filter { it.date == d && it.outcome == "completed" }
                                    .sumOf { it.actualDurationMinutes ?: it.estimatedDurationMinutes }
                            } else {
                                blocks.filter { it.date == d && (it.completed || it.outcome == "completed") }
                                    .sumOf { if (it.actualDurationMinutes > 0) it.actualDurationMinutes else it.estimatedDurationMinutes }
                            }
                            val reps = appState.workoutSessions.filter { it.date == d }.sumOf { it.totalVolumeReps }
                            val habits = appState.ev.count { it.d == d && !it.n.startsWith("act_") }
                            val virtues = appState.virtueRecords.orEmpty().firstOrNull { it.date == d }
                                ?.virtues?.values?.count { it } ?: 0
                            listOf(focusMins / 60f, reps.toFloat(), habits.toFloat(), virtues.toFloat()) to d
                        }
                    }
                    val totalFocusHrs = (dailyRows.sumOf { it.first[0].toDouble() } * 10.0).roundToInt() / 10.0
                    val totalReps = dailyRows.sumOf { it.first[1].toInt() }
                    val totalHabits = dailyRows.sumOf { it.first[2].toInt() }
                    val totalVirtues = dailyRows.sumOf { it.first[3].toInt() }

                    Column(verticalArrangement = Arrangement.spacedBy(style.listSpacing)) {
                        CairnCard {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Multi-Heat Map Contribution Matrix", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = style.text)
                                    Text("Density grid tracking daily focus, calisthenics, habits, and virtues", style = MaterialTheme.typography.labelSmall, color = style.text2)
                                }
                                CairnTagBadge(text = "${matrixDaysCount}D")
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf(7, 14, 28, 90).forEach { days ->
                                    CairnSelectChip(
                                        label = "${days}D",
                                        selected = matrixDaysCount == days,
                                        onClick = { matrixDaysCount = days },
                                        isEmberHighlight = true
                                    )
                                }
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                MetricMiniPill("Focus Time", "${totalFocusHrs}h", Modifier.weight(1f))
                                MetricMiniPill("Reps", "$totalReps", Modifier.weight(1f))
                                MetricMiniPill("Habits", "$totalHabits", Modifier.weight(1f))
                                MetricMiniPill("Virtues", "$totalVirtues", Modifier.weight(1f))
                            }
                        }

                        MatrixDomainGridCard(
                            title = "Focus Hours (Time-Blocking)",
                            maxLabel = "6h+",
                            values = dailyRows.map { (vals, d) ->
                                val h = (vals[0] * 10f).roundToInt() / 10f
                                val step = when {
                                    h <= 0f -> 0
                                    h < 1.5f -> 1
                                    h < 3f -> 2
                                    h < 5f -> 3
                                    else -> 4
                                }
                                Triple(d, if (h > 0f) "${h}h" else "", step)
                            },
                            onSelectDate = { selectedMatrixDate = it }
                        )

                        MatrixDomainGridCard(
                            title = "Calisthenics Volume (Reps)",
                            maxLabel = "120r+",
                            values = dailyRows.map { (vals, d) ->
                                val r = vals[1].toInt()
                                val step = when {
                                    r <= 0 -> 0
                                    r < 30 -> 1
                                    r < 70 -> 2
                                    r < 120 -> 3
                                    else -> 4
                                }
                                Triple(d, if (r > 0) "$r" else "", step)
                            },
                            onSelectDate = { selectedMatrixDate = it }
                        )

                        MatrixDomainGridCard(
                            title = "Daily Habit Marks",
                            maxLabel = "10+",
                            values = dailyRows.map { (vals, d) ->
                                val hb = vals[2].toInt()
                                val step = when {
                                    hb <= 0 -> 0
                                    hb < 3 -> 1
                                    hb < 6 -> 2
                                    hb < 9 -> 3
                                    else -> 4
                                }
                                Triple(d, if (hb > 0) "$hb" else "", step)
                            },
                            onSelectDate = { selectedMatrixDate = it }
                        )

                        MatrixDomainGridCard(
                            title = "Franklin Virtues Upheld",
                            maxLabel = "13",
                            values = dailyRows.map { (vals, d) ->
                                val vr = vals[3].toInt()
                                val step = when {
                                    vr <= 0 -> 0
                                    vr < 4 -> 1
                                    vr < 8 -> 2
                                    vr < 11 -> 3
                                    else -> 4
                                }
                                Triple(d, if (vr > 0) "$vr" else "", step)
                            },
                            onSelectDate = { selectedMatrixDate = it }
                        )

                        if (selectedMatrixDate != null) {
                            val match = dailyRows.firstOrNull { it.second == selectedMatrixDate }
                            if (match != null) {
                                CairnSunkenBox(borderColor = style.ember.copy(alpha = 0.5f)) {
                                    Text("${match.second} Breakdown", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = style.text)
                                    Text(
                                        "${(match.first[0] * 10f).roundToInt() / 10f}h Focus · ${match.first[1].toInt()} Reps · ${match.first[2].toInt()} Habits · ${match.first[3].toInt()}/13 Virtues",
                                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = CairnMonoFamily),
                                        color = style.emberText
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // TAB 3: DEEP ANALYTICS (Visual Analytics & Equilibrium)
            "analytics" -> {
                item(key = "insights_deep_header") {
                    CairnCard {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Visual Analytics & Equilibrium", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = style.text)
                                Text(
                                    "Empirical habit correlations, 5-pillar equilibrium radar & milestone trajectories",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = style.text2
                                )
                            }
                            CairnTagBadge(text = "My Progress")
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(7 to "7D", 14 to "14D", 30 to "30D", 90 to "90D").forEach { (d, lbl) ->
                                CairnSelectChip(
                                    label = lbl,
                                    selected = horizonDays == d,
                                    onClick = { horizonDays = d },
                                    isEmberHighlight = true
                                )
                            }
                        }
                        val activeMins = appState.workoutSessions.sumOf { it.durationMinutes } + appState.readingSessions.sumOf { it.durationMinutes }
                        val onTrackTargets = appState.measurableTargets.count { it.status == "active" }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            MetricMiniPill("Active Focus", "${activeMins}m", Modifier.weight(1f))
                            MetricMiniPill("Pillar Harmony", "${radar5.overallSymmetryScore}%", Modifier.weight(1f))
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            MetricMiniPill("Total Output", "${appState.activityRecords.size}", Modifier.weight(1f))
                            MetricMiniPill("Targets", "$onTrackTargets active", Modifier.weight(1f))
                        }
                    }
                }

                item(key = "insights_deep_suite_switcher") {
                    CairnCard {
                        Text("Analytical Visualization Suite", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = style.text)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("minimalist" to "Minimalist Cards", "density" to "High-Density 7D/30D").forEach { (mode, lbl) ->
                                val active = chartPresentation == mode
                                CairnSelectChip(
                                    label = lbl,
                                    selected = active,
                                    onClick = { chartPresentation = mode },
                                    isEmberHighlight = true,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            RadialGaugePill("Focus Target", gauges.focusGoalPercent, "${gauges.averageDailyFocusMinutes}m avg", style.ember, Modifier.weight(1f))
                            RadialGaugePill("Habit Cadence", gauges.habitConsistencyPercent, "${gauges.totalActiveDays}d active", style.ok, Modifier.weight(1f))
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            RadialGaugePill("Deep Work", gauges.deepWorkPercent, "Focused ratio", style.primary, Modifier.weight(1f))
                            RadialGaugePill("Vitality", gauges.energyBalancePercent, "Pacing", style.catLearn, Modifier.weight(1f))
                        }
                    }
                }

                item(key = "insights_5pillar_radar") {
                    val polyColor = style.primary
                    val guideColor = style.line
                    val ringPath = remember { Path() }
                    val dataPath = remember { Path() }
                    val summary = remember(radar5) {
                        "5-pillar equilibrium radar. Dominant: ${radar5.dominantAxis}. Symmetry ${radar5.overallSymmetryScore}%."
                    }
                    SanctuarySectionCard(title = "FIVE-PILLAR EQUILIBRIUM RADAR") {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Dominant: ${radar5.dominantAxis}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = style.text)
                            Text("${radar5.overallSymmetryScore}% symmetry", style = MaterialTheme.typography.labelMedium.copy(fontFamily = CairnMonoFamily), fontWeight = FontWeight.Bold, color = style.emberText)
                        }
                        Box(modifier = Modifier.fillMaxWidth().height(200.dp), contentAlignment = Alignment.Center) {
                            Canvas(
                                modifier = Modifier
                                    .size(188.dp)
                                    .semantics { contentDescription = summary }
                            ) {
                                val c = Offset(size.width / 2f, size.height / 2f)
                                val r = min(size.width, size.height) * 0.44f
                                val count = radar5.dimensions.size.coerceAtLeast(3)
                                listOf(0.25f, 0.5f, 0.75f, 1f).forEach { sc ->
                                    ringPath.reset()
                                    for (i in 0 until count) {
                                        val ang = (i * 2.0 * PI / count) - PI / 2.0
                                        val pt = Offset(c.x + (r * sc * cos(ang)).toFloat(), c.y + (r * sc * sin(ang)).toFloat())
                                        if (i == 0) ringPath.moveTo(pt.x, pt.y) else ringPath.lineTo(pt.x, pt.y)
                                    }
                                    ringPath.close()
                                    drawPath(ringPath, color = guideColor, style = Stroke(1.4f))
                                }
                                dataPath.reset()
                                radar5.dimensions.forEachIndexed { idx, dim ->
                                    val frac = (dim.score / 100f).coerceIn(0.04f, 1f)
                                    val ang = (idx * 2.0 * PI / count) - PI / 2.0
                                    val pt = Offset(c.x + (r * frac * cos(ang)).toFloat(), c.y + (r * frac * sin(ang)).toFloat())
                                    if (idx == 0) dataPath.moveTo(pt.x, pt.y) else dataPath.lineTo(pt.x, pt.y)
                                    val col = parseHexColorOrNull(dim.color) ?: polyColor
                                    drawCircle(color = col, radius = 4.5f, center = pt)
                                }
                                dataPath.close()
                                drawPath(dataPath, color = polyColor.copy(alpha = 0.2f), style = Fill)
                                drawPath(dataPath, color = polyColor, style = Stroke(2.4f))
                            }
                        }
                        Text("PILLAR EQUILIBRIUM SPECTRUM", style = CairnSectionKicker, color = style.text2)
                        radar5.dimensions.forEach { dim ->
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("${dim.icon} ${dim.label}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium, color = style.text)
                                    Text("${dim.score}/100 · ${dim.details}", style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily), color = style.text2)
                                }
                                val frac = (dim.score / 100f).coerceIn(0f, 1f)
                                Canvas(modifier = Modifier.fillMaxWidth().height(5.dp)) {
                                    drawRoundRect(style.surfaceSunken, Offset.Zero, size, CornerRadius(3f, 3f))
                                    if (frac > 0f) {
                                        drawRoundRect(style.primary, Offset.Zero, Size(size.width * frac, size.height), CornerRadius(3f, 3f))
                                    }
                                }
                            }
                        }
                    }
                }

                item(key = "insights_planned_vs_actual") {
                    SanctuarySectionCard(title = "PLANNED VS ACTUAL EXECUTION (${horizonDays}d)") {
                        Text(
                            text = "Total Planned: ${execution.totalPlannedMinutes}m · Actual Completed: ${execution.totalActualMinutes}m (${execution.completionRatePercent}%)",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily),
                            color = style.text2
                        )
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
                            val maxMins = max(60, execution.dailySeries.maxOfOrNull { max(it.plannedMinutes, it.actualMinutes) } ?: 60)
                            val plannedColor = style.lineStrong
                            val actualColor = style.ember
                            Canvas(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(104.dp)
                                    .semantics {
                                        contentDescription = "Planned versus actual execution bar chart over $horizonDays days."
                                    }
                            ) {
                                val cols = execution.dailySeries.size.coerceAtLeast(1)
                                val colW = size.width / cols
                                execution.dailySeries.forEachIndexed { idx, pt ->
                                    val x = idx * colW + colW * 0.15f
                                    val w = colW * 0.32f
                                    val pH = (pt.plannedMinutes.toFloat() / maxMins) * size.height * 0.9f
                                    val aH = (pt.actualMinutes.toFloat() / maxMins) * size.height * 0.9f
                                    drawRoundRect(plannedColor, Offset(x, size.height - pH), Size(w, pH), CornerRadius(4f, 4f))
                                    drawRoundRect(actualColor, Offset(x + w + 2f, size.height - aH), Size(w, aH), CornerRadius(4f, 4f))
                                }
                            }
                        }
                    }
                }

                item(key = "insights_mood_and_friction") {
                    SanctuarySectionCard(title = if (chartPresentation == "density") "7-DAY MOMENTUM & HIGH-DENSITY SIGNALS" else "HABIT-TO-MOOD CORRELATIONS & FRICTION") {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            MetricMiniPill("Weekly XP", "+${weeklyInsights.totalXp}", Modifier.weight(1f))
                            MetricMiniPill("Completions", "${weeklyInsights.totalCompletions}", Modifier.weight(1f))
                            MetricMiniPill("Mood", "${weeklyInsights.dominantMoodEmoji} ${weeklyInsights.averageMood}", Modifier.weight(1f))
                        }
                        if (analytics.correlations.isEmpty()) {
                            Text("Log habits and daily mood check-ins to uncover mood lift correlations.", style = MaterialTheme.typography.bodySmall, color = style.text2)
                        } else {
                            analytics.correlations.take(5).forEach { cor ->
                                val sign = if (cor.deltaPercent >= 0) "+" else ""
                                CairnSunkenBox(contentPadding = PaddingValues(10.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("${cor.habitEmoji} ${cor.habitName}", style = MaterialTheme.typography.bodySmall, color = style.text)
                                        Text("$sign${cor.deltaPercent}%", style = MaterialTheme.typography.labelMedium.copy(fontFamily = CairnMonoFamily), fontWeight = FontWeight.Bold, color = if (cor.deltaPercent >= 0) style.ok else style.danger)
                                    }
                                }
                            }
                        }
                        HorizontalDivider(color = style.line)
                        Text(
                            "Friction: ${friction.totalLogs} logs (${friction.snoozeCount} snoozes · ${friction.missCount} misses) · ${friction.recommendation}",
                            style = MaterialTheme.typography.labelSmall,
                            color = style.text2
                        )
                    }
                }
            }

            // TAB 4: MULTI-DAY ALARMS (Protected Native Bridge)
            "alarms" -> {
                item(key = "insights_alarms_tab") {
                    val multiList = appState.multiDayAlarms.orEmpty()
                    SanctuarySectionCard(
                        title = "MULTI-DAY & RECURRING ALARMS (${multiList.size})",
                        actionLabel = "Open Full Alarms",
                        onAction = {
                            viewModel.selectRemindersSubTab("multiday")
                            onNavigate(SanctuaryRoute.REMINDERS)
                        }
                    ) {
                        if (multiList.isEmpty()) {
                            Text(
                                "No custom Multi-Day alarms yet. Tap Open Full Alarms to arm weekday, interval, or multi-time schedules.",
                                style = MaterialTheme.typography.bodySmall,
                                color = style.text2
                            )
                        } else {
                            multiList.forEach { al ->
                                val entityKey = "mda:${al.id}"
                                val roomEnabled = alarmsInRoom.firstOrNull { it.id == entityKey }?.enabled ?: al.enabled
                                CairnSunkenBox {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(al.label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = style.text)
                                            Text(
                                                "${al.times.joinToString(", ")} · every ${al.intervalDays}d · ${BuiltInSoundPreset.fromKey(al.soundPreset).label}",
                                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily),
                                                color = style.text2
                                            )
                                        }
                                        CairnSwitch(
                                            checked = roomEnabled,
                                            onCheckedChange = { enabled -> viewModel.toggleAlarmByEntityId(entityKey, enabled) },
                                            contentDescriptionLabel = "Toggle ${al.label}"
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // TAB 5: THEMES & UI (Shared ThemePersonalizationPanel with Fonts + Presets)
            "themes" -> {
                item(key = "insights_themes_tab") {
                    ThemePersonalizationPanel(
                        viewModel = viewModel,
                        isDarkMode = appState.isDarkMode
                    )
                }
            }

            // TAB 6: BACKUPS (Shared DataSafeguardsPanel)
            "backups" -> {
                item(key = "insights_backups_tab") {
                    DataSafeguardsPanel(viewModel = viewModel)
                }
            }
        }
    }
}

@Composable
private fun MatrixDomainGridCard(
    title: String,
    maxLabel: String,
    values: List<Triple<String, String, Int>>,
    onSelectDate: (String) -> Unit
) {
    val style = LocalSanctuaryStyle.current
    SanctuarySectionCard(title = title) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            listOf("M", "T", "W", "T", "F", "S", "S").forEach { d ->
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    Text(d, style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily), color = style.text2)
                }
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            values.chunked(7).forEach { week ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    week.forEach { (dateStr, cellText, step) ->
                        val bg = style.heatColor(step)
                        val ink = if (step >= 3) style.onEmber else style.text2
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(30.dp)
                                .clip(RoundedCornerShape(style.smallCorner))
                                .background(bg)
                                .border(1.dp, style.line, RoundedCornerShape(style.smallCorner))
                                .clickable { onSelectDate(dateStr) }
                                .semantics(mergeDescendants = true) {
                                    contentDescription = "$dateStr, $title intensity $step of 4"
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            if (cellText.isNotEmpty()) {
                                Text(
                                    text = cellText,
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily, fontSize = 10.sp),
                                    color = ink,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                    repeat(7 - week.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Less", style = MaterialTheme.typography.labelSmall, color = style.text3)
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                (0..4).forEach { s ->
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(style.heatColor(s))
                            .border(1.dp, style.line, RoundedCornerShape(2.dp))
                    )
                }
            }
            Text("Max: $maxLabel", style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily), color = style.text3)
        }
    }
}

@Composable
private fun RadialGaugePill(
    title: String,
    percent: Int,
    subtitle: String,
    ringColor: Color,
    modifier: Modifier = Modifier
) {
    val style = LocalSanctuaryStyle.current
    CairnSunkenBox(modifier = modifier, contentPadding = PaddingValues(10.dp)) {
        Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Box(modifier = Modifier.size(64.dp), contentAlignment = Alignment.Center) {
                Canvas(
                    modifier = Modifier
                        .size(60.dp)
                        .semantics { contentDescription = "$title $percent percent, $subtitle" }
                ) {
                    val strokeW = 6.dp.toPx()
                    drawCircle(color = style.surface, style = Stroke(width = strokeW))
                    drawArc(
                        color = ringColor,
                        startAngle = -90f,
                        sweepAngle = (percent.coerceIn(0, 100) / 100f) * 360f,
                        useCenter = false,
                        style = Stroke(width = strokeW, cap = StrokeCap.Round)
                    )
                }
                Text("$percent%", style = MaterialTheme.typography.labelLarge.copy(fontFamily = CairnMonoFamily), fontWeight = FontWeight.SemiBold, color = style.text)
            }
            Text(title, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Medium, color = style.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = style.text2, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}
