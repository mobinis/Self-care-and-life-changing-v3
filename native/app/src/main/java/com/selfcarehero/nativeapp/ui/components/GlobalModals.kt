package com.selfcarehero.nativeapp.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.selfcarehero.nativeapp.domain.ActiveTimeBlockTimerSession
import com.selfcarehero.nativeapp.domain.AppState
import com.selfcarehero.nativeapp.domain.BreathPhase
import com.selfcarehero.nativeapp.domain.BreathProtocolEngine
import com.selfcarehero.nativeapp.domain.BreathTechniqueId
import com.selfcarehero.nativeapp.domain.CloudAiHubEngine
import com.selfcarehero.nativeapp.domain.CloudAiHubSessionState
import com.selfcarehero.nativeapp.domain.CloudContextSharePolicy
import com.selfcarehero.nativeapp.domain.CloudProvidersCatalog
import com.selfcarehero.nativeapp.domain.CustomCloudModelEntry
import com.selfcarehero.nativeapp.domain.CustomCloudPlatformSpec
import com.selfcarehero.nativeapp.domain.CopilotRecommendation
import com.selfcarehero.nativeapp.domain.DateTimeUtils
import com.selfcarehero.nativeapp.domain.FocusSessionEngine
import com.selfcarehero.nativeapp.domain.FocusSessionOutcome
import com.selfcarehero.nativeapp.domain.ManualAiContextSelection
import com.selfcarehero.nativeapp.domain.ManualAiHandoffEngine
import com.selfcarehero.nativeapp.domain.ManualAiHandoffSessionState
import com.selfcarehero.nativeapp.domain.ManualAiIntent
import com.selfcarehero.nativeapp.domain.PreparedAiHandoffBrief
import com.selfcarehero.nativeapp.domain.TimeBlockTimerEngine
import com.selfcarehero.nativeapp.domain.XpAndStreakEngine
import com.selfcarehero.nativeapp.plugins.InstalledPluginWorkspaceV2
import com.selfcarehero.nativeapp.ui.GrowthHub
import com.selfcarehero.nativeapp.ui.SanctuaryRoute
import com.selfcarehero.nativeapp.ui.theme.CairnMonoFamily
import com.selfcarehero.nativeapp.ui.theme.LocalSanctuaryStyle
import kotlinx.coroutines.delay

private data class QuickActionTile(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val categoryKey: String = "systems",
    val isEmber: Boolean = false,
    val action: () -> Unit
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickActionSpeedDialSheet(
    onDismiss: () -> Unit,
    onOpenQuickAdd: () -> Unit,
    onNavigate: (SanctuaryRoute, GrowthHub?) -> Unit,
    onOpenAlarmHealth: () -> Unit = { onNavigate(SanctuaryRoute.REMINDERS, null) },
    onOpenBreathPacer: () -> Unit,
    onOpenFocusTimer: () -> Unit,
    onOpenCopilot: () -> Unit,
    onOpenBackupHub: () -> Unit,
    onOpenRewardStore: () -> Unit = {},
    onOpenFieldbook: () -> Unit = {},
    onOpenLifeToolkit: () -> Unit = {},
    onOpenResourceCapture: () -> Unit = {},
    quickActionPlugins: List<InstalledPluginWorkspaceV2> = emptyList(),
    onOpenPluginWorkspace: (String) -> Unit = {}
) {
    val style = LocalSanctuaryStyle.current

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = style.surfaceRaised,
        contentColor = style.text,
        shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp),
        tonalElevation = 0.dp,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 10.dp, bottom = 4.dp)
                    .size(width = 40.dp, height = 4.dp)
                    .clip(CircleShape)
                    .background(style.lineStrong)
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CategoryIconTile(category = "joy", size = CategoryTileSize.SM) { tint ->
                        Icon(CairnIcons.Sparkles, contentDescription = null, tint = tint, modifier = Modifier.size(15.dp))
                    }
                    Text(
                        text = "Quick Actions",
                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = style.displayFontFamily),
                        fontWeight = FontWeight.SemiBold,
                        color = style.text,
                        modifier = Modifier.semantics { heading() }
                    )
                }
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(style.controlCorner))
                        .clickable(role = Role.Button, onClick = onDismiss)
                        .semantics { contentDescription = "Close action sheet" },
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(style.controlCorner))
                            .background(style.surfaceSunken)
                            .border(1.dp, style.line, RoundedCornerShape(style.controlCorner)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = CairnIcons.X,
                            contentDescription = null,
                            tint = style.text2,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            HorizontalDivider(color = style.line, thickness = 1.dp)

            val gridTiles = listOf(
                QuickActionTile("Add Resource", "URL, PDF, Markdown or pack", CairnIcons.Upload, "learning", isEmber = true) { onOpenResourceCapture() },
                QuickActionTile("Life Toolkit", "Brain dump, 2×2 sort & decide", CairnIcons.Compass, "systems", isEmber = true) { onOpenLifeToolkit() },
                QuickActionTile("Fieldbook", "Guides, recipes & playbooks", CairnIcons.BookOpen, "learning", isEmber = true) { onOpenFieldbook() },
                QuickActionTile("Life Atlas", "120+ trackers, vitals & skills", CairnIcons.LayoutGrid, "deep-work", isEmber = true) { onNavigate(SanctuaryRoute.GROWTH, GrowthHub.LIFE_ATLAS) },
                QuickActionTile("Focus Timer", "Start timed focus sprint", CairnIcons.Timer, "deep-work", isEmber = true) { onOpenFocusTimer() },
                QuickActionTile("Time Block", "Plan schedule slots", CairnIcons.Clock, "systems") { onNavigate(SanctuaryRoute.TIME_BLOCK, null) },
                QuickActionTile("Log Workout", "Reps, sets & recovery", CairnIcons.Dumbbell, "health") { onNavigate(SanctuaryRoute.GROWTH, GrowthHub.BODY) },
                QuickActionTile("Reflect & Journal", "Mood & day review", CairnIcons.BookOpen, "rest") { onNavigate(SanctuaryRoute.REFLECT, null) },
                QuickActionTile("Breath Pacer", "Cyclic sigh, coherence & box", CairnIcons.Wind, "health") { onOpenBreathPacer() },
                QuickActionTile("Urge Surfing", "Pause & ride out urges", CairnIcons.Waves, "relationships") { onNavigate(SanctuaryRoute.URGE, null) },
                QuickActionTile("AI Co-Pilot", "Gemini, Freefall & Spacedive", CairnIcons.Bot, "learning", isEmber = true) { onOpenCopilot() },
                QuickActionTile("Reminders & Cues", "Alarms & adaptive cues", CairnIcons.Bell, "rest") { onOpenAlarmHealth() },
                QuickActionTile("Reward Store", "Redeem coins & daily pace", CairnIcons.Coins, "joy", isEmber = true) { onOpenRewardStore() }
            )

            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Primary Action: Universal Quick Add
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .clip(RoundedCornerShape(style.cardCorner))
                        .clickable(role = Role.Button) {
                            onDismiss()
                            onOpenQuickAdd()
                        }
                        .semantics {
                            role = Role.Button
                            contentDescription = "Universal Quick Add: Capture a task, block, goal, habit, skill, learning item, journal note, experience, or reminder"
                        },
                    shape = RoundedCornerShape(style.cardCorner),
                    color = style.primary,
                    tonalElevation = 0.dp
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(style.controlCorner))
                                .border(1.dp, style.onPrimary.copy(alpha = 0.25f), RoundedCornerShape(style.controlCorner)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = CairnIcons.Plus,
                                contentDescription = null,
                                tint = style.onPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Universal Quick Add",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Medium,
                                color = style.onPrimary
                            )
                            Text(
                                text = "Task, block, goal, habit, skill, journal, or reminder",
                                style = MaterialTheme.typography.bodySmall,
                                color = style.onPrimary.copy(alpha = 0.8f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                gridTiles.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        pair.forEach { tile ->
                            val pal = style.categoryPalette(tile.categoryKey)
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 90.dp)
                                    .clip(RoundedCornerShape(style.cardCorner))
                                    .clickable(role = Role.Button) {
                                        onDismiss()
                                        tile.action()
                                    }
                                    .semantics(mergeDescendants = true) {
                                        role = Role.Button
                                        contentDescription = "${tile.title}: ${tile.subtitle}"
                                    },
                                shape = RoundedCornerShape(style.cardCorner),
                                color = style.surface,
                                border = BorderStroke(1.dp, pal.border),
                                tonalElevation = 0.dp
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        CategoryIconTile(
                                            category = tile.categoryKey,
                                            size = CategoryTileSize.SM
                                        ) { tint ->
                                            Icon(
                                                imageVector = tile.icon,
                                                contentDescription = null,
                                                tint = tint,
                                                modifier = Modifier.size(15.dp)
                                            )
                                        }
                                        if (tile.isEmber) {
                                            Box(
                                                modifier = Modifier
                                                    .size(6.dp)
                                                    .clip(CircleShape)
                                                    .background(pal.main)
                                            )
                                        }
                                    }
                                    Spacer(Modifier.height(10.dp))
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = tile.title,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.SemiBold,
                                            color = style.text,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = tile.subtitle,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = style.text2,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Bottom utility rows (matching Preview ActionSheet footer)
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(style.cardCorner))
                        .clickable(role = Role.Button) {
                            onDismiss()
                            onNavigate(SanctuaryRoute.PLUGINS, null)
                        }
                        .semantics(mergeDescendants = true) {
                            role = Role.Button
                            contentDescription = "Plugins and Studio: Builder"
                        },
                    shape = RoundedCornerShape(style.cardCorner),
                    color = style.surfaceSunken,
                    border = BorderStroke(1.dp, style.line),
                    tonalElevation = 0.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = CairnIcons.Puzzle,
                                contentDescription = null,
                                tint = style.emberText,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Plugins & Studio",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Medium,
                                color = style.text
                            )
                        }
                        Text(
                            text = "Studio",
                            style = MaterialTheme.typography.labelSmall,
                            color = style.text2
                        )
                    }
                }

                if (quickActionPlugins.isNotEmpty()) {
                    quickActionPlugins.forEach { plug ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(style.cardCorner))
                                .clickable(role = Role.Button) {
                                    onDismiss()
                                    onOpenPluginWorkspace(plug.pluginId)
                                }
                                .semantics(mergeDescendants = true) {
                                    role = Role.Button
                                    contentDescription = "Open plugin workspace ${plug.name}"
                                },
                            shape = RoundedCornerShape(style.cardCorner),
                            color = style.surfaceSunken,
                            border = BorderStroke(1.dp, style.ember.copy(alpha = 0.4f)),
                            tonalElevation = 0.dp
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = CairnIcons.Layers,
                                        contentDescription = null,
                                        tint = style.emberText,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = plug.name,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Medium,
                                        color = style.text
                                    )
                                }
                                Text(
                                    text = "Plugin",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = style.emberText
                                )
                            }
                        }
                    }
                }

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(style.cardCorner))
                        .clickable(role = Role.Button) {
                            onDismiss()
                            onOpenBackupHub()
                        }
                        .semantics(mergeDescendants = true) {
                            role = Role.Button
                            contentDescription = "Downloads and Backups Hub: APK and JSON"
                        },
                    shape = RoundedCornerShape(style.cardCorner),
                    color = style.surfaceSunken,
                    border = BorderStroke(1.dp, style.line),
                    tonalElevation = 0.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = CairnIcons.Download,
                                contentDescription = null,
                                tint = style.text2,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Downloads & Backups Hub",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Medium,
                                color = style.text
                            )
                        }
                        Text(
                            text = "APK · JSON",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = CairnMonoFamily,
                            color = style.text2
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BreathPacerModal(
    onDismiss: () -> Unit,
    onCompletedCycle: () -> Unit = {}
) {
    var selectedTechnique by remember { mutableStateOf(BreathTechniqueId.SIGH) }
    var running by remember { mutableStateOf(true) }
    var stepState by remember { mutableStateOf(BreathProtocolEngine.createInitialBreathState(BreathTechniqueId.SIGH)) }
    var elapsedSec by remember { mutableIntStateOf(0) }
    val protocol = BreathProtocolEngine.getBreathProtocol(selectedTechnique)

    val style = LocalSanctuaryStyle.current
    val targetScale = when {
        style.reducedMotion -> 1.0f
        stepState.phase == BreathPhase.INHALE || stepState.phase == BreathPhase.TOP_UP_INHALE || stepState.phase == BreathPhase.HOLD -> 1.2f
        else -> 0.88f
    }
    val circleScale by animateFloatAsState(
        targetValue = targetScale,
        animationSpec = if (style.reducedMotion) snap() else tween(900),
        label = "breath"
    )

    LaunchedEffect(running, selectedTechnique) {
        while (running) {
            delay(1000L)
            elapsedSec++
            val tick = BreathProtocolEngine.tickBreathState(stepState, selectedTechnique)
            stepState = tick.nextState
            if (tick.cycleCompleted && tick.nextState.cyclesCompleted % 3 == 0) {
                onCompletedCycle()
            }
        }
    }

    Dialog(onDismissRequest = onDismiss) {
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
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = protocol.label,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = style.text,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.semantics { heading() }
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    BreathTechniqueId.entries.forEach { tech ->
                        val spec = BreathProtocolEngine.getBreathProtocol(tech)
                        CairnSelectChip(
                            label = spec.shortLabel,
                            selected = selectedTechnique == tech,
                            isEmberHighlight = true,
                            onClick = {
                                selectedTechnique = tech
                                stepState = BreathProtocolEngine.createInitialBreathState(tech)
                                elapsedSec = 0
                            }
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .size(148.dp)
                        .scale(circleScale)
                        .background(style.emberSoft, CircleShape)
                        .border(2.dp, style.ember, CircleShape)
                        .semantics(mergeDescendants = true) {
                            liveRegion = LiveRegionMode.Polite
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = stepState.phase.label,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = style.text
                        )
                        Text(
                            text = "${stepState.secondsRemaining}s",
                            style = MaterialTheme.typography.headlineLarge,
                            fontFamily = CairnMonoFamily,
                            fontWeight = FontWeight.SemiBold,
                            color = style.emberText
                        )
                    }
                }
                Text(
                    text = protocol.timingLabel,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = style.text,
                    textAlign = TextAlign.Center
                )
                CairnSunkenBox(contentPadding = PaddingValues(10.dp)) {
                    Text(
                        text = protocol.citation,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = style.emberText
                    )
                    Text(
                        text = protocol.summary,
                        style = MaterialTheme.typography.bodySmall,
                        color = style.text2
                    )
                }
                Text(
                    text = "Cycles completed: ${stepState.cyclesCompleted} • Elapsed: ${elapsedSec}s",
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = CairnMonoFamily,
                    color = style.text2
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    CairnPrimaryButton(
                        onClick = { running = !running },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(if (running) "Pause" else "Resume")
                    }
                    CairnSecondaryButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Close")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FocusSessionModal(
    initialTitle: String = "Deep Focus Sprint",
    linkedBlockId: String?,
    onDismiss: () -> Unit,
    onFinishFocus: (blockId: String?, actualMinutes: Int, title: String, targetMinutes: Int, outcome: String) -> Unit,
    activeTimer: ActiveTimeBlockTimerSession? = null,
    shortRestDefaultMinutes: Int = 5,
    longRestDefaultMinutes: Int = 15,
    onStartPersisted: ((blockId: String?, title: String, targetMinutes: Int) -> Unit)? = null,
    onPausePersisted: (() -> Unit)? = null,
    onResumePersisted: (() -> Unit)? = null,
    onStartRestPersisted: ((restKind: String, restMinutes: Int) -> Unit)? = null,
    onResumeWorkFromRest: (() -> Unit)? = null,
    onExtendPersisted: ((extraMinutes: Int) -> Unit)? = null,
    onSwitchSmallerPersisted: ((smallerMinutes: Int, smallerTitle: String?) -> Unit)? = null,
    onLogInterruptionPersisted: ((reason: String, pauseTimer: Boolean) -> Unit)? = null,
    onFinishPersisted: ((outcomeOverride: String?, notes: String?) -> Unit)? = null,
    onCancelPersisted: (() -> Unit)? = null,
    onOpenFieldbookGuide: (() -> Unit)? = null
) {
    val style = LocalSanctuaryStyle.current
    val presets = XpAndStreakEngine.FOCUS_PRESET_CONFIGS.values.toList()
    var selectedPresetKey by remember { mutableStateOf("pomodoro") }
    var targetMinutes by remember { mutableIntStateOf(25) }
    var remainingSeconds by remember { mutableIntStateOf(25 * 60) }
    var running by remember { mutableStateOf(false) }
    var sessionTitle by remember { mutableStateOf(initialTitle) }
    var selectedOutcome by remember { mutableStateOf(FocusSessionOutcome.COMPLETED) }
    var customRestMinutesStr by remember { mutableStateOf("10") }
    var showInterruptionBox by remember { mutableStateOf(false) }
    var interruptionNote by remember { mutableStateOf("") }
    var sessionNotes by remember { mutableStateOf(activeTimer?.notes ?: "") }
    var nowEpochMs by remember { mutableLongStateOf(System.currentTimeMillis()) }

    val activePersisted = activeTimer?.takeIf { it.phase != "ended" }

    LaunchedEffect(running, activePersisted?.sessionId, activePersisted?.phase) {
        if (activePersisted != null) {
            while (true) {
                nowEpochMs = System.currentTimeMillis()
                delay(1000L)
            }
        } else {
            while (running && remainingSeconds > 0) {
                delay(1000L)
                remainingSeconds--
            }
            if (running && remainingSeconds == 0) {
                running = false
            }
        }
    }

    Dialog(onDismissRequest = onDismiss) {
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
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Work & Rest Timer",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = style.text,
                    modifier = Modifier.semantics { heading() }
                )

                onOpenFieldbookGuide?.let { openGuide ->
                    CairnSecondaryButton(
                        onClick = openGuide,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(CairnIcons.BookOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(6.dp))
                        Text("Open Step-by-Step Guide")
                    }
                }

                if (activePersisted != null && onFinishPersisted != null) {
                    val snap = remember(activePersisted, nowEpochMs) {
                        TimeBlockTimerEngine.computeSnapshot(activePersisted, nowEpochMs)
                    }
                    if (activePersisted.recoveredFromRestart) {
                        Surface(
                            shape = RoundedCornerShape(style.controlCorner),
                            color = style.warnSoft,
                            border = BorderStroke(1.dp, style.warn),
                            modifier = Modifier.fillMaxWidth(),
                            tonalElevation = 0.dp
                        ) {
                            Text(
                                text = "Recovered persisted session cleanly after restart.",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = style.warn,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    Text(
                        text = activePersisted.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = style.text,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "${snap.phaseLabel} · ${activePersisted.activeVariant.replaceFirstChar { it.uppercase() }} scope",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (snap.phase == "paused") style.warn else style.emberText
                    )

                    Text(
                        text = snap.formattedRemaining,
                        style = MaterialTheme.typography.displaySmall,
                        fontFamily = CairnMonoFamily,
                        fontWeight = FontWeight.SemiBold,
                        color = if (snap.phase == "paused") style.warn else style.text,
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                    )

                    // Strictly separate Work | Paused | Rest | Total readouts
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TimerMetricBox("Work", snap.formattedWork, Modifier.weight(1f))
                        TimerMetricBox("Paused", snap.formattedPaused, Modifier.weight(1f))
                        TimerMetricBox("Rest", snap.formattedRest, Modifier.weight(1f))
                        TimerMetricBox("Total", snap.formattedTotal, Modifier.weight(1f))
                    }
                    Text(
                        text = "Paused time is excluded from work totals. Extensions only happen when tapped.",
                        style = MaterialTheme.typography.labelSmall,
                        color = style.text2,
                        textAlign = TextAlign.Center
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        when (snap.phase) {
                            "paused" -> CairnPrimaryButton(
                                onClick = { onResumePersisted?.invoke() },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(CairnIcons.Play, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Resume")
                            }
                            "short_rest", "long_rest", "custom_rest" -> CairnPrimaryButton(
                                onClick = { onResumeWorkFromRest?.invoke() },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(CairnIcons.Play, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Back to Work")
                            }
                            else -> CairnPrimaryButton(
                                onClick = { onPausePersisted?.invoke() },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(CairnIcons.Pause, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Pause")
                            }
                        }
                        CairnSecondaryButton(
                            onClick = {
                                onFinishPersisted("completed", sessionNotes.ifBlank { null })
                                onDismiss()
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text("Finish") }
                    }

                    Text("Explicit Extensions & Scope", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, color = style.text2)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(5, 10, 15).forEach { ext ->
                            CairnSecondaryButton(
                                onClick = { onExtendPersisted?.invoke(ext) },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                            ) { Text("+${ext}m", fontSize = 11.sp, fontFamily = CairnMonoFamily) }
                        }
                        CairnSecondaryButton(
                            onClick = { onSwitchSmallerPersisted?.invoke(15, null) },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                        ) { Text("Smaller 15m step", fontSize = 11.sp) }
                    }

                    Text("Rest Intervals", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, color = style.text2)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        CairnSecondaryButton(
                            onClick = { onStartRestPersisted?.invoke("short_rest", shortRestDefaultMinutes) },
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                        ) { Text("Short (${shortRestDefaultMinutes}m)", fontSize = 11.sp) }
                        CairnSecondaryButton(
                            onClick = { onStartRestPersisted?.invoke("long_rest", longRestDefaultMinutes) },
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                        ) { Text("Long (${longRestDefaultMinutes}m)", fontSize = 11.sp) }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = customRestMinutesStr,
                            onValueChange = { customRestMinutesStr = it.filter { ch -> ch.isDigit() }.take(2) },
                            label = { Text("Custom rest min") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        CairnSecondaryButton(
                            onClick = {
                                val mins = (customRestMinutesStr.toIntOrNull() ?: 10).coerceIn(1, 90)
                                onStartRestPersisted?.invoke("custom_rest", mins)
                            }
                        ) { Text("Start Rest") }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        CairnSecondaryButton(
                            onClick = { showInterruptionBox = !showInterruptionBox },
                            modifier = Modifier.weight(1f)
                        ) { Text("Interruption (${activePersisted.interruptionsCount})", fontSize = 11.sp) }
                        CairnSecondaryButton(
                            onClick = {
                                onFinishPersisted("partly_done", sessionNotes.ifBlank { null })
                                onDismiss()
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text("Finish Early", fontSize = 11.sp) }
                    }

                    if (showInterruptionBox) {
                        Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf("Call / Message", "Context switch", "Need reset").forEach { tag ->
                                    CairnSelectChip(
                                        label = tag,
                                        selected = interruptionNote == tag,
                                        isEmberHighlight = true,
                                        onClick = { interruptionNote = tag }
                                    )
                                }
                            }
                            OutlinedTextField(
                                value = interruptionNote,
                                onValueChange = { interruptionNote = it },
                                label = { Text("What interrupted?") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            CairnPrimaryButton(
                                onClick = {
                                    onLogInterruptionPersisted?.invoke(interruptionNote.ifBlank { "External interruption" }, true)
                                    interruptionNote = ""
                                    showInterruptionBox = false
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("Log & Pause Timer") }
                        }
                    }

                    OutlinedTextField(
                        value = sessionNotes,
                        onValueChange = { sessionNotes = it },
                        label = { Text("Session note (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        CairnSecondaryButton(
                            onClick = {
                                onCancelPersisted?.invoke()
                                onDismiss()
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text("Cancel Session", color = style.danger) }
                        CairnSecondaryButton(
                            onClick = onDismiss,
                            modifier = Modifier.weight(1f)
                        ) { Text("Keep Running") }
                    }
                } else {
                    OutlinedTextField(
                        value = sessionTitle,
                        onValueChange = { sessionTitle = it },
                        label = { Text("Focus Objective") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        presets.forEach { p ->
                            CairnSelectChip(
                                label = "${p.label} (${p.minutes}m)",
                                selected = selectedPresetKey == p.key,
                                isEmberHighlight = true,
                                onClick = {
                                    if (!running) {
                                        selectedPresetKey = p.key
                                        targetMinutes = p.minutes
                                        remainingSeconds = p.minutes * 60
                                    }
                                }
                            )
                        }
                    }
                    val mins = remainingSeconds / 60
                    val secs = remainingSeconds % 60
                    Text(
                        text = "%02d:%02d".format(java.util.Locale.US, mins, secs),
                        style = MaterialTheme.typography.displaySmall,
                        fontFamily = CairnMonoFamily,
                        fontWeight = FontWeight.SemiBold,
                        color = style.text
                    )
                    val completedMins = ((targetMinutes * 60 - remainingSeconds) / 60).coerceAtLeast(1)
                    val previewComparison = FocusSessionEngine.computePlannedVsActualComparison(
                        plannedDurationMinutes = targetMinutes,
                        actualDurationMinutes = completedMins,
                        outcome = selectedOutcome.id
                    )
                    val previewRewards = FocusSessionEngine.calculateFocusRewards(completedMins, selectedOutcome)
                    Text(
                        text = "Planned ${targetMinutes}m • Elapsed ${completedMins}m (${previewComparison.differenceLabel})",
                        style = MaterialTheme.typography.labelSmall,
                        color = style.text2,
                        textAlign = TextAlign.Center
                    )
                    val breakRec = remember(completedMins) {
                        FocusSessionEngine.getRestorativeBreakRecommendation(completedMins)
                    }
                    CairnSunkenBox(contentPadding = PaddingValues(10.dp)) {
                        Text(
                            text = "Recovery Break: ${breakRec.title}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = style.ok
                        )
                        Text(
                            text = breakRec.guidance,
                            style = MaterialTheme.typography.bodySmall,
                            color = style.text2
                        )
                    }
                    if (onStartPersisted != null) {
                        CairnPrimaryButton(
                            onClick = { onStartPersisted(linkedBlockId, sessionTitle, targetMinutes) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(CairnIcons.Play, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(6.dp))
                            Text("Start Persisted Timer (${targetMinutes}m)")
                        }
                    } else {
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            FocusSessionOutcome.entries.forEach { outcome ->
                                CairnSelectChip(
                                    label = outcome.label,
                                    selected = selectedOutcome == outcome,
                                    isEmberHighlight = true,
                                    onClick = { selectedOutcome = outcome }
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            CairnPrimaryButton(
                                onClick = { running = !running },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(if (running) CairnIcons.Square else CairnIcons.Play, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.size(6.dp))
                                Text(if (running) "Pause" else "Start")
                            }
                            CairnSecondaryButton(
                                onClick = {
                                    running = false
                                    onFinishFocus(linkedBlockId, completedMins, sessionTitle, targetMinutes, selectedOutcome.id)
                                    onDismiss()
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Save (+${previewRewards.xp} XP)")
                            }
                        }
                    }
                    CairnSecondaryButton(
                        onClick = onDismiss,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Close")
                    }
                }
            }
        }
    }
}

@Composable
private fun TimerMetricBox(label: String, value: String, modifier: Modifier = Modifier) {
    val style = LocalSanctuaryStyle.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(style.smallCorner),
        color = style.surfaceSunken,
        border = BorderStroke(1.dp, style.line),
        tonalElevation = 0.dp
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(label, fontSize = 10.sp, color = style.text2)
            Text(value, style = MaterialTheme.typography.labelSmall, fontFamily = CairnMonoFamily, fontWeight = FontWeight.Bold, color = style.text)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun UniversalQuickAddDialog(
    onDismiss: () -> Unit,
    onCreate: (kind: String, title: String, categoryOrPillar: String, duration: Int, startTime: String, date: String) -> Unit
) {
    val style = LocalSanctuaryStyle.current
    val kinds = listOf(
        "task" to "Task",
        "timeblock" to "Time Block",
        "goal" to "Goal",
        "habit" to "Habit",
        "skill" to "Skill",
        "learning" to "Learning",
        "journal" to "Journal",
        "experience" to "Experience",
        "reminder" to "Reminder"
    )
    var kind by remember { mutableStateOf("task") }
    var title by remember { mutableStateOf("") }
    var titleError by remember { mutableStateOf<String?>(null) }
    var category by remember { mutableStateOf("build") }
    var startTime by remember { mutableStateOf("10:00") }
    var startTimeError by remember { mutableStateOf<String?>(null) }
    var durationStr by remember { mutableStateOf("30") }
    val today = remember { DateTimeUtils.todayStr() }
    val hhmmRegex = remember { Regex("^([01]\\d|2[0-3]):[0-5]\\d$") }

    Dialog(onDismissRequest = onDismiss) {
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
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Universal Quick Add",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = style.text,
                        modifier = Modifier.semantics { heading() }
                    )
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(style.controlCorner))
                            .clickable(role = Role.Button, onClick = onDismiss)
                            .semantics { contentDescription = "Close quick add" },
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(style.controlCorner))
                                .background(style.surfaceSunken)
                                .border(1.dp, style.line, RoundedCornerShape(style.controlCorner)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = CairnIcons.X,
                                contentDescription = null,
                                tint = style.text2,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
                CairnEditorialDivider()
                Text(
                    text = "Type",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = style.text2
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    kinds.forEach { (id, label) ->
                        CairnSelectChip(
                            label = label,
                            selected = kind == id,
                            isEmberHighlight = true,
                            onClick = {
                                kind = id
                                startTimeError = null
                                category = when (id) {
                                    "timeblock" -> "deep-work"
                                    "learning" -> "learn"
                                    "journal" -> "mind"
                                    "experience" -> "care"
                                    "reminder" -> "care"
                                    else -> "build"
                                }
                            }
                        )
                    }
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = {
                        title = it
                        if (titleError != null && it.isNotBlank()) titleError = null
                    },
                    label = {
                        Text(
                            when (kind) {
                                "journal" -> "What's on your mind?"
                                "experience" -> "Moment or experience"
                                "learning" -> "Concept or takeaway"
                                "reminder" -> "Reminder label"
                                else -> "Title"
                            }
                        )
                    },
                    isError = titleError != null,
                    supportingText = titleError?.let { err -> { Text(err, color = style.danger) } },
                    singleLine = kind != "journal" && kind != "experience",
                    maxLines = if (kind == "journal" || kind == "experience") 3 else 1,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = if (kind == "timeblock") "Category" else "Domain",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = style.text2
                )
                val options = if (kind == "timeblock") {
                    listOf("deep-work", "admin", "recovery", "fitness", "creative", "personal")
                } else {
                    listOf("learn", "build", "body", "mind", "care")
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    options.forEach { opt ->
                        CairnSelectChip(
                            label = opt,
                            selected = category == opt,
                            onClick = { category = opt }
                        )
                    }
                }
                if (kind == "timeblock" || kind == "task" || kind == "reminder") {
                    Text(
                        text = if (kind == "reminder") "Alert Time" else "Duration & Timing",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = style.text2
                    )
                    if (kind == "timeblock" || kind == "task") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(15, 30, 45, 60).forEach { mins ->
                                CairnSelectChip(
                                    label = "${mins}m",
                                    selected = durationStr == mins.toString(),
                                    onClick = { durationStr = mins.toString() },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (kind == "timeblock" || kind == "reminder") {
                            OutlinedTextField(
                                value = startTime,
                                onValueChange = {
                                    startTime = it
                                    if (startTimeError != null) startTimeError = null
                                },
                                label = { Text(if (kind == "reminder") "Time HH:mm" else "Start HH:mm") },
                                isError = startTimeError != null,
                                supportingText = startTimeError?.let { err -> { Text(err, color = style.danger) } },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (kind == "timeblock" || kind == "task") {
                            OutlinedTextField(
                                value = durationStr,
                                onValueChange = { durationStr = it.filter { ch -> ch.isDigit() }.take(3) },
                                label = { Text("Minutes") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    CairnSecondaryButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f)
                    ) { Text("Cancel") }
                    CairnPrimaryButton(
                        onClick = {
                            val trimmedTitle = title.trim()
                            val normalizedTime = startTime.trim().ifBlank { "10:00" }
                            if (trimmedTitle.isBlank()) {
                                titleError = "Enter a short title before saving."
                                return@CairnPrimaryButton
                            }
                            if ((kind == "timeblock" || kind == "reminder") && !hhmmRegex.matches(normalizedTime)) {
                                startTimeError = "Use 24h HH:mm (e.g. 09:30)"
                                return@CairnPrimaryButton
                            }
                            onCreate(
                                kind,
                                trimmedTitle,
                                category,
                                (durationStr.toIntOrNull() ?: 30).coerceIn(5, 480),
                                normalizedTime,
                                today
                            )
                            onDismiss()
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("Create") }
                }
            }
        }
    }
}

@Composable
fun OfflineCopilotDialog(
    appState: AppState,
    briefing: CopilotRecommendation,
    cloudSession: CloudAiHubSessionState = CloudAiHubSessionState(),
    cloudCatalog: CloudProvidersCatalog = CloudAiHubEngine.defaultCatalog(),
    cloudLoadingCatalog: Boolean = false,
    onSetCloudGatewayUrl: (String) -> Unit = {},
    onRefreshCloudProviders: () -> Unit = {},
    onSwitchCloudTarget: (String, String, String, Boolean) -> Boolean = { _, _, _, _ -> false },
    onUpdateCloudContextPolicy: (CloudContextSharePolicy) -> Unit = {},
    onToggleCloudSectionExclusion: (String) -> Unit = {},
    onAddCloudRedaction: (String) -> Unit = {},
    onRemoveCloudRedaction: (String) -> Unit = {},
    onUpdateCloudDraftPrompt: (String) -> Unit = {},
    onSendCloudPrompt: (String?) -> Unit = {},
    onCancelCloudRequest: () -> Unit = {},
    onApproveCloudProposal: (String) -> Unit = {},
    onRejectCloudProposal: (String) -> Unit = {},
    onUndoLastCloudGoalChange: () -> Unit = {},
    onResetCloudThread: () -> Unit = {},
    onAddCustomPlatform: (CustomCloudPlatformSpec) -> Unit = {},
    onRemoveCustomPlatform: (String) -> Unit = {},
    onAddCustomModel: (CustomCloudModelEntry) -> Unit = {},
    onRemoveCustomModel: (String, String) -> Unit = { _, _ -> },
    manualAiSession: ManualAiHandoffSessionState = ManualAiHandoffSessionState(),
    preparedManualBrief: PreparedAiHandoffBrief? = null,
    manualAiParseErrors: List<String> = emptyList(),
    manualAiRepairPrompt: String? = null,
    onSelectManualAiIntent: (ManualAiIntent) -> Unit = {},
    onUpdateManualAiGoalDraft: (String) -> Unit = {},
    onUpdateManualAiContextSelection: (ManualAiContextSelection) -> Unit = {},
    onToggleManualAiJournalEntry: (String) -> Unit = {},
    onAddManualAiRedaction: (String) -> Unit = {},
    onRemoveManualAiRedaction: (String) -> Unit = {},
    onAddManualAiShortcut: (String, String) -> Unit = { _, _ -> },
    onRecordManualAiHandoff: (PreparedAiHandoffBrief, String) -> Unit = { _, _ -> },
    onUpdateManualAiRawReply: (String) -> Unit = {},
    onValidateManualAiReply: (String?) -> Unit = {},
    onApproveManualAiProposal: (String) -> Unit = {},
    onRejectManualAiProposal: (String) -> Unit = {},
    onToggleManualAiLowRiskPreApproval: (String) -> Unit = {},
    onUndoManualAiHistoryEntry: (String) -> Unit = {},
    onShowManualAiToast: (String) -> Unit = {},
    onOpenFullAiHub: () -> Unit = {},
    onDismiss: () -> Unit,
    onSendPrompt: (String) -> Unit,
    onTriggerBriefingAction: (CopilotRecommendation) -> Unit
) {
    val style = LocalSanctuaryStyle.current
    var hubMode by remember { mutableStateOf("handoff") }
    var input by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss) {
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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (hubMode == "handoff") "AI Co-Pilot (No API Key)" else "Offline Quick Helper",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = style.text,
                        modifier = Modifier.semantics { heading() }
                    )
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(style.controlCorner))
                            .clickable(role = Role.Button, onClick = onDismiss)
                            .semantics { contentDescription = "Close" },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(CairnIcons.X, contentDescription = null, tint = style.text2, modifier = Modifier.size(18.dp))
                    }
                }

                CairnPrimaryButton(
                    onClick = {
                        onDismiss()
                        onOpenFullAiHub()
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(CairnIcons.Bot, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Open AI Command Center (Gemini · Freefall · Spacedive)")
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CairnSelectChip(
                        label = "External AI Handoff",
                        selected = hubMode == "handoff",
                        onClick = { hubMode = "handoff" },
                        isEmberHighlight = true,
                        modifier = Modifier.weight(1f)
                    )
                    CairnSelectChip(
                        label = "Offline Helper",
                        selected = hubMode == "local",
                        onClick = { hubMode = "local" },
                        isEmberHighlight = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                if (hubMode == "handoff") {
                    val effectiveBrief = preparedManualBrief ?: ManualAiHandoffEngine.buildPrivacyFilteredBrief(
                        state = appState,
                        intent = ManualAiIntent.fromId(manualAiSession.selectedIntentId),
                        userGoal = manualAiSession.draftGoal,
                        selection = manualAiSession.contextSelection
                    )
                    ManualAiHandoffContent(
                        appState = appState,
                        session = manualAiSession,
                        preparedBrief = effectiveBrief,
                        parseErrors = manualAiParseErrors,
                        repairPrompt = manualAiRepairPrompt,
                        onSelectIntent = onSelectManualAiIntent,
                        onUpdateGoalDraft = onUpdateManualAiGoalDraft,
                        onUpdateContextSelection = onUpdateManualAiContextSelection,
                        onToggleJournalEntry = onToggleManualAiJournalEntry,
                        onAddRedactionTerm = onAddManualAiRedaction,
                        onRemoveRedactionTerm = onRemoveManualAiRedaction,
                        onAddShortcut = onAddManualAiShortcut,
                        onRecordHandoff = onRecordManualAiHandoff,
                        onUpdateRawReply = onUpdateManualAiRawReply,
                        onValidateRawReply = onValidateManualAiReply,
                        onApproveProposal = onApproveManualAiProposal,
                        onRejectProposal = onRejectManualAiProposal,
                        onToggleLowRiskPreApproval = onToggleManualAiLowRiskPreApproval,
                        onUndoHistoryEntry = onUndoManualAiHistoryEntry,
                        onShowToast = onShowManualAiToast
                    )
                } else {
                    Surface(
                        shape = RoundedCornerShape(style.controlCorner),
                        color = style.emberSoft,
                        border = BorderStroke(1.dp, style.ember.copy(alpha = 0.35f)),
                        tonalElevation = 0.dp
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(briefing.headline, fontWeight = FontWeight.SemiBold, color = style.text)
                            Text(briefing.summary, style = MaterialTheme.typography.bodySmall, color = style.text2)
                            CairnPrimaryButton(
                                onClick = { onDismiss(); onTriggerBriefingAction(briefing) }
                            ) {
                                Text(briefing.suggestedActionLabel)
                            }
                        }
                    }
                    HorizontalDivider(color = style.line)
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val msgs = appState.aiChatHistory.takeLast(8)
                        if (msgs.isEmpty()) {
                            Text(
                                text = "Ask offline about free schedule slots, XP streak, or urge regulation.",
                                style = MaterialTheme.typography.bodySmall,
                                color = style.text2,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth().padding(12.dp)
                            )
                        } else {
                            msgs.forEach { msg ->
                                Surface(
                                    shape = RoundedCornerShape(style.controlCorner),
                                    color = if (msg.isUser) style.emberSoft else style.surfaceSunken,
                                    border = BorderStroke(1.dp, style.line),
                                    modifier = Modifier.fillMaxWidth(),
                                    tonalElevation = 0.dp
                                ) {
                                    Text(
                                        text = (if (msg.isUser) "You: " else "Assistant: ") + msg.text,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = style.text,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = input,
                            onValueChange = { input = it },
                            placeholder = { Text("Ask offline...") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        CairnPrimaryButton(
                            onClick = {
                                if (input.isNotBlank()) {
                                    onSendPrompt(input)
                                    input = ""
                                }
                            }
                        ) { Text("Ask") }
                    }
                }
            }
        }
    }
}
