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
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.selfcarehero.nativeapp.domain.AnalyticsAndReviewEngine
import com.selfcarehero.nativeapp.domain.BecomingEngine
import com.selfcarehero.nativeapp.domain.BuiltInSoundPreset
import com.selfcarehero.nativeapp.domain.CategoryAllocationSlice
import com.selfcarehero.nativeapp.domain.CircadianConfig
import com.selfcarehero.nativeapp.domain.CircadianSleepEngine
import com.selfcarehero.nativeapp.domain.ComparativeAnalyticsSummary
import com.selfcarehero.nativeapp.domain.CompetenceRhythmEngine
import com.selfcarehero.nativeapp.domain.CompetenceStage
import com.selfcarehero.nativeapp.domain.CrossHubSynergyEngine
import com.selfcarehero.nativeapp.domain.DateTimeUtils
import com.selfcarehero.nativeapp.domain.EnergyAllocationBreakdown
import com.selfcarehero.nativeapp.domain.GamificationAndRewardEngine
import com.selfcarehero.nativeapp.domain.HabitMoodTrendPoint
import com.selfcarehero.nativeapp.domain.LifeSystemEngine
import com.selfcarehero.nativeapp.domain.MoneyCurrencyHelper
import com.selfcarehero.nativeapp.domain.MoneyPillarEngine
import com.selfcarehero.nativeapp.domain.PinLockoutState
import com.selfcarehero.nativeapp.domain.SanctuaryDepthEngine
import com.selfcarehero.nativeapp.domain.SelfCarePsychologyEngine
import com.selfcarehero.nativeapp.domain.TargetProjection
import com.selfcarehero.nativeapp.domain.UnifiedHeatmapDay
import com.selfcarehero.nativeapp.domain.WellnessAndNutritionEngine
import com.selfcarehero.nativeapp.domain.WholeLifeDomainEngine
import com.selfcarehero.nativeapp.domain.XpAndStreakEngine
import com.selfcarehero.nativeapp.plugins.PluginSlotId
import com.selfcarehero.nativeapp.ui.GrowthHub
import com.selfcarehero.nativeapp.ui.SanctuaryRoute
import com.selfcarehero.nativeapp.ui.SanctuaryViewModel
import com.selfcarehero.nativeapp.ui.openLifeToolkit
import com.selfcarehero.nativeapp.ui.openMoneyPillar
import com.selfcarehero.nativeapp.ui.openWarmConnectionSheet
import com.selfcarehero.nativeapp.ui.quickLogAtlasBlueprint
import com.selfcarehero.nativeapp.ui.components.BoundIsolatedHostSlotSection
import com.selfcarehero.nativeapp.ui.components.CairnCard
import com.selfcarehero.nativeapp.ui.components.CairnDomainTabItem
import com.selfcarehero.nativeapp.ui.components.CairnDomainTabStrip
import com.selfcarehero.nativeapp.ui.components.CairnEditorialDivider
import com.selfcarehero.nativeapp.ui.components.CairnIcons
import com.selfcarehero.nativeapp.ui.components.CairnPrimaryButton
import com.selfcarehero.nativeapp.ui.components.CairnSecondaryButton
import com.selfcarehero.nativeapp.ui.components.CairnSectionTitle
import com.selfcarehero.nativeapp.ui.components.CairnSelectChip
import com.selfcarehero.nativeapp.ui.components.CairnStatPill
import com.selfcarehero.nativeapp.ui.components.CairnSubTabBar
import com.selfcarehero.nativeapp.ui.components.CairnSunkenBox
import com.selfcarehero.nativeapp.ui.components.CairnSwitch
import com.selfcarehero.nativeapp.ui.components.CairnTagBadge
import com.selfcarehero.nativeapp.ui.components.CareCorrelationsCard
import com.selfcarehero.nativeapp.ui.components.CategoryIconTile
import com.selfcarehero.nativeapp.ui.components.CategoryTileSize
import com.selfcarehero.nativeapp.ui.components.DataSafeguardsPanel
import com.selfcarehero.nativeapp.ui.components.PinLockGateScreen
import com.selfcarehero.nativeapp.ui.components.SdtNourishmentCard
import com.selfcarehero.nativeapp.ui.components.StrengthMirrorCard
import com.selfcarehero.nativeapp.ui.components.ThemePersonalizationPanel
import com.selfcarehero.nativeapp.domain.ToolkitTab
import com.selfcarehero.nativeapp.ui.theme.CairnMonoFamily
import com.selfcarehero.nativeapp.ui.theme.LocalSanctuaryStyle
import com.selfcarehero.nativeapp.ui.theme.SanctuaryStyleConfig
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

private data class PolarAxisDisplay(
    val key: String,
    val label: String,
    val score: Int,
    val breakdown: String,
    val dotColor: Color
)

private fun resolveSemanticChartColor(key: String, style: SanctuaryStyleConfig): Color {
    return when (key.lowercase()) {
        "ember" -> style.ember
        "work" -> style.primary
        "learn" -> style.catLearn
        "body" -> style.ok
        "mind" -> style.catMind
        "people", "care" -> style.catPeople
        "danger" -> style.danger
        "warn" -> style.warn
        "ok" -> style.ok
        else -> style.primary
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun InsightsScreen(
    viewModel: SanctuaryViewModel,
    onNavigate: (SanctuaryRoute) -> Unit,
    onBack: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val style = LocalSanctuaryStyle.current
    val appState by viewModel.appState.collectAsState()
    val prefs by viewModel.prefs.collectAsState()
    val isUnlocked by viewModel.isUnlocked.collectAsState()
    val alarmsInRoom by viewModel.alarms.collectAsState()
    val insightsSlotContributions by viewModel.insightsSlotContributions.collectAsState()
    val journalRecords by viewModel.journalRecords.collectAsState()
    val journalMetadataById = remember(journalRecords) {
        journalRecords.associate { it.entry.id to it.metadata }
    }
    val progression = remember(appState.ev) { XpAndStreakEngine.computeProgression(appState.ev) }

    if (appState.pinLockEnabled && appState.lockReviews == true && !isUnlocked) {
        val lockoutState = PinLockoutState(
            failedAttempts = prefs.pinFailedAttempts,
            lockedUntilEpochMs = prefs.pinLockedUntilEpochMs
        )
        val biometricEnabled = appState.biometricUnlockEnabled == true || prefs.biometricUnlockEnabled
        PinLockGateScreen(
            modifier = modifier,
            title = "Locked Insights & Reviews",
            subtitle = "Enter your 4-digit PIN to view protected analytics and reviews",
            storedHash = appState.pinHash,
            lockoutState = lockoutState,
            biometricEnabled = biometricEnabled,
            onAttemptPin = { viewModel.verifyPinWithRateLimit(it) },
            onUnlocked = { viewModel.markUnlocked() },
            onDismiss = onBack
        )
        return
    }

    var subTab by rememberSaveable { mutableStateOf("radar") } // radar | matrix | analytics | alarms | themes | backups
    var analyticsFocus by rememberSaveable { mutableStateOf("all") } // all | wellness | habits | targets
    var horizonDays by rememberSaveable { mutableIntStateOf(30) }
    var matrixDaysCount by rememberSaveable { mutableIntStateOf(28) }
    var chartPresentation by rememberSaveable { mutableStateOf("minimalist") } // minimalist | density
    var selectedMatrixDate by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedHeatmapDomain by rememberSaveable { mutableStateOf("all") }
    var selectedHeatmapDate by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedCategoryIndex by rememberSaveable { mutableIntStateOf(0) }
    var selectedPlannedDate by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedTrendDate by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedRadar5Index by rememberSaveable { mutableIntStateOf(-1) }

    val today = remember { DateTimeUtils.todayStr() }
    val windowStart = remember(horizonDays) { DateTimeUtils.daysAgoStr(horizonDays) }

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

    // Heavy aggregations are scoped lazily to the active subTab so opening Insights
    // does not compute hidden Matrix/Analytics datasets eagerly.
    val deepRadar5 = if (subTab == "analytics") {
        remember(appState, horizonDays) {
            AnalyticsAndReviewEngine.computeMultiAxisPillarRadar(appState, days = horizonDays)
        }
    } else null
    val deepTargetProjections = if (subTab == "analytics") {
        remember(appState.measurableTargets, appState.activityRecords) {
            AnalyticsAndReviewEngine.computeTargetProjections(appState)
        }
    } else null

    val tabs = remember {
        listOf(
            CairnDomainTabItem("radar", "Radar Balance", "learning", CairnIcons.Compass),
            CairnDomainTabItem("matrix", "28-Day Matrix", "health", CairnIcons.Calendar),
            CairnDomainTabItem("analytics", "Deep Analytics", "deep-work", CairnIcons.BarChart3),
            CairnDomainTabItem("alarms", "Multi-Day Alarms", "joy", CairnIcons.Bell),
            CairnDomainTabItem("themes", "Themes & UI", "relationships", CairnIcons.Palette),
            CairnDomainTabItem("backups", "Backups", "systems", CairnIcons.Database)
        )
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(style.bg),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(style.listSpacing)
    ) {
        // 1. Progression Banner + Daily XP Limiter Pacing + Reward Store
        item(key = "insights_progression") {
            val xpFrac = (progression.currentXp / progression.neededXp.toFloat()).coerceIn(0f, 1f)
            val dailyPace = remember(appState, today) {
                GamificationAndRewardEngine.computeDailyPaceStatus(appState, today)
            }
            val paceFrac = (dailyPace.awardedXpToday.toFloat() / dailyPace.hardCap.coerceAtLeast(1)).coerceIn(0f, 1f)
            val learnPal = style.categoryPalette("learning")
            CairnCard(borderColor = learnPal.border) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f).padding(end = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CategoryIconTile(category = "learning", size = CategoryTileSize.MD) { tint ->
                            Icon(CairnIcons.Sparkles, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Progression",
                                style = MaterialTheme.typography.labelSmall,
                                color = style.text2
                            )
                            Text(
                                text = progression.rankTitle,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = style.displayFontFamily
                                ),
                                fontWeight = FontWeight.SemiBold,
                                color = style.text,
                                modifier = Modifier.semantics { heading() }
                            )
                            Text(
                                text = "Level ${progression.level} · ${appState.dailyThreeStreak.cur}d rhythm · ${appState.coins} coins",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily),
                                color = style.text2
                            )
                        }
                    }
                    CairnSecondaryButton(
                        onClick = { viewModel.setRewardStoreOpen(true) },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Icon(
                            imageVector = CairnIcons.Coins,
                            contentDescription = null,
                            tint = style.emberText,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text("Reward Store", style = MaterialTheme.typography.labelSmall)
                    }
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

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CairnStatPill(
                        label = "Streak",
                        value = "${appState.dailyThreeStreak.cur}d",
                        categoryKey = "joy",
                        icon = CairnIcons.Flame,
                        modifier = Modifier.weight(1f)
                    )
                    CairnStatPill(
                        label = "Coins",
                        value = "${appState.coins}",
                        categoryKey = "deep-work",
                        icon = CairnIcons.Coins,
                        modifier = Modifier.weight(1f)
                    )
                    CairnStatPill(
                        label = "Shields",
                        value = "${appState.restDayTokens}",
                        categoryKey = "health",
                        icon = CairnIcons.Shield,
                        modifier = Modifier.weight(1f)
                    )
                }

                CairnSunkenBox(contentPadding = PaddingValues(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Daily Pace: ${dailyPace.awardedXpToday}/${dailyPace.softCap} XP (${dailyPace.tierLabel})",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily),
                            color = if (dailyPace.isCapReached) style.warn else style.emberText,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "${appState.penaltyVaultCoins} staked",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily),
                            color = style.text2
                        )
                    }
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                    ) {
                        drawRoundRect(
                            color = style.surface,
                            topLeft = Offset.Zero,
                            size = Size(size.width, size.height),
                            cornerRadius = CornerRadius(size.height / 2f, size.height / 2f)
                        )
                        if (paceFrac > 0f) {
                            val barColor = when {
                                dailyPace.isCapReached -> style.warn
                                dailyPace.awardedXpToday >= dailyPace.softCap -> style.ember
                                else -> style.ok
                            }
                            drawRoundRect(
                                color = barColor,
                                topLeft = Offset.Zero,
                                size = Size(size.width * paceFrac, size.height),
                                cornerRadius = CornerRadius(size.height / 2f, size.height / 2f)
                            )
                        }
                    }
                }
            }
        }

        // 2. Single-Row Color-Coded Insights Navigation Strip
        item(key = "insights_subtabs") {
            CairnDomainTabStrip(
                items = tabs,
                selectedValue = subTab,
                onSelect = { subTab = it }
            )
        }

        when (subTab) {
            // TAB 1: RADAR BALANCE (4-Axis Polar w/ 70% dashed benchmark + outer vertex labels)
            "radar" -> {
                item(key = "insights_ecosystem_timeline") {
                    val feed = appState.ecosystemFeed.orEmpty()
                    CairnCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    CairnIcons.Activity,
                                    contentDescription = null,
                                    tint = style.emberText,
                                    modifier = Modifier.size(18.dp)
                                )
                                Column {
                                    Text(
                                        text = "Ecosystem Timeline & Synergies",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = style.text
                                    )
                                    Text(
                                        text = if (feed.isEmpty()) "Cross-hub cascades record automatic XP and balance updates here." else "${feed.size} ecosystem ripples logged across 13 hubs",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = style.text2
                                    )
                                }
                            }
                            CairnSecondaryButton(
                                onClick = { viewModel.setEcosystemFeedOpen(true) },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text("Feed", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }

                item(key = "insights_radar_balance") {
                    val polar7Report = remember(appState) {
                        val start7 = DateTimeUtils.daysAgoStr(7)
                        val nodeById = appState.nodes.associateBy { it.id }
                        val learnCount = appState.ev.count { it.d >= start7 && (nodeById[it.n]?.p == "learn" || nodeById[it.n]?.id == "learn") } +
                            appState.recallAttempts.orEmpty().count { it.createdAt.take(10) >= start7 }
                        val courseSessions7 = appState.courseSessions.orEmpty().filter { it.date >= start7 }
                        val courseMins7 = courseSessions7.sumOf { it.durationMinutes }
                        val learnScore = (learnCount * 14 + appState.readingSessions.count { it.date >= start7 } * 16 + courseSessions7.size * 16).coerceIn(0, 100)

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

                        val learnMeta = if (courseMins7 > 0) {
                            "${learnCount + courseSessions7.size} study acts · ${courseMins7}m courses"
                        } else {
                            "$learnCount study acts"
                        }
                        listOf(
                            PolarAxisDisplay("learn", "Learn", learnScore, learnMeta, style.catLearn),
                            PolarAxisDisplay("build", "Build", buildScore, "$completedBlocks7 blocks shipped", style.ember),
                            PolarAxisDisplay("body", "Body", bodyScore, "$workouts7 sessions · $bodyEvents7 habits", style.ok),
                            PolarAxisDisplay("mind", "Mind", mindScore, "$jr7 reflections · $urges7 surfed", style.primary)
                        ) to eq
                    }
                    val (axes, eqIndex) = polar7Report
                    val weakest = axes.minByOrNull { it.score }
                    val guideColor = style.line
                    val benchmarkColor = style.ember.copy(alpha = 0.72f)
                    val polyColor = style.ember
                    val labelColor = style.text2
                    val diamondPath = remember { Path() }
                    val benchmarkPath = remember { Path() }
                    val dataPath = remember { Path() }
                    val textMeasurer = rememberTextMeasurer()
                    val labelStyle = TextStyle(
                        fontFamily = CairnMonoFamily,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium,
                        color = labelColor
                    )
                    val dashEffect = remember { PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f) }
                    val radarSummary = remember(axes, eqIndex) {
                        "7-day pillar balance radar with 70% benchmark ring. Equilibrium $eqIndex%. " +
                            axes.joinToString(", ") { "${it.label} ${it.score}%" }
                    }

                    SanctuarySectionCard(
                        title = "Pillar Balance Radar · ${eqIndex}%",
                        subtitle = "7-day evidence balance across Learn, Build, Body, and Mind.",
                        categoryKey = "learning",
                        icon = CairnIcons.Compass
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Rolling 7-day behavioral evidence across Learn, Build, Body, and Mind",
                                style = MaterialTheme.typography.bodySmall,
                                color = style.text2,
                                modifier = Modifier.weight(1f).padding(end = 8.dp)
                            )
                            CairnTagBadge(text = "70% benchmark", isEmber = true)
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(256.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(252.dp)
                                    .semantics { contentDescription = radarSummary }
                            ) {
                                val c = Offset(size.width / 2f, size.height / 2f)
                                val r = min(size.width, size.height) * 0.30f

                                listOf(0.25f, 0.5f, 0.75f, 1.0f).forEach { sc ->
                                    diamondPath.reset()
                                    diamondPath.moveTo(c.x, c.y - r * sc)
                                    diamondPath.lineTo(c.x + r * sc, c.y)
                                    diamondPath.lineTo(c.x, c.y + r * sc)
                                    diamondPath.lineTo(c.x - r * sc, c.y)
                                    diamondPath.close()
                                    drawPath(diamondPath, color = guideColor, style = Stroke(width = 1.4f))
                                }

                                // 70% benchmark dashed reference diamond
                                val bm = 0.70f
                                benchmarkPath.reset()
                                benchmarkPath.moveTo(c.x, c.y - r * bm)
                                benchmarkPath.lineTo(c.x + r * bm, c.y)
                                benchmarkPath.lineTo(c.x, c.y + r * bm)
                                benchmarkPath.lineTo(c.x - r * bm, c.y)
                                benchmarkPath.close()
                                drawPath(
                                    benchmarkPath,
                                    color = benchmarkColor,
                                    style = Stroke(width = 2.0f, pathEffect = dashEffect)
                                )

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

                                // Outer vertex labels around the 4 spokes
                                val labelMargin = 20.dp.toPx()
                                val vertexAnchors = listOf(
                                    Offset(c.x, c.y - r - labelMargin),
                                    Offset(c.x + r + labelMargin * 1.4f, c.y),
                                    Offset(c.x, c.y + r + labelMargin),
                                    Offset(c.x - r - labelMargin * 1.4f, c.y)
                                )
                                vertexAnchors.forEachIndexed { idx, anchor ->
                                    val ax = axes[idx]
                                    val measured = textMeasurer.measure(
                                        "${ax.label.uppercase()} ${ax.score}%",
                                        style = labelStyle
                                    )
                                    val lx = (anchor.x - measured.size.width / 2f)
                                        .coerceIn(2f, (size.width - measured.size.width - 2f).coerceAtLeast(2f))
                                    val ly = (anchor.y - measured.size.height / 2f)
                                        .coerceIn(2f, (size.height - measured.size.height - 2f).coerceAtLeast(2f))
                                    drawText(measured, topLeft = Offset(lx, ly))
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
                                        "Balance Tip: ${weakest.label} (${weakest.score}%) is currently your lightest area. A small 10-minute session restores balance.",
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
                    SanctuarySectionCard(
                        title = "Weekly Systems Rhythm",
                        subtitle = "Keep foundational habits steady without pressure.",
                        categoryKey = "systems",
                        icon = CairnIcons.Layers
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            MetricMiniPill("Active Systems", "${activeSystems.size}", Modifier.weight(1f), categoryKey = "systems", icon = CairnIcons.Layers)
                            MetricMiniPill("Kept Alive Today", "$systemsAliveToday", Modifier.weight(1f), categoryKey = "health", icon = CairnIcons.Sparkles)
                            MetricMiniPill("Streak", "${appState.dailyThreeStreak.cur}d", Modifier.weight(1f), categoryKey = "joy", icon = CairnIcons.Flame)
                        }
                        if (activeSystems.isEmpty()) {
                            Text("Create repeatable Life Systems in Systems to track weekly adherence.", style = MaterialTheme.typography.bodySmall, color = style.text2)
                        } else {
                            activeSystems.take(4).forEach { sys ->
                                CairnSunkenBox(contentPadding = PaddingValues(10.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(
                                                imageVector = CairnIcons.forEmojiOrKey(sys.icon),
                                                contentDescription = null,
                                                tint = style.emberText,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Text(sys.name, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = style.text)
                                        }
                                        Text(sys.status.uppercase(), style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily), color = style.emberText)
                                    }
                                }
                            }
                        }
                    }
                }

                item(key = "insights_quests_and_contracts") {
                    WeeklyQuestsAndContractsCard(
                        appState = appState,
                        viewModel = viewModel
                    )
                }

                item(key = "insights_whole_life_readiness") {
                    val wlSummary = remember(appState) {
                        WholeLifeDomainEngine.computePortfolioSummary(appState, System.currentTimeMillis())
                    }
                    SanctuarySectionCard(
                        title = "Whole-Life 16-Domain Evidence Index",
                        subtitle = "Demonstrated learning, checks & completed practice (planning & unassessed scores excluded)",
                        categoryKey = "learning",
                        icon = CairnIcons.Globe
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            MetricMiniPill(
                                "Evidence",
                                "${wlSummary.avgEvidenceIndexPct}%",
                                Modifier.weight(1f),
                                categoryKey = "learning",
                                icon = CairnIcons.Globe
                            )
                            MetricMiniPill(
                                "Lessons",
                                "${wlSummary.completedLessonsCount}/${wlSummary.totalLessonsCount}",
                                Modifier.weight(1f),
                                categoryKey = "knowledge",
                                icon = CairnIcons.BookOpen
                            )
                            MetricMiniPill(
                                "Checks",
                                "${wlSummary.masteredExercisesCount}/${wlSummary.domains.size}",
                                Modifier.weight(1f),
                                categoryKey = "health",
                                icon = CairnIcons.Sparkles
                            )
                        }
                        val strongestLabel = wlSummary.strongestDomain?.let {
                            "${it.domain.shortTitle} (${it.evidenceIndexPct}%)"
                        } ?: "None yet"
                        val focusLabel = wlSummary.bottleneckDomain?.let {
                            "${it.domain.shortTitle} (${it.evidenceIndexPct}%)"
                        } ?: "${wlSummary.avgEvidenceIndexPct}%"
                        Text(
                            "Strongest evidence: $strongestLabel · Next focus: $focusLabel · Evidence-backed: ${wlSummary.evidenceBackedDomainsCount}/16",
                            style = MaterialTheme.typography.labelSmall,
                            color = style.text2
                        )
                        wlSummary.bottleneckDomain?.let { lowDom ->
                            Text(
                                "Next micro-step: ${lowDom.nextStepHint}",
                                style = MaterialTheme.typography.bodySmall,
                                color = style.text
                            )
                        }
                        CairnSecondaryButton(
                            onClick = {
                                viewModel.selectGrowthHub(GrowthHub.DOMAINS)
                                onNavigate(SanctuaryRoute.GROWTH)
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Explore All 16 Life Domains") }
                    }
                }

                item(key = "insights_competence_rhythm") {
                    val compSummary = remember(appState) {
                        CompetenceRhythmEngine.computeCompetenceSummary(appState)
                    }
                    val rhythmSummary = remember(appState, today, journalMetadataById) {
                        CompetenceRhythmEngine.computeWeeklyRhythm(appState, today, journalMetadataById)
                    }
                    SanctuarySectionCard(
                        title = "7-Stage Competence & Weekly Rhythm",
                        subtitle = "${rhythmSummary.rhythmLabel} · ${rhythmSummary.activeDaysCount} active · ${rhythmSummary.restDaysCount} rest days",
                        categoryKey = "learning",
                        icon = CairnIcons.Compass
                    ) {
                        Text(
                            text = rhythmSummary.guiltFreeMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = style.text2
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            rhythmSummary.days.forEach { day ->
                                val bg = if (day.isActive) style.emberSoft else style.surfaceSunken
                                val borderCol = if (day.isActive) style.ember.copy(alpha = 0.45f) else style.line
                                val txtCol = if (day.isActive) style.emberText else style.text2
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = bg,
                                    border = BorderStroke(1.dp, borderCol),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(vertical = 6.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            text = day.date.takeLast(2),
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily),
                                            fontWeight = FontWeight.SemiBold,
                                            color = txtCol
                                        )
                                        Text(
                                            text = if (day.isActive) "On" else "Rest",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = txtCol
                                        )
                                    }
                                }
                            }
                        }
                        Text(
                            text = rhythmSummary.recoveryNote,
                            style = MaterialTheme.typography.labelSmall,
                            color = style.text2
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            MetricMiniPill(
                                "Applied+",
                                "${compSummary.appliedOrHigherCount}",
                                Modifier.weight(1f),
                                categoryKey = "learning",
                                icon = CairnIcons.Sparkles
                            )
                            MetricMiniPill(
                                "Avg Stage",
                                "${compSummary.avgStageIndex}/6",
                                Modifier.weight(1f),
                                categoryKey = "knowledge",
                                icon = CairnIcons.BookOpen
                            )
                            MetricMiniPill(
                                "Tracked",
                                "${compSummary.items.size}",
                                Modifier.weight(1f),
                                categoryKey = "health",
                                icon = CairnIcons.Compass
                            )
                        }
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            CompetenceStage.entries.forEach { st ->
                                val count = compSummary.countsByStage[st] ?: 0
                                CairnSunkenBox(contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)) {
                                    Text(
                                        text = "${st.label}: $count",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily),
                                        color = if (count > 0) style.text else style.text2
                                    )
                                }
                            }
                        }
                        Text(
                            text = compSummary.nextGentleStep,
                            style = MaterialTheme.typography.bodySmall,
                            color = style.text
                        )
                    }
                }

                item(key = "insights_money_weekly") {
                    val mp = remember(appState.moneyPillar) { MoneyPillarEngine.sanitizeState(appState.moneyPillar) }
                    val moneyOverview = remember(appState, today) {
                        MoneyPillarEngine.buildOverviewSummary(appState, today)
                    }
                    val primarySummary = moneyOverview.currencySummaries.firstOrNull { it.currencyCode == mp.primaryCurrencyCode }
                        ?: moneyOverview.currencySummaries.firstOrNull()
                    SanctuarySectionCard(
                        title = "Money & Venture Weekly Check-In",
                        subtitle = "Cash clarity, runway, learning & venture focus (AI-isolated)",
                        categoryKey = "systems",
                        icon = CairnIcons.Compass
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            MetricMiniPill(
                                "Primary Cash",
                                primarySummary?.let {
                                    MoneyCurrencyHelper.formatMinor(it.liquidCashMinor, it.currencyCode, mp.privacyMasked)
                                } ?: MoneyCurrencyHelper.formatMinor(0L, mp.primaryCurrencyCode, mp.privacyMasked),
                                Modifier.weight(1f),
                                categoryKey = "systems",
                                icon = CairnIcons.Compass
                            )
                            MetricMiniPill(
                                "Lessons",
                                "${moneyOverview.lessonsCompletedCount}/${moneyOverview.totalLessonsCount}",
                                Modifier.weight(1f),
                                categoryKey = "knowledge",
                                icon = CairnIcons.Sparkles
                            )
                            MetricMiniPill(
                                "Active WIP",
                                "${moneyOverview.activeVenturesCount}/${moneyOverview.maxActiveVentures}",
                                Modifier.weight(1f),
                                categoryKey = "joy",
                                icon = CairnIcons.Flame
                            )
                        }
                        Text(
                            "Runway: ${moneyOverview.runwayMonthsEstimate?.let { String.format(java.util.Locale.US, "%.1f mo", it) } ?: "Set essential burn"} · Pathway: ${moneyOverview.activeProgrammeDone}/${moneyOverview.activeProgrammeTotal} milestones · Weekly hrs: ${moneyOverview.activeWeeklyHoursCommitted}h",
                            style = MaterialTheme.typography.labelSmall,
                            color = style.text2
                        )
                        if (moneyOverview.dueCommitmentsCount > 0) {
                            Text(
                                "${moneyOverview.dueCommitmentsCount} recurring bill(s) due in Ledger.",
                                style = MaterialTheme.typography.labelSmall,
                                color = style.emberText
                            )
                        }
                        Text(
                            "Next step: ${moneyOverview.nextSuggestedAction}",
                            style = MaterialTheme.typography.bodySmall,
                            color = style.text
                        )
                        CairnSecondaryButton(
                            onClick = { viewModel.openMoneyPillar("overview") },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Open Money & Venture Pillar") }
                    }
                }
            }

            // TAB 2: 28-DAY MATRIX (With icon + uppercase kicker + top-right Max badge)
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
                                    Text(
                                        "Multi-Heat Map Contribution Matrix",
                                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = style.displayFontFamily),
                                        fontWeight = FontWeight.SemiBold,
                                        color = style.text
                                    )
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
                                        isEmberHighlight = true,
                                        modifier = Modifier.semantics {
                                            role = Role.Tab
                                            selected = matrixDaysCount == days
                                        }
                                    )
                                }
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                MetricMiniPill("Focus Time", "${totalFocusHrs}h", Modifier.weight(1f), categoryKey = "deep-work", icon = CairnIcons.Clock)
                                MetricMiniPill("Reps", "$totalReps", Modifier.weight(1f), categoryKey = "health", icon = CairnIcons.Dumbbell)
                                MetricMiniPill("Habits", "$totalHabits", Modifier.weight(1f), categoryKey = "joy", icon = CairnIcons.CheckCircle2)
                                MetricMiniPill("Virtues", "$totalVirtues", Modifier.weight(1f), categoryKey = "relationships", icon = CairnIcons.Heart)
                            }
                        }

                        MatrixDomainGridCard(
                            title = "Focus Hours (Time-Blocking)",
                            domainIcon = CairnIcons.Clock,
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
                            domainIcon = CairnIcons.Dumbbell,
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
                            domainIcon = CairnIcons.CheckCircle2,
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
                            domainIcon = CairnIcons.Heart,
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

            // TAB 3: DEEP ANALYTICS (Full parity with Web VisualAnalyticsView + AnalyticsCharts)
            "analytics" -> {
                item(key = "insights_deep_header") {
                    val radar5 = deepRadar5 ?: return@item
                    val targetProjections = deepTargetProjections ?: return@item
                    val windowWorkouts = remember(appState.workoutSessions, windowStart, today) {
                        appState.workoutSessions.filter { it.date in windowStart..today }
                    }
                    val windowReading = remember(appState.readingSessions, windowStart, today) {
                        appState.readingSessions.filter { it.date in windowStart..today }
                    }
                    val windowCourses = remember(appState.courseSessions, windowStart, today) {
                        appState.courseSessions.orEmpty().filter { it.date in windowStart..today }
                    }
                    val windowActivities = remember(appState.activityRecords, windowStart, today) {
                        appState.activityRecords.filter { it.date in windowStart..today }
                    }
                    val windowImpact = remember(appState.impactDeeds, windowStart, today) {
                        appState.impactDeeds.filter { it.date in windowStart..today }
                    }
                    val activeMins = windowWorkouts.sumOf { it.durationMinutes } +
                        windowReading.sumOf { it.durationMinutes } +
                        windowCourses.sumOf { it.durationMinutes } +
                        windowActivities.filter { it.domain !in setOf("workout", "reading", "learning") }.sumOf { it.durationMinutes ?: 0 }
                    val onTrackTargets = targetProjections.count { it.isOnTrack && it.target.status == "active" }
                    val totalActiveTargets = targetProjections.count { it.target.status == "active" }

                    val deepPal = style.categoryPalette("deep-work")
                    CairnCard(borderColor = deepPal.border) {
                        CairnSectionTitle(
                            title = "Visual Analytics & Equilibrium",
                            subtitle = "Empirical habit correlations, 5-pillar equilibrium, wellness fuel & trajectories.",
                            categoryKey = "deep-work",
                            icon = CairnIcons.BarChart3,
                            badgeText = "${horizonDays}d"
                        )
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(7 to "7D", 14 to "14D", 30 to "30D", 90 to "90D").forEach { (d, lbl) ->
                                CairnSelectChip(
                                    label = lbl,
                                    selected = horizonDays == d,
                                    onClick = { horizonDays = d },
                                    categoryKey = "deep-work"
                                )
                            }
                        }
                        CairnSubTabBar(
                            items = listOf(
                                CairnDomainTabItem("all", "All Insights", "deep-work", CairnIcons.LayoutGrid),
                                CairnDomainTabItem("wellness", "Wellness & Fuel", "joy", CairnIcons.Utensils),
                                CairnDomainTabItem("habits", "Habits & Mood", "health", CairnIcons.Smile),
                                CairnDomainTabItem("targets", "Targets & Growth", "learning", CairnIcons.TrendingUp)
                            ),
                            selectedValue = analyticsFocus,
                            onSelect = { analyticsFocus = it }
                        )
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            MetricMiniPill("Active Focus", "${activeMins}m", Modifier.weight(1f), categoryKey = "deep-work", icon = CairnIcons.Clock)
                            MetricMiniPill("Pillar Harmony", "${radar5.overallSymmetryScore}%", Modifier.weight(1f), categoryKey = "learning", icon = CairnIcons.Compass)
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            MetricMiniPill(
                                "Total Output",
                                "${windowActivities.size} (${windowWorkouts.size}w/${windowImpact.size}d)",
                                Modifier.weight(1f),
                                categoryKey = "health",
                                icon = CairnIcons.Activity
                            )
                            MetricMiniPill("Target Pace", "$onTrackTargets/$totalActiveTargets", Modifier.weight(1f), categoryKey = "joy", icon = CairnIcons.Target)
                        }
                    }
                }

                if (analyticsFocus == "all" || analyticsFocus == "wellness") {
                    item(key = "insights_wellness_and_nutrition") {
                        val wellness = remember(
                            appState.lifeAtlasItems,
                            appState.lifeAtlasLogs,
                            appState.workoutSessions,
                            appState.circadianConfig,
                            today
                        ) {
                            WellnessAndNutritionEngine.buildSummary(appState, today)
                        }
                        val joyPal = style.categoryPalette("joy")
                        SanctuarySectionCard(
                            title = "Nutrition, Hydration & Circadian Wellness",
                            subtitle = "Gentle daily fuel, caffeine timing, and sleep rhythm insights.",
                            categoryKey = "joy",
                            icon = CairnIcons.Utensils
                        ) {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(style.smallCorner + 2.dp),
                                color = joyPal.soft,
                                border = BorderStroke(1.dp, joyPal.border),
                                tonalElevation = 0.dp
                            ) {
                                Text(
                                    text = wellness.coachingNudge,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = joyPal.ink,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                CairnStatPill(
                                    label = "Hydration",
                                    value = "${wellness.hydration.todayValue.roundToInt()}/${wellness.hydration.targetValue.roundToInt()} ${wellness.hydration.unit}",
                                    categoryKey = "rest",
                                    icon = CairnIcons.Waves,
                                    modifier = Modifier.weight(1f)
                                )
                                CairnStatPill(
                                    label = "Protein",
                                    value = "${wellness.protein.todayValue.roundToInt()}/${wellness.protein.targetValue.roundToInt()} ${wellness.protein.unit}",
                                    categoryKey = "health",
                                    icon = CairnIcons.Dumbbell,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                CairnStatPill(
                                    label = "Produce",
                                    value = "${wellness.produce.todayValue.roundToInt()}/${wellness.produce.targetValue.roundToInt()} srv",
                                    categoryKey = "joy",
                                    icon = CairnIcons.Sparkles,
                                    modifier = Modifier.weight(1f)
                                )
                                CairnStatPill(
                                    label = "Caffeine Cutoff",
                                    value = wellness.caffeineCutoffStr,
                                    categoryKey = "deep-work",
                                    icon = CairnIcons.Moon,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                CairnSecondaryButton(
                                    onClick = { viewModel.quickLogAtlasBlueprint(WellnessAndNutritionEngine.BP_WATER, delta = 1.0, note = "Water glass logged from Insights") },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) { Text("+1 Water", style = MaterialTheme.typography.labelMedium) }
                                CairnSecondaryButton(
                                    onClick = { viewModel.quickLogAtlasBlueprint(WellnessAndNutritionEngine.BP_PROTEIN, delta = 20.0, note = "Protein logged from Insights") },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) { Text("+20g Protein", style = MaterialTheme.typography.labelMedium) }
                                CairnSecondaryButton(
                                    onClick = { viewModel.quickLogAtlasBlueprint(WellnessAndNutritionEngine.BP_PRODUCE, delta = 1.0, note = "Fruit/veggie logged from Insights") },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) { Text("+1 Produce", style = MaterialTheme.typography.labelMedium) }
                            }
                        }
                    }
                }

                item(key = "insights_deep_suite_switcher") {
                    val gauges = remember(appState, horizonDays) {
                        AnalyticsAndReviewEngine.computeRadialGaugeMetrics(appState, days = horizonDays)
                    }
                    CairnCard {
                        Text("Progress Overview", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = style.text)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("minimalist" to "Simple Cards", "density" to "7-Day vs 30-Day").forEach { (mode, lbl) ->
                                CairnSelectChip(
                                    label = lbl,
                                    selected = chartPresentation == mode,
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
                            RadialGaugePill("Vitality Balance", gauges.energyBalancePercent, "Pacing", style.catLearn, Modifier.weight(1f))
                        }
                    }
                }

                if (chartPresentation == "density") {
                    item(key = "insights_comparative_7d_30d") {
                        val comparative = remember(appState) {
                            AnalyticsAndReviewEngine.computeComparativeMetrics(appState)
                        }
                        Comparative7d30dGridCard(summary = comparative)
                    }
                }

                item(key = "insights_5pillar_radar") {
                    val radar5 = deepRadar5 ?: return@item
                    val polyColor = style.primary
                    val guideColor = style.line
                    val benchmarkColor = style.ember.copy(alpha = 0.72f)
                    val labelColor = style.text2
                    val ringPath = remember { Path() }
                    val benchmarkPath = remember { Path() }
                    val dataPath = remember { Path() }
                    val textMeasurer = rememberTextMeasurer()
                    val labelStyle = TextStyle(
                        fontFamily = CairnMonoFamily,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium,
                        color = labelColor
                    )
                    val dashEffect = remember { PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f) }
                    val shortNames = remember { mapOf("learn" to "Learn", "build" to "Build", "body" to "Body", "mind" to "Mind", "care" to "Care") }
                    val summary = remember(radar5) {
                        "5-pillar equilibrium radar with 70% benchmark ring. Dominant: ${radar5.dominantAxis}. Symmetry ${radar5.overallSymmetryScore}%."
                    }

                    SanctuarySectionCard(title = "FIVE-PILLAR EQUILIBRIUM RADAR") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Dominant: ${radar5.dominantAxis}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = style.text)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                CairnTagBadge(text = "70% benchmark")
                                Text("${radar5.overallSymmetryScore}% symmetry", style = MaterialTheme.typography.labelMedium.copy(fontFamily = CairnMonoFamily), fontWeight = FontWeight.Bold, color = style.emberText)
                            }
                        }
                        Box(modifier = Modifier.fillMaxWidth().height(256.dp), contentAlignment = Alignment.Center) {
                            Canvas(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(252.dp)
                                    .semantics { contentDescription = summary }
                            ) {
                                val c = Offset(size.width / 2f, size.height / 2f)
                                val r = min(size.width, size.height) * 0.30f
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

                                // 70% target benchmark pentagon ring
                                benchmarkPath.reset()
                                for (i in 0 until count) {
                                    val ang = (i * 2.0 * PI / count) - PI / 2.0
                                    val pt = Offset(c.x + (r * 0.70f * cos(ang)).toFloat(), c.y + (r * 0.70f * sin(ang)).toFloat())
                                    if (i == 0) benchmarkPath.moveTo(pt.x, pt.y) else benchmarkPath.lineTo(pt.x, pt.y)
                                }
                                benchmarkPath.close()
                                drawPath(
                                    benchmarkPath,
                                    color = benchmarkColor,
                                    style = Stroke(width = 2.0f, pathEffect = dashEffect)
                                )

                                // Spokes
                                for (i in 0 until count) {
                                    val ang = (i * 2.0 * PI / count) - PI / 2.0
                                    val end = Offset(c.x + (r * cos(ang)).toFloat(), c.y + (r * sin(ang)).toFloat())
                                    drawLine(guideColor, c, end, strokeWidth = 1.2f)
                                }

                                dataPath.reset()
                                radar5.dimensions.forEachIndexed { idx, dim ->
                                    val frac = (dim.score / 100f).coerceIn(0.04f, 1f)
                                    val ang = (idx * 2.0 * PI / count) - PI / 2.0
                                    val pt = Offset(c.x + (r * frac * cos(ang)).toFloat(), c.y + (r * frac * sin(ang)).toFloat())
                                    if (idx == 0) dataPath.moveTo(pt.x, pt.y) else dataPath.lineTo(pt.x, pt.y)
                                    val col = resolveSemanticChartColor(dim.key, style)
                                    val dotR = if (selectedRadar5Index == idx) 6.5f else 4.5f
                                    drawCircle(color = col, radius = dotR, center = pt)
                                }
                                dataPath.close()
                                drawPath(dataPath, color = polyColor.copy(alpha = 0.2f), style = Fill)
                                drawPath(dataPath, color = polyColor, style = Stroke(2.4f))

                                // Outer vertex labels
                                val labelDist = r + 24.dp.toPx()
                                radar5.dimensions.forEachIndexed { idx, dim ->
                                    val ang = (idx * 2.0 * PI / count) - PI / 2.0
                                    val anchorX = c.x + (labelDist * cos(ang)).toFloat()
                                    val anchorY = c.y + (labelDist * sin(ang)).toFloat()
                                    val shortLbl = shortNames[dim.key] ?: dim.label
                                    val measured = textMeasurer.measure("$shortLbl ${dim.score}%", style = labelStyle)
                                    val lx = (anchorX - measured.size.width / 2f)
                                        .coerceIn(2f, (size.width - measured.size.width - 2f).coerceAtLeast(2f))
                                    val ly = (anchorY - measured.size.height / 2f)
                                        .coerceIn(2f, (size.height - measured.size.height - 2f).coerceAtLeast(2f))
                                    drawText(measured, topLeft = Offset(lx, ly))
                                }
                            }
                        }

                        Text("Pillar equilibrium spectrum", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = style.text2)
                        radar5.dimensions.forEachIndexed { idx, dim ->
                            val isSel = selectedRadar5Index == idx
                            val barCol = resolveSemanticChartColor(dim.key, style)
                            Surface(
                                shape = RoundedCornerShape(style.smallCorner),
                                color = if (isSel) style.surfaceRaised else style.surfaceSunken,
                                border = BorderStroke(1.dp, if (isSel) style.ember else style.line),
                                tonalElevation = 0.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(style.smallCorner))
                                    .clickable { selectedRadar5Index = if (isSel) -1 else idx }
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(barCol))
                                            Text(dim.label, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium, color = style.text)
                                        }
                                        Text("${dim.score}/100 · ${dim.details}", style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily), color = style.text2)
                                    }
                                    val frac = (dim.score / 100f).coerceIn(0f, 1f)
                                    Canvas(modifier = Modifier.fillMaxWidth().height(5.dp)) {
                                        drawRoundRect(style.surface, Offset.Zero, size, CornerRadius(3f, 3f))
                                        if (frac > 0f) {
                                            drawRoundRect(barCol, Offset.Zero, Size(size.width * frac, size.height), CornerRadius(3f, 3f))
                                        }
                                    }
                                }
                            }
                        }
                        if (selectedRadar5Index in radar5.dimensions.indices) {
                            val activeDim = radar5.dimensions[selectedRadar5Index]
                            CairnSunkenBox(borderColor = style.ember.copy(alpha = 0.5f)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text(activeDim.label, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = style.emberText)
                                    Text("${activeDim.details} (${activeDim.score}/100)", style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily), color = style.text)
                                }
                            }
                        }
                    }
                }

                item(key = "insights_planned_vs_actual") {
                    val execution = remember(appState.connectedTimeBlocks, horizonDays) {
                        AnalyticsAndReviewEngine.computePlannedVsActualExecution(
                            timeBlocks = appState.connectedTimeBlocks.orEmpty(),
                            days = if (horizonDays <= 7) 7 else 14
                        )
                    }
                    val skyFitPct = remember(appState.timeBlocks, appState.circadianConfig) {
                        CircadianSleepEngine.computeCircadianFitPercent(
                            tasks = appState.timeBlocks.orEmpty(),
                            config = appState.circadianConfig ?: CircadianConfig()
                        )
                    }
                    SanctuarySectionCard(title = "PLANNED VS ACTUAL EXECUTION (${horizonDays}d)") {
                        Text(
                            text = "Total Planned: ${execution.totalPlannedMinutes}m · Actual Completed: ${execution.totalActualMinutes}m (${execution.completionRatePercent}%) · Sky Fit: $skyFitPct%",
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
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                execution.dailySeries.filter { it.plannedMinutes > 0 || it.actualMinutes > 0 }.takeLast(7).forEach { pt ->
                                    CairnSelectChip(
                                        label = pt.dayLabel,
                                        selected = selectedPlannedDate == pt.date,
                                        onClick = { selectedPlannedDate = if (selectedPlannedDate == pt.date) null else pt.date },
                                        isEmberHighlight = true
                                    )
                                }
                            }
                            val selPt = execution.dailySeries.firstOrNull { it.date == selectedPlannedDate }
                            if (selPt != null) {
                                CairnSunkenBox(borderColor = style.ember.copy(alpha = 0.45f)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("${selPt.dayLabel} (${selPt.date})", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = style.text)
                                        Text(
                                            "Planned ${selPt.plannedMinutes}m · Actual ${selPt.actualMinutes}m (${selPt.efficiencyRatio}%)",
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily),
                                            color = style.emberText
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                item(key = "insights_category_donut_and_energy") {
                    val categorySlices = remember(appState.connectedTimeBlocks, horizonDays) {
                        AnalyticsAndReviewEngine.computeCategoryAllocation(
                            timeBlocks = appState.connectedTimeBlocks.orEmpty(),
                            days = horizonDays
                        )
                    }
                    val energyBreakdown = remember(appState.connectedTasks, appState.connectedTimeBlocks) {
                        AnalyticsAndReviewEngine.computeEnergyAllocation(
                            tasks = appState.connectedTasks.orEmpty(),
                            timeBlocks = appState.connectedTimeBlocks.orEmpty()
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(style.listSpacing)) {
                        CategoryDonutChartCard(
                            slices = categorySlices,
                            selectedIndex = selectedCategoryIndex,
                            onSelectSlice = { selectedCategoryIndex = it }
                        )
                        EnergyDistributionBarCard(breakdown = energyBreakdown)
                    }
                }

                item(key = "insights_habit_mood_trend") {
                    val habitMoodSeries = remember(appState.ev, appState.jr, horizonDays) {
                        AnalyticsAndReviewEngine.computeHabitMoodTrendSeries(
                            state = appState,
                            days = if (horizonDays <= 7) 7 else 14
                        )
                    }
                    HabitMoodTrendChartCard(
                        points = habitMoodSeries,
                        selectedDate = selectedTrendDate,
                        onSelectDate = { selectedTrendDate = if (selectedTrendDate == it) null else it }
                    )
                }

                item(key = "insights_domain_evidence_and_heatmap") {
                    val radar5 = deepRadar5 ?: return@item
                    val unifiedHeatmap = remember(appState, selectedHeatmapDomain) {
                        AnalyticsAndReviewEngine.computeUnifiedHeatmap98Days(appState, domain = selectedHeatmapDomain)
                    }
                    val activeDayInfo = unifiedHeatmap.firstOrNull { it.date == selectedHeatmapDate }
                    Column(verticalArrangement = Arrangement.spacedBy(style.listSpacing)) {
                        DomainEvidenceBreakdownCard(
                            appState = appState,
                            windowStart = windowStart,
                            today = today,
                            radar5 = radar5
                        )
                        Unified14WeekHeatmapCard(
                            days = unifiedHeatmap,
                            today = today,
                            selectedDomain = selectedHeatmapDomain,
                            onSelectDomain = { selectedHeatmapDomain = it },
                            selectedDate = selectedHeatmapDate,
                            onSelectDate = { selectedHeatmapDate = if (selectedHeatmapDate == it) null else it },
                            activeDayInfo = activeDayInfo,
                            onClearSelectedDate = { selectedHeatmapDate = null }
                        )
                    }
                }

                item(key = "insights_targets_and_compounding") {
                    val targetProjections = deepTargetProjections ?: return@item
                    Column(verticalArrangement = Arrangement.spacedBy(style.listSpacing)) {
                        TargetVelocityProjectionsCard(projections = targetProjections)
                        CompoundingCurvesCard(appState = appState)
                    }
                }

                item(key = "insights_cross_domain_correlations") {
                    val correlations = remember(appState, today) {
                        CrossHubSynergyEngine.computeCrossDomainCorrelations(appState, today)
                    }
                    SanctuarySectionCard(title = "CROSS-DOMAIN PATTERNS & CORRELATIONS") {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            correlations.forEach { cor ->
                                CairnSunkenBox(
                                    borderColor = if (cor.isPositive) style.ok.copy(alpha = 0.4f) else style.warn.copy(alpha = 0.45f),
                                    contentPadding = PaddingValues(12.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = cor.title,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = style.text,
                                            modifier = Modifier.weight(1f).padding(end = 8.dp)
                                        )
                                        CairnTagBadge(text = cor.metricBadge, isEmber = cor.isPositive)
                                    }
                                    Text(
                                        text = cor.summary,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = style.text2
                                    )
                                }
                            }
                        }
                    }
                }

                item(key = "insights_mood_and_friction") {
                    val weeklyInsights = remember(appState) { AnalyticsAndReviewEngine.computeWeeklyInsights(appState) }
                    val analytics = remember(appState) { AnalyticsAndReviewEngine.computeAnalytics(appState) }
                    val friction = remember(appState.frictionLogs) {
                        AnalyticsAndReviewEngine.analyzeFrictionPatterns(appState.frictionLogs.orEmpty())
                    }
                    SanctuarySectionCard(
                        title = if (chartPresentation == "density") "7-Day Momentum & Signals" else "Habits & Mood Trends",
                        subtitle = "How daily habits relate to mood and gentle friction patterns.",
                        categoryKey = "health",
                        icon = CairnIcons.Smile
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            MetricMiniPill("Weekly XP", "+${weeklyInsights.totalXp}", Modifier.weight(1f), categoryKey = "joy", icon = CairnIcons.Sparkles)
                            MetricMiniPill("Completions", "${weeklyInsights.totalCompletions}", Modifier.weight(1f), categoryKey = "health", icon = CairnIcons.CheckCircle2)
                            MetricMiniPill("Mood", "${weeklyInsights.dominantMoodEmoji} ${weeklyInsights.averageMood}", Modifier.weight(1f), categoryKey = "relationships", icon = CairnIcons.Smile)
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
                        CairnEditorialDivider()
                        Text(
                            "Friction: ${friction.totalLogs} logs (${friction.snoozeCount} snoozes · ${friction.missCount} misses) · ${friction.recommendation}",
                            style = MaterialTheme.typography.labelSmall,
                            color = style.text2
                        )
                        if (friction.breakdown.isNotEmpty()) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                MetricMiniPill("Top Blocker", friction.topReason?.label ?: "—", Modifier.weight(1f))
                                MetricMiniPill("Peak Window", friction.peakWindowLabel, Modifier.weight(1f))
                            }
                        }
                    }
                }

                item(key = "insights_whole_life_nourishment") {
                    val sdtPulse = remember(appState, today) {
                        SanctuaryDepthEngine.computeSdtNourishmentPulse(appState, today)
                    }
                    val strengths = remember(appState) {
                        SanctuaryDepthEngine.computeStrengthMirror(appState)
                    }
                    val careCorrelations = remember(appState) {
                        SanctuaryDepthEngine.computeCareCorrelations(appState)
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(style.listSpacing)) {
                        SdtNourishmentCard(
                            pulse = sdtPulse,
                            onRefillNeed = { needId ->
                                when (needId) {
                                    "autonomy" -> viewModel.openLifeToolkit(ToolkitTab.RESET)
                                    "competence" -> onNavigate(SanctuaryRoute.TIME_BLOCK)
                                    else -> {
                                        val targetContact = SelfCarePsychologyEngine.computeLifeEcosystemGraph(appState, today).primaryDuePerson
                                            ?: appState.relationshipContacts.firstOrNull()
                                        if (targetContact != null) {
                                            viewModel.openWarmConnectionSheet(targetContact.id)
                                        } else {
                                            viewModel.openLifeToolkit(ToolkitTab.BOUNDARIES)
                                        }
                                    }
                                }
                            }
                        )
                        CareCorrelationsCard(insights = careCorrelations)
                        StrengthMirrorCard(strengths = strengths)
                    }
                }

                item(key = "insights_becoming_evidence") {
                    val becomingSummary = remember(appState, horizonDays, today) {
                        BecomingEngine.computeInsightsSummary(appState, windowDays = horizonDays, todayStr = today)
                    }
                    SanctuarySectionCard(
                        title = "BECOMING PRACTICE REVIEW (${horizonDays}d)",
                        actionLabel = "Open Studio",
                        onAction = {
                            viewModel.selectGrowthHub(GrowthHub.STUDIO)
                            onNavigate(SanctuaryRoute.GROWTH)
                        }
                    ) {
                        if (becomingSummary.activePathwaysCount == 0 && becomingSummary.pausedPathwaysCount == 0 && becomingSummary.completionsInWindow == 0 && becomingSummary.adaptationsInWindow == 0) {
                            Text(
                                text = "No Becoming pathways logged yet. Create a flexible direction & small practices inside Growth -> Transformation Studio.",
                                style = MaterialTheme.typography.bodySmall,
                                color = style.text2
                            )
                        } else {
                            becomingSummary.overloadNotice?.let { notice ->
                                CairnSunkenBox(borderColor = style.warnSoft) {
                                    Text(
                                        text = notice,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = style.text2
                                    )
                                }
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                MetricMiniPill("Completed", "${becomingSummary.completionsInWindow}", Modifier.weight(1f), categoryKey = "health", icon = CairnIcons.CheckCircle2)
                                MetricMiniPill("Adapted", "${becomingSummary.adaptationsInWindow}", Modifier.weight(1f), categoryKey = "rest", icon = CairnIcons.Wind)
                                MetricMiniPill("Returns", "${becomingSummary.returnsAfterMissInWindow}", Modifier.weight(1f), categoryKey = "joy", icon = CairnIcons.Sparkles)
                                MetricMiniPill("Blocks", "${becomingSummary.completedBlocksInWindow}/${becomingSummary.scheduledBlocksInWindow}", Modifier.weight(1f), categoryKey = "deep-work", icon = CairnIcons.Clock)
                            }
                            Text(
                                text = "Fit: ${becomingSummary.fitUsefulCount} helpful · ${becomingSummary.fitNeutralCount} neutral · ${becomingSummary.fitUnhelpfulCount} heavy · ${becomingSummary.fitUnsureCount} unsure · ${becomingSummary.pausedPathwaysCount} paused (zero shame) · ${becomingSummary.recentRevisionsCount} revisions",
                                style = MaterialTheme.typography.labelSmall,
                                color = style.text2
                            )
                            val activeBuckets = becomingSummary.contextBreakdown.filter { it.completedOrAdaptedCount > 0 || it.notTodayCount > 0 }
                            if (activeBuckets.isNotEmpty()) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    becomingSummary.contextBreakdown.forEach { bucket ->
                                        MetricMiniPill(
                                            bucket.label,
                                            "${bucket.completedOrAdaptedCount} done",
                                            Modifier.weight(1f)
                                        )
                                    }
                                }
                                Text(
                                    text = "Descriptive time-of-day counts only — use these as gentle context clues, not verdicts or causes.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = style.text3
                                )
                            }
                            if (becomingSummary.sizeBreakdown.isNotEmpty()) {
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    becomingSummary.sizeBreakdown.forEach { (sz, count) ->
                                        CairnTagBadge(text = "$sz ($count)", isEmber = sz == "minimum" || sz == "plan_b")
                                    }
                                }
                            }
                            if (becomingSummary.topFrictionTags.isNotEmpty()) {
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    becomingSummary.topFrictionTags.forEach { (tag, count) ->
                                        CairnTagBadge(text = "Friction: $tag ($count)", isEmber = false)
                                    }
                                }
                            }
                            if (becomingSummary.domainLoadList.isNotEmpty()) {
                                becomingSummary.domainLoadList.take(4).forEach { dom ->
                                    Text(
                                        text = "${dom.domainName}: ${dom.practiceCount} practices · ${dom.recentCompletedOrAdapted} practiced/adapted",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily),
                                        color = style.text2
                                    )
                                }
                            }
                        }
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

            // TAB 5: THEMES & UI
            "themes" -> {
                item(key = "insights_themes_tab") {
                    ThemePersonalizationPanel(
                        viewModel = viewModel,
                        isDarkMode = appState.isDarkMode
                    )
                }
            }

            // TAB 6: BACKUPS
            "backups" -> {
                item(key = "insights_backups_tab") {
                    DataSafeguardsPanel(viewModel = viewModel)
                }
            }
        }

        // Phase 6 Tier-3 Error-Isolated Insights Tool Slot
        if (insightsSlotContributions.isNotEmpty()) {
            item(key = "insights_plugin_slot") {
                BoundIsolatedHostSlotSection(
                    slotId = PluginSlotId.INSIGHTS_TOOL.id,
                    contributions = insightsSlotContributions,
                    viewModel = viewModel,
                    onNavigate = onNavigate
                )
            }
        }
    }
}

@Composable
private fun MatrixDomainGridCard(
    title: String,
    domainIcon: ImageVector,
    maxLabel: String,
    values: List<Triple<String, String, Int>>,
    onSelectDate: (String) -> Unit
) {
    val style = LocalSanctuaryStyle.current
    CairnCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f).padding(end = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(domainIcon, contentDescription = null, tint = style.ember, modifier = Modifier.size(16.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = style.text2,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.semantics { heading() }
                )
            }
            CairnTagBadge(text = "Max: $maxLabel")
        }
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
                                .heightIn(min = 48.dp)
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
private fun Comparative7d30dGridCard(summary: ComparativeAnalyticsSummary) {
    val style = LocalSanctuaryStyle.current
    val items = listOf(
        Triple("Focus Hours", String.format(java.util.Locale.US, "%.1fh", summary.period7d.focusMinutes / 60.0), String.format(java.util.Locale.US, "%.1fh", summary.period30d.focusMinutes / 4.28 / 60.0) to summary.deltas.focusTimePercent),
        Triple("Habit Checks", "${summary.period7d.habitCompletions}", "${(summary.period30d.habitCompletions / 4.28).roundToInt()}" to summary.deltas.habitsPercent),
        Triple("Tasks Cleared", "${summary.period7d.tasksCompleted}", "${(summary.period30d.tasksCompleted / 4.28).roundToInt()}" to summary.deltas.tasksPercent),
        Triple("Avg Mood", String.format(java.util.Locale.US, "%.1f/4", summary.period7d.avgMood), String.format(java.util.Locale.US, "%.1f/4", summary.period30d.avgMood) to (summary.deltas.moodDelta * 25.0).roundToInt())
    )
    SanctuarySectionCard(title = "7-DAY VS 30-DAY SUMMARY") {
        items.chunked(2).forEach { pair ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                pair.forEach { (title, v7, avgAndDelta) ->
                    val (avg30, delta) = avgAndDelta
                    val sign = if (delta >= 0) "+" else ""
                    CairnSunkenBox(modifier = Modifier.weight(1f), contentPadding = PaddingValues(10.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(title, style = MaterialTheme.typography.labelSmall, color = style.text2, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("$sign$delta%", style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily), fontWeight = FontWeight.SemiBold, color = if (delta >= 0) style.emberText else style.text2)
                        }
                        Text("7D: $v7 · 30D wk: $avg30", style = MaterialTheme.typography.labelMedium.copy(fontFamily = CairnMonoFamily), fontWeight = FontWeight.SemiBold, color = style.text)
                    }
                }
            }
        }
    }
}

@Composable
private fun CategoryDonutChartCard(
    slices: List<CategoryAllocationSlice>,
    selectedIndex: Int,
    onSelectSlice: (Int) -> Unit
) {
    val style = LocalSanctuaryStyle.current
    val totalMinutes = slices.sumOf { it.minutes }
    val safeIdx = selectedIndex.coerceIn(0, (slices.size - 1).coerceAtLeast(0))
    val active = slices.getOrNull(safeIdx)

    SanctuarySectionCard(title = "CATEGORY ALLOCATION") {
        if (slices.isEmpty()) {
            CairnSunkenBox {
                Text("Schedule time blocks to inspect your focus breakdown across Work, Learning, Body, and Recovery.", style = MaterialTheme.typography.bodySmall, color = style.text2)
            }
        } else {
            Box(modifier = Modifier.fillMaxWidth().height(180.dp), contentAlignment = Alignment.Center) {
                Canvas(
                    modifier = Modifier
                        .size(164.dp)
                        .semantics { contentDescription = "Category allocation donut chart totaling $totalMinutes minutes" }
                ) {
                    val strokeW = 22.dp.toPx()
                    drawCircle(color = style.surfaceSunken, style = Stroke(width = strokeW))
                    var startAngle = -90f
                    slices.forEachIndexed { idx, s ->
                        val sweep = (s.minutes.toFloat() / totalMinutes.coerceAtLeast(1)) * 360f
                        val col = resolveSemanticChartColor(s.color, style)
                        drawArc(
                            color = col,
                            startAngle = startAngle,
                            sweepAngle = sweep.coerceAtLeast(2f),
                            useCenter = false,
                            style = Stroke(width = if (idx == safeIdx) strokeW + 4f else strokeW)
                        )
                        startAngle += sweep
                    }
                }
                if (active != null) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(active.label, style = MaterialTheme.typography.labelSmall, color = style.text2, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("${active.percentage}%", style = MaterialTheme.typography.titleMedium.copy(fontFamily = CairnMonoFamily), fontWeight = FontWeight.SemiBold, color = style.text)
                        Text("${active.minutes / 60}h ${active.minutes % 60}m", style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily), color = style.emberText)
                    }
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                slices.forEachIndexed { idx, s ->
                    val dotCol = resolveSemanticChartColor(s.color, style)
                    Surface(
                        shape = RoundedCornerShape(style.smallCorner),
                        color = if (idx == safeIdx) style.surfaceRaised else style.surfaceSunken,
                        border = BorderStroke(1.dp, if (idx == safeIdx) style.ember else style.line),
                        tonalElevation = 0.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(style.smallCorner))
                            .clickable { onSelectSlice(idx) }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(dotCol))
                                Text(s.label, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium, color = style.text)
                            }
                            Text(
                                "${s.minutes / 60}h ${s.minutes % 60}m · ${s.percentage}%",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily),
                                color = style.text2
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EnergyDistributionBarCard(breakdown: List<EnergyAllocationBreakdown>) {
    val style = LocalSanctuaryStyle.current
    val hasAny = breakdown.any { it.percentage > 0 }
    SanctuarySectionCard(title = "ENERGY & COGNITIVE CAPACITY") {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(14.dp)
                .semantics { contentDescription = "Energy workload distribution across flow, steady, light, and recovery tiers." }
        ) {
            drawRoundRect(style.surfaceSunken, Offset.Zero, size, CornerRadius(4.dp.toPx(), 4.dp.toPx()))
            if (hasAny) {
                var offsetX = 0f
                breakdown.filter { it.percentage > 0 }.forEach { tier ->
                    val segW = (tier.percentage / 100f) * size.width
                    val col = resolveSemanticChartColor(tier.color, style)
                    drawRect(col, topLeft = Offset(offsetX, 0f), size = Size(segW, size.height))
                    offsetX += segW
                }
            }
        }
        breakdown.chunked(2).forEach { pair ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                pair.forEach { tier ->
                    val col = resolveSemanticChartColor(tier.color, style)
                    CairnSunkenBox(modifier = Modifier.weight(1f), contentPadding = PaddingValues(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(col))
                            Text(tier.label.substringBefore("/").trim(), style = MaterialTheme.typography.labelSmall, color = style.text2, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${tier.percentage}%", style = MaterialTheme.typography.titleSmall.copy(fontFamily = CairnMonoFamily), fontWeight = FontWeight.SemiBold, color = style.text)
                            Text("${tier.totalMinutes / 60}h", style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily), color = style.text2)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HabitMoodTrendChartCard(
    points: List<HabitMoodTrendPoint>,
    selectedDate: String?,
    onSelectDate: (String) -> Unit
) {
    val style = LocalSanctuaryStyle.current
    val trendPath = remember { Path() }
    val maxHabits = max(6, points.maxOfOrNull { it.habitsCompleted } ?: 6)

    SanctuarySectionCard(title = "HABIT CONSISTENCY & MOOD CORRELATION") {
        Text("Daily habit check-ins charted alongside evening reflection mood", style = MaterialTheme.typography.labelSmall, color = style.text2)
        if (points.isNotEmpty()) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(110.dp)
                    .semantics { contentDescription = "Habit consistency and mood correlation line chart across ${points.size} days" }
            ) {
                val padX = 12.dp.toPx()
                val padY = 12.dp.toPx()
                val innerW = (size.width - padX * 2f).coerceAtLeast(1f)
                val innerH = (size.height - padY * 2f).coerceAtLeast(1f)
                val dx = innerW / max(1, points.size - 1)

                drawLine(style.line, Offset(padX, size.height - padY), Offset(size.width - padX, size.height - padY), strokeWidth = 1.5f)
                trendPath.reset()
                points.forEachIndexed { idx, p ->
                    val x = padX + idx * dx
                    val y = size.height - padY - (p.habitsCompleted.toFloat() / maxHabits) * innerH
                    if (idx == 0) trendPath.moveTo(x, y) else trendPath.lineTo(x, y)
                }
                drawPath(
                    trendPath,
                    color = style.primary,
                    style = Stroke(width = 2.4f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
                points.forEachIndexed { idx, p ->
                    val x = padX + idx * dx
                    val y = size.height - padY - (p.habitsCompleted.toFloat() / maxHabits) * innerH
                    drawCircle(color = style.surface, radius = 4f, center = Offset(x, y))
                    drawCircle(color = style.primary, radius = 3.5f, center = Offset(x, y), style = Stroke(width = 2f))
                    p.moodRating?.let { m ->
                        val my = size.height - padY - (m.toFloat() / 4f) * innerH
                        drawCircle(color = style.ember, radius = 4f, center = Offset(x, my))
                    }
                }
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                points.filter { it.habitsCompleted > 0 || it.moodRating != null }.takeLast(7).forEach { pt ->
                    CairnSelectChip(
                        label = pt.dayLabel,
                        selected = selectedDate == pt.date,
                        onClick = { onSelectDate(pt.date) }
                    )
                }
            }
            val match = points.firstOrNull { it.date == selectedDate }
            if (match != null) {
                CairnSunkenBox(borderColor = style.ember.copy(alpha = 0.45f)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${match.dayLabel} (${match.date})", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium, color = style.text)
                        Text(
                            "${match.habitsCompleted} habits · ${match.moodRating?.let { "Mood $it/4" } ?: "No mood log"}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily),
                            color = style.emberText
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DomainEvidenceBreakdownCard(
    appState: com.selfcarehero.nativeapp.domain.AppState,
    windowStart: String,
    today: String,
    radar5: com.selfcarehero.nativeapp.domain.MultiAxisRadarData
) {
    val style = LocalSanctuaryStyle.current
    val reading = appState.readingSessions.filter { it.date in windowStart..today }
    val courses = appState.courseSessions.orEmpty().filter { it.date in windowStart..today }
    val workouts = appState.workoutSessions.filter { it.date in windowStart..today }
    val deeds = appState.impactDeeds.filter { it.date in windowStart..today }
    val acts = appState.activityRecords.filter { it.date in windowStart..today }
    val learnSummary = buildString {
        append("${reading.sumOf { it.pagesRead }}p read")
        if (courses.isNotEmpty()) {
            append(" · ${courses.size} course logs (${courses.sumOf { it.durationMinutes }}m)")
        } else {
            append(" · ${reading.size} sessions")
        }
    }
    val cards = listOf(
        Triple("Learn & Wisdom", learnSummary, radar5.dimensions.firstOrNull { it.key == "learn" }?.score ?: 0),
        Triple("Build & Deep Flow", "${appState.measurableTargets.count { it.status == "active" }} targets · ${acts.size} logs", radar5.dimensions.firstOrNull { it.key == "build" }?.score ?: 0),
        Triple("Body & Vitality", "${workouts.size} workouts · ${workouts.sumOf { it.durationMinutes }}m", radar5.dimensions.firstOrNull { it.key == "body" }?.score ?: 0),
        Triple("Care & Virtues", "${deeds.size} deeds · ${appState.relationshipContacts.orEmpty().size} contacts", radar5.dimensions.firstOrNull { it.key == "care" }?.score ?: 0)
    )
    SanctuarySectionCard(title = "DOMAIN EVIDENCE BREAKDOWN") {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Session evidence feeding 5-pillar equilibrium", style = MaterialTheme.typography.labelSmall, color = style.text2)
            Text("${radar5.overallSymmetryScore}% Symmetry", style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily), fontWeight = FontWeight.SemiBold, color = style.emberText)
        }
        cards.chunked(2).forEach { pair ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                pair.forEach { (label, meta, score) ->
                    CairnSunkenBox(modifier = Modifier.weight(1f), contentPadding = PaddingValues(10.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = style.text, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                            Text("$score%", style = MaterialTheme.typography.labelMedium.copy(fontFamily = CairnMonoFamily), fontWeight = FontWeight.Bold, color = style.emberText)
                        }
                        Text(meta, style = MaterialTheme.typography.labelSmall, color = style.text2, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Unified14WeekHeatmapCard(
    days: List<UnifiedHeatmapDay>,
    today: String,
    selectedDomain: String,
    onSelectDomain: (String) -> Unit,
    selectedDate: String?,
    onSelectDate: (String) -> Unit,
    activeDayInfo: UnifiedHeatmapDay?,
    onClearSelectedDate: () -> Unit
) {
    val style = LocalSanctuaryStyle.current
    val weeks = remember(days) { days.chunked(7) }
    val domains = remember {
        listOf(
            "all" to "All",
            "workout" to "Workouts",
            "reading" to "Reading",
            "digital" to "Digital",
            "impact" to "Impact",
            "habit" to "Habits"
        )
    }

    SanctuarySectionCard(title = "14-WEEK UNIFIED CONTRIBUTION HEATMAP") {
        Text("Rolling 98-day cross-domain density. Tap any square to inspect day logs.", style = MaterialTheme.typography.labelSmall, color = style.text2)
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            domains.forEach { (id, label) ->
                CairnSelectChip(
                    label = label,
                    selected = selectedDomain == id,
                    onClick = { onSelectDomain(id) }
                )
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            weeks.forEach { week ->
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    week.forEach { day ->
                        val isSel = selectedDate == day.date
                        val isToday = day.date == today
                        val bg = style.heatColor(day.intensity)
                        Box(
                            modifier = Modifier
                                .size(18.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(bg)
                                .border(
                                    width = if (isSel || isToday) 1.5.dp else 1.dp,
                                    color = if (isSel) style.primary else if (isToday) style.ember else style.line,
                                    shape = RoundedCornerShape(3.dp)
                                )
                                .clickable { onSelectDate(day.date) }
                                .semantics {
                                    contentDescription = "${day.date}: ${day.count} activities"
                                }
                        )
                    }
                }
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("98 Days Rolling History", style = MaterialTheme.typography.labelSmall, color = style.text3)
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Less", style = MaterialTheme.typography.labelSmall, color = style.text3)
                (0..4).forEach { s ->
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(style.heatColor(s))
                            .border(1.dp, style.line, RoundedCornerShape(2.dp))
                    )
                }
                Text("More", style = MaterialTheme.typography.labelSmall, color = style.text3)
            }
        }
        if (activeDayInfo != null) {
            CairnSunkenBox(borderColor = style.ember.copy(alpha = 0.5f)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("${DateTimeUtils.getDayLabel(activeDayInfo.date)} (${activeDayInfo.date})", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = style.text)
                    CairnSecondaryButton(onClick = onClearSelectedDate, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)) {
                        Text("Close", style = MaterialTheme.typography.labelSmall)
                    }
                }
                Text(
                    "${activeDayInfo.details.workouts} workouts · ${activeDayInfo.details.readingPages} pages · ${activeDayInfo.details.digitalMins}m digital · ${activeDayInfo.details.impactDeeds} deeds · ${activeDayInfo.details.habits} habits · Mood ${activeDayInfo.details.mood ?: "—"}",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily),
                    color = style.emberText
                )
            }
        }
    }
}

@Composable
private fun TargetVelocityProjectionsCard(projections: List<TargetProjection>) {
    val style = LocalSanctuaryStyle.current
    SanctuarySectionCard(title = "TARGET VELOCITY & PROJECTIONS") {
        if (projections.isEmpty()) {
            Text("Create measurable targets in Growth to view velocity forecasts.", style = MaterialTheme.typography.bodySmall, color = style.text2)
        } else {
            projections.forEach { proj ->
                CairnSunkenBox(contentPadding = PaddingValues(12.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text("${proj.target.icon} ${proj.target.title}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = style.text)
                            Text(
                                "${proj.target.currentProgress} / ${proj.target.targetValue} ${proj.target.unit} (${proj.percent}%)",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily),
                                color = style.text2
                            )
                        }
                        CairnTagBadge(text = if (proj.isOnTrack) "On Track" else "Needs Focus", isEmber = !proj.isOnTrack)
                    }
                    val frac = (proj.percent / 100f).coerceIn(0f, 1f)
                    Canvas(modifier = Modifier.fillMaxWidth().height(5.dp)) {
                        drawRoundRect(style.surface, Offset.Zero, size, CornerRadius(3f, 3f))
                        if (frac > 0f) {
                            drawRoundRect(style.primary, Offset.Zero, Size(size.width * frac, size.height), CornerRadius(3f, 3f))
                        }
                    }
                    Text(
                        "+${proj.dailyVelocity} ${proj.target.unit}/d · Remaining: ${proj.remaining} · Forecast: ${proj.projectedDateStr}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily),
                        color = style.text2
                    )
                }
            }
        }
    }
}

@Composable
private fun CompoundingCurvesCard(appState: com.selfcarehero.nativeapp.domain.AppState) {
    val style = LocalSanctuaryStyle.current
    val metrics = appState.compoundingMetrics.orEmpty()
    val goalsById = remember(appState.connectedGoals) {
        appState.connectedGoals.orEmpty().associateBy { it.id }
    }
    SanctuarySectionCard(title = "CUMULATIVE COMPOUNDING CURVES (${metrics.size})") {
        if (metrics.isEmpty()) {
            Text("Define compounding horizon metrics inside Life Systems to track long-term curves.", style = MaterialTheme.typography.bodySmall, color = style.text2)
        } else {
            metrics.forEach { m ->
                val curvePath = remember(m.id) { Path() }
                val goalTitle = goalsById[m.goalId]?.title ?: "Compounding Metric"
                val totalDelta = (m.targetValue - m.baselineValue).takeIf { it > 0.0 } ?: 1.0
                val pct = (((m.currentValue - m.baselineValue) / totalDelta) * 100.0).roundToInt().coerceIn(0, 100)
                CairnSunkenBox(contentPadding = PaddingValues(12.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(goalTitle, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = style.text)
                            Text("Base ${m.baselineValue} -> Current ${m.currentValue} / ${m.targetValue} ${m.unit}", style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily), color = style.text2)
                        }
                        Text("$pct%", style = MaterialTheme.typography.labelMedium.copy(fontFamily = CairnMonoFamily), fontWeight = FontWeight.Bold, color = style.emberText)
                    }
                    val pts = m.cumulativeHistory.map { it.value }.ifEmpty { listOf(m.baselineValue, m.currentValue) }
                    val minVal = pts.minOrNull() ?: 0.0
                    val maxVal = max(minVal + 1.0, pts.maxOrNull() ?: (minVal + 1.0))
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(42.dp)
                            .semantics { contentDescription = "$goalTitle compounding curve at $pct percent" }
                    ) {
                        curvePath.reset()
                        val dx = size.width / max(1, pts.size - 1)
                        pts.forEachIndexed { idx, v ->
                            val x = idx * dx
                            val y = size.height - (((v - minVal) / (maxVal - minVal)).toFloat().coerceIn(0f, 1f) * (size.height - 8f)) - 4f
                            if (idx == 0) curvePath.moveTo(x, y) else curvePath.lineTo(x, y)
                        }
                        drawPath(curvePath, color = style.ember, style = Stroke(width = 2.2f, cap = StrokeCap.Round))
                    }
                }
            }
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WeeklyQuestsAndContractsCard(
    appState: com.selfcarehero.nativeapp.domain.AppState,
    viewModel: SanctuaryViewModel
) {
    val style = LocalSanctuaryStyle.current
    var showCreateContract by rememberSaveable { mutableStateOf(false) }
    var confirmCancelContractId by remember { mutableStateOf<String?>(null) }
    val quests = appState.weeklyQuests
    val contracts = appState.habitContracts
    val habits = remember(appState.nodes) {
        appState.nodes.filter { it.p != "0" && it.isArchived != true && it.k == "check" }
    }

    Column(verticalArrangement = Arrangement.spacedBy(style.listSpacing)) {
        SanctuarySectionCard(
            title = "WEEKLY QUESTS (${quests.count { !it.isClaimed }} OPEN)",
            actionLabel = "Reward Store",
            onAction = { viewModel.setRewardStoreOpen(true) }
        ) {
            if (quests.isEmpty()) {
                Text("Complete habits, focus sprints, workouts, or reflections to advance weekly quests.", style = MaterialTheme.typography.bodySmall, color = style.text2)
            } else {
                quests.forEach { q ->
                    val frac = (q.currentProgress.toFloat() / q.targetCount.coerceAtLeast(1)).coerceIn(0f, 1f)
                    CairnSunkenBox(
                        contentPadding = PaddingValues(12.dp),
                        borderColor = if (q.isCompleted && !q.isClaimed) style.ember.copy(alpha = 0.45f) else style.line
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(CairnIcons.forEmojiOrKey(q.icon), contentDescription = null, tint = style.emberText, modifier = Modifier.size(15.dp))
                                    Text(q.title, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = style.text)
                                }
                                Text(q.description, style = MaterialTheme.typography.labelSmall, color = style.text2)
                                Text(
                                    text = "${q.currentProgress}/${q.targetCount} · +${q.rewardXp} XP · +${q.rewardCoins} 🪙",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily),
                                    color = style.emberText
                                )
                            }
                            when {
                                q.isClaimed -> CairnTagBadge(text = "Claimed")
                                q.isCompleted -> CairnPrimaryButton(
                                    onClick = { viewModel.claimWeeklyQuest(q.id) },
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                ) { Text("Claim", style = MaterialTheme.typography.labelSmall) }
                                else -> CairnTagBadge(text = "${q.currentProgress}/${q.targetCount}")
                            }
                        }
                        Canvas(modifier = Modifier.fillMaxWidth().height(4.dp)) {
                            drawRoundRect(style.surface, Offset.Zero, size, CornerRadius(3f, 3f))
                            if (frac > 0f) {
                                drawRoundRect(if (q.isCompleted) style.ok else style.primary, Offset.Zero, Size(size.width * frac, size.height), CornerRadius(3f, 3f))
                            }
                        }
                    }
                }
            }
        }

        SanctuarySectionCard(
            title = "HABIT COMMITMENT VAULT (${appState.penaltyVaultCoins} STAKED)",
            actionLabel = "+ New Contract",
            onAction = { showCreateContract = true }
        ) {
            Text(
                text = "Lock coins behind a steady practice streak. Rest-Day Shields and 1 grace day protect genuine recovery.",
                style = MaterialTheme.typography.bodySmall,
                color = style.text2
            )
            if (contracts.isEmpty()) {
                CairnSunkenBox {
                    Text(
                        text = "No active commitment contracts. Tap + New Contract to back a daily practice with coins.",
                        style = MaterialTheme.typography.bodySmall,
                        color = style.text2
                    )
                }
            } else {
                contracts.forEach { hc ->
                    val frac = (hc.daysCompleted.toFloat() / hc.targetDays.coerceAtLeast(1)).coerceIn(0f, 1f)
                    CairnSunkenBox(
                        contentPadding = PaddingValues(12.dp),
                        borderColor = if (hc.status == "won") style.ok.copy(alpha = 0.45f) else style.line
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(hc.targetHabitName, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = style.text)
                                Text(
                                    text = "${hc.daysCompleted}/${hc.targetDays} days · ${hc.stakedCoins} 🪙 staked -> ${hc.multiplierReward}x",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily),
                                    color = style.text2
                                )
                            }
                            CairnTagBadge(
                                text = hc.status.uppercase(),
                                isEmber = hc.status == "active"
                            )
                        }
                        Canvas(modifier = Modifier.fillMaxWidth().height(4.dp)) {
                            drawRoundRect(style.surface, Offset.Zero, size, CornerRadius(3f, 3f))
                            if (frac > 0f) {
                                drawRoundRect(if (hc.status == "won") style.ok else style.ember, Offset.Zero, Size(size.width * frac, size.height), CornerRadius(3f, 3f))
                            }
                        }
                        if (hc.status == "active") {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                if (confirmCancelContractId == hc.id) {
                                    CairnSecondaryButton(
                                        onClick = {
                                            viewModel.cancelHabitContract(hc.id)
                                            confirmCancelContractId = null
                                        },
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                    ) {
                                        Text("Confirm 50% Refund", style = MaterialTheme.typography.labelSmall, color = style.danger)
                                    }
                                } else {
                                    CairnSecondaryButton(
                                        onClick = { confirmCancelContractId = hc.id },
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                    ) {
                                        Text("End Early (50%)", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateContract) {
        var selectedHabitId by rememberSaveable { mutableStateOf(habits.firstOrNull()?.id ?: "") }
        var targetDays by rememberSaveable { mutableIntStateOf(7) }
        var stakeCoins by rememberSaveable { mutableIntStateOf(10) }
        var validationError by rememberSaveable { mutableStateOf<String?>(null) }

        Dialog(onDismissRequest = { showCreateContract = false }) {
            Surface(
                shape = RoundedCornerShape(style.cardCorner),
                color = style.surfaceRaised,
                border = BorderStroke(1.dp, style.lineStrong),
                tonalElevation = 0.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .imePadding()
                        .padding(18.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "New Habit Contract",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = style.text,
                        modifier = Modifier.semantics { heading() }
                    )
                    Text(
                        text = "Available balance: ${appState.coins} coins. Completing the streak pays out the multiplier.",
                        style = MaterialTheme.typography.bodySmall,
                        color = style.text2
                    )
                    Text("Select practice", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = style.text2)
                    if (habits.isEmpty()) {
                        Text("Add a checkable daily practice first.", style = MaterialTheme.typography.bodySmall, color = style.danger)
                    } else {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            habits.take(10).forEach { h ->
                                CairnSelectChip(
                                    label = h.n,
                                    selected = selectedHabitId == h.id,
                                    isEmberHighlight = true,
                                    onClick = {
                                        selectedHabitId = h.id
                                        validationError = null
                                    }
                                )
                            }
                        }
                    }
                    Text("Commitment window", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = style.text2)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(7 to "7d (1.5x)", 14 to "14d (1.75x)", 21 to "21d (2x)").forEach { (days, label) ->
                            CairnSelectChip(
                                label = label,
                                selected = targetDays == days,
                                onClick = { targetDays = days },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    Text("Coin stake", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = style.text2)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(5, 10, 25).forEach { amt ->
                            CairnSelectChip(
                                label = "$amt coins",
                                selected = stakeCoins == amt,
                                onClick = {
                                    stakeCoins = amt
                                    validationError = null
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    validationError?.let { err ->
                        Text(err, style = MaterialTheme.typography.labelSmall, color = style.danger)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CairnSecondaryButton(onClick = { showCreateContract = false }, modifier = Modifier.weight(1f)) {
                            Text("Cancel")
                        }
                        CairnPrimaryButton(
                            onClick = {
                                when {
                                    selectedHabitId.isBlank() -> validationError = "Select a practice first"
                                    appState.coins < stakeCoins -> validationError = "Need ${stakeCoins - appState.coins} more coins"
                                    else -> {
                                        viewModel.createHabitContract(selectedHabitId, targetDays, stakeCoins)
                                        showCreateContract = false
                                    }
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text("Lock Stake") }
                    }
                }
            }
        }
    }
}
