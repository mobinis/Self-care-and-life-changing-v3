package com.selfcarehero.nativeapp.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.selfcarehero.nativeapp.domain.AnalyticsAndReviewEngine
import com.selfcarehero.nativeapp.domain.BecomingEngine
import com.selfcarehero.nativeapp.domain.DateTimeUtils
import com.selfcarehero.nativeapp.domain.SelfCarePsychologyEngine
import com.selfcarehero.nativeapp.domain.ToolkitTab
import com.selfcarehero.nativeapp.ui.SanctuaryViewModel
import com.selfcarehero.nativeapp.ui.components.CairnCard
import com.selfcarehero.nativeapp.ui.components.CairnDomainTabItem
import com.selfcarehero.nativeapp.ui.components.CairnDomainTabStrip
import com.selfcarehero.nativeapp.ui.components.CairnIcons
import com.selfcarehero.nativeapp.ui.components.CairnPrimaryButton
import com.selfcarehero.nativeapp.ui.components.CairnSecondaryButton
import com.selfcarehero.nativeapp.ui.components.CairnSectionTitle
import com.selfcarehero.nativeapp.ui.components.CairnSelectChip
import com.selfcarehero.nativeapp.ui.components.CairnSlider
import com.selfcarehero.nativeapp.ui.components.CairnStatPill
import com.selfcarehero.nativeapp.ui.components.CairnTagBadge
import com.selfcarehero.nativeapp.ui.components.PinLockGateScreen
import com.selfcarehero.nativeapp.ui.dismissPostUrgeBecomingPrompt
import com.selfcarehero.nativeapp.ui.openLifeToolkit
import com.selfcarehero.nativeapp.ui.openThoughtReframe
import com.selfcarehero.nativeapp.ui.openWarmConnectionSheet
import com.selfcarehero.nativeapp.ui.recordBecomingPracticeAction
import com.selfcarehero.nativeapp.ui.theme.CairnMonoFamily
import com.selfcarehero.nativeapp.ui.theme.LocalSanctuaryStyle
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun UrgeSurfingScreen(
    viewModel: SanctuaryViewModel,
    onOpenBreathPacer: () -> Unit,
    onBack: () -> Unit,
    onNavigateToBecoming: () -> Unit = {},
    onNavigateToReflect: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val style = LocalSanctuaryStyle.current
    val appState by viewModel.appState.collectAsState()
    val prefs by viewModel.prefs.collectAsState()
    val isUnlocked by viewModel.isUnlocked.collectAsState()
    var showPatternPause by rememberSaveable { mutableStateOf(false) }

    if (appState.pinLockEnabled && appState.lockUrges && !isUnlocked) {
        PinLockGateScreen(
            modifier = modifier,
            title = "Urge Surfing",
            subtitle = "Enter your 4-digit PIN to open protected recovery logs",
            storedHash = appState.pinHash,
            lockoutState = com.selfcarehero.nativeapp.domain.PinLockoutState(
                failedAttempts = prefs.pinFailedAttempts,
                lockedUntilEpochMs = prefs.pinLockedUntilEpochMs
            ),
            biometricEnabled = appState.biometricUnlockEnabled == true || prefs.biometricUnlockEnabled,
            onAttemptPin = { viewModel.verifyPinWithRateLimit(it) },
            onUnlocked = { viewModel.markUnlocked() },
            onDismiss = onBack
        )
        return
    }

    var activeSection by rememberSaveable { mutableStateOf("wave") } // wave | log | history
    var secondsLeft by rememberSaveable { mutableIntStateOf(600) }
    var running by rememberSaveable { mutableStateOf(false) }
    var wavePhase by remember { mutableFloatStateOf(0f) }

    var preIntensity by rememberSaveable { mutableIntStateOf(7) }
    var postIntensity by rememberSaveable { mutableIntStateOf(3) }
    var trigger by rememberSaveable { mutableStateOf("Late Evening Screen Trigger") }
    var want by rememberSaveable { mutableStateOf("Compulsive scrolling / snack") }
    var choice by rememberSaveable { mutableStateOf("Box Breathing & herbal tea") }
    var note by rememberSaveable { mutableStateOf("") }
    var selectedSensationsRaw by rememberSaveable { mutableStateOf("Facial Heat / Flush||Restless Limbs") }
    var selectedContextsRaw by rememberSaveable { mutableStateOf("Late Evening||Boredom / Aimless") }
    val selectedSensations = remember(selectedSensationsRaw) {
        selectedSensationsRaw.split("||").filter { it.isNotBlank() }
    }
    val selectedContexts = remember(selectedContextsRaw) {
        selectedContextsRaw.split("||").filter { it.isNotBlank() }
    }
    var showAddAntiGoal by rememberSaveable { mutableStateOf(false) }
    val wavePath = remember { Path() }

    LaunchedEffect(running, style.reducedMotion) {
        if (running && !style.reducedMotion) {
            while (true) {
                delay(32L)
                wavePhase += 0.08f
            }
        }
    }

    LaunchedEffect(running) {
        while (running && secondsLeft > 0) {
            delay(1000L)
            secondsLeft--
        }
        if (running && secondsLeft == 0) {
            running = false
            viewModel.showToast("10-minute wave completed. Log your post-wave intensity.")
        }
    }

    val urgeAnalytics = remember(appState) { AnalyticsAndReviewEngine.computeAnalytics(appState).urgeAnalytics }
    val somaticOptions = listOf("Facial Heat / Flush", "Restless Limbs", "Clenched Jaw", "Chest Tightness", "Shallow Breath", "Stomach Knot", "Racing Thoughts")
    val contextOptions = listOf("Late Evening", "Boredom / Aimless", "Screen Trigger", "Fatigue", "Work Stress", "Social Friction")

    val restPal = style.categoryPalette("rest")
    val healthPal = style.categoryPalette("health")
    val rosePal = style.categoryPalette("relationships")

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(style.bg),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(style.listSpacing)
    ) {
        // Hero Header + 3 Color-Coded Tabs
        item(key = "urge_hero_nav") {
            CairnCard(borderColor = restPal.border) {
                CairnSectionTitle(
                    title = "Mindfulness & Urge Surfing",
                    subtitle = "Notice urges like passing ocean waves — zero shame, calm presence.",
                    categoryKey = "rest",
                    icon = CairnIcons.Waves,
                    trailingActionLabel = "Breath Pacer",
                    onTrailingAction = onOpenBreathPacer
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CairnStatPill(
                        label = "Waves Logged",
                        value = "${urgeAnalytics.totalUrges}",
                        categoryKey = "rest",
                        icon = CairnIcons.Waves,
                        modifier = Modifier.weight(1f)
                    )
                    CairnStatPill(
                        label = "Success Rate",
                        value = "${urgeAnalytics.successRate}%",
                        categoryKey = "health",
                        icon = CairnIcons.Sparkles,
                        modifier = Modifier.weight(1f)
                    )
                    CairnStatPill(
                        label = "Avg Relief",
                        value = "-${urgeAnalytics.avgIntensityDrop}",
                        categoryKey = "joy",
                        icon = CairnIcons.Wind,
                        modifier = Modifier.weight(1f)
                    )
                }
                CairnDomainTabStrip(
                    items = listOf(
                        CairnDomainTabItem(
                            value = "wave",
                            label = "Wave & Breathe",
                            categoryKey = "rest",
                            icon = CairnIcons.Waves
                        ),
                        CairnDomainTabItem(
                            value = "log",
                            label = "Mindful Log",
                            categoryKey = "relationships",
                            icon = CairnIcons.Heart
                        ),
                        CairnDomainTabItem(
                            value = "history",
                            label = "Anti-Goals & Stats",
                            categoryKey = "health",
                            icon = CairnIcons.ShieldCheck,
                            badgeCount = appState.antiGoals.size.takeIf { it > 0 }
                        )
                    ),
                    selectedValue = activeSection,
                    onSelect = { activeSection = it }
                )
            }
        }

        if (activeSection == "wave") {
            // 1. Live Sine Wave + 10:00 Timer + 1-Tap Regulation Strip
            item(key = "urge_wave_timer") {
                val waveColor = restPal.main
                SanctuarySectionCard(
                    title = "Mindful Wave Timer",
                    subtitle = "Most cravings crest and soften within 10 minutes of calm observation.",
                    categoryKey = "rest",
                    icon = CairnIcons.Wind,
                    actionLabel = "Breath Pacer",
                    onAction = onOpenBreathPacer
                ) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(style.smallCorner + 2.dp),
                        color = restPal.soft.copy(alpha = 0.65f),
                        border = BorderStroke(1.dp, restPal.border),
                        tonalElevation = 0.dp
                    ) {
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(96.dp)
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                                .semantics {
                                    contentDescription = "Live urge wave visualizer, %d minutes %02d seconds left".format(java.util.Locale.US, secondsLeft / 60, secondsLeft % 60)
                                }
                        ) {
                            val progress = (600 - secondsLeft) / 600f
                            val amp = (size.height * 0.25f) * (1f + sin(progress * PI.toFloat()))
                            wavePath.reset()
                            val midY = size.height / 2f
                            var x = 0f
                            while (x <= size.width) {
                                val y = midY + sin(x * 0.025f + wavePhase) * amp * cos(wavePhase * 0.35f)
                                if (x == 0f) wavePath.moveTo(x, y) else wavePath.lineTo(x, y)
                                x += 4f
                            }
                            drawPath(
                                path = wavePath,
                                color = waveColor,
                                style = Stroke(width = 5f, cap = StrokeCap.Round)
                            )
                        }
                    }
                    Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "%d:%02d".format(java.util.Locale.US, secondsLeft / 60, secondsLeft % 60),
                            style = MaterialTheme.typography.displaySmall,
                            fontFamily = CairnMonoFamily,
                            fontWeight = FontWeight.SemiBold,
                            color = restPal.ink
                        )
                        Text(
                            text = "Tap Breath Pacer for Cyclic Sigh (2-1-6), Resonance (5-5), or Box (4-4-4-4)",
                            style = MaterialTheme.typography.bodySmall,
                            color = style.text2
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            CairnPrimaryButton(
                                onClick = { running = !running }
                            ) {
                                Icon(
                                    if (running) CairnIcons.Pause else CairnIcons.Play,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(if (running) "Pause Wave" else "Ride The Wave")
                            }
                            CairnSecondaryButton(
                                onClick = { running = false; secondsLeft = 600 }
                            ) {
                                Icon(
                                    CairnIcons.RefreshCw,
                                    contentDescription = "Reset Timer",
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text("Reset")
                            }
                        }
                    }

                    HorizontalDivider(color = style.line)

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CairnSecondaryButton(
                            onClick = onOpenBreathPacer,
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(CairnIcons.Wind, contentDescription = null, tint = restPal.main, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Guided Breathwork", style = MaterialTheme.typography.labelMedium)
                        }
                        CairnSecondaryButton(
                            onClick = { activeSection = "log" },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(CairnIcons.Heart, contentDescription = null, tint = rosePal.main, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Log This Wave", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }

        if (activeSection == "log") {
            // 2. Urge Logger
            item(key = "urge_wave_logger") {
                SanctuarySectionCard(
                    title = "Mindful Wave Logger",
                    subtitle = "Capture body signals and triggers cleanly so patterns become clear.",
                    categoryKey = "relationships",
                    icon = CairnIcons.Heart
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "Pre-Wave: $preIntensity / 10",
                                style = MaterialTheme.typography.labelMedium,
                                fontFamily = CairnMonoFamily,
                                fontWeight = FontWeight.SemiBold,
                                color = style.text
                            )
                            CairnSlider(
                                value = preIntensity.toFloat(),
                                onValueChange = { preIntensity = it.roundToInt() },
                                valueRange = 1f..10f,
                                steps = 8
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "Post-Wave: $postIntensity / 10",
                                style = MaterialTheme.typography.labelMedium,
                                fontFamily = CairnMonoFamily,
                                fontWeight = FontWeight.SemiBold,
                                color = style.text
                            )
                            CairnSlider(
                                value = postIntensity.toFloat(),
                                onValueChange = { postIntensity = it.roundToInt() },
                                valueRange = 0f..10f,
                                steps = 9
                            )
                        }
                    }
                    Text("Body Sensations", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = restPal.ink)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        somaticOptions.forEach { s ->
                            val on = s in selectedSensations
                            CairnSelectChip(
                                label = s,
                                selected = on,
                                onClick = {
                                    val next = if (on) selectedSensations - s else selectedSensations + s
                                    selectedSensationsRaw = next.joinToString("||")
                                },
                                categoryKey = "rest"
                            )
                        }
                    }
                    Text("Context Triggers", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = style.categoryPalette("learning").ink)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        contextOptions.forEach { c ->
                            val on = c in selectedContexts
                            CairnSelectChip(
                                label = c,
                                selected = on,
                                onClick = {
                                    val next = if (on) selectedContexts - c else selectedContexts + c
                                    selectedContextsRaw = next.joinToString("||")
                                },
                                categoryKey = "learning"
                            )
                        }
                    }
                    OutlinedTextField(value = trigger, onValueChange = { trigger = it }, label = { Text("Trigger") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = want, onValueChange = { want = it }, label = { Text("Craving Want") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = choice, onValueChange = { choice = it }, label = { Text("Mindful Replacement") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("Observation Note") }, modifier = Modifier.fillMaxWidth())

                    val duration = (600 - secondsLeft).takeIf { it > 0 } ?: 600
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CairnPrimaryButton(
                            onClick = {
                                viewModel.logUrgeWave(trigger, preIntensity, postIntensity, selectedSensations, selectedContexts, want, choice, note, "SURFED", duration)
                                secondsLeft = 600; running = false
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text("Surfed (+25 XP)", maxLines = 1, overflow = TextOverflow.Ellipsis) }
                        CairnSecondaryButton(
                            onClick = {
                                viewModel.logUrgeWave(trigger, preIntensity, postIntensity, selectedSensations, selectedContexts, want, choice, note, "RESISTED", duration)
                                secondsLeft = 600; running = false
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text("Resisted (+25 XP)", maxLines = 1, overflow = TextOverflow.Ellipsis) }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CairnSecondaryButton(
                            onClick = { viewModel.logUrgeWave(trigger, preIntensity, postIntensity, selectedSensations, selectedContexts, want, choice, note, "PARTIAL_LAPSE", duration) },
                            modifier = Modifier.weight(1f)
                        ) { Text("Partial Lapse", style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                        CairnSecondaryButton(
                            onClick = { viewModel.logUrgeWave(trigger, preIntensity, postIntensity, selectedSensations, selectedContexts, want, choice, note, "FULL_LAPSE", duration) },
                            modifier = Modifier.weight(1f)
                        ) { Text("Full Lapse", style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                    }

                    // Non-shaming synchronized recovery strip connecting to Compassion, Reframe & Relationships
                    val recoveryToday = remember { DateTimeUtils.todayStr() }
                    val warmContact = remember(appState.relationshipContacts, appState.systems, appState.connectedDomains, recoveryToday) {
                        SelfCarePsychologyEngine.computeLifeEcosystemGraph(appState, recoveryToday).primaryDuePerson
                            ?: appState.relationshipContacts.firstOrNull()
                    }
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(style.smallCorner + 2.dp),
                        color = rosePal.soft,
                        border = BorderStroke(1.dp, rosePal.border),
                        tonalElevation = 0.dp
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "After the wave — steady yourself with kindness",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = rosePal.ink
                            )
                            Text(
                                text = "A lapse is data, not a verdict. Repair, reframe, or lean on someone warm.",
                                style = MaterialTheme.typography.labelSmall,
                                color = rosePal.ink.copy(alpha = 0.80f)
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CairnSecondaryButton(
                                    onClick = { viewModel.openLifeToolkit(ToolkitTab.COMPASSION) },
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Icon(CairnIcons.Heart, contentDescription = null, tint = rosePal.main, modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(5.dp))
                                    Text("Self-Compassion", style = MaterialTheme.typography.labelMedium)
                                }
                                CairnSecondaryButton(
                                    onClick = { viewModel.openThoughtReframe() },
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Icon(CairnIcons.Compass, contentDescription = null, tint = restPal.main, modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(5.dp))
                                    Text("Thought Reframe", style = MaterialTheme.typography.labelMedium)
                                }
                                CairnSecondaryButton(
                                    onClick = {
                                        if (warmContact != null) {
                                            viewModel.openWarmConnectionSheet(warmContact.id)
                                        } else {
                                            viewModel.openLifeToolkit(ToolkitTab.BOUNDARIES)
                                        }
                                    },
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Icon(CairnIcons.HeartHandshake, contentDescription = null, tint = rosePal.main, modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(5.dp))
                                    Text(
                                        text = if (warmContact != null) {
                                            "Reach ${warmContact.name.substringBefore(" ")}"
                                        } else {
                                            "Kind Scripts"
                                        },
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (activeSection == "history") {
            // 3. Anti-Goals Tracker
            item(key = "urge_anti_goals") {
                SanctuarySectionCard(
                    title = "Anti-Goals & Clean Days (${appState.antiGoals.size})",
                    subtitle = "Track habits you are gently releasing with calm swaps.",
                    categoryKey = "health",
                    icon = CairnIcons.ShieldCheck,
                    actionLabel = "+ Anti-Goal",
                    onAction = { showAddAntiGoal = true }
                ) {
                    if (appState.antiGoals.isEmpty()) {
                        Text(
                            "Add habits you are releasing to track clean-day streaks.",
                            style = MaterialTheme.typography.bodySmall,
                            color = style.text2
                        )
                    } else {
                        appState.antiGoals.forEachIndexed { idx, ag ->
                            if (idx > 0) HorizontalDivider(color = style.line)
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        "${ag.icon} ${ag.name}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = style.text
                                    )
                                    CairnTagBadge(
                                        text = "${ag.cleanStreakDays}d clean",
                                        tint = healthPal.ink,
                                        background = healthPal.soft,
                                        border = healthPal.border
                                    )
                                }
                                Text(
                                    "Trigger: ${ag.triggerCue} • Swap: ${ag.replacementAction}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = style.text2
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    CairnPrimaryButton(
                                        onClick = { viewModel.incrementAntiGoalCleanDay(ag.id) },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("+1 Clean Day", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                    CairnSecondaryButton(
                                        onClick = { viewModel.logAntiGoalSlip(ag.id) },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(
                                            "Log Slip (${ag.slipsCountToday})",
                                            color = style.danger,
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

            // 4. Urge Analytics & History
            item(key = "urge_analytics_history") {
                SanctuarySectionCard(
                    title = "Urge Patterns & History (${urgeAnalytics.totalUrges})",
                    subtitle = "Spot peak triggers and celebrate how intensity drops over time.",
                    categoryKey = "deep-work",
                    icon = CairnIcons.Activity
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CairnStatPill(
                            label = "Success Rate",
                            value = "${urgeAnalytics.successRate}%",
                            categoryKey = "health",
                            modifier = Modifier.weight(1f)
                        )
                        CairnStatPill(
                            label = "Avg Drop",
                            value = "-${urgeAnalytics.avgIntensityDrop}",
                            categoryKey = "rest",
                            modifier = Modifier.weight(1f)
                        )
                        CairnStatPill(
                            label = "Delayed",
                            value = "${urgeAnalytics.delayedCount}",
                            categoryKey = "joy",
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (urgeAnalytics.topTriggers.isNotEmpty()) {
                        Text(
                            "Top Triggers: ${urgeAnalytics.topTriggers.joinToString { "${it.first} (${it.second})" }}",
                            style = MaterialTheme.typography.bodySmall,
                            color = style.text2
                        )
                    }
                    if (appState.urges.isEmpty()) {
                        Text(
                            "No urge waves logged yet. Use the Mindful Log tab whenever a wave rises.",
                            style = MaterialTheme.typography.bodySmall,
                            color = style.text2
                        )
                    } else {
                        appState.urges.take(8).forEachIndexed { idx, u ->
                            if (idx > 0) HorizontalDivider(color = style.line)
                            val drop = u.preIntensity - (u.postIntensity ?: u.preIntensity)
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                    Text(
                                        u.trigger,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = style.text
                                    )
                                    Text(
                                        "${u.d} ${u.tm}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = CairnMonoFamily,
                                        color = style.text2
                                    )
                                }
                                CairnTagBadge(
                                    text = "${u.outcomeStatus} (↓$drop)",
                                    tint = restPal.ink,
                                    background = restPal.soft,
                                    border = restPal.border
                                )
                            }
                        }
                    }
                }
            }
        }

        // 5. Optional Calm Becoming Grounding Step After Urge Wave
        item(key = "urge_becoming_followup") {
            val todayIso = remember { DateTimeUtils.todayStr() }
            val postUrge = remember(appState, todayIso) {
                BecomingEngine.pickPostUrgeFollowUpCandidate(appState, todayIso)
            }
            if (postUrge != null) {
                SanctuarySectionCard(
                    title = "Optional Becoming Step",
                    subtitle = "Gentle next grounding choice after a passing wave.",
                    categoryKey = "systems",
                    icon = CairnIcons.Compass
                ) {
                    Text(
                        text = "Rest first if depleted. If you want a small steadying choice after '${postUrge.triggerText}':",
                        style = MaterialTheme.typography.bodySmall,
                        color = style.text2
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val pw = postUrge.suggestedPathway
                        val minPr = pw?.practices?.firstOrNull { !it.isArchived }
                        if (pw != null && minPr != null) {
                            CairnPrimaryButton(
                                onClick = {
                                    viewModel.recordBecomingPracticeAction(
                                        pathwayId = pw.id,
                                        practiceId = minPr.id,
                                        actionType = "adapted",
                                        sizeUsed = "minimum",
                                        entryKind = "urge_followup",
                                        note = "Calm grounding after ${postUrge.triggerText}"
                                    )
                                },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text("Log Minimum (${minPr.title})", style = MaterialTheme.typography.labelMedium)
                            }
                            CairnSecondaryButton(
                                onClick = {
                                    viewModel.openBecomingPathway(pw.id)
                                    onNavigateToBecoming()
                                },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) { Text("Open Studio", style = MaterialTheme.typography.labelMedium) }
                        } else {
                            CairnSecondaryButton(
                                onClick = onNavigateToBecoming,
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) { Text("Explore Becoming", style = MaterialTheme.typography.labelMedium) }
                        }
                        CairnSecondaryButton(
                            onClick = { showPatternPause = true },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) { Text("Pause & choose", style = MaterialTheme.typography.labelMedium) }
                        CairnSecondaryButton(
                            onClick = { viewModel.dismissPostUrgeBecomingPrompt() },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) { Text("Not now", style = MaterialTheme.typography.labelMedium) }
                    }
                }
            }
        }
    }

    if (showPatternPause) {
        BecomingPatternPauseDialog(
            pathway = appState.becomingPathways.orEmpty().firstOrNull { it.status == "active" },
            appState = appState,
            viewModel = viewModel,
            onOpenBecoming = onNavigateToBecoming,
            onOpenReflect = onNavigateToReflect,
            onDismiss = { showPatternPause = false }
        )
    }

    if (showAddAntiGoal) {
        var name by rememberSaveable { mutableStateOf("") }
        var cue by rememberSaveable { mutableStateOf("") }
        var swap by rememberSaveable { mutableStateOf("") }
        var nameError by remember { mutableStateOf<String?>(null) }
        Dialog(onDismissRequest = { showAddAntiGoal = false }) {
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
                        .verticalScroll(rememberScrollState())
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "New Anti-Goal",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = style.text,
                        modifier = Modifier.semantics { heading() }
                    )
                    OutlinedTextField(
                        value = name,
                        onValueChange = {
                            name = it
                            if (nameError != null && it.isNotBlank()) nameError = null
                        },
                        label = { Text("Behavior to release") },
                        isError = nameError != null,
                        supportingText = nameError?.let { err -> { Text(err, color = style.danger) } },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(value = cue, onValueChange = { cue = it }, label = { Text("Trigger cue") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = swap, onValueChange = { swap = it }, label = { Text("Replacement action") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        CairnSecondaryButton(onClick = { showAddAntiGoal = false }, modifier = Modifier.weight(1f)) { Text("Cancel") }
                        CairnPrimaryButton(
                            onClick = {
                                if (name.isBlank()) {
                                    nameError = "Enter a behavior you want to release."
                                } else {
                                    viewModel.addAntiGoal(name, cue, swap)
                                    showAddAntiGoal = false
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text("Save") }
                    }
                }
            }
        }
    }
}
